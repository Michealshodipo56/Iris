package com.iris.assistant

/** Local, ephemeral command composition. Never writes to preferences or disk. */
class CommandDraft {
    companion object { const val MAX_LENGTH = 10000 }
    var text: String = ""
        private set
    fun update(value: String) { text = value.take(MAX_LENGTH) }
    fun clear() { text = "" }
    fun consume(): String? {
        val command = text.trim().takeIf { it.isNotEmpty() } ?: return null
        clear()
        return command
    }
}
