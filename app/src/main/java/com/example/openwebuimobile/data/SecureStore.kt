package com.example.openwebuimobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureStore(context: Context) {
    private val appContext = context.applicationContext

    val prefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                "openwebui_secure_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback: обычные приватные prefs, если зашифрованное хранилище недоступно.
            appContext.getSharedPreferences("openwebui_secure_prefs_fallback", Context.MODE_PRIVATE)
        }
    }

    fun getString(key: String, default: String = ""): String =
        prefs.getString(key, default) ?: default

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun getStringSet(key: String): Set<String> =
        prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    fun putStringSet(key: String, value: Set<String>) {
        prefs.edit().putStringSet(key, value).apply()
    }

    fun getProfilesJson(): String = getString("server_profiles_json", "[]")
    fun putProfilesJson(value: String) = putString("server_profiles_json", value)
    fun getActiveProfileId(): String = getString("active_profile_id", "")
    fun putActiveProfileId(value: String) = putString("active_profile_id", value)
    fun getCachedModelsJson(): String = getString("cache_models_json", "[]")
    fun putCachedModelsJson(value: String) = putString("cache_models_json", value)
    fun getCachedChatsJson(): String = getString("cache_chats_json", "[]")
    fun putCachedChatsJson(value: String) = putString("cache_chats_json", value)

    companion object {
        fun draftKey(chatId: String): String = "draft::${chatId.ifBlank { "new" }}"
    }
}
