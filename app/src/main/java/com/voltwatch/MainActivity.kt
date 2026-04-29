package com.voltwatch

import android.Manifest
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.voltwatch.receiver.BatteryReceiver
import com.voltwatch.ui.dashboard.DashboardScreen
import com.voltwatch.ui.dashboard.DashboardViewModel
import com.voltwatch.ui.history.HistoryScreen
import com.voltwatch.ui.history.HistoryViewModel
import com.voltwatch.ui.theme.VoltWatchTheme

class MainActivity : ComponentActivity() {

    private lateinit var batteryReceiver: BatteryReceiver
    private var dashboardViewModel: DashboardViewModel? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        val logRequest = PeriodicWorkRequestBuilder<com.voltwatch.worker.BatteryLoggingWorker>(15, java.util.concurrent.TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().build())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "BatteryLogWork",
            ExistingPeriodicWorkPolicy.KEEP,
            logRequest
        )

        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        checkPermissions()

        batteryReceiver = BatteryReceiver { _, _, _, _, _ ->
            dashboardViewModel?.refreshBatteryInfo()
        }

        setContent {
            VoltWatchTheme {
                val navController = rememberNavController()
                val items = listOf(Screen.Dashboard, Screen.History, Screen.Chat)

                Scaffold(
                    containerColor = com.voltwatch.ui.theme.VoltBackground,
                    bottomBar = {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination
                        val showBottomBar = currentDestination?.hierarchy?.any { it.route == "chat" } == false

                        if (showBottomBar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 24.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp)
                                        .shadow(elevation = 20.dp, shape = RoundedCornerShape(24.dp))
                                        .background(
                                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                                colors = listOf(
                                                    com.voltwatch.ui.theme.VoltPrimary.copy(alpha = 0.85f),
                                                    Color.White.copy(alpha = 0.6f)
                                                )
                                            ),
                                            shape = RoundedCornerShape(24.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = com.voltwatch.ui.theme.VoltPrimary.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(24.dp)
                                        )
                                ) {
                                    NavigationBar(
                                        containerColor = Color.Transparent,
                                        tonalElevation = 0.dp,
                                        windowInsets = WindowInsets(0, 0, 0, 0)
                                    ) {
                                        items.forEach { screen ->
                                            NavigationBarItem(
                                                icon = { Icon(screen.icon, contentDescription = null, modifier = Modifier.size(26.dp)) },
                                                selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = com.voltwatch.ui.theme.VoltOnSurface,
                                                    indicatorColor = com.voltwatch.ui.theme.VoltPrimary,
                                                    unselectedIconColor = com.voltwatch.ui.theme.VoltOnSurface.copy(alpha = 0.4f)
                                                ),
                                                onClick = {
                                                    navController.navigate(screen.route) {
                                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { _ ->
                    NavHost(navController, startDestination = "dashboard") {
                        composable("dashboard") {
                            val vm: DashboardViewModel = viewModel()
                            dashboardViewModel = vm
                            DashboardScreen(vm, onAnalyzeClick = { navController.navigate("chat") })
                        }
                        composable("history") {
                            val vm: HistoryViewModel = viewModel()
                            HistoryScreen(vm)
                        }
                        composable("chat") {
                            val dashboardVm: DashboardViewModel = viewModel()
                            val batteryInfo by dashboardVm.batteryInfo.collectAsState()
                            val tempStatus = if (batteryInfo.temperature > 38) "it's a little warm" else "it's stable"
                            val context = "Hi! I'm VoltWatch Pro AI. Your battery is at ${batteryInfo.level}% and its temperature is ${batteryInfo.temperature}°C ($tempStatus). How can I help you today?"
                            com.voltwatch.ui.chat.AiChatScreen(
                                batteryContext = context, 
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        dashboardViewModel?.refreshBatteryInfo()
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(batteryReceiver)
    }

    private fun checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Dashboard", Icons.Default.Dashboard)
    object History : Screen("history", "History", Icons.Default.History)
    object Chat : Screen("chat", "AI Assistant", Icons.Default.SmartToy)
}
