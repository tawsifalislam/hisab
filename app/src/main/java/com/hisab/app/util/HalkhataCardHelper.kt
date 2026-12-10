package com.hisab.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import android.text.TextUtils
import com.hisab.app.data.local.entity.Settings
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.roundToInt

enum class HalkhataCardDesign(val bengaliName: String) {
    TEMPLATE_1("ক্রিম-লাল"),
    TEMPLATE_2("কালো অলঙ্কার"),
    TEMPLATE_3("লাল-সোনালি"),
    TEMPLATE_4("লাল ফুলেল")
}

object HalkhataCardHelper {
    private const val CARD_WIDTH = 600

    private data class CardLayout(
        val titleY: Float?,
        val shopY: Float,
        val addressY: Float,
        val phoneY: Float,
        val dateTop: Float,
        val dateBottom: Float,
        val dateTextY: Float,
        val guestY: Float,
        val invitationTop: Float,
        val invitationBottom: Float,
        val panel: Boolean = false
    )

    private data class CardTemplate(
        val assetName: String,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val cropWidth: Int,
        val cropHeight: Int,
        val fallbackColor: Int,
        val titleColor: Int,
        val bodyColor: Int,
        val accentColor: Int,
        val layout: CardLayout
    )

    private val templates = mapOf(
        HalkhataCardDesign.TEMPLATE_1 to CardTemplate(
            assetName = "halkhata/halkhata_template_1.jpg",
            left = 0.092f, top = 0.206f, right = 0.906f, bottom = 0.792f,
            cropWidth = 293, cropHeight = 211,
            fallbackColor = Color.parseColor("#F8F1D9"),
            titleColor = Color.parseColor("#49352D"),
            bodyColor = Color.parseColor("#49352D"),
            accentColor = Color.parseColor("#8E1B24"),
            layout = CardLayout(
                titleY = null, shopY = 0.47f, addressY = 0.535f, phoneY = 0.59f,
                dateTop = 0.62f, dateBottom = 0.72f, dateTextY = 0.686f,
                guestY = 0.765f, invitationTop = 0.79f, invitationBottom = 0.95f
            )
        ),
        HalkhataCardDesign.TEMPLATE_2 to CardTemplate(
            assetName = "halkhata/halkhata_template_2.jpg",
            left = 0.108f, top = 0.229f, right = 0.895f, bottom = 0.727f,
            cropWidth = 436, cropHeight = 276,
            fallbackColor = Color.WHITE,
            titleColor = Color.parseColor("#242424"),
            bodyColor = Color.parseColor("#242424"),
            accentColor = Color.BLACK,
            layout = CardLayout(
                titleY = null, shopY = 0.35f, addressY = 0.405f, phoneY = 0.46f,
                dateTop = 0.49f, dateBottom = 0.59f, dateTextY = 0.556f,
                guestY = 0.66f, invitationTop = 0.70f, invitationBottom = 0.94f
            )
        ),
        HalkhataCardDesign.TEMPLATE_3 to CardTemplate(
            assetName = "halkhata/halkhata_template_3.jpg",
            left = 0.061f, top = 0.190f, right = 0.937f, bottom = 0.811f,
            cropWidth = 485, cropHeight = 344,
            fallbackColor = Color.parseColor("#C52630"),
            titleColor = Color.parseColor("#FFE7A0"),
            bodyColor = Color.WHITE,
            accentColor = Color.parseColor("#F5D76E"),
            layout = CardLayout(
                titleY = null, shopY = 0.345f, addressY = 0.405f, phoneY = 0.45f,
                dateTop = 0.47f, dateBottom = 0.57f, dateTextY = 0.536f,
                guestY = 0.625f, invitationTop = 0.66f, invitationBottom = 0.79f,
                panel = true
            )
        ),
        HalkhataCardDesign.TEMPLATE_4 to CardTemplate(
            assetName = "halkhata/halkhata_template_4.jpg",
            left = 0.286f, top = 0.218f, right = 0.713f, bottom = 0.712f,
            cropWidth = 251, cropHeight = 163,
            fallbackColor = Color.parseColor("#FFFDF7"),
            titleColor = Color.parseColor("#3A3028"),
            bodyColor = Color.parseColor("#3A3028"),
            accentColor = Color.parseColor("#9E202B"),
            layout = CardLayout(
                titleY = 0.23f, shopY = 0.37f, addressY = 0.43f, phoneY = 0.49f,
                dateTop = 0.52f, dateBottom = 0.62f, dateTextY = 0.586f,
                guestY = 0.69f, invitationTop = 0.73f, invitationBottom = 0.93f
            )
        )
    )
    private val croppedBitmapCache = mutableMapOf<HalkhataCardDesign, Bitmap?>()

