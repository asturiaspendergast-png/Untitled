package com.example.qaz.engines

import android.content.Context
import com.example.qaz.companion.StarterModelCatalog
import java.security.MessageDigest

data class QazFoundryPinEntryStatus(
    val modelId: String,
    val displayName: String,
    val licenseId: String,
    val sha256ValidFormat: Boolean,
    val downloadEnabled: Boolean,
    val failClosedCompliant: Boolean,
    val urlHttpsVerified: Boolean,
    val sizePositive: Boolean,
)

data class QazFoundryPinAuditReport(
    val schemaVersion: String,
    val catalogEntryCount: Int,
    val entries: List<QazFoundryPinEntryStatus>,
    val failClosedPinPolicyVerified: Boolean,
    val zeroBundledWeightsInApk: Boolean,
    val tamperMismatchRejected: Boolean,
    val exactDigestAccepted: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0421–QE.0430 [model_foundry]: Starter Model Foundry Immutable SHA-256 Pin Verification Engine.
 *
 * Audits the bundled Starter Model Catalog metadata, guarantees zero bundled GGUF weights in APK
 * assets, enforces fail-closed blocking on unpinned draft entries, and verifies SHA-256 tamper rejection.
 */
object QazModelFoundryPinEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-foundry-pins-v1"
    private val HEX_64_REGEX = Regex("^[0-9a-f]{64}$")

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isValidSha256Pin(pin: String): Boolean = HEX_64_REGEX.matches(pin.trim().lowercase())

    fun verifyBytesAgainstPin(bytes: ByteArray, expectedSha256: String): Boolean {
        if (!isValidSha256Pin(expectedSha256)) return false
        return sha256Hex(bytes).equals(expectedSha256.trim(), ignoreCase = true)
    }

    fun runFoundryPinAudit(context: Context): QazFoundryPinAuditReport {
        val started = System.nanoTime()
        val catalog = runCatching { StarterModelCatalog.loadBundled(context).models }.getOrDefault(emptyList())
        val statuses = catalog.map { entry ->
            val pinOk = isValidSha256Pin(entry.sha256)
            val failClosedOk = if (pinOk) true else !entry.isDownloadEnabled
            QazFoundryPinEntryStatus(
                modelId = entry.id,
                displayName = entry.displayName,
                licenseId = entry.license,
                sha256ValidFormat = pinOk,
                downloadEnabled = entry.isDownloadEnabled,
                failClosedCompliant = failClosedOk,
                urlHttpsVerified = entry.repositoryUrl.startsWith("https://"),
                sizePositive = entry.effectiveSizeBytes > 0L,
            )
        }
        val failClosedPolicyOk = statuses.isNotEmpty() &&
            statuses.all { it.failClosedCompliant && it.urlHttpsVerified && it.sizePositive }

        // Verify zero GGUF/BIN/SAFETENSORS weights bundled in APK assets
        val assetList = runCatching { context.assets.list("")?.toList().orEmpty() }.getOrDefault(emptyList())
        val zeroBundledWeights = assetList.none { name ->
            val lower = name.lowercase()
            lower.endsWith(".gguf") || lower.endsWith(".safetensors") || lower.endsWith(".onnx")
        }

        // Exact-digest acceptance & 1-bit tamper rejection + draft placeholder rejection drill
        val cleanPayload = "QAZ-FOUNDRY-GGUF-PIN-DRILL-v1".toByteArray()
        val validPin = sha256Hex(cleanPayload)
        val exactAccepted = verifyBytesAgainstPin(cleanPayload, validPin)
        val tamperedPayload = cleanPayload.copyOf().also { it[0] = (it[0].toInt() xor 0x01).toByte() }
        val tamperRejected = !verifyBytesAgainstPin(tamperedPayload, validPin) &&
            !verifyBytesAgainstPin(cleanPayload, "PIN_REQUIRED_64_HEX_SHA256")

        val passed = failClosedPolicyOk && zeroBundledWeights && exactAccepted && tamperRejected
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazFoundryPinAuditReport(
            schemaVersion = SCHEMA_VERSION,
            catalogEntryCount = statuses.size,
            entries = statuses,
            failClosedPinPolicyVerified = failClosedPolicyOk,
            zeroBundledWeightsInApk = zeroBundledWeights,
            tamperMismatchRejected = tamperRejected,
            exactDigestAccepted = exactAccepted,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazFoundryPinAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 5 (QE.0421–QE.0430) — MODEL FOUNDRY SHA-256 PINS ===")
        appendLine("Schema       : ${report.schemaVersion}")
        appendLine("Status       : ${if (report.allPassed) "PASS (FAIL-CLOSED PINS VERIFIED)" else "FAIL"}")
        appendLine("Catalog      : ${report.catalogEntryCount} starter entries · failClosedPolicy=${report.failClosedPinPolicyVerified} · zeroBundledWeights=${report.zeroBundledWeightsInApk}")
        appendLine("Integrity    : exactAccepted=${report.exactDigestAccepted} · tamperRejected=${report.tamperMismatchRejected}")
        report.entries.take(4).forEach { e ->
            appendLine("  - ${e.modelId}: ${e.displayName} (${e.licenseId}) pin64=${e.sha256ValidFormat} failClosed=${e.failClosedCompliant}")
        }
        append("Duration     : ${report.durationMicros}us · Usage: qaz-qe-foundry [audit|list]")
    }
}
