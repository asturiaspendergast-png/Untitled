package com.example.qaz.contracts

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 10 (`RV2.10`, P2):
 * QAZ Link Phone-to-Desktop QR Pairing, Mutually Authenticated LAN Transport,
 * Capability-Level Permissions, Revocation/Expiry/Audit Log, and End-to-End Encrypted
 * Portable Workspace Sync with Content-Hash Conflict Resolution.
 *
 * Exit Criterion (Spec §15 Phase 10):
 * - No unauthenticated remote execution or file access.
 * - Offline mode remains authoritative and continues to function without pairing or cloud.
 *
 * Strictly Android-free (`commonMain`) for shared Android + Windows 11 + Linux desktop execution.
 */
enum class QazLinkCapabilityScope(
    val id: String,
    val label: String,
    val requiresPerToolApproval: Boolean,
) {
    READ_STATUS_ONLY("status.read", "Read Host Capabilities & Status", false),
    WORKSPACE_SYNC_FILES("sync.workspace", "E2E Encrypted Workspace Sync", true),
    REMOTE_PYTHON_KERNEL("exec.python", "Remote Desktop Python Kernel", true),
    REMOTE_MODEL_INFERENCE("exec.model", "Remote Desktop Local AI Inference", true),
    REMOTE_AVATAR_RENDER("render.avatar", "Remote Desktop Avatar Render", false),
}

enum class QazLinkExecutionOrigin(val badge: String) {
    LOCAL_DEVICE("LOCAL"),
    REMOTE_PAIRED_DESKTOP("REMOTE (QAZ LINK)"),
}

data class QazLinkQrPairingTicket(
    val protocolVersion: String = "1.0.0",
    val pairingId: String,
    val hostDeviceName: String,
    val hostEndpoint: String,
    val port: Int,
    val hostFingerprintSha256: String,
    val ephemeralChallengeHex: String,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val lanOnlyEnforced: Boolean = true,
)

data class QazLinkPeerSession(
    val pairingId: String,
    val peerDeviceId: String,
    val peerLabel: String,
    val hostEndpoint: String,
    val grantedScopes: Set<QazLinkCapabilityScope>,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val revoked: Boolean = false,
    val lastVerifiedNonce: Long = 0L,
    val perToolApprovalRequired: Boolean = true,
)

data class QazLinkRemoteRequest(
    val requestId: String,
    val pairingId: String,
    val peerDeviceId: String,
    val requestedScope: QazLinkCapabilityScope,
    val toolAction: String,
    val nonce: Long,
    val timestampEpochMs: Long,
    val mutualAuthVerified: Boolean,
    val userApprovedTool: Boolean,
)

data class QazLinkAccessDecision(
    val allowed: Boolean,
    val origin: QazLinkExecutionOrigin,
    val reason: String,
    val auditEntry: QazLinkAuditLogEntry,
)

data class QazLinkAuditLogEntry(
    val timestampEpochMs: Long,
    val pairingId: String,
    val peerDeviceId: String,
    val action: String,
    val scopeId: String,
    val outcome: String,
    val detail: String,
)

data class QazSyncObjectRecord(
    val relativePath: String,
    val contentSha256: String,
    val versionNumber: Long,
    val modifiedEpochMs: Long,
    val sizeBytes: Long,
    val originDeviceId: String,
)

enum class QazSyncConflictResolutionStrategy(val label: String) {
    KEEP_LOCAL_AUTHORITATIVE("Keep Local (Offline Authoritative)"),
    ACCEPT_REMOTE_VERIFIED("Accept Verified Remote"),
    DUPLICATE_BOTH_CONFLICT_COPY("Preserve Both (.conflict Copy)"),
}

data class QazSyncConflict(
    val relativePath: String,
    val localVersion: QazSyncObjectRecord,
    val remoteVersion: QazSyncObjectRecord,
    val recommendedStrategy: QazSyncConflictResolutionStrategy = QazSyncConflictResolutionStrategy.KEEP_LOCAL_AUTHORITATIVE,
)

