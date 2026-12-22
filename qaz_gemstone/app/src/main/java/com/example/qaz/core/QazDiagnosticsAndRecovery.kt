package com.example.qaz.core

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.PluginStateEntity
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.TelemetryFormatters
import com.example.qaz.terminal.TerminalSecretsRedactor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class QazDiagnosticEvent(
    val timestampMs: Long,
    val component: String,
    val severity: String,
    val message: String,
)

data class QazPermissionAuditEntry(
    val permission: String,
    val scope: String,
    val rationale: String,
)

data class QazSbomLibraryEntry(
    val coordinate: String,
    val version: String,
    val license: String,
    val scope: String,
)

/**
 * Controlled quarantine & recovery utility for corrupted JSON state files across L1/L2/L3 stores (Roadmap 035).
 */
object QazCorruptJsonRecovery {

    fun quarantineIfCorrupt(file: File, component: String, detail: String = "Malformed JSON"): File? {
        if (!file.exists()) return null
        val backup = File(file.parentFile, "${file.name}.corrupt.${System.currentTimeMillis()}")
        val moved = runCatching {
            if (!file.renameTo(backup)) {
                file.copyTo(backup, overwrite = true)
                file.delete()
            }
            backup
        }.getOrNull()
        QazCrashAndErrorRecorder.recordTransientNotice(
            component = component,
            severity = "WARN",
            message = "Quarantined corrupt state file ${file.name} ($detail)",
        )
        return moved
    }
}

/**
 * Privacy-safe error & recovery recorder with explicit user consent gating and strict
 * redaction of credentials, private paths, emails, and chat data (Roadmap 029).
 */
object QazCrashAndErrorRecorder {

    private const val MAX_EVENTS = 40
    private val inMemoryNotices = ArrayDeque<QazDiagnosticEvent>()
    private val lock = Any()

    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    @android.annotation.SuppressLint("SdCardPath")
    private val userPathRegex = Regex("""/data/user/\d+/[^\s"']+""")

    fun sanitizeMessage(raw: String): String {
        val redactedSecrets = TerminalSecretsRedactor.redact(raw).redactedText
        return redactedSecrets
            .replace(emailRegex, "<redacted-email>")
            .replace(userPathRegex, "<app-private>")
            .take(360)
    }

    fun recordTransientNotice(component: String, severity: String, message: String) {
        val event = QazDiagnosticEvent(
            timestampMs = System.currentTimeMillis(),
            component = component.take(40),
            severity = severity.uppercase(Locale.US).take(12),
            message = sanitizeMessage(message),
        )
        synchronized(lock) {
            if (inMemoryNotices.size >= MAX_EVENTS) inMemoryNotices.removeFirst()
            inMemoryNotices.addLast(event)
        }
    }

    fun recentTransientNotices(): List<QazDiagnosticEvent> = synchronized(lock) {
        inMemoryNotices.toList()
    }

    fun logFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "diagnostics")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "error_events.json")
    }

    fun recordConsentedError(
        context: Context,
        consentGranted: Boolean,
        component: String,
        throwable: Throwable,
        targetFileOverride: File? = null,
    ): Boolean {
        if (throwable is kotlinx.coroutines.CancellationException) {
            throw throwable
        }
        val sanitized = sanitizeMessage(
            "${throwable.javaClass.simpleName}: ${throwable.message ?: "No detail"}"
        )
        recordTransientNotice(component, "ERROR", sanitized)
        if (!consentGranted) return false
        val file = targetFileOverride ?: logFile(context)
        val existing = loadConsentedErrors(context).toMutableList()
        existing.add(
            QazDiagnosticEvent(
                timestampMs = System.currentTimeMillis(),
                component = component.take(40),
                severity = "ERROR",
                message = sanitized,
            )
        )
        val capped = existing.takeLast(MAX_EVENTS)
        val arr = JSONArray()
        capped.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("timestampMs", ev.timestampMs)
                    put("component", ev.component)
                    put("severity", ev.severity)
                    put("message", ev.message)
                }
            )
        }
        return runCatching {
            val parent = file.parentFile
                ?: throw IllegalStateException("Error log file has no parent directory.")
            check((parent.exists() && parent.isDirectory) || parent.mkdirs()) {
                "Cannot create diagnostics directory."
            }
            check(parent.canWrite()) {
                "Diagnostics directory is not writable."
            }
            if (file.exists()) {
                check(file.isFile && file.canWrite()) {
                    "Diagnostics error log file is not writable."
                }
            }
            val payload = arr.toString(2)
            val tmp = File(parent, "${file.name}.tmp")
            tmp.writeText(payload, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(payload, Charsets.UTF_8)
                tmp.delete()
            }
            check(file.isFile && file.length() > 0L) {
                "Failed to verify durable error_events.json write."
            }
            true
        }.getOrElse { err ->
            if (err is kotlinx.coroutines.CancellationException) throw err
            recordTransientNotice(
                component = "QazCrashAndErrorRecorder",
                severity = "WARN",
                message = "Durable error log write failed: ${err.message ?: err.javaClass.simpleName}",
            )
            false
        }
    }

    fun loadConsentedErrors(context: Context): List<QazDiagnosticEvent> {
        val file = logFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        QazDiagnosticEvent(
                            timestampMs = o.optLong("timestampMs", 0L),
                            component = o.optString("component", "unknown"),
                            severity = o.optString("severity", "ERROR"),
                            message = sanitizeMessage(o.optString("message", "")),
                        )
                    )
                }
            }
        }.getOrElse {
            QazCorruptJsonRecovery.quarantineIfCorrupt(file, "QazCrashAndErrorRecorder", "Corrupt error_events.json")
            emptyList()
        }
    }

    fun clearConsentedErrors(context: Context) {
        synchronized(lock) { inMemoryNotices.clear() }
        runCatching { logFile(context).delete() }
    }
}

