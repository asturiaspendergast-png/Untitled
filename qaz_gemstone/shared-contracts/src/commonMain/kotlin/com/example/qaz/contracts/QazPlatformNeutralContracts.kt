package com.example.qaz.contracts

/**
 * Pure platform-neutral domain models, semantic contract versioning, capability negotiation,
 * and service interfaces for QAZ GEMSTONE (Q-Phase Q3.014, Q4.001–Q4.015 & Remaster v2.0 RV2.01).
 *
 * CRITICAL ARCHITECTURE RULE:
 * Compiled inside KMP `:shared-contracts` (`commonMain`) with ZERO `android.*`, `androidx.*`,
 * `Activity`, `Context`, `DocumentFile`, or platform UI dependencies on the classpath.
 */
object QazContractVersionPolicy {
    const val CONTRACT_API_VERSION: String = "1.0.0"
    const val MIN_RELEASE_ORDINAL: Int = 100
    const val MIN_OBSERVED_ANDROID_VERSION_CODE: Int = 24

    fun isCompatibleMajor(version: String): Boolean =
        version.trim().substringBefore('.') == CONTRACT_API_VERSION.substringBefore('.')

    fun formatBetaLabelPure(ordinal: Int, channel: String = "Beta"): String {
        require(ordinal >= MIN_RELEASE_ORDINAL) {
            "Release ordinal must be >= $MIN_RELEASE_ORDINAL (got $ordinal)"
        }
        val cleanChannel = channel.trim().ifEmpty { "Beta" }
        val major = ordinal / 100
        val minor = ordinal % 100
        val minorStr = if (minor == 0) "0" else minor.toString().padStart(2, '0')
        return "${cleanChannel}_Version $major.$minorStr"
    }
}

data class QazAppIdentityContract(
    val applicationId: String,
    val namespace: String,
    val displayBetaVersion: String,
    val releaseOrdinal: Int,
    val monotonicPackageCode: Int,
    val contractApiVersion: String = QazContractVersionPolicy.CONTRACT_API_VERSION,
)

enum class QazPlatformSurfaceId(
    val id: String,
    val displayName: String,
    val isDesktopWindowSurface: Boolean,
    val supportsNativeProcessPty: Boolean,
) {
    ANDROID_HANDHELD("android_handheld", "Android Phone & Foldable", false, true),
    ANDROID_DEX_TABLET("android_dex_tablet", "Android Tablet & Samsung DeX", true, true),
    CHROMEOS_ARC("chromeos_arc", "ChromeOS (Play-Enabled Models)", true, true),
    WINDOWS_11_NATIVE("windows_11_native", "Windows 11 Native Desktop", true, true),
    LINUX_NATIVE("linux_native", "Linux Native Desktop", true, true),
    MACOS_COMPANION("macos_companion", "macOS Companion", true, true),
    WEB_BROWSER_PWA("web_browser_pwa", "Web / PWA Browser Companion", true, false),
}

enum class QazFeatureCapabilityId(
    val id: String,
    val title: String,
) {
    NATIVE_POSIX_OR_CONPTY("native_pty", "Native Process Shell / PTY"),
    EMBEDDED_64BIT_GGUF_INFERENCE("embedded_gguf_jni", "Embedded 64-Bit Local GGUF Inference"),
    LOOPBACK_LOCAL_AI_BRIDGE("loopback_ai", "127.0.0.1 Local AI Loopback Service"),
    SCOPED_DOCUMENT_STORAGE("scoped_storage", "Scoped Workspace & Document Grants"),
    TOUCH_OCARINA_SYNTHESIS("touch_ocarina", "Touch Acoustic Ocarina Synthesis"),
    OPT_IN_MIC_BREATH_ENVELOPE("mic_breath_envelope", "Opt-In Local Microphone Breath Envelope"),
    DESKTOP_GRID_ICON_DRAG("desktop_grid_drag", "Movable Snap-to-Grid Desktop Icons"),
}

enum class QazCapabilityAvailability {
    AVAILABLE,
    DEGRADED_FALLBACK,
    UNAVAILABLE,
}

data class QazFeatureCapabilityDecision(
    val capability: QazFeatureCapabilityId,
    val availability: QazCapabilityAvailability,
    val explanation: String,
    val safeFallback: String,
)

