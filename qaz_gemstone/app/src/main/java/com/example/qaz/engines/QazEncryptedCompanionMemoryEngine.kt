package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class QazEncryptedMemoryEntry(
    val id: String,
    val personaId: String,
    val key: String,
    val value: String,
    val updatedAtMs: Long,
)

data class QazEncryptedMemoryAuditReport(
    val schemaVersion: String,
    val optOutWriteBlocked: Boolean,
    val aesGcmRoundTripVerified: Boolean,
    val wrongPassphraseRejected: Boolean,
    val ciphertextTamperRejected: Boolean,
    val atomicWipeVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0461–QE.0470 [ai_memory]: Local Opt-In Inspectable & Encrypted Companion Memory Engine.
 *
 * Enforces explicit opt-in consent before writing companion memory, encrypts records at rest
 * with AES-256-GCM + PBKDF2-SHA256, rejects tampering/wrong passphrases, and supports atomic wipe.
 */
object QazEncryptedCompanionMemoryEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-ai-memory-v1"
    private const val PBKDF2_ITERATIONS = 30_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private fun vaultFile(context: Context, name: String = "qaz_companion_memory.qazmem"): File {
        val dir = File(context.filesDir, "tier1_sandbox_root/ai_memory")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, name)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(raw, "AES")
    }

    fun encryptEntries(entries: List<QazEncryptedMemoryEntry>, passphrase: String): Result<ByteArray> {
        if (passphrase.length < 8) {
            return Result.failure(IllegalArgumentException("Passphrase must be at least 8 characters"))
        }
        return runCatching {
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("personaId", e.personaId)
                        put("key", e.key)
                        put("value", e.value)
                        put("updatedAtMs", e.updatedAtMs)
                    }
                )
            }
            val plaintext = arr.toString().toByteArray(Charsets.UTF_8)
            val rng = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
            val key = deriveKey(passphrase, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(SCHEMA_VERSION.toByteArray(Charsets.UTF_8))
            val ciphertext = cipher.doFinal(plaintext)
            salt + iv + ciphertext
        }
    }

    fun decryptEntries(blob: ByteArray, passphrase: String): Result<List<QazEncryptedMemoryEntry>> {
        if (blob.size <= SALT_BYTES + IV_BYTES + 16) {
            return Result.failure(IllegalArgumentException("Corrupt or truncated encrypted memory blob"))
        }
        return runCatching {
            val salt = blob.copyOfRange(0, SALT_BYTES)
            val iv = blob.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
            val ciphertext = blob.copyOfRange(SALT_BYTES + IV_BYTES, blob.size)
            val key = deriveKey(passphrase, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(SCHEMA_VERSION.toByteArray(Charsets.UTF_8))
            val plaintext = cipher.doFinal(ciphertext)
            val arr = JSONArray(String(plaintext, Charsets.UTF_8))
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                QazEncryptedMemoryEntry(
                    id = obj.getString("id"),
                    personaId = obj.getString("personaId"),
                    key = obj.getString("key"),
                    value = obj.getString("value"),
                    updatedAtMs = obj.getLong("updatedAtMs"),
                )
            }
        }
    }

    fun saveVaultAtomically(
        context: Context,
        optInConsentGranted: Boolean,
        entries: List<QazEncryptedMemoryEntry>,
        passphrase: String,
        fileName: String = "qaz_companion_memory.qazmem",
    ): Result<File> {
        if (!optInConsentGranted) {
            return Result.failure(SecurityException("Companion memory opt-in consent is OFF; write blocked"))
        }
        val encrypted = encryptEntries(entries, passphrase).getOrElse { return Result.failure(it) }
        return runCatching {
            val target = vaultFile(context, fileName)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(encrypted)
            if (target.exists()) target.delete()
            check(tmp.renameTo(target)) { "Atomic memory vault rename failed" }
            target
        }
    }

    fun wipeVault(context: Context, fileName: String = "qaz_companion_memory.qazmem"): Boolean {
        val target = vaultFile(context, fileName)
        if (!target.exists()) return true
        return target.delete()
    }

    fun runEncryptedMemoryAudit(context: Context): QazEncryptedMemoryAuditReport {
        val started = System.nanoTime()
        val drillFile = "qaz_qe5_memory_audit.qazmem"
        val pass = "QazGemstoneVault2026!"
        val sample = listOf(
            QazEncryptedMemoryEntry("m1", "qaz_core", "preferred_shell", "zsh-rootless", 1796000000L),
            QazEncryptedMemoryEntry("m2", "vera_bishop", "audit_mode", "strict_offline", 1796000001L),
        )

        val optOutBlocked = saveVaultAtomically(context, false, sample, pass, drillFile).isFailure
        val savedFile = saveVaultAtomically(context, true, sample, pass, drillFile).getOrNull()
        val blob = savedFile?.readBytes() ?: ByteArray(0)
        val decoded = decryptEntries(blob, pass).getOrNull()
        val roundTripOk = decoded != null && decoded.size == 2 && decoded[0].value == "zsh-rootless" && decoded[1].personaId == "vera_bishop"
        val wrongPassRejected = decryptEntries(blob, "WrongPassphrase999!").isFailure
        val tamperedBlob = blob.copyOf().also { if (it.isNotEmpty()) it[it.lastIndex] = (it[it.lastIndex].toInt() xor 0xFF).toByte() }
        val tamperRejected = decryptEntries(tamperedBlob, pass).isFailure
        val wiped = wipeVault(context, drillFile) && !vaultFile(context, drillFile).exists()

        val passed = optOutBlocked && roundTripOk && wrongPassRejected && tamperRejected && wiped
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazEncryptedMemoryAuditReport(
            schemaVersion = SCHEMA_VERSION,
            optOutWriteBlocked = optOutBlocked,
            aesGcmRoundTripVerified = roundTripOk,
            wrongPassphraseRejected = wrongPassRejected,
            ciphertextTamperRejected = tamperRejected,
            atomicWipeVerified = wiped,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazEncryptedMemoryAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 5 (QE.0461–QE.0470) — ENCRYPTED COMPANION MEMORY ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (OPT-IN AES-256-GCM VAULT VERIFIED)" else "FAIL"}")
        appendLine("Guards    : optOutBlocked=${report.optOutWriteBlocked} · aesGcmRoundTrip=${report.aesGcmRoundTripVerified} · wrongPassBlocked=${report.wrongPassphraseRejected} · tamperBlocked=${report.ciphertextTamperRejected} · wipeOk=${report.atomicWipeVerified}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-aimem [audit]")
    }
}
