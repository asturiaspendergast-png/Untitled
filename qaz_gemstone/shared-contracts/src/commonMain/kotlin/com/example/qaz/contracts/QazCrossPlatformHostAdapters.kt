package com.example.qaz.contracts

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 1 (`RV2.01`):
 * Shared KMP Host Platform Adapters & Cross-Platform Workspace Coordinator.
 *
 * Lives in `:shared-contracts` (`commonMain`) so Android (`:app`) and Windows/Linux Desktop
 * (`:desktop-app`) share one typed coordinator, OS capability model, identity policy, and
 * honest `NOT_BUILT` / `UNAVAILABLE` subsystem disclosure without ever faking unbuilt backends.
 */

enum class QazHostOsFamily(val id: String, val displayLabel: String) {
    ANDROID("android", "Android"),
    WINDOWS_11("windows_11", "Windows 11"),
    LINUX("linux", "Linux Desktop"),
    MACOS("macos", "macOS"),
    UNKNOWN("unknown", "Unknown Host OS"),
}

enum class QazSubsystemStatusState(val badge: String) {
    AVAILABLE("AVAILABLE"),
    DEGRADED_FALLBACK("DEGRADED FALLBACK"),
    NOT_BUILT("NOT BUILT"),
    UNAVAILABLE("UNAVAILABLE"),
    BLOCKED("BLOCKED"),
}

enum class QazWorkspaceSection(val id: String, val title: String) {
    OVERVIEW("overview", "Deck Overview"),
    CAPABILITIES("capabilities", "Capabilities"),
    STORAGE_PATHS("storage_paths", "Workspace Paths"),
    PORTABLE_PROJECTS("portable_projects", "Portable .qazproj"),
    SUBSYSTEMS("subsystems", "Subsystems"),
    CONTRACT_AUDIT("contract_audit", "Contract Self-Test"),
}

data class QazHostRuntimeInfo(
    val osFamily: QazHostOsFamily,
    val surface: QazPlatformSurfaceId,
    val osName: String,
    val osVersion: String,
    val cpuArch: String,
    val runtimeVersion: String,
    val availableRamMb: Long,
    val isDesktopHost: Boolean,
    val offlineFirstDefault: Boolean = true,
)

data class QazWorkspaceDirectoryMap(
    val configDir: String,
    val persistentProjectsDir: String,
    val runtimeStateDir: String,
    val cacheDir: String,
    val modelsDir: String,
    val logicalTiers: Map<String, String>,
) {
    /**
     * Remaster v2.0 Phase 0 & Phase 1 invariant:
     * Persistent L4 Python storage must never reside under a disposable cache directory,
     * and non-Android hosts must never leak Android `/data/user/0` or `/data/data` paths.
     */
    fun satisfiesStorageIntegrity(osFamily: QazHostOsFamily): Boolean {
        val l4 = logicalTiers["L4_PYTHON_STORAGE"].orEmpty()
        val l4NotInCache = l4.isNotBlank() &&
            !l4.contains("XDG_CACHE_HOME", ignoreCase = true) &&
            !l4.contains("/.cache/", ignoreCase = true) &&
            !l4.contains("\\cache\\", ignoreCase = true)
        val noAndroidLeakOnDesktop = osFamily == QazHostOsFamily.ANDROID ||
            listOf(configDir, persistentProjectsDir, runtimeStateDir, cacheDir, modelsDir, l4).none {
                it.startsWith("/data/user/") || it.startsWith("/data/data/")
            }
        return l4NotInCache && noAndroidLeakOnDesktop
    }
}

data class QazSubsystemStatusCard(
    val subsystemId: String,
    val title: String,
    val state: QazSubsystemStatusState,
    val plannedPhase: String,
    val detail: String,
)

/**
 * Typed platform adapter interfaces (Remaster v2.0 Spec §2.4).
 */
interface QazSystemCapabilityProbeAdapter {
    fun probeRuntimeInfo(): QazHostRuntimeInfo
    fun appIdentity(): QazAppIdentityContract
    fun isNativePtyLibraryPresent(): Boolean
}

interface QazWorkspaceDirectoryAdapter {
    fun resolveDirectoryMap(): QazWorkspaceDirectoryMap
}

interface QazSubsystemReadinessAdapter {
    fun inspectSubsystems(): List<QazSubsystemStatusCard>
}

interface QazHostPlatformBundle {
    val systemProbe: QazSystemCapabilityProbeAdapter
    val directoryAdapter: QazWorkspaceDirectoryAdapter
    val subsystemAdapter: QazSubsystemReadinessAdapter
}

data class QazSharedWorkspaceState(
    val identity: QazAppIdentityContract,
    val runtimeInfo: QazHostRuntimeInfo,
    val directoryMap: QazWorkspaceDirectoryMap,
    val storageIntegrityPassed: Boolean,
    val capabilityDecisions: List<QazFeatureCapabilityDecision>,
    val subsystems: List<QazSubsystemStatusCard>,
    val contractCompatibility: QazContractCompatibilityResult,
    val activeSection: QazWorkspaceSection = QazWorkspaceSection.OVERVIEW,
    val diagnosticLog: List<String> = emptyList(),
)

/**
 * Shared platform-neutral coordinator instantiated identically by Android (`:app`)
 * and Windows/Linux JVM Desktop (`:desktop-app`).
 */