data class QazPluginDescriptorContract(
    val pluginId: String,
    val displayName: String,
    val version: String,
    val requestedCapabilities: Set<String>,
    val allowsDynamicCodeLoading: Boolean = false,
) {
    init {
        require(!allowsDynamicCodeLoading) {
            "Q10.013 Policy Violation: Dynamic executable (.dex/.jar/.so) plugin loading is prohibited."
        }
    }
}

data class QazTerminalSessionContract(
    val sessionId: String,
    val logicalTierLevel: Int,
    val workingDirectory: String,
    val columns: Int = 80,
    val rows: Int = 24,
    val isAlive: Boolean = true,
)

data class QazModelMetadataContract(
    val modelId: String,
    val fileName: String,
    val quantization: String,
    val expectedSizeBytes: Long,
    val expectedSha256Hex: String,
    val pinnedCommitSha: String,
    val promptTemplateFamily: String,
    val licenseSpdx: String,
) {
    val isPinResolved: Boolean
        get() = pinnedCommitSha.length == 40 &&
            pinnedCommitSha.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } &&
            expectedSha256Hex.length == 64 &&
            expectedSha256Hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } &&
            expectedSizeBytes > 0L
}

data class QazWorkspacePathContract(
    val logicalTierLevel: Int,
    val relativePath: String,
    val isReadMostlyTier: Boolean,
) {
    fun isSafeRelativePath(): Boolean {
        val normalized = relativePath.replace('\\', '/').trim()
        if (normalized.isEmpty()) return false
        if (normalized.startsWith("/") || normalized.startsWith("\\\\")) return false
        if (Regex("^[A-Za-z]:").containsMatchIn(normalized)) return false
        val segments = normalized.split('/').filter { it.isNotEmpty() }
        return segments.none { it == "." || it == ".." }
    }
}

/**
 * Explicit Feature Capability Negotiator (Q4.012, Q5.007, Q8.003).
 * Never assumes every target supports every feature; provides deterministic availability,
 * explanation, and safe fallback without load-time crashes.
 */
object QazCapabilityNegotiator {

    fun negotiate(
        surface: QazPlatformSurfaceId,
        primaryAbi: String,
        availableRamMb: Long,
        nativeLibraryPresent: Boolean,
        isDesktopModeActive: Boolean,
    ): List<QazFeatureCapabilityDecision> {
        val is64BitAbi = primaryAbi in setOf("arm64-v8a", "x86_64", "amd64", "aarch64")
        return QazFeatureCapabilityId.entries.map { cap ->
            when (cap) {
                QazFeatureCapabilityId.NATIVE_POSIX_OR_CONPTY -> when {
                    surface == QazPlatformSurfaceId.WEB_BROWSER_PWA -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.UNAVAILABLE,
                        explanation = "Browser sandbox prohibits arbitrary host shell and native POSIX PTY.",
                        safeFallback = "Render read-only command catalog and workspace viewer unless paired with an authenticated local connector.",
                    )
                    nativeLibraryPresent -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.AVAILABLE,
                        explanation = "Native PTY library loaded for $primaryAbi.",
                        safeFallback = "Rootless process shell bridge.",
                    )
                    else -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.DEGRADED_FALLBACK,
                        explanation = "Optional native C++ PTY binary not bundled; rootless Kotlin /system/bin/sh bridge active.",
                        safeFallback = "Kotlin rootless shell bridge + built-in command dispatcher.",
                    )
                }

