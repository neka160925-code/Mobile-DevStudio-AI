package com.example.ui.screens.workspace

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.StudioSettings
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberPitchBackground
import com.example.ui.theme.CyberPitchBorder
import com.example.ui.theme.CyberPitchSurface
import com.example.ui.theme.NeonGreen
import com.example.ui.viewmodel.PublishUiState
import java.net.URLEncoder

@Composable
fun WebPublishTab(
    publishState: PublishUiState,
    settings: StudioSettings,
    fileCount: Int,
    onRepoNameChange: (String) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onPublishClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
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
                        color = CyberCyan.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Public,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.padding(10.dp).size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.publish_web_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Crea o actualiza el repositorio con detección automática de SHA ($fileCount archivos) y activa Pages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                                text = "Falta configurar tu GITHUB_TOKEN en Ajustes.",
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
                } else {
                    Text(
                        text = if (settings.githubUsername.isNotBlank()) {
                            "Cuenta conectada: @${settings.githubUsername}"
                        } else {
                            "Token de GitHub configurado (se detectará el usuario al publicar)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonGreen
                    )
                }

                OutlinedTextField(
                    value = publishState.repoNameInput,
                    onValueChange = onRepoNameChange,
                    label = { Text(stringResource(R.string.publish_web_repo_label)) },
                    placeholder = { Text("mi-sitio-web") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_repo_name_input")
                )

                OutlinedTextField(
                    value = publishState.commitMessageInput,
                    onValueChange = onCommitMessageChange,
                    label = { Text(stringResource(R.string.github_commit_message_label)) },
                    placeholder = { Text(stringResource(R.string.github_commit_message_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_commit_message_input")
                )

                Button(
                    onClick = onPublishClick,
                    enabled = !publishState.isPublishing && settings.hasGithubToken,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = CyberPitchBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("publish_web_button")
                ) {
                    if (publishState.isPublishing) {
                        CircularProgressIndicator(
                            color = CyberPitchBackground,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(publishState.progressMessage.ifBlank { "Publicando…" })
                    } else {
                        Icon(Icons.Default.RocketLaunch, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("🚀 ${stringResource(R.string.publish_web_button)}")
                    }
                }

                publishState.errorMessage?.let { error ->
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
                            Text(error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (publishState.livePagesUrl.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = CyberPitchSurface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonGreen)
                        Text(
                            text = "URL Pública Lista",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonGreen
                        )
                    }

                    Surface(
                        color = CyberPitchBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberPitchBorder)
                    ) {
                        Text(
                            text = publishState.livePagesUrl,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }

                    Text(
                        text = "Nota: GitHub Pages puede tardar 30-90 segundos en propagar el primer despliegue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(publishState.livePagesUrl))
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = CyberPitchBackground
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_live_web_button")
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir Web")
                        }

                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(publishState.livePagesUrl))
                            },
                            border = BorderStroke(1.dp, CyberPitchBorder),
                            modifier = Modifier.testTag("copy_live_web_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copiar")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val encoded = URLEncoder.encode(
                                "¡Mira la página web que creé con Mobile DevStudio AI! ${publishState.livePagesUrl}",
                                "UTF-8"
                            )
                            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded"))
                            runCatching { context.startActivity(waIntent) }.onFailure {
                                val fallback = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, publishState.livePagesUrl)
                                }
                                context.startActivity(Intent.createChooser(fallback, "Compartir sitio web"))
                            }
                        },
                        border = BorderStroke(1.dp, NeonGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_whatsapp_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = NeonGreen)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.publish_web_share_whatsapp), color = NeonGreen)
                    }
                }
            }
        }
    }
}
