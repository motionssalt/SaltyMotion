package com.motionsalt.saltystudio.design

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Screen frame: top bar, optional floating button and toast, insets handled. */
@Composable
fun SaltyScreen(
    tag: String, title: String, onBack: (() -> Unit)?, backIcon: Int = 0, titleModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}, fab: @Composable () -> Unit = {},
    toast: String? = null, onToastShown: () -> Unit = {}, content: @Composable (PaddingValues) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(toast) {
        if (toast != null) {
            snackbar.showSnackbar(toast, withDismissAction = true, duration = SnackbarDuration.Long)
            onToastShown()
        }
    }
    Scaffold(
        modifier = Modifier.testTag(tag),
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = fab,
        topBar = {
            TopAppBar(
                title = { Text(title, titleModifier, maxLines = 1, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = { if (onBack != null) IconAction(backIcon, "Back", onBack) },
                actions = actions,
            )
        },
        content = content,
    )
}

@Composable
fun SectionHeader(text: String) = SaltyText(text, Modifier.padding(horizontal = Space.l, vertical = Space.s), TextKind.LABEL, Tone.ACCENT)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListRow(
    title: String, modifier: Modifier = Modifier, subtitle: String? = null, subtitleModifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {},
) {
    ListItem(
        headlineContent = { Text(title, maxLines = 1) },
        modifier = if (onClick == null) modifier else modifier.combinedClickable(onClick = onClick),
        supportingContent = subtitle?.let { s -> { Text(s, subtitleModifier) } },
        trailingContent = trailing,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemCard(
    title: String, subtitle: String, onClick: () -> Unit, onHold: () -> Unit, modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null, selected: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val colors = if (selected) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else CardDefaults.cardColors()
    Card(modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onHold), colors = colors) {
        Row(Modifier.padding(start = Space.l, top = Space.s, bottom = Space.s, end = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) { leading(); Spacer(Modifier.width(Space.m)) }
            Column(Modifier.weight(1f)) {
                SaltyText(title, kind = TextKind.HEADING, maxLines = 1)
                SaltyText(subtitle, kind = TextKind.SMALL, tone = Tone.MUTED)
            }
            trailing()
        }
    }
}

@Composable
fun EmptyState(icon: Int, title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        SaltyIcon(icon, null, Modifier.size(48.dp), MaterialTheme.colorScheme.primary)
        SaltyText(title, Modifier.padding(top = Space.m), TextKind.HEADING)
        SaltyText(body, tone = Tone.MUTED)
    }
}

@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier) =
    LinearWavyProgressIndicator(progress = { progress }, modifier = modifier.fillMaxWidth())

@Composable
fun Loader(modifier: Modifier = Modifier) = LoadingIndicator(modifier)

@Composable
fun ErrorCard(text: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium, modifier = modifier.padding(Space.xxl)) {
        Text(text, Modifier.padding(Space.l), color = MaterialTheme.colorScheme.onErrorContainer)
    }
}

/** Background of tool and control bars. */
@Composable
fun BarSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer, content = content)

/** Icon over a label, for the bottom tool bar. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToolButton(icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.combinedClickable(onClick = onClick).padding(horizontal = Space.m, vertical = Space.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SaltyIcon(icon, null)
        SaltyText(label, kind = TextKind.TINY)
    }
}
