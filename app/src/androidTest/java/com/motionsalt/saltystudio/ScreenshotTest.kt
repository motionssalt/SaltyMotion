package com.motionsalt.saltystudio

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motionsalt.saltystudio.data.Prefs
import com.motionsalt.saltystudio.data.ThemeChoice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun tour(theme: ThemeChoice, all: Boolean) {
        val n = theme.name.lowercase()
        cleanApp()
        Prefs(app).theme = theme
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.await("home")
            screenshot("home_empty_$n")
        }
        projectWith("Beach edit", "bars.mp4", "detail.mp4")
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.await("home")
            screenshot("home_$n")
            if (all) {
                compose.onNodeWithTag("newProject").performClick()
        compose.onNodeWithTag("add_project").performClick()
                compose.await("newProjectSheet")  // otherwise back would land on Home and leave the app
                screenshot("sheet_new_project_$n")
                device.pressBack()
                compose.await("newProjectSheet", present = false)
            }
            compose.onNodeWithText("Beach edit").performClick()
            compose.await("editor")
            android.os.SystemClock.sleep(2500)
            screenshot("editor_$n")
            if (all) for (tool in listOf("MEDIA", "EFFECTS", "TEXT", "AUDIO", "SPEED", "EXPORT")) {
                compose.onNodeWithTag("tool_$tool").performScrollTo().performClick()
                compose.await("sheet_$tool")
                screenshot("sheet_${tool.lowercase()}_$n")
                device.pressBack()
                compose.await("sheet_$tool", present = false)
            }
            device.pressBack()
            compose.await("home")
            compose.onNodeWithTag("openSettings").performClick()
            compose.await("settings")
            screenshot("settings_$n")
            compose.onNodeWithTag("openAbout").performClick()
            compose.await("about")
            screenshot("about_$n")
        }
    }

    @Test fun dark() = tour(ThemeChoice.DARK, true)
    @Test fun light() = tour(ThemeChoice.LIGHT, false)
    @Test fun system() = tour(ThemeChoice.SYSTEM, false)

    @Test fun emptyEditor() {
        cleanApp()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.await("home")
            compose.onNodeWithTag("newProject").performClick()
        compose.onNodeWithTag("add_project").performClick()
            compose.await("createProject")
            compose.onNodeWithTag("createProject").performScrollTo().performClick()
            compose.await("editor")
            screenshot("editor_empty_dark")
        }
    }
}
