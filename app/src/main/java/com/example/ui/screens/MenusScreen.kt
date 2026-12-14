package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import com.example.ui.components.LedgerCard
import com.example.ui.components.ProfitHealthBadge
import com.example.ui.components.RecommendedGearDialog
import com.example.ui.components.formatPercent
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.components.formatUnitCost
import com.example.ui.viewmodel.MenuCostUiState

@Composable
fun MenusScreen(
    uiState: MenuCostUiState,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onBatchScaleChange: (String, Double) -> Unit,
    onOpenMenuDetail: (String) -> Unit,
    onOpenCreateMenu: () -> Unit,
    onOpenPlansSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showRecommendedGear by remember { mutableStateOf(false) }
    val categories = listOf("ทั้งหมด", "เครื่องดื่ม", "อาหารจานหลัก", "เบเกอรี่", "สูตรย่อย")
    val filteredMenus = uiState.menus.filter { menu ->
        val matchesCategory = when (uiState.selectedMenuCategory) {
            "ทั้งหมด" -> true
            "สูตรย่อย" -> menu.isSubRecipe
            else -> !menu.isSubRecipe && menu.category.equals(uiState.selectedMenuCategory, ignoreCase = true)
        }
        val matchesSearch = uiState.menuSearchQuery.isBlank() ||
            menu.name.contains(uiState.menuSearchQuery, ignoreCase = true) ||
            menu.category.contains(uiState.menuSearchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenCreateMenu,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_menu")
            ) {
                Icon(Icons.Default.Add, contentDescription = "สร้างเมนูใหม่")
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
                            text = "เมนูและสูตรอาหาร (ไม่จำกัดรายการ)",
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "สูตรอาหารและเมนูหลัก ${uiState.regularMenus.size} รายการ • ไม่จำกัดจำนวน • คำนวณต้นทุน & GP เต็มระบบ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (uiState.recommendedItems.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showRecommendedGear = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("menus_recommended_gear_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("อุปกรณ์ที่แนะนำ", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.menuSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("ค้นหาชื่อเมนู หรือหมวดหมู่...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.menuSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "ล้างคำค้น")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = uiState.selectedMenuCategory == cat,
                            onClick = { onCategorySelect(cat) },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("menu_cat_$cat")
                        )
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredMenus.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "ไม่พบเมนูที่ค้นหา ลองเปลี่ยนหมวดหมู่หรือสร้างเมนูใหม่",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredMenus, key = { it.id }) { menu ->
                        val analysis = uiState.analysesByMenuId[menu.id]
                        if (analysis != null) {
                            val currentMultiplier = uiState.batchMultipliers[menu.id] ?: 1.0
                            LedgerCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMenuDetail(menu.id) }
                                    .testTag("menu_card_${menu.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = menu.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${menu.category} • ${analysis.itemBreakdowns.size} รายการส่วนผสม",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (menu.isSubRecipe) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = MaterialTheme.shapes.small
                                            ) {
                                                Text(
                                                    "สูตรย่อย",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        } else {
                                            ProfitHealthBadge(health = analysis.profitHealth)
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                                    if (menu.isSubRecipe) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            MetricColumn("ต้นทุนรวมหม้อ (x${formatQty(currentMultiplier)})", formatThb(analysis.scaledTotalCost))
                                            MetricColumn("ผลผลิตที่ได้", "${formatQty(menu.subRecipeYieldQty * currentMultiplier)} ${menu.subRecipeYieldUnit}")
                                            MetricColumn("ต้นทุนต่อหน่วย", formatUnitCost(analysis.subRecipeCostPerBaseUnit))
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            MetricColumn("ต้นทุน (x${formatQty(currentMultiplier)})", formatThb(analysis.scaledTotalCost))
                                            MetricColumn("ขายหน้าร้าน", formatThb(analysis.sellingPrice))
                                            MetricColumn(
                                                label = "กำไร (${formatPercent(analysis.dineInMarginPercent)})",
                                                value = formatThb(analysis.dineInProfit),
                                                valueColor = if (analysis.dineInProfit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                            )
                                        }
                                        Text(
                                            text = "Food Cost ${formatPercent(analysis.foodCostPercent)}  •  เดลิเวอรี ${formatThb(analysis.deliveryPrice)} (กำไร ${formatThb(analysis.deliveryProfit)})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Quick Batch Scaler Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Scale,
                                            contentDescription = "ปรับสเกลสูตร",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (uiState.planEntitlements.canUseBatchScaler) "สเกล:" else "สเกล (Pro):",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        listOf(1.0, 2.0, 5.0, 10.0).forEach { mult ->
                                            val selected = kotlin.math.abs(currentMultiplier - mult) < 0.01
                                            Surface(
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier
                                                    .clickable { onBatchScaleChange(menu.id, mult) }
                                                    .testTag("scale_${menu.id}_${mult.toInt()}")
                                            ) {
                                                Text(
                                                    text = "x${mult.toInt()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
    }

    if (showRecommendedGear) {
        RecommendedGearDialog(
            items = uiState.recommendedItems,
            language = uiState.language,
            onDismiss = { showRecommendedGear = false }
        )
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
