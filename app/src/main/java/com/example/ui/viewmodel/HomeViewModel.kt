package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectType
import com.example.data.local.SettingsRepository
import com.example.data.local.StudioSettings
import com.example.data.remote.GitHubRepoSummary
import com.example.data.repository.ProjectRepository
import com.example.data.templates.QuickTemplate
import com.example.util.ProjectZipManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProjectFilter {
    ALL, WEB, ANDROID
}

data class GitHubImportUiState(
    val isLoadingRepos: Boolean = false,
    val repos: List<GitHubRepoSummary> = emptyList(),
    val isImportingRepo: Boolean = false,
    val importProgress: String = "",
    val errorMessage: String? = null
)

data class HomeUiState(
    val projects: List<ProjectEntity> = emptyList(),
    val filteredProjects: List<ProjectEntity> = emptyList(),
    val activeFilter: ProjectFilter = ProjectFilter.ALL,
    val settings: StudioSettings = StudioSettings(),
    val isCreating: Boolean = false,
    val isBusyMessage: String? = null,
    val snackbarMessage: String? = null
)

class HomeViewModel(
    private val repository: ProjectRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(ProjectFilter.ALL)
    private val creatingFlow = MutableStateFlow(false)
    private val busyMessageFlow = MutableStateFlow<String?>(null)
    private val snackbarFlow = MutableStateFlow<String?>(null)

    private val _githubImportState = MutableStateFlow(GitHubImportUiState())
    val githubImportState: StateFlow<GitHubImportUiState> = _githubImportState.asStateFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllProjects(),
        filterFlow,
        settingsRepository.settingsFlow,
        creatingFlow
    ) { projects, filter, settings, creating ->
        val filtered = when (filter) {
            ProjectFilter.ALL -> projects
            ProjectFilter.WEB -> projects.filter { it.projectType == ProjectType.WEB }
            ProjectFilter.ANDROID -> projects.filter { it.projectType == ProjectType.ANDROID }
        }
        HomeUiState(
            projects = projects,
            filteredProjects = filtered,
            activeFilter = filter,
            settings = settings,
            isCreating = creating
        )
    }.combine(combine(busyMessageFlow, snackbarFlow) { busy, snack -> busy to snack }) { base, (busy, snack) ->
        base.copy(isBusyMessage = busy, snackbarMessage = snack)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun clearSnackbar() {
        snackbarFlow.value = null
    }

    fun setFilter(filter: ProjectFilter) {
        filterFlow.value = filter
    }

    fun createFromQuickTemplate(template: QuickTemplate, onCreated: (Long) -> Unit) {
        if (creatingFlow.value) return
        viewModelScope.launch {
            creatingFlow.value = true
            try {
                val id = repository.createProjectFromTemplate(
                    name = template.defaultName,
                    description = template.subtitle,
                    type = template.type,
                    templateId = template.id,
                    packageName = template.defaultPackage
                )
                onCreated(id)
            } finally {
                creatingFlow.value = false
            }
        }
    }

    fun createCustomProject(
        name: String,
        description: String,
        type: ProjectType,
        templateId: String,
        packageName: String,
        onCreated: (Long) -> Unit
    ) {
        if (creatingFlow.value) return
        viewModelScope.launch {
            creatingFlow.value = true
            try {
                val id = repository.createProjectFromTemplate(
                    name = name,
                    description = description,
                    type = type,
                    templateId = templateId,
                    packageName = packageName
                )
                onCreated(id)
            } finally {
                creatingFlow.value = false
            }
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            snackbarFlow.value = "Proyecto eliminado."
        }
    }

    fun exportProjectToZip(context: Context, projectId: Long) {
        viewModelScope.launch {
            busyMessageFlow.value = "Comprimiendo proyecto en .ZIP…"
            try {
                val data = repository.getProjectWithFiles(projectId)
                if (data == null) {
                    snackbarFlow.value = "No se encontró el proyecto."
                    return@launch
                }
                val (project, files) = data
                ProjectZipManager.exportProjectToZip(context, project, files)
                    .onSuccess { uri ->
                        ProjectZipManager.shareZipUri(context, uri, project.name)
                    }
                    .onFailure { err ->
                        snackbarFlow.value = err.message ?: "Error al exportar .ZIP."
                    }
            } finally {
                busyMessageFlow.value = null
            }
        }
    }

    fun importProjectFromZip(context: Context, zipUri: Uri, onImported: (Long) -> Unit) {
        if (creatingFlow.value) return
        viewModelScope.launch {
            creatingFlow.value = true
            busyMessageFlow.value = "Extrayendo archivos del .ZIP…"
            try {
                ProjectZipManager.importProjectFromZip(context, zipUri)
                    .onSuccess { bundle ->
                        val projectId = repository.importFromZipBundle(bundle)
                        val typeName = if (bundle.detectedType == ProjectType.WEB) "Web" else "Android"
                        snackbarFlow.value = "Importado '${bundle.suggestedName}' ($typeName, ${bundle.files.size} archivos)."
                        onImported(projectId)
                    }
                    .onFailure { err ->
                        snackbarFlow.value = err.message ?: "No se pudo importar el archivo .ZIP."
                    }
            } finally {
                creatingFlow.value = false
                busyMessageFlow.value = null
            }
        }
    }

    fun loadGitHubRepositories() {
        if (_githubImportState.value.isLoadingRepos) return
        viewModelScope.launch {
            _githubImportState.update {
                it.copy(isLoadingRepos = true, errorMessage = null)
            }
            repository.listUserGitHubRepos()
                .onSuccess { list ->
                    _githubImportState.update {
                        it.copy(isLoadingRepos = false, repos = list, errorMessage = null)
                    }
                }
                .onFailure { err ->
                    _githubImportState.update {
                        it.copy(
                            isLoadingRepos = false,
                            errorMessage = err.message ?: "No se pudieron cargar tus repositorios."
                        )
                    }
                }
        }
    }

    fun importGitHubRepository(repo: GitHubRepoSummary, onImported: (Long) -> Unit) {
        if (_githubImportState.value.isImportingRepo) return
        viewModelScope.launch {
            _githubImportState.update {
                it.copy(
                    isImportingRepo = true,
                    importProgress = "Conectando con ${repo.fullName}…",
                    errorMessage = null
                )
            }
            repository.importFromGitHubRepository(
                repo = repo,
                onProgress = { msg ->
                    _githubImportState.update { it.copy(importProgress = msg) }
                }
            ).onSuccess { projectId ->
                _githubImportState.update {
                    it.copy(isImportingRepo = false, importProgress = "")
                }
                snackbarFlow.value = "Repositorio ${repo.fullName} importado a Room."
                onImported(projectId)
            }.onFailure { err ->
                _githubImportState.update {
                    it.copy(
                        isImportingRepo = false,
                        importProgress = "",
                        errorMessage = err.message ?: "Error al importar repositorio."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: ProjectRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(repository, settingsRepository) as T
            }
        }
    }
}
