package com.example

import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.engine.DashboardMetricsCalculator
import com.example.domain.engine.ExpenseMetricRecord
import com.example.domain.engine.OrderMetricRecord
import com.example.domain.model.AppLanguage
import com.example.domain.model.MeasureUnit
import com.example.domain.model.ModuleStatus
import com.example.domain.model.RecipeItemType
import com.example.domain.model.ShopModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardMetricsCalculatorTest {

    @Test
    fun emptyTransactionsReturnStrictZeroesWithoutMockData() {
        val ing = IngredientEntity(
            id = "ing1",
            userId = "u1",
            name = "Coffee",
            category = "Drink",
            buyPrice = 500.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG.code,
            yieldPercent = 100.0,
            costPerBaseUnit = 0.5
        )
        val menu = MenuEntity(
            id = "menu1",
            userId = "u1",
            name = "Latte",
            category = "Drink",
            sellingPrice = 80.0,
            deliveryPrice = 110.0,
            overheadPercent = 0.0,
            targetFoodCostPercent = 35.0
        )
        val items = listOf(
            RecipeItemEntity(
                id = "ri1",
                userId = "u1",
                menuId = menu.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ing.id,
                useQty = 20.0, // 10 THB
                useUnit = MeasureUnit.G.code
            )
        )
        val analysis = CostCalculationEngine.analyzeMenu(
            menu = menu,
            items = items,
            ingredientsById = mapOf(ing.id to ing),
            menusById = mapOf(menu.id to menu),
            allItemsByMenuId = mapOf(menu.id to items)
        )

        val metrics = DashboardMetricsCalculator.calculate(
            menus = listOf(menu),
            ingredients = listOf(ing),
            analysesByMenuId = mapOf(menu.id to analysis)
        )

        // Zero mock sales/expenses
        assertEquals(0.0, metrics.todaySales, 0.001)
        assertEquals(0, metrics.billCount)
        assertEquals(0.0, metrics.averageOrderValue, 0.001)
        assertEquals(0.0, metrics.expensesTotal, 0.001)
        assertTrue(metrics.topSellingProducts.isEmpty())
        assertTrue(metrics.lowStockItems.isEmpty())
        assertFalse(metrics.salesComparison.hasSalesHistory)
        assertNull(metrics.salesComparison.deltaPercent)

        // Real catalog recipe metrics computed accurately
        assertEquals(1, metrics.regularMenusCount)
        assertEquals(1, metrics.ingredientsCount)
        assertEquals(10.0, metrics.averageMenuUnitCost, 0.001)
        assertEquals(70.0, metrics.averageDineInProfitPerMenu, 0.001)
        assertEquals(1, metrics.topProfitableMenus.size)
    }

    @Test
    fun realOrdersAndExpensesComputeSalesComparisonAndProfit() {
        val metrics = DashboardMetricsCalculator.calculate(
            menus = emptyList(),
            ingredients = emptyList(),
            analysesByMenuId = emptyMap(),
            todayOrders = listOf(
                OrderMetricRecord("o1", totalAmount = 150.0, costAmount = 50.0, createdAt = 1L),
                OrderMetricRecord("o2", totalAmount = 250.0, costAmount = 100.0, createdAt = 2L)
            ),
            yesterdayOrders = listOf(
                OrderMetricRecord("o0", totalAmount = 200.0, costAmount = 80.0, createdAt = 0L)
            ),
            todayExpenses = listOf(
                ExpenseMetricRecord("e1", amount = 75.0, spentAt = 1L)
            )
        )

        assertEquals(400.0, metrics.todaySales, 0.001)
        assertEquals(2, metrics.billCount)
        assertEquals(200.0, metrics.averageOrderValue, 0.001)
        assertEquals(150.0, metrics.totalPosCost, 0.001)
        assertEquals(250.0, metrics.grossProfit, 0.001)
        assertEquals(75.0, metrics.expensesTotal, 0.001)
        assertTrue(metrics.salesComparison.hasSalesHistory)
        assertEquals(100.0, metrics.salesComparison.deltaPercent ?: 0.0, 0.001)
    }

    @Test
    fun allSixteenShopModulesAreDefinedWithHonestPhaseStatuses() {
        assertEquals(16, ShopModule.entries.size)
        val activeIds = ShopModule.entries
            .filter { it.status == ModuleStatus.ACTIVE }
            .map { it.id }
            .toSet()
        assertEquals(16, activeIds.size)
        assertEquals(ShopModule.entries.map { it.id }.toSet(), activeIds)
        ShopModule.entries.forEach { module ->
            assertTrue(module.title(AppLanguage.TH).isNotBlank())
            assertTrue(module.title(AppLanguage.EN).isNotBlank())
            assertTrue(module.capabilities(AppLanguage.TH).isNotEmpty())
            assertTrue(module.capabilities(AppLanguage.EN).isNotEmpty())
        }
    }
}
