package com.fade.client.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.data.Skin
import com.fade.client.data.SkinRepository
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*

@Composable
fun SkinsScreen(vm: SessionViewModel) {
    var name by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenHeader("Skins", "The head shown next to your name")

        // Current skin
        FadeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkinHead(vm.skin, 64.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(Skin.label(vm.skin), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(if (vm.skin == Skin.DEFAULT) "Default skin" else "Current skin", color = FadeDim, fontSize = 13.sp)
                }
            }
        }

        SectionLabel("Choose", Modifier.padding(top = 8.dp))
        FadeGroup {
            SkinOption("steve", "Default", vm)
            FadeGroupDivider()
            SkinOption("alex", "Classic", vm)
            if (Skin.isPlayer(vm.skin)) { FadeGroupDivider(); SkinOption(vm.skin, "Player skin", vm) }
        }

        SectionLabel("Use a player's skin", Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            FadeField(name, { name = it.trim().take(16) }, "Minecraft username", Modifier.weight(1f))
            FadeButton("Apply", { vm.chooseSkin(Skin.player(name)); name = "" }, enabled = SkinRepository.isValidName(name))
        }
        Text(
            "Loads the head of a Java Edition player. If the name doesn't exist or you're offline, Steve is shown.",
            color = FadeMuted, fontSize = 12.sp
        )
    }
}

@Composable
private fun SkinOption(skin: String, subtitle: String, vm: SessionViewModel) {
    val selected = vm.skin == skin
    Row(
        Modifier.fillMaxWidth().clickable { vm.chooseSkin(skin) }.padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkinHead(skin, 36.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(Skin.label(skin), fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(subtitle, color = FadeDim, fontSize = 12.sp)
        }
        if (selected) Icon(Icons.Rounded.CheckCircle, "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
    }
}
