package com.motionsalt.saltystudio.export

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.motionsalt.saltystudio.model.Clip
import com.motionsalt.saltystudio.model.ProjectDoc
import java.io.File
import java.io.IOException
import java.nio.ByteOrder

private const val RATE = 48_000

/** Streams one clip's audio as 48 kHz stereo, resampled for the clip speed (pitch follows speed). */
private class ClipAudio(context: Context, uri: Uri, private val clip: Clip) : AutoCloseable {
    private val extractor = MediaExtractor()
    private var codec: MediaCodec? = null
    private var channels = 2
    private var rate = RATE
    private var chunk = ShortArray(0)
    private var chunkStart = 0.0  // source seconds of chunk[0]
    private var inputDone = false
    private var outputDone = false
    private val info = MediaCodec.BufferInfo()

    init {
        extractor.setDataSource(context, uri, null)
        val track = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        }
        if (track != null) {
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!).apply {
                configure(format, null, null, 0)
                start()
            }
            extractor.seekTo((maxOf(0.0, clip.inPoint - 0.5) * 1e6).toLong(), MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        }
    }

    private fun decodeChunk(): Boolean {
        val c = codec ?: return false
        var idle = 0
        while (!outputDone && idle < 500) {
            if (!inputDone) {
                val i = c.dequeueInputBuffer(0)
                if (i >= 0) {
                    val n = extractor.readSampleData(c.getInputBuffer(i)!!, 0)
                    if (n < 0) {
                        c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        c.queueInputBuffer(i, 0, n, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val o = c.dequeueOutputBuffer(info, 10_000)
            if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                channels = c.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                rate = c.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else if (o >= 0) {
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                val shorts = c.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()).asShortBuffer()
                shorts.limit((info.offset + info.size) / 2)
                shorts.position(info.offset / 2)
                val data = ShortArray(shorts.remaining()).also { shorts.get(it) }
                c.releaseOutputBuffer(o, false)
                if (data.isNotEmpty()) {
                    chunk = data
                    chunkStart = info.presentationTimeUs / 1e6
                    return true
                }
            } else idle++
        }
        return false
    }

    /** Adds the clip's samples for output frames [from, from+frames) into [mix]. */
    fun mixInto(mix: FloatArray, from: Long, frames: Int) {
        if (codec == null) return
        val first = Math.round(clip.start * RATE)
        val last = Math.round(clip.end * RATE)
        for (i in 0 until frames) {
            val out = from + i
            if (out < first || out >= last) continue
            val t = clip.inPoint + (out - first).toDouble() / RATE * clip.speed
            while (chunk.isEmpty() || t >= chunkStart + (chunk.size / channels).toDouble() / rate) {
                if (!decodeChunk()) return
            }
            val index = ((t - chunkStart) * rate).toInt()
            if (index < 0 || index >= chunk.size / channels) continue
            val left = chunk[index * channels]
            val right = chunk[index * channels + if (channels > 1) 1 else 0]
            mix[i * 2] += left * clip.volume
            mix[i * 2 + 1] += right * clip.volume
        }
    }

    override fun close() {
        codec?.let { runCatching { it.stop() }; it.release() }
        extractor.release()
    }
}

object AudioMix {
    /** Writes the mixed audio of [doc] to [out] as AAC. Returns false if the project is silent. */
    fun encode(context: Context, doc: ProjectDoc, out: File, cancelled: () -> Boolean, bitrate: Int = 192_000): Boolean {
        val audible = doc.tracks.filter { !it.muted && !it.hidden }.flatMap { it.clips }.filter { c ->
            c.volume > 0 && (doc.media(c.mediaId)?.info?.optInt("audioTracks", 0) ?: 0) > 0
        }
        if (audible.isEmpty()) return false
        val total = Math.round(doc.duration * RATE)
        val sources = HashMap<String, ClipAudio>()
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, RATE, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var muxer: MediaMuxer? = null
        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            muxer = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var track = -1
            var written = 0L
            var sentEnd = false
            val info = MediaCodec.BufferInfo()
            var idle = 0
            while (true) {
                if (cancelled()) throw ExportCancelled()
                if (!sentEnd) {
                    val i = encoder.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val buffer = encoder.getInputBuffer(i)!!.order(ByteOrder.nativeOrder())
                        buffer.clear()
                        val frames = minOf(1024L, total - written).toInt()
                        if (frames <= 0) {
                            encoder.queueInputBuffer(i, 0, 0, written * 1_000_000 / RATE, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sentEnd = true
                        } else {
                            val mix = FloatArray(frames * 2)
                            val now = written.toDouble() / RATE
                            for (c in audible) {
                                if (c.end <= now || c.start >= now + frames.toDouble() / RATE) continue
                                sources.getOrPut(c.id) {
                                    val m = doc.media(c.mediaId)!!
                                    ClipAudio(context, Uri.parse(m.uri.ifEmpty { m.path }), c)
                                }.mixInto(mix, written, frames)
                            }
                            for (s in mix) buffer.putShort(s.coerceIn(-32768f, 32767f).toInt().toShort())
                            encoder.queueInputBuffer(i, 0, frames * 4, written * 1_000_000 / RATE, 0)
                            written += frames
                            audible.filter { it.end <= now }.forEach { sources.remove(it.id)?.close() }
                        }
                    }
                }
                val o = encoder.dequeueOutputBuffer(info, 10_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    track = muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                } else if (o >= 0) {
                    idle = 0
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                        muxer.writeSampleData(track, encoder.getOutputBuffer(o)!!, info)
                    }
                    encoder.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (sentEnd && ++idle > 500) throw IOException("The audio encoder stopped responding")
            }
            muxer.stop()
            return true
        } finally {
            sources.values.forEach { it.close() }
            runCatching { encoder.stop() }
            encoder.release()
            runCatching { muxer?.release() }
        }
    }
}
