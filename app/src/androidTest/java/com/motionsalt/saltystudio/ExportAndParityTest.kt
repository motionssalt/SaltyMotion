package com.motionsalt.saltystudio

import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.export.ExportJobs
import com.motionsalt.saltystudio.export.ExportKind
import com.motionsalt.saltystudio.export.ExportRequest
import com.motionsalt.saltystudio.export.ExportResult
import com.motionsalt.saltystudio.engine.EglCore
import com.motionsalt.saltystudio.export.ExportCancelled
import com.motionsalt.saltystudio.export.ExportSettings
import com.motionsalt.saltystudio.export.Exporter
import com.motionsalt.saltystudio.export.PreExport
import com.motionsalt.saltystudio.export.OffscreenRenderer
import com.motionsalt.saltystudio.media.MediaProbe
import com.motionsalt.saltystudio.model.ProjectDoc
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

private data class Probe(val width: Int, val height: Int, val bitrate: Long, val frames: Int, val audio: Boolean, val profile: Int)

private fun probe(file: File): Probe {
    val ex = MediaExtractor()
    ex.setDataSource(file.path)
    var video: MediaFormat? = null
    var track = 0
    var audio = false
    for (i in 0 until ex.trackCount) {
        val f = ex.getTrackFormat(i)
        if (f.getString(MediaFormat.KEY_MIME)!!.startsWith("video/")) { video = f; track = i } else audio = true
    }
    ex.selectTrack(track)
    var bytes = 0L
    var frames = 0
    var last = 0L
    val buffer = java.nio.ByteBuffer.allocate(4 * 1024 * 1024)
    while (true) {
        val n = ex.readSampleData(buffer, 0)
        if (n < 0) break
        bytes += n; frames++; last = maxOf(last, ex.sampleTime)
        ex.advance()
    }
    ex.release()
    val seconds = last / 1e6 * frames / maxOf(1, frames - 1)
    val f = video!!
    return Probe(
        f.getInteger(MediaFormat.KEY_WIDTH), f.getInteger(MediaFormat.KEY_HEIGHT), (bytes * 8 / seconds).toLong(), frames, audio,
        if (f.containsKey(MediaFormat.KEY_PROFILE)) f.getInteger(MediaFormat.KEY_PROFILE) else -1,
    )
}

