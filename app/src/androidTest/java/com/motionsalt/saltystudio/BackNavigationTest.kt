package com.motionsalt.saltystudio

import android.os.SystemClock
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Every route, sheet, dialog and picker: back closes exactly that and nothing else. */
@RunWith(AndroidJUnit4::class)
class BackNavigationTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            cleanApp()
            projectWith("Clip project", "bars.mp4")
        }
    }).around(compose)

    private fun back() {
        compose.waitForIdle()
        SystemClock.sleep(500)
        device.pressBack()
        compose.waitForIdle()
    }

    private fun tap(tag: String) {
        compose.await(tag)
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    /** After back, [gone] has closed, [stays] is shown and the app is still in front. */
    private fun backCloses(gone: String, stays: String) {
        compose.await(gone)
        back()
        compose.await(gone, present = false)
        compose.await(stays)
        assertTrue(compose.activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    private fun openProject() {
        compose.onNodeWithText("Clip project").performClick()
        compose.await("editor")
    }

    @Test fun homeDialogs() {
        tap("newProject")
        tap("add_project")
        backCloses("newProjectSheet", "home")
        tap("card_menu")
        tap("card_delete")
        backCloses("deleteDialog", "home")
    }

    @Test fun settingsAndAbout() {
        tap("openSettings")
        tap("openAbout")
        backCloses("about", "settings")
        backCloses("settings", "home")
    }

    @Test fun newProjectEditorReturnsHome() {
        tap("newProject")
        tap("add_project")
        compose.await("createProject")
        compose.onNodeWithTag("createProject").performScrollTo().performClick()
        compose.await("editor")
        backCloses("editor", "home")
    }

    @Test fun everyEditorSheetAndDialog() {
        openProject()
        for (tool in listOf("MEDIA", "EFFECTS", "TEXT", "AUDIO", "SPEED", "EXPORT")) {
            compose.onNodeWithTag("tool_$tool").performScrollTo().performClick()
            backCloses("sheet_$tool", "editor")
        }
        tap("export_action")
        backCloses("sheet_EXPORT", "editor")
        tap("title")
        backCloses("renameDialog", "editor")
        // Select the clip under the playhead by tapping the timeline just right of it.
        compose.onNodeWithTag("timeline").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(centerX + 40f, 40.dpToPx()))
            up()
        }
        tap("properties")
        backCloses("sheet_PROPERTIES", "editor")
        compose.onNodeWithTag("grid_menu").performTouchInput { longClick() }
        compose.await("debug")
        backCloses("editor", "home")
    }

    private fun Int.dpToPx() = this * app.resources.displayMetrics.density

    @Test fun systemPickersCloseFirst() {
        openProject()
        tap("tool_MEDIA")
        tap("import_media")
        assertTrue(device.wait(Until.hasObject(By.pkg(java.util.regex.Pattern.compile(".*documentsui.*"))), 15_000))
        SystemClock.sleep(1000)
        device.pressBack()
        assertTrue(device.wait(Until.hasObject(By.pkg(app.packageName)), 15_000))
        compose.await("sheet_MEDIA")
        backCloses("sheet_MEDIA", "editor")
        backCloses("editor", "home")
        tap("newProject")
        tap("importPackage")
        assertTrue(device.wait(Until.hasObject(By.pkg(java.util.regex.Pattern.compile(".*documentsui.*"))), 15_000))
        SystemClock.sleep(1000)
        device.pressBack()
        assertTrue(device.wait(Until.hasObject(By.pkg(app.packageName)), 15_000))
        compose.await("home")
    }

    @Test fun backFromHomeLeavesTheApp() {
        compose.await("home")
        SystemClock.sleep(500)
        val activity = compose.activity
        device.pressBack()
        val end = SystemClock.uptimeMillis() + 10_000
        while (activity.lifecycle.currentState == Lifecycle.State.RESUMED && SystemClock.uptimeMillis() < end) SystemClock.sleep(100)
        assertNotEquals(Lifecycle.State.RESUMED, activity.lifecycle.currentState)
    }
}
