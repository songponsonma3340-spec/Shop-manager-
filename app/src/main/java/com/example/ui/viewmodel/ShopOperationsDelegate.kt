package com.example.ui.viewmodel

import android.content.Context
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.LeaveRequestEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PayrollRecordEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RolePermissionEntity
import com.example.data.repository.OperationResult
import com.example.data.repository.ShopOperationsRepository
import com.example.domain.engine.FinancialReportSummary
import com.example.domain.engine.PermissionGuard
import com.example.domain.engine.PosCartItemInput
import com.example.domain.engine.ReportRange
import com.example.domain.engine.ReportsCalculator
import com.example.domain.model.AppPermission
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.LeaveStatus
import com.example.domain.model.LeaveType
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.OrderChannel
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PayrollStatus
import com.example.domain.model.StaffRole
import com.example.util.ShopDocumentExporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

data class ShopOperationsUiState(
    val orders: List<OrderEntity> = emptyList(),
    val orderItems: List<OrderItemEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val employees: List<EmployeeEntity> = emptyList(),
    val attendanceRecords: List<AttendanceRecordEntity> = emptyList(),
    val leaveRequests: List<LeaveRequestEntity> = emptyList(),
    val payrollRecords: List<PayrollRecordEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val rolePermissions: List<RolePermissionEntity> = emptyList(),
    val activeRole: StaffRole = StaffRole.OWNER,
    val activePermissions: Set<AppPermission> = PermissionGuard.defaultPermissionsFor(StaffRole.OWNER),
    val reportRange: ReportRange = ReportRange.TODAY,
    val reportSummary: FinancialReportSummary = ReportsCalculator.calculate(
        range = ReportRange.TODAY,
        orders = emptyList(),
        orderItems = emptyList(),
        expenses = emptyList(),
        payrollRecords = emptyList(),
        attendanceRecords = emptyList()
    )
)

