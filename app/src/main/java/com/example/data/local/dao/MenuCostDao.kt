package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.RecipeItemEntity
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
    @Query("SELECT * FROM price_history ORDER BY changedAt DESC LIMIT 50")
    fun observeRecentPriceHistory(): Flow<List<PriceHistoryEntity>>

    @Query("SELECT * FROM price_history WHERE ingredientId = :ingredientId ORDER BY changedAt DESC")
    fun observePriceHistoryForIngredient(ingredientId: String): Flow<List<PriceHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceHistory(entry: PriceHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceHistoryList(entries: List<PriceHistoryEntity>)

    // Guest-to-User Account Linking (Atomic Migration without data loss)
    @Query("UPDATE ingredients SET userId = :newUserId, syncStatus = :pendingStatus, updatedAt = :now WHERE userId = :guestUserId")
    suspend fun migrateIngredientUser(guestUserId: String, newUserId: String, pendingStatus: String, now: Long)

    @Query("UPDATE menus SET userId = :newUserId, syncStatus = :pendingStatus, updatedAt = :now WHERE userId = :guestUserId")
    suspend fun migrateMenuUser(guestUserId: String, newUserId: String, pendingStatus: String, now: Long)

    @Query("UPDATE recipe_items SET userId = :newUserId, syncStatus = :pendingStatus, updatedAt = :now WHERE userId = :guestUserId")
    suspend fun migrateRecipeItemUser(guestUserId: String, newUserId: String, pendingStatus: String, now: Long)

    @Query("UPDATE price_history SET userId = :newUserId WHERE userId = :guestUserId")
    suspend fun migratePriceHistoryUser(guestUserId: String, newUserId: String)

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
        clearProfiles()
        upsertProfile(newProfile)
    }

    @Query("UPDATE ingredients SET syncStatus = :status WHERE userId = :userId")
    suspend fun markAllIngredientsSyncStatus(userId: String, status: String)

    @Query("UPDATE menus SET syncStatus = :status WHERE userId = :userId")
    suspend fun markAllMenusSyncStatus(userId: String, status: String)

    @Query("UPDATE recipe_items SET syncStatus = :status WHERE userId = :userId")
    suspend fun markAllRecipeItemsSyncStatus(userId: String, status: String)
}
