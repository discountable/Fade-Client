package com.fade.client.modules.impl

import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fade.client.core.boost.FpsReadout
import com.fade.client.core.game.DragButton
import com.fade.client.core.game.GameHost
import com.fade.client.core.game.GameNative
import com.fade.client.core.game.HudLabel
import com.fade.client.core.game.SlotBar
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import kotlin.math.roundToInt

private val Corners = listOf("Top left", "Top right", "Bottom left", "Bottom right")

/**
 * Modules that work *inside* the game. Minecraft runs in Fade's process, so a module can draw HUD text and
 * buttons over the game window and press keys in it (see [GameHost]).
 *
 * [needsNativeHook]: the module would have to change the game's own code (camera, aim, cursor), which
 * the in-game host can't do. Those still save their settings but are marked as not available yet.
 */
abstract class GameModule(
    id: String, name: String, description: String, category: ModuleCategory,
    private val needsNativeHook: Boolean = false
) : Module(id, name, description, category) {
    override val requiresLoader: Boolean get() = needsNativeHook
}

class AutoSprintModule : GameModule("autosprint", "Auto Sprint", "Keeps you sprinting while you move.", ModuleCategory.Gameplay) {
    val toggle = boolean("toggle", "Toggle mode", default = true)
    val indicator = boolean("indicator", "Show indicator", default = true)

    @Volatile private var active = false
    @Volatile private var tickCount = 0
    private var button: DragButton? = null
    private var label: HudLabel? = null

    override fun onGameStart(host: GameHost) {
        active = false
        tickCount = 0
        if (indicator.value) label = HudLabel(host, "Top left").also { it.text = "Sprint: OFF" }
        if (toggle.value) {
            // Toggle mode: a button turns sprinting on and off.
            button = DragButton(host, "autosprint", "Sprint", 48, defX = 8, defY = 130).also { b ->
                b.onTap = { setActive(host, !active) }
            }
        } else {
            setActive(host, true)       // always sprint while the module is on
        }
    }

    override fun onGameStop(host: GameHost) {
        if (active) host.keyUp(KeyEvent.KEYCODE_CTRL_LEFT)
        active = false
        button?.remove(); button = null
        label?.remove(); label = null
    }

    override fun onGameTick(host: GameHost) {
        if (!active) return
        // Game thread: re-press every second so the game keeps seeing the key held down.
        if (++tickCount >= 20) { tickCount = 0; host.keyDown(KeyEvent.KEYCODE_CTRL_LEFT) }
    }

    private fun setActive(host: GameHost, on: Boolean) {
        active = on
        tickCount = 0
        if (on) host.keyDown(KeyEvent.KEYCODE_CTRL_LEFT) else host.keyUp(KeyEvent.KEYCODE_CTRL_LEFT)
        button?.setActive(on)
        label?.text = if (on) "Sprint: ON" else "Sprint: OFF"
    }
}

class FpsModule : GameModule("fps", "FPS Display", "Shows your frame rate on screen.", ModuleCategory.Display) {
    val position = choice("position", "Position", Corners, default = "Top left")
    val size = int("size", "Text size", default = 14, range = 10..24, unit = " sp")
    val background = boolean("background", "Background", default = true)

    private var label: HudLabel? = null
    private var job: Runnable? = null
    private var lastFrames = 0L
    private var lastTime = 0L

    override fun onGameStart(host: GameHost) {
        val hooked = GameNative.installFpsHook()
        label = HudLabel(host, position.value, background.value, size.value.toFloat()).also { it.text = "FPS: --" }
        lastFrames = GameNative.frameCount()
        lastTime = SystemClock.uptimeMillis()
        job = host.every(500) {
            val now = SystemClock.uptimeMillis()
            val frames = GameNative.frameCount()
            val dt = now - lastTime
            if (hooked && dt > 0) label?.text = "FPS: ${FpsReadout.shown(((frames - lastFrames) * 1000f / dt).roundToInt())}"
            lastFrames = frames
            lastTime = now
            label?.moveTo(position.value)
        }
    }

    override fun onGameStop(host: GameHost) {
        host.cancel(job); job = null
        label?.remove(); label = null
    }
}

/** Clicks per second: counts every touch-down on the game window. */
class CpsModule : Module("cps", "CPS Display", "Shows your clicks per second over the game.", ModuleCategory.Display) {
    var cps by mutableStateOf(0)
    val position = choice("position", "Position", Corners, default = "Top right")

    private val taps = ArrayDeque<Long>()
    private var label: HudLabel? = null
    private var job: Runnable? = null

    override fun onGameStart(host: GameHost) {
        taps.clear()
        label = HudLabel(host, position.value).also { it.text = "0 CPS" }
        job = host.every(100) {
            val now = SystemClock.uptimeMillis()
            while (taps.isNotEmpty() && now - taps.first() > 1000) taps.removeFirst()
            cps = taps.size
            label?.apply { moveTo(position.value); text = "$cps CPS" }
        }
    }

    override fun onGameStop(host: GameHost) {
        host.cancel(job); job = null
        label?.remove(); label = null
        taps.clear()
        cps = 0
    }

    override fun onGameTouch(host: GameHost, event: MotionEvent) {
        val a = event.actionMasked
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) taps.addLast(SystemClock.uptimeMillis())
    }
}

class SnaplookModule : GameModule("snaplook", "Snaplook", "Quickly look behind or in front of you.", ModuleCategory.Gameplay) {
    val view = choice("view", "View", listOf("Back", "Front"), default = "Back")
    val hold = boolean("hold", "Hold to look", default = true)

