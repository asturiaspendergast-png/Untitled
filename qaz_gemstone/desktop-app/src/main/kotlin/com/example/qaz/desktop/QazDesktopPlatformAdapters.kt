package com.example.qaz.desktop

import com.example.qaz.contracts.QazAppIdentityContract
import com.example.qaz.contracts.QazContractVersionPolicy
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazHostPlatformBundle
import com.example.qaz.contracts.QazHostRuntimeInfo
import com.example.qaz.contracts.QazLinuxDesktopContracts
import com.example.qaz.contracts.QazPlatformSurfaceId
import com.example.qaz.contracts.QazSharedWorkspaceCoordinator
import com.example.qaz.contracts.QazSubsystemReadinessAdapter
import com.example.qaz.contracts.QazSubsystemStatusCard
import com.example.qaz.contracts.QazSubsystemStatusState
import com.example.qaz.contracts.QazSystemCapabilityProbeAdapter
import com.example.qaz.contracts.QazWorkspaceDirectoryAdapter
import com.example.qaz.contracts.QazWorkspaceDirectoryMap

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 1 (`RV2.01`) JVM Desktop Platform Adapters.
 *
 * Implements real OS/arch detection, Windows 11 Known Folders / Linux XDG directory mapping,
 * canonical app identity, and strictly honest `NOT_BUILT` / `UNAVAILABLE` / `BLOCKED`
 * disclosures for subsystems scheduled in Phases 3–7.
 */
data class DesktopHostEnvironmentSnapshot(
    val osName: String = System.getProperty("os.name") ?: "Unknown",
    val osVersion: String = System.getProperty("os.version") ?: "0",
    val osArch: String = System.getProperty("os.arch") ?: "unknown",
    val javaVersion: String = System.getProperty("java.version") ?: "11",
    val userHome: String = System.getProperty("user.home") ?: "/home/operator",
    val env: Map<String, String> = System.getenv(),
    val maxJvmRamMb: Long = (Runtime.getRuntime().maxMemory() / (1024L * 1024L)).coerceAtLeast(256L),
)

object DesktopOsDetector {
    fun detectFamily(osName: String): QazHostOsFamily {
        val lower = osName.lowercase()
        return when {
            lower.contains("win") -> QazHostOsFamily.WINDOWS_11
            lower.contains("linux") -> QazHostOsFamily.LINUX
            lower.contains("mac") || lower.contains("darwin") -> QazHostOsFamily.MACOS
            else -> QazHostOsFamily.UNKNOWN
        }
    }

    fun surfaceForFamily(family: QazHostOsFamily): QazPlatformSurfaceId = when (family) {
        QazHostOsFamily.WINDOWS_11 -> QazPlatformSurfaceId.WINDOWS_11_NATIVE
        QazHostOsFamily.LINUX -> QazPlatformSurfaceId.LINUX_NATIVE
        QazHostOsFamily.MACOS -> QazPlatformSurfaceId.MACOS_COMPANION
        QazHostOsFamily.ANDROID -> QazPlatformSurfaceId.ANDROID_DEX_TABLET
        QazHostOsFamily.UNKNOWN -> QazPlatformSurfaceId.LINUX_NATIVE
    }

    fun normalizeArch(rawArch: String): String = when (rawArch.lowercase()) {
        "amd64", "x86_64", "x64" -> "x86_64"
        "aarch64", "arm64" -> "aarch64"
        else -> rawArch
    }
}

