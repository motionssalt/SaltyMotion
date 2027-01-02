package com.motionsalt.saltystudio.export

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.motionsalt.saltystudio.model.ProjectDoc
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer

/**
 * Renders a video in segments kept on disk. Running it again only renders segments whose picture changed,
 * so it can be paused and resumed; the final export joins the segments without encoding them again.
 */
object PreExport {
    private const val LIMIT = 2L * 1024 * 1024 * 1024

    data class Segments(val route: EncoderInfo, val files: List<Pair<Chunk, File>>, val rendered: Int)

    private fun folder(context: Context) = File(context.filesDir, "preexport").apply { mkdirs() }

    fun hasSegments(context: Context, doc: ProjectDoc, s: ExportSettings): Boolean = Exporter.routes(s).any { route ->
        Chunks.plan(doc, s, route.name).any { File(folder(context), "${it.key}.mp4").exists() }
    }

    fun render(
        context: Context, doc: ProjectDoc, s: ExportSettings, progress: (Float) -> Unit, cancelled: () -> Boolean,
    ): Segments {
        var last: Exception? = null
        for (route in Exporter.routes(s)) {
            try {
                val plan = Chunks.plan(doc, s, route.name)
                if (plan.isEmpty()) throw IOException("The timeline is empty.")
                var rendered = 0
                val files = plan.mapIndexed { i, chunk ->
                    if (cancelled()) throw ExportCancelled()
                    val file = File(folder(context), "${chunk.key}.mp4")
                    if (!file.exists()) {
                        // Only a complete segment gets the final name, so a killed process leaves nothing broken.
                        val part = File(folder(context), "${chunk.key}.part")
                        Exporter.segment(context, doc, s, route, chunk.frames, part, { progress((i + it) / plan.size) }, cancelled)
                        if (!part.renameTo(file)) throw IOException("Could not keep a rendered segment.")
                        rendered++
                    }
                    file.setLastModified(System.currentTimeMillis())
                    progress((i + 1f) / plan.size)
                    chunk to file
                }
                prune(context, files.map { it.second }.toSet())
                return Segments(route, files, rendered)
            } catch (e: ExportCancelled) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("SaltyExport", "pre-export failed on ${route.name}", e)
                last = e
            }
        }
        throw IOException(last?.message ?: "This phone cannot encode ${s.width}x${s.height}.", last)
    }

    private fun prune(context: Context, keep: Set<File>) {
        var total = 0L
        folder(context).listFiles().orEmpty().sortedByDescending { it.lastModified() }.forEach {
            total += it.length()
            if (total > LIMIT && it !in keep) it.delete()
        }
    }

    fun export(
        context: Context, doc: ProjectDoc, s: ExportSettings, out: File, progress: (Float) -> Unit, cancelled: () -> Boolean,
    ): ExportReport {
        val started = System.currentTimeMillis()
        val segments = render(context, doc, s, { progress(it * 0.95f) }, cancelled)
        val audioFile = File(context.cacheDir, "preexport-audio.m4a")
        try {
            val hasAudio = AudioMix.encode(context, doc, audioFile, cancelled)
            val bytes = try {
                join(segments, s.fps, audioFile.takeIf { hasAudio }, out)
            } catch (e: IOException) {
                // Segments that cannot be joined are useless: render the whole video instead.
                android.util.Log.w("SaltyExport", "joining failed", e)
                segments.files.forEach { it.second.delete() }
                return Exporter.export(context, doc, s, out, progress, cancelled)
            }
            progress(1f)
            val frames = segments.files.sumOf { it.first.frames.count() }
            return ExportReport(
                s.width, s.height, frames, bytes * 8 * s.fps / frames, s.bitrate, segments.route.name,
                "joined from ${segments.files.size} segments", (System.currentTimeMillis() - started) / 1000.0, routeName(segments.route),
            )
        } finally {
            audioFile.delete()
        }
    }

    private fun MediaExtractor.open(file: File): MediaFormat {
        setDataSource(file.path)
        selectTrack(0)
        return getTrackFormat(0)
    }

    /** Copies the encoded samples into one file. Returns the video bytes. */
    private fun join(segments: Segments, fps: Int, audio: File?, out: File): Long {
        val muxer = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val buffer = ByteBuffer.allocate(16 * 1024 * 1024)
        val info = MediaCodec.BufferInfo()
        var ok = false
        var bytes = 0L
        val sound = audio?.let { MediaExtractor() }
        try {
            var video = -1
            var headers: List<ByteBuffer?> = emptyList()
            val soundTrack = sound?.let { muxer.addTrack(it.open(audio)) } ?: -1
            fun copy(source: MediaExtractor, track: Int, offsetUs: Long): Long {
                var copied = 0L
                while (true) {
                    val n = source.readSampleData(buffer, 0)
                    if (n < 0) return copied
                    val key = if (source.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                    info.set(0, n, source.sampleTime + offsetUs, key)
                    muxer.writeSampleData(track, buffer, info)
                    copied += n
                    source.advance()
                }
            }
            for ((chunk, file) in segments.files) {
                val source = MediaExtractor()
                try {
                    val format = source.open(file)
                    val these = listOf("csd-0", "csd-1").map { if (format.containsKey(it)) format.getByteBuffer(it) else null }
                    if (video < 0) {
                        video = muxer.addTrack(format)
                        headers = these
                        muxer.start()
                    } else if (these != headers) throw IOException("The segments use different encoder headers.")
                    bytes += copy(source, video, chunk.frames.first * 1_000_000L / fps)
                } finally {
                    source.release()
                }
            }
            sound?.let { copy(it, soundTrack, 0) }
            muxer.stop()
            ok = true
            return bytes
        } finally {
            sound?.release()
            runCatching { muxer.release() }
            if (!ok) out.delete()
        }
    }
}
