package com.motionsalt.saltystudio.design

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

enum class TextKind { TITLE, HEADING, BODY, SMALL, LABEL, TINY, CODE }
enum class Tone { DEFAULT, MUTED, ACCENT, ERROR }

@Composable
fun SaltyText(
    text: String, modifier: Modifier = Modifier, kind: TextKind = TextKind.BODY, tone: Tone = Tone.DEFAULT,
    maxLines: Int = Int.MAX_VALUE, centred: Boolean = false,
) {
    val t = MaterialTheme.typography
    val c = MaterialTheme.colorScheme
    Text(
        text, modifier,
        color = when (tone) {
            Tone.DEFAULT -> Color.Unspecified
            Tone.MUTED -> c.onSurfaceVariant
            Tone.ACCENT -> c.primary
            Tone.ERROR -> c.error
        },
        style = when (kind) {
            TextKind.TITLE -> t.titleLarge
            TextKind.HEADING -> t.titleMedium
            TextKind.BODY -> t.bodyMedium
            TextKind.SMALL -> t.bodySmall
            TextKind.LABEL -> t.labelLarge
            TextKind.TINY -> t.labelSmall
            TextKind.CODE -> t.labelMedium.copy(fontFamily = FontFamily.Monospace)
        },
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        textAlign = if (centred) TextAlign.Center else null,
    )
}

/** A drawable resource as an icon; [tint] null keeps the surrounding content colour. */
@Composable
fun SaltyIcon(icon: Int, description: String?, modifier: Modifier = Modifier, tint: Color? = null) {
    if (tint == null) Icon(painterResource(icon), description, modifier)
    else Icon(painterResource(icon), description, modifier, tint)
}

/** Diagnostic text over the picture. */
@Composable
fun DebugLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier.background(Color(0xB0000000)).padding(Space.s), color = Color.White,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
    )
}

/** A time readout with a hidden long-press action. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HoldText(text: String, onHold: () -> Unit, modifier: Modifier = Modifier) {
    SaltyText(text, modifier.combinedClickable(onClick = {}, onLongClick = onHold), TextKind.CODE, maxLines = 1)
}

/** The time above the playhead: tap and hold are separate actions. [color] fills the tag. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TimeTag(text: String, color: Color, onClick: () -> Unit, onHold: () -> Unit, modifier: Modifier = Modifier) {
    val ink = if (color.red * 0.3f + color.green * 0.6f + color.blue * 0.1f > 0.55f) Color.Black else Color.White
    Text(
        text,
        modifier.clip(RoundedCornerShape(6.dp)).background(color).combinedClickable(onClick = onClick, onLongClick = onHold)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        color = ink, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), maxLines = 1,
    )
}
