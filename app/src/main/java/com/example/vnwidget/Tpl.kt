package com.example.vnwidget

import android.app.ActivityManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Environment
import android.os.StatFs
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Calendar

/** Thư viện các kiểu widget (mẫu) ngoài nhóm co giãn 2x1/4x1/4x2/4x3. */
object Tpl {
    const val ACTION_PREV = "com.example.vnwidget.CAL_PREV"
    const val ACTION_NEXT = "com.example.vnwidget.CAL_NEXT"
    const val ACTION_RESET = "com.example.vnwidget.CAL_RESET"

    class T(val key: String, val name: String, val desc: String, val size: String,
            val cls: Class<*>, val layout: Int, val hasClock: Boolean, val hasTemp: Boolean)

    val ALL: List<T> = listOf(
        T("day", "Ngày âm gọn", "Số ngày lớn, âm lịch Can Chi, Hoàng đạo và Trực.", "2x2", TplDay::class.java, R.layout.tpl_day, true, false),
        T("weather", "Thời tiết lớn", "Biểu tượng, nhiệt độ, khoảng nhiệt và chất lượng không khí.", "2x2", TplWeather::class.java, R.layout.tpl_weather, false, true),
        T("hd", "Giờ Hoàng đạo", "Giờ Hoàng đạo đang diễn ra, Hỷ Thần và Tài Thần.", "2x2", TplHd::class.java, R.layout.tpl_hd, false, false),
        T("count", "Đếm ngược sự kiện", "Ngày giỗ, Rằm, Mùng 1, ngày lễ hoặc tiết khí gần nhất.", "2x2", TplCount::class.java, R.layout.tpl_count, true, false),
        T("lcd", "Digital LCD", "Đồng hồ số LCD có số mờ nền và giây, kèm pin và thời tiết.", "4x2", TplLcd::class.java, R.layout.tpl_lcd, true, true),
        T("sys", "Hệ thống · Lịch tuần", "Đồng hồ lớn, pin, nhiệt độ máy, RAM, ổ cứng và dải tuần.", "4x2", TplSys::class.java, R.layout.tpl_sys, true, false),
        T("bigwx", "Đồng hồ lớn · Thời tiết", "Đồng hồ lớn, thẻ thời tiết có biểu tượng và dải tuần.", "4x2", TplBigwx::class.java, R.layout.tpl_bigwx, true, true),
        T("dual", "Mặt số đôi", "Hai ô: ngày giờ âm lịch và thời tiết.", "4x2", TplDual::class.java, R.layout.tpl_dual, true, true),
        T("stats", "Lịch tuần & Máy", "Dải tuần âm lịch và 4 ô pin, RAM, bộ nhớ, nhiệt pin.", "4x2", TplStats::class.java, R.layout.tpl_stats, true, false),
        T("bento", "Ô Bento đa năng", "Đồng hồ, mặt trời mọc lặn, thời tiết và pin.", "4x2", TplBento::class.java, R.layout.tpl_bento, true, true),
        T("flip", "HTC · Đồng hồ lật", "Hai thẻ lật lớn, ngày âm lịch, thẻ pin và thời tiết.", "4x3", TplFlip::class.java, R.layout.tpl_flip, true, true),
        T("vert", "Dọc · Dự báo 4 ngày", "Giờ xếp dọc, thời tiết, dải tuần và dự báo 4 ngày.", "4x3", TplVert::class.java, R.layout.tpl_vert, true, true),
        T("month2", "Lịch tháng đôi", "Đồng hồ và thời tiết bên trái, lịch tháng âm dương bên phải.", "4x3", TplMonth2::class.java, R.layout.tpl_month2, true, false),
        T("month", "Lịch tháng lớn", "Lịch tháng âm dương, bấm ‹ › để đổi tháng.", "4x4", TplMonth::class.java, R.layout.tpl_month, false, false),
        T("fc7", "Dự báo 7 ngày", "Giờ, thời tiết, dải tuần, dự báo 7 ngày, không khí và giờ Hoàng đạo.", "4x4", TplFc7::class.java, R.layout.tpl_fc7, true, true)
    )

    /** Kích thước xem trước (dp) theo số ô. */
    fun sizeDp(size: String): Pair<Int, Int> = when (size) {
        "2x2" -> Pair(165, 170)
        "4x2" -> Pair(343, 180)
        "4x3" -> Pair(343, 265)
        "4x4" -> Pair(343, 355)
        else -> Pair(343, 180)
    }

    private val DOW = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")

    // ------------------------------------------------------------------ dữ liệu
    private class Wx(val temp: Int, val code: Int, val desc: String, val icon: String,
                     val hi: Int, val lo: Int, val rain: Int, val j: JSONObject)

