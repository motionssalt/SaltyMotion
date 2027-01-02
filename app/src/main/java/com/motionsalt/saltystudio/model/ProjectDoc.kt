package com.motionsalt.saltystudio.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Read model of one clip; times are seconds. */
data class Clip(
    val id: String, val mediaId: String, val trackId: String,
    val start: Double, val inPoint: Double, val outPoint: Double, val speed: Double, val volume: Float,
    val effects: Map<String, Map<String, Float>>,
) {
    val duration get() = (outPoint - inPoint) / speed
    val end get() = start + duration
}

data class MediaItemRef(val id: String, val name: String, val uri: String, val path: String, val info: JSONObject)

data class Track(val id: String, val type: String, val muted: Boolean, val hidden: Boolean, val clips: List<Clip>)

/**
 * An immutable view of a project document (docs/PROJECT_FORMAT.md). Edits copy the JSON,
 * so fields written by other tools (for example an AI agent) survive a save.
 */
class ProjectDoc(source: String) {
    val json: String
    private val root = JSONObject(source)

    // Version 1 -> 2 only added optional fields, but round 1 always let the first clip size the canvas.
    init {
        json = if (root.optInt("formatVersion", FORMAT_VERSION) == 1) {
            root.put("formatVersion", FORMAT_VERSION)
            if (root.optJSONArray("tracks").objects().all { it.optJSONArray("clips").objects().isEmpty() }) {
                root.optJSONObject("canvas")?.put("auto", true)
            }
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
    val previewRes: PreviewRes = PreviewRes.of(editor.optString("previewResolution", "full"))
    val loop: Boolean = editor.optBoolean("loop", false)
    val markerColor: Int = parseColor(editor.optString("markerColor"), MARKER_COLORS[0].second)
    val markers: List<Marker> = root.optJSONArray("markers").objects().map {
        Marker(it.optDouble("time", 0.0), parseColor(it.optString("color"), MARKER_COLORS[0].second), it.optString("label"))
    }.sortedBy { it.time }

    val media: List<MediaItemRef> = root.optJSONArray("media").objects().map {
        MediaItemRef(it.getString("id"), it.optString("name"), it.optString("uri"), it.optString("path"), it.optJSONObject("info") ?: JSONObject())
    }

    val tracks: List<Track> = root.optJSONArray("tracks").objects().map { t ->
        val trackId = t.getString("id")
        Track(
            trackId, t.optString("type", "video"), t.optBoolean("muted"), t.optBoolean("hidden"),
            t.optJSONArray("clips").objects().map { c ->
                Clip(
                    c.getString("id"), c.getString("mediaId"), trackId,
                    c.optDouble("start", 0.0), c.optDouble("in", 0.0), c.optDouble("out", 0.0), c.optDouble("speed", 1.0),
                    c.optDouble("volume", 1.0).toFloat(),
                    c.optJSONArray("effects").objects().filter { it.optBoolean("enabled", true) }.associate { e ->
                        val params = e.optJSONObject("params") ?: JSONObject()
                        e.getString("type") to params.keys().asSequence().associateWith { params.getDouble(it).toFloat() }
                    },
                )
            }.sortedBy { it.start },
        )
    }

    val clips: List<Clip> get() = tracks.flatMap { it.clips }
    val duration: Double get() = clips.maxOfOrNull { it.end } ?: 0.0
    fun media(id: String) = media.firstOrNull { it.id == id }
    fun clip(id: String) = clips.firstOrNull { it.id == id }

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

    /** Appends a clip at the end of the first video track. */
    fun appendClip(mediaId: String, sourceDuration: Double, clipId: String = newId("c")) = edit { root ->
        val tracks = root.array("tracks")
        val track = tracks.objects().firstOrNull { it.optString("type", "video") == "video" }
            ?: JSONObject().put("id", "video1").put("type", "video").also { tracks.put(it) }
        val clips = track.array("clips")
        val end = clips.objects().maxOfOrNull {
            it.optDouble("start", 0.0) + (it.optDouble("out") - it.optDouble("in", 0.0)) / it.optDouble("speed", 1.0)
        } ?: 0.0
        clips.put(JSONObject().put("id", clipId).put("mediaId", mediaId).put("start", end).put("in", 0.0).put("out", sourceDuration))
    }

    /** Removes a clip and closes the gap behind it on its track. */
    fun removeClip(clipId: String): ProjectDoc {
        val gone = clip(clipId) ?: return this
        return edit { root ->
            for (t in root.array("tracks").objects()) {
                val clips = t.optJSONArray("clips") ?: continue
                val list = clips.objects()
                if (list.none { it.getString("id") == clipId }) continue
                val kept = JSONArray()
                for (c in list) {
                    if (c.getString("id") == clipId) continue
                    val start = c.optDouble("start", 0.0)
                    if (start >= gone.end - 1e-6) c.put("start", maxOf(0.0, start - gone.duration))
                    kept.put(c)
                }
                t.put("clips", kept)
            }
        }
    }

    fun setEffectParam(clipId: String, effect: String, param: String, value: Float) = edit { root ->
        for (t in root.array("tracks").objects()) for (c in t.optJSONArray("clips").objects()) {
            if (c.getString("id") != clipId) continue
            val effects = c.array("effects")
            val fx = effects.objects().firstOrNull { it.getString("type") == effect }
                ?: JSONObject().put("type", effect).also { effects.put(it) }
            val params = fx.optJSONObject("params") ?: JSONObject().also { fx.put("params", it) }
            params.put(param, value.toDouble())
            fx.put("enabled", true)
        }
    }

    companion object {
        const val FORMAT_VERSION = 2

        fun newId(prefix: String) = prefix + UUID.randomUUID().toString().take(8)

        fun create(
            name: String, w: Int = 1920, h: Int = 1080, fps: Double = 30.0,
            background: Int = 0xFF000000.toInt(), auto: Boolean = true,
        ) = ProjectDoc(
            JSONObject().put("formatVersion", FORMAT_VERSION).put("name", name)
                .put("canvas", JSONObject().put("width", w).put("height", h).put("fps", fps).put("background", formatColor(background)).put("auto", auto))
                .put("media", JSONArray())
                .put("tracks", JSONArray().put(JSONObject().put("id", "video1").put("type", "video").put("clips", JSONArray())))
                .toString(2),
        )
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
