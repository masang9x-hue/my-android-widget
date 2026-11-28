package com.example.vnwidget

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val p = getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad * 2, pad, pad) }
        fun field(hint: String, key: String, def: String, num: Boolean): EditText {
            val e = EditText(this)
            e.hint = hint; e.setText(p.getString(key, def))
            if (num) e.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            root.addView(e); return e
        }
        root.addView(TextView(this).apply {
            text = "Vị trí thời tiết"; textSize = 20f
        })
        val name = field("Tên địa điểm", "name", "Nênh", false)
        val lat = field("Vĩ độ (lat)", "lat", "21.2383", true)
        val lon = field("Kinh độ (lon)", "lon", "106.1427", true)
        root.addView(Button(this).apply {
            text = "LƯU & CẬP NHẬT WIDGET"
            setOnClickListener {
                p.edit().putString("name", name.text.toString()).putString("lat", lat.text.toString())
                    .putString("lon", lon.text.toString()).apply()
                for (cls in listOf(Widget4x2::class.java, Widget4x3::class.java))
                    sendBroadcast(Intent(this@MainActivity, cls).setAction(BaseWidget.ACTION_REFRESH))
                Toast.makeText(this@MainActivity, "Đã lưu. Nhấn giữ màn hình chính → Tiện ích để thêm widget.", Toast.LENGTH_LONG).show()
            }
        })
        root.addView(TextView(this).apply {
            text = "\nThêm widget: nhấn giữ khoảng trống màn hình chính → Tiện ích → 'Widget Lịch Âm' (4x2 hoặc 4x3)."
        })
        setContentView(root)
    }
}
