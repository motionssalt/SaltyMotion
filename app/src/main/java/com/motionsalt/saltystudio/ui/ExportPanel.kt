package com.motionsalt.saltystudio.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.motionsalt.saltystudio.design.*
import com.motionsalt.saltystudio.export.*
import kotlin.math.roundToInt

private val MEDIA_PERMISSIONS: Array<String> = when {
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_AUDIO)
    Build.VERSION.SDK_INT < 29 -> arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    else -> emptyArray()
}

@Composable
fun ExportPanel(vm: EditorViewModel) {
    val doc = vm.doc
    val context = LocalContext.current
    var kind by remember { mutableStateOf(ExportKind.VIDEO) }
    var side by remember { mutableIntStateOf(ExportSettings.SHORT_SIDES.indexOf(minOf(doc.width, doc.height)).takeIf { it >= 0 } ?: 2) }
    var rate by remember { mutableIntStateOf(ExportSettings.FRAME_RATES.indexOfFirst { it >= doc.fps - 0.5 }.coerceAtLeast(0)) }
    var mode by remember { mutableIntStateOf(0) }
    var custom by remember { mutableStateOf<Int?>(null) }
    var quality by remember { mutableIntStateOf(90) }
    var audio by remember { mutableIntStateOf(1) }
    var gifSide by remember { mutableIntStateOf(1) }
    var gifRate by remember { mutableIntStateOf(1) }
    val shortSide = if (kind == ExportKind.GIF) GIF_SIDES[gifSide] else ExportSettings.SHORT_SIDES[side]
    val (w, h) = ExportSettings.size(doc.width, doc.height, shortSide)
    val fps = if (kind == ExportKind.GIF) GIF_RATES[gifRate] else ExportSettings.FRAME_RATES[rate]
    val bitrate = custom ?: ExportSettings.defaultBitrate(w, h, fps)
    fun start() = vm.startExport(
        ExportRequest(
            kind, ExportSettings(w, h, fps, bitrate, if (mode == 0) QualityMode.BITRATE else QualityMode.CONSTANT_QUALITY, quality),
            AUDIO_RATES[audio], vm.position,
        ),
    )
    fun settings() = ExportSettings(w, h, fps, bitrate, if (mode == 0) QualityMode.BITRATE else QualityMode.CONSTANT_QUALITY, quality)
    // Asked on first use. Writing our own files works either way on Android 10+, so a refusal does not block.
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { start() }

    when (val state = vm.export) {
        is ExportState.Running -> {
            SaltyText("Exporting ${(state.progress * 100).toInt()}%. Keep the app open.")
            ProgressBar(state.progress)
            SaltyButton("Cancel", vm::cancelExport, Modifier.testTag("cancel_export"), ButtonKind.OUTLINED)
        }
        is ExportState.Done -> ResultPreview(state.result, vm::clearExport)
        else -> {
            if (state is ExportState.Failed) SaltyText(state.message, tone = Tone.ERROR)
            SaltyDropdown("Type", Option(kind.label, ""), ExportKind.entries.map { Option(it.label, "export_type_${it.name}") }, { kind = ExportKind.entries[it] }, "export_kind")
            SaltyText("Saves to ${kind.folder}")
            if (kind == ExportKind.VIDEO || kind == ExportKind.FRAME || kind == ExportKind.SEQUENCE) {
                SaltyText("Resolution: $w x $h")
                Choices(listOf("480p", "720p", "1080p", "1440p", "4K"), side) { side = it; custom = null }
            }
            if (kind == ExportKind.VIDEO || kind == ExportKind.SEQUENCE) {
                SaltyText("Frames per second")
                Choices(ExportSettings.FRAME_RATES.map { it.toString() }, rate) { rate = it; custom = null }
            }
            if (kind == ExportKind.GIF) {
                SaltyText("Size: $w x $h")
                Choices(GIF_SIDES.map { "${it}p" }, gifSide) { gifSide = it }
                SaltyText("Frames per second")
                Choices(GIF_RATES.map { it.toString() }, gifRate) { gifRate = it }
            }
            if (kind == ExportKind.AUDIO) {
                SaltyText("Audio bitrate (kbit/s)")
                Choices(AUDIO_RATES.map { "${it / 1000}" }, audio) { audio = it }
            }
            if (kind == ExportKind.VIDEO) {
                Choices(listOf("Bitrate", "Quality"), mode) { mode = it }
                if (mode == 1) {
                    SaltyText("Constant quality $quality. Phones without this mode use the bitrate below.")
                    SaltySlider(quality.toFloat(), { quality = it.roundToInt() }, range = 50f..100f)
                }
                SaltyText("Bitrate: ${bitrate / 1_000_000} Mbit/s, about ${(bitrate / 8.0 * doc.duration / 1e6).roundToInt()} MB")
                SaltySlider((bitrate / 1_000_000).toFloat(), { custom = it.roundToInt() * 1_000_000 }, range = 2f..120f)
            }
            SaltyButton(
                "Export",
                {
                    val missing = MEDIA_PERMISSIONS.any { context.checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
                    if (missing) permissions.launch(MEDIA_PERMISSIONS) else start()
                },
                Modifier.fillMaxWidth().testTag("start_export"),
                enabled = doc.clips.isNotEmpty() || kind == ExportKind.PACKAGE,
            )
            if (kind == ExportKind.VIDEO) SaltyButton(
                "Pre-export", { vm.preExport(settings()) }, Modifier.fillMaxWidth().testTag("pre_export"), ButtonKind.OUTLINED,
                enabled = doc.clips.isNotEmpty(),
            )
        }
    }
}

private val GIF_SIDES = listOf(240, 360, 480)
private val GIF_RATES = listOf(10, 15, 20)
private val AUDIO_RATES = listOf(128_000, 192_000, 256_000, 320_000)

@Composable
private fun ResultPreview(result: ExportResult, done: () -> Unit) {
    val context = LocalContext.current
    SaltyText("Saved ${result.name} in ${result.folder}\n${result.detail}", Modifier.testTag("export_done"), tone = Tone.ACCENT)
    val box = Modifier.fillMaxWidth().height(220.dp).testTag("export_preview")
    when (result.kind) {
        ExportKind.VIDEO, ExportKind.AUDIO -> AndroidView(
            { c ->
                VideoView(c).apply {
                    setMediaController(MediaController(c).also { it.setAnchorView(this) })
                    setVideoURI(result.preview)
                    setOnPreparedListener { seekTo(1) }
                }
            },
            box,
        )
        ExportKind.FRAME, ExportKind.SEQUENCE, ExportKind.GIF -> {
            val image = remember(result.preview) {
                context.contentResolver.openInputStream(result.preview)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })
                }?.asImageBitmap()
            }
            if (image != null) Image(image, "Exported image", box, contentScale = ContentScale.Fit)
        }
        ExportKind.PACKAGE -> Unit
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s)) {
        SaltyButton("Share", { open(context, result, Intent.ACTION_SEND) }, Modifier.testTag("export_share"), ButtonKind.TONAL)
        SaltyButton("Open", { open(context, result, Intent.ACTION_VIEW) }, Modifier.testTag("export_open"), ButtonKind.TONAL)
        SaltyButton("Done", done, Modifier.testTag("export_close"))
    }
}

private fun open(context: Context, result: ExportResult, action: String) {
    val intent = Intent(action).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (action == Intent.ACTION_SEND) intent.setType(result.kind.mime).putExtra(Intent.EXTRA_STREAM, result.preview)
    else intent.setDataAndType(result.preview, result.kind.mime)
    runCatching { context.startActivity(Intent.createChooser(intent, result.name)) }
}
