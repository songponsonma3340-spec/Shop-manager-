package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AuthSessionState
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.model.MeasureUnit
import com.example.domain.model.ProfitHealth
import com.example.domain.model.SyncStatus
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val moneyFormat = DecimalFormat("#,##0.00")
private val shortMoneyFormat = DecimalFormat("#,##0.#")
private val unitCostFormat = DecimalFormat("#,##0.0000")

fun formatThb(value: Double): String = "฿${moneyFormat.format(value)}"
fun formatShortThb(value: Double): String = "฿${shortMoneyFormat.format(value)}"
fun formatPercent(value: Double): String = "${DecimalFormat("0.0").format(value)}%"
fun formatUnitCost(value: Double): String = "฿${unitCostFormat.format(value)}"
fun formatQty(value: Double): String = DecimalFormat("#,##0.##").format(value)

@Composable
fun ProfitHealthBadge(
    health: ProfitHealth,
    modifier: Modifier = Modifier
) {
    val (bg, fg, label) = when (health) {
        ProfitHealth.HEALTHY -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "กำไรดี"
        )
        ProfitHealth.TIGHT -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "กำไรตึง"
        )
        ProfitHealth.LOSS -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "เสี่ยงขาดทุน"
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SyncStatusPill(
    session: AuthSessionState,
    syncStatus: SyncStatus,
    pendingCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, bg, fg, text) = when {
        session.isGuest -> Quad(
            Icons.Default.CloudOff,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Guest • Offline"
        )
        syncStatus == SyncStatus.CONFLICT -> Quad(
            Icons.Default.WarningAmber,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "พบขัดแย้ง"
        )
        syncStatus == SyncStatus.PENDING -> Quad(
            Icons.Default.CloudSync,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "รอซิงก์ ($pendingCount)"
        )
        else -> Quad(
            Icons.Default.CloudDone,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "Synced"
        )
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("sync_status_pill"),
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "สถานะการซิงก์ $text",
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        content()
    }
}

