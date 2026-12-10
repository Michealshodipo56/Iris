package com.iris.assistant

/** Known OpenAI-compatible routes. Custom providers remain available. */
object ProviderCatalog {
    data class Profile(val id: String, val label: String, val endpoint: String, val needsKey: Boolean = true)
    val profiles = listOf(
        Profile("gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"),
        Profile("openrouter", "OpenRouter", "https://openrouter.ai/api/v1/chat/completions"),
        Profile("groq", "Groq", "https://api.groq.com/openai/v1/chat/completions"),
        Profile("openai", "OpenAI", "https://api.openai.com/v1/chat/completions"),
        Profile("custom", "Custom compatible provider", "", false)
    )
    fun byId(id: String): Profile = profiles.firstOrNull { it.id == id } ?: profiles.last()
    /** Only signatures that identify a single known provider. Never probe unknown hosts with a key. */
    fun identify(key: String): Profile? {
        val id = when {
            key.startsWith("sk-or-v1-") -> "openrouter"
            key.startsWith("gsk_") -> "groq"
            key.startsWith("AIza") -> "gemini"
            key.startsWith("sk-proj-") || key.startsWith("sk-svcacct-") -> "openai"
            else -> return null
        }
        return byId(id)
    }
}
