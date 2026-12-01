package com.mrshadow.bootextractor.data

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import com.mrshadow.bootextractor.model.ExecutionMode
import com.mrshadow.bootextractor.model.PartitionInfo
import com.mrshadow.bootextractor.model.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val usedBackend: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

class ShellExecutor {

    companion object {
        const val SHIZUKU_PERMISSION_REQUEST_CODE = 1001
        private val TARGET_PARTITIONS = listOf("boot", "init_boot")

        fun getOutputFileName(partition: PartitionInfo): String {
            return when {
                partition.isActiveSlot && partition.name.startsWith("init_boot") -> "init_boot.img"
                partition.isActiveSlot && partition.name.startsWith("boot") -> "boot.img"
                else -> "${partition.name}.img"
            }
        }
    }

    fun getShizukuStatus(): ShizukuStatus {
        return try {
            val alive = Shizuku.pingBinder()
            if (!alive) {
                ShizukuStatus(isBinderAlive = false, isPermissionGranted = false, uid = -1)
            } else {
                val granted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                val uid = if (granted) {
                    try {
                        Shizuku.getUid()
                    } catch (_: Throwable) {
                        -1
                    }
                } else {
                    -1
                }
                ShizukuStatus(isBinderAlive = true, isPermissionGranted = granted, uid = uid)
            }
        } catch (_: Throwable) {
            ShizukuStatus(isBinderAlive = false, isPermissionGranted = false, uid = -1)
        }
    }

