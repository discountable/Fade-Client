package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.data.Skin
import com.fade.client.data.SkinRepository
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.components.SkinHead
import com.fade.client.ui.theme.*

@Composable
fun SkinsScreen(vm: SessionViewModel) {
    var name by remember { mutableStateOf("") }
    val panel = RoundedCornerShape(20.dp)

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Preview of the current skin
        Column(
            Modifier.width(200.dp).fillMaxHeight().clip(panel).background(FadePanel).padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SkinHead(vm.skin, 104.dp)
            Spacer(Modifier.height(14.dp))
            Text(Skin.label(vm.skin), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(if (vm.skin == Skin.DEFAULT) "Default skin" else "Current skin", color = FadeDim, fontSize = 12.sp)
        }

        // Choices
        Column(
            Modifier.weight(1f).fillMaxHeight().clip(panel).background(FadePanel)
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Skins", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Choose the head shown next to your name.", color = FadeDim, fontSize = 13.sp)

            SkinOption("steve", "Default", vm)
            SkinOption("alex", "Classic", vm)
            if (Skin.isPlayer(vm.skin)) SkinOption(vm.skin, "Player skin", vm)

            Text("Use a player's skin", fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                color = Color.White, modifier = Modifier.padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    name, { name = it.trim().take(16) }, label = { Text("Minecraft username") },
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { vm.chooseSkin(Skin.player(name)); name = "" },
                    enabled = SkinRepository.isValidName(name),
                    colors = ButtonDefaults.buttonColors(containerColor = FadeAccent, contentColor = FadeBg)
                ) { Text("Apply") }
            }
            Text(
                "Loads the head of a Java Edition player. If the name doesn't exist or you're offline, Steve is shown.",
                color = FadeDim, fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SkinOption(skin: String, subtitle: String, vm: SessionViewModel) {
    val selected = vm.skin == skin
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(FadePanel2)
            .border(1.dp, if (selected) FadeAccent else Color.Transparent, shape)
            .clickable { vm.chooseSkin(skin) }.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkinHead(skin, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(Skin.label(skin), fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(subtitle, color = FadeDim, fontSize = 12.sp)
        }
        if (selected) Icon(Icons.Rounded.CheckCircle, "Selected", tint = FadeAccent)
    }
}
