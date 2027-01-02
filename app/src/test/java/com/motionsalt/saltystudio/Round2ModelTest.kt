package com.motionsalt.saltystudio

import com.motionsalt.saltystudio.model.*
import org.junit.Assert.*
import org.junit.Test

class Round2ModelTest {
    @Test fun canvasIsAlwaysCentred() {
        for ((aw, ah) in listOf(1080f to 900f, 720f to 1200f, 2000f to 500f)) {
            for ((cw, ch) in listOf(1080 to 1920, 1920 to 1080, 1000 to 1000, 333 to 777)) {
                for (zoom in listOf(0.5f, 1f, 2f)) {
                    val f = fitCanvas(aw, ah, cw, ch, zoom)
                    assertEquals(aw / 2, f.left + f.width / 2, 0.01f)
                    assertEquals(ah / 2, f.top + f.height / 2, 0.01f)
                    assertEquals(cw.toFloat() / ch, f.width / f.height, 0.001f)
                }
            }
        }
    }

    @Test fun previewResolutionCycles() {
        var r = PreviewRes.FULL
        val seen = (1..5).map { r = r.next(); r.label }
        assertEquals(listOf("3/4", "1/2", "1/4", "Auto", "Full"), seen)
    }

    @Test fun autoScaleHasHysteresis() {
        val a = AutoScale(slowNeeded = 3, fastNeeded = 10)
        repeat(3) { a.frame(40.0, 33.0) }
        assertEquals(0.75f, a.scale)
        repeat(9) { a.frame(5.0, 33.0) }
        assertEquals(0.75f, a.scale)
        a.frame(5.0, 33.0)
        assertEquals(1f, a.scale)
        repeat(50) { a.frame(if (it % 2 == 0) 40.0 else 5.0, 33.0) }
        assertEquals("alternating frames must not flicker", 1f, a.scale)
    }

    @Test fun markers() {
        var d = ProjectDoc.create("m").addMarker(1.0).addMarker(1.001)
        assertEquals(1, d.markers.size)
        assertEquals(MARKER_COLORS[0].second, d.markers[0].color)
        d = d.setMarkerColor(MARKER_COLORS[1].second).addMarker(0.5)
        assertEquals(listOf(0.5, 1.0), d.markers.map { it.time })
        assertEquals(MARKER_COLORS[1].second, ProjectDoc(d.json).markers[0].color)
        assertNotNull(markerAt(d.markers, 0.51, 30.0))
        assertNull(markerAt(d.markers, 0.6, 30.0))
        assertEquals("a new project starts with the default", MARKER_COLORS[0].second, ProjectDoc.create("n").markerColor)
    }

    @Test fun frameStepping() {
        assertEquals(1.0 / 30, stepFrame(0.0, 1, 30.0, 2.0), 1e-9)
        assertEquals(0.0, stepFrame(0.0, -1, 30.0, 2.0), 1e-9)
        assertEquals(2.0, stepFrame(2.0, 1, 30.0, 2.0), 1e-9)
    }

    @Test fun colours() {
        assertEquals(0x80112233.toInt(), parseColor(formatColor(0x80112233.toInt()), 0))
        assertEquals("#112233", formatColor(0xFF112233.toInt()))
        assertEquals(7, parseColor("nonsense", 7))
    }

    @Test fun versionOneProjectsMigrate() {
        val old = """{"formatVersion":1,"name":"o","canvas":{"width":640,"height":360,"fps":30,"background":"#000000"},"media":[],"tracks":[],"custom":1}"""
        val d = ProjectDoc(old)
        assertTrue(d.json.contains("\"formatVersion\": 3"))
        assertTrue("an empty old project still takes the first clip's size", d.autoCanvas)
        assertTrue(d.json.contains("custom"))
        assertFalse(d.chooseCanvas(100, 100, 24.0).autoCanvas)
    }

    @Test fun settingsSurviveSaving() {
        val d = ProjectDoc.create("s").setGrid(Grid(true, 12, 0x40FF0000)).setPreviewRes(PreviewRes.AUTO).setLoop(true).setBackground(0)
        val r = ProjectDoc(d.json)
        assertEquals(Grid(true, 12, 0x40FF0000), r.grid)
        assertEquals(PreviewRes.AUTO, r.previewRes)
        assertTrue(r.loop)
        assertEquals(0, r.background)
    }

    @Test fun tracksBecomeLayersInStackingOrder() {
        val old = """{"formatVersion":2,"name":"o","media":[{"id":"m","name":"a.mp4"}],"tracks":[
            {"id":"v1","type":"video","clips":[{"id":"a","mediaId":"m","start":0,"in":0,"out":2,"custom":7},{"id":"b","mediaId":"m","start":2,"in":0,"out":2}]},
            {"id":"v2","type":"video","hidden":true,"clips":[{"id":"p","mediaId":"m","start":1,"in":0,"out":1}]},
            {"id":"a1","type":"audio","muted":true,"clips":[{"id":"s","mediaId":"m","start":0,"in":0,"out":3}]}]}"""
        val d = ProjectDoc(old)
        assertEquals(listOf("a", "b", "p", "s"), d.layers.map { it.id })
        assertFalse(d.json.contains("\"tracks\""))
        assertTrue(d.json.contains("\"custom\": 7"))
        assertEquals("a.mp4", d.layers[0].name)
        assertTrue(d.layers[2].hidden)
        assertTrue(d.layers[3].muted)
        assertEquals("sequential layers share a lane, hidden ones have none", listOf(listOf("a", "b"), listOf("s")), d.tracks.map { t -> t.clips.map { it.id } })
        assertEquals(0f, d.tracks[1].clips[0].volume, 0f)
        assertEquals(d.json, ProjectDoc(d.json).json)
    }

    @Test fun duplicateAndVisibility() {
        val d = ProjectDoc.create("d").addMedia("m", "a.mp4", "content://a", org.json.JSONObject())
            .appendClip("m", 2.0, "a").appendClip("m", 2.0, "b").duplicateLayer("a", "a2")
        assertEquals(listOf("a", "a2", "b"), d.layers.map { it.id })
        assertEquals(0.0, d.clip("a2")!!.start, 1e-9)
        assertEquals("overlapping copies need two lanes", 2, d.tracks.size)
        val hidden = d.setHidden("a2", true)
        assertEquals(1, hidden.tracks.size)
        assertTrue(ProjectDoc(hidden.json).clip("a2")!!.hidden)
    }
}
