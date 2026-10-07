package com.fade.client.modules.api

import android.view.MotionEvent
import com.fade.client.core.game.GameHost
import com.fade.client.core.minecraft.Edition

/** Contract every client module fulfils. */
interface ClientModule {
    val id: String
    val name: String
    val description: String
    val category: ModuleCategory
    val settings: List<Setting<*>>
    val enabled: Boolean

    /**
     * True when the module can't work yet because it needs a native hook into the game's code
     * (zoom, gyro aim, ...). Everything else works through [GameHost]: HUD text, buttons and key presses.
     */
    val requiresLoader: Boolean get() = false

    /** The module was enabled (or the app started with it enabled). */
    fun onEnable(ctx: ModuleContext)

    /** The module was disabled (or the app is closing). */
    fun onDisable(ctx: ModuleContext)

    /** Minecraft is being started from the Launch game button. */
    fun onGameLaunch(ctx: ModuleContext, edition: Edition)

    /**
     * Last step before the game window opens. Runs on a BACKGROUND thread and may block (edit files,
     * run commands): the game reads options.txt and its packs at start-up, so this is the moment to change them.
     */
    fun onGamePrepare(ctx: ModuleContext, edition: Edition) {}

    // ---- In-game hooks: Minecraft runs inside Fade, these are called while it is on screen. ----

    /** The game window is up (or the module was switched on while playing). Main thread. */
    fun onGameStart(host: GameHost)

    /** The game is closing (or the module was switched off while playing). Remove what you added. Main thread. */
    fun onGameStop(host: GameHost)

    /** About 20 times a second, on the GAME thread: don't touch views here, use host.post {}. */
    fun onGameTick(host: GameHost)

    /** Every touch on the game window, before the game sees it. Main thread. */
    fun onGameTouch(host: GameHost, event: MotionEvent)
}
