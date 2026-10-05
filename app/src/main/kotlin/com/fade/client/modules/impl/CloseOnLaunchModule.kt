package com.fade.client.modules.impl

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.fade.client.core.minecraft.Edition
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.api.ModuleContext

class CloseOnLaunchModule : Module(
    id = "close_on_launch",
    name = "Close launcher on start",
    description = "Closes Fade Client when Minecraft opens, to free up memory.",
    category = ModuleCategory.General
) {
    private val delay = int("delay", "Wait before closing", default = 2, range = 0..5, unit = " s")
    private val notify = boolean("notify", "Show a notice on launch", default = true)

    override fun onGameLaunch(ctx: ModuleContext, edition: Edition) {
        if (notify.value) Toast.makeText(ctx.context, "Starting ${edition.label}…", Toast.LENGTH_SHORT).show()
        Handler(Looper.getMainLooper()).postDelayed({ ctx.activity?.finish() }, delay.value * 1000L)
    }
}
