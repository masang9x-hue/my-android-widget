package com.example.vnwidget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock

/** Mở ứng dụng Đồng hồ / Thời tiết / Lịch mặc định của MỌI hãng (Samsung, Xiaomi, Oppo, Realme, Vivo, Google...). */
object Links {
    const val CLOCK = "clock"
    const val WEATHER = "weather"
    const val CAL = "calendar"

    private val CLOCK_PKGS = listOf(
        "com.sec.android.app.clockpackage", "com.google.android.deskclock", "com.android.deskclock",
        "com.coloros.alarmclock", "com.oplus.alarmclock", "com.oneplus.deskclock", "com.android.BBKClock",
        "com.huawei.deskclock", "com.hihonor.deskclock", "com.asus.deskclock"
    )
    private val WEATHER_PKGS = listOf(
        "com.sec.android.daemonapp", "com.miui.weather2", "com.coloros.weather2", "com.oplus.weather",
        "com.vivo.weather", "com.huawei.android.totemweather", "com.hihonor.android.totemweather",
        "com.oneplus.weather", "net.oneplus.weather", "com.google.android.apps.weather", "com.asus.weather"
    )
    private val CAL_PKGS = listOf(
        "com.samsung.android.calendar", "com.google.android.calendar", "com.android.calendar",
        "com.coloros.calendar", "com.oplus.calendar", "com.oneplus.calendar", "com.bbk.calendar",
        "com.huawei.calendar", "com.asus.calendar"
    )

    private fun launchPkg(pm: PackageManager, pkg: String): Intent? =
        pm.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun ok(pm: PackageManager, i: Intent): Boolean = pm.resolveActivity(i, 0) != null

    private fun firstInstalled(pm: PackageManager, pkgs: List<String>): Intent? {
        for (p in pkgs) {
            val i = launchPkg(pm, p)
            if (i != null) return i
        }
        return null
    }

    /** Tìm ứng dụng theo tên hiển thị (ưu tiên ứng dụng hệ thống). */
    private fun byLabel(c: Context, words: List<String>): Intent? {
        val pm = c.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(main, 0)
        for (pass in 0..1) {
            for (ri in list) {
                val pkg = ri.activityInfo.packageName
                if (pkg == c.packageName) continue
                val sys = (ri.activityInfo.applicationInfo.flags and
                    (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
                if (pass == 0 && !sys) continue
                val label = ri.loadLabel(pm).toString().lowercase()
                if (words.any { label.contains(it) }) {
                    return Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(pkg, ri.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }
        return null
    }

    fun intentFor(c: Context, kind: String): Intent? {
        val pm = c.packageManager
        val prefs = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)

        // 1) Ứng dụng do người dùng chọn thủ công
        val chosen = prefs.getString("app_$kind", "") ?: ""
        if (chosen.isNotEmpty()) {
            val i = launchPkg(pm, chosen)
            if (i != null) return i
        }

        when (kind) {
            CLOCK -> {
                // 2) Intent chuẩn của Android: mở đúng ứng dụng đồng hồ mặc định của máy
                val std = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (ok(pm, std)) return std
                return firstInstalled(pm, CLOCK_PKGS) ?: byLabel(c, listOf("clock", "đồng hồ", "báo thức", "alarm"))
            }
            CAL -> {
                val std = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (ok(pm, std)) return std
                val view = Intent(Intent.ACTION_VIEW,
                    Uri.parse("content://com.android.calendar/time/${System.currentTimeMillis()}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (ok(pm, view)) return view
                return firstInstalled(pm, CAL_PKGS) ?: byLabel(c, listOf("calendar", "lịch"))
            }
            else -> {
                val std = Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_WEATHER")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (ok(pm, std)) return std
                val found = firstInstalled(pm, WEATHER_PKGS) ?: byLabel(c, listOf("weather", "thời tiết"))
                if (found != null) return found
                return Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=th%E1%BB%9Di+ti%E1%BA%BFt"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun pending(c: Context, kind: String, code: Int): PendingIntent? {
        val i = intentFor(c, kind) ?: return null
        return PendingIntent.getActivity(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Danh sách (tên, gói) các ứng dụng có biểu tượng trên màn hình chính, để người dùng chọn thủ công. */
    fun launcherApps(c: Context): List<Pair<String, String>> {
        val pm = c.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val seen = HashSet<String>()
        val out = ArrayList<Pair<String, String>>()
        for (ri in pm.queryIntentActivities(main, 0)) {
            val pkg = ri.activityInfo.packageName
            if (pkg == c.packageName) continue
            if (!seen.add(pkg)) continue
            out.add(Pair(ri.loadLabel(pm).toString(), pkg))
        }
        out.sortBy { it.first.lowercase() }
        return out
    }
}
