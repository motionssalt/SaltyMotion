package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.design.seedRoles
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class SeedColorTest {
    private fun luminance(c: Int): Double {
        fun channel(v: Int) = (v / 255.0).let { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * channel(c shr 16 and 255) + 0.7152 * channel(c shr 8 and 255) + 0.0722 * channel(c and 255)
    }

    private fun contrast(a: Int, b: Int): Double {
        val x = luminance(a)
        val y = luminance(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }

    @Test fun everySeedGivesReadableLightAndDarkPalettes() {
        val seeds = intArrayOf(0xFF52F0B0.toInt(), 0xFFFF0000.toInt(), 0xFFFFFF00.toInt(), 0xFF0000FF.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF808080.toInt())
        for (seed in seeds) for (dark in listOf(true, false)) {
            val r = seedRoles(seed, dark)
            val pairs = listOf(
                r.primary to r.onPrimary, r.primaryContainer to r.onPrimaryContainer, r.secondary to r.onSecondary,
                r.secondaryContainer to r.onSecondaryContainer, r.surface to r.onSurface, r.containerHighest to r.onSurfaceVariant,
                r.error to r.onError, r.errorContainer to r.onErrorContainer, r.surface to r.primary,
            )
            for ((background, text) in pairs) {
                assertTrue("seed %08X dark=$dark: %.2f".format(seed, contrast(background, text)), contrast(background, text) >= 4.5)
            }
        }
    }

    @Test fun accentsAreBrighterInDarkModeThanInLight() {
        val seed = 0xFF3366CC.toInt()
        assertTrue(luminance(seedRoles(seed, true).primary) > luminance(seedRoles(seed, false).primary))
    }
}
