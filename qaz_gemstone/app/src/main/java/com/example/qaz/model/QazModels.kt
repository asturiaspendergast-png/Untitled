package com.example.qaz.model

import androidx.annotation.DrawableRes
import com.example.R

enum class IsolationTier(
    val level: Int,
    val codeName: String,
    val dirName: String,
    val shortTitle: String,
    val description: String,
    val isReadMostly: Boolean,
) {
    TIER_1_SANDBOX_ROOT(
        level = 1,
        codeName = "SANDBOX_ROOT",
        dirName = "tier1-sandbox-root",
        shortTitle = "L1 · Root Sandbox",
        description = "Host application boundary & immutable desktop configuration. Protected against accidental writes.",
        isReadMostly = true,
    ),
    TIER_2_TERMINAL_SHELL(
        level = 2,
        codeName = "TERMINAL_SHELL",
        dirName = "tier2-shell-env",
        shortTitle = "L2 · Terminal Shell",
        description = "Interactive /system/bin/sh PTY workspace with QAZ shell builtins and isolated home.",
        isReadMostly = false,
    ),
    TIER_3_DEV_WORKFLOW(
        level = 3,
        codeName = "DEV_WORKFLOW",
        dirName = "tier3-dev-workflow",
        shortTitle = "L3 · Dev Workflow",
        description = "Safe development container for Vim editing, scripts, diffs, X11 applets, and modular plugins.",
        isReadMostly = false,
    ),
    TIER_4_PYTHON_STORAGE(
        level = 4,
        codeName = "PYTHON_STORAGE",
        dirName = "tier4-py-storage",
        shortTitle = "L4 · Python & Storage",
        description = "Python execution container with persistent private and SAF volume mounts across sessions.",
        isReadMostly = false,
    );

    companion object {
        fun fromLevel(level: Int): IsolationTier =
            entries.firstOrNull { it.level == level } ?: TIER_2_TERMINAL_SHELL
    }
}

enum class DesktopRoute(val title: String) {
    DESKTOP("Desktop"),
    TERMINAL("Terminal"),
    VIM_EDITOR("Vim Editor"),
    FILES("Files & Volumes"),
    X11_DISPLAY("X11 Display"),
    PACKAGE_MANAGER("qaz-pkg"),
    PYTHON_CONTAINER("Python Lab"),
    PLUGIN_MANAGER("Plugins"),
    SYSTEM_VOLUMES("System"),
    SETTINGS("Settings"),
    ANDROID_SHORTCUTS("Android Apps"),
    MEDIA_PLAYER("SkullGems"),
    LINUX_SUITE("Linux Apps"),
    POWER_MANAGER("Power Manager"),
    MESSENGER("Messenger"),
    QAZ_COMPANION("QAZ Companion"),
    QAZ_ACADEMY("QAZ Academy"),
    QAZ_MATH_ENGINE("QAZ Math Engine"),
    QAZ_PERSONA_STUDIO("QAZ Persona"),
    VERA_BISHOP_CORE("Vera Bishop"),
    QAZ_ROOTLESS_SWORD("Rootless Sword"),
    QAZ_STORE("QAZ Store"),
    QAZ_PRO_KEYBOARD("QAZ Pro Keyboard"),
    QAZ_LINK_HUB("QAZ Link & Sync"),
}

enum class AppCategory {
    SYSTEM,
    PACKAGE,
    X11_APP,
    LINUX_APP,
    ANDROID_SHORTCUT,
}

