package com.example.vnwidget

import android.Manifest
import android.content.Context
import android.content.Intent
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
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth
import java.time.temporal.ChronoUnit

class ToolsTab(
    private val ui: Ui,
    private val monthProvider: () -> YearMonth,
    private val onSaved: () -> Unit,
    private val askPerms: (Array<String>, () -> Unit) -> Unit
) {
    private val ctx = ui.ctx
    private val prefs = ctx.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
    private val scroll = ScrollView(ctx)

    private class Slider(val min: Int, val sb: SeekBar) {
        fun value(): Int = sb.progress + min
    }

    private val hexes = LinkedHashMap<String, EditText>()
    private val sliders = LinkedHashMap<String, Slider>()
    private val checks = LinkedHashMap<String, CheckBox>()
    private val pickers = LinkedHashMap<String, Pair<Spinner, List<Pair<String, String>>>>()
    private val defaults = mapOf(
        "col_bg1" to "#6EC1F2", "col_bg2" to "#3B82F6",
        "col_clock" to "#0F172A", "col_temp" to "#0F172A", "col_date" to "#0F172A"
    )
    private lateinit var accSpinner: Spinner
    private lateinit var nameEdit: EditText
    private lateinit var latEdit: EditText
    private lateinit var lonEdit: EditText

    private val previewImg = ImageView(ctx)
    private val pvClock = ui.tv("09:59", 46f, Pal.DARK, true)
    private val pvDate = ui.tv("", 15f, Pal.DARK, true)
    private val pvLunar = ui.tv("", 12f, Color.WHITE, true)
    private val pvTemp = ui.tv("☁️ 22°", 34f, Pal.DARK, true)
    private val pvDesc = ui.tv("Nhiều mây • 💧 0%", 12f, Pal.DARK, true)

    private val prayers = listOf(
        "Nam mô A Di Đà Phật! (3 lần)\nCon lạy chín phương Trời, mười phương Chư Phật.\nCon kính lạy Hoàng thiên, Hậu thổ chư vị Tôn thần.\nHôm nay là ngày Rằm / Mùng Một, tín chủ con thành tâm sửa biện hương hoa lễ vật dâng lên trước án, cầu xin phù hộ độ trì cho toàn gia bình an, vạn sự hanh thông.",
        "Nam mô A Di Đà Phật! (3 lần)\nCon kính lạy Hoàng Thiên Hậu Thổ chư vị Tôn thần.\nCon kính lạy Thần Tài vị tiền.\nTín chủ con thành tâm sửa biện hương hoa lễ vật kính mời ngài Thần Tài giáng lâm trước án, phù trì gia đạo hưng long, lộc tài vượng tiến.",
        "Nam mô A Di Đà Phật! (3 lần)\nCon kính lạy Quan Đương niên hành khiển, ngài Bản cảnh Thành hoàng, các ngài Thổ địa, Táo quân, Long mạch Tôn thần.\nNay chọn được ngày lành tháng tốt, tín chủ con thành tâm kính cáo chư vị linh thần cho phép được động thổ khởi công thuận lợi, bình an."
    )

    init {
        val root = ui.col()
        root.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14))
        buildStudio(root)
        buildWedding(root)
        buildCompat(root)
        buildAge(root)
        buildPrayer(root)
        scroll.addView(root)
        updatePreview()
    }

    fun view(): View = scroll

    // ======================================================= STUDIO WIDGET
    private fun hex(key: String): Int =
        Renderer.hexColor(hexes[key]?.text?.toString(), Renderer.hexColor(defaults.getValue(key), Color.BLACK))

    private fun sv(key: String, def: Int): Int = sliders[key]?.value() ?: def

    private fun updatePreview() {
        val dens = ctx.resources.displayMetrics.density
        val border = checks["border"]?.isChecked ?: true
        previewImg.setImageBitmap(Renderer.makeBg(736, 400, hex("col_bg1"), hex("col_bg2"),
            sv("bgop", 90), sv("radius", 26), border, 1030f, dens))
        val sc = sv("scale", 100) / 100f
        val now = LocalDate.now()
        val l = Lunar.convert(now.dayOfMonth, now.monthValue, now.year)
        pvClock.setTextColor(hex("col_clock"))
        pvClock.textSize = sv("clock_sp", 46).toFloat()
        pvDate.text = "${HomeTab.DOW[now.dayOfWeek.value - 1]}, ${now.dayOfMonth} Thg ${now.monthValue}"
        pvDate.setTextColor(hex("col_date"))
        pvDate.textSize = sv("date_sp", 15).toFloat()
        pvLunar.text = " ${l.day}/${l.month} ÂL • ${Lunar.yearCanChi(l.year)} "
        pvLunar.textSize = 12f * sc
        pvTemp.setTextColor(hex("col_temp"))
        pvTemp.textSize = sv("temp_sp", 34).toFloat()
        pvDesc.setTextColor(hex("col_date"))
        pvDesc.textSize = 12f * sc
    }

    private fun hexRow(parent: LinearLayout, key: String, label: String) {
        val r = ui.row()
        r.gravity = Gravity.CENTER_VERTICAL
        r.addView(ui.tv(label, 12f, Pal.SUB, true), ui.params(0, ui.WRAP, 1f))
        val e = ui.input(prefs.getString(key, defaults.getValue(key)) ?: defaults.getValue(key), false)
        e.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { updatePreview() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        hexes[key] = e
        r.addView(e, ui.params(ui.dp(120), ui.WRAP))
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
                updatePreview()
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
        cb.setOnCheckedChangeListener { _, _ -> updatePreview() }
        checks[key] = cb
        ui.put(parent, cb, 0)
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
            updatePreview()
        }
        parent.addView(b, ui.params(ui.dp(32), ui.dp(32), 0f, 0, 0, 0, 8))
    }

    private fun buildStudio(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🎨 Studio Tùy Biến Widget", 15f, Pal.DARK, true))
        c.addView(ui.tv("Dùng chung cho 4 widget: 2x1, 4x1, 4x2, 4x3", 11f, Pal.SUB))

        val stage = FrameLayout(ctx)
        stage.background = ui.rect(Color.parseColor("#1E293B"), 16)
        stage.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10))
        val pv = FrameLayout(ctx)
        previewImg.scaleType = ImageView.ScaleType.FIT_XY
        pv.addView(previewImg, FrameLayout.LayoutParams(ui.MATCH, ui.MATCH))
        val inner = ui.row()
        inner.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12))
        val left = ui.col()
        left.addView(pvClock)
        left.addView(pvDate)
        pvLunar.background = ui.rect(Color.parseColor("#1E293B"), 14)
        left.addView(pvLunar, ui.params(ui.WRAP, ui.WRAP, 0f, 4))
        val right = ui.col()
        right.gravity = Gravity.END
        right.addView(pvTemp, ui.params(ui.WRAP, ui.WRAP))
        right.addView(pvDesc, ui.params(ui.WRAP, ui.WRAP))
        inner.addView(left, ui.params(0, ui.WRAP, 1f))
        inner.addView(right, ui.params(ui.WRAP, ui.WRAP))
        pv.addView(inner, FrameLayout.LayoutParams(ui.MATCH, ui.MATCH))
        stage.addView(pv, FrameLayout.LayoutParams(ui.MATCH, ui.dp(170)))
        ui.put(c, stage, 10)

        ui.put(c, ui.tv("1. Bảng phối màu nhanh (chạm để chọn):", 12f, Pal.SUB, true), 12)
        val pr = ui.row()
        pr.gravity = Gravity.CENTER_VERTICAL
        preset(pr, listOf("#6EC1F2", "#3B82F6", "#0F172A", "#0F172A", "#0F172A"))
        preset(pr, listOf("#FB923C", "#DB2777", "#FFFFFF", "#FEF08A", "#FFFFFF"))
        preset(pr, listOf("#10B981", "#065F46", "#FFFFFF", "#FDE047", "#ECFDF5"))
        preset(pr, listOf("#8B5CF6", "#312E81", "#FFFFFF", "#FDE047", "#E0E7FF"))
        preset(pr, listOf("#0F172A", "#020617", "#FFFFFF", "#38BDF8", "#CBD5E1"))
        preset(pr, listOf("#FFFFFF", "#E2E8F0", "#0F172A", "#EA580C", "#334155"))
        ui.put(c, pr, 6)

        ui.put(c, ui.tv("2. Tự phối màu (mã #RRGGBB):", 12f, Pal.SUB, true), 10)
        hexRow(c, "col_bg1", "Màu nền 1")
        hexRow(c, "col_bg2", "Màu nền 2")
        hexRow(c, "col_clock", "Màu giờ")
        hexRow(c, "col_temp", "Màu nhiệt độ")
        hexRow(c, "col_date", "Màu ngày, âm lịch & chữ")

        ui.put(c, ui.tv("Màu nhấn ngày hôm nay (dải tuần):", 12f, Pal.SUB, true), 10)
        accSpinner = Spinner(ctx)
        accSpinner.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, Renderer.ACC_NAMES)
        accSpinner.setSelection(prefs.getInt("acc", 0).coerceIn(0, Renderer.ACC_NAMES.size - 1))
        ui.put(c, accSpinner, 2)

        ui.put(c, ui.tv("3. Độ đậm, bo góc & cỡ chữ:", 12f, Pal.SUB, true), 12)
        slider(c, "bgop", "Độ đậm / trong suốt nền", 0, 100, 90, "%")
        slider(c, "radius", "Độ bo góc widget", 0, 40, 26, "dp")
        slider(c, "clock_sp", "Cỡ chữ giờ", 22, 70, 46, "sp")
        slider(c, "temp_sp", "Cỡ chữ nhiệt độ", 16, 50, 34, "sp")
        slider(c, "date_sp", "Cỡ chữ ngày tháng", 9, 22, 15, "sp")
        slider(c, "scale", "Tỷ lệ các chữ còn lại", 80, 130, 100, "%")

        ui.put(c, ui.tv("4. Hiển thị:", 12f, Pal.SUB, true), 12)
        check(c, "border", "Viền kính sáng", true)
        check(c, "h24", "Đồng hồ 24 giờ", true)
        check(c, "sec", "Hiện giây", false)
        check(c, "show_greet", "Lời chào theo buổi", true)
        check(c, "show_lunar", "Lịch âm và Can Chi", true)
        check(c, "show_batt", "Pin và nhiệt độ pin", true)
        check(c, "show_week", "Dải lịch tuần", true)
        check(c, "show_extra", "Chỉ số thời tiết (ẩm, gió, UV, cảm giác)", true)

        ui.put(c, ui.tv("5. Vị trí thời tiết:", 12f, Pal.SUB, true), 12)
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

        ui.put(c, ui.tv("6. Ứng dụng mở khi chạm vào widget:", 12f, Pal.SUB, true), 12)
        ui.put(c, ui.tv("Để \"Tự động\" là đúng cho hầu hết máy (Samsung, Xiaomi, Oppo, Realme, Vivo...). Nếu chạm mà mở sai ứng dụng, hãy chọn thủ công.", 10f, Pal.SUB), 2)
        appPicker(c, "Chạm vào giờ → mở:", "app_clock")
        appPicker(c, "Chạm vào thời tiết → mở:", "app_weather")
        appPicker(c, "Chạm vào ngày tháng → mở:", "app_calendar")

        ui.put(c, ui.btn("LƯU TÙY CHỈNH & CẬP NHẬT WIDGET", Pal.INDIGO) { save() }, 14)
        ui.put(c, ui.tv("Sau khi lưu, nhấn giữ màn hình chính → Tiện ích → Lịch Vạn Niên để thêm widget.", 10f, Pal.SUB), 6)
    }

    private fun save() {
        val ed = prefs.edit()
        for ((k, e) in hexes) ed.putString(k, e.text.toString().trim())
        for ((k, s) in sliders) ed.putInt(k, s.value())
        for ((k, cb) in checks) ed.putBoolean(k, cb.isChecked)
        ed.putInt("acc", accSpinner.selectedItemPosition)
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
    }

    private fun appPicker(parent: LinearLayout, label: String, key: String) {
        ui.put(parent, ui.tv(label, 12f, Pal.DARK, true), 8)
        val apps = Links.launcherApps(ctx)
        val names = ArrayList<String>()
        names.add("Tự động (khuyên dùng)")
        for (a in apps) names.add(a.first)
        val sp = Spinner(ctx)
        sp.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, names)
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

    // ======================================================= CƯỚI HỎI
    private fun buildWedding(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("💍 Chọn Ngày Cưới Hỏi, Khai Trương & Động Thổ", 15f, Pal.RED, true))
        val types = listOf("💍 Cưới hỏi", "🏪 Khai trương", "🏠 Động thổ")
        val sp = Spinner(ctx)
        sp.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, types)
        val born = ui.input("1996")
        val r = ui.row()
        r.gravity = Gravity.CENTER_VERTICAL
        r.addView(sp, ui.params(0, ui.WRAP, 1f, 0, 0, 0, 8))
        r.addView(born, ui.params(0, ui.WRAP, 1f))
        ui.put(c, r, 8)
        ui.put(c, ui.tv("Ô bên phải: năm sinh của bạn", 10f, Pal.SUB), 2)
        val list = ui.col()
        ui.put(c, ui.btn("✨ Lọc ngày đẹp trong tháng đang xem", Pal.RED) {
            val by = born.text.toString().toIntOrNull() ?: 1996
            val xungChi = ((by + 8) % 12 + 6) % 12
            val ym = monthProvider()
            list.removeAllViews()
            val bad = listOf(5, 14, 23, 3, 7, 13, 18, 22, 27)
            var count = 0
            list.addView(ui.tv("${types[sp.selectedItemPosition]} • Tháng ${ym.monthValue}/${ym.year} • tuổi ${Lunar.yearCanChi(by)}", 11f, Pal.SUB, true))
            for (d in 1..ym.lengthOfMonth()) {
                val info = Lunar.analyze(d, ym.monthValue, ym.year)
                if (info.isHd && !bad.contains(info.lunar.day) && info.chiD != xungChi) {
                    val t = ui.tv("✅ Dương $d/${ym.monthValue}/${ym.year} (Âm ${info.lunar.day}/${info.lunar.month}) • Ngày ${info.canChiDay} (${info.truc})", 12f, Color.parseColor("#881337"), true)
                    t.background = ui.rect(Pal.RED_L, 12, Color.parseColor("#FECDD3"), 1)
                    t.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8))
                    list.addView(t, ui.params(ui.MATCH, ui.WRAP, 0f, 6))
                    count++
                }
            }
            if (count == 0) list.addView(ui.tv("Không có ngày phù hợp trong tháng này.", 12f, Pal.SUB), ui.params(ui.MATCH, ui.WRAP, 0f, 6))
        }, 8)
        ui.put(c, list, 4)
    }

    // ======================================================= HỢP KHẮC
    private fun buildCompat(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("☯️ Xem Tuổi Tương Hợp & Xung Khắc", 15f, Pal.DARK, true))
        val a = ui.input("1993")
        val b = ui.input("1996")
        val r = ui.row()
        r.addView(a, ui.params(0, ui.WRAP, 1f, 0, 0, 0, 8))
        r.addView(b, ui.params(0, ui.WRAP, 1f))
        ui.put(c, r, 8)
        val res = ui.tv("", 12f, Pal.DARK)
        res.background = ui.rect(Pal.FIELD, 12, Pal.BORDER, 1)
        res.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
        val calc = {
            val y1 = a.text.toString().toIntOrNull() ?: 1993
            val y2 = b.text.toString().toIntOrNull() ?: 1996
            val c1 = Lunar.yearCanChi(y1)
            val c2 = Lunar.yearCanChi(y2)
            val diff = Math.abs(((y1 + 8) % 12) - ((y2 + 8) % 12))
            val rel = when (diff) {
                4, 8 -> "🌟 Tam Hợp (90/100 điểm)"
                6 -> "⚠️ Lục Xung (45/100 điểm)"
                else -> "⚖️ Bình Hòa (75/100 điểm)"
            }
            res.text = "👨 $y1 ($c1) & 👩 $y2 ($c2)\n$rel"
        }
        ui.put(c, ui.btn("☯️ Phân Tích Độ Hợp Khắc", Pal.DARK) { calc() }, 8)
        ui.put(c, res, 8)
        calc()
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

    // ======================================================= VĂN KHẤN
    private fun buildPrayer(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🙏 Văn Khấn Cổ Truyền (Offline)", 15f, Pal.AMBER, true))
        val sp = Spinner(ctx)
        sp.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item,
            listOf("Văn khấn Mùng 1 & Ngày Rằm", "Văn khấn Thần Tài - Thổ Địa", "Văn khấn Động Thổ / Xây Nhà"))
        ui.put(c, sp, 8)
        val txt = ui.tv(prayers[0], 12f, Color.parseColor("#334155"))
        txt.background = ui.rect(Pal.AMBER_L, 12, Color.parseColor("#FDE68A"), 1)
        txt.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
        ui.put(c, txt, 8)
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { txt.text = prayers[pos] }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        ui.put(c, ui.tv("Văn khấn mang tính tham khảo, có thể thay đổi theo phong tục từng gia đình.", 10f, Pal.SUB), 6)
    }
}
