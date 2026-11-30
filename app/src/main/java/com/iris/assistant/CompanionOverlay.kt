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
    private var mood = RobotView.Mood.IDLE
    fun setMood(value: RobotView.Mood) { mood = value; (view as? RobotView)?.mood = value }
    private var view: android.view.View? = null
    private var x = 12
    private var y = 180
    private fun params(focus: Boolean) = WindowManager.LayoutParams(-2, -2,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        if (focus) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.LEFT; this.x = this@CompanionOverlay.x; this.y = this@CompanionOverlay.y }
    fun hide() { view?.let { runCatching { wm.removeView(it) } }; view = null }
    fun show() {
        hide()
        val b = RobotView(context).apply { mood = this@CompanionOverlay.mood; setOnClickListener { expand() } }
        val lp = params(false)
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        b.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = x; oy = y; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(e.rawX-sx)+abs(e.rawY-sy)>12) moved = true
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
        hide()
        val panel = LinearLayout(context).apply { orientation=LinearLayout.VERTICAL; setPadding(20,20,20,20); setBackgroundColor(0xffe9edf5.toInt()) }
        panel.addView(TextView(context).apply { text=message; setTextColor(0xff17223b.toInt()); maxWidth=600 })
        panel.addView(Button(context).apply { text=yes; setOnClickListener { show(); accept() } })
        panel.addView(Button(context).apply { text=no; setOnClickListener { show(); reject() } })
        wm.addView(panel,params(false).apply { gravity=Gravity.CENTER; x=0; y=0 }); view=panel
    }
    private fun expand() {
        hide()
        val panel = LinearLayout(context).apply { orientation=LinearLayout.VERTICAL; setPadding(20,20,20,20); setBackgroundColor(0xffe9edf5.toInt()) }
        val title = TextView(context).apply { text="Iris — command panel"; setTextColor(0xff17223b.toInt()) }
        val input = EditText(context).apply { hint="What should I do?"; minWidth=240; maxLines=4 }
        panel.addView(title)
        panel.addView(TextView(context).apply { text=progress(); setTextColor(0xff17223b.toInt()); maxWidth=600; maxLines=8 })
        panel.addView(input)
        panel.addView(Button(context).apply { text="Submit"; setOnClickListener { val command=input.text.toString().trim(); if(command.isNotEmpty()) { show(); submit(command) } } })
        panel.addView(Button(context).apply { text="Microphone"; setOnClickListener {
            show()
            runCatching { context.startActivity(android.content.Intent(context, VoiceActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        } })
        panel.addView(Button(context).apply { text="Stop task"; setOnClickListener { stopTask(); show() } })
        panel.addView(Button(context).apply { text="Collapse"; setOnClickListener { show() } })
        wm.addView(panel,params(true).apply { gravity=Gravity.CENTER; x=0; y=0 }); view=panel
    }
}
