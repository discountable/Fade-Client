package com.fade.client.core.instances

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import com.fade.client.core.minecraft.Edition
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A quick-launch profile: an edition and, optionally, a server to join on start. */
class Instance(
    val id: String,
    val name: String,
    val edition: Edition,
    val host: String? = null,
    val port: Int = 19132,
    val lastPlayed: Long = 0L
)

object InstanceStore {
    private var sp: SharedPreferences? = null
    val items = mutableStateListOf<Instance>()

    fun init(ctx: Context) {
        if (sp != null) return
        sp = ctx.getSharedPreferences("fade_instances", Context.MODE_PRIVATE)
        val raw = sp?.getString("instances", null)
        if (raw != null) {
            try {
                val a = JSONArray(raw)
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    items += Instance(
                        o.getString("id"), o.getString("name"),
                        Edition.values().firstOrNull { it.name == o.optString("edition") } ?: Edition.Release,
                        if (o.isNull("host")) null else o.optString("host").ifEmpty { null },
                        o.optInt("port", 19132), o.optLong("last", 0L)
                    )
                }
            } catch (_: Exception) {
            }
        }
        if (items.isEmpty()) {
            items += Instance(UUID.randomUUID().toString(), "Default", Edition.Release)
            save()
        }
    }

    private fun save() {
        val a = JSONArray()
        items.forEach {
            a.put(
                JSONObject().put("id", it.id).put("name", it.name).put("edition", it.edition.name)
                    .put("host", it.host ?: JSONObject.NULL).put("port", it.port).put("last", it.lastPlayed)
            )
        }
        sp?.edit()?.putString("instances", a.toString())?.apply()
    }

    fun add(name: String, edition: Edition, host: String?, port: Int) {
        items += Instance(UUID.randomUUID().toString(), name.trim(), edition, host?.trim()?.ifEmpty { null }, port)
        save()
    }

    fun remove(i: Instance) {
        items.remove(i)
        save()
    }

    fun touch(id: String) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx < 0) return
        val o = items[idx]
        items[idx] = Instance(o.id, o.name, o.edition, o.host, o.port, System.currentTimeMillis())
        save()
    }
}