    fun cardAspectRatio(design: HalkhataCardDesign): Float {
        val template = templates.getValue(design)
        return template.cropWidth.toFloat() / template.cropHeight
    }

    private fun cardHeight(design: HalkhataCardDesign): Int =
        (CARD_WIDTH / cardAspectRatio(design)).roundToInt()

    private fun croppedTemplate(context: Context, design: HalkhataCardDesign): Bitmap? =
        synchronized(croppedBitmapCache) {
            if (croppedBitmapCache.containsKey(design)) {
                croppedBitmapCache[design]
            } else {
                val template = templates.getValue(design)
                val bitmap = try {
                    context.assets.open(template.assetName).use { stream ->
                        val decoded = BitmapFactory.decodeStream(stream)
                        if (decoded == null) {
                            null
                        } else {
                            val left = (decoded.width * template.left).roundToInt()
                            val top = (decoded.height * template.top).roundToInt()
                            val right = (decoded.width * template.right).roundToInt()
                            val bottom = (decoded.height * template.bottom).roundToInt()
                            Bitmap.createBitmap(decoded, left, top, right - left, bottom - top)
                                .also { if (it !== decoded) decoded.recycle() }
                        }
                    }
                } catch (_: IOException) {
                    null
                } catch (_: RuntimeException) {
                    null
                }
                croppedBitmapCache[design] = bitmap
                bitmap
            }
        }

    val SUGGESTED_INVITATION_TEXTS = listOf(
        "শুভ নববর্ষের প্রীতি ও শুভেচ্ছা! নতুন বাংলা বছর উপলক্ষে আমাদের দোকানে শুভ হালখাতা অনুষ্ঠানের আয়োজন করা হয়েছে। আপনার সাদর উপস্থিতি একান্ত কাম্য।",
        "বিসমিল্লাহির রাহমানির রাহিম। পুরনো বছরের হিসাব চুকিয়ে নতুন খাতায় শুভ সূচনার জন্য আমাদের দোকানের হালখাতা উৎসবে আপনাকে সপরিবারে আমন্ত্রণ।",
        "শুভ হালখাতা! মিষ্টিমুখ ও আন্তরিক শুভেচ্ছা বিনিময়ের মধ্য দিয়ে নতুন বছরের হিসাব শুরু করতে নির্ধারিত তারিখে আমাদের দোকানে আসার অনুরোধ রইল।",
        "আন্তরিক সালাম ও শুভেচ্ছা। আপনার সুদীর্ঘ সহযোগিতার জন্য কৃতজ্ঞতা জানাতে এবং নতুন বছরের শুভ হালখাতা উপলক্ষে আপনাকে বিশেষভাবে আমন্ত্রণ জানাচ্ছি।"
    )

