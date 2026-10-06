package com.fade.client.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * A skin is stored as a string: "steve", "alex" (built in, drawn offline)
 * or "@PlayerName" (head loaded from that Minecraft player's skin).
 */
object Skin {
    const val DEFAULT = "steve"
    fun isPlayer(skin: String) = skin.startsWith("@")
    fun player(name: String) = "@$name"
    fun label(skin: String) = when (skin) {
        "steve" -> "Steve"
        "alex" -> "Alex"
        else -> skin.removePrefix("@")
    }
}

/** Remembers the chosen skin on the device. Default: Steve. */
class SkinStore(ctx: Context) {
    private val sp = ctx.getSharedPreferences("fade_skin", Context.MODE_PRIVATE)
    var skin: String
        get() = sp.getString("skin", Skin.DEFAULT) ?: Skin.DEFAULT
        set(v) { sp.edit().putString("skin", v).apply() }
}

/** Downloads (and caches) just the head of a player's skin. */
object SkinRepository {
    private val nameRe = Regex("^[A-Za-z0-9_]{1,16}$")
    private val memory = ConcurrentHashMap<String, ImageBitmap>()

    fun isValidName(n: String) = nameRe.matches(n)

    suspend fun head(ctx: Context, player: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (!isValidName(player)) return@withContext null
        val key = player.lowercase()
        memory[key]?.let { return@withContext it }

        val file = File(File(ctx.cacheDir, "skins").apply { mkdirs() }, "$key.png")
        val bytes = try { download(key) } catch (_: Exception) { null }
        if (bytes != null) try { file.writeBytes(bytes) } catch (_: Exception) {}

        val data = bytes ?: file.takeIf { it.exists() }?.readBytes()
        val bmp = data?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()
        if (bmp != null) memory[key] = bmp
        bmp
    }

    private fun download(name: String): ByteArray? {
        val conn = URL("https://minotar.net/avatar/$name/64.png").openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
        } finally {
            conn.disconnect()
        }
    }
}
