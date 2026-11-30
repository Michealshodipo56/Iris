package com.iris.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.OpenableColumns
import android.widget.*

class FileActivity : Activity() {
    private lateinit var details: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,32,24,24) }
        details = TextView(this).apply { text = "Select a document to inspect its name, size and type locally." }
        panel.addView(details)
        panel.addView(Button(this).apply { text = "Choose document"; setOnClickListener {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 42)
        } })
        panel.addView(Button(this).apply { text = "Close"; setOnClickListener { finish() } })
        setContentView(panel)
    }
    @Deprecated("Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode != 42 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        details.text = runCatching {
            var name = "Unknown"
            var size = "Unknown"
            contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE),null,null,null)?.use { c ->
                if (c.moveToFirst()) {
                    if (!c.isNull(0)) name = c.getString(0)
                    if (!c.isNull(1)) size = c.getLong(1).toString() + " bytes"
                }
            }
            "Name: " + name + "\nSize: " + size + "\nType: " + (contentResolver.getType(uri) ?: "Unknown")
        }.getOrDefault("Document metadata unavailable")
    }
}
