package com.iris.assistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.*

class VoiceActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var requestId: String
    private var listening = false
    private var submitted = false
    private data class Retained(val text: String,val listening: Boolean)
    @Deprecated("Keep the draft in memory during rotation")
    override fun onRetainNonConfigurationInstance(): Any = Retained(input.text.toString(),listening)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id=intent.getStringExtra("voice_request_id")
        if(id.isNullOrBlank() || IrisService.instance == null) { finish(); return }
        requestId=id
        val retained=lastNonConfigurationInstance as? Retained
        listening=retained?.listening ?: false
        val ui=IrisUi(this)
        window.statusBarColor=ui.background; window.navigationBarColor=ui.background
        window.decorView.systemUiVisibility=0
        val panel=ui.column(24).apply { setBackgroundColor(ui.background) }
        ui.add(panel,ui.text("Talk to Iris",28f,ui.ink,true))
        ui.add(panel,ui.text("Simple commands run after recognition. Review other requests before sending.",15f,ui.muted),8)
        input = ui.field("Review your spoken command").apply {
            minLines=3; maxLines=6; isSaveEnabled=false
            filters=arrayOf(android.text.InputFilter.LengthFilter(10000))
            setText(retained?.text.orEmpty())
        }
        ui.add(panel,ui.text("Voice recognition uses your installed speech provider, which may process audio remotely.",12f,ui.muted),12)
        ui.add(panel,input,16)
        ui.add(panel,ui.button("Speak") { listen() },12)
        ui.add(panel,ui.button("Send request",true) {
            val command = input.text.toString().trim()
            if (command.isNotEmpty()) submit(command)
        },8)
        ui.add(panel,ui.button("Cancel") { finish() },8)
        setContentView(ScrollView(this).apply { isFillViewport=true; setBackgroundColor(ui.background); addView(panel) })
        if(savedInstanceState == null) input.post { if(!isFinishing) listen() }
    }
    override fun onDestroy() {
        if(isFinishing && !submitted && ::requestId.isInitialized) IrisService.instance?.cancelVoice(requestId)
        if(isFinishing) WakeWordService.resume()
        super.onDestroy()
    }
    private fun listen() {
        if(listening || isFinishing || submitted) return
        listening=true
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT,"Speak your request to Iris")
        runCatching { startActivityForResult(intent,42) }.onFailure {
            listening=false
            Toast.makeText(this,"Speech recognition unavailable; type your command instead.",Toast.LENGTH_LONG).show()
        }
    }
    private fun submit(command: String) {
        val service = IrisService.instance
        if(service == null) Toast.makeText(this,"Enable Iris accessibility first",Toast.LENGTH_SHORT).show()
        else if(service.submitVoice(requestId,command)) { submitted=true; finish() }
        else { Toast.makeText(this,"This voice request expired. Open Iris again.",Toast.LENGTH_LONG).show(); finish() }
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode == 42) listening=false
        if (requestCode == 42 && resultCode == RESULT_OK) {
            data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { spoken ->
                input.setText(spoken)
                VoiceAutoDispatch.command(spoken,WakeConfig(this).phrase)?.let { submit(it) }
            }
        } else if(requestCode == 42 && !isFinishing) {
            Toast.makeText(this,"No speech captured. Tap Speak to retry or type your request.",Toast.LENGTH_LONG).show()
        }
    }
}
