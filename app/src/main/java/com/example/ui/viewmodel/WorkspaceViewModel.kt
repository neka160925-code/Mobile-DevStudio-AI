package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectSnapshotEntity
import com.example.data.local.SettingsRepository
import com.example.data.local.StudioSettings
import com.example.data.remote.GitHubRelease
import com.example.data.remote.WorkflowRunStatus
import com.example.data.repository.ProjectRepository
import com.example.util.ProjectZipManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConsoleLogEntry(
    val level: String, // "LOG", "WARN", "ERROR"
    val message: String,
    val lineNumber: Int,
    val timestamp: Long = System.currentTimeMillis()
)

enum class BuildStage {
    IDLE, UPLOADING, QUEUED, IN_PROGRESS, SUCCESS, FAILED
}

data class PublishUiState(
    val repoNameInput: String = "",
    val commitMessageInput: String = "Publicación web desde Mobile DevStudio AI",
    val isPublishing: Boolean = false,
    val progressMessage: String = "",
    val livePagesUrl: String = "",
    val repoUrl: String = "",
    val errorMessage: String? = null
)

data class AndroidBuildUiState(
    val repoNameInput: String = "",
    val commitMessageInput: String = "Sync Android desde Mobile DevStudio AI",
    val stage: BuildStage = BuildStage.IDLE,
    val progressMessage: String = "",
    val owner: String = "",
    val repoName: String = "",
    val actionsUrl: String = "",
    val workflowRun: WorkflowRunStatus? = null,
    val release: GitHubRelease? = null,
    val keystoreInjected: Boolean = false,
    val isPolling: Boolean = false,
    val errorMessage: String? = null
)

data class IncrementalPushUiState(
    val repoNameInput: String = "",
    val commitMessageInput: String = "",
    val isPushing: Boolean = false,
    val progressMessage: String = "",
    val summaryMessage: String? = null,
    val repoUrl: String = "",
    val errorMessage: String? = null
)

data class WorkspaceUiState(
    val project: ProjectEntity? = null,
    val files: List<ProjectFileEntity> = emptyList(),
    val messages: List<ChatMessageEntity> = emptyList(),
    val snapshots: List<ProjectSnapshotEntity> = emptyList(),
    val settings: StudioSettings = StudioSettings(),
    val isAiThinking: Boolean = false,
    val aiProgressMessage: String = "",
    val snackbarMessage: String? = null,
    val isDesktopPreview: Boolean = false,
    val previewReloadNonce: Int = 0,
    val consoleLogs: List<ConsoleLogEntry> = emptyList()
)

