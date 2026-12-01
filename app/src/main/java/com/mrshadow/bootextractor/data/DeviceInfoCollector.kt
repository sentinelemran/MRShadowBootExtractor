package com.mrshadow.bootextractor.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Display
import com.mrshadow.bootextractor.model.DeviceInfoReport
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

class DeviceInfoCollector(private val context: Context) {

    fun collect(): DeviceInfoReport {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val model = Build.MODEL.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val device = Build.DEVICE.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()
        val board = Build.BOARD.orEmpty()
        val androidVersion = Build.VERSION.RELEASE.orEmpty()
        val sdkInt = Build.VERSION.SDK_INT
        val securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty()
        val bootloader = Build.BOOTLOADER.orEmpty()
        val fingerprint = Build.FINGERPRINT.orEmpty()
        val cpuAbis = Build.SUPPORTED_ABIS.joinToString(", ")
        val cpuCores = Runtime.getRuntime().availableProcessors()

        val (totalRam, availRam) = readMemInfo()
        val (totalStorage, freeStorage) = readStorageInfo()
        val battery = readBatteryInfo()
        val (resolution, densityDpi, refreshRate) = readDisplayInfo()
        val cameras = readCameraInfo()
        val (netStatus, netIface) = readNetworkInfo()
        val (sensorCount, sensorNames) = readSensorInfo()

        val reportText = buildString {
            appendLine("========================================")
            appendLine("       DEVICE INFO - SYSTEM REPORT      ")
            appendLine("========================================")
            appendLine("[SYSTEM]")
            appendLine("Manufacturer   : $manufacturer")
            appendLine("Brand / Model  : $brand / $model")
            appendLine("Device / Board : $device / $board")
            appendLine("Hardware       : $hardware")
            appendLine("Android / SDK  : $androidVersion (API $sdkInt)")
            appendLine("Security Patch : $securityPatch")
            appendLine("Bootloader     : $bootloader")
            appendLine("CPU ABIs       : $cpuAbis ($cpuCores cores)")
            appendLine("Fingerprint    : $fingerprint")
            appendLine()
            appendLine("[MEMORY & STORAGE]")
            appendLine("RAM Total      : ${formatBytes(totalRam)}")
            appendLine("RAM Available  : ${formatBytes(availRam)}")
            appendLine("RAM Used       : ${formatBytes((totalRam - availRam).coerceAtLeast(0L))}")
            appendLine("Storage Total  : ${formatBytes(totalStorage)}")
            appendLine("Storage Free   : ${formatBytes(freeStorage)}")
            appendLine()
            appendLine("[BATTERY]")
            appendLine("Level          : ${battery.level}%")
            appendLine("Status         : ${battery.status} (${battery.plugged})")
            appendLine("Health         : ${battery.health}")
            appendLine("Temperature    : ${String.format(Locale.US, "%.1f", battery.tempC)} °C")
            appendLine("Voltage        : ${battery.voltageMv} mV")
            appendLine("Technology     : ${battery.tech}")
            appendLine()
            appendLine("[DISPLAY]")
            appendLine("Resolution     : $resolution")
            appendLine("Density        : $densityDpi dpi")
            appendLine("Refresh Rate   : ${String.format(Locale.US, "%.1f", refreshRate)} Hz")
            appendLine()
            appendLine("[NETWORK]")
            appendLine("State          : $netStatus")
            appendLine("Interface      : $netIface")
            appendLine()
            appendLine("[CAMERAS (${cameras.size})]")
            cameras.forEachIndexed { index, cam ->
                appendLine("Cam #$index         : $cam")
            }
            appendLine()
            appendLine("[SENSORS ($sensorCount)]")
            sensorNames.forEach { sensor ->
                appendLine(" - $sensor")
            }
            appendLine("========================================")
        }

        return DeviceInfoReport(
            manufacturer = manufacturer,
            model = model,
            brand = brand,
            device = device,
            hardware = hardware,
            board = board,
            androidVersion = androidVersion,
            sdkInt = sdkInt,
            securityPatch = securityPatch,
            bootloader = bootloader,
            fingerprint = fingerprint,
            cpuAbis = cpuAbis,
            cpuCores = cpuCores,
            totalRamBytes = totalRam,
            availableRamBytes = availRam,
            totalStorageBytes = totalStorage,
            freeStorageBytes = freeStorage,
            batteryLevel = battery.level,
            batteryStatus = battery.status,
            batteryHealth = battery.health,
            batteryTempCelsius = battery.tempC,
            batteryVoltageMv = battery.voltageMv,
            batteryTech = battery.tech,
            batteryPlugged = battery.plugged,
            displayResolution = resolution,
            displayDensityDpi = densityDpi,
            displayRefreshRateHz = refreshRate,
            camerasSummary = cameras,
            networkStatus = netStatus,
            networkInterface = netIface,
            sensorCount = sensorCount,
            sensorNames = sensorNames,
            formattedTextReport = reportText
        )
    }

