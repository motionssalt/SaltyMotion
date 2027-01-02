package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.ui.canvasSize
import com.motionsalt.saltystudio.ui.validSide
import org.junit.Assert.*
import org.junit.Test

class CanvasSizeTest {
    @Test fun aspectAndResolutionGiveEvenSizes() {
        assertEquals(1920 to 1080, canvasSize(16, 9, 1080))
        assertEquals(1080 to 1920, canvasSize(9, 16, 1080))
        assertEquals(1080 to 1350, canvasSize(4, 5, 1080))
        assertEquals(854 to 480, canvasSize(16, 9, 480))
        assertEquals(3840 to 2160, canvasSize(16, 9, 2160))
    }

    @Test fun customSidesAreLimited() {
        assertTrue(validSide("16") && validSide("4096"))
        assertFalse(validSide("15") || validSide("4097") || validSide(""))
    }
}
