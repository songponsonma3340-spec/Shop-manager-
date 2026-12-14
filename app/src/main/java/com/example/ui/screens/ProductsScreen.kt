package com.example.ui.screens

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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.local.entity.ProductEntity
import com.example.domain.engine.InventoryStockEngine
import com.example.domain.model.StockMovementType
import com.example.ui.components.LedgerCard
import com.example.ui.components.ProductEditorDialog
import com.example.ui.components.ProductStockAdjustmentDialog
import com.example.ui.components.SummaryMetricColumn
import com.example.ui.components.formatPercent
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.localization.AppStrings
import com.example.ui.viewmodel.MenuCostUiState

@Composable
fun ProductsScreen(
    uiState: MenuCostUiState,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onSaveProduct: (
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
    ) -> Unit,
    onAdjustProductStock: (productId: String, StockMovementType, qty: Double, unitCost: Double, note: String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var stockTarget by remember { mutableStateOf<ProductEntity?>(null) }

    val categories = remember(uiState.products) {
        listOf("ทั้งหมด") + uiState.products.map { it.category }.distinct().sorted()
    }
    val filtered = uiState.products.filter { prod ->
        val matchCat = uiState.selectedProductCategory == "ทั้งหมด" ||
            prod.category.equals(uiState.selectedProductCategory, ignoreCase = true)
        val q = uiState.productSearchQuery.trim()
        val matchSearch = q.isBlank() ||
            prod.name.contains(q, ignoreCase = true) ||
            prod.sku.contains(q, ignoreCase = true) ||
            prod.barcode.contains(q, ignoreCase = true) ||
            prod.category.contains(q, ignoreCase = true)
        matchCat && matchSearch
    }

    val totalRetailStockValue = remember(uiState.products, uiState.analysesByMenuId) {
        uiState.products.sumOf { InventoryStockEngine.calculateProductStockValue(it, uiState.analysesByMenuId) }
    }
    val lowStockCount = remember(uiState.products) {
        uiState.products.count { InventoryStockEngine.isProductLowStock(it) }
    }
    val menuById = remember(uiState.menus) { uiState.menus.associateBy { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showEditorDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_product")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addProduct)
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
                Text("${strings.productsTitle} (${uiState.products.size})", style = MaterialTheme.typography.headlineSmall)

                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryMetricColumn(
                            label = strings.productsCountLabel,
                            value = "${uiState.products.size}",
                            color = MaterialTheme.colorScheme.primary
                        )
                        SummaryMetricColumn(
                            label = strings.inventoryValueLabel,
                            value = formatThb(totalRetailStockValue),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        SummaryMetricColumn(
                            label = strings.lowStockBadge,
                            value = "$lowStockCount",
                            color = if (lowStockCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.productSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.productSearchHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.productSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = uiState.selectedProductCategory == cat,
                            onClick = { onCategorySelect(cat) },
                            label = { Text(cat) }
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
                                    Text("ไม่พบสินค้า ลองกด + เพื่อเพิ่ม SKU ใหม่")
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { prod ->
                        val unitCost = InventoryStockEngine.effectiveProductUnitCost(prod, uiState.analysesByMenuId)
                        val margin = prod.sellingPrice - unitCost
                        val marginPct = if (prod.sellingPrice > 0.0) (margin / prod.sellingPrice) * 100.0 else 0.0
                        val isLow = InventoryStockEngine.isProductLowStock(prod)
                        val linkedMenu = prod.linkedMenuId?.let { menuById[it] }

                        LedgerCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("product_card_${prod.id}")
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
                                            text = prod.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(prod.category)
                                                if (prod.sku.isNotBlank()) append(" • SKU ${prod.sku}")
                                                if (prod.barcode.isNotBlank()) append(" • ${prod.barcode}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (isLow) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.WarningAmber,
                                                    contentDescription = strings.lowStockBadge,
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = strings.lowStockBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    } else if (linkedMenu != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Link,
                                                    contentDescription = "Recipe linked",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "สูตร: ${linkedMenu.name}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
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
                                            text = "ขาย ${formatThb(prod.sellingPrice)} • ทุน ${formatThb(unitCost)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (prod.trackStock) {
                                                "กำไร ${formatThb(margin)} (${formatPercent(marginPct)}) • คงเหลือ ${formatQty(prod.currentStock)} ${prod.stockUnit}"
                                            } else {
                                                "กำไร ${formatThb(margin)} (${formatPercent(marginPct)}) • ทำตามสั่ง"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (prod.trackStock) {
                                            FilledTonalButton(
                                                onClick = { stockTarget = prod },
                                                modifier = Modifier
                                                    .height(40.dp)
                                                    .testTag("product_stock_btn_${prod.id}"),
                                                contentPadding = PaddingValues(horizontal = 10.dp)
                                            ) {
                                                Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text(strings.stockInOutAction, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                editingProduct = prod
                                                showEditorDialog = true
                                            },
                                            modifier = Modifier.testTag("edit_product_btn_${prod.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "แก้ไขสินค้า")
                                        }
                                        IconButton(
                                            onClick = { onDeleteProduct(prod.id) },
                                            modifier = Modifier.testTag("delete_product_btn_${prod.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "ลบสินค้า",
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

    if (showEditorDialog) {
        ProductEditorDialog(
            initial = editingProduct,
            regularMenus = uiState.regularMenus,
            analysesByMenuId = uiState.analysesByMenuId,
            language = uiState.language,
            onDismiss = {
                showEditorDialog = false
                editingProduct = null
            },
            onSave = { sku, barcode, name, cat, linkedMenuId, sellingPrice, costPrice, stockUnit, currentStock, minStockThreshold, trackStock ->
                onSaveProduct(
                    editingProduct?.id,
                    sku,
                    barcode,
                    name,
                    cat,
                    linkedMenuId,
                    sellingPrice,
                    costPrice,
                    stockUnit,
                    currentStock,
                    minStockThreshold,
                    trackStock
                )
                showEditorDialog = false
                editingProduct = null
            }
        )
    }

    stockTarget?.let { target ->
        val unitCost = InventoryStockEngine.effectiveProductUnitCost(target, uiState.analysesByMenuId)
        ProductStockAdjustmentDialog(
            product = target,
            language = uiState.language,
            onDismiss = { stockTarget = null },
            onConfirm = { type, qty, note ->
                onAdjustProductStock(target.id, type, qty, unitCost, note)
                stockTarget = null
            }
        )
    }
}
