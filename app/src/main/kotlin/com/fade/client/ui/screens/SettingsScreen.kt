package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.core.minecraft.Edition
import com.fade.client.core.minecraft.MinecraftLauncher
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel

@Composable
fun SettingsScreen(vm: SessionViewModel) {
    val ctx = LocalContext.current
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(FadePanel).padding(20.dp),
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
        Text("Fade Client 0.1.0", color = FadeDim, fontSize = 13.sp)
    }
}
