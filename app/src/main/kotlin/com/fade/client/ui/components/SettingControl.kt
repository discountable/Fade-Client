package com.fade.client.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.modules.api.BooleanSetting
import com.fade.client.modules.api.ChoiceSetting
import com.fade.client.modules.api.IntSetting
import com.fade.client.modules.api.Setting
import com.fade.client.ui.theme.*
import kotlin.math.roundToInt

/** Draws the right control for each setting type. */
@Composable
fun SettingControl(s: Setting<*>) {
    when (s) {
        is BooleanSetting -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.label, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Switch(checked = s.value, onCheckedChange = { s.update(it) })
        }
        is IntSetting -> Column(Modifier.fillMaxWidth()) {
            Text("${s.label}: ${s.value}${s.unit}", fontSize = 14.sp)
            Slider(
                value = s.value.toFloat(),
                onValueChange = { s.update(it.roundToInt()) },
                valueRange = s.range.first.toFloat()..s.range.last.toFloat(),
                steps = (s.range.last - s.range.first - 1).coerceAtLeast(0)
            )
        }
        is ChoiceSetting -> Column(Modifier.fillMaxWidth()) {
            Text(s.label, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                s.options.forEach { opt ->
                    FilterChip(
                        selected = s.value == opt, onClick = { s.update(opt) }, label = { Text(opt) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FadePanel2, selectedLabelColor = FadeAccent
                        )
                    )
                }
            }
        }
        else -> {}
    }
}
