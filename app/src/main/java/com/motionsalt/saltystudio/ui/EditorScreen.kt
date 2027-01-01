package com.motionsalt.saltystudio.ui

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.motionsalt.saltystudio.R
import kotlinx.coroutines.delay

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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorScreen(projectId: String, onBack: () -> Unit) {
    val vm: EditorViewModel = viewModel()
    LaunchedEffect(projectId) { vm.open(projectId) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.preview.pause(); vm.saveNow() }
    var panel by remember { mutableStateOf<Panel?>(null) }
    var renaming by remember { mutableStateOf(false) }
    var debug by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.import(it) }
    val import = { picker.launch(arrayOf("video/*")) }
    LaunchedEffect(vm.message) {
        vm.message?.let { snackbar.showSnackbar(it, withDismissAction = true, duration = SnackbarDuration.Long); vm.message = null }
    }
    val view = LocalView.current
    DisposableEffect(vm.playing, vm.export is ExportState.Running) {
        view.keepScreenOn = vm.playing || vm.export is ExportState.Running
        onDispose { view.keepScreenOn = false }
    }
    val doc = vm.doc

    Scaffold(
        modifier = Modifier.testTag("editor"),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(doc.name, Modifier.testTag("title").clickable { renaming = true }, maxLines = 1, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = { SymbolButton(R.drawable.ic_arrow_back, "Back", onClick = onBack) },
                actions = {
                    SymbolButton(R.drawable.ic_undo, "Undo", Modifier.testTag("undo"), vm.canUndo) { vm.undo() }
                    SymbolButton(R.drawable.ic_redo, "Redo", Modifier.testTag("redo"), vm.canRedo) { vm.redo() }
                    FilledTonalButton(onClick = { panel = Panel.EXPORT }, Modifier.padding(end = 8.dp).testTag("export_action"), enabled = vm.loadError == null) { Text("Export") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Preview
            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black).testTag("preview"), Alignment.Center) {
                AndroidView(
                    factory = { context ->
                        SurfaceView(context).apply {
                            holder.addCallback(object : SurfaceHolder.Callback {
                                override fun surfaceCreated(h: SurfaceHolder) = vm.preview.setSurface(h.surface)
                                override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, ht: Int) = vm.preview.surfaceChanged()
                                override fun surfaceDestroyed(h: SurfaceHolder) = vm.preview.setSurface(null)
                            })
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                val error = vm.loadError ?: vm.playbackError
                if (error != null) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.padding(24.dp).testTag("error")) {
                        Text(error, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer, textAlign = TextAlign.Center)
                    }
                } else if (doc.clips.isEmpty() && !vm.importing) {
                    Button(onClick = import, Modifier.testTag("import_empty")) { Text("Import video") }
                }
                if (vm.importing) LoadingIndicator()
                if (debug) DebugOverlay(vm, Modifier.align(Alignment.TopStart))
            }
            // Playback controls
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${timecode(vm.position)} / ${timecode(doc.duration)}",
                    // Long press is the hidden switch for the debug overlay.
                    Modifier.weight(1f).testTag("timecode").combinedClickable(onClick = {}, onLongClick = { debug = !debug }),
                    style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace,
                )
                SymbolButton(R.drawable.ic_skip_previous, "Go to start") { vm.preview.pause(); vm.preview.seek(0.0, true) }
                FilledIconButton(onClick = { if (vm.playing) vm.preview.pause() else vm.preview.play() }, modifier = Modifier.testTag("play"), shapes = IconButtonDefaults.shapes()) {
                    Icon(painterResource(if (vm.playing) R.drawable.ic_pause else R.drawable.ic_play_arrow), if (vm.playing) "Pause" else "Play")
                }
                Box(Modifier.weight(1f), Alignment.CenterEnd) {
                    if (vm.selectedClip != null) SymbolButton(R.drawable.ic_tune, "Clip properties", Modifier.testTag("properties")) { panel = Panel.PROPERTIES }
                }
            }
            Timeline(
                doc, vm.position, vm.selectedClip,
                onScrubStart = vm.preview::beginScrub,
                onScrub = { vm.preview.seek(it) },
                onScrubEnd = vm.preview::endScrub,
                onSelect = { vm.selectedClip = it },
                modifier = Modifier.fillMaxWidth().height(160.dp),
            )
            // Tool bar
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(4.dp), Arrangement.SpaceEvenly) {
                    for (tool in Panel.entries.filter { it != Panel.PROPERTIES }) {
                        Column(
                            Modifier.widthIn(min = 60.dp).clickable { panel = tool }.padding(vertical = 6.dp).testTag("tool_${tool.name}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(painterResource(tool.icon), null)
                            Text(tool.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    panel?.let { open ->
        ModalBottomSheet(onDismissRequest = { panel = null; vm.clearExport() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).testTag("sheet_${open.name}"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(open.label, style = MaterialTheme.typography.titleLarge)
                when (open) {
                    Panel.MEDIA -> MediaBin(vm, import)
                    Panel.EFFECTS, Panel.PROPERTIES -> ClipProperties(vm)
                    Panel.EXPORT -> ExportPanel(vm)
                    Panel.TEXT -> Text("Text layers are not available yet.")
                    Panel.AUDIO -> Text("Audio tools are not available yet. Clip audio plays and exports.")
                    Panel.SPEED -> Text("Speed controls are not available yet.")
                }
            }
        }
    }

    if (renaming) {
        var name by remember { mutableStateOf(doc.name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            modifier = Modifier.testTag("renameDialog"),
            title = { Text("Rename project") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.rename(name); renaming = false }) { Text("Rename") } },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DebugOverlay(vm: EditorViewModel, modifier: Modifier) {
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val s = vm.preview.stats
            text = "render %.0f fps, %.1f ms\nvideo frames %d, dropped %d\ndrift max %d ms, proxies queued %d\n%s".format(
                s.renderFps, s.renderMs, s.videoFrames, s.droppedFrames, s.maxDriftMs, vm.proxiesPending, s.decoder,
            )
            delay(500)
        }
    }
    Text(text, modifier.background(Color(0xB0000000)).padding(6.dp).testTag("debug"), color = Color.White, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
}

@Composable
private fun MediaBin(vm: EditorViewModel, import: () -> Unit) {
    Button(onClick = import, Modifier.fillMaxWidth().testTag("import_media")) { Text("Import video") }
    if (vm.doc.media.isEmpty()) Text("Nothing imported yet.")
    for (m in vm.doc.media) {
        ListItem(
            headlineContent = { Text(m.name, maxLines = 1) },
            supportingContent = {
                val i = m.info
                Text("%d x %d, %.0f fps, %s, %s%s".format(i.optInt("width"), i.optInt("height"), i.optDouble("fps", 0.0), timecode(i.optDouble("duration", 0.0)), i.optString("codec").substringAfter('/'), if (i.optBoolean("hdr")) ", HDR" else ""))
            },
            trailingContent = { SymbolButton(R.drawable.ic_add, "Add to timeline") { vm.addToTimeline(m.id) } },
        )
    }
}

@Composable
private fun ClipProperties(vm: EditorViewModel) {
    val clip = vm.selectedClip?.let { vm.doc.clip(it) }
        ?: vm.doc.clips.firstOrNull { vm.position >= it.start && vm.position < it.end }
    if (clip == null) {
        Text("Put the playhead on a clip, or tap a clip, to edit it.")
        return
    }
    Text(vm.doc.media(clip.mediaId)?.name.orEmpty(), style = MaterialTheme.typography.bodyMedium)
    val params = clip.effects["brightness_contrast"].orEmpty()
    for ((id, label) in listOf("brightness" to "Brightness", "contrast" to "Contrast")) {
        val value = params[id] ?: 0f
        Text("$label  %+d".format((value * 100).toInt()), style = MaterialTheme.typography.labelLarge)
        Slider(value, { vm.setEffectParam(clip.id, id, it) }, Modifier.testTag("slider_$id"), onValueChangeFinished = vm::endEffectDrag, valueRange = -1f..1f)
    }
    OutlinedButton(onClick = { vm.deleteClip(clip.id) }, Modifier.testTag("delete_clip")) { Text("Delete clip") }
}
