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
import kotlin.math.roundToInt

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
        val i = c.packageManager.getLaunchIntentForPackage(pkg) ?: fallback
        return i?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun pi(c: Context, code: Int, i: Intent?): PendingIntent? =
        i?.let { PendingIntent.getActivity(c, code, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }

    private fun id(c: Context, name: String) = c.resources.getIdentifier(name, "id", c.packageName)

    private fun parseColorSafe(hex: String, fallback: Int): Int {
        return try { Color.parseColor(hex) } catch (_: Exception) { fallback }
    }

    private fun withAlpha(color: Int, opacityPercent: Int): Int {
        val a = ((opacityPercent.coerceIn(0, 100) / 100f) * 255f).roundToInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun isDarkColor(c1: Int, c2: Int): Boolean {
        val r = (Color.red(c1) + Color.red(c2)) / 2.0
        val g = (Color.green(c1) + Color.green(c2)) / 2.0
        val b = (Color.blue(c1) + Color.blue(c2)) / 2.0
        val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        return lum < 0.5
    }

    private fun renderWidgetBackground(c: Context, col1: Int, col2: Int, opacity: Int, radiusDp: Int, showBorder: Boolean): Bitmap {
        val density = c.resources.displayMetrics.density
        val w = (360 * density).roundToInt().coerceAtLeast(360)
        val h = (260 * density).roundToInt().coerceAtLeast(260)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(1f, 1f, w - 1f, h - 1f)
        val rad = radiusDp * density

        val ac1 = withAlpha(col1, opacity)
        val ac2 = withAlpha(col2, opacity)
        paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), ac1, ac2, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, rad, rad, paint)

        if (showBorder && opacity > 5) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f * density
                color = Color.argb(95, 255, 255, 255)
            }
            canvas.drawRoundRect(rect, rad, rad, borderPaint)
        }
        return bmp
    }

    fun build(c: Context, layout: Int, forecast: Boolean): RemoteViews {
        val v = RemoteViews(c.packageName, layout)
        val now = Calendar.getInstance()
        val prefs = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)

        // ---- Đọc cấu hình từ Studio trong MainActivity ----
        val bgHex1 = prefs.getString("w_bg1", "#7DD3FC") ?: "#7DD3FC"
        val bgHex2 = prefs.getString("w_bg2", "#E0F2FE") ?: "#E0F2FE"
        val bgOp = prefs.getInt("w_bgop", 90)
        val radius = prefs.getInt("w_radius", 24)
        val showBorder = prefs.getBoolean("w_border", true)
        val showLunar = prefs.getBoolean("show_lunar", true)

        val colClockHex = prefs.getString("w_col_clock", "#0F172A") ?: "#0F172A"
        val colTempHex = prefs.getString("w_col_temp", "#0F172A") ?: "#0F172A"
        val colDateHex = prefs.getString("w_col_date", "#0F172A") ?: "#0F172A"

        val szClock = prefs.getInt("w_clock", 46).toFloat()
        val szTemp = prefs.getInt("w_temp", 38).toFloat()
        val szDate = prefs.getInt("w_date", 15).toFloat()

        val c1 = parseColorSafe(bgHex1, Color.parseColor("#7DD3FC"))
        val c2 = parseColorSafe(bgHex2, Color.parseColor("#E0F2FE"))
        val darkBg = isDarkColor(c1, c2) && bgOp >= 45

        val clockColor = parseColorSafe(colClockHex, Color.parseColor("#0F172A"))
        val tempColor = parseColorSafe(colTempHex, Color.parseColor("#0F172A"))
        val dateColor = parseColorSafe(colDateHex, Color.parseColor("#0F172A"))
        val subTextColor = if (darkBg) Color.parseColor("#E2E8F0") else Color.parseColor("#334155")

        // ---- Vẽ nền tùy biến ----
        val bgId = id(c, "widget_bg")
        if (bgId != 0) {
            v.setImageViewBitmap(bgId, renderWidgetBackground(c, c1, c2, bgOp, radius, showBorder))
        }

        // ---- Áp dụng màu chữ & cỡ chữ từ Studio ----
        val clockId = id(c, "clock")
        if (clockId != 0) {
            v.setTextColor(clockId, clockColor)
            v.setTextViewTextSize(clockId, TypedValue.COMPLEX_UNIT_SP, szClock)
        }
        v.setTextColor(R.id.w_temp, tempColor)
        v.setTextViewTextSize(R.id.w_temp, TypedValue.COMPLEX_UNIT_SP, szTemp)
        v.setTextColor(R.id.date, dateColor)
        v.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_SP, szDate)
        v.setTextColor(R.id.greeting, subTextColor)
        v.setTextColor(R.id.w_desc, dateColor)
        v.setTextColor(R.id.w_loc, subTextColor)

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
        val jdn = Lunar.jd(d, mo, y)
        v.setViewVisibility(R.id.lunar, if (showLunar) View.VISIBLE else View.GONE)
        v.setTextViewText(R.id.lunar, "${l.day}/${l.month}${if (l.leap) " nhuận" else ""} ÂL • ${Lunar.dayCanChi(jdn)}")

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
            v.setTextViewText(ids[2], if (lu.day == 1) "1/${lu.month}" else lu.day.toString())
            val col = when {
                today -> Color.WHITE
                dow == 1 -> if (darkBg) Color.parseColor("#FCA5A5") else Color.parseColor("#DC2626")
                else -> dateColor
            }
            val sub = if (today) Color.WHITE else subTextColor
            v.setTextColor(ids[0], if (dow == 1 && !today) (if (darkBg) Color.parseColor("#FCA5A5") else Color.parseColor("#DC2626")) else sub)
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
        val locName = prefs.getString("name", "Nênh")
        v.setTextViewText(R.id.w_loc, "📍 $locName")
        val raw = prefs.getString("wjson", null)
        if (raw != null) try {
            val j = JSONObject(raw)
            val cur = j.getJSONObject("current")
            val dl = j.getJSONObject("daily")
            val code = cur.getInt("weather_code")
            val pr0 = dl.getJSONArray("precipitation_probability_max").optInt(0)
            val max0 = Math.round(dl.getJSONArray("temperature_2m_max").getDouble(0))
            val min0 = Math.round(dl.getJSONArray("temperature_2m_min").getDouble(0))

            v.setTextViewText(R.id.w_icon, Weather.icon(code))
            v.setTextViewText(R.id.w_temp, "${Math.round(cur.getDouble("temperature_2m"))}°")
            v.setTextViewText(R.id.w_desc, "${Weather.desc(code)} • 💧$pr0%")

            if (forecast && cur.has("relative_humidity_2m")) {
                val hum = cur.optInt("relative_humidity_2m", 60)
                val wind = Math.round(cur.optDouble("wind_speed_10m", 10.0))
                val feel = Math.round(cur.optDouble("apparent_temperature", cur.getDouble("temperature_2m")))
                val uv = Math.round(dl.optJSONArray("uv_index_max")?.optDouble(0, 5.0) ?: 5.0)
                v.setTextViewText(R.id.w_loc, "📍 $locName • ↑$max0° ↓$min0°
Ẩm $hum% • Gió $wind km/h
Cảm giác $feel° • UV $uv")
            } else {
                v.setTextViewText(R.id.w_loc, "📍 $locName • ↑$max0° ↓$min0°")
            }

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
