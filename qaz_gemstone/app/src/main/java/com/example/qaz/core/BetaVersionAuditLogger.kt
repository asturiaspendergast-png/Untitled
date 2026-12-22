package com.example.qaz.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Canonical Beta version audit status outcomes (Phase 9A — Tasks 161–171).
 */
enum class BetaVersionAuditStatus(val badgeLabel: String) {
    MATCH("MATCH"),
    VERSION_NAME_MISMATCH("VERSION_NAME_MISMATCH"),
    VERSION_CODE_MISMATCH("VERSION_CODE_MISMATCH"),
    MANIFEST_MISMATCH("MANIFEST_MISMATCH"),
    UPGRADE_DETECTED("UPGRADE_DETECTED"),
    AUDIT_ERROR("AUDIT_ERROR"),
}

/**
 * Immutable version verification audit entry persisted as one JSON Line in
 * `files/version-audit/version-checks.jsonl`.
 * Strictly excludes user prompts, chat transcripts, model weights, file paths, or secrets.
 */
data class BetaVersionAuditRecord(
    val timestampUtc: String,
    val status: BetaVersionAuditStatus,
    val expectedVersionName: String,
    val expectedVersionCode: Long,
    val installedVersionName: String,
    val installedVersionCode: Long,
    val manifestVersionName: String? = null,
    val manifestVersionCode: Long? = null,
    val priorInstalledVersionName: String? = null,
    val priorInstalledVersionCode: Long? = null,
    val applicationId: String = BuildConfig.APPLICATION_ID,
    val displayBetaVersion: String = BuildConfig.CANONICAL_VERSION_NAME,
    val buildType: String = BuildConfig.BUILD_TYPE,
    val releaseOrdinal: Int = BuildConfig.BETA_RELEASE_ORDINAL,
    val sourceRevision: String? = null,
    val reason: String = "startup_check",
) {
    fun toJsonLine(): String = JSONObject()
        .put("timestampUtc", timestampUtc)
        .put("status", status.name)
        .put("applicationId", applicationId.take(96))
        .put("displayBetaVersion", displayBetaVersion.take(64))
        .put("expectedVersionName", expectedVersionName.take(64))
        .put("expectedVersionCode", expectedVersionCode)
        .put("installedVersionName", installedVersionName.take(64))
        .put("installedVersionCode", installedVersionCode)
        .put("manifestVersionName", manifestVersionName?.take(64) ?: JSONObject.NULL)
        .put("manifestVersionCode", manifestVersionCode ?: JSONObject.NULL)
        .put("priorInstalledVersionName", priorInstalledVersionName?.take(64) ?: JSONObject.NULL)
        .put("priorInstalledVersionCode", priorInstalledVersionCode ?: JSONObject.NULL)
        .put("buildType", buildType.take(24))
        .put("releaseOrdinal", releaseOrdinal)
        .put("sourceRevision", sourceRevision?.take(64) ?: JSONObject.NULL)
        .put("reason", reason.take(120))
        .toString()

    companion object {
        fun fromJsonLine(line: String): BetaVersionAuditRecord? = runCatching {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return null
            val obj = JSONObject(trimmed)
            val statusName = obj.optString("status", BetaVersionAuditStatus.AUDIT_ERROR.name)
            val parsedStatus = BetaVersionAuditStatus.entries.firstOrNull { it.name == statusName }
                ?: BetaVersionAuditStatus.AUDIT_ERROR
            BetaVersionAuditRecord(
                timestampUtc = obj.optString("timestampUtc", ""),
                status = parsedStatus,
                expectedVersionName = obj.optString("expectedVersionName", ""),
                expectedVersionCode = obj.optLong("expectedVersionCode", 0L),
                installedVersionName = obj.optString("installedVersionName", ""),
                installedVersionCode = obj.optLong("installedVersionCode", 0L),
                manifestVersionName = obj.optString("manifestVersionName").takeIf { it.isNotBlank() && it != "null" },
                manifestVersionCode = if (obj.has("manifestVersionCode") && !obj.isNull("manifestVersionCode")) {
                    obj.optLong("manifestVersionCode")
                } else null,
                priorInstalledVersionName = obj.optString("priorInstalledVersionName").takeIf { it.isNotBlank() && it != "null" },
                priorInstalledVersionCode = if (obj.has("priorInstalledVersionCode") && !obj.isNull("priorInstalledVersionCode")) {
                    obj.optLong("priorInstalledVersionCode")
                } else null,
                applicationId = obj.optString("applicationId", BuildConfig.APPLICATION_ID).ifBlank { BuildConfig.APPLICATION_ID },
                displayBetaVersion = obj.optString("displayBetaVersion", BuildConfig.CANONICAL_VERSION_NAME).ifBlank { BuildConfig.CANONICAL_VERSION_NAME },
                buildType = obj.optString("buildType", BuildConfig.BUILD_TYPE),
                releaseOrdinal = obj.optInt("releaseOrdinal", BuildConfig.BETA_RELEASE_ORDINAL),
                sourceRevision = obj.optString("sourceRevision").takeIf { it.isNotBlank() && it != "null" },
                reason = obj.optString("reason", "audit"),
            )
        }.getOrNull()
    }
}

