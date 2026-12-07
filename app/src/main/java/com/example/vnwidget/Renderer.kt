package com.example.vnwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject
import java.util.Calendar

object Renderer {
    private val DOW = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")

    val ACC_NAMES = listOf("Cam", "Đỏ", "Xanh lá", "Xanh dương", "Tím", "Hồng")
    val ACC_COLORS = listOf("#F97316", "#EF4444", "#22C55E", "#3B82F6", "#8B5CF6", "#EC4899")
    private val ACC = listOf(R.drawable.bg_acc0, R.drawable.bg_acc1, R.drawable.bg_acc2,
        R.drawable.bg_acc3, R.drawable.bg_acc4, R.drawable.bg_acc5)

    /** Toàn bộ kiểu dáng widget (dùng chung cho widget thật và khung xem trước trong app). */
    data class Style(
        val bg1: Int, val bg2: Int, val clock: Int, val temp: Int, val text: Int,
        val opacity: Int, val radius: Int,
        val borderStyle: Int, val borderW: Int, val borderColor: Int, val borderAlpha: Int, val glow: Int,
        val clockSp: Int, val tempSp: Int, val dateSp: Int, val scale: Int,
        val footColor: Int, val footAlpha: Int
    )

    private class Target(val cls: Class<*>, val layout: Int, val kind: String)

    private val TARGETS = listOf(
        Target(Widget4x3::class.java, R.layout.widget_4x3, "4x3"),
        Target(Widget4x2::class.java, R.layout.widget_4x2, "4x2"),
        Target(Widget4x1::class.java, R.layout.widget_4x1, "4x1"),
        Target(Widget2x1::class.java, R.layout.widget_2x1, "2x1")
    )

    fun layoutFor(kind: String): Int = when (kind) {
        "4x3" -> R.layout.widget_4x3
        "4x2" -> R.layout.widget_4x2
        "4x1" -> R.layout.widget_4x1
        else -> R.layout.widget_2x1
    }

    /** Chọn kiểu giao diện theo kích thước thực tế (dp) khi người dùng kéo giãn widget. */
    fun kindFor(p: SharedPreferences, wDp: Int, hDp: Int, fallback: String): String {
        if (wDp <= 0 || hDp <= 0) return fallback
        val week = p.getBoolean("show_week", true)
        val t3 = if (week) 215 else 205
        val t2 = if (week) 140 else 115
        return when {
            wDp < 200 -> "2x1"
            hDp >= t3 -> "4x3"
            hDp >= t2 -> "4x2"
            else -> "4x1"
        }
    }

