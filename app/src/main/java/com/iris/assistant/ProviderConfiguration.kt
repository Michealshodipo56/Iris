package com.iris.assistant

import java.net.URI

/** Validate the exact user-selected endpoint without silently changing its destination. */
object ProviderConfiguration {
    fun error(endpoint: String, model: String, key: String): String? {
        val uri = runCatching { URI(endpoint.trim()) }.getOrNull()
        if (endpoint.length > 2048 || uri == null || !uri.scheme.equals("https",true) ||
            uri.host.isNullOrBlank() || uri.userInfo != null || uri.fragment != null ||
            uri.query != null || uri.port !in -1..65535 || uri.port == 0)
            return "Enter an HTTPS endpoint without embedded credentials, query parameters or fragments."
        if (model.isBlank() || model.length > 200 || model.any { it.isISOControl() })
            return "Enter a valid model identifier."
        if (key.length > 8192 || key.any { it.isISOControl() })
            return "The API key contains unsupported characters or is too long."
        return null
    }
}
