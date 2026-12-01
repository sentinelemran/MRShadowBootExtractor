package com.mrshadow.bootextractor.ui.screens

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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mrshadow.bootextractor.data.DeviceInfoCollector.Companion.formatBytes
import com.mrshadow.bootextractor.data.ShellExecutor
import com.mrshadow.bootextractor.model.ExecutionMode
import com.mrshadow.bootextractor.model.MainUiState
import com.mrshadow.bootextractor.model.PartitionInfo
import com.mrshadow.bootextractor.ui.theme.NeonAmber
import com.mrshadow.bootextractor.ui.theme.NeonBlack
import com.mrshadow.bootextractor.ui.theme.NeonBorder
import com.mrshadow.bootextractor.ui.theme.NeonCard
import com.mrshadow.bootextractor.ui.theme.NeonCyan
import com.mrshadow.bootextractor.ui.theme.NeonGreen
import com.mrshadow.bootextractor.ui.theme.NeonRed
import com.mrshadow.bootextractor.ui.theme.NeonSurfaceVariant
import com.mrshadow.bootextractor.ui.theme.NeonTextPrimary
import com.mrshadow.bootextractor.ui.theme.NeonTextSecondary
import com.mrshadow.bootextractor.util.tr

@Composable
fun ExtractorScreen(
    uiState: MainUiState,
    onModeSelected: (ExecutionMode) -> Unit,
    onRefreshPrivileges: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onScanPartitions: () -> Unit,
    onExtractPartition: (PartitionInfo) -> Unit
) {
    val isBn = uiState.isBangla
    val shizuku = uiState.shizukuStatus
    val extraction = uiState.extractionProgress
    val orderedModes = listOf(ExecutionMode.SHIZUKU, ExecutionMode.ROOT, ExecutionMode.AUTO)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                            text = tr(isBn, "PRIVILEGE & SHIZUKU", "প্রিভিলেজ ও শিজুকু"),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    OutlinedButton(
                        onClick = onRefreshPrivileges,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(isBn, "CHECK", "চেক"), style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                StatusRow(
                    label = tr(isBn, "Root (su)", "রুট (su)"),
                    ok = uiState.isRootAvailable,
                    okText = tr(isBn, "GRANTED (UID 0)", "পাওয়া গেছে (UID 0)"),
                    failText = tr(isBn, "NOT GRANTED / TAP ROOT", "অনুমোদিত নয় / ROOT চাপুন")
                )
                StatusRow(
                    label = tr(isBn, "Shizuku Binder", "শিজুকু বাইন্ডার"),
                    ok = shizuku.isBinderAlive,
                    okText = tr(isBn, "RUNNING", "চালু আছে"),
                    failText = tr(isBn, "STOPPED / NOT RUNNING", "বন্ধ আছে")
                )
                StatusRow(
                    label = tr(isBn, "Shizuku Permission", "শিজুকু পারমিশন"),
                    ok = shizuku.isPermissionGranted,
                    okText = tr(isBn, "AUTHORIZED (UID ${shizuku.uid})", "অনুমোদিত (UID ${shizuku.uid})"),
                    failText = tr(isBn, "DENIED / NEEDED", "অনুমতি প্রয়োজন")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(isBn, "Active A/B Slot:", "বর্তমান A/B স্লট:"),
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonTextSecondary
                    )
                    Text(
                        text = uiState.currentSlot,
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                }

                if (shizuku.isBinderAlive && !shizuku.isPermissionGranted) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRequestShizukuPermission,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack)
                    ) {
                        Text(
                            text = tr(isBn, "REQUEST SHIZUKU PERMISSION", "শিজুকু পারমিশন চাইতে ক্লিক করুন"),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        item {
            NeonCard {
                Text(
                    text = tr(isBn, "EXECUTION MODE (DEFAULT: SHIZUKU)", "এক্সিকিউশন মোড (ডিফল্ট: SHIZUKU)"),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    orderedModes.forEach { mode ->
                        val selected = uiState.executionMode == mode
                        OutlinedButton(
                            onClick = { onModeSelected(mode) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (selected) NeonGreen else NeonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) NeonGreen.copy(alpha = 0.16f) else NeonSurfaceVariant,
                                contentColor = if (selected) NeonGreen else NeonTextSecondary
                            ),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = mode.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onScanPartitions,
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
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isBn, "SCAN BOOT & INIT_BOOT", "BOOT ও INIT_BOOT স্ক্যান করুন"),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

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

        item {
            Text(
                text = tr(
                    isBn,
                    "// BOOT & INIT_BOOT PARTITIONS (${uiState.partitions.size})",
                    "// BOOT ও INIT_BOOT পার্টিশনসমূহ (${uiState.partitions.size})"
                ),
                style = MaterialTheme.typography.titleSmall
            )
        }

        if (uiState.partitions.isEmpty()) {
            item {
                NeonCard(borderColor = NeonAmber.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(
                                isBn,
                                "No boot/init_boot partition visible yet. Select SHIZUKU or ROOT (grant permission popup), then tap SCAN.",
                                "এখনো boot বা init_boot পার্টিশন দেখা যাচ্ছে না। SHIZUKU অথবা ROOT সিলেক্ট করে পারমিশন দিন, তারপর SCAN চাপুন।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonTextPrimary
                        )
                    }
                }
            }
        } else {
            items(uiState.partitions, key = { it.path }) { partition ->
                PartitionCard(
                    partition = partition,
                    isBn = isBn,
                    enabled = !extraction.isExtracting,
                    onExtract = { onExtractPartition(partition) }
                )
            }
        }
    }
}

@Composable
private fun StatusRow(
    label: String,
    ok: Boolean,
    okText: String,
    failText: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = NeonTextSecondary)
        Text(
            text = if (ok) okText else failText,
            style = MaterialTheme.typography.labelSmall,
            color = if (ok) NeonGreen else NeonRed,
            fontWeight = FontWeight.Bold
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
