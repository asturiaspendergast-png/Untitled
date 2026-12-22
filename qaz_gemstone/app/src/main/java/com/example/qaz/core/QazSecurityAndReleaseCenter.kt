package com.example.qaz.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import com.example.qaz.data.QazDatabase
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Untrusted input validation, dynamic code execution guard, and constant-time SHA-256 verification
 * (Roadmap 464, 465, 467, 468, 470).
 */
object QazUntrustedInputGuard {

    const val DEFAULT_MAX_JSON_BYTES: Int = 512 * 1024
    const val DEFAULT_MAX_JSON_DEPTH: Int = 16

    private val prohibitedDynamicExtensions = setOf(
        ".so", ".dex", ".jar", ".apk", ".odex", ".vdex", ".oat", ".elf", ".class",
    )

    fun isProhibitedDynamicCodeFile(fileName: String): Boolean {
        val clean = fileName.trim().lowercase()
        if (clean.isEmpty()) return false
        return prohibitedDynamicExtensions.any { clean.endsWith(it) } ||
            clean.contains(".so.")
    }

    /**
     * Iterative JSON byte-size & nesting-depth scanner that rejects oversized or deeply nested
     * untrusted JSON payloads before org.json recursion can consume stack frames (Roadmap 464, 465).
     */
    fun validateJsonDepthAndSize(
        raw: String,
        maxBytes: Int = DEFAULT_MAX_JSON_BYTES,
        maxDepth: Int = DEFAULT_MAX_JSON_DEPTH,
    ): Result<Unit> = runCatching {
        val byteSize = raw.toByteArray(Charsets.UTF_8).size
        require(byteSize > 0) { "Empty untrusted JSON payload." }
        require(byteSize <= maxBytes) { "Untrusted JSON payload ($byteSize B) exceeds $maxBytes B limit." }
        var depth = 0
        var inString = false
        var escaped = false
        for (ch in raw) {
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{', '[' -> {
                        depth += 1
                        if (depth > maxDepth) {
                            throw SecurityException("Untrusted JSON nesting depth exceeded max=$maxDepth.")
                        }
                    }
                    '}', ']' -> {
                        depth -= 1
                        if (depth < 0) {
                            throw IllegalArgumentException("Malformed JSON bracket balance.")
                        }
                    }
                }
            }
        }
        require(!inString && depth == 0) { "Truncated or unbalanced untrusted JSON structure." }
    }

    /**
     * Verifies cryptographic SHA-256 digest before applying theme packages or app updates (Roadmap 470).
     */
    fun verifyCryptographicSha256(file: File, expectedSha256Hex: String): Result<String> = runCatching {
        require(file.isFile && file.canRead()) { "File unreadable for SHA-256 verification." }
        val normalizedExpected = expectedSha256Hex.trim().lowercase()
        require(normalizedExpected.length == 64 && normalizedExpected.all { it in '0'..'9' || it in 'a'..'f' }) {
            "Expected SHA-256 digest must be 64 lowercase hex characters."
        }
        val actual = IsolationPolicyGuard.sha256(file).lowercase()
        val match = MessageDigest.isEqual(
            actual.toByteArray(Charsets.US_ASCII),
            normalizedExpected.toByteArray(Charsets.US_ASCII),
        )
        if (!match) {
            throw SecurityException("SHA-256 integrity mismatch: expected ${normalizedExpected.take(12)}…, got ${actual.take(12)}…")
        }
        actual
    }

    fun verifyCryptographicSha256Bytes(bytes: ByteArray, expectedSha256Hex: String): Result<String> = runCatching {
        val normalizedExpected = expectedSha256Hex.trim().lowercase()
        require(normalizedExpected.length == 64 && normalizedExpected.all { it in '0'..'9' || it in 'a'..'f' }) {
            "Expected SHA-256 digest must be 64 lowercase hex characters."
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val actual = digest.joinToString("") { "%02x".format(it) }
        val match = MessageDigest.isEqual(
            actual.toByteArray(Charsets.US_ASCII),
            normalizedExpected.toByteArray(Charsets.US_ASCII),
        )
        if (!match) {
            throw SecurityException("SHA-256 integrity mismatch: expected ${normalizedExpected.take(12)}…, got ${actual.take(12)}…")
        }
        actual
    }
}

