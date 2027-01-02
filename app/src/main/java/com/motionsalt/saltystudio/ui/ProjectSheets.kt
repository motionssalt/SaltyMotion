package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.design.*
import com.motionsalt.saltystudio.model.PreviewRes
import kotlin.math.roundToInt

private val ASPECTS = listOf("16:9" to (16 to 9), "9:16" to (9 to 16), "4:5" to (4 to 5), "1:1" to (1 to 1), "4:3" to (4 to 3))
private val RESOLUTIONS = listOf(480 to "480p (SD)", 720 to "720p (HD)", 1080 to "1080p (FHD)", 1440 to "1440p (QHD)", 2160 to "2160p (4K)")
private val RATES = listOf(24, 25, 30, 50, 60)
private val BACKGROUNDS = listOf("Transparent" to 0, "Black" to 0xFF000000.toInt(), "White" to 0xFFFFFFFF.toInt(),
    "Red" to 0xFFE53935.toInt(), "Green" to 0xFF43A047.toInt(), "Blue" to 0xFF1E88E5.toInt())

/** The canvas of [shortSide] with the shape [w]:[h], even sides, never over 4096. */
fun canvasSize(w: Int, h: Int, shortSide: Int): Pair<Int, Int> {
    val unit = minOf(shortSide.toDouble() / minOf(w, h), 4096.0 / maxOf(w, h))
    return (unit * w / 2).roundToInt() * 2 to (unit * h / 2).roundToInt() * 2
}

fun validSide(text: String) = text.toIntOrNull()?.let { it in 16..4096 } == true

/** Aspect tiles and the Resolution, Frame Rate and Background lists, shared by both sheets. */
@Composable
fun CanvasFields(width: Int, height: Int, fps: Int, background: Int, onSize: (Int, Int) -> Unit, onFps: (Int) -> Unit, onBackground: (Int) -> Unit) {
    var custom by remember { mutableStateOf<String?>(null) }
    val aspect = ASPECTS.indexOfFirst { canvasSize(it.second.first, it.second.second, minOf(width, height)) == width to height }
    val shortSide = minOf(width, height)
    SaltyText("Aspect ratio", kind = TextKind.LABEL)
    AspectTiles(
        ASPECTS.map { AspectTile(it.first, it.second.first.toFloat() / it.second.second, "aspect_${it.first}") } + AspectTile("Custom", null, "aspect_custom"),
        if (aspect < 0) ASPECTS.size else aspect,
    ) { i ->
        if (i == ASPECTS.size) custom = "size"
        else ASPECTS[i].second.let { (w, h) -> canvasSize(w, h, shortSide).let { onSize(it.first, it.second) } }
    }
    SaltyDropdown(
        "Resolution", Option(RESOLUTIONS.firstOrNull { it.first == shortSide }?.second ?: "Custom", ""),
        RESOLUTIONS.map { Option(it.second, "res_${it.first}") },
        { i ->
            val (w, h) = if (aspect < 0) width to height else ASPECTS[aspect].second
            canvasSize(w, h, RESOLUTIONS[i].first).let { onSize(it.first, it.second) }
        },
        "resolution", "Canvas Size $width x $height",
    )
    SaltyDropdown(
        "Frame Rate", Option("$fps fps", ""), RATES.map { Option("$it fps", "fps_$it") } + Option("Custom\u2026", "fps_custom"),
        { if (it < RATES.size) onFps(RATES[it]) else custom = "fps" }, "frame_rate",
    )
    SaltyDropdown(
        "Background", Option(BACKGROUNDS.firstOrNull { it.second == background }?.first ?: "Custom colour", "", background),
        BACKGROUNDS.map { Option(it.first, "bg_${it.first}", it.second) } + Option("Custom\u2026", "bg_custom"),
        { if (it < BACKGROUNDS.size) onBackground(BACKGROUNDS[it].second) else custom = "colour" }, "background",
    )
    when (custom) {
        "size" -> {
            var w by remember { mutableStateOf(width.toString()) }
            var h by remember { mutableStateOf(height.toString()) }
            SaltyDialog("Custom size, 16 to 4096", "customSize", "OK", {
                if (validSide(w) && validSide(h)) { onSize(w.toInt() / 2 * 2, h.toInt() / 2 * 2); custom = null }
            }, { custom = null }) {
                SaltyTextField(w, { w = it.filter(Char::isDigit).take(4) }, "Width", Modifier.testTag("canvas_width"), number = true)
                SaltyTextField(h, { h = it.filter(Char::isDigit).take(4) }, "Height", Modifier.testTag("canvas_height"), number = true)
                if (!validSide(w) || !validSide(h)) SaltyText("Both sides must be 16 to 4096.", kind = TextKind.SMALL, tone = Tone.MUTED)
            }
        }
        "fps" -> {
            var rate by remember { mutableStateOf(fps.toString()) }
            SaltyDialog("Frame rate, 1 to 240", "customFps", "OK", {
                rate.toIntOrNull()?.takeIf { it in 1..240 }?.let { onFps(it); custom = null }
            }, { custom = null }) {
                SaltyTextField(rate, { rate = it.filter(Char::isDigit).take(3) }, "Frames per second", Modifier.testTag("canvas_fps"), number = true)
            }
        }
        "colour" -> SaltyDialog("Background colour", "customColour", "Done", { custom = null }, { custom = null }) {
            ColorPicker(background, onBackground)
        }
    }
}