/**
 * Deterministic integer ordinal version formatter and app-private JSONL version audit logger
 * (Phase 9A / Q0 — Tasks 161–171, Q0.006–Q0.010).
 *
 * Rules enforced:
 * - Integer ordinal math only (never floating-point):
 *   100 -> "Beta_Version 1.0"
 *   101 -> "Beta_Version 1.01"
 *   102 -> "Beta_Version 1.02"
 *   110 -> "Beta_Version 1.10"
 *   199 -> "Beta_Version 1.99"
 *   200 -> "Beta_Version 2.0"
 * - Append-only JSON Lines log in `files/version-audit/version-checks.jsonl` with 1 MB rotation
 *   to `version-checks.previous.jsonl`.
 * - Compares expected Beta label, installed `versionName`, installed `versionCode`, build type,
 *   and active release manifest fields.
 * - Reports persistence failures honestly (never returning PASS/MATCH when storage is unwritable).
 */
object BetaVersionAuditLogger {

    const val MAX_LOG_BYTES: Long = 1_048_576L
    const val AUDIT_DIR_NAME: String = "version-audit"
    const val ACTIVE_LOG_FILE_NAME: String = "version-checks.jsonl"
    const val ROTATED_LOG_FILE_NAME: String = "version-checks.previous.jsonl"
    private const val LAST_SEEN_MARKER_NAME: String = "last-seen-version.json"

    private val lock = ReentrantLock()

    @Volatile
    var lastPersistenceError: String? = null
        private set

    /**
     * Formats a canonical Beta version label from an integer release ordinal without
     * floating-point arithmetic.
     */
    fun formatBetaVersionLabel(
        ordinal: Int = BuildConfig.BETA_RELEASE_ORDINAL,
        channel: String = BuildConfig.BETA_CHANNEL,
    ): String {
        require(ordinal >= 100) { "Beta release ordinal must be >= 100 (got $ordinal)." }
        val cleanChannel = channel.trim().ifEmpty { "Beta" }
        val major = ordinal / 100
        val minor = ordinal % 100
        val minorText = if (minor == 0) "0" else "%02d".format(minor)
        return "${cleanChannel}_Version $major.$minorText"
    }

    /**
     * Computes the next sequential Beta ordinal (`100 -> 101 -> 102 ... 199 -> 200`).
     */
    fun nextBetaOrdinal(currentOrdinal: Int): Int {
        require(currentOrdinal >= 100) { "Current ordinal must be >= 100." }
        return currentOrdinal + 1
    }

    /**
     * Computes the next monotonic Android versionCode (`1 -> 2 -> 3 ...`).
     * Enforces positive integer monotonicity from the Qphase 00 reset baseline (`1`).
     */
    fun nextMonotonicVersionCode(currentVersionCode: Int): Int {
        require(currentVersionCode >= 1) {
            "Android versionCode must remain positive and monotonic >= 1 (got $currentVersionCode)."
        }
        return currentVersionCode + 1
    }

