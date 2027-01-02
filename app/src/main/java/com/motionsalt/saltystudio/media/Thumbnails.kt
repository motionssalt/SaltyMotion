package com.motionsalt.saltystudio.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Small frames of video sources for the timeline, one per [STEP] seconds of source, decoded off the UI thread. */
object Thumbnails {
    const val STEP = 2.0
    private val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val oneAtATime = Mutex()

    fun key(uri: String, index: Int) = "$uri#$index"
    fun get(uri: String, index: Int): Bitmap? = cache.get(key(uri, index))

    suspend fun load(context: Context, uri: String, indices: List<Int>, onReady: () -> Unit) = withContext(Dispatchers.IO) {
        oneAtATime.withLock {
            val missing = indices.filter { get(uri, it) == null }
            if (missing.isEmpty()) return@withLock
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(uri))
                for (i in missing) {
                    val frame = retriever.getScaledFrameAtTime((i * STEP * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 96, 96) ?: continue
                    cache.put(key(uri, i), frame)
                    onReady()
                }
            } catch (e: Exception) {
                android.util.Log.w("Thumbnails", "no frames for a source", e)
            } finally {
                retriever.release()
            }
        }
    }
}
