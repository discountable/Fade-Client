package com.fade.client.core.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/** Small line icons drawn with Canvas (no image files needed). All are designed on a 24x24 grid. */
enum class Ico { Cube, Users, Gear, Search, Close, Bolt, Mouse, Eye, Monitor, Compass, Keys, Chat, List, ChevronDown }

class IconView(context: Context, var icon: Ico, color: Int, private val strokeDp: Float = 1.8f) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        this.color = color
    }

    var tint: Int
        get() = paint.color
        set(v) { paint.color = v; invalidate() }

    override fun onDraw(c: Canvas) {
        val s = minOf(width, height) / 24f
        if (s <= 0f) return
        c.save()
        c.translate((width - 24f * s) / 2f, (height - 24f * s) / 2f)
        c.scale(s, s)
        paint.strokeWidth = strokeDp * resources.displayMetrics.density / s
        draw(c, icon, paint)
        c.restore()
    }

    private fun draw(c: Canvas, i: Ico, p: Paint) {
        val path = Path()
        when (i) {
            Ico.Cube -> {
                path.moveTo(12f, 3f); path.lineTo(20f, 7.5f); path.lineTo(20f, 16.5f); path.lineTo(12f, 21f)
                path.lineTo(4f, 16.5f); path.lineTo(4f, 7.5f); path.close()
                path.moveTo(12f, 12f); path.lineTo(20f, 7.5f)
                path.moveTo(12f, 12f); path.lineTo(12f, 21f)
                path.moveTo(12f, 12f); path.lineTo(4f, 7.5f)
                c.drawPath(path, p)
            }
            Ico.Users -> {
                c.drawCircle(9f, 8f, 3.5f, p)
                path.moveTo(2.5f, 20f); path.cubicTo(2.5f, 15.5f, 5.5f, 14f, 9f, 14f); path.cubicTo(12.5f, 14f, 15.5f, 15.5f, 15.5f, 20f)
                c.drawPath(path, p)
                val p2 = Path()
                p2.moveTo(15.5f, 4.8f); p2.cubicTo(17.8f, 5f, 19f, 6.4f, 19f, 8f); p2.cubicTo(19f, 9.6f, 17.8f, 11f, 15.5f, 11.2f)
                p2.moveTo(17f, 14.2f); p2.cubicTo(19.8f, 14.8f, 21.5f, 16.4f, 21.5f, 20f)
                c.drawPath(p2, p)
            }
            Ico.Gear -> {
                c.drawCircle(12f, 12f, 3.2f, p)
                c.drawCircle(12f, 12f, 7f, p)
                for (k in 0 until 8) {
                    val a = Math.toRadians(k * 45.0)
                    val x1 = 12f + (7f * Math.cos(a)).toFloat(); val y1 = 12f + (7f * Math.sin(a)).toFloat()
                    val x2 = 12f + (9.8f * Math.cos(a)).toFloat(); val y2 = 12f + (9.8f * Math.sin(a)).toFloat()
                    c.drawLine(x1, y1, x2, y2, p)
                }
            }
            Ico.Search -> { c.drawCircle(10.5f, 10.5f, 6.5f, p); c.drawLine(15.3f, 15.3f, 21f, 21f, p) }
            Ico.Close -> { c.drawLine(6f, 6f, 18f, 18f, p); c.drawLine(18f, 6f, 6f, 18f, p) }
            Ico.Bolt -> {
                path.moveTo(13f, 2f); path.lineTo(5f, 13f); path.lineTo(11f, 13f); path.lineTo(10f, 22f)
                path.lineTo(18f, 11f); path.lineTo(12f, 11f); path.close()
                c.drawPath(path, p)
            }
            Ico.Mouse -> { c.drawRoundRect(RectF(6f, 3f, 18f, 21f), 6f, 6f, p); c.drawLine(12f, 7f, 12f, 11f, p) }
            Ico.Eye -> {
                path.moveTo(2f, 12f); path.cubicTo(5f, 6f, 8.5f, 5f, 12f, 5f); path.cubicTo(15.5f, 5f, 19f, 6f, 22f, 12f)
                path.cubicTo(19f, 18f, 15.5f, 19f, 12f, 19f); path.cubicTo(8.5f, 19f, 5f, 18f, 2f, 12f)
                c.drawPath(path, p); c.drawCircle(12f, 12f, 3f, p)
            }
            Ico.Monitor -> {
                c.drawRoundRect(RectF(3f, 5f, 21f, 19f), 2f, 2f, p)
                path.moveTo(8f, 15f); path.lineTo(8f, 10f); path.lineTo(10f, 12f); path.lineTo(12f, 10f); path.lineTo(12f, 15f)
                c.drawPath(path, p)
            }
            Ico.Compass -> {
                c.drawCircle(12f, 12f, 9f, p)
                path.moveTo(15f, 9f); path.lineTo(13f, 15f); path.lineTo(9f, 15f); path.lineTo(11f, 9f); path.close()
                c.drawPath(path, p)
            }
            Ico.Keys -> {
                c.drawRoundRect(RectF(3f, 7f, 21f, 17f), 2f, 2f, p)
                c.drawLine(7f, 12f, 9f, 12f, p); c.drawLine(11f, 12f, 13f, 12f, p); c.drawLine(15f, 12f, 17f, 12f, p)
            }
            Ico.Chat -> {
                path.moveTo(4f, 5f); path.lineTo(20f, 5f); path.lineTo(20f, 16f); path.lineTo(9f, 16f); path.lineTo(4f, 20f); path.close()
                c.drawPath(path, p)
            }
            Ico.List -> { c.drawLine(4f, 7f, 20f, 7f, p); c.drawLine(4f, 12f, 20f, 12f, p); c.drawLine(4f, 17f, 20f, 17f, p) }
            Ico.ChevronDown -> { path.moveTo(6f, 9f); path.lineTo(12f, 15f); path.lineTo(18f, 9f); c.drawPath(path, p) }
        }
    }
}

/** Maps a module to the icon shown on its tile. */
fun iconFor(moduleId: String): Ico = when (moduleId) {
    "ping", "autosprint", "fpsboost" -> Ico.Bolt
    "cps", "cursor" -> Ico.Mouse
    "fps" -> Ico.Monitor
    "zoom", "snaplook", "togglehud" -> Ico.Eye
    "gyro" -> Ico.Compass
    "morebuttons" -> Ico.Keys
    "hotbar" -> Ico.List
    "discordrpc" -> Ico.Chat
    else -> Ico.Cube
}
