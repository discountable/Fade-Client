package com.fade.client.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.R
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeBg
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadeHeroTop
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Long, soft deceleration with no overshoot. */
private val Smooth = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private val FrameColor = Color(0xFFE6E8FF)

private class BgStar(val x: Float, val y: Float, val radius: Float, val offset: Float)

/** A sparkle: position relative to the logo centre (dp), size (dp) and twinkle offset (radians). */
private class Sparkle(val dx: Float, val dy: Float, val size: Float, val offset: Float)

private val sparkles = listOf(
    Sparkle(-52f, -34f, 7f, 0.0f),
    Sparkle(50f, -40f, 6f, 1.7f),
    Sparkle(0f, -57f, 5f, 3.1f),
    Sparkle(-58f, 14f, 5f, 4.4f),
    Sparkle(56f, 22f, 7f, 5.5f)
)

/** Wave lines under the logo: width (dp) and vertical offset from the centre (dp). */
private val waveWidths = listOf(56f, 40f, 24f)
private val waveOffsets = listOf(40f, 48f, 56f)

/** Unit four-point star (radius 1), built once and only scaled when drawn. */
private val SparkleUnit = Path().apply {
    moveTo(0f, -1f)
    quadraticBezierTo(0f, 0f, 1f, 0f)
    quadraticBezierTo(0f, 0f, 0f, 1f)
    quadraticBezierTo(0f, 0f, -1f, 0f)
    quadraticBezierTo(0f, 0f, 0f, -1f)
    close()
}

/**
 * Intro shown when the launcher starts, built in stages:
 * 1. the name and the logo fade in, 2. a frame draws itself around the logo and the title slides down,
 * 3. wave lines and sparkles appear, 4. the subtitle fades in.
 *
 * Everything that changes every frame is read inside draw/graphicsLayer blocks (no recomposition, no
 * re-layout), and brushes, strokes and paths are created once, so it stays light even on slow devices.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val bg = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    val core = remember { Animatable(0f) }
    val grow = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val waves = remember { List(3) { Animatable(0f) } }
    val spark = remember { Animatable(0f) }
    val sub = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { bg.animateTo(1f, tween(1200, easing = Smooth)) }
            launch { delay(100); title.animateTo(1f, tween(800, easing = Smooth)) }
            launch { delay(300); core.animateTo(1f, tween(1000, easing = Smooth)) }
            launch { delay(800); grow.animateTo(1f, tween(1300, easing = Smooth)) }
            launch { delay(800); ring.animateTo(1f, tween(1300, easing = Smooth)) }
            waves.forEachIndexed { i, a ->
                launch { delay(1300L + i * 150L); a.animateTo(1f, tween(600, easing = Smooth)) }
            }
            launch { delay(1600); spark.animateTo(1f, tween(800, easing = Smooth)) }
            launch { delay(1700); sub.animateTo(1f, tween(800, easing = Smooth)) }
        }
        delay(600)
        onFinished()
    }

    // One slow loop drives every twinkle; all uses are integer multiples so it loops seamlessly.
    val twinkle by rememberInfiniteTransition(label = "twinkle").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "tw"
    )
    val stars = remember {
        List(28) {
            BgStar(Random.nextFloat(), Random.nextFloat(), 0.7f + Random.nextFloat() * 1.3f, Random.nextFloat() * 6.28f)
        }
    }

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(FadeHeroTop, FadeBg))),
        contentAlignment = Alignment.Center
    ) {
        // Stars live in their own layer, so their twinkle never re-records the rest of the screen.
        Box(
            Modifier.fillMaxSize().graphicsLayer { }.drawBehind {
                stars.forEach { s ->
                    val a = (0.12f + 0.5f * (sin(twinkle * 2f + s.offset) + 1f) / 2f) * bg.value
                    drawCircle(
                        Color.White, radius = s.radius * density, alpha = a,
                        center = Offset(size.width * s.x, size.height * s.y)
                    )
                }
            }
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(160.dp).drawWithCache {
                    // Created once (not every frame).
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val glowR = size.maxDimension * 0.9f
                    val glow = Brush.radialGradient(listOf(FadeAccent.copy(alpha = 0.25f), Color.Transparent), c, glowR)
                    val rad = 70.dp.toPx()
                    val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    val arcTopLeft = Offset(c.x - rad, c.y - rad)
                    val arcSize = Size(rad * 2, rad * 2)
                    val lineW = 3.dp.toPx()

                    onDrawBehind {
                        // Soft glow behind the logo.
                        drawCircle(glow, radius = glowR, center = c, alpha = core.value)

                        // Frame: two arcs leave the top and meet at the bottom while fading in.
                        val rp = ring.value
                        if (rp > 0f) {
                            val a = (rp * 1.6f).coerceAtMost(1f)
                            drawArc(
                                FrameColor, startAngle = -90f, sweepAngle = 180f * rp, useCenter = false,
                                topLeft = arcTopLeft, size = arcSize, alpha = a, style = stroke
                            )
                            drawArc(
                                FrameColor, startAngle = -90f, sweepAngle = -180f * rp, useCenter = false,
                                topLeft = arcTopLeft, size = arcSize, alpha = a, style = stroke
                            )
                        }

                        // Wave lines, one after another.
                        for (i in 0 until 3) {
                            val f = waves[i].value
                            if (f > 0f) {
                                val half = waveWidths[i].dp.toPx() * f / 2f
                                val y = c.y + waveOffsets[i].dp.toPx()
                                drawLine(
                                    FrameColor, Offset(c.x - half, y), Offset(c.x + half, y),
                                    strokeWidth = lineW, cap = StrokeCap.Round, alpha = f * 0.9f
                                )
                            }
                        }

                        // Twinkling four-point sparkles.
                        val sp = spark.value
                        if (sp > 0f) {
                            sparkles.forEach { s ->
                                val t = 0.3f + 0.7f * (sin(twinkle * 2f + s.offset) + 1f) / 2f
                                drawSparkle(
                                    Offset(c.x + s.dx.dp.toPx(), c.y + s.dy.dp.toPx()),
                                    s.size.dp.toPx() * t * sp, alpha = t * sp
                                )
                            }
                        }
                    }
                },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painterResource(R.drawable.fade_logo), null,
                    Modifier.size(150.dp).graphicsLayer {
                        alpha = core.value
                        val s = 0.9f + 0.1f * core.value
                        scaleX = s; scaleY = s
                    }
                )
            }

            // The title starts closer to the logo and slides down as the frame opens up (transform only, no re-layout).
            Text(
                "FADE CLIENT", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = title.value
                    translationY = -(1f - grow.value) * 40.dp.toPx()
                    val s = 0.94f + 0.06f * title.value
                    scaleX = s; scaleY = s
                }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Minecraft Bedrock launcher", color = FadeDim, fontSize = 13.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = sub.value
                    translationY = (1f - sub.value) * 10f
                }
            )
        }
    }
}

/** Draws the cached unit star scaled to [r] pixels (no allocations per frame). */
private fun DrawScope.drawSparkle(center: Offset, r: Float, alpha: Float) {
    if (r <= 0.5f) return
    withTransform({
        translate(center.x, center.y)
        scale(r, r, Offset.Zero)
    }) {
        drawPath(SparkleUnit, Color.White, alpha = alpha.coerceIn(0f, 1f))
    }
}
