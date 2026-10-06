package com.fade.client.core.catalog

import android.content.Context
import org.json.JSONObject

class CatalogMod(
    val id: String, val name: String, val description: String,
    val author: String, val version: String, val url: String?
)

/** Local mod catalog bundled in assets/launcher/mod_catalog.json. */
object ModCatalog {
    fun load(ctx: Context): List<CatalogMod> = try {
        val raw = ctx.assets.open("launcher/mod_catalog.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).optJSONArray("mods")
        (0 until (arr?.length() ?: 0)).map { i ->
            val o = arr!!.getJSONObject(i)
            CatalogMod(
                o.optString("id"), o.optString("name"), o.optString("description"),
                o.optString("author"), o.optString("version"),
                if (o.isNull("url")) null else o.optString("url").ifEmpty { null }
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
