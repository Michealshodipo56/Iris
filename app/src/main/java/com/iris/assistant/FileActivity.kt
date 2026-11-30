package com.iris.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.OpenableColumns
import android.widget.*

class FileActivity : Activity() {
    private lateinit var details: TextView
    private var selected: android.net.Uri? = null
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()
    override fun onDestroy() { worker.shutdownNow(); super.onDestroy() }
    private fun preview() {
        val uri = selected ?: return
        if (contentResolver.getType(uri)?.startsWith("text/") != true) {
            details.text = "Preview is limited to text documents."; return
        }
        worker.execute {
            val value = runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    val buffer = CharArray(16385)
                    var n = 0
                    while (n < buffer.size) {
                        val count = reader.read(buffer,n,buffer.size-n)
                        if (count <= 0) break
                        n += count
                    }
                    String(buffer,0,minOf(n,16384)) + if (n > 16384) "\n[Preview truncated]" else ""
                } ?: "Unable to open document"
            }.getOrDefault("Unable to read document")
            runOnUiThread { if (!isDestroyed && selected == uri) details.text = value }
        }
    }
    private fun share() {
        val uri = selected ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = contentResolver.getType(uri) ?: "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM,uri)
            clipData = android.content.ClipData.newRawUri("Selected document",uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(Intent.createChooser(intent,"Share selected document")) }
            .onFailure { details.text = "No sharing application available" }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,32,24,24) }
        details = TextView(this).apply { text = "Select a document to inspect its name, size and type locally." }
        panel.addView(details)
        panel.addView(Button(this).apply { text = "Choose document"; setOnClickListener {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 42)
        } })
        panel.addView(Button(this).apply { text = "Preview text locally"; setOnClickListener { preview() } })
        panel.addView(Button(this).apply { text = "Share selected document"; setOnClickListener { share() } })
        panel.addView(Button(this).apply { text = "Close"; setOnClickListener { finish() } })
        setContentView(ScrollView(this).apply { addView(panel) })
    }
    @Deprecated("Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode != 42 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        selected = uri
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
