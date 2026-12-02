package com.shadow.info.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.info.data.DeviceInfoCollector.Companion.formatBytes
import com.shadow.info.data.ShellExecutor
import com.shadow.info.model.LogLevel
import com.shadow.info.model.MainUiState
import com.shadow.info.model.PartitionInfo
import com.shadow.info.ui.theme.NeonAmber
import com.shadow.info.ui.theme.NeonBlack
import com.shadow.info.ui.theme.NeonBorder
import com.shadow.info.ui.theme.NeonCard
import com.shadow.info.ui.theme.NeonCyan
import com.shadow.info.ui.theme.NeonGreen
import com.shadow.info.ui.theme.NeonRed
import com.shadow.info.ui.theme.NeonSurfaceVariant
import com.shadow.info.ui.theme.NeonTextPrimary
import com.shadow.info.ui.theme.NeonTextSecondary
import com.shadow.info.util.FirmwareHelper
import com.shadow.info.util.tr

@Composable
fun FindFirmwareScreen(
    uiState: MainUiState,
    onRequestRootAndScan: () -> Unit,
    onExtractPartition: (PartitionInfo) -> Unit,
    onAddLog: (LogLevel, String) -> Unit
) {
    val context = LocalContext.current
    val isBn = uiState.isBangla
    val info = uiState.deviceInfo
    val extraction = uiState.extractionProgress

    val brandPortal = FirmwareHelper.getBrandPortal(info)
    val exactBuildUrl = FirmwareHelper.getExactBuildSearchUrl(info)
    val secondaryArchive = FirmwareHelper.getSecondaryArchiveRoute(info)

    fun openUrl(url: String, label: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            onAddLog(LogLevel.INFO, "Opened $label: $url")
        } catch (e: Exception) {
            Toast.makeText(
                context,
                tr(isBn, "No browser found!", "কোনো ব্রাউজার পাওয়া যায়নি!"),
                Toast.LENGTH_SHORT
            ).show()
            onAddLog(LogLevel.ERROR, "Failed to open $label: ${e.message}")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card 1: Smart Stock Firmware / OTA Finder
        item {
            NeonCard(borderColor = NeonGreen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isBn, "FIND STOCK FIRMWARE / OTA", "স্টক ফার্মওয়্যার / OTA খুঁজুন"),
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                FirmwareMetaRow(tr(isBn, "Brand / Model", "ব্র্যান্ড / মডেল"), "${info.manufacturer} ${info.model}")
                FirmwareMetaRow(tr(isBn, "Codename", "কোডনেম"), info.device)
                FirmwareMetaRow(tr(isBn, "Android OS", "Android ভার্সন"), "${info.androidVersion} (API ${info.sdkInt})")
                FirmwareMetaRow(tr(isBn, "Build Display", "বিল্ড নম্বর"), info.buildDisplay)
                FirmwareMetaRow(tr(isBn, "Incremental", "ইনক্রিমেন্টাল"), info.buildIncremental)
                FirmwareMetaRow(tr(isBn, "Active Slot", "সক্রিয় স্লট"), uiState.currentSlot)

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { openUrl(brandPortal.url, "Brand Firmware Portal") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(isBn, brandPortal.titleBn, brandPortal.titleEn).let {
                            if (isBn) brandPortal.titleBn else brandPortal.titleEn
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { openUrl(exactBuildUrl, "Exact Build Firmware Search") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NeonCyan)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(isBn, "SEARCH EXACT BUILD FIRMWARE", "সঠিক বিল্ড অনুযায়ী ফার্মওয়্যার খুঁজুন"),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { openUrl(secondaryArchive.url, "Firmware Archive / XDA") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonBorder)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr(isBn, "XDA / ARCHIVE", "XDA / আর্কাইভ"),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val summary = "${info.manufacturer} ${info.model} | Device: ${info.device} | Build: ${info.buildDisplay} | Incremental: ${info.buildIncremental} | Android ${info.androidVersion}"
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Build Info", summary))
                            Toast.makeText(
                                context,
                                tr(isBn, "Build info copied!", "বিল্ড তথ্য কপি হয়েছে!"),
                                Toast.LENGTH_SHORT
                            ).show()
                            onAddLog(LogLevel.INFO, "Copied build info: $summary")
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonBorder)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonTextPrimary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr(isBn, "COPY BUILD", "বিল্ড কপি"),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonTextPrimary
                        )
                    }
                }
            }
        }

        // Card 2: Root Boot / Init_Boot Extractor
        item {
            NeonCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(isBn, "ROOT BOOT EXTRACTOR", "রুট বুট এক্সট্র্যাক্টর"),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = when {
                            !uiState.rootChecked -> tr(isBn, "TAP TO CHECK", "চেক করুন")
                            uiState.isRootAvailable -> tr(isBn, "ROOTED (UID 0)", "রুট পাওয়া গেছে")
                            else -> tr(isBn, "NO ROOT", "রুট নেই")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            !uiState.rootChecked -> NeonAmber
                            uiState.isRootAvailable -> NeonGreen
                            else -> NeonRed
                        }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                Text(
                    text = tr(
                        isBn,
                        "For rooted phones only: grants Root (su) permission to extract boot.img & init_boot.img directly to /sdcard/Download/.",
                        "শুধুমাত্র রুটেড ফোনের জন্য: Root (su) পারমিশন নিয়ে সরাসরি /sdcard/Download/-এ boot.img ও init_boot.img এক্সট্র্যাক্ট করে।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonTextSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onRequestRootAndScan,
                    enabled = !uiState.isScanningPartitions && !extraction.isExtracting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack)
                ) {
                    if (uiState.isScanningPartitions) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = NeonBlack,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isBn, "GRANT ROOT & SCAN BOOT.IMG", "রুট পারমিশন দিন ও স্ক্যান করুন"),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Extraction Progress Card
        if (extraction.isExtracting || extraction.statusMessage.isNotBlank()) {
            item {
                NeonCard(
                    borderColor = when {
                        extraction.isError -> NeonRed
                        extraction.isExtracting -> NeonCyan
                        else -> NeonGreen
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                extraction.isError -> Icons.Default.Error
                                extraction.isExtracting -> Icons.Default.Download
                                else -> Icons.Default.CheckCircle
                            },
                            contentDescription = null,
                            tint = if (extraction.isError) NeonRed else NeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${extraction.partitionName} -> ${extraction.outputPath}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { extraction.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = if (extraction.isError) NeonRed else NeonGreen,
                        trackColor = NeonSurfaceVariant,
                        strokeCap = StrokeCap.Round
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = extraction.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (extraction.isError) NeonRed else NeonGreen,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(extraction.progress * 100).toInt()}% (${formatBytes(extraction.bytesWritten)} / ${formatBytes(extraction.totalBytes)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
            }
        }

        // Partition List
        if (uiState.partitions.isNotEmpty()) {
            item {
                Text(
                    text = tr(
                        isBn,
                        "// DETECTED BOOT PARTITIONS (${uiState.partitions.size})",
                        "// প্রাপ্ত বুট পার্টিশনসমূহ (${uiState.partitions.size})"
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            items(uiState.partitions, key = { it.path }) { partition ->
                PartitionCard(
                    partition = partition,
                    isBn = isBn,
                    enabled = !extraction.isExtracting,
                    onExtract = { onExtractPartition(partition) }
                )
            }
        } else if (uiState.rootChecked && !uiState.isRootAvailable) {
            item {
                NeonCard(borderColor = NeonAmber.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(
                                isBn,
                                "Root not found. Use the Stock Firmware links above to download your official OTA/ROM and extract boot.img.",
                                "ফোনে Root পাওয়া যায়নি। উপরের Stock Firmware লিংক থেকে আপনার ফোনের অফিশিয়াল ফার্মওয়্যার ডাউনলোড করুন।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonTextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FirmwareMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NeonTextSecondary,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value.ifBlank { "N/A" },
            style = MaterialTheme.typography.bodySmall,
            color = NeonTextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.62f)
        )
    }
}

@Composable
private fun PartitionCard(
    partition: PartitionInfo,
    isBn: Boolean,
    enabled: Boolean,
    onExtract: () -> Unit
) {
    val outputFileName = ShellExecutor.getOutputFileName(partition)

    NeonCard(borderColor = if (partition.isActiveSlot) NeonGreen else NeonBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Storage, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = partition.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonGreen
                )
                if (partition.isActiveSlot) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .border(1.dp, NeonGreen, RoundedCornerShape(4.dp))
                            .background(NeonGreen.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tr(isBn, "ACTIVE", "সক্রিয়"),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen
                        )
                    }
                }
            }
            Text(
                text = if (partition.sizeBytes > 0L) formatBytes(partition.sizeBytes) else "N/A",
                style = MaterialTheme.typography.labelMedium,
                color = NeonCyan
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Path: ${partition.path}",
            style = MaterialTheme.typography.bodySmall,
            color = NeonTextPrimary
        )
        Text(
            text = "Output: /sdcard/Download/$outputFileName",
            style = MaterialTheme.typography.bodySmall,
            color = NeonTextSecondary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onExtract,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack)
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tr(
                    isBn,
                    "EXTRACT ${outputFileName.uppercase()}",
                    "$outputFileName এক্সট্র্যাক্ট করুন"
                ),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
