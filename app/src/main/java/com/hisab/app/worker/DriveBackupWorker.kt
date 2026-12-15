package com.hisab.app.worker

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.hisab.app.HisabApp
import java.io.IOException
import java.util.concurrent.TimeUnit

class DriveBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HisabApp ?: return Result.failure()
        val account = GoogleSignIn.getLastSignedInAccount(app) ?: return Result.success()
        val session = app.authRepository.currentSession() ?: app.activeLocalSession() ?: return Result.success()
        if (!app.isAccountReady(session.userId)) return Result.success()

        return try {
            val backupTime = app.driveBackupRepository.backup(session.userId, account)
            applicationContext.sendBroadcast(
                Intent(ACTION_BACKUP_SUCCEEDED)
                    .setPackage(applicationContext.packageName)
                    .putExtra(EXTRA_BACKUP_TIME, backupTime)
            )
            Result.success()
        } catch (error: GoogleJsonResponseException) {
            Log.e(TAG, "Drive backup request failed with HTTP ${error.statusCode}")
            if (error.statusCode == 429 || error.statusCode >= 500) Result.retry() else Result.failure()
        } catch (error: IOException) {
            Log.e(TAG, "Drive backup failed due to an I/O error", error)
            Result.retry()
        } catch (error: Exception) {
            Log.e(TAG, "Drive backup failed: ${error::class.simpleName}", error)
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "DriveBackupWorker"
        private const val WORK_NAME = "hisab_drive_backup_daily"
        private const val IMMEDIATE_WORK_NAME = "hisab_drive_backup_immediate"
        private const val BACKUP_INTERVAL_MILLIS = 24 * 60 * 60 * 1000L
        const val ACTION_BACKUP_SUCCEEDED = "com.hisab.app.action.DRIVE_BACKUP_SUCCEEDED"
        const val EXTRA_BACKUP_TIME = "backup_time"

        fun scheduleDaily(context: Context) {
            val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(24, TimeUnit.HOURS)
                .setConstraints(networkConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueIfDue(context: Context, ownerId: String) {
            val account = GoogleSignIn.getLastSignedInAccount(context) ?: return
            val app = context.applicationContext as? HisabApp ?: return
            val lastBackup = app.driveBackupRepository.lastBackupTime(ownerId, account)
            if (lastBackup > 0L && System.currentTimeMillis() - lastBackup < BACKUP_INTERVAL_MILLIS) return
            enqueueImmediate(context, ExistingWorkPolicy.KEEP)
        }

        fun enqueueAfterSignIn(context: Context) {
            enqueueImmediate(context, ExistingWorkPolicy.REPLACE)
        }

        private fun enqueueImmediate(context: Context, policy: ExistingWorkPolicy) {
            val request = OneTimeWorkRequestBuilder<DriveBackupWorker>()
                .setConstraints(networkConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                policy,
                request
            )
        }

        private fun networkConstraints() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
    }
}
