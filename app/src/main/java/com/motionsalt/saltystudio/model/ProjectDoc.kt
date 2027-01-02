package com.motionsalt.saltystudio.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Read model of one clip; times are seconds. */
data class Clip(
    val id: String, val mediaId: String, val trackId: String,
    val start: Double, val inPoint: Double, val outPoint: Double, val speed: Double, val volume: Float,
    val effects: Map<String, Map<String, Float>>,
    val kind: String = "video", val name: String = "", val hidden: Boolean = false, val muted: Boolean = false,
    val locked: Boolean = false, val color: Int? = null,
) {
    val duration get() = (outPoint - inPoint) / speed
    val end get() = start + duration
}

data class MediaItemRef(val id: String, val name: String, val uri: String, val path: String, val info: JSONObject)

/** A playback lane derived from the layers: layers of one kind that never overlap, so they can share a decoder. Not saved. */
data class Track(val id: String, val type: String, val muted: Boolean, val hidden: Boolean, val clips: List<Clip>)

/**
 * An immutable view of a project document (docs/PROJECT_FORMAT.md). Edits copy the JSON,
 * so fields written by other tools (for example an AI agent) survive a save.
 */
class ProjectDoc(source: String) {
    val json: String
    private val root = JSONObject(source)

    // Versions 1 and 2 had tracks of clips; version 3 has one list of layers (the same step as the engine's).
    init {
        val version = root.optInt("formatVersion", FORMAT_VERSION)
        json = if (version in 1 until FORMAT_VERSION) {
            val tracks = root.optJSONArray("tracks").objects()
            if (version == 1 && tracks.all { it.optJSONArray("clips").objects().isEmpty() }) {
                root.optJSONObject("canvas")?.put("auto", true)
            }
            val names = root.optJSONArray("media").objects().associate { it.optString("id") to it.optString("name") }
            val layers = JSONArray()
            for (t in tracks) for (c in t.optJSONArray("clips").objects()) {
                c.put("kind", t.optString("type", "video"))
                if (t.optBoolean("hidden")) c.put("hidden", true)
                if (t.optBoolean("muted")) c.put("muted", true)
                if (!c.has("name")) c.put("name", names[c.optString("mediaId")].orEmpty())
                layers.put(c)
            }
            root.remove("tracks")
            root.put("layers", layers).put("formatVersion", FORMAT_VERSION)
            root.toString(2)
        } else source
    }
    val name: String = root.optString("name", "Untitled")
    val width: Int = root.optJSONObject("canvas")?.optInt("width", 1920) ?: 1920
    val height: Int = root.optJSONObject("canvas")?.optInt("height", 1080) ?: 1080
    val fps: Double = root.optJSONObject("canvas")?.optDouble("fps", 30.0) ?: 30.0

    private val canvas = root.optJSONObject("canvas") ?: JSONObject()
    private val editor = root.optJSONObject("editor") ?: JSONObject()
    val background: Int = parseColor(canvas.optString("background"), 0xFF000000.toInt())
    /** The first imported clip decides size and frame rate. */
    val autoCanvas: Boolean = canvas.optBoolean("auto", false)
    val grid: Grid = editor.optJSONObject("grid").let {
        if (it == null) Grid() else Grid(it.optBoolean("on"), it.optInt("cells", 8).coerceIn(2, 64), parseColor(it.optString("color"), Grid().color))
    }
    val safeZones: Boolean = editor.optBoolean("safeZones", false)
    /** Timeline row height in dp. */
    val rowHeight: Int = editor.optInt("rowHeight", 44).coerceIn(36, 72)
    val previewRes: PreviewRes = PreviewRes.of(editor.optString("previewResolution", "full"))
    val loop: Boolean = editor.optBoolean("loop", false)
    val markerColor: Int = parseColor(editor.optString("markerColor"), MARKER_COLORS[0].second)
    val markers: List<Marker> = root.optJSONArray("markers").objects().map {
        Marker(it.optDouble("time", 0.0), parseColor(it.optString("color"), MARKER_COLORS[0].second), it.optString("label"))
    }.sortedBy { it.time }

    val media: List<MediaItemRef> = root.optJSONArray("media").objects().map {
        MediaItemRef(it.getString("id"), it.optString("name"), it.optString("uri"), it.optString("path"), it.optJSONObject("info") ?: JSONObject())
    }