    private fun wxOf(p: SharedPreferences): Wx? {
        val raw = p.getString("wjson", null) ?: return null
        return try {
            val j = JSONObject(raw)
            val cur = j.getJSONObject("current")
            val dl = j.getJSONObject("daily")
            val code = cur.getInt("weather_code")
            Wx(Math.round(cur.getDouble("temperature_2m")).toInt(), code, Weather.desc(code), Weather.icon(code),
                Math.round(dl.getJSONArray("temperature_2m_max").getDouble(0)).toInt(),
                Math.round(dl.getJSONArray("temperature_2m_min").getDouble(0)).toInt(),
                dl.getJSONArray("precipitation_probability_max").optInt(0), j)
        } catch (e: Exception) {
            null
        }
    }

    private fun deg(x: Double): String = if (x.isNaN()) "--" else "${Math.round(x)}°"

    private fun aqiLine(p: SharedPreferences, full: Boolean): String {
        val raw = p.getString("ajson", null) ?: return "Chất lượng không khí: đang tải…"
        return try {
            val cur = JSONObject(raw).getJSONObject("current")
            val aqi = cur.optDouble("us_aqi", -1.0)
            if (aqi < 0) return "Chất lượng không khí: chưa có dữ liệu"
            val a = Math.round(aqi).toInt()
            val i = Renderer.aqiInfo(a)
            val pm = cur.optDouble("pm2_5", -1.0)
            var s = "${i.first} AQI $a • ${i.second}"
            if (full && pm >= 0) s += " • PM2.5 ${Math.round(pm)} µg/m³"
            s
        } catch (e: Exception) {
            "Chất lượng không khí: chưa có dữ liệu"
        }
    }

    private class Stats(val bat: Int, val temp: Double, val ram: Int, val disk: Int)

    private fun stats(c: Context): Stats {
        var bat = 0
        var temp = 0.0
        val b = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (b != null) {
            val scale = b.getIntExtra("scale", 100).coerceAtLeast(1)
            bat = b.getIntExtra("level", 0) * 100 / scale
            temp = b.getIntExtra("temperature", 0) / 10.0
        }
        var ram = 0
        try {
            val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            if (mi.totalMem > 0) ram = ((mi.totalMem - mi.availMem) * 100 / mi.totalMem).toInt()
        } catch (e: Exception) {
        }
        var disk = 0
        try {
            val sf = StatFs(Environment.getDataDirectory().path)
            val total = sf.blockCountLong * sf.blockSizeLong
            val free = sf.availableBlocksLong * sf.blockSizeLong
            if (total > 0) disk = ((total - free) * 100 / total).toInt()
        } catch (e: Exception) {
        }
        return Stats(bat, temp, ram, disk)
    }

    // ------------------------------------------------------------------ khung dựng chung
    private class B(val c: Context, val t: T) {
        val v = RemoteViews(c.packageName, t.layout)
        val p: SharedPreferences = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        val st: Renderer.Style
        val now: Calendar = Calendar.getInstance()
        val dm: Float = c.resources.displayMetrics.density
        val sc: Float
        val main: Int
        val sub: Int
        val d: Int = now.get(Calendar.DAY_OF_MONTH)
        val mo: Int = now.get(Calendar.MONTH) + 1
        val y: Int = now.get(Calendar.YEAR)
        val hour: Int = now.get(Calendar.HOUR_OF_DAY)
        val dow: Int = now.get(Calendar.DAY_OF_WEEK)
        val info: Lunar.DayInfo = Lunar.analyze(d, mo, y)
        val fontC: Int = Fonts.index(p, t.key, true)
        val fontT: Int = Fonts.index(p, t.key, false)
        val place: String = p.getString("name", "Nênh") ?: "Nênh"

        init {
            val base = Renderer.styleFrom(p)
            st = base.copy(radius = maxOf(base.radius, Renderer.minRadiusDp(c)))
            sc = st.scale / 100f
            main = st.text
            sub = Renderer.withAlpha(main, 190)
            val sz = Renderer.bgSize(t.size)
            v.setImageViewBitmap(R.id.bg_img, Renderer.makeBg(sz.first, sz.second, st, sz.third, dm))
            Renderer.applyFx(c, v, p, st, sz, dm)
        }

        fun id(name: String): Int = c.resources.getIdentifier(name, "id", c.packageName)

        fun txt(id: Int, text: CharSequence, color: Int, sp: Float) {
            v.setTextViewText(id, text)
            v.setTextColor(id, color)
            v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp * sc)
        }

