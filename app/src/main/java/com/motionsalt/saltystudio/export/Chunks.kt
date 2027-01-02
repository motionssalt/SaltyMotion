package com.motionsalt.saltystudio.export

import com.motionsalt.saltystudio.model.ProjectDoc
import org.json.JSONObject
import java.security.MessageDigest

/** One pre-export segment: its frames and a key that changes exactly when its picture can change. */
data class Chunk(val frames: IntRange, val key: String)

object Chunks {
    const val SECONDS = 2

    fun plan(doc: ProjectDoc, s: ExportSettings, encoder: String, framesPerChunk: Int = s.fps * SECONDS): List<Chunk> {
        val total = Math.round(doc.duration * s.fps).toInt()
        val root = JSONObject(doc.json)
        val canvas = root.optJSONObject("canvas")
        val sources = doc.media.associate { it.id to it.uri.ifEmpty { it.path } }
        val array = root.optJSONArray("layers")
        val layers = (0 until (array?.length() ?: 0)).map { array!!.getJSONObject(it) }
        return (0 until total step framesPerChunk).map { first ->
            val last = minOf(first + framesPerChunk, total) - 1
            val from = first.toDouble() / s.fps
            val to = last.toDouble() / s.fps
            val text = StringBuilder("$s|$encoder|$first..$last|${canvas?.optInt("width")}x${canvas?.optInt("height")}|${canvas?.optString("background")}")
            // Bottom first, so a change of order changes the key too.
            doc.layers.forEachIndexed { i, layer ->
                if (layer.hidden || layer.kind == "audio" || layer.start > to + 1e-6 || layer.end <= from + 1e-6) return@forEachIndexed
                val json = layers[i]
                // Sorted fields; editor-only ones do not affect the picture.
                json.keys().asSequence().filter { it !in EDITOR_ONLY }.sorted().forEach { text.append('|').append(it).append('=').append(json.get(it)) }
                text.append("|source=").append(sources[layer.mediaId].orEmpty())
            }
            Chunk(first..last, sha(text.toString()))
        }
    }

    private val EDITOR_ONLY = setOf("name", "locked", "color", "muted", "volume", "hidden")

    private fun sha(text: String) =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }.take(32)
}
