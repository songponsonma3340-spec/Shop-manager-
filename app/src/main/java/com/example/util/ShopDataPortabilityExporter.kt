package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.local.dao.MenuCostDao
import com.example.data.local.dao.ShopOperationsDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter

/**
 * Exports all user & store data in open formats (JSON / UTF-8 BOM CSV)
 * to fulfill Thai PDPA Right to Data Portability.
 */
object ShopDataPortabilityExporter {

    suspend fun exportAllDataAsCsvToUri(
        context: Context,
        uri: Uri,
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val csv = buildFullDataPortabilityCsv(dao, opsDao)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                // UTF-8 BOM so Thai characters open cleanly in Microsoft Excel
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                    writer.write(csv)
                }
            } ?: throw IllegalStateException("ไม่สามารถเปิดไฟล์ปลายทางเพื่อส่งออกข้อมูลได้")
        }
    }

    suspend fun buildFullDataPortabilityCsv(
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?
    ): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        val profile = dao.getActiveProfileOnce()
        sb.appendLine("# SHOP MANAGER - PDPA DATA PORTABILITY EXPORT")
        sb.appendLine("exported_at,${System.currentTimeMillis()}")
        sb.appendLine()

        sb.appendLine("[PROFILE]")
        sb.appendLine("user_id,display_name,email,store_id,store_name,store_phone,store_address,promptpay_id,plan_tier")
        if (profile != null) {
            sb.appendLine(
                listOf(
                    profile.id,
                    profile.displayName,
                    profile.email,
                    profile.storeId,
                    profile.storeName,
                    profile.storePhone,
                    profile.storeAddress,
                    profile.promptPayId,
                    profile.planTier
                ).joinToString(",") { csvEscape(it) }
            )
        }
        sb.appendLine()

        sb.appendLine("[PDPA_CONSENT_LOG]")
        sb.appendLine("id,policy_version,strictly_necessary,cloud_backup_consent,diagnostics_consent,action_type,consented_at")
        dao.getAllPdpaConsentsOnce().forEach { c ->
            sb.appendLine(
                listOf(
                    c.id,
                    c.policyVersion,
                    c.strictlyNecessary.toString(),
                    c.cloudBackupConsent.toString(),
                    c.diagnosticsConsent.toString(),
                    c.actionType,
                    c.consentedAt.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
        sb.appendLine()

        sb.appendLine("[INGREDIENTS]")
        sb.appendLine("id,name,category,buy_price,buy_qty,buy_unit,yield_percent,cost_per_base_unit,stock_base_qty")
        dao.getAllIngredientsIncludingDeleted().filter { !it.isDeleted }.forEach { ing ->
            sb.appendLine(
                listOf(
                    ing.id,
                    ing.name,
                    ing.category,
                    ing.buyPrice.toString(),
                    ing.buyQty.toString(),
                    ing.buyUnit,
                    ing.yieldPercent.toString(),
                    ing.costPerBaseUnit.toString(),
                    ing.stockBaseQty.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
        sb.appendLine()

        sb.appendLine("[MENUS]")
        sb.appendLine("id,name,category,selling_price,delivery_price,gp_percent,vat_percent,is_sub_recipe")
        dao.getAllMenusIncludingDeleted().filter { !it.isDeleted }.forEach { m ->
            sb.appendLine(
                listOf(
                    m.id,
                    m.name,
                    m.category,
                    m.sellingPrice.toString(),
                    m.deliveryPrice.toString(),
                    m.gpPercent.toString(),
                    m.vatPercent.toString(),
                    m.isSubRecipe.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
        sb.appendLine()

        sb.appendLine("[PRODUCTS]")
        sb.appendLine("id,sku,barcode,name,category,selling_price,cost_price,current_stock,stock_unit")
        dao.getAllProductsIncludingDeleted().filter { !it.isDeleted }.forEach { p ->
            sb.appendLine(
                listOf(
                    p.id,
                    p.sku,
                    p.barcode,
                    p.name,
                    p.category,
                    p.sellingPrice.toString(),
                    p.costPrice.toString(),
                    p.currentStock.toString(),
                    p.stockUnit
                ).joinToString(",") { csvEscape(it) }
            )
        }
        sb.appendLine()

        if (opsDao != null) {
            sb.appendLine("[ORDERS]")
            sb.appendLine("id,order_number,channel,status,payment_method,total_amount,cost_amount,created_at")
            opsDao.getAllOrdersOnce().filter { !it.isDeleted }.forEach { o ->
                sb.appendLine(
                    listOf(
                        o.id,
                        o.orderNumber,
                        o.channel,
                        o.status,
                        o.paymentMethod,
                        o.totalAmount.toString(),
                        o.costAmount.toString(),
                        o.createdAt.toString()
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            sb.appendLine()

            sb.appendLine("[CUSTOMERS]")
            sb.appendLine("id,name,phone,email,loyalty_points,total_spent,visit_count")
            opsDao.getAllCustomersOnce().filter { !it.isDeleted }.forEach { cust ->
                sb.appendLine(
                    listOf(
                        cust.id,
                        cust.name,
                        cust.phone,
                        cust.email,
                        cust.loyaltyPoints.toString(),
                        cust.totalSpent.toString(),
                        cust.visitCount.toString()
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            sb.appendLine()

            sb.appendLine("[EMPLOYEES]")
            sb.appendLine("id,name,phone,role,monthly_salary,hourly_rate,active")
            opsDao.getAllEmployeesOnce().filter { !it.isDeleted }.forEach { emp ->
                sb.appendLine(
                    listOf(
                        emp.id,
                        emp.name,
                        emp.phone,
                        emp.role,
                        emp.monthlySalary.toString(),
                        emp.hourlyRate.toString(),
                        emp.active.toString()
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            sb.appendLine()

            sb.appendLine("[EXPENSES]")
            sb.appendLine("id,title,category,amount,vendor,spent_at")
            opsDao.getAllExpensesOnce().filter { !it.isDeleted }.forEach { exp ->
                sb.appendLine(
                    listOf(
                        exp.id,
                        exp.title,
                        exp.category,
                        exp.amount.toString(),
                        exp.vendor,
                        exp.spentAt.toString()
                    ).joinToString(",") { csvEscape(it) }
                )
            }
        }
        sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val cleaned = raw.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(',') || cleaned.contains('"')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
