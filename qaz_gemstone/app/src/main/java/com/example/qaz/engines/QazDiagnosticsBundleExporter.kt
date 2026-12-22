package com.example.qaz.engines

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import com.example.qaz.companion.QazAiResourceAndThermalGuard
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.contracts.QazReleaseHardeningAuditReport
import com.example.qaz.contracts.QazReleaseHardeningEngine
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.model.IsolationTier
import java.io.File

data class QazReadinessScoreDimension(
    val name: String,
    val weight: Int,
    val scoreOutOf5: Int,
    val evidenceNote: String,
)

data class QazWeightedReadinessScorecard(
    val dimensions: List<QazReadinessScoreDimension>,
    val weightedPercent: Int,
)

data class QazDiagnosticsExportResult(
    val outputFile: File,
    val scorecard: QazWeightedReadinessScorecard,
    val redactedMarkdown: String,
)

data class QazSbomAndHardeningExportResult(
    val outputFile: File,
    val sbomJson: String,
    val auditReport: QazReleaseHardeningAuditReport,
)

/**
 * Wave 9 Observability & Transparency — Privacy-Preserving Offline Diagnostics Bundle Exporter
 * & Weighted Readiness Scorecard (OPS-01, Global Standard §21).
 *
 * Computes readiness scores directly from [QazCapabilityTruthRegistry] proof levels (never hype)
 * and runs [QazUnifiedToolBroker.redactSecrets] over the entire bundle before writing locally.
 */
object QazDiagnosticsBundleExporter {

    fun computeWeightedReadinessScorecard(): QazWeightedReadinessScorecard {
        val shared = QazCapabilityTruthRegistry.computeWeightedReadinessScorecard()
        return QazWeightedReadinessScorecard(
            dimensions = shared.dimensions.map { d ->
                QazReadinessScoreDimension(
                    name = d.name,
                    weight = d.weight,
                    scoreOutOf5 = d.scoreOutOf5,
                    evidenceNote = d.evidenceNote,
                )
            },
            weightedPercent = shared.weightedPercent,
        )
    }

    fun buildRedactedDiagnosticsMarkdown(
        context: Context,
        adaptivePlan: QazAdaptiveLayoutPlan? = null,
        extraNotes: String? = null,
    ): Pair<QazWeightedReadinessScorecard, String> {
        val scorecard = computeWeightedReadinessScorecard()
        val exec = QazExecutionSessionManager.snapshot()
        val ai = QazAiResourceAndThermalGuard.inspectDeviceResources(context)
        val safGrants = QazWorkspaceIdentityRegistry.auditPersistedSafGrants(context)
        val ideMatrix = QazIdeToolchainAndTestRunner.languageCapabilityMatrix()

        val dbCert = QazDatabaseSchemaAndRetentionCertifier.certifySchemaAndRetention()
        val a11yAudit = QazAccessibilityAndPseudoLocaleEngine.runAccessibilityAndLocaleAudit()

        val raw = buildString {
            appendLine("# QAZ GEMSTONE Offline Diagnostics Bundle")
            appendLine("- Build: `${BuildConfig.CANONICAL_VERSION_NAME}` (`versionName=${BuildConfig.VERSION_NAME}`, `versionCode=${BuildConfig.VERSION_CODE}`)")
            appendLine("- Telemetry Mode: **Offline Local Export Only** (zero automatic upload)")
            appendLine("- Capability Truth Summary: ${QazCapabilityTruthRegistry.summaryLine()}")
            appendLine("- Weighted Readiness Score: **${scorecard.weightedPercent}%** (evidence-derived from L0–L4 proof levels)")
            appendLine()
            appendLine("## 1. Weighted Readiness Scorecard (§21)")
            scorecard.dimensions.forEach { d ->
                appendLine("- **${d.name}** (weight ${d.weight}): `${d.scoreOutOf5}/5` — ${d.evidenceNote}")
            }
            appendLine()
            appendLine("## 2. Execution & Sandbox Runtime Truth")
            appendLine("- Active Terminal Backend: `${exec.activeBackend.displayLabel}`")
            appendLine("- Open Sessions: `${exec.openSessionCount}` · Active Tasks: `${exec.runningTaskCount}` · Pending AI Tool Approvals: `${QazUnifiedToolBroker.pendingCount()}`")
            appendLine("- Boundary: ${exec.sandboxNotice}")
            appendLine()
            appendLine("## 3. AI Resource & Thermal Guard")
            appendLine("- Available RAM: `${ai.availableRamMb} MB` / `${ai.totalRamMb} MB` (lowMemory=${ai.lowMemoryFlag})")
            appendLine("- Thermal Status: `${ai.thermalState.label}`")
            appendLine("- Embedded Native Llama (`libqazllama.so`): `${if (ai.nativeLlamaAvailable) "ACTIVE" else "NOT BUNDLED"}` · Device ABIs: `${ai.deviceAbis.joinToString(", ")}`")
            appendLine()
            if (adaptivePlan != null) {
                appendLine("## 4. Adaptive Display Controller")
                appendLine("- Decision: `${adaptivePlan.layoutRationale}`")
                appendLine()
            }
            appendLine("## 5. IDE Language Toolchain Matrix")
            ideMatrix.forEach { row ->
                appendLine("- **${row.displayName}**: `${row.runtimeProviderLabel}` (localExec=${row.canExecuteLocally}, lsp=${row.hasLspServer}, dap=${row.hasDapDebugger})")
            }
            appendLine()
            appendLine("## 6. Persisted SAF Grants Health")
            appendLine("- Total Persisted Grants: `${safGrants.size}` · Readable Now: `${safGrants.count { it.readableNow }}` · Revoked/Unreadable: `${safGrants.count { !it.readableNow }}`")
            appendLine()
            appendLine("## 7. Room Database Schema & Retention Certification (DB-01)")
            appendLine("- Database: `${dbCert.databaseName}` v`${dbCert.schemaVersion}` (${dbCert.tableCount} tables) · SHA-256: `${dbCert.schemaSha256Hex.take(16)}` · Passed: `${dbCert.passed}`")
            appendLine("- Non-Destructive `MIGRATION_1_2`: `${dbCert.migration1To2Verified}` · Secrets Isolated From Plaintext DB: `${dbCert.secretsIsolatedFromPlaintextTables}`")
            appendLine()
            appendLine("## 8. Accessibility & Pseudo-Localization Audit (UX-03)")
            appendLine("- Passed: `${a11yAudit.passedCount}/${a11yAudit.totalCount}` · Min Touch Target: `${a11yAudit.minTouchTargetDp}dp` · Font Scale: `${a11yAudit.supportedFontScaleRange}` · Shortcuts: `${a11yAudit.keyboardShortcutCount}`")
            if (!extraNotes.isNullOrBlank()) {
                appendLine()
                appendLine("## 9. Operator Notes")
                appendLine(extraNotes)
            }
        }
        val redacted = QazUnifiedToolBroker.redactSecrets(raw)
        return scorecard to redacted
    }

