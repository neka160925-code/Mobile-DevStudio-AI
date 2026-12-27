package com.example.data.remote

import com.example.data.local.ChatMessageEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectType
import com.example.data.local.StudioSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiFileChange(
    val path: String,
    val content: String
)

data class GeminiEditResponse(
    val summary: String,
    val files: List<AiFileChange>
)

data class GeminiTestResult(
    val model: String,
    val latencyMs: Long,
    val replyPreview: String
)

class GeminiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testApiKey(
        rawApiKey: String,
        rawModel: String,
        permanentStyleRules: String = StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES
    ): Result<GeminiTestResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val apiKey = rawApiKey.trim()
                val model = rawModel.trim()
                require(apiKey.isNotEmpty()) { "Ingresa tu GEMINI_API_KEY primero." }
                require(model.isNotEmpty()) { "Selecciona un modelo Gemini válido." }

                val startMs = System.currentTimeMillis()
                val payload = JSONObject().apply {
                    val activeRules = permanentStyleRules.trim()
                    if (activeRules.isNotEmpty()) {
                        put(
                            "systemInstruction",
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", activeRules))
                            )
                        )
                    }
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().apply {
                                put("role", "user")
                                put(
                                    "parts",
                                    JSONArray().put(
                                        JSONObject().put(
                                            "text",
                                            "Responde únicamente en español con: Conexión verificada con Mobile DevStudio AI."
                                        )
                                    )
                                )
                            }
                        )
                    )
                    put(
                        "generationConfig",
                        JSONObject().apply {
                            put("maxOutputTokens", 64)
                            put("temperature", 0.1)
                        }
                    )
                }

                val text = executeGenerateContent(apiKey, model, payload)
                val latency = System.currentTimeMillis() - startMs
                GeminiTestResult(
                    model = model,
                    latencyMs = latency,
                    replyPreview = text.trim().take(140)
                )
            }
        }

    suspend fun iterateProject(
        rawApiKey: String,
        rawModel: String,
        project: ProjectEntity,
        currentFiles: List<ProjectFileEntity>,
        recentMessages: List<ChatMessageEntity>,
        userPrompt: String,
        permanentStyleRules: String = StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES
    ): Result<GeminiEditResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = rawApiKey.trim()
            val model = rawModel.trim()
            require(apiKey.isNotEmpty()) { "Configura tu GEMINI_API_KEY en Ajustes antes de continuar." }

            val systemPrompt = buildSystemPrompt(project, permanentStyleRules)
            val contextBlock = buildProjectTreePrompt(project, currentFiles, recentMessages, userPrompt)

            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemPrompt))
                    )
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", contextBlock))
                            )
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.35)
                        put("maxOutputTokens", 8192)
                        put("responseMimeType", "application/json")
                    }
                )
            }

            val rawResponse = executeGenerateContent(apiKey, model, payload)
            parseStructuredResponse(rawResponse)
        }
    }

    private fun executeGenerateContent(apiKey: String, model: String, payload: JSONObject): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiError = runCatching {
                    JSONObject(bodyString).optJSONObject("error")?.optString("message")
                }.getOrNull()
                val friendly = when (response.code) {
                    400 -> "Solicitud inválida o clave incorrecta (${apiError ?: "HTTP 400"})."
                    401, 403 -> "Clave GEMINI_API_KEY rechazada o sin permisos (${apiError ?: "HTTP ${response.code}"})."
                    404 -> "El modelo '$model' no está disponible en tu cuenta (${apiError ?: "HTTP 404"})."
                    429 -> "Límite de cuota alcanzado en Gemini API. Intenta de nuevo en unos segundos."
                    else -> "Error de Gemini API (HTTP ${response.code}): ${apiError ?: bodyString.take(180)}"
                }
                throw IllegalStateException(friendly)
            }

            val root = JSONObject(bodyString)
            val candidates = root.optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini no devolvió candidatos de respuesta.")
            if (candidates.length() == 0) {
                throw IllegalStateException("La respuesta de Gemini llegó vacía.")
            }
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw IllegalStateException("Formato inesperado en la respuesta de Gemini.")

            val builder = StringBuilder()
            for (i in 0 until parts.length()) {
                val partText = parts.getJSONObject(i).optString("text", "")
                builder.append(partText)
            }
            val result = builder.toString()
            if (result.isBlank()) {
                throw IllegalStateException("Gemini devolvió contenido vacío.")
            }
            return result
        }
    }

    internal fun buildSystemPrompt(
        project: ProjectEntity,
        permanentStyleRules: String = StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES
    ): String {
        val permanentBlock = permanentStyleRules.trim()
            .ifBlank { StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES }
        val projectNotesBlock = project.aiMemoryNotes.trim()

        val domainRules = when (project.projectType) {
            ProjectType.WEB -> """
                CONTEXTO TÉCNICO WEB (HTML5, CSS3, JavaScript moderno):
                - Mantén `index.html` como punto de entrada principal y conserva estilos/lógica limpios.
                - Asegúrate de que la interfaz sea responsiva (móvil y escritorio), sin errores de consola y completamente en español.
                - Incluye únicamente archivos modificados o nuevos, pero entrega el contenido COMPLETO de cada archivo modificado (nunca fragmentos incompletos ni `// ...`).
            """.trimIndent()
            ProjectType.ANDROID -> """
                CONTEXTO TÉCNICO ANDROID (Kotlin + Jetpack Compose + Material 3 + Room):
                - Mantén compilable el proyecto con JDK 17 y Gradle en GitHub Actions (.github/workflows/build-apk.yml).
                - Respeta el paquete del proyecto: `${project.packageName.ifBlank { "com.neka.devapp" }}`.
                - Mantén toda la interfaz y textos de la app generada en español.
                - SIMULADOR INTERACTIVO EN VIVO (OBLIGATORIO): Cada vez que crees o modifiques pantallas, colores, pestañas o flujos en Kotlin/Compose, DEBES generar o actualizar también el archivo `preview/mockup.html` usando HTML5 + Tailwind CSS (CDN https://cdn.tailwindcss.com) + JavaScript interactivo (con estilos fallback CSS en línea por si se abre sin red) que simule fielmente las pantallas reales, paleta Material 3, barra superior, pestañas inferiores, botones tocables, formularios y diálogos de la app Android para probarla en segundos dentro del simulador de teléfono.
                - Incluye únicamente archivos modificados o nuevos, entregando el contenido COMPLETO de cada archivo modificado.
            """.trimIndent()
        }

        val sb = StringBuilder()
        sb.appendLine("=== REGLAS PERMANENTES DE ESTILO Y DESARROLLO (PRIORIDAD MÁXIMA) ===")
        sb.appendLine(permanentBlock)
        sb.appendLine()

        if (projectNotesBlock.isNotEmpty()) {
            sb.appendLine("=== APRENDIZAJE RÁPIDO / NOTAS ESPECÍFICAS DE ESTE PROYECTO (OBLIGATORIO RESPETAR) ===")
            sb.appendLine(projectNotesBlock)
            sb.appendLine()
        }

        sb.appendLine(domainRules)
        sb.appendLine()
        sb.appendLine(
            """
            REGLA CRÍTICA DE FORMATO DE SALIDA:
            Debes responder EXCLUSIVAMENTE con un objeto JSON válido (sin texto adicional fuera del JSON) con esta estructura exacta:
            {
              "summary": "Resumen claro y breve en español explicando exactamente qué cambiaste",
              "files": [
                {
                  "path": "ruta/relativa/del/archivo",
                  "content": "contenido completo del archivo"
                }
              ]
            }
            Si el usuario solo hace una pregunta sin pedir cambios de código, devuelve `"files": []` y responde detalladamente en `"summary"`.
            """.trimIndent()
        )
        return sb.toString().trim()
    }

    private fun buildProjectTreePrompt(
        project: ProjectEntity,
        files: List<ProjectFileEntity>,
        recentMessages: List<ChatMessageEntity>,
        userPrompt: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("PROYECTO: ${project.name} (${project.type})")
        if (project.packageName.isNotBlank()) {
            sb.appendLine("PAQUETE ANDROID: ${project.packageName}")
        }
        sb.appendLine("\n=== ÁRBOL DE ARCHIVOS ACTUALES (${files.size} archivos) ===")
        for (file in files) {
            sb.appendLine("--- FILE: ${file.path} ---")
            sb.appendLine(file.content)
            sb.appendLine("--- END FILE: ${file.path} ---\n")
        }

        if (recentMessages.isNotEmpty()) {
            sb.appendLine("=== HISTORIAL RECIENTE ===")
            recentMessages.reversed().takeLast(6).forEach { msg ->
                val prefix = if (msg.role == "user") "Usuario" else "Asistente"
                sb.appendLine("$prefix: ${msg.content.take(300)}")
            }
            sb.appendLine()
        }

        sb.appendLine("=== SOLICITUD ACTUAL DEL USUARIO ===")
        sb.appendLine(userPrompt)
        return sb.toString()
    }

    internal fun parseStructuredResponse(rawText: String): GeminiEditResponse {
        val cleaned = extractJsonObject(rawText)
        val obj = runCatching { JSONObject(cleaned) }.getOrElse {
            val repaired = repairTruncatedJson(cleaned)
            runCatching { JSONObject(repaired) }.getOrNull()
        }

        if (obj != null) {
            val summary = obj.optString("summary", "Cambios aplicados correctamente.").trim()
            val filesArray = obj.optJSONArray("files") ?: JSONArray()
            val parsedFiles = mutableListOf<AiFileChange>()

            for (i in 0 until filesArray.length()) {
                val item = filesArray.optJSONObject(i) ?: continue
                val rawPath = item.optString("path", "").trim().trimStart('/')
                if (rawPath.isBlank() || rawPath.contains("..")) continue
                val content = item.optString("content", "")
                parsedFiles.add(AiFileChange(path = rawPath, content = content))
            }

            return GeminiEditResponse(
                summary = summary.ifBlank { "Actualización completada." },
                files = parsedFiles
            )
        }

        // Last-resort salvage if response was severely cut mid-object
        return salvagePartialJsonResponse(cleaned)
    }

    private fun extractJsonObject(raw: String): String {
        var text = raw.trim()
        // Strip leading markdown fence such as ```json or ```
        val fencePrefix = Regex("""^```[a-zA-Z0-9_-]*\s*\n?""")
        text = text.replaceFirst(fencePrefix, "")
        val lastFence = text.lastIndexOf("```")
        if (lastFence != -1) {
            text = text.substring(0, lastFence)
        }
        text = text.trim()

        val start = text.indexOf('{')
        if (start != -1) {
            val end = text.lastIndexOf('}')
            return if (end > start) text.substring(start, end + 1) else text.substring(start)
        }
        return text
    }

    internal fun repairTruncatedJson(input: String): String {
        var text = input.trim()
        if (text.isEmpty()) return "{}"

        val stack = ArrayDeque<Char>()
        var inString = false
        var escaped = false

        for (ch in text) {
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> stack.addLast('}')
                    '[' -> stack.addLast(']')
                    '}', ']' -> if (stack.isNotEmpty() && stack.last() == ch) stack.removeLast()
                }
            }
        }

        val sb = StringBuilder(text)
        if (inString) {
            if (escaped && sb.isNotEmpty() && sb.last() == '\\') {
                sb.deleteCharAt(sb.length - 1)
            }
            sb.append('"')
        }

        // Trim trailing whitespace and dangling commas/colons before closing containers
        while (sb.isNotEmpty() && (sb.last().isWhitespace() || sb.last() == ',' || sb.last() == ':')) {
            if (sb.last() == ':') {
                sb.append(" \"\"")
                break
            }
            sb.deleteCharAt(sb.length - 1)
        }

        while (stack.isNotEmpty()) {
            sb.append(stack.removeLast())
        }
        return sb.toString()
    }

    private fun salvagePartialJsonResponse(raw: String): GeminiEditResponse {
        val summaryMatch = Regex(""""summary"\s*:\s*"((?:[^"\\]|\\.)*)"""").find(raw)
        val summary = summaryMatch?.groupValues?.getOrNull(1)
            ?.replace("\\n", "\n")
            ?.replace("\\\"", "\"")
            ?.ifBlank { null }
            ?: "Respuesta parcial recuperada automáticamente."

        val filePattern = Regex(
            """"path"\s*:\s*"((?:[^"\\]|\\.)+)"\s*,\s*"content"\s*:\s*"((?:[^"\\]|\\.)*)""""
        )
        val salvagedFiles = filePattern.findAll(raw).mapNotNull { m ->
            val path = m.groupValues[1].trim().trimStart('/')
            if (path.isBlank() || path.contains("..")) return@mapNotNull null
            val content = runCatching {
                JSONObject("""{"c":"${m.groupValues[2]}"}""").getString("c")
            }.getOrDefault(m.groupValues[2])
            AiFileChange(path = path, content = content)
        }.toList()

        if (salvagedFiles.isEmpty() && summaryMatch == null) {
            throw IllegalStateException("La respuesta de Gemini no pudo interpretarse como JSON válido. Intenta pedir un cambio más específico.")
        }

        return GeminiEditResponse(summary = summary, files = salvagedFiles)
    }
}
