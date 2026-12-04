package com.fade.client.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.impl.PingModule
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*

@Composable
fun ModulesScreen() {
    val mods = ModuleManager.modules
    val active = mods.count { it.enabled }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "header") { ScreenHeader("Modules", "$active of ${mods.size} active") }
        items(mods, key = { it.id }) { ModuleCard(it) }
        item(key = "end") { Spacer(Modifier.height(4.dp)) }
    }
}

private fun iconFor(m: Module): ImageVector = when (m) {
    is PingModule -> Icons.Outlined.NetworkCheck
    else -> when (m.category) {
        ModuleCategory.Gameplay -> Icons.Outlined.SportsEsports
        ModuleCategory.Display -> Icons.Outlined.Visibility
        ModuleCategory.Controls -> Icons.Outlined.TouchApp
        else -> Icons.Outlined.Extension
    }
}

@Composable
private fun ModuleCard(m: Module) {
    val shape = RoundedCornerShape(16.dp)
    val on = m.enabled
    val border by animateColorAsState(if (on) Color(0xFF3A3A3E) else FadeBorder, label = "moduleBorder")

    Column(Modifier.fillMaxWidth().clip(shape).background(FadePanel).border(1.dp, border, shape)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (on) Color(0xFF26262A) else FadePanel2),
                contentAlignment = Alignment.Center
            ) {
                Icon(iconFor(m), m.name, tint = if (on) Color.White else FadeDim, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color.White)
                    if (m.requiresLoader) { Spacer(Modifier.width(8.dp)); Tag("Unavailable", FadeAmber) }
                }
                Text(m.description, color = FadeDim, fontSize = 13.sp, maxLines = 2)
            }
            Spacer(Modifier.width(12.dp))
            FadeSwitch(on, { ModuleManager.setEnabled(m, it) })
        }
        AnimatedVisibility(visible = on && (m.settings.isNotEmpty() || m is PingModule)) {
            Column {
                FadeGroupDivider()
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (m is PingModule) PingReadout(m)
                    m.settings.forEach { SettingControl(it) }
                }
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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(FadePanel2).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(if (ms != null) "$ms ms" else "— ms", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = tint)
            Text(pingLabel(ms), color = FadeDim, fontSize = 13.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
            listOf(10.dp, 18.dp, 26.dp, 34.dp).forEachIndexed { i, h ->
                Box(
                    Modifier.width(7.dp).height(h).clip(RoundedCornerShape(3.dp))
                        .background(if (i < level) tint else Color(0xFF2A2A2E))
                )
            }
        }
    }
}
