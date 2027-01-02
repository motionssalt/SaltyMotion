package com.motionsalt.saltystudio

import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.media.MediaProbe
import com.motionsalt.saltystudio.media.Waveforms
import com.motionsalt.saltystudio.model.ProjectDoc
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LayerStateUiTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private var uri = ""

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            cleanApp()
            val id = projectWith("Sound", "bars.mp4")
            val store = ProjectStore(app)
            val file = Uri.fromFile(asset("media/tone.m4a"))
            uri = file.toString()
            val info = MediaProbe.read(app, file)
            store.save(id, ProjectDoc(store.load(id)).addMedia("s", "tone", uri, info.toJson()).addAudio("s", info.duration, 0.0, "a"))
        }
    }).around(compose)

    private fun doc(): ProjectDoc {
        val store = ProjectStore(app)
        return ProjectDoc(store.load(store.list().single().id))
    }

    private fun saved(condition: (ProjectDoc) -> Boolean) =
        compose.waitUntil(15_000) { runCatching { condition(doc()) }.getOrDefault(false) }

    @Test fun waveformAndLock() {
        compose.onNodeWithText("Sound").performClick()
        compose.await("editor")
        compose.waitUntil(20_000) { (Waveforms.get(uri)?.maxOrNull() ?: 0f) > 0.05f }
        screenshot("audio_waveform")
        // The top row is the sound layer: select it on its clip, right of the playhead.
        compose.onNodeWithTag("timeline").performTouchInput { click(Offset(width * 0.65f, (30 + 22) * density)) }
        compose.await("layer_menu")
        compose.onNodeWithTag("layer_menu").performClick()
        compose.await("layer_lock")
        compose.onNodeWithTag("layer_lock").performClick()
        saved { it.clip("a")?.locked == true }
        compose.onNodeWithTag("layer_delete").performClick()
        compose.waitForIdle()
        saved { it.layers.size == 2 }
        screenshot("audio_locked")
    }

    @Test fun holdThePillAndDragSelectsARange() {
        compose.onNodeWithText("Sound").performClick()
        compose.await("editor")
        compose.onNodeWithTag("timeline").performTouchInput {
            down(Offset(12 * density, (30 + 22) * density))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            moveBy(Offset(0f, 0f))
            moveTo(Offset(12 * density, (30 + 66) * density))
            up()
        }
        compose.waitForIdle()
        screenshot("multi_select")
        // Both rows are selected if duplicating makes two copies.
        compose.onNodeWithTag("layer_actions").performClick()
        compose.await("action_duplicate")
        compose.onNodeWithTag("action_duplicate").performClick()
        saved { it.layers.size == 4 }
    }
}
