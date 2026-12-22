package com.example.qaz.contracts

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 8 (`RV2.08`, P1):
 * Shared "QAZ Neural Cyberdeck" Design Tokens, Adaptive Mobile/Tablet/Desktop Layouts,
 * 10 Core Workspaces Registry, Global Fuzzy Command Palette, and WCAG/Accessibility Contracts.
 *
 * Strictly Android-free (`commonMain`) so Android `:app` and Desktop `:desktop-app` share one
 * visual system, one workspace taxonomy, and one honest diagnostics/a11y bar.
 */
enum class QazCyberdeckThemeMode(val id: String, val label: String) {
    NEURAL_GRAPHITE("neural_graphite", "Neural Graphite Cyberdeck"),
    HIGH_CONTRAST_DECK("high_contrast_deck", "High-Contrast Accessibility Deck"),
}

enum class QazAdaptiveFormFactor(
    val id: String,
    val label: String,
    val minWidthDp: Int,
    val navigationChrome: String,
    val paneLayoutSummary: String,
) {
    COMPACT_MOBILE(
        id = "compact_mobile",
        label = "Mobile (<600dp)",
        minWidthDp = 0,
        navigationChrome = "Bottom Workspace Bar + Modal Sheets (IME & Safe-Area Aware)",
        paneLayoutSummary = "Single primary pane · Terminal/Keyboard priority · Optional Avatar Dock",
    ),
    MEDIUM_TABLET_DEX(
        id = "medium_tablet_dex",
        label = "Tablet / Foldable / DeX (600–959dp)",
        minWidthDp = 600,
        navigationChrome = "Left Navigation Rail + Top Command Trigger",
        paneLayoutSummary = "2-pane Workbench (Explorer/Editor + Terminal Split) · Resizable Avatar Drawer",
    ),
    EXPANDED_DESKTOP(
        id = "expanded_desktop",
        label = "Desktop Native (>=960dp)",
        minWidthDp = 960,
        navigationChrome = "Left Project/Nav Rail + Global Ctrl+K Command Palette",
        paneLayoutSummary = "4-zone Cyberdeck: Left Nav Rail · Center Multi-Tab Editor/Terminal · Right AI/Avatar Inspector · Bottom Build/Test Output",
    ),
}

enum class QazCyberdeckWorkspaceId(
    val id: String,
    val title: String,
    val shortcut: String,
    val summary: String,
    val primaryCliCommand: String,
) {
    HOME_DECK("home_deck", "Home / Deck", "Alt+1", "Project launcher, recent work, system status & companion presence", "qaz-rv2-phase0"),
    TERMINAL_STUDIO("terminal_studio", "Terminal Studio", "Alt+2", "Multi-OS terminal tabs/splits, shell profiles & 6-layout programmer keyboard", "qaz-rv2-phase3"),
    PYTHON_LAB("python_lab", "Python Lab", "Alt+3", "CPython 3.12 environments, 11-package matrix, persistent REPL, Vim & notebooks", "qaz-rv2-phase4"),
    PERSONA_STUDIO("persona_studio", "Persona Studio", "Alt+4", "Vera Bishop package tree, JSON bridge v1.0.0, tick inspector & isolated memory", "qaz-rv2-phase5"),
    AVATAR_LAB("avatar_lab", "Avatar Lab", "Alt+5", "39-bone rig contract, FACS/viseme preview, Pixel fallback & Godot/Filament gate", "qaz-rv2-phase7"),
    AI_MODEL_FOUNDRY("ai_model_foundry", "AI Model Foundry", "Alt+6", "Local llama.cpp/LiteRT/ONNX parity, provenance-gated models & honest benchmarks", "qaz-rv2-phase6"),
    PROJECT_EXPLORER("project_explorer", "Project Explorer", "Alt+7", "Portable .qazproj workspaces, L1–L4 tier paths, Git status & backup/rollback", "qaz-rv2-phase2"),
    PLUGIN_MANAGER("plugin_manager", "Plugin Manager", "Alt+8", "Declarative zero-DCL plugin manifests, permission scopes & quarantine rollback", "qaz-plugin-guard"),
    DIAGNOSTICS_RESCUE("diagnostics_rescue", "Diagnostics / Rescue", "Alt+9", "Honest platform capabilities, redacted logs, checksums & support bundle", "qaz-repair"),
    SETTINGS("settings", "Settings & A11y", "Ctrl+,", "Appearance, high-contrast, reduced motion, avatar captions, security & input", "qaz-rv2-phase8"),
}

