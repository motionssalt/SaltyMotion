package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.design.*
import com.motionsalt.saltystudio.model.MARKER_COLORS
import com.motionsalt.saltystudio.model.markerAt

/** Directly above the timeline: grid, resolution, marker, transport, undo and redo. */
@Composable
fun ControlBar(vm: EditorViewModel, modifier: Modifier = Modifier) {
    val doc = vm.doc
    var markerMenu by remember { mutableStateOf(false) }
    var playMenu by remember { mutableStateOf(false) }
    val here = markerAt(doc.markers, vm.position, doc.fps)
    BarSurface(modifier.fillMaxWidth().testTag("control_bar")) {
        // Every control has a share of the width, so nothing is pushed off a narrow screen.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val slot = Modifier.weight(1f)
            IconAction(R.drawable.ic_grid, if (doc.grid.on) "Hide grid" else "Show grid", { vm.setGrid(doc.grid.copy(on = !doc.grid.on)) }, slot.testTag("grid_toggle"), active = doc.grid.on)
            ValueAction(doc.previewRes.label, "Preview resolution ${doc.previewRes.label}", vm::cyclePreviewRes, slot.testTag("preview_res"))
            Box(slot, Alignment.Center) {
                HoldIconAction(R.drawable.ic_marker, "Add marker, hold for colours", vm::addMarker, { markerMenu = true }, Modifier.testTag("marker"), tint = here?.let { Color(it.color) })
                val entries = MARKER_COLORS.map { (name, argb) -> MenuEntry(name, "marker_$name", icon = null) { vm.pickMarkerColor(argb) } } +
                    MenuEntry("Remove marker here", "marker_remove", enabled = here != null) { here?.let(vm::removeMarker) }
                SaltyMenu(markerMenu, { markerMenu = false }, entries, "marker_menu")
            }
            RepeatIconAction(R.drawable.ic_skip_previous, "Previous frame", { vm.step(-1) }, slot.testTag("prev_frame"))
            Box(Modifier.weight(1.4f), Alignment.Center) {
                val icon = when {
                    vm.playing && doc.loop -> R.drawable.ic_loop_pause
                    vm.playing -> R.drawable.ic_pause
                    doc.loop -> R.drawable.ic_loop_play
                    else -> R.drawable.ic_play_arrow
                }
                val label = (if (vm.playing) "Pause" else "Play") + if (doc.loop) ", looping" else ""
                PlayButton(icon, label, { if (vm.playing) vm.preview.pause() else vm.preview.play() }, { playMenu = true }, Modifier.testTag("play"))
                SaltyMenu(playMenu, { playMenu = false }, listOf(MenuEntry(if (doc.loop) "Loop: on" else "Loop: off", "menu_loop") { vm.toggleLoop() }), "play_menu")
            }
            RepeatIconAction(R.drawable.ic_skip_next, "Next frame", { vm.step(1) }, slot.testTag("next_frame"))
            IconAction(R.drawable.ic_undo, "Undo", vm::undo, slot.testTag("undo"), enabled = vm.canUndo)
            IconAction(R.drawable.ic_redo, "Redo", vm::redo, slot.testTag("redo"), enabled = vm.canRedo)
        }
    }
}

/** Timeline header: time on the left, preview zoom and the grid panel on the right. */
@Composable
fun TimelineHeader(vm: EditorViewModel, zoom: Float, onZoom: (Float) -> Unit, onGridPanel: () -> Unit, onDebug: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.s), verticalAlignment = Alignment.CenterVertically) {
        HoldText("${timecode(vm.position)} / ${timecode(vm.doc.duration)}", onDebug, Modifier.weight(1f).testTag("timecode"))
        IconAction(R.drawable.ic_tune, "Grid settings", onGridPanel, Modifier.testTag("grid_panel"), compact = true)
        SaltyIcon(R.drawable.ic_zoom, "Preview zoom")
        IconAction(R.drawable.ic_remove, "Zoom out", { onZoom((zoom / 1.25f).coerceAtLeast(MIN_ZOOM)) }, Modifier.testTag("zoom_out"), compact = true)
        SaltyText("${(zoom * 100).toInt()}%", Modifier.testTag("zoom_value"), TextKind.CODE)
        IconAction(R.drawable.ic_add, "Zoom in", { onZoom((zoom * 1.25f).coerceAtMost(MAX_ZOOM)) }, Modifier.testTag("zoom_in"), compact = true)
        IconAction(R.drawable.ic_fit, "Fit", { onZoom(1f) }, Modifier.testTag("zoom_fit"), compact = true)
    }
}
