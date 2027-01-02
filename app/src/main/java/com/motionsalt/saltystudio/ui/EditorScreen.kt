package com.motionsalt.saltystudio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.design.*

/** Panels that open as bottom sheets. Back or a swipe closes the sheet, never the editor. */
enum class Panel(val label: String, val icon: Int) {
    MEDIA("Media", R.drawable.ic_movie),
    EFFECTS("Effects", R.drawable.ic_auto_fix_high),
    TEXT("Text", R.drawable.ic_title),           // PLACEHOLDER: text layers, later prompt
    AUDIO("Audio", R.drawable.ic_music_note),    // PLACEHOLDER: audio mixing, later prompt
    SPEED("Speed", R.drawable.ic_speed),         // PLACEHOLDER: speed ramps, later prompt
    EXPORT("Export", R.drawable.ic_upload),
    PROPERTIES("Clip", R.drawable.ic_tune),
}

/** The editor's areas, top to bottom: preview, control bar, timeline header, timeline, tool bar. */
@Composable
fun EditorScreen(projectId: String, onBack: () -> Unit, openExport: Boolean = false) {
    val vm: EditorViewModel = viewModel()
    LaunchedEffect(projectId) { vm.open(projectId) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.preview.pause(); vm.saveNow(); vm.snapshot() }
    var panel by remember { mutableStateOf(if (openExport) Panel.EXPORT else null) }
    var settings by remember { mutableStateOf(false) }
    var gridPanel by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var debug by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.import(it) }
    val import = { picker.launch(arrayOf("video/*")) }
    val view = LocalView.current
    DisposableEffect(vm.playing, vm.export is ExportState.Running) {
        view.keepScreenOn = vm.playing || vm.export is ExportState.Running
        onDispose { view.keepScreenOn = false }
    }
    val doc = vm.doc

    SaltyScreen(
        "editor", doc.name, onBack, R.drawable.ic_arrow_back,
        titleModifier = Modifier.testTag("title").clickable { renaming = true },
        actions = {
            IconAction(R.drawable.ic_settings, "Project settings", { settings = true }, Modifier.testTag("project_settings"), enabled = vm.loadError == null)
            SaltyButton("Export", { panel = Panel.EXPORT }, Modifier.padding(end = Space.s).testTag("export_action"), ButtonKind.TONAL, vm.loadError == null)
        },
        toast = vm.message, onToastShown = { vm.message = null },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PreviewArea(vm, zoom, { zoom = it }, debug, import, Modifier.weight(1f))
            ControlBar(vm, { gridPanel = true }, { debug = !debug }, { zoom = 1f })
            Timeline(
                doc, vm.position, vm.selection,
                onScrubStart = vm.preview::beginScrub,
                onScrub = { vm.preview.seek(it) },
                onScrubEnd = vm.preview::endScrub,
                onSelect = { vm.selection = it },
                onToggleVisible = vm::toggleLayerVisible,
                onMove = vm::moveLayer,
                onMoveEnd = vm::endReorder,
                onToggleMarker = vm::toggleMarker,
                onMarkerColor = vm::pickMarkerColor,
                modifier = Modifier.fillMaxWidth().height(200.dp),
            )
            ToolBar(vm.selectedClip != null) { panel = it }
        }
    }

    panel?.let { open ->
        SaltySheet(open.label, "sheet_${open.name}", { panel = null; vm.clearExport() }) {
            when (open) {
                Panel.MEDIA -> MediaBin(vm, import)
                Panel.EFFECTS, Panel.PROPERTIES -> ClipProperties(vm)
                Panel.EXPORT -> ExportPanel(vm)
                Panel.TEXT -> SaltyText("Text layers are not available yet.")
                Panel.AUDIO -> SaltyText("Audio tools are not available yet. Clip audio plays and exports.")
                Panel.SPEED -> SaltyText("Speed controls are not available yet.")
            }
        }
    }
    if (settings) ProjectSettingsSheet(vm) { settings = false }
    if (gridPanel) SaltySheet("Grid", "sheet_GRID", { gridPanel = false }) {
        val grid = doc.grid
        SwitchRow("Show grid", grid.on, { vm.setGrid(grid.copy(on = it)) }, "grid_switch")
        Stepper("Cells", grid.cells, 2..64, { vm.setGrid(grid.copy(cells = it)) }, "grid_cells")
        ColorPicker(grid.color, { vm.setGrid(grid.copy(color = it)) })
    }
    if (renaming) {
        var name by remember { mutableStateOf(doc.name) }
        SaltyDialog("Rename project", "renameDialog", "Rename", { vm.rename(name); renaming = false }, { renaming = false }) {
            SaltyTextField(name, { name = it }, "Name")
        }
    }
}

@Composable
private fun ToolBar(clipSelected: Boolean, onOpen: (Panel) -> Unit) {
    BarSurface {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(Space.xs), Arrangement.SpaceEvenly) {
            for (tool in Panel.entries) {
                if (tool == Panel.PROPERTIES && !clipSelected) continue
                val tag = if (tool == Panel.PROPERTIES) "properties" else "tool_${tool.name}"
                ToolButton(tool.icon, tool.label, { onOpen(tool) }, Modifier.widthIn(min = 60.dp).testTag(tag))
            }
        }
    }
}

@Composable
private fun MediaBin(vm: EditorViewModel, import: () -> Unit) {
    SaltyButton("Import video", import, Modifier.fillMaxWidth().testTag("import_media"))
    if (vm.doc.media.isEmpty()) SaltyText("Nothing imported yet.")
    for (m in vm.doc.media) {
        val i = m.info
        ListRow(
            m.name,
            subtitle = "%d x %d, %.0f fps, %s, %s%s".format(i.optInt("width"), i.optInt("height"), i.optDouble("fps", 0.0), timecode(i.optDouble("duration", 0.0)), i.optString("codec").substringAfter('/'), if (i.optBoolean("hdr")) ", HDR" else ""),
        ) { IconAction(R.drawable.ic_add, "Add to timeline", { vm.addToTimeline(m.id) }) }
    }
}

@Composable
private fun ClipProperties(vm: EditorViewModel) {
    val clip = vm.selectedClip?.let { vm.doc.clip(it) }
        ?: vm.doc.clips.firstOrNull { vm.position >= it.start && vm.position < it.end }
    if (clip == null) {
        SaltyText("Put the playhead on a clip, or tap a clip, to edit it.")
        return
    }
    SaltyText(vm.doc.media(clip.mediaId)?.name.orEmpty())
    val params = clip.effects["brightness_contrast"].orEmpty()
    for ((id, label) in listOf("brightness" to "Brightness", "contrast" to "Contrast")) {
        val value = params[id] ?: 0f
        SaltyText("$label  %+d".format((value * 100).toInt()), kind = TextKind.LABEL)
        SaltySlider(value, { vm.setEffectParam(clip.id, id, it) }, Modifier.testTag("slider_$id"), -1f..1f, vm::endEffectDrag)
    }
    SaltyButton("Duplicate layer", { vm.duplicateClip(clip.id) }, Modifier.testTag("duplicate_layer"), ButtonKind.OUTLINED)
    SaltyButton("Delete clip", { vm.deleteClip(clip.id) }, Modifier.testTag("delete_clip"), ButtonKind.OUTLINED)
}
