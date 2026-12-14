package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AuthSessionState
import com.example.data.local.SampleDataSeeder
import com.example.data.local.SessionPreferences
import com.example.data.local.dao.MenuCostDao
import com.example.data.local.dao.ShopOperationsDao
import com.example.data.local.entity.DEFAULT_STORE_ID
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.RecommendedItemEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.remote.FirestoreSyncService
import com.example.data.remote.PersonalDriveBackupService
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.engine.InventoryStockEngine
import com.example.domain.engine.RecipeDeductionPlan
import com.example.domain.model.AppLanguage
import com.example.domain.model.MeasureUnit
import com.example.domain.model.PlanEntitlementsResolver
import com.example.domain.model.PlanTier
import com.example.domain.model.PriceImpactSummary
import com.example.domain.model.ReferralEngine
import com.example.domain.model.StockMovementType
import com.example.domain.model.StockTargetType
import com.example.domain.model.SyncStatus
import com.example.util.LocalBackupManager
import com.example.util.ShopDataPortabilityExporter
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

class PlanQuotaExceededException(message: String) : IllegalStateException(message)

sealed class SyncOutcome {
    data class Success(val pushedCount: Int, val pulledCount: Int, val conflictsCount: Int, val message: String) : SyncOutcome()
    data class Error(val message: String) : SyncOutcome()
}

