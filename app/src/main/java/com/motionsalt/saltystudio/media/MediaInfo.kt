package com.motionsalt.saltystudio.media

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject

/** Facts about one imported file. [width] and [height] are as displayed (rotation applied). */
data class MediaInfo(
    val width: Int, val height: Int, val fps: Double, val duration: Double, val codec: String,
    val audioTracks: Int, val rotation: Int, val hdr: Boolean,
) {
    fun toJson() = JSONObject().put("width", width).put("height", height).put("fps", fps).put("duration", duration)
        .put("codec", codec).put("audioTracks", audioTracks).put("rotation", rotation).put("hdr", hdr)
}

class UnreadableMediaException(message: String, cause: Throwable? = null) : Exception(message, cause)

object MediaProbe {
    fun name(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) return it.getString(0)
            }
        }
        return uri.lastPathSegment ?: "video"
    }

    private fun MediaFormat.int(key: String, def: Int) = if (containsKey(key)) getInteger(key) else def

    private fun audioInfo(ex: MediaExtractor, tracks: Int): MediaInfo {
        val f = (0 until ex.trackCount).map { ex.getTrackFormat(it) }
            .first { it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
        val duration = if (f.containsKey(MediaFormat.KEY_DURATION)) f.getLong(MediaFormat.KEY_DURATION) / 1e6 else 0.0
        if (duration <= 0) throw UnreadableMediaException("This file is damaged or incomplete.")
        return MediaInfo(0, 0, 0.0, duration, f.getString(MediaFormat.KEY_MIME)!!, tracks, 0, false)
    }

    fun read(context: Context, uri: Uri): MediaInfo {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(context, uri, null)
            var video: MediaFormat? = null
            var videoTrack = -1
            var audio = 0
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") && video == null) { video = f; videoTrack = i }
                if (mime.startsWith("audio/")) audio++
            }
            if (video == null && audio > 0) return audioInfo(ex, audio)
            val f = video ?: throw UnreadableMediaException("This file has no video or sound.")
            val mime = f.getString(MediaFormat.KEY_MIME)!!
            if (android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS)
                    .codecInfos.none { c -> !c.isEncoder && c.supportedTypes.any { it.equals(mime, true) } }
            ) throw UnreadableMediaException("This phone cannot decode $mime.")
            val rotation = ((f.int("rotation-degrees", 0) % 360) + 360) % 360
            var w = f.int(MediaFormat.KEY_WIDTH, 0)
            var h = f.int(MediaFormat.KEY_HEIGHT, 0)
            if (rotation == 90 || rotation == 270) w = h.also { h = w }
            val duration = if (f.containsKey(MediaFormat.KEY_DURATION)) f.getLong(MediaFormat.KEY_DURATION) / 1e6 else 0.0
            if (w <= 0 || h <= 0 || duration <= 0) throw UnreadableMediaException("This file is damaged or incomplete.")
            // Average frame rate from the first second of samples; the format value is often missing.
            var fps = f.int(MediaFormat.KEY_FRAME_RATE, 0).toDouble()
            if (fps <= 0) {
                ex.selectTrack(videoTrack)
                var count = 0
                var first = Long.MAX_VALUE
                var last = Long.MIN_VALUE
                while (count < 120 && ex.sampleTime >= 0) {
                    first = minOf(first, ex.sampleTime); last = maxOf(last, ex.sampleTime); count++
                    if (!ex.advance()) break
                }
                fps = if (count > 1 && last > first) (count - 1) * 1e6 / (last - first) else 30.0
            }
            val transfer = f.int(MediaFormat.KEY_COLOR_TRANSFER, 0)
            val hdr = transfer == MediaFormat.COLOR_TRANSFER_ST2084 || transfer == MediaFormat.COLOR_TRANSFER_HLG
            return MediaInfo(w, h, fps, duration, mime, audio, rotation, hdr)
        } catch (e: UnreadableMediaException) {
            throw e
        } catch (e: Exception) {
            throw UnreadableMediaException("This file cannot be read (unsupported or damaged).", e)
        } finally {
            ex.release()
        }
    }
}
