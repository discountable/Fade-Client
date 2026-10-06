package com.fade.client.modules.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory

private val Corners = listOf("Top left", "Top right", "Bottom left", "Bottom right")

/**
 * Game modules. Their settings are saved and shown like any other module, but they change the game
 * itself, so they take effect in-game once the Fade loader is available ([requiresLoader]).
 */
abstract class GameModule(id: String, name: String, description: String, category: ModuleCategory) :
    Module(id, name, description, category) {
    override val requiresLoader: Boolean get() = true
}

class AutoSprintModule : GameModule("autosprint", "Auto Sprint", "Keeps you sprinting while you move.", ModuleCategory.Gameplay) {
    val toggle = boolean("toggle", "Toggle mode", default = true)
    val indicator = boolean("indicator", "Show indicator", default = true)
}

class FpsModule : GameModule("fps", "FPS Display", "Shows your frame rate on screen.", ModuleCategory.Display) {
    val position = choice("position", "Position", Corners, default = "Top left")
    val size = int("size", "Text size", default = 14, range = 10..24, unit = " sp")
    val background = boolean("background", "Background", default = true)
}

/** Clicks per second. Works without the loader: the bubble service counts screen taps. */
class CpsModule : Module("cps", "CPS Display", "Shows your clicks per second over the game.", ModuleCategory.Display) {
    var cps by mutableStateOf(0); internal set
    val position = choice("position", "Position", Corners, default = "Top right")
}

class ZoomModule : GameModule("zoom", "Zoom", "Zoom in with a button, like a spyglass.", ModuleCategory.Gameplay) {
    val level = int("level", "Zoom level", default = 4, range = 2..10, unit = "x")
    val smooth = boolean("smooth", "Smooth zoom", default = true)
    val pinch = boolean("pinch", "Pinch to adjust", default = true)
}

class SnaplookModule : GameModule("snaplook", "Snaplook", "Quickly look behind or in front of you.", ModuleCategory.Gameplay) {
    val view = choice("view", "View", listOf("Back", "Front"), default = "Back")
    val hold = boolean("hold", "Hold to look", default = true)
}

class GyroModule : GameModule("gyro", "Gyro Aim", "Aim by tilting your device.", ModuleCategory.Controls) {
    val sensitivity = int("sensitivity", "Sensitivity", default = 50, range = 10..100, unit = "%")
    val invertY = boolean("invert_y", "Invert vertical", default = false)
}

class HotbarSlotModule : GameModule("hotbar", "Hotbar Slots", "Change hotbar slot with quick gestures.", ModuleCategory.Controls) {
    val swipe = boolean("swipe", "Swipe to change slot", default = true)
    val size = int("size", "Button size", default = 48, range = 32..72, unit = " dp")
}

class MoreButtonsModule : GameModule("morebuttons", "More Buttons", "Extra on-screen buttons.", ModuleCategory.Controls) {
    val drop = boolean("drop", "Drop item", default = true)
    val perspective = boolean("perspective", "Change perspective", default = true)
    val chat = boolean("chat", "Chat", default = false)
}

class VirtualCursorModule : GameModule("cursor", "Virtual Cursor", "A cursor for menus on touch screens.", ModuleCategory.Controls) {
    val speed = int("speed", "Cursor speed", default = 50, range = 10..100, unit = "%")
    val tapToClick = boolean("tap", "Tap to click", default = true)
}

class QuickDropModule : GameModule("quickdrop", "Quick Drop", "Drop items with a single tap.", ModuleCategory.Controls) {
    val wholeStack = boolean("stack", "Drop whole stack", default = false)
}

class ToggleHudModule : GameModule("togglehud", "Toggle HUD", "Hide or show the HUD with a button.", ModuleCategory.Display) {
    val remember = boolean("remember", "Remember state", default = true)
}
