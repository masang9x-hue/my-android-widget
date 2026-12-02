package com.example.vnwidget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Ngày giỗ & sự kiện do người dùng lưu (âm lịch hoặc dương lịch, lặp lại hằng năm). */
object Events {
    class Ev(val id: Long, val name: String, val d: Int, val m: Int, val lunar: Boolean)

    val LUNAR_HOLIDAYS = mapOf(
        Pair(1, 1) to "Tết Nguyên Đán", Pair(15, 1) to "Rằm tháng Giêng (Thượng Nguyên)",
        Pair(3, 3) to "Tết Hàn Thực", Pair(10, 3) to "Giỗ Tổ Hùng Vương", Pair(15, 4) to "Lễ Phật Đản",
        Pair(5, 5) to "Tết Đoan Ngọ", Pair(15, 7) to "Rằm tháng Bảy (Vu Lan)", Pair(15, 8) to "Tết Trung Thu",
        Pair(23, 12) to "Ông Táo chầu trời"
    )
    val SOLAR_HOLIDAYS = mapOf(
        Pair(1, 1) to "Tết Dương lịch", Pair(14, 2) to "Valentine", Pair(8, 3) to "Quốc tế Phụ nữ",
        Pair(30, 4) to "Giải phóng miền Nam", Pair(1, 5) to "Quốc tế Lao động", Pair(1, 6) to "Quốc tế Thiếu nhi",
        Pair(2, 9) to "Quốc khánh", Pair(20, 10) to "Phụ nữ Việt Nam", Pair(20, 11) to "Nhà giáo Việt Nam",
        Pair(25, 12) to "Giáng sinh"
    )

    private fun prefs(c: Context) = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)

    fun load(c: Context): MutableList<Ev> {
        val out = ArrayList<Ev>()
        try {
            val arr = JSONArray(prefs(c).getString("events", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Ev(o.getLong("id"), o.getString("name"), o.getInt("d"), o.getInt("m"), o.getBoolean("lunar")))
            }
        } catch (e: Exception) {
        }
        return out
    }

    fun save(c: Context, list: List<Ev>) {
        val arr = JSONArray()
        for (e in list) {
            val o = JSONObject()
            o.put("id", e.id)
            o.put("name", e.name)
            o.put("d", e.d)
            o.put("m", e.m)
            o.put("lunar", e.lunar)
            arr.put(o)
        }
        prefs(c).edit().putString("events", arr.toString()).apply()
    }

    /** Ngày dương lịch gần nhất (từ hôm nay trở đi) của sự kiện. */
    fun next(ev: Ev, today: LocalDate): LocalDate? {
        var best: LocalDate? = null
        for (y in (today.year - 1)..(today.year + 1)) {
            var date: LocalDate? = null
            if (ev.lunar) {
                val r = Lunar.lunarToSolar(ev.d, ev.m, y, false)
                if (r != null) {
                    try {
                        val s = LocalDate.of(r[2], r[1], r[0])
                        val chk = Lunar.convert(s.dayOfMonth, s.monthValue, s.year)
                        if (chk.day == ev.d && chk.month == ev.m) date = s
                    } catch (e: Exception) {
                    }
                }
            } else {
                try { date = LocalDate.of(y, ev.m, ev.d) } catch (e: Exception) { }
            }
            val dd = date
            if (dd != null && !dd.isBefore(today)) {
                val b = best
                if (b == null || dd.isBefore(b)) best = dd
            }
        }
        return best
    }
}
