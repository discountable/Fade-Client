package com.fade.client.core.boost

import org.json.JSONObject

/** What FPS Boost wants in options.txt. */
data class OptionsPlan(
    val minGraphics: Boolean,
    val viewDistance: Int,
    val vsyncOff: Boolean
)

/**
 * Edits Minecraft's options.txt (`key:value` per line). Only keys the file already has are touched,
 * except `gfx_vsync`, which is always written. The original value of every changed key is returned so
 * it can be put back when the module is switched off.
 */
object OptionsTweaker {
    /** Visual extras: 0 = off. */
    private val OFF_KEYS = listOf(
        "gfx_fancygraphics", "gfx_transparentleaves", "gfx_smoothlighting", "gfx_fancyskies",
        "gfx_texel_aa", "gfx_viewbobbing", "gfx_raytracing"
    )

    fun parse(raw: String?): MutableList<Pair<String, String>> =
        raw?.lines()?.filter { it.contains(':') }
            ?.map { it.substringBefore(':') to it.substringAfter(':') }
            ?.toMutableList() ?: mutableListOf()

    fun serialize(entries: List<Pair<String, String>>) =
        entries.joinToString("\n") { "${it.first}:${it.second}" } + "\n"

    /** Applies [plan]. Returns `key -> original value` (null = the key did not exist) for what changed. */
    fun apply(entries: MutableList<Pair<String, String>>, plan: OptionsPlan): Map<String, String?> {
        val changed = LinkedHashMap<String, String?>()

        fun set(key: String, value: String, addIfMissing: Boolean = false) {
            val i = entries.indexOfFirst { it.first == key }
            if (i < 0) {
                if (addIfMissing) { entries += key to value; changed.putIfAbsent(key, null) }
            } else if (entries[i].second.trim() != value) {
                changed.putIfAbsent(key, entries[i].second)
                entries[i] = key to value
            }
        }
        fun current(key: String) = entries.firstOrNull { it.first == key }?.second?.trim()

        if (plan.vsyncOff) set("gfx_vsync", "0", addIfMissing = true)

        if (plan.minGraphics) {
            OFF_KEYS.forEach { set(it, "0") }
            current("gfx_viewdistance")?.toIntOrNull()?.let { if (it > plan.viewDistance) set("gfx_viewdistance", plan.viewDistance.toString()) }
            current("gfx_msaa")?.toIntOrNull()?.let { if (it > 1) set("gfx_msaa", "1") }
            // If the game keeps a frame cap in options.txt, lift it (0 already means "no cap").
            current("gfx_max_framerate")?.toIntOrNull()?.let { if (it in 1..239) set("gfx_max_framerate", "240") }
        }
        return changed
    }

    /** Puts back the values saved by [apply]. */
    fun restore(entries: MutableList<Pair<String, String>>, backup: Map<String, String?>) {
        backup.forEach { (key, old) ->
            val i = entries.indexOfFirst { it.first == key }
            when {
                old == null -> if (i >= 0) entries.removeAt(i)
                i >= 0 -> entries[i] = key to old
                else -> entries += key to old
            }
        }
    }

    // ---- backup <-> JSON (kept in SharedPreferences) ----------------------------------------

    fun backupToJson(b: Map<String, String?>): String =
        JSONObject().also { o -> b.forEach { (k, v) -> o.put(k, v ?: JSONObject.NULL) } }.toString()

    fun backupFromJson(raw: String?): Map<String, String?> {
        if (raw.isNullOrEmpty()) return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            o.keys().asSequence().associateWith { k -> if (o.isNull(k)) null else o.getString(k) }
        }.getOrDefault(emptyMap())
    }
}
