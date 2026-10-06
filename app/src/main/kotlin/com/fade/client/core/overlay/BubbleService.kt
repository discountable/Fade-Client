package com.fade.client.core.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.fade.client.R
import com.fade.client.modules.ModuleRegistry
import com.fade.client.modules.api.Module
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel
import com.fade.client.ui.theme.FadePanel2
import kotlin.math.abs

/**
 * Floating bubble drawn over the game. Tap it to open a panel with every module and a switch for each.
 * It is a foreground service so Android keeps it alive while Minecraft is in front.
 */
class BubbleService : Service() {

    companion object {
        @Volatile var running = false
            private set

        private const val CHANNEL = "fade_bubble"
        private const val NOTIF_ID = 1001
        private const val ACTION_STOP = "com.fade.client.STOP_BUBBLE"
        private const val PREFS = "fade_bubble"

        fun canDraw(ctx: Context): Boolean = Settings.canDrawOverlays(ctx)

        /** Starts the bubble. Returns false when the overlay permission is missing. */
        fun start(ctx: Context): Boolean {
            if (!canDraw(ctx)) return false
            ContextCompat.startForegroundService(ctx, Intent(ctx, BubbleService::class.java))
            return true
        }

        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, BubbleService::class.java)) }

        /** Opens the system screen where the user allows "Display over other apps". */
        fun requestPermission(ctx: Context) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())

    private var bubble: ImageView? = null
    private var bubbleLp: WindowManager.LayoutParams? = null
    private var panel: LinearLayout? = null
    private var panelLp: WindowManager.LayoutParams? = null
    private var pingText: TextView? = null
    private val switches = mutableMapOf<String, Switch>()
    private var syncing = false

    private var cpsLabel: TextView? = null
    private var cpsLp: WindowManager.LayoutParams? = null
    private var cpsCatcher: View? = null
    private var cpsPos = ""
    private val taps = ArrayDeque<Long>()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        // Android requires startForeground() after every startForegroundService(), so always call it.
        startAsForeground()
        if (!running) {
            if (!canDraw(this)) { stopSelf(); return START_NOT_STICKY }
            running = true
            wm = getSystemService(WINDOW_SERVICE) as WindowManager
            ModuleManager.attachService(this)
            addBubble()
            handler.post(tick)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        if (running) {
            removePanel()
            removeCps()
            bubble?.let { safeRemove(it) }
            bubble = null
            running = false
            ModuleManager.detachService()
        }
        super.onDestroy()
    }

    // ---- Foreground notification -------------------------------------------------------------

    private fun startAsForeground() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Module bubble", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(
            this, 0, Intent(this, BubbleService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentTitle("Fade Client")
            .setContentText("Module bubble is active")
            .setOngoing(true)
            .addAction(0, "Close bubble", stop)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIF_ID, notif, type)
    }

    // ---- Bubble ------------------------------------------------------------------------------

    private fun overlayParams(w: Int, h: Int, flags: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }

    private fun addBubble() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val size = dp(52)
        val view = ImageView(this).apply {
            setImageResource(R.drawable.fade_logo)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(FadePanel.toArgb())
                setStroke(dp(2), FadeAccent.toArgb())
            }
            alpha = 0.92f
        }
        val lp = overlayParams(
            size, size,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        ).apply {
            x = prefs.getInt("x", dp(12))
            y = prefs.getInt("y", dp(120))
        }

        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        view.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = lp.x; startY = lp.y; moved = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) moved = true
                    if (moved) {
                        lp.x = (startX + dx.toInt()).coerceAtLeast(0)
                        lp.y = (startY + dy.toInt()).coerceAtLeast(0)
                        wm.updateViewLayout(v, lp)
                        positionPanel()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) prefs.edit().putInt("x", lp.x).putInt("y", lp.y).apply() else togglePanel()
                    true
                }
                else -> false
            }
        }
        try { wm.addView(view, lp) } catch (_: Exception) { stopSelf(); return }
        bubble = view
        bubbleLp = lp
    }

    // ---- Panel with every module -------------------------------------------------------------

    private fun togglePanel() { if (panel == null) showPanel() else removePanel() }

    private fun label(text: String, sp: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = sp; setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun showPanel() {
        val white = Color.WHITE
        val dim = FadeDim.toArgb()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(FadePanel.toArgb())
                setStroke(dp(1), FadePanel2.toArgb())
            }
        }

        // Header: title, live ping, close
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("Fade Client", 15f, white, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
        pingText = label("", 12f, dim).also { header.addView(it) }
        header.addView(label("  ✕", 16f, dim).apply { setOnClickListener { stopSelf() } })
        root.addView(header)

        // Module rows
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        switches.clear()
        ModuleManager.modules.forEach { m -> list.addView(moduleRow(m, white, dim)) }
        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, dp(230)).apply { topMargin = dp(8) })

        val lp = overlayParams(
            dp(300), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        panel = root
        panelLp = lp
        positionPanel()
        try { wm.addView(root, lp) } catch (_: Exception) { panel = null; panelLp = null }
    }

    private fun moduleRow(m: Module, white: Int, dim: Int): View {
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(m.name, 14f, white, bold = true))
        texts.addView(label(if (m.requiresLoader) "Applies in-game with the loader" else m.description, 11f, dim))
        row.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))

        val sw = Switch(this).apply {
            isChecked = m.enabled
            val accent = FadeAccent.toArgb()
            val off = FadePanel2.toArgb()
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(accent, dim))
            trackTintList = ColorStateList(states, intArrayOf(accent and 0x00FFFFFF or 0x66000000, off))
            setOnCheckedChangeListener { _, checked -> if (!syncing) ModuleManager.setEnabled(m, checked) }
        }
        switches[m.id] = sw
        row.addView(sw)
        return row
    }

    private fun positionPanel() {
        val b = bubbleLp ?: return
        val p = panelLp ?: return
        val view = panel ?: return
        val screenW = resources.displayMetrics.widthPixels
        val gap = dp(8)
        var x = b.x + dp(52) + gap
        if (x + p.width > screenW) x = (b.x - p.width - gap).coerceAtLeast(0)
        p.x = x
        p.y = b.y
        try { wm.updateViewLayout(view, p) } catch (_: Exception) { /* not attached yet */ }
    }

    private fun removePanel() {
        panel?.let { safeRemove(it) }
        panel = null; panelLp = null; pingText = null
        switches.clear()
    }

    // ---- CPS overlay (counts screen taps; works without the loader) --------------------------

    private fun gravityFor(position: String) = when (position) {
        "Top left" -> Gravity.TOP or Gravity.START
        "Bottom left" -> Gravity.BOTTOM or Gravity.START
        "Bottom right" -> Gravity.BOTTOM or Gravity.END
        else -> Gravity.TOP or Gravity.END
    }

    private fun addCps() {
        val catcher = object : View(this) {
            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.action == MotionEvent.ACTION_OUTSIDE) taps.addLast(SystemClock.uptimeMillis())
                return false
            }
        }
        val catcherLp = overlayParams(
            1, 1,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        )
        val text = label("0 CPS", 14f, Color.WHITE, bold = true).apply {
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(FadePanel.toArgb() and 0x00FFFFFF or 0xCC000000.toInt())
            }
        }
        val pos = ModuleRegistry.cps.position.value
        val lp = overlayParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        ).apply { gravity = gravityFor(pos); x = dp(12); y = dp(12) }
        try {
            wm.addView(catcher, catcherLp)
            wm.addView(text, lp)
        } catch (_: Exception) {
            safeRemove(catcher); safeRemove(text); return
        }
        cpsCatcher = catcher; cpsLabel = text; cpsLp = lp; cpsPos = pos
        taps.clear()
    }

    private fun removeCps() {
        cpsCatcher?.let { safeRemove(it) }
        cpsLabel?.let { safeRemove(it) }
        cpsCatcher = null; cpsLabel = null; cpsLp = null
        ModuleRegistry.cps.cps = 0
    }

    // ---- Periodic refresh --------------------------------------------------------------------

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return

            // CPS overlay follows the module switch and its position setting.
            val cpsMod = ModuleRegistry.cps
            if (cpsMod.enabled && cpsLabel == null) addCps()
            else if (!cpsMod.enabled && cpsLabel != null) removeCps()
            cpsLabel?.let { tv ->
                val now = SystemClock.uptimeMillis()
                while (taps.isNotEmpty() && now - taps.first() > 1000) taps.removeFirst()
                cpsMod.cps = taps.size
                tv.text = "${taps.size} CPS"
                val pos = cpsMod.position.value
                if (pos != cpsPos) {
                    cpsPos = pos
                    cpsLp?.let { it.gravity = gravityFor(pos); try { wm.updateViewLayout(tv, it) } catch (_: Exception) {} }
                }
            }

            // Keep the panel in sync with changes made from the app.
            if (panel != null) {
                val ping = ModuleRegistry.ping
                pingText?.text = if (ping.enabled) ping.pingMs?.let { "$it ms" } ?: "— ms" else ""
                syncing = true
                ModuleManager.modules.forEach { m ->
                    switches[m.id]?.let { if (it.isChecked != m.enabled) it.isChecked = m.enabled }
                }
                syncing = false
            }
            handler.postDelayed(this, 100)
        }
    }

    private fun safeRemove(v: View) {
        try { wm.removeView(v) } catch (_: Exception) {}
    }
}
