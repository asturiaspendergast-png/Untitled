package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazReleaseHardeningEngine
import com.example.qaz.contracts.QazSecretRedactor
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave20CrossPlatformSbomPolicyAndTouchTargetTest {

    @Test
    fun androidSbomExportIsDeterministicMatchesSharedContractAndPassesLivePolicyAudit() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val first = QazDiagnosticsBundleExporter.exportDeterministicSbomAndPolicyAudit(
            context = context,
            fileName = "wave20_sbom_a.json",
        ).getOrThrow()
        val second = QazDiagnosticsBundleExporter.exportDeterministicSbomAndPolicyAudit(
            context = context,
            fileName = "wave20_sbom_b.json",
        ).getOrThrow()

        assertTrue(first.outputFile.isFile)
        assertTrue(second.outputFile.isFile)
        assertEquals("SBOM JSON must be deterministic across repeated exports", first.sbomJson, second.sbomJson)

        val expectedSharedSbom = QazReleaseHardeningEngine.generateDeterministicSbomJson(
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
        )
        assertEquals(expectedSharedSbom, first.sbomJson)
        assertTrue(first.sbomJson.contains("\"bomFormat\":\"CycloneDX\""))
        assertTrue(first.sbomJson.contains("\"zeroBundledWeights\":true"))
        assertFalse(QazSecretRedactor.containsPotentialSecret(first.sbomJson))

        val report = first.auditReport
        assertTrue("All Play/hardening checks must pass on live Android manifest", report.allHardeningChecksPassed)
        assertEquals(0, report.falselyPromotedReleaseLanesCount)
        assertTrue(report.privacyAudit.prohibitedCreatorPermissionsFound.isEmpty())
        assertTrue(report.privacyAudit.sensitiveStoragePermissionsFound.isEmpty())
        assertTrue(report.lifecycleAudit.monotonicUpgradeValid)
        assertTrue(report.accessibilitySignOffPassed)
    }
}