    /** Bottom of the picture first. */
    val layers: List<Clip> = root.optJSONArray("layers").objects().map { c ->
        Clip(
            c.getString("id"), c.optString("mediaId"), "",
            c.optDouble("start", 0.0), c.optDouble("in", 0.0), c.optDouble("out", 0.0), c.optDouble("speed", 1.0),
            c.optDouble("volume", 1.0).toFloat(),
            c.optJSONArray("effects").objects().filter { it.optBoolean("enabled", true) }.associate { e ->
                val params = e.optJSONObject("params") ?: JSONObject()
                e.getString("type") to params.keys().asSequence().associateWith { params.getDouble(it).toFloat() }
            },
            c.optString("kind", "video"), c.optString("name"), c.optBoolean("hidden"), c.optBoolean("muted"),
            c.optBoolean("locked"), c.optString("color").takeIf { it.isNotEmpty() }?.let { parseColor(it, 0xFF808080.toInt()) },
        )
    }

    /** Visible video and audio layers packed into as few lanes as possible. A muted layer plays at volume 0. */
    val tracks: List<Track> = lanes(layers)

    val clips: List<Clip> get() = layers
    val duration: Double get() = layers.maxOfOrNull { it.end } ?: 0.0
    fun media(id: String) = media.firstOrNull { it.id == id }
    fun clip(id: String) = layers.firstOrNull { it.id == id }

    private fun edit(block: (JSONObject) -> Unit): ProjectDoc {
        val copy = JSONObject(json)
        block(copy)
        return ProjectDoc(copy.toString(2))
    }

    fun rename(newName: String) = edit { it.put("name", newName) }

    private fun editorEdit(block: (JSONObject) -> Unit) = edit { root ->
        block(root.optJSONObject("editor") ?: JSONObject().also { root.put("editor", it) })
    }

    fun setGrid(g: Grid) = editorEdit {
        it.put("grid", JSONObject().put("on", g.on).put("cells", g.cells).put("color", formatColor(g.color)))
    }
    fun setPreviewRes(r: PreviewRes) = editorEdit { it.put("previewResolution", r.id) }
    fun setSafeZones(on: Boolean) = editorEdit { it.put("safeZones", on) }
    fun setRowHeight(dp: Int) = editorEdit { it.put("rowHeight", dp) }
    fun setLoop(on: Boolean) = editorEdit { it.put("loop", on) }
    fun setMarkerColor(argb: Int) = editorEdit { it.put("markerColor", formatColor(argb)) }

    private fun putMarkers(list: List<Marker>) = edit { root ->
        val out = JSONArray()
        list.sortedBy { it.time }.forEach {
            out.put(JSONObject().put("time", it.time).put("color", formatColor(it.color)).put("label", it.label))
        }
        root.put("markers", out)
    }

    /** Adds a marker unless the playhead is already on one. */
    fun addMarker(time: Double) =
        if (markerAt(markers, time, fps) != null) this else putMarkers(markers + Marker(time, markerColor, ""))
    fun recolorMarker(marker: Marker, argb: Int) = putMarkers(markers.map { if (it == marker) it.copy(color = argb) else it })
    fun removeMarker(marker: Marker) = putMarkers(markers - marker)

    /** Tap on the playhead time tag: removes the marker under the playhead, otherwise adds one. */
    fun toggleMarker(time: Double): ProjectDoc = markerAt(markers, time, fps)?.let { removeMarker(it) } ?: addMarker(time)

    /** Copies each layer directly above its original, named "<name> copy". Bottom-first order is kept. */
    fun duplicateLayers(ids: Set<String>): ProjectDoc = edit { root ->
        val out = JSONArray()
        for (c in root.array("layers").objects()) {
            out.put(c)
            if (c.getString("id") in ids) out.put(JSONObject(c.toString()).put("id", newId("c")).put("name", c.optString("name") + " copy"))
        }
        root.put("layers", out)
    }

    /** The clipboard form of the chosen layers, bottom first. */
    fun copyLayers(ids: Set<String>): List<String> =
        JSONObject(json).array("layers").objects().filter { it.getString("id") in ids }.map { it.toString() }

    /** Adds copied layers on top; the earliest one starts at [time] and their spacing is kept. */
    fun pasteLayers(copied: List<String>, time: Double): ProjectDoc {
        if (copied.isEmpty()) return this
        val items = copied.map { JSONObject(it) }
        val shift = time - items.minOf { it.optDouble("start", 0.0) }
        return edit { root ->
            items.forEach { root.array("layers").put(it.put("id", newId("c")).put("start", it.optDouble("start", 0.0) + shift)) }
        }
    }

