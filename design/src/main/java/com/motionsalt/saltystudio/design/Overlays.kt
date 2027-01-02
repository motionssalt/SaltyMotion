package com.motionsalt.saltystudio.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * The standard bottom sheet (the Round 1 export sheet, generalised): drag handle, scrim, opens fully,
 * title, scrolling content, primary action last. Back, swipe and scrim tap all call [onDismiss].
 */
@Composable
fun SaltySheet(title: String, tag: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.xl)
                .padding(bottom = Space.xxl).testTag(tag),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            SaltyText(title, kind = TextKind.TITLE)
            content()
        }
    }
}

@Composable
fun SaltyDialog(
    title: String, tag: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(tag),
        title = { Text(title) },
        text = content,
        confirmButton = { SaltyButton(confirm, onConfirm, kind = ButtonKind.TEXT) },
        dismissButton = { SaltyButton("Cancel", onDismiss, kind = ButtonKind.TEXT) },
    )
}

data class MenuEntry(val label: String, val tag: String, val enabled: Boolean = true, val icon: Int? = null, val onClick: () -> Unit)

/** Popup menu anchored to its parent; choosing an entry closes it. */
@Composable
fun SaltyMenu(expanded: Boolean, onDismiss: () -> Unit, entries: List<MenuEntry>, tag: String) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, modifier = Modifier.testTag(tag)) {
        for (e in entries) DropdownMenuItem(
            text = { Text(e.label) },
            onClick = { onDismiss(); e.onClick() },
            enabled = e.enabled,
            leadingIcon = e.icon?.let { i -> { SaltyIcon(i, null) } },
            modifier = Modifier.testTag(e.tag),
        )
    }
}
