package com.fade.client.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.core.instances.Instance
import com.fade.client.core.instances.InstanceStore
import com.fade.client.core.minecraft.Edition
import com.fade.client.core.minecraft.MinecraftLauncher
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*
import com.fade.client.utils.PackageUtils
import com.fade.client.utils.StoreUtils
import com.fade.client.utils.formatDate

@Composable
fun InstancesScreen() {
    val ctx = LocalContext.current
    val instances = InstanceStore.items
    var adding by remember { mutableStateOf(false) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Installed game versions
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScreenHeader("Game versions", "Minecraft installed on this device")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Edition.values().toList()) { e -> VersionCard(ctx, e) }
            }
        }

        // Quick-launch profiles
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScreenHeader("Instances", "${instances.size} quick-launch profiles") {
                FadeButton("New", { adding = true }, icon = Icons.Rounded.Add)
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(instances, key = { it.id }) { i -> InstanceRow(ctx, i) }
            }
        }
    }

    if (adding) {
        var name by remember { mutableStateOf("") }
        var edition by remember { mutableStateOf(Edition.Release) }
        var host by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("19132") }
        val p = port.toIntOrNull()
        FadeDialog(
            "New instance", { adding = false }, "Create",
            { InstanceStore.add(name, edition, host.ifBlank { null }, p ?: 19132); adding = false },
            confirmEnabled = name.isNotBlank() && (host.isBlank() || (p != null && p in 1..65535))
        ) {
            FadeField(name, { name = it.take(32) }, "Name", Modifier.fillMaxWidth())
            ChipRow(Edition.values().map { it.label }, edition.label, { l -> edition = Edition.values().first { it.label == l } })
            Text("Optional: join a server automatically", color = FadeDim, fontSize = 12.sp)
            FadeField(host, { host = it.trim() }, "Server address", Modifier.fillMaxWidth())
            FadeField(port, { port = it.filter(Char::isDigit).take(5) }, "Port", Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun VersionCard(ctx: Context, e: Edition) {
    val d = remember(e) { PackageUtils.detailsOf(ctx, e.pkg) }
    FadeCard(highlight = d != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(e.label, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White, modifier = Modifier.weight(1f))
            Tag(if (d != null) "Installed" else "Not installed", if (d != null) OnlineGreen else FadeDim)
        }
        if (d != null) {
            Text("Version ${d.versionName} (${d.versionCode})", color = Color.White, fontSize = 13.sp)
            Text("Installed ${formatDate(d.installed)} · updated ${formatDate(d.updated)}", color = FadeDim, fontSize = 12.sp)
        } else {
            Text("Install it from the Play Store to play with Fade.", color = FadeDim, fontSize = 13.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (d != null) {
                FadeButton("Launch", { MinecraftLauncher.launch(ctx, e) }, icon = Icons.Rounded.PlayArrow)
                FadeGhostButton("App info", {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${e.pkg}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                })
            } else {
                FadeButton("Open store", { StoreUtils.openStorePage(ctx, e.pkg) })
            }
        }
    }
}

@Composable
private fun InstanceRow(ctx: Context, i: Instance) {
    val server = i.host?.let { "${it}:${i.port}" }
    FadeRow(
        i.name,
        buildString {
            append(i.edition.label)
            if (server != null) append(" · joins $server")
            append(" · ").append(if (i.lastPlayed > 0) "played ${formatDate(i.lastPlayed)}" else "never played")
        },
        actions = {
            IconAction(Icons.Rounded.PlayArrow, "Launch", {
                val h = i.host
                if (h != null) MinecraftLauncher.launchAndJoin(ctx, i.edition, h, i.port)
                else MinecraftLauncher.launch(ctx, i.edition)
                InstanceStore.touch(i.id)
            }, tint = FadeAccent)
            Spacer(Modifier.width(6.dp))
            IconAction(Icons.Rounded.Delete, "Delete", { InstanceStore.remove(i) }, tint = Color(0xFFFF6B6B))
        }
    )
}