class CanvasChoice {
    var width by mutableIntStateOf(1920)
    var height by mutableIntStateOf(1080)
    var fps by mutableIntStateOf(30)
    var background by mutableIntStateOf(0xFF000000.toInt())
}

@Composable
fun NewProjectSheet(suggested: String, onDismiss: () -> Unit, onCreate: (String, CanvasChoice) -> Unit) {
    var name by remember { mutableStateOf(suggested) }
    val c = remember { CanvasChoice() }
    SaltySheet("New project", "newProjectSheet", onDismiss) {
        Row {
            SaltyTextField(name, { name = it }, "Name", Modifier.weight(1f).testTag("project_name"))
            IconAction(com.motionsalt.saltystudio.R.drawable.ic_remove, "Clear name", { name = "" }, Modifier.testTag("clear_name"))
        }
        CanvasFields(c.width, c.height, c.fps, c.background, { w, h -> c.width = w; c.height = h }, { c.fps = it }, { c.background = it })
        SaltyText("Timeline style", kind = TextKind.LABEL)
        Choices(listOf("Layers", "Tracks (not available yet)"), 0) {}
        SaltyButton("Create project", { onCreate(name.trim().ifEmpty { suggested }, c) }, Modifier.fillMaxWidth().testTag("createProject"))
    }
}

@Composable
fun ProjectSettingsSheet(vm: EditorViewModel, onDismiss: () -> Unit) {
    val doc = vm.doc
    var history by remember { mutableStateOf(false) }
    var advanced by remember { mutableStateOf(false) }
    if (history) {
        VersionSheet(vm.projectId, { vm.doc.json }, vm::restore) { history = false }
        return
    }
    SaltySheet("Project settings", "sheet_PROJECT", onDismiss) {
        // Every change applies at once and is one undo step.
        CanvasFields(
            doc.width, doc.height, doc.fps.roundToInt(), doc.background,
            { w, h -> vm.setCanvas(w, h, vm.doc.fps) }, { vm.setCanvas(vm.doc.width, vm.doc.height, it.toDouble()) }, vm::setBackground,
        )
        ListRow("Version history", Modifier.testTag("version_history"), subtitle = "Earlier versions  >", onClick = { history = true })
        ListRow("Advanced", Modifier.testTag("advanced"), subtitle = if (advanced) "Hide" else "Show", onClick = { advanced = !advanced })
        if (advanced) {
            SaltyDropdown(
                "Preview Quality", Option(doc.previewRes.label, ""), PreviewRes.entries.map { Option(it.label, "quality_${it.id}") },
                { vm.setPreviewRes(PreviewRes.entries[it]) }, "preview_quality",
            )
            SaltyText("Timeline style: Layers (Tracks is not available yet)", kind = TextKind.SMALL, tone = Tone.MUTED)
            SwitchRow("Safe zones", doc.safeZones, vm::setSafeZones, "safe_zones")
            Stepper("Timeline row height", doc.rowHeight, 36..72, vm::setRowHeight, "row_height")
        }
    }
}
