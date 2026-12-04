package com.fade.client.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fade.client.ui.components.CrashDialog
import com.fade.client.ui.components.Sidebar
import com.fade.client.ui.components.SplashScreen
import com.fade.client.ui.components.TopBar
import com.fade.client.ui.navigation.Section
import com.fade.client.ui.navigation.Tab
import com.fade.client.ui.screens.*
import com.fade.client.ui.theme.FadeBg
import com.fade.client.ui.theme.FadeBorder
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
    var tab by rememberSaveable { mutableStateOf(Tab.Overview) }
    // Each section reopens on the page it was left on.
    val lastTab = remember { mutableStateMapOf<Section, Tab>() }
    // Narrow screens start with the sidebar folded into an icon rail.
    val narrow = LocalConfiguration.current.screenWidthDp < 720
    var collapsed by rememberSaveable { mutableStateOf(narrow) }

    fun open(t: Tab) { tab = t; lastTab[t.section] = t; vm.clearMessage() }

    // If the app crashed last time, offer the log once.
    var crash by remember { mutableStateOf(CrashReporter.pending(ctx)) }
    crash?.let { text ->
        CrashDialog(text, title = "Fade crashed last time", onClose = { CrashReporter.clear(ctx); crash = null })
    }

    Column(Modifier.fillMaxSize().background(FadeBg).windowInsetsPadding(WindowInsets.systemBars)) {
        TopBar(section = tab.section, online = vm.onlineCount) { s ->
            if (s != tab.section) open(lastTab[s] ?: s.tabs.first())
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Sidebar(
                section = tab.section, selected = tab, collapsed = collapsed,
                username = vm.username, skin = vm.skin,
                onToggle = { collapsed = !collapsed },
                onSelect = ::open,
                onAccount = { open(Tab.Account) }
            )
            Box(Modifier.fillMaxHeight().padding(vertical = 8.dp).width(1.dp).background(FadeBorder))
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                label = "page"
            ) { page ->
                Box(Modifier.fillMaxSize().padding(start = 28.dp, end = 24.dp, top = 12.dp, bottom = 12.dp)) {
                    when (page) {
                        Tab.Overview -> HomeScreen(vm, onOpen = ::open)
                        Tab.Account -> FriendsScreen(vm)
                        Tab.Skins -> SkinsScreen(vm)
                        Tab.UpdateLog -> NewsScreen()
                        Tab.Modules -> ModulesScreen()
                        Tab.Instances -> InstancesScreen()
                        Tab.Content -> ContentScreen()
                        Tab.Servers -> ServersScreen()
                        Tab.Explore -> ExploreScreen()
                        Tab.General -> SettingsScreen(vm)
                    }
                }
            }
        }
    }
}
