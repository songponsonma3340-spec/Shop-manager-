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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.PayrollRecordEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPermission
import com.example.domain.model.LeaveStatus
import com.example.domain.model.LeaveType
import com.example.domain.model.PayrollStatus
import com.example.domain.model.ShopModule
import com.example.domain.model.StaffRole
import com.example.ui.components.LedgerCard
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.viewmodel.MenuCostUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HrManagementScreen(
    uiState: MenuCostUiState,
    activeHrModule: ShopModule,
    onSelectHrModule: (ShopModule) -> Unit,
    onSaveEmployee: (String?, String, String, StaffRole, Double, Double, Double, Boolean) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onClockIn: (employeeId: String, shiftLabel: String) -> Unit,
    onClockOut: (recordId: String) -> Unit,
    onSubmitLeave: (employeeId: String, type: LeaveType, start: String, end: String, days: Double, reason: String) -> Unit,
    onReviewLeave: (leaveId: String, status: LeaveStatus) -> Unit,
    onGeneratePayroll: (employeeId: String, periodLabel: String, bonus: Double, deduction: Double) -> Unit,
    onUpdatePayrollStatus: (payrollId: String, status: PayrollStatus) -> Unit,
    onExportPayslipPdf: (storeName: String, payroll: PayrollRecordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isThai = uiState.language == AppLanguage.TH
    val canReviewLeave = AppPermission.MANAGE_HR_LEAVE in uiState.operations.activePermissions
    val canApprovePayroll = AppPermission.APPROVE_PAYROLL in uiState.operations.activePermissions
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    var showEmpDialog by remember { mutableStateOf(false) }
    var editingEmp by remember { mutableStateOf<EmployeeEntity?>(null) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showPayrollDialog by remember { mutableStateOf(false) }

    val hrTabs = listOf(
        ShopModule.EMPLOYEES to (if (isThai) "พนักงาน" else "Staff"),
        ShopModule.ATTENDANCE to (if (isThai) "ลงเวลา/กะ" else "Attendance"),
        ShopModule.LEAVE_MANAGEMENT to (if (isThai) "วันลา" else "Leave"),
        ShopModule.PAYROLL to (if (isThai) "เงินเดือน" else "Payroll")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(hrTabs) { (mod, label) ->
                    FilterChip(
                        selected = activeHrModule == mod,
                        onClick = { onSelectHrModule(mod) },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (activeHrModule) {
            ShopModule.EMPLOYEES -> {
                item {
                    Button(
                        onClick = { editingEmp = null; showEmpDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_employee_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isThai) "เพิ่มพนักงานใหม่" else "Add Employee")
                    }
                }
                if (uiState.operations.employees.isEmpty()) {
                    item { EmptyHrCard(if (isThai) "ยังไม่มีข้อมูลพนักงาน" else "No employees yet") }
                } else {
                    items(uiState.operations.employees, key = { it.id }) { emp ->
                        val role = StaffRole.fromWire(emp.role)
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${emp.name} (${role.label(uiState.language)})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "เงินเดือน ${formatThb(emp.monthlySalary)} • ${formatThb(emp.hourlyRate)}/ชม. • คอม ${formatQty(emp.commissionPercent)}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editingEmp = emp; showEmpDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { onDeleteEmployee(emp.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ShopModule.ATTENDANCE -> {
                if (uiState.operations.employees.isEmpty()) {
                    item { EmptyHrCard(if (isThai) "กรุณาเพิ่มพนักงานก่อนลงเวลาเข้างาน" else "Add employees first to clock in/out") }
                } else {
                    item {
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (isThai) "ลงเวลาเข้างานด่วน (Clock-In)" else "Quick Clock-In", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(uiState.operations.employees.filter { it.active }, key = { "ci-${it.id}" }) { emp ->
                                        FilledTonalButton(onClick = { onClockIn(emp.id, "กะปกติ") }) {
                                            Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(emp.name)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(uiState.operations.attendanceRecords, key = { it.id }) { att ->
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${att.employeeName} • ${att.shiftLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "เข้า: ${dateFmt.format(Date(att.clockInAt))}" +
                                            (att.clockOutAt?.let { " | ออก: ${dateFmt.format(Date(it))} (${formatQty(att.regularHours)}h + OT ${formatQty(att.overtimeHours)}h)" } ?: " (กำลังทำงาน)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (att.clockOutAt == null) {
                                    Button(onClick = { onClockOut(att.id) }) {
                                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(if (isThai) "ออกงาน" else "Clock Out")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ShopModule.LEAVE_MANAGEMENT -> {
                item {
                    Button(
                        onClick = { showLeaveDialog = true },
                        enabled = uiState.operations.employees.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isThai) "ยื่นคำขอลา" else "Request Leave")
                    }
                }
                if (uiState.operations.leaveRequests.isEmpty()) {
                    item { EmptyHrCard(if (isThai) "ยังไม่มีคำขอลา" else "No leave requests yet") }
                } else {
                    items(uiState.operations.leaveRequests, key = { it.id }) { req ->
                        val type = LeaveType.fromWire(req.leaveType)
                        val status = LeaveStatus.fromWire(req.status)
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${req.employeeName} • ${type.label(uiState.language)} (${formatQty(req.daysCount)} วัน)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(status.label(uiState.language), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Text("${req.startDateLabel} - ${req.endDateLabel} • ${req.reason.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (status == LeaveStatus.PENDING && canReviewLeave) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onReviewLeave(req.id, LeaveStatus.APPROVED) }) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(if (isThai) "อนุมัติ" else "Approve")
                                        }
                                        OutlinedButton(onClick = { onReviewLeave(req.id, LeaveStatus.REJECTED) }) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(if (isThai) "ไม่อนุมัติ" else "Reject")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // PAYROLL
                item {
                    Button(
                        onClick = { showPayrollDialog = true },
                        enabled = uiState.operations.employees.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_payroll_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isThai) "คำนวณเงินเดือนพนักงาน" else "Calculate Payroll")
                    }
                }
                if (uiState.operations.payrollRecords.isEmpty()) {
                    item { EmptyHrCard(if (isThai) "ยังไม่มีรายการเงินเดือน" else "No payroll records yet") }
                } else {
                    items(uiState.operations.payrollRecords, key = { it.id }) { pay ->
                        val st = PayrollStatus.fromWire(pay.status)
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${pay.employeeName} (${pay.periodLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(st.label(uiState.language), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "ฐาน ${formatThb(pay.basePay)} + OT ${formatThb(pay.overtimePay)} + คอม ${formatThb(pay.commissionPay)} + โบนัส ${formatThb(pay.bonusPay)} - หัก ${formatThb(pay.deductionAmount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("สุทธิ ${formatThb(pay.netPay)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { onExportPayslipPdf(uiState.profile?.storeName ?: "Shop Manager", pay) }) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("PDF")
                                        }
                                        if (st == PayrollStatus.DRAFT && canApprovePayroll) {
                                            Button(onClick = { onUpdatePayrollStatus(pay.id, PayrollStatus.APPROVED) }) {
                                                Text(if (isThai) "อนุมัติจ่าย" else "Approve")
                                            }
                                        } else if (st == PayrollStatus.APPROVED && canApprovePayroll) {
                                            FilledTonalButton(onClick = { onUpdatePayrollStatus(pay.id, PayrollStatus.PAID) }) {
                                                Text(if (isThai) "จ่ายแล้ว" else "Mark Paid")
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

    if (showEmpDialog) {
        val initial = editingEmp
        var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
        var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
        var role by remember(initial) { mutableStateOf(initial?.let { StaffRole.fromWire(it.role) } ?: StaffRole.CASHIER) }
        var salaryText by remember(initial) { mutableStateOf((initial?.monthlySalary ?: 15000.0).toInt().toString()) }
        var hourlyText by remember(initial) { mutableStateOf((initial?.hourlyRate ?: 65.0).toInt().toString()) }
        var commText by remember(initial) { mutableStateOf((initial?.commissionPercent ?: 0.0).toString()) }
        var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

        AlertDialog(
            onDismissRequest = { showEmpDialog = false },
            title = { Text(if (initial == null) "เพิ่มพนักงาน" else "แก้ไขพนักงาน") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("ชื่อพนักงาน") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("เบอร์โทร") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(StaffRole.entries) { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label(uiState.language)) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = salaryText, onValueChange = { salaryText = it }, label = { Text("เงินเดือน") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = hourlyText, onValueChange = { hourlyText = it }, label = { Text("บาท/ชม.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = commText, onValueChange = { commText = it }, label = { Text("คอมมิชชันยอดขาย (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("สถานะทำงาน (Active)")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveEmployee(
                            initial?.id, name, phone, role,
                            salaryText.toDoubleOrNull() ?: 0.0,
                            hourlyText.toDoubleOrNull() ?: 0.0,
                            commText.toDoubleOrNull() ?: 0.0,
                            active
                        )
                        showEmpDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("บันทึก") }
            },
            dismissButton = { TextButton(onClick = { showEmpDialog = false }) { Text("ยกเลิก") } }
        )
    }

    if (showLeaveDialog && uiState.operations.employees.isNotEmpty()) {
        var empId by remember { mutableStateOf(uiState.operations.employees.first().id) }
        var type by remember { mutableStateOf(LeaveType.PERSONAL) }
        var start by remember { mutableStateOf("2026-12-15") }
        var end by remember { mutableStateOf("2026-12-15") }
        var daysText by remember { mutableStateOf("1") }
        var reason by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("ยื่นคำขอลา") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(uiState.operations.employees) { e ->
                            FilterChip(selected = empId == e.id, onClick = { empId = e.id }, label = { Text(e.name) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(LeaveType.entries) { lt ->
                            FilterChip(selected = type == lt, onClick = { type = lt }, label = { Text(lt.label(uiState.language)) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("เริ่ม") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("ถึง") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = daysText, onValueChange = { daysText = it }, label = { Text("จำนวนวัน") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("เหตุผล") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitLeave(empId, type, start, end, daysText.toDoubleOrNull() ?: 1.0, reason)
                    showLeaveDialog = false
                }) { Text("ส่งคำขอ") }
            },
            dismissButton = { TextButton(onClick = { showLeaveDialog = false }) { Text("ยกเลิก") } }
        )
    }

    if (showPayrollDialog && uiState.operations.employees.isNotEmpty()) {
        var empId by remember { mutableStateOf(uiState.operations.employees.first().id) }
        var period by remember { mutableStateOf(SimpleDateFormat("yyyy-MM", Locale.US).format(Date())) }
        var bonusText by remember { mutableStateOf("0") }
        var deductionText by remember { mutableStateOf("0") }

        AlertDialog(
            onDismissRequest = { showPayrollDialog = false },
            title = { Text("คำนวณเงินเดือนอัตโนมัติ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(uiState.operations.employees) { e ->
                            FilterChip(selected = empId == e.id, onClick = { empId = e.id }, label = { Text(e.name) })
                        }
                    }
                    OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("งวดเดือน (YYYY-MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = bonusText, onValueChange = { bonusText = it }, label = { Text("โบนัส (฿)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = deductionText, onValueChange = { deductionText = it }, label = { Text("หัก (฿)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Text("คำนวณฐานเงินเดือน + OT จากเวลาเข้า-ออก + คอมมิชชันจากยอดขาย POS จริง", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onGeneratePayroll(empId, period, bonusText.toDoubleOrNull() ?: 0.0, deductionText.toDoubleOrNull() ?: 0.0)
                    showPayrollDialog = false
                }) { Text("คำนวณเลย") }
            },
            dismissButton = { TextButton(onClick = { showPayrollDialog = false }) { Text("ยกเลิก") } }
        )
    }
}

@Composable
private fun EmptyHrCard(message: String) {
    LedgerCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