    /** Every field of a layer that is not its identity, content or timing. */
    fun styleOf(id: String): String? = JSONObject(json).array("layers").objects().firstOrNull { it.getString("id") == id }?.let { layer ->
        STRUCTURE_KEYS.forEach { layer.remove(it) }
        layer.toString()
    }

    fun pasteStyle(ids: Set<String>, style: String): ProjectDoc = edit { root ->
        val source = JSONObject(style)
        root.array("layers").objects().filter { it.getString("id") in ids }.forEach { layer ->
            layer.keys().asSequence().toList().filter { it !in STRUCTURE_KEYS }.forEach { layer.remove(it) }
            source.keys().forEach { layer.put(it, source.get(it)) }
        }
    }

    /**
     * Reorders by the rows the user sees (top layer first): [anchor] ends up at [row], and the other [ids]
     * travel with it as one block.
     */
    fun moveLayers(ids: Set<String>, anchor: String, row: Int): ProjectDoc {
        val shown = layers.asReversed().map { it.id }
        val block = shown.filter { it == anchor || (anchor in ids && it in ids) }
        if (anchor !in block) return this
        val others = shown.filter { it !in block }.toMutableList()
        others.addAll((row - block.indexOf(anchor)).coerceIn(0, others.size), block)
        if (others == shown) return this
        return edit { root ->
            val byId = root.array("layers").objects().associateBy { it.getString("id") }
            root.put("layers", JSONArray().apply { others.asReversed().forEach { put(byId.getValue(it)) } })
        }
    }

    fun setBackground(argb: Int) = edit {
        val c = it.optJSONObject("canvas") ?: JSONObject().also { c -> it.put("canvas", c) }
        c.put("background", formatColor(argb))
    }

    /** A size or rate chosen by the user: imports no longer change it. */
    fun chooseCanvas(w: Int, h: Int, fps: Double) = setCanvas(w, h, fps).edit { it.getJSONObject("canvas").put("auto", false) }

    fun setCanvas(w: Int, h: Int, fps: Double) = edit {
        val canvas = it.optJSONObject("canvas") ?: JSONObject().also { c -> it.put("canvas", c) }
        canvas.put("width", w).put("height", h).put("fps", fps)
    }

    fun addMedia(id: String, name: String, uri: String, info: JSONObject) = edit {
        it.array("media").put(JSONObject().put("id", id).put("name", name).put("uri", uri).put("info", info))
    }

    /** Adds a video layer on top, starting where the last video layer ends. */
    fun appendClip(mediaId: String, sourceDuration: Double, clipId: String = newId("c")) = edit { root ->
        val end = layers.filter { it.kind == "video" }.maxOfOrNull { it.end } ?: 0.0
        root.array("layers").put(
            JSONObject().put("id", clipId).put("kind", "video").put("name", media(mediaId)?.name.orEmpty())
                .put("mediaId", mediaId).put("start", end).put("in", 0.0).put("out", sourceDuration),
        )
    }

    /** Removes a layer; later layers of the same lane move back to close the gap. */
    fun removeClip(clipId: String): ProjectDoc {
        val gone = clip(clipId) ?: return this
        val followers = tracks.firstOrNull { t -> t.clips.any { it.id == clipId } }?.clips
            ?.filter { it.start >= gone.end - 1e-6 }?.map { it.id }?.toSet().orEmpty()
        return edit { root ->
            val kept = JSONArray()
            for (c in root.array("layers").objects()) {
                if (c.getString("id") == clipId) continue
                if (c.getString("id") in followers) c.put("start", maxOf(0.0, c.optDouble("start", 0.0) - gone.duration))
                kept.put(c)
            }
            root.put("layers", kept)
        }
    }

    /** Copies a layer, unchanged in time, directly above the original. */
    fun duplicateLayer(id: String, copyId: String = newId("c")): ProjectDoc {
        if (clip(id) == null) return this
        return edit { root ->
            val out = JSONArray()
            for (c in root.array("layers").objects()) {
                out.put(c)
                if (c.getString("id") == id) out.put(JSONObject(c.toString()).put("id", copyId))
            }
            root.put("layers", out)
        }
    }