    fun renderCardBitmap(
        context: Context,
        design: HalkhataCardDesign,
        settings: Settings,
        eventDateMillis: Long,
        invitationText: String,
        guestName: String
    ): Bitmap {
        val scale = 2
        val height = cardHeight(design)
        val bitmap = Bitmap.createBitmap(CARD_WIDTH * scale, height * scale, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale.toFloat(), scale.toFloat())
        drawCard(
            context, canvas, CARD_WIDTH.toFloat(), height.toFloat(),
            design, settings, eventDateMillis, invitationText, guestName
        )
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
        val bitmap = renderCardBitmap(context, design, settings, eventDateMillis, invitationText, guestName)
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
        val height = cardHeight(design)
        val pageInfo = PdfDocument.PageInfo.Builder(CARD_WIDTH, height, 1).create()
        val page = pdf.startPage(pageInfo)
        drawCard(
            context, page.canvas, CARD_WIDTH.toFloat(), height.toFloat(),
            design, settings, eventDateMillis, invitationText, guestName
        )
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
        val height = cardHeight(design)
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
                val pageInfo = PdfDocument.PageInfo.Builder(CARD_WIDTH, height, 1).create()
                val page = pdf.startPage(pageInfo)
                drawCard(
                    context,
                    page.canvas,
                    CARD_WIDTH.toFloat(),
                    height.toFloat(),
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
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        design: HalkhataCardDesign,
        settings: Settings,
        eventDateMillis: Long,
        invitationText: String,
        guestName: String
    ) {
        val template = templates.getValue(design)
        val image = croppedTemplate(context, design)
        canvas.drawColor(template.fallbackColor)
        image?.let {
            val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(it, null, RectF(0f, 0f, width, height), imagePaint)
        }

        if (template.layout.panel) {
            val sampledColor = image?.getPixel(
                (image.width * 0.88f).roundToInt().coerceIn(0, image.width - 1),
                (image.height * 0.50f).roundToInt().coerceIn(0, image.height - 1)
            )
            val panelColor = sampledColor
                ?.takeIf {
                    Color.red(it) > 100 &&
                        Color.green(it) < 110 &&
                        Color.red(it) > Color.green(it) * 1.5f &&
                        Color.red(it) > Color.blue(it) * 1.5f
                }
                ?: template.fallbackColor
            val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = panelColor }
            canvas.drawRect(
                RectF(width * 0.08f, height * 0.28f, width * 0.92f, height * 0.80f),
                panelPaint
            )
        }

        val layout = template.layout
        layout.titleY?.let { titleY ->
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.accentColor
                textSize = width * 0.045f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            drawFittedText(canvas, "শুভ হালখাতা", width / 2f, height * titleY, width * 0.72f, titlePaint)
        }

        val shopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.titleColor
            textSize = width * 0.043f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        drawFittedText(
            canvas,
            settings.shopName.ifBlank { "আমার দোকান" },
            width / 2f,
            height * layout.shopY,
            width * 0.78f,
            shopPaint
        )

        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.bodyColor
            textSize = width * 0.026f
            textAlign = Paint.Align.CENTER
        }
        if (settings.shopAddress.isNotBlank()) {
            drawFittedText(
                canvas, settings.shopAddress, width / 2f, height * layout.addressY,
                width * 0.78f, detailPaint
            )
        }
        if (settings.shopPhone.isNotBlank()) {
            drawFittedText(
                canvas,
                "মোবাইল: ${BengaliFormat.toBengaliDigits(settings.shopPhone)}",
                width / 2f,
                height * layout.phoneY,
                width * 0.78f,
                detailPaint
            )
        }

        val dateBounds = RectF(
            width * 0.18f, height * layout.dateTop,
            width * 0.82f, height * layout.dateBottom
        )
        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.accentColor
            alpha = 34
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.accentColor
            style = Paint.Style.STROKE
            strokeWidth = width * 0.003f
        }
        canvas.drawRoundRect(dateBounds, height * 0.045f, height * 0.045f, pillFill)
        canvas.drawRoundRect(dateBounds, height * 0.045f, height * 0.045f, pillBorder)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.titleColor
            textSize = width * 0.029f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        drawFittedText(
            canvas,
            "তারিখ: ${BengaliFormat.formatDate(eventDateMillis)}",
            width / 2f,
            height * layout.dateTextY,
            width * 0.60f,
            datePaint
        )

        val guestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.accentColor
            textSize = width * 0.031f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val recipient = if (guestName.isNotBlank()) "প্রিয় $guestName," else "সুধী,"
        drawFittedText(
            canvas, recipient, width / 2f, height * layout.guestY,
            width * 0.78f, guestPaint
        )

        if (invitationText.isNotBlank()) {
            val bodyWidth = (width * 0.76f).toInt()
            val maxHeight = height * (layout.invitationBottom - layout.invitationTop)
            var textSize = width * 0.025f
            var staticLayout: StaticLayout
            do {
                val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = template.bodyColor
                    this.textSize = textSize
                }
                val maxLines = (maxHeight / (textSize * 1.15f)).toInt().coerceAtLeast(1)
                staticLayout = StaticLayout.Builder
                    .obtain(invitationText, 0, invitationText.length, textPaint, bodyWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.05f)
                    .setIncludePad(false)
                    .setMaxLines(maxLines)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .build()
                if (staticLayout.height <= maxHeight || textSize <= width * 0.017f) break
                textSize -= 1f
            } while (textSize > width * 0.017f)

            canvas.save()
            canvas.clipRect(
                (width - bodyWidth) / 2f,
                height * layout.invitationTop,
                (width + bodyWidth) / 2f,
                height * layout.invitationBottom
            )
            canvas.translate((width - bodyWidth) / 2f, height * layout.invitationTop)
            staticLayout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baseline: Float,
        maxWidth: Float,
        paint: Paint
    ) {
        val originalSize = paint.textSize
        val measuredWidth = paint.measureText(text)
        if (measuredWidth > maxWidth && measuredWidth > 0f) {
            paint.textSize = originalSize * maxWidth / measuredWidth
        }
        canvas.drawText(text, centerX, baseline, paint)
        paint.textSize = originalSize
    }
}
