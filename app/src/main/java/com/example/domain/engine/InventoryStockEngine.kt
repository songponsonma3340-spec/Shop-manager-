package com.example.domain.engine

import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.domain.model.MeasureUnit
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.RecipeItemType
import java.text.DecimalFormat
import kotlin.math.max

data class IngredientDeductionLine(
    val ingredient: IngredientEntity,
    val unitCode: String,
    val requiredBaseQty: Double,
    val currentBaseQty: Double,
    val resultingBaseQty: Double,
    val shortfallBaseQty: Double
)

data class RecipeDeductionPlan(
    val menuId: String,
    val menuName: String,
    val portions: Double,
    val lines: List<IngredientDeductionLine>
) {
    val hasShortfall: Boolean
        get() = lines.any { it.shortfallBaseQty > 0.0001 }
}

object InventoryStockEngine {

    private val qtyFmt = DecimalFormat("#,##0.##")

    fun effectiveProductUnitCost(
        product: ProductEntity,
        analysesByMenuId: Map<String, MenuCostAnalysis>
    ): Double {
        val linkedCost = product.linkedMenuId?.let { analysesByMenuId[it]?.totalCost }
        return (linkedCost ?: product.costPrice).coerceAtLeast(0.0)
    }

    fun calculateIngredientStockValue(ingredient: IngredientEntity): Double {
        if (ingredient.isDeleted) return 0.0
        return ingredient.stockBaseQty.coerceAtLeast(0.0) *
            ingredient.costPerBaseUnit.coerceAtLeast(0.0)
    }

    fun calculateProductStockValue(
        product: ProductEntity,
        analysesByMenuId: Map<String, MenuCostAnalysis>
    ): Double {
        if (product.isDeleted || !product.trackStock) return 0.0
        return product.currentStock.coerceAtLeast(0.0) *
            effectiveProductUnitCost(product, analysesByMenuId)
    }

    fun calculateTotalInventoryValue(
        ingredients: List<IngredientEntity>,
        products: List<ProductEntity>,
        analysesByMenuId: Map<String, MenuCostAnalysis>
    ): Double {
        val ingTotal = ingredients.asSequence()
            .filter { !it.isDeleted }
            .sumOf { calculateIngredientStockValue(it) }
        val prodTotal = products.asSequence()
            .filter { !it.isDeleted }
            .sumOf { calculateProductStockValue(it, analysesByMenuId) }
        return ingTotal + prodTotal
    }

    fun isIngredientLowStock(ingredient: IngredientEntity): Boolean {
        return !ingredient.isDeleted &&
            ingredient.minStockBaseQty > 0.0 &&
            ingredient.stockBaseQty <= ingredient.minStockBaseQty
    }

    fun isProductLowStock(product: ProductEntity): Boolean {
        return !product.isDeleted &&
            product.trackStock &&
            product.minStockThreshold > 0.0 &&
            product.currentStock <= product.minStockThreshold
    }

    fun collectLowStockAlerts(
        ingredients: List<IngredientEntity>,
        products: List<ProductEntity>
    ): List<LowStockMetric> {
        val ingAlerts = ingredients
            .filter { isIngredientLowStock(it) }
            .map { ing ->
                val baseUnit = MeasureUnit.fromCode(ing.buyUnit).baseCode
                LowStockMetric(
                    itemId = ing.id,
                    name = ing.name,
                    currentQty = ing.stockBaseQty.coerceAtLeast(0.0),
                    minThreshold = ing.minStockBaseQty,
                    unit = baseUnit
                )
            }

        val productAlerts = products
            .filter { isProductLowStock(it) }
            .map { prod ->
                LowStockMetric(
                    itemId = prod.id,
                    name = prod.name,
                    currentQty = prod.currentStock.coerceAtLeast(0.0),
                    minThreshold = prod.minStockThreshold,
                    unit = prod.stockUnit.ifBlank { "ชิ้น" }
                )
            }

        return (ingAlerts + productAlerts)
            .sortedBy { it.currentQty - it.minThreshold }
    }

    fun convertToIngredientBaseQty(
        qty: Double,
        inputUnit: MeasureUnit,
        ingredientBuyUnit: MeasureUnit
    ): Double {
        if (qty <= 0.0) return 0.0
        return CostCalculationEngine.convertUsageToTargetBase(qty, inputUnit, ingredientBuyUnit)
    }

    fun formatIngredientStockDisplay(
        baseQty: Double,
        buyUnitCode: String
    ): String {
        val safeQty = max(0.0, baseQty)
        val unit = MeasureUnit.fromCode(buyUnitCode)
        return when (unit.baseCode) {
            "g" -> if (safeQty >= 1000.0) {
                "${qtyFmt.format(safeQty / 1000.0)} kg (${qtyFmt.format(safeQty)} g)"
            } else {
                "${qtyFmt.format(safeQty)} g"
            }
            "ml" -> if (safeQty >= 1000.0) {
                "${qtyFmt.format(safeQty / 1000.0)} L (${qtyFmt.format(safeQty)} ml)"
            } else {
                "${qtyFmt.format(safeQty)} ml"
            }
            else -> "${qtyFmt.format(safeQty)} ${unit.baseCode}"
        }
    }

