package com.iris.assistant

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.*

/** Warm neutral surfaces and the approved Iris flame's violet accent. */
class IrisUi(private val context: Context) {
    val background = 0xfff5f4f1.toInt()
    val surface = 0xfffdfcfb.toInt()
    val raised = 0xffeeece8.toInt()
    val border = 0xffd8d5d2.toInt()
    val ink = 0xff222035.toInt()
    val muted = 0xff67636f.toInt()
    val accent = 0xff4d36c8.toInt()
    val onAccent = 0xffffffff.toInt()
    val mint = 0xff247963.toInt()
    val orange = 0xffa64413.toInt()
    fun dp(n: Int) = (n * context.resources.displayMetrics.density + .5f).toInt()
    fun systemBars(window: Window) {
        window.statusBarColor = background
        window.navigationBarColor = background
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }
    fun shape(color: Int, radius: Int = 18, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        if(stroke != null) setStroke(dp(1),stroke)
    }
    fun ripple(color: Int, radius: Int = 16, stroke: Int? = null) =
        RippleDrawable(ColorStateList.valueOf(0x224d36c8),shape(color,radius,stroke),shape(0xffffffff.toInt(),radius))
    fun column(gap: Int = 0) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        if(gap > 0) setPadding(dp(gap),dp(gap),dp(gap),dp(gap))
    }
    fun text(value: String, size: Float = 15f, color: Int = ink, bold: Boolean = false) = TextView(context).apply {
        text = value; textSize = size; setTextColor(color)
        typeface = Typeface.create(if(bold) "sans-serif-medium" else "sans-serif",Typeface.NORMAL)
        setLineSpacing(dp(2).toFloat(),1f)
    }
    fun button(value: String, primary: Boolean = false, onClick: () -> Unit) = Button(context).apply {
        text = value; isAllCaps = false; textSize = 15f
        typeface = Typeface.create("sans-serif-medium",Typeface.NORMAL)
        setTextColor(if(primary) onAccent else ink)
        background = ripple(if(primary) accent else raised,14)
        minHeight = dp(48)
        setPadding(dp(14),dp(10),dp(14),dp(10))
        setOnClickListener { onClick() }
    }
    fun add(parent: LinearLayout, view: View, top: Int = 0, width: Int = -1) {
        parent.addView(view,LinearLayout.LayoutParams(width,-2).apply { topMargin = dp(top) })
    }
    fun divider(parent: LinearLayout, top: Int = 0) {
        parent.addView(View(context).apply { setBackgroundColor(border) },LinearLayout.LayoutParams(-1,dp(1)).apply { topMargin=dp(top) })
    }
    fun field(hintText: String, secret: Boolean = false) = EditText(context).apply {
        hint = hintText; setTextColor(ink); setHintTextColor(muted); textSize = 15f
        inputType = if(secret) 129 else android.text.InputType.TYPE_CLASS_TEXT
        background = shape(surface,14,border)
        setPadding(dp(14),dp(12),dp(14),dp(12))
    }
    fun card() = column(18).apply { background = shape(surface,20,border) }
    fun icon(kind: String, color: Int = ink) = IrisGlyph(context,kind,color)
    fun iconButton(kind: String, label: String, primary: Boolean = false, onClick: () -> Unit) = FrameLayout(context).apply {
        isClickable = true; isFocusable = true; contentDescription=label
        background = ripple(if(primary) accent else surface,24,if(primary) null else border)
        addView(icon(kind,if(primary) onAccent else ink),FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER))
        accessibilityDelegate=object: View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host,info)
                info.className=Button::class.java.name
            }
        }
        setOnClickListener { onClick() }
        minimumHeight=dp(48); minimumWidth=dp(48)
    }
}
