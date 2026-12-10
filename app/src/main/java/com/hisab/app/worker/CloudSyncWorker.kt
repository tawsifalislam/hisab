package com.hisab.app.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.hisab.app.HisabApp
import java.util.concurrent.TimeUnit

class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? HisabApp ?: return Result.failure()
        val session = app.authRepository.currentSession() ?: app.activeLocalSession() ?: return Result.success()
        if (!app.isAccountReady(session.userId)) return Result.success()
        return try {
            app.cloudSyncRepository.syncAccount(session.userId)
            val googleAccount = com.google.android.gms.auth.api.signin.GoogleSignIn
                .getLastSignedInAccount(app)
            if (googleAccount != null) {
                app.driveBackupRepository.backup(session.userId, googleAccount)
            }
            Result.success()
        } catch (error: Exception) {
            Log.e("CloudSyncWorker", "Background sync failed: ${error::class.simpleName}")
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "hisab_cloud_sync"
        private const val IMMEDIATE_WORK_NAME = "hisab_cloud_sync_immediate"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraints())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(networkConstraints())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
        }

        private fun networkConstraints() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
    }
}
