package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.motionsalt.saltystudio.data.ThemeChoice

// Accents taken from the launcher icon.
private val Dark = darkColorScheme(
    primary = Color(0xFF52F0B0), onPrimary = Color(0xFF00382A), primaryContainer = Color(0xFF00513D), onPrimaryContainer = Color(0xFF8CF8CB),
    secondary = Color(0xFFB7F257), onSecondary = Color(0xFF223600), secondaryContainer = Color(0xFF344F00), onSecondaryContainer = Color(0xFFD2FF87),
    background = Color(0xFF101218), surface = Color(0xFF101218), surfaceContainerLow = Color(0xFF171A22),
    surfaceContainer = Color(0xFF1B1F29), surfaceContainerHigh = Color(0xFF252A36), surfaceContainerHighest = Color(0xFF303644),
)
private val Light = lightColorScheme(
    primary = Color(0xFF006C51), onPrimary = Color.White, primaryContainer = Color(0xFF8CF8CB), onPrimaryContainer = Color(0xFF002117),
    secondary = Color(0xFF466800), secondaryContainer = Color(0xFFC6F77B), onSecondaryContainer = Color(0xFF131F00),
)

@Composable
fun isDark(choice: ThemeChoice) = when (choice) {
    ThemeChoice.DARK -> true
    ThemeChoice.LIGHT -> false
    ThemeChoice.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun SaltyTheme(dark: Boolean, content: @Composable () -> Unit) =
    MaterialExpressiveTheme(colorScheme = if (dark) Dark else Light, motionScheme = MotionScheme.expressive(), content = content)

@Composable
fun SymbolButton(icon: Int, description: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = modifier, enabled = enabled) { Icon(painterResource(icon), description) }
}

fun timecode(seconds: Double, tenths: Boolean = true): String {
    val total = (seconds * 10).toLong()
    val m = total / 600
    val s = total / 10 % 60
    return if (tenths) "%d:%02d.%d".format(m, s, total % 10) else "%d:%02d".format(m, s)
}
