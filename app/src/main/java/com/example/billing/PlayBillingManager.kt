package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.example.config.AppConfig
import com.example.domain.model.BillingSku
import com.example.domain.model.BillingUiState
import com.example.domain.model.DefaultPlayBillingGateway
import com.example.domain.model.PlanTier
import com.example.domain.model.PlayBillingGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class BillingEvent {
    data class TierEntitled(val tier: PlanTier, val message: String) : BillingEvent()
    data class Message(val text: String) : BillingEvent()
}

/**
 * Production Google Play Billing Manager using `com.android.billingclient:billing-ktx`.
 * Handles:
 * - Subscriptions: `plan_basic_monthly`, `plan_pro_monthly`
 * - One-time In-App Product: `plan_lifetime_onetime`
 * - Localized Play Store price queries, purchase sheet launch, acknowledgement, and Restore Purchases.
 *
 * Strictly reserved for app plan upgrades/subscriptions (zero POS store retail overlap).
 */
class PlayBillingManager(context: Context) : PlayBillingGateway {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _billingState = MutableStateFlow(BillingUiState())
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<BillingEvent> = _events.asSharedFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    scope.launch { processPurchases(purchases, notifyIfNone = false) }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _events.tryEmit(BillingEvent.Message("ยกเลิกการชำระเงินผ่าน Google Play"))
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                scope.launch { restorePurchases(notifyUser = true) }
            }
            else -> {
                Log.w(TAG, "Purchase error ${billingResult.responseCode}: ${billingResult.debugMessage}")
                _events.tryEmit(
                    BillingEvent.Message(
                        "ไม่สามารถทำรายการ Google Play ได้ (${billingResult.debugMessage.ifBlank { billingResult.responseCode.toString() }})"
                    )
                )
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    override val isPlayBillingConnected: Boolean
        get() = billingClient.isReady

    override fun buildUpgradeIntentSummary(sku: BillingSku): String {
        val localized = _billingState.value.localizedPricesByProductId[sku.productId]
        return if (!localized.isNullOrBlank()) {
            "Google Play: ${sku.targetTier.labelTh} ($localized) [${sku.productId}]"
        } else {
            DefaultPlayBillingGateway.buildUpgradeIntentSummary(sku)
        }
    }

    fun startConnection() {
        if (billingClient.isReady) {
            scope.launch {
                queryAllProducts()
                restorePurchases(notifyUser = false)
            }
            return
        }

        _billingState.update { it.copy(isLoadingProducts = true) }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                val ready = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                _billingState.update {
                    it.copy(
                        isBillingConnected = ready,
                        isLoadingProducts = false,
                        statusNote = if (ready) {
                            "เชื่อมต่อ Google Play Billing พร้อมใช้งาน"
                        } else {
                            "โหมดทดสอบ/ออฟไลน์: แสดงราคาอ้างอิง THB (Google Play Billing: ${billingResult.responseCode})"
                        }
                    )
                }
                if (ready) {
                    scope.launch {
                        queryAllProducts()
                        restorePurchases(notifyUser = false)
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                _billingState.update { it.copy(isBillingConnected = false) }
            }
        })
    }

    suspend fun queryAllProducts() {
        if (!billingClient.isReady) return

        val subProducts = AppConfig.PlayBillingProductIds.SUBSCRIPTION_IDS.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val inAppProducts = AppConfig.PlayBillingProductIds.ONE_TIME_IDS.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        val priceMap = mutableMapOf<String, String>()

        val subResult = withContext(Dispatchers.IO) {
            billingClient.queryProductDetails(
                QueryProductDetailsParams.newBuilder().setProductList(subProducts).build()
            )
        }
        if (subResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            subResult.productDetailsList.orEmpty().forEach { details ->
                productDetailsMap[details.productId] = details
                val formatted = details.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
                if (!formatted.isNullOrBlank()) {
                    priceMap[details.productId] = formatted
                }
            }
        }

        val inAppResult = withContext(Dispatchers.IO) {
            billingClient.queryProductDetails(
                QueryProductDetailsParams.newBuilder().setProductList(inAppProducts).build()
            )
        }
        if (inAppResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            inAppResult.productDetailsList.orEmpty().forEach { details ->
                productDetailsMap[details.productId] = details
                val formatted = details.oneTimePurchaseOfferDetailsList
                    ?.firstOrNull()
                    ?.formattedPrice
                    ?: details.oneTimePurchaseOfferDetails?.formattedPrice
                if (!formatted.isNullOrBlank()) {
                    priceMap[details.productId] = formatted
                }
            }
        }

        if (priceMap.isNotEmpty()) {
            _billingState.update { it.copy(localizedPricesByProductId = it.localizedPricesByProductId + priceMap) }
        }
    }

    /**
     * Launches the official Google Play Billing purchase sheet for [sku].
     * If Play Store products are not yet registered/reachable (e.g. emulator/preview without Play Console),
     * gracefully falls back to emitting diagnostic guidance instead of crashing.
     */
    fun launchPurchaseFlow(activity: Activity?, sku: BillingSku) {
        if (activity == null) {
            _events.tryEmit(BillingEvent.Message("ไม่พบหน้าต่าง Activity สำหรับเปิด Google Play Billing"))
            return
        }
        if (!billingClient.isReady) {
            startConnection()
            _events.tryEmit(
                BillingEvent.Message(
                    "กำลังเชื่อมต่อ Google Play Store... (${sku.productId}) หากทดสอบใน Emulator/Preview สามารถกดเลือกแพ็กเกจด้านบนเพื่อทดสอบสิทธิ์ได้"
                )
            )
            return
        }

        val details = productDetailsMap[sku.productId]
        if (details == null) {
            scope.launch {
                queryAllProducts()
                val refreshed = productDetailsMap[sku.productId]
                if (refreshed == null) {
                    _events.tryEmit(
                        BillingEvent.Message(
                            "ยังไม่พบสินค้า ${sku.productId} บน Play Console (โปรดสร้าง Product ID ใน Play Console หรือทดสอบสิทธิ์จากปุ่มแพ็กเกจด้านบน)"
                        )
                    )
                } else {
                    launchWithProductDetails(activity, refreshed, sku)
                }
            }
            return
        }
        launchWithProductDetails(activity, details, sku)
    }

    private fun launchWithProductDetails(activity: Activity, details: ProductDetails, sku: BillingSku) {
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (sku.isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                _events.tryEmit(BillingEvent.Message("ไม่พบ Base Plan / Offer Token สำหรับ ${sku.productId}"))
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        } else {
            val oneTimeToken = details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
            if (!oneTimeToken.isNullOrBlank()) {
                productParamsBuilder.setOfferToken(oneTimeToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _events.tryEmit(
                BillingEvent.Message("เปิดหน้าชำระเงิน Google Play ไม่สำเร็จ (${result.debugMessage})")
            )
        }
    }

    /**
     * Queries active subscriptions (`SUBS`) and one-time buyouts (`INAPP`) to restore entitlements.
     */
    suspend fun restorePurchases(notifyUser: Boolean = true) {
        if (!billingClient.isReady) {
            startConnection()
            if (notifyUser) {
                _events.tryEmit(BillingEvent.Message("ไม่สามารถเชื่อมต่อ Google Play Store ในสภาพแวดล้อมปัจจุบัน"))
            }
            return
        }

        val allPurchases = mutableListOf<Purchase>()
        val subsResult = withContext(Dispatchers.IO) {
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
            )
        }
        if (subsResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            allPurchases += subsResult.purchasesList
        }

        val inAppResult = withContext(Dispatchers.IO) {
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
            )
        }
        if (inAppResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            allPurchases += inAppResult.purchasesList
        }

        processPurchases(allPurchases, notifyIfNone = notifyUser)
    }

    private suspend fun processPurchases(purchases: List<Purchase>, notifyIfNone: Boolean) {
        var highestTier: PlanTier? = null

        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        val ackResult = withContext(Dispatchers.IO) {
                            billingClient.acknowledgePurchase(ackParams)
                        }
                        if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
                            Log.w(TAG, "Acknowledge failed: ${ackResult.debugMessage}")
                            continue
                        }
                    }

                    purchase.products.forEach { productId ->
                        val tier = BillingSku.fromProductId(productId)?.targetTier
                        if (tier != null && (highestTier == null || tierPriority(tier) > tierPriority(highestTier!!))) {
                            highestTier = tier
                        }
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    _events.tryEmit(BillingEvent.Message("รายการชำระเงิน Google Play อยู่ระหว่างรอตรวจสอบ (Pending)"))
                }
                else -> Unit
            }
        }

        if (highestTier != null) {
            val tier = highestTier!!
            _events.tryEmit(
                BillingEvent.TierEntitled(
                    tier = tier,
                    message = "เปิดใช้งานแพ็กเกจ ${tier.labelTh} จาก Google Play สำเร็จแล้ว"
                )
            )
        } else if (notifyIfNone) {
            _events.tryEmit(BillingEvent.Message("ไม่พบประวัติการซื้อแพ็กเกจที่ใช้งานอยู่บนบัญชี Google Play นี้"))
        }
    }

    private fun tierPriority(tier: PlanTier): Int = when (tier) {
        PlanTier.FREE -> 0
        PlanTier.BASIC -> 1
        PlanTier.PRO -> 2
        PlanTier.LIFETIME -> 3
    }

    companion object {
        private const val TAG = "PlayBillingManager"
    }
}
