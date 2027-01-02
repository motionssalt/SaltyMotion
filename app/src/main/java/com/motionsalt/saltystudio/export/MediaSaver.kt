package com.motionsalt.saltystudio.export

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Writes an export into its fixed public folder. A failed or cancelled write leaves nothing behind. */
object MediaSaver {
    data class Saved(val uri: Uri, val name: String, val folder: String)

    fun save(context: Context, folder: String, name: String, mime: String, write: (OutputStream) -> Unit): Saved {
        if (Build.VERSION.SDK_INT < 29) return saveLegacy(context, folder, name, mime, write)
        val resolver = context.contentResolver
        val collection = when (folder.substringBefore('/')) {
            "Movies" -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            "Music" -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            "Pictures" -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else -> MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: throw IOException("Could not create a file in $folder.")
        try {
            resolver.openOutputStream(uri, "w")!!.use(write)
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Throwable) {
            resolver.delete(uri, null, null)
            throw e
        }
        // MediaStore renames duplicates ("name (1).mp4"), so ask what it chose.
        val actual = resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
        return Saved(uri, actual ?: name, folder)
    }

    @Suppress("DEPRECATION")
    private fun saveLegacy(context: Context, folder: String, name: String, mime: String, write: (OutputStream) -> Unit): Saved {
        val dir = File(Environment.getExternalStorageDirectory(), folder)
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Allow storage access to save into $folder.")
        var file = File(dir, name)
        var n = 1
        while (file.exists()) file = File(dir, "${name.substringBeforeLast('.')} (${n++}).${name.substringAfterLast('.')}")
        try {
            file.outputStream().use(write)
        } catch (e: Throwable) {
            file.delete()
            throw e
        }
        android.media.MediaScannerConnection.scanFile(context, arrayOf(file.path), arrayOf(mime), null)
        return Saved(Uri.fromFile(file), file.name, folder)
    }
}
