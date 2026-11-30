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
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,24,24,24) }
        input = EditText(this).apply { hint = "Review your spoken command" }
        panel.addView(TextView(this).apply { text = "Voice recognition uses your installed speech provider, which may process audio remotely." })
        panel.addView(input)
        panel.addView(Button(this).apply { text = "Speak"; setOnClickListener { listen() } })
        panel.addView(Button(this).apply { text = "Submit"; setOnClickListener {
            val command = input.text.toString().trim()
            if (command.isNotEmpty()) {
                val service = IrisService.instance
                if (service == null) Toast.makeText(this@VoiceActivity,"Enable Iris accessibility first",Toast.LENGTH_SHORT).show()
                else { finish(); service.submitVoice(command) }
            }
        } })
        setContentView(panel)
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
