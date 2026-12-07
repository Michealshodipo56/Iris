package com.iris.assistant

/** Bounded local review, never a remote prompt or a persisted document history. */
object DocumentChanges {
    fun summary(original: String, edited: String): String {
        require(original.length <= TextDocument.MAX_CHARS && edited.length <= TextDocument.MAX_CHARS)
        if (original == edited) return "No text changes. Saving creates a separate copy."
        val before=original.split('\n')
        val after=edited.split('\n')
        var first=0
        while (first < minOf(before.size,after.size) && before[first] == after[first]) first++
        fun excerpt(lines: List<String>): String {
            val value=lines.drop(first).take(8).joinToString("\n").take(1200)
            return value.ifEmpty { "[End of document]" }
        }
        return "Original: ${original.length} characters · ${before.size} lines\n" +
            "Copy: ${edited.length} characters · ${after.size} lines\n" +
            "First difference: line ${first+1}\n\nOriginal excerpt:\n" + excerpt(before) +
            "\n\nCopy excerpt:\n" + excerpt(after) + "\n\nExcerpts are limited. Review the full text in the editor before saving."
    }
}
