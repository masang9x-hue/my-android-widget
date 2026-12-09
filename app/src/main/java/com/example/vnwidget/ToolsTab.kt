package com.example.vnwidget

import android.Manifest
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.YearMonth
import java.time.temporal.ChronoUnit

class ToolsTab(
    private val ui: Ui,
    private val onSaved: () -> Unit,
    private val askPerms: (Array<String>, () -> Unit) -> Unit
) {
    private val ctx = ui.ctx
    private val prefs = ctx.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
    private val scroll = ScrollView(ctx)

    private class Slider(val min: Int, val sb: SeekBar) {
        fun value(): Int = sb.progress + min
    }

    private class Demo(val title: String, val desc: String, val img: Int, val cls: Class<*>)

    private val hexes = LinkedHashMap<String, EditText>()
    private val sliders = LinkedHashMap<String, Slider>()
    private val checks = LinkedHashMap<String, CheckBox>()
    private val spinners = LinkedHashMap<String, Spinner>()
    private val pickers = LinkedHashMap<String, Pair<Spinner, List<Pair<String, String>>>>()
    private val kindButtons = LinkedHashMap<String, TextView>()
    private val defaults = mapOf(
        "col_bg1" to "#6EC1F2", "col_bg2" to "#3B82F6",
        "col_clock" to "#0F172A", "col_temp" to "#0F172A", "col_date" to "#0F172A",
        "col_foot" to "#FFFFFF", "col_border" to "#FFFFFF"
    )
    private val palette = listOf(
        "#FFFFFF", "#F1F5F9", "#CBD5E1", "#64748B", "#1E293B", "#0F172A", "#000000", "#7F1D1D",
        "#FDE047", "#FBBF24", "#F97316", "#EF4444", "#E11D48", "#EC4899", "#D946EF", "#8B5CF6",
        "#6366F1", "#3B82F6", "#0EA5E9", "#06B6D4", "#14B8A6", "#10B981", "#22C55E", "#84CC16",
        "#FEF3C7", "#FECACA", "#FBCFE8", "#E0E7FF", "#BAE6FD", "#A7F3D0", "#BBF7D0", "#D9F99D"
    )
    private lateinit var nameEdit: EditText
    private lateinit var latEdit: EditText
    private lateinit var lonEdit: EditText

    private var ready = false
    private var previewKind: String = prefs.getString("preview_kind", "4x3") ?: "4x3"
    private val previewHost = FrameLayout(ctx)
    private val galleryBox = ui.col()
    private var galleryShown = false

    private val themes = listOf(
        Theme("Sáng", listOf("#FFFFFF", "#E2E8F0", "#0F172A", "#EA580C", "#334155", "#CBD5E1", "#0F172A"), 95, 1, 80, 1, 40, 8),
        Theme("Tối", listOf("#26262C", "#0B0B10", "#FFFFFF", "#FDE047", "#E2E8F0", "#FFFFFF", "#FFFFFF"), 96, 1, 18, 1, 40, 10),
        Theme("Trong suốt", listOf("#FFFFFF", "#FFFFFF", "#FFFFFF", "#FDE047", "#FFFFFF", "#FFFFFF", "#FFFFFF"), 16, 1, 45, 1, 40, 14),
        Theme("Kính lỏng", listOf("#FFFFFF", "#A5B4FC", "#FFFFFF", "#FDE047", "#FFFFFF", "#FFFFFF", "#FFFFFF"), 30, 2, 85, 2, 70, 18)
    )

    init {
        val root = ui.col()
        root.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14))
        buildStudio(root)
        buildGallery(root)
        buildAge(root)
        scroll.addView(root)
        ready = true
        try { renderPreview() } catch (e: Exception) { }

    }

    fun view(): View = scroll

    /** Thư viện widget dựng xem trước khá nặng nên chỉ dựng khi người dùng mở tab Tiện ích lần đầu. */
    fun onShow() {
        if (galleryShown) return
        galleryShown = true
        try { renderGallery() } catch (e: Exception) { }
    }

    // ======================================================= STUDIO WIDGET
    private fun withA(c: Int, a: Int): Int = (a shl 24) or (c and 0x00FFFFFF)

    private fun hex(key: String): Int =
        Renderer.hexColor(hexes[key]?.text?.toString(), Renderer.hexColor(defaults.getValue(key), Color.BLACK))

    private fun sv(key: String, def: Int): Int = sliders[key]?.value() ?: def
    private fun spin(key: String, def: Int): Int = spinners[key]?.selectedItemPosition ?: def
    private fun chk(key: String, def: Boolean): Boolean = checks[key]?.isChecked ?: def

    private fun styleNow(): Renderer.Style =
        Renderer.applyMood(spin("mood", 0), prefs.getString("wjson", null), LocalTime.now().hour, styleRaw())

    private fun styleRaw(): Renderer.Style = Renderer.Style(
        bg1 = hex("col_bg1"), bg2 = hex("col_bg2"), clock = hex("col_clock"), temp = hex("col_temp"), text = hex("col_date"),
        opacity = sv("bgop", 90), radius = maxOf(sv("radius", 26), Renderer.minRadiusDp(ctx)),
        borderStyle = spin("border_style", 2), borderW = sv("border_w", 2), borderColor = hex("col_border"),
        borderAlpha = sv("border_alpha", 70), glow = sv("border_glow", 50),
        clockSp = sv("clock_sp", 46), tempSp = sv("temp_sp", 34), dateSp = sv("date_sp", 15), scale = sv("scale", 100),
        footColor = hex("col_foot"), footAlpha = sv("foot_alpha", 35)
    )

    private fun pv(text: CharSequence, sp: Float, color: Int, bold: Boolean = false): TextView =
        ui.tv(text, sp, color, bold)

    private fun panel(content: View, s: Renderer.Style, h: Int): FrameLayout {
        val f = FrameLayout(ctx)
        val img = ImageView(ctx)
        img.scaleType = ImageView.ScaleType.FIT_XY
        img.setImageBitmap(Renderer.makeRound(640, h, s.footColor, s.footAlpha, 16, 1000f, ctx.resources.displayMetrics.density))
        f.addView(img, FrameLayout.LayoutParams(ui.MATCH, ui.MATCH))
        f.addView(content, FrameLayout.LayoutParams(ui.MATCH, ui.WRAP))
        return f
    }

    private fun previewContent(kind: String, s: Renderer.Style): View {
        val sc = s.scale / 100f
        val sub = withA(s.text, 190)
        val lt = LocalTime.now()
        val time = String.format("%02d:%02d", lt.hour, lt.minute)
        val today = LocalDate.now()
        val l = Lunar.convert(today.dayOfMonth, today.monthValue, today.year)
        val lunarTxt = "${l.day}/${l.month} ÂL • ${Lunar.yearCanChi(l.year)}"
        val dateTxt = "${HomeTab.DOW[today.dayOfWeek.value - 1]}, ${today.dayOfMonth} Thg ${today.monthValue}"

        if (kind == "2x1") {
            val row = ui.row()
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(ui.dp(10), 0, ui.dp(10), 0)
            val left = ui.col()
            left.addView(pv(time, s.clockSp * 0.65f, s.clock, true))
            left.addView(pv("${today.dayOfMonth}/${today.monthValue} • ${l.day}/${l.month} ÂL", s.dateSp * 0.7f, s.text, true))
            row.addView(left, ui.params(0, ui.WRAP, 1f))
            row.addView(pv("☁️", 16f, s.temp), ui.params(ui.WRAP, ui.WRAP, 0f, 0, 0, 0, 3))
            row.addView(pv("22°", s.tempSp * 0.7f, s.temp, true), ui.params(ui.WRAP, ui.WRAP))
            return row
        }
        if (kind == "4x1") {
            val row = ui.row()
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(ui.dp(14), 0, ui.dp(14), 0)
            row.addView(pv(time, s.clockSp * 0.75f, s.clock, true), ui.params(ui.WRAP, ui.WRAP, 0f, 0, 0, 0, 12))
            val mid = ui.col()
            mid.addView(pv(dateTxt, s.dateSp * 0.85f, s.text, true))
            mid.addView(pv(lunarTxt, 10f * sc, sub))
            row.addView(mid, ui.params(0, ui.WRAP, 1f))
            row.addView(pv("☁️", 20f, s.temp), ui.params(ui.WRAP, ui.WRAP, 0f, 0, 0, 0, 4))
            row.addView(pv("22°", s.tempSp * 0.8f, s.temp, true), ui.params(ui.WRAP, ui.WRAP))
            return row
        }

        val col = ui.col()
        col.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12))
        val top = ui.row()
        val left = ui.col()
        if (chk("show_greet", true)) left.addView(pv("Chào buổi sáng", 13f * sc, sub, true))
        left.addView(pv(time, s.clockSp.toFloat(), s.clock, true))
        left.addView(pv(dateTxt, s.dateSp.toFloat(), s.text, true))
        if (chk("show_lunar", true)) {
            val ch = pv(" $lunarTxt ", 12f * sc, Color.WHITE, true)
            ch.background = ui.rect(Color.parseColor("#1E293B"), 14)
            left.addView(ch, ui.params(ui.WRAP, ui.WRAP, 0f, 3))
        }
        top.addView(left, ui.params(0, ui.WRAP, 1f))
        val right = ui.col()
        right.gravity = Gravity.END
        val tr = ui.row()
        tr.gravity = Gravity.CENTER_VERTICAL
        tr.addView(pv("☁️", 30f * sc, s.temp))
        tr.addView(pv("23°", s.tempSp.toFloat(), s.temp, true))
        right.addView(tr, ui.params(ui.WRAP, ui.WRAP))
        right.addView(pv("Nhiều mây • 💧 16%", 12f * sc, s.text, true), ui.params(ui.WRAP, ui.WRAP))
        right.addView(pv("📍 Nênh • ↑24° ↓17°", 11f * sc, sub), ui.params(ui.WRAP, ui.WRAP))
        if (chk("show_extra", true)) {
            val ex = pv("Ẩm 71% • Gió 6 km/h\nCảm giác 25° • UV 5", 10f * sc, sub)
            ex.gravity = Gravity.END
            right.addView(ex, ui.params(ui.WRAP, ui.WRAP))
        }
        if (chk("show_batt", true)) {
            val bt = pv(" 🔋 71% • 32.0°C ", 11f * sc, s.text, true)
            bt.background = ui.rect(Color.parseColor("#33FFFFFF"), 12)
            right.addView(bt, ui.params(ui.WRAP, ui.WRAP, 0f, 3))
        }
        top.addView(right, ui.params(ui.WRAP, ui.WRAP))
        col.addView(top, ui.params(ui.MATCH, ui.WRAP))

        if (chk("show_week", true)) {
            val wk = ui.row()
            val acc = Color.parseColor(Renderer.ACC_COLORS[spin("acc", 0).coerceIn(0, Renderer.ACC_COLORS.size - 1)])
            val names = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
            for (i in 0..6) {
                val d = today.plusDays((i - (today.dayOfWeek.value - 1)).toLong())
                val ld = Lunar.convert(d.dayOfMonth, d.monthValue, d.year).day
                val isToday = d == today
                val sun = i == 6
                val cell = ui.col()
                cell.gravity = Gravity.CENTER_HORIZONTAL
                cell.setPadding(0, ui.dp(3), 0, ui.dp(3))
                if (isToday) cell.background = ui.rect(acc, 14)
                val c0 = if (isToday) Color.WHITE else if (sun) Color.parseColor("#DC2626") else sub
                val c1 = if (isToday) Color.WHITE else if (sun) Color.parseColor("#DC2626") else s.text
                cell.addView(pv(names[i], 10f * sc, c0, true))
                cell.addView(pv(d.dayOfMonth.toString(), 17f * sc, c1, true))
                cell.addView(pv(ld.toString(), 9f * sc, if (isToday) Color.WHITE else sub))
                wk.addView(cell, ui.params(0, ui.WRAP, 1f, 0, 0, 1, 1))
            }
            col.addView(wk, ui.params(ui.MATCH, ui.WRAP, 0f, 6))
        }

        if (kind == "4x3") {
            val mode = spin("foot_mode", 2)
            val both = mode == 2
            if (mode == 0 || both) {
                val fr = ui.row()
                fr.setPadding(ui.dp(6), ui.dp(6), ui.dp(6), ui.dp(6))
                val ics = arrayOf("☁️", "⛅", "☁️")
                val temps = arrayOf("17°/24°", "20°/27°", "21°/28°")
                val rain = arrayOf("16%", "84%", "79%")
                for (i in 0..2) {
                    val dcol = ui.col()
                    dcol.gravity = Gravity.CENTER_HORIZONTAL
                    val lbl = if (i == 0) "H.NAY" else HomeTab.DOW[today.plusDays(i.toLong()).dayOfWeek.value - 1].let { n ->
                        if (n == "Chủ Nhật") "CN" else "THỨ " + (today.plusDays(i.toLong()).dayOfWeek.value + 1)
                    }
                    if (both) {
                        dcol.addView(pv("$lbl ${ics[i]}", 10f * sc, sub, true))
                    } else {
                        dcol.addView(pv(lbl, 10f * sc, sub, true))
                        dcol.addView(pv(ics[i], 16f * sc, s.text))
                        dcol.addView(pv("💧${rain[i]}", 10f * sc, s.text, true))
                    }
                    dcol.addView(pv(temps[i], 12f * sc, s.text, true))
                    fr.addView(dcol, ui.params(0, ui.WRAP, 1f))
                }
                col.addView(panel(fr, s, 150), ui.params(ui.MATCH, ui.WRAP, 0f, 6))
            }
            if (mode == 1 || both) {
                val a = Renderer.aqiInfo(62)
                val ac = ui.col()
                ac.gravity = Gravity.CENTER_HORIZONTAL
                ac.setPadding(ui.dp(10), ui.dp(5), ui.dp(10), ui.dp(5))
                if (both) {
                    ac.addView(pv("${a.first} AQI 62 • ${a.second} • PM2.5 18 µg/m³", 11f * sc, s.text, true))
                } else {
                    ac.addView(pv("${a.first} Chất lượng không khí: ${a.second} (AQI 62)", 11f * sc, s.text, true))
                    ac.addView(pv("PM2.5 18 µg/m³ • PM10 31 µg/m³", 10f * sc, sub))
                    if (chk("aqi_advice", true)) ac.addView(pv(a.third, 10f * sc, sub))
                }
                col.addView(panel(ac, s, if (both) 70 else 130), ui.params(ui.MATCH, ui.WRAP, 0f, 6))
            }
            if (mode == 4) {
                val info = Lunar.analyze(today.dayOfMonth, today.monthValue, today.year)
                val gc = ui.col()
                gc.gravity = Gravity.CENTER_HORIZONTAL
                gc.setPadding(ui.dp(10), ui.dp(5), ui.dp(10), ui.dp(5))
                gc.addView(pv("⏰ " + Lunar.gioHdText(info.chiD, lt.hour), 11f * sc, s.text, true))
                gc.addView(pv("🧭 Hỷ Thần: ${info.hy} • 💰 Tài Thần: ${info.tai}", 10f * sc, sub))
                col.addView(panel(gc, s, 130), ui.params(ui.MATCH, ui.WRAP, 0f, 6))
            }
        }
        return col
    }

    private fun fxPreviewKind(): String {
        if (!chk("fx_on", true)) return "none"
        return Fx.demoKind(spin("fx_demo", 0)) ?: Fx.kindFromPrefs(prefs)
    }

    private fun renderPreview() {
        if (!ready) return
        val s = styleNow()
        val dens = ctx.resources.displayMetrics.density
        val screenDp = ctx.resources.displayMetrics.widthPixels / dens
        val full = minOf(344f, screenDp - 28f - 28f - 20f)
        val kind = previewKind
        val wDp = if (kind == "2x1") full / 2f - 4f else full
        val hDp = when (kind) { "4x3" -> wDp * 0.85f; "4x2" -> wDp * 0.55f; "4x1" -> wDp * 0.28f; else -> wDp * 0.57f }
        previewHost.removeAllViews()
        val sz = Renderer.bgSize(kind)
        val frame = FrameLayout(ctx)
        val img = ImageView(ctx)
        img.scaleType = ImageView.ScaleType.FIT_XY
        img.setImageBitmap(Renderer.makeBg(sz.first, sz.second, s, sz.third, dens))
        frame.addView(img, FrameLayout.LayoutParams(ui.MATCH, ui.MATCH))
        val fxKind = fxPreviewKind()
        if (fxKind != "none") {
            val fw = sz.first / 2
            val fh = sz.second / 2
            val rPx = s.radius * dens * (fw.toFloat() / sz.third)
            val inset = if (Fx.fade(fxKind)) 0 else (0.3f * s.radius * dens + 3f * dens).toInt()
            frame.addView(Fx.previewView(ctx, fxKind, fw, fh, sv("fx_alpha", 70), Fx.isLightBg(s.bg1, s.bg2),
                rPx, sv("fx_soft", 50), inset), FrameLayout.LayoutParams(ui.MATCH, ui.MATCH))
        }
        frame.addView(previewContent(kind, s), FrameLayout.LayoutParams(ui.MATCH, ui.MATCH))
        previewHost.addView(frame, FrameLayout.LayoutParams(ui.dp(wDp.toInt()), ui.dp(hDp.toInt()), Gravity.CENTER))
    }

    private fun updateKindButtons() {
        for ((k, t) in kindButtons) {
            if (k == previewKind) {
                t.setTextColor(Color.WHITE)
                t.background = ui.rect(Pal.INDIGO, 12)
            } else {
                t.setTextColor(Pal.SUB)
                t.background = ui.rect(Pal.FIELD, 12, Pal.BORDER, 1)
            }
        }
    }

    private fun pickColor(title: String, key: String) {
        val box = ui.col()
        box.setPadding(ui.dp(14), ui.dp(10), ui.dp(14), ui.dp(4))
        val dialog = AlertDialog.Builder(ctx).setTitle(title).setView(box).setNegativeButton("Đóng", null).create()
        for (r in 0 until 4) {
            val row = ui.row()
            for (i in 0 until 8) {
                val hx = palette[r * 8 + i]
                val sw = View(ctx)
                sw.background = ui.rect(Color.parseColor(hx), 8, Pal.LINE, 1)
                sw.setOnClickListener {
                    hexes[key]?.setText(hx)
                    dialog.dismiss()
                }
                row.addView(sw, ui.params(0, ui.dp(34), 1f, 3, 3, 3, 3))
            }
            box.addView(row, ui.params(ui.MATCH, ui.WRAP))
        }
        dialog.show()
    }

    private fun colorRow(parent: LinearLayout, key: String, label: String) {
        val r = ui.row()
        r.gravity = Gravity.CENTER_VERTICAL
        r.addView(ui.tv(label, 12f, Pal.SUB, true), ui.params(0, ui.WRAP, 1f))
        val sw = View(ctx)
        val def = defaults.getValue(key)
        val e = ui.input(prefs.getString(key, def) ?: def, false)
        e.textSize = 13f
        fun paint() {
            sw.background = ui.rect(Renderer.hexColor(e.text.toString(), Color.GRAY), 8, Pal.LINE, 1)
        }
        paint()
        e.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                paint()
                renderPreview()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        sw.setOnClickListener { pickColor(label, key) }
        hexes[key] = e
        r.addView(sw, ui.params(ui.dp(34), ui.dp(34), 0f, 0, 0, 0, 8))
        r.addView(e, ui.params(ui.dp(104), ui.WRAP))
        ui.put(parent, r, 6)
    }

    private fun slider(parent: LinearLayout, key: String, label: String, min: Int, max: Int, def: Int, unit: String) {
        val tv = ui.tv("", 12f, Pal.SUB, true)
        val sb = SeekBar(ctx)
        sb.max = max - min
        sb.progress = prefs.getInt(key, def).coerceIn(min, max) - min
        tv.text = "$label: ${sb.progress + min}$unit"
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, fromUser: Boolean) {
                tv.text = "$label: ${v + min}$unit"
                renderPreview()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        sliders[key] = Slider(min, sb)
        ui.put(parent, tv, 8)
        ui.put(parent, sb, 0)
    }

    private fun check(parent: LinearLayout, key: String, label: String, def: Boolean) {
        val cb = CheckBox(ctx)
        cb.text = label
        cb.setTextColor(Pal.DARK)
        cb.isChecked = prefs.getBoolean(key, def)
        cb.setOnCheckedChangeListener { _, _ -> renderPreview() }
        checks[key] = cb
        ui.put(parent, cb, 0)
    }

    private fun spinner(parent: LinearLayout, key: String, label: String, options: List<String>, def: Int) {
        ui.put(parent, ui.tv(label, 12f, Pal.SUB, true), 8)
        val sp = ui.spinner(options)
        sp.setSelection(prefs.getInt(key, def).coerceIn(0, options.size - 1))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { renderPreview() }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        spinners[key] = sp
        ui.put(parent, sp, 2)
    }

    private fun preset(parent: LinearLayout, vals: List<String>) {
        val g = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor(vals[0]), Color.parseColor(vals[1])))
        g.shape = GradientDrawable.OVAL
        g.setStroke(ui.dp(1), Pal.LINE)
        val b = View(ctx)
        b.background = g
        b.setOnClickListener {
            val keys = listOf("col_bg1", "col_bg2", "col_clock", "col_temp", "col_date")
            for (i in keys.indices) hexes[keys[i]]?.setText(vals[i])
            renderPreview()
        }
        parent.addView(b, ui.params(ui.dp(32), ui.dp(32), 0f, 0, 0, 0, 8))
    }

    /** Phối sẵn bộ màu widget theo mệnh ngũ hành (người dùng bấm LƯU để áp dụng). */
    fun applyElementTheme(hanh: String) {
        val vals = Feng.theme(hanh)
        val keys = listOf("col_bg1", "col_bg2", "col_clock", "col_temp", "col_date")
        for (i in keys.indices) hexes[keys[i]]?.setText(vals[i])
        renderPreview()
    }

    private fun section(parent: LinearLayout, text: String) {
        ui.put(parent, ui.tv(text, 12f, Pal.INDIGO, true), 16)
    }

    private fun buildStudio(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🎨 Studio Tùy Biến Widget", 15f, Pal.DARK, true))
        c.addView(ui.tv("Chạm 2x1 / 4x1 / 4x2 / 4x3 để xem mô phỏng từng kích thước (dữ liệu mẫu).", 11f, Pal.SUB))

        val kinds = ui.row()
        for (k in listOf("2x1", "4x1", "4x2", "4x3")) {
            val t = ui.tv(k, 13f, Pal.SUB, true)
            t.gravity = Gravity.CENTER
            t.setPadding(0, ui.dp(9), 0, ui.dp(9))
            t.setOnClickListener {
                previewKind = k
                prefs.edit().putString("preview_kind", k).apply()
                updateKindButtons()
                renderPreview()
            }
            kindButtons[k] = t
            kinds.addView(t, ui.params(0, ui.WRAP, 1f, 0, 0, 3, 3))
        }
        ui.put(c, kinds, 8)
        updateKindButtons()

        val stage = FrameLayout(ctx)
        stage.background = ui.rect(Color.parseColor("#1E293B"), 16)
        stage.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10))
        stage.addView(previewHost, FrameLayout.LayoutParams(ui.MATCH, ui.WRAP, Gravity.CENTER))
        ui.put(c, stage, 10)

        section(c, "1. Bảng phối màu nhanh (chạm để chọn)")
        val pr = ui.row()
        pr.gravity = Gravity.CENTER_VERTICAL
        preset(pr, listOf("#6EC1F2", "#3B82F6", "#0F172A", "#0F172A", "#0F172A"))
        preset(pr, listOf("#FB923C", "#DB2777", "#FFFFFF", "#FEF08A", "#FFFFFF"))
        preset(pr, listOf("#10B981", "#065F46", "#FFFFFF", "#FDE047", "#ECFDF5"))
        preset(pr, listOf("#8B5CF6", "#312E81", "#FFFFFF", "#FDE047", "#E0E7FF"))
        preset(pr, listOf("#0F172A", "#020617", "#FFFFFF", "#38BDF8", "#CBD5E1"))
        preset(pr, listOf("#FFFFFF", "#E2E8F0", "#0F172A", "#EA580C", "#334155"))
        ui.put(c, pr, 6)

        section(c, "2. Màu sắc (chạm ô màu để chọn, hoặc gõ mã #RRGGBB)")
        colorRow(c, "col_bg1", "Màu nền 1")
        colorRow(c, "col_bg2", "Màu nền 2")
        colorRow(c, "col_clock", "Màu giờ")
        colorRow(c, "col_temp", "Màu nhiệt độ")
        colorRow(c, "col_date", "Màu ngày, âm lịch & chữ")
        spinner(c, "acc", "Màu nhấn ngày hôm nay (dải tuần)", Renderer.ACC_NAMES, 0)

        section(c, "3. Viền & hiệu ứng kính mờ")
        spinner(c, "border_style", "Kiểu viền", listOf("Không viền", "Viền mảnh", "Kính mờ", "Đổ bóng"), 2)
        colorRow(c, "col_border", "Màu viền")
        slider(c, "border_w", "Độ dày viền", 1, 8, 2, "dp")
        slider(c, "border_alpha", "Độ sáng viền", 0, 100, 70, "%")
        slider(c, "border_glow", "Độ đổ bóng / mờ kính", 0, 100, 50, "%")

        section(c, "4. Hàng chân widget 4x3 (dưới dải tuần)")
        spinner(c, "foot_mode", "Nội dung hàng chân", listOf("📅 Dự báo 3 ngày", "🍃 Chất lượng không khí + lời khuyên", "Cả hai (gọn)", "Ẩn", "⏰ Giờ Hoàng đạo & hướng xuất hành"), 2)
        colorRow(c, "col_foot", "Màu nền hàng chân")
        slider(c, "foot_alpha", "Độ đậm nền hàng chân", 0, 100, 35, "%")
        check(c, "aqi_advice", "Kèm lời khuyên (khi chọn \"Chất lượng không khí\")", true)

        section(c, "5. Độ đậm, bo góc & cỡ chữ")
        slider(c, "bgop", "Độ đậm / trong suốt nền", 0, 100, 90, "%")
        slider(c, "radius", "Độ bo góc widget", 0, 40, 26, "dp")
        ui.put(c, ui.tv("Lưu ý: Android/One UI tự bo tối thiểu góc widget, nên bo quá nhỏ sẽ được nâng lên mức tối thiểu để không mất viền ở bốn góc.", 10f, Pal.SUB), 2)
        slider(c, "clock_sp", "Cỡ chữ giờ", 22, 70, 46, "sp")
        slider(c, "temp_sp", "Cỡ chữ nhiệt độ", 16, 50, 34, "sp")
        slider(c, "date_sp", "Cỡ chữ ngày tháng", 9, 22, 15, "sp")
        slider(c, "scale", "Tỷ lệ các chữ còn lại", 80, 130, 100, "%")

        section(c, "6. Phông chữ số (giờ & nhiệt độ)")
        spinner(c, "font_clock", "Phông giờ (chung cho mọi widget)", Fonts.NAMES, 0)
        spinner(c, "font_temp", "Phông nhiệt độ (chung cho mọi widget)", Fonts.NAMES, 0)
        ui.put(c, ui.tv("Mỗi kiểu widget trong Thư viện có thể chọn phông riêng. LCD 7 đoạn thay cho DSEG7/Digital-7; Rỗng ruột, Khung 3D, Neon là phông tự tạo. Khung xem trước ở trên dùng phông mặc định, hãy xem phông thật trong Thư viện bên dưới.", 10f, Pal.SUB), 4)

        section(c, "7. Hiệu ứng thời tiết trên nền widget")
        check(c, "fx_on", "Bật hiệu ứng (mưa rơi, tuyết rơi, mây trôi, sương mù)", true)
        slider(c, "fx_alpha", "Độ đậm hiệu ứng", 20, 100, 70, "%")
        slider(c, "fx_soft", "Độ mềm viền hiệu ứng (bo góc theo widget)", 0, 100, 50, "%")
        spinner(c, "fx_demo", "Xem thử trong khung mô phỏng", Fx.NAMES, 0)
        ui.put(c, ui.tv("Mưa nhỏ: hạt mịn, rơi chậm • Mưa to: vệt lớn, rơi nhanh • Báo tuyết: bông tuyết rơi • Có mây: mây trôi. Chỉ chạy khi widget đang hiện trên màn hình chính, tắt đi nếu muốn tiết kiệm pin.", 10f, Pal.SUB), 4)

        section(c, "8. Hiển thị")
        check(c, "h24", "Đồng hồ 24 giờ", true)
        check(c, "sec", "Hiện giây", false)
        check(c, "show_greet", "Lời chào theo buổi", true)
        check(c, "show_lunar", "Lịch âm và Can Chi", true)
        check(c, "show_batt", "Pin và nhiệt độ pin", true)
        check(c, "show_week", "Dải lịch tuần", true)
        check(c, "show_extra", "Chỉ số thời tiết (ẩm, gió, UV, cảm giác)", true)

        section(c, "9. Vị trí thời tiết")
        check(c, "auto_gps", "📍 Tự động lấy vị trí GPS để cập nhật thời tiết", false)
        ui.put(c, ui.btn("📍 Lấy vị trí hiện tại ngay", Pal.GREEN) { fetchGps() }, 6)
        ui.put(c, ui.btn("🛰️ Cho phép cập nhật vị trí nền (Luôn cho phép)", Pal.INDIGO_L, Pal.INDIGO) { askBackground() }, 6)
        ui.put(c, ui.tv("Mẹo: chọn \"Luôn cho phép\" để widget tự đổi thời tiết khi bạn di chuyển. Nếu không cấp, vị trí sẽ được cập nhật mỗi khi bạn mở ứng dụng.", 10f, Pal.SUB), 4)
        nameEdit = ui.input(prefs.getString("name", "Nênh") ?: "Nênh", false)
        latEdit = ui.input(prefs.getString("lat", "21.2383") ?: "21.2383", false)
        lonEdit = ui.input(prefs.getString("lon", "106.1427") ?: "106.1427", false)
        latEdit.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        lonEdit.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        ui.put(c, nameEdit, 4)
        val ll = ui.row()
        ll.addView(latEdit, ui.params(0, ui.WRAP, 1f, 0, 0, 0, 6))
        ll.addView(lonEdit, ui.params(0, ui.WRAP, 1f))
        ui.put(c, ll, 6)

        section(c, "10. Ứng dụng mở khi chạm vào widget")
        ui.put(c, ui.tv("Để \"Tự động\" là đúng cho hầu hết máy (Samsung, Xiaomi, Oppo, Realme, Vivo...). Nếu chạm mà mở sai ứng dụng, hãy chọn thủ công.", 10f, Pal.SUB), 2)
        appPicker(c, "Chạm vào giờ → mở:", "app_clock")
        appPicker(c, "Chạm vào thời tiết → mở:", "app_weather")
        appPicker(c, "Chạm vào ngày tháng → mở:", "app_calendar")

        ui.put(c, ui.btn("LƯU TÙY CHỈNH & CẬP NHẬT WIDGET", Pal.INDIGO) { save() }, 14)
        ui.put(c, ui.tv("Sau khi lưu, widget trên màn hình chính sẽ tự đổi. Chưa có widget? Xem Thư viện Widget bên dưới.", 10f, Pal.SUB), 6)
    }

    private fun save() {
        val ed = prefs.edit()
        for ((k, e) in hexes) ed.putString(k, e.text.toString().trim())
        for ((k, s) in sliders) ed.putInt(k, s.value())
        for ((k, cb) in checks) ed.putBoolean(k, cb.isChecked)
        for ((k, sp) in spinners) ed.putInt(k, sp.selectedItemPosition)
        ed.putString("name", nameEdit.text.toString().trim())
        ed.putString("lat", latEdit.text.toString().trim())
        ed.putString("lon", lonEdit.text.toString().trim())
        ed.putLong("last", 0L)
        for ((k, v) in pickers) {
            val pos = v.first.selectedItemPosition
            ed.putString(k, if (pos <= 0) "" else v.second[pos - 1].second)
        }
        ed.apply()
        Renderer.updateAll(ctx)
        BaseWidget.refreshAll(ctx)
        onSaved()
        ui.toast("✅ Đã lưu giao diện & cập nhật Widget!")
        renderGallery()
    }

    // ======================================================= THƯ VIỆN WIDGET
    private fun pin(cls: Class<*>) {
        val mgr = AppWidgetManager.getInstance(ctx)
        if (Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(ctx, cls), null, null)
        } else {
            ui.toast("Launcher chưa hỗ trợ thêm trực tiếp. Hãy nhấn giữ màn hình chính → Tiện ích → Lịch Vạn Niên.")
        }
    }

    private class Theme(val name: String, val hex: List<String>, val bgop: Int, val bStyle: Int,
                        val bAlpha: Int, val bW: Int, val bGlow: Int, val fAlpha: Int)


    private fun setSlider(key: String, value: Int) {
        val s = sliders[key] ?: return
        s.sb.progress = (value - s.min).coerceIn(0, s.sb.max)
    }

    private fun applyTheme(th: Theme) {
        val keys = listOf("col_bg1", "col_bg2", "col_clock", "col_temp", "col_date", "col_border", "col_foot")
        for (i in keys.indices) hexes[keys[i]]?.setText(th.hex[i])
        setSlider("bgop", th.bgop)
        setSlider("border_alpha", th.bAlpha)
        setSlider("border_w", th.bW)
        setSlider("border_glow", th.bGlow)
        setSlider("foot_alpha", th.fAlpha)
        spinners["border_style"]?.setSelection(th.bStyle)
        spinners["mood"]?.setSelection(0)
        prefs.edit().putInt("mood", 0).apply()
        save()
    }

    private class Item(val title: String, val desc: String, val size: String, val cls: Class<*>,
                       val key: String?, val hasClock: Boolean, val hasTemp: Boolean, val rv: () -> RemoteViews)

    private fun preview(rv: RemoteViews, wDp: Int, hDp: Int): View {
        val dens = ctx.resources.displayMetrics.density
        val screenDp = ctx.resources.displayMetrics.widthPixels / dens
        val avail = minOf(344f, screenDp - 28f - 28f - 20f)
        val k = if (wDp > avail) avail / wDp else 1f
        val holder = FrameLayout(ctx)
        val inner = FrameLayout(ctx)
        try {
            val v = rv.apply(ctx, inner)
            inner.addView(v, FrameLayout.LayoutParams(ui.MATCH, ui.MATCH))
        } catch (e: Exception) {
            inner.addView(ui.tv("Không xem trước được", 11f, Color.WHITE), FrameLayout.LayoutParams(ui.WRAP, ui.WRAP, Gravity.CENTER))
        }
        inner.pivotX = 0f
        inner.pivotY = 0f
        inner.scaleX = k
        inner.scaleY = k
        holder.addView(inner, FrameLayout.LayoutParams(ui.dp(wDp), ui.dp(hDp)))
        val box = FrameLayout(ctx)
        box.addView(holder, FrameLayout.LayoutParams(ui.dp((wDp * k).toInt()), ui.dp((hDp * k).toInt()), Gravity.CENTER_HORIZONTAL))
        return box
    }

    private fun fontPicker(parent: LinearLayout, label: String, prefKey: String, refresh: () -> Unit) {
        ui.put(parent, ui.tv(label, 11f, Pal.SUB, true), 6)
        val sp = ui.spinner(listOf("Theo cài đặt chung") + Fonts.NAMES)
        sp.setSelection(prefs.getInt(prefKey, 0).coerceIn(0, Fonts.COUNT))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos != prefs.getInt(prefKey, 0)) {
                    prefs.edit().putInt(prefKey, pos).apply()
                    Renderer.updateAll(ctx)
                    BaseWidget.refreshAll(ctx)
                    refresh()
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        ui.put(parent, sp, 2)
    }

    private fun addItem(item: Item, fontKey: String, showFonts: Boolean) {
        val stage = ui.col()
        stage.gravity = Gravity.CENTER_HORIZONTAL
        stage.background = ui.rect(Color.parseColor("#1E293B"), 16)
        stage.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8))
        val dims = if (item.size == "2x1") Pair(165, 90) else if (item.size == "4x1") Pair(343, 90) else Tpl.sizeDp(item.size)
        val fill = {
            stage.removeAllViews()
            try {
                stage.addView(preview(item.rv(), dims.first, dims.second), ui.params(ui.MATCH, ui.WRAP))
            } catch (e: Throwable) {
                stage.addView(ui.tv("Không xem trước được (${e.javaClass.simpleName})", 11f, Color.WHITE))
            }
        }
        fill()
        ui.put(galleryBox, stage, 14)
        ui.put(galleryBox, ui.tv("${item.title}  •  ${item.size}", 13f, Pal.DARK, true), 6)
        ui.put(galleryBox, ui.tv(item.desc, 11f, Pal.SUB), 0)
        if (showFonts && item.hasClock) fontPicker(galleryBox, "Phông giờ của kiểu này", "fc_$fontKey") { fill() }
        if (showFonts && item.hasTemp) fontPicker(galleryBox, "Phông nhiệt độ của kiểu này", "ft_$fontKey") { fill() }
        ui.put(galleryBox, ui.btn("➕ Thêm vào màn hình", Pal.INDIGO_L, Pal.INDIGO) { pin(item.cls) }, 8)
    }

    private fun renderGallery() {
        if (!ready || !galleryShown) return
        galleryBox.removeAllViews()
        galleryBox.addView(ui.tv("NHÓM CỔ ĐIỂN – KÉO GIÃN TỰ DO (2x1 · 4x1 · 4x2 · 4x3)", 11f, Pal.INDIGO, true))
        val fam = listOf(
            Triple("2x1", "Gọn: giờ, ngày âm lịch và nhiệt độ.", Widget2x1::class.java),
            Triple("4x1", "Dải ngang: giờ lớn, ngày, âm lịch Can Chi, thời tiết.", Widget4x1::class.java),
            Triple("4x2", "Cân bằng: giờ, âm lịch, thời tiết và dải tuần.", Widget4x2::class.java),
            Triple("4x3", "Đầy đủ: thêm dự báo, chất lượng không khí, giờ Hoàng đạo.", Widget4x3::class.java)
        )
        for ((i, f) in fam.withIndex()) {
            val kind = f.first
            addItem(Item("Cổ điển", f.second, kind, f.third, "classic", i == 0, i == 0) {
                Renderer.build(ctx, Renderer.layoutFor(kind), kind)
            }, "classic", i == 0)
        }
        galleryBox.addView(ui.tv("CÁC KIỂU KHÁC", 11f, Pal.INDIGO, true), ui.params(ui.MATCH, ui.WRAP, 0f, 22))
        for (t in Tpl.ALL) {
            addItem(Item(t.name, t.desc, t.size, t.cls, t.key, t.hasClock, t.hasTemp) { Tpl.build(ctx, t.key) }, t.key, true)
        }
    }

    private fun buildGallery(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🧩 Thư viện Widget – chọn để đặt", 15f, Pal.DARK, true))
        c.addView(ui.tv("Ảnh xem trước là widget thật (dùng màu, phông, hiệu ứng và dữ liệu hiện tại). Chạm \"Thêm vào màn hình\" để đặt.", 11f, Pal.SUB))
        ui.put(c, ui.tv("Giao diện chung cho mọi widget:", 12f, Pal.SUB, true), 10)
        val chips = ui.row()
        for (th in themes) {
            chips.addView(ui.btn(th.name, Pal.INDIGO_L, Pal.INDIGO) { applyTheme(th) }, ui.params(0, ui.WRAP, 1f, 0, 0, 3, 3))
        }
        ui.put(c, chips, 6)
        spinner(c, "mood", "Tâm trạng thời tiết (nền và hiệu ứng tự đổi theo trời)", Renderer.MOOD_NAMES, 0)
        spinners["mood"]?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos != prefs.getInt("mood", 0)) {
                    prefs.edit().putInt("mood", pos).apply()
                    Renderer.updateAll(ctx)
                    BaseWidget.refreshAll(ctx)
                    renderPreview()
                    renderGallery()
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        ui.put(c, galleryBox, 4)
    }

    private fun appPicker(parent: LinearLayout, label: String, key: String) {
        ui.put(parent, ui.tv(label, 12f, Pal.DARK, true), 8)
        val apps = Links.launcherApps(ctx)
        val names = ArrayList<String>()
        names.add("Tự động (khuyên dùng)")
        for (a in apps) names.add(a.first)
        val sp = ui.spinner(names)
        val cur = prefs.getString(key, "") ?: ""
        val idx = apps.indexOfFirst { it.second == cur }
        sp.setSelection(if (idx >= 0) idx + 1 else 0)
        pickers[key] = Pair(sp, apps)
        ui.put(parent, sp, 2)
    }

    // ======================================================= GPS
    fun reloadLocation() {
        nameEdit.setText(prefs.getString("name", "Nênh") ?: "Nênh")
        latEdit.setText(prefs.getString("lat", "21.2383") ?: "21.2383")
        lonEdit.setText(prefs.getString("lon", "106.1427") ?: "106.1427")
    }

    private fun fetchGps() {
        val perms = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        askPerms(perms) {
            if (!Gps.hasForeground(ctx)) {
                ui.toast("Chưa được cấp quyền vị trí")
            } else {
                ui.toast("Đang lấy vị trí…")
                Gps.current(ctx) { loc ->
                    if (loc == null) {
                        ui.toast("Không lấy được vị trí. Hãy bật Vị trí (GPS) trong cài đặt máy.")
                    } else {
                        Thread {
                            Gps.applyLocation(ctx, loc, true)
                            Handler(Looper.getMainLooper()).post {
                                reloadLocation()
                                Renderer.updateAll(ctx)
                                BaseWidget.refreshAll(ctx)
                                onSaved()
                                ui.toast("✅ Đã cập nhật thời tiết theo vị trí hiện tại")
                            }
                        }.start()
                    }
                }
            }
        }
    }

    private fun askBackground() {
        val perms = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        askPerms(perms) {
            if (!Gps.hasForeground(ctx)) {
                ui.toast("Cần cấp quyền vị trí trước")
            } else if (Build.VERSION.SDK_INT >= 29) {
                askPerms(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                    if (Gps.hasBackground(ctx)) ui.toast("✅ Đã cho phép cập nhật vị trí nền")
                    else ui.toast("Hãy vào Cài đặt > Ứng dụng > Lịch Vạn Niên > Quyền > Vị trí > chọn \"Luôn cho phép\"")
                }
            } else {
                ui.toast("Thiết bị này không cần cấp quyền nền")
            }
        }
    }

    // ======================================================= TÍNH TUỔI
    private fun buildAge(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🎂 Tính Tuổi & Sinh Nhật", 15f, Pal.DARK, true))
        c.addView(ui.tv("Nhập ngày, tháng, năm sinh (dương lịch)", 11f, Pal.SUB))
        val eD = ui.input("1")
        val eM = ui.input("1")
        val eY = ui.input("2000")
        ui.threeInputs(c, eD, eM, eY)
        val res = ui.tv("", 12f, Pal.DARK)
        res.background = ui.rect(Pal.FIELD, 12, Pal.BORDER, 1)
        res.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
        ui.put(c, ui.btn("Tính tuổi", Pal.INDIGO) {
            val d = eD.text.toString().toIntOrNull()
            val m = eM.text.toString().toIntOrNull()
            val y = eY.text.toString().toIntOrNull()
            val born = if (d != null && m != null && y != null) {
                try { LocalDate.of(y, m, d) } catch (e: Exception) { null }
            } else null
            val today = LocalDate.now()
            if (born == null || born.isAfter(today)) {
                res.text = "Ngày sinh không hợp lệ."
            } else {
                val per = Period.between(born, today)
                var next = born.withYear(today.year)
                if (next.isBefore(today)) next = born.withYear(today.year + 1)
                val left = ChronoUnit.DAYS.between(today, next)
                val info = Lunar.analyze(born.dayOfMonth, born.monthValue, born.year)
                res.text = "🎂 ${per.years} tuổi ${per.months} tháng ${per.days} ngày\n" +
                    "Sinh nhật tới: ${next.dayOfMonth}/${next.monthValue}/${next.year} (còn $left ngày)\n" +
                    "Âm lịch: ${info.lunar.day}/${info.lunar.month}/${info.lunar.year} • Tuổi ${info.canChiYear} • ${info.napAm}"
            }
        }, 8)
        ui.put(c, res, 8)
    }
}
