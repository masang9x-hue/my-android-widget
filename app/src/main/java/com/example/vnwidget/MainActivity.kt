package com.example.vnwidget

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar
import kotlin.math.abs

class MainActivity : Activity() {
    private var viewYear = 2026
    private var viewMonth = 11
    private var selDay = 28
    private var selMonth = 11
    private var selYear = 2026
    private var activeTab = 0

    private lateinit var homeScroll: ScrollView
    private lateinit var convScroll: ScrollView
    private lateinit var utilScroll: ScrollView
    private lateinit var navHome: LinearLayout
    private lateinit var navConv: LinearLayout
    private lateinit var navUtil: LinearLayout

    private lateinit var monthTitleTv: TextView
    private lateinit var calGridContainer: LinearLayout
    private lateinit var homeDetailCard: LinearLayout

    private val todos = mutableListOf<Pair<String, Boolean>>()
    private var previewSizeMode = "4x3"

    private val TUC_28 = arrayOf(
        "Giác Mộc Giao", "Cang Kim Long", "Đê Thổ Lạc", "Phòng Nhật Thố",
        "Tâm Nguyệt Hồ", "Vĩ Hỏa Hổ", "Cơ Thủy Báo", "Đẩu Mộc Giải",
        "Ngưu Kim Ngưu", "Nữ Thổ Bức", "Hư Nhật Thử", "Nguy Nguyệt Yến",
        "Thất Hỏa Trư", "Bích Thủy Dư", "Khuê Mộc Lang", "Lâu Kim Cẩu",
        "Vị Thổ Trĩ", "Mão Nhật Kê", "Tất Nguyệt Ô", "Chủy Hỏa Hầu",
        "Sâm Thủy Viên", "Tỉnh Mộc Hãn", "Quỷ Kim Dương", "Liễu Thổ Chương",
        "Tinh Nhật Mã", "Trương Nguyệt Lộc", "Dực Hỏa Xà", "Chẩn Thủy Dẫn"
    )
    private val TRUC_12 = arrayOf("Kiến", "Trừ", "Mãn", "Bình", "Định", "Chấp", "Phá", "Nguy", "Thành", "Thu", "Khai", "Bế")
    private val LUC_DIEU = arrayOf("Đại An", "Lưu Niên", "Tốc Hỷ", "Xích Khẩu", "Tiểu Cát", "Không Vong")
    private val NAP_AM_30 = arrayOf(
        "Hải Trung Kim", "Lư Trung Hỏa", "Đại Lâm Mộc", "Lộ Bàng Thổ", "Kiếm Phong Kim",
        "Sơn Đầu Hỏa", "Giản Hạ Thủy", "Thành Đầu Thổ", "Bạch Lạp Kim", "Dương Liễu Mộc",
        "Tuyền Trung Thủy", "Ốc Thượng Thổ", "Tích Lịch Hỏa", "Tùng Bách Mộc", "Trường Lưu Thủy",
        "Sa Trung Kim", "Sơn Hạ Hỏa", "Bình Địa Mộc", "Bích Thượng Thổ", "Kim Bạch Kim",
        "Phúc Đăng Hỏa", "Thiên Hà Thủy", "Đại Trạch Thổ", "Thoa Xuyến Kim", "Tang Đố Mộc",
        "Đại Khê Thủy", "Sa Trung Thổ", "Thiên Thượng Hỏa", "Thạch Lựu Mộc", "Đại Hải Thủy"
    )
    private val SAO_HOANG_DAO = listOf(
        "Thanh Long (Tốt mọi việc)", "Minh Đường (Tốt mọi việc)", "Kim Quỹ (Tốt cưới hỏi, tài lộc)",
        "Thiên Đức (Tốt mọi việc)", "Ngọc Đường (Tốt giao dịch, khai trương)", "Tư Mệnh (Tốt cầu phúc, xuất hành)"
    )
    private val SAO_HAC_DAO = listOf(
        "Thiên Hình (Kỵ kiện tụng)", "Chu Tước (Kỵ tranh cãi)", "Bạch Hổ (Kỵ mai táng, xuất hành)",
        "Thiên Lao (Bất lợi mọi việc)", "Nguyên Vũ (Kỵ giao dịch, mất cắp)", "Câu Trận (Kỵ động thổ, xây cất)"
    )

    data class VanNienDetail(
        val d: Int, val m: Int, val y: Int,
        val lunar: Lunar.Result,
        val dowName: String, val weekOfYear: Int,
        val yearCanChi: String, val monthCanChi: String, val dayCanChi: String,
        val napAm: String, val xungKhac: String,
        val isHoangDao: Boolean,
        val truc: String, val trucDesc: String,
        val sao28: String, val sao28Desc: String,
        val lucDieu: String, val lucDieuDesc: String,
        val banhTo: String,
        val huongHy: String, val huongTai: String,
        val saoTot: String, val saoXau: String,
        val gioHoangDao: String, val gioHacDao: String,
        val gioLyThuanPhong: String,
        val nenLam: String, val kiengKy: String
    )

