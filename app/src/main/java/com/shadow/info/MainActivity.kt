package com.shadow.info

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import com.shadow.info.model.LogLevel
import com.shadow.info.ui.navigation.MainAppScaffold
import com.shadow.info.ui.theme.MrShadowTheme
import com.shadow.info.util.tr
import com.shadow.info.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        mainViewModel.addLog(
            if (allGranted) LogLevel.SUCCESS else LogLevel.WARN,
            if (allGranted) "Storage permissions granted." else "Some storage permissions were denied."
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNeededPermissions()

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
                        val fileName = "Device_Info_${uiState.deviceInfo.model.replace(" ", "_")}.txt"
                        createDocumentLauncher.launch(fileName)
                    },
                    onRequestRootAndScan = mainViewModel::requestRootAndScanPartitions,
                    onExtractPartition = mainViewModel::extractPartition,
                    onPickImageUri = mainViewModel::checkImage,
                    onClearLogs = mainViewModel::clearLogs,
                    onGetLogsText = mainViewModel::getLogsAsText,
                    onToggleLanguage = mainViewModel::toggleLanguage,
                    onToggleAutoRefresh = mainViewModel::toggleAutoRefresh,
                    onAddLog = mainViewModel::addLog
                )
            }
        }
    }

    private fun requestNeededPermissions() {
        try {
            val needed = buildList {
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                    add(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }.filter {
                checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
            }

            if (needed.isNotEmpty()) {
                permissionLauncher.launch(needed.toTypedArray())
            }
        } catch (_: Throwable) {
        }
    }
}
