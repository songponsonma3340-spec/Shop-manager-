package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MenuCostApp
import com.example.data.local.AuthSessionState
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.repository.SyncOutcome
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.model.MeasureUnit
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.PriceImpactSummary
import com.example.domain.model.ProfitHealth
import com.example.domain.model.RecipeItemType
import com.example.domain.model.SyncStatus
import com.example.util.RecipePdfExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppTab(val labelTh: String) {
    DASHBOARD("ภาพรวม"),
    MENUS("เมนู"),
    INGREDIENTS("วัตถุดิบ"),
    SETTINGS("ตั้งค่า")
}

data class MenuCostUiState(
    val isLoading: Boolean = true,
    val selectedTab: AppTab = AppTab.DASHBOARD,
    val activeMenuDetailId: String? = null,
    val session: AuthSessionState = AuthSessionState(),
    val profile: UserProfileEntity? = null,
    val menus: List<MenuEntity> = emptyList(),
    val ingredients: List<IngredientEntity> = emptyList(),
    val recipeItemsByMenuId: Map<String, List<RecipeItemEntity>> = emptyMap(),
    val analysesByMenuId: Map<String, MenuCostAnalysis> = emptyMap(),
    val batchMultipliers: Map<String, Double> = emptyMap(),
    val recentPriceHistory: List<PriceHistoryEntity> = emptyList(),
    val pendingSyncCount: Int = 0,
    val conflictCount: Int = 0,
    val overallSyncStatus: SyncStatus = SyncStatus.SYNCED,
    val isSupabaseConfigured: Boolean = false,
    val isSyncing: Boolean = false,
    val menuSearchQuery: String = "",
    val selectedMenuCategory: String = "ทั้งหมด",
    val ingredientSearchQuery: String = "",
    val selectedIngredientCategory: String = "ทั้งหมด",
    val latestPriceImpact: PriceImpactSummary? = null,
    val snackbarMessage: String? = null
) {
    val regularMenus: List<MenuEntity>
        get() = menus.filter { !it.isSubRecipe }

    val subRecipes: List<MenuEntity>
        get() = menus.filter { it.isSubRecipe }

    val healthyMenusCount: Int
        get() = regularMenus.count { analysesByMenuId[it.id]?.profitHealth == ProfitHealth.HEALTHY }

    val attentionMenusCount: Int
        get() = regularMenus.count {
            val h = analysesByMenuId[it.id]?.profitHealth
            h == ProfitHealth.TIGHT || h == ProfitHealth.LOSS
        }

    val averageFoodCostPercent: Double
        get() {
            val valid = regularMenus.mapNotNull { analysesByMenuId[it.id]?.foodCostPercent }
                .filter { it > 0.0 }
            return if (valid.isEmpty()) 0.0 else valid.average()
        }
}

private data class FilterState(
    val tab: AppTab = AppTab.DASHBOARD,
    val activeMenuDetailId: String? = null,
    val batchMultipliers: Map<String, Double> = emptyMap(),
    val menuSearch: String = "",
    val menuCategory: String = "ทั้งหมด",
    val ingredientSearch: String = "",
    val ingredientCategory: String = "ทั้งหมด",
    val isSyncing: Boolean = false,
    val latestPriceImpact: PriceImpactSummary? = null,
    val snackbarMessage: String? = null
)

class MenuCostViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as MenuCostApp).repository
    private val filterState = MutableStateFlow(FilterState())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<MenuCostUiState> = combine(
        repository.menus,
        repository.ingredients,
        repository.recipeItems,
        repository.activeProfile,
        repository.sessionFlow,
        repository.recentPriceHistory,
        filterState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val menus = values[0] as List<MenuEntity>
        @Suppress("UNCHECKED_CAST")
        val ingredients = values[1] as List<IngredientEntity>
        @Suppress("UNCHECKED_CAST")
        val items = values[2] as List<RecipeItemEntity>
        val profile = values[3] as UserProfileEntity?
        val session = values[4] as AuthSessionState
        @Suppress("UNCHECKED_CAST")
        val priceHistory = values[5] as List<PriceHistoryEntity>
        val filters = values[6] as FilterState

        val ingById = ingredients.associateBy { it.id }
        val menuById = menus.associateBy { it.id }
        val itemsByMenu = items.groupBy { it.menuId }

        val analyses = menus.associate { menu ->
            val mult = filters.batchMultipliers[menu.id] ?: 1.0
            menu.id to CostCalculationEngine.analyzeMenu(
                menu = menu,
                items = itemsByMenu[menu.id].orEmpty(),
                ingredientsById = ingById,
                menusById = menuById,
                allItemsByMenuId = itemsByMenu,
                batchMultiplier = mult
            )
        }

        val allStatuses = menus.map { it.syncStatus } +
            ingredients.map { it.syncStatus } +
            items.map { it.syncStatus }
        val conflicts = allStatuses.count { it == SyncStatus.CONFLICT.name }
        val pending = allStatuses.count { it == SyncStatus.PENDING.name }
        val overallSync = when {
            conflicts > 0 -> SyncStatus.CONFLICT
            pending > 0 -> SyncStatus.PENDING
            else -> SyncStatus.SYNCED
        }

        MenuCostUiState(
            isLoading = false,
            selectedTab = filters.tab,
            activeMenuDetailId = filters.activeMenuDetailId,
            session = session,
            profile = profile,
            menus = menus,
            ingredients = ingredients,
            recipeItemsByMenuId = itemsByMenu,
            analysesByMenuId = analyses,
            batchMultipliers = filters.batchMultipliers,
            recentPriceHistory = priceHistory,
            pendingSyncCount = pending,
            conflictCount = conflicts,
            overallSyncStatus = overallSync,
            isSupabaseConfigured = repository.isSupabaseBackendConfigured,
            isSyncing = filters.isSyncing,
            menuSearchQuery = filters.menuSearch,
            selectedMenuCategory = filters.menuCategory,
            ingredientSearchQuery = filters.ingredientSearch,
            selectedIngredientCategory = filters.ingredientCategory,
            latestPriceImpact = filters.latestPriceImpact,
            snackbarMessage = filters.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MenuCostUiState()
    )

    fun selectTab(tab: AppTab) {
        filterState.update { it.copy(tab = tab, activeMenuDetailId = null) }
    }

    fun openMenuDetail(menuId: String) {
        filterState.update { it.copy(activeMenuDetailId = menuId) }
    }

    fun closeMenuDetail() {
        filterState.update { it.copy(activeMenuDetailId = null) }
    }

    fun updateMenuSearch(query: String) {
        filterState.update { it.copy(menuSearch = query) }
    }

    fun selectMenuCategory(category: String) {
        filterState.update { it.copy(menuCategory = category) }
    }

    fun updateIngredientSearch(query: String) {
        filterState.update { it.copy(ingredientSearch = query) }
    }

    fun selectIngredientCategory(category: String) {
        filterState.update { it.copy(ingredientCategory = category) }
    }

    fun setBatchMultiplier(menuId: String, multiplier: Double) {
        val safe = multiplier.coerceIn(0.5, 100.0)
        filterState.update {
            it.copy(batchMultipliers = it.batchMultipliers + (menuId to safe))
        }
    }

    fun dismissPriceImpact() {
        filterState.update { it.copy(latestPriceImpact = null) }
    }

    fun clearSnackbar() {
        filterState.update { it.copy(snackbarMessage = null) }
    }

    fun createMenu(
        name: String,
        category: String,
        sellingPrice: Double,
        isSubRecipe: Boolean,
        subRecipeYieldQty: Double = 500.0,
        subRecipeYieldUnit: String = MeasureUnit.G.code
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val created = repository.createMenu(
                name = name,
                category = category,
                sellingPrice = sellingPrice,
                isSubRecipe = isSubRecipe,
                subRecipeYieldQty = subRecipeYieldQty,
                subRecipeYieldUnit = subRecipeYieldUnit
            )
            filterState.update {
                it.copy(
                    tab = AppTab.MENUS,
                    activeMenuDetailId = created.id,
                    snackbarMessage = "สร้าง \"${created.name}\" แล้ว เพิ่มส่วนผสมได้เลย"
                )
            }
        }
    }

    fun updateMenuPricing(menu: MenuEntity) {
        viewModelScope.launch {
            repository.saveMenu(menu)
        }
    }

    fun deleteMenu(menuId: String) {
        viewModelScope.launch {
            repository.softDeleteMenu(menuId)
            filterState.update {
                it.copy(
                    activeMenuDetailId = null,
                    snackbarMessage = "ลบเมนูแล้ว"
                )
            }
        }
    }

    fun addOrUpdateRecipeItem(
        menuId: String,
        existingItemId: String?,
        itemType: RecipeItemType,
        referenceId: String?,
        customName: String,
        unitCost: Double,
        useQty: Double,
        useUnit: String
    ) {
        viewModelScope.launch {
            val entity = RecipeItemEntity(
                id = existingItemId ?: UUID.randomUUID().toString(),
                userId = uiState.value.session.userId,
                menuId = menuId,
                itemType = itemType.wireValue,
                referenceId = referenceId,
                customName = customName,
                unitCost = unitCost,
                useQty = useQty.coerceAtLeast(0.01),
                useUnit = useUnit
            )
            repository.saveRecipeItem(entity)
        }
    }

    fun deleteRecipeItem(item: RecipeItemEntity) {
        viewModelScope.launch {
            repository.softDeleteRecipeItem(item)
        }
    }

    fun saveIngredient(
        existingId: String?,
        name: String,
        category: String,
        buyPrice: Double,
        buyQty: Double,
        buyUnit: MeasureUnit,
        yieldPercent: Double
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val impact = repository.saveIngredient(
                existingId = existingId,
                name = name,
                category = category,
                buyPrice = buyPrice,
                buyQty = buyQty,
                buyUnit = buyUnit,
                yieldPercent = yieldPercent
            )
            filterState.update {
                it.copy(
                    latestPriceImpact = impact,
                    snackbarMessage = if (existingId == null) "เพิ่มวัตถุดิบ \"$name\" แล้ว" else "อัปเดต \"$name\" แล้ว"
                )
            }
        }
    }

    fun quickUpdateIngredientPrice(ingredientId: String, newPrice: Double) {
        viewModelScope.launch {
            val impact = repository.quickUpdateIngredientPrice(ingredientId, newPrice)
            filterState.update {
                it.copy(
                    latestPriceImpact = impact,
                    snackbarMessage = if (impact != null && impact.affectedMenuNames.isNotEmpty()) {
                        "อัปเดตราคาแล้ว กระทบ ${impact.affectedMenuNames.size} เมนู"
                    } else {
                        "อัปเดตราคาวัตถุดิบแล้ว"
                    }
                )
            }
        }
    }

    fun deleteIngredient(ingredientId: String) {
        viewModelScope.launch {
            repository.softDeleteIngredient(ingredientId)
            filterState.update { it.copy(snackbarMessage = "ลบวัตถุดิบแล้ว") }
        }
    }

    fun updateBusinessDefaults(
        gpPercent: Double,
        vatPercent: Double,
        overheadPercent: Double,
        targetFoodCostPercent: Double
    ) {
        viewModelScope.launch {
            repository.updateBusinessDefaults(gpPercent, vatPercent, overheadPercent, targetFoodCostPercent)
            filterState.update { it.copy(snackbarMessage = "บันทึกค่าเริ่มต้นธุรกิจแล้ว") }
        }
    }

    fun signInAndLinkGuestData(
        email: String,
        password: String,
        isSignUp: Boolean,
        provider: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            filterState.update { it.copy(isSyncing = true) }
            val result = repository.signInAndLinkGuestData(email, password, isSignUp, provider)
            filterState.update { it.copy(isSyncing = false) }
            result.fold(
                onSuccess = { msg ->
                    filterState.update { it.copy(snackbarMessage = msg) }
                    onComplete(true, msg)
                },
                onFailure = { err ->
                    onComplete(false, err.message ?: "เกิดข้อผิดพลาดในการเข้าสู่ระบบ")
                }
            )
        }
    }

    fun signOutToGuest() {
        viewModelScope.launch {
            repository.signOutToGuestMode()
            filterState.update { it.copy(snackbarMessage = "สลับกลับเป็นโหมดใช้งานทันที (Guest) แล้ว") }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            filterState.update { it.copy(isSyncing = true) }
            val outcome = repository.syncTwoWay()
            val msg = when (outcome) {
                is SyncOutcome.Success -> outcome.message
                is SyncOutcome.Error -> outcome.message
            }
            filterState.update { it.copy(isSyncing = false, snackbarMessage = msg) }
        }
    }

    fun resolveConflictsLocalWins() {
        viewModelScope.launch {
            repository.resolveAllConflictsPreferLocal()
            filterState.update { it.copy(snackbarMessage = "แก้ไขความขัดแย้งโดยยึดข้อมูลในเครื่องแล้ว") }
        }
    }

    fun exportMenuPdf(context: Context, menu: MenuEntity, analysis: MenuCostAnalysis) {
        val res = RecipePdfExporter.exportAndShareMenuPdf(context, menu, analysis)
        res.fold(
            onSuccess = {
                filterState.update { it.copy(snackbarMessage = "สร้างใบสรุปสูตร PDF พร้อมส่งออกแล้ว") }
            },
            onFailure = { err ->
                filterState.update { it.copy(snackbarMessage = "ส่งออก PDF ไม่สำเร็จ: ${err.message}") }
            }
        )
    }
}
