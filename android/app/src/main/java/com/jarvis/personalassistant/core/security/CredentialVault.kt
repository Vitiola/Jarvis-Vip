package com.jarvis.personalassistant.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Hardware-backed credential storage via Android Keystore.
 * Secrets are never persisted inside Room memory tables, logs, or backups.
 */
class CredentialVault(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = createEncryptedPrefs()

    private fun createEncryptedPrefs(): SharedPreferences {
        return try {
            buildEncryptedPrefs()
        } catch (_: Exception) {
            // If Keystore state became unreadable after OS restore, wipe only the unreadable vault file and recreate.
            // Never silently fall back to plaintext SharedPreferences.
            appContext.deleteSharedPreferences(VAULT_FILE_NAME)
            buildEncryptedPrefs()
        }
    }

    private fun buildEncryptedPrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            appContext,
            VAULT_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveApiKey(providerId: String, secret: String) {
        val trimmed = secret.trim()
        require(trimmed.isNotBlank()) { "API key cannot be blank." }
        prefs.edit().putString(keyFor(providerId), trimmed).apply()
    }

    fun getApiKey(providerId: String): String? =
        prefs.getString(keyFor(providerId), null)?.takeIf { it.isNotBlank() }

    fun deleteApiKey(providerId: String) {
        prefs.edit().remove(keyFor(providerId)).apply()
    }

    fun saveSetting(key: String, value: String) {
        prefs.edit().putString("setting_$key", value).apply()
    }

    fun getSetting(key: String, defaultValue: String): String =
        prefs.getString("setting_$key", null) ?: defaultValue

    fun saveBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean("flag_$key", value).apply()
    }

    fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        prefs.getBoolean("flag_$key", defaultValue)

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun keyFor(providerId: String): String = "api_key_${providerId.lowercase()}"

    companion object {
        private const val VAULT_FILE_NAME = "jarvis_secure_vault"
        const val KEY_GEMINI_MODEL = "gemini_model"
        const val KEY_LANGUAGE_TAG = "language_tag"
        const val KEY_WAKE_PHRASE = "wake_phrase"
        const val KEY_NOTIFICATION_CAPTURE = "notification_capture_enabled"
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_LANGUAGE_TAG = "en-IN"
        const val DEFAULT_WAKE_PHRASE = "Hey JARVIS"
    }
}
