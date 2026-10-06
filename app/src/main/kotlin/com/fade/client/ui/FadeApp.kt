package com.fade.client.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fade.client.ui.components.CrashDialog
import com.fade.client.ui.components.Sidebar
import com.fade.client.ui.components.SplashScreen
import com.fade.client.ui.components.TopBar
import com.fade.client.ui.navigation.Tab
import com.fade.client.ui.screens.*
import com.fade.client.ui.theme.FadeBg
import com.fade.client.utils.CrashReporter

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
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(Tab.Home) }
    // If the app crashed last time, offer the log once.
    var crash by remember { mutableStateOf(CrashReporter.pending(ctx)) }
    crash?.let { text ->
        CrashDialog(text, title = "Fade crashed last time", onClose = { CrashReporter.clear(ctx); crash = null })
    }
    Row(Modifier.fillMaxSize().background(FadeBg).windowInsetsPadding(WindowInsets.systemBars)) {
        Sidebar(tab) { tab = it; vm.clearMessage() }
        Column(Modifier.weight(1f).fillMaxHeight().padding(end = 16.dp, top = 12.dp, bottom = 12.dp)) {
            TopBar(
                online = vm.onlineCount, username = vm.username, skin = vm.skin,
                onAccountClick = { tab = Tab.Friends }, onSkinClick = { tab = Tab.Skins }
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    Tab.Home -> HomeScreen(vm.username)
                    Tab.Instances -> InstancesScreen()
                    Tab.Content -> ContentScreen()
                    Tab.Servers -> ServersScreen()
                    Tab.Explore -> ExploreScreen()
                    Tab.News -> NewsScreen()
                    Tab.Friends -> FriendsScreen(vm)
                    Tab.Modules -> ModulesScreen()
                    Tab.Skins -> SkinsScreen(vm)
                    Tab.Settings -> SettingsScreen(vm)
                }
            }
        }
    }
}
