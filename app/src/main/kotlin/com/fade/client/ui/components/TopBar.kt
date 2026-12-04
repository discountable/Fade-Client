package com.fade.client.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.R
import com.fade.client.modules.ModuleRegistry
import com.fade.client.ui.navigation.Section
import com.fade.client.ui.theme.*

val OnlineGreen = FadeGreen

/**
 * Logo on the left, section switcher in the middle, connection status on the right.
 * The middle group is centred on the whole bar, not on the space left between the sides.
 */
@Composable
fun TopBar(section: Section, online: Int?, onSection: (Section) -> Unit) {
    Box(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 20.dp)) {
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.fade_logo), null, Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Text("Fade", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = (-0.4).sp)
        }

        Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Section.values().forEach { s ->
                val on = s == section
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (on) FadePanel2 else Color.Transparent)
                        .clickable { onSection(s) },
                    contentAlignment = Alignment.Center
                ) { Icon(s.icon, s.label, tint = if (on) Color.White else FadeDim, modifier = Modifier.size(22.dp)) }
            }
        }

        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
            val ping = ModuleRegistry.ping
            if (ping.enabled) {
                val ms = ping.pingMs
                val tint = if (ping.colorize.value) pingColor(ms) else FadeDim
                val value = if (ms != null) "$ms ms" else "— ms"
                Text(
                    if (ping.display.value == "Detailed") "Ping $value" else value,
                    color = tint, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(FadePanel2)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (online != null) FadeGreen else FadeMuted))
            Spacer(Modifier.width(8.dp))
            Text(if (online != null) "$online online" else "Offline", color = FadeDim, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
