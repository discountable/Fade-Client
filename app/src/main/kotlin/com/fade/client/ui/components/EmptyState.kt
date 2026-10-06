package com.fade.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel

@Composable
fun EmptyState(title: String, body: String) {
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(FadePanel),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(body, color = FadeDim, modifier = Modifier.widthIn(max = 380.dp))
    }
}
