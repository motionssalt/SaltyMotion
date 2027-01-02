package com.motionsalt.saltystudio.export

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.opengl.GLES20
import android.util.Log
import com.motionsalt.saltystudio.engine.EglCore
import com.motionsalt.saltystudio.engine.NativeEngine
import com.motionsalt.saltystudio.model.ProjectDoc
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ExportCancelled : Exception("Export cancelled")

data class ExportReport(
    val width: Int, val height: Int, val frames: Int, val videoBitrate: Long, val requestedBitrate: Int,
    val encoder: String, val mode: String, val seconds: Double,
)

/** Renders the project at a time with the engine, decoding originals. Create and use on one thread. */
class OffscreenRenderer(private val context: Context, private val doc: ProjectDoc) : AutoCloseable {
    private val engine = NativeEngine.create()
    private val decoders = HashMap<String, FrameDecoder>()

    init {
        NativeEngine.init(engine)?.let { throw IOException(it.decodeToString()) }
        NativeEngine.setProject(engine, doc.json.toByteArray())?.let { throw IOException(it.decodeToString()) }
    }

    fun draw(t: Double, width: Int, height: Int, fbo: Int, flipY: Boolean) {
        NativeEngine.clearFrames(engine)
        for (track in doc.tracks) {
            if (track.type != "video" || track.hidden) continue
            for (clip in track.clips) {
                if (t < clip.start - 1e-6 || t >= clip.end - 1e-6) {
                    if (clip.end <= t) decoders.remove(clip.id)?.close()
                    continue
                }
                val media = doc.media(clip.mediaId) ?: continue
                val decoder = decoders.getOrPut(clip.id) { FrameDecoder(context, Uri.parse(media.uri.ifEmpty { media.path })) }
                if (decoder.advanceTo(clip.inPoint + (t - clip.start) * clip.speed)) {
                    NativeEngine.setFrame(engine, clip.id.toByteArray(), decoder.texture, decoder.matrix, media.info.optInt("width"), media.info.optInt("height"), true)
                }
            }
        }
        NativeEngine.render(engine, t, width, height, fbo, flipY)?.let { throw IOException(it.decodeToString()) }
    }

    /** Reads a frame back as RGBA, top row first. For tests and parity checks, never for preview. */
    fun readFrame(t: Double, width: Int, height: Int): ByteBuffer {
        val ids = IntArray(2)
        GLES20.glGenRenderbuffers(1, ids, 0)
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, ids[0])
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, 0x8058 /* GL_RGBA8 */, width, height)
        GLES20.glGenFramebuffers(1, ids, 1)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, ids[1])
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_RENDERBUFFER, ids[0])
        draw(t, width, height, ids[1], true)
        val pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, ids[1])
        GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixels)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glDeleteFramebuffers(1, ids, 1)
        GLES20.glDeleteRenderbuffers(1, ids, 0)
        return pixels
    }

    override fun close() {
        decoders.values.forEach { it.close() }
        NativeEngine.destroy(engine)
    }
}

/** Blocking export to a local file. Call from a background thread. */
object Exporter {
    private const val TAG = "SaltyExport"
    private const val MIME = MediaFormat.MIMETYPE_VIDEO_AVC

    private data class Encoder(val name: String, val caps: MediaCodecInfo.CodecCapabilities) {
        // Nullable since SDK 37; an AVC video encoder always has both.
        val video get() = checkNotNull(caps.videoCapabilities) { "Encoder $name reports no video capabilities" }
        val control get() = checkNotNull(caps.encoderCapabilities) { "Encoder $name reports no encoder capabilities" }
    }

    private fun pickEncoder(w: Int, h: Int, fps: Int): Encoder {
        val all = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { info -> info.isEncoder && info.supportedTypes.any { it.equals(MIME, true) } }
            .map { Encoder(it.name, it.getCapabilitiesForType(MIME)) }
        // Hardware encoders are listed first by Android; take the first that can do this size.
        return all.firstOrNull { it.video.areSizeAndRateSupported(w, h, fps.toDouble()) }
            ?: all.firstOrNull { it.video.isSizeSupported(w, h) }
            ?: throw IOException("This phone cannot encode ${w}x$h. Choose a smaller resolution.")
    }

