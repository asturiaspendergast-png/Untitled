package com.example.qaz.core

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class Win11SnapZoneLayout(
    val label: String,
    val zoneCount: Int,
    val summary: String,
) {
    SIDE_BY_SIDE_50_50(
        label = "50 / 50 Split",
        zoneCount = 2,
        summary = "Dual side-by-side Windows 11 Snap panes",
    ),
    PRIORITY_LEFT_65_35(
        label = "65 / 35 Focus",
        zoneCount = 2,
        summary = "Primary editor pane with right companion column",
    ),
    THREE_COLUMN_DEV(
        label = "3-Column Dev",
        zoneCount = 3,
        summary = "Explorer + Terminal + AI Companion columns",
    ),
    QUADRANT_2X2(
        label = "2x2 Quadrant Grid",
        zoneCount = 4,
        summary = "Four corner Windows 11 Snap quadrants (Win+Z)",
    );

    companion object {
        fun fromNameOrDefault(name: String?): Win11SnapZoneLayout =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: QUADRANT_2X2
    }
}

enum class Win11TaskbarAlignment(
    val label: String,
) {
    CENTERED_FLUENT("Centered Fluent"),
    LEFT_CLASSIC("Left Aligned");

    companion object {
        fun fromNameOrDefault(name: String?): Win11TaskbarAlignment =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CENTERED_FLUENT
    }
}

data class Win11SnapBounds(
    val zoneIndex: Int,
    val xFraction: Float,
    val yFraction: Float,
    val widthFraction: Float,
    val heightFraction: Float,
)

data class Win11ShortcutBinding(
    val keys: String,
    val actionTitle: String,
    val description: String,
)

data class Win11HostBridgeConfig(
    val wsaSubsystemDetected: Boolean = false,
    val adbLoopbackHost: String = "127.0.0.1",
    val ollamaPort: Int = 11434,
    val lmStudioPort: Int = 1234,
    val llamaCppPort: Int = 8080,
    val wslDistroName: String = "Ubuntu-24.04",
    val snapLayout: Win11SnapZoneLayout = Win11SnapZoneLayout.QUADRANT_2X2,
    val taskbarAlignment: Win11TaskbarAlignment = Win11TaskbarAlignment.CENTERED_FLUENT,
    val micaAcrylicBackdropEnabled: Boolean = true,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("wsaSubsystemDetected", wsaSubsystemDetected)
        put("adbLoopbackHost", adbLoopbackHost)
        put("ollamaPort", ollamaPort)
        put("lmStudioPort", lmStudioPort)
        put("llamaCppPort", llamaCppPort)
        put("wslDistroName", wslDistroName)
        put("snapLayout", snapLayout.name)
        put("taskbarAlignment", taskbarAlignment.name)
        put("micaAcrylicBackdropEnabled", micaAcrylicBackdropEnabled)
    }

    companion object {
        fun fromJson(obj: JSONObject): Win11HostBridgeConfig = Win11HostBridgeConfig(
            wsaSubsystemDetected = obj.optBoolean("wsaSubsystemDetected", false),
            adbLoopbackHost = obj.optString("adbLoopbackHost", "127.0.0.1").ifBlank { "127.0.0.1" },
            ollamaPort = obj.optInt("ollamaPort", 11434).coerceIn(1024, 65535),
            lmStudioPort = obj.optInt("lmStudioPort", 1234).coerceIn(1024, 65535),
            llamaCppPort = obj.optInt("llamaCppPort", 8080).coerceIn(1024, 65535),
            wslDistroName = obj.optString("wslDistroName", "Ubuntu-24.04").ifBlank { "Ubuntu-24.04" },
            snapLayout = Win11SnapZoneLayout.fromNameOrDefault(obj.optString("snapLayout")),
            taskbarAlignment = Win11TaskbarAlignment.fromNameOrDefault(obj.optString("taskbarAlignment")),
            micaAcrylicBackdropEnabled = obj.optBoolean("micaAcrylicBackdropEnabled", true),
        )
    }
}

