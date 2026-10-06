package com.fade.client.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class Tab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.RocketLaunch),
    Friends("Friends", Icons.Rounded.People),
    Modules("Modules", Icons.Rounded.Extension),
    Settings("Settings", Icons.Rounded.Settings)
}

