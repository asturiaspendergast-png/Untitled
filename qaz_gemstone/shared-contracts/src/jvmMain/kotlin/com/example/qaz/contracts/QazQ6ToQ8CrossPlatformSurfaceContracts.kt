package com.example.qaz.contracts

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Q-Phase Q6, Q7, and Q8 Platform-Neutral Contracts & Validators (`Q6.001`–`Q8.015`).
 *
 * Resides in KMP `:shared-contracts` (`jvmMain`) with ZERO `android.*`, `androidx.*`, or UI imports,
 * shared cleanly across Android (`:app`) and Windows 11 / Linux JVM Desktop (`:desktop-app`).
 */

enum class QazWindowsShellKind(
    val executable: String,
    val displayTitle: String,
    val isPosixCompatible: Boolean,
) {
    POWERSHELL_7("pwsh.exe", "PowerShell 7+ (Core)", false),
    WINDOWS_POWERSHELL_5_1("powershell.exe", "Windows PowerShell 5.1", false),
    CMD_EXE("cmd.exe", "Windows Command Prompt (cmd.exe)", false),
}

enum class QazWindowsArchitectureTarget(
    val id: String,
    val supportTier: String,
    val installerSuffix: String,
) {
    X64_PRIMARY("x64", "PRIMARY_TARGET (Q6.002)", "win-x64.msi"),
    ARM64_SEPARATE("arm64", "SEPARATE_EVALUATION_TARGET (Q6.002)", "win-arm64.msi"),
}

data class QazWindowsPathValidationResult(
    val valid: Boolean,
    val normalizedWindowsPath: String,
    val rejectedReason: String? = null,
    val containsDriveLetter: Boolean = false,
    val isUncPath: Boolean = false,
)

data class QazWindowsEditionCompatibilityRow(
    val editionName: String,
    val minBuildNumber: String,
    val architecture: QazWindowsArchitectureTarget,
    val conPtySupported: Boolean,
    val packageFormats: List<String>,
    val testStatus: String,
)

object QazWindows11DesktopContracts {

    private val windowsReservedBaseNames = setOf(
        "CON", "PRN", "AUX", "NUL",
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9",
    )

    private val invalidWindowsFileChars = setOf('<', '>', '"', '|', '?', '*')

    fun validateAndNormalizeWindowsPath(
        rawPath: String,
        workspaceRootWin: String = "C:\\Users\\Operator\\AppData\\Local\\QAZGemstone\\workspace",
        allowUncPaths: Boolean = false,
        isKnownReparseOrJunctionOutsideRoot: Boolean = false,
    ): QazWindowsPathValidationResult {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty()) {
            return QazWindowsPathValidationResult(false, "", "Empty Windows path rejected.")
        }
        if (trimmed.contains('\u0000') || trimmed.any { it.code in 1..31 }) {
            return QazWindowsPathValidationResult(false, "", "Control or NUL character rejected in Windows path.")
        }
        val lower = trimmed.lowercase()
        if (lower.startsWith("/data/data") || lower.startsWith("/data/user/0") || lower.contains("\\data\\user\\0")) {
            return QazWindowsPathValidationResult(
                valid = false,
                normalizedWindowsPath = "",
                rejectedReason = "Android private path (/data/data or /data/user/0) must never be exposed in Windows UI or adapter (Q6.003).",
            )
        }
        if (isKnownReparseOrJunctionOutsideRoot) {
            return QazWindowsPathValidationResult(
                valid = false,
                normalizedWindowsPath = "",
                rejectedReason = "NTFS junction or symlink reparse point escaping workspace root rejected (Q6.006).",
            )
        }

        val backslashed = trimmed.replace('/', '\\')
        val isUnc = backslashed.startsWith("\\\\")
        if (isUnc && !allowUncPaths) {
            return QazWindowsPathValidationResult(
                valid = false,
                normalizedWindowsPath = backslashed,
                rejectedReason = "UNC network path ($backslashed) rejected by default local workspace containment policy (Q6.006).",
                isUncPath = true,
            )
        }

        val hasDrive = Regex("^[A-Za-z]:\\\\.*").matches(backslashed)
        val combined = if (hasDrive || isUnc) {
            backslashed
        } else {
            "${workspaceRootWin.trimEnd('\\')}\\${backslashed.trimStart('\\')}"
        }

