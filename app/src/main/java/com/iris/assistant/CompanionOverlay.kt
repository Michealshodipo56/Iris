package com.iris.assistant

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class CompanionOverlay(private val context: Context, private val submit: (String) -> Unit, private val stopTask: () -> Unit, private val progress: () -> String = { "No AI task" }) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var moodLabel: TextView? = null
    private var progressLabel: TextView? = null
    private val refresh = object : Runnable {
        override fun run() {
            val label = progressLabel ?: return
            val latest = progress()
            if (label.text.toString() != latest) label.text = latest
            handler.postDelayed(this,1000L)
        }
    }
    private fun dp(value: Int) = (value*density).toInt()
    private fun rounded(color: Int, radius: Int, stroke: Int? = null) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1),stroke)
        }
    private fun panel() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18),dp(16),dp(18),dp(12))
        background = rounded(0xfff7f9fc.toInt(),22,0xffd6e0ea.toInt())
    }
    private fun caption(value: String, size: Float = 14f) = TextView(context).apply {
        text = value; textSize = size; setTextColor(0xff26384e.toInt())
        setPadding(0,dp(5),0,dp(7))
    }
    private fun actionButton(value: String, primary: Boolean, run: () -> Unit) =
        Button(context).apply {
            text = value; isAllCaps = false; textSize = 14f
            setTextColor(if(primary) 0xffffffff.toInt() else 0xff26384e.toInt())
            background = rounded(if(primary) 0xff26384e.toInt() else 0xffe4eaf2.toInt(),12)
            minHeight=dp(44)
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(7) }
            setOnClickListener { run() }
        }
    private fun present(panel: LinearLayout, focus: Boolean) {
        val dm=context.resources.displayMetrics
        val maxHeight = (dm.heightPixels * 0.72f).toInt().coerceAtLeast(1)
        val scroll=object : android.widget.ScrollView(context) {
            override fun onMeasure(widthMeasureSpec: Int,heightMeasureSpec: Int) {
                val requested = android.view.View.MeasureSpec.getSize(heightMeasureSpec)
                val limit = if (requested > 0) minOf(requested,maxHeight) else maxHeight
                super.onMeasure(widthMeasureSpec,android.view.View.MeasureSpec.makeMeasureSpec(limit,android.view.View.MeasureSpec.AT_MOST))
            }
        }.apply {
            isFillViewport=false
            addView(panel,android.widget.FrameLayout.LayoutParams(-1,-2))
        }
        val lp=params(focus).apply {
            gravity=Gravity.CENTER; x=0; y=0
            width=minOf(dp(360),(dm.widthPixels-dp(24)).coerceAtLeast(1))
            height=-2
            softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        wm.addView(scroll,lp); view=scroll
    }
    private var mood = RobotView.Mood.IDLE
    fun setMood(value: RobotView.Mood) {
        mood = value
        (view as? RobotView)?.mood = value
        moodLabel?.text = moodText()
    }
    private fun moodText() = mood.name.lowercase().replaceFirstChar { it.uppercase() }
    private data class Decision(val message: String,val yes: String,val no: String,val accept: () -> Unit,val reject: () -> Unit)
    private var pendingDecision: Decision? = null
    private var view: android.view.View? = null
    private var x = 12
    private var y = 180
    private fun params(focus: Boolean) = WindowManager.LayoutParams(-2, -2,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        if (focus) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.LEFT; this.x = this@CompanionOverlay.x; this.y = this@CompanionOverlay.y }
    fun hide() { pendingDecision = null; detach() }
    private fun detach() {
        handler.removeCallbacks(refresh)
        moodLabel = null; progressLabel = null
        view?.let { runCatching { wm.removeView(it) } }; view = null
    }
    fun show() {
        pendingDecision = null
        renderRobot()
    }
    private fun renderRobot() {
        detach()
        val b = RobotView(context).apply {
            mood = this@CompanionOverlay.mood
            setOnClickListener { pendingDecision?.let { renderDecision(it) } ?: expand() }
        }
        val dm = context.resources.displayMetrics
        x = x.coerceIn(0,(dm.widthPixels-dp(72)).coerceAtLeast(0))
        y = y.coerceIn(0,(dm.heightPixels-dp(72)).coerceAtLeast(0))
        val lp = params(false)
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        b.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = x; oy = y; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(e.rawX-sx)+abs(e.rawY-sy)>android.view.ViewConfiguration.get(context).scaledTouchSlop) moved = true
                    if (moved) {
                        val dm = context.resources.displayMetrics
                        x = (ox+e.rawX-sx).toInt().coerceIn(0,(dm.widthPixels-v.width).coerceAtLeast(0))
                        y = (oy+e.rawY-sy).toInt().coerceIn(0,(dm.heightPixels-v.height).coerceAtLeast(0))
                        lp.x=x; lp.y=y; wm.updateViewLayout(v,lp)
                    }; true
                }
                MotionEvent.ACTION_UP -> { if (!moved) v.performClick(); true }
                else -> true
            }
        }
        wm.addView(b,lp); view=b
    }
    fun confirmAction(description: String, approve: () -> Unit, reject: () -> Unit) {
        decision(description, "Approve", "Cancel", approve, reject)
    }
    fun verifyAction(result: (Boolean) -> Unit) {
        decision("Did the previous action achieve its intended result?", "Yes", "No", { result(true) }, { result(false) })
    }
    private fun decision(message: String, yes: String, no: String, accept: () -> Unit, reject: () -> Unit) {
        val request = Decision(message,yes,no,accept,reject)
        pendingDecision = request
        renderDecision(request)
    }
    private fun renderDecision(request: Decision) {
        if (pendingDecision !== request) return
        detach()
        val panel=panel()
        panel.addView(caption("Iris • Your attention",18f))
        panel.addView(caption(request.message).apply { setTextIsSelectable(true) })
        panel.addView(actionButton("Review underlying screen",false) {
            if (pendingDecision === request) renderRobot()
        })
        panel.addView(actionButton(request.yes,true) {
            if (pendingDecision === request) { show(); request.accept() }
        })
        panel.addView(actionButton(request.no,false) {
            if (pendingDecision === request) { show(); request.reject() }
        })
        present(panel,false)
    }
    private fun expand() {
        hide()
        val panel=panel()
        panel.addView(caption("Iris",23f))
        moodLabel = caption(moodText(),13f).also { panel.addView(it) }
        progressLabel = caption(progress(),12f).apply { setTextIsSelectable(true) }.also { panel.addView(it) }
        val input=EditText(context).apply {
            hint="What should I do?"
            textSize=16f
            minLines=2; maxLines=4
            filters = arrayOf(android.text.InputFilter.LengthFilter(10000))
            setPadding(dp(12),dp(10),dp(12),dp(10))
            background=rounded(0xffffffff.toInt(),12,0xffd6e0ea.toInt())
        }
        panel.addView(input)
        panel.addView(actionButton("Run task",true) {
            val command=input.text.toString().trim()
            if(command.isNotEmpty()) { show(); submit(command) }
        })
        panel.addView(actionButton("Speak a command",false) {
            show()
            runCatching { context.startActivity(android.content.Intent(context, VoiceActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        })
        panel.addView(actionButton("Stop current task",false) { stopTask(); show() })
        panel.addView(actionButton("Collapse",false) { show() })
        present(panel,true)
        handler.post(refresh)
    }
}
