package com.motionsalt.saltystudio

import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.geometry.Offset
import android.graphics.Color
import android.os.SystemClock
import kotlin.math.abs
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.model.ProjectDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Round 2: centred canvas, control bar, play menu, sheets and gallery. */
@RunWith(AndroidJUnit4::class)
class Round2Test {
    private val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var id: String

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            cleanApp()
            id = projectWith("Round two", "bars.mp4")
        }
    }).around(compose)

    private fun tap(tag: String) {
        compose.await(tag)
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    private fun back(gone: String, stays: String) {
        compose.await(gone)
        SystemClock.sleep(500)
        device.pressBack()
        compose.await(gone, present = false)
        compose.await(stays)
    }

    private fun open() {
        compose.onNodeWithText("Round two").performClick()
        compose.await("editor")
    }

    private fun doc() = ProjectDoc(ProjectStore(app).load(id))
    private fun saved(check: (ProjectDoc) -> Boolean) = compose.waitUntil(10_000) { check(doc()) }
    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun assertCentred(w: Int, h: Int) {
        compose.waitForIdle()
        val area = bounds("preview")
        val canvas = bounds("canvas")
        log("geometry.txt", "canvas ${w}x$h: area $area canvas $canvas off by ${canvas.center.x - area.center.x}, ${canvas.center.y - area.center.y}")
        assertEquals(area.center.x, canvas.center.x, 1f)
        assertEquals(area.center.y, canvas.center.y, 1f)
        assertTrue(canvas.width <= area.width + 1 && canvas.height <= area.height + 1)
        assertEquals(w.toFloat() / h, canvas.width / canvas.height, 0.02f)
        assertTrue(area.bottom <= bounds("control_bar").top + 1)
        assertTrue(bounds("control_bar").bottom <= bounds("timeline").top + 1)
    }

    /** Screen widths are varied with the system density override. */
    @Test fun canvasIsCentredForEveryShapeAndWidth() {
        val store = ProjectStore(app)
        open()
        try {
            for (density in listOf(0, 520, 360)) {
                if (density != 0) device.executeShellCommand("wm density $density")
                for ((w, h) in listOf(1080 to 1920, 1920 to 1080, 1080 to 1080, 1080 to 1350, 2000 to 600)) {
                    device.pressBack()
                    compose.await("home")
                    store.save(id, doc().chooseCanvas(w, h, 30.0))
                    open()
                    SystemClock.sleep(600)
                    assertCentred(w, h)
                    screenshot("centred_${density}_${w}x$h")
                }
            }
        } finally {
            device.executeShellCommand("wm density reset")
        }
    }

    @Test fun controlBarChangesAreSavedAndUndoable() {
        open()
        tap("grid_menu")
        compose.await("sheet_GRID")
        compose.onNodeWithTag("grid_switch").performClick()
        compose.await("grid_overlay")
        saved { it.grid.on }
        compose.onNodeWithTag("grid_cells_plus").performScrollTo().performClick()
        saved { it.grid.cells == 9 }
        screenshot("sheet_grid")
        back("sheet_GRID", "editor")
        tap("preview_res")
        saved { it.previewRes.label == "3/4" }
        tap("time_tag")
        saved { it.markers.size == 1 }
        screenshot("marker_lit")
        tap("undo")
        saved { it.markers.isEmpty() }
        tap("redo")
        saved { it.markers.size == 1 }
        tap("next_frame")
        tap("next_frame")
        tap("time_tag")
        saved { it.markers.size == 2 }
        compose.onNodeWithTag("time_tag").performTouchInput { longClick() }
        tap("marker_Red")
        saved { it.markerColor == 0xFFEF5350.toInt() && it.markers.last().color == it.markerColor }
        tap("zoom_fit")
        screenshot("control_bar")
    }

    @Test fun layerActionsAndReorder() {
        open()
        tap("layer_actions")
        screenshot("layer_actions_none_selected")
        tap("action_select_all")
        tap("layer_actions")
        tap("action_duplicate")
        saved { it.layers.size == 2 && it.layers.last().name.endsWith(" copy") }
        val top = { ProjectDoc(ProjectStore(app).load(id)).layers.last().id }
        val d = app.resources.displayMetrics.density
        // Rows start under the 30 dp ruler and are 44 dp high. Hold the top row's handle and drag down one row.
        for ((label, x) in listOf("handle" to -20f * d, "empty row" to 70f * d)) {
            val before = top()
            compose.onNodeWithTag("timeline").performTouchInput {
                val px = if (x < 0) width + x else x
                down(Offset(px, 52f * d))
                advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
                repeat(4) { moveBy(Offset(0f, 11f * d)) }
                up()
            }
            log("geometry.txt", "reorder by $label")
            saved { it.layers.last().id != before }
            tap("undo")
            saved { it.layers.last().id == before }
        }
        screenshot("layers")
    }

    @Test fun projectSettingsApplyLive() {
        open()
        tap("project_settings")
        compose.onNodeWithTag("aspect_1:1").performScrollTo().performClick()
        saved { it.width == it.height }
        compose.onNodeWithTag("frame_rate").performScrollTo().performClick()
        tap("fps_60")
        saved { it.fps == 60.0 }
        compose.onNodeWithTag("advanced").performScrollTo().performClick()
        compose.onNodeWithTag("safe_zones").performScrollTo().performClick()
        saved { it.safeZones }
        screenshot("sheet_project_advanced")
        back("sheet_PROJECT", "editor")
    }

    @Test fun customSizeLimitsAndColourPicker() {
        open()
        tap("project_settings")
        compose.onNodeWithTag("aspect_custom").performScrollTo().performClick()
        compose.await("customSize")
        compose.onNodeWithTag("canvas_width").performTextReplacement("8")
        compose.onNodeWithText("OK").performClick()
        compose.await("customSize")  // out of range: stays open
        compose.onNodeWithTag("canvas_width").performTextReplacement("640")
        compose.onNodeWithTag("canvas_height").performTextReplacement("360")
        compose.onNodeWithText("OK").performClick()
        saved { it.width == 640 && it.height == 360 }
        compose.onNodeWithTag("background").performScrollTo().performClick()
        tap("bg_custom")
        compose.await("customColour")
        screenshot("colour_picker")
    }

    @Test fun newProjectSheetShapes() {
        tap("newProject")
        tap("add_project")
        compose.await("newProjectSheet")
        screenshot("sheet_new_project")
        compose.onNodeWithTag("aspect_9:16").performScrollTo().performClick()
        compose.onNodeWithTag("createProject").performScrollTo().performClick()
        compose.await("editor")
        screenshot("new_project_portrait")
        assertTrue(ProjectStore(app).list().any { ProjectDoc(ProjectStore(app).load(it.id)).let { d -> d.width == 1080 && d.height == 1920 } })
    }

    @Test fun versionHistorySaveAndRestore() {
        open()
        tap("project_settings")
        compose.onNodeWithTag("version_history").performScrollTo().performClick()
        compose.await("sheet_VERSIONS")
        tap("save_version")
        compose.await("restore_version")
        screenshot("versions")
        back("sheet_VERSIONS", "editor")
    }

    @Test fun menusAndSheetsCloseOnBackFirst() {
        open()
        compose.onNodeWithTag("time_tag").performTouchInput { longClick() }
        back("marker_menu", "editor")
        compose.onNodeWithTag("play").performTouchInput { longClick() }
        screenshot("play_menu")
        back("play_menu", "editor")
        tap("project_settings")
        back("sheet_PROJECT", "editor")
        tap("grid_menu")
        back("sheet_GRID", "editor")
    }

    @Test fun loopPlaybackWraps() {
        open()
        compose.onNodeWithTag("play").performTouchInput { longClick() }
        tap("menu_loop")
        saved { it.loop }
        screenshot("loop_play")
        tap("play")
        val length = doc().duration
        SystemClock.sleep((length * 1000).toLong() + 2500)
        screenshot("loop_pause")
        // Still playing after more than the whole length: it wrapped instead of stopping.
        val description = compose.onNodeWithTag("play").fetchSemanticsNode().config.toString()
        assertTrue(description, description.contains("Pause, looping"))
        tap("play")
    }

    /** No control may be cut off, on the narrowest screen tried here. */
    @Test fun controlsFitANarrowPhone() {
        try {
            device.executeShellCommand("wm density 540")
            open()
            SystemClock.sleep(600)
            val width = bounds("control_bar").width
            for (tag in listOf("undo", "redo", "grid_menu", "skip_back", "prev_frame", "play", "next_frame", "skip_forward", "layer_actions", "preview_res", "zoom_fit")) {
                val b = bounds(tag)
                log("geometry.txt", "narrow $tag ${b.left}..${b.right} of $width")
                assertTrue(tag, b.left >= 0 && b.right <= width + 1 && b.width > 20)
            }
            screenshot("control_bar_narrow")
        } finally {
            device.executeShellCommand("wm density reset")
        }
    }

    @Test fun transparentBackgroundFromSettings() {
        // A portrait canvas leaves background visible above the 16:9 clip.
        ProjectStore(app).save(id, doc().chooseCanvas(1080, 1920, 30.0))
        open()
        tap("project_settings")
        compose.onNodeWithTag("background").performScrollTo().performClick()
        tap("bg_Transparent")
        saved { it.background ushr 24 == 0 }
        screenshot("sheet_project_settings")
        back("sheet_PROJECT", "editor")
        screenshot("transparent_preview")
        // Near the top of the canvas only the checkerboard can be showing: light or dark grey.
        val canvas = compose.onNodeWithTag("canvas", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val shot = instrumentation.uiAutomation.takeScreenshot()
        val seen = (1..40).map { i ->
            val p = shot.getPixel((canvas.left + canvas.width * i / 41).toInt(), (canvas.top + canvas.height * 0.08f).toInt())
            assertTrue("pixel ${Integer.toHexString(p)}", abs(Color.red(p) - Color.blue(p)) < 8)
            if (Color.red(p) > 128) 1 else 0
        }
        assertTrue("two shades of grey: $seen", seen.toSet().size == 2)
        // The clip must still be drawn over the checkerboard, in the middle of the portrait canvas.
        try {
            compose.waitUntil(15_000) {
                val now = instrumentation.uiAutomation.takeScreenshot()
                (1..20).any { i ->
                    val p = now.getPixel((canvas.left + canvas.width * i / 21).toInt(), (canvas.top + canvas.height * 0.47f).toInt())
                    abs(Color.red(p) - Color.blue(p)) > 60
                }
            }
        } catch (e: Throwable) {
            // Say what the preview was doing: frames received, decoder, render time.
            compose.onNodeWithTag("grid_menu").performTouchInput { longClick() }
            android.os.SystemClock.sleep(1500)
            val stats = compose.onNodeWithTag("debug", useUnmergedTree = true).fetchSemanticsNode()
                .config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString { it.text }
            screenshot("transparent_failed")
            throw AssertionError("clip not drawn; preview said: $stats", e)
        }
    }

    @Test fun galleryOverlaysCloseOnBack() {
        tap("openSettings")
        tap("openAbout")
        compose.onNodeWithTag("version_row").performTouchInput { longClick() }
        back("debug_menu", "about")
        compose.onNodeWithTag("version_row").performTouchInput { longClick() }
        tap("open_gallery")
        compose.await("gallery")
        screenshot("gallery_top")
        for ((button, shown) in listOf("gallery_sheet_open" to "gallery_sheet", "gallery_dialog_open" to "gallery_dialog", "gallery_menu_open" to "gallery_menu")) {
            compose.onNodeWithTag(button).performScrollTo()
            screenshot("gallery_before_$shown")
            tap(button)
            screenshot(shown)
            back(shown, "gallery")
        }
        back("gallery", "about")
    }
}