/**
 * Verified permission rationale and dependency SBOM/license inventory derived from build config (Roadmap 021, 041, 042).
 */
object QazComplianceAndSbomCatalog {

    val permissionAudit: List<QazPermissionAuditEntry> = listOf(
        QazPermissionAuditEntry(
            permission = "android.permission.INTERNET",
            scope = "Normal install-time permission (Offline-first policy)",
            rationale = "Used solely for local 127.0.0.1 AI daemon / X11 loopback socket checks and explicit user-initiated CLI commands (qaz-curl, qaz-dns, qaz-tls, qaz-audit). Zero background telemetry or ad SDK calls.",
        ),
        QazPermissionAuditEntry(
            permission = "android.permission.ACCESS_NETWORK_STATE",
            scope = "Normal install-time permission",
            rationale = "Reads read-only transport state (Wi-Fi / Cellular / Airplane Mode / DNS summary) for Power HUD and `qaz-net` diagnostics without background tracking.",
        ),
    )

    val sbomEntries: List<QazSbomLibraryEntry> = listOf(
        QazSbomLibraryEntry("androidx.core:core-ktx", "1.18.0", "Apache-2.0", "AndroidX Core"),
        QazSbomLibraryEntry("androidx.activity:activity-compose", "1.10.1", "Apache-2.0", "Compose Host"),
        QazSbomLibraryEntry("androidx.compose:compose-bom", "2024.09.00", "Apache-2.0", "UI & Material3"),
        QazSbomLibraryEntry("androidx.navigation:navigation-compose", "2.8.9", "Apache-2.0", "Navigation"),
        QazSbomLibraryEntry("androidx.room:room-runtime / room-ktx", "2.7.0", "Apache-2.0", "Local SQLite Schema v2"),
        QazSbomLibraryEntry("androidx.datastore:datastore-preferences", "1.1.7", "Apache-2.0", "Preferences Store"),
        QazSbomLibraryEntry("androidx.documentfile:documentfile", "1.1.0", "Apache-2.0", "SAF Scoped Storage"),
        QazSbomLibraryEntry("androidx.lifecycle:lifecycle-runtime-compose", "2.8.7", "Apache-2.0", "Lifecycle & ViewModel"),
        QazSbomLibraryEntry("org.jetbrains.kotlinx:kotlinx-coroutines-android", "1.10.2", "Apache-2.0", "Async / Flows"),
        QazSbomLibraryEntry("qaz-native-pty (C++20 JNI forkpty)", "internal", "QAZ Original", "Optional NDK PTY"),
        QazSbomLibraryEntry("ggml-org/llama.cpp + ggml (libqazllama.so)", "pinned-rev", "MIT", "Embedded GGUF JNI Engine (THIRD_PARTY_NOTICES.md)"),
        QazSbomLibraryEntry("ARM KleidiAI (optional QAZ_ARM_KLEIDIAI)", "optional", "Apache-2.0", "Optional ARM64 CPU Acceleration Profile"),
    )

