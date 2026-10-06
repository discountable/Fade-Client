package com.fade.client.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.R
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeBg
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Intro shown when the launcher starts: the logo pops in over a soft glow, then the name fades in. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val logoScale = remember { Animatable(0.55f) }
    val logoAlpha = remember { Animatable(0f) }
    val glow = remember { Animatable(0f) }
    val nameAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { logoAlpha.animateTo(1f, tween(450)) }
            launch { glow.animateTo(1f, tween(900)) }
            launch {
                logoScale.animateTo(
                    1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                )
            }
        }
        nameAlpha.animateTo(1f, tween(350))
        delay(450)
        onFinished()
    }

    Box(Modifier.fillMaxSize().background(FadeBg), contentAlignment = Alignment.Center) {
        // Glow behind the logo
        Box(
            Modifier.size(260.dp)
                .graphicsLayer {
                    scaleX = 0.6f + 0.5f * glow.value
                    scaleY = 0.6f + 0.5f * glow.value
                    alpha = glow.value
                }
                .background(Brush.radialGradient(listOf(FadeAccent.copy(alpha = 0.22f), Color.Transparent)), CircleShape)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.fade_logo), null,
                Modifier.size(120.dp).graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = logoAlpha.value
                }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Fade Client", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = FadeAccent,
                modifier = Modifier.graphicsLayer { alpha = nameAlpha.value }
            )
        }
    }
}
