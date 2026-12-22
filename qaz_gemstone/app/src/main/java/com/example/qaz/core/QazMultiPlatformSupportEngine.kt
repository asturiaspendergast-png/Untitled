package com.example.qaz.core

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.example.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.util.Locale

/**
 * Q-Phase Capability Maturity Scale (Q1.013).
 * File existence alone never means complete; every roadmap status and platform claim uses these exact terms.
 */
enum class QazCapabilityMaturityLevel(val label: String, val rank: Int) {
    NOT_REVIEWED("NOT REVIEWED", 0),
    PRESENT_IN_SOURCE("PRESENT IN SOURCE", 1),
    PARTIAL("PARTIAL", 2),
    UNIT_TESTED("UNIT TESTED", 3),
    INTEGRATION_TESTED("INTEGRATION TESTED", 4),
    PACKAGED("PACKAGED", 5),
    INSTALLED("INSTALLED", 6),
    DEVICE_VERIFIED("DEVICE VERIFIED", 7),
    RELEASE_VERIFIED("RELEASE VERIFIED", 8),
    BLOCKED("BLOCKED", -1),
    NOT_APPLICABLE("NOT APPLICABLE", -2),
}

/**
 * Q-Phase Platform Compatibility Status Terms (Q2.014).
 * UI and documentation use these exact terms and never infer a native build from a platform selector label.
 */
enum class QazPlatformSupportStatus(val badge: String, val definition: String) {
    SUPPORTED("SUPPORTED", "Built, tested on target OS/ABI, and actively maintained."),
    VERIFIED("VERIFIED", "Passed acceptance criteria on a named OS version and CPU architecture."),
    EXPERIMENTAL("EXPERIMENTAL", "Builds or runs in a constrained mode; incomplete or untested on target hardware."),
    BLOCKED("BLOCKED", "Planned, but blocked by a named technical or toolchain dependency."),
    NOT_BUILT("NOT BUILT", "Planned or represented in UI/bridge scripts only; no native target package exists yet."),
    UNSUPPORTED("UNSUPPORTED", "Intentionally out of scope or incompatible with platform boundaries."),
}

