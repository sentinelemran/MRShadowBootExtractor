package com.shadow.info.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.info.data.DeviceInfoCollector.Companion.formatBytes
import com.shadow.info.model.ImageRootStatus
import com.shadow.info.model.LogLevel
import com.shadow.info.model.MainUiState
import com.shadow.info.ui.theme.NeonAmber
import com.shadow.info.ui.theme.NeonBlack
import com.shadow.info.ui.theme.NeonBorder
import com.shadow.info.ui.theme.NeonCard
import com.shadow.info.ui.theme.NeonCyan
import com.shadow.info.ui.theme.NeonGreen
import com.shadow.info.ui.theme.NeonRed
import com.shadow.info.ui.theme.NeonTextPrimary
import com.shadow.info.ui.theme.NeonTextSecondary
import com.shadow.info.util.tr

@Composable
fun ImageCheckerScreen(
    uiState: MainUiState,
    onPickImageUri: (Uri) -> Unit,
    onAddLog: (LogLevel, String) -> Unit
) {
    val context = LocalContext.current
    val isBn = uiState.isBangla
    val result = uiState.imageCheckResult

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickImageUri(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeonCard(borderColor = NeonGreen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isBn, "ANDROID IMAGE CHECKER", "অ্যান্ড্রয়েড ইমেজ চেকার"),
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                Text(
                    text = tr(
                        isBn,
                        "Inspect boot.img, init_boot.img, vendor_boot.img, or vendor.img (.img / .bin) safely without root or OOM crash.",
                        "রুট বা ক্র্যাশ ছাড়াই নিরাপদে boot.img, init_boot.img, vendor_boot.img বা vendor.img (.img / .bin) পরীক্ষা করুন।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonTextSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { openDocumentLauncher.launch(arrayOf("*/*")) },
                        enabled = !uiState.isCheckingImage,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack)
                    ) {
                        if (uiState.isCheckingImage) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = NeonBlack,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr(isBn, "SELECT .IMG / .BIN", ".IMG / .BIN বাছাই করুন"),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    if (result != null) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Image Checker Report", result.formattedReport))
                                Toast.makeText(
                                    context,
                                    tr(isBn, "Image report copied!", "ইমেজ রিপোর্ট কপি হয়েছে!"),
                                    Toast.LENGTH_SHORT
                                ).show()
                                onAddLog(LogLevel.INFO, "Copied image checker report for ${result.fileName}")
                            },
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr(isBn, "COPY", "কপি"), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                    }
                }
            }
        }

        if (uiState.isCheckingImage) {
            item {
                NeonCard(borderColor = NeonCyan) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = NeonCyan,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tr(
                                isBn,
                                "Scanning AVB, DTB, Ramdisk, compression & root markers...",
                                "AVB, DTB, Ramdisk, কম্প্রেশন ও রুট মার্কার স্ক্যান হচ্ছে..."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                }
            }
        }

        if (!uiState.imageCheckError.isNullOrBlank()) {
            item {
                NeonCard(borderColor = NeonRed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Error, contentDescription = null, tint = NeonRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.imageCheckError,
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonRed
                        )
                    }
                }
            }
        }

        if (result != null) {
            // Device Identity Card (Which Phone?)
            item {
                val hasIdentity = result.detectedBrand != null ||
                    result.detectedModel != null ||
                    result.detectedDevice != null ||
                    result.detectedFingerprint != null ||
                    result.dtbModel != null ||
                    result.dtbCompatible != null ||
                    result.ramdiskClues.isNotEmpty()

                NeonCard(borderColor = NeonCyan) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Smartphone, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(isBn, "DEVICE IDENTITY (WHICH PHONE?)", "ডিভাইস পরিচিতি (কোন ফোনের ইমেজ?)"),
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                    if (hasIdentity) {
                        result.detectedBrand?.let { CheckerRow(tr(isBn, "Brand / OEM", "ব্র্যান্ড"), it) }
                        result.detectedModel?.let { CheckerRow(tr(isBn, "Model / Product", "মডেল / প্রোডাক্ট"), it) }
                        result.detectedDevice?.let { CheckerRow(tr(isBn, "Device / Codename", "কোডনেম"), it) }
                        result.dtbModel?.let { CheckerRow(tr(isBn, "DTB Board Model", "DTB বোর্ড মডেল"), it) }
                        result.dtbCompatible?.let { CheckerRow(tr(isBn, "DTB Compatible", "DTB কম্প্যাটিবল"), it) }
                        result.detectedFingerprint?.let { CheckerRow(tr(isBn, "Build Fingerprint", "বিল্ড ফিঙ্গারপ্রিন্ট"), it) }
                        if (result.ramdiskClues.isNotEmpty()) {
                            CheckerRow(tr(isBn, "Ramdisk Clues", "র‍্যামডিস্ক সূত্র"), result.ramdiskClues.joinToString(", "))
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val fpParts = result.detectedFingerprint?.split(":", "/") ?: emptyList()
                        val genericBrands = setOf("qti", "qcom", "generic", "aosp", "mediatek", "mtk", "android")
                        val searchQuery = when {
                            fpParts.size >= 5 -> {
                                val brandPart = fpParts[0].trim()
                                val devicePart = fpParts[2].trim()
                                val buildIdPart = fpParts[4].trim()
                                if (brandPart.lowercase() in genericBrands || brandPart.isBlank()) {
                                    "\"$buildIdPart\" $devicePart"
                                } else {
                                    "\"$buildIdPart\" $brandPart $devicePart"
                                }
                            }
                            result.detectedModel != null || result.detectedDevice != null -> {
                                listOfNotNull(result.detectedBrand, result.detectedModel, result.detectedDevice)
                                    .distinct()
                                    .joinToString(" ")
                            }
                            result.dtbModel != null -> "${result.dtbModel} ${result.dtbCompatible ?: ""}".trim()
                            result.ramdiskClues.isNotEmpty() -> result.ramdiskClues.take(2).joinToString(" ")
                            else -> "${result.fileName} ${result.osVersion ?: ""}".trim()
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    val url = "https://www.google.com/search?q=${Uri.encode(searchQuery)}"
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    onAddLog(LogLevel.INFO, "Searched device/build online: $searchQuery")
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        tr(isBn, "No browser found!", "কোনো ব্রাউজার পাওয়া যায়নি!"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr(isBn, "SEARCH FINGERPRINT ONLINE", "অনলাইনে ফোনের মডেল খুঁজুন"),
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    } else {
                        Text(
                            text = tr(
                                isBn,
                                "No device brand/model string is embedded inside this image (common in generic GKI boot.img). Check vendor_boot.img or vendor.img for exact phone model.",
                                "এই ইমেজের ভেতরে ব্র্যান্ড বা মডেলের নাম সংরক্ষিত নেই (অনেক GKI boot.img-তে এমন হয়)। নির্দিষ্ট ফোনের মডেল জানতে vendor_boot.img বা vendor.img চেক করুন।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonTextSecondary
                        )
                    }
                }
            }

            // Root & Kernel Status Banner
            item {
                val statusColor = when (result.rootStatus) {
                    ImageRootStatus.STOCK -> NeonGreen
                    ImageRootStatus.PATCHED -> NeonAmber
                    ImageRootStatus.UNKNOWN -> NeonCyan
                    ImageRootStatus.NOT_APPLICABLE -> NeonCyan
                }
                NeonCard(borderColor = statusColor) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when (result.rootStatus) {
                                ImageRootStatus.STOCK -> Icons.Default.CheckCircle
                                ImageRootStatus.PATCHED -> Icons.Default.Warning
                                else -> Icons.Default.Security
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(isBn, "ROOT & KERNEL STATUS", "রুট ও কার্নেল স্ট্যাটাস"),
                            style = MaterialTheme.typography.titleSmall,
                            color = statusColor
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                    val statusBanner = when (result.rootStatus) {
                        ImageRootStatus.STOCK -> tr(isBn, "✅ STOCK (Clean / Unpatched)", "✅ STOCK (অরিজিনাল / আনপ্যাচড)")
                        ImageRootStatus.PATCHED -> tr(
                            isBn,
                            "⚠️ PATCHED (Detected: ${result.detectedMarkers.joinToString(", ")})",
                            "⚠️ PATCHED (শনাক্ত হয়েছে: ${result.detectedMarkers.joinToString(", ")})"
                        )
                        ImageRootStatus.UNKNOWN -> tr(isBn, "❓ UNKNOWN (Could not verify)", "❓ UNKNOWN (যাচাই করা যায়নি)")
                        ImageRootStatus.NOT_APPLICABLE -> tr(isBn, "ℹ️ PARTITION / VENDOR IMAGE", "ℹ️ পার্টিশন / ভেন্ডর ইমেজ")
                    }

                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.titleMedium,
                        color = statusColor
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    result.kernelCompression?.let {
                        CheckerRow(tr(isBn, "Kernel Format", "কার্নেল ফরম্যাট"), it)
                    }
                    result.ramdiskCompression?.let {
                        CheckerRow(tr(isBn, "Ramdisk Format", "র‍্যামডিস্ক ফরম্যাট"), it)
                    }
                    result.linuxKernelVersion?.let {
                        CheckerRow(tr(isBn, "Linux Version", "লিনাক্স ভার্সন"), it)
                    }
                }
            }

            // Warnings / Tips Card
            val warnings = if (isBn) result.warningsBn else result.warningsEn
            if (warnings.isNotEmpty()) {
                item {
                    NeonCard(borderColor = NeonAmber) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr(isBn, "WARNINGS & TIPS", "সতর্কবার্তা ও পরামর্শ"),
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonAmber
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)
                        warnings.forEach { warn ->
                            Text(
                                text = "• $warn",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonTextPrimary,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // File Info Card
            item {
                CheckerSectionCard(
                    icon = Icons.Default.Storage,
                    title = tr(isBn, "FILE INFO", "ফাইল তথ্য")
                ) {
                    CheckerRow(tr(isBn, "File Name", "ফাইলের নাম"), result.fileName)
                    CheckerRow(tr(isBn, "File Size", "ফাইলের সাইজ"), "${formatBytes(result.fileSizeBytes)} (${result.fileSizeBytes} B)")
                    CheckerRow(tr(isBn, "Detected Role", "শনাক্তকৃত ধরন"), if (isBn) result.roleSummaryBn else result.roleSummaryEn)
                    CheckerRow(tr(isBn, "Magic Header", "ম্যাজিক হেডার"), result.magic)
                    CheckerRow(
                        tr(isBn, "AVB 2.0 Footer", "AVB 2.0 ফুটার"),
                        if (result.avbSigned) tr(isBn, "Signed (AVBf present)", "সাইন করা (AVBf আছে)")
                        else tr(isBn, "Not Signed / No AVBf", "সাইন নেই / AVBf পাওয়া যায়নি")
                    )
                }
            }

            // Header & OS Info Card
            item {
                CheckerSectionCard(
                    icon = Icons.Default.Memory,
                    title = tr(isBn, "HEADER & OS INFO", "হেডার ও OS তথ্য")
                ) {
                    result.headerVersion?.let { CheckerRow(tr(isBn, "Header Version", "হেডার ভার্সন"), "v$it") }
                    result.pageSize?.let { CheckerRow(tr(isBn, "Page Size", "পেজ সাইজ"), "$it bytes") }
                    result.osVersion?.let { CheckerRow(tr(isBn, "OS Version", "OS ভার্সন"), it) }
                    result.securityPatch?.let { CheckerRow(tr(isBn, "Security Patch", "সিকিউরিটি প্যাচ"), it) }
                    result.kernelSize?.let {
                        CheckerRow(
                            tr(isBn, "Kernel Size", "কার্নেল সাইজ"),
                            "${formatBytes(it)} (0x${result.kernelOffset?.toString(16)})"
                        )
                    }
                    result.ramdiskSize?.let {
                        CheckerRow(
                            tr(isBn, "Ramdisk Size", "র‍্যামডিস্ক সাইজ"),
                            "${formatBytes(it)} (0x${result.ramdiskOffset?.toString(16)})"
                        )
                    }
                    result.dtbSize?.let { CheckerRow("DTB Size", formatBytes(it)) }
                    result.signatureSize?.let { CheckerRow(tr(isBn, "AVB Sig Size", "সিগনেচার সাইজ"), "$it bytes") }
                    result.filesystemType?.let { CheckerRow(tr(isBn, "Filesystem", "ফাইলসিস্টেম"), it) }
                    result.sparseInfo?.let { s ->
                        CheckerRow("Sparse Version", "${s.majorVersion}.${s.minorVersion}")
                        CheckerRow("Block / Chunks", "${s.blockSize} B / ${s.totalChunks} chunks")
                        CheckerRow(tr(isBn, "Uncompressed", "আনকম্প্রেসড সাইজ"), formatBytes(s.uncompressedSizeBytes))
                    }
                    result.cmdline?.let { CheckerRow("Cmdline", it) }
                }
            }

            // AVB Properties Card
            if (result.avbProperties.isNotEmpty()) {
                item {
                    CheckerSectionCard(
                        icon = Icons.Default.Security,
                        title = tr(isBn, "AVB 2.0 PROPERTIES", "AVB 2.0 প্রোপার্টি")
                    ) {
                        result.avbProperties.forEach { (k, v) ->
                            CheckerRow(k, v)
                        }
                    }
                }
            }

            // Vendor Build Properties Card
            if (result.vendorProperties.isNotEmpty()) {
                item {
                    CheckerSectionCard(
                        icon = Icons.Default.Security,
                        title = tr(isBn, "VENDOR BUILD PROPERTIES", "ভেন্ডর বিল্ড প্রোপার্টি")
                    ) {
                        result.vendorProperties.forEach { (k, v) ->
                            CheckerRow(k, v)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckerSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    NeonCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = title, style = MaterialTheme.typography.titleSmall)
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)
        Column(content = content)
    }
}

@Composable
private fun CheckerRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NeonTextSecondary,
            modifier = Modifier.weight(0.40f)
        )
        Text(
            text = value.ifBlank { "N/A" },
            style = MaterialTheme.typography.bodySmall,
            color = NeonTextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.60f)
        )
    }
}
