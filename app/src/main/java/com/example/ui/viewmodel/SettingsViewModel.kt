package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.SettingsRepository
import com.example.data.local.StudioSettings
import com.example.data.remote.GeminiClient
import com.example.data.remote.GitHubClient
import com.example.data.remote.GitHubRelease
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val geminiApiKeyInput: String = "",
    val selectedModel: String = StudioSettings.DEFAULT_GEMINI_MODEL,
    val githubTokenInput: String = "",
    val githubUsername: String = "",
    val githubAvatarUrl: String = "",
    val keystoreBase64Input: String = "",
    val systemPromptRulesInput: String = StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES,
    val isTestingGemini: Boolean = false,
    val geminiStatusMessage: String? = null,
    val geminiStatusSuccess: Boolean? = null,
    val isVerifyingGithub: Boolean = false,
    val githubStatusMessage: String? = null,
    val githubStatusSuccess: Boolean? = null,
    val isCheckingUpdate: Boolean = false,
    val latestAppRelease: GitHubRelease? = null,
    val updateStatusMessage: String? = null,
    val updateAvailable: Boolean = false,
    val savedToastMessage: String? = null
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val geminiClient: GeminiClient,
    private val githubClient: GitHubClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = settingsRepository.getCurrentSettings()
            _uiState.update {
                it.copy(
                    geminiApiKeyInput = saved.geminiApiKey,
                    selectedModel = saved.geminiModel,
                    githubTokenInput = saved.githubToken,
                    githubUsername = saved.githubUsername,
                    githubAvatarUrl = saved.githubAvatarUrl,
                    keystoreBase64Input = saved.keystoreBase64,
                    systemPromptRulesInput = saved.systemPromptRules
                )
            }
        }
    }

    fun onGeminiKeyChange(value: String) {
        _uiState.update { it.copy(geminiApiKeyInput = value, geminiStatusMessage = null, geminiStatusSuccess = null) }
    }

    fun onModelSelect(model: String) {
        _uiState.update { it.copy(selectedModel = model) }
        viewModelScope.launch {
            settingsRepository.saveGeminiConfig(_uiState.value.geminiApiKeyInput.trim(), model)
        }
    }

    fun saveGeminiSettings() {
        val trimmed = _uiState.value.geminiApiKeyInput.trim()
        val model = _uiState.value.selectedModel
        _uiState.update { it.copy(geminiApiKeyInput = trimmed) }
        viewModelScope.launch {
            settingsRepository.saveGeminiConfig(trimmed, model)
            _uiState.update { it.copy(savedToastMessage = "Configuración de Gemini guardada (.trim() aplicado).") }
        }
    }

    fun testGeminiApi() {
        if (_uiState.value.isTestingGemini) return
        val trimmedKey = _uiState.value.geminiApiKeyInput.trim()
        val model = _uiState.value.selectedModel
        _uiState.update {
            it.copy(
                geminiApiKeyInput = trimmedKey,
                isTestingGemini = true,
                geminiStatusMessage = null,
                geminiStatusSuccess = null
            )
        }
        viewModelScope.launch {
            settingsRepository.saveGeminiConfig(trimmedKey, model)
            geminiClient.testApiKey(trimmedKey, model, _uiState.value.systemPromptRulesInput)
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            isTestingGemini = false,
                            geminiStatusSuccess = true,
                            geminiStatusMessage = "Conectado a ${res.model} (${res.latencyMs} ms): ${res.replyPreview}"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isTestingGemini = false,
                            geminiStatusSuccess = false,
                            geminiStatusMessage = err.message ?: "Error al probar Gemini API."
                        )
                    }
                }
        }
    }

    fun onGithubTokenChange(value: String) {
        _uiState.update { it.copy(githubTokenInput = value, githubStatusMessage = null, githubStatusSuccess = null) }
    }

    fun verifyGithubAccount() {
        if (_uiState.value.isVerifyingGithub) return
        val trimmedToken = _uiState.value.githubTokenInput.trim()
        _uiState.update {
            it.copy(
                githubTokenInput = trimmedToken,
                isVerifyingGithub = true,
                githubStatusMessage = null,
                githubStatusSuccess = null
            )
        }
        viewModelScope.launch {
            settingsRepository.saveGithubToken(trimmedToken)
            githubClient.verifyAccount(trimmedToken)
                .onSuccess { user ->
                    settingsRepository.saveGithubProfile(user.login, user.avatarUrl)
                    _uiState.update {
                        it.copy(
                            isVerifyingGithub = false,
                            githubUsername = user.login,
                            githubAvatarUrl = user.avatarUrl,
                            githubStatusSuccess = true,
                            githubStatusMessage = "Cuenta verificada: @${user.login} (${user.publicRepos} repos públicos)"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isVerifyingGithub = false,
                            githubStatusSuccess = false,
                            githubStatusMessage = err.message ?: "No se pudo verificar la cuenta de GitHub."
                        )
                    }
                }
        }
    }

    fun onKeystoreChange(value: String) {
        _uiState.update { it.copy(keystoreBase64Input = value) }
    }

    fun saveKeystore() {
        val trimmed = _uiState.value.keystoreBase64Input.trim()
        _uiState.update { it.copy(keystoreBase64Input = trimmed) }
        viewModelScope.launch {
            settingsRepository.saveKeystoreBase64(trimmed)
            _uiState.update {
                it.copy(
                    savedToastMessage = if (trimmed.isBlank()) {
                        "KEYSTORE_BASE64 eliminado."
                    } else {
                        "KEYSTORE_BASE64 guardado. Se inyectará automáticamente al compilar apps Android."
                    }
                )
            }
        }
    }

    fun onSystemPromptRulesChange(value: String) {
        _uiState.update { it.copy(systemPromptRulesInput = value) }
    }

    fun saveSystemPromptRules() {
        val cleaned = _uiState.value.systemPromptRulesInput.trim()
        val effective = cleaned.ifBlank { StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES }
        _uiState.update { it.copy(systemPromptRulesInput = effective) }
        viewModelScope.launch {
            settingsRepository.saveSystemPromptRules(effective)
            _uiState.update {
                it.copy(
                    savedToastMessage = "Reglas permanentes guardadas. Se enviarán en cada llamada a Gemini."
                )
            }
        }
    }

    fun resetSystemPromptRules() {
        _uiState.update {
            it.copy(systemPromptRulesInput = StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES)
        }
        viewModelScope.launch {
            settingsRepository.resetSystemPromptRules()
            _uiState.update {
                it.copy(savedToastMessage = "Plantilla de reglas permanentes restaurada.")
            }
        }
    }

    fun checkAppUpdates() {
        if (_uiState.value.isCheckingUpdate) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isCheckingUpdate = true, updateStatusMessage = null)
            }
            val token = _uiState.value.githubTokenInput.trim().takeIf { it.isNotBlank() }
            githubClient.getLatestRelease(
                rawToken = token,
                owner = UPDATER_REPO_OWNER,
                repo = UPDATER_REPO_NAME
            ).onSuccess { release ->
                if (release == null) {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateAvailable = false,
                            latestAppRelease = null,
                            updateStatusMessage = "Aún no hay lanzamientos publicados en $UPDATER_REPO_OWNER/$UPDATER_REPO_NAME. Versión local: v${BuildConfig.VERSION_NAME}."
                        )
                    }
                } else {
                    val current = BuildConfig.VERSION_NAME.removePrefix("v").trim()
                    val remote = release.tagName.removePrefix("v").trim()
                    val hasUpdate = remote.isNotBlank() && remote != current
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            latestAppRelease = release,
                            updateAvailable = hasUpdate,
                            updateStatusMessage = if (hasUpdate) {
                                "Nueva versión disponible: ${release.tagName} (actual: v$current)."
                            } else {
                                "Mobile DevStudio AI está actualizado (v$current)."
                            }
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        updateAvailable = false,
                        updateStatusMessage = err.message ?: "No se pudo consultar GitHub Releases."
                    )
                }
            }
        }
    }

    fun clearSavedToast() {
        _uiState.update { it.copy(savedToastMessage = null) }
    }

    companion object {
        const val UPDATER_REPO_OWNER = "neka160925-code"
        const val UPDATER_REPO_NAME = "Mobile-DevStudio-AI"

        fun factory(
            settingsRepository: SettingsRepository,
            geminiClient: GeminiClient,
            githubClient: GitHubClient
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(settingsRepository, geminiClient, githubClient) as T
            }
        }
    }
}
