package com.example.ui.screens.workspace

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectFileEntity
import com.example.data.local.StudioSettings
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberPitchBackground
import com.example.ui.theme.CyberPitchBorder
import com.example.ui.theme.CyberPitchSurface
import com.example.ui.theme.NeonGreen
import com.example.ui.viewmodel.AndroidBuildUiState
import com.example.ui.viewmodel.BuildStage

@Composable
fun AndroidBuildTab(
    buildState: AndroidBuildUiState,
    settings: StudioSettings,
    files: List<ProjectFileEntity>,
    onRepoNameChange: (String) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onTriggerBuild: () -> Unit,
    onRefreshStatus: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val hasWorkflowFile = files.any { it.path.equals(".github/workflows/build-apk.yml", ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cloud Build Control Card
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f)),
            colors = CardDefaults.cardColors(containerColor = CyberPitchSurface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = NeonGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Build,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.padding(10.dp).size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.build_apk_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "JDK 17 · setup-gradle@v4 · assembleDebug · GitHub Releases",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan
                        )
                    }
                }

                // Readiness Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (hasWorkflowFile) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (hasWorkflowFile) "✓ build-apk.yml listo" else "✗ Falta build-apk.yml",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasWorkflowFile) NeonGreen else CyberError,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = if (settings.hasKeystore) MaterialTheme.colorScheme.secondaryContainer else CyberPitchBackground,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (settings.hasKeystore) CyberCyan.copy(alpha = 0.5f) else CyberPitchBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Key,
                                contentDescription = null,
                                tint = if (settings.hasKeystore) CyberCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (settings.hasKeystore) "KEYSTORE_BASE64 activo" else "Sin Keystore (Debug)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settings.hasKeystore) CyberCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!settings.hasGithubToken) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Configura tu GITHUB_TOKEN en Ajustes para compilar en GitHub Actions.",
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

                OutlinedTextField(
                    value = buildState.repoNameInput,
                    onValueChange = onRepoNameChange,
                    label = { Text("Repositorio Android en GitHub") },
                    placeholder = { Text("mi-app-android") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("build_repo_name_input")
                )

                OutlinedTextField(
                    value = buildState.commitMessageInput,
                    onValueChange = onCommitMessageChange,
                    label = { Text(stringResource(R.string.github_commit_message_label)) },
                    placeholder = { Text(stringResource(R.string.github_commit_message_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("build_commit_message_input")
                )

                Button(
                    onClick = onTriggerBuild,
                    enabled = buildState.stage != BuildStage.UPLOADING && settings.hasGithubToken,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = CyberPitchBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("trigger_android_build_button")
                ) {
                    if (buildState.stage == BuildStage.UPLOADING) {
                        CircularProgressIndicator(
                            color = CyberPitchBackground,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Subiendo proyecto (${files.size} archivos)…")
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.build_apk_button))
                    }
                }
            }
        }

        // Real-Time Pipeline Status Card (En cola -> Compilando -> Listo)
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CyberPitchBorder),
            colors = CardDefaults.cardColors(containerColor = CyberPitchSurface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estado del Workflow",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(
                        onClick = onRefreshStatus,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("refresh_build_status_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Actualizar", color = CyberCyan)
                    }
                }

                // 3-Step Visual Pipeline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PipelineStageBadge(
                        label = "En cola",
                        active = buildState.stage == BuildStage.QUEUED,
                        completed = buildState.stage == BuildStage.IN_PROGRESS || buildState.stage == BuildStage.SUCCESS
                    )
                    Text("➔", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PipelineStageBadge(
                        label = "Compilando",
                        active = buildState.stage == BuildStage.IN_PROGRESS,
                        completed = buildState.stage == BuildStage.SUCCESS
                    )
                    Text("➔", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PipelineStageBadge(
                        label = "Listo ✅",
                        active = buildState.stage == BuildStage.SUCCESS,
                        completed = buildState.stage == BuildStage.SUCCESS
                    )
                }

                if (buildState.progressMessage.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (buildState.isPolling || buildState.stage == BuildStage.UPLOADING) {
                            CircularProgressIndicator(
                                color = CyberCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = buildState.progressMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (buildState.keystoreInjected) {
                    Text(
                        text = "✓ Secreto KEYSTORE_BASE64 cifrado con Libsodium e inyectado en el repositorio.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                }

                buildState.errorMessage?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberError.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CyberError)
                            Text(err, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Download / Release Actions (Play Creator Program compliant: opens GitHub Release in Browser)
                val downloadTargetUrl = buildState.release?.apkDownloadUrl
                    ?: buildState.release?.htmlUrl
                    ?: if (buildState.owner.isNotBlank() && buildState.repoName.isNotBlank()) {
                        "https://github.com/${buildState.owner}/${buildState.repoName}/releases"
                    } else ""

                if (buildState.stage == BuildStage.SUCCESS && downloadTargetUrl.isNotBlank()) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadTargetUrl)))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = CyberPitchBackground
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_apk_release_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.build_apk_open_release))
                    }
                }

                if (buildState.actionsUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(buildState.actionsUrl)))
                                }
                            },
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_actions_logs_button")
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub Actions", color = CyberCyan)
                        }

                        if (downloadTargetUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Descarga el APK desde GitHub Releases: $downloadTargetUrl")
                                    }
                                    context.startActivity(Intent.createChooser(share, "Compartir Release"))
                                },
                                border = BorderStroke(1.dp, CyberPitchBorder)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Compartir")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineStageBadge(
    label: String,
    active: Boolean,
    completed: Boolean
) {
    val bg = when {
        completed -> MaterialTheme.colorScheme.primaryContainer
        active -> MaterialTheme.colorScheme.secondaryContainer
        else -> CyberPitchBackground
    }
    val border = when {
        completed -> NeonGreen
        active -> CyberCyan
        else -> CyberPitchBorder
    }
    val textColor = when {
        completed -> NeonGreen
        active -> CyberCyan
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (completed) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(14.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (active) CyberCyan else CyberPitchBorder)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor
            )
        }
    }
}
