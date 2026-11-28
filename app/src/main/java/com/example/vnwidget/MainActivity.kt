package com.example.vnwidget

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Calendar
import kotlin.math.ceil

class MainActivity : Activity() {
    private lateinit var p: SharedPreferences
    private lateinit var contentContainer: FrameLayout
    private lateinit var navHome: TextView
    private lateinit var navConvert: TextView
    private lateinit var navTools: TextView

    private var selYear = 2026
    private var selMonth = 11 // 1-12
    private var selDay = 28

    private val DOW_NAMES = arrayOf("Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
    private val CAN = arrayOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    private val CHI = arrayOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")
    private val TRUC_NAMES = arrayOf("Trực Kiến", "Trực Trừ", "Trực Mãn", "Trực Bình", "Trực Định", "Trực Chấp", "Trực Phá", "Trực Nguy", "Trực Thành", "Trực Thu", "Trực Khai", "Trực Bế")
    private val SAO_28 = arrayOf(
        "Giác Mộc Giao", "Cang Kim Long", "Đê Thổ Lạc", "Phòng Nhật Thố", "Tâm Nguyệt Hồ", "Vĩ Hỏa Hổ", "Cơ Thủy Báo",
        "Đẩu Mộc Giải", "Ngưu Kim Ngưu", "Nữ Thổ Bức", "Hư Nhật Thử", "Nguy Nguyệt Yến", "Thất Hỏa Trư", "Bích Thủy Du",
        "Khuê Mộc Lang", "Lâu Kim Cẩu", "Vị Thổ Trĩ", "Mão Nhật Kê", "Tất Nguyệt Ô", "Chủy Hỏa Hầu", "Sâm Thủy Viên",
        "Tỉnh Mộc Hãn", "Quỷ Kim Dương", "Liễu Thổ Chương", "Tinh Nhật Mã", "Trương Nguyệt Lộc", "Dực Hỏa Xà", "Chẩn Thủy Dẫn"
    )
    private val LUC_DIEU = arrayOf("Đại An", "Lưu Niên", "Tốc Hỷ", "Xích Khẩu", "Tiểu Cát", "Không Vong")
    private val NAP_AM_60 = arrayOf(
        "Hải Trung Kim", "Lư Trung Hỏa", "Đại Lâm Mộc", "Lộ Bàng Thổ", "Kiếm Phong Kim", "Sơn Đầu Hỏa",
        "Giản Hạ Thủy", "Thành Đầu Thổ", "Bạch Lạp Kim", "Dương Liễu Mộc", "Tuyền Trung Thủy", "Ốc Thượng Thổ",
        "Tích Lịch Hỏa", "Tùng Bách Mộc", "Trường Lưu Thủy", "Sa Trung Kim", "Sơn Hạ Hỏa", "Bình Địa Mộc",
        "Bích Thượng Thổ", "Kim Bạch Kim", "Phúc Đăng Hỏa", "Thiên Hà Thủy", "Đại Trạch Thổ", "Thoa Xuyến Kim",
        "Tang Đố Mộc", "Đại Khê Thủy", "Sa Trung Thổ", "Thiên Thượng Hỏa", "Thạch Lựu Mộc", "Đại Hải Thủy"
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun roundBg(colorHex: String, radiusDp: Int, strokeColor: String? = null): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(colorHex))
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != null) setStroke(dp(1), Color.parseColor(strokeColor))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        p = getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)

        val now = Calendar.getInstance()
        selYear = now.get(Calendar.YEAR)
        selMonth = now.get(Calendar.MONTH) + 1
        selDay = now.get(Calendar.DAY_OF_MONTH)

        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F1F5F9"))
        }

        // Top Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(TextView(this).apply {
            text = "LỊCH VIỆT"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E1B4B"))
        })
        titleBox.addView(TextView(this).apply {
            text = "${p.getString("name", "Nênh")} • Lịch Vạn Niên & Thời Tiết"
            textSize = 11f
            setTextColor(Color.parseColor("#64748B"))
        })
        header.addView(titleBox, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val btnToday = TextView(this).apply {
            text = "Hôm nay"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#4F46E5"))
            background = roundBg("#EEF2FF", 20)
            setPadding(dp(14), dp(6), dp(14), dp(6))
            setOnClickListener {
                val c = Calendar.getInstance()
                selYear = c.get(Calendar.YEAR)
                selMonth = c.get(Calendar.MONTH) + 1
                selDay = c.get(Calendar.DAY_OF_MONTH)
                switchTab(0)
            }
        }
        header.addView(btnToday)
        mainLayout.addView(header)

        // Scrollable Content Area
        val scrollView = ScrollView(this).apply { isFillViewport = true }
        contentContainer = FrameLayout(this).apply { setPadding(dp(14), dp(14), dp(14), dp(24)) }
        scrollView.addView(contentContainer)
        mainLayout.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Bottom Navigation Bar
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(0, dp(10), 0, dp(10))
            elevation = dp(8).toFloat()
        }
        navHome = createNavItem("📅 Trang chủ") { switchTab(0) }
        navConvert = createNavItem("🔄 Đổi ngày") { switchTab(1) }
        navTools = createNavItem("⚙️ Tiện ích") { switchTab(2) }
        bottomNav.addView(navHome, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bottomNav.addView(navConvert, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bottomNav.addView(navTools, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        mainLayout.addView(bottomNav)

        setContentView(mainLayout)
        switchTab(0)
    }

    private fun createNavItem(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(4))
            setOnClickListener { onClick() }
        }
    }

    private fun switchTab(index: Int) {
        val navs = listOf(navHome, navConvert, navTools)
        navs.forEachIndexed { i, tv ->
            if (i == index) {
                tv.setTextColor(Color.parseColor("#4F46E5"))
                tv.setTypeface(null, Typeface.BOLD)
            } else {
                tv.setTextColor(Color.parseColor("#94A3B8"))
                tv.setTypeface(null, Typeface.NORMAL)
            }
        }
        contentContainer.removeAllViews()
        when (index) {
            0 -> contentContainer.addView(buildHomeTab())
            1 -> contentContainer.addView(buildConvertTab())
            2 -> contentContainer.addView(buildToolsTab())
        }
    }

    // ==================== THUẬT TOÁN LỊCH VẠN NIÊN CHUẨN JDN ====================
    private fun getJdn(d: Int, m: Int, y: Int): Int {
        val a = (14 - m) / 12
        val y1 = y + 4800 - a
        val m1 = m + 12 * a - 3
        return d + (153 * m1 + 2) / 5 + 365 * y1 + y1 / 4 - y1 / 100 + y1 / 400 - 32045
    }

    private data class FengShuiInfo(
        val canChiDay: String, val canChiMonth: String, val canChiYear: String,
        val napAm: String, val xungKhac: String, val truc: String,
        val sao28: String, val lucDieu: String, val isHoangDao: Boolean,
        val huongHy: String, val huongTai: String, val gioHoangDao: String
    )

    private fun analyzeDate(d: Int, m: Int, y: Int): FengShuiInfo {
        val jdn = getJdn(d, m, y)
        val lunar = Lunar.convert(d, m, y)
        val canDayIdx = (jdn + 9) % 10
        val chiDayIdx = (jdn + 1) % 12
        val canChiDay = "${CAN[canDayIdx]} ${CHI[chiDayIdx]}"

        val canYearIdx = (lunar.year + 6) % 10
        val chiYearIdx = (lunar.year + 8) % 12
        val canChiYear = "${CAN[canYearIdx]} ${CHI[chiYearIdx]}"

        val canMonthIdx = (lunar.year * 12 + lunar.month + 3) % 10
        val chiMonthIdx = (lunar.month + 1) % 12
        val canChiMonth = "${CAN[canMonthIdx]} ${CHI[chiMonthIdx]}"

        // Ngũ hành Nạp Âm theo chu kỳ 60 Hoa Giáp
        var sexagenary = 0
        for (k in 0 until 60) {
            if (k % 10 == canDayIdx && k % 12 == chiDayIdx) {
                sexagenary = k
                break
            }
        }
        val napAm = NAP_AM_60[sexagenary / 2]

        // Tuổi xung khắc trực tiếp (Lục Xung + Can khắc)
        val xungChi = CHI[(chiDayIdx + 6) % 12]
        val xungCan1 = CAN[(canDayIdx + 4) % 10]
        val xungCan2 = CAN[(canDayIdx + 6) % 10]
        val xungKhac = "$xungCan1 $xungChi, $xungCan2 $xungChi"

        // Thập Nhị Kiến Trừ (12 Trực)
        val trucIdx = (chiDayIdx - chiMonthIdx + 12) % 12
        val truc = TRUC_NAMES[trucIdx]

        // Nhị Thập Bát Tú (28 Sao chuẩn chu kỳ JDN)
        val sao28 = SAO_28[(jdn + 11) % 28]

        // Khổng Minh Lục Diệu
        val lucDieu = LUC_DIEU[(lunar.month + lunar.day - 2) % 6]

        // Hoàng đạo / Hắc đạo theo Chi tháng và Chi ngày
        val hdSet = when (chiMonthIdx) {
            2, 8 -> setOf(0, 1, 4, 5, 7, 10)   // Tháng Dần, Thân
            3, 9 -> setOf(2, 3, 6, 7, 9, 0)    // Tháng Mão, Dậu
            4, 10 -> setOf(4, 5, 8, 9, 11, 2)  // Tháng Thìn, Tuất
            5, 11 -> setOf(6, 7, 10, 11, 1, 4) // Tháng Tỵ, Hợi
            0, 6 -> setOf(8, 9, 0, 1, 3, 6)    // Tháng Tý, Ngọ
            else -> setOf(10, 11, 2, 3, 5, 8)  // Tháng Sửu, Mùi
        }
        val isHoangDao = hdSet.contains(chiDayIdx)

        val huongHy = when (canDayIdx) {
            0, 5 -> "Đông Bắc"; 1, 6 -> "Tây Bắc"; 2, 7 -> "Tây Nam"; 3, 8 -> "Chính Nam"; else -> "Đông Nam"
        }
        val huongTai = when (canDayIdx) {
            0, 1 -> "Đông Nam"; 2, 3 -> "Chính Đông"; 4 -> "Chính Bắc"; 5 -> "Chính Nam"; 6, 7 -> "Tây Nam"; else -> "Chính Tây"
        }

        val gioHdList = when (chiDayIdx) {
            0, 6 -> "Tý (23-1h), Sửu (1-3h), Mão (5-7h), Ngọ (11-13h), Thân (15-17h), Dậu (17-19h)"
            1, 7 -> "Dần (3-5h), Mão (5-7h), Tỵ (9-11h), Thân (15-17h), Tuất (19-21h), Hợi (21-23h)"
            2, 8 -> "Tý (23-1h), Sửu (1-3h), Thìn (7-9h), Tỵ (9-11h), Mùi (13-15h), Tuất (19-21h)"
            3, 9 -> "Tý (23-1h), Dần (3-5h), Mão (5-7h), Ngọ (11-13h), Mùi (13-15h), Dậu (17-19h)"
            4, 10 -> "Dần (3-5h), Thìn (7-9h), Tỵ (9-11h), Thân (15-17h), Dậu (17-19h), Hợi (21-23h)"
            else -> "Sửu (1-3h), Thìn (7-9h), Ngọ (11-13h), Mùi (13-15h), Tuất (19-21h), Hợi (21-23h)"
        }

        return FengShuiInfo(canChiDay, canChiMonth, canChiYear, napAm, xungKhac, truc, sao28, lucDieu, isHoangDao, huongHy, huongTai, gioHdList)
    }

    // ==================== TAB 1: TRANG CHỦ LỊCH THÁNG ====================
    private fun buildHomeTab(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Card Lịch Tháng
        val calCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 18, "#E2E8F0")
            setPadding(dp(12), dp(14), dp(12), dp(14))
        }

        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        val btnPrev = TextView(this).apply {
            text = "‹"; textSize = 20f; gravity = Gravity.CENTER
            background = roundBg("#F1F5F9", 20)
            setPadding(dp(12), dp(2), dp(12), dp(4))
            setOnClickListener {
                selMonth--; if (selMonth < 1) { selMonth = 12; selYear-- }
                selDay = 1; switchTab(0)
            }
        }
        val monthTitle = TextView(this).apply {
            text = "THÁNG $selMonth, $selYear"
            textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#1E293B"))
        }
        val btnNext = TextView(this).apply {
            text = "›"; textSize = 20f; gravity = Gravity.CENTER
            background = roundBg("#F1F5F9", 20)
            setPadding(dp(12), dp(2), dp(12), dp(4))
            setOnClickListener {
                selMonth++; if (selMonth > 12) { selMonth = 1; selYear++ }
                selDay = 1; switchTab(0)
            }
        }
        navRow.addView(btnPrev)
        navRow.addView(monthTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        navRow.addView(btnNext)
        calCard.addView(navRow)

        // Header T2 - CN
        val dowRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(6)) }
        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { idx, label ->
            dowRow.addView(TextView(this).apply {
                text = label; textSize = 11f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (idx == 6) Color.parseColor("#EF4444") else Color.parseColor("#94A3B8"))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        calCard.addView(dowRow)

        // Lưới ngày trong tháng
        val cal = Calendar.getInstance().apply { set(selYear, selMonth - 1, 1) }
        val firstDow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // T2=0 .. CN=6
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        var currentDay = 1
        var cellIndex = 0

        while (currentDay <= daysInMonth) {
            val weekRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (col in 0 until 7) {
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(0, dp(6), 0, dp(6))
                }
                if (cellIndex >= firstDow && currentDay <= daysInMonth) {
                    val d = currentDay
                    val l = Lunar.convert(d, selMonth, selYear)
                    val isSelected = (d == selDay)
                    if (isSelected) cell.background = roundBg("#F97316", 12)

                    cell.addView(TextView(this).apply {
                        text = "$d"; textSize = 14f; gravity = Gravity.CENTER
                        setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                        setTextColor(when {
                            isSelected -> Color.WHITE
                            col == 6 -> Color.parseColor("#EF4444")
                            else -> Color.parseColor("#1E293B")
                        })
                    })
                    cell.addView(TextView(this).apply {
                        text = if (l.day == 1) "1/${l.month}" else "${l.day}"
                        textSize = 9f; gravity = Gravity.CENTER
                        setTextColor(if (isSelected) Color.parseColor("#FFEDD5") else Color.parseColor("#64748B"))
                    })
                    cell.setOnClickListener { selDay = d; switchTab(0) }
                    currentDay++
                }
                weekRow.addView(cell, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                cellIndex++
            }
            calCard.addView(weekRow)
        }
        container.addView(calCard)

        // Card Chi tiết ngày đang chọn
        val info = analyzeDate(selDay, selMonth, selYear)
        val lunar = Lunar.convert(selDay, selMonth, selYear)
        val selCal = Calendar.getInstance().apply { set(selYear, selMonth - 1, selDay) }
        val dowStr = DOW_NAMES[selCal.get(Calendar.DAY_OF_WEEK) - 1]

        val detailCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = roundBg("#FFFFFF", 18, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(12), 0, dp(12))
            }
        }

        val leftCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        leftCol.addView(TextView(this).apply { text = dowStr.uppercase(); textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#64748B")) })
        leftCol.addView(TextView(this).apply { text = "$selDay"; textSize = 44f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#047857")) })
        leftCol.addView(TextView(this).apply { text = "Tháng $selMonth, $selYear"; textSize = 12f; setTextColor(Color.parseColor("#475569")) })

        val rightCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        rightCol.addView(TextView(this).apply {
            text = if (info.isHoangDao) "Hoàng đạo" else "Hắc đạo"
            textSize = 11f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (info.isHoangDao) "#047857" else "#BE123C"))
            background = roundBg(if (info.isHoangDao) "#ECFDF5" else "#FFF1F2", 14, if (info.isHoangDao) "#10B981" else "#FB7185")
            setPadding(dp(12), dp(3), dp(12), dp(3))
        })
        rightCol.addView(TextView(this).apply {
            text = "Ngày ${lunar.day} Tháng ${lunar.month}"
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E293B"))
            setPadding(0, dp(8), 0, dp(2))
        })
        rightCol.addView(TextView(this).apply { text = "Năm ${info.canChiYear} Âm lịch"; textSize = 12f; setTextColor(Color.parseColor("#475569")) })
        rightCol.addView(TextView(this).apply {
            text = "Ngày ${info.canChiDay} • Tháng ${info.canChiMonth}"
            textSize = 11f; setTextColor(Color.parseColor("#64748B")); setPadding(0, dp(6), 0, 0)
        })

        detailCard.addView(leftCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        detailCard.addView(rightCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f))
        container.addView(detailCard)

        // Banner Giờ Hoàng Đạo
        val hdBanner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#4338CA", 16)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        hdBanner.addView(TextView(this).apply {
            text = "✨ GIỜ HOÀNG ĐẠO TRONG NGÀY"
            textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#C7D2FE"))
        })
        hdBanner.addView(TextView(this).apply {
            text = info.gioHoangDao
            textSize = 12f; setTextColor(Color.WHITE); setPadding(0, dp(4), 0, 0)
        })
        container.addView(hdBanner)

        return container
    }

    // ==================== TAB 2: ĐỔI NGÀY & XEM NGÀY TỐT XẤU ====================
    private fun buildConvertTab(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 18, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        card.addView(TextView(this).apply {
            text = "Tra cứu & Đổi ngày Âm - Dương"
            textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E293B"))
        })

        val cbLunar = CheckBox(this).apply {
            text = "Nhập ngày Âm lịch (Đổi sang Dương lịch)"
            textSize = 12f; setTextColor(Color.parseColor("#334155"))
            setPadding(0, dp(6), 0, dp(6))
        }
        card.addView(cbLunar)

        val rowInp = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val edD = EditText(this).apply { hint = "Ngày"; setText("$selDay"); inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER }
        val edM = EditText(this).apply { hint = "Tháng"; setText("$selMonth"); inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER }
        val edY = EditText(this).apply { hint = "Năm"; setText("$selYear"); inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER }
        rowInp.addView(edD, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        rowInp.addView(edM, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        rowInp.addView(edY, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(rowInp)

        val resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, 0) }

        fun renderResult(d: Int, m: Int, y: Int, isLunarInput: Boolean) {
            resultBox.removeAllViews()
            var sD = d; var sM = m; var sY = y
            if (isLunarInput) {
                // Tìm ngày dương tương ứng với ngày âm nhập vào
                var found = false
                for (yy in (y..y + 1)) {
                    for (mm in 1..12) {
                        val c = Calendar.getInstance().apply { set(yy, mm - 1, 1) }
                        val maxD = c.getActualMaximum(Calendar.DAY_OF_MONTH)
                        for (dd in 1..maxD) {
                            val l = Lunar.convert(dd, mm, yy)
                            if (l.day == d && l.month == m && l.year == y) {
                                sD = dd; sM = mm; sY = yy; found = true; break
                            }
                        }
                        if (found) break
                    }
                    if (found) break
                }
            }

            val c = Calendar.getInstance().apply { set(sY, sM - 1, sD) }
            val dow = DOW_NAMES[c.get(Calendar.DAY_OF_WEEK) - 1]
            val weekOfYear = c.get(Calendar.WEEK_OF_YEAR)
            val lunar = Lunar.convert(sD, sM, sY)
            val info = analyzeDate(sD, sM, sY)

            val summary = TextView(this).apply {
                text = "📅 $dow • Tuần thứ $weekOfYear trong năm\n" +
                       "• Dương lịch: $sD/$sM/$sY\n" +
                       "• Âm lịch: Ngày ${lunar.day}/${lunar.month}/${lunar.year} (${info.canChiYear})\n" +
                       "• Đánh giá: ${if (info.isHoangDao) "Ngày Hoàng Đạo (Tốt)" else "Ngày Hắc Đạo (Nên thận trọng)"}"
                textSize = 13f; setTextColor(Color.parseColor("#1E1B4B"))
                background = roundBg("#EEF2FF", 12, "#C7D2FE")
                setPadding(dp(12), dp(12), dp(12), dp(12))
            }
            resultBox.addView(summary)

            val detailTable = TextView(this).apply {
                text = "\n📜 CHI TIẾT PHONG THỦY & KIÊNG KỴ\n\n" +
                       "• Ngày Can Chi: ${info.canChiDay} | Tháng ${info.canChiMonth}\n" +
                       "• Ngũ hành Nạp âm: ${info.napAm}\n" +
                       "• Tuổi xung khắc: ${info.xungKhac}\n" +
                       "• Thập nhị kiến trừ: ${info.truc}\n" +
                       "• Nhị thập bát tú: Sao ${info.sao28}\n" +
                       "• Khổng Minh Lục Diệu: Cung ${info.lucDieu}\n" +
                       "• Hướng xuất hành: Hỷ Thần (${info.huongHy}) • Tài Thần (${info.huongTai})\n" +
                       "• Việc nên làm: Cầu phúc, giao dịch, khai trương nhỏ, dọn dẹp.\n" +
                       "• Việc kiêng kỵ: ${if (lunar.day in listOf(5, 14, 23)) "Phạm Nguyệt Kỵ - Tránh đi xa, xây nhà, chôn cất." else "Tránh động thổ lớn, lợp mái nhà hoặc an táng vào giờ Hắc Đạo."}\n" +
                       "• Giờ Hoàng Đạo: ${info.gioHoangDao}"
                textSize = 12f; setTextColor(Color.parseColor("#334155"))
                setLineSpacing(dp(3).toFloat(), 1f)
                background = roundBg("#F8FAFC", 12, "#E2E8F0")
                setPadding(dp(12), dp(10), dp(12), dp(12))
            }
            resultBox.addView(detailTable)
        }

        val btnSearch = Button(this).apply {
            text = "🔍 TRA CỨU CHI TIẾT NGÀY"
            setTextColor(Color.WHITE)
            background = roundBg("#4F46E5", 12)
            setOnClickListener {
                val d = edD.text.toString().toIntOrNull() ?: selDay
                val m = edM.text.toString().toIntOrNull() ?: selMonth
                val y = edY.text.toString().toIntOrNull() ?: selYear
                renderResult(d, m, y, cbLunar.isChecked)
            }
        }
        card.addView(btnSearch)
        card.addView(resultBox)
        container.addView(card)

        // Hiển thị mặc định ngày hiện tại
        renderResult(selDay, selMonth, selYear, false)

        return container
    }

    // ==================== TAB 3: TIỆN ÍCH, CÀI ĐẶT WIDGET & BẢN QUYỀN ====================
    private fun buildToolsTab(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // 1. Tính tuổi
        val ageCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 18, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        ageCard.addView(TextView(this).apply { text = "🎂 Tính tuổi & Số tháng"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E293B")) })
        val edBirthYear = EditText(this).apply { hint = "Nhập năm sinh (VD: 1993)"; setText("1993"); inputType = InputType.TYPE_CLASS_NUMBER }
        val tvAgeRes = TextView(this).apply { text = "Năm sinh 1993: 33 tuổi"; textSize = 13f; setTextColor(Color.parseColor("#4F46E5")); setPadding(0, dp(6), 0, dp(6)) }
        val btnAge = Button(this).apply {
            text = "Tính tuổi ngay"; setTextColor(Color.WHITE); background = roundBg("#1E293B", 12)
            setOnClickListener {
                val by = edBirthYear.text.toString().toIntOrNull() ?: 1993
                val curY = Calendar.getInstance().get(Calendar.YEAR)
                tvAgeRes.text = "Năm sinh $by: ${curY - by} tuổi"
            }
        }
        ageCard.addView(edBirthYear); ageCard.addView(tvAgeRes); ageCard.addView(btnAge)
        container.addView(ageCard)

        // 2. Cài đặt Widget & Vị trí thời tiết
        val widgetCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 18, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(12), 0, dp(12))
            }
        }
        widgetCard.addView(TextView(this).apply { text = "🎨 Cấu hình Widget & Vị trí Thời Tiết"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E293B")) })

        val cbSec = CheckBox(this).apply { text = "Hiển thị giây trên đồng hồ Widget"; isChecked = p.getBoolean("show_sec", false) }
        val cbLunar = CheckBox(this).apply { text = "Hiển thị Lịch Âm & Can Chi"; isChecked = p.getBoolean("show_lunar", true) }
        widgetCard.addView(cbSec); widgetCard.addView(cbLunar)

        val edName = EditText(this).apply { hint = "Tên địa điểm"; setText(p.getString("name", "Nênh")) }
        val edLat = EditText(this).apply { hint = "Vĩ độ (lat)"; setText(p.getString("lat", "21.2383")); inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
        val edLon = EditText(this).apply { hint = "Kinh độ (lon)"; setText(p.getString("lon", "106.1427")); inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
        widgetCard.addView(edName); widgetCard.addView(edLat); widgetCard.addView(edLon)

        val btnSave = Button(this).apply {
            text = "LƯU & CẬP NHẬT WIDGET"
            setTextColor(Color.WHITE)
            background = roundBg("#4F46E5", 12)
            setOnClickListener {
                p.edit()
                    .putBoolean("show_sec", cbSec.isChecked)
                    .putBoolean("show_lunar", cbLunar.isChecked)
                    .putString("name", edName.text.toString())
                    .putString("lat", edLat.text.toString())
                    .putString("lon", edLon.text.toString())
                    .apply()
                for (cls in listOf(Widget4x2::class.java, Widget4x3::class.java)) {
                    sendBroadcast(Intent(this@MainActivity, cls).setAction(BaseWidget.ACTION_REFRESH))
                }
                Toast.makeText(this@MainActivity, "Đã lưu và cập nhật Widget thành công!", Toast.LENGTH_LONG).show()
            }
        }
        widgetCard.addView(btnSave)
        container.addView(widgetCard)

        // 3. Text Bản Quyền
        val footer = TextView(this).apply {
            text = "Hôm nay: $selDay/$selMonth/$selYear\nThiết kế bởi Mã Văn Sáng • Sáng • Bắc Ninh\nỨng dụng Lịch Âm • Zalo: 0868667203"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#64748B"))
            setPadding(0, dp(12), 0, dp(8))
        }
        container.addView(footer)

        return container
    }
}
