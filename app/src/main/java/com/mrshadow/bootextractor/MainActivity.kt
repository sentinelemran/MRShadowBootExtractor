package com.mrshadow.bootextractor

import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrshadow.bootextractor.data.ShellExecutor
import com.mrshadow.bootextractor.model.LogLevel
import com.mrshadow.bootextractor.ui.navigation.MainAppScaffold
import com.mrshadow.bootextractor.ui.theme.MrShadowTheme
import com.mrshadow.bootextractor.util.tr
import com.mrshadow.bootextractor.viewmodel.MainViewModel
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        mainViewModel.onShizukuBinderChanged(true)
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        mainViewModel.onShizukuBinderChanged(false)
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == ShellExecutor.SHIZUKU_PERMISSION_REQUEST_CODE) {
                val granted = grantResult == PackageManager.PERMISSION_GRANTED
                mainViewModel.onShizukuPermissionResult(granted)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)

        setContent {
            MrShadowTheme {
                val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
                var pendingReportText by remember { mutableStateOf("") }

                val createDocumentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/plain")
                ) { uri ->
                    if (uri != null) {
                        try {
                            contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(pendingReportText.toByteArray(Charsets.UTF_8))
                            }
                            Toast.makeText(
                                this,
                                tr(uiState.isBangla, "Report exported successfully!", "রিপোর্ট সফলভাবে সেভ হয়েছে!"),
                                Toast.LENGTH_SHORT
                            ).show()
                            mainViewModel.addLog(LogLevel.SUCCESS, "Device report exported to $uri")
                        } catch (e: Exception) {
                            Toast.makeText(
                                this,
                                tr(uiState.isBangla, "Export failed: ${e.message}", "এক্সপোর্ট ব্যর্থ: ${e.message}"),
                                Toast.LENGTH_LONG
                            ).show()
                            mainViewModel.addLog(LogLevel.ERROR, "Export failed: ${e.message}")
                        }
                    }
                }

                MainAppScaffold(
                    uiState = uiState,
                    onRefreshDeviceInfo = { mainViewModel.refreshDeviceInfo(silent = false) },
                    onExportDeviceReport = { report ->
                        pendingReportText = report
                        val fileName = "MR_SHADOW_Device_Info_${uiState.deviceInfo.model.replace(" ", "_")}.txt"
                        createDocumentLauncher.launch(fileName)
                    },
                    onModeSelected = mainViewModel::setExecutionMode,
                    onRefreshPrivileges = mainViewModel::refreshPrivilegesAndSlot,
                    onRequestShizukuPermission = mainViewModel::requestShizukuPermission,
                    onScanPartitions = mainViewModel::scanPartitions,
                    onExtractPartition = mainViewModel::extractPartition,
                    onClearLogs = mainViewModel::clearLogs,
                    onGetLogsText = mainViewModel::getLogsAsText,
                    onToggleLanguage = mainViewModel::toggleLanguage,
                    onToggleAutoRefresh = mainViewModel::toggleAutoRefresh,
                    onAddLog = mainViewModel::addLog
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
    }
}
