package com.example.domain.model

import com.example.config.AppConfig
import com.example.data.local.entity.UserProfileEntity

enum class PlanTier(
    val wireValue: String,
    val labelTh: String,
    val labelEn: String,
    val priceLabelTh: String,
    val priceLabelEn: String,
    val shortPriceTh: String,
    val shortPriceEn: String,
    val taglineTh: String,
    val taglineEn: String,
    val summaryTh: String,
    val summaryEn: String
) {
    FREE(
        wireValue = "free",
        labelTh = "ฟรี",
        labelEn = "Free",
        priceLabelTh = "฿0 ฟรีตลอดชีพ",
        priceLabelEn = "฿0 Free Forever",
        shortPriceTh = "฿0",
        shortPriceEn = "฿0",
        taglineTh = "คำนวณต้นทุน & GP เต็มระบบ",
        taglineEn = "Core costing & GP simulator",
        summaryTh = "คำนวณต้นทุนอาหาร + Yield % + จำลอง GP & VAT เดลิเวอรี + บันทึกในเครื่องไม่จำกัดรายการ",
        summaryEn = "Recipe Costing + Yield % + Delivery GP Simulator + Unlimited Local Data"
    ),
    BASIC(
        wireValue = "basic",
        labelTh = "พื้นฐาน",
        labelEn = "Basic",
        priceLabelTh = "฿179 / เดือน",
        priceLabelEn = "฿179 / mo",
        shortPriceTh = "฿179/ด.",
        shortPriceEn = "฿179/mo",
        taglineTh = "คลังสต็อก, สินค้า & ใบสูตร PDF",
        taglineEn = "Inventory, SKUs & Recipe PDF",
        summaryTh = "ทุกอย่างใน ฟรี + คลังสต็อกวัตถุดิบ & สินค้า + ตัดสต็อกตามสูตร + ประวัติราคา + ใบสูตร PDF + Batch Scaler",
        summaryEn = "Everything in Free + Inventory Stock & Products + Recipe Deduction + Price Alerts + Recipe PDF + Batch Scaler"
    ),
    PRO(
        wireValue = "pro",
        labelTh = "โปร",
        labelEn = "Pro",
        priceLabelTh = "฿299 / เดือน",
        priceLabelEn = "฿299 / mo",
        shortPriceTh = "฿299/ด.",
        shortPriceEn = "฿299/mo",
        taglineTh = "POS หน้าร้าน, CRM, HR & งบการเงิน",
        taglineEn = "POS, CRM, HR & P&L reports",
        summaryTh = "ทุกอย่างใน พื้นฐาน + ระบบ POS หน้าร้าน + บิลใบเสร็จ PDF + ลูกค้าสมาชิก CRM + พนักงาน & กะงาน + งบกำไรขาดทุน",
        summaryEn = "Everything in Basic + POS Counter + Receipt PDF + Customer CRM + Staff HR & Shifts + Financial Reports"
    ),
    LIFETIME(
        wireValue = "lifetime",
        labelTh = "ตลอดชีพ",
        labelEn = "Lifetime",
        priceLabelTh = "฿799 จ่ายครั้งเดียว",
        priceLabelEn = "฿799 one-time",
        shortPriceTh = "฿799 ครั้งเดียว",
        shortPriceEn = "฿799 once",
        taglineTh = "ทุกโมดูล + กำหนดสิทธิ์ & อัปเดตฟรี",
        taglineEn = "All modules + RBAC & Updates",
        summaryTh = "ซื้อขาดตลอดชีพทุกโมดูล + กำหนดสิทธิ์และ Audit Logs ขั้นสูง + สำรองข้อมูลคลาวด์ส่วนตัว + อัปเดตฟีเจอร์หลัก",
        summaryEn = "Permanent one-time buyout for every module + RBAC Permissions & Audit Logs + Personal Cloud Backup + Future updates"
    );

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn
    fun priceLabel(language: AppLanguage): String = if (language == AppLanguage.TH) priceLabelTh else priceLabelEn
    fun shortPrice(language: AppLanguage): String = if (language == AppLanguage.TH) shortPriceTh else shortPriceEn
    fun tagline(language: AppLanguage): String = if (language == AppLanguage.TH) taglineTh else taglineEn
    fun summary(language: AppLanguage): String = if (language == AppLanguage.TH) summaryTh else summaryEn

    companion object {
        @JvmField
        val PRO_MONTHLY: PlanTier = PRO

        fun fromWire(raw: String?): PlanTier = when (raw?.trim()?.lowercase()) {
            "basic" -> BASIC
            "pro", "pro_monthly" -> PRO
            "lifetime" -> LIFETIME
            else -> FREE
        }
    }
}

