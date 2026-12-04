package com.fade.client.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.R
import com.fade.client.core.game.GameCompat
import com.fade.client.core.minecraft.Edition
import com.fade.client.core.minecraft.MinecraftLauncher
import com.fade.client.data.NewsFeed
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.components.*
import com.fade.client.ui.navigation.Tab
import com.fade.client.ui.theme.*
import com.fade.client.utils.PackageUtils
import com.fade.client.utils.StoreUtils
import kotlinx.coroutines.delay

/** Long, soft deceleration (no overshoot). */
private val Smooth = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** Fade + short slide-up entrance, staggered by [delayMs]. Transform only, so it never re-layouts. */
@Composable
private fun Modifier.enter(delayMs: Int): Modifier {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        p.animateTo(1f, tween(520, easing = Smooth))
    }
    return graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 14f
    }
}

/** "Overview": launch card, game status, compatibility and what's new. */
@Composable
fun HomeScreen(vm: SessionViewModel, onOpen: (Tab) -> Unit) {
    val ctx = LocalContext.current
    var edition by remember { mutableStateOf(Edition.Release) }
    val version = remember(edition) { MinecraftLauncher.installedVersion(ctx, edition) }
    val compat = remember(edition, version) { GameCompat.status(ctx, edition.pkg, version) }
    val lastWorking = remember(edition) { GameCompat.lastWorking(ctx, edition.pkg) }
    val log = remember { NewsFeed.changelog(ctx) }
    val appVersion = remember { PackageUtils.versionNameOf(ctx, ctx.packageName) }
    val mods = ModuleManager.modules
    val active = mods.count { it.enabled }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.enter(0)) {
            ScreenHeader("Overview", vm.username?.let { "Welcome back, $it" })
        }

        // Launch
        LaunchCard(
            edition = edition,
            version = version,
            onEdition = { edition = it },
            onLaunch = {
                if (version != null) MinecraftLauncher.launch(ctx, edition) else StoreUtils.openStorePage(ctx, edition.pkg)
            },
            modifier = Modifier.enter(60)
        )

        // Game
        Column(Modifier.enter(120), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Game", Modifier.padding(top = 8.dp), "Details") { onOpen(Tab.Instances) }
            FadeGroup {
                InfoRow(
                    "Status",
                    if (version != null) "Installed" else "Not installed",
                    valueColor = if (version != null) FadeGreen else FadeRed
                )
                FadeGroupDivider()
                InfoRow("Version", version ?: "—")
                FadeGroupDivider()
                InfoRow("Modules", "$active of ${mods.size} active", onClick = { onOpen(Tab.Modules) })
            }
        }

        // Compatibility
        Column(Modifier.enter(180), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Compatibility", Modifier.padding(top = 8.dp))
            val (title, subtitle) = when (compat) {
                GameCompat.Status.Verified -> "Works with Fade" to "Minecraft $version has started with Fade on this device"
                GameCompat.Status.Untested -> "New version detected" to
                    (if (lastWorking != null) "Last worked with $lastWorking · launch once to verify $version"
                    else "Launch Minecraft $version once to verify it")
                GameCompat.Status.NotInstalled -> "Minecraft not found" to "Install ${edition.label} to play with Fade"
            }
            LinkCard(title, subtitle, onClick = { onOpen(Tab.Instances) }) {
                CompatMark(compat)
            }
        }

        // What's new
        if (log != null) {
            Column(Modifier.enter(240), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("What's New", Modifier.padding(top = 8.dp), "All updates") { onOpen(Tab.UpdateLog) }
                FadeCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            appVersion?.let { "v$it" } ?: log.headline,
                            fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                        Tag("Latest")
                    }
                    Spacer(Modifier.height(10.dp))
                    log.sections.flatMap { it.items }.take(4).forEach { (text, _) -> Bullet(text) }
                }
            }
        }
    }
}

@Composable
private fun LaunchCard(
    edition: Edition,
    version: String?,
    onEdition: (Edition) -> Unit,
    onLaunch: () -> Unit,
    modifier: Modifier = Modifier
) {
    FadeCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(FadePanel2)
                    .border(1.dp, FadeBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) { Image(painterResource(R.drawable.fade_logo), null, Modifier.size(32.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (version != null) "${edition.label} $version" else edition.label,
                    fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Color.White,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (version != null) "Ready to launch with Fade Client" else "Not installed on this device",
                    color = FadeDim, fontSize = 13.sp, maxLines = 1
                )
            }
            Spacer(Modifier.width(12.dp))
            FadeButton(
                if (version != null) "Launch" else "Install", onLaunch,
                icon = if (version != null) Icons.Rounded.PlayArrow else null
            )
        }
        Spacer(Modifier.height(14.dp))
        ChipRow(Edition.values().map { it.label }, edition.label, { l -> onEdition(Edition.values().first { it.label == l }) })
    }
}

/** Two-letter mark for the compatibility card, coloured by status. */
@Composable
private fun CompatMark(status: GameCompat.Status) {
    val color = when (status) {
        GameCompat.Status.Verified -> FadeGreen
        GameCompat.Status.Untested -> FadeAmber
        GameCompat.Status.NotInstalled -> FadeRed
    }
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = color)) { append("m") }
            withStyle(SpanStyle(color = Color.White)) { append("C") }
        },
        fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp,
        modifier = Modifier.width(48.dp)
    )
}

@Composable
private fun Bullet(text: String) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 8.dp).size(4.dp).background(FadeMuted))
        Spacer(Modifier.width(14.dp))
        Text(text, color = Color(0xFFD4D4D8), fontSize = 15.sp, lineHeight = 21.sp)
    }
}
