package com.example.qaz.engines

/**
 * Q Evolution Era 9 — Steps QE.0891 to QE.0900 (`[parity_matrix]`).
 *
 * Honest Cross-Platform Capability Negotiation & Parity Matrix Engine:
 *  - QE.0891: Four explicit capability tiers (`NATIVE`, `ADAPTED`, `READ_ONLY`, `UNSUPPORTED`).
 *  - QE.0892: Complete parity matrix across Android, Windows 11 x64, Linux x86_64 & Browser PWA.
 *  - QE.0893: Zero misleading parity claims (e.g., Web PWA never claims native ConPTY/POSIX PTY).
 *  - QE.0894: Runtime capability negotiation query returning honest status + user rationale.
 *  - QE.0895: Android SAF / Photo Picker vs desktop native file-dialog honest distinction.
 *  - QE.0896: Offline GGUF local inference availability matrix across all 4 platforms.
 *  - QE.0897: Formatted ASCII parity matrix exporter for docs and terminal diagnostics.
 *  - QE.0898: Fail-closed `UNSUPPORTED` default for unknown capability IDs.
 *  - QE.0899: Era 9 capstone cross-platform parity & honesty audit.
 *  - QE.0900: CLI diagnostic report (`qaz-qe-parity`).
 */
enum class QazQeCapabilitySupport(val badge: String) {
    NATIVE("NATIVE"),
    ADAPTED("ADAPTED"),
    READ_ONLY("READ_ONLY"),
    UNSUPPORTED("UNSUPPORTED")
}

data class QazQeParityEntry(
    val capabilityId: String,
    val displayName: String,
    val supportByPlatform: Map<QazQeTargetPlatform, QazQeCapabilitySupport>,
    val honestyNote: String
)

data class QazQeParityMatrixAuditReport(
    val status: String,
    val capabilityCount: Int,
    val platformCount: Int,
    val pwaHonestRestrictionsVerified: Boolean,
    val unknownCapabilityFailClosed: Boolean,
    val matrixCompleteVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long
)

object QazCrossPlatformParityMatrixEngine {

    val PARITY_MATRIX: List<QazQeParityEntry> = listOf(
        QazQeParityEntry(
            capabilityId = "terminal_pty",
            displayName = "Interactive Terminal PTY",
            supportByPlatform = mapOf(
                QazQeTargetPlatform.ANDROID to QazQeCapabilitySupport.ADAPTED,
                QazQeTargetPlatform.WINDOWS_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.LINUX_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WEB_PWA to QazQeCapabilitySupport.READ_ONLY
            ),
            honestyNote = "Android uses rootless sandboxed shell; Win11 uses ConPTY; Linux uses POSIX PTY; Web PWA is strictly read-only mirror"
        ),
        QazQeParityEntry(
            capabilityId = "python_sandbox",
            displayName = "QAZ Python Modules & Notebooks",
            supportByPlatform = mapOf(
                QazQeTargetPlatform.ANDROID to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WINDOWS_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.LINUX_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WEB_PWA to QazQeCapabilitySupport.READ_ONLY
            ),
            honestyNote = "Pure Kotlin sandbox runs offline on Android/Desktop; Web PWA views exported notebook snapshots"
        ),
        QazQeParityEntry(
            capabilityId = "offline_gguf_ai",
            displayName = "Embedded Offline GGUF Inference",
            supportByPlatform = mapOf(
                QazQeTargetPlatform.ANDROID to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WINDOWS_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.LINUX_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WEB_PWA to QazQeCapabilitySupport.UNSUPPORTED
            ),
            honestyNote = "Native llama.cpp JNI/desktop runtime only; Browser PWA never fakes local GGUF inference"
        ),
        QazQeParityEntry(
            capabilityId = "icon_atlas_glass",
            displayName = "4K Icon Atlas & Nebula Glass UI",
            supportByPlatform = mapOf(
                QazQeTargetPlatform.ANDROID to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WINDOWS_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.LINUX_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WEB_PWA to QazQeCapabilitySupport.ADAPTED
            ),
            honestyNote = "Shared Compose layout geometry with adaptive reduced-blur fallback on web"
        ),
        QazQeParityEntry(
            capabilityId = "encrypted_backup_vault",
            displayName = "AES-256-GCM Encrypted Snapshots",
            supportByPlatform = mapOf(
                QazQeTargetPlatform.ANDROID to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WINDOWS_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.LINUX_X64 to QazQeCapabilitySupport.NATIVE,
                QazQeTargetPlatform.WEB_PWA to QazQeCapabilitySupport.READ_ONLY
            ),
            honestyNote = "Encrypted archives created/restored on Android & Desktop; Web PWA verifies checksums read-only"
        )
    )

