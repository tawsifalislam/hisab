package com.hisab.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.hisab.app.HisabApp
import com.hisab.app.MainActivity
import com.hisab.app.R
import com.hisab.app.util.BengaliFormat
import java.util.concurrent.TimeUnit

class BakiReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HisabApp ?: return Result.success()
        val session = app.authRepository.currentSession() ?: return Result.success()
        if (!app.isAccountReady(session.userId)) return Result.success()
        val overdueCustomers = app.repositoriesFor(session.userId).customer.getOverdueCustomersSnapshot()
        if (overdueCustomers.isEmpty()) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ensureChannel(applicationContext)

        val totalOverdue = overdueCustomers.sumOf { it.totalBaki }
        val title = "বাকির তাগাদা রিমাইন্ডার"
        val message = "${BengaliFormat.formatInt(overdueCustomers.size)} জন কাস্টমারের ৩০ দিনের বেশি পুরনো মোট ${BengaliFormat.formatTaka(totalOverdue)} বাকি আছে।"

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_REMINDERS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.hisab_logo_teal)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "hisab_baki_reminder_daily"
        private const val CHANNEL_ID = "hisab_baki_reminders"
        private const val NOTIFICATION_ID = 3001
        const val EXTRA_OPEN_REMINDERS = "open_reminders"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "বাকির তাগাদা",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "৩০ দিনের বেশি পুরনো বাকি থাকলে মনে করিয়ে দেয়"
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun scheduleDaily(context: Context) {
            val request = PeriodicWorkRequestBuilder<BakiReminderWorker>(24, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
