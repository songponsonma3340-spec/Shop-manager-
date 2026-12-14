package com.example.domain.engine

import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.DEFAULT_STORE_ID
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PayrollRecordEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.RolePermissionEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.domain.model.AppPermission
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.MeasureUnit
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.OrderChannel
import com.example.domain.model.OrderStatus
import com.example.domain.model.PayrollStatus
import com.example.domain.model.StaffRole
import com.example.domain.model.StockMovementType
import com.example.domain.model.StockTargetType
import com.example.domain.model.SyncStatus
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.max

data class PosCartItemInput(
    val product: ProductEntity,
    val quantity: Double
)

data class PosCheckoutPlan(
    val subtotalAmount: Double,
    val discountAmount: Double,
    val totalAmount: Double,
    val totalCostAmount: Double,
    val changeAmount: Double,
    val lineItems: List<OrderItemEntity>,
    val updatedProducts: List<ProductEntity>,
    val updatedIngredients: List<IngredientEntity>,
    val stockMovements: List<StockMovementEntity>
)

object PosCartCalculator {

    fun unitCostForProduct(
        product: ProductEntity,
        analysesByMenuId: Map<String, MenuCostAnalysis>
    ): Double {
        val linkedAnalysis = product.linkedMenuId?.let { analysesByMenuId[it] }
        return linkedAnalysis?.totalCost ?: product.costPrice
    }

    fun buildCheckoutPlan(
        userId: String,
        storeId: String,
        orderId: String,
        orderNumber: String,
        cartItems: List<PosCartItemInput>,
        discountAmount: Double,
        cashTendered: Double,
        productsById: Map<String, ProductEntity>,
        ingredientsById: Map<String, IngredientEntity>,
        menusById: Map<String, MenuEntity>,
        allRecipeItemsByMenuId: Map<String, List<RecipeItemEntity>>,
        analysesByMenuId: Map<String, MenuCostAnalysis>,
        now: Long = System.currentTimeMillis()
    ): PosCheckoutPlan {
        val resolvedStoreId = storeId.ifBlank { DEFAULT_STORE_ID }
        val workingProducts = productsById.toMutableMap()
        val workingIngredients = ingredientsById.toMutableMap()
        val lineItems = mutableListOf<OrderItemEntity>()
        val updatedProductIds = linkedSetOf<String>()
        val updatedIngredientIds = linkedSetOf<String>()
        val movements = mutableListOf<StockMovementEntity>()

        var subtotal = 0.0
        var totalCost = 0.0

        cartItems.filter { it.quantity > 0.0 }.forEach { input ->
            val currentProd = workingProducts[input.product.id] ?: input.product
            val unitCost = unitCostForProduct(currentProd, analysesByMenuId)
            val lineTotal = currentProd.sellingPrice * input.quantity
            val lineCost = unitCost * input.quantity
            subtotal += lineTotal
            totalCost += lineCost

            lineItems += OrderItemEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                storeId = resolvedStoreId,
                orderId = orderId,
                productId = currentProd.id,
                productName = currentProd.name,
                linkedMenuId = currentProd.linkedMenuId,
                quantity = input.quantity,
                unitPrice = currentProd.sellingPrice,
                unitCost = unitCost,
                lineTotal = lineTotal,
                lineCost = lineCost,
                createdAt = now,
                syncStatus = SyncStatus.PENDING.name
            )

            // Deduct direct product stock when tracked
            if (currentProd.trackStock) {
                val newStock = (currentProd.currentStock - input.quantity).coerceAtLeast(0.0)
                val delta = newStock - currentProd.currentStock
                val updatedProd = currentProd.copy(
                    userId = userId,
                    currentStock = newStock,
                    syncStatus = SyncStatus.PENDING.name,
                    updatedAt = now
                )
                workingProducts[currentProd.id] = updatedProd
                updatedProductIds += currentProd.id
                movements += StockMovementEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    storeId = resolvedStoreId,
                    targetType = StockTargetType.PRODUCT.wireValue,
                    targetId = currentProd.id,
                    targetName = currentProd.name,
                    movementType = StockMovementType.STOCK_OUT.wireValue,
                    quantityDeltaBase = delta,
                    balanceAfterBase = newStock,
                    unitCode = currentProd.stockUnit.ifBlank { "ชิ้น" },
                    unitCostAtTime = unitCost,
                    note = "POS $orderNumber",
                    referenceMenuId = currentProd.linkedMenuId,
                    syncStatus = SyncStatus.PENDING.name,
                    createdAt = now
                )
            }