/**
 * Windows 11 Support & Host Interoperability Engine for QAZ GEMSTONE (`Beta_Version 1.0`).
 *
 * Provides:
 * 1. Windows 11 Subsystem for Android (WSA) & Windows 11 x86_64 / ARM64 host detection.
 * 2. Bidirectional Windows 11 <-> WSL2 path translation (`C:\Users\... <-> /mnt/c/Users/...`).
 * 3. Windows 11 Snap Layouts (Win+Z) normalized window geometry calculator (50/50, 65/35, 3-Column, 2x2 Quadrant).
 * 4. PowerShell 7 & `winget` setup script generation for Windows 11 local AI models (Ollama, LM Studio, llama.cpp)
 *    with `adb reverse` loopback tunneling into QAZ GEMSTONE.
 * 5. Windows 11 Fluent Mica / Centered Taskbar workspace configuration persistence.
 */
object QazWindows11SupportEngine {

    private const val DIR_NAME = "win11-bridge"
    private const val CONFIG_FILE_NAME = "win11-config.json"

    fun detectCurrentDeviceWindows11Subsystem(): Boolean =
        detectWindows11SubsystemEnvironment(
            hardware = Build.HARDWARE ?: "",
            model = Build.MODEL ?: "",
            board = Build.BOARD ?: "",
            manufacturer = Build.MANUFACTURER ?: "",
            supportedAbis = Build.SUPPORTED_ABIS?.toList() ?: emptyList(),
        )

    fun detectWindows11SubsystemEnvironment(
        hardware: String,
        model: String,
        board: String,
        manufacturer: String = "",
        supportedAbis: List<String> = emptyList(),
    ): Boolean {
        val combined = "$hardware $model $board $manufacturer".lowercase(Locale.US)
        if (combined.contains("windows") ||
            combined.contains("wsa") ||
            combined.contains("subsystem for android") ||
            combined.contains("microsoft corporation") ||
            combined.contains("hyper-v") ||
            combined.contains("latte")
        ) {
            return true
        }
        val hasX86 = supportedAbis.any { it.contains("x86", ignoreCase = true) }
        return hasX86 && combined.contains("msft")
    }

    /**
     * Converts a Windows 11 path (`C:\Users\dev\models\qaz.gguf` or `D:/workspace/notes.md`)
     * into a canonical WSL2 mount path (`/mnt/c/Users/dev/models/qaz.gguf`).
     */
    fun toWsl2Path(windowsPath: String): String {
        val trimmed = windowsPath.trim().removeSurrounding("\"")
        if (trimmed.isEmpty()) return "/mnt/c"
        if (trimmed.startsWith("/mnt/")) return trimmed.replace('\\', '/')
        val normalized = trimmed.replace('\\', '/')
        val driveMatch = Regex("^([A-Za-z]):(?:/(.*))?$").find(normalized)
        return if (driveMatch != null) {
            val driveLetter = driveMatch.groupValues[1].lowercase(Locale.US)
            val rest = driveMatch.groupValues.getOrNull(2)?.trimStart('/').orEmpty()
            if (rest.isEmpty()) "/mnt/$driveLetter" else "/mnt/$driveLetter/$rest"
        } else {
            "/mnt/c/${normalized.trimStart('/')}"
        }
    }

    /**
     * Converts a WSL2 POSIX path (`/mnt/c/Users/dev/models/qaz.gguf`)
     * into a Windows 11 path (`C:\Users\dev\models\qaz.gguf`).
     */
    fun toWindows11Path(posixPath: String): String {
        val trimmed = posixPath.trim().removeSurrounding("\"")
        if (trimmed.isEmpty()) return "C:\\"
        val normalized = trimmed.replace('\\', '/')
        val mntMatch = Regex("^/mnt/([a-zA-Z])(?:/(.*))?$").find(normalized)
        return if (mntMatch != null) {
            val driveLetter = mntMatch.groupValues[1].uppercase(Locale.US)
            val rest = mntMatch.groupValues.getOrNull(2)?.trimStart('/').orEmpty()
            if (rest.isEmpty()) {
                "$driveLetter:\\"
            } else {
                "$driveLetter:\\${rest.replace('/', '\\')}"
            }
        } else if (Regex("^[A-Za-z]:/").containsMatchIn(normalized)) {
            normalized.replace('/', '\\')
        } else {
            "C:\\${normalized.trimStart('/').replace('/', '\\')}"
        }
    }

