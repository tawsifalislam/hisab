package com.hisab.app.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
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
        val session = app.authRepository.currentSession() ?: return Result.success()
        if (!app.isAccountReady(session.userId)) return Result.success()
        return try {
            app.cloudSyncRepository.syncAccount(session.userId)
            Result.success()
        } catch (error: Exception) {
            Log.e("CloudSyncWorker", "Background sync failed: ${error::class.simpleName}")
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "hisab_cloud_sync"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
