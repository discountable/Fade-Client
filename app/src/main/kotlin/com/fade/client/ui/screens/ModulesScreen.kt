package com.fade.client.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.impl.PingModule
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.components.SettingControl
import com.fade.client.ui.components.Tag
import com.fade.client.ui.components.pingColor
import com.fade.client.ui.components.pingLabel
import com.fade.client.ui.components.pingLevel
import com.fade.client.ui.theme.*

@Composable
fun ModulesScreen() {
    val mods = ModuleManager.modules
    val active = mods.count { it.enabled }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "header") {
            Column {
                Text("Modules", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("$active of ${mods.size} active", color = FadeDim, fontSize = 13.sp)
            }
        }
        items(mods, key = { it.id }) { ModuleCard(it) }
    }
}

private fun iconFor(m: Module): ImageVector = when (m) {
    is PingModule -> Icons.Rounded.NetworkCheck
    else -> when (m.category) {
        ModuleCategory.Gameplay -> Icons.Rounded.SportsEsports
        ModuleCategory.Display -> Icons.Rounded.Visibility
        ModuleCategory.Controls -> Icons.Rounded.TouchApp
        else -> Icons.Rounded.Extension
    }
}

@Composable
private fun ModuleCard(m: Module) {
    val shape = RoundedCornerShape(22.dp)
    val on = m.enabled
    val bg = if (on) Brush.linearGradient(listOf(FadeHeroTop, FadePanel)) else Brush.linearGradient(listOf(FadePanel, FadePanel))

    Column(
        Modifier.fillMaxWidth().clip(shape).background(bg)
            .border(1.dp, if (on) FadeAccent.copy(alpha = 0.45f) else FadePanel2, shape)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (on) FadeAccent.copy(alpha = 0.18f) else FadePanel2),
                contentAlignment = Alignment.Center
            ) {
                Icon(iconFor(m), m.name, tint = if (on) FadeAccent else FadeDim, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                    if (m.requiresLoader) { Spacer(Modifier.width(8.dp)); Tag("Not available yet") }
                }
                Text(m.description, color = FadeDim, fontSize = 12.sp)
            }
            Switch(
                checked = on,
                onCheckedChange = { ModuleManager.setEnabled(m, it) },
                colors = SwitchDefaults.colors(checkedTrackColor = FadeAccent, checkedThumbColor = FadeBg)
            )
        }
        AnimatedVisibility(visible = on) {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (m is PingModule) PingReadout(m)
                m.settings.forEach { SettingControl(it) }
            }
        }
    }
}

/** Big live number + signal bars for the Ping module. */
@Composable
private fun PingReadout(m: PingModule) {
    val ms = m.pingMs
    val level = pingLevel(ms)
    val tint = pingColor(ms)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FadeBg.copy(alpha = 0.55f)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(if (ms != null) "$ms ms" else "— ms", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = tint)
            Text(pingLabel(ms), color = FadeDim, fontSize = 13.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
            listOf(10.dp, 18.dp, 26.dp, 34.dp).forEachIndexed { i, h ->
                Box(
                    Modifier.width(8.dp).height(h).clip(RoundedCornerShape(3.dp))
                        .background(if (i < level) tint else FadePanel2)
                )
            }
        }
    }
}
