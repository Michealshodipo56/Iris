package com.iris.assistant.fixtures

import android.app.Activity
import android.os.Bundle
import android.widget.*

/** Packaged only in the instrumentation APK; never shipped inside Iris. */
class ControlFixtureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(24,80,24,24) }
        val status=TextView(this).apply { text="Iris fixture ready" }
        panel.addView(status)
        panel.addView(Button(this).apply {
            text="Change fixture status"
            setOnClickListener { status.text="Iris fixture changed" }
        })
        panel.addView(EditText(this).apply { hint="Harmless fixture input"; isSaveEnabled=false })
        setContentView(panel)
    }
}