enum class QazTargetPlatform(
    val displayName: String,
    val shortBadge: String,
    val architectures: String,
    val uiParadigm: String,
    val bridgeTransport: String,
    val supportStatus: QazPlatformSupportStatus,
    val maturityLevel: QazCapabilityMaturityLevel,
    val packageFormat: String,
    val honestyDisclosure: String,
) {
    ANDROID_MOBILE(
        displayName = "Android Phone & Foldable",
        shortBadge = "ANDROID",
        architectures = "arm64-v8a · armeabi-v7a",
        uiParadigm = "Jetpack Compose Adaptive Bottom Deck",
        bridgeTransport = "Localhost /system/bin/sh + JNI",
        supportStatus = QazPlatformSupportStatus.SUPPORTED,
        maturityLevel = QazCapabilityMaturityLevel.PACKAGED,
        packageFormat = "Android .apk / .aab (API 26–36)",
        honestyDisclosure = "Primary production Android build (JVM/Robolectric verified; physical Galaxy A53 5G acceptance NOT TESTED in cloud container).",
    ),
    CHROMEOS_DEX(
        displayName = "Tablet / ChromeOS / DeX",
        shortBadge = "CHROMEOS/DEX",
        architectures = "x86_64 · arm64-v8a",
        uiParadigm = "Navigation Rail + Multi-Pane + Pointer Hover",
        bridgeTransport = "ARC++ / Crostini Loopback",
        supportStatus = QazPlatformSupportStatus.EXPERIMENTAL,
        maturityLevel = QazCapabilityMaturityLevel.INTEGRATION_TESTED,
        packageFormat = "Android .apk in desktop windowing mode",
        honestyDisclosure = "DeX is Android in desktop windowing mode (not a separate OS port). ChromeOS Android support applies only to eligible Play-enabled Chromebook models.",
    ),
    WINDOWS_11(
        displayName = "Windows 11 Desktop Target",
        shortBadge = "WIN11",
        architectures = "x64 · ARM64",
        uiParadigm = "Fluent Mica + Centered Taskbar + Win+Z Snap",
        bridgeTransport = "PowerShell 7 + WinGet + adb reverse",
        supportStatus = QazPlatformSupportStatus.NOT_BUILT,
        maturityLevel = QazCapabilityMaturityLevel.PRESENT_IN_SOURCE,
        packageFormat = "Planned native .msi / .exe (Q6 — not built in Android repo)",
        honestyDisclosure = "An Android .apk is NOT a Windows installer. Microsoft Store WSA ended March 5, 2025; this Android app provides path translation & ADB/loopback bridge scripts only.",
    ),
    LINUX_DESKTOP(
        displayName = "Linux Desktop (Wayland / X11)",
        shortBadge = "LINUX",
        architectures = "x86_64 · aarch64",
        uiParadigm = "Rootless PTY + X11 DISPLAY=:0 + Desktop Entry",
        bridgeTransport = "POSIX Shell + XDG + Ollama Socket",
        supportStatus = QazPlatformSupportStatus.NOT_BUILT,
        maturityLevel = QazCapabilityMaturityLevel.PRESENT_IN_SOURCE,
        packageFormat = "Planned native .deb / .rpm (Q7 — not built in Android repo)",
        honestyDisclosure = "Android Linux shell features are not a native Linux desktop build; this Android app provides XDG path mapping & loopback bridge scripts only.",
    ),
    MACOS_COMPANION(
        displayName = "macOS (Apple Silicon & Intel)",
        shortBadge = "MACOS",
        architectures = "arm64 · x86_64",
        uiParadigm = "Desktop Glass Dock + Keyboard Shortcuts",
        bridgeTransport = "Homebrew + Metal Llama.cpp + adb reverse",
        supportStatus = QazPlatformSupportStatus.NOT_BUILT,
        maturityLevel = QazCapabilityMaturityLevel.PRESENT_IN_SOURCE,
        packageFormat = "Future desktop evaluation after Windows/Linux (Q2.015)",
        honestyDisclosure = "Provides path normalization & Homebrew/Ollama loopback bridge script only; no native macOS binary is built in this repository.",
    ),
    WEB_PWA(
        displayName = "Web / PWA Companion",
        shortBadge = "WEB/PWA",
        architectures = "Wasm / Browser Client",
        uiParadigm = "Responsive Multi-Column Workspace Shell",
        bridgeTransport = "Loopback HTTP / JSON Workspace Sync",
        supportStatus = QazPlatformSupportStatus.NOT_BUILT,
        maturityLevel = QazCapabilityMaturityLevel.PRESENT_IN_SOURCE,
        packageFormat = "Planned separate Web/PWA bundle (Q8)",
        honestyDisclosure = "Browser sandbox has no direct arbitrary shell, native POSIX PTY, unrestricted local filesystem access, or Android JNI.",
    );

    companion object {
        fun fromToken(token: String?): QazTargetPlatform? {
            val q = token?.trim()?.lowercase(Locale.US) ?: return null
            return when (q) {
                "android", "mobile", "android_mobile", "phone", "foldable" -> ANDROID_MOBILE
                "chromeos", "dex", "tablet", "chromeos_dex" -> CHROMEOS_DEX
                "win11", "windows", "windows11", "windows_11", "wsa", "wsl2" -> WINDOWS_11
                "linux", "linux_desktop", "x11", "wayland" -> LINUX_DESKTOP
                "mac", "macos", "macos_companion", "darwin", "apple" -> MACOS_COMPANION
                "web", "pwa", "web_pwa", "wasm", "browser" -> WEB_PWA
                else -> entries.firstOrNull { it.name.equals(q, ignoreCase = true) }
            }
        }

        fun fromNameOrDefault(name: String?): QazTargetPlatform =
            fromToken(name) ?: ANDROID_MOBILE
    }
}

enum class QazFormFactorClass(val label: String) {
    COMPACT_HANDHELD("Compact Handheld (<600dp)"),
    MEDIUM_FOLDABLE("Medium / Foldable (600-839dp)"),
    EXPANDED_TABLET_DESKTOP("Expanded Tablet / Desktop (>=840dp)"),
}

