package com.fade.client.modules

import com.fade.client.modules.api.Module
import com.fade.client.modules.impl.CloseOnLaunchModule
import com.fade.client.modules.impl.KeepScreenOnModule
import com.fade.client.modules.impl.LaunchVibrationModule

/** Central module list. To add one, create it in modules/impl and register it here. */
object ModuleRegistry {
    val all: List<Module> = listOf(
        KeepScreenOnModule(),
        CloseOnLaunchModule(),
        LaunchVibrationModule()
    )
}
