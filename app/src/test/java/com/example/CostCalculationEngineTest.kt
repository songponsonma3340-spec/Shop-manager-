package com.example

import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.model.MeasureUnit
import com.example.domain.model.ProfitHealth
import com.example.domain.model.RecipeItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CostCalculationEngineTest {

    @Test
    fun yieldPercentAndUnitConversionCalculateAccurately() {
        // Buy 1 kg at 130 THB with 65% yield -> usable = 650g -> 0.20 THB/g
        val costPerGram = CostCalculationEngine.calculateCostPerBaseUnit(
            buyPrice = 130.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG,
            yieldPercent = 65.0
        )
        assertEquals(0.20, costPerGram, 0.0001)

        // 2 tbsp = 30 ml/g
        val converted = CostCalculationEngine.convertUsageToTargetBase(
            useQty = 2.0,
            useUnit = MeasureUnit.TBSP,
            targetUnit = MeasureUnit.KG
        )
        assertEquals(30.0, converted, 0.0001)
    }

    @Test
    fun subRecipeOverheadAndDeliveryGpMatchDineInProfit() {
        val sauceIng = IngredientEntity(
            id = "ing1",
            userId = "u1",
            name = "Soy Sauce",
            category = "Sauce",
            buyPrice = 100.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.LITER.code,
            yieldPercent = 100.0,
            costPerBaseUnit = 0.1
        )
        val subRecipe = MenuEntity(
            id = "sub1",
            userId = "u1",
            name = "House Sauce",
            category = "Sub",
            sellingPrice = 0.0,
            deliveryPrice = 0.0,
            overheadPercent = 0.0,
            isSubRecipe = true,
            subRecipeYieldQty = 500.0,
            subRecipeYieldUnit = MeasureUnit.ML.code
        )
        val mainMenu = MenuEntity(
            id = "menu1",
            userId = "u1",
            name = "Rice Bowl",
            category = "Main",
            sellingPrice = 100.0,
            deliveryPrice = 147.28,
            gpPercent = 30.0,
            vatPercent = 7.0,
            overheadPercent = 10.0,
            targetFoodCostPercent = 35.0,
            isSubRecipe = false
        )

        val items = mapOf(
            subRecipe.id to listOf(
                RecipeItemEntity(
                    id = "ri1",
                    userId = "u1",
                    menuId = subRecipe.id,
                    itemType = RecipeItemType.INGREDIENT.wireValue,
                    referenceId = sauceIng.id,
                    useQty = 500.0,
                    useUnit = MeasureUnit.ML.code
                )
            ),
            mainMenu.id to listOf(
                RecipeItemEntity(
                    id = "ri2",
                    userId = "u1",
                    menuId = mainMenu.id,
                    itemType = RecipeItemType.SUB_RECIPE.wireValue,
                    referenceId = subRecipe.id,
                    useQty = 50.0, // 5 THB
                    useUnit = MeasureUnit.ML.code
                ),
                RecipeItemEntity(
                    id = "ri3",
                    userId = "u1",
                    menuId = mainMenu.id,
                    itemType = RecipeItemType.PACKAGING.wireValue,
                    customName = "Box",
                    unitCost = 5.0,
                    useQty = 1.0,
                    useUnit = MeasureUnit.PIECE.code
                )
            )
        )

        val analysis = CostCalculationEngine.analyzeMenu(
            menu = mainMenu,
            items = items[mainMenu.id].orEmpty(),
            ingredientsById = mapOf(sauceIng.id to sauceIng),
            menusById = mapOf(subRecipe.id to subRecipe, mainMenu.id to mainMenu),
            allItemsByMenuId = items,
            batchMultiplier = 5.0
        )

        // Direct = 5 + 5 = 10, Overhead 10% = 1 -> Total = 11
        assertEquals(11.0, analysis.totalCost, 0.001)
        assertEquals(55.0, analysis.scaledTotalCost, 0.001)
        assertEquals(89.0, analysis.dineInProfit, 0.001)
        assertEquals(ProfitHealth.HEALTHY, analysis.profitHealth)
        // Effective fee = 30% * 1.07 = 32.1% -> recommended delivery price = 100 / (1 - 0.321) = 147.2754
        assertEquals(147.2754, analysis.recommendedDeliveryPrice, 0.01)
        assertTrue(analysis.deliveryProfit >= analysis.dineInProfit - 0.05)
    }
}
