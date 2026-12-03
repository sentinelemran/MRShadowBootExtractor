package com.shadow.info.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shadow.info.data.DeviceInfoCollector
import com.shadow.info.data.ImageCheckerParser
import com.shadow.info.data.ShellExecutor
import com.shadow.info.data.ToolsRepository
import com.shadow.info.model.ExtractionProgress
import com.shadow.info.model.LogEntry
import com.shadow.info.model.LogLevel
import com.shadow.info.model.MainUiState
import com.shadow.info.model.PartitionInfo
import com.shadow.info.util.tr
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
    private val imageCheckerParser = ImageCheckerParser(application)
    private val shellExecutor = ShellExecutor()
    private val toolsRepository = ToolsRepository(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val logIdCounter = AtomicLong(1L)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private var autoRefreshJob: Job? = null

    init {
        addLog(LogLevel.INFO, "MR SHADOW Device Info (com.shadow.info) initialized.")
        refreshAllInitial()
    }

    private fun refreshAllInitial() {
        viewModelScope.launch {
            loadTools()
            val slot = shellExecutor.detectCurrentSlot()
            _uiState.update { it.copy(currentSlot = slot) }
            refreshDeviceInfo(silent = false)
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
                }
            }
        } else {
            addLog(LogLevel.INFO, "Auto-refresh disabled.")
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
                        "Device info loaded (${report.manufacturer} ${report.model}, Android ${report.androidVersion})."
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
            addLog(LogLevel.INFO, "Loaded ${loaded.size} tools from assets/apps.json.")
        }
    }

    fun checkImage(uri: Uri) {
        if (_uiState.value.isCheckingImage) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingImage = true,
                    imageCheckError = null
                )
            }
            addLog(LogLevel.INFO, "Analyzing image URI: $uri")
            try {
                val parsed = withContext(Dispatchers.IO) {
                    imageCheckerParser.parse(uri)
                }
                _uiState.update {
                    it.copy(
                        isCheckingImage = false,
                        imageCheckResult = parsed,
                        imageCheckError = null
                    )
                }
                addLog(
                    LogLevel.SUCCESS,
                    "Image checked: ${parsed.fileName} -> ${parsed.roleSummaryEn} [${parsed.rootStatus.name}]"
                )
            } catch (e: Throwable) {
                val errMsg = e.message ?: "Failed to parse image file."
                _uiState.update {
                    it.copy(
                        isCheckingImage = false,
                        imageCheckError = errMsg
                    )
                }
                addLog(LogLevel.ERROR, "Image check failed: $errMsg")
            }
        }
    }

    fun requestRootAndScanPartitions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningPartitions = true) }
            addLog(LogLevel.CMD, "Requesting Root (su) permission...")
            val rootOk = shellExecutor.checkRootAvailable()
            val slot = shellExecutor.detectCurrentSlot()

            _uiState.update {
                it.copy(
                    isRootAvailable = rootOk,
                    rootChecked = true,
                    currentSlot = slot
                )
            }

            if (!rootOk) {
                _uiState.update { it.copy(isScanningPartitions = false, partitions = emptyList()) }
                addLog(LogLevel.ERROR, "Root (su) denied or device is not rooted. Use Find Firmware links above.")
                return@launch
            }

            addLog(LogLevel.SUCCESS, "Root access granted (UID 0). Scanning boot & init_boot...")
            val (list, result) = shellExecutor.scanBootPartitions(slot)
            _uiState.update {
                it.copy(
                    partitions = list,
                    isScanningPartitions = false
                )
            }

            if (list.isNotEmpty()) {
                addLog(LogLevel.SUCCESS, "Detected ${list.size} boot/init_boot partition(s).")
            } else {
                val errDetail = result.stderr.ifBlank { result.stdout }.ifBlank { "No partitions found." }
                addLog(LogLevel.WARN, "Scan returned 0 entries: $errDetail")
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
            addLog(LogLevel.CMD, "Checking Root (su) permission...")
            val rootOk = shellExecutor.checkRootAvailable()
            _uiState.update { it.copy(isRootAvailable = rootOk, rootChecked = true) }

            if (!rootOk) {
                val msg = tr(
                    _uiState.value.isBangla,
                    "Root permission denied or device not rooted.",
                    "রুট পারমিশন বাতিল হয়েছে অথবা ডিভাইস রুট করা নয়।"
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

            val result = shellExecutor.extractPartition(partition) { written, total, progress ->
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
                addLog(LogLevel.SUCCESS, "[ROOT] Extracted $outputFileName -> $outputPath")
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
                addLog(LogLevel.ERROR, "[ROOT] Extraction failed for ${partition.name}: $errText")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoRefreshJob?.cancel()
    }
}
