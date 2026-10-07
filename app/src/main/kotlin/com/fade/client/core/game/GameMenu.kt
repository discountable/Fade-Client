package com.fade.client.core.game

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.compose.ui.graphics.toArgb
import com.fade.client.R
import com.fade.client.modules.api.BooleanSetting
import com.fade.client.modules.api.ChoiceSetting
import com.fade.client.modules.api.IntSetting
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.theme.FadeBg
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel
import com.fade.client.ui.theme.FadePanel2
import java.util.Random

/**
 * Fade's in-game menu, drawn on top of Minecraft. Nothing here is draggable:
 *  - a fixed bar of icon buttons (Mods, Friends, Settings); its corner is chosen in Settings,
 *  - the left panel with three tabs: Mods (tiles + per-mod settings), Settings, Profiles,
 *  - the right panel with Friends.
 */
class GameMenu(private val host: GameHost) {

    private enum class Tab(val label: String) { Mods("Mods"), Settings("Settings"), Profiles("Profiles") }

    private val act = host.activity
    private val match = ViewGroup.LayoutParams.MATCH_PARENT
    private val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
    private val profiles = GameProfiles(act)
    private val friends = GameFriends(act) { renderFriends() }

    // ---- Look (accent + opacity are user settings) -------------------------------------------
    private val accents = listOf(0xFFA9AEFF.toInt(), 0xFF8FF0C0.toInt(), 0xFFFFA8C8.toInt(), 0xFFFFD48A.toInt())
    private val barSpots = listOf("Bottom center", "Bottom left", "Bottom right", "Top left", "Top right")
    private val accent get() = accents[host.int("accent", 0).coerceIn(0, accents.lastIndex)]
    private val opacity get() = host.int("opacity", 90).coerceIn(30, 100)
    private val dim = FadeDim.toArgb()
    private val white = Color.WHITE
    private val dark = FadeBg.toArgb()
    private val panelBg get() = (FadePanel.toArgb() and 0x00FFFFFF) or ((opacity * 255 / 100) shl 24)
    private val cardBg = (FadePanel2.toArgb() and 0x00FFFFFF) or 0xB0000000.toInt()
    private val line get() = (accent and 0x00FFFFFF) or 0x2E000000
    private val accentSoft get() = (accent and 0x00FFFFFF) or 0x33000000
    private val accentLine get() = (accent and 0x00FFFFFF) or 0x77000000
    private val online = 0xFF3DDC84.toInt()

    // ---- State -------------------------------------------------------------------------------
    private var bar: LinearLayout? = null
    private var modsBtn: BarButton? = null
    private var friendsBtn: BarButton? = null
    private var settingsBtn: BarButton? = null

    private var modsPanel: LinearLayout? = null
    private var tabsRow: LinearLayout? = null
    private var body: LinearLayout? = null
    private var modsGrid: LinearLayout? = null
    private var tab = Tab.Mods
    private var configModule: Module? = null
    private var configChanged = false
    private var modsQuery = ""
    private var modsCat: ModuleCategory? = null

    private var friendsPanel: LinearLayout? = null
    private var friendsList: LinearLayout? = null
    private var friendsCount: TextView? = null
    private var friendsMsg: TextView? = null
    private var friendsQuery = ""

    init {
        buildBar()
        friends.start()
    }

    // ---- Small helpers -----------------------------------------------------------------------

    private fun rr(color: Int, radiusDp: Int, stroke: Int? = null) = GradientDrawable().apply {
        cornerRadius = host.dp(radiusDp).toFloat()
        setColor(color)
        if (stroke != null) setStroke(host.dp(1), stroke)
    }

