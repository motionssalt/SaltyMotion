package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.design.*

/**
 * One row above the timeline. Three equal slots on each side keep Play exactly in the middle:
 * undo, redo, grid | marker back, frame back, PLAY, frame forward, marker forward | layer actions, resolution, fit.
 */
@Composable
fun ControlBar(vm: EditorViewModel, onGrid: () -> Unit, onDebug: () -> Unit, onFit: () -> Unit, onPreExport: () -> Unit, modifier: Modifier = Modifier) {
    val doc = vm.doc
    var playMenu by remember { mutableStateOf(false) }
    var actions by remember { mutableStateOf(false) }
    BarSurface(modifier.fillMaxWidth().testTag("control_bar")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val slot = Modifier.weight(1f)
            IconAction(R.drawable.ic_undo, "Undo", vm::undo, slot.testTag("undo"), enabled = vm.canUndo)
            IconAction(R.drawable.ic_redo, "Redo", vm::redo, slot.testTag("redo"), enabled = vm.canRedo)
            Box(slot, Alignment.Center) {
                HoldIconAction(R.drawable.ic_grid, "Grid settings", onGrid, onDebug, Modifier.testTag("grid_menu"))
            }
            IconAction(R.drawable.ic_skip_previous, "Previous marker", { vm.skip(-1) }, slot.testTag("skip_back"))
            RepeatIconAction(R.drawable.ic_frame_back, "Previous frame", { vm.step(-1) }, slot.testTag("prev_frame"))
            Box(Modifier.weight(1.4f), Alignment.Center) {
                val icon = when {
                    vm.playing && doc.loop -> R.drawable.ic_loop_pause
                    vm.playing -> R.drawable.ic_pause
                    doc.loop -> R.drawable.ic_loop_play
                    else -> R.drawable.ic_play_arrow
                }
                val label = (if (vm.playing) "Pause" else "Play") + if (doc.loop) ", looping" else ""
                PlayButton(icon, label, { if (vm.playing) vm.preview.pause() else vm.preview.play() }, { playMenu = true }, Modifier.testTag("play"))
                SaltyMenu(playMenu, { playMenu = false }, listOf(
                    MenuEntry(if (doc.loop) "Loop: on" else "Loop: off", "menu_loop") { vm.toggleLoop() },
                    MenuEntry("Pre-export", "menu_pre_export", enabled = doc.clips.isNotEmpty()) { onPreExport() },
                ), "play_menu")
            }
            RepeatIconAction(R.drawable.ic_frame_forward, "Next frame", { vm.step(1) }, slot.testTag("next_frame"))
            IconAction(R.drawable.ic_skip_next, "Next marker", { vm.skip(1) }, slot.testTag("skip_forward"))
            Box(slot, Alignment.Center) {
                IconAction(R.drawable.ic_layer_actions, "Layer actions", { actions = true }, Modifier.testTag("layer_actions"))
                val some = vm.selection.isNotEmpty()
                SaltyMenu(
                    actions, { actions = false },
                    listOf(
                        MenuEntry("Select all", "action_select_all", enabled = doc.layers.isNotEmpty()) { vm.selectAll() },
                        MenuEntry("Duplicate", "action_duplicate", enabled = some) { vm.duplicateSelection() },
                        MenuEntry("Save preset", "action_save_preset", enabled = vm.selection.size == 1) { vm.savePreset() },
                        MenuEntry("Copy layer", "action_copy", enabled = some) { vm.copySelection() },
                        MenuEntry("Paste layer", "action_paste", enabled = vm.canPaste) { vm.paste() },
                        MenuEntry("Paste style", "action_paste_style", enabled = vm.canPasteStyle) { vm.pasteStyle() },
                    ),
                    "actions_menu",
                )
            }
            ValueAction(doc.previewRes.label, "Preview resolution ${doc.previewRes.label}", vm::cyclePreviewRes, slot.testTag("preview_res"))
            IconAction(R.drawable.ic_fit, "Fit preview", onFit, slot.testTag("zoom_fit"))
        }
    }
}
