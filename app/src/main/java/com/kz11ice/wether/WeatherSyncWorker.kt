package com.kz11ice.wether

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return Result.success()
    }

    companion object {
        private const val PERIODIC_NAME = "wether_hourly_sync"
        private const val MANUAL_NAME = "wether_manual_sync"

        fun enqueuePeriodic(context: Context) {
            val req = PeriodicWorkRequestBuilder<WeatherSyncWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun enqueueNow(context: Context) {
            val req = OneTimeWorkRequestBuilder<WeatherSyncWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                MANUAL_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }
}
