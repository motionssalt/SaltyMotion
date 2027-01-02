package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.export.Chunks
import com.motionsalt.saltystudio.export.ExportSettings
import com.motionsalt.saltystudio.model.ProjectDoc
import com.motionsalt.saltystudio.model.addText
import com.motionsalt.saltystudio.model.setTransform
import com.motionsalt.saltystudio.model.transformOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ChunksTest {
    private val settings = ExportSettings(640, 360, 30, 4_000_000)
    private val doc = ProjectDoc.create("t").addText("a", "one", 0.0, 2.0).addText("b", "two", 2.0, 3.0)
    private fun keys(d: ProjectDoc) = Chunks.plan(d, settings, "enc").map { it.key }

    @Test fun chunksCoverEveryFrameOnce() {
        val plan = Chunks.plan(doc, settings, "enc")
        assertEquals((0 until 150).toList(), plan.flatMap { it.frames.toList() })
        assertEquals(listOf(60, 60, 30), plan.map { it.frames.count() })
    }

    @Test fun anEditInvalidatesOnlyTheChunksItTouches() {
        val before = keys(doc)
        val after = keys(doc.setTransform("a", doc.transformOf("a").copy(x = 10f)))
        assertNotEquals(before[0], after[0])
        assertEquals(before.drop(1), after.drop(1))
    }

    @Test fun editorOnlyChangesKeepTheCacheAndUndoMakesItValidAgain() {
        assertEquals(keys(doc), keys(doc.setLocked("a", true)))
        assertEquals(keys(doc), keys(doc.setLayerColor("a", -1)))
        assertEquals(keys(doc), keys(doc.setHidden("b", true).setHidden("b", false)))
    }

    @Test fun settingsAndEncoderArePartOfTheKey() {
        assertNotEquals(keys(doc), Chunks.plan(doc, settings.copy(bitrate = 5_000_000), "enc").map { it.key })
        assertNotEquals(keys(doc), Chunks.plan(doc, settings, "other").map { it.key })
    }
}
