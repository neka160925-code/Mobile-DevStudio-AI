package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectType
import com.example.data.templates.ProjectTemplates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ImportedProjectBundle(
    val suggestedName: String,
    val detectedType: ProjectType,
    val detectedPackageName: String,
    val files: List<Pair<String, String>>,
    val skippedCount: Int
)

object ProjectZipManager {

    private const val MAX_FILE_BYTES = 512 * 1024 // 512 KB per source file
    private const val MAX_IMPORTED_FILES = 220

    private val IGNORED_DIR_SEGMENTS = setOf(
        ".git", "__macosx", ".gradle", "build", "node_modules", ".idea", ".cxx", "dist", "out"
    )

    private val BINARY_EXTENSIONS = setOf(
        "png", "jpg", "jpeg", "gif", "webp", "bmp", "ico", "heic",
        "apk", "aab", "jar", "aar", "dex", "so", "class", "o", "a",
        "keystore", "jks", "p12", "pfx", "zip", "gz", "tar", "7z", "rar",
        "ttf", "otf", "woff", "woff2", "eot",
        "mp3", "wav", "ogg", "mp4", "mov", "avi", "pdf", "exe", "dll", "bin"
    )

    suspend fun exportProjectToZip(
        context: Context,
        project: ProjectEntity,
        files: List<ProjectFileEntity>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            require(files.isNotEmpty()) { "El proyecto no tiene archivos para exportar." }
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            // Keep cache tidy by removing older temporary zips
            exportsDir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 60 * 60 * 1000L) {
                    old.delete()
                }
            }
            val safeName = ProjectTemplates.sanitizeRepoName(project.name)
            val zipFile = File(exportsDir, "$safeName.zip")

            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                val seenPaths = mutableSetOf<String>()
                files.sortedBy { it.path }.forEach { file ->
                    val normalized = sanitizeRelativePath(file.path) ?: return@forEach
                    if (!seenPaths.add(normalized)) return@forEach
                    val entry = ZipEntry(normalized)
                    zos.putNextEntry(entry)
                    zos.write(file.content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                zipFile
            )
        }
    }

    fun shareZipUri(context: Context, zipUri: Uri, projectName: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, zipUri)
            putExtra(Intent.EXTRA_SUBJECT, "$projectName.zip")
            putExtra(Intent.EXTRA_TEXT, "Proyecto '$projectName' exportado desde Mobile DevStudio AI.")
            clipData = ClipData.newRawUri("$projectName.zip", zipUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Exportar $projectName (.ZIP)").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    suspend fun importProjectFromZip(
        context: Context,
        zipUri: Uri
    ): Result<ImportedProjectBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val rawDisplayName = resolveFileName(context, zipUri)
                .removeSuffix(".zip")
                .removeSuffix(".ZIP")
                .trim()
                .ifBlank { "Proyecto Importado" }

            val rawEntries = mutableListOf<Pair<String, String>>()
            var skipped = 0

            val inputStream = context.contentResolver.openInputStream(zipUri)
                ?: throw IllegalStateException("No se pudo abrir el archivo .ZIP seleccionado.")

            inputStream.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry: ZipEntry? = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val cleanPath = sanitizeRelativePath(entry.name)
                            if (cleanPath == null || !isImportableTextPath(cleanPath)) {
                                skipped++
                            } else if (rawEntries.size >= MAX_IMPORTED_FILES) {
                                skipped++
                            } else {
                                val bytes = readBoundedBytes(zis, MAX_FILE_BYTES + 1)
                                if (bytes.size > MAX_FILE_BYTES || looksBinary(bytes)) {
                                    skipped++
                                } else {
                                    val text = bytes.toString(Charsets.UTF_8)
                                    rawEntries.add(cleanPath to text)
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            if (rawEntries.isEmpty()) {
                throw IllegalStateException("El archivo .ZIP no contiene archivos de código compatibles.")
            }

            val normalizedFiles = unwrapSingleRootFolder(rawEntries)
            val (detectedType, detectedPkg) = detectProjectMetadata(normalizedFiles)

            ImportedProjectBundle(
                suggestedName = rawDisplayName,
                detectedType = detectedType,
                detectedPackageName = detectedPkg,
                files = normalizedFiles,
                skippedCount = skipped
            )
        }
    }

    fun isImportableTextPath(path: String): Boolean {
        val segments = path.split('/').filter { it.isNotBlank() }
        if (segments.isEmpty()) return false
        if (segments.any { it.lowercase() in IGNORED_DIR_SEGMENTS }) return false
        val fileName = segments.last()
        if (fileName.equals(".DS_Store", ignoreCase = true) || fileName.startsWith("._")) return false
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isNotEmpty() && ext in BINARY_EXTENSIONS) return false
        return true
    }

    fun detectProjectMetadata(files: List<Pair<String, String>>): Pair<ProjectType, String> {
        val pathsLower = files.map { it.first.lowercase() }
        val isAndroid = pathsLower.any { path ->
            path.endsWith("androidmanifest.xml") ||
                path == "app/build.gradle.kts" ||
                path == "app/build.gradle" ||
                path == "build.gradle.kts" ||
                path == "build.gradle" ||
                path.endsWith(".kt") ||
                path.endsWith(".java")
        }

        if (!isAndroid) {
            return ProjectType.WEB to ""
        }

        val gradleContent = files.firstOrNull {
            it.first.equals("app/build.gradle.kts", ignoreCase = true) ||
                it.first.equals("app/build.gradle", ignoreCase = true)
        }?.second.orEmpty()

        val manifestContent = files.firstOrNull {
            it.first.endsWith("AndroidManifest.xml", ignoreCase = true)
        }?.second.orEmpty()

        val appIdRegex = Regex("""applicationId\s*=?\s*["']([a-zA-Z0-9_.]+)["']""")
        val namespaceRegex = Regex("""namespace\s*=?\s*["']([a-zA-Z0-9_.]+)["']""")
        val manifestPkgRegex = Regex("""package\s*=\s*["']([a-zA-Z0-9_.]+)["']""")

        val foundPkg = appIdRegex.find(gradleContent)?.groupValues?.getOrNull(1)
            ?: namespaceRegex.find(gradleContent)?.groupValues?.getOrNull(1)
            ?: manifestPkgRegex.find(manifestContent)?.groupValues?.getOrNull(1)
            ?: "com.neka.importedapp"

        return ProjectType.ANDROID to ProjectTemplates.sanitizePackage(foundPkg)
    }

    internal fun sanitizeRelativePath(raw: String): String? {
        val unified = raw.replace('\\', '/').trim().trimStart('/')
        if (unified.isBlank()) return null
        val parts = unified.split('/').filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        if (parts.any { it == ".." || it == "." }) return null
        return parts.joinToString("/")
    }

    internal fun unwrapSingleRootFolder(files: List<Pair<String, String>>): List<Pair<String, String>> {
        if (files.isEmpty()) return files
        val allHaveSlash = files.all { '/' in it.first }
        if (!allHaveSlash) return files
        val firstPrefix = files.first().first.substringBefore('/')
        if (firstPrefix.isBlank() || firstPrefix.startsWith(".")) return files
        val allSharePrefix = files.all { it.first.startsWith("$firstPrefix/") }
        return if (allSharePrefix) {
            files.map { (path, content) -> path.removePrefix("$firstPrefix/") to content }
        } else {
            files
        }
    }

    private fun readBoundedBytes(stream: ZipInputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buffer, 0, minOf(buffer.size, maxBytes - total))
            if (read <= 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private fun looksBinary(bytes: ByteArray): Boolean {
        val checkLen = minOf(bytes.size, 2048)
        for (i in 0 until checkLen) {
            if (bytes[i] == 0.toByte()) return true
        }
        return false
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "proyecto"
    }
}
