package com.motionsalt.saltystudio.design

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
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

private fun scheme(seed: Int, dark: Boolean): ColorScheme {
    val r = seedRoles(seed, dark)
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = Color(r.primary), onPrimary = Color(r.onPrimary), primaryContainer = Color(r.primaryContainer), onPrimaryContainer = Color(r.onPrimaryContainer),
        secondary = Color(r.secondary), onSecondary = Color(r.onSecondary), secondaryContainer = Color(r.secondaryContainer), onSecondaryContainer = Color(r.onSecondaryContainer),
        tertiary = Color(r.tertiary), onTertiary = Color(r.onTertiary),
        background = Color(r.surface), onBackground = Color(r.onSurface), surface = Color(r.surface), onSurface = Color(r.onSurface),
        onSurfaceVariant = Color(r.onSurfaceVariant), outline = Color(r.outline),
        surfaceContainerLow = Color(r.containerLow), surfaceContainer = Color(r.container),
        surfaceContainerHigh = Color(r.containerHigh), surfaceContainerHighest = Color(r.containerHighest),
        error = Color(r.error), onError = Color(r.onError), errorContainer = Color(r.errorContainer), onErrorContainer = Color(r.onErrorContainer),
    )
}

/** Monet (Android 12+) wins over the seed colour; with neither, the app's own palette is used. */
@Composable
fun SaltyTheme(dark: Boolean, seed: Int? = null, monet: Boolean = false, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = when {
        monet && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        seed != null -> remember(seed, dark) { scheme(seed, dark) }
        else -> if (dark) Dark else Light
    }
    MaterialExpressiveTheme(colorScheme = colors, motionScheme = MotionScheme.expressive(), content = content)
}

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