enum class BillingSku(
    val productId: String,
    val targetTier: PlanTier,
    val isSubscription: Boolean,
    val priceThb: Int,
    val priceLabelTh: String,
    val priceLabelEn: String
) {
    BASIC_MONTHLY(
        productId = AppConfig.PlayBillingProductIds.PLAN_BASIC_MONTHLY,
        targetTier = PlanTier.BASIC,
        isSubscription = true,
        priceThb = 179,
        priceLabelTh = "฿179 / เดือน",
        priceLabelEn = "฿179 / mo"
    ),
    PRO_MONTHLY(
        productId = AppConfig.PlayBillingProductIds.PLAN_PRO_MONTHLY,
        targetTier = PlanTier.PRO,
        isSubscription = true,
        priceThb = 299,
        priceLabelTh = "฿299 / เดือน",
        priceLabelEn = "฿299 / mo"
    ),
    LIFETIME_UNLOCK(
        productId = AppConfig.PlayBillingProductIds.PLAN_LIFETIME_ONETIME,
        targetTier = PlanTier.LIFETIME,
        isSubscription = false,
        priceThb = 799,
        priceLabelTh = "฿799 จ่ายครั้งเดียว",
        priceLabelEn = "฿799 one-time"
    );

    companion object {
        fun fromProductId(productId: String): BillingSku? = entries.firstOrNull { it.productId == productId }
    }
}

data class BillingUiState(
    val isBillingConnected: Boolean = false,
    val isLoadingProducts: Boolean = false,
    val localizedPricesByProductId: Map<String, String> = emptyMap(),
    val statusNote: String = ""
) {
    fun displayPrice(sku: BillingSku, language: AppLanguage): String {
        val storePrice = localizedPricesByProductId[sku.productId]
        if (!storePrice.isNullOrBlank()) {
            return if (sku.isSubscription) {
                if (language == AppLanguage.TH) "$storePrice/ด." else "$storePrice/mo"
            } else {
                if (language == AppLanguage.TH) "$storePrice (ครั้งเดียว)" else "$storePrice (once)"
            }
        }
        return sku.targetTier.shortPrice(language)
    }
}

/**
 * Play Billing integration boundary (zero ads SDKs).
 * Production builds attach Google Play BillingClient (`PlayBillingManager`) to fulfill [BillingSku].
 */
interface PlayBillingGateway {
    val isPlayBillingConnected: Boolean
    fun buildUpgradeIntentSummary(sku: BillingSku): String
}

object DefaultPlayBillingGateway : PlayBillingGateway {
    override val isPlayBillingConnected: Boolean = false
    override fun buildUpgradeIntentSummary(sku: BillingSku): String =
        "SKU ${sku.productId} (${sku.targetTier.labelTh} ${sku.priceLabelTh}) — พร้อมเชื่อมต่อ Google Play Billing (ไม่มีโฆษณา 100%)"
}

data class PlanFeatureMatrixRow(
    val titleTh: String,
    val titleEn: String,
    val freeAccess: Boolean,
    val basicAccess: Boolean,
    val proAccess: Boolean,
    val lifetimeAccess: Boolean,
    val freeNoteTh: String = "",
    val freeNoteEn: String = "",
    val basicNoteTh: String = "",
    val basicNoteEn: String = "",
    val proNoteTh: String = "",
    val proNoteEn: String = "",
    val lifetimeNoteTh: String = "",
    val lifetimeNoteEn: String = ""
) {
    val freeFullAccess: Boolean get() = freeAccess
    val proFullAccess: Boolean get() = proAccess
    val lifetimeFullAccess: Boolean get() = lifetimeAccess
}