@RunWith(AndroidJUnit4::class)
class ExportTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    /** Copies the export out of its public folder so it can be inspected. */
    private fun fetch(result: ExportResult): File {
        val file = File(outDir, "export_" + result.kind.name.lowercase() + "." + result.kind.extension)
        app.contentResolver.openInputStream(result.preview)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
        return file
    }

    @Test fun exportFromTheSheetIntoTheFixedFolder() {
        cleanApp()
        for (p in listOf("READ_MEDIA_VIDEO", "READ_MEDIA_IMAGES", "READ_MEDIA_AUDIO")) {
            instrumentation.uiAutomation.grantRuntimePermission(app.packageName, "android.permission.$p")
        }
        projectWith("Sheet export", "bars.mp4", "detail.mp4")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Sheet export").performClick()
        compose.await("editor")
        compose.onNodeWithTag("export_action").performClick()
        compose.await("start_export")
        screenshot("sheet_export")
        compose.onNodeWithTag("start_export").performScrollTo().performClick()
        compose.await("export_done", timeout = 300_000)
        screenshot("sheet_export_done")
        compose.onNodeWithTag("export_preview").assertExists()
        compose.onNodeWithTag("export_share").assertExists()
    }

    @Test fun everyTypeLandsInItsFolderAndOpens() {
        cleanApp()
        val doc = ProjectDoc(ProjectStore(app).load(projectWith("Types", "bars.mp4")))
        val video = ExportSettings(320, 180, 10, 2_000_000)
        val frames = Math.round(doc.duration * 10).toInt()
        for (kind in ExportKind.entries) {
            val result = ExportJobs.run(app, doc, ExportRequest(kind, video, time = 0.5), {}, { false })
            val file = fetch(result)
            log("export.txt", "$kind -> ${result.folder}/${result.name}: ${file.length()} bytes, ${result.detail}")
            assertTrue(result.folder.startsWith(kind.folder))
            assertTrue(file.length() > 0)
            when (kind) {
                ExportKind.VIDEO -> assertEquals(frames, probe(file).frames)
                ExportKind.AUDIO -> android.media.MediaExtractor().run {
                    setDataSource(file.path)
                    assertTrue(getTrackFormat(0).getString(MediaFormat.KEY_MIME)!!.startsWith("audio/"))
                    release()
                }
                ExportKind.FRAME, ExportKind.SEQUENCE, ExportKind.GIF -> {
                    val image = android.graphics.BitmapFactory.decodeFile(file.path)
                    assertEquals(320 to 180, image.width to image.height)
                }
                ExportKind.PACKAGE -> {
                    val id = ProjectStore(app).importPackage(app, result.preview)
                    val copy = ProjectDoc(ProjectStore(app).load(id))
                    assertEquals(doc.duration, copy.duration, 1e-6)
                    assertTrue(File(copy.media.single().path).isFile)
                }
            }
            if (kind != ExportKind.SEQUENCE) app.contentResolver.delete(result.preview, null, null)
        }
    }

    @Test fun bitrateAndResolutionMatchTheRequest() {
        cleanApp()
        val id = projectWith("Noise", "noise.mp4")
        val doc = ProjectDoc(ProjectStore(app).load(id))
        val out = File(app.cacheDir, "noise-out.mp4")
        val settings = ExportSettings(1280, 720, 30, 8_000_000)
        val report = Exporter.export(app, doc, settings, out, {}, { false })
        val p = probe(out)
        log("export.txt", "720p30 asked 8000000: measured ${p.bitrate}, $p, encoder ${report.encoder}, ${report.mode}, ${report.seconds} s")
        out.copyTo(File(outDir, "export-noise.mp4"), overwrite = true)
        assertEquals(1280 to 720, p.width to p.height)
        assertEquals(120, p.frames)
        assertTrue("bitrate ${p.bitrate}", p.bitrate in 6_000_000L..10_000_000L)
    }

    @Test fun cancelLeavesNoFile() {
        cleanApp()
        val doc = ProjectDoc(ProjectStore(app).load(projectWith("Cancel", "bars.mp4")))
        val out = File(app.cacheDir, "cancel.mp4")
        var cancelled = false
        var progress = 0f
        try {
            Exporter.export(app, doc, ExportSettings(640, 360, 30, 2_000_000), out, { progress = it }, { progress > 0.2f })
        } catch (e: ExportCancelled) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertFalse(out.exists())
    }
}

