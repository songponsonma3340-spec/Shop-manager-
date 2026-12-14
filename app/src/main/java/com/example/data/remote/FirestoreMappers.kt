package com.example.data.remote

import com.example.data.local.entity.DEFAULT_STORE_ID
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.SyncStatus

internal fun UserProfileEntity.toFirestore() = FirestoreUserProfile(
    id = id,
    userId = id,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    storeName = storeName.ifBlank { "Shop Manager Store" },
    promptPayId = promptPayId,
    activeRole = activeRole.ifBlank { "OWNER" },
    displayName = displayName,
    planTier = planTier,
    referralCode = referralCode,
    referredBy = referredBy,
    referralCount = referralCount,
    bonusProUntil = bonusProUntil,
    defaultGpPercent = defaultGpPercent,
    defaultVatPercent = defaultVatPercent,
    defaultOverheadPercent = defaultOverheadPercent,
    targetFoodCostPercent = targetFoodCostPercent
)

internal fun IngredientEntity.toFirestore() = FirestoreIngredient(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    name = name,
    category = category,
    buyPrice = buyPrice,
    buyQty = buyQty,
    buyUnit = buyUnit,
    yieldPercent = yieldPercent,
    costPerBaseUnit = costPerBaseUnit,
    stockBaseQty = stockBaseQty,
    minStockBaseQty = minStockBaseQty,
    deleted = isDeleted
)

internal fun FirestoreIngredient.toEntity() = IngredientEntity(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    name = name,
    category = category,
    buyPrice = buyPrice,
    buyQty = buyQty,
    buyUnit = buyUnit,
    yieldPercent = yieldPercent,
    costPerBaseUnit = costPerBaseUnit,
    stockBaseQty = stockBaseQty.coerceAtLeast(0.0),
    minStockBaseQty = minStockBaseQty.coerceAtLeast(0.0),
    syncStatus = SyncStatus.SYNCED.name,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    isDeleted = deleted
)

internal fun MenuEntity.toFirestore() = FirestoreMenu(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    name = name,
    category = category,
    sellingPrice = sellingPrice,
    deliveryPrice = deliveryPrice,
    gpPercent = gpPercent,
    vatPercent = vatPercent,
    overheadPercent = overheadPercent,
    targetFoodCostPercent = targetFoodCostPercent,
    subRecipe = isSubRecipe,
    subRecipeYieldQty = subRecipeYieldQty,
    subRecipeYieldUnit = subRecipeYieldUnit,
    deleted = isDeleted
)

internal fun FirestoreMenu.toEntity() = MenuEntity(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    name = name,
    category = category,
    sellingPrice = sellingPrice,
    deliveryPrice = deliveryPrice,
    gpPercent = gpPercent,
    vatPercent = vatPercent,
    overheadPercent = overheadPercent,
    targetFoodCostPercent = targetFoodCostPercent,
    isSubRecipe = subRecipe,
    subRecipeYieldQty = subRecipeYieldQty,
    subRecipeYieldUnit = subRecipeYieldUnit,
    syncStatus = SyncStatus.SYNCED.name,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    isDeleted = deleted
)

internal fun RecipeItemEntity.toFirestore() = FirestoreRecipeItem(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    menuId = menuId,
    itemType = itemType,
    referenceId = referenceId,
    customName = customName,
    unitCost = unitCost,
    useQty = useQty,
    useUnit = useUnit,
    deleted = isDeleted
)

internal fun FirestoreRecipeItem.toEntity() = RecipeItemEntity(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    menuId = menuId,
    itemType = itemType,
    referenceId = referenceId,
    customName = customName,
    unitCost = unitCost,
    useQty = useQty,
    useUnit = useUnit,
    syncStatus = SyncStatus.SYNCED.name,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    isDeleted = deleted
)

internal fun PriceHistoryEntity.toFirestore() = FirestorePriceHistory(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    ingredientId = ingredientId,
    ingredientName = ingredientName,
    oldPrice = oldPrice,
    newPrice = newPrice
)

internal fun FirestorePriceHistory.toEntity() = PriceHistoryEntity(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    ingredientId = ingredientId,
    ingredientName = ingredientName,
    oldPrice = oldPrice,
    newPrice = newPrice,
    changedAt = changedAt?.toDate()?.time ?: System.currentTimeMillis()
)

internal fun ProductEntity.toFirestore() = FirestoreProduct(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    sku = sku,
    barcode = barcode,
    name = name,
    category = category,
    linkedMenuId = linkedMenuId,
    sellingPrice = sellingPrice,
    costPrice = costPrice,
    stockUnit = stockUnit,
    currentStock = currentStock,
    minStockThreshold = minStockThreshold,
    trackStock = trackStock,
    deleted = isDeleted
)

internal fun FirestoreProduct.toEntity() = ProductEntity(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    sku = sku,
    barcode = barcode,
    name = name,
    category = category,
    linkedMenuId = linkedMenuId,
    sellingPrice = sellingPrice,
    costPrice = costPrice,
    stockUnit = stockUnit.ifBlank { "ชิ้น" },
    currentStock = currentStock.coerceAtLeast(0.0),
    minStockThreshold = minStockThreshold.coerceAtLeast(0.0),
    trackStock = trackStock,
    syncStatus = SyncStatus.SYNCED.name,
    updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    isDeleted = deleted
)

internal fun StockMovementEntity.toFirestore() = FirestoreStockMovement(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    targetType = targetType,
    targetId = targetId,
    targetName = targetName,
    movementType = movementType,
    quantityDeltaBase = quantityDeltaBase,
    balanceAfterBase = balanceAfterBase,
    unitCode = unitCode,
    unitCostAtTime = unitCostAtTime,
    note = note,
    referenceMenuId = referenceMenuId
)

internal fun FirestoreStockMovement.toEntity() = StockMovementEntity(
    id = id,
    userId = userId,
    storeId = storeId.ifBlank { DEFAULT_STORE_ID },
    targetType = targetType,
    targetId = targetId,
    targetName = targetName,
    movementType = movementType,
    quantityDeltaBase = quantityDeltaBase,
    balanceAfterBase = balanceAfterBase,
    unitCode = unitCode,
    unitCostAtTime = unitCostAtTime,
    note = note,
    referenceMenuId = referenceMenuId,
    syncStatus = SyncStatus.SYNCED.name,
    createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
)
