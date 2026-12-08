package com.hisab.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.hisab.app.data.local.entity.Settings
import java.io.File
import java.io.FileOutputStream

enum class HalkhataCardDesign(val bengaliName: String) {
    RED_GOLD("লাল-সোনালি ঐতিহ্যবাহী"),
    FESTIVE_GREEN("সবুজ"),
    CREAM_ALPONA("ক্রিম-আলপনা বর্ডার"),
    MODERN_MINIMAL("আধুনিক মিনিমাল")
}

object HalkhataCardHelper {
    private const val CARD_WIDTH = 600
    private const val CARD_HEIGHT = 820

    val SUGGESTED_INVITATION_TEXTS = listOf(
        "শুভ নববর্ষের প্রীতি ও শুভেচ্ছা! নতুন বাংলা বছর উপলক্ষে আমাদের দোকানে শুভ হালখাতা অনুষ্ঠানের আয়োজন করা হয়েছে। আপনার সাদর উপস্থিতি একান্ত কাম্য।",
        "বিসমিল্লাহির রাহমানির রাহিম। পুরনো বছরের হিসাব চুকিয়ে নতুন খাতায় শুভ সূচনার জন্য আমাদের দোকানের হালখাতা উৎসবে আপনাকে সপরিবারে আমন্ত্রণ।",
        "শুভ হালখাতা! মিষ্টিমুখ ও আন্তরিক শুভেচ্ছা বিনিময়ের মধ্য দিয়ে নতুন বছরের হিসাব শুরু করতে নির্ধারিত তারিখে আমাদের দোকানে আসার অনুরোধ রইল।",
        "আন্তরিক সালাম ও শুভেচ্ছা। আপনার সুদীর্ঘ সহযোগিতার জন্য কৃতজ্ঞতা জানাতে এবং নতুন বছরের শুভ হালখাতা উপলক্ষে আপনাকে বিশেষভাবে আমন্ত্রণ জানাচ্ছি।"
    )

