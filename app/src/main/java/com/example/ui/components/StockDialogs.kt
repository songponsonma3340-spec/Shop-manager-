package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.domain.engine.InventoryStockEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.MeasureUnit
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.StockMovementType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorDialog(
    initial: ProductEntity?,
    regularMenus: List<MenuEntity>,
    analysesByMenuId: Map<String, MenuCostAnalysis>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var sku by remember { mutableStateOf(initial?.sku ?: "") }
    var barcode by remember { mutableStateOf(initial?.barcode ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "เครื่องดื่ม") }
    var linkedMenuId by remember { mutableStateOf(initial?.linkedMenuId) }
    var sellingPriceText by remember { mutableStateOf(initial?.sellingPrice?.let { formatQty(it).replace(",", "") } ?: "") }
    var costPriceText by remember { mutableStateOf(initial?.costPrice?.let { formatQty(it).replace(",", "") } ?: "0") }
    var stockUnit by remember { mutableStateOf(initial?.stockUnit ?: "ชิ้น") }
    var currentStockText by remember { mutableStateOf(initial?.currentStock?.let { formatQty(it).replace(",", "") } ?: "0") }
    var minThresholdText by remember { mutableStateOf(initial?.minStockThreshold?.let { formatQty(it).replace(",", "") } ?: "0") }
    var trackStock by remember { mutableStateOf(initial?.trackStock ?: true) }
    var menuPickerExpanded by remember { mutableStateOf(false) }

    val selectedLinkedMenu = regularMenus.firstOrNull { it.id == linkedMenuId }
    val linkedCost = selectedLinkedMenu?.let { analysesByMenuId[it.id]?.totalCost }
    val effectiveCost = linkedCost ?: (costPriceText.toDoubleOrNull() ?: 0.0)
    val sellingPriceVal = sellingPriceText.toDoubleOrNull() ?: 0.0
    val margin = sellingPriceVal - effectiveCost

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) {
                    if (language == AppLanguage.TH) "เพิ่มสินค้าใหม่" else "Add Product"
                } else {
                    if (language == AppLanguage.TH) "แก้ไขสินค้า" else "Edit Product"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (language == AppLanguage.TH) "ชื่อสินค้า" else "Product Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_sku_input")
                    )
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text("Barcode") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_barcode_input")
                    )
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(if (language == AppLanguage.TH) "หมวดหมู่" else "Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = menuPickerExpanded,
                    onExpandedChange = { menuPickerExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedLinkedMenu?.name ?: if (language == AppLanguage.TH) "ไม่ผูกสูตร (สินค้าขายปลีก)" else "Standalone (No Recipe Link)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (language == AppLanguage.TH) "เชื่อมสูตรอาหาร (ดึงต้นทุนอัตโนมัติ)" else "Link Menu Recipe") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuPickerExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("product_recipe_link_picker")
                    )
                    ExposedDropdownMenu(
                        expanded = menuPickerExpanded,
                        onDismissRequest = { menuPickerExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (language == AppLanguage.TH) "ไม่ผูกสูตร (สินค้าขายปลีก)" else "Standalone (No Recipe Link)") },
                            onClick = {
                                linkedMenuId = null
                                menuPickerExpanded = false
                            }
                        )
                        regularMenus.forEach { menu ->
                            val cost = analysesByMenuId[menu.id]?.totalCost ?: 0.0
                            DropdownMenuItem(
                                text = { Text("${menu.name} (${formatThb(cost)})") },
                                onClick = {
                                    linkedMenuId = menu.id
                                    if (name.isBlank()) name = menu.name
                                    if (sellingPriceText.isBlank() && menu.sellingPrice > 0.0) {
                                        sellingPriceText = formatQty(menu.sellingPrice).replace(",", "")
                                    }
                                    category = menu.category
                                    stockUnit = "แก้ว/จาน"
                                    trackStock = false
                                    menuPickerExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sellingPriceText,
                        onValueChange = { sellingPriceText = it },
                        label = { Text(if (language == AppLanguage.TH) "ราคาขาย (฿)" else "Selling Price (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_selling_price_input")
                    )
                    OutlinedTextField(
                        value = if (linkedCost != null) formatQty(linkedCost).replace(",", "") else costPriceText,
                        onValueChange = { if (linkedCost == null) costPriceText = it },
                        readOnly = linkedCost != null,
                        label = { Text(if (linkedCost != null) "ต้นทุนสูตร (฿)" else "ต้นทุน/หน่วย (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_cost_price_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (language == AppLanguage.TH) "นับสต็อกสินค้าสำเร็จรูป" else "Track SKU Stock",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (trackStock) "ติดตามจำนวนคงเหลือและแจ้งเตือนใกล้หมด" else "ทำสดตามสั่ง (ตัดสต็อกจากวัตถุดิบในสูตร)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = trackStock,
                        onCheckedChange = { trackStock = it },
                        modifier = Modifier.testTag("product_track_stock_switch")
                    )
                }

                if (trackStock) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stockUnit,
                            onValueChange = { stockUnit = it },
                            label = { Text("หน่วยนับ") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = currentStockText,
                            onValueChange = { currentStockText = it },
                            label = { Text("คงเหลือ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_stock_qty_input")
                        )
                        OutlinedTextField(
                            value = minThresholdText,
                            onValueChange = { minThresholdText = it },
                            label = { Text("ขั้นต่ำ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_min_stock_input")
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("กำไรเบื้องต้น/หน่วย", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = formatThb(margin),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (margin >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        sku,
                        barcode,
                        name,
                        category,
                        linkedMenuId,
                        sellingPriceVal.coerceAtLeast(0.0),
                        effectiveCost.coerceAtLeast(0.0),
                        stockUnit,
                        (currentStockText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        (minThresholdText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        trackStock
                    )
                },
                enabled = name.isNotBlank() && sellingPriceVal >= 0.0,
                modifier = Modifier.testTag("save_product_button")
            ) {
                Text(if (language == AppLanguage.TH) "บันทึก" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == AppLanguage.TH) "ยกเลิก" else "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientStockAdjustmentDialog(
    ingredient: IngredientEntity,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (StockMovementType, qty: Double, unit: MeasureUnit, minStockBaseQty: Double, note: String) -> Unit
) {
    val buyUnit = remember(ingredient.buyUnit) { MeasureUnit.fromCode(ingredient.buyUnit) }
    val compatibleUnits = remember(buyUnit) { MeasureUnit.compatibleUnitsFor(buyUnit) }

    var movementType by remember { mutableStateOf(StockMovementType.STOCK_IN) }
    var qtyText by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf(buyUnit) }
    var minThresholdText by remember { mutableStateOf(formatQty(ingredient.minStockBaseQty).replace(",", "")) }
    var note by remember { mutableStateOf("") }
    var unitExpanded by remember { mutableStateOf(false) }

    val inputVal = qtyText.toDoubleOrNull() ?: 0.0
    val convertedBase = InventoryStockEngine.convertToIngredientBaseQty(inputVal, selectedUnit, buyUnit)
    val projectedBase = when (movementType) {
        StockMovementType.STOCK_IN -> ingredient.stockBaseQty + convertedBase
        StockMovementType.STOCK_OUT, StockMovementType.RECIPE_DEDUCTION -> (ingredient.stockBaseQty - convertedBase).coerceAtLeast(0.0)
        StockMovementType.ADJUSTMENT -> convertedBase.coerceAtLeast(0.0)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("จัดการสต็อก: ${ingredient.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "คงเหลือปัจจุบัน: ${InventoryStockEngine.formatIngredientStockDisplay(ingredient.stockBaseQty, ingredient.buyUnit)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        StockMovementType.STOCK_IN,
                        StockMovementType.STOCK_OUT,
                        StockMovementType.ADJUSTMENT
                    ).forEach { type ->
                        FilterChip(
                            selected = movementType == type,
                            onClick = { movementType = type },
                            label = { Text(type.label(language), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("stock_type_${type.wireValue}")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = {
                            Text(
                                if (movementType == StockMovementType.ADJUSTMENT) "ยอดคงเหลือใหม่" else "จำนวน"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stock_adjust_qty_input")
                    )

                    ExposedDropdownMenuBox(
                        expanded = unitExpanded,
                        onExpandedChange = { unitExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedUnit.code,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("หน่วย") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = unitExpanded,
                            onDismissRequest = { unitExpanded = false }
                        ) {
                            compatibleUnits.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u.labelTh) },
                                    onClick = {
                                        selectedUnit = u
                                        unitExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = minThresholdText,
                    onValueChange = { minThresholdText = it },
                    label = { Text("จุดแจ้งเตือนใกล้หมด (${buyUnit.baseCode})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("หมายเหตุ (เช่น ซื้อเข้าแม็คโคร / ของเสีย)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("ยอดหลังบันทึก", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = InventoryStockEngine.formatIngredientStockDisplay(projectedBase, ingredient.buyUnit),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toDoubleOrNull() ?: 0.0
                    val minBase = (minThresholdText.toDoubleOrNull() ?: ingredient.minStockBaseQty).coerceAtLeast(0.0)
                    onConfirm(movementType, qty, selectedUnit, minBase, note)
                },
                enabled = (qtyText.toDoubleOrNull() ?: -1.0) >= 0.0,
                modifier = Modifier.testTag("confirm_ingredient_stock_button")
            ) {
                Text("ยืนยัน")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
fun ProductStockAdjustmentDialog(
    product: ProductEntity,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (StockMovementType, qty: Double, note: String) -> Unit
) {
    var movementType by remember { mutableStateOf(StockMovementType.STOCK_IN) }
    var qtyText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ปรับสต็อกสินค้า: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "คงเหลือปัจจุบัน: ${formatQty(product.currentStock)} ${product.stockUnit}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        StockMovementType.STOCK_IN,
                        StockMovementType.STOCK_OUT,
                        StockMovementType.ADJUSTMENT
                    ).forEach { type ->
                        FilterChip(
                            selected = movementType == type,
                            onClick = { movementType = type },
                            label = { Text(type.label(language), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = {
                        Text(
                            if (movementType == StockMovementType.ADJUSTMENT) "ยอดคงเหลือใหม่ (${product.stockUnit})"
                            else "จำนวน (${product.stockUnit})"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_stock_adjust_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("หมายเหตุ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toDoubleOrNull() ?: 0.0
                    onConfirm(movementType, qty, note)
                },
                enabled = (qtyText.toDoubleOrNull() ?: -1.0) >= 0.0,
                modifier = Modifier.testTag("confirm_product_stock_button")
            ) {
                Text("ยืนยัน")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDeductionDialog(
    menus: List<MenuEntity>,
    ingredients: List<IngredientEntity>,
    recipeItemsByMenuId: Map<String, List<RecipeItemEntity>>,
    onDismiss: () -> Unit,
    onConfirm: (menuId: String, portions: Double, note: String) -> Unit
) {
    val activeMenus = remember(menus) { menus.filter { !it.isDeleted } }
    var selectedMenu by remember(activeMenus) { mutableStateOf(activeMenus.firstOrNull()) }
    var portionsText by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }

    val portions = (portionsText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0)
    val plan = remember(selectedMenu, portions, ingredients, activeMenus, recipeItemsByMenuId) {
        selectedMenu?.let { menu ->
            InventoryStockEngine.buildRecipeDeductionPlan(
                menu = menu,
                portions = portions,
                ingredientsById = ingredients.associateBy { it.id },
                menusById = activeMenus.associateBy { it.id },
                allItemsByMenuId = recipeItemsByMenuId
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ตัดสต็อกตามสูตรอาหาร") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = menuExpanded,
                    onExpandedChange = { menuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedMenu?.name ?: "ไม่มีเมนู",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("เลือกเมนู / สูตร") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("deduct_recipe_menu_picker")
                    )
                    ExposedDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        activeMenus.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.name) },
                                onClick = {
                                    selectedMenu = m
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = portionsText,
                    onValueChange = { portionsText = it },
                    label = { Text("จำนวนที่ผลิต / ขาย (ที่/แก้ว)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deduct_recipe_portions_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("หมายเหตุ (เช่น รอบผลิตเช้า)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (plan != null) {
                    Text("รายการวัตถุดิบที่จะถูกตัด:", style = MaterialTheme.typography.labelLarge)
                    if (plan.lines.isEmpty()) {
                        Text(
                            "สูตรนี้ยังไม่มีวัตถุดิบในคลังที่ผูกไว้",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        plan.lines.forEach { line ->
                            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(line.ingredient.name, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "คงเหลือ ${formatQty(line.currentBaseQty)} → ${formatQty(line.resultingBaseQty)} ${line.unitCode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (line.shortfallBaseQty > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "-${formatQty(line.requiredBaseQty)} ${line.unitCode}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val m = selectedMenu
                    if (m != null && portions > 0.0) {
                        onConfirm(m.id, portions, note)
                    }
                },
                enabled = selectedMenu != null && portions > 0.0 && (plan?.lines?.isNotEmpty() == true),
                modifier = Modifier.testTag("confirm_recipe_deduction_button")
            ) {
                Text("ยืนยันตัดสต็อก")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
fun StockMovementsDialog(
    movements: List<StockMovementEntity>,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yy HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (language == AppLanguage.TH) "ประวัติเคลื่อนไหวสต็อก" else "Stock Movement Ledger") },
        text = {
            if (movements.isEmpty()) {
                Text(
                    text = if (language == AppLanguage.TH) "ยังไม่มีรายการรับเข้าหรือตัดสต็อก" else "No stock movements recorded yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    movements.take(40).forEach { mov ->
                        val type = StockMovementType.fromWire(mov.movementType)
                        val isPositive = mov.quantityDeltaBase >= 0.0
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = mov.targetName,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${if (isPositive) "+" else ""}${formatQty(mov.quantityDeltaBase)} ${mov.unitCode}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                Text(
                                    text = "${type.label(language)} • คงเหลือ ${formatQty(mov.balanceAfterBase)} ${mov.unitCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (mov.note.isNotBlank()) {
                                    Text(
                                        text = mov.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = dateFmt.format(Date(mov.createdAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == AppLanguage.TH) "ปิด" else "Close")
            }
        }
    )
}
