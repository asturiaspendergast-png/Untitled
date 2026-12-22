package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.contracts.QazSecretRedactor
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import com.example.qaz.engines.QazUnifiedToolBroker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave19SharedSecretRedactorAndTouchTargetTest {

    @Test
    fun androidToolBrokerAndDiagnosticsExporterDelegateToSharedKmpSecretRedactor() {
        val raw = buildString {
            appendLine("Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.testPayload.sig7890")
            appendLine("SLACK=xoxb-111111111111-222222222222-secretTokenValue99")
            appendLine("GH=github_pat_11QAZTEST1234567890_secretToken99")
            appendLine("client_secret=superPrivateClientSecret123")
            appendLine("-----BEGIN RSA PRIVATE KEY-----")
            appendLine("ABC123FAKEKEYMATERIAL4567890")
            appendLine("-----END RSA PRIVATE KEY-----")
            appendLine("clean_note=wave19_verified")
        }

        val brokerRedacted = QazUnifiedToolBroker.redactSecrets(raw)
        val sharedRedacted = QazSecretRedactor.redact(raw)
        assertEquals("Android ToolBroker must match canonical shared KMP redactor byte-for-byte", sharedRedacted, brokerRedacted)
        assertFalse(brokerRedacted.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"))
        assertFalse(brokerRedacted.contains("xoxb-111111111111"))
        assertFalse(brokerRedacted.contains("github_pat_11QAZTEST"))
        assertFalse(brokerRedacted.contains("superPrivateClientSecret123"))
        assertFalse(brokerRedacted.contains("ABC123FAKEKEYMATERIAL4567890"))
        assertTrue(brokerRedacted.contains("clean_note=wave19_verified"))

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val (scorecard, markdown) = QazDiagnosticsBundleExporter.buildRedactedDiagnosticsMarkdown(
            context = context,
            extraNotes = raw,
        )
        val sharedScorecard = QazCapabilityTruthRegistry.computeWeightedReadinessScorecard()
        assertEquals(sharedScorecard.weightedPercent, scorecard.weightedPercent)
        assertFalse(markdown.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"))
        assertFalse(markdown.contains("xoxb-111111111111"))
        assertFalse(markdown.contains("github_pat_11QAZTEST"))
        assertFalse(markdown.contains("superPrivateClientSecret123"))
        assertFalse(markdown.contains("ABC123FAKEKEYMATERIAL4567890"))
        assertTrue(markdown.contains("clean_note=wave19_verified"))
        assertFalse(QazSecretRedactor.containsPotentialSecret(markdown))
    }

    @Test
    fun capabilityTruthRegistryReflectsSharedRedactorWithZeroUnverifiedL4Claims() {
        assertFalse(QazCapabilityTruthRegistry.hasUnverifiedL4Claims())
        val defensive = QazCapabilityTruthRegistry.findById("cap_defensive_lab")
        val release = QazCapabilityTruthRegistry.findById("cap_release_ci")
        assertTrue(defensive?.runtimeTruth?.contains("QazSecretRedactor") == true)
        assertTrue(release?.runtimeTruth?.contains("QazSecretRedactor") == true)
    }
}
