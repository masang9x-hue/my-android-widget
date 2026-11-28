package com.example.vnwidget

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val savers = mutableListOf<(SharedPreferences.Editor) -> Unit>()
    private lateinit var root: LinearLayout
    private lateinit var p: SharedPreferences

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun title(t: String) {
        root.addView(TextView(this).apply {
            text = t; textSize = 18f
            setPadding(0, dp(20), 0, dp(4))
        })
    }

    private fun field(hint: String, key: String, def: String, num: Boolean) {
        val e = EditText(this)
        e.hint = hint
        e.setText(p.getString(key, def))
        if (num) e.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        root.addView(e)
        savers.add { ed -> ed.putString(key, e.text.toString()) }
    }

    private fun spinner(label: String, key: String, opts: List<String>, def: Int) {
        root.addView(TextView(this).apply { text = label; textSize = 14f; setPadding(0, dp(8), 0, 0) })
        val s = Spinner(this)
        s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, opts)
        s.setSelection(p.getInt(key, def).coerceIn(0, opts.size - 1))
        root.addView(s)
        savers.add { ed -> ed.putInt(key, s.selectedItemPosition) }
    }

    private fun seek(label: String, key: String, min: Int, max: Int, def: Int, unit: String) {
        val tv = TextView(this)
        tv.textSize = 14f
        tv.setPadding(0, dp(8), 0, 0)
        val sb = SeekBar(this)
        sb.max = max - min
        sb.progress = p.getInt(key, def).coerceIn(min, max) - min
        tv.text = "$label: ${sb.progress + min}$unit"
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, fromUser: Boolean) {
                tv.text = "$label: ${v + min}$unit"
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        root.addView(tv)
        root.addView(sb)
        savers.add { ed -> ed.putInt(key, sb.progress + min) }
    }

    private fun check(label: String, key: String, def: Boolean) {
        val cb = CheckBox(this)
        cb.text = label
        cb.isChecked = p.getBoolean(key, def)
        root.addView(cb)
        savers.add { ed -> ed.putBoolean(key, cb.isChecked) }
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        p = getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(40), dp(20), dp(40))

        title("Giao diện nền")
        spinner("Kiểu nền", "bg", Renderer.BG_NAMES, 0)
        seek("Độ đậm nền", "bgop", 10, 100, 90, "%")
        seek("Bo góc", "radius", 0, 40, 26, "dp")
        check("Viền kính sáng", "border", true)

        title("Màu sắc")
        spinner("Màu chữ", "tcol", Renderer.TXT_NAMES, 0)
        spinner("Màu nhấn ngày hôm nay", "acc", Renderer.ACC_NAMES, 0)

        title("Kích thước chữ")
        seek("Cỡ số đồng hồ", "clock_sp", 30, 70, 46, "sp")
        seek("Cỡ ngày tháng", "date_sp", 11, 22, 15, "sp")
        seek("Cỡ nhiệt độ", "temp_sp", 24, 50, 34, "sp")
        seek("Tỷ lệ chữ còn lại", "scale", 80, 130, 100, "%")

        title("Hiển thị")
        check("Đồng hồ 24 giờ", "h24", true)
        check("Hiện giây", "sec", false)
        check("Lời chào theo buổi", "show_greet", true)
        check("Lịch âm và Can Chi", "show_lunar", true)
        check("Pin và nhiệt độ pin", "show_batt", true)
        check("Dải lịch tuần", "show_week", true)
        check("Chỉ số thời tiết (ẩm, gió, UV, cảm giác)", "show_extra", true)

        title("Vị trí thời tiết")
        field("Tên địa điểm", "name", "Nênh", false)
        field("Vĩ độ (lat)", "lat", "21.2383", true)
        field("Kinh độ (lon)", "lon", "106.1427", true)

        root.addView(Button(this).apply {
            text = "LƯU & CẬP NHẬT WIDGET"
            setOnClickListener {
                val ed = p.edit()
                savers.forEach { it(ed) }
                ed.apply()
                Renderer.updateAll(this@MainActivity)
                for (cls in listOf(Widget4x2::class.java, Widget4x3::class.java))
                    sendBroadcast(Intent(this@MainActivity, cls).setAction(BaseWidget.ACTION_REFRESH))
                Toast.makeText(this@MainActivity, "Đã lưu và cập nhật widget", Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(TextView(this).apply {
            text = "\nThêm widget: nhấn giữ màn hình chính, chọn Tiện ích, rồi chọn Widget Lịch Âm (4x2 hoặc 4x3)."
        })
        val sv = ScrollView(this)
        sv.addView(root)
        setContentView(sv)
    }
}