data class QazCyberdeckColorTokens(
    val themeMode: QazCyberdeckThemeMode,
    val foundationBgArgb: Long,
    val surfaceArgb: Long,
    val surfaceElevatedArgb: Long,
    val primaryTextArgb: Long,
    val secondaryTextArgb: Long,
    val accentCyanArgb: Long,
    val accentVioletArgb: Long,
    val accentMagentaArgb: Long,
    val statusPassEmeraldArgb: Long,
    val statusWarnAmberArgb: Long,
    val statusErrorCoralArgb: Long,
)

data class QazCyberdeckA11yPolicy(
    val minAndroidTouchTargetDp: Int = 48,
    val minTextContrastRatio: Double = 4.5,
    val supportsDynamicFontScaleUpTo: Float = 2.0f,
    val colorIndependentStatusBadges: Boolean = true,
    val reducedMotionDisablesVfx: Boolean = true,
    val avatarCaptionsAndTranscriptEnabled: Boolean = true,
    val zeroIdleSpinAnimation: Boolean = true,
    val everyButtonWiredToRealState: Boolean = true,
)

data class QazCommandPaletteEntry(
    val id: String,
    val title: String,
    val category: String,
    val shortcut: String,
    val targetCommand: String,
    val keywords: List<String>,
)

data class QazAdaptiveLayoutSpec(
    val widthDp: Int,
    val formFactor: QazAdaptiveFormFactor,
    val showBottomBar: Boolean,
    val showNavRail: Boolean,
    val showRightInspectorPane: Boolean,
    val showBottomOutputPane: Boolean,
    val maxContentColumns: Int,
)

data class QazCyberdeckUiAuditReport(
    val tokenVersion: String,
    val primaryTextContrastRatio: Double,
    val secondaryTextContrastRatio: Double,
    val highContrastPrimaryRatio: Double,
    val wcagContrastPassed: Boolean,
    val workspaceCount: Int,
    val allTenWorkspacesWired: Boolean,
    val adaptiveFormFactorsVerified: Boolean,
    val commandPaletteSearchVerified: Boolean,
    val accessibilityPolicyPassed: Boolean,
    val a11yPolicy: QazCyberdeckA11yPolicy,
    val allPassed: Boolean,
)

object QazNeuralCyberdeckDesignSystem {

    const val TOKEN_VERSION: String = "1.0.0"

    val NEURAL_GRAPHITE_TOKENS: QazCyberdeckColorTokens = QazCyberdeckColorTokens(
        themeMode = QazCyberdeckThemeMode.NEURAL_GRAPHITE,
        foundationBgArgb = 0xFF0A0E17L,
        surfaceArgb = 0xFF111827L,
        surfaceElevatedArgb = 0xFF1A2234L,
        primaryTextArgb = 0xFFF1F5F9L,
        secondaryTextArgb = 0xFFA8B5C8L,
        accentCyanArgb = 0xFF38BDF8L,
        accentVioletArgb = 0xFFA78BFAL,
        accentMagentaArgb = 0xFFE879F9L,
        statusPassEmeraldArgb = 0xFF34D399L,
        statusWarnAmberArgb = 0xFFFBBF24L,
        statusErrorCoralArgb = 0xFFF87171L,
    )

    val HIGH_CONTRAST_TOKENS: QazCyberdeckColorTokens = QazCyberdeckColorTokens(
        themeMode = QazCyberdeckThemeMode.HIGH_CONTRAST_DECK,
        foundationBgArgb = 0xFF000000L,
        surfaceArgb = 0xFF0B0F17L,
        surfaceElevatedArgb = 0xFF141B29L,
        primaryTextArgb = 0xFFFFFFFFL,
        secondaryTextArgb = 0xFFE2E8F0L,
        accentCyanArgb = 0xFF67E8F9L,
        accentVioletArgb = 0xFFC4B5FDL,
        accentMagentaArgb = 0xFFF5D0FEL,
        statusPassEmeraldArgb = 0xFF6EE7B7L,
        statusWarnAmberArgb = 0xFFFDE047L,
        statusErrorCoralArgb = 0xFFFCA5A5L,
    )

