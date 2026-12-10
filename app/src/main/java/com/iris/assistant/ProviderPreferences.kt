package com.iris.assistant

import android.content.Context

/** Non-secret choices for each provider. Credentials are stored separately in Android Keystore. */
class ProviderPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("iris_provider",Context.MODE_PRIVATE)
    data class Fields(val endpoint: String,val model: String)
    fun load(): Fields? {
        val endpoint = prefs.getString("endpoint",null) ?: return null
        val model = prefs.getString("model",null) ?: return null
        return Fields(endpoint,model).takeIf { ProviderConfiguration.error(it.endpoint,it.model,"") == null }
    }
    fun save(endpoint: String,model: String) {
        require(ProviderConfiguration.error(endpoint,model,"") == null)
        prefs.edit().putString("endpoint",endpoint.trim()).putString("model",model.trim()).apply()
    }
    fun clear() { prefs.edit().clear().apply() }
    var selectedProvider: String
        get() = prefs.getString("selected_provider", "gemini") ?: "gemini"
        set(value) { require(ProviderCatalog.profiles.any { it.id == value }); prefs.edit().putString("selected_provider", value).apply() }
    fun load(providerId: String): Fields? {
        val profile = ProviderCatalog.byId(providerId)
        if (profile.id != providerId) return null
        val endpoint = if (providerId == "custom")
            prefs.getString("custom_endpoint", null) ?: prefs.getString("endpoint", null) ?: return null
            else profile.endpoint
        val model = prefs.getString("${providerId}_model", null)
            ?: if (providerId == "custom") prefs.getString("model", null) ?: return null else return null
        return Fields(endpoint, model).takeIf { ProviderConfiguration.error(it.endpoint, it.model, "") == null }
    }
    fun save(providerId: String, endpoint: String, model: String) {
        require(ProviderCatalog.profiles.any { it.id == providerId })
        require(ProviderConfiguration.error(endpoint, model, "") == null)
        if (providerId != "custom") require(endpoint == ProviderCatalog.byId(providerId).endpoint)
        prefs.edit().putString("selected_provider", providerId).putString("${providerId}_model", model.trim())
            .apply { if (providerId == "custom") putString("custom_endpoint", endpoint.trim()) }.apply()
    }
    fun clearProfiles() { clear() }
}
