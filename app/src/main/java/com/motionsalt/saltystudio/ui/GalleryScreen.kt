package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.design.*

/** Every library component in its states. Opened from the hidden debug menu in About. */
@Composable
fun GalleryScreen(onBack: () -> Unit) {
    var sheet by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    var on by remember { mutableStateOf(true) }
    var steps by remember { mutableIntStateOf(8) }
    var value by remember { mutableFloatStateOf(0.4f) }
    var choice by remember { mutableIntStateOf(0) }
    var color by remember { mutableIntStateOf(0x8052F0B0.toInt()) }
    var text by remember { mutableStateOf("Text") }
    SaltyScreen("gallery", "Components", onBack, R.drawable.ic_arrow_back, toast = toast, onToastShown = { toast = null }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Space.l).testTag("gallery_list"),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            SectionHeader("Buttons")
            for (kind in ButtonKind.entries) Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                SaltyButton(kind.name.lowercase(), {}, kind = kind)
                SaltyButton("disabled", {}, kind = kind, enabled = false)
            }
            Row {
                IconAction(R.drawable.ic_grid, "Icon", {})
                IconAction(R.drawable.ic_grid, "Active icon", {}, active = true)
                IconAction(R.drawable.ic_grid, "Disabled icon", {}, enabled = false)
                PrimaryIconAction(R.drawable.ic_add, "Primary", {})
                PlayButton(if (on) R.drawable.ic_loop_play else R.drawable.ic_play_arrow, "Play", { on = !on }, {})
            }
            Choices(listOf("One", "Two", "Three"), choice) { choice = it }
            SectionHeader("Controls")
            SwitchRow("Switch", on, { on = it }, "gallery_switch")
            Stepper("Stepper", steps, 2..64, { steps = it }, "gallery_steps")
            SaltySlider(value, { value = it })
            SaltyTextField(text, { text = it }, "Text field")
            ColorPicker(color, { color = it })
            SectionHeader("Rows, progress and states")
            ListRow("List row", subtitle = "With a subtitle")
            ItemCard("Item card", "Subtitle", {}, {})
            ProgressBar(value)
            Loader()
            ErrorCard("Something went wrong. Try again.")
            EmptyState(R.drawable.ic_movie, "Empty state", "Nothing here yet.", Modifier.height(Space.xxl * 6))
            SectionHeader("Overlays")
            SaltyButton("Open sheet", { sheet = true }, Modifier.testTag("gallery_sheet_open"))
            SaltyButton("Open dialog", { dialog = true }, Modifier.testTag("gallery_dialog_open"))
            Box {
                SaltyButton("Open menu", { menu = true }, Modifier.testTag("gallery_menu_open"))
                SaltyMenu(menu, { menu = false }, listOf(MenuEntry("Entry", "gallery_entry") {}, MenuEntry("Disabled", "gallery_entry_off", false) {}), "gallery_menu")
            }
            SaltyButton("Show toast", { toast = "This is a toast" })
        }
    }
    if (sheet) SaltySheet("Standard sheet", "gallery_sheet", { sheet = false }) {
        SaltyText("Content goes here.")
        SaltyButton("Primary action", { sheet = false }, Modifier.fillMaxWidth())
    }
    if (dialog) SaltyDialog("Dialog", "gallery_dialog", "OK", { dialog = false }, { dialog = false }) { SaltyText("Dialog content.") }
}