    private fun panelDrawable(left: Boolean) = GradientDrawable().apply {
        val r = host.dp(18).toFloat()
        cornerRadii = if (left) floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f) else floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
        setColor(panelBg); setStroke(host.dp(1), line)
    }

    private fun text(s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(act).apply {
        text = s; textSize = sp; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
    private fun input(hint: String, initial: String = "", onText: ((String) -> Unit)? = null, onDone: ((String) -> Unit)? = null) = EditText(act).apply {
        this.hint = hint
        setHintTextColor(dim); setTextColor(white); textSize = 13f
        isSingleLine = true
        background = rr(cardBg, 10, line)
        setPadding(host.dp(10), 0, host.dp(10), 0)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
        if (initial.isNotEmpty()) setText(initial)
        if (onText != null) addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { onText(s?.toString().orEmpty()) }
        })
        setOnEditorActionListener { v, id, _ ->
            if (id == EditorInfo.IME_ACTION_DONE) {
                onDone?.invoke(text.toString())
                hideKeyboard(v)
                true
            } else false
        }
    }

    private fun hideKeyboard(v: View) {
        runCatching {
            (act.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(v.windowToken, 0)
            v.clearFocus()
        }
    }

    private fun squareButton(icon: Ico, sizeDp: Int, onClick: () -> Unit) = FrameLayout(act).apply {
        background = rr(cardBg, 10, line)
        isClickable = true
        setOnClickListener { onClick() }
        addView(IconView(act, icon, white), FrameLayout.LayoutParams(host.dp(sizeDp / 2), host.dp(sizeDp / 2), Gravity.CENTER))
    }

    private fun header(title: String, onClose: () -> Unit, extra: View? = null) = LinearLayout(act).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(host.dp(14), host.dp(12), host.dp(14), host.dp(8))
        if (title == "FADE CLIENT") {
            runCatching {
                val d = act.applicationContext.resources.getDrawable(R.drawable.fade_logo, null)
                addView(ImageView(act).apply { setImageDrawable(d) }, lp(host.dp(30), host.dp(30)).apply { rightMargin = host.dp(10) })
            }
        }
        addView(text(title, 16f, white, bold = true).apply { letterSpacing = 0.06f }, lp(0, wrap, 1f))
        if (extra != null) addView(extra, lp(wrap, wrap).apply { rightMargin = host.dp(10) })
        addView(squareButton(Ico.Close, 34, onClose), lp(host.dp(34), host.dp(34)))
    }

    private fun chipRow(options: List<String>, selected: () -> Int, onPick: (Int) -> Unit): HorizontalScrollView {
        val row = LinearLayout(act)
        fun draw() {
            row.removeAllViews()
            options.forEachIndexed { i, o ->
                val on = i == selected()
                row.addView(text(o, 12f, if (on) dark else white, bold = on).apply {
                    gravity = Gravity.CENTER
                    setPadding(host.dp(12), host.dp(6), host.dp(12), host.dp(6))
                    background = if (on) rr(accent, 12) else rr(0, 12, line)
                    setOnClickListener { onPick(i); draw() }
                }, lp(wrap, wrap).apply { rightMargin = host.dp(6) })
            }
        }
        draw()
        return HorizontalScrollView(act).apply { isHorizontalScrollBarEnabled = false; addView(row) }
    }

    private fun seek(lo: Int, hi: Int, value: Int, onChange: (Int) -> Unit) = SeekBar(act).apply {
        this.max = hi - lo
        progress = value - lo
        val tint = ColorStateList.valueOf(accent)
        progressTintList = tint
        thumbTintList = tint
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { if (fromUser) onChange(p + lo) }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }

    private fun card() = LinearLayout(act).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10))
        background = rr(cardBg, 12, line)
    }

    private fun cardParams() = lp(match, wrap).apply { bottomMargin = host.dp(8) }

    private fun sectionTitle(s: String) = text(s, 14f, accent, bold = true).apply { setPadding(host.dp(2), host.dp(10), 0, host.dp(6)) }

    /** Label (+ optional small description) on the left, a small control on the right. */
    private fun inlineRow(label: String, desc: String?, control: View, w: Int, h: Int): LinearLayout {
        val row = card().apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; isClickable = true }
        val col = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        col.addView(text(label, 14f, white))
        if (desc != null) col.addView(text(desc, 11f, dim))
        row.addView(col, lp(0, wrap, 1f))
        row.addView(control, lp(w, h))
        return row
    }

    private fun toggleRow(label: String, desc: String?, get: () -> Boolean, set: (Boolean) -> Unit): View {
        val pill = PillSwitch(act, accent, dim, host.density).apply { on = get() }
        val row = inlineRow(label, desc, pill, host.dp(38), host.dp(19))
        row.setOnClickListener { set(!get()); pill.on = get() }
        return row
    }

    private fun scrolled(content: View): ScrollView = ScrollView(act).apply { addView(content) }

    private fun page(): LinearLayout = LinearLayout(act).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(host.dp(14), host.dp(4), host.dp(14), host.dp(14))
    }

    // ---- Bottom bar (fixed) ------------------------------------------------------------------

    private class BarButton(val view: FrameLayout, val badge: View)

    private fun barButton(icon: Ico, onClick: () -> Unit): BarButton {
        val badge = View(act).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(accent) }
            visibility = View.GONE
        }
        val v = squareButton(icon, 44, onClick).apply {
            addView(badge, FrameLayout.LayoutParams(host.dp(9), host.dp(9), Gravity.TOP or Gravity.END).apply {
                topMargin = host.dp(6); rightMargin = host.dp(6)
            })
        }
        return BarButton(v, badge)
    }

    private fun updateLit() {
        val open = modsPanel != null
        fun set(b: BarButton?, on: Boolean) { b?.view?.background = if (on) rr(accentSoft, 10, accentLine) else rr(cardBg, 10, line) }
        set(modsBtn, open && tab != Tab.Settings)
        set(settingsBtn, open && tab == Tab.Settings)
        set(friendsBtn, friendsPanel != null)
    }

    private fun buildBar() {
        val mods = barButton(Ico.Cube) { if (modsPanel != null && tab != Tab.Settings) hideMods() else openPanel(Tab.Mods) }
        val fr = barButton(Ico.Users) { if (friendsPanel == null) showFriends() else hideFriends() }
        val set = barButton(Ico.Gear) { if (modsPanel != null && tab == Tab.Settings) hideMods() else openPanel(Tab.Settings) }
        modsBtn = mods; friendsBtn = fr; settingsBtn = set

        val row = LinearLayout(act).apply {
            gravity = Gravity.CENTER
            setPadding(host.dp(6), host.dp(6), host.dp(6), host.dp(6))
            background = rr(panelBg, 14, line)
            isClickable = true
        }
        val gap = host.dp(6)
        row.addView(mods.view, lp(host.dp(44), host.dp(44)).apply { rightMargin = gap })
        row.addView(fr.view, lp(host.dp(44), host.dp(44)).apply { rightMargin = gap })
        row.addView(set.view, lp(host.dp(44), host.dp(44)))

        val g = when (host.int("bar_pos", 0)) {
            1 -> Gravity.BOTTOM or Gravity.START
            2 -> Gravity.BOTTOM or Gravity.END
            3 -> Gravity.TOP or Gravity.START
            4 -> Gravity.TOP or Gravity.END
            else -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }
        host.add(row, FrameLayout.LayoutParams(wrap, wrap, g).apply { setMargins(host.dp(10), host.dp(10), host.dp(10), host.dp(10)) })
        bar = row
        renderFriendsBadge()
        updateLit()
    }

    /** Rebuilds the bar and any open panel (after the accent colour or the bar position changed). */
    private fun rebuild() {
        val m = modsPanel != null
        val f = friendsPanel != null
        hideMods(); hideFriends()
        bar?.let { host.remove(it) }
        buildBar()
        if (m) openPanel(tab)
        if (f) showFriends()
    }

    /** Opacity changed: repaint the backgrounds without rebuilding. */
    private fun restyle() {
        modsPanel?.background = panelDrawable(true)
        friendsPanel?.background = panelDrawable(false)
        bar?.background = rr(panelBg, 14, line)
    }

    // ---- Left panel: Mods / Settings / Profiles ----------------------------------------------

    private fun openPanel(t: Tab) {
        tab = t
        configModule = null
        if (modsPanel == null) buildPanel() else { renderTabs(); renderBody() }
        updateLit()
    }

    private fun buildPanel() {
        val w = (host.width * 0.36f).toInt().coerceIn(host.dp(280), host.dp(400))
        val root = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            background = panelDrawable(true)
            alpha = 0f
        }
        root.addView(header("FADE CLIENT", { hideMods() }))
        val tabs = LinearLayout(act).apply { setPadding(host.dp(14), 0, host.dp(14), host.dp(8)) }
        tabsRow = tabs
        root.addView(tabs, lp(match, wrap))
        val b = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        body = b
        root.addView(b, lp(match, 0, 1f))

        host.add(root, FrameLayout.LayoutParams(w, match, Gravity.START))
        modsPanel = root
        bar?.bringToFront()
        renderTabs()
        renderBody()
        root.animate().alpha(1f).setDuration(120).start()
    }

    private fun hideMods() {
        leaveConfig()
        modsPanel?.let { hideKeyboard(it); host.remove(it) }
        modsPanel = null; tabsRow = null; body = null; modsGrid = null
        modsQuery = ""
        updateLit()
    }

    private fun renderTabs() {
        val row = tabsRow ?: return
        row.removeAllViews()
        Tab.values().forEach { t ->
            val on = t == tab
            row.addView(text(t.label, 13f, if (on) dark else white, bold = on).apply {
                gravity = Gravity.CENTER
                setPadding(0, host.dp(7), 0, host.dp(7))
                background = if (on) rr(accent, 12) else rr(0, 12, line)
                setOnClickListener { leaveConfig(); tab = t; renderTabs(); renderBody(); updateLit() }
            }, lp(0, wrap, 1f).apply { rightMargin = host.dp(6) })
        }
    }

    private fun renderBody() {
        val b = body ?: return
        b.removeAllViews()
        modsGrid = null
        val cm = configModule
        when {
            cm != null -> configPage(b, cm)
            tab == Tab.Mods -> modsPage(b)
            tab == Tab.Settings -> settingsPage(b)
            else -> profilesPage(b)
        }
    }

    // -- Mods tab

    private fun modsPage(b: LinearLayout) {
        b.addView(input("Search mods…", initial = modsQuery, onText = { modsQuery = it; renderMods() }),
            lp(match, host.dp(38)).apply { leftMargin = host.dp(14); rightMargin = host.dp(14) })
        val cats = ModuleManager.modules.map { it.category }.distinct().sortedBy { it.ordinal }
        val chips = chipRow(listOf("All") + cats.map { it.label }, { cats.indexOf(modsCat) + 1 }) {
            modsCat = if (it == 0) null else cats[it - 1]
            renderMods()
        }
        b.addView(chips, lp(match, wrap).apply { setMargins(host.dp(14), host.dp(8), host.dp(14), host.dp(4)) })
        val grid = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(host.dp(14), host.dp(6), host.dp(14), host.dp(14))
        }
        modsGrid = grid
        b.addView(scrolled(grid), lp(match, 0, 1f))
        renderMods()
    }

    private fun renderMods() {
        val grid = modsGrid ?: return
        grid.removeAllViews()
        val q = modsQuery.trim().lowercase()
        val list = ModuleManager.modules.filter {
            (modsCat == null || it.category == modsCat) && (q.isEmpty() || it.name.lowercase().contains(q))
        }
        if (list.isEmpty()) {
            grid.addView(text("No mods match your search.", 13f, dim).apply { gravity = Gravity.CENTER; setPadding(0, host.dp(30), 0, 0) }, lp(match, wrap))
            return
        }
        val panelW = modsPanel?.layoutParams?.width ?: host.dp(300)
        val cols = ((panelW - host.dp(28)) / host.dp(92)).coerceAtLeast(2)
        list.chunked(cols).forEach { chunk ->
            val row = LinearLayout(act)
            chunk.forEach { m -> row.addView(tile(m), lp(0, wrap, 1f).apply { setMargins(host.dp(4), host.dp(4), host.dp(4), host.dp(4)) }) }
            repeat(cols - chunk.size) { row.addView(View(act), lp(0, 1, 1f).apply { setMargins(host.dp(4), 0, host.dp(4), 0) }) }
            grid.addView(row, lp(match, wrap))
        }
    }

    private fun tile(m: Module): View {
        val icon = IconView(act, iconFor(m.id), accent)
        val pill = PillSwitch(act, accent, dim, host.density)
        val col = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(host.dp(6), host.dp(10), host.dp(6), host.dp(10))
        }
        col.addView(icon, lp(host.dp(28), host.dp(28)))
        col.addView(text(m.name, 12f, white).apply { gravity = Gravity.CENTER; maxLines = 2 },
            lp(match, wrap).apply { topMargin = host.dp(6); bottomMargin = host.dp(8) })
        col.addView(pill, lp(host.dp(38), host.dp(19)))

        val tile = FrameLayout(act).apply { isClickable = true }
        tile.addView(col, FrameLayout.LayoutParams(match, wrap))
        if (m.settings.isNotEmpty()) {
            val gear = FrameLayout(act).apply {
                isClickable = true
                setOnClickListener { configModule = m; configChanged = false; renderBody() }
                addView(IconView(act, Ico.Gear, dim, 1.6f), FrameLayout.LayoutParams(host.dp(14), host.dp(14), Gravity.CENTER))
            }
            tile.addView(gear, FrameLayout.LayoutParams(host.dp(30), host.dp(30), Gravity.TOP or Gravity.END))
        }

        fun style() {
            val on = m.enabled && !m.requiresLoader
            tile.background = if (on) rr(accentSoft, 14, accentLine) else rr(cardBg, 14, line)
            icon.alpha = if (on) 1f else 0.55f
            pill.on = on
            tile.alpha = if (m.requiresLoader) 0.4f else 1f
        }
        style()
        tile.setOnClickListener {
            if (m.requiresLoader) {
                Toast.makeText(act, "${m.name} needs a native hook — not available yet", Toast.LENGTH_SHORT).show()
            } else {
                ModuleManager.setEnabled(m, !m.enabled)
                style()
            }
        }
        return tile
    }

    // -- Per-mod configuration

    private fun leaveConfig() {
        val m = configModule ?: return
        configModule = null
        // Mods read their settings when they start: restart a running mod so the new values apply.
        if (configChanged && m.enabled && !m.requiresLoader) {
            ModuleManager.setEnabled(m, false, toast = false)
            ModuleManager.setEnabled(m, true, toast = false)
        }
        configChanged = false
    }

    private fun configPage(b: LinearLayout, m: Module) {
        val top = LinearLayout(act).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(host.dp(14), 0, host.dp(14), host.dp(6)) }
        top.addView(text("‹ Back", 13f, accent, bold = true).apply {
            setPadding(0, host.dp(6), host.dp(14), host.dp(6))
            setOnClickListener { leaveConfig(); renderBody() }
        })
        top.addView(text(m.name, 15f, white, bold = true), lp(0, wrap, 1f))
        b.addView(top, lp(match, wrap))

        val list = page()
        list.addView(text(m.description, 12f, dim).apply { setPadding(host.dp(2), 0, 0, host.dp(8)) })
        if (m.requiresLoader) list.addView(text("Needs a native hook — not available yet.", 12f, dim).apply { setPadding(host.dp(2), 0, 0, host.dp(8)) })

        list.addView(toggleRow("Enabled", null, { m.enabled }) { v ->
            if (!m.requiresLoader) ModuleManager.setEnabled(m, v)
        }, cardParams())

        m.settings.forEach { s ->
            when (s) {
                is BooleanSetting -> list.addView(toggleRow(s.label, null, { s.value }) { v -> s.update(v); configChanged = true }, cardParams())
                is IntSetting -> {
                    val label = text("${s.label}: ${s.value}${s.unit}", 14f, white)
                    val c = card()
                    c.addView(label)
                    c.addView(seek(s.range.first, s.range.last, s.value) { v ->
                        s.update(v); configChanged = true
                        label.text = "${s.label}: $v${s.unit}"
                    }, lp(match, wrap).apply { topMargin = host.dp(4) })
                    list.addView(c, cardParams())
                }
                is ChoiceSetting -> {
                    val c = card()
                    c.addView(text(s.label, 14f, white))
                    c.addView(chipRow(s.options, { s.options.indexOf(s.value) }) { i ->
                        s.update(s.options[i]); configChanged = true
                    }, lp(match, wrap).apply { topMargin = host.dp(6) })
                    list.addView(c, cardParams())
                }
                else -> {}
            }
        }
        if (m.settings.isEmpty()) list.addView(text("This mod has no settings.", 13f, dim).apply { setPadding(host.dp(2), host.dp(8), 0, 0) })
        b.addView(scrolled(list), lp(match, 0, 1f))
    }

    // -- Settings tab

    private fun settingsPage(b: LinearLayout) {
        val list = page()
        list.addView(sectionTitle("Appearance"))

        val op = card()
        val opLabel = text("Menu opacity: $opacity%", 14f, white)
        op.addView(opLabel)
        op.addView(seek(30, 100, opacity) { v ->
            host.setInt("opacity", v); opLabel.text = "Menu opacity: $v%"; restyle()
        }, lp(match, wrap).apply { topMargin = host.dp(4) })
        list.addView(op, cardParams())

        val ac = card()
        ac.addView(text("Accent color", 14f, white))
        val sw = LinearLayout(act)
        accents.forEachIndexed { i, c ->
            val selected = host.int("accent", 0) == i
            sw.addView(View(act).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(c)
                    setStroke(host.dp(2), if (selected) Color.WHITE else Color.TRANSPARENT)
                }
                setOnClickListener { host.setInt("accent", i); rebuild() }
            }, lp(host.dp(28), host.dp(28)).apply { rightMargin = host.dp(10) })
        }
        ac.addView(sw, lp(wrap, wrap).apply { topMargin = host.dp(8) })
        list.addView(ac, cardParams())

        list.addView(sectionTitle("Buttons"))
        val pos = card()
        pos.addView(text("Button bar position", 14f, white))
        pos.addView(text("Fixed in place. Pick the corner that does not cover the game or the pause menu.", 11f, dim))
        pos.addView(chipRow(barSpots, { host.int("bar_pos", 0) }) { i -> host.setInt("bar_pos", i); rebuild() },
            lp(match, wrap).apply { topMargin = host.dp(8) })
        list.addView(pos, cardParams())
        b.addView(scrolled(list), lp(match, 0, 1f))
    }

    // -- Profiles tab

    private fun profilesPage(b: LinearLayout) {
        val list = page()
        val add = LinearLayout(act)
        val name = input("New profile name…")
        add.addView(name, lp(0, host.dp(38), 1f))
        add.addView(text("Save current", 12f, dark, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(host.dp(12), 0, host.dp(12), 0)
            background = rr(accent, 9)
            setOnClickListener {
                val n = name.text.toString().trim()
                if (n.isEmpty()) { Toast.makeText(act, "Type a name first", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                hideKeyboard(name)
                profiles.saveCurrent(n)
                renderBody()
            }
        }, lp(wrap, host.dp(38)).apply { leftMargin = host.dp(8) })
        list.addView(add, lp(match, wrap).apply { bottomMargin = host.dp(4) })

        list.addView(sectionTitle("Your profiles"))
        val all = profiles.all()
        if (all.isEmpty()) list.addView(text("No profiles yet. Set up your mods, then save them here.", 13f, dim).apply { setPadding(host.dp(2), host.dp(4), 0, 0) })
        all.forEach { p ->
            val isActive = profiles.active == p.name
            val row = card().apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            if (isActive) row.background = rr(accentSoft, 12, accentLine)
            val col = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
            col.addView(text(if (isActive) "${p.name}  ·  Active" else p.name, 14f, white, bold = true))
            col.addView(text("${p.enabledCount} mods enabled", 11f, dim))
            row.addView(col, lp(0, wrap, 1f))
            if (!isActive) row.addView(text("Load", 12f, dark, bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(host.dp(12), host.dp(6), host.dp(12), host.dp(6))
                background = rr(accent, 9)
                setOnClickListener { profiles.load(p); renderBody(); Toast.makeText(act, "Profile loaded: ${p.name}", Toast.LENGTH_SHORT).show() }
            }, lp(wrap, wrap).apply { leftMargin = host.dp(6) })
            row.addView(text("Delete", 11f, dim).apply {
                gravity = Gravity.CENTER
                setPadding(host.dp(8), host.dp(6), host.dp(8), host.dp(6))
                setOnClickListener { profiles.delete(p.name); renderBody() }
            }, lp(wrap, wrap).apply { leftMargin = host.dp(4) })
            list.addView(row, cardParams())
        }
        b.addView(scrolled(list), lp(match, 0, 1f))
    }

    /** Tiny on/off switch used on the mod tiles and the toggle rows. */
    private class PillSwitch(ctx: Context, private val accent: Int, private val off: Int, private val density: Float) : View(ctx) {
        var on = false
            set(v) { field = v; invalidate() }
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            p.color = if (on) accent else 0x990D0E16.toInt()
            c.drawRoundRect(RectF(0f, 0f, w, h), h / 2, h / 2, p)
            p.color = if (on) Color.WHITE else off
            val r = h / 2 - 3f * density
            val cx = if (on) w - h / 2 else h / 2
            c.drawCircle(cx, h / 2, r, p)
        }
    }

    // ---- Right panel: Friends ----------------------------------------------------------------

    private fun showFriends() {
        val w = (host.width * 0.30f).toInt().coerceIn(host.dp(240), host.dp(310))
        val root = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            background = panelDrawable(false)
            alpha = 0f
        }
        val count = text("", 12f, dim)
        friendsCount = count
        root.addView(header("FRIENDS", { hideFriends() }, count))

        root.addView(input("Search friends…", onText = { friendsQuery = it; renderFriends() }),
            lp(match, host.dp(38)).apply { leftMargin = host.dp(14); rightMargin = host.dp(14) })

        val list = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(8))
        }
        friendsList = list
        root.addView(scrolled(list), lp(match, 0, 1f))

        val msg = text("", 12f, dim).apply { setPadding(host.dp(14), 0, host.dp(14), host.dp(4)) }
        friendsMsg = msg
        root.addView(msg)

        val add = LinearLayout(act).apply { setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(12)) }
        val name = input("Add friend by name…", onDone = { friends.add(it) })
        add.addView(name, lp(0, host.dp(38), 1f))
        add.addView(text("Add", 12f, dark, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(host.dp(14), 0, host.dp(14), 0)
            background = rr(accent, 9)
            setOnClickListener { friends.add(name.text.toString()); name.setText(""); hideKeyboard(name) }
        }, lp(wrap, host.dp(38)).apply { leftMargin = host.dp(8) })
        root.addView(add)

        host.add(root, FrameLayout.LayoutParams(w, match, Gravity.END))
        friendsPanel = root
        bar?.bringToFront()
        updateLit()
        renderFriends()
        friends.reload()
        root.animate().alpha(1f).setDuration(120).start()
    }

    private fun hideFriends() {
        friendsPanel?.let { hideKeyboard(it); host.remove(it) }
        friendsPanel = null; friendsList = null; friendsCount = null; friendsMsg = null
        friendsQuery = ""
        updateLit()
    }

    private fun renderFriendsBadge() {
        friendsBtn?.badge?.visibility = if (friends.data.incoming.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun renderFriends() {
        val d = friends.data
        renderFriendsBadge()
        val list = friendsList ?: return
        list.removeAllViews()
        friendsCount?.text = if (friends.signedIn) "● ${d.friends.count { it.online }} online" else ""
        friendsMsg?.text = friends.message.orEmpty()
        friendsMsg?.visibility = if (friends.message.isNullOrEmpty()) View.GONE else View.VISIBLE

        if (!friends.signedIn) {
            list.addView(text("Sign in from the Fade launcher to see your friends.", 13f, dim).apply { gravity = Gravity.CENTER; setPadding(0, host.dp(30), 0, 0) })
            return
        }
        val q = friendsQuery.trim().lowercase()
        val shown = d.friends.filter { q.isEmpty() || it.username.lowercase().contains(q) }

        if (d.incoming.isNotEmpty()) {
            section(list, "Requests (${d.incoming.size})")
            d.incoming.forEach { n ->
                list.addView(personRow(n, "Wants to be your friend", null,
                    "Accept" to { friends.accept(n) }, "Decline" to { friends.remove(n) }))
            }
        }
        val on = shown.filter { it.online }
        val off = shown.filter { !it.online }
        if (on.isNotEmpty()) {
            section(list, "Online (${on.size})")
            on.forEach { f -> list.addView(personRow(f.username, "Online", true, "Remove" to { friends.remove(f.username) })) }
        }
        if (off.isNotEmpty()) {
            section(list, "Offline (${off.size})")
            off.forEach { f -> list.addView(personRow(f.username, "Offline", false, "Remove" to { friends.remove(f.username) })) }
        }
        if (shown.isEmpty() && d.incoming.isEmpty()) {
            list.addView(text(if (q.isEmpty()) "No friends yet. Add one below." else "No friends found.", 13f, dim)
                .apply { gravity = Gravity.CENTER; setPadding(0, host.dp(30), 0, 0) })
        }
        if (d.outgoing.isNotEmpty()) {
            section(list, "Sent (${d.outgoing.size})")
            d.outgoing.forEach { n -> list.addView(personRow(n, "Pending", null, "Cancel" to { friends.remove(n) })) }
        }
    }

    private fun section(list: LinearLayout, title: String) {
        list.addView(text(title, 12f, dim).apply { setPadding(host.dp(2), host.dp(8), 0, host.dp(4)) })
    }

    private fun personRow(name: String, status: String, isOnline: Boolean?, vararg actions: Pair<String, () -> Unit>): View {
        val row = LinearLayout(act).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(host.dp(10), host.dp(8), host.dp(10), host.dp(8))
            background = rr(cardBg, 12, line)
            if (isOnline == false) alpha = 0.6f
        }
        row.addView(ImageView(act).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageDrawable(head(name))
        }, lp(host.dp(32), host.dp(32)).apply { rightMargin = host.dp(10) })

        val col = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        col.addView(text(name, 13f, white, bold = true).apply { maxLines = 1 })
        col.addView(text(status, 11f, if (isOnline == true) online else dim))
        row.addView(col, lp(0, wrap, 1f))

        actions.forEachIndexed { i, (label, fn) ->
            val primary = i == 0 && label == "Accept"
            row.addView(text(label, 11f, if (primary) dark else dim, bold = primary).apply {
                gravity = Gravity.CENTER
                setPadding(host.dp(8), host.dp(5), host.dp(8), host.dp(5))
                if (primary) background = rr(accent, 9)
                setOnClickListener { fn() }
            }, lp(wrap, wrap).apply { leftMargin = host.dp(4) })
        }
        row.layoutParams = lp(match, wrap).apply { bottomMargin = host.dp(6) }
        return row
    }

    /** A small pixel-art face generated from the name (same look as the mockup). */
    private fun head(name: String): BitmapDrawable {
        val rnd = Random(name.lowercase().hashCode().toLong())
        fun pick(a: IntArray) = a[rnd.nextInt(a.size)]
        val skin = pick(intArrayOf(0xc68e6b, 0xe0ac86, 0xf1c8a5, 0x8d5a3b, 0xa8704c, 0xf4d3b8))
        val hair = pick(intArrayOf(0x2b1b12, 0x4a2f1b, 0xa3722c, 0xd9b45a, 0x1b1b1f, 0x8a2b2b, 0x5b3fa8, 0x2f7a5b))
        val eye = pick(intArrayOf(0x3a5fc8, 0x2f7a4b, 0x5a3a1e, 0x22222a))
        val style = rnd.nextInt(4)
        fun shade(c: Int, d: Int): Int {
            fun f(v: Int) = (v + d).coerceIn(0, 255)
            return Color.rgb(f((c shr 16) and 255), f((c shr 8) and 255), f(c and 255))
        }
        val bmp = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        for (j in 0 until 8) for (i in 0 until 8) {
            var col = skin
            if (j == 0) col = hair
            else if (j == 1) col = if (style == 3 && i in 2..5) skin else hair
            if (j >= 1 && (i == 0 || i == 7) && style <= 1) col = hair
            if (style == 2 && j == 2 && (i < 1 || i > 6)) col = hair
            if (style == 3 && j == 2 && (i < 2 || i > 5)) col = hair
            bmp.setPixel(i, j, shade(col, rnd.nextInt(17) - 8))
        }
        listOf(1 to 4, 2 to 4, 5 to 4, 6 to 4).forEachIndexed { k, (i, j) -> bmp.setPixel(i, j, if (k % 2 == 0) Color.WHITE else (0xFF000000.toInt() or eye)) }
        bmp.setPixel(3, 5, shade(skin, -28)); bmp.setPixel(4, 5, shade(skin, -28))
        bmp.setPixel(3, 6, 0xFF8a4a3a.toInt()); bmp.setPixel(4, 6, 0xFF8a4a3a.toInt())
        bmp.setPixel(2, 6, shade(skin, -18)); bmp.setPixel(5, 6, shade(skin, -18))
        return BitmapDrawable(act.applicationContext.resources, bmp).apply { setFilterBitmap(false) }
    }

    fun destroy() {
        friends.destroy()
        hideMods()
        hideFriends()
        bar?.let { host.remove(it) }
        bar = null
    }
}
