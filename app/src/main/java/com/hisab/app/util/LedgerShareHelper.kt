package com.hisab.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.LedgerEntryWithBalance
import java.io.File
import java.io.FileOutputStream

object LedgerShareHelper {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun exportCustomerLedgerPdf(
        context: Context,
        settings: Settings,
        customer: Customer,
        entries: List<LedgerEntryWithBalance>,
        totalBaki: Double
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "hisab_${customer.id}_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val rowsPerPage = 22
        val chunks = if (entries.isEmpty()) listOf(emptyList()) else entries.chunked(rowsPerPage)

        chunks.forEachIndexed { pageIndex, pageEntries ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdf.startPage(pageInfo)
            drawLedgerCanvas(
                canvas = page.canvas,
                width = PAGE_WIDTH.toFloat(),
                height = PAGE_HEIGHT.toFloat(),
                settings = settings,
                customer = customer,
                entries = pageEntries,
                totalBaki = totalBaki,
                pageLabel = if (chunks.size > 1) "পাতা ${BengaliFormat.formatInt(pageIndex + 1)}/${BengaliFormat.formatInt(chunks.size)}" else ""
            )
            pdf.finishPage(page)
        }

        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        return file
    }

    fun exportCustomerLedgerImage(
        context: Context,
        settings: Settings,
        customer: Customer,
        entries: List<LedgerEntryWithBalance>,
        totalBaki: Double
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "hisab_page_${customer.id}_${System.currentTimeMillis()}.png")

        val visibleEntries = entries.takeLast(24)
        val scale = 2
        val dynamicHeight = maxOf(842, 320 + visibleEntries.size * 28)
        val bitmap = Bitmap.createBitmap(PAGE_WIDTH * scale, dynamicHeight * scale, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale.toFloat(), scale.toFloat())

        drawLedgerCanvas(
            canvas = canvas,
            width = PAGE_WIDTH.toFloat(),
            height = dynamicHeight.toFloat(),
            settings = settings,
            customer = customer,
            entries = visibleEntries,
            totalBaki = totalBaki,
            pageLabel = if (entries.size > visibleEntries.size) "সর্বশেষ ${BengaliFormat.formatInt(visibleEntries.size)}টি লেনদেন" else ""
        )

        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }

    private fun drawLedgerCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        settings: Settings,
        customer: Customer,
        entries: List<LedgerEntryWithBalance>,
        totalBaki: Double,
        pageLabel: String
    ) {
        canvas.drawColor(Color.parseColor("#FAF6EC"))

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00393A")
        }
        canvas.drawRect(0f, 0f, width, 110f, headerPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9A227")
            strokeWidth = 4f
        }
        canvas.drawLine(0f, 110f, width, 110f, goldPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9F4F0")
            textSize = 12f
        }
        canvas.drawText(settings.shopName.ifBlank { "হিসাব খাতা" }, MARGIN, 42f, titlePaint)
        if (settings.shopAddress.isNotBlank()) {
            canvas.drawText(settings.shopAddress, MARGIN, 64f, subHeaderPaint)
        }
        if (settings.shopPhone.isNotBlank()) {
            canvas.drawText("ফোন: ${BengaliFormat.toBengaliDigits(settings.shopPhone)}", MARGIN, 84f, subHeaderPaint)
        }
        val dateText = "তারিখ: ${BengaliFormat.formatDate(System.currentTimeMillis())}"
        val dateWidth = subHeaderPaint.measureText(dateText)
        canvas.drawText(dateText, width - MARGIN - dateWidth, 42f, subHeaderPaint)

        // Customer Box
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRect(MARGIN, 128f, width - MARGIN, 206f, cardPaint)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D5CEBC")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRect(MARGIN, 128f, width - MARGIN, 206f, borderPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#102526")
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A6364")
            textSize = 12f
        }
        canvas.drawText("কাস্টমার: ${customer.name}", MARGIN + 12f, 152f, textPaint)
        canvas.drawText("ফোন: ${BengaliFormat.toBengaliDigits(customer.phone.ifBlank { "-" })}  |  গ্রাম: ${customer.village.ifBlank { "-" }}", MARGIN + 12f, 174f, smallPaint)
        if (pageLabel.isNotBlank()) {
            canvas.drawText(pageLabel, MARGIN + 12f, 194f, smallPaint)
        }

        val bakiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (totalBaki > 0) Color.parseColor("#C62828") else Color.parseColor("#1B5E20")
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }
        val bakiLabel = "মোট বাকি: ${BengaliFormat.formatTaka(totalBaki)}"
        val bakiW = bakiPaint.measureText(bakiLabel)
        canvas.drawText(bakiLabel, width - MARGIN - 12f - bakiW, 168f, bakiPaint)

        // Table Header
        var y = 230f
        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6EFEF") }
        canvas.drawRect(MARGIN, y - 18f, width - MARGIN, y + 10f, tableHeaderBg)

        val colDate = MARGIN + 8f
        val colDesc = MARGIN + 115f
        val colType = MARGIN + 305f
        val colAmount = MARGIN + 375f
        val colBalance = MARGIN + 455f

        val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00393A")
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("তারিখ", colDate, y, colHeaderPaint)
        canvas.drawText("বিবরণ", colDesc, y, colHeaderPaint)
        canvas.drawText("ধরন", colType, y, colHeaderPaint)
        canvas.drawText("টাকা", colAmount, y, colHeaderPaint)
        canvas.drawText("ব্যালেন্স", colBalance, y, colHeaderPaint)

        y += 24f
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#102526")
            textSize = 11f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2DCCB")
            strokeWidth = 1f
        }

        if (entries.isEmpty()) {
            canvas.drawText("কোনো লেনদেন নেই", colDate, y + 10f, smallPaint)
        } else {
            for (item in entries) {
                val entry = item.entry
                val dateStr = BengaliFormat.formatShortDate(entry.date)
                val desc = entry.description.ifBlank { entry.paymentMethod.bengaliLabel }.take(26)
                val typeStr = if (entry.type == EntryType.BAKI) "+বাকি" else "−জমা"
                val amountColor = if (entry.type == EntryType.BAKI) Color.parseColor("#C62828") else Color.parseColor("#1B5E20")

                canvas.drawText(dateStr, colDate, y, rowPaint)
                canvas.drawText(desc, colDesc, y, rowPaint)

                rowPaint.color = amountColor
                canvas.drawText(typeStr, colType, y, rowPaint)
                canvas.drawText(BengaliFormat.formatTaka(entry.amount), colAmount, y, rowPaint)

                rowPaint.color = Color.parseColor("#102526")
                canvas.drawText(BengaliFormat.formatTaka(item.runningBalance), colBalance, y, rowPaint)

                canvas.drawLine(MARGIN, y + 8f, width - MARGIN, y + 8f, linePaint)
                y += 25f
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A6364")
            textSize = 10f
        }
        canvas.drawText("হিসাব অ্যাপ (অফলাইন খাতা)", MARGIN, height - 24f, footerPaint)
    }
}
