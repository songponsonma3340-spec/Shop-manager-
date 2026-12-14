package com.example.data.remote

import androidx.annotation.Keep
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
import com.example.domain.model.SyncStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val orderNumber: String = "",
    val idempotencyKey: String = "",
    val channel: String = "dine_in",
    val status: String = "completed",
    val paymentMethod: String = "cash",
    val customerId: String? = null,
    val customerName: String = "",
    val cashierEmployeeId: String? = null,
    val cashierName: String = "",
    val subtotalAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val costAmount: Double = 0.0,
    val cashTendered: Double = 0.0,
    val changeAmount: Double = 0.0,
    val slipReference: String = "",
    val note: String = "",
    val voidReason: String = "",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "orderNumber" to orderNumber.take(64).ifBlank { "ORD" },
        "idempotencyKey" to idempotencyKey.take(128).ifBlank { id },
        "channel" to channel.ifBlank { "dine_in" },
        "status" to status.ifBlank { "completed" },
        "paymentMethod" to paymentMethod.ifBlank { "cash" },
        "customerId" to customerId?.takeIf { it.isNotBlank() },
        "customerName" to customerName.take(120),
        "cashierEmployeeId" to cashierEmployeeId?.takeIf { it.isNotBlank() },
        "cashierName" to cashierName.take(120),
        "subtotalAmount" to subtotalAmount.coerceIn(0.0, 100_000_000.0),
        "discountAmount" to discountAmount.coerceIn(0.0, 100_000_000.0),
        "totalAmount" to totalAmount.coerceIn(0.0, 100_000_000.0),
        "costAmount" to costAmount.coerceIn(0.0, 100_000_000.0),
        "cashTendered" to cashTendered.coerceIn(0.0, 100_000_000.0),
        "changeAmount" to changeAmount.coerceIn(0.0, 100_000_000.0),
        "slipReference" to slipReference.take(120),
        "note" to note.take(240),
        "voidReason" to voidReason.take(240),
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    fun toUpdateMap(): Map<String, Any?> = mapOf(
        "status" to status.ifBlank { "completed" },
        "voidReason" to voidReason.take(240),
        "note" to note.take(240),
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreOrderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val orderId: String = "",
    val productId: String = "",
    val productName: String = "",
    val linkedMenuId: String? = null,
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val unitCost: Double = 0.0,
    val lineTotal: Double = 0.0,
    val lineCost: Double = 0.0,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "orderId" to orderId,
        "productId" to productId,
        "productName" to productName.take(120).ifBlank { "สินค้า" },
        "linkedMenuId" to linkedMenuId?.takeIf { it.isNotBlank() },
        "quantity" to quantity.coerceIn(0.001, 1_000_000.0),
        "unitPrice" to unitPrice.coerceIn(0.0, 10_000_000.0),
        "unitCost" to unitCost.coerceIn(0.0, 10_000_000.0),
        "lineTotal" to lineTotal.coerceIn(0.0, 100_000_000.0),
        "lineCost" to lineCost.coerceIn(0.0, 100_000_000.0),
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class FirestoreCustomer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val loyaltyPoints: Int = 0,
    val totalSpent: Double = 0.0,
    val visitCount: Int = 0,
    val note: String = "",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "name" to name.take(120).ifBlank { "ลูกค้า" },
        "phone" to phone.take(40),
        "email" to email.take(120),
        "loyaltyPoints" to loyaltyPoints.coerceAtLeast(0),
        "totalSpent" to totalSpent.coerceAtLeast(0.0),
        "visitCount" to visitCount.coerceAtLeast(0),
        "note" to note.take(240),
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "name" to name.take(120).ifBlank { "ลูกค้า" },
        "phone" to phone.take(40),
        "email" to email.take(120),
        "loyaltyPoints" to loyaltyPoints.coerceAtLeast(0),
        "totalSpent" to totalSpent.coerceAtLeast(0.0),
        "visitCount" to visitCount.coerceAtLeast(0),
        "note" to note.take(240),
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreEmployee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val name: String = "",
    val phone: String = "",
    val role: String = "CASHIER",
    val monthlySalary: Double = 0.0,
    val hourlyRate: Double = 60.0,
    val commissionPercent: Double = 0.0,
    val active: Boolean = true,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "name" to name.take(120).ifBlank { "พนักงาน" },
        "phone" to phone.take(40),
        "role" to role.ifBlank { "CASHIER" },
        "monthlySalary" to monthlySalary.coerceIn(0.0, 10_000_000.0),
        "hourlyRate" to hourlyRate.coerceIn(0.0, 100_000.0),
        "commissionPercent" to commissionPercent.coerceIn(0.0, 100.0),
        "active" to active,
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "name" to name.take(120).ifBlank { "พนักงาน" },
        "phone" to phone.take(40),
        "role" to role.ifBlank { "CASHIER" },
        "monthlySalary" to monthlySalary.coerceIn(0.0, 10_000_000.0),
        "hourlyRate" to hourlyRate.coerceIn(0.0, 100_000.0),
        "commissionPercent" to commissionPercent.coerceIn(0.0, 100.0),
        "active" to active,
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreAttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val employeeId: String = "",
    val employeeName: String = "",
    val shiftLabel: String = "กะปกติ",
    val clockInMillis: Long = 0L,
    val clockOutMillis: Long? = null,
    val regularHours: Double = 0.0,
    val overtimeHours: Double = 0.0,
    val status: String = "clocked_in",
    val note: String = "",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "employeeId" to employeeId,
        "employeeName" to employeeName.take(120).ifBlank { "พนักงาน" },
        "shiftLabel" to shiftLabel.take(64).ifBlank { "กะปกติ" },
        "clockInMillis" to clockInMillis.coerceAtLeast(0L),
        "clockOutMillis" to clockOutMillis,
        "regularHours" to regularHours.coerceIn(0.0, 24.0),
        "overtimeHours" to overtimeHours.coerceIn(0.0, 24.0),
        "status" to status.ifBlank { "clocked_in" },
        "note" to note.take(240),
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    fun toUpdateMap(): Map<String, Any?> = mapOf(
        "shiftLabel" to shiftLabel.take(64).ifBlank { "กะปกติ" },
        "clockOutMillis" to clockOutMillis,
        "regularHours" to regularHours.coerceIn(0.0, 24.0),
        "overtimeHours" to overtimeHours.coerceIn(0.0, 24.0),
        "status" to status.ifBlank { "clocked_out" },
        "note" to note.take(240),
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreLeaveRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val employeeId: String = "",
    val employeeName: String = "",
    val leaveType: String = "personal",
    val startDateLabel: String = "",
    val endDateLabel: String = "",
    val daysCount: Double = 1.0,
    val reason: String = "",
    val status: String = "pending",
    val reviewedBy: String = "",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "employeeId" to employeeId,
        "employeeName" to employeeName.take(120).ifBlank { "พนักงาน" },
        "leaveType" to leaveType.ifBlank { "personal" },
        "startDateLabel" to startDateLabel.take(40).ifBlank { "-" },
        "endDateLabel" to endDateLabel.take(40).ifBlank { "-" },
        "daysCount" to daysCount.coerceIn(0.5, 365.0),
        "reason" to reason.take(240),
        "status" to status.ifBlank { "pending" },
        "reviewedBy" to reviewedBy.take(120),
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "status" to status.ifBlank { "pending" },
        "reviewedBy" to reviewedBy.take(120),
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestorePayrollRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val employeeId: String = "",
    val employeeName: String = "",
    val periodLabel: String = "",
    val basePay: Double = 0.0,
    val overtimePay: Double = 0.0,
    val commissionPay: Double = 0.0,
    val bonusPay: Double = 0.0,
    val deductionAmount: Double = 0.0,
    val netPay: Double = 0.0,
    val status: String = "draft",
    val approvedBy: String = "",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "employeeId" to employeeId,
        "employeeName" to employeeName.take(120).ifBlank { "พนักงาน" },
        "periodLabel" to periodLabel.take(64).ifBlank { "-" },
        "basePay" to basePay.coerceIn(0.0, 100_000_000.0),
        "overtimePay" to overtimePay.coerceIn(0.0, 100_000_000.0),
        "commissionPay" to commissionPay.coerceIn(0.0, 100_000_000.0),
        "bonusPay" to bonusPay.coerceIn(0.0, 100_000_000.0),
        "deductionAmount" to deductionAmount.coerceIn(0.0, 100_000_000.0),
        "netPay" to netPay.coerceIn(0.0, 100_000_000.0),
        "status" to status.ifBlank { "draft" },
        "approvedBy" to approvedBy.take(120),
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "bonusPay" to bonusPay.coerceIn(0.0, 100_000_000.0),
        "deductionAmount" to deductionAmount.coerceIn(0.0, 100_000_000.0),
        "netPay" to netPay.coerceIn(0.0, 100_000_000.0),
        "status" to status.ifBlank { "draft" },
        "approvedBy" to approvedBy.take(120),
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val title: String = "",
    val category: String = "other",
    val amount: Double = 0.0,
    val vendor: String = "",
    val receiptNote: String = "",
    val spentAtMillis: Long = 0L,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "title" to title.take(120).ifBlank { "รายจ่าย" },
        "category" to category.ifBlank { "other" },
        "amount" to amount.coerceIn(0.0, 100_000_000.0),
        "vendor" to vendor.take(120),
        "receiptNote" to receiptNote.take(240),
        "spentAtMillis" to spentAtMillis.coerceAtLeast(0L),
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "title" to title.take(120).ifBlank { "รายจ่าย" },
        "category" to category.ifBlank { "other" },
        "amount" to amount.coerceIn(0.0, 100_000_000.0),
        "vendor" to vendor.take(120),
        "receiptNote" to receiptNote.take(240),
        "spentAtMillis" to spentAtMillis.coerceAtLeast(0L),
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreAuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "OWNER",
    val actionType: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "actorUid" to actorUid.ifBlank { uid },
        "actorName" to actorName.take(120).ifBlank { "User" },
        "actorRole" to actorRole.ifBlank { "OWNER" },
        "actionType" to actionType.take(64).ifBlank { "ACTION" },
        "targetType" to targetType.take(64).ifBlank { "entity" },
        "targetId" to targetId.take(128).ifBlank { "-" },
        "summary" to summary.take(200).ifBlank { "Action" },
        "details" to details.take(400),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreRolePermission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val roleName: String = "CASHIER",
    val permissionsCsv: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "roleName" to roleName.ifBlank { "CASHIER" },
        "permissionsCsv" to permissionsCsv.take(400),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "permissionsCsv" to permissionsCsv.take(400),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

// ── Entity <-> Firestore Mappers ──────────────────────────────────────────

internal fun OrderEntity.toFirestore() = FirestoreOrder(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    orderNumber = orderNumber, idempotencyKey = idempotencyKey, channel = channel,
    status = status, paymentMethod = paymentMethod, customerId = customerId,
    customerName = customerName, cashierEmployeeId = cashierEmployeeId, cashierName = cashierName,
    subtotalAmount = subtotalAmount, discountAmount = discountAmount, totalAmount = totalAmount,
    costAmount = costAmount, cashTendered = cashTendered, changeAmount = changeAmount,
    slipReference = slipReference, note = note, voidReason = voidReason, deleted = isDeleted
)

internal fun FirestoreOrder.toEntity() = OrderEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    orderNumber = orderNumber, idempotencyKey = idempotencyKey, channel = channel,
    status = status, paymentMethod = paymentMethod, customerId = customerId,
    customerName = customerName, cashierEmployeeId = cashierEmployeeId, cashierName = cashierName,
    subtotalAmount = subtotalAmount, discountAmount = discountAmount, totalAmount = totalAmount,
    costAmount = costAmount, cashTendered = cashTendered, changeAmount = changeAmount,
    slipReference = slipReference, note = note, voidReason = voidReason,
    createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name, isDeleted = deleted
)

internal fun OrderItemEntity.toFirestore() = FirestoreOrderItem(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    orderId = orderId, productId = productId, productName = productName,
    linkedMenuId = linkedMenuId, quantity = quantity, unitPrice = unitPrice,
    unitCost = unitCost, lineTotal = lineTotal, lineCost = lineCost, deleted = isDeleted
)

internal fun FirestoreOrderItem.toEntity() = OrderItemEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    orderId = orderId, productId = productId, productName = productName,
    linkedMenuId = linkedMenuId, quantity = quantity, unitPrice = unitPrice,
    unitCost = unitCost, lineTotal = lineTotal, lineCost = lineCost,
    createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name, isDeleted = deleted
)

