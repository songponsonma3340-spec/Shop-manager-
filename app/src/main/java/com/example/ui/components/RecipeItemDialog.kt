package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.domain.model.MeasureUnit
import com.example.domain.model.RecipeItemType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeItemEditorDialog(
    currentMenuId: String,
    existingItem: RecipeItemEntity?,
    ingredients: List<IngredientEntity>,
    subRecipes: List<MenuEntity>,
    onDismiss: () -> Unit,
    onSave: (
        itemType: RecipeItemType,
        referenceId: String?,
        customName: String,
        unitCost: Double,
        useQty: Double,
        useUnit: String
    ) -> Unit
) {
    var selectedType by remember {
        mutableStateOf(
            existingItem?.let { RecipeItemType.fromWire(it.itemType) } ?: RecipeItemType.INGREDIENT
        )
    }

    val availableSubRecipes = remember(subRecipes, currentMenuId) {
        subRecipes.filter { it.id != currentMenuId }
    }

    var selectedIngredient by remember {
        mutableStateOf(
            existingItem?.referenceId?.let { refId -> ingredients.firstOrNull { it.id == refId } }
                ?: ingredients.firstOrNull()
        )
    }
    var selectedSubRecipe by remember {
        mutableStateOf(
            existingItem?.referenceId?.let { refId -> availableSubRecipes.firstOrNull { it.id == refId } }
                ?: availableSubRecipes.firstOrNull()
        )
    }
    var packagingName by remember { mutableStateOf(existingItem?.customName ?: "") }
    var packagingCostText by remember {
        mutableStateOf(existingItem?.unitCost?.let { formatQty(it).replace(",", "") } ?: "5.0")
    }
    var useQtyText by remember {
        mutableStateOf(existingItem?.useQty?.let { formatQty(it).replace(",", "") } ?: "10")
    }

    val defaultUnit = when (selectedType) {
        RecipeItemType.INGREDIENT -> selectedIngredient?.let { MeasureUnit.fromCode(it.buyUnit) } ?: MeasureUnit.G
        RecipeItemType.SUB_RECIPE -> selectedSubRecipe?.let { MeasureUnit.fromCode(it.subRecipeYieldUnit) } ?: MeasureUnit.G
        RecipeItemType.PACKAGING -> MeasureUnit.PIECE
    }
    var selectedUnit by remember {
        mutableStateOf(existingItem?.let { MeasureUnit.fromCode(it.useUnit) } ?: defaultUnit)
    }

    var refDropdownExpanded by remember { mutableStateOf(false) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    val compatibleUnits = when (selectedType) {
        RecipeItemType.INGREDIENT -> MeasureUnit.compatibleUnitsFor(
            selectedIngredient?.let { MeasureUnit.fromCode(it.buyUnit) } ?: MeasureUnit.G
        )
        RecipeItemType.SUB_RECIPE -> MeasureUnit.compatibleUnitsFor(
            selectedSubRecipe?.let { MeasureUnit.fromCode(it.subRecipeYieldUnit) } ?: MeasureUnit.G
        )
        RecipeItemType.PACKAGING -> listOf(MeasureUnit.PIECE)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingItem == null) "เพิ่มส่วนผสม / บรรจุภัณฑ์" else "แก้ไขส่วนผสม") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecipeItemType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                selectedUnit = when (type) {
                                    RecipeItemType.INGREDIENT -> selectedIngredient?.let { MeasureUnit.fromCode(it.buyUnit) } ?: MeasureUnit.G
                                    RecipeItemType.SUB_RECIPE -> selectedSubRecipe?.let { MeasureUnit.fromCode(it.subRecipeYieldUnit) } ?: MeasureUnit.G
                                    RecipeItemType.PACKAGING -> MeasureUnit.PIECE
                                }
                            },
                            label = { Text(type.labelTh) },
                            modifier = Modifier.testTag("recipe_type_${type.wireValue}")
                        )
                    }
                }

                when (selectedType) {
                    RecipeItemType.INGREDIENT -> {
                        if (ingredients.isEmpty()) {
                            Text("ยังไม่มีวัตถุดิบในคลัง กรุณาเพิ่มวัตถุดิบก่อน")
                        } else {
                            ExposedDropdownMenuBox(
                                expanded = refDropdownExpanded,
                                onExpandedChange = { refDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedIngredient?.name ?: "",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("เลือกวัตถุดิบ") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = refDropdownExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = refDropdownExpanded,
                                    onDismissRequest = { refDropdownExpanded = false }
                                ) {
                                    ingredients.forEach { ing ->
                                        DropdownMenuItem(
                                            text = { Text("${ing.name} (${formatUnitCost(ing.costPerBaseUnit)}/${MeasureUnit.fromCode(ing.buyUnit).baseCode})") },
                                            onClick = {
                                                selectedIngredient = ing
                                                val buyU = MeasureUnit.fromCode(ing.buyUnit)
                                                selectedUnit = MeasureUnit.compatibleUnitsFor(buyU).first()
                                                refDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    RecipeItemType.SUB_RECIPE -> {
                        if (availableSubRecipes.isEmpty()) {
                            Text("ยังไม่มีสูตรย่อย (สามารถสร้างสูตรย่อยได้ที่หน้าเมนู)")
                        } else {
                            ExposedDropdownMenuBox(
                                expanded = refDropdownExpanded,
                                onExpandedChange = { refDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedSubRecipe?.name ?: "",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("เลือกสูตรย่อย (Sub-Recipe)") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = refDropdownExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = refDropdownExpanded,
                                    onDismissRequest = { refDropdownExpanded = false }
                                ) {
                                    availableSubRecipes.forEach { sub ->
                                        DropdownMenuItem(
                                            text = { Text(sub.name) },
                                            onClick = {
                                                selectedSubRecipe = sub
                                                val yieldU = MeasureUnit.fromCode(sub.subRecipeYieldUnit)
                                                selectedUnit = MeasureUnit.compatibleUnitsFor(yieldU).first()
                                                refDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    RecipeItemType.PACKAGING -> {
                        OutlinedTextField(
                            value = packagingName,
                            onValueChange = { packagingName = it },
                            label = { Text("ชื่อบรรจุภัณฑ์") },
                            placeholder = { Text("เช่น แก้ว + ฝา + ถุงหิ้ว") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = packagingCostText,
                            onValueChange = { packagingCostText = it },
                            label = { Text("ต้นทุนต่อชิ้น (฿)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = useQtyText,
                        onValueChange = { useQtyText = it },
                        label = { Text("ปริมาณที่ใช้") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recipe_item_qty_input")
                    )

                    ExposedDropdownMenuBox(
                        expanded = unitDropdownExpanded,
                        onExpandedChange = { unitDropdownExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedUnit.code,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("หน่วย") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitDropdownExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = unitDropdownExpanded,
                            onDismissRequest = { unitDropdownExpanded = false }
                        ) {
                            compatibleUnits.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u.labelTh) },
                                    onClick = {
                                        selectedUnit = u
                                        unitDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val isValid = when (selectedType) {
                RecipeItemType.INGREDIENT -> selectedIngredient != null
                RecipeItemType.SUB_RECIPE -> selectedSubRecipe != null
                RecipeItemType.PACKAGING -> packagingName.isNotBlank()
            } && (useQtyText.toDoubleOrNull() ?: 0.0) > 0.0

            Button(
                onClick = {
                    val qty = useQtyText.toDoubleOrNull() ?: 1.0
                    when (selectedType) {
                        RecipeItemType.INGREDIENT -> {
                            val ing = selectedIngredient!!
                            onSave(RecipeItemType.INGREDIENT, ing.id, ing.name, 0.0, qty, selectedUnit.code)
                        }
                        RecipeItemType.SUB_RECIPE -> {
                            val sub = selectedSubRecipe!!
                            onSave(RecipeItemType.SUB_RECIPE, sub.id, sub.name, 0.0, qty, selectedUnit.code)
                        }
                        RecipeItemType.PACKAGING -> {
                            onSave(
                                RecipeItemType.PACKAGING,
                                null,
                                packagingName.trim(),
                                packagingCostText.toDoubleOrNull() ?: 0.0,
                                qty,
                                MeasureUnit.PIECE.code
                            )
                        }
                    }
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_recipe_item_button")
            ) {
                Text("บันทึก")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}