    /**
     * Qphase 00 Version Truth Self-Verification Gate: confirms BuildConfig, canonical Beta label
     * formatting, and release readiness manifest agree with zero drift.
     */
    data class VersionTruthCheckResult(
        val passed: Boolean,
        val summary: String,
        val versionName: String,
        val versionCode: Int,
        val canonicalBetaLabel: String,
        val releaseOrdinal: Int,
    )

    fun verifyVersionTruthIntegrity(): VersionTruthCheckResult {
        val formatted = formatBetaVersionLabel(BuildConfig.BETA_RELEASE_ORDINAL, BuildConfig.BETA_CHANNEL)
        val manifest = QazPrivacyAndReleaseCatalog.buildReleaseReadinessManifest()
        val issues = mutableListOf<String>()
        if (BuildConfig.VERSION_CODE < 1) {
            issues += "VERSION_CODE (${BuildConfig.VERSION_CODE}) < 1"
        }
        if (BuildConfig.VERSION_CODE != BuildConfig.CANONICAL_VERSION_CODE) {
            issues += "VERSION_CODE (${BuildConfig.VERSION_CODE}) != CANONICAL_VERSION_CODE (${BuildConfig.CANONICAL_VERSION_CODE})"
        }
        if (BuildConfig.CANONICAL_VERSION_NAME != formatted) {
            issues += "CANONICAL_VERSION_NAME (${BuildConfig.CANONICAL_VERSION_NAME}) != formatted ($formatted)"
        }
        if (manifest.versionCode != BuildConfig.VERSION_CODE || manifest.versionName != BuildConfig.VERSION_NAME) {
            issues += "ReleaseManifest (${manifest.versionName}/${manifest.versionCode}) != BuildConfig (${BuildConfig.VERSION_NAME}/${BuildConfig.VERSION_CODE})"
        }
        val ok = issues.isEmpty()
        return VersionTruthCheckResult(
            passed = ok,
            summary = if (ok) {
                "PASS · ${BuildConfig.CANONICAL_VERSION_NAME} (v${BuildConfig.VERSION_NAME} / vc${BuildConfig.VERSION_CODE}, ordinal ${BuildConfig.BETA_RELEASE_ORDINAL})"
            } else {
                "FAIL · ${issues.joinToString("; ")}"
            },
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            canonicalBetaLabel = BuildConfig.CANONICAL_VERSION_NAME,
            releaseOrdinal = BuildConfig.BETA_RELEASE_ORDINAL,
        )
    }

    /**
     * Pure evaluation comparing expected canonical version, installed package version, and
     * release manifest values.
     */
    fun evaluateStatus(
        expectedVersionName: String,
        expectedVersionCode: Long,
        installedVersionName: String,
        installedVersionCode: Long,
        manifestVersionName: String? = expectedVersionName,
        manifestVersionCode: Long? = expectedVersionCode,
    ): BetaVersionAuditStatus {
        if (expectedVersionName.isBlank() || installedVersionName.isBlank() ||
            expectedVersionCode <= 0L || installedVersionCode <= 0L
        ) {
            return BetaVersionAuditStatus.AUDIT_ERROR
        }
        return when {
            expectedVersionName != installedVersionName -> BetaVersionAuditStatus.VERSION_NAME_MISMATCH
            expectedVersionCode != installedVersionCode -> BetaVersionAuditStatus.VERSION_CODE_MISMATCH
            (manifestVersionName != null && manifestVersionName != expectedVersionName) ||
                (manifestVersionCode != null && manifestVersionCode != expectedVersionCode) ->
                BetaVersionAuditStatus.MANIFEST_MISMATCH
            else -> BetaVersionAuditStatus.MATCH
        }
    }

    fun auditDir(context: Context): File =
        File(context.applicationContext.filesDir, AUDIT_DIR_NAME)

    fun activeLogFile(context: Context): File =
        File(auditDir(context), ACTIVE_LOG_FILE_NAME)

    fun rotatedLogFile(context: Context): File =
        File(auditDir(context), ROTATED_LOG_FILE_NAME)

    fun lastSeenFile(context: Context): File =
        File(auditDir(context), LAST_SEEN_MARKER_NAME)

