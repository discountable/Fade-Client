package com.fade.client.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.data.NewsFeed
import com.fade.client.ui.components.FadeCard
import com.fade.client.ui.components.ScreenHeader
import com.fade.client.ui.components.SectionLabel
import com.fade.client.ui.components.Tag
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeDim
import com.fade.client.utils.openUrl

@Composable
fun NewsScreen() {
    val ctx = LocalContext.current
    val news = remember { NewsFeed.items(ctx) }
    val log = remember { NewsFeed.changelog(ctx) }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "header") { ScreenHeader("News", "${news.size} posts") }

        if (log != null) {
            item(key = "changelog") {
                FadeCard(highlight = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(log.headline, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White, modifier = Modifier.weight(1f))
                        Tag("Changelog")
                    }
                    if (log.summary.isNotEmpty()) Text(log.summary, color = FadeDim, fontSize = 13.sp)
                    log.sections.forEach { sec ->
                        SectionLabel(sec.title, Modifier.padding(top = 10.dp, bottom = 4.dp))
                        sec.items.forEach { (text, url) ->
                            Text(
                                "•  $text", fontSize = 13.sp,
                                color = if (url != null) FadeAccent else Color.White,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        items(news, key = { it.id.ifEmpty { it.title } }) { n ->
            FadeCard(highlight = n.important, onClick = n.url?.let { u -> { openUrl(ctx, u) } }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(n.title, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.weight(1f))
                    if (n.category.isNotEmpty()) Tag(n.category, if (n.important) FadeAccent else FadeDim)
                }
                Text(n.date, color = FadeDim, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                Text(n.body, color = FadeDim, fontSize = 13.sp)
            }
        }

        if (news.isEmpty()) item(key = "empty") { Text("No news yet.", color = FadeDim) }
    }
}
