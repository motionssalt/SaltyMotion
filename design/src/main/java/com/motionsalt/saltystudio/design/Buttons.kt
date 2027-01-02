package com.motionsalt.saltystudio.design

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

enum class ButtonKind { FILLED, TONAL, OUTLINED, TEXT }

@Composable
fun SaltyButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, kind: ButtonKind = ButtonKind.FILLED, enabled: Boolean = true) {
    when (kind) {
        ButtonKind.FILLED -> Button(onClick, modifier, enabled) { Text(label) }
        ButtonKind.TONAL -> FilledTonalButton(onClick, modifier, enabled) { Text(label) }
        ButtonKind.OUTLINED -> OutlinedButton(onClick, modifier, enabled) { Text(label) }
        ButtonKind.TEXT -> TextButton(onClick, modifier, enabled) { Text(label) }
    }
}

/** Compact icon button for bars. [active] tints it (with [activeColor] if given). */
@Composable
fun IconAction(
    icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    active: Boolean = false, activeColor: Color? = null, compact: Boolean = false,
) {
    val tint = if (active) activeColor ?: MaterialTheme.colorScheme.primary else LocalContentColor.current
    IconButton(onClick = onClick, modifier = if (compact) modifier.size(32.dp) else modifier, enabled = enabled) { SaltyIcon(icon, description, tint = tint) }
}

/** An icon button that also reacts to a long press. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HoldIconAction(
    icon: Int, description: String, onClick: () -> Unit, onHold: () -> Unit, modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    Box(
        modifier.size(40.dp).combinedClickable(onClick = onClick, onLongClick = onHold, role = Role.Button),
        Alignment.Center,
    ) { SaltyIcon(icon, description, tint = tint) }
}

/** The main round action, for example Play. */
@Composable
fun PrimaryIconAction(icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledIconButton(onClick = onClick, modifier = modifier, shapes = IconButtonDefaults.shapes()) { SaltyIcon(icon, description) }
}

@Composable
fun SaltyFab(label: String, icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(onClick = onClick, icon = { SaltyIcon(icon, null) }, text = { Text(label) }, modifier = modifier)
}

/** A Material 3 Expressive connected button group: one of [labels] is selected. */
@Composable
fun Choices(labels: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        labels.forEachIndexed { i, label ->
            ToggleButton(
                checked = i == selected,
                onCheckedChange = { onSelect(i) },
                modifier = Modifier.weight(1f),
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = Space.xs),
            ) { Text(label, maxLines = 1) }
        }
    }
}

/** Fires once on tap and repeats, faster, while held. */
@Composable
fun RepeatIconAction(icon: Int, description: String, onStep: () -> Unit, modifier: Modifier = Modifier) {
    val step by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    Box(
        modifier.size(40.dp)
            .semantics(mergeDescendants = true) { role = Role.Button; onClick { step(); true } }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    step()
                    val job = scope.launch {
                        delay(400)
                        var gap = 160L
                        while (true) {
                            step()
                            delay(gap)
                            gap = (gap - 15).coerceAtLeast(40)
                        }
                    }
                    tryAwaitRelease()
                    job.cancel()
                })
            },
        Alignment.Center,
    ) { SaltyIcon(icon, description) }
}

/** Play button: the icon cross-fades and scales between its states; a long press opens the caller's menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayButton(icon: Int, description: String, onClick: () -> Unit, onHold: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.size(48.dp).clip(CircleShape).background(colors.primary)
            .combinedClickable(onClick = onClick, onLongClick = onHold, role = Role.Button),
        Alignment.Center,
    ) {
        AnimatedContent(icon, transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "play") {
            SaltyIcon(it, description, tint = colors.onPrimary)
        }
    }
}

/** A short text value that cycles on tap, narrow enough for bars. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ValueAction(value: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.height(40.dp).combinedClickable(onClick = onClick, role = Role.Button)
            .semantics { contentDescription = description },
        Alignment.Center,
    ) { Text(value, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
}
