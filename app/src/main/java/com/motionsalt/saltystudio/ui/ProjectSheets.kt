package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.design.*
import kotlin.math.roundToInt

private val ASPECTS = listOf("9:16" to (1080 to 1920), "16:9" to (1920 to 1080), "1:1" to (1080 to 1080), "4:5" to (1080 to 1350),
    "3:4" to (1080 to 1440), "4:3" to (1440 to 1080), "21:9" to (2520 to 1080))
private val RATES = listOf(24, 25, 30, 50, 60)

/** Size, frame rate and background, shared by New project and Project settings. */
class CanvasChoice(width: Int, height: Int, fps: Int, background: Int, auto: Boolean) {
    var auto by mutableStateOf(auto)
    var w by mutableStateOf(width.toString())
    var h by mutableStateOf(height.toString())
    var fps by mutableStateOf(fps.toString())
    var background by mutableIntStateOf(background)
    val width get() = ((w.toIntOrNull() ?: 0) / 2 * 2)
    val height get() = ((h.toIntOrNull() ?: 0) / 2 * 2)
    val rate get() = fps.toIntOrNull() ?: 0
    val valid get() = width in 16..4096 && height in 16..4096 && rate in 1..240
}

@Composable
fun CanvasFields(c: CanvasChoice, allowAuto: Boolean, onBackground: (Int) -> Unit = {}) {
    val size = c.width to c.height
    SaltyText("Aspect ratio", kind = TextKind.LABEL)
    if (allowAuto) SwitchRow("Match the first clip", c.auto, { c.auto = it }, "canvas_auto")
    if (!c.auto) {
        for (row in ASPECTS.chunked(4)) {
            Choices(row.map { it.first }, row.indexOfFirst { it.second == size }) { c.w = row[it].second.first.toString(); c.h = row[it].second.second.toString() }
        }
        SaltyText("Custom size, 16 to 4096", kind = TextKind.SMALL, tone = Tone.MUTED)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            SaltyTextField(c.w, { c.w = it.filter(Char::isDigit).take(4) }, "Width", Modifier.weight(1f).testTag("canvas_width"), number = true)
            SaltyTextField(c.h, { c.h = it.filter(Char::isDigit).take(4) }, "Height", Modifier.weight(1f).testTag("canvas_height"), number = true)
        }
        SaltyText("Frames per second", kind = TextKind.LABEL)
        Choices(RATES.map { it.toString() }, RATES.indexOf(c.rate)) { c.fps = RATES[it].toString() }
        SaltyTextField(c.fps, { c.fps = it.filter(Char::isDigit).take(3) }, "Custom rate", Modifier.testTag("canvas_fps"), number = true)
    }
    SaltyText("Background", kind = TextKind.LABEL)
    ColorPicker(c.background, { c.background = it; onBackground(it) })
}

@Composable
fun NewProjectSheet(suggested: String, onDismiss: () -> Unit, onCreate: (String, CanvasChoice) -> Unit) {
    var name by remember { mutableStateOf(suggested) }
    val choice = remember { CanvasChoice(1920, 1080, 30, 0xFF000000.toInt(), true) }
    SaltySheet("New project", "newProjectSheet", onDismiss) {
        SaltyTextField(name, { name = it }, "Name", Modifier.fillMaxWidth())
        CanvasFields(choice, allowAuto = true)
        SaltyButton("Create", { onCreate(name.trim().ifEmpty { suggested }, choice) }, Modifier.fillMaxWidth().testTag("createProject"), enabled = choice.auto || choice.valid)
    }
}

@Composable
fun ProjectSettingsSheet(vm: EditorViewModel, onDismiss: () -> Unit) {
    val doc = vm.doc
    // Re-created after undo or another change so the fields always show the project.
    val c = remember(doc.width, doc.height, doc.fps, doc.background) {
        CanvasChoice(doc.width, doc.height, doc.fps.roundToInt(), doc.background, false)
    }
    var history by remember { mutableStateOf(false) }
    if (history) {
        VersionSheet(vm.projectId, { vm.doc.json }, vm::restore) { history = false }
        return
    }
    SaltySheet("Project settings", "sheet_PROJECT", onDismiss) {
        CanvasFields(c, allowAuto = false, onBackground = vm::setBackground)
        // The background applies at once; size and rate apply with the button, so half-typed numbers never do.
        SaltyButton("Apply size and rate", { vm.setCanvas(c.width, c.height, c.rate.toDouble()) }, Modifier.fillMaxWidth().testTag("apply_canvas"), enabled = c.valid)
        ListRow("Version history", Modifier.testTag("version_history"), subtitle = "Earlier versions", onClick = { history = true })
    }
}
