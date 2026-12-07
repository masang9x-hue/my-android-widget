package com.example.vnwidget

import android.content.Context
import android.content.SharedPreferences
import android.view.View
import android.widget.RemoteViews

/**
 * Phông chữ số cho giờ và nhiệt độ. RemoteViews không đổi được phông khi chạy, nên mỗi chỗ có sẵn 10 biến thể
 * (cùng id kèm hậu tố _f1.._f9), mỗi lần cập nhật chỉ hiện đúng một biến thể.
 */
object Fonts {
    val NAMES = listOf(
        "Mặc định", "LCD 7 đoạn (kiểu DSEG7)", "Tektur (digital kỹ thuật)", "Jura (sci-fi mảnh)",
        "Pixel (Pixelify)", "Pixel hoa (Silkscreen)", "Rỗng ruột", "Khung 3D", "Neon 2 nét", "Cao hẹp (Big Shoulders)"
    )
    /** Hệ số cỡ chữ để mỗi phông không bị tràn khung. */
    val SCALE = floatArrayOf(1f, 0.9f, 0.9f, 1f, 0.85f, 0.6f, 1f, 0.85f, 1f, 1.1f)
    const val COUNT = 10

    fun ids(c: Context, base: String): IntArray = IntArray(COUNT) { i ->
        c.resources.getIdentifier(if (i == 0) base else "${base}_f$i", "id", c.packageName)
    }

    /** Hiện đúng một biến thể, ẩn các biến thể còn lại, trả về id đang hiện. */
    fun show(c: Context, v: RemoteViews, base: String, font: Int): Int {
        val all = ids(c, base)
        val f = font.coerceIn(0, COUNT - 1)
        for (i in 0 until COUNT) v.setViewVisibility(all[i], if (i == f) View.VISIBLE else View.GONE)
        return all[f]
    }

    /** Phông của một kiểu widget: lưu riêng theo kiểu (0 = theo cài đặt chung). */
    fun index(p: SharedPreferences, key: String, clock: Boolean): Int {
        val own = p.getInt((if (clock) "fc_" else "ft_") + key, 0)
        return if (own > 0) (own - 1).coerceIn(0, COUNT - 1)
        else p.getInt(if (clock) "font_clock" else "font_temp", 0).coerceIn(0, COUNT - 1)
    }
}
