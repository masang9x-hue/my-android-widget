package com.example.vnwidget

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** Thuật toán âm lịch Hồ Ngọc Đức (múi giờ UTC+7) và phân tích ngày vạn niên. */
object Lunar {
    private const val TZ = 7.0
    val CAN = arrayOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    val CHI = arrayOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")
    private val TRUC = arrayOf("Trực Kiến", "Trực Trừ", "Trực Mãn", "Trực Bình", "Trực Định", "Trực Chấp",
        "Trực Phá", "Trực Nguy", "Trực Thành", "Trực Thu", "Trực Khai", "Trực Bế")
    private val SAO = arrayOf(
        "Giác Mộc Giao", "Cang Kim Long", "Đê Thổ Lạc", "Phòng Nhật Thố", "Tâm Nguyệt Hồ", "Vĩ Hỏa Hổ", "Cơ Thủy Báo",
        "Đẩu Mộc Giải", "Ngưu Kim Ngưu", "Nữ Thổ Bức", "Hư Nhật Thử", "Nguy Nguyệt Yến", "Thất Hỏa Trư", "Bích Thủy Du",
        "Khuê Mộc Lang", "Lâu Kim Cẩu", "Vị Thổ Trĩ", "Mão Nhật Kê", "Tất Nguyệt Ô", "Chủy Hỏa Hầu", "Sâm Thủy Viên",
        "Tỉnh Mộc Hãn", "Quỷ Kim Dương", "Liễu Thổ Chương", "Tinh Nhật Mã", "Trương Nguyệt Lộc", "Dực Hỏa Xà", "Chẩn Thủy Dẫn")
    private val LUC = arrayOf("Đại An", "Lưu Niên", "Tốc Hỷ", "Xích Khẩu", "Tiểu Cát", "Không Vong")
    private val NAP_AM = arrayOf(
        "Hải Trung Kim", "Lư Trung Hỏa", "Đại Lâm Mộc", "Lộ Bàng Thổ", "Kiếm Phong Kim", "Sơn Đầu Hỏa",
        "Giản Hạ Thủy", "Thành Đầu Thổ", "Bạch Lạp Kim", "Dương Liễu Mộc", "Tuyền Trung Thủy", "Ốc Thượng Thổ",
        "Tích Lịch Hỏa", "Tùng Bách Mộc", "Trường Lưu Thủy", "Sa Trung Kim", "Sơn Hạ Hỏa", "Bình Địa Mộc",
        "Bích Thượng Thổ", "Kim Bạch Kim", "Phúc Đăng Hỏa", "Thiên Hà Thủy", "Đại Trạch Thổ", "Thoa Xuyến Kim",
        "Tang Đố Mộc", "Đại Khê Thủy", "Sa Trung Thổ", "Thiên Thượng Hỏa", "Thạch Lựu Mộc", "Đại Hải Thủy")
    private val HY = arrayOf("Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam")
    private val TAI = arrayOf("Đông Nam", "Đông Nam", "Chính Đông", "Chính Đông", "Chính Bắc",
        "Chính Nam", "Tây Nam", "Tây Nam", "Chính Tây", "Chính Tây")
    private val GIO_HD = arrayOf(
        "Tý (23-1h), Sửu (1-3h), Mão (5-7h), Ngọ (11-13h), Thân (15-17h), Dậu (17-19h)",
        "Dần (3-5h), Mão (5-7h), Tỵ (9-11h), Thân (15-17h), Tuất (19-21h), Hợi (21-23h)",
        "Tý (23-1h), Sửu (1-3h), Thìn (7-9h), Tỵ (9-11h), Mùi (13-15h), Tuất (19-21h)",
        "Tý (23-1h), Dần (3-5h), Mão (5-7h), Ngọ (11-13h), Mùi (13-15h), Dậu (17-19h)",
        "Dần (3-5h), Thìn (7-9h), Tỵ (9-11h), Thân (15-17h), Dậu (17-19h), Hợi (21-23h)",
        "Sửu (1-3h), Thìn (7-9h), Ngọ (11-13h), Mùi (13-15h), Tuất (19-21h), Hợi (21-23h)")
    private val GIO_HAC = arrayOf(
        "Dần (3-5h), Thìn (7-9h), Tỵ (9-11h), Mùi (13-15h), Tuất (19-21h), Hợi (21-23h)",
        "Tý (23-1h), Sửu (1-3h), Thìn (7-9h), Ngọ (11-13h), Mùi (13-15h), Dậu (17-19h)",
        "Dần (3-5h), Mão (5-7h), Ngọ (11-13h), Thân (15-17h), Dậu (17-19h), Hợi (21-23h)",
        "Sửu (1-3h), Thìn (7-9h), Tỵ (9-11h), Thân (15-17h), Tuất (19-21h), Hợi (21-23h)",
        "Tý (23-1h), Sửu (1-3h), Mão (5-7h), Ngọ (11-13h), Mùi (13-15h), Tuất (19-21h)",
        "Tý (23-1h), Dần (3-5h), Mão (5-7h), Tỵ (9-11h), Thân (15-17h), Dậu (17-19h)")
    /** Các chi của ngày Hoàng đạo, theo chi của tháng (0 = Tý ... 11 = Hợi). */
    private val HD = arrayOf(
        intArrayOf(8, 9, 0, 1, 3, 6), intArrayOf(10, 11, 2, 3, 5, 8), intArrayOf(0, 1, 4, 5, 7, 10),
        intArrayOf(2, 3, 6, 7, 9, 0), intArrayOf(4, 5, 8, 9, 11, 2), intArrayOf(6, 7, 10, 11, 1, 4),
        intArrayOf(8, 9, 0, 1, 3, 6), intArrayOf(10, 11, 2, 3, 5, 8), intArrayOf(0, 1, 4, 5, 7, 10),
        intArrayOf(2, 3, 6, 7, 9, 0), intArrayOf(4, 5, 8, 9, 11, 2), intArrayOf(6, 7, 10, 11, 1, 4))