/** Renders the sample project with the Android engine; CI compares the frames with the Linux CLI. */
@RunWith(AndroidJUnit4::class)
class ParityTest {
    @Test fun renderSampleFrames() {
        val root = JSONObject(instrumentation.context.assets.open("sample.json").bufferedReader().readText())
        val media = root.getJSONArray("media")
        for (i in 0 until media.length()) {
            val m = media.getJSONObject(i)
            val uri = Uri.fromFile(asset(m.getString("path")))
            m.put("uri", uri.toString()).put("info", MediaProbe.read(app, uri).toJson())
        }
        val egl = EglCore()
        try {
            OffscreenRenderer(app, ProjectDoc(root.toString())).use { renderer ->
                for (t in listOf("0.5", "1.5", "2.5", "3.5")) {
                    val bitmap = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
                    bitmap.copyPixelsFromBuffer(renderer.readFrame(t.toDouble(), 640, 360))
                    File(outDir, "parity_$t.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        } finally {
            egl.release()
        }
    }
    /** A phone without a 1080p hardware encoder must still export real 1080p. */
    @Test fun fullHdWithoutHardwareEncoder() {
        cleanApp()
        val id = projectWith("Full HD", "bars.mp4")
        val doc = ProjectDoc(ProjectStore(app).load(id))
        log("export.txt", Exporter.probe())
        for ((w, h) in listOf(1920 to 1080, 1080 to 1920)) {
            val out = java.io.File(outDir, "fhd_${w}x$h.mp4")
            val report = Exporter.export(app, doc, ExportSettings(w, h, 30, 12_000_000), out, {}, { false }, allowHardware = false, only = "video/avc")
            val format = android.media.MediaExtractor().run {
                setDataSource(out.path)
                val f = (0 until trackCount).map { getTrackFormat(it) }.first { it.getString(android.media.MediaFormat.KEY_MIME)!!.startsWith("video/") }
                release()
                f
            }
            log("export.txt", "forced software route ${w}x$h: ${report.route} ${report.encoder}, ${report.frames} frames in ${report.seconds} s, ${report.videoBitrate} bit/s, ${out.length()} bytes")
            org.junit.Assert.assertEquals(w, format.getInteger(android.media.MediaFormat.KEY_WIDTH))
            org.junit.Assert.assertEquals(h, format.getInteger(android.media.MediaFormat.KEY_HEIGHT))
            org.junit.Assert.assertEquals("software H.264", report.route)
            org.junit.Assert.assertEquals(Math.round(doc.duration * 30).toInt(), report.frames)
        }
    }

    /** The second codec route, forced. */
    @Test fun softwareHevcRoute() {
        cleanApp()
        val id = projectWith("Hevc", "bars.mp4")
        val doc = ProjectDoc(ProjectStore(app).load(id))
        // The emulator's HEVC encoder stops at small sizes.
        val settings = ExportSettings(320, 176, 30, 1_000_000)
        org.junit.Assume.assumeTrue(Exporter.routes(settings).any { it.mime == "video/hevc" })
        val out = java.io.File(outDir, "hevc.mp4")
        val report = Exporter.export(app, doc, settings, out, {}, { false }, allowHardware = false, only = "video/hevc")
        log("export.txt", "forced HEVC route: ${report.route} ${report.encoder}, ${report.frames} frames, ${out.length()} bytes")
        org.junit.Assert.assertEquals("software HEVC", report.route)
        org.junit.Assert.assertEquals(Math.round(doc.duration * 30).toInt(), report.frames)
    }

    /** A video joined from pre-exported segments has the frames and sound of a straight one, and resumes. */
    @Test fun preExportSegmentsAssembleAndAreReused() {
        cleanApp()
        java.io.File(app.filesDir, "preexport").deleteRecursively()
        val id = projectWith("Segments", "bars.mp4", "bars.mp4")
        val doc = ProjectDoc(ProjectStore(app).load(id))
        val settings = ExportSettings(640, 360, 30, 6_000_000)
        val total = Math.round(doc.duration * 30).toInt()
        val first = PreExport.render(app, doc, settings, {}, { false })
        org.junit.Assert.assertEquals(first.files.size, first.rendered)
        org.junit.Assert.assertEquals(0, PreExport.render(app, doc, settings, {}, { false }).rendered)
        val out = java.io.File(outDir, "segments.mp4")
        val report = PreExport.export(app, doc, settings, out, {}, { false })
        log("export.txt", "segments: ${report.mode}, ${report.frames} frames, ${out.length()} bytes")
        org.junit.Assert.assertEquals(total, report.frames)
        org.junit.Assert.assertTrue(report.mode.startsWith("joined"))
        val ex = android.media.MediaExtractor()
        ex.setDataSource(out.path)
        val video = (0 until ex.trackCount).first { ex.getTrackFormat(it).getString(android.media.MediaFormat.KEY_MIME)!!.startsWith("video/") }
        ex.selectTrack(video)
        var samples = 0
        while (ex.sampleTime >= 0) { samples++; if (!ex.advance()) break }
        ex.release()
        org.junit.Assert.assertEquals(total, samples)
    }
}
