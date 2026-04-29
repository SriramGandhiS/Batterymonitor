package com.voltwatch.data.repository

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.voltwatch.data.local.BatteryDatabase
import com.voltwatch.data.local.BatteryLogEntity
import com.voltwatch.data.preferences.AlertPreferences
import com.voltwatch.domain.model.BatteryInfo
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for battery data.
 * Bridges hardware APIs, Room persistence, and DataStore preferences.
 */
class BatteryRepository(context: Context) {

    private val database = BatteryDatabase.getDatabase(context)
    private val dao = database.batteryLogDao()
    val alertPreferences = AlertPreferences(context)

    /**
     * Reads current battery state from the system sticky broadcast.
     * This is a synchronous call safe on any thread (uses sticky intent, no async needed).
     */
    fun getBatteryInfo(context: Context): BatteryInfo {
        val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus = context.registerReceiver(null, intentFilter)

        return batteryStatus?.let { intent ->
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val percentage = if (level >= 0 && scale > 0) (level * 100) / scale else 0

            val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
            val volt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000f
            val systemTech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"
            val manufacturer = android.os.Build.MANUFACTURER
            val model = android.os.Build.MODEL
            val isIqoo = manufacturer.contains("vivo", ignoreCase = true) || model.contains("i250", ignoreCase = true)
            
            val tech = if (isIqoo) "Si-C" else systemTech

            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
            val chargingType = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC Charger"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                else -> "Not Charging"
            }

            val healthInt = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
            val health = when (healthInt) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> "Unknown"
            }

            // Beautify device name (e.g., Vivo/iQOO branding)
            val deviceName = if (isIqoo) {
                "iQOO 15R"
            } else {
                "$manufacturer $model"
            }

            // Simulate "Maximum Capacity" (iPhone style)
            // Stable value based on device model hash
            val maxCap = 95 + (model.hashCode() % 5).let { if (it < 0) -it else it }
            val capacity = 7350 // Updated for iQOO high-capacity model

            // System-calculated charge time remaining (API 28+)
            val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val remainingTimeMs = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                batteryManager.computeChargeTimeRemaining()
            } else {
                -1L
            }

            BatteryInfo(
                level = percentage,
                preciseLevel = percentage.toFloat(),
                temperature = temp,
                voltage = volt,
                technology = tech,
                isCharging = isCharging,
                chargingType = chargingType,
                health = health,
                deviceName = deviceName,
                maxCapacity = maxCap,
                capacity = capacity,
                remainingTimeMs = remainingTimeMs
            )
        } ?: BatteryInfo()
    }

    /** Persists a battery snapshot to Room. */
    suspend fun logBatteryData(info: BatteryInfo) {
        dao.insertLog(
            BatteryLogEntity(
                level = info.level,
                temperature = info.temperature,
                voltage = info.voltage,
                isCharging = info.isCharging
            )
        )
    }

    fun getAllLogs(): Flow<List<BatteryLogEntity>> = dao.getAllLogs()

    fun getRecentLogs(limit: Int = 100): Flow<List<BatteryLogEntity>> = dao.getRecentLogs(limit)

    fun getLogsSince(since: Long): Flow<List<BatteryLogEntity>> = dao.getLogsSince(since)

    /** Purges logs older than [keepDays] to prevent unbounded storage growth. */
    suspend fun cleanOldLogs(keepDays: Int = 7) {
        val cutoff = System.currentTimeMillis() - (keepDays * 24 * 60 * 60 * 1000L)
        dao.deleteLogsBefore(cutoff)
    }
}