    data class Result(val day: Int, val month: Int, val year: Int, val leap: Boolean)

    data class DayInfo(
        val lunar: Result, val canChiDay: String, val canChiMonth: String, val canChiYear: String,
        val chiD: Int, val napAm: String, val xung: String, val truc: String, val sao: String,
        val lucDieu: String, val isHd: Boolean, val hy: String, val tai: String,
        val gioHd: String, val gioHac: String
    )

    fun jd(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var j = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (j < 2299161) j = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        return j
    }

    /** Trả về [ngày, tháng, năm] dương lịch. */
    fun jdToDate(jd: Int): IntArray {
        var b = 0
        val c: Int
        if (jd > 2299160) {
            val a = jd + 32044
            b = (4 * a + 3) / 146097
            c = a - (b * 146097) / 4
        } else {
            c = jd + 32082
        }
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = b * 100 + d - 4800 + m / 10
        return intArrayOf(day, month, year)
    }

    private fun newMoon(k: Int): Int {
        val t = k / 1236.85; val t2 = t * t; val t3 = t2 * t; val dr = PI / 180
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 += -0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 += 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 += -0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 += -0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 += 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val dt = if (t < -11) 0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        else -0.000278 + 0.000265 * t + 0.000262 * t2
        return floor(jd1 + c1 - dt + 0.5 + TZ / 24).toInt()
    }

    private fun sunLongitude(jdn: Int): Int {
        val t = (jdn - 2451545.5 - TZ / 24) / 36525; val t2 = t * t; val dr = PI / 180
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * floor(l / (PI * 2))
        return floor(l / PI * 6).toInt()
    }

    private fun month11(yy: Int): Int {
        val off = jd(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = newMoon(k)
        if (sunLongitude(nm) >= 9) nm = newMoon(k - 1)
        return nm
    }

    private fun leapOffset(a11: Int): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var i = 1
        var arc = sunLongitude(newMoon(k + i))
        var last: Int
        do {
            last = arc; i++
            arc = sunLongitude(newMoon(k + i))
        } while (arc != last && i < 14)
        return i - 1
    }

