package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.RecipeItemType
import com.example.ui.components.LedgerCard
import com.example.ui.components.ProfitHealthBadge
import com.example.ui.components.RecipeItemEditorDialog
import com.example.ui.components.formatPercent
import com.example.ui.components.formatQty
import com.example.ui.components.formatShortThb
import com.example.ui.components.formatThb
import com.example.ui.components.formatUnitCost
import com.example.ui.viewmodel.MenuCostUiState
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuDetailScreen(
    menu: MenuEntity,
    analysis: MenuCostAnalysis,
    uiState: MenuCostUiState,
    onBack: () -> Unit,
    onUpdateMenu: (MenuEntity) -> Unit,
    onDeleteMenu: (String) -> Unit,
    onSaveRecipeItem: (existingId: String?, type: RecipeItemType, refId: String?, name: String, unitCost: Double, qty: Double, unit: String) -> Unit,
    onDeleteRecipeItem: (RecipeItemEntity) -> Unit,
    onBatchScaleChange: (Double) -> Unit,
    onExportPdf: (MenuEntity, MenuCostAnalysis) -> Unit,
    onClearSnackbar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showAddRecipeItem by remember { mutableStateOf(false) }
    var editingRecipeItem by remember { mutableStateOf<RecipeItemEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearSnackbar()
        }
    }

    val itemsForMenu = uiState.recipeItemsByMenuId[menu.id].orEmpty()
    val currentMultiplier = uiState.batchMultipliers[menu.id] ?: 1.0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(menu.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (menu.isSubRecipe) "สูตรย่อย (Sub-Recipe)" else menu.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("menu_detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "กลับ")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onExportPdf(menu, analysis) },
                        modifier = Modifier.testTag("menu_detail_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "ส่งออกใบสูตร PDF")
                    }
                    IconButton(
                        onClick = { onDeleteMenu(menu.id) },
                        modifier = Modifier.testTag("menu_detail_delete_button")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "ลบเมนู",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Sticky Top Summary Bar (Always pinned)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryStat(
                            label = "ต้นทุนรวม",
                            value = formatThb(analysis.totalCost),
                            valueColor = MaterialTheme.colorScheme.onSurface
                        )
                        if (menu.isSubRecipe) {
                            SummaryStat(
                                label = "ผลผลิตสุทธิ",
                                value = "${formatQty(menu.subRecipeYieldQty)} ${menu.subRecipeYieldUnit}",
                                valueColor = MaterialTheme.colorScheme.secondary
                            )
                            SummaryStat(
                                label = "ต้นทุน/หน่วย",
                                value = formatUnitCost(analysis.subRecipeCostPerBaseUnit),
                                valueColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            SummaryStat(
                                label = "ราคาขาย",
                                value = formatShortThb(analysis.sellingPrice),
                                valueColor = MaterialTheme.colorScheme.onSurface
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("กำไรสุทธิ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    ProfitHealthBadge(health = analysis.profitHealth)
                                }
                                Text(
                                    text = "${formatThb(analysis.dineInProfit)} (${formatPercent(analysis.dineInMarginPercent)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (analysis.dineInProfit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!menu.isSubRecipe) {
                    // Real-Time Selling Price Slider & Smart Pricing Card
                    item {
                        val sliderMax = max(300f, (ceil(analysis.totalCost * 6.0 / 50.0) * 50.0).toFloat())
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("จำลองราคาขายหน้าร้าน", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Food Cost ${formatPercent(analysis.foodCostPercent)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (analysis.foodCostPercent <= menu.targetFoodCostPercent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        }
                                    )
                                }

                                Slider(
                                    value = menu.sellingPrice.toFloat().coerceIn(0f, sliderMax),
                                    onValueChange = { newVal ->
                                        onUpdateMenu(menu.copy(sellingPrice = newVal.roundToInt().toDouble()))
                                    },
                                    valueRange = 0f..sliderMax,
                                    modifier = Modifier.testTag("selling_price_slider")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "ราคาแนะนำ (เป้า FC ${formatQty(menu.targetFoodCostPercent)}%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatThb(analysis.recommendedDineInPrice),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            onUpdateMenu(menu.copy(sellingPrice = ceil(analysis.recommendedDineInPrice)))
                                        },
                                        modifier = Modifier.testTag("apply_recommended_price_button")
                                    ) {
                                        Text("ใช้ราคาแนะนำ")
                                    }
                                }
                            }
                        }
                    }

                    // Delivery GP + VAT Simulator Card
                    item {
                        val delivMax = max(450f, (ceil(analysis.recommendedDeliveryPrice * 1.5 / 50.0) * 50.0).toFloat())
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.DeliveryDining, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("จำลองราคาเดลิเวอรี (GP + VAT)", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = formatShortThb(menu.deliveryPrice),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = "หัก GP ${formatQty(menu.gpPercent)}% + VAT ${formatQty(menu.vatPercent)}% (หักจริง ${formatPercent(analysis.deliveryEffectiveFeePercent)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Slider(
                                    value = menu.deliveryPrice.toFloat().coerceIn(0f, delivMax),
                                    onValueChange = { newVal ->
                                        onUpdateMenu(menu.copy(deliveryPrice = newVal.roundToInt().toDouble()))
                                    },
                                    valueRange = 0f..delivMax,
                                    modifier = Modifier.testTag("delivery_price_slider")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    SummaryStat("เงินโอนสุทธิ", formatThb(analysis.deliveryNetReceived), MaterialTheme.colorScheme.onSurface)
                                    SummaryStat(
                                        "กำไรเดลิเวอรี",
                                        formatThb(analysis.deliveryProfit),
                                        if (analysis.deliveryProfit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                    SummaryStat(
                                        "Margin",
                                        formatPercent(analysis.deliveryMarginPercent),
                                        if (analysis.deliveryProfit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("ราคาเดลิเวอรีที่ได้กำไรเท่าหน้าร้าน", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatThb(analysis.recommendedDeliveryPrice), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = {
                                            onUpdateMenu(menu.copy(deliveryPrice = ceil(analysis.recommendedDeliveryPrice)))
                                        },
                                        modifier = Modifier.testTag("match_dine_in_delivery_button")
                                    ) {
                                        Text("ตั้งเท่าหน้าร้าน")
                                    }
                                }
                            }
                        }
                    }
                }

                // Overhead % & Batch Scaler Card
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ค่าใช้จ่ายแฝง (ค่าน้ำ/ไฟ/แก๊ส)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${formatQty(menu.overheadPercent)}% (${formatThb(analysis.overheadCost)})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Slider(
                                value = menu.overheadPercent.toFloat().coerceIn(0f, 50f),
                                onValueChange = { newVal ->
                                    onUpdateMenu(menu.copy(overheadPercent = newVal.roundToInt().toDouble()))
                                },
                                valueRange = 0f..50f,
                                modifier = Modifier.testTag("overhead_slider")
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Scale, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (uiState.planEntitlements.canUseBatchScaler) "Batch Scaler (ปรับสเกลสูตร)" else "Batch Scaler (Pro)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = "รวม x${formatQty(currentMultiplier)}: ${formatThb(analysis.scaledTotalCost)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1.0, 2.0, 5.0, 10.0, 20.0).forEach { mult ->
                                    val selected = kotlin.math.abs(currentMultiplier - mult) < 0.01
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onBatchScaleChange(mult) }
                                            .testTag("detail_scale_${mult.toInt()}")
                                    ) {
                                        Text(
                                            text = "x${mult.toInt()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            textAlign = TextAlign.Center,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Recipe Items Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ส่วนผสมในสูตร (${analysis.itemBreakdowns.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        FilledTonalButton(
                            onClick = { showAddRecipeItem = true },
                            modifier = Modifier.testTag("add_recipe_item_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("เพิ่มส่วนผสม")
                        }
                    }
                }

                if (analysis.itemBreakdowns.isEmpty()) {
                    item {
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("ยังไม่มีส่วนผสมในสูตรนี้", style = MaterialTheme.typography.titleSmall)
                                Text("แตะ \"เพิ่มส่วนผสม\" เพื่อเลือกวัตถุดิบ สูตรย่อย หรือบรรจุภัณฑ์", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(analysis.itemBreakdowns, key = { it.itemId }) { item ->
                        val rawItem = itemsForMenu.firstOrNull { it.id == item.itemId }
                        LedgerCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = rawItem != null) {
                                    editingRecipeItem = rawItem
                                }
                                .testTag("recipe_item_row_${item.itemId}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${item.itemType.labelTh} • ใช้ ${formatQty(item.scaledQty)} ${item.useUnit} (${formatPercent(item.sharePercent)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = formatThb(item.scaledCost),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (rawItem != null) {
                                        IconButton(
                                            onClick = { onDeleteRecipeItem(rawItem) },
                                            modifier = Modifier.testTag("delete_recipe_item_${item.itemId}")
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "ลบรายการส่วนผสม",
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

    if (showAddRecipeItem || editingRecipeItem != null) {
        RecipeItemEditorDialog(
            currentMenuId = menu.id,
            existingItem = editingRecipeItem,
            ingredients = uiState.ingredients,
            subRecipes = uiState.subRecipes,
            onDismiss = {
                showAddRecipeItem = false
                editingRecipeItem = null
            },
            onSave = { type, refId, name, unitCost, qty, unit ->
                onSaveRecipeItem(editingRecipeItem?.id, type, refId, name, unitCost, qty, unit)
                showAddRecipeItem = false
                editingRecipeItem = null
            }
        )
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