class QazSharedWorkspaceCoordinator(
    private val platformBundle: QazHostPlatformBundle,
) {
    private var currentState: QazSharedWorkspaceState = buildInitialState()

    val state: QazSharedWorkspaceState
        get() = currentState

    private fun buildInitialState(): QazSharedWorkspaceState {
        val runtime = platformBundle.systemProbe.probeRuntimeInfo()
        val identity = platformBundle.systemProbe.appIdentity()
        val dirs = platformBundle.directoryAdapter.resolveDirectoryMap()
        val storageOk = dirs.satisfiesStorageIntegrity(runtime.osFamily)
        val caps = QazCapabilityNegotiator.negotiate(
            surface = runtime.surface,
            primaryAbi = runtime.cpuArch,
            availableRamMb = runtime.availableRamMb,
            nativeLibraryPresent = platformBundle.systemProbe.isNativePtyLibraryPresent(),
            isDesktopModeActive = runtime.isDesktopHost,
        )
        val subsystems = platformBundle.subsystemAdapter.inspectSubsystems()
        val compat = QazContractSerializationSuite.runSelfCompatibilitySuite()

        val initialLog = listOf(
            "[BOOT] QAZ GEMSTONE ${identity.displayBetaVersion} (vc=${identity.monotonicPackageCode}, api=${identity.contractApiVersion})",
            "[HOST] ${runtime.osFamily.displayLabel} · ${runtime.osName} ${runtime.osVersion} · arch=${runtime.cpuArch} · RAM=${runtime.availableRamMb}MB",
            "[POLICY] Offline-first=${runtime.offlineFirstDefault} · storageIntegrity=$storageOk · contracts=${if (compat.passed) "PASS" else "FAIL"} (${compat.checkedVectors} vectors)",
            "[HONESTY] Unbuilt subsystems explicitly reported: ${subsystems.count { it.state == QazSubsystemStatusState.NOT_BUILT || it.state == QazSubsystemStatusState.UNAVAILABLE || it.state == QazSubsystemStatusState.BLOCKED }}",
        )

        return QazSharedWorkspaceState(
            identity = identity,
            runtimeInfo = runtime,
            directoryMap = dirs,
            storageIntegrityPassed = storageOk,
            capabilityDecisions = caps,
            subsystems = subsystems,
            contractCompatibility = compat,
            activeSection = QazWorkspaceSection.OVERVIEW,
            diagnosticLog = initialLog,
        )
    }

    fun selectSection(section: QazWorkspaceSection): QazSharedWorkspaceState {
        currentState = currentState.copy(
            activeSection = section,
            diagnosticLog = (currentState.diagnosticLog + "[NAV] Switched shared workspace section -> ${section.title}").takeLast(40),
        )
        return currentState
    }

    fun runContractVerification(): QazSharedWorkspaceState {
        val compat = QazContractSerializationSuite.runSelfCompatibilitySuite()
        val envelope = QazVersionedContractEnvelope(
            schemaVersion = QazContractSerializationSuite.CURRENT_SCHEMA_VERSION,
            contractApiVersion = currentState.identity.contractApiVersion,
            contractType = "rv2_phase1_vertical_slice",
            applicationId = currentState.identity.applicationId,
            displayBetaVersion = currentState.identity.displayBetaVersion,
            releaseOrdinal = currentState.identity.releaseOrdinal,
            monotonicPackageCode = currentState.identity.monotonicPackageCode,
            payload = mapOf(
                "hostOs" to currentState.runtimeInfo.osFamily.id,
                "surface" to currentState.runtimeInfo.surface.id,
                "arch" to currentState.runtimeInfo.cpuArch,
                "storageIntegrity" to currentState.storageIntegrityPassed.toString(),
            ),
        )
        val roundTripOk = QazContractSerializationSuite.deserialize(
            QazContractSerializationSuite.serialize(envelope),
        ).getOrNull() == envelope

        val msg = "[AUDIT] KMP :shared-contracts self-test=${if (compat.passed && roundTripOk) "PASS" else "FAIL"} " +
            "(vectors=${compat.checkedVectors}, hostRoundTrip=$roundTripOk, storageIntegrity=${currentState.storageIntegrityPassed})"
        currentState = currentState.copy(
            contractCompatibility = compat,
            diagnosticLog = (currentState.diagnosticLog + msg).takeLast(40),
        )
        return currentState
    }

    fun formatSummaryReport(): String = buildString {
        val s = currentState
        appendLine("=== QAZ GEMSTONE SHARED WORKSPACE VERTICAL SLICE (RV2.01) ===")
        appendLine("Identity : ${s.identity.applicationId} · ${s.identity.displayBetaVersion} (vc=${s.identity.monotonicPackageCode})")
        appendLine("Host     : ${s.runtimeInfo.osFamily.displayLabel} (${s.runtimeInfo.osName} ${s.runtimeInfo.osVersion}) · ${s.runtimeInfo.cpuArch}")
        appendLine("Surface  : ${s.runtimeInfo.surface.displayName} · desktopHost=${s.runtimeInfo.isDesktopHost} · offlineFirst=${s.runtimeInfo.offlineFirstDefault}")
        appendLine("Storage  : integrity=${s.storageIntegrityPassed} · L4=${s.directoryMap.logicalTiers["L4_PYTHON_STORAGE"].orEmpty()}")
        appendLine("Contracts: ${if (s.contractCompatibility.passed) "PASS" else "FAIL"} (${s.contractCompatibility.checkedVectors} vectors)")
        appendLine("Subsystems:")
        s.subsystems.forEach { sub ->
            appendLine("  • [${sub.state.badge}] ${sub.title} (${sub.plannedPhase}) — ${sub.detail}")
        }
    }.trimEnd()
}
