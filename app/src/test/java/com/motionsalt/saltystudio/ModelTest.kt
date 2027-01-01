package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.export.ExportSettings
import com.motionsalt.saltystudio.model.History
import com.motionsalt.saltystudio.model.ProjectDoc
import com.motionsalt.saltystudio.model.TrackTimeline
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    private val base = ProjectDoc.create("t").addMedia("m", "a.mp4", "content://a", JSONObject())

    @Test fun appendAndRippleDelete() {
        val doc = base.appendClip("m", 2.0, "a").appendClip("m", 3.0, "b").appendClip("m", 1.0, "c")
        assertEquals(6.0, doc.duration, 1e-9)
        assertEquals(2.0, doc.clip("b")!!.start, 1e-9)
        val removed = doc.removeClip("b")
        assertEquals(3.0, removed.duration, 1e-9)
        assertEquals(2.0, removed.clip("c")!!.start, 1e-9)
    }

    @Test fun unknownFieldsSurviveEdits() {
        val agent = JSONObject(base.json).put("agentNote", "keep me").toString()
        val doc = ProjectDoc(agent).appendClip("m", 1.0, "a").setEffectParam("a", "brightness_contrast", "brightness", 0.25f)
        assertEquals("keep me", JSONObject(doc.json).getString("agentNote"))
        assertEquals(0.25f, doc.clip("a")!!.effects["brightness_contrast"]!!["brightness"]!!, 1e-6f)
    }

    @Test fun historyUndoRedoAndMerge() {
        val h = History(base)
        h.push(base.appendClip("m", 1.0, "a"))
        h.push(h.current.setEffectParam("a", "brightness_contrast", "contrast", 0.1f), "slider")
        h.push(h.current.setEffectParam("a", "brightness_contrast", "contrast", 0.5f), "slider")
        h.undo()
        assertTrue(h.current.clip("a")!!.effects.isEmpty())
        h.undo()
        assertTrue(h.current.clips.isEmpty())
        assertFalse(h.canUndo)
        h.redo(); h.redo()
        assertEquals(0.5f, h.current.clip("a")!!.effects["brightness_contrast"]!!["contrast"]!!, 1e-6f)
    }

    @Test fun timelineMapping() {
        val doc = base.appendClip("m", 2.0, "a").appendClip("m", 3.0, "b")
        val tl = TrackTimeline(doc.tracks[0].clips)
        assertEquals(0, tl.indexAt(1.999))
        assertEquals(1, tl.indexAt(2.0))
        assertEquals(-1, tl.indexAt(5.0))
        assertEquals(500L, tl.offsetMs(1, 2.5))
        assertEquals(2.5, tl.timeAt(1, 500), 1e-9)
    }

    @Test fun exportDefaultsAreHigh() {
        assertEquals(1920 to 1080, ExportSettings.size(1920, 1080, 1080))
        assertEquals(1080 to 1920, ExportSettings.size(1080, 1920, 1080))
        assertEquals(20_000_000, ExportSettings.defaultBitrate(1920, 1080, 30))
        assertEquals(40_000_000, ExportSettings.defaultBitrate(1920, 1080, 60))
    }
}