data class QazAdaptiveChromePolicy(
    val formFactor: QazFormFactorClass,
    val useNavigationRail: Boolean,
    val useTwoPaneListDetail: Boolean,
    val useThreeColumnWorkbench: Boolean,
    val pointerHoverEnabled: Boolean,
    val minTouchTargetDp: Int = 48,
)

data class QazDetectedHostProfile(
    val detectedPlatform: QazTargetPlatform,
    val formFactor: QazFormFactorClass,
    val primaryAbi: String,
    val supportedAbis: List<String>,
    val hasHardwareKeyboard: Boolean,
    val screenWidthDp: Int,
    val isChromeOs: Boolean,
    val isWindowsSubsystem: Boolean,
    val isEmulatorOrVirtualHost: Boolean,
)

data class QazCrossPlatformPathSet(
    val inputPath: String,
    val androidSandboxPath: String,
    val windows11Path: String,
    val wsl2Path: String,
    val linuxHomePath: String,
    val macOsHomePath: String,
    val webVirtualUri: String,
)

data class QazMultiPlatformConfig(
    val activeTargetPlatform: QazTargetPlatform = QazTargetPlatform.ANDROID_MOBILE,
    val autoDetectHostFormFactor: Boolean = true,
    val forceDesktopMultiPane: Boolean = false,
    val enableCrossPlatformClipboardBridge: Boolean = true,
    val aiLoopbackHost: String = "127.0.0.1",
    val aiLoopbackPort: Int = 11434,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("activeTargetPlatform", activeTargetPlatform.name)
        put("autoDetectHostFormFactor", autoDetectHostFormFactor)
        put("forceDesktopMultiPane", forceDesktopMultiPane)
        put("enableCrossPlatformClipboardBridge", enableCrossPlatformClipboardBridge)
        put("aiLoopbackHost", aiLoopbackHost)
        put("aiLoopbackPort", aiLoopbackPort)
    }

    companion object {
        fun fromJson(obj: JSONObject): QazMultiPlatformConfig = QazMultiPlatformConfig(
            activeTargetPlatform = QazTargetPlatform.fromNameOrDefault(obj.optString("activeTargetPlatform")),
            autoDetectHostFormFactor = obj.optBoolean("autoDetectHostFormFactor", true),
            forceDesktopMultiPane = obj.optBoolean("forceDesktopMultiPane", false),
            enableCrossPlatformClipboardBridge = obj.optBoolean("enableCrossPlatformClipboardBridge", true),
            aiLoopbackHost = obj.optString("aiLoopbackHost", "127.0.0.1").ifBlank { "127.0.0.1" },
            aiLoopbackPort = obj.optInt("aiLoopbackPort", 11434).coerceIn(1024, 65535),
        )
    }
}

/**
 * Multi-Platform Runtime, Adaptive Shell Policy & Cross-Host Bridge Engine for QAZ GEMSTONE.
 *
 * Unifies:
 * - Android Handheld & Foldable
 * - Android Tablet / ChromeOS / Samsung DeX
 * - Windows 11 (WSA / WSL2 / Fluent Mica / Win+Z Snap Layouts)
 * - Linux Desktop (Wayland / X11 Rootless)
 * - macOS Companion (Apple Silicon & Intel + Metal AI Loopback)
 * - Web / PWA Companion Workspace
 */
object QazMultiPlatformSupportEngine {

    private const val DIR_NAME = "multiplatform-bridge"
    private const val CONFIG_FILE_NAME = "multiplatform-config.json"
    private const val WORKSPACE_MANIFEST_NAME = "qaz-multiplatform-workspace.json"

    fun detectHostProfile(context: Context): QazDetectedHostProfile {
        val cfg = context.resources.configuration
        val pm = context.packageManager
        val isChromeOs = runCatching {
            pm.hasSystemFeature("org.chromium.arc") || pm.hasSystemFeature("org.chromium.arc.device_management")
        }.getOrDefault(false)
        val hasDesktopFeature = runCatching {
            pm.hasSystemFeature("android.hardware.type.pc")
        }.getOrDefault(false)
        val hasKeyboard = cfg.keyboard != Configuration.KEYBOARD_NOKEYS &&
            cfg.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES
        val screenWidthDp = cfg.screenWidthDp.takeIf { it > 0 } ?: 411

        return detectHostProfileFromSignals(
            manufacturer = Build.MANUFACTURER ?: "",
            model = Build.MODEL ?: "",
            board = Build.BOARD ?: "",
            hardware = Build.HARDWARE ?: "",
            supportedAbis = Build.SUPPORTED_ABIS?.toList() ?: emptyList(),
            screenWidthDp = screenWidthDp,
            hasHardwareKeyboard = hasKeyboard,
            isChromeOs = isChromeOs,
            hasDesktopFeature = hasDesktopFeature,
        )
    }

