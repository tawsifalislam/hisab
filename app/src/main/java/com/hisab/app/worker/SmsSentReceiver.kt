package com.hisab.app.worker

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val customerId = intent.getLongExtra(EXTRA_CUSTOMER_ID, -1L)
        val sendId = intent.getStringExtra(EXTRA_SEND_ID) ?: return
        val partCount = intent.getIntExtra(EXTRA_PART_COUNT, 0)
        if (customerId < 0L || partCount < 1) return

        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val receivedKey = "$sendId:received"
        val failedKey = "$sendId:failed"
        val received = preferences.getInt(receivedKey, 0) + 1
        val failed = preferences.getBoolean(failedKey, false) || resultCode != Activity.RESULT_OK
        val complete = received >= partCount
        preferences.edit().apply {
            if (complete) {
                remove(receivedKey)
                remove(failedKey)
            } else {
                putInt(receivedKey, received)
                putBoolean(failedKey, failed)
            }
        }.commit()

        context.sendBroadcast(
            Intent(ACTION_SMS_STATUS)
                .setPackage(context.packageName)
                .putExtra(EXTRA_CUSTOMER_ID, customerId)
                .putExtra(EXTRA_SEND_ID, sendId)
                .putExtra(EXTRA_COMPLETE, complete)
                .putExtra(EXTRA_FAILED, failed)
        )
    }

    companion object {
        const val ACTION_SMS_STATUS = "com.hisab.app.action.SMS_STATUS"
        const val EXTRA_CUSTOMER_ID = "customer_id"
        const val EXTRA_SEND_ID = "send_id"
        const val EXTRA_PART_COUNT = "part_count"
        const val EXTRA_COMPLETE = "complete"
        const val EXTRA_FAILED = "failed"
        private const val PREFERENCES = "sms_send_results"
    }
}
