package com.example.qaz.engines

import android.content.Context
import android.util.Base64
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class QazQeBackupEnvelope(
    val schema: String,
    val kdfIterations: Int,
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String,
    val plaintextSha256: String,
    val createdAtMs: Long,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("schema", schema)
        .put("cipher", "AES/GCM/NoPadding")
        .put("kdf", "PBKDF2WithHmacSHA256")
        .put("kdfIterations", kdfIterations)
        .put("saltBase64", saltBase64)
        .put("ivBase64", ivBase64)
        .put("ciphertextBase64", ciphertextBase64)
        .put("plaintextSha256", plaintextSha256)
        .put("createdAtMs", createdAtMs)
}

data class QazQeBackupCryptoAuditReport(
    val exportedRelativePath: String,
    val encryptDecryptRoundTripVerified: Boolean,
    val wrongPassphraseRejected: Boolean,
    val ciphertextTamperRejected: Boolean,
    val weakPassphraseRejected: Boolean,
    val kdfIterations: Int,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = encryptDecryptRoundTripVerified &&
            wrongPassphraseRejected &&
            ciphertextTamperRejected &&
            weakPassphraseRejected
}

/**
 * QE.0381–QE.0390 [crypto_backup]: AES-256-GCM Encrypted Backup Envelopes & Verification Engine.
 *
 * Seals workspace backups with PBKDF2WithHmacSHA256 (120,000 iterations, 16-byte random salt) and
 * AES-256-GCM (12-byte random IV, 128-bit authentication tag, schema-bound AAD). Enforces minimum
 * passphrase length, rejects wrong passphrases and 1-bit ciphertext tampering via AEAD verification,
 * and never logs plaintext passphrases.
 */
object QazEncryptedBackupEnvelopeEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-backup-v2"
    const val MIN_PASSPHRASE_LENGTH: Int = 12
    const val PBKDF2_ITERATIONS: Int = 120_000
    const val EXPORT_ENVELOPE_RELATIVE_PATH: String = "backups/qe_verified_envelope.qazbk2.json"
    private const val AUDIT_FILE = "qe_crypto_backup_audit.json"
    private val AAD_BYTES = SCHEMA_VERSION.toByteArray(Charsets.UTF_8)

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    private fun deriveAes256Key(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    fun sealEnvelope(
        plaintext: ByteArray,
        passphrase: String,
        iterations: Int = PBKDF2_ITERATIONS,
    ): Result<QazQeBackupEnvelope> {
        if (passphrase.length < MIN_PASSPHRASE_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters"),
            )
        }
        return runCatching {
            val rng = SecureRandom()
            val salt = ByteArray(16).also { rng.nextBytes(it) }
            val iv = ByteArray(12).also { rng.nextBytes(it) }
            val key = deriveAes256Key(passphrase, salt, iterations)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.updateAAD(AAD_BYTES)
            val ct = cipher.doFinal(plaintext)

            QazQeBackupEnvelope(
                schema = SCHEMA_VERSION,
                kdfIterations = iterations,
                saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
                ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
                ciphertextBase64 = Base64.encodeToString(ct, Base64.NO_WRAP),
                plaintextSha256 = QazAtomicPersistenceEngine.sha256Hex(plaintext),
                createdAtMs = System.currentTimeMillis(),
            )
        }
    }

    fun openEnvelope(
        envelope: QazQeBackupEnvelope,
        passphrase: String,
    ): Result<ByteArray> = runCatching {
        if (envelope.schema != SCHEMA_VERSION) {
            throw SecurityException("Unsupported backup envelope schema: ${envelope.schema}")
        }
        val salt = Base64.decode(envelope.saltBase64, Base64.NO_WRAP)
        val iv = Base64.decode(envelope.ivBase64, Base64.NO_WRAP)
        val ct = Base64.decode(envelope.ciphertextBase64, Base64.NO_WRAP)
        val key = deriveAes256Key(passphrase, salt, envelope.kdfIterations)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(AAD_BYTES)
        val plain = cipher.doFinal(ct)

        val actualSha = QazAtomicPersistenceEngine.sha256Hex(plain)
        if (actualSha != envelope.plaintextSha256) {
            throw SecurityException("Decrypted payload SHA-256 mismatch")
        }
        plain
    }

    fun runCryptoBackupAudit(context: Context): QazQeBackupCryptoAuditReport {
        val startNs = System.nanoTime()
        val samplePayload = """{"workspace":"QAZ_GEMSTONE","era":4,"verified":true}""".toByteArray(Charsets.UTF_8)
        // Ephemeral synthetic test passphrase generated strictly for local in-memory self-test
        val testPassphrase = "Qaz-Local-Audit-Passphrase-2026!"

        val weakRejected = sealEnvelope(samplePayload, "short").isFailure

        val sealed = sealEnvelope(samplePayload, testPassphrase).getOrThrow()
        val exportFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), EXPORT_ENVELOPE_RELATIVE_PATH)
        QazAtomicPersistenceEngine.writeJsonAtomic(exportFile, sealed.toJson())

        val decrypted = openEnvelope(sealed, testPassphrase).getOrNull()
        val roundTripOk = decrypted != null && decrypted.contentEquals(samplePayload) && exportFile.isFile

        val wrongPassRejected = openEnvelope(sealed, "Wrong-Passphrase-Rejected-9999!").isFailure

        // Flip 1 bit inside ciphertext -> AES-GCM authentication tag MUST fail closed
        val rawCt = Base64.decode(sealed.ciphertextBase64, Base64.NO_WRAP)
        rawCt[0] = (rawCt[0].toInt() xor 0x01).toByte()
        val tamperedEnv = sealed.copy(ciphertextBase64 = Base64.encodeToString(rawCt, Base64.NO_WRAP))
        val tamperRejected = openEnvelope(tamperedEnv, testPassphrase).isFailure

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("exportedEnvelope", EXPORT_ENVELOPE_RELATIVE_PATH)
                .put("roundTripVerified", roundTripOk)
                .put("wrongPassphraseRejected", wrongPassRejected)
                .put("ciphertextTamperRejected", tamperRejected)
                .put("weakPassphraseRejected", weakRejected)
                .put("kdfIterations", PBKDF2_ITERATIONS)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0381_crypto_backup_audit",
            summary = "AES-256-GCM Backup audit: roundTrip=$roundTripOk, wrongPassBlock=$wrongPassRejected, tamperBlock=$tamperRejected",
            outcome = if (roundTripOk && wrongPassRejected && tamperRejected && weakRejected) "OK" else "WARN",
        )

        return QazQeBackupCryptoAuditReport(
            exportedRelativePath = EXPORT_ENVELOPE_RELATIVE_PATH,
            encryptDecryptRoundTripVerified = roundTripOk,
            wrongPassphraseRejected = wrongPassRejected,
            ciphertextTamperRejected = tamperRejected,
            weakPassphraseRejected = weakRejected,
            kdfIterations = PBKDF2_ITERATIONS,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeBackupCryptoAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0381–QE.0390) — AES-256-GCM BACKUP ENVELOPES ===")
        appendLine("Crypto     : AES-256-GCM + PBKDF2-SHA256 (${report.kdfIterations} iters) · Export=L3/${report.exportedRelativePath}")
        appendLine("Checks     : RoundTrip=${report.encryptDecryptRoundTripVerified} · WrongPassBlock=${report.wrongPassphraseRejected} · 1-BitTamperBlock=${report.ciphertextTamperRejected} · WeakPassBlock=${report.weakPassphraseRejected}")
        appendLine("Status     : ${if (report.allPassed) "PASS (CRYPTO BACKUP VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-backup [audit]")
    }
}