        fun vis(id: Int, on: Boolean) = v.setViewVisibility(id, if (on) View.VISIBLE else View.GONE)

        fun hm(): String = if (p.getBoolean("h24", true)) "HH:mm" else "hh:mm"
        fun hh(): String = if (p.getBoolean("h24", true)) "HH" else "hh"

        /** Đồng hồ (TextClock) có biến thể phông. */
        fun clock(base: String, fmt: String, sp: Float) {
            val id = Fonts.show(c, v, base, fontC)
            v.setCharSequence(id, "setFormat24Hour", fmt)
            v.setCharSequence(id, "setFormat12Hour", fmt)
            v.setTextColor(id, st.clock)
            v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp * sc * Fonts.SCALE[fontC])
        }

        /** Số (ngày lớn, nhiệt độ...) có biến thể phông. clockFont = true thì dùng phông giờ, ngược lại phông nhiệt độ. */
        fun num(base: String, text: CharSequence, sp: Float, color: Int, clockFont: Boolean) {
            val f = if (clockFont) fontC else fontT
            val id = Fonts.show(c, v, base, f)
            v.setTextViewText(id, text)
            v.setTextColor(id, color)
            v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp * sc * Fonts.SCALE[f])
        }

        fun tiles(vararg ids: Int) {
            val bmp = Renderer.makeRound(320, 160, st.footColor, st.footAlpha, 16, 500f, dm)
            for (i in ids) v.setImageViewBitmap(i, bmp)
        }

        fun week() {
            vis(R.id.week_area, p.getBoolean("show_week", true))
            Renderer.fillWeek(c, v, st, p.getInt("acc", 0))
        }

        fun linkAll() {
            Links.pending(c, Links.CLOCK, 1)?.let { v.setOnClickPendingIntent(R.id.clock_area, it) }
            Links.pending(c, Links.WEATHER, 2)?.let { v.setOnClickPendingIntent(R.id.weather_area, it) }
            Links.pending(c, Links.CAL, 3)?.let {
                v.setOnClickPendingIntent(R.id.date_area, it)
                v.setOnClickPendingIntent(R.id.week_area, it)
            }
        }

        fun lunarTxt(): String {
            val l = info.lunar
            return "${l.day}/${l.month}${if (l.leap) " nhuận" else ""} ÂL"
        }
    }

    fun build(c: Context, key: String): RemoteViews {
        val t = ALL.firstOrNull { it.key == key } ?: ALL[0]
        return when (t.key) {
            "day" -> day(B(c, t))
            "weather" -> weather(B(c, t))
            "hd" -> hd(B(c, t))
            "count" -> count(B(c, t))
            "lcd" -> lcd(B(c, t))
            "sys" -> sys(B(c, t))
            "bigwx" -> bigwx(B(c, t))
            "dual" -> dual(B(c, t))
            "stats" -> statsTpl(B(c, t))
            "bento" -> bento(B(c, t))
            "flip" -> flip(B(c, t))
            "vert" -> vert(B(c, t))
            "month2" -> month(B(c, t), false)
            "month" -> month(B(c, t), true)
            else -> fc7(B(c, t))
        }
    }

    // ------------------------------------------------------------------ 2x2
    private fun day(b: B): RemoteViews {
        b.txt(R.id.td_dow, DOW[b.dow], b.sub, 12f)
        b.txt(R.id.td_month, "Thg ${b.mo}", b.sub, 12f)
        b.num("td_day", b.d.toString(), 60f, b.st.clock, true)
        b.txt(R.id.td_lunar, b.lunarTxt(), b.st.temp, 14f)
        b.txt(R.id.td_can, "${b.info.canChiDay} • ${b.info.canChiYear}", b.sub, 11f)
        b.txt(R.id.td_hd, if (b.info.isHd) "Hoàng đạo" else "Hắc đạo", b.main, 11f)
        b.v.setInt(R.id.td_hd, "setBackgroundResource", if (b.info.isHd) R.drawable.bg_chip_good else R.drawable.bg_chip_bad)
        b.txt(R.id.td_truc, b.info.truc, b.main, 11f)
        b.v.setInt(R.id.td_truc, "setBackgroundResource", R.drawable.bg_chip_neutral)
        b.linkAll()
        return b.v
    }

    private fun weather(b: B): RemoteViews {
        val w = wxOf(b.p)
        b.txt(R.id.tw_loc, "📍 ${b.place}", b.sub, 11f)
        if (w != null) {
            b.txt(R.id.tw_icon, w.icon, b.st.temp, 38f)
            b.num("tw_temp", "${w.temp}°", 40f, b.st.temp, false)
            b.txt(R.id.tw_desc, w.desc, b.main, 13f)
            b.txt(R.id.tw_range, "↑${w.hi}° ↓${w.lo}° • 💧${w.rain}%", b.sub, 11f)
        } else {
            b.txt(R.id.tw_icon, "🌡️", b.st.temp, 38f)
            b.num("tw_temp", "--°", 40f, b.st.temp, false)
            b.txt(R.id.tw_desc, "Đang tải thời tiết…", b.main, 13f)
            b.txt(R.id.tw_range, "", b.sub, 11f)
        }
        b.txt(R.id.tw_aqi, aqiLine(b.p, false), b.main, 11f)
        b.linkAll()
        return b.v
    }

    private fun hd(b: B): RemoteViews {
        val i = b.info
        b.txt(R.id.th_title, "Ngày ${i.canChiDay} • ${if (i.isHd) "Hoàng đạo" else "Hắc đạo"}", b.main, 12f)
        b.txt(R.id.th_gio, "⏰ " + Lunar.gioHdText(i.chiD, b.hour), b.st.temp, 12f)
        b.txt(R.id.th_hours, "Các giờ Hoàng đạo: ${i.gioHd}", b.sub, 10f)
        b.txt(R.id.th_huong, "🧭 Hỷ Thần: ${i.hy}\n💰 Tài Thần: ${i.tai}", b.main, 11f)
        b.linkAll()
        return b.v
    }

    private class Cand(val name: String, val date: LocalDate, val user: Boolean)

    private fun count(b: B): RemoteViews {
        val today = LocalDate.now()
        val list = ArrayList<Cand>()
        for (e in Events.load(b.c)) {
            val n = Events.next(e, today)
            if (n != null) list.add(Cand("🕯️ ${e.name}", n, true))
        }
        for ((k, name) in Events.LUNAR_HOLIDAYS) {
            val n = Events.next(Events.Ev(0L, name, k.first, k.second, true), today)
            if (n != null) list.add(Cand("🎉 $name", n, false))
        }
        for ((k, name) in Events.SOLAR_HOLIDAYS) {
            val n = Events.next(Events.Ev(0L, name, k.first, k.second, false), today)
            if (n != null) list.add(Cand("🎉 $name", n, false))
        }
        var found = 0
        for (i in 0..40) {
            val dd = today.plusDays(i.toLong())
            val l = Lunar.convert(dd.dayOfMonth, dd.monthValue, dd.year)
            if (l.day == 1 || l.day == 15) {
                list.add(Cand(if (l.day == 1) "🌙 Mùng 1 tháng ${l.month}" else "🌕 Rằm tháng ${l.month}", dd, false))
                found++
                if (found >= 2) break
            }
        }
        for (yy in today.year..(today.year + 1)) {
            for (tm in Lunar.solarTerms(yy)) {
                val dd = LocalDate.of(tm[3], tm[2], tm[1])
                if (!dd.isBefore(today)) {
                    list.add(Cand("🌾 Tiết ${Lunar.TERM_NAMES[tm[0]]}", dd, false))
                    break
                }
            }
        }
        val nearest = list.minByOrNull { it.date.toEpochDay() }
        val userNear = list.filter { it.user }.minByOrNull { it.date.toEpochDay() }
        val pick = if (userNear != null && ChronoUnit.DAYS.between(today, userNear.date) <= 60) userNear else nearest
        if (pick == null) {
            b.txt(R.id.tc_title, "Chưa có sự kiện", b.main, 12f)
            b.num("tc_days", "--", 48f, b.st.clock, true)
            b.txt(R.id.tc_unit, "", b.sub, 12f)
            b.txt(R.id.tc_date, "", b.sub, 10f)
        } else {
            val days = ChronoUnit.DAYS.between(today, pick.date)
            val l = Lunar.convert(pick.date.dayOfMonth, pick.date.monthValue, pick.date.year)
            b.txt(R.id.tc_title, pick.name, b.main, 12f)
            b.num("tc_days", if (days == 0L) "Nay" else days.toString(), 48f, b.st.clock, true)
            b.txt(R.id.tc_unit, if (days == 0L) "là ngày này" else "ngày nữa", b.sub, 12f)
            b.txt(R.id.tc_date, "${pick.date.dayOfMonth}/${pick.date.monthValue}/${pick.date.year} (${l.day}/${l.month} ÂL)", b.sub, 10f)
        }
        b.linkAll()
        return b.v
    }

    // ------------------------------------------------------------------ 4x2
    private fun lcd(b: B): RemoteViews {
        val w = wxOf(b.p)
        val l = b.info.lunar
        b.txt(R.id.lc_top, "${DOW[b.dow]} • ${b.d}/${b.mo}/${b.y} • ${l.day}/${l.month} ÂL", b.sub, 11f)
        b.clock("lc_clock", b.hm(), 56f)
        b.clock("lc_sec", "ss", 22f)
        val ghost = b.fontC == 1
        b.vis(R.id.lc_ghost, ghost)
        if (ghost) {
            b.v.setTextColor(R.id.lc_ghost, Renderer.withAlpha(b.st.clock, 38))
            b.v.setTextViewTextSize(R.id.lc_ghost, TypedValue.COMPLEX_UNIT_SP, 56f * b.sc * Fonts.SCALE[1])
        }
        val s = stats(b.c)
        b.txt(R.id.lc_bat, "🔋 ${s.bat}% • ${s.temp}°C", b.main, 12f)
        b.txt(R.id.lc_icon, w?.icon ?: "🌡️", b.st.temp, 20f)
        b.num("lc_temp", if (w != null) "${w.temp}°" else "--°", 20f, b.st.temp, false)
        b.txt(R.id.lc_desc, w?.desc ?: "Đang tải…", b.sub, 10f)
        b.tiles(R.id.lc_bat_bg, R.id.lc_wx_bg)
        b.linkAll()
        return b.v
    }

    private fun statTile(b: B, prefix: String, i: Int, label: String, value: String, pct: Int) {
        b.txt(b.id("$prefix${i}_l"), label, b.sub, 9f)
        b.txt(b.id("$prefix${i}_v"), value, b.main, if (prefix == "sy") 12f else 13f)
        b.v.setProgressBar(b.id("$prefix${i}_p"), 100, pct.coerceIn(0, 100), false)
    }

    private fun sys(b: B): RemoteViews {
        val l = b.info.lunar
        b.clock("sy_clock", b.hm(), 46f)
        b.txt(R.id.sy_date, "${DOW[b.dow]}, ${b.d} tháng ${b.mo}", b.main, 12f)
        b.txt(R.id.sy_lunar, "Âm lịch: ${l.day} tháng ${l.month}", b.sub, 11f)
        val s = stats(b.c)
        statTile(b, "sy", 0, "PIN", "${s.bat}%", s.bat)
        statTile(b, "sy", 1, "NHIỆT ĐỘ", "${s.temp}°C", (s.temp * 100 / 60).toInt())
        statTile(b, "sy", 2, "RAM", "${s.ram}%", s.ram)
        statTile(b, "sy", 3, "Ổ CỨNG", "${s.disk}%", s.disk)
        b.tiles(R.id.sy0_bg, R.id.sy1_bg, R.id.sy2_bg, R.id.sy3_bg)
        b.week()
        b.linkAll()
        return b.v
    }

    private fun bigwx(b: B): RemoteViews {
        val w = wxOf(b.p)
        val s = stats(b.c)
        val l = b.info.lunar
        b.clock("bw_clock", b.hm(), 48f)
        b.txt(R.id.bw_date, "${DOW[b.dow]}, ${b.d} tháng ${b.mo}", b.main, 12f)
        b.txt(R.id.bw_lunar, "Âm lịch: ${l.day} tháng ${l.month}", b.sub, 11f)
        b.txt(R.id.bw_bat, "🔋 ${s.bat}%", b.sub, 10f)
        b.num("bw_temp", if (w != null) "${w.temp}°" else "--°", 30f, b.st.temp, false)
        b.txt(R.id.bw_loc, "📍 ${b.place}", b.main, 11f)
        b.txt(R.id.bw_icon, w?.icon ?: "🌡️", b.st.temp, 28f)
        b.txt(R.id.bw_desc, w?.desc ?: "Đang tải…", b.main, 12f)
        b.txt(R.id.bw_range, if (w != null) "${w.lo}°-${w.hi}° • Mưa ${w.rain}%" else "", b.sub, 9f)
        b.tiles(R.id.bw_card_bg)
        b.week()
        b.linkAll()
        return b.v
    }

    private fun dual(b: B): RemoteViews {
        val w = wxOf(b.p)
        val l = b.info.lunar
        b.txt(R.id.tu_date, "${DOW[b.dow]}, ${b.d}/${b.mo}/${b.y}", b.main, 11f)
        b.clock("tu_clock", b.hm(), 36f)
        b.txt(R.id.tu_lunar, "Âm lịch: ${l.day}/${l.month} • ${Lunar.yearCanChi(l.year)}", b.sub, 10f)
        b.txt(R.id.tu_loc, "📍 ${b.place}", b.main, 11f)
        b.txt(R.id.tu_icon, w?.icon ?: "🌡️", b.st.temp, 30f)
        b.num("tu_temp", if (w != null) "${w.temp}°" else "--°", 32f, b.st.temp, false)
        b.txt(R.id.tu_desc, w?.desc ?: "Đang tải…", b.main, 12f)
        b.txt(R.id.tu_range, if (w != null) "Cao ${w.hi}° • Thấp ${w.lo}°" else "", b.sub, 10f)
        b.tiles(R.id.tu_l_bg, R.id.tu_r_bg)
        b.linkAll()
        return b.v
    }

    private fun statsTpl(b: B): RemoteViews {
        val l = b.info.lunar
        b.clock("ts_clock", b.hm(), 30f)
        b.txt(R.id.ts_date, "${DOW[b.dow]}, ${b.d} Thg ${b.mo}", b.main, 12f)
        b.txt(R.id.ts_lunar, "${l.day}/${l.month} ÂL • ${Lunar.yearCanChi(l.year)}", b.sub, 10f)
        val s = stats(b.c)
        statTile(b, "ts", 0, "PIN", "${s.bat}%", s.bat)
        statTile(b, "ts", 1, "RAM", "${s.ram}%", s.ram)
        statTile(b, "ts", 2, "BỘ NHỚ", "${s.disk}%", s.disk)
        statTile(b, "ts", 3, "NHIỆT PIN", "${s.temp}°C", (s.temp * 100 / 60).toInt())
        b.tiles(R.id.ts0_bg, R.id.ts1_bg, R.id.ts2_bg, R.id.ts3_bg)
        b.week()
        b.linkAll()
        return b.v
    }

    private fun bento(b: B): RemoteViews {
        val w = wxOf(b.p)
        val s = stats(b.c)
        val l = b.info.lunar
        var rise = "--:--"
        var set = "--:--"
        try {
            val dl = w?.j?.getJSONObject("daily")
            rise = dl?.getJSONArray("sunrise")?.getString(0)?.substring(11, 16) ?: rise
            set = dl?.getJSONArray("sunset")?.getString(0)?.substring(11, 16) ?: set
        } catch (e: Exception) {
        }
        b.clock("tb_clock", b.hm(), 40f)
        b.txt(R.id.tb_date, "${DOW[b.dow]}, ${b.d}/${b.mo}", b.main, 11f)
        b.txt(R.id.tb_lunar, "${l.day}/${l.month} ÂL • ${Lunar.yearCanChi(l.year)}", b.sub, 10f)
        b.txt(R.id.tb_rise_l, "MẶT TRỜI MỌC", b.sub, 9f)
        b.txt(R.id.tb_rise, "🌅 $rise", b.main, 15f)
        b.txt(R.id.tb_set_l, "MẶT TRỜI LẶN", b.sub, 9f)
        b.txt(R.id.tb_set, "🌇 $set", b.main, 15f)
        b.txt(R.id.tb_icon, w?.icon ?: "🌡️", b.st.temp, 22f)
        b.num("tb_temp", if (w != null) "${w.temp}°" else "--°", 22f, b.st.temp, false)
        b.txt(R.id.tb_desc, w?.desc ?: "Đang tải…", b.sub, 10f)
        b.txt(R.id.tb_bat_l, "PIN • ${s.temp}°C", b.sub, 9f)
        b.txt(R.id.tb_bat, "🔋 ${s.bat}%", b.main, 14f)
        b.tiles(R.id.tb_big_bg, R.id.tb_rise_bg, R.id.tb_set_bg, R.id.tb_wx_bg, R.id.tb_bat_bg)
        b.linkAll()
        return b.v
    }

    // ------------------------------------------------------------------ 4x3
    private fun flip(b: B): RemoteViews {
        val w = wxOf(b.p)
        val s = stats(b.c)
        val l = b.info.lunar
        b.clock("tf_h", b.hh(), 84f)
        b.clock("tf_m", "mm", 84f)
        b.txt(R.id.tf_date, "${if (b.dow == 1) "CN" else "Thứ ${b.dow}"} • ${"%02d".format(b.d)}/${"%02d".format(b.mo)}", b.main, 12f)
        b.txt(R.id.tf_lunar, "Âm lịch: ${l.day}/${l.month}", b.sub, 11f)
        b.txt(R.id.tf_brand, "📍 ${b.place}", b.sub, 11f)
        b.txt(R.id.tf_bat, "🔋 ${s.bat}%", b.main, 14f)
        b.txt(R.id.tf_bt, "🌡 ${s.temp}°C", b.main, 13f)
        b.txt(R.id.tf_icon, w?.icon ?: "🌡️", b.st.temp, 24f)
        b.num("tf_temp", if (w != null) "${w.temp}°" else "--°", 28f, b.st.temp, false)
        b.txt(R.id.tf_desc, if (w != null) "${w.desc} • ${w.rain}%" else "Đang tải…", b.sub, 10f)
        b.tiles(R.id.tf_h_bg, R.id.tf_m_bg, R.id.tf_bat_bg)
        b.linkAll()
        return b.v
    }

    private fun vert(b: B): RemoteViews {
        val w = wxOf(b.p)
        val s = stats(b.c)
        val l = b.info.lunar
        b.clock("vt_h", b.hh(), 44f)
        b.clock("vt_m", "mm", 44f)
        b.txt(R.id.vt_bat, "🔋 ${s.bat}% • ${s.temp}°C", b.main, 11f)
        b.txt(R.id.vt_date, "${DOW[b.dow]} · ${"%02d".format(b.d)}/${"%02d".format(b.mo)}", b.main, 12f)
        b.txt(R.id.vt_lunar, "Âm lịch: ${l.day}/${l.month}", b.sub, 11f)
        b.txt(R.id.vt_icon, w?.icon ?: "🌡️", b.st.temp, 24f)
        b.num("vt_temp", if (w != null) "${w.temp}°" else "--°", 30f, b.st.temp, false)
        b.txt(R.id.vt_desc, w?.desc ?: "Đang tải…", b.main, 12f)
        b.txt(R.id.vt_range, if (w != null) "↓${w.lo}° ↑${w.hi}° • ${w.rain}%" else "", b.sub, 10f)
        b.txt(R.id.vt_loc, "📍 ${b.place}", b.sub, 10f)
        val today = LocalDate.now()
        for (i in 0..3) {
            val dd = today.plusDays(i.toLong())
            var ic = "🌡️"
            var rain = "--"
            var tt = "--"
            try {
                val dl = w?.j?.getJSONObject("daily")
                if (dl != null) {
                    ic = Weather.icon(dl.getJSONArray("weather_code").optInt(i, -1))
                    rain = "💧${dl.getJSONArray("precipitation_probability_max").optInt(i, 0)}%"
                    tt = "${deg(dl.getJSONArray("temperature_2m_min").optDouble(i, Double.NaN))}/${deg(dl.getJSONArray("temperature_2m_max").optDouble(i, Double.NaN))}"
                }
            } catch (e: Exception) {
            }
            val lbl = if (i == 0) "HÔM NAY" else if (dd.dayOfWeek.value == 7) "CN" else "THỨ ${dd.dayOfWeek.value + 1}"
            b.txt(b.id("vt${i}_l"), lbl, b.sub, 10f)
            b.txt(b.id("vt${i}_i"), ic, b.main, 18f)
            b.txt(b.id("vt${i}_p"), rain, b.sub, 10f)
            b.txt(b.id("vt${i}_t"), tt, b.main, 12f)
        }
        b.tiles(R.id.vt_bat_bg, R.id.vt_fc_bg)
        b.week()
        b.linkAll()
        return b.v
    }

    private fun navPi(c: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(c, code, Intent(c, TplMonth::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Lịch tháng: nav = true (4x4) có nút ‹ › đổi tháng; nav = false (đôi 4x3) kèm đồng hồ và thời tiết bên trái. */
    private fun month(b: B, nav: Boolean): RemoteViews {
        val red = Color.parseColor("#DC2626")
        val off = if (nav) b.p.getInt("cal_off", 0) else 0
        val ym = YearMonth.now().plusMonths(off.toLong())
        val today = LocalDate.now()
        val offset = ym.atDay(1).dayOfWeek.value - 1
        val len = ym.lengthOfMonth()
        val info15 = Lunar.analyze(15, ym.monthValue, ym.year)
        val solarSp = if (nav) 15f else 11f
        val lunarSp = if (nav) 9f else 7f
        b.txt(R.id.mg_title, "Tháng ${ym.monthValue}, ${ym.year}", b.main, if (nav) 16f else 13f)
        b.txt(R.id.mg_sub, "Tháng ${info15.canChiMonth} • Năm ${info15.canChiYear}", b.sub, 10f)
        val names = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        for (i in 0..6) b.txt(b.id("mg_h$i"), names[i], if (i == 6) red else b.sub, 10f)
        val acc = Renderer.accDrawable(b.p.getInt("acc", 0))
        for (idx in 0 until 42) {
            val r = idx / 7
            val col = idx % 7
            val dayNum = idx - offset + 1
            val cell = b.id("mc$r$col")
            val sId = b.id("mc${r}${col}_s")
            val lId = b.id("mc${r}${col}_l")
            if (dayNum in 1..len) {
                val date = ym.atDay(dayNum)
                val lu = Lunar.convert(date.dayOfMonth, date.monthValue, date.year)
                val isToday = date == today
                b.txt(sId, dayNum.toString(), if (isToday) Color.WHITE else if (col == 6) red else b.main, solarSp)
                b.txt(lId, if (lu.day == 1) "${lu.day}/${lu.month}" else lu.day.toString(),
                    if (isToday) Color.WHITE else if (lu.day == 1 || lu.day == 15) b.st.temp else b.sub, lunarSp)
                b.v.setInt(cell, "setBackgroundResource", if (isToday) acc else 0)
            } else {
                b.txt(sId, "", b.main, solarSp)
                b.txt(lId, "", b.sub, lunarSp)
                b.v.setInt(cell, "setBackgroundResource", 0)
            }
        }
        b.vis(R.id.mg_prev, nav)
        b.vis(R.id.mg_next, nav)
        if (nav) {
            b.v.setTextColor(R.id.mg_prev, b.main)
            b.v.setTextColor(R.id.mg_next, b.main)
            b.v.setOnClickPendingIntent(R.id.mg_prev, navPi(b.c, ACTION_PREV, 41))
            b.v.setOnClickPendingIntent(R.id.mg_next, navPi(b.c, ACTION_NEXT, 42))
            b.v.setOnClickPendingIntent(R.id.mg_title, navPi(b.c, ACTION_RESET, 43))
        } else {
            val w = wxOf(b.p)
            b.clock("tm2_clock", b.hm(), 34f)
            b.txt(R.id.tm2_date, "${DOW[b.dow]}, ${b.d} Thg ${b.mo}", b.main, 12f)
            b.txt(R.id.tm2_lunar, "${b.lunarTxt()} • ${b.info.canChiYear}", b.sub, 10f)
            b.txt(R.id.tm2_wx, if (w != null) "${w.icon} ${w.temp}° ${w.desc}" else "Đang tải thời tiết…", b.main, 12f)
            b.txt(R.id.tm2_hd, "${if (b.info.isHd) "Hoàng đạo" else "Hắc đạo"} • ${b.info.truc}", b.st.temp, 11f)
            b.linkAll()
        }
        return b.v
    }

    // ------------------------------------------------------------------ 4x4
    private fun fc7(b: B): RemoteViews {
        val w = wxOf(b.p)
        val l = b.info.lunar
        b.clock("t7_clock", b.hm(), 36f)
        b.txt(R.id.t7_date, "${DOW[b.dow]}, ${b.d} Thg ${b.mo}", b.main, 12f)
        b.txt(R.id.t7_lunar, "${l.day}/${l.month} ÂL • ${Lunar.yearCanChi(l.year)}", b.sub, 10f)
        b.txt(R.id.t7_icon, w?.icon ?: "🌡️", b.st.temp, 30f)
        b.num("t7_temp", if (w != null) "${w.temp}°" else "--°", 32f, b.st.temp, false)
        b.txt(R.id.t7_desc, w?.desc ?: "Đang tải…", b.main, 12f)
        val today = LocalDate.now()
        for (i in 0..6) {
            val dd = today.plusDays(i.toLong())
            var ic = "🌡️"
            var hi = "--"
            var lo = "--"
            try {
                val dl = w?.j?.getJSONObject("daily")
                if (dl != null) {
                    ic = Weather.icon(dl.getJSONArray("weather_code").optInt(i, -1))
                    hi = deg(dl.getJSONArray("temperature_2m_max").optDouble(i, Double.NaN))
                    lo = deg(dl.getJSONArray("temperature_2m_min").optDouble(i, Double.NaN))
                }
            } catch (e: Exception) {
            }
            b.txt(b.id("t7_${i}_l"), if (dd.dayOfWeek.value == 7) "CN" else "T${dd.dayOfWeek.value + 1}", b.sub, 10f)
            b.txt(b.id("t7_${i}_i"), ic, b.main, 18f)
            b.txt(b.id("t7_${i}_h"), hi, b.main, 12f)
            b.txt(b.id("t7_${i}_lo"), lo, b.sub, 11f)
        }
        b.txt(R.id.t7_aqi, aqiLine(b.p, true), b.main, 11f)
        b.txt(R.id.t7_gio, "⏰ " + Lunar.gioHdText(b.info.chiD, b.hour), b.main, 11f)
        b.tiles(R.id.t7_bg, R.id.t7_aqi_bg, R.id.t7_gio_bg)
        b.week()
        b.linkAll()
        return b.v
    }
}