class WorkspaceViewModel(
    private val projectId: Long,
    private val repository: ProjectRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val isAiThinkingFlow = MutableStateFlow(false)
    private val aiProgressMessageFlow = MutableStateFlow("")
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val desktopPreviewFlow = MutableStateFlow(false)
    private val reloadNonceFlow = MutableStateFlow(0)
    private val consoleLogsFlow = MutableStateFlow<List<ConsoleLogEntry>>(emptyList())

    private val _publishState = MutableStateFlow(PublishUiState())
    val publishState: StateFlow<PublishUiState> = _publishState.asStateFlow()

    private val _buildState = MutableStateFlow(AndroidBuildUiState())
    val buildState: StateFlow<AndroidBuildUiState> = _buildState.asStateFlow()

    private val _pushState = MutableStateFlow(IncrementalPushUiState())
    val pushState: StateFlow<IncrementalPushUiState> = _pushState.asStateFlow()

    private var pollingJob: Job? = null

    val uiState: StateFlow<WorkspaceUiState> = combine(
        repository.observeProject(projectId),
        repository.observeFiles(projectId),
        repository.observeChat(projectId),
        repository.observeSnapshots(projectId),
        settingsRepository.settingsFlow
    ) { project, files, messages, snapshots, settings ->
        if (project != null) {
            if (_publishState.value.repoNameInput.isBlank() && project.githubRepoName.isNotBlank()) {
                _publishState.update {
                    it.copy(
                        repoNameInput = project.githubRepoName,
                        livePagesUrl = it.livePagesUrl.ifBlank { project.publishedUrl }
                    )
                }
            }
            if (_buildState.value.repoNameInput.isBlank() && project.githubRepoName.isNotBlank()) {
                _buildState.update {
                    it.copy(
                        repoNameInput = project.githubRepoName,
                        owner = it.owner.ifBlank { project.githubRepoOwner },
                        repoName = it.repoName.ifBlank { project.githubRepoName },
                        actionsUrl = it.actionsUrl.ifBlank { project.lastWorkflowUrl }
                    )
                }
            }
            if (_pushState.value.repoNameInput.isBlank() && project.githubRepoName.isNotBlank()) {
                _pushState.update {
                    it.copy(repoNameInput = project.githubRepoName)
                }
            }
        }
        WorkspaceUiState(
            project = project,
            files = files,
            messages = messages,
            snapshots = snapshots,
            settings = settings
        )
    }.combine(
        combine(
            isAiThinkingFlow,
            aiProgressMessageFlow,
            snackbarFlow,
            desktopPreviewFlow,
            combine(reloadNonceFlow, consoleLogsFlow) { nonce, logs -> nonce to logs }
        ) { thinking, progressMsg, snackbar, desktop, (nonce, logs) ->
            InternalUiFlags(thinking, progressMsg, snackbar, desktop, nonce, logs)
        }
    ) { base, flags ->
        base.copy(
            isAiThinking = flags.thinking,
            aiProgressMessage = flags.progressMessage,
            snackbarMessage = flags.snackbar,
            isDesktopPreview = flags.desktop,
            previewReloadNonce = flags.nonce,
            consoleLogs = flags.logs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WorkspaceUiState()
    )

    private data class InternalUiFlags(
        val thinking: Boolean,
        val progressMessage: String,
        val snackbar: String?,
        val desktop: Boolean,
        val nonce: Int,
        val logs: List<ConsoleLogEntry>
    )

    fun clearSnackbar() {
        snackbarFlow.value = null
    }

    fun exportProjectToZip(context: Context) {
        viewModelScope.launch {
            val project = uiState.value.project
            val files = uiState.value.files
            if (project == null || files.isEmpty()) {
                snackbarFlow.value = "No hay archivos disponibles para exportar."
                return@launch
            }
            ProjectZipManager.exportProjectToZip(context, project, files)
                .onSuccess { uri ->
                    ProjectZipManager.shareZipUri(context, uri, project.name)
                }
                .onFailure { err ->
                    snackbarFlow.value = err.message ?: "Error al exportar el proyecto a .ZIP."
                }
        }
    }

    fun sendAiMessage(prompt: String) {
        if (isAiThinkingFlow.value || prompt.isBlank()) return
        viewModelScope.launch {
            isAiThinkingFlow.value = true
            aiProgressMessageFlow.value = "Analizando solicitud..."
            val progressTicker = launch {
                delay(1800L)
                aiProgressMessageFlow.value = "Escribiendo código..."
                delay(4500L)
                aiProgressMessageFlow.value = "Estructurando archivos del proyecto..."
            }
            try {
                val result = repository.sendAiPrompt(projectId, prompt)
                progressTicker.cancel()
                result.onSuccess { edit ->
                    if (edit.files.isNotEmpty()) {
                        aiProgressMessageFlow.value = "Actualizando vista previa..."
                        delay(350L)
                        reloadNonceFlow.update { it + 1 }
                        snackbarFlow.value = "IA actualizó ${edit.files.size} archivo(s)."
                    }
                }.onFailure { err ->
                    snackbarFlow.value = err.message ?: "Error al consultar Gemini."
                }
            } finally {
                progressTicker.cancel()
                isAiThinkingFlow.value = false
                aiProgressMessageFlow.value = ""
            }
        }
    }

    fun generateAndroidSimulatorWithAi() {
        sendAiMessage(
            "Genera un archivo preview/mockup.html completo en HTML5 + Tailwind CSS + JS interactivo que simule fielmente las pantallas reales, colores Material 3, navegación inferior, botones y diálogos de este proyecto Android."
        )
    }

    fun saveProjectNotes(notes: String) {
        viewModelScope.launch {
            val cleaned = notes.trim()
            repository.updateProjectNotes(projectId, cleaned)
            snackbarFlow.value = if (cleaned.isEmpty()) {
                "Notas de aprendizaje del proyecto limpiadas."
            } else {
                "Notas del proyecto guardadas. Se enviarán automáticamente a Gemini."
            }
        }
    }

    fun undoLastChange() {
        viewModelScope.launch {
            repository.undoLastChange(projectId)
                .onSuccess { summary ->
                    reloadNonceFlow.update { it + 1 }
                    snackbarFlow.value = "Deshecho: $summary"
                }
                .onFailure { err ->
                    snackbarFlow.value = err.message ?: "No hay cambios para deshacer."
                }
        }
    }

    fun restoreSnapshot(snapshotId: Long) {
        viewModelScope.launch {
            repository.restoreSnapshot(projectId, snapshotId, consumeSnapshot = false)
                .onSuccess { summary ->
                    reloadNonceFlow.update { it + 1 }
                    snackbarFlow.value = "Versión restaurada: $summary"
                }
                .onFailure { err ->
                    snackbarFlow.value = err.message ?: "Error al restaurar versión."
                }
        }
    }

    fun saveFile(path: String, content: String) {
        viewModelScope.launch {
            repository.saveFileManual(projectId, path, content)
            reloadNonceFlow.update { it + 1 }
            snackbarFlow.value = "Archivo guardado: $path"
        }
    }

    fun deleteFile(path: String) {
        viewModelScope.launch {
            repository.deleteFile(projectId, path)
            reloadNonceFlow.update { it + 1 }
            snackbarFlow.value = "Archivo eliminado: $path"
        }
    }

    // --- Preview Controls ---
    fun setDesktopPreview(desktop: Boolean) {
        desktopPreviewFlow.value = desktop
        reloadNonceFlow.update { it + 1 }
    }

    fun reloadPreview() {
        consoleLogsFlow.value = emptyList()
        reloadNonceFlow.update { it + 1 }
    }

    fun appendConsoleLog(level: String, message: String, lineNumber: Int) {
        consoleLogsFlow.update { current ->
            (current + ConsoleLogEntry(level = level, message = message, lineNumber = lineNumber))
                .takeLast(80)
        }
    }

    fun clearConsoleLogs() {
        consoleLogsFlow.value = emptyList()
    }

    // --- Incremental GitHub Push (with SHA detection & custom commit message) ---
    fun updatePushRepoName(name: String) {
        _pushState.update { it.copy(repoNameInput = name, errorMessage = null) }
    }

    fun updatePushCommitMessage(msg: String) {
        _pushState.update { it.copy(commitMessageInput = msg, errorMessage = null) }
    }

    fun clearPushFeedback() {
        _pushState.update { it.copy(summaryMessage = null, errorMessage = null) }
    }

    fun executeIncrementalPush() {
        if (_pushState.value.isPushing) return
        viewModelScope.launch {
            _pushState.update {
                it.copy(
                    isPushing = true,
                    progressMessage = "Iniciando Push incremental con detección SHA…",
                    summaryMessage = null,
                    errorMessage = null
                )
            }
            val result = repository.pushIncrementalToGitHub(
                projectId = projectId,
                requestedRepoName = _pushState.value.repoNameInput,
                customCommitMessage = _pushState.value.commitMessageInput,
                onProgress = { msg ->
                    _pushState.update { it.copy(progressMessage = msg) }
                }
            )
            result.onSuccess { res ->
                val summary = "Push limpio a ${res.owner}/${res.repoName}: ${res.updatedCount} actualizados, ${res.createdCount} nuevos, ${res.unchangedCount} sin cambios."
                _pushState.update {
                    it.copy(
                        isPushing = false,
                        progressMessage = "",
                        summaryMessage = summary,
                        repoUrl = res.repoUrl,
                        errorMessage = null
                    )
                }
                snackbarFlow.value = summary
            }.onFailure { err ->
                _pushState.update {
                    it.copy(
                        isPushing = false,
                        progressMessage = "",
                        errorMessage = err.message ?: "No se pudo completar el Push a GitHub."
                    )
                }
            }
        }
    }

    // --- GitHub Pages Publish ---
    fun updatePublishRepoName(name: String) {
        _publishState.update { it.copy(repoNameInput = name, errorMessage = null) }
    }

    fun updatePublishCommitMessage(msg: String) {
        _publishState.update { it.copy(commitMessageInput = msg, errorMessage = null) }
    }

    fun publishWebProject() {
        if (_publishState.value.isPublishing) return
        viewModelScope.launch {
            _publishState.update {
                it.copy(isPublishing = true, errorMessage = null, progressMessage = "Iniciando publicación…")
            }
            val result = repository.publishWebToGitHubPages(
                projectId = projectId,
                requestedRepoName = _publishState.value.repoNameInput,
                customCommitMessage = _publishState.value.commitMessageInput,
                onProgress = { msg ->
                    _publishState.update { it.copy(progressMessage = msg) }
                }
            )
            result.onSuccess { pub ->
                _publishState.update {
                    it.copy(
                        isPublishing = false,
                        progressMessage = "¡Publicado! (${pub.updatedCount} act., ${pub.createdCount} nuevos, ${pub.unchangedCount} sin cambios)",
                        livePagesUrl = pub.livePagesUrl,
                        repoUrl = pub.repoUrl,
                        errorMessage = null
                    )
                }
                snackbarFlow.value = "Sitio publicado en GitHub Pages."
            }.onFailure { err ->
                _publishState.update {
                    it.copy(
                        isPublishing = false,
                        errorMessage = err.message ?: "No se pudo publicar el sitio."
                    )
                }
            }
        }
    }

    // --- GitHub Actions Android Build ---
    fun updateBuildRepoName(name: String) {
        _buildState.update { it.copy(repoNameInput = name, errorMessage = null) }
    }

    fun updateBuildCommitMessage(msg: String) {
        _buildState.update { it.copy(commitMessageInput = msg, errorMessage = null) }
    }

    fun triggerAndroidCloudBuild() {
        if (_buildState.value.stage == BuildStage.UPLOADING) return
        pollingJob?.cancel()
        viewModelScope.launch {
            _buildState.update {
                it.copy(
                    stage = BuildStage.UPLOADING,
                    progressMessage = "Preparando subida incremental con SHA…",
                    errorMessage = null,
                    release = null
                )
            }
            val result = repository.uploadAndTriggerAndroidBuild(
                projectId = projectId,
                requestedRepoName = _buildState.value.repoNameInput,
                customCommitMessage = _buildState.value.commitMessageInput,
                onProgress = { msg ->
                    _buildState.update { it.copy(progressMessage = msg) }
                }
            )
            result.onSuccess { triggered ->
                _buildState.update {
                    it.copy(
                        stage = BuildStage.QUEUED,
                        owner = triggered.owner,
                        repoName = triggered.repoName,
                        actionsUrl = triggered.actionsUrl,
                        keystoreInjected = triggered.keystoreInjected,
                        progressMessage = "Push SHA listo (${triggered.updatedCount} act., ${triggered.createdCount} nuevos, ${triggered.unchangedCount} iguales). Esperando runner…",
                        errorMessage = null
                    )
                }
                startWorkflowPolling(triggered.owner, triggered.repoName)
            }.onFailure { err ->
                _buildState.update {
                    it.copy(
                        stage = BuildStage.FAILED,
                        errorMessage = err.message ?: "Error al iniciar la compilación."
                    )
                }
            }
        }
    }

    fun refreshBuildStatusNow() {
        val owner = _buildState.value.owner.ifBlank { uiState.value.project?.githubRepoOwner.orEmpty() }
        val repo = _buildState.value.repoName.ifBlank { uiState.value.project?.githubRepoName.orEmpty() }
        if (owner.isBlank() || repo.isBlank()) {
            snackbarFlow.value = "Primero sube el proyecto a GitHub para monitorear el workflow."
            return
        }
        viewModelScope.launch {
            pollOnce(owner, repo)
        }
    }

    private fun startWorkflowPolling(owner: String, repo: String) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            _buildState.update { it.copy(isPolling = true) }
            try {
                repeat(40) { attempt ->
                    delay(if (attempt == 0) 4000L else 8000L)
                    val finished = pollOnce(owner, repo)
                    if (finished) return@launch
                }
            } finally {
                _buildState.update { it.copy(isPolling = false) }
            }
        }
    }

    private suspend fun pollOnce(owner: String, repo: String): Boolean {
        val result = repository.pollAndroidWorkflowStatus(owner, repo)
        var finished = false
        result.onSuccess { (run, release) ->
            if (run == null) {
                _buildState.update {
                    it.copy(
                        stage = BuildStage.QUEUED,
                        progressMessage = "En cola esperando inicio del workflow…"
                    )
                }
            } else {
                val stage = when (run.status) {
                    "queued", "waiting", "pending" -> BuildStage.QUEUED
                    "in_progress" -> BuildStage.IN_PROGRESS
                    "completed" -> {
                        finished = true
                        if (run.conclusion == "success") BuildStage.SUCCESS else BuildStage.FAILED
                    }
                    else -> BuildStage.IN_PROGRESS
                }
                val msg = when (stage) {
                    BuildStage.QUEUED -> "Ejecución #${run.runNumber} en cola…"
                    BuildStage.IN_PROGRESS -> "Compilando APK con JDK 17 + Gradle (Run #${run.runNumber})…"
                    BuildStage.SUCCESS -> "¡Compilación #${run.runNumber} completada! APK disponible en GitHub Releases."
                    BuildStage.FAILED -> "La compilación #${run.runNumber} falló (${run.conclusion ?: "error"}). Revisa los logs en GitHub Actions."
                    else -> ""
                }
                if (release != null) {
                    repository.updateProjectReleaseUrl(projectId, release.apkDownloadUrl ?: release.htmlUrl)
                }
                _buildState.update {
                    it.copy(
                        stage = stage,
                        workflowRun = run,
                        release = release ?: it.release,
                        actionsUrl = run.htmlUrl,
                        progressMessage = msg,
                        errorMessage = if (stage == BuildStage.FAILED) msg else null
                    )
                }
            }
        }.onFailure { err ->
            _buildState.update {
                it.copy(errorMessage = err.message ?: "Error consultando estado de GitHub Actions.")
            }
        }
        return finished
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }

    companion object {
        fun factory(
            projectId: Long,
            repository: ProjectRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return WorkspaceViewModel(projectId, repository, settingsRepository) as T
            }
        }
    }
}
