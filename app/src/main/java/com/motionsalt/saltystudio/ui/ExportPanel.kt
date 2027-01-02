package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.layout.*
import com.motionsalt.saltystudio.design.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.export.ExportSettings
import com.motionsalt.saltystudio.export.QualityMode
import kotlin.math.roundToInt

@Composable
fun ExportPanel(vm: EditorViewModel) {
    val doc = vm.doc
    var side by remember { mutableIntStateOf(ExportSettings.SHORT_SIDES.indexOf(minOf(doc.width, doc.height)).takeIf { it >= 0 } ?: 2) }
    var rate by remember { mutableIntStateOf(ExportSettings.FRAME_RATES.indexOfFirst { it >= doc.fps - 0.5 }.coerceAtLeast(0)) }
    var mode by remember { mutableIntStateOf(0) }
    var custom by remember { mutableStateOf<Int?>(null) }
    var quality by remember { mutableIntStateOf(90) }
    var folder by remember { mutableStateOf(vm.prefs.exportFolder) }
    val pick = rememberFolderPicker(vm.prefs) { folder = vm.prefs.exportFolder; vm.clearExport() }
    val (w, h) = ExportSettings.size(doc.width, doc.height, ExportSettings.SHORT_SIDES[side])
    val fps = ExportSettings.FRAME_RATES[rate]
    val bitrate = custom ?: ExportSettings.defaultBitrate(w, h, fps)

    when (val state = vm.export) {
        is ExportState.Running -> {
            SaltyText("Exporting ${(state.progress * 100).toInt()}%. Keep the app open.")
            ProgressBar(state.progress)
            SaltyButton("Cancel", vm::cancelExport, Modifier.testTag("cancel_export"), ButtonKind.OUTLINED)
        }
        else -> {
            if (state is ExportState.Done) {
                val r = state.report
                SaltyText(
                    "Saved ${state.fileName}\n${r.width} x ${r.height}, measured %.1f Mbit/s (asked %.0f), %s, %s".format(
                        r.videoBitrate / 1e6, r.requestedBitrate / 1e6, r.mode, "${r.route}, ${r.encoder}, %.1f fps".format(r.frames / r.seconds.coerceAtLeast(0.001)),
                    ),
                    Modifier.testTag("export_done"), tone = Tone.ACCENT,
                )
            }
            if (state is ExportState.Failed) SaltyText(state.message, tone = Tone.ERROR)
            SaltyText("Resolution: $w x $h")
            Choices(listOf("480p", "720p", "1080p", "1440p", "4K"), side) { side = it; custom = null }
            SaltyText("Frames per second")
            Choices(ExportSettings.FRAME_RATES.map { it.toString() }, rate) { rate = it; custom = null }
            Choices(listOf("Bitrate", "Quality"), mode) { mode = it }
            if (mode == 1) {
                SaltyText("Constant quality $quality. Phones without this mode use the bitrate below.")
                SaltySlider(quality.toFloat(), { quality = it.roundToInt() }, range = 50f..100f)
            }
            SaltyText("Bitrate: ${bitrate / 1_000_000} Mbit/s, about ${(bitrate / 8.0 * doc.duration / 1e6).roundToInt()} MB")
            SaltySlider((bitrate / 1_000_000).toFloat(), { custom = it.roundToInt() * 1_000_000 }, range = 2f..120f)
            SaltyButton(folder?.lastPathSegment?.let { "Folder: $it" } ?: "Choose folder", pick, kind = ButtonKind.TEXT)
            SaltyButton(
                if (folder == null) "Choose folder to export" else "Export",
                {
                    if (folder == null) pick()
                    else vm.startExport(ExportSettings(w, h, fps, bitrate, if (mode == 0) QualityMode.BITRATE else QualityMode.CONSTANT_QUALITY, quality))
                },
                Modifier.fillMaxWidth().testTag("start_export"),
                enabled = doc.clips.isNotEmpty(),
            )
        }
    }
}
