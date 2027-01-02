package com.motionsalt.saltystudio.model

import kotlin.math.abs

/** Where the canvas sits in the preview area, in pixels. Always centred. */
data class CanvasFit(val left: Float, val top: Float, val width: Float, val height: Float)

fun fitCanvas(areaW: Float, areaH: Float, canvasW: Int, canvasH: Int, zoom: Float = 1f): CanvasFit {
    if (areaW <= 0 || areaH <= 0 || canvasW <= 0 || canvasH <= 0) return CanvasFit(0f, 0f, 0f, 0f)
    val s = minOf(areaW / canvasW, areaH / canvasH) * zoom
    val w = canvasW * s
    val h = canvasH * s
    return CanvasFit((areaW - w) / 2, (areaH - h) / 2, w, h)
}

enum class PreviewRes(val id: String, val label: String, val scale: Float) {
    FULL("full", "Full", 1f), THREE_QUARTERS("3/4", "3/4", 0.75f), HALF("1/2", "1/2", 0.5f),
    QUARTER("1/4", "1/4", 0.25f), AUTO("auto", "Auto", 1f);

    fun next() = entries[(ordinal + 1) % entries.size]

    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } ?: FULL }
}

/**
 * Picks the preview scale in Auto mode from measured frame times. It steps down after [slowNeeded] slow
 * frames and back up only after a much longer run with clear headroom, so it does not flicker.
 */
class AutoScale(private val slowNeeded: Int = 8, private val fastNeeded: Int = 90) {
    private val steps = floatArrayOf(1f, 0.75f, 0.5f, 0.25f)
    private var index = 0
    private var slow = 0
    private var fast = 0
    val scale get() = steps[index]

    fun frame(renderMs: Double, budgetMs: Double): Float {
        when {
            renderMs > budgetMs * 0.9 -> { slow++; fast = 0 }
            renderMs < budgetMs * 0.4 -> { fast++; slow = 0 }
            else -> { slow = 0; fast = 0 }
        }
        if (slow >= slowNeeded && index < steps.lastIndex) { index++; slow = 0 }
        if (fast >= fastNeeded && index > 0) { index--; fast = 0 }
        return scale
    }
}

data class Marker(val time: Double, val color: Int, val label: String)

/** Predefined marker colours; the first is the default of every new project. */
val MARKER_COLORS = listOf(
    "Yellow" to 0xFFFFD54F.toInt(), "Red" to 0xFFEF5350.toInt(), "Orange" to 0xFFFF9800.toInt(),
    "Green" to 0xFF66BB6A.toInt(), "Blue" to 0xFF42A5F5.toInt(), "Purple" to 0xFFAB47BC.toInt(), "White" to 0xFFFFFFFF.toInt(),
)

fun markerAt(markers: List<Marker>, time: Double, fps: Double): Marker? =
    markers.filter { abs(it.time - time) <= 0.5 / fps + 1e-6 }.minByOrNull { abs(it.time - time) }

/** One frame back or forward, snapped to the frame grid. */
fun stepFrame(time: Double, direction: Int, fps: Double, duration: Double): Double =
    ((Math.round(time * fps) + direction) / fps).coerceIn(0.0, maxOf(0.0, duration))

data class Grid(val on: Boolean = false, val cells: Int = 8, val color: Int = 0x80FFFFFF.toInt())

/** "#RRGGBB" or "#RRGGBBAA" to ARGB. */
fun parseColor(s: String, fallback: Int): Int {
    if (!s.startsWith("#") || (s.length != 7 && s.length != 9)) return fallback
    val v = s.substring(1).toLongOrNull(16) ?: return fallback
    return if (s.length == 7) (0xFF000000 or v).toInt() else (((v and 0xFF) shl 24) or (v shr 8)).toInt()
}

fun formatColor(argb: Int): String {
    val rgb = "#%06X".format(argb and 0xFFFFFF)
    return if (argb ushr 24 == 255) rgb else rgb + "%02X".format(argb ushr 24)
}

/** mm:ss:ff, as shown on the playhead tag. */
fun frameTimecode(time: Double, fps: Double): String {
    val rate = maxOf(1, Math.round(fps).toInt())
    val frames = Math.round(maxOf(0.0, time) * fps)
    return "%02d:%02d:%02d".format(frames / rate / 60, frames / rate % 60, frames % rate)
}

/** The nearest marker before or after [time]; without one, the start or end of the timeline. */
fun skipTarget(markers: List<Marker>, time: Double, direction: Int, fps: Double, duration: Double): Double {
    val half = 0.5 / fps
    return if (direction < 0) markers.map { it.time }.filter { it < time - half }.maxOrNull() ?: 0.0
    else markers.map { it.time }.filter { it > time + half && it <= duration }.minOrNull() ?: duration
}