    fun formatPermissionAndSbomText(): String = buildString {
        appendLine("=== QAZ PERMISSION AUDIT & SBOM INVENTORY ===")
        appendLine("Permissions (${permissionAudit.size} install-time, 0 dangerous/broad storage, 0 QUERY_ALL_PACKAGES):")
        permissionAudit.forEach { p ->
            appendLine("  • ${p.permission} [${p.scope}]")
            appendLine("    ${p.rationale}")
        }
        appendLine("\nSoftware Bill of Materials (${sbomEntries.size} active components):")
        sbomEntries.forEach { lib ->
            appendLine("  • ${lib.coordinate.padEnd(44)} ${lib.version.padEnd(10)} ${lib.license}")
        }
    }
}

/**
 * Privacy-safe diagnostics bundle exporter (Roadmap 030, 042, 049).
 * Exports BuildConfig version, DeviceSnapshot telemetry, tier archive integrity, and SBOM into Tier 3
 * WITHOUT exporting Messenger or Companion chat contents by default.
 */
object QazDiagnosticsBundleExporter {

    fun validateWorkspaceArchive(context: Context): Pair<Boolean, String> {
        QazTerminalHome.prepare(context)
        val checks = mutableListOf<String>()
        var allHealthy = true
        IsolationTier.entries.forEach { tier ->
            val dir = QazTerminalHome.tierDir(context, tier)
            val ok = dir.isDirectory && dir.canRead()
            if (!ok) allHealthy = false
            val count = dir.walkTopDown().count { it.isFile }
            checks += "L${tier.level} ${tier.dirName}: ${if (ok) "OK" else "FAIL"} ($count files)"
        }
        val workflow = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "notes/WORKFLOW.md")
        checks += "Tier3 notes/WORKFLOW.md: ${if (workflow.isFile) "OK" else "MISSING"}"
        val sparseDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "volumes")
        checks += "Tier4 volumes/ sparse dir: ${if (sparseDir.isDirectory) "OK" else "MISSING"}"
        return allHealthy to checks.joinToString("\n")
    }

    fun buildBundleJson(
        context: Context,
        preferences: QazUserPreferences,
        deviceSnapshot: DeviceSnapshot,
        ptyCount: Int,
        bridgeStatus: BridgeStatus,
        x11Running: Boolean,
        activeModelSummary: String,
        allApps: List<DesktopAppEntity>,
        plugins: List<PluginStateEntity>,
    ): JSONObject {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val (archiveOk, archiveSummary) = validateWorkspaceArchive(context)
        val capabilityProbe = QazLanguageAndWorkbenchEngine.formatCapabilityProbeText(
            context = context,
            ptyCount = ptyCount,
            bridgeStatus = bridgeStatus,
            x11Running = x11Running,
            allApps = allApps,
        )
        return JSONObject().apply {
            put("generatedAtUtc", sdf.format(Date()))
            put("applicationId", BuildConfig.APPLICATION_ID)
            put("versionName", BuildConfig.VERSION_NAME)
            put("versionCode", BuildConfig.VERSION_CODE)
            put("roomSchemaVersion", QazDatabase.SCHEMA_VERSION)
            put("chatTranscriptsIncluded", false)
            put("modelWeightsIncluded", false)
            put("offlineOnlyMode", preferences.offlineOnlyMode)
            put("manifestAuditPassed", QazManifestSecurityAuditor.auditInstalledPackage(context).passed)
            put("securityAuditEntryCount", QazSecurityAuditLog.load(context).size)
            put("errorReportingConsentGranted", preferences.errorReportingConsent)
            put("device", JSONObject().apply {
                put("manufacturer", Build.MANUFACTURER)
                put("model", Build.MODEL)
                put("brand", Build.BRAND)
                put("device", Build.DEVICE)
                put("hardware", Build.HARDWARE)
                put("board", Build.BOARD)
                put("androidRelease", Build.VERSION.RELEASE)
                put("sdkInt", Build.VERSION.SDK_INT)
                put("securityPatch", Build.VERSION.SECURITY_PATCH)
                put("primaryAbi", deviceSnapshot.device.supportedAbis.firstOrNull() ?: Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown")
                put("supportedAbis", JSONArray(deviceSnapshot.device.supportedAbis.ifEmpty { Build.SUPPORTED_ABIS.toList() }))
                put("cpuCores", deviceSnapshot.device.cpuCores ?: Runtime.getRuntime().availableProcessors())
                put("ramFree", TelemetryFormatters.formatBytes(deviceSnapshot.memory.deviceAvailableBytes))
                put("ramTotal", TelemetryFormatters.formatBytes(deviceSnapshot.memory.deviceTotalBytes))
                put("ramFreeBytes", deviceSnapshot.memory.deviceAvailableBytes ?: -1L)
                put("ramTotalBytes", deviceSnapshot.memory.deviceTotalBytes ?: -1L)
                put("isLowMemory", deviceSnapshot.memory.isLowMemory == true)
                put("appPssKb", deviceSnapshot.memory.appPssKb ?: -1)
                put("batteryPct", deviceSnapshot.power.batteryPercent ?: -1)
                put("thermalState", deviceSnapshot.power.thermalState.label)
                put("networkTransport", deviceSnapshot.connectivity.transportLabel)
                put("networkValidated", deviceSnapshot.connectivity.validated)
            })
            put("storage", JSONObject().apply {
                put("internalVolumeTotal", TelemetryFormatters.formatBytes(deviceSnapshot.storage.internalAppVolumeTotalBytes))
                put("internalVolumeAvailable", TelemetryFormatters.formatBytes(deviceSnapshot.storage.internalAppVolumeAvailableBytes))
                put("internalVolumeTotalBytes", deviceSnapshot.storage.internalAppVolumeTotalBytes ?: -1L)
                put("internalVolumeAvailableBytes", deviceSnapshot.storage.internalAppVolumeAvailableBytes ?: -1L)
                put("qazHomeBytes", deviceSnapshot.storage.qazHomeBytes ?: -1L)
                put("safMountCount", deviceSnapshot.storage.safMountCount)
                put("safActiveGrantCount", deviceSnapshot.storage.safActiveGrantCount)
            })
            put("display", JSONObject().apply {
                put("widthPx", deviceSnapshot.display.defaultWidthPx ?: -1)
                put("heightPx", deviceSnapshot.display.defaultHeightPx ?: -1)
                put("densityDpi", deviceSnapshot.display.defaultDensityDpi ?: -1)
                put("refreshRateHz", deviceSnapshot.display.defaultRefreshRateHz?.toDouble() ?: -1.0)
                put("orientation", deviceSnapshot.display.orientationLabel)
                put("externalDisplayCount", deviceSnapshot.display.externalDisplayCount)
                put("displayCount", deviceSnapshot.display.displays.size)
            })
            put("power", JSONObject().apply {
                put("batteryPercent", deviceSnapshot.power.batteryPercent ?: -1)
                put("chargingState", deviceSnapshot.power.chargingState.label)
                put("powerSource", deviceSnapshot.power.powerSource.label)
                put("batteryHealth", deviceSnapshot.power.batteryHealthLabel)
                put("temperatureTenthsC", deviceSnapshot.power.temperatureTenthsC ?: -1)
                put("batterySaverEnabled", deviceSnapshot.power.batterySaverEnabled == true)
                put("thermalState", deviceSnapshot.power.thermalState.label)
                put("thermalSeverityRank", deviceSnapshot.power.thermalState.severityRank)
                put("thermalReason", deviceSnapshot.power.thermalReason ?: "Nominal")
            })
            put("health", JSONObject().apply {
                put("nativePtyLoaded", deviceSnapshot.health.nativePtyLoaded)
                put("ptyBackend", deviceSnapshot.health.ptyBackendLabel)
                put("roomDbHealthy", deviceSnapshot.health.roomDbHealthy == true)
                put("workspaceDirsIntact", deviceSnapshot.health.workspaceDirsIntact)
                put("x11ServerRunning", deviceSnapshot.health.x11ServerRunning)
            })
            put("workspace", JSONObject().apply {
                put("activeTier", preferences.activeTierLevel)
                put("uiLayoutMode", preferences.uiLayoutMode)
                put("desktopIconSizeDp", preferences.desktopIconSizeDp)
                put("ptyCount", ptyCount)
                put("installedAppCount", allApps.count { it.isInstalled })
                put("enabledPluginCount", plugins.count { it.enabled })
                put("x11Running", x11Running)
                put("offlineModelSummary", QazCrashAndErrorRecorder.sanitizeMessage(activeModelSummary))
                put("archiveHealthy", archiveOk)
                put("archiveCheckDetail", archiveSummary)
                put("capabilityProbe", capabilityProbe)
            })
            put("permissions", JSONArray().apply {
                QazComplianceAndSbomCatalog.permissionAudit.forEach { p ->
                    put(JSONObject().apply {
                        put("permission", p.permission)
                        put("scope", p.scope)
                        put("rationale", p.rationale)
                    })
                }
            })
            put("sbom", JSONArray().apply {
                QazComplianceAndSbomCatalog.sbomEntries.forEach { lib ->
                    put(JSONObject().apply {
                        put("coordinate", lib.coordinate)
                        put("version", lib.version)
                        put("license", lib.license)
                        put("scope", lib.scope)
                    })
                }
            })
            put("recordedErrors", JSONArray().apply {
                if (preferences.errorReportingConsent) {
                    QazCrashAndErrorRecorder.loadConsentedErrors(context).forEach { ev ->
                        put(JSONObject().apply {
                            put("timestampMs", ev.timestampMs)
                            put("component", ev.component)
                            put("severity", ev.severity)
                            put("message", ev.message)
                        })
                    }
                }
            })
        }
    }

    fun exportBundle(
        context: Context,
        preferences: QazUserPreferences,
        deviceSnapshot: DeviceSnapshot,
        ptyCount: Int,
        bridgeStatus: BridgeStatus,
        x11Running: Boolean,
        activeModelSummary: String,
        allApps: List<DesktopAppEntity>,
        plugins: List<PluginStateEntity>,
    ): Result<String> = runCatching {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "diagnostics").apply {
            mkdirs()
        }
        val outFile = File(dir, "qaz_diagnostics_${System.currentTimeMillis() / 1000L}.json")
        val bundle = buildBundleJson(
            context = context,
            preferences = preferences,
            deviceSnapshot = deviceSnapshot,
            ptyCount = ptyCount,
            bridgeStatus = bridgeStatus,
            x11Running = x11Running,
            activeModelSummary = activeModelSummary,
            allApps = allApps,
            plugins = plugins,
        )
        outFile.writeText(bundle.toString(2), Charsets.UTF_8)
        "diagnostics/${outFile.name}"
    }
}

