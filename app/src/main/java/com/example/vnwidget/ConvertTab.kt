package com.example.vnwidget

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import java.time.LocalDate
import java.time.temporal.IsoFields

class ConvertTab(private val ui: Ui) {
    private val scroll = ScrollView(ui.ctx)
    private val cb = CheckBox(ui.ctx)
    private val today = LocalDate.now()
    private val eD = ui.input(today.dayOfMonth.toString())
    private val eM = ui.input(today.monthValue.toString())
    private val eY = ui.input(today.year.toString())
    private val out = ui.col()

    init {
        val root = ui.col()
        root.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14))
        val card = ui.card(root)
        card.addView(ui.tv("Đổi Ngày Âm - Dương & Vạn Niên", 16f, Pal.DARK, true))
        card.addView(ui.tv("Tra cứu theo thuật toán thiên văn Hồ Ngọc Đức (múi giờ UTC+7).", 11f, Pal.SUB))

        cb.text = "Nhập ngày Âm lịch (đổi sang Dương)"
        cb.setTextColor(Pal.AMBER)
        cb.background = ui.rect(Pal.AMBER_L, 12, Color.parseColor("#FDE68A"), 1)
        cb.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8))
        ui.put(card, cb, 10)

        ui.threeInputs(card, eD, eM, eY)
        ui.put(card, ui.btn("🔍 TRA CỨU CHI TIẾT NGÀY", Pal.INDIGO) { run() }, 10)
        ui.put(card, out, 10)
        scroll.addView(root)
        run()
    }

    fun view(): View = scroll

    fun lookupSolar(date: LocalDate) {
        cb.isChecked = false
        eD.setText(date.dayOfMonth.toString())
        eM.setText(date.monthValue.toString())
        eY.setText(date.year.toString())
        run()
        scroll.scrollTo(0, 0)
    }

    private fun fromSolar(d: Int, m: Int, y: Int): LocalDate? {
        return try { LocalDate.of(y, m, d) } catch (e: Exception) { null }
    }

    private fun fromLunar(d: Int, m: Int, y: Int): LocalDate? {
        val r = Lunar.lunarToSolar(d, m, y, false) ?: return null
        val solar = try { LocalDate.of(r[2], r[1], r[0]) } catch (e: Exception) { return null }
        val chk = Lunar.convert(solar.dayOfMonth, solar.monthValue, solar.year)
        if (chk.day != d || chk.month != m) return null
        return solar
    }

    private fun run() {
        val d = eD.text.toString().toIntOrNull()
        val m = eM.text.toString().toIntOrNull()
        val y = eY.text.toString().toIntOrNull()
        if (d == null || m == null || y == null || y < 1900 || y > 2100) {
            ui.toast("Vui lòng nhập ngày hợp lệ (năm từ 1900 đến 2100)")
            return
        }
        val solar = if (cb.isChecked) fromLunar(d, m, y) else fromSolar(d, m, y)
        if (solar == null) {
            ui.toast(if (cb.isChecked) "Ngày âm lịch không hợp lệ!" else "Ngày dương lịch không hợp lệ!")
            return
        }
        show(solar)
    }

    private fun line(label: String, value: CharSequence, color: Int, shaded: Boolean): LinearLayout {
        val r = ui.row()
        if (shaded) r.setBackgroundColor(Pal.FIELD)
        r.setPadding(ui.dp(10), ui.dp(9), ui.dp(10), ui.dp(9))
        r.addView(ui.tv(label, 12f, Pal.SUB, true), ui.params(0, ui.WRAP, 1f, 0, 0, 0, 8))
        r.addView(ui.tv(value, 12f, color, true), ui.params(0, ui.WRAP, 2f))
        return r
    }

    private fun show(s: LocalDate) {
        val info = Lunar.analyze(s.dayOfMonth, s.monthValue, s.year)
        val lunar = info.lunar
        val wk = s.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        val nguyetKy = listOf(5, 14, 23).contains(lunar.day)
        val tamNuong = listOf(3, 7, 13, 18, 22, 27).contains(lunar.day)
        val kyText = when {
            nguyetKy -> "⚠️ Phạm ngày Nguyệt Kỵ (mùng 5, 14, 23): nên tránh xuất hành, khai trương, xây nhà."
            tamNuong -> "⚠️ Phạm ngày Tam Nương (3, 7, 13, 18, 22, 27): nên tránh cưới hỏi, động thổ, khởi sự lớn."
            else -> "Không phạm ngày Nguyệt Kỵ hay Tam Nương."
        }
        val hdColor = if (info.isHd) Pal.GREEN else Pal.RED
        val lucGood = info.lucDieu == "Đại An" || info.lucDieu == "Tốc Hỷ" || info.lucDieu == "Tiểu Cát"
        val nen = if (info.isHd) "Cầu phúc, cưới hỏi, giao dịch, ký kết nhỏ, dọn dẹp nhà cửa, gặp gỡ quý nhân."
        else "Nên làm việc thường ngày, học tập, dọn dẹp; hạn chế việc lớn."
        val ky = if (info.isHd) "Tránh động thổ lớn, lợp mái nhà, sửa bếp hoặc an táng vào các khung giờ Hắc đạo."
        else "Tránh cưới hỏi, khai trương, động thổ, ký kết lớn; nếu cần hãy chọn giờ Hoàng đạo."

        out.removeAllViews()
        val top = ui.col()
        top.background = ui.rect(Pal.INDIGO_L, 16, Color.parseColor("#C7D2FE"), 1)
        top.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10))
        top.addView(ui.tv("📅 ${HomeTab.DOW[s.dayOfWeek.value - 1]} • Tuần thứ $wk trong năm", 12f, Color.parseColor("#3730A3"), true))
        top.addView(ui.tv("Dương lịch: ${s.dayOfMonth}/${s.monthValue}/${s.year}  ➔  Âm lịch: ${lunar.day}/${lunar.month}/${lunar.year}${if (lunar.leap) " (Nhuận)" else ""}",
            12f, Pal.DARK, true), ui.params(ui.MATCH, ui.WRAP, 0f, 4))
        top.addView(ui.tv("Năm ${info.canChiYear} • " + if (info.isHd) "✨ Ngày Hoàng Đạo (Tốt)" else "⚠️ Ngày Hắc Đạo (nên thận trọng)",
            12f, hdColor, true), ui.params(ui.MATCH, ui.WRAP, 0f, 4))
        out.addView(top, ui.params(ui.MATCH, ui.WRAP))

        val table = ui.col()
        table.background = ui.rect(Color.WHITE, 16, Pal.LINE, 1)
        val bar = ui.tv("📜 BẢNG LUẬN GIẢI TỐT XẤU & KIÊNG KỴ", 12f, Color.WHITE, true, true)
        bar.setBackgroundColor(Color.parseColor("#065F46"))
        bar.setPadding(ui.dp(8), ui.dp(10), ui.dp(8), ui.dp(10))
        table.addView(bar, ui.params(ui.MATCH, ui.WRAP))
        val rows = listOf(
            Triple("Can Chi & Nạp Âm", "Ngày ${info.canChiDay}, Tháng ${info.canChiMonth}\nNgũ hành: ${info.napAm}", Pal.DARK),
            Triple("Tuổi Xung Khắc", info.xung, Pal.RED),
            Triple("Các Ngày Kỵ", kyText, Pal.DARK),
            Triple("Thập Nhị Kiến Trừ", info.truc, Pal.DARK),
            Triple("Nhị Thập Bát Tú", "Sao ${info.sao}", Pal.DARK),
            Triple("Khổng Minh Lục Diệu", "Cung ${info.lucDieu}", if (lucGood) Pal.GREEN else Pal.RED),
            Triple("Hướng Xuất Hành", "Hỷ Thần: ${info.hy}\nTài Thần: ${info.tai}", Pal.DARK),
            Triple("Việc Nên Làm", nen, Pal.GREEN),
            Triple("Kiêng Kỵ & Đại Sự", ky, Pal.RED),
            Triple("Giờ Hoàng Đạo", info.gioHd, Color.parseColor("#1D4ED8")),
            Triple("Giờ Hắc Đạo", info.gioHac, Pal.SUB)
        )
        for ((i, r) in rows.withIndex()) {
            table.addView(line(r.first, r.second, r.third, i % 2 == 0), ui.params(ui.MATCH, ui.WRAP))
        }
        out.addView(table, ui.params(ui.MATCH, ui.WRAP, 0f, 10))
        out.addView(ui.tv("Lưu ý: phần Việc nên làm / Kiêng kỵ là gợi ý chung theo Hoàng đạo – Hắc đạo, mang tính tham khảo.",
            10f, Pal.SUB), ui.params(ui.MATCH, ui.WRAP, 0f, 8))
    }
}
