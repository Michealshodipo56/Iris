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
    private var pendingDraft: String? = null
    private var pendingSource: android.net.Uri? = null
    private var selectionGeneration = 0L
    private data class Retained(val selected: android.net.Uri?, val draft: String?, val source: android.net.Uri?)
    @Deprecated("Retain picker state in memory during configuration changes")
    override fun onRetainNonConfigurationInstance(): Any = Retained(selected,pendingDraft,pendingSource)
    private fun createText(initial: String = "", editing: Boolean = false) {
        val editor = EditText(this).apply {
            hint = "Enter text for a new document"
            setText(initial)
            minLines = 5
            maxLines = 10
            gravity = android.view.Gravity.TOP
            filters = arrayOf(android.text.InputFilter.LengthFilter(TextDocument.MAX_CHARS))
        }
        android.app.AlertDialog.Builder(this).setTitle(if (editing) "Edit and save a copy" else "Create text document")
            .setView(editor).setNegativeButton("Cancel",null)
            .setPositiveButton("Choose save location") { _, _ ->
                pendingDraft = editor.text.toString()
                pendingSource = if(editing) selected else null
                runCatching {
                    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                        .putExtra(Intent.EXTRA_TITLE,if (editing) "iris-edited.txt" else "iris-note.txt"),43)
                }.onFailure { pendingDraft = null; pendingSource = null; details.text = "Document picker unavailable" }
            }.show()
    }
    private fun editCopy() {
        val uri = selected ?: run { details.text = "Choose a document first"; return }
        val generation = ++selectionGeneration
        details.text = "Reading text document locally…"
        worker.execute {
            val result = runCatching {
                require(contentResolver.getType(uri)?.startsWith("text/") == true)
                val input = contentResolver.openInputStream(uri) ?: error("Document unavailable")
                input.use { TextDocument.read(it) }
            }
            runOnUiThread {
                if (isDestroyed || isFinishing || selected != uri || generation != selectionGeneration) return@runOnUiThread
                result.fold({ createText(it,editing=true) }, {
                    details.text = "Editing requires a valid UTF-8 text document of at most 65,536 characters."
                })
            }
        }
    }
    private fun saveNewDocument(uri: android.net.Uri, draft: String) {
        worker.execute {
            val result = runCatching {
                val output = contentResolver.openOutputStream(uri,"w") ?: error("Unable to open output")
                output.use { it.write(draft.toByteArray(Charsets.UTF_8)) }
                "Text document saved"
            }.getOrDefault("Document could not be saved")
            runOnUiThread { if (!isDestroyed) details.text = result }
        }
    }
    private fun preview() {
        val uri = selected ?: return
        val generation = ++selectionGeneration
        worker.execute {
            val value = runCatching {
                if (contentResolver.getType(uri)?.startsWith("text/") != true) return@runCatching "Preview is limited to text documents."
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
            runOnUiThread { if (!isDestroyed && selected == uri && generation == selectionGeneration) details.text = value }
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
        (lastNonConfigurationInstance as? Retained)?.let {
            selected = it.selected; pendingDraft = it.draft; pendingSource = it.source
        }
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,32,24,24) }
        details = TextView(this).apply { text = "Select a document to inspect its name, size and type locally." }
        panel.addView(details)
        panel.addView(Button(this).apply { text = "Choose document"; setOnClickListener {
            selectionGeneration++
            runCatching { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 42) }
                .onFailure { details.text = "Document picker unavailable" }
        } })
        panel.addView(Button(this).apply { text = "Preview text locally"; setOnClickListener { preview() } })
        panel.addView(Button(this).apply { text = "Share selected document"; setOnClickListener { share() } })
        panel.addView(Button(this).apply { text = "Create text document"; setOnClickListener { createText() } })
        panel.addView(Button(this).apply { text = "Edit and save a copy"; setOnClickListener { editCopy() } })
        panel.addView(Button(this).apply { text = "Close"; setOnClickListener { finish() } })
        setContentView(ScrollView(this).apply { addView(panel) })
        selected?.let { showMetadata(it) }
    }
    @Deprecated("Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode == 43) {
            val draft = pendingDraft
            pendingDraft = null
            val source = pendingSource
            pendingSource = null
            val destination = data?.data
            if (resultCode == RESULT_OK && destination != null && draft != null) {
                if (destination == source || destination == selected) details.text = "Choose a new document; the original was not changed"
                else saveNewDocument(destination,draft)
            }
            else if (resultCode == RESULT_OK) details.text = "Draft unavailable; create the document again"
            return
        }
        if (requestCode != 42 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        selected = uri
        showMetadata(uri)
    }
    private fun showMetadata(uri: android.net.Uri) {
        val generation = ++selectionGeneration
        details.text = "Reading document information…"
        worker.execute {
        val result = runCatching {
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
        runOnUiThread { if (!isDestroyed && selected == uri && generation == selectionGeneration) details.text = result }
        }
    }
}
