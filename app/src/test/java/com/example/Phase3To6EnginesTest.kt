package com.example

import com.example.data.local.entity.AttendanceRecordEntity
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
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.engine.PayrollCalculator
import com.example.domain.engine.PermissionGuard
import com.example.domain.engine.PosCartCalculator
import com.example.domain.engine.PosCartItemInput
import com.example.domain.engine.PromptPayQrEngine
import com.example.domain.engine.ReportRange
import com.example.domain.engine.ReportsCalculator
import com.example.domain.model.AppPermission
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.MeasureUnit
import com.example.domain.model.OrderChannel
import com.example.domain.model.OrderStatus
import com.example.domain.model.PayrollStatus
import com.example.domain.model.RecipeItemType
import com.example.domain.model.StaffRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3To6EnginesTest {

    @Test
    fun promptPayQrBuildsValidEmvCoTlvWithPassingCrc16ForPhoneAndTaxId() {
        val phoneResult = PromptPayQrEngine.generatePayload("081-234-5678", 125.50)
        assertTrue(phoneResult.isValid)
        assertEquals("0066812345678", phoneResult.normalizedTarget)
        assertEquals("01", phoneResult.targetSubTag)
        assertTrue(phoneResult.emvPayload.contains("0016A000000677010111"))
        assertTrue(phoneResult.emvPayload.contains("5303764"))
        assertTrue(phoneResult.emvPayload.contains("5406125.50"))
        assertTrue(PromptPayQrEngine.verifyCrc(phoneResult.emvPayload))

        val taxResult = PromptPayQrEngine.generatePayload("0105555123456", null)
        assertTrue(taxResult.isValid)
        assertEquals("02", taxResult.targetSubTag)
        assertTrue(PromptPayQrEngine.verifyCrc(taxResult.emvPayload))

        val invalid = PromptPayQrEngine.generatePayload("1234", 50.0)
        assertFalse(invalid.isValid)
    }

    @Test
    fun posCartCalculatorDeductsProductAndLinkedRecipeIngredientsAndRestoresOnVoid() {
        val beans = IngredientEntity(
            id = "ing_beans",
            userId = "u1",
            name = "Coffee Beans",
            category = "Coffee",
            buyPrice = 500.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG.code,
            yieldPercent = 100.0,
            costPerBaseUnit = 0.5,
            stockBaseQty = 1000.0
        )
        val menu = MenuEntity(
            id = "m_latte",
            userId = "u1",
            name = "Iced Latte",
            category = "Coffee",
            sellingPrice = 75.0,
            deliveryPrice = 105.0,
            overheadPercent = 0.0
        )
        val ri = RecipeItemEntity(
            id = "ri1",
            userId = "u1",
            menuId = menu.id,
            itemType = RecipeItemType.INGREDIENT.wireValue,
            referenceId = beans.id,
            useQty = 20.0,
            useUnit = MeasureUnit.G.code
        )
        val prod = ProductEntity(
            id = "p_latte",
            userId = "u1",
            name = "Iced Latte",
            category = "Coffee",
            linkedMenuId = menu.id,
            sellingPrice = 75.0,
            costPrice = 12.0,
            currentStock = 10.0,
            trackStock = true
        )

        val analysis = CostCalculationEngine.analyzeMenu(
            menu = menu,
            items = listOf(ri),
            ingredientsById = mapOf(beans.id to beans),
            menusById = mapOf(menu.id to menu),
            allItemsByMenuId = mapOf(menu.id to listOf(ri))
        )

        val plan = PosCartCalculator.buildCheckoutPlan(
            userId = "u1",
            storeId = "default_store",
            orderId = "ord1",
            orderNumber = "ORD-0001",
            cartItems = listOf(PosCartItemInput(prod, 3.0)),
            discountAmount = 25.0,
            cashTendered = 250.0,
            productsById = mapOf(prod.id to prod),
            ingredientsById = mapOf(beans.id to beans),
            menusById = mapOf(menu.id to menu),
            allRecipeItemsByMenuId = mapOf(menu.id to listOf(ri)),
            analysesByMenuId = mapOf(menu.id to analysis)
        )

        assertEquals(225.0, plan.subtotalAmount, 0.001)
        assertEquals(200.0, plan.totalAmount, 0.001)
        assertEquals(50.0, plan.changeAmount, 0.001)
        assertEquals(30.0, plan.totalCostAmount, 0.001) // 3 * (20g * 0.5)
        assertEquals(7.0, plan.updatedProducts.single().currentStock, 0.001)
        assertEquals(940.0, plan.updatedIngredients.single().stockBaseQty, 0.001) // 1000 - 60

        // Void restoration returns product stock and ingredient stock
        val order = OrderEntity(
            id = "ord1",
            userId = "u1",
            orderNumber = "ORD-0001",
            idempotencyKey = "idem_ord1",
            subtotalAmount = plan.subtotalAmount,
            totalAmount = plan.totalAmount,
            costAmount = plan.totalCostAmount
        )
        val restored = PosCartCalculator.buildVoidStockRestoration(
            userId = "u1",
            order = order,
            items = plan.lineItems,
            productsById = plan.updatedProducts.associateBy { it.id },
            ingredientsById = plan.updatedIngredients.associateBy { it.id },
            menusById = mapOf(menu.id to menu),
            allRecipeItemsByMenuId = mapOf(menu.id to listOf(ri))
        )

        assertEquals(10.0, restored.first.single().currentStock, 0.001)
        assertEquals(1000.0, restored.second.single().stockBaseQty, 0.001)
    }

    @Test
    fun payrollCalculatorCombinesSalaryOvertimeAndPosCommission() {
        val employee = EmployeeEntity(
            id = "emp1",
            userId = "u1",
            name = "Somchai",
            role = StaffRole.CASHIER.wireValue,
            monthlySalary = 12_000.0,
            hourlyRate = 100.0,
            commissionPercent = 5.0
        )
        val attendance = listOf(
            AttendanceRecordEntity(
                id = "att1",
                userId = "u1",
                employeeId = employee.id,
                employeeName = employee.name,
                clockInAt = 1_000L,
                regularHours = 8.0,
                overtimeHours = 2.0
            )
        )
        val orders = listOf(
            OrderEntity(
                id = "o1",
                userId = "u1",
                orderNumber = "ORD-1",
                idempotencyKey = "idem_o1",
                cashierEmployeeId = employee.id,
                subtotalAmount = 2_000.0,
                totalAmount = 2_000.0,
                status = OrderStatus.COMPLETED.wireValue
            ),
            OrderEntity(
                id = "o2",
                userId = "u1",
                orderNumber = "ORD-2",
                idempotencyKey = "idem_o2",
                cashierEmployeeId = employee.id,
                subtotalAmount = 1_000.0,
                totalAmount = 1_000.0,
                status = OrderStatus.VOIDED.wireValue
            )
        )

        val comp = PayrollCalculator.calculateForEmployee(
            employee = employee,
            attendanceRecords = attendance,
            completedOrders = orders,
            bonusPay = 500.0,
            deductionAmount = 200.0
        )

        // base 12000 + OT (2 * 100 * 1.5 = 300) + comm (5% * 2000 = 100) + bonus 500 - deduction 200 = 12700
        assertEquals(12_000.0, comp.basePay, 0.001)
        assertEquals(300.0, comp.overtimePay, 0.001)
        assertEquals(100.0, comp.commissionPay, 0.001)
        assertEquals(12_700.0, comp.netPay, 0.001)
    }

    @Test
    fun reportsCalculatorComputesPnlVatTopSkusAndUtf8BomCsv() {
        val now = System.currentTimeMillis()
        val orders = listOf(
            OrderEntity(
                id = "o1",
                userId = "u1",
                orderNumber = "ORD-0001",
                idempotencyKey = "idem_r1",
                channel = OrderChannel.DINE_IN.wireValue,
                subtotalAmount = 110.0,
                discountAmount = 10.0,
                totalAmount = 100.0,
                costAmount = 40.0,
                status = OrderStatus.COMPLETED.wireValue,
                createdAt = now
            )
        )
        val items = listOf(
            OrderItemEntity(
                id = "oi1",
                userId = "u1",
                orderId = "o1",
                productId = "p1",
                productName = "Matcha Latte",
                quantity = 2.0,
                unitPrice = 55.0,
                unitCost = 20.0,
                lineTotal = 110.0,
                lineCost = 40.0,
                createdAt = now
            )
        )
        val expenses = listOf(
            ExpenseEntity(
                id = "e1",
                userId = "u1",
                title = "Ice",
                category = ExpenseCategory.SUPPLIER.wireValue,
                amount = 20.0,
                spentAt = now
            )
        )
        val payroll = listOf(
            PayrollRecordEntity(
                id = "pr1",
                userId = "u1",
                employeeId = "emp1",
                employeeName = "Staff",
                periodLabel = "2026-12",
                basePay = 10.0,
                netPay = 10.0,
                status = PayrollStatus.APPROVED.wireValue,
                createdAt = now
            )
        )

        val summary = ReportsCalculator.calculate(
            range = ReportRange.TODAY,
            orders = orders,
            orderItems = items,
            expenses = expenses,
            payrollRecords = payroll,
            attendanceRecords = emptyList(),
            vatRatePercent = 7.0,
            nowMillis = now
        )

        assertEquals(100.0, summary.netSales, 0.001)
        assertEquals(40.0, summary.totalCogs, 0.001)
        assertEquals(60.0, summary.grossProfit, 0.001)
        assertEquals(30.0, summary.netProfit, 0.001) // 60 - 20 - 10
        assertEquals(100.0 * (7.0 / 107.0), summary.estimatedVatAmount, 0.001)
        assertEquals("Matcha Latte", summary.topProducts.single().name)

        val csv = ReportsCalculator.buildCsvContent(summary, "Cafe Demo")
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Matcha Latte\""))
    }

    @Test
    fun permissionGuardEnforcesRolesAndPreventsOwnerLockout() {
        val customCashier = RolePermissionEntity(
            id = "perm_cashier",
            userId = "u1",
            roleName = StaffRole.CASHIER.wireValue,
            permissionsCsv = AppPermission.POS_CHECKOUT.wireValue
        )
        val ownerCorrupted = RolePermissionEntity(
            id = "perm_owner",
            userId = "u1",
            roleName = StaffRole.OWNER.wireValue,
            permissionsCsv = AppPermission.POS_CHECKOUT.wireValue
        )

        assertTrue(PermissionGuard.hasPermission(StaffRole.CASHIER, AppPermission.POS_CHECKOUT, listOf(customCashier)))
        assertFalse(PermissionGuard.hasPermission(StaffRole.CASHIER, AppPermission.VOID_REFUND, listOf(customCashier)))
        assertTrue(PermissionGuard.hasPermission(StaffRole.OWNER, AppPermission.MANAGE_PERMISSIONS, listOf(ownerCorrupted)))
    }
}
