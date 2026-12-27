package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.local.StudioSettings
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberPitchBackground
import com.example.ui.theme.CyberPitchBorder
import com.example.ui.theme.CyberPitchSurface
import com.example.ui.theme.NeonGreen
import com.example.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var showGeminiKey by remember { mutableStateOf(false) }
    var showGithubToken by remember { mutableStateOf(false) }

    LaunchedEffect(state.savedToastMessage) {
        val msg = state.savedToastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSavedToast()
        }
    }

    Scaffold(
        containerColor = CyberPitchBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberPitchSurface),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.settings_title)) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Gemini API Configuration
                SettingsSectionCard(
                    title = stringResource(R.string.settings_gemini_section),
                    icon = Icons.Default.AutoAwesome,
                    accentColor = CyberCyan
                ) {
                    OutlinedTextField(
                        value = state.geminiApiKeyInput,
                        onValueChange = viewModel::onGeminiKeyChange,
                        label = { Text(stringResource(R.string.settings_gemini_key_label)) },
                        placeholder = { Text(stringResource(R.string.settings_gemini_key_hint)) },
                        singleLine = true,
                        visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                Icon(
                                    imageVector = if (showGeminiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Mostrar u ocultar clave"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_gemini_key_input")
                    )

                    Text(
                        text = stringResource(R.string.settings_gemini_model_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioSettings.SUPPORTED_MODELS.forEach { model ->
                            FilterChip(
                                selected = state.selectedModel == model,
                                onClick = { viewModel.onModelSelect(model) },
                                label = { Text(model, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = CyberCyan
                                ),
                                modifier = Modifier.testTag("model_chip_$model")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::saveGeminiSettings,
                            border = BorderStroke(1.dp, CyberPitchBorder),
                            modifier = Modifier.testTag("save_gemini_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Guardar")
                        }

                        Button(
                            onClick = viewModel::testGeminiApi,
                            enabled = !state.isTestingGemini,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = CyberPitchBackground
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_gemini_button")
                        ) {
                            if (state.isTestingGemini) {
                                CircularProgressIndicator(
                                    color = CyberPitchBackground,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Probando…")
                            } else {
                                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("🧪 ${stringResource(R.string.settings_gemini_test_button)}")
                            }
                        }
                    }

                    state.geminiStatusMessage?.let { msg ->
                        StatusFeedbackBanner(
                            message = msg,
                            isSuccess = state.geminiStatusSuccess == true
                        )
                    }
                }

                // 2. Permanent Style Rules (System Prompt)
                SettingsSectionCard(
                    title = stringResource(R.string.settings_system_prompt_section),
                    icon = Icons.Default.Psychology,
                    accentColor = CyberCyan
                ) {
                    Text(
                        text = stringResource(R.string.settings_system_prompt_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = state.systemPromptRulesInput,
                        onValueChange = viewModel::onSystemPromptRulesChange,
                        label = { Text(stringResource(R.string.settings_system_prompt_label)) },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_system_prompt_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::resetSystemPromptRules,
                            border = BorderStroke(1.dp, CyberPitchBorder),
                            modifier = Modifier.testTag("reset_system_prompt_button")
                        ) {
                            Icon(
                                Icons.Default.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_system_prompt_reset))
                        }

                        Button(
                            onClick = viewModel::saveSystemPromptRules,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = CyberPitchBackground
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_system_prompt_button")
                        ) {
                            Icon(
                                Icons.Default.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_system_prompt_save))
                        }
                    }
                }

                // 3. GitHub Token & Account Verification
                SettingsSectionCard(
                    title = stringResource(R.string.settings_github_section),
                    icon = Icons.Default.CloudSync,
                    accentColor = NeonGreen
                ) {
                    if (state.githubUsername.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Usuario detectado: @${state.githubUsername}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonGreen
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.githubTokenInput,
                        onValueChange = viewModel::onGithubTokenChange,
                        label = { Text(stringResource(R.string.settings_github_token_label)) },
                        placeholder = { Text(stringResource(R.string.settings_github_token_hint)) },
                        singleLine = true,
                        visualTransformation = if (showGithubToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showGithubToken = !showGithubToken }) {
                                Icon(
                                    imageVector = if (showGithubToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Mostrar u ocultar token"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_github_token_input")
                    )

                    Button(
                        onClick = viewModel::verifyGithubAccount,
                        enabled = !state.isVerifyingGithub,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = CyberPitchBackground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verify_github_button")
                    ) {
                        if (state.isVerifyingGithub) {
                            CircularProgressIndicator(
                                color = CyberPitchBackground,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Verificando con GET /user…")
                        } else {
                            Text("🔌 ${stringResource(R.string.settings_github_verify_button)}")
                        }
                    }

                    state.githubStatusMessage?.let { msg ->
                        StatusFeedbackBanner(
                            message = msg,
                            isSuccess = state.githubStatusSuccess == true
                        )
                    }
                }

                // 3. Optional Master Keystore Base64
                SettingsSectionCard(
                    title = stringResource(R.string.settings_keystore_section),
                    icon = Icons.Default.Key,
                    accentColor = CyberCyan
                ) {
                    Text(
                        text = stringResource(R.string.settings_keystore_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = state.keystoreBase64Input,
                        onValueChange = viewModel::onKeystoreChange,
                        label = { Text(stringResource(R.string.settings_keystore_label)) },
                        placeholder = { Text("Pega aquí tu keystore codificado en Base64…") },
                        textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_keystore_input")
                    )

                    OutlinedButton(
                        onClick = viewModel::saveKeystore,
                        border = BorderStroke(1.dp, CyberCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_keystore_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Guardar KEYSTORE_BASE64", color = CyberCyan)
                    }
                }

                // 4. App Updater (neka160925-code/Mobile-DevStudio-AI)
                SettingsSectionCard(
                    title = stringResource(R.string.settings_updater_section),
                    icon = Icons.Default.SystemUpdate,
                    accentColor = NeonGreen
                ) {
                    Text(
                        text = "Versión instalada: v${BuildConfig.VERSION_NAME} (com.neka.devstudioai)",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonGreen
                    )
                    Text(
                        text = stringResource(R.string.settings_updater_repo_info),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = viewModel::checkAppUpdates,
                        enabled = !state.isCheckingUpdate,
                        border = BorderStroke(1.dp, NeonGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("check_updates_button")
                    ) {
                        if (state.isCheckingUpdate) {
                            CircularProgressIndicator(
                                color = NeonGreen,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Consultando GitHub Releases…", color = NeonGreen)
                        } else {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_updater_check_button), color = NeonGreen)
                        }
                    }

                    state.updateStatusMessage?.let { msg ->
                        StatusFeedbackBanner(
                            message = msg,
                            isSuccess = !msg.startsWith("Error") && !msg.startsWith("No se pudo")
                        )
                    }

                    state.latestAppRelease?.let { release ->
                        val targetUrl = release.apkDownloadUrl ?: release.htmlUrl
                        if (release.body.isNotBlank()) {
                            Text(
                                text = release.body.take(220),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonGreen,
                                contentColor = CyberPitchBackground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_app_update_release_button")
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_updater_open_release))
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CyberPitchBorder),
        colors = CardDefaults.cardColors(containerColor = CyberPitchSurface),
        modifier = Modifier.fillMaxWidth()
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
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            content()
        }
    }
}

@Composable
private fun StatusFeedbackBanner(
    message: String,
    isSuccess: Boolean
) {
    Surface(
        color = if (isSuccess) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (isSuccess) NeonGreen.copy(alpha = 0.5f) else CyberError.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (isSuccess) NeonGreen else CyberError,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
