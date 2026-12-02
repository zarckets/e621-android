package com.e621.net.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import com.e621.net.diagnostics.DiagnosticLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "e6_prefs")

data class RequestPreferences(
    val username: String,
    val apiKey: String,
    val ratingFilter: String,
    val showImages: Boolean,
    val showVideos: Boolean,
    val showGifs: Boolean,
    val safeMode: Boolean,
    val customUserAgent: String
)

@Singleton
class AuthDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val credentialCipher: CredentialCipher
) {
    companion object {
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_API_KEY = stringPreferencesKey("api_key")
        private val KEY_ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_api_key")
        private val KEY_DARK_MODE = stringPreferencesKey("dark_mode")
        private val KEY_DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
        private val KEY_RATING_FILTER = stringPreferencesKey("rating_filter")
        private val KEY_SHOW_IMAGES = booleanPreferencesKey("show_images")
        private val KEY_SHOW_VIDEOS = booleanPreferencesKey("show_videos")
        private val KEY_SHOW_GIFS = booleanPreferencesKey("show_gifs")
        private val KEY_SAFE_MODE = booleanPreferencesKey("safe_mode")
        private val KEY_CUSTOM_USER_AGENT = stringPreferencesKey("custom_user_agent")
        private val KEY_REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        private val KEY_SETUP_COMPLETED = booleanPreferencesKey("setup_completed")
    }

    val username: Flow<String> = context.dataStore.data.map { it[KEY_USERNAME] ?: "" }
    val apiKey: Flow<String> = context.dataStore.data.map(::readApiKey)
    val hasApiKey: Flow<Boolean> = context.dataStore.data.map { readApiKey(it).isNotBlank() }

    val requestPreferencesFlow: Flow<RequestPreferences> = context.dataStore.data.map { preferences ->
        val apiKey = readApiKey(preferences)
        RequestPreferences(
            username = preferences[KEY_USERNAME].orEmpty(),
            apiKey = apiKey,
            ratingFilter = preferences[KEY_RATING_FILTER] ?: "all",
            showImages = preferences[KEY_SHOW_IMAGES] ?: true,
            showVideos = preferences[KEY_SHOW_VIDEOS] ?: true,
            showGifs = preferences[KEY_SHOW_GIFS] ?: true,
            safeMode = preferences[KEY_SAFE_MODE] ?: false,
            customUserAgent = preferences[KEY_CUSTOM_USER_AGENT].orEmpty()
        )
    }

    val darkMode: Flow<String> = context.dataStore.data.map { it[KEY_DARK_MODE] ?: "system" }
    val dynamicColors: Flow<Boolean> = context.dataStore.data.map { it[KEY_DYNAMIC_COLORS] ?: true }
    val ratingFilter: Flow<String> = context.dataStore.data.map { it[KEY_RATING_FILTER] ?: "all" }
    val showImages: Flow<Boolean> = context.dataStore.data.map { it[KEY_SHOW_IMAGES] ?: true }
    val showVideos: Flow<Boolean> = context.dataStore.data.map { it[KEY_SHOW_VIDEOS] ?: true }
    val showGifs: Flow<Boolean> = context.dataStore.data.map { it[KEY_SHOW_GIFS] ?: true }
    val safeMode: Flow<Boolean> = context.dataStore.data.map { it[KEY_SAFE_MODE] ?: false }
    val customUserAgent: Flow<String> = context.dataStore.data.map { it[KEY_CUSTOM_USER_AGENT] ?: "" }
    val reducedMotion: Flow<Boolean> = context.dataStore.data.map { it[KEY_REDUCED_MOTION] ?: false }

    val setupCompleted: Flow<Boolean> =
        context.dataStore.data.map { it[KEY_SETUP_COMPLETED] ?: false }

    suspend fun requestPreferences(): RequestPreferences {
        val preferences = context.dataStore.data.first()
        val apiKey = readApiKeyAndRecover(preferences)
        if (apiKey.isNotEmpty() && preferences[KEY_ENCRYPTED_API_KEY].isNullOrEmpty()) {
            val encrypted = credentialCipher.encrypt(apiKey)
            context.dataStore.edit {
                if (
                    it[KEY_API_KEY] == apiKey &&
                    it[KEY_ENCRYPTED_API_KEY].isNullOrEmpty()
                ) {
                    it[KEY_ENCRYPTED_API_KEY] = encrypted
                    it.remove(KEY_API_KEY)
                }
            }
        }
        return RequestPreferences(
            username = preferences[KEY_USERNAME].orEmpty(),
            apiKey = apiKey,
            ratingFilter = preferences[KEY_RATING_FILTER] ?: "all",
            showImages = preferences[KEY_SHOW_IMAGES] ?: true,
            showVideos = preferences[KEY_SHOW_VIDEOS] ?: true,
            showGifs = preferences[KEY_SHOW_GIFS] ?: true,
            safeMode = preferences[KEY_SAFE_MODE] ?: false,
            customUserAgent = preferences[KEY_CUSTOM_USER_AGENT].orEmpty()
        )
    }

    suspend fun saveCredentials(username: String, apiKey: String) {
        val encryptedApiKey = credentialCipher.encrypt(apiKey)
        context.dataStore.edit {
            it[KEY_USERNAME] = username
            it[KEY_ENCRYPTED_API_KEY] = encryptedApiKey
            it.remove(KEY_API_KEY)
        }
    }

    suspend fun saveDarkMode(mode: String) {
        context.dataStore.edit { it[KEY_DARK_MODE] = mode }
    }

    suspend fun saveDynamicColors(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DYNAMIC_COLORS] = enabled }
    }

    suspend fun saveRatingFilter(value: String) {
        context.dataStore.edit { it[KEY_RATING_FILTER] = value }
    }

    suspend fun saveShowImages(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_IMAGES] = enabled }
    }

    suspend fun saveShowVideos(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_VIDEOS] = enabled }
    }

    suspend fun saveShowGifs(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_GIFS] = enabled }
    }

    suspend fun saveSafeMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SAFE_MODE] = enabled }
    }

    suspend fun saveReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REDUCED_MOTION] = enabled }
    }

    suspend fun saveSetupCompleted() {
        context.dataStore.edit { it[KEY_SETUP_COMPLETED] = true }
    }

    suspend fun saveCustomUserAgent(value: String) {
        context.dataStore.edit { it[KEY_CUSTOM_USER_AGENT] = value }
    }

    suspend fun clearCredentials() {
        context.dataStore.edit {
            it.remove(KEY_USERNAME)
            it.remove(KEY_API_KEY)
            it.remove(KEY_ENCRYPTED_API_KEY)
        }
    }

    private fun readApiKey(preferences: Preferences): String {
        val encrypted = preferences[KEY_ENCRYPTED_API_KEY]
        if (!encrypted.isNullOrEmpty()) {
            return runCatching { credentialCipher.decrypt(encrypted) }.getOrDefault("")
        }
        return preferences[KEY_API_KEY].orEmpty()
    }

    private suspend fun readApiKeyAndRecover(preferences: Preferences): String {
        val encrypted = preferences[KEY_ENCRYPTED_API_KEY]
        if (encrypted.isNullOrEmpty()) {
            return preferences[KEY_API_KEY].orEmpty()
        }
        val decrypted = runCatching { credentialCipher.decrypt(encrypted) }.getOrNull()
        if (decrypted == null && !preferences[KEY_USERNAME].isNullOrEmpty()) {
            DiagnosticLogger.w(
                "Auth",
                "Stored API key could not be decrypted; clearing saved credentials"
            )
            clearCredentials()
            return ""
        }
        return decrypted.orEmpty()
    }
}
