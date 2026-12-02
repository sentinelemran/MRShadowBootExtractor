package com.shadow.info.data

import android.annotation.SuppressLint
import android.app.ActivityManager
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
import android.os.SystemClock
import android.view.Display
import com.shadow.info.model.DeviceInfoReport
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

class DeviceInfoCollector(private val context: Context) {

    fun collect(): DeviceInfoReport {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val model = Build.MODEL.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val device = Build.DEVICE.orEmpty()
        val product = Build.PRODUCT.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()
        val board = Build.BOARD.orEmpty()
        val socInfo = readSocInfo(hardware)
        val androidVersion = Build.VERSION.RELEASE.orEmpty()
        val sdkInt = Build.VERSION.SDK_INT
        val securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty()
        val buildId = Build.ID.orEmpty()
        val buildDisplay = Build.DISPLAY.orEmpty()
        val buildIncremental = Build.VERSION.INCREMENTAL.orEmpty()
        val buildType = "${Build.TYPE} / ${Build.TAGS}"
        val bootloader = Build.BOOTLOADER.orEmpty()
        val radioVersion = try { Build.getRadioVersion().orEmpty().ifBlank { "N/A" } } catch (_: Throwable) { "N/A" }
        val kernelVersion = readKernelVersion()
        val uptime = formatUptime(SystemClock.elapsedRealtime())
        val activeSlot = getSystemProperty("ro.boot.slot_suffix").ifBlank { "Non-A/B" }
        val verifiedBootState = getSystemProperty("ro.boot.verifiedbootstate").ifBlank { "Unknown" }
        val suBinaryDetected = checkSuBinaries()
        val fingerprint = Build.FINGERPRINT.orEmpty()
        val cpuAbis = Build.SUPPORTED_ABIS.joinToString(", ")
        val cpuCores = Runtime.getRuntime().availableProcessors()
        val cpuFreqRange = readCpuFreqRange()
        val glEsVersion = readGlEsVersion()

        val (totalRam, availRam, swapTotal, swapFree) = readMemInfo()
        val (totalStorage, freeStorage) = readStatFs(Environment.getDataDirectory().path)
        val (rootTotal, rootFree) = readStatFs(Environment.getRootDirectory().path)
        val battery = readBatteryInfo()
        val displayInfo = readDisplayInfo()
        val cameras = readCameraInfo()
        val net = readNetworkInfo()
        val (sensorCount, sensorNames) = readSensorInfo()

        val reportText = buildString {
            appendLine("==============================================")
            appendLine("         DEVICE INFO - FULL SYSTEM REPORT     ")
            appendLine("==============================================")
            appendLine("[DEVICE & BUILD]")
            appendLine("Manufacturer   : $manufacturer")
            appendLine("Brand / Model  : $brand / $model")
            appendLine("Codename/Prod  : $device / $product")
            appendLine("Board / HW     : $board / $hardware")
            appendLine("SoC / Chipset  : $socInfo")
            appendLine("Android / API  : $androidVersion (API $sdkInt)")
            appendLine("Security Patch : $securityPatch")
            appendLine("Build ID       : $buildId")
            appendLine("Build Display  : $buildDisplay")
            appendLine("Incremental    : $buildIncremental")
            appendLine("Build Type     : $buildType")
            appendLine("Bootloader     : $bootloader")
            appendLine("Baseband/Radio : $radioVersion")
            appendLine("Kernel         : $kernelVersion")
            appendLine("Active Slot    : $activeSlot")
            appendLine("Verified Boot  : $verifiedBootState")
            appendLine("SU Binary      : ${if (suBinaryDetected) "Detected" else "Not Detected"}")
            appendLine("Uptime         : $uptime")
            appendLine("Fingerprint    : $fingerprint")
            appendLine()
            appendLine("[CPU & GPU]")
            appendLine("CPU ABIs       : $cpuAbis ($cpuCores Cores)")
            appendLine("CPU Freq Range : $cpuFreqRange")
            appendLine("GPU / OpenGL   : OpenGL ES $glEsVersion")
            appendLine()
            appendLine("[MEMORY & STORAGE]")
            appendLine("RAM Total      : ${formatBytes(totalRam)}")
            appendLine("RAM Available  : ${formatBytes(availRam)}")
            appendLine("RAM Used       : ${formatBytes((totalRam - availRam).coerceAtLeast(0L))}")
            appendLine("Swap Total/Free: ${formatBytes(swapTotal)} / ${formatBytes(swapFree)}")
            appendLine("Data Storage   : ${formatBytes(totalStorage)} (Free: ${formatBytes(freeStorage)})")
            appendLine("System Root    : ${formatBytes(rootTotal)} (Free: ${formatBytes(rootFree)})")
            appendLine()
            appendLine("[BATTERY]")
            appendLine("Level          : ${battery.level}%")
            appendLine("Status         : ${battery.status} (${battery.plugged})")
            appendLine("Health         : ${battery.health}")
            appendLine("Temperature    : ${String.format(Locale.US, "%.1f", battery.tempC)} °C")
            appendLine("Voltage        : ${battery.voltageMv} mV")
            appendLine("Current Now    : ${battery.currentMa} mA")
            appendLine("Technology     : ${battery.tech}")
            appendLine()
            appendLine("[DISPLAY]")
            appendLine("Resolution     : ${displayInfo.resolution}")
            appendLine("Density        : ${displayInfo.densityDpi} dpi (${displayInfo.densityBucket})")
            appendLine("Refresh Rate   : ${String.format(Locale.US, "%.1f", displayInfo.refreshRate)} Hz")
            appendLine("Supported Rates: ${displayInfo.supportedRates}")
            appendLine("HDR Support    : ${displayInfo.hdrSupport}")
            appendLine()
            appendLine("[NETWORK]")
            appendLine("State          : ${net.status}")
            appendLine("Interface      : ${net.iface}")
            appendLine("IP Addresses   : ${net.ips}")
            appendLine("DNS Servers    : ${net.dns}")
            appendLine("Link Bandwidth : ${net.bandwidth}")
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
            appendLine("==============================================")
        }

        return DeviceInfoReport(
            manufacturer = manufacturer,
            model = model,
            brand = brand,
            device = device,
            product = product,
            hardware = hardware,
            board = board,
            socInfo = socInfo,
            androidVersion = androidVersion,
            sdkInt = sdkInt,
            securityPatch = securityPatch,
            buildId = buildId,
            buildDisplay = buildDisplay,
            buildIncremental = buildIncremental,
            buildType = buildType,
            bootloader = bootloader,
            radioVersion = radioVersion,
            kernelVersion = kernelVersion,
            uptime = uptime,
            activeSlot = activeSlot,
            verifiedBootState = verifiedBootState,
            suBinaryDetected = suBinaryDetected,
            fingerprint = fingerprint,
            cpuAbis = cpuAbis,
            cpuCores = cpuCores,
            cpuFreqRange = cpuFreqRange,
            glEsVersion = glEsVersion,
            totalRamBytes = totalRam,
            availableRamBytes = availRam,
            swapTotalBytes = swapTotal,
            swapFreeBytes = swapFree,
            totalStorageBytes = totalStorage,
            freeStorageBytes = freeStorage,
            rootStorageTotalBytes = rootTotal,
            rootStorageFreeBytes = rootFree,
            batteryLevel = battery.level,
            batteryStatus = battery.status,
            batteryHealth = battery.health,
            batteryTempCelsius = battery.tempC,
            batteryVoltageMv = battery.voltageMv,
            batteryCurrentMa = battery.currentMa,
            batteryTech = battery.tech,
            batteryPlugged = battery.plugged,
            displayResolution = displayInfo.resolution,
            displayDensityDpi = displayInfo.densityDpi,
            displayDensityBucket = displayInfo.densityBucket,
            displayRefreshRateHz = displayInfo.refreshRate,
            displaySupportedRates = displayInfo.supportedRates,
            displayHdrSupport = displayInfo.hdrSupport,
            camerasSummary = cameras,
            networkStatus = net.status,
            networkInterface = net.iface,
            networkIps = net.ips,
            networkDns = net.dns,
            networkBandwidth = net.bandwidth,
            sensorCount = sensorCount,
            sensorNames = sensorNames,
            formattedTextReport = reportText
        )
    }

