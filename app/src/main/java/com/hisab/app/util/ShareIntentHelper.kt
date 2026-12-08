package com.hisab.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.net.URLEncoder

object ShareIntentHelper {

    fun formatTagadaMessage(template: String, customerName: String, bakiAmount: Double): String {
        return template
            .replace("{নাম}", customerName)
            .replace("{টাকা}", BengaliFormat.formatTaka(bakiAmount))
    }

    fun formatHalkhataMessage(
        template: String,
        customerName: String,
        bakiAmount: Double,
        eventDateMillis: Long,
        shopName: String
    ): String {
        return template
            .replace("{নাম}", customerName)
            .replace("{টাকা}", BengaliFormat.formatTaka(bakiAmount))
            .replace("{তারিখ}", BengaliFormat.formatDate(eventDateMillis))
            .replace("{দোকান}", shopName)
    }

    fun dialPhone(context: Context, phone: String) {
        val cleanPhone = BengaliFormat.fromBengaliDigits(phone).trim()
        if (cleanPhone.isBlank()) {
            Toast.makeText(context, "ফোন নম্বর দেওয়া নেই", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "কল অ্যাপ খোলা যায়নি", Toast.LENGTH_SHORT).show() }
    }

    fun sendSms(context: Context, phone: String, message: String) {
        val cleanPhone = BengaliFormat.fromBengaliDigits(phone).trim()
        val uri = if (cleanPhone.isNotBlank()) Uri.parse("smsto:$cleanPhone") else Uri.parse("smsto:")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "SMS অ্যাপ পাওয়া যায়নি", Toast.LENGTH_SHORT).show() }
    }

    fun sendWhatsAppMessage(context: Context, phone: String, message: String) {
        val digits = BengaliFormat.fromBengaliDigits(phone).filter { it.isDigit() }
        val normalizedPhone = when {
            digits.startsWith("880") -> digits
            digits.startsWith("01") && digits.length == 11 -> "88$digits"
            else -> digits
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = if (normalizedPhone.isNotBlank()) {
            "https://wa.me/$normalizedPhone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(waIntent) }
            .onFailure {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(Intent.createChooser(shareIntent, "মেসেজ পাঠান"))
            }
    }

    fun shareText(context: Context, text: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        caption: String,
        preferWhatsApp: Boolean = true
    ) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (preferWhatsApp) {
            val pm = context.packageManager
            val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
            for (pkg in waPackages) {
                val targeted = Intent(baseIntent).setPackage(pkg)
                if (targeted.resolveActivity(pm) != null) {
                    context.startActivity(targeted)
                    return
                }
            }
        }
        context.startActivity(Intent.createChooser(baseIntent, "শেয়ার করুন"))
    }
}
