package com.example.vnwidget

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.ViewGroup
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.LinearInterpolator
import android.view.animation.TranslateAnimation
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ViewFlipper
import org.json.JSONObject
import java.util.Random

/** Hiệu ứng thời tiết trên nền widget: mưa nhỏ / vừa / to, tuyết rơi, mây trôi, sương mù. */
object Fx {
    val KINDS = listOf("rain1", "rain2", "rain3", "snow", "cloud", "fog")
    val NAMES = listOf("Theo thời tiết thật", "Mưa nhỏ", "Mưa vừa", "Mưa to", "Tuyết rơi", "Mây trôi", "Sương mù", "Tắt hiệu ứng")

    fun demoKind(pos: Int): String? = when (pos) {
        1 -> "rain1"; 2 -> "rain2"; 3 -> "rain3"; 4 -> "snow"; 5 -> "cloud"; 6 -> "fog"; 7 -> "none"
        else -> null
    }

    fun kindForCode(code: Int): String = when (code) {
        51, 53, 55, 56, 61, 80 -> "rain1"
        57, 63, 66, 81 -> "rain2"
        65, 67, 82, 95, 96, 99 -> "rain3"
        71, 73, 75, 77, 85, 86 -> "snow"
        45, 48 -> "fog"
        1, 2, 3 -> "cloud"
        else -> "none"
    }

    fun kindFromPrefs(p: SharedPreferences): String {
        when (p.getInt("mood", 0)) {
            2, 7 -> return "none"
            3 -> return "rain2"
            4 -> return "rain3"
            5 -> return "cloud"
            6 -> return "snow"
        }
        val raw = p.getString("wjson", null) ?: return "none"
        return try {
            kindForCode(JSONObject(raw).getJSONObject("current").getInt("weather_code"))
        } catch (e: Exception) {
            "none"
        }
    }

    /** Mây và sương mù chuyển cảnh bằng mờ dần (4 khung, viền mềm bo góc); mưa và tuyết trượt liên tục. */
    fun fade(kind: String): Boolean = kind == "cloud" || kind == "fog"

    /** Thời gian (ms): với mưa/tuyết là một vòng trượt; với mây/sương là thời gian chuyển giữa hai khung. */
    fun durationMs(kind: String): Long = when (kind) {
        "rain1" -> 2400L
        "rain2" -> 1500L
        "rain3" -> 900L
        "snow" -> 6000L
        "cloud" -> 5000L
        else -> 7000L
    }

