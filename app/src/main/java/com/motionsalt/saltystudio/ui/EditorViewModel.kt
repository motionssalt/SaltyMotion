package com.motionsalt.saltystudio.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.motionsalt.saltystudio.data.Prefs
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.engine.NativeEngine
import com.motionsalt.saltystudio.export.ExportCancelled
import com.motionsalt.saltystudio.export.ExportJobs
import com.motionsalt.saltystudio.export.ExportRequest
import com.motionsalt.saltystudio.export.ExportResult
import com.motionsalt.saltystudio.media.MediaProbe
import com.motionsalt.saltystudio.media.ProxyManager
import com.motionsalt.saltystudio.model.skipTarget
import com.motionsalt.saltystudio.model.PreviewRes
import com.motionsalt.saltystudio.model.Grid
import com.motionsalt.saltystudio.model.History
import com.motionsalt.saltystudio.model.Marker
import com.motionsalt.saltystudio.model.markerAt
import com.motionsalt.saltystudio.model.stepFrame
import com.motionsalt.saltystudio.model.ProjectDoc
import com.motionsalt.saltystudio.model.*
import com.motionsalt.saltystudio.preview.PreviewController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

sealed interface ExportState {
    data object Idle : ExportState
    data class Running(val progress: Float) : ExportState
    data class Done(val result: ExportResult) : ExportState
    data class Failed(val message: String) : ExportState
}

class EditorViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ProjectStore(app)
    var autoScale by mutableStateOf(1f); private set
    val prefs = Prefs(app)
    private var id: String? = null
    private var history = History(ProjectDoc.create("Untitled"))
    var doc by mutableStateOf(history.current); private set
    var canUndo by mutableStateOf(false); private set
    var canRedo by mutableStateOf(false); private set
    var position by mutableDoubleStateOf(0.0); private set
    var playing by mutableStateOf(false); private set
    var selection by mutableStateOf(emptySet<String>())
    var selectedClip: String?
        get() = selection.singleOrNull()
        set(value) { selection = setOfNotNull(value) }
    private var copied by mutableStateOf(emptyList<String>())
    private var copiedStyle by mutableStateOf<String?>(null)
    val canPaste get() = copied.isNotEmpty()
    val canPasteStyle get() = copiedStyle != null && selection.isNotEmpty()
    var loadError by mutableStateOf<String?>(null); private set
    var playbackError by mutableStateOf<String?>(null); private set
    var message by mutableStateOf<String?>(null)
    var importing by mutableStateOf(false); private set
    var export by mutableStateOf<ExportState>(ExportState.Idle); private set
    private val cancel = AtomicBoolean(false)
    private var autosave: Job? = null
    private var dirty = false
    private val versions = versionStore(app)
    private var lastSnapshot = System.currentTimeMillis()
    val projectId get() = id.orEmpty()

    /** Keeps the current state: on leaving, before export or a large deletion, and every few minutes of editing. */
    fun snapshot() {
        val projectId = id ?: return
        if (loadError != null) return
        lastSnapshot = System.currentTimeMillis()
        runCatching { versions.snapshot(projectId, doc.json) }
    }

    fun restore(json: String) = change(ProjectDoc(json))

    private val proxies: ProxyManager = ProxyManager(app) { preview.setProject(doc, force = true) }
    val preview: PreviewController = PreviewController(
        app, { proxies.proxyFor(it) }, { position = it }, { playing = it }, { playbackError = it }, { autoScale = it },
    )
    val proxiesPending get() = proxies.pending

    fun open(projectId: String) {
        if (id == projectId) return
        id = projectId
        val text = runCatching { store.load(projectId) }.getOrNull()
        val problem = if (text == null) "The project file is missing." else NativeEngine.check(text)
        if (problem != null) {
            // Leave the file untouched: nothing is saved while loadError is set.
            loadError = "This project cannot be opened: $problem"
            return
        }
        history = History(ProjectDoc(text!!))
        refresh(save = false)
        doc.media.forEach { m ->
            val info = m.info
            if (info.has("width")) proxies.request(
                m.uri,
                com.motionsalt.saltystudio.media.MediaInfo(info.optInt("width"), info.optInt("height"), 0.0, 0.0, "", 0, 0, false),
            )
        }
    }

    private fun refresh(save: Boolean = true) {
        doc = history.current
        canUndo = history.canUndo
        canRedo = history.canRedo
        if (selection.any { doc.clip(it) == null }) selection = selection.filter { doc.clip(it) != null }.toSet()
        playbackError = null
        preview.setProject(doc)
        if (save) {
            dirty = true
            autosave?.cancel()
            autosave = viewModelScope.launch {
                delay(600)
                saveNow()
                if (System.currentTimeMillis() - lastSnapshot > 5 * 60_000) snapshot()
            }
        }
    }

    fun saveNow() {
        val projectId = id ?: return
        if (!dirty || loadError != null) return
        runCatching { store.save(projectId, doc) }.onSuccess { dirty = false }.onFailure { message = "Could not save: ${it.message}" }
    }

    private fun change(next: ProjectDoc, mergeKey: String? = null) {
        if (loadError != null) return
        history.push(next, mergeKey)
        refresh()
    }

    fun setGrid(g: Grid) = change(doc.setGrid(g), mergeKey = "grid")
    fun cyclePreviewRes() = change(doc.setPreviewRes(doc.previewRes.next()))
    fun setPreviewRes(r: PreviewRes) = change(doc.setPreviewRes(r))
    fun setSafeZones(on: Boolean) = change(doc.setSafeZones(on))
    fun setRowHeight(dp: Int) = change(doc.setRowHeight(dp))
    fun toggleLoop() = change(doc.setLoop(!doc.loop))
    fun toggleMarker() = change(doc.toggleMarker(position))
    fun skip(direction: Int) {
        preview.pause()
        preview.seek(skipTarget(doc.markers, position, direction, doc.fps, doc.duration), true)
    }
    fun selectAll() { selection = doc.layers.filter { !it.locked }.map { it.id }.toSet() }
    fun duplicateSelection() { change(doc.duplicateLayers(selection)); selection = emptySet() }
    fun copySelection() {
        copied = doc.copyLayers(selection)
        copiedStyle = doc.layers.lastOrNull { it.id in selection }?.let { doc.styleOf(it.id) }
        message = if (copied.size == 1) "Layer copied" else "${copied.size} layers copied"
    }
    fun paste() { change(doc.pasteLayers(copied, position)); selection = emptySet() }
    fun pasteStyle() { copiedStyle?.let { change(doc.pasteStyle(selection, it)) } }
    fun savePreset() {
        val id = selection.singleOrNull() ?: return
        val style = doc.styleOf(id) ?: return
        prefs.addPreset(doc.clip(id)?.name?.ifBlank { null } ?: "Preset", style)
        message = "Preset saved"
    }
    fun moveLayer(anchor: String, row: Int) = change(doc.moveLayers(selection, anchor, row), mergeKey = "reorder")
    fun endReorder() = history.endMerge()
    /** Sets the colour of new markers and recolours the one under the playhead. */
    fun pickMarkerColor(argb: Int) {
        var next = doc.setMarkerColor(argb)
        markerAt(next.markers, position, next.fps)?.let { next = next.recolorMarker(it, argb) }
        change(next)
    }
    fun setBackground(argb: Int) = change(doc.setBackground(argb), mergeKey = "background")
    fun setCanvas(w: Int, h: Int, fps: Double) = change(doc.chooseCanvas(w, h, fps))
    fun step(direction: Int) {
        preview.pause()
        preview.seek(stepFrame(position, direction, doc.fps, doc.duration), true)
    }

    fun undo() { history.undo(); refresh() }
    fun redo() { history.redo(); refresh() }
    fun rename(name: String) { if (name.isNotBlank()) change(doc.rename(name.trim())) }
    fun deleteClip(clipId: String) = change(doc.removeClip(clipId))
    fun duplicateClip(clipId: String) {
        val copy = ProjectDoc.newId("c")
        change(doc.duplicateLayer(clipId, copy))
        selectedClip = copy
    }
    fun toggleLayerVisible(id: String) { doc.clip(id)?.let { change(doc.setHidden(id, !it.hidden)) } }
    fun setEffectParam(clipId: String, param: String, value: Float) =
        change(doc.setEffectParam(clipId, "brightness_contrast", param, value), mergeKey = "$clipId/$param")
    fun endEffectDrag() = history.endMerge()

    fun split() { change(doc.splitLayers(selection, position)); selection = emptySet() }
    fun trim(atStart: Boolean) = change(doc.trimLayers(selection, position, atStart))
    fun deleteSelection() { snapshot(); change(doc.removeLayers(selection)) }
    fun renameLayer(id: String, name: String) { if (name.isNotBlank()) change(doc.renameLayer(id, name.trim())) }
    fun setMuted(id: String, muted: Boolean) = change(doc.setLayerMuted(id, muted))
    fun setSpeed(id: String, speed: Double) = change(doc.setLayerSpeed(id, speed))
    fun setTransform(id: String, t: LayerTransform) = change(doc.setTransform(id, t), mergeKey = "$id/transform")
    fun fit(id: String, fill: Boolean) {
        val clip = doc.clip(id) ?: return
        val info = doc.media(clip.mediaId)?.info
        val scale = if (fill) fillScale(doc.width, doc.height, info?.optInt("width") ?: 0, info?.optInt("height") ?: 0) else 1f
        change(doc.setTransform(id, doc.transformOf(id).copy(x = 0f, y = 0f, scale = scale)))
    }
    fun addText(text: String) {
        if (text.isBlank()) return
        val id = ProjectDoc.newId("c")
        change(doc.addText(id, text.trim(), position))
        selectedClip = id
    }

    fun toggleLock(id: String) { doc.clip(id)?.let { change(doc.setLocked(id, !it.locked)) } }
    fun setLayerColor(id: String, argb: Int?) = change(doc.setLayerColor(id, argb))

    fun addToTimeline(mediaId: String) {
        val duration = doc.media(mediaId)?.info?.optDouble("duration", 0.0) ?: return
        if (duration <= 0) return
        change(if (doc.media(mediaId)?.info?.optInt("width") == 0) doc.addAudio(mediaId, duration, position) else doc.appendClip(mediaId, duration))
    }

    fun import(uris: List<Uri>) {
        if (uris.isEmpty() || loadError != null) return
        val context = getApplication<Application>()
        importing = true
        viewModelScope.launch {
            val failures = mutableListOf<String>()
            for (uri in uris) {
                runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                val result = withContext(Dispatchers.IO) {
                    runCatching { MediaProbe.name(context, uri) to MediaProbe.read(context, uri) }
                }
                result.onSuccess { (name, info) ->
                    val next = doc
                    val mediaId = ProjectDoc.newId("m")
                    val added = next.addMedia(mediaId, name, uri.toString(), info.toJson())
                    val sound = info.width == 0
                    change(if (sound) added.addAudio(mediaId, info.duration, position) else added.appendClip(mediaId, info.duration))
                    if (info.hdr) message = "$name is HDR. Colours may look different: HDR is not supported yet."
                    if (!sound) proxies.request(uri.toString(), info)
                }.onFailure { failures += "${MediaProbe.name(context, uri)}: ${it.message}" }
            }
            if (failures.isNotEmpty()) message = failures.joinToString("\n")
            importing = false
        }
    }

    fun startExport(request: ExportRequest) {
        if (export is ExportState.Running) return
        val context = getApplication<Application>()
        preview.pause()
        saveNow()
        snapshot()
        cancel.set(false)
        export = ExportState.Running(0f)
        val snapshot = doc
        viewModelScope.launch {
            export = withContext(Dispatchers.Default) {
                try {
                    var last = 0f
                    ExportState.Done(ExportJobs.run(context, snapshot, request, { p ->
                        if (p - last >= 0.01f || p == 1f) {
                            last = p
                            viewModelScope.launch { if (export is ExportState.Running) export = ExportState.Running(p) }
                        }
                    }, cancel::get))
                } catch (e: ExportCancelled) {
                    ExportState.Idle
                } catch (e: Throwable) {
                    android.util.Log.w("SaltyExport", "export failed", e)
                    ExportState.Failed(e.message ?: "Export failed (${e.javaClass.simpleName}).")
                }
            }
        }
    }

    /** Renders the video in segments ahead of time. Cancel pauses: finished segments are kept. */
    fun preExport(settings: com.motionsalt.saltystudio.export.ExportSettings) {
        if (export is ExportState.Running) return
        val context = getApplication<Application>()
        preview.pause()
        saveNow()
        cancel.set(false)
        export = ExportState.Running(0f)
        val snapshot = doc
        viewModelScope.launch {
            val problem = withContext(Dispatchers.Default) {
                runCatching {
                    com.motionsalt.saltystudio.export.PreExport.render(context, snapshot, settings, { p ->
                        viewModelScope.launch { if (export is ExportState.Running) export = ExportState.Running(p) }
                    }, cancel::get)
                }.exceptionOrNull()
            }
            export = ExportState.Idle
            message = when (problem) {
                null -> "Pre-export ready"
                is ExportCancelled -> "Pre-export paused. Finished parts are kept."
                else -> "Pre-export failed: ${problem.message}"
            }
        }
    }

    fun cancelExport() = cancel.set(true)
    fun clearExport() { if (export !is ExportState.Running) export = ExportState.Idle }

    override fun onCleared() {
        saveNow()
        snapshot()
        cancel.set(true)
        proxies.cancel()
        preview.release()
    }
}