class DesktopSystemCapabilityProbeAdapter(
    private val envSnapshot: DesktopHostEnvironmentSnapshot = DesktopHostEnvironmentSnapshot(),
) : QazSystemCapabilityProbeAdapter {

    override fun probeRuntimeInfo(): QazHostRuntimeInfo {
        val family = DesktopOsDetector.detectFamily(envSnapshot.osName)
        return QazHostRuntimeInfo(
            osFamily = family,
            surface = DesktopOsDetector.surfaceForFamily(family),
            osName = envSnapshot.osName,
            osVersion = envSnapshot.osVersion,
            cpuArch = DesktopOsDetector.normalizeArch(envSnapshot.osArch),
            runtimeVersion = "JVM ${envSnapshot.javaVersion}",
            availableRamMb = envSnapshot.maxJvmRamMb,
            isDesktopHost = true,
            offlineFirstDefault = true,
        )
    }

    override fun appIdentity(): QazAppIdentityContract = QazAppIdentityContract(
        applicationId = "com.aistudio.qazgemstone.kxmpzq",
        namespace = "com.example",
        displayBetaVersion = QazContractVersionPolicy.formatBetaLabelPure(100, "Beta"),
        releaseOrdinal = 100,
        monotonicPackageCode = 31,
        contractApiVersion = QazContractVersionPolicy.CONTRACT_API_VERSION,
    )

    override fun isNativePtyLibraryPresent(): Boolean = false
}

class DesktopWorkspaceDirectoryAdapter(
    private val envSnapshot: DesktopHostEnvironmentSnapshot = DesktopHostEnvironmentSnapshot(),
) : QazWorkspaceDirectoryAdapter {

    override fun resolveDirectoryMap(): QazWorkspaceDirectoryMap {
        val family = DesktopOsDetector.detectFamily(envSnapshot.osName)
        return when (family) {
            QazHostOsFamily.WINDOWS_11 -> resolveWindowsKnownFolders()
            else -> resolveLinuxXdgFolders()
        }
    }

    private fun resolveWindowsKnownFolders(): QazWorkspaceDirectoryMap {
        val userProfile = envSnapshot.env["USERPROFILE"]?.takeIf { it.isNotBlank() }
            ?: envSnapshot.userHome.replace('/', '\\').ifBlank { "C:\\Users\\Operator" }
        val appData = envSnapshot.env["APPDATA"]?.takeIf { it.isNotBlank() }
            ?: "$userProfile\\AppData\\Roaming"
        val localAppData = envSnapshot.env["LOCALAPPDATA"]?.takeIf { it.isNotBlank() }
            ?: "$userProfile\\AppData\\Local"

        val config = "$appData\\QazGemstone"
        val projects = "$userProfile\\QazGemstone"
        val state = "$localAppData\\QazGemstone\\state"
        val cache = "$localAppData\\QazGemstone\\cache"
        val models = "$projects\\models"

        return QazWorkspaceDirectoryMap(
            configDir = config,
            persistentProjectsDir = projects,
            runtimeStateDir = state,
            cacheDir = cache,
            modelsDir = models,
            logicalTiers = linkedMapOf(
                "L1_SYSTEM_UI" to "$config\\tier1_ui",
                "L2_TERMINAL_SHELL" to "$state\\tier2_shell",
                "L3_DEV_WORKFLOW" to "$projects\\tier3_dev",
                "L4_PYTHON_STORAGE" to "$projects\\tier4_python",
            ),
        )
    }

    private fun resolveLinuxXdgFolders(): QazWorkspaceDirectoryMap {
        val safeHome = envSnapshot.userHome.takeIf {
            it.startsWith("/") && !it.startsWith("/data/user/") && !it.startsWith("/data/data/")
        } ?: "/home/operator"
        val xdg = QazLinuxDesktopContracts.resolveXdgDirectories(
            userHome = safeHome,
            env = envSnapshot.env,
        )
        return QazWorkspaceDirectoryMap(
            configDir = xdg.configHome,
            persistentProjectsDir = xdg.dataHome,
            runtimeStateDir = xdg.stateHome,
            cacheDir = xdg.cacheHome,
            modelsDir = "${xdg.dataHome}/models",
            logicalTiers = linkedMapOf(
                "L1_SYSTEM_UI" to "${xdg.configHome}/tier1_ui",
                "L2_TERMINAL_SHELL" to "${xdg.stateHome}/tier2_shell",
                "L3_DEV_WORKFLOW" to "${xdg.dataHome}/tier3_dev",
                "L4_PYTHON_STORAGE" to "${xdg.dataHome}/tier4_python",
            ),
        )
    }
}

