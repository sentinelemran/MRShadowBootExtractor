package com.mrshadow.bootextractor.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val NeonBlack = Color(0xFF000000)
val NeonSurface = Color(0xFF0D1117)
val NeonSurfaceVariant = Color(0xFF161B22)
val NeonGreen = Color(0xFF39FF14)
val NeonGreenDim = Color(0xFF1A7A0A)
val NeonBorder = Color(0x6639FF14)
val NeonTextPrimary = Color(0xFFE6EDF3)
val NeonTextSecondary = Color(0xFF8B949E)
val NeonRed = Color(0xFFFF3B5C)
val NeonAmber = Color(0xFFFFB800)
val NeonCyan = Color(0xFF00E5FF)
val NeonPurple = Color(0xFFD2A8FF)

private val NeonHackerColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = NeonBlack,
    primaryContainer = NeonGreenDim,
    onPrimaryContainer = NeonGreen,
    secondary = NeonCyan,
    onSecondary = NeonBlack,
    background = NeonBlack,
    onBackground = NeonTextPrimary,
    surface = NeonSurface,
    onSurface = NeonTextPrimary,
    surfaceVariant = NeonSurfaceVariant,
    onSurfaceVariant = NeonTextSecondary,
    error = NeonRed,
    onError = NeonBlack,
    outline = NeonBorder
)

val HackerTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 0.8.sp,
        color = NeonGreen
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        letterSpacing = 0.5.sp,
        color = NeonTextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.4.sp,
        color = NeonGreen
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = NeonTextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = NeonTextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun MrShadowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeonHackerColorScheme,
        typography = HackerTypography,
        content = content
    )
}

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    borderColor: Color = NeonBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = NeonSurface),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}
