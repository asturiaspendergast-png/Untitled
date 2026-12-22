package com.example.qaz.desktop

import com.example.qaz.contracts.QazLinkCapabilityScope
import com.example.qaz.contracts.QazLinkPeerSession
import com.example.qaz.contracts.QazLinkProtocolEngine
import com.example.qaz.contracts.QazLinkRemoteRequest
import com.example.qaz.contracts.QazLinkSyncAuditReport
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 10 (`RV2.10`, P2) Desktop QAZ Link & E2E Sync Runner.
 *
 * Verifies real JVM `HmacSHA256` mutual authentication (constant-time comparison),
 * real `AES-256-GCM` end-to-end encrypted workspace sync envelopes with AAD binding & tamper
 * rejection, revocation/expiry guards, and offline local authority.
 */
data class QazDesktopPhase10SelfTestResult(
    val contractAudit: QazLinkSyncAuditReport,
    val hmacMutualAuthVerified: Boolean,
    val aesGcmSyncRoundTripPassed: Boolean,
    val aesGcmTamperRejected: Boolean,
    val unauthenticatedAndRevokedBlocked: Boolean,
    val encryptedEnvelopeBytes: Int,
    val allPassed: Boolean,
    val summary: String,
)

class QazDesktopQazLinkSyncRunner {

    private val secureRandom = SecureRandom()

    private fun computeHmacSha256(keyBytes: ByteArray, message: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        return mac.doFinal(message)
    }

    private fun encryptAesGcm(key32: ByteArray, iv12: ByteArray, aad: ByteArray, plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key32, "AES"), GCMParameterSpec(128, iv12))
        cipher.updateAAD(aad)
        return cipher.doFinal(plaintext)
    }

    private fun decryptAesGcm(key32: ByteArray, iv12: ByteArray, aad: ByteArray, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key32, "AES"), GCMParameterSpec(128, iv12))
        cipher.updateAAD(aad)
        return cipher.doFinal(ciphertext)
    }

    fun runLivePhase10SelfTest(): QazDesktopPhase10SelfTestResult {
        val now = System.currentTimeMillis()
        val contractAudit = QazLinkProtocolEngine.runPhase10ContractAudit(now)

        // 1. Ephemeral per-session mutual-auth key (never hardcoded)
        val sessionAuthKey = ByteArray(32).also(secureRandom::nextBytes)
        val requestPayload = "pair-desk-01|android-a53|exec.python|nonce=42".toByteArray(Charsets.UTF_8)
        val validMac = computeHmacSha256(sessionAuthKey, requestPayload)
        val badMac = validMac.copyOf().apply { this[0] = (this[0].toInt() xor 0xFF).toByte() }
        val hmacOk = MessageDigest.isEqual(validMac, computeHmacSha256(sessionAuthKey, requestPayload)) &&
            !MessageDigest.isEqual(badMac, computeHmacSha256(sessionAuthKey, requestPayload))

        // 2. Real AES-256-GCM E2E workspace sync envelope on temp disk + tamper rejection
        val syncKey = ByteArray(32).also(secureRandom::nextBytes)
        val iv = ByteArray(12).also(secureRandom::nextBytes)
        val aad = "qaz-sync-v1|proj-01|src/main.py|v2".toByteArray(Charsets.UTF_8)
        val plaintext = "print('QAZ Link E2E encrypted sync verified')\n".toByteArray(Charsets.UTF_8)

        val tempDir = Files.createTempDirectory("qaz_phase10_sync_").toFile()
        var roundTripOk = false
        var tamperRejected = false
        var envelopeSize = 0
        try {
            val ciphertext = encryptAesGcm(syncKey, iv, aad, plaintext)
            val envFile = File(tempDir, "sync_object.qazenc")
            envFile.writeBytes(iv + ciphertext)
            val loaded = envFile.readBytes()
            envelopeSize = loaded.size
            val loadedIv = loaded.copyOfRange(0, 12)
            val loadedCt = loaded.copyOfRange(12, loaded.size)
            val decrypted = decryptAesGcm(syncKey, loadedIv, aad, loadedCt)
            roundTripOk = decrypted.contentEquals(plaintext)

            val tamperedCt = loadedCt.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 0x01).toByte() }
            tamperRejected = runCatching { decryptAesGcm(syncKey, loadedIv, aad, tamperedCt) }.isFailure
        } finally {
            tempDir.deleteRecursively()
        }

        // 3. Unauthenticated & revoked peer rejection gate
        val session = QazLinkPeerSession(
            pairingId = "pair-desk-01",
            peerDeviceId = "android-a53",
            peerLabel = "Galaxy A53 5G",
            hostEndpoint = "127.0.0.1",
            grantedScopes = setOf(QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL),
            issuedAtEpochMs = now - 5_000L,
            expiresAtEpochMs = now + 300_000L,
            revoked = false,
            lastVerifiedNonce = 41L,
        )
        val unauthDeny = QazLinkProtocolEngine.authorizeRemoteRequest(
            session,
            QazLinkRemoteRequest("r1", "pair-desk-01", "android-a53", QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, "python.eval", 42L, now, mutualAuthVerified = false, userApprovedTool = true),
            now,
        )
        val revokedDeny = QazLinkProtocolEngine.authorizeRemoteRequest(
            session.copy(revoked = true),
            QazLinkRemoteRequest("r2", "pair-desk-01", "android-a53", QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, "python.eval", 42L, now, mutualAuthVerified = true, userApprovedTool = true),
            now,
        )
        val denyOk = !unauthDeny.allowed && !revokedDeny.allowed

        val allOk = contractAudit.allPassed && hmacOk && roundTripOk && tamperRejected && denyOk
        return QazDesktopPhase10SelfTestResult(
            contractAudit = contractAudit,
            hmacMutualAuthVerified = hmacOk,
            aesGcmSyncRoundTripPassed = roundTripOk,
            aesGcmTamperRejected = tamperRejected,
            unauthenticatedAndRevokedBlocked = denyOk,
            encryptedEnvelopeBytes = envelopeSize,
            allPassed = allOk,
            summary = "hmacAuth=$hmacOk | aesGcmRoundTrip=$roundTripOk (${envelopeSize}B) | " +
                "tamperRejected=$tamperRejected | unauthRevokeBlocked=$denyOk | offlineAuth=${contractAudit.offlineModeAuthoritativeVerified}",
        )
    }
}