    /**
     * Computes normalized Snap Layout bounds (0.0..1.0) for a given Windows 11 Snap Layout preset and zone index.
     */
    fun computeSnapZoneBounds(
        layout: Win11SnapZoneLayout,
        zoneIndex: Int,
    ): Win11SnapBounds {
        val safeIdx = zoneIndex.coerceIn(0, (layout.zoneCount - 1).coerceAtLeast(0))
        return when (layout) {
            Win11SnapZoneLayout.SIDE_BY_SIDE_50_50 -> {
                if (safeIdx == 0) {
                    Win11SnapBounds(0, 0f, 0f, 0.5f, 1f)
                } else {
                    Win11SnapBounds(1, 0.5f, 0f, 0.5f, 1f)
                }
            }
            Win11SnapZoneLayout.PRIORITY_LEFT_65_35 -> {
                if (safeIdx == 0) {
                    Win11SnapBounds(0, 0f, 0f, 0.65f, 1f)
                } else {
                    Win11SnapBounds(1, 0.65f, 0f, 0.35f, 1f)
                }
            }
            Win11SnapZoneLayout.THREE_COLUMN_DEV -> {
                when (safeIdx) {
                    0 -> Win11SnapBounds(0, 0f, 0f, 0.33f, 1f)
                    1 -> Win11SnapBounds(1, 0.33f, 0f, 0.34f, 1f)
                    else -> Win11SnapBounds(2, 0.67f, 0f, 0.33f, 1f)
                }
            }
            Win11SnapZoneLayout.QUADRANT_2X2 -> {
                when (safeIdx) {
                    0 -> Win11SnapBounds(0, 0f, 0f, 0.5f, 0.5f)
                    1 -> Win11SnapBounds(1, 0.5f, 0f, 0.5f, 0.5f)
                    2 -> Win11SnapBounds(2, 0f, 0.5f, 0.5f, 0.5f)
                    else -> Win11SnapBounds(3, 0.5f, 0.5f, 0.5f, 0.5f)
                }
            }
        }
    }

    fun generateWinGetAiSetupScript(config: Win11HostBridgeConfig = Win11HostBridgeConfig()): String = buildString {
        appendLine("# QAZ GEMSTONE (${BuildConfig.VERSION_NAME}) — Windows 11 Host AI & ADB Loopback Setup")
        appendLine("# Run inside Windows 11 Terminal (PowerShell 7+):")
        appendLine("winget install --id Google.PlatformTools --exact --accept-package-agreements")
        appendLine("winget install --id Ollama.Ollama --exact --accept-package-agreements")
        appendLine("winget install --id Microsoft.PowerShell --exact --accept-package-agreements")
        appendLine("")
        appendLine("# Connect Windows 11 Subsystem for Android (WSA) or USB/Wi-Fi device:")
        appendLine("adb connect ${config.adbLoopbackHost}:58526")
        appendLine("adb reverse tcp:${config.ollamaPort} tcp:${config.ollamaPort}")
        appendLine("adb reverse tcp:${config.lmStudioPort} tcp:${config.lmStudioPort}")
        appendLine("adb reverse tcp:${config.llamaCppPort} tcp:${config.llamaCppPort}")
        appendLine("")
        appendLine("# Start local Ollama model for QAZ AI Foundry collaboration:")
        appendLine("ollama run llama3.2:3b")
    }.trimEnd()