enum class LinuxAppKind(
    val id: String,
    val command: String,
    val title: String,
    val subtitle: String,
    val iconKey: String,
    val defaultTier: IsolationTier,
) {
    HTOP("linux_htop", "htop", "htop Monitor", "Live CPU, RAM, PTY & tier telemetry", "diagnostics", IsolationTier.TIER_1_SANDBOX_ROOT),
    NANO("linux_nano", "nano", "nano Editor", "Console editor with ^O write & ^K cut", "developer", IsolationTier.TIER_3_DEV_WORKFLOW),
    GIT("linux_git", "git", "git Studio", "Tier 3 snapshots, SHA commits & diffs", "developer", IsolationTier.TIER_3_DEV_WORKFLOW),
    CURL("linux_curl", "curl", "curl Client", "HTTP/HTTPS tester & header inspector", "network", IsolationTier.TIER_2_TERMINAL_SHELL),
    GREP("linux_grep", "grep", "grep & find", "Recursive regex & filename search", "app_library", IsolationTier.TIER_2_TERMINAL_SHELL),
    HEXEDIT("linux_hexedit", "hexedit", "hexedit Dump", "Hexadecimal & ASCII binary inspector", "rescue", IsolationTier.TIER_3_DEV_WORKFLOW),
    CRON("linux_cron", "cron", "cron Runner", "Scheduled workspace tasks & logs", "updates", IsolationTier.TIER_2_TERMINAL_SHELL),
    TAR("linux_tar", "tar", "tar & SHA256", "ZIP archive packer & checksum audit", "storage", IsolationTier.TIER_4_PYTHON_STORAGE),
    MAN("linux_man", "man", "man Pages", "Interactive Linux & QAZ reference", "help", IsolationTier.TIER_1_SANDBOX_ROOT),
    QAZFETCH("linux_qazfetch", "qazfetch", "qazfetch Spec", "System neofetch & container probe", "system", IsolationTier.TIER_1_SANDBOX_ROOT),
    STORAGE("linux_qazdisk", "qazdisk", "qazdisk VFS", "SQLite 5GB sparse volume & /host tiers", "storage", IsolationTier.TIER_4_PYTHON_STORAGE),
    BOOTCHAIN("linux_bootchain", "bootchain", "bootchain", "5-stage boot sequence & IPC verifier", "system", IsolationTier.TIER_1_SANDBOX_ROOT),
    JQ("linux_jq", "jq", "jq / CSV Lab", "Structured JSON & CSV table transformer", "developer", IsolationTier.TIER_3_DEV_WORKFLOW),
    DIFF("linux_diff", "diff", "diff Studio", "Unified container file comparator", "files", IsolationTier.TIER_3_DEV_WORKFLOW),
    ENVCTL("linux_envctl", "envctl", "envctl & Lint", "Tier 2 env manager & static safety lint", "diagnostics", IsolationTier.TIER_2_TERMINAL_SHELL),
    NETSTAT("linux_netstat", "netstat", "netstat Probe", "Interfaces, DNS, X11 & LLM loopback net", "network", IsolationTier.TIER_2_TERMINAL_SHELL),
}

enum class TerminalSplitLayout(val label: String, val paneCapacity: Int) {
    SINGLE("Single", 1),
    SPLIT_HORIZONTAL("Dual H", 2),
    SPLIT_VERTICAL("Dual V", 2),
    QUAD_GRID("Quad 2x2", 4);

    companion object {
        fun fromNameOrDefault(name: String?): TerminalSplitLayout =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SINGLE
    }
}

enum class TerminalCursorStyle(val label: String, val glyph: String) {
    BLOCK("Block", "█"),
    BEAM("Beam", "▏"),
    UNDERLINE("Underline", "_");

    companion object {
        fun fromNameOrDefault(name: String?): TerminalCursorStyle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: BLOCK
    }
}

enum class QazShellProfile(
    val id: String,
    val title: String,
    val tier: IsolationTier,
    val initCommand: String,
    val subtitle: String,
) {
    DEFAULT_L2("shell_l2", "Shell L2", IsolationTier.TIER_2_TERMINAL_SHELL, "qaz-info", "Interactive rootless POSIX & QAZ shell"),
    DEV_L3("dev_l3", "Dev L3", IsolationTier.TIER_3_DEV_WORKFLOW, "ls -la", "Dev workflow with Vim, C++20, and Git snapshots"),
    PYTHON_L4("py_l4", "Python L4", IsolationTier.TIER_4_PYTHON_STORAGE, "storage status", "Python 3.12 + /sparse 5GB WAL storage"),
    SECDEV_AUDIT("secdev", "SecDev L2", IsolationTier.TIER_2_TERMINAL_SHELL, "qaz-proc summary", "JWT, TLS, OWASP audit & hash pipeline"),
    STORAGE_OPS("storage", "Storage Ops", IsolationTier.TIER_4_PYTHON_STORAGE, "mount", "Hybrid /sparse + /host/L1..L4 & boot-chain"),
}

enum class TierSelectionMode(val label: String) {
    AUTO("Auto-Protect"),
    MANUAL("User Choice"),
}

