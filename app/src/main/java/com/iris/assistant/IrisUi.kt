package com.iris.assistant

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.View
import android.widget.*

/** Shared native design tokens for Iris, independent of the device's default widget styling. */
class IrisUi(private val context: Context) {
    val background = 0xff0c101b.toInt()
    val surface = 0xff171e2d.toInt()
    val raised = 0xff222c40.toInt()
    val border = 0xff303d55.toInt()
    val ink = 0xfff2f5fc.toInt()
    val muted = 0xffa5b3c9.toInt()
    val accent = 0xffa6b4ff.toInt()
    val mint = 0xff8be3cf.toInt()
    fun dp(n: Int) = (n * context.resources.displayMetrics.density + .5f).toInt()
    fun shape(color: Int, radius: Int = 18, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        if(stroke != null) setStroke(dp(1),stroke)
    }
    fun ripple(color: Int, radius: Int = 16, stroke: Int? = null) =
        RippleDrawable(ColorStateList.valueOf(0x22ffffff),shape(color,radius,stroke),null)
    fun column(gap: Int = 0) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        if(gap > 0) setPadding(dp(gap),dp(gap),dp(gap),dp(gap))
    }
    fun text(value: String, size: Float = 15f, color: Int = ink, bold: Boolean = false) = TextView(context).apply {
        text = value; textSize = size; setTextColor(color)
        typeface = Typeface.create("sans-serif",if(bold) Typeface.BOLD else Typeface.NORMAL)
        setLineSpacing(dp(2).toFloat(),1f)
    }
    fun button(value: String, primary: Boolean = false, onClick: () -> Unit) = Button(context).apply {
        text = value; isAllCaps = false; textSize = 14f
        typeface = Typeface.create("sans-serif-medium",Typeface.NORMAL)
        setTextColor(if(primary) this@IrisUi.background else ink)
        background = ripple(if(primary) accent else raised,14)
        minHeight = dp(48)
        setPadding(dp(14),dp(10),dp(14),dp(10))
        setOnClickListener { onClick() }
    }
    fun add(parent: LinearLayout, view: View, top: Int = 0, width: Int = -1) {
        parent.addView(view,LinearLayout.LayoutParams(width,-2).apply { topMargin = dp(top) })
    }
    fun field(hintText: String, secret: Boolean = false) = EditText(context).apply {
        hint = hintText; setTextColor(ink); setHintTextColor(muted); textSize = 15f
        inputType = if(secret) 129 else android.text.InputType.TYPE_CLASS_TEXT
        background = shape(raised,14,border)
        setPadding(dp(14),dp(12),dp(14),dp(12))
    }
    fun card() = column(18).apply { background = shape(surface,22,border) }
}
