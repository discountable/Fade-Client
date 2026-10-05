package com.fade.client.ui.screens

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

@Composable
fun HomeScreen(username: String?) {
    val ctx = LocalContext.current
    var edition by remember { mutableStateOf(Edition.Release) }
    val version = remember(edition) { MinecraftLauncher.installedVersion(ctx, edition) }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (username != null) "Bienvenido de vuelta, $username" else "Bienvenido a Fade Client", color = FadeDim, fontSize = 15.sp)

        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(FadeHeroTop, FadeBg))),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painterResource(R.drawable.fade_logo), null,
                Modifier.align(Alignment.CenterStart).padding(start = 40.dp).size(110.dp)
            )
            Button(
                onClick = { MinecraftLauncher.launch(ctx, edition) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FadeAccent, contentColor = FadeBg),
                contentPadding = PaddingValues(horizontal = 56.dp, vertical = 14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (version != null) "Iniciar juego" else "Instalar Minecraft",
                        fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (version != null) "${edition.label} $version con Fade Client"
                        else "No se encontró ${edition.label}",
                        fontSize = 12.sp
                    )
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

        Text("Novedades", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NewsRepository.latest.forEach { NewsCard(it, Modifier.weight(1f)) }
        }
    }
}