internal fun CustomerEntity.toFirestore() = FirestoreCustomer(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    name = name, phone = phone, email = email, loyaltyPoints = loyaltyPoints,
    totalSpent = totalSpent, visitCount = visitCount, note = note, deleted = isDeleted
)

internal fun FirestoreCustomer.toEntity() = CustomerEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    name = name, phone = phone, email = email, loyaltyPoints = loyaltyPoints,
    totalSpent = totalSpent, visitCount = visitCount, note = note,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name, isDeleted = deleted
)

internal fun EmployeeEntity.toFirestore() = FirestoreEmployee(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    name = name, phone = phone, role = role, monthlySalary = monthlySalary,
    hourlyRate = hourlyRate, commissionPercent = commissionPercent, active = active, deleted = isDeleted
)

internal fun FirestoreEmployee.toEntity() = EmployeeEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    name = name, phone = phone, role = role, monthlySalary = monthlySalary,
    hourlyRate = hourlyRate, commissionPercent = commissionPercent, active = active,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name, isDeleted = deleted
)

internal fun AttendanceRecordEntity.toFirestore() = FirestoreAttendanceRecord(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    employeeId = employeeId, employeeName = employeeName, shiftLabel = shiftLabel,
    clockInMillis = clockInAt, clockOutMillis = clockOutAt, regularHours = regularHours,
    overtimeHours = overtimeHours, status = status, note = note, deleted = isDeleted
)

