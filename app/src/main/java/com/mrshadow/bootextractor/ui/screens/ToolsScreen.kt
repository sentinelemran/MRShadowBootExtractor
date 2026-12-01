package com.mrshadow.bootextractor.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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

@Composable
fun ToolsScreen(
    uiState: MainUiState,
    onAddLog: (LogLevel, String) -> Unit
) {
    val context = LocalContext.current
    val isBn = uiState.isBangla

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = tr(
                    isBn,
                    "// ESSENTIAL TOOL REPOSITORY",
                    "// প্রয়োজনীয় টুল রিপোজিটরি"
                ),
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    isBn,
                    "Loaded dynamically from assets/apps.json",
                    "assets/apps.json থেকে লোডকৃত অফিশিয়াল টুল তালিকা"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = NeonTextSecondary
            )
        }

        items(uiState.tools, key = { it.id }) { tool ->
            NeonCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tool.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonGreen
                        )
                    }
                    Box(
                        modifier = Modifier
                            .border(1.dp, NeonCyan, RoundedCornerShape(4.dp))
                            .background(NeonSurfaceVariant, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tool.version,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${tr(isBn, tool.categoryEn, tool.categoryBn)} • ${tool.developer}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NeonBorder)

                Text(
                    text = tr(isBn, tool.descriptionEn, tool.descriptionBn),
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonTextPrimary
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tool.downloadUrl))
                            context.startActivity(intent)
                            onAddLog(LogLevel.INFO, "Opened download link for ${tool.name}: ${tool.downloadUrl}")
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                tr(isBn, "No browser found!", "কোনো ব্রাউজার পাওয়া যায়নি!"),
                                Toast.LENGTH_SHORT
                            ).show()
                            onAddLog(LogLevel.ERROR, "Failed to open URL: ${e.message}")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(isBn, "DOWNLOAD ${tool.name.uppercase()}", "${tool.name} ডাউনলোড করুন"),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
