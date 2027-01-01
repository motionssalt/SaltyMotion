package com.motionsalt.saltystudio.export

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import com.motionsalt.saltystudio.engine.EglCore
import java.io.IOException
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/**
 * Sequential hardware decoding into an external texture, for export: [advanceTo] leaves the
 * frame shown at a source time in [texture]. Create and use on the GL thread.
 */
class FrameDecoder(context: Context, uri: Uri) : AutoCloseable {
    val texture = EglCore.externalTexture()
    val matrix = FloatArray(16)
    private val arrived = Semaphore(0)
    private val thread = HandlerThread("decoder-frames").apply { start() }
    private val surfaceTexture = SurfaceTexture(texture)
    private val surface = Surface(surfaceTexture)
    private val extractor = MediaExtractor()
    private val codec: MediaCodec
    private val info = MediaCodec.BufferInfo()
    private var inputDone = false
    private var outputDone = false
    private var shownUs = Long.MIN_VALUE
    private var aheadIndex = -1
    private var aheadUs = 0L

    init {
        surfaceTexture.setOnFrameAvailableListener({ arrived.release() }, Handler(thread.looper))
        extractor.setDataSource(context, uri, null)
        val track = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
        } ?: throw IOException("No video track")
        extractor.selectTrack(track)
        val format = extractor.getTrackFormat(track)
        codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        codec.configure(format, surface, null, 0)
        codec.start()
    }

    /** Returns false until a first picture exists. Times must not go backwards by much. */
    fun advanceTo(seconds: Double): Boolean {
        val target = (seconds * 1e6).toLong() + 1000
        if (shownUs == Long.MIN_VALUE && target > 2_000_000) seek(target)
        else if (shownUs != Long.MIN_VALUE && (target < shownUs || target - shownUs > 3_000_000)) seek(target)
        var held = -1
        var heldUs = 0L
        var stalls = 0
        while (true) {
            if (aheadIndex >= 0) {
                if (aheadUs > target && (held >= 0 || shownUs != Long.MIN_VALUE)) break
                if (held >= 0) codec.releaseOutputBuffer(held, false)
                held = aheadIndex
                heldUs = aheadUs
                aheadIndex = -1
                continue
            }
            if (outputDone) break
            feed()
            val index = codec.dequeueOutputBuffer(info, 10_000)
            if (index >= 0) {
                stalls = 0
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                if (info.size > 0) {
                    aheadIndex = index
                    aheadUs = info.presentationTimeUs
                } else codec.releaseOutputBuffer(index, false)
            } else if (++stalls > 500) {
                throw IOException("The video decoder stopped responding")
            }
            // Decoders may own very few buffers: never sit on a frame that is already too old.
            if (held >= 0 && aheadIndex >= 0 && aheadUs <= target) {
                codec.releaseOutputBuffer(held, false)
                held = -1
            }
        }
        if (held >= 0) {
            arrived.drainPermits()
            codec.releaseOutputBuffer(held, true)
            if (!arrived.tryAcquire(2, TimeUnit.SECONDS)) throw IOException("A decoded frame never arrived")
            surfaceTexture.updateTexImage()
            surfaceTexture.getTransformMatrix(matrix)
            shownUs = heldUs
        }
        return shownUs != Long.MIN_VALUE
    }

    private fun feed() {
        if (inputDone) return
        val index = codec.dequeueInputBuffer(0)
        if (index < 0) return
        val size = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
        if (size < 0) {
            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            inputDone = true
        } else {
            codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
            extractor.advance()
        }
    }

    private fun seek(targetUs: Long) {
        extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        codec.flush()
        aheadIndex = -1
        inputDone = false
        outputDone = false
        shownUs = Long.MIN_VALUE
    }

    override fun close() {
        runCatching { codec.stop() }
        codec.release()
        extractor.release()
        surface.release()
        surfaceTexture.release()
        EglCore.deleteTexture(texture)
        thread.quitSafely()
    }
}
