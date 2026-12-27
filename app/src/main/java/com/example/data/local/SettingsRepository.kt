package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.devStudioSettingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "devstudio_settings"
)

data class StudioSettings(
    val geminiApiKey: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val githubToken: String = "",
    val githubUsername: String = "",
    val githubAvatarUrl: String = "",
    val keystoreBase64: String = "",
    val systemPromptRules: String = DEFAULT_SYSTEM_PROMPT_RULES
) {
    val hasGeminiKey: Boolean get() = geminiApiKey.isNotBlank()
    val hasGithubToken: Boolean get() = githubToken.isNotBlank()
    val hasKeystore: Boolean get() = keystoreBase64.isNotBlank()

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
        val SUPPORTED_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash",
            "gemini-2.5-flash"
        )
        const val DEFAULT_SYSTEM_PROMPT_RULES =
            "Eres un desarrollador experto en Android (Kotlin/Jetpack Compose) y Web. Usa siempre diseños limpios y sobrios (fondo #13151A, tarjetas #1C1F26, acento #3B82F6, prohibido usar colores neón). Modifica únicamente los archivos necesarios sin borrar funciones previas, optimiza el rendimiento y mantén compatibilidad con GitHub Actions."
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
        val GITHUB_USERNAME = stringPreferencesKey("github_username")
        val GITHUB_AVATAR_URL = stringPreferencesKey("github_avatar_url")
        val KEYSTORE_BASE64 = stringPreferencesKey("keystore_base64")
        val SYSTEM_PROMPT_RULES = stringPreferencesKey("system_prompt_rules")
    }

    val settingsFlow: Flow<StudioSettings> = context.devStudioSettingsStore.data.map { prefs ->
        StudioSettings(
            geminiApiKey = (prefs[Keys.GEMINI_API_KEY] ?: "").trim(),
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: StudioSettings.DEFAULT_GEMINI_MODEL,
            githubToken = (prefs[Keys.GITHUB_TOKEN] ?: "").trim(),
            githubUsername = (prefs[Keys.GITHUB_USERNAME] ?: "").trim(),
            githubAvatarUrl = (prefs[Keys.GITHUB_AVATAR_URL] ?: "").trim(),
            keystoreBase64 = (prefs[Keys.KEYSTORE_BASE64] ?: "").trim(),
            systemPromptRules = prefs[Keys.SYSTEM_PROMPT_RULES] ?: StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES
        )
    }

    suspend fun getCurrentSettings(): StudioSettings = settingsFlow.first()

    suspend fun saveGeminiConfig(apiKey: String, model: String) {
        context.devStudioSettingsStore.edit { prefs ->
            prefs[Keys.GEMINI_API_KEY] = apiKey.trim()
            prefs[Keys.GEMINI_MODEL] = model.trim().ifBlank { StudioSettings.DEFAULT_GEMINI_MODEL }
        }
    }

    suspend fun saveSystemPromptRules(rules: String) {
        context.devStudioSettingsStore.edit { prefs ->
            prefs[Keys.SYSTEM_PROMPT_RULES] = rules.trim()
        }
    }

    suspend fun resetSystemPromptRules() {
        context.devStudioSettingsStore.edit { prefs ->
            prefs[Keys.SYSTEM_PROMPT_RULES] = StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES
        }
    }

    suspend fun saveGithubToken(token: String) {
        context.devStudioSettingsStore.edit { prefs ->
            prefs[Keys.GITHUB_TOKEN] = token.trim()
        }
    }

    suspend fun saveGithubProfile(username: String, avatarUrl: String) {
        context.devStudioSettingsStore.edit { prefs ->
            prefs[Keys.GITHUB_USERNAME] = username.trim()
            prefs[Keys.GITHUB_AVATAR_URL] = avatarUrl.trim()
        }
    }

    suspend fun saveKeystoreBase64(keystoreBase64: String) {
        context.devStudioSettingsStore.edit { prefs ->
            prefs[Keys.KEYSTORE_BASE64] = keystoreBase64.trim()
        }
    }
}
