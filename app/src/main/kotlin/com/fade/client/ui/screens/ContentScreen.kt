package com.fade.client.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.fade.client.core.content.*
import com.fade.client.core.minecraft.MinecraftIntents
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*
import com.fade.client.utils.displayName
import com.fade.client.utils.formatDate
import kotlinx.coroutines.launch

private enum class ContentTab(val label: String) {
    Worlds("Worlds"), Resource("Resource packs"), Behavior("Behavior packs"), Shots("Screenshots"), Options("Options")
}

@Composable
fun ContentScreen() {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(ContentTab.Worlds) }
    var status by remember { mutableStateOf<String?>(null) }
    val tree = ContentAccess.treeUri

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) ContentAccess.set(ctx, uri)
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) status = importFile(ctx, uri)
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader(
            "Content",
            if (tree != null) "Worlds, packs, screenshots and game options" else "Pick Minecraft's data folder to manage your content"
        ) {
            FadeGhostButton("Import file", { importPicker.launch(arrayOf("*/*")) })
            Spacer(Modifier.width(8.dp))
            FadeGhostButton(if (tree == null) "Choose folder" else "Change folder", { folderPicker.launch(null) })
        }
        status?.let { Text(it, color = FadeAccent, fontSize = 13.sp) }

        if (tree == null) {
            FadeCard {
                Text("Give Fade access to Minecraft's folder", fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Choose the com.mojang folder (Android/data/com.mojang.minecraftpe/files/games/com.mojang). " +
                        "On Android 13+ the system blocks Android/data; if you can't pick it, use Import file " +
                        "to send .mcworld, .mcpack, .mcaddon or .mctemplate files straight to Minecraft.",
                    color = FadeDim, fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
                FadeButton("Choose folder", { folderPicker.launch(null) })
            }
        } else {
            ChipRow(ContentTab.values().map { it.label }, tab.label, { l -> tab = ContentTab.values().first { it.label == l } })
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    ContentTab.Worlds -> WorldsPane { status = it }
                    ContentTab.Resource -> PacksPane("resource_packs", "No resource packs found.") { status = it }
                    ContentTab.Behavior -> PacksPane("behavior_packs", "No behavior packs found.") { status = it }
                    ContentTab.Shots -> ShotsPane()
                    ContentTab.Options -> OptionsPane { status = it }
                }
            }
        }
    }
}

private fun importFile(ctx: Context, uri: Uri): String {
    val name = displayName(ctx, uri) ?: "file"
    val ext = name.substringAfterLast('.', "").lowercase()
    if (ext !in MinecraftIntents.IMPORT_EXTENSIONS) return "Unsupported file type. Use .mcworld, .mcpack, .mcaddon or .mctemplate."
    return if (MinecraftIntents.importUri(ctx, uri)) "Sent $name to Minecraft." else "Minecraft isn't installed."
}

@Composable
private fun <T> ListPane(data: List<T>?, empty: String, row: @Composable (T) -> Unit) {
    when {
        data == null -> Text("Loading…", color = FadeDim)
        data.isEmpty() -> Text(empty, color = FadeDim)
        else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(data) { row(it) }
        }
    }
}

