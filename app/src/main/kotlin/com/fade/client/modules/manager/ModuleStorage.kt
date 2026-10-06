package com.fade.client.modules.manager

import android.content.Context

/** Stores which modules are enabled and the value of their settings. */
class ModuleStorage(ctx: Context) {
    private val sp = ctx.getSharedPreferences("fade_modules", Context.MODE_PRIVATE)

    fun isEnabled(id: String) = sp.getBoolean("$id.enabled", false)
    fun setEnabled(id: String, v: Boolean) = sp.edit().putBoolean("$id.enabled", v).apply()

    fun getSetting(id: String, key: String): String? = sp.getString("$id.s.$key", null)
    fun putSetting(id: String, key: String, raw: String) = sp.edit().putString("$id.s.$key", raw).apply()
}
