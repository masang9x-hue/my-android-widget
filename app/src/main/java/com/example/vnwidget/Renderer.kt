package com.example.vnwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.provider.AlarmClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject
import java.util.Calendar

object Renderer {
    private const val PKG_CLOCK = "com.sec.android.app.clockpackage"
    private const val PKG_WEATHER = "com.sec.android.daemonapp"
    private const val PKG_CAL = "com.samsung.android.calendar"
    private val DOW = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")

    val ACC_NAMES = listOf("Cam", "Đỏ", "Xanh lá", "Xanh dương", "Tím", "Hồng")
    private val ACC = listOf(R.drawable.bg_acc0, R.drawable.bg_acc1, R.drawable.bg_acc2,
        R.drawable.bg_acc3, R.drawable.bg_acc4, R.drawable.bg_acc5)

    private class Target(val cls: Class<*>, val layout: Int, val kind: String)

    private val TARGETS = listOf(
        Target(Widget4x3::class.java, R.layout.widget_4x3, "4x3"),
        Target(Widget4x2::class.java, R.layout.widget_4x2, "4x2"),
        Target(Widget4x1::class.java, R.layout.widget_4x1, "4x1"),
        Target(Widget2x1::class.java, R.layout.widget_2x1, "2x1")
    )

    fun updateAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        for (t in TARGETS) {
            for (id in m.getAppWidgetIds(ComponentName(c, t.cls))) {
                m.updateAppWidget(id, build(c, t.layout, t.kind))
            }
        }
    }

    private fun launch(c: Context, pkg: String, fallback: Intent?): Intent? {
        val pm = c.packageManager
        pm.getLaunchIntentForPackage(pkg)?.let { return it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val names = when (pkg) {
            PKG_CLOCK -> listOf("clock", "đồng hồ")
            PKG_WEATHER -> listOf("weather", "thời tiết")
            else -> listOf("calendar", "lịch")
        }
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = pm.queryIntentActivities(main, 0).firstOrNull { ri ->
            val p = ri.activityInfo.packageName
            (p.startsWith("com.sec") || p.startsWith("com.samsung")) &&
                names.any { ri.loadLabel(pm).toString().lowercase().contains(it) }
        }
        if (found != null) {
            return Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(found.activityInfo.packageName, found.activityInfo.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return fallback?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun pi(c: Context, code: Int, i: Intent?): PendingIntent? =
        i?.let { PendingIntent.getActivity(c, code, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }

    private fun id(c: Context, name: String) = c.resources.getIdentifier(name, "id", c.packageName)

    private fun withAlpha(color: Int, a: Int): Int = (a shl 24) or (color and 0x00FFFFFF)

    /** Đọc màu dạng #RRGGBB, sai định dạng thì dùng màu mặc định. */
    fun hexColor(s: String?, def: Int): Int {
        val t = (s ?: "").trim()
        val u = if (t.startsWith("#")) t else "#$t"
        return try { Color.parseColor(u) } catch (e: Exception) { def }
    }

    fun makeBg(w: Int, h: Int, c1: Int, c2: Int, opacity: Int, radiusDp: Int, border: Boolean,
               actualW: Float, density: Float): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val a = opacity.coerceIn(0, 100) * 255 / 100
        val r = radiusDp * density * (w / actualW)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
            withAlpha(c1, a), withAlpha(c2, a), Shader.TileMode.CLAMP)
        cv.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, paint)
        if (border) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG)
            bp.style = Paint.Style.STROKE
            bp.strokeWidth = 3f
            bp.color = withAlpha(Color.WHITE, 150)
            cv.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), r, r, bp)
        }
        return bmp
    }

    fun build(c: Context, layout: Int, kind: String): RemoteViews {
        val v = RemoteViews(c.packageName, layout)
        val now = Calendar.getInstance()
        val p = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        val full = kind == "4x3" || kind == "4x2"
        val forecast = kind == "4x3"

        val cBg1 = hexColor(p.getString("col_bg1", "#6EC1F2"), Color.parseColor("#6EC1F2"))
        val cBg2 = hexColor(p.getString("col_bg2", "#3B82F6"), Color.parseColor("#3B82F6"))
        val cClock = hexColor(p.getString("col_clock", "#0F172A"), Color.parseColor("#0F172A"))
        val cTemp = hexColor(p.getString("col_temp", "#0F172A"), Color.parseColor("#0F172A"))
        val main = hexColor(p.getString("col_date", "#0F172A"), Color.parseColor("#0F172A"))
        val sub = withAlpha(main, 190)
        val sc = p.getInt("scale", 100) / 100f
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

        // ---- Nền ----
        val dm = c.resources.displayMetrics.density
        val bg = when (kind) {
            "4x3" -> makeBg(640, 520, cBg1, cBg2, p.getInt("bgop", 90), p.getInt("radius", 26), p.getBoolean("border", true), 1030f, dm)
            "4x2" -> makeBg(736, 400, cBg1, cBg2, p.getInt("bgop", 90), p.getInt("radius", 26), p.getBoolean("border", true), 1030f, dm)
            "4x1" -> makeBg(736, 200, cBg1, cBg2, p.getInt("bgop", 90), p.getInt("radius", 26), p.getBoolean("border", true), 1030f, dm)
            else -> makeBg(520, 260, cBg1, cBg2, p.getInt("bgop", 90), p.getInt("radius", 26), p.getBoolean("border", true), 500f, dm)
        }
        v.setImageViewBitmap(R.id.bg_img, bg)

        // ---- Deep links ----
        val clockPi = pi(c, 1, launch(c, PKG_CLOCK, Intent(AlarmClock.ACTION_SHOW_ALARMS)))
        val weatherPi = pi(c, 2, launch(c, PKG_WEATHER, Intent(Intent.ACTION_VIEW, Uri.parse("https://weather.com"))))
        val calPi = pi(c, 3, launch(c, PKG_CAL,
            Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/${now.timeInMillis}"))))
        clockPi?.let { v.setOnClickPendingIntent(R.id.clock_area, it) }
        weatherPi?.let { v.setOnClickPendingIntent(R.id.weather_area, it) }
        calPi?.let {
            v.setOnClickPendingIntent(R.id.date_area, it)
            v.setOnClickPendingIntent(R.id.week_area, it)
        }
        if (forecast) weatherPi?.let { v.setOnClickPendingIntent(R.id.forecast_area, it) }

        // ---- Đồng hồ ----
        val f = if (p.getBoolean("h24", true)) "HH:mm" else "hh:mm"
        val fmt = if (p.getBoolean("sec", false)) "$f:ss" else f
        v.setCharSequence(R.id.clock, "setFormat24Hour", fmt)
        v.setCharSequence(R.id.clock, "setFormat12Hour", fmt)
        v.setTextColor(R.id.clock, cClock)
        v.setTextViewTextSize(R.id.clock, TypedValue.COMPLEX_UNIT_SP, p.getInt("clock_sp", 46) * clockK)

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
        if (kind == "2x1") v.setTextViewText(R.id.date, "${if (dw == 1) "CN" else "T$dw"}, $d/$mo • ${l.day}/${l.month} ÂL")
        else v.setTextViewText(R.id.date, "${DOW[dw]}, $d Thg $mo")
        v.setTextColor(R.id.date, main)
        v.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_SP, p.getInt("date_sp", 15) * dateK)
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

        // ---- Thời tiết ----
        val place = p.getString("name", "Nênh")
        v.setTextViewText(R.id.w_loc, "📍 $place")
        val iconSp = when (kind) { "2x1" -> 16f; "4x1" -> 20f; else -> 30f * sc }
        v.setTextViewTextSize(R.id.w_icon, TypedValue.COMPLEX_UNIT_SP, iconSp)
        v.setTextViewTextSize(R.id.w_temp, TypedValue.COMPLEX_UNIT_SP, p.getInt("temp_sp", 34) * tempK)
        v.setTextColor(R.id.w_temp, cTemp)
        v.setTextColor(R.id.w_icon, cTemp)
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
            v.setTextViewText(R.id.w_temp, "${Math.round(cur.getDouble("temperature_2m"))}°")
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
                v.setTextViewText(fl, if (i == 0) "H.NAY" else if (dow == 1) "CN" else "THỨ $dow")
                v.setTextViewText(fi, Weather.icon(dl.getJSONArray("weather_code").getInt(i)))
                v.setTextViewText(fp, "💧${dl.getJSONArray("precipitation_probability_max").optInt(i)}%")
                v.setTextViewText(ft, "${Math.round(dl.getJSONArray("temperature_2m_min").getDouble(i))}°/${Math.round(dl.getJSONArray("temperature_2m_max").getDouble(i))}°")
                t(fl, sub, 10f); t(fp, main, 10f); t(ft, main, 12f)
                v.setTextViewTextSize(fi, TypedValue.COMPLEX_UNIT_SP, 16f * sc)
            }
        } catch (_: Exception) { v.setTextViewText(R.id.w_desc, "Lỗi dữ liệu thời tiết") }
        else v.setTextViewText(R.id.w_desc, "Đang tải thời tiết…")
        return v
    }
}
