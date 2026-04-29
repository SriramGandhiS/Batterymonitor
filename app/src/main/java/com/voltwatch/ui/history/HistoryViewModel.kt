package com.voltwatch.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voltwatch.data.local.BatteryLogEntity
import com.voltwatch.data.repository.BatteryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for the History/Analytics screen.
 *
 * Exposes historical battery logs as a reactive StateFlow
 * collected from the Room database via the Repository.
 */
class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BatteryRepository(application)

    /** All logs, most recent first. */
    val batteryLogs: StateFlow<List<BatteryLogEntity>> = repository.getRecentLogs(200)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Logs from the last 24 hours for charting. */
    val last24HoursLogs: StateFlow<List<BatteryLogEntity>> = repository.getLogsSince(
        System.currentTimeMillis() - (24 * 60 * 60 * 1000L)
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filter state
    private val _selectedFilter = MutableStateFlow(TimeFilter.ALL)
    val selectedFilter: StateFlow<TimeFilter> = _selectedFilter.asStateFlow()

    fun setFilter(filter: TimeFilter) {
        _selectedFilter.value = filter
    }
}

enum class TimeFilter(val label: String, val hours: Int) {
    LAST_6H("6h", 6),
    LAST_24H("24h", 24),
    LAST_7D("7d", 168),
    ALL("All", Int.MAX_VALUE)
}