            // Deduct recipe ingredients if product links to a MenuEntity
            val linkedMenu = currentProd.linkedMenuId?.let { menusById[it] }
            if (linkedMenu != null) {
                val plan = InventoryStockEngine.buildRecipeDeductionPlan(
                    menu = linkedMenu,
                    portions = input.quantity,
                    ingredientsById = workingIngredients,
                    menusById = menusById,
                    allItemsByMenuId = allRecipeItemsByMenuId
                )
                plan.lines.forEach { line ->
                    val updatedIng = line.ingredient.copy(
                        userId = userId,
                        stockBaseQty = line.resultingBaseQty,
                        syncStatus = SyncStatus.PENDING.name,
                        updatedAt = now
                    )
                    workingIngredients[updatedIng.id] = updatedIng
                    updatedIngredientIds += updatedIng.id
                    movements += StockMovementEntity(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        storeId = resolvedStoreId,
                        targetType = StockTargetType.INGREDIENT.wireValue,
                        targetId = updatedIng.id,
                        targetName = updatedIng.name,
                        movementType = StockMovementType.RECIPE_DEDUCTION.wireValue,
                        quantityDeltaBase = line.resultingBaseQty - line.currentBaseQty,
                        balanceAfterBase = line.resultingBaseQty,
                        unitCode = line.unitCode,
                        unitCostAtTime = updatedIng.costPerBaseUnit,
                        note = "POS $orderNumber (${currentProd.name})",
                        referenceMenuId = linkedMenu.id,
                        syncStatus = SyncStatus.PENDING.name,
                        createdAt = now
                    )
                }
            }
        }

        val safeDiscount = discountAmount.coerceIn(0.0, subtotal)
        val total = (subtotal - safeDiscount).coerceAtLeast(0.0)
        val change = (cashTendered - total).coerceAtLeast(0.0)

        return PosCheckoutPlan(
            subtotalAmount = subtotal,
            discountAmount = safeDiscount,
            totalAmount = total,
            totalCostAmount = totalCost,
            changeAmount = change,
            lineItems = lineItems,
            updatedProducts = updatedProductIds.mapNotNull { workingProducts[it] },
            updatedIngredients = updatedIngredientIds.mapNotNull { workingIngredients[it] },
            stockMovements = movements
        )
    }

    fun buildVoidStockRestoration(
        userId: String,
        order: OrderEntity,
        items: List<OrderItemEntity>,
        productsById: Map<String, ProductEntity>,
        ingredientsById: Map<String, IngredientEntity>,
        menusById: Map<String, MenuEntity>,
        allRecipeItemsByMenuId: Map<String, List<RecipeItemEntity>>,
        now: Long = System.currentTimeMillis()
    ): Triple<List<ProductEntity>, List<IngredientEntity>, List<StockMovementEntity>> {
        val workingProducts = productsById.toMutableMap()
        val workingIngredients = ingredientsById.toMutableMap()
        val updatedProductIds = linkedSetOf<String>()
        val updatedIngredientIds = linkedSetOf<String>()
        val movements = mutableListOf<StockMovementEntity>()

        items.forEach { item ->
            val prod = workingProducts[item.productId]
            if (prod != null && prod.trackStock) {
                val restored = prod.currentStock + item.quantity
                val updatedProd = prod.copy(
                    userId = userId,
                    currentStock = restored,
                    syncStatus = SyncStatus.PENDING.name,
                    updatedAt = now
                )
                workingProducts[prod.id] = updatedProd
                updatedProductIds += prod.id
                movements += StockMovementEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    storeId = order.storeId.ifBlank { DEFAULT_STORE_ID },
                    targetType = StockTargetType.PRODUCT.wireValue,
                    targetId = prod.id,
                    targetName = prod.name,
                    movementType = StockMovementType.STOCK_IN.wireValue,
                    quantityDeltaBase = item.quantity,
                    balanceAfterBase = restored,
                    unitCode = prod.stockUnit.ifBlank { "ชิ้น" },
                    unitCostAtTime = item.unitCost,
                    note = "คืนสต็อกจากบิล ${order.orderNumber}",
                    referenceMenuId = item.linkedMenuId,
                    syncStatus = SyncStatus.PENDING.name,
                    createdAt = now
                )
            }

            val linkedMenu = item.linkedMenuId?.let { menusById[it] }
            if (linkedMenu != null) {
                val plan = InventoryStockEngine.buildRecipeDeductionPlan(
                    menu = linkedMenu,
                    portions = item.quantity,
                    ingredientsById = workingIngredients,
                    menusById = menusById,
                    allItemsByMenuId = allRecipeItemsByMenuId
                )
                plan.lines.forEach { line ->
                    val restoredQty = line.currentBaseQty + line.requiredBaseQty
                    val updatedIng = line.ingredient.copy(
                        userId = userId,
                        stockBaseQty = restoredQty,
                        syncStatus = SyncStatus.PENDING.name,
                        updatedAt = now
                    )
                    workingIngredients[updatedIng.id] = updatedIng
                    updatedIngredientIds += updatedIng.id
                    movements += StockMovementEntity(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        storeId = order.storeId.ifBlank { DEFAULT_STORE_ID },
                        targetType = StockTargetType.INGREDIENT.wireValue,
                        targetId = updatedIng.id,
                        targetName = updatedIng.name,
                        movementType = StockMovementType.STOCK_IN.wireValue,
                        quantityDeltaBase = line.requiredBaseQty,
                        balanceAfterBase = restoredQty,
                        unitCode = line.unitCode,
                        unitCostAtTime = updatedIng.costPerBaseUnit,
                        note = "คืนวัตถุดิบจากบิล ${order.orderNumber}",
                        referenceMenuId = linkedMenu.id,
                        syncStatus = SyncStatus.PENDING.name,
                        createdAt = now
                    )
                }
            }
        }

        return Triple(
            updatedProductIds.mapNotNull { workingProducts[it] },
            updatedIngredientIds.mapNotNull { workingIngredients[it] },
            movements
        )
    }
}

