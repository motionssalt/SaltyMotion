package com.motionsalt.saltystudio.ui

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.motionsalt.saltystudio.design.*
import com.motionsalt.saltystudio.model.PreviewRes
import com.motionsalt.saltystudio.model.fitCanvas
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

const val MIN_ZOOM = 0.25f
const val MAX_ZOOM = 4f

/**
 * The canvas is laid out by Compose as exactly the project's rectangle, centred in this area, and the engine
 * fills that surface. Centring therefore never depends on GL timing.
 */
@Composable
fun PreviewArea(vm: EditorViewModel, zoom: Float, onZoom: (Float) -> Unit, debug: Boolean, onImport: () -> Unit, modifier: Modifier = Modifier) {
    val doc = vm.doc
    val currentZoom by rememberUpdatedState(zoom)
    BoxWithConstraints(
        modifier.fillMaxWidth().clipToBounds().background(Salty.viewport).testTag("preview").pointerInput(Unit) {
            detectTransformGestures { _, _, change, _ -> if (change != 1f) onZoom((currentZoom * change).coerceIn(MIN_ZOOM, MAX_ZOOM)) }
        },
        Alignment.Center,
    ) {
        val density = LocalDensity.current
        val fit = fitCanvas(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), doc.width, doc.height, zoom)
        val scale = if (doc.previewRes == PreviewRes.AUTO) vm.autoScale else doc.previewRes.scale
        // Full means one pixel per screen pixel, never more than the project has.
        val full = minOf(fit.width, doc.width.toFloat())
        val bufferW = (full * scale).roundToInt().coerceAtLeast(2)
        val bufferH = (bufferW * doc.height.toFloat() / doc.width).roundToInt().coerceAtLeast(2)
        Box(Modifier.requiredSize(with(density) { fit.width.toDp() }, with(density) { fit.height.toDp() }).testTag("canvas")) {
            AndroidView(
                factory = { context ->
                    SurfaceView(context).apply {
                        holder.addCallback(object : SurfaceHolder.Callback {
                            override fun surfaceCreated(h: SurfaceHolder) = vm.preview.setSurface(h.surface)
                            override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, ht: Int) = vm.preview.surfaceChanged()
                            override fun surfaceDestroyed(h: SurfaceHolder) = vm.preview.setSurface(null)
                        })
                    }
                },
                update = { it.holder.setFixedSize(bufferW, bufferH) },
                modifier = Modifier.fillMaxSize(),
            )
            if (doc.safeZones) Canvas(Modifier.fillMaxSize().testTag("safe_zones_overlay")) {
                // Action safe at 90 %, title safe at 80 %.
                for (inset in listOf(0.05f, 0.1f)) drawRect(
                    Color(0xA0FFFFFF), Offset(size.width * inset, size.height * inset),
                    androidx.compose.ui.geometry.Size(size.width * (1 - 2 * inset), size.height * (1 - 2 * inset)),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()),
                )
            }
            if (doc.grid.on) Canvas(Modifier.fillMaxSize().testTag("grid_overlay")) {
                // Square cells: the count is along the shorter side.
                val cell = minOf(size.width, size.height) / doc.grid.cells
                val color = Color(doc.grid.color)
                var x = (size.width % cell) / 2
                while (x <= size.width) { drawLine(color, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx()); x += cell }
                var y = (size.height % cell) / 2
                while (y <= size.height) { drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += cell }
            }
        }
        val error = vm.loadError ?: vm.playbackError
        if (error != null) ErrorCard(error, Modifier.testTag("error"))
        else if (doc.clips.isEmpty() && !vm.importing) SaltyButton("Import video", onImport, Modifier.testTag("import_empty"))
        if (vm.importing) Loader()
        if (debug) DebugOverlay(vm, Modifier.align(Alignment.TopStart))
    }
}

@Composable
private fun DebugOverlay(vm: EditorViewModel, modifier: Modifier) {
    var text by remember { mutableStateOf("") }
    val encoders = remember { com.motionsalt.saltystudio.export.Exporter.probe() }
    LaunchedEffect(Unit) {
        while (true) {
            val s = vm.preview.stats
            text = "render %.0f fps, %.1f ms\nvideo frames %d, dropped %d\ndrift max %d ms, proxies queued %d\n%s".format(
                s.renderFps, s.renderMs, s.videoFrames, s.droppedFrames, s.maxDriftMs, vm.proxiesPending, s.decoder,
            ) + "\n" + encoders
            delay(500)
        }
    }
    DebugLabel(text, modifier.testTag("debug"))
}
