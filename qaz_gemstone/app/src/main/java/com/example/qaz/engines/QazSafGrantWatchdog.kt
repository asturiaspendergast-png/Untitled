package com.example.qaz.engines

import android.content.Context
import com.example.qaz.data.VolumeMountEntity

enum class QazSafMountHealthStatus(val badgeLabel: String) {
    HEALTHY("GRANT ACTIVE"),
    STALE_OR_REVOKED("STALE / REVOKED"),
    READ_ONLY_DEGRADED("READ-ONLY DEGRADED"),
    NON_SAF_INTERNAL("INTERNAL TIER"),
}

data class QazSafMountAuditItem(
    val mountId: String,
    val label: String,
    val targetTier: Int,
    val uriOrPath: String,
    val expectedReadOnly: Boolean,
    val status: QazSafMountHealthStatus,
    val detail: String,
    val needsRegrant: Boolean,
)

data class QazSafWatchdogReport(
    val checkedSafCount: Int,
    val healthyCount: Int,
    val staleCount: Int,
    val degradedCount: Int,
    val items: List<QazSafMountAuditItem>,
    val summary: String,
) {
    val hasIssues: Boolean get() = staleCount > 0 || degradedCount > 0
}

/**
 * Qphase 14: SAF Grant Health Watchdog & 1-Tap Stale-URI Re-Grant Flow.
 *
 * Inspects persisted SAF URI permissions (`contentResolver.persistedUriPermissions`) against
 * recorded `VolumeMountEntity` mounts without requiring any broad storage permissions.
 * Surfaces stale, revoked, or downgraded SAF mounts so DualFiles can offer 1-tap guided re-grant.
 */
object QazSafGrantWatchdog {

    /**
     * Pure deterministic evaluator suitable for both live Android runtime and unit tests.
     *
     * @param mounts Recorded volume mounts from Room (`VolumeMountEntity`).
     * @param persistedPermissions Map of persisted URI string -> `Pair(isReadPermission, isWritePermission)`.
     */
    fun evaluateMounts(
        mounts: List<VolumeMountEntity>,
        persistedPermissions: Map<String, Pair<Boolean, Boolean>>,
    ): QazSafWatchdogReport {
        val safItems = mutableListOf<QazSafMountAuditItem>()
        var healthy = 0
        var stale = 0
        var degraded = 0

        mounts.forEach { mount ->
            val isSaf = mount.sourceType.equals("SAF", ignoreCase = true) ||
                mount.uriOrPath.startsWith("content://")
            if (!isSaf) {
                safItems += QazSafMountAuditItem(
                    mountId = mount.mountId,
                    label = mount.label,
                    targetTier = mount.targetTier,
                    uriOrPath = mount.uriOrPath,
                    expectedReadOnly = mount.readOnly,
                    status = QazSafMountHealthStatus.NON_SAF_INTERNAL,
                    detail = "App-sandboxed local mount (no SAF grant needed).",
                    needsRegrant = false,
                )
                return@forEach
            }

            val perm = persistedPermissions[mount.uriOrPath]
            when {
                perm == null || !perm.first -> {
                    stale++
                    safItems += QazSafMountAuditItem(
                        mountId = mount.mountId,
                        label = mount.label,
                        targetTier = mount.targetTier,
                        uriOrPath = mount.uriOrPath,
                        expectedReadOnly = mount.readOnly,
                        status = QazSafMountHealthStatus.STALE_OR_REVOKED,
                        detail = "Android SAF grant missing or revoked — tap Re-Grant Folder to restore access without data loss.",
                        needsRegrant = true,
                    )
                }
                !mount.readOnly && !perm.second -> {
                    degraded++
                    safItems += QazSafMountAuditItem(
                        mountId = mount.mountId,
                        label = mount.label,
                        targetTier = mount.targetTier,
                        uriOrPath = mount.uriOrPath,
                        expectedReadOnly = mount.readOnly,
                        status = QazSafMountHealthStatus.READ_ONLY_DEGRADED,
                        detail = "Write permission lost on R/W SAF mount — currently readable only. Tap Re-Grant to restore writes.",
                        needsRegrant = true,
                    )
                }
                else -> {
                    healthy++
                    safItems += QazSafMountAuditItem(
                        mountId = mount.mountId,
                        label = mount.label,
                        targetTier = mount.targetTier,
                        uriOrPath = mount.uriOrPath,
                        expectedReadOnly = mount.readOnly,
                        status = QazSafMountHealthStatus.HEALTHY,
                        detail = if (perm.second) "Persisted R/W SAF grant verified." else "Persisted Read-Only SAF grant verified.",
                        needsRegrant = false,
                    )
                }
            }
        }

        val checkedSaf = healthy + stale + degraded
        val summary = when {
            checkedSaf == 0 -> "No external SAF folders mounted yet (app-private L1–L4 tiers active)."
            stale == 0 && degraded == 0 -> "All $checkedSaf SAF folder grant(s) healthy."
            else -> "$stale stale/revoked, $degraded read-only degraded out of $checkedSaf SAF mount(s) — 1-tap Re-Grant ready."
        }

        return QazSafWatchdogReport(
            checkedSafCount = checkedSaf,
            healthyCount = healthy,
            staleCount = stale,
            degradedCount = degraded,
            items = safItems,
            summary = summary,
        )
    }

    fun auditLiveMounts(
        context: Context,
        mounts: List<VolumeMountEntity>,
    ): QazSafWatchdogReport {
        val persistedMap = runCatching {
            context.contentResolver.persistedUriPermissions.associate { perm ->
                perm.uri.toString() to (perm.isReadPermission to perm.isWritePermission)
            }
        }.getOrDefault(emptyMap())

        val report = evaluateMounts(mounts, persistedMap)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "saf_watchdog_audit",
            summary = report.summary,
            outcome = if (report.hasIssues) "WARN" else "OK",
        )
        return report
    }

    fun formatWatchdogReport(report: QazSafWatchdogReport): String = buildString {
        appendLine("=== QAZ SAF GRANT HEALTH WATCHDOG (Qphase 14 · Zero Broad Permissions) ===")
        appendLine("Checked: ${report.checkedSafCount} SAF mount(s) · Healthy: ${report.healthyCount} · Stale: ${report.staleCount} · Degraded: ${report.degradedCount}")
        appendLine("Summary: ${report.summary}")
        if (report.items.isNotEmpty()) {
            report.items.forEach { item ->
                val flag = if (item.needsRegrant) "[RE-GRANT NEEDED]" else "[OK]"
                appendLine("  $flag L${item.targetTier} ${item.label} (${item.status.badgeLabel}) — ${item.detail}")
            }
        }
        append("Usage: qaz-saf [status | audit]")
    }
}