    fun detectHostProfileFromSignals(
        manufacturer: String,
        model: String,
        board: String,
        hardware: String,
        supportedAbis: List<String>,
        screenWidthDp: Int,
        hasHardwareKeyboard: Boolean = false,
        isChromeOs: Boolean = false,
        hasDesktopFeature: Boolean = false,
    ): QazDetectedHostProfile {
        val cleanAbis = supportedAbis.ifEmpty { listOf("arm64-v8a") }
        val primaryAbi = cleanAbis.first()
        val combined = "$manufacturer $model $board $hardware".lowercase(Locale.US)

        val isWindowsSubsystem = QazWindows11SupportEngine.detectWindows11SubsystemEnvironment(
            hardware = hardware,
            model = model,
            board = board,
            manufacturer = manufacturer,
            supportedAbis = cleanAbis,
        )
        val isEmulator = combined.contains("ranchu") ||
            combined.contains("goldfish") ||
            combined.contains("emulator") ||
            combined.contains("sdk_gphone") ||
            combined.contains("generic")

        val formFactor = when {
            screenWidthDp >= 840 || hasDesktopFeature || isChromeOs || isWindowsSubsystem ->
                QazFormFactorClass.EXPANDED_TABLET_DESKTOP
            screenWidthDp >= 600 ->
                QazFormFactorClass.MEDIUM_FOLDABLE
            else ->
                QazFormFactorClass.COMPACT_HANDHELD
        }

        val detectedPlatform = when {
            isWindowsSubsystem -> QazTargetPlatform.WINDOWS_11
            isChromeOs || hasDesktopFeature || (screenWidthDp >= 840 && hasHardwareKeyboard) ->
                QazTargetPlatform.CHROMEOS_DEX
            else -> QazTargetPlatform.ANDROID_MOBILE
        }

        return QazDetectedHostProfile(
            detectedPlatform = detectedPlatform,
            formFactor = formFactor,
            primaryAbi = primaryAbi,
            supportedAbis = cleanAbis,
            hasHardwareKeyboard = hasHardwareKeyboard || isChromeOs || hasDesktopFeature || isWindowsSubsystem,
            screenWidthDp = screenWidthDp,
            isChromeOs = isChromeOs,
            isWindowsSubsystem = isWindowsSubsystem,
            isEmulatorOrVirtualHost = isEmulator || isWindowsSubsystem || isChromeOs,
        )
    }

    fun computeAdaptiveChromePolicy(
        screenWidthDp: Int,
        config: QazMultiPlatformConfig,
    ): QazAdaptiveChromePolicy {
        val desktopTargetSelected = config.activeTargetPlatform in setOf(
            QazTargetPlatform.CHROMEOS_DEX,
            QazTargetPlatform.WINDOWS_11,
            QazTargetPlatform.LINUX_DESKTOP,
            QazTargetPlatform.MACOS_COMPANION,
            QazTargetPlatform.WEB_PWA,
        )
        val effectiveExpanded = config.forceDesktopMultiPane ||
            (!config.autoDetectHostFormFactor && desktopTargetSelected) ||
            screenWidthDp >= 840
        val effectiveMedium = !effectiveExpanded && screenWidthDp >= 600

        val formFactor = when {
            effectiveExpanded -> QazFormFactorClass.EXPANDED_TABLET_DESKTOP
            effectiveMedium -> QazFormFactorClass.MEDIUM_FOLDABLE
            else -> QazFormFactorClass.COMPACT_HANDHELD
        }

        return QazAdaptiveChromePolicy(
            formFactor = formFactor,
            useNavigationRail = effectiveExpanded || effectiveMedium,
            useTwoPaneListDetail = effectiveExpanded || effectiveMedium,
            useThreeColumnWorkbench = effectiveExpanded && (screenWidthDp >= 1000 || config.forceDesktopMultiPane),
            pointerHoverEnabled = effectiveExpanded || desktopTargetSelected,
            minTouchTargetDp = 48,
        )
    }

