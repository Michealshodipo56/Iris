package com.iris.assistant

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Per-installation Android Keystore key; only ciphertext and IV enter preferences. Backup is disabled. */
class ProviderSecrets(context: Context) {
    private val prefs = context.getSharedPreferences("iris_provider_secrets", Context.MODE_PRIVATE)
    private val alias = "iris_provider_credentials_v1"
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
    fun save(providerId: String, secret: String) {
        require(ProviderCatalog.profiles.any { it.id == providerId } || providerId == "wake")
        require(secret.isNotBlank() && secret.length <= 8192 && secret.none { it.isISOControl() })
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val encrypted = Base64.encodeToString(cipher.doFinal(secret.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        prefs.edit().putString("$providerId.iv", iv).putString("$providerId.key", encrypted).apply()
    }
    fun load(providerId: String): String? {
        val iv = prefs.getString("$providerId.iv", null) ?: return null
        val encrypted = prefs.getString("$providerId.key", null) ?: return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            }
            String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) { clear(providerId); null }
    }
    fun hasKey(providerId: String): Boolean = prefs.contains("$providerId.key")
    fun clear(providerId: String) { prefs.edit().remove("$providerId.iv").remove("$providerId.key").apply() }
    fun clearAll() { prefs.edit().clear().apply() }
}
