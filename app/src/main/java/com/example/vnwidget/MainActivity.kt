package com.example.vnwidget

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var p: SharedPreferences
    private lateinit var root: LinearLayout

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        p = getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)

        val sv = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(32))
        }
        sv.addView(root)

        renderHeader()
        renderTodoSection()
        renderLunarLookupSection()
        renderAgeCalculatorSection()
        renderWidgetSettingsSection()
        renderFooter() // Thêm phần bản quyền ở đây

        setContentView(sv)
    }

    private fun addCard(titleText: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(0xFFF3F4F6.toInt())
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, dp(16)) }
        card.layoutParams = params

        val tv = TextView(this).apply {
            text = titleText
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF1F2937.toInt())
            setPadding(0, 0, 0, dp(12))
        }
        card.addView(tv)
        root.addView(card)
        return card
    }

    private fun renderHeader() {
        val now = Calendar.getInstance()
        val d = now.get(Calendar.DAY_OF_MONTH)
        val m = now.get(Calendar.MONTH) + 1
        val y = now.get(Calendar.YEAR)
        val lunar = Lunar.convert(d, m, y)

        val headerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundColor(0xFFE0E7FF.toInt())
        }
        headerCard.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, dp(16)) }

        val title = TextView(this).apply {
            text = "Lịch Việt • Thời Tiết & Âm Lịch"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF312E81.toInt())
        }
        val sub = TextView(this).apply {
            text = "Hôm nay: Dương lịch $d/$m/$y\nÂm lịch: Ngày ${lunar.day}/${lunar.month} (${Lunar.yearCanChi(lunar.year)})"
            textSize = 14f
            setTextColor(0xFF4338CA.toInt())
            setPadding(0, dp(6), 0, 0)
        }
        headerCard.addView(title)
        headerCard.addView(sub)
        root.addView(headerCard)
    }

    private fun renderTodoSection() {
        val card = addCard("Việc cần làm hôm nay")
        val input = EditText(this).apply {
            hint = "Nhập nội dung công việc..."
            textSize = 14f
        }
        val btn = Button(this).apply {
            text = "+ Thêm việc cần làm"
            setOnClickListener {
                if (input.text.isNotEmpty()) {
                    Toast.makeText(this@MainActivity, "Đã thêm: ${input.text}", Toast.LENGTH_SHORT).show()
                    input.text.clear()
                }
            }
        }
        card.addView(input)
        card.addView(btn)
    }

    private fun renderLunarLookupSection() {
        val card = addCard("Tra cứu Lịch Âm")
        val edD = EditText(this).apply { hint = "Ngày"; inputType = InputType.TYPE_CLASS_NUMBER; setText("28") }
        val edM = EditText(this).apply { hint = "Tháng"; inputType = InputType.TYPE_CLASS_NUMBER; setText("11") }
        val edY = EditText(this).apply { hint = "Năm"; inputType = InputType.TYPE_CLASS_NUMBER; setText("2026") }

        val rowLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(edD, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(edM, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(edY, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        card.addView(rowLayout)

        val resultTv = TextView(this).apply {
            text = "Kết quả tra cứu sẽ hiển thị ở đây."
            textSize = 13f
            setPadding(0, dp(8), 0, dp(8))
        }
        card.addView(resultTv)

        val btn = Button(this).apply {
            text = "Tìm kiếm Âm Lịch"
            setOnClickListener {
                try {
                    val d = edD.text.toString().toInt()
                    val m = edM.text.toString().toInt()
                    val y = edY.text.toString().toInt()
                    val l = Lunar.convert(d, m, y)
                    resultTv.text = "Âm lịch: Ngày ${l.day}/${l.month}/${l.year} (${Lunar.yearCanChi(l.year)})"
                } catch (e: Exception) {
                    resultTv.text = "Vui lòng nhập ngày tháng hợp lệ!"
                }
            }
        }
        card.addView(btn)
    }

    private fun renderAgeCalculatorSection() {
        val card = addCard("Tính tuổi & Ngày sinh")
        val edY = EditText(this).apply { hint = "Năm sinh (VD: 1993)"; inputType = InputType.TYPE_CLASS_NUMBER; setText("1993") }
        card.addView(edY)

        val resTv = TextView(this).apply { text = ""; textSize = 13f; setPadding(0, dp(8), 0, dp(8)) }
        card.addView(resTv)

        val btn = Button(this).apply {
            text = "Tính số tuổi"
            setOnClickListener {
                try {
                    val birthYear = edY.text.toString().toInt()
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                    val age = currentYear - birthYear
                    resTv.text = "Tuổi tính đến năm $currentYear: $age tuổi"
                } catch (e: Exception) {
                    resTv.text = "Năm sinh không hợp lệ!"
                }
            }
        }
        card.addView(btn)
    }

    private fun renderWidgetSettingsSection() {
        val card = addCard("Cài đặt vị trí Widget Thời Tiết")
        val nameEd = EditText(this).apply { hint = "Tên địa điểm"; setText(p.getString("name", "Nênh")) }
        val latEd = EditText(this).apply { hint = "Vĩ độ (lat)"; setText(p.getString("lat", "21.2383")) }
        val lonEd = EditText(this).apply { hint = "Kinh độ (lon)"; setText(p.getString("lon", "106.1427")) }

        card.addView(nameEd)
        card.addView(latEd)
        card.addView(lonEd)

        val saveBtn = Button(this).apply {
            text = "LƯU & CẬP NHẬT WIDGET"
            setOnClickListener {
                p.edit()
                    .putString("name", nameEd.text.toString())
                    .putString("lat", latEd.text.toString())
                    .putString("lon", lonEd.text.toString())
                    .apply()

                for (cls in listOf(Widget4x2::class.java, Widget4x3::class.java)) {
                    sendBroadcast(Intent(this@MainActivity, cls).setAction(BaseWidget.ACTION_REFRESH))
                }
                Toast.makeText(this@MainActivity, "Đã lưu và cập nhật Widget thành công!", Toast.LENGTH_LONG).show()
            }
        }
        card.addView(saveBtn)
    }

    private fun renderFooter() {
        val footer = TextView(this).apply {
            text = "Hôm nay: 28/11/2026\nThiết kế bởi Mã Văn Sáng • Sáng • Bắc Ninh\nỨng dụng Lịch Âm • Zalo: 0868667203"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFF6B7280.toInt())
            setPadding(0, dp(16), 0, dp(8))
        }
        root.addView(footer)
    }
}
