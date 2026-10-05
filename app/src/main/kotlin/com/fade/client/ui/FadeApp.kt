package com.fade.client.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fade.client.ui.components.Sidebar
import com.fade.client.ui.components.SplashScreen
import com.fade.client.ui.components.TopBar
import com.fade.client.ui.navigation.Tab
import com.fade.client.ui.screens.*
import com.fade.client.ui.theme.FadeBg

@Composable
fun FadeApp(vm: SessionViewModel = viewModel()) {
    // The intro plays once per app start, then fades into the launcher.
    var splashDone by rememberSaveable { mutableStateOf(false) }
    Crossfade(targetState = splashDone, animationSpec = tween(400), label = "splash") { done ->
        if (done) AppContent(vm) else SplashScreen { splashDone = true }
    }
}

@Composable
private fun AppContent(vm: SessionViewModel) {
    var tab by remember { mutableStateOf(Tab.Home) }
    Row(Modifier.fillMaxSize().background(FadeBg).windowInsetsPadding(WindowInsets.systemBars)) {
        Sidebar(tab) { tab = it; vm.clearMessage() }
        Column(Modifier.weight(1f).fillMaxHeight().padding(end = 16.dp, top = 12.dp, bottom = 12.dp)) {
            TopBar(vm.onlineCount, vm.username) { tab = Tab.Friends }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    Tab.Home -> HomeScreen(vm.username)
                    Tab.Friends -> FriendsScreen(vm)
                    Tab.Modules -> ModulesScreen()
                    Tab.Settings -> SettingsScreen(vm)
                }
            }
        }
    }
}
