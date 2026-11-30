package com.iris.assistant

/** Structural diagnostics only. Never copy labels, text digests or input contents. */
object ControlReport {
    private fun safe(value: String) = value.take(200).filter { it.isLetterOrDigit() || it in "._:/-$" }
    fun format(screen: ScreenController.Snapshot): String = buildString {
        appendLine("Application: " + safe(screen.packageName))
        appendLine("Window: " + screen.windowId)
        appendLine("Controls: " + screen.elements.size)
        screen.elements.take(1500).forEach { e ->
            appendLine("index=${e.index} role=${safe(e.role)} id=${safe(e.resourceId)} " +
                "clickable=${e.clickable} clickTarget=${e.clickTarget ?: "-"} editable=${e.editable} " +
                "focused=${e.focused} longPress=${e.longClickable} scrollable=${e.scrollable} " +
                "copy=${e.canCopy} paste=${e.canPaste} submit=${e.canSubmit} selectAll=${e.canSelectAll}")
        }
    }
}
