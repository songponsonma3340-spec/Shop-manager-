package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.IngredientEntity
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.engine.InventoryStockEngine
import com.example.domain.model.MeasureUnit
import com.example.domain.model.StockMovementType
import com.example.ui.components.IngredientStockAdjustmentDialog
import com.example.ui.components.LedgerCard
import com.example.ui.components.PriceHistoryDialog
import com.example.ui.components.QuickPriceUpdateDialog
import com.example.ui.components.RecipeDeductionDialog
import com.example.ui.components.RecommendedGearDialog
import com.example.ui.components.StockMovementsDialog
import com.example.ui.components.SummaryMetricColumn
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.components.formatUnitCost
import com.example.ui.localization.AppStrings
import com.example.ui.viewmodel.MenuCostUiState

@Composable
fun IngredientsScreen(
    uiState: MenuCostUiState,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onOpenAddIngredient: () -> Unit,
    onOpenEditIngredient: (IngredientEntity) -> Unit,
    onQuickUpdatePrice: (ingredientId: String, newPrice: Double) -> Unit,
    onAdjustIngredientStock: (
        ingredientId: String,
        movementType: StockMovementType,
        qty: Double,
        unit: MeasureUnit,
        minStockBaseQty: Double,
        note: String
    ) -> Unit,
    onDeductStockForMenu: (menuId: String, portions: Double, note: String) -> Unit,
    onDeleteIngredient: (String) -> Unit,
    onDismissPriceImpact: () -> Unit,
    onOpenPlansSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var quickUpdateTarget by remember { mutableStateOf<IngredientEntity?>(null) }
    var historyTarget by remember { mutableStateOf<IngredientEntity?>(null) }
    var stockAdjustTarget by remember { mutableStateOf<IngredientEntity?>(null) }
    var showRecipeDeductDialog by remember { mutableStateOf(false) }
    var showStockLedgerDialog by remember { mutableStateOf(false) }
    var showRecommendedGear by remember { mutableStateOf(false) }
    var showHistoryUpgradePrompt by remember { mutableStateOf(false) }

    val categories = remember(uiState.ingredients) {
        listOf("ทั้งหมด") + uiState.ingredients.map { it.category }.distinct().sorted()
    }
    val filtered = uiState.ingredients.filter { ing ->
        val matchCat = uiState.selectedIngredientCategory == "ทั้งหมด" ||
            ing.category.equals(uiState.selectedIngredientCategory, ignoreCase = true)
        val matchSearch = uiState.ingredientSearchQuery.isBlank() ||
            ing.name.contains(uiState.ingredientSearchQuery, ignoreCase = true) ||
            ing.category.contains(uiState.ingredientSearchQuery, ignoreCase = true)
        matchCat && matchSearch
    }

    val totalIngredientStockValue = remember(uiState.ingredients) {
        uiState.ingredients.sumOf { InventoryStockEngine.calculateIngredientStockValue(it) }
    }
    val lowStockCount = remember(uiState.ingredients) {
        uiState.ingredients.count { InventoryStockEngine.isIngredientLowStock(it) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddIngredient,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_ingredient")
            ) {
                Icon(Icons.Default.Add, contentDescription = "เพิ่มวัตถุดิบ")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "คลังวัตถุดิบ & สต็อก (ไม่จำกัดรายการ)",
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "วัตถุดิบทั้งหมด ${uiState.ingredients.size} รายการ • สิทธิ์ใช้งานไม่จำกัดทุกแพ็กเกจ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (uiState.recommendedItems.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showRecommendedGear = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ingredients_recommended_gear_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("อุปกรณ์ที่แนะนำ", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryMetricColumn(
                                label = strings.inventoryValueLabel,
                                value = formatThb(totalIngredientStockValue),
                                color = MaterialTheme.colorScheme.primary
                            )
                            SummaryMetricColumn(
                                label = strings.lowStockBadge,
                                value = "$lowStockCount",
                                color = if (lowStockCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            SummaryMetricColumn(
                                label = strings.ingredientsCountLabel,
                                value = "${uiState.ingredients.size}",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showRecipeDeductDialog = true },
                                enabled = uiState.menus.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("open_recipe_deduction_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(strings.deductByRecipeAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showStockLedgerDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("open_stock_ledger_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(strings.stockLedgerAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.ingredientSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("ค้นหาวัตถุดิบ เช่น เนื้อ, มัทฉะ...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.ingredientSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "ล้างคำค้น")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ingredient_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = uiState.selectedIngredientCategory == cat,
                            onClick = { onCategorySelect(cat) },
                            label = { Text(cat) }
                        )
                    }
                }

                // Impact Alert when ingredient price updated
                val impact = uiState.latestPriceImpact
                AnimatedVisibility(visible = impact != null) {
                    if (impact != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.WarningAmber,
                                    contentDescription = "ผลกระทบต่อเมนู",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ปรับราคา ${impact.ingredientName}: ${formatThb(impact.oldPrice)} → ${formatThb(impact.newPrice)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = if (impact.affectedMenuNames.isEmpty()) {
                                            "ยังไม่มีเมนูที่ผูกกับวัตถุดิบนี้"
                                        } else {
                                            "ต้นทุนเมนูเปลี่ยนอัตโนมัติ: ${impact.affectedMenuNames.joinToString(", ")}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                IconButton(onClick = onDismissPriceImpact, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "ปิด")
                                }
                            }
                        }
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columnCount = when {
                    maxWidth >= 960.dp -> 3
                    maxWidth >= 600.dp -> 2
                    else -> 1
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columnCount),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("ไม่พบวัตถุดิบ ลองกด + เพื่อเพิ่มรายการใหม่")
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { ing ->
                        val unit = MeasureUnit.fromCode(ing.buyUnit)
                        val isLowStock = InventoryStockEngine.isIngredientLowStock(ing)
                        val stockDisplay = InventoryStockEngine.formatIngredientStockDisplay(ing.stockBaseQty, ing.buyUnit)
                        val stockValue = InventoryStockEngine.calculateIngredientStockValue(ing)
                        val usedInMenus = remember(ing.id, uiState.menus, uiState.recipeItemsByMenuId) {
                            CostCalculationEngine.findAffectedMenuNames(
                                ing.id,
                                uiState.menus,
                                uiState.recipeItemsByMenuId
                            )
                        }
                        LedgerCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ingredient_card_${ing.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ing.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${ing.category} • ซื้อ ${formatThb(ing.buyPrice)} / ${formatQty(ing.buyQty)} ${ing.buyUnit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (isLowStock) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                shape = MaterialTheme.shapes.small
                                            ) {
                                                Text(
                                                    text = strings.lowStockBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            color = if (ing.yieldPercent < 100.0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Text(
                                                text = "Yield ${formatQty(ing.yieldPercent)}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (ing.yieldPercent < 100.0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "คงเหลือ: $stockDisplay",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "มูลค่า ${formatThb(stockValue)} • ขั้นต่ำ ${formatQty(ing.minStockBaseQty)} ${unit.baseCode}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = { stockAdjustTarget = ing },
                                            modifier = Modifier
                                                .height(38.dp)
                                                .testTag("adjust_ing_stock_btn_${ing.id}"),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(strings.stockInOutAction, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "ต้นทุนสุทธิ/หน่วยฐาน",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${formatUnitCost(ing.costPerBaseUnit)} / ${unit.baseCode}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (usedInMenus.isNotEmpty()) {
                                            Text(
                                                text = "ใช้ใน ${usedInMenus.size} สูตร",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { quickUpdateTarget = ing },
                                            modifier = Modifier
                                                .height(40.dp)
                                                .testTag("quick_price_btn_${ing.id}"),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Icon(Icons.Default.PriceChange, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("อัปเดตราคา", style = MaterialTheme.typography.labelMedium)
                                        }
                                        IconButton(
                                            onClick = {
                                                if (uiState.planEntitlements.canViewPriceSpikeHistory) {
                                                    historyTarget = ing
                                                } else {
                                                    showHistoryUpgradePrompt = true
                                                }
                                            },
                                            modifier = Modifier.testTag("history_btn_${ing.id}")
                                        ) {
                                            Icon(Icons.Default.History, contentDescription = "ประวัติราคา")
                                        }
                                        IconButton(
                                            onClick = { onOpenEditIngredient(ing) },
                                            modifier = Modifier.testTag("edit_ing_btn_${ing.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "แก้ไขวัตถุดิบ")
                                        }
                                        IconButton(
                                            onClick = { onDeleteIngredient(ing.id) },
                                            modifier = Modifier.testTag("delete_ing_btn_${ing.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "ลบวัตถุดิบ",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    quickUpdateTarget?.let { target ->
        QuickPriceUpdateDialog(
            ingredient = target,
            onDismiss = { quickUpdateTarget = null },
            onConfirm = { newPrice ->
                onQuickUpdatePrice(target.id, newPrice)
                quickUpdateTarget = null
            }
        )
    }

    historyTarget?.let { target ->
        val list = uiState.recentPriceHistory.filter { it.ingredientId == target.id }
        PriceHistoryDialog(
            ingredientName = target.name,
            history = list,
            onDismiss = { historyTarget = null }
        )
    }

    stockAdjustTarget?.let { target ->
        IngredientStockAdjustmentDialog(
            ingredient = target,
            language = uiState.language,
            onDismiss = { stockAdjustTarget = null },
            onConfirm = { type, qty, unit, minBase, note ->
                onAdjustIngredientStock(target.id, type, qty, unit, minBase, note)
                stockAdjustTarget = null
            }
        )
    }

    if (showRecipeDeductDialog) {
        RecipeDeductionDialog(
            menus = uiState.menus,
            ingredients = uiState.ingredients,
            recipeItemsByMenuId = uiState.recipeItemsByMenuId,
            onDismiss = { showRecipeDeductDialog = false },
            onConfirm = { menuId, portions, note ->
                onDeductStockForMenu(menuId, portions, note)
                showRecipeDeductDialog = false
            }
        )
    }

    if (showStockLedgerDialog) {
        StockMovementsDialog(
            movements = uiState.recentStockMovements,
            language = uiState.language,
            onDismiss = { showStockLedgerDialog = false }
        )
    }

    if (showRecommendedGear) {
        RecommendedGearDialog(
            items = uiState.recommendedItems,
            language = uiState.language,
            onDismiss = { showRecommendedGear = false }
        )
    }

    if (showHistoryUpgradePrompt) {
        AlertDialog(
            onDismissRequest = { showHistoryUpgradePrompt = false },
            title = { Text("ประวัติและการแจ้งเตือนราคาวัตถุดิบ (Pro)") },
            text = {
                Text("ฟีเจอร์ Price Spike Alert & History เปิดให้ใช้งานเต็มระบบในแพ็กเกจ Pro / Lifetime หรือรับสิทธิ์ทดลองใช้ฟรี 7 วันผ่านรหัสแนะนำเพื่อนในหน้าตั้งค่า")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHistoryUpgradePrompt = false
                        onOpenPlansSettings()
                    }
                ) {
                    Text("ดูแพ็กเกจ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHistoryUpgradePrompt = false }) {
                    Text("ปิด")
                }
            }
        )
    }
}
