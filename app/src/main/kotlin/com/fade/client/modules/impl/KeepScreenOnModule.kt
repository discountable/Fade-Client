package com.fade.client.modules.impl

import android.view.WindowManager
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.api.ModuleContext

class KeepScreenOnModule : Module(
    id = "keep_screen_on",
    name = "Keep screen on",
    description = "Prevents the screen from turning off while the launcher is open.",
    category = ModuleCategory.Utilities
) {
    override fun onEnable(ctx: ModuleContext) {
        ctx.activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onDisable(ctx: ModuleContext) {
        ctx.activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
