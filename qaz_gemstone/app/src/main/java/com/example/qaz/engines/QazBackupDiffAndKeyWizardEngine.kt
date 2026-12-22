package com.example.qaz.engines

import android.content.Context
import android.util.Base64
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class QazBackupFileEntry(
    val relativePath: String,
    val sizeBytes: Long,
    val sha256: String,
)

data class QazEncryptedBackupSummary(
    val backupFile: File,
    val tierLevel: Int,
    val fileCount: Int,
    val createdEpochMs: Long,
    val algorithm: String = "AES-256-GCM/PBKDF2WithHmacSHA256",
)

data class QazBackupDiffPreview(
    val backupFileName: String,
    val keyVerified: Boolean,
    val tierLevel: Int,
    val addedInBackup: List<String>,
    val modifiedVsLive: List<String>,
    val onlyInLive: List<String>,
    val unchangedCount: Int,
    val message: String,
)

/**
 * Qphase 36: Incremental Encrypted `.qazbk1` Backup Diff & Key-Check Wizard.
 *
 * Captures an AES-256-GCM encrypted workspace file manifest (PBKDF2WithHmacSHA256, 65,536 iterations,
 * per-backup random 16-byte salt & 12-byte IV) into Tier 4 `backups/<slug>.qazbk1`.
 * Passphrase verification validates the GCM authentication tag and previews non-destructive
 * added/modified/removed deltas against live tier files without mutating disk state.
 */
object QazBackupDiffAndKeyWizardEngine {

    private const val BACKUPS_SUBDIR = "backups"
    private const val ENVELOPE_FORMAT = "qazbk1"
    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun createEncryptedBackup(
        context: Context,
        passphrase: String,
        backupName: String = "workspace_snapshot",
        tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    ): Result<QazEncryptedBackupSummary> {
        if (passphrase.length < 4) {
            return Result.failure(IllegalArgumentException("Passphrase must be at least 4 characters."))
        }
        return runCatching {
            val entries = scanTierManifest(context, tier)
            val createdMs = System.currentTimeMillis()
            val payloadJson = JSONObject()
                .put("format", ENVELOPE_FORMAT)
                .put("tierLevel", tier.level)
                .put("createdEpochMs", createdMs)
                .put(
                    "files",
                    JSONArray().apply {
                        entries.forEach { e ->
                            put(
                                JSONObject()
                                    .put("path", e.relativePath)
                                    .put("sizeBytes", e.sizeBytes)
                                    .put("sha256", e.sha256)
                            )
                        }
                    }
                )
                .toString()

            val rng = SecureRandom()
            val salt = ByteArray(16).also { rng.nextBytes(it) }
            val iv = ByteArray(12).also { rng.nextBytes(it) }
            val key = deriveAesKey(passphrase, salt)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val ciphertext = cipher.doFinal(payloadJson.toByteArray(Charsets.UTF_8))

            val envelope = JSONObject()
                .put("magic", "QAZBK1")
                .put("version", 1)
                .put("kdf", "PBKDF2WithHmacSHA256")
                .put("iterations", PBKDF2_ITERATIONS)
                .put("cipher", "AES/GCM/NoPadding")
                .put("tierLevel", tier.level)
                .put("fileCount", entries.size)
                .put("createdEpochMs", createdMs)
                .put("saltB64", Base64.encodeToString(salt, Base64.NO_WRAP))
                .put("ivB64", Base64.encodeToString(iv, Base64.NO_WRAP))
                .put("ciphertextB64", Base64.encodeToString(ciphertext, Base64.NO_WRAP))

            val slug = backupName.trim().lowercase(Locale.US)
                .replace(Regex("[^a-z0-9_-]+"), "_")
                .ifBlank { "workspace_snapshot" }
            val dir = backupsDir(context)
            val target = File(dir, "$slug.qazbk1")
            val tmp = File(dir, "$slug.qazbk1.tmp")
            tmp.writeText(envelope.toString(2), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }

            QazSubsystemEventBus.publish(
                domain = QazEventDomain.SYSTEM,
                action = "secdev_backup_create",
                summary = "Created encrypted ${target.name} (L${tier.level}, ${entries.size} files, AES-256-GCM)",
                outcome = "OK",
            )
            QazEncryptedBackupSummary(
                backupFile = target,
                tierLevel = tier.level,
                fileCount = entries.size,
                createdEpochMs = createdMs,
            )
        }
    }

