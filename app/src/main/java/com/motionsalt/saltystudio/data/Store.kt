package com.motionsalt.saltystudio.data

import android.content.Context
import com.motionsalt.saltystudio.export.ProjectPackage
import com.motionsalt.saltystudio.model.ProjectDoc
import org.json.JSONObject
import java.io.File

data class ProjectSummary(val id: String, val name: String, val modified: Long, val duration: Double, val broken: Boolean)

/** Projects are plain JSON files in app storage, written atomically. */
class ProjectStore(context: Context) {
    private val dir = File(context.filesDir, "projects").apply { mkdirs() }
    fun file(id: String) = File(dir, "$id.json")

    fun list(): List<ProjectSummary> = (dir.listFiles { f -> f.extension == "json" } ?: emptyArray()).map { f ->
        val doc = runCatching { ProjectDoc(f.readText()) }.getOrNull()
        ProjectSummary(f.nameWithoutExtension, doc?.name ?: f.name, f.lastModified(), doc?.duration ?: 0.0, doc == null)
    }.sortedByDescending { it.modified }

    fun load(id: String): String = file(id).readText()

    @Synchronized
    fun save(id: String, doc: ProjectDoc) {
        val tmp = File(dir, "$id.tmp")
        tmp.writeText(doc.json)
        check(tmp.renameTo(file(id))) { "Could not save the project" }
    }

    fun create(
        name: String, width: Int, height: Int, fps: Double = 30.0,
        background: Int = 0xFF000000.toInt(), auto: Boolean = true,
    ): String {
        val id = ProjectDoc.newId("p")
        save(id, ProjectDoc.create(name, width, height, fps, background, auto))
        return id
    }

    fun delete(id: String) {
        file(id).delete()
        // A duplicate may still use an imported package's media; remove a media folder only when nothing does.
        val documents = (dir.listFiles { f -> f.extension == "json" } ?: emptyArray()).map { it.readText().replace("\\/", "/") }
        imports.listFiles()?.filter { folder -> documents.none { "imported/${folder.name}/" in it } }?.forEach { it.deleteRecursively() }
    }

    fun rename(id: String, name: String) {
        if (name.isBlank()) return
        save(id, ProjectDoc(JSONObject(load(id)).put("name", name.trim()).toString()))
    }

    fun duplicate(id: String): String {
        val copy = JSONObject(load(id))
        copy.put("name", copy.optString("name") + " copy")
        val newId = ProjectDoc.newId("p")
        save(newId, ProjectDoc(copy.toString()))
        return newId
    }

    /** Bytes of the project file and the media it refers to. */
    fun size(context: Context, id: String): Long {
        val doc = runCatching { ProjectDoc(load(id)) }.getOrNull() ?: return file(id).length()
        return file(id).length() + doc.media.sumOf { m ->
            runCatching {
                val uri = android.net.Uri.parse(m.uri.ifEmpty { m.path })
                if (uri.scheme == null || uri.scheme == "file") File(uri.path!!).length()
                else context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length.coerceAtLeast(0) } ?: 0L
            }.getOrDefault(0L)
        }
    }

    private val imports = File(context.filesDir, "imported")

    /** Opens a project package as a new project; its media is copied into app storage. */
    fun importPackage(context: Context, uri: android.net.Uri): String {
        val id = ProjectDoc.newId("p")
        val media = File(imports, id)
        try {
            val json = context.contentResolver.openInputStream(uri)!!.use { input ->
                ProjectPackage.read(input, media) { android.net.Uri.fromFile(it).toString() }
            }
            save(id, ProjectDoc(json))
        } catch (e: Throwable) {
            media.deleteRecursively()
            throw e
        }
        return id
    }
}

enum class ThemeChoice { DARK, LIGHT, SYSTEM }

class Prefs(context: Context) {
    private val p = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var theme: ThemeChoice
        get() = runCatching { ThemeChoice.valueOf(p.getString("theme", null) ?: "DARK") }.getOrDefault(ThemeChoice.DARK)
        set(value) = p.edit().putString("theme", value.name).apply()
    var monet: Boolean
        get() = p.getBoolean("monet", false)
        set(value) = p.edit().putBoolean("monet", value).apply()
    /** The chosen seed colour, or null for the app's own palette. */
    var seed: Int?
        get() = if (p.contains("seed")) p.getInt("seed", 0) else null
        set(value) = (if (value == null) p.edit().remove("seed") else p.edit().putInt("seed", value)).apply()
    /** Saved layer styles: name to style JSON. */
    val presets: Map<String, String>
        get() = p.all.filterKeys { it.startsWith("preset:") }.map { it.key.removePrefix("preset:") to it.value.toString() }.toMap()
    fun addPreset(name: String, style: String) {
        var unique = name
        var n = 2
        while (p.contains("preset:$unique")) unique = "$name ${n++}"
        p.edit().putString("preset:$unique", style).apply()
    }
}
