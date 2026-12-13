package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.entity.IngredientEntity
import com.example.ui.components.AuthLinkingDialog
import com.example.ui.components.CreateMenuDialog
import com.example.ui.components.IngredientEditorDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.IngredientsScreen
import com.example.ui.screens.MenuDetailScreen
import com.example.ui.screens.MenusScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MenuCostTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.MenuCostViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE)
        )
        setContent {
            MenuCostTheme {
                MenuCostAppRoot()
            }
        }
    }
}

@Composable
fun MenuCostAppRoot(viewModel: MenuCostViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateMenuDialog by remember { mutableStateOf(false) }
    var showIngredientDialog by remember { mutableStateOf(false) }
    var editingIngredient by remember { mutableStateOf<IngredientEntity?>(null) }
    var showAuthDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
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
            onExportPdf = { menu, analysis -> viewModel.exportMenuPdf(context, menu, analysis) }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.labelTh
                                        )
                                    },
                                    label = { Text(tab.labelTh) },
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
                                val selected = uiState.selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.labelTh
                                        )
                                    },
                                    label = { Text(tab.labelTh) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(modifier = Modifier.widthIn(max = 840.dp)) {
                            when (uiState.selectedTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    uiState = uiState,
                                    onOpenMenuDetail = { viewModel.openMenuDetail(it) },
                                    onOpenNewMenuDialog = { showCreateMenuDialog = true },
                                    onOpenNewIngredientDialog = {
                                        editingIngredient = null
                                        showIngredientDialog = true
                                    },
                                    onOpenSyncOrAuth = {
                                        if (uiState.session.isGuest) showAuthDialog = true else viewModel.syncNow()
                                    },
                                    onDismissPriceImpact = { viewModel.dismissPriceImpact() }
                                )

                                AppTab.MENUS -> MenusScreen(
                                    uiState = uiState,
                                    onSearchChange = { viewModel.updateMenuSearch(it) },
                                    onCategorySelect = { viewModel.selectMenuCategory(it) },
                                    onBatchScaleChange = { menuId, mult -> viewModel.setBatchMultiplier(menuId, mult) },
                                    onOpenMenuDetail = { viewModel.openMenuDetail(it) },
                                    onOpenCreateMenu = { showCreateMenuDialog = true }
                                )

                                AppTab.INGREDIENTS -> IngredientsScreen(
                                    uiState = uiState,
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
                                    onDeleteIngredient = { viewModel.deleteIngredient(it) },
                                    onDismissPriceImpact = { viewModel.dismissPriceImpact() }
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    uiState = uiState,
                                    onOpenAuthDialog = { showAuthDialog = true },
                                    onSignOutToGuest = { viewModel.signOutToGuest() },
                                    onSyncNow = { viewModel.syncNow() },
                                    onResolveConflictsLocalWins = { viewModel.resolveConflictsLocalWins() },
                                    onSaveBusinessDefaults = { gp, vat, ov, fc ->
                                        viewModel.updateBusinessDefaults(gp, vat, ov, fc)
                                    },
                                    onExportMenuPdf = { menu, analysis ->
                                        viewModel.exportMenuPdf(context, menu, analysis)
                                    }
                                )
                            }
                        }
                    }
                }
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
            onSave = { name, cat, price, qty, unit, yieldPct ->
                viewModel.saveIngredient(
                    existingId = editingIngredient?.id,
                    name = name,
                    category = cat,
                    buyPrice = price,
                    buyQty = qty,
                    buyUnit = unit,
                    yieldPercent = yieldPct
                )
                showIngredientDialog = false
                editingIngredient = null
            }
        )
    }

    if (showAuthDialog) {
        AuthLinkingDialog(
            isSupabaseConfigured = uiState.isSupabaseConfigured,
            isSyncing = uiState.isSyncing,
            onDismiss = { showAuthDialog = false },
            onSubmitAuth = { email, password, isSignUp, provider, onDone ->
                viewModel.signInAndLinkGuestData(email, password, isSignUp, provider, onDone)
            }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    AppTab.MENUS -> if (selected) Icons.Filled.RestaurantMenu else Icons.Outlined.RestaurantMenu
    AppTab.INGREDIENTS -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
    AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
