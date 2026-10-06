package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.core.minecraft.Edition
import com.fade.client.core.minecraft.MinecraftIntents
import com.fade.client.core.minecraft.MinecraftLauncher
import com.fade.client.core.servers.Server
import com.fade.client.core.servers.ServerPing
import com.fade.client.core.servers.ServerStore
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

@Composable
fun ServersScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val servers = ServerStore.items
    val status = remember { mutableStateMapOf<String, ServerPing.Status?>() }
    var checking by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            checking = true
            servers.toList().map { s -> async(Dispatchers.IO) { s.id to ServerPing.query(s.host, s.port) } }
                .awaitAll().forEach { (id, st) -> status[id] = st }
            checking = false
        }
    }
    LaunchedEffect(servers.size) { refresh() }

    val edition: Edition = MinecraftIntents.installedEdition(ctx) ?: Edition.Release

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader("Servers", "${servers.size} saved") {
            IconAction(Icons.Rounded.Refresh, "Refresh", { if (!checking) refresh() })
            Spacer(Modifier.width(8.dp))
            FadeButton("Add server", { adding = true }, icon = Icons.Rounded.Add)
        }
        note?.let { Text(it, color = FadeAccent, fontSize = 13.sp) }

        if (servers.isEmpty()) {
            FadeCard {
                Text("No servers yet", fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    "Add a Bedrock server to see its players and ping, join it in one tap, or add it to Minecraft's server list.",
                    color = FadeDim, fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(servers, key = { it.id }) { s ->
                    ServerRow(
                        s, status.containsKey(s.id), status[s.id],
                        onJoin = { MinecraftLauncher.launchAndJoin(ctx, edition, s.host, s.port) },
                        onAdd = {
                            note = if (MinecraftIntents.addServer(ctx, edition, s.name, s.host, s.port))
                                "Opening Minecraft to add ${s.name}…" else "Minecraft isn't installed."
                        },
                        onDelete = { ServerStore.remove(s); status.remove(s.id) }
                    )
                }
            }
        }
    }

    if (adding) {
        var name by remember { mutableStateOf("") }
        var host by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("19132") }
        val p = port.toIntOrNull()
        FadeDialog(
            "Add server", { adding = false }, "Add",
            { ServerStore.add(name.ifBlank { host }, host, p ?: 19132); adding = false },
            confirmEnabled = host.isNotBlank() && p != null && p in 1..65535
        ) {
            FadeField(name, { name = it.take(32) }, "Name", Modifier.fillMaxWidth())
            FadeField(host, { host = it.trim() }, "Address", Modifier.fillMaxWidth())
            FadeField(port, { port = it.filter(Char::isDigit).take(5) }, "Port", Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ServerRow(
    s: Server, checked: Boolean, st: ServerPing.Status?,
    onJoin: () -> Unit, onAdd: () -> Unit, onDelete: () -> Unit
) {
    val online = checked && st != null
    FadeRow(
        s.name,
        when {
            !checked -> "${s.host}:${s.port} · checking…"
            st == null -> "${s.host}:${s.port} · offline"
            else -> "${s.host}:${s.port} · ${st.online}/${st.max} players · ${st.pingMs} ms" +
                if (st.version.isNotEmpty()) " · ${st.version}" else ""
        },
        leading = { StatusDot(online, checked) },
        actions = {
            IconAction(Icons.Rounded.PlayArrow, "Join", onJoin, tint = FadeAccent)
            Spacer(Modifier.width(6.dp))
            IconAction(Icons.Rounded.Add, "Add to Minecraft", onAdd)
            Spacer(Modifier.width(6.dp))
            IconAction(Icons.Rounded.Delete, "Remove", onDelete, tint = Color(0xFFFF6B6B))
        }
    )
}

@Composable
private fun StatusDot(online: Boolean, checked: Boolean) {
    Box(
        Modifier.size(10.dp).background(
            if (!checked) FadeDim else if (online) OnlineGreen else Color(0xFFFF6B6B),
            CircleShape
        )
    )
}
