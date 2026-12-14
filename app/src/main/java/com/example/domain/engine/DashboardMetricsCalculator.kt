package com.example.domain.engine

import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.ProductEntity
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.ProfitHealth

/**
 * Future-ready input contracts for Phase 3-5 transactions.
 * In Phase 1 & 2 order/expense lists are empty unless real records exist in Room,
 * guaranteeing Dashboard metrics reflect 100% actual recorded database state.
 */
data class OrderMetricRecord(
    val id: String,
    val totalAmount: Double,
    val costAmount: Double,
    val createdAt: Long
)

data class ExpenseMetricRecord(
    val id: String,
    val amount: Double,
    val spentAt: Long
)

data class ProductSalesMetric(
    val productId: String,
    val name: String,
    val quantitySold: Double,
    val revenue: Double
)

data class LowStockMetric(
    val itemId: String,
    val name: String,
    val currentQty: Double,
    val minThreshold: Double,
    val unit: String
)

data class SalesComparisonMetrics(
    val todaySales: Double,
    val previousDaySales: Double,
    val deltaAmount: Double,
    val deltaPercent: Double?,
    val hasSalesHistory: Boolean
)

data class DashboardMetrics(
    val todaySales: Double,
    val billCount: Int,
    val averageOrderValue: Double,
    val totalPosCost: Double,
    val grossProfit: Double,
    val expensesTotal: Double,
    val topSellingProducts: List<ProductSalesMetric>,
    val topProfitableMenus: List<Pair<MenuEntity, MenuCostAnalysis>>,
    val attentionMenus: List<Pair<MenuEntity, MenuCostAnalysis>>,
    val lowStockItems: List<LowStockMetric>,
    val salesComparison: SalesComparisonMetrics,
    // Live Recipe, Products & Inventory metrics from real Room/Firestore catalog
    val regularMenusCount: Int,
    val subRecipesCount: Int,
    val ingredientsCount: Int,
    val productsCount: Int,
    val totalInventoryValue: Double,
    val healthyMenusCount: Int,
    val attentionMenusCount: Int,
    val totalCatalogRecipeCost: Double,
    val averageMenuUnitCost: Double,
    val averageFoodCostPercent: Double,
    val averageDineInProfitPerMenu: Double
)

object DashboardMetricsCalculator {

    fun calculate(
        menus: List<MenuEntity>,
        ingredients: List<IngredientEntity>,
        analysesByMenuId: Map<String, MenuCostAnalysis>,
        products: List<ProductEntity> = emptyList(),
        todayOrders: List<OrderMetricRecord> = emptyList(),
        yesterdayOrders: List<OrderMetricRecord> = emptyList(),
        todayExpenses: List<ExpenseMetricRecord> = emptyList(),
        productSales: List<ProductSalesMetric> = emptyList(),
        lowStockItems: List<LowStockMetric>? = null
    ): DashboardMetrics {
        val activeMenus = menus.filter { !it.isDeleted }
        val activeIngredients = ingredients.filter { !it.isDeleted }
        val activeProducts = products.filter { !it.isDeleted }
        val regularMenus = activeMenus.filter { !it.isSubRecipe }
        val subRecipes = activeMenus.filter { it.isSubRecipe }

        val regularAnalyses = regularMenus.mapNotNull { menu ->
            analysesByMenuId[menu.id]?.let { menu to it }
        }

        val todaySales = todayOrders.sumOf { it.totalAmount.coerceAtLeast(0.0) }
        val billCount = todayOrders.size
        val averageOrderValue = if (billCount > 0) todaySales / billCount else 0.0
        val totalPosCost = todayOrders.sumOf { it.costAmount.coerceAtLeast(0.0) }
        val grossProfit = todaySales - totalPosCost
        val expensesTotal = todayExpenses.sumOf { it.amount.coerceAtLeast(0.0) }

        val previousDaySales = yesterdayOrders.sumOf { it.totalAmount.coerceAtLeast(0.0) }
        val deltaAmount = todaySales - previousDaySales
        val deltaPercent = if (previousDaySales > 0.0) {
            (deltaAmount / previousDaySales) * 100.0
        } else {
            null
        }
        val hasSalesHistory = todayOrders.isNotEmpty() || yesterdayOrders.isNotEmpty()

        val totalCatalogRecipeCost = regularAnalyses.sumOf { it.second.totalCost }
        val averageMenuUnitCost = if (regularAnalyses.isNotEmpty()) {
            totalCatalogRecipeCost / regularAnalyses.size
        } else {
            0.0
        }

        val validFcList = regularAnalyses
            .map { it.second.foodCostPercent }
            .filter { it > 0.0 }
        val averageFoodCostPercent = if (validFcList.isEmpty()) 0.0 else validFcList.average()

        val averageDineInProfit = if (regularAnalyses.isNotEmpty()) {
            regularAnalyses.sumOf { it.second.dineInProfit } / regularAnalyses.size
        } else {
            0.0
        }

        val healthyMenusCount = regularAnalyses.count { it.second.profitHealth == ProfitHealth.HEALTHY }
        val attentionMenus = regularAnalyses
            .filter { it.second.profitHealth == ProfitHealth.LOSS || it.second.profitHealth == ProfitHealth.TIGHT }
            .sortedBy { it.second.dineInProfit }

        val topProfitableMenus = regularAnalyses
            .sortedByDescending { it.second.dineInProfit }
            .take(5)

        val topSelling = productSales
            .sortedByDescending { it.revenue }
            .take(5)

        val computedLowStock = (lowStockItems ?: InventoryStockEngine.collectLowStockAlerts(
            ingredients = activeIngredients,
            products = activeProducts
        )).sortedBy { it.currentQty - it.minThreshold }

        val totalInventoryValue = InventoryStockEngine.calculateTotalInventoryValue(
            ingredients = activeIngredients,
            products = activeProducts,
            analysesByMenuId = analysesByMenuId
        )

        return DashboardMetrics(
            todaySales = todaySales,
            billCount = billCount,
            averageOrderValue = averageOrderValue,
            totalPosCost = totalPosCost,
            grossProfit = grossProfit,
            expensesTotal = expensesTotal,
            topSellingProducts = topSelling,
            topProfitableMenus = topProfitableMenus,
            attentionMenus = attentionMenus,
            lowStockItems = computedLowStock,
            salesComparison = SalesComparisonMetrics(
                todaySales = todaySales,
                previousDaySales = previousDaySales,
                deltaAmount = deltaAmount,
                deltaPercent = deltaPercent,
                hasSalesHistory = hasSalesHistory
            ),
            regularMenusCount = regularMenus.size,
            subRecipesCount = subRecipes.size,
            ingredientsCount = activeIngredients.size,
            productsCount = activeProducts.size,
            totalInventoryValue = totalInventoryValue,
            healthyMenusCount = healthyMenusCount,
            attentionMenusCount = attentionMenus.size,
            totalCatalogRecipeCost = totalCatalogRecipeCost,
            averageMenuUnitCost = averageMenuUnitCost,
            averageFoodCostPercent = averageFoodCostPercent,
            averageDineInProfitPerMenu = averageDineInProfit
        )
    }
}
