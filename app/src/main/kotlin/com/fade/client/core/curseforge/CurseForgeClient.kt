package com.fade.client.core.curseforge

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class CfProject(
    val id: Int, val name: String, val summary: String,
    val author: String, val downloads: Long, val pageUrl: String?
)

class CfFile(val fileName: String, val downloadUrl: String)

/** Minimal CurseForge API client (no external libraries). Needs a free API key from console.curseforge.com. */
class CurseForgeClient(private val apiKey: String) {

    companion object {
        /** CurseForge game id for Minecraft Bedrock. Verify it if search returns nothing. */
        const val GAME_ID = 78022
        private const val BASE = "https://api.curseforge.com/v1"
    }

    class ApiException(message: String) : Exception(message)

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("x-api-key", apiKey)
        return c
    }

    private suspend fun getJson(url: String): JSONObject = withContext(Dispatchers.IO) {
        val c = open(url)
        try {
            val code = c.responseCode
            if (code == 403 || code == 401) throw ApiException("Invalid CurseForge API key")
            if (code !in 200..299) throw ApiException("CurseForge error ($code)")
            JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    suspend fun search(query: String): List<CfProject> {
        val url = "$BASE/mods/search?gameId=$GAME_ID&searchFilter=${Uri.encode(query)}" +
            "&sortField=2&sortOrder=desc&pageSize=20"
        val data = getJson(url).optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).map { i ->
            val o = data.getJSONObject(i)
            CfProject(
                id = o.optInt("id"),
                name = o.optString("name"),
                summary = o.optString("summary"),
                author = o.optJSONArray("authors")?.optJSONObject(0)?.optString("name").orEmpty(),
                downloads = o.optLong("downloadCount"),
                pageUrl = o.optJSONObject("links")?.optString("websiteUrl")?.ifEmpty { null }
            )
        }
    }

    /** Newest file of a project, or null when the author disabled third-party downloads. */
    suspend fun latestFile(projectId: Int): CfFile? {
        val data = getJson("$BASE/mods/$projectId/files?pageSize=1").optJSONArray("data") ?: return null
        val o = data.optJSONObject(0) ?: return null
        if (o.isNull("downloadUrl")) return null
        val url = o.optString("downloadUrl").ifEmpty { return null }
        return CfFile(o.optString("fileName").ifEmpty { "download.mcpack" }, url)
    }

    /** Downloads the file into the cache and returns a content:// URI Minecraft can read. */
    suspend fun download(ctx: Context, f: CfFile): Uri = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "downloads").apply { mkdirs() }
        val out = File(dir, f.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_"))
        val c = URL(f.downloadUrl).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 30_000
            if (c.responseCode !in 200..299) throw ApiException("Download failed (${c.responseCode})")
            c.inputStream.use { input -> out.outputStream().use { input.copyTo(it) } }
        } finally {
            c.disconnect()
        }
        FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", out)
    }
}
