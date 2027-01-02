package com.motionsalt.saltystudio.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs

/** Loudness peaks (0..1) of sound sources, [PER_SECOND] per second, decoded off the UI thread and cached. */
object Waveforms {
    const val PER_SECOND = 50
    private val cache = object : LruCache<String, FloatArray>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: FloatArray) = value.size * 4
    }
    private val oneAtATime = Mutex()

    fun get(uri: String): FloatArray? = cache.get(uri)

    /** The loudest peak between two source times in seconds; 0 outside the data. */
    fun peakBetween(peaks: FloatArray, from: Double, to: Double): Float {
        val first = (from * PER_SECOND).toInt().coerceAtLeast(0)
        val last = maxOf(first + 1, (to * PER_SECOND).toInt()).coerceAtMost(peaks.size)
        var max = 0f
        for (i in first until last) max = maxOf(max, peaks[i])
        return max
    }

    /** Folds interleaved 16-bit samples starting at [startSeconds] into [into]. */
    fun accumulate(into: FloatArray, samples: ShortArray, channels: Int, rate: Int, startSeconds: Double) {
        if (channels <= 0 || rate <= 0) return
        for (i in samples.indices) {
            val slot = ((startSeconds + (i / channels).toDouble() / rate) * PER_SECOND).toInt()
            if (slot < 0 || slot >= into.size) continue
            into[slot] = maxOf(into[slot], abs(samples[i].toInt()) / 32768f)
        }
    }

    suspend fun load(context: Context, uri: String) = withContext(Dispatchers.IO) {
        oneAtATime.withLock {
            if (get(uri) != null) return@withLock
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(context, Uri.parse(uri), null)
                val track = (0 until extractor.trackCount).firstOrNull {
                    extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                } ?: return@withLock
                extractor.selectTrack(track)
                val format = extractor.getTrackFormat(track)
                val seconds = format.getLong(MediaFormat.KEY_DURATION) / 1e6
                val peaks = FloatArray((seconds.coerceAtMost(3600.0) * PER_SECOND).toInt() + 1)
                var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
                codec = decoder
                decoder.configure(format, null, null, 0)
                decoder.start()
                val info = MediaCodec.BufferInfo()
                var inputDone = false
                var idle = 0
                while (idle < 500) {
                    ensureActive()
                    if (!inputDone) {
                        val i = decoder.dequeueInputBuffer(0)
                        if (i >= 0) {
                            val n = extractor.readSampleData(decoder.getInputBuffer(i)!!, 0)
                            if (n < 0) {
                                decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(i, 0, n, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                    val o = decoder.dequeueOutputBuffer(info, 10_000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        channels = decoder.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        rate = decoder.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    } else if (o >= 0) {
                        idle = 0
                        val shorts = decoder.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()).asShortBuffer()
                        shorts.limit((info.offset + info.size) / 2)
                        shorts.position(info.offset / 2)
                        val data = ShortArray(shorts.remaining()).also { shorts.get(it) }
                        decoder.releaseOutputBuffer(o, false)
                        accumulate(peaks, data, channels, rate, info.presentationTimeUs / 1e6)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    } else idle++
                }
                cache.put(uri, peaks)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("Waveforms", "no waveform for a source", e)
            } finally {
                codec?.release()
                extractor.release()
            }
        }
    }
}
