package com.fade.client.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class Tab(val label: String, val icon: ImageVector) {
    Home("Inicio", Icons.Rounded.RocketLaunch),
    Friends("Amigos", Icons.Rounded.People),
    Modules("Módulos", Icons.Rounded.Extension),
    Settings("Ajustes", Icons.Rounded.Settings)
}
