package com.fade.client.core.game

import android.content.Context
import com.fade.client.modules.manager.ModuleManager
import org.json.JSONArray
import org.json.JSONObject

/** Named snapshots of "which mods are on + their settings", kept on the device. */
class GameProfiles(ctx: Context) {
    class Profile(val name: String, val modules: JSONArray) {
        val enabledCount: Int get() = (0 until modules.length()).count { modules.getJSONObject(it).optBoolean("enabled") }
    }

    private val sp = ctx.applicationContext.getSharedPreferences("fade_game_profiles", Context.MODE_PRIVATE)

    var active: String?
        get() = sp.getString("active", null)
        private set(v) { sp.edit().putString("active", v).apply() }

    fun all(): List<Profile> {
        val arr = runCatching { JSONArray(sp.getString("list", "[]")) }.getOrDefault(JSONArray())
        return List(arr.length()) { val o = arr.getJSONObject(it); Profile(o.getString("name"), o.getJSONArray("modules")) }
    }

    private fun write(list: List<Profile>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("name", it.name).put("modules", it.modules)) }
        sp.edit().putString("list", arr.toString()).apply()
    }

    /** Saves the current state under [name] (replaces a profile with the same name). */
    fun saveCurrent(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        val mods = JSONArray()
        ModuleManager.modules.forEach { m ->
            val settings = JSONObject()
            m.settings.forEach { s -> settings.put(s.key, s.serialize()) }
            mods.put(JSONObject().put("id", m.id).put("enabled", m.enabled).put("settings", settings))
        }
        write(all().filter { it.name != n } + Profile(n, mods))
        active = n
    }

    fun delete(name: String) {
        write(all().filter { it.name != name })
        if (active == name) active = null
    }

    /** Applies a profile: settings first, then each mod is switched on/off (restarted if it stays on). */
    fun load(p: Profile) {
        for (i in 0 until p.modules.length()) {
            val o = p.modules.getJSONObject(i)
            val m = ModuleManager.modules.firstOrNull { it.id == o.getString("id") } ?: continue
            val saved = o.optJSONObject("settings") ?: JSONObject()
            m.settings.forEach { s ->
                if (saved.has(s.key)) { s.restore(saved.getString(s.key)); s.onChange?.invoke() }
            }
            val target = o.optBoolean("enabled")
            if (m.enabled && target) {
                ModuleManager.setEnabled(m, false, toast = false)
                ModuleManager.setEnabled(m, true, toast = false)
            } else {
                ModuleManager.setEnabled(m, target, toast = false)
            }
        }
        active = p.name
    }
}
