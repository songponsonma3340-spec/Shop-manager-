package com.example.domain.model

data class RecipeItemBreakdown(
    val itemId: String,
    val name: String,
    val itemType: RecipeItemType,
    val referenceId: String?,
    val useQty: Double,
    val useUnit: String,
    val scaledQty: Double,
    val baseCost: Double,
    val scaledCost: Double,
    val sharePercent: Double
)

data class MenuCostAnalysis(
    val menuId: String,
    val ingredientCost: Double,
    val subRecipeCost: Double,
    val packagingCost: Double,
    val directCost: Double,
    val overheadCost: Double,
    val totalCost: Double,
    val scaledTotalCost: Double,
    val batchMultiplier: Double,
    val sellingPrice: Double,
    val foodCostPercent: Double,
    val dineInProfit: Double,
    val dineInMarginPercent: Double,
    val recommendedDineInPrice: Double,
    val deliveryPrice: Double,
    val gpPercent: Double,
    val vatPercent: Double,
    val deliveryEffectiveFeePercent: Double,
    val deliveryNetReceived: Double,
    val deliveryProfit: Double,
    val deliveryMarginPercent: Double,
    val recommendedDeliveryPrice: Double,
    val profitHealth: ProfitHealth,
    val subRecipeCostPerBaseUnit: Double,
    val itemBreakdowns: List<RecipeItemBreakdown>
)

data class PriceImpactSummary(
    val ingredientId: String,
    val ingredientName: String,
    val oldPrice: Double,
    val newPrice: Double,
    val affectedMenuNames: List<String>
)
