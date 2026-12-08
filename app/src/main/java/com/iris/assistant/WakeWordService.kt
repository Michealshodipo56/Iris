package com.iris.assistant

import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

/** Explicit opt-in background microphone. Detection audio is processed locally, never stored. */
class WakeWordService : Service() {
    companion object {
        private const val CHANNEL = "iris_wake_listening"
        private const val NOTIFICATION = 221
        const val START = "com.iris.assistant.WAKE_START"
        const val STOP = "com.iris.assistant.WAKE_STOP"
        private var active: WakeWordService? = null
        fun running(): Boolean = active != null
        fun pause() { active?.pauseListening() }
        fun resume() { active?.resumeListening() }
    }
    private val main = Handler(Looper.getMainLooper())
    private val config by lazy { WakeConfig(this) }
    private var manager: PorcupineManager? = null
    private var generation = 0
    private var listening = false
    private var paused = false
    private var preparing = false
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() { super.onCreate(); active = this }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if(intent?.action == STOP) { stopSelf(); return START_NOT_STICKY }
        if(intent?.action != START || !config.enabled) { stopSelf(); return START_NOT_STICKY }
        val microphoneGranted = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if(!microphoneGranted || ProviderSecrets(this).load("wake").isNullOrBlank()) {
            config.state = "Microphone permission or wake detector key missing"
            stopSelf(); return START_NOT_STICKY
        }
        if(preparing || manager != null) return START_NOT_STICKY
        createChannel()
        val notification = notification("Preparing ${config.phrase}…")
        if(Build.VERSION.SDK_INT >= 29) startForeground(NOTIFICATION,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(NOTIFICATION,notification)
        config.state = "Preparing ${config.phrase}"
        preparing = true
        prepare(++generation)
        return START_NOT_STICKY
    }
    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL,"Iris wake phrase",NotificationManager.IMPORTANCE_LOW)
            .apply { description = "Shows when Iris is listening for its wake phrase" }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
    }
    private fun notification(message: String): Notification {
        val open = PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this,1,Intent(this,WakeWordService::class.java).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.iris_icon)
            .setContentTitle("Iris wake phrase").setContentText(message).setOngoing(true).setContentIntent(open)
            .addAction(Notification.Action.Builder(null,"Stop listening",stop).build()).build()
    }
    private fun prepare(token: Int) {
        val phrase = config.phrase
        val key = ProviderSecrets(this).load("wake") ?: return
        val file = config.modelFile(this)
        Thread {
            val result = runCatching {
                if(!file.isFile || file.length() == 0L) {
                    val temporary = java.io.File(filesDir,file.name + ".tmp")
                    try {
                        Porcupine.trainWakeWordFromPhrase(key,temporary.absolutePath,"en",phrase)
                        require(temporary.isFile && temporary.length() > 0L) { "Wake model was empty" }
                        require(temporary.renameTo(file)) { "Wake model could not be saved" }
                    } finally { temporary.delete() }
                }
                file.absolutePath
            }
            main.post {
                if(token != generation || active !== this) return@post
                preparing = false
                result.fold({ path ->
                    runCatching {
                        manager = PorcupineManager.Builder().setAccessKey(key)
                            .setKeywordPaths(arrayOf(path)).build(this) { _ -> onDetected() }
                        resumeListening()
                    }.onFailure { fail("Wake detector could not start") }
                }, { fail("Wake phrase model unavailable: check detector key or network") })
            }
        }.start()
    }
    private fun onDetected() {
        main.post {
            if(!listening || paused || active !== this) return@post
            val lock = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            if(lock.isKeyguardLocked || IrisService.instance == null) return@post
            pauseListening()
            IrisService.instance?.startVoiceFromWake()
        }
    }
    private fun pauseListening() {
        paused = true
        if(listening) runCatching { manager?.stop() }
        listening = false
        if(active === this) { config.state = "Paused for voice input"; notifyState("Paused for voice input") }
    }
    private fun resumeListening() {
        if(active !== this || !config.enabled || manager == null || listening) return
        paused = false
        runCatching { manager?.start(); listening = true; config.state = "Listening for ${config.phrase}"; notifyState(config.state) }
            .onFailure { fail("Wake microphone unavailable") }
    }
    private fun notifyState(message: String) {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIFICATION,notification(message))
    }
    private fun fail(reason: String) { config.state = reason; stopSelf() }
    override fun onDestroy() {
        generation++
        if(listening) runCatching { manager?.stop() }
        runCatching { manager?.delete() }
        manager = null; listening = false
        if(active === this) active = null
        config.enabled = false
        if(config.state.startsWith("Listening") || config.state.startsWith("Paused") || config.state.startsWith("Preparing")) config.state = "Off"
        super.onDestroy()
    }
}
