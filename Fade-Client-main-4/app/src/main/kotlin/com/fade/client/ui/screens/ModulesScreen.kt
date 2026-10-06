package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.modules.api.Module
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.components.SettingControl
import com.fade.client.ui.theme.*

@Composable
fun ModulesScreen() {
    val groups = remember { ModuleManager.modules.groupBy { it.category } }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.forEach { (category, mods) ->
            item(key = "h_${category.name}") {
                Text(category.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
            }
            items(mods, key = { it.id }) { ModuleCard(it) }
        }
    }
}

@Composable
private fun ModuleCard(m: Module) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(FadePanel).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.name, fontWeight = FontWeight.SemiBold)
                Text(m.description, color = FadeDim, fontSize = 12.sp)
            }
            Switch(
                checked = m.enabled,
                onCheckedChange = { ModuleManager.setEnabled(m, it) },
                colors = SwitchDefaults.colors(checkedTrackColor = FadeAccent, checkedThumbColor = FadeBg)
            )
        }
        if (m.enabled) m.settings.forEach { SettingControl(it) }
    }
}
