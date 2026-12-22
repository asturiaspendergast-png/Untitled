package com.example.qaz.engines

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class QazCryptoRecipeAuditReport(
    val sha256KnownAnswerPassed: Boolean,
    val sha512KnownAnswerPassed: Boolean,
    val hmacSha256Verified: Boolean,
    val pbkdf2KeyDerivationVerified: Boolean,
    val aes256GcmRoundTripPassed: Boolean,
    val aes256GcmTamperRejected: Boolean,
    val auditFile: File,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = sha256KnownAnswerPassed &&
            sha512KnownAnswerPassed &&
            hmacSha256Verified &&
            pbkdf2KeyDerivationVerified &&
            aes256GcmRoundTripPassed &&
            aes256GcmTamperRejected
}

/**
 * QE.0171–QE.0180 [python_crypto]: Cryptographic & Hashing Verification Recipes Engine.
 *
 * Provides standard JCA offline cryptographic verification recipes (SHA-256, SHA-512,
 * HMAC-SHA256, PBKDF2WithHmacSHA256, constant-time compare, and AES-256-GCM authenticated
 * encryption with tamper-detection proof) persisted atomically to Tier 1.
 */
object QazPythonCryptoRecipeEngine {

    private const val AUDIT_FILE = "qe_python_crypto_recipes.json"
    private const val NIST_SHA256_ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    private const val NIST_SHA512_ABC =
        "ddaf35a193617abacc417349ae20413112e6fa4e89a97ea20a9eeee64b55d39a" +
            "2192992a274fc1a836ba3c23a3feebbd454d4423643ce80e2a9ac94fa54ca49f"

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun digestHex(algorithm: String, text: String): String {
        val md = MessageDigest.getInstance(algorithm)
        return md.digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun hmacSha256Hex(key: String, message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(message.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        val ba = a.toByteArray(Charsets.UTF_8)
        val bb = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(ba, bb)
    }

    fun deriveAes256Key(passphrase: String, salt: ByteArray, iterations: Int = 10_000): ByteArray {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations.coerceIn(1_000, 100_000), 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    fun encryptAesGcm(keyBytes: ByteArray, iv: ByteArray, plaintext: ByteArray, aad: ByteArray = ByteArray(0)): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return cipher.doFinal(plaintext)
    }

    fun decryptAesGcm(keyBytes: ByteArray, iv: ByteArray, ciphertext: ByteArray, aad: ByteArray = ByteArray(0)): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return cipher.doFinal(ciphertext)
    }

    fun runCryptoRecipeSelfTest(context: Context): QazCryptoRecipeAuditReport {
        val startNs = System.nanoTime()

        val sha256Ok = constantTimeEquals(digestHex("SHA-256", "abc"), NIST_SHA256_ABC)
        val sha512Ok = constantTimeEquals(digestHex("SHA-512", "abc"), NIST_SHA512_ABC)

        val macA = hmacSha256Hex("qaz-key-v1", "payload-qe-0171")
        val macB = hmacSha256Hex("qaz-key-v1", "payload-qe-0171")
        val macBad = hmacSha256Hex("qaz-key-v1", "tampered")
        val hmacOk = macA.length == 64 && constantTimeEquals(macA, macB) && !constantTimeEquals(macA, macBad)

        val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val key1 = deriveAes256Key("qaz-offline-vault-pass", salt, iterations = 2_000)
        val key2 = deriveAes256Key("qaz-offline-vault-pass", salt, iterations = 2_000)
        val pbkdf2Ok = key1.size == 32 && MessageDigest.isEqual(key1, key2)

        val iv = ByteArray(12).apply { SecureRandom().nextBytes(this) }
        val aad = "qaz-qe-0171-aad".toByteArray(Charsets.UTF_8)
        val secretMsg = "QAZ GEMSTONE offline verified payload"
        val ct = encryptAesGcm(key1, iv, secretMsg.toByteArray(Charsets.UTF_8), aad)
        val pt = decryptAesGcm(key1, iv, ct, aad).toString(Charsets.UTF_8)
        val gcmOk = pt == secretMsg

        val tampered = ct.copyOf().apply { this[0] = (this[0].toInt() xor 0xFF).toByte() }
        val tamperRejected = runCatching { decryptAesGcm(key1, iv, tampered, aad) }.isFailure

        val file = auditFile(context)
        val payload = JSONObject()
            .put("schema", "qaz-qe-python-crypto-recipes-v1")
            .put("auditedAtMs", System.currentTimeMillis())
            .put("sha256KnownAnswerPassed", sha256Ok)
            .put("sha512KnownAnswerPassed", sha512Ok)
            .put("hmacSha256Verified", hmacOk)
            .put("pbkdf2KeyDerivationVerified", pbkdf2Ok)
            .put("aes256GcmRoundTripPassed", gcmOk)
            .put("aes256GcmTamperRejected", tamperRejected)
        QazAtomicPersistenceEngine.writeJsonAtomic(file, payload)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0171_crypto_recipes",
            summary = "Crypto recipes: sha256=$sha256Ok sha512=$sha512Ok hmac=$hmacOk pbkdf2=$pbkdf2Ok aesGcm=$gcmOk tamperBlocked=$tamperRejected",
            outcome = if (sha256Ok && sha512Ok && hmacOk && pbkdf2Ok && gcmOk && tamperRejected) "OK" else "WARN",
        )
        return QazCryptoRecipeAuditReport(
            sha256KnownAnswerPassed = sha256Ok,
            sha512KnownAnswerPassed = sha512Ok,
            hmacSha256Verified = hmacOk,
            pbkdf2KeyDerivationVerified = pbkdf2Ok,
            aes256GcmRoundTripPassed = gcmOk,
            aes256GcmTamperRejected = tamperRejected,
            auditFile = file,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazCryptoRecipeAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0171–QE.0180) — CRYPTO & HASHING RECIPES ===")
        appendLine("Hashes : SHA-256 KAT=${report.sha256KnownAnswerPassed} · SHA-512 KAT=${report.sha512KnownAnswerPassed} · HMAC-SHA256=${report.hmacSha256Verified}")
        appendLine("AEAD   : PBKDF2-256=${report.pbkdf2KeyDerivationVerified} · AES-256-GCM RT=${report.aes256GcmRoundTripPassed} · TamperBlocked=${report.aes256GcmTamperRejected}")
        appendLine("Status : ${if (report.allPassed) "PASS (CRYPTO RECIPES VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage  : qaz-qe-pycrypto [audit | sha256 <text>]")
    }
}
