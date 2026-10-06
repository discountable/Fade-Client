package com.fade.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.modules.ModuleRegistry
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel2

val OnlineGreen = Color(0xFF3DDC84)

@Composable
fun TopBar(
    online: Int?,
    username: String?,
    skin: String,
    onAccountClick: () -> Unit,
    onSkinClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (online != null) OnlineGreen else FadeDim))
        Spacer(Modifier.width(6.dp))
        Text(if (online != null) "$online online" else "Offline", color = FadeDim, fontSize = 13.sp)

        val ping = ModuleRegistry.ping
        if (ping.enabled) {
            Spacer(Modifier.width(14.dp))
            val ms = ping.pingMs
            val tint = if (ping.colorize.value) pingColor(ms) else FadeDim
            val value = if (ms != null) "$ms ms" else "— ms"
            Text(
                if (ping.display.value == "Detailed") "Ping $value" else value,
                color = tint, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(FadePanel2)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.width(14.dp))
        if (username != null) {
            SkinHead(skin, 28.dp, Modifier.clickable(onClick = onSkinClick))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            username ?: "Sign in",
            color = FadeAccent, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(FadePanel2)
                .clickable(onClick = onAccountClick).padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
