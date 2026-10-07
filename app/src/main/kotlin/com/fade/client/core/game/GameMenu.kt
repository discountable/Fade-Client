package com.fade.client.core.game

import android.content.Context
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
import android.widget.TextView
import android.widget.Toast
import androidx.compose.ui.graphics.toArgb
import com.fade.client.R
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.theme.FadeAccent
import com.fade.client.ui.theme.FadeBg
import com.fade.client.ui.theme.FadeDim
import com.fade.client.ui.theme.FadePanel
import com.fade.client.ui.theme.FadePanel2
import java.util.Random

/**
 * Fade's in-game menu, drawn on top of Minecraft:
 *  - a bar of icon buttons at the bottom of the screen (Mods, Friends, hide),
 *  - the Mods panel (search, category filter, grid of tiles with a switch),
 *  - the Friends panel (online / offline, requests, add friend).
 * The bar can be hidden; it then shrinks to the small draggable "F" button.
 */
class GameMenu(private val host: GameHost) {

    private val act = host.activity
    private val accent = FadeAccent.toArgb()
    private val dim = FadeDim.toArgb()
    private val white = Color.WHITE
    private val panelBg = (FadePanel.toArgb() and 0x00FFFFFF) or 0xE6000000.toInt()
    private val cardBg = (FadePanel2.toArgb() and 0x00FFFFFF) or 0xB0000000.toInt()
    private val line = (accent and 0x00FFFFFF) or 0x2E000000
    private val accentSoft = (accent and 0x00FFFFFF) or 0x33000000
    private val accentLine = (accent and 0x00FFFFFF) or 0x77000000
    private val online = 0xFF3DDC84.toInt()

    private val friends = GameFriends(act) { renderFriends() }

    private val fab = DragButton(host, "menu", "F", 40, defX = 8, defY = 70)
    private var bar: LinearLayout? = null
    private var modsBtn: BarButton? = null
    private var friendsBtn: BarButton? = null

    private var modsPanel: LinearLayout? = null
    private var modsGrid: LinearLayout? = null
    private var modsQuery = ""
    private var modsCat: ModuleCategory? = null
    private var chips: LinearLayout? = null

    private var friendsPanel: LinearLayout? = null
    private var friendsList: LinearLayout? = null
    private var friendsCount: TextView? = null
    private var friendsMsg: TextView? = null
    private var friendsQuery = ""

    init {
        fab.onTap = { setBarVisible(true) }
        buildBar()
        setBarVisible(host.flag("bar_visible", true))
        friends.start()
    }

    // ---- Small helpers -----------------------------------------------------------------------

    private fun rr(color: Int, radiusDp: Int, stroke: Int? = null) = GradientDrawable().apply {
        cornerRadius = host.dp(radiusDp).toFloat()
        setColor(color)
        if (stroke != null) setStroke(host.dp(1), stroke)
    }

