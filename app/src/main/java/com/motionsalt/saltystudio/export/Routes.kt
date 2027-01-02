package com.motionsalt.saltystudio.export

const val AVC = "video/avc"
const val HEVC = "video/hevc"

/** What the planner needs to know about one video encoder. */
data class EncoderInfo(val name: String, val mime: String, val hardware: Boolean, val fitsSize: Boolean)

/**
 * The order in which encoders are tried for a size: hardware H.264, hardware HEVC, then the software
 * encoders Android ships (H.264 first, it plays everywhere). A failing route falls through to the next.
 */
fun planRoutes(encoders: List<EncoderInfo>, allowHardware: Boolean = true, only: String? = null): List<EncoderInfo> =
    encoders.filter { it.fitsSize && (allowHardware || !it.hardware) && (only == null || it.mime == only) }
        .sortedBy { (if (it.hardware) 0 else 2) + (if (it.mime == AVC) 0 else 1) }

fun routeName(e: EncoderInfo) = (if (e.hardware) "hardware " else "software ") + (if (e.mime == AVC) "H.264" else "HEVC")
