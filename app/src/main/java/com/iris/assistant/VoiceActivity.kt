package com.iris.assistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.*

class VoiceActivity : Activity() {
    private lateinit var input: EditText
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui=IrisUi(this)
        window.statusBarColor=ui.background; window.navigationBarColor=ui.background
        window.decorView.systemUiVisibility=0
        val panel=ui.column(24).apply { setBackgroundColor(ui.background) }
        ui.add(panel,ui.text("Talk to Iris",28f,ui.ink,true))
        ui.add(panel,ui.text("Say what you want done, then review your request.",15f,ui.muted),8)
        input = ui.field("Review your spoken command").apply { minLines=3; maxLines=6 }
        ui.add(panel,ui.text("Voice recognition uses your installed speech provider, which may process audio remotely.",12f,ui.muted),12)
        ui.add(panel,input,16)
        ui.add(panel,ui.button("Speak") { listen() },12)
        ui.add(panel,ui.button("Send request",true) {
            val command = input.text.toString().trim()
            if (command.isNotEmpty()) {
                val service = IrisService.instance
                if (service == null) Toast.makeText(this@VoiceActivity,"Enable Iris accessibility first",Toast.LENGTH_SHORT).show()
                else { finish(); service.submitVoice(command) }
            }
        },8)
        ui.add(panel,ui.button("Cancel") { finish() },8)
        setContentView(ScrollView(this).apply { isFillViewport=true; setBackgroundColor(ui.background); addView(panel) })
        if(savedInstanceState == null) input.post { if(!isFinishing) listen() }
    }
    private fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
        runCatching { startActivityForResult(intent,42) }.onFailure {
            Toast.makeText(this,"Speech recognition unavailable; type your command instead.",Toast.LENGTH_LONG).show()
        }
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode == 42 && resultCode == RESULT_OK) {
            data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { input.setText(it) }
        }
    }
}
