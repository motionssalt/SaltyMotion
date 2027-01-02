package com.motionsalt.saltystudio.data

import android.content.Context
import com.motionsalt.saltystudio.export.ProjectPackage
import com.motionsalt.saltystudio.model.ProjectDoc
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
        File(imports, id).deleteRecursively()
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