        val segments = combined
            .removePrefix("\\\\")
            .split('\\')
            .filter { it.isNotEmpty() }

        for ((index, seg) in segments.withIndex()) {
            if (index == 0 && Regex("^[A-Za-z]:$").matches(seg)) continue
            if (seg == ".." || seg == ".") {
                return QazWindowsPathValidationResult(
                    valid = false,
                    normalizedWindowsPath = combined,
                    rejectedReason = "Relative traversal segment '$seg' rejected in Windows workspace path (Q6.006).",
                    containsDriveLetter = hasDrive,
                    isUncPath = isUnc,
                )
            }
            if (seg.any { it in invalidWindowsFileChars } || seg.contains(':')) {
                return QazWindowsPathValidationResult(
                    valid = false,
                    normalizedWindowsPath = combined,
                    rejectedReason = "Illegal Windows filename character or alternate data stream colon in '$seg' (Q6.006).",
                    containsDriveLetter = hasDrive,
                    isUncPath = isUnc,
                )
            }
            val baseName = seg.substringBefore('.').trim().uppercase()
            if (baseName in windowsReservedBaseNames) {
                return QazWindowsPathValidationResult(
                    valid = false,
                    normalizedWindowsPath = combined,
                    rejectedReason = "Windows reserved device name '$baseName' rejected in segment '$seg' (Q6.006).",
                    containsDriveLetter = hasDrive,
                    isUncPath = isUnc,
                )
            }
        }

        val normalizedRoot = workspaceRootWin.trimEnd('\\')
        if (!isUnc && !combined.equals(normalizedRoot, ignoreCase = true) &&
            !combined.lowercase().startsWith("${normalizedRoot.lowercase()}\\")
        ) {
            return QazWindowsPathValidationResult(
                valid = false,
                normalizedWindowsPath = combined,
                rejectedReason = "Windows path '$combined' escapes configured workspace root '$normalizedRoot' (Q6.006).",
                containsDriveLetter = hasDrive,
                isUncPath = false,
            )
        }

        return QazWindowsPathValidationResult(
            valid = true,
            normalizedWindowsPath = combined,
            rejectedReason = null,
            containsDriveLetter = true,
            isUncPath = isUnc,
        )
    }

    fun classifyCommandForWindowsShell(
        commandName: String,
        shell: QazWindowsShellKind = QazWindowsShellKind.POWERSHELL_7,
    ): String {
        val clean = commandName.trim().lowercase()
        val linuxOnlyCommands = setOf("apt", "apt-get", "dpkg", "systemctl", "journalctl", "chmod", "chown", "lsblk", "uname")
        val qazCrossPlatformBuiltins = setOf("help", "qaz-doctor", "qaz-platform", "qaz-ocarina", "qaz-arrange", "pwd", "ls", "cat", "mkdir", "rm", "sha256sum")
        return when {
            clean in qazCrossPlatformBuiltins ->
                "SUPPORTED_QAZ_BUILTIN (${shell.displayTitle})"
            clean in linuxOnlyCommands ->
                "UNSUPPORTED_ON_WINDOWS_SHELL ($clean is a POSIX/Linux command; not natively available in ${shell.executable} without WSL2)"
            shell == QazWindowsShellKind.POWERSHELL_7 || shell == QazWindowsShellKind.WINDOWS_POWERSHELL_5_1 ->
                "WINDOWS_POWERSHELL_HOST_DISPATCH (${shell.executable} via ConPTY)"
            else ->
                "WINDOWS_CMD_HOST_DISPATCH (cmd.exe via ConPTY)"
        }
    }

    fun windows11CompatibilityTable(): List<QazWindowsEditionCompatibilityRow> = listOf(
        QazWindowsEditionCompatibilityRow(
            editionName = "Windows 11 Pro / Home 23H2 & 24H2 (x64)",
            minBuildNumber = "10.0.22631 / 10.0.26100",
            architecture = QazWindowsArchitectureTarget.X64_PRIMARY,
            conPtySupported = true,
            packageFormats = listOf(".msi", ".exe"),
            testStatus = "JVM VERTICAL SLICE BUILT · MSI INSTALLER NOT BUILT (Requires Windows x64 CI runner for native .msi/.exe)",
        ),
        QazWindowsEditionCompatibilityRow(
            editionName = "Windows 11 Enterprise / Education 23H2+ (x64)",
            minBuildNumber = "10.0.22631",
            architecture = QazWindowsArchitectureTarget.X64_PRIMARY,
            conPtySupported = true,
            packageFormats = listOf(".msi"),
            testStatus = "JVM VERTICAL SLICE BUILT · MSI INSTALLER NOT BUILT",
        ),
        QazWindowsEditionCompatibilityRow(
            editionName = "Windows 11 on ARM (Snapdragon X / ARM64)",
            minBuildNumber = "10.0.26100",
            architecture = QazWindowsArchitectureTarget.ARM64_SEPARATE,
            conPtySupported = true,
            packageFormats = listOf(".msi (ARM64 separate evaluation)"),
            testStatus = "EXPERIMENTAL / NOT TESTED ON ARM64 WINDOWS HARDWARE (Q6.002)",
        ),
    )
}

