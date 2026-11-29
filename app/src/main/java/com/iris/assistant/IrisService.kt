package com.iris.assistant

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo as Node
import android.view.WindowManager
import android.view.Gravity
import android.graphics.PixelFormat
import android.widget.Button
import android.widget.Toast

class IrisService : AccessibilityService() {
    companion object { var instance: IrisService? = null; private set }
    private val handler = Handler(Looper.getMainLooper())
    private var policy = Supervisor()
    private var prompt = ""
    private var active = false
    private var deadline = 0L
    private var overlay: Button? = null
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val tick = object : Runnable {
        override fun run() {
            if (!active) return
            try { inspect() } catch (_: Exception) { stop("Inspection failed") }
            if (active) handler.postDelayed(this, 3000)
        }
    }
    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { stop("Interrupted") }
    override fun onDestroy() { stop("Service ended"); instance = null; super.onDestroy() }
    fun arm(value: String) {
        stop("")
        prompt = value.take(1500)
        policy = Supervisor()
        deadline = SystemClock.elapsedRealtime() + 30 * 60_000L
        active = true
        val b = Button(this).apply { text = "Iris: start in this chat"; setOnClickListener {
            text = "Iris: STOP"; setOnClickListener { stop("Stopped by user") }
            handler.post(tick)
        } }
        try {
            wm.addView(b, WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.END })
            overlay = b
            handler.postDelayed({ if (active && SystemClock.elapsedRealtime() >= deadline) stop("Session expired") }, 30 * 60_000L)
        } catch (_: Exception) { stop("Unable to show stop control") }
    }
    fun stop(reason: String) {
        active = false
        handler.removeCallbacksAndMessages(null)
        overlay?.let { runCatching { wm.removeView(it) } }
        overlay = null
        if (reason.isNotBlank()) Toast.makeText(this,reason,Toast.LENGTH_SHORT).show()
    }
    private fun flatten(root: Node): List<Node> {
        val out = mutableListOf<Node>()
        val queue = java.util.ArrayDeque<Node>()
        queue.add(root)
        while (queue.isNotEmpty() && out.size < 1500) {
            val n = queue.removeFirst(); out.add(n)
            for (i in 0 until n.childCount) n.getChild(i)?.let { queue.add(it) }
        }
        return out
    }
    private fun label(n: Node) = (n.contentDescription ?: n.text ?: "").toString().trim().lowercase()
    private fun inspect() {
        val now = SystemClock.elapsedRealtime()
        if (now >= deadline || policy.exhausted()) { stop("Session limit reached"); return }
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != "com.openai.chatgpt") { stop("ChatGPT no longer active"); return }
        val nodes = flatten(root).filter { it.isVisibleToUser }
        val labels = nodes.map(::label)
        if (labels.any { it.contains("rate limit") || it.contains("usage limit") || it.contains("try again later") || it.contains("limit reached") || it.contains("iris_done") || it.contains("iris_blocked") }) { stop("Completion, blocker or service limit detected"); return }
        val busy = labels.any { it == "stop generating" || it == "stop response" || it == "stop streaming" || it == "stop" }
        val inputs = nodes.filter { it.isEditable && !it.isPassword && it.isEnabled }
        val field = inputs.singleOrNull()
        val ready = !busy && field != null && field.text.isNullOrBlank()
        val fingerprint = nodes.filter { !it.isEditable && !it.isPassword }.mapNotNull { it.text?.toString() }.joinToString("|").takeLast(16000)
        if (!policy.eligible(now,fingerprint,ready)) return
        val input = field ?: return
        val args = Bundle().apply { putCharSequence(Node.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,prompt) }
        if (!input.performAction(Node.ACTION_SET_TEXT,args)) { stop("Cannot enter continuation"); return }
        handler.postDelayed({
            if (!active) return@postDelayed
            val current = rootInActiveWindow
            if (current?.packageName?.toString() != "com.openai.chatgpt") { stop("App changed"); return@postDelayed }
            val fresh = flatten(current)
            val draft = fresh.singleOrNull { it.isEditable && !it.isPassword && it.isVisibleToUser }
            val send = fresh.singleOrNull { it.isVisibleToUser && it.isEnabled && it.isClickable && label(it) in setOf("send","send message","send prompt") }
            if (draft?.text?.toString() != prompt || send == null || !send.performAction(Node.ACTION_CLICK)) { stop("Send control uncertain; review draft"); return@postDelayed }
            policy.record(SystemClock.elapsedRealtime(),fingerprint)
            overlay?.text = "Iris: STOP (" + policy.sent + "/10)"
        },500)
    }
}
