package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.SyncStatus

const val DEFAULT_STORE_ID = "default_store"

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val storeId: String = DEFAULT_STORE_ID,
    val storeName: String = "Shop Manager",
    val promptPayId: String = "",
    val storeAddress: String = "",
    val storePhone: String = "",
    val activeRole: String = "OWNER",
    val email: String = "",
    val displayName: String = "เจ้าของร้าน (Guest)",
    val isGuest: Boolean = true,
    val planTier: String = "free",
    val referralCode: String = "",
    val referredBy: String = "",
    val referralCount: Int = 0,
    val bonusProUntil: Long = 0L,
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
    val storeId: String = DEFAULT_STORE_ID,
    val name: String,
    val category: String,
    val buyPrice: Double,
    val buyQty: Double,
    val buyUnit: String,
    val yieldPercent: Double = 100.0,
    val costPerBaseUnit: Double,
    val stockBaseQty: Double = 0.0,
    val minStockBaseQty: Double = 0.0,
    val syncStatus: String = SyncStatus.PENDING.name,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "menus")
data class MenuEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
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
    val storeId: String = DEFAULT_STORE_ID,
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
    val storeId: String = DEFAULT_STORE_ID,
    val ingredientId: String,
    val ingredientName: String,
    val oldPrice: Double,
    val newPrice: Double,
    val changedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val sku: String = "",
    val barcode: String = "",
    val name: String,
    val category: String,
    val linkedMenuId: String? = null,
    val sellingPrice: Double,
    val costPrice: Double = 0.0,
    val stockUnit: String = "ชิ้น",
    val currentStock: Double = 0.0,
    val minStockThreshold: Double = 0.0,
    val trackStock: Boolean = true,
    val syncStatus: String = SyncStatus.PENDING.name,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val storeId: String = DEFAULT_STORE_ID,
    val targetType: String,
    val targetId: String,
    val targetName: String,
    val movementType: String,
    val quantityDeltaBase: Double,
    val balanceAfterBase: Double,
    val unitCode: String,
    val unitCostAtTime: Double = 0.0,
    val note: String = "",
    val referenceMenuId: String? = null,
    val syncStatus: String = SyncStatus.PENDING.name,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recommended_items")
data class RecommendedItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val description: String,
    val priceHint: String = "",
    val affiliateTag: String = "",
    val externalUrl: String,
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pdpa_consents")
data class PdpaConsentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val policyVersion: String,
    val strictlyNecessary: Boolean = true,
    val cloudBackupConsent: Boolean = false,
    val diagnosticsConsent: Boolean = false,
    val actionType: String = "custom",
    val consentedAt: Long = System.currentTimeMillis()
)
