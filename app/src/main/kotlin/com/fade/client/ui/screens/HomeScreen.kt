package com.fade.client.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.R
import com.fade.client.core.minecraft.Edition
import com.fade.client.core.minecraft.MinecraftLauncher
import com.fade.client.data.NewsRepository
import com.fade.client.ui.components.NewsCard
import com.fade.client.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Long, soft deceleration (no overshoot): the core of the "smooth" feel. */
private val Smooth = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** Gentle ease in and out, used for the logo glide. */
private val Glide = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

private class Particle(val x: Float, val speed: Float, val offset: Float, val radius: Float)

/** Smooth fade + slide-up entrance, staggered by [delayMs]. */
@Composable
private fun Modifier.enter(delayMs: Int): Modifier {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        p.animateTo(1f, tween(900, easing = Smooth))
    }
    return graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 28f
    }
}

@Composable
fun HomeScreen(username: String?) {
    val ctx = LocalContext.current
    var edition by remember { mutableStateOf(Edition.Release) }
    val version = remember(edition) { MinecraftLauncher.installedVersion(ctx, edition) }

    // Intro timeline (~2.8s):
    //  0.15s  the background fades in; the logo appears large in the centre with a light ring
    //  1.00s  the logo glides to its place on the left while shrinking
    //  1.75s  the launch button rises in
    val bgIn = remember { Animatable(0f) }
    val logoIn = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val logoMove = remember { Animatable(0f) }
    val buttonIn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { bgIn.animateTo(1f, tween(1400, easing = Smooth)) }
        launch { delay(150); logoIn.animateTo(1f, tween(1000, easing = Smooth)) }
        launch { delay(250); ring.animateTo(1f, tween(1600, easing = Smooth)) }
        launch { delay(1000); logoMove.animateTo(1f, tween(1100, easing = Glide)) }
        launch { delay(1750); buttonIn.animateTo(1f, tween(1000, easing = Smooth)) }
    }

    // Ambient loops: slow and sinusoidal, so nothing ever looks jerky.
    val inf = rememberInfiniteTransition(label = "hero")
    val drift by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(12000, easing = EaseInOutSine), RepeatMode.Reverse), label = "drift"
    )
    val phase by inf.animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(10000, easing = LinearEasing)), label = "phase"
    )
    val rise by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "rise"
    )
    val logoFloat by inf.animateFloat(
        -6f, 6f, infiniteRepeatable(tween(3600, easing = EaseInOutSine), RepeatMode.Reverse), label = "float"
    )
    val logoGlow by inf.animateFloat(
        0.18f, 0.42f, infiniteRepeatable(tween(3000, easing = EaseInOutSine), RepeatMode.Reverse), label = "glow"
    )
    val particles = remember {
        List(16) {
            Particle(
                x = Random.nextFloat(),
                speed = 0.5f + Random.nextFloat() * 0.8f,
                offset = Random.nextFloat(),
                radius = 1.5f + Random.nextFloat() * 2.5f
            )
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (username != null) "Welcome back, $username" else "Welcome to Fade Client",
            color = FadeDim, fontSize = 15.sp,
            modifier = Modifier.enter(100)
        )

        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(FadeHeroTop, FadeBg)))
                .drawBehind {
                    val bg = bgIn.value
                    // Two soft aurora blobs drifting slowly.
                    val r = size.minDimension * 0.9f
                    val c1 = Offset(size.width * (0.2f + 0.3f * drift), size.height * (0.35f + 0.12f * sin(phase)))
                    drawCircle(
                        Brush.radialGradient(listOf(FadeAccent.copy(alpha = 0.20f * bg), Color.Transparent), c1, r),
                        radius = r, center = c1
                    )
                    val c2 = Offset(size.width * (0.85f - 0.3f * drift), size.height * (0.7f - 0.12f * sin(phase)))
                    drawCircle(
                        Brush.radialGradient(listOf(Color(0xFF6C7BFF).copy(alpha = 0.16f * bg), Color.Transparent), c2, r * 0.8f),
                        radius = r * 0.8f, center = c2
                    )
                    // Particles floating upwards, fading in and out.
                    particles.forEach { p ->
                        val t = (rise * p.speed + p.offset) % 1f
                        val a = sin(PI.toFloat() * t) * 0.5f * bg
                        drawCircle(
                            FadeAccent.copy(alpha = a),
                            radius = p.radius * density,
                            center = Offset(size.width * p.x + 12f * sin(phase + p.offset * 6f), size.height * (1f - t))
                        )
                    }
                    // Intro: a light ring expanding from the centre.
                    val rg = ring.value
                    if (rg < 1f) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val rad = size.maxDimension * 0.55f * rg
                        drawCircle(
                            Brush.radialGradient(listOf(FadeAccent.copy(alpha = 0.22f * (1f - rg)), Color.Transparent), c, rad.coerceAtLeast(1f)),
                            radius = rad.coerceAtLeast(1f), center = c
                        )
                        drawCircle(
                            FadeAccent.copy(alpha = 0.45f * (1f - rg)),
                            radius = rad, center = c,
                            style = Stroke(width = 2f * density)
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val boxWidthPx = constraints.maxWidth.toFloat()
            Image(
                painterResource(R.drawable.fade_logo), null,
                Modifier.align(Alignment.CenterStart).padding(start = 40.dp).size(110.dp)
                    .drawBehind {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(FadeAccent.copy(alpha = logoGlow * logoIn.value), Color.Transparent)
                            ),
                            radius = size.maxDimension * 0.95f
                        )
                    }
                    .graphicsLayer {
                        val appear = logoIn.value
                        val move = logoMove.value
                        alpha = appear
                        // Starts at the centre of the box and glides to its resting spot (centre x = 95dp).
                        translationX = (boxWidthPx / 2f - 95.dp.toPx()) * (1f - move)
                        translationY = logoFloat * density
                        // Appears small, grows, and ends up shrinking back to normal size.
                        val s = (0.75f + 0.25f * appear) * (1f + 0.45f * (1f - move))
                        scaleX = s; scaleY = s
                    }
            )

            LaunchButton(
                title = if (version != null) "Launch game" else "Install Minecraft",
                subtitle = if (version != null) "${edition.label} $version with Fade Client" else "${edition.label} not found",
                appear = buttonIn.value,
                onClick = { MinecraftLauncher.launch(ctx, edition) }
            )
        }

        Row(Modifier.enter(2000), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Edition.values().forEach { e ->
                FilterChip(
                    selected = e == edition, onClick = { edition = e },
                    label = { Text(e.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FadePanel2, selectedLabelColor = FadeAccent
                    )
                )
            }
        }

        Text("News", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.enter(2150))
        Row(
            Modifier.fillMaxWidth().height(96.dp).enter(2300),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NewsRepository.latest.forEach { NewsCard(it, Modifier.weight(1f)) }
        }
    }
}

