package com.fade.client.modules.api

import com.fade.client.core.minecraft.Edition

/** Contract every client module fulfils. */
interface ClientModule {
    val id: String
    val name: String
    val description: String
    val category: ModuleCategory
    val settings: List<Setting<*>>
    val enabled: Boolean

    /** True when the module changes the game itself, which needs the Fade in-game loader. */
    val requiresLoader: Boolean get() = false

    /** The module was enabled (or the app started with it enabled). */
    fun onEnable(ctx: ModuleContext)

    /** The module was disabled (or the app is closing). */
    fun onDisable(ctx: ModuleContext)

    /** Minecraft is being started from the Launch game button. */
    fun onGameLaunch(ctx: ModuleContext, edition: Edition)
}
