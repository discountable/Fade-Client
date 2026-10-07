package com.fade.client.core.boost

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.fade.client.core.content.ContentAccess
import com.fade.client.core.content.ContentRepo
import kotlinx.coroutines.runBlocking
import java.io.File

/** What the FPS Boost module asks for (a snapshot of its settings). */
data class BoostConfig(
    val options: OptionsPlan,
    val lowResPack: Boolean,
    val alsoInstalledGame: Boolean,
    val rootTweaks: Boolean,
    val killApps: Boolean,
    val ignoreThermal: Boolean
)

/**
 * Does the heavy, one-off part of FPS Boost *before* the game starts: options.txt, the texture pack and
 * the root tweaks. Everything here blocks, so call it from a background thread.
 */
object BoostEngine {
    private const val TAG = "FadeBoostEngine"
    private const val PREFS = "fade_fps_boost"
    private val main = Handler(Looper.getMainLooper())

    private class Target(val id: String, val dir: McDir)

    /** The folders the game reads from: Fade's own (where the in-app game lives) and, optionally, the installed Minecraft's. */
    private fun targets(ctx: Context, includeInstalled: Boolean): List<Target> {
        val out = mutableListOf<Target>()
        ctx.getExternalFilesDir(null)?.let { out += Target("local", LocalDir(File(it, "games/com.mojang"))) }
        if (includeInstalled) runCatching {
            ContentAccess.init(ctx)
            ContentAccess.mojang(ctx)?.let { root ->
                val saf = SafDir(ctx, root)
                // Only when the picked folder really is a com.mojang folder.
                if (saf.exists("minecraftpe") || saf.exists("resource_packs") || saf.exists("minecraftWorlds")) out += Target("saf", saf)
            }
        }
        return out
    }

    fun prepare(ctx: Context, cfg: BoostConfig) {
        val app = ctx.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        // 1. Root: CPU/GPU governors, graphics props, game mode ...
        if (cfg.rootTweaks && RootTweaks.hasRoot()) RootTweaks.apply(app, cfg.killApps, cfg.ignoreThermal)

        val packInfo = if (cfg.lowResPack) PackInstaller.info(app) else null
        for (t in targets(app, cfg.alsoInstalledGame)) {
            // 2. options.txt: lowest graphics, V-Sync off (original values are saved for later).
            runCatching { tweakOptions(app, t, cfg.options, prefs) }.onFailure { Log.w(TAG, "options (${t.id}): ${it.message}") }
            // 3. Texture pack.
            if (packInfo != null) runCatching {
                if (!t.dir.exists("resource_packs/Octane3FPS/.fade_ok")) toast(app, "FPS Boost: installing the light texture pack (first time only)…")
                if (PackInstaller.install(app, t.dir)) PackInstaller.setActive(t.dir, packInfo, true)
            }.onFailure { Log.w(TAG, "pack (${t.id}): ${it.message}") }
        }
    }

    private fun tweakOptions(app: Context, t: Target, plan: OptionsPlan, prefs: android.content.SharedPreferences) {
        val path = "minecraftpe/options.txt"
        val entries = if (t.id == "saf") runBlocking { ContentRepo.options(app) }?.toMutableList()
                      else OptionsTweaker.parse(t.dir.readText(path))
        val list = entries ?: OptionsTweaker.parse(null)
        val changed = OptionsTweaker.apply(list, plan)
        if (changed.isEmpty()) return
        // Keep the *first* original value of each key, so launching twice never saves the lowered ones.
        val key = "backup_${t.id}"
        val old = OptionsTweaker.backupFromJson(prefs.getString(key, null))
        val merged = LinkedHashMap(old)
        changed.forEach { (k, v) -> merged.putIfAbsent(k, v) }
        prefs.edit().putString(key, OptionsTweaker.backupToJson(merged)).apply()

        if (t.id == "saf") runBlocking { ContentRepo.saveOptions(app, list) }
        else t.dir.writeText(path, OptionsTweaker.serialize(list))
    }

    /** Switched off: put the options back, deactivate the pack, undo the root tweaks. Blocking. */
    fun restore(ctx: Context) {
        val app = ctx.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        runCatching { RootTweaks.revert(app) }
        val packInfo = PackInstaller.info(app)
        for (t in targets(app, includeInstalled = true)) {
            runCatching {
                val backup = OptionsTweaker.backupFromJson(prefs.getString("backup_${t.id}", null))
                if (backup.isNotEmpty()) {
                    val path = "minecraftpe/options.txt"
                    val list = if (t.id == "saf") runBlocking { ContentRepo.options(app) }?.toMutableList() ?: mutableListOf()
                               else OptionsTweaker.parse(t.dir.readText(path))
                    OptionsTweaker.restore(list, backup)
                    if (t.id == "saf") runBlocking { ContentRepo.saveOptions(app, list) }
                    else t.dir.writeText(path, OptionsTweaker.serialize(list))
                    prefs.edit().remove("backup_${t.id}").apply()
                }
            }.onFailure { Log.w(TAG, "restore options (${t.id}): ${it.message}") }
            if (packInfo != null) runCatching { PackInstaller.setActive(t.dir, packInfo, false) }
        }
    }

    private fun toast(ctx: Context, msg: String) = main.post { Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show() }
}
