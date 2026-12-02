package com.iris.assistant

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlin.math.*

/** Distinctive local chime using the system notification volume. */
class BellAlert(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var sound: AudioTrack? = null
    private val samples by lazy {
        val rate = 22050
        val notes = listOf(0.0 to 880.0, 0.35 to 1174.66, 1.15 to 880.0, 1.5 to 1174.66)
        ShortArray(rate * 3) { i ->
            val t = i.toDouble() / rate
            var signal = 0.0
            for ((start, freq) in notes) {
                val d = t - start
                if (d >= 0 && d < 1.2) {
                    val envelope = min(1.0,d / 0.012) * exp(-5.0*d)
                    signal += envelope * (sin(2*PI*freq*d) + 0.25*sin(2*PI*freq*2.01*d)) * 0.35
                }
            }
            (signal.coerceIn(-1.0,1.0)*Short.MAX_VALUE).toInt().toShort()
        }
    }
    fun ring(forcePreview: Boolean = false) {
        stop()
        if(!forcePreview && !CompanionPreferences(context).bellEnabled) return
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        runCatching {
            val pcm = samples
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(22050).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size*2).build()
            sound = track
            check(track.write(pcm,0,pcm.size) == pcm.size)
            track.play()
            handler.postDelayed({ stop() },3200L)
        }.onFailure { stop() }
    }
    fun stop() {
        handler.removeCallbacksAndMessages(null)
        sound?.let { track -> runCatching { track.stop() }; runCatching { track.release() } }
        sound = null
    }
}
