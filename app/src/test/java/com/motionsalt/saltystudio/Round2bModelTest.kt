package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.model.*
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class Round2bModelTest {
    private fun three() = ProjectDoc.create("p").addMedia("m", "clip", "u", JSONObject())
        .appendClip("m", 2.0, "a").appendClip("m", 2.0, "b").appendClip("m", 2.0, "c")
    private fun ProjectDoc.ids() = layers.joinToString("") { it.id }

    @Test fun timecodeIsMinutesSecondsFrames() {
        assertEquals("00:00:15", frameTimecode(0.5, 30.0))
        assertEquals("01:01:00", frameTimecode(61.0, 60.0))
    }

    @Test fun markerToggleAndSkip() {
        val d = three().toggleMarker(1.0).toggleMarker(3.0)
        assertEquals(1.0, skipTarget(d.markers, 2.0, -1, 30.0, 6.0), 1e-9)
        assertEquals(3.0, skipTarget(d.markers, 1.0, 1, 30.0, 6.0), 1e-9)
        assertEquals(0.0, skipTarget(d.markers, 1.0, -1, 30.0, 6.0), 1e-9)
        assertEquals(6.0, skipTarget(d.markers, 3.0, 1, 30.0, 6.0), 1e-9)
        assertEquals(1, d.toggleMarker(1.0).markers.size)
    }

    @Test fun reorderUsesShownRowsAndMovesBlocks() {
        val d = three()  // shown top first: c b a
        assertEquals("cab", d.moveLayers(emptySet(), "c", 2).ids())
        assertEquals("abc", d.moveLayers(emptySet(), "c", 0).ids())
        assertEquals("bca", d.moveLayers(setOf("b", "c"), "b", 2).moveLayers(emptySet(), "a", 0).ids())
        assertEquals("acb", d.moveLayers(emptySet(), "b", 0).ids())
    }

    @Test fun duplicateCopyPasteAndStyle() {
        val d = three().duplicateLayers(setOf("a"))
        assertEquals(4, d.layers.size)
        assertEquals("clip copy", d.layers[1].name)
        val pasted = d.pasteLayers(d.copyLayers(setOf("b", "c")), 10.0)
        assertEquals(10.0, pasted.layers[4].start, 1e-9)
        assertEquals(12.0, pasted.layers[5].start, 1e-9)
        val styled = d.setEffectParam("b", "brightness_contrast", "brightness", 0.5f)
        val out = styled.pasteStyle(setOf("c"), styled.styleOf("b")!!)
        assertEquals(0.5f, out.clip("c")!!.effects.getValue("brightness_contrast").getValue("brightness"))
        assertEquals(4.0, out.clip("c")!!.start, 1e-9)
    }
}