    private fun text(s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(act).apply {
        text = s; textSize = sp; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

    private fun input(hint: String, onText: ((String) -> Unit)? = null, onDone: ((String) -> Unit)? = null) = EditText(act).apply {
        this.hint = hint
        setHintTextColor(dim); setTextColor(white); textSize = 13f
        isSingleLine = true
        background = rr(cardBg, 10, line)
        setPadding(host.dp(10), 0, host.dp(10), 0)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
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
        addView(text(title, 16f, white, bold = true).apply { letterSpacing = 0.06f }, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (extra != null) addView(extra, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = host.dp(10) })
        addView(squareButton(Ico.Close, 34, onClose), lp(host.dp(34), host.dp(34)))
    }

    private fun swallowTouches(v: View) { v.isClickable = true }

    // ---- Bottom bar --------------------------------------------------------------------------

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

    private fun lit(b: BarButton?, on: Boolean) {
        b?.view?.background = if (on) rr(accentSoft, 10, accentLine) else rr(cardBg, 10, line)
    }

    private fun buildBar() {
        val mods = barButton(Ico.Cube) { toggleMods() }
        val fr = barButton(Ico.Users) { toggleFriends() }
        val hide = barButton(Ico.ChevronDown) { setBarVisible(false) }
        modsBtn = mods; friendsBtn = fr

        val row = LinearLayout(act).apply {
            gravity = Gravity.CENTER
            setPadding(host.dp(6), host.dp(6), host.dp(6), host.dp(6))
            background = rr(panelBg, 14, line)
            swallowTouches(this)
        }
        val gap = host.dp(6)
        row.addView(mods.view, lp(host.dp(44), host.dp(44)).apply { rightMargin = gap })
        row.addView(fr.view, lp(host.dp(44), host.dp(44)).apply { rightMargin = gap })
        row.addView(hide.view, lp(host.dp(44), host.dp(44)))
        host.add(row, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = host.dp(10)
        })
        bar = row
    }

    private fun setBarVisible(visible: Boolean) {
        host.setFlag("bar_visible", visible)
        bar?.visibility = if (visible) View.VISIBLE else View.GONE
        fab.visibility = if (visible) View.GONE else View.VISIBLE
        if (!visible) { hideMods(); hideFriends() }
    }

    // ---- Mods panel --------------------------------------------------------------------------

    private fun toggleMods() { if (modsPanel == null) showMods() else hideMods() }

    private fun showMods() {
        val w = (host.width * 0.36f).toInt().coerceIn(host.dp(270), host.dp(400))
        val r = host.dp(18).toFloat()
        val root = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            swallowTouches(this)
            background = GradientDrawable().apply {
                cornerRadii = floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                setColor(panelBg); setStroke(host.dp(1), line)
            }
            alpha = 0f
        }
        root.addView(header("FADE CLIENT", { hideMods() }))

        val search = input("Search mods…", onText = { modsQuery = it; renderMods() })
        root.addView(search, lp(ViewGroup.LayoutParams.MATCH_PARENT, host.dp(38)).apply { leftMargin = host.dp(14); rightMargin = host.dp(14) })

        val chipRow = LinearLayout(act).apply { setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(4)) }
        chips = chipRow
        root.addView(HorizontalScrollView(act).apply { isHorizontalScrollBarEnabled = false; addView(chipRow) })