enum class QazSecurityAuditCategory(val label: String) {
    TIER_CHANGE("Tier Switch"),
    SAF_EXPORT("SAF / External Export"),
    MODEL_IMPORT("Model Import"),
    MODEL_DELETE("Model Delete"),
    AI_DATA_WIPE("Local AI Data Wipe"),
    PLUGIN_TOGGLE("Plugin Governance"),
    OFFLINE_MODE("Offline-Only Policy"),
    WIRELESS_DEBUG_AUTH("Wireless Debug Auth"),
    BOOT_RECOVERY("Boot Recovery"),
    BACKUP_CRYPTO("Encrypted Backup"),
    POLICY_DENIED("Policy Fail-Closed"),
}

data class QazSecurityAuditEntry(
    val timestampMs: Long,
    val category: QazSecurityAuditCategory,
    val outcome: String,
    val detail: String,
)

/**
 * Bounded, atomic local security audit trail stored inside Tier 1 diagnostics (Roadmap 455).
 */
object QazSecurityAuditLog {

    private const val MAX_ENTRIES = 120

    fun auditFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "diagnostics")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "security_audit.json")
    }

    fun record(
        context: Context,
        category: QazSecurityAuditCategory,
        outcome: String,
        detail: String,
    ): List<QazSecurityAuditEntry> {
        val sanitized = QazCrashAndErrorRecorder.sanitizeMessage(detail)
        val next = (load(context) + QazSecurityAuditEntry(
            timestampMs = System.currentTimeMillis(),
            category = category,
            outcome = outcome.take(24),
            detail = sanitized,
        )).takeLast(MAX_ENTRIES)
        save(context, next)
        return next
    }

    fun load(context: Context): List<QazSecurityAuditEntry> {
        val file = auditFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            QazUntrustedInputGuard.validateJsonDepthAndSize(raw, maxBytes = 256 * 1024, maxDepth = 8).getOrThrow()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val cat = QazSecurityAuditCategory.entries.firstOrNull {
                        it.name == o.optString("category")
                    } ?: QazSecurityAuditCategory.POLICY_DENIED
                    add(
                        QazSecurityAuditEntry(
                            timestampMs = o.optLong("timestampMs", 0L),
                            category = cat,
                            outcome = o.optString("outcome", "RECORDED"),
                            detail = QazCrashAndErrorRecorder.sanitizeMessage(o.optString("detail", "")),
                        )
                    )
                }
            }
        }.getOrElse {
            QazCorruptJsonRecovery.quarantineIfCorrupt(file, "QazSecurityAuditLog", "Corrupt security_audit.json")
            emptyList()
        }
    }

    fun clear(context: Context) {
        runCatching { auditFile(context).delete() }
    }

    private fun save(context: Context, entries: List<QazSecurityAuditEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("timestampMs", e.timestampMs)
                    put("category", e.category.name)
                    put("outcome", e.outcome)
                    put("detail", e.detail)
                }
            )
        }
        val file = auditFile(context)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        runCatching {
            tmp.writeText(arr.toString(2), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(arr.toString(2), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}

/**
 * Authenticated local backup encryption (AES-256-GCM + PBKDF2WithHmacSHA256) with explicit
 * user-supplied passphrase handling (never stored on disk) (Roadmap 471).
 */
object QazEncryptedBackupEngine {

    private val MAGIC = byteArrayOf('Q'.code.toByte(), 'A'.code.toByte(), 'Z'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte(), '1'.code.toByte())
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val MIN_PASSPHRASE_LENGTH = 8

    data class EncryptedBackupMetadata(
        val formatTag: String = "QAZBK1",
        val cipherSuite: String = "AES-256-GCM",
        val kdf: String = "PBKDF2WithHmacSHA256 ($PBKDF2_ITERATIONS iterations)",
        val keyHandlingNotice: String = "Passphrase derives the AES-256 key in memory only and is never written to disk, preferences, or diagnostics.",
    )

    fun metadata(): EncryptedBackupMetadata = EncryptedBackupMetadata()

    fun encrypt(plaintext: ByteArray, passphrase: String): Result<ByteArray> = runCatching {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Backup passphrase must be at least $MIN_PASSPHRASE_LENGTH characters."
        }
        require(plaintext.isNotEmpty()) { "Backup payload is empty." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase.toCharArray(), salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(MAGIC)
        val ciphertext = cipher.doFinal(plaintext)

        val buf = ByteBuffer.allocate(MAGIC.size + 4 + SALT_BYTES + IV_BYTES + ciphertext.size)
        buf.put(MAGIC)
        buf.putInt(PBKDF2_ITERATIONS)
        buf.put(salt)
        buf.put(iv)
        buf.put(ciphertext)
        buf.array()
    }

    fun decrypt(envelope: ByteArray, passphrase: String): Result<ByteArray> = runCatching {
        require(passphrase.isNotEmpty()) { "Passphrase is required to decrypt backup." }
        val minSize = MAGIC.size + 4 + SALT_BYTES + IV_BYTES + 16
        require(envelope.size >= minSize) { "Encrypted backup file is truncated or invalid." }
        val buf = ByteBuffer.wrap(envelope)
        val header = ByteArray(MAGIC.size)
        buf.get(header)
        require(header.contentEquals(MAGIC)) { "Unsupported backup header (expected QAZBK1)." }
        val iterations = buf.int
        require(iterations in 10_000..1_000_000) { "Invalid PBKDF2 iteration count: $iterations" }
        val salt = ByteArray(SALT_BYTES).also { buf.get(it) }
        val iv = ByteArray(IV_BYTES).also { buf.get(it) }
        val ciphertext = ByteArray(buf.remaining()).also { buf.get(it) }

        val key = deriveKey(passphrase.toCharArray(), salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(MAGIC)
        cipher.doFinal(ciphertext)
    }

    private fun deriveKey(chars: CharArray, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): SecretKeySpec {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}

data class ManifestAuditReport(
    val declaredPermissions: List<String>,
    val prohibitedViolations: List<String>,
    val broadStorageViolations: List<String>,
    val passed: Boolean,
    val summary: String,
)

/**
 * Re-audits declared Android manifest permissions against least-privilege and Play Creator Program
 * rules at runtime and during automated release verification (Roadmap 457, 458, 499).
 */
object QazManifestSecurityAuditor {

    val allowedNormalPermissions: Set<String> = setOf(
        "android.permission.INTERNET",
        "android.permission.ACCESS_NETWORK_STATE",
    )

    val creatorProhibitedPermissions: Set<String> = setOf(
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
        "android.permission.READ_CALL_LOG",
        "android.permission.WRITE_CALL_LOG",
        "android.permission.PROCESS_OUTGOING_CALLS",
        "android.permission.READ_SMS",
        "android.permission.SEND_SMS",
        "android.permission.WRITE_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.RECEIVE_WAP_PUSH",
        "android.permission.RECEIVE_MMS",
    )

    val broadStorageAndEnumerationPermissions: Set<String> = setOf(
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO",
        "android.permission.QUERY_ALL_PACKAGES",
        "android.permission.SYSTEM_ALERT_WINDOW",
    )

    fun auditPermissions(declared: List<String>): ManifestAuditReport {
        val unique = declared.distinct().sorted()
        val prohibited = unique.filter { it in creatorProhibitedPermissions }
        val broad = unique.filter { it in broadStorageAndEnumerationPermissions }
        val unexpected = unique.filter { perm ->
            perm !in allowedNormalPermissions &&
                !perm.endsWith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        }
        val ok = prohibited.isEmpty() && broad.isEmpty() && unexpected.isEmpty()
        val androidPermissions = unique.filterNot { it.endsWith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") }
        val summary = if (ok) {
            "PASS · ${androidPermissions.size} install-time Android permissions (${androidPermissions.joinToString(", ")}); 0 broad storage, 0 QUERY_ALL_PACKAGES, 0 Play Creator violations."
        } else {
            "FAIL · Unexpected permissions found: ${unexpected.joinToString(", ")}"
        }
        return ManifestAuditReport(
            declaredPermissions = unique,
            prohibitedViolations = prohibited,
            broadStorageViolations = broad,
            passed = ok,
            summary = summary,
        )
    }

    fun auditInstalledPackage(context: Context): ManifestAuditReport {
        val perms = runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            }
            info.requestedPermissions?.toList().orEmpty()
        }.getOrDefault(emptyList())
        return auditPermissions(perms)
    }
}

data class PrivacyDataInventoryItem(
    val category: String,
    val storageLocation: String,
    val retentionPolicy: String,
    val userControl: String,
)

data class OfflineCapabilityRow(
    val module: String,
    val worksWithAllNetworksDisabled: Boolean,
    val networkRequirement: String,
    val detail: String,
)

data class NativeLibraryAuditRow(
    val libraryName: String,
    val abiCoverage: String,
    val license: String,
    val status: String,
)

data class KnownIssueItem(
    val id: String,
    val title: String,
    val sourceStatus: String,
    val runtimeStatus: String,
)

data class RecoveryPlaybookItem(
    val title: String,
    val symptom: String,
    val steps: List<String>,
)

data class ModelTroubleshootingStage(
    val stageNumber: Int,
    val stageName: String,
    val whatItDoes: String,
    val commonFix: String,
)

data class ExternalExportExplanation(
    val title: String,
    val destinationBoundary: String,
    val includedData: String,
    val excludedByDefault: String,
)

data class ReleaseReadinessManifest(
    val applicationId: String,
    val versionName: String,
    val versionCode: Int,
    val minSdk: Int,
    val targetSdk: Int,
    val roomSchemaVersion: Int,
    val supportedAbis: List<String>,
    val noTermuxTmuxEnforced: Boolean,
    val noRootRequiredEnforced: Boolean,
    val physicalDeviceGateStatus: String,
    val releaseSigningGateStatus: String,
)

/**
 * Canonical Phase 10 Privacy, Offline Capability, Native Audit, Known Issues, Recovery Guides,
 * Pre-Export Disclosure, and Release Readiness catalog (Roadmap 456, 469, 475, 476, 491, 495-499).
 */
object QazPrivacyAndReleaseCatalog {

    val privacyInventory: List<PrivacyDataInventoryItem> = listOf(
        PrivacyDataInventoryItem(
            category = "Desktop Layout, Folders, Plugins & SAF Mounts",
            storageLocation = "App-private SQLite Room DB (qaz_gemstone_workspace.db, schema v${QazDatabase.SCHEMA_VERSION})",
            retentionPolicy = "Persisted locally until uninstalled or restored from snapshot",
            userControl = "Reset Desktop Layout, Remove SAF Mount, Restore Workspace Snapshot",
        ),
        PrivacyDataInventoryItem(
            category = "UI, Audio, Motion, Power & Accessibility Preferences",
            storageLocation = "App-private DataStore (qaz_gemstone_prefs.preferences_pb)",
            retentionPolicy = "Persisted locally; no cloud sync",
            userControl = "Reversible toggles in Settings & Power Manager",
        ),
        PrivacyDataInventoryItem(
            category = "Workspace Files (Tiers L1–L4) & Trash",
            storageLocation = "App-private filesDir/qaz_home/tier_* (app-level logical isolation)",
            retentionPolicy = "Files persist locally; Trash auto-prunes after 14 days",
            userControl = "DualFiles delete/empty trash, Tier quotas, Encrypted backup export",
        ),
        PrivacyDataInventoryItem(
            category = "Offline AI Models, Registry, Personas & Chat History",
            storageLocation = "Tier 1 companion/*.json & optional Tier 4 staged_models/",
            retentionPolicy = "Opt-in local retention; never sent to remote cloud endpoints",
            userControl = "Delete Selected Model or Delete All Local AI Data (confirmed wipe)",
        ),
        PrivacyDataInventoryItem(
            category = "Diagnostics & Security Audit Trail",
            storageLocation = "Tier 1 diagnostics/error_events.json & security_audit.json",
            retentionPolicy = "Error log consent-gated (max 40); Audit log bounded (max 120); secrets & paths redacted",
            userControl = "Clear Logs & Export Support Bundle (excludes model weights & chat logs)",
        ),
    )

    val offlineCapabilityMatrix: List<OfflineCapabilityRow> = listOf(
        OfflineCapabilityRow(
            module = "Desktop, Folders, Nebula Glass Studio & Screensaver",
            worksWithAllNetworksDisabled = true,
            networkRequirement = "None",
            detail = "100% local assets, Room DB, DataStore, and Canvas rendering.",
        ),
        OfflineCapabilityRow(
            module = "Terminal (/system/bin/sh), Vim IDE, Python Subset & C++20/SecDev Local Tools",
            worksWithAllNetworksDisabled = true,
            networkRequirement = "None (optional INTERNET only for user-run qaz-curl/qaz-tls/qaz-audit)",
            detail = "Offline-Only mode blocks outbound diagnostic commands cleanly while keeping all local tools active.",
        ),
        OfflineCapabilityRow(
            module = "DualFiles, SAF Mounts, ZIP Archives, Project Mirror & Encrypted Snapshots",
            worksWithAllNetworksDisabled = true,
            networkRequirement = "None (Android SAF / system picker only)",
            detail = "Zero broad storage permissions; works completely offline.",
        ),
        OfflineCapabilityRow(
            module = "SkullGems Music Player, Semantic Audio & Animated Emoticon Messenger",
            worksWithAllNetworksDisabled = true,
            networkRequirement = "None",
            detail = "Local synthesizer, PCM cues, and local JSON channels.",
        ),
        OfflineCapabilityRow(
            module = "QAZ Companion, Embedded GGUF AI & Model Foundry",
            worksWithAllNetworksDisabled = true,
            networkRequirement = "Optional DownloadManager HTTPS consent for starter download or 127.0.0.1 loopback only",
            detail = "Embedded JNI & 127.0.0.1 generation, GGUF inspection, ChatML/Zephyr/Phi-3 prompts, and QAZ/Vera personas work completely offline once staged.",
        ),
    )

    val nativeLibraryAudit: List<NativeLibraryAuditRow> = listOf(
        NativeLibraryAuditRow(
            libraryName = "libqazpty.so (qaz_pty_core.cpp / qaz_pty_jni.cpp)",
            abiCoverage = "Optional CMake target: arm64-v8a, armeabi-v7a, x86_64 (skipped when NDK absent; Kotlin /system/bin/sh fallback active)",
            license = "QAZ Standalone Original C++20",
            status = "Source audited; physical ARM64 /dev/ptmx runtime verification pending hardware NDK build.",
        ),
        NativeLibraryAuditRow(
            libraryName = "libqazllama.so (qaz_llama_jni.cpp + pinned ggml-org/llama.cpp)",
            abiCoverage = "Primary: arm64-v8a; Optional emulator: x86_64; Unsupported on 32-bit armeabi-v7a (portable baseline, optional KleidiAI)",
            license = "MIT (llama.cpp / ggml) + Apache-2.0 (optional KleidiAI) — see THIRD_PARTY_NOTICES.md",
            status = "JNI boundary, CMake target, EmbeddedLlamaCppRuntime & tests integrated; ARM64 NDK binary verification pending NDK/handset run.",
        ),
        NativeLibraryAuditRow(
            libraryName = "AndroidX SQLite / Compose / Skia platform bindings",
            abiCoverage = "Standard Jetpack AARs (arm64-v8a, armeabi-v7a, x86_64)",
            license = "Apache-2.0",
            status = "Play-compliant; zero third-party ad SDKs, zero dynamic .so/.dex/.jar loading from user storage.",
        ),
    )

    val knownIssues: List<KnownIssueItem> = listOf(
        KnownIssueItem(
            id = "KI-01",
            title = "Physical Samsung Galaxy A53 5G Hardware Profiling & Smoke Pass",
            sourceStatus = "Adaptive render presets, telemetry & accessibility panels implemented",
            runtimeStatus = "NOT TESTED on physical Galaxy A53 5G (verified on offline SDK 36 Robolectric only)",
        ),
        KnownIssueItem(
            id = "KI-02",
            title = "Native ARM64 PTY (libqazpty.so) & NDK Compilation",
            sourceStatus = "C++20 PTY source present (qaz_pty_core.cpp, qaz_pty_jni.cpp)",
            runtimeStatus = "NDK/CMake absent in cloud container; Kotlin /system/bin/sh stream bridge is active",
        ),
        KnownIssueItem(
            id = "KI-03",
            title = "Embedded Native GGUF Runtime (libqazllama.so)",
            sourceStatus = "NativeLlamaBridge, EmbeddedLlamaCppRuntime, qaz_llama_jni.cpp, and CMake target implemented",
            runtimeStatus = "NDK/llama.cpp checkout absent in cloud container; reports UNAVAILABLE honestly until compiled with pinned llama.cpp NDK lane or switched to 127.0.0.1 loopback",
        ),
        KnownIssueItem(
            id = "KI-04",
            title = "Starter Model Catalog Upstream Pins (qaz_starter_model_catalog.json)",
            sourceStatus = "StarterModelCatalog, Storage, DownloadManager, and Installer fail-closed pipeline implemented",
            runtimeStatus = "NOT DOWNLOADABLE in draft baseline (PIN_REQUIRED* fail-closed until live Hugging Face commit SHA & SHA-256 hashes are pinned)",
        ),
        KnownIssueItem(
            id = "KI-05",
            title = "Release-Key Signed APK / AAB Distribution Inspection",
            sourceStatus = "Release signingConfig reads external KEYSTORE_PATH / STORE_PASSWORD env vars",
            runtimeStatus = "Debug build verified; final release-key APK inspection occurs at distribution signing time",
        ),
    )

    val recoveryPlaybooks: List<RecoveryPlaybookItem> = listOf(
        RecoveryPlaybookItem(
            title = "Failed PTY Initialization or Shell Stall",
            symptom = "Terminal tab fails to start or stops responding to input.",
            steps = listOf(
                "Tap Restart Tab (refresh icon) to recycle the stream session cleanly.",
                "Run `qaz-probe` to confirm whether Kotlin `/system/bin/sh` bridge or native PTY is active.",
                "If a destructive command stalled, tap CTRL+C or open a fresh tab in Tier 2/3.",
            ),
        ),
        RecoveryPlaybookItem(
            title = "Missing Native PTY Library (libqazpty.so)",
            symptom = "Startup probe shows native PTY unavailable.",
            steps = listOf(
                "QAZ automatically falls back to the rootless Kotlin `/system/bin/sh` stream bridge without crashing.",
                "Never drop unsigned `.so` binaries into user storage — QAZ blocks dynamic library loading.",
                "To enable native PTY, compile from source with Android NDK + CMake configured in Gradle.",
            ),
        ),
        RecoveryPlaybookItem(
            title = "Revoked or Expired SAF Storage Permissions",
            symptom = "External SAF mount or imported model reports REVOKED_OR_EXPIRED or unreadable.",
            steps = listOf(
                "Open DualFiles -> check the SAF Mount Health banner -> tap Re-Grant Folder Access.",
                "For offline models, re-select the file via Import Model or stage a local copy inside Tier 4.",
                "Check Settings -> Trust Center -> Security Audit Trail to confirm re-grant events.",
            ),
        ),
    )

    val modelTroubleshootingStages: List<ModelTroubleshootingStage> = listOf(
        ModelTroubleshootingStage(
            stageNumber = 1,
            stageName = "Import (SAF Selection)",
            whatItDoes = "Selects a user-owned .gguf/.tflite/.onnx/.json file via Android system picker.",
            commonFix = "If selection fails, verify the file provider grants read permission and file size > 0 bytes.",
        ),
        ModelTroubleshootingStage(
            stageNumber = 2,
            stageName = "Inspection (Header & Integrity)",
            whatItDoes = "Reads magic bytes, bounded KV metadata, and computes SHA-256 or sampled fingerprint. Status stays Indexed (NOT inference-ready).",
            commonFix = "Truncated headers, oversized metadata, or dynamic code extensions (.so/.dex/.jar) are safely rejected.",
        ),
        ModelTroubleshootingStage(
            stageNumber = 3,
            stageName = "Staging (Optional Tier 4 Copy)",
            whatItDoes = "Copies verified models under 512 MB into Tier 4 app-private storage so SAF grant expiry cannot break access.",
            commonFix = "Check free storage & battery advisories before staging large files.",
        ),
        ModelTroubleshootingStage(
            stageNumber = 4,
            stageName = "Runtime Load & Rescan (Embedded / Loopback)",
            whatItDoes = "Re-checks SHA-256 drift, memory/KV fit, and prompt template family before loading Embedded JNI or 127.0.0.1 loopback.",
            commonFix = "Indexed or drift-flagged GGUFs stay blocked until re-verified and a compatible template & RAM budget pass.",
        ),
        ModelTroubleshootingStage(
            stageNumber = 5,
            stageName = "Generation (Streaming & Throttling)",
            whatItDoes = "Streams tokens locally with strict response size/time caps, cancellation, and thermal/battery throttling.",
            commonFix = "If throttled on severe heat/low battery, let the device cool or use the explicit override toggle in Companion.",
        ),
    )

    fun describeExternalExport(exportKind: String): ExternalExportExplanation = when (exportKind) {
        "SUPPORT_BUNDLE" -> ExternalExportExplanation(
            title = "Export Redacted Support Bundle",
            destinationBoundary = "Writes a sanitized JSON bundle inside Tier 3 diagnostics/ (or user-chosen SAF destination).",
            includedData = "App version, Android API/ABI, nullable device telemetry, permission & SBOM audit, capability probe, and consented redacted error counts.",
            excludedByDefault = "Model weights, Messenger transcripts, Companion chat history, API tokens, emails, and private file names are strictly excluded.",
        )
        "ENCRYPTED_BACKUP" -> ExternalExportExplanation(
            title = "Export Encrypted Workspace Backup (QAZBK1)",
            destinationBoundary = "Encrypts portable workspace snapshot with AES-256-GCM + PBKDF2 before writing outside active tiers.",
            includedData = "Room desktop/folder/plugin metadata, preferences, and Tier 2–4 workspace files inside an authenticated ciphertext envelope.",
            excludedByDefault = "Passphrase is never stored on disk; model weights in Tier 4 staged_models are excluded by default.",
        )
        else -> ExternalExportExplanation(
            title = "Export Workspace Data Outside App Sandbox",
            destinationBoundary = "Copies selected files only to an explicit user-approved Android SAF location.",
            includedData = "Only the specific files or snapshot you selected.",
            excludedByDefault = "Unselected tiers, chat logs, credentials, and model weights remain inside QAZ app-private storage.",
        )
    }

    fun buildReleaseReadinessManifest(): ReleaseReadinessManifest = ReleaseReadinessManifest(
        applicationId = BuildConfig.APPLICATION_ID,
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        minSdk = 26,
        targetSdk = 36,
        roomSchemaVersion = QazDatabase.SCHEMA_VERSION,
        supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty().ifEmpty { listOf("arm64-v8a") },
        noTermuxTmuxEnforced = true,
        noRootRequiredEnforced = true,
        physicalDeviceGateStatus = "NOT TESTED on physical Samsung Galaxy A53 5G",
        releaseSigningGateStatus = "Debug verified; distribution signing uses external KEYSTORE_PATH",
    )
}

/**
 * In-memory, fail-closed session authorization state for the Wireless, Bluetooth & Remote Terminal
 * Debug Release toggle. Defaults to LOCKED on every app launch until explicitly authorized inside
 * the app; tier canonical/symlink isolation and dynamic executable (.so/.dex/.jar) blocks remain
 * permanently enforced regardless of this toggle.
 */
data class WirelessDebugAuthorization(
    val authorized: Boolean = false,
    val wifiDebugEnabled: Boolean = false,
    val bluetoothDebugEnabled: Boolean = false,
    val remoteTerminalEnabled: Boolean = false,
    val authorizedAtMs: Long? = null,
    val sessionId: String? = null,
) {
    val hasAnyActiveScope: Boolean
        get() = authorized && (wifiDebugEnabled || bluetoothDebugEnabled || remoteTerminalEnabled)

    val allowsRemoteNetworkCommands: Boolean
        get() = authorized && (wifiDebugEnabled || remoteTerminalEnabled)

    fun statusBadgeLabel(): String = when {
        !authorized || !hasAnyActiveScope -> "LOCKED (Default)"
        else -> {
            val scopes = buildList {
                if (wifiDebugEnabled) add("Wi-Fi")
                if (bluetoothDebugEnabled) add("BT")
                if (remoteTerminalEnabled) add("Remote")
            }
            "RELEASE ACTIVE (${scopes.joinToString("+")})"
        }
    }
}

/**
 * Policy & zero-permission hardware probe helper for Wireless, Bluetooth & Remote Terminal
 * debugging. Uses only PackageManager feature queries, existing NetworkConnectivityProbe, and
 * standard Android Settings intents (zero extra runtime or Play-sensitive permissions).
 */
object QazWirelessDebugPolicy {

    fun isRemoteTerminalNetworkBlocked(
        offlineOnlyMode: Boolean,
        auth: WirelessDebugAuthorization,
    ): Boolean {
        if (!offlineOnlyMode) return false
        return !auth.allowsRemoteNetworkCommands
    }

    fun isLoopbackTarget(rawHostOrUrl: String): Boolean {
        val clean = rawHostOrUrl.trim().lowercase()
        if (clean.isEmpty()) return false
        val stripped = clean
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
        val host = when {
            stripped.startsWith("[") -> stripped.substringAfter("[").substringBefore("]")
            else -> stripped.substringBefore(":")
        }
        return host == "127.0.0.1" || host == "localhost" || host == "::1"
    }

    fun inspectWifiDebugSummary(context: Context, auth: WirelessDebugAuthorization): String {
        val pm = context.packageManager
        val hasWifi = pm.hasSystemFeature(PackageManager.FEATURE_WIFI)
        val hasWifiDirect = pm.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
        val net = com.example.qaz.telemetry.NetworkConnectivityProbe.read(context, probeLoopback = false)
        return buildString {
            appendLine("=== QAZ WI-FI & WIRELESS NETWORK DEBUG ===")
            appendLine("Authorization  : ${auth.statusBadgeLabel()} (session=${auth.sessionId ?: "none"})")
            appendLine("Wi-Fi Hardware : ${if (hasWifi) "AVAILABLE" else "NOT PRESENT"} · Wi-Fi Direct=${if (hasWifiDirect) "YES" else "NO"}")
            appendLine("Active Link    : ${net.transportLabel} · connected=${net.hasActiveNetwork} · validated=${net.validated} · unmetered=${net.unmetered}")
            if (!net.interfaceName.isNullOrBlank()) {
                appendLine("Interface/IPv4 : ${net.interfaceName} · ${net.ipv4Addresses.joinToString(", ").ifBlank { "none" }}")
            }
            if (net.dnsServers.isNotEmpty()) {
                appendLine("DNS Servers    : ${net.dnsServers.joinToString(", ")}")
            }
            appendLine("Local Loopback : 127.0.0.1 (always available even when offline-only)")
            appendLine("Wireless ADB   : Run `qaz-wireless --dev` to open Android Wireless Debugging settings")
            appendLine("Wi-Fi Settings : Run `qaz-wireless --settings` to open Android Wi-Fi settings")
            append("Security Guard : Workspace tier canonical/symlink checks & .so/.dex/.jar blocking remain ACTIVE")
        }
    }

    fun inspectBluetoothDebugSummary(context: Context, auth: WirelessDebugAuthorization): String {
        val pm = context.packageManager
        val hasBt = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)
        val hasBle = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        return buildString {
            appendLine("=== QAZ BLUETOOTH HARDWARE DEBUG (ZERO-PERMISSION PROBE) ===")
            appendLine("Authorization  : ${auth.statusBadgeLabel()} (session=${auth.sessionId ?: "none"})")
            appendLine("Bluetooth Classic : ${if (hasBt) "SUPPORTED" else "NOT PRESENT"}")
            appendLine("Bluetooth LE      : ${if (hasBle) "SUPPORTED" else "NOT PRESENT"}")
            appendLine("Permission Mode   : Play least-privilege (no BLUETOOTH_SCAN/CONNECT permissions requested)")
            appendLine("Pairing / Debug   : Run `qaz-bt-debug --settings` to open Android Bluetooth settings")
            append("Security Guard    : Dynamic executables (.so/.dex/.jar) & cross-tier escapes remain BLOCKED")
        }
    }

    fun formatRemoteTerminalGuide(auth: WirelessDebugAuthorization): String = buildString {
        appendLine("=== QAZ AUTHORIZED REMOTE TERMINAL & WIRELESS DEBUG ===")
        appendLine("Release Status : ${auth.statusBadgeLabel()} (session=${auth.sessionId ?: "none"})")
        appendLine("Enabled Tools  :")
        appendLine("  • qaz-remote probe <host[:port]>  — Bounded TCP/DNS reachability probe")
        appendLine("  • qaz-remote tls <host[:port]>    — Inspect remote TLS X.509 certificate")
        appendLine("  • qaz-curl <https://url>          — Fetch remote HTTP/HTTPS headers & preview")
        appendLine("  • qaz-dns <hostname>              — Resolve remote DNS records")
        appendLine("  • qaz-audit <https://url>         — Audit defensive HTTP security headers")
        appendLine("  • qaz-wireless [--settings|--dev] — Wi-Fi & Android Wireless Debugging settings")
        appendLine("  • qaz-bt-debug [--settings]       — Bluetooth hardware debug & OS settings")
        appendLine("Loopback Tunnel Tip : `adb reverse tcp:11434 tcp:11434` forwards host services safely to 127.0.0.1")
        append("Permanent Policy    : Tier isolation & .so/.dex/.jar blocking stay active; revoke anytime in Settings.")
    }
}

