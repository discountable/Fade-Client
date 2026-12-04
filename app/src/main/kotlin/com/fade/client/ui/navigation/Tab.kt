package com.fade.client.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector

/** Top-level sections: the icon group in the middle of the top bar. Each one has its own sidebar. */
enum class Section(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Outlined.Home),
    Client("Client", Icons.Outlined.Code),
    Online("Online", Icons.Outlined.Language),
    Settings("Settings", Icons.Outlined.Settings);

    val tabs: List<Tab> get() = Tab.values().filter { it.section == this }
}

/** Pages listed in the sidebar of their [section]. */
enum class Tab(val label: String, val icon: ImageVector, val section: Section) {
    Overview("Overview", Icons.Outlined.GridView, Section.Home),
    Account("Account", Icons.Outlined.Person, Section.Home),
    Skins("Skins", Icons.Outlined.Face, Section.Home),
    UpdateLog("Update Log", Icons.Outlined.AutoAwesome, Section.Home),

    Modules("Modules", Icons.Outlined.Extension, Section.Client),
    Instances("Instances", Icons.Outlined.Layers, Section.Client),
    Content("Content", Icons.Outlined.Folder, Section.Client),

    Servers("Servers", Icons.Outlined.Dns, Section.Online),
    Explore("Explore", Icons.Outlined.Explore, Section.Online),

    General("General", Icons.Outlined.Tune, Section.Settings)
}