    /**
     * Normalizes an input path from Android, Windows 11, WSL2, Linux, or macOS into an aligned
     * relative segment and projects it across all 6 target environments.
     */
    fun translatePathAcrossPlatforms(inputPath: String): QazCrossPlatformPathSet {
        val raw = inputPath.trim().removeSurrounding("\"").ifBlank { "workspace/notes/WORKFLOW.md" }
        val normalizedSlashes = raw.replace('\\', '/')

        val relativePart = when {
            Regex("^/mnt/[a-zA-Z]/").containsMatchIn(normalizedSlashes) ->
                normalizedSlashes.replaceFirst(Regex("^/mnt/[a-zA-Z]/"), "")
            Regex("^[A-Za-z]:/").containsMatchIn(normalizedSlashes) ->
                normalizedSlashes.replaceFirst(Regex("^[A-Za-z]:/"), "")
            normalizedSlashes.startsWith("/data/user/0/") ->
                normalizedSlashes.substringAfter("/files/", normalizedSlashes.trimStart('/'))
            normalizedSlashes.startsWith("/Users/") -> {
                val afterUser = normalizedSlashes.removePrefix("/Users/")
                afterUser.substringAfter('/', "QAZ")
            }
            normalizedSlashes.startsWith("/home/") -> {
                val afterUser = normalizedSlashes.removePrefix("/home/")
                afterUser.substringAfter('/', "qaz")
            }
            normalizedSlashes.startsWith("~/") ->
                normalizedSlashes.removePrefix("~/")
            else ->
                normalizedSlashes.trimStart('/')
        }.ifBlank { "workspace" }

        val cleanRel = relativePart.trimStart('/')
        val windowsPath = if (Regex("^[A-Za-z]:/").containsMatchIn(normalizedSlashes)) {
            normalizedSlashes.replace('/', '\\')
        } else {
            "C:\\Users\\Operator\\QAZ\\${cleanRel.replace('/', '\\')}"
        }
        val wsl2Path = QazWindows11SupportEngine.toWsl2Path(windowsPath)
        val androidPath = "/data/user/0/${BuildConfig.APPLICATION_ID}/files/tier_2_terminal/$cleanRel"
        val linuxPath = "~/qaz-gemstone/$cleanRel"
        val macPath = "/Users/operator/QAZGemstone/$cleanRel"
        val webUri = "https://localhost:8443/qaz-vfs/$cleanRel"

        return QazCrossPlatformPathSet(
            inputPath = raw,
            androidSandboxPath = androidPath,
            windows11Path = windowsPath,
            wsl2Path = wsl2Path,
            linuxHomePath = linuxPath,
            macOsHomePath = macPath,
            webVirtualUri = webUri,
        )
    }