    fun renderCardBitmap(
        design: HalkhataCardDesign,
        settings: Settings,
        eventDateMillis: Long,
        invitationText: String,
        guestName: String
    ): Bitmap {
        val scale = 2
        val bitmap = Bitmap.createBitmap(CARD_WIDTH * scale, CARD_HEIGHT * scale, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale.toFloat(), scale.toFloat())
        drawCard(canvas, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), design, settings, eventDateMillis, invitationText, guestName)
        return bitmap
    }

    fun exportCardPng(
        context: Context,
        design: HalkhataCardDesign,
        settings: Settings,
        eventDateMillis: Long,
        invitationText: String,
        guestName: String
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "halkhata_card_${System.currentTimeMillis()}.png")
        val bitmap = renderCardBitmap(design, settings, eventDateMillis, invitationText, guestName)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file
    }

    fun exportCardPdf(
        context: Context,
        design: HalkhataCardDesign,
        settings: Settings,
        eventDateMillis: Long,
        invitationText: String,
        guestName: String
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "halkhata_card_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(CARD_WIDTH, CARD_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        drawCard(page.canvas, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), design, settings, eventDateMillis, invitationText, guestName)
        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun printCard(
        context: Context,
        design: HalkhataCardDesign,
        settings: Settings,
        eventDateMillis: Long,
        invitationText: String,
        guestName: String
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "হালখাতা_দাওয়াত_${settings.shopName}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("halkhata_card.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(CARD_WIDTH, CARD_HEIGHT, 1).create()
                val page = pdf.startPage(pageInfo)
                drawCard(
                    page.canvas,
                    CARD_WIDTH.toFloat(),
                    CARD_HEIGHT.toFloat(),
                    design,
                    settings,
                    eventDateMillis,
                    invitationText,
                    guestName
                )
                pdf.finishPage(page)
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback.onWriteFailed(it.message)
                }
                pdf.close()
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun drawCard(
        canvas: Canvas,
        width: Float,
        height: Float,
        design: HalkhataCardDesign,
        settings: Settings,
        eventDateMillis: Long,
        invitationText: String,
        guestName: String
    ) {
        val bgColor: Int
        val accentColor: Int
        val borderColor: Int
        val titleColor: Int
        val bodyColor: Int

        when (design) {
            HalkhataCardDesign.RED_GOLD -> {
                bgColor = Color.parseColor("#7B0F1A")
                accentColor = Color.parseColor("#D4AF37")
                borderColor = Color.parseColor("#F5D76E")
                titleColor = Color.parseColor("#FFF8E1")
                bodyColor = Color.parseColor("#FFF3E0")
            }
            HalkhataCardDesign.FESTIVE_GREEN -> {
                bgColor = Color.parseColor("#0B4A38")
                accentColor = Color.parseColor("#C9A227")
                borderColor = Color.parseColor("#26DBC8")
                titleColor = Color.WHITE
                bodyColor = Color.parseColor("#E0F2F1")
            }
            HalkhataCardDesign.CREAM_ALPONA -> {
                bgColor = Color.parseColor("#FAF6EC")
                accentColor = Color.parseColor("#B71C1C")
                borderColor = Color.parseColor("#C9A227")
                titleColor = Color.parseColor("#00393A")
                bodyColor = Color.parseColor("#2E3B3C")
            }
            HalkhataCardDesign.MODERN_MINIMAL -> {
                bgColor = Color.parseColor("#00393A")
                accentColor = Color.parseColor("#26DBC8")
                borderColor = Color.parseColor("#C9A227")
                titleColor = Color.WHITE
                bodyColor = Color.parseColor("#E6F7F6")
            }
        }

        canvas.drawColor(bgColor)

        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(24f, 24f, width - 24f, height - 24f), 20f, 20f, outerBorder)

        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(RectF(38f, 38f, width - 38f, height - 38f), 14f, 14f, innerBorder)

        // Alpona / motif decoration at corners & top
        if (design == HalkhataCardDesign.CREAM_ALPONA || design == HalkhataCardDesign.RED_GOLD) {
            val motifPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val corners = listOf(56f to 56f, width - 56f to 56f, 56f to height - 56f, width - 56f to height - 56f)
            for ((cx, cy) in corners) {
                canvas.drawCircle(cx, cy, 12f, motifPaint)
                canvas.drawCircle(cx, cy, 5f, motifPaint)
            }
        }

        // Top Ornamental Emblem (Mangal Ghat / Diamond motif)
        val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val path = Path().apply {
            moveTo(width / 2f, 68f)
            lineTo(width / 2f + 22f, 90f)
            lineTo(width / 2f, 112f)
            lineTo(width / 2f - 22f, 90f)
            close()
        }
        canvas.drawPath(path, emblemPaint)

        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("শুভ হালখাতা", width / 2f, 152f, bannerPaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 2f
        }
        canvas.drawLine(width * 0.25f, 170f, width * 0.75f, 170f, dividerPaint)

        val shopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(settings.shopName.ifBlank { "আমার দোকান" }, width / 2f, 224f, shopPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bodyColor
            textSize = 16f
            textAlign = Paint.Align.CENTER
        }
        if (settings.shopAddress.isNotBlank()) {
            canvas.drawText(settings.shopAddress, width / 2f, 256f, subPaint)
        }
        if (settings.shopPhone.isNotBlank()) {
            canvas.drawText("মোবাইল: ${BengaliFormat.toBengaliDigits(settings.shopPhone)}", width / 2f, 282f, subPaint)
        }

        // Date Pill
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 40
        }
        canvas.drawRoundRect(RectF(width * 0.18f, 308f, width * 0.82f, 358f), 25f, 25f, pillBg)
        canvas.drawRoundRect(RectF(width * 0.18f, 308f, width * 0.82f, 358f), 25f, 25f, innerBorder)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = 19f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("তারিখ: ${BengaliFormat.formatDate(eventDateMillis)}", width / 2f, 340f, datePaint)

        // Guest Name
        val guestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val recipient = if (guestName.isNotBlank()) "প্রিয় $guestName," else "সুধী,"
        canvas.drawText(recipient, width / 2f, 412f, guestPaint)

        // Multiline Invitation Body
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bodyColor
            textSize = 18f
        }
        val bodyWidth = (width - 140f).toInt()
        val staticLayout = StaticLayout.Builder
            .obtain(invitationText, 0, invitationText.length, textPaint, bodyWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(70f, 444f)
        staticLayout.draw(canvas)
        canvas.restore()

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 16f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("বিনীত — ${settings.shopName.ifBlank { "দোকান কর্তৃপক্ষ" }}", width / 2f, height - 86f, footerPaint)
    }
}
