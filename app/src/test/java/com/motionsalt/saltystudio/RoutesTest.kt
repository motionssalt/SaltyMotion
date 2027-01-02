package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.export.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutesTest {
    private fun e(mime: String, hardware: Boolean, fits: Boolean = true) = EncoderInfo("$mime-$hardware", mime, hardware, fits)
    private val all = listOf(e(HEVC, false), e(AVC, false), e(HEVC, true), e(AVC, true))

    @Test fun order() = assertEquals(
        listOf("hardware H.264", "hardware HEVC", "software H.264", "software HEVC"), planRoutes(all).map(::routeName),
    )

    @Test fun noHardwareH264AtThisSize() = assertEquals(
        "hardware HEVC", routeName(planRoutes(listOf(e(AVC, true, fits = false), e(HEVC, true), e(AVC, false))).first()),
    )

    @Test fun noHardwareAtThisSize() = assertEquals("software H.264", routeName(planRoutes(all, allowHardware = false).first()))

    @Test fun nothingFits() = assertTrue(planRoutes(listOf(e(AVC, true, fits = false))).isEmpty())
}
