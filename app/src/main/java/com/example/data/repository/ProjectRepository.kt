package com.example.data.repository

import com.example.data.local.ChatMessageEntity
import com.example.data.local.DevStudioDao
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectSnapshotEntity
import com.example.data.local.ProjectType
import com.example.data.local.SettingsRepository
import com.example.data.remote.GeminiClient
import com.example.data.remote.GeminiEditResponse
import com.example.data.remote.GitHubClient
import com.example.data.remote.GitHubRelease
import com.example.data.remote.GitHubRepoSummary
import com.example.data.remote.UpsertOutcome
import com.example.data.remote.WorkflowRunStatus
import com.example.data.templates.ProjectTemplates
import com.example.util.ImportedProjectBundle
import com.example.util.ProjectZipManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class PublishWebResult(
    val repoUrl: String,
    val livePagesUrl: String,
    val createdCount: Int,
    val updatedCount: Int,
    val unchangedCount: Int
)

data class AndroidBuildTriggerResult(
    val owner: String,
    val repoName: String,
    val repoUrl: String,
    val actionsUrl: String,
    val keystoreInjected: Boolean,
    val createdCount: Int,
    val updatedCount: Int,
    val unchangedCount: Int
)

data class IncrementalPushResult(
    val owner: String,
    val repoName: String,
    val repoUrl: String,
    val createdCount: Int,
    val updatedCount: Int,
    val unchangedCount: Int
)