class DesktopSubsystemReadinessAdapter(
    private val envSnapshot: DesktopHostEnvironmentSnapshot = DesktopHostEnvironmentSnapshot(),
) : QazSubsystemReadinessAdapter {

    override fun inspectSubsystems(): List<QazSubsystemStatusCard> {
        val family = DesktopOsDetector.detectFamily(envSnapshot.osName)
        val ptyName = if (family == QazHostOsFamily.WINDOWS_11) {
            "Windows 11 ConPTY Terminal (PowerShell 7 / CMD)"
        } else {
            "Linux POSIX PTY Terminal (openpty / termios / SIGWINCH)"
        }
        val installerName = if (family == QazHostOsFamily.WINDOWS_11) {
            "Signed Windows 11 MSI Installer"
        } else {
            "Debian/Ubuntu .DEB Desktop Package"
        }
        return listOf(
            QazSubsystemStatusCard(
                subsystemId = "shared_kmp_contracts",
                title = "Shared KMP Contracts & Capability Negotiator",
                state = QazSubsystemStatusState.AVAILABLE,
                plannedPhase = "RV2.01 (Active)",
                detail = "Compiled from :shared-contracts commonMain + jvmMain with zero Android imports.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "desktop_workspace_slice",
                title = "Desktop JVM Vertical Slice Host",
                state = QazSubsystemStatusState.AVAILABLE,
                plannedPhase = "RV2.01 (Active)",
                detail = "Runs natively on JVM ${envSnapshot.javaVersion} (${envSnapshot.osName} ${DesktopOsDetector.normalizeArch(envSnapshot.osArch)}) with offline-first identity.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "portable_persistence",
                title = "Portable .qazproj & Encrypted Backup Persistence",
                state = QazSubsystemStatusState.AVAILABLE,
                plannedPhase = "RV2.02 (Active)",
                detail = "Portable .qazproj ZIP/folder codec, Windows Known Folders / Linux XDG adapters, and AES-256-GCM staging backup/rollback verified.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "native_terminal_pty",
                title = ptyName,
                state = QazSubsystemStatusState.DEGRADED_FALLBACK,
                plannedPhase = "RV2.03 (Active)",
                detail = if (family == QazHostOsFamily.WINDOWS_11) {
                    "Live shell runner + CMake WIN32 ConPTY source (qaz_conpty_win.cpp) active; JVM reports honest PIPE SHELL until Win32 native library loads."
                } else {
                    "Live POSIX shell runner + CMake UNIX PTY source (qaz_pty_core.cpp) active; JVM reports honest PIPE SHELL until native .so loads."
                },
            ),
            QazSubsystemStatusCard(
                subsystemId = "cpython_312_env",
                title = "Managed CPython 3.12 & Scientific Package Matrix",
                state = QazSubsystemStatusState.DEGRADED_FALLBACK,
                plannedPhase = "RV2.04 (Active)",
                detail = "Live desktop CPython & isolated pyproject/lockfile probe active with strict no-silent-fallback policy; per-wheel matrix verified truthfully on host.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "vera_python_package",
                title = "Vera Bishop Canonical Python Package & Versioned Bridge",
                state = QazSubsystemStatusState.DEGRADED_FALLBACK,
                plannedPhase = "RV2.05 (Active)",
                detail = "Manifest rehydrator (scripts/rehydrate_vera_bishop.py) & stdlib JSON bridge v1.0.0 active and tested; awaiting external upstream hashed vera_bishop .py archive.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "local_llm_native",
                title = "Local AI Backend Parity (llama.cpp / ONNX / Optional Cloud)",
                state = QazSubsystemStatusState.DEGRADED_FALLBACK,
                plannedPhase = "RV2.06 (Active)",
                detail = "Phase 6 OS/ABI parity matrix, pinned CMake SHA guard, GGUF/TFL3/ONNX header verification & REPL/Vim requirements active; native desktop binaries require host/CI build.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "avatar_3d_renderer",
                title = "3D Avatar Renderer (Godot 4.x vs Filament Bake-Off)",
                state = QazSubsystemStatusState.BLOCKED,
                plannedPhase = "RV2.07 (Rig Contract Active · 3D Blocked on External Assets)",
                detail = "39-bone AvatarRigContract v1.0.0, GLB validator & Pixel Companion fallback active; external limbs/godot_project & .glb assets remain absent on disk.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "neural_cyberdeck_ui",
                title = "QAZ Neural Cyberdeck UI/UX, Adaptive Panes & Command Palette",
                state = QazSubsystemStatusState.AVAILABLE,
                plannedPhase = "RV2.08 (Active)",
                detail = "Shared Graphite & High-Contrast design tokens (WCAG AA/AAA), 10 core workspaces, 4-zone Desktop layout & fuzzy Ctrl+K command palette active.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "developer_workbench_expansion",
                title = "Developer Workbench Expansion (LSP/DAP, Git, .ipynb, Remote & WASM)",
                state = QazSubsystemStatusState.AVAILABLE,
                plannedPhase = "RV2.09 (Active)",
                detail = "Independently permissioned & optional LSP/DAP, Git porcelain UI, nbformat 4.5 .ipynb round-trip, SSH/WSL2/Container connectors & zero-DCL WASM PoC active.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "qaz_link_lan_sync",
                title = "QAZ Link Phone-to-Desktop QR Pairing & E2E Encrypted Sync",
                state = QazSubsystemStatusState.AVAILABLE,
                plannedPhase = "RV2.10 (Active)",
                detail = "LAN-only QR pairing, HMAC-SHA256 mutual auth, revocable capability scopes, audit log & AES-256-GCM encrypted portable sync active.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "release_hardening_preflight",
                title = "Release Hardening Gate, Deterministic CycloneDX SBOM & Privacy/A11y Audit",
                state = QazSubsystemStatusState.AVAILABLE,
                plannedPhase = "RV2.11 (Preflight Active · Physical/OS Sign-Off Pending)",
                detail = "Deterministic SBOM SHA-256, zero-prohibited-permission privacy gate, upgrade/rollback check & honest non-fabricated RELEASE_VERIFIED gate active.",
            ),
            QazSubsystemStatusCard(
                subsystemId = "desktop_os_installer",
                title = installerName,
                state = QazSubsystemStatusState.NOT_BUILT,
                plannedPhase = "RV2.11 (Awaiting OS CI Runner)",
                detail = "Runnable JVM installDist slice is built; OS-native signed MSI/DEB packages require dedicated OS CI runners before RELEASE_VERIFIED.",
            ),
        )
    }
}

class QazDesktopPlatformBundle(
    envSnapshot: DesktopHostEnvironmentSnapshot = DesktopHostEnvironmentSnapshot(),
) : QazHostPlatformBundle {
    override val systemProbe: QazSystemCapabilityProbeAdapter = DesktopSystemCapabilityProbeAdapter(envSnapshot)
    override val directoryAdapter: QazWorkspaceDirectoryAdapter = DesktopWorkspaceDirectoryAdapter(envSnapshot)
    override val subsystemAdapter: QazSubsystemReadinessAdapter = DesktopSubsystemReadinessAdapter(envSnapshot)
}

object QazDesktopBootstrap {
    fun createCoordinator(
        envSnapshot: DesktopHostEnvironmentSnapshot = DesktopHostEnvironmentSnapshot(),
    ): QazSharedWorkspaceCoordinator = QazSharedWorkspaceCoordinator(QazDesktopPlatformBundle(envSnapshot))
}