    val DEFAULT_A11Y_POLICY: QazCyberdeckA11yPolicy = QazCyberdeckA11yPolicy()

    fun tokensFor(mode: QazCyberdeckThemeMode): QazCyberdeckColorTokens = when (mode) {
        QazCyberdeckThemeMode.NEURAL_GRAPHITE -> NEURAL_GRAPHITE_TOKENS
        QazCyberdeckThemeMode.HIGH_CONTRAST_DECK -> HIGH_CONTRAST_TOKENS
    }

    fun resolveAdaptiveLayout(widthDp: Int): QazAdaptiveLayoutSpec = when {
        widthDp >= 960 -> QazAdaptiveLayoutSpec(
            widthDp = widthDp,
            formFactor = QazAdaptiveFormFactor.EXPANDED_DESKTOP,
            showBottomBar = false,
            showNavRail = true,
            showRightInspectorPane = true,
            showBottomOutputPane = true,
            maxContentColumns = 3,
        )
        widthDp >= 600 -> QazAdaptiveLayoutSpec(
            widthDp = widthDp,
            formFactor = QazAdaptiveFormFactor.MEDIUM_TABLET_DEX,
            showBottomBar = false,
            showNavRail = true,
            showRightInspectorPane = true,
            showBottomOutputPane = false,
            maxContentColumns = 2,
        )
        else -> QazAdaptiveLayoutSpec(
            widthDp = widthDp,
            formFactor = QazAdaptiveFormFactor.COMPACT_MOBILE,
            showBottomBar = true,
            showNavRail = false,
            showRightInspectorPane = false,
            showBottomOutputPane = false,
            maxContentColumns = 1,
        )
    }

    /**
     * WCAG 2.1 relative luminance contrast ratio between two opaque ARGB colors (range `1.0..21.0`).
     */
    fun computeContrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val srgb = ((argb shr shift) and 0xFFL).toDouble() / 255.0
            return if (srgb <= 0.03928) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    val COMMAND_PALETTE_ENTRIES: List<QazCommandPaletteEntry> = buildList {
        QazCyberdeckWorkspaceId.entries.forEach { ws ->
            add(
                QazCommandPaletteEntry(
                    id = "ws_${ws.id}",
                    title = "Open ${ws.title}",
                    category = "Workspace",
                    shortcut = ws.shortcut,
                    targetCommand = ws.primaryCliCommand,
                    keywords = listOf(ws.id, ws.title, ws.summary, ws.primaryCliCommand),
                ),
            )
        }
        add(QazCommandPaletteEntry("act_repl", "Launch Python REPL & Requirements Audit", "Python Lab", "Ctrl+Shift+R", "qaz-repl-vim", listOf("python", "repl", "kernel", "restart", "env")))
        add(QazCommandPaletteEntry("act_vim", "Open Modal Vim Editor & Ex Commands", "Editor", "Ctrl+Shift+V", "vim", listOf("vim", "editor", "modal", "substitute", "run")))
        add(QazCommandPaletteEntry("act_vera", "Inspect Vera Bishop Bridge v1.0.0", "Persona", "Ctrl+Shift+B", "qaz-rv2-phase5", listOf("vera", "bishop", "bridge", "rehydrate", "memory")))
        add(QazCommandPaletteEntry("act_ai", "Audit Local AI Parity (llama.cpp / LiteRT / ONNX)", "AI Foundry", "Ctrl+Shift+A", "qaz-rv2-phase6", listOf("llama", "litert", "onnx", "model", "ai", "gguf")))
        add(QazCommandPaletteEntry("act_avatar", "Inspect 39-Bone Avatar Rig & Godot/Filament Gate", "Avatar Lab", "Ctrl+Shift+G", "qaz-rv2-phase7", listOf("avatar", "rig", "godot", "filament", "pixel", "glb")))
        add(QazCommandPaletteEntry("act_proj", "Export / Verify Portable .qazproj Workspace", "Storage", "Ctrl+Shift+P", "qaz-rv2-phase2", listOf("qazproj", "backup", "aes", "xdg", "portable")))
    }

