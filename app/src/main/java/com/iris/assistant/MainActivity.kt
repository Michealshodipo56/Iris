package com.iris.assistant

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import kotlin.coroutines.startCoroutine

class MainActivity : Activity() {
    private lateinit var ui: IrisUi
    private var stateLabel: TextView? = null
    private var providerLabel: TextView? = null
    private var notificationLabel: TextView? = null
    private var activation: Button? = null
    private var appearanceLabel: TextView? = null
    private var bellLabel: TextView? = null
    private var wakeLabel: TextView? = null
    private var setupAccessLabel: TextView? = null
    private var setupCompanionLabel: TextView? = null
    private var setupMicrophoneLabel: TextView? = null
    private var setupProviderLabel: TextView? = null
    private var screen = "home"
    private var setupStep = 1
    private val companionPreferences by lazy { CompanionPreferences(this) }
    private var providerProbe: RemotePlanner? = null
    private var providerDiscovery: RemotePlanner? = null
    private val bell by lazy { BellAlert(this) }
    override fun onDestroy() { providerProbe?.cancelPending(); providerDiscovery?.cancelPending(); providerProbe = null; providerDiscovery = null; bell.stop(); super.onDestroy() }
    private val refreshHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val refreshTask = object : Runnable {
        override fun run() { refresh(); refreshHandler.postDelayed(this,1000L) }
    }
    override fun onResume() { super.onResume(); refreshHandler.removeCallbacks(refreshTask); refreshHandler.post(refreshTask) }
    override fun onPause() { refreshHandler.removeCallbacks(refreshTask); super.onPause() }
    private fun refresh() {
        if (!::ui.isInitialized) return
        val service = IrisService.instance
        val ready=service != null && !service.companionUnavailable()
        stateLabel?.text = when { service == null -> "Iris is off"; !ready -> "Iris needs attention"; else -> "Iris is active" }
        stateLabel?.setTextColor(if(ready) ui.mint else ui.ink)
        activation?.text = if(service != null) "Turn Iris off" else "Activate Iris"
        val connected=service?.hasPlanner() == true
        providerLabel?.text = if(connected) "Connected" else "Add an API key"
        setupProviderLabel?.text=if(connected) "Connected" else "Optional · Not connected"
        appearanceLabel?.text = "${companionPreferences.sizeDp} dp · " + if(companionPreferences.animate) "Animated" else "Reduced motion"
        bellLabel?.text = if(companionPreferences.bellEnabled) "Enabled · Manage completion sound" else "Muted · Visual updates only"
        val wake=WakeConfig(this)
        if(wake.enabled && !WakeWordService.running() && wake.state.startsWith("Listening")) { wake.enabled=false; wake.state="Stopped by Android · tap to restart" }
        wakeLabel?.text = wake.state
        val listeners = Settings.Secure.getString(contentResolver,"enabled_notification_listeners").orEmpty()
        notificationLabel?.text = if(listeners.split(':').any { android.content.ComponentName.unflattenFromString(it)?.packageName == packageName })
            "Notification access enabled" else "Optional · Not enabled"
        setupAccessLabel?.text = if(service != null) "Enabled" else "Required"
        setupCompanionLabel?.text = if(ready) "Available" else if(service!=null) "Not available" else "Enable accessibility first"
        setupMicrophoneLabel?.text = if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==android.content.pm.PackageManager.PERMISSION_GRANTED)
            "Allowed · Voice requests" else "Optional · Allow for voice requests"
    }
    private fun clearLabels() {
        stateLabel=null; providerLabel=null; notificationLabel=null; activation=null; appearanceLabel=null
        bellLabel=null; wakeLabel=null; setupAccessLabel=null; setupCompanionLabel=null; setupMicrophoneLabel=null; setupProviderLabel=null
    }
    private fun section(root: LinearLayout,title: String) {
        ui.add(root,ui.text(title,13f,ui.muted,true),20)
    }
    private fun setting(parent: LinearLayout,title: String,subtitle: String,glyph: String="chevron",action: () -> Unit): TextView {
        val row = LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            setPadding(ui.dp(4),ui.dp(13),ui.dp(4),ui.dp(13))
            background=ui.ripple(ui.background,10)
            minimumHeight=ui.dp(56)
            isClickable=true; isFocusable=true
            setOnClickListener { action() }
        }
        row.addView(ui.icon(glyph),LinearLayout.LayoutParams(ui.dp(24),ui.dp(24)).apply { marginEnd=ui.dp(13) })
        val words = ui.column()
        ui.add(words,ui.text(title,16f,ui.ink,true))
        val description = ui.text(subtitle,13f,ui.muted)
        if(subtitle.isNotEmpty()) ui.add(words,description,2) else {
            ui.add(words,description,2)
        }
        row.addView(words,LinearLayout.LayoutParams(0,-2,1f))
        row.addView(ui.icon("chevron"),LinearLayout.LayoutParams(ui.dp(18),ui.dp(22)).apply { marginStart=ui.dp(6) })
        ui.add(parent,row)
        ui.divider(parent)
        return description
    }
    private fun header(title: String, back: Boolean, action: (() -> Unit)?=null): LinearLayout {
        val row=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; minimumHeight=ui.dp(54) }
        if(back) row.addView(ui.iconButton("back","Back") { onBackPressed() },LinearLayout.LayoutParams(ui.dp(48),ui.dp(48)).apply { marginEnd=ui.dp(10) })
        row.addView(ui.text(title,if(title=="iris") 34f else 24f,ui.ink,true),LinearLayout.LayoutParams(0,-2,1f))
        if(action!=null) row.addView(ui.iconButton("settings","Open settings",onClick=action),LinearLayout.LayoutParams(ui.dp(48),ui.dp(48)))
        return row
    }
    private fun page(withNav: Boolean=true, title: String, back: Boolean=false, action: (() -> Unit)?=null): LinearLayout {
        val shell=ui.column().apply {
            setBackgroundColor(ui.background)
            setPadding(ui.dp(18),ui.dp(8),ui.dp(18),0)
        }
        ui.add(shell,header(title,back,action))
        val root=ui.column().apply { setPadding(0,ui.dp(4),0,ui.dp(18)) }
        val scroll=ScrollView(this).apply {
            isFillViewport=true; clipToPadding=false
            addView(root)
        }
        shell.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        if(withNav) {
            ui.divider(shell)
            val nav=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; setPadding(0,ui.dp(6),0,ui.dp(4)) }
            for((label,glyph,destination) in listOf(Triple("Home","home","home"),Triple("Settings","settings","settings"))) {
                val selected=screen==destination
                val item=ui.column().apply {
                    gravity=Gravity.CENTER; minimumHeight=ui.dp(56)
                    isClickable=true; isFocusable=true; isSelected=selected
                    background=ui.ripple(ui.background,14)
                    contentDescription=label
                    setOnClickListener { if(destination=="home")showHome() else showSettings() }
                }
                item.addView(ui.icon(glyph,if(selected)ui.accent else ui.muted),LinearLayout.LayoutParams(ui.dp(24),ui.dp(24)))
                item.addView(ui.text(label,12f,if(selected)ui.accent else ui.muted,selected).apply { gravity=Gravity.CENTER })
                nav.addView(item,LinearLayout.LayoutParams(0,-2,1f))
            }
            ui.add(shell,nav)
        }
        setContentView(shell)
        return root
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui=IrisUi(this)
        ui.systemBars(window)
        when(savedInstanceState?.getString("screen")) {
            "settings" -> showSettings()
            "setup" -> showSetup(savedInstanceState?.getInt("setup_step",1) ?: 1)
            else -> showHome()
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("screen",screen); outState.putInt("setup_step",setupStep)
        super.onSaveInstanceState(outState)
    }
    @Deprecated("Use the standard back action on this native activity")
    override fun onBackPressed() {
        when {
            screen=="setup" && setupStep>1 -> showSetup(setupStep-1)
            screen!="home" -> showHome()
            else -> super.onBackPressed()
        }
    }
    private fun showHome() {
        clearLabels(); screen="home"
        val root=page(title="iris",action={showSettings()})
        val hero=ui.column().apply { gravity=Gravity.CENTER_HORIZONTAL; setPadding(0,ui.dp(10),0,0) }
        val stage=FrameLayout(this).apply { background=ui.shape(ui.raised,180) }
        val mascot=RobotView(this,animate=companionPreferences.animate,sizeDp=168).apply {
            isClickable=false; contentDescription="Iris flame companion"
        }
        stage.addView(mascot,FrameLayout.LayoutParams(ui.dp(166),ui.dp(166),Gravity.CENTER))
        hero.addView(stage,LinearLayout.LayoutParams(ui.dp(190),ui.dp(190)))
        ui.add(hero,ui.text("Your everyday companion",15f,ui.muted).apply { gravity=Gravity.CENTER },10)
        stateLabel=ui.text("Iris is off",29f,ui.ink,true).apply { gravity=Gravity.CENTER }.also { ui.add(hero,it,8) }
        ui.add(hero,ui.text("Keep Iris available wherever you go.",14f,ui.muted).apply { gravity=Gravity.CENTER },5)
        activation=ui.button("Activate Iris",true) {
            val service=IrisService.instance
            if(service==null) showSetup(1)
            else AlertDialog.Builder(this).setTitle("Turn Iris off?")
                .setMessage("This hides your companion and stops active tasks. You can activate it again anytime.")
                .setNegativeButton("Cancel",null).setPositiveButton("Turn off") { _,_ -> service.deactivate(); refresh() }.show()
        }.also { ui.add(hero,it,18) }
        ui.add(root,hero)
        ui.add(root,ui.column().apply {
            providerLabel=setting(this,"AI connection","","key") { configureProvider() }
            wakeLabel=setting(this,"Voice & wake word","","mic") { configureWake() }
            appearanceLabel=setting(this,"Appearance & position","","appearance") { configureAppearance() }
        },16)
        refresh()
    }
    private fun showSettings() {
        clearLabels(); screen="settings"
        val root=page(title="Settings",back=true)
        section(root,"Assistant")
        providerLabel=setting(root,"AI connection","","key") { configureProvider() }
        wakeLabel=setting(root,"Voice & wake word","","mic") { configureWake() }
        appearanceLabel=setting(root,"Appearance & position","","appearance") { configureAppearance() }
        section(root,"Permissions & alerts")
        setting(root,"Set up Iris","Check the permissions and activation flow","layers") { showSetup(1) }
        setting(root,"Accessibility","Manage Iris’s screen access","access") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        notificationLabel=setting(root,"Notification access","","bell") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        bellLabel=setting(root,"Attention bell","","bell") { configureBell() }
        section(root,"Tools & privacy")
        setting(root,"Inspect a document","Open, preview and edit a local text copy","document") { startActivity(Intent(this,FileActivity::class.java)) }
        setting(root,"Privacy & diagnostics","Manage saved connections and local control reports","shield") { privacy() }
        ui.add(root,ui.text("Iris uses Android's available controls. Some apps restrict automation. Important actions need your approval.",12f,ui.muted),16)
        refresh()
    }
    private fun showSetup(step: Int) {
        clearLabels(); screen="setup"; setupStep=step.coerceIn(1,3)
        val root=page(withNav=false,title="Set up Iris",back=true)
        val steps=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; setPadding(0,ui.dp(12),0,ui.dp(12)) }
        for(i in 1..3) {
            val circle=ui.text(i.toString(),14f,if(i<=setupStep)ui.onAccent else ui.muted,true).apply {
                gravity=Gravity.CENTER; background=ui.shape(if(i<=setupStep)ui.accent else ui.raised,24)
                contentDescription="Step ${i} of 3" + if(i==setupStep) ", current" else ""
            }
            steps.addView(circle,LinearLayout.LayoutParams(ui.dp(35),ui.dp(35)))
            if(i<3)steps.addView(View(this).apply { setBackgroundColor(if(i<setupStep)ui.accent else ui.border) },LinearLayout.LayoutParams(0,ui.dp(2),1f))
        }
        ui.add(root,steps)
        if(setupStep==1) {
            ui.add(root,ui.text("Make Iris available everywhere",29f,ui.ink,true),10)
            ui.add(root,ui.text("Give Iris the access you choose. The floating companion uses Android’s accessibility service, not a separate overlay permission.",14f,ui.muted),10)
            setupCompanionLabel=setting(root,"Floating companion","Enable accessibility first","layers") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            setupAccessLabel=setting(root,"Accessibility","Required","access") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            setupMicrophoneLabel=setting(root,"Microphone","Optional · Allow for voice requests","mic") {
                if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                    requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),822)
                else Toast.makeText(this,"Microphone permission is already allowed",Toast.LENGTH_SHORT).show()
            }
            ui.add(root,ui.text("Iris can read visible screen labels and perform actions across apps when enabled. You can turn this off anytime in Settings.",13f,ui.muted),14)
            ui.add(root,ui.button("Continue setup",true) {
                if(IrisService.instance==null) startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                else if(IrisService.instance?.companionUnavailable()==true) Toast.makeText(this,"Companion could not appear. Review accessibility and try again.",Toast.LENGTH_LONG).show()
                else showSetup(2)
            },22)
        } else if(setupStep==2) {
            ui.add(root,ui.text("Connect your AI",29f,ui.ink,true),10)
            ui.add(root,ui.text("Use Iris for local commands without a key, or connect an AI provider for more advanced requests.",14f,ui.muted),10)
            setupProviderLabel=setting(root,"AI connection","Optional · Not connected","key") { configureProvider() }
            ui.add(root,ui.button("Continue setup",true) { showSetup(3) },22)
        } else {
            ui.add(root,ui.text("Make Iris yours",29f,ui.ink,true),10)
            ui.add(root,ui.text("Drag the flame anywhere on your screen. Tap it to speak or type a request.",14f,ui.muted),10)
            val preview=RobotView(this,animate=companionPreferences.animate,sizeDp=140).apply { isClickable=false; contentDescription="Iris flame preview" }
            root.addView(preview,LinearLayout.LayoutParams(ui.dp(140),ui.dp(140)).apply { gravity=Gravity.CENTER; topMargin=ui.dp(12) })
            appearanceLabel=setting(root,"Appearance & position","","appearance") { configureAppearance() }
            wakeLabel=setting(root,"Voice & wake word","","mic") { configureWake() }
            ui.add(root,ui.button("Finish setup",true) { showHome() },22)
        }
        ui.add(root,ui.text("Not now",15f,ui.accent,true).apply {
            gravity=Gravity.CENTER; minimumHeight=ui.dp(48); isClickable=true; isFocusable=true
            background=ui.ripple(ui.background,12); setOnClickListener { showHome() }
        },8)
        refresh()
    }
    private fun configureAppearance() {
        val content=ui.column(18)
        val sizeLabel=ui.text("Companion size: ${companionPreferences.sizeDp} dp",15f,ui.ink,true)
        val size=SeekBar(this).apply {
            max=32; progress=companionPreferences.sizeDp-56
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?,value: Int,fromUser: Boolean) { sizeLabel.text="Companion size: ${value+56} dp" }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        val motion=CheckBox(this).apply { text="Animate the companion"; isChecked=companionPreferences.animate }
        ui.add(content,sizeLabel); ui.add(content,size,8); ui.add(content,motion,12)
        ui.add(content,ui.text("Iris remembers where you drag it. Reset its position if it gets in your way.",13f,ui.muted),12)
        AlertDialog.Builder(this).setTitle("Appearance & position").setView(content)
            .setNegativeButton("Cancel",null)
            .setNeutralButton("Reset position") { _,_ ->
                companionPreferences.resetPosition()
                IrisService.instance?.refreshCompanionAppearance()
                refresh()
            }
            .setPositiveButton("Save") { _,_ ->
                companionPreferences.sizeDp=size.progress+56
                companionPreferences.animate=motion.isChecked
                IrisService.instance?.refreshCompanionAppearance()
                refresh()
            }.show()
    }
    private fun configureWake() {
        val config=WakeConfig(this)
        val secrets=ProviderSecrets(this)
        val content=ui.column(18)
        val phrase=ui.field("Wake phrase").apply { setText(config.phrase); filters=arrayOf(android.text.InputFilter.LengthFilter(40)) }
        val key=ui.field("Picovoice detector access key",true).apply {
            isSaveEnabled=false
            hint=if(secrets.hasKey("wake")) "Saved detector key available" else "Picovoice detector access key"
        }
        ui.add(content,ui.text("Say '${config.phrase}' to open voice input. This needs a separate Picovoice detector key and one-time phrase model training. Wake audio is analyzed on this phone. An ongoing microphone notification stays visible until you stop listening.",13f,ui.muted))
        ui.add(content,phrase,12)
        ui.add(content,key,12)
        ui.add(content,ui.text("Continuous listening can use battery. It will not start automatically after a restart; turn it on while Iris is visible. The microphone tap remains available without a detector key.",12f,ui.muted),12)
        val dialog=AlertDialog.Builder(this).setTitle("Wake phrase")
            .setView(content).setNegativeButton("Cancel",null)
            .setNeutralButton("Stop listening") { _,_ ->
                config.enabled=false
                stopService(Intent(this,WakeWordService::class.java))
                config.state="Off"; refresh()
            }.setPositiveButton("Start listening",null).create()
        dialog.setOnDismissListener { key.text.clear() }
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if(WakeWordService.running()) { Toast.makeText(this,"Stop listening before changing the wake phrase",Toast.LENGTH_LONG).show(); return@setOnClickListener }
                val requested=phrase.text.toString().trim()
                if(!WakeConfig.valid(requested)) { phrase.error="Enter 4–40 letters for the wake phrase"; return@setOnClickListener }
                val supplied=key.text.toString().trim()
                if(supplied.isBlank() && secrets.load("wake").isNullOrBlank()) {
                    key.error="Add a Picovoice detector access key"; return@setOnClickListener
                }
                if(supplied.isNotBlank() && runCatching { secrets.save("wake",supplied) }.isFailure) {
                    key.error="Could not securely save detector key"; return@setOnClickListener
                }
                config.phrase=requested
                if(IrisService.instance == null) {
                    Toast.makeText(this,"Activate Iris accessibility first",Toast.LENGTH_LONG).show(); return@setOnClickListener
                }
                dialog.dismiss()
                if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED ||
                    android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    val needed=mutableListOf<String>()
                    if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) needed.add(android.Manifest.permission.RECORD_AUDIO)
                    if(android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) needed.add(android.Manifest.permission.POST_NOTIFICATIONS)
                    requestPermissions(needed.toTypedArray(),821)
                } else startWakeListening()
            }
        }
        dialog.show()
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode == 822) { refresh(); return }
        if(requestCode == 821) {
            val mic=checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val notification=android.os.Build.VERSION.SDK_INT < 33 || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if(mic && notification) startWakeListening()
            else Toast.makeText(this,"Allow microphone and notification permissions to start wake listening",Toast.LENGTH_LONG).show()
        }
    }
    private fun startWakeListening() {
        val config=WakeConfig(this)
        config.enabled=true
        config.state="Preparing ${config.phrase}"
        runCatching { startForegroundService(Intent(this,WakeWordService::class.java).setAction(WakeWordService.START)) }
            .onFailure { config.enabled=false; config.state="Wake listening could not start"; Toast.makeText(this,config.state,Toast.LENGTH_LONG).show() }
        refresh()
    }
    private fun configureBell() {
        val content=ui.column(18)
        val enabled=CheckBox(this).apply { text="Play the attention bell"; isChecked=companionPreferences.bellEnabled }
        ui.add(content,enabled)
        ui.add(content,ui.text("The bell follows your device's notification volume and silent mode.",13f,ui.muted),12)
        ui.add(content,ui.button("Preview sound") { bell.ring(forcePreview=true) },12)
        AlertDialog.Builder(this).setTitle("Attention bell").setView(content)
            .setNegativeButton("Cancel") { _,_ -> bell.stop() }
            .setPositiveButton("Save") { _,_ ->
                companionPreferences.bellEnabled=enabled.isChecked
                bell.stop()
                if(!enabled.isChecked) IrisService.instance?.silenceAttentionBell()
                refresh()
            }.show()
    }
    private fun configureProvider() {
        val preferences = ProviderPreferences(this)
        val secrets = ProviderSecrets(this)
        val fields = ui.column(18).apply { isFocusableInTouchMode = true }
        val key = ui.field("Paste your AI API key",true).apply { isSaveEnabled = false }
        val providerName = ui.text("",15f,ui.ink,true)
        val modelName = ui.text("Choose a model",15f,ui.ink,true)
        val feedback = ui.text("",13f,ui.muted)
        val find = ui.button("Find models") {}
        val change = ui.button("Change provider") {}
        val modelButton = ui.button("Choose a model") {}
        val advanced = ui.button("Custom provider setup") {}
        var profile: ProviderCatalog.Profile? = null
        var customEndpoint = preferences.load("custom")?.endpoint.orEmpty()
        var chosenModel = ""
        var models: List<String> = emptyList()
        var discovered = false
        ui.add(fields,ui.text("Paste your key, find its models, then pick one for Iris. Your key stays encrypted on this phone.",14f,ui.muted))
        ui.add(fields,key,14)
        ui.add(fields,providerName,10)
        ui.add(fields,change,8)
        ui.add(fields,find,8)
        ui.add(fields,modelName,14)
        ui.add(fields,modelButton,8)
        ui.add(fields,advanced,8)
        ui.add(fields,ui.text("When you connect, Iris sends your requests and the visible screen labels needed for AI tasks to the selected provider. Local commands stay on this phone.",12f,ui.muted),12)
        ui.add(fields,feedback,10)
        val dialog=AlertDialog.Builder(this).setTitle("Connect AI")
            .setView(ScrollView(this).apply { addView(fields) })
            .setNegativeButton("Cancel",null).setPositiveButton("Connect",null).create()
        fun endpoint() = if(profile?.id == "custom") customEndpoint else profile?.endpoint.orEmpty()
        fun display() {
            providerName.text = profile?.let { "Provider: ${it.label}" } ?: "Provider: identify your key"
            modelName.text = if(chosenModel.isBlank()) "Choose a model" else "Model: $chosenModel"
            modelButton.visibility = if(models.isEmpty()) View.GONE else View.VISIBLE
        }
        fun selectProvider(onSelected: () -> Unit) {
            val choices = ProviderCatalog.profiles.filter { it.id != "custom" }
            AlertDialog.Builder(this).setTitle("Who issued your API key?")
                .setItems(choices.map { it.label }.toTypedArray()) { _,which ->
                    profile = choices[which]; models = emptyList(); chosenModel = ""; discovered = false
                    feedback.text = ""; display(); onSelected()
                }.show()
        }
        fun pickModel() {
            val results = ui.column(14)
            val search = ui.field("Search models")
            val matching = mutableListOf<String>()
            val adapter = ArrayAdapter(this,android.R.layout.simple_list_item_1,matching)
            val list = ListView(this).apply { this.adapter = adapter }
            ui.add(results,search)
            results.addView(list,LinearLayout.LayoutParams(-1,ui.dp(340)))
            val picker = AlertDialog.Builder(this).setTitle("Choose a model")
                .setView(results).setNegativeButton("Cancel",null).create()
            fun filter(query: String) {
                matching.clear(); matching.addAll(models.asSequence().filter { it.contains(query,true) }.take(150).toList())
                adapter.notifyDataSetChanged()
            }
            search.addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?,start: Int,count: Int,after: Int) {}
                override fun onTextChanged(s: CharSequence?,start: Int,before: Int,count: Int) { filter(s?.toString().orEmpty()) }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
            list.setOnItemClickListener { _,_,position,_ -> chosenModel = matching[position]; display(); picker.dismiss() }
            filter(""); picker.show()
        }
        fun discover() {
            val active = profile ?: return
            val credential = key.text.toString().trim().ifBlank { secrets.load(active.id).orEmpty() }
            if(credential.isBlank()) { feedback.text = "Paste your API key first."; return }
            val url = endpoint()
            if(ModelDiscovery.url(url) == null) { feedback.text = "This provider cannot list models automatically. Check its endpoint in custom setup."; return }
            providerDiscovery?.cancelPending()
            val planner = RemotePlanner(url,"discovery",credential)
            providerDiscovery = planner
            find.isEnabled = false
            feedback.text = "Finding models from ${active.label}…"
            Thread {
                val result = runCatching { planner.discoverModels() }
                runOnUiThread {
                    if(isDestroyed || isFinishing || !dialog.isShowing || providerDiscovery !== planner) return@runOnUiThread
                    providerDiscovery = null; find.isEnabled = true
                    result.fold({ names ->
                        models = names; discovered = names.isNotEmpty(); chosenModel = ""; display()
                        if(names.isEmpty()) feedback.text = "No models were returned. Try another key or provider."
                        else { feedback.text = "${names.size} models found. Choose one for Iris."; pickModel() }
                    }, { feedback.text = PlannerFailure.describe(it) })
                }
            }.start()
        }
        dialog.setOnDismissListener {
            providerDiscovery?.cancelPending(); providerDiscovery = null
            providerProbe?.cancelPending(); providerProbe = null; key.text.clear()
        }
        dialog.setOnShowListener {
            fields.requestFocus()
            dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
            profile = ProviderCatalog.byId(preferences.selectedProvider).takeUnless { it.id == "custom" }
            display()
            key.addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?,start: Int,count: Int,after: Int) {}
                override fun onTextChanged(s: CharSequence?,start: Int,before: Int,count: Int) {
                    val detected = ProviderCatalog.identify(s?.toString()?.trim().orEmpty())
                    profile = detected
                    models = emptyList(); chosenModel = ""; discovered = false
                    providerDiscovery?.cancelPending(); providerDiscovery = null; find.isEnabled = true
                    feedback.text = ""; display()
                }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
            change.setOnClickListener { selectProvider {} }
            advanced.setOnClickListener {
                val endpointField = ui.field("HTTPS chat completions URL").apply {
                    inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
                    setText(customEndpoint)
                }
                AlertDialog.Builder(this).setTitle("Custom provider")
                    .setMessage("Use this only when your provider is not listed. Its endpoint must support chat completions and /models.")
                    .setView(endpointField).setNegativeButton("Cancel",null)
                    .setPositiveButton("Use endpoint") { _,_ ->
                        val entered = endpointField.text.toString().trim()
                        if(ModelDiscovery.url(entered) == null) feedback.text = "Enter a valid HTTPS chat completions URL ending in /chat/completions."
                        else { customEndpoint = entered; profile = ProviderCatalog.byId("custom"); models = emptyList(); chosenModel = ""; discovered = false; feedback.text = ""; display() }
                    }.show()
            }
            find.setOnClickListener {
                if(key.text.isBlank() && profile?.let { secrets.hasKey(it.id) } != true) { feedback.text = "Paste your API key first."; return@setOnClickListener }
                if(profile == null) selectProvider { discover() } else discover()
            }
            modelButton.setOnClickListener { pickModel() }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val active = profile
                if(active == null || !discovered || chosenModel.isBlank()) {
                    feedback.text = "Find the available models and choose one first."; return@setOnClickListener
                }
                val credential = key.text.toString().trim().ifBlank { secrets.load(active.id).orEmpty() }
                val error = ProviderConfiguration.error(endpoint(),chosenModel,credential)
                if(error != null) { feedback.text = error; return@setOnClickListener }
                val service = IrisService.instance
                if(service == null) { feedback.text = "Activate Iris first, then connect AI."; return@setOnClickListener }
                val selectedEndpoint = endpoint()
                val selectedModel = chosenModel
                val planner = RemotePlanner(selectedEndpoint,selectedModel,credential)
                providerProbe?.cancelPending(); providerProbe = planner
                val connect = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                connect.isEnabled = false; find.isEnabled = false; key.isEnabled = false
                feedback.text = "Testing this model…"
                Thread {
                    val probe: suspend () -> Boolean = { planner.testConnection() }
                    probe.startCoroutine(object : kotlin.coroutines.Continuation<Boolean> {
                        override val context = kotlin.coroutines.EmptyCoroutineContext
                        override fun resumeWith(result: Result<Boolean>) {
                            runOnUiThread {
                                if(isDestroyed || isFinishing || !dialog.isShowing || providerProbe !== planner) return@runOnUiThread
                                providerProbe = null
                                connect.isEnabled = true; find.isEnabled = true; key.isEnabled = true
                                result.fold({ valid ->
                                    if(!valid) { feedback.text = "This model did not pass Iris's connection test. Choose another model."; return@fold }
                                    if(runCatching { secrets.save(active.id,credential) }.isFailure) {
                                        feedback.text = "Could not securely save your key on this phone."; return@fold
                                    }
                                    service.configurePlanner(selectedEndpoint,selectedModel,credential,false)
                                    preferences.save(active.id,selectedEndpoint,selectedModel)
                                    dialog.dismiss(); refresh()
                                }, { feedback.text = PlannerFailure.describe(it) })
                            }
                        }
                    })
                }.start()
            }
        }
        dialog.show()
    }
    private fun privacy() {
        val memorySettings=getSharedPreferences("iris_status",MODE_PRIVATE)
        val memoryLabel=if(memorySettings.getBoolean("remember_conversation",true)) "Turn off session conversation memory" else "Turn on session conversation memory"
        val options=arrayOf("Disconnect AI provider","View local control report","Clear local control report","Forget saved providers and keys","Clear conversation memory",memoryLabel)
        AlertDialog.Builder(this).setTitle("Privacy & diagnostics")
            .setItems(options) { _,index ->
                when(index) {
                    0 -> { IrisService.instance?.disconnectPlanner(); refresh() }
                    1 -> {
                        val report=getSharedPreferences("iris_status",MODE_PRIVATE).getString("diagnostics","").orEmpty()
                        val view=ui.text(report.ifBlank { "No report yet. Say inspect screen to Iris in the target app." },13f).apply { setTextIsSelectable(true); setPadding(ui.dp(18),ui.dp(18),ui.dp(18),ui.dp(18)) }
                        AlertDialog.Builder(this).setTitle("Local control report").setView(ScrollView(this).apply { addView(view) })
                            .setPositiveButton("Close",null).setNeutralButton("Copy") { _,_ ->
                                (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Iris controls",report))
                            }.show()
                    }
                    2 -> { getSharedPreferences("iris_status",MODE_PRIVATE).edit().remove("diagnostics").apply(); Toast.makeText(this,"Report cleared",Toast.LENGTH_SHORT).show() }
                    3 -> {
                        val wake=WakeConfig(this)
                        wake.enabled=false
                        stopService(Intent(this,WakeWordService::class.java))
                        wake.clearModels(this); wake.state="Off"
                        ProviderPreferences(this).clear(); ProviderSecrets(this).clearAll()
                        IrisService.instance?.disconnectPlanner()
                        Toast.makeText(this,"Saved providers, keys and wake models cleared",Toast.LENGTH_SHORT).show(); refresh()
                    }
                    4 -> { IrisService.instance?.clearConversationMemory(); Toast.makeText(this,"Conversation memory cleared",Toast.LENGTH_SHORT).show() }
                    5 -> {
                        val enabled=!memorySettings.getBoolean("remember_conversation",true)
                        memorySettings.edit().putBoolean("remember_conversation",enabled).apply()
                        IrisService.instance?.setConversationMemoryEnabled(enabled)
                        Toast.makeText(this,if(enabled) "Session memory enabled" else "Session memory disabled and cleared",Toast.LENGTH_SHORT).show()
                    }
                }
            }.setNegativeButton("Close",null).show()
    }
}