@Composable
fun CreateMenuDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, category: String, sellingPrice: Double, isSubRecipe: Boolean, yieldQty: Double, yieldUnit: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("เครื่องดื่ม") }
    var sellingPriceText by remember { mutableStateOf("85") }
    var isSubRecipe by remember { mutableStateOf(false) }
    var yieldQtyText by remember { mutableStateOf("500") }
    var yieldUnit by remember { mutableStateOf(MeasureUnit.G) }

    val categories = listOf("เครื่องดื่ม", "อาหารจานหลัก", "เบเกอรี่", "ของทานเล่น", "สูตรย่อย")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isSubRecipe) "สร้างสูตรย่อย (Sub-Recipe)" else "สร้างเมนูใหม่") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("เป็นสูตรย่อย (ซอส / แป้ง / น้ำเชื่อม)", style = MaterialTheme.typography.labelLarge)
                        Text("นำไปใช้เป็นส่วนผสมในเมนูหลักได้", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = isSubRecipe,
                        onCheckedChange = {
                            isSubRecipe = it
                            if (it) category = "สูตรย่อย" else if (category == "สูตรย่อย") category = "อาหารจานหลัก"
                        },
                        modifier = Modifier.testTag("toggle_sub_recipe")
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isSubRecipe) "ชื่อสูตรย่อย" else "ชื่อเมนู") },
                    placeholder = { Text(if (isSubRecipe) "เช่น ซอสเทอริยากิโฮมเมด" else "เช่น คาปูชิโน่เย็น") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_menu_name_input")
                )

                Text("หมวดหมู่", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.take(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.drop(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (!isSubRecipe) {
                    OutlinedTextField(
                        value = sellingPriceText,
                        onValueChange = { sellingPriceText = it },
                        label = { Text("ราคาขายหน้าร้าน (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_menu_price_input")
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = yieldQtyText,
                            onValueChange = { yieldQtyText = it },
                            label = { Text("ได้ปริมาณสุทธิ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(MeasureUnit.G, MeasureUnit.ML).forEach { u ->
                                FilterChip(
                                    selected = yieldUnit == u,
                                    onClick = { yieldUnit = u },
                                    label = { Text(u.code) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name,
                        category,
                        sellingPriceText.toDoubleOrNull() ?: 0.0,
                        isSubRecipe,
                        yieldQtyText.toDoubleOrNull() ?: 500.0,
                        yieldUnit.code
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_menu_button")
            ) {
                Text("สร้างเลย")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientEditorDialog(
    initial: IngredientEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, category: String, buyPrice: Double, buyQty: Double, buyUnit: MeasureUnit, yieldPercent: Double) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "วัตถุดิบทั่วไป") }
    var buyPriceText by remember { mutableStateOf(initial?.buyPrice?.let { formatQty(it).replace(",", "") } ?: "") }
    var buyQtyText by remember { mutableStateOf(initial?.buyQty?.let { formatQty(it).replace(",", "") } ?: "1") }
    var selectedUnit by remember { mutableStateOf(initial?.let { MeasureUnit.fromCode(it.buyUnit) } ?: MeasureUnit.KG) }
    var yieldText by remember { mutableStateOf(initial?.yieldPercent?.let { formatQty(it).replace(",", "") } ?: "100") }
    var unitMenuExpanded by remember { mutableStateOf(false) }

    val previewCostPerBase = remember(buyPriceText, buyQtyText, selectedUnit, yieldText) {
        val price = buyPriceText.toDoubleOrNull() ?: 0.0
        val qty = buyQtyText.toDoubleOrNull() ?: 1.0
        val yld = yieldText.toDoubleOrNull() ?: 100.0
        CostCalculationEngine.calculateCostPerBaseUnit(price, qty, selectedUnit, yld)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "เพิ่มวัตถุดิบใหม่" else "แก้ไขวัตถุดิบ") },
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
                    label = { Text("ชื่อวัตถุดิบ") },
                    placeholder = { Text("เช่น กุ้งขาวสด / เมล็ดกาแฟคั่วกลาง") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ingredient_name_input")
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("หมวดหมู่") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = buyPriceText,
                    onValueChange = { buyPriceText = it },
                    label = { Text("ราคาที่ซื้อ (฿)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ingredient_price_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyQtyText,
                        onValueChange = { buyQtyText = it },
                        label = { Text("ปริมาณที่ซื้อ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ingredient_qty_input")
                    )

                    ExposedDropdownMenuBox(
                        expanded = unitMenuExpanded,
                        onExpandedChange = { unitMenuExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedUnit.code,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("หน่วยซื้อ") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = unitMenuExpanded,
                            onDismissRequest = { unitMenuExpanded = false }
                        ) {
                            MeasureUnit.entries.forEach { unit ->
                                DropdownMenuItem(
                                    text = { Text(unit.labelTh) },
                                    onClick = {
                                        selectedUnit = unit
                                        unitMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = yieldText,
                    onValueChange = { yieldText = it },
                    label = { Text("Yield % (เปอร์เซ็นต์ใช้ได้จริงหลังตัดแต่ง)") },
                    supportingText = { Text("เช่น ซื้อ 1 kg ปอก/ตัดแต่งเหลือ 650 g ให้ใส่ 65") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ingredient_yield_input")
                )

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
                        Text("ต้นทุนสุทธิต่อหน่วยฐาน", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "${formatUnitCost(previewCostPerBase)} / ${selectedUnit.baseCode}",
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
                    onSave(
                        name,
                        category,
                        buyPriceText.toDoubleOrNull() ?: 0.0,
                        (buyQtyText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.01),
                        selectedUnit,
                        (yieldText.toDoubleOrNull() ?: 100.0).coerceIn(1.0, 100.0)
                    )
                },
                enabled = name.isNotBlank() && (buyPriceText.toDoubleOrNull() ?: -1.0) >= 0.0,
                modifier = Modifier.testTag("save_ingredient_button")
            ) {
                Text("บันทึก")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก")
            }
        }
    )
}

@Composable
fun QuickPriceUpdateDialog(
    ingredient: IngredientEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var priceText by remember {
        mutableStateOf(formatQty(ingredient.buyPrice).replace(",", ""))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("อัปเดตราคาซื้อล่าสุด") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${ingredient.name} (${formatQty(ingredient.buyQty)} ${ingredient.buyUnit})",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "ราคาเดิม: ${formatThb(ingredient.buyPrice)} (Yield ${formatQty(ingredient.yieldPercent)}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("ราคาซื้อใหม่ (฿)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_price_input")
                )
                Text(
                    text = "ระบบจะบันทึกประวัติราคาและคำนวณต้นทุนเมนูที่ใช้วัตถุดิบนี้ให้ใหม่อัตโนมัติ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newPrice = priceText.toDoubleOrNull()
                    if (newPrice != null && newPrice >= 0.0) {
                        onConfirm(newPrice)
                    }
                },
                enabled = (priceText.toDoubleOrNull() ?: -1.0) >= 0.0,
                modifier = Modifier.testTag("confirm_quick_price_button")
            ) {
                Text("อัปเดตราคา")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
fun PriceHistoryDialog(
    ingredientName: String,
    history: List<PriceHistoryEntity>,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yy HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ประวัติราคา: $ingredientName") },
        text = {
            if (history.isEmpty()) {
                Text(
                    "ยังไม่มีประวัติการปรับราคาสำหรับวัตถุดิบนี้",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    history.forEach { entry ->
                        val diff = entry.newPrice - entry.oldPrice
                        val diffColor = if (diff > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${formatThb(entry.oldPrice)} → ${formatThb(entry.newPrice)}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = dateFmt.format(Date(entry.changedAt)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${if (diff >= 0) "+" else ""}${formatThb(diff)}",
                                    color = diffColor,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("ปิด") }
        }
    )
}

@Composable
fun AuthLinkingDialog(
    isSupabaseConfigured: Boolean,
    isSyncing: Boolean,
    onDismiss: () -> Unit,
    onSubmitAuth: (email: String, password: String, isSignUp: Boolean, provider: String, onDone: (Boolean, String) -> Unit) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isSignUp) "สมัครสมาชิก & ผูกข้อมูล" else "เข้าสู่ระบบ & ผูกข้อมูล") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Account Linking: สูตรและวัตถุดิบที่คุณสร้างไว้ในโหมด Guest จะถูกย้ายเข้าบัญชีนี้โดยอัตโนมัติ ไม่สูญหาย",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (!isSupabaseConfigured) {
                    Text(
                        text = "โหมด Offline-First: ระบบจะผูกข้อมูลเข้ากับบัญชีในเครื่องทันที และพร้อมซิงก์ขึ้น Supabase เมื่อเชื่อมต่อ URL/Anon Key",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = {
                        val googleEmail = email.trim().ifBlank { "owner.cafe@gmail.com" }
                        onSubmitAuth(googleEmail, "", false, "google") { ok, msg ->
                            if (ok) onDismiss() else errorMessage = msg
                        }
                    },
                    enabled = !isSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("google_signin_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("G", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("ดำเนินการต่อด้วย Google")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outline))
                    Text("  หรือใช้อีเมล  ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outline))
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = { Text("อีเมล") },
                    placeholder = { Text("chef@yourcafe.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = { Text("รหัสผ่าน (อย่างน้อย 6 ตัว)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input")
                )

                if (errorMessage != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "ข้อผิดพลาด",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                TextButton(
                    onClick = { isSignUp = !isSignUp },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(if (isSignUp) "มีบัญชีแล้ว? เข้าสู่ระบบ" else "ยังไม่มีบัญชี? สมัครสมาชิกใหม่")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitAuth(email, password, isSignUp, "email") { ok, msg ->
                        if (ok) onDismiss() else errorMessage = msg
                    }
                },
                enabled = !isSyncing,
                modifier = Modifier.testTag("auth_submit_button")
            ) {
                Text(if (isSignUp) "สมัครและผูกข้อมูล" else "เข้าสู่ระบบ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ไว้ทีหลัง") }
        }
    )
}
