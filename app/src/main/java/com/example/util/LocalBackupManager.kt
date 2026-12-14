package com.example.util

import android.content.Context
import android.net.Uri
import com.example.config.AppConfig
import com.example.data.local.dao.MenuCostDao
import com.example.data.local.dao.ShopOperationsDao
import com.example.data.local.entity.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

object LocalBackupManager {
    private const val PREFS_NAME = "shop_manager_prefs"
    private const val KEY_LAST_AUTO_BACKUP = "last_auto_backup_time"

    suspend fun exportToJsonString(
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?
    ): String = withContext(Dispatchers.IO) {
        val profile = dao.getActiveProfileOnce()
        val ingredients = dao.getAllIngredientsIncludingDeleted()
        val menus = dao.getAllMenusIncludingDeleted()
        val recipeItems = dao.getAllRecipeItemsIncludingDeleted()
        val products = dao.getAllProductsIncludingDeleted()
        val priceHistory = dao.getRecentPriceHistoryOnce()
        val stockMovements = dao.getAllStockMovements()

        val orders = opsDao?.getAllOrdersOnce().orEmpty()
        val orderItems = opsDao?.getAllOrderItemsOnce().orEmpty()
        val customers = opsDao?.getAllCustomersOnce().orEmpty()
        val employees = opsDao?.getAllEmployeesOnce().orEmpty()
        val attendance = opsDao?.getAllAttendanceOnce().orEmpty()
        val leaves = opsDao?.getAllLeaveRequestsOnce().orEmpty()
        val payroll = opsDao?.getAllPayrollOnce().orEmpty()
        val expenses = opsDao?.getAllExpensesOnce().orEmpty()
        val auditLogs = opsDao?.getAllAuditLogsOnce().orEmpty()
        val rolePerms = opsDao?.getAllRolePermissionsOnce().orEmpty()
        val consents = dao.getAllPdpaConsentsOnce()

        val root = JSONObject().apply {
            put("version", 2)
            put("exportedAt", System.currentTimeMillis())
            put("consentHistory", JSONArray(consents.map { c ->
                JSONObject().apply {
                    put("id", c.id)
                    put("userId", c.userId)
                    put("policyVersion", c.policyVersion)
                    put("strictlyNecessary", c.strictlyNecessary)
                    put("cloudBackupConsent", c.cloudBackupConsent)
                    put("diagnosticsConsent", c.diagnosticsConsent)
                    put("actionType", c.actionType)
                    put("consentedAt", c.consentedAt)
                }
            }))
            profile?.let { p ->
                put("profile", JSONObject().apply {
                    put("id", p.id)
                    put("email", p.email)
                    put("displayName", p.displayName)
                    put("isGuest", p.isGuest)
                    put("planTier", p.planTier)
                    put("storeId", p.storeId)
                    put("storeName", p.storeName)
                    put("storeAddress", p.storeAddress)
                    put("storePhone", p.storePhone)
                    put("promptPayId", p.promptPayId)
                    put("activeRole", p.activeRole)
                    put("defaultGpPercent", p.defaultGpPercent)
                    put("defaultVatPercent", p.defaultVatPercent)
                    put("defaultOverheadPercent", p.defaultOverheadPercent)
                    put("targetFoodCostPercent", p.targetFoodCostPercent)
                    put("referralCode", p.referralCode)
                    put("referredBy", p.referredBy)
                    put("referralCount", p.referralCount)
                    put("bonusProUntil", p.bonusProUntil)
                    put("updatedAt", p.updatedAt)
                })
            }
            put("ingredients", JSONArray(ingredients.map { ing ->
                JSONObject().apply {
                    put("id", ing.id)
                    put("userId", ing.userId)
                    put("storeId", ing.storeId)
                    put("name", ing.name)
                    put("category", ing.category)
                    put("buyPrice", ing.buyPrice)
                    put("buyQty", ing.buyQty)
                    put("buyUnit", ing.buyUnit)
                    put("yieldPercent", ing.yieldPercent)
                    put("costPerBaseUnit", ing.costPerBaseUnit)
                    put("stockBaseQty", ing.stockBaseQty)
                    put("minStockBaseQty", ing.minStockBaseQty)
                    put("syncStatus", ing.syncStatus)
                    put("updatedAt", ing.updatedAt)
                    put("isDeleted", ing.isDeleted)
                }
            }))
            put("menus", JSONArray(menus.map { m ->
                JSONObject().apply {
                    put("id", m.id)
                    put("userId", m.userId)
                    put("storeId", m.storeId)
                    put("name", m.name)
                    put("category", m.category)
                    put("sellingPrice", m.sellingPrice)
                    put("deliveryPrice", m.deliveryPrice)
                    put("gpPercent", m.gpPercent)
                    put("vatPercent", m.vatPercent)
                    put("overheadPercent", m.overheadPercent)
                    put("targetFoodCostPercent", m.targetFoodCostPercent)
                    put("isSubRecipe", m.isSubRecipe)
                    put("subRecipeYieldQty", m.subRecipeYieldQty)
                    put("subRecipeYieldUnit", m.subRecipeYieldUnit)
                    put("syncStatus", m.syncStatus)
                    put("updatedAt", m.updatedAt)
                    put("isDeleted", m.isDeleted)
                }
            }))
            put("recipeItems", JSONArray(recipeItems.map { ri ->
                JSONObject().apply {
                    put("id", ri.id)
                    put("userId", ri.userId)
                    put("storeId", ri.storeId)
                    put("menuId", ri.menuId)
                    put("itemType", ri.itemType)
                    put("referenceId", ri.referenceId ?: "")
                    put("customName", ri.customName)
                    put("unitCost", ri.unitCost)
                    put("useQty", ri.useQty)
                    put("useUnit", ri.useUnit)
                    put("syncStatus", ri.syncStatus)
                    put("updatedAt", ri.updatedAt)
                    put("isDeleted", ri.isDeleted)
                }
            }))
            put("products", JSONArray(products.map { pr ->
                JSONObject().apply {
                    put("id", pr.id)
                    put("userId", pr.userId)
                    put("storeId", pr.storeId)
                    put("sku", pr.sku)
                    put("barcode", pr.barcode)
                    put("name", pr.name)
                    put("category", pr.category)
                    put("linkedMenuId", pr.linkedMenuId ?: "")
                    put("sellingPrice", pr.sellingPrice)
                    put("costPrice", pr.costPrice)
                    put("stockUnit", pr.stockUnit)
                    put("currentStock", pr.currentStock)
                    put("minStockThreshold", pr.minStockThreshold)
                    put("trackStock", pr.trackStock)
                    put("syncStatus", pr.syncStatus)
                    put("updatedAt", pr.updatedAt)
                    put("isDeleted", pr.isDeleted)
                }
            }))
            put("priceHistory", JSONArray(priceHistory.map { ph ->
                JSONObject().apply {
                    put("id", ph.id)
                    put("userId", ph.userId)
                    put("storeId", ph.storeId)
                    put("ingredientId", ph.ingredientId)
                    put("ingredientName", ph.ingredientName)
                    put("oldPrice", ph.oldPrice)
                    put("newPrice", ph.newPrice)
                    put("changedAt", ph.changedAt)
                }
            }))
            put("stockMovements", JSONArray(stockMovements.map { sm ->
                JSONObject().apply {
                    put("id", sm.id)
                    put("userId", sm.userId)
                    put("storeId", sm.storeId)
                    put("targetType", sm.targetType)
                    put("targetId", sm.targetId)
                    put("targetName", sm.targetName)
                    put("movementType", sm.movementType)
                    put("quantityDeltaBase", sm.quantityDeltaBase)
                    put("balanceAfterBase", sm.balanceAfterBase)
                    put("unitCode", sm.unitCode)
                    put("unitCostAtTime", sm.unitCostAtTime)
                    put("note", sm.note)
                    put("referenceMenuId", sm.referenceMenuId ?: "")
                    put("syncStatus", sm.syncStatus)
                    put("createdAt", sm.createdAt)
                }
            }))
            put("orders", JSONArray(orders.map { o ->
                JSONObject().apply {
                    put("id", o.id)
                    put("userId", o.userId)
                    put("storeId", o.storeId)
                    put("orderNumber", o.orderNumber)
                    put("idempotencyKey", o.idempotencyKey)
                    put("channel", o.channel)
                    put("status", o.status)
                    put("paymentMethod", o.paymentMethod)
                    put("customerId", o.customerId ?: "")
                    put("customerName", o.customerName)
                    put("cashierEmployeeId", o.cashierEmployeeId ?: "")
                    put("cashierName", o.cashierName)
                    put("subtotalAmount", o.subtotalAmount)
                    put("discountAmount", o.discountAmount)
                    put("totalAmount", o.totalAmount)
                    put("costAmount", o.costAmount)
                    put("cashTendered", o.cashTendered)
                    put("changeAmount", o.changeAmount)
                    put("slipReference", o.slipReference)
                    put("note", o.note)
                    put("voidReason", o.voidReason)
                    put("createdAt", o.createdAt)
                    put("updatedAt", o.updatedAt)
                    put("syncStatus", o.syncStatus)
                    put("isDeleted", o.isDeleted)
                }
            }))
            put("orderItems", JSONArray(orderItems.map { oi ->
                JSONObject().apply {
                    put("id", oi.id)
                    put("userId", oi.userId)
                    put("storeId", oi.storeId)
                    put("orderId", oi.orderId)
                    put("productId", oi.productId)
                    put("productName", oi.productName)
                    put("linkedMenuId", oi.linkedMenuId ?: "")
                    put("quantity", oi.quantity)
                    put("unitPrice", oi.unitPrice)
                    put("unitCost", oi.unitCost)
                    put("lineTotal", oi.lineTotal)
                    put("lineCost", oi.lineCost)
                    put("createdAt", oi.createdAt)
                    put("syncStatus", oi.syncStatus)
                    put("isDeleted", oi.isDeleted)
                }
            }))
            put("customers", JSONArray(customers.map { c ->
                JSONObject().apply {
                    put("id", c.id)
                    put("userId", c.userId)
                    put("storeId", c.storeId)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("email", c.email)
                    put("loyaltyPoints", c.loyaltyPoints)
                    put("totalSpent", c.totalSpent)
                    put("visitCount", c.visitCount)
                    put("note", c.note)
                    put("updatedAt", c.updatedAt)
                    put("syncStatus", c.syncStatus)
                    put("isDeleted", c.isDeleted)
                }
            }))
            put("employees", JSONArray(employees.map { em ->
                JSONObject().apply {
                    put("id", em.id)
                    put("userId", em.userId)
                    put("storeId", em.storeId)
                    put("name", em.name)
                    put("phone", em.phone)
                    put("role", em.role)
                    put("monthlySalary", em.monthlySalary)
                    put("hourlyRate", em.hourlyRate)
                    put("commissionPercent", em.commissionPercent)
                    put("active", em.active)
                    put("updatedAt", em.updatedAt)
                    put("syncStatus", em.syncStatus)
                    put("isDeleted", em.isDeleted)
                }
            }))
            put("attendance", JSONArray(attendance.map { a ->
                JSONObject().apply {
                    put("id", a.id)
                    put("userId", a.userId)
                    put("storeId", a.storeId)
                    put("employeeId", a.employeeId)
                    put("employeeName", a.employeeName)
                    put("shiftLabel", a.shiftLabel)
                    put("clockInAt", a.clockInAt)
                    if (a.clockOutAt != null) put("clockOutAt", a.clockOutAt)
                    put("regularHours", a.regularHours)
                    put("overtimeHours", a.overtimeHours)
                    put("status", a.status)
                    put("note", a.note)
                    put("updatedAt", a.updatedAt)
                    put("syncStatus", a.syncStatus)
                    put("isDeleted", a.isDeleted)
                }
            }))
            put("leaves", JSONArray(leaves.map { lv ->
                JSONObject().apply {
                    put("id", lv.id)
                    put("userId", lv.userId)
                    put("storeId", lv.storeId)
                    put("employeeId", lv.employeeId)
                    put("employeeName", lv.employeeName)
                    put("leaveType", lv.leaveType)
                    put("startDateLabel", lv.startDateLabel)
                    put("endDateLabel", lv.endDateLabel)
                    put("daysCount", lv.daysCount)
                    put("reason", lv.reason)
                    put("status", lv.status)
                    put("reviewedBy", lv.reviewedBy)
                    put("createdAt", lv.createdAt)
                    put("updatedAt", lv.updatedAt)
                    put("syncStatus", lv.syncStatus)
                    put("isDeleted", lv.isDeleted)
                }
            }))
            put("payroll", JSONArray(payroll.map { py ->
                JSONObject().apply {
                    put("id", py.id)
                    put("userId", py.userId)
                    put("storeId", py.storeId)
                    put("employeeId", py.employeeId)
                    put("employeeName", py.employeeName)
                    put("periodLabel", py.periodLabel)
                    put("basePay", py.basePay)
                    put("overtimePay", py.overtimePay)
                    put("commissionPay", py.commissionPay)
                    put("bonusPay", py.bonusPay)
                    put("deductionAmount", py.deductionAmount)
                    put("netPay", py.netPay)
                    put("status", py.status)
                    put("approvedBy", py.approvedBy)
                    put("createdAt", py.createdAt)
                    put("updatedAt", py.updatedAt)
                    put("syncStatus", py.syncStatus)
                    put("isDeleted", py.isDeleted)
                }
            }))
            put("expenses", JSONArray(expenses.map { e ->
                JSONObject().apply {
                    put("id", e.id)
                    put("userId", e.userId)
                    put("storeId", e.storeId)
                    put("title", e.title)
                    put("category", e.category)
                    put("amount", e.amount)
                    put("vendor", e.vendor)
                    put("receiptNote", e.receiptNote)
                    put("spentAt", e.spentAt)
                    put("updatedAt", e.updatedAt)
                    put("syncStatus", e.syncStatus)
                    put("isDeleted", e.isDeleted)
                }
            }))
            put("auditLogs", JSONArray(auditLogs.map { al ->
                JSONObject().apply {
                    put("id", al.id)
                    put("userId", al.userId)
                    put("storeId", al.storeId)
                    put("actorUid", al.actorUid)
                    put("actorName", al.actorName)
                    put("actorRole", al.actorRole)
                    put("actionType", al.actionType)
                    put("targetType", al.targetType)
                    put("targetId", al.targetId)
                    put("summary", al.summary)
                    put("details", al.details)
                    put("createdAt", al.createdAt)
                    put("syncStatus", al.syncStatus)
                }
            }))
            put("rolePermissions", JSONArray(rolePerms.map { rp ->
                JSONObject().apply {
                    put("id", rp.id)
                    put("userId", rp.userId)
                    put("storeId", rp.storeId)
                    put("roleName", rp.roleName)
                    put("permissionsCsv", rp.permissionsCsv)
                    put("updatedAt", rp.updatedAt)
                    put("syncStatus", rp.syncStatus)
                }
            }))
        }
        root.toString(2)
    }

