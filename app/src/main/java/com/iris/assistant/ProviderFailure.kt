package com.iris.assistant

class ProviderFailure(val kind: Kind) : Exception(kind.name) {
    enum class Kind(val userMessage: String) {
        AUTH("AI provider failed: check API credentials and permissions"),
        MODEL("AI provider failed: check endpoint and model identifier"),
        LIMIT("AI provider rate or quota limit reached; task stopped"),
        SERVER("AI provider failed: service temporarily unavailable"),
        REQUEST("AI provider rejected the request; check model compatibility"),
        RESPONSE("AI provider returned an invalid action; task stopped"),
        TIMEOUT("AI provider request timed out; task stopped"),
        NETWORK("AI provider connection failed; check network and HTTPS endpoint")
    }
    companion object {
        fun fromHttp(code: Int): Kind = when(code) {
            401,403 -> Kind.AUTH
            404 -> Kind.MODEL
            429 -> Kind.LIMIT
            in 500..599 -> Kind.SERVER
            else -> Kind.REQUEST
        }
        fun describe(error: Throwable): String = when(error) {
            is ProviderFailure -> error.kind.userMessage
            is java.net.SocketTimeoutException -> Kind.TIMEOUT.userMessage
            is java.io.IOException -> Kind.NETWORK.userMessage
            else -> Kind.RESPONSE.userMessage
        }
    }
}
