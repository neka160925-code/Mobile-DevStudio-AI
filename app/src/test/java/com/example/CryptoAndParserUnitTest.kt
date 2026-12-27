package com.example

import com.example.data.crypto.LibsodiumSealedBox
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectType
import com.example.data.local.StudioSettings
import com.example.data.remote.GeminiClient
import com.example.data.templates.ProjectTemplates
import com.example.util.ProjectZipManager
import com.example.util.WebBundleComposer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CryptoAndParserUnitTest {

    @Test
    fun x25519_matchesRfc7748Vector() {
        val scalar = hexToBytes("a546e36bf0527c9d3b16154b82465edd62144c0ac1fc5a18506a2244ba449ac4")
        val uCoord = hexToBytes("e6db6867583030db3594c1a424b15f7c726624ec26b3353b10a903a6d0ab1c4c")
        val expected = hexToBytes("c3da55379de9c6908e94ea4df28d084f32eccf03491c71f754b4075577a28552")

        val actual = LibsodiumSealedBox.scalarMult(scalar, uCoord)
        assertArrayEquals(expected, actual)
    }

    @Test
    fun sealedBox_roundTripEncryptAndDecrypt() {
        val recipientSk = ByteArray(32) { (it * 7 + 3).toByte() }
        val recipientPk = LibsodiumSealedBox.scalarMultBase(recipientSk)
        val secretPayload = "KEYSTORE_BASE64_TEST_SECRET_VALUE_12345".toByteArray(Charsets.UTF_8)

        val sealed = LibsodiumSealedBox.seal(secretPayload, recipientPk)
        assertEquals(secretPayload.size + 48, sealed.size)

        val opened = LibsodiumSealedBox.openSealedBox(sealed, recipientPk, recipientSk)
        assertNotNull(opened)
        assertArrayEquals(secretPayload, opened)
    }

    @Test
    fun geminiParser_extractsFencedJsonAndRejectsTraversal() {
        val client = GeminiClient()
        val raw = """
            ```json
            {
              "summary": "Se actualizó el título principal.",
              "files": [
                {"path": "index.html", "content": "<h1>Hola</h1>"},
                {"path": "../secret.txt", "content": "blocked"}
              ]
            }
            ```
        """.trimIndent()

        val parsed = client.parseStructuredResponse(raw)
        assertEquals("Se actualizó el título principal.", parsed.summary)
        assertEquals(1, parsed.files.size)
        assertEquals("index.html", parsed.files[0].path)
        assertEquals("<h1>Hola</h1>", parsed.files[0].content)
    }

    @Test
    fun geminiParser_repairsTruncatedLongJsonResponse() {
        val client = GeminiClient()
        val truncated = """
            ```json
            {
              "summary": "Se creó la landing completa con estilos.",
              "files": [
                {"path": "index.html", "content": "<h1>Tienda</h1>"},
                {"path": "styles.css", "content": "body { background: #0A0F14; color: #FFF
        """.trimIndent()

        val parsed = client.parseStructuredResponse(truncated)
        assertEquals("Se creó la landing completa con estilos.", parsed.summary)
        assertTrue(parsed.files.isNotEmpty())
        assertEquals("index.html", parsed.files[0].path)
    }

    @Test
    fun sanitizeRepoName_stripsAccentsSpacesAndSymbols() {
        assertEquals("mi-tienda-web", ProjectTemplates.sanitizeRepoName("Mi Tienda Web"))
        assertEquals("mi-tienda-cafe-nandu", ProjectTemplates.sanitizeRepoName("  Mi Tienda Café & Ñandú! "))
        assertEquals("devstudio-project", ProjectTemplates.sanitizeRepoName("!!!"))
    }

    @Test
    fun geminiSystemPrompt_includesPermanentRulesAndProjectNotes() {
        val client = GeminiClient()
        val project = ProjectEntity(
            id = 42,
            name = "Ecualizador Pro",
            description = "App de audio Android",
            type = ProjectType.ANDROID.key,
            packageName = "com.neka.eq",
            aiMemoryNotes = "No tocar DynamicsProcessing en el ecualizador."
        )

        val prompt = client.buildSystemPrompt(
            project = project,
            permanentStyleRules = StudioSettings.DEFAULT_SYSTEM_PROMPT_RULES
        )
        assertTrue(prompt.contains("#13151A"))
        assertTrue(prompt.contains("#1C1F26"))
        assertTrue(prompt.contains("#3B82F6"))
        assertTrue(prompt.contains("prohibido usar colores neón"))
        assertTrue(prompt.contains("No tocar DynamicsProcessing en el ecualizador."))
    }

    @Test
    fun webBundleComposer_inlinesLocalAssetsAndDesktopViewport() {
        val files = listOf(
            ProjectFileEntity(
                projectId = 1,
                path = "index.html",
                content = """<html><head><meta name="viewport" content="width=device-width"><link rel="stylesheet" href="styles.css"></head><body><script src="app.js"></script></body></html>"""
            ),
            ProjectFileEntity(projectId = 1, path = "styles.css", content = "body { color: #00E676; }"),
            ProjectFileEntity(projectId = 1, path = "app.js", content = "console.log('ok');")
        )

        val bundled = WebBundleComposer.buildPreviewHtml(files, desktopMode = true, projectType = ProjectType.WEB)
        assertTrue(bundled.contains("<style>\nbody { color: #00E676; }\n</style>"))
        assertTrue(bundled.contains("<script>\nconsole.log('ok');\n</script>"))
        assertTrue(bundled.contains("width=1280"))
        assertTrue(bundled.contains("window.addEventListener('error'"))
    }

    @Test
    fun webBundleComposer_loadsAndroidMockupSimulator() {
        val files = listOf(
            ProjectFileEntity(projectId = 2, path = "app/build.gradle.kts", content = "android {}"),
            ProjectFileEntity(
                projectId = 2,
                path = "preview/mockup.html",
                content = "<html><head></head><body><h1>Simulador Material 3</h1></body></html>"
            )
        )

        assertTrue(WebBundleComposer.hasAndroidSimulator(files))
        val bundled = WebBundleComposer.buildPreviewHtml(
            files = files,
            desktopMode = false,
            projectType = ProjectType.ANDROID,
            projectName = "DemoApp",
            packageName = "com.neka.demo"
        )
        assertTrue(bundled.contains("Simulador Material 3"))
        assertTrue(bundled.contains("window.addEventListener('error'"))
    }

    @Test
    fun projectZipManager_preventsZipSlipUnwrapsRootAndDetectsAndroid() {
        assertNull(ProjectZipManager.sanitizeRelativePath("../../etc/passwd"))
        assertEquals("app/src/main/MainActivity.kt", ProjectZipManager.sanitizeRelativePath("\\app\\src\\main\\MainActivity.kt"))

        val wrapped = listOf(
            "MyRepo-main/app/build.gradle.kts" to """android { defaultConfig { applicationId = "com.neka.sample" } }""",
            "MyRepo-main/app/src/main/AndroidManifest.xml" to "<manifest/>"
        )
        val unwrapped = ProjectZipManager.unwrapSingleRootFolder(wrapped)
        assertEquals("app/build.gradle.kts", unwrapped[0].first)

        val (detectedType, detectedPkg) = ProjectZipManager.detectProjectMetadata(unwrapped)
        assertEquals(ProjectType.ANDROID, detectedType)
        assertEquals("com.neka.sample", detectedPkg)
    }

    private fun hexToBytes(hex: String): ByteArray {
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
