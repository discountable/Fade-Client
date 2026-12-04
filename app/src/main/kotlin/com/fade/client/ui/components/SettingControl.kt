package com.fade.client.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.modules.api.BooleanSetting
import com.fade.client.modules.api.ChoiceSetting
import com.fade.client.modules.api.IntSetting
import com.fade.client.modules.api.Setting
import com.fade.client.ui.theme.*
import kotlin.math.roundToInt

private val LabelColor = Color(0xFFD4D4D8)

/** Draws the right control for each setting type. */
@Composable
fun SettingControl(s: Setting<*>) {
    when (s) {
        is BooleanSetting -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.label, fontSize = 14.sp, color = LabelColor, modifier = Modifier.weight(1f))
            FadeSwitch(s.value, { s.update(it) })
        }
        is IntSetting -> Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.label, fontSize = 14.sp, color = LabelColor, modifier = Modifier.weight(1f))
                Text("${s.value}${s.unit}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            Slider(
                value = s.value.toFloat(),
                onValueChange = { s.update(it.roundToInt()) },
                valueRange = s.range.first.toFloat()..s.range.last.toFloat(),
                steps = (s.range.last - s.range.first - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = FadeAccent, activeTrackColor = FadeAccent, inactiveTrackColor = FadePanel2,
                    activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent
                )
            )
        }
        is ChoiceSetting -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.label, fontSize = 14.sp, color = LabelColor, modifier = Modifier.weight(1f).padding(end = 12.dp))
            ChipRow(s.options, s.value, { s.update(it) })
        }
        else -> {}
    }
}
