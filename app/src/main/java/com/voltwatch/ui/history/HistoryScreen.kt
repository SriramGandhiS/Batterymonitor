package com.voltwatch.ui.history

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltwatch.data.local.BatteryLogEntity
import com.voltwatch.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

data class BatterySession(
    val type: SessionType,
    val startLevel: Int,
    val endLevel: Int,
    val startTime: Long,
    val endTime: Long,
    val avgTemp: Float,
    val logsCount: Int
)

enum class SessionType { CHARGING, DISCHARGING }

@Composable
fun HistoryScreen(viewModel: HistoryViewModel) {
    val logs by viewModel.batteryLogs.collectAsState()
    val sessions = remember(logs) { groupLogsIntoSessions(logs) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoltBackground)
            .padding(horizontal = 24.dp)
            .padding(top = 48.dp), // More top padding for full screen notch
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Usage Insights",
            style = MaterialTheme.typography.headlineMedium,
            color = VoltOnSurface,
            fontWeight = FontWeight.Black
        )
        Text(
            text = "Grouped sessions per charge",
            style = MaterialTheme.typography.bodyMedium,
            color = VoltOnSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (sessions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Gathering more data...", color = VoltOnSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                items(sessions) { session ->
                    SessionItem(session)
                }
            }
        }
    }
}

@Composable
fun SessionItem(session: BatterySession) {
    val sdf = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val durationMin = (session.endTime - session.startTime) / (1000 * 60)
    val durationText = if (durationMin >= 60) "${durationMin / 60}h ${durationMin % 60}m" else "${durationMin}m"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (session.type == SessionType.CHARGING) VoltPrimary.copy(alpha = 0.2f) else VoltAccent.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (session.type == SessionType.CHARGING) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                    contentDescription = null,
                    tint = if (session.type == SessionType.CHARGING) VoltGreen else VoltAccent
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (session.type == SessionType.CHARGING) "Charging Session" else "Discharge Cycle",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = VoltOnSurface
                )
                Text(
                    text = "${sdf.format(Date(session.startTime))} - ${sdf.format(Date(session.endTime))} ($durationText)",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoltOnSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${session.startLevel}% → ${session.endLevel}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (session.type == SessionType.CHARGING) VoltGreen else VoltRed
                )
                Text(
                    text = "${String.format("%.1f", session.avgTemp)}°C avg",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoltOnSurfaceVariant
                )
            }
        }
    }
}

fun groupLogsIntoSessions(logs: List<BatteryLogEntity>): List<BatterySession> {
    if (logs.isEmpty()) return emptyList()
    
    val sessions = mutableListOf<BatterySession>()
    val sortedLogs = logs.sortedBy { it.timestamp }
    
    var currentType = if (sortedLogs[0].isCharging) SessionType.CHARGING else SessionType.DISCHARGING
    var startIdx = 0
    
    for (i in 1 until sortedLogs.size) {
        val type = if (sortedLogs[i].isCharging) SessionType.CHARGING else SessionType.DISCHARGING
        if (type != currentType) {
            // End session
            val sessionLogs = sortedLogs.subList(startIdx, i)
            sessions.add(createSession(sessionLogs, currentType))
            
            // Start new session
            currentType = type
            startIdx = i
        }
    }
    
    // Add last session
    val lastLogs = sortedLogs.subList(startIdx, sortedLogs.size)
    sessions.add(createSession(lastLogs, currentType))
    
    return sessions.reversed() // Recent first
}

fun createSession(logs: List<BatteryLogEntity>, type: SessionType): BatterySession {
    return BatterySession(
        type = type,
        startLevel = logs.first().level,
        endLevel = logs.last().level,
        startTime = logs.first().timestamp,
        endTime = logs.last().timestamp,
        avgTemp = logs.map { it.temperature }.average().toFloat(),
        logsCount = logs.size
    )
}
