package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.SyncStatus

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val orderNumber: String,
    val idempotencyKey: String,
    val channel: String = "dine_in",
    val status: String = "completed",
    val paymentMethod: String = "cash",
    val customerId: String? = null,
    val customerName: String = "",
    val cashierEmployeeId: String? = null,
    val cashierName: String = "",
    val subtotalAmount: Double,
    val discountAmount: Double = 0.0,
    val totalAmount: Double,
    val costAmount: Double = 0.0,
    val cashTendered: Double = 0.0,
    val changeAmount: Double = 0.0,
    val slipReference: String = "",
    val note: String = "",
    val voidReason: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

@Entity(tableName = "order_items")
data class OrderItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val orderId: String,
    val productId: String,
    val productName: String,
    val linkedMenuId: String? = null,
    val quantity: Double,
    val unitPrice: Double,
    val unitCost: Double,
    val lineTotal: Double,
    val lineCost: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val loyaltyPoints: Int = 0,
    val totalSpent: Double = 0.0,
    val visitCount: Int = 0,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val name: String,
    val phone: String = "",
    val role: String = "CASHIER",
    val monthlySalary: Double = 0.0,
    val hourlyRate: Double = 60.0,
    val commissionPercent: Double = 0.0,
    val active: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

@Entity(tableName = "attendance_records")
data class AttendanceRecordEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val employeeId: String,
    val employeeName: String,
    val shiftLabel: String = "กะปกติ",
    val clockInAt: Long,
    val clockOutAt: Long? = null,
    val regularHours: Double = 0.0,
    val overtimeHours: Double = 0.0,
    val status: String = "clocked_in",
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

@Entity(tableName = "leave_requests")
data class LeaveRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val employeeId: String,
    val employeeName: String,
    val leaveType: String = "personal",
    val startDateLabel: String,
    val endDateLabel: String,
    val daysCount: Double = 1.0,
    val reason: String = "",
    val status: String = "pending",
    val reviewedBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

@Entity(tableName = "payroll_records")
data class PayrollRecordEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val employeeId: String,
    val employeeName: String,
    val periodLabel: String,
    val basePay: Double,
    val overtimePay: Double = 0.0,
    val commissionPay: Double = 0.0,
    val bonusPay: Double = 0.0,
    val deductionAmount: Double = 0.0,
    val netPay: Double,
    val status: String = "draft",
    val approvedBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val title: String,
    val category: String = "other",
    val amount: Double,
    val vendor: String = "",
    val receiptNote: String = "",
    val spentAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val actorUid: String,
    val actorName: String,
    val actorRole: String,
    val actionType: String,
    val targetType: String,
    val targetId: String,
    val summary: String,
    val details: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name
)

@Entity(tableName = "role_permissions")
data class RolePermissionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val roleName: String,
    val permissionsCsv: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name
)
