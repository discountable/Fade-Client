package com.fade.client.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.fade.client.core.backup.FadeBackupManager
import com.fade.client.core.content.ContentAccess
import com.fade.client.core.diagnostics.ClientHealthMonitor
import com.fade.client.core.minecraft.Edition
import com.fade.client.core.minecraft.MinecraftLauncher
import com.fade.client.core.network.NetworkStatus
import com.fade.client.core.overlay.BubbleService
import com.fade.client.data.AppSettings
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*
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
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenHeader("General", "Launcher, game and account preferences")

        Label("Minecraft")
        FadeGroup {
            Edition.values().forEachIndexed { i, e ->
                if (i > 0) FadeGroupDivider()
                val v = MinecraftLauncher.installedVersion(ctx, e)
                InfoRow(e.label, v ?: "Not installed", valueColor = if (v != null) Color.White else FadeMuted)
            }
        }

        if (vm.username != null) {
            Label("Account")
            FadeGroup {
                InfoRow("Signed in as", vm.username) { FadeGhostButton("Sign out", { vm.logout() }) }
            }
        }

        Label("In-game menu")
        FadeGroup {
            InfoRow("Menu button", "A small F button in the game to toggle modules while you play") {
                FadeSwitch(AppSettings.bubbleEnabled, { AppSettings.saveBubbleEnabled(it) })
            }
            FadeGroupDivider()
            InfoRow("Display over other apps", if (overlayOk) null else "Needed to show the button") {
                if (overlayOk) Text("Granted", color = FadeGreen, fontSize = 15.sp)
                else FadeGhostButton("Grant", { BubbleService.requestPermission(ctx) })
            }
        }

        Label("Minecraft folder")
        FadeGroup {
            InfoRow(
                if (ContentAccess.treeUri != null) "Access granted" else "Not set",
                if (ContentAccess.treeUri != null) "Used by the Content page" else "Needed to manage worlds, packs and screenshots"
            ) {
                if (ContentAccess.treeUri != null) {
                    FadeGhostButton("Forget", { ContentAccess.clear(ctx) })
                    Spacer(Modifier.width(8.dp))
                }
                FadeGhostButton(if (ContentAccess.treeUri == null) "Choose" else "Change", { folderPicker.launch(null) })
            }
        }

        Label("CurseForge")
        FadeGroup {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FadeField(keyText, { keyText = it.trim() }, "API key (free at console.curseforge.com)", Modifier.weight(1f))
                FadeButton("Save", { AppSettings.saveCurseForgeKey(keyText) }, enabled = keyText != AppSettings.curseForgeKey)
            }
        }

        Label("Client health")
        FadeGroup {
            InfoRow("Status") {
                Tag(if (health.lowMemory) "Low memory" else "Healthy", if (health.lowMemory) FadeAmber else FadeGreen)
            }
            FadeGroupDivider()
            InfoRow("Network", "${if (NetworkStatus.isOnline()) "Online" else "Offline"} · ${health.network}")
            FadeGroupDivider()
            InfoRow("Memory", "${health.memoryUsedMb} / ${health.memoryTotalMb} MB")
            FadeGroupDivider()
            InfoRow("Free storage", "${"%.1f".format(java.util.Locale.US, health.storageFreeGb)} GB")
            FadeGroupDivider()
            InfoRow("Android", health.android.toString())
            FadeGroupDivider()
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FadeGhostButton("Refresh", { health = ClientHealthMonitor.snapshot(ctx) })
                FadeGhostButton("Restore profile", { restoreBackup.launch(arrayOf("application/zip")) })
                FadeButton("Back up profile", { createBackup.launch("fade_profile.zip") })
            }
        }

        Label("Diagnostics")
        FadeGroup {
            if (crash != null) {
                InfoRow("Crash log", "A crash log from the last run is available") {
                    FadeGhostButton("Clear", { CrashReporter.clear(ctx); crash = null })
                    Spacer(Modifier.width(8.dp))
                    FadeButton("View", { showCrash = true })
                }
            } else {
                InfoRow("Crash log", "No crashes recorded", valueColor = FadeDim)
            }
        }

        Label("About")
        FadeGroup {
            InfoRow("Fade Client", PackageUtils.versionNameOf(ctx, ctx.packageName) ?: "—")
            FadeGroupDivider()
            Text(
                "Instances, content, servers and mod catalog features are inspired by LeviLauncher " +
                    "(LiteLDev/LeviLaunchroid, LGPL-3.0), re-implemented for Fade. Interface set in Inter (SIL OFL 1.1).",
                color = FadeMuted, fontSize = 12.sp, lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
    }

    if (showCrash) crash?.let { text -> CrashDialog(text, onClose = { showCrash = false }) }
}

@Composable
private fun Label(text: String) = SectionLabel(text, Modifier.padding(top = 10.dp))