    fun generatePlatformBridgeScript(
        target: QazTargetPlatform,
        config: QazMultiPlatformConfig = QazMultiPlatformConfig(),
    ): String {
        val host = config.aiLoopbackHost.ifBlank { "127.0.0.1" }
        val port = config.aiLoopbackPort
        return when (target) {
            QazTargetPlatform.ANDROID_MOBILE -> buildString {
                appendLine("# QAZ GEMSTONE — Android Mobile & Foldable Localhost AI Bridge")
                appendLine("adb devices -l")
                appendLine("adb reverse tcp:$port tcp:$port")
                appendLine("adb shell am start -n ${BuildConfig.APPLICATION_ID}/com.example.MainActivity")
            }.trimEnd()

            QazTargetPlatform.CHROMEOS_DEX -> buildString {
                appendLine("# QAZ GEMSTONE — ChromeOS Crostini & Samsung DeX Large-Screen Bridge")
                appendLine("# Inside ChromeOS Linux (Crostini) container:")
                appendLine("sudo apt-get update && sudo apt-get install -y adb curl")
                appendLine("adb connect 100.115.92.2:5555")
                appendLine("adb reverse tcp:$port tcp:$port")
                appendLine("OLLAMA_HOST=$host:$port ollama serve &")
            }.trimEnd()

            QazTargetPlatform.WINDOWS_11 ->
                QazWindows11SupportEngine.generateWinGetAiSetupScript(
                    Win11HostBridgeConfig(
                        adbLoopbackHost = host,
                        ollamaPort = port,
                    )
                )

            QazTargetPlatform.LINUX_DESKTOP -> buildString {
                appendLine("#!/usr/bin/env bash")
                appendLine("# QAZ GEMSTONE — Linux Desktop (Wayland/X11) Companion Bridge")
                appendLine("command -v adb >/dev/null || echo 'Install android-tools / android-sdk-platform-tools'")
                appendLine("adb reverse tcp:$port tcp:$port")
                appendLine("OLLAMA_ORIGINS='*' ollama serve &")
                appendLine("echo 'X11 DISPLAY=:0 & Ollama loopback ready on http://$host:$port'")
            }.trimEnd()

            QazTargetPlatform.MACOS_COMPANION -> buildString {
                appendLine("#!/usr/bin/env zsh")
                appendLine("# QAZ GEMSTONE — macOS (Apple Silicon & Intel) Homebrew + Metal AI Bridge")
                appendLine("brew install android-platform-tools ollama")
                appendLine("adb reverse tcp:$port tcp:$port")
                appendLine("OLLAMA_HOST=$host:$port ollama serve &")
                appendLine("# QAZ AI Foundry will collaborate with macOS Metal models at http://$host:$port")
            }.trimEnd()

            QazTargetPlatform.WEB_PWA -> buildString {
                appendLine("# QAZ GEMSTONE — Web / PWA Localhost Companion Bridge")
                appendLine("# Expose local AI model CORS safely to localhost browser shell:")
                appendLine("OLLAMA_ORIGINS='http://localhost:*,https://localhost:*' OLLAMA_HOST=$host:$port ollama serve")
                appendLine("# Workspace sync endpoint: http://$host:$port/api/tags")
            }.trimEnd()
        }
    }

    fun exportPortableWorkspaceManifest(
        context: Context,
        activeTheme: String = "NEON_DISTRICT",
        fontFamily: String = "JETBRAINS_MONO",
        fontSizeSp: Int = 13,
        config: QazMultiPlatformConfig = loadConfig(context),
    ): Result<File> = runCatching {
        val dir = bridgeDir(context)
        val file = File(dir, WORKSPACE_MANIFEST_NAME)
        val host = detectHostProfile(context)
        val win11Cfg = QazWindows11SupportEngine.loadConfig(context)
        val chrome = computeAdaptiveChromePolicy(host.screenWidthDp, config)

        val platformsJson = JSONArray().apply {
            QazTargetPlatform.entries.forEach { platform ->
                put(
                    JSONObject()
                        .put("id", platform.name)
                        .put("displayName", platform.displayName)
                        .put("supportStatus", platform.supportStatus.badge)
                        .put("maturityLevel", platform.maturityLevel.label)
                        .put("packageFormat", platform.packageFormat)
                        .put("architectures", platform.architectures)
                        .put("uiParadigm", platform.uiParadigm)
                        .put("bridgeTransport", platform.bridgeTransport)
                        .put("honestyDisclosure", platform.honestyDisclosure)
                )
            }
        }

        val manifest = JSONObject()
            .put("schema", "qaz.multiplatform.workspace.v1")
            .put("exportedAtUtc", Instant.now().toString())
            .put("applicationId", BuildConfig.APPLICATION_ID)
            .put("versionName", BuildConfig.VERSION_NAME)
            .put("versionCode", BuildConfig.VERSION_CODE)
            .put("activeTargetPlatform", config.activeTargetPlatform.name)
            .put("detectedFormFactor", chrome.formFactor.name)
            .put("primaryAbi", host.primaryAbi)
            .put("supportedAbis", JSONArray(host.supportedAbis))
            .put("terminalTheme", activeTheme)
            .put("terminalFontFamily", fontFamily)
            .put("terminalFontSizeSp", fontSizeSp)
            .put("windows11SnapLayout", win11Cfg.snapLayout.name)
            .put("windows11Taskbar", win11Cfg.taskbarAlignment.name)
            .put("aiLoopbackEndpoint", "http://${config.aiLoopbackHost}:${config.aiLoopbackPort}")
            .put("supportedTargets", platformsJson)

        file.writeText(manifest.toString(2), Charsets.UTF_8)
        file
    }