    suspend fun restoreFromJsonString(
        jsonString: String,
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?,
        currentUserId: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

            val ingredientsList = mutableListOf<IngredientEntity>()
            val ingArr = root.optJSONArray("ingredients") ?: JSONArray()
            for (i in 0 until ingArr.length()) {
                val o = ingArr.getJSONObject(i)
                ingredientsList.add(
                    IngredientEntity(
                        id = o.getString("id"),
                        userId = currentUserId,
                        storeId = o.optString("storeId", DEFAULT_STORE_ID),
                        name = o.getString("name"),
                        category = o.getString("category"),
                        buyPrice = o.getDouble("buyPrice"),
                        buyQty = o.getDouble("buyQty"),
                        buyUnit = o.getString("buyUnit"),
                        yieldPercent = o.getDouble("yieldPercent"),
                        costPerBaseUnit = o.getDouble("costPerBaseUnit"),
                        stockBaseQty = o.optDouble("stockBaseQty", 0.0),
                        minStockBaseQty = o.optDouble("minStockBaseQty", 0.0),
                        syncStatus = "SYNCED",
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }
            if (ingredientsList.isNotEmpty()) dao.upsertIngredients(ingredientsList)

            val menusList = mutableListOf<MenuEntity>()
            val menuArr = root.optJSONArray("menus") ?: JSONArray()
            for (i in 0 until menuArr.length()) {
                val o = menuArr.getJSONObject(i)
                menusList.add(
                    MenuEntity(
                        id = o.getString("id"),
                        userId = currentUserId,
                        storeId = o.optString("storeId", DEFAULT_STORE_ID),
                        name = o.getString("name"),
                        category = o.getString("category"),
                        sellingPrice = o.getDouble("sellingPrice"),
                        deliveryPrice = o.getDouble("deliveryPrice"),
                        gpPercent = o.getDouble("gpPercent"),
                        vatPercent = o.getDouble("vatPercent"),
                        overheadPercent = o.getDouble("overheadPercent"),
                        targetFoodCostPercent = o.getDouble("targetFoodCostPercent"),
                        isSubRecipe = o.getBoolean("isSubRecipe"),
                        subRecipeYieldQty = o.getDouble("subRecipeYieldQty"),
                        subRecipeYieldUnit = o.getString("subRecipeYieldUnit"),
                        syncStatus = "SYNCED",
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }
            if (menusList.isNotEmpty()) dao.upsertMenus(menusList)

            val recipeItemsList = mutableListOf<RecipeItemEntity>()
            val itemArr = root.optJSONArray("recipeItems") ?: JSONArray()
            for (i in 0 until itemArr.length()) {
                val o = itemArr.getJSONObject(i)
                recipeItemsList.add(
                    RecipeItemEntity(
                        id = o.getString("id"),
                        userId = currentUserId,
                        storeId = o.optString("storeId", DEFAULT_STORE_ID),
                        menuId = o.getString("menuId"),
                        itemType = o.getString("itemType"),
                        referenceId = o.optString("referenceId").takeIf { !it.isNullOrBlank() },
                        customName = o.getString("customName"),
                        unitCost = o.getDouble("unitCost"),
                        useQty = o.getDouble("useQty"),
                        useUnit = o.getString("useUnit"),
                        syncStatus = "SYNCED",
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }
            if (recipeItemsList.isNotEmpty()) dao.upsertRecipeItems(recipeItemsList)

            val productsList = mutableListOf<ProductEntity>()
            val prodArr = root.optJSONArray("products") ?: JSONArray()
            for (i in 0 until prodArr.length()) {
                val o = prodArr.getJSONObject(i)
                productsList.add(
                    ProductEntity(
                        id = o.getString("id"),
                        userId = currentUserId,
                        storeId = o.optString("storeId", DEFAULT_STORE_ID),
                        sku = o.optString("sku", ""),
                        barcode = o.optString("barcode", ""),
                        name = o.getString("name"),
                        category = o.getString("category"),
                        linkedMenuId = o.optString("linkedMenuId").takeIf { !it.isNullOrBlank() },
                        sellingPrice = o.getDouble("sellingPrice"),
                        costPrice = o.getDouble("costPrice"),
                        stockUnit = o.optString("stockUnit", "ชิ้น"),
                        currentStock = o.getDouble("currentStock"),
                        minStockThreshold = o.getDouble("minStockThreshold"),
                        trackStock = o.optBoolean("trackStock", true),
                        syncStatus = "SYNCED",
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }
            if (productsList.isNotEmpty()) dao.upsertProducts(productsList)

            val priceHistoryArr = root.optJSONArray("priceHistory") ?: JSONArray()
            val priceHistoryList = buildList {
                for (i in 0 until priceHistoryArr.length()) {
                    val o = priceHistoryArr.getJSONObject(i)
                    add(
                        PriceHistoryEntity(
                            id = o.getString("id"),
                            userId = currentUserId,
                            storeId = o.optString("storeId", DEFAULT_STORE_ID),
                            ingredientId = o.getString("ingredientId"),
                            ingredientName = o.getString("ingredientName"),
                            oldPrice = o.getDouble("oldPrice"),
                            newPrice = o.getDouble("newPrice"),
                            changedAt = o.optLong("changedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (priceHistoryList.isNotEmpty()) dao.insertPriceHistoryList(priceHistoryList)

            val stockMovArr = root.optJSONArray("stockMovements") ?: JSONArray()
            val stockMovList = buildList {
                for (i in 0 until stockMovArr.length()) {
                    val o = stockMovArr.getJSONObject(i)
                    add(
                        StockMovementEntity(
                            id = o.getString("id"),
                            userId = currentUserId,
                            storeId = o.optString("storeId", DEFAULT_STORE_ID),
                            targetType = o.getString("targetType"),
                            targetId = o.getString("targetId"),
                            targetName = o.getString("targetName"),
                            movementType = o.getString("movementType"),
                            quantityDeltaBase = o.getDouble("quantityDeltaBase"),
                            balanceAfterBase = o.getDouble("balanceAfterBase"),
                            unitCode = o.getString("unitCode"),
                            unitCostAtTime = o.optDouble("unitCostAtTime", 0.0),
                            note = o.optString("note", ""),
                            referenceMenuId = o.optString("referenceMenuId").takeIf { !it.isNullOrBlank() },
                            syncStatus = "SYNCED",
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (stockMovList.isNotEmpty()) dao.insertStockMovements(stockMovList)

            if (opsDao != null) {
                val ordersArr = root.optJSONArray("orders") ?: JSONArray()
                val ordersList = buildList {
                    for (i in 0 until ordersArr.length()) {
                        val o = ordersArr.getJSONObject(i)
                        add(
                            OrderEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                orderNumber = o.getString("orderNumber"),
                                idempotencyKey = o.getString("idempotencyKey"),
                                channel = o.optString("channel", "dine_in"),
                                status = o.optString("status", "completed"),
                                paymentMethod = o.optString("paymentMethod", "cash"),
                                customerId = o.optString("customerId").takeIf { !it.isNullOrBlank() },
                                customerName = o.optString("customerName", ""),
                                cashierEmployeeId = o.optString("cashierEmployeeId").takeIf { !it.isNullOrBlank() },
                                cashierName = o.optString("cashierName", ""),
                                subtotalAmount = o.getDouble("subtotalAmount"),
                                discountAmount = o.optDouble("discountAmount", 0.0),
                                totalAmount = o.getDouble("totalAmount"),
                                costAmount = o.optDouble("costAmount", 0.0),
                                cashTendered = o.optDouble("cashTendered", 0.0),
                                changeAmount = o.optDouble("changeAmount", 0.0),
                                slipReference = o.optString("slipReference", ""),
                                note = o.optString("note", ""),
                                voidReason = o.optString("voidReason", ""),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED",
                                isDeleted = o.optBoolean("isDeleted", false)
                            )
                        )
                    }
                }
                if (ordersList.isNotEmpty()) opsDao.upsertOrders(ordersList)

                val orderItemsArr = root.optJSONArray("orderItems") ?: JSONArray()
                val orderItemsList = buildList {
                    for (i in 0 until orderItemsArr.length()) {
                        val o = orderItemsArr.getJSONObject(i)
                        add(
                            OrderItemEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                orderId = o.getString("orderId"),
                                productId = o.getString("productId"),
                                productName = o.getString("productName"),
                                linkedMenuId = o.optString("linkedMenuId").takeIf { !it.isNullOrBlank() },
                                quantity = o.getDouble("quantity"),
                                unitPrice = o.getDouble("unitPrice"),
                                unitCost = o.getDouble("unitCost"),
                                lineTotal = o.getDouble("lineTotal"),
                                lineCost = o.getDouble("lineCost"),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED",
                                isDeleted = o.optBoolean("isDeleted", false)
                            )
                        )
                    }
                }
                if (orderItemsList.isNotEmpty()) opsDao.upsertOrderItems(orderItemsList)

                val custArr = root.optJSONArray("customers") ?: JSONArray()
                val custList = buildList {
                    for (i in 0 until custArr.length()) {
                        val o = custArr.getJSONObject(i)
                        add(
                            CustomerEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                name = o.getString("name"),
                                phone = o.optString("phone", ""),
                                email = o.optString("email", ""),
                                loyaltyPoints = o.optInt("loyaltyPoints", 0),
                                totalSpent = o.optDouble("totalSpent", 0.0),
                                visitCount = o.optInt("visitCount", 0),
                                note = o.optString("note", ""),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED",
                                isDeleted = o.optBoolean("isDeleted", false)
                            )
                        )
                    }
                }
                if (custList.isNotEmpty()) opsDao.upsertCustomers(custList)

                val empArr = root.optJSONArray("employees") ?: JSONArray()
                val empList = buildList {
                    for (i in 0 until empArr.length()) {
                        val o = empArr.getJSONObject(i)
                        add(
                            EmployeeEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                name = o.getString("name"),
                                phone = o.optString("phone", ""),
                                role = o.optString("role", "CASHIER"),
                                monthlySalary = o.optDouble("monthlySalary", 0.0),
                                hourlyRate = o.optDouble("hourlyRate", 60.0),
                                commissionPercent = o.optDouble("commissionPercent", 0.0),
                                active = o.optBoolean("active", true),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED",
                                isDeleted = o.optBoolean("isDeleted", false)
                            )
                        )
                    }
                }
                if (empList.isNotEmpty()) opsDao.upsertEmployees(empList)

                val attArr = root.optJSONArray("attendance") ?: JSONArray()
                val attList = buildList {
                    for (i in 0 until attArr.length()) {
                        val o = attArr.getJSONObject(i)
                        add(
                            AttendanceRecordEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                employeeId = o.getString("employeeId"),
                                employeeName = o.getString("employeeName"),
                                shiftLabel = o.optString("shiftLabel", "กะปกติ"),
                                clockInAt = o.getLong("clockInAt"),
                                clockOutAt = if (o.has("clockOutAt") && !o.isNull("clockOutAt")) o.getLong("clockOutAt") else null,
                                regularHours = o.optDouble("regularHours", 0.0),
                                overtimeHours = o.optDouble("overtimeHours", 0.0),
                                status = o.optString("status", "clocked_in"),
                                note = o.optString("note", ""),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED",
                                isDeleted = o.optBoolean("isDeleted", false)
                            )
                        )
                    }
                }
                if (attList.isNotEmpty()) opsDao.upsertAttendanceList(attList)

                val leavesArr = root.optJSONArray("leaves") ?: JSONArray()
                val leavesList = buildList {
                    for (i in 0 until leavesArr.length()) {
                        val o = leavesArr.getJSONObject(i)
                        add(
                            LeaveRequestEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                employeeId = o.getString("employeeId"),
                                employeeName = o.getString("employeeName"),
                                leaveType = o.optString("leaveType", "personal"),
                                startDateLabel = o.getString("startDateLabel"),
                                endDateLabel = o.getString("endDateLabel"),
                                daysCount = o.optDouble("daysCount", 1.0),
                                reason = o.optString("reason", ""),
                                status = o.optString("status", "pending"),
                                reviewedBy = o.optString("reviewedBy", ""),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED",
                                isDeleted = o.optBoolean("isDeleted", false)
                            )
                        )
                    }
                }
                if (leavesList.isNotEmpty()) opsDao.upsertLeaveRequests(leavesList)

                val payrollArr = root.optJSONArray("payroll") ?: JSONArray()
                val payrollList = buildList {
                    for (i in 0 until payrollArr.length()) {
                        val o = payrollArr.getJSONObject(i)
                        add(
                            PayrollRecordEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                employeeId = o.getString("employeeId"),
                                employeeName = o.getString("employeeName"),
                                periodLabel = o.getString("periodLabel"),
                                basePay = o.getDouble("basePay"),
                                overtimePay = o.optDouble("overtimePay", 0.0),
                                commissionPay = o.optDouble("commissionPay", 0.0),
                                bonusPay = o.optDouble("bonusPay", 0.0),
                                deductionAmount = o.optDouble("deductionAmount", 0.0),
                                netPay = o.getDouble("netPay"),
                                status = o.optString("status", "draft"),
                                approvedBy = o.optString("approvedBy", ""),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED",
                                isDeleted = o.optBoolean("isDeleted", false)
                            )
                        )
                    }
                }
                if (payrollList.isNotEmpty()) opsDao.upsertPayrollList(payrollList)

                val expArr = root.optJSONArray("expenses") ?: JSONArray()
                val expList = buildList {
                    for (i in 0 until expArr.length()) {
                        val o = expArr.getJSONObject(i)
                        add(
                            ExpenseEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                title = o.getString("title"),
                                category = o.optString("category", "other"),
                                amount = o.getDouble("amount"),
                                vendor = o.optString("vendor", ""),
                                receiptNote = o.optString("receiptNote", ""),
                                spentAt = o.optLong("spentAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED",
                                isDeleted = o.optBoolean("isDeleted", false)
                            )
                        )
                    }
                }
                if (expList.isNotEmpty()) opsDao.upsertExpenses(expList)

                val auditArr = root.optJSONArray("auditLogs") ?: JSONArray()
                val auditList = buildList {
                    for (i in 0 until auditArr.length()) {
                        val o = auditArr.getJSONObject(i)
                        add(
                            AuditLogEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                actorUid = o.optString("actorUid", currentUserId),
                                actorName = o.optString("actorName", ""),
                                actorRole = o.optString("actorRole", "OWNER"),
                                actionType = o.getString("actionType"),
                                targetType = o.getString("targetType"),
                                targetId = o.getString("targetId"),
                                summary = o.getString("summary"),
                                details = o.optString("details", ""),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED"
                            )
                        )
                    }
                }
                if (auditList.isNotEmpty()) opsDao.insertAuditLogs(auditList)

                val roleArr = root.optJSONArray("rolePermissions") ?: JSONArray()
                val roleList = buildList {
                    for (i in 0 until roleArr.length()) {
                        val o = roleArr.getJSONObject(i)
                        add(
                            RolePermissionEntity(
                                id = o.getString("id"),
                                userId = currentUserId,
                                storeId = o.optString("storeId", DEFAULT_STORE_ID),
                                roleName = o.getString("roleName"),
                                permissionsCsv = o.getString("permissionsCsv"),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                syncStatus = "SYNCED"
                            )
                        )
                    }
                }
                if (roleList.isNotEmpty()) opsDao.upsertRolePermissions(roleList)
            }

            val profileObj = root.optJSONObject("profile")
            if (profileObj != null) {
                val profile = UserProfileEntity(
                    id = currentUserId,
                    email = profileObj.optString("email", ""),
                    displayName = profileObj.optString("displayName", "เจ้าของร้าน"),
                    isGuest = profileObj.optBoolean("isGuest", false),
                    planTier = profileObj.optString("planTier", "free"),
                    storeId = profileObj.optString("storeId", DEFAULT_STORE_ID),
                    storeName = profileObj.optString("storeName", "Shop Manager"),
                    storeAddress = profileObj.optString("storeAddress", ""),
                    storePhone = profileObj.optString("storePhone", ""),
                    promptPayId = profileObj.optString("promptPayId", ""),
                    activeRole = profileObj.optString("activeRole", "OWNER"),
                    defaultGpPercent = profileObj.optDouble("defaultGpPercent", 30.0),
                    defaultVatPercent = profileObj.optDouble("defaultVatPercent", 7.0),
                    defaultOverheadPercent = profileObj.optDouble("defaultOverheadPercent", 10.0),
                    targetFoodCostPercent = profileObj.optDouble("targetFoodCostPercent", 35.0),
                    referralCode = profileObj.optString("referralCode", ""),
                    referredBy = profileObj.optString("referredBy", ""),
                    referralCount = profileObj.optInt("referralCount", 0),
                    bonusProUntil = profileObj.optLong("bonusProUntil", 0L),
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertProfile(profile)
            }

            val consentArr = root.optJSONArray("consentHistory") ?: JSONArray()
            val consentList = buildList {
                for (i in 0 until consentArr.length()) {
                    val o = consentArr.getJSONObject(i)
                    add(
                        PdpaConsentEntity(
                            id = o.getString("id"),
                            userId = currentUserId,
                            policyVersion = o.optString("policyVersion", "2026.1"),
                            strictlyNecessary = o.optBoolean("strictlyNecessary", true),
                            cloudBackupConsent = o.optBoolean("cloudBackupConsent", false),
                            diagnosticsConsent = o.optBoolean("diagnosticsConsent", false),
                            actionType = o.optString("actionType", "restored"),
                            consentedAt = o.optLong("consentedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (consentList.isNotEmpty()) dao.insertPdpaConsents(consentList)

            exportedAt
        }
    }

    suspend fun saveBackupToFileUri(context: Context, uri: Uri, dao: MenuCostDao, opsDao: ShopOperationsDao?): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportToJsonString(dao, opsDao)
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(json)
                }
            } ?: throw IllegalStateException("ไม่สามารถเปิดไฟล์สำหรับเขียนได้")
        }
    }

    suspend fun restoreFromFileUri(context: Context, uri: Uri, dao: MenuCostDao, opsDao: ShopOperationsDao?, currentUserId: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val stringBuilder = StringBuilder()
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        stringBuilder.append(line).append('\n')
                        line = reader.readLine()
                    }
                }
            } ?: throw IllegalStateException("ไม่สามารถเปิดไฟล์สำหรับอ่านได้")
            restoreFromJsonString(stringBuilder.toString(), dao, opsDao, currentUserId).getOrThrow()
        }
    }

    /**
     * Automatically saves an offline-first JSON snapshot to internal storage whenever records change
     * (create / edit / delete) so user data is durable even before Drive upload runs.
     */
    suspend fun autoSaveLocal(
        context: Context,
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportToJsonString(dao, opsDao)
            val backupFile = File(context.filesDir, AppConfig.LOCAL_AUTO_BACKUP_FILENAME)
            val tmpFile = File(context.filesDir, "${AppConfig.LOCAL_AUTO_BACKUP_FILENAME}.tmp")
            tmpFile.writeText(json, Charsets.UTF_8)
            if (!tmpFile.renameTo(backupFile)) {
                backupFile.writeText(json, Charsets.UTF_8)
                tmpFile.delete()
            }
            val now = System.currentTimeMillis()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putLong(KEY_LAST_AUTO_BACKUP, now).apply()
            now
        }
    }

    suspend fun performAutoBackupOnExit(
        context: Context,
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?
    ): Result<Unit> = autoSaveLocal(context, dao, opsDao).map { Unit }

    fun getLastAutoBackupTimestamp(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_AUTO_BACKUP, 0L)
    }

    fun deleteLocalAutoBackup(context: Context) {
        runCatching {
            File(context.filesDir, AppConfig.LOCAL_AUTO_BACKUP_FILENAME).delete()
            File(context.filesDir, "${AppConfig.LOCAL_AUTO_BACKUP_FILENAME}.tmp").delete()
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_AUTO_BACKUP)
                .apply()
        }
    }
}
