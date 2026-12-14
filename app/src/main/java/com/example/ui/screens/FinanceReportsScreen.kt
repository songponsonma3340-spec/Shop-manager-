package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.entity.DEFAULT_STORE_ID
import com.example.data.local.entity.ExpenseEntity
import com.example.domain.engine.FinancialReportSummary
import com.example.domain.engine.ReportRange
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPermission
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ShopModule
import com.example.ui.components.LedgerCard
import com.example.ui.components.SummaryMetricColumn
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.viewmodel.MenuCostUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FinanceReportsScreen(
    uiState: MenuCostUiState,
    activeFinanceModule: ShopModule,
    onSelectFinanceModule: (ShopModule) -> Unit,
    onSelectReportRange: (ReportRange) -> Unit,
    onSaveExpense: (existingId: String?, title: String, category: ExpenseCategory, amount: Double, vendor: String, note: String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onExportReportPdf: (storeName: String, summary: FinancialReportSummary) -> Unit,
    onExportReportCsv: (storeName: String, summary: FinancialReportSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val isThai = uiState.language == AppLanguage.TH
    val canManageExpenses = AppPermission.MANAGE_EXPENSES in uiState.operations.activePermissions
    val canViewReports = AppPermission.VIEW_REPORTS in uiState.operations.activePermissions
    val storeName = uiState.profile?.storeName?.ifBlank { DEFAULT_STORE_ID } ?: "Shop Manager"
    val dateFmt = remember { SimpleDateFormat("dd MMM yy HH:mm", Locale.getDefault()) }

    var expenseCategoryFilter by remember { mutableStateOf<ExpenseCategory?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val tabs = listOf(
        ShopModule.EXPENSES to (if (isThai) "รายจ่าย" else "Expenses"),
        ShopModule.REPORTS to (if (isThai) "รายงานการเงิน" else "Reports & P&L")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEach { (mod, label) ->
                    FilterChip(
                        selected = activeFinanceModule == mod,
                        onClick = { onSelectFinanceModule(mod) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("finance_tab_${mod.id}")
                    )
                }
            }
        }

        if (activeFinanceModule == ShopModule.EXPENSES) {
            val filteredExpenses = uiState.operations.expenses.filter { exp ->
                expenseCategoryFilter == null || exp.category == expenseCategoryFilter!!.wireValue
            }
            val totalFiltered = filteredExpenses.sumOf { it.amount }

            item {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryMetricColumn(
                            label = if (isThai) "ยอดรายจ่ายรวม" else "Total Expenses",
                            value = formatThb(totalFiltered),
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(
                            onClick = { editingExpense = null; showExpenseDialog = true },
                            enabled = canManageExpenses,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("expense_add_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isThai) "บันทึกรายจ่าย" else "Add Expense")
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = expenseCategoryFilter == null,
                            onClick = { expenseCategoryFilter = null },
                            label = { Text(if (isThai) "ทั้งหมด" else "All") }
                        )
                    }
                    items(ExpenseCategory.entries) { cat ->
                        FilterChip(
                            selected = expenseCategoryFilter == cat,
                            onClick = { expenseCategoryFilter = cat },
                            label = { Text(cat.label(uiState.language)) }
                        )
                    }
                }
            }

            if (filteredExpenses.isEmpty()) {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = if (isThai) "ยังไม่มีรายการรายจ่าย" else "No expenses recorded",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (isThai) "รายจ่ายจริงที่บันทึกจะถูกนำไปคำนวณกำไรสุทธิบน Dashboard และรายงาน P&L ทันที"
                                else "Recorded expenses feed directly into real Dashboard and P&L net profit metrics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredExpenses, key = { it.id }) { exp ->
                    val cat = ExpenseCategory.fromWire(exp.category)
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${cat.label(uiState.language)} • ${dateFmt.format(Date(exp.spentAt))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (exp.vendor.isNotBlank() || exp.receiptNote.isNotBlank()) {
                                    Text(
                                        listOf(exp.vendor, exp.receiptNote).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                "-${formatThb(exp.amount)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            if (canManageExpenses) {
                                IconButton(
                                    onClick = { editingExpense = exp; showExpenseDialog = true },
                                    modifier = Modifier.testTag("expense_edit_${exp.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit expense")
                                }
                                IconButton(
                                    onClick = { onDeleteExpense(exp.id) },
                                    modifier = Modifier.testTag("expense_delete_${exp.id}")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // REPORTS & ANALYTICS
            val summary = uiState.operations.reportSummary

            if (!canViewReports) {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (isThai) "ไม่มีสิทธิ์เข้าถึงรายงานการเงิน" else "Access Denied: Financial Reports",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                if (isThai) "บทบาทปัจจุบัน (${uiState.operations.activeRole.labelTh}) ไม่มีสิทธิ์ VIEW_REPORTS"
                                else "Current role (${uiState.operations.activeRole.labelEn}) lacks VIEW_REPORTS permission.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ReportRange.entries) { range ->
                            FilterChip(
                                selected = uiState.operations.reportRange == range,
                                onClick = { onSelectReportRange(range) },
                                label = { Text(range.label(isThai)) },
                                modifier = Modifier.testTag("report_range_${range.name.lowercase()}")
                            )
                        }
                    }
                }

                // Export Actions
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onExportReportCsv(storeName, summary) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("report_export_csv_button")
                        ) {
                            Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isThai) "ส่งออก CSV" else "Export CSV")
                        }
                        FilledTonalButton(
                            onClick = { onExportReportPdf(storeName, summary) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("report_export_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isThai) "ส่งออก PDF" else "Export PDF")
                        }
                    }
                }

                // P&L Summary Card
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    if (isThai) "งบกำไรขาดทุน (${summary.range.labelTh})" else "Profit & Loss (${summary.range.labelEn})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                SummaryMetricColumn(if (isThai) "ยอดขายสุทธิ" else "Net Sales", formatThb(summary.netSales), MaterialTheme.colorScheme.primary)
                                SummaryMetricColumn(if (isThai) "ต้นทุนขาย COGS" else "COGS", formatThb(summary.totalCogs), MaterialTheme.colorScheme.onSurface)
                                SummaryMetricColumn(
                                    if (isThai) "กำไรสุทธิ" else "Net Profit",
                                    formatThb(summary.netProfit),
                                    if (summary.netProfit >= 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            HorizontalDivider()
                            PnlRow(if (isThai) "ยอดขายรวมก่อนลด" else "Gross Sales", formatThb(summary.grossSales))
                            PnlRow(if (isThai) "ส่วนลดรวม" else "Discounts", "-${formatThb(summary.totalDiscounts)}")
                            PnlRow(if (isThai) "กำไรขั้นต้น (Gross Profit)" else "Gross Profit", formatThb(summary.grossProfit))
                            PnlRow(if (isThai) "ค่าใช้จ่ายดำเนินงาน" else "Operating Expenses", "-${formatThb(summary.operatingExpenses)}")
                            PnlRow(if (isThai) "เงินเดือนอนุมัติแล้ว" else "Approved Payroll", "-${formatThb(summary.approvedPayrollCost)}")
                            PnlRow(
                                if (isThai) "ประมาณการภาษี VAT (${formatQty(uiState.profile?.defaultVatPercent ?: 7.0)}%)"
                                else "Est. VAT (${formatQty(uiState.profile?.defaultVatPercent ?: 7.0)}%)",
                                formatThb(summary.estimatedVatAmount)
                            )
                            PnlRow(
                                if (isThai) "บิลสำเร็จ / ยกเลิก" else "Completed / Voided",
                                "${summary.completedOrdersCount} / ${summary.voidedOrdersCount}"
                            )
                            PnlRow(
                                if (isThai) "ชั่วโมงงาน / OT รวม" else "Work / OT Hours",
                                "${formatQty(summary.totalAttendanceHours)} / ${formatQty(summary.totalOvertimeHours)} ชม."
                            )
                        }
                    }
                }

                // Channel Breakdown
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (isThai) "ยอดขายแยกตามช่องทาง" else "Sales by Channel", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            summary.salesByChannel.forEach { (ch, amount) ->
                                PnlRow(ch.label(uiState.language), formatThb(amount))
                            }
                        }
                    }
                }

                // Top Products
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (isThai) "สินค้าขายดี (Top SKUs)" else "Top Selling Products", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (summary.topProducts.isEmpty()) {
                                Text(
                                    if (isThai) "ยังไม่มีข้อมูลการขายในช่วงเวลานี้" else "No sales data in this range",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                summary.topProducts.forEachIndexed { idx, prod ->
                                    PnlRow("${idx + 1}. ${prod.name} (${formatQty(prod.quantitySold)})", formatThb(prod.revenue))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        ExpenseEditorDialog(
            initial = editingExpense,
            language = uiState.language,
            onDismiss = { showExpenseDialog = false },
            onSave = { title, cat, amount, vendor, note ->
                onSaveExpense(editingExpense?.id, title, cat, amount, vendor, note)
                showExpenseDialog = false
            }
        )
    }
}

@Composable
private fun PnlRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ExpenseEditorDialog(
    initial: ExpenseEntity?,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (title: String, category: ExpenseCategory, amount: Double, vendor: String, note: String) -> Unit
) {
    val isThai = language == AppLanguage.TH
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(ExpenseCategory.fromWire(initial?.category ?: "other")) }
    var amountText by remember { mutableStateOf(initial?.amount?.let { formatQty(it).replace(",", "") } ?: "") }
    var vendor by remember { mutableStateOf(initial?.vendor ?: "") }
    var note by remember { mutableStateOf(initial?.receiptNote ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) (if (isThai) "บันทึกรายจ่าย" else "Add Expense") else (if (isThai) "แก้ไขรายจ่าย" else "Edit Expense")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isThai) "รายการรายจ่าย *" else "Expense Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ExpenseCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label(language)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(if (isThai) "จำนวนเงิน (บาท) *" else "Amount (THB) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                )
                OutlinedTextField(
                    value = vendor,
                    onValueChange = { vendor = it },
                    label = { Text(if (isThai) "ผู้ขาย / ร้านค้า" else "Vendor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isThai) "หมายเหตุ / เลขบิล" else "Receipt Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt > 0.0) {
                        onSave(title, category, amt, vendor, note)
                    }
                },
                enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("expense_save_confirm")
            ) {
                Text(if (isThai) "บันทึก" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isThai) "ยกเลิก" else "Cancel")
            }
        }
    )
}
