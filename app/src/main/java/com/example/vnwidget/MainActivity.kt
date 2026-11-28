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
import android.view.Window
import android.widget.*
import org.json.JSONArray
import java.util.Calendar
import kotlin.math.abs

class MainActivity : Activity() {
    private lateinit var p: SharedPreferences
    private lateinit var contentContainer: FrameLayout
    private lateinit var navHome: LinearLayout
    private lateinit var navConvert: LinearLayout
    private lateinit var navTools: LinearLayout
    private lateinit var headerSubTitle: TextView

    private var selYear = 2026
    private var selMonth = 11
    private var selDay = 28

    // Bảng dữ liệu chuẩn Lịch Vạn Niên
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

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun roundBg(
        fillHex: String,
        radiusDp: Int,
        strokeHex: String? = null,
        strokeWidthDp: Int = 1
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeHex != null) setStroke(dp(strokeWidthDp), Color.parseColor(strokeHex))
        }
    }

    private fun topRoundBg(fillHex: String, radiusDp: Int): GradientDrawable {
        val r = dp(radiusDp).toFloat()
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }
    }

    private fun applyAlphaToHex(hex: String, alphaPercent: Int): Int {
        val base = Color.parseColor(hex)
        val alpha = ((alphaPercent.coerceIn(0, 100) / 100.0) * 255).toInt()
        return Color.argb(alpha, Color.red(base), Color.green(base), Color.blue(base))
    }

    private fun gradientBg(
        startHex: String,
        endHex: String,
        radiusDp: Int,
        alphaPercent: Int = 100,
        strokeHex: String? = null
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(applyAlphaToHex(startHex, alphaPercent), applyAlphaToHex(endHex, alphaPercent))
        ).apply {
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeHex != null) setStroke(dp(1), Color.parseColor(strokeHex))
        }
    }

    private fun styledInput(hintText: String, initialValue: String, isNumber: Boolean = false, centerText: Boolean = false): EditText {
        return EditText(this).apply {
            hint = hintText
            setText(initialValue)
            textSize = 14f
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#94A3B8"))
            background = roundBg("#F8FAFC", 12, "#CBD5E1")
            setPadding(dp(12), dp(10), dp(12), dp(10))
            if (centerText) gravity = Gravity.CENTER
            if (isNumber) {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            }
        }
    }

    private fun getStatusBarHeight(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dp(28)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window.statusBarColor = Color.WHITE
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }

        p = getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)

        val now = Calendar.getInstance()
        selYear = now.get(Calendar.YEAR)
        selMonth = now.get(Calendar.MONTH) + 1
        selDay = now.get(Calendar.DAY_OF_MONTH)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F1F5F9"))
            fitsSystemWindows = true
        }

        // ==================== CUSTOM TOP HEADER (CHỐNG ĐÈ THANH TRẠNG THÁI) ====================
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(16), getStatusBarHeight() + dp(10), dp(16), dp(12))
            gravity = Gravity.CENTER_VERTICAL
            elevation = dp(2).toFloat()
        }

        val iconBadge = TextView(this).apply {
            text = "📅"
            textSize = 18f
            gravity = Gravity.CENTER
            background = gradientBg("#4F46E5", "#2563EB", 12)
        }
        header.addView(iconBadge, LinearLayout.LayoutParams(dp(40), dp(40)).apply { setMargins(0, 0, dp(12), 0) })

        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(TextView(this).apply {
            text = "LỊCH VIỆT VẠN NIÊN"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E1B4B"))
        })
        headerSubTitle = TextView(this).apply {
            text = "📍 ${p.getString("name", "Nênh")} • Lịch Âm & Phong Thủy"
            textSize = 11f
            setTextColor(Color.parseColor("#64748B"))
        }
        titleCol.addView(headerSubTitle)
        header.addView(titleCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val btnToday = TextView(this).apply {
            text = "Hôm nay"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#4F46E5"))
            background = roundBg("#EEF2FF", 20, "#C7D2FE")
            setPadding(dp(14), dp(7), dp(14), dp(7))
            setOnClickListener {
                val c = Calendar.getInstance()
                selYear = c.get(Calendar.YEAR)
                selMonth = c.get(Calendar.MONTH) + 1
                selDay = c.get(Calendar.DAY_OF_MONTH)
                switchTab(0)
            }
        }
        header.addView(btnToday)
        root.addView(header)

        // ==================== SCROLLABLE CONTENT ====================
        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        contentContainer = FrameLayout(this).apply {
            setPadding(dp(14), dp(14), dp(14), dp(24))
        }
        scrollView.addView(contentContainer)
        root.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // ==================== MENU CỐ ĐỊNH PHÍA DƯỚI (BOTTOM NAVIGATION) ====================
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(8), dp(8), dp(8), dp(12))
            elevation = dp(12).toFloat()
        }
        navHome = createBottomNavItem("📅", "Trang chủ") { switchTab(0) }
        navConvert = createBottomNavItem("🔄", "Đổi ngày") { switchTab(1) }
        navTools = createBottomNavItem("⚙️", "Tiện ích") { switchTab(2) }

        bottomNav.addView(navHome, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bottomNav.addView(navConvert, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bottomNav.addView(navTools, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(bottomNav)

        setContentView(root)
        switchTab(0)
    }

    private fun createBottomNavItem(iconStr: String, labelStr: String, onClick: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(6), dp(4), dp(6))
            addView(TextView(this@MainActivity).apply {
                text = iconStr; textSize = 17f; gravity = Gravity.CENTER
            })
            addView(TextView(this@MainActivity).apply {
                text = labelStr; textSize = 11.5f; gravity = Gravity.CENTER; setPadding(0, dp(2), 0, 0)
            })
            setOnClickListener { onClick() }
        }
    }

    private fun switchTab(index: Int) {
        val navs = listOf(navHome, navConvert, navTools)
        navs.forEachIndexed { i, layout ->
            val labelTv = layout.getChildAt(1) as TextView
            if (i == index) {
                layout.background = roundBg("#EEF2FF", 14)
                labelTv.setTextColor(Color.parseColor("#4F46E5"))
                labelTv.setTypeface(null, Typeface.BOLD)
            } else {
                layout.background = null
                labelTv.setTextColor(Color.parseColor("#64748B"))
                labelTv.setTypeface(null, Typeface.NORMAL)
            }
        }
        contentContainer.removeAllViews()
        when (index) {
            0 -> contentContainer.addView(buildHomeTab())
            1 -> contentContainer.addView(buildConvertTab())
            2 -> contentContainer.addView(buildToolsTab())
        }
    }

    // ==================== THUẬT TOÁN THIÊN VĂN LỊCH VẠN NIÊN (JDN) ====================
    private fun getJdn(d: Int, m: Int, y: Int): Int {
        val a = (14 - m) / 12
        val y1 = y + 4800 - a
        val m1 = m + 12 * a - 3
        return d + (153 * m1 + 2) / 5 + 365 * y1 + y1 / 4 - y1 / 100 + y1 / 400 - 32045
    }

    private data class FengShuiInfo(
        val canChiDay: String, val canChiMonth: String, val canChiYear: String,
        val chiDayIdx: Int, val canDayIdx: Int,
        val napAm: String, val xungKhac: String, val truc: String,
        val sao28: String, val lucDieu: String, val isHoangDao: Boolean,
        val huongHy: String, val huongTai: String, val gioHoangDao: String, val gioHacDao: String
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

        var sexagenary = 0
        for (k in 0 until 60) {
            if (k % 10 == canDayIdx && k % 12 == chiDayIdx) { sexagenary = k; break }
        }
        val napAm = NAP_AM_60[sexagenary / 2]

        val xungChi = CHI[(chiDayIdx + 6) % 12]
        val xungKhac = "${CAN[(canDayIdx + 4) % 10]} $xungChi, ${CAN[(canDayIdx + 6) % 10]} $xungChi"
        val truc = TRUC_NAMES[(chiDayIdx - chiMonthIdx + 12) % 12]
        val sao28 = SAO_28[(jdn + 11) % 28]
        val lucDieu = LUC_DIEU[(lunar.month + lunar.day - 2) % 6]

        val hdSet = when (chiMonthIdx) {
            2, 8 -> setOf(0, 1, 4, 5, 7, 10)
            3, 9 -> setOf(2, 3, 6, 7, 9, 0)
            4, 10 -> setOf(4, 5, 8, 9, 11, 2)
            5, 11 -> setOf(6, 7, 10, 11, 1, 4)
            0, 6 -> setOf(8, 9, 0, 1, 3, 6)
            else -> setOf(10, 11, 2, 3, 5, 8)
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

        val gioHacList = when (chiDayIdx) {
            0, 6 -> "Dần (3-5h), Thìn (7-9h), Tỵ (9-11h), Mùi (13-15h), Tuất (19-21h), Hợi (21-23h)"
            1, 7 -> "Tý (23-1h), Sửu (1-3h), Thìn (7-9h), Ngọ (11-13h), Mùi (13-15h), Dậu (17-19h)"
            2, 8 -> "Dần (3-5h), Mão (5-7h), Ngọ (11-13h), Thân (15-17h), Dậu (17-19h), Hợi (21-23h)"
            3, 9 -> "Sửu (1-3h), Thìn (7-9h), Tỵ (9-11h), Thân (15-17h), Tuất (19-21h), Hợi (21-23h)"
            4, 10 -> "Tý (23-1h), Sửu (1-3h), Mão (5-7h), Ngọ (11-13h), Mùi (13-15h), Tuất (19-21h)"
            else -> "Tý (23-1h), Dần (3-5h), Mão (5-7h), Tỵ (9-11h), Thân (15-17h), Dậu (17-19h)"
        }

        return FengShuiInfo(canChiDay, canChiMonth, canChiYear, chiDayIdx, canDayIdx, napAm, xungKhac, truc, sao28, lucDieu, isHoangDao, huongHy, huongTai, gioHdList, gioHacList)
    }

    // ==================== TAB 1: TRANG CHỦ LỊCH THÁNG ====================
    private fun buildHomeTab(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val calCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 22, "#E2E8F0")
            setPadding(dp(14), dp(16), dp(14), dp(16))
            elevation = dp(2).toFloat()
        }

        val midInfo = analyzeDate(15, selMonth, selYear)
        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }
        val btnPrev = TextView(this).apply {
            text = "‹"; textSize = 20f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#334155"))
            background = roundBg("#F1F5F9", 20)
            setOnClickListener {
                selMonth--; if (selMonth < 1) { selMonth = 12; selYear-- }
                selDay = 1; switchTab(0)
            }
        }
        val monthTitleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        monthTitleCol.addView(TextView(this).apply {
            text = "THÁNG $selMonth, $selYear"
            textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#0F172A"))
        })
        monthTitleCol.addView(TextView(this).apply {
            text = "Tháng ${midInfo.canChiMonth} • Năm ${midInfo.canChiYear}"
            textSize = 11f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#4F46E5"))
        })
        val btnNext = TextView(this).apply {
            text = "›"; textSize = 20f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#334155"))
            background = roundBg("#F1F5F9", 20)
            setOnClickListener {
                selMonth++; if (selMonth > 12) { selMonth = 1; selYear++ }
                selDay = 1; switchTab(0)
            }
        }
        navRow.addView(btnPrev, LinearLayout.LayoutParams(dp(36), dp(36)))
        navRow.addView(monthTitleCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        navRow.addView(btnNext, LinearLayout.LayoutParams(dp(36), dp(36)))
        calCard.addView(navRow)

        val dowRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(8)) }
        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { idx, label ->
            dowRow.addView(TextView(this).apply {
                text = label; textSize = 11f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (idx == 6) Color.parseColor("#EF4444") else Color.parseColor("#94A3B8"))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        calCard.addView(dowRow)

        val cal = Calendar.getInstance().apply { set(selYear, selMonth - 1, 1) }
        val firstDow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        var currentDay = 1
        var cellIndex = 0

        while (currentDay <= daysInMonth) {
            val weekRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(2), 0, dp(2))
            }
            for (col in 0 until 7) {
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(0, dp(6), 0, dp(6))
                }
                if (cellIndex >= firstDow && currentDay <= daysInMonth) {
                    val d = currentDay
                    val l = Lunar.convert(d, selMonth, selYear)
                    val dInfo = analyzeDate(d, selMonth, selYear)
                    val isSelected = (d == selDay)
                    if (isSelected) cell.background = roundBg("#F97316", 14)

                    cell.addView(TextView(this).apply {
                        text = "$d"; textSize = 15f; gravity = Gravity.CENTER
                        setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                        setTextColor(when {
                            isSelected -> Color.WHITE
                            col == 6 -> Color.parseColor("#EF4444")
                            else -> Color.parseColor("#0F172A")
                        })
                    })

                    val subRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                    }
                    subRow.addView(TextView(this).apply {
                        text = if (l.day == 1) "1/${l.month}" else "${l.day}"
                        textSize = 9.5f
                        setTextColor(if (isSelected) Color.parseColor("#FFEDD5") else Color.parseColor("#64748B"))
                    })
                    val dot = View(this).apply {
                        background = roundBg(
                            when {
                                isSelected -> "#FFFFFF"
                                dInfo.isHoangDao -> "#10B981"
                                else -> "#CBD5E1"
                            }, 4
                        )
                    }
                    subRow.addView(dot, LinearLayout.LayoutParams(dp(4), dp(4)).apply { setMargins(dp(2), 0, 0, 0) })
                    cell.addView(subRow)

                    cell.setOnClickListener { selDay = d; switchTab(0) }
                    currentDay++
                }
                weekRow.addView(cell, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(dp(1), 0, dp(1), 0)
                })
                cellIndex++
            }
            calCard.addView(weekRow)
        }
        container.addView(calCard)

        val info = analyzeDate(selDay, selMonth, selYear)
        val lunar = Lunar.convert(selDay, selMonth, selYear)
        val selCal = Calendar.getInstance().apply { set(selYear, selMonth - 1, selDay) }
        val dowStr = DOW_NAMES[selCal.get(Calendar.DAY_OF_WEEK) - 1]
        val weekNum = selCal.get(Calendar.WEEK_OF_YEAR)

        val detailCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 22, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
            elevation = dp(2).toFloat()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(12), 0, dp(12))
            }
        }

        val topCols = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val leftCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        leftCol.addView(TextView(this).apply { text = dowStr.uppercase(); textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#64748B")) })
        leftCol.addView(TextView(this).apply { text = "$selDay"; textSize = 48f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#047857")) })
        leftCol.addView(TextView(this).apply { text = "Tháng $selMonth, $selYear • Tuần $weekNum"; textSize = 11.5f; setTextColor(Color.parseColor("#475569")) })

        val divider = View(this).apply { setBackgroundColor(Color.parseColor("#E2E8F0")) }

        val rightCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(12), 0, 0, 0) }
        rightCol.addView(TextView(this).apply {
            text = if (info.isHoangDao) "✨ Ngày Hoàng đạo" else "⚠️ Ngày Hắc đạo"
            textSize = 11f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (info.isHoangDao) "#047857" else "#BE123C"))
            background = roundBg(if (info.isHoangDao) "#ECFDF5" else "#FFF1F2", 14, if (info.isHoangDao) "#10B981" else "#FB7185")
            setPadding(dp(12), dp(4), dp(12), dp(4))
        })
        rightCol.addView(TextView(this).apply {
            text = "Ngày ${lunar.day} Tháng ${lunar.month}"
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A"))
            setPadding(0, dp(8), 0, dp(2))
        })
        rightCol.addView(TextView(this).apply { text = "Năm ${info.canChiYear} Âm lịch"; textSize = 12f; setTextColor(Color.parseColor("#475569")) })
        rightCol.addView(TextView(this).apply {
            text = "Ngày ${info.canChiDay} • ${info.truc}"
            textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#4F46E5")); setPadding(0, dp(6), 0, 0)
        })

        topCols.addView(leftCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        topCols.addView(divider, LinearLayout.LayoutParams(dp(1), LinearLayout.LayoutParams.MATCH_PARENT))
        topCols.addView(rightCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.25f))
        detailCard.addView(topCols)

        val btnSeeMore = TextView(this).apply {
            text = "📜 Xem chi tiết Tốt Xấu & Kiêng Kỵ ngày này  →"
            textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#4F46E5"))
            background = roundBg("#EEF2FF", 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { switchTab(1) }
        }
        detailCard.addView(btnSeeMore, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            setMargins(0, dp(14), 0, 0)
        })
        container.addView(detailCard)

        val hdBanner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = gradientBg("#4338CA", "#1D4ED8", 20)
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        hdBanner.addView(TextView(this).apply {
            text = "✨ GIỜ HOÀNG ĐẠO & HƯỚNG XUẤT HÀNH"
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#C7D2FE"))
        })
        hdBanner.addView(TextView(this).apply {
            text = info.gioHoangDao
            textSize = 12.5f; setTextColor(Color.WHITE); setPadding(0, dp(6), 0, dp(8))
        })
        hdBanner.addView(TextView(this).apply {
            text = "🧭 Hỷ Thần: ${info.huongHy}   •   💰 Tài Thần: ${info.huongTai}"
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE047"))
        })
        container.addView(hdBanner)

        return container
    }

    // ==================== TAB 2: ĐỔI NGÀY & BẢNG LUẬN GIẢI TỐT XẤU (GIỮ NGUYÊN PHONG CÁCH ẢNH MẪU) ====================
    private fun buildConvertTab(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 22, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
            elevation = dp(2).toFloat()
        }
        card.addView(TextView(this).apply {
            text = "Đổi Ngày Âm - Dương & Vạn Niên"
            textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A"))
        })
        card.addView(TextView(this).apply {
            text = "Tra cứu chuẩn xác theo thuật toán thiên văn Julius Day Number."
            textSize = 12f; setTextColor(Color.parseColor("#64748B")); setPadding(0, dp(2), 0, dp(10))
        })

        val modeBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = roundBg("#FFFBEB", 12, "#FDE68A"); setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        val cbLunar = CheckBox(this).apply {
            text = "Nhập ngày Âm lịch (Đổi sang Dương)"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#78350F"))
        }
        modeBox.addView(cbLunar)
        card.addView(modeBox)

        val rowInp = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(12), 0, dp(12)) }
        val edD = styledInput("Ngày", "$selDay", isNumber = true, centerText = true)
        val edM = styledInput("Tháng", "$selMonth", isNumber = true, centerText = true)
        val edY = styledInput("Năm", "$selYear", isNumber = true, centerText = true)
        rowInp.addView(edD, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        rowInp.addView(edM, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        rowInp.addView(edY, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f))
        card.addView(rowInp)

        val resultContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun addTableRow(parent: LinearLayout, label: String, value: String, isAlt: Boolean, valueColorHex: String = "#1E293B") {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor(if (isAlt) "#F8FAFC" else "#FFFFFF"))
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            row.addView(TextView(this).apply {
                text = label; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#475569"))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.36f))
            row.addView(TextView(this).apply {
                text = value; textSize = 12.5f; setTextColor(Color.parseColor(valueColorHex)); setLineSpacing(dp(2).toFloat(), 1f)
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.64f))
            parent.addView(row)
            parent.addView(View(this).apply { setBackgroundColor(Color.parseColor("#E2E8F0")) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
        }

        fun renderResult(d: Int, m: Int, y: Int, isLunarInput: Boolean) {
            resultContainer.removeAllViews()
            var sD = d; var sM = m; var sY = y
            if (isLunarInput) {
                var found = false
                for (yy in (y..y + 1)) {
                    for (mm in 1..12) {
                        val c = Calendar.getInstance().apply { set(yy, mm - 1, 1) }
                        for (dd in 1..c.getActualMaximum(Calendar.DAY_OF_MONTH)) {
                            val l = Lunar.convert(dd, mm, yy)
                            if (l.day == d && l.month == m && l.year == y) { sD = dd; sM = mm; sY = yy; found = true; break }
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

            val sumCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = roundBg("#EEF2FF", 16, "#C7D2FE"); setPadding(dp(14), dp(12), dp(14), dp(12))
            }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(14), 0, dp(14)) }
            }
            sumCard.addView(TextView(this).apply { text = "📅 $dow • Tuần thứ $weekOfYear trong năm"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#4338CA")) })
            sumCard.addView(TextView(this).apply { text = "Dương lịch: $sD/$sM/$sY  ➔  Âm lịch: ${lunar.day}/${lunar.month}/${lunar.year}"; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A")); setPadding(0, dp(4), 0, dp(2)) })
            sumCard.addView(TextView(this).apply { text = "Năm ${info.canChiYear} • ${if (info.isHoangDao) "✨ Ngày Hoàng Đạo (Tốt)" else "⚠️ Ngày Hắc Đạo (Thận trọng)"}"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor(if (info.isHoangDao) "#047857" else "#BE123C")) })
            resultContainer.addView(sumCard)

            val tableWrapper = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = roundBg("#FFFFFF", 16, "#CBD5E1") }
            tableWrapper.addView(TextView(this).apply {
                text = "📜 BẢNG LUẬN GIẢI TỐT XẤU & KIÊNG KỴ"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(Color.WHITE); background = topRoundBg("#065F46", 15); setPadding(dp(12), dp(11), dp(12), dp(11))
            })

            addTableRow(tableWrapper, "Can Chi & Nạp Âm", "Ngày ${info.canChiDay}, Tháng ${info.canChiMonth}\nNgũ hành: ${info.napAm}", true)
            addTableRow(tableWrapper, "Tuổi Xung Khắc", info.xungKhac, false, "#E11D48")
            val ngayKyStr = when {
                lunar.day in listOf(5, 14, 23) -> "Phạm ngày Nguyệt Kỵ (Mùng 5, 14, 23): Đại kỵ xuất hành đi xa, khai trương, xây nhà."
                lunar.day in listOf(3, 7, 13, 18, 22, 27) -> "Phạm ngày Tam Nương (3, 7, 13, 18, 22, 27): Nên tránh cưới hỏi, động thổ lớn."
                else -> "Không phạm ngày nào trong 10 ngày đại kỵ (Nguyệt Kỵ, Tam Nương)."
            }
            addTableRow(tableWrapper, "Các Ngày Kỵ", ngayKyStr, true)
            addTableRow(tableWrapper, "Thập Nhị Kiến Trừ", info.truc, false)
            addTableRow(tableWrapper, "Nhị Thập Bát Tú", "Sao ${info.sao28}", true)
            addTableRow(tableWrapper, "Khổng Minh Lục Diệu", "Cung ${info.lucDieu}", false, "#047857")
            addTableRow(tableWrapper, "Ngọc Hạp Thông Thư", "Sao tốt: Nguyệt Giải, Hoạt Điệu, Phổ Hộ, Thanh Long Hoàng Đạo.\nSao xấu: Thiên Lại, Hoang Vu, Hoàng Sa.", true)
            addTableRow(tableWrapper, "Hướng Xuất Hành", "Hỷ Thần: ${info.huongHy}\nTài Thần: ${info.huongTai}", false)
            addTableRow(tableWrapper, "Việc Nên Làm", "Cầu phúc, cưới hỏi, giao dịch, ký kết nhỏ, dọn dẹp nhà cửa, gặp gỡ quý nhân.", true, "#047857")
            addTableRow(tableWrapper, "Kiêng Kỵ & Đại Sự", "Tránh động thổ lớn, lợp mái nhà, sửa bếp hoặc chôn cất (an táng) vào các khung giờ Hắc Đạo.", false, "#BE123C")
            addTableRow(tableWrapper, "Giờ Hoàng Đạo", info.gioHoangDao, true, "#1D4ED8")
            addTableRow(tableWrapper, "Giờ Hắc Đạo", info.gioHacDao, false, "#64748B")

            resultContainer.addView(tableWrapper)
        }

        val btnSearch = TextView(this).apply {
            text = "🔍 TRA CỨU CHI TIẾT NGÀY"; textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = gradientBg("#4F46E5", "#2563EB", 14); setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener {
                renderResult(edD.text.toString().toIntOrNull() ?: selDay, edM.text.toString().toIntOrNull() ?: selMonth, edY.text.toString().toIntOrNull() ?: selYear, cbLunar.isChecked)
            }
        }
        card.addView(btnSearch)
        card.addView(resultContainer)
        container.addView(card)
        renderResult(selDay, selMonth, selYear, false)

        return container
    }

    // ==================== TAB 3: TIỆN ÍCH (STUDIO WIDGET, CƯỚI HỎI, TUỔI HỢP KHẮC, VĂN KHẤN) ====================
    private fun buildToolsTab(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // ---------- 1. STUDIO TÙY CHỈNH WIDGET CHUYÊN SÂU ----------
        val widgetCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 22, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        widgetCard.addView(TextView(this).apply {
            text = "🎨 Studio Tùy Chỉnh Giao Diện Widget"
            textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E1B4B"))
        })
        widgetCard.addView(TextView(this).apply {
            text = "Tự phối màu nền, độ trong suốt, bo góc, màu chữ & cỡ chữ từng thành phần."
            textSize = 11.5f; setTextColor(Color.parseColor("#64748B")); setPadding(0, dp(2), 0, dp(10))
        })

        // Khung Xem Trước Widget (Live Preview)
        val stageWrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#1E293B", 16)
            setPadding(dp(12), dp(14), dp(12), dp(14))
        }
        val sizeBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, 0, 0, dp(8)) }
        var curPreviewSize = "4x3"
        val sizeBtns = mutableMapOf<String, TextView>()

        val previewBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        val prevTop = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val prevLeft = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val prevGreet = TextView(this).apply { text = "Chào buổi sáng"; textSize = 10.5f; setTypeface(null, Typeface.BOLD) }
        val prevClock = TextView(this).apply { text = "09:59"; textSize = 36f; setTypeface(null, Typeface.BOLD) }
        val prevDate = TextView(this).apply { text = "Thứ Bảy, 28 Thg 11"; textSize = 12f; setTypeface(null, Typeface.BOLD) }
        val prevLunar = TextView(this).apply {
            text = "20/10 ÂL • Bính Ngọ"; textSize = 9.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = roundBg("#0F172A", 12); setPadding(dp(8), dp(2), dp(8), dp(2))
        }
        prevLeft.addView(prevGreet); prevLeft.addView(prevClock); prevLeft.addView(prevDate); prevLeft.addView(prevLunar)

        val prevRight = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
        val prevTemp = TextView(this).apply { text = "☁️ 22°"; textSize = 26f; setTypeface(null, Typeface.BOLD) }
        val prevWeatherDesc = TextView(this).apply { text = "Nhiều mây • 💧 0%"; textSize = 10f; setTypeface(null, Typeface.BOLD) }
        val prevLoc = TextView(this).apply { text = "📍 ${p.getString("name", "Nênh")} • ↑26° ↓16°"; textSize = 9.5f }
        val prevExtraWeather = TextView(this).apply { text = "Ẩm 59% • Gió 13 km/h\nCảm giác 21° • UV 6"; textSize = 8.5f; gravity = Gravity.END }
        val prevBatt = TextView(this).apply {
            text = "🔋 71% • 29.8°C"; textSize = 9.5f; setTypeface(null, Typeface.BOLD)
            background = roundBg("#FFFFFF", 10); setPadding(dp(6), dp(2), dp(6), dp(2))
        }
        prevRight.addView(prevTemp); prevRight.addView(prevWeatherDesc); prevRight.addView(prevLoc); prevRight.addView(prevExtraWeather); prevRight.addView(prevBatt)

        prevTop.addView(prevLeft, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        prevTop.addView(prevRight)
        previewBox.addView(prevTop)

        // Dải tuần 7 ngày (4x3)
        val prevWeekRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, dp(8)) }
        val weekLabels = listOf(Triple("T2", "23", "15"), Triple("T3", "24", "16"), Triple("T4", "25", "17"), Triple("T5", "26", "18"), Triple("T6", "27", "19"), Triple("T7", "28", "20"), Triple("CN", "29", "21"))
        val weekTextViews = mutableListOf<TextView>()
        weekLabels.forEachIndexed { idx, (dowL, solL, lunL) ->
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(4))
                if (idx == 5) background = roundBg("#F97316", 12)
            }
            val tv = TextView(this).apply {
                text = "$dowL\n$solL\n$lunL"; textSize = 9.5f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD)
                if (idx == 5) setTextColor(Color.WHITE) else if (idx == 6) setTextColor(Color.parseColor("#E11D48"))
            }
            weekTextViews.add(tv)
            col.addView(tv)
            prevWeekRow.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        previewBox.addView(prevWeekRow)

        // Khung dự báo 3 ngày đáy Widget 4x3 (H.NAY / CN / THỨ 2)
        val prevForecastBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; background = roundBg("#FFFFFF", 14); alpha = 0.85f; setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        listOf("H.NAY\n☁️\n💧 0%\n↑26° ↓16°", "CN\n⛅\n💧 0%\n↑27° ↓17°", "THỨ 2\n☁️\n💧 16%\n↑25° ↓18°").forEach { fc ->
            prevForecastBox.addView(TextView(this).apply {
                text = fc; textSize = 9f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A"))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        previewBox.addView(prevForecastBox)

        listOf("2x1", "4x1", "4x2", "4x3").forEach { szKey ->
            val b = TextView(this).apply {
                text = szKey; textSize = 10f; setTypeface(null, Typeface.BOLD); setPadding(dp(8), dp(4), dp(8), dp(4))
                background = roundBg(if (szKey == curPreviewSize) "#4F46E5" else "#334155", 8)
                setTextColor(Color.WHITE)
                setOnClickListener {
                    curPreviewSize = szKey
                    sizeBtns.forEach { (k, v) -> v.background = roundBg(if (k == curPreviewSize) "#4F46E5" else "#334155", 8) }
                    prevGreet.visibility = if (curPreviewSize in listOf("4x2", "4x3")) View.VISIBLE else View.GONE
                    prevExtraWeather.visibility = if (curPreviewSize == "4x3") View.VISIBLE else View.GONE
                    prevBatt.visibility = if (curPreviewSize in listOf("4x2", "4x3")) View.VISIBLE else View.GONE
                    prevWeekRow.visibility = if (curPreviewSize == "4x3") View.VISIBLE else View.GONE
                    prevForecastBox.visibility = if (curPreviewSize == "4x3") View.VISIBLE else View.GONE
                }
            }
            sizeBtns[szKey] = b
            sizeBar.addView(b, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(4), 0, 0, 0) })
        }
        stageWrapper.addView(sizeBar)
        stageWrapper.addView(previewBox)
        widgetCard.addView(stageWrapper)

        // Biến trạng thái tùy chỉnh
        var selBg1 = p.getString("w_bg1", "#6EC1F2") ?: "#6EC1F2"
        var selBg2 = p.getString("w_bg2", "#3B82F6") ?: "#3B82F6"
        var selColClock = p.getString("w_col_clock", "#0F172A") ?: "#0F172A"
        var selColTemp = p.getString("w_col_temp", "#0F172A") ?: "#0F172A"
        var selColDate = p.getString("w_col_date", "#0F172A") ?: "#0F172A"

        var bgOpacity = p.getInt("w_bgop", 80)
        var bgRadius = p.getInt("w_radius", 20)
        var szClock = p.getInt("w_clock", 42)
        var szTemp = p.getInt("w_temp", 28)
        var szDate = p.getInt("w_date", 13)

        val cbBorder = CheckBox(this).apply { text = "Viền kính phát sáng"; isChecked = p.getBoolean("w_border", true) }
        val cbSec = CheckBox(this).apply { text = "Đồng hồ chạy giây liên tục"; isChecked = p.getBoolean("show_sec", false) }
        val cbLunar = CheckBox(this).apply { text = "Hiển thị Lịch Âm & Can Chi"; isChecked = p.getBoolean("show_lunar", true) }

        fun refreshPreview() {
            previewBox.background = gradientBg(selBg1, selBg2, bgRadius, bgOpacity, if (cbBorder.isChecked) "#FFFFFF" else null)
            prevClock.setTextColor(Color.parseColor(selColClock))
            prevTemp.setTextColor(Color.parseColor(selColTemp))
            prevDate.setTextColor(Color.parseColor(selColDate))
            prevGreet.setTextColor(Color.parseColor(selColDate))
            prevLoc.setTextColor(Color.parseColor(selColDate))

            prevClock.textSize = (szClock * 0.85f)
            prevTemp.textSize = (szTemp * 0.85f)
            prevDate.textSize = szDate.toFloat()
            prevLunar.textSize = (szDate - 2).coerceAtLeast(9).toFloat()

            prevClock.text = if (cbSec.isChecked) "12:07:30" else "12:07"
            prevLunar.visibility = if (cbLunar.isChecked) View.VISIBLE else View.GONE
        }

        // Bảng chọn phối màu nền nhanh
        widgetCard.addView(TextView(this).apply { text = "1. Bảng phối màu nền Widget (Chạm để chọn):"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#334155")); setPadding(0, dp(12), 0, dp(6)) })
        val paletteRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val presets = listOf(
            Triple("#6EC1F2", "#3B82F6", "#0F172A"),
            Triple("#FB923C", "#DB2777", "#FFFFFF"),
            Triple("#10B981", "#065F46", "#FFFFFF"),
            Triple("#8B5CF6", "#312E81", "#FFFFFF"),
            Triple("#0F172A", "#020617", "#FFFFFF"),
            Triple("#FFFFFF", "#E2E8F0", "#0F172A"),
            Triple("#FDE047", "#F59E0B", "#0F172A")
        )
        presets.forEach { (c1, c2, tc) ->
            val swatch = View(this).apply {
                background = gradientBg(c1, c2, 18, 100, "#CBD5E1")
                setOnClickListener {
                    selBg1 = c1; selBg2 = c2
                    selColClock = tc; selColTemp = tc; selColDate = tc
                    refreshPreview()
                }
            }
            paletteRow.addView(swatch, LinearLayout.LayoutParams(dp(34), dp(34)).apply { setMargins(0, 0, dp(8), 0) })
        }
        widgetCard.addView(paletteRow)

        val colorNames = arrayOf("Đen than", "Trắng sáng", "Vàng rực", "Xanh dương", "Đỏ cam", "Xanh ngọc")
        val colorHexes = arrayOf("#0F172A", "#FFFFFF", "#FDE047", "#1D4ED8", "#EA580C", "#059669")

        fun createColorRow(title: String, initialHex: String, onPick: (String) -> Unit): LinearLayout {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(6), 0, dp(2)) }
            row.addView(TextView(this).apply { text = title; textSize = 12f; setTextColor(Color.parseColor("#475569")) }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val sp = Spinner(this).apply {
                adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, colorNames)
                setSelection(colorHexes.indexOf(initialHex).coerceAtLeast(0))
                onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) { onPick(colorHexes[pos]); refreshPreview() }
                    override fun onNothingSelected(p0: AdapterView<*>?) {}
                }
            }
            row.addView(sp, LinearLayout.LayoutParams(dp(145), LinearLayout.LayoutParams.WRAP_CONTENT))
            return row
        }

        widgetCard.addView(createColorRow("Màu chữ Giờ (Đồng hồ):", selColClock) { selColClock = it })
        widgetCard.addView(createColorRow("Màu chữ Nhiệt độ (°C):", selColTemp) { selColTemp = it })
        widgetCard.addView(createColorRow("Màu chữ Ngày Tháng & Âm:", selColDate) { selColDate = it })

        fun addSlider(labelPrefix: String, unit: String, minVal: Int, maxVal: Int, curVal: Int, onVal: (Int) -> Unit) {
            val lbl = TextView(this).apply {
                text = "$labelPrefix: $curVal$unit"; textSize = 12f; setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#334155")); setPadding(0, dp(8), 0, 0)
            }
            val sb = SeekBar(this).apply {
                max = maxVal - minVal
                progress = curVal - minVal
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                        val realV = prog + minVal
                        lbl.text = "$labelPrefix: $realV$unit"
                        onVal(realV)
                        refreshPreview()
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            }
            widgetCard.addView(lbl)
            widgetCard.addView(sb)
        }

        addSlider("Độ đậm / Trong suốt nền", "%", 0, 100, bgOpacity) { bgOpacity = it }
        addSlider("Độ bo góc Widget", "dp", 0, 40, bgRadius) { bgRadius = it }
        addSlider("Cỡ chữ Giờ (Đồng hồ)", "sp", 24, 68, szClock) { szClock = it }
        addSlider("Cỡ chữ Nhiệt độ (°C)", "sp", 16, 48, szTemp) { szTemp = it }
        addSlider("Cỡ chữ Ngày Tháng Năm & Âm", "sp", 9, 20, szDate) { szDate = it }

        listOf(cbBorder, cbSec, cbLunar).forEach {
            it.setOnCheckedChangeListener { _, _ -> refreshPreview() }
            widgetCard.addView(it)
        }
        refreshPreview()

        widgetCard.addView(TextView(this).apply {
            text = "📍 Vị trí cập nhật thời tiết"; textSize = 13f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A")); setPadding(0, dp(10), 0, dp(6))
        })
        val edName = styledInput("Tên địa điểm", p.getString("name", "Nênh") ?: "Nênh")
        val locCoordRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, dp(12)) }
        val edLat = styledInput("Vĩ độ (lat)", p.getString("lat", "21.2383") ?: "21.2383", isNumber = true)
        val edLon = styledInput("Kinh độ (lon)", p.getString("lon", "106.1427") ?: "106.1427", isNumber = true)
        locCoordRow.addView(edLat, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        locCoordRow.addView(edLon, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        widgetCard.addView(edName)
        widgetCard.addView(locCoordRow)

        val btnSave = TextView(this).apply {
            text = "LƯU TÙY CHỈNH & CẬP NHẬT WIDGET"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = gradientBg("#4F46E5", "#2563EB", 14); setPadding(dp(16), dp(13), dp(16), dp(13))
            setOnClickListener {
                val locName = edName.text.toString().ifBlank { "Nênh" }
                p.edit()
                    .putString("w_bg1", selBg1).putString("w_bg2", selBg2)
                    .putString("w_col_clock", selColClock).putString("w_col_temp", selColTemp).putString("w_col_date", selColDate)
                    .putInt("w_bgop", bgOpacity).putInt("w_radius", bgRadius)
                    .putInt("w_clock", szClock).putInt("w_temp", szTemp).putInt("w_date", szDate)
                    .putBoolean("w_border", cbBorder.isChecked).putBoolean("show_sec", cbSec.isChecked).putBoolean("show_lunar", cbLunar.isChecked)
                    .putString("name", locName).putString("lat", edLat.text.toString()).putString("lon", edLon.text.toString())
                    .apply()

                headerSubTitle.text = "📍 $locName • Lịch Âm & Phong Thủy"
                for (cls in listOf(Widget4x2::class.java, Widget4x3::class.java)) {
                    sendBroadcast(Intent(this@MainActivity, cls).setAction(BaseWidget.ACTION_REFRESH))
                }
                Toast.makeText(this@MainActivity, "✅ Đã lưu toàn bộ phối màu & cập nhật Widget!", Toast.LENGTH_LONG).show()
            }
        }
        widgetCard.addView(btnSave)
        container.addView(widgetCard)

        // ---------- 2. CARD LỌC NGÀY CƯỚI HỎI / ĐẠI SỰ THEO TUỔI ----------
        val wedCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = roundBg("#FFFFFF", 22, "#E2E8F0"); setPadding(dp(16), dp(16), dp(16), dp(16))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(14), 0, dp(14)) }
        }
        wedCard.addView(TextView(this).apply { text = "💍 Chọn Ngày Cưới Hỏi, Khai Trương & Động Thổ"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#9F1239")) })
        wedCard.addView(TextView(this).apply { text = "Tự động lọc ngày Hoàng Đạo trong tháng, loại bỏ Nguyệt Kỵ & tuổi xung khắc."; textSize = 11.5f; setTextColor(Color.parseColor("#64748B")); setPadding(0, dp(2), 0, dp(10)) })

        val wedInputs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(10)) }
        val spPurpose = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, arrayOf("💍 Cưới hỏi", "🏪 Khai trương", "🏠 Động thổ", "✈️ Xuất hành"))
        }
        val edWedBorn = styledInput("Năm sinh (1996)", "1996", isNumber = true, centerText = true)
        wedInputs.addView(spPurpose, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f).apply { setMargins(0, 0, dp(8), 0) })
        wedInputs.addView(edWedBorn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        wedCard.addView(wedInputs)

        val wedResultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val btnFilterWed = TextView(this).apply {
            text = "✨ LỌC NGÀY ĐẸP TRONG THÁNG $selMonth/$selYear"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = gradientBg("#E11D48", "#BE123C", 12); setPadding(dp(14), dp(11), dp(14), dp(11))
            setOnClickListener {
                wedResultBox.removeAllViews()
                val bornY = edWedBorn.text.toString().toIntOrNull() ?: 1996
                val userChi = (bornY + 8) % 12
                val xungChi = (userChi + 6) % 12
                val c = Calendar.getInstance().apply { set(selYear, selMonth - 1, 1) }
                var count = 0
                for (d in 1..c.getActualMaximum(Calendar.DAY_OF_MONTH)) {
                    val info = analyzeDate(d, selMonth, selYear)
                    val l = Lunar.convert(d, selMonth, selYear)
                    val isKy = l.day in listOf(5, 14, 23, 3, 7, 13, 18, 22, 27)
                    if (info.isHoangDao && !isKy && info.chiDayIdx != xungChi && count < 6) {
                        count++
                        val item = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.VERTICAL; background = roundBg("#FFF1F2", 12, "#FECDD3"); setPadding(dp(12), dp(10), dp(12), dp(10))
                        }.apply {
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(8), 0, 0) }
                        }
                        item.addView(TextView(this@MainActivity).apply {
                            text = "✅ Dương $d/$selMonth/$selYear (Âm ${l.day}/${l.month}) • Ngày ${info.canChiDay}"
                            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#881337"))
                        })
                        item.addView(TextView(this@MainActivity).apply {
                            text = "${info.truc} • Cung ${info.lucDieu} • Giờ đẹp: ${info.gioHoangDao.take(36)}..."
                            textSize = 11f; setTextColor(Color.parseColor("#475569")); setPadding(0, dp(2), 0, 0)
                        })
                        wedResultBox.addView(item)
                    }
                }
            }
        }
        wedCard.addView(btnFilterWed)
        wedCard.addView(wedResultBox)
        container.addView(wedCard)

        // ---------- 3. CARD XEM TUỔI TƯƠNG HỢP & XUNG KHẮC ----------
        val compCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = roundBg("#FFFFFF", 22, "#E2E8F0"); setPadding(dp(16), dp(16), dp(16), dp(16))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, dp(14)) }
        }
        compCard.addView(TextView(this).apply { text = "☯️ Xem Tuổi Tương Hợp & Xung Khắc"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E1B4B")) })
        val compRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, dp(10)) }
        val edY1 = styledInput("Năm Người 1 (1993)", "1993", isNumber = true, centerText = true)
        val edY2 = styledInput("Năm Người 2 (1996)", "1996", isNumber = true, centerText = true)
        compRow.addView(edY1, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        compRow.addView(edY2, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        compCard.addView(compRow)

        val compResTv = TextView(this).apply {
            text = "Nhập năm sinh 2 người để xem điểm tương hợp Tam Hợp, Lục Hợp & Ngũ Hành."
            textSize = 12.5f; setTextColor(Color.parseColor("#1E293B")); background = roundBg("#F8FAFC", 12, "#CBD5E1"); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val btnComp = TextView(this).apply {
            text = "☯️ PHÂN TÍCH ĐỘ HỢP KHẮC"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = roundBg("#1E293B", 12); setPadding(dp(14), dp(11), dp(14), dp(11))
            setOnClickListener {
                val y1 = edY1.text.toString().toIntOrNull() ?: 1993
                val y2 = edY2.text.toString().toIntOrNull() ?: 1996
                val chi1 = (y1 + 8) % 12; val chi2 = (y2 + 8) % 12
                val cc1 = "${CAN[(y1 + 6) % 10]} ${CHI[chi1]}"
                val cc2 = "${CAN[(y2 + 6) % 10]} ${CHI[chi2]}"
                val diff = abs(chi1 - chi2)
                var score = 65
                val rel = when {
                    diff == 4 || diff == 8 -> { score += 25; "🌟 Tam Hợp (Rất tốt, hỗ trợ nhau phát triển)" }
                    (chi1 + chi2) % 12 == 1 -> { score += 20; "💖 Lục Hợp (Quý nhân tương trợ, hòa thuận)" }
                    diff == 6 -> { score -= 25; "⚠️ Lục Xung / Tứ Hành Xung (Cần nhường nhịn)" }
                    else -> "⚖️ Bình hòa (Không hợp không xung)"
                }
                compResTv.text = "👨 $y1 ($cc1)  &  👩 $y2 ($cc2)\n• Điểm tương hợp: $score/100 điểm\n• Địa Chi: $rel"
            }
        }
        compCard.addView(btnComp, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, dp(10)) })
        compCard.addView(compResTv)
        container.addView(compCard)

        // ---------- 4. CARD TÍNH TUỔI & VIỆC CẦN LÀM ----------
        val extraCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = roundBg("#FFFFFF", 22, "#E2E8F0"); setPadding(dp(16), dp(16), dp(16), dp(16))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, dp(14)) }
        }
        extraCard.addView(TextView(this).apply { text = "🎂 Tính Tuổi & 📝 Việc Cần Làm"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A")) })

        val ageRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, dp(8)) }
        val edBirthY = styledInput("Năm sinh (1993)", "1993", isNumber = true, centerText = true)
        val tvAgeOut = TextView(this).apply { text = "1993: Quý Dậu"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.parseColor("#4F46E5")) }
        val btnCalcAge = TextView(this).apply {
            text = "Tính tuổi"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); background = roundBg("#1E293B", 10); setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener {
                val by = edBirthY.text.toString().toIntOrNull() ?: 1993
                val age = Calendar.getInstance().get(Calendar.YEAR) - by
                tvAgeOut.text = "$age tuổi (${CAN[(by + 6) % 10]} ${CHI[(by + 8) % 12]})"
            }
        }
        ageRow.addView(edBirthY, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        ageRow.addView(btnCalcAge)
        extraCard.addView(ageRow)
        extraCard.addView(tvAgeOut)

        val todoRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(12), 0, dp(8)) }
        val edTodo = styledInput("Thêm việc cần làm hôm nay...", "")
        val todoListBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun loadTodos(): MutableList<String> {
            val arr = JSONArray(p.getString("user_todos", "[\"Kiểm tra lịch công tác tuần mới\"]") ?: "[]")
            return MutableList(arr.length()) { arr.getString(it) }
        }
        fun refreshTodos() {
            todoListBox.removeAllViews()
            val list = loadTodos()
            list.forEachIndexed { idx, txt ->
                val r = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = roundBg("#F8FAFC", 10, "#E2E8F0"); setPadding(dp(10), dp(8), dp(10), dp(8))
                }.apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, dp(6)) }
                }
                r.addView(TextView(this).apply { text = "• $txt"; textSize = 12f; setTextColor(Color.parseColor("#1E293B")) }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                r.addView(TextView(this).apply {
                    text = "✕"; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#EF4444")); setPadding(dp(8), 0, dp(4), 0)
                    setOnClickListener {
                        val u = loadTodos(); u.removeAt(idx)
                        p.edit().putString("user_todos", JSONArray(u).toString()).apply(); refreshTodos()
                    }
                })
                todoListBox.addView(r)
            }
        }
        val btnAddTodo = TextView(this).apply {
            text = "+ Thêm"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); background = roundBg("#4F46E5", 10); setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener {
                val t = edTodo.text.toString().trim()
                if (t.isNotEmpty()) {
                    val u = loadTodos(); u.add(0, t)
                    p.edit().putString("user_todos", JSONArray(u).toString()).apply(); edTodo.text.clear(); refreshTodos()
                }
            }
        }
        todoRow.addView(edTodo, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        todoRow.addView(btnAddTodo)
        extraCard.addView(todoRow)
        extraCard.addView(todoListBox)
        refreshTodos()
        container.addView(extraCard)

        // ---------- 5. CARD VĂN KHẤN CỔ TRUYỀN ----------
        val prayerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = roundBg("#FFFFFF", 22, "#E2E8F0"); setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        prayerCard.addView(TextView(this).apply { text = "🙏 Văn Khấn Cổ Truyền (Offline)"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#92400E")) })
        val spPrayer = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, arrayOf("Văn khấn Mùng 1 & Ngày Rằm", "Văn khấn Thần Tài - Thổ Địa", "Văn khấn Động Thổ / Xây Nhà"))
        }
        val tvPrayerBody = TextView(this).apply {
            textSize = 12f; setTextColor(Color.parseColor("#334155")); background = roundBg("#FFFBEB", 12, "#FDE68A"); setPadding(dp(12), dp(12), dp(12), dp(12))
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        val prayers = arrayOf(
            "Nam mô A Di Đà Phật! (3 lần)\nCon lạy chín phương Trời, mười phương Chư Phật.\nCon kính lạy Hoàng thiên, Hậu thổ chư vị Tôn thần.\nCon kính lạy ngài Bản cảnh Thành hoàng, ngài Bản xứ Thổ địa, ngài Bản gia Táo quân.\nHôm nay là ngày Rằm / Mùng Một, tín chủ con thành tâm sửa biện hương hoa lễ vật dâng lên trước án, cầu xin phù hộ độ trì cho toàn gia bình an, vạn sự hanh thông.\nNam mô A Di Đà Phật! (3 lần)",
            "Nam mô A Di Đà Phật! (3 lần)\nCon kính lạy ngài Hoàng Thiên Hậu Thổ chư vị Tôn thần.\nCon kính lạy ngài Đông Trù Tư mệnh Táo phủ Thần quân.\nCon kính lạy Thần Tài vị tiền.\nTín chủ con thành tâm sửa biện hương hoa lễ vật kính mời ngài Thần Tài tiền vị giáng lâm trước án, chứng giám lòng thành, phù trì gia đạo hưng long, lộc tài vượng tiến.\nNam mô A Di Đà Phật! (3 lần)",
            "Nam mô A Di Đà Phật! (3 lần)\nCon kính lạy Quan Đương niên hành khiển, ngài Bản cảnh Thành hoàng, các ngài Thổ địa, Táo quân, Long mạch Tôn thần.\nHôm nay chọn được ngày lành tháng tốt, tín chủ con thành tâm sắm lễ kính cáo chư vị linh thần, cúi mong soi xét và cho phép được động thổ khởi công thuận lợi, bình an.\nNam mô A Di Đà Phật! (3 lần)"
        )
        spPrayer.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) { tvPrayerBody.text = prayers[pos] }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }
        prayerCard.addView(spPrayer)
        prayerCard.addView(tvPrayerBody)
        container.addView(prayerCard)

        // ---------- 6. TEXT BẢN QUYỀN ----------
        val footer = TextView(this).apply {
            text = "Hôm nay: $selDay/$selMonth/$selYear\nThiết kế bởi Mã Văn Sáng • FB MãSáng • Bắc Ninh\nỨng dụng Lịch Âm • Zalo: 0868667203"
            textSize = 12f; gravity = Gravity.CENTER; setTextColor(Color.parseColor("#64748B")); setPadding(0, dp(16), 0, dp(8))
        }
        container.addView(footer)

        return container
    }
}
