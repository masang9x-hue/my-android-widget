package com.example.vnwidget

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.IsoFields

class HomeTab(private val ui: Ui, private val onDetail: (LocalDate) -> Unit) {
    var ym: YearMonth = YearMonth.now()
        private set
    private var sel: LocalDate = LocalDate.now()
    private val scroll = ScrollView(ui.ctx)
    private val calBox = ui.col()
    private val detailBox = ui.col()
    private val gioBox = ui.col()

    companion object {
        val DOW = arrayOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật")
    }

    init {
        val root = ui.col()
        root.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14))
        root.addView(calBox, ui.params(ui.MATCH, ui.WRAP, 0f, 0, 12))
        root.addView(detailBox, ui.params(ui.MATCH, ui.WRAP, 0f, 0, 12))
        root.addView(gioBox, ui.params(ui.MATCH, ui.WRAP, 0f, 0, 12))
        scroll.addView(root)
        renderAll()
    }

    fun view(): View = scroll

    fun goToday() {
        ym = YearMonth.now()
        sel = LocalDate.now()
        renderAll()
        scroll.scrollTo(0, 0)
    }

    private fun changeMonth(delta: Int) {
        ym = ym.plusMonths(delta.toLong())
        sel = ym.atDay(1)
        renderAll()
    }

    private fun renderAll() {
        renderCal()
        renderDetail()
    }

    private fun navBtn(label: String, onClick: () -> Unit): TextView {
        val t = ui.tv(label, 20f, Pal.DARK, true)
        t.gravity = Gravity.CENTER
        t.background = ui.oval(Pal.BORDER)
        t.setOnClickListener { onClick() }
        return t
    }

    private fun renderCal() {
        calBox.removeAllViews()
        calBox.background = ui.rect(Pal.CARD, 22, Pal.BORDER, 1)
        calBox.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12))
        val info15 = Lunar.analyze(15, ym.monthValue, ym.year)

        val head = ui.row()
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(navBtn("‹") { changeMonth(-1) }, ui.params(ui.dp(38), ui.dp(38)))
        val mid = ui.col()
        mid.gravity = Gravity.CENTER_HORIZONTAL
        mid.addView(ui.tv("THÁNG ${ym.monthValue}, ${ym.year}", 15f, Pal.DARK, true, true))
        mid.addView(ui.tv("Tháng ${info15.canChiMonth} • Năm ${info15.canChiYear}", 11f, Pal.INDIGO, true, true))
        head.addView(mid, ui.params(0, ui.WRAP, 1f))
        head.addView(navBtn("›") { changeMonth(1) }, ui.params(ui.dp(38), ui.dp(38)))
        calBox.addView(head, ui.params(ui.MATCH, ui.WRAP))

        val wd = ui.row()
        val names = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        for (i in 0..6) {
            val t = ui.tv(names[i], 11f, if (i == 6) Pal.RED else Pal.SUB, true)
            t.gravity = Gravity.CENTER
            wd.addView(t, ui.params(0, ui.WRAP, 1f))
        }
        calBox.addView(wd, ui.params(ui.MATCH, ui.WRAP, 0f, 10, 4))

        val offset = ym.atDay(1).dayOfWeek.value - 1
        val days = ym.lengthOfMonth()
        val rows = (offset + days + 6) / 7
        var day = 1
        for (r in 0 until rows) {
            val rowLayout = ui.row()
            for (c in 0..6) {
                val idx = r * 7 + c
                if (idx < offset || day > days) {
                    rowLayout.addView(View(ui.ctx), ui.params(0, ui.dp(48), 1f))
                } else {
                    rowLayout.addView(cell(ym.atDay(day), c == 6), ui.params(0, ui.WRAP, 1f, 0, 0, 1, 1))
                    day++
                }
            }
            calBox.addView(rowLayout, ui.params(ui.MATCH, ui.WRAP, 0f, 2))
        }
    }

    private fun cell(date: LocalDate, isSun: Boolean): View {
        val info = Lunar.analyze(date.dayOfMonth, date.monthValue, date.year)
        val selected = date == sel
        val box = ui.col()
        box.gravity = Gravity.CENTER_HORIZONTAL
        box.setPadding(0, ui.dp(5), 0, ui.dp(5))
        if (selected) box.background = ui.rect(Pal.ORANGE, 12)
        val dayColor = if (selected) Color.WHITE else if (isSun) Pal.RED else Pal.DARK
        box.addView(ui.tv(date.dayOfMonth.toString(), 15f, dayColor, true, true))
        val lt = if (info.lunar.day == 1) "1/${info.lunar.month}" else info.lunar.day.toString()
        val lc = if (selected) Color.parseColor("#FFEDD5") else if (info.lunar.day == 1) Pal.ORANGE else Color.parseColor("#94A3B8")
        val dotColor = if (selected) Color.WHITE else if (info.isHd) Color.parseColor("#10B981") else Color.parseColor("#CBD5E1")
        val sub = ui.row()
        sub.gravity = Gravity.CENTER_VERTICAL
        sub.addView(ui.tv(lt, 9f, lc))
        val dot = View(ui.ctx)
        dot.background = ui.oval(dotColor)
        sub.addView(dot, ui.params(ui.dp(5), ui.dp(5), 0f, 0, 0, 3))
        box.addView(sub, ui.params(ui.WRAP, ui.WRAP))
        box.setOnClickListener {
            sel = date
            renderCal()
            renderDetail()
        }
        return box
    }

    private fun renderDetail() {
        val info = Lunar.analyze(sel.dayOfMonth, sel.monthValue, sel.year)
        val wk = sel.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

        detailBox.removeAllViews()
        detailBox.background = ui.rect(Pal.CARD, 22, Pal.BORDER, 1)
        detailBox.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14))

        val cols = ui.row()
        cols.gravity = Gravity.CENTER_VERTICAL
        val left = ui.col()
        left.gravity = Gravity.CENTER_HORIZONTAL
        left.addView(ui.tv(DOW[sel.dayOfWeek.value - 1].uppercase(), 11f, Pal.SUB, true, true))
        left.addView(ui.tv(sel.dayOfMonth.toString(), 48f, Pal.GREEN, true, true))
        left.addView(ui.tv("Tháng ${sel.monthValue}, ${sel.year} • Tuần $wk", 11f, Pal.SUB, true, true))
        cols.addView(left, ui.params(0, ui.WRAP, 1f))

        val line = View(ui.ctx)
        line.setBackgroundColor(Pal.BORDER)
        cols.addView(line, ui.params(ui.dp(1), ui.dp(110)))

        val right = ui.col()
        right.gravity = Gravity.CENTER_HORIZONTAL
        val chip = ui.tv(if (info.isHd) "✨ Ngày Hoàng đạo" else "⚠️ Ngày Hắc đạo", 10f,
            if (info.isHd) Pal.GREEN else Pal.RED, true)
        chip.setPadding(ui.dp(10), ui.dp(3), ui.dp(10), ui.dp(3))
        chip.background = ui.rect(if (info.isHd) Pal.GREEN_L else Pal.RED_L, 14,
            if (info.isHd) Color.parseColor("#10B981") else Color.parseColor("#FB7185"), 1)
        right.addView(chip, ui.params(ui.WRAP, ui.WRAP))
        right.addView(ui.tv("Ngày ${info.lunar.day} Tháng ${info.lunar.month}${if (info.lunar.leap) " (Nhuận)" else ""}", 15f, Pal.DARK, true, true),
            ui.params(ui.MATCH, ui.WRAP, 0f, 6))
        right.addView(ui.tv("Năm ${info.canChiYear} Âm lịch", 11f, Pal.SUB, false, true))
        right.addView(ui.tv("Ngày ${info.canChiDay} • ${info.truc}", 10f, Pal.INDIGO, true, true),
            ui.params(ui.MATCH, ui.WRAP, 0f, 6))
        cols.addView(right, ui.params(0, ui.WRAP, 1f, 0, 0, 8))
        detailBox.addView(cols, ui.params(ui.MATCH, ui.WRAP))

        detailBox.addView(ui.btn("📜 Xem chi tiết Tốt Xấu & Kiêng Kỵ ngày này →", Pal.INDIGO_L, Pal.INDIGO) { onDetail(sel) },
            ui.params(ui.MATCH, ui.WRAP, 0f, 12))

        gioBox.removeAllViews()
        gioBox.background = ui.gradient(Color.parseColor("#4338CA"), Color.parseColor("#1D4ED8"), 22)
        gioBox.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14))
        gioBox.addView(ui.tv("✨ GIỜ HOÀNG ĐẠO & HƯỚNG XUẤT HÀNH", 10f, Color.parseColor("#C7D2FE"), true))
        gioBox.addView(ui.tv(info.gioHd, 12f, Color.parseColor("#EEF2FF")), ui.params(ui.MATCH, ui.WRAP, 0f, 6))
        gioBox.addView(ui.tv("🧭 Hỷ Thần: ${info.hy}  •  💰 Tài Thần: ${info.tai}", 11f, Color.parseColor("#FCD34D"), true),
            ui.params(ui.MATCH, ui.WRAP, 0f, 8))
    }
}
