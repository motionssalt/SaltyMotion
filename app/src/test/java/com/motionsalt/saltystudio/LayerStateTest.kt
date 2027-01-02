package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.media.Waveforms
import com.motionsalt.saltystudio.model.ProjectDoc
import com.motionsalt.saltystudio.model.removeLayers
import com.motionsalt.saltystudio.model.splitLayers
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LayerStateTest {
    private val doc = ProjectDoc.create("t").addMedia("m", "song", "file:///s", JSONObject().put("duration", 4.0))
        .addAudio("m", 4.0, 1.0, "a")

    @Test fun audioLayerStartsAtThePlayhead() {
        val layer = doc.layers.single()
        assertEquals("audio", layer.kind)
        assertEquals(1.0, layer.start, 1e-9)
        assertEquals(5.0, layer.end, 1e-9)
        assertEquals("audio", doc.tracks.single().type)
    }

    @Test fun lockedLayersCannotBeCutOrDeleted() {
        val locked = doc.setLocked("a", true)
        assertEquals(1, locked.splitLayers(setOf("a"), 2.0).layers.size)
        assertEquals(1, locked.removeLayers(setOf("a")).layers.size)
        assertEquals(0, locked.setLocked("a", false).removeLayers(setOf("a")).layers.size)
    }

    @Test fun layerColourIsSavedAndCleared() {
        val red = doc.setLayerColor("a", 0xFFFF0000.toInt())
        assertEquals(0xFFFF0000.toInt(), ProjectDoc(red.json).layers.single().color)
        assertNull(red.setLayerColor("a", null).layers.single().color)
    }

    @Test fun waveformPeaks() {
        val peaks = FloatArray(Waveforms.PER_SECOND)
        // Half a second of silence, then a half-scale stereo sample.
        Waveforms.accumulate(peaks, shortArrayOf(0, 16384), 2, 100, 0.5)
        assertEquals(0.5f, Waveforms.peakBetween(peaks, 0.0, 1.0), 1e-4f)
        assertEquals(0f, Waveforms.peakBetween(peaks, 0.0, 0.4), 1e-4f)
        assertEquals(0f, Waveforms.peakBetween(peaks, 2.0, 3.0), 1e-4f)
    }
}
