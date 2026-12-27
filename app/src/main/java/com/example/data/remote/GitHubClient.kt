package com.example.data.remote

import android.util.Base64
import com.example.data.crypto.LibsodiumSealedBox
import com.example.data.templates.ProjectTemplates
import com.example.util.ProjectZipManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GitHubUser(
    val login: String,
    val name: String,
    val avatarUrl: String,
    val publicRepos: Int
)

data class GitHubRepo(
    val owner: String,
    val name: String,
    val htmlUrl: String,
    val defaultBranch: String
)

data class WorkflowRunStatus(
    val id: Long,
    val status: String,      // queued, in_progress, completed
    val conclusion: String?, // success, failure, cancelled, etc.
    val htmlUrl: String,
    val runNumber: Int,
    val updatedAt: String
)

data class GitHubRelease(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?
)

data class GitHubRepoSummary(
    val id: Long,
    val owner: String,
    val name: String,
    val fullName: String,
    val description: String,
    val defaultBranch: String,
    val isPrivate: Boolean,
    val language: String,
    val updatedAt: String,
    val htmlUrl: String
)

enum class UpsertOutcome {
    CREATED,
    UPDATED,
    UNCHANGED
}

class GitHubClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()
) {

    private val apiBase = "https://api.github.com"
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun baseRequest(url: String, token: String?): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/vnd.github+json")
            .addHeader("X-GitHub-Api-Version", "2022-11-28")
            .addHeader("User-Agent", "Mobile-DevStudio-AI")
        if (!token.isNullOrBlank()) {
            builder.addHeader("Authorization", "Bearer ${token.trim()}")
        }
        return builder
    }

    suspend fun verifyAccount(rawToken: String): Result<GitHubUser> = withContext(Dispatchers.IO) {
        runCatching {
            val token = rawToken.trim()
            require(token.isNotEmpty()) { "Ingresa tu GITHUB_TOKEN primero." }

            val request = baseRequest("$apiBase/user", token).get().build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseGitHubError(response.code, body))
                }
                val json = JSONObject(body)
                GitHubUser(
                    login = json.getString("login"),
                    name = json.optString("name", json.getString("login")),
                    avatarUrl = json.optString("avatar_url", ""),
                    publicRepos = json.optInt("public_repos", 0)
                )
            }
        }
    }

    suspend fun ensureRepository(
        rawToken: String,
        owner: String,
        repoName: String,
        description: String
    ): Result<GitHubRepo> = withContext(Dispatchers.IO) {
        runCatching {
            val token = rawToken.trim()
            val safeRepoName = ProjectTemplates.sanitizeRepoName(repoName)
            val checkReq = baseRequest("$apiBase/repos/$owner/$safeRepoName", token).get().build()
            httpClient.newCall(checkReq).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string().orEmpty())
                    return@runCatching GitHubRepo(
                        owner = json.getJSONObject("owner").getString("login"),
                        name = json.getString("name"),
                        htmlUrl = json.getString("html_url"),
                        defaultBranch = json.optString("default_branch", "main").ifBlank { "main" }
                    )
                }
                if (response.code != 404) {
                    throw IllegalStateException(parseGitHubError(response.code, response.body?.string().orEmpty()))
                }
            }

            val createPayload = JSONObject().apply {
                put("name", safeRepoName)
                put("description", description.ifBlank { "Creado con Mobile DevStudio AI" })
                put("private", false)
                put("auto_init", false)
            }
            val createReq = baseRequest("$apiBase/user/repos", token)
                .post(createPayload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(createReq).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseGitHubError(response.code, body))
                }
                val json = JSONObject(body)
                GitHubRepo(
                    owner = json.getJSONObject("owner").getString("login"),
                    name = json.getString("name"),
                    htmlUrl = json.getString("html_url"),
                    defaultBranch = json.optString("default_branch", "main").ifBlank { "main" }
                )
            }
        }
    }

    suspend fun listUserRepos(rawToken: String): Result<List<GitHubRepoSummary>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = rawToken.trim()
                require(token.isNotEmpty()) { "Configura tu GITHUB_TOKEN en Ajustes para listar tus repositorios." }

                val req = baseRequest("$apiBase/user/repos?sort=updated&per_page=50", token)
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException(parseGitHubError(resp.code, body))
                    }
                    val array = JSONArray(body)
                    val repos = mutableListOf<GitHubRepoSummary>()
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val ownerObj = obj.optJSONObject("owner")
                        val ownerLogin = ownerObj?.optString("login", "").orEmpty()
                        val name = obj.optString("name", "")
                        if (ownerLogin.isBlank() || name.isBlank()) continue
                        repos.add(
                            GitHubRepoSummary(
                                id = obj.optLong("id", i.toLong()),
                                owner = ownerLogin,
                                name = name,
                                fullName = obj.optString("full_name", "$ownerLogin/$name"),
                                description = obj.optString("description", "").takeIf { it != "null" }.orEmpty(),
                                defaultBranch = obj.optString("default_branch", "main").ifBlank { "main" },
                                isPrivate = obj.optBoolean("private", false),
                                language = obj.optString("language", "").takeIf { it != "null" }.orEmpty(),
                                updatedAt = obj.optString("updated_at", ""),
                                htmlUrl = obj.optString("html_url", "https://github.com/$ownerLogin/$name")
                            )
                        )
                    }
                    repos
                }
            }
        }

    suspend fun downloadRepositoryCodeFiles(
        rawToken: String,
        owner: String,
        repo: String,
        branch: String,
        onProgress: (String) -> Unit
    ): Result<Pair<List<Pair<String, String>>, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = rawToken.trim()
            val encodedBranch = URLEncoder.encode(branch.ifBlank { "main" }, "UTF-8")
            onProgress("Leyendo árbol de archivos de $owner/$repo ($branch)…")

            val treeReq = baseRequest(
                "$apiBase/repos/$owner/$repo/git/trees/$encodedBranch?recursive=1",
                token
            ).get().build()

            val blobsToDownload = mutableListOf<Pair<String, String>>() // path to sha
            var skippedCount = 0

            httpClient.newCall(treeReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseGitHubError(resp.code, body))
                }
                val tree = JSONObject(body).optJSONArray("tree")
                    ?: throw IllegalStateException("El repositorio no contiene archivos en la rama '$branch'.")

                for (i in 0 until tree.length()) {
                    val item = tree.getJSONObject(i)
                    if (item.optString("type") != "blob") continue
                    val path = item.optString("path", "").trimStart('/')
                    val sha = item.optString("sha", "")
                    val size = item.optInt("size", 0)
                    if (path.isBlank() || sha.isBlank() || path.contains("..")) {
                        skippedCount++
                        continue
                    }
                    if (!ProjectZipManager.isImportableTextPath(path) || size > 350_000) {
                        skippedCount++
                        continue
                    }
                    if (blobsToDownload.size >= 100) {
                        skippedCount++
                        continue
                    }
                    blobsToDownload.add(path to sha)
                }
            }

            if (blobsToDownload.isEmpty()) {
                throw IllegalStateException("No se encontraron archivos de código compatibles en $owner/$repo.")
            }

            val downloaded = mutableListOf<Pair<String, String>>()
            blobsToDownload.forEachIndexed { index, (path, sha) ->
                onProgress("Descargando (${index + 1}/${blobsToDownload.size}): $path")
                val blobReq = baseRequest("$apiBase/repos/$owner/$repo/git/blobs/$sha", token)
                    .get()
                    .build()
                httpClient.newCall(blobReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        skippedCount++
                        return@use
                    }
                    val json = JSONObject(body)
                    val encoding = json.optString("encoding", "base64")
                    val rawContent = json.optString("content", "")
                    val bytes = if (encoding == "base64") {
                        runCatching {
                            Base64.decode(rawContent.replace("\n", "").replace("\r", ""), Base64.DEFAULT)
                        }.getOrNull()
                    } else {
                        rawContent.toByteArray(Charsets.UTF_8)
                    }
                    if (bytes == null || bytes.take(1024).any { it == 0.toByte() }) {
                        skippedCount++
                    } else {
                        downloaded.add(path to bytes.toString(Charsets.UTF_8))
                    }
                }
            }

            if (downloaded.isEmpty()) {
                throw IllegalStateException("No se pudo descargar ningún archivo de texto del repositorio.")
            }
            downloaded to skippedCount
        }
    }

    suspend fun upsertFile(
        rawToken: String,
        owner: String,
        repo: String,
        path: String,
        content: String,
        commitMessage: String,
        branch: String = "main"
    ): Result<UpsertOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val token = rawToken.trim()
            val encodedPath = path.split("/")
                .joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
            val url = "$apiBase/repos/$owner/$repo/contents/$encodedPath"
            val localBytes = content.toByteArray(Charsets.UTF_8)
            val encodedContent = Base64.encodeToString(localBytes, Base64.NO_WRAP)

            // Fetch existing file SHA and content to skip unchanged files & avoid 409 Conflict
            val (existingSha, remoteContentB64) = fetchRemoteFileMeta(token, url, branch)
            if (existingSha != null && remoteContentB64 != null) {
                val remoteBytes = runCatching {
                    Base64.decode(remoteContentB64.replace("\n", "").replace("\r", ""), Base64.DEFAULT)
                }.getOrNull()
                if (remoteBytes != null && remoteBytes.contentEquals(localBytes)) {
                    return@runCatching UpsertOutcome.UNCHANGED
                }
            }

            fun executePut(shaToUse: String?): Pair<Boolean, Int> {
                val payload = JSONObject().apply {
                    put("message", commitMessage.ifBlank { "Actualización desde Mobile DevStudio AI: $path" })
                    put("content", encodedContent)
                    put("branch", branch)
                    if (shaToUse != null) {
                        put("sha", shaToUse)
                    }
                }
                val putReq = baseRequest(url, token)
                    .put(payload.toString().toRequestBody(jsonMedia))
                    .build()
                httpClient.newCall(putReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        return true to resp.code
                    }
                    if (resp.code == 409) {
                        return false to 409
                    }
                    throw IllegalStateException("Error subiendo $path: ${parseGitHubError(resp.code, body)}")
                }
            }

            val (ok, statusCode) = executePut(existingSha)
            if (!ok && statusCode == 409) {
                // Re-fetch fresh SHA once and retry cleanly
                val (freshSha, _) = fetchRemoteFileMeta(token, url, branch)
                val (retryOk, retryCode) = executePut(freshSha)
                if (!retryOk) {
                    throw IllegalStateException("Conflicto 409 persistente al actualizar $path (HTTP $retryCode).")
                }
                return@runCatching UpsertOutcome.UPDATED
            }

            if (existingSha != null) UpsertOutcome.UPDATED else UpsertOutcome.CREATED
        }
    }

    private fun fetchRemoteFileMeta(
        token: String,
        fileUrl: String,
        branch: String
    ): Pair<String?, String?> {
        val getReq = baseRequest("$fileUrl?ref=$branch", token).get().build()
        return httpClient.newCall(getReq).execute().use { resp ->
            if (!resp.isSuccessful) return null to null
            val json = runCatching { JSONObject(resp.body?.string().orEmpty()) }.getOrNull()
                ?: return null to null
            val sha = json.optString("sha", "").takeIf { it.isNotBlank() }
            val b64 = json.optString("content", "").takeIf { it.isNotBlank() }
            sha to b64
        }
    }

    suspend fun enableGitHubPages(
        rawToken: String,
        owner: String,
        repo: String,
        branch: String = "main"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = rawToken.trim()
            val pagesUrl = "$apiBase/repos/$owner/$repo/pages"
            val fallbackPublicUrl = "https://$owner.github.io/$repo/"
            val payload = JSONObject().apply {
                put("source", JSONObject().apply {
                    put("branch", branch.ifBlank { "main" })
                    put("path", "/")
                })
            }

            var lastError: String? = null
            for (attempt in 1..2) {
                val postReq = baseRequest(pagesUrl, token)
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                val outcomeUrl: String? = httpClient.newCall(postReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    when {
                        resp.isSuccessful -> {
                            val html = runCatching { JSONObject(body).optString("html_url", "") }.getOrDefault("")
                            html.ifBlank { fallbackPublicUrl }
                        }
                        resp.code == 409 -> {
                            // GitHub Pages ya estaba activo: devolver directamente el enlace público funcional
                            val getReq = baseRequest(pagesUrl, token).get().build()
                            httpClient.newCall(getReq).execute().use { getResp ->
                                val getBody = getResp.body?.string().orEmpty()
                                val html = runCatching { JSONObject(getBody).optString("html_url", "") }.getOrDefault("")
                                html.ifBlank { fallbackPublicUrl }
                            }
                        }
                        (resp.code == 404 || resp.code == 422) && attempt == 1 -> {
                            lastError = parseGitHubError(resp.code, body)
                            null
                        }
                        else -> throw IllegalStateException(parseGitHubError(resp.code, body))
                    }
                }
                if (outcomeUrl != null) return@runCatching outcomeUrl
                delay(2000L)
            }
            throw IllegalStateException(lastError ?: "No se pudo activar GitHub Pages.")
        }
    }

    suspend fun setActionsSecret(
        rawToken: String,
        owner: String,
        repo: String,
        secretName: String,
        secretValue: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val token = rawToken.trim()
            val keyReq = baseRequest("$apiBase/repos/$owner/$repo/actions/secrets/public-key", token)
                .get()
                .build()

            val (keyId, publicKeyB64) = httpClient.newCall(keyReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("No se pudo leer la llave pública de Actions: ${parseGitHubError(resp.code, body)}")
                }
                val json = JSONObject(body)
                json.getString("key_id") to json.getString("key")
            }

            val publicKeyBytes = Base64.decode(publicKeyB64, Base64.DEFAULT)
            val sealedBytes = LibsodiumSealedBox.seal(
                secretValue.toByteArray(Charsets.UTF_8),
                publicKeyBytes
            )
            val encryptedValue = Base64.encodeToString(sealedBytes, Base64.NO_WRAP)

            val payload = JSONObject().apply {
                put("encrypted_value", encryptedValue)
                put("key_id", keyId)
            }
            val putReq = baseRequest("$apiBase/repos/$owner/$repo/actions/secrets/$secretName", token)
                .put(payload.toString().toRequestBody(jsonMedia))
                .build()

            httpClient.newCall(putReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("No se pudo guardar el secreto $secretName: ${parseGitHubError(resp.code, body)}")
                }
            }
        }
    }

    suspend fun triggerWorkflowDispatch(
        rawToken: String,
        owner: String,
        repo: String,
        workflowFile: String = "build-apk.yml",
        ref: String = "main"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val token = rawToken.trim()
            val payload = JSONObject().put("ref", ref)
            val req = baseRequest(
                "$apiBase/repos/$owner/$repo/actions/workflows/$workflowFile/dispatches",
                token
            ).post(payload.toString().toRequestBody(jsonMedia)).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 204) {
                    throw IllegalStateException(parseGitHubError(resp.code, resp.body?.string().orEmpty()))
                }
            }
        }
    }

    suspend fun getLatestWorkflowRun(
        rawToken: String,
        owner: String,
        repo: String
    ): Result<WorkflowRunStatus?> = withContext(Dispatchers.IO) {
        runCatching {
            val token = rawToken.trim()
            val req = baseRequest("$apiBase/repos/$owner/$repo/actions/runs?per_page=1", token)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseGitHubError(resp.code, body))
                }
                val runs = JSONObject(body).optJSONArray("workflow_runs")
                if (runs == null || runs.length() == 0) return@runCatching null
                val run = runs.getJSONObject(0)
                WorkflowRunStatus(
                    id = run.getLong("id"),
                    status = run.optString("status", "queued"),
                    conclusion = run.optString("conclusion", "").takeIf { it.isNotBlank() && it != "null" },
                    htmlUrl = run.optString("html_url", "https://github.com/$owner/$repo/actions"),
                    runNumber = run.optInt("run_number", 1),
                    updatedAt = run.optString("updated_at", "")
                )
            }
        }
    }

    suspend fun getLatestRelease(
        rawToken: String?,
        owner: String,
        repo: String
    ): Result<GitHubRelease?> = withContext(Dispatchers.IO) {
        runCatching {
            val req = baseRequest("$apiBase/repos/$owner/$repo/releases/latest", rawToken)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 404) return@runCatching null
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseGitHubError(resp.code, body))
                }
                val json = JSONObject(body)
                val assets = json.optJSONArray("assets")
                var apkUrl: String? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }
                GitHubRelease(
                    tagName = json.optString("tag_name", "v1.0.0"),
                    name = json.optString("name", json.optString("tag_name", "Release")),
                    body = json.optString("body", ""),
                    htmlUrl = json.optString("html_url", "https://github.com/$owner/$repo/releases"),
                    apkDownloadUrl = apkUrl?.takeIf { it.isNotBlank() }
                )
            }
        }
    }

    private fun parseGitHubError(code: Int, body: String): String {
        val msg = runCatching { JSONObject(body).optString("message", "") }.getOrDefault("")
        return when (code) {
            401 -> "GITHUB_TOKEN inválido o expirado."
            403 -> "Permisos insuficientes en tu GITHUB_TOKEN (requiere scopes repo y workflow). ${msg.take(80)}"
            404 -> "Recurso no encontrado en GitHub. ${msg.take(80)}"
            422 -> "GitHub rechazó la solicitud: ${msg.take(120)}"
            else -> "Error de GitHub (HTTP $code): ${msg.ifBlank { body.take(120) }}"
        }
    }
}
