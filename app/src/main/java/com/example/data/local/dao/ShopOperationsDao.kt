package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.LeaveRequestEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PayrollRecordEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RolePermissionEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopOperationsDao {

    // Orders & Order Items
    @Query("SELECT * FROM orders WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders")
    suspend fun getAllOrdersIncludingDeleted(): List<OrderEntity>

    @Query("SELECT * FROM orders")
    suspend fun getAllOrdersOnce(): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: String): OrderEntity?

    @Query("SELECT * FROM orders WHERE idempotencyKey = :idempotencyKey LIMIT 1")
    suspend fun getOrderByIdempotencyKey(idempotencyKey: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(orders: List<OrderEntity>)

    @Query("SELECT * FROM order_items WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeAllOrderItems(): Flow<List<OrderItemEntity>>

    @Query("SELECT * FROM order_items")
    suspend fun getAllOrderItemsOnce(): List<OrderItemEntity>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId AND isDeleted = 0")
    suspend fun getOrderItemsForOrder(orderId: String): List<OrderItemEntity>

    @Query("SELECT * FROM order_items")
    suspend fun getAllOrderItemsIncludingDeleted(): List<OrderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrderItems(items: List<OrderItemEntity>)

    // Supporting stock + customer + audit writes inside atomic checkout
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredientsInternal(ingredients: List<IngredientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProductsInternal(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovementsInternal(movements: List<StockMovementEntity>)

    // Customers
    @Query("SELECT * FROM customers WHERE isDeleted = 0 ORDER BY name ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomersIncludingDeleted(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<CustomerEntity>)

    // Employees
    @Query("SELECT * FROM employees WHERE isDeleted = 0 ORDER BY name ASC")
    fun observeEmployees(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees")
    suspend fun getAllEmployeesOnce(): List<EmployeeEntity>

    @Query("SELECT * FROM employees")
    suspend fun getAllEmployeesIncludingDeleted(): List<EmployeeEntity>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getEmployeeById(id: String): EmployeeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployee(employee: EmployeeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployees(employees: List<EmployeeEntity>)

    // Attendance
    @Query("SELECT * FROM attendance_records WHERE isDeleted = 0 ORDER BY clockInAt DESC LIMIT 200")
    fun observeAttendance(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records")
    suspend fun getAllAttendanceOnce(): List<AttendanceRecordEntity>

    @Query("SELECT * FROM attendance_records")
    suspend fun getAllAttendanceIncludingDeleted(): List<AttendanceRecordEntity>

    @Query("SELECT * FROM attendance_records WHERE id = :id LIMIT 1")
    suspend fun getAttendanceById(id: String): AttendanceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceList(records: List<AttendanceRecordEntity>)

    // Leave Requests
    @Query("SELECT * FROM leave_requests WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeLeaveRequests(): Flow<List<LeaveRequestEntity>>

    @Query("SELECT * FROM leave_requests")
    suspend fun getAllLeaveRequestsOnce(): List<LeaveRequestEntity>

    @Query("SELECT * FROM leave_requests")
    suspend fun getAllLeaveRequestsIncludingDeleted(): List<LeaveRequestEntity>

    @Query("SELECT * FROM leave_requests WHERE id = :id LIMIT 1")
    suspend fun getLeaveRequestById(id: String): LeaveRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeaveRequest(request: LeaveRequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeaveRequests(requests: List<LeaveRequestEntity>)

    // Payroll
    @Query("SELECT * FROM payroll_records WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observePayrollRecords(): Flow<List<PayrollRecordEntity>>

    @Query("SELECT * FROM payroll_records")
    suspend fun getAllPayrollOnce(): List<PayrollRecordEntity>

    @Query("SELECT * FROM payroll_records")
    suspend fun getAllPayrollIncludingDeleted(): List<PayrollRecordEntity>

    @Query("SELECT * FROM payroll_records WHERE id = :id LIMIT 1")
    suspend fun getPayrollById(id: String): PayrollRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayroll(record: PayrollRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayrollList(records: List<PayrollRecordEntity>)

    // Expenses
    @Query("SELECT * FROM expenses WHERE isDeleted = 0 ORDER BY spentAt DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpensesIncludingDeleted(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: String): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(expenses: List<ExpenseEntity>)

    // Audit Logs (Append-only)
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllAuditLogsOnce(): List<AuditLogEntity>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllAuditLogs(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    // Role Permissions
    @Query("SELECT * FROM role_permissions ORDER BY roleName ASC")
    fun observeRolePermissions(): Flow<List<RolePermissionEntity>>

    @Query("SELECT * FROM role_permissions")
    suspend fun getAllRolePermissionsOnce(): List<RolePermissionEntity>

    @Query("SELECT * FROM role_permissions")
    suspend fun getAllRolePermissions(): List<RolePermissionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRolePermission(permission: RolePermissionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRolePermissions(permissions: List<RolePermissionEntity>)

    /**
     * Atomic POS checkout transaction:
     * creates order + items, deducts product & ingredient stocks, updates customer stats, and appends audit log.
     */
    @Transaction
    suspend fun commitPosCheckout(
        order: OrderEntity,
        items: List<OrderItemEntity>,
        updatedProducts: List<ProductEntity>,
        updatedIngredients: List<IngredientEntity>,
        stockMovements: List<StockMovementEntity>,
        updatedCustomer: CustomerEntity?,
        auditLog: AuditLogEntity
    ) {
        upsertOrder(order)
        if (items.isNotEmpty()) upsertOrderItems(items)
        if (updatedProducts.isNotEmpty()) upsertProductsInternal(updatedProducts)
        if (updatedIngredients.isNotEmpty()) upsertIngredientsInternal(updatedIngredients)
        if (stockMovements.isNotEmpty()) insertStockMovementsInternal(stockMovements)
        if (updatedCustomer != null) upsertCustomer(updatedCustomer)
        insertAuditLog(auditLog)
    }

    @Transaction
    suspend fun commitOrderVoidOrRefund(
        updatedOrder: OrderEntity,
        restoredProducts: List<ProductEntity>,
        restoredIngredients: List<IngredientEntity>,
        stockMovements: List<StockMovementEntity>,
        auditLog: AuditLogEntity
    ) {
        upsertOrder(updatedOrder)
        if (restoredProducts.isNotEmpty()) upsertProductsInternal(restoredProducts)
        if (restoredIngredients.isNotEmpty()) upsertIngredientsInternal(restoredIngredients)
        if (stockMovements.isNotEmpty()) insertStockMovementsInternal(stockMovements)
        insertAuditLog(auditLog)
    }

    // Account Linking across Phase 3-6 tables
    @Query("UPDATE orders SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateOrdersUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE order_items SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateOrderItemsUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE customers SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateCustomersUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE employees SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateEmployeesUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE attendance_records SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateAttendanceUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE leave_requests SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateLeavesUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE payroll_records SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migratePayrollUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE expenses SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateExpensesUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE audit_logs SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateAuditLogsUser(guestUserId: String, newUserId: String, pending: String)

    @Query("UPDATE role_permissions SET userId = :newUserId, syncStatus = :pending WHERE userId = :guestUserId")
    suspend fun migrateRolePermissionsUser(guestUserId: String, newUserId: String, pending: String)

    @Transaction
    suspend fun linkGuestOperationsDataToUser(guestUserId: String, newUserId: String) {
        val pending = SyncStatus.PENDING.name
        migrateOrdersUser(guestUserId, newUserId, pending)
        migrateOrderItemsUser(guestUserId, newUserId, pending)
        migrateCustomersUser(guestUserId, newUserId, pending)
        migrateEmployeesUser(guestUserId, newUserId, pending)
        migrateAttendanceUser(guestUserId, newUserId, pending)
        migrateLeavesUser(guestUserId, newUserId, pending)
        migratePayrollUser(guestUserId, newUserId, pending)
        migrateExpensesUser(guestUserId, newUserId, pending)
        migrateAuditLogsUser(guestUserId, newUserId, pending)
        migrateRolePermissionsUser(guestUserId, newUserId, pending)
    }

    // Right to Erasure (Delete all operations data)
    @Query("DELETE FROM order_items")
    suspend fun clearOrderItems()

    @Query("DELETE FROM orders")
    suspend fun clearOrders()

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    @Query("DELETE FROM attendance_records")
    suspend fun clearAttendance()

    @Query("DELETE FROM leave_requests")
    suspend fun clearLeaves()

    @Query("DELETE FROM payroll_records")
    suspend fun clearPayroll()

    @Query("DELETE FROM employees")
    suspend fun clearEmployees()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    @Query("DELETE FROM role_permissions")
    suspend fun clearRolePermissions()

    @Transaction
    suspend fun clearAllOperationsTables() {
        clearOrderItems()
        clearOrders()
        clearCustomers()
        clearAttendance()
        clearLeaves()
        clearPayroll()
        clearEmployees()
        clearExpenses()
        clearAuditLogs()
        clearRolePermissions()
    }
}
