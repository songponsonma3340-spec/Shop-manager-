package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.billing.BillingEvent
import com.example.billing.PlayBillingManager
import com.example.data.local.AuthSessionState
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PayrollRecordEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.RecommendedItemEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.remote.PersonalDriveBackupService
import com.example.data.repository.MenuCostRepository
import com.example.data.repository.PdpaRepository
import com.example.data.repository.PlanQuotaExceededException
import com.example.data.repository.ShopOperationsRepository
import com.example.data.repository.SyncOutcome
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.engine.DashboardMetrics
import com.example.domain.engine.DashboardMetricsCalculator
import com.example.domain.engine.ExpenseMetricRecord
import com.example.domain.engine.FinancialReportSummary
import com.example.domain.engine.OrderMetricRecord
import com.example.domain.engine.PermissionGuard
import com.example.domain.engine.ProductSalesMetric
import com.example.domain.engine.ReportRange
import com.example.domain.engine.ReportsCalculator
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPermission
import com.example.domain.model.BillingSku
import com.example.domain.model.BillingUiState
import com.example.domain.model.DefaultPlayBillingGateway
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.LeaveStatus
import com.example.domain.model.LeaveType
import com.example.domain.model.MeasureUnit
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.OrderChannel
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PayrollStatus
import com.example.domain.model.PdpaConsentState
import com.example.domain.model.PlanEntitlements
import com.example.domain.model.PlanEntitlementsResolver
import com.example.domain.model.PlanTier
import com.example.domain.model.PriceImpactSummary
import com.example.domain.model.RecipeItemType
import com.example.domain.model.ShopModule
import com.example.domain.model.StaffRole
import com.example.domain.model.StockMovementType
import com.example.domain.model.SyncStatus
import androidx.credentials.CredentialManager
import com.example.util.RecipePdfExporter
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppTab(val labelTh: String, val labelEn: String, val module: ShopModule) {
    DASHBOARD("ภาพรวม", "Overview", ShopModule.DASHBOARD),
    POS("POS ขาย", "POS", ShopModule.POS),
    PRODUCTS("สินค้า", "Products", ShopModule.PRODUCTS),
    INGREDIENTS("คลังสต็อก", "Inventory", ShopModule.INVENTORY),
    MENUS("สูตรอาหาร", "Recipes", ShopModule.MENU_RECIPE);

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.TH) labelTh else labelEn
}

data class MenuCostUiState(
    val isLoading: Boolean = true,
    val selectedTab: AppTab = AppTab.DASHBOARD,
    val activeModule: ShopModule = ShopModule.DASHBOARD,
    val language: AppLanguage = AppLanguage.TH,
    val activeMenuDetailId: String? = null,
    val session: AuthSessionState = AuthSessionState(),
    val profile: UserProfileEntity? = null,
    val menus: List<MenuEntity> = emptyList(),
    val ingredients: List<IngredientEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val recentStockMovements: List<StockMovementEntity> = emptyList(),
    val recipeItemsByMenuId: Map<String, List<RecipeItemEntity>> = emptyMap(),
    val analysesByMenuId: Map<String, MenuCostAnalysis> = emptyMap(),
    val dashboardMetrics: DashboardMetrics = DashboardMetricsCalculator.calculate(
        menus = emptyList(),
        ingredients = emptyList(),
        analysesByMenuId = emptyMap(),
        products = emptyList()
    ),
    val operations: ShopOperationsUiState = ShopOperationsUiState(),
    val batchMultipliers: Map<String, Double> = emptyMap(),
    val recentPriceHistory: List<PriceHistoryEntity> = emptyList(),
    val pendingSyncCount: Int = 0,
    val conflictCount: Int = 0,
    val overallSyncStatus: SyncStatus = SyncStatus.SYNCED,
    val isSyncing: Boolean = false,
    val isDriveSyncing: Boolean = false,
    val lastDriveSyncedAt: Long = 0L,
    val menuSearchQuery: String = "",
    val selectedMenuCategory: String = "ทั้งหมด",
    val ingredientSearchQuery: String = "",
    val selectedIngredientCategory: String = "ทั้งหมด",
    val productSearchQuery: String = "",
    val selectedProductCategory: String = "ทั้งหมด",
    val latestPriceImpact: PriceImpactSummary? = null,
    val snackbarMessage: String? = null,
    val recommendedItems: List<RecommendedItemEntity> = emptyList(),
    val planEntitlements: PlanEntitlements = PlanEntitlementsResolver.resolve(null),
    val billingState: BillingUiState = BillingUiState(),
    val pdpaConsent: PdpaConsentState = PdpaConsentState(),
    val isErasingData: Boolean = false
) {
    val regularMenus: List<MenuEntity>
        get() = menus.filter { !it.isSubRecipe }

    val subRecipes: List<MenuEntity>
        get() = menus.filter { it.isSubRecipe }

    val healthyMenusCount: Int
        get() = dashboardMetrics.healthyMenusCount

    val attentionMenusCount: Int
        get() = dashboardMetrics.attentionMenusCount

    val averageFoodCostPercent: Double
        get() = dashboardMetrics.averageFoodCostPercent
}

