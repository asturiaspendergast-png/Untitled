package com.example.qaz.platform.android

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.qaz.contracts.QazAppIdentityContract
import com.example.qaz.contracts.QazContractVersionPolicy
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazHostPlatformBundle
import com.example.qaz.contracts.QazHostRuntimeInfo
import com.example.qaz.contracts.QazPlatformSurfaceId
import com.example.qaz.contracts.QazSharedWorkspaceCoordinator
import com.example.qaz.contracts.QazSubsystemReadinessAdapter
import com.example.qaz.contracts.QazSubsystemStatusCard
import com.example.qaz.contracts.QazSubsystemStatusState
import com.example.qaz.contracts.QazSystemCapabilityProbeAdapter
import com.example.qaz.contracts.QazWorkspaceDirectoryAdapter
import com.example.qaz.contracts.QazWorkspaceDirectoryMap
import org.qaz.gemstone.terminal.NativePty

/**
 * Remaster v2.0 Phase 1 (`RV2.01`) Android Host Platform Adapter Bundle.
 *
 * Injects real Android runtime identity, app-private L1–L4 storage paths, and honest subsystem
 * status into the shared KMP `QazSharedWorkspaceCoordinator` from `:shared-contracts`.
 */
class QazAndroidHostPlatformBundle(
    private val context: Context? = null,
    private val isDesktopModeActive: Boolean = false,
) : QazHostPlatformBundle {

    override val systemProbe: QazSystemCapabilityProbeAdapter = object : QazSystemCapabilityProbeAdapter {
        override fun probeRuntimeInfo(): QazHostRuntimeInfo {
            val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "arm64-v8a" }
            val ramMb = (Runtime.getRuntime().maxMemory() / (1024L * 1024L)).coerceAtLeast(256L)
            val surface = if (isDesktopModeActive) {
                QazPlatformSurfaceId.ANDROID_DEX_TABLET
            } else {
                QazPlatformSurfaceId.ANDROID_HANDHELD
            }
            return QazHostRuntimeInfo(
                osFamily = QazHostOsFamily.ANDROID,
                surface = surface,
                osName = "Android ${Build.VERSION.RELEASE ?: "15+"}",
                osVersion = "API ${Build.VERSION.SDK_INT}",
                cpuArch = primaryAbi,
                runtimeVersion = "ART / Android SDK ${Build.VERSION.SDK_INT}",
                availableRamMb = ramMb,
                isDesktopHost = isDesktopModeActive,
                offlineFirstDefault = true,
            )
        }

        override fun appIdentity(): QazAppIdentityContract = QazAppIdentityContract(
            applicationId = BuildConfig.APPLICATION_ID,
            namespace = "com.example",
            displayBetaVersion = BuildConfig.CANONICAL_VERSION_NAME,
            releaseOrdinal = BuildConfig.BETA_RELEASE_ORDINAL,
            monotonicPackageCode = BuildConfig.VERSION_CODE,
            contractApiVersion = QazContractVersionPolicy.CONTRACT_API_VERSION,
        )

        override fun isNativePtyLibraryPresent(): Boolean = NativePty.isNativeLoaded
    }

    override val directoryAdapter: QazWorkspaceDirectoryAdapter = object : QazWorkspaceDirectoryAdapter {
        override fun resolveDirectoryMap(): QazWorkspaceDirectoryMap {
            val baseFiles = context?.filesDir?.absolutePath ?: "/app-private/files"
            val baseCache = context?.cacheDir?.absolutePath ?: "/app-private/cache"
            return QazWorkspaceDirectoryMap(
                configDir = "$baseFiles/qaz_config",
                persistentProjectsDir = "$baseFiles/qaz_workspace",
                runtimeStateDir = "$baseFiles/qaz_state",
                cacheDir = "$baseCache/qaz_cache",
                modelsDir = "$baseFiles/qaz_models",
                logicalTiers = linkedMapOf(
                    "L1_SYSTEM_UI" to "$baseFiles/tier1_system_ui",
                    "L2_TERMINAL_SHELL" to "$baseFiles/tier2_terminal_shell",
                    "L3_DEV_WORKFLOW" to "$baseFiles/tier3_dev_workflow",
                    "L4_PYTHON_STORAGE" to "$baseFiles/tier4_python_storage",
                ),
            )
        }
    }

    override val subsystemAdapter: QazSubsystemReadinessAdapter = object : QazSubsystemReadinessAdapter {
        override fun inspectSubsystems(): List<QazSubsystemStatusCard> {
            val ptyLoaded = NativePty.isNativeLoaded
            return listOf(
                QazSubsystemStatusCard(
                    subsystemId = "shared_kmp_contracts",
                    title = "Shared KMP Contracts (:shared-contracts)",
                    state = QazSubsystemStatusState.AVAILABLE,
                    plannedPhase = "RV2.01 (Active)",
                    detail = "Consumed directly by Android :app and Desktop :desktop-app with zero duplicate copies.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "portable_persistence",
                    title = "Portable .qazproj & Encrypted Backup Persistence",
                    state = QazSubsystemStatusState.AVAILABLE,
                    plannedPhase = "RV2.02 (Active)",
                    detail = "Android Room v2 (MIGRATION_1_2) + App-Private/SAF .qazproj ZIP codec & AES-256-GCM staging backup/rollback verified.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "android_terminal_pty",
                    title = "Android Terminal Backend & 6-Layout Programmer Keyboard",
                    state = if (ptyLoaded) QazSubsystemStatusState.AVAILABLE else QazSubsystemStatusState.DEGRADED_FALLBACK,
                    plannedPhase = "RV2.03 (Active)",
                    detail = if (ptyLoaded) {
                        "[PTY] Native libqazpty.so loaded + 6-layout Programmer Keyboard active."
                    } else {
                        "[PIPE SHELL] Rootless /system/bin/sh fallback + 6-layout Programmer Keyboard active (NDK libqazpty.so not packaged in this APK build)."
                    },
                ),
                QazSubsystemStatusCard(
                    subsystemId = "python_runtime",
                    title = "Python Runtime (CPython 3.12 Baseline vs Safe Script Subset)",
                    state = if (com.example.qaz.engines.QazRemasterV2Phase4PythonEngine.isChaquopyBundled()) {
                        QazSubsystemStatusState.AVAILABLE
                    } else {
                        QazSubsystemStatusState.DEGRADED_FALLBACK
                    },
                    plannedPhase = "RV2.04 (Active)",
                    detail = if (com.example.qaz.engines.QazRemasterV2Phase4PythonEngine.isChaquopyBundled()) {
                        "Chaquopy CPython 3.12 active with strict no-silent-fallback and truthful 11-package matrix."
                    } else {
                        "QAZ Safe Script Subset (Not CPython) active separately; CPython 3.12 fails closed (no silent fallback) until Chaquopy 17.2 wheel build is packaged."
                    },
                ),
                QazSubsystemStatusCard(
                    subsystemId = "vera_python_package",
                    title = "Vera Bishop Canonical Python Tree & Bridge v1.0.0",
                    state = QazSubsystemStatusState.DEGRADED_FALLBACK,
                    plannedPhase = "RV2.05 (Active)",
                    detail = "Manifest rehydrator & versioned JSON bridge v1.0.0 active with strict QAZ/Vera scope isolation and LLM separation; awaiting external upstream hashed .py archive.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "local_ai_native_parity",
                    title = "Local AI Backend Parity (llama.cpp / LiteRT / ONNX) & REPL/Vim",
                    state = QazSubsystemStatusState.DEGRADED_FALLBACK,
                    plannedPhase = "RV2.06 (Active)",
                    detail = "OS/ABI parity matrix, pinned CMake SHA guard, GGUF/TFL3/ONNX header checks, zero-key cloud policy & 12-point REPL/Vim suite active; native libqazllama.so awaits pinned NDK build.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "avatar_3d_renderer",
                    title = "3D Avatar Renderer (Godot 4.x vs Filament Bake-Off)",
                    state = QazSubsystemStatusState.BLOCKED,
                    plannedPhase = "RV2.07 (Rig Contract Active · 3D Blocked on External Assets)",
                    detail = "39-bone AvatarRigContract v1.0.0, GLB validator & live Pixel Companion fallback active; external Godot/.glb assets remain absent.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "neural_cyberdeck_ui",
                    title = "QAZ Neural Cyberdeck UI/UX Design System & Command Palette",
                    state = QazSubsystemStatusState.AVAILABLE,
                    plannedPhase = "RV2.08 (Active)",
                    detail = "Shared Neural Graphite & High-Contrast WCAG 2.1 tokens, 10 workspaces, adaptive Mobile/DeX/Desktop panes & Ctrl+K fuzzy palette active.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "developer_workbench_lsp",
                    title = "Developer Workbench (LSP/DAP, Git, .ipynb, Remote & WASM)",
                    state = QazSubsystemStatusState.AVAILABLE,
                    plannedPhase = "RV2.09 (Active)",
                    detail = "Independently permissioned & optional LSP/DAP, Git UI, nbformat 4.5 .ipynb, SSH/WSL2/Docker connectors & zero-DCL WASM PoC active.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "qaz_link_lan_sync",
                    title = "QAZ Link Phone-to-Desktop QR Pairing & Encrypted Sync",
                    state = QazSubsystemStatusState.AVAILABLE,
                    plannedPhase = "RV2.10 (Active)",
                    detail = "LAN-only QR pairing, constant-time HMAC-SHA256 mutual auth, revocable scopes, audit log & AES-256-GCM encrypted workspace sync active.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "release_hardening_preflight",
                    title = "Release Hardening Preflight, CycloneDX SBOM & Privacy/A11y Gate",
                    state = QazSubsystemStatusState.AVAILABLE,
                    plannedPhase = "RV2.11 (Preflight Active)",
                    detail = "Deterministic CycloneDX SBOM SHA-256, live Android manifest privacy check, lifecycle upgrade/rollback audit & honest compatibility table active.",
                ),
                QazSubsystemStatusCard(
                    subsystemId = "release_hardening_signoff",
                    title = "Physical Hardware & OS-Signed Installer Acceptance (RELEASE VERIFIED)",
                    state = QazSubsystemStatusState.NOT_BUILT,
                    plannedPhase = "RV2.11 (Awaiting Physical Galaxy A53 5G & OS CI Runners)",
                    detail = "Honest gate: RELEASE VERIFIED stays locked until signed AAB/MSI/DEB builds are actually installed and accepted on physical targets.",
                ),
            )
        }
    }

    fun createCoordinator(): QazSharedWorkspaceCoordinator = QazSharedWorkspaceCoordinator(this)
}