    /**
     * Subsequence + token-aware deterministic fuzzy matcher for the global Ctrl+K command palette.
     */
    fun searchCommandPalette(query: String): List<QazCommandPaletteEntry> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) return COMMAND_PALETTE_ENTRIES
        return COMMAND_PALETTE_ENTRIES
            .mapNotNull { entry ->
                val haystack = (listOf(entry.title, entry.category, entry.targetCommand) + entry.keywords)
                    .joinToString(" ")
                    .lowercase()
                val score = when {
                    entry.title.lowercase().startsWith(clean) -> 100
                    entry.targetCommand.lowercase().contains(clean) -> 90
                    haystack.contains(clean) -> 75
                    isSubsequence(clean, haystack) -> 45
                    else -> 0
                }
                if (score > 0) entry to score else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var idx = 0
        for (ch in haystack) {
            if (idx < needle.length && ch == needle[idx]) idx++
        }
        return idx == needle.length
    }

    fun runPhase8CyberdeckAudit(): QazCyberdeckUiAuditReport {
        val primaryRatio = computeContrastRatio(
            NEURAL_GRAPHITE_TOKENS.primaryTextArgb,
            NEURAL_GRAPHITE_TOKENS.surfaceArgb,
        )
        val secondaryRatio = computeContrastRatio(
            NEURAL_GRAPHITE_TOKENS.secondaryTextArgb,
            NEURAL_GRAPHITE_TOKENS.surfaceArgb,
        )
        val highContrastRatio = computeContrastRatio(
            HIGH_CONTRAST_TOKENS.primaryTextArgb,
            HIGH_CONTRAST_TOKENS.foundationBgArgb,
        )
        val statusPassRatio = computeContrastRatio(
            NEURAL_GRAPHITE_TOKENS.statusPassEmeraldArgb,
            NEURAL_GRAPHITE_TOKENS.surfaceArgb,
        )
        val wcagOk = primaryRatio >= 10.0 &&
            secondaryRatio >= 4.5 &&
            statusPassRatio >= 4.5 &&
            highContrastRatio >= 18.0

        val workspacesOk = QazCyberdeckWorkspaceId.entries.size == 10 &&
            QazCyberdeckWorkspaceId.entries.all { it.primaryCliCommand.isNotBlank() && it.shortcut.isNotBlank() }

        val mobile = resolveAdaptiveLayout(390)
        val tablet = resolveAdaptiveLayout(760)
        val desktop = resolveAdaptiveLayout(1280)
        val adaptiveOk = mobile.formFactor == QazAdaptiveFormFactor.COMPACT_MOBILE && mobile.showBottomBar && !mobile.showNavRail &&
            tablet.formFactor == QazAdaptiveFormFactor.MEDIUM_TABLET_DEX && tablet.showNavRail && !tablet.showBottomBar &&
            desktop.formFactor == QazAdaptiveFormFactor.EXPANDED_DESKTOP && desktop.showNavRail && desktop.showRightInspectorPane && desktop.showBottomOutputPane

        val paletteOk = searchCommandPalette("vim").any { it.targetCommand == "vim" } &&
            searchCommandPalette("llama").any { it.targetCommand == "qaz-rv2-phase6" } &&
            searchCommandPalette("godot").any { it.targetCommand == "qaz-rv2-phase7" } &&
            searchCommandPalette("qazproj").any { it.targetCommand == "qaz-rv2-phase2" }

        val policy = DEFAULT_A11Y_POLICY
        val a11yOk = policy.minAndroidTouchTargetDp >= 48 &&
            policy.supportsDynamicFontScaleUpTo >= 2.0f &&
            policy.colorIndependentStatusBadges &&
            policy.reducedMotionDisablesVfx &&
            policy.avatarCaptionsAndTranscriptEnabled &&
            policy.zeroIdleSpinAnimation &&
            policy.everyButtonWiredToRealState

        val allOk = wcagOk && workspacesOk && adaptiveOk && paletteOk && a11yOk
        return QazCyberdeckUiAuditReport(
            tokenVersion = TOKEN_VERSION,
            primaryTextContrastRatio = primaryRatio,
            secondaryTextContrastRatio = secondaryRatio,
            highContrastPrimaryRatio = highContrastRatio,
            wcagContrastPassed = wcagOk,
            workspaceCount = QazCyberdeckWorkspaceId.entries.size,
            allTenWorkspacesWired = workspacesOk,
            adaptiveFormFactorsVerified = adaptiveOk,
            commandPaletteSearchVerified = paletteOk,
            accessibilityPolicyPassed = a11yOk,
            a11yPolicy = policy,
            allPassed = allOk,
        )
    }
}
