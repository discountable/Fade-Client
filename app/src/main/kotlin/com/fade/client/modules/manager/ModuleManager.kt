package com.fade.client.modules.manager

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.MotionEvent
import android.widget.Toast
import com.fade.client.core.game.GameHost
import com.fade.client.core.minecraft.Edition
import com.fade.client.modules.ModuleRegistry
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleContext

/**
 * Loads and enables modules and dispatches events to them. A failing module won't crash the app.
 * Modules keep running while either the Activity or the floating bubble service is alive.
 */
object ModuleManager {
    val modules: List<Module> get() = ModuleRegistry.all

    private var storage: ModuleStorage? = null
    private var ctx: ModuleContext? = null
    private var appContext: Context? = null
    private var restored = false
    private var activityAttached = false
    private var serviceAttached = false
    private var gameAttached = false

    // In-game state. The game runs in this same process, so this is shared with the launcher UI.
    @Volatile private var game: GameHost? = null
    private val runningInGame = java.util.concurrent.CopyOnWriteArraySet<String>()

    /** Call from MainActivity.onCreate. */
    fun attach(activity: Activity) { activityAttached = true; begin(activity) }

    /** Call from the bubble service when it starts. */
    fun attachService(context: Context) { serviceAttached = true; begin(context) }

    /** Call from MainActivity.onDestroy. */
    fun detach() { activityAttached = false; endIfIdle() }

    /** Call from the bubble service when it stops. */
    fun detachService() { serviceAttached = false; endIfIdle() }

    private fun begin(source: Context) {
        appContext = source.applicationContext
        if (ctx != null) return
        val c = ModuleContext(source)
        ctx = c
        if (storage == null) storage = ModuleStorage(source.applicationContext)
        if (!restored) { restore(); restored = true }
        modules.filter { it.enabled }.forEach { m -> safely(m) { m.onEnable(c) } }
    }

    private fun endIfIdle() {
        if (activityAttached || serviceAttached || gameAttached) return
        val c = ctx ?: return
        modules.filter { it.enabled }.forEach { m -> safely(m) { m.onDisable(c) } }
        ctx = null
    }

    fun setEnabled(module: Module, value: Boolean, toast: Boolean = true) {
        if (module.enabled == value) return
        module.enabled = value
        storage?.setEnabled(module.id, value)

        val activeContext = if (toast) (ctx?.context ?: appContext) else null
        activeContext?.let { c ->
            val status = if (value) "activado" else "desactivado"
            Toast.makeText(c, "${module.name} $status", Toast.LENGTH_SHORT).show()
        }

        ctx?.let { c -> safely(module) { if (value) module.onEnable(c) else module.onDisable(c) } }

        // Switched on/off from the in-game menu (or the launcher while the game is open).
        game?.let { h -> if (value) startInGame(module, h) else stopInGame(module, h) }
    }

    // ---- In-game (called by FadeMinecraftActivity) -------------------------------------------

    /** The game window is on screen: start every enabled module. */
    fun gameStarted(host: GameHost) {
        gameAttached = true
        com.fade.client.core.discord.GameSession.windowOpened()
        begin(host.activity)
        game = host
        modules.filter { it.enabled }.forEach { startInGame(it, host) }
    }

    fun gameStopped() {
        val h = game
        game = null
        if (h != null) modules.filter { it.id in runningInGame }.forEach { stopInGame(it, h) }
        gameAttached = false
        com.fade.client.core.discord.GameSession.windowClosed()
        endIfIdle()
    }

    /** Game thread. */
    fun gameTick() {
        val h = game ?: return
        for (m in modules) if (m.enabled && m.id in runningInGame) safely(m) { m.onGameTick(h) }
    }

    /** Main thread, before the game sees the touch. */
    fun gameTouch(event: MotionEvent) {
        val h = game ?: return
        for (m in modules) if (m.enabled && m.id in runningInGame) safely(m) { m.onGameTouch(h, event) }
    }

    private fun startInGame(m: Module, h: GameHost) {
        if (runningInGame.add(m.id)) safely(m) { m.onGameStart(h) }
    }

    private fun stopInGame(m: Module, h: GameHost) {
        if (runningInGame.remove(m.id)) safely(m) { m.onGameStop(h) }
    }

    fun dispatchGameLaunch(edition: Edition) {
        val c = ctx ?: return
        modules.filter { it.enabled }.forEach { m -> safely(m) { m.onGameLaunch(c, edition) } }
    }

    /** Background thread, just before the game window opens (see [ClientModule.onGamePrepare]). */
    fun prepareGameLaunch(edition: Edition) {
        val c = ctx ?: appContext?.let { ModuleContext(it) } ?: return
        modules.filter { it.enabled }.forEach { m -> safely(m) { m.onGamePrepare(c, edition) } }
    }

    /** Applies a Fade profile produced by FadeBackupManager. Unknown modules/settings are ignored. */
    fun applyProfile(moduleStates: Map<String, Pair<Boolean, Map<String, String>>>) {
        moduleStates.forEach { (id, state) ->
            modules.firstOrNull { it.id == id }?.let { m ->
                m.settings.forEach { setting -> state.second[setting.key]?.let(setting::restore) }
                setEnabled(m, state.first)
            }
        }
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
