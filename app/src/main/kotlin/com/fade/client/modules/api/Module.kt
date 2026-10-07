package com.fade.client.modules.api

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.view.MotionEvent
import com.fade.client.core.game.GameHost
import com.fade.client.core.minecraft.Edition

/**
 * Base class for modules. Extend it, declare settings with boolean()/int()/choice(),
 * and override only the events you need.
 */
abstract class Module(
    final override val id: String,
    final override val name: String,
    final override val description: String,
    final override val category: ModuleCategory
) : ClientModule {

    override var enabled: Boolean by mutableStateOf(false)
        internal set

    private val _settings = mutableListOf<Setting<*>>()
    final override val settings: List<Setting<*>> get() = _settings

    protected fun <S : Setting<*>> setting(s: S): S { _settings += s; return s }
    protected fun boolean(key: String, label: String, default: Boolean = false) =
        setting(BooleanSetting(key, label, default))
    protected fun int(key: String, label: String, default: Int, range: IntRange, unit: String = "") =
        setting(IntSetting(key, label, default, range, unit))
    protected fun choice(key: String, label: String, options: List<String>, default: String = options.first()) =
        setting(ChoiceSetting(key, label, options, default))

    override fun onEnable(ctx: ModuleContext) {}
    override fun onDisable(ctx: ModuleContext) {}
    override fun onGameLaunch(ctx: ModuleContext, edition: Edition) {}
    override fun onGameStart(host: GameHost) {}
    override fun onGameStop(host: GameHost) {}
    override fun onGameTick(host: GameHost) {}
    override fun onGameTouch(host: GameHost, event: MotionEvent) {}
}