@Composable
private fun WorldsPane(onStatus: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var worlds by remember { mutableStateOf<List<WorldItem>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var renaming by remember { mutableStateOf<WorldItem?>(null) }
    var deleting by remember { mutableStateOf<WorldItem?>(null) }
    var exporting by remember { mutableStateOf<WorldItem?>(null) }

    LaunchedEffect(reload, ContentAccess.treeUri) { worlds = null; worlds = ContentRepo.worlds(ctx) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val w = exporting; exporting = null
        if (uri != null && w != null) scope.launch {
            onStatus("Exporting ${w.name}…")
            onStatus(if (ContentRepo.exportWorld(ctx, w, uri)) "Exported ${w.name}." else "Export failed.")
        }
    }

    ListPane(worlds, "No worlds found in this folder.") { w ->
        FadeRow(w.name, "${w.folder} · ${formatDate(w.modified)}", actions = {
            IconAction(Icons.Rounded.Share, "Export", { exporting = w; exportLauncher.launch("${w.name.replace('/', '_')}.mcworld") })
            Spacer(Modifier.width(6.dp))
            IconAction(Icons.Rounded.Edit, "Rename", { renaming = w })
            Spacer(Modifier.width(6.dp))
            IconAction(Icons.Rounded.Delete, "Delete", { deleting = w }, tint = Color(0xFFFF6B6B))
        })
    }

    renaming?.let { w ->
        var name by remember(w) { mutableStateOf(w.name) }
        FadeDialog("Rename world", { renaming = null }, "Save", {
            scope.launch {
                onStatus(if (ContentRepo.renameWorld(ctx, w, name)) "Renamed to ${name.trim()}." else "Couldn't rename the world.")
                renaming = null; reload++
            }
        }, confirmEnabled = name.isNotBlank()) {
            FadeField(name, { name = it }, "World name", Modifier.fillMaxWidth())
        }
    }
    deleting?.let { w -> ConfirmDelete(w.name, { deleting = null }) {
        scope.launch {
            onStatus(if (ContentRepo.delete(w.dir)) "Deleted ${w.name}." else "Couldn't delete the world.")
            deleting = null; reload++
        }
    } }
}

@Composable
private fun PacksPane(folder: String, empty: String, onStatus: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var packs by remember(folder) { mutableStateOf<List<PackItem>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var deleting by remember { mutableStateOf<PackItem?>(null) }

    LaunchedEffect(folder, reload, ContentAccess.treeUri) { packs = null; packs = ContentRepo.packs(ctx, folder) }

    ListPane(packs, empty) { p ->
        FadeRow(
            p.name + if (p.version.isNotEmpty()) "  v${p.version}" else "",
            p.description.ifEmpty { p.dir.name },
            actions = { IconAction(Icons.Rounded.Delete, "Delete", { deleting = p }, tint = Color(0xFFFF6B6B)) }
        )
    }
    deleting?.let { p -> ConfirmDelete(p.name, { deleting = null }) {
        scope.launch {
            onStatus(if (ContentRepo.delete(p.dir)) "Deleted ${p.name}." else "Couldn't delete the pack.")
            deleting = null; reload++
        }
    } }
}

@Composable
private fun ShotsPane() {
    val ctx = LocalContext.current
    var shots by remember { mutableStateOf<List<ShotItem>?>(null) }
    LaunchedEffect(ContentAccess.treeUri) { shots = null; shots = ContentRepo.screenshots(ctx) }

    val data = shots
    when {
        data == null -> Text("Loading…", color = FadeDim)
        data.isEmpty() -> Text("No screenshots found.", color = FadeDim)
        else -> LazyVerticalGrid(
            GridCells.Adaptive(150.dp), Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(data) { s -> ShotTile(s) }
        }
    }
}

@Composable
private fun ShotTile(s: ShotItem) {
    val ctx = LocalContext.current
    val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, s.file.uri) {
        value = ContentRepo.thumbnail(ctx, s.file.uri)
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(FadePanel2)
            .clickable { openImage(ctx, s.file) },
        contentAlignment = Alignment.Center
    ) {
        val b = bmp
        if (b != null) Image(b, s.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

private fun openImage(ctx: Context, f: DocumentFile) {
    try {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(f.uri, f.type ?: "image/*")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    } catch (_: Exception) {
    }
}

@Composable
private fun OptionsPane(onStatus: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(false) }
    val entries = remember { mutableStateListOf<Pair<String, String>>() }
    var missing by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(ContentAccess.treeUri) {
        val o = ContentRepo.options(ctx)
        entries.clear()
        if (o == null) missing = true else { missing = false; entries.addAll(o) }
        loaded = true
    }

    if (!loaded) { Text("Loading…", color = FadeDim); return }
    if (missing) { Text("options.txt not found. Open Minecraft once and try again.", color = FadeDim); return }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FadeField(query, { query = it }, "Search option", Modifier.weight(1f))
            FadeButton("Save", {
                scope.launch { onStatus(if (ContentRepo.saveOptions(ctx, entries.toList())) "options.txt saved." else "Couldn't save options.txt.") }
            }, icon = Icons.Rounded.Save)
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val shown = entries.withIndex().filter { query.isBlank() || it.value.first.contains(query.trim(), ignoreCase = true) }
            items(shown, key = { it.index }) { (i, kv) ->
                FadeRow(kv.first, kv.second, actions = { IconAction(Icons.Rounded.Edit, "Edit", { editing = i }) })
            }
        }
    }

    editing?.let { i ->
        val (key, value) = entries[i]
        var text by remember(i) { mutableStateOf(value) }
        FadeDialog(key, { editing = null }, "Apply", { entries[i] = key to text; editing = null }) {
            FadeField(text, { text = it }, "Value", Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ConfirmDelete(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    FadeDialog("Delete?", onDismiss, "Delete", onConfirm) {
        Text("“$name” will be permanently deleted. This can't be undone.", color = FadeDim, fontSize = 14.sp)
    }
}
