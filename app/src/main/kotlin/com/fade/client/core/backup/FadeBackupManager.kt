package com.fade.client.core.backup

import android.content.Context
import com.fade.client.data.AppSettings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.util.zip.ZipInputStream
import com.fade.client.modules.manager.ModuleManager

/**
 * Lightweight profile backup inspired by Flarial's recovered migration/backup subsystem.
 * It intentionally backs up Fade state, not private Minecraft account credentials.
 */
object FadeBackupManager {
    private fun dir(ctx: Context) = File(ctx.filesDir, "backups").apply { mkdirs() }

    fun createProfileBackup(ctx: Context): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val out = File(dir(ctx), "fade_profile_$stamp.zip")
        val state = JSONObject()
            .put("schema", 1)
            .put("client", "Fade")
            .put("version", "0.3-enhanced")
            .put("bubbleEnabled", AppSettings.bubbleEnabled)
        val modules = JSONArray()
        ModuleManager.modules.forEach { m ->
            val item = JSONObject().put("id", m.id).put("enabled", m.enabled)
            val settings = JSONObject()
            m.settings.forEach { s -> settings.put(s.key, s.serialize()) }
            item.put("settings", settings)
            modules.put(item)
        }
        state.put("modules", modules)

        ZipOutputStream(out.outputStream().buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("fade_profile.json"))
            zip.write(state.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("README.txt"))
            zip.write("Fade profile backup. No Minecraft account tokens are included.\n".toByteArray())
            zip.closeEntry()
        }
        return out
    }

    fun latestBackup(ctx: Context): File? =
        dir(ctx).listFiles()?.filter { it.extension == "zip" }?.maxByOrNull { it.lastModified() }

    fun restoreProfile(ctx: Context, file: File): Boolean {
        return try {
            var json: String? = null
            ZipInputStream(file.inputStream().buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.name == "fade_profile.json") {
                        json = zip.readBytes().toString(Charsets.UTF_8)
                        break
                    }
                }
            }
            val root = JSONObject(json ?: return false)
            if (root.optString("client") != "Fade") return false
            val states = mutableMapOf<String, Pair<Boolean, Map<String, String>>>()
            val modules = root.optJSONArray("modules") ?: JSONArray()
            for (i in 0 until modules.length()) {
                val item = modules.getJSONObject(i)
                val settingsObj = item.optJSONObject("settings") ?: JSONObject()
                val settings = mutableMapOf<String, String>()
                settingsObj.keys().forEach { k -> settings[k] = settingsObj.optString(k) }
                states[item.getString("id")] = item.optBoolean("enabled") to settings
            }
            ModuleManager.applyProfile(states)
            if (root.has("bubbleEnabled")) AppSettings.saveBubbleEnabled(root.optBoolean("bubbleEnabled"))
            true
        } catch (_: Exception) { false }
    }
}