        val grid = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(host.dp(14), host.dp(6), host.dp(14), host.dp(14))
        }
        modsGrid = grid
        root.addView(ScrollView(act).apply { addView(grid) }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        host.add(root, FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START))
        modsPanel = root
        lit(modsBtn, true)
        renderChips()
        renderMods()
        root.animate().alpha(1f).setDuration(120).start()
    }

    private fun hideMods() {
        modsPanel?.let { hideKeyboard(it); host.remove(it) }
        modsPanel = null; modsGrid = null; chips = null
        modsQuery = ""
        lit(modsBtn, false)
    }

    private fun renderChips() {
        val row = chips ?: return
        row.removeAllViews()
        val cats = ModuleManager.modules.map { it.category }.distinct().sortedBy { it.ordinal }
        fun chip(label: String, cat: ModuleCategory?) {
            val on = modsCat == cat
            row.addView(text(label, 12f, if (on) FadeBg.toArgb() else white, bold = on).apply {
                gravity = Gravity.CENTER
                setPadding(host.dp(12), host.dp(6), host.dp(12), host.dp(6))
                background = if (on) rr(accent, 12) else rr(0, 12, line)
                setOnClickListener { modsCat = cat; renderChips(); renderMods() }
            }, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = host.dp(6) })
        }
        chip("All", null)
        cats.forEach { chip(it.label, it) }
    }

    private fun renderMods() {
        val grid = modsGrid ?: return
        grid.removeAllViews()
        val q = modsQuery.trim().lowercase()
        val list = ModuleManager.modules.filter {
            (modsCat == null || it.category == modsCat) && (q.isEmpty() || it.name.lowercase().contains(q))
        }
        if (list.isEmpty()) {
            grid.addView(text("No mods match your search.", 13f, dim).apply { gravity = Gravity.CENTER; setPadding(0, host.dp(30), 0, 0) },
                lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            return
        }
        val panelW = modsPanel?.layoutParams?.width ?: host.dp(300)
        val cols = ((panelW - host.dp(28)) / host.dp(92)).coerceAtLeast(2)
        list.chunked(cols).forEach { chunk ->
            val row = LinearLayout(act)
            chunk.forEach { m -> row.addView(tile(m), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(host.dp(4), host.dp(4), host.dp(4), host.dp(4)) }) }
            repeat(cols - chunk.size) { row.addView(View(act), lp(0, 1, 1f).apply { setMargins(host.dp(4), 0, host.dp(4), 0) }) }
            grid.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
    }

    private fun tile(m: Module): View {
        val icon = IconView(act, iconFor(m.id), accent)
        val pill = PillSwitch(act, accent, dim, host.density)
        val tile = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(host.dp(6), host.dp(10), host.dp(6), host.dp(10))
            isClickable = true
        }
        tile.addView(icon, lp(host.dp(28), host.dp(28)))
        tile.addView(text(m.name, 12f, white).apply {
            gravity = Gravity.CENTER; maxLines = 2
        }, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = host.dp(6); bottomMargin = host.dp(8) })
        tile.addView(pill, lp(host.dp(38), host.dp(19)))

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

    /** Tiny on/off switch used on the mod tiles. */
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

    // ---- Friends panel -----------------------------------------------------------------------

    private fun toggleFriends() { if (friendsPanel == null) showFriends() else hideFriends() }

    private fun showFriends() {
        val w = (host.width * 0.30f).toInt().coerceIn(host.dp(240), host.dp(310))
        val r = host.dp(18).toFloat()
        val root = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            swallowTouches(this)
            background = GradientDrawable().apply {
                cornerRadii = floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                setColor(panelBg); setStroke(host.dp(1), line)
            }
            alpha = 0f
        }
        val count = text("", 12f, dim)
        friendsCount = count
        root.addView(header("FRIENDS", { hideFriends() }, count))

        root.addView(input("Search friends…", onText = { friendsQuery = it; renderFriends() }),
            lp(ViewGroup.LayoutParams.MATCH_PARENT, host.dp(38)).apply { leftMargin = host.dp(14); rightMargin = host.dp(14) })

        val list = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(8))
        }
        friendsList = list
        root.addView(ScrollView(act).apply { addView(list) }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val msg = text("", 12f, dim).apply { setPadding(host.dp(14), 0, host.dp(14), host.dp(4)) }
        friendsMsg = msg
        root.addView(msg)

        val add = LinearLayout(act).apply { setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(12)) }
        val name = input("Add friend by name…", onDone = { friends.add(it) })
        add.addView(name, lp(0, host.dp(38), 1f))
        add.addView(text("Add", 12f, FadeBg.toArgb(), bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(host.dp(14), 0, host.dp(14), 0)
            background = rr(accent, 9)
            setOnClickListener {
                friends.add(name.text.toString()); name.setText(""); hideKeyboard(name)
            }
        }, lp(ViewGroup.LayoutParams.WRAP_CONTENT, host.dp(38)).apply { leftMargin = host.dp(8) })
        root.addView(add)

        host.add(root, FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END))
        friendsPanel = root
        lit(friendsBtn, true)
        renderFriends()
        friends.reload()
        root.animate().alpha(1f).setDuration(120).start()
    }

    private fun hideFriends() {
        friendsPanel?.let { hideKeyboard(it); host.remove(it) }
        friendsPanel = null; friendsList = null; friendsCount = null; friendsMsg = null
        friendsQuery = ""
        lit(friendsBtn, false)
    }

    private fun renderFriends() {
        val d = friends.data
        friendsBtn?.badge?.visibility = if (d.incoming.isNotEmpty()) View.VISIBLE else View.GONE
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
        row.addView(col, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        actions.forEachIndexed { i, (label, fn) ->
            val primary = i == 0 && label == "Accept"
            row.addView(text(label, 11f, if (primary) FadeBg.toArgb() else dim, bold = primary).apply {
                gravity = Gravity.CENTER
                setPadding(host.dp(8), host.dp(5), host.dp(8), host.dp(5))
                if (primary) background = rr(accent, 9)
                setOnClickListener { fn() }
            }, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = host.dp(4) })
        }
        row.layoutParams = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = host.dp(6) }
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
        fab.remove()
    }
}