    fun bridgeDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun configFile(context: Context): File = File(bridgeDir(context), CONFIG_FILE_NAME)

    fun exportedManifestFile(context: Context): File = File(bridgeDir(context), WORKSPACE_MANIFEST_NAME)

    fun saveConfig(context: Context, config: QazMultiPlatformConfig): Result<File> = runCatching {
        val file = configFile(context)
        file.writeText(config.toJson().toString(2), Charsets.UTF_8)
        file
    }

    fun loadConfig(context: Context): QazMultiPlatformConfig {
        val file = configFile(context)
        if (!file.isFile) {
            return QazMultiPlatformConfig(
                activeTargetPlatform = detectHostProfile(context).detectedPlatform,
            )
        }
        return runCatching {
            QazMultiPlatformConfig.fromJson(JSONObject(file.readText(Charsets.UTF_8)))
        }.getOrDefault(QazMultiPlatformConfig())
    }

    fun formatPlatformListReport(): String = buildString {
        appendLine("\n=== QAZ MULTI-PLATFORM TARGET MATRIX (6 PLATFORMS) ===")
        QazTargetPlatform.entries.forEach { p ->
            appendLine("  • ${p.shortBadge.padEnd(13)} ${p.displayName}")
            appendLine("      ABIs: ${p.architectures} | UI: ${p.uiParadigm}")
            appendLine("      Bridge: ${p.bridgeTransport}")
        }
    }

    fun formatQ5ToQ8ParityAndAiGateReport(context: Context): String {
        val aiGate = com.example.qaz.platform.android.QazQ5AndroidFoundationCoordinator.inspectLiveDeviceAiCapability(context)
        val upgradeReport = com.example.qaz.platform.android.QazQ5AndroidFoundationCoordinator.verifyUpgradeAndTargetSdkCompliance(context)
        val parityRows = com.example.qaz.contracts.QazBrowserCompanionContracts.buildCapabilityParityTable()
        val xdg = com.example.qaz.contracts.QazLinuxDesktopContracts.resolveXdgDirectories()
        return buildString {
            appendLine("=== Q5–Q8 DEVICE AI GATE & CROSS-TARGET PARITY REPORT ===")
            appendLine("Q5 AI Status   : ${aiGate.status.badge} (ABI=${aiGate.primaryAbi}, 64Bit=${aiGate.is64BitAbi}, JNI=${aiGate.nativeJniLoaded})")
            appendLine("Q5 AI Budget   : FreeRAM=${aiGate.availableRamMb}MB/${aiGate.totalRamMb}MB · FreeDisk=${aiGate.availableStorageMb}MB · Thermal=${aiGate.thermalStatusLabel}")
            appendLine("Q5 Model Gate  : ${aiGate.recommendedMaxModelQuant}")
            appendLine("Q5 Upgrade/SDK : ${upgradeReport.summary}")
            appendLine("Q7 Linux XDG   : cfg=${xdg.configHome} · data=${xdg.dataHome}")
            appendLine("Q8 Connector   : defaultEnabled=${com.example.qaz.contracts.QazBrowserCompanionContracts.REMOTE_CONNECTOR_ENABLED_BY_DEFAULT} (Signed HMAC-SHA256 pairing required)")
            appendLine("--- 4-Target Capability Parity Matrix (Q8.015) ---")
            parityRows.forEach { row ->
                appendLine("  • ${row.capability.name.padEnd(28)} | AND=${row.androidStatus} | WIN=${row.windows11Status} | LNX=${row.linuxDesktopStatus} | WEB=${row.browserCompanionStatus}")
            }
        }.trimEnd()
    }