    /**
     * Reads the installed package versionName and longVersionCode from PackageManager,
     * falling back to BuildConfig if PackageManager throws in synthetic environments.
     */
    fun readInstalledPackageVersion(context: Context): Pair<String, Long> = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        val verName = info.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
        val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }.let { if (it > 0L) it else BuildConfig.VERSION_CODE.toLong() }
        verName to verCode
    }.getOrDefault(BuildConfig.VERSION_NAME to BuildConfig.VERSION_CODE.toLong())

    /**
     * Runs a full version audit comparing canonical properties, installed package metadata,
     * and the release readiness manifest. Automatically detects upgrades from prior versionCodes
     * and reports `AUDIT_ERROR` if disk persistence fails (`Q0.008`).
     */
    fun runStartupAudit(
        context: Context,
        forceWrite: Boolean = false,
        overrideExpectedName: String? = null,
        overrideExpectedCode: Long? = null,
        overrideInstalledName: String? = null,
        overrideInstalledCode: Long? = null,
        overrideManifestName: String? = null,
        overrideManifestCode: Long? = null,
        sourceRevision: String? = null,
        reason: String = "startup_check",
    ): BetaVersionAuditRecord {
        val (pkgName, pkgCode) = readInstalledPackageVersion(context)
        val releaseManifest = QazPrivacyAndReleaseCatalog.buildReleaseReadinessManifest()

        val expectedName = overrideExpectedName ?: BuildConfig.VERSION_NAME
        val expectedCode = overrideExpectedCode ?: BuildConfig.VERSION_CODE.toLong()
        val installedName = overrideInstalledName ?: pkgName
        val installedCode = overrideInstalledCode ?: pkgCode
        val manifestName = overrideManifestName ?: releaseManifest.versionName
        val manifestCode = overrideManifestCode ?: releaseManifest.versionCode.toLong()

        val priorMarker = readLastSeenMarker(context)
        if (priorMarker != null &&
            (priorMarker.second != installedCode || priorMarker.first != installedName)
        ) {
            val upgradeRecord = BetaVersionAuditRecord(
                timestampUtc = Instant.now().toString(),
                status = BetaVersionAuditStatus.UPGRADE_DETECTED,
                expectedVersionName = expectedName,
                expectedVersionCode = expectedCode,
                installedVersionName = installedName,
                installedVersionCode = installedCode,
                manifestVersionName = manifestName,
                manifestVersionCode = manifestCode,
                priorInstalledVersionName = priorMarker.first,
                priorInstalledVersionCode = priorMarker.second,
                applicationId = BuildConfig.APPLICATION_ID,
                displayBetaVersion = BuildConfig.CANONICAL_VERSION_NAME,
                buildType = BuildConfig.BUILD_TYPE,
                releaseOrdinal = BuildConfig.BETA_RELEASE_ORDINAL,
                sourceRevision = sourceRevision,
                reason = "upgrade_from_${priorMarker.second}_to_$installedCode",
            )
            appendRecord(context, upgradeRecord, forceWriteMatch = true)
        }

        val status = evaluateStatus(
            expectedVersionName = expectedName,
            expectedVersionCode = expectedCode,
            installedVersionName = installedName,
            installedVersionCode = installedCode,
            manifestVersionName = manifestName,
            manifestVersionCode = manifestCode,
        )

        val record = BetaVersionAuditRecord(
            timestampUtc = Instant.now().toString(),
            status = status,
            expectedVersionName = expectedName,
            expectedVersionCode = expectedCode,
            installedVersionName = installedName,
            installedVersionCode = installedCode,
            manifestVersionName = manifestName,
            manifestVersionCode = manifestCode,
            priorInstalledVersionName = priorMarker?.first,
            priorInstalledVersionCode = priorMarker?.second,
            applicationId = BuildConfig.APPLICATION_ID,
            displayBetaVersion = BuildConfig.CANONICAL_VERSION_NAME,
            buildType = BuildConfig.BUILD_TYPE,
            releaseOrdinal = BuildConfig.BETA_RELEASE_ORDINAL,
            sourceRevision = sourceRevision,
            reason = reason,
        )
        val persistResult = appendRecord(context, record, forceWriteMatch = forceWrite)
        return persistResult.fold(
            onSuccess = { record },
            onFailure = { err ->
                val errMsg = QazCrashAndErrorRecorder.sanitizeMessage(
                    err.message ?: err.javaClass.simpleName
                )
                lastPersistenceError = errMsg
                QazCrashAndErrorRecorder.recordTransientNotice(
                    component = "BetaVersionAuditLogger",
                    severity = "ERROR",
                    message = "Version audit persistence failed: $errMsg",
                )
                record.copy(
                    status = BetaVersionAuditStatus.AUDIT_ERROR,
                    reason = "audit_persistence_failed: $errMsg",
                )
            },
        )
    }

    /**
     * Records a prior version marker (e.g. `20.0` / `versionCode = 20`) and immediately runs
     * an audit against the current build to verify data-preserving upgrade detection.
     */
    fun recordUpgradeFromBaseline(
        context: Context,
        priorVersionName: String = "20.0",
        priorVersionCode: Long = 20L,
    ): BetaVersionAuditRecord {
        val markerRes = writeLastSeenMarker(
            context = context,
            versionName = priorVersionName,
            versionCode = priorVersionCode,
            buildType = BuildConfig.BUILD_TYPE,
            lastStatus = BetaVersionAuditStatus.MATCH.name,
        )
        if (markerRes.isFailure) {
            val errMsg = markerRes.exceptionOrNull()?.message ?: "marker_write_failed"
            return BetaVersionAuditRecord(
                timestampUtc = Instant.now().toString(),
                status = BetaVersionAuditStatus.AUDIT_ERROR,
                expectedVersionName = BuildConfig.VERSION_NAME,
                expectedVersionCode = BuildConfig.VERSION_CODE.toLong(),
                installedVersionName = BuildConfig.VERSION_NAME,
                installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
                reason = "marker_persistence_failed: $errMsg",
            )
        }
        return runStartupAudit(
            context = context,
            forceWrite = true,
            reason = "upgrade_verification_${priorVersionCode}_to_${BuildConfig.CANONICAL_VERSION_CODE}",
        )
    }

    /**
     * Appends an audit record to `files/version-audit/version-checks.jsonl` with 1 MB rotation
     * to `version-checks.previous.jsonl` using atomic/append-safe writes (`Q0.008`).
     */
    fun appendRecord(
        context: Context,
        record: BetaVersionAuditRecord,
        maxLogBytes: Long = MAX_LOG_BYTES,
        forceWriteMatch: Boolean = false,
    ): Result<File> = runCatching {
        val dir = auditDir(context)
        check((dir.exists() && dir.isDirectory) || dir.mkdirs()) {
            "Cannot create version-audit directory."
        }
        check(dir.canWrite()) { "version-audit directory is not writable." }
        val logFile = activeLogFile(context)
        val rotated = rotatedLogFile(context)

        lock.withLock {
            if (!forceWriteMatch && record.status == BetaVersionAuditStatus.MATCH && logFile.exists()) {
                val lastSeen = readLastSeenMarkerFull(context)
                if (lastSeen != null &&
                    lastSeen.optString("versionName") == record.installedVersionName &&
                    lastSeen.optLong("versionCode") == record.installedVersionCode &&
                    lastSeen.optString("buildType") == record.buildType &&
                    lastSeen.optString("lastStatus") == BetaVersionAuditStatus.MATCH.name
                ) {
                    return@withLock logFile
                }
            }

            if (logFile.exists()) {
                check(logFile.isFile && logFile.canWrite()) {
                    "Active version audit log file is not writable."
                }
            }

            val line = record.toJsonLine()
            val incomingBytes = line.toByteArray(Charsets.UTF_8).size + 1L
            if (logFile.exists() && logFile.length() + incomingBytes > maxLogBytes) {
                if (rotated.exists()) {
                    check(rotated.delete()) { "Cannot delete previous rotated version log." }
                }
                check(logFile.renameTo(rotated)) { "Cannot rotate version-checks.jsonl to version-checks.previous.jsonl." }
            }
            logFile.appendText(line + "\n", Charsets.UTF_8)
            check(logFile.isFile && logFile.length() >= incomingBytes) {
                "Failed to verify durable append to version-checks.jsonl."
            }

            if (record.status != BetaVersionAuditStatus.UPGRADE_DETECTED) {
                writeLastSeenMarker(
                    context = context,
                    versionName = record.installedVersionName,
                    versionCode = record.installedVersionCode,
                    buildType = record.buildType,
                    lastStatus = record.status.name,
                ).getOrThrow()
            }
            lastPersistenceError = null
            logFile
        }
    }.onFailure { err ->
        lastPersistenceError = QazCrashAndErrorRecorder.sanitizeMessage(
            err.message ?: err.javaClass.simpleName
        )
    }

    /**
     * Reads recent audit history newest-first for the About QAZ > Version History UI.
     */
    fun readAuditHistory(context: Context, limit: Int = 50): List<BetaVersionAuditRecord> {
        val safeLimit = limit.coerceIn(1, 500)
        return lock.withLock {
            val activeLines = activeLogFile(context).takeIf { it.isFile }
                ?.readLines(Charsets.UTF_8)
                .orEmpty()
            val rotatedLines = if (activeLines.size < safeLimit) {
                rotatedLogFile(context).takeIf { it.isFile }
                    ?.readLines(Charsets.UTF_8)
                    .orEmpty()
            } else {
                emptyList()
            }
            (rotatedLines + activeLines)
                .mapNotNull { BetaVersionAuditRecord.fromJsonLine(it) }
                .takeLast(safeLimit)
                .asReversed()
        }
    }

    fun clearAuditLogsForTest(context: Context) {
        lock.withLock {
            lastPersistenceError = null
            runCatching { activeLogFile(context).delete() }
            runCatching { rotatedLogFile(context).delete() }
            runCatching { lastSeenFile(context).delete() }
        }
    }

    private fun readLastSeenMarker(context: Context): Pair<String, Long>? =
        readLastSeenMarkerFull(context)?.let { obj ->
            val name = obj.optString("versionName", "")
            val code = obj.optLong("versionCode", 0L)
            if (name.isNotBlank() && code > 0L) name to code else null
        }

    private fun readLastSeenMarkerFull(context: Context): JSONObject? = runCatching {
        val file = lastSeenFile(context)
        if (!file.isFile) return null
        JSONObject(file.readText(Charsets.UTF_8))
    }.getOrNull()

    /**
     * Writes `last-seen-version.json` atomically via `.tmp` rename and reports any write failure
     * instead of silently swallowing errors (`Q0.010`).
     */
    fun writeLastSeenMarker(
        context: Context,
        versionName: String,
        versionCode: Long,
        buildType: String,
        lastStatus: String,
    ): Result<File> = runCatching {
        val dir = auditDir(context)
        check((dir.exists() && dir.isDirectory) || dir.mkdirs()) {
            "Cannot create version-audit directory for last-seen marker."
        }
        check(dir.canWrite()) {
            "version-audit directory is not writable for last-seen marker."
        }
        val target = lastSeenFile(context)
        if (target.exists()) {
            check(target.isFile && target.canWrite()) {
                "last-seen-version.json is not writable."
            }
        }
        val payload = JSONObject()
            .put("applicationId", BuildConfig.APPLICATION_ID)
            .put("displayBetaVersion", BuildConfig.CANONICAL_VERSION_NAME)
            .put("versionName", versionName)
            .put("versionCode", versionCode)
            .put("buildType", buildType)
            .put("lastStatus", lastStatus)
            .put("updatedAtUtc", Instant.now().toString())
            .toString()

        val tmp = File(dir, "$LAST_SEEN_MARKER_NAME.tmp")
        tmp.writeText(payload, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(payload, Charsets.UTF_8)
            tmp.delete()
        }
        check(target.isFile && target.length() > 0L) {
            "Failed to persist last-seen-version.json."
        }
        target
    }.onFailure { err ->
        val errMsg = QazCrashAndErrorRecorder.sanitizeMessage(
            err.message ?: err.javaClass.simpleName
        )
        lastPersistenceError = errMsg
        QazCrashAndErrorRecorder.recordTransientNotice(
            component = "BetaVersionAuditLogger",
            severity = "ERROR",
            message = "Failed writing last-seen version marker: $errMsg",
        )
    }
}
