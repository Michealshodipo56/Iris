package com.iris.assistant

import android.content.Context

/** Stores only an opted-in endpoint and model. API keys and consent remain session-only. */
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
}
