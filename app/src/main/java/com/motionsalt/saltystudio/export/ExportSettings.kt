package com.motionsalt.saltystudio.export

import kotlin.math.roundToInt

enum class QualityMode { BITRATE, CONSTANT_QUALITY }

data class ExportSettings(
    val width: Int, val height: Int, val fps: Int, val bitrate: Int,
    val mode: QualityMode = QualityMode.BITRATE, val quality: Int = 90,
) {
    companion object {
        val SHORT_SIDES = listOf(480, 720, 1080, 1440, 2160)
        val FRAME_RATES = listOf(24, 30, 60)

        /** Output size with the given short side and the canvas aspect, in even numbers. */
        fun size(canvasW: Int, canvasH: Int, shortSide: Int): Pair<Int, Int> {
            fun even(v: Double) = (v / 2).roundToInt() * 2
            return if (canvasW >= canvasH) even(shortSide.toDouble() * canvasW / canvasH) to even(shortSide.toDouble())
            else even(shortSide.toDouble()) to even(shortSide.toDouble() * canvasH / canvasW)
        }

        /** Deliberately high: about 20 Mbit/s for 1080p30, 40 for 1080p60. */
        fun defaultBitrate(w: Int, h: Int, fps: Int): Int =
            ((w.toLong() * h * fps * 0.32 / 1_000_000).roundToInt().coerceIn(4, 120)) * 1_000_000
    }
}
