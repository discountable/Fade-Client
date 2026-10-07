package com.fade.client.modules

import com.fade.client.modules.api.Module
import com.fade.client.modules.impl.*

/** Central module list. To add one, create it in modules/impl and register it here. */
object ModuleRegistry {
    val ping = PingModule()
    val cps = CpsModule()
    val fpsBoost = FpsBoostModule()
    val discordRpc = DiscordRpcModule()

    val all: List<Module> = listOf(
        fpsBoost, discordRpc, ping, cps,
        AutoSprintModule(), FpsModule(), ZoomModule(), SnaplookModule(), GyroModule(),
        HotbarSlotModule(), MoreButtonsModule(), VirtualCursorModule(), QuickDropModule(), ToggleHudModule()
    )
}
