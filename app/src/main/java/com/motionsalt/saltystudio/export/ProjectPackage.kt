package com.motionsalt.saltystudio.export

import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** A project as one zip: project.json plus every media file under media/. */
object ProjectPackage {
    private const val PROJECT = "project.json"

    fun write(json: String, out: OutputStream, open: (uri: String) -> InputStream, progress: (Float) -> Unit = {}) {
        val root = JSONObject(json)
        val media = root.optJSONArray("media")
        ZipOutputStream(out).use { zip ->
            val count = media?.length() ?: 0
            for (i in 0 until count) {
                val m = media!!.getJSONObject(i)
                val source = m.optString("uri").ifEmpty { m.optString("path") }
                val entry = "media/${i}_" + m.optString("name", "file").replace(Regex("[/\\\\]"), "_").replace("..", "_")
                zip.putNextEntry(ZipEntry(entry))
                open(source).use { it.copyTo(zip) }
                zip.closeEntry()
                m.put("uri", "").put("path", entry)
                progress((i + 1f) / (count + 1))
            }
            zip.putNextEntry(ZipEntry(PROJECT))
            zip.write(root.toString().toByteArray())
            zip.closeEntry()
        }
        progress(1f)
    }

    /** Unpacks into [dir] and returns the project JSON pointing at the unpacked files. */
    fun read(input: InputStream, dir: File, uriOf: (File) -> String): String {
        dir.mkdirs()
        var json: String? = null
        val base = dir.canonicalPath + File.separator
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                if (entry.name == PROJECT) json = zip.readBytes().decodeToString()
                else {
                    val file = File(dir, entry.name)
                    if (!file.canonicalPath.startsWith(base)) throw IOException("This package is not safe to open.")
                    file.parentFile?.mkdirs()
                    file.outputStream().use { zip.copyTo(it) }
                }
            }
        }
        val root = JSONObject(json ?: throw IOException("This file is not a Salty Studio project package."))
        val media = root.optJSONArray("media")
        for (i in 0 until (media?.length() ?: 0)) {
            val m = media!!.getJSONObject(i)
            val file = File(dir, m.optString("path"))
            if (!file.canonicalPath.startsWith(base) || !file.isFile) throw IOException("The package is missing a media file.")
            m.put("uri", uriOf(file)).put("path", file.absolutePath)
        }
        return root.toString()
    }
}