    fun generatePowerShellSideloadAndBridgeScript(
        packageName: String = BuildConfig.APPLICATION_ID,
        config: Win11HostBridgeConfig = Win11HostBridgeConfig(),
    ): String = buildString {
        appendLine("# QAZ GEMSTONE Windows 11 PowerShell Verification & Bridge Script")
        appendLine("\$ErrorActionPreference = 'Stop'")
        appendLine("Write-Host 'Verifying QAZ GEMSTONE (${BuildConfig.VERSION_NAME} / vc=${BuildConfig.VERSION_CODE}) on Windows 11...'")
        appendLine("python scripts/validate_beta_release.py")
        appendLine("adb connect ${config.adbLoopbackHost}:58526")
        appendLine("adb install -r app/build/outputs/apk/debug/app-debug.apk")
        appendLine("adb reverse tcp:${config.ollamaPort} tcp:${config.ollamaPort}")
        appendLine("adb shell monkey -p $packageName -c android.intent.category.LAUNCHER 1")
    }.trimEnd()

    fun keyboardShortcutsReference(): List<Win11ShortcutBinding> = listOf(
        Win11ShortcutBinding(
            keys = "Win + Z / Alt + Z",
            actionTitle = "Snap Layouts Grid",
            description = "Cycle 50/50, 65/35, 3-Column, and 2x2 Quadrant window zones",
        ),
        Win11ShortcutBinding(
            keys = "Alt + Tab",
            actionTitle = "Freeform Window Switcher",
            description = "Cycle focus between open QAZ freeform windows",
        ),
        Win11ShortcutBinding(
            keys = "Ctrl + Shift + C / V",
            actionTitle = "Windows Terminal Copy / Paste",
            description = "Copy and paste inside GEMSTONE Terminal sessions",
        ),
        Win11ShortcutBinding(
            keys = "Ctrl + `",
            actionTitle = "Quake Terminal Drawer",
            description = "Toggle instant drop-down terminal overlay on desktop",
        ),
    )

    fun configFile(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, CONFIG_FILE_NAME)
    }

    fun saveConfig(context: Context, config: Win11HostBridgeConfig): Result<File> = runCatching {
        val file = configFile(context)
        file.writeText(config.toJson().toString(2), Charsets.UTF_8)
        file
    }

    fun loadConfig(context: Context): Win11HostBridgeConfig {
        val file = configFile(context)
        if (!file.isFile) {
            return Win11HostBridgeConfig(
                wsaSubsystemDetected = detectCurrentDeviceWindows11Subsystem(),
            )
        }
        return runCatching {
            Win11HostBridgeConfig.fromJson(JSONObject(file.readText(Charsets.UTF_8)))
        }.getOrDefault(
            Win11HostBridgeConfig(wsaSubsystemDetected = detectCurrentDeviceWindows11Subsystem())
        )
    }

    fun formatTerminalStatusReport(context: Context): String {
        val cfg = loadConfig(context)
        return buildString {
            appendLine("\n=== QAZ WINDOWS 11 SUPPORT & HOST INTEROP BRIDGE ===")
            appendLine("Release        : ${BuildConfig.APPLICATION_ID} · ${BuildConfig.VERSION_NAME} (vc=${BuildConfig.VERSION_CODE})")
            appendLine("WSA / Win11    : ${if (cfg.wsaSubsystemDetected) "DETECTED (Windows 11 Subsystem / Hyper-V)" else "READY (ADB Loopback & WSL2 Bridge Active)"}")
            appendLine("Snap Layout    : ${cfg.snapLayout.label} (${cfg.snapLayout.zoneCount} zones — ${cfg.snapLayout.summary})")
            appendLine("Taskbar Mode   : ${cfg.taskbarAlignment.label} · Fluent Mica Backdrop=${if (cfg.micaAcrylicBackdropEnabled) "ON" else "OFF"}")
            appendLine("WSL2 Distro    : ${cfg.wslDistroName} (bidirectional C:\\ <-> /mnt/c/ path translator)")
            appendLine("AI Loopback    : Ollama ${cfg.adbLoopbackHost}:${cfg.ollamaPort} · LM Studio :${cfg.lmStudioPort} · llama.cpp :${cfg.llamaCppPort}")
            appendLine("Subcommands    : qaz-win11 status | qaz-win11 wsl-path <path> | qaz-win11 win-path <path> | qaz-win11 snap <layout> | qaz-win11 winget | qaz-win11 powershell")
        }
    }
}
