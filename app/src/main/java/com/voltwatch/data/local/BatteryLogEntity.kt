package com.voltwatch.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for persisting battery log snapshots.
 * Logged every 15 minutes by WorkManager.
 */
@Entity(tableName = "battery_logs")
data class BatteryLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val level: Int,
    val temperature: Float,
    val voltage: Float,
    val isCharging: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)
