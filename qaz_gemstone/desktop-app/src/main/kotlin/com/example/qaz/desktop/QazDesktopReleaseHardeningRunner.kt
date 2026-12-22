package com.example.qaz.desktop

import com.example.qaz.contracts.QazReleaseHardeningAuditReport
import com.example.qaz.contracts.QazReleaseHardeningEngine
import com.example.qaz.contracts.QazReleaseVerificationTier
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 11 (`RV2.11`, P0-Rel) Desktop Release Hardening Runner.
 *
 * Generates and SHA-256-verifies a deterministic CycloneDX SBOM on disk, enforces the honest
 * `RELEASE_VERIFIED` hardware sign-off gate, and checks privacy/lifecycle/accessibility sign-off.
 */
data class QazDesktopPhase11SelfTestResult(
    val hardeningAudit: QazReleaseHardeningAuditReport,
    val sbomSha256Hex: String,
    val sbomDiskReproducible: Boolean,
    val zeroFalseReleaseVerifiedClaims: Boolean,
    val allPassed: Boolean,
    val summary: String,
)

class QazDesktopReleaseHardeningRunner {

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun runLivePhase11SelfTest(): QazDesktopPhase11SelfTestResult {
        val audit = QazReleaseHardeningEngine.runPhase11HardeningAudit()
        val tempDir = Files.createTempDirectory("qaz_phase11_sbom_").toFile()
        var sha1 = ""
        var reproducible = false
        try {
            val sbomA = QazReleaseHardeningEngine.generateDeterministicSbomJson("31.0", 31)
            val sbomB = QazReleaseHardeningEngine.generateDeterministicSbomJson("31.0", 31)
            val f1 = File(tempDir, "sbom_a.cdx.json").apply { writeText(sbomA, Charsets.UTF_8) }
            val f2 = File(tempDir, "sbom_b.cdx.json").apply { writeText(sbomB, Charsets.UTF_8) }
            sha1 = sha256Hex(f1.readBytes())
            val sha2 = sha256Hex(f2.readBytes())
            reproducible = sha1 == sha2 && sha1.length == 64
        } finally {
            tempDir.deleteRecursively()
        }

        val noFalseReleaseVerified = QazReleaseHardeningEngine.DEFAULT_TARGET_MATRIX.none {
            it.currentTier == QazReleaseVerificationTier.RELEASE_VERIFIED
        }
        val allOk = audit.allHardeningChecksPassed && reproducible && noFalseReleaseVerified
        return QazDesktopPhase11SelfTestResult(
            hardeningAudit = audit,
            sbomSha256Hex = sha1,
            sbomDiskReproducible = reproducible,
            zeroFalseReleaseVerifiedClaims = noFalseReleaseVerified,
            allPassed = allOk,
            summary = "lanes=${audit.targetLanesCount} | sbomSha=${sha1.take(12)}… (reproducible=$reproducible) | " +
                "privacy=${audit.privacyAudit.passed} | lifecycle=${audit.lifecycleAudit.passed} | " +
                "a11y=${audit.accessibilitySignOffPassed} | honestHwGate=$noFalseReleaseVerified",
        )
    }
}
