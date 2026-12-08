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
    private val supervisorHandler = Handler(Looper.getMainLooper())
    private val commandFence = SessionFence()
    private val voiceRequests = VoiceRequestGate()
    private var receiverRegistered = false
    private fun deviceAvailable(): Boolean {
        val keyguard = getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager
        val power = getSystemService(POWER_SERVICE) as android.os.PowerManager
        return !keyguard.isKeyguardLocked && power.isInteractive
    }
    private val screenOffReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            if (intent?.action == android.content.Intent.ACTION_USER_PRESENT || intent?.action == android.content.Intent.ACTION_SCREEN_ON) {
                handler.postDelayed({
                    if (instance === this@IrisService && deviceAvailable()) companionOverlay?.showIfHidden()
                },350L)
                return
            }
            if (intent?.action != android.content.Intent.ACTION_SCREEN_OFF) return
            commandFence.advance()
            voiceRequests.clear()
            val wasInteractive = active || plannerSession?.isActive() == true
            plannerSession?.cancel()
            expectedScroll = null; matchedScroll = false
            stop(if (active) "Device screen off; session stopped" else "")
            companionOverlay?.clearDraft()
            companionOverlay?.hide()
            if (wasInteractive) status("Interactive task stopped: device screen off")
        }
    }
    private val bell by lazy { BellAlert(this) }
    private var policy = Supervisor()
    private var prompt = ""
    private var active = false
    private var supervisorGeneration = 0L
    private var started = false
    private var sessionWindow: Int? = null
    private var sessionTitle: String? = null
    private fun titleOf(nodes: List<Node>): String? = nodes.filter { it.isVisibleToUser && !it.isEditable && it.viewIdResourceName?.substringAfterLast("/") in setOf("conversation_title", "chat_title", "toolbar_title") }.mapNotNull { it.text?.toString()?.trim()?.takeIf(String::isNotEmpty) }.distinct().singleOrNull()
    private val prefs by lazy { getSharedPreferences("iris_status", MODE_PRIVATE) }
    private fun status(value: String) {
        prefs.edit().putString("last_status", value).apply()
        val mood = when {
            value.startsWith("Opened ") || value.contains("COMPLETED") || value.contains("completion label detected") || value.contains("notification matched") -> RobotView.Mood.DONE
            value.contains("BLOCKED",true) || value.contains("failed",true) || value.contains("timed out",true) || value.contains("unavailable",true) || value.contains("not verified",true) || value.contains("not found",true) -> RobotView.Mood.BLOCKED
            value.startsWith("Opening") || value.startsWith("Monitoring") || value.startsWith("Watching") || value.startsWith("Waiting") || value.startsWith("Planning") || value.startsWith("Replanning") || value.startsWith("Submitted") -> RobotView.Mood.WORKING
            else -> RobotView.Mood.IDLE
        }
        companionOverlay?.setMood(mood)
    }
    private var limit = 10
    private var pendingFingerprint: String? = null
    private var pendingSince = 0L
    private var sawBusy = false
    private var deadline = 0L
    private var overlay: Button? = null
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val tick = object : Runnable {
        override fun run() {
            if (!active) return
            try { inspect() } catch (_: Exception) { stop("Inspection failed") }
            if (active) supervisorHandler.postDelayed(this, 3000)
        }
    }
    private var companionOverlay: CompanionOverlay? = null
    private var plannerSession: PlannerSession? = null
    private var expectedScroll: ScrollEvidence.Expected? = null
    private var matchedScroll = false
    private var notificationTimeout: Runnable? = null
    private var monitoringNotification = false
    private var monitoringActive = false
    private var monitorDeadline = 0L
    private var monitorGeneration = 0L
    private val monitor by lazy { ScreenMonitor(ScreenController(this)) { message ->
        finishMonitoring(message)
    } }
    private fun stopMonitoring() {
        monitorGeneration++
        monitoringActive = false
        monitoringNotification = false
        monitorDeadline = 0L
        notificationTimeout?.let { handler.removeCallbacks(it) }
        notificationTimeout = null
        DownloadMonitorService.cancel()
        monitor.stop()
    }
    private fun finishMonitoring(message: String) {
        if (!monitoringActive) return
        val finalMessage = if (SystemClock.elapsedRealtime() >= monitorDeadline) "Monitoring timed out" else message
        stopMonitoring()
        status(finalMessage)
        Toast.makeText(this,finalMessage,Toast.LENGTH_LONG).show()
        bell.ring()
    }
    fun notifyMonitoredCompletion(token: Long) {
        handler.post {
            if (!monitoringNotification || token != monitorGeneration) return@post
            finishMonitoring("Monitored notification matched")
        }
    }
    private fun startMonitoring(request: MonitorCommand.Request) {
        stopMonitoring()
        val snapshot = ScreenController(this).observe()
        if (snapshot == null) { status("Monitoring unavailable: open target application"); bell.ring(); return }
        val token = monitorGeneration
        val notificationReady = request.mode != MonitorCommand.Mode.SCREEN &&
            DownloadMonitorService.arm(snapshot.packageName,request.label,request.minutes,token)
        val channels = MonitorChannels.resolve(request.mode,notificationReady)
        if (!channels.screen && !channels.notification) {
            status("Monitoring unavailable: enable notification access"); bell.ring(); return
        }
        monitoringActive = true
        monitoringNotification = channels.notification
        monitorDeadline = SystemClock.elapsedRealtime() + request.minutes*60000L
        notificationTimeout = Runnable {
            if (token == monitorGeneration) finishMonitoring("Monitoring timed out")
        }.also { handler.postDelayed(it,request.minutes*60000L) }
        status("Monitoring " + channels.description() + " for " + request.minutes + " minutes")
        if (channels.screen) monitor.start(snapshot.packageName,request.label,request.minutes)
    }
    fun refreshCompanionAppearance() { companionOverlay?.refreshAppearance() }
    fun silenceAttentionBell() { bell.stop() }
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        companionOverlay?.refreshAppearance()
    }
    fun companionUnavailable(): Boolean = companionOverlay?.attachmentFailed == true
    fun hasPlanner(): Boolean = plannerSession != null
    fun clearConversationMemory() { plannerSession?.clearMemory(); status("Conversation memory cleared") }
    fun setConversationMemoryEnabled(enabled: Boolean) { plannerSession?.setMemoryEnabled(enabled) }
    fun deactivate() {
        WakeConfig(this).enabled = false
        stopService(android.content.Intent(this,WakeWordService::class.java))
        cancelAll()
        disconnectPlanner()
        companionOverlay?.clearDraft()
        companionOverlay?.hide()
        instance = null
        disableSelf()
    }
    fun disconnectPlanner() { commandFence.advance(); expectedScroll = null; matchedScroll = false; plannerSession?.close(); plannerSession = null; companionOverlay?.show() }
    fun cancelAll() { voiceRequests.clear(); localResult = null; commandFence.advance(); expectedScroll = null; matchedScroll = false; stopMonitoring(); plannerSession?.cancel(); stop("Stopped by user"); companionOverlay?.setMood(RobotView.Mood.IDLE); companionOverlay?.show() }
    fun configurePlanner(endpoint: String, model: String, key: String, shareMatchingApps: Boolean = false) {
        disconnectPlanner()
        plannerSession = PlannerSession(TaskEngine(ScreenController(this), AppLauncher(this)), RemotePlanner(endpoint,model,key,if (shareMatchingApps) ({ goal: String -> RelevantApps.forGoal(goal,AppLauncher(this).installed()) }) else null),
            { action, state ->
                if (state == TaskEngine.State.AWAITING_CONFIRMATION) {
                    val session = plannerSession ?: return@PlannerSession
                    val token = session.token()
                    val execute: () -> Unit = execute@{
                        if (plannerSession !== session || !session.isCurrent(token)) return@execute
                        if (!deviceAvailable()) { cancelAll(); status("Device locked; task stopped"); return@execute }
                        companionOverlay?.setMood(RobotView.Mood.WORKING)
                        val expected = (action as? TaskEngine.Action.Open)?.let { AppLauncher(this).resolve(it.name) }
                        val before = ScreenController(this).observe()
                        expectedScroll = ScrollEvidence.expected(action,before,SystemClock.uptimeMillis())
                        matchedScroll = false
                        val result = session.approve()
                        if (result == TaskEngine.State.RUNNING) {
                            status("Replanning after screen change")
                            companionOverlay?.setMood(RobotView.Mood.WORKING)
                            session.replanUnexecutedAction()
                        } else if (result == TaskEngine.State.VERIFYING && action is TaskEngine.Action.Wait) {
                            status("Waiting for screen update")
                            handler.postDelayed({
                                if (plannerSession === session && session.isCurrent(token)) {
                                    val after = ScreenController(this).observe()
                                    if (!deviceAvailable() || before == null || after?.packageName != before.packageName) {
                                        session.verify(false)
                                    } else {
                                        status("Planning after wait")
                                        session.verify(true)
                                    }
                                }
                            },action.seconds * 1000L)
                        } else if (result == TaskEngine.State.VERIFYING) {
                            fun checkResult(attempt: Int) {
                                if (plannerSession !== session || !session.isCurrent(token)) return
                                val verified = ActionVerifier.verify(action,before,ScreenController(this).observe(),expected,matchedScroll)
                                if (verified == ActionVerifier.Result.VERIFIED) { expectedScroll = null; session.verify(true) }
                                else if (attempt < 3 && (action is TaskEngine.Action.Open || action is TaskEngine.Action.Type || action is TaskEngine.Action.Scroll || action is TaskEngine.Action.SelectAll)) {
                                    handler.postDelayed({ checkResult(attempt+1) },1000)
                                } else {
                                    expectedScroll = null
                                    companionOverlay?.setMood(RobotView.Mood.WAITING)
                                    bell.ring()
                                    companionOverlay?.verifyAction { success ->
                                        if (plannerSession === session && session.isCurrent(token)) {
                                            companionOverlay?.setMood(RobotView.Mood.WORKING)
                                            session.verify(success)
                                        }
                                    }
                                }
                            }
                            handler.postDelayed({ checkResult(1) },1000)
                        } else { status("AI task: " + result); bell.ring() }
                    }
                    if (action is TaskEngine.Action.Report ||
                        (action is TaskEngine.Action.Open && AppLauncher(this).resolve(action.name) != null && !((getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked)) ||
                        action is TaskEngine.Action.Wait || session.canAutoNavigate(action)) execute()
                    else { bell.ring(); companionOverlay?.setMood(RobotView.Mood.WAITING); companionOverlay?.confirmAction(session.approvalDescription(action), execute, { if (plannerSession === session && session.isCurrent(token)) session.cancel(); companionOverlay?.setMood(RobotView.Mood.IDLE) }) }
                } else { status("AI task: " + state); bell.ring() }
            }, { error -> companionOverlay?.show(); status(error); Toast.makeText(this,error,Toast.LENGTH_LONG).show(); bell.ring() })
        plannerSession?.setMemoryEnabled(prefs.getBoolean("remember_conversation",true))
    }
    private var localResult: String? = null
    private fun handleLocal(request: LocalRequest, launcher: AppLauncher, token: Long): Boolean {
        when(request) {
            is LocalRequest.Open -> {
                val pkg = launcher.resolve(request.name)
                if (pkg == null) {
                    status("Choose an app to open")
                    companionOverlay?.chooseApplication(launcher.installed(),request.name) { app ->
                        if (commandFence.isCurrent(token) && deviceAvailable()) submitAfterCollapse("open " + app.packageName)
                    }
                    return true
                }
                if (!launcher.open(request.name)) { status("App launch blocked"); bell.ring(); return true }
                status("Opening " + request.name)
                fun verify(attempt: Int) {
                    if (!commandFence.isCurrent(token) || instance !== this || !deviceAvailable()) return
                    if (ScreenController(this).observe()?.packageName == pkg) status("Opened " + request.name)
                    else if (attempt < 5) handler.postDelayed({ verify(attempt+1) },700L)
                    else { status("Launch requested; foreground not verified"); bell.ring() }
                }
                handler.postDelayed({ verify(1) },700L)
            }
            is LocalRequest.Close -> {
                val target = launcher.resolve(request.name)
                val current = ScreenController(this).observe()?.packageName
                when {
                    target == null -> { status("App not found: ${request.name}"); bell.ring() }
                    current == null -> { status("Visible app could not be verified"); bell.ring() }
                    current != target -> {
                        localResult = "${request.name} is not the visible app. Iris cannot force-stop another app."
                        status("App is not currently visible"); companionOverlay?.openPanel()
                    }
                    ScreenController(this).home() -> status("Left ${request.name} for the home screen")
                    else -> { status("Home navigation unavailable"); bell.ring() }
                }
            }
            LocalRequest.Home -> {
                if (ScreenController(this).home()) status("Returned to home screen")
                else { status("Home navigation unavailable"); bell.ring() }
            }
            LocalRequest.Deactivate -> {
                Toast.makeText(this,"Iris turned off",Toast.LENGTH_SHORT).show()
                deactivate()
            }
            LocalRequest.Back -> {
                if (ScreenController(this).back()) status("Back navigation requested")
                else { status("Back navigation unavailable"); bell.ring() }
            }
            LocalRequest.Help -> {
                localResult = LocalNavigation.help
                status("Local command guide")
                companionOverlay?.openPanel()
            }
            LocalRequest.CurrentApp -> {
                val current = ScreenController(this).observe()
                if(current == null) {
                    status("Current app unavailable"); bell.ring()
                } else {
                    val name = launcher.installed().firstOrNull { it.packageName == current.packageName }?.name
                    localResult = if(name == null) current.packageName else "$name (${current.packageName})"
                    status("Current app identified")
                    companionOverlay?.openPanel()
                }
            }
            is LocalRequest.Scroll -> {
                val screen = ScreenController(this)
                val before = screen.observe()
                val action = LocalNavigation.scrollTarget(before,request.forward)
                if(before == null || action == null) {
                    status("Scrolling unavailable: no unique supported list"); bell.ring()
                } else {
                    expectedScroll = ScrollEvidence.expected(action,before,SystemClock.uptimeMillis())
                    matchedScroll = false
                    if(!screen.scroll(before,action.index,action.forward)) {
                        expectedScroll = null
                        status("Scroll request failed"); bell.ring()
                    } else {
                        status("Scrolling")
                        handler.postDelayed({
                            if(instance === this && commandFence.isCurrent(token) && deviceAvailable()) {
                                val result = ActionVerifier.verify(action,before,screen.observe(),scrollEvidence=matchedScroll)
                                expectedScroll = null; matchedScroll = false
                                if(result == ActionVerifier.Result.VERIFIED) status("Scroll completed")
                                else { status("Scroll requested; movement not verified"); bell.ring() }
                            }
                        },1200L)
                    }
                }
            }
            LocalRequest.Stop -> cancelAll()
            LocalRequest.Apps -> {
                val apps = launcher.installed()
                status("Installed apps: " + apps.size)
                companionOverlay?.chooseApplication(apps) { app ->
                    if (commandFence.isCurrent(token) && deviceAvailable()) submitAfterCollapse("open " + app.packageName)
                }
            }
        }
        return true
    }
    private fun submitCommand(raw: String) {
        val command = raw.trim()
        if (command.isEmpty() || command.length > 10000) return
        val token = commandFence.advance()
        localResult = null
        if (!deviceAvailable()) { cancelAll(); status("Device locked; task stopped"); return }
        stop("")
        expectedScroll = null; matchedScroll = false
        plannerSession?.cancel()
        stopMonitoring()
        val launcher = AppLauncher(this)
        val local = LocalRequest.parse(command,WakeConfig(this).phrase)
        if(local != null && handleLocal(local,launcher,token)) return
        val watch = MonitorCommand.parse(command)
        when {
            watch != null -> startMonitoring(watch)
            MonitorCommand.isWatch(command) -> { status("Monitoring unavailable: use an exact label and 1–120 minutes"); bell.ring() }
            command.startsWith("routine task ",true) -> {
                val goal = command.substring(13).trim()
                val session = plannerSession
                if (session == null || goal.isBlank()) { status("Routine task unavailable"); bell.ring() }
                else {
                    val token = session.token()
                    companionOverlay?.confirmAction("Allow automatic scrolling in recognized lists for this task? Other screen actions still require approval.", {
                        if (plannerSession === session && session.isCurrent(token)) {
                            companionOverlay?.setMood(RobotView.Mood.WORKING)
                            status("Planning routine task")
                            session.start(goal,routineNavigation = true)
                        }
                    }, { if (plannerSession === session && session.isCurrent(token)) session.cancel() })
                }
            }
            command.startsWith("visual task ",true) -> {
                val goal = command.substring(12).trim()
                val session = plannerSession
                val expected = ScreenController(this).observe()
                if (session == null || expected == null || goal.isBlank() || android.os.Build.VERSION.SDK_INT < 30) {
                    status("Visual task unavailable"); bell.ring()
                } else {
                    val token = session.token()
                    companionOverlay?.confirmAction("Share ONE screenshot of the current display with your configured AI provider? Close sensitive content and notifications first.", {
                        if (plannerSession === session && session.isCurrent(token)) {
                            ScreenCapture.capture(this,expected) { image ->
                                if (plannerSession === session && session.isCurrent(token)) {
                                    if (image == null) { status("Screenshot failed or screen changed"); bell.ring() }
                                    else { status("Planning visual task"); session.start(goal,image,expected) }
                                }
                            }
                        }
                    }, { session.cancel() })
                }
            }
            command.equals("inspect screen",true) -> {
                val observed = ScreenController(this).observe()
                if (observed == null) { status("Screen inspection failed"); bell.ring() }
                else {
                    prefs.edit().putString("diagnostics",ControlReport.format(observed)).apply()
                    status("Control report saved locally")
                    Toast.makeText(this,"Open Iris settings to view the control report",Toast.LENGTH_LONG).show()
                }
            }
            command.equals("inspect file",true) -> {
                startActivity(android.content.Intent(this,FileActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            plannerSession != null -> {
                status("Planning AI task")
                plannerSession?.start(command)
            }
            local is LocalRequest.Open -> { status("App not found or name is ambiguous. Say show installed apps."); bell.ring() }
            else -> {
                localResult = "I understood your request, but multi-step screen tasks need an AI model. You can still ask me to open or leave an app, navigate home or back, scroll a supported list, inspect the screen, or monitor an exact label."
                status("AI model needed for multi-step task")
                companionOverlay?.openPanel()
            }
        }
    }
    private fun submitAfterCollapse(command: String) {
        val token = commandFence.advance()
        handler.postDelayed({ if (instance === this && commandFence.isCurrent(token) && deviceAvailable()) submitCommand(command) },250L)
    }
    private fun beginVoice() {
        WakeWordService.pause()
        cancelAll()
        val token = commandFence.advance()
        if(instance !== this || !commandFence.isCurrent(token) || !deviceAvailable()) return
        val request = voiceRequests.begin(token,ScreenController(this).observe())
        runCatching {
            startActivity(android.content.Intent(this,VoiceActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("voice_request_id",request.id))
        }.onFailure {
            voiceRequests.cancel(request.id)
            localResult = "Voice screen could not open. Type your request in the companion instead."
            status("Speech input unavailable"); companionOverlay?.openPanel()
            WakeWordService.resume()
        }
    }
    fun startVoiceFromWake() { if(deviceAvailable()) beginVoice() }
    fun cancelVoice(id: String) { voiceRequests.cancel(id) }
    fun submitVoice(id: String,command: String): Boolean {
        if(!deviceAvailable() || command.isBlank() || command.length > 10000) return false
        val request = voiceRequests.consume(id,commandFence::isCurrent) ?: return false
        val token = commandFence.advance()
        val local = LocalRequest.parse(command,WakeConfig(this).phrase)
        val contextIndependent = local is LocalRequest.Open && AppLauncher(this).resolve(local.name) != null ||
            local == LocalRequest.Home || local == LocalRequest.Apps || local == LocalRequest.Stop || local == LocalRequest.Help || local == LocalRequest.Deactivate
        fun resume(attempt: Int) {
            if(instance !== this || !commandFence.isCurrent(token) || !deviceAvailable()) return
            val current = ScreenController(this).observe()
            if(VoiceRequestGate.originMatches(request,current) || local == LocalRequest.Deactivate || contextIndependent && current != null) {
                companionOverlay?.clearDraft()
                submitCommand(command)
            } else if(attempt < 6) handler.postDelayed({ resume(attempt+1) },350L)
            else {
                status("Voice request stopped: original app or window not verified")
                bell.ring()
            }
        }
        handler.postDelayed({ resume(1) },350L)
        return true
    }
    override fun onServiceConnected() {
        instance = this
        if (!receiverRegistered) {
            val filter = android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF).apply { addAction(android.content.Intent.ACTION_USER_PRESENT); addAction(android.content.Intent.ACTION_SCREEN_ON) }
            if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(screenOffReceiver,filter,android.content.Context.RECEIVER_NOT_EXPORTED)
            else registerReceiver(screenOffReceiver,filter)
            receiverRegistered = true
        }
        companionOverlay?.hide()
        companionOverlay = CompanionOverlay(this, ::submitAfterCollapse, ::cancelAll, ::beginVoice, onUnavailable={ status("Companion unavailable: reopen accessibility settings"); Toast.makeText(this,"Iris could not display its companion. Re-enable the accessibility service.",Toast.LENGTH_LONG).show() }) { prefs.getString("last_status","Ready").orEmpty() + "\n" + (localResult ?: plannerSession?.progress() ?: "Ready for a request") }
        if(deviceAvailable()) runCatching { companionOverlay?.show() }
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (android.os.Build.VERSION.SDK_INT >= 28 && event?.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            val expectation = expectedScroll
            if (expectation != null && !matchedScroll && event.eventTime >= expectation.start) {
                val source = event.source
                if (source != null) {
                    val bounds = android.graphics.Rect().also { source.getBoundsInScreen(it) }
                    val evidence = ScrollEvidence.Event(event.packageName?.toString().orEmpty(),event.windowId,
                        source.className?.toString().orEmpty(),source.viewIdResourceName.orEmpty(),bounds.flattenToString(),
                        event.eventTime,event.scrollDeltaX,event.scrollDeltaY)
                    matchedScroll = ScrollEvidence.matches(expectation,evidence)
                }
            }
        }
        if (started && event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && event.packageName?.toString() != "com.openai.chatgpt") stop("Window changed")
    }
    override fun onInterrupt() { cancelAll(); status("Interrupted") }
    override fun onDestroy() { WakeConfig(this).enabled = false; stopService(android.content.Intent(this,WakeWordService::class.java)); voiceRequests.clear(); commandFence.advance(); if (receiverRegistered) { unregisterReceiver(screenOffReceiver); receiverRegistered = false }; handler.removeCallbacksAndMessages(null); stopMonitoring(); plannerSession?.close(); plannerSession = null; companionOverlay?.hide(); companionOverlay = null; stop("Service ended"); bell.stop(); instance = null; super.onDestroy() }
    fun armDiagnostics() {
        cancelAll()
        if (!deviceAvailable()) return
        val b = Button(this).apply {
            text = "Iris: inspect controls"
            setOnClickListener {
                val root = rootInActiveWindow
                if (root == null || root.packageName?.toString() != "com.openai.chatgpt") {
                    stop("Open ChatGPT first")
                    return@setOnClickListener
                }
                val report = flatten(root).filter { it.isVisibleToUser && !it.isPassword }.take(1500).joinToString("\n") { n ->
                    val id = n.viewIdResourceName?.takeIf { it.matches(Regex("[a-zA-Z0-9_./:]+")) } ?: "-"
                    val role = n.className?.toString()?.substringAfterLast('.') ?: "-"
                    val known = label(n).takeIf { it in setOf("send", "send message", "send prompt", "stop", "stop generating", "stop response", "stop streaming") } ?: "-"
                    val bounds = android.graphics.Rect().also { n.getBoundsInScreen(it) }
                    val actions = n.actionList.joinToString(",") { it.id.toString() }
                    "id=$id role=$role editable=${n.isEditable} clickable=${n.isClickable} enabled=${n.isEnabled} control=$known bounds=$bounds actions=$actions textPresent=${!n.text.isNullOrBlank()} descriptionPresent=${!n.contentDescription.isNullOrBlank()}"
                }
                prefs.edit().putString("diagnostics", report).apply()
                stop("Control report saved locally")
            }
        }
        try {
            wm.addView(b, WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.END })
            overlay = b
            supervisorHandler.postDelayed({ stop("Diagnostic session expired") }, 120_000L)
        } catch (_: Exception) { stop("Unable to show diagnostic control") }
    }
    fun arm(value: String, maxSends: Int = 10, minutes: Int = 30) {
        cancelAll()
        if (!deviceAvailable()) return
        prompt = value.take(1500)
        limit = maxSends.coerceIn(1, 30)
        policy = Supervisor(limit)
        val duration = minutes.coerceIn(5, 120) * 60_000L
        deadline = SystemClock.elapsedRealtime() + duration
        active = true
        val b = Button(this).apply { text = "Iris: start in this chat"; setOnClickListener {
            val root = rootInActiveWindow
            if (root?.packageName?.toString() != "com.openai.chatgpt") { stop("Open ChatGPT first"); return@setOnClickListener }
            sessionWindow = root.windowId
            sessionTitle = titleOf(flatten(root))
            if (sessionTitle == null) { stop("Conversation title unavailable; automatic mode not verified"); return@setOnClickListener }
            started = true
            status("Session started")
            text = "Iris: STOP"; setOnClickListener { stop("Stopped by user") }
            supervisorHandler.post(tick)
        } }
        try {
            wm.addView(b, WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.END })
            overlay = b
            supervisorHandler.postDelayed({ if (active && SystemClock.elapsedRealtime() >= deadline) stop("Session expired") }, duration)
        } catch (_: Exception) { stop("Unable to show stop control") }
    }
    fun stop(reason: String) {
        supervisorGeneration++
        val notify = started && reason.isNotBlank() && reason != "Stopped by user" && reason != "Service ended"
        active = false
        started = false
        sessionWindow = null
        sessionTitle = null
        if (reason.isNotBlank()) status(reason)
        pendingFingerprint = null
        sawBusy = false
        supervisorHandler.removeCallbacksAndMessages(null)
        overlay?.let { runCatching { wm.removeView(it) } }
        overlay = null
        if (reason.isNotBlank()) Toast.makeText(this,reason,Toast.LENGTH_SHORT).show()
        if (notify) bell.ring() else bell.stop()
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
    private fun sendControl(nodes: List<Node>): Node? {
        val labeled = nodes.singleOrNull { it.isVisibleToUser && it.isEnabled && label(it) in setOf("send","send message","send prompt") } ?: return null
        var candidate: Node? = labeled
        val labelBounds = android.graphics.Rect().also { labeled.getBoundsInScreen(it) }
        repeat(6) {
            val n = candidate ?: return null
            val bounds = android.graphics.Rect().also { n.getBoundsInScreen(it) }
            if (!n.isVisibleToUser || !n.isEnabled || !bounds.contains(labelBounds)) return null
            if (n.isClickable && n.actionList.any { it.id == Node.ACTION_CLICK }) {
                return n.takeIf { bounds.width() <= labelBounds.width() * 3 && bounds.height() <= labelBounds.height() * 3 }
            }
            candidate = n.parent
        }
        return null
    }
    private fun inspect() {
        val now = SystemClock.elapsedRealtime()
        if (now >= deadline || policy.exhausted()) { stop("Session limit reached"); return }
        val keyguard = getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager
        val power = getSystemService(POWER_SERVICE) as android.os.PowerManager
        if (keyguard.isKeyguardLocked || !power.isInteractive) { stop("Device locked or screen off"); return }
        val root = rootInActiveWindow ?: run { stop("Active window unavailable"); return }
        if (root.packageName?.toString() != "com.openai.chatgpt") { stop("ChatGPT no longer active"); return }
        if (root.windowId != sessionWindow) { stop("Conversation window changed"); return }
        val nodes = flatten(root).filter { it.isVisibleToUser }
        if (titleOf(nodes) != sessionTitle) { stop("Conversation identity changed"); return }
        val labels = nodes.map(::label)
        if (labels.any { it.contains("rate limit") || it.contains("usage limit") || it.contains("try again later") || it.contains("limit reached") || it.trim() == "iris_done" || it.trim() == "iris_blocked" }) { stop("Completion, blocker or service limit detected"); return }
        val busy = labels.any { it == "stop generating" || it == "stop response" || it == "stop streaming" || it == "stop" }
        val inputs = nodes.filter { it.isEditable && !it.isPassword && it.isEnabled }
        if (inputs.any { !it.text.isNullOrBlank() }) { stop("Existing draft detected"); return }
        val field = inputs.singleOrNull()
        val ready = !busy && field != null && field.text.isNullOrBlank() && field.actionList.any { it.id == Node.ACTION_SET_TEXT }
        val fingerprint = nodes.filter { !it.isEditable && !it.isPassword }.mapNotNull { it.text?.toString() }.joinToString("|").takeLast(16000)
        if (pendingFingerprint != null) {
            if (busy) sawBusy = true
            if (sawBusy && ready && fingerprint != pendingFingerprint) { pendingFingerprint = null; sawBusy = false }
            else { if (now - pendingSince > 10 * 60_000L) stop("Unable to verify response"); return }
        }
        if (!policy.eligible(now,fingerprint,ready)) return
        val input = field ?: return
        val args = Bundle().apply { putCharSequence(Node.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,prompt) }
        if (!input.performAction(Node.ACTION_SET_TEXT,args)) { stop("Cannot enter continuation"); return }
        val token = supervisorGeneration
        supervisorHandler.postDelayed({
            if (!active || !started || token != supervisorGeneration) return@postDelayed
            if (SystemClock.elapsedRealtime() >= deadline || keyguard.isKeyguardLocked || !power.isInteractive) {
                stop("Session expired or device locked before send"); return@postDelayed
            }
            val current = rootInActiveWindow
            if (current?.packageName?.toString() != "com.openai.chatgpt" || current.windowId != sessionWindow) { stop("App changed"); return@postDelayed }
            val fresh = flatten(current)
            if (titleOf(fresh) != sessionTitle) { stop("Conversation identity changed"); return@postDelayed }
            if (fresh.any { it.isVisibleToUser && label(it) in setOf("stop generating", "stop response", "stop streaming", "stop") }) { stop("Generation started before send"); return@postDelayed }
            val draft = fresh.singleOrNull { it.isEditable && !it.isPassword && it.isVisibleToUser }
            val send = sendControl(fresh)
            if (draft?.text?.toString() != prompt || send == null || !send.performAction(Node.ACTION_CLICK)) { stop("Send control uncertain; review draft"); return@postDelayed }
            policy.record(SystemClock.elapsedRealtime(),fingerprint)
            pendingFingerprint = fingerprint
            pendingSince = SystemClock.elapsedRealtime()
            sawBusy = false
            status("Submitted " + policy.sent + " of " + limit + "; awaiting response")
            overlay?.text = "Iris: STOP (" + policy.sent + "/" + limit + ")"
        },500)
    }
}