enum class UiLayoutMode(val label: String) {
    AUTO("Auto (Orientation)"),
    ANDROID_PORTRAIT("Mobile Mode (Touch-First)"),
    LINUX_DESKTOP("QAZ Desktop Mode"),
}

enum class IconPackStyle(val label: String) {
    VITA_HOLO("QAZ Glass Medallion Pack"),
    CLASSIC("Classic Tile"),
}

enum class DesktopIconDensity(
    val label: String,
    val coinDp: Int,
    val minCellDp: Int,
) {
    COMPACT("Compact", 54, 78),
    BALANCED("Balanced", 64, 88),
    SPACIOUS("Spacious", 74, 102);

    companion object {
        fun fromNameOrDefault(name: String?): DesktopIconDensity =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: BALANCED
    }
}

enum class FolderTintFamily(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val sphereCoreHex: Long,
) {
    HOLO_PRISM("Holo Prism", 0xFF2EE8FFL, 0xFFB85CFFFFL, 0x88103878L),
    CLEAR_LENS("Clear Lens", 0xFF70D8FFL, 0xFF4C8CFFFFL, 0x7A0B244FL),
    PEARL_FROST("Pearl Frost", 0xFFF4B6FFL, 0xFF9384FFFFL, 0x80251C4AL),
    CARBON_STARFIELD("Carbon Starfield", 0xFF8FD9FFL, 0xFF6272A4L, 0x920A101FL),
    FLUID_NEBULA("Fluid Nebula", 0xFF39E5B6L, 0xFF3A86FFL, 0x840B2F4DL),
    AMBER_SIGNAL("Amber Signal", 0xFFFFB648L, 0xFFFF6E54L, 0x80321B0EL);

    companion object {
        fun fromNameOrDefault(name: String?): FolderTintFamily =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: HOLO_PRISM
    }
}

/**
 * Per-folder visual overrides (icon family + subtle ambient wallpaper tint derived from tintFamily),
 * persisted in DataStore without changing Room schema v2 (Roadmap 087, 088).
 */
data class FolderAppearanceConfig(
    val iconStyleOverride: IconPackStyle? = null,
    val ambientWallpaperTint: Boolean = true,
)

object QazFolderThemeRegistry {
    fun parse(rawJson: String): Map<String, FolderAppearanceConfig> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed.length > 64 * 1024) return emptyMap()
        return runCatching {
            val root = org.json.JSONObject(trimmed)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val folderId = keys.next().take(64)
                    val obj = root.optJSONObject(folderId) ?: continue
                    val styleName = obj.optString("iconStyle", "").trim()
                    val style = IconPackStyle.entries.firstOrNull { it.name == styleName }
                    val ambient = obj.optBoolean("ambientTint", true)
                    put(folderId, FolderAppearanceConfig(iconStyleOverride = style, ambientWallpaperTint = ambient))
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun serialize(map: Map<String, FolderAppearanceConfig>): String {
        if (map.isEmpty()) return ""
        val root = org.json.JSONObject()
        map.forEach { (folderId, cfg) ->
            root.put(
                folderId,
                org.json.JSONObject().apply {
                    put("iconStyle", cfg.iconStyleOverride?.name ?: "AUTO")
                    put("ambientTint", cfg.ambientWallpaperTint)
                },
            )
        }
        return root.toString()
    }

    fun forFolder(rawJson: String, folderId: String): FolderAppearanceConfig =
        parse(rawJson)[folderId] ?: FolderAppearanceConfig()

    fun updateFolder(
        rawJson: String,
        folderId: String,
        transform: (FolderAppearanceConfig) -> FolderAppearanceConfig,
    ): String {
        val mutable = parse(rawJson).toMutableMap()
        val updated = transform(mutable[folderId] ?: FolderAppearanceConfig())
        if (updated == FolderAppearanceConfig()) {
            mutable.remove(folderId)
        } else {
            mutable[folderId] = updated
        }
        return serialize(mutable)
    }
}

data class DesktopPageInfo(
    val pageIndex: Int,
    val title: String,
)

object QazDesktopLayoutConfig {
    val defaultPages = listOf(
        DesktopPageInfo(0, "Home"),
        DesktopPageInfo(1, "Tools"),
        DesktopPageInfo(2, "Extras"),
    )