    /**
     * Builds an aggregated ingredient stock deduction plan for producing [portions] of [menu],
     * recursively expanding nested [RecipeItemType.SUB_RECIPE] items with cycle protection.
     */
    fun buildRecipeDeductionPlan(
        menu: MenuEntity,
        portions: Double,
        ingredientsById: Map<String, IngredientEntity>,
        menusById: Map<String, MenuEntity>,
        allItemsByMenuId: Map<String, List<RecipeItemEntity>>
    ): RecipeDeductionPlan {
        val safePortions = portions.coerceAtLeast(0.0)
        val accumulatedByIngredientId = linkedMapOf<String, Double>()

        if (safePortions > 0.0 && !menu.isDeleted) {
            accumulateMenuIngredients(
                menu = menu,
                multiplier = safePortions,
                ingredientsById = ingredientsById,
                menusById = menusById,
                allItemsByMenuId = allItemsByMenuId,
                visitedSubRecipes = setOf(menu.id),
                accumulated = accumulatedByIngredientId
            )
        }

        val lines = accumulatedByIngredientId.mapNotNull { (ingId, reqBaseQty) ->
            val ing = ingredientsById[ingId]?.takeIf { !it.isDeleted } ?: return@mapNotNull null
            val currentBase = ing.stockBaseQty.coerceAtLeast(0.0)
            val resultingBase = (currentBase - reqBaseQty).coerceAtLeast(0.0)
            val shortfallBase = (reqBaseQty - currentBase).coerceAtLeast(0.0)
            val baseCode = MeasureUnit.fromCode(ing.buyUnit).baseCode
            IngredientDeductionLine(
                ingredient = ing,
                unitCode = baseCode,
                requiredBaseQty = reqBaseQty,
                currentBaseQty = currentBase,
                resultingBaseQty = resultingBase,
                shortfallBaseQty = shortfallBase
            )
        }

        return RecipeDeductionPlan(
            menuId = menu.id,
            menuName = menu.name,
            portions = safePortions,
            lines = lines
        )
    }

    private fun accumulateMenuIngredients(
        menu: MenuEntity,
        multiplier: Double,
        ingredientsById: Map<String, IngredientEntity>,
        menusById: Map<String, MenuEntity>,
        allItemsByMenuId: Map<String, List<RecipeItemEntity>>,
        visitedSubRecipes: Set<String>,
        accumulated: MutableMap<String, Double>
    ) {
        val items = allItemsByMenuId[menu.id].orEmpty().filter { !it.isDeleted }
        for (item in items) {
            val type = RecipeItemType.fromWire(item.itemType)
            val useUnit = MeasureUnit.fromCode(item.useUnit)
            val scaledUseQty = item.useQty.coerceAtLeast(0.0) * multiplier

            when (type) {
                RecipeItemType.INGREDIENT -> {
                    val ing = item.referenceId?.let { ingredientsById[it] }
                    if (ing != null && !ing.isDeleted) {
                        val buyUnit = MeasureUnit.fromCode(ing.buyUnit)
                        val baseQty = CostCalculationEngine.convertUsageToTargetBase(
                            useQty = scaledUseQty,
                            useUnit = useUnit,
                            targetUnit = buyUnit
                        )
                        if (baseQty > 0.0) {
                            accumulated[ing.id] = (accumulated[ing.id] ?: 0.0) + baseQty
                        }
                    }
                }

                RecipeItemType.SUB_RECIPE -> {
                    val subMenu = item.referenceId?.let { menusById[it] }
                    if (subMenu != null && !subMenu.isDeleted && subMenu.id !in visitedSubRecipes) {
                        val subYieldUnit = MeasureUnit.fromCode(subMenu.subRecipeYieldUnit)
                        val subYieldBase = CostCalculationEngine.toBaseQuantity(
                            subMenu.subRecipeYieldQty.coerceAtLeast(0.001),
                            subYieldUnit
                        )
                        val usedBase = CostCalculationEngine.convertUsageToTargetBase(
                            useQty = scaledUseQty,
                            useUnit = useUnit,
                            targetUnit = subYieldUnit
                        )
                        if (subYieldBase > 0.0 && usedBase > 0.0) {
                            val subBatchFactor = usedBase / subYieldBase
                            accumulateMenuIngredients(
                                menu = subMenu,
                                multiplier = subBatchFactor,
                                ingredientsById = ingredientsById,
                                menusById = menusById,
                                allItemsByMenuId = allItemsByMenuId,
                                visitedSubRecipes = visitedSubRecipes + subMenu.id,
                                accumulated = accumulated
                            )
                        }
                    }
                }

                RecipeItemType.PACKAGING -> Unit
            }
        }
    }
}