    fun formatQ9ToQ18ReleaseAndExperienceReport(context: Context): String {
        val foundryCatalog = com.example.qaz.modular.QazModelFoundryLifecycleVerifier.starterCatalogWithPinnedMetadata()
        val personas = com.example.qaz.modular.QazPersonaMemoryAndToolOrchestrator.personaProfiles()
        val telemetrySpecs = com.example.qaz.modular.QazTelemetryPowerAndAccessibilityCoordinator.telemetryMetricInventory()
        val bosses = com.example.qaz.modular.QazHiddenGemsOcarinaAndGemLedgerCoordinator.alienBossCatalog()
        val releaseManifests = com.example.qaz.modular.QazMultiPlatformReleaseGateCoordinator.generatePerPlatformReleaseManifests()
        val sbom = com.example.qaz.modular.QazMultiPlatformReleaseGateCoordinator.generateSbomInventory()
        val unbundledModels = sbom.count { it.category == "EXTERNAL_MODEL_WEIGHTS_UNBUNDLED" && !it.bundledInApk }
        return buildString {
            appendLine("=== Q9–Q18 WORKBENCH, AI FOUNDRY, EXPERIENCE & RELEASE GATE REPORT ===")
            appendLine("Q9–Q10 Safety  : Deterministic Session Close · Metachar-Safe cd · L1-L4 App-Sandbox Threat Model · DEX/JAR/SO Blocked")
            appendLine("Q11–Q12 Foundry: ${foundryCatalog.size} Pinned GGUF Entries (${foundryCatalog.joinToString { it.modelId }}) · Atomic .part Promotion")
            appendLine("Q13 Personas   : ${personas.values.joinToString { "${it.persona.displayName}@${it.version}" }} · Immutable Safety Preamble · Explicit Tool Consent")
            appendLine("Q14–Q15 UX/HUD : 4 Icon Packs -> Canonical Routes · Stage A/B/IDLE_FULLY_STILL · 0ms Hidden Polling (${telemetrySpecs.size} Tagged Metrics)")
            appendLine("Q16 Arcade/Gem : 4-Tap Shuttle Gate · ${bosses.size} Bosses (Incl. Crown Jellyfish Sovereign) · Local-Only GEM Ledger")
            appendLine("Q17–Q18 Gate   : 4MB LRU Preview Cache · 1500-Line Ring Buffer · ${unbundledModels} Unbundled Model Weights in SBOM · Default-Redacted Support Bundle")
            appendLine("--- Per-Platform Release Manifest Matrix (Q18.001–Q18.006) ---")
            releaseManifests.forEach { m ->
                appendLine("  • ${m.platform.name.padEnd(16)} | ${m.displayBetaVersion} | nativeVer=${m.platformNativeVersionId.padEnd(22)} | status=${m.supportStatus.badge} | maturity=${m.maturityLevel.label}")
            }
        }.trimEnd()
    }

    fun formatTerminalStatusReport(context: Context): String {
        val host = detectHostProfile(context)
        val cfg = loadConfig(context)
        val chrome = computeAdaptiveChromePolicy(host.screenWidthDp, cfg)
        val aiGate = com.example.qaz.platform.android.QazQ5AndroidFoundationCoordinator.inspectLiveDeviceAiCapability(context)
        return buildString {
            appendLine("\n=== QAZ GEMSTONE MULTI-PLATFORM RUNTIME STATUS ===")
            appendLine("Package / Ver  : ${BuildConfig.APPLICATION_ID} · ${BuildConfig.VERSION_NAME} (vc=${BuildConfig.VERSION_CODE})")
            appendLine("Detected Host  : ${host.detectedPlatform.displayName} (${host.formFactor.label})")
            appendLine("Active Target  : ${cfg.activeTargetPlatform.displayName} [${cfg.activeTargetPlatform.shortBadge}] (${cfg.activeTargetPlatform.supportStatus.badge})")
            appendLine("CPU ABIs       : ${host.supportedAbis.joinToString(", ")}")
            appendLine("Q5 Local AI    : ${aiGate.status.badge} · ${aiGate.recommendedMaxModelQuant}")
            appendLine("Adaptive UI    : rail=${chrome.useNavigationRail}, twoPane=${chrome.useTwoPaneListDetail}, 3Col=${chrome.useThreeColumnWorkbench}, pointer=${chrome.pointerHoverEnabled}")
            appendLine("AI Loopback    : http://${cfg.aiLoopbackHost}:${cfg.aiLoopbackPort}")
            appendLine("Subcommands    : qaz-platform [status|list|target <android|dex|win11|linux|macos|web>|path <p>|script <target>|export|qphase]")
        }
    }
}

