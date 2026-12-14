package com.example

import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.engine.DashboardMetricsCalculator
import com.example.domain.engine.InventoryStockEngine
import com.example.domain.model.MeasureUnit
import com.example.domain.model.RecipeItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InventoryStockEngineTest {

    @Test
    fun calculatesValuationAndLowStockAlertsForIngredientsAndProducts() {
        val beans = IngredientEntity(
            id = "ing_beans",
            userId = "u1",
            name = "Coffee Beans",
            category = "Coffee",
            buyPrice = 500.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG.code,
            yieldPercent = 100.0,
            costPerBaseUnit = 0.5, // 0.5 THB / g
            stockBaseQty = 200.0,
            minStockBaseQty = 300.0 // low stock
        )
        val milk = IngredientEntity(
            id = "ing_milk",
            userId = "u1",
            name = "Fresh Milk",
            category = "Dairy",
            buyPrice = 100.0,
            buyQty = 2.0,
            buyUnit = MeasureUnit.LITER.code,
            yieldPercent = 100.0,
            costPerBaseUnit = 0.05, // 0.05 THB / ml
            stockBaseQty = 2000.0,
            minStockBaseQty = 500.0 // healthy
        )
        val water = ProductEntity(
            id = "prod_water",
            userId = "u1",
            sku = "DRK-01",
            barcode = "88500001",
            name = "Mineral Water",
            category = "Beverage",
            linkedMenuId = null,
            sellingPrice = 20.0,
            costPrice = 6.0,
            stockUnit = "ขวด",
            currentStock = 4.0,
            minStockThreshold = 10.0, // low stock
            trackStock = true
        )

        // Beans: 200 * 0.5 = 100 THB; Milk: 2000 * 0.05 = 100 THB; Water: 4 * 6 = 24 THB -> Total = 224 THB
        val totalVal = InventoryStockEngine.calculateTotalInventoryValue(
            ingredients = listOf(beans, milk),
            products = listOf(water),
            analysesByMenuId = emptyMap()
        )
        assertEquals(224.0, totalVal, 0.001)

        val alerts = InventoryStockEngine.collectLowStockAlerts(
            ingredients = listOf(beans, milk),
            products = listOf(water)
        )
        assertEquals(2, alerts.size)
        assertEquals(setOf("ing_beans", "prod_water"), alerts.map { it.itemId }.toSet())

        val metrics = DashboardMetricsCalculator.calculate(
            menus = emptyList(),
            ingredients = listOf(beans, milk),
            analysesByMenuId = emptyMap(),
            products = listOf(water)
        )
        assertEquals(1, metrics.productsCount)
        assertEquals(224.0, metrics.totalInventoryValue, 0.001)
        assertEquals(2, metrics.lowStockItems.size)
    }

    @Test
    fun convertsStockUnitsAndDeductsNestedSubRecipeIngredientsAccurately() {
        val sugar = IngredientEntity(
            id = "ing_sugar",
            userId = "u1",
            name = "Sugar",
            category = "Dry",
            buyPrice = 30.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG.code,
            yieldPercent = 100.0,
            costPerBaseUnit = 0.03,
            stockBaseQty = 1000.0,
            minStockBaseQty = 200.0
        )
        val tea = IngredientEntity(
            id = "ing_tea",
            userId = "u1",
            name = "Matcha",
            category = "Tea",
            buyPrice = 600.0,
            buyQty = 100.0,
            buyUnit = MeasureUnit.G.code,
            yieldPercent = 100.0,
            costPerBaseUnit = 6.0,
            stockBaseQty = 50.0,
            minStockBaseQty = 10.0
        )

        // Sub-recipe: Syrup yields 500 ml and uses 300 g sugar
        val syrupMenu = MenuEntity(
            id = "sub_syrup",
            userId = "u1",
            name = "Simple Syrup",
            category = "Sub",
            sellingPrice = 0.0,
            deliveryPrice = 0.0,
            isSubRecipe = true,
            subRecipeYieldQty = 500.0,
            subRecipeYieldUnit = MeasureUnit.ML.code
        )
        val mainMenu = MenuEntity(
            id = "menu_matcha",
            userId = "u1",
            name = "Matcha Latte",
            category = "Drink",
            sellingPrice = 90.0,
            deliveryPrice = 125.0,
            isSubRecipe = false
        )

        val itemsByMenu = mapOf(
            syrupMenu.id to listOf(
                RecipeItemEntity(
                    id = "ri_syrup_sugar",
                    userId = "u1",
                    menuId = syrupMenu.id,
                    itemType = RecipeItemType.INGREDIENT.wireValue,
                    referenceId = sugar.id,
                    useQty = 300.0,
                    useUnit = MeasureUnit.G.code
                )
            ),
            mainMenu.id to listOf(
                RecipeItemEntity(
                    id = "ri_main_tea",
                    userId = "u1",
                    menuId = mainMenu.id,
                    itemType = RecipeItemType.INGREDIENT.wireValue,
                    referenceId = tea.id,
                    useQty = 5.0,
                    useUnit = MeasureUnit.G.code
                ),
                RecipeItemEntity(
                    id = "ri_main_syrup",
                    userId = "u1",
                    menuId = mainMenu.id,
                    itemType = RecipeItemType.SUB_RECIPE.wireValue,
                    referenceId = syrupMenu.id,
                    useQty = 25.0, // 25 ml of 500 ml yield -> 0.05 batch -> 0.05 * 300g = 15g sugar/cup
                    useUnit = MeasureUnit.ML.code
                )
            )
        )

        // 10 cups -> 50g matcha, 150g sugar
        val plan = InventoryStockEngine.buildRecipeDeductionPlan(
            menu = mainMenu,
            portions = 10.0,
            ingredientsById = mapOf(sugar.id to sugar, tea.id to tea),
            menusById = mapOf(syrupMenu.id to syrupMenu, mainMenu.id to mainMenu),
            allItemsByMenuId = itemsByMenu
        )

        assertFalse(plan.hasShortfall)
        val teaLine = plan.lines.first { it.ingredient.id == tea.id }
        val sugarLine = plan.lines.first { it.ingredient.id == sugar.id }
        assertEquals(50.0, teaLine.requiredBaseQty, 0.001)
        assertEquals(0.0, teaLine.resultingBaseQty, 0.001)
        assertEquals(150.0, sugarLine.requiredBaseQty, 0.001)
        assertEquals(850.0, sugarLine.resultingBaseQty, 0.001)

        // Unit conversion check: 1.5 kg -> 1500 g
        val gramsAdded = InventoryStockEngine.convertToIngredientBaseQty(
            qty = 1.5,
            inputUnit = MeasureUnit.KG,
            ingredientBuyUnit = MeasureUnit.G
        )
        assertEquals(1500.0, gramsAdded, 0.001)

        // Verify recipe cost engine remains completely intact
        val analysis = CostCalculationEngine.analyzeMenu(
            menu = mainMenu,
            items = itemsByMenu[mainMenu.id].orEmpty(),
            ingredientsById = mapOf(sugar.id to sugar, tea.id to tea),
            menusById = mapOf(syrupMenu.id to syrupMenu, mainMenu.id to mainMenu),
            allItemsByMenuId = itemsByMenu
        )
        assertTrue(analysis.totalCost > 0.0)
    }
}