    @SuppressLint("PrivateApi")
    private fun getSystemProperty(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            (method.invoke(null, key, "") as? String).orEmpty().trim()
        } catch (_: Throwable) {
            ""
        }
    }

    private fun checkSuBinaries(): Boolean {
        val paths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/vendor/bin/su",
            "/su/bin/su"
        )
        return paths.any { path ->
            try {
                File(path).exists()
            } catch (_: Throwable) {
                false
            }
        }
    }

    private fun readSocInfo(hardwareFallback: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val socMfg = Build.SOC_MANUFACTURER.orEmpty()
            val socMod = Build.SOC_MODEL.orEmpty()
            val combined = "$socMfg $socMod".trim()
            if (combined.isNotBlank() && !combined.equals("unknown", ignoreCase = true)) {
                return combined
            }
        }
        val platform = getSystemProperty("ro.board.platform")
        return when {
            platform.isNotBlank() -> "$platform ($hardwareFallback)"
            hardwareFallback.isNotBlank() -> hardwareFallback
            else -> "Unknown"
        }
    }

    private fun readKernelVersion(): String {
        val osVersion = System.getProperty("os.version").orEmpty()
        return try {
            val procVer = File("/proc/version").readText().trim()
            procVer.substringBefore(" (").ifBlank { osVersion }
        } catch (_: Throwable) {
            osVersion.ifBlank { "Unknown" }
        }
    }

    private fun readCpuFreqRange(): String {
        return try {
            val minKhz = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_min_freq").readText().trim().toLongOrNull()
            val maxKhz = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq").readText().trim().toLongOrNull()
            if (minKhz != null && maxKhz != null) {
                "${minKhz / 1000} MHz - ${String.format(Locale.US, "%.2f", maxKhz / 1_000_000.0)} GHz"
            } else {
                "Restricted / N/A"
            }
        } catch (_: Throwable) {
            "Restricted / N/A"
        }
    }

    private fun readGlEsVersion(): String {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            am.deviceConfigurationInfo.glEsVersion ?: "N/A"
        } catch (_: Throwable) {
            "N/A"
        }
    }

    private fun formatUptime(ms: Long): String {
        val totalSeconds = ms / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (days > 0) "${days}d ${hours}h ${minutes}m ${seconds}s"
        else "${hours}h ${minutes}m ${seconds}s"
    }

    private data class MemReading(val total: Long, val avail: Long, val swapTotal: Long, val swapFree: Long)

    private fun readMemInfo(): MemReading {
        var totalKb = 0L
        var availableKb = 0L
        var freeKb = 0L
        var swapTotalKb = 0L
        var swapFreeKb = 0L
        try {
            File("/proc/meminfo").useLines { lines ->
                lines.forEach { line ->
                    when {
                        line.startsWith("MemTotal:") -> totalKb = extractKbValue(line)
                        line.startsWith("MemAvailable:") -> availableKb = extractKbValue(line)
                        line.startsWith("MemFree:") -> freeKb = extractKbValue(line)
                        line.startsWith("SwapTotal:") -> swapTotalKb = extractKbValue(line)
                        line.startsWith("SwapFree:") -> swapFreeKb = extractKbValue(line)
                    }
                }
            }
        } catch (_: Throwable) {
        }
        val effectiveAvail = if (availableKb > 0L) availableKb else freeKb
        return MemReading(totalKb * 1024L, effectiveAvail * 1024L, swapTotalKb * 1024L, swapFreeKb * 1024L)
    }

    private fun extractKbValue(line: String): Long {
        val parts = line.trim().split(Regex("\\s+"))
        return parts.getOrNull(1)?.toLongOrNull() ?: 0L
    }

    private fun readStatFs(path: String): Pair<Long, Long> {
        return try {
            val stat = StatFs(path)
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
        val currentMa: Int,
        val tech: String,
        val plugged: String
    )

    private fun readBatteryInfo(): BatteryReading {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val currentMa = try {
                bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) / 1000
            } catch (_: Throwable) {
                0
            }

            if (intent == null) {
                return BatteryReading(0, "Unknown", "Unknown", 0f, 0, currentMa, "Unknown", "None")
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

            BatteryReading(level, status, health, tempTenths / 10f, voltageMv, currentMa, tech, plugged)
        } catch (_: Throwable) {
            BatteryReading(0, "Unknown", "Unknown", 0f, 0, 0, "Unknown", "None")
        }
    }

    private data class DisplayReading(
        val resolution: String,
        val densityDpi: Int,
        val densityBucket: String,
        val refreshRate: Float,
        val supportedRates: String,
        val hdrSupport: String
    )

    private fun readDisplayInfo(): DisplayReading {
        val densityDpi = context.resources.displayMetrics.densityDpi
        val bucket = when {
            densityDpi <= 120 -> "ldpi"
            densityDpi <= 160 -> "mdpi"
            densityDpi <= 240 -> "hdpi"
            densityDpi <= 320 -> "xhdpi"
            densityDpi <= 480 -> "xxhdpi"
            else -> "xxxhdpi"
        }
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                val mode = display.mode
                val rates = display.supportedModes
                    .map { "${it.refreshRate.roundToInt()} Hz" }
                    .distinct()
                    .joinToString(", ")
                val hdrTypes = display.hdrCapabilities?.supportedHdrTypes?.map { type ->
                    when (type) {
                        Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                        Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                        Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                        else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            type == Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS
                        ) "HDR10+" else "HDR"
                    }
                }?.distinct()?.joinToString(", ").orEmpty().ifBlank { "None" }

                DisplayReading(
                    resolution = "${mode.physicalWidth}x${mode.physicalHeight}",
                    densityDpi = densityDpi,
                    densityBucket = bucket,
                    refreshRate = mode.refreshRate,
                    supportedRates = rates.ifBlank { "${mode.refreshRate.roundToInt()} Hz" },
                    hdrSupport = hdrTypes
                )
            } else {
                val resDm = context.resources.displayMetrics
                DisplayReading("${resDm.widthPixels}x${resDm.heightPixels}", densityDpi, bucket, 60f, "60 Hz", "N/A")
            }
        } catch (_: Throwable) {
            val resDm = context.resources.displayMetrics
            DisplayReading("${resDm.widthPixels}x${resDm.heightPixels}", densityDpi, bucket, 60f, "60 Hz", "N/A")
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
                val focal = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.firstOrNull()?.let { "${it}mm" } ?: "N/A"
                val aperture = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                    ?.firstOrNull()?.let { "f/$it" } ?: "N/A"
                val flash = if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) "Flash" else "No Flash"

                result.add("ID $id [$facing] - $mp | $aperture | $focal | $flash [$hwLevel]")
            }
        } catch (e: Throwable) {
            result.add("Camera query error: ${e.message}")
        }
        return result
    }

    private data class NetReading(val status: String, val iface: String, val ips: String, val dns: String, val bandwidth: String)

    private fun readNetworkInfo(): NetReading {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork
            val caps = cm.getNetworkCapabilities(network)
            if (network == null || caps == null) {
                NetReading("Offline / No Active Network", "None", "None", "None", "0 Mbps")
            } else {
                val transports = buildList {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add("Wi-Fi")
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) add("Cellular")
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) add("Ethernet")
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) add("VPN")
                }.joinToString(" + ").ifEmpty { "Connected" }

                val validated = if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) "Validated" else "Limited"
                val linkProps = cm.getLinkProperties(network)
                val iface = linkProps?.interfaceName ?: "N/A"
                val ips = linkProps?.linkAddresses?.mapNotNull { it.address.hostAddress }?.joinToString(", ").orEmpty().ifBlank { "N/A" }
                val dns = linkProps?.dnsServers?.mapNotNull { it.hostAddress }?.joinToString(", ").orEmpty().ifBlank { "N/A" }
                val downMbps = caps.linkDownstreamBandwidthKbps / 1000
                val upMbps = caps.linkUpstreamBandwidthKbps / 1000
                NetReading("$transports ($validated)", iface, ips, dns, "Down ${downMbps}Mbps / Up ${upMbps}Mbps")
            }
        } catch (_: Throwable) {
            NetReading("Unavailable", "N/A", "N/A", "N/A", "N/A")
        }
    }

    private fun readSensorInfo(): Pair<Int, List<String>> {
        return try {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensors = sm.getSensorList(Sensor.TYPE_ALL)
            val names = sensors.map {
                "${it.name} | ${it.vendor} (${String.format(Locale.US, "%.2f", it.power)} mA)"
            }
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