    fun verifyPassphraseAndPreviewDiff(
        context: Context,
        backupFile: File,
        passphrase: String,
        tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    ): Result<QazBackupDiffPreview> {
        if (!backupFile.isFile) {
            return Result.failure(IllegalArgumentException("Backup file not found: ${backupFile.name}"))
        }
        return runCatching {
            val env = JSONObject(backupFile.readText(Charsets.UTF_8))
            val magic = env.optString("magic")
            require(magic == "QAZBK1") { "Unsupported backup header: $magic" }

            val iterations = env.optInt("iterations", PBKDF2_ITERATIONS).coerceAtLeast(10_000)
            val salt = Base64.decode(env.getString("saltB64"), Base64.DEFAULT)
            val iv = Base64.decode(env.getString("ivB64"), Base64.DEFAULT)
            val ciphertext = Base64.decode(env.getString("ciphertextB64"), Base64.DEFAULT)
            val key = deriveAesKey(passphrase, salt, iterations)

            val plaintext = try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            } catch (e: Exception) {
                return@runCatching QazBackupDiffPreview(
                    backupFileName = backupFile.name,
                    keyVerified = false,
                    tierLevel = env.optInt("tierLevel", tier.level),
                    addedInBackup = emptyList(),
                    modifiedVsLive = emptyList(),
                    onlyInLive = emptyList(),
                    unchangedCount = 0,
                    message = "Passphrase verification failed (AES-256-GCM auth tag mismatch). Live workspace untouched.",
                )
            }

            val payload = JSONObject(plaintext)
            val backupTierLevel = payload.optInt("tierLevel", tier.level)
            val filesArr = payload.optJSONArray("files") ?: JSONArray()
            val backupMap = linkedMapOf<String, String>()
            for (i in 0 until filesArr.length()) {
                val item = filesArr.optJSONObject(i) ?: continue
                backupMap[item.optString("path")] = item.optString("sha256")
            }

            val liveMap = scanTierManifest(context, tier).associate { it.relativePath to it.sha256 }
            val addedInBackup = backupMap.keys.filter { it !in liveMap }.sorted()
            val onlyInLive = liveMap.keys.filter { it !in backupMap }.sorted()
            val modifiedVsLive = backupMap.keys.filter { it in liveMap && backupMap[it] != liveMap[it] }.sorted()
            val unchangedCount = backupMap.keys.count { it in liveMap && backupMap[it] == liveMap[it] }

            QazSubsystemEventBus.publish(
                domain = QazEventDomain.SYSTEM,
                action = "secdev_backup_diff",
                summary = "Verified ${backupFile.name} (GCM OK): +${addedInBackup.size} restore, ~${modifiedVsLive.size} changed, ${onlyInLive.size} live-only",
                outcome = "OK",
            )
            QazBackupDiffPreview(
                backupFileName = backupFile.name,
                keyVerified = true,
                tierLevel = backupTierLevel,
                addedInBackup = addedInBackup,
                modifiedVsLive = modifiedVsLive,
                onlyInLive = onlyInLive,
                unchangedCount = unchangedCount,
                message = "GCM auth tag verified. Dry-run diff preview computed without modifying live files.",
            )
        }
    }

    fun listBackups(context: Context): List<File> =
        backupsDir(context)
            .listFiles { f -> f.isFile && f.name.endsWith(".qazbk1") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()

    fun backupsDir(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), BACKUPS_SUBDIR).apply {
            mkdirs()
        }

    fun formatCliReport(preview: QazBackupDiffPreview): String = buildString {
        appendLine("=== QAZ .qazbk1 ENCRYPTED BACKUP DIFF & KEY WIZARD (Qphase 36) ===")
        appendLine("Archive : ${preview.backupFileName} · KeyVerified=${preview.keyVerified} · Scope=L${preview.tierLevel}")
        appendLine("Status  : ${preview.message}")
        if (preview.keyVerified) {
            appendLine(
                "Dry-Run : +${preview.addedInBackup.size} restore-only · " +
                    "~${preview.modifiedVsLive.size} modified · " +
                    "${preview.onlyInLive.size} live-only · " +
                    "${preview.unchangedCount} unchanged"
            )
            preview.modifiedVsLive.take(5).forEach { appendLine("  [DIFF]    $it") }
            preview.addedInBackup.take(5).forEach { appendLine("  [RESTORE] $it") }
            preview.onlyInLive.take(5).forEach { appendLine("  [LIVE]    $it") }
        }
        append("Usage: qaz-bkdiff [ls|create <pass> [name]|verify <file.qazbk1> <pass>]")
    }

    private fun scanTierManifest(context: Context, tier: IsolationTier): List<QazBackupFileEntry> {
        val root = QazTerminalHome.tierDir(context, tier)
        if (!root.isDirectory) return emptyList()
        return root.walkTopDown()
            .onEnter { it.name != ".qaz_trash" && it.name != "backups" }
            .filter { it.isFile && it.length() <= 512 * 1024 }
            .take(150)
            .map { file ->
                val rel = file.relativeTo(root).path.replace('\\', '/')
                val bytes = runCatching { file.readBytes() }.getOrDefault(ByteArray(0))
                QazBackupFileEntry(
                    relativePath = rel,
                    sizeBytes = file.length(),
                    sha256 = sha256Hex(bytes),
                )
            }
            .sortedBy { it.relativePath }
            .toList()
    }

    private fun deriveAesKey(
        passphrase: String,
        salt: ByteArray,
        iterations: Int = PBKDF2_ITERATIONS,
    ): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_BITS)
        val secret = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(secret, "AES")
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
