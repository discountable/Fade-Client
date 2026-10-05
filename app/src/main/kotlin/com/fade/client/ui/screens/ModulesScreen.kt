package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.modules.ModuleRegistry
import com.fade.client.ui.components.EmptyState
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel

@Composable
fun ModulesScreen() {
    if (ModuleRegistry.all.isEmpty()) {
        EmptyState("Módulos", "Aquí vas a activar y configurar los módulos de Fade Client. Llegan en la próxima versión.")
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ModuleRegistry.all) { m ->
            var on by remember { mutableStateOf(m.enabled) }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(FadePanel).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(m.name)
                    Text(m.description, color = FadeDim, fontSize = 12.sp)
                }
                Switch(checked = on, onCheckedChange = { on = it; m.enabled = it })
            }
        }
    }
}
