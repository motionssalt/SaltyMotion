package com.motionsalt.saltystudio.media

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import java.security.MessageDigest

/**
 * Preview copies for large sources (docs/ARCHITECTURE.md): short side 540, H.264, a key frame
 * every half second. Export always reads the original. Main thread only.
 */
class ProxyManager(private val context: Context, private val onChanged: () -> Unit) {
    private val dir = File(context.filesDir, "proxies").apply { mkdirs() }
    private val queue = ArrayDeque<Pair<String, MediaInfo>>()
    private var running: Transformer? = null
    private val failed = mutableSetOf<String>()

    private fun file(uri: String) = File(
        dir, MessageDigest.getInstance("SHA-1").digest(uri.toByteArray()).joinToString("") { "%02x".format(it) } + ".mp4",
    )

    fun needsProxy(info: MediaInfo) = minOf(info.width, info.height) > SHORT_SIDE_LIMIT
    fun proxyFor(uri: String): Uri? = file(uri).takeIf { it.exists() }?.let { Uri.fromFile(it) }
    val pending get() = queue.size + if (running != null) 1 else 0

    fun request(uri: String, info: MediaInfo) {
        if (!needsProxy(info) || uri in failed || file(uri).exists() || queue.any { it.first == uri }) return
        queue.addLast(uri to info)
        next()
    }

    private fun next() {
        if (running != null) return
        val (uri, info) = queue.removeFirstOrNull() ?: return
        val out = file(uri)
        if (out.exists()) return next()
        val part = File(out.path + ".part")
        part.delete()
        val scale = PROXY_SHORT_SIDE.toFloat() / minOf(info.width, info.height)
        val w = (info.width * scale / 2).toInt() * 2
        val h = (info.height * scale / 2).toInt() * 2
        val started = System.currentTimeMillis()
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setEncoderFactory(
                DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(4_000_000).setiFrameIntervalSeconds(0.5f).build())
                    .build(),
            )
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    part.renameTo(out)
                    Log.i("SaltyProxy", "proxy ${w}x$h made in ${System.currentTimeMillis() - started} ms")
                    done()
                }

                override fun onError(composition: Composition, result: ExportResult, exception: ExportException) {
                    // Preview keeps using the original.
                    Log.w("SaltyProxy", "proxy failed", exception)
                    part.delete()
                    failed.add(uri)
                    done()
                }
            })
            .build()
        running = transformer
        try {
            val item = EditedMediaItem.Builder(MediaItem.fromUri(uri))
                .setEffects(Effects(emptyList(), listOf(Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT))))
                .build()
            transformer.start(item, part.path)
        } catch (e: Exception) {
            Log.w("SaltyProxy", "proxy failed to start", e)
            failed.add(uri)
            done()
        }
    }

    private fun done() {
        running = null
        onChanged()
        next()
    }

    fun cancel() {
        queue.clear()
        running?.cancel()
        running = null
    }

    companion object {
        const val SHORT_SIDE_LIMIT = 720
        const val PROXY_SHORT_SIDE = 540
    }
}
