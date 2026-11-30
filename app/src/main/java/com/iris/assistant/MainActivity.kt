package com.iris.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*
import android.view.ViewGroup

class MainActivity : Activity() {
    private val bell by lazy { BellAlert(this) }
    override fun onDestroy() { bell.stop(); super.onDestroy() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32,48,32,32) }
        fun label(s: String) { layout.addView(TextView(this).apply { text = s; textSize = 17f; setPadding(0,12,0,12) }) }
        fun button(s: String, action: () -> Unit) { layout.addView(Button(this).apply { text = s; setOnClickListener { action() } }) }
        label("IRIS • Device assistant")
        button("Configure AI provider") {
            val fields = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,12,24,12) }
            val endpoint = EditText(this).apply { hint = "HTTPS chat completions endpoint" }
            val model = EditText(this).apply { hint = "Model identifier" }
            val key = EditText(this).apply { hint = "API key (session only)"; inputType = 129 }
            val consent = CheckBox(this).apply { text = "Allow visible screen labels and task instructions to be sent to this provider during AI tasks" }
            listOf(endpoint,model,key,consent).forEach { fields.addView(it) }
            android.app.AlertDialog.Builder(this).setTitle("AI provider").setView(fields)
                .setNegativeButton("Cancel",null).setPositiveButton("Enable") { _, _ ->
                    val service = IrisService.instance
                    val url = runCatching { java.net.URL(endpoint.text.toString().trim()) }.getOrNull()
                    if (service == null || !consent.isChecked || url == null || url.protocol != "https" || url.userInfo != null || model.text.isBlank()) {
                        Toast.makeText(this,"Enable accessibility, enter a valid HTTPS endpoint and model, and approve screen sharing.",Toast.LENGTH_LONG).show()
                    } else {
                        service.configurePlanner(endpoint.text.toString().trim(),model.text.toString().trim(),key.text.toString())
                        key.text.clear()
                        Toast.makeText(this,"Provider configured for this service session",Toast.LENGTH_SHORT).show()
                    }
                }.show()
        }
        button("Inspect a document") { startActivity(Intent(this,FileActivity::class.java)) }
        button("Disconnect AI provider") { IrisService.instance?.disconnectPlanner() }
        label("Last session: " + getSharedPreferences("iris_status", MODE_PRIVATE).getString("last_status", "Not started"))
        label("Enable accessibility, open your chosen ChatGPT conversation, then start a bounded session. Keep the phone unlocked. Iris stops on uncertain controls or limits.")
        val prompt = EditText(this).apply { setText("Continue the remaining implementation. Report completion or blockers. End your response with IRIS_DONE if complete, or IRIS_BLOCKED if you cannot proceed."); hint = "Continuation prompt" }
        layout.addView(prompt, ViewGroup.LayoutParams(-1,-2))
        val count = EditText(this).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER; setText("10"); hint = "Maximum submissions" }
        label("Maximum submissions (1–30)")
        layout.addView(count)
        val minutes = EditText(this).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER; setText("30"); hint = "Session minutes" }
        label("Session duration (5–120 minutes)")
        layout.addView(minutes)
        val adapter = AndroidAppAdapter(this)
        fun launchChat(): Boolean {
            val result = adapter.execute(DeviceAction.OpenApp("com.openai.chatgpt"))
            if (result is ActionResult.Failed) Toast.makeText(this,result.reason,Toast.LENGTH_LONG).show()
            return result == ActionResult.Completed
        }
        button("Open ChatGPT") { launchChat() }
        button("Enable optional notification monitoring") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        label("Notification monitoring matches only the selected app and exact completion label; enable only if needed.")
        button("Enable accessibility") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        button("Open ChatGPT and arm Iris") {
            val service = IrisService.instance
            if (service == null || prompt.text.isBlank()) {
                Toast.makeText(this,"Enable Iris and install ChatGPT; enter a prompt.",Toast.LENGTH_LONG).show()
            } else if (launchChat()) {
                service.arm(prompt.text.toString(), count.text.toString().toIntOrNull() ?: 10, minutes.text.toString().toIntOrNull() ?: 30)
            }
        }
        button("Inspect ChatGPT controls") {
            val service = IrisService.instance
            if (service != null && launchChat()) { service.armDiagnostics() }
            else Toast.makeText(this,"Enable Iris and install ChatGPT first",Toast.LENGTH_SHORT).show()
        }
        label("For any app, open it and enter inspect screen in the floating Iris panel. This saves a structural control report locally without screen text.")
        button("View control report") {
            val report = getSharedPreferences("iris_status", MODE_PRIVATE).getString("diagnostics", "") ?: ""
            val view = TextView(this).apply { text = report.ifBlank { "No report yet" }; setTextIsSelectable(true); setPadding(20,20,20,20) }
            android.app.AlertDialog.Builder(this).setTitle("Local control report").setView(ScrollView(this).apply { addView(view) })
                .setPositiveButton("Close",null).setNeutralButton("Copy") { _, _ ->
                    (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Iris controls",report))
                }.show()
        }
        button("Clear local control report") {
            getSharedPreferences("iris_status", MODE_PRIVATE).edit().remove("diagnostics").apply()
            Toast.makeText(this,"Control report cleared",Toast.LENGTH_SHORT).show()
        }
        button("Test attention bell") { bell.ring() }
        button("Silence bell") { bell.stop() }
        button("Stop Iris") { IrisService.instance?.cancelAll() }
        label("Visual tasks: enter Visual task followed by your goal in the companion. Android 11+ and a vision-capable provider required. Each screenshot requires separate approval and may include sensitive visible information.")
        label("Local controls work without a provider. AI tasks may transmit visible screen labels and instructions to your chosen provider only after consent. Avoid sensitive screens. Provider credentials are held in memory.")
        setContentView(ScrollView(this).apply { addView(layout) })
    }
}
