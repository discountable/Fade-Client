package com.fade.client.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.ui.navigation.Section
import com.fade.client.ui.navigation.Tab
import com.fade.client.ui.theme.*
import com.fade.client.utils.openUrl

/** External links shown under the navigation. Leave a value empty to hide its entry. */
object FadeLinks {
    const val DISCORD = ""
    const val WEBSITE = ""
}

private val NavText = Color(0xFFE4E4E7)

/**
 * Left column: section title, the section's pages, external links and the account card at the bottom.
 * [collapsed] shrinks it to an icon rail.
 */
@Composable
fun Sidebar(
    section: Section,
    selected: Tab,
    collapsed: Boolean,
    username: String?,
    skin: String,
    onToggle: () -> Unit,
    onSelect: (Tab) -> Unit,
    onAccount: () -> Unit
) {
    val ctx = LocalContext.current
    val width by animateDpAsState(if (collapsed) 68.dp else 232.dp, tween(220), label = "sidebarWidth")

    Column(Modifier.width(width).fillMaxHeight().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)) {
        // Header: section title + collapse toggle (the toggle stays alone when collapsed).
        Row(
            Modifier.fillMaxWidth().height(48.dp).padding(start = if (collapsed) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
        ) {
            if (!collapsed) {
                Text(
                    section.label, style = MaterialTheme.typography.headlineMedium, color = Color.White,
                    maxLines = 1, modifier = Modifier.weight(1f)
                )
            }
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.ViewSidebar, if (collapsed) "Expand sidebar" else "Collapse sidebar",
                    tint = FadeDim, modifier = Modifier.size(20.dp).graphicsLayer { scaleX = -1f }
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            section.tabs.forEach { tab ->
                NavItem(tab.icon, tab.label, tab == selected, collapsed) { onSelect(tab) }
            }

            val links = listOf(
                Triple(Icons.Outlined.Forum, "Discord", FadeLinks.DISCORD),
                Triple(Icons.Outlined.Language, "Website", FadeLinks.WEBSITE)
            ).filter { it.third.isNotEmpty() }
            if (links.isNotEmpty()) {
                Box(Modifier.padding(horizontal = 8.dp, vertical = 12.dp).fillMaxWidth().height(1.dp).background(FadeBorder))
                links.forEach { (icon, label, url) -> NavItem(icon, label, false, collapsed) { openUrl(ctx, url) } }
            }
        }

        Spacer(Modifier.height(10.dp))
        AccountCard(username, skin, collapsed, onAccount)
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, collapsed: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().height(46.dp).clip(shape)
            .background(if (selected) FadePanel2 else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = if (collapsed) 0.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
    ) {
        Icon(icon, label, tint = if (selected) Color.White else NavText, modifier = Modifier.size(20.dp))
        AnimatedVisibility(!collapsed, enter = fadeIn(tween(160)), exit = fadeOut(tween(100))) {
            Text(
                label, modifier = Modifier.padding(start = 14.dp),
                color = if (selected) Color.White else NavText,
                fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Avatar, name and status card pinned to the bottom of the sidebar. */
@Composable
private fun AccountCard(username: String?, skin: String, collapsed: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(FadePanel).border(1.dp, FadeBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (collapsed) 0.dp else 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
    ) {
        if (username != null) {
            SkinHead(skin, 32.dp, corner = 16.dp)
        } else {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(FadePanel2).border(1.dp, FadeBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) { Text("?", color = FadeDim, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
        }
        if (!collapsed) {
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    username ?: "Guest", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color.White,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(if (username != null) "Signed in" else "Tap to sign in", color = FadeDim, fontSize = 12.sp, maxLines = 1)
            }
            Icon(Icons.Rounded.MoreVert, null, tint = FadeMuted, modifier = Modifier.size(18.dp))
        }
    }
}
