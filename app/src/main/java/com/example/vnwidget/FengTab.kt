package com.example.vnwidget

import android.Manifest
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Tab Phong thủy: chọn ngày theo mục đích, gia chủ, hợp tuổi, tiết khí, ngày giỗ, nhắc lịch, văn khấn. */
class FengTab(
    private val ui: Ui,
    private val monthProvider: () -> YearMonth,
    private val askPerms: (Array<String>, () -> Unit) -> Unit,
    private val onApplyElement: (String) -> Unit
) {
    private val ctx = ui.ctx
    private val prefs = ctx.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
    private val scroll = ScrollView(ctx)

    private class Purpose(val name: String, val good: List<String>, val bad: List<String>)

    private val purposes = listOf(
        Purpose("💍 Cưới hỏi", listOf("Mãn", "Bình", "Định", "Thành", "Khai"), listOf("Phá", "Nguy", "Bế", "Kiến", "Thu")),
        Purpose("🏪 Khai trương / mở hàng", listOf("Kiến", "Mãn", "Bình", "Thành", "Khai"), listOf("Phá", "Nguy", "Bế")),
        Purpose("🏗️ Động thổ / xây nhà", listOf("Mãn", "Định", "Thành", "Khai"), listOf("Phá", "Nguy", "Bế", "Thu")),
        Purpose("🏠 Nhập trạch (về nhà mới)", listOf("Mãn", "Định", "Thành", "Khai"), listOf("Phá", "Nguy", "Bế")),
        Purpose("✍️ Ký hợp đồng / giao dịch", listOf("Định", "Chấp", "Thành", "Thu", "Khai", "Mãn"), listOf("Phá", "Nguy", "Bế")),
        Purpose("👶 Sinh con (chọn ngày mổ, đặt tên)", listOf("Mãn", "Bình", "Định", "Thành", "Khai"), listOf("Phá", "Nguy", "Bế")),
        Purpose("🚗 Xuất hành / đi xa", listOf("Kiến", "Định", "Thành", "Khai", "Mãn"), listOf("Phá", "Nguy", "Bế"))
    )

    private val termAdvice = listOf(
        "Ngày đêm bằng nhau, khí hậu ôn hòa; thích hợp gieo trồng, cân bằng nghỉ ngơi và làm việc.",
        "Trời trong, tiết tảo mộ thăm viếng tổ tiên; giữ ấm khi thời tiết thất thường.",
        "Mưa nhiều nuôi ngũ cốc; đề phòng ẩm thấp, giữ nhà khô thoáng.",
        "Bắt đầu mùa hè; ăn uống thanh nhẹ, ngủ đủ giấc, tránh nắng gắt.",
        "Lúa chắc hạt, nóng ẩm tăng; uống đủ nước, hạn chế đồ cay nóng.",
        "Mùa gặt, gieo cấy bận rộn; chú ý sức khỏe khi làm việc ngoài trời.",
        "Ngày dài nhất năm, nắng nóng đỉnh điểm; tránh nắng giữa trưa, bù nước.",
        "Nóng oi bắt đầu; ăn nhiều rau củ, giữ cơ thể mát.",
        "Thời điểm nóng nhất năm; hạn chế vận động nặng lúc nắng gắt, đề phòng say nắng.",
        "Bắt đầu mùa thu, thời tiết dịu dần nhưng còn nóng; giữ sức khỏe lúc giao mùa.",
        "Nắng nóng giảm dần; ngủ sớm, ăn uống điều độ.",
        "Sương trắng xuất hiện, sáng tối se lạnh; mang áo mỏng khi ra ngoài.",
        "Ngày đêm bằng nhau; thời điểm tốt để cân bằng sức khỏe và thu hoạch.",
        "Sương lạnh, hanh khô; giữ ấm, uống đủ nước, dưỡng ẩm da.",
        "Sương muối, trời lạnh dần; phòng cảm cúm, giữ ấm chân tay.",
        "Bắt đầu mùa đông; ăn uống bồi bổ, giữ ấm cổ và ngực.",
        "Rét hơn, ít mưa; mặc đủ ấm, ngủ sớm.",
        "Rét đậm; tránh ra ngoài đột ngột từ nơi ấm, bảo vệ người già và trẻ nhỏ.",
        "Đêm dài nhất năm; sum họp gia đình, ăn ấm, nghỉ ngơi đầy đủ.",
        "Bắt đầu rét đậm; giữ ấm kỹ, chuẩn bị đón Tết.",
        "Rét nhất năm; phòng bệnh hô hấp, dọn dẹp nhà cửa cuối năm.",
        "Bắt đầu mùa xuân, khí ấm dần; thích hợp khởi sự việc mới, vẫn nên giữ ấm.",
        "Mưa xuân bắt đầu; chú ý ẩm thấp, chăm sóc cây cối, vườn tược.",
        "Sâu bọ thức giấc, mưa dông; đề phòng dịch bệnh giao mùa, vệ sinh nhà cửa."
    )

    private val prayers = listOf(
        "Nam mô A Di Đà Phật! (3 lần)\nCon lạy chín phương Trời, mười phương Chư Phật.\nCon kính lạy Hoàng thiên, Hậu thổ chư vị Tôn thần.\nHôm nay là ngày Rằm / Mùng Một, tín chủ con thành tâm sửa biện hương hoa lễ vật dâng lên trước án, cầu xin phù hộ độ trì cho toàn gia bình an, vạn sự hanh thông.",
        "Nam mô A Di Đà Phật! (3 lần)\nCon kính lạy Hoàng Thiên Hậu Thổ chư vị Tôn thần.\nCon kính lạy Thần Tài vị tiền.\nTín chủ con thành tâm sửa biện hương hoa lễ vật kính mời ngài Thần Tài giáng lâm trước án, phù trì gia đạo hưng long, lộc tài vượng tiến.",
        "Nam mô A Di Đà Phật! (3 lần)\nCon kính lạy Quan Đương niên hành khiển, ngài Bản cảnh Thành hoàng, các ngài Thổ địa, Táo quân, Long mạch Tôn thần.\nNay chọn được ngày lành tháng tốt, tín chủ con thành tâm kính cáo chư vị linh thần cho phép được động thổ khởi công thuận lợi, bình an."
    )


    private var ym: YearMonth = monthProvider()
    private lateinit var monthLabel: TextView
    private val dayList = ui.col()
    private val genOut = ui.tv("", 12f, Pal.DARK)
    private val evList = ui.col()
    private val termOut = ui.tv("", 12f, Pal.DARK)
    private val termAll = ui.col()

    init {
        val root = ui.col()
        root.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14))
        buildPick(root)
        buildOwner(root)
        buildCompat(root)
        buildTerms(root)
        buildEvents(root)
        buildReminder(root)
        buildPrayer(root)
        scroll.addView(root)
    }

    fun view(): View = scroll

    /** Gọi khi người dùng chuyển sang tab: đồng bộ tháng đang xem ở Trang chủ. */
    fun onShow() {
        ym = monthProvider()
        monthLabel.text = "Tháng ${ym.monthValue}/${ym.year}"
        renderEvents()
    }

    private fun box(text: CharSequence): TextView {
        val t = ui.tv(text, 12f, Pal.DARK)
        t.background = ui.rect(Pal.FIELD, 12, Pal.BORDER, 1)
        t.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
        return t
    }

    private fun spinnerOf(options: List<String>): Spinner {
        val sp = Spinner(ctx)
        sp.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, options)
        return sp
    }

    // ======================================================= CHỌN NGÀY THEO MỤC ĐÍCH
    private fun buildPick(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("📅 Chọn Ngày Theo Mục Đích", 15f, Pal.RED, true))
        c.addView(ui.tv("Lọc ngày Hoàng đạo, hợp Trực, tránh Nguyệt kỵ – Tam nương và ngày xung tuổi.", 11f, Pal.SUB))
        val sp = spinnerOf(purposes.map { it.name })
        ui.put(c, sp, 6)

        val nav = ui.row()
        nav.gravity = Gravity.CENTER_VERTICAL
        monthLabel = ui.tv("Tháng ${ym.monthValue}/${ym.year}", 14f, Pal.DARK, true, true)
        val prev = ui.btn("‹", Pal.INDIGO_L, Pal.INDIGO) {
            ym = ym.minusMonths(1)
            monthLabel.text = "Tháng ${ym.monthValue}/${ym.year}"
        }
        val next = ui.btn("›", Pal.INDIGO_L, Pal.INDIGO) {
            ym = ym.plusMonths(1)
            monthLabel.text = "Tháng ${ym.monthValue}/${ym.year}"
        }
        nav.addView(prev, ui.params(ui.dp(52), ui.WRAP))
        nav.addView(monthLabel, ui.params(0, ui.WRAP, 1f))
        nav.addView(next, ui.params(ui.dp(52), ui.WRAP))
        ui.put(c, nav, 6)

        val born = ui.input("1996")
        val br = ui.row()
        br.gravity = Gravity.CENTER_VERTICAL
        br.addView(ui.tv("Năm sinh của bạn (0 = bỏ lọc tuổi):", 12f, Pal.SUB, true), ui.params(0, ui.WRAP, 1f))
        br.addView(born, ui.params(ui.dp(100), ui.WRAP))
        ui.put(c, br, 6)

        ui.put(c, ui.btn("✨ Lọc ngày đẹp trong tháng", Pal.RED) {
            val p = purposes[sp.selectedItemPosition]
            val by = born.text.toString().toIntOrNull() ?: 0
            val xungChi = if (by > 0) ((by + 8) % 12 + 6) % 12 else -1
            val bad = listOf(5, 14, 23, 3, 7, 13, 18, 22, 27)
            dayList.removeAllViews()
            var count = 0
            val head = if (by > 0) " • tuổi ${Lunar.yearCanChi(by)}" else ""
            dayList.addView(ui.tv("${p.name} • Tháng ${ym.monthValue}/${ym.year}$head", 11f, Pal.SUB, true))
            for (d in 1..ym.lengthOfMonth()) {
                val info = Lunar.analyze(d, ym.monthValue, ym.year)
                val truc = info.truc.removePrefix("Trực ")
                if (info.isHd && p.good.contains(truc) && !p.bad.contains(truc) &&
                    !bad.contains(info.lunar.day) && info.chiD != xungChi) {
                    val t = ui.tv("✅ Dương $d/${ym.monthValue}/${ym.year} (Âm ${info.lunar.day}/${info.lunar.month}) • Ngày ${info.canChiDay} • Trực $truc",
                        12f, Color.parseColor("#881337"), true)
                    t.background = ui.rect(Pal.RED_L, 12, Color.parseColor("#FECDD3"), 1)
                    t.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8))
                    dayList.addView(t, ui.params(ui.MATCH, ui.WRAP, 0f, 6))
                    count++
                }
            }
            if (count == 0) dayList.addView(ui.tv("Không có ngày phù hợp trong tháng này. Hãy thử tháng khác.", 12f, Pal.SUB), ui.params(ui.MATCH, ui.WRAP, 0f, 6))
        }, 8)
        ui.put(c, dayList, 4)
        ui.put(c, ui.tv("Kết quả theo cách tính dân gian, mang tính tham khảo. Việc sinh con cần theo chỉ định của bác sĩ.", 10f, Pal.SUB), 6)
    }

    // ======================================================= GIA CHỦ: CUNG PHI, LÀM NHÀ, MỆNH
    private fun buildOwner(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🏠 Phong Thủy Gia Chủ", 15f, Pal.GREEN, true))
        c.addView(ui.tv("Nhập năm sinh (âm lịch), giới tính và năm dự định làm nhà.", 11f, Pal.SUB))
        val eBirth = ui.input("1990")
        val eBuild = ui.input(LocalDate.now().year.toString())
        val sex = spinnerOf(listOf("Nam", "Nữ"))
        val r = ui.row()
        r.addView(eBirth, ui.params(0, ui.WRAP, 1f, 0, 0, 0, 6))
        r.addView(sex, ui.params(0, ui.WRAP, 1f, 0, 0, 0, 6))
        r.addView(eBuild, ui.params(0, ui.WRAP, 1f))
        ui.put(c, r, 8)
        ui.put(c, ui.tv("Năm sinh  •  Giới tính  •  Năm làm nhà", 10f, Pal.SUB), 2)

        fun inputs(): Triple<Int, Boolean, Int>? {
            val by = eBirth.text.toString().toIntOrNull()
            val yb = eBuild.text.toString().toIntOrNull()
            if (by == null || by < 1900 || by > 2100 || yb == null || yb < by || yb > 2100) {
                ui.toast("Vui lòng nhập năm sinh và năm làm nhà hợp lệ")
                return null
            }
            return Triple(by, sex.selectedItemPosition == 0, yb)
        }

        ui.put(c, ui.btn("🧭 Cung phi & hướng nhà (Bát Trạch)", Pal.GREEN) {
            val v = inputs()
            if (v != null) {
                val k = Feng.cungPhi(v.first, v.second)
                val h = Feng.huong(k)
                genOut.text = "Cung phi: ${Feng.CUNG[k]} (${Feng.nhom(k)}) • Ngũ hành cung: ${Feng.cungHanh(k)}\n\n" +
                    "✅ 4 hướng tốt:\n• Sinh Khí: ${h[0]} (tài lộc, phát đạt)\n• Thiên Y: ${h[1]} (sức khỏe, quý nhân)\n" +
                    "• Diên Niên: ${h[2]} (hòa thuận, bền vững)\n• Phục Vị: ${h[3]} (ổn định, bình an)\n\n" +
                    "⚠️ 4 hướng xấu:\n• Tuyệt Mệnh: ${h[4]}\n• Ngũ Quỷ: ${h[5]}\n• Lục Sát: ${h[6]}\n• Họa Hại: ${h[7]}\n\n" +
                    "💡 Gợi ý: đặt cửa chính, giường, bàn làm việc ở hướng Sinh Khí hoặc Thiên Y; bếp nên đặt ở hướng xấu nhưng quay về hướng tốt.\n" +
                    "Lưu ý: sinh trước Tết Nguyên Đán thì nhập năm trước."
            }
        }, 10)
        ui.put(c, ui.btn("🏗️ Xem tuổi làm nhà (Kim Lâu, Hoàng Ốc, Tam Tai)", Pal.INDIGO) {
            val v = inputs()
            if (v != null) {
                val tm = Feng.tuoiMu(v.first, v.third)
                val kl = Feng.kimLau(tm)
                val ho = Feng.hoangOc(tm)
                val tt = Feng.tamTai(v.first, v.third)
                var bad = 0
                if (kl != null) bad++
                if (!ho.second) bad++
                if (tt > 0) bad++
                genOut.text = "Gia chủ sinh ${v.first} (${Lunar.yearCanChi(v.first)}), làm nhà năm ${v.third}\nTuổi mụ: $tm\n\n" +
                    (if (kl == null) "✅ Kim Lâu: không phạm\n" else "⚠️ Kim Lâu: phạm $kl\n") +
                    (if (ho.second) "✅ Hoàng Ốc: ${ho.first}\n" else "⚠️ Hoàng Ốc: ${ho.first}\n") +
                    (if (tt == 0) "✅ Tam Tai: không phạm\n" else "⚠️ Tam Tai: phạm (năm thứ $tt trong 3 năm)\n") +
                    "\n" + (if (bad == 0) "👍 Năm ${v.third} không phạm điều nào, thuận lợi để làm nhà."
                    else "Phạm $bad/3 điều. Theo dân gian có thể chọn năm khác hoặc nhờ người hợp tuổi đứng tên, chủ trì động thổ.")
            }
        }, 8)
        ui.put(c, ui.btn("🎨 Mệnh & màu hợp (kèm áp màu cho widget)", Pal.AMBER) {
            val v = inputs()
            if (v != null) {
                val info = Lunar.analyze(1, 7, v.first)
                val hanh = Feng.hanhOf(info.napAm)
                val m = Feng.menh(hanh)
                genOut.text = "Sinh ${v.first} (${info.canChiYear}) – Nạp âm: ${info.napAm}\nMệnh: $hanh\n\n" +
                    "🎨 Màu hợp: ${m.mau}\n🌱 Màu tương sinh: ${m.mauSinh}\n🚫 Màu nên tránh: ${m.mauKhac}\n" +
                    "🔢 Số hợp (Hà Đồ): ${m.so}\n🧭 Hướng hợp mệnh: ${m.huong}\n\n" +
                    "Widget đã được phối sẵn màu hợp mệnh $hanh trong Tiện ích. Hãy bấm LƯU để áp dụng."
                onApplyElement(hanh)
            }
        }, 8)
        ui.put(c, genOut, 10)
        genOut.background = ui.rect(Pal.FIELD, 12, Pal.BORDER, 1)
        genOut.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
        ui.put(c, ui.tv("Theo cách tính dân gian, mang tính tham khảo.", 10f, Pal.SUB), 6)
    }

    // ======================================================= HỢP TUỔI
    private fun buildCompat(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("☯️ Xem Tuổi Tương Hợp & Xung Khắc", 15f, Pal.DARK, true))
        val a = ui.input("1993")
        val b = ui.input("1996")
        val r = ui.row()
        r.addView(a, ui.params(0, ui.WRAP, 1f, 0, 0, 0, 8))
        r.addView(b, ui.params(0, ui.WRAP, 1f))
        ui.put(c, r, 8)
        val res = box("")
        val calc = {
            val y1 = a.text.toString().toIntOrNull() ?: 1993
            val y2 = b.text.toString().toIntOrNull() ?: 1996
            val diff = Math.abs(((y1 + 8) % 12) - ((y2 + 8) % 12))
            val rel = when (diff) {
                4, 8 -> "🌟 Tam Hợp (90/100 điểm)"
                6 -> "⚠️ Lục Xung (45/100 điểm)"
                else -> "⚖️ Bình Hòa (75/100 điểm)"
            }
            res.text = "👨 $y1 (${Lunar.yearCanChi(y1)}) & 👩 $y2 (${Lunar.yearCanChi(y2)})\n$rel"
        }
        ui.put(c, ui.btn("☯️ Phân Tích Độ Hợp Khắc", Pal.DARK) { calc() }, 8)
        ui.put(c, res, 8)
        calc()
    }

    // ======================================================= 24 TIẾT KHÍ
    private fun termsAround(): List<Pair<Int, LocalDate>> {
        val y = LocalDate.now().year
        val out = ArrayList<Pair<Int, LocalDate>>()
        for (yy in (y - 1)..(y + 1)) {
            for (t in Lunar.solarTerms(yy)) out.add(Pair(t[0], LocalDate.of(t[3], t[2], t[1])))
        }
        out.sortBy { it.second.toEpochDay() }
        return out
    }

    private fun buildTerms(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🌾 24 Tiết Khí & Lời Khuyên Theo Mùa", 15f, Pal.GREEN, true))
        val today = LocalDate.now()
        val list = termsAround()
        var cur: Pair<Int, LocalDate>? = null
        var nxt: Pair<Int, LocalDate>? = null
        for (t in list) {
            if (!t.second.isAfter(today)) cur = t
            else if (nxt == null) nxt = t
        }
        val sb = StringBuilder()
        if (cur != null) {
            sb.append("🌱 Đang trong tiết: ${Lunar.TERM_NAMES[cur.first]} (từ ${cur.second.dayOfMonth}/${cur.second.monthValue}/${cur.second.year})\n")
            sb.append(termAdvice[cur.first]).append("\n\n")
        }
        if (nxt != null) {
            val left = ChronoUnit.DAYS.between(today, nxt.second)
            sb.append("⏭️ Tiết kế tiếp: ${Lunar.TERM_NAMES[nxt.first]} – ${nxt.second.dayOfMonth}/${nxt.second.monthValue}/${nxt.second.year} (còn $left ngày)")
        }
        termOut.text = sb.toString()
        termOut.background = ui.rect(Pal.GREEN_L, 12, Color.parseColor("#A7F3D0"), 1)
        termOut.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
        ui.put(c, termOut, 8)
        ui.put(c, ui.btn("Xem đủ 24 tiết khí trong năm ${today.year}", Pal.INDIGO_L, Pal.INDIGO) {
            termAll.removeAllViews()
            for (t in Lunar.solarTerms(today.year)) {
                val d = LocalDate.of(t[3], t[2], t[1])
                val past = d.isBefore(today)
                val line = ui.tv("${if (past) "✔" else "•"} ${Lunar.TERM_NAMES[t[0]]} – ${t[1]}/${t[2]}", 12f,
                    if (past) Pal.SUB else Pal.DARK, !past)
                termAll.addView(line, ui.params(ui.MATCH, ui.WRAP, 0f, 4))
            }
        }, 8)
        ui.put(c, termAll, 4)
    }

    // ======================================================= NGÀY GIỖ & SỰ KIỆN
    private fun renderEvents() {
        evList.removeAllViews()
        val today = LocalDate.now()
        val list = Events.load(ctx)
        val rows = ArrayList<Pair<Events.Ev, LocalDate?>>()
        for (e in list) rows.add(Pair(e, Events.next(e, today)))
        rows.sortBy { it.second?.toEpochDay() ?: Long.MAX_VALUE }
        if (rows.isEmpty()) evList.addView(ui.tv("Chưa có ngày giỗ hay sự kiện nào. Hãy thêm bên trên.", 12f, Pal.SUB))
        for (row in rows) {
            val e = row.first
            val n = row.second
            val line = ui.row()
            line.gravity = Gravity.CENTER_VERTICAL
            line.background = ui.rect(Pal.FIELD, 12, Pal.BORDER, 1)
            line.setPadding(ui.dp(10), ui.dp(8), ui.dp(6), ui.dp(8))
            val col = ui.col()
            col.addView(ui.tv("🕯️ ${e.name}", 13f, Pal.DARK, true))
            val sub = if (n == null) "Không xác định được ngày" else
                "${if (e.lunar) "${e.d}/${e.m} ÂL" else "${e.d}/${e.m}"} → ${n.dayOfMonth}/${n.monthValue}/${n.year} (còn ${ChronoUnit.DAYS.between(today, n)} ngày)"
            col.addView(ui.tv(sub, 11f, Pal.SUB))
            line.addView(col, ui.params(0, ui.WRAP, 1f))
            val del = ui.tv("🗑️", 18f, Pal.RED)
            del.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4))
            del.setOnClickListener {
                val keep = Events.load(ctx).filter { it.id != e.id }
                Events.save(ctx, keep)
                renderEvents()
            }
            line.addView(del, ui.params(ui.WRAP, ui.WRAP))
            evList.addView(line, ui.params(ui.MATCH, ui.WRAP, 0f, 6))
        }
    }

    private fun buildEvents(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🕯️ Lịch Ngày Giỗ & Sự Kiện Âm Lịch", 15f, Pal.AMBER, true))
        c.addView(ui.tv("Lưu ngày giỗ, sinh nhật, kỷ niệm; app tự tính ngày dương mỗi năm và đếm ngược.", 11f, Pal.SUB))
        val name = ui.input("", false)
        name.hint = "Tên (ví dụ: Giỗ ông nội)"
        ui.put(c, name, 8)
        val eD = ui.input("15")
        val eM = ui.input("3")
        val rr = ui.row()
        rr.addView(eD, ui.params(0, ui.WRAP, 1f, 0, 0, 0, 6))
        rr.addView(eM, ui.params(0, ui.WRAP, 1f))
        ui.put(c, rr, 6)
        ui.put(c, ui.tv("Ngày  •  Tháng", 10f, Pal.SUB), 2)
        val cb = CheckBox(ctx)
        cb.text = "Ngày âm lịch (lặp lại mỗi năm)"
        cb.isChecked = true
        ui.put(c, cb, 4)
        ui.put(c, ui.btn("➕ Thêm sự kiện", Pal.AMBER) {
            val d = eD.text.toString().toIntOrNull()
            val m = eM.text.toString().toIntOrNull()
            val nm = name.text.toString().trim()
            if (nm.isEmpty() || d == null || m == null || d < 1 || d > 31 || m < 1 || m > 12) {
                ui.toast("Vui lòng nhập tên, ngày và tháng hợp lệ")
            } else {
                val list = Events.load(ctx)
                list.add(Events.Ev(System.currentTimeMillis(), nm, d, m, cb.isChecked))
                Events.save(ctx, list)
                name.setText("")
                renderEvents()
                ui.toast("Đã thêm sự kiện")
            }
        }, 8)
        ui.put(c, evList, 10)
        renderEvents()
    }

    // ======================================================= NHẮC HẰNG NGÀY
    private fun buildReminder(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🔔 Nhắc Mùng 1, Rằm, Ngày Lễ & Ngày Giỗ", 15f, Pal.INDIGO, true))
        c.addView(ui.tv("Mỗi sáng app kiểm tra và gửi thông báo khi có Mùng 1, Rằm, ngày lễ hoặc ngày giỗ (hôm nay và ngày mai).", 11f, Pal.SUB))
        val cb = CheckBox(ctx)
        cb.text = "Bật nhắc hằng ngày"
        cb.isChecked = prefs.getBoolean("rem_on", false)
        cb.setOnCheckedChangeListener { _, on ->
            if (on && Build.VERSION.SDK_INT >= 33) {
                askPerms(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) {
                    prefs.edit().putBoolean("rem_on", true).apply()
                    Reminders.schedule(ctx)
                }
            } else {
                prefs.edit().putBoolean("rem_on", on).apply()
                Reminders.schedule(ctx)
            }
        }
        ui.put(c, cb, 8)
        val tv = ui.tv("", 12f, Pal.SUB, true)
        val sb = SeekBar(ctx)
        sb.max = 5
        sb.progress = prefs.getInt("rem_hour", 7).coerceIn(5, 10) - 5
        tv.text = "Giờ nhắc: ${sb.progress + 5}:00"
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, fromUser: Boolean) { tv.text = "Giờ nhắc: ${v + 5}:00" }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {
                prefs.edit().putInt("rem_hour", sb.progress + 5).apply()
                Reminders.schedule(ctx)
            }
        })
        ui.put(c, tv, 6)
        ui.put(c, sb, 0)
        ui.put(c, ui.btn("🔔 Gửi thử thông báo ngay", Pal.INDIGO_L, Pal.INDIGO) {
            if (Build.VERSION.SDK_INT >= 33) {
                askPerms(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) { Reminders.notifyNow(ctx, true) }
            } else {
                Reminders.notifyNow(ctx, true)
            }
        }, 8)
        ui.put(c, ui.tv("Một số máy (Xiaomi, Oppo, Vivo) cần cho phép \"Tự khởi động\" và bỏ tối ưu pin cho app để nhận thông báo đúng giờ.", 10f, Pal.SUB), 6)
    }

    // ======================================================= VĂN KHẤN
    private fun buildPrayer(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("🙏 Văn Khấn Cổ Truyền (Offline)", 15f, Pal.AMBER, true))
        val sp = spinnerOf(listOf("Văn khấn Mùng 1 & Ngày Rằm", "Văn khấn Thần Tài - Thổ Địa", "Văn khấn Động Thổ / Xây Nhà"))
        ui.put(c, sp, 8)
        val txt = ui.tv(prayers[0], 12f, Color.parseColor("#334155"))
        txt.background = ui.rect(Pal.AMBER_L, 12, Color.parseColor("#FDE68A"), 1)
        txt.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
        ui.put(c, txt, 8)
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { txt.text = prayers[pos] }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        ui.put(c, ui.tv("Văn khấn mang tính tham khảo, có thể thay đổi theo phong tục từng gia đình.", 10f, Pal.SUB), 6)
    }
}
