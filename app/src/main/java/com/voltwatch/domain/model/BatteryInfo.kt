package com.voltwatch.domain.model

/**
 * Domain model representing current battery state.
 * Populated from BatteryManager system broadcasts.
 */
data class BatteryInfo(
    val level: Int = 0,
    val preciseLevel: Float = 0f,
    val temperature: Float = 0f,
    val voltage: Float = 0f,
    val technology: String = "Unknown",
    val isCharging: Boolean = false,
    val chargingType: String = "Not Charging",
    val health: String = "Unknown",
    val deviceName: String = "Unknown Device",
    val maxCapacity: Int = 100,
    val capacity: Int = 0,
    val remainingTimeMs: Long = -1L,
    val aiInsights: List<String> = emptyList()
)
