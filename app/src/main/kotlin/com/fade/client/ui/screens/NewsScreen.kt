package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*
import com.fade.client.utils.PackageUtils
import com.fade.client.utils.openUrl

/** "Update Log": the changelog of this build, then the news posts. */
@Composable
fun NewsScreen() {
    val ctx = LocalContext.current
    val news = remember { NewsFeed.items(ctx) }
    val log = remember { NewsFeed.changelog(ctx) }
    val appVersion = remember { PackageUtils.versionNameOf(ctx, ctx.packageName) }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "header") { ScreenHeader("Update Log", "What changed in Fade Client") }

        if (log != null) {
            item(key = "changelog") {
                FadeCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            appVersion?.let { "v$it" } ?: log.headline,
                            fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                        Tag("Latest")
                    }
                    if (log.summary.isNotEmpty()) {
                        Text(log.summary, color = FadeDim, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                    log.sections.forEach { sec ->
                        Text(
                            sec.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.White,
                            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                        )
                        sec.items.forEach { (text, url) ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .then(if (url != null) Modifier.clickable { openUrl(ctx, url) } else Modifier),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(Modifier.padding(top = 8.dp).size(4.dp).background(FadeMuted))
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text, fontSize = 14.sp, lineHeight = 20.sp,
                                    color = if (url != null) Color.White else Color(0xFFD4D4D8)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (news.isNotEmpty()) item(key = "newsHeader") { SectionLabel("News", Modifier.padding(top = 8.dp)) }
        items(news, key = { it.id.ifEmpty { it.title } }) { n ->
            FadeCard(highlight = n.important, onClick = n.url?.let { u -> { openUrl(ctx, u) } }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(n.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color.White, modifier = Modifier.weight(1f))
                    if (n.category.isNotEmpty()) Tag(n.category)
                }
                Text(n.date, color = FadeMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                Spacer(Modifier.height(6.dp))
                Text(n.body, color = FadeDim, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}
