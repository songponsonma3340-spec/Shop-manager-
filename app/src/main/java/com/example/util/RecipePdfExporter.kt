package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.entity.MenuEntity
import com.example.domain.model.MenuCostAnalysis
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RecipePdfExporter {

    private val currencyFmt = DecimalFormat("#,##0.00")
    private val qtyFmt = DecimalFormat("#,##0.##")

    fun exportAndShareMenuPdf(
        context: Context,
        menu: MenuEntity,
        analysis: MenuCostAnalysis
    ): Result<File> = runCatching {
        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeFileName = menu.name
            .replace(Regex("[^a-zA-Z0-9ก-๙_-]"), "_")
            .take(40)
            .ifBlank { "recipe_sheet" }
        val outFile = File(pdfDir, "${safeFileName}_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1B7F5C")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#5C5F62")
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#181A1B")
            textSize = 13f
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
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
        }

        var y = 48f
        val left = 40f
        val right = 555f

        canvas.drawText("STANDARD RECIPE & COST SHEET", left, y, subtitlePaint)
        y += 24f
        canvas.drawText(menu.name, left, y, titlePaint)
        y += 18f
        val dateStr = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText(
            "หมวดหมู่: ${menu.category}  |  สเกลสูตร: x${qtyFmt.format(analysis.batchMultiplier)}  |  วันที่: $dateStr",
            left,
            y,
            subtitlePaint
        )
        y += 14f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 24f

        // Cost & Profit Summary Box
        canvas.drawText("1. สรุปต้นทุนและกำไร (ต่อ 1 เสิร์ฟ)", left, y, sectionPaint)
        y += 18f
        canvas.drawText("• ต้นทุนวัตถุดิบ & สูตรย่อย: ฿${currencyFmt.format(analysis.ingredientCost + analysis.subRecipeCost)}", left + 8f, y, bodyPaint)
        canvas.drawText("• บรรจุภัณฑ์: ฿${currencyFmt.format(analysis.packagingCost)}", 310f, y, bodyPaint)
        y += 16f
        canvas.drawText("• ค่าใช้จ่ายแฝง (${qtyFmt.format(menu.overheadPercent)}%): ฿${currencyFmt.format(analysis.overheadCost)}", left + 8f, y, bodyPaint)
        canvas.drawText("• ต้นทุนรวมสุทธิ: ฿${currencyFmt.format(analysis.totalCost)}", 310f, y, sectionPaint)
        y += 18f

        if (!menu.isSubRecipe) {
            canvas.drawText(
                "• หน้าร้าน: ขาย ฿${currencyFmt.format(analysis.sellingPrice)}  |  Food Cost ${qtyFmt.format(analysis.foodCostPercent)}%  |  กำไรสุทธิ ฿${currencyFmt.format(analysis.dineInProfit)} (${qtyFmt.format(analysis.dineInMarginPercent)}%)",
                left + 8f,
                y,
                bodyPaint
            )
            y += 16f
            canvas.drawText(
                "• เดลิเวอรี (GP ${qtyFmt.format(analysis.gpPercent)}% + VAT ${qtyFmt.format(analysis.vatPercent)}%): ขาย ฿${currencyFmt.format(analysis.deliveryPrice)}  |  รับสุทธิ ฿${currencyFmt.format(analysis.deliveryNetReceived)}  |  กำไร ฿${currencyFmt.format(analysis.deliveryProfit)}",
                left + 8f,
                y,
                bodyPaint
            )
            y += 16f
            canvas.drawText(
                "• ราคาขายแนะนำ (เป้า FC ${qtyFmt.format(menu.targetFoodCostPercent)}%): หน้าร้าน ฿${currencyFmt.format(analysis.recommendedDineInPrice)}  |  เดลิเวอรีเทียบเท่าหน้าร้าน ฿${currencyFmt.format(analysis.recommendedDeliveryPrice)}",
                left + 8f,
                y,
                mutedPaint
            )
        } else {
            canvas.drawText(
                "• ผลผลิตสูตรย่อย: ${qtyFmt.format(menu.subRecipeYieldQty)} ${menu.subRecipeYieldUnit}  |  ต้นทุน ฿${DecimalFormat("#,##0.0000").format(analysis.subRecipeCostPerBaseUnit)} / หน่วยฐาน",
                left + 8f,
                y,
                bodyPaint
            )
        }

        y += 18f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 24f

        // Recipe Items Table
        canvas.drawText(
            "2. รายการส่วนผสมมาตรฐาน (สเกล x${qtyFmt.format(analysis.batchMultiplier)} | ต้นทุนรวมชุดนี้ ฿${currencyFmt.format(analysis.scaledTotalCost)})",
            left,
            y,
            sectionPaint
        )
        y += 20f
        canvas.drawText("รายการ", left + 4f, y, subtitlePaint)
        canvas.drawText("ประเภท", 250f, y, subtitlePaint)
        canvas.drawText("ปริมาณ", 355f, y, subtitlePaint)
        canvas.drawText("ต้นทุน (฿)", 475f, y, subtitlePaint)
        y += 8f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 16f

        analysis.itemBreakdowns.forEach { item ->
            if (y > 780f) return@forEach
            val displayName = if (item.name.length > 30) item.name.take(29) + "…" else item.name
            canvas.drawText(displayName, left + 4f, y, bodyPaint)
            canvas.drawText(item.itemType.labelTh, 250f, y, mutedPaint)
            canvas.drawText("${qtyFmt.format(item.scaledQty)} ${item.useUnit}", 355f, y, bodyPaint)
            canvas.drawText("฿${currencyFmt.format(item.scaledCost)}", 475f, y, bodyPaint)
            y += 18f
        }

        y += 12f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 16f
        canvas.drawText("Generated by Shop Manager • All-in-One Shop Management System", left, y, mutedPaint)

        doc.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            doc.writeTo(fos)
        }
        doc.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ใบสูตรมาตรฐาน: ${menu.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "ส่งออกใบสรุปสูตร (PDF)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        outFile
    }
}