data class QazLinuxXdgDirectories(
    val configHome: String,
    val dataHome: String,
    val cacheHome: String,
    val stateHome: String,
) {
    fun allPaths(): List<String> = listOf(configHome, dataHome, cacheHome, stateHome)
}

data class QazLinuxShellDiscoveryResult(
    val selectedShellPath: String,
    val availableShells: List<String>,
    val bashPresent: Boolean,
    val fallbackUsed: Boolean,
    val diagnosticNote: String,
)

data class QazLinuxDistroSupportRow(
    val distroName: String,
    val versionBaseline: String,
    val architecture: String,
    val packageFormat: String,
    val displayProtocols: String,
    val supportStatus: String,
    val testStatus: String,
)

object QazLinuxDesktopContracts {

    private const val APP_DIR_SLUG = "qaz-gemstone"

    fun resolveXdgDirectories(
        userHome: String = "/home/operator",
        env: Map<String, String> = emptyMap(),
    ): QazLinuxXdgDirectories {
        val cleanHome = userHome.trim().trimEnd('/').ifEmpty { "/home/operator" }
        require(!cleanHome.startsWith("/data/user/") && !cleanHome.startsWith("/data/data/")) {
            "Linux XDG directory resolver must never use Android /data/user or /data/data paths (Q7.003)."
        }

        fun resolveEnvOrFallback(envKey: String, defaultSuffix: String): String {
            val raw = env[envKey]?.trim()?.trimEnd('/').orEmpty()
            val base = if (raw.startsWith("/")) raw else "$cleanHome/$defaultSuffix"
            return "$base/$APP_DIR_SLUG"
        }

        return QazLinuxXdgDirectories(
            configHome = resolveEnvOrFallback("XDG_CONFIG_HOME", ".config"),
            dataHome = resolveEnvOrFallback("XDG_DATA_HOME", ".local/share"),
            cacheHome = resolveEnvOrFallback("XDG_CACHE_HOME", ".cache"),
            stateHome = resolveEnvOrFallback("XDG_STATE_HOME", ".local/state"),
        )
    }

    fun discoverPosixShell(
        preferredShellEnv: String?,
        installedExecutablePaths: Set<String>,
    ): QazLinuxShellDiscoveryResult {
        val candidateOrder = listOfNotNull(
            preferredShellEnv?.trim()?.takeIf { it.isNotEmpty() },
            "/bin/bash",
            "/usr/bin/bash",
            "/bin/zsh",
            "/usr/bin/zsh",
            "/bin/sh",
            "/usr/bin/sh",
            "/bin/dash",
        ).distinct()

        val available = candidateOrder.filter { it in installedExecutablePaths }
        val bashFound = available.any { it.endsWith("/bash") }
        val selected = available.firstOrNull() ?: "/bin/sh"
        val fallback = preferredShellEnv != null && selected != preferredShellEnv

        val note = when {
            available.isEmpty() ->
                "No external POSIX shell binary found in probe set; falling back to QAZ embedded rootless builtin evaluator (Q7.005)."
            !bashFound ->
                "Selected POSIX shell '$selected' (bash is not installed; bash-only extensions are disabled gracefully, Q7.005)."
            fallback ->
                "Preferred shell '$preferredShellEnv' unavailable; selected '$selected' (Q7.005)."
            else ->
                "Selected verified POSIX shell '$selected'."
        }

        return QazLinuxShellDiscoveryResult(
            selectedShellPath = selected,
            availableShells = available,
            bashPresent = bashFound,
            fallbackUsed = fallback || available.isEmpty(),
            diagnosticNote = note,
        )
    }

