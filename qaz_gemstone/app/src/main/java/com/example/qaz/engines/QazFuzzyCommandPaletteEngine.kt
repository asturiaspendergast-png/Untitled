package com.example.qaz.engines

import com.example.qaz.terminal.QazCommandRegistry
import java.util.Locale

enum class QazPaletteDomain(val label: String) {
    APP("Workspace App"),
    COMMAND("Terminal CLI"),
    PYTHON_MODULE("QAZ Python"),
    QPHASE("Qphase Roadmap"),
    SHORTCUT("Keyboard Shortcut"),
}

data class QazFuzzyPaletteResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val domain: QazPaletteDomain,
    val launchHint: String,
    val score: Int,
)

data class QazKeyboardShortcutSpec(
    val chord: String,
    val action: String,
    val scope: String,
)

/**
 * Qphase 39: Keyboard-First Navigation, Global Fuzzy Command Palette & Shortcut Sheet.
 *
 * Provides deterministic subsequence/prefix/token fuzzy search (`Ctrl+K`) across
 * workspace apps, registered terminal commands, bundled QAZ Python modules, and
 * Qphase 01–50 milestones, paired with a hardware-keyboard shortcut sheet.
 */
object QazFuzzyCommandPaletteEngine {

    val shortcutSheet: List<QazKeyboardShortcutSpec> = listOf(
        QazKeyboardShortcutSpec("Ctrl+K", "Open Global Fuzzy Command Palette", "Global"),
        QazKeyboardShortcutSpec("Ctrl+Alt+1..4", "Switch Virtual Desktop Space 1–4", "Desktop Mode"),
        QazKeyboardShortcutSpec("Alt+Tab", "Cycle Freeform Window Z-Order Deck", "Desktop Mode"),
        QazKeyboardShortcutSpec("Ctrl+L", "Clear Active Terminal Scrollback", "Terminal"),
        QazKeyboardShortcutSpec("Ctrl+Shift+D", "Open DualFiles Side-by-Side Diff", "DualFiles"),
        QazKeyboardShortcutSpec("Ctrl+Shift+P", "Inspect Qphase 00–50 Status", "Global"),
        QazKeyboardShortcutSpec("Esc", "Dismiss Active Overlay / Return", "Global"),
    )

    private val coreApps: List<Pair<String, String>> = listOf(
        "Terminal" to "Rootless QAZ Shell & Multi-Pane Workbench",
        "DualFiles" to "Dual-Pane L1–L4 & SAF File Manager + Diff",
        "Vim Editor" to "Modal Code Editor with Symbol Outline & Lint",
        "Python IDE" to "Tier 4 Sandboxed Python & Interactive Notebooks",
        "QAZ Companion" to "Offline GGUF AI Foundry, RAG & Dual-Persona Lab",
        "Bubble Ocarina" to "Touch-Only Multi-Track Loop & Scale Studio",
        "Hidden GEMS" to "Isolated QAZ Shuttle Arcade & Ship Hangar",
        "SkullGems" to "10-Band Parametric EQ & Offline Media Player",
        "QAZ Messenger" to "AES-256-GCM Encrypted Local Notes Vault",
        "Settings" to "Nebula Glass, 4K Atlas, Security & Diagnostics",
    )

    fun search(query: String, limit: Int = 18): List<QazFuzzyPaletteResult> {
        val q = query.trim().lowercase(Locale.US)
        val candidates = buildAllCandidates()
        if (q.isEmpty()) {
            return candidates.take(limit)
        }
        val scored = candidates.mapNotNull { item ->
            val s = fuzzyScore(q, item.title, item.subtitle, item.launchHint)
            if (s > 0) item.copy(score = s) else null
        }.sortedWith(compareByDescending<QazFuzzyPaletteResult> { it.score }.thenBy { it.title })
            .take(limit)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "fuzzy_palette_search",
            summary = "Ctrl+K search '$q' -> ${scored.size} matches",
            outcome = "OK",
        )
        return scored
    }

    private fun buildAllCandidates(): List<QazFuzzyPaletteResult> = buildList {
        coreApps.forEach { (name, desc) ->
            add(
                QazFuzzyPaletteResult(
                    id = "app:${name.lowercase(Locale.US).replace(' ', '_')}",
                    title = name,
                    subtitle = desc,
                    domain = QazPaletteDomain.APP,
                    launchHint = "host-open ${name.lowercase(Locale.US).replace(' ', '_')}",
                    score = 100,
                )
            )
        }
        QazCommandRegistry.specs.forEach { spec ->
            add(
                QazFuzzyPaletteResult(
                    id = "cmd:${spec.name}",
                    title = spec.name,
                    subtitle = spec.summary,
                    domain = QazPaletteDomain.COMMAND,
                    launchHint = spec.usage,
                    score = 90,
                )
            )
        }
        QazPythonModuleCatalog.QAZ_MODULE_NAMES.sorted().forEach { mod ->
            add(
                QazFuzzyPaletteResult(
                    id = "py:$mod",
                    title = mod,
                    subtitle = "Bundled QAZ methodology Python module",
                    domain = QazPaletteDomain.PYTHON_MODULE,
                    launchHint = "qaz-py inspect $mod",
                    score = 80,
                )
            )
        }
        QazPhaseMasterplanCatalog.QPHASE_01_TO_50.forEach { phase ->
            add(
                QazFuzzyPaletteResult(
                    id = "phase:${phase.number}",
                    title = "${phase.code} — ${phase.title}",
                    subtitle = "${phase.era} · ${phase.summary}",
                    domain = QazPaletteDomain.QPHASE,
                    launchHint = "qaz-phase ${phase.number}",
                    score = 70,
                )
            )
        }
    }

    fun fuzzyScore(queryLower: String, title: String, subtitle: String, hint: String): Int {
        val t = title.lowercase(Locale.US)
        val s = subtitle.lowercase(Locale.US)
        val h = hint.lowercase(Locale.US)
        if (t == queryLower) return 1000
        if (t.startsWith(queryLower)) return 850 - (t.length - queryLower.length).coerceAtMost(100)
        if (t.contains(queryLower)) return 680
        if (s.contains(queryLower)) return 460
        if (h.contains(queryLower)) return 400
        // Ordered subsequence match across title
        var qi = 0
        var consecutive = 0
        var bonus = 0
        for (ch in t) {
            if (qi < queryLower.length && ch == queryLower[qi]) {
                qi++
                consecutive++
                bonus += consecutive * 12
            } else {
                consecutive = 0
            }
        }
        return if (qi == queryLower.length) 220 + bonus else 0
    }

    fun formatCliReport(query: String, results: List<QazFuzzyPaletteResult>): String = buildString {
        appendLine("=== QAZ GLOBAL FUZZY COMMAND PALETTE (Ctrl+K · Qphase 39) ===")
        appendLine("Query   : ${query.ifBlank { "<all>" }} · Matches=${results.size}")
        results.take(10).forEach { r ->
            appendLine("  • [${r.domain.label}] ${r.title} -> ${r.launchHint}")
        }
        append("Usage: qaz-cmd [<query>|shortcuts]")
    }

    fun formatShortcutSheet(): String = buildString {
        appendLine("=== QAZ HARDWARE KEYBOARD SHORTCUT SHEET (Qphase 39) ===")
        shortcutSheet.forEach { s ->
            appendLine("  • ${s.chord.padEnd(14)} | ${s.scope.padEnd(12)} | ${s.action}")
        }
    }
}
