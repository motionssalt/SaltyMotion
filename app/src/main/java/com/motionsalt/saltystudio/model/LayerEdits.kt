package com.motionsalt.saltystudio.model

import org.json.JSONArray
import org.json.JSONObject

/** Position in canvas pixels from the centre, scale 1 = fit inside the canvas, rotation in degrees clockwise. */
data class LayerTransform(val x: Float = 0f, val y: Float = 0f, val scale: Float = 1f, val rotation: Float = 0f, val opacity: Float = 1f)

private fun ProjectDoc.rewrite(block: (JSONArray) -> JSONArray): ProjectDoc {
    val root = JSONObject(json)
    root.put("layers", block(root.optJSONArray("layers") ?: JSONArray()))
    return ProjectDoc(root.toString(2))
}

private fun JSONArray.list() = (0 until length()).map { getJSONObject(it) }

private fun ProjectDoc.each(ids: Set<String>, block: (JSONObject) -> Unit) = rewrite { layers ->
    layers.list().filter { it.getString("id") in ids }.forEach(block)
    layers
}

/** True when [time] is strictly inside the layer, at least one frame from both ends. */
private fun ProjectDoc.canCut(id: String, time: Double): Boolean {
    val c = clip(id) ?: return false
    if (c.locked) return false
    return time > c.start + 0.5 / fps && time < c.end - 0.5 / fps
}

/** Cuts each chosen layer at [time]; the second part sits directly above the first. */
fun ProjectDoc.splitLayers(ids: Set<String>, time: Double, newId: () -> String = { ProjectDoc.newId("c") }): ProjectDoc {
    val cut = ids.filter { canCut(it, time) }.toSet()
    if (cut.isEmpty()) return this
    return rewrite { layers ->
        val out = JSONArray()
        for (c in layers.list()) {
            out.put(c)
            if (c.getString("id") !in cut) continue
            val layer = clip(c.getString("id"))!!
            val source = layer.inPoint + (time - layer.start) * layer.speed
            out.put(JSONObject(c.toString()).put("id", newId()).put("start", time).put("in", source))
            c.put("out", source)
        }
        out
    }
}

/** Moves the start ([atStart]) or the end of each chosen layer to [time]. */
fun ProjectDoc.trimLayers(ids: Set<String>, time: Double, atStart: Boolean): ProjectDoc {
    val cut = ids.filter { canCut(it, time) }.toSet()
    if (cut.isEmpty()) return this
    return each(cut) { c ->
        val layer = clip(c.getString("id"))!!
        val source = layer.inPoint + (time - layer.start) * layer.speed
        if (atStart) c.put("start", time).put("in", source) else c.put("out", source)
    }
}

fun ProjectDoc.removeLayers(ids: Set<String>) = rewrite { layers ->
    JSONArray().apply { layers.list().filter { it.getString("id") !in ids || it.optBoolean("locked") }.forEach { put(it) } }
}

fun ProjectDoc.renameLayer(id: String, name: String) = each(setOf(id)) { it.put("name", name) }
fun ProjectDoc.setLayerMuted(id: String, muted: Boolean) = each(setOf(id)) { it.put("muted", muted) }
fun ProjectDoc.setLayerSpeed(id: String, speed: Double) = each(setOf(id)) { it.put("speed", speed.coerceIn(0.1, 10.0)) }

fun ProjectDoc.transformOf(id: String): LayerTransform {
    val layers = JSONObject(json).optJSONArray("layers") ?: return LayerTransform()
    val t = layers.list().firstOrNull { it.getString("id") == id }?.optJSONObject("transform") ?: return LayerTransform()
    fun f(key: String, fallback: Float) = t.optDouble(key, fallback.toDouble()).toFloat()
    return LayerTransform(f("x", 0f), f("y", 0f), f("scale", 1f), f("rotation", 0f), f("opacity", 1f))
}

fun ProjectDoc.setTransform(id: String, t: LayerTransform) = each(setOf(id)) {
    val out = it.optJSONObject("transform") ?: JSONObject()
    out.put("x", t.x.toDouble()).put("y", t.y.toDouble()).put("scale", t.scale.toDouble())
        .put("rotation", t.rotation.toDouble()).put("opacity", t.opacity.toDouble())
    it.put("transform", out)
}

/** The scale at which a source of this size covers the whole canvas (1 fits inside it). */
fun fillScale(canvasW: Int, canvasH: Int, sourceW: Int, sourceH: Int): Float {
    if (sourceW <= 0 || sourceH <= 0) return 1f
    val x = canvasW.toFloat() / sourceW
    val y = canvasH.toFloat() / sourceH
    return maxOf(x, y) / minOf(x, y)
}

/** A new text layer on top, [seconds] long from [time]. */
fun ProjectDoc.addText(id: String, text: String, time: Double, seconds: Double = 3.0) = rewrite { layers ->
    layers.put(
        JSONObject().put("id", id).put("kind", "text").put("name", text.take(30)).put("text", text)
            .put("textColor", "#FFFFFF").put("textSize", 0.1).put("start", time).put("in", 0).put("out", seconds),
    )
}
