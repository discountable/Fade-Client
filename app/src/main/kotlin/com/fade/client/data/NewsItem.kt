package com.fade.client.data

data class NewsItem(val title: String, val body: String)

object NewsRepository {
    /** De momento son datos de ejemplo; luego pueden venir de una API. */
    val latest = listOf(
        NewsItem("Fade Client 0.1", "Primer lanzador: menú e inicio de Minecraft Bedrock."),
        NewsItem("Próximamente", "Módulos y perfiles de configuración.")
    )
}
