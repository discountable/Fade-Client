package com.fade.client.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.core.backup.FadeBackupManager
import com.fade.client.core.diagnostics.ClientHealthMonitor
import com.fade.client.core.network.NetworkStatus
import com.fade.client.core.content.ContentAccess
import com.fade.client.core.minecraft.Edition
import com.fade.client.core.overlay.BubbleService
import com.fade.client.core.minecraft.MinecraftLauncher
import com.fade.client.data.AppSettings
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadeBg
import com.fade.client.ui.theme.FadePanel
import com.fade.client.utils.CrashReporter
import com.fade.client.utils.PackageUtils

@Composable
fun SettingsScreen(vm: SessionViewModel) {
    val ctx = LocalContext.current
    var keyText by remember { mutableStateOf(AppSettings.curseForgeKey) }
    var crash by remember { mutableStateOf(CrashReporter.pending(ctx)) }
    var showCrash by remember { mutableStateOf(false) }

    // Re-check the overlay permission when coming back from the system screen.
    var overlayOk by remember { mutableStateOf(BubbleService.canDraw(ctx)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) overlayOk = BubbleService.canDraw(ctx) }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) ContentAccess.set(ctx, uri)
    }

    var health by remember { mutableStateOf(ClientHealthMonitor.snapshot(ctx)) }
    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            runCatching {
                val source = FadeBackupManager.latestBackup(ctx) ?: FadeBackupManager.createProfileBackup(ctx)
                ctx.contentResolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } }
                Toast.makeText(ctx, "Fade profile exported", Toast.LENGTH_SHORT).show()
            }.onFailure { Toast.makeText(ctx, "Backup export failed", Toast.LENGTH_SHORT).show() }
        }
    }
    val restoreBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val temp = java.io.File(ctx.cacheDir, "restore_profile.zip")
                ctx.contentResolver.openInputStream(uri)?.use { input -> temp.outputStream().use { input.copyTo(it) } }
                val ok = FadeBackupManager.restoreProfile(ctx, temp)
                temp.delete()
                Toast.makeText(ctx, if (ok) "Profile restored" else "Invalid Fade profile", Toast.LENGTH_SHORT).show()
            }.onFailure { Toast.makeText(ctx, "Profile restore failed", Toast.LENGTH_SHORT).show() }
        }
    }

    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(FadePanel)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Settings", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Edition.values().forEach { e ->
            val v = MinecraftLauncher.installedVersion(ctx, e)
            Text("${e.label}: ${v ?: "not installed"}", color = if (v != null) Color.White else FadeDim)
        }
        if (vm.username != null) {
            Text("Signed in as ${vm.username}", color = FadeAccent)
            OutlinedButton(onClick = { vm.logout() }) { Text("Sign out") }
        }

        SectionLabel("In-game menu button", Modifier.padding(top = 8.dp))
        Text(
            "A small F button inside the game to turn modules on and off while you play.",
            color = FadeDim, fontSize = 13.sp
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show when launching the game", fontSize = 14.sp, modifier = Modifier.weight(1f))
            Switch(
                checked = AppSettings.bubbleEnabled, onCheckedChange = { AppSettings.saveBubbleEnabled(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = FadeAccent, checkedThumbColor = FadeBg)
            )
        }
        if (overlayOk) {
            Text("Permission granted.", color = FadeDim, fontSize = 13.sp)
        } else {
            Text("Needs the \"Display over other apps\" permission.", color = FadeDim, fontSize = 13.sp)
            FadeGhostButton("Grant permission", { BubbleService.requestPermission(ctx) })
        }

        SectionLabel("Minecraft folder", Modifier.padding(top = 8.dp))
        Text(
            if (ContentAccess.treeUri != null) "Access granted. Used by the Content tab." else "Not set. Needed to manage worlds, packs and screenshots.",
            color = FadeDim, fontSize = 13.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FadeGhostButton(if (ContentAccess.treeUri == null) "Choose folder" else "Change folder", { folderPicker.launch(null) })
            if (ContentAccess.treeUri != null) FadeGhostButton("Forget", { ContentAccess.clear(ctx) })
        }

        SectionLabel("CurseForge", Modifier.padding(top = 8.dp))
        Text("API key used by the Explore tab (free at console.curseforge.com).", color = FadeDim, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FadeField(keyText, { keyText = it.trim() }, "API key", Modifier.weight(1f))
            FadeButton("Save", { AppSettings.saveCurseForgeKey(keyText) }, enabled = keyText != AppSettings.curseForgeKey)
        }

        SectionLabel("Client health", Modifier.padding(top = 8.dp))
        FadeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (NetworkStatus.isOnline()) "Online" else "Offline", fontWeight = FontWeight.SemiBold)
                    Text("${health.network} • ${health.memoryUsedMb}/${health.memoryTotalMb} MB RAM", color = FadeDim, fontSize = 12.sp)
                    Text("${"%.1f".format(java.util.Locale.US, health.storageFreeGb)} GB free • Android ${health.android}", color = FadeDim, fontSize = 12.sp)
                }
                Tag(if (health.lowMemory) "Low memory" else "Healthy", if (health.lowMemory) Color(0xFFFFB4AB) else FadeAccent)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FadeGhostButton("Refresh", { health = ClientHealthMonitor.snapshot(ctx) })
                FadeButton("Backup", { createBackup.launch("fade_profile.zip") })
                FadeGhostButton("Restore", { restoreBackup.launch(arrayOf("application/zip")) })
            }
        }

        SectionLabel("Diagnostics", Modifier.padding(top = 8.dp))
        if (crash != null) {
            Text("A crash log from the last run is available.", color = FadeDim, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FadeGhostButton("View", { showCrash = true })
                FadeGhostButton("Clear", { CrashReporter.clear(ctx); crash = null })
            }
        } else {
            Text("No crashes recorded.", color = FadeDim, fontSize = 13.sp)
        }

        SectionLabel("About", Modifier.padding(top = 8.dp))
        Text("Fade Client ${PackageUtils.versionNameOf(ctx, ctx.packageName) ?: ""}", color = Color.White, fontSize = 14.sp)
        Text(
            "Instances, content, servers and mod catalog features are inspired by LeviLauncher " +
                "(LiteLDev/LeviLaunchroid, LGPL-3.0), re-implemented for Fade.",
            color = FadeDim, fontSize = 12.sp
        )
    }

    if (showCrash) crash?.let { text -> CrashDialog(text, onClose = { showCrash = false }) }
}