    private fun computeVanNien(d: Int, m: Int, y: Int): VanNienDetail {
        val cal = Calendar.getInstance().apply { set(y, m - 1, d, 12, 0, 0) }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val dowNames = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
        val weekOfYear = cal.get(Calendar.WEEK_OF_YEAR)

        val l = Lunar.convert(d, m, y)
        val jdn = Lunar.jd(d, m, y)

        val dayCanIdx = (jdn + 9) % 10
        val dayChiIdx = (jdn + 1) % 12
        val dayCanChi = "${Lunar.CAN[dayCanIdx]} ${Lunar.CHI[dayChiIdx]}"

        val yearCanIdx = (l.year + 6) % 10
        val yearChiIdx = (l.year + 8) % 12
        val yearCanChi = "${Lunar.CAN[yearCanIdx]} ${Lunar.CHI[yearChiIdx]}"

        val monthCanIdx = (yearCanIdx * 2 + l.month + 1) % 10
        val monthChiIdx = (l.month + 1) % 12
        val monthCanChi = "${Lunar.CAN[monthCanIdx]} ${Lunar.CHI[monthChiIdx]}"

        val sexagenaryIdx = ((jdn + 49) % 60 + 60) % 60
        val napAm = NAP_AM_30[sexagenaryIdx / 2]

        val oppChi = (dayChiIdx + 6) % 12
        val xungCan1 = (dayCanIdx + 4) % 10
        val xungCan2 = (dayCanIdx + 6) % 10
        val xungKhac = "${Lunar.CAN[xungCan1]} ${Lunar.CHI[oppChi]}, ${Lunar.CAN[xungCan2]} ${Lunar.CHI[oppChi]}"

        val hdMap = mapOf(
            2 to listOf(0, 1, 4, 5, 7, 10), 8 to listOf(0, 1, 4, 5, 7, 10),
            3 to listOf(2, 3, 6, 7, 9, 0),   9 to listOf(2, 3, 6, 7, 9, 0),
            4 to listOf(4, 5, 8, 9, 11, 2),  10 to listOf(4, 5, 8, 9, 11, 2),
            5 to listOf(6, 7, 10, 11, 1, 4), 11 to listOf(6, 7, 10, 11, 1, 4),
            6 to listOf(8, 9, 0, 1, 3, 6),   0 to listOf(8, 9, 0, 1, 3, 6),
            7 to listOf(10, 11, 2, 3, 5, 8), 1 to listOf(10, 11, 2, 3, 5, 8)
        )
        val isHoangDao = hdMap[monthChiIdx]?.contains(dayChiIdx) == true

        val trucIdx = (dayChiIdx - monthChiIdx + 12) % 12
        val truc = TRUC_12[trucIdx]
        val trucDesc = when (truc) {
            "Kiến", "Mãn", "Bình", "Định", "Thành", "Khai" -> "Trực tốt — Nên khởi sự, giao dịch, cầu phúc, xuất hành."
            "Trừ", "Chấp", "Thu" -> "Trực trung bình — Tốt cho dọn dẹp, chữa bệnh, thu hoạch."
            else -> "Trực xấu ($truc) — Tiến hành muôn việc đều hung, nên thận trọng."
        }

        val saoIdx = ((jdn + 11) % 28 + 28) % 28
        val sao28 = TUC_28[saoIdx]
        val goodStars = setOf("Giác Mộc Giao", "Phòng Nhật Thố", "Vĩ Hỏa Hổ", "Cơ Thủy Báo", "Đẩu Mộc Giải", "Thất Hỏa Trư", "Bích Thủy Dư", "Khuê Mộc Lang", "Lâu Kim Cẩu", "Vị Thổ Trĩ", "Tất Nguyệt Ô", "Sâm Thủy Viên", "Tỉnh Mộc Hãn", "Trương Nguyệt Lộc", "Chẩn Thủy Dẫn")
        val sao28Desc = if (sao28 in goodStars) "Cát tinh — Tốt cho cưới hỏi, xây cất, khởi công, khai trương."
        else "Hung tinh — Nên kiêng kỵ động thổ lớn, mai táng và tranh chấp."

        val ldIdx = ((l.month + l.day - 2) % 6 + 6) % 6
        val lucDieu = LUC_DIEU[ldIdx]
        val lucDieuDesc = when (lucDieu) {
            "Đại An" -> "Cát — Mọi việc đều yên ổn, cầu tài hướng Tây Nam."
            "Tốc Hỷ" -> "Cát — Tin vui sắp tới, mưu sự nhanh thành, hướng Nam."
            "Tiểu Cát" -> "Cát — Mọi việc đều tốt lành, ít gặp trở ngại, quý nhân phù trợ."
            "Lưu Niên" -> "Hung — Mưu sự khó thành, dễ dây dưa kéo dài."
            "Xích Khẩu" -> "Hung — Đề phòng thị phi, cãi cọ, tranh chấp."
            else -> "Hung — Mưu sự bất thành, dễ hao tài tốn của."
        }

        val banhToCan = arrayOf(
            "Giáp bất khai thương tài vật hao vong (Không mở kho tránh hao tài)",
            "Ất bất栽 thực thiên chu bất trưởng (Không gieo trồng cây khó lớn)",
            "Bính bất tu táo tất kiến hỏa ương (Không sửa bếp tránh hỏa tai)",
            "Đinh bất thế đầu đầu chủ sinh sang (Không cắt tóc tránh nhọt đầu)",
            "Mậu bất thụ điền điền chủ bất tường (Không nhận đất tránh bất lợi)",
            "Kỷ bất phá khoái nhị bỉ tịnh vong (Không phá ranh giới ruộng đất)",
            "Canh bất kinh chức cơ trữ hư trương (Không dệt cửi tránh rối khung)",
            "Tân bất hợp tương chủ nhân bất thường (Không làm tương tránh hỏng vị)",
            "Nhâm bất ương thủy nan canh đê phòng (Không khơi mương tránh vỡ bờ)",
            "Quý bất từ tụng lý nhược địch cường (Không kiện tụng tránh thua thiệt)"
        )[dayCanIdx]
        val banhToChi = arrayOf(
            "Tý bất vấn bốc tự nhạ tai ương (Không bói toán tự chuốc lo)",
            "Sửu bất quan đới chủ bất hoàn hương (Không nhận chức xa quê)",
            "Dần bất tế tự thần quỷ bất thường (Không tế lễ thần linh)",
            "Mão bất xuyên tỉnh thủy tuyền bất hương (Không đào giếng nước đục)",
            "Thìn bất khốc khấp tất chủ trọng tang (Không khóc lóc tránh tang trùng)",
            "Tỵ bất viễn hành tài vật phục tàng (Không đi xa dễ mất của)",
            "Ngọ bất thiêm cái thất chủ canh trương (Không lợp mái tránh đổi chủ)",
            "Mùi bất phục dược độc khí nhập tràng (Không uống thuốc độc hại)",
            "Thân bất an sàng quỷ túy nhập phòng (Không kê giường tránh mộng mị)",
            "Dậu bất hội khách tân chủ hữu thương (Không tụ tập khách khứa)",
            "Tuất bất cật khuyển tác quái thượng sàng (Không ăn thịt chó)",
            "Hợi bất giá thú tất chủ phân trương (Không cưới gả tránh chia lìa)"
        )[dayChiIdx]

        val huongHy = arrayOf("Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam", "Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam")[dayCanIdx]
        val huongTai = arrayOf("Đông Nam", "Đông Nam", "Chính Đông", "Chính Đông", "Chính Bắc", "Chính Nam", "Tây Nam", "Tây Nam", "Chính Tây", "Tây Bắc")[dayCanIdx]

        val hdHoursMap = mapOf(
            0 to listOf(0, 1, 3, 6, 8, 9), 6 to listOf(0, 1, 3, 6, 8, 9),
            1 to listOf(2, 3, 5, 8, 10, 11), 7 to listOf(2, 3, 5, 8, 10, 11),
            2 to listOf(0, 1, 4, 5, 7, 10), 8 to listOf(0, 1, 4, 5, 7, 10),
            3 to listOf(0, 2, 3, 6, 7, 9), 9 to listOf(0, 2, 3, 6, 7, 9),
            4 to listOf(2, 4, 5, 8, 9, 11), 10 to listOf(2, 4, 5, 8, 9, 11),
            5 to listOf(1, 4, 6, 7, 10, 11), 11 to listOf(1, 4, 6, 7, 10, 11)
        )
        val hourRanges = arrayOf("23-1h", "1-3h", "3-5h", "5-7h", "7-9h", "9-11h", "11-13h", "13-15h", "15-17h", "17-19h", "19-21h", "21-23h")
        val hdIdxList = hdHoursMap[dayChiIdx] ?: listOf(0, 1, 4, 5, 7, 10)
        val hdStr = hdIdxList.joinToString(", ") { "${Lunar.CHI[it]} (${hourRanges[it]})" }
        val hacStr = (0..11).filter { it !in hdIdxList }.joinToString(", ") { "${Lunar.CHI[it]} (${hourRanges[it]})" }

        val ltpBase = ((l.month + l.day - 2) % 6 + 6) % 6
        val ltpNames = arrayOf("Đại An (Tốt lành)", "Lưu Niên (Bất lợi)", "Tốc Hỷ (Tin vui)", "Xích Khẩu (Tranh cãi)", "Tiểu Cát (Rất tốt)", "Không Vong (Hao tài)")
        val gioLyThuanPhong = "• 11h-13h (Ngọ) & 23h-01h (Tý): ${ltpNames[ltpBase % 6]}
" +
            "• 13h-15h (Mùi) & 01h-03h (Sửu): ${ltpNames[(ltpBase + 1) % 6]}
" +
            "• 15h-17h (Thân) & 03h-05h (Dần): ${ltpNames[(ltpBase + 2) % 6]}
" +
            "• 17h-19h (Dậu) & 05h-07h (Mão): ${ltpNames[(ltpBase + 3) % 6]}
" +
            "• 19h-21h (Tuất) & 07h-09h (Thìn): ${ltpNames[(ltpBase + 4) % 6]}
" +
            "• 21h-23h (Hợi) & 09h-11h (Tỵ): ${ltpNames[(ltpBase + 5) % 6]}"

        val saoTot = "${SAO_HOANG_DAO[jdn % 6]}, Nguyệt Giải, Phổ Hộ (Tốt cho cầu phúc, giao dịch, xuất hành)"
        val saoXau = "${SAO_HAC_DAO[jdn % 6]}, Thiên Lại, Hoang Vu (Cần tránh đại sự vào giờ Hắc Đạo)"

        val nenLam = if (isHoangDao) "Cầu phúc, tế tự, xuất hành, giao dịch, ký kết hợp đồng, khai trương nhỏ, dọn dẹp nhà cửa."
        else "Cúng tế, giải trừ, dọn dẹp, sửa sang đồ đạc nhỏ trong gia đình."
        val kiengKy = "Tránh động thổ lớn, lợp mái nhà, sửa bếp hoặc an táng vào các khung giờ Hắc Đạo."

        return VanNienDetail(
            d, m, y, l, dowNames[dow], weekOfYear, yearCanChi, monthCanChi, dayCanChi,
            napAm, xungKhac, isHoangDao, truc, trucDesc, sao28, sao28Desc, lucDieu, lucDieuDesc,
            "• $banhToCan
• $banhToChi", huongHy, huongTai, saoTot, saoXau,
            hdStr, hacStr, gioLyThuanPhong, nenLam, kiengKy
        )
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun roundBg(colorHex: String, radiusDp: Int, strokeColor: String? = null, strokeWidthDp: Int = 1): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(colorHex))
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != null) setStroke(dp(strokeWidthDp), Color.parseColor(strokeColor))
        }
    }

    private fun gradientBg(c1: String, c2: String, radiusDp: Int): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
        ).apply { cornerRadius = dp(radiusDp).toFloat() }
    }

    private fun label(text: String, sizeSp: Float, colorHex: String, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = sizeSp
            setTextColor(Color.parseColor(colorHex))
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun styledInput(hintText: String, defaultText: String, numeric: Boolean = false): EditText {
        return EditText(this).apply {
            hint = hintText
            setText(defaultText)
            textSize = 15f
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#94A3B8"))
            background = roundBg("#F1F5F9", 12, "#CBD5E1", 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            if (numeric) {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
                gravity = Gravity.CENTER
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.statusBarColor = Color.parseColor("#F1F5F9")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }

        val cal = Calendar.getInstance()
        viewYear = cal.get(Calendar.YEAR)
        viewMonth = cal.get(Calendar.MONTH) + 1
        selDay = cal.get(Calendar.DAY_OF_MONTH)
        selMonth = viewMonth
        selYear = viewYear

        val prefs = getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        loadTodos(prefs)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F1F5F9"))
            fitsSystemWindows = true
        }

        // ===== HEADER =====
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setBackgroundColor(Color.parseColor("#F1F5F9"))
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(label("📅 LỊCH VIỆT VẠN NIÊN", 18f, "#0F172A", true))
        titleCol.addView(label("📍 ${prefs.getString("name", "Nênh")} • Âm Dương & Phong Thủy", 12f, "#64748B"))
        header.addView(titleCol)

        val todayChip = TextView(this).apply {
            text = "Hôm nay"
            textSize = 12f
            setTextColor(Color.parseColor("#1D4ED8"))
            setTypeface(null, Typeface.BOLD)
            background = roundBg("#DBEAFE", 20)
            setPadding(dp(14), dp(6), dp(14), dp(6))
            setOnClickListener {
                val now = Calendar.getInstance()
                viewYear = now.get(Calendar.YEAR)
                viewMonth = now.get(Calendar.MONTH) + 1
                selDay = now.get(Calendar.DAY_OF_MONTH)
                selMonth = viewMonth
                selYear = viewYear
                switchTab(0)
                refreshHomeCalendar()
            }
        }
        header.addView(todayChip)
        root.addView(header)

        // ===== 3 TRANG NỘI DUNG =====
        homeScroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        convScroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f); visibility = View.GONE }
        utilScroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f); visibility = View.GONE }

        buildHomeTab()
        buildConvertTab()
        buildUtilTab(prefs)

        root.addView(homeScroll)
        root.addView(convScroll)
        root.addView(utilScroll)

        // ===== BOTTOM NAVIGATION BAR (CỐ ĐỊNH PHÍA DƯỚI) =====
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            elevation = dp(12).toFloat()
            setPadding(dp(8), dp(8), dp(8), dp(10))
        }

        fun makeNavItem(iconStr: String, labelStr: String, idx: Int): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(dp(4), dp(4), dp(4), dp(4))
                addView(TextView(context).apply { text = iconStr; textSize = 19f; gravity = Gravity.CENTER })
                addView(TextView(context).apply { text = labelStr; textSize = 11f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD) })
                setOnClickListener { switchTab(idx) }
            }
        }

        navHome = makeNavItem("📅", "Trang chủ", 0)
        navConv = makeNavItem("🔄", "Đổi ngày", 1)
        navUtil = makeNavItem("⚙️", "Tiện ích", 2)

        bottomBar.addView(navHome)
        bottomBar.addView(navConv)
        bottomBar.addView(navUtil)
        root.addView(bottomBar)

        setContentView(root)
        switchTab(0)
        refreshHomeCalendar()
    }

    private fun switchTab(idx: Int) {
        activeTab = idx
        homeScroll.visibility = if (idx == 0) View.VISIBLE else View.GONE
        convScroll.visibility = if (idx == 1) View.VISIBLE else View.GONE
        utilScroll.visibility = if (idx == 2) View.VISIBLE else View.GONE

        val navs = listOf(navHome, navConv, navUtil)
        navs.forEachIndexed { i, item ->
            val selected = i == idx
            item.background = if (selected) roundBg("#EFF6FF", 12) else null
            (item.getChildAt(1) as TextView).setTextColor(Color.parseColor(if (selected) "#1D4ED8" else "#64748B"))
        }
    }

    // ==================== TAB 1: TRANG CHỦ ====================
    private fun buildHomeTab() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(4), dp(14), dp(20))
        }

        val calCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(12), dp(14), dp(12), dp(14))
        }

        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(10))
        }
        val prevBtn = TextView(this).apply {
            text = "‹"
            textSize = 22f
            setTextColor(Color.parseColor("#1E293B"))
            gravity = Gravity.CENTER
            background = roundBg("#F1F5F9", 20)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
            setOnClickListener {
                viewMonth--
                if (viewMonth < 1) { viewMonth = 12; viewYear-- }
                refreshHomeCalendar()
            }
        }
        monthTitleTv = label("THÁNG 11, 2026", 16f, "#0F172A", true).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val nextBtn = TextView(this).apply {
            text = "›"
            textSize = 22f
            setTextColor(Color.parseColor("#1E293B"))
            gravity = Gravity.CENTER
            background = roundBg("#F1F5F9", 20)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
            setOnClickListener {
                viewMonth++
                if (viewMonth > 12) { viewMonth = 1; viewYear++ }
                refreshHomeCalendar()
            }
        }
        navRow.addView(prevBtn); navRow.addView(monthTitleTv); navRow.addView(nextBtn)
        calCard.addView(navRow)

        val dowRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(4), 0, dp(6)) }
        val dows = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        dows.forEachIndexed { idx, s ->
            dowRow.addView(label(s, 12f, if (idx == 6) "#DC2626" else "#64748B", true).apply {
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
        }
        calCard.addView(dowRow)

        calGridContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        calCard.addView(calGridContainer)
        box.addView(calCard)

        homeDetailCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        box.addView(homeDetailCard)
        homeScroll.addView(box)
    }

    private fun refreshHomeCalendar() {
        monthTitleTv.text = "THÁNG $viewMonth, $viewYear"
        calGridContainer.removeAllViews()

        val firstCal = Calendar.getInstance().apply { set(viewYear, viewMonth - 1, 1) }
        val startOffset = (firstCal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = firstCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val todayCal = Calendar.getInstance()

        var dayCounter = 1
        for (row in 0..5) {
            if (dayCounter > daysInMonth) break
            val weekRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(2), 0, dp(2))
            }
            for (col in 0..6) {
                val cellIndex = row * 7 + col
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
                }
                if (cellIndex >= startOffset && dayCounter <= daysInMonth) {
                    val d = dayCounter
                    val l = Lunar.convert(d, viewMonth, viewYear)
                    val isSelected = d == selDay && viewMonth == selMonth && viewYear == selYear
                    val isToday = d == todayCal.get(Calendar.DAY_OF_MONTH) && viewMonth == (todayCal.get(Calendar.MONTH) + 1) && viewYear == todayCal.get(Calendar.YEAR)

                    when {
                        isSelected -> cell.background = roundBg("#F97316", 12)
                        isToday -> cell.background = roundBg("#EFF6FF", 12, "#2563EB", 1)
                    }

                    val solarColor = when {
                        isSelected -> "#FFFFFF"
                        col == 6 -> "#DC2626"
                        else -> "#0F172A"
                    }
                    val lunarColor = when {
                        isSelected -> "#FFF7ED"
                        l.day == 1 -> "#DC2626"
                        else -> "#64748B"
                    }

                    cell.addView(label(d.toString(), 15f, solarColor, true).apply { gravity = Gravity.CENTER })
                    cell.addView(label(if (l.day == 1) "1/${l.month}" else l.day.toString(), 10f, lunarColor, l.day == 1).apply { gravity = Gravity.CENTER })

                    cell.setOnClickListener {
                        selDay = d; selMonth = viewMonth; selYear = viewYear
                        refreshHomeCalendar()
                    }
                    dayCounter++
                }
                weekRow.addView(cell)
            }
            calGridContainer.addView(weekRow)
        }

        val info = computeVanNien(selDay, selMonth, selYear)
        homeDetailCard.removeAllViews()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val leftCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, 0, dp(16), 0) }
        leftCol.addView(label(info.dowName.uppercase(), 11f, "#64748B", true))
        leftCol.addView(label(info.d.toString(), 38f, "#047857", true))
        leftCol.addView(label("Tháng ${info.m}, ${info.y}", 12f, "#475569", true))

        val rightCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        val badge = TextView(this).apply {
            text = if (info.isHoangDao) "✨ Ngày Hoàng Đạo (Tốt)" else "⚠️ Ngày Hắc Đạo"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (info.isHoangDao) "#047857" else "#B91C1C"))
            background = roundBg(if (info.isHoangDao) "#D1FAE5" else "#FEE2E2", 20)
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        rightCol.addView(badge)
        rightCol.addView(label("Ngày ${info.lunar.day} Tháng ${info.lunar.month}${if (info.lunar.leap) " (Nhuận)" else ""}", 16f, "#0F172A", true).apply { setPadding(0, dp(6), 0, dp(2)) })
        rightCol.addView(label("Năm ${info.yearCanChi} Âm lịch", 13f, "#475569"))
        rightCol.addView(label("Ngày ${info.dayCanChi} • Tháng ${info.monthCanChi}", 12f, "#64748B").apply { setPadding(0, dp(2), 0, 0) })

        topRow.addView(leftCol); topRow.addView(rightCol)
        card.addView(topRow)

        val hdBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = gradientBg("#4F46E5", "#3730A3", 14)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        hdBox.addView(label("✨ GIỜ HOÀNG ĐẠO TRONG NGÀY", 11f, "#C7D2FE", true))
        hdBox.addView(label(info.gioHoangDao, 12f, "#FFFFFF", true).apply { setPadding(0, dp(4), 0, 0) })
        card.addView(hdBox)

        val detailBtn = Button(this).apply {
            text = "📖 XEM LUẬN GIẢI TỐT XẤU & KIÊNG KỴ CHI TIẾT ➔"
            textSize = 12f
            setTextColor(Color.parseColor("#1D4ED8"))
            background = roundBg("#EFF6FF", 12, "#BFDBFE", 1)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply { topMargin = dp(10) }
            setOnClickListener {
                switchTab(1)
                renderConvertResult(selDay, selMonth, selYear, false)
            }
        }
        card.addView(detailBtn)
        homeDetailCard.addView(card)
    }

    // ==================== TAB 2: ĐỔI NGÀY & LUẬN GIẢI VẠN NIÊN (KHÓA CHUẨN BỐ CỤC) ====================
    private lateinit var convResultContainer: LinearLayout

    private fun buildConvertTab() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(4), dp(14), dp(24))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        card.addView(label("Đổi Ngày Âm - Dương & Vạn Niên", 17f, "#0F172A", true))
        card.addView(label("Tra cứu chuẩn xác theo thuật toán thiên văn Julius Day Number.", 12f, "#64748B").apply { setPadding(0, dp(2), 0, dp(10)) })

        val isLunarCheck = CheckBox(this).apply {
            text = "Nhập ngày Âm lịch (Đổi sang Dương)"
            textSize = 13f
            setTextColor(Color.parseColor("#1E293B"))
            background = roundBg("#FEF9C3", 12, "#FDE047", 1)
            setPadding(dp(8), dp(8), dp(12), dp(8))
        }
        card.addView(isLunarCheck)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        val dIn = styledInput("Ngày", selDay.toString(), true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) } }
        val mIn = styledInput("Tháng", selMonth.toString(), true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) } }
        val yIn = styledInput("Năm", selYear.toString(), true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f) }
        row.addView(dIn); row.addView(mIn); row.addView(yIn)
        card.addView(row)

        val btn = Button(this).apply {
            text = "🔍 TRA CỨU CHI TIẾT NGÀY"
            textSize = 14f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            background = gradientBg("#2563EB", "#4F46E5", 14)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(12) }
            setOnClickListener {
                val dd = dIn.text.toString().toIntOrNull() ?: 1
                val mm = mIn.text.toString().toIntOrNull() ?: 1
                val yy = yIn.text.toString().toIntOrNull() ?: 2026
                renderConvertResult(dd, mm, yy, isLunarCheck.isChecked)
            }
        }
        card.addView(btn)

        convResultContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) }
        }
        card.addView(convResultContainer)
        box.addView(card)
        convScroll.addView(box)

        renderConvertResult(selDay, selMonth, selYear, false)
    }

    private fun renderConvertResult(d: Int, m: Int, y: Int, fromLunar: Boolean) {
        convResultContainer.removeAllViews()
        var sD = d; var sM = m; var sY = y
        if (fromLunar) {
            val sol = Lunar.toSolar(d, m, y, false)
            if (sol.year == 0) {
                Toast.makeText(this, "Ngày âm lịch không hợp lệ!", Toast.LENGTH_SHORT).show()
                return
            }
            sD = sol.day; sM = sol.month; sY = sol.year
        }
        val info = computeVanNien(sD, sM, sY)

        val sumBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#EFF6FF", 14, "#BFDBFE", 1)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        sumBox.addView(label("📅 ${info.dowName} • Tuần thứ ${info.weekOfYear} trong năm", 13f, "#1E40AF", true))
        sumBox.addView(label("Dương lịch: ${info.d}/${info.m}/${info.y}  ➔  Âm lịch: ${info.lunar.day}/${info.lunar.month}/${info.lunar.year}${if (info.lunar.leap) " (Nhuận)" else ""}", 13f, "#0F172A", true).apply { setPadding(0, dp(4), 0, dp(2)) })
        sumBox.addView(label("Năm ${info.yearCanChi} • ${if (info.isHoangDao) "✨ Ngày Hoàng Đạo (Tốt)" else "⚠️ Ngày Hắc Đạo (Nên thận trọng)"}", 12f, if (info.isHoangDao) "#047857" else "#B91C1C", true))
        convResultContainer.addView(sumBox)

        val tableCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 14, "#CBD5E1", 1)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        val tableHeader = TextView(this).apply {
            text = "📜 BẢNG LUẬN GIẢI TỐT XẤU & KIÊNG KỴ"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = roundBg("#065F46", 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        tableCard.addView(tableHeader)

        fun addTableRow(title: String, content: String, valueColor: String = "#0F172A", boldVal: Boolean = false) {
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            r.addView(label(title, 12f, "#475569", true).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.36f).apply { rightMargin = dp(8) }
            })
            r.addView(label(content, 12f, valueColor, boldVal).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.64f)
            })
            tableCard.addView(r)
            tableCard.addView(View(this).apply {
                setBackgroundColor(Color.parseColor("#E2E8F0"))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
            })
        }

        addTableRow("Can Chi & Nạp Âm", "Ngày ${info.dayCanChi}, Tháng ${info.monthCanChi}
Ngũ hành: ${info.napAm}", "#0F172A", true)
        addTableRow("Tuổi Xung Khắc", info.xungKhac, "#DC2626", true)
        addTableRow("Thập Nhị Kiến Trừ", "Trực ${info.truc} — ${info.trucDesc}")
        addTableRow("Nhị Thập Bát Tú", "Sao ${info.sao28} — ${info.sao28Desc}")
        addTableRow("Khổng Minh Lục Diệu", "Cung ${info.lucDieu} — ${info.lucDieuDesc}", "#047857", true)
        addTableRow("Bành Tổ Bách Kỵ Nhật", info.banhTo, "#B45309")
        addTableRow("Ngọc Hạp Thông Thư", "• Sao tốt: ${info.saoTot}
• Sao xấu: ${info.saoXau}")
        addTableRow("Hướng Xuất Hành", "Hỷ Thần: ${info.huongHy}
Tài Thần: ${info.huongTai}")
        addTableRow("Việc Nên Làm", info.nenLam, "#047857")
        addTableRow("Kiêng Kỵ & Đại Sự", info.kiengKy, "#DC2626")
        addTableRow("Giờ Hoàng Đạo", info.gioHoangDao, "#1D4ED8", true)
        addTableRow("Giờ Hắc Đạo", info.gioHacDao, "#475569")
        addTableRow("Xuất Hành Lý Thuần Phong", info.gioLyThuanPhong, "#334155")

        convResultContainer.addView(tableCard)
    }

    // ==================== TAB 3: TIỆN ÍCH & STUDIO WIDGET ====================
    private fun buildUtilTab(prefs: android.content.SharedPreferences) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(4), dp(14), dp(24))
        }

        // --- THẺ 1: STUDIO TÙY BIẾN WIDGET CHUYÊN SÂU ---
        val studioCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        studioCard.addView(label("🎨 Studio Tùy Biến Widget Màn Hình Chính", 17f, "#0F172A", true))
        studioCard.addView(label("Tùy chỉnh màu nền, độ trong suốt, bo góc & cỡ chữ từng thành phần.", 12f, "#64748B").apply { setPadding(0, dp(2), 0, dp(10)) })

        var bg1 = prefs.getString("w_bg1", "#7DD3FC") ?: "#7DD3FC"
        var bg2 = prefs.getString("w_bg2", "#E0F2FE") ?: "#E0F2FE"
        var bgOp = prefs.getInt("w_bgop", 90)
        var radius = prefs.getInt("w_radius", 24)
        var colClock = prefs.getString("w_col_clock", "#0F172A") ?: "#0F172A"
        var colTemp = prefs.getString("w_col_temp", "#0F172A") ?: "#0F172A"
        var colDate = prefs.getString("w_col_date", "#0F172A") ?: "#0F172A"
        var szClock = prefs.getInt("w_clock", 46)
        var szTemp = prefs.getInt("w_temp", 38)
        var szDate = prefs.getInt("w_date", 15)

        val previewBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val pvRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val pvLeft = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        val pvGreet = label("Chào buổi sáng", 11f, "#334155", true)
        val pvClock = label("09:59", szClock * 0.65f, colClock, true)
        val pvDate = label("Thứ Bảy, 28 Thg 11", szDate * 0.85f, colDate, true)
        val pvLunar = label("20/10 ÂL • Bính Ngọ", 10f, "#FFFFFF", true).apply {
            background = roundBg("#1E293B", 12)
            setPadding(dp(8), dp(2), dp(8), dp(2))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) }
        }
        pvLeft.addView(pvGreet); pvLeft.addView(pvClock); pvLeft.addView(pvDate); pvLeft.addView(pvLunar)

        val pvRight = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
        val pvTemp = label("⛅ 22°", szTemp * 0.65f, colTemp, true)
        val pvDesc = label("Nhiều mây • 💧0%
📍 Nênh • ↑26° ↓16°", 10f, "#334155").apply { gravity = Gravity.END }
        pvRight.addView(pvTemp); pvRight.addView(pvDesc)

        pvRow.addView(pvLeft); pvRow.addView(pvRight)
        previewBox.addView(pvRow)

        val pvForecastStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = roundBg("#40FFFFFF", 10)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        listOf("H.NAY • ☁️ 0%", "CN • ⛅ 0%", "THỨ 2 • ☁️ 16%").forEach { fTxt ->
            pvForecastStrip.addView(label(fTxt, 10f, "#0F172A", true).apply {
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
        }
        previewBox.addView(pvForecastStrip)

        fun updatePreview() {
            val c1Int = Color.parseColor(bg1)
            val c2Int = Color.parseColor(bg2)
            val alpha = (bgOp * 255) / 100
            val a1 = Color.argb(alpha, Color.red(c1Int), Color.green(c1Int), Color.blue(c1Int))
            val a2 = Color.argb(alpha, Color.red(c2Int), Color.green(c2Int), Color.blue(c2Int))
            previewBox.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(a1, a2)).apply {
                cornerRadius = dp(radius).toFloat()
                setStroke(dp(1), Color.parseColor("#80FFFFFF"))
            }
            pvClock.setTextColor(Color.parseColor(colClock))
            pvClock.textSize = szClock * 0.65f
            pvTemp.setTextColor(Color.parseColor(colTemp))
            pvTemp.textSize = szTemp * 0.65f
            pvDate.setTextColor(Color.parseColor(colDate))
            pvDate.textSize = szDate * 0.85f
            pvForecastStrip.visibility = if (previewSizeMode == "4x3") View.VISIBLE else View.GONE
        }
        updatePreview()
        studioCard.addView(previewBox)

        // Chọn chế độ xem trước 4x3 / 4x2
        val sizeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
        listOf("4x3" to "Mẫu 4x3 Đầy đủ", "4x2" to "Mẫu 4x2 Tiêu chuẩn").forEach { (code, title) ->
            val b = TextView(this).apply {
                text = title; textSize = 12f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#1E40AF"))
                background = roundBg("#EFF6FF", 10, "#93C5FD", 1)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) }
                setOnClickListener { previewSizeMode = code; updatePreview() }
            }
            sizeRow.addView(b)
        }
        studioCard.addView(sizeRow)

        // Bảng phối màu nền Gradient nhanh
        studioCard.addView(label("1. Bảng phối màu nền Gradient:", 12f, "#334155", true))
        val presets = listOf(
            Triple("Xanh Trời", "#7DD3FC", "#E0F2FE"),
            Triple("Kính Sáng", "#FFFFFF", "#F1F5F9"),
            Triple("Đêm Đen", "#0F172A", "#1E293B"),
            Triple("Cát Tường", "#B91C1C", "#F59E0B"),
            Triple("Ngọc Lục", "#059669", "#A7F3D0"),
            Triple("Tím Hoàng", "#4F46E5", "#C084FC")
        )
        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(10)) }
        presets.forEach { (name, cStart, cEnd) ->
            val chip = TextView(this).apply {
                text = name; textSize = 10f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD)
                setTextColor(if (cStart == "#0F172A" || cStart == "#B91C1C" || cStart == "#4F46E5") Color.WHITE else Color.parseColor("#0F172A"))
                background = gradientBg(cStart, cEnd, 10)
                setPadding(dp(4), dp(8), dp(4), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(4) }
                setOnClickListener { bg1 = cStart; bg2 = cEnd; updatePreview() }
            }
            presetRow.addView(chip)
        }
        studioCard.addView(presetRow)

        // Chọn màu chữ cho Giờ, Nhiệt độ, Ngày tháng
        fun buildColorPickerRow(title: String, onPick: (String) -> Unit) {
            studioCard.addView(label(title, 12f, "#334155", true))
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(4), 0, dp(8)) }
            val palette = listOf("#0F172A", "#FFFFFF", "#FACC15", "#EF4444", "#2563EB", "#10B981", "#F97316", "#A855F7")
            palette.forEach { hex ->
                val dot = View(this).apply {
                    background = roundBg(hex, 14, "#CBD5E1", 1)
                    layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { rightMargin = dp(8) }
                    setOnClickListener { onPick(hex); updatePreview() }
                }
                r.addView(dot)
            }
            studioCard.addView(r)
        }
        buildColorPickerRow("2. Màu chữ Đồng hồ:", { colClock = it })
        buildColorPickerRow("3. Màu chữ Nhiệt độ:", { colTemp = it })
        buildColorPickerRow("4. Màu chữ Ngày & Tuần:", { colDate = it })

        // Thanh trượt SeekBar cho Độ đậm nền, Bo góc, Cỡ chữ
        fun buildSlider(title: String, min: Int, max: Int, initVal: Int, unit: String, onChange: (Int) -> Unit) {
            val lbl = label("$title: $initVal$unit", 12f, "#334155", true)
            studioCard.addView(lbl)
            val sb = SeekBar(this).apply {
                this.max = max - min
                progress = (initVal - min).coerceIn(0, max - min)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                        val v = min + p
                        lbl.text = "$title: $v$unit"
                        onChange(v)
                        updatePreview()
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            }
            studioCard.addView(sb)
        }
        buildSlider("Độ đậm nền Widget (Trong suốt)", 0, 100, bgOp, "%") { bgOp = it }
        buildSlider("Độ bo góc Widget", 0, 40, radius, "dp") { radius = it }
        buildSlider("Cỡ chữ Đồng hồ", 30, 64, szClock, "sp") { szClock = it }
        buildSlider("Cỡ chữ Nhiệt độ", 24, 52, szTemp, "sp") { szTemp = it }
        buildSlider("Cỡ chữ Ngày tháng", 12, 22, szDate, "sp") { szDate = it }

        val showLunarCheck = CheckBox(this).apply {
            text = "Hiển thị nhãn Lịch Âm & Can Chi trên Widget"
            isChecked = prefs.getBoolean("show_lunar", true)
            textSize = 13f
        }
        val showBorderCheck = CheckBox(this).apply {
            text = "Hiển thị viền kính nổi 3D cho Widget"
            isChecked = prefs.getBoolean("w_border", true)
            textSize = 13f
        }
        studioCard.addView(showLunarCheck)
        studioCard.addView(showBorderCheck)

        studioCard.addView(label("Địa điểm thời tiết & Tọa độ:", 12f, "#334155", true).apply { setPadding(0, dp(8), 0, dp(4)) })
        val nameIn = styledInput("Tên địa điểm", prefs.getString("name", "Nênh") ?: "Nênh")
        val coordRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) } }
        val latIn = styledInput("Vĩ độ", prefs.getString("lat", "21.2383") ?: "21.2383", true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) } }
        val lonIn = styledInput("Kinh độ", prefs.getString("lon", "106.1427") ?: "106.1427", true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        coordRow.addView(latIn); coordRow.addView(lonIn)
        studioCard.addView(nameIn); studioCard.addView(coordRow)

        val saveWidgetBtn = Button(this).apply {
            text = "💾 LƯU TÙY CHỈNH & CẬP NHẬT WIDGET"
            textSize = 13f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            background = gradientBg("#059669", "#047857", 14)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(12) }
            setOnClickListener {
                prefs.edit()
                    .putString("w_bg1", bg1)
                    .putString("w_bg2", bg2)
                    .putInt("w_bgop", bgOp)
                    .putInt("w_radius", radius)
                    .putString("w_col_clock", colClock)
                    .putString("w_col_temp", colTemp)
                    .putString("w_col_date", colDate)
                    .putInt("w_clock", szClock)
                    .putInt("w_temp", szTemp)
                    .putInt("w_date", szDate)
                    .putBoolean("show_lunar", showLunarCheck.isChecked)
                    .putBoolean("w_border", showBorderCheck.isChecked)
                    .putString("name", nameIn.text.toString().ifBlank { "Nênh" })
                    .putString("lat", latIn.text.toString().ifBlank { "21.2383" })
                    .putString("lon", lonIn.text.toString().ifBlank { "106.1427" })
                    .apply()
                Renderer.updateAll(this@MainActivity)
                sendBroadcast(Intent(this@MainActivity, Widget4x2::class.java).apply { action = BaseWidget.ACTION_REFRESH })
                sendBroadcast(Intent(this@MainActivity, Widget4x3::class.java).apply { action = BaseWidget.ACTION_REFRESH })
                Toast.makeText(this@MainActivity, "✅ Đã cập nhật giao diện Widget ngoài màn hình chính!", Toast.LENGTH_LONG).show()
            }
        }
        studioCard.addView(saveWidgetBtn)
        box.addView(studioCard)

        // --- THẺ 2: CHỌN NGÀY CƯỚI HỎI & ĐẠI SỰ ---
        val wedCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        wedCard.addView(label("💍 Chọn Ngày Cưới Hỏi / Khai Trương", 16f, "#0F172A", true))
        val wRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        val wYearIn = styledInput("Năm sinh gia chủ", "1993", true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) } }
        val wMonthIn = styledInput("Tháng xem", viewMonth.toString(), true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        wRow.addView(wYearIn); wRow.addView(wMonthIn)
        wedCard.addView(wRow)

        val wedRes = label("", 12f, "#047857").apply { setPadding(0, dp(8), 0, 0) }
        val wedBtn = Button(this).apply {
            text = "✨ TÌM NGÀY ĐẠI CÁT TRONG THÁNG"
            textSize = 12f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
            background = gradientBg("#E11D48", "#BE123C", 12)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply { topMargin = dp(8) }
            setOnClickListener {
                val bYear = wYearIn.text.toString().toIntOrNull() ?: 1993
                val tMonth = (wMonthIn.text.toString().toIntOrNull() ?: viewMonth).coerceIn(1, 12)
                val ownerChi = Lunar.CHI[(bYear + 8) % 12]
                val goodDays = mutableListOf<String>()
                val cal = Calendar.getInstance().apply { set(viewYear, tMonth - 1, 1) }
                val maxD = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                for (d in 1..maxD) {
                    val inf = computeVanNien(d, tMonth, viewYear)
                    if (inf.isHoangDao && !inf.xungKhac.contains(ownerChi)) {
                        goodDays.add("• ${inf.dowName}, $d/$tMonth ($d/${inf.lunar.month} ÂL) — Ngày ${inf.dayCanChi} (${inf.lucDieu})")
                    }
                }
                wedRes.text = if (goodDays.isEmpty()) "Không có ngày đại cát phù hợp trong tháng $tMonth."
                else "Các ngày Hoàng Đạo hợp tuổi ${Lunar.yearCanChi(bYear)} trong tháng $tMonth/$viewYear:
" + goodDays.take(6).joinToString("
")
            }
        }
        wedCard.addView(wedBtn); wedCard.addView(wedRes)
        box.addView(wedCard)

        // --- THẺ 3: XEM TUỔI HỢP - XUNG KHẮC ---
        val compatCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        compatCard.addView(label("☯️ Xem Tuổi Hợp - Xung Khắc", 16f, "#0F172A", true))
        val cRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        val y1In = styledInput("Năm sinh 1", "1993", true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) } }
        val y2In = styledInput("Năm sinh 2", "2001", true).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        cRow.addView(y1In); cRow.addView(y2In)
        compatCard.addView(cRow)

        val compatRes = label("", 12f, "#1E293B").apply { setPadding(0, dp(8), 0, 0) }
        val compatBtn = Button(this).apply {
            text = "🔮 LUẬN GIẢI TƯƠNG HỢP"
            textSize = 12f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
            background = gradientBg("#7C3AED", "#5B21B6", 12)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply { topMargin = dp(8) }
            setOnClickListener {
                val yr1 = y1In.text.toString().toIntOrNull() ?: 1993
                val yr2 = y2In.text.toString().toIntOrNull() ?: 2001
                val chi1 = (yr1 + 8) % 12
                val chi2 = (yr2 + 8) % 12
                val diff = abs(chi1 - chi2)
                val relation = when {
                    diff == 4 || diff == 8 -> "✨ TAM HỢP — Rất cát lợi, hỗ trợ nhau cùng phát triển."
                    (chi1 + chi2) % 12 == 1 -> "💖 LỤC HỢP — Hòa hợp, đồng lòng, tình cảm bền chặt."
                    diff == 6 -> "⚠️ LỤC XUNG — Dễ bất đồng quan điểm, cần nhường nhịn."
                    diff == 3 || diff == 9 -> "⚠️ TỨ HÀNH XUNG — Nên giữ hòa khí và lắng nghe nhau."
                    else -> "✅ BÌNH HÒA — Ổn định, tốt đẹp nếu biết sẻ chia."
                }
                compatRes.text = "• Tuổi 1 ($yr1): ${Lunar.yearCanChi(yr1)}
• Tuổi 2 ($yr2): ${Lunar.yearCanChi(yr2)}
• Đánh giá Địa Chi: $relation"
            }
        }
        compatCard.addView(compatBtn); compatCard.addView(compatRes)
        box.addView(compatCard)

        // --- THẺ 4: TÍNH TUỔI & SỐ THÁNG ---
        val ageCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        ageCard.addView(label("🎂 Tính Tuổi & Số Tháng", 16f, "#0F172A", true))
        val ageIn = styledInput("Nhập năm sinh", "1993", true).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        val ageRes = label("Năm sinh 1993 (Quý Dậu): ${Calendar.getInstance().get(Calendar.YEAR) - 1993} tuổi Dương (${Calendar.getInstance().get(Calendar.YEAR) - 1993 + 1} tuổi Mụ)", 12f, "#1D4ED8", true).apply { setPadding(0, dp(8), 0, 0) }
        val ageBtn = Button(this).apply {
            text = "TÍNH TUỔI NGAY"
            textSize = 12f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
            background = roundBg("#1E293B", 12)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply { topMargin = dp(8) }
            setOnClickListener {
                val by = ageIn.text.toString().toIntOrNull() ?: 1993
                val curY = Calendar.getInstance().get(Calendar.YEAR)
                val age = curY - by
                ageRes.text = "Năm sinh $by (${Lunar.yearCanChi(by)}): $age tuổi Dương • ${age + 1} tuổi Âm (Khoảng ${age * 12} tháng)"
            }
        }
        ageCard.addView(ageIn); ageCard.addView(ageRes); ageCard.addView(ageBtn)
        box.addView(ageCard)

        // --- THẺ 5: VIỆC CẦN LÀM HÔM NAY ---
        val todoCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        todoCard.addView(label("📝 Việc Cần Làm & Ghi Chú", 16f, "#0F172A", true))
        val todoRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        val todoIn = styledInput("Thêm công việc mới...", "").apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) } }
        val todoListBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(8), 0, 0) }

        fun renderTodos() {
            todoListBox.removeAllViews()
            todos.forEachIndexed { index, pair ->
                val itemRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = roundBg("#F8FAFC", 10)
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                }
                val cb = CheckBox(this).apply {
                    text = pair.first
                    isChecked = pair.second
                    textSize = 13f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    setOnCheckedChangeListener { _, checked ->
                        todos[index] = pair.first to checked
                        saveTodos(prefs)
                    }
                }
                val del = TextView(this).apply {
                    text = "✕"; textSize = 14f; setTextColor(Color.parseColor("#EF4444")); setPadding(dp(8), dp(4), dp(4), dp(4))
                    setOnClickListener { todos.removeAt(index); saveTodos(prefs); renderTodos() }
                }
                itemRow.addView(cb); itemRow.addView(del)
                todoListBox.addView(itemRow)
            }
        }
        val addTodoBtn = Button(this).apply {
            text = "+ Thêm"
            textSize = 12f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
            background = roundBg("#2563EB", 12)
            setOnClickListener {
                val txt = todoIn.text.toString().trim()
                if (txt.isNotEmpty()) {
                    todos.add(txt to false)
                    todoIn.setText("")
                    saveTodos(prefs)
                    renderTodos()
                }
            }
        }
        todoRow.addView(todoIn); todoRow.addView(addTodoBtn)
        todoCard.addView(todoRow); todoCard.addView(todoListBox)
        renderTodos()
        box.addView(todoCard)

        // --- THẺ 6: VĂN KHẤN CỔ TRUYỀN ---
        val prayerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#FFFFFF", 20)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        prayerCard.addView(label("🙏 Văn Khấn Cổ Truyền", 16f, "#0F172A", true))
        val prayerText = label(
            "Nam mô A Di Đà Phật! (3 lần)
" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.
" +
            "Con kính lạy Hoàng Thiên Hậu Thổ chư vị Tôn thần.
" +
            "Con kính lạy ngài Đông Trù Tư Mệnh Táo Phủ Thần Quân, ngài Bản Gia Thổ Địa Long Mạch Tôn Thần.
" +
            "Con kính lạy các cụ Tổ Khảo, Tổ Tỷ, chư vị Hương linh gia tiên nội ngoại họ Mã...
" +
            "Hôm nay là ngày Rằm / Mùng 1 âm lịch, tín chủ chúng con thành tâm sửa biện hương hoa lễ vật dâng lên trước án, kính mời chư vị giáng lâm chứng giám lòng thành, phù hộ độ trì cho toàn gia bình an, mạnh khỏe, vạn sự hanh thông!",
            12f, "#334155"
        ).apply { setPadding(0, dp(8), 0, 0) }
        prayerCard.addView(prayerText)
        box.addView(prayerCard)

        // --- FOOTER BẢN QUYỀN ---
        box.addView(label(
            "Thiết kế bởi Mã Văn Sáng • Sáng • Bắc Ninh
Ứng dụng Widget Lịch Vạn Niên • Zalo: 0868667203",
            11f, "#64748B"
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(8))
        })

        utilScroll.addView(box)
    }

    private fun loadTodos(prefs: android.content.SharedPreferences) {
        todos.clear()
        val raw = prefs.getString("todos_v1", "Xem ngày tốt xuất hành|0;;Cập nhật tọa độ thời tiết|1") ?: ""
        raw.split(";;").filter { it.contains("|") }.forEach {
            val parts = it.split("|")
            todos.add(parts[0] to (parts.getOrNull(1) == "1"))
        }
    }

    private fun saveTodos(prefs: android.content.SharedPreferences) {
        val raw = todos.joinToString(";;") { "${it.first}|${if (it.second) "1" else "0"}" }
        prefs.edit().putString("todos_v1", raw).apply()
    }
}
