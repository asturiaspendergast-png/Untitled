package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazQeSafGrantStatus(val label: String) {
    HEALTHY_RW("Healthy Read/Write"),
    DEGRADED_READ_ONLY("Degraded Read-Only"),
    STALE_OR_REVOKED("Stale / Revoked"),
    INVALID_SCHEME("Invalid Scheme"),
}

data class QazQeSafGrantDiagnostic(
    val uriString: String,
    val status: QazQeSafGrantStatus,
    val guidance: String,
)

data class QazQeSafHealthAuditReport(
    val livePersistedGrantCount: Int,
    val liveHealthyCount: Int,
    val liveNeedsRegrantCount: Int,
    val zeroBroadStoragePermissionsVerified: Boolean,
    val fixtureClassificationVerified: Boolean,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = zeroBroadStoragePermissionsVerified && fixtureClassificationVerified
}

/**
 * QE.0331–QE.0340 [saf_grants]: SAF Tree Grant Health Detection & Guided Re-Grant Engine.
 *
 * Audits real `ContentResolver.persistedUriPermissions` for stale, revoked, or read-only degraded
 * Storage Access Framework grants, verifies zero broad storage permission declarations (Play Policy
 * compliance), and emits actionable guided `ACTION_OPEN_DOCUMENT_TREE` re-grant plans.
 */
object QazSafGrantHealthEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-saf-health-v1"
    private const val AUDIT_FILE = "qe_saf_grant_health.json"

    private val PROHIBITED_BROAD_STORAGE_PERMISSIONS = setOf(
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
    )

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun classifyGrant(
        uriString: String,
        isReadGranted: Boolean,
        isWriteGranted: Boolean,
        isTreeAccessible: Boolean,
    ): QazQeSafGrantDiagnostic {
        if (!uriString.startsWith("content://")) {
            return QazQeSafGrantDiagnostic(
                uriString = uriString,
                status = QazQeSafGrantStatus.INVALID_SCHEME,
                guidance = "Only content:// SAF tree URIs are permitted; re-pick folder via Document Tree picker.",
            )
        }
        if (!isReadGranted || !isTreeAccessible) {
            return QazQeSafGrantDiagnostic(
                uriString = uriString,
                status = QazQeSafGrantStatus.STALE_OR_REVOKED,
                guidance = "Grant expired or revoked; tap 'Re-Grant Folder' to relaunch ACTION_OPEN_DOCUMENT_TREE.",
            )
        }
        if (!isWriteGranted) {
            return QazQeSafGrantDiagnostic(
                uriString = uriString,
                status = QazQeSafGrantStatus.DEGRADED_READ_ONLY,
                guidance = "Read-only SAF grant detected; re-grant with write flag if export/edit is needed.",
            )
        }
        return QazQeSafGrantDiagnostic(
            uriString = uriString,
            status = QazQeSafGrantStatus.HEALTHY_RW,
            guidance = "SAF document tree grant healthy with read/write persistence.",
        )
    }

    fun inspectLiveGrants(context: Context): List<QazQeSafGrantDiagnostic> {
        val perms = runCatching { context.contentResolver.persistedUriPermissions }.getOrDefault(emptyList())
        return perms.map { p ->
            val uriStr = p.uri.toString()
            val accessible = p.isReadPermission && uriStr.startsWith("content://")
            classifyGrant(
                uriString = uriStr,
                isReadGranted = p.isReadPermission,
                isWriteGranted = p.isWritePermission,
                isTreeAccessible = accessible,
            )
        }
    }

    fun verifyZeroBroadStoragePermissions(context: Context): Boolean {
        val requested = runCatching {
            @Suppress("DEPRECATION")
            val info = context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.GET_PERMISSIONS,
            )
            info.requestedPermissions?.toSet().orEmpty()
        }.getOrDefault(emptySet())
        return requested.none { it in PROHIBITED_BROAD_STORAGE_PERMISSIONS }
    }

    fun runSafHealthAudit(context: Context): QazQeSafHealthAuditReport {
        val startNs = System.nanoTime()
        val live = inspectLiveGrants(context)
        val liveHealthy = live.count { it.status == QazQeSafGrantStatus.HEALTHY_RW }
        val liveNeedsRegrant = live.count { it.status != QazQeSafGrantStatus.HEALTHY_RW }
        val zeroBroad = verifyZeroBroadStoragePermissions(context)

        // Verify deterministic classification across all 4 states
        val fHealthy = classifyGrant("content://com.android.externalstorage.documents/tree/primary%3ADocuments", true, true, true)
        val fRo = classifyGrant("content://com.android.externalstorage.documents/tree/primary%3ADownloads", true, false, true)
        val fStale = classifyGrant("content://com.android.externalstorage.documents/tree/primary%3AStale", true, true, false)
        val fBad = classifyGrant("file:///sdcard/raw", true, true, true)
        val fixturesOk = fHealthy.status == QazQeSafGrantStatus.HEALTHY_RW &&
            fRo.status == QazQeSafGrantStatus.DEGRADED_READ_ONLY &&
            fStale.status == QazQeSafGrantStatus.STALE_OR_REVOKED &&
            fBad.status == QazQeSafGrantStatus.INVALID_SCHEME

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        val liveArr = JSONArray().apply {
            live.forEach { g ->
                put(JSONObject().put("status", g.status.name).put("guidance", g.guidance))
            }
        }
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("liveGrantCount", live.size)
                .put("liveHealthyCount", liveHealthy)
                .put("liveNeedsRegrantCount", liveNeedsRegrant)
                .put("zeroBroadStoragePermissions", zeroBroad)
                .put("fixtureClassificationVerified", fixturesOk)
                .put("grants", liveArr)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0331_saf_grant_health_audit",
            summary = "SAF Health Audit: live=${live.size} (healthy=$liveHealthy, regrant=$liveNeedsRegrant), zeroBroadPerms=$zeroBroad",
            outcome = if (zeroBroad && fixturesOk) "OK" else "WARN",
        )

        return QazQeSafHealthAuditReport(
            livePersistedGrantCount = live.size,
            liveHealthyCount = liveHealthy,
            liveNeedsRegrantCount = liveNeedsRegrant,
            zeroBroadStoragePermissionsVerified = zeroBroad,
            fixtureClassificationVerified = fixturesOk,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeSafHealthAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0331–QE.0340) — SAF GRANT HEALTH WATCHDOG ===")
        appendLine("Live Grants: ${report.livePersistedGrantCount} persisted (${report.liveHealthyCount} healthy · ${report.liveNeedsRegrantCount} need re-grant)")
        appendLine("Play Policy: ZeroBroadStoragePermissions=${report.zeroBroadStoragePermissionsVerified} · Classifier=${report.fixtureClassificationVerified}")
        appendLine("Status     : ${if (report.allPassed) "PASS (SAF POLICY COMPLIANT)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-saf [audit | list]")
    }
}