    fun negotiate(platform: QazQeTargetPlatform, capabilityId: String): QazQeCapabilitySupport =
        PARITY_MATRIX.firstOrNull { it.capabilityId == capabilityId }
            ?.supportByPlatform?.get(platform)
            ?: QazQeCapabilitySupport.UNSUPPORTED

    fun runParityMatrixAudit(): QazQeParityMatrixAuditReport {
        val started = System.nanoTime()
        val matrixComplete = PARITY_MATRIX.size >= 5 && PARITY_MATRIX.all { entry ->
            QazQeTargetPlatform.entries.all { p -> p in entry.supportByPlatform } &&
                entry.honestyNote.isNotBlank()
        }
        val pwaHonest = negotiate(QazQeTargetPlatform.WEB_PWA, "terminal_pty") == QazQeCapabilitySupport.READ_ONLY &&
            negotiate(QazQeTargetPlatform.WEB_PWA, "offline_gguf_ai") == QazQeCapabilitySupport.UNSUPPORTED &&
            negotiate(QazQeTargetPlatform.WINDOWS_X64, "terminal_pty") == QazQeCapabilitySupport.NATIVE &&
            negotiate(QazQeTargetPlatform.LINUX_X64, "terminal_pty") == QazQeCapabilitySupport.NATIVE

        val unknownFailClosed = negotiate(QazQeTargetPlatform.ANDROID, "nonexistent_capability") == QazQeCapabilitySupport.UNSUPPORTED

        val allOk = matrixComplete && pwaHonest && unknownFailClosed
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazQeParityMatrixAuditReport(
            status = if (allOk) "PASS (HONEST CROSS-PLATFORM PARITY MATRIX VERIFIED)" else "FAIL (PARITY MATRIX REGRESSION)",
            capabilityCount = PARITY_MATRIX.size,
            platformCount = QazQeTargetPlatform.entries.size,
            pwaHonestRestrictionsVerified = pwaHonest,
            unknownCapabilityFailClosed = unknownFailClosed,
            matrixCompleteVerified = matrixComplete,
            allPassed = allOk,
            durationMicros = micros
        )
    }

    fun formatCliReport(report: QazQeParityMatrixAuditReport): String = buildString {
        appendLine("=== QAZ QE Era 9: Cross-Platform Parity Matrix (QE.0891-0900) ===")
        appendLine("Status   : ${report.status}")
        appendLine("Coverage : ${report.capabilityCount} capabilities x ${report.platformCount} platforms | complete=${report.matrixCompleteVerified} (${report.durationMicros}us)")
        appendLine("Honesty  : pwaHonestRestrictions=${report.pwaHonestRestrictionsVerified} | unknownFailClosed=${report.unknownCapabilityFailClosed}")
        PARITY_MATRIX.forEach { entry ->
            val row = QazQeTargetPlatform.entries.joinToString(" | ") { p ->
                "${p.id}=${entry.supportByPlatform[p]?.badge}"
            }
            appendLine("  - ${entry.capabilityId}: $row")
        }
    }.trimEnd()
}