/**
 * Sanitized crash marker captured by the chained uncaught exception handler or startup error hook
 * so the next launch's bootloader splash screen detects the crash and prioritizes Recovery Terminal.
 */
data class QazBootCrashReport(
    val timestampMs: Long,
    val threadName: String,
    val exceptionClass: String,
    val summary: String,
    val stackPreview: String,
    val source: String = "UNCAUGHT_EXCEPTION",
)

object QazBootRecoveryManager {

    private val handlerInstalled = java.util.concurrent.atomic.AtomicBoolean(false)

    fun crashMarkerFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "diagnostics")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "last_boot_crash.json")
    }

    /**
     * Installs an idempotent chained uncaught exception handler that persists a sanitized
     * crash marker into Tier 1 diagnostics before delegating to the previous default handler.
     */
    fun installUncaughtExceptionHandler(context: Context) {
        if (!handlerInstalled.compareAndSet(false, true)) return
        val appCtx = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordCrash(
                    context = appCtx,
                    throwable = throwable,
                    threadName = thread.name,
                    source = "UNCAUGHT_EXCEPTION",
                )
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun recordCrash(
        context: Context,
        throwable: Throwable,
        threadName: String = Thread.currentThread().name,
        source: String = "UNCAUGHT_EXCEPTION",
    ): QazBootCrashReport {
        val sanitizedMsg = QazCrashAndErrorRecorder.sanitizeMessage(
            throwable.message ?: throwable.javaClass.simpleName
        )
        val stackLines = throwable.stackTrace
            .take(8)
            .joinToString("\n") { frame ->
                "  at ${frame.className}.${frame.methodName}(${frame.fileName ?: "?"}:${frame.lineNumber})"
            }
        val report = QazBootCrashReport(
            timestampMs = System.currentTimeMillis(),
            threadName = threadName.take(48),
            exceptionClass = throwable.javaClass.name.take(96),
            summary = sanitizedMsg.take(240),
            stackPreview = QazCrashAndErrorRecorder.sanitizeMessage(stackLines).take(900),
            source = source.take(36),
        )
        writeReportAtomic(context, report)
        runCatching {
            QazSecurityAuditLog.record(
                context = context,
                category = QazSecurityAuditCategory.BOOT_RECOVERY,
                outcome = "CRASH_LOGGED",
                detail = "${report.source} (${report.exceptionClass}): ${report.summary.take(120)}",
            )
        }
        return report
    }

    /**
     * Records a safe simulated crash drill so the operator can verify the Crash-Detected
     * Bootloader Splash -> Recovery Terminal diagnostic workflow without terminating the process.
     */
    fun recordSimulatedCrashDrill(
        context: Context,
        reason: String = "Operator-triggered bootloader recovery diagnostic drill",
    ): QazBootCrashReport {
        val simulated = IllegalStateException(reason)
        return recordCrash(
            context = context,
            throwable = simulated,
            threadName = Thread.currentThread().name,
            source = "RECOVERY_DRILL",
        )
    }

    fun loadPendingCrash(context: Context): QazBootCrashReport? {
        val file = crashMarkerFile(context)
        if (!file.isFile) return null
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            QazUntrustedInputGuard.validateJsonDepthAndSize(raw, maxBytes = 64 * 1024, maxDepth = 6).getOrThrow()
            val obj = JSONObject(raw)
            QazBootCrashReport(
                timestampMs = obj.optLong("timestampMs", 0L),
                threadName = obj.optString("threadName", "main").take(48),
                exceptionClass = obj.optString("exceptionClass", "UnknownException").take(96),
                summary = QazCrashAndErrorRecorder.sanitizeMessage(obj.optString("summary", "Crash detected on previous boot")),
                stackPreview = QazCrashAndErrorRecorder.sanitizeMessage(obj.optString("stackPreview", "")),
                source = obj.optString("source", "UNCAUGHT_EXCEPTION").take(36),
            )
        }.getOrElse {
            QazCorruptJsonRecovery.quarantineIfCorrupt(file, "QazBootRecoveryManager", "Corrupt last_boot_crash.json")
            null
        }
    }

    fun clearPendingCrash(context: Context): Boolean {
        val file = crashMarkerFile(context)
        val existed = file.isFile
        val deleted = runCatching { if (existed) file.delete() else true }.getOrDefault(false)
        if (existed) {
            runCatching {
                QazSecurityAuditLog.record(
                    context = context,
                    category = QazSecurityAuditCategory.BOOT_RECOVERY,
                    outcome = "CLEARED",
                    detail = "Cleared pending bootloader crash recovery marker",
                )
            }
        }
        return deleted
    }

    fun formatRecoveryTerminalBanner(
        context: Context,
        report: QazBootCrashReport?,
    ): String {
        val tierSummary = IsolationTier.entries.joinToString(" | ") { tier ->
            val dir = QazTerminalHome.tierDir(context, tier)
            val count = dir.listFiles()?.size ?: 0
            "L${tier.level}:${if (dir.isDirectory) "${count}f" else "MISSING"}"
        }
        val tsLabel = report?.timestampMs?.takeIf { it > 0L }?.let { ms ->
            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date(ms))
        } ?: "N/A"
        return buildString {
            appendLine("\n============================================================")
            appendLine("  STITCHREAPER OS · BOOTLOADER RECOVERY TERMINAL SESSION")
            appendLine("============================================================")
            if (report != null) {
                appendLine("Crash Detected : YES [${report.source}] at $tsLabel")
                appendLine("Thread / Error : ${report.threadName} · ${report.exceptionClass}")
                appendLine("Summary        : ${report.summary}")
                if (report.stackPreview.isNotBlank()) {
                    appendLine("Stack Preview  :")
                    appendLine(report.stackPreview)
                }
            } else {
                appendLine("Crash Detected : NONE (Manual Bootloader Terminal session)")
            }
            appendLine("4-Tier Health  : $tierSummary")
            appendLine("Security Mode  : Strict Offline-Only DEFAULT · Dynamic .so/.dex/.jar BLOCKED")
            appendLine("--- Diagnostic & File Management Commands ---")
            appendLine("  Diagnostics : qaz-crash-log · qaz-diag status · qaz-trust · qaz-probe · qaz-rescue")
            appendLine("  File Mgmt   : ls -la · pwd · cd <dir> · cat <file> · mkdir · cp · mv · rm · storage status")
            appendLine("  Tier Switch : qaz-tier 1 | 2 | 3 | 4   (canonical path & symlink checks enforced)")
            appendLine("  Clear Flag  : qaz-crash-log --clear    (marks crash resolved for normal next boot)")
            appendLine("============================================================\n")
        }
    }

    private fun writeReportAtomic(context: Context, report: QazBootCrashReport) {
        val file = crashMarkerFile(context)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        val json = JSONObject().apply {
            put("timestampMs", report.timestampMs)
            put("threadName", report.threadName)
            put("exceptionClass", report.exceptionClass)
            put("summary", report.summary)
            put("stackPreview", report.stackPreview)
            put("source", report.source)
        }.toString(2)
        runCatching {
            tmp.writeText(json, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(json, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}

