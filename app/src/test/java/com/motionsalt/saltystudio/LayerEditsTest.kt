package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LayerEditsTest {
    private val doc = ProjectDoc.create("t", 1920, 1080, 30.0).addText("a", "hi", 1.0, 4.0).setLayerSpeed("a", 2.0)

    @Test fun splitCutsAtThePlayheadInSourceTime() {
        // 4 source seconds at speed 2 cover 1.0 to 3.0 on the timeline.
        val cut = doc.splitLayers(setOf("a"), 2.0) { "b" }
        assertEquals(listOf("a", "b"), cut.layers.map { it.id })
        assertEquals(2.0, cut.clip("a")!!.end, 1e-9)
        assertEquals(2.0, cut.clip("b")!!.start, 1e-9)
        assertEquals(3.0, cut.clip("b")!!.end, 1e-9)
        assertEquals(2.0, cut.clip("b")!!.inPoint, 1e-9)
        assertSame(doc, doc.splitLayers(setOf("a"), 1.0))
    }

    @Test fun trimMovesOneEdge() {
        val head = doc.trimLayers(setOf("a"), 1.5, true).clip("a")!!
        assertEquals(1.5, head.start, 1e-9)
        assertEquals(3.0, head.end, 1e-9)
        val tail = doc.trimLayers(setOf("a"), 1.5, false).clip("a")!!
        assertEquals(1.0, tail.start, 1e-9)
        assertEquals(1.5, tail.end, 1e-9)
    }

    @Test fun transformRenameAndDelete() {
        val t = LayerTransform(10f, -20f, 2f, 45f, 0.5f)
        val next = doc.setTransform("a", t).renameLayer("a", "Title")
        assertEquals(t, next.transformOf("a"))
        assertEquals("Title", next.clip("a")!!.name)
        assertEquals(0, next.removeLayers(setOf("a")).layers.size)
        assertEquals(16f / 9f / (9f / 16f), fillScale(1920, 1080, 1080, 1920), 1e-4f)
    }
}
