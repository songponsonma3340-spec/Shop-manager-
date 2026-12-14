package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PayrollRecordEntity
import com.example.domain.engine.FinancialReportSummary
import com.example.domain.engine.ReportsCalculator
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShopDocumentExporter {

    private val moneyFmt = DecimalFormat("#,##0.00")
    private val qtyFmt = DecimalFormat("#,##0.##")

    fun exportAndShareReceiptPdf(
        context: Context,
        storeName: String,
        order: OrderEntity,
        items: List<OrderItemEntity>
    ): Result<File> = runCatching {
        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(outDir, "receipt_${order.orderNumber}_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(420, 680, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1B7F5C")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#181A1B")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#181A1B")
            textSize = 11f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#6B7280")
            textSize = 10f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            strokeWidth = 1f
        }

        var y = 36f
        val left = 24f
        val right = 396f
        val dateStr = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(order.createdAt))

        c.drawText(storeName.ifBlank { "Shop Manager" }, left, y, titlePaint)
        y += 18f
        c.drawText("ใบเสร็จรับเงิน / RECEIPT  #${order.orderNumber}", left, y, boldPaint)
        y += 15f
        c.drawText("วันที่: $dateStr  |  ช่องทาง: ${order.channel}", left, y, mutedPaint)
        y += 14f
        if (order.customerName.isNotBlank()) {
            c.drawText("ลูกค้า: ${order.customerName}", left, y, mutedPaint)
            y += 14f
        }
        c.drawLine(left, y, right, y, linePaint)
        y += 18f

        items.forEach { item ->
            if (y > 540f) return@forEach
            val name = if (item.productName.length > 26) item.productName.take(25) + "…" else item.productName
            c.drawText("$name x${qtyFmt.format(item.quantity)}", left, y, bodyPaint)
            c.drawText("฿${moneyFmt.format(item.lineTotal)}", 315f, y, bodyPaint)
            y += 17f
        }

        y += 6f
        c.drawLine(left, y, right, y, linePaint)
        y += 18f
        c.drawText("ยอดรวมสินค้า", left, y, bodyPaint)
        c.drawText("฿${moneyFmt.format(order.subtotalAmount)}", 315f, y, bodyPaint)
        y += 16f
        if (order.discountAmount > 0.0) {
            c.drawText("ส่วนลด", left, y, bodyPaint)
            c.drawText("-฿${moneyFmt.format(order.discountAmount)}", 315f, y, bodyPaint)
            y += 16f
        }
        c.drawText("ยอดสุทธิ", left, y, titlePaint)
        c.drawText("฿${moneyFmt.format(order.totalAmount)}", 305f, y, titlePaint)
        y += 18f
        c.drawText("ชำระโดย: ${order.paymentMethod}", left, y, mutedPaint)
        if (order.cashTendered > 0.0) {
            y += 15f
            c.drawText("รับเงิน: ฿${moneyFmt.format(order.cashTendered)}  |  เงินทอน: ฿${moneyFmt.format(order.changeAmount)}", left, y, mutedPaint)
        }
        if (order.slipReference.isNotBlank()) {
            y += 15f
            c.drawText("อ้างอิงสลิป: ${order.slipReference}", left, y, mutedPaint)
        }
        y += 20f
        c.drawText("สถานะ: ${order.status.uppercase(Locale.US)}", left, y, boldPaint)

        doc.finishPage(page)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, outFile, "application/pdf", "ใบเสร็จ #${order.orderNumber}")
        outFile
    }

    fun exportAndSharePayslipPdf(
        context: Context,
        storeName: String,
        payroll: PayrollRecordEntity
    ): Result<File> = runCatching {
        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeEmp = payroll.employeeName.replace(Regex("[^a-zA-Z0-9ก-๙_-]"), "_").take(24)
        val outFile = File(outDir, "payslip_${safeEmp}_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1B7F5C")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#181A1B")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#181A1B")
            textSize = 12f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
        }

        var y = 52f
        val left = 44f
        c.drawText(storeName.ifBlank { "Shop Manager" }, left, y, titlePaint)
        y += 24f
        c.drawText("สลิปเงินเดือนพนักงาน (PAYSLIP)", left, y, boldPaint)
        y += 20f
        c.drawText("พนักงาน: ${payroll.employeeName}  |  งวด: ${payroll.periodLabel}", left, y, bodyPaint)
        y += 16f
        c.drawLine(left, y, 550f, y, linePaint)
        y += 24f

        val rows = listOf(
            "เงินเดือน / ค่าจ้างพื้นฐาน" to payroll.basePay,
            "ค่าล่วงเวลา (OT 1.5x)" to payroll.overtimePay,
            "ค่าคอมมิชชันยอดขาย" to payroll.commissionPay,
            "โบนัส" to payroll.bonusPay,
            "รายการหัก (-)" to -payroll.deductionAmount
        )
        rows.forEach { (label, amount) ->
            c.drawText(label, left, y, bodyPaint)
            c.drawText("฿${moneyFmt.format(amount)}", 420f, y, bodyPaint)
            y += 22f
        }
        y += 8f
        c.drawLine(left, y, 550f, y, linePaint)
        y += 26f
        c.drawText("ยอดรับสุทธิ (Net Pay)", left, y, titlePaint)
        c.drawText("฿${moneyFmt.format(payroll.netPay)}", 410f, y, titlePaint)
        y += 26f
        c.drawText("สถานะ: ${payroll.status}  |  ผู้อนุมัติ: ${payroll.approvedBy.ifBlank { "-" }}", left, y, bodyPaint)

        doc.finishPage(page)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, outFile, "application/pdf", "สลิปเงินเดือน: ${payroll.employeeName}")
        outFile
    }

    fun exportAndShareReportPdf(
        context: Context,
        storeName: String,
        summary: FinancialReportSummary
    ): Result<File> = runCatching {
        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(outDir, "report_${summary.range.name.lowercase()}_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1B7F5C")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#181A1B")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#181A1B")
            textSize = 11.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
        }

        var y = 48f
        val left = 40f
        c.drawText("${storeName.ifBlank { "Shop Manager" }} • รายงานการเงิน", left, y, titlePaint)
        y += 22f
        c.drawText("ช่วงเวลา: ${summary.range.labelTh}  |  บิลสำเร็จ: ${summary.completedOrdersCount}  |  ยกเลิก: ${summary.voidedOrdersCount}", left, y, bodyPaint)
        y += 16f
        c.drawLine(left, y, 555f, y, linePaint)
        y += 24f

        val lines = listOf(
            "ยอดขายก่อนส่วนลด (Gross Sales)" to summary.grossSales,
            "ส่วนลดรวม (Discounts)" to -summary.totalDiscounts,
            "ยอดขายสุทธิ (Net Sales)" to summary.netSales,
            "ต้นทุนขาย (COGS)" to -summary.totalCogs,
            "กำไรขั้นต้น (Gross Profit)" to summary.grossProfit,
            "ค่าใช้จ่ายดำเนินงาน (Expenses)" to -summary.operatingExpenses,
            "เงินเดือนอนุมัติแล้ว (Payroll)" to -summary.approvedPayrollCost,
            "กำไรสุทธิ (Net Profit)" to summary.netProfit,
            "ประมาณการ VAT 7% ในยอดขาย" to summary.estimatedVatAmount
        )
        lines.forEach { (label, amount) ->
            c.drawText(label, left, y, bodyPaint)
            c.drawText("฿${moneyFmt.format(amount)}", 430f, y, bodyPaint)
            y += 20f
        }

        y += 12f
        c.drawLine(left, y, 555f, y, linePaint)
        y += 22f
        c.drawText("สินค้าขายดี (Top Selling SKUs)", left, y, boldPaint)
        y += 20f
        summary.topProducts.take(8).forEach { prod ->
            c.drawText("${prod.name} (${qtyFmt.format(prod.quantitySold)})", left, y, bodyPaint)
            c.drawText("฿${moneyFmt.format(prod.revenue)}", 430f, y, bodyPaint)
            y += 18f
        }

        doc.finishPage(page)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, outFile, "application/pdf", "รายงานร้านค้า (${summary.range.labelTh})")
        outFile
    }

    fun exportAndShareReportCsv(
        context: Context,
        storeName: String,
        summary: FinancialReportSummary
    ): Result<File> = runCatching {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "shop_report_${summary.range.name.lowercase()}_${System.currentTimeMillis()}.csv")
        val csv = ReportsCalculator.buildCsvContent(summary, storeName)
        outFile.writeText(csv, Charsets.UTF_8)
        shareFile(context, outFile, "text/csv", "รายงาน CSV (${summary.range.labelTh})")
        outFile
    }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