    fun validateLinuxWorkspacePath(
        xdgDataRoot: String,
        candidateRelativePath: String,
        resolvesToSymlinkOutsideRoot: Boolean = false,
    ): Result<String> = runCatching {
        if (candidateRelativePath.contains('\u0000')) {
            throw SecurityException("NUL byte rejected in Linux workspace path.")
        }
        if (resolvesToSymlinkOutsideRoot) {
            throw SecurityException("Unauthorized symlink or mount escape outside XDG root '$xdgDataRoot' rejected (Q7.006).")
        }
        val cleanRoot = xdgDataRoot.trim().trimEnd('/')
        require(cleanRoot.startsWith("/") && !cleanRoot.startsWith("/data/user/")) {
            "Invalid Linux XDG root: $cleanRoot"
        }
        val cleanRel = candidateRelativePath.trim()
        if (cleanRel.startsWith("/")) {
            throw SecurityException("Absolute path '$cleanRel' rejected; Linux workspace requires root-relative paths (Q7.006).")
        }
        val segments = cleanRel.split('/').filter { it.isNotEmpty() && it != "." }
        if (segments.any { it == ".." }) {
            throw SecurityException("Parent traversal ('..') rejected in Linux workspace path '$candidateRelativePath' (Q7.006).")
        }
        if (segments.isEmpty()) cleanRoot else "$cleanRoot/${segments.joinToString("/")}"
    }

    fun linuxDistributionSupportMatrix(): List<QazLinuxDistroSupportRow> = listOf(
        QazLinuxDistroSupportRow(
            distroName = "Ubuntu LTS (Initial Supported Desktop Baseline)",
            versionBaseline = "22.04 LTS / 24.04 LTS",
            architecture = "x86_64",
            packageFormat = ".deb (Initial Linux release format — Q7.008)",
            displayProtocols = "Wayland & X11 tested separately (Q7.013)",
            supportStatus = "JVM VERTICAL SLICE BUILT · .DEB INSTALLER NOT BUILT",
            testStatus = "DESKTOP JVM TESTS PASSING (Requires Linux x86_64 CI runner for .deb packaging)",
        ),
        QazLinuxDistroSupportRow(
            distroName = "Debian Stable (Bookworm) / Linux Mint",
            versionBaseline = "Debian 12+",
            architecture = "x86_64",
            packageFormat = ".deb",
            displayProtocols = "Wayland / X11",
            supportStatus = "EXPERIMENTAL UNTIL DISTRO ACCEPTANCE PASSES (Q7.002)",
            testStatus = "NOT TESTED ON TARGET DISTRO",
        ),
        QazLinuxDistroSupportRow(
            distroName = "Fedora Workstation / RHEL Derivatives",
            versionBaseline = "Fedora 40+",
            architecture = "x86_64 · aarch64",
            packageFormat = ".rpm (Deferred until after .deb acceptance — Q7.008)",
            displayProtocols = "Wayland primary / XWayland",
            supportStatus = "EXPERIMENTAL / DEFERRED",
            testStatus = "NOT TESTED ON TARGET DISTRO",
        ),
        QazLinuxDistroSupportRow(
            distroName = "AppImage / Flatpak Universal Formats",
            versionBaseline = "Freedesktop Runtime 23.08+",
            architecture = "x86_64",
            packageFormat = ".AppImage / Flatpak (Separate sandbox permission model — Q7.009)",
            displayProtocols = "Wayland / X11 Portal",
            supportStatus = "EXPERIMENTAL EVALUATION ONLY (Q7.009)",
            testStatus = "NOT TESTED (Never declared supported before portal/filesystem tests pass)",
        ),
    )
}

enum class QazBrowserCompanionUseCase(val summary: String) {
    WORKSPACE_DASHBOARD_AND_SETTINGS_MIRROR(
        "Constrained project dashboard, read/export workspace viewer, and settings mirror (excludes unrestricted local shell or raw filesystem access — Q8.001)."
    ),
}