    private fun layerEdit(id: String, block: (JSONObject) -> Unit) = edit { root ->
        root.array("layers").objects().filter { it.getString("id") == id }.forEach(block)
    }

    /** A sound layer starting at [time]. */
    fun addAudio(mediaId: String, duration: Double, time: Double, layerId: String = newId("c")) = edit { root ->
        root.array("layers").put(
            JSONObject().put("id", layerId).put("kind", "audio").put("name", media(mediaId)?.name.orEmpty())
                .put("mediaId", mediaId).put("start", time).put("in", 0.0).put("out", duration),
        )
    }

    fun setLocked(id: String, locked: Boolean) = layerEdit(id) { it.put("locked", locked) }
    /** The clip bar colour; null returns to the theme colour. */
    fun setLayerColor(id: String, argb: Int?) = layerEdit(id) {
        if (argb == null) it.remove("color") else it.put("color", formatColor(argb))
    }

    fun setHidden(id: String, hidden: Boolean) = layerEdit(id) { it.put("hidden", hidden) }

    fun setEffectParam(clipId: String, effect: String, param: String, value: Float) = layerEdit(clipId) { c ->
        val effects = c.array("effects")
        val fx = effects.objects().firstOrNull { it.getString("type") == effect }
            ?: JSONObject().put("type", effect).also { effects.put(it) }
        val params = fx.optJSONObject("params") ?: JSONObject().also { fx.put("params", it) }
        params.put(param, value.toDouble())
        fx.put("enabled", true)
    }

    companion object {
        const val FORMAT_VERSION = 3
        private val STRUCTURE_KEYS = setOf("id", "kind", "name", "mediaId", "start", "in", "out", "hidden", "locked", "text")

        fun newId(prefix: String) = prefix + UUID.randomUUID().toString().take(8)

        fun create(
            name: String, w: Int = 1920, h: Int = 1080, fps: Double = 30.0,
            background: Int = 0xFF000000.toInt(), auto: Boolean = true,
        ) = ProjectDoc(
            JSONObject().put("formatVersion", FORMAT_VERSION).put("name", name)
                .put("canvas", JSONObject().put("width", w).put("height", h).put("fps", fps).put("background", formatColor(background)).put("auto", auto))
                .put("media", JSONArray())
                .put("layers", JSONArray())
                .toString(2),
        )
    }
}

private fun lanes(layers: List<Clip>): List<Track> {
    val out = mutableListOf<Pair<String, MutableList<Clip>>>()
    for (layer in layers) {
        if (layer.hidden || (layer.kind != "video" && layer.kind != "audio")) continue
        val lane = out.firstOrNull { (kind, clips) ->
            kind == layer.kind && clips.none { layer.start < it.end - 1e-4 && it.start < layer.end - 1e-4 }
        } ?: (layer.kind to mutableListOf<Clip>()).also { out.add(it) }
        lane.second.add(layer)
    }
    return out.mapIndexed { i, (kind, clips) ->
        val id = "$kind$i"
        Track(id, kind, muted = false, hidden = false, clips = clips.sortedBy { it.start }
            .map { it.copy(trackId = id, volume = if (it.muted) 0f else it.volume) })
    }
}

private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
private fun JSONObject.array(key: String): JSONArray = optJSONArray(key) ?: JSONArray().also { put(key, it) }

/** Undo and redo over whole documents. */
class History(initial: ProjectDoc, private val limit: Int = 100) {
    private val past = ArrayDeque<ProjectDoc>()
    private val future = ArrayDeque<ProjectDoc>()
    var current = initial
        private set
    val canUndo get() = past.isNotEmpty()
    val canRedo get() = future.isNotEmpty()

    /** Consecutive edits with the same non-null [mergeKey] (a slider drag) form one step. */
    private var lastKey: String? = null

    fun push(next: ProjectDoc, mergeKey: String? = null) {
        if (next.json == current.json) return
        if (mergeKey == null || mergeKey != lastKey) {
            past.addLast(current)
            if (past.size > limit) past.removeFirst()
        }
        lastKey = mergeKey
        future.clear()
        current = next
    }

    fun endMerge() { lastKey = null }

    fun undo() {
        val p = past.removeLastOrNull() ?: return
        future.addLast(current)
        current = p
        lastKey = null
    }

    fun redo() {
        val f = future.removeLastOrNull() ?: return
        past.addLast(current)
        current = f
        lastKey = null
    }
}
