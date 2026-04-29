package com.voltwatch.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.voltwatch.service.BatteryMonitorService

/**
 * Restarts the BatteryMonitorService after device reboot.
 * Ensures background tracking persists across reboots.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED && context != null) {
            BatteryMonitorService.start(context)
        }
    }
}
