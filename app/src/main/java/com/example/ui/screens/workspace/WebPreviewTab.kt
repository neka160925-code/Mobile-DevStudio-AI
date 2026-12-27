package com.example.ui.screens.workspace

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectType
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberPitchBackground
import com.example.ui.theme.CyberPitchBorder
import com.example.ui.theme.CyberPitchSurface
import com.example.ui.theme.CyberPitchSurfaceLow
import com.example.ui.theme.NeonGreen
import com.example.ui.viewmodel.ConsoleLogEntry
import com.example.util.WebBundleComposer

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPreviewTab(
    files: List<ProjectFileEntity>,
    projectType: ProjectType,
    projectName: String,
    packageName: String,
    isDesktopMode: Boolean,
    isAiThinking: Boolean,
    reloadNonce: Int,
    consoleLogs: List<ConsoleLogEntry>,
    onToggleDesktop: (Boolean) -> Unit,
    onReload: () -> Unit,
    onConsoleLog: (level: String, message: String, line: Int) -> Unit,
    onClearConsole: () -> Unit,
    onGenerateAndroidSimulator: () -> Unit
) {
    var consoleExpanded by remember { mutableStateOf(false) }
    val errorCount = remember(consoleLogs) { consoleLogs.count { it.level == "ERROR" } }
    val isAndroid = projectType == ProjectType.ANDROID
    val hasSimulator = remember(files) { WebBundleComposer.hasAndroidSimulator(files) }

    val bundledHtml = remember(files, isDesktopMode, reloadNonce, projectType, projectName, packageName) {
        WebBundleComposer.buildPreviewHtml(
            files = files,
            desktopMode = isDesktopMode,
            projectType = projectType,
            projectName = projectName,
            packageName = packageName
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Preview Toolbar: Mobile Phone Frame vs Fullscreen/Desktop + Reload + Bug Console
        Surface(
            color = CyberPitchSurfaceLow,
            border = BorderStroke(1.dp, CyberPitchBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !isDesktopMode,
                        onClick = { onToggleDesktop(false) },
                        leadingIcon = {
                            Icon(Icons.Default.Smartphone, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Celular") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = CyberCyan,
                            selectedLeadingIconColor = CyberCyan
                        ),
                        modifier = Modifier.testTag("preview_mobile_chip")
                    )
                    FilterChip(
                        selected = isDesktopMode,
                        onClick = { onToggleDesktop(true) },
                        leadingIcon = {
                            Icon(Icons.Default.Computer, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(if (isAndroid) "Completa" else "Escritorio") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = NeonGreen,
                            selectedLeadingIconColor = NeonGreen
                        ),
                        modifier = Modifier.testTag("preview_desktop_chip")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onReload,
                        modifier = Modifier.testTag("preview_reload_button")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.preview_reload),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        onClick = { consoleExpanded = !consoleExpanded },
                        color = if (errorCount > 0) MaterialTheme.colorScheme.errorContainer else CyberPitchSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (errorCount > 0) CyberError else CyberPitchBorder
                        ),
                        modifier = Modifier.testTag("preview_console_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.BugReport,
                                contentDescription = "Consola de errores",
                                tint = if (errorCount > 0) CyberError else CyberCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${consoleLogs.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (errorCount > 0) CyberError else MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                if (consoleExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Android Simulator Status Strip (with 1-tap AI generator if missing)
        if (isAndroid) {
            Surface(
                color = CyberPitchSurface,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Android,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (hasSimulator) {
                                "Simulador en vivo · preview/mockup.html"
                            } else {
                                "Sin preview/mockup.html todavía"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasSimulator) NeonGreen else CyberAmber
                        )
                    }

                    if (!hasSimulator) {
                        Button(
                            onClick = onGenerateAndroidSimulator,
                            enabled = !isAiThinking,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonGreen,
                                contentColor = CyberPitchBackground
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("generate_android_simulator_button")
                        ) {
                            if (isAiThinking) {
                                CircularProgressIndicator(
                                    color = CyberPitchBackground,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Generar con IA", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Live WebView Canvas (Wrapped in Realistic Phone Device Frame in Mobile Mode)
        val renderKey = remember(bundledHtml, isDesktopMode, reloadNonce) {
            "${bundledHtml.hashCode()}_${isDesktopMode}_$reloadNonce"
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    if (!isDesktopMode) {
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF102130),
                                CyberPitchBackground
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(CyberPitchBackground, CyberPitchBackground))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!isDesktopMode) {
                // Realistic Smartphone Device Frame
                SmartphoneDeviceFrame(
                    accentColor = if (isAndroid) NeonGreen else CyberCyan,
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .widthIn(max = 368.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                ) {
                    PreviewWebView(
                        bundledHtml = bundledHtml,
                        renderKey = renderKey,
                        isDesktopMode = false,
                        onConsoleLog = onConsoleLog
                    )
                }
            } else {
                // Fullscreen / Desktop Canvas
                PreviewWebView(
                    bundledHtml = bundledHtml,
                    renderKey = renderKey,
                    isDesktopMode = !isAndroid,
                    onConsoleLog = onConsoleLog
                )
            }
        }

        // Collapsible JS Console Drawer
        AnimatedVisibility(visible = consoleExpanded) {
            Surface(
                color = CyberPitchSurfaceLow,
                border = BorderStroke(1.dp, CyberPitchBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🐛 Consola (${consoleLogs.size} eventos · $errorCount errores)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (errorCount > 0) CyberError else CyberCyan
                        )
                        IconButton(
                            onClick = onClearConsole,
                            modifier = Modifier.testTag("clear_console_button")
                        ) {
                            Icon(
                                Icons.Default.CleaningServices,
                                contentDescription = stringResource(R.string.preview_clear_console),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (consoleLogs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.preview_console_empty),
                                style = CodeTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(consoleLogs) { entry ->
                                val color = when (entry.level) {
                                    "ERROR" -> CyberError
                                    "WARN" -> CyberAmber
                                    else -> NeonGreen
                                }
                                Text(
                                    text = "[${entry.level} L${entry.lineNumber}] ${entry.message}",
                                    style = CodeTextStyle,
                                    color = color
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartphoneDeviceFrame(
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(34.dp),
        color = Color(0xFF0D141C),
        border = BorderStroke(2.dp, accentColor.copy(alpha = 0.45f)),
        shadowElevation = 12.dp,
        modifier = modifier.testTag("device_phone_frame")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(CyberPitchBackground)
        ) {
            // Realistic Top Device Status Bar with Camera Punch-Hole
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF090E13))
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "9:41",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Camera punch-hole pill
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A2532))
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.SignalCellularAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(12.dp)
                    )
                    Icon(
                        Icons.Default.Wifi,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(12.dp)
                    )
                    Icon(
                        Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            // Screen Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                content()
            }

            // Bottom Gesture Indicator Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF090E13))
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(CyberPitchBorder)
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PreviewWebView(
    bundledHtml: String,
    renderKey: String,
    isDesktopMode: Boolean,
    onConsoleLog: (level: String, message: String, line: Int) -> Unit
) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                settings.allowFileAccess = false
                settings.builtInZoomControls = true
                settings.displayZoomControls = false

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val uri = request?.url ?: return false
                        val scheme = uri.scheme?.lowercase() ?: return false
                        if (scheme == "https" && uri.host == "localhost") {
                            return false
                        }
                        if (scheme == "https" || scheme == "http" || scheme == "mailto" || scheme == "tel") {
                            runCatching {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri.toString())))
                            }
                            return true
                        }
                        return true
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        if (consoleMessage != null) {
                            val level = when (consoleMessage.messageLevel()) {
                                ConsoleMessage.MessageLevel.ERROR -> "ERROR"
                                ConsoleMessage.MessageLevel.WARNING -> "WARN"
                                else -> "LOG"
                            }
                            onConsoleLog(
                                level,
                                consoleMessage.message() ?: "",
                                consoleMessage.lineNumber()
                            )
                        }
                        return true
                    }
                }
            }
        },
        update = { webView ->
            if (webView.tag != renderKey) {
                webView.tag = renderKey
                webView.settings.useWideViewPort = isDesktopMode
                webView.settings.loadWithOverviewMode = isDesktopMode
                webView.settings.userAgentString = if (isDesktopMode) {
                    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                } else {
                    WebSettings.getDefaultUserAgent(webView.context)
                }
                webView.loadDataWithBaseURL(
                    "https://localhost/",
                    bundledHtml,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        }
    )
}
