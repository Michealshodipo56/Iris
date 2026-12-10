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
    private lateinit var stateLabel: TextView
    private lateinit var providerLabel: TextView
    private lateinit var notificationLabel: TextView
    private lateinit var activation: Button
    private lateinit var appearanceLabel: TextView
    private lateinit var bellLabel: TextView
    private lateinit var wakeLabel: TextView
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
        if (!::stateLabel.isInitialized) return
        val service = IrisService.instance
        stateLabel.text = when { service == null -> "Inactive · Enable Iris to begin"; service.companionUnavailable() -> "Needs attention · Companion could not appear"; else -> "Active · Available over your apps" }
        stateLabel.setTextColor(if(service != null) ui.mint else ui.muted)
        activation.text = if(service != null) "Turn Iris off" else "Activate Iris"
        providerLabel.text = if(service?.hasPlanner() == true) "Configured for this session" else "Not configured · Connect an AI model"
        appearanceLabel.text = "${companionPreferences.sizeDp} dp · " + if(companionPreferences.animate) "Animated" else "Reduced motion"
        bellLabel.text = if(companionPreferences.bellEnabled) "Enabled · Manage completion sound" else "Muted · Visual updates only"
        val wake=WakeConfig(this)
        if(wake.enabled && !WakeWordService.running() && wake.state.startsWith("Listening")) { wake.enabled=false; wake.state="Stopped by Android · tap to restart" }
        wakeLabel.text = wake.state
        val listeners = Settings.Secure.getString(contentResolver,"enabled_notification_listeners").orEmpty()
        notificationLabel.text = if(listeners.split(':').any { android.content.ComponentName.unflattenFromString(it)?.packageName == packageName })
            "Notification access enabled" else "Optional · Not enabled"
    }
    private fun section(root: LinearLayout,title: String) {
        ui.add(root,ui.text(title,13f,ui.muted,true),26)
    }
    private fun setting(parent: LinearLayout,title: String,subtitle: String,action: () -> Unit): TextView {
        val row = LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            setPadding(ui.dp(14),ui.dp(14),ui.dp(14),ui.dp(14))
            background=ui.ripple(ui.surface,16,ui.border)
            isClickable=true; isFocusable=true
            setOnClickListener { action() }
        }
        val words = ui.column()
        ui.add(words,ui.text(title,16f,ui.ink,true))
        val description = ui.text(subtitle,13f,ui.muted)
        ui.add(words,description,4)
        row.addView(words,LinearLayout.LayoutParams(0,-2,1f))
        row.addView(ui.text("›",25f,ui.accent).apply { gravity=Gravity.CENTER },LinearLayout.LayoutParams(ui.dp(26),-2))
        ui.add(parent,row,8)
        return description
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = IrisUi(this)
        window.statusBarColor = ui.background
        window.navigationBarColor = ui.background
        window.decorView.systemUiVisibility = 0
        val root = ui.column().apply {
            setPadding(ui.dp(22),ui.dp(24),ui.dp(22),ui.dp(32))
            setBackgroundColor(ui.background)
        }
        val heading=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
        heading.addView(ui.text("iris",34f,ui.ink,true),LinearLayout.LayoutParams(0,-2,1f))
        heading.addView(ui.text("PERSONAL ASSISTANT",10f,ui.muted,true))
        ui.add(root,heading)
        ui.add(root,ui.text("Your phone. Your companion.",15f,ui.muted),4)
        val hero=ui.card()
        val robot=RobotView(this,animate=false).apply { isClickable=false; contentDescription="Iris companion" }
        hero.addView(robot,LinearLayout.LayoutParams(ui.dp(104),ui.dp(104)).apply { gravity=Gravity.CENTER_HORIZONTAL })
        ui.add(hero,ui.text("Meet Iris",26f,ui.ink,true).apply { gravity=Gravity.CENTER },6)
        ui.add(hero,ui.text("A little assistant that stays with you, wherever you go on your phone.",15f,ui.muted).apply { gravity=Gravity.CENTER },8)
        stateLabel=ui.text("",13f,ui.mint,true).apply { gravity=Gravity.CENTER }
        ui.add(hero,stateLabel,18)
        activation=ui.button("Activate Iris",true) {
            val service=IrisService.instance
            if(service == null) startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            else AlertDialog.Builder(this).setTitle("Turn Iris off?")
                .setMessage("This hides your companion and stops active tasks. You can activate it again anytime.")
                .setNegativeButton("Cancel",null).setPositiveButton("Turn off") { _,_ -> service.deactivate(); refresh() }.show()
        }
        ui.add(hero,activation,12)
        ui.add(hero,ui.text("Tap the floating companion to speak or type. Drag it anywhere on your screen.",13f,ui.muted).apply { gravity=Gravity.CENTER },10)
        ui.add(root,hero,24)
        section(root,"AI & CONNECTION")
        providerLabel=setting(root,"Configure AI provider","") { configureProvider() }
        section(root,"COMPANION")
        appearanceLabel=setting(root,"Appearance & position","") { configureAppearance() }
        wakeLabel=setting(root,"Wake phrase","") { configureWake() }
        section(root,"PERMISSIONS & ALERTS")
        setting(root,"Accessibility","Manage the companion's screen access") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        notificationLabel=setting(root,"Notification access","") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        bellLabel=setting(root,"Attention bell","") { configureBell() }
        section(root,"TOOLS & SUPPORT")
        setting(root,"Inspect a document","Open, preview and edit a local text copy") { startActivity(Intent(this,FileActivity::class.java)) }
        setting(root,"Privacy & diagnostics","Manage connection and local control reports") { privacy() }
        ui.add(root,ui.text("Iris works through Android's available controls. Some apps restrict automation. Important actions need your approval.",12f,ui.muted),24)
        setContentView(ScrollView(this).apply { isFillViewport=true; addView(root); setBackgroundColor(ui.background) })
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