    fun exportToTier4Diagnostics(
        context: Context,
        adaptivePlan: QazAdaptiveLayoutPlan? = null,
        extraNotes: String? = null,
        fileName: String = "qaz_diagnostics_report.md",
    ): Result<QazDiagnosticsExportResult> = runCatching {
        val (scorecard, redactedMd) = buildRedactedDiagnosticsMarkdown(context, adaptivePlan, extraNotes)
        val tier4 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "qaz_diagnostics_report.md" }
        val outFile = File(tier4, "diagnostics/$safeName").apply { parentFile?.mkdirs() }
        outFile.writeText(redactedMd)
        QazDiagnosticsExportResult(
            outputFile = outFile,
            scorecard = scorecard,
            redactedMarkdown = redactedMd,
        )
    }

    @Suppress("DEPRECATION")
    fun readDeclaredAppPermissions(context: Context): List<String> = runCatching {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
            )
        } else {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        }
        pkgInfo.requestedPermissions?.toList().orEmpty()
    }.getOrDefault(listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE"))

    fun exportDeterministicSbomAndPolicyAudit(
        context: Context,
        fileName: String = "qaz_android_cyclonedx_sbom.json",
    ): Result<QazSbomAndHardeningExportResult> = runCatching {
        val declaredPermissions = readDeclaredAppPermissions(context)
        val vc = BuildConfig.VERSION_CODE
        val audit = QazReleaseHardeningEngine.runPhase11HardeningAudit(
            declaredPermissions = declaredPermissions,
            allowBackupDisabled = true,
            previousVersionCode = (vc - 1).coerceAtLeast(28),
            currentVersionCode = vc,
            appVersionName = BuildConfig.VERSION_NAME,
        )
        val sbomJson = QazUnifiedToolBroker.redactSecrets(
            QazReleaseHardeningEngine.generateDeterministicSbomJson(
                appVersionName = BuildConfig.VERSION_NAME,
                appVersionCode = vc,
            ),
        )
        val tier4 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "qaz_android_cyclonedx_sbom.json" }
        val outFile = File(tier4, "diagnostics/$safeName").apply { parentFile?.mkdirs() }
        outFile.writeText(sbomJson)
        QazSbomAndHardeningExportResult(
            outputFile = outFile,
            sbomJson = sbomJson,
            auditReport = audit,
        )
    }
}
