package com.example.vnwidget

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

object Pal {
    val BG = Color.parseColor("#F1F5F9")
    val CARD = Color.WHITE
    val BORDER = Color.parseColor("#E2E8F0")
    val INDIGO = Color.parseColor("#4F46E5")
    val INDIGO_L = Color.parseColor("#EEF2FF")
    val DARK = Color.parseColor("#0F172A")
    val SUB = Color.parseColor("#64748B")
    val GREEN = Color.parseColor("#047857")
    val GREEN_L = Color.parseColor("#ECFDF5")
    val RED = Color.parseColor("#E11D48")
    val RED_L = Color.parseColor("#FFF1F2")
    val ORANGE = Color.parseColor("#F97316")
    val AMBER = Color.parseColor("#92400E")
    val AMBER_L = Color.parseColor("#FFFBEB")
    val FIELD = Color.parseColor("#F8FAFC")
    val LINE = Color.parseColor("#CBD5E1")
}

/** Adapter có màu chữ rõ ràng (một số máy/chủ đề làm chữ Spinner bị trắng trên nền trắng). */
class DarkAdapter(ctx: Context, items: List<String>) :
    ArrayAdapter<String>(ctx, android.R.layout.simple_spinner_item, items) {
    init {
        setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = super.getView(position, convertView, parent) as TextView
        v.setTextColor(Pal.DARK)
        v.textSize = 14f
        return v
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = super.getDropDownView(position, convertView, parent) as TextView
        v.setTextColor(Pal.DARK)
        v.setBackgroundColor(Color.WHITE)
        v.textSize = 14f
        return v
    }
}

class Ui(val ctx: Context) {
    val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    fun dp(v: Int): Int = (v * ctx.resources.displayMetrics.density + 0.5f).toInt()

    fun rect(fill: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(fill)
        g.cornerRadius = dp(radiusDp).toFloat()
        if (strokeDp > 0) g.setStroke(dp(strokeDp), strokeColor)
        return g
    }

    fun oval(fill: Int): GradientDrawable {
        val g = GradientDrawable()
        g.shape = GradientDrawable.OVAL
        g.setColor(fill)
        return g
    }

    fun gradient(c1: Int, c2: Int, radiusDp: Int): GradientDrawable {
        val g = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2))
        g.cornerRadius = dp(radiusDp).toFloat()
        return g
    }

    fun col(): LinearLayout {
        val l = LinearLayout(ctx)
        l.orientation = LinearLayout.VERTICAL
        return l
    }

    fun row(): LinearLayout {
        val l = LinearLayout(ctx)
        l.orientation = LinearLayout.HORIZONTAL
        l.isBaselineAligned = false
        return l
    }

    /** Ô chọn (Spinner) có nền bo góc và chữ đen rõ ràng. */
    fun spinner(options: List<String>): Spinner {
        val sp = Spinner(ctx)
        sp.adapter = DarkAdapter(ctx, options)
        sp.background = rect(Pal.FIELD, 12, Pal.LINE, 1)
        sp.setPadding(dp(8), dp(8), dp(8), dp(8))
        sp.setPopupBackgroundDrawable(rect(Color.WHITE, 12, Pal.BORDER, 1))
        return sp
    }

    fun params(w: Int, h: Int, weight: Float = 0f, top: Int = 0, bottom: Int = 0, left: Int = 0, right: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(w, h, weight)
        p.setMargins(dp(left), dp(top), dp(right), dp(bottom))
        return p
    }

    fun <T : View> put(parent: LinearLayout, v: T, top: Int = 0): T {
        parent.addView(v, params(MATCH, WRAP, 0f, top))
        return v
    }

    fun tv(text: CharSequence, size: Float = 13f, color: Int = Pal.DARK, bold: Boolean = false, center: Boolean = false): TextView {
        val t = TextView(ctx)
        t.text = text
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        if (center) t.gravity = Gravity.CENTER_HORIZONTAL
        return t
    }

    fun card(parent: LinearLayout): LinearLayout {
        val c = col()
        c.background = rect(Pal.CARD, 22, Pal.BORDER, 1)
        c.setPadding(dp(14), dp(14), dp(14), dp(14))
        parent.addView(c, params(MATCH, WRAP, 0f, 0, 12))
        return c
    }

    fun btn(label: String, bg: Int, fg: Int = Color.WHITE, onClick: () -> Unit): Button {
        val b = Button(ctx)
        b.text = label
        b.isAllCaps = false
        b.setTextColor(fg)
        b.textSize = 13f
        b.setTypeface(b.typeface, Typeface.BOLD)
        b.background = rect(bg, 14)
        b.stateListAnimator = null
        b.setOnClickListener { onClick() }
        return b
    }

    fun input(def: String, number: Boolean = true): EditText {
        val e = EditText(ctx)
        e.setText(def)
        e.gravity = Gravity.CENTER
        e.textSize = 15f
        e.setTextColor(Pal.DARK)
        e.background = rect(Pal.FIELD, 12, Pal.LINE, 1)
        e.setPadding(dp(8), dp(10), dp(8), dp(10))
        if (number) e.inputType = InputType.TYPE_CLASS_NUMBER
        return e
    }

    fun threeInputs(parent: LinearLayout, a: EditText, b: EditText, c: EditText, top: Int = 8) {
        val r = row()
        r.addView(a, params(0, WRAP, 1f, right = 6))
        r.addView(b, params(0, WRAP, 1f, right = 6))
        r.addView(c, params(0, WRAP, 1f))
        put(parent, r, top)
    }

    fun toast(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }
}
