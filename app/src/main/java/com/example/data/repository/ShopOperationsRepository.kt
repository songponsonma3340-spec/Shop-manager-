package com.example.data.repository

import android.content.Context
import com.example.data.local.dao.MenuCostDao
import com.example.data.local.dao.ShopOperationsDao
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DEFAULT_STORE_ID
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.LeaveRequestEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PayrollRecordEntity
import com.example.data.local.entity.RolePermissionEntity
import com.example.data.remote.FirestoreOperationsSync
import com.example.data.remote.FirestoreSyncService
import com.example.data.remote.PersonalDriveBackupService
import com.example.domain.engine.PayrollCalculator
import com.example.domain.engine.PermissionGuard
import com.example.domain.engine.PosCartCalculator
import com.example.domain.engine.PosCartItemInput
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
import com.example.domain.model.SyncStatus
import com.example.util.LocalBackupManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max

sealed class OperationResult<out T> {
    data class Success<T>(val data: T) : OperationResult<T>()
    data class Denied(val reason: String) : OperationResult<Nothing>()
    data class Error(val message: String) : OperationResult<Nothing>()
}

class ShopOperationsRepository(
    private val dao: MenuCostDao,
    private val opsDao: ShopOperationsDao,
    @Suppress("unused") private val firestoreSync: FirestoreSyncService? = null,
    @Suppress("unused") private val firestoreOps: FirestoreOperationsSync? = null,
    private val appContext: Context? = null
) {
    private val autoBackupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var backupDebounceJob: Job? = null

    val orders: Flow<List<OrderEntity>> = opsDao.observeOrders()
    val orderItems: Flow<List<OrderItemEntity>> = opsDao.observeAllOrderItems()
    val customers: Flow<List<CustomerEntity>> = opsDao.observeCustomers()
    val employees: Flow<List<EmployeeEntity>> = opsDao.observeEmployees()
    val attendanceRecords: Flow<List<AttendanceRecordEntity>> = opsDao.observeAttendance()
    val leaveRequests: Flow<List<LeaveRequestEntity>> = opsDao.observeLeaveRequests()
    val payrollRecords: Flow<List<PayrollRecordEntity>> = opsDao.observePayrollRecords()
    val expenses: Flow<List<ExpenseEntity>> = opsDao.observeExpenses()
    val auditLogs: Flow<List<AuditLogEntity>> = opsDao.observeAuditLogs()
    val rolePermissions: Flow<List<RolePermissionEntity>> = opsDao.observeRolePermissions()

    private fun scheduleAutoSave() {
        val ctx = appContext ?: return
        backupDebounceJob?.cancel()
        backupDebounceJob = autoBackupScope.launch {
            delay(500L)
            LocalBackupManager.autoSaveLocal(ctx, dao, opsDao)
            PersonalDriveBackupService.trySilentBackgroundSync(ctx, dao, opsDao)
        }
    }

    private suspend fun activeRole(): StaffRole {
        val profile = dao.getActiveProfileOnce()
        return StaffRole.fromWire(profile?.activeRole ?: StaffRole.OWNER.wireValue)
    }

    private suspend fun activeStoreId(): String {
        return dao.getActiveProfileOnce()?.storeId?.ifBlank { DEFAULT_STORE_ID } ?: DEFAULT_STORE_ID
    }

    private suspend fun actorName(): String {
        return dao.getActiveProfileOnce()?.displayName?.ifBlank { "Store Operator" } ?: "Store Operator"
    }

    private suspend fun checkPermission(permission: AppPermission): String? {
        val role = activeRole()
        val perms = opsDao.getAllRolePermissions()
        return if (PermissionGuard.hasPermission(role, permission, perms)) {
            null
        } else {
            "สิทธิ์บทบาท ${role.labelTh} ไม่อนุญาตให้ดำเนินการ: ${permission.labelTh}"
        }
    }

    private suspend fun recordAudit(
        userId: String,
        storeId: String,
        actionType: String,
        targetType: String,
        targetId: String,
        summary: String,
        details: String = ""
    ): AuditLogEntity {
        val log = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = storeId.ifBlank { DEFAULT_STORE_ID },
            actorUid = userId,
            actorName = actorName(),
            actorRole = activeRole().wireValue,
            actionType = actionType,
            targetType = targetType,
            targetId = targetId,
            summary = summary.take(200),
            details = details.take(400),
            createdAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.insertAuditLog(log)
        return log
    }

    suspend fun commitPosCheckout(
        userId: String,
        idempotencyKey: String,
        cartItems: List<PosCartItemInput>,
        channel: OrderChannel,
        paymentMethod: PaymentMethod,
        discountAmount: Double,
        cashTendered: Double,
        slipReference: String,
        note: String,
        customerId: String?,
        cashierEmployeeId: String?,
        analysesByMenuId: Map<String, MenuCostAnalysis>
    ): OperationResult<OrderEntity> {
        checkPermission(AppPermission.POS_CHECKOUT)?.let { return OperationResult.Denied(it) }
        if (cartItems.isEmpty()) return OperationResult.Error("กรุณาเลือกสินค้าลงตะกร้าก่อนชำระเงิน")

        // Offline-first duplicate-bill prevention
        opsDao.getOrderByIdempotencyKey(idempotencyKey)?.let { existing ->
            return OperationResult.Success(existing)
        }

        val now = System.currentTimeMillis()
        val storeId = activeStoreId()
        val orderId = UUID.randomUUID().toString()
        val orderNumber = "ORD-${SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date(now))}"

        val productsMap = dao.observeProducts().first().associateBy { it.id }
        val ingredientsMap = dao.observeIngredients().first().associateBy { it.id }
        val menusMap = dao.observeMenus().first().associateBy { it.id }
        val recipeItemsMap = dao.observeAllRecipeItems().first().groupBy { it.menuId }

        val plan = PosCartCalculator.buildCheckoutPlan(
            userId = userId,
            storeId = storeId,
            orderId = orderId,
            orderNumber = orderNumber,
            cartItems = cartItems,
            discountAmount = discountAmount,
            cashTendered = cashTendered,
            productsById = productsMap,
            ingredientsById = ingredientsMap,
            menusById = menusMap,
            allRecipeItemsByMenuId = recipeItemsMap,
            analysesByMenuId = analysesByMenuId,
            now = now
        )

        val customer = customerId?.let { opsDao.getCustomerById(it) }
        val cashier = cashierEmployeeId?.let { opsDao.getEmployeeById(it) }
        val pointsEarned = (plan.totalAmount / 25.0).toInt().coerceAtLeast(0)
        val updatedCustomer = customer?.copy(
            userId = userId,
            loyaltyPoints = customer.loyaltyPoints + pointsEarned,
            totalSpent = customer.totalSpent + plan.totalAmount,
            visitCount = customer.visitCount + 1,
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )

        val order = OrderEntity(
            id = orderId,
            userId = userId,
            storeId = storeId,
            orderNumber = orderNumber,
            idempotencyKey = idempotencyKey,
            channel = channel.wireValue,
            status = OrderStatus.COMPLETED.wireValue,
            paymentMethod = paymentMethod.wireValue,
            customerId = customer?.id,
            customerName = customer?.name ?: "",
            cashierEmployeeId = cashier?.id,
            cashierName = cashier?.name ?: actorName(),
            subtotalAmount = plan.subtotalAmount,
            discountAmount = plan.discountAmount,
            totalAmount = plan.totalAmount,
            costAmount = plan.totalCostAmount,
            cashTendered = if (paymentMethod == PaymentMethod.CASH) cashTendered else plan.totalAmount,
            changeAmount = if (paymentMethod == PaymentMethod.CASH) plan.changeAmount else 0.0,
            slipReference = slipReference.trim(),
            note = note.trim(),
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )

        val audit = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = storeId,
            actorUid = userId,
            actorName = actorName(),
            actorRole = activeRole().wireValue,
            actionType = "POS_CHECKOUT",
            targetType = "order",
            targetId = order.id,
            summary = "ขายบิล ${order.orderNumber} ฿${String.format(Locale.US, "%.2f", order.totalAmount)}",
            details = "${paymentMethod.wireValue} | ${plan.lineItems.size} items",
            createdAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )

        opsDao.commitPosCheckout(
            order = order,
            items = plan.lineItems.map { it.copy(syncStatus = SyncStatus.SYNCED.name) },
            updatedProducts = plan.updatedProducts.map { it.copy(syncStatus = SyncStatus.SYNCED.name) },
            updatedIngredients = plan.updatedIngredients.map { it.copy(syncStatus = SyncStatus.SYNCED.name) },
            stockMovements = plan.stockMovements.map { it.copy(syncStatus = SyncStatus.SYNCED.name) },
            updatedCustomer = updatedCustomer,
            auditLog = audit
        )
        scheduleAutoSave()
        return OperationResult.Success(order)
    }

    suspend fun voidOrRefundOrder(
        userId: String,
        orderId: String,
        newStatus: OrderStatus,
        reason: String,
        restoreStock: Boolean
    ): OperationResult<OrderEntity> {
        checkPermission(AppPermission.VOID_REFUND)?.let { return OperationResult.Denied(it) }
        val order = opsDao.getOrderById(orderId) ?: return OperationResult.Error("ไม่พบบิลนี้")
        if (order.status != OrderStatus.COMPLETED.wireValue) {
            return OperationResult.Error("บิลนี้ถูกดำเนินการยกเลิก/คืนเงินแล้ว")
        }

        val now = System.currentTimeMillis()
        val items = opsDao.getOrderItemsForOrder(orderId)
        val (restoredProducts, restoredIngredients, movements) = if (restoreStock) {
            PosCartCalculator.buildVoidStockRestoration(
                userId = userId,
                order = order,
                items = items,
                productsById = dao.observeProducts().first().associateBy { it.id },
                ingredientsById = dao.observeIngredients().first().associateBy { it.id },
                menusById = dao.observeMenus().first().associateBy { it.id },
                allRecipeItemsByMenuId = dao.observeAllRecipeItems().first().groupBy { it.menuId },
                now = now
            )
        } else {
            Triple(emptyList(), emptyList(), emptyList())
        }

        val updatedOrder = order.copy(
            userId = userId,
            status = newStatus.wireValue,
            voidReason = reason.trim().ifBlank { newStatus.labelTh },
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )

        val audit = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = order.storeId,
            actorUid = userId,
            actorName = actorName(),
            actorRole = activeRole().wireValue,
            actionType = if (newStatus == OrderStatus.VOIDED) "ORDER_VOIDED" else "ORDER_REFUNDED",
            targetType = "order",
            targetId = order.id,
            summary = "${newStatus.labelTh} ${order.orderNumber}",
            details = updatedOrder.voidReason,
            createdAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )

        opsDao.commitOrderVoidOrRefund(
            updatedOrder = updatedOrder,
            restoredProducts = restoredProducts.map { it.copy(syncStatus = SyncStatus.SYNCED.name) },
            restoredIngredients = restoredIngredients.map { it.copy(syncStatus = SyncStatus.SYNCED.name) },
            stockMovements = movements.map { it.copy(syncStatus = SyncStatus.SYNCED.name) },
            auditLog = audit
        )
        scheduleAutoSave()
        return OperationResult.Success(updatedOrder)
    }

    suspend fun saveCustomer(
        userId: String,
        existingId: String?,
        name: String,
        phone: String,
        email: String,
        loyaltyPoints: Int,
        note: String
    ): CustomerEntity {
        val now = System.currentTimeMillis()
        val prev = existingId?.let { opsDao.getCustomerById(it) }
        val entity = CustomerEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            userId = userId,
            storeId = prev?.storeId ?: activeStoreId(),
            name = name.trim(),
            phone = phone.trim(),
            email = email.trim(),
            loyaltyPoints = loyaltyPoints.coerceAtLeast(0),
            totalSpent = prev?.totalSpent ?: 0.0,
            visitCount = prev?.visitCount ?: 0,
            note = note.trim(),
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertCustomer(entity)
        scheduleAutoSave()
        return entity
    }

    suspend fun deleteCustomer(userId: String, customerId: String) {
        val current = opsDao.getCustomerById(customerId) ?: return
        val updated = current.copy(
            userId = userId,
            isDeleted = true,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertCustomer(updated)
        scheduleAutoSave()
    }

    suspend fun saveEmployee(
        userId: String,
        existingId: String?,
        name: String,
        phone: String,
        role: StaffRole,
        monthlySalary: Double,
        hourlyRate: Double,
        commissionPercent: Double,
        active: Boolean
    ): EmployeeEntity {
        val now = System.currentTimeMillis()
        val prev = existingId?.let { opsDao.getEmployeeById(it) }
        val entity = EmployeeEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            userId = userId,
            storeId = prev?.storeId ?: activeStoreId(),
            name = name.trim(),
            phone = phone.trim(),
            role = role.wireValue,
            monthlySalary = monthlySalary.coerceAtLeast(0.0),
            hourlyRate = hourlyRate.coerceAtLeast(0.0),
            commissionPercent = commissionPercent.coerceIn(0.0, 100.0),
            active = active,
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertEmployee(entity)
        scheduleAutoSave()
        return entity
    }

    suspend fun deleteEmployee(userId: String, employeeId: String) {
        val current = opsDao.getEmployeeById(employeeId) ?: return
        val updated = current.copy(
            userId = userId,
            isDeleted = true,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertEmployee(updated)
        scheduleAutoSave()
    }

    suspend fun clockInEmployee(userId: String, employeeId: String, shiftLabel: String): OperationResult<AttendanceRecordEntity> {
        val emp = opsDao.getEmployeeById(employeeId) ?: return OperationResult.Error("ไม่พบข้อมูลพนักงาน")
        val now = System.currentTimeMillis()
        val record = AttendanceRecordEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = emp.storeId,
            employeeId = emp.id,
            employeeName = emp.name,
            shiftLabel = shiftLabel.ifBlank { "กะปกติ" },
            clockInAt = now,
            status = "clocked_in",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertAttendance(record)
        scheduleAutoSave()
        return OperationResult.Success(record)
    }

    suspend fun clockOutAttendance(userId: String, recordId: String): OperationResult<AttendanceRecordEntity> {
        val record = opsDao.getAttendanceById(recordId) ?: return OperationResult.Error("ไม่พบบันทึกเวลา")
        val now = System.currentTimeMillis()
        val totalHours = max(0.0, (now - record.clockInAt) / 3_600_000.0)
        val regular = totalHours.coerceAtMost(8.0)
        val ot = (totalHours - 8.0).coerceAtLeast(0.0)
        val updated = record.copy(
            userId = userId,
            clockOutAt = now,
            regularHours = regular,
            overtimeHours = ot,
            status = "clocked_out",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertAttendance(updated)
        scheduleAutoSave()
        return OperationResult.Success(updated)
    }

    suspend fun submitLeaveRequest(
        userId: String,
        employeeId: String,
        leaveType: LeaveType,
        startDateLabel: String,
        endDateLabel: String,
        daysCount: Double,
        reason: String
    ): OperationResult<LeaveRequestEntity> {
        val emp = opsDao.getEmployeeById(employeeId) ?: return OperationResult.Error("ไม่พบพนักงาน")
        val now = System.currentTimeMillis()
        val req = LeaveRequestEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = emp.storeId,
            employeeId = emp.id,
            employeeName = emp.name,
            leaveType = leaveType.wireValue,
            startDateLabel = startDateLabel.trim(),
            endDateLabel = endDateLabel.trim(),
            daysCount = daysCount.coerceAtLeast(0.5),
            reason = reason.trim(),
            status = LeaveStatus.PENDING.wireValue,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertLeaveRequest(req)
        scheduleAutoSave()
        return OperationResult.Success(req)
    }

    suspend fun reviewLeaveRequest(
        userId: String,
        leaveId: String,
        newStatus: LeaveStatus
    ): OperationResult<LeaveRequestEntity> {
        checkPermission(AppPermission.MANAGE_HR_LEAVE)?.let { return OperationResult.Denied(it) }
        val req = opsDao.getLeaveRequestById(leaveId) ?: return OperationResult.Error("ไม่พบคำขอลา")
        val updated = req.copy(
            userId = userId,
            status = newStatus.wireValue,
            reviewedBy = actorName(),
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertLeaveRequest(updated)
        recordAudit(
            userId = userId,
            storeId = req.storeId,
            actionType = "LEAVE_${newStatus.wireValue.uppercase(Locale.US)}",
            targetType = "leave_request",
            targetId = req.id,
            summary = "${newStatus.labelTh} คำขอลาของ ${req.employeeName}"
        )
        scheduleAutoSave()
        return OperationResult.Success(updated)
    }

    suspend fun generatePayroll(
        userId: String,
        employeeId: String,
        periodLabel: String,
        bonusPay: Double,
        deductionAmount: Double
    ): OperationResult<PayrollRecordEntity> {
        val emp = opsDao.getEmployeeById(employeeId) ?: return OperationResult.Error("ไม่พบพนักงาน")
        val attendance = opsDao.observeAttendance().first()
        val orders = opsDao.observeOrders().first()
        val comp = PayrollCalculator.calculateForEmployee(
            employee = emp,
            attendanceRecords = attendance,
            completedOrders = orders,
            bonusPay = bonusPay,
            deductionAmount = deductionAmount
        )
        val now = System.currentTimeMillis()
        val record = PayrollRecordEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = emp.storeId,
            employeeId = emp.id,
            employeeName = emp.name,
            periodLabel = periodLabel.ifBlank { SimpleDateFormat("yyyy-MM", Locale.US).format(Date(now)) },
            basePay = comp.basePay,
            overtimePay = comp.overtimePay,
            commissionPay = comp.commissionPay,
            bonusPay = comp.bonusPay,
            deductionAmount = comp.deductionAmount,
            netPay = comp.netPay,
            status = PayrollStatus.DRAFT.wireValue,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertPayroll(record)
        scheduleAutoSave()
        return OperationResult.Success(record)
    }

    suspend fun updatePayrollStatus(
        userId: String,
        payrollId: String,
        newStatus: PayrollStatus
    ): OperationResult<PayrollRecordEntity> {
        checkPermission(AppPermission.APPROVE_PAYROLL)?.let { return OperationResult.Denied(it) }
        val rec = opsDao.getPayrollById(payrollId) ?: return OperationResult.Error("ไม่พบรายการเงินเดือน")
        val updated = rec.copy(
            userId = userId,
            status = newStatus.wireValue,
            approvedBy = actorName(),
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertPayroll(updated)
        recordAudit(
            userId = userId,
            storeId = rec.storeId,
            actionType = "PAYROLL_${newStatus.wireValue.uppercase(Locale.US)}",
            targetType = "payroll",
            targetId = rec.id,
            summary = "${newStatus.labelTh} เงินเดือน ${rec.employeeName} (฿${String.format(Locale.US, "%.2f", rec.netPay)})"
        )
        scheduleAutoSave()
        return OperationResult.Success(updated)
    }

    suspend fun saveExpense(
        userId: String,
        existingId: String?,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        vendor: String,
        receiptNote: String
    ): OperationResult<ExpenseEntity> {
        checkPermission(AppPermission.MANAGE_EXPENSES)?.let { return OperationResult.Denied(it) }
        val now = System.currentTimeMillis()
        val prev = existingId?.let { opsDao.getExpenseById(it) }
        val entity = ExpenseEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            userId = userId,
            storeId = prev?.storeId ?: activeStoreId(),
            title = title.trim(),
            category = category.wireValue,
            amount = amount.coerceAtLeast(0.0),
            vendor = vendor.trim(),
            receiptNote = receiptNote.trim(),
            spentAt = prev?.spentAt ?: now,
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertExpense(entity)
        scheduleAutoSave()
        return OperationResult.Success(entity)
    }

    suspend fun deleteExpense(userId: String, expenseId: String): OperationResult<Unit> {
        checkPermission(AppPermission.MANAGE_EXPENSES)?.let { return OperationResult.Denied(it) }
        val current = opsDao.getExpenseById(expenseId) ?: return OperationResult.Error("ไม่พบรายจ่าย")
        val updated = current.copy(
            userId = userId,
            isDeleted = true,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertExpense(updated)
        recordAudit(userId, current.storeId, "EXPENSE_DELETED", "expense", current.id, "ลบรายจ่าย ${current.title}")
        scheduleAutoSave()
        return OperationResult.Success(Unit)
    }

    suspend fun updateRolePermission(
        userId: String,
        role: StaffRole,
        permissions: Set<AppPermission>
    ): OperationResult<RolePermissionEntity> {
        checkPermission(AppPermission.MANAGE_PERMISSIONS)?.let { return OperationResult.Denied(it) }
        val storeId = activeStoreId()
        val resolved = if (role == StaffRole.OWNER) permissions + AppPermission.MANAGE_PERMISSIONS else permissions
        val entity = RolePermissionEntity(
            id = "perm_${role.wireValue.lowercase(Locale.US)}",
            userId = userId,
            storeId = storeId,
            roleName = role.wireValue,
            permissionsCsv = resolved.joinToString(",") { it.wireValue },
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.upsertRolePermission(entity)
        recordAudit(
            userId = userId,
            storeId = storeId,
            actionType = "RBAC_UPDATED",
            targetType = "role_permission",
            targetId = entity.id,
            summary = "ปรับสิทธิ์บทบาท ${role.wireValue}",
            details = entity.permissionsCsv
        )
        scheduleAutoSave()
        return OperationResult.Success(entity)
    }

    suspend fun switchActiveRole(userId: String, newRole: StaffRole): OperationResult<Unit> {
        val current = dao.getActiveProfileOnce() ?: return OperationResult.Error("ไม่พบโปรไฟล์")
        val oldRole = current.activeRole
        val updated = current.copy(
            id = userId,
            activeRole = newRole.wireValue,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        val audit = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            storeId = updated.storeId,
            actorUid = userId,
            actorName = updated.displayName,
            actorRole = newRole.wireValue,
            actionType = "ROLE_SWITCHED",
            targetType = "profile",
            targetId = userId,
            summary = "สลับบทบาทใช้งาน: $oldRole → ${newRole.wireValue}",
            createdAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED.name
        )
        opsDao.insertAuditLog(audit)
        scheduleAutoSave()
        return OperationResult.Success(Unit)
    }

    suspend fun updateStoreConfig(
        userId: String,
        storeName: String,
        storeId: String,
        promptPayId: String
    ) {
        val current = dao.getActiveProfileOnce() ?: return
        val cleanStoreId = storeId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { DEFAULT_STORE_ID }
        val updated = current.copy(
            id = userId,
            storeName = storeName.trim().ifBlank { "Shop Manager Store" },
            storeId = cleanStoreId,
            promptPayId = promptPayId.trim(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        recordAudit(
            userId = userId,
            storeId = cleanStoreId,
            actionType = "STORE_CONFIG_UPDATED",
            targetType = "store",
            targetId = cleanStoreId,
            summary = "อัปเดตข้อมูลสาขา ${updated.storeName} ($cleanStoreId)"
        )
        scheduleAutoSave()
    }
}
