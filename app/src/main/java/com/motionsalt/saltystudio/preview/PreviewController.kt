package com.motionsalt.saltystudio.preview

import android.content.Context
import android.graphics.SurfaceTexture
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLSurface
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import com.motionsalt.saltystudio.engine.EglCore
import com.motionsalt.saltystudio.engine.NativeEngine
import com.motionsalt.saltystudio.model.AutoScale
import com.motionsalt.saltystudio.model.PreviewRes
import com.motionsalt.saltystudio.model.ProjectDoc
import com.motionsalt.saltystudio.model.Track
import com.motionsalt.saltystudio.model.TrackTimeline
import kotlin.math.abs

data class PreviewStats(
    val renderFps: Double = 0.0, val renderMs: Double = 0.0, val droppedFrames: Int = 0,
    val videoFrames: Long = 0, val decoder: String = "", val maxDriftMs: Long = 0,
)

/**
 * Preview: one hardware-decoding player per track writes into an external texture; the engine
 * composes those textures into the preview surface once per display frame. No CPU read-back.
 * Public methods are called on the main thread.
 */
class PreviewController(
    private val context: Context,
    private val proxyFor: (String) -> Uri?,
    private val onPosition: (Double) -> Unit,
    private val onPlayingChanged: (Boolean) -> Unit,
    private val onError: (String?) -> Unit,
    private val onAutoScale: (Float) -> Unit = {},
) {
    private val main = Handler(Looper.getMainLooper())
    private val glThread = HandlerThread("preview-gl").apply { start() }
    private val gl = Handler(glThread.looper)

    // GL thread state
    private var egl: EglCore? = null
    private var engine = 0L
    private var window: EGLSurface? = null
    private var renderQueued = false
    private var glTime = 0.0
    private var glDoc: ProjectDoc? = null

    private inner class Lane(val trackId: String, val video: Boolean) {
        var timeline = TrackTimeline(emptyList())
        var signature = ""
        var active = -1
        val player: ExoPlayer = ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true)).build()
        var texture = 0
        var surfaceTexture: SurfaceTexture? = null
        var surface: Surface? = null
        val matrix = FloatArray(16)
        @Volatile var hasFrame = false
        @Volatile var pendingFrames = 0
        var released = false
    }

    private val lanes = LinkedHashMap<String, Lane>()
    private var doc: ProjectDoc? = null
    private var time = 0.0
    private var playing = false
    private var scrubbing = false
    private var lastTickNs = 0L
    @Volatile var stats = PreviewStats()
        private set
    private var dropped = 0
    private var videoFrames = 0L
    private var decoder = ""
    private var maxDrift = 0L
    private var framesInWindow = 0
    private var windowStartNs = 0L
    private var renderFps = 0.0

    private val tick = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!playing) return
            advance(frameTimeNanos)
            if (playing) Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        gl.post {
            try {
                egl = EglCore()
                engine = NativeEngine.create()
                NativeEngine.init(engine)?.let { report(it.decodeToString()) }
            } catch (e: Exception) {
                report("The graphics engine could not start: ${e.message}")
            }
        }
    }

    private fun report(message: String?) { main.post { onError(message) } }

    fun setSurface(surface: Surface?) {
        if (surface == null) {
            // Wait so the surface is no longer in use when Android destroys it.
            val latch = java.util.concurrent.CountDownLatch(1)
            gl.post {
                window?.let { egl?.destroySurface(it) }
                window = null
                latch.countDown()
            }
            latch.await(1, java.util.concurrent.TimeUnit.SECONDS)
        } else {
            gl.post {
                window?.let { egl?.destroySurface(it) }
                window = runCatching { egl?.window(surface) }.onFailure { Log.w(TAG, "surface", it) }.getOrNull()
                queueRender()
            }
        }
    }

    fun surfaceChanged() { gl.post { queueRender() } }

    fun setProject(next: ProjectDoc, force: Boolean = false) {
        doc = next
        val tracks = next.tracks.filter { it.clips.isNotEmpty() }.take(MAX_LANES)
        val wanted = tracks.map { it.id }.toSet()
        lanes.keys.filter { it !in wanted }.toList().forEach { releaseLane(lanes.remove(it)!!) }
        for (track in tracks) load(track, next, force)
        syncLanes()
        val json = next.json.toByteArray()
        gl.post {
            glDoc = next
            if (engine != 0L) NativeEngine.setProject(engine, json)?.let { report(it.decodeToString()) }
            queueRender()
        }
        seek(time.coerceIn(0.0, next.duration), exact = true)
        main.removeCallbacks(redraw)
        main.postDelayed(redraw, 700)
        redraws = 0
    }

    // A paused preview has been seen to stay empty now and then: ask again while a picture is still missing.
    private var redraws = 0
    private val redraw: Runnable = Runnable {
        if (playing) return@Runnable
        val missing = lanes.values.filter { it.video && !it.hasFrame && it.timeline.indexAt(time) >= 0 }
        if (missing.isEmpty()) return@Runnable
        Log.w(TAG, "no frame yet for ${missing.size} lane(s), seeking again")
        missing.forEach { lane -> lane.surface?.let { lane.player.setVideoSurface(it) } }
        seek(time, exact = true)
        if (++redraws < 5) main.postDelayed(redrawAgain, 700)
    }
    private val redrawAgain = Runnable { redraw.run() }

    private fun load(track: Track, project: ProjectDoc, force: Boolean) {
        val lane = lanes.getOrPut(track.id) { createLane(track.id, track.type == "video" && !track.hidden) }
        lane.timeline = TrackTimeline(track.clips)
        val items = track.clips.map { clip ->
            val media = project.media(clip.mediaId)
            val source = media?.uri?.ifEmpty { media.path } ?: ""
            val uri = proxyFor(source) ?: Uri.parse(source)
            MediaItem.Builder().setUri(uri).setMediaId(clip.id)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs((clip.inPoint * 1000).toLong())
                        .setEndPositionMs((clip.outPoint * 1000).toLong()).build(),
                ).build()
        }
        // Only rebuild the playlist when sources or trims change, not for effect edits.
        val signature = items.joinToString { "${it.mediaId}|${it.localConfiguration?.uri}|${it.clippingConfiguration.startPositionMs}|${it.clippingConfiguration.endPositionMs}" }
        if (force || signature != lane.signature) {
            lane.signature = signature
            lane.active = -1
            lane.hasFrame = false
            lane.player.setMediaItems(items)
            lane.player.prepare()
        }
    }

    private fun createLane(trackId: String, video: Boolean): Lane {
        val lane = Lane(trackId, video)
        lane.player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                onError("A clip cannot be played (${error.errorCodeName}). The file may be missing, damaged or unsupported.")
                pause()
            }
        })
        lane.player.addAnalyticsListener(object : AnalyticsListener {
            override fun onDroppedVideoFrames(eventTime: AnalyticsListener.EventTime, droppedFrames: Int, elapsedMs: Long) {
                dropped += droppedFrames
            }

            override fun onVideoDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) {
                decoder = decoderName
            }
        })
        if (video) gl.post {
            if (egl == null || lane.released) return@post
            lane.texture = EglCore.externalTexture()
            val st = SurfaceTexture(lane.texture)
            st.setOnFrameAvailableListener({
                lane.pendingFrames++
                queueRender()
            }, gl)
            lane.surfaceTexture = st
            val surface = Surface(st)
            lane.surface = surface
            main.post {
                if (lane.released) return@post
                lane.player.setVideoSurface(surface)
                // The surface arrives after prepare(); ask for the picture again so a paused preview is never left empty.
                lane.player.seekTo(lane.player.currentMediaItemIndex, lane.player.currentPosition)
            }
        }
        return lane
    }

    private fun releaseLane(lane: Lane) {
        lane.released = true
        lane.player.release()
        gl.post {
            lane.surface?.release()
            lane.surfaceTexture?.release()
            if (lane.texture != 0) EglCore.deleteTexture(lane.texture)
        }
    }

    fun play() {
        val d = doc ?: return
        if (playing || d.duration <= 0) return
        if (time >= d.duration - 0.05) seek(0.0, exact = true)
        endScrub()
        playing = true
        playingForGl = true
        lastTickNs = 0
        onPlayingChanged(true)
        Choreographer.getInstance().postFrameCallback(tick)
    }

    fun pause() {
        if (!playing) return
        playing = false
        playingForGl = false
        lanes.values.forEach { it.player.playWhenReady = false }
        Choreographer.getInstance().removeFrameCallback(tick)
        onPlayingChanged(false)
    }

    /** The timeline clock: the first lane's player while it plays, the display clock in gaps. */
    private fun advance(nowNs: Long) {
        val d = doc ?: return
        val dt = if (lastTickNs == 0L) 0.0 else (nowNs - lastTickNs) / 1e9
        lastTickNs = nowNs
        val master = lanes.values.firstOrNull()
        val index = master?.timeline?.indexAt(time) ?: -1
        var next = time + dt
        if (master != null && index >= 0 && master.active == index) {
            val p = master.player
            next = when {
                p.currentMediaItemIndex > index -> maxOf(time, master.timeline.timeAt(p.currentMediaItemIndex, p.currentPosition))
                p.playbackState == Player.STATE_ENDED -> master.timeline.clips[index].end
                p.playbackState == Player.STATE_BUFFERING -> time
                else -> maxOf(time, master.timeline.timeAt(index, p.currentPosition))
            }
            if (p.currentMediaItemIndex > index) master.active = p.currentMediaItemIndex
        }
        if (next >= d.duration) {
            if (d.loop) {
                seek(0.0, exact = true)
                return
            }
            setTime(d.duration)
            pause()
            return
        }
        setTime(next)
        lanes.values.forEach { sync(it) }
    }

    private fun sync(lane: Lane) {
        val index = lane.timeline.indexAt(time)
        val p = lane.player
        if (index < 0) {
            p.playWhenReady = false
            lane.active = -1
            return
        }
        val clip = lane.timeline.clips[index]
        val speed = clip.speed.toFloat()
        if (p.playbackParameters.speed != speed) p.playbackParameters = PlaybackParameters(speed, speed)
        p.volume = if (doc?.tracks?.firstOrNull { it.id == lane.trackId }?.muted == true) 0f else clip.volume.coerceAtMost(1f)
        val wanted = lane.timeline.offsetMs(index, time)
        val drift = if (p.currentMediaItemIndex == index) p.currentPosition - wanted else Long.MAX_VALUE
        val isMaster = lane === lanes.values.first()
        if (lane.active != index || (!isMaster && abs(drift) > 120)) {
            if (p.currentMediaItemIndex != index || abs(drift) > 80) p.seekTo(index, wanted)
            lane.active = index
        } else if (drift != Long.MAX_VALUE) {
            maxDrift = maxOf(maxDrift, abs(drift))
        }
        p.playWhenReady = playing
    }

    fun beginScrub() {
        pause()
        if (!scrubbing) {
            scrubbing = true
            lanes.values.forEach { it.player.isScrubbingModeEnabled = true }
        }
    }

    fun endScrub() {
        if (!scrubbing) return
        scrubbing = false
        lanes.values.forEach { it.player.isScrubbingModeEnabled = false }
        seek(time, exact = true)
    }

    fun seek(t: Double, exact: Boolean = false) {
        val d = doc ?: return
        setTime(t.coerceIn(0.0, d.duration))
        // The very end shows the last frame rather than the background.
        val shown = minOf(time, maxOf(0.0, d.duration - 0.5 / d.fps))
        for (lane in lanes.values) {
            val index = lane.timeline.indexAt(shown)
            lane.active = index
            if (index >= 0) lane.player.seekTo(index, lane.timeline.offsetMs(index, shown))
        }
        if (playing && exact) lanes.values.forEach { sync(it) }
    }

    private fun setTime(t: Double) {
        time = t
        onPosition(t)
        gl.post {
            glTime = t
            queueRender()
        }
    }

    /** GL thread. Several requests within one display frame give one render. */
    private fun queueRender() {
        if (renderQueued) return
        renderQueued = true
        gl.post { render() }
    }

    private fun render() {
        renderQueued = false
        val core = egl ?: return
        val surface = window ?: return
        val d = glDoc ?: return
        if (engine == 0L) return
        val start = System.nanoTime()
        core.makeCurrent(surface)
        val shown = minOf(glTime, maxOf(0.0, d.duration - 0.5 / d.fps))
        NativeEngine.clearFrames(engine)
        val snapshot = synchronized(lanesForGl) { lanesForGl.toList() }
        for (lane in snapshot) {
            val st = lane.surfaceTexture ?: continue
            if (lane.pendingFrames > 0) {
                lane.pendingFrames = 0
                runCatching { st.updateTexImage() }.onFailure { Log.w(TAG, "updateTexImage", it) }
                st.getTransformMatrix(lane.matrix)
                lane.hasFrame = true
                videoFrames++
            }
            if (!lane.hasFrame) continue
            val clip = d.tracks.firstOrNull { it.id == lane.trackId }?.clips?.firstOrNull { shown >= it.start - 1e-4 && shown < it.end - 1e-4 } ?: continue
            val info = d.media(clip.mediaId)?.info ?: continue
            NativeEngine.setFrame(engine, clip.id.toByteArray(), lane.texture, lane.matrix, info.optInt("width", 16), info.optInt("height", 9), true)
        }
        val (w, h) = core.size(surface)
        NativeEngine.render(engine, shown, w, h, 0, false, NativeEngine.ALPHA_CHECKERBOARD)?.let { report(it.decodeToString()) }
        core.present(surface)
        val now = System.nanoTime()
        framesInWindow++
        if (now - windowStartNs > 500_000_000L) {
            renderFps = framesInWindow * 1e9 / (now - windowStartNs)
            windowStartNs = now
            framesInWindow = 0
        }
        stats = PreviewStats(renderFps, (now - start) / 1e6, dropped, videoFrames, decoder, maxDrift)
        if (d.previewRes == PreviewRes.AUTO && playingForGl) {
            val before = autoScale.scale
            val after = autoScale.frame((now - start) / 1e6, 1000.0 / d.fps)
            if (after != before) main.post { onAutoScale(after) }
        }
    }

    private val lanesForGl = mutableListOf<Lane>()
    private val autoScale = AutoScale()
    @Volatile private var playingForGl = false

    /** Publishes the lane list to the GL thread after it changed. */
    private fun syncLanes() {
        synchronized(lanesForGl) {
            lanesForGl.clear()
            lanesForGl.addAll(lanes.values.filter { it.video })
        }
    }

    fun release() {
        main.removeCallbacks(redraw)
        main.removeCallbacks(redrawAgain)
        pause()
        synchronized(lanesForGl) { lanesForGl.clear() }
        lanes.values.toList().forEach { releaseLane(it) }
        lanes.clear()
        gl.post {
            window?.let { egl?.destroySurface(it) }
            window = null
            if (engine != 0L) NativeEngine.destroy(engine)
            engine = 0
            egl?.release()
            egl = null
            EGL14.eglReleaseThread()
            glThread.quitSafely()
        }
    }

    companion object {
        private const val TAG = "SaltyPreview"
        const val MAX_LANES = 3
    }
}
