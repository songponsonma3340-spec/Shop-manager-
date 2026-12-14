package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.SampleDataSeeder
import com.example.data.local.entity.IngredientEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.PdpaConsentState
import com.example.domain.model.PrivacyDisclosureType
import com.example.domain.model.ShopModule
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.components.CreateMenuDialog
import com.example.ui.components.IngredientEditorDialog
import com.example.ui.components.PdpaFirstRunConsentModal
import com.example.ui.components.ProminentDisclosureDialog
import com.example.ui.components.ShopModalDrawerSheet
import com.example.ui.components.ShopPermanentDrawerSheet
import com.example.ui.localization.AppStrings
import com.example.ui.screens.AdminSecurityScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceReportsScreen
import com.example.ui.screens.HrManagementScreen
import com.example.ui.screens.IngredientsScreen
import com.example.ui.screens.MenuDetailScreen
import com.example.ui.screens.MenusScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MenuCostTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.MenuCostUiState
import com.example.ui.viewmodel.MenuCostViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.data.remote.PersonalDriveBackupService
import com.example.util.LocalBackupManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE)
        )
        setContent {
            MenuCostTheme {
                AppContent()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as? MenuCostApp)?.playBillingManager?.startConnection()
    }

    override fun onStop() {
        super.onStop()
        (application as? MenuCostApp)?.let { app ->
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val dao = app.database.menuCostDao()
                    val opsDao = app.database.shopOperationsDao()
                    LocalBackupManager.performAutoBackupOnExit(this@MainActivity, dao, opsDao)
                    PersonalDriveBackupService.trySilentBackgroundSync(this@MainActivity, dao, opsDao)
                }
            }
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as MenuCostApp }
    val scope = rememberCoroutineScope()
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val pdpaConsent by app.pdpaRepository.consentStateFlow.collectAsStateWithLifecycle(initialValue = null)
    val sessionState by app.sessionPreferences.sessionFlow.collectAsStateWithLifecycle(initialValue = null)

    val consent = pdpaConsent
    if (consent == null) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    if (!consent.hasConsented) {
        PdpaFirstRunConsentModal(
            initialLanguage = AppLanguage.fromCode(sessionState?.languageCode ?: "th"),
            onSaveConsent = { cloudBackup, diagnostics, actionType ->
                scope.launch {
                    app.pdpaRepository.saveConsent(
                        userId = currentUser?.uid ?: SampleDataSeeder.LOCAL_GUEST_ID,
                        cloudBackupConsent = cloudBackup,
                        diagnosticsConsent = diagnostics,
                        actionType = actionType
                    )
                }
            }
        )
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: MenuCostViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val appInstance = checkNotNull(this[APPLICATION_KEY]) as MenuCostApp
                        MenuCostViewModel(
                            repository = appInstance.repository,
                            currentUserId = uid,
                            operationsRepository = appInstance.operationsRepository,
                            playBillingManager = appInstance.playBillingManager,
                            pdpaRepository = appInstance.pdpaRepository
                        )
                    }
                }
            )
            MenuCostAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun MenuCostAppRoot(viewModel: MenuCostViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { AppStrings.forLanguage(uiState.language) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showCreateMenuDialog by remember { mutableStateOf(false) }
    var showIngredientDialog by remember { mutableStateOf(false) }
    var editingIngredient by remember { mutableStateOf<IngredientEntity?>(null) }
    var pendingExportDisclosure by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val primaryModules = remember { AppTab.entries.map { it.module }.toSet() }
    BackHandler(enabled = uiState.activeMenuDetailId == null && uiState.activeModule !in primaryModules) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    val activeMenu = uiState.activeMenuDetailId?.let { id ->
        uiState.menus.firstOrNull { it.id == id }
    }
    val activeAnalysis = activeMenu?.let { uiState.analysesByMenuId[it.id] }

    if (activeMenu != null && activeAnalysis != null) {
        MenuDetailScreen(
            menu = activeMenu,
            analysis = activeAnalysis,
            uiState = uiState,
            onBack = { viewModel.closeMenuDetail() },
            onUpdateMenu = { viewModel.updateMenuPricing(it) },
            onDeleteMenu = { viewModel.deleteMenu(it) },
            onSaveRecipeItem = { existingId, type, refId, name, unitCost, qty, unit ->
                viewModel.addOrUpdateRecipeItem(
                    menuId = activeMenu.id,
                    existingItemId = existingId,
                    itemType = type,
                    referenceId = refId,
                    customName = name,
                    unitCost = unitCost,
                    useQty = qty,
                    useUnit = unit
                )
            },
            onDeleteRecipeItem = { viewModel.deleteRecipeItem(it) },
            onBatchScaleChange = { mult -> viewModel.setBatchMultiplier(activeMenu.id, mult) },
            onExportPdf = { menu, analysis ->
                pendingExportDisclosure = { viewModel.exportMenuPdf(context, menu, analysis) }
            },
            onClearSnackbar = { viewModel.clearSnackbar() }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val usePermanentDrawer = maxWidth >= 960.dp
            val useNavigationRail = maxWidth >= 600.dp && !usePermanentDrawer

            val mainScaffold: @Composable () -> Unit = {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        ShopManagerTopBar(
                            uiState = uiState,
                            strings = strings,
                            showMenuButton = !usePermanentDrawer,
                            onOpenDrawer = {
                                scope.launch { drawerState.open() }
                            },
                            onOpenSettings = {
                                viewModel.selectModule(ShopModule.SETTINGS)
                            },
                            onToggleLanguage = {
                                val next = if (uiState.language == AppLanguage.TH) AppLanguage.EN else AppLanguage.TH
                                viewModel.setLanguage(next)
                            },
                            onSyncNow = { viewModel.syncNow() }
                        )
                    },
                    bottomBar = {
                        if (!usePermanentDrawer && !useNavigationRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = uiState.activeModule == tab.module
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label(uiState.language)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label(uiState.language),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = uiState.activeModule == tab.module
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label(uiState.language)
                                            )
                                        },
                                        label = { Text(tab.label(uiState.language)) },
                                        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(modifier = Modifier.widthIn(max = 1200.dp)) {
                                when (uiState.activeModule) {
                                    ShopModule.DASHBOARD -> DashboardScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        onOpenMenuDetail = { viewModel.openMenuDetail(it) },
                                        onOpenNewMenuDialog = { showCreateMenuDialog = true },
                                        onOpenNewIngredientDialog = {
                                            editingIngredient = null
                                            showIngredientDialog = true
                                        },
                                        onOpenModulesDrawer = {
                                            scope.launch { drawerState.open() }
                                        },
                                        onDismissPriceImpact = { viewModel.dismissPriceImpact() }
                                    )

                                    ShopModule.MENU_RECIPE -> MenusScreen(
                                        uiState = uiState,
                                        onSearchChange = { viewModel.updateMenuSearch(it) },
                                        onCategorySelect = { viewModel.selectMenuCategory(it) },
                                        onBatchScaleChange = { menuId, mult -> viewModel.setBatchMultiplier(menuId, mult) },
                                        onOpenMenuDetail = { viewModel.openMenuDetail(it) },
                                        onOpenCreateMenu = { showCreateMenuDialog = true },
                                        onOpenPlansSettings = { viewModel.selectModule(ShopModule.SETTINGS) }
                                    )

                                    ShopModule.PRODUCTS -> ProductsScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        onSearchChange = { viewModel.updateProductSearch(it) },
                                        onCategorySelect = { viewModel.selectProductCategory(it) },
                                        onSaveProduct = { existingId, sku, barcode, name, cat, linkedMenuId, sellingPrice, costPrice, stockUnit, currentStock, minStockThreshold, trackStock ->
                                            viewModel.saveProduct(
                                                existingId = existingId,
                                                sku = sku,
                                                barcode = barcode,
                                                name = name,
                                                category = cat,
                                                linkedMenuId = linkedMenuId,
                                                sellingPrice = sellingPrice,
                                                costPrice = costPrice,
                                                stockUnit = stockUnit,
                                                currentStock = currentStock,
                                                minStockThreshold = minStockThreshold,
                                                trackStock = trackStock
                                            )
                                        },
                                        onAdjustProductStock = { prodId, type, qty, unitCost, note ->
                                            viewModel.adjustProductStock(prodId, type, qty, unitCost, note)
                                        },
                                        onDeleteProduct = { viewModel.deleteProduct(it) }
                                    )

                                    ShopModule.INVENTORY -> IngredientsScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        onSearchChange = { viewModel.updateIngredientSearch(it) },
                                        onCategorySelect = { viewModel.selectIngredientCategory(it) },
                                        onOpenAddIngredient = {
                                            editingIngredient = null
                                            showIngredientDialog = true
                                        },
                                        onOpenEditIngredient = { ing ->
                                            editingIngredient = ing
                                            showIngredientDialog = true
                                        },
                                        onQuickUpdatePrice = { id, newPrice ->
                                            viewModel.quickUpdateIngredientPrice(id, newPrice)
                                        },
                                        onAdjustIngredientStock = { id, type, qty, unit, minBase, note ->
                                            viewModel.adjustIngredientStock(id, type, qty, unit, minBase, note)
                                        },
                                        onDeductStockForMenu = { menuId, portions, note ->
                                            viewModel.deductStockForMenu(menuId, portions, note)
                                        },
                                        onDeleteIngredient = { viewModel.deleteIngredient(it) },
                                        onDismissPriceImpact = { viewModel.dismissPriceImpact() },
                                        onOpenPlansSettings = { viewModel.selectModule(ShopModule.SETTINGS) }
                                    )

                                    ShopModule.POS -> PosScreen(
                                        uiState = uiState,
                                        onCheckout = { idempotencyKey, cart, channel, method, discount, cashTendered, slipRef, note, customerId, cashierId, onSuccess ->
                                            viewModel.checkoutPos(
                                                idempotencyKey = idempotencyKey,
                                                cart = cart,
                                                channel = channel,
                                                paymentMethod = method,
                                                discountAmount = discount,
                                                cashTendered = cashTendered,
                                                slipReference = slipRef,
                                                note = note,
                                                customerId = customerId,
                                                cashierEmployeeId = cashierId,
                                                analysesByMenuId = uiState.analysesByMenuId,
                                                onOrderCreated = onSuccess
                                            )
                                        },
                                        onExportReceiptPdf = { storeName, order, items ->
                                            pendingExportDisclosure = {
                                                viewModel.exportReceiptPdf(context, storeName, order, items)
                                            }
                                        },
                                        onOpenSettings = { viewModel.selectModule(ShopModule.SETTINGS) }
                                    )

                                    ShopModule.ORDERS -> OrdersScreen(
                                        uiState = uiState,
                                        onVoidOrRefund = { orderId, status, reason, restoreStock ->
                                            viewModel.voidOrRefundOrder(orderId, status, reason, restoreStock)
                                        },
                                        onExportReceiptPdf = { storeName, order, items ->
                                            pendingExportDisclosure = {
                                                viewModel.exportReceiptPdf(context, storeName, order, items)
                                            }
                                        }
                                    )

                                    ShopModule.CUSTOMERS -> CustomersScreen(
                                        uiState = uiState,
                                        onSaveCustomer = { existingId, name, phone, email, points, note ->
                                            viewModel.saveCustomer(existingId, name, phone, email, points, note)
                                        },
                                        onDeleteCustomer = { viewModel.deleteCustomer(it) }
                                    )

                                    ShopModule.EMPLOYEES,
                                    ShopModule.ATTENDANCE,
                                    ShopModule.LEAVE_MANAGEMENT,
                                    ShopModule.PAYROLL -> HrManagementScreen(
                                        uiState = uiState,
                                        activeHrModule = uiState.activeModule,
                                        onSelectHrModule = { viewModel.selectModule(it) },
                                        onSaveEmployee = { existingId, name, phone, role, salary, hourly, commission, active ->
                                            viewModel.saveEmployee(existingId, name, phone, role, salary, hourly, commission, active)
                                        },
                                        onDeleteEmployee = { viewModel.deleteEmployee(it) },
                                        onClockIn = { empId, shift -> viewModel.clockIn(empId, shift) },
                                        onClockOut = { recId -> viewModel.clockOut(recId) },
                                        onSubmitLeave = { empId, type, start, end, days, reason ->
                                            viewModel.submitLeave(empId, type, start, end, days, reason)
                                        },
                                        onReviewLeave = { leaveId, status -> viewModel.reviewLeave(leaveId, status) },
                                        onGeneratePayroll = { empId, period, bonus, deduction ->
                                            viewModel.generatePayroll(empId, period, bonus, deduction)
                                        },
                                        onUpdatePayrollStatus = { payId, status ->
                                            viewModel.updatePayrollStatus(payId, status)
                                        },
                                        onExportPayslipPdf = { storeName, payroll ->
                                            pendingExportDisclosure = {
                                                viewModel.exportPayslipPdf(context, storeName, payroll)
                                            }
                                        }
                                    )

                                    ShopModule.EXPENSES,
                                    ShopModule.REPORTS -> FinanceReportsScreen(
                                        uiState = uiState,
                                        activeFinanceModule = uiState.activeModule,
                                        onSelectFinanceModule = { viewModel.selectModule(it) },
                                        onSelectReportRange = { viewModel.setReportRange(it) },
                                        onSaveExpense = { existingId, title, cat, amount, vendor, note ->
                                            viewModel.saveExpense(existingId, title, cat, amount, vendor, note)
                                        },
                                        onDeleteExpense = { viewModel.deleteExpense(it) },
                                        onExportReportPdf = { storeName, summary ->
                                            pendingExportDisclosure = {
                                                viewModel.exportReportPdf(context, storeName, summary)
                                            }
                                        },
                                        onExportReportCsv = { storeName, summary ->
                                            pendingExportDisclosure = {
                                                viewModel.exportReportCsv(context, storeName, summary)
                                            }
                                        }
                                    )

                                    ShopModule.PERMISSIONS,
                                    ShopModule.AUDIT_LOGS -> AdminSecurityScreen(
                                        uiState = uiState,
                                        activeSecurityModule = uiState.activeModule,
                                        onSelectSecurityModule = { viewModel.selectModule(it) },
                                        onSwitchActiveRole = { viewModel.switchActiveRole(it) },
                                        onUpdateRolePermission = { role, perms ->
                                            viewModel.updateRolePermission(role, perms)
                                        }
                                    )

                                    ShopModule.SETTINGS -> SettingsScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        onSelectLanguage = { viewModel.setLanguage(it) },
                                        onSyncNow = { viewModel.syncNow() },
                                        onResolveConflictsLocalWins = { viewModel.resolveConflictsLocalWins() },
                                        onSaveBusinessDefaults = { gp, vat, ov, fc ->
                                            viewModel.updateBusinessDefaults(gp, vat, ov, fc)
                                        },
                                        onSaveStoreConfig = { storeName, storeId, promptPayId ->
                                            viewModel.updateStoreConfig(storeName, storeId, promptPayId)
                                        },
                                        onSavePersonalProfile = { displayName, email ->
                                            viewModel.savePersonalProfile(displayName, email)
                                        },
                                        onSaveShopProfile = { storeName, storeId, address, phone, promptPayId ->
                                            viewModel.saveShopProfile(storeName, storeId, address, phone, promptPayId)
                                        },
                                        onExportMenuPdf = { menu, analysis ->
                                            pendingExportDisclosure = {
                                                viewModel.exportMenuPdf(context, menu, analysis)
                                            }
                                        },
                                        onSelectSimulatedTier = { tier -> viewModel.switchSimulatedPlanTier(tier) },
                                        onPreviewBillingUpgrade = { sku ->
                                            viewModel.launchPlayBillingPurchase(context.findActivity(), sku)
                                        },
                                        onRestorePurchases = { viewModel.restorePlayBillingPurchases() },
                                        onApplyReferralCode = { code -> viewModel.applyReferralCode(code) },
                                        onExportBackup = { uri -> viewModel.exportBackup(context, uri) },
                                        onImportBackup = { uri -> viewModel.restoreBackup(context, uri) },
                                        onExportPortabilityCsv = { uri -> viewModel.exportPortabilityCsv(context, uri) },
                                        onSyncToPersonalDrive = { accessToken ->
                                            viewModel.syncToPersonalDrive(context, accessToken)
                                        },
                                        onRestoreFromPersonalDrive = { accessToken ->
                                            viewModel.restoreFromPersonalDrive(context, accessToken)
                                        },
                                        onDriveAuthMessage = { msg -> viewModel.showMessage(msg) },
                                        onUpdatePdpaConsent = { cloudBackup, diagnostics, actionType ->
                                            viewModel.updatePdpaConsent(cloudBackup, diagnostics, actionType)
                                        },
                                        onWithdrawOptionalConsents = { viewModel.withdrawOptionalConsents() },
                                        onEraseAllUserData = { credManager, token ->
                                            viewModel.eraseAllUserDataAndAccount(credManager, token)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (usePermanentDrawer) {
                PermanentNavigationDrawer(
                    drawerContent = {
                        ShopPermanentDrawerSheet(
                            activeModule = uiState.activeModule,
                            language = uiState.language,
                            strings = strings,
                            onSelectModule = { module -> viewModel.selectModule(module) }
                        )
                    },
                    content = mainScaffold
                )
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ShopModalDrawerSheet(
                            activeModule = uiState.activeModule,
                            language = uiState.language,
                            strings = strings,
                            onSelectModule = { module ->
                                viewModel.selectModule(module)
                                scope.launch { drawerState.close() }
                            }
                        )
                    },
                    content = mainScaffold
                )
            }
        }
    }

    if (showCreateMenuDialog) {
        CreateMenuDialog(
            onDismiss = { showCreateMenuDialog = false },
            onCreate = { name, cat, price, isSub, yieldQty, yieldUnit ->
                viewModel.createMenu(name, cat, price, isSub, yieldQty, yieldUnit)
                showCreateMenuDialog = false
            }
        )
    }

    if (showIngredientDialog) {
        IngredientEditorDialog(
            initial = editingIngredient,
            onDismiss = {
                showIngredientDialog = false
                editingIngredient = null
            },
            onSave = { name, cat, price, qty, unit, yieldPct, minStockBase, initialStockBase ->
                viewModel.saveIngredient(
                    existingId = editingIngredient?.id,
                    name = name,
                    category = cat,
                    buyPrice = price,
                    buyQty = qty,
                    buyUnit = unit,
                    yieldPercent = yieldPct,
                    minStockBaseQty = minStockBase,
                    initialStockBaseQty = initialStockBase
                )
                showIngredientDialog = false
                editingIngredient = null
            }
        )
    }

    pendingExportDisclosure?.let { action ->
        ProminentDisclosureDialog(
            type = PrivacyDisclosureType.STORAGE_EXPORT,
            language = uiState.language,
            onConfirm = {
                pendingExportDisclosure = null
                action()
            },
            onDismiss = { pendingExportDisclosure = null }
        )
    }
}