internal fun FirestoreAttendanceRecord.toEntity() = AttendanceRecordEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    employeeId = employeeId, employeeName = employeeName, shiftLabel = shiftLabel,
    clockInAt = clockInMillis, clockOutAt = clockOutMillis, regularHours = regularHours,
    overtimeHours = overtimeHours, status = status, note = note,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name, isDeleted = deleted
)

internal fun LeaveRequestEntity.toFirestore() = FirestoreLeaveRequest(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    employeeId = employeeId, employeeName = employeeName, leaveType = leaveType,
    startDateLabel = startDateLabel, endDateLabel = endDateLabel, daysCount = daysCount,
    reason = reason, status = status, reviewedBy = reviewedBy, deleted = isDeleted
)

internal fun FirestoreLeaveRequest.toEntity() = LeaveRequestEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    employeeId = employeeId, employeeName = employeeName, leaveType = leaveType,
    startDateLabel = startDateLabel, endDateLabel = endDateLabel, daysCount = daysCount,
    reason = reason, status = status, reviewedBy = reviewedBy,
    createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name, isDeleted = deleted
)

internal fun PayrollRecordEntity.toFirestore() = FirestorePayrollRecord(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    employeeId = employeeId, employeeName = employeeName, periodLabel = periodLabel,
    basePay = basePay, overtimePay = overtimePay, commissionPay = commissionPay,
    bonusPay = bonusPay, deductionAmount = deductionAmount, netPay = netPay,
    status = status, approvedBy = approvedBy, deleted = isDeleted
)