data class QazSignedConnectorRequest(
    val origin: String,
    val capabilityId: String,
    val nonce: String,
    val timestampEpochMs: Long,
    val payloadJson: String,
    val bearerSessionToken: String,
    val hmacSha256Hex: String,
)

data class QazSignedConnectorVerificationResult(
    val accepted: Boolean,
    val auditCode: String,
    val reason: String,
)

data class QazCrossTargetParityRow(
    val capability: QazFeatureCapabilityId,
    val androidStatus: String,
    val windows11Status: String,
    val linuxDesktopStatus: String,
    val browserCompanionStatus: String,
)

object QazBrowserCompanionContracts {

    const val REMOTE_CONNECTOR_ENABLED_BY_DEFAULT: Boolean = false
    const val MAX_SIGNATURE_CLOCK_SKEW_MS: Long = 60_000L

    private val allowedLocalConnectorOrigins = setOf(
        "https://localhost:8443",
        "http://localhost:8080",
        "http://127.0.0.1:8080",
    )

    private val permittedConnectorCapabilities = setOf(
        "workspace.dashboard.read",
        "workspace.settings.mirror",
        "workspace.manifest.export",
        "companion.status.read",
    )

    private val staticCacheSafeExtensions = setOf(
        ".html", ".css", ".js", ".wasm", ".svg", ".png", ".webp", ".woff2", ".ttf",
    )

    private val sensitiveCacheBlockedPatterns = listOf(
        ".env", "secret", "token", "credential", "password", "auth", "private", ".gguf", "audit_log", "memory_vault",
    )

    fun verifySignedConnectorRequest(
        request: QazSignedConnectorRequest,
        connectorExplicitlyPairedAndEnabled: Boolean = REMOTE_CONNECTOR_ENABLED_BY_DEFAULT,
        sharedPairingSecret: String,
        nowEpochMs: Long,
        seenNonces: MutableSet<String>,
    ): QazSignedConnectorVerificationResult {
        if (!connectorExplicitlyPairedAndEnabled) {
            return QazSignedConnectorVerificationResult(
                accepted = false,
                auditCode = "CONNECTOR_DISABLED_BY_DEFAULT",
                reason = "Remote/local browser connector is disabled by default and requires explicit authenticated pairing (Q8.005).",
            )
        }
        if (request.origin.trim() !in allowedLocalConnectorOrigins) {
            return QazSignedConnectorVerificationResult(
                accepted = false,
                auditCode = "ORIGIN_REJECTED",
                reason = "Origin '${request.origin}' is not in the approved localhost connector origin list (Q8.006).",
            )
        }
        if (request.bearerSessionToken.trim().length < 16 || sharedPairingSecret.trim().length < 16) {
            return QazSignedConnectorVerificationResult(
                accepted = false,
                auditCode = "AUTH_TOKEN_INVALID",
                reason = "Missing or weak pairing session token/secret rejected (Q8.006).",
            )
        }
        if (request.capabilityId !in permittedConnectorCapabilities) {
            return QazSignedConnectorVerificationResult(
                accepted = false,
                auditCode = "CAPABILITY_DENIED",
                reason = "Capability '${request.capabilityId}' is outside the narrow connector allowlist; arbitrary shell/file actions are prohibited (Q8.006).",
            )
        }
        val skew = kotlin.math.abs(nowEpochMs - request.timestampEpochMs)
        if (skew > MAX_SIGNATURE_CLOCK_SKEW_MS) {
            return QazSignedConnectorVerificationResult(
                accepted = false,
                auditCode = "TIMESTAMP_EXPIRED",
                reason = "Request timestamp skew (${skew}ms) exceeds ${MAX_SIGNATURE_CLOCK_SKEW_MS}ms replay window (Q8.006).",
            )
        }
        val cleanNonce = request.nonce.trim()
        if (cleanNonce.length < 8 || !seenNonces.add(cleanNonce)) {
            return QazSignedConnectorVerificationResult(
                accepted = false,
                auditCode = "REPLAY_NONCE_REJECTED",
                reason = "Duplicate or malformed request nonce '$cleanNonce' blocked by replay protection (Q8.006).",
            )
        }

        val expectedHmac = computeCanonicalHmacSha256(
            origin = request.origin,
            capabilityId = request.capabilityId,
            nonce = cleanNonce,
            timestampEpochMs = request.timestampEpochMs,
            payloadJson = request.payloadJson,
            bearerSessionToken = request.bearerSessionToken,
            sharedPairingSecret = sharedPairingSecret,
        )
        if (!MessageDigest.isEqual(
                expectedHmac.toByteArray(StandardCharsets.UTF_8),
                request.hmacSha256Hex.trim().lowercase().toByteArray(StandardCharsets.UTF_8),
            )
        ) {
            return QazSignedConnectorVerificationResult(
                accepted = false,
                auditCode = "SIGNATURE_MISMATCH",
                reason = "HMAC-SHA256 request signature verification failed (Q8.006).",
            )
        }

        return QazSignedConnectorVerificationResult(
            accepted = true,
            auditCode = "CONNECTOR_REQUEST_ACCEPTED",
            reason = "Verified origin, token, capability '${request.capabilityId}', freshness, nonce, and HMAC-SHA256 signature.",
        )
    }