data class PayrollComputation(
    val regularHours: Double,
    val overtimeHours: Double,
    val basePay: Double,
    val overtimePay: Double,
    val commissionPay: Double,
    val bonusPay: Double,
    val deductionAmount: Double,
    val netPay: Double
)

object PayrollCalculator {

    fun calculateForEmployee(
        employee: EmployeeEntity,
        attendanceRecords: List<AttendanceRecordEntity>,
        completedOrders: List<OrderEntity>,
        bonusPay: Double = 0.0,
        deductionAmount: Double = 0.0
    ): PayrollComputation {
        val empAttendance = attendanceRecords.filter { !it.isDeleted && it.employeeId == employee.id }
        val regularHours = empAttendance.sumOf { it.regularHours.coerceAtLeast(0.0) }
        val otHours = empAttendance.sumOf { it.overtimeHours.coerceAtLeast(0.0) }

        val basePay = if (employee.monthlySalary > 0.0) {
            employee.monthlySalary
        } else {
            regularHours * employee.hourlyRate.coerceAtLeast(0.0)
        }

        val hourlyBasis = if (employee.hourlyRate > 0.0) {
            employee.hourlyRate
        } else if (employee.monthlySalary > 0.0) {
            employee.monthlySalary / (30.0 * 8.0)
        } else {
            0.0
        }

        val overtimePay = otHours * hourlyBasis * 1.5
        val employeeSales = completedOrders
            .filter { !it.isDeleted && it.status == OrderStatus.COMPLETED.wireValue && it.cashierEmployeeId == employee.id }
            .sumOf { it.totalAmount }
        val commissionPay = employeeSales * (employee.commissionPercent.coerceIn(0.0, 100.0) / 100.0)

        val safeBonus = bonusPay.coerceAtLeast(0.0)
        val safeDeduction = deductionAmount.coerceAtLeast(0.0)
        val netPay = max(0.0, basePay + overtimePay + commissionPay + safeBonus - safeDeduction)

        return PayrollComputation(
            regularHours = regularHours,
            overtimeHours = otHours,
            basePay = basePay,
            overtimePay = overtimePay,
            commissionPay = commissionPay,
            bonusPay = safeBonus,
            deductionAmount = safeDeduction,
            netPay = netPay
        )
    }
}

enum class ReportRange(val labelTh: String, val labelEn: String) {
    TODAY("วันนี้", "Today"),
    LAST_7_DAYS("7 วันล่าสุด", "7 Days"),
    LAST_30_DAYS("30 วันล่าสุด", "30 Days"),
    ALL_TIME("ทั้งหมด", "All Time");

