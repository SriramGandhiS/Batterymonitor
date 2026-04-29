package com.voltwatch

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.voltwatch.service.BatteryLogWorker
import com.voltwatch.service.BatteryMonitorService

/**
 * Application class for VoltWatch.
 * Initializes background workers and creates notification channels on startup.
 */
class VoltWatchApp : Application() {

    override fun onCreate() {
        super.onCreate()
        
        // Start persistent monitoring service
        BatteryMonitorService.start(this)
        
        // Schedule periodic battery logging (every 15 minutes)
        BatteryLogWorker.schedule(this)
    }
}
