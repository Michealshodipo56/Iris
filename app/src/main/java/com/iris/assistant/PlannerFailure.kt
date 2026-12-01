package com.iris.assistant

class PlannerFailure(val publicReason: String) : Exception(publicReason) {
    companion object {
        fun fromHttp(code: Int): PlannerFailure = PlannerFailure(when(code) {
            401,403 -> "AI provider rejected authentication or access"
            404 -> "AI provider endpoint or model not found"
            429 -> "AI provider rate or usage limit reached"
            in 500..599 -> "AI provider temporarily unavailable"
            else -> "AI provider rejected request (HTTP $code)"
        })
        fun describe(error: Throwable): String = when(error) {
            is PlannerFailure -> error.publicReason
            is java.net.SocketTimeoutException -> "AI provider connection timed out"
            is java.net.UnknownHostException -> "AI provider host could not be resolved"
            is javax.net.ssl.SSLException -> "AI provider secure connection failed"
            is org.json.JSONException, is IllegalArgumentException -> "AI provider returned an invalid action or response"
            else -> "Planner request failed"
        }
    }
}
