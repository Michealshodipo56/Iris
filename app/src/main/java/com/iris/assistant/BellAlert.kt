package com.iris.assistant

import android.content.Context
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper

/** Local attention signal; respects system notification volume and silent mode. */
class BellAlert(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var sound: android.media.Ringtone? = null
    fun ring() {
        stop()
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            sound = RingtoneManager.getRingtone(context, uri)
            sound?.play()
            handler.postDelayed({ stop() }, 5000L)
        }
    }
    fun stop() {
        handler.removeCallbacksAndMessages(null)
        runCatching { sound?.stop() }
        sound = null
    }
}
