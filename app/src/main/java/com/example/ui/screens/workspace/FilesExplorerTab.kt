package com.example.ui.screens.workspace

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectFileEntity
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberPitchBackground
import com.example.ui.theme.CyberPitchBorder
import com.example.ui.theme.CyberPitchSurface
import com.example.ui.theme.CyberPitchSurfaceLow
import com.example.ui.theme.NeonGreen

@Composable
fun FilesExplorerTab(
    files: List<ProjectFileEntity>,
    onSaveFile: (path: String, content: String) -> Unit,
    onDeleteFile: (path: String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedPath by remember(files) {
        mutableStateOf(
            files.firstOrNull { it.path == "index.html" }?.path
                ?: files.firstOrNull { it.path.endsWith("MainActivity.kt") }?.path
                ?: files.firstOrNull()?.path
                ?: ""
        )
    }

    val currentFile = files.firstOrNull { it.path == selectedPath } ?: files.firstOrNull()
    var editorText by remember(currentFile?.path, currentFile?.updatedAt) {
        mutableStateOf(currentFile?.content.orEmpty())
    }
    var hasUnsavedChanges by remember(currentFile?.path, currentFile?.updatedAt) {
        mutableStateOf(false)
    }
    var showNewFileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(files) {
        if (files.none { it.path == selectedPath } && files.isNotEmpty()) {
            selectedPath = files.first().path
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal File Tree Tabs + Add File Button
        Surface(
            color = CyberPitchSurfaceLow,
            border = BorderStroke(1.dp, CyberPitchBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(files, key = { it.path }) { file ->
                        val isSelected = file.path == currentFile?.path
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedPath = file.path },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (file.path.endsWith(".kt") || file.path.endsWith(".js") || file.path.endsWith(".html")) {
                                        Icons.Default.Code
                                    } else {
                                        Icons.Default.Description
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = file.path.substringAfterLast('/'),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = CyberCyan,
                                selectedLeadingIconColor = CyberCyan
                            )
                        )
                    }
                }

                IconButton(
                    onClick = { showNewFileDialog = true },
                    modifier = Modifier.testTag("add_file_button")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = stringResource(R.string.files_new_file),
                        tint = NeonGreen
                    )
                }
            }
        }

        if (currentFile == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("No hay archivos en este proyecto.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            // Active File Path Bar & Actions
            Surface(
                color = CyberPitchSurface,
                border = BorderStroke(1.dp, CyberPitchBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentFile.path,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan
                        )
                        Text(
                            text = "${editorText.lines().size} líneas · ${editorText.length} caracteres",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { clipboard.setText(AnnotatedString(editorText)) },
                            modifier = Modifier.testTag("copy_code_button")
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.action_copy),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (files.size > 1) {
                            IconButton(
                                onClick = { onDeleteFile(currentFile.path) },
                                modifier = Modifier.testTag("delete_file_button")
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (hasUnsavedChanges) {
                            Button(
                                onClick = {
                                    onSaveFile(currentFile.path, editorText)
                                    hasUnsavedChanges = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonGreen,
                                    contentColor = CyberPitchBackground
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("save_file_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Guardar")
                            }
                        }
                    }
                }
            }

            // Code Editor Surface
            val verticalScroll = rememberScrollState()
            val horizontalScroll = rememberScrollState()

            Surface(
                color = CyberPitchBackground,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                BasicTextField(
                    value = editorText,
                    onValueChange = {
                        editorText = it
                        hasUnsavedChanges = it != currentFile.content
                    },
                    textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onBackground),
                    cursorBrush = SolidColor(NeonGreen),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(verticalScroll)
                        .horizontalScroll(horizontalScroll)
                        .padding(14.dp)
                        .testTag("code_editor_field")
                )
            }
        }
    }

    if (showNewFileDialog) {
        var newPath by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = CyberPitchSurface,
            title = { Text(stringResource(R.string.files_new_file)) },
            text = {
                OutlinedTextField(
                    value = newPath,
                    onValueChange = { newPath = it },
                    label = { Text("Ruta relativa") },
                    placeholder = { Text("Ej: components.js o app/src/main/java/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newPath.trim().trimStart('/')
                        if (clean.isNotBlank()) {
                            onSaveFile(clean, "// Archivo creado en Mobile DevStudio AI\n")
                            selectedPath = clean
                            showNewFileDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = CyberPitchBackground
                    )
                ) {
                    Text("Crear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
