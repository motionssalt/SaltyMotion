package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.design.*
import com.motionsalt.saltystudio.model.*

enum class LayerPanel(val title: String) { OPACITY("Opacity"), TRANSFORM("Transform") }

/** Tools of the one selected layer: split, trim, mute, speed and the option pages that exist. */
@Composable
fun LayerBar(vm: EditorViewModel, id: String, onSpeed: () -> Unit, onOpen: (LayerPanel) -> Unit) {
    val clip = vm.doc.clip(id) ?: return
    BarSurface {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(Space.xs).testTag("layer_bar")) {
            ToolButton(R.drawable.ic_speed, "Speed", onSpeed, Modifier.testTag("layer_speed"))
            ToolButton(R.drawable.ic_layer_actions, "Split", vm::split, Modifier.testTag("layer_split"))
            ToolButton(R.drawable.ic_skip_previous, "Trim start", { vm.trim(true) }, Modifier.testTag("layer_trim_start"))
            ToolButton(R.drawable.ic_skip_next, "Trim end", { vm.trim(false) }, Modifier.testTag("layer_trim_end"))
            ToolButton(R.drawable.ic_music_note, if (clip.muted) "Unmute" else "Mute", { vm.setMuted(id, !clip.muted) }, Modifier.testTag("layer_mute"))
            ToolButton(R.drawable.ic_tune, "Opacity", { onOpen(LayerPanel.OPACITY) }, Modifier.testTag("layer_opacity"))
            ToolButton(R.drawable.ic_grid, "Transform", { onOpen(LayerPanel.TRANSFORM) }, Modifier.testTag("layer_transform"))
        }
    }
}

@Composable
fun LayerPanelContent(vm: EditorViewModel, panel: LayerPanel) {
    val id = vm.selectedClip ?: return
    val t = vm.doc.transformOf(id)
    @Composable
    fun control(label: String, tag: String, value: Float, range: ClosedFloatingPointRange<Float>, shown: String, set: (Float) -> LayerTransform) {
        SaltyText("$label  $shown", kind = TextKind.LABEL)
        SaltySlider(value.coerceIn(range), { vm.setTransform(id, set(it)) }, Modifier.testTag("slider_$tag"), range, vm::endEffectDrag)
    }
    if (panel == LayerPanel.OPACITY) {
        control("Opacity", "opacity", t.opacity, 0f..1f, "${(t.opacity * 100).toInt()}%") { t.copy(opacity = it) }
    } else {
        val w = vm.doc.width.toFloat()
        val h = vm.doc.height.toFloat()
        control("X", "x", t.x, -w..w, "%.0f".format(t.x)) { t.copy(x = it) }
        control("Y", "y", t.y, -h..h, "%.0f".format(t.y)) { t.copy(y = it) }
        control("Scale", "scale", t.scale, 0.1f..5f, "%.2f".format(t.scale)) { t.copy(scale = it) }
        control("Rotation", "rotation", t.rotation, -180f..180f, "%.0f°".format(t.rotation)) { t.copy(rotation = it) }
        SaltyButton("Reset", { vm.setTransform(id, LayerTransform(opacity = t.opacity)); vm.endEffectDrag() }, Modifier.testTag("transform_reset"), ButtonKind.OUTLINED)
    }
}
