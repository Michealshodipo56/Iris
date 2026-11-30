package com.iris.assistant

import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/** Watches an explicitly selected foreground app for an exact completion label. */
class ScreenMonitor(private val screen: ScreenController, private val result: (String) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var generation = 0L
    fun stop() { generation++; handler.removeCallbacksAndMessages(null) }
    fun start(packageName: String, completionLabel: String, minutes: Int = 30) {
        require(packageName.isNotBlank() && completionLabel.isNotBlank())
        stop()
        val token = generation
        val deadline = SystemClock.elapsedRealtime() + minutes.coerceIn(1,120)*60000L
        var seenAbsent = false
        var consecutive = 0
        fun poll() {
            if (token != generation) return
            if (SystemClock.elapsedRealtime() >= deadline) {
                stop(); result("Monitoring timed out"); return
            }
            val snapshot = screen.observe()
            if (snapshot?.packageName == packageName) {
                val found = snapshot.elements.any { !it.editable && it.label.trim().equals(completionLabel.trim(),true) }
                if (!found) { seenAbsent = true; consecutive = 0 }
                else if (seenAbsent) consecutive++
                if (consecutive >= 2) { stop(); result("Monitored completion label detected"); return }
            } else consecutive = 0
            handler.postDelayed({ poll() },3000)
        }
        poll()
    }
}
