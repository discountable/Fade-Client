package com.fade.client.modules.manager

import android.app.Activity
import android.util.Log
import com.fade.client.core.minecraft.Edition
import com.fade.client.modules.ModuleRegistry
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleContext

/** Loads and enables modules and dispatches events to them. A failing module won't crash the app. */
object ModuleManager {
    val modules: List<Module> get() = ModuleRegistry.all

    private var storage: ModuleStorage? = null
    private var ctx: ModuleContext? = null
    private var restored = false

    /** Call from MainActivity.onCreate. */
    fun attach(activity: Activity) {
        val c = ModuleContext(activity)
        ctx = c
        if (storage == null) storage = ModuleStorage(activity.applicationContext)
        if (!restored) { restore(); restored = true }
        modules.filter { it.enabled }.forEach { m -> safely(m) { m.onEnable(c) } }
    }

    /** Call from MainActivity.onDestroy. */
    fun detach() {
        val c = ctx ?: return
        modules.filter { it.enabled }.forEach { m -> safely(m) { m.onDisable(c) } }
        ctx = null
    }

    fun setEnabled(module: Module, value: Boolean) {
        if (module.enabled == value) return
        module.enabled = value
        storage?.setEnabled(module.id, value)
        ctx?.let { c -> safely(module) { if (value) module.onEnable(c) else module.onDisable(c) } }
    }

    fun dispatchGameLaunch(edition: Edition) {
        val c = ctx ?: return
        modules.filter { it.enabled }.forEach { m -> safely(m) { m.onGameLaunch(c, edition) } }
    }

    private fun restore() {
        val st = storage ?: return
        modules.forEach { m ->
            m.enabled = st.isEnabled(m.id)
            m.settings.forEach { s ->
                st.getSetting(m.id, s.key)?.let { s.restore(it) }
                s.onChange = { st.putSetting(m.id, s.key, s.serialize()) }
            }
        }
    }

    private fun safely(m: Module, block: () -> Unit) {
        try { block() } catch (e: Exception) { Log.e("FadeModules", "Module ${m.id} failed", e) }
    }
}
