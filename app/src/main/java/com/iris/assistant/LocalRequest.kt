package com.iris.assistant

/** Local requests are exact and deliberately do not consume compound task instructions. */
sealed interface LocalRequest {
    data class Open(val name: String): LocalRequest
    data object Home: LocalRequest
    data object Back: LocalRequest
    data object Stop: LocalRequest
    data object Apps: LocalRequest
    companion object {
        fun parse(raw: String): LocalRequest? {
            val value = raw.trim().trimEnd('.','!','?').trim()
            if(value.isEmpty() || value.length > 240) return null
            val normalized = value.lowercase().replace(Regex("\\s+")," ")
            when(normalized) {
                "go home", "home screen", "return to home screen", "go to home screen",
                "close current app", "close this app", "leave this app", "exit this app" -> return Home
                "go back", "back", "previous screen" -> return Back
                "stop", "cancel task", "stop current task", "cancel current task" -> return Stop
                "show installed apps", "list installed apps", "what apps can you open" -> return Apps
            }
            val match = Regex("^(?:please\\s+)?(?:open|launch|start)\\s+(.+)$",RegexOption.IGNORE_CASE).matchEntire(value) ?: return null
            val name = match.groupValues[1].trim().removeSurrounding("\"").trim()
            if(name.isEmpty() || name.length > 200 || Regex("\\b(?:and|then|after|before|while)\\b",RegexOption.IGNORE_CASE).containsMatchIn(name)) return null
            return Open(name)
        }
    }
}