    fun titleForPage(pageIndex: Int): String =
        defaultPages.firstOrNull { it.pageIndex == pageIndex }?.title ?: "Page ${pageIndex + 1}"
}

enum class TerminalFontFamily(
    val label: String,
    val shortLabel: String,
) {
    JETBRAINS_MONO("JetBrains Mono", "JetBrains"),
    FIRA_CODE("Fira Code", "Fira"),
    ROBOTO_MONO("Roboto Mono", "Roboto"),
    SOURCE_CODE_PRO("Source Code Pro", "Source"),
    UBUNTU_MONO("Ubuntu Mono", "Ubuntu"),
    SYSTEM_MONOSPACE("System Monospace", "System");

    companion object {
        fun fromNameOrDefault(name: String?): TerminalFontFamily =
            entries.firstOrNull {
                it.name.equals(name, ignoreCase = true) ||
                    it.label.equals(name, ignoreCase = true) ||
                    it.shortLabel.equals(name, ignoreCase = true)
            } ?: JETBRAINS_MONO
    }
}

enum class TerminalThemeMode(val label: String) {
    DARK("Dark Mode"),
    LIGHT("Light Mode");

    companion object {
        fun fromNameOrDefault(name: String?): TerminalThemeMode =
            entries.firstOrNull {
                it.name.equals(name, ignoreCase = true) || it.label.equals(name, ignoreCase = true)
            } ?: DARK
    }
}

