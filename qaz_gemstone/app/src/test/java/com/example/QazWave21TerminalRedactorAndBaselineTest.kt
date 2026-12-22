package com.example

import com.example.qaz.contracts.QazReleaseHardeningEngine
import com.example.qaz.contracts.QazSecretRedactor
import com.example.qaz.terminal.TerminalSecretsRedactor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave21TerminalRedactorAndBaselineTest {

    @Test
    fun terminalSecretsRedactorChainsCanonicalKmpRedactorForPatSlackAndAwsKeys() {
        val transcript = buildString {
            appendLine("$ env")
            appendLine("HOME=/data/user/0/com.aistudio.qazgemstone.kxmpzq/files")
            appendLine("GH_PAT=github_pat_11WAVE21TEST1234567890_secretToken")
            appendLine("SLACK_HOOK=xoxb-111111111111-222222222222-wave21SecretToken")
            appendLine("AWS_KEY=AKIAIOSFODNN7EXAMPLE")
            appendLine("client_secret=superPrivateWave21ClientSecret")
            appendLine("Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.wave21.sig999")
            appendLine("status=ok")
        }

        val preview = TerminalSecretsRedactor.redact(transcript)
        assertTrue("Expected redactions to be recorded", preview.redactionCount >= 3)
        assertTrue(preview.categoriesMatched.contains("Shared KMP Secret Pattern"))
        assertTrue(preview.categoriesMatched.contains("Private App Path"))

        val out = preview.redactedText
        assertFalse(out.contains("com.aistudio.qazgemstone.kxmpzq"))
        assertFalse(out.contains("github_pat_11WAVE21TEST"))
        assertFalse(out.contains("xoxb-111111111111"))
        assertFalse(out.contains("AKIAIOSFODNN7EXAMPLE"))
        assertFalse(out.contains("superPrivateWave21ClientSecret"))
        assertFalse(out.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"))
        assertTrue(out.contains("/data/[REDACTED_APP_SANDBOX]"))
        assertTrue(out.contains("status=ok"))
        assertFalse("Redacted terminal export must contain zero remaining secret patterns", QazSecretRedactor.containsPotentialSecret(out))
    }

    @Test
    fun defaultSharedHardeningBaselineMatchesAndroidVersionCode31() {
        val audit = QazReleaseHardeningEngine.runPhase11HardeningAudit()
        assertTrue(audit.allHardeningChecksPassed)
        assertEquals(BuildConfig.VERSION_CODE, audit.lifecycleAudit.currentVersionCode)
        assertEquals(31, audit.lifecycleAudit.currentVersionCode)
    }
}