data class PlanEntitlements(
    val baseTier: PlanTier,
    val effectiveTier: PlanTier,
    val isReferralProBonusActive: Boolean,
    val bonusProUntilMillis: Long,
    val maxMainMenus: Int = Int.MAX_VALUE,
    val maxIngredients: Int = Int.MAX_VALUE,
    // Free+ (Always Full Access for core recipe costing, yield % and pricing simulator without quotas)
    val canCalculateYieldAndCost: Boolean = true,
    val canUsePricingSimulator: Boolean = true,
    val canUseOfflineStorage: Boolean = true,
    // Basic+ (Stock tracking, Products, Price history, PDF recipe sheet, Batch scaler)
    val canManageInventoryAndProducts: Boolean = false,
    val canViewPriceSpikeHistory: Boolean = false,
    val canExportRecipePdf: Boolean = false,
    val canUseBatchScaler: Boolean = false,
    // Pro+ (POS, Orders, Customers CRM, Employees & HR, Payroll, Expenses, Reports)
    val canUsePosAndOrders: Boolean = false,
    val canManageCustomers: Boolean = false,
    val canManageHrAndPayroll: Boolean = false,
    val canManageExpensesAndReports: Boolean = false,
    // Lifetime (RBAC Permissions, Audit Logs, Permanent Lifetime updates)
    val canManageAdvancedPermissionsAndAudit: Boolean = false,
    val canUseCloudSync: Boolean = true,
    val includesFutureUpdates: Boolean = false
) {
    val isUnlimitedCatalog: Boolean
        get() = true

    fun canCreateMainMenu(currentMainMenuCount: Int): Boolean = true

    fun canCreateIngredient(currentIngredientCount: Int): Boolean = true

    fun remainingMenuSlots(currentMainMenuCount: Int): Int? = null

    fun remainingIngredientSlots(currentIngredientCount: Int): Int? = null

    fun isModuleAccessible(module: ShopModule): Boolean = when (module) {
        ShopModule.DASHBOARD,
        ShopModule.MENU_RECIPE,
        ShopModule.SETTINGS -> true
        ShopModule.INVENTORY,
        ShopModule.PRODUCTS -> canManageInventoryAndProducts
        ShopModule.POS,
        ShopModule.ORDERS -> canUsePosAndOrders
        ShopModule.CUSTOMERS -> canManageCustomers
        ShopModule.EMPLOYEES,
        ShopModule.ATTENDANCE,
        ShopModule.LEAVE_MANAGEMENT,
        ShopModule.PAYROLL -> canManageHrAndPayroll
        ShopModule.EXPENSES,
        ShopModule.REPORTS -> canManageExpensesAndReports
        ShopModule.PERMISSIONS,
        ShopModule.AUDIT_LOGS -> canManageAdvancedPermissionsAndAudit
    }

    fun requiredTierForModule(module: ShopModule): PlanTier = when (module) {
        ShopModule.DASHBOARD,
        ShopModule.MENU_RECIPE,
        ShopModule.SETTINGS -> PlanTier.FREE
        ShopModule.INVENTORY,
        ShopModule.PRODUCTS -> PlanTier.BASIC
        ShopModule.POS,
        ShopModule.ORDERS,
        ShopModule.CUSTOMERS,
        ShopModule.EMPLOYEES,
        ShopModule.ATTENDANCE,
        ShopModule.LEAVE_MANAGEMENT,
        ShopModule.PAYROLL,
        ShopModule.EXPENSES,
        ShopModule.REPORTS -> PlanTier.PRO
        ShopModule.PERMISSIONS,
        ShopModule.AUDIT_LOGS -> PlanTier.LIFETIME
    }
}

object PlanEntitlementsResolver {
    const val REFERRAL_BONUS_DAYS = 7L
    const val REFERRAL_BONUS_MILLIS = REFERRAL_BONUS_DAYS * 24L * 60L * 60L * 1000L

