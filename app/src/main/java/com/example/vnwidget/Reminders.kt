package com.example.vnwidget

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.time.LocalDate
import java.util.Calendar

object Reminders {
    private const val CH = "lichvannien_reminder"

    private fun intent(c: Context): PendingIntent =
        PendingIntent.getBroadcast(c, 7001, Intent(c, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Đặt (hoặc huỷ) báo thức nhắc hằng ngày theo cài đặt. */
    fun schedule(c: Context) {
        val p = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = intent(c)
        am.cancel(pi)
        if (!p.getBoolean("rem_on", false)) return
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, p.getInt("rem_hour", 7))
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    fun compose(c: Context, today: LocalDate): List<String> {
        val msgs = ArrayList<String>()
        for (off in 0..1) {
            val day = today.plusDays(off.toLong())
            val l = Lunar.convert(day.dayOfMonth, day.monthValue, day.year)
            val whenTxt = if (off == 0) "Hôm nay" else "Ngày mai"
            if (off == 0 && l.day == 1) msgs.add("🌙 Hôm nay Mùng 1 tháng ${l.month} âm lịch – ngày thắp hương, sắm lễ cầu bình an.")
            if (off == 0 && l.day == 15) msgs.add("🌕 Hôm nay Rằm tháng ${l.month} âm lịch – ngày cúng Rằm.")
            if (off == 1 && (l.day == 1 || l.day == 15)) {
                msgs.add("🛒 Ngày mai ${if (l.day == 1) "Mùng 1" else "Rằm"} tháng ${l.month} âm lịch – hãy chuẩn bị mâm lễ.")
            }
            val lh = if (l.leap) null else Events.LUNAR_HOLIDAYS[Pair(l.day, l.month)]
            if (lh != null) msgs.add("🎉 $whenTxt: $lh (${l.day}/${l.month} ÂL)")
            val sh = Events.SOLAR_HOLIDAYS[Pair(day.dayOfMonth, day.monthValue)]
            if (sh != null) msgs.add("🎉 $whenTxt: $sh")
        }
        for (e in Events.load(c)) {
            val n = Events.next(e, today) ?: continue
            if (n == today) msgs.add("🕯️ Hôm nay: ${e.name}")
            else if (n == today.plusDays(1)) msgs.add("🕯️ Ngày mai: ${e.name}")
        }
        return msgs
    }

    fun notifyNow(c: Context, force: Boolean) {
        val p = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        if (!force && !p.getBoolean("rem_on", false)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        var msgs = compose(c, LocalDate.now())
        if (msgs.isEmpty()) {
            if (!force) return
            msgs = listOf("✅ Thông báo hoạt động tốt. Hôm nay không có mùng 1, rằm, ngày lễ hay ngày giỗ.")
        }
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "Nhắc lịch & ngày giỗ", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(c, CH)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Lịch Vạn Niên")
            .setContentText(msgs[0])
            .setStyle(Notification.BigTextStyle().bigText(msgs.joinToString("\n")))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(7001, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.notifyNow(context, false)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminders.schedule(context)
    }
}
