package com.motionsalt.saltystudio.ui
import com.motionsalt.saltystudio.media.Thumbnails
import com.motionsalt.saltystudio.media.Waveforms
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.floor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalContext
import com.motionsalt.saltystudio.model.frameTimecode
import com.motionsalt.saltystudio.model.MARKER_COLORS
import com.motionsalt.saltystudio.design.MenuEntry
import com.motionsalt.saltystudio.design.SaltyMenu
import com.motionsalt.saltystudio.design.TimeTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box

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
 * One flat list of layers, top layer first, with a fixed centre playhead. Drag sideways to scrub, up or down to
 * scroll, pinch to zoom, tap a clip to select it. The left pill shows or hides a layer; holding it selects, and
 * dragging after the hold selects a range. Holding the handle on the right, or the empty part of a row, and
 * dragging reorders. The time tag toggles a marker; holding it picks the marker colour.
 */
@Composable
fun Timeline(
    doc: ProjectDoc, position: Double, selection: Set<String>,
    onScrubStart: () -> Unit, onScrub: (Double) -> Unit, onScrubEnd: () -> Unit, onSelect: (Set<String>) -> Unit,
    onToggleVisible: (String) -> Unit, onMove: (String, Int) -> Unit, onMoveEnd: () -> Unit,
    onToggleMarker: () -> Unit, onMarkerColor: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pxPerSecond by remember { mutableFloatStateOf(0f) }
    var scroll by remember { mutableFloatStateOf(0f) }
    var lifted by remember { mutableStateOf<String?>(null) }
    var fingerY by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableIntStateOf(0) }
    var colorMenu by remember { mutableStateOf(false) }
    val toggle by rememberUpdatedState(onToggleVisible)
    val select by rememberUpdatedState(onSelect)
    val move by rememberUpdatedState(onMove)
    val moveEnd by rememberUpdatedState(onMoveEnd)
    val chosen by rememberUpdatedState(selection)
    val now by rememberUpdatedState(position)
    val current by rememberUpdatedState(doc)
    val measurer = rememberTextMeasurer()
    val colors = Salty.colors
    val rows = doc.layers.asReversed()
    val density = LocalDensity.current
    val ruler = with(density) { RULER.dp.toPx() }
    val row by rememberUpdatedState(with(density) { doc.rowHeight.dp.toPx() })
    fun maxScroll() = maxOf(0f, current.layers.size * row - (height - ruler))
    fun rowAt(y: Float) = floor((y - ruler + scroll.coerceIn(0f, maxScroll())) / row).toInt()

    // While a layer is held near the top or bottom edge, the list scrolls and the layer keeps following.
    LaunchedEffect(lifted) {
        val id = lifted ?: return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val zone = row * 0.75f
            val speed = when {
                fingerY < ruler + zone -> -(ruler + zone - fingerY) / zone
                fingerY > height - zone -> (fingerY - (height - zone)) / zone
                else -> 0f
            }
            if (speed != 0f) {
                scroll = (scroll + speed.coerceIn(-1f, 1f) * row / 8f).coerceIn(0f, maxScroll())
                move(id, rowAt(fingerY).coerceIn(0, maxOf(0, current.layers.lastIndex)))
            }
        }
    }

    val context = LocalContext.current
    var thumbnails by remember { mutableIntStateOf(0) }  // bumps when a frame arrives, to redraw
    val sources = doc.layers.filter { it.kind == "video" }.mapNotNull { c -> doc.media(c.mediaId)?.uri?.takeIf { it.isNotEmpty() }?.let { Triple(it, c.inPoint, c.outPoint) } }
    LaunchedEffect(sources) {
        for ((uri, from, to) in sources) {
            val indices = ((from / Thumbnails.STEP).toInt()..(to / Thumbnails.STEP).toInt()).toList().take(120)
            Thumbnails.load(context, uri, indices) { thumbnails++ }
        }
    }

    val sounds = doc.layers.filter { it.kind == "audio" }.mapNotNull { doc.media(it.mediaId)?.uri?.takeIf { u -> u.isNotEmpty() } }.distinct()
    LaunchedEffect(sounds) { for (uri in sounds) { Waveforms.load(context, uri); thumbnails++ } }

    val here = markerAt(doc.markers, position, doc.fps)?.let { Color(it.color) }
    Box(modifier.onSizeChanged { height = it.height }) {
        Canvas(
            Modifier.fillMaxSize().testTag("timeline").semantics { contentDescription = "Timeline" }.pointerInput(Unit) {
                if (pxPerSecond == 0f) pxPerSecond = 60.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = down.position
                    val first = rowAt(start.y)
                    val layer = if (start.y >= ruler) current.layers.asReversed().getOrNull(first) else null
                    val tapTime = now + (start.x - size.width / 2) / pxPerSecond
                    val onPill = layer != null && start.x < PILL.dp.toPx()
                    val onHandle = layer != null && start.x > size.width - HANDLE.dp.toPx()
                    val onClip = layer != null && !onPill && !onHandle && tapTime >= layer.start && tapTime < layer.end
                    // A hold is a press that stays put with one finger for the long-press time.
                    var lastX = start.x
                    val held = layer != null && !onClip && withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val c = event.changes.first()
                            lastX = c.position.x
                            if (!c.pressed || event.changes.size > 1 || (c.position - start).getDistance() > viewConfiguration.touchSlop) break
                        }
                    } == null
                    if (held && layer != null) {
                        if (onPill) {
                            val base = chosen
                            select(base + layer.id)
                            while (true) {
                                val c = awaitPointerEvent().changes.first()
                                if (!c.pressed) break
                                val ids = current.layers.asReversed().map { it.id }
                                val last = rowAt(c.position.y).coerceIn(0, ids.lastIndex)
                                select(base + ids.subList(minOf(first, last), maxOf(first, last) + 1))
                                c.consume()
                            }
                        } else {
                            fingerY = start.y
                            lifted = layer.id
                            while (true) {
                                val c = awaitPointerEvent().changes.first()
                                if (!c.pressed) break
                                fingerY = c.position.y
                                move(layer.id, rowAt(fingerY).coerceIn(0, maxOf(0, current.layers.lastIndex)))
                                c.consume()
                            }
                            lifted = null
                            moveEnd()
                        }
                        return@awaitEachGesture
                    }
                    var travelled = 0f
                    var travelledY = 0f
                    var scrubbing = false
                    var zoomed = false
                    var scrolling = false
                    var time = now
                    var moved = abs(lastX - start.x) > viewConfiguration.touchSlop
                    // The finger may already be up if the hold wait saw the release.
                    var pressed = currentEvent.changes.any { it.pressed }
                    while (pressed) {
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
                        if (!scrubbing && !scrolling && !zoomed && travelledY > viewConfiguration.touchSlop && travelledY > travelled) scrolling = true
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
                    else if (!zoomed && !scrolling && !moved && start.y >= ruler) {
                        when {
                            onPill -> toggle(layer!!.id)
                            onClip -> select(setOf(layer!!.id))
                            else -> select(emptySet())
                        }
                    }
                }
            },
        ) {
        val pps = if (pxPerSecond == 0f) 60.dp.toPx() else pxPerSecond
        val centre = size.width / 2
        fun x(t: Double) = (centre + (t - position) * pps).toFloat()
        // Ruler: a step that keeps labels apart at any zoom.
        val step = listOf(0.5, 1.0, 2.0, 5.0, 10.0, 30.0, 60.0, 300.0).firstOrNull { it * pps >= 56.dp.toPx() } ?: 600.0
        var t = ceil(maxOf(0.0, position - centre / pps) / step) * step
        while (x(t) < size.width) {
            drawLine(colors.outline, Offset(x(t), ruler - 6.dp.toPx()), Offset(x(t), ruler), 1.dp.toPx())
            val label = if (step < 1) timecode(t) else timecode(t, false)
            drawText(measurer, label, Offset(x(t) + 3.dp.toPx(), ruler - 18.dp.toPx()), TextStyle(color = colors.muted, fontSize = 10.sp))
            t += step
        }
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
                    drawRoundRect(c.color?.let { Color(it) } ?: colors.accentContainer, origin, area, CornerRadius(8.dp.toPx()), alpha = alpha)
                    val uri = doc.media(c.mediaId)?.uri.orEmpty()
                    if (c.kind == "video" && uri.isNotEmpty() && thumbnails >= 0) {
                        val tile = row - 4.dp.toPx()
                        clipRect(maxOf(origin.x, 0f), origin.y, minOf(origin.x + area.width, size.width), origin.y + area.height) {
                            var tx = origin.x + maxOf(0f, floor(-origin.x / tile)) * tile
                            while (tx < minOf(origin.x + area.width, size.width)) {
                                val source = c.inPoint + (tx - origin.x) / pps * c.speed
                                Thumbnails.get(uri, (source / Thumbnails.STEP).toInt())?.let { bitmap ->
                                    val side = minOf(bitmap.width, bitmap.height)
                                    drawImage(
                                        bitmap.asImageBitmap(), IntOffset((bitmap.width - side) / 2, (bitmap.height - side) / 2), IntSize(side, side),
                                        IntOffset(tx.toInt(), origin.y.toInt()), IntSize(tile.toInt(), tile.toInt()), alpha = alpha * 0.75f,
                                    )
                                }
                                tx += tile
                            }
                        }
                    }
                    if (c.kind == "audio" && thumbnails >= 0) Waveforms.get(uri)?.let { peaks ->
                        val step = 3.dp.toPx()
                        var wx = maxOf(origin.x, 0f)
                        val end = minOf(origin.x + area.width, size.width)
                        while (wx < end) {
                            val from = c.inPoint + (wx - left) / pps * c.speed
                            val half = Waveforms.peakBetween(peaks, from, from + step / pps * c.speed) * area.height / 2
                            val mid = origin.y + area.height / 2
                            drawLine(colors.onAccentContainer, Offset(wx, mid - maxOf(half, 1f)), Offset(wx, mid + maxOf(half, 1f)), 2.dp.toPx(), alpha = alpha * 0.7f)
                            wx += step
                        }
                    }
                    if (c.id in selection) drawRoundRect(colors.highlight, origin, area, CornerRadius(8.dp.toPx()), style = Stroke(2.5.dp.toPx()))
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
                if (c.locked) {
                    val at = Offset(36.dp.toPx(), top + 8.dp.toPx())
                    drawCircle(colors.highlight, 3.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
                    drawRect(colors.highlight, at + Offset(-4.dp.toPx(), 1.dp.toPx()), Size(8.dp.toPx(), 6.dp.toPx()))
                }
                val kind = when (c.kind) { "audio" -> "A"; "text" -> "T"; "image" -> "I"; else -> "V" }
                drawText(measurer, kind, Offset(32.dp.toPx(), top + row / 2 - 7.dp.toPx()), TextStyle(color = colors.muted, fontSize = 11.sp))
                if (c.id == lifted) drawRect(colors.highlight, Offset(0f, top), Size(size.width, row), alpha = 0.18f)
                val hx = size.width - HANDLE.dp.toPx()
                drawRoundRect(colors.row, Offset(hx + 2.dp.toPx(), top + 4.dp.toPx()), Size((HANDLE - 4).dp.toPx(), row - 8.dp.toPx()), CornerRadius(8.dp.toPx()))
                for (k in -1..1) {
                    val y = top + row / 2 + k * 5.dp.toPx()
                    drawLine(colors.onSurface, Offset(hx + 11.dp.toPx(), y), Offset(size.width - 11.dp.toPx(), y), 2.dp.toPx())
                }
            }
        }
        for (m in doc.markers) {
            val mx = x(m.time)
            if (mx < 0 || mx > size.width) continue
            drawRect(Color(m.color), Offset(mx - 3.dp.toPx(), ruler - 9.dp.toPx()), Size(6.dp.toPx(), 9.dp.toPx()))
            drawLine(Color(m.color), Offset(mx, ruler), Offset(mx, size.height), 1.dp.toPx())
        }
        drawLine(here ?: colors.onSurface, Offset(centre, 0f), Offset(centre, size.height), 2.dp.toPx())
    }
        TimeTag(
            frameTimecode(position, doc.fps), here ?: Color(0xFFFF4F8B), onToggleMarker, { colorMenu = true },
            Modifier.align(Alignment.TopCenter).testTag("time_tag"),
        )
        Box(Modifier.align(Alignment.TopCenter)) {
            SaltyMenu(colorMenu, { colorMenu = false }, MARKER_COLORS.map { (name, argb) -> MenuEntry(name, "marker_$name") { onMarkerColor(argb) } }, "marker_menu")
        }
    }
}

private const val RULER = 30
private const val PILL = 48
private const val HANDLE = 40
