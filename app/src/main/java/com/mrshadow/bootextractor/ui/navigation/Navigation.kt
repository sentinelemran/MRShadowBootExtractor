package com.mrshadow.bootextractor.ui.navigation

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
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.mrshadow.bootextractor.model.MainUiState
import com.mrshadow.bootextractor.model.PartitionInfo
import com.mrshadow.bootextractor.ui.screens.DeviceInfoScreen
import com.mrshadow.bootextractor.ui.screens.ExtractorScreen
import com.mrshadow.bootextractor.ui.screens.LogsScreen
import com.mrshadow.bootextractor.ui.screens.SettingsScreen
import com.mrshadow.bootextractor.ui.screens.ToolsScreen
import com.mrshadow.bootextractor.ui.theme.NeonBlack
import com.mrshadow.bootextractor.ui.theme.NeonBorder
import com.mrshadow.bootextractor.ui.theme.NeonGreen
import com.mrshadow.bootextractor.ui.theme.NeonSurface
import com.mrshadow.bootextractor.ui.theme.NeonSurfaceVariant
import com.mrshadow.bootextractor.ui.theme.NeonTextSecondary
import com.mrshadow.bootextractor.util.tr

sealed class NavRoute(
    val route: String,
    val icon: ImageVector,
    val titleEn: String,
    val titleBn: String
) {
    data object DeviceInfo : NavRoute("device_info", Icons.Default.Smartphone, "Device", "ডিভাইস")
    data object Extractor : NavRoute("extractor", Icons.Default.Memory, "Extract", "এক্সট্র্যাক্ট")
    data object Logs : NavRoute("logs", Icons.Default.Terminal, "Logs", "লগস")
    data object Tools : NavRoute("tools", Icons.Default.Build, "Tools", "টুলস")
    data object Settings : NavRoute("settings", Icons.Default.Settings, "Settings", "সেটিংস")
}

private val navItems = listOf(
    NavRoute.DeviceInfo,
    NavRoute.Extractor,
    NavRoute.Logs,
    NavRoute.Tools,
    NavRoute.Settings
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    uiState: MainUiState,
    onRefreshDeviceInfo: () -> Unit,
    onExportDeviceReport: (String) -> Unit,
    onModeSelected: (com.mrshadow.bootextractor.model.ExecutionMode) -> Unit,
    onRefreshPrivileges: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onScanPartitions: () -> Unit,
    onExtractPartition: (PartitionInfo) -> Unit,
    onClearLogs: () -> Unit,
    onGetLogsText: () -> String,
    onToggleLanguage: (Boolean) -> Unit,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onAddLog: (com.mrshadow.bootextractor.model.LogLevel, String) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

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
                                    text = tr(uiState.isBangla, "BOOT EXTRACTOR", "বুট এক্সট্র্যাক্টর"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonGreen
                                )
                            }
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
                composable(NavRoute.Extractor.route) {
                    ExtractorScreen(
                        uiState = uiState,
                        onModeSelected = onModeSelected,
                        onRefreshPrivileges = onRefreshPrivileges,
                        onRequestShizukuPermission = onRequestShizukuPermission,
                        onScanPartitions = onScanPartitions,
                        onExtractPartition = onExtractPartition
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
