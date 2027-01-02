package com.motionsalt.saltystudio.export

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.motionsalt.saltystudio.engine.EglCore
import com.motionsalt.saltystudio.engine.NativeEngine
import com.motionsalt.saltystudio.model.ProjectDoc
import java.io.File
import java.io.IOException
import java.io.OutputStream
import kotlin.math.roundToInt

data class ExportRequest(
    val kind: ExportKind,
    /** Size, frame rate and video bitrate. Still kinds use only size and frame rate. */
    val video: ExportSettings,
    val audioBitrate: Int = 192_000,
    /** Time of the current frame. */
    val time: Double = 0.0,
)

/** [preview] is what the result screen shows (the first file of a sequence). */
data class ExportResult(val kind: ExportKind, val preview: Uri, val name: String, val folder: String, val detail: String)

/** Blocking; call on one background thread. */
object ExportJobs {
    fun run(context: Context, doc: ProjectDoc, request: ExportRequest, progress: (Float) -> Unit, cancelled: () -> Boolean): ExportResult {
        val kind = request.kind
        val s = request.video
        val name = ExportNames.file(doc.name, kind)
        fun save(write: (OutputStream) -> Unit) = MediaSaver.save(context, kind.folder, name, kind.mime, write)
        fun result(saved: MediaSaver.Saved, detail: String) = ExportResult(kind, saved.uri, saved.name, saved.folder, detail)
        val temp = File(context.cacheDir, "export.${kind.extension}")
        try {
            return when (kind) {
                ExportKind.VIDEO -> {
                    val r = if (PreExport.hasSegments(context, doc, s)) PreExport.export(context, doc, s, temp, progress, cancelled)
                    else Exporter.export(context, doc, s, temp, progress, cancelled)
                    val detail = "%d x %d, measured %.1f Mbit/s (asked %.0f), %s, %s, %s, %.1f fps".format(
                        r.width, r.height, r.videoBitrate / 1e6, r.requestedBitrate / 1e6, r.mode, r.route, r.encoder,
                        r.frames / r.seconds.coerceAtLeast(0.001),
                    )
                    result(save { out -> temp.inputStream().use { it.copyTo(out) } }, detail)
                }
                ExportKind.AUDIO -> {
                    if (!AudioMix.encode(context, doc, temp, cancelled, request.audioBitrate)) throw IOException("This project has no sound to export.")
                    progress(1f)
                    result(save { out -> temp.inputStream().use { it.copyTo(out) } }, "AAC, ${request.audioBitrate / 1000} kbit/s")
                }
                ExportKind.PACKAGE -> {
                    val saved = save { out ->
                        ProjectPackage.write(doc.json, out, { source ->
                            val uri = Uri.parse(source)
                            if (uri.scheme == null) File(source).inputStream()
                            else context.contentResolver.openInputStream(uri) ?: throw IOException("A media file cannot be read.")
                        }, progress)
                    }
                    result(saved, "Project and media")
                }
                ExportKind.FRAME -> frames(context, doc, s) { render ->
                    val saved = save { out -> png(render(request.time), s, out) }
                    progress(1f)
                    result(saved, "${s.width} x ${s.height}")
                }
                ExportKind.SEQUENCE -> frames(context, doc, s) { render ->
                    val count = count(doc, s)
                    val folder = ExportNames.sequenceFolder(doc.name, System.currentTimeMillis())
                    val written = ArrayList<MediaSaver.Saved>()
                    try {
                        for (i in 0 until count) {
                            if (cancelled()) throw ExportCancelled()
                            val pixels = render(i.toDouble() / s.fps)
                            written += MediaSaver.save(context, folder, ExportNames.sequenceFile(doc.name, i), kind.mime) { png(pixels, s, it) }
                            progress((i + 1f) / count)
                        }
                    } catch (e: Throwable) {
                        written.forEach { runCatching { context.contentResolver.delete(it.uri, null, null) } }
                        throw e
                    }
                    ExportResult(kind, written.first().uri, "$count frames", folder, "${s.width} x ${s.height} at ${s.fps} fps")
                }
                ExportKind.GIF -> frames(context, doc, s) { render ->
                    val count = count(doc, s)
                    temp.outputStream().buffered().use { out ->
                        val gif = GifWriter(out, s.width, s.height, s.fps)
                        for (i in 0 until count) {
                            if (cancelled()) throw ExportCancelled()
                            gif.add(render(i.toDouble() / s.fps))
                            progress((i + 1f) / count)
                        }
                        gif.finish()
                    }
                    result(save { out -> temp.inputStream().use { it.copyTo(out) } }, "${s.width} x ${s.height}, $count frames at ${s.fps} fps")
                }
            }
        } finally {
            temp.delete()
        }
    }

    private fun count(doc: ProjectDoc, s: ExportSettings): Int =
        (doc.duration * s.fps).roundToInt().also { if (it < 1) throw IOException("The timeline is empty.") }

    private fun png(argb: IntArray, s: ExportSettings, out: OutputStream) {
        val bitmap = Bitmap.createBitmap(argb, s.width, s.height, Bitmap.Config.ARGB_8888)
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) throw IOException("Could not write the image.")
        bitmap.recycle()
    }

    /** Sets up the engine and hands out frames as straight-alpha ARGB; transparency survives a transparent background. */
    private fun <T> frames(context: Context, doc: ProjectDoc, s: ExportSettings, block: ((Double) -> IntArray) -> T): T {
        val egl = EglCore()
        try {
            return OffscreenRenderer(context, doc).use { renderer ->
                val alpha = if (doc.background ushr 24 < 255) NativeEngine.ALPHA_KEEP else NativeEngine.ALPHA_OVER_BLACK
                block { t ->
                    val rgba = renderer.readFrame(t, s.width, s.height, alpha)
                    IntArray(s.width * s.height) { i ->
                        val o = i * 4
                        (rgba.get(o + 3).toInt() and 255 shl 24) or (rgba.get(o).toInt() and 255 shl 16) or
                            (rgba.get(o + 1).toInt() and 255 shl 8) or (rgba.get(o + 2).toInt() and 255)
                    }
                }
            }
        } finally {
            egl.release()
        }
    }
}
