package com.fade.client.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Small launcher-wide settings, observable by the UI. */
object AppSettings {
    private var sp: SharedPreferences? = null

    var curseForgeKey by mutableStateOf("")
        private set

    /** Show the floating module bubble when launching the game. */
    var bubbleEnabled by mutableStateOf(true)
        private set

    fun init(ctx: Context) {
        if (sp != null) return
        sp = ctx.getSharedPreferences("fade_settings", Context.MODE_PRIVATE)
        curseForgeKey = sp?.getString("curseforge_key", "").orEmpty()
        bubbleEnabled = sp?.getBoolean("bubble", true) ?: true
    }

    fun saveCurseForgeKey(value: String) {
        curseForgeKey = value.trim()
        sp?.edit()?.putString("curseforge_key", curseForgeKey)?.apply()
    }

    fun saveBubbleEnabled(value: Boolean) {
        bubbleEnabled = value
        sp?.edit()?.putBoolean("bubble", value)?.apply()
    }
}
