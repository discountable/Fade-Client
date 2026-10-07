package com.fade.client.core.game

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel
import com.fade.client.ui.theme.FadePanel2

/**
 * The little "F" button inside the game. Tap it to open a list of every module with a switch for each.
 * (This replaces the old floating bubble, which needed the "Display over other apps" permission.)
 */
class GameMenu(private val host: GameHost) {

    private val button = DragButton(host, "menu", "F", 40, defX = 8, defY = 70)
    private var panel: LinearLayout? = null

    init {
        button.onTap = { if (panel == null) showPanel() else hidePanel() }
    }

    private fun label(text: String, sp: Float, color: Int, bold: Boolean = false) = TextView(host.activity).apply {
        this.text = text
        textSize = sp
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun showPanel() {
        val white = Color.WHITE
        val dim = FadeDim.toArgb()
        val root = LinearLayout(host.activity).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true      // the panel covers part of the game: keep taps on it from reaching the game
            setPadding(host.dp(14), host.dp(12), host.dp(14), host.dp(12))
            background = GradientDrawable().apply {
                cornerRadius = host.dp(18).toFloat()
                setColor(FadePanel.toArgb())
                setStroke(host.dp(1), FadePanel2.toArgb())
            }
        }
        val header = LinearLayout(host.activity).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("Fade Client", 15f, white, bold = true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(label("  ✕", 16f, dim).apply { setOnClickListener { hidePanel() } })
        root.addView(header)

        val list = LinearLayout(host.activity).apply { orientation = LinearLayout.VERTICAL }
        ModuleManager.modules.forEach { m -> list.addView(row(m, white, dim)) }
        root.addView(
            ScrollView(host.activity).apply { addView(list) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, host.dp(220)).apply { topMargin = host.dp(8) }
        )

        // Next to the button, flipping to its left when there is no room on the right.
        val lp = FrameLayout.LayoutParams(host.dp(300), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START)
        val b = button.layoutParams as FrameLayout.LayoutParams
        var x = b.leftMargin + host.dp(40) + host.dp(8)
        if (x + lp.width > host.width) x = (b.leftMargin - lp.width - host.dp(8)).coerceAtLeast(0)
        lp.leftMargin = x
        lp.topMargin = b.topMargin.coerceAtMost((host.height - host.dp(300)).coerceAtLeast(0))
        host.add(root, lp)
        panel = root
    }

    private fun row(m: com.fade.client.modules.api.Module, white: Int, dim: Int): View {
        val row = LinearLayout(host.activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, host.dp(6), 0, host.dp(6))
        }
        val texts = LinearLayout(host.activity).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(m.name, 14f, white, bold = true))
        texts.addView(label(if (m.requiresLoader) "Needs a native hook — not available yet" else m.description, 11f, dim))
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val sw = Switch(host.activity).apply {
            isChecked = m.enabled
            isEnabled = !m.requiresLoader
            val accent = FadeAccent.toArgb()
            val off = FadePanel2.toArgb()
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(accent, dim))
            trackTintList = ColorStateList(states, intArrayOf(accent and 0x00FFFFFF or 0x66000000, off))
            setOnCheckedChangeListener { _, checked -> ModuleManager.setEnabled(m, checked) }
        }
        row.addView(sw)
        return row
    }

    private fun hidePanel() {
        panel?.let { host.remove(it) }
        panel = null
    }

    fun destroy() {
        hidePanel()
        button.remove()
    }
}
