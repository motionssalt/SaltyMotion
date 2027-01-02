package com.motionsalt.saltystudio

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.ClipData
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.model.ProjectDoc
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ImportAndPreviewTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun setUp() {
        cleanApp()
        Intents.init()
    }

    @After fun tearDown() = Intents.release()

    private fun stubPicker(vararg files: File) {
        val data = Intent()
        val clip = ClipData.newRawUri("media", Uri.fromFile(files[0]))
        files.drop(1).forEach { clip.addItem(ClipData.Item(Uri.fromFile(it))) }
        data.clipData = clip
        intending(hasAction(Intent.ACTION_OPEN_DOCUMENT)).respondWith(ActivityResult(Activity.RESULT_OK, data))
    }

    private fun newProject() {
        compose.onNodeWithTag("newProject").performClick()
        compose.onNodeWithTag("add_project").performClick()
        compose.onNodeWithTag("createProject").performScrollTo().performClick()
        compose.await("editor")
    }

    private fun text(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        .config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: ""

    private fun position(): Double {
        val (m, s, f) = text("time_tag").split(":")
        return m.toInt() * 60 + s.toInt() + f.toInt() / savedDoc().fps
    }

    private fun previewIsNotBlack(): Boolean {
        val bounds = compose.onNodeWithTag("preview").fetchSemanticsNode().boundsInWindow
        val shot = instrumentation.uiAutomation.takeScreenshot()
        var lit = 0
        for (i in 1..8) {
            val p = shot.getPixel((bounds.left + bounds.width * i / 9).toInt(), bounds.center.y.toInt())
            if (Color.red(p) + Color.green(p) + Color.blue(p) > 120) lit++
        }
        return lit >= 3
    }

    private fun savedDoc(): ProjectDoc {
        val store = ProjectStore(app)
        return ProjectDoc(store.load(store.list().single().id))
    }

    @Test fun importPlayScrubAndAutosave() {
        stubPicker(asset("media/hd.mp4"))
        newProject()
        compose.onNodeWithTag("import_empty").performClick()
        compose.waitUntil(30_000) { runCatching { savedDoc().duration > 8.0 - 0.1 }.getOrDefault(false) }
        compose.waitUntil(20_000) { previewIsNotBlack() }
        compose.onNodeWithTag("grid_menu").performTouchInput { longClick() }
        compose.await("debug")
        // Wait for the preview copy, then measure playback.
        compose.waitUntil(180_000) { File(app.filesDir, "proxies").listFiles()?.any { it.extension == "mp4" } == true }
        SystemClock.sleep(2000)
        compose.mainClock.autoAdvance = true
        // A software emulator can stall once, so the best of three short measurements counts.
        var speed = 0.0
        for (attempt in 1..3) {
            compose.onNodeWithTag("play").performClick()
            SystemClock.sleep(1500)
            val p0 = position()
            val t0 = SystemClock.elapsedRealtime()
            SystemClock.sleep(3000)
            val p1 = position()
            val t1 = SystemClock.elapsedRealtime()
            speed = (p1 - p0) / ((t1 - t0) / 1000.0)
            SystemClock.sleep(600)
            log("stats.txt", "1080p playback (proxy), attempt $attempt: clock speed %.2f x real time; ".format(speed) + text("debug").replace('\n', ';'))
            screenshot("editor_playing_debug")
            compose.onNodeWithTag("play").performClick()
            if (speed in 0.6..1.25) break
            compose.onNodeWithTag("skip_back").performClick()
        }
        assertTrue("timeline clock ran at $speed", speed in 0.6..1.25)
        // Scrub forwards (drag left), then check the picture follows.
        val before = position()
        compose.onNodeWithTag("timeline").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 150f, durationMillis = 800) }
        compose.waitForIdle()
        assertTrue("scrub did not move: $before", position() > before || before > 7.5)
        SystemClock.sleep(1500)
        assertTrue(previewIsNotBlack())
        log("stats.txt", "after scrub: " + text("debug").replace('\n', ';'))
        // Autosaved without any prompt.
        SystemClock.sleep(1000)
        val doc = savedDoc()
        assertEquals(1, doc.clips.size)
        assertEquals(1920, doc.width)
        assertTrue(text("debug").isNotEmpty())
    }

    @Test fun effectSliderAndUndo() {
        stubPicker(asset("media/bars.mp4"), asset("media/detail.mp4"))
        newProject()
        compose.onNodeWithTag("import_empty").performClick()
        compose.waitUntil(30_000) { runCatching { savedDoc().duration > 6.0 - 0.1 }.getOrDefault(false) }
        compose.onNodeWithTag("tool_EFFECTS").performClick()
        compose.await("slider_brightness")
        compose.onNodeWithTag("slider_brightness").performTouchInput { click(centerRight.copy(x = right * 0.8f)) }
        compose.waitForIdle()
        SystemClock.sleep(1500)
        screenshot("sheet_effects")
        val value = savedDoc().clips[0].effects["brightness_contrast"]!!["brightness"]!!
        assertTrue("brightness $value", value > 0.3f)
        device.pressBack()
        compose.await("sheet_EFFECTS", present = false)
        compose.onNodeWithTag("undo").performClick()
        SystemClock.sleep(1500)
        assertTrue(savedDoc().clips[0].effects.isEmpty())
    }

    @Test fun corruptFileShowsAMessage() {
        stubPicker(asset("media/bad.mp4"))
        newProject()
        compose.onNodeWithTag("import_empty").performClick()
        compose.waitUntil(20_000) { compose.onAllNodes(androidx.compose.ui.test.hasText("bad.mp4:", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        screenshot("error_corrupt_import")
        assertTrue(savedDoc().clips.isEmpty())
    }

    @Test fun missingMediaShowsAMessage() {
        projectWith("Missing", "bars.mp4")
        File(app.cacheDir, "bars.mp4").delete()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Missing").performClick()
        compose.await("error", timeout = 20_000)
        screenshot("error_missing_media")
    }

    @Test fun damagedProjectIsNotOverwritten() {
        val file = File(app.filesDir, "projects/broken.json").apply { parentFile!!.mkdirs(); writeText("{ not json") }
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Damaged project file").performClick()
        compose.await("error")
        device.pressBack()
        compose.await("home")
        assertEquals("{ not json", file.readText())
    }
}

private fun androidx.compose.ui.test.TouchInjectionScope.click(at: androidx.compose.ui.geometry.Offset) {
    down(at)
    up()
}
