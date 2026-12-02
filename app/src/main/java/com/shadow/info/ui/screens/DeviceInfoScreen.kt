package com.shadow.info.ui.screens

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
import androidx.compose.material.icons.filled.Security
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
import com.shadow.info.data.DeviceInfoCollector.Companion.formatBytes
import com.shadow.info.model.LogLevel
import com.shadow.info.model.MainUiState
import com.shadow.info.ui.theme.NeonBlack
import com.shadow.info.ui.theme.NeonBorder
import com.shadow.info.ui.theme.NeonCard
import com.shadow.info.ui.theme.NeonCyan
import com.shadow.info.ui.theme.NeonGreen
import com.shadow.info.ui.theme.NeonSurfaceVariant
import com.shadow.info.ui.theme.NeonTextPrimary
import com.shadow.info.ui.theme.NeonTextSecondary
import com.shadow.info.util.tr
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
        // Hero Summary + Report Actions
        item {
            NeonCard(borderColor = NeonGreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${info.manufacturer} ${info.model}".trim().ifBlank { "Loading..." },
                            style = MaterialTheme.typography.headlineSmall,
                            color = NeonGreen
                        )
                        Text(
                            text = "Android ${info.androidVersion} (API ${info.sdkInt}) • ${info.socInfo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                    OutlinedButton(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(isBn, "REFRESH", "রিফ্রেশ"), style = MaterialTheme.typography.labelSmall, color = NeonGreen)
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
                            cm.setPrimaryClip(ClipData.newPlainText("Device Info Report", info.formattedTextReport))
                            Toast.makeText(
                                context,
                                tr(isBn, "Full report copied!", "সম্পূর্ণ রিপোর্ট কপি হয়েছে!"),
                                Toast.LENGTH_SHORT
                            ).show()
                            onAddLog(LogLevel.INFO, "Full device info report copied.")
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
                                putExtra(Intent.EXTRA_SUBJECT, "Device Info Report - ${info.model}")
                                putExtra(Intent.EXTRA_TEXT, info.formattedTextReport)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    shareIntent,
                                    tr(isBn, "Share Device Report", "ডিভাইস রিপোর্ট শেয়ার করুন")
                                )
                            )
                            onAddLog(LogLevel.INFO, "Shared device info report.")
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

        // System & Build Card
        item {
            SectionCard(
                icon = Icons.Default.Smartphone,
                title = tr(isBn, "SYSTEM & BUILD DETAILS", "সিস্টেম ও বিল্ড বিস্তারিত")
            ) {
                InfoRow(tr(isBn, "Manufacturer", "নির্মাতা"), info.manufacturer)
                InfoRow(tr(isBn, "Brand / Model", "ব্র্যান্ড / মডেল"), "${info.brand} / ${info.model}")
                InfoRow(tr(isBn, "Codename / Product", "কোডনেম / প্রোডাক্ট"), "${info.device} / ${info.product}")
                InfoRow(tr(isBn, "Board / Hardware", "বোর্ড / হার্ডওয়্যার"), "${info.board} / ${info.hardware}")
                InfoRow(tr(isBn, "Android OS", "Android ভার্সন"), "${info.androidVersion} (API ${info.sdkInt})")
                InfoRow(tr(isBn, "Security Patch", "সিকিউরিটি প্যাচ"), info.securityPatch)
                InfoRow(tr(isBn, "Build ID", "বিল্ড আইডি"), info.buildId)
                InfoRow(tr(isBn, "Build Display", "বিল্ড ডিসপ্লে"), info.buildDisplay)
                InfoRow(tr(isBn, "Incremental", "ইনক্রিমেন্টাল"), info.buildIncremental)
                InfoRow(tr(isBn, "Build Type", "বিল্ড টাইপ"), info.buildType)
                InfoRow(tr(isBn, "Bootloader", "বুটলোডার"), info.bootloader)
                InfoRow(tr(isBn, "Baseband / Radio", "বেসব্যান্ড / রেডিও"), info.radioVersion)
                InfoRow(tr(isBn, "Kernel Version", "কার্নেল ভার্সন"), info.kernelVersion)
                InfoRow(tr(isBn, "Uptime", "আপটাইম"), info.uptime)
                InfoRow(tr(isBn, "Fingerprint", "ফিঙ্গারপ্রিন্ট"), info.fingerprint)
            }
        }

        // Security & Boot State Card
        item {
            SectionCard(
                icon = Icons.Default.Security,
                title = tr(isBn, "BOOT & SECURITY STATE", "বুট ও সিকিউরিটি অবস্থা")
            ) {
                InfoRow(tr(isBn, "Active A/B Slot", "সক্রিয় A/B স্লট"), info.activeSlot)
                InfoRow(tr(isBn, "Verified Boot", "ভেরিফায়েড বুট"), info.verifiedBootState)
                InfoRow(
                    tr(isBn, "SU Binary", "SU বাইনারি"),
                    if (info.suBinaryDetected) tr(isBn, "Detected", "শনাক্ত হয়েছে")
                    else tr(isBn, "Not Detected", "পাওয়া যায়নি")
                )
            }
        }

        // CPU & GPU Card
        item {
            SectionCard(
                icon = Icons.Default.Memory,
                title = tr(isBn, "CPU, SOC & GPU", "CPU, SoC ও GPU")
            ) {
                InfoRow(tr(isBn, "SoC / Chipset", "চিপসেট"), info.socInfo)
                InfoRow(tr(isBn, "CPU Cores", "CPU কোর"), "${info.cpuCores} Cores")
                InfoRow(tr(isBn, "Supported ABIs", "সাপোর্টেড ABI"), info.cpuAbis)
                InfoRow(tr(isBn, "CPU Freq (Core 0)", "CPU ফ্রিকোয়েন্সি"), info.cpuFreqRange)
                InfoRow(tr(isBn, "OpenGL ES", "গ্রাফিক্স API"), "OpenGL ES ${info.glEsVersion}")
            }
        }

        // Memory & Storage Card
        item {
            SectionCard(
                icon = Icons.Default.Storage,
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
                InfoRow(tr(isBn, "Swap Total / Free", "Swap মোট / ফ্রি"), "${formatBytes(info.swapTotalBytes)} / ${formatBytes(info.swapFreeBytes)}")

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                val storageUsed = (info.totalStorageBytes - info.freeStorageBytes).coerceAtLeast(0L)
                val storageRatio = if (info.totalStorageBytes > 0L) storageUsed.toFloat() / info.totalStorageBytes.toFloat() else 0f
                InfoRow(tr(isBn, "Internal (/data)", "ইন্টারনাল (/data)"), formatBytes(info.totalStorageBytes))
                InfoRow(tr(isBn, "Data Free", "ফ্রি স্পেস"), formatBytes(info.freeStorageBytes))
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
                InfoRow(tr(isBn, "System Root (/)", "সিস্টেম রুট (/)"), "${formatBytes(info.rootStorageTotalBytes)} (Free: ${formatBytes(info.rootStorageFreeBytes)})")
            }
        }

        // Battery Card
        item {
            SectionCard(
                icon = Icons.Default.BatteryChargingFull,
                title = tr(isBn, "BATTERY TELEMETRY", "ব্যাটারি টেলিমেট্রি")
            ) {
                InfoRow(tr(isBn, "Charge Level", "চার্জ লেভেল"), "${info.batteryLevel}%")
                InfoRow(tr(isBn, "Status / Source", "স্ট্যাটাস / সোর্স"), "${info.batteryStatus} (${info.batteryPlugged})")
                InfoRow(tr(isBn, "Health", "হেলথ"), info.batteryHealth)
                InfoRow(tr(isBn, "Temperature", "তাপমাত্রা"), "${String.format(Locale.US, "%.1f", info.batteryTempCelsius)} °C")
                InfoRow(tr(isBn, "Voltage", "ভোল্টেজ"), "${info.batteryVoltageMv} mV")
                InfoRow(tr(isBn, "Current Draw", "কারেন্ট ফ্লো"), "${info.batteryCurrentMa} mA")
                InfoRow(tr(isBn, "Technology", "টেকনোলজি"), info.batteryTech)
            }
        }

        // Display Card
        item {
            SectionCard(
                icon = Icons.Default.AspectRatio,
                title = tr(isBn, "DISPLAY & HDR", "ডিসপ্লে ও HDR")
            ) {
                InfoRow(tr(isBn, "Resolution", "রেজোলিউশন"), info.displayResolution)
                InfoRow(tr(isBn, "Density", "ডেনসিটি"), "${info.displayDensityDpi} dpi (${info.displayDensityBucket})")
                InfoRow(tr(isBn, "Current Refresh", "বর্তমান রিফ্রেশ"), "${String.format(Locale.US, "%.1f", info.displayRefreshRateHz)} Hz")
                InfoRow(tr(isBn, "Supported Rates", "সাপোর্টেড রেট"), info.displaySupportedRates)
                InfoRow(tr(isBn, "HDR Capabilities", "HDR সাপোর্ট"), info.displayHdrSupport)
            }
        }

        // Network Card
        item {
            SectionCard(
                icon = Icons.Default.Wifi,
                title = tr(isBn, "NETWORK & CONNECTIVITY", "নেটওয়ার্ক ও কানেক্টিভিটি")
            ) {
                InfoRow(tr(isBn, "Connection State", "কানেকশন অবস্থা"), info.networkStatus)
                InfoRow(tr(isBn, "Interface", "ইন্টারফেস"), info.networkInterface)
                InfoRow(tr(isBn, "IP Addresses", "IP ঠিকানা"), info.networkIps)
                InfoRow(tr(isBn, "DNS Servers", "DNS সার্ভার"), info.networkDns)
                InfoRow(tr(isBn, "Link Bandwidth", "ব্যান্ডউইথ"), info.networkBandwidth)
            }
        }

        // Camera Card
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

        // Sensors Card
        item {
            SectionCard(
                icon = Icons.Default.Sensors,
                title = tr(isBn, "SENSORS (${info.sensorCount})", "সেন্সর (${info.sensorCount})")
            ) {
                info.sensorNames.forEach { sensor ->
                    Text(
                        text = "• $sensor",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonTextSecondary,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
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
