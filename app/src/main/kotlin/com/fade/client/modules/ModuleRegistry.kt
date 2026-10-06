package com.fade.client.modules

import com.fade.client.modules.api.Module
import com.fade.client.modules.impl.PingModule

/** Central module list. To add one, create it in modules/impl and register it here. */
object ModuleRegistry {
    val ping = PingModule()

    val all: List<Module> = listOf(ping)
}
