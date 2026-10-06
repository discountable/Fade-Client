package com.fade.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.data.NewsItem
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel

@Composable
fun NewsCard(item: NewsItem, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(FadePanel).padding(14.dp)) {
        Text(item.title, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(item.body, color = FadeDim, fontSize = 13.sp)
    }
}