data class QazSyncPlan(
    val pushToRemote: List<QazSyncObjectRecord>,
    val pullFromRemote: List<QazSyncObjectRecord>,
    val conflicts: List<QazSyncConflict>,
    val excludedPaths: List<String>,
    val localAuthoritativeOffline: Boolean = true,
)

data class QazLinkSyncAuditReport(
    val protocolVersion: String,
    val qrRoundTripVerified: Boolean,
    val lanOnlyGuardVerified: Boolean,
    val unauthenticatedBlockedVerified: Boolean,
    val expiredSessionBlockedVerified: Boolean,
    val revokedPeerBlockedVerified: Boolean,
    val replayNonceBlockedVerified: Boolean,
    val scopeAndToolApprovalEnforced: Boolean,
    val syncSecretExclusionVerified: Boolean,
    val conflictDetectionVerified: Boolean,
    val offlineModeAuthoritativeVerified: Boolean,
    val allPassed: Boolean,
)

object QazLinkProtocolEngine {

    const val PROTOCOL_VERSION: String = "1.0.0"

    private val EXCLUDED_SYNC_DIR_PREFIXES: Set<String> = setOf(
        ".venv/", "venv/", "__pycache__/", ".git/objects/", "cache/", ".cache/", "models/", "build/",
    )

    private val EXCLUDED_SYNC_FILE_NAMES: Set<String> = setOf(
        ".env", ".env.local", "id_rsa", "id_ed25519", "id_ecdsa", "known_hosts_private", "credentials.json", "secrets.json",
    )

    private val EXCLUDED_SYNC_EXTENSIONS: Set<String> = setOf(
        ".key", ".pem", ".p12", ".jks", ".keystore", ".gguf", ".onnx", ".tflite", ".bin", ".glb", ".vrm", ".pck",
    )

    /**
     * Validates that a QAZ Link endpoint is strictly loopback or RFC1918/mDNS local LAN by default.
     * Public WAN hosts/IPs are blocked when `lanOnlyEnforced == true`.
     */
    fun isLocalLanOrLoopbackEndpoint(host: String): Boolean {
        val h = host.trim().lowercase()
        if (h.isEmpty() || h.contains("..") || h.contains('/') || h.contains('@') || h.contains(' ')) return false
        if (h == "localhost" || h == "127.0.0.1" || h == "::1" || h.endsWith(".local") || h.endsWith(".lan")) {
            return true
        }
        val octets = h.split('.')
        if (octets.size == 4 && octets.all { it.toIntOrNull() in 0..255 }) {
            val a = octets[0].toInt()
            val b = octets[1].toInt()
            return a == 10 ||
                a == 127 ||
                (a == 192 && b == 168) ||
                (a == 172 && b in 16..31)
        }
        return false
    }

    /**
     * Serializes a pairing ticket into a QR-friendly `qazlink://pair?...` URI (never contains static secrets).
     */
    fun buildQrPairingUri(ticket: QazLinkQrPairingTicket): String {
        require(ticket.port in 1024..65535) { "Pairing port must be unprivileged (1024..65535)" }
        require(!ticket.lanOnlyEnforced || isLocalLanOrLoopbackEndpoint(ticket.hostEndpoint)) {
            "QAZ Link defaults to LAN/loopback only; rejected non-LAN host '${ticket.hostEndpoint}'"
        }
        return "qazlink://pair?" +
            "v=${ticket.protocolVersion}" +
            "&id=${ticket.pairingId}" +
            "&name=${ticket.hostDeviceName.replace(" ", "%20")}" +
            "&host=${ticket.hostEndpoint}" +
            "&port=${ticket.port}" +
            "&fp=${ticket.hostFingerprintSha256}" +
            "&chal=${ticket.ephemeralChallengeHex}" +
            "&iat=${ticket.issuedAtEpochMs}" +
            "&exp=${ticket.expiresAtEpochMs}" +
            "&lan=${ticket.lanOnlyEnforced}"
    }

