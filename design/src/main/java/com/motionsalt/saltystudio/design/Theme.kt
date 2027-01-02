package com.motionsalt.saltystudio.design

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Accents taken from the launcher icon. Colours, spacing and type are defined only in this module.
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
fun SaltyTheme(dark: Boolean, content: @Composable () -> Unit) =
    MaterialExpressiveTheme(colorScheme = if (dark) Dark else Light, motionScheme = MotionScheme.expressive(), content = content)

object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

/** The colours screens may draw with (canvas drawing, backgrounds). */
data class Palette(
    val surface: Color, val onSurface: Color, val muted: Color, val outline: Color, val row: Color, val bar: Color,
    val accent: Color, val accentContainer: Color, val onAccentContainer: Color, val highlight: Color, val error: Color,
)

object Salty {
    val colors: Palette
        @Composable get() = MaterialTheme.colorScheme.let {
            Palette(
                it.surface, it.onSurface, it.onSurfaceVariant, it.outline, it.surfaceContainerHigh, it.surfaceContainer,
                it.primary, it.primaryContainer, it.onPrimaryContainer, it.secondary, it.error,
            )
        }

    /** The area around the project canvas is black in every theme so colours are judged fairly. */
    val viewport = Color.Black
}
