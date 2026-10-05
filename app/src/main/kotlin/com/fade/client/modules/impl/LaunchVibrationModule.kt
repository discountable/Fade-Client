package com.fade.client.modules.impl

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.fade.client.core.minecraft.Edition
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.api.ModuleContext

class LaunchVibrationModule : Module(
    id = "launch_vibration",
    name = "Vibrate on launch",
    description = "The phone vibrates when you tap Launch game.",
    category = ModuleCategory.General
) {
    private val strength = choice("strength", "Duration", listOf("Short", "Medium", "Long"), default = "Short")

    @Suppress("DEPRECATION")
    override fun onGameLaunch(ctx: ModuleContext, edition: Edition) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31)
            ctx.context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else ctx.context.getSystemService(Vibrator::class.java)
        val ms = when (strength.value) { "Long" -> 300L; "Medium" -> 120L; else -> 40L }
        vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
