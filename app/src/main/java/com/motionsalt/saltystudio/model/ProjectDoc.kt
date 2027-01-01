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
class ProjectDoc(val json: String) {
    private val root = JSONObject(json)
    val name: String = root.optString("name", "Untitled")
    val width: Int = root.optJSONObject("canvas")?.optInt("width", 1920) ?: 1920
    val height: Int = root.optJSONObject("canvas")?.optInt("height", 1080) ?: 1080
    val fps: Double = root.optJSONObject("canvas")?.optDouble("fps", 30.0) ?: 30.0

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
        fun newId(prefix: String) = prefix + UUID.randomUUID().toString().take(8)

        fun create(name: String, w: Int = 1920, h: Int = 1080, fps: Double = 30.0) = ProjectDoc(
            JSONObject().put("formatVersion", 1).put("name", name)
                .put("canvas", JSONObject().put("width", w).put("height", h).put("fps", fps).put("background", "#000000"))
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