/** Launch button: soft entrance, slow breathing glow, occasional light sweep and smooth press feedback. */
@Composable
private fun LaunchButton(title: String, subtitle: String, appear: Float, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed) 0.95f else 1f,
        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow),
        label = "press"
    )

    val inf = rememberInfiniteTransition(label = "btn")
    val glow by inf.animateFloat(
        0.25f, 0.6f, infiniteRepeatable(tween(2800, easing = EaseInOutSine), RepeatMode.Reverse), label = "btnGlow"
    )
    val breathe by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2800, easing = EaseInOutSine), RepeatMode.Reverse), label = "breathe"
    )
    val shimmer by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "shimmer"
    )

    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .graphicsLayer {
                alpha = appear
                // Rises and grows softly, then breathes very slightly.
                val s = (0.9f + 0.1f * appear) * pressScale * (1f + 0.02f * breathe * appear)
                scaleX = s; scaleY = s
                translationY = (1f - appear) * 36f
            }
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(FadeAccent.copy(alpha = glow * 0.7f * appear), Color.Transparent)),
                    radius = size.maxDimension * 0.75f
                )
            }
    ) {
        Box(
            Modifier
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(FadeAccent, Color(0xFF8C93FF))))
                .drawWithContent {
                    drawContent()
                    // The sweep takes ~2/3 of the cycle and then pauses.
                    val sweep = (shimmer * 1.5f).coerceAtMost(1f)
                    val w = size.width
                    val x = -w * 0.5f + w * 2f * sweep
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.3f), Color.Transparent),
                            start = Offset(x, 0f),
                            end = Offset(x + w * 0.35f, size.height * 0.4f)
                        )
                    )
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 52.dp, vertical = 14.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = FadeBg, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(title, color = FadeBg, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(subtitle, color = FadeBg.copy(alpha = 0.8f), fontSize = 12.sp)
            }
        }
    }
}