    private fun configure(encoder: Encoder, s: ExportSettings): Triple<MediaCodec, Int, String> {
        val bitrate = s.bitrate.coerceIn(encoder.video.bitrateRange.lower, encoder.video.bitrateRange.upper)
        val cq = s.mode == QualityMode.CONSTANT_QUALITY &&
            encoder.control.isBitrateModeSupported(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CQ)
        val high = encoder.caps.profileLevels.filter { it.profile == MediaCodecInfo.CodecProfileLevel.AVCProfileHigh }.maxByOrNull { it.level }
        fun format(withProfile: Boolean) = MediaFormat.createVideoFormat(MIME, s.width, s.height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_FRAME_RATE, s.fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
            setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
            if (cq) {
                setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CQ)
                setInteger(MediaFormat.KEY_QUALITY, s.quality.coerceIn(encoder.control.qualityRange.lower, encoder.control.qualityRange.upper))
            } else {
                setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
            }
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            if (withProfile && high != null) {
                setInteger(MediaFormat.KEY_PROFILE, high.profile)
                setInteger(MediaFormat.KEY_LEVEL, high.level)
            }
        }
        Log.i(TAG, "encoder ${encoder.name}: bitrate range ${encoder.video.bitrateRange}, high profile ${high != null}, CQ $cq")
        for (withProfile in listOf(true, false)) {
            val codec = MediaCodec.createByCodecName(encoder.name)
            try {
                codec.configure(format(withProfile), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                val mode = (if (cq) "constant quality ${s.quality}" else "bitrate") + if (withProfile && high != null) ", High profile" else ""
                return Triple(codec, bitrate, mode)
            } catch (e: Exception) {
                codec.release()
                if (!withProfile) throw IOException("The video encoder rejected these settings.", e)
                Log.w(TAG, "retrying without an explicit profile", e)
            }
        }
        throw IOException("The video encoder rejected these settings.")
    }

    fun export(context: Context, doc: ProjectDoc, settings: ExportSettings, out: File, progress: (Float) -> Unit, cancelled: () -> Boolean): ExportReport {
        val frames = Math.round(doc.duration * settings.fps).toInt()
        if (frames < 1) throw IOException("The timeline is empty.")
        val audioFile = File(context.cacheDir, "export-audio.m4a")
        val started = System.currentTimeMillis()
        var egl: EglCore? = null
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var renderer: OffscreenRenderer? = null
        var audio: MediaExtractor? = null
        var ok = false
        try {
            val hasAudio = AudioMix.encode(context, doc, audioFile, cancelled)
            val encoder = pickEncoder(settings.width, settings.height, settings.fps)
            val (c, bitrate, mode) = configure(encoder, settings)
            codec = c
            val input = c.createInputSurface()
            c.start()
            val core = EglCore(recordable = true).also { egl = it }
            val window = core.window(input)
            core.makeCurrent(window)
            val r = OffscreenRenderer(context, doc).also { renderer = it }
            val m = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).also { muxer = it }
            var videoTrack = -1
            var audioTrack = -1
            var bytes = 0L
            var written = 0
            val info = MediaCodec.BufferInfo()
            val audioInfo = MediaCodec.BufferInfo()
            val audioBuffer = ByteBuffer.allocate(256 * 1024)

            fun writeAudio(untilUs: Long) {
                val a = audio ?: return
                while (a.sampleTime in 0..untilUs) {
                    val n = a.readSampleData(audioBuffer, 0)
                    if (n < 0) break
                    audioInfo.set(0, n, a.sampleTime, MediaCodec.BUFFER_FLAG_KEY_FRAME)
                    m.writeSampleData(audioTrack, audioBuffer, audioInfo)
                    a.advance()
                }
            }

            fun drain(end: Boolean) {
                var idle = 0
                while (true) {
                    val o = c.dequeueOutputBuffer(info, if (end) 10_000 else 0)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        videoTrack = m.addTrack(c.outputFormat)
                        if (hasAudio) {
                            val a = MediaExtractor().apply { setDataSource(audioFile.path); selectTrack(0) }
                            audio = a
                            audioTrack = m.addTrack(a.getTrackFormat(0))
                        }
                        m.start()
                    } else if (o >= 0) {
                        idle = 0
                        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            m.writeSampleData(videoTrack, c.getOutputBuffer(o)!!, info)
                            bytes += info.size
                            written++
                            writeAudio(info.presentationTimeUs)
                        }
                        c.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                    } else {
                        if (!end) return
                        if (++idle > 500) throw IOException("The video encoder stopped responding")
                    }
                }
            }

            for (i in 0 until frames) {
                if (cancelled()) throw ExportCancelled()
                core.makeCurrent(window)
                r.draw(i.toDouble() / settings.fps, settings.width, settings.height, 0, false)
                core.present(window, i * 1_000_000_000L / settings.fps)
                drain(false)
                progress((i + 1f) / frames)
            }
            c.signalEndOfInputStream()
            drain(true)
            writeAudio(Long.MAX_VALUE)
            m.stop()
            ok = true
            val duration = frames.toDouble() / settings.fps
            return ExportReport(
                settings.width, settings.height, written, (bytes * 8 / duration).toLong(), bitrate, encoder.name, mode,
                (System.currentTimeMillis() - started) / 1000.0,
            ).also { Log.i(TAG, it.toString()) }
        } finally {
            runCatching { renderer?.close() }
            runCatching { egl?.release() }
            codec?.let { runCatching { it.stop() }; it.release() }
            runCatching { muxer?.release() }
            audio?.release()
            audioFile.delete()
            if (!ok) out.delete()
        }
    }
}
