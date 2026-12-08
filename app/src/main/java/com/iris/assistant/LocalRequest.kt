package com.iris.assistant

/** Local requests are exact and deliberately do not consume compound task instructions. */
sealed interface LocalRequest {
    data class Open(val name: String): LocalRequest
    data class Close(val name: String): LocalRequest
    data object Home: LocalRequest
    data object Back: LocalRequest
    data object Stop: LocalRequest
    data object Deactivate: LocalRequest
    data object Apps: LocalRequest
    data object Help: LocalRequest
    data object CurrentApp: LocalRequest
    data class Scroll(val forward: Boolean): LocalRequest
    companion object {
        fun parse(raw: String, wakePhrase: String = WakeConfig.DEFAULT): LocalRequest? {
            val value = raw.trim().trimEnd('.','!','?').trim()
            if(value.isEmpty() || value.length > 240) return null
            val wake = wakePhrase.trim().takeIf { it.isNotEmpty() }
            val prefix = wake?.let { Regex("^${Regex.escape(it)}[, ]+",RegexOption.IGNORE_CASE) }
            val afterWake = prefix?.replace(value, "") ?: value
            val cleaned = afterWake.replace(Regex("^(?:iris[, ]+)?(?:(?:could|can|would) you (?:please )?|please )", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+"), " ")
            val normalized = cleaned.lowercase(java.util.Locale.ROOT)
            when(normalized) {
                "close iris", "turn off iris", "deactivate iris", "shut down iris", "stop iris" -> return Deactivate
                "close" -> if(afterWake != value) return Deactivate
                "go home", "home", "home screen", "return to home screen", "go to home screen",
                "close current app", "close this app", "leave this app", "exit this app" -> return Home
                "go back", "back", "previous screen", "take me back" -> return Back
                "stop", "cancel task", "stop current task", "cancel current task" -> return Stop
                "show installed apps", "list installed apps", "what apps can you open" -> return Apps
                "help", "what can you do", "show commands" -> return Help
                "current app", "what app is open", "which app is open" -> return CurrentApp
                "scroll down", "scroll forward", "move down" -> return Scroll(true)
                "scroll up", "scroll backward", "move up" -> return Scroll(false)
            }
            val match = Regex("^(open|launch|start|go to|take me to|switch to|close|exit|leave) (.+)$",RegexOption.IGNORE_CASE).matchEntire(cleaned) ?: return null
            val name = match.groupValues[2].trim().removeSurrounding("\"").trim()
                .replace(Regex("^(?:the|my) (?:app |application )?",RegexOption.IGNORE_CASE), "")
                .replace(Regex(" (?:app|application)$",RegexOption.IGNORE_CASE), "")
            if(name.isEmpty() || name.length > 200 || Regex("\\b(?:and|then|after|before|while|with|to send|to delete)\\b",RegexOption.IGNORE_CASE).containsMatchIn(name)) return null
            return if(match.groupValues[1].lowercase(java.util.Locale.ROOT) in setOf("close","exit","leave")) Close(name) else Open(name)
        }
    }
}
