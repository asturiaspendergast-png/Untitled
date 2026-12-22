package com.example.qaz.engines

import com.example.BuildConfig
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

data class QazPwaPairingSession(
    val pairingEnabled: Boolean,
    val sessionId: String,
    val ephemeralSecretHex: String,
    val allowedOrigins: Set<String>,
    val readOnlyEnforced: Boolean = true,
)

data class QazPwaSignedRequest(
    val origin: String,
    val timestampEpochMs: Long,
    val nonce: String,
    val path: String,
    val signatureHex: String,
)

data class QazPwaVerificationResult(
    val accepted: Boolean,
    val reason: String,
    val mirrorSnapshot: Map<String, String> = emptyMap(),
)

/**
 * Qphase 47: Browser PWA Companion Signed Local-Pairing Protocol & State Mirror.
 *
 * Implements strictly opt-in, local-loopback-only (`127.0.0.1` / `localhost`) read-only
 * companion request signing (HMAC-SHA256 with ephemeral SecureRandom session secret),
 * origin verification, timestamp skew bounds (+/- 60s), and nonce replay protection.
 */
object QazPwaSignedPairingProtocolEngine {

    private const val MAX_CLOCK_SKEW_MS = 60_000L
    private const val MAX_SEEN_NONCES = 256

    private val seenNonces = LinkedHashSet<String>()
    private var activeSession: QazPwaPairingSession = QazPwaPairingSession(
        pairingEnabled = false,
        sessionId = "inactive",
        ephemeralSecretHex = "",
        allowedOrigins = setOf("http://127.0.0.1", "http://localhost"),
        readOnlyEnforced = true,
    )

    fun currentSession(): QazPwaPairingSession = activeSession

    fun startOptInSession(): QazPwaPairingSession {
        val rng = SecureRandom()
        val secretBytes = ByteArray(32).also { rng.nextBytes(it) }
        val idBytes = ByteArray(6).also { rng.nextBytes(it) }
        seenNonces.clear()
        activeSession = QazPwaPairingSession(
            pairingEnabled = true,
            sessionId = "qaz-pwa-" + idBytes.joinToString("") { "%02x".format(it) },
            ephemeralSecretHex = secretBytes.joinToString("") { "%02x".format(it) },
            allowedOrigins = setOf("http://127.0.0.1", "http://localhost"),
            readOnlyEnforced = true,
        )
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "pwa_pair_start",
            summary = "Started opt-in local-only PWA pairing session ${activeSession.sessionId} (read-only)",
            outcome = "OK",
        )
        return activeSession
    }

    fun revokeSession() {
        seenNonces.clear()
        activeSession = QazPwaPairingSession(
            pairingEnabled = false,
            sessionId = "revoked",
            ephemeralSecretHex = "",
            allowedOrigins = setOf("http://127.0.0.1", "http://localhost"),
            readOnlyEnforced = true,
        )
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "pwa_pair_revoke",
            summary = "Revoked local PWA pairing session & purged nonce cache",
            outcome = "OK",
        )
    }

    fun signLocalRequest(
        origin: String,
        path: String,
        timestampEpochMs: Long = System.currentTimeMillis(),
        nonce: String = generateNonce(),
        secretHex: String = activeSession.ephemeralSecretHex,
    ): QazPwaSignedRequest {
        val canonical = canonicalPayload(origin, timestampEpochMs, nonce, path)
        val sig = hmacSha256Hex(secretHex, canonical)
        return QazPwaSignedRequest(
            origin = origin,
            timestampEpochMs = timestampEpochMs,
            nonce = nonce,
            path = path,
            signatureHex = sig,
        )
    }

    fun verifyAndServeMirror(
        request: QazPwaSignedRequest,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): QazPwaVerificationResult {
        val session = activeSession
        if (!session.pairingEnabled || session.ephemeralSecretHex.isBlank()) {
            return QazPwaVerificationResult(false, "Pairing disabled (opt-in required).")
        }
        if (!isLoopbackOriginAllowed(request.origin, session.allowedOrigins)) {
            return QazPwaVerificationResult(false, "Rejected non-loopback or disallowed origin: ${request.origin}")
        }
        if (!request.path.startsWith("/mirror/")) {
            return QazPwaVerificationResult(false, "Read-only mirror boundary: path must start with /mirror/.")
        }
        if (abs(nowEpochMs - request.timestampEpochMs) > MAX_CLOCK_SKEW_MS) {
            return QazPwaVerificationResult(false, "Request timestamp outside +/- 60s skew window.")
        }
        if (request.nonce.length < 8) {
            return QazPwaVerificationResult(false, "Nonce too short (minimum 8 chars).")
        }
        if (request.nonce in seenNonces) {
            return QazPwaVerificationResult(false, "Replay detected: nonce '${request.nonce}' already consumed.")
        }

        val expected = hmacSha256Hex(
            session.ephemeralSecretHex,
            canonicalPayload(request.origin, request.timestampEpochMs, request.nonce, request.path),
        )
        val validSig = MessageDigest.isEqual(
            expected.lowercase(Locale.US).toByteArray(Charsets.UTF_8),
            request.signatureHex.lowercase(Locale.US).toByteArray(Charsets.UTF_8),
        )
        if (!validSig) {
            return QazPwaVerificationResult(false, "HMAC-SHA256 signature verification failed.")
        }

        if (seenNonces.size >= MAX_SEEN_NONCES) {
            seenNonces.iterator().let { it.next(); it.remove() }
        }
        seenNonces.add(request.nonce)

        val snapshot = linkedMapOf(
            "sessionId" to session.sessionId,
            "versionName" to BuildConfig.VERSION_NAME,
            "qphaseCompleted" to "${QazPhaseMasterplanCatalog.completedQphaseCount()}/50",
            "governorProfile" to QazThermalAndFrameGovernor.state.value.profile.label,
            "readOnly" to "true",
        )
        return QazPwaVerificationResult(
            accepted = true,
            reason = "Verified HMAC-SHA256, loopback origin, and fresh nonce.",
            mirrorSnapshot = snapshot,
        )
    }

    fun isLoopbackOriginAllowed(origin: String, allowedPrefixes: Set<String>): Boolean {
        val norm = origin.trim().lowercase(Locale.US)
        return allowedPrefixes.any { prefix ->
            norm == prefix || norm.startsWith("$prefix:")
        }
    }

    fun formatCliReport(session: QazPwaPairingSession = activeSession): String = buildString {
        appendLine("=== QAZ BROWSER PWA SIGNED LOCAL-PAIRING PROTOCOL (Qphase 47) ===")
        appendLine("State   : Enabled=${session.pairingEnabled} · Session=${session.sessionId} · ReadOnly=${session.readOnlyEnforced}")
        appendLine("Origins : ${session.allowedOrigins.joinToString(", ")} (loopback only)")
        appendLine("Nonces  : ${seenNonces.size} tracked for replay protection")
        append("Usage: qaz-pwa-pair [status|start|selftest|revoke]")
    }

    private fun canonicalPayload(origin: String, ts: Long, nonce: String, path: String): String =
        "${origin.trim().lowercase(Locale.US)}|$ts|$nonce|$path"

    private fun generateNonce(): String {
        val bytes = ByteArray(12).also { SecureRandom().nextBytes(it) }
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hmacSha256Hex(secretHex: String, message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secretHex.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(message.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
