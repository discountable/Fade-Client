package com.fade.client.core.boost

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.ZipInputStream

/**
 * Installs and activates "Octane 3 FPS" (a low-resolution texture pack, bundled as an asset) so the game
 * has far less texture memory to push around. Nothing is changed in the user's other packs.
 */
object PackInstaller {
    private const val ASSET = "fpsboost/octane3_fps.mcpack"
    private const val FOLDER = "Octane3FPS"
    private const val DONE_MARK = "resource_packs/$FOLDER/.fade_ok"
    private const val GLOBAL = "minecraftpe/global_resource_packs.json"

    class Info(val uuid: String, val version: List<Int>)

    /** Reads the pack's id and version out of the bundled manifest. */
    fun info(ctx: Context): Info? = runCatching {
        ZipInputStream(ctx.assets.open(ASSET).buffered()).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                if (e.name.replace('\\', '/') == "manifest.json") {
                    val header = JSONObject(zin.readBytes().toString(Charsets.UTF_8)).getJSONObject("header")
                    val v = header.getJSONArray("version")
                    return@use Info(header.getString("uuid"), (0 until v.length()).map { v.getInt(it) })
                }
                e = zin.nextEntry
            }
            null
        }
    }.getOrNull()

    /** Extracts the pack into `resource_packs/Octane3FPS` unless it is already there. */
    fun install(ctx: Context, dir: McDir): Boolean = runCatching {
        if (dir.exists(DONE_MARK)) return true
        dir.deleteTree("resource_packs/$FOLDER")
        ZipInputStream(ctx.assets.open(ASSET).buffered()).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                val name = e.name.replace('\\', '/')
                if (!e.isDirectory && !name.contains("..") && !name.endsWith("Thumbs.db", ignoreCase = true)) {
                    dir.openWriter("resource_packs/$FOLDER/$name")?.use { out -> zin.copyTo(out) }
                }
                zin.closeEntry()
                e = zin.nextEntry
            }
        }
        dir.writeText(DONE_MARK, "1")
    }.getOrDefault(false)

    /** Adds or removes the pack in the list of packs the game turns on at start-up. */
    fun setActive(dir: McDir, info: Info, active: Boolean): Boolean = runCatching {
        val old = runCatching { JSONArray(dir.readText(GLOBAL) ?: "[]") }.getOrDefault(JSONArray())
        val out = JSONArray()
        if (active) out.put(JSONObject().put("pack_id", info.uuid).put("version", JSONArray(info.version)))
        for (i in 0 until old.length()) {
            val o = old.optJSONObject(i) ?: continue
            if (o.optString("pack_id").equals(info.uuid, ignoreCase = true)) continue
            out.put(o)
        }
        dir.writeText(GLOBAL, out.toString())
    }.getOrDefault(false)
}
