package com.fade.client.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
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

private class Particle(val x: Float, val speed: Float, val offset: Float, val radius: Float)

/** Smooth fade + slide-up entrance, staggered by [delayMs]. */
@Composable
private fun Modifier.enter(delayMs: Int): Modifier {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        p.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 40f
    }
}

@Composable
fun HomeScreen(username: String?) {
    val ctx = LocalContext.current
    var edition by remember { mutableStateOf(Edition.Release) }
    val version = remember(edition) { MinecraftLauncher.installedVersion(ctx, edition) }

    // Entrance sequence: the logo glides in, then the launch button pops in.
    val logoIn = remember { Animatable(0f) }
    val buttonIn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            delay(200)
            logoIn.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessVeryLow))
        }
        launch {
            delay(550)
            buttonIn.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
        }
    }

    // Ambient looping animations for the hero area.
    val inf = rememberInfiniteTransition(label = "hero")
    val drift by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = EaseInOutSine), RepeatMode.Reverse), label = "drift"
    )
    val phase by inf.animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "phase"
    )
    val rise by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "rise"
    )
    val logoFloat by inf.animateFloat(
        -8f, 8f, infiniteRepeatable(tween(2800, easing = EaseInOutSine), RepeatMode.Reverse), label = "float"
    )
    val logoGlow by inf.animateFloat(
        0.15f, 0.45f, infiniteRepeatable(tween(2200, easing = EaseInOutSine), RepeatMode.Reverse), label = "glow"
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
            modifier = Modifier.enter(0)
        )

        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(FadeHeroTop, FadeBg)))
                .drawBehind {
                    // Two soft aurora blobs drifting slowly.
                    val r = size.minDimension * 0.9f
                    val c1 = Offset(size.width * (0.2f + 0.3f * drift), size.height * (0.35f + 0.12f * sin(phase)))
                    drawCircle(
                        Brush.radialGradient(listOf(FadeAccent.copy(alpha = 0.20f), Color.Transparent), c1, r),
                        radius = r, center = c1
                    )
                    val c2 = Offset(size.width * (0.85f - 0.3f * drift), size.height * (0.7f - 0.12f * sin(phase)))
                    drawCircle(
                        Brush.radialGradient(listOf(Color(0xFF6C7BFF).copy(alpha = 0.16f), Color.Transparent), c2, r * 0.8f),
                        radius = r * 0.8f, center = c2
                    )
                    // Particles floating upwards, fading in/out.
                    particles.forEach { p ->
                        val t = (rise * p.speed + p.offset) % 1f
                        val a = sin(PI.toFloat() * t) * 0.55f
                        drawCircle(
                            FadeAccent.copy(alpha = a),
                            radius = p.radius * density,
                            center = Offset(size.width * p.x + 12f * sin(phase + p.offset * 6f), size.height * (1f - t))
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painterResource(R.drawable.fade_logo), null,
                Modifier.align(Alignment.CenterStart).padding(start = 40.dp).size(110.dp)
                    .drawBehind {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(FadeAccent.copy(alpha = logoGlow * logoIn.value.coerceIn(0f, 1f)), Color.Transparent)
                            ),
                            radius = size.maxDimension * 0.95f
                        )
                    }
                    .graphicsLayer {
                        val p = logoIn.value
                        alpha = p.coerceIn(0f, 1f)
                        translationX = (1f - p) * -140f
                        translationY = logoFloat * density
                        val s = 0.6f + 0.4f * p
                        scaleX = s; scaleY = s
                        rotationZ = (1f - p) * -12f
                    }
            )

            LaunchButton(
                title = if (version != null) "Launch game" else "Install Minecraft",
                subtitle = if (version != null) "${edition.label} $version with Fade Client" else "${edition.label} not found",
                appear = buttonIn.value,
                onClick = { MinecraftLauncher.launch(ctx, edition) }
            )
        }

        Row(Modifier.enter(750), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        Text("News", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.enter(850))
        Row(
            Modifier.fillMaxWidth().height(96.dp).enter(950),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NewsRepository.latest.forEach { NewsCard(it, Modifier.weight(1f)) }
        }
    }
}

/** Launch button: bouncy entrance, breathing glow, light sweep and press feedback. */
@Composable
private fun LaunchButton(title: String, subtitle: String, appear: Float, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed) 0.93f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "press"
    )

    val inf = rememberInfiniteTransition(label = "btn")
    val glow by inf.animateFloat(
        0.25f, 0.65f, infiniteRepeatable(tween(1800, easing = EaseInOutSine), RepeatMode.Reverse), label = "btnGlow"
    )
    val breathe by inf.animateFloat(
        1f, 1.035f, infiniteRepeatable(tween(1800, easing = EaseInOutSine), RepeatMode.Reverse), label = "breathe"
    )
    val shimmer by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2800, easing = LinearEasing)), label = "shimmer"
    )

    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .graphicsLayer {
                val a = appear.coerceIn(0f, 1f)
                alpha = a
                val s = (0.65f + 0.35f * appear) * pressScale * (if (appear >= 1f) breathe else 1f)
                scaleX = s; scaleY = s
                translationY = (1f - appear) * 70f
            }
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(FadeAccent.copy(alpha = glow * 0.7f), Color.Transparent)),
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
                    val w = size.width
                    val x = -w * 0.5f + w * 2f * shimmer
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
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
