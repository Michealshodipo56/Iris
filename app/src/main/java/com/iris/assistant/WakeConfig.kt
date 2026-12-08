package com.iris.assistant

import android.content.Context
import java.security.MessageDigest

/** A phrase is a model choice, never a text substring check on arbitrary room audio. */
class WakeConfig(context: Context) {
    private val prefs = context.getSharedPreferences("iris_wake", Context.MODE_PRIVATE)
    var phrase: String
        get() = prefs.getString("phrase", DEFAULT).orEmpty().ifBlank { DEFAULT }
        set(value) { require(valid(value)); prefs.edit().putString("phrase", value.trim()).apply() }
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) { prefs.edit().putBoolean("enabled", value).apply() }
    var state: String
        get() = prefs.getString("state", "Off").orEmpty()
        set(value) { prefs.edit().putString("state", value.take(160)).apply() }
    fun modelFile(context: Context): java.io.File {
        val digest = MessageDigest.getInstance("SHA-256").digest(phrase.lowercase().toByteArray())
        val suffix = digest.take(12).joinToString("") { "%02x".format(it.toInt() and 255) }
        return java.io.File(context.filesDir, "wake_$suffix.ppn")
    }
    fun clearModels(context: Context) {
        context.filesDir.listFiles()?.filter { it.name.matches(Regex("wake_[0-9a-f]{24}\\.ppn")) }?.forEach { it.delete() }
    }
    companion object {
        const val DEFAULT = "Hey Iris"
        fun valid(value: String): Boolean = value.trim().length in 4..40 &&
            value.trim().matches(Regex("[\\p{L}][\\p{L} '\\-]*[\\p{L}]"))
    }
}
