package com.example.domain.engine

import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.domain.model.MeasureUnit
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.ProfitHealth
import com.example.domain.model.RecipeItemBreakdown
import com.example.domain.model.RecipeItemType
import com.example.domain.model.UnitDimension

object CostCalculationEngine {

    /**
     * Converts a quantity in [fromUnit] into the base unit quantity.
     * Note: Kitchen spoons (ช้อนโต๊ะ=15, ช้อนชา=5) map 1:1 between ml and g for practical recipe costing.
     */
    fun toBaseQuantity(qty: Double, fromUnit: MeasureUnit): Double {
        return qty.coerceAtLeast(0.0) * fromUnit.toBaseFactor
    }

    /**
     * Converts [useQty] in [useUnit] to the equivalent base quantity matching [targetUnit].
     */
    fun convertUsageToTargetBase(
        useQty: Double,
        useUnit: MeasureUnit,
        targetUnit: MeasureUnit
    ): Double {
        if (useQty <= 0.0) return 0.0
        if (useUnit == targetUnit) return toBaseQuantity(useQty, useUnit)

        return when (targetUnit.dimension) {
            UnitDimension.MASS -> when (useUnit) {
                MeasureUnit.KG, MeasureUnit.G -> useQty * useUnit.toBaseFactor
                MeasureUnit.TBSP -> useQty * 15.0
                MeasureUnit.TSP -> useQty * 5.0
                MeasureUnit.LITER -> useQty * 1000.0
                MeasureUnit.ML -> useQty
                else -> useQty
            }
            UnitDimension.VOLUME -> when (useUnit) {
                MeasureUnit.LITER, MeasureUnit.ML, MeasureUnit.TBSP, MeasureUnit.TSP ->
                    useQty * useUnit.toBaseFactor
                MeasureUnit.KG -> useQty * 1000.0
                MeasureUnit.G -> useQty
                else -> useQty
            }
            UnitDimension.COUNT -> useQty
        }
    }

    /**
     * Calculates net cost per base unit (e.g. THB/g, THB/ml, THB/ชิ้น) after deducting Yield % loss.
     * Formula: usableBaseQty = (buyQty * unitFactor) * (yieldPercent / 100)
     *          costPerBaseUnit = buyPrice / usableBaseQty
     */
    fun calculateCostPerBaseUnit(
        buyPrice: Double,
        buyQty: Double,
        buyUnit: MeasureUnit,
        yieldPercent: Double
    ): Double {
        val safeQty = buyQty.coerceAtLeast(0.0001)
        val safeYield = yieldPercent.coerceIn(1.0, 100.0)
        val rawBaseQty = toBaseQuantity(safeQty, buyUnit)
        val usableBaseQty = rawBaseQty * (safeYield / 100.0)
        if (usableBaseQty <= 0.0) return 0.0
        return buyPrice.coerceAtLeast(0.0) / usableBaseQty
    }

    /**
     * Calculates cost of a single recipe item line, supporting Ingredients, Sub-Recipes, and Packaging.
     */
    fun calculateItemCost(
        item: RecipeItemEntity,
        ingredientsById: Map<String, IngredientEntity>,
        menusById: Map<String, MenuEntity>,
        allItemsByMenuId: Map<String, List<RecipeItemEntity>>,
        visitedSubRecipes: Set<String> = emptySet()
    ): Pair<String, Double> {
        val itemType = RecipeItemType.fromWire(item.itemType)
        val useUnit = MeasureUnit.fromCode(item.useUnit)

        return when (itemType) {
            RecipeItemType.INGREDIENT -> {
                val ingredient = item.referenceId?.let { ingredientsById[it] }
                if (ingredient == null || ingredient.isDeleted) {
                    val fallbackName = item.customName.ifBlank { "วัตถุดิบ (ลบแล้ว)" }
                    fallbackName to (item.unitCost * item.useQty)
                } else {
                    val buyUnit = MeasureUnit.fromCode(ingredient.buyUnit)
                    val baseQtyUsed = convertUsageToTargetBase(item.useQty, useUnit, buyUnit)
                    val costPerBase = calculateCostPerBaseUnit(
                        buyPrice = ingredient.buyPrice,
                        buyQty = ingredient.buyQty,
                        buyUnit = buyUnit,
                        yieldPercent = ingredient.yieldPercent
                    )
                    ingredient.name to (baseQtyUsed * costPerBase)
                }
            }

            RecipeItemType.SUB_RECIPE -> {
                val subMenu = item.referenceId?.let { menusById[it] }
                if (subMenu == null || subMenu.isDeleted || subMenu.id in visitedSubRecipes) {
                    val fallbackName = item.customName.ifBlank { "สูตรย่อย" }
                    fallbackName to (item.unitCost * item.useQty)
                } else {
                    val subAnalysis = analyzeMenu(
                        menu = subMenu,
                        items = allItemsByMenuId[subMenu.id].orEmpty(),
                        ingredientsById = ingredientsById,
                        menusById = menusById,
                        allItemsByMenuId = allItemsByMenuId,
                        batchMultiplier = 1.0,
                        visitedSubRecipes = visitedSubRecipes + subMenu.id
                    )
                    val subYieldUnit = MeasureUnit.fromCode(subMenu.subRecipeYieldUnit)
                    val baseQtyUsed = convertUsageToTargetBase(item.useQty, useUnit, subYieldUnit)
                    subMenu.name to (baseQtyUsed * subAnalysis.subRecipeCostPerBaseUnit)
                }
            }

            RecipeItemType.PACKAGING -> {
                val name = item.customName.ifBlank { "บรรจุภัณฑ์" }
                name to (item.unitCost.coerceAtLeast(0.0) * item.useQty.coerceAtLeast(0.0))
            }
        }
    }