    /**
     * Parses and validates a `qazlink://pair?...` URI. Rejects malformed URIs, non-LAN endpoints,
     * invalid SHA-256 fingerprints, or already-expired tickets.
     */
    fun parseQrPairingUri(uri: String, nowEpochMs: Long): QazLinkQrPairingTicket? {
        if (!uri.startsWith("qazlink://pair?")) return null
        val query = uri.removePrefix("qazlink://pair?")
        val params = query.split('&').mapNotNull { kv ->
            val eq = kv.indexOf('=')
            if (eq <= 0) null else kv.substring(0, eq) to kv.substring(eq + 1)
        }.toMap()

        val version = params["v"] ?: return null
        val id = params["id"]?.takeIf { it.matches(Regex("[a-zA-Z0-9._-]{4,64}")) } ?: return null
        val name = params["name"]?.replace("%20", " ")?.takeIf { it.isNotBlank() } ?: return null
        val host = params["host"] ?: return null
        val port = params["port"]?.toIntOrNull()?.takeIf { it in 1024..65535 } ?: return null
        val fp = params["fp"]?.takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) } ?: return null
        val chal = params["chal"]?.takeIf { it.matches(Regex("[a-fA-F0-9]{32,128}")) } ?: return null
        val iat = params["iat"]?.toLongOrNull() ?: return null
        val exp = params["exp"]?.toLongOrNull() ?: return null
        val lanOnly = params["lan"]?.toBooleanStrictOrNull() ?: true

        if (lanOnly && !isLocalLanOrLoopbackEndpoint(host)) return null
        if (exp <= iat || nowEpochMs > exp) return null

        return QazLinkQrPairingTicket(
            protocolVersion = version,
            pairingId = id,
            hostDeviceName = name,
            hostEndpoint = host,
            port = port,
            hostFingerprintSha256 = fp,
            ephemeralChallengeHex = chal,
            issuedAtEpochMs = iat,
            expiresAtEpochMs = exp,
            lanOnlyEnforced = lanOnly,
        )
    }

    /**
     * Authorizes a remote QAZ Link request against mutual auth, revocation, expiry, anti-replay
     * nonce monotonicity, LAN-only endpoint enforcement, capability scope, and per-tool approval.
     */
    fun authorizeRemoteRequest(
        session: QazLinkPeerSession?,
        request: QazLinkRemoteRequest,
        nowEpochMs: Long,
    ): QazLinkAccessDecision {
        fun deny(reason: String): QazLinkAccessDecision = QazLinkAccessDecision(
            allowed = false,
            origin = QazLinkExecutionOrigin.LOCAL_DEVICE,
            reason = reason,
            auditEntry = QazLinkAuditLogEntry(
                timestampEpochMs = nowEpochMs,
                pairingId = request.pairingId,
                peerDeviceId = request.peerDeviceId,
                action = request.toolAction,
                scopeId = request.requestedScope.id,
                outcome = "DENY",
                detail = reason,
            ),
        )

        if (!request.mutualAuthVerified) {
            return deny("Unauthenticated remote request rejected (mutual auth HMAC/mTLS verification required)")
        }
        if (session == null || session.pairingId != request.pairingId || session.peerDeviceId != request.peerDeviceId) {
            return deny("Unknown or mismatched pairing session")
        }
        if (session.revoked) {
            return deny("Paired device '${session.peerDeviceId}' has been revoked")
        }
        if (nowEpochMs > session.expiresAtEpochMs) {
            return deny("Pairing session expired at ${session.expiresAtEpochMs}")
        }
        if (!isLocalLanOrLoopbackEndpoint(session.hostEndpoint)) {
            return deny("Non-LAN endpoint '${session.hostEndpoint}' blocked by default LAN-only policy")
        }
        if (request.nonce <= session.lastVerifiedNonce) {
            return deny("Replay nonce rejected (nonce=${request.nonce} <= last=${session.lastVerifiedNonce})")
        }
        if (request.requestedScope !in session.grantedScopes) {
            return deny("Capability '${request.requestedScope.id}' not granted to paired peer")
        }
        if (session.perToolApprovalRequired && request.requestedScope.requiresPerToolApproval && !request.userApprovedTool) {
            return deny("Per-tool user approval required for '${request.toolAction}'")
        }

        return QazLinkAccessDecision(
            allowed = true,
            origin = QazLinkExecutionOrigin.REMOTE_PAIRED_DESKTOP,
            reason = "Authorized via QAZ Link mutual auth (${request.requestedScope.id})",
            auditEntry = QazLinkAuditLogEntry(
                timestampEpochMs = nowEpochMs,
                pairingId = session.pairingId,
                peerDeviceId = session.peerDeviceId,
                action = request.toolAction,
                scopeId = request.requestedScope.id,
                outcome = "ALLOW",
                detail = "Mutually authenticated LAN request approved (nonce=${request.nonce})",
            ),
        )
    }

    /**
     * Spec §10.2 sync filter: blocks path traversal, API keys, private SSH keys, caches, venvs,
     * model weights, and large avatar binaries from default encrypted workspace sync.
     */
    fun isPathAllowedForDefaultSync(relativePath: String): Boolean {
        val norm = relativePath.trim().replace('\\', '/')
        if (norm.isEmpty() || norm.startsWith("/") || norm.contains("..") || norm.contains('\u0000')) {
            return false
        }
        val lower = norm.lowercase()
        if (EXCLUDED_SYNC_DIR_PREFIXES.any { lower.startsWith(it) || lower.contains("/$it") }) {
            return false
        }
        val fileName = lower.substringAfterLast('/')
        if (fileName in EXCLUDED_SYNC_FILE_NAMES) {
            return false
        }
        if (EXCLUDED_SYNC_EXTENSIONS.any { fileName.endsWith(it) }) {
            return false
        }
        return true
    }

    /**
     * Computes a deterministic sync plan using immutable content SHA-256 hashes & version numbers.
     * Local storage always stays authoritative when offline; divergent hashes raise explicit conflicts.
     */
    fun computeSyncPlan(
        localRecords: List<QazSyncObjectRecord>,
        remoteRecords: List<QazSyncObjectRecord>,
    ): QazSyncPlan {
        val excluded = mutableListOf<String>()
        val safeLocal = localRecords.filter { rec ->
            val ok = isPathAllowedForDefaultSync(rec.relativePath)
            if (!ok) excluded += rec.relativePath
            ok
        }.associateBy { it.relativePath }

        val safeRemote = remoteRecords.filter { rec ->
            val ok = isPathAllowedForDefaultSync(rec.relativePath)
            if (!ok) excluded += rec.relativePath
            ok
        }.associateBy { it.relativePath }

        val push = mutableListOf<QazSyncObjectRecord>()
        val pull = mutableListOf<QazSyncObjectRecord>()
        val conflicts = mutableListOf<QazSyncConflict>()

        val allPaths = (safeLocal.keys + safeRemote.keys).sorted()
        for (path in allPaths) {
            val l = safeLocal[path]
            val r = safeRemote[path]
            when {
                l != null && r == null -> push += l
                l == null && r != null -> pull += r
                l != null && r != null -> {
                    if (l.contentSha256 != r.contentSha256) {
                        when {
                            l.versionNumber > r.versionNumber -> push += l
                            r.versionNumber > l.versionNumber -> pull += r
                            else -> conflicts += QazSyncConflict(
                                relativePath = path,
                                localVersion = l,
                                remoteVersion = r,
                                recommendedStrategy = QazSyncConflictResolutionStrategy.KEEP_LOCAL_AUTHORITATIVE,
                            )
                        }
                    }
                }
            }
        }
        return QazSyncPlan(
            pushToRemote = push,
            pullFromRemote = pull,
            conflicts = conflicts,
            excludedPaths = excluded.distinct(),
            localAuthoritativeOffline = true,
        )
    }

    fun runPhase10ContractAudit(nowEpochMs: Long = 1_760_000_000_000L): QazLinkSyncAuditReport {
        val fp = "a".repeat(64)
        val chal = "f".repeat(32)
        val ticket = QazLinkQrPairingTicket(
            pairingId = "pair-lan-001",
            hostDeviceName = "QAZ-Workstation-Linux",
            hostEndpoint = "192.168.1.42",
            port = 54321,
            hostFingerprintSha256 = fp,
            ephemeralChallengeHex = chal,
            issuedAtEpochMs = nowEpochMs - 5_000L,
            expiresAtEpochMs = nowEpochMs + 300_000L,
            lanOnlyEnforced = true,
        )
        val uri = buildQrPairingUri(ticket)
        val parsed = parseQrPairingUri(uri, nowEpochMs)
        val qrOk = parsed != null && parsed.pairingId == ticket.pairingId && parsed.hostFingerprintSha256 == fp

        // LAN-only guard must block public WAN IP/domains
        val lanGuardOk = isLocalLanOrLoopbackEndpoint("192.168.1.42") &&
            isLocalLanOrLoopbackEndpoint("127.0.0.1") &&
            isLocalLanOrLoopbackEndpoint("workstation.local") &&
            !isLocalLanOrLoopbackEndpoint("203.0.113.10") &&
            !isLocalLanOrLoopbackEndpoint("evil.example.com")

        val activeSession = QazLinkPeerSession(
            pairingId = ticket.pairingId,
            peerDeviceId = "android-a53-01",
            peerLabel = "Galaxy A53 5G",
            hostEndpoint = ticket.hostEndpoint,
            grantedScopes = setOf(QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, QazLinkCapabilityScope.WORKSPACE_SYNC_FILES),
            issuedAtEpochMs = nowEpochMs - 5_000L,
            expiresAtEpochMs = nowEpochMs + 300_000L,
            revoked = false,
            lastVerifiedNonce = 10L,
            perToolApprovalRequired = true,
        )

        // 1. Unauthenticated blocked
        val unauth = authorizeRemoteRequest(
            activeSession,
            QazLinkRemoteRequest("req-1", ticket.pairingId, "android-a53-01", QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, "python.eval", 11L, nowEpochMs, mutualAuthVerified = false, userApprovedTool = true),
            nowEpochMs,
        )
        // 2. Expired session blocked
        val expired = authorizeRemoteRequest(
            activeSession.copy(expiresAtEpochMs = nowEpochMs - 1L),
            QazLinkRemoteRequest("req-2", ticket.pairingId, "android-a53-01", QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, "python.eval", 11L, nowEpochMs, mutualAuthVerified = true, userApprovedTool = true),
            nowEpochMs,
        )
        // 3. Revoked peer blocked
        val revoked = authorizeRemoteRequest(
            activeSession.copy(revoked = true),
            QazLinkRemoteRequest("req-3", ticket.pairingId, "android-a53-01", QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, "python.eval", 11L, nowEpochMs, mutualAuthVerified = true, userApprovedTool = true),
            nowEpochMs,
        )
        // 4. Replay nonce blocked
        val replay = authorizeRemoteRequest(
            activeSession,
            QazLinkRemoteRequest("req-4", ticket.pairingId, "android-a53-01", QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, "python.eval", 10L, nowEpochMs, mutualAuthVerified = true, userApprovedTool = true),
            nowEpochMs,
        )
        // 5. Missing scope or missing per-tool approval blocked, while valid approved request succeeds
        val ungrantedScope = authorizeRemoteRequest(
            activeSession,
            QazLinkRemoteRequest("req-5", ticket.pairingId, "android-a53-01", QazLinkCapabilityScope.REMOTE_MODEL_INFERENCE, "llm.infer", 11L, nowEpochMs, mutualAuthVerified = true, userApprovedTool = true),
            nowEpochMs,
        )
        val missingApproval = authorizeRemoteRequest(
            activeSession,
            QazLinkRemoteRequest("req-6", ticket.pairingId, "android-a53-01", QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, "python.eval", 11L, nowEpochMs, mutualAuthVerified = true, userApprovedTool = false),
            nowEpochMs,
        )
        val validAllowed = authorizeRemoteRequest(
            activeSession,
            QazLinkRemoteRequest("req-7", ticket.pairingId, "android-a53-01", QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL, "python.eval", 11L, nowEpochMs, mutualAuthVerified = true, userApprovedTool = true),
            nowEpochMs,
        )
        val scopeAndApprovalOk = !ungrantedScope.allowed && !missingApproval.allowed &&
            validAllowed.allowed && validAllowed.origin == QazLinkExecutionOrigin.REMOTE_PAIRED_DESKTOP

        // 6. Sync secret/bloat exclusion + conflict detection
        val plan = computeSyncPlan(
            localRecords = listOf(
                QazSyncObjectRecord("src/main.py", "hash-local-v2", 2L, nowEpochMs, 512L, "android-a53-01"),
                QazSyncObjectRecord("qaz-project.json", "hash-proj-local", 1L, nowEpochMs, 256L, "android-a53-01"),
                QazSyncObjectRecord(".env", "secret-hash", 1L, nowEpochMs, 64L, "android-a53-01"),
                QazSyncObjectRecord("models/qwen.gguf", "big-model-hash", 1L, nowEpochMs, 4_000_000_000L, "android-a53-01"),
                QazSyncObjectRecord("../escape.txt", "traversal-hash", 1L, nowEpochMs, 32L, "android-a53-01"),
            ),
            remoteRecords = listOf(
                QazSyncObjectRecord("src/main.py", "hash-remote-v2", 2L, nowEpochMs, 520L, "linux-host-01"),
                QazSyncObjectRecord("README.md", "hash-readme-v1", 1L, nowEpochMs, 128L, "linux-host-01"),
                QazSyncObjectRecord("id_ed25519", "ssh-key-hash", 1L, nowEpochMs, 1024L, "linux-host-01"),
            ),
        )
        val exclusionOk = plan.excludedPaths.containsAll(listOf(".env", "models/qwen.gguf", "../escape.txt", "id_ed25519"))
        val conflictOk = plan.conflicts.size == 1 &&
            plan.conflicts[0].relativePath == "src/main.py" &&
            plan.conflicts[0].recommendedStrategy == QazSyncConflictResolutionStrategy.KEEP_LOCAL_AUTHORITATIVE &&
            plan.pushToRemote.any { it.relativePath == "qaz-project.json" } &&
            plan.pullFromRemote.any { it.relativePath == "README.md" }

        val offlineOk = plan.localAuthoritativeOffline &&
            authorizeRemoteRequest(null, QazLinkRemoteRequest("req-off", "none", "none", QazLinkCapabilityScope.READ_STATUS_ONLY, "local.fallback", 1L, nowEpochMs, false, false), nowEpochMs).origin == QazLinkExecutionOrigin.LOCAL_DEVICE

        val allOk = qrOk && lanGuardOk &&
            !unauth.allowed && !expired.allowed && !revoked.allowed && !replay.allowed &&
            scopeAndApprovalOk && exclusionOk && conflictOk && offlineOk

        return QazLinkSyncAuditReport(
            protocolVersion = PROTOCOL_VERSION,
            qrRoundTripVerified = qrOk,
            lanOnlyGuardVerified = lanGuardOk,
            unauthenticatedBlockedVerified = !unauth.allowed,
            expiredSessionBlockedVerified = !expired.allowed,
            revokedPeerBlockedVerified = !revoked.allowed,
            replayNonceBlockedVerified = !replay.allowed,
            scopeAndToolApprovalEnforced = scopeAndApprovalOk,
            syncSecretExclusionVerified = exclusionOk,
            conflictDetectionVerified = conflictOk,
            offlineModeAuthoritativeVerified = offlineOk,
            allPassed = allOk,
        )
    }
}
