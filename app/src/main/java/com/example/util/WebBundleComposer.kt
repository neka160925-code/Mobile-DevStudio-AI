package com.example.util

import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectType

/**
 * Combines a multi-file Web project (index.html + local CSS/JS) OR an Android interactive
 * simulator (preview/mockup.html) into a self-contained HTML payload for instant live
 * WebView preview, with runtime error forwarding and mobile/desktop viewport control.
 */
object WebBundleComposer {

    const val ANDROID_MOCKUP_PATH = "preview/mockup.html"

    fun hasAndroidSimulator(files: List<ProjectFileEntity>): Boolean {
        return files.any {
            it.path.trimStart('/').equals(ANDROID_MOCKUP_PATH, ignoreCase = true) ||
                it.path.endsWith("/mockup.html", ignoreCase = true)
        }
    }

    fun buildPreviewHtml(
        files: List<ProjectFileEntity>,
        desktopMode: Boolean,
        projectType: ProjectType = ProjectType.WEB,
        projectName: String = "Proyecto",
        packageName: String = ""
    ): String {
        val fileMap = files.associateBy { it.path.trimStart('/').lowercase() }

        val rawHtml = when (projectType) {
            ProjectType.ANDROID -> {
                fileMap[ANDROID_MOCKUP_PATH]?.content
                    ?: files.firstOrNull { it.path.endsWith("/mockup.html", ignoreCase = true) }?.content
                    ?: buildMissingAndroidSimulatorHtml(projectName, packageName, files)
            }
            ProjectType.WEB -> {
                fileMap["index.html"]?.content
                    ?: files.firstOrNull { it.path.endsWith(".html", ignoreCase = true) }?.content
                    ?: """
                        <!DOCTYPE html>
                        <html lang="es">
                        <body style="background:#0A0F14;color:#ECF3F9;font-family:sans-serif;padding:24px;">
                          <h2>Sin archivo index.html</h2>
                          <p>Crea un archivo index.html o pídele al Asistente IA que genere la página.</p>
                        </body>
                        </html>
                    """.trimIndent()
            }
        }

        var html = rawHtml

        // Inline local <link rel="stylesheet" href="..."/>
        val cssLinkRegex = Regex(
            pattern = """<link\s+[^>]*href=["']([^"']+\.css)["'][^>]*/?>""",
            option = RegexOption.IGNORE_CASE
        )
        html = cssLinkRegex.replace(html) { match ->
            val href = match.groupValues[1].trimStart('/', '.').trimStart('/').lowercase()
            val cssFile = fileMap[href] ?: fileMap["preview/$href"]
            if (cssFile != null) {
                "<style>\n${cssFile.content}\n</style>"
            } else {
                match.value
            }
        }

        // Inline local <script src="..."></script>
        val scriptSrcRegex = Regex(
            pattern = """<script\s+[^>]*src=["']([^"']+\.js)["'][^>]*>\s*</script>""",
            option = RegexOption.IGNORE_CASE
        )
        html = scriptSrcRegex.replace(html) { match ->
            val src = match.groupValues[1].trimStart('/', '.').trimStart('/').lowercase()
            val jsFile = fileMap[src] ?: fileMap["preview/$src"]
            if (jsFile != null) {
                "<script>\n${jsFile.content}\n</script>"
            } else {
                match.value
            }
        }

        // Inject lightweight error capture bridge so uncaught errors always appear in Console
        val errorBridge = """
            <script>
            window.addEventListener('error', function(e) {
              console.error('Error JS: ' + (e.message || 'desconocido') + ' (L' + (e.lineno || 0) + ')');
            });
            window.addEventListener('unhandledrejection', function(e) {
              console.error('Promesa rechazada: ' + (e.reason && e.reason.message ? e.reason.message : String(e.reason)));
            });
            </script>
        """.trimIndent()

        html = if (html.contains("<head>", ignoreCase = true)) {
            html.replaceFirst(Regex("<head>", RegexOption.IGNORE_CASE), "<head>\n$errorBridge")
        } else {
            "$errorBridge\n$html"
        }

        // Adjust viewport meta tag when desktop mode is requested for Web projects
        if (desktopMode && projectType == ProjectType.WEB) {
            val viewportRegex = Regex(
                pattern = """<meta\s+name=["']viewport["'][^>]*>""",
                option = RegexOption.IGNORE_CASE
            )
            val desktopViewport = """<meta name="viewport" content="width=1280, initial-scale=0.35" />"""
            html = if (viewportRegex.containsMatchIn(html)) {
                viewportRegex.replace(html, desktopViewport)
            } else if (html.contains("<head>", ignoreCase = true)) {
                html.replaceFirst(Regex("<head>", RegexOption.IGNORE_CASE), "<head>\n$desktopViewport")
            } else {
                "$desktopViewport\n$html"
            }
        }

        return html
    }

    private fun buildMissingAndroidSimulatorHtml(
        projectName: String,
        packageName: String,
        files: List<ProjectFileEntity>
    ): String {
        val ktCount = files.count { it.path.endsWith(".kt", ignoreCase = true) }
        val escapedName = projectName.replace("<", "&lt;").replace(">", "&gt;")
        val escapedPkg = packageName.ifBlank { "com.neka.app" }.replace("<", "&lt;").replace(">", "&gt;")
        return """
            <!DOCTYPE html>
            <html lang="es">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <style>
                body {
                  margin: 0;
                  min-height: 100vh;
                  background: #0A0F14;
                  color: #ECF3F9;
                  font-family: system-ui, -apple-system, sans-serif;
                  display: flex;
                  align-items: center;
                  justify-content: center;
                  padding: 20px;
                }
                .box {
                  background: #131B24;
                  border: 1px solid #243447;
                  border-radius: 18px;
                  padding: 22px;
                  text-align: center;
                  max-width: 340px;
                }
                .pill {
                  display: inline-block;
                  padding: 4px 10px;
                  border-radius: 999px;
                  background: rgba(0, 176, 255, 0.14);
                  color: #00B0FF;
                  font-size: 11px;
                  font-weight: 700;
                  margin-bottom: 12px;
                }
                h2 { margin: 0 0 8px; font-size: 18px; }
                p { margin: 0 0 12px; font-size: 13px; color: #93A8BE; line-height: 1.5; }
                code { color: #00E676; font-size: 12px; }
              </style>
            </head>
            <body>
              <div class="box">
                <span class="pill">Simulador Android</span>
                <h2>$escapedName</h2>
                <p>Este proyecto tiene <strong>$ktCount archivo(s) Kotlin</strong> (<code>$escapedPkg</code>), pero aún no incluye <code>preview/mockup.html</code>.</p>
                <p>Pulsa el botón <strong>"Generar simulador con IA"</strong> arriba o pide un cambio en el Asistente IA para visualizar tu app en vivo aquí.</p>
              </div>
            </body>
            </html>
        """.trimIndent()
    }
}
