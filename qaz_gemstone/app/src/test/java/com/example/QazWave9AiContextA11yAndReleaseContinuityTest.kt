package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazWorkspaceContextRetrievalEngine
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.engines.QazAccessibilityAndPseudoLocaleEngine
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave9AiContextA11yAndReleaseContinuityTest {

    @Test
    fun workspaceContextRetrievalExcludesSecretsEnforcesBudgetAndAttachesProvenance() {
        val root = createTempDirectory("qaz_ai_ctx_").toFile()
        try {
            File(root, "src").mkdirs()
            File(root, "src/audio_engine.py").writeText(
                """
                # Audio stereo cue mixer module
                def mix_stereo_cue(gain, pan):
                    return gain * pan
                """.trimIndent(),
            )
            // Secret fixtures that MUST NEVER enter prompt context
            File(root, ".env").writeText("OPENAI_API_KEY=sk-proj-SUPERSECRET1234567890")
            File(root, "private_signing.key").writeText("-----BEGIN RSA PRIVATE KEY-----\nMIIEowIBAAKCAQEA\n-----END RSA PRIVATE KEY-----")
            File(root, "app_secrets.json").writeText("""{"token":"ghp_1234567890abcdef1234567890abcdef"}""")
            File(root, ".qazignore").writeText("ignored_notes.txt\n")
            File(root, "ignored_notes.txt").writeText("stereo cue mixer ignored note")
            // Inline secret inside a normal source file must be redacted even when cited
            File(root, "src/config_helper.py").writeText(
                """
                # stereo cue config helper
                FALLBACK_TOKEN = "AIzaSyDummySecretKeyValue123456789012345"
                """.trimIndent(),
            )

            QazWorkspaceContextRetrievalEngine.clearUserMemory("ws_test")
            QazWorkspaceContextRetrievalEngine.putUserMemory(
                workspaceKey = "ws_test",
                id = "pref_1",
                rawNote = "Prefer 44.1kHz stereo cues; never expose AIzaSyDummySecretKeyValue123456789012345",
            )

            val bundle = QazWorkspaceContextRetrievalEngine.retrieveContext(
                workspaceRoot = root,
                query = "stereo cue mixer",
                maxContextChars = 2000,
                workspaceMemoryKey = "ws_test",
            )

            assertTrue("Expected at least 1 citation", bundle.citations.isNotEmpty())
            assertTrue(bundle.citations.any { it.relativePath == "src/audio_engine.py" && it.fileSha256.length == 64 })
            assertTrue(bundle.excludedFiles.any { it.relativePath == ".env" && it.reason == "SECRET_ENV_FILE" })
            assertTrue(bundle.excludedFiles.any { it.relativePath == "private_signing.key" && it.reason == "SECRET_KEY_MATERIAL" })
            assertTrue(bundle.excludedFiles.any { it.relativePath == "app_secrets.json" && it.reason == "SECRET_FILENAME_POLICY" })
            assertTrue(bundle.excludedFiles.any { it.relativePath == "ignored_notes.txt" && it.reason == "WORKSPACE_IGNORE_RULE" })

            assertFalse("Secret .env value must never leak", bundle.promptSafeContextBlock.contains("SUPERSECRET"))
            assertFalse("Private key must never leak", bundle.promptSafeContextBlock.contains("PRIVATE KEY"))
            assertFalse("Inline API key must be redacted", bundle.promptSafeContextBlock.contains("AIzaSyDummySecretKeyValue"))
            assertTrue("Budget must be honored", bundle.totalCharsUsed <= bundle.maxContextChars)
            assertTrue("User memory note must appear", bundle.promptSafeContextBlock.contains("44.1kHz stereo cues"))

            assertTrue(QazWorkspaceContextRetrievalEngine.removeUserMemory("pref_1"))
            assertTrue(QazWorkspaceContextRetrievalEngine.listUserMemory("ws_test").isEmpty())
        } finally {
            QazWorkspaceContextRetrievalEngine.clearUserMemory("ws_test")
            root.deleteRecursively()
        }
    }

    @Test
    fun pseudoLocalizationPreservesPlaceholdersAndAccessibilityAuditPasses() {
        val sample = QazAccessibilityAndPseudoLocaleEngine.pseudoLocalize("Saved %s ({count} lines)")
        assertTrue(sample.startsWith("[!! "))
        assertTrue(sample.endsWith(" !!]"))
        assertTrue("Printf placeholder %s must be preserved", sample.contains("%s"))
        assertTrue("Brace placeholder {count} must be preserved", sample.contains("{count}"))
        assertTrue("Pseudo-localized string must expand length", sample.length > "Saved %s ({count} lines)".length)

        val audit = QazAccessibilityAndPseudoLocaleEngine.runAccessibilityAndLocaleAudit()
        assertTrue("Accessibility & pseudo-locale audit must pass", audit.passed)
        assertEquals(audit.totalCount, audit.passedCount)
        assertEquals(48, audit.minTouchTargetDp)
    }

    @Test
    fun diagnosticsBundleIncludesDbSchemaCertA11yAuditAndVersion31Truth() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val (_, markdown) = QazDiagnosticsBundleExporter.buildRedactedDiagnosticsMarkdown(context)
        assertTrue(markdown.contains("## 7. Room Database Schema & Retention Certification (DB-01)"))
        assertTrue(markdown.contains("## 8. Accessibility & Pseudo-Localization Audit (UX-03)"))
        assertEquals(31, BuildConfig.VERSION_CODE)
        assertEquals("31.0", BuildConfig.VERSION_NAME)
        val releaseEntry = QazCapabilityTruthRegistry.findById("cap_release_ci")
        assertTrue(releaseEntry?.runtimeTruth?.contains("31.0") == true)
    }
}
