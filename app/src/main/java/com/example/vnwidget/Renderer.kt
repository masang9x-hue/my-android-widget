package com.example.vnwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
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

    val BG_NAMES = listOf("Xanh trời", "Hoàng hôn", "Rừng xanh", "Tím mơ", "Đêm", "Kem ấm", "Kính trắng")
    private val BG1 = listOf("#6EC1F2", "#FB923C", "#34D399", "#A78BFA", "#1E293B", "#FEF3C7", "#FFFFFF")
    private val BG2 = listOf("#3B82F6", "#DB2777", "#047857", "#4C1D95", "#020617", "#FDE68A", "#FFFFFF")
    val TXT_NAMES = listOf("Đen than", "Trắng", "Xanh đậm", "Vàng", "Hồng nhạt", "Xanh lá nhạt")
    private val TXT = listOf("#0F172A", "#FFFFFF", "#1E3A8A", "#FDE047", "#FBCFE8", "#BBF7D0")
    val ACC_NAMES = listOf("Cam", "Đỏ", "Xanh lá", "Xanh dương", "Tím", "Hồng")
    private val ACC = listOf(R.drawable.bg_acc0, R.drawable.bg_acc1, R.drawable.bg_acc2,
        R.drawable.bg_acc3, R.drawable.bg_acc4, R.drawable.bg_acc5)

    fun updateAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        val targets = listOf(
            Triple(Widget4x2::class.java, R.layout.widget_4x2, false),
            Triple(Widget4x3::class.java, R.layout.widget_4x3, true)
        )
        for ((cls, layout, forecast) in targets) {
            for (id in m.getAppWidgetIds(ComponentName(c, cls))) {
                m.updateAppWidget(id, build(c, layout, forecast))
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

    private fun bgBitmap(c: Context, p: SharedPreferences, tall: Boolean): Bitmap {
        val w = if (tall) 640 else 736
        val h = if (tall) 520 else 400
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val i = p.getInt("bg", 0).coerceIn(0, BG1.size - 1)
        val a = p.getInt("bgop", 90).coerceIn(10, 100) * 255 / 100
        val r = p.getInt("radius", 26) * c.resources.displayMetrics.density * (w / 1030f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
            withAlpha(Color.parseColor(BG1[i]), a), withAlpha(Color.parseColor(BG2[i]), a), Shader.TileMode.CLAMP)
        cv.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, paint)
        if (p.getBoolean("border", true)) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG)
            bp.style = Paint.Style.STROKE
            bp.strokeWidth = 3f
            bp.color = withAlpha(Color.WHITE, 150)
            cv.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), r, r, bp)
        }
        return bmp
    }

    fun build(c: Context, layout: Int, forecast: Boolean): RemoteViews {
        val v = RemoteViews(c.packageName, layout)
        val now = Calendar.getInstance()
        val p = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        val main = Color.parseColor(TXT[p.getInt("tcol", 0).coerceIn(0, TXT.size - 1)])
        val sub = withAlpha(main, 190)
        val sc = p.getInt("scale", 100) / 100f
        val acc = ACC[p.getInt("acc", 0).coerceIn(0, ACC.size - 1)]
        val red = Color.parseColor("#DC2626")

        fun t(viewId: Int, color: Int, sp: Float) {
            v.setTextColor(viewId, color)
            v.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, sp * sc)
        }
        fun vis(viewId: Int, on: Boolean) = v.setViewVisibility(viewId, if (on) View.VISIBLE else View.GONE)

        v.setImageViewBitmap(R.id.bg_img, bgBitmap(c, p, forecast))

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

        // ---- Clock ----
        val f = if (p.getBoolean("h24", true)) "HH:mm" else "hh:mm"
        val fmt = if (p.getBoolean("sec", false)) "$f:ss" else f
        v.setCharSequence(R.id.clock, "setFormat24Hour", fmt)
        v.setCharSequence(R.id.clock, "setFormat12Hour", fmt)
        v.setTextColor(R.id.clock, main)
        v.setTextViewTextSize(R.id.clock, TypedValue.COMPLEX_UNIT_SP, p.getInt("clock_sp", 46).toFloat())

        // ---- Greeting / date / lunar ----
        val h = now.get(Calendar.HOUR_OF_DAY)
        v.setTextViewText(R.id.greeting, when (h) {
            in 5..10 -> "Chào buổi sáng"; in 11..12 -> "Chào buổi trưa"
            in 13..17 -> "Chào buổi chiều"; else -> "Chào buổi tối"
        })
        t(R.id.greeting, sub, 13f)
        vis(R.id.greeting, p.getBoolean("show_greet", true))
        val d = now.get(Calendar.DAY_OF_MONTH); val mo = now.get(Calendar.MONTH) + 1; val y = now.get(Calendar.YEAR)
        v.setTextViewText(R.id.date, "${DOW[now.get(Calendar.DAY_OF_WEEK)]}, $d Thg $mo")
        v.setTextColor(R.id.date, main)
        v.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_SP, p.getInt("date_sp", 15).toFloat())
        val l = Lunar.convert(d, mo, y)
        v.setTextViewText(R.id.lunar, "${l.day}/${l.month}${if (l.leap) " nhuận" else ""} ÂL • ${Lunar.yearCanChi(l.year)}")
        v.setTextViewTextSize(R.id.lunar, TypedValue.COMPLEX_UNIT_SP, 12f * sc)
        vis(R.id.lunar, p.getBoolean("show_lunar", true))

        // ---- Week strip (Mon..Sun) ----
        vis(R.id.week_area, p.getBoolean("show_week", true))
        val monday = (now.clone() as Calendar)
        monday.add(Calendar.DAY_OF_MONTH, -((now.get(Calendar.DAY_OF_WEEK) + 5) % 7))
        for (i in 0..6) {
            val day = (monday.clone() as Calendar); day.add(Calendar.DAY_OF_MONTH, i)
            val dd = day.get(Calendar.DAY_OF_MONTH)
            val lu = Lunar.convert(dd, day.get(Calendar.MONTH) + 1, day.get(Calendar.YEAR))
            val dow = day.get(Calendar.DAY_OF_WEEK)
            val today = day.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) && day.get(Calendar.YEAR) == y
            val w = id(c, "d${i}_w"); val dn = id(c, "d${i}_d"); val ln = id(c, "d${i}_l")
            v.setTextViewText(w, if (dow == 1) "CN" else "T$dow")
            v.setTextViewText(dn, dd.toString())
            v.setTextViewText(ln, lu.day.toString())
            val c0 = if (today) Color.WHITE else if (dow == 1) red else sub
            val c1 = if (today) Color.WHITE else if (dow == 1) red else main
            val c2 = if (today) Color.WHITE else sub
            t(w, c0, 10f); t(dn, c1, 17f); t(ln, c2, 9f)
            v.setInt(id(c, "d$i"), "setBackgroundResource", if (today) acc else 0)
        }

        // ---- Battery ----
        val b = c.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (b != null) {
            val scale = b.getIntExtra("scale", 100).coerceAtLeast(1)
            val lvl = b.getIntExtra("level", 0) * 100 / scale
            val tp = b.getIntExtra("temperature", 0) / 10.0
            v.setTextViewText(R.id.battery, "🔋 $lvl% • $tp°C")
        }
        t(R.id.battery, main, 11f)
        vis(R.id.battery, p.getBoolean("show_batt", true))

        // ---- Weather ----
        val place = p.getString("name", "Nênh")
        v.setTextViewText(R.id.w_loc, "📍 $place")
        v.setTextViewTextSize(R.id.w_icon, TypedValue.COMPLEX_UNIT_SP, 30f * sc)
        v.setTextViewTextSize(R.id.w_temp, TypedValue.COMPLEX_UNIT_SP, p.getInt("temp_sp", 34).toFloat())
        v.setTextColor(R.id.w_temp, main)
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
