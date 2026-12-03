package com.iris.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.OpenableColumns
import android.widget.*

class FileActivity : Activity() {
    private lateinit var details: TextView
    private var selected: android.net.Uri? = null
    private var worker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private class SaveState {
        var message: String? = null
        var writing = false
        var listener: ((String) -> Unit)? = null
    }
    private var saveState = SaveState()
    private var editorDraft: String? = null
    private var editorSource: android.net.Uri? = null
    private var editorOriginal = ""
    private var reviewing = false
    private var editorDialog: android.app.AlertDialog? = null
    override fun onDestroy() {
        saveState.listener = null
        editorDialog?.setOnDismissListener(null)
        editorDialog?.dismiss()
        if (!isChangingConfigurations) worker.shutdown()
        super.onDestroy()
    }
    private var pendingDraft: String? = null
    private var pendingSource: android.net.Uri? = null
    private var selectionGeneration = 0L
    private data class Retained(val selected: android.net.Uri?, val draft: String?, val source: android.net.Uri?,
        val editor: String?, val editorSource: android.net.Uri?, val original: String, val reviewing: Boolean,
        val worker: java.util.concurrent.ExecutorService, val save: SaveState)
    @Deprecated("Retain picker state in memory during configuration changes")
    override fun onRetainNonConfigurationInstance(): Any = Retained(selected,pendingDraft,pendingSource,editorDraft,editorSource,editorOriginal,reviewing,worker,saveState)
    private fun createText(initial: String = "", source: android.net.Uri? = null, original: String = initial) {
        if (saveState.writing || pendingDraft != null) { details.text = "Finish or cancel the current save first"; return }
        val editing = source != null
        reviewing=false
        editorDraft = initial; editorSource = source; editorOriginal = original
        val editor = EditText(this).apply {
            hint = "Enter text for a new document"
            isSaveEnabled = false
            setText(initial)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { editorDraft = s?.toString().orEmpty() }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
            minLines = 5
            maxLines = 10
            gravity = android.view.Gravity.TOP
            filters = arrayOf(android.text.InputFilter.LengthFilter(TextDocument.MAX_CHARS))
        }
        editorDialog = android.app.AlertDialog.Builder(this).setTitle(if (editing) "Edit and save a copy" else "Create text document")
            .setView(editor).setNegativeButton("Cancel",null)
            .setPositiveButton("Choose save location") { _, _ ->
                val draft = editor.text.toString()
                if (source == null) chooseDestination(draft,null)
                else reviewCopy(draft,source,original)
            }.create().also { dialog ->
                dialog.setOnDismissListener { if (editorDialog === dialog) clearEditor() }
                dialog.show()
            }
    }
    private fun clearEditor() {
        editorDraft=null; editorSource=null; editorOriginal=""; editorDialog=null; reviewing=false
    }
    private fun reviewCopy(draft: String, source: android.net.Uri, original: String) {
        editorDraft=draft; editorSource=source; editorOriginal=original; reviewing=true
        val review = TextView(this).apply {
            text=DocumentChanges.summary(original,draft)
            setTextIsSelectable(true); isSaveEnabled=false; setPadding(24,24,24,24)
        }
        editorDialog=android.app.AlertDialog.Builder(this).setTitle("Review your copy")
            .setMessage("The selected original will be preserved. Choose a new document for these changes.")
            .setView(ScrollView(this).apply { addView(review) })
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Choose save location") { _, _ -> chooseDestination(draft,source) }
            .create().also { dialog ->
                dialog.setOnDismissListener { if (editorDialog === dialog) clearEditor() }
                dialog.show()
            }
    }
    private fun chooseDestination(draft: String, source: android.net.Uri?) {
        if (pendingDraft != null || saveState.writing) return
        pendingDraft=draft; pendingSource=source
        runCatching {
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                .putExtra(Intent.EXTRA_TITLE,if(source != null) "iris-edited.txt" else "iris-note.txt"),43)
        }.onFailure { pendingDraft=null; pendingSource=null; details.text="Document picker unavailable" }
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
                result.fold({ createText(it,source=uri) }, {
                    details.text = "Editing requires a valid UTF-8 text document of at most 65,536 characters."
                })
            }
        }
    }
    private fun saveNewDocument(uri: android.net.Uri, draft: String) {
        if (saveState.writing) return
        val state=saveState
        val resolver=applicationContext.contentResolver
        val main=android.os.Handler(android.os.Looper.getMainLooper())
        state.writing=true
        state.message="Saving the approved copy…"
        details.text=state.message
        worker.execute {
            val result=runCatching {
                val output=resolver.openOutputStream(uri,"wt") ?: error("Unable to open output")
                output.use { it.write(draft.toByteArray(Charsets.UTF_8)) }
                "Text document saved"
            }.getOrDefault("Document could not be saved completely; check the destination before trying again")
            main.post {
                state.writing=false; state.message=result
                state.listener?.invoke(result)
            }
        }
    }
    private fun preview() {
        val uri = selected ?: return
        val generation = ++selectionGeneration
        worker.execute {
            val value = runCatching {
                if (contentResolver.getType(uri)?.startsWith("text/") != true) return@runCatching "Preview is limited to text documents."
                val input=contentResolver.openInputStream(uri) ?: error("Document unavailable")
                val text=input.use { TextDocument.read(it) }
                text.take(16384) + if(text.length > 16384) "\n[Preview truncated]" else ""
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
            editorDraft=it.editor; editorSource=it.editorSource; editorOriginal=it.original; reviewing=it.reviewing
            worker.shutdown(); worker=it.worker; saveState=it.save
        }
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,32,24,24) }
        details = TextView(this).apply { text = "Select a document to inspect its name, size and type locally."; setTextIsSelectable(true); isSaveEnabled=false }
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
        saveState.listener = { message -> if (!isDestroyed && !isFinishing) details.text=message }
        when {
            saveState.message != null -> details.text=saveState.message
            selected != null -> showMetadata(selected!!)
        }
        editorDraft?.let { if (reviewing && editorSource != null) reviewCopy(it,editorSource!!,editorOriginal) else createText(it,editorSource,editorOriginal) }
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
                if (DocumentUris.same(destination,source) || DocumentUris.same(destination,selected)) details.text = "Choose a new document; the original was not changed"
                else saveNewDocument(destination,draft)
            }
            else if (resultCode == RESULT_OK) details.text = "Draft unavailable; create the document again"
            return
        }
        if (requestCode != 42 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        selected = uri
        saveState.message=null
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