    fun resolve(
        profile: UserProfileEntity?,
        nowMillis: Long = System.currentTimeMillis()
    ): PlanEntitlements {
        val baseTier = PlanTier.fromWire(profile?.planTier)
        val bonusUntil = profile?.bonusProUntil ?: 0L
        val hasReferralBonus = (baseTier == PlanTier.FREE || baseTier == PlanTier.BASIC) && bonusUntil > nowMillis
        val effectiveTier = if (hasReferralBonus) PlanTier.PRO else baseTier

        val isBasicOrHigher = effectiveTier == PlanTier.BASIC || effectiveTier == PlanTier.PRO || effectiveTier == PlanTier.LIFETIME
        val isProOrHigher = effectiveTier == PlanTier.PRO || effectiveTier == PlanTier.LIFETIME
        val isLifetime = effectiveTier == PlanTier.LIFETIME

        return PlanEntitlements(
            baseTier = baseTier,
            effectiveTier = effectiveTier,
            isReferralProBonusActive = hasReferralBonus,
            bonusProUntilMillis = bonusUntil,
            maxMainMenus = Int.MAX_VALUE,
            maxIngredients = Int.MAX_VALUE,
            canCalculateYieldAndCost = true,
            canUsePricingSimulator = true,
            canUseOfflineStorage = true,
            canManageInventoryAndProducts = isBasicOrHigher,
            canViewPriceSpikeHistory = isBasicOrHigher,
            canExportRecipePdf = isBasicOrHigher,
            canUseBatchScaler = isBasicOrHigher,
            canUsePosAndOrders = isProOrHigher,
            canManageCustomers = isProOrHigher,
            canManageHrAndPayroll = isProOrHigher,
            canManageExpensesAndReports = isProOrHigher,
            canManageAdvancedPermissionsAndAudit = isLifetime,
            canUseCloudSync = true,
            includesFutureUpdates = isLifetime
        )
    }

    fun featureComparisonMatrix(): List<PlanFeatureMatrixRow> = listOf(
        PlanFeatureMatrixRow(
            titleTh = "คำนวณต้นทุนอาหาร + Yield %",
            titleEn = "Recipe Cost + Yield % + Margin",
            freeAccess = true,
            basicAccess = true,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "เต็มระบบ",
            freeNoteEn = "Full"
        ),
        PlanFeatureMatrixRow(
            titleTh = "จำลองราคา & GP เดลิเวอรี",
            titleEn = "Delivery GP/VAT Simulator",
            freeAccess = true,
            basicAccess = true,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "เต็มระบบ",
            freeNoteEn = "Full"
        ),
        PlanFeatureMatrixRow(
            titleTh = "สูตรอาหาร & วัตถุดิบไม่จำกัด",
            titleEn = "Unlimited Recipes & Ingredients",
            freeAccess = true,
            basicAccess = true,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "ไม่จำกัด",
            freeNoteEn = "Unlimited"
        ),
        PlanFeatureMatrixRow(
            titleTh = "คลังสต็อก & ตัดสต็อกสินค้า",
            titleEn = "Inventory Stock & Products",
            freeAccess = false,
            basicAccess = true,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "Basic+",
            freeNoteEn = "Basic+"
        ),
        PlanFeatureMatrixRow(
            titleTh = "แจ้งเตือนวัตถุดิบขึ้นราคา",
            titleEn = "Price Spike Alerts & History",
            freeAccess = false,
            basicAccess = true,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "Basic+",
            freeNoteEn = "Basic+"
        ),
        PlanFeatureMatrixRow(
            titleTh = "ใบสูตร PDF & Batch Scaler",
            titleEn = "Recipe PDF & Batch Scaler",
            freeAccess = false,
            basicAccess = true,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "Basic+",
            freeNoteEn = "Basic+"
        ),
        PlanFeatureMatrixRow(
            titleTh = "POS หน้าร้าน + PromptPay QR",
            titleEn = "POS Checkout + PromptPay QR",
            freeAccess = false,
            basicAccess = false,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "Pro+",
            freeNoteEn = "Pro+",
            basicNoteTh = "Pro+",
            basicNoteEn = "Pro+"
        ),
        PlanFeatureMatrixRow(
            titleTh = "ลูกค้าสมาชิก CRM & แต้มสะสม",
            titleEn = "Customer CRM & Loyalty",
            freeAccess = false,
            basicAccess = false,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "Pro+",
            freeNoteEn = "Pro+",
            basicNoteTh = "Pro+",
            basicNoteEn = "Pro+"
        ),
        PlanFeatureMatrixRow(
            titleTh = "พนักงาน กะงาน & เงินเดือน",
            titleEn = "Staff HR, Shifts & Payroll",
            freeAccess = false,
            basicAccess = false,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "Pro+",
            freeNoteEn = "Pro+",
            basicNoteTh = "Pro+",
            basicNoteEn = "Pro+"
        ),
        PlanFeatureMatrixRow(
            titleTh = "รายจ่าย & งบกำไรขาดทุน P&L",
            titleEn = "Expenses & P&L Reports",
            freeAccess = false,
            basicAccess = false,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "Pro+",
            freeNoteEn = "Pro+",
            basicNoteTh = "Pro+",
            basicNoteEn = "Pro+"
        ),
        PlanFeatureMatrixRow(
            titleTh = "กำหนดสิทธิ์ & Audit Logs",
            titleEn = "RBAC & Audit Logs",
            freeAccess = false,
            basicAccess = false,
            proAccess = false,
            lifetimeAccess = true,
            freeNoteTh = "Lifetime",
            freeNoteEn = "Lifetime",
            basicNoteTh = "Lifetime",
            basicNoteEn = "Lifetime",
            proNoteTh = "Lifetime",
            proNoteEn = "Lifetime"
        ),
        PlanFeatureMatrixRow(
            titleTh = "ใช้งานปราศจากโฆษณา",
            titleEn = "Ad-Free Experience",
            freeAccess = true,
            basicAccess = true,
            proAccess = true,
            lifetimeAccess = true,
            freeNoteTh = "ไม่มีโฆษณา",
            freeNoteEn = "No Ads",
            basicNoteTh = "ไม่มีโฆษณา",
            basicNoteEn = "No Ads",
            proNoteTh = "ไม่มีโฆษณา",
            proNoteEn = "No Ads",
            lifetimeNoteTh = "ไม่มีโฆษณา",
            lifetimeNoteEn = "No Ads"
        ),
        PlanFeatureMatrixRow(
            titleTh = "สิทธิ์ซื้อขาด & อัปเดตฟรี",
            titleEn = "Lifetime Ownership & Updates",
            freeAccess = false,
            basicAccess = false,
            proAccess = false,
            lifetimeAccess = true,
            freeNoteTh = "เฉพาะตลอดชีพ",
            freeNoteEn = "Lifetime Only",
            basicNoteTh = "เฉพาะตลอดชีพ",
            basicNoteEn = "Lifetime Only",
            proNoteTh = "เฉพาะตลอดชีพ",
            proNoteEn = "Lifetime Only",
            lifetimeNoteTh = "ซื้อขาดตลอดชีพ",
            lifetimeNoteEn = "One-Time Buyout"
        )
    )
}

