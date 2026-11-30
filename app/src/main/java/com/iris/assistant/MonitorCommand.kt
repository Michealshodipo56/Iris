package com.iris.assistant

/** Explicit completion labels only; no inferred application or background activity. */
object MonitorCommand {
    enum class Mode { SCREEN, NOTIFICATION, EITHER }
    data class Request(val mode: Mode, val label: String, val minutes: Int)
    private val duration = Regex("\\s+for\\s+(\\d+)\\s+minutes?$", RegexOption.IGNORE_CASE)
    fun isWatch(raw: String): Boolean = listOf("watch","notify me when","alert me when").any {
        raw.trim().equals(it,true) || raw.trim().startsWith(it+" ",true)
    }
    fun parse(raw: String): Request? {
        val input = raw.trim()
        if (input.equals("watch notification",true)) return null
        val prefixes = listOf(
            "watch notification " to Mode.NOTIFICATION,
            "notify me when " to Mode.EITHER,
            "alert me when " to Mode.EITHER,
            "watch " to Mode.SCREEN
        )
        val prefix = prefixes.firstOrNull { input.startsWith(it.first,true) } ?: return null
        var label = input.substring(prefix.first.length).trim()
        val match = duration.find(label)
        val minutes = if (match == null) 30 else (match.groupValues[1].toIntOrNull() ?: return null)
        if (minutes !in 1..120) return null
        if (match != null) label = label.substring(0,match.range.first).trim()
        if (label.startsWith('"') || label.endsWith('"')) {
            if (label.length < 2 || !label.startsWith('"') || !label.endsWith('"')) return null
            label = label.substring(1,label.length-1).trim()
        }
        if (label.isBlank() || label.length > 500) return null
        return Request(prefix.second,label,minutes)
    }
}
