package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazDataClass
import com.example.qaz.engines.QazDatabaseSchemaAndRetentionCertifier
import com.example.qaz.engines.QazPackageTransactionOutcome
import com.example.qaz.engines.QazSyntheticDefensiveLab
import com.example.qaz.engines.QazVerifiedPackageTransactionEngine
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
class QazWave12SupplyChainLabAndDataGovernanceTest {

    @Test
    fun verifiedPackageUpgradeTamperRejectionRollbackAndCycloneDxSbomWorkEndToEnd() {
        val repoDir = createTempDirectory("qaz_wave12_repo_").toFile()
        try {
            val v1 = QazVerifiedPackageTransactionEngine.createSignedDescriptor(
                packageId = "qaz-sec-utils",
                version = "1.0.0",
                licenseSpdx = "Apache-2.0",
                sourceProvenance = "qaz-offline-verified",
                payloadContent = "def verify_sha():\n    return 'v1.0.0'\n",
            )
            val v2 = QazVerifiedPackageTransactionEngine.createSignedDescriptor(
                packageId = "qaz-sec-utils",
                version = "1.1.0",
                licenseSpdx = "Apache-2.0",
                sourceProvenance = "qaz-offline-verified",
                payloadContent = "def verify_sha():\n    return 'v1.1.0'\n",
            )
            val tampered = v2.copy(payloadContent = "print('tampered')")

            val r1 = QazVerifiedPackageTransactionEngine.installOrUpgrade(repoDir, v1)
            val r2 = QazVerifiedPackageTransactionEngine.installOrUpgrade(repoDir, v2)
            val rTamper = QazVerifiedPackageTransactionEngine.installOrUpgrade(repoDir, tampered)
            assertEquals(QazPackageTransactionOutcome.INSTALLED_VERIFIED, r1.outcome)
            assertEquals(QazPackageTransactionOutcome.UPGRADED_VERIFIED, r2.outcome)
            assertEquals(QazPackageTransactionOutcome.REJECTED_CHECKSUM_MISMATCH, rTamper.outcome)

            val sbomFile = QazVerifiedPackageTransactionEngine.exportCycloneDxSbom(repoDir)
            assertTrue(sbomFile.isFile)
            val sbomJson = sbomFile.readText()
            assertTrue(sbomJson.contains("\"bomFormat\": \"CycloneDX\""))
            assertTrue(sbomJson.contains("\"specVersion\": \"1.5\""))
            assertTrue(sbomJson.contains("qaz-sec-utils"))

            val rollback = QazVerifiedPackageTransactionEngine.rollbackToCachedVersion(
                repoRoot = repoDir,
                packageId = "qaz-sec-utils",
                targetVersion = "1.0.0",
            )
            assertEquals(QazPackageTransactionOutcome.ROLLED_BACK_VERIFIED, rollback.outcome)
            assertEquals("1.0.0", rollback.activeVersion)
        } finally {
            repoDir.deleteRecursively()
        }
    }

    @Test
    fun isolatedSyntheticDefensiveLabCompletesDetectRemediateRetestAndReset() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val labRoot = QazSyntheticDefensiveLab.resolveLabRoot(context)
        val result = QazSyntheticDefensiveLab.runFullDetectRemediateRetestCycle(labRoot)
        assertTrue("Expected initial findings in synthetic fixtures", result.initialFindingsCount >= 3)
        assertEquals(0, result.remediatedFindingsCount)
        assertEquals(3, result.appliedPatchesCount)
        assertTrue(result.resetVerified)
    }

    @Test
    fun dataGovernanceSchemaExportAndEphemeralPurgePreserveProtectedFiles() {
        val report = QazDatabaseSchemaAndRetentionCertifier.certifySchemaAndRetention()
        assertTrue(report.passed)
        assertEquals(2, report.schemaVersion)
        assertEquals(5, report.tableCount)
        assertTrue(report.migration1To2Verified)
        assertTrue(report.secretsIsolatedFromPlaintextTables)
        assertEquals(6, QazDataClass.entries.size)

        val tempDir = createTempDirectory("qaz_wave12_cache_").toFile()
        try {
            val exported = QazDatabaseSchemaAndRetentionCertifier.writeSchemaSnapshotFile(tempDir).getOrThrow()
            assertTrue(exported.isFile)
            assertEquals("qaz_db_schema_v2.json", exported.name)

            val dbFile = File(tempDir, "qaz_gemstone_workspace.db").apply { writeText("sqlite") }
            val backupFile = File(tempDir, "workspace.qazbackup").apply { writeText("backup") }
            val scratchFile = File(tempDir, "transient_render.tmp").apply { writeText("ephemeral-bytes") }

            val receipt = QazDatabaseSchemaAndRetentionCertifier.purgeEphemeralCaches(tempDir)
            assertEquals(1, receipt.deletedFiles)
            assertTrue(receipt.reclaimedBytes > 0L)
            assertEquals(3, receipt.preservedProtectedPaths) // qaz_db_schema_v2.json, .db, .qazbackup
            assertFalse(scratchFile.exists())
            assertTrue(dbFile.exists())
            assertTrue(backupFile.exists())
            assertTrue(exported.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