                QazFeatureCapabilityId.EMBEDDED_64BIT_GGUF_INFERENCE -> when {
                    surface == QazPlatformSurfaceId.WEB_BROWSER_PWA -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.UNAVAILABLE,
                        explanation = "Android JNI GGUF runtime does not run inside a browser tab.",
                        safeFallback = "Use local loopback AI connector or offline rule builder.",
                    )
                    !is64BitAbi -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.UNAVAILABLE,
                        explanation = "32-bit ABI ($primaryAbi) detected; 64-bit embedded GGUF JNI is disabled to prevent load-time crashes (Q5.007).",
                        safeFallback = "Disable embedded JNI load and keep offline rule builder / loopback mode.",
                    )
                    availableRamMb < 1536L -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.UNAVAILABLE,
                        explanation = "Available RAM (${availableRamMb} MB) is below safe local GGUF headroom threshold.",
                        safeFallback = "Recommend SmolLM2 360M or keep embedded inference unloaded.",
                    )
                    !nativeLibraryPresent -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.UNAVAILABLE,
                        explanation = "libqazllama.so is not packaged in this no-NDK build.",
                        safeFallback = "Report Embedded JNI as UNAVAILABLE honestly without silently substituting cloud calls.",
                    )
                    else -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.AVAILABLE,
                        explanation = "64-bit ABI ($primaryAbi) and RAM budget (${availableRamMb} MB) verified for embedded GGUF.",
                        safeFallback = "Reduce context length to 1024/2048 under thermal pressure.",
                    )
                }

                QazFeatureCapabilityId.LOOPBACK_LOCAL_AI_BRIDGE -> QazFeatureCapabilityDecision(
                    capability = cap,
                    availability = QazCapabilityAvailability.AVAILABLE,
                    explanation = "127.0.0.1 loopback transport is available when a local server is running.",
                    safeFallback = "Remain offline with deterministic diagnostic guidance when 127.0.0.1 is closed.",
                )

                QazFeatureCapabilityId.SCOPED_DOCUMENT_STORAGE -> when (surface) {
                    QazPlatformSurfaceId.WEB_BROWSER_PWA -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.DEGRADED_FALLBACK,
                        explanation = "Browser uses quota-bounded origin storage with explicit JSON export/import.",
                        safeFallback = "Explicit file download/upload instead of direct host filesystem paths.",
                    )
                    else -> QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.AVAILABLE,
                        explanation = "Canonical L1–L4 app-private workspace and scoped document grants active.",
                        safeFallback = "Prompt user re-authorization if an external SAF grant is revoked.",
                    )
                }

                QazFeatureCapabilityId.TOUCH_OCARINA_SYNTHESIS -> QazFeatureCapabilityDecision(
                    capability = cap,
                    availability = QazCapabilityAvailability.AVAILABLE,
                    explanation = "Pure PCM acoustic vessel synthesis works offline without microphone permission.",
                    safeFallback = "Visual resonance rings when audio output is muted.",
                )

                QazFeatureCapabilityId.OPT_IN_MIC_BREATH_ENVELOPE -> QazFeatureCapabilityDecision(
                    capability = cap,
                    availability = QazCapabilityAvailability.DEGRADED_FALLBACK,
                    explanation = "Off by default; requires explicit user toggle and runtime microphone permission.",
                    safeFallback = "Touch-only note sustain and manual breath pulse button.",
                )

                QazFeatureCapabilityId.DESKTOP_GRID_ICON_DRAG -> if (isDesktopModeActive) {
                    QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.AVAILABLE,
                        explanation = "Desktop Mode active: application icons can be dragged and snapped to grid.",
                        safeFallback = "Reset layout preset to default coordinates.",
                    )
                } else {
                    QazFeatureCapabilityDecision(
                        capability = cap,
                        availability = QazCapabilityAvailability.UNAVAILABLE,
                        explanation = "Mobile Mode active: ordinary shortcuts are locked to prevent accidental rearrangement (Q14.002).",
                        safeFallback = "Only the in-app QAZ Companion Orb remains movable in Mobile Mode.",
                    )
                }
            }
        }
    }
}

/**
 * Platform-neutral service contracts (Q4.004).
 */
interface QazFilesystemGatewayContract {
    fun resolveCanonicalTierPath(tierLevel: Int, relativePath: String): Result<String>
    fun listTierEntries(tierLevel: Int, relativeDir: String = ""): Result<List<String>>
    fun isPathContainedInTier(tierLevel: Int, candidatePath: String): Boolean
}

interface QazTerminalSessionGatewayContract {
    fun activeBackendDescription(): String
    fun isNativePtyAvailable(): Boolean
    fun validateWorkingDirectorySwitch(tierLevel: Int, targetRelativePath: String): Result<String>
}

interface QazPermissionGatewayContract {
    fun declaredInstallTimePermissions(): List<String>
    fun hasZeroProhibitedBroadPermissions(): Boolean
}

interface QazSecureStorageGatewayContract {
    fun putRedactedDiagnosticNote(key: String, rawValue: String): Boolean
    fun getRedactedDiagnosticNote(key: String): String?
}

interface QazAudioHapticsGatewayContract {
    fun playOcarinaToneHz(frequencyHz: Float, durationMs: Int, vibratoDepth: Float = 0f): Boolean
    fun triggerSemanticHapticPulse(eventKey: String): Boolean
}
