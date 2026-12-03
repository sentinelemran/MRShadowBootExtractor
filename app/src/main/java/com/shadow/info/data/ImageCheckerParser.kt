package com.shadow.info.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.shadow.info.data.DeviceInfoCollector.Companion.formatBytes
import com.shadow.info.model.ImageCheckResult
import com.shadow.info.model.ImageRootStatus
import com.shadow.info.model.SparseImageInfo
import java.io.FileInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.Locale
import java.util.zip.GZIPInputStream

class ImageCheckerParser(private val context: Context) {

    companion object {
        private const val HEADER_READ_SIZE = 4096
        private const val FOOTER_READ_SIZE = 64
        private const val MAX_SLICE_BYTES = 120L * 1024L * 1024L
        private const val MAX_DECOMPRESSED_BYTES = 120L * 1024L * 1024L
        private const val MAX_VENDOR_SCAN_BYTES = 400L * 1024L * 1024L
        private const val VENDOR_CHUNK_SIZE = 2 * 1024 * 1024
        private const val STREAM_CHUNK_SIZE = 64 * 1024
        private const val OVERLAP_BYTES = 512

        private val LINUX_VERSION_REGEX = Regex("Linux version \\d+\\.\\d+\\.\\d+[^\\x00\\r\\n]{0,180}")
        private val VENDOR_PROP_KEYS = listOf(
            "ro.product.vendor.brand",
            "ro.product.vendor.model",
            "ro.product.vendor.device",
            "ro.vendor.build.version.release",
            "ro.vendor.build.security_patch",
            "ro.vendor.build.fingerprint"
        )
    }

