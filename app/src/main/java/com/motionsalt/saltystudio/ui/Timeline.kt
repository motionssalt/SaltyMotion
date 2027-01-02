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

/** Fixed centre playhead: drag to scrub, pinch to zoom, tap a clip to select it. */
@Composable
fun Timeline(
    doc: ProjectDoc, position: Double, selected: String?,
    onScrubStart: () -> Unit, onScrub: (Double) -> Unit, onScrubEnd: () -> Unit, onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pxPerSecond by remember { mutableFloatStateOf(0f) }
    val now by rememberUpdatedState(position)
    val current by rememberUpdatedState(doc)
    val measurer = rememberTextMeasurer()
    val colors = Salty.colors
    val videoRows = doc.tracks.filter { it.type == "video" }.asReversed()
    // Placeholder rows for tracks that later prompts will wire up.
    val rows: List<Pair<String, String?>> = videoRows.map { "Video" to it.id } + listOf("Text" to null) +
        (doc.tracks.filter { it.type == "audio" }.map { "Audio" to it.id }.ifEmpty { listOf("Audio" to null) })

    Canvas(
        modifier.testTag("timeline").semantics { contentDescription = "Timeline" }.pointerInput(Unit) {
            if (pxPerSecond == 0f) pxPerSecond = 60.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var travelled = 0f
                var scrubbing = false
                var zoomed = false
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
                    if (!scrubbing && !zoomed && travelled > viewConfiguration.touchSlop) {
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
                else if (!zoomed) {
                    val t = now + (down.position.x - size.width / 2) / pxPerSecond
                    val row = ((down.position.y - RULER.dp.toPx()) / ROW.dp.toPx()).toInt()
                    val tracks = current.tracks.filter { it.type == "video" }.asReversed()
                    onSelect(tracks.getOrNull(row)?.clips?.firstOrNull { t >= it.start && t < it.end }?.id)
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
        rows.forEachIndexed { i, (label, trackId) ->
            val top = ruler + i * row
            drawRoundRect(colors.row, Offset(0f, top + 2.dp.toPx()), Size(size.width, row - 4.dp.toPx()), CornerRadius(6.dp.toPx()))
            val clips = doc.tracks.firstOrNull { it.id == trackId }?.clips.orEmpty()
            if (clips.isEmpty()) {
                drawText(measurer, "$label track", Offset(8.dp.toPx(), top + row / 2 - 7.dp.toPx()), TextStyle(color = colors.outline, fontSize = 11.sp))
            }
            for (c in clips) {
                val left = x(c.start)
                val right = x(c.end)
                if (right < 0 || left > size.width) continue
                val origin = Offset(left + 1f, top + 2.dp.toPx())
                val area = Size(maxOf(2f, right - left - 2f), row - 4.dp.toPx())
                drawRoundRect(colors.accentContainer, origin, area, CornerRadius(8.dp.toPx()))
                if (c.id == selected) drawRoundRect(colors.highlight, origin, area, CornerRadius(8.dp.toPx()), style = Stroke(2.5.dp.toPx()))
                clipRect(left + 6.dp.toPx(), top, maxOf(left + 6.dp.toPx(), right - 4.dp.toPx()), top + row) {
                    drawText(
                        measurer, doc.media(c.mediaId)?.name.orEmpty(), Offset(maxOf(left, 0f) + 8.dp.toPx(), top + row / 2 - 7.dp.toPx()),
                        TextStyle(color = colors.onAccentContainer, fontSize = 11.sp), maxLines = 1,
                    )
                }
            }
        }
        drawLine(here ?: colors.onSurface, Offset(centre, 0f), Offset(centre, size.height), 2.dp.toPx())
        drawCircle(here ?: colors.onSurface, 4.dp.toPx(), Offset(centre, 4.dp.toPx()))
    }
}

private const val RULER = 20
private const val ROW = 44