class ProjectRepository(
    private val dao: DevStudioDao,
    private val settingsRepository: SettingsRepository,
    val geminiClient: GeminiClient,
    val githubClient: GitHubClient
) {

    fun observeAllProjects(): Flow<List<ProjectEntity>> = dao.observeAllProjects()

    fun observeProject(projectId: Long): Flow<ProjectEntity?> = dao.observeProject(projectId)

    fun observeFiles(projectId: Long): Flow<List<ProjectFileEntity>> = dao.observeFiles(projectId)

    fun observeChat(projectId: Long): Flow<List<ChatMessageEntity>> = dao.observeChatMessages(projectId)

    fun observeSnapshots(projectId: Long): Flow<List<ProjectSnapshotEntity>> = dao.observeSnapshots(projectId)

    suspend fun createProjectFromTemplate(
        name: String,
        description: String,
        type: ProjectType,
        templateId: String,
        packageName: String = ""
    ): Long {
        val cleanName = name.trim().ifBlank { "Nuevo Proyecto" }
        val cleanPkg = if (type == ProjectType.ANDROID) {
            ProjectTemplates.sanitizePackage(
                packageName.ifBlank { "com.neka.${ProjectTemplates.sanitizeRepoName(cleanName).replace("-", "")}" }
            )
        } else {
            ""
        }
        val files = ProjectTemplates.buildFilesForTemplate(templateId, cleanName, cleanPkg)
        val welcome = when (type) {
            ProjectType.WEB -> "¡Proyecto Web '$cleanName' listo con ${files.size} archivos! Pídeme cambios de diseño, secciones nuevas o funciones en JavaScript y verás la vista previa al instante."
            ProjectType.ANDROID -> "¡App Android '$cleanName' ($cleanPkg) lista con ${files.size} archivos incluyendo Room y .github/workflows/build-apk.yml! Pídeme nuevas pantallas o lógica en Kotlin + Compose."
        }
        val project = ProjectEntity(
            name = cleanName,
            description = description.trim().ifBlank {
                if (type == ProjectType.WEB) "Proyecto Web interactivo" else "App Android Compose"
            },
            type = type.key,
            packageName = cleanPkg,
            githubRepoName = ProjectTemplates.sanitizeRepoName(cleanName)
        )
        return dao.createProjectWithInitialFiles(project, files, welcome)
    }

    suspend fun deleteProject(projectId: Long) {
        dao.deleteProjectById(projectId)
    }

    suspend fun getProjectWithFiles(projectId: Long): Pair<ProjectEntity, List<ProjectFileEntity>>? {
        val project = dao.getProjectById(projectId) ?: return null
        val files = dao.getFilesSync(projectId)
        return project to files
    }

    suspend fun importFromZipBundle(bundle: ImportedProjectBundle): Long {
        val typeLabel = if (bundle.detectedType == ProjectType.WEB) "Proyecto Web" else "App Android"
        val skippedNote = if (bundle.skippedCount > 0) {
            " (${bundle.skippedCount} archivo(s) binarios o de compilación omitidos)."
        } else {
            "."
        }
        val welcome = "📥 Importado desde .ZIP como $typeLabel con ${bundle.files.size} archivos de código$skippedNote Ya puedes iterarlo con Gemini, previsualizarlo o subirlo a GitHub."
        val project = ProjectEntity(
            name = bundle.suggestedName,
            description = "Importado desde archivo .ZIP ($typeLabel)",
            type = bundle.detectedType.key,
            packageName = bundle.detectedPackageName,
            githubRepoName = ProjectTemplates.sanitizeRepoName(bundle.suggestedName)
        )
        return dao.createProjectWithInitialFiles(project, bundle.files, welcome)
    }

    suspend fun listUserGitHubRepos(): Result<List<GitHubRepoSummary>> {
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.hasGithubToken) {
            return Result.failure(IllegalStateException("Configura tu GITHUB_TOKEN en Ajustes para ver tus repositorios."))
        }
        return githubClient.listUserRepos(settings.githubToken)
    }

    suspend fun importFromGitHubRepository(
        repo: GitHubRepoSummary,
        onProgress: (String) -> Unit
    ): Result<Long> = runCatching {
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.hasGithubToken) {
            throw IllegalStateException("Configura tu GITHUB_TOKEN en Ajustes primero.")
        }

        val (files, skippedCount) = githubClient.downloadRepositoryCodeFiles(
            rawToken = settings.githubToken,
            owner = repo.owner,
            repo = repo.name,
            branch = repo.defaultBranch,
            onProgress = onProgress
        ).getOrThrow()

        val (detectedType, detectedPkg) = ProjectZipManager.detectProjectMetadata(files)
        val typeLabel = if (detectedType == ProjectType.WEB) "Proyecto Web" else "App Android"
        val skippedNote = if (skippedCount > 0) " ($skippedCount omitidos por ser binarios/build)." else "."
        val welcome = "🐙 Repositorio ${repo.fullName} (rama ${repo.defaultBranch}) importado como $typeLabel con ${files.size} archivos$skippedNote Vinculado listo para Push incremental con detección automática de SHA."

        val project = ProjectEntity(
            name = repo.name,
            description = repo.description.ifBlank { "Importado desde GitHub (${repo.fullName})" },
            type = detectedType.key,
            packageName = detectedPkg,
            githubRepoOwner = repo.owner,
            githubRepoName = repo.name
        )
        dao.createProjectWithInitialFiles(project, files, welcome)
    }

    suspend fun pushIncrementalToGitHub(
        projectId: Long,
        requestedRepoName: String,
        customCommitMessage: String,
        onProgress: (String) -> Unit
    ): Result<IncrementalPushResult> = runCatching {
        val project = dao.getProjectById(projectId)
            ?: throw IllegalStateException("Proyecto no encontrado.")
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.hasGithubToken) {
            throw IllegalStateException("Configura tu GITHUB_TOKEN en Ajustes antes de hacer Push.")
        }

        onProgress("Verificando cuenta de GitHub…")
        val user = githubClient.verifyAccount(settings.githubToken).getOrThrow()
        settingsRepository.saveGithubProfile(user.login, user.avatarUrl)

        val owner = project.githubRepoOwner.ifBlank { user.login }
        val repoName = ProjectTemplates.sanitizeRepoName(
            requestedRepoName.ifBlank { project.githubRepoName.ifBlank { project.name } }
        )

        onProgress("Conectando con $owner/$repoName…")
        val repo = githubClient.ensureRepository(
            rawToken = settings.githubToken,
            owner = owner,
            repoName = repoName,
            description = project.description
        ).getOrThrow()

        val files = dao.getFilesSync(projectId)
        if (files.isEmpty()) throw IllegalStateException("No hay archivos para subir.")

        val commitBase = customCommitMessage.trim().ifBlank { "Actualización incremental desde Mobile DevStudio AI" }
        var created = 0
        var updated = 0
        var unchanged = 0

        files.forEachIndexed { idx, file ->
            onProgress("Verificando SHA (${idx + 1}/${files.size}): ${file.path}…")
            val outcome = githubClient.upsertFile(
                rawToken = settings.githubToken,
                owner = repo.owner,
                repo = repo.name,
                path = file.path,
                content = file.content,
                commitMessage = "$commitBase (${file.path})",
                branch = repo.defaultBranch
            ).getOrThrow()
            when (outcome) {
                UpsertOutcome.CREATED -> created++
                UpsertOutcome.UPDATED -> updated++
                UpsertOutcome.UNCHANGED -> unchanged++
            }
        }

        dao.updateProject(
            project.copy(
                githubRepoOwner = repo.owner,
                githubRepoName = repo.name,
                updatedAt = System.currentTimeMillis()
            )
        )

        IncrementalPushResult(
            owner = repo.owner,
            repoName = repo.name,
            repoUrl = repo.htmlUrl,
            createdCount = created,
            updatedCount = updated,
            unchangedCount = unchanged
        )
    }

    suspend fun saveFileManual(projectId: Long, path: String, content: String) {
        val cleanPath = path.trim().trimStart('/')
        if (cleanPath.isBlank() || cleanPath.contains("..")) return

        val existingFiles = dao.getFilesSync(projectId)
        val snapshotId = dao.insertSnapshot(
            ProjectSnapshotEntity(
                projectId = projectId,
                summary = "Antes de editar $cleanPath",
                filesJson = serializeFiles(existingFiles)
            )
        )
        val existing = existingFiles.firstOrNull { it.path == cleanPath }
        dao.upsertFile(
            ProjectFileEntity(
                id = existing?.id ?: 0,
                projectId = projectId,
                path = cleanPath,
                content = content,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.touchProject(projectId)
        if (snapshotId > 0) {
            // Snapshot saved for undo
        }
    }

    suspend fun deleteFile(projectId: Long, path: String) {
        val existingFiles = dao.getFilesSync(projectId)
        dao.insertSnapshot(
            ProjectSnapshotEntity(
                projectId = projectId,
                summary = "Antes de eliminar $path",
                filesJson = serializeFiles(existingFiles)
            )
        )
        dao.deleteFile(projectId, path)
        dao.touchProject(projectId)
    }

    suspend fun updateProjectNotes(projectId: Long, notes: String) {
        dao.updateProjectNotes(
            projectId = projectId,
            notes = notes.trim()
        )
    }

    suspend fun sendAiPrompt(projectId: Long, userPrompt: String): Result<GeminiEditResponse> {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isEmpty()) {
            return Result.failure(IllegalArgumentException("Escribe una instrucción para la IA."))
        }
        val project = dao.getProjectById(projectId)
            ?: return Result.failure(IllegalStateException("Proyecto no encontrado."))
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.hasGeminiKey) {
            return Result.failure(IllegalStateException("Configura tu GEMINI_API_KEY en Ajustes para usar el Asistente IA."))
        }

        val currentFiles = dao.getFilesSync(projectId)
        val recentChat = dao.getRecentChatMessages(projectId, limit = 8)

        // Persist user prompt immediately
        dao.insertChatMessage(
            ChatMessageEntity(
                projectId = projectId,
                role = "user",
                content = cleanPrompt
            )
        )

        val aiResult = geminiClient.iterateProject(
            rawApiKey = settings.geminiApiKey,
            rawModel = settings.geminiModel,
            project = project,
            currentFiles = currentFiles,
            recentMessages = recentChat,
            userPrompt = cleanPrompt,
            permanentStyleRules = settings.systemPromptRules
        )

        return aiResult.fold(
            onSuccess = { response ->
                var createdSnapshotId: Long? = null
                if (response.files.isNotEmpty()) {
                    createdSnapshotId = dao.insertSnapshot(
                        ProjectSnapshotEntity(
                            projectId = projectId,
                            summary = "Antes de: ${cleanPrompt.take(54)}",
                            filesJson = serializeFiles(currentFiles)
                        )
                    )
                    val existingByPath = currentFiles.associateBy { it.path }
                    val now = System.currentTimeMillis()
                    val updatedEntities = response.files.map { change ->
                        val existing = existingByPath[change.path]
                        ProjectFileEntity(
                            id = existing?.id ?: 0,
                            projectId = projectId,
                            path = change.path,
                            content = change.content,
                            updatedAt = now
                        )
                    }
                    dao.upsertFiles(updatedEntities)
                    dao.touchProject(projectId, now)
                }

                dao.insertChatMessage(
                    ChatMessageEntity(
                        projectId = projectId,
                        role = "assistant",
                        content = response.summary,
                        changedFilesCount = response.files.size,
                        snapshotId = createdSnapshotId
                    )
                )
                Result.success(response)
            },
            onFailure = { error ->
                dao.insertChatMessage(
                    ChatMessageEntity(
                        projectId = projectId,
                        role = "system",
                        content = "Error IA: ${error.message ?: "No se pudo completar la solicitud."}"
                    )
                )
                Result.failure(error)
            }
        )
    }

    suspend fun undoLastChange(projectId: Long): Result<String> {
        val latest = dao.getLatestSnapshot(projectId)
            ?: return Result.failure(IllegalStateException("No hay cambios anteriores para deshacer."))
        return restoreSnapshot(projectId, latest.id, consumeSnapshot = true)
    }

    suspend fun restoreSnapshot(
        projectId: Long,
        snapshotId: Long,
        consumeSnapshot: Boolean = false
    ): Result<String> = runCatching {
        val snapshot = dao.getSnapshotById(snapshotId)
            ?: throw IllegalStateException("Versión no encontrada.")
        val files = deserializeFiles(projectId, snapshot.filesJson)
        dao.replaceAllProjectFiles(projectId, files)
        if (consumeSnapshot) {
            dao.deleteSnapshotById(snapshot.id)
        }
        dao.insertChatMessage(
            ChatMessageEntity(
                projectId = projectId,
                role = "system",
                content = "↩️ Restaurado al estado: ${snapshot.summary} (${files.size} archivos)."
            )
        )
        snapshot.summary
    }

    suspend fun publishWebToGitHubPages(
        projectId: Long,
        requestedRepoName: String,
        customCommitMessage: String = "",
        onProgress: (String) -> Unit
    ): Result<PublishWebResult> = runCatching {
        val project = dao.getProjectById(projectId)
            ?: throw IllegalStateException("Proyecto no encontrado.")
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.hasGithubToken) {
            throw IllegalStateException("Configura tu GITHUB_TOKEN en Ajustes antes de publicar.")
        }

        onProgress("Verificando cuenta de GitHub…")
        val user = githubClient.verifyAccount(settings.githubToken).getOrThrow()
        settingsRepository.saveGithubProfile(user.login, user.avatarUrl)

        val owner = project.githubRepoOwner.ifBlank { user.login }
        val repoName = ProjectTemplates.sanitizeRepoName(requestedRepoName.ifBlank { project.name })
        onProgress("Preparando repositorio $owner/$repoName…")
        val repo = githubClient.ensureRepository(
            rawToken = settings.githubToken,
            owner = owner,
            repoName = repoName,
            description = project.description
        ).getOrThrow()

        val files = dao.getFilesSync(projectId)
            .sortedByDescending { it.path.equals("index.html", ignoreCase = true) }
        if (files.isEmpty()) throw IllegalStateException("El proyecto no tiene archivos para subir.")

        val commitBase = customCommitMessage.trim().ifBlank { "Publicación web desde Mobile DevStudio AI" }
        var created = 0
        var updated = 0
        var unchanged = 0

        files.forEachIndexed { idx, file ->
            onProgress("Push SHA (${idx + 1}/${files.size}): ${file.path}…")
            val outcome = githubClient.upsertFile(
                rawToken = settings.githubToken,
                owner = repo.owner,
                repo = repo.name,
                path = file.path,
                content = file.content,
                commitMessage = "$commitBase (${file.path})",
                branch = repo.defaultBranch
            ).getOrThrow()
            when (outcome) {
                UpsertOutcome.CREATED -> created++
                UpsertOutcome.UPDATED -> updated++
                UpsertOutcome.UNCHANGED -> unchanged++
            }
        }

        onProgress("Esperando sincronización de la rama ${repo.defaultBranch} (2 s)…")
        delay(2000L)

        onProgress("Activando GitHub Pages…")
        val liveUrl = githubClient.enableGitHubPages(
            rawToken = settings.githubToken,
            owner = repo.owner,
            repo = repo.name,
            branch = repo.defaultBranch
        ).getOrThrow()

        dao.updateProject(
            project.copy(
                githubRepoOwner = repo.owner,
                githubRepoName = repo.name,
                publishedUrl = liveUrl,
                updatedAt = System.currentTimeMillis()
            )
        )

        PublishWebResult(
            repoUrl = repo.htmlUrl,
            livePagesUrl = liveUrl,
            createdCount = created,
            updatedCount = updated,
            unchangedCount = unchanged
        )
    }

    suspend fun uploadAndTriggerAndroidBuild(
        projectId: Long,
        requestedRepoName: String,
        customCommitMessage: String = "",
        onProgress: (String) -> Unit
    ): Result<AndroidBuildTriggerResult> = runCatching {
        val project = dao.getProjectById(projectId)
            ?: throw IllegalStateException("Proyecto no encontrado.")
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.hasGithubToken) {
            throw IllegalStateException("Configura tu GITHUB_TOKEN en Ajustes antes de compilar.")
        }

        onProgress("Verificando cuenta de GitHub…")
        val user = githubClient.verifyAccount(settings.githubToken).getOrThrow()
        settingsRepository.saveGithubProfile(user.login, user.avatarUrl)

        val owner = project.githubRepoOwner.ifBlank { user.login }
        val repoName = ProjectTemplates.sanitizeRepoName(requestedRepoName.ifBlank { project.name })
        onProgress("Creando o abriendo repositorio $owner/$repoName…")
        val repo = githubClient.ensureRepository(
            rawToken = settings.githubToken,
            owner = owner,
            repoName = repoName,
            description = project.description
        ).getOrThrow()

        var keystoreInjected = false
        if (settings.hasKeystore) {
            onProgress("Encriptando e inyectando secreto KEYSTORE_BASE64…")
            githubClient.setActionsSecret(
                rawToken = settings.githubToken,
                owner = repo.owner,
                repo = repo.name,
                secretName = "KEYSTORE_BASE64",
                secretValue = settings.keystoreBase64
            ).getOrThrow()
            keystoreInjected = true
        }

        val files = dao.getFilesSync(projectId)
        if (files.isEmpty()) throw IllegalStateException("No hay archivos para compilar.")

        val commitBase = customCommitMessage.trim().ifBlank { "Sync Android desde Mobile DevStudio AI" }
        var created = 0
        var updated = 0
        var unchanged = 0

        // Upload non-workflow files first so the final workflow push triggers GitHub Actions cleanly
        val sortedFiles = files.sortedBy { it.path.startsWith(".github/workflows/") }
        sortedFiles.forEachIndexed { idx, file ->
            onProgress("Push SHA (${idx + 1}/${sortedFiles.size}): ${file.path}…")
            val outcome = githubClient.upsertFile(
                rawToken = settings.githubToken,
                owner = repo.owner,
                repo = repo.name,
                path = file.path,
                content = file.content,
                commitMessage = "$commitBase (${file.path})",
                branch = repo.defaultBranch
            ).getOrThrow()
            when (outcome) {
                UpsertOutcome.CREATED -> created++
                UpsertOutcome.UPDATED -> updated++
                UpsertOutcome.UNCHANGED -> unchanged++
            }
        }

        onProgress("Disparando compilación en GitHub Actions…")
        githubClient.triggerWorkflowDispatch(
            rawToken = settings.githubToken,
            owner = repo.owner,
            repo = repo.name,
            workflowFile = "build-apk.yml",
            ref = repo.defaultBranch
        )

        val actionsUrl = "https://github.com/${repo.owner}/${repo.name}/actions"
        dao.updateProject(
            project.copy(
                githubRepoOwner = repo.owner,
                githubRepoName = repo.name,
                lastWorkflowUrl = actionsUrl,
                updatedAt = System.currentTimeMillis()
            )
        )

        AndroidBuildTriggerResult(
            owner = repo.owner,
            repoName = repo.name,
            repoUrl = repo.htmlUrl,
            actionsUrl = actionsUrl,
            keystoreInjected = keystoreInjected,
            createdCount = created,
            updatedCount = updated,
            unchangedCount = unchanged
        )
    }

    suspend fun pollAndroidWorkflowStatus(
        owner: String,
        repo: String
    ): Result<Pair<WorkflowRunStatus?, GitHubRelease?>> = runCatching {
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.hasGithubToken) {
            throw IllegalStateException("Falta GITHUB_TOKEN en Ajustes.")
        }
        val run = githubClient.getLatestWorkflowRun(settings.githubToken, owner, repo).getOrThrow()
        val release = if (run?.status == "completed" && run.conclusion == "success") {
            githubClient.getLatestRelease(settings.githubToken, owner, repo).getOrNull()
        } else {
            null
        }
        run to release
    }

    suspend fun updateProjectReleaseUrl(projectId: Long, releaseUrl: String) {
        val project = dao.getProjectById(projectId) ?: return
        dao.updateProject(project.copy(lastReleaseUrl = releaseUrl, updatedAt = System.currentTimeMillis()))
    }

    private fun serializeFiles(files: List<ProjectFileEntity>): String {
        val array = JSONArray()
        files.forEach { file ->
            array.put(
                JSONObject().apply {
                    put("path", file.path)
                    put("content", file.content)
                }
            )
        }
        return array.toString()
    }

    private fun deserializeFiles(projectId: Long, json: String): List<ProjectFileEntity> {
        val array = JSONArray(json)
        val now = System.currentTimeMillis()
        val list = mutableListOf<ProjectFileEntity>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                ProjectFileEntity(
                    projectId = projectId,
                    path = obj.getString("path"),
                    content = obj.getString("content"),
                    updatedAt = now
                )
            )
        }
        return list
    }
}
