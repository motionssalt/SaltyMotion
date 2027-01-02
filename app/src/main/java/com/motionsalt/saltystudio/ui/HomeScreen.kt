package com.motionsalt.saltystudio.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.data.ProjectSummary
import com.motionsalt.saltystudio.design.*
import com.motionsalt.saltystudio.model.ProjectDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class CardInfo(val thumbnail: Bitmap?, val size: Long)

private fun cardInfo(context: Context, store: ProjectStore, id: String): CardInfo {
    val size = store.size(context, id)
    val thumbnail = runCatching {
        val doc = ProjectDoc(store.load(id))
        doc.media.firstNotNullOfOrNull { m ->
            val uri = Uri.parse(m.uri.ifEmpty { m.path })
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 160, 160)
                } finally {
                    retriever.release()
                }
            }.getOrNull() ?: runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 8 })
                }
            }.getOrNull()
        }
    }.getOrNull()
    return CardInfo(thumbnail, size)
}

private fun readableSize(bytes: Long) =
    if (bytes >= 1_000_000) "%.1f MB".format(bytes / 1e6) else "${(bytes + 999) / 1000} KB"

@Composable
fun HomeScreen(onOpen: (String, Boolean) -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val store = remember { ProjectStore(context) }
    val scope = rememberCoroutineScope()
    var projects by remember { mutableStateOf(store.list()) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var creating by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<ProjectSummary?>(null) }
    var renaming by remember { mutableStateOf<ProjectSummary?>(null) }
    var deleting by remember { mutableStateOf<Set<String>?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    fun reload() {
        projects = store.list()
        selected = selected.filter { id -> projects.any { it.id == id } }.toSet()
    }
    fun toggle(id: String) { selected = if (id in selected) selected - id else selected + id }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { store.importPackage(context, uri) } }
            reload()
            importError = result.exceptionOrNull()?.let { it.message ?: "That package could not be opened." }
        }
    }
    BackHandler(selected.isNotEmpty()) { selected = emptySet() }

    SaltyScreen(
        "home", if (selected.isEmpty()) "Salty Studio" else "${selected.size} selected",
        onBack = if (selected.isEmpty()) null else ({ selected = emptySet() }), backIcon = R.drawable.ic_close,
        actions = {
            if (selected.isEmpty()) IconAction(R.drawable.ic_settings, "Settings", onSettings, Modifier.testTag("openSettings"))
            else IconAction(R.drawable.ic_delete, "Delete selected", { deleting = selected }, Modifier.testTag("delete_selected"))
        },
        fab = {
            Box {
                SaltyFab("New", R.drawable.ic_add, { adding = true }, Modifier.testTag("newProject"))
                SaltyMenu(
                    adding, { adding = false },
                    listOf(
                        MenuEntry("New project", "add_project") { creating = true },
                        MenuEntry("Import", "importPackage") { importer.launch(arrayOf("application/zip", "application/octet-stream")) },
                    ),
                    "add_menu",
                )
            }
        },
    ) { padding ->
        if (projects.isEmpty()) {
            EmptyState(R.drawable.ic_movie, "No projects yet", "Create one to start editing.", Modifier.padding(padding))
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Space.m, padding.calculateTopPadding(), Space.m, padding.calculateBottomPadding() + 88.dp),
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                items(projects, key = { it.id }) { p ->
                    val info by produceState<CardInfo?>(null, p.id, p.modified) {
                        value = withContext(Dispatchers.IO) { cardInfo(context, store, p.id) }
                    }
                    var menu by remember { mutableStateOf(false) }
                    ItemCard(
                        p.name,
                        if (p.broken) "Damaged project file"
                        else timecode(p.duration, false) + (info?.let { "  ·  " + readableSize(it.size) } ?: ""),
                        onClick = { if (selected.isEmpty()) onOpen(p.id, false) else toggle(p.id) },
                        onHold = { toggle(p.id) },
                        modifier = Modifier.testTag("project"),
                        selected = p.id in selected,
                        leading = {
                            val image = info?.thumbnail
                            if (image != null) Image(image.asImageBitmap(), null, Modifier.size(56.dp), contentScale = ContentScale.Crop)
                            else Box(Modifier.size(56.dp), androidx.compose.ui.Alignment.Center) { SaltyIcon(R.drawable.ic_movie, null) }
                        },
                    ) {
                        Box {
                            IconAction(R.drawable.ic_more, "Project options", { menu = true }, Modifier.testTag("card_menu"))
                            SaltyMenu(
                                menu, { menu = false },
                                listOf(
                                    MenuEntry("Select", "card_select") { toggle(p.id) },
                                    MenuEntry("Rename", "card_rename", !p.broken) { renaming = p },
                                    MenuEntry("Duplicate", "card_duplicate", !p.broken) { store.duplicate(p.id); reload() },
                                    MenuEntry("Export", "card_export", !p.broken) { onOpen(p.id, true) },
                                    MenuEntry("Delete", "card_delete") { deleting = setOf(p.id) },
                                    MenuEntry("Version history", "project_versions", !p.broken) { history = p },
                                ),
                                "project_menu",
                            )
                        }
                    }
                }
            }
        }
    }
    importError?.let { message ->
        SaltyDialog("Import failed", "importError", "OK", { importError = null }, { importError = null }) { SaltyText(message) }
    }
    if (creating) NewProjectSheet(
        suggested = "Project ${projects.size + 1}",
        onDismiss = { creating = false },
        onCreate = { name, c ->
            creating = false
            val id = store.create(name, c.width, c.height, c.fps.toDouble(), c.background, false)
            reload()
            onOpen(id, false)
        },
    )
    history?.let { p ->
        VersionSheet(p.id, { store.load(p.id) }, { store.save(p.id, ProjectDoc(it)); reload() }) { history = null }
    }
    renaming?.let { p ->
        var name by remember(p.id) { mutableStateOf(p.name) }
        SaltyDialog("Rename project", "renameDialog", "Rename", { store.rename(p.id, name); reload(); renaming = null }, { renaming = null }) {
            SaltyTextField(name, { name = it }, "Name", Modifier.testTag("rename_field"))
        }
    }
    deleting?.let { ids ->
        val title = if (ids.size == 1) "Delete ${projects.firstOrNull { it.id == ids.first() }?.name ?: "project"}?" else "Delete ${ids.size} projects?"
        SaltyDialog(
            title, "deleteDialog", "Delete",
            onConfirm = {
                ids.forEach { store.delete(it); versionStore(context).deleteAll(it) }
                deleting = null
                reload()
            },
            onDismiss = { deleting = null },
        ) { SaltyText("Removed from Salty Studio. Your media files are not touched.") }
    }
}

fun timecode(seconds: Double, tenths: Boolean = true): String {
    val total = (seconds * 10).toLong()
    val m = total / 600
    val s = total / 10 % 60
    return if (tenths) "%d:%02d.%d".format(m, s, total % 10) else "%d:%02d".format(m, s)
}
