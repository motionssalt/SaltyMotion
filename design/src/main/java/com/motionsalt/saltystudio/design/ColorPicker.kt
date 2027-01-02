package com.motionsalt.saltystudio.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The checkerboard that stands for transparency. */
fun DrawScope.checkerboard(cell: Float) {
    drawRect(Color(0xFF9A9A9A))
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else cell
        while (x < size.width) {
            drawRect(Color(0xFF666666), Offset(x, y), Size(minOf(cell, size.width - x), minOf(cell, size.height - y)))
            x += cell * 2
        }
        y += cell
        row++
    }
}

@Composable
fun Swatch(argb: Int, description: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Canvas(
        modifier.size(36.dp).clip(CircleShape)
            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick).semantics { contentDescription = description },
    ) {
        checkerboard(6.dp.toPx())
        drawRect(Color(argb))
    }
}

private val PRESETS = listOf(0xFF000000, 0xFFFFFFFF, 0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5).map { it.toInt() }

/** Presets plus hue, saturation, brightness and (optionally) alpha sliders. Colours are ARGB ints. */
@Composable
fun ColorPicker(argb: Int, onChange: (Int) -> Unit, withAlpha: Boolean = true) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(argb, it) } }
    var h by remember { mutableStateOf(hsv[0]) }
    var s by remember { mutableStateOf(hsv[1]) }
    var v by remember { mutableStateOf(hsv[2]) }
    val alpha = argb ushr 24
    fun emit(a: Int = alpha) = onChange(android.graphics.Color.HSVToColor(a, floatArrayOf(h, s, v)))
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs), modifier = Modifier.testTag("color_picker")) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            for (p in PRESETS) Swatch(p, "Colour %06X".format(p and 0xFFFFFF), p == argb, {
                val c = FloatArray(3).also { android.graphics.Color.colorToHSV(p, it) }
                h = c[0]; s = c[1]; v = c[2]
                onChange(p)
            })
            if (withAlpha) Swatch(0, "Transparent", alpha == 0, { emit(0) }, Modifier.testTag("color_transparent"))
        }
        fun hsvColor(hue: Float, sat: Float, value: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
        SaltyText("Hue", kind = TextKind.TINY, tone = Tone.MUTED)
        GradientSlider(h / 360f, (0..6).map { hsvColor(it * 60f, 1f, 1f) }, { h = it * 360f; emit() }, "Hue")
        SaltyText("Saturation", kind = TextKind.TINY, tone = Tone.MUTED)
        GradientSlider(s, listOf(hsvColor(h, 0f, v), hsvColor(h, 1f, v)), { s = it; emit() }, "Saturation")
        SaltyText("Brightness", kind = TextKind.TINY, tone = Tone.MUTED)
        GradientSlider(v, listOf(Color.Black, hsvColor(h, s, 1f)), { v = it; emit() }, "Brightness")
        if (withAlpha) {
            SaltyText("Opacity ${alpha * 100 / 255}%", kind = TextKind.TINY, tone = Tone.MUTED)
            GradientSlider(alpha / 255f, listOf(hsvColor(h, s, v).copy(alpha = 0f), hsvColor(h, s, v)), { emit((it * 255).toInt()) }, "Opacity", checker = true)
        }
    }
}
