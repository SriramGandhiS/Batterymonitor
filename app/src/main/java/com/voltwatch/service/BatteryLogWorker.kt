package com.voltwatch.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.voltwatch.data.repository.BatteryRepository
import java.util.concurrent.TimeUnit

/**
 * WorkManager periodic worker that logs battery state every 15 minutes.
 * WorkManager guarantees execution even when the app is killed,
 * respecting Doze mode and battery optimizations.
 */
class BatteryLogWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val WORK_NAME = "battery_log_worker"

        /** Enqueues the periodic 15-minute logging task. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<BatteryLogWorker>(
                15, TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /** Cancels the periodic logging task. */
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    override suspend fun doWork(): Result {
        return try {
            val repository = BatteryRepository(applicationContext)
            val batteryInfo = repository.getBatteryInfo(applicationContext)
            repository.logBatteryData(batteryInfo)
            // Clean logs older than 7 days to prevent storage bloat
            repository.cleanOldLogs(7)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