    fun updateAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        val p = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        for (t in TARGETS) {
            for (id in m.getAppWidgetIds(ComponentName(c, t.cls))) {
                val o = m.getAppWidgetOptions(id)
                val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                val kind = kindFor(p, w, h, t.kind)
                m.updateAppWidget(id, build(c, layoutFor(kind), kind))
            }
        }
        for (t in Tpl.ALL) {
            for (wid in m.getAppWidgetIds(ComponentName(c, t.cls))) {
                m.updateAppWidget(wid, Tpl.build(c, t.key))
            }
        }
    }

    fun id(c: Context, name: String) = c.resources.getIdentifier(name, "id", c.packageName)

    fun withAlpha(color: Int, a: Int): Int = (a shl 24) or (color and 0x00FFFFFF)

    /** Đọc màu dạng #RRGGBB, sai định dạng thì dùng màu mặc định. */
    fun hexColor(s: String?, def: Int): Int {
        val t = (s ?: "").trim()
        val u = if (t.startsWith("#")) t else "#$t"
        return try { Color.parseColor(u) } catch (e: Exception) { def }
    }

    /** Bán kính bo góc tối thiểu (dp): launcher của Android/One UI tự cắt góc widget. */
    fun minRadiusDp(c: Context): Int {
        var sys = 16
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                sys = (c.resources.getDimension(android.R.dimen.system_app_widget_background_radius) /
                    c.resources.displayMetrics.density).toInt()
            } catch (e: Exception) {
            }
        }
        return maxOf(sys, 20)
    }

    fun styleFrom(p: SharedPreferences): Style {
        fun col(key: String, def: String): Int = hexColor(p.getString(key, def), Color.parseColor(def))
        val base = Style(
            bg1 = col("col_bg1", "#6EC1F2"), bg2 = col("col_bg2", "#3B82F6"),
            clock = col("col_clock", "#0F172A"), temp = col("col_temp", "#0F172A"), text = col("col_date", "#0F172A"),
            opacity = p.getInt("bgop", 90), radius = p.getInt("radius", 26),
            borderStyle = p.getInt("border_style", 2), borderW = p.getInt("border_w", 2),
            borderColor = col("col_border", "#FFFFFF"), borderAlpha = p.getInt("border_alpha", 70),
            glow = p.getInt("border_glow", 50),
            clockSp = p.getInt("clock_sp", 46), tempSp = p.getInt("temp_sp", 34),
            dateSp = p.getInt("date_sp", 15), scale = p.getInt("scale", 100),
            footColor = col("col_foot", "#FFFFFF"), footAlpha = p.getInt("foot_alpha", 35)
        )
        return applyMood(p.getInt("mood", 0), p.getString("wjson", null), Calendar.getInstance().get(Calendar.HOUR_OF_DAY), base)
    }

    /** Kích thước bitmap nền: (rộng, cao, độ rộng widget thật ước tính tính bằng px). */
    fun bgSize(kind: String): Triple<Int, Int, Float> = when (kind) {
        "4x3" -> Triple(640, 520, 1030f)
        "4x2" -> Triple(736, 400, 1030f)
        "4x1" -> Triple(736, 200, 1030f)
        "2x2" -> Triple(360, 400, 500f)
        "4x4" -> Triple(640, 680, 1030f)
        else -> Triple(520, 260, 500f)
    }

    fun makeBg(w: Int, h: Int, s: Style, actualW: Float, density: Float): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val k = w / actualW
        val a = s.opacity.coerceIn(0, 100) * 255 / 100
        val r = s.radius * density * k
        val full = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
            withAlpha(s.bg1, a), withAlpha(s.bg2, a), Shader.TileMode.CLAMP)
        cv.drawRoundRect(full, r, r, paint)
        drawBorder(cv, full, r, s, density * k)
        return bmp
    }

    /** Viền: 0 = không, 1 = viền mảnh, 2 = kính mờ (viền gradient + vầng sáng), 3 = đổ bóng trong. */
    private fun drawBorder(cv: Canvas, full: RectF, r: Float, s: Style, pxPerDp: Float) {
        if (s.borderStyle == 0) return
        val wpx = maxOf(1f, s.borderW * pxPerDp)
        val ba = s.borderAlpha.coerceIn(0, 100) * 255 / 100
        val gl = s.glow.coerceIn(0, 100) / 100f
        val inset = wpx / 2f
        val rect = RectF(full.left + inset, full.top + inset, full.right - inset, full.bottom - inset)
        val rr = maxOf(0f, r - inset)
        val clip = Path()
        clip.addRoundRect(full, r, r, Path.Direction.CW)
        val line = Paint(Paint.ANTI_ALIAS_FLAG)
        line.style = Paint.Style.STROKE
        line.strokeWidth = wpx
        when (s.borderStyle) {
            1 -> {
                line.color = withAlpha(s.borderColor, ba)
                cv.drawRoundRect(rect, rr, rr, line)
            }
            2 -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG)
                glow.style = Paint.Style.STROKE
                glow.strokeWidth = wpx * 4f
                glow.color = withAlpha(s.borderColor, (ba * 0.5f * gl).toInt())
                glow.maskFilter = BlurMaskFilter(maxOf(1f, wpx * 3f), BlurMaskFilter.Blur.NORMAL)
                cv.save()
                cv.clipPath(clip)
                cv.drawRoundRect(full, r, r, glow)
                cv.restore()
                line.shader = LinearGradient(full.left, full.top, full.right, full.bottom,
                    withAlpha(s.borderColor, ba), withAlpha(s.borderColor, ba / 8), Shader.TileMode.CLAMP)
                cv.drawRoundRect(rect, rr, rr, line)
            }
            else -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG)
                glow.style = Paint.Style.STROKE
                glow.strokeWidth = wpx * 6f
                glow.color = withAlpha(s.borderColor, (ba * gl).toInt())
                glow.maskFilter = BlurMaskFilter(maxOf(1f, wpx * 5f), BlurMaskFilter.Blur.NORMAL)
                cv.save()
                cv.clipPath(clip)
                cv.drawRoundRect(full, r, r, glow)
                cv.restore()
                line.color = withAlpha(s.borderColor, ba / 2)
                line.strokeWidth = maxOf(1f, wpx / 2f)
                cv.drawRoundRect(rect, rr, rr, line)
            }
        }
    }

    /** Nền bo góc một màu cho hàng chân widget (dự báo / chất lượng không khí). */
    fun makeRound(w: Int, h: Int, color: Int, alphaPct: Int, radiusDp: Int, actualW: Float, density: Float): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val r = radiusDp * density * (w / actualW)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = withAlpha(color, alphaPct.coerceIn(0, 100) * 255 / 100)
        cv.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, p)
        return bmp
    }

    /** (chấm màu, mức, lời khuyên) theo chỉ số AQI chuẩn Mỹ. */
    fun aqiInfo(a: Int): Triple<String, String, String> = when {
        a <= 50 -> Triple("🟢", "Tốt", "Không khí trong lành, thích hợp hoạt động ngoài trời.")
        a <= 100 -> Triple("🟡", "Trung bình", "Chất lượng chấp nhận được; người nhạy cảm nên hạn chế ở ngoài quá lâu.")
        a <= 150 -> Triple("🟠", "Kém", "Người nhạy cảm nên giảm vận động mạnh ngoài trời, cân nhắc đeo khẩu trang.")
        a <= 200 -> Triple("🔴", "Xấu", "Nên đeo khẩu trang khi ra ngoài và hạn chế hoạt động ngoài trời.")
        a <= 300 -> Triple("🟣", "Rất xấu", "Hạn chế ra ngoài, đóng cửa sổ, nên dùng máy lọc không khí.")
        else -> Triple("🟤", "Nguy hại", "Ở trong nhà, đóng kín cửa và tránh mọi hoạt động ngoài trời.")
    }

    fun build(c: Context, layout: Int, kind: String): RemoteViews {
        val v = RemoteViews(c.packageName, layout)
        val now = Calendar.getInstance()
        val p = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        val full = kind == "4x3" || kind == "4x2"
        val forecast = kind == "4x3"

        val base = styleFrom(p)
        val st = base.copy(radius = maxOf(base.radius, minRadiusDp(c)))
        val main = st.text
        val sub = withAlpha(main, 190)
        val sc = st.scale / 100f
        val acc = ACC[p.getInt("acc", 0).coerceIn(0, ACC.size - 1)]
        val red = Color.parseColor("#DC2626")
        val clockK = when (kind) { "2x1" -> 0.65f; "4x1" -> 0.75f; else -> 1f }
        val tempK = when (kind) { "2x1" -> 0.7f; "4x1" -> 0.8f; else -> 1f }
        val dateK = when (kind) { "2x1" -> 0.7f; "4x1" -> 0.85f; else -> 1f }

        fun t(viewId: Int, color: Int, sp: Float) {
            v.setTextColor(viewId, color)
            v.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, sp * sc)
        }
        fun vis(viewId: Int, on: Boolean) = v.setViewVisibility(viewId, if (on) View.VISIBLE else View.GONE)

        // ---- Nền + viền ----
        val dm = c.resources.displayMetrics.density
        val sz = bgSize(kind)
        v.setImageViewBitmap(R.id.bg_img, makeBg(sz.first, sz.second, st, sz.third, dm))

        // ---- Deep links (tự nhận ứng dụng mặc định của mọi hãng) ----
        Links.pending(c, Links.CLOCK, 1)?.let { v.setOnClickPendingIntent(R.id.clock_area, it) }
        Links.pending(c, Links.WEATHER, 2)?.let {
            v.setOnClickPendingIntent(R.id.weather_area, it)
            v.setOnClickPendingIntent(R.id.aqi_area, it)
            if (forecast) v.setOnClickPendingIntent(R.id.forecast_area, it)
        }
        Links.pending(c, Links.CAL, 3)?.let {
            v.setOnClickPendingIntent(R.id.date_area, it)
            v.setOnClickPendingIntent(R.id.week_area, it)
        }

        // ---- Đồng hồ ----
        val f = if (p.getBoolean("h24", true)) "HH:mm" else "hh:mm"
        val fmt = if (p.getBoolean("sec", false)) "$f:ss" else f
        val fontC = Fonts.index(p, "classic", true)
        val fontT = Fonts.index(p, "classic", false)
        val clockId = Fonts.show(c, v, "clock", fontC)
        val tempId = Fonts.show(c, v, "w_temp", fontT)
        v.setCharSequence(clockId, "setFormat24Hour", fmt)
        v.setCharSequence(clockId, "setFormat12Hour", fmt)
        v.setTextColor(clockId, st.clock)
        v.setTextViewTextSize(clockId, TypedValue.COMPLEX_UNIT_SP, st.clockSp * clockK * Fonts.SCALE[fontC])

        // ---- Lời chào / ngày / âm lịch ----
        val h = now.get(Calendar.HOUR_OF_DAY)
        v.setTextViewText(R.id.greeting, when (h) {
            in 5..10 -> "Chào buổi sáng"; in 11..12 -> "Chào buổi trưa"
            in 13..17 -> "Chào buổi chiều"; else -> "Chào buổi tối"
        })
        t(R.id.greeting, sub, 13f)
        vis(R.id.greeting, p.getBoolean("show_greet", true))
        val d = now.get(Calendar.DAY_OF_MONTH); val mo = now.get(Calendar.MONTH) + 1; val y = now.get(Calendar.YEAR)
        val l = Lunar.convert(d, mo, y)
        val dw = now.get(Calendar.DAY_OF_WEEK)
        if (kind == "2x1") v.setTextViewText(R.id.date, "$d/$mo • ${l.day}/${l.month} ÂL")
        else v.setTextViewText(R.id.date, "${DOW[dw]}, $d Thg $mo")
        v.setTextColor(R.id.date, main)
        v.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_SP, st.dateSp * dateK)
        v.setTextViewText(R.id.lunar, "${l.day}/${l.month}${if (l.leap) " nhuận" else ""} ÂL • ${Lunar.yearCanChi(l.year)}")
        v.setTextViewTextSize(R.id.lunar, TypedValue.COMPLEX_UNIT_SP, (if (full) 12f else 10f) * sc)
        if (kind == "4x1") v.setTextColor(R.id.lunar, sub)
        vis(R.id.lunar, p.getBoolean("show_lunar", true))

        // ---- Dải tuần (T2..CN) ----
        vis(R.id.week_area, p.getBoolean("show_week", true))
        val monday = (now.clone() as Calendar)
        monday.add(Calendar.DAY_OF_MONTH, -((dw + 5) % 7))
        for (i in 0..6) {
            val day = (monday.clone() as Calendar); day.add(Calendar.DAY_OF_MONTH, i)
            val dd = day.get(Calendar.DAY_OF_MONTH)
            val lu = Lunar.convert(dd, day.get(Calendar.MONTH) + 1, day.get(Calendar.YEAR))
            val dow = day.get(Calendar.DAY_OF_WEEK)
            val today = day.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) && day.get(Calendar.YEAR) == y
            val wId = id(c, "d${i}_w"); val dn = id(c, "d${i}_d"); val ln = id(c, "d${i}_l")
            v.setTextViewText(wId, if (dow == 1) "CN" else "T$dow")
            v.setTextViewText(dn, dd.toString())
            v.setTextViewText(ln, lu.day.toString())
            val c0 = if (today) Color.WHITE else if (dow == 1) red else sub
            val c1 = if (today) Color.WHITE else if (dow == 1) red else main
            val c2 = if (today) Color.WHITE else sub
            t(wId, c0, 10f); t(dn, c1, 17f); t(ln, c2, 9f)
            v.setInt(id(c, "d$i"), "setBackgroundResource", if (today) acc else 0)
        }

        // ---- Pin ----
        val b = c.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (b != null) {
            val scale = b.getIntExtra("scale", 100).coerceAtLeast(1)
            val lvl = b.getIntExtra("level", 0) * 100 / scale
            val tp = b.getIntExtra("temperature", 0) / 10.0
            v.setTextViewText(R.id.battery, "🔋 $lvl% • $tp°C")
        }
        t(R.id.battery, main, 11f)
        vis(R.id.battery, p.getBoolean("show_batt", true))

        // ---- Hàng chân widget 4x3: 0 = dự báo, 1 = không khí + lời khuyên, 2 = cả hai, 3 = ẩn ----
        val footMode = p.getInt("foot_mode", 2)
        val both = footMode == 2
        vis(R.id.forecast_area, forecast && (footMode == 0 || both))
        vis(R.id.aqi_area, forecast && (footMode == 1 || both || footMode == 4))
        if (forecast) {
            v.setImageViewBitmap(R.id.foot_bg, makeRound(640, 150, st.footColor, st.footAlpha, 16, 1000f, dm))
            v.setImageViewBitmap(R.id.aqi_bg, makeRound(640, if (both) 70 else 130, st.footColor, st.footAlpha, 16, 1000f, dm))
        }

        // ---- Thời tiết ----
        val place = p.getString("name", "Nênh")
        v.setTextViewText(R.id.w_loc, "📍 $place")
        val iconSp = when (kind) { "2x1" -> 16f; "4x1" -> 20f; else -> 30f * sc }
        v.setTextViewTextSize(R.id.w_icon, TypedValue.COMPLEX_UNIT_SP, iconSp)
        v.setTextViewTextSize(tempId, TypedValue.COMPLEX_UNIT_SP, st.tempSp * tempK * Fonts.SCALE[fontT])
        v.setTextColor(tempId, st.temp)
        v.setTextColor(R.id.w_icon, st.temp)
        t(R.id.w_desc, main, 12f); t(R.id.w_loc, sub, 11f); t(R.id.w_extra, sub, 10f)
        vis(R.id.w_extra, p.getBoolean("show_extra", true))
        val raw = p.getString("wjson", null)
        if (raw != null) try {
            val j = JSONObject(raw)
            val cur = j.getJSONObject("current")
            val dl = j.getJSONObject("daily")
            val code = cur.getInt("weather_code")
            val pr0 = dl.getJSONArray("precipitation_probability_max").optInt(0)
            v.setTextViewText(R.id.w_icon, Weather.icon(code))
            v.setTextViewText(tempId, "${Math.round(cur.getDouble("temperature_2m"))}°")
            v.setTextViewText(R.id.w_desc, "${Weather.desc(code)} • 💧$pr0%")
            v.setTextViewText(R.id.w_loc, "📍 $place • ↑${Math.round(dl.getJSONArray("temperature_2m_max").getDouble(0))}° ↓${Math.round(dl.getJSONArray("temperature_2m_min").getDouble(0))}°")
            val hum = cur.optDouble("relative_humidity_2m", -999.0)
            val wind = cur.optDouble("wind_speed_10m", -999.0)
            val feel = cur.optDouble("apparent_temperature", -999.0)
            val uv = dl.optJSONArray("uv_index_max")?.optDouble(0, -999.0) ?: -999.0
            val l1 = ArrayList<String>(); val l2 = ArrayList<String>()
            if (hum > -900) l1.add("Ẩm ${Math.round(hum)}%")
            if (wind > -900) l1.add("Gió ${Math.round(wind)} km/h")
            if (feel > -900) l2.add("Cảm giác ${Math.round(feel)}°")
            if (uv > -900) l2.add("UV ${Math.round(uv)}")
            v.setTextViewText(R.id.w_extra, listOf(l1.joinToString(" • "), l2.joinToString(" • ")).filter { it.isNotEmpty() }.joinToString("\n"))
            if (forecast) for (i in 0..2) {
                val day = (now.clone() as Calendar); day.add(Calendar.DAY_OF_MONTH, i)
                val dow = day.get(Calendar.DAY_OF_WEEK)
                val fl = id(c, "f${i}_l"); val fi = id(c, "f${i}_i"); val fp = id(c, "f${i}_p"); val ft = id(c, "f${i}_t")
                val lbl = if (i == 0) "H.NAY" else if (dow == 1) "CN" else "THỨ $dow"
                val ic = Weather.icon(dl.getJSONArray("weather_code").getInt(i))
                if (both) {
                    v.setTextViewText(fl, "$lbl $ic")
                    vis(fi, false); vis(fp, false)
                } else {
                    v.setTextViewText(fl, lbl)
                    v.setTextViewText(fi, ic)
                    v.setTextViewText(fp, "💧${dl.getJSONArray("precipitation_probability_max").optInt(i)}%")
                    vis(fi, true); vis(fp, true)
                }
                v.setTextViewText(ft, "${Math.round(dl.getJSONArray("temperature_2m_min").getDouble(i))}°/${Math.round(dl.getJSONArray("temperature_2m_max").getDouble(i))}°")
                t(fl, sub, 10f); t(fp, main, 10f); t(ft, main, 12f)
                v.setTextViewTextSize(fi, TypedValue.COMPLEX_UNIT_SP, 16f * sc)
            }
        } catch (_: Exception) { v.setTextViewText(R.id.w_desc, "Lỗi dữ liệu thời tiết") }
        else v.setTextViewText(R.id.w_desc, "Đang tải thời tiết…")

        // ---- Chất lượng không khí ----
        t(R.id.aqi_text, main, 11f)
        t(R.id.aqi_advice, sub, 10f)
        vis(R.id.aqi_advice, p.getBoolean("aqi_advice", true) && footMode == 1)
        val aq = p.getString("ajson", null)
        if (aq != null) try {
            val cur = JSONObject(aq).getJSONObject("current")
            val aqi = cur.optDouble("us_aqi", -1.0)
            val pm25 = cur.optDouble("pm2_5", -1.0)
            val pm10 = cur.optDouble("pm10", -1.0)
            if (aqi >= 0) {
                val a = Math.round(aqi).toInt()
                val info = aqiInfo(a)
                if (both) {
                    var txt = "${info.first} AQI $a • ${info.second}"
                    if (pm25 >= 0) txt += " • PM2.5 ${Math.round(pm25)} µg/m³"
                    v.setTextViewText(R.id.aqi_text, txt)
                } else {
                    var txt = "${info.first} Chất lượng không khí: ${info.second} (AQI $a)"
                    val parts = ArrayList<String>()
                    if (pm25 >= 0) parts.add("PM2.5 ${Math.round(pm25)} µg/m³")
                    if (pm10 >= 0) parts.add("PM10 ${Math.round(pm10)} µg/m³")
                    if (parts.isNotEmpty()) txt += "\n" + parts.joinToString(" • ")
                    v.setTextViewText(R.id.aqi_text, txt)
                }
                v.setTextViewText(R.id.aqi_advice, info.third)
            } else {
                v.setTextViewText(R.id.aqi_text, "Chất lượng không khí: chưa có dữ liệu")
            }
        } catch (_: Exception) { v.setTextViewText(R.id.aqi_text, "Chất lượng không khí: chưa có dữ liệu") }
        else v.setTextViewText(R.id.aqi_text, "Chất lượng không khí: đang tải…")

        // ---- Giờ Hoàng đạo kế tiếp & hướng xuất hành (chế độ 4) ----
        if (footMode == 4) {
            val info = Lunar.analyze(d, mo, y)
            v.setTextViewText(R.id.aqi_text, "⏰ " + Lunar.gioHdText(info.chiD, h))
            v.setTextViewText(R.id.aqi_advice, "🧭 Hỷ Thần: ${info.hy} • 💰 Tài Thần: ${info.tai}")
            vis(R.id.aqi_advice, true)
        }

        applyFx(c, v, p, st, sz, dm)
        return v
    }

    fun accDrawable(i: Int): Int = ACC[i.coerceIn(0, ACC.size - 1)]

    // ------------------------------------------------------------------ tâm trạng thời tiết
    val MOOD_NAMES = listOf("Tự chọn màu", "Theo thời tiết", "Nắng", "Mưa", "Dông", "Mây", "Tuyết", "Đêm")
    private val MOOD = mapOf(
        2 to listOf("#FDBA74", "#F59E0B", "#1F2937", "#7C2D12", "#3B2A1A"),
        3 to listOf("#64748B", "#1E293B", "#FFFFFF", "#BAE6FD", "#E2E8F0"),
        4 to listOf("#4C1D95", "#0F172A", "#FFFFFF", "#FDE047", "#E9D5FF"),
        5 to listOf("#94A3B8", "#475569", "#FFFFFF", "#E2E8F0", "#F1F5F9"),
        6 to listOf("#E0F2FE", "#93C5FD", "#0F172A", "#1D4ED8", "#1E3A8A"),
        7 to listOf("#1E3A8A", "#020617", "#FFFFFF", "#C7D2FE", "#CBD5E1")
    )

    fun moodForCode(code: Int, hour: Int): Int {
        val night = hour < 5 || hour >= 18
        return when (code) {
            0 -> if (night) 7 else 2
            1, 2, 3, 45, 48 -> if (night) 7 else 5
            in 51..67, in 80..82 -> 3
            in 95..99 -> 4
            in 71..77, 85, 86 -> 6
            else -> if (night) 7 else 2
        }
    }

    /** Ghi đè màu nền và chữ theo tâm trạng thời tiết (mood = 0: giữ màu tự chọn, 1: tự động theo thời tiết thật). */
    fun applyMood(mood: Int, wjson: String?, hour: Int, s: Style): Style {
        if (mood <= 0) return s
        var m = mood
        if (mood == 1) {
            var code = -1
            try {
                if (wjson != null) code = JSONObject(wjson).getJSONObject("current").getInt("weather_code")
            } catch (e: Exception) {
            }
            m = moodForCode(code, hour)
        }
        val pal = MOOD[m] ?: return s
        return s.copy(bg1 = Color.parseColor(pal[0]), bg2 = Color.parseColor(pal[1]),
            clock = Color.parseColor(pal[2]), temp = Color.parseColor(pal[3]), text = Color.parseColor(pal[4]))
    }

    /** Điền dải tuần T2..CN (kèm âm lịch) vào các id d0..d6 của widget_week. */
    fun fillWeek(c: Context, v: RemoteViews, st: Style, accIdx: Int) {
        val now = Calendar.getInstance()
        val y = now.get(Calendar.YEAR)
        val dw = now.get(Calendar.DAY_OF_WEEK)
        val main = st.text
        val sub = withAlpha(main, 190)
        val sc = st.scale / 100f
        val acc = ACC[accIdx.coerceIn(0, ACC.size - 1)]
        val red = Color.parseColor("#DC2626")
        fun t(viewId: Int, color: Int, sp: Float) {
            v.setTextColor(viewId, color)
            v.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, sp * sc)
        }
        val monday = (now.clone() as Calendar)
        monday.add(Calendar.DAY_OF_MONTH, -((dw + 5) % 7))
        for (i in 0..6) {
            val day = (monday.clone() as Calendar)
            day.add(Calendar.DAY_OF_MONTH, i)
            val dd = day.get(Calendar.DAY_OF_MONTH)
            val lu = Lunar.convert(dd, day.get(Calendar.MONTH) + 1, day.get(Calendar.YEAR))
            val dow = day.get(Calendar.DAY_OF_WEEK)
            val today = day.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) && day.get(Calendar.YEAR) == y
            val wId = id(c, "d${i}_w")
            val dn = id(c, "d${i}_d")
            val ln = id(c, "d${i}_l")
            v.setTextViewText(wId, if (dow == 1) "CN" else "T$dow")
            v.setTextViewText(dn, dd.toString())
            v.setTextViewText(ln, lu.day.toString())
            val c0 = if (today) Color.WHITE else if (dow == 1) red else sub
            val c1 = if (today) Color.WHITE else if (dow == 1) red else main
            val c2 = if (today) Color.WHITE else sub
            t(wId, c0, 10f)
            t(dn, c1, 17f)
            t(ln, c2, 9f)
            v.setInt(id(c, "d$i"), "setBackgroundResource", if (today) acc else 0)
        }
    }

    /** Hiệu ứng thời tiết (mưa, tuyết, mây trôi, sương mù) trên nền; dùng chung cho mọi kiểu widget. */
    fun applyFx(c: Context, v: RemoteViews, p: SharedPreferences, st: Style, sz: Triple<Int, Int, Float>, dm: Float) {
        val fxKind = if (p.getBoolean("fx_on", true)) Fx.kindFromPrefs(p) else "none"
        for (k in Fx.KINDS) v.setViewVisibility(id(c, "fx_$k"), if (k == fxKind) View.VISIBLE else View.GONE)
        var inset = 0
        if (fxKind != "none") {
            val fw = sz.first / 2
            val fh = sz.second / 2
            val rPx = st.radius * dm * (fw.toFloat() / sz.third)
            val fr = Fx.frames(fxKind, fw, fh, p.getInt("fx_alpha", 70), Fx.isLightBg(st.bg1, st.bg2), rPx, p.getInt("fx_soft", 50))
            if (!Fx.fade(fxKind)) inset = (0.3f * st.radius * dm + 3f * dm).toInt()
            val letters = listOf("a", "b", "c", "d")
            val count = if (Fx.fade(fxKind)) 4 else 2
            for (i in 0 until count) v.setImageViewBitmap(id(c, "fx_${fxKind}_${letters[i]}"), fr[i % fr.size])
        }
        v.setViewPadding(R.id.fx_box, inset, inset, inset, inset)
    }
}
