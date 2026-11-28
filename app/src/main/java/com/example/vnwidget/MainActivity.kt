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

class MainActivity : Activity() {
    private lateinit var p: SharedPreferences
    private lateinit var contentContainer: FrameLayout
    private lateinit var navHome: LinearLayout
    private lateinit var navConvert: LinearLayout
    private lateinit var navTools: LinearLayout
    private lateinit var headerSubTitle: TextView

    private var selYear = 2026
    private var selMonth = 11 // 1-12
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
            if (strokeHex != null) {
                setStroke(dp(strokeWidthDp), Color.parseColor(strokeHex))
            }
        }
    }

    private fun topRoundBg(fillHex: String, radiusDp: Int): GradientDrawable {
        val r = dp(radiusDp).toFloat()
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }
    }

    private fun gradientBg(startHex: String, endHex: String, radiusDp: Int, strokeHex: String? = null): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor(startHex), Color.parseColor(endHex))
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ẩn thanh ActionBar đen mặc định để giao diện tràn viền hiện đại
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
        }

        // ==================== CUSTOM TOP HEADER ====================
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(18), dp(14), dp(18), dp(14))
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
            setPadding(dp(14), dp(14), dp(14), dp(28))
        }
        scrollView.addView(contentContainer)
        root.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // ==================== CUSTOM BOTTOM NAVIGATION BAR ====================
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(8), dp(8), dp(8), dp(10))
            elevation = dp(10).toFloat()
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
                text = iconStr
                textSize = 17f
                gravity = Gravity.CENTER
            })
            addView(TextView(this@MainActivity).apply {
                text = labelStr
                textSize = 11f
                gravity = Gravity.CENTER
                setPadding(0, dp(2), 0, 0)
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
            if (k % 10 == canDayIdx && k % 12 == chiDayIdx) {
                sexagenary = k
                break
            }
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

        return FengShuiInfo(canChiDay, canChiMonth, canChiYear, napAm, xungKhac, truc, sao28, lucDieu, isHoangDao, huongHy, huongTai, gioHdList, gioHacList)
    }

    // ==================== TAB 1: TRANG CHỦ LỊCH THÁNG ====================
    private fun buildHomeTab(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Card Lịch Tháng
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

        // Hàng thứ T2 - CN
        val dowRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(8)) }
        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { idx, label ->
            dowRow.addView(TextView(this).apply {
                text = label; textSize = 11f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (idx == 6) Color.parseColor("#EF4444") else Color.parseColor("#94A3B8"))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        calCard.addView(dowRow)

        // Lưới ngày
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

        // Card Chi tiết ngày đang chọn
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

        // Card Giờ Hoàng Đạo Gradient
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

    // ==================== TAB 2: ĐỔI NGÀY & BẢNG VẠN NIÊN CHUẨN XÁC ====================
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
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A"))
        })
        card.addView(TextView(this).apply {
            text = "Tra cứu chuẩn xác theo thuật toán thiên văn Julius Day Number."
            textSize = 11.5f; setTextColor(Color.parseColor("#64748B")); setPadding(0, dp(2), 0, dp(10))
        })

        // Khung Checkbox chọn chiều đổi ngày
        val modeBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundBg("#FFFBEB", 12, "#FDE68A")
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        val cbLunar = CheckBox(this).apply {
            text = "Nhập ngày Âm lịch (Đổi sang Dương)"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#78350F"))
        }
        modeBox.addView(cbLunar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(modeBox)

        // Hàng 3 ô nhập Ngày - Tháng - Năm bo tròn
        val rowInp = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, dp(12))
        }
        val edD = styledInput("Ngày", "$selDay", isNumber = true, centerText = true)
        val edM = styledInput("Tháng", "$selMonth", isNumber = true, centerText = true)
        val edY = styledInput("Năm", "$selYear", isNumber = true, centerText = true)

        rowInp.addView(edD, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        rowInp.addView(edM, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        rowInp.addView(edY, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f))
        card.addView(rowInp)

        val resultContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Hàm tạo 1 hàng trong bảng Vạn Niên 2 cột chuyên nghiệp
        fun addTableRow(parent: LinearLayout, label: String, value: String, isAlt: Boolean, valueColorHex: String = "#1E293B") {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor(if (isAlt) "#F8FAFC" else "#FFFFFF"))
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            val tvLabel = TextView(this).apply {
                text = label
                textSize = 12f; setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#475569"))
            }
            val tvVal = TextView(this).apply {
                text = value
                textSize = 12.5f
                setTextColor(Color.parseColor(valueColorHex))
                setLineSpacing(dp(2).toFloat(), 1f)
            }
            row.addView(tvLabel, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.36f))
            row.addView(tvVal, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.64f))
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

            // 1. Thẻ tóm tắt kết quả chuyển đổi
            val sumCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundBg("#EEF2FF", 16, "#C7D2FE")
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, dp(14), 0, dp(14))
                }
            }
            sumCard.addView(TextView(this).apply {
                text = "📅 $dow • Tuần thứ $weekOfYear trong năm"
                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#4338CA"))
            })
            sumCard.addView(TextView(this).apply {
                text = "Dương lịch: $sD/$sM/$sY   ➔   Âm lịch: ${lunar.day}/${lunar.month}/${lunar.year}"
                textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A"))
                setPadding(0, dp(4), 0, dp(2))
            })
            sumCard.addView(TextView(this).apply {
                text = "Năm ${info.canChiYear} • ${if (info.isHoangDao) "✨ Ngày Hoàng Đạo (Tốt)" else "⚠️ Ngày Hắc Đạo (Thận trọng)"}"
                textSize = 12f; setTextColor(Color.parseColor(if (info.isHoangDao) "#047857" else "#BE123C"))
            })
            resultContainer.addView(sumCard)

            // 2. Bảng Xem Ngày Tốt Xấu Chi Tiết (Thiết kế chuẩn bảng xanh ngọc lục bảo)
            val tableWrapper = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundBg("#FFFFFF", 16, "#CBD5E1")
            }
            val tableHeader = TextView(this).apply {
                text = "📜 BẢNG LUẬN GIẢI TỐT XẤU & KIÊNG KỴ"
                textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = topRoundBg("#065F46", 15)
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            tableWrapper.addView(tableHeader)

            addTableRow(tableWrapper, "Can Chi & Nạp Âm", "Ngày ${info.canChiDay}, Tháng ${info.canChiMonth}\nNgũ hành: ${info.napAm}", true)
            addTableRow(tableWrapper, "Tuổi Xung Khắc", info.xungKhac, false, "#E11D48")
            addTableRow(tableWrapper, "Thập Nhị Kiến Trừ", info.truc, true)
            addTableRow(tableWrapper, "Nhị Thập Bát Tú", "Sao ${info.sao28}", false)
            addTableRow(tableWrapper, "Khổng Minh Lục Diệu", "Cung ${info.lucDieu}", true, "#047857")
            addTableRow(tableWrapper, "Hướng Xuất Hành", "Hỷ Thần: ${info.huongHy}\nTài Thần: ${info.huongTai}", false)
            addTableRow(tableWrapper, "Việc Nên Làm", "Cầu phúc, giao dịch, ký kết nhỏ, dọn dẹp nhà cửa, gặp gỡ quý nhân.", true, "#047857")

            val kiengKyText = if (lunar.day in listOf(5, 14, 23)) {
                "⚠️ Phạm ngày Nguyệt Kỵ (Mùng 5, 14, 23): Đại kỵ xuất hành đi xa, khởi công xây nhà hay an táng."
            } else {
                "Tránh động thổ lớn, lợp mái nhà, sửa bếp hoặc chôn cất vào các khung giờ Hắc Đạo."
            }
            addTableRow(tableWrapper, "Kiêng Kỵ & Đại Sự", kiengKyText, false, "#BE123C")
            addTableRow(tableWrapper, "Giờ Hoàng Đạo", info.gioHoangDao, true, "#1D4ED8")
            addTableRow(tableWrapper, "Giờ Hắc Đạo", info.gioHacDao, false, "#64748B")

            resultContainer.addView(tableWrapper)
        }

        val btnSearch = TextView(this).apply {
            text = "🔍 TRA CỨU CHI TIẾT NGÀY"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradientBg("#4F46E5", "#2563EB", 14)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener {
                val d = edD.text.toString().toIntOrNull() ?: selDay
                val m = edM.text.toString().toIntOrNull() ?: selMonth
                val y = edY.text.toString().toIntOrNull() ?: selYear
                renderResult(d, m, y, cbLunar.isChecked)
            }
        }
        card.addView(btnSearch)
        card.addView(resultContainer)
        container.addView(card)

        renderResult(selDay, selMonth, selYear, false)
        return container
    }

    // ==================== TAB 3: TIỆN ÍCH, VIỆC CẦN LÀM & CẤU HÌNH WIDGET ====================
    private fun buildToolsTab(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // ---------- 1. CARD TÍNH TUỔI & SỐ THÁNG ----------
        val ageCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        ageCard.addView(TextView(this).apply { text = "🎂 Tính Tuổi & Can Chi Bản Mệnh"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A")) })
        val ageRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, dp(10)) }
        val edBirthD = styledInput("Ngày", "13", isNumber = true, centerText = true)
        val edBirthM = styledInput("Tháng", "1", isNumber = true, centerText = true)
        val edBirthY = styledInput("Năm sinh", "1993", isNumber = true, centerText = true)
        ageRow.addView(edBirthD, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        ageRow.addView(edBirthM, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        ageRow.addView(edBirthY, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f))
        ageCard.addView(ageRow)

        val tvAgeRes = TextView(this).apply {
            text = "Sinh 13/01/1993: 33 tuổi 10 tháng • Tuổi Quý Dậu"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#4338CA"))
            background = roundBg("#EEF2FF", 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val btnAge = TextView(this).apply {
            text = "Tính Tuổi Chi Tiết"
            textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = roundBg("#1E293B", 12)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            setOnClickListener {
                val bm = edBirthM.text.toString().toIntOrNull() ?: 1
                val by = edBirthY.text.toString().toIntOrNull() ?: 1993
                val now = Calendar.getInstance()
                val curY = now.get(Calendar.YEAR)
                val curM = now.get(Calendar.MONTH) + 1
                val years = curY - by
                val months = (curM - bm).coerceAtLeast(0)
                val canY = CAN[(by + 6) % 10]
                val chiY = CHI[(by + 8) % 12]
                tvAgeRes.text = "Năm sinh $by ($canY $chiY): $years tuổi $months tháng"
            }
        }
        ageCard.addView(btnAge, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, dp(10)) })
        ageCard.addView(tvAgeRes)
        container.addView(ageCard)

        // ---------- 2. CARD VIỆC CẦN LÀM HÔM NAY (LƯU TRỮ THẬT) ----------
        val todoCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(12), 0, dp(12))
            }
        }
        todoCard.addView(TextView(this).apply { text = "📝 Việc Cần Làm Hôm Nay"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A")) })

        val todoInputRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, dp(10)) }
        val edTodo = styledInput("Nhập nội dung công việc...", "", isNumber = false)
        val todoListContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun loadTodos(): MutableList<String> {
            val raw = p.getString("user_todos", "[\"Kiểm tra lịch công tác tuần mới\"]") ?: "[]"
            val arr = JSONArray(raw)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) list.add(arr.getString(i))
            return list
        }

        fun saveTodos(list: List<String>) {
            val arr = JSONArray()
            list.forEach { arr.put(it) }
            p.edit().putString("user_todos", arr.toString()).apply()
        }

        fun refreshTodoList() {
            todoListContainer.removeAllViews()
            val list = loadTodos()
            if (list.isEmpty()) {
                todoListContainer.addView(TextView(this).apply {
                    text = "Chưa có công việc nào."
                    textSize = 12f; setTextColor(Color.parseColor("#94A3B8"))
                })
                return
            }
            list.forEachIndexed { idx, item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = roundBg("#F8FAFC", 10, "#E2E8F0")
                    setPadding(dp(12), dp(8), dp(10), dp(8))
                }.apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        setMargins(0, 0, 0, dp(6))
                    }
                }
                row.addView(TextView(this).apply {
                    text = "• $item"; textSize = 12.5f; setTextColor(Color.parseColor("#1E293B"))
                }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(TextView(this).apply {
                    text = "✕"; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#EF4444"))
                    setPadding(dp(8), dp(2), dp(4), dp(2))
                    setOnClickListener {
                        val updated = loadTodos()
                        updated.removeAt(idx)
                        saveTodos(updated)
                        refreshTodoList()
                    }
                })
                todoListContainer.addView(row)
            }
        }

        val btnAddTodo = TextView(this).apply {
            text = "+ Thêm"
            textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = roundBg("#4F46E5", 12)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener {
                val txt = edTodo.text.toString().trim()
                if (txt.isNotEmpty()) {
                    val updated = loadTodos()
                    updated.add(0, txt)
                    saveTodos(updated)
                    edTodo.text.clear()
                    refreshTodoList()
                }
            }
        }
        todoInputRow.addView(edTodo, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) })
        todoInputRow.addView(btnAddTodo)
        todoCard.addView(todoInputRow)
        todoCard.addView(todoListContainer)
        refreshTodoList()
        container.addView(todoCard)

        // ---------- 3. CARD TÙY CHỈNH WIDGET LỊCH ÂM & XEM TRƯỚC TRỰC TIẾP ----------
        val widgetCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20, "#E2E8F0")
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        widgetCard.addView(TextView(this).apply {
            text = "🎨 Tùy Chỉnh Giao Diện Widget"
            textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E1B4B"))
        })

        // Khung Xem Trước Widget (Live Preview)
        val previewBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(12), 0, dp(14))
            }
        }
        val prevTop = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val prevLeft = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val prevGreet = TextView(this).apply { text = "Chào buổi sáng"; textSize = 11f }
        val prevClock = TextView(this).apply { text = "11:16"; textSize = 32f; setTypeface(null, Typeface.BOLD) }
        val prevDate = TextView(this).apply { text = "Thứ Bảy, 28 Thg 11"; textSize = 12f; setTypeface(null, Typeface.BOLD) }
        val prevLunar = TextView(this).apply {
            text = "20/10 ÂL • Bính Ngọ"; textSize = 10f; setTextColor(Color.WHITE)
            background = roundBg("#0F172A", 12); setPadding(dp(8), dp(2), dp(8), dp(2))
        }
        prevLeft.addView(prevGreet); prevLeft.addView(prevClock); prevLeft.addView(prevDate); prevLeft.addView(prevLunar)

        val prevRight = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
        val prevTemp = TextView(this).apply { text = "⛅ 22°"; textSize = 24f; setTypeface(null, Typeface.BOLD) }
        val prevLoc = TextView(this).apply { text = "📍 ${p.getString("name", "Nênh")} • ↑26° ↓16°"; textSize = 10.5f }
        val prevBatt = TextView(this).apply {
            text = "🔋 85% • 29.8°C"; textSize = 10f
            background = roundBg("#FFFFFF", 10); setPadding(dp(6), dp(2), dp(6), dp(2))
        }
        prevRight.addView(prevTemp); prevRight.addView(prevLoc); prevRight.addView(prevBatt)

        prevTop.addView(prevLeft, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        prevTop.addView(prevRight)
        previewBox.addView(prevTop)
        widgetCard.addView(previewBox)

        // Spinner Kiểu nền
        val bgOptions = arrayOf("Xanh trời", "Hoàng hôn ấm", "Rừng xanh ngọc", "Tím hoàng gia", "Đêm huyền bí", "Kính mờ trắng")
        val bgKeys = arrayOf("sky", "sunset", "forest", "purple", "night", "glass")
        val spBg = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, bgOptions)
            setSelection(bgKeys.indexOf(p.getString("w_bg", "sky")).coerceAtLeast(0))
        }
        widgetCard.addView(TextView(this).apply { text = "Kiểu nền Widget"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#475569")) })
        widgetCard.addView(spBg)

        // SeekBar Độ đậm nền
        var bgOpacity = p.getInt("w_bgop", 75)
        val lblOp = TextView(this).apply { text = "Độ đậm nền: $bgOpacity%"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#475569")); setPadding(0, dp(8), 0, 0) }
        val sbOp = SeekBar(this).apply { max = 100; progress = bgOpacity }
        widgetCard.addView(lblOp); widgetCard.addView(sbOp)

        // SeekBar Bo góc
        var bgRadius = p.getInt("w_radius", 18)
        val lblRad = TextView(this).apply { text = "Bo góc Widget: ${bgRadius}dp"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#475569")); setPadding(0, dp(8), 0, 0) }
        val sbRad = SeekBar(this).apply { max = 36; progress = bgRadius }
        widgetCard.addView(lblRad); widgetCard.addView(sbRad)

        // SeekBar Cỡ số đồng hồ
        var clockSp = p.getInt("w_clock", 66)
        val lblClock = TextView(this).apply { text = "Cỡ số đồng hồ: ${clockSp}sp"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#475569")); setPadding(0, dp(8), 0, 0) }
        val sbClock = SeekBar(this).apply { max = 72; progress = clockSp }
        widgetCard.addView(lblClock); widgetCard.addView(sbClock)

        // Checkboxes hiển thị
        val cb24h = CheckBox(this).apply { text = "Đồng hồ 24 giờ"; isChecked = p.getBoolean("w_24h", true) }
        val cbSec = CheckBox(this).apply { text = "Hiển thị giây (chạy liên tục)"; isChecked = p.getBoolean("show_sec", false) }
        val cbGreet = CheckBox(this).apply { text = "Hiển thị lời chào buổi"; isChecked = p.getBoolean("w_greet", true) }
        val cbLunar = CheckBox(this).apply { text = "Hiển thị Lịch Âm & Can Chi"; isChecked = p.getBoolean("show_lunar", true) }
        val cbBatt = CheckBox(this).apply { text = "Hiển thị Pin & nhiệt độ máy"; isChecked = p.getBoolean("w_batt", true) }
        val cbWeek = CheckBox(this).apply { text = "Hiển thị dải lịch tuần"; isChecked = p.getBoolean("w_week", true) }
        val cbBorder = CheckBox(this).apply { text = "Viền kính sáng"; isChecked = p.getBoolean("w_border", true) }

        listOf(cb24h, cbSec, cbGreet, cbLunar, cbBatt, cbWeek, cbBorder).forEach { widgetCard.addView(it) }

        fun updateLivePreview() {
            val idx = spBg.selectedItemPosition
            val (c1, c2, textCol) = when (bgKeys[idx]) {
                "sunset" -> Triple("#FB923C", "#DB2777", "#FFFFFF")
                "forest" -> Triple("#34D399", "#047857", "#FFFFFF")
                "purple" -> Triple("#A78BFA", "#4C1D95", "#FFFFFF")
                "night" -> Triple("#1E293B", "#020617", "#FFFFFF")
                "glass" -> Triple("#FFFFFF", "#E2E8F0", "#0F172A")
                else -> Triple("#6EC1F2", "#3B82F6", "#0F172A")
            }
            previewBox.background = gradientBg(c1, c2, bgRadius, if (cbBorder.isChecked) "#FFFFFF" else null)
            previewBox.alpha = (bgOpacity.coerceAtLeast(25) / 100f)
            prevGreet.setTextColor(Color.parseColor(textCol))
            prevClock.setTextColor(Color.parseColor(textCol))
            prevDate.setTextColor(Color.parseColor(textCol))
            prevTemp.setTextColor(Color.parseColor(textCol))
            prevLoc.setTextColor(Color.parseColor(textCol))

            prevClock.text = if (cbSec.isChecked) "11:16:45" else "11:16"
            prevGreet.visibility = if (cbGreet.isChecked) View.VISIBLE else View.GONE
            prevLunar.visibility = if (cbLunar.isChecked) View.VISIBLE else View.GONE
            prevBatt.visibility = if (cbBatt.isChecked) View.VISIBLE else View.GONE
        }

        spBg.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = updateLivePreview()
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        sbOp.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                bgOpacity = prog.coerceAtLeast(15); lblOp.text = "Độ đậm nền: $bgOpacity%"; updateLivePreview()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        sbRad.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                bgRadius = prog; lblRad.text = "Bo góc Widget: ${bgRadius}dp"; updateLivePreview()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        sbClock.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                clockSp = prog.coerceAtLeast(30); lblClock.text = "Cỡ số đồng hồ: ${clockSp}sp"
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        listOf(cb24h, cbSec, cbGreet, cbLunar, cbBatt, cbWeek, cbBorder).forEach {
            it.setOnCheckedChangeListener { _, _ -> updateLivePreview() }
        }
        updateLivePreview()

        // Vị trí thời tiết
        widgetCard.addView(TextView(this).apply {
            text = "📍 Vị trí cập nhật thời tiết"; textSize = 13f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A")); setPadding(0, dp(12), 0, dp(6))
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
            text = "LƯU CẤU HÌNH & CẬP NHẬT WIDGET"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = gradientBg("#4F46E5", "#2563EB", 14)
            setPadding(dp(16), dp(13), dp(16), dp(13))
            setOnClickListener {
                val locName = edName.text.toString().ifBlank { "Nênh" }
                p.edit()
                    .putString("w_bg", bgKeys[spBg.selectedItemPosition])
                    .putInt("w_bgop", bgOpacity)
                    .putInt("w_radius", bgRadius)
                    .putInt("w_clock", clockSp)
                    .putBoolean("w_24h", cb24h.isChecked)
                    .putBoolean("show_sec", cbSec.isChecked)
                    .putBoolean("w_greet", cbGreet.isChecked)
                    .putBoolean("show_lunar", cbLunar.isChecked)
                    .putBoolean("w_batt", cbBatt.isChecked)
                    .putBoolean("w_week", cbWeek.isChecked)
                    .putBoolean("w_border", cbBorder.isChecked)
                    .putString("name", locName)
                    .putString("lat", edLat.text.toString())
                    .putString("lon", edLon.text.toString())
                    .apply()

                headerSubTitle.text = "📍 $locName • Lịch Âm & Phong Thủy"
                for (cls in listOf(Widget4x2::class.java, Widget4x3::class.java)) {
                    sendBroadcast(Intent(this@MainActivity, cls).setAction(BaseWidget.ACTION_REFRESH))
                }
                Toast.makeText(this@MainActivity, "✅ Đã lưu cấu hình & cập nhật Widget thành công!", Toast.LENGTH_LONG).show()
            }
        }
        widgetCard.addView(btnSave)
        container.addView(widgetCard)

        // ---------- 4. TEXT BẢN QUYỀN ----------
        val footer = TextView(this).apply {
            text = "Hôm nay: $selDay/$selMonth/$selYear\nThiết kế bởi Mã Văn Sáng • Sáng • Bắc Ninh\nỨng dụng Lịch Âm • Zalo: 0868667203"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#64748B"))
            setPadding(0, dp(16), 0, dp(8))
        }
        container.addView(footer)

        return container
    }
}
