package com.fade.client.core.game

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadePanel
import kotlin.math.abs

private fun roundRect(color: Int, radiusPx: Float, stroke: Int? = null, strokePx: Int = 0) = GradientDrawable().apply {
    cornerRadius = radiusPx
    setColor(color)
    if (stroke != null) setStroke(strokePx, stroke)
}

/** Small text on the corner of the screen. It never takes touches. */
class HudLabel(private val host: GameHost, corner: String, private val withBackground: Boolean = true, sizeSp: Float = 14f) {
    private val view = TextView(host.activity).apply {
        setTextColor(Color.WHITE)
        textSize = sizeSp
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(3f, 0f, 0f, Color.BLACK)
        isClickable = false
        setPadding(host.dp(8), host.dp(4), host.dp(8), host.dp(4))
        if (withBackground) background = roundRect(FadePanel.toArgb() and 0x00FFFFFF or 0xB0000000.toInt(), host.dp(8).toFloat())
    }
    private var current = corner

    init { host.corner(current).addView(view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)) }

    var text: CharSequence
        get() = view.text
        set(value) { if (view.text != value) view.text = value }

    /** Moves the label if the corner setting changed. */
    fun moveTo(corner: String) {
        if (corner == current) return
        host.corner(current).removeView(view)
        current = corner
        host.corner(current).addView(view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    fun remove() { host.corner(current).removeView(view) }
}

/**
 * A round button over the game. Tap it, hold it, or drag it somewhere else (the position is remembered).
 *  - [onTap]: released without dragging.
 *  - [onDown] / [onUp]: finger down / finger up *or* a drag started (so held keys are always released).
 */
class DragButton(
    private val host: GameHost,
    private val id: String,
    label: String,
    sizeDp: Int,
    defX: Int,
    defY: Int
) : TextView(host.activity) {

    var onTap: (() -> Unit)? = null
    var onDown: (() -> Unit)? = null
    var onUp: (() -> Unit)? = null

    private val params = FrameLayout.LayoutParams(host.dp(sizeDp), host.dp(sizeDp), Gravity.TOP or Gravity.START)
    private val slop = ViewConfiguration.get(host.activity).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var startLeft = 0
    private var startTop = 0
    private var dragging = false
    private var pressed = false

    init {
        text = label
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        textSize = (sizeDp / 4f).coerceIn(9f, 16f)
        typeface = Typeface.DEFAULT_BOLD
        background = roundRect(0x99000000.toInt(), host.dp(14).toFloat(), FadeAccent.toArgb(), host.dp(2))
        alpha = 0.85f
        params.leftMargin = host.savedX(id, defX)
        params.topMargin = host.savedY(id, defY)
        host.add(this, params)
    }

    /** Lights the button up (e.g. "sprint is on"). */
    fun setActive(active: Boolean) {
        background = roundRect(
            if (active) FadeAccent.toArgb() and 0x00FFFFFF or 0xCC000000.toInt() else 0x99000000.toInt(),
            host.dp(14).toFloat(), FadeAccent.toArgb(), host.dp(2)
        )
    }

    fun remove() { host.remove(this) }

    private fun release() {
        if (pressed) { pressed = false; onUp?.invoke() }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX; downY = e.rawY
                startLeft = params.leftMargin; startTop = params.topMargin
                dragging = false
                alpha = 1f
                pressed = true
                onDown?.invoke()
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.rawX - downX
                val dy = e.rawY - downY
                if (!dragging && (abs(dx) > slop || abs(dy) > slop)) {
                    dragging = true
                    release()                       // a drag is not a press: let go of anything held
                }
                if (dragging) {
                    val maxX = (host.width - width).coerceAtLeast(0)
                    val maxY = (host.height - height).coerceAtLeast(0)
                    params.leftMargin = (startLeft + dx).toInt().coerceIn(0, maxX)
                    params.topMargin = (startTop + dy).toInt().coerceIn(0, maxY)
                    layoutParams = params
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                alpha = 0.85f
                if (dragging) host.savePosition(id, params.leftMargin, params.topMargin)
                val tap = !dragging && e.actionMasked == MotionEvent.ACTION_UP
                release()
                if (tap) onTap?.invoke()
            }
        }
        return true
    }
}

/** Nine numbered slots in a row; tap or slide over them to pick a hotbar slot. */
class SlotBar(private val host: GameHost, sizeDp: Int, private val slide: Boolean, private val onPick: (Int) -> Unit) :
    LinearLayout(host.activity) {

    private val slots = List(9) { i ->
        TextView(host.activity).apply {
            text = "${i + 1}"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = (sizeDp / 3f).coerceIn(10f, 18f)
            typeface = Typeface.DEFAULT_BOLD
        }
    }
    private var selected = -1

    init {
        orientation = HORIZONTAL
        val px = host.dp(sizeDp)
        slots.forEach { addView(it, LayoutParams(px, px)) }
        paint(-1)
        host.add(this, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = host.dp(6) })
    }

    private fun paint(sel: Int) {
        slots.forEachIndexed { i, tv ->
            tv.background = roundRect(
                if (i == sel) FadeAccent.toArgb() and 0x00FFFFFF or 0xCC000000.toInt() else 0x80000000.toInt(),
                host.dp(8).toFloat(), Color.WHITE and 0x00FFFFFF or 0x40000000, host.dp(1)
            )
        }
    }

    private fun slotAt(x: Float): Int {
        val w = width.toFloat() / 9f
        return if (w <= 0f) -1 else (x / w).toInt().coerceIn(0, 8)
    }

    private fun pick(i: Int) {
        if (i < 0 || i == selected) return
        selected = i
        paint(i)
        onPick(i)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { selected = -1; pick(slotAt(e.x)) }
            MotionEvent.ACTION_MOVE -> if (slide) pick(slotAt(e.x))
        }
        return true
    }

    fun remove() { host.remove(this) }
}