class MenuCostRepository(
    private val dao: MenuCostDao,
    private val opsDao: ShopOperationsDao? = null,
    private val sessionPrefs: SessionPreferences,
    @Suppress("unused") private val firestoreSync: FirestoreSyncService? = null,
    @Suppress("unused") private val operationsRepo: ShopOperationsRepository? = null,
    private val appContext: Context? = null
) {
    private val autoBackupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var backupDebounceJob: Job? = null

    val activeProfile: Flow<UserProfileEntity?> = dao.observeActiveProfile()
    val ingredients: Flow<List<IngredientEntity>> = dao.observeIngredients()
    val menus: Flow<List<MenuEntity>> = dao.observeMenus()
    val recipeItems: Flow<List<RecipeItemEntity>> = dao.observeAllRecipeItems()
    val recentPriceHistory: Flow<List<PriceHistoryEntity>> = dao.observeRecentPriceHistory()
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val recentStockMovements: Flow<List<StockMovementEntity>> = dao.observeRecentStockMovements()
    val recommendedItems: Flow<List<RecommendedItemEntity>> = dao.observeRecommendedItems()
    val sessionFlow: Flow<AuthSessionState> = sessionPrefs.sessionFlow

    private fun scheduleAutoSaveAndDriveSync() {
        val ctx = appContext ?: return
        backupDebounceJob?.cancel()
        backupDebounceJob = autoBackupScope.launch {
            delay(500L)
            LocalBackupManager.autoSaveLocal(ctx, dao, opsDao).onSuccess { savedAt ->
                sessionPrefs.updateLastSynced(savedAt)
            }
            if (PersonalDriveBackupService.trySilentBackgroundSync(ctx, dao, opsDao)) {
                sessionPrefs.updateLastSynced(System.currentTimeMillis())
            }
        }
    }

    suspend fun initializeForUser(firebaseUser: FirebaseUser): SyncOutcome {
        SampleDataSeeder.seedIfEmpty(dao)
        opsDao?.let { SampleDataSeeder.seedDefaultRolePermissionsIfEmpty(it, firebaseUser.uid) }
        val currentSession = sessionPrefs.getSessionOnce()
        val currentProfile = dao.getActiveProfileOnce()
        val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
            ?: firebaseUser.email?.substringBefore("@")
            ?: "เจ้าของร้าน"

        val resolvedReferralCode = currentProfile?.referralCode?.takeIf { it.isNotBlank() }
            ?: ReferralEngine.generateReferralCode(firebaseUser.uid)

        val linkedProfile = (currentProfile ?: UserProfileEntity(id = firebaseUser.uid)).copy(
            id = firebaseUser.uid,
            email = firebaseUser.email.orEmpty(),
            displayName = displayName,
            isGuest = false,
            referralCode = resolvedReferralCode,
            updatedAt = System.currentTimeMillis()
        )

        val isNewAccountLink = currentSession.userId != firebaseUser.uid
        if (isNewAccountLink) {
            dao.linkGuestDataToUser(
                guestUserId = currentSession.userId,
                newUserId = firebaseUser.uid,
                newProfile = linkedProfile
            )
            opsDao?.linkGuestOperationsDataToUser(
                guestUserId = currentSession.userId,
                newUserId = firebaseUser.uid
            )
        } else {
            dao.upsertProfile(linkedProfile)
        }

        // Attempt automatic restore from personal Google Drive appDataFolder on first device login
        var restoredFromDrive = false
        val ctx = appContext
        if (ctx != null) {
            val prefs = ctx.getSharedPreferences("shop_manager_prefs", Context.MODE_PRIVATE)
            val checkedKey = "checked_drive_restore_${firebaseUser.uid}"
            if (!prefs.getBoolean(checkedKey, false)) {
                prefs.edit().putBoolean(checkedKey, true).apply()
                val restoreResult = PersonalDriveBackupService.trySilentRestoreIfAvailable(
                    context = ctx,
                    dao = dao,
                    opsDao = opsDao,
                    currentUserId = firebaseUser.uid
                )
                if (restoreResult?.isSuccess == true) {
                    restoredFromDrive = true
                }
            }
            LocalBackupManager.autoSaveLocal(ctx, dao, opsDao)
        }

        val now = System.currentTimeMillis()
        sessionPrefs.saveSession(
            AuthSessionState(
                userId = firebaseUser.uid,
                email = firebaseUser.email.orEmpty(),
                displayName = displayName,
                isGuest = false,
                accessToken = "",
                authProvider = "google",
                lastSyncedAt = now,
                languageCode = currentSession.languageCode
            )
        )
        sessionPrefs.updateLastSynced(now)

        return SyncOutcome.Success(
            pushedCount = 0,
            pulledCount = if (restoredFromDrive) 1 else 0,
            conflictsCount = 0,
            message = if (restoredFromDrive) {
                "กู้คืนข้อมูลล่าสุดจาก Google Drive ส่วนตัวสำเร็จแล้ว"
            } else {
                "บันทึกในเครื่อง & พร้อมใช้งานแบบ Local-First 100%"
            }
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        sessionPrefs.updateLanguage(language.code)
    }

    suspend fun saveIngredient(
        userId: String,
        existingId: String?,
        name: String,
        category: String,
        buyPrice: Double,
        buyQty: Double,
        buyUnit: MeasureUnit,
        yieldPercent: Double,
        minStockBaseQty: Double? = null,
        initialStockBaseQty: Double? = null
    ): PriceImpactSummary? {
        val now = System.currentTimeMillis()
        val id = existingId ?: UUID.randomUUID().toString()
        val previous = existingId?.let { dao.getIngredientById(it) }

        val costPerBase = CostCalculationEngine.calculateCostPerBaseUnit(
            buyPrice = buyPrice,
            buyQty = buyQty,
            buyUnit = buyUnit,
            yieldPercent = yieldPercent
        )

        val entity = IngredientEntity(
            id = id,
            userId = userId,
            storeId = previous?.storeId ?: DEFAULT_STORE_ID,
            name = name.trim(),
            category = category.trim().ifBlank { "วัตถุดิบทั่วไป" },
            buyPrice = buyPrice,
            buyQty = buyQty,
            buyUnit = buyUnit.code,
            yieldPercent = yieldPercent.coerceIn(1.0, 100.0),
            costPerBaseUnit = costPerBase,
            stockBaseQty = (initialStockBaseQty ?: previous?.stockBaseQty ?: 0.0).coerceAtLeast(0.0),
            minStockBaseQty = (minStockBaseQty ?: previous?.minStockBaseQty ?: 0.0).coerceAtLeast(0.0),
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = now,
            isDeleted = false
        )
        dao.upsertIngredient(entity)

        val impact = if (previous != null && abs(previous.buyPrice - buyPrice) > 0.001) {
            val history = PriceHistoryEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                storeId = entity.storeId,
                ingredientId = id,
                ingredientName = entity.name,
                oldPrice = previous.buyPrice,
                newPrice = buyPrice,
                changedAt = now
            )
            dao.insertPriceHistory(history)

            val allMenus = dao.observeMenus().first()
            val allItems = dao.observeAllRecipeItems().first().groupBy { it.menuId }
            val affected = CostCalculationEngine.findAffectedMenuNames(id, allMenus, allItems)
            PriceImpactSummary(
                ingredientId = id,
                ingredientName = entity.name,
                oldPrice = previous.buyPrice,
                newPrice = buyPrice,
                affectedMenuNames = affected
            )
        } else {
            null
        }
        scheduleAutoSaveAndDriveSync()
        return impact
    }

    suspend fun quickUpdateIngredientPrice(userId: String, ingredientId: String, newPrice: Double): PriceImpactSummary? {
        val current = dao.getIngredientById(ingredientId) ?: return null
        return saveIngredient(
            userId = userId,
            existingId = current.id,
            name = current.name,
            category = current.category,
            buyPrice = newPrice,
            buyQty = current.buyQty,
            buyUnit = MeasureUnit.fromCode(current.buyUnit),
            yieldPercent = current.yieldPercent
        )
    }

    suspend fun softDeleteIngredient(userId: String, ingredientId: String) {
        val current = dao.getIngredientById(ingredientId) ?: return
        val updated = current.copy(
            userId = userId,
            isDeleted = true,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertIngredient(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun adjustIngredientStock(
        userId: String,
        ingredientId: String,
        movementType: StockMovementType,
        inputQty: Double,
        inputUnit: MeasureUnit,
        minStockBaseQty: Double? = null,
        note: String = ""
    ): StockMovementEntity? {
        val current = dao.getIngredientById(ingredientId) ?: return null
        val now = System.currentTimeMillis()
        val buyUnit = MeasureUnit.fromCode(current.buyUnit)
        val convertedQty = InventoryStockEngine.convertToIngredientBaseQty(inputQty.coerceAtLeast(0.0), inputUnit, buyUnit)

        val newBalance = when (movementType) {
            StockMovementType.STOCK_IN -> (current.stockBaseQty + convertedQty).coerceAtLeast(0.0)
            StockMovementType.STOCK_OUT, StockMovementType.RECIPE_DEDUCTION ->
                (current.stockBaseQty - convertedQty).coerceAtLeast(0.0)
            StockMovementType.ADJUSTMENT -> convertedQty.coerceAtLeast(0.0)
        }
        val delta = newBalance - current.stockBaseQty
        val updatedIng = current.copy(
            userId = userId,
            stockBaseQty = newBalance,
            minStockBaseQty = (minStockBaseQty ?: current.minStockBaseQty).coerceAtLeast(0.0),
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = now
        )
        val movement = StockMovementEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = current.storeId.ifBlank { DEFAULT_STORE_ID },
            targetType = StockTargetType.INGREDIENT.wireValue,
            targetId = current.id,
            targetName = current.name,
            movementType = movementType.wireValue,
            quantityDeltaBase = delta,
            balanceAfterBase = newBalance,
            unitCode = buyUnit.baseCode,
            unitCostAtTime = current.costPerBaseUnit,
            note = note.trim().take(240),
            syncStatus = SyncStatus.SYNCED.name,
            createdAt = now
        )
        dao.applyIngredientStockUpdatesAndMovements(listOf(updatedIng), listOf(movement))
        scheduleAutoSaveAndDriveSync()
        return movement
    }

    suspend fun deductStockForMenu(
        userId: String,
        menuId: String,
        portions: Double,
        note: String = ""
    ): RecipeDeductionPlan? {
        val menu = dao.getMenuById(menuId) ?: return null
        val allIngredients = dao.observeIngredients().first()
        val allMenus = dao.observeMenus().first()
        val allItems = dao.observeAllRecipeItems().first()

        val plan = InventoryStockEngine.buildRecipeDeductionPlan(
            menu = menu,
            portions = portions,
            ingredientsById = allIngredients.associateBy { it.id },
            menusById = allMenus.associateBy { it.id },
            allItemsByMenuId = allItems.groupBy { it.menuId }
        )
        if (plan.lines.isEmpty()) return plan

        val now = System.currentTimeMillis()
        val updatedIngs = mutableListOf<IngredientEntity>()
        val movements = mutableListOf<StockMovementEntity>()
        val resolvedNote = note.trim().ifBlank { "ตัดสต็อกตามสูตร ${menu.name} (${portions} ที่)" }.take(240)

        plan.lines.forEach { line ->
            val updatedIng = line.ingredient.copy(
                userId = userId,
                stockBaseQty = line.resultingBaseQty,
                syncStatus = SyncStatus.SYNCED.name,
                updatedAt = now
            )
            val delta = line.resultingBaseQty - line.currentBaseQty
            val movement = StockMovementEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                storeId = line.ingredient.storeId.ifBlank { DEFAULT_STORE_ID },
                targetType = StockTargetType.INGREDIENT.wireValue,
                targetId = line.ingredient.id,
                targetName = line.ingredient.name,
                movementType = StockMovementType.RECIPE_DEDUCTION.wireValue,
                quantityDeltaBase = delta,
                balanceAfterBase = line.resultingBaseQty,
                unitCode = line.unitCode,
                unitCostAtTime = line.ingredient.costPerBaseUnit,
                note = resolvedNote,
                referenceMenuId = menu.id,
                syncStatus = SyncStatus.SYNCED.name,
                createdAt = now
            )
            updatedIngs += updatedIng
            movements += movement
        }

        dao.applyIngredientStockUpdatesAndMovements(updatedIngs, movements)
        scheduleAutoSaveAndDriveSync()
        return plan
    }

    suspend fun saveProduct(
        userId: String,
        existingId: String?,
        sku: String,
        barcode: String,
        name: String,
        category: String,
        linkedMenuId: String?,
        sellingPrice: Double,
        costPrice: Double,
        stockUnit: String,
        currentStock: Double,
        minStockThreshold: Double,
        trackStock: Boolean
    ): ProductEntity {
        val now = System.currentTimeMillis()
        val id = existingId ?: UUID.randomUUID().toString()
        val previous = existingId?.let { dao.getProductById(it) }
        val entity = ProductEntity(
            id = id,
            userId = userId,
            storeId = previous?.storeId ?: DEFAULT_STORE_ID,
            sku = sku.trim(),
            barcode = barcode.trim(),
            name = name.trim(),
            category = category.trim().ifBlank { "สินค้าทั่วไป" },
            linkedMenuId = linkedMenuId?.takeIf { it.isNotBlank() },
            sellingPrice = sellingPrice.coerceAtLeast(0.0),
            costPrice = costPrice.coerceAtLeast(0.0),
            stockUnit = stockUnit.trim().ifBlank { "ชิ้น" },
            currentStock = currentStock.coerceAtLeast(0.0),
            minStockThreshold = minStockThreshold.coerceAtLeast(0.0),
            trackStock = trackStock,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = now,
            isDeleted = false
        )
        dao.upsertProduct(entity)
        scheduleAutoSaveAndDriveSync()
        return entity
    }

    suspend fun softDeleteProduct(userId: String, productId: String) {
        val current = dao.getProductById(productId) ?: return
        val updated = current.copy(
            userId = userId,
            isDeleted = true,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProduct(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun adjustProductStock(
        userId: String,
        productId: String,
        movementType: StockMovementType,
        qty: Double,
        unitCostAtTime: Double,
        note: String = ""
    ): StockMovementEntity? {
        val current = dao.getProductById(productId) ?: return null
        val now = System.currentTimeMillis()
        val safeQty = qty.coerceAtLeast(0.0)
        val newBalance = when (movementType) {
            StockMovementType.STOCK_IN -> (current.currentStock + safeQty).coerceAtLeast(0.0)
            StockMovementType.STOCK_OUT, StockMovementType.RECIPE_DEDUCTION ->
                (current.currentStock - safeQty).coerceAtLeast(0.0)
            StockMovementType.ADJUSTMENT -> safeQty
        }
        val delta = newBalance - current.currentStock
        val updatedProd = current.copy(
            userId = userId,
            currentStock = newBalance,
            trackStock = true,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = now
        )
        val movement = StockMovementEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = current.storeId.ifBlank { DEFAULT_STORE_ID },
            targetType = StockTargetType.PRODUCT.wireValue,
            targetId = current.id,
            targetName = current.name,
            movementType = movementType.wireValue,
            quantityDeltaBase = delta,
            balanceAfterBase = newBalance,
            unitCode = current.stockUnit.ifBlank { "ชิ้น" },
            unitCostAtTime = unitCostAtTime.coerceAtLeast(0.0),
            note = note.trim().take(240),
            syncStatus = SyncStatus.SYNCED.name,
            createdAt = now
        )
        dao.applyProductStockUpdateAndMovement(updatedProd, movement)
        scheduleAutoSaveAndDriveSync()
        return movement
    }

    suspend fun saveMenu(userId: String, menu: MenuEntity): MenuEntity {
        val updated = menu.copy(
            userId = userId,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertMenu(updated)
        scheduleAutoSaveAndDriveSync()
        return updated
    }

    suspend fun createMenu(
        userId: String,
        name: String,
        category: String,
        sellingPrice: Double,
        isSubRecipe: Boolean,
        subRecipeYieldQty: Double = 500.0,
        subRecipeYieldUnit: String = MeasureUnit.G.code
    ): MenuEntity {
        val profile = dao.getActiveProfileOnce()
        val gp = profile?.defaultGpPercent ?: 30.0
        val vat = profile?.defaultVatPercent ?: 7.0
        val overhead = profile?.defaultOverheadPercent ?: 10.0
        val targetFc = profile?.targetFoodCostPercent ?: 35.0
        val effectiveRate = (gp / 100.0) * (1.0 + vat / 100.0)
        val defaultDelivery = if (sellingPrice > 0.0 && (1.0 - effectiveRate) > 0.0) {
            kotlin.math.ceil(sellingPrice / (1.0 - effectiveRate))
        } else {
            0.0
        }

        val menu = MenuEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            name = name.trim(),
            category = category.trim().ifBlank { if (isSubRecipe) "สูตรย่อย" else "เมนูหลัก" },
            sellingPrice = if (isSubRecipe) 0.0 else sellingPrice,
            deliveryPrice = if (isSubRecipe) 0.0 else defaultDelivery,
            gpPercent = gp,
            vatPercent = vat,
            overheadPercent = overhead,
            targetFoodCostPercent = targetFc,
            isSubRecipe = isSubRecipe,
            subRecipeYieldQty = subRecipeYieldQty.coerceAtLeast(1.0),
            subRecipeYieldUnit = subRecipeYieldUnit,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertMenu(menu)
        scheduleAutoSaveAndDriveSync()
        return menu
    }

    suspend fun softDeleteMenu(userId: String, menuId: String) {
        val menu = dao.getMenuById(menuId) ?: return
        val updated = menu.copy(
            userId = userId,
            isDeleted = true,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertMenu(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun saveRecipeItem(userId: String, item: RecipeItemEntity) {
        val updated = item.copy(
            userId = userId,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertRecipeItem(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun softDeleteRecipeItem(userId: String, item: RecipeItemEntity) {
        val updated = item.copy(
            userId = userId,
            isDeleted = true,
            syncStatus = SyncStatus.SYNCED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertRecipeItem(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun savePersonalProfile(userId: String, displayName: String, email: String) {
        val current = dao.getActiveProfileOnce() ?: UserProfileEntity(id = userId)
        val updated = current.copy(
            id = userId,
            displayName = displayName.trim().ifBlank { "เจ้าของร้าน" },
            email = email.trim(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun saveShopProfile(
        userId: String,
        storeName: String,
        storeId: String,
        storeAddress: String,
        storePhone: String,
        promptPayId: String
    ) {
        val current = dao.getActiveProfileOnce() ?: UserProfileEntity(id = userId)
        val updated = current.copy(
            id = userId,
            storeName = storeName.trim().ifBlank { "ร้านของฉัน" },
            storeId = storeId.trim().ifBlank { DEFAULT_STORE_ID },
            storeAddress = storeAddress.trim(),
            storePhone = storePhone.trim(),
            promptPayId = promptPayId.trim(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun updateBusinessDefaults(
        userId: String,
        gpPercent: Double,
        vatPercent: Double,
        overheadPercent: Double,
        targetFoodCostPercent: Double
    ) {
        val current = dao.getActiveProfileOnce() ?: UserProfileEntity(id = userId)
        val updated = current.copy(
            id = userId,
            defaultGpPercent = gpPercent.coerceIn(0.0, 95.0),
            defaultVatPercent = vatPercent.coerceIn(0.0, 100.0),
            defaultOverheadPercent = overheadPercent.coerceIn(0.0, 200.0),
            targetFoodCostPercent = targetFoodCostPercent.coerceIn(5.0, 95.0),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun switchSimulatedPlanTier(userId: String, tier: PlanTier) {
        val current = dao.getActiveProfileOnce() ?: UserProfileEntity(id = userId)
        val code = current.referralCode.ifBlank { ReferralEngine.generateReferralCode(userId) }
        val updated = current.copy(
            id = userId,
            planTier = tier.wireValue,
            referralCode = code,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun applyPlanEntitlementFromPlayBilling(userId: String, tier: PlanTier) {
        val current = dao.getActiveProfileOnce() ?: UserProfileEntity(id = userId)
        val code = current.referralCode.ifBlank { ReferralEngine.generateReferralCode(userId) }
        val updated = current.copy(
            id = userId,
            planTier = tier.wireValue,
            referralCode = code,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        scheduleAutoSaveAndDriveSync()
    }

    suspend fun applyReferralCode(userId: String, rawCode: String): Result<String> {
        val code = ReferralEngine.normalizeCode(rawCode)
        if (!ReferralEngine.isValidCodeFormat(code)) {
            return Result.failure(IllegalArgumentException("รูปแบบรหัสแนะนำไม่ถูกต้อง (เช่น SM-XXXXXX)"))
        }
        val current = dao.getActiveProfileOnce() ?: UserProfileEntity(
            id = userId,
            referralCode = ReferralEngine.generateReferralCode(userId)
        )
        val ownCode = current.referralCode.ifBlank { ReferralEngine.generateReferralCode(userId) }
        if (code.equals(ownCode, ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("ไม่สามารถใช้รหัสแนะนำของตนเองได้"))
        }
        if (current.referredBy.isNotBlank()) {
            return Result.failure(IllegalStateException("บัญชีนี้ใช้รหัสแนะนำแล้ว (${current.referredBy})"))
        }
        val now = System.currentTimeMillis()
        val newBonusUntil = ReferralEngine.computeExtendedBonusUntil(current.bonusProUntil, now)
        val updated = current.copy(
            id = userId,
            referralCode = ownCode,
            referredBy = code,
            bonusProUntil = newBonusUntil,
            updatedAt = now
        )
        dao.upsertProfile(updated)
        scheduleAutoSaveAndDriveSync()
        return Result.success(
            "รับสิทธิ์ทดลองใช้ Pro ฟรี ${PlanEntitlementsResolver.REFERRAL_BONUS_DAYS} วัน จากรหัส $code เรียบร้อยแล้ว!"
        )
    }

    suspend fun syncTwoWay(@Suppress("UNUSED_PARAMETER") userId: String): SyncOutcome {
        val ctx = appContext
        val now = System.currentTimeMillis()
        if (ctx != null) {
            LocalBackupManager.autoSaveLocal(ctx, dao, opsDao)
            val driveSynced = PersonalDriveBackupService.trySilentBackgroundSync(ctx, dao, opsDao)
            sessionPrefs.updateLastSynced(now)
            return SyncOutcome.Success(
                pushedCount = if (driveSynced) 1 else 0,
                pulledCount = 0,
                conflictsCount = 0,
                message = if (driveSynced) {
                    "บันทึกในเครื่อง & อัปโหลดขึ้น Google Drive (appDataFolder) สำเร็จ"
                } else {
                    "บันทึกข้อมูลในเครื่องอัตโนมัติเรียบร้อยแล้ว (Local-First)"
                }
            )
        }
        sessionPrefs.updateLastSynced(now)
        return SyncOutcome.Success(
            pushedCount = 0,
            pulledCount = 0,
            conflictsCount = 0,
            message = "บันทึกข้อมูลในเครื่องเรียบร้อยแล้ว"
        )
    }

    suspend fun syncToPersonalDrive(context: Context, accessToken: String): Result<Long> {
        LocalBackupManager.autoSaveLocal(context, dao, opsDao)
        return PersonalDriveBackupService.syncToPersonalDrive(context, accessToken, dao, opsDao).onSuccess { ts ->
            sessionPrefs.updateLastSynced(ts)
        }
    }

    suspend fun restoreFromPersonalDrive(context: Context, accessToken: String, userId: String): Result<Long> {
        return PersonalDriveBackupService.restoreFromPersonalDrive(context, accessToken, dao, opsDao, userId).onSuccess {
            val now = System.currentTimeMillis()
            LocalBackupManager.autoSaveLocal(context, dao, opsDao)
            sessionPrefs.updateLastSynced(now)
        }
    }

    suspend fun exportBackupToFileUri(context: Context, uri: Uri): Result<Unit> {
        return LocalBackupManager.saveBackupToFileUri(context, uri, dao, opsDao)
    }

    suspend fun exportPortabilityCsvToFileUri(context: Context, uri: Uri): Result<Unit> {
        return ShopDataPortabilityExporter.exportAllDataAsCsvToUri(context, uri, dao, opsDao)
    }

    suspend fun restoreFromFileUri(context: Context, uri: Uri, userId: String): Result<Unit> {
        return LocalBackupManager.restoreFromFileUri(context, uri, dao, opsDao, userId).map { Unit }
    }

    suspend fun resolveAllConflictsPreferLocal(@Suppress("UNUSED_PARAMETER") userId: String): SyncOutcome {
        sessionPrefs.updateLastSynced(System.currentTimeMillis())
        return SyncOutcome.Success(0, 0, 0, "ข้อมูลในเครื่องเป็นปัจจุบันที่สุดแล้ว")
    }
}
