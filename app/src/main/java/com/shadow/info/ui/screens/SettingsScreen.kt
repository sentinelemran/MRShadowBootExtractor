package com.shadow.info.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shadow.info.BuildConfig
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

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onToggleLanguage: (Boolean) -> Unit,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onAddLog: (LogLevel, String) -> Unit
) {
    val context = LocalContext.current
    val isBn = uiState.isBangla

    fun openExternalUrl(url: String, label: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
            onAddLog(LogLevel.INFO, "Opened $label link: $url")
        } catch (e: Exception) {
            Toast.makeText(
                context,
                tr(isBn, "Unable to open $label", "$label ওপেন করা যায়নি"),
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
        item {
            NeonCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isBn, "APP PREFERENCES", "অ্যাপ সেটিংস"),
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(isBn, "Bangla Language (বাংলা)", "বাংলা ভাষা (Bangla)"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = tr(
                                isBn,
                                "Switch entire app interface between English & Bangla",
                                "সম্পূর্ণ অ্যাপের ভাষা ইংরেজি ও বাংলার মধ্যে পরিবর্তন করুন"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonTextSecondary
                        )
                    }
                    Switch(
                        checked = isBn,
                        onCheckedChange = onToggleLanguage,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeonBlack,
                            checkedTrackColor = NeonGreen,
                            uncheckedThumbColor = NeonTextSecondary,
                            uncheckedTrackColor = NeonSurfaceVariant
                        )
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = NeonBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr(isBn, "Auto-Refresh Telemetry", "অটো-রিফ্রেশ টেলিমেট্রি"),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = tr(
                                isBn,
                                "Refresh RAM, Battery & Network every 5s",
                                "প্রতি ৫ সেকেন্ডে RAM, ব্যাটারি ও নেটওয়ার্ক আপডেট করবে"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonTextSecondary
                        )
                    }
                    Switch(
                        checked = uiState.autoRefreshEnabled,
                        onCheckedChange = onToggleAutoRefresh,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeonBlack,
                            checkedTrackColor = NeonGreen,
                            uncheckedThumbColor = NeonTextSecondary,
                            uncheckedTrackColor = NeonSurfaceVariant
                        )
                    )
                }
            }
        }

        item {
            NeonCard(borderColor = NeonGreen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isBn, "DEVELOPER PROFILE", "ডেভেলপার পরিচিতি"),
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                Text(
                    text = "MR SHADOW",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NeonGreen
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tr(
                        isBn,
                        "Android System Tooling, Firmware Finder & Image Checker Developer (@mr_shadow23).",
                        "অ্যান্ড্রয়েড সিস্টেম টুলিং, ফার্মওয়্যার ফাইন্ডার ও ইমেজ চেকার ডেভেলপার (@mr_shadow23)।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonTextPrimary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            openExternalUrl("https://wa.me/message/AXTGUAHKBLIHL1", "WhatsApp")
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WHATSAPP", style = MaterialTheme.typography.labelSmall)
                    }

                    OutlinedButton(
                        onClick = {
                            openExternalUrl("https://t.me/mr_shadow23", "Telegram")
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonCyan)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TELEGRAM", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }
            }
        }

        item {
            NeonCard {
                Text(
                    text = tr(isBn, "BUILD METADATA", "বিল্ড তথ্য"),
                    style = MaterialTheme.typography.titleSmall
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)
                Text(
                    text = "App: Device Info (MR SHADOW) v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonTextPrimary
                )
                Text(
                    text = "Package: ${BuildConfig.APPLICATION_ID}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonTextSecondary
                )
                Text(
                    text = "Architecture: Kotlin + Compose + Material 3 + Image Checker + Root",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonTextSecondary
                )
            }
        }
    }
}
