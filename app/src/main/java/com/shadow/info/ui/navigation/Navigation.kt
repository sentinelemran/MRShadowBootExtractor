package com.shadow.info.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shadow.info.model.LogLevel
import com.shadow.info.model.MainUiState
import com.shadow.info.model.PartitionInfo
import com.shadow.info.ui.screens.DeviceInfoScreen
import com.shadow.info.ui.screens.FindFirmwareScreen
import com.shadow.info.ui.screens.ImageCheckerScreen
import com.shadow.info.ui.screens.LogsScreen
import com.shadow.info.ui.screens.SettingsScreen
import com.shadow.info.ui.screens.ToolsScreen
import com.shadow.info.ui.theme.NeonBlack
import com.shadow.info.ui.theme.NeonBorder
import com.shadow.info.ui.theme.NeonCyan
import com.shadow.info.ui.theme.NeonGreen
import com.shadow.info.ui.theme.NeonSurface
import com.shadow.info.ui.theme.NeonSurfaceVariant
import com.shadow.info.ui.theme.NeonTextSecondary
import com.shadow.info.util.tr

sealed class NavRoute(
    val route: String,
    val icon: ImageVector,
    val titleEn: String,
    val titleBn: String
) {
    data object DeviceInfo : NavRoute("device_info", Icons.Default.Smartphone, "Device", "ডিভাইস")
    data object FindFirmware : NavRoute("find_firmware", Icons.Default.Download, "Firmware", "ফার্মওয়্যার")
    data object ImageChecker : NavRoute("image_checker", Icons.Default.Search, "Checker", "চেকার")
    data object Tools : NavRoute("tools", Icons.Default.Build, "Tools", "টুলস")
    data object Settings : NavRoute("settings", Icons.Default.Settings, "Settings", "সেটিংস")
    data object Logs : NavRoute("logs", Icons.Default.Terminal, "Logs", "লগস")
}

private val navItems = listOf(
    NavRoute.DeviceInfo,
    NavRoute.FindFirmware,
    NavRoute.ImageChecker,
    NavRoute.Tools,
    NavRoute.Settings
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    uiState: MainUiState,
    onRefreshDeviceInfo: () -> Unit,
    onExportDeviceReport: (String) -> Unit,
    onRequestRootAndScan: () -> Unit,
    onExtractPartition: (PartitionInfo) -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onClearLogs: () -> Unit,
    onGetLogsText: () -> String,
    onToggleLanguage: (Boolean) -> Unit,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onAddLog: (LogLevel, String) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isOnLogs = currentDestination?.route == NavRoute.Logs.route

    Scaffold(
        containerColor = NeonBlack,
        topBar = {
            Column(modifier = Modifier.background(NeonBlack)) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NeonBlack,
                        titleContentColor = NeonGreen
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ">_ MR SHADOW",
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .border(1.dp, NeonBorder, RoundedCornerShape(4.dp))
                                    .background(NeonSurface, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tr(uiState.isBangla, "DEVICE INFO", "ডিভাইস ইনফো"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonGreen
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (isOnLogs) {
                                    navController.popBackStack()
                                } else {
                                    navController.navigate(NavRoute.Logs.route) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = "Live Logs",
                                tint = if (isOnLogs) NeonCyan else NeonGreen
                            )
                        }
                    }
                )
                HorizontalDivider(color = NeonBorder, thickness = 1.dp)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = NeonBorder, thickness = 1.dp)
                NavigationBar(
                    containerColor = NeonSurface,
                    tonalElevation = 0.dp
                ) {
                    navItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.titleEn,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tr(uiState.isBangla, item.titleEn, item.titleBn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NeonGreen,
                                selectedTextColor = NeonGreen,
                                indicatorColor = NeonSurfaceVariant,
                                unselectedIconColor = NeonTextSecondary,
                                unselectedTextColor = NeonTextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NeonBlack)
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = NavRoute.DeviceInfo.route
            ) {
                composable(NavRoute.DeviceInfo.route) {
                    DeviceInfoScreen(
                        uiState = uiState,
                        onRefresh = onRefreshDeviceInfo,
                        onExportTxt = onExportDeviceReport,
                        onAddLog = onAddLog
                    )
                }
                composable(NavRoute.FindFirmware.route) {
                    FindFirmwareScreen(
                        uiState = uiState,
                        onRequestRootAndScan = onRequestRootAndScan,
                        onExtractPartition = onExtractPartition,
                        onAddLog = onAddLog
                    )
                }
                composable(NavRoute.ImageChecker.route) {
                    ImageCheckerScreen(
                        uiState = uiState,
                        onPickImageUri = onPickImageUri,
                        onAddLog = onAddLog
                    )
                }
                composable(NavRoute.Logs.route) {
                    LogsScreen(
                        uiState = uiState,
                        onClearLogs = onClearLogs,
                        onGetLogsText = onGetLogsText,
                        onAddLog = onAddLog
                    )
                }
                composable(NavRoute.Tools.route) {
                    ToolsScreen(
                        uiState = uiState,
                        onAddLog = onAddLog
                    )
                }
                composable(NavRoute.Settings.route) {
                    SettingsScreen(
                        uiState = uiState,
                        onToggleLanguage = onToggleLanguage,
                        onToggleAutoRefresh = onToggleAutoRefresh,
                        onAddLog = onAddLog
                    )
                }
            }
        }
    }
}
