package com.mrshadow.bootextractor.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mrshadow.bootextractor.data.DeviceInfoCollector
import com.mrshadow.bootextractor.data.ShellExecutor
import com.mrshadow.bootextractor.data.ToolsRepository
import com.mrshadow.bootextractor.model.ExecutionMode
import com.mrshadow.bootextractor.model.ExtractionProgress
import com.mrshadow.bootextractor.model.LogEntry
import com.mrshadow.bootextractor.model.LogLevel
import com.mrshadow.bootextractor.model.MainUiState
import com.mrshadow.bootextractor.model.PartitionInfo
import com.mrshadow.bootextractor.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val deviceInfoCollector = DeviceInfoCollector(application)
    private val shellExecutor = ShellExecutor()
    private val toolsRepository = ToolsRepository(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val logIdCounter = AtomicLong(1L)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private var autoRefreshJob: Job? = null

    init {
        addLog(LogLevel.INFO, "Device Info (MR SHADOW) initialized.")
        refreshAllInitial()
    }

    private fun refreshAllInitial() {
        viewModelScope.launch {
            loadTools()
            refreshDeviceInfo(silent = false)
            refreshPrivilegesAndSlot()
        }
    }

    fun addLog(level: LogLevel, message: String) {
        val entry = LogEntry(
            id = logIdCounter.getAndIncrement(),
            timestamp = timeFormatter.format(Date()),
            level = level,
            message = message
        )
        _uiState.update { state ->
            val updated = (state.logs + entry).takeLast(500)
            state.copy(logs = updated)
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
        addLog(LogLevel.INFO, "Console logs cleared.")
    }

    fun getLogsAsText(): String {
        return _uiState.value.logs.joinToString("\n") { entry ->
            "[${entry.timestamp}] [${entry.level.name}] ${entry.message}"
        }
    }

    fun toggleLanguage(isBangla: Boolean) {
        _uiState.update { it.copy(isBangla = isBangla) }
        addLog(
            LogLevel.INFO,
            if (isBangla) "Language switched to Bangla (বাংলা)." else "Language switched to English."
        )
    }

    fun toggleAutoRefresh(enabled: Boolean) {
        _uiState.update { it.copy(autoRefreshEnabled = enabled) }
        autoRefreshJob?.cancel()
        if (enabled) {
            addLog(LogLevel.INFO, "Auto-refresh enabled (5s interval).")
            autoRefreshJob = viewModelScope.launch {
                while (isActive) {
                    delay(5000L)
                    refreshDeviceInfo(silent = true)
                    refreshShizukuStatusOnly()
                }
            }
        } else {
            addLog(LogLevel.INFO, "Auto-refresh disabled.")
        }
    }

    fun setExecutionMode(mode: ExecutionMode) {
        _uiState.update { it.copy(executionMode = mode) }
        addLog(LogLevel.INFO, "Execution mode set to: ${mode.name}")

        viewModelScope.launch {
            when (mode) {
                ExecutionMode.ROOT -> {
                    addLog(LogLevel.CMD, "Requesting Root (su) permission...")
                    val rootOk = shellExecutor.checkRootAvailable()
                    _uiState.update { it.copy(isRootAvailable = rootOk) }
                    addLog(
                        if (rootOk) LogLevel.SUCCESS else LogLevel.ERROR,
                        if (rootOk) "Root access granted (uid=0)." else "Root access denied or device not rooted."
                    )
                    if (rootOk) scanPartitions()
                }
                ExecutionMode.SHIZUKU -> {
                    val status = shellExecutor.getShizukuStatus()
                    _uiState.update { it.copy(shizukuStatus = status) }
                    if (!status.isBinderAlive) {
                        addLog(LogLevel.WARN, "Shizuku service is not running. Start Shizuku app first.")
                    } else if (!status.isPermissionGranted) {
                        addLog(LogLevel.INFO, "Requesting Shizuku permission...")
                        shellExecutor.requestShizukuPermission()
                    } else {
                        addLog(LogLevel.SUCCESS, "Shizuku permission granted (UID ${status.uid}).")
                        scanPartitions()
                    }
                }
                ExecutionMode.AUTO -> {
                    refreshPrivilegesAndSlot()
                }
            }
        }
    }

    fun refreshDeviceInfo(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isLoadingDeviceInfo = true) }
            }
            try {
                val report = withContext(Dispatchers.IO) {
                    deviceInfoCollector.collect()
                }
                _uiState.update {
                    it.copy(
                        deviceInfo = report,
                        isLoadingDeviceInfo = false
                    )
                }
                if (!silent) {
                    addLog(
                        LogLevel.SUCCESS,
                        "Device info refreshed (${report.manufacturer} ${report.model}, Android ${report.androidVersion})."
                    )
                }
            } catch (e: Throwable) {
                _uiState.update { it.copy(isLoadingDeviceInfo = false) }
                addLog(LogLevel.ERROR, "Device info error: ${e.message}")
            }
        }
    }

    private fun loadTools() {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = toolsRepository.loadTools()
            _uiState.update { it.copy(tools = loaded) }
            addLog(LogLevel.INFO, "Loaded ${loaded.size} utility tools from assets/apps.json.")
        }
    }

    fun refreshShizukuStatusOnly() {
        val status = shellExecutor.getShizukuStatus()
        _uiState.update { it.copy(shizukuStatus = status) }
    }

    fun onShizukuBinderChanged(alive: Boolean) {
        refreshShizukuStatusOnly()
        addLog(
            if (alive) LogLevel.SUCCESS else LogLevel.WARN,
            if (alive) "Shizuku binder connected." else "Shizuku binder disconnected."
        )
    }

    fun onShizukuPermissionResult(granted: Boolean) {
        refreshShizukuStatusOnly()
        addLog(
            if (granted) LogLevel.SUCCESS else LogLevel.ERROR,
            if (granted) "Shizuku permission granted." else "Shizuku permission denied by user."
        )
        if (granted) {
            scanPartitions()
        }
    }

    fun requestShizukuPermission() {
        val sent = shellExecutor.requestShizukuPermission()
        if (sent) {
            addLog(LogLevel.INFO, "Requested Shizuku permission...")
        } else {
            addLog(LogLevel.WARN, "Shizuku binder not alive. Start Shizuku service first.")
        }
        refreshShizukuStatusOnly()
    }

    fun refreshPrivilegesAndSlot() {
        viewModelScope.launch {
            val mode = _uiState.value.executionMode
            val rootAvailable = if (mode == ExecutionMode.ROOT || mode == ExecutionMode.AUTO) {
                shellExecutor.checkRootAvailable()
            } else {
                _uiState.value.isRootAvailable
            }
            val shizukuStatus = shellExecutor.getShizukuStatus()
            val slot = shellExecutor.detectCurrentSlot(mode, rootAvailable)

            _uiState.update {
                it.copy(
                    isRootAvailable = rootAvailable,
                    shizukuStatus = shizukuStatus,
                    currentSlot = slot
                )
            }

            addLog(
                LogLevel.INFO,
                "Privilege check -> Mode: ${mode.name} | Root: $rootAvailable | Shizuku Binder: ${shizukuStatus.isBinderAlive} | Shizuku Perm: ${shizukuStatus.isPermissionGranted} | Slot: $slot"
            )
            scanPartitions()
        }
    }

    fun scanPartitions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningPartitions = true) }
            val current = _uiState.value
            addLog(LogLevel.CMD, "Scanning boot & init_boot in /dev/block/by-name/ (${current.executionMode.name})")

            val (list, result) = shellExecutor.scanBootPartitions(
                currentSlot = current.currentSlot,
                mode = current.executionMode,
                rootAvailable = current.isRootAvailable
            )

            _uiState.update {
                it.copy(
                    partitions = list,
                    isScanningPartitions = false
                )
            }

            if (list.isNotEmpty()) {
                addLog(
                    LogLevel.SUCCESS,
                    "Detected ${list.size} boot/init_boot partition(s) via ${result.usedBackend}."
                )
            } else {
                val errDetail = result.stderr.ifBlank { result.stdout }.ifBlank { "No accessible partitions found." }
                addLog(
                    LogLevel.WARN,
                    "Partition scan returned 0 entries (${result.usedBackend}): $errDetail"
                )
            }
        }
    }

    fun extractPartition(partition: PartitionInfo) {
        val state = _uiState.value
        if (state.extractionProgress.isExtracting) return

        val isBn = state.isBangla
        val outputFileName = ShellExecutor.getOutputFileName(partition)
        val outputPath = "/sdcard/Download/$outputFileName"

        viewModelScope.launch {
            var rootOk = state.isRootAvailable

            if (state.executionMode == ExecutionMode.ROOT) {
                addLog(LogLevel.CMD, "Checking Root (su) permission before extraction...")
                rootOk = shellExecutor.checkRootAvailable()
                _uiState.update { it.copy(isRootAvailable = rootOk) }
                if (!rootOk) {
                    val msg = tr(
                        _uiState.value.isBangla,
                        "Root permission required/denied.",
                        "রুট পারমিশন প্রয়োজন বা বাতিল করা হয়েছে।"
                    )
                    _uiState.update {
                        it.copy(
                            extractionProgress = ExtractionProgress(
                                isExtracting = false,
                                partitionName = partition.name,
                                outputPath = outputPath,
                                statusMessage = msg,
                                isError = true
                            )
                        )
                    }
                    addLog(LogLevel.ERROR, "Root (su) permission denied.")
                    return@launch
                }
            } else if (state.executionMode == ExecutionMode.SHIZUKU) {
                val shizuku = shellExecutor.getShizukuStatus()
                _uiState.update { it.copy(shizukuStatus = shizuku) }
                if (!shizuku.isBinderAlive) {
                    val msg = tr(
                        _uiState.value.isBangla,
                        "Shizuku is not running. Start Shizuku app first.",
                        "শিজুকু চালু নেই। আগে Shizuku অ্যাপ থেকে সার্ভিস চালু করুন।"
                    )
                    _uiState.update {
                        it.copy(
                            extractionProgress = ExtractionProgress(
                                isExtracting = false,
                                partitionName = partition.name,
                                outputPath = outputPath,
                                statusMessage = msg,
                                isError = true
                            )
                        )
                    }
                    addLog(LogLevel.ERROR, "Shizuku binder not alive.")
                    return@launch
                }
                if (!shizuku.isPermissionGranted) {
                    shellExecutor.requestShizukuPermission()
                    val msg = tr(
                        _uiState.value.isBangla,
                        "Please allow Shizuku permission popup, then tap Extract again.",
                        "শিজুকু পারমিশন Allow করে আবার Extract চাপুন।"
                    )
                    _uiState.update {
                        it.copy(
                            extractionProgress = ExtractionProgress(
                                isExtracting = false,
                                partitionName = partition.name,
                                outputPath = outputPath,
                                statusMessage = msg,
                                isError = true
                            )
                        )
                    }
                    addLog(LogLevel.WARN, "Requested Shizuku permission before extraction.")
                    return@launch
                }
            }

            addLog(LogLevel.CMD, "dd if=${partition.path} of=$outputPath bs=4096")

            _uiState.update {
                it.copy(
                    extractionProgress = ExtractionProgress(
                        isExtracting = true,
                        partitionName = partition.name,
                        outputPath = outputPath,
                        bytesWritten = 0L,
                        totalBytes = partition.sizeBytes,
                        progress = 0f,
                        statusMessage = tr(
                            isBn,
                            "Extracting $outputFileName...",
                            "$outputFileName এক্সট্র্যাক্ট হচ্ছে..."
                        ),
                        isError = false
                    )
                )
            }

            val result = shellExecutor.extractPartition(
                partition = partition,
                mode = state.executionMode,
                rootAvailable = rootOk
            ) { written, total, progress ->
                _uiState.update { current ->
                    current.copy(
                        extractionProgress = current.extractionProgress.copy(
                            bytesWritten = written,
                            totalBytes = total,
                            progress = progress
                        )
                    )
                }
            }

            if (result.isSuccess) {
                val successMsg = tr(
                    _uiState.value.isBangla,
                    "Saved successfully to $outputPath",
                    "সফলভাবে সংরক্ষিত হয়েছে: $outputPath"
                )
                _uiState.update {
                    it.copy(
                        extractionProgress = it.extractionProgress.copy(
                            isExtracting = false,
                            progress = 1f,
                            statusMessage = successMsg,
                            isError = false
                        )
                    )
                }
                addLog(LogLevel.SUCCESS, "[${result.usedBackend}] Extracted $outputFileName -> $outputPath")
            } else {
                val errText = result.stderr.ifBlank { "Exit code ${result.exitCode}" }
                val failMsg = tr(
                    _uiState.value.isBangla,
                    "Extraction failed: $errText",
                    "এক্সট্র্যাকশন ব্যর্থ হয়েছে: $errText"
                )
                _uiState.update {
                    it.copy(
                        extractionProgress = it.extractionProgress.copy(
                            isExtracting = false,
                            statusMessage = failMsg,
                            isError = true
                        )
                    )
                }
                addLog(LogLevel.ERROR, "[${result.usedBackend}] Extraction failed for ${partition.name}: $errText")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoRefreshJob?.cancel()
    }
}
