package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.entity.DEFAULT_STORE_ID
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val storeName: String = "Shop Manager Store",
    val promptPayId: String = "",
    val activeRole: String = "OWNER",
    val displayName: String = "เจ้าของร้าน",
    val planTier: String = "free",
    val referralCode: String = "",
    val referredBy: String = "",
    val referralCount: Int = 0,
    val bonusProUntil: Long = 0L,
    val defaultGpPercent: Double = 30.0,
    val defaultVatPercent: Double = 7.0,
    val defaultOverheadPercent: Double = 10.0,
    val targetFoodCostPercent: Double = 35.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "storeName" to storeName.take(120).ifBlank { "Shop Manager Store" },
        "promptPayId" to promptPayId.take(30),
        "activeRole" to activeRole.ifBlank { "OWNER" },
        "displayName" to displayName.take(100).ifBlank { "เจ้าของร้าน" },
        "planTier" to planTier.ifBlank { "free" },
        "referralCode" to referralCode.take(24),
        "referredBy" to referredBy.take(24),
        "referralCount" to referralCount.coerceAtLeast(0),
        "bonusProUntil" to bonusProUntil.coerceAtLeast(0L),
        "defaultGpPercent" to defaultGpPercent.coerceIn(0.0, 95.0),
        "defaultVatPercent" to defaultVatPercent.coerceIn(0.0, 100.0),
        "defaultOverheadPercent" to defaultOverheadPercent.coerceIn(0.0, 200.0),
        "targetFoodCostPercent" to targetFoodCostPercent.coerceIn(5.0, 95.0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "storeName" to storeName.take(120).ifBlank { "Shop Manager Store" },
        "promptPayId" to promptPayId.take(30),
        "activeRole" to activeRole.ifBlank { "OWNER" },
        "displayName" to displayName.take(100).ifBlank { "เจ้าของร้าน" },
        "referralCode" to referralCode.take(24),
        "referredBy" to referredBy.take(24),
        "referralCount" to referralCount.coerceAtLeast(0),
        "bonusProUntil" to bonusProUntil.coerceAtLeast(0L),
        "defaultGpPercent" to defaultGpPercent.coerceIn(0.0, 95.0),
        "defaultVatPercent" to defaultVatPercent.coerceIn(0.0, 100.0),
        "defaultOverheadPercent" to defaultOverheadPercent.coerceIn(0.0, 200.0),
        "targetFoodCostPercent" to targetFoodCostPercent.coerceIn(5.0, 95.0),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreIngredient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val name: String = "",
    val category: String = "วัตถุดิบทั่วไป",
    val buyPrice: Double = 0.0,
    val buyQty: Double = 1.0,
    val buyUnit: String = "g",
    val yieldPercent: Double = 100.0,
    val costPerBaseUnit: Double = 0.0,
    val stockBaseQty: Double = 0.0,
    val minStockBaseQty: Double = 0.0,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "name" to name.take(120).ifBlank { "วัตถุดิบ" },
        "category" to category.take(80).ifBlank { "วัตถุดิบทั่วไป" },
        "buyPrice" to buyPrice.coerceIn(0.0, 10_000_000.0),
        "buyQty" to buyQty.coerceIn(0.001, 1_000_000.0),
        "buyUnit" to buyUnit.take(30).ifBlank { "g" },
        "yieldPercent" to yieldPercent.coerceIn(1.0, 100.0),
        "costPerBaseUnit" to costPerBaseUnit.coerceAtLeast(0.0),
        "stockBaseQty" to stockBaseQty.coerceIn(0.0, 100_000_000.0),
        "minStockBaseQty" to minStockBaseQty.coerceIn(0.0, 100_000_000.0),
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "name" to name.take(120).ifBlank { "วัตถุดิบ" },
        "category" to category.take(80).ifBlank { "วัตถุดิบทั่วไป" },
        "buyPrice" to buyPrice.coerceIn(0.0, 10_000_000.0),
        "buyQty" to buyQty.coerceIn(0.001, 1_000_000.0),
        "buyUnit" to buyUnit.take(30).ifBlank { "g" },
        "yieldPercent" to yieldPercent.coerceIn(1.0, 100.0),
        "costPerBaseUnit" to costPerBaseUnit.coerceAtLeast(0.0),
        "stockBaseQty" to stockBaseQty.coerceIn(0.0, 100_000_000.0),
        "minStockBaseQty" to minStockBaseQty.coerceIn(0.0, 100_000_000.0),
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreMenu(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val name: String = "",
    val category: String = "เมนูหลัก",
    val sellingPrice: Double = 0.0,
    val deliveryPrice: Double = 0.0,
    val gpPercent: Double = 30.0,
    val vatPercent: Double = 7.0,
    val overheadPercent: Double = 10.0,
    val targetFoodCostPercent: Double = 35.0,
    val subRecipe: Boolean = false,
    val subRecipeYieldQty: Double = 1.0,
    val subRecipeYieldUnit: String = "g",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "name" to name.take(120).ifBlank { "เมนูใหม่" },
        "category" to category.take(80).ifBlank { "เมนูหลัก" },
        "sellingPrice" to sellingPrice.coerceIn(0.0, 10_000_000.0),
        "deliveryPrice" to deliveryPrice.coerceIn(0.0, 10_000_000.0),
        "gpPercent" to gpPercent.coerceIn(0.0, 95.0),
        "vatPercent" to vatPercent.coerceIn(0.0, 100.0),
        "overheadPercent" to overheadPercent.coerceIn(0.0, 200.0),
        "targetFoodCostPercent" to targetFoodCostPercent.coerceIn(5.0, 95.0),
        "subRecipe" to subRecipe,
        "subRecipeYieldQty" to subRecipeYieldQty.coerceIn(0.001, 1_000_000.0),
        "subRecipeYieldUnit" to subRecipeYieldUnit.take(30).ifBlank { "g" },
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "name" to name.take(120).ifBlank { "เมนูใหม่" },
        "category" to category.take(80).ifBlank { "เมนูหลัก" },
        "sellingPrice" to sellingPrice.coerceIn(0.0, 10_000_000.0),
        "deliveryPrice" to deliveryPrice.coerceIn(0.0, 10_000_000.0),
        "gpPercent" to gpPercent.coerceIn(0.0, 95.0),
        "vatPercent" to vatPercent.coerceIn(0.0, 100.0),
        "overheadPercent" to overheadPercent.coerceIn(0.0, 200.0),
        "targetFoodCostPercent" to targetFoodCostPercent.coerceIn(5.0, 95.0),
        "subRecipe" to subRecipe,
        "subRecipeYieldQty" to subRecipeYieldQty.coerceIn(0.001, 1_000_000.0),
        "subRecipeYieldUnit" to subRecipeYieldUnit.take(30).ifBlank { "g" },
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreRecipeItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val menuId: String = "",
    val itemType: String = "ingredient",
    val referenceId: String? = null,
    val customName: String = "",
    val unitCost: Double = 0.0,
    val useQty: Double = 1.0,
    val useUnit: String = "g",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "menuId" to menuId,
        "itemType" to itemType,
        "referenceId" to referenceId?.takeIf { it.isNotBlank() },
        "customName" to customName.take(120),
        "unitCost" to unitCost.coerceIn(0.0, 10_000_000.0),
        "useQty" to useQty.coerceIn(0.001, 1_000_000.0),
        "useUnit" to useUnit.take(30).ifBlank { "g" },
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    fun toUpdateMap(): Map<String, Any> = mapOf(
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "menuId" to menuId,
        "itemType" to itemType,
        "referenceId" to referenceId?.takeIf { it.isNotBlank() },
        "customName" to customName.take(120),
        "unitCost" to unitCost.coerceIn(0.0, 10_000_000.0),
        "useQty" to useQty.coerceIn(0.001, 1_000_000.0),
        "useUnit" to useUnit.take(30).ifBlank { "g" },
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class FirestorePriceHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val ingredientId: String = "",
    val ingredientName: String = "",
    val oldPrice: Double = 0.0,
    val newPrice: Double = 0.0,
    @ServerTimestamp val changedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "ingredientId" to ingredientId,
        "ingredientName" to ingredientName.take(120).ifBlank { "วัตถุดิบ" },
        "oldPrice" to oldPrice.coerceIn(0.0, 10_000_000.0),
        "newPrice" to newPrice.coerceIn(0.0, 10_000_000.0),
        "changedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreProduct(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val sku: String = "",
    val barcode: String = "",
    val name: String = "",
    val category: String = "สินค้าทั่วไป",
    val linkedMenuId: String? = null,
    val sellingPrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val stockUnit: String = "ชิ้น",
    val currentStock: Double = 0.0,
    val minStockThreshold: Double = 0.0,
    val trackStock: Boolean = true,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "sku" to sku.take(64),
        "barcode" to barcode.take(64),
        "name" to name.take(120).ifBlank { "สินค้า" },
        "category" to category.take(80).ifBlank { "สินค้าทั่วไป" },
        "linkedMenuId" to linkedMenuId?.takeIf { it.isNotBlank() },
        "sellingPrice" to sellingPrice.coerceIn(0.0, 10_000_000.0),
        "costPrice" to costPrice.coerceIn(0.0, 10_000_000.0),
        "stockUnit" to stockUnit.take(30).ifBlank { "ชิ้น" },
        "currentStock" to currentStock.coerceIn(0.0, 100_000_000.0),
        "minStockThreshold" to minStockThreshold.coerceIn(0.0, 100_000_000.0),
        "trackStock" to trackStock,
        "deleted" to deleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    fun toUpdateMap(): Map<String, Any?> = mapOf(
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "sku" to sku.take(64),
        "barcode" to barcode.take(64),
        "name" to name.take(120).ifBlank { "สินค้า" },
        "category" to category.take(80).ifBlank { "สินค้าทั่วไป" },
        "linkedMenuId" to linkedMenuId?.takeIf { it.isNotBlank() },
        "sellingPrice" to sellingPrice.coerceIn(0.0, 10_000_000.0),
        "costPrice" to costPrice.coerceIn(0.0, 10_000_000.0),
        "stockUnit" to stockUnit.take(30).ifBlank { "ชิ้น" },
        "currentStock" to currentStock.coerceIn(0.0, 100_000_000.0),
        "minStockThreshold" to minStockThreshold.coerceIn(0.0, 100_000_000.0),
        "trackStock" to trackStock,
        "deleted" to deleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreStockMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = DEFAULT_STORE_ID,
    val targetType: String = "ingredient",
    val targetId: String = "",
    val targetName: String = "",
    val movementType: String = "adjustment",
    val quantityDeltaBase: Double = 0.0,
    val balanceAfterBase: Double = 0.0,
    val unitCode: String = "g",
    val unitCostAtTime: Double = 0.0,
    val note: String = "",
    val referenceMenuId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeId" to storeId.ifBlank { DEFAULT_STORE_ID },
        "targetType" to targetType,
        "targetId" to targetId,
        "targetName" to targetName.take(120).ifBlank { "สต็อก" },
        "movementType" to movementType,
        "quantityDeltaBase" to quantityDeltaBase.coerceIn(-100_000_000.0, 100_000_000.0),
        "balanceAfterBase" to balanceAfterBase.coerceIn(0.0, 100_000_000.0),
        "unitCode" to unitCode.take(30).ifBlank { "g" },
        "unitCostAtTime" to unitCostAtTime.coerceIn(0.0, 10_000_000.0),
        "note" to note.take(240),
        "referenceMenuId" to referenceMenuId?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}
