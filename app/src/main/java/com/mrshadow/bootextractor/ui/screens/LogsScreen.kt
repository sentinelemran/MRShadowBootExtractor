package com.mrshadow.bootextractor.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.mrshadow.bootextractor.model.LogLevel
import com.mrshadow.bootextractor.model.MainUiState
import com.mrshadow.bootextractor.ui.theme.NeonAmber
import com.mrshadow.bootextractor.ui.theme.NeonBlack
import com.mrshadow.bootextractor.ui.theme.NeonBorder
import com.mrshadow.bootextractor.ui.theme.NeonCard
import com.mrshadow.bootextractor.ui.theme.NeonCyan
import com.mrshadow.bootextractor.ui.theme.NeonGreen
import com.mrshadow.bootextractor.ui.theme.NeonPurple
import com.mrshadow.bootextractor.ui.theme.NeonRed
import com.mrshadow.bootextractor.ui.theme.NeonSurface
import com.mrshadow.bootextractor.ui.theme.NeonTextPrimary
import com.mrshadow.bootextractor.ui.theme.NeonTextSecondary
import com.mrshadow.bootextractor.util.tr

@Composable
fun LogsScreen(
    uiState: MainUiState,
    onClearLogs: () -> Unit,
    onGetLogsText: () -> String,
    onAddLog: (LogLevel, String) -> Unit
) {
    val context = LocalContext.current
    val isBn = uiState.isBangla
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.logs.size) {
        if (uiState.logs.isNotEmpty()) {
            listState.animateScrollToItem(uiState.logs.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        NeonCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(
                        isBn,
                        "// LIVE LOG CONSOLE (${uiState.logs.size})",
                        "// লাইভ লগ কনসোল (${uiState.logs.size})"
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("MR SHADOW Logs", onGetLogsText()))
                        Toast.makeText(
                            context,
                            tr(isBn, "Logs copied to clipboard!", "লগ ক্লিপবোর্ডে কপি হয়েছে!"),
                            Toast.LENGTH_SHORT
                        ).show()
                        onAddLog(LogLevel.INFO, "Terminal logs copied.")
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = NeonBlack)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(isBn, "COPY LOGS", "লগ কপি"), style = MaterialTheme.typography.labelSmall)
                }

                OutlinedButton(
                    onClick = onClearLogs,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NeonRed)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = NeonRed, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(isBn, "CLEAR", "মুছুন"), style = MaterialTheme.typography.labelSmall, color = NeonRed)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, NeonBorder, RoundedCornerShape(10.dp))
                .background(NeonSurface, RoundedCornerShape(10.dp)),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(uiState.logs, key = { it.id }) { entry ->
                val levelColor = when (entry.level) {
                    LogLevel.INFO -> NeonCyan
                    LogLevel.SUCCESS -> NeonGreen
                    LogLevel.WARN -> NeonAmber
                    LogLevel.ERROR -> NeonRed
                    LogLevel.CMD -> NeonPurple
                }
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = NeonTextSecondary)) {
                            append("[${entry.timestamp}] ")
                        }
                        withStyle(SpanStyle(color = levelColor, fontWeight = FontWeight.Bold)) {
                            append("[${entry.level.name}] ")
                        }
                        withStyle(SpanStyle(color = NeonTextPrimary)) {
                            append(entry.message)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
