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
        label("IRIS • Conversation supervisor")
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
        button("View control report") {
            val report = getSharedPreferences("iris_status", MODE_PRIVATE).getString("diagnostics", "") ?: ""
            val view = TextView(this).apply { text = report.ifBlank { "No report yet" }; setTextIsSelectable(true); setPadding(20,20,20,20) }
            android.app.AlertDialog.Builder(this).setTitle("Local control report").setView(ScrollView(this).apply { addView(view) })
                .setPositiveButton("Close",null).setNeutralButton("Copy") { _, _ ->
                    (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Iris controls",report))
                }.show()
        }
        button("Test attention bell") { bell.ring() }
        button("Silence bell") { bell.stop() }
        button("Stop Iris") { IrisService.instance?.stop("Stopped by user") }
        label("Iris only accesses ChatGPT in this release. Screen content stays on device. No passwords, screenshots, or external model credentials are collected.")
        setContentView(ScrollView(this).apply { addView(layout) })
    }
}