    fun label(isThai: Boolean): String = if (isThai) labelTh else labelEn
}

data class FinancialReportSummary(
    val range: ReportRange,
    val completedOrdersCount: Int,
    val voidedOrdersCount: Int,
    val grossSales: Double,
    val totalDiscounts: Double,
    val netSales: Double,
    val totalCogs: Double,
    val grossProfit: Double,
    val operatingExpenses: Double,
    val approvedPayrollCost: Double,
    val netProfit: Double,
    val estimatedVatAmount: Double,
    val salesByChannel: Map<OrderChannel, Double>,
    val expensesByCategory: Map<ExpenseCategory, Double>,
    val topProducts: List<ProductSalesMetric>,
    val totalAttendanceHours: Double,
    val totalOvertimeHours: Double
)

object ReportsCalculator {

    fun rangeStartTimestamp(range: ReportRange, nowMillis: Long = System.currentTimeMillis()): Long {
        if (range == ReportRange.ALL_TIME) return 0L
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            when (range) {
                ReportRange.TODAY -> Unit
                ReportRange.LAST_7_DAYS -> add(Calendar.DAY_OF_YEAR, -6)
                ReportRange.LAST_30_DAYS -> add(Calendar.DAY_OF_YEAR, -29)
                ReportRange.ALL_TIME -> Unit
            }
        }
        return cal.timeInMillis
    }

    fun calculate(
        range: ReportRange,
        orders: List<OrderEntity>,
        orderItems: List<OrderItemEntity>,
        expenses: List<ExpenseEntity>,
        payrollRecords: List<PayrollRecordEntity>,
        attendanceRecords: List<AttendanceRecordEntity>,
        vatRatePercent: Double = 7.0,
        nowMillis: Long = System.currentTimeMillis()
    ): FinancialReportSummary {
        val startTs = rangeStartTimestamp(range, nowMillis)
        val rangedOrders = orders.filter { !it.isDeleted && it.createdAt >= startTs }
        val completed = rangedOrders.filter { it.status == OrderStatus.COMPLETED.wireValue }
        val voided = rangedOrders.filter { it.status != OrderStatus.COMPLETED.wireValue }
        val completedIds = completed.map { it.id }.toSet()

        val grossSales = completed.sumOf { it.subtotalAmount.coerceAtLeast(0.0) }
        val totalDiscounts = completed.sumOf { it.discountAmount.coerceAtLeast(0.0) }
        val netSales = completed.sumOf { it.totalAmount.coerceAtLeast(0.0) }
        val totalCogs = completed.sumOf { it.costAmount.coerceAtLeast(0.0) }
        val grossProfit = netSales - totalCogs

        val rangedExpenses = expenses.filter { !it.isDeleted && it.spentAt >= startTs }
        val operatingExpenses = rangedExpenses.sumOf { it.amount.coerceAtLeast(0.0) }

        val rangedPayroll = payrollRecords.filter {
            !it.isDeleted && it.createdAt >= startTs &&
                (it.status == PayrollStatus.APPROVED.wireValue || it.status == PayrollStatus.PAID.wireValue)
        }
        val approvedPayrollCost = rangedPayroll.sumOf { it.netPay.coerceAtLeast(0.0) }

        val netProfit = grossProfit - operatingExpenses - approvedPayrollCost
        val estimatedVat = if (vatRatePercent > 0.0) {
            netSales * (vatRatePercent / (100.0 + vatRatePercent))
        } else {
            0.0
        }

        val salesByChannel = OrderChannel.entries.associateWith { ch ->
            completed.filter { it.channel == ch.wireValue }.sumOf { it.totalAmount }
        }

        val expensesByCategory = ExpenseCategory.entries.associateWith { cat ->
            rangedExpenses.filter { it.category == cat.wireValue }.sumOf { it.amount }
        }.filterValues { it > 0.0 }

        val topProducts = orderItems
            .filter { !it.isDeleted && it.orderId in completedIds }
            .groupBy { it.productId }
            .map { (productId, lines) ->
                ProductSalesMetric(
                    productId = productId,
                    name = lines.firstOrNull()?.productName ?: productId,
                    quantitySold = lines.sumOf { it.quantity },
                    revenue = lines.sumOf { it.lineTotal }
                )
            }
            .sortedByDescending { it.revenue }
            .take(10)

        val rangedAttendance = attendanceRecords.filter { !it.isDeleted && it.clockInAt >= startTs }
        val regularHrs = rangedAttendance.sumOf { it.regularHours }
        val otHrs = rangedAttendance.sumOf { it.overtimeHours }

        return FinancialReportSummary(
            range = range,
            completedOrdersCount = completed.size,
            voidedOrdersCount = voided.size,
            grossSales = grossSales,
            totalDiscounts = totalDiscounts,
            netSales = netSales,
            totalCogs = totalCogs,
            grossProfit = grossProfit,
            operatingExpenses = operatingExpenses,
            approvedPayrollCost = approvedPayrollCost,
            netProfit = netProfit,
            estimatedVatAmount = estimatedVat,
            salesByChannel = salesByChannel,
            expensesByCategory = expensesByCategory,
            topProducts = topProducts,
            totalAttendanceHours = regularHrs,
            totalOvertimeHours = otHrs
        )
    }

    fun buildCsvContent(summary: FinancialReportSummary, storeName: String): String {
        val fmt = DecimalFormat("0.00")
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Thai Excel compatibility
        sb.appendLine("Shop Manager Report,${escapeCsv(storeName)},Range,${summary.range.name}")
        sb.appendLine("Metric,Amount (THB)")
        sb.appendLine("Completed Orders,${summary.completedOrdersCount}")
        sb.appendLine("Voided/Refunded Orders,${summary.voidedOrdersCount}")
        sb.appendLine("Gross Sales,${fmt.format(summary.grossSales)}")
        sb.appendLine("Discounts,${fmt.format(summary.totalDiscounts)}")
        sb.appendLine("Net Sales,${fmt.format(summary.netSales)}")
        sb.appendLine("COGS,${fmt.format(summary.totalCogs)}")
        sb.appendLine("Gross Profit,${fmt.format(summary.grossProfit)}")
        sb.appendLine("Operating Expenses,${fmt.format(summary.operatingExpenses)}")
        sb.appendLine("Approved Payroll,${fmt.format(summary.approvedPayrollCost)}")
        sb.appendLine("Net Profit,${fmt.format(summary.netProfit)}")
        sb.appendLine("Estimated VAT,${fmt.format(summary.estimatedVatAmount)}")
        sb.appendLine()
        sb.appendLine("Top Selling Products,Quantity,Revenue (THB)")
        summary.topProducts.forEach { p ->
            sb.appendLine("${escapeCsv(p.name)},${fmt.format(p.quantitySold)},${fmt.format(p.revenue)}")
        }
        return sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val clean = raw.replace("\"", "\"\"")
        return "\"$clean\""
    }
}

