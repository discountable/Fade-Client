package com.fade.client.data

import android.content.Context
import org.json.JSONObject

/** News and changelog bundled in assets/launcher (same JSON shape the Levi launcher used). */
object NewsFeed {
    class ChangelogSection(val title: String, val items: List<Pair<String, String?>>)
    class Changelog(val headline: String, val summary: String, val sections: List<ChangelogSection>)

    private fun readAsset(ctx: Context, path: String): String? = try {
        ctx.assets.open(path).bufferedReader().use { it.readText() }
    } catch (_: Exception) {
        null
    }

    fun items(ctx: Context): List<NewsItem> {
        val raw = readAsset(ctx, "launcher/news.json") ?: return emptyList()
        return try {
            val arr = JSONObject(raw).optJSONArray("items") ?: return emptyList()
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                NewsItem(
                    title = o.optString("title"),
                    body = o.optString("summary"),
                    id = o.optString("id"),
                    date = o.optString("publishedAt").take(10),
                    category = o.optString("category"),
                    url = if (o.isNull("url")) null else o.optString("url").ifEmpty { null },
                    important = o.optBoolean("important")
                )
            }.sortedByDescending { it.date }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun changelog(ctx: Context): Changelog? {
        val raw = readAsset(ctx, "launcher/changelog.json") ?: return null
        return try {
            val o = JSONObject(raw)
            val secs = o.optJSONArray("sections")
            val sections = (0 until (secs?.length() ?: 0)).map { i ->
                val s = secs!!.getJSONObject(i)
                val arr = s.optJSONArray("items")
                ChangelogSection(
                    s.optString("title"),
                    (0 until (arr?.length() ?: 0)).map { j ->
                        val it = arr!!.getJSONObject(j)
                        it.optString("text") to (if (it.isNull("url")) null else it.optString("url").ifEmpty { null })
                    }
                )
            }
            Changelog(o.optString("headline"), o.optString("summary"), sections)
        } catch (_: Exception) {
            null
        }
    }
}