    /**
     * Full menu cost, smart pricing, and delivery GP + VAT analysis.
     */
    fun analyzeMenu(
        menu: MenuEntity,
        items: List<RecipeItemEntity>,
        ingredientsById: Map<String, IngredientEntity>,
        menusById: Map<String, MenuEntity>,
        allItemsByMenuId: Map<String, List<RecipeItemEntity>>,
        batchMultiplier: Double = 1.0,
        visitedSubRecipes: Set<String> = emptySet()
    ): MenuCostAnalysis {
        val activeItems = items.filter { !it.isDeleted }
        val safeMultiplier = batchMultiplier.coerceAtLeast(0.1)

        var ingredientCost = 0.0
        var subRecipeCost = 0.0
        var packagingCost = 0.0

        val rawBreakdowns = activeItems.map { item ->
            val type = RecipeItemType.fromWire(item.itemType)
            val (resolvedName, lineCost) = calculateItemCost(
                item = item,
                ingredientsById = ingredientsById,
                menusById = menusById,
                allItemsByMenuId = allItemsByMenuId,
                visitedSubRecipes = visitedSubRecipes + menu.id
            )
            when (type) {
                RecipeItemType.INGREDIENT -> ingredientCost += lineCost
                RecipeItemType.SUB_RECIPE -> subRecipeCost += lineCost
                RecipeItemType.PACKAGING -> packagingCost += lineCost
            }
            Triple(item, resolvedName, lineCost)
        }

        val directCost = ingredientCost + subRecipeCost + packagingCost
        val overheadCost = directCost * (menu.overheadPercent.coerceAtLeast(0.0) / 100.0)
        val totalCost = directCost + overheadCost
        val scaledTotalCost = totalCost * safeMultiplier

        val breakdowns = rawBreakdowns.map { (item, resolvedName, baseCost) ->
            val share = if (totalCost > 0.0) (baseCost / totalCost) * 100.0 else 0.0
            RecipeItemBreakdown(
                itemId = item.id,
                name = resolvedName,
                itemType = RecipeItemType.fromWire(item.itemType),
                referenceId = item.referenceId,
                useQty = item.useQty,
                useUnit = item.useUnit,
                scaledQty = item.useQty * safeMultiplier,
                baseCost = baseCost,
                scaledCost = baseCost * safeMultiplier,
                sharePercent = share
            )
        }

        val sellingPrice = menu.sellingPrice.coerceAtLeast(0.0)
        val foodCostPercent = if (sellingPrice > 0.0) (totalCost / sellingPrice) * 100.0 else 0.0
        val dineInProfit = sellingPrice - totalCost
        val dineInMarginPercent = if (sellingPrice > 0.0) (dineInProfit / sellingPrice) * 100.0 else 0.0

        val targetFc = menu.targetFoodCostPercent.coerceIn(5.0, 95.0)
        val recommendedDineInPrice = if (totalCost > 0.0) totalCost / (targetFc / 100.0) else 0.0

        // Delivery GP + VAT Simulator
        // Effective deduction = GP% * (1 + VAT%)
        val gpRate = menu.gpPercent.coerceIn(0.0, 95.0) / 100.0
        val vatMultiplier = 1.0 + (menu.vatPercent.coerceIn(0.0, 100.0) / 100.0)
        val effectiveFeeRate = (gpRate * vatMultiplier).coerceIn(0.0, 0.98)
        val effectiveFeePercent = effectiveFeeRate * 100.0

        val deliveryPrice = menu.deliveryPrice.coerceAtLeast(0.0)
        val deliveryNetReceived = deliveryPrice * (1.0 - effectiveFeeRate)
        val deliveryProfit = deliveryNetReceived - totalCost
        val deliveryMarginPercent = if (deliveryPrice > 0.0) (deliveryProfit / deliveryPrice) * 100.0 else 0.0

        // Recommended delivery price so net received after GP+VAT equals dine-in selling price
        val recommendedDeliveryPrice = if (sellingPrice > 0.0 && (1.0 - effectiveFeeRate) > 0.0) {
            sellingPrice / (1.0 - effectiveFeeRate)
        } else {
            0.0
        }

        val subYieldUnit = MeasureUnit.fromCode(menu.subRecipeYieldUnit)
        val subYieldBaseQty = toBaseQuantity(menu.subRecipeYieldQty.coerceAtLeast(0.001), subYieldUnit)
        val subRecipeCostPerBaseUnit = if (menu.isSubRecipe && subYieldBaseQty > 0.0) {
            totalCost / subYieldBaseQty
        } else {
            0.0
        }

        val profitHealth = when {
            menu.isSubRecipe -> ProfitHealth.HEALTHY
            sellingPrice <= 0.0 || dineInProfit <= 0.0 || foodCostPercent > (targetFc + 10.0) -> ProfitHealth.LOSS
            foodCostPercent > targetFc -> ProfitHealth.TIGHT
            else -> ProfitHealth.HEALTHY
        }

        return MenuCostAnalysis(
            menuId = menu.id,
            ingredientCost = ingredientCost,
            subRecipeCost = subRecipeCost,
            packagingCost = packagingCost,
            directCost = directCost,
            overheadCost = overheadCost,
            totalCost = totalCost,
            scaledTotalCost = scaledTotalCost,
            batchMultiplier = safeMultiplier,
            sellingPrice = sellingPrice,
            foodCostPercent = foodCostPercent,
            dineInProfit = dineInProfit,
            dineInMarginPercent = dineInMarginPercent,
            recommendedDineInPrice = recommendedDineInPrice,
            deliveryPrice = deliveryPrice,
            gpPercent = menu.gpPercent,
            vatPercent = menu.vatPercent,
            deliveryEffectiveFeePercent = effectiveFeePercent,
            deliveryNetReceived = deliveryNetReceived,
            deliveryProfit = deliveryProfit,
            deliveryMarginPercent = deliveryMarginPercent,
            recommendedDeliveryPrice = recommendedDeliveryPrice,
            profitHealth = profitHealth,
            subRecipeCostPerBaseUnit = subRecipeCostPerBaseUnit,
            itemBreakdowns = breakdowns
        )
    }

    /**
     * Finds all menus (directly or indirectly via sub-recipes) affected by an ingredient.
     */
    fun findAffectedMenuNames(
        ingredientId: String,
        menus: List<MenuEntity>,
        allItemsByMenuId: Map<String, List<RecipeItemEntity>>
    ): List<String> {
        val activeMenus = menus.filter { !it.isDeleted }
        val directSubRecipeIds = activeMenus
            .filter { menu ->
                menu.isSubRecipe && allItemsByMenuId[menu.id].orEmpty().any {
                    !it.isDeleted &&
                        RecipeItemType.fromWire(it.itemType) == RecipeItemType.INGREDIENT &&
                        it.referenceId == ingredientId
                }
            }
            .map { it.id }
            .toSet()

        return activeMenus
            .filter { menu ->
                val items = allItemsByMenuId[menu.id].orEmpty().filter { !it.isDeleted }
                items.any { item ->
                    val type = RecipeItemType.fromWire(item.itemType)
                    (type == RecipeItemType.INGREDIENT && item.referenceId == ingredientId) ||
                        (type == RecipeItemType.SUB_RECIPE && item.referenceId in directSubRecipeIds)
                }
            }
            .map { it.name }
            .distinct()
    }
}