private data class FilterState(
    val tab: AppTab = AppTab.DASHBOARD,
    val activeModule: ShopModule = ShopModule.DASHBOARD,
    val activeMenuDetailId: String? = null,
    val reportRange: ReportRange = ReportRange.TODAY,
    val batchMultipliers: Map<String, Double> = emptyMap(),
    val menuSearch: String = "",
    val menuCategory: String = "ทั้งหมด",
    val ingredientSearch: String = "",
    val ingredientCategory: String = "ทั้งหมด",
    val productSearch: String = "",
    val productCategory: String = "ทั้งหมด",
    val isSyncing: Boolean = false,
    val isDriveSyncing: Boolean = false,
    val lastDriveSyncedAt: Long = 0L,
    val latestPriceImpact: PriceImpactSummary? = null,
    val snackbarMessage: String? = null
)

private data class CatalogBundle(
    val menus: List<MenuEntity>,
    val ingredients: List<IngredientEntity>,
    val items: List<RecipeItemEntity>,
    val products: List<ProductEntity>,
    val recommendedItems: List<RecommendedItemEntity>
)

private data class MetaBundle(
    val profile: UserProfileEntity?,
    val session: AuthSessionState,
    val priceHistory: List<PriceHistoryEntity>,
    val stockMovements: List<StockMovementEntity>,
    val filters: FilterState
)