@Composable
private fun ShopManagerTopBar(
    uiState: MenuCostUiState,
    strings: AppStrings,
    showMenuButton: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSyncNow: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showMenuButton) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = strings.openNavigationMenu,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.activeModule == ShopModule.DASHBOARD) {
                                strings.appName
                            } else {
                                uiState.activeModule.title(uiState.language)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (uiState.activeModule == ShopModule.DASHBOARD) {
                                "${strings.appSubtitle} • ${uiState.session.displayName}"
                            } else {
                                strings.appName
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onToggleLanguage,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topbar_language_toggle")
                    ) {
                        Text(
                            text = uiState.language.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("topbar_settings_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.activeModule == ShopModule.SETTINGS) {
                                Icons.Filled.Settings
                            } else {
                                Icons.Outlined.Settings
                            },
                            contentDescription = ShopModule.SETTINGS.title(uiState.language),
                            tint = if (uiState.activeModule == ShopModule.SETTINGS) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    AppTab.POS -> if (selected) Icons.Filled.PointOfSale else Icons.Outlined.PointOfSale
    AppTab.PRODUCTS -> if (selected) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag
    AppTab.INGREDIENTS -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
    AppTab.MENUS -> if (selected) Icons.Filled.RestaurantMenu else Icons.Outlined.RestaurantMenu
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
