package com.voltwatch.worker

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.voltwatch.data.local.BatteryDatabase
import com.voltwatch.data.local.BatteryLogEntity

class BatteryLoggingWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = BatteryDatabase.getDatabase(applicationContext)
        val dao = database.batteryLogDao()

        // Get current battery info manually since we're in a worker
        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { ifilter ->
            applicationContext.registerReceiver(null, ifilter)
        }

        batteryStatus?.let { intent ->
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            
            val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
            val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0).toFloat()

            val log = BatteryLogEntity(
                level = level,
                isCharging = isCharging,
                temperature = temp,
                voltage = voltage
            )

            // Log to database
            dao.insertLog(log)
        }

        return Result.success()
    }
}
