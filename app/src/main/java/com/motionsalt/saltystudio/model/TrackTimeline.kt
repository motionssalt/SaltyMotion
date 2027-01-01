package com.motionsalt.saltystudio.model

/** Maps timeline time to a clip of one track and the position inside its source. */
class TrackTimeline(val clips: List<Clip>) {
    fun indexAt(t: Double): Int = clips.indexOfFirst { t >= it.start - EPS && t < it.end - EPS }

    /** Position relative to the clip's in point, which is what a clipped player item uses. */
    fun offsetMs(index: Int, t: Double): Long {
        val c = clips[index]
        return ((t - c.start) * c.speed * 1000).toLong().coerceIn(0, ((c.outPoint - c.inPoint) * 1000).toLong())
    }

    fun timeAt(index: Int, offsetMs: Long): Double {
        val c = clips[index]
        return c.start + offsetMs / 1000.0 / c.speed
    }

    companion object { const val EPS = 1e-4 }
}
