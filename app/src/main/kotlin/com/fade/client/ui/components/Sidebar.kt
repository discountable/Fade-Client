package com.fade.client.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.fade.client.R
import com.fade.client.ui.navigation.Tab
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel2

@Composable
fun Sidebar(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(
        Modifier.width(76.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(painterResource(R.drawable.fade_logo), "Fade Client", Modifier.size(40.dp))
        Spacer(Modifier.height(4.dp))
        Tab.values().forEach { tab ->
            val on = tab == selected
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (on) FadePanel2 else Color.Transparent)
                    .clickable { onSelect(tab) },
                contentAlignment = Alignment.Center
            ) { Icon(tab.icon, tab.label, tint = if (on) FadeAccent else FadeDim) }
        }
    }
}