    fun convert(dd: Int, mm: Int, yy: Int): Result {
        val dayNumber = jd(dd, mm, yy)
        val k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt()
        var monthStart = newMoon(k + 1)
        if (monthStart > dayNumber) monthStart = newMoon(k)
        var a11 = month11(yy)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) { lunarYear = yy; a11 = month11(yy - 1) }
        else { lunarYear = yy + 1; b11 = month11(yy + 1) }
        val lunarDay = dayNumber - monthStart + 1
        val diff = (monthStart - a11) / 29
        var leap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val ld = leapOffset(a11)
            if (diff >= ld) { lunarMonth = diff + 10; if (diff == ld) leap = true }
        }
        if (lunarMonth > 12) lunarMonth -= 12
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1
        return Result(lunarDay, lunarMonth, lunarYear, leap)
    }

    /** Đổi âm sang dương. Trả về [ngày, tháng, năm] hoặc null nếu không hợp lệ. */
    fun lunarToSolar(d: Int, m: Int, y: Int, leap: Boolean): IntArray? {
        val a11: Int
        val b11: Int
        if (m < 11) { a11 = month11(y - 1); b11 = month11(y) }
        else { a11 = month11(y); b11 = month11(y + 1) }
        var off = m - 11
        if (off < 0) off += 12
        if (b11 - a11 > 365) {
            val leapOff = leapOffset(a11)
            var leapMonth = leapOff - 2
            if (leapMonth < 0) leapMonth += 12
            if (leap && m != leapMonth) {
                return null
            } else if (leap || off >= leapOff) {
                off += 1
            }
        }
        val k = floor(0.5 + (a11 - 2415021.076998695) / 29.530588853).toInt()
        return jdToDate(newMoon(k + off) + d - 1)
    }


    val TERM_NAMES = arrayOf("Xuân Phân", "Thanh Minh", "Cốc Vũ", "Lập Hạ", "Tiểu Mãn", "Mang Chủng",
        "Hạ Chí", "Tiểu Thử", "Đại Thử", "Lập Thu", "Xử Thử", "Bạch Lộ", "Thu Phân", "Hàn Lộ",
        "Sương Giáng", "Lập Đông", "Tiểu Tuyết", "Đại Tuyết", "Đông Chí", "Tiểu Hàn", "Đại Hàn",
        "Lập Xuân", "Vũ Thủy", "Kinh Trập")

    private fun sunIdx24(jdn: Int): Int {
        val t = (jdn - 2451545.5 - TZ / 24) / 36525; val t2 = t * t; val dr = PI / 180
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * floor(l / (PI * 2))
        return floor(l / PI * 12).toInt()
    }

    /** 24 tiết khí trong một năm dương lịch: mỗi phần tử là [chỉ số tiết, ngày, tháng, năm]. */
    fun solarTerms(year: Int): List<IntArray> {
        val out = ArrayList<IntArray>()
        val start = jd(1, 1, year)
        val end = jd(31, 12, year)
        var prev = sunIdx24(start)
        for (j in start..end) {
            val nxt = sunIdx24(j + 1)
            if (nxt != prev) {
                val dt = jdToDate(j)
                out.add(intArrayOf(nxt, dt[0], dt[1], dt[2]))
            }
            prev = nxt
        }
        return out
    }

    /** Giờ Hoàng đạo đang diễn ra hoặc kế tiếp của một ngày (theo chi của ngày). */
    fun gioHdText(chiD: Int, hour: Int): String {
        val parts = GIO_HD[chiD % 6].split(", ")
        val re = Regex("\\((\\d+)-(\\d+)h\\)")
        var cur: String? = null
        var next: String? = null
        var best = 99
        for (p in parts) {
            val m = re.find(p) ?: continue
            val s = m.groupValues[1].toInt()
            val e = m.groupValues[2].toInt()
            val inside = if (s < e) (hour >= s && hour < e) else (hour >= s || hour < e)
            if (inside) {
                cur = p
            } else {
                val dist = (s - hour + 24) % 24
                if (dist > 0 && dist < best) { best = dist; next = p }
            }
        }
        return if (cur != null) "Đang là giờ Hoàng đạo: $cur" else "Giờ Hoàng đạo kế tiếp: ${next ?: parts[0]}"
    }

    fun yearCanChi(lunarYear: Int) = "${CAN[(lunarYear + 6) % 10]} ${CHI[(lunarYear + 8) % 12]}"

    fun analyze(d: Int, mo: Int, y: Int): DayInfo {
        val lunar = convert(d, mo, y)
        val jdn = jd(d, mo, y)
        val canD = (jdn + 9) % 10
        val chiD = (jdn + 1) % 12
        val canY = (lunar.year + 6) % 10
        val chiY = (lunar.year + 8) % 12
        val canM = (lunar.year * 12 + lunar.month + 3) % 10
        val chiM = (lunar.month + 1) % 12
        var sex = 0
        for (k in 0 until 60) {
            if (k % 10 == canD && k % 12 == chiD) { sex = k; break }
        }
        val xungChi = CHI[(chiD + 6) % 12]
        return DayInfo(
            lunar = lunar,
            canChiDay = "${CAN[canD]} ${CHI[chiD]}",
            canChiMonth = "${CAN[canM]} ${CHI[chiM]}",
            canChiYear = "${CAN[canY]} ${CHI[chiY]}",
            chiD = chiD,
            napAm = NAP_AM[sex / 2],
            xung = "${CAN[(canD + 4) % 10]} $xungChi, ${CAN[(canD + 6) % 10]} $xungChi",
            truc = TRUC[(chiD - chiM + 12) % 12],
            sao = SAO[(jdn + 11) % 28],
            lucDieu = LUC[(lunar.month + lunar.day - 2) % 6],
            isHd = HD[chiM].contains(chiD),
            hy = HY[canD % 5],
            tai = TAI[canD],
            gioHd = GIO_HD[chiD % 6],
            gioHac = GIO_HAC[chiD % 6]
        )
    }
}
