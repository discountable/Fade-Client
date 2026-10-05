package com.fade.client.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

@Composable
fun HomeScreen(username: String?) {
    val ctx = LocalContext.current
    var edition by remember { mutableStateOf(Edition.Release) }
    val version = remember(edition) { MinecraftLauncher.installedVersion(ctx, edition) }

    // Reveal sequence: the logo slides in, then the launch button pops in.
    var showLogo by remember { mutableStateOf(false) }
    var showButton by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(250)
        showLogo = true
        delay(250)
        showButton = true
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (username != null) "Welcome back, $username" else "Welcome to Fade Client",
            color = FadeDim, fontSize = 15.sp
        )

        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(FadeHeroTop, FadeBg))),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showLogo,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 40.dp),
                enter = fadeIn(tween(600)) + slideInHorizontally(tween(600)) { -it / 2 }
            ) {
                Image(painterResource(R.drawable.fade_logo), null, Modifier.size(110.dp))
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showButton,
                enter = fadeIn(tween(300)) +
                    scaleIn(
                        initialScale = 0.7f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                    ) +
                    slideInVertically(tween(450)) { it / 3 }
            ) {
                Button(
                    onClick = { MinecraftLauncher.launch(ctx, edition) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FadeAccent, contentColor = FadeBg),
                    contentPadding = PaddingValues(horizontal = 56.dp, vertical = 14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (version != null) "Launch game" else "Install Minecraft",
                            fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (version != null) "${edition.label} $version with Fade Client"
                            else "${edition.label} not found",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        Text("News", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NewsRepository.latest.forEach { NewsCard(it, Modifier.weight(1f)) }
        }
    }
}
