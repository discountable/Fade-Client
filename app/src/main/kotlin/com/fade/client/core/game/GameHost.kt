package com.fade.client.core.game

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.fade.client.data.AppSettings

/**
 * What a module gets while the game is running: a transparent layer on top of the game window to put
 * HUD text and buttons on, a main-thread handler, and a way to press keys in the game.
 *
 * The layer itself never takes touches; only the views added to it do, so the game keeps working underneath.
 */
class GameHost(val activity: Activity) {
    val handler = Handler(Looper.getMainLooper())
    val density: Float = activity.resources.displayMetrics.density

    private val prefs = activity.getSharedPreferences("fade_game_ui", Context.MODE_PRIVATE)
    private val root = FrameLayout(activity)
    private val repeating = mutableListOf<Runnable>()
    private val corners = HashMap<String, LinearLayout>()
    private var menu: GameMenu? = null

    init {
        activity.addContentView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (AppSettings.bubbleEnabled) menu = GameMenu(this)
    }

    fun dp(v: Int): Int = (v * density).toInt()

    // ---- Threading ---------------------------------------------------------------------------

    fun post(block: () -> Unit) { handler.post(block) }

    /** Runs [block] on the main thread every [periodMs]. Cancel with [cancel] (also done for you on exit). */
    fun every(periodMs: Long, block: () -> Unit): Runnable {
        val r = object : Runnable {
            override fun run() {
                block()
                if (repeating.contains(this)) handler.postDelayed(this, periodMs)
            }
        }
        repeating += r
        handler.postDelayed(r, periodMs)
        return r
    }

    fun cancel(r: Runnable?) {
        if (r == null) return
        repeating.remove(r)
        handler.removeCallbacks(r)
    }

    // ---- Views -------------------------------------------------------------------------------

    fun add(view: View, lp: FrameLayout.LayoutParams) { root.addView(view, lp) }

    fun remove(view: View) { root.removeView(view) }

    val width: Int get() = root.width
    val height: Int get() = root.height

    /** A column pinned to one corner, so several HUD labels in the same corner stack instead of overlapping. */
    fun corner(name: String): LinearLayout = corners.getOrPut(name) {
        val gravity = when (name) {
            "Top left" -> Gravity.TOP or Gravity.START
            "Bottom left" -> Gravity.BOTTOM or Gravity.START
            "Bottom right" -> Gravity.BOTTOM or Gravity.END
            else -> Gravity.TOP or Gravity.END
        }
        LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, gravity)
            lp.setMargins(dp(10), dp(10), dp(10), dp(10))
            this@GameHost.root.addView(this, lp)
        }
    }

    // ---- Remembered positions ----------------------------------------------------------------

    fun savedX(id: String, def: Int): Int = prefs.getInt("${id}_x", dp(def))
    fun savedY(id: String, def: Int): Int = prefs.getInt("${id}_y", dp(def))
    fun savePosition(id: String, x: Int, y: Int) { prefs.edit().putInt("${id}_x", x).putInt("${id}_y", y).apply() }

    fun flag(key: String, def: Boolean): Boolean = prefs.getBoolean(key, def)
    fun setFlag(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply() }

    fun int(key: String, def: Int): Int = prefs.getInt(key, def)
    fun setInt(key: String, value: Int) { prefs.edit().putInt(key, value).apply() }

    // ---- Input into the game -----------------------------------------------------------------

    private fun key(action: Int, code: Int) {
        val t = SystemClock.uptimeMillis()
        val e = KeyEvent(t, t, action, code, 0, 0, -1, 0, 0, InputDevice.SOURCE_KEYBOARD)
        runCatching { activity.dispatchKeyEvent(e) }
    }

    /** Safe from any thread; events are delivered in order on the main thread. */
    fun keyDown(code: Int) { handler.post { key(KeyEvent.ACTION_DOWN, code) } }
    fun keyUp(code: Int) { handler.post { key(KeyEvent.ACTION_UP, code) } }
    fun tapKey(code: Int) { keyDown(code); keyUp(code) }

    fun destroy() {
        repeating.toList().forEach { cancel(it) }
        menu?.destroy()
        menu = null
        handler.removeCallbacksAndMessages(null)
        (root.parent as? ViewGroup)?.removeView(root)
    }
}