    fun isLightBg(c1: Int, c2: Int): Boolean {
        fun lum(c: Int): Double = 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)
        return (lum(c1) + lum(c2)) / 2 > 170
    }

    private fun withA(color: Int, a: Int): Int = (a.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)

    /** Một khung hiệu ứng (lặp liền mạch). shift = độ lệch ngang, chỉ dùng cho mây và sương mù. */
    private fun tile(kind: String, w: Int, h: Int, alphaPct: Int, lightBg: Boolean, shift: Float): Bitmap {
        val bmp = Bitmap.createBitmap(maxOf(w, 8), maxOf(h, 8), Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val area = bw * bh
        val rnd = Random(kind.hashCode().toLong())
        val a = alphaPct.coerceIn(10, 100) * 255 / 100
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val offs = intArrayOf(-1, 0, 1)

        when (kind) {
            "rain1", "rain2", "rain3" -> {
                // [diện tích mỗi hạt, độ dài vệt, độ dày]
                val cfg = when (kind) {
                    "rain1" -> floatArrayOf(1800f, 10f, 1.2f)
                    "rain2" -> floatArrayOf(1100f, 18f, 1.8f)
                    else -> floatArrayOf(650f, 28f, 2.6f)
                }
                val base = if (lightBg) Color.parseColor("#475569") else Color.parseColor("#E0F2FE")
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeWidth = cfg[2]
                val n = (area / cfg[0]).toInt()
                val slant = cfg[1] * 0.25f
                for (i in 0 until n) {
                    val x = rnd.nextFloat() * bw
                    val y = rnd.nextFloat() * bh
                    paint.color = withA(base, (a * (0.5f + 0.5f * rnd.nextFloat())).toInt())
                    for (dy in offs) for (dx in offs) {
                        val ox = x + dx * bw
                        val oy = y + dy * bh
                        cv.drawLine(ox, oy, ox + slant, oy + cfg[1], paint)
                    }
                }
            }
            "snow" -> {
                val base = if (lightBg) Color.parseColor("#64748B") else Color.WHITE
                paint.style = Paint.Style.FILL
                val n = (area / 1500f).toInt()
                for (i in 0 until n) {
                    val x = rnd.nextFloat() * bw
                    val y = rnd.nextFloat() * bh
                    val r = 1.4f + rnd.nextFloat() * 2.4f
                    paint.color = withA(base, (a * (0.6f + 0.4f * rnd.nextFloat())).toInt())
                    for (dy in offs) for (dx in offs) {
                        cv.drawCircle(x + dx * bw, y + dy * bh, r, paint)
                    }
                }
            }
            else -> {
                // mây trôi / sương mù: các cụm mờ, lặp theo chiều ngang
                val base = if (lightBg) Color.parseColor("#64748B") else Color.WHITE
                paint.style = Paint.Style.FILL
                val fog = kind == "fog"
                val groups = if (fog) 6 else 4
                for (i in 0 until groups) {
                    val cx = (i + 0.5f) * bw / groups + (rnd.nextFloat() - 0.5f) * bw / groups * 0.4f
                    val cy = if (fog) bh * (0.45f + 0.5f * rnd.nextFloat()) else bh * (0.12f + 0.5f * rnd.nextFloat())
                    val r = if (fog) bh * 0.45f else bh * (0.22f + 0.12f * rnd.nextFloat())
                    val puffs = if (fog) 2 else 5
                    for (j in 0 until puffs) {
                        val px0 = cx + (j - puffs / 2) * r * 0.55f + shift
                        val px = ((px0 % bw) + bw) % bw
                        val py = cy + (rnd.nextFloat() - 0.5f) * r * 0.5f
                        val pr = r * (0.7f + 0.5f * rnd.nextFloat())
                        for (dx in offs) {
                            val ox = px + dx * bw
                            val peak = (a * (if (fog) 0.4f else 0.55f)).toInt()
                            paint.shader = RadialGradient(ox, py, pr, withA(base, peak), withA(base, 0), Shader.TileMode.CLAMP)
                            cv.drawCircle(ox, py, pr, paint)
                        }
                    }
                }
                paint.shader = null
            }
        }
        return bmp
    }

    /** Làm mềm cả 4 cạnh và bo góc theo bán kính widget (dùng cho mây, sương mù). */
    private fun softMask(bmp: Bitmap, radiusPx: Float, featherPx: Float) {
        val f = maxOf(featherPx, 1f)
        val w = bmp.width
        val h = bmp.height
        val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val mp = Paint(Paint.ANTI_ALIAS_FLAG)
        mp.color = Color.WHITE
        mp.maskFilter = BlurMaskFilter(f, BlurMaskFilter.Blur.NORMAL)
        val inner = RectF(f, f, w - f, h - f)
        val rr = maxOf(0f, radiusPx - f)
        Canvas(mask).drawRoundRect(inner, rr, rr, mp)
        val dp = Paint()
        dp.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        Canvas(bmp).drawBitmap(mask, 0f, 0f, dp)
        mask.recycle()
    }

    /** Làm mềm hai cạnh trái/phải (dùng cho mưa, tuyết vì chúng trượt theo chiều dọc). */
    private fun softSides(bmp: Bitmap, featherPx: Float) {
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()
        val f = minOf(maxOf(featherPx, 1f), w / 2.5f)
        val p = Paint()
        p.shader = LinearGradient(0f, 0f, w, 0f,
            intArrayOf(0x00FFFFFF, Color.WHITE, Color.WHITE, 0x00FFFFFF),
            floatArrayOf(0f, f / w, 1f - f / w, 1f), Shader.TileMode.CLAMP)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        Canvas(bmp).drawRect(0f, 0f, w, h, p)
    }

    /** Các khung hình của hiệu ứng: 4 khung (mây, sương mù) hoặc 1 khung lặp (mưa, tuyết). */
    fun frames(kind: String, w: Int, h: Int, alphaPct: Int, lightBg: Boolean, radiusPx: Float, softPct: Int): List<Bitmap> {
        val feather = minOf(w, h) * 0.28f * softPct.coerceIn(0, 100) / 100f
        if (fade(kind)) {
            val out = ArrayList<Bitmap>()
            for (i in 0 until 4) {
                val b = tile(kind, w, h, alphaPct, lightBg, w.toFloat() * i / 4f)
                softMask(b, radiusPx, feather)
                out.add(b)
            }
            return out
        }
        val b = tile(kind, w, h, alphaPct, lightBg, 0f)
        softSides(b, feather)
        return listOf(b)
    }

    /** Khung xem trước trong app: ViewFlipper chạy giống cách widget chạy. */
    fun previewView(ctx: Context, kind: String, w: Int, h: Int, alphaPct: Int, lightBg: Boolean,
                    radiusPx: Float, softPct: Int, insetPx: Int): View {
        val box = FrameLayout(ctx)
        box.setPadding(insetPx, insetPx, insetPx, insetPx)
        val flip = ViewFlipper(ctx)
        val fr = frames(kind, w, h, alphaPct, lightBg, radiusPx, softPct)
        val count = if (fade(kind)) 4 else 2
        for (i in 0 until count) {
            val iv = ImageView(ctx)
            iv.scaleType = ImageView.ScaleType.FIT_XY
            iv.setImageBitmap(fr[i % fr.size])
            flip.addView(iv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val d = durationMs(kind)
        if (fade(kind)) {
            val ain = AlphaAnimation(0f, 1f)
            ain.duration = d
            ain.interpolator = LinearInterpolator()
            val aout = AlphaAnimation(1f, 0f)
            aout.duration = d
            aout.interpolator = LinearInterpolator()
            flip.inAnimation = ain
            flip.outAnimation = aout
        } else {
            val tin = TranslateAnimation(Animation.RELATIVE_TO_SELF, 0f, Animation.RELATIVE_TO_SELF, 0f,
                Animation.RELATIVE_TO_SELF, -1f, Animation.RELATIVE_TO_SELF, 0f)
            tin.duration = d
            tin.interpolator = LinearInterpolator()
            val tout = TranslateAnimation(Animation.RELATIVE_TO_SELF, 0f, Animation.RELATIVE_TO_SELF, 0f,
                Animation.RELATIVE_TO_SELF, 0f, Animation.RELATIVE_TO_SELF, 1f)
            tout.duration = d
            tout.interpolator = LinearInterpolator()
            flip.inAnimation = tin
            flip.outAnimation = tout
        }
        flip.flipInterval = d.toInt()
        flip.startFlipping()
        box.addView(flip, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        return box
    }
}
