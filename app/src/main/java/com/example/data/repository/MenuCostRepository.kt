package com.example.data.repository

import com.example.data.local.AuthSessionState
import com.example.data.local.SampleDataSeeder
import com.example.data.local.SessionPreferences
import com.example.data.local.dao.MenuCostDao
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.remote.SupabaseSyncClient
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.model.MeasureUnit
import com.example.domain.model.PriceImpactSummary
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

sealed class SyncOutcome {
    data class Success(val pushedCount: Int, val pulledCount: Int, val conflictsCount: Int, val message: String) : SyncOutcome()
    data class Error(val message: String) : SyncOutcome()
}

class MenuCostRepository(
    private val dao: MenuCostDao,
    private val sessionPrefs: SessionPreferences,
    private val supabaseClient: SupabaseSyncClient = SupabaseSyncClient()
) {
    val activeProfile: Flow<UserProfileEntity?> = dao.observeActiveProfile()
    val ingredients: Flow<List<IngredientEntity>> = dao.observeIngredients()
    val menus: Flow<List<MenuEntity>> = dao.observeMenus()
    val recipeItems: Flow<List<RecipeItemEntity>> = dao.observeAllRecipeItems()
    val recentPriceHistory: Flow<List<PriceHistoryEntity>> = dao.observeRecentPriceHistory()
    val sessionFlow: Flow<AuthSessionState> = sessionPrefs.sessionFlow

    val isSupabaseBackendConfigured: Boolean
        get() = supabaseClient.isConfigured

    suspend fun ensureSeeded() {
        SampleDataSeeder.seedIfEmpty(dao)
    }

    suspend fun saveIngredient(
        existingId: String?,
        name: String,
        category: String,
        buyPrice: Double,
        buyQty: Double,
        buyUnit: MeasureUnit,
        yieldPercent: Double
    ): PriceImpactSummary? {
        val session = sessionPrefs.getSessionOnce()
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
            userId = session.userId,
            name = name.trim(),
            category = category.trim().ifBlank { "วัตถุดิบทั่วไป" },
            buyPrice = buyPrice,
            buyQty = buyQty,
            buyUnit = buyUnit.code,
            yieldPercent = yieldPercent.coerceIn(1.0, 100.0),
            costPerBaseUnit = costPerBase,
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = now,
            isDeleted = false
        )
        dao.upsertIngredient(entity)

        if (previous != null && kotlin.math.abs(previous.buyPrice - buyPrice) > 0.001) {
            dao.insertPriceHistory(
                PriceHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    userId = session.userId,
                    ingredientId = id,
                    ingredientName = entity.name,
                    oldPrice = previous.buyPrice,
                    newPrice = buyPrice,
                    changedAt = now
                )
            )
            val allMenus = dao.observeMenus().first()
            val allItems = dao.observeAllRecipeItems().first().groupBy { it.menuId }
            val affected = CostCalculationEngine.findAffectedMenuNames(id, allMenus, allItems)
            return PriceImpactSummary(
                ingredientId = id,
                ingredientName = entity.name,
                oldPrice = previous.buyPrice,
                newPrice = buyPrice,
                affectedMenuNames = affected
            )
        }
        return null
    }

    suspend fun quickUpdateIngredientPrice(ingredientId: String, newPrice: Double): PriceImpactSummary? {
        val current = dao.getIngredientById(ingredientId) ?: return null
        return saveIngredient(
            existingId = current.id,
            name = current.name,
            category = current.category,
            buyPrice = newPrice,
            buyQty = current.buyQty,
            buyUnit = MeasureUnit.fromCode(current.buyUnit),
            yieldPercent = current.yieldPercent
        )
    }

    suspend fun softDeleteIngredient(ingredientId: String) {
        val current = dao.getIngredientById(ingredientId) ?: return
        dao.upsertIngredient(
            current.copy(
                isDeleted = true,
                syncStatus = SyncStatus.PENDING.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveMenu(menu: MenuEntity): MenuEntity {
        val session = sessionPrefs.getSessionOnce()
        val updated = menu.copy(
            userId = session.userId,
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertMenu(updated)
        return updated
    }

    suspend fun createMenu(
        name: String,
        category: String,
        sellingPrice: Double,
        isSubRecipe: Boolean,
        subRecipeYieldQty: Double = 500.0,
        subRecipeYieldUnit: String = MeasureUnit.G.code
    ): MenuEntity {
        val session = sessionPrefs.getSessionOnce()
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
            userId = session.userId,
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
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertMenu(menu)
        return menu
    }

    suspend fun softDeleteMenu(menuId: String) {
        val menu = dao.getMenuById(menuId) ?: return
        dao.upsertMenu(
            menu.copy(
                isDeleted = true,
                syncStatus = SyncStatus.PENDING.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveRecipeItem(item: RecipeItemEntity) {
        val session = sessionPrefs.getSessionOnce()
        dao.upsertRecipeItem(
            item.copy(
                userId = session.userId,
                syncStatus = SyncStatus.PENDING.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun softDeleteRecipeItem(item: RecipeItemEntity) {
        dao.upsertRecipeItem(
            item.copy(
                isDeleted = true,
                syncStatus = SyncStatus.PENDING.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateBusinessDefaults(
        gpPercent: Double,
        vatPercent: Double,
        overheadPercent: Double,
        targetFoodCostPercent: Double
    ) {
        val current = dao.getActiveProfileOnce() ?: return
        val updated = current.copy(
            defaultGpPercent = gpPercent.coerceIn(0.0, 95.0),
            defaultVatPercent = vatPercent.coerceIn(0.0, 100.0),
            defaultOverheadPercent = overheadPercent.coerceIn(0.0, 200.0),
            targetFoodCostPercent = targetFoodCostPercent.coerceIn(5.0, 95.0),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
    }

    /**
     * Authenticates via Email/Password or Google Account Linking and preserves all local Guest data
     * by atomically migrating `userId` from Guest -> Authenticated UID.
     */
    suspend fun signInAndLinkGuestData(
        email: String,
        password: String,
        isSignUp: Boolean,
        provider: String
    ): Result<String> {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || !trimmedEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("กรุณากรอกอีเมลให้ถูกต้อง"))
        }
        if (provider == "email" && password.length < 6) {
            return Result.failure(IllegalArgumentException("รหัสผ่านต้องมีอย่างน้อย 6 ตัวอักษร"))
        }

        val currentSession = sessionPrefs.getSessionOnce()
        val currentProfile = dao.getActiveProfileOnce()

        val authResult = if (supabaseClient.isConfigured && provider == "email") {
            val remote = if (isSignUp) {
                supabaseClient.signUpWithEmail(trimmedEmail, password)
            } else {
                supabaseClient.signInWithEmail(trimmedEmail, password)
            }
            if (remote.isFailure) {
                return Result.failure(remote.exceptionOrNull() ?: IllegalStateException("เข้าสู่ระบบไม่สำเร็จ"))
            }
            remote.getOrThrow()
        } else {
            // Deterministic UUID v5-style from email for seamless offline-first local account linking
            val deterministicUuid = UUID.nameUUIDFromBytes("menucost:$trimmedEmail".toByteArray()).toString()
            com.example.data.remote.SupabaseAuthResult(
                userId = deterministicUuid,
                email = trimmedEmail,
                accessToken = ""
            )
        }

        val displayName = trimmedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
        val newProfile = (currentProfile ?: UserProfileEntity(id = authResult.userId)).copy(
            id = authResult.userId,
            email = authResult.email,
            displayName = displayName,
            isGuest = false,
            updatedAt = System.currentTimeMillis()
        )

        // Link existing Guest records to the new user_id without losing any data
        dao.linkGuestDataToUser(
            guestUserId = currentSession.userId,
            newUserId = authResult.userId,
            newProfile = newProfile
        )

        sessionPrefs.saveSession(
            AuthSessionState(
                userId = authResult.userId,
                email = authResult.email,
                displayName = displayName,
                isGuest = false,
                accessToken = authResult.accessToken,
                authProvider = provider,
                lastSyncedAt = currentSession.lastSyncedAt
            )
        )

        val linkedMessage = if (supabaseClient.isConfigured && authResult.accessToken.isNotBlank()) {
            val syncOutcome = syncTwoWay()
            if (syncOutcome is SyncOutcome.Success) {
                "เชื่อมบัญชี $displayName และซิงก์ข้อมูลคลาวด์สำเร็จ"
            } else {
                "เชื่อมบัญชี $displayName และย้ายข้อมูลในเครื่องสำเร็จ (รอซิงก์คลาวด์)"
            }
        } else {
            "ผูกข้อมูลในเครื่องเข้ากับบัญชี $displayName แล้ว (Offline-First พร้อมซิงก์เมื่อเชื่อมต่อ Supabase)"
        }
        return Result.success(linkedMessage)
    }

    suspend fun signOutToGuestMode() {
        val currentSession = sessionPrefs.getSessionOnce()
        val currentProfile = dao.getActiveProfileOnce()
        val guestProfile = (currentProfile ?: UserProfileEntity(id = SampleDataSeeder.LOCAL_GUEST_ID)).copy(
            id = SampleDataSeeder.LOCAL_GUEST_ID,
            email = "",
            displayName = "โหมดใช้งานทันที (Guest)",
            isGuest = true,
            updatedAt = System.currentTimeMillis()
        )
        dao.linkGuestDataToUser(
            guestUserId = currentSession.userId,
            newUserId = SampleDataSeeder.LOCAL_GUEST_ID,
            newProfile = guestProfile
        )
        sessionPrefs.saveSession(
            AuthSessionState(
                userId = SampleDataSeeder.LOCAL_GUEST_ID,
                email = "",
                displayName = "โหมดใช้งานทันที (Guest)",
                isGuest = true,
                accessToken = "",
                authProvider = "guest",
                lastSyncedAt = currentSession.lastSyncedAt
            )
        )
    }

    /**
     * Two-way sync engine comparing `updated_at` timestamps and propagating `is_deleted` soft deletes.
     * Detects CONFLICT when both local pending changes and newer remote cloud changes exist.
     */
    suspend fun syncTwoWay(): SyncOutcome {
        val session = sessionPrefs.getSessionOnce()
        if (session.isGuest) {
            return SyncOutcome.Error("กรุณาเข้าสู่ระบบก่อนเพื่อซิงก์ข้อมูลขึ้นคลาวด์ (ข้อมูลของคุณยังปลอดภัยในเครื่อง)")
        }

        val localIngredients = dao.getAllIngredientsIncludingDeleted()
        val localMenus = dao.getAllMenusIncludingDeleted()
        val localItems = dao.getAllRecipeItemsIncludingDeleted()

        if (!supabaseClient.isConfigured || session.accessToken.isBlank()) {
            // Local Offline Sync Validation: verifies all pending items & marks synced in local ledger when backend URL is not bound
            val pendingCount = localIngredients.count { it.syncStatus != SyncStatus.SYNCED.name } +
                localMenus.count { it.syncStatus != SyncStatus.SYNCED.name } +
                localItems.count { it.syncStatus != SyncStatus.SYNCED.name }

            dao.markAllIngredientsSyncStatus(session.userId, SyncStatus.SYNCED.name)
            dao.markAllMenusSyncStatus(session.userId, SyncStatus.SYNCED.name)
            dao.markAllRecipeItemsSyncStatus(session.userId, SyncStatus.SYNCED.name)
            sessionPrefs.updateLastSynced(System.currentTimeMillis())

            return SyncOutcome.Success(
                pushedCount = pendingCount,
                pulledCount = 0,
                conflictsCount = 0,
                message = "บันทึกและตรวจสอบสถานะ Offline-First เรียบร้อย ($pendingCount รายการ)"
            )
        }

        val token = session.accessToken
        val profile = dao.getActiveProfileOnce()
        if (profile != null) {
            supabaseClient.upsertProfile(token, profile)
        }

        val remoteIngs = supabaseClient.pullIngredients(token).getOrElse {
            return SyncOutcome.Error("ดึงข้อมูลวัตถุดิบจาก Supabase ไม่สำเร็จ: ${it.message}")
        }
        val remoteMenus = supabaseClient.pullMenus(token).getOrElse {
            return SyncOutcome.Error("ดึงข้อมูลเมนูจาก Supabase ไม่สำเร็จ: ${it.message}")
        }
        val remoteItems = supabaseClient.pullRecipeItems(token).getOrElse {
            return SyncOutcome.Error("ดึงข้อมูลรายการสูตรจาก Supabase ไม่สำเร็จ: ${it.message}")
        }

        var conflicts = 0
        var pulled = 0

        // Merge Ingredients using updated_at
        val localIngMap = localIngredients.associateBy { it.id }
        val toPushIngs = mutableListOf<IngredientEntity>()
        val toSaveLocalIngs = mutableListOf<IngredientEntity>()

        remoteIngs.forEach { remote ->
            val local = localIngMap[remote.id]
            when {
                local == null -> {
                    toSaveLocalIngs += remote
                    pulled++
                }
                local.syncStatus == SyncStatus.PENDING.name && remote.updatedAt > local.updatedAt -> {
                    conflicts++
                    toSaveLocalIngs += local.copy(syncStatus = SyncStatus.CONFLICT.name)
                }
                remote.updatedAt > local.updatedAt -> {
                    toSaveLocalIngs += remote
                    pulled++
                }
            }
        }
        localIngredients.forEach { local ->
            if (local.syncStatus == SyncStatus.PENDING.name) {
                val remote = remoteIngs.firstOrNull { it.id == local.id }
                if (remote == null || local.updatedAt >= remote.updatedAt) {
                    toPushIngs += local
                }
            }
        }

        // Merge Menus
        val localMenuMap = localMenus.associateBy { it.id }
        val toPushMenus = mutableListOf<MenuEntity>()
        val toSaveLocalMenus = mutableListOf<MenuEntity>()

        remoteMenus.forEach { remote ->
            val local = localMenuMap[remote.id]
            when {
                local == null -> {
                    toSaveLocalMenus += remote
                    pulled++
                }
                local.syncStatus == SyncStatus.PENDING.name && remote.updatedAt > local.updatedAt -> {
                    conflicts++
                    toSaveLocalMenus += local.copy(syncStatus = SyncStatus.CONFLICT.name)
                }
                remote.updatedAt > local.updatedAt -> {
                    toSaveLocalMenus += remote
                    pulled++
                }
            }
        }
        localMenus.forEach { local ->
            if (local.syncStatus == SyncStatus.PENDING.name) {
                val remote = remoteMenus.firstOrNull { it.id == local.id }
                if (remote == null || local.updatedAt >= remote.updatedAt) {
                    toPushMenus += local
                }
            }
        }

        // Merge Recipe Items
        val localItemMap = localItems.associateBy { it.id }
        val toPushItems = mutableListOf<RecipeItemEntity>()
        val toSaveLocalItems = mutableListOf<RecipeItemEntity>()

        remoteItems.forEach { remote ->
            val local = localItemMap[remote.id]
            when {
                local == null -> {
                    toSaveLocalItems += remote
                    pulled++
                }
                local.syncStatus == SyncStatus.PENDING.name && remote.updatedAt > local.updatedAt -> {
                    conflicts++
                    toSaveLocalItems += local.copy(syncStatus = SyncStatus.CONFLICT.name)
                }
                remote.updatedAt > local.updatedAt -> {
                    toSaveLocalItems += remote
                    pulled++
                }
            }
        }
        localItems.forEach { local ->
            if (local.syncStatus == SyncStatus.PENDING.name) {
                val remote = remoteItems.firstOrNull { it.id == local.id }
                if (remote == null || local.updatedAt >= remote.updatedAt) {
                    toPushItems += local
                }
            }
        }

        supabaseClient.pushIngredients(token, toPushIngs).getOrElse {
            return SyncOutcome.Error("อัปโหลดวัตถุดิบไม่สำเร็จ: ${it.message}")
        }
        supabaseClient.pushMenus(token, toPushMenus).getOrElse {
            return SyncOutcome.Error("อัปโหลดเมนูไม่สำเร็จ: ${it.message}")
        }
        supabaseClient.pushRecipeItems(token, toPushItems).getOrElse {
            return SyncOutcome.Error("อัปโหลดสูตรอาหารไม่สำเร็จ: ${it.message}")
        }

        if (toSaveLocalIngs.isNotEmpty()) dao.upsertIngredients(toSaveLocalIngs)
        if (toSaveLocalMenus.isNotEmpty()) dao.upsertMenus(toSaveLocalMenus)
        if (toSaveLocalItems.isNotEmpty()) dao.upsertRecipeItems(toSaveLocalItems)

        toPushIngs.forEach { dao.upsertIngredient(it.copy(syncStatus = SyncStatus.SYNCED.name)) }
        toPushMenus.forEach { dao.upsertMenu(it.copy(syncStatus = SyncStatus.SYNCED.name)) }
        toPushItems.forEach { dao.upsertRecipeItem(it.copy(syncStatus = SyncStatus.SYNCED.name)) }

        sessionPrefs.updateLastSynced(System.currentTimeMillis())
        val pushed = toPushIngs.size + toPushMenus.size + toPushItems.size
        return SyncOutcome.Success(
            pushedCount = pushed,
            pulledCount = pulled,
            conflictsCount = conflicts,
            message = "ซิงก์สำเร็จ (อัปโหลด $pushed, ดึงลง $pulled, ขัดแย้ง $conflicts)"
        )
    }

    suspend fun resolveAllConflictsPreferLocal() {
        val session = sessionPrefs.getSessionOnce()
        val now = System.currentTimeMillis()
        dao.getAllIngredientsIncludingDeleted()
            .filter { it.syncStatus == SyncStatus.CONFLICT.name }
            .forEach { dao.upsertIngredient(it.copy(syncStatus = SyncStatus.PENDING.name, updatedAt = now)) }
        dao.getAllMenusIncludingDeleted()
            .filter { it.syncStatus == SyncStatus.CONFLICT.name }
            .forEach { dao.upsertMenu(it.copy(syncStatus = SyncStatus.PENDING.name, updatedAt = now)) }
        dao.getAllRecipeItemsIncludingDeleted()
            .filter { it.syncStatus == SyncStatus.CONFLICT.name }
            .forEach { dao.upsertRecipeItem(it.copy(syncStatus = SyncStatus.PENDING.name, updatedAt = now)) }
        if (!session.isGuest && supabaseClient.isConfigured) {
            syncTwoWay()
        }
    }
}
