package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PdpaConsentEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.RecommendedItemEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuCostDao {

    // User Profile
    @Query("SELECT * FROM user_profiles LIMIT 1")
    fun observeActiveProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles LIMIT 1")
    suspend fun getActiveProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles")
    suspend fun clearProfiles()

    // Ingredients
    @Query("SELECT * FROM ingredients WHERE isDeleted = 0 ORDER BY name ASC")
    fun observeIngredients(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients")
    suspend fun getAllIngredientsIncludingDeleted(): List<IngredientEntity>

    @Query("SELECT * FROM ingredients WHERE id = :id LIMIT 1")
    suspend fun getIngredientById(id: String): IngredientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredient(ingredient: IngredientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredients(ingredients: List<IngredientEntity>)

    // Menus
    @Query("SELECT * FROM menus WHERE isDeleted = 0 ORDER BY isSubRecipe ASC, updatedAt DESC")
    fun observeMenus(): Flow<List<MenuEntity>>

    @Query("SELECT * FROM menus")
    suspend fun getAllMenusIncludingDeleted(): List<MenuEntity>

    @Query("SELECT * FROM menus WHERE id = :id LIMIT 1")
    suspend fun getMenuById(id: String): MenuEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenu(menu: MenuEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenus(menus: List<MenuEntity>)

    // Recipe Items
    @Query("SELECT * FROM recipe_items WHERE isDeleted = 0")
    fun observeAllRecipeItems(): Flow<List<RecipeItemEntity>>

    @Query("SELECT * FROM recipe_items WHERE menuId = :menuId AND isDeleted = 0")
    fun observeRecipeItemsForMenu(menuId: String): Flow<List<RecipeItemEntity>>

    @Query("SELECT * FROM recipe_items")
    suspend fun getAllRecipeItemsIncludingDeleted(): List<RecipeItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipeItem(item: RecipeItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipeItems(items: List<RecipeItemEntity>)

    // Price History
    @Query("SELECT * FROM price_history ORDER BY changedAt DESC")
    suspend fun getRecentPriceHistoryOnce(): List<PriceHistoryEntity>

    @Query("SELECT * FROM price_history ORDER BY changedAt DESC LIMIT 50")
    fun observeRecentPriceHistory(): Flow<List<PriceHistoryEntity>>

    @Query("SELECT * FROM price_history WHERE ingredientId = :ingredientId ORDER BY changedAt DESC")
    fun observePriceHistoryForIngredient(ingredientId: String): Flow<List<PriceHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceHistory(entry: PriceHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceHistoryList(entries: List<PriceHistoryEntity>)

    // Products
    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY name ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products")
    suspend fun getAllProductsIncludingDeleted(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(products: List<ProductEntity>)

    // Stock Movements
    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC LIMIT 100")
    fun observeRecentStockMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements")
    suspend fun getAllStockMovements(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovements(movements: List<StockMovementEntity>)

    // Recommended Gear & Suppliers (No Ads)
    @Query("SELECT * FROM recommended_items WHERE isActive = 1 ORDER BY sortOrder ASC")
    fun observeRecommendedItems(): Flow<List<RecommendedItemEntity>>

    @Query("SELECT * FROM recommended_items")
    suspend fun getAllRecommendedItemsOnce(): List<RecommendedItemEntity>

    @Query("SELECT COUNT(*) FROM recommended_items")
    suspend fun getRecommendedItemsCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecommendedItems(items: List<RecommendedItemEntity>)

    @Transaction
    suspend fun applyIngredientStockUpdatesAndMovements(
        updatedIngredients: List<IngredientEntity>,
        movements: List<StockMovementEntity>
    ) {
        if (updatedIngredients.isNotEmpty()) {
            upsertIngredients(updatedIngredients)
        }
        if (movements.isNotEmpty()) {
            insertStockMovements(movements)
        }
    }

    @Transaction
    suspend fun applyProductStockUpdateAndMovement(
        updatedProduct: ProductEntity,
        movement: StockMovementEntity
    ) {
        upsertProduct(updatedProduct)
        insertStockMovement(movement)
    }

    // Guest-to-User Account Linking (Atomic Migration without data loss)
    @Query("UPDATE ingredients SET userId = :newUserId, syncStatus = :pendingStatus, updatedAt = :now WHERE userId = :guestUserId")
    suspend fun migrateIngredientUser(guestUserId: String, newUserId: String, pendingStatus: String, now: Long)

    @Query("UPDATE menus SET userId = :newUserId, syncStatus = :pendingStatus, updatedAt = :now WHERE userId = :guestUserId")
    suspend fun migrateMenuUser(guestUserId: String, newUserId: String, pendingStatus: String, now: Long)

    @Query("UPDATE recipe_items SET userId = :newUserId, syncStatus = :pendingStatus, updatedAt = :now WHERE userId = :guestUserId")
    suspend fun migrateRecipeItemUser(guestUserId: String, newUserId: String, pendingStatus: String, now: Long)

    @Query("UPDATE price_history SET userId = :newUserId WHERE userId = :guestUserId")
    suspend fun migratePriceHistoryUser(guestUserId: String, newUserId: String)

    @Query("UPDATE products SET userId = :newUserId, syncStatus = :pendingStatus, updatedAt = :now WHERE userId = :guestUserId")
    suspend fun migrateProductUser(guestUserId: String, newUserId: String, pendingStatus: String, now: Long)

    @Query("UPDATE stock_movements SET userId = :newUserId, syncStatus = :pendingStatus WHERE userId = :guestUserId")
    suspend fun migrateStockMovementUser(guestUserId: String, newUserId: String, pendingStatus: String)

    @Transaction
    suspend fun linkGuestDataToUser(
        guestUserId: String,
        newUserId: String,
        newProfile: UserProfileEntity
    ) {
        val now = System.currentTimeMillis()
        val pending = SyncStatus.PENDING.name
        migrateIngredientUser(guestUserId, newUserId, pending, now)
        migrateMenuUser(guestUserId, newUserId, pending, now)
        migrateRecipeItemUser(guestUserId, newUserId, pending, now)
        migratePriceHistoryUser(guestUserId, newUserId)
        migrateProductUser(guestUserId, newUserId, pending, now)
        migrateStockMovementUser(guestUserId, newUserId, pending)
        clearProfiles()
        upsertProfile(newProfile)
    }

    // PDPA Consent History
    @Query("SELECT * FROM pdpa_consents ORDER BY consentedAt DESC LIMIT 1")
    fun observeLatestPdpaConsent(): Flow<PdpaConsentEntity?>

    @Query("SELECT * FROM pdpa_consents ORDER BY consentedAt DESC LIMIT 1")
    suspend fun getLatestPdpaConsentOnce(): PdpaConsentEntity?

    @Query("SELECT * FROM pdpa_consents ORDER BY consentedAt DESC")
    suspend fun getAllPdpaConsentsOnce(): List<PdpaConsentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPdpaConsent(consent: PdpaConsentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPdpaConsents(consents: List<PdpaConsentEntity>)

    // Right to Erasure (Delete all user & store data from local Room database)
    @Query("DELETE FROM ingredients")
    suspend fun clearIngredients()

    @Query("DELETE FROM menus")
    suspend fun clearMenus()

    @Query("DELETE FROM recipe_items")
    suspend fun clearRecipeItems()

    @Query("DELETE FROM price_history")
    suspend fun clearPriceHistory()

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("DELETE FROM stock_movements")
    suspend fun clearStockMovements()

    @Query("DELETE FROM pdpa_consents")
    suspend fun clearPdpaConsents()

    @Transaction
    suspend fun clearAllMenuCostTables() {
        clearRecipeItems()
        clearMenus()
        clearPriceHistory()
        clearStockMovements()
        clearProducts()
        clearIngredients()
        clearProfiles()
        clearPdpaConsents()
    }
}
