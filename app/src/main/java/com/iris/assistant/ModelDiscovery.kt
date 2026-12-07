package com.iris.assistant

import java.net.URI
import org.json.JSONObject

/** Optional OpenAI-compatible /models capability; manual model entry remains available. */
object ModelDiscovery {
    fun url(chatEndpoint: String): String? {
        val uri = runCatching { URI(chatEndpoint) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https",true) || uri.host.isNullOrBlank() ||
            uri.userInfo != null || uri.query != null || uri.fragment != null) return null
        val path = uri.rawPath ?: return null
        if ('%' in path || !path.endsWith("/chat/completions")) return null
        return URI(uri.scheme, null, uri.host, uri.port,
            path.removeSuffix("/chat/completions") + "/models", null, null).toString()
    }
    fun names(response: String): List<String> {
        require(response.length <= 8_388_608)
        val data = JSONObject(response).getJSONArray("data")
        return (0 until minOf(data.length(),2000)).mapNotNull { i ->
            data.optJSONObject(i)?.optString("id")?.takeIf {
                it.isNotBlank() && it.length <= 200 && it.none { character -> character.isISOControl() }
            }
        }.distinct().sortedWith(compareBy<String> { !it.endsWith(":free") }.thenBy { it })
    }
}
