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

class CompanionOverlay(private val context: Context, private val submit: (String) -> Unit, private val stopTask: () -> Unit, private val startVoice: () -> Unit, private val onUnavailable: () -> Unit = {}, private val progress: () -> String = { "No AI task" }) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val ui = IrisUi(context)
    private val preferences = CompanionPreferences(context)
    private val draft = CommandDraft()
    fun clearDraft() { draft.clear() }
    private val density = context.resources.displayMetrics.density
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    var attachmentFailed = false
        private set
    private var restorePanel: (() -> Unit)? = null
    private fun attach(content: android.view.View, params: WindowManager.LayoutParams) {
        runCatching { wm.addView(content,params) }.fold({
            view=content; attachmentFailed=false
        }, {
            view=null; attachmentFailed=true; onUnavailable()
        })
    }
    private var moodLabel: TextView? = null
    private var progressLabel: TextView? = null
    private var progressSection: LinearLayout? = null
    private var stopButton: android.view.View? = null
    private var expandedFlame: RobotView? = null
    private val refresh = object : Runnable {
        override fun run() {
            val label = progressLabel ?: return
            val latest = progress()
            if (label.text.toString() != latest) label.text = latest
            refreshActivity(latest)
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
        background = rounded(ui.surface,26,ui.border)
    }
    private fun caption(value: String, size: Float = 14f) = TextView(context).apply {
        text = value; textSize = size; setTextColor(ui.ink)
        setPadding(0,dp(5),0,dp(7))
    }
    private fun actionButton(value: String, primary: Boolean, run: () -> Unit) =
        Button(context).apply {
            text = value; isAllCaps = false; textSize = 14f
            setTextColor(if(primary) ui.onAccent else ui.ink)
            background = ui.ripple(if(primary) ui.accent else ui.raised,16)
            minHeight=dp(44)
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(7) }
            setOnClickListener { run() }
        }
    private fun present(panel: LinearLayout, focus: Boolean, bottomSheet: Boolean = false) {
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
            gravity=if(focus) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.CENTER; x=0; y=if(focus && !bottomSheet) dp(20) else 0
            width=if(bottomSheet) minOf(dp(520),dm.widthPixels.coerceAtLeast(1)) else minOf(dp(360),(dm.widthPixels-dp(24)).coerceAtLeast(1))
            height=-2
            softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
        }
        attach(scroll,lp)
    }
    private var mood = RobotView.Mood.IDLE
    fun setMood(value: RobotView.Mood) {
        mood = value
        (view as? RobotView)?.mood = value
        moodLabel?.text = moodText()
        expandedFlame?.mood = value
        if(progressLabel != null) refreshActivity(progress())
    }
    private fun moodText() = when(mood) {
        RobotView.Mood.IDLE -> "Ready for a request"
        RobotView.Mood.WORKING -> "Working"
        RobotView.Mood.WAITING -> "Your attention is needed"
        RobotView.Mood.DONE -> "Completed"
        RobotView.Mood.BLOCKED -> "Needs attention"
    }
    private fun refreshActivity(latest: String) {
        val active = mood==RobotView.Mood.WORKING || mood==RobotView.Mood.WAITING
        val meaningful = latest.lineSequence().any { line ->
            line.isNotBlank() && line.trim() !in setOf("Ready","Ready for a request","No AI task")
        }
        progressSection?.visibility = if(active || meaningful || mood==RobotView.Mood.DONE || mood==RobotView.Mood.BLOCKED) android.view.View.VISIBLE else android.view.View.GONE
        stopButton?.visibility = if(active || meaningful) android.view.View.VISIBLE else android.view.View.GONE
    }
    private var view: android.view.View? = null
    private var x = (context.resources.displayMetrics.widthPixels-dp(84)).coerceAtLeast(0)
    private var y = dp(180)
    private fun params(focus: Boolean) = WindowManager.LayoutParams(-2, -2,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        if (focus) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.LEFT; this.x = this@CompanionOverlay.x; this.y = this@CompanionOverlay.y }
    fun hide() {
        handler.removeCallbacks(refresh)
        restorePanel=null
        moodLabel = null; progressLabel = null; progressSection = null; stopButton = null; expandedFlame=null
        view?.let { runCatching { wm.removeView(it) } }; view = null
    }
    fun showIfHidden() { if(view == null) show() }
    fun refreshAppearance() { val restore=restorePanel; if (restore != null) restore() else if(view != null) show() }
    fun show() {
        hide()
        val b = RobotView(context,animate=preferences.animate,sizeDp=preferences.sizeDp).apply { mood = this@CompanionOverlay.mood; setOnClickListener { expand() } }
        val dm = context.resources.displayMetrics
        val size = dp(preferences.sizeDp)
        val position = CompanionPlacement.restore(preferences.position(),dm.widthPixels,dm.heightPixels,size)
        x = position.x; y = position.y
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
                        lp.x=x; lp.y=y
                        runCatching { wm.updateViewLayout(v,lp) }.onFailure { hide(); attachmentFailed=true; onUnavailable() }
                    }; true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) v.performClick()
                    else {
                        val screen = context.resources.displayMetrics
                        preferences.savePosition(CompanionPlacement.save(x,y,screen.widthPixels,screen.heightPixels,size))
                    }; true
                }
                MotionEvent.ACTION_CANCEL -> {
                    val screen = context.resources.displayMetrics
                    preferences.savePosition(CompanionPlacement.save(x,y,screen.widthPixels,screen.heightPixels,size)); true
                }
                else -> true
            }
        }
        attach(b,lp)
    }
    fun confirmAction(description: String, approve: () -> Unit, reject: () -> Unit) {
        decision(description, "Approve", "Cancel", approve, reject)
    }
    fun verifyAction(result: (Boolean) -> Unit) {
        decision("Did the previous action achieve its intended result?", "Yes", "No", { result(true) }, { result(false) })
    }
    private fun decision(message: String, yes: String, no: String, accept: () -> Unit, reject: () -> Unit) {
        hide()
        restorePanel={ decision(message,yes,no,accept,reject) }
        var decided=false
        val panel=panel()
        panel.addView(ui.text("Your attention",20f,ui.ink,true))
        panel.addView(ui.text("Review the next step before Iris proceeds.",13f,ui.muted))
        panel.addView(caption(message))
        panel.addView(actionButton(yes,true) { if (!decided) { decided=true; show(); accept() } })
        panel.addView(actionButton(no,false) { if (!decided) { decided=true; show(); reject() } })
        present(panel,false)
    }
    /** App discovery stays on the device; selection is an explicit user-directed launch. */
    fun chooseApplication(apps: List<AppLauncher.App>, initialQuery: String = "", select: (AppLauncher.App) -> Unit) {
        hide()
        val panel=panel()
        panel.addView(ui.text("Choose an app",20f,ui.ink,true))
        panel.addView(caption("Select the exact app Iris should open. App names stay on your phone."))
        var chosen=false
        val query=ui.field("Search apps or package names").apply { isSaveEnabled=false; setText(initialQuery) }
        restorePanel={ chooseApplication(apps,query.text.toString(),select) }
        panel.addView(query)
        val count=caption("")
        panel.addView(count)
        val choices=ui.column()
        panel.addView(choices)
        fun render() {
            choices.removeAllViews()
            val term=query.text.toString().trim()
            val matches=apps.filter { it.name.contains(term,true) || it.packageName.contains(term,true) }
                .distinctBy { it.packageName }
            count.text=if(matches.isEmpty()) "No matching app. Change the search or cancel."
                else "${matches.size} matching apps" + if(matches.size > 40) " · Refine your search to see more" else ""
            matches.take(40).forEach { app ->
                choices.addView(actionButton(app.name + "\n" + app.packageName,false) { if (!chosen) { chosen=true; show(); select(app) } })
            }
        }
        query.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?,start: Int,count: Int,after: Int) {}
            override fun onTextChanged(s: CharSequence?,start: Int,before: Int,count: Int) { render() }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        render()
        panel.addView(actionButton("Cancel",false) { show() })
        present(panel,true)
        panel.isFocusableInTouchMode=true
        panel.requestFocus()
    }
    fun openPanel() { expand() }
    private fun expand() {
        hide()
        restorePanel={ expand() }
        val panel=panel().apply {
            isFocusableInTouchMode=true
            setPadding(dp(20),dp(9),dp(20),dp(18))
            background=android.graphics.drawable.GradientDrawable().apply {
                setColor(ui.surface)
                cornerRadii=floatArrayOf(dp(25).toFloat(),dp(25).toFloat(),dp(25).toFloat(),dp(25).toFloat(),0f,0f,0f,0f)
                setStroke(dp(1),ui.border)
            }
        }
        panel.addView(android.view.View(context).apply {
            background=ui.shape(ui.border,8)
            importantForAccessibility=android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
        },LinearLayout.LayoutParams(dp(42),dp(5)).apply { gravity=Gravity.CENTER_HORIZONTAL; bottomMargin=dp(10) })
        val header=LinearLayout(context).apply { gravity=Gravity.CENTER_VERTICAL }
        val flame=RobotView(context,animate=preferences.animate,sizeDp=46).apply { isClickable=false; mood=this@CompanionOverlay.mood; contentDescription="Iris flame" }
        expandedFlame=flame
        header.addView(flame,LinearLayout.LayoutParams(dp(42),dp(48)))
        header.addView(ui.text("Iris",20f,ui.ink,true),LinearLayout.LayoutParams(0,-2,1f))
        header.addView(ui.iconButton("close","Close Iris panel") { show() },LinearLayout.LayoutParams(dp(48),dp(48)))
        panel.addView(header)
        ui.add(panel,ui.text("How can I help?",24f,ui.ink,true),8)
        val input=ui.field("Ask Iris…").apply {
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines=1; maxLines=4; minHeight=dp(50)
            filters=arrayOf(android.text.InputFilter.LengthFilter(CommandDraft.MAX_LENGTH))
            isSaveEnabled=false
            setText(draft.text)
            setSelection(text.length)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?,start: Int,count: Int,after: Int) {}
                override fun onTextChanged(s: CharSequence?,start: Int,before: Int,count: Int) { draft.update(s?.toString().orEmpty()) }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        val actions=LinearLayout(context).apply { gravity=Gravity.CENTER_VERTICAL }
        actions.addView(input,LinearLayout.LayoutParams(0,-2,1f))
        actions.addView(ui.iconButton("mic","Speak to Iris") {
            show()
            startVoice()
        },LinearLayout.LayoutParams(dp(48),dp(48)).apply { marginStart=dp(6) })
        val send=ui.iconButton("send","Send request",true) {
            draft.consume()?.let { command -> show(); submit(command) }
        }.apply { isEnabled=draft.text.isNotBlank(); alpha=if(isEnabled)1f else .45f }
        actions.addView(send,LinearLayout.LayoutParams(dp(48),dp(48)).apply { marginStart=dp(6) })
        ui.add(panel,actions,12)
        val statusRow=LinearLayout(context).apply { gravity=Gravity.CENTER_VERTICAL; minimumHeight=dp(36) }
        statusRow.addView(ui.icon("wave",ui.orange),LinearLayout.LayoutParams(dp(19),dp(20)).apply { marginEnd=dp(8) })
        moodLabel=ui.text(moodText(),13f,ui.muted).also { statusRow.addView(it,LinearLayout.LayoutParams(0,-2,1f)) }
        val clear=ui.text("Clear",13f,ui.accent,true).apply {
            contentDescription="Clear draft"; gravity=Gravity.CENTER
            minimumWidth=dp(48); minimumHeight=dp(48)
            isClickable=true; isFocusable=true
            background=ui.ripple(ui.surface,10)
            visibility=if(draft.text.isBlank())android.view.View.GONE else android.view.View.VISIBLE
            setOnClickListener { input.text.clear() }
        }
        statusRow.addView(clear)
        ui.add(panel,statusRow,5)
        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?,start: Int,count: Int,after: Int) {}
            override fun onTextChanged(s: CharSequence?,start: Int,before: Int,count: Int) {
                send.isEnabled=!s.isNullOrBlank(); send.alpha=if(send.isEnabled)1f else .45f
                clear.visibility=if(send.isEnabled)android.view.View.VISIBLE else android.view.View.GONE
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        val resultCard=ui.column(10).apply { background=ui.shape(ui.background,12) }
        progressSection=resultCard
        ui.add(resultCard,ui.text("Activity",12f,ui.muted,true))
        progressLabel=ui.text(progress(),13f,ui.ink).apply { setTextIsSelectable(true) }.also { ui.add(resultCard,it,4) }
        ui.add(panel,resultCard,5)
        stopButton=ui.button("Stop current task") { stopTask(); show() }.also { ui.add(panel,it,8) }
        refreshActivity(progress())
        present(panel,true,bottomSheet=true)
        panel.requestFocus()
        handler.post(refresh)
    }
}