object ReferralEngine {
    fun generateReferralCode(uidOrId: String): String {
        val clean = uidOrId.uppercase().filter { it.isLetterOrDigit() }
        val suffix = if (clean.length >= 6) clean.takeLast(6) else clean.padEnd(6, 'X')
        return "SM-$suffix"
    }

    fun normalizeCode(raw: String): String = raw.trim().uppercase()

    fun isValidCodeFormat(raw: String): Boolean {
        val normalized = normalizeCode(raw)
        return normalized.length in 5..16 && normalized.all { it.isLetterOrDigit() || it == '-' }
    }

    fun computeExtendedBonusUntil(
        currentBonusUntilMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val base = maxOf(currentBonusUntilMillis, nowMillis)
        return base + PlanEntitlementsResolver.REFERRAL_BONUS_MILLIS
    }

    fun buildInviteShareText(referralCode: String, isThai: Boolean): String {
        return if (isThai) {
            "แนะนำแอป Shop Manager (คำนวณต้นทุนสูตรอาหาร & POS ร้านค้า ไม่มีโฆษณา)! ใช้รหัสแนะนำ $referralCode เพื่อรับสิทธิ์ทดลองใช้ Pro ฟรี ${PlanEntitlementsResolver.REFERRAL_BONUS_DAYS} วัน"
        } else {
            "Try Shop Manager (Recipe Costing & POS, 100% Ad-Free)! Use referral code $referralCode to unlock a free ${PlanEntitlementsResolver.REFERRAL_BONUS_DAYS}-day Pro trial."
        }
    }
}
