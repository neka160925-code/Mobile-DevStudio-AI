package com.example.ui.screens.workspace

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ProjectType
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberPitchBackground
import com.example.ui.theme.CyberPitchBorder
import com.example.ui.theme.CyberPitchSurface
import com.example.ui.theme.CyberPitchSurfaceLow
import com.example.ui.theme.NeonGreen
import com.example.ui.viewmodel.WorkspaceUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiChatTab(
    state: WorkspaceUiState,
    onSendPrompt: (String) -> Unit,
    onUndoLastChange: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveProjectNotes: (String) -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var showProjectNotesDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val projectType = state.project?.projectType ?: ProjectType.WEB
    val projectNotes = state.project?.aiMemoryNotes.orEmpty()

    val suggestions = if (projectType == ProjectType.WEB) {
        listOf(
            "Añade una sección de preguntas frecuentes desplegable",
            "Agrega modo claro/oscuro interactivo",
            "Mejora los botones con animaciones y degradados neón",
            "Agrega un botón flotante de WhatsApp"
        )
    } else {
        listOf(
            "Añade buscador en tiempo real a la lista Room",
            "Agrega una pantalla de estadísticas con tarjetas M3",
            "Agrega categorías de color a cada registro",
            "Incluye botón de exportar resumen en texto"
        )
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Missing API Key warning banner
        if (!state.settings.hasGeminiKey) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = CyberAmber)
                    Text(
                        text = stringResource(R.string.chat_missing_api_key),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onOpenSettings,
                        border = BorderStroke(1.dp, CyberAmber),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = CyberAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ajustes", color = CyberAmber)
                    }
                }
            }
        }

        // Context + Project Notes + Undo Bar
        Surface(
            color = CyberPitchSurfaceLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${state.settings.geminiModel} · ${state.files.size} archivos",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = { showProjectNotesDialog = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Psychology,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (projectNotes.isNotBlank()) "Notas IA ✓" else stringResource(R.string.project_notes_button_label)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (projectNotes.isNotBlank()) {
                                    CyberCyan.copy(alpha = 0.14f)
                                } else {
                                    CyberPitchSurface
                                },
                                leadingIconContentColor = CyberCyan,
                                labelColor = CyberCyan
                            ),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = if (projectNotes.isNotBlank()) 0.6f else 0.35f)),
                            modifier = Modifier.testTag("chat_project_notes_chip")
                        )

                        if (state.snapshots.isNotEmpty()) {
                            AssistChip(
                                onClick = onUndoLastChange,
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Deshacer") },
                                colors = AssistChipDefaults.assistChipColors(
                                    leadingIconContentColor = CyberAmber,
                                    labelColor = CyberAmber
                                ),
                                border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.4f)),
                                modifier = Modifier.testTag("chat_undo_chip")
                            )
                        }
                    }
                }

                if (projectNotes.isNotBlank()) {
                    Surface(
                        color = CyberCyan.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                            .clickable { showProjectNotesDialog = true }
                            .testTag("active_project_notes_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.EditNote,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Memoria activa: $projectNotes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Chat Message List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.messages, key = { it.id }) { msg ->
                ChatMessageBubble(message = msg)
            }

            if (state.isAiThinking) {
                item(key = "thinking_indicator") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CyberPitchSurface),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_thinking_progress_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = CyberCyan,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = state.aiProgressMessage.ifBlank { "Analizando solicitud..." },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CyberCyan
                                    )
                                    Text(
                                        text = "${state.settings.geminiModel} · máx. 8192 tokens · ${state.files.size} archivos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                color = NeonGreen,
                                trackColor = CyberPitchBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Prompt Suggestions
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(suggestions) { suggestion ->
                AssistChip(
                    onClick = { inputText = suggestion },
                    label = { Text(suggestion, maxLines = 1) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = CyberPitchSurface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = BorderStroke(1.dp, CyberPitchBorder)
                )
            }
        }

        // Input Composer
        Surface(
            color = CyberPitchSurface,
            border = BorderStroke(1.dp, CyberPitchBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(stringResource(R.string.chat_placeholder)) },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = CyberPitchBorder,
                        focusedContainerColor = CyberPitchBackground,
                        unfocusedContainerColor = CyberPitchBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )

                IconButton(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty()) {
                            inputText = ""
                            onSendPrompt(toSend)
                        }
                    },
                    enabled = inputText.isNotBlank() && !state.isAiThinking,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = NeonGreen,
                        contentColor = CyberPitchBackground,
                        disabledContainerColor = CyberPitchBorder,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("ai_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.chat_send)
                    )
                }
            }
        }
    }

    if (showProjectNotesDialog) {
        ProjectMemoryNotesDialog(
            initialNotes = projectNotes,
            projectName = state.project?.name.orEmpty(),
            onDismiss = { showProjectNotesDialog = false },
            onSave = { updated ->
                onSaveProjectNotes(updated)
                showProjectNotesDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectMemoryNotesDialog(
    initialNotes: String,
    projectName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var notesDraft by remember(initialNotes) { mutableStateOf(initialNotes) }
    val quickRules = listOf(
        "No tocar DynamicsProcessing",
        "No borrar funciones previas",
        "Prohibido usar colores neón",
        "Mantener compatibilidad GitHub Actions"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberPitchSurface,
        icon = { Icon(Icons.Default.Psychology, contentDescription = null, tint = CyberCyan) },
        title = { Text(stringResource(R.string.project_notes_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (projectName.isNotBlank()) {
                        "Reglas exclusivas para \"$projectName\". Se inyectan automáticamente en el systemInstruction de Gemini en cada mensaje."
                    } else {
                        stringResource(R.string.project_notes_subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    placeholder = { Text(stringResource(R.string.project_notes_placeholder)) },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_notes_input")
                )

                Text(
                    text = "Atajos rápidos para agregar:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickRules.forEach { rule ->
                        AssistChip(
                            onClick = {
                                if (!notesDraft.contains(rule, ignoreCase = true)) {
                                    notesDraft = if (notesDraft.isBlank()) {
                                        "- $rule"
                                    } else {
                                        "${notesDraft.trimEnd()}\n- $rule"
                                    }
                                }
                            },
                            label = { Text(rule, style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = CyberPitchBackground,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(1.dp, CyberPitchBorder)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(notesDraft) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberCyan,
                    contentColor = CyberPitchBackground
                ),
                modifier = Modifier.testTag("save_project_notes_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (notesDraft.isNotBlank()) {
                    TextButton(
                        onClick = { notesDraft = "" },
                        modifier = Modifier.testTag("clear_project_notes_button")
                    ) {
                        Text("Limpiar")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}

@Composable
private fun ChatMessageBubble(message: ChatMessageEntity) {
    val isUser = message.role == "user"
    val isSystem = message.role == "system"

    val alignment = when {
        isUser -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }

    val containerColor = when {
        isUser -> MaterialTheme.colorScheme.primaryContainer
        isSystem -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        else -> CyberPitchSurface
    }

    val borderColor = when {
        isUser -> NeonGreen.copy(alpha = 0.45f)
        isSystem -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        else -> CyberPitchBorder
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(if (isSystem) 1f else 0.9f)
        ) {
            Column(
                modifier = Modifier.padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isSystem) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(15.dp)
                        )
                    } else if (!isUser) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = when {
                            isUser -> "Tú"
                            isSystem -> "Sistema"
                            else -> "Gemini DevStudio"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isUser -> NeonGreen
                            isSystem -> MaterialTheme.colorScheme.onErrorContainer
                            else -> CyberCyan
                        }
                    )
                }

                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (message.changedFilesCount > 0 && !isUser) {
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        color = NeonGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "✓ ${message.changedFilesCount} archivo(s) actualizados en Room",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