    fun requestShizukuPermission(): Boolean {
        return try {
            if (!Shizuku.pingBinder()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return true
            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun checkRootAvailable(): Boolean = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("su", "-c", "id").start()
            val output = process.inputStream.bufferedReader().readText()
            val code = process.waitFor()
            code == 0 && output.contains("uid=0")
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun executeCommand(
        command: String,
        mode: ExecutionMode,
        rootAvailable: Boolean
    ): ShellResult = withContext(Dispatchers.IO) {
        val shizukuReady = getShizukuStatus().let { it.isBinderAlive && it.isPermissionGranted }

        when (mode) {
            ExecutionMode.ROOT -> executeRoot(command)
            ExecutionMode.SHIZUKU -> {
                if (!shizukuReady) {
                    ShellResult(-1, "", "Shizuku binder not active or permission denied.", "SHIZUKU")
                } else {
                    executeShizuku(command)
                }
            }
            ExecutionMode.AUTO -> {
                when {
                    rootAvailable -> executeRoot(command)
                    shizukuReady -> executeShizuku(command)
                    else -> executeNormalShell(command)
                }
            }
        }
    }

    private fun executeRoot(command: String): ShellResult {
        return try {
            val process = ProcessBuilder("su", "-c", command).start()
            readProcessOutput(process, "ROOT")
        } catch (e: Throwable) {
            ShellResult(-1, "", e.message ?: "Root execution failed", "ROOT")
        }
    }

    @SuppressLint("PrivateApi")
    private fun createShizukuProcess(command: String): Process {
        val shizukuClass = Shizuku::class.java
        val newProcessMethod = shizukuClass.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        newProcessMethod.isAccessible = true
        return newProcessMethod.invoke(
            null,
            arrayOf("sh", "-c", command),
            null,
            null
        ) as Process
    }

    private fun executeShizuku(command: String): ShellResult {
        return try {
            val process = createShizukuProcess(command)
            readProcessOutput(process, "SHIZUKU")
        } catch (e: Throwable) {
            ShellResult(-1, "", e.message ?: "Shizuku execution failed", "SHIZUKU")
        }
    }

    private fun executeNormalShell(command: String): ShellResult {
        return try {
            val process = ProcessBuilder("sh", "-c", command).start()
            readProcessOutput(process, "SHELL")
        } catch (e: Throwable) {
            ShellResult(-1, "", e.message ?: "Shell execution failed", "SHELL")
        }
    }

    private fun readProcessOutput(process: Process, backend: String): ShellResult {
        val stdout = StringBuilder()
        val stderr = StringBuilder()
        BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                stdout.appendLine(line)
            }
        }
        BufferedReader(InputStreamReader(process.errorStream)).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                stderr.appendLine(line)
            }
        }
        val exitCode = process.waitFor()
        return ShellResult(exitCode, stdout.toString().trim(), stderr.toString().trim(), backend)
    }

    suspend fun detectCurrentSlot(mode: ExecutionMode, rootAvailable: Boolean): String =
        withContext(Dispatchers.IO) {
            val sysPropSlot = getSystemProperty("ro.boot.slot_suffix")
            if (sysPropSlot.isNotBlank()) return@withContext sysPropSlot

            val res = executeCommand("getprop ro.boot.slot_suffix", mode, rootAvailable)
            val shellSlot = res.stdout.trim()
            if (shellSlot.isNotBlank()) shellSlot else "Non-A/B"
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

    suspend fun scanBootPartitions(
        currentSlot: String,
        mode: ExecutionMode,
        rootAvailable: Boolean
    ): Pair<List<PartitionInfo>, ShellResult> = withContext(Dispatchers.IO) {
        val scanScript = """
            DIR=""
            if [ -d /dev/block/by-name ]; then
                DIR="/dev/block/by-name"
            elif [ -d /dev/block/bootdevice/by-name ]; then
                DIR="/dev/block/bootdevice/by-name"
            fi
            if [ -z "${'$'}DIR" ]; then
                echo "ERR_NO_DIR"
                exit 2
            fi
            for p in boot boot_a boot_b init_boot init_boot_a init_boot_b; do
                TARGET="${'$'}DIR/${'$'}p"
                if [ -e "${'$'}TARGET" ]; then
                    REAL=${'$'}(readlink -f "${'$'}TARGET" 2>/dev/null || echo "${'$'}TARGET")
                    SIZE=${'$'}(blockdev --getsize64 "${'$'}TARGET" 2>/dev/null || stat -c %s "${'$'}REAL" 2>/dev/null || echo 0)
                    echo "${'$'}p|${'$'}TARGET|${'$'}REAL|${'$'}SIZE"
                fi
            done
        """.trimIndent()

        val result = executeCommand(scanScript, mode, rootAvailable)
        val partitions = mutableListOf<PartitionInfo>()

        if (result.stdout.isNotBlank()) {
            result.stdout.lines().forEach { line ->
                val parts = line.trim().split("|")
                if (parts.size == 4) {
                    val name = parts[0]
                    val path = parts[1]
                    val resolved = parts[2]
                    val size = parts[3].toLongOrNull() ?: 0L
                    val isMatchedBase = TARGET_PARTITIONS.any { base ->
                        name == base || name == "${base}_a" || name == "${base}_b"
                    }
                    if (isMatchedBase) {
                        val isActive = when {
                            currentSlot == "_a" || currentSlot == "_b" -> name.endsWith(currentSlot)
                            else -> !name.endsWith("_a") && !name.endsWith("_b")
                        }
                        partitions.add(
                            PartitionInfo(
                                name = name,
                                path = path,
                                resolvedBlockPath = resolved,
                                sizeBytes = size,
                                isActiveSlot = isActive
                            )
                        )
                    }
                }
            }
        }

        val sorted = partitions.sortedWith(
            compareByDescending<PartitionInfo> { it.isActiveSlot }.thenBy { it.name }
        )
        Pair(sorted, result)
    }

    suspend fun extractPartition(
        partition: PartitionInfo,
        mode: ExecutionMode,
        rootAvailable: Boolean,
        onProgress: (bytesWritten: Long, totalBytes: Long, progress: Float) -> Unit
    ): ShellResult = withContext(Dispatchers.IO) {
        val outputFileName = getOutputFileName(partition)
        val outputPath = "/sdcard/Download/$outputFileName"
        val ddCommand =
            "mkdir -p /sdcard/Download && dd if=${partition.path} of=$outputPath bs=4096"

        val shizukuReady = getShizukuStatus().let { it.isBinderAlive && it.isPermissionGranted }
        val useRoot = when (mode) {
            ExecutionMode.ROOT -> true
            ExecutionMode.SHIZUKU -> false
            ExecutionMode.AUTO -> rootAvailable
        }

        if (mode == ExecutionMode.SHIZUKU && !shizukuReady) {
            return@withContext ShellResult(
                -1,
                "",
                "Shizuku service is not active or permission is not granted.",
                "SHIZUKU"
            )
        }
        if (mode == ExecutionMode.AUTO && !rootAvailable && !shizukuReady) {
            return@withContext ShellResult(
                -1,
                "",
                "Neither Root (su) nor Shizuku permission is available.",
                "NONE"
            )
        }

        val backend = if (useRoot) "ROOT" else "SHIZUKU"
        val process: Process = try {
            if (useRoot) {
                ProcessBuilder("su", "-c", ddCommand).start()
            } else {
                createShizukuProcess(ddCommand)
            }
        } catch (e: Throwable) {
            return@withContext ShellResult(-1, "", e.message ?: "Failed to start dd", backend)
        }

        val totalBytes = partition.sizeBytes
        var result = ShellResult(-1, "", "", backend)

        coroutineScope {
            val pollJob = launch {
                while (isActive) {
                    delay(350L)
                    val statRes = executeCommand(
                        "stat -c %s \"$outputPath\" 2>/dev/null || echo 0",
                        if (useRoot) ExecutionMode.ROOT else ExecutionMode.SHIZUKU,
                        rootAvailable
                    )
                    val written = statRes.stdout.trim().toLongOrNull() ?: 0L
                    val fraction = if (totalBytes > 0L) {
                        (written.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                    } else {
                        0f
                    }
                    onProgress(written, totalBytes, fraction)
                }
            }

            result = readProcessOutput(process, backend)
            pollJob.cancel()

            if (result.isSuccess) {
                val verifyRes = executeCommand(
                    "stat -c %s \"$outputPath\" 2>/dev/null || echo 0",
                    if (useRoot) ExecutionMode.ROOT else ExecutionMode.SHIZUKU,
                    rootAvailable
                )
                val finalSize = verifyRes.stdout.trim().toLongOrNull() ?: totalBytes
                onProgress(finalSize, totalBytes.coerceAtLeast(finalSize), 1f)
            }
        }

        result
    }
}
