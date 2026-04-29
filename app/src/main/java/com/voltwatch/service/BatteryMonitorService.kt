package com.voltwatch.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.voltwatch.MainActivity
import com.voltwatch.R
import com.voltwatch.data.preferences.AlertPreferences
import com.voltwatch.data.repository.BatteryRepository
import com.voltwatch.receiver.BatteryReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Foreground Service that monitors battery level in real-time.
 * Checks against the user-configured alert threshold and
 * fires a system notification when the target is hit.
 *
 * Uses a dynamically registered BroadcastReceiver for
 * ACTION_BATTERY_CHANGED events.
 */
class BatteryMonitorService : Service() {

    companion object {
        const val MONITOR_CHANNEL_ID = "voltwatch_monitor"
        const val ALERT_CHANNEL_ID = "voltwatch_alert"
        const val MONITOR_NOTIFICATION_ID = 1
        const val ALERT_NOTIFICATION_ID = 2

        fun start(context: Context) {
            val intent = Intent(context, BatteryMonitorService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, BatteryMonitorService::class.java)
            context.stopService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: BatteryRepository
    private lateinit var alertPreferences: AlertPreferences
    private var batteryReceiver: BatteryReceiver? = null

    override fun onCreate() {
        super.onCreate()
        repository = BatteryRepository(applicationContext)
        alertPreferences = repository.alertPreferences
        createNotificationChannels()
        startForeground(MONITOR_NOTIFICATION_ID, buildMonitorNotification("Monitoring battery..."))
        registerBatteryReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        unregisterBatteryReceiver()
        serviceScope.cancel()
    }

    private fun registerBatteryReceiver() {
        batteryReceiver = BatteryReceiver { percentage, isCharging, temp, voltage, health ->
            val chargingText = if (isCharging) "⚡ Charging" else "🔋 Discharging"
            val notification = buildMonitorNotification("$percentage% · $temp°C · $chargingText")
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(MONITOR_NOTIFICATION_ID, notification)

            // Check alert threshold
            serviceScope.launch {
                checkAlertThreshold(percentage)
            }

            // Check temperature alert
            if (temp >= 40.0f) {
                fireHighTempNotification(temp)
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        registerReceiver(batteryReceiver, filter)
    }

    private fun fireHighTempNotification(temp: Float) {
        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("⚠️ High Temperature Alert")
            .setContentText("Your battery temperature is $temp°C! Please cool down your device.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(ALERT_NOTIFICATION_ID + 100, notification)
    }

    private fun unregisterBatteryReceiver() {
        batteryReceiver?.let {
            try { unregisterReceiver(it) } catch (_: Exception) {}
        }
        batteryReceiver = null
    }

    private suspend fun checkAlertThreshold(currentLevel: Int) {
        val enabled = alertPreferences.alertEnabled.first()
        val triggered = alertPreferences.alertTriggered.first()
        val target = alertPreferences.targetPercentage.first()

        if (enabled && !triggered && target in 0..100 && currentLevel == target) {
            alertPreferences.setAlertTriggered(true)
            fireAlertNotification(target)
        }
    }

    private fun fireAlertNotification(targetLevel: Int) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("⚡ VoltWatch Alert")
            .setContentText("Battery has reached your target of $targetLevel%!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(ALERT_NOTIFICATION_ID, notification)
    }

    private fun buildMonitorNotification(text: String): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, MONITOR_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("VoltWatch Active")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(NotificationManager::class.java)

        val monitorChannel = NotificationChannel(
            MONITOR_CHANNEL_ID,
            "Battery Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent notification for battery monitoring"
        }

        val alertChannel = NotificationChannel(
            ALERT_CHANNEL_ID,
            "Battery Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when battery reaches target level"
            enableVibration(true)
            enableLights(true)
        }

        nm.createNotificationChannel(monitorChannel)
        nm.createNotificationChannel(alertChannel)
    }
}
