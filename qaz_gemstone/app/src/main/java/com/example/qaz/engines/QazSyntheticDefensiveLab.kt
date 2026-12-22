package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.model.IsolationTier
import java.io.File

data class QazDefensiveLabExercise(
    val id: String,
    val relativePath: String,
    val title: String,
    val expectedRuleId: String,
    val vulnerableContent: String,
    val remediatedContent: String,
)

data class QazDefensiveLabRunResult(
    val labRoot: File,
    val manifestId: String,
    val initialFindingsCount: Int,
    val remediatedFindingsCount: Int,
    val appliedPatchesCount: Int,
    val resetVerified: Boolean,
    val summary: String,
)

/**
 * Wave 7 Defensive Security — Isolated Local Synthetic Defensive Lab (CY-03).
 *
 * Seeds explicitly watermarked synthetic vulnerable fixtures inside app-private Tier 4
 * (`defensive_lab_fixtures/`), verifies detection via [QazDefensiveScopeEngine], applies
 * reviewable fixes via [QazPatchDiffAndUndoEngine], re-scans to confirm remediation, and
 * supports deterministic 1-tap reset back to clean initial fixtures.
 */
object QazSyntheticDefensiveLab {

    const val LAB_DIR_NAME: String = "defensive_lab_fixtures"

    private val exercises: List<QazDefensiveLabExercise> = listOf(
        QazDefensiveLabExercise(
            id = "lab_01_secret",
            relativePath = "fixture_01_config.py",
            title = "Hardcoded Credential Remediation",
            expectedRuleId = "SEC-SECRET-001",
            vulnerableContent = buildString {
                appendLine("# SYNTHETIC TRAINING FIXTURE — NOT PRODUCTION DATA")
                append("api")
                append("_key = \"SYNTHETIC_TRAINING_")
                appendLine("DEMO_0000123456\"")
                appendLine("print(\"config loaded\")")
            },
            remediatedContent = buildString {
                appendLine("# SYNTHETIC TRAINING FIXTURE — REMEDIATED")
                appendLine("import os")
                appendLine("service_token = os.environ.get(\"QAZ_DEMO_SERVICE_TOKEN\", \"\")")
                appendLine("print(\"config loaded safely\")")
            },
        ),
        QazDefensiveLabExercise(
            id = "lab_02_cleartext",
            relativePath = "fixture_02_endpoint.json",
            title = "Cleartext HTTP Transport Hardening",
            expectedRuleId = "SEC-CLEARTEXT-003",
            vulnerableContent = """
                {
                  "notice": "SYNTHETIC TRAINING FIXTURE — NOT PRODUCTION DATA",
                  "endpoint": "http://synthetic-training.example.invalid/v1/status"
                }
            """.trimIndent() + "\n",
            remediatedContent = """
                {
                  "notice": "SYNTHETIC TRAINING FIXTURE — REMEDIATED",
                  "endpoint": "https://synthetic-training.example.invalid/v1/status"
                }
            """.trimIndent() + "\n",
        ),
        QazDefensiveLabExercise(
            id = "lab_03_manifest",
            relativePath = "fixture_03_sample_manifest.xml",
            title = "Android Manifest Hardening Flags",
            expectedRuleId = "SEC-MANIFEST-005",
            vulnerableContent = """
                <!-- SYNTHETIC TRAINING FIXTURE — NOT PRODUCTION DATA -->
                <application android:debuggable="true" android:allowBackup="true" />
            """.trimIndent() + "\n",
            remediatedContent = """
                <!-- SYNTHETIC TRAINING FIXTURE — REMEDIATED -->
                <application android:debuggable="false" android:allowBackup="false" />
            """.trimIndent() + "\n",
        ),
    )

    fun listExercises(): List<QazDefensiveLabExercise> = exercises

    fun resolveLabRoot(context: Context): File {
        val tier4 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        return File(tier4, LAB_DIR_NAME).apply { mkdirs() }
    }

    /**
     * Resets the isolated synthetic lab directory cleanly and seeds all vulnerable training fixtures.
     */
    fun resetLabFixtures(labRoot: File): List<File> {
        if (labRoot.exists()) {
            labRoot.listFiles()?.forEach { it.deleteRecursively() }
        }
        labRoot.mkdirs()
        return exercises.map { ex ->
            File(labRoot, ex.relativePath).apply {
                parentFile?.mkdirs()
                writeText(ex.vulnerableContent, Charsets.UTF_8)
            }
        }
    }

    /**
     * Runs an isolated detect -> staged patch remediation -> retest cycle on synthetic fixtures.
     */
    fun runFullDetectRemediateRetestCycle(
        labRoot: File,
        resetAfterVerification: Boolean = true,
    ): QazDefensiveLabRunResult {
        resetLabFixtures(labRoot)
        val manifest = QazDefensiveScopeEngine.createManifest(
            workspaceId = "qaz_synthetic_defensive_lab",
            authorizedRoots = listOf(labRoot),
        )
        val initialScan = QazDefensiveScopeEngine.runStaticHardeningScan(manifest, labRoot)

        var applied = 0
        exercises.forEach { ex ->
            val patch = QazPatchDiffAndUndoEngine.stagePatch(
                workspaceRoot = labRoot,
                relativePath = ex.relativePath,
                proposedContent = ex.remediatedContent,
                rationale = "Synthetic defensive lab remediation for ${ex.expectedRuleId}",
            ).getOrThrow()
            QazPatchDiffAndUndoEngine.applyApprovedPatch(
                workspaceRoot = labRoot,
                patch = patch,
                userApproved = true,
            ).getOrThrow()
            applied++
        }

        val postScan = QazDefensiveScopeEngine.runStaticHardeningScan(manifest, labRoot)

        var resetOk = false
        if (resetAfterVerification) {
            resetLabFixtures(labRoot)
            val afterResetScan = QazDefensiveScopeEngine.runStaticHardeningScan(manifest, labRoot)
            resetOk = afterResetScan.findings.size == initialScan.findings.size
        }

        val summary = "Synthetic Lab (${manifest.manifestId.takeLast(6)}): " +
            "${initialScan.findings.size} finding(s) -> $applied patch(es) -> ${postScan.findings.size} remaining" +
            if (resetAfterVerification) " · Reset=${if (resetOk) "OK" else "DRIFT"}" else ""

        return QazDefensiveLabRunResult(
            labRoot = labRoot,
            manifestId = manifest.manifestId,
            initialFindingsCount = initialScan.findings.size,
            remediatedFindingsCount = postScan.findings.size,
            appliedPatchesCount = applied,
            resetVerified = resetOk,
            summary = summary,
        )
    }
}
