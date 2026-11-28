package com.example.vnwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.provider.AlarmClock
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject
import java.util.Calendar

object Renderer {
    private const val PKG_CLOCK = "com.sec.android.app.clockpackage"
    private const val PKG_WEATHER = "com.sec.android.daemonapp"
    private const val PKG_CAL = "com.samsung.android.calendar"
    private val DOW = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")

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

    fun build(c: Context, layout: Int, forecast: Boolean): RemoteViews {
        val v = RemoteViews(c.packageName, layout)
        val now = Calendar.getInstance()
        val prefs = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)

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

        // ---- Greeting / date / lunar ----
        val h = now.get(Calendar.HOUR_OF_DAY)
        v.setTextViewText(R.id.greeting, when (h) {
            in 5..10 -> "Chào buổi sáng"; in 11..12 -> "Chào buổi trưa"
            in 13..17 -> "Chào buổi chiều"; else -> "Chào buổi tối"
        })
        val d = now.get(Calendar.DAY_OF_MONTH); val mo = now.get(Calendar.MONTH) + 1; val y = now.get(Calendar.YEAR)
        v.setTextViewText(R.id.date, "${DOW[now.get(Calendar.DAY_OF_WEEK)]}, $d Thg $mo")
        val l = Lunar.convert(d, mo, y)
        v.setTextViewText(R.id.lunar, "${l.day}/${l.month}${if (l.leap) " nhuận" else ""} ÂL • ${Lunar.yearCanChi(l.year)}")

        // ---- Week strip (Mon..Sun) ----
        val monday = (now.clone() as Calendar)
        monday.add(Calendar.DAY_OF_MONTH, -((now.get(Calendar.DAY_OF_WEEK) + 5) % 7))
        for (i in 0..6) {
            val day = (monday.clone() as Calendar); day.add(Calendar.DAY_OF_MONTH, i)
            val dd = day.get(Calendar.DAY_OF_MONTH)
            val lu = Lunar.convert(dd, day.get(Calendar.MONTH) + 1, day.get(Calendar.YEAR))
            val dow = day.get(Calendar.DAY_OF_WEEK)
            val today = dd == d && day.get(Calendar.MONTH) == now.get(Calendar.MONTH)
            val ids = listOf(id(c, "d${i}_w"), id(c, "d${i}_d"), id(c, "d${i}_l"))
            v.setTextViewText(ids[0], if (dow == 1) "CN" else "T$dow")
            v.setTextViewText(ids[1], dd.toString())
            v.setTextViewText(ids[2], lu.day.toString())
            val col = when { today -> Color.WHITE; dow == 1 -> Color.parseColor("#DC2626"); else -> Color.parseColor("#0F172A") }
            val sub = if (today) Color.WHITE else Color.parseColor("#475569")
            v.setTextColor(ids[0], if (dow == 1 && !today) Color.parseColor("#DC2626") else sub)
            v.setTextColor(ids[1], col)
            v.setTextColor(ids[2], sub)
            v.setInt(id(c, "d$i"), "setBackgroundResource", if (today) R.drawable.bg_today else 0)
        }

        // ---- Battery ----
        val b = c.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (b != null) {
            val scale = b.getIntExtra("scale", 100).coerceAtLeast(1)
            val lvl = b.getIntExtra("level", 0) * 100 / scale
            val t = b.getIntExtra("temperature", 0) / 10.0
            v.setTextViewText(R.id.battery, "🔋 $lvl% • $t°C")
        }

        // ---- Weather ----
        v.setTextViewText(R.id.w_loc, "📍 ${prefs.getString("name", "Nênh")}")
        val raw = prefs.getString("wjson", null)
        if (raw != null) try {
            val j = JSONObject(raw)
            val cur = j.getJSONObject("current")
            val dl = j.getJSONObject("daily")
            val code = cur.getInt("weather_code")
            val pr0 = dl.getJSONArray("precipitation_probability_max").optInt(0)
            v.setTextViewText(R.id.w_icon, Weather.icon(code))
            v.setTextViewText(R.id.w_temp, "${Math.round(cur.getDouble("temperature_2m"))}°")
            v.setTextViewText(R.id.w_desc, "${Weather.desc(code)} • 💧$pr0%")
            v.setTextViewText(R.id.w_loc, "📍 ${prefs.getString("name", "Nênh")} • ↑${Math.round(dl.getJSONArray("temperature_2m_max").getDouble(0))}° ↓${Math.round(dl.getJSONArray("temperature_2m_min").getDouble(0))}°")
            if (forecast) for (i in 0..2) {
                val day = (now.clone() as Calendar); day.add(Calendar.DAY_OF_MONTH, i)
                val dow = day.get(Calendar.DAY_OF_WEEK)
                v.setTextViewText(id(c, "f${i}_l"), if (i == 0) "H.NAY" else if (dow == 1) "CN" else "THỨ $dow")
                v.setTextViewText(id(c, "f${i}_i"), Weather.icon(dl.getJSONArray("weather_code").getInt(i)))
                v.setTextViewText(id(c, "f${i}_p"), "💧${dl.getJSONArray("precipitation_probability_max").optInt(i)}%")
                v.setTextViewText(id(c, "f${i}_t"), "${Math.round(dl.getJSONArray("temperature_2m_min").getDouble(i))}°/${Math.round(dl.getJSONArray("temperature_2m_max").getDouble(i))}°")
            }
        } catch (_: Exception) { v.setTextViewText(R.id.w_desc, "Lỗi dữ liệu thời tiết") }
        else v.setTextViewText(R.id.w_desc, "Đang tải thời tiết…")
        return v
    }
}