class MenuCostViewModel(
    private val repository: MenuCostRepository,
    private val currentUserId: String,
    operationsRepository: ShopOperationsRepository? = null,
    private val playBillingManager: PlayBillingManager? = null,
    private val pdpaRepository: PdpaRepository? = null
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())

    private val opsDelegate = ShopOperationsDelegate(
        opsRepo = operationsRepository,
        currentUserId = currentUserId,
        scope = viewModelScope,
        onMessage = { msg -> filterState.update { it.copy(snackbarMessage = msg) } }
    )

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                filterState.update { it.copy(isSyncing = true) }
                val outcome = repository.initializeForUser(user)
                filterState.update {
                    it.copy(
                        isSyncing = false,
                        snackbarMessage = when (outcome) {
                            is SyncOutcome.Error -> outcome.message
                            is SyncOutcome.Success -> if (outcome.pulledCount > 0) outcome.message else null
                        }
                    )
                }
            }
        }

        if (playBillingManager != null) {
            playBillingManager.startConnection()
            viewModelScope.launch {
                playBillingManager.events.collect { event ->
                    when (event) {
                        is BillingEvent.TierEntitled -> {
                            repository.applyPlanEntitlementFromPlayBilling(currentUserId, event.tier)
                            filterState.update { it.copy(snackbarMessage = event.message) }
                        }
                        is BillingEvent.Message -> {
                            filterState.update { it.copy(snackbarMessage = event.text) }
                        }
                    }
                }
            }
        }
    }

    private val catalogFlow = combine(
        repository.menus,
        repository.ingredients,
        repository.recipeItems,
        repository.products,
        repository.recommendedItems
    ) { menus, ingredients, items, products, recommendedItems ->
        CatalogBundle(menus, ingredients, items, products, recommendedItems)
    }

    private val metaFlow = combine(
        repository.activeProfile,
        repository.sessionFlow,
        repository.recentPriceHistory,
        repository.recentStockMovements,
        filterState
    ) { profile, session, priceHistory, stockMovements, filters ->
        MetaBundle(profile, session, priceHistory, stockMovements, filters)
    }

    private val billingFlow = playBillingManager?.billingState ?: flowOf(BillingUiState())
    private val consentFlow = pdpaRepository?.consentStateFlow ?: flowOf(PdpaConsentState(hasConsented = true))
    private val isErasingFlow = MutableStateFlow(false)
    private val pdpaCombinedFlow = combine(consentFlow, isErasingFlow) { consent, erasing ->
        consent to erasing
    }

    val uiState: StateFlow<MenuCostUiState> = combine(
        catalogFlow,
        metaFlow,
        opsDelegate.bundleFlow,
        billingFlow,
        pdpaCombinedFlow
    ) { catalog, meta, opsRaw, billingState, pdpaPair ->
        val (pdpaConsent, isErasingData) = pdpaPair
        val menus = catalog.menus
        val ingredients = catalog.ingredients
        val items = catalog.items
        val products = catalog.products
        val filters = meta.filters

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

        // Real POS orders, order items, and expenses feeding Dashboard metrics
        val todayStart = ReportsCalculator.rangeStartTimestamp(ReportRange.TODAY)
        val yesterdayStart = todayStart - 86_400_000L
        val completedOrders = opsRaw.orders.filter { !it.isDeleted && it.status == OrderStatus.COMPLETED.wireValue }
        val completedIds = completedOrders.map { it.id }.toSet()

        val todayOrders = completedOrders
            .filter { it.createdAt >= todayStart }
            .map { OrderMetricRecord(it.id, it.totalAmount, it.costAmount, it.createdAt) }
        val yesterdayOrders = completedOrders
            .filter { it.createdAt in yesterdayStart until todayStart }
            .map { OrderMetricRecord(it.id, it.totalAmount, it.costAmount, it.createdAt) }
        val todayExpenses = opsRaw.expenses
            .filter { !it.isDeleted && it.spentAt >= todayStart }
            .map { ExpenseMetricRecord(it.id, it.amount, it.spentAt) }
        val productSales = opsRaw.orderItems
            .filter { !it.isDeleted && it.orderId in completedIds }
            .groupBy { it.productId }
            .map { (productId, lines) ->
                ProductSalesMetric(
                    productId = productId,
                    name = lines.firstOrNull()?.productName ?: productId,
                    quantitySold = lines.sumOf { it.quantity },
                    revenue = lines.sumOf { it.lineTotal }
                )
            }

        val dashboardMetrics = DashboardMetricsCalculator.calculate(
            menus = menus,
            ingredients = ingredients,
            analysesByMenuId = analyses,
            products = products,
            todayOrders = todayOrders,
            yesterdayOrders = yesterdayOrders,
            todayExpenses = todayExpenses,
            productSales = productSales
        )

        val activeRole = StaffRole.fromWire(meta.profile?.activeRole ?: StaffRole.OWNER.wireValue)
        val activePerms = PermissionGuard.resolvedPermissions(activeRole, opsRaw.rolePermissions)
        val reportSummary = ReportsCalculator.calculate(
            range = filters.reportRange,
            orders = opsRaw.orders,
            orderItems = opsRaw.orderItems,
            expenses = opsRaw.expenses,
            payrollRecords = opsRaw.payrollRecords,
            attendanceRecords = opsRaw.attendanceRecords,
            vatRatePercent = meta.profile?.defaultVatPercent ?: 7.0
        )

        val operationsState = opsRaw.copy(
            activeRole = activeRole,
            activePermissions = activePerms,
            reportRange = filters.reportRange,
            reportSummary = reportSummary
        )

        val planEntitlements = PlanEntitlementsResolver.resolve(meta.profile)

        MenuCostUiState(
            isLoading = false,
            selectedTab = filters.tab,
            activeModule = filters.activeModule,
            language = AppLanguage.fromCode(meta.session.languageCode),
            activeMenuDetailId = filters.activeMenuDetailId,
            session = meta.session,
            profile = meta.profile,
            menus = menus,
            ingredients = ingredients,
            products = products,
            recentStockMovements = meta.stockMovements,
            recipeItemsByMenuId = itemsByMenu,
            analysesByMenuId = analyses,
            dashboardMetrics = dashboardMetrics,
            operations = operationsState,
            batchMultipliers = filters.batchMultipliers,
            recentPriceHistory = meta.priceHistory,
            pendingSyncCount = 0,
            conflictCount = 0,
            overallSyncStatus = SyncStatus.SYNCED,
            isSyncing = filters.isSyncing,
            isDriveSyncing = filters.isDriveSyncing,
            lastDriveSyncedAt = filters.lastDriveSyncedAt,
            menuSearchQuery = filters.menuSearch,
            selectedMenuCategory = filters.menuCategory,
            ingredientSearchQuery = filters.ingredientSearch,
            selectedIngredientCategory = filters.ingredientCategory,
            productSearchQuery = filters.productSearch,
            selectedProductCategory = filters.productCategory,
            latestPriceImpact = filters.latestPriceImpact,
            snackbarMessage = filters.snackbarMessage,
            recommendedItems = catalog.recommendedItems,
            planEntitlements = planEntitlements,
            billingState = billingState,
            pdpaConsent = pdpaConsent,
            isErasingData = isErasingData
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MenuCostUiState()
    )

    fun selectTab(tab: AppTab) {
        filterState.update { it.copy(tab = tab, activeModule = tab.module, activeMenuDetailId = null) }
    }

    fun selectModule(module: ShopModule) {
        val mappedTab = AppTab.entries.firstOrNull { it.module == module } ?: filterState.value.tab
        filterState.update { it.copy(tab = mappedTab, activeModule = module, activeMenuDetailId = null) }
    }

    fun setReportRange(range: ReportRange) {
        filterState.update { it.copy(reportRange = range) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun openMenuDetail(menuId: String) { filterState.update { it.copy(activeMenuDetailId = menuId) } }
    fun closeMenuDetail() { filterState.update { it.copy(activeMenuDetailId = null) } }
    fun updateMenuSearch(query: String) { filterState.update { it.copy(menuSearch = query) } }
    fun selectMenuCategory(category: String) { filterState.update { it.copy(menuCategory = category) } }
    fun updateIngredientSearch(query: String) { filterState.update { it.copy(ingredientSearch = query) } }
    fun selectIngredientCategory(category: String) { filterState.update { it.copy(ingredientCategory = category) } }
    fun updateProductSearch(query: String) { filterState.update { it.copy(productSearch = query) } }
    fun selectProductCategory(category: String) { filterState.update { it.copy(productCategory = category) } }

    fun setBatchMultiplier(menuId: String, multiplier: Double) {
        val entitlements = uiState.value.planEntitlements
        if (!entitlements.canUseBatchScaler && kotlin.math.abs(multiplier - 1.0) > 0.01) {
            filterState.update {
                it.copy(
                    snackbarMessage = "Batch Scaler เต็มระบบสำหรับแพ็กเกจ Basic+ / Pro / Lifetime"
                )
            }
            return
        }
        val safe = multiplier.coerceIn(0.5, 100.0)
        filterState.update { it.copy(batchMultipliers = it.batchMultipliers + (menuId to safe)) }
    }

    fun dismissPriceImpact() { filterState.update { it.copy(latestPriceImpact = null) } }
    fun clearSnackbar() { filterState.update { it.copy(snackbarMessage = null) } }
    fun showMessage(msg: String) { filterState.update { it.copy(snackbarMessage = msg) } }

    fun createMenu(
        name: String, category: String, sellingPrice: Double, isSubRecipe: Boolean,
        subRecipeYieldQty: Double = 500.0, subRecipeYieldUnit: String = MeasureUnit.G.code
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                val created = repository.createMenu(
                    userId = currentUserId, name = name, category = category, sellingPrice = sellingPrice,
                    isSubRecipe = isSubRecipe, subRecipeYieldQty = subRecipeYieldQty, subRecipeYieldUnit = subRecipeYieldUnit
                )
                filterState.update {
                    it.copy(
                        tab = AppTab.MENUS, activeModule = ShopModule.MENU_RECIPE, activeMenuDetailId = created.id,
                        snackbarMessage = "สร้าง \"${created.name}\" แล้ว เพิ่มส่วนผสมได้เลย"
                    )
                }
            } catch (e: PlanQuotaExceededException) {
                filterState.update { it.copy(snackbarMessage = e.message) }
            }
        }
    }

    fun updateMenuPricing(menu: MenuEntity) {
        viewModelScope.launch { repository.saveMenu(currentUserId, menu) }
    }

    fun deleteMenu(menuId: String) {
        viewModelScope.launch {
            repository.softDeleteMenu(currentUserId, menuId)
            filterState.update { it.copy(activeMenuDetailId = null, snackbarMessage = "ลบเมนูแล้ว") }
        }
    }

    fun addOrUpdateRecipeItem(
        menuId: String, existingItemId: String?, itemType: RecipeItemType, referenceId: String?,
        customName: String, unitCost: Double, useQty: Double, useUnit: String
    ) {
        viewModelScope.launch {
            val entity = RecipeItemEntity(
                id = existingItemId ?: UUID.randomUUID().toString(), userId = currentUserId, menuId = menuId,
                itemType = itemType.wireValue, referenceId = referenceId, customName = customName,
                unitCost = unitCost, useQty = useQty.coerceAtLeast(0.01), useUnit = useUnit
            )
            repository.saveRecipeItem(currentUserId, entity)
        }
    }

    fun deleteRecipeItem(item: RecipeItemEntity) {
        viewModelScope.launch { repository.softDeleteRecipeItem(currentUserId, item) }
    }

    fun saveIngredient(
        existingId: String?, name: String, category: String, buyPrice: Double, buyQty: Double,
        buyUnit: MeasureUnit, yieldPercent: Double, minStockBaseQty: Double? = null, initialStockBaseQty: Double? = null
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                val impact = repository.saveIngredient(
                    userId = currentUserId, existingId = existingId, name = name, category = category,
                    buyPrice = buyPrice, buyQty = buyQty, buyUnit = buyUnit, yieldPercent = yieldPercent,
                    minStockBaseQty = minStockBaseQty, initialStockBaseQty = initialStockBaseQty
                )
                filterState.update {
                    it.copy(
                        latestPriceImpact = impact,
                        snackbarMessage = if (existingId == null) "เพิ่มวัตถุดิบ \"$name\" แล้ว" else "อัปเดต \"$name\" แล้ว"
                    )
                }
            } catch (e: PlanQuotaExceededException) {
                filterState.update { it.copy(snackbarMessage = e.message) }
            }
        }
    }

    fun quickUpdateIngredientPrice(ingredientId: String, newPrice: Double) {
        viewModelScope.launch {
            val impact = repository.quickUpdateIngredientPrice(currentUserId, ingredientId, newPrice)
            filterState.update {
                it.copy(
                    latestPriceImpact = impact,
                    snackbarMessage = if (impact != null && impact.affectedMenuNames.isNotEmpty()) {
                        "อัปเดตราคาแล้ว กระทบ ${impact.affectedMenuNames.size} เมนู"
                    } else "อัปเดตราคาวัตถุดิบแล้ว"
                )
            }
        }
    }

    fun deleteIngredient(ingredientId: String) {
        viewModelScope.launch {
            repository.softDeleteIngredient(currentUserId, ingredientId)
            filterState.update { it.copy(snackbarMessage = "ลบวัตถุดิบแล้ว") }
        }
    }

    fun adjustIngredientStock(
        ingredientId: String, movementType: StockMovementType, inputQty: Double,
        inputUnit: MeasureUnit, minStockBaseQty: Double?, note: String
    ) {
        viewModelScope.launch {
            val mov = repository.adjustIngredientStock(currentUserId, ingredientId, movementType, inputQty, inputUnit, minStockBaseQty, note)
            if (mov != null) filterState.update { it.copy(snackbarMessage = "บันทึกสต็อก ${mov.targetName} เรียบร้อยแล้ว") }
        }
    }

    fun deductStockForMenu(menuId: String, portions: Double, note: String) {
        if (portions <= 0.0) return
        viewModelScope.launch {
            val plan = repository.deductStockForMenu(currentUserId, menuId, portions, note)
            val msg = when {
                plan == null -> "ไม่พบเมนูที่เลือก"
                plan.lines.isEmpty() -> "เมนู \"${plan.menuName}\" ยังไม่มีรายการวัตถุดิบให้ตัดสต็อก"
                else -> "ตัดสต็อกตามสูตร \"${plan.menuName}\" (${plan.lines.size} วัตถุดิบ) แล้ว"
            }
            filterState.update { it.copy(snackbarMessage = msg) }
        }
    }

    fun saveProduct(
        existingId: String?, sku: String, barcode: String, name: String, category: String,
        linkedMenuId: String?, sellingPrice: Double, costPrice: Double, stockUnit: String,
        currentStock: Double, minStockThreshold: Double, trackStock: Boolean
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val saved = repository.saveProduct(
                userId = currentUserId, existingId = existingId, sku = sku, barcode = barcode, name = name,
                category = category, linkedMenuId = linkedMenuId, sellingPrice = sellingPrice,
                costPrice = costPrice, stockUnit = stockUnit, currentStock = currentStock,
                minStockThreshold = minStockThreshold, trackStock = trackStock
            )
            filterState.update {
                it.copy(snackbarMessage = if (existingId == null) "เพิ่มสินค้า \"${saved.name}\" แล้ว" else "อัปเดตสินค้า \"${saved.name}\" แล้ว")
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.softDeleteProduct(currentUserId, productId)
            filterState.update { it.copy(snackbarMessage = "ลบสินค้าแล้ว") }
        }
    }

    fun adjustProductStock(productId: String, movementType: StockMovementType, qty: Double, unitCostAtTime: Double, note: String) {
        viewModelScope.launch {
            val mov = repository.adjustProductStock(currentUserId, productId, movementType, qty, unitCostAtTime, note)
            if (mov != null) filterState.update { it.copy(snackbarMessage = "ปรับสต็อกสินค้า ${mov.targetName} แล้ว") }
        }
    }

    fun savePersonalProfile(displayName: String, email: String) {
        viewModelScope.launch {
            repository.savePersonalProfile(currentUserId, displayName, email)
            filterState.update { it.copy(snackbarMessage = "บันทึกข้อมูลบัญชีส่วนตัวแล้ว") }
        }
    }

    fun saveShopProfile(storeName: String, storeId: String, storeAddress: String, storePhone: String, promptPayId: String) {
        viewModelScope.launch {
            repository.saveShopProfile(currentUserId, storeName, storeId, storeAddress, storePhone, promptPayId)
            filterState.update { it.copy(snackbarMessage = "บันทึกข้อมูลร้านค้าและการรับเงินแล้ว") }
        }
    }

    fun updateBusinessDefaults(gpPercent: Double, vatPercent: Double, overheadPercent: Double, targetFoodCostPercent: Double) {
        viewModelScope.launch {
            repository.updateBusinessDefaults(currentUserId, gpPercent, vatPercent, overheadPercent, targetFoodCostPercent)
            filterState.update { it.copy(snackbarMessage = "บันทึกค่าเริ่มต้นธุรกิจแล้ว") }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            filterState.update { it.copy(isSyncing = true) }
            val outcome = repository.syncTwoWay(currentUserId)
            val msg = when (outcome) {
                is SyncOutcome.Success -> outcome.message
                is SyncOutcome.Error -> outcome.message
            }
            filterState.update { it.copy(isSyncing = false, snackbarMessage = msg) }
        }
    }

    fun syncToPersonalDrive(context: Context, accessToken: String) {
        viewModelScope.launch {
            filterState.update { it.copy(isDriveSyncing = true) }
            repository.syncToPersonalDrive(context, accessToken).fold(
                onSuccess = { ts ->
                    filterState.update {
                        it.copy(
                            isDriveSyncing = false,
                            lastDriveSyncedAt = ts,
                            snackbarMessage = "สำรองข้อมูลขึ้น Google Drive (appDataFolder) สำเร็จแล้ว"
                        )
                    }
                },
                onFailure = { err ->
                    filterState.update {
                        it.copy(
                            isDriveSyncing = false,
                            snackbarMessage = "ซิงก์ Google Drive ไม่สำเร็จ: ${err.message}"
                        )
                    }
                }
            )
        }
    }

    fun restoreFromPersonalDrive(context: Context, accessToken: String) {
        viewModelScope.launch {
            filterState.update { it.copy(isDriveSyncing = true) }
            repository.restoreFromPersonalDrive(context, accessToken, currentUserId).fold(
                onSuccess = {
                    val ts = PersonalDriveBackupService.getLastDriveSyncTime(context)
                    filterState.update {
                        it.copy(
                            isDriveSyncing = false,
                            lastDriveSyncedAt = ts,
                            snackbarMessage = "กู้คืนข้อมูลจาก Google Drive (appDataFolder) เรียบร้อยแล้ว"
                        )
                    }
                },
                onFailure = { err ->
                    filterState.update {
                        it.copy(
                            isDriveSyncing = false,
                            snackbarMessage = "กู้คืนจาก Google Drive ไม่สำเร็จ: ${err.message}"
                        )
                    }
                }
            )
        }
    }

    fun exportBackup(context: Context, uri: android.net.Uri) {
        viewModelScope.launch {
            repository.exportBackupToFileUri(context, uri).fold(
                onSuccess = { filterState.update { it.copy(snackbarMessage = "สำรองข้อมูลลงไฟล์ .json เรียบร้อยแล้ว") } },
                onFailure = { err -> filterState.update { it.copy(snackbarMessage = "สำรองข้อมูลไม่สำเร็จ: ${err.message}") } }
            )
        }
    }

    fun exportPortabilityCsv(context: Context, uri: android.net.Uri) {
        viewModelScope.launch {
            repository.exportPortabilityCsvToFileUri(context, uri).fold(
                onSuccess = { filterState.update { it.copy(snackbarMessage = "ส่งออกข้อมูลร้านค้าทั้งหมดเป็นไฟล์ .csv เรียบร้อยแล้ว") } },
                onFailure = { err -> filterState.update { it.copy(snackbarMessage = "ส่งออก CSV ไม่สำเร็จ: ${err.message}") } }
            )
        }
    }

    fun updatePdpaConsent(cloudBackup: Boolean, diagnostics: Boolean, actionType: String) {
        val repo = pdpaRepository ?: return
        viewModelScope.launch {
            repo.saveConsent(
                userId = currentUserId,
                cloudBackupConsent = cloudBackup,
                diagnosticsConsent = diagnostics,
                actionType = actionType
            )
            filterState.update { it.copy(snackbarMessage = "บันทึกการตั้งค่าความยินยอม PDPA แล้ว") }
        }
    }

    fun withdrawOptionalConsents() {
        val repo = pdpaRepository ?: return
        viewModelScope.launch {
            repo.withdrawOptionalConsents(currentUserId)
            filterState.update { it.copy(snackbarMessage = "ถอนความยินยอมเสริม (คลาวด์และวิเคราะห์) เรียบร้อยแล้ว") }
        }
    }

    fun eraseAllUserDataAndAccount(credentialManager: CredentialManager, driveAccessToken: String? = null) {
        val repo = pdpaRepository ?: return
        viewModelScope.launch {
            isErasingFlow.value = true
            repo.eraseAllUserDataAndAccount(credentialManager, driveAccessToken).fold(
                onSuccess = { driveDeleted ->
                    isErasingFlow.value = false
                    val note = if (driveDeleted) {
                        "ลบข้อมูลในเครื่องและไฟล์บน Google Drive appDataFolder ทั้งหมดเรียบร้อยแล้ว"
                    } else {
                        "ลบข้อมูลในเครื่องและออกจากระบบเรียบร้อยแล้ว"
                    }
                    filterState.update { it.copy(snackbarMessage = note) }
                },
                onFailure = { err ->
                    isErasingFlow.value = false
                    filterState.update { it.copy(snackbarMessage = "เกิดข้อผิดพลาดระหว่างลบข้อมูล: ${err.message}") }
                }
            )
        }
    }

    fun restoreBackup(context: Context, uri: android.net.Uri) {
        viewModelScope.launch {
            repository.restoreFromFileUri(context, uri, currentUserId).fold(
                onSuccess = { filterState.update { it.copy(snackbarMessage = "กู้คืนข้อมูลจากไฟล์ .json สำเร็จแล้ว") } },
                onFailure = { err -> filterState.update { it.copy(snackbarMessage = "กู้คืนข้อมูลไม่สำเร็จ: ${err.message}") } }
            )
        }
    }

    fun resolveConflictsLocalWins() {
        viewModelScope.launch {
            filterState.update { it.copy(isSyncing = true) }
            val outcome = repository.resolveAllConflictsPreferLocal(currentUserId)
            val msg = when (outcome) {
                is SyncOutcome.Success -> "แก้ไขความขัดแย้งและซิงก์แล้ว"
                is SyncOutcome.Error -> outcome.message
            }
            filterState.update { it.copy(isSyncing = false, snackbarMessage = msg) }
        }
    }

    fun switchSimulatedPlanTier(tier: PlanTier) {
        viewModelScope.launch {
            repository.switchSimulatedPlanTier(currentUserId, tier)
            if (tier == PlanTier.FREE) {
                filterState.update {
                    it.copy(
                        batchMultipliers = emptyMap(),
                        snackbarMessage = "สลับแพ็กเกจทดสอบเป็น ${tier.label(AppLanguage.TH)} แล้ว"
                    )
                }
            } else {
                filterState.update {
                    it.copy(snackbarMessage = "สลับแพ็กเกจทดสอบเป็น ${tier.label(AppLanguage.TH)} แล้ว")
                }
            }
        }
    }

    fun applyReferralCode(rawCode: String) {
        viewModelScope.launch {
            repository.applyReferralCode(currentUserId, rawCode).fold(
                onSuccess = { msg -> filterState.update { it.copy(snackbarMessage = msg) } },
                onFailure = { err ->
                    filterState.update { it.copy(snackbarMessage = err.message ?: "ใช้รหัสแนะนำไม่สำเร็จ") }
                }
            )
        }
    }

    fun launchPlayBillingPurchase(activity: Activity?, sku: BillingSku) {
        val manager = playBillingManager
        if (manager != null) {
            manager.launchPurchaseFlow(activity, sku)
        } else {
            filterState.update {
                it.copy(snackbarMessage = DefaultPlayBillingGateway.buildUpgradeIntentSummary(sku))
            }
        }
    }

    fun restorePlayBillingPurchases() {
        val manager = playBillingManager
        if (manager != null) {
            viewModelScope.launch {
                manager.restorePurchases(notifyUser = true)
            }
        } else {
            filterState.update {
                it.copy(snackbarMessage = "ไม่พบ PlayBillingManager ในสภาพแวดล้อมปัจจุบัน")
            }
        }
    }

    fun exportMenuPdf(context: Context, menu: MenuEntity, analysis: MenuCostAnalysis) {
        if (!uiState.value.planEntitlements.canExportRecipePdf) {
            filterState.update {
                it.copy(
                    snackbarMessage = "ส่งออกใบสรุปสูตร PDF เปิดให้ใช้งานในแพ็กเกจ Basic+ / Pro / Lifetime"
                )
            }
            return
        }
        RecipePdfExporter.exportAndShareMenuPdf(context, menu, analysis).fold(
            onSuccess = { filterState.update { it.copy(snackbarMessage = "สร้างใบสรุปสูตร PDF พร้อมส่งออกแล้ว") } },
            onFailure = { err -> filterState.update { it.copy(snackbarMessage = "ส่งออก PDF ไม่สำเร็จ: ${err.message}") } }
        )
    }

    // ── Phase 3-6 Operations Pass-through ──────────────────────────────────
    fun checkoutPos(
        idempotencyKey: String, cart: Map<ProductEntity, Double>, channel: OrderChannel,
        paymentMethod: PaymentMethod, discountAmount: Double, cashTendered: Double,
        slipReference: String, note: String, customerId: String?, cashierEmployeeId: String?,
        analysesByMenuId: Map<String, MenuCostAnalysis>, onOrderCreated: (OrderEntity) -> Unit
    ) = opsDelegate.checkoutPos(
        idempotencyKey, cart, channel, paymentMethod, discountAmount, cashTendered,
        slipReference, note, customerId, cashierEmployeeId, analysesByMenuId, onOrderCreated
    )

    fun voidOrRefundOrder(orderId: String, newStatus: OrderStatus, reason: String, restoreStock: Boolean) =
        opsDelegate.voidOrRefundOrder(orderId, newStatus, reason, restoreStock)

    fun saveCustomer(existingId: String?, name: String, phone: String, email: String, points: Int, note: String) =
        opsDelegate.saveCustomer(existingId, name, phone, email, points, note)

    fun deleteCustomer(customerId: String) = opsDelegate.deleteCustomer(customerId)

    fun saveEmployee(
        existingId: String?, name: String, phone: String, role: StaffRole,
        monthlySalary: Double, hourlyRate: Double, commissionPercent: Double, active: Boolean
    ) = opsDelegate.saveEmployee(existingId, name, phone, role, monthlySalary, hourlyRate, commissionPercent, active)

    fun deleteEmployee(employeeId: String) = opsDelegate.deleteEmployee(employeeId)
    fun clockIn(employeeId: String, shiftLabel: String) = opsDelegate.clockIn(employeeId, shiftLabel)
    fun clockOut(recordId: String) = opsDelegate.clockOut(recordId)
    fun submitLeave(employeeId: String, leaveType: LeaveType, start: String, end: String, days: Double, reason: String) =
        opsDelegate.submitLeave(employeeId, leaveType, start, end, days, reason)
    fun reviewLeave(leaveId: String, newStatus: LeaveStatus) = opsDelegate.reviewLeave(leaveId, newStatus)
    fun generatePayroll(employeeId: String, periodLabel: String, bonus: Double, deduction: Double) =
        opsDelegate.generatePayroll(employeeId, periodLabel, bonus, deduction)
    fun updatePayrollStatus(payrollId: String, status: PayrollStatus) = opsDelegate.updatePayrollStatus(payrollId, status)
    fun saveExpense(existingId: String?, title: String, category: ExpenseCategory, amount: Double, vendor: String, note: String) =
        opsDelegate.saveExpense(existingId, title, category, amount, vendor, note)
    fun deleteExpense(expenseId: String) = opsDelegate.deleteExpense(expenseId)
    fun updateRolePermission(role: StaffRole, permissions: Set<AppPermission>) = opsDelegate.updateRolePermission(role, permissions)
    fun switchActiveRole(newRole: StaffRole) = opsDelegate.switchActiveRole(newRole)
    fun updateStoreConfig(storeName: String, storeId: String, promptPayId: String) =
        opsDelegate.updateStoreConfig(storeName, storeId, promptPayId)
    fun exportReceiptPdf(context: Context, storeName: String, order: OrderEntity, items: List<OrderItemEntity>) =
        opsDelegate.exportReceiptPdf(context, storeName, order, items)
    fun exportPayslipPdf(context: Context, storeName: String, payroll: PayrollRecordEntity) =
        opsDelegate.exportPayslipPdf(context, storeName, payroll)
    fun exportReportPdf(context: Context, storeName: String, summary: FinancialReportSummary) =
        opsDelegate.exportReportPdf(context, storeName, summary)
    fun exportReportCsv(context: Context, storeName: String, summary: FinancialReportSummary) =
        opsDelegate.exportReportCsv(context, storeName, summary)
}