internal class ShopOperationsDelegate(
    private val opsRepo: ShopOperationsRepository?,
    private val currentUserId: String,
    private val scope: CoroutineScope,
    private val onMessage: (String) -> Unit
) {
    private val ordersFlow: Flow<List<OrderEntity>> = opsRepo?.orders ?: flowOf(emptyList())
    private val orderItemsFlow: Flow<List<OrderItemEntity>> = opsRepo?.orderItems ?: flowOf(emptyList())
    private val customersFlow: Flow<List<CustomerEntity>> = opsRepo?.customers ?: flowOf(emptyList())
    private val employeesFlow: Flow<List<EmployeeEntity>> = opsRepo?.employees ?: flowOf(emptyList())
    private val attendanceFlow: Flow<List<AttendanceRecordEntity>> = opsRepo?.attendanceRecords ?: flowOf(emptyList())
    private val leavesFlow: Flow<List<LeaveRequestEntity>> = opsRepo?.leaveRequests ?: flowOf(emptyList())
    private val payrollFlow: Flow<List<PayrollRecordEntity>> = opsRepo?.payrollRecords ?: flowOf(emptyList())
    private val expensesFlow: Flow<List<ExpenseEntity>> = opsRepo?.expenses ?: flowOf(emptyList())
    private val auditLogsFlow: Flow<List<AuditLogEntity>> = opsRepo?.auditLogs ?: flowOf(emptyList())
    private val rolePermsFlow: Flow<List<RolePermissionEntity>> = opsRepo?.rolePermissions ?: flowOf(emptyList())

    private val salesAndCrmFlow = combine(
        ordersFlow, orderItemsFlow, customersFlow
    ) { orders, items, customers -> Triple(orders, items, customers) }

    private val hrFlow = combine(
        employeesFlow, attendanceFlow, leavesFlow, payrollFlow
    ) { emps, att, leaves, pay -> QuadHr(emps, att, leaves, pay) }

    private val govFlow = combine(
        expensesFlow, auditLogsFlow, rolePermsFlow
    ) { expenses, logs, perms -> Triple(expenses, logs, perms) }

    val bundleFlow: Flow<ShopOperationsUiState> = combine(salesAndCrmFlow, hrFlow, govFlow) { sales, hr, gov ->
        ShopOperationsUiState(
            orders = sales.first,
            orderItems = sales.second,
            customers = sales.third,
            employees = hr.employees,
            attendanceRecords = hr.attendance,
            leaveRequests = hr.leaves,
            payrollRecords = hr.payroll,
            expenses = gov.first,
            auditLogs = gov.second,
            rolePermissions = gov.third
        )
    }

    fun checkoutPos(
        idempotencyKey: String,
        cart: Map<ProductEntity, Double>,
        channel: OrderChannel,
        paymentMethod: PaymentMethod,
        discountAmount: Double,
        cashTendered: Double,
        slipReference: String,
        note: String,
        customerId: String?,
        cashierEmployeeId: String?,
        analysesByMenuId: Map<String, MenuCostAnalysis>,
        onOrderCreated: (OrderEntity) -> Unit
    ) {
        val repo = opsRepo ?: return
        scope.launch {
            val inputs = cart.entries.filter { it.value > 0.0 }.map { PosCartItemInput(it.key, it.value) }
            when (val res = repo.commitPosCheckout(
                userId = currentUserId,
                idempotencyKey = idempotencyKey,
                cartItems = inputs,
                channel = channel,
                paymentMethod = paymentMethod,
                discountAmount = discountAmount,
                cashTendered = cashTendered,
                slipReference = slipReference,
                note = note,
                customerId = customerId,
                cashierEmployeeId = cashierEmployeeId,
                analysesByMenuId = analysesByMenuId
            )) {
                is OperationResult.Success -> {
                    onOrderCreated(res.data)
                    onMessage("บันทึกบิล ${res.data.orderNumber} เรียบร้อยแล้ว")
                }
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun voidOrRefundOrder(orderId: String, newStatus: OrderStatus, reason: String, restoreStock: Boolean) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.voidOrRefundOrder(currentUserId, orderId, newStatus, reason, restoreStock)) {
                is OperationResult.Success -> onMessage("อัปเดตบิล ${res.data.orderNumber} เป็น ${newStatus.labelTh} แล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun saveCustomer(existingId: String?, name: String, phone: String, email: String, points: Int, note: String) {
        val repo = opsRepo ?: return
        if (name.isBlank()) return
        scope.launch {
            repo.saveCustomer(currentUserId, existingId, name, phone, email, points, note)
            onMessage(if (existingId == null) "เพิ่มลูกค้า \"$name\" แล้ว" else "อัปเดตลูกค้า \"$name\" แล้ว")
        }
    }

    fun deleteCustomer(customerId: String) {
        val repo = opsRepo ?: return
        scope.launch {
            repo.deleteCustomer(currentUserId, customerId)
            onMessage("ลบข้อมูลลูกค้าแล้ว")
        }
    }

    fun saveEmployee(
        existingId: String?, name: String, phone: String, role: StaffRole,
        monthlySalary: Double, hourlyRate: Double, commissionPercent: Double, active: Boolean
    ) {
        val repo = opsRepo ?: return
        if (name.isBlank()) return
        scope.launch {
            repo.saveEmployee(currentUserId, existingId, name, phone, role, monthlySalary, hourlyRate, commissionPercent, active)
            onMessage(if (existingId == null) "เพิ่มพนักงาน \"$name\" แล้ว" else "อัปเดตพนักงาน \"$name\" แล้ว")
        }
    }

    fun deleteEmployee(employeeId: String) {
        val repo = opsRepo ?: return
        scope.launch {
            repo.deleteEmployee(currentUserId, employeeId)
            onMessage("ลบข้อมูลพนักงานแล้ว")
        }
    }

    fun clockIn(employeeId: String, shiftLabel: String) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.clockInEmployee(currentUserId, employeeId, shiftLabel)) {
                is OperationResult.Success -> onMessage("${res.data.employeeName} ลงเวลาเข้างานแล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun clockOut(recordId: String) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.clockOutAttendance(currentUserId, recordId)) {
                is OperationResult.Success -> onMessage("${res.data.employeeName} ลงเวลาออกงานแล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun submitLeave(employeeId: String, leaveType: LeaveType, start: String, end: String, days: Double, reason: String) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.submitLeaveRequest(currentUserId, employeeId, leaveType, start, end, days, reason)) {
                is OperationResult.Success -> onMessage("ยื่นคำขอลาของ ${res.data.employeeName} แล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun reviewLeave(leaveId: String, newStatus: LeaveStatus) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.reviewLeaveRequest(currentUserId, leaveId, newStatus)) {
                is OperationResult.Success -> onMessage("${newStatus.labelTh} คำขอลาของ ${res.data.employeeName} แล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun generatePayroll(employeeId: String, periodLabel: String, bonus: Double, deduction: Double) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.generatePayroll(currentUserId, employeeId, periodLabel, bonus, deduction)) {
                is OperationResult.Success -> onMessage("คำนวณเงินเดือน ${res.data.employeeName} แล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun updatePayrollStatus(payrollId: String, status: PayrollStatus) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.updatePayrollStatus(currentUserId, payrollId, status)) {
                is OperationResult.Success -> onMessage("อัปเดตสถานะเงินเดือนเป็น ${status.labelTh} แล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun saveExpense(existingId: String?, title: String, category: ExpenseCategory, amount: Double, vendor: String, note: String) {
        val repo = opsRepo ?: return
        if (title.isBlank()) return
        scope.launch {
            when (val res = repo.saveExpense(currentUserId, existingId, title, category, amount, vendor, note)) {
                is OperationResult.Success -> onMessage("บันทึกรายจ่าย \"${res.data.title}\" แล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun deleteExpense(expenseId: String) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.deleteExpense(currentUserId, expenseId)) {
                is OperationResult.Success -> onMessage("ลบรายจ่ายแล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun updateRolePermission(role: StaffRole, permissions: Set<AppPermission>) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.updateRolePermission(currentUserId, role, permissions)) {
                is OperationResult.Success -> onMessage("บันทึกสิทธิ์บทบาท ${role.labelTh} แล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun switchActiveRole(newRole: StaffRole) {
        val repo = opsRepo ?: return
        scope.launch {
            when (val res = repo.switchActiveRole(currentUserId, newRole)) {
                is OperationResult.Success -> onMessage("สลับบทบาทใช้งานเป็น ${newRole.labelTh} แล้ว")
                is OperationResult.Denied -> onMessage(res.reason)
                is OperationResult.Error -> onMessage(res.message)
            }
        }
    }

    fun updateStoreConfig(storeName: String, storeId: String, promptPayId: String) {
        val repo = opsRepo ?: return
        scope.launch {
            repo.updateStoreConfig(currentUserId, storeName, storeId, promptPayId)
            onMessage("บันทึกข้อมูลสาขาและ PromptPay แล้ว")
        }
    }

    fun exportReceiptPdf(context: Context, storeName: String, order: OrderEntity, items: List<OrderItemEntity>) {
        ShopDocumentExporter.exportAndShareReceiptPdf(context, storeName, order, items).fold(
            onSuccess = { onMessage("ส่งออกใบเสร็จ PDF #${order.orderNumber} แล้ว") },
            onFailure = { onMessage("ส่งออกใบเสร็จไม่สำเร็จ: ${it.message}") }
        )
    }

    fun exportPayslipPdf(context: Context, storeName: String, payroll: PayrollRecordEntity) {
        ShopDocumentExporter.exportAndSharePayslipPdf(context, storeName, payroll).fold(
            onSuccess = { onMessage("ส่งออกสลิปเงินเดือน PDF แล้ว") },
            onFailure = { onMessage("ส่งออกสลิปเงินเดือนไม่สำเร็จ: ${it.message}") }
        )
    }

    fun exportReportPdf(context: Context, storeName: String, summary: FinancialReportSummary) {
        ShopDocumentExporter.exportAndShareReportPdf(context, storeName, summary).fold(
            onSuccess = { onMessage("ส่งออกรายงานการเงิน PDF แล้ว") },
            onFailure = { onMessage("ส่งออกรายงาน PDF ไม่สำเร็จ: ${it.message}") }
        )
    }

    fun exportReportCsv(context: Context, storeName: String, summary: FinancialReportSummary) {
        ShopDocumentExporter.exportAndShareReportCsv(context, storeName, summary).fold(
            onSuccess = { onMessage("ส่งออกไฟล์ CSV (Excel) แล้ว") },
            onFailure = { onMessage("ส่งออก CSV ไม่สำเร็จ: ${it.message}") }
        )
    }

    private data class QuadHr(
        val employees: List<EmployeeEntity>,
        val attendance: List<AttendanceRecordEntity>,
        val leaves: List<LeaveRequestEntity>,
        val payroll: List<PayrollRecordEntity>
    )
}
