package com.example.data.remote

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class FirestoreOperationsSync(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    private suspend inline fun <reified T> fetchCollection(
        userId: String,
        collectionName: String
    ): Result<List<T>> {
        val path = "users/$userId/$collectionName"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user fetch on $collectionName" }
            val snap = db.collection("users").document(uid).collection(collectionName).get().await()
            Result.success(snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    private suspend fun upsertDoc(
        collectionName: String,
        docId: String,
        createMap: (String) -> Map<String, Any>,
        updateMap: (() -> Map<String, Any?>)?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "$collectionName docId must not be blank" }
            val docRef = db.collection("users").document(uid).collection(collectionName).document(docId)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                if (updateMap != null) {
                    docRef.update(updateMap()).await()
                }
            } else {
                docRef.set(createMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertOrder(order: FirestoreOrder) =
        upsertDoc("orders", order.id, { order.toCreateMap(it) }, { order.toUpdateMap() })

    suspend fun createOrderItem(item: FirestoreOrderItem) =
        upsertDoc("order_items", item.id, { item.toCreateMap(it) }, null)

    suspend fun upsertCustomer(customer: FirestoreCustomer) =
        upsertDoc("customers", customer.id, { customer.toCreateMap(it) }, { customer.toUpdateMap() })

    suspend fun upsertEmployee(employee: FirestoreEmployee) =
        upsertDoc("employees", employee.id, { employee.toCreateMap(it) }, { employee.toUpdateMap() })

    suspend fun upsertAttendance(record: FirestoreAttendanceRecord) =
        upsertDoc("attendance_records", record.id, { record.toCreateMap(it) }, { record.toUpdateMap() })

    suspend fun upsertLeaveRequest(request: FirestoreLeaveRequest) =
        upsertDoc("leave_requests", request.id, { request.toCreateMap(it) }, { request.toUpdateMap() })

    suspend fun upsertPayroll(record: FirestorePayrollRecord) =
        upsertDoc("payroll_records", record.id, { record.toCreateMap(it) }, { record.toUpdateMap() })

    suspend fun upsertExpense(expense: FirestoreExpense) =
        upsertDoc("expenses", expense.id, { expense.toCreateMap(it) }, { expense.toUpdateMap() })

    suspend fun createAuditLog(log: FirestoreAuditLog) =
        upsertDoc("audit_logs", log.id, { log.toCreateMap(it) }, null)

    suspend fun upsertRolePermission(perm: FirestoreRolePermission) =
        upsertDoc("role_permissions", perm.id, { perm.toCreateMap(it) }, { perm.toUpdateMap() })

    suspend fun fetchOrdersOnce(userId: String) = fetchCollection<FirestoreOrder>(userId, "orders")
    suspend fun fetchOrderItemsOnce(userId: String) = fetchCollection<FirestoreOrderItem>(userId, "order_items")
    suspend fun fetchCustomersOnce(userId: String) = fetchCollection<FirestoreCustomer>(userId, "customers")
    suspend fun fetchEmployeesOnce(userId: String) = fetchCollection<FirestoreEmployee>(userId, "employees")
    suspend fun fetchAttendanceOnce(userId: String) = fetchCollection<FirestoreAttendanceRecord>(userId, "attendance_records")
    suspend fun fetchLeaveRequestsOnce(userId: String) = fetchCollection<FirestoreLeaveRequest>(userId, "leave_requests")
    suspend fun fetchPayrollOnce(userId: String) = fetchCollection<FirestorePayrollRecord>(userId, "payroll_records")
    suspend fun fetchExpensesOnce(userId: String) = fetchCollection<FirestoreExpense>(userId, "expenses")
    suspend fun fetchAuditLogsOnce(userId: String) = fetchCollection<FirestoreAuditLog>(userId, "audit_logs")
    suspend fun fetchRolePermissionsOnce(userId: String) = fetchCollection<FirestoreRolePermission>(userId, "role_permissions")
}
