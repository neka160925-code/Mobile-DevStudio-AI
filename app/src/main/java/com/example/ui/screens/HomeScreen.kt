package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectType
import com.example.data.remote.GitHubRepoSummary
import com.example.data.templates.ProjectTemplates
import com.example.data.templates.QuickTemplate
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberPitchBackground
import com.example.ui.theme.CyberPitchBorder
import com.example.ui.theme.CyberPitchSurface
import com.example.ui.theme.NeonGreen
import com.example.ui.viewmodel.GitHubImportUiState
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.ProjectFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenProject: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val githubImportState by viewModel.githubImportState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showGitHubImportDialog by remember { mutableStateOf(false) }
    var projectPendingDelete by remember { mutableStateOf<ProjectEntity?>(null) }

    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importProjectFromZip(context, uri, onOpenProject)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "IDE Portátil · Web & Android",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = NeonGreen,
                contentColor = CyberPitchBackground,
                modifier = Modifier.testTag("new_project_fab"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_new_project)) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Busy progress banner when importing/exporting ZIP
                state.isBusyMessage?.let { busyMsg ->
                    item(key = "busy_banner") {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = CyberPitchSurface)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(busyMsg, style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                                LinearProgressIndicator(
                                    color = CyberCyan,
                                    trackColor = CyberPitchBorder,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Hero Banner with live API/GitHub status
                item(key = "hero_banner") {
                    StudioHeroBanner(
                        hasGeminiKey = state.settings.hasGeminiKey,
                        geminiModel = state.settings.geminiModel,
                        githubUsername = state.settings.githubUsername,
                        hasGithubToken = state.settings.hasGithubToken,
                        onOpenSettings = onOpenSettings
                    )
                }

                // Primary Actions Row: + Nuevo Proyecto, Importar .ZIP, Importar de GitHub
                item(key = "primary_actions_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                zipPickerLauncher.launch(
                                    arrayOf(
                                        "application/zip",
                                        "application/x-zip-compressed",
                                        "application/octet-stream",
                                        "*/*"
                                    )
                                )
                            },
                            enabled = !state.isCreating,
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_zip_button")
                        ) {
                            Icon(
                                Icons.Default.FolderZip,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "📥 Importar .ZIP",
                                color = CyberCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                showGitHubImportDialog = true
                                if (state.settings.hasGithubToken) {
                                    viewModel.loadGitHubRepositories()
                                }
                            },
                            enabled = !state.isCreating,
                            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_github_button")
                        ) {
                            Icon(
                                Icons.Default.CloudDownload,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "🐙 Importar GitHub",
                                color = NeonGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Quick Templates section
                item(key = "quick_templates_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.section_quick_templates),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "1 toque para crear",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                item(key = "quick_templates_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(ProjectTemplates.allTemplates, key = { it.id }) { template ->
                            QuickTemplateCard(
                                template = template,
                                enabled = !state.isCreating,
                                onClick = {
                                    viewModel.createFromQuickTemplate(template, onOpenProject)
                                }
                            )
                        }
                    }
                }

                // Projects Header + Filters
                item(key = "projects_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${stringResource(R.string.section_my_projects)} (${state.projects.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.activeFilter == ProjectFilter.ALL,
                                onClick = { viewModel.setFilter(ProjectFilter.ALL) },
                                label = { Text(stringResource(R.string.filter_all)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = NeonGreen
                                ),
                                modifier = Modifier.testTag("filter_all_chip")
                            )
                            FilterChip(
                                selected = state.activeFilter == ProjectFilter.WEB,
                                onClick = { viewModel.setFilter(ProjectFilter.WEB) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Language,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Web") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = CyberCyan,
                                    selectedLeadingIconColor = CyberCyan
                                ),
                                modifier = Modifier.testTag("filter_web_chip")
                            )
                            FilterChip(
                                selected = state.activeFilter == ProjectFilter.ANDROID,
                                onClick = { viewModel.setFilter(ProjectFilter.ANDROID) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Android,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Android") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = NeonGreen,
                                    selectedLeadingIconColor = NeonGreen
                                ),
                                modifier = Modifier.testTag("filter_android_chip")
                            )
                        }
                    }
                }

                // Empty State vs Project Cards
                if (state.filteredProjects.isEmpty()) {
                    item(key = "empty_projects") {
                        EmptyProjectsCard(onCreateClick = { showCreateDialog = true })
                    }
                } else {
                    items(state.filteredProjects, key = { it.id }) { project ->
                        ProjectListCard(
                            project = project,
                            onClick = { onOpenProject(project.id) },
                            onExportZipClick = { viewModel.exportProjectToZip(context, project.id) },
                            onDeleteClick = { projectPendingDelete = project }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, type, templateId, pkg ->
                showCreateDialog = false
                viewModel.createCustomProject(
                    name = name,
                    description = desc,
                    type = type,
                    templateId = templateId,
                    packageName = pkg,
                    onCreated = onOpenProject
                )
            }
        )
    }

    if (showGitHubImportDialog) {
        GitHubRepoImportDialog(
            hasGithubToken = state.settings.hasGithubToken,
            importState = githubImportState,
            onDismiss = { if (!githubImportState.isImportingRepo) showGitHubImportDialog = false },
            onRefresh = { viewModel.loadGitHubRepositories() },
            onOpenSettings = {
                showGitHubImportDialog = false
                onOpenSettings()
            },
            onSelectRepo = { repo ->
                viewModel.importGitHubRepository(repo) { createdId ->
                    showGitHubImportDialog = false
                    onOpenProject(createdId)
                }
            }
        )
    }

    projectPendingDelete?.let { project ->
        AlertDialog(
            onDismissRequest = { projectPendingDelete = null },
            containerColor = CyberPitchSurface,
            title = { Text("Eliminar proyecto") },
            text = {
                Text("¿Seguro que quieres eliminar '${project.name}' y todo su historial local de Room? Esta acción no borra repositorios ya subidos a GitHub.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteProject(project.id)
                        projectPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun StudioHeroBanner(
    hasGeminiKey: Boolean,
    geminiModel: String,
    githubUsername: String,
    hasGithubToken: Boolean,
    onOpenSettings: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_hero_1798330567908)
    } else null

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CyberPitchBorder),
        colors = CardDefaults.cardColors(containerColor = CyberPitchSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_studio_hero_1798330567908,
                contentDescription = "Fondo del estudio de desarrollo móvil",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CyberPitchBackground.copy(alpha = 0.55f),
                                CyberPitchBackground.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = NeonGreen.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = geminiModel,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonGreen
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenSettings,
                        color = CyberPitchSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CyberPitchBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (hasGeminiKey && hasGithubToken) NeonGreen else MaterialTheme.colorScheme.tertiary)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    githubUsername.isNotBlank() -> "@$githubUsername"
                                    hasGeminiKey -> "Gemini OK · Falta GitHub"
                                    else -> "Configurar llaves"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Construye Webs y Apps desde tu teléfono",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Itera código con Gemini, importa/exporta .ZIP y sincroniza bidireccionalmente con GitHub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTemplateCard(
    template: QuickTemplate,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val isWeb = template.type == ProjectType.WEB
    val accent = if (isWeb) CyberCyan else NeonGreen
    val icon = when (template.id) {
        "landing_negocio" -> Icons.Default.RocketLaunch
        "catalogo_whatsapp" -> Icons.Default.Storefront
        else -> Icons.Default.Android
    }

    Card(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = CyberPitchSurface),
        modifier = Modifier
            .width(224.dp)
            .testTag("template_${template.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Text(
                    text = if (isWeb) "WEB" else "ANDROID",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Text(
                text = template.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProjectListCard(
    project: ProjectEntity,
    onClick: () -> Unit,
    onExportZipClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isWeb = project.projectType == ProjectType.WEB
    val accent = if (isWeb) CyberCyan else NeonGreen
    val formattedDate = remember(project.updatedAt) {
        SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()).format(Date(project.updatedAt))
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CyberPitchBorder),
        colors = CardDefaults.cardColors(containerColor = CyberPitchSurface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Icon(
                    imageVector = if (isWeb) Icons.Default.Public else Icons.Default.Android,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(11.dp).size(22.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isWeb) "🌐 Web" else "📱 Android",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (project.publishedUrl.isNotBlank()) {
                        Text(
                            text = "• GitHub Pages activo",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan
                        )
                    } else if (project.githubRepoOwner.isNotBlank()) {
                        Text(
                            text = "• ${project.githubRepoOwner}/${project.githubRepoName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("project_menu_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Opciones de ${project.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = CyberPitchSurface
                ) {
                    DropdownMenuItem(
                        text = { Text("📦 Exportar .ZIP") },
                        leadingIcon = {
                            Icon(Icons.Default.Archive, contentDescription = null, tint = CyberCyan)
                        },
                        onClick = {
                            menuExpanded = false
                            onExportZipClick()
                        },
                        modifier = Modifier.testTag("export_zip_project_${project.id}")
                    )
                    DropdownMenuItem(
                        text = { Text("Eliminar proyecto", color = CyberError) },
                        leadingIcon = {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CyberError)
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick()
                        },
                        modifier = Modifier.testTag("delete_project_${project.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun GitHubRepoImportDialog(
    hasGithubToken: Boolean,
    importState: GitHubImportUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectRepo: (GitHubRepoSummary) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(importState.repos, searchQuery) {
        if (searchQuery.isBlank()) {
            importState.repos
        } else {
            val q = searchQuery.trim().lowercase()
            importState.repos.filter {
                it.name.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.language.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberPitchSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🐙 Importar de GitHub", style = MaterialTheme.typography.titleLarge)
                if (hasGithubToken && !importState.isImportingRepo) {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Recargar repositorios", tint = CyberCyan)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    !hasGithubToken -> {
                        Text(
                            text = "Configura tu GITHUB_TOKEN en Ajustes para listar e importar tus repositorios públicos o privados.",
                            style = MaterialTheme.typography.bodyMedium,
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
                    }

                    importState.isImportingRepo -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = NeonGreen)
                            Text(
                                text = importState.importProgress.ifBlank { "Descargando árbol de archivos…" },
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberCyan
                            )
                        }
                    }

                    importState.isLoadingRepos -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CyberCyan)
                        }
                    }

                    else -> {
                        importState.errorMessage?.let { err ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyberError,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Filtrar repositorios…") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("github_repo_search_input")
                        )

                        if (filtered.isEmpty()) {
                            Text(
                                text = "No se encontraron repositorios.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filtered, key = { it.id }) { repo ->
                                    Card(
                                        onClick = { onSelectRepo(repo) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = CyberPitchBackground),
                                        border = BorderStroke(1.dp, CyberPitchBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = repo.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (repo.isPrivate) {
                                                    Icon(
                                                        Icons.Default.Lock,
                                                        contentDescription = "Privado",
                                                        tint = CyberAmber,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            if (repo.description.isNotBlank()) {
                                                Text(
                                                    text = repo.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                if (repo.language.isNotBlank()) {
                                                    Text(
                                                        text = repo.language,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NeonGreen
                                                    )
                                                }
                                                Text(
                                                    text = "rama: ${repo.defaultBranch}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CyberCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            if (!importState.isImportingRepo) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
    )
}

@Composable
private fun EmptyProjectsCard(onCreateClick: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_projects_1798330569167)
    } else null

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CyberPitchBorder),
        colors = CardDefaults.cardColors(containerColor = CyberPitchSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_empty_projects_1798330569167,
                contentDescription = "Ilustración estudio vacío",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(
                text = stringResource(R.string.empty_projects_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.empty_projects_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onCreateClick,
                border = BorderStroke(1.dp, NeonGreen),
                modifier = Modifier.testTag("empty_create_project_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = NeonGreen)
                Spacer(Modifier.width(6.dp))
                Text("Crear primer proyecto", color = NeonGreen)
            }
        }
    }
}

@Composable
private fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, type: ProjectType, templateId: String, packageName: String) -> Unit
) {
    var selectedType by remember { mutableStateOf(ProjectType.WEB) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var packageName by remember { mutableStateOf("com.neka.miapp") }
    var selectedTemplate by remember { mutableStateOf("landing_negocio") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberPitchSurface,
        title = { Text("Nuevo Proyecto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val webSelected = selectedType == ProjectType.WEB
                    Surface(
                        onClick = {
                            selectedType = ProjectType.WEB
                            selectedTemplate = "landing_negocio"
                        },
                        color = if (webSelected) MaterialTheme.colorScheme.secondaryContainer else CyberPitchBackground,
                        border = BorderStroke(1.dp, if (webSelected) CyberCyan else CyberPitchBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_web_option")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = CyberCyan)
                            Text("Proyecto Web", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    val androidSelected = selectedType == ProjectType.ANDROID
                    Surface(
                        onClick = {
                            selectedType = ProjectType.ANDROID
                            selectedTemplate = "android_compose_room"
                        },
                        color = if (androidSelected) MaterialTheme.colorScheme.primaryContainer else CyberPitchBackground,
                        border = BorderStroke(1.dp, if (androidSelected) NeonGreen else CyberPitchBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_android_option")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Android, contentDescription = null, tint = NeonGreen)
                            Text("App Android", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del proyecto") },
                    placeholder = {
                        Text(if (selectedType == ProjectType.WEB) "Ej: Cafetería Nova" else "Ej: Gestor Tareas")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_project_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción breve (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(visible = selectedType == ProjectType.WEB) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Base inicial:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "landing_negocio" to "Landing",
                                "catalogo_whatsapp" to "WhatsApp",
                                "blank_web" to "En blanco"
                            ).forEach { (id, label) ->
                                FilterChip(
                                    selected = selectedTemplate == id,
                                    onClick = { selectedTemplate = id },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = selectedType == ProjectType.ANDROID) {
                    OutlinedTextField(
                        value = packageName,
                        onValueChange = { packageName = it },
                        label = { Text("Paquete Android") },
                        placeholder = { Text("com.neka.miapp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = name.trim().ifBlank {
                        if (selectedType == ProjectType.WEB) "Proyecto Web" else "App Android"
                    }
                    onCreate(finalName, description.trim(), selectedType, selectedTemplate, packageName.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = CyberPitchBackground
                ),
                modifier = Modifier.testTag("confirm_create_project_button")
            ) {
                Text("Crear Estudio")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
