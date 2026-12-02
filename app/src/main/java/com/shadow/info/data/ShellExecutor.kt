package com.shadow.info.data

import android.annotation.SuppressLint
import com.shadow.info.model.PartitionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

class ShellExecutor {

    companion object {
        private val TARGET_PARTITIONS = listOf("boot", "init_boot")

        fun getOutputFileName(partition: PartitionInfo): String {
            return when {
                partition.isActiveSlot && partition.name.startsWith("init_boot") -> "init_boot.img"
                partition.isActiveSlot && partition.name.startsWith("boot") -> "boot.img"
                else -> "${partition.name}.img"
            }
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

    suspend fun executeRoot(command: String): ShellResult = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("su", "-c", command).start()
            readProcessOutput(process)
        } catch (e: Throwable) {
            ShellResult(-1, "", e.message ?: "Root execution failed")
        }
    }

    private fun readProcessOutput(process: Process): ShellResult {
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
        return ShellResult(exitCode, stdout.toString().trim(), stderr.toString().trim())
    }

    @SuppressLint("PrivateApi")
    fun detectCurrentSlot(): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            val slot = (method.invoke(null, "ro.boot.slot_suffix", "") as? String).orEmpty().trim()
            if (slot.isNotBlank()) slot else "Non-A/B"
        } catch (_: Throwable) {
            "Non-A/B"
        }
    }

    suspend fun scanBootPartitions(currentSlot: String): Pair<List<PartitionInfo>, ShellResult> =
        withContext(Dispatchers.IO) {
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

            val result = executeRoot(scanScript)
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
        onProgress: (bytesWritten: Long, totalBytes: Long, progress: Float) -> Unit
    ): ShellResult = withContext(Dispatchers.IO) {
        val outputFileName = getOutputFileName(partition)
        val outputPath = "/sdcard/Download/$outputFileName"
        val ddCommand =
            "mkdir -p /sdcard/Download && dd if=${partition.path} of=$outputPath bs=4096"

        val process: Process = try {
            ProcessBuilder("su", "-c", ddCommand).start()
        } catch (e: Throwable) {
            return@withContext ShellResult(-1, "", e.message ?: "Failed to start su dd")
        }

        val totalBytes = partition.sizeBytes
        var result = ShellResult(-1, "", "")

        coroutineScope {
            val pollJob = launch {
                while (isActive) {
                    delay(350L)
                    val statRes = executeRoot("stat -c %s \"$outputPath\" 2>/dev/null || echo 0")
                    val written = statRes.stdout.trim().toLongOrNull() ?: 0L
                    val fraction = if (totalBytes > 0L) {
                        (written.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                    } else {
                        0f
                    }
                    onProgress(written, totalBytes, fraction)
                }
            }

            result = readProcessOutput(process)
            pollJob.cancel()

            if (result.isSuccess) {
                val verifyRes = executeRoot("stat -c %s \"$outputPath\" 2>/dev/null || echo 0")
                val finalSize = verifyRes.stdout.trim().toLongOrNull() ?: totalBytes
                onProgress(finalSize, totalBytes.coerceAtLeast(finalSize), 1f)
            }
        }

        result
    }
}