    private fun readMemInfo(): Pair<Long, Long> {
        var totalKb = 0L
        var availableKb = 0L
        var freeKb = 0L
        try {
            File("/proc/meminfo").useLines { lines ->
                lines.forEach { line ->
                    when {
                        line.startsWith("MemTotal:") -> totalKb = extractKbValue(line)
                        line.startsWith("MemAvailable:") -> availableKb = extractKbValue(line)
                        line.startsWith("MemFree:") -> freeKb = extractKbValue(line)
                    }
                }
            }
        } catch (_: Throwable) {
        }
        val effectiveAvail = if (availableKb > 0L) availableKb else freeKb
        return Pair(totalKb * 1024L, effectiveAvail * 1024L)
    }

    private fun extractKbValue(line: String): Long {
        val parts = line.trim().split(Regex("\\s+"))
        return parts.getOrNull(1)?.toLongOrNull() ?: 0L
    }

    private fun readStorageInfo(): Pair<Long, Long> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            Pair(stat.totalBytes, stat.availableBytes)
        } catch (_: Throwable) {
            Pair(0L, 0L)
        }
    }

    private data class BatteryReading(
        val level: Int,
        val status: String,
        val health: String,
        val tempC: Float,
        val voltageMv: Int,
        val tech: String,
        val plugged: String
    )

    private fun readBatteryInfo(): BatteryReading {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent == null) {
                return BatteryReading(0, "Unknown", "Unknown", 0f, 0, "Unknown", "None")
            }
            val levelRaw = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scaleRaw = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val level = if (levelRaw >= 0 && scaleRaw > 0) (levelRaw * 100) / scaleRaw else 0

            val status = when (intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
                else -> "Unknown"
            }

            val health = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
                else -> "Unknown"
            }

            val plugged = when (intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                else -> "Battery"
            }

            val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
            val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
            val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"

            BatteryReading(
                level = level,
                status = status,
                health = health,
                tempC = tempTenths / 10f,
                voltageMv = voltageMv,
                tech = tech,
                plugged = plugged
            )
        } catch (_: Throwable) {
            BatteryReading(0, "Unknown", "Unknown", 0f, 0, "Unknown", "None")
        }
    }

    private fun readDisplayInfo(): Triple<String, Int, Float> {
        val densityDpi = context.resources.displayMetrics.densityDpi
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                val mode = display.mode
                Triple("${mode.physicalWidth}x${mode.physicalHeight}", densityDpi, mode.refreshRate)
            } else {
                val resDm = context.resources.displayMetrics
                Triple("${resDm.widthPixels}x${resDm.heightPixels}", densityDpi, 60f)
            }
        } catch (_: Throwable) {
            val resDm = context.resources.displayMetrics
            Triple("${resDm.widthPixels}x${resDm.heightPixels}", densityDpi, 60f)
        }
    }

    private fun readCameraInfo(): List<String> {
        val result = mutableListOf<String>()
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                val facing = when (chars.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> "Rear"
                    CameraCharacteristics.LENS_FACING_FRONT -> "Front"
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> "External"
                    else -> "Unknown"
                }
                val pixelArray = chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                val mp = if (pixelArray != null) {
                    val rawMp = (pixelArray.width.toDouble() * pixelArray.height.toDouble()) / 1_000_000.0
                    "${((rawMp * 10.0).roundToInt() / 10.0)} MP (${pixelArray.width}x${pixelArray.height})"
                } else {
                    "N/A"
                }
                val hwLevel = when (chars.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
                    else -> "OTHER"
                }
                result.add("ID $id [$facing] - $mp [$hwLevel]")
            }
        } catch (e: Throwable) {
            result.add("Camera query error: ${e.message}")
        }
        return result
    }

    private fun readNetworkInfo(): Pair<String, String> {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork
            val caps = cm.getNetworkCapabilities(network)
            if (network == null || caps == null) {
                Pair("Offline / No Active Network", "None")
            } else {
                val transports = buildList {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add("Wi-Fi")
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) add("Cellular")
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) add("Ethernet")
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) add("VPN")
                }.joinToString(" + ").ifEmpty { "Connected" }

                val validated = if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                    "Validated"
                } else {
                    "Limited"
                }
                val linkProps = cm.getLinkProperties(network)
                val iface = linkProps?.interfaceName ?: "N/A"
                Pair("$transports ($validated)", iface)
            }
        } catch (_: Throwable) {
            Pair("Unavailable", "N/A")
        }
    }

    private fun readSensorInfo(): Pair<Int, List<String>> {
        return try {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensors = sm.getSensorList(Sensor.TYPE_ALL)
            val names = sensors.map { "${it.name} (${it.vendor})" }
            Pair(sensors.size, names)
        } catch (_: Throwable) {
            Pair(0, emptyList())
        }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val kb = 1024.0
            val mb = kb * 1024.0
            val gb = mb * 1024.0
            return when {
                bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
                bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
                bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
                else -> "$bytes B"
            }
        }
    }
}
