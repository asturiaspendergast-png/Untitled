package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazReleaseHardeningContractsTest {

    @Test
    fun phase11ReleaseHardeningAuditPassesWithHonestNonPromotedHardwareLanes() {
        val audit = QazReleaseHardeningEngine.runPhase11HardeningAudit()
        assertTrue("Phase 11 release hardening audit must pass", audit.allHardeningChecksPassed)
        assertEquals(6, audit.targetLanesCount)
        assertEquals(0, audit.falselyPromotedReleaseLanesCount)
        assertTrue(audit.honestSignOffGateEnforced)
        assertTrue(audit.sbomJsonGeneratedOk)
        assertTrue(audit.privacyAudit.passed)
        assertTrue(audit.lifecycleAudit.passed)
        assertTrue(audit.accessibilitySignOffPassed)
        assertTrue(audit.knownIssuesDisclosedCount >= 4)
        // Verify no un-installed platform claims RELEASE_VERIFIED prematurely
        assertTrue(QazReleaseHardeningEngine.DEFAULT_TARGET_MATRIX.none { it.currentTier == QazReleaseVerificationTier.RELEASE_VERIFIED })
    }

    @Test
    fun privacyAuditRejectsProhibitedCreatorAndBroadStoragePermissions() {
        val bad = QazReleaseHardeningEngine.auditPrivacyAndPermissions(
            declaredPermissions = listOf(
                "android.permission.INTERNET",
                "android.permission.REQUEST_INSTALL_PACKAGES",
                "android.permission.MANAGE_EXTERNAL_STORAGE",
            )
        )
        assertFalse(bad.passed)
        assertTrue(bad.prohibitedCreatorPermissionsFound.contains("android.permission.REQUEST_INSTALL_PACKAGES"))
        assertTrue(bad.sensitiveStoragePermissionsFound.contains("android.permission.MANAGE_EXTERNAL_STORAGE"))
    }

    @Test
    fun lifecycleGateBlocksVersionDowngradesAndSbomIsDeterministic() {
        val downgrade = QazReleaseHardeningEngine.auditLifecycleMigration(
            previousVersionCode = 29,
            currentVersionCode = 28,
        )
        assertFalse("Version downgrade must fail lifecycle gate", downgrade.passed)

        val sbom1 = QazReleaseHardeningEngine.generateDeterministicSbomJson("29.0", 29)
        val sbom2 = QazReleaseHardeningEngine.generateDeterministicSbomJson("29.0", 29)
        assertEquals("SBOM output must be byte-for-byte deterministic", sbom1, sbom2)
    }
}
