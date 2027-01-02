package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import com.motionsalt.saltystudio.design.Salty
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionsalt.saltystudio.model.ProjectDoc
import com.motionsalt.saltystudio.model.markerAt
import kotlin.math.abs
import kotlin.math.ceil

/**
 * One row per layer, top layer first. Fixed centre playhead: drag sideways to scrub, up or down to scroll the
 * layers, pinch to zoom, tap a clip to select it, tap a row's left pill to show or hide the layer.
 */
@Composable
fun Timeline(
    doc: ProjectDoc, position: Double, selected: String?,
    onScrubStart: () -> Unit, onScrub: (Double) -> Unit, onScrubEnd: () -> Unit, onSelect: (String?) -> Unit,
    onToggleVisible: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pxPerSecond by remember { mutableFloatStateOf(0f) }
    var scroll by remember { mutableFloatStateOf(0f) }
    val toggle by rememberUpdatedState(onToggleVisible)
    val now by rememberUpdatedState(position)
    val current by rememberUpdatedState(doc)
    val measurer = rememberTextMeasurer()
    val colors = Salty.colors
    val rows = doc.layers.asReversed()

    Canvas(
        modifier.testTag("timeline").semantics { contentDescription = "Timeline" }.pointerInput(Unit) {
            if (pxPerSecond == 0f) pxPerSecond = 60.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var travelled = 0f
                var scrubbing = false
                var zoomed = false
                var scrolling = false
                var travelledY = 0f
                fun maxScroll() = maxOf(0f, current.layers.size * ROW.dp.toPx() - (size.height - RULER.dp.toPx()))
                var time = now
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    if (event.changes.none { it.pressed }) break
                    val zoom = event.calculateZoom()
                    if (zoom != 1f) {
                        pxPerSecond = (pxPerSecond * zoom).coerceIn(4.dp.toPx(), 600.dp.toPx())
                        zoomed = true
                    }
                    val pan = event.calculatePan().x
                    travelled += abs(pan)
                    val panY = event.calculatePan().y
                    travelledY += abs(panY)
                    if (!scrubbing && !scrolling && !zoomed && travelledY > viewConfiguration.touchSlop && travelledY > travelled) {
                        scrolling = true
                    }
                    if (scrolling) scroll = (scroll - panY).coerceIn(0f, maxScroll())
                    if (!scrubbing && !scrolling && !zoomed && travelled > viewConfiguration.touchSlop) {
                        scrubbing = true
                        time = now
                        onScrubStart()
                    }
                    if (scrubbing) {
                        time = (time - pan / pxPerSecond).coerceIn(0.0, current.duration)
                        onScrub(time)
                    }
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
                if (scrubbing) onScrubEnd()
                else if (!zoomed && !scrolling) {
                    val y = down.position.y - RULER.dp.toPx()
                    if (y < 0) return@awaitEachGesture
                    val layer = current.layers.asReversed().getOrNull(((y + scroll.coerceAtMost(maxScroll())) / ROW.dp.toPx()).toInt())
                    if (layer != null && down.position.x < PILL.dp.toPx()) toggle(layer.id)
                    else {
                        val t = now + (down.position.x - size.width / 2) / pxPerSecond
                        onSelect(layer?.takeIf { t >= it.start && t < it.end }?.id)
                    }
                }
            }
        },
    ) {
        val pps = if (pxPerSecond == 0f) 60.dp.toPx() else pxPerSecond
        val centre = size.width / 2
        fun x(t: Double) = (centre + (t - position) * pps).toFloat()
        val ruler = RULER.dp.toPx()
        val row = ROW.dp.toPx()
        // Ruler: a step that keeps labels apart at any zoom.
        val step = listOf(0.5, 1.0, 2.0, 5.0, 10.0, 30.0, 60.0, 300.0).firstOrNull { it * pps >= 56.dp.toPx() } ?: 600.0
        var t = ceil(maxOf(0.0, position - centre / pps) / step) * step
        while (x(t) < size.width) {
            drawLine(colors.outline, Offset(x(t), ruler - 6.dp.toPx()), Offset(x(t), ruler), 1.dp.toPx())
            val label = if (step < 1) timecode(t) else timecode(t, false)
            drawText(measurer, label, Offset(x(t) + 3.dp.toPx(), 2.dp.toPx()), TextStyle(color = colors.muted, fontSize = 10.sp))
            t += step
        }
        for (m in doc.markers) {
            val mx = x(m.time)
            if (mx < 0 || mx > size.width) continue
            drawRect(Color(m.color), Offset(mx - 3.dp.toPx(), ruler - 9.dp.toPx()), Size(6.dp.toPx(), 9.dp.toPx()))
        }
        val here = markerAt(doc.markers, position, doc.fps)?.let { Color(it.color) }
        val offset = scroll.coerceIn(0f, maxOf(0f, rows.size * row - (size.height - ruler)))
        if (rows.isEmpty()) {
            drawText(measurer, "Add media to create a layer", Offset(8.dp.toPx(), ruler + 12.dp.toPx()), TextStyle(color = colors.muted, fontSize = 12.sp))
        }
        clipRect(0f, ruler, size.width, size.height) {
            rows.forEachIndexed { i, c ->
                val top = ruler + i * row - offset
                if (top + row < ruler || top > size.height) return@forEachIndexed
                val alpha = if (c.hidden) 0.4f else 1f
                val left = x(c.start)
                val right = x(c.end)
                if (right >= 0 && left <= size.width) {
                    val origin = Offset(left + 1f, top + 2.dp.toPx())
                    val area = Size(maxOf(2f, right - left - 2f), row - 4.dp.toPx())
                    drawRoundRect(colors.accentContainer, origin, area, CornerRadius(8.dp.toPx()), alpha = alpha)
                    if (c.id == selected) drawRoundRect(colors.highlight, origin, area, CornerRadius(8.dp.toPx()), style = Stroke(2.5.dp.toPx()))
                    val textLeft = maxOf(left, PILL.dp.toPx()) + 8.dp.toPx()
                    if (right - textLeft > 8.dp.toPx()) clipRect(textLeft, top, right - 4.dp.toPx(), top + row) {
                        drawText(
                            measurer, c.name.ifEmpty { doc.media(c.mediaId)?.name ?: c.kind }, Offset(textLeft, top + row / 2 - 7.dp.toPx()),
                            TextStyle(color = colors.onAccentContainer, fontSize = 11.sp), maxLines = 1,
                        )
                    }
                }
                // The pill: an eye (struck through when hidden) and the kind of content.
                drawRoundRect(colors.row, Offset(2.dp.toPx(), top + 4.dp.toPx()), Size((PILL - 4).dp.toPx(), row - 8.dp.toPx()), CornerRadius(row / 2))
                val eye = Offset(17.dp.toPx(), top + row / 2)
                drawOval(colors.onSurface, Offset(eye.x - 8.dp.toPx(), eye.y - 5.dp.toPx()), Size(16.dp.toPx(), 10.dp.toPx()), alpha, Stroke(1.5.dp.toPx()))
                drawCircle(colors.onSurface, 2.5.dp.toPx(), eye, alpha)
                if (c.hidden) drawLine(colors.onSurface, eye + Offset(-8.dp.toPx(), 7.dp.toPx()), eye + Offset(8.dp.toPx(), -7.dp.toPx()), 2.dp.toPx())
                val kind = when (c.kind) { "audio" -> "A"; "text" -> "T"; "image" -> "I"; else -> "V" }
                drawText(measurer, kind, Offset(32.dp.toPx(), top + row / 2 - 7.dp.toPx()), TextStyle(color = colors.muted, fontSize = 11.sp))
            }
        }
        drawLine(here ?: colors.onSurface, Offset(centre, 0f), Offset(centre, size.height), 2.dp.toPx())
        drawCircle(here ?: colors.onSurface, 4.dp.toPx(), Offset(centre, 4.dp.toPx()))
    }
}

private const val RULER = 20
private const val ROW = 44
private const val PILL = 48