internal fun FirestorePayrollRecord.toEntity() = PayrollRecordEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    employeeId = employeeId, employeeName = employeeName, periodLabel = periodLabel,
    basePay = basePay, overtimePay = overtimePay, commissionPay = commissionPay,
    bonusPay = bonusPay, deductionAmount = deductionAmount, netPay = netPay,
    status = status, approvedBy = approvedBy,
    createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name, isDeleted = deleted
)

internal fun ExpenseEntity.toFirestore() = FirestoreExpense(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    title = title, category = category, amount = amount, vendor = vendor,
    receiptNote = receiptNote, spentAtMillis = spentAt, deleted = isDeleted
)

internal fun FirestoreExpense.toEntity() = ExpenseEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    title = title, category = category, amount = amount, vendor = vendor,
    receiptNote = receiptNote, spentAt = spentAtMillis,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name, isDeleted = deleted
)

internal fun AuditLogEntity.toFirestore() = FirestoreAuditLog(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    actorUid = actorUid, actorName = actorName, actorRole = actorRole,
    actionType = actionType, targetType = targetType, targetId = targetId,
    summary = summary, details = details
)

internal fun FirestoreAuditLog.toEntity() = AuditLogEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    actorUid = actorUid, actorName = actorName, actorRole = actorRole,
    actionType = actionType, targetType = targetType, targetId = targetId,
    summary = summary, details = details,
    createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name
)

internal fun RolePermissionEntity.toFirestore() = FirestoreRolePermission(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    roleName = roleName, permissionsCsv = permissionsCsv
)

internal fun FirestoreRolePermission.toEntity() = RolePermissionEntity(
    id = id, userId = userId, storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    roleName = roleName, permissionsCsv = permissionsCsv,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED.name
)
