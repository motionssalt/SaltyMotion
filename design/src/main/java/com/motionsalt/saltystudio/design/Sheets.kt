package com.motionsalt.saltystudio.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp

/** A slider whose track shows what it chooses; [checker] puts transparency under the track. */
@Composable
fun GradientSlider(value: Float, colors: List<Color>, onChange: (Float) -> Unit, description: String, modifier: Modifier = Modifier, checker: Boolean = false) {
    val change by rememberUpdatedState(onChange)
    val ring = MaterialTheme.colorScheme.onSurface
    Canvas(
        modifier.fillMaxWidth().height(32.dp).semantics {
            contentDescription = description
            progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
            setProgress { change(it.coerceIn(0f, 1f)); true }
        }.pointerInput(Unit) {
            awaitEachGesture {
                val inset = size.height / 2f
                fun at(x: Float) = change(((x - inset) / (size.width - 2 * inset)).coerceIn(0f, 1f))
                var c = awaitFirstDown()
                at(c.position.x)
                c.consume()
                while (true) {
                    c = awaitPointerEvent().changes.firstOrNull() ?: break
                    if (!c.pressed) break
                    at(c.position.x)
                    c.consume()
                }
            }
        },
    ) {
        val thumb = size.height / 2
        val top = size.height * 0.25f
        val area = Size(size.width - 2 * thumb, size.height * 0.5f)
        if (checker) {
            val cell = area.height / 2
            var x = thumb
            var i = 0
            while (x < thumb + area.width) {
                val w = minOf(cell, thumb + area.width - x)
                drawRect(Color(if (i % 2 == 0) 0xFF9A9A9A else 0xFF666666), Offset(x, top), Size(w, cell))
                drawRect(Color(if (i % 2 == 0) 0xFF666666 else 0xFF9A9A9A), Offset(x, top + cell), Size(w, cell))
                x += cell
                i++
            }
        }
        drawRect(Brush.horizontalGradient(colors, thumb, thumb + area.width), Offset(thumb, top), area)
        val centre = Offset(thumb + value.coerceIn(0f, 1f) * area.width, size.height / 2)
        drawCircle(Color.White, thumb * 0.7f, centre)
        drawCircle(ring, thumb * 0.7f, centre, style = Stroke(2.dp.toPx()))
    }
}

data class Option(val label: String, val tag: String, val argb: Int? = null)

/** A labelled field that opens a list; [argb] shows a colour swatch beside an option. */
@Composable
fun SaltyDropdown(label: String, value: Option, options: List<Option>, onSelect: (Int) -> Unit, tag: String, note: String? = null) {
    var open by remember { mutableStateOf(false) }
    Column {
        SaltyText(label, kind = TextKind.LABEL)
        Box {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    .clickable { open = true }.testTag(tag).padding(Space.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                value.argb?.let { Chip(it) }
                SaltyText(value.label, Modifier.weight(1f))
                SaltyText("\u25BE")
            }
            DropdownMenu(open, { open = false }) {
                options.forEachIndexed { i, o ->
                    DropdownMenuItem(
                        text = { Text(o.label) }, onClick = { open = false; onSelect(i) }, modifier = Modifier.testTag(o.tag),
                        leadingIcon = o.argb?.let { argb -> { Chip(argb) } },
                    )
                }
            }
        }
        if (note != null) SaltyText(note, Modifier.testTag("${tag}_note"), TextKind.SMALL, Tone.MUTED)
    }
}

@Composable
private fun Chip(argb: Int) {
    Canvas(Modifier.padding(end = Space.s).size(20.dp).clip(RoundedCornerShape(4.dp))) {
        checkerboard(5.dp.toPx())
        drawRect(Color(argb))
    }
}

/** A tile that draws its shape; a null [ratio] is the custom size tile and draws a pencil. */
data class AspectTile(val label: String, val ratio: Float?, val tag: String)

@Composable
fun AspectTiles(tiles: List<AspectTile>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        tiles.forEachIndexed { i, t ->
            val color = if (i == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).border(if (i == selected) 2.dp else 1.dp, color, RoundedCornerShape(10.dp))
                    .clickable { onSelect(i) }.testTag(t.tag).padding(vertical = Space.s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.size(28.dp)) {
                    val r = t.ratio
                    if (r == null) {
                        drawLine(color, Offset(size.width * 0.2f, size.height * 0.8f), Offset(size.width * 0.8f, size.height * 0.2f), 5.dp.toPx())
                        drawLine(color, Offset(size.width * 0.1f, size.height * 0.9f), Offset(size.width * 0.2f, size.height * 0.8f), 2.dp.toPx())
                    } else {
                        val w = if (r >= 1) size.width else size.height * r
                        val h = if (r >= 1) size.width / r else size.height
                        drawRect(color, Offset((size.width - w) / 2, (size.height - h) / 2), Size(w, h), style = Stroke(2.dp.toPx()))
                    }
                }
                SaltyText(t.label, kind = TextKind.TINY)
            }
        }
    }
}
