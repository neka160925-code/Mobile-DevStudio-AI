package com.example.ui.screens.workspace

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ProjectType
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberPitchBackground
import com.example.ui.theme.CyberPitchBorder
import com.example.ui.theme.CyberPitchSurface
import com.example.ui.theme.NeonGreen
import com.example.ui.viewmodel.IncrementalPushUiState
import com.example.ui.viewmodel.WorkspaceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class WorkspaceTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    viewModel: WorkspaceViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val publishState by viewModel.publishState.collectAsStateWithLifecycle()
    val buildState by viewModel.buildState.collectAsStateWithLifecycle()
    val pushState by viewModel.pushState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showPushDialog by remember { mutableStateOf(false) }
    var showProjectNotesDialog by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val project = state.project
    val isWeb = project?.projectType != ProjectType.ANDROID

    val tabs = remember(isWeb) {
        if (isWeb) {
            listOf(
                WorkspaceTabItem("chat", "Asistente IA", Icons.AutoMirrored.Filled.Chat),
                WorkspaceTabItem("preview", "Vista Previa", Icons.Default.Visibility),
                WorkspaceTabItem("files", "Archivos", Icons.Default.FolderOpen),
                WorkspaceTabItem("publish", "Publicar", Icons.Default.Public)
            )
        } else {
            listOf(
                WorkspaceTabItem("chat", "Asistente IA", Icons.AutoMirrored.Filled.Chat),
                WorkspaceTabItem("preview", "Vista Previa", Icons.Default.Visibility),
                WorkspaceTabItem("files", "Archivos", Icons.Default.FolderOpen),
                WorkspaceTabItem("build", "Compilar APK", Icons.Default.Build)
            )
        }
    }

    if (selectedTabIndex >= tabs.size) {
        selectedTabIndex = 0
    }

    Scaffold(
        containerColor = CyberPitchBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberPitchSurface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("workspace_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = project?.name ?: "Cargando estudio…",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isWeb) "🌐 Estudio Web Interactivo" else "📱 Estudio Android · ${project?.packageName.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isWeb) CyberCyan else NeonGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.exportProjectToZip(context) },
                        modifier = Modifier.testTag("workspace_export_zip_button")
                    ) {
                        Icon(
                            Icons.Default.Archive,
                            contentDescription = stringResource(R.string.action_export_zip),
                            tint = CyberCyan
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.clearPushFeedback()
                            showPushDialog = true
                        },
                        modifier = Modifier.testTag("workspace_push_github_button")
                    ) {
                        Icon(
                            Icons.Default.CloudUpload,
                            contentDescription = stringResource(R.string.action_push_github),
                            tint = NeonGreen
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier.testTag("workspace_more_menu_button")
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Más opciones del proyecto",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                            containerColor = CyberPitchSurface
                        ) {
                            DropdownMenuItem(
                                text = { Text("📦 Exportar .ZIP") },
                                leadingIcon = {
                                    Icon(Icons.Default.Archive, contentDescription = null, tint = CyberCyan)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    viewModel.exportProjectToZip(context)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("🐙 Push incremental a GitHub") },
                                leadingIcon = {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = NeonGreen)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    viewModel.clearPushFeedback()
                                    showPushDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("🧠 Notas IA del proyecto") },
                                leadingIcon = {
                                    Icon(Icons.Default.Psychology, contentDescription = null, tint = CyberCyan)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    showProjectNotesDialog = true
                                }
                            )
                            if (state.snapshots.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("↩️ Deshacer último cambio") },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = CyberAmber)
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        viewModel.undoLastChange()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Historial de versiones (${state.snapshots.size})") },
                                    leadingIcon = {
                                        Icon(Icons.Default.History, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        showHistorySheet = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = CyberPitchSurface,
                tonalElevation = 0.dp
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = selectedTabIndex == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTabIndex = index },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = if (isWeb) CyberCyan else NeonGreen,
                            selectedTextColor = if (isWeb) CyberCyan else NeonGreen,
                            indicatorColor = if (isWeb) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("workspace_tab_${tab.id}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (project == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NeonGreen)
                }
            } else {
                when (tabs[selectedTabIndex].id) {
                    "chat" -> AiChatTab(
                        state = state,
                        onSendPrompt = viewModel::sendAiMessage,
                        onUndoLastChange = viewModel::undoLastChange,
                        onOpenSettings = onOpenSettings,
                        onSaveProjectNotes = viewModel::saveProjectNotes
                    )
                    "preview" -> WebPreviewTab(
                        files = state.files,
                        projectType = project.projectType,
                        projectName = project.name,
                        packageName = project.packageName,
                        isDesktopMode = state.isDesktopPreview,
                        isAiThinking = state.isAiThinking,
                        reloadNonce = state.previewReloadNonce,
                        consoleLogs = state.consoleLogs,
                        onToggleDesktop = viewModel::setDesktopPreview,
                        onReload = viewModel::reloadPreview,
                        onConsoleLog = viewModel::appendConsoleLog,
                        onClearConsole = viewModel::clearConsoleLogs,
                        onGenerateAndroidSimulator = viewModel::generateAndroidSimulatorWithAi
                    )
                    "files" -> FilesExplorerTab(
                        files = state.files,
                        onSaveFile = viewModel::saveFile,
                        onDeleteFile = viewModel::deleteFile
                    )
                    "publish" -> WebPublishTab(
                        publishState = publishState,
                        settings = state.settings,
                        fileCount = state.files.size,
                        onRepoNameChange = viewModel::updatePublishRepoName,
                        onCommitMessageChange = viewModel::updatePublishCommitMessage,
                        onPublishClick = viewModel::publishWebProject,
                        onOpenSettings = onOpenSettings
                    )
                    "build" -> AndroidBuildTab(
                        buildState = buildState,
                        settings = state.settings,
                        files = state.files,
                        onRepoNameChange = viewModel::updateBuildRepoName,
                        onCommitMessageChange = viewModel::updateBuildCommitMessage,
                        onTriggerBuild = viewModel::triggerAndroidCloudBuild,
                        onRefreshStatus = viewModel::refreshBuildStatusNow,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            if (showProjectNotesDialog && project != null) {
                ProjectMemoryNotesDialog(
                    initialNotes = project.aiMemoryNotes,
                    projectName = project.name,
                    onDismiss = { showProjectNotesDialog = false },
                    onSave = { updated ->
                        viewModel.saveProjectNotes(updated)
                        showProjectNotesDialog = false
                    }
                )
            }
        }
    }

    if (showPushDialog && project != null) {
        IncrementalPushDialog(
            linkedOwner = project.githubRepoOwner,
            hasGithubToken = state.settings.hasGithubToken,
            fileCount = state.files.size,
            pushState = pushState,
            onRepoNameChange = viewModel::updatePushRepoName,
            onCommitMessageChange = viewModel::updatePushCommitMessage,
            onPushClick = viewModel::executeIncrementalPush,
            onOpenSettings = {
                showPushDialog = false
                onOpenSettings()
            },
            onDismiss = { if (!pushState.isPushing) showPushDialog = false }
        )
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = CyberPitchSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.chat_version_history),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Cada iteración de la IA o edición manual guarda una instantánea completa en Room.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.snapshots, key = { it.id }) { snapshot ->
                        val dateStr = remember(snapshot.createdAt) {
                            SimpleDateFormat("dd MMM · HH:mm:ss", Locale.getDefault())
                                .format(Date(snapshot.createdAt))
                        }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CyberPitchBackground),
                            border = BorderStroke(1.dp, CyberPitchBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = snapshot.summary,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        viewModel.restoreSnapshot(snapshot.id)
                                        showHistorySheet = false
                                    },
                                    border = BorderStroke(1.dp, CyberAmber),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, tint = CyberAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restaurar", color = CyberAmber)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncrementalPushDialog(
    linkedOwner: String,
    hasGithubToken: Boolean,
    fileCount: Int,
    pushState: IncrementalPushUiState,
    onRepoNameChange: (String) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onPushClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberPitchSurface,
        title = { Text("🐙 ${stringResource(R.string.github_push_title)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!hasGithubToken) {
                    Text(
                        text = "Configura tu GITHUB_TOKEN en Ajustes para sincronizar archivos con GitHub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberAmber,
                            contentColor = CyberPitchBackground
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ir a Ajustes")
                    }
                } else {
                    Text(
                        text = if (linkedOwner.isNotBlank()) {
                            "Vinculado a $linkedOwner · Detecta automáticamente el SHA de cada archivo ($fileCount archivos) para evitar conflictos 409."
                        } else {
                            "Detecta automáticamente el SHA de cada archivo ($fileCount archivos) y omite los que no cambiaron."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = pushState.repoNameInput,
                        onValueChange = onRepoNameChange,
                        label = { Text("Repositorio destino") },
                        singleLine = true,
                        enabled = !pushState.isPushing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("incremental_push_repo_input")
                    )

                    OutlinedTextField(
                        value = pushState.commitMessageInput,
                        onValueChange = onCommitMessageChange,
                        label = { Text(stringResource(R.string.github_commit_message_label)) },
                        placeholder = { Text(stringResource(R.string.github_commit_message_hint)) },
                        singleLine = false,
                        maxLines = 3,
                        enabled = !pushState.isPushing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("incremental_push_commit_input")
                    )

                    if (pushState.isPushing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = NeonGreen,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = pushState.progressMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberCyan
                            )
                        }
                    }

                    pushState.summaryMessage?.let { summary ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                Text(summary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (pushState.repoUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pushState.repoUrl)))
                                    }
                                },
                                border = BorderStroke(1.dp, CyberCyan),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Abrir repositorio en GitHub", color = CyberCyan)
                            }
                        }
                    }

                    pushState.errorMessage?.let { err ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyberError.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CyberError, modifier = Modifier.size(18.dp))
                                Text(err, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (hasGithubToken) {
                Button(
                    onClick = onPushClick,
                    enabled = !pushState.isPushing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = CyberPitchBackground
                    ),
                    modifier = Modifier.testTag("confirm_incremental_push_button")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hacer Push")
                }
            }
        },
        dismissButton = {
            if (!pushState.isPushing) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
    )
}
