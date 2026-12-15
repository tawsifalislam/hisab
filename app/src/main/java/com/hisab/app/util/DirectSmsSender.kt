package com.hisab.app.util

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager
import com.hisab.app.worker.SmsSentReceiver
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

object DirectSmsSender {
    private val requestCodes = AtomicInteger(1)

    fun send(context: Context, customerId: Long, phone: String, message: String): String {
        val cleanPhone = BengaliFormat.fromBengaliDigits(phone).trim()
        require(cleanPhone.isNotBlank()) { "ফোন নম্বর দেওয়া নেই" }
        require(message.isNotBlank()) { "বার্তা খালি রাখা যাবে না" }

        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
        } else {
            SmsManager.getDefault()
        }
        val parts = smsManager.divideMessage(message)
        val sendId = UUID.randomUUID().toString()
        val sentIntents = ArrayList<PendingIntent>(parts.size)
        repeat(parts.size) {
            val callbackIntent = Intent(context, SmsSentReceiver::class.java)
                .putExtra(SmsSentReceiver.EXTRA_CUSTOMER_ID, customerId)
                .putExtra(SmsSentReceiver.EXTRA_SEND_ID, sendId)
                .putExtra(SmsSentReceiver.EXTRA_PART_COUNT, parts.size)
            sentIntents += PendingIntent.getBroadcast(
                context,
                requestCodes.getAndIncrement(),
                callbackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        smsManager.sendMultipartTextMessage(cleanPhone, null, parts, sentIntents, null)
        return sendId
    }
}