enum class TerminalColorTheme(
    val label: String,
    val backgroundHex: Long,
    val headerBgHex: Long,
    val borderHex: Long,
    val defaultTextHex: Long,
    val promptHex: Long,
    val commandHex: Long,
    val accentHex: Long,
    val errorHex: Long,
    val warningHex: Long,
    val isLightMode: Boolean = false,
) {
    NEON_DISTRICT(
        label = "Neon District",
        backgroundHex = 0xFF070A12L,
        headerBgHex = 0xFF0E1526L,
        borderHex = 0xFF23D6FFL,
        defaultTextHex = 0xFFE6F1FFL,
        promptHex = 0xFF39E5B6L,
        commandHex = 0xFF38E8FFL,
        accentHex = 0xFFFF3DA5L,
        errorHex = 0xFFFF5E7EL,
        warningHex = 0xFFFFC157L,
        isLightMode = false,
    ),
    MATRIX_PHOSPHOR(
        label = "Matrix Phosphor",
        backgroundHex = 0xFF030B04L,
        headerBgHex = 0xFF081A0AL,
        borderHex = 0xFF22E55CL,
        defaultTextHex = 0xFFB8FFC8L,
        promptHex = 0xFF3BFF78L,
        commandHex = 0xFF8CFFADL,
        accentHex = 0xFF17B84AL,
        errorHex = 0xFFFF5E6CL,
        warningHex = 0xFFD9FF66L,
        isLightMode = false,
    ),
    AMBER_VT100(
        label = "Amber VT100",
        backgroundHex = 0xFF100A03L,
        headerBgHex = 0xFF1E1306L,
        borderHex = 0xFFFFAA33L,
        defaultTextHex = 0xFFFFD89BL,
        promptHex = 0xFFFFB648L,
        commandHex = 0xFFFFE5B8L,
        accentHex = 0xFFFF7A29L,
        errorHex = 0xFFFF5555L,
        warningHex = 0xFFFFD166L,
        isLightMode = false,
    ),
    DRACULA_VIOLET(
        label = "Dracula Violet",
        backgroundHex = 0xFF161321L,
        headerBgHex = 0xFF221D33L,
        borderHex = 0xFFBD93F9L,
        defaultTextHex = 0xFFF8F8F2L,
        promptHex = 0xFF50FA7BL,
        commandHex = 0xFF8BE9FDL,
        accentHex = 0xFFFF79C6L,
        errorHex = 0xFFFF5555L,
        warningHex = 0xFFF1FA8CL,
        isLightMode = false,
    ),
    SOLARIZED_ABYSS(
        label = "Solarized Abyss",
        backgroundHex = 0xFF00212BL,
        headerBgHex = 0xFF073642L,
        borderHex = 0xFF2AA198L,
        defaultTextHex = 0xFF93A1A1L,
        promptHex = 0xFF859900L,
        commandHex = 0xFF268BD2L,
        accentHex = 0xFFD33682L,
        errorHex = 0xFFDC322FL,
        warningHex = 0xFFB58900L,
        isLightMode = false,
    ),
    MONOKAI_CRIMSON(
        label = "Monokai Crimson",
        backgroundHex = 0xFF19171CL,
        headerBgHex = 0xFF26232BL,
        borderHex = 0xFFF92672L,
        defaultTextHex = 0xFFF8F8F0L,
        promptHex = 0xFFA6E22EL,
        commandHex = 0xFF66D9EFL,
        accentHex = 0xFFFD971FL,
        errorHex = 0xFFF92672L,
        warningHex = 0xFFE6DB74L,
        isLightMode = false,
    ),
    DAYLIGHT_PAPER(
        label = "Daylight Paper (Light)",
        backgroundHex = 0xFFF7F9FCL,
        headerBgHex = 0xFFE6ECF5L,
        borderHex = 0xFF0077B6L,
        defaultTextHex = 0xFF111827L,
        promptHex = 0xFF007A5AL,
        commandHex = 0xFF0056B3L,
        accentHex = 0xFFC2185BL,
        errorHex = 0xFFC62828L,
        warningHex = 0xFFB26A00L,
        isLightMode = true,
    ),
    SOLARIZED_LIGHT(
        label = "Solarized Light",
        backgroundHex = 0xFFFDF6E3L,
        headerBgHex = 0xFFEEE8D5L,
        borderHex = 0xFF2AA198L,
        defaultTextHex = 0xFF3B4B52L,
        promptHex = 0xFF5B7300L,
        commandHex = 0xFF1E6FA8L,
        accentHex = 0xFFC2185BL,
        errorHex = 0xFFDC322FL,
        warningHex = 0xFF9E7400L,
        isLightMode = true,
    );

    val themeMode: TerminalThemeMode
        get() = if (isLightMode) TerminalThemeMode.LIGHT else TerminalThemeMode.DARK

    companion object {
        fun fromNameOrDefault(name: String?): TerminalColorTheme =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.label.equals(name, ignoreCase = true) }
                ?: NEON_DISTRICT

        fun resolveForMode(themeName: String?, modeName: String?): TerminalColorTheme {
            val baseTheme = fromNameOrDefault(themeName)
            if (modeName.isNullOrBlank()) return baseTheme
            val targetMode = TerminalThemeMode.fromNameOrDefault(modeName)
            return when (targetMode) {
                TerminalThemeMode.LIGHT -> if (baseTheme.isLightMode) baseTheme else DAYLIGHT_PAPER
                TerminalThemeMode.DARK -> if (!baseTheme.isLightMode) baseTheme else NEON_DISTRICT
            }
        }
    }
}

enum class VisualizerStyle(val label: String) {
    SPECTRUM_BARS("Spectrum Bars"),
    NEON_WAVE("Oscilloscope"),
    RADIAL_PULSE("Radial Pulse"),
    DUAL_VU("Dual VU + Fall"),
    HOLOGRAPHIC_RIBBON("Holo Ribbon"),
    STARFIELD_FFT("Starfield FFT"),
    PRISM_MANDALA("Prism Mandala"),
    SPECTROGRAM_WATERFALL("Spectrogram"),
    NEON_MATRIX("Neon Matrix"),
    LISSAJOUS_SCOPE("Phase Scope"),
    BEAT_TUNNEL("Beat Tunnel"),
    VINYL_ORBIT("Vinyl Orbit"),
}

enum class SkullGemsSkin(
    val label: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val panelHex: Long,
    val borderHex: Long,
) {
    GEMSTONE_NEON("Gemstone Neon", 0xFF23D6FFL, 0xFFFF3DA5L, 0xFF070A12L, 0xFF23D6FFL),
    WINAMP_AMBER("QAZ Amber Classic", 0xFFFFB648L, 0xFF39E5B6L, 0xFF14110DL, 0xFFFFAA33L),
    PLAY_MUSIC_ORANGE("Play Music '14", 0xFFFF6E24L, 0xFFFFD166L, 0xFF18110EL, 0xFFFF6E24L),
    VLC_DARK("QAZ Media Studio", 0xFFFF8800L, 0xFF38E8FFL, 0xFF101318L, 0xFFFF8800L),
    EMERALD_MATRIX("Emerald Matrix", 0xFF39E5B6L, 0xFF8CFFADL, 0xFF040D07L, 0xFF22E55CL),
}

