package com.example.vnwidget

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var ui: Ui
    private lateinit var home: HomeTab
    private lateinit var convert: ConvertTab
    private lateinit var tools: ToolsTab
    private lateinit var feng: FengTab
    private lateinit var tabViews: List<View>
    private lateinit var subtitle: TextView
    private val navItems = ArrayList<TextView>()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        ui = Ui(this)

        val root = ui.col()
        root.setBackgroundColor(Pal.BG)
        root.setOnApplyWindowInsetsListener { v, ins ->
            v.setPadding(0, ins.systemWindowInsetTop, 0, ins.systemWindowInsetBottom)
            ins
        }

        // ---- Header ----
        val header = ui.row()
        header.gravity = Gravity.CENTER_VERTICAL
        header.setBackgroundColor(Color.WHITE)
        header.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(12))
        val logo = ui.tv("📅", 18f, Color.WHITE, true)
        logo.gravity = Gravity.CENTER
        logo.background = ui.gradient(Color.parseColor("#4F46E5"), Color.parseColor("#2563EB"), 12)
        header.addView(logo, ui.params(ui.dp(38), ui.dp(38), 0f, 0, 0, 0, 10))
        val titles = ui.col()
        titles.addView(ui.tv("LỊCH VẠN NIÊN", 14f, Color.parseColor("#1E1B4B"), true))
        subtitle = ui.tv("", 10f, Pal.SUB)
        titles.addView(subtitle)
        header.addView(titles, ui.params(0, ui.WRAP, 1f))
        val today = ui.tv("Hôm nay", 11f, Pal.INDIGO, true)
        today.setPadding(ui.dp(12), ui.dp(7), ui.dp(12), ui.dp(7))
        today.background = ui.rect(Pal.INDIGO_L, 16)
        today.setOnClickListener {
            home.goToday()
            select(0)
        }
        header.addView(today, ui.params(ui.WRAP, ui.WRAP))
        root.addView(header, ui.params(ui.MATCH, ui.WRAP))

        // ---- Các tab ----
        convert = ConvertTab(ui)
        home = HomeTab(ui) { date ->
            convert.lookupSolar(date)
            select(1)
        }
        tools = ToolsTab(ui, { refreshHeader() }, { perms, then -> askPermissions(perms, then) })
        feng = FengTab(ui, { home.ym }, { perms, then -> askPermissions(perms, then) }, { hanh ->
            tools.applyElementTheme(hanh)
        })
        tabViews = listOf(home.view(), convert.view(), feng.view(), tools.view())

        val content = FrameLayout(this)
        for (v in tabViews) content.addView(v, FrameLayout.LayoutParams(ui.MATCH, ui.MATCH))
        root.addView(content, ui.params(ui.MATCH, 0, 1f))

        // ---- Footer bản quyền ----
        val footer = ui.tv("Ý tưởng thiết kế by Mã Sáng\nSĐT: 0868667203  •  FB: MÃ SÁNG", 10f, Pal.SUB, true, true)
        footer.gravity = Gravity.CENTER
        footer.setBackgroundColor(Color.WHITE)
        footer.setPadding(ui.dp(8), ui.dp(6), ui.dp(8), ui.dp(6))
        root.addView(footer, ui.params(ui.MATCH, ui.WRAP))

        // ---- Thanh điều hướng dưới ----
        val nav = ui.row()
        nav.setBackgroundColor(Color.WHITE)
        nav.setPadding(ui.dp(8), ui.dp(6), ui.dp(8), ui.dp(6))
        val labels = listOf("📅\nTrang chủ", "🔄\nĐổi ngày", "☯️\nPhong thủy", "⚙️\nTiện ích")
        for (i in labels.indices) {
            val t = ui.tv(labels[i], 11f, Pal.SUB, false)
            t.gravity = Gravity.CENTER
            t.setPadding(0, ui.dp(6), 0, ui.dp(6))
            t.setOnClickListener { select(i) }
            navItems.add(t)
            nav.addView(t, ui.params(0, ui.WRAP, 1f, 0, 0, 3, 3))
        }
        root.addView(nav, ui.params(ui.MATCH, ui.WRAP))

        setContentView(root)
        refreshHeader()
        select(0)
    }

    // ---------- Quyền (vị trí) ----------
    private var permCallback: (() -> Unit)? = null

    fun askPermissions(perms: Array<String>, then: () -> Unit) {
        val missing = perms.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) {
            then()
            return
        }
        permCallback = then
        requestPermissions(missing.toTypedArray(), 101)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            val cb = permCallback
            permCallback = null
            cb?.invoke()
        }
    }

    // ---------- Tự cập nhật vị trí mỗi khi mở ứng dụng ----------
    override fun onResume() {
        super.onResume()
        Reminders.schedule(this)
        val p = getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (p.getBoolean("auto_gps", false) && Gps.hasForeground(this) && now - p.getLong("gps_ts", 0L) > 10 * 60 * 1000L) {
            p.edit().putLong("gps_ts", now).apply()
            val app = applicationContext
            Gps.current(this) { loc ->
                if (loc != null) {
                    Thread {
                        Gps.applyLocation(app, loc, false)
                        runOnUiThread {
                            tools.reloadLocation()
                            refreshHeader()
                        }
                        Renderer.updateAll(app)
                        BaseWidget.refreshAll(app)
                    }.start()
                }
            }
        }
    }

    private fun refreshHeader() {
        val p = getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        subtitle.text = "📍 ${p.getString("name", "Nênh")} • Lịch Âm & Phong Thủy"
    }

    private fun select(index: Int) {
        if (index == 2) feng.onShow()
        if (index == 3) tools.onShow()
        for (i in tabViews.indices) {
            tabViews[i].visibility = if (i == index) View.VISIBLE else View.GONE
            val t = navItems[i]
            if (i == index) {
                t.setTextColor(Pal.INDIGO)
                t.background = ui.rect(Pal.INDIGO_L, 16)
            } else {
                t.setTextColor(Pal.SUB)
                t.background = null
            }
        }
    }
}
