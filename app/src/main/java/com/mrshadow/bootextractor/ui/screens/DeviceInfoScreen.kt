package com.mrshadow.bootextractor.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mrshadow.bootextractor.data.DeviceInfoCollector.Companion.formatBytes
import com.mrshadow.bootextractor.model.LogLevel
import com.mrshadow.bootextractor.model.MainUiState
import com.mrshadow.bootextractor.ui.theme.NeonBlack
import com.mrshadow.bootextractor.ui.theme.NeonBorder
import com.mrshadow.bootextractor.ui.theme.NeonCard
import com.mrshadow.bootextractor.ui.theme.NeonCyan
import com.mrshadow.bootextractor.ui.theme.NeonGreen
import com.mrshadow.bootextractor.ui.theme.NeonSurfaceVariant
import com.mrshadow.bootextractor.ui.theme.NeonTextPrimary
import com.mrshadow.bootextractor.ui.theme.NeonTextSecondary
import com.mrshadow.bootextractor.util.tr
import java.util.Locale

@Composable
fun DeviceInfoScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onExportTxt: (String) -> Unit,
    onAddLog: (LogLevel, String) -> Unit
) {
    val context = LocalContext.current
    val isBn = uiState.isBangla
    val info = uiState.deviceInfo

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
                    Text(
                        text = tr(isBn, "// DEVICE DIAGNOSTICS", "// ডিভাইস ডায়াগনস্টিকস"),
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedButton(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr(isBn, "REFRESH", "রিফ্রেশ"),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("MR SHADOW Device Report", info.formattedTextReport))
                            Toast.makeText(
                                context,
                                tr(isBn, "Full report copied!", "সম্পূর্ণ রিপোর্ট কপি হয়েছে!"),
                                Toast.LENGTH_SHORT
                            ).show()
                            onAddLog(LogLevel.INFO, "Device info report copied to clipboard.")
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(isBn, "COPY", "কপি"), style = MaterialTheme.typography.labelSmall)
                    }

                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "MR SHADOW Device Report - ${info.model}")
                                putExtra(Intent.EXTRA_TEXT, info.formattedTextReport)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    shareIntent,
                                    tr(isBn, "Share Device Report", "ডিভাইস রিপোর্ট শেয়ার করুন")
                                )
                            )
                            onAddLog(LogLevel.INFO, "Opened share sheet for device report.")
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonCyan),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(isBn, "SHARE", "শেয়ার"), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }

                    OutlinedButton(
                        onClick = { onExportTxt(info.formattedTextReport) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonGreen),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(isBn, "EXPORT", "এক্সপোর্ট"), style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                    }
                }
            }
        }

        item {
            SectionCard(
                icon = Icons.Default.Smartphone,
                title = tr(isBn, "SYSTEM & HARDWARE", "সিস্টেম ও হার্ডওয়্যার")
            ) {
                InfoRow(tr(isBn, "Manufacturer", "নির্মাতা"), info.manufacturer)
                InfoRow(tr(isBn, "Brand / Model", "ব্র্যান্ড / মডেল"), "${info.brand} / ${info.model}")
                InfoRow(tr(isBn, "Device / Board", "ডিভাইস / বোর্ড"), "${info.device} / ${info.board}")
                InfoRow(tr(isBn, "Hardware", "হার্ডওয়্যার"), info.hardware)
                InfoRow(tr(isBn, "Android OS", "Android ভার্সন"), "${info.androidVersion} (API ${info.sdkInt})")
                InfoRow(tr(isBn, "Security Patch", "সিকিউরিটি প্যাচ"), info.securityPatch)
                InfoRow(tr(isBn, "Bootloader", "বুটলোডার"), info.bootloader)
                InfoRow(tr(isBn, "CPU ABIs", "CPU আর্কিটেকচার"), "${info.cpuAbis} (${info.cpuCores} Cores)")
            }
        }

        item {
            SectionCard(
                icon = Icons.Default.Memory,
                title = tr(isBn, "MEMORY & STORAGE", "মেমোরি ও স্টোরেজ")
            ) {
                val ramUsed = (info.totalRamBytes - info.availableRamBytes).coerceAtLeast(0L)
                val ramRatio = if (info.totalRamBytes > 0L) ramUsed.toFloat() / info.totalRamBytes.toFloat() else 0f
                InfoRow(tr(isBn, "RAM Total", "মোট RAM"), formatBytes(info.totalRamBytes))
                InfoRow(tr(isBn, "RAM Used / Free", "ব্যবহৃত / ফ্রি RAM"), "${formatBytes(ramUsed)} / ${formatBytes(info.availableRamBytes)}")
                LinearProgressIndicator(
                    progress = { ramRatio.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .height(6.dp),
                    color = NeonGreen,
                    trackColor = NeonSurfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(6.dp))
                val storageUsed = (info.totalStorageBytes - info.freeStorageBytes).coerceAtLeast(0L)
                val storageRatio = if (info.totalStorageBytes > 0L) storageUsed.toFloat() / info.totalStorageBytes.toFloat() else 0f
                InfoRow(tr(isBn, "Internal Storage", "ইন্টারনাল স্টোরেজ"), formatBytes(info.totalStorageBytes))
                InfoRow(tr(isBn, "Storage Free", "ফ্রি স্টোরেজ"), formatBytes(info.freeStorageBytes))
                LinearProgressIndicator(
                    progress = { storageRatio.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .height(6.dp),
                    color = NeonCyan,
                    trackColor = NeonSurfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        item {
            SectionCard(
                icon = Icons.Default.BatteryChargingFull,
                title = tr(isBn, "BATTERY TELEMETRY", "ব্যাটারি তথ্য")
            ) {
                InfoRow(tr(isBn, "Charge Level", "চার্জ লেভেল"), "${info.batteryLevel}%")
                InfoRow(tr(isBn, "Status / Source", "স্ট্যাটাস / সোর্স"), "${info.batteryStatus} (${info.batteryPlugged})")
                InfoRow(tr(isBn, "Health", "হেলথ"), info.batteryHealth)
                InfoRow(tr(isBn, "Temperature", "তাপমাত্রা"), "${String.format(Locale.US, "%.1f", info.batteryTempCelsius)} °C")
                InfoRow(tr(isBn, "Voltage", "ভোল্টেজ"), "${info.batteryVoltageMv} mV")
                InfoRow(tr(isBn, "Technology", "টেকনোলজি"), info.batteryTech)
            }
        }

        item {
            SectionCard(
                icon = Icons.Default.AspectRatio,
                title = tr(isBn, "DISPLAY & NETWORK", "ডিসপ্লে ও নেটওয়ার্ক")
            ) {
                InfoRow(tr(isBn, "Resolution", "রেজোলিউশন"), info.displayResolution)
                InfoRow(tr(isBn, "Density", "ডেনসিটি"), "${info.displayDensityDpi} dpi")
                InfoRow(tr(isBn, "Refresh Rate", "রিফ্রেশ রেট"), "${String.format(Locale.US, "%.1f", info.displayRefreshRateHz)} Hz")
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = NeonBorder)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(isBn, "Network", "নেটওয়ার্ক"), style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                }
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(tr(isBn, "State", "অবস্থা"), info.networkStatus)
                InfoRow(tr(isBn, "Interface", "ইন্টারফেস"), info.networkInterface)
            }
        }

        item {
            SectionCard(
                icon = Icons.Default.CameraAlt,
                title = tr(isBn, "CAMERAS (${info.camerasSummary.size})", "ক্যামেরা (${info.camerasSummary.size})")
            ) {
                if (info.camerasSummary.isEmpty()) {
                    Text(
                        text = tr(isBn, "No camera metadata detected.", "কোনো ক্যামেরা পাওয়া যায়নি।"),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    info.camerasSummary.forEach { cam ->
                        Text(
                            text = "• $cam",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonTextPrimary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            SectionCard(
                icon = Icons.Default.Sensors,
                title = tr(isBn, "SENSORS (${info.sensorCount})", "সেন্সর (${info.sensorCount})")
            ) {
                info.sensorNames.take(15).forEach { sensor ->
                    Text(
                        text = "• $sensor",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonTextSecondary,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
                if (info.sensorNames.size > 15) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr(
                            isBn,
                            "+ ${info.sensorNames.size - 15} more sensors included in exported report.",
                            "+ আরও ${info.sensorNames.size - 15}টি সেন্সর এক্সপোর্ট রিপোর্টে যুক্ত আছে।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonGreen
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Storage, contentDescription = null, tint = NeonTextSecondary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr(isBn, "Real-time system telemetry", "রিয়েল-টাইম সিস্টেম টেলিমেট্রি"),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonTextSecondary
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    NeonCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)
        Column(content = content)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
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
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value.ifBlank { "N/A" },
            style = MaterialTheme.typography.bodySmall,
            color = NeonTextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.58f)
        )
    }
}