enum class SkullGemsLibraryTab(val label: String) {
    DECK("Deck"),
    LIBRARY("Library"),
    QUEUE("Queue"),
}

enum class RepeatMode(val label: String) {
    OFF("Off"),
    ALL("Loop All"),
    ONE("Loop One"),
}

enum class X11AppKind(
    val command: String,
    val windowTitle: String,
    val subtitle: String,
) {
    XCLOCK("xclock", "xclock — X11 Vector Clock", "Real-time X11 analog & digital display"),
    XSYSMON("xsysmon", "xsysmon — X11 Kernel Telemetry", "Live memory, PTY & 4-tier container monitor"),
    XCALC("xcalc", "xcalc — X11 Scientific Calc", "Desktop floating scientific keypad"),
    XDRAW("xdraw", "xdraw — X11 Framebuffer Paint", "Interactive pixel & vector canvas"),
    XPLOT("xplot", "xplot — X11 Vector Data Grapher", "Live CSV series plotter & sparkline telemetry"),
    XHEX("xhex", "xhex — X11 Binary & Hex Inspector", "Magic-byte signature & hex dump viewer"),
}

enum class VimMode(val label: String) {
    NORMAL("NORMAL"),
    INSERT("INSERT"),
    VISUAL("VISUAL"),
    COMMAND("COMMAND"),
}

enum class SafErrorKind(val title: String) {
    PERMISSION_REVOKED("Permission Revoked"),
    READ_ONLY("Read-Only Provider"),
    NOT_FOUND("Item Missing"),
    BINARY_FILE("Binary / Non-UTF8"),
    NAME_COLLISION("Name Exists"),
    IO_FAILURE("Storage I/O Error"),
}

data class SafErrorState(
    val kind: SafErrorKind,
    val message: String,
    val recoverableRegrant: Boolean = false,
)

data class FileEntry(
    val name: String,
    val pathOrUri: String,
    val isDirectory: Boolean,
    val sizeBytes: Long?,
    val isSaf: Boolean,
    val lastModifiedMs: Long = 0L,
)

data class AndroidShortcutTemplate(
    val id: String,
    val label: String,
    val subtitle: String,
    val iconKey: String,
    val intentAction: String,
    val intentCategory: String? = null,
    val intentUri: String? = null,
)

object QazIconCatalog {
    @DrawableRes
    fun drawableForKey(key: String): Int = when {
        key.startsWith("dyn:") -> R.drawable.qaz_icon_app_library
        key == "ai_lab" -> R.drawable.qaz_icon_ai_lab
        key == "app_library" -> R.drawable.qaz_icon_app_library
        key == "browser" -> R.drawable.qaz_icon_browser
        key == "developer" -> R.drawable.qaz_icon_developer
        key == "devices" -> R.drawable.qaz_icon_devices
        key == "diagnostics" -> R.drawable.qaz_icon_diagnostics
        key == "files" -> R.drawable.qaz_icon_files
        key == "games" -> R.drawable.qaz_icon_games
        key == "help" -> R.drawable.qaz_icon_help
        key == "home" -> R.drawable.qaz_icon_home
        key == "learning" -> R.drawable.qaz_icon_learning
        key == "media" -> R.drawable.qaz_icon_media
        key == "network" -> R.drawable.qaz_icon_network
        key == "power" -> R.drawable.qaz_icon_power
        key == "rescue" -> R.drawable.qaz_icon_rescue
        key == "settings" -> R.drawable.qaz_icon_settings
        key == "storage" -> R.drawable.qaz_icon_storage
        key == "system" -> R.drawable.qaz_icon_system
        key == "terminal" -> R.drawable.qaz_icon_terminal
        key == "updates" -> R.drawable.qaz_icon_updates
        key == "qaz_companion" -> R.drawable.qaz_companion_avatar
        key == "messenger" -> R.drawable.qaz_icon_network
        key == "android_apps" -> R.drawable.qaz_icon_games
        else -> R.drawable.qaz_icon_app_library
    }
}
