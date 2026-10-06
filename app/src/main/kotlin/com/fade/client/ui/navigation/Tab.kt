package com.fade.client.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class Tab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.RocketLaunch),
    Instances("Instances", Icons.Rounded.Layers),
    Content("Content", Icons.Rounded.Folder),
    Servers("Servers", Icons.Rounded.Dns),
    Explore("Explore", Icons.Rounded.Explore),
    News("News", Icons.Rounded.Newspaper),
    Friends("Friends", Icons.Rounded.People),
    Modules("Modules", Icons.Rounded.Extension),
    Skins("Skins", Icons.Rounded.Face),
    Settings("Settings", Icons.Rounded.Settings)
}
