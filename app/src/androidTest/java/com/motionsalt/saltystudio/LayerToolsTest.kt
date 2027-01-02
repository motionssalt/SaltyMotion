package com.motionsalt.saltystudio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.model.ProjectDoc
import com.motionsalt.saltystudio.model.transformOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LayerToolsTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            cleanApp()
            projectWith("Layers", "bars.mp4")
        }
    }).around(compose)

    private fun doc(): ProjectDoc {
        val store = ProjectStore(app)
        return ProjectDoc(store.load(store.list().single().id))
    }

    private fun tap(tag: String) {
        compose.await(tag)
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    private fun saved(condition: (ProjectDoc) -> Boolean) =
        compose.waitUntil(15_000) { runCatching { condition(doc()) }.getOrDefault(false) }

    @Test fun addTextThenTransformAndDelete() {
        compose.onNodeWithText("Layers").performClick()
        compose.await("editor")
        compose.onNodeWithTag("tool_TEXT").performScrollTo().performClick()
        compose.await("text_field")
        compose.onNodeWithTag("text_field").performTextInput("Hello")
        tap("add_text")
        saved { it.layers.size == 2 && it.layers.last().kind == "text" }
        tap("layer_transform")
        compose.await("slider_scale")
        compose.onNodeWithTag("slider_scale").performScrollTo().performTouchInput { down(Offset(width * 0.9f, height / 2f)); up() }
        saved { it.transformOf(it.layers.last().id).scale > 2f }
        screenshot("layer_transform")
        device.pressBack()
        compose.await("layer_delete")
        screenshot("layer_selected")
        tap("layer_delete")
        saved { it.layers.size == 1 }
        assertEquals("video", doc().layers.single().kind)
    }
}