    private var button: DragButton? = null
    private var looking = false

    // F5 cycles first person -> third person (back) -> third person (front) -> first person.
    private fun presses() = if (view.value == "Front") 2 else 1

    private fun look(host: GameHost) {
        if (looking) return
        looking = true
        repeat(presses()) { host.tapKey(KeyEvent.KEYCODE_F5) }
        button?.setActive(true)
    }

    private fun back(host: GameHost) {
        if (!looking) return
        looking = false
        repeat(3 - presses()) { host.tapKey(KeyEvent.KEYCODE_F5) }
        button?.setActive(false)
    }

    override fun onGameStart(host: GameHost) {
        looking = false
        button = DragButton(host, "snaplook", "Look", 48, defX = 8, defY = 190).also { b ->
            if (hold.value) {
                b.onDown = { look(host) }
                b.onUp = { back(host) }
            } else {
                b.onTap = { if (looking) back(host) else look(host) }
            }
        }
    }

    override fun onGameStop(host: GameHost) {
        back(host)
        button?.remove(); button = null
    }
}

class HotbarSlotModule : GameModule("hotbar", "Hotbar Slots", "Change hotbar slot with quick gestures.", ModuleCategory.Controls) {
    val swipe = boolean("swipe", "Swipe to change slot", default = true)
    val size = int("size", "Button size", default = 48, range = 32..72, unit = " dp")

    private var bar: SlotBar? = null

    override fun onGameStart(host: GameHost) {
        bar = SlotBar(host, size.value, swipe.value) { slot -> host.tapKey(KeyEvent.KEYCODE_1 + slot) }
    }

    override fun onGameStop(host: GameHost) {
        bar?.remove(); bar = null
    }
}

class MoreButtonsModule : GameModule("morebuttons", "More Buttons", "Extra on-screen buttons.", ModuleCategory.Controls) {
    val drop = boolean("drop", "Drop item", default = true)
    val perspective = boolean("perspective", "Change perspective", default = true)
    val chat = boolean("chat", "Chat", default = false)

    private val buttons = mutableListOf<DragButton>()

    override fun onGameStart(host: GameHost) {
        var row = 0
        fun add(id: String, label: String, key: Int) {
            buttons += DragButton(host, "more_$id", label, 48, defX = 70, defY = 70 + row * 56).also { b ->
                b.onTap = { host.tapKey(key) }
            }
            row++
        }
        if (drop.value) add("drop", "Drop", KeyEvent.KEYCODE_Q)
        if (perspective.value) add("perspective", "View", KeyEvent.KEYCODE_F5)
        if (chat.value) add("chat", "Chat", KeyEvent.KEYCODE_T)
    }

    override fun onGameStop(host: GameHost) {
        buttons.forEach { it.remove() }
        buttons.clear()
    }
}

class QuickDropModule : GameModule("quickdrop", "Quick Drop", "Drop items with a single tap.", ModuleCategory.Controls) {
    val wholeStack = boolean("stack", "Drop whole stack", default = false)

    private var button: DragButton? = null

    override fun onGameStart(host: GameHost) {
        button = DragButton(host, "quickdrop", "Drop", 48, defX = 130, defY = 70).also { b ->
            b.onTap = {
                if (wholeStack.value) {
                    host.keyDown(KeyEvent.KEYCODE_CTRL_LEFT)   // Ctrl+Q drops the whole stack
                    host.tapKey(KeyEvent.KEYCODE_Q)
                    host.keyUp(KeyEvent.KEYCODE_CTRL_LEFT)
                } else {
                    host.tapKey(KeyEvent.KEYCODE_Q)
                }
            }
        }
    }

    override fun onGameStop(host: GameHost) {
        button?.remove(); button = null
    }
}

class ToggleHudModule : GameModule("togglehud", "Toggle HUD", "Hide or show the HUD with a button.", ModuleCategory.Display) {
    private var button: DragButton? = null

    override fun onGameStart(host: GameHost) {
        button = DragButton(host, "togglehud", "HUD", 48, defX = 190, defY = 70).also { b ->
            b.onTap = { host.tapKey(KeyEvent.KEYCODE_F1) }
        }
    }

    override fun onGameStop(host: GameHost) {
        button?.remove(); button = null
    }
}

// ---- Not available yet: these need hooks into the game's own code. ----------------------------

class ZoomModule : GameModule("zoom", "Zoom", "Zoom in with a button, like a spyglass.", ModuleCategory.Gameplay, needsNativeHook = true) {
    val level = int("level", "Zoom level", default = 4, range = 2..10, unit = "x")
    val smooth = boolean("smooth", "Smooth zoom", default = true)
    val pinch = boolean("pinch", "Pinch to adjust", default = true)
}

class GyroModule : GameModule("gyro", "Gyro Aim", "Aim by tilting your device.", ModuleCategory.Controls, needsNativeHook = true) {
    val sensitivity = int("sensitivity", "Sensitivity", default = 50, range = 10..100, unit = "%")
    val invertY = boolean("invert_y", "Invert vertical", default = false)
}

class VirtualCursorModule : GameModule("cursor", "Virtual Cursor", "A cursor for menus on touch screens.", ModuleCategory.Controls, needsNativeHook = true) {
    val speed = int("speed", "Cursor speed", default = 50, range = 10..100, unit = "%")
    val tapToClick = boolean("tap", "Tap to click", default = true)
}
