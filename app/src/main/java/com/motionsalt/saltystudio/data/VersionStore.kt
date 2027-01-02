package com.motionsalt.saltystudio.data

import java.io.File

data class Version(val file: File, val time: Long, val auto: Boolean, val name: String) {
    val size get() = file.length()
}

/**
 * Snapshots of project files: `<root>/<project>/<time>-<a|m>.json`, with the name of a manual one beside it.
 * The newest [keepAuto] automatic snapshots and every manual one are kept.
 */
class VersionStore(private val root: File, private val keepAuto: Int = 30, private val clock: () -> Long = System::currentTimeMillis) {
    private fun dir(project: String) = File(root, project)
    private fun nameFile(f: File) = File(f.parentFile, f.nameWithoutExtension + ".name")

    /** Newest first. */
    fun list(project: String): List<Version> = (dir(project).listFiles { f -> f.extension == "json" } ?: emptyArray()).mapNotNull { f ->
        val parts = f.nameWithoutExtension.split('-')
        val time = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
        val label = nameFile(f).takeIf { it.exists() }?.readText().orEmpty()
        Version(f, time, parts.getOrNull(1) == "a", label)
    }.sortedByDescending { it.time }

    /** Saves [json]. An automatic snapshot equal to the newest version is skipped and returns null. */
    @Synchronized
    fun snapshot(project: String, json: String, auto: Boolean = true, name: String = ""): Version? {
        val newest = list(project).firstOrNull()
        if (auto && newest != null && newest.file.readText() == json) return null
        dir(project).mkdirs()
        val time = maxOf(clock(), (newest?.time ?: 0) + 1)
        val file = File(dir(project), "$time-${if (auto) "a" else "m"}.json")
        file.writeText(json)
        if (name.isNotBlank()) nameFile(file).writeText(name.trim())
        list(project).filter { it.auto && it.name.isEmpty() }.drop(keepAuto).forEach { delete(it) }
        return Version(file, time, auto, name.trim())
    }

    /** Returns the chosen version's document after first saving [current], so restoring loses nothing. */
    fun restore(project: String, version: Version, current: String): String {
        val wanted = version.file.readText()
        snapshot(project, current, auto = false, name = "Before restore")
        return wanted
    }

    fun rename(version: Version, name: String) {
        if (name.isBlank()) nameFile(version.file).delete() else nameFile(version.file).writeText(name.trim())
    }

    fun delete(version: Version) {
        nameFile(version.file).delete()
        version.file.delete()
    }

    fun deleteAll(project: String) { dir(project).deleteRecursively() }
}
