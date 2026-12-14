package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncService(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<FirestoreUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile listener" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeIngredients(userId: String): Flow<List<FirestoreIngredient>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user ingredients listener" }
        val colRef = db.collection("users").document(uid).collection("ingredients")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreIngredient::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeMenus(userId: String): Flow<List<FirestoreMenu>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user menus listener" }
        val colRef = db.collection("users").document(uid).collection("menus")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreMenu::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeRecipeItems(userId: String): Flow<List<FirestoreRecipeItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user recipe_items listener" }
        val colRef = db.collection("users").document(uid).collection("recipe_items")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreRecipeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(profile: FirestoreUserProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(profile.toUpdateMap()).await()
            } else {
                docRef.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertIngredient(ingredient: FirestoreIngredient): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ingredients/${ingredient.id}"
        return try {
            val uid = requireUserId()
            require(ingredient.id.isNotBlank()) { "Ingredient ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("ingredients").document(ingredient.id)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(ingredient.toUpdateMap()).await()
            } else {
                docRef.set(ingredient.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertMenu(menu: FirestoreMenu): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/${menu.id}"
        return try {
            val uid = requireUserId()
            require(menu.id.isNotBlank()) { "Menu ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("menus").document(menu.id)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(menu.toUpdateMap()).await()
            } else {
                docRef.set(menu.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertRecipeItem(item: FirestoreRecipeItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recipe_items/${item.id}"
        return try {
            val uid = requireUserId()
            require(item.id.isNotBlank() && item.menuId.isNotBlank()) { "RecipeItem ID and menuId must not be blank" }
            val docRef = db.collection("users").document(uid).collection("recipe_items").document(item.id)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(item.toUpdateMap()).await()
            } else {
                docRef.set(item.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createPriceHistory(entry: FirestorePriceHistory): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/price_history/${entry.id}"
        return try {
            val uid = requireUserId()
            require(entry.id.isNotBlank() && entry.ingredientId.isNotBlank()) { "PriceHistory IDs must not be blank" }
            val docRef = db.collection("users").document(uid).collection("price_history").document(entry.id)
            docPath = docRef.path
            if (!docRef.get().await().exists()) {
                docRef.set(entry.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchAllIngredientsOnce(userId: String): Result<List<FirestoreIngredient>> {
        val path = "users/$userId/ingredients"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user fetch" }
            val snap = db.collection("users").document(uid).collection("ingredients").get().await()
            Result.success(snap.toObjects(FirestoreIngredient::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllMenusOnce(userId: String): Result<List<FirestoreMenu>> {
        val path = "users/$userId/menus"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user fetch" }
            val snap = db.collection("users").document(uid).collection("menus").get().await()
            Result.success(snap.toObjects(FirestoreMenu::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllRecipeItemsOnce(userId: String): Result<List<FirestoreRecipeItem>> {
        val path = "users/$userId/recipe_items"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user fetch" }
            val snap = db.collection("users").document(uid).collection("recipe_items").get().await()
            Result.success(snap.toObjects(FirestoreRecipeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllPriceHistoryOnce(userId: String): Result<List<FirestorePriceHistory>> {
        val path = "users/$userId/price_history"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user fetch" }
            val snap = db.collection("users").document(uid).collection("price_history").get().await()
            Result.success(snap.toObjects(FirestorePriceHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun upsertProduct(product: FirestoreProduct): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products/${product.id}"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "Product ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("products").document(product.id)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(product.toUpdateMap()).await()
            } else {
                docRef.set(product.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createStockMovement(movement: FirestoreStockMovement): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stock_movements/${movement.id}"
        return try {
            val uid = requireUserId()
            require(movement.id.isNotBlank() && movement.targetId.isNotBlank()) { "StockMovement IDs must not be blank" }
            val docRef = db.collection("users").document(uid).collection("stock_movements").document(movement.id)
            docPath = docRef.path
            if (!docRef.get().await().exists()) {
                docRef.set(movement.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchAllProductsOnce(userId: String): Result<List<FirestoreProduct>> {
        val path = "users/$userId/products"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user fetch" }
            val snap = db.collection("users").document(uid).collection("products").get().await()
            Result.success(snap.toObjects(FirestoreProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllStockMovementsOnce(userId: String): Result<List<FirestoreStockMovement>> {
        val path = "users/$userId/stock_movements"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user fetch" }
            val snap = db.collection("users").document(uid).collection("stock_movements").get().await()
            Result.success(snap.toObjects(FirestoreStockMovement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
