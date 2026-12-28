package com.regainfree.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RegainColors {
    val Background = Color(0xFF0B0C0A)
    val TopGlow = Color(0xFF1F2F17)
    val Card = Color(0xFF161815)
    val CardElevated = Color(0xFF21241F)
    val CardGreenTint = Color(0xFF182414)
    val Border = Color(0xFF282C26)
    val Green = Color(0xFF7BC44B)
    val GreenBright = Color(0xFF8CD958)
    val GreenDarkBg = Color(0xFF24361B)
    val Yellow = Color(0xFFFCE34B)
    val YellowDark = Color(0xFFE8C828)
    val Orange = Color(0xFFE67E22)
    val TextPrimary = Color(0xFFF4F5F3)
    val TextSecondary = Color(0xFF8E948B)
    val Red = Color(0xFFEF5350)
}

private val RegainDarkScheme = darkColorScheme(
    primary = RegainColors.Green,
    onPrimary = Color(0xFF0A1405),
    primaryContainer = RegainColors.GreenDarkBg,
    onPrimaryContainer = RegainColors.GreenBright,
    secondary = RegainColors.Yellow,
    onSecondary = Color(0xFF121212),
    background = RegainColors.Background,
    onBackground = RegainColors.TextPrimary,
    surface = RegainColors.Card,
    onSurface = RegainColors.TextPrimary,
    surfaceVariant = RegainColors.CardElevated,
    onSurfaceVariant = RegainColors.TextSecondary,
    outline = RegainColors.Border,
    error = RegainColors.Red
)

@Composable
fun RegainFreeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RegainDarkScheme,
        content = content
    )
}
