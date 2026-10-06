package com.fade.client.data

data class NewsItem(
    val title: String,
    val body: String,
    val id: String = "",
    val date: String = "",
    val category: String = "",
    val url: String? = null,
    val important: Boolean = false
)

object NewsRepository {
    /** Fallback used when the news asset can't be read. */
    val latest = listOf(
        NewsItem("Fade Client 0.2", "Instances, content, servers and more."),
        NewsItem("Coming soon", "The Fade loader for in-game modules.")
    )
}
