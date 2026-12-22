package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazSecretRedactorAndScorecardTest {

    @Test
    fun redactsAllSupportedSecretClassesAndPreservesBenignText() {
        val sample = buildString {
            appendLine("operator=qaz_engineer")
            appendLine("api_key=superSecretKeyValue123456")
            appendLine("client_secret: MyClientSecret_987654321")
            appendLine("Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.payload.sig123456")
            appendLine("google=AIzaSyA1234567890abcdefghijklmnopqrs")
            appendLine("gh=ghp_1234567890abcdef1234567890abcdef")
            appendLine("ghpat=github_pat_11ABCDEF1234567890_xyz9876543210abcdef")
            appendLine("openai=sk-ant-api03-abcdefghijklmnop123456")
            appendLine("slack=xoxb-123456789012-123456789012-abcdefghij123456")
            appendLine("aws=AKIAIOSFODNN7EXAMPLE")
            appendLine("-----BEGIN PRIVATE KEY-----")
            appendLine("MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQDummyKeyMaterial")
            appendLine("-----END PRIVATE KEY-----")
            appendLine("status=healthy version=31.0")
        }

        assertTrue("Sample containing credentials must be detected", QazSecretRedactor.containsPotentialSecret(sample))

        val redacted = QazSecretRedactor.redact(sample)
        assertFalse(redacted.contains("superSecretKeyValue123456"))
        assertFalse(redacted.contains("MyClientSecret_987654321"))
        assertFalse(redacted.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"))
        assertFalse(redacted.contains("AIzaSyA1234567890"))
        assertFalse(redacted.contains("ghp_1234567890abcdef"))
        assertFalse(redacted.contains("github_pat_11ABCDEF"))
        assertFalse(redacted.contains("sk-ant-api03-"))
        assertFalse(redacted.contains("xoxb-123456789012"))
        assertFalse(redacted.contains("AKIAIOSFODNN7EXAMPLE"))
        assertFalse(redacted.contains("MIIEvQIBADANBgkqhkiG9w0"))
        assertTrue(redacted.contains("Bearer ${QazSecretRedactor.REDACTED_PLACEHOLDER}"))
        assertTrue(redacted.contains("api_key=[REDACTED]"))
        assertTrue(redacted.contains("client_secret=[REDACTED]"))
        assertTrue(redacted.contains("operator=qaz_engineer"))
        assertTrue(redacted.contains("status=healthy version=31.0"))
        assertFalse("Already redacted output must not trigger false positive", QazSecretRedactor.containsPotentialSecret(redacted))
    }

    @Test
    fun leavesCleanDiagnosticsAndEmptyStringsUntouched() {
        val benign = "QAZ GEMSTONE 31.0 · /system/bin/sh · 48dp touch targets verified"
        assertEquals(benign, QazSecretRedactor.redact(benign))
        assertFalse(QazSecretRedactor.containsPotentialSecret(benign))
        assertEquals("", QazSecretRedactor.redact(""))
        assertFalse(QazSecretRedactor.containsPotentialSecret(""))
    }

    @Test
    fun sharedWeightedReadinessScorecardHasZeroUnverifiedL4ClaimsAndSumsTo100Weight() {
        assertFalse("No entry may claim L4_CERTIFIED without physical hardware sign-off", QazCapabilityTruthRegistry.hasUnverifiedL4Claims())

        val scorecard = QazCapabilityTruthRegistry.computeWeightedReadinessScorecard()
        assertEquals(8, scorecard.dimensions.size)
        assertEquals(100, scorecard.dimensions.sumOf { it.weight })
        assertTrue("Weighted readiness percent must be in realistic L2-L3 range", scorecard.weightedPercent in 60..85)

        val summary = QazCapabilityTruthRegistry.formatWeightedReadinessSummary(scorecard)
        assertTrue(summary.contains("Weighted Readiness Score: ${scorecard.weightedPercent}%"))
        assertTrue(summary.contains("zero L4 claims"))

        val defaultHardening = QazReleaseHardeningEngine.runPhase11HardeningAudit()
        assertTrue(defaultHardening.allHardeningChecksPassed)
        assertEquals(31, defaultHardening.lifecycleAudit.currentVersionCode)
    }
}
