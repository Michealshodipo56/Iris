package com.iris.assistant

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.os.SystemClock

class DownloadMonitorService : NotificationListenerService() {
    companion object {
        @Volatile private var connected = false
        private data class Watch(val pkg: String, val label: String, val deadline: Long, val token: Long)
        @Volatile private var watch: Watch? = null
        fun arm(pkg: String, label: String, minutes: Int = 30, token: Long = 0): Boolean {
            if (!connected || pkg.isBlank() || label.isBlank()) return false
            watch = Watch(pkg,label.trim(),SystemClock.elapsedRealtime()+minutes.coerceIn(1,120)*60000L,token)
            return true
        }
        fun cancel() { watch = null }
    }
    override fun onListenerConnected() { connected = true }
    override fun onListenerDisconnected() { connected = false; cancel() }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val target = watch ?: return
        if (SystemClock.elapsedRealtime() >= target.deadline) { cancel(); return }
        if (sbn.packageName != target.pkg || sbn.isOngoing) return
        val extras = sbn.notification.extras
        val matches = listOf(Notification.EXTRA_TITLE,Notification.EXTRA_TEXT).any {
            extras.getCharSequence(it)?.toString()?.trim()?.equals(target.label,true) == true
        }
        if (matches && watch === target) {
            cancel()
            IrisService.instance?.notifyMonitoredCompletion(target.token)
        }
    }
}
