package com.fade.client.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.core.catalog.CatalogMod
import com.fade.client.core.catalog.ModCatalog
import com.fade.client.core.curseforge.CfProject
import com.fade.client.core.curseforge.CurseForgeClient
import com.fade.client.core.minecraft.MinecraftIntents
import com.fade.client.data.AppSettings
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*
import com.fade.client.utils.formatCount
import com.fade.client.utils.openUrl
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen() {
    var source by remember { mutableStateOf("CurseForge") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader("Explore", "Find worlds, packs and add-ons")
        ChipRow(listOf("CurseForge", "Catalog"), source, { source = it })
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (source == "CurseForge") CurseForgePane() else CatalogPane()
        }
    }
}

@Composable
private fun CurseForgePane() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val key = AppSettings.curseForgeKey
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<CfProject>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    fun search() {
        if (key.isBlank() || loading) return
        scope.launch {
            loading = true; note = null
            try { results = CurseForgeClient(key).search(query.trim()) }
            catch (e: CurseForgeClient.ApiException) { note = e.message }
            catch (_: Exception) { note = "Can't reach CurseForge" }
            loading = false
        }
    }
    fun install(p: CfProject) {
        scope.launch {
            note = "Downloading ${p.name}…"
            try {
                val api = CurseForgeClient(key)
                val file = api.latestFile(p.id)
                if (file == null) {
                    note = "${p.name} can't be downloaded here. Opening its page."
                    p.pageUrl?.let { openUrl(ctx, it) }
                } else {
                    val uri = api.download(ctx, file)
                    note = if (MinecraftIntents.importUri(ctx, uri)) "Sent ${p.name} to Minecraft." else "Minecraft isn't installed."
                }
            } catch (e: CurseForgeClient.ApiException) { note = e.message }
            catch (_: Exception) { note = "Download failed" }
        }
    }
    LaunchedEffect(key) { if (key.isNotBlank() && results == null) search() }

    if (key.isBlank()) {
        FadeCard {
            Text("CurseForge API key needed", fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(
                "Get a free key at console.curseforge.com and paste it in Settings → CurseForge.",
                color = FadeDim, fontSize = 13.sp
            )
        }
        return
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FadeField(query, { query = it }, "Search", Modifier.weight(1f))
            FadeButton("Search", { search() }, enabled = !loading, icon = Icons.Rounded.Search)
        }
        note?.let { Text(it, color = FadeAccent, fontSize = 13.sp) }
        val data = results
        when {
            loading && data == null -> Text("Loading…", color = FadeDim)
            data != null && data.isEmpty() -> Text("No results.", color = FadeDim)
            data != null -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(data, key = { it.id }) { p ->
                    FadeRow(
                        p.name,
                        "${p.author} · ${formatCount(p.downloads)} downloads\n${p.summary}",
                        actions = {
                            p.pageUrl?.let { u ->
                                FadeGhostButton("Page", { openUrl(ctx, u) })
                                Spacer(Modifier.width(6.dp))
                            }
                            IconAction(Icons.Rounded.Download, "Install", { install(p) }, tint = FadeAccent)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogPane() {
    val ctx = LocalContext.current
    val mods = remember { ModCatalog.load(ctx) }
    if (mods.isEmpty()) {
        FadeCard {
            Text("The catalog is empty", fontWeight = FontWeight.Bold, color = Color.White)
            Text(
                "Add entries to assets/launcher/mod_catalog.json (id, name, description, author, version, url) and they show up here.",
                color = FadeDim, fontSize = 13.sp
            )
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(mods, key = { it.id.ifEmpty { it.name } }) { m: CatalogMod ->
            FadeRow(
                m.name + if (m.version.isNotEmpty()) "  v${m.version}" else "",
                listOf(m.author, m.description).filter { it.isNotEmpty() }.joinToString(" · "),
                actions = { m.url?.let { u -> IconAction(Icons.Rounded.Download, "Get", { openUrl(ctx, u) }, tint = FadeAccent) } }
            )
        }
    }
}
