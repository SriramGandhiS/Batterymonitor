package com.voltwatch.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltwatch.ui.components.AlertInputDialog
import com.voltwatch.ui.components.BatteryGauge
import com.voltwatch.ui.components.StatCard
import com.voltwatch.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(viewModel: DashboardViewModel, onAnalyzeClick: () -> Unit) {
    val batteryInfo by viewModel.batteryInfo.collectAsState()
    val targetPercentage by viewModel.targetPercentage.collectAsState()
    val alertEnabled by viewModel.alertEnabled.collectAsState()
    val alertTriggered by viewModel.alertTriggered.collectAsState()
    val precisePercentage by viewModel.precisePercentage.collectAsState()
    val estimatedTime by viewModel.estimatedTimeToFull.collectAsState()

    var showAlertDialog by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(100)
        isVisible = true
    }

    if (showAlertDialog) {
        AlertInputDialog(
            currentTarget = targetPercentage,
            onDismiss = { showAlertDialog = false },
            onSetAlert = { viewModel.setAlertTarget(it) },
            onClearAlert = { viewModel.clearAlert() }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoltBackground)
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = 16.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 140.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
            // Header: User Profile style
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hello, Volt User",
                        style = MaterialTheme.typography.bodyLarge,
                        color = VoltOnSurfaceVariant
                    )
                    Text(
                        text = "Device Healthy",
                        style = MaterialTheme.typography.headlineSmall,
                        color = VoltOnSurface,
                        fontWeight = FontWeight.Black
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VoltPrimary)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = VoltOnSurface)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Main Battery Card (Floating White Card)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 20.dp, shape = RoundedCornerShape(32.dp), spotColor = VoltPrimary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CURRENT LEVEL",
                        style = MaterialTheme.typography.labelMedium,
                        color = VoltOnSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    BatteryGauge(
                        percentage = batteryInfo.level,
                        isCharging = batteryInfo.isCharging,
                        size = 220.dp,
                        strokeWidth = 20.dp,
                        precisePercentage = if (batteryInfo.isCharging) precisePercentage else null
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (batteryInfo.isCharging && estimatedTime != null) {
                        Surface(
                            color = VoltBackground,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = estimatedTime!!,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = VoltAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = batteryInfo.deviceName,
                        style = MaterialTheme.typography.titleMedium,
                        color = VoltOnSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Metrics Section Title
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Live Metrics",
                    style = MaterialTheme.typography.titleLarge,
                    color = VoltOnSurface,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Stats Grid (2x2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MetricSmallCard(
                    icon = Icons.Default.DeviceThermostat,
                    label = "Temp",
                    value = "${batteryInfo.temperature}°C",
                    accentColor = if (batteryInfo.temperature > 40) VoltRed else VoltAccent,
                    modifier = Modifier.weight(1f)
                )
                MetricSmallCard(
                    icon = Icons.Default.ElectricBolt,
                    label = "Voltage",
                    value = "${batteryInfo.voltage}V",
                    accentColor = VoltYellow,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MetricSmallCard(
                    icon = Icons.Default.Favorite,
                    label = "Health",
                    value = batteryInfo.health,
                    accentColor = VoltGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricSmallCard(
                    icon = Icons.Default.Memory,
                    label = "Technology",
                    value = batteryInfo.technology,
                    accentColor = VoltPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Activity Button
            Button(
                onClick = onAnalyzeClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .shadow(8.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoltPrimary,
                    contentColor = VoltOnSurface
                )
            ) {
                Icon(Icons.Default.SmartToy, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text("ANALYZE WITH AI", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Alert Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, VoltSurfaceHigh)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoltBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = VoltAccent)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Custom Alert", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(text = if (alertEnabled) "Active at $targetPercentage%" else "Not configured", style = MaterialTheme.typography.bodySmall, color = VoltOnSurfaceVariant)
                    }
                    IconButton(onClick = { showAlertDialog = true }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
}

@Composable
fun MetricSmallCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = VoltOnSurfaceVariant)
            }
        }
    }
}