    fun computeCanonicalHmacSha256(
        origin: String,
        capabilityId: String,
        nonce: String,
        timestampEpochMs: Long,
        payloadJson: String,
        bearerSessionToken: String,
        sharedPairingSecret: String,
    ): String {
        val canonicalPayload = listOf(
            origin.trim(),
            capabilityId.trim(),
            nonce.trim(),
            timestampEpochMs.toString(),
            bearerSessionToken.trim(),
            payloadJson,
        ).joinToString("\n")
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(sharedPairingSecret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        val digest = mac.doFinal(canonicalPayload.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isPathSafeForPwaOfflineCache(resourcePath: String): Boolean {
        val clean = resourcePath.trim().lowercase()
        if (clean.isEmpty() || clean.contains("..")) return false
        if (sensitiveCacheBlockedPatterns.any { clean.contains(it) }) return false
        if (clean.startsWith("/api/") || clean.startsWith("/workspace/private/")) return false
        return staticCacheSafeExtensions.any { clean.endsWith(it) }
    }

    fun canActivateWebOcarinaMicrophone(
        userExplicitlyToggledMicOn: Boolean,
        browserMediaPermissionGranted: Boolean,
        uploadsOrRetainsRawAudio: Boolean = false,
    ): Boolean = userExplicitlyToggledMicOn && browserMediaPermissionGranted && !uploadsOrRetainsRawAudio

    fun buildCapabilityParityTable(): List<QazCrossTargetParityRow> {
        val androidDecisions = QazCapabilityNegotiator.negotiate(
            surface = QazPlatformSurfaceId.ANDROID_HANDHELD,
            primaryAbi = "arm64-v8a",
            availableRamMb = 4096L,
            nativeLibraryPresent = true,
            isDesktopModeActive = true,
        ).associateBy { it.capability }

        val winDecisions = QazCapabilityNegotiator.negotiate(
            surface = QazPlatformSurfaceId.WINDOWS_11_NATIVE,
            primaryAbi = "x86_64",
            availableRamMb = 8192L,
            nativeLibraryPresent = true,
            isDesktopModeActive = true,
        ).associateBy { it.capability }

        val linuxDecisions = QazCapabilityNegotiator.negotiate(
            surface = QazPlatformSurfaceId.LINUX_NATIVE,
            primaryAbi = "x86_64",
            availableRamMb = 8192L,
            nativeLibraryPresent = true,
            isDesktopModeActive = true,
        ).associateBy { it.capability }

        val webDecisions = QazCapabilityNegotiator.negotiate(
            surface = QazPlatformSurfaceId.WEB_BROWSER_PWA,
            primaryAbi = "wasm32",
            availableRamMb = 2048L,
            nativeLibraryPresent = false,
            isDesktopModeActive = true,
        ).associateBy { it.capability }

        return QazFeatureCapabilityId.entries.map { cap ->
            QazCrossTargetParityRow(
                capability = cap,
                androidStatus = androidDecisions.getValue(cap).availability.name,
                windows11Status = winDecisions.getValue(cap).availability.name,
                linuxDesktopStatus = linuxDecisions.getValue(cap).availability.name,
                browserCompanionStatus = webDecisions.getValue(cap).availability.name,
            )
        }
    }
}
