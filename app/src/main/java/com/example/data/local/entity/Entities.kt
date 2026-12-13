package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.SyncStatus

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val email: String = "",
    val displayName: String = "เจ้าของร้าน (Guest)",
    val isGuest: Boolean = true,
    val planTier: String = "free",
    val defaultGpPercent: Double = 30.0,
    val defaultVatPercent: Double = 7.0,
    val defaultOverheadPercent: Double = 10.0,
    val targetFoodCostPercent: Double = 35.0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ingredients")
data class IngredientEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val buyPrice: Double,
    val buyQty: Double,
    val buyUnit: String,
    val yieldPercent: Double = 100.0,
    val costPerBaseUnit: Double,
    val syncStatus: String = SyncStatus.PENDING.name,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "menus")
data class MenuEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val sellingPrice: Double,
    val deliveryPrice: Double,
    val gpPercent: Double = 30.0,
    val vatPercent: Double = 7.0,
    val overheadPercent: Double = 10.0,
    val targetFoodCostPercent: Double = 35.0,
    val isSubRecipe: Boolean = false,
    val subRecipeYieldQty: Double = 1.0,
    val subRecipeYieldUnit: String = "g",
    val syncStatus: String = SyncStatus.PENDING.name,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "recipe_items")
data class RecipeItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val menuId: String,
    val itemType: String,
    val referenceId: String? = null,
    val customName: String = "",
    val unitCost: Double = 0.0,
    val useQty: Double,
    val useUnit: String,
    val syncStatus: String = SyncStatus.PENDING.name,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "price_history")
data class PriceHistoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val ingredientId: String,
    val ingredientName: String,
    val oldPrice: Double,
    val newPrice: Double,
    val changedAt: Long = System.currentTimeMillis()
)