object PermissionGuard {

    fun defaultPermissionsFor(role: StaffRole): Set<AppPermission> = when (role) {
        StaffRole.OWNER -> AppPermission.entries.toSet()
        StaffRole.MANAGER -> setOf(
            AppPermission.POS_CHECKOUT,
            AppPermission.VOID_REFUND,
            AppPermission.MANAGE_INVENTORY,
            AppPermission.MANAGE_RECIPES,
            AppPermission.MANAGE_HR_LEAVE,
            AppPermission.APPROVE_PAYROLL,
            AppPermission.MANAGE_EXPENSES,
            AppPermission.VIEW_REPORTS
        )
        StaffRole.CASHIER -> setOf(
            AppPermission.POS_CHECKOUT
        )
        StaffRole.CHEF -> setOf(
            AppPermission.MANAGE_INVENTORY,
            AppPermission.MANAGE_RECIPES
        )
    }

    fun resolvedPermissions(
        role: StaffRole,
        savedRolePermissions: List<RolePermissionEntity>
    ): Set<AppPermission> {
        val record = savedRolePermissions.firstOrNull {
            it.roleName.equals(role.wireValue, ignoreCase = true)
        }
        if (record == null) return defaultPermissionsFor(role)
        val parsed = record.permissionsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { code -> AppPermission.entries.firstOrNull { it.wireValue == code } }
            .toSet()
        return if (role == StaffRole.OWNER) {
            // Owner always retains permission management to prevent permanent lockout
            parsed + AppPermission.MANAGE_PERMISSIONS
        } else {
            parsed
        }
    }

    fun hasPermission(
        role: StaffRole,
        permission: AppPermission,
        savedRolePermissions: List<RolePermissionEntity>
    ): Boolean = permission in resolvedPermissions(role, savedRolePermissions)
}
