package com.voltwatch.ui.dashboard

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voltwatch.data.repository.BatteryRepository
import com.voltwatch.domain.model.BatteryInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel for the Dashboard screen.
 *
 * Responsibilities:
 * - Exposes live battery info as a StateFlow
 * - Manages alert preferences (target percentage)
 * - Provides charging speed estimation (bonus feature)
 *
 * Uses AndroidViewModel to access ApplicationContext for
 * BroadcastReceiver registration without leaking Activity references.
 */
class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BatteryRepository(application)
    private val groqRepository = com.voltwatch.data.repository.GroqRepository()

    private val _batteryInfo = MutableStateFlow(BatteryInfo())
    val batteryInfo: StateFlow<BatteryInfo> = _batteryInfo.asStateFlow()

    val targetPercentage = repository.alertPreferences.targetPercentage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -1)

    val alertEnabled = repository.alertPreferences.alertEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val alertTriggered = repository.alertPreferences.alertTriggered
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Macro charging: smooth decimal percentage
    private val _precisePercentage = MutableStateFlow(0f)
    val precisePercentage: StateFlow<Float> = _precisePercentage.asStateFlow()

    // Bonus: Charging speed estimation
    private val _estimatedTimeToFull = MutableStateFlow<String?>(null)
    val estimatedTimeToFull: StateFlow<String?> = _estimatedTimeToFull.asStateFlow()

    private var lastChargeLevel: Int = -1
    private var lastChargeTime: Long = 0L
    private var macroJob: kotlinx.coroutines.Job? = null

    init {
        refreshBatteryInfo()
        fetchAiInsights()
    }

    private fun fetchAiInsights() {
        viewModelScope.launch {
            val current = _batteryInfo.value
            val response = groqRepository.fetchBatteryInsights(
                current.level,
                current.chargingType,
                current.temperature
            )
            
            if (response.isNotBlank()) {
                val insights = response.lines()
                    .map { it.trim().removePrefix("-").removePrefix("*").trim() }
                    .filter { it.isNotBlank() }
                    .take(3)
                
                _batteryInfo.value = _batteryInfo.value.copy(aiInsights = insights)
            } else {
                _batteryInfo.value = _batteryInfo.value.copy(aiInsights = listOf("Insights currently unavailable"))
            }
        }
    }

    /** Refresh battery info from system. Called by Activity on receiver events. */
    fun refreshBatteryInfo() {
        val context = getApplication<Application>()
        val info = repository.getBatteryInfo(context)
        val oldInfo = _batteryInfo.value
        _batteryInfo.value = info
        
        // Jitter fix: Only reset precise level if integer level changed or if it was 0
        if (info.level != oldInfo.level || _precisePercentage.value == 0f) {
            _precisePercentage.value = info.level.toFloat()
            if (info.isCharging && info.level < 100) {
                simulateMacroCharging()
            }
        } else if (info.isCharging && macroJob?.isActive != true) {
            simulateMacroCharging()
        }
        
        updateChargingEstimate(info)
    }

    private fun simulateMacroCharging() {
        macroJob?.cancel()
        macroJob = viewModelScope.launch {
            val startLevel = _batteryInfo.value.level
            var currentPrecise = _precisePercentage.value
            
            while (isActive && _batteryInfo.value.isCharging && _batteryInfo.value.level == startLevel) {
                _precisePercentage.value = currentPrecise
                delay(2000) // Realistic slow increment
                currentPrecise += 0.01f
                if (currentPrecise >= startLevel + 1f) break
            }
        }
    }

    fun setAlertTarget(percentage: Int) {
        viewModelScope.launch {
            repository.alertPreferences.setTargetPercentage(percentage)
        }
    }

    fun clearAlert() {
        viewModelScope.launch {
            repository.alertPreferences.clearAlert()
        }
    }

    /**
     * Bonus: Estimates time remaining to 100% based on observed charge rate.
     * Uses simple linear extrapolation from two data points.
     */
    private fun updateChargingEstimate(info: BatteryInfo) {
        if (!info.isCharging) {
            _estimatedTimeToFull.value = null
            lastChargeLevel = -1
            lastChargeTime = 0L
            return
        }

        if (info.level >= 100) {
            _estimatedTimeToFull.value = "Fully Charged"
            return
        }

        // Use system estimate if available (> 0)
        if (info.remainingTimeMs > 0) {
            val hours = info.remainingTimeMs / (1000 * 60 * 60)
            val minutes = (info.remainingTimeMs % (1000 * 60 * 60)) / (1000 * 60)
            _estimatedTimeToFull.value = when {
                hours > 0 -> "${hours}h ${minutes}m to full"
                minutes > 0 -> "${minutes}m to full"
                else -> "Almost full"
            }
            return
        }

        // Fallback: Manual calculation (requires at least 1% change)
        val currentTime = System.currentTimeMillis()
        if (lastChargeLevel < 0 || lastChargeTime == 0L) {
            lastChargeLevel = info.level
            lastChargeTime = currentTime
            _estimatedTimeToFull.value = "Analyzing Speed..."
            return
        }

        val levelDiff = info.level - lastChargeLevel
        val timeDiff = currentTime - lastChargeTime

        if (levelDiff > 0 && timeDiff > 0) {
            val msPerPercent = timeDiff.toDouble() / levelDiff
            val remaining = 100 - info.level
            val msRemaining = (remaining * msPerPercent).toLong()

            val hours = msRemaining / (1000 * 60 * 60)
            val minutes = (msRemaining % (1000 * 60 * 60)) / (1000 * 60)

            _estimatedTimeToFull.value = when {
                hours > 0 -> "${hours}h ${minutes}m to full"
                minutes > 0 -> "${minutes}m to full"
                else -> "Almost full"
            }
            
            lastChargeLevel = info.level
            lastChargeTime = currentTime
        }
    }
}
