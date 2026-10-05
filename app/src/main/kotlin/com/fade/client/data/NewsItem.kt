package com.fade.client.data

data class NewsItem(val title: String, val body: String)

object NewsRepository {
    /** Sample data for now; can come from an API later. */
    val latest = listOf(
        NewsItem("Fade Client 0.1", "First launcher: menu and Minecraft Bedrock launch."),
        NewsItem("Coming soon", "Modules and settings profiles.")
    )
}
e configuración.")
    )
}