    fun parse(uri: Uri): ImageCheckResult {
        val fileName = resolveFileName(uri)

        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("Unable to open selected file descriptor.")

        pfd.use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { fis ->
                val channel = fis.channel
                val fileSize = channel.size()
                if (fileSize <= 0L) {
                    throw IllegalStateException("Selected file is empty (0 bytes).")
                }

                val headerLen = minOf(HEADER_READ_SIZE.toLong(), fileSize).toInt()
                val header = readChannelBytes(channel, 0L, headerLen)

                val avbSigned = if (fileSize >= FOOTER_READ_SIZE) {
                    val footer = readChannelBytes(channel, fileSize - FOOTER_READ_SIZE, FOOTER_READ_SIZE)
                    footer.size >= 4 &&
                        footer[0] == 'A'.code.toByte() &&
                        footer[1] == 'V'.code.toByte() &&
                        footer[2] == 'B'.code.toByte() &&
                        footer[3] == 'f'.code.toByte()
                } else {
                    false
                }

                val magicStr8 = if (header.size >= 8) {
                    String(header, 0, 8, Charsets.US_ASCII)
                } else {
                    ""
                }

                return when {
                    magicStr8 == "ANDROID!" -> parseBootOrInitBoot(
                        channel = channel,
                        fileName = fileName,
                        fileSize = fileSize,
                        header = header,
                        avbSigned = avbSigned
                    )
                    magicStr8 == "VNDRBOOT" -> parseVendorBoot(
                        channel = channel,
                        fileName = fileName,
                        fileSize = fileSize,
                        header = header,
                        avbSigned = avbSigned
                    )
                    else -> parseVendorOrPartition(
                        channel = channel,
                        fileName = fileName,
                        fileSize = fileSize,
                        header = header,
                        avbSigned = avbSigned
                    )
                }
            }
        }
    }

    private fun parseBootOrInitBoot(
        channel: FileChannel,
        fileName: String,
        fileSize: Long,
        header: ByteArray,
        avbSigned: Boolean
    ): ImageCheckResult {
        val headerVersion = header.uint32LE(40)
        val kernelSize: Long
        val ramdiskSize: Long
        val pageSize: Long
        val osVersionRaw: Long
        val cmdline: String
        val signatureSize: Long?
        val kernelOffset: Long
        val ramdiskOffset: Long

        if (headerVersion > 10L || headerVersion in 0L..2L) {
            kernelSize = header.uint32LE(8)
            ramdiskSize = header.uint32LE(16)
            val rawPage = header.uint32LE(36)
            pageSize = if (rawPage in 1024L..65536L && (rawPage and (rawPage - 1L)) == 0L) rawPage else 4096L
            osVersionRaw = header.uint32LE(44)
            cmdline = header.readNullTerminatedString(64, 576)
            signatureSize = null
            kernelOffset = pageSize
            ramdiskOffset = pageSize + ceilDiv(kernelSize, pageSize) * pageSize
        } else {
            kernelSize = header.uint32LE(8)
            ramdiskSize = header.uint32LE(12)
            osVersionRaw = header.uint32LE(16)
            // offset 20 is header_size
            cmdline = header.readNullTerminatedString(44, 1580)
            signatureSize = if (headerVersion == 4L && header.size >= 1584) header.uint32LE(1580) else null
            pageSize = 4096L
            kernelOffset = 4096L
            ramdiskOffset = 4096L + ceilDiv(kernelSize, 4096L) * 4096L
        }

        val (osVersion, securityPatch) = decodeOsVersion(osVersionRaw)

        val warningsEn = mutableListOf<String>()
        val warningsBn = mutableListOf<String>()

        val roleEn: String
        val roleBn: String
        when {
            kernelSize == 0L && ramdiskSize > 0L -> {
                roleEn = "init_boot.img (Android 13+ Ramdisk)"
                roleBn = "init_boot.img (Android 13+ Ramdisk)"
            }
            kernelSize > 0L && ramdiskSize == 0L && headerVersion in 3L..4L -> {
                roleEn = "boot.img (GKI Kernel-only)"
                roleBn = "boot.img (শুধুমাত্র GKI কার্নেল)"
                warningsEn.add("Ramdisk not found in boot.img. To root with Magisk, patch init_boot.img instead.")
                warningsBn.add("boot.img-তে Ramdisk পাওয়া যায়নি। Magisk দিয়ে রুট করতে init_boot.img প্যাচ করুন।")
            }
            else -> {
                roleEn = "boot.img / recovery.img"
                roleBn = "boot.img / recovery.img"
            }
        }

        val markers = LinkedHashSet<String>()
        var kernelCompression: String? = null
        var linuxVersion: String? = null

        if (kernelSize in 1L until MAX_SLICE_BYTES && kernelOffset + kernelSize <= fileSize) {
            val kInfo = inspectSlice(
                channel = channel,
                offset = kernelOffset,
                size = kernelSize,
                isKernel = true,
                markersOut = markers,
                warningsEn = warningsEn,
                warningsBn = warningsBn
            )
            kernelCompression = kInfo.compression
            linuxVersion = kInfo.linuxVersion
        } else if (kernelSize >= MAX_SLICE_BYTES) {
            warningsEn.add("Kernel slice exceeds 120 MB safety limit; skipped deep scan.")
            warningsBn.add("কার্নেল সাইজ ১২০ MB-র বেশি হওয়ায় ডিপ স্ক্যান এড়িয়ে যাওয়া হয়েছে।")
        }

        var ramdiskCompression: String? = null
        if (ramdiskSize in 1L until MAX_SLICE_BYTES && ramdiskOffset + ramdiskSize <= fileSize) {
            val rInfo = inspectSlice(
                channel = channel,
                offset = ramdiskOffset,
                size = ramdiskSize,
                isKernel = false,
                markersOut = markers,
                warningsEn = warningsEn,
                warningsBn = warningsBn
            )
            ramdiskCompression = rInfo.compression
        } else if (ramdiskSize >= MAX_SLICE_BYTES) {
            warningsEn.add("Ramdisk slice exceeds 120 MB safety limit; skipped deep scan.")
            warningsBn.add("Ramdisk সাইজ ১২০ MB-র বেশি হওয়ায় ডিপ স্ক্যান এড়িয়ে যাওয়া হয়েছে।")
        }

        val rootStatus = when {
            markers.isNotEmpty() -> ImageRootStatus.PATCHED
            kernelSize > 0L || ramdiskSize > 0L -> ImageRootStatus.STOCK
            else -> ImageRootStatus.UNKNOWN
        }

        val result = ImageCheckResult(
            fileName = fileName,
            fileSizeBytes = fileSize,
            imageType = roleEn,
            roleSummaryEn = roleEn,
            roleSummaryBn = roleBn,
            magic = "ANDROID!",
            avbSigned = avbSigned,
            headerVersion = headerVersion,
            pageSize = pageSize,
            kernelSize = kernelSize,
            kernelOffset = kernelOffset,
            ramdiskSize = ramdiskSize,
            ramdiskOffset = ramdiskOffset,
            signatureSize = signatureSize,
            osVersion = osVersion,
            securityPatch = securityPatch,
            cmdline = cmdline.ifBlank { null },
            kernelCompression = kernelCompression,
            ramdiskCompression = ramdiskCompression,
            linuxKernelVersion = linuxVersion,
            rootStatus = rootStatus,
            detectedMarkers = markers.toList(),
            warningsEn = warningsEn,
            warningsBn = warningsBn
        )
        return result.copy(formattedReport = buildFormattedReport(result))
    }

    private fun parseVendorBoot(
        channel: FileChannel,
        fileName: String,
        fileSize: Long,
        header: ByteArray,
        avbSigned: Boolean
    ): ImageCheckResult {
        val headerVersion = header.uint32LE(8)
        val rawPage = header.uint32LE(12)
        val pageSize = if (rawPage in 1024L..65536L && (rawPage and (rawPage - 1L)) == 0L) rawPage else 4096L
        val vendorRamdiskSize = header.uint32LE(24)
        val cmdline = header.readNullTerminatedString(28, 2076)
        val dtbSize = if (header.size >= 2104) header.uint32LE(2100) else 0L

        val baseHeaderBytes = if (headerVersion >= 4L) 2128L else 2112L
        val ramdiskOffset = ceilDiv(baseHeaderBytes, pageSize) * pageSize

        val markers = LinkedHashSet<String>()
        val warningsEn = mutableListOf<String>()
        val warningsBn = mutableListOf<String>()
        var ramdiskCompression: String? = null

        if (vendorRamdiskSize in 1L until MAX_SLICE_BYTES && ramdiskOffset + vendorRamdiskSize <= fileSize) {
            val rInfo = inspectSlice(
                channel = channel,
                offset = ramdiskOffset,
                size = vendorRamdiskSize,
                isKernel = false,
                markersOut = markers,
                warningsEn = warningsEn,
                warningsBn = warningsBn
            )
            ramdiskCompression = rInfo.compression
        }

        val rootStatus = when {
            markers.isNotEmpty() -> ImageRootStatus.PATCHED
            vendorRamdiskSize > 0L -> ImageRootStatus.STOCK
            else -> ImageRootStatus.NOT_APPLICABLE
        }

        val role = "vendor_boot.img (Vendor Boot v$headerVersion)"
        val result = ImageCheckResult(
            fileName = fileName,
            fileSizeBytes = fileSize,
            imageType = role,
            roleSummaryEn = role,
            roleSummaryBn = role,
            magic = "VNDRBOOT",
            avbSigned = avbSigned,
            headerVersion = headerVersion,
            pageSize = pageSize,
            ramdiskSize = vendorRamdiskSize,
            ramdiskOffset = ramdiskOffset,
            dtbSize = dtbSize,
            cmdline = cmdline.ifBlank { null },
            ramdiskCompression = ramdiskCompression,
            rootStatus = rootStatus,
            detectedMarkers = markers.toList(),
            warningsEn = warningsEn,
            warningsBn = warningsBn
        )
        return result.copy(formattedReport = buildFormattedReport(result))
    }

    private fun parseVendorOrPartition(
        channel: FileChannel,
        fileName: String,
        fileSize: Long,
        header: ByteArray,
        avbSigned: Boolean
    ): ImageCheckResult {
        val isSparse = header.size >= 28 &&
            header[0] == 0x3A.toByte() &&
            header[1] == 0xFF.toByte() &&
            header[2] == 0x26.toByte() &&
            header[3] == 0xED.toByte()

        val isExt4 = header.size >= 0x43A &&
            header[0x438] == 0x53.toByte() &&
            header[0x439] == 0xEF.toByte()

        val isErofs = header.size >= 1028 &&
            header[1024] == 0xE2.toByte() &&
            header[1025] == 0xE1.toByte() &&
            header[1026] == 0xF5.toByte() &&
            header[1027] == 0xE0.toByte()

        val warningsEn = mutableListOf<String>()
        val warningsBn = mutableListOf<String>()
        var sparseInfo: SparseImageInfo? = null
        val vendorProps = LinkedHashMap<String, String>()

        val magicHex = if (header.size >= 4) {
            String.format(Locale.US, "%02X %02X %02X %02X", header[0], header[1], header[2], header[3])
        } else {
            "N/A"
        }

        val fsType: String
        val roleEn: String
        val roleBn: String

        when {
            isSparse -> {
                val major = header.uint16LE(4)
                val minor = header.uint16LE(6)
                val blkSz = header.uint32LE(12)
                val totalBlks = header.uint32LE(16)
                val totalChunks = header.uint32LE(20)
                val uncompressed = blkSz * totalBlks
                sparseInfo = SparseImageInfo(major, minor, blkSz, totalBlks, totalChunks, uncompressed)
                fsType = "Android Sparse Image v$major.$minor"
                roleEn = "vendor.img / partition (Sparse Image)"
                roleBn = "vendor.img / পার্টিশন (Sparse ইমেজ)"
                warningsEn.add("Sparse image detected. Build properties are packed inside sparse chunks.")
                warningsBn.add("Sparse ইমেজ পাওয়া গেছে। এর ভেতরের প্রোপার্টি স্পার্স চাঙ্কে প্যাক করা রয়েছে।")
            }
            isExt4 -> {
                fsType = "Raw EXT4 Filesystem"
                roleEn = "vendor.img / partition (Raw EXT4)"
                roleBn = "vendor.img / পার্টিশন (Raw EXT4)"
                scanVendorProperties(channel, fileSize, vendorProps)
            }
            isErofs -> {
                fsType = "Raw EROFS Filesystem"
                roleEn = "vendor.img / partition (Raw EROFS)"
                roleBn = "vendor.img / পার্টিশন (Raw EROFS)"
                scanVendorProperties(channel, fileSize, vendorProps)
            }
            else -> {
                fsType = "Unknown / Raw Binary"
                roleEn = "Unrecognized Image / Raw Partition"
                roleBn = "অজানা ইমেজ / Raw পার্টিশন"
                scanVendorProperties(channel, fileSize, vendorProps)
                if (vendorProps.isEmpty()) {
                    warningsEn.add("Standard ANDROID!, VNDRBOOT, Sparse, EXT4, or EROFS header not detected.")
                    warningsBn.add("স্ট্যান্ডার্ড ANDROID!, VNDRBOOT, Sparse, EXT4 বা EROFS হেডার পাওয়া যায়নি।")
                }
            }
        }

        val result = ImageCheckResult(
            fileName = fileName,
            fileSizeBytes = fileSize,
            imageType = roleEn,
            roleSummaryEn = roleEn,
            roleSummaryBn = roleBn,
            magic = magicHex,
            avbSigned = avbSigned,
            filesystemType = fsType,
            sparseInfo = sparseInfo,
            vendorProperties = vendorProps,
            rootStatus = ImageRootStatus.NOT_APPLICABLE,
            warningsEn = warningsEn,
            warningsBn = warningsBn
        )
        return result.copy(formattedReport = buildFormattedReport(result))
    }

    private fun scanVendorProperties(
        channel: FileChannel,
        fileSize: Long,
        propsOut: MutableMap<String, String>
    ) {
        val scanLimit = minOf(fileSize, MAX_VENDOR_SCAN_BYTES)
        val propRegexes = VENDOR_PROP_KEYS.associateWith { key ->
            Regex("${Regex.escape(key)}=([^\\x00\\r\\n]{1,180})")
        }

        ChannelSliceInputStream(channel, 0L, scanLimit).use { sliceStream ->
            scanStreamInChunks(sliceStream, scanLimit, VENDOR_CHUNK_SIZE) { text ->
                for ((key, regex) in propRegexes) {
                    if (!propsOut.containsKey(key)) {
                        val match = regex.find(text)
                        if (match != null) {
                            val value = match.groupValues[1].trim()
                            if (value.isNotEmpty() && value.all { it.code in 32..126 }) {
                                propsOut[key] = value
                            }
                        }
                    }
                }
                propsOut.size < VENDOR_PROP_KEYS.size
            }
        }
    }

    private data class SliceScanInfo(
        val compression: String,
        val linuxVersion: String?
    )

    private fun inspectSlice(
        channel: FileChannel,
        offset: Long,
        size: Long,
        isKernel: Boolean,
        markersOut: MutableSet<String>,
        warningsEn: MutableList<String>,
        warningsBn: MutableList<String>
    ): SliceScanInfo {
        val magicLen = minOf(16L, size).toInt()
        val magicBytes = readChannelBytes(channel, offset, magicLen)
        val compression = detectCompression(magicBytes)
        var linuxVersion: String? = null

        val scanText: (String) -> Boolean = { chunkText ->
            if (isKernel && linuxVersion == null) {
                linuxVersion = LINUX_VERSION_REGEX.find(chunkText)?.value?.trim()
            }
            val lower = chunkText.lowercase(Locale.US)
            if (isKernel) {
                if (lower.contains("kernelsu")) markersOut.add("KernelSU (kernel)")
                if (lower.contains("kpatch")) markersOut.add("APatch / kpatch (kernel)")
            } else {
                if (lower.contains(".backup/.magisk")) markersOut.add("Magisk (.backup/.magisk)")
                if (lower.contains("overlay.d")) markersOut.add("Magisk (overlay.d)")
                if (lower.contains("magiskinit") || lower.contains("magisk64") || lower.contains("magisk32") || lower.contains("magisk")) {
                    markersOut.add("Magisk (magisk)")
                }
                if (lower.contains("kernelsu")) markersOut.add("KernelSU (kernelsu)")
                if (lower.contains("ksud")) markersOut.add("KernelSU (ksud)")
                if (lower.contains("apatch")) markersOut.add("APatch (apatch)")
                if (lower.contains("kpatch")) markersOut.add("APatch (kpatch)")
            }
            true
        }

        // Always scan raw slice bytes first
        ChannelSliceInputStream(channel, offset, size).use { rawIn ->
            scanStreamInChunks(rawIn, size, STREAM_CHUNK_SIZE, scanText)
        }

        // Decompress if GZIP or LZ4 Frame/Legacy
        try {
            when (compression) {
                "GZIP" -> {
                    ChannelSliceInputStream(channel, offset, size).use { rawIn ->
                        GZIPInputStream(rawIn, 32 * 1024).use { gzIn ->
                            scanStreamInChunks(gzIn, MAX_DECOMPRESSED_BYTES, STREAM_CHUNK_SIZE, scanText)
                        }
                    }
                }
                "LZ4 Frame" -> {
                    ChannelSliceInputStream(channel, offset, size).use { rawIn ->
                        decompressLz4Frame(rawIn, scanText)
                    }
                }
                "LZ4 Legacy" -> {
                    ChannelSliceInputStream(channel, offset, size).use { rawIn ->
                        decompressLz4Legacy(rawIn, scanText)
                    }
                }
                "XZ" -> {
                    warningsEn.add("${if (isKernel) "Kernel" else "Ramdisk"} uses XZ compression; only raw slice was scanned.")
                    warningsBn.add("${if (isKernel) "Kernel" else "Ramdisk"} XZ কম্প্রেসড; শুধুমাত্র raw অংশ স্ক্যান করা হয়েছে।")
                }
            }
        } catch (e: Throwable) {
            warningsEn.add("Decompression warning ($compression): ${e.message}")
            warningsBn.add("ডিকম্প্রেশন সতর্কতা ($compression): ${e.message}")
        }

        return SliceScanInfo(compression, linuxVersion)
    }

    private fun detectCompression(bytes: ByteArray): String {
        if (bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()) {
            return "GZIP"
        }
        if (bytes.size >= 4 &&
            bytes[0] == 0x04.toByte() &&
            bytes[1] == 0x22.toByte() &&
            bytes[2] == 0x4D.toByte() &&
            bytes[3] == 0x18.toByte()
        ) {
            return "LZ4 Frame"
        }
        if (bytes.size >= 4 &&
            bytes[0] == 0x02.toByte() &&
            bytes[1] == 0x21.toByte() &&
            bytes[2] == 0x4C.toByte() &&
            bytes[3] == 0x18.toByte()
        ) {
            return "LZ4 Legacy"
        }
        if (bytes.size >= 6 &&
            bytes[0] == 0xFD.toByte() &&
            bytes[1] == 0x37.toByte() &&
            bytes[2] == 0x7A.toByte() &&
            bytes[3] == 0x58.toByte() &&
            bytes[4] == 0x5A.toByte() &&
            bytes[5] == 0x00.toByte()
        ) {
            return "XZ"
        }
        if (bytes.size >= 6 && String(bytes, 0, 6, Charsets.US_ASCII) == "070701") {
            return "Raw CPIO"
        }
        return "Raw / Uncompressed"
    }

    private fun scanStreamInChunks(
        input: InputStream,
        maxBytes: Long,
        chunkSize: Int,
        onChunkText: (String) -> Boolean
    ) {
        val buffer = ByteArray(chunkSize + OVERLAP_BYTES)
        var overlapLen = 0
        var totalRead = 0L

        while (totalRead < maxBytes) {
            val toRead = minOf(chunkSize.toLong(), maxBytes - totalRead).toInt()
            val bytesRead = input.read(buffer, overlapLen, toRead)
            if (bytesRead <= 0) break

            totalRead += bytesRead
            val totalBufLen = overlapLen + bytesRead
            val text = String(buffer, 0, totalBufLen, Charsets.ISO_8859_1)
            val shouldContinue = onChunkText(text)
            if (!shouldContinue) break

            overlapLen = minOf(OVERLAP_BYTES, totalBufLen)
            System.arraycopy(buffer, totalBufLen - overlapLen, buffer, 0, overlapLen)
        }
    }

    private fun decompressLz4Frame(input: InputStream, onChunkText: (String) -> Boolean) {
        val magic = ByteArray(4)
        if (!readExact(input, magic, 4)) return
        val flg = input.read()
        val bd = input.read()
        if (flg < 0 || bd < 0) return

        val hasBlockChecksum = (flg and 0x10) != 0
        val hasContentSize = (flg and 0x08) != 0
        val hasDictId = (flg and 0x01) != 0

        if (hasContentSize) skipExact(input, 8)
        if (hasDictId) skipExact(input, 4)
        if (input.read() < 0) return // Header Checksum

        val ring = ByteArray(65536)
        var ringPos = 0
        val scanner = Lz4TextEmitter(onChunkText)
        val sizeBuf = ByteArray(4)
        var totalOut = 0L

        while (totalOut < MAX_DECOMPRESSED_BYTES && readExact(input, sizeBuf, 4)) {
            val word = sizeBuf.uint32LE(0)
            if (word == 0L) break
            val isUncompressed = (word and 0x80000000L) != 0L
            val blockSize = (word and 0x7FFFFFFFL).toInt()
            if (blockSize <= 0 || blockSize > 16 * 1024 * 1024) break

            val block = ByteArray(blockSize)
            if (!readExact(input, block, blockSize)) break
            if (hasBlockChecksum) skipExact(input, 4)

            if (isUncompressed) {
                for (b in block) {
                    ring[ringPos and 0xFFFF] = b
                    ringPos++
                }
                totalOut += blockSize
                scanner.emit(block, blockSize)
            } else {
                val (newPos, written) = decodeLz4Block(block, blockSize, ring, ringPos, scanner)
                ringPos = newPos
                totalOut += written
            }
        }
        scanner.flush()
    }

    private fun decompressLz4Legacy(input: InputStream, onChunkText: (String) -> Boolean) {
        val magic = ByteArray(4)
        if (!readExact(input, magic, 4)) return

        val ring = ByteArray(65536)
        var ringPos = 0
        val scanner = Lz4TextEmitter(onChunkText)
        val sizeBuf = ByteArray(4)
        var totalOut = 0L

        while (totalOut < MAX_DECOMPRESSED_BYTES && readExact(input, sizeBuf, 4)) {
            val blockSize = sizeBuf.uint32LE(0).toInt()
            if (blockSize <= 0 || blockSize > 16 * 1024 * 1024) break

            val block = ByteArray(blockSize)
            if (!readExact(input, block, blockSize)) break

            val (newPos, written) = decodeLz4Block(block, blockSize, ring, ringPos, scanner)
            ringPos = newPos
            totalOut += written
        }
        scanner.flush()
    }

    private fun decodeLz4Block(
        src: ByteArray,
        srcLen: Int,
        ring: ByteArray,
        startRingPos: Int,
        emitter: Lz4TextEmitter
    ): Pair<Int, Long> {
        var pos = 0
        var ringPos = startRingPos
        var written = 0L
        val outChunk = ByteArray(STREAM_CHUNK_SIZE)
        var outLen = 0

        fun emitByte(b: Byte) {
            ring[ringPos and 0xFFFF] = b
            ringPos++
            written++
            outChunk[outLen++] = b
            if (outLen == outChunk.size) {
                emitter.emit(outChunk, outLen)
                outLen = 0
            }
        }

        while (pos < srcLen) {
            val token = src[pos++].toInt() and 0xFF
            var litLen = token ushr 4
            if (litLen == 15) {
                while (pos < srcLen) {
                    val extra = src[pos++].toInt() and 0xFF
                    litLen += extra
                    if (extra != 255) break
                }
            }
            val safeLit = minOf(litLen, srcLen - pos)
            for (i in 0 until safeLit) {
                emitByte(src[pos++])
            }
            if (pos + 2 > srcLen) break

            val offset = (src[pos++].toInt() and 0xFF) or ((src[pos++].toInt() and 0xFF) shl 8)
            if (offset <= 0 || offset > 65535) break

            var matchLen = (token and 0x0F) + 4
            if ((token and 0x0F) == 15) {
                while (pos < srcLen) {
                    val extra = src[pos++].toInt() and 0xFF
                    matchLen += extra
                    if (extra != 255) break
                }
            }
            for (i in 0 until matchLen) {
                val b = ring[(ringPos - offset) and 0xFFFF]
                emitByte(b)
            }
        }
        if (outLen > 0) {
            emitter.emit(outChunk, outLen)
        }
        return Pair(ringPos, written)
    }

    private class Lz4TextEmitter(private val onChunkText: (String) -> Boolean) {
        private val buf = ByteArray(STREAM_CHUNK_SIZE + OVERLAP_BYTES)
        private var len = 0

        fun emit(data: ByteArray, dataLen: Int) {
            var idx = 0
            while (idx < dataLen) {
                val space = STREAM_CHUNK_SIZE - (len - minOf(len, OVERLAP_BYTES))
                val copyCount = minOf(dataLen - idx, maxOf(1, minOf(buf.size - len, space)))
                System.arraycopy(data, idx, buf, len, copyCount)
                len += copyCount
                idx += copyCount
                if (len >= STREAM_CHUNK_SIZE) {
                    flush()
                }
            }
        }

        fun flush() {
            if (len <= 0) return
            val text = String(buf, 0, len, Charsets.ISO_8859_1)
            onChunkText(text)
            val overlap = minOf(OVERLAP_BYTES, len)
            System.arraycopy(buf, len - overlap, buf, 0, overlap)
            len = overlap
        }
    }

    private class ChannelSliceInputStream(
        private val channel: FileChannel,
        startOffset: Long,
        length: Long
    ) : InputStream() {
        private var pos = startOffset
        private var remaining = length
        private val single = ByteArray(1)

        override fun read(): Int {
            val count = read(single, 0, 1)
            return if (count <= 0) -1 else (single[0].toInt() and 0xFF)
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0L) return -1
            val toRead = minOf(len.toLong(), remaining).toInt()
            if (toRead <= 0) return 0
            val bb = ByteBuffer.wrap(b, off, toRead)
            channel.position(pos)
            var total = 0
            while (bb.hasRemaining()) {
                val n = channel.read(bb)
                if (n < 0) break
                total += n
            }
            if (total == 0) return -1
            pos += total
            remaining -= total
            return total
        }
    }

    private fun readChannelBytes(channel: FileChannel, offset: Long, length: Int): ByteArray {
        if (length <= 0) return ByteArray(0)
        val buf = ByteBuffer.allocate(length)
        channel.position(offset)
        while (buf.hasRemaining()) {
            if (channel.read(buf) < 0) break
        }
        buf.flip()
        val out = ByteArray(buf.remaining())
        buf.get(out)
        return out
    }

    private fun readExact(input: InputStream, dst: ByteArray, len: Int): Boolean {
        var read = 0
        while (read < len) {
            val n = input.read(dst, read, len - read)
            if (n < 0) return false
            read += n
        }
        return true
    }

    private fun skipExact(input: InputStream, count: Int) {
        val dummy = ByteArray(count)
        readExact(input, dummy, count)
    }

    private fun decodeOsVersion(raw: Long): Pair<String?, String?> {
        if (raw == 0L) return Pair(null, null)
        val osVer = raw ushr 11
        val a = osVer ushr 14
        val b = (osVer ushr 7) and 0x7F
        val c = osVer and 0x7F
        val osStr = if (a > 0L) "Android $a.$b.$c" else null

        val patch = raw and 0x7FF
        val year = (patch ushr 4) + 2000
        val month = patch and 0xF
        val patchStr = if (month in 1L..12L) {
            String.format(Locale.US, "%04d-%02d", year, month)
        } else {
            null
        }
        return Pair(osStr, patchStr)
    }

    private fun resolveFileName(uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "selected_image.img"
    }

    private fun ceilDiv(a: Long, b: Long): Long {
        if (a <= 0L || b <= 0L) return 0L
        return (a + b - 1L) / b
    }

    private fun ByteArray.uint32LE(offset: Int): Long {
        if (offset + 4 > size) return 0L
        return (this[offset].toLong() and 0xFFL) or
            ((this[offset + 1].toLong() and 0xFFL) shl 8) or
            ((this[offset + 2].toLong() and 0xFFL) shl 16) or
            ((this[offset + 3].toLong() and 0xFFL) shl 24)
    }

    private fun ByteArray.uint16LE(offset: Int): Int {
        if (offset + 2 > size) return 0
        return (this[offset].toInt() and 0xFF) or
            ((this[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun ByteArray.readNullTerminatedString(start: Int, endExclusive: Int): String {
        val safeStart = start.coerceAtLeast(0)
        val safeEnd = endExclusive.coerceAtMost(size)
        if (safeStart >= safeEnd) return ""
        var end = safeStart
        while (end < safeEnd && this[end] != 0.toByte()) {
            end++
        }
        return String(this, safeStart, end - safeStart, Charsets.UTF_8).trim()
    }

    private fun buildFormattedReport(r: ImageCheckResult): String = buildString {
        appendLine("==============================================")
        appendLine("      MR SHADOW - ANDROID IMAGE CHECKER       ")
        appendLine("==============================================")
        appendLine("[FILE INFO]")
        appendLine("File Name      : ${r.fileName}")
        appendLine("File Size      : ${formatBytes(r.fileSizeBytes)} (${r.fileSizeBytes} bytes)")
        appendLine("Detected Role  : ${r.roleSummaryEn}")
        appendLine("Magic          : ${r.magic}")
        appendLine("AVB 2.0 Footer : ${if (r.avbSigned) "Signed (AVBf present)" else "Not Signed / No AVBf"}")
        appendLine()
        appendLine("[HEADER & OS INFO]")
        r.headerVersion?.let { appendLine("Header Version : v$it") }
        r.pageSize?.let { appendLine("Page Size      : $it bytes") }
        r.osVersion?.let { appendLine("OS Version     : $it") }
        r.securityPatch?.let { appendLine("Security Patch : $it") }
        r.kernelSize?.let { appendLine("Kernel Size    : ${formatBytes(it)} (Offset: 0x${r.kernelOffset?.toString(16)})") }
        r.ramdiskSize?.let { appendLine("Ramdisk Size   : ${formatBytes(it)} (Offset: 0x${r.ramdiskOffset?.toString(16)})") }
        r.dtbSize?.let { appendLine("DTB Size       : ${formatBytes(it)}") }
        r.signatureSize?.let { appendLine("Signature Size : $it bytes") }
        r.filesystemType?.let { appendLine("Filesystem     : $it") }
        r.sparseInfo?.let { s ->
            appendLine("Sparse Version : ${s.majorVersion}.${s.minorVersion}")
            appendLine("Block Size     : ${s.blockSize} bytes | Blocks: ${s.totalBlocks} | Chunks: ${s.totalChunks}")
            appendLine("Uncompressed   : ${formatBytes(s.uncompressedSizeBytes)}")
        }
        r.cmdline?.let { appendLine("Cmdline        : $it") }
        if (r.vendorProperties.isNotEmpty()) {
            appendLine()
            appendLine("[VENDOR BUILD PROPERTIES]")
            r.vendorProperties.forEach { (k, v) ->
                appendLine("$k = $v")
            }
        }
        appendLine()
        appendLine("[ROOT & KERNEL STATUS]")
        r.kernelCompression?.let { appendLine("Kernel Comp    : $it") }
        r.ramdiskCompression?.let { appendLine("Ramdisk Comp   : $it") }
        r.linuxKernelVersion?.let { appendLine("Linux Version  : $it") }
        val statusText = when (r.rootStatus) {
            ImageRootStatus.STOCK -> "STOCK (Clean)"
            ImageRootStatus.PATCHED -> "PATCHED (${r.detectedMarkers.joinToString(", ")})"
            ImageRootStatus.UNKNOWN -> "UNKNOWN"
            ImageRootStatus.NOT_APPLICABLE -> "N/A"
        }
        appendLine("Root Status    : $statusText")
        if (r.warningsEn.isNotEmpty()) {
            appendLine()
            appendLine("[WARNINGS & TIPS]")
            r.warningsEn.forEach { appendLine("! $it") }
        }
        appendLine("==============================================")
    }
}
