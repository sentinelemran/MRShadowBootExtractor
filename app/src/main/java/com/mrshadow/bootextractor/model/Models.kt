package com.mrshadow.bootextractor.model

enum class ExecutionMode(val labelEn: String, val labelBn: String) {
    AUTO("AUTO", "অটো (AUTO)"),
    ROOT("ROOT", "রুট (ROOT)"),
    SHIZUKU("SHIZUKU", "শিজুকু (SHIZUKU)")
}

enum class LogLevel {
    INFO,
    SUCCESS,
    WARN,
    ERROR,
    CMD
}

data class LogEntry(
    val id: Long,
    val timestamp: String,
    val level: LogLevel,
    val message: String
)

data class PartitionInfo(
    val name: String,
    val path: String,
    val resolvedBlockPath: String,
    val sizeBytes: Long,
    val isActiveSlot: Boolean
)

data class ShizukuStatus(
    val isBinderAlive: Boolean = false,
    val isPermissionGranted: Boolean = false,
    val uid: Int = -1
)

data class ExtractionProgress(
    val isExtracting: Boolean = false,
    val partitionName: String = "",
    val outputPath: String = "",
    val bytesWritten: Long = 0L,
    val totalBytes: Long = 0L,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val isError: Boolean = false
)

data class ToolApp(
    val id: String,
    val name: String,
    val categoryEn: String,
    val categoryBn: String,
    val version: String,
    val developer: String,
    val descriptionEn: String,
    val descriptionBn: String,
    val downloadUrl: String
)

data class DeviceInfoReport(
    val manufacturer: String = "",
    val model: String = "",
    val brand: String = "",
    val device: String = "",
    val hardware: String = "",
    val board: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val securityPatch: String = "",
    val bootloader: String = "",
    val fingerprint: String = "",
    val cpuAbis: String = "",
    val cpuCores: Int = 0,
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val freeStorageBytes: Long = 0L,
    val batteryLevel: Int = 0,
    val batteryStatus: String = "",
    val batteryHealth: String = "",
    val batteryTempCelsius: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val batteryTech: String = "",
    val batteryPlugged: String = "",
    val displayResolution: String = "",
    val displayDensityDpi: Int = 0,
    val displayRefreshRateHz: Float = 0f,
    val camerasSummary: List<String> = emptyList(),
    val networkStatus: String = "",
    val networkInterface: String = "",
    val sensorCount: Int = 0,
    val sensorNames: List<String> = emptyList(),
    val formattedTextReport: String = ""
)

data class MainUiState(
    val isBangla: Boolean = false,
    val autoRefreshEnabled: Boolean = false,
    val deviceInfo: DeviceInfoReport = DeviceInfoReport(),
    val isLoadingDeviceInfo: Boolean = true,
    val executionMode: ExecutionMode = ExecutionMode.AUTO,
    val isRootAvailable: Boolean = false,
    val shizukuStatus: ShizukuStatus = ShizukuStatus(),
    val currentSlot: String = "Checking...",
    val partitions: List<PartitionInfo> = emptyList(),
    val isScanningPartitions: Boolean = false,
    val extractionProgress: ExtractionProgress = ExtractionProgress(),
    val logs: List<LogEntry> = emptyList(),
    val tools: List<ToolApp> = emptyList()
)
