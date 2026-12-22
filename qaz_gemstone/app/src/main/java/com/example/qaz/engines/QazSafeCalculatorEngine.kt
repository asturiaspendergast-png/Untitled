package com.example.qaz.engines

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Safe Allow-List Expression Calculator & Unified QAZ Store Catalog — ported from
 * `QAZ app restructured/qaz_app/{terminal.py, store.py}` in `asturiaspendergast-png/QAZ-GEMSTONE`.
 *
 * Uses a recursive-descent parser with an explicit allow-list of operators, constants, and
 * math functions (zero `eval()`, strict length cap, exponent guard, finite-number validation).
 */
data class QazCalcResult(
    val ok: Boolean,
    val expression: String,
    val value: Double? = null,
    val formatted: String = "",
    val error: String? = null,
)

object QazSafeCalculatorEngine {

    const val MAX_EXPRESSION_LENGTH = 200
    const val MAX_EXPONENT = 1000.0

    val CONSTANTS: Map<String, Double> = mapOf(
        "pi" to PI,
        "e" to kotlin.math.E,
        "tau" to (2.0 * PI),
    )

    val SUPPORTED_FUNCTIONS: Set<String> = setOf(
        "sqrt", "abs", "round", "floor", "ceil",
        "sin", "cos", "tan", "log", "ln", "log10",
        "exp", "min", "max",
    )

    fun evaluate(expression: String): QazCalcResult {
        val text = expression.trim()
        if (text.isEmpty()) {
            return QazCalcResult(false, expression, error = "usage: calc <expression>")
        }
        if (text.length > MAX_EXPRESSION_LENGTH) {
            return QazCalcResult(false, text, error = "expression is too long ($MAX_EXPRESSION_LENGTH characters max)")
        }
        return try {
            val tokens = tokenize(text)
            val parser = Parser(tokens)
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) {
                throw IllegalArgumentException("unexpected token '${parser.peek().raw}'")
            }
            if (!value.isFinite()) {
                throw IllegalArgumentException("the result is not a finite number")
            }
            QazCalcResult(ok = true, expression = text, value = value, formatted = formatNumber(value))
        } catch (e: Exception) {
            QazCalcResult(ok = false, expression = text, error = e.message ?: "cannot parse expression")
        }
    }

    fun formatNumber(value: Double): String {
        val rounded = round(value * 1e10) / 1e10
        if (rounded == floor(rounded) && abs(rounded) < 1e15) {
            return rounded.toLong().toString()
        }
        val formatted = String.format(Locale.US, "%.10g", rounded)
        return if ('.' in formatted && 'e' !in formatted && 'E' !in formatted) {
            formatted.trimEnd('0').trimEnd('.')
        } else {
            formatted
        }
    }

    private enum class TokKind { NUMBER, IDENT, PLUS, MINUS, STAR, SLASH, FLOOR_DIV, PERCENT, POW, LPAREN, RPAREN, COMMA }
    private data class Tok(val kind: TokKind, val raw: String)

    private fun tokenize(input: String): List<Tok> {
        val out = mutableListOf<Tok>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || (ch == '.' && i + 1 < input.length && input[i + 1].isDigit()) -> {
                    val start = i
                    var seenDot = ch == '.'
                    i++
                    while (i < input.length && (input[i].isDigit() || (!seenDot && input[i] == '.'))) {
                        if (input[i] == '.') seenDot = true
                        i++
                    }
                    if (i < input.length && (input[i] == 'e' || input[i] == 'E')) {
                        val expStart = i
                        i++
                        if (i < input.length && (input[i] == '+' || input[i] == '-')) i++
                        val digStart = i
                        while (i < input.length && input[i].isDigit()) i++
                        if (i == digStart) {
                            throw IllegalArgumentException("malformed exponent at position $expStart")
                        }
                    }
                    out += Tok(TokKind.NUMBER, input.substring(start, i))
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i
                    i++
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                    out += Tok(TokKind.IDENT, input.substring(start, i))
                }
                ch == '+' -> { out += Tok(TokKind.PLUS, "+"); i++ }
                ch == '-' -> { out += Tok(TokKind.MINUS, "-"); i++ }
                ch == '*' && i + 1 < input.length && input[i + 1] == '*' -> { out += Tok(TokKind.POW, "**"); i += 2 }
                ch == '*' -> { out += Tok(TokKind.STAR, "*"); i++ }
                ch == '/' && i + 1 < input.length && input[i + 1] == '/' -> { out += Tok(TokKind.FLOOR_DIV, "//"); i += 2 }
                ch == '/' -> { out += Tok(TokKind.SLASH, "/"); i++ }
                ch == '%' -> { out += Tok(TokKind.PERCENT, "%"); i++ }
                ch == '^' -> { out += Tok(TokKind.POW, "^"); i++ }
                ch == '(' -> { out += Tok(TokKind.LPAREN, "("); i++ }
                ch == ')' -> { out += Tok(TokKind.RPAREN, ")"); i++ }
                ch == ',' -> { out += Tok(TokKind.COMMA, ","); i++ }
                else -> throw IllegalArgumentException("character '$ch' is not allowed")
            }
        }
        return out
    }

    private class Parser(private val tokens: List<Tok>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        fun peek(): Tok = tokens[pos]
        private fun consume(): Tok = tokens[pos++]

        fun parseExpression(): Double = parseAdditive()

        private fun parseAdditive(): Double {
            var left = parseMultiplicative()
            while (!isAtEnd() && (peek().kind == TokKind.PLUS || peek().kind == TokKind.MINUS)) {
                val op = consume().kind
                val right = parseMultiplicative()
                left = if (op == TokKind.PLUS) left + right else left - right
            }
            return left
        }

        private fun parseMultiplicative(): Double {
            var left = parseUnary()
            while (!isAtEnd() && peek().kind in setOf(TokKind.STAR, TokKind.SLASH, TokKind.FLOOR_DIV, TokKind.PERCENT)) {
                val op = consume().kind
                val right = parseUnary()
                left = when (op) {
                    TokKind.STAR -> left * right
                    TokKind.SLASH -> {
                        if (right == 0.0) throw IllegalArgumentException("division by zero")
                        left / right
                    }
                    TokKind.FLOOR_DIV -> {
                        if (right == 0.0) throw IllegalArgumentException("division by zero")
                        floor(left / right)
                    }
                    TokKind.PERCENT -> {
                        if (right == 0.0) throw IllegalArgumentException("modulo by zero")
                        left % right
                    }
                    else -> left
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            if (!isAtEnd() && peek().kind == TokKind.PLUS) {
                consume()
                return parseUnary()
            }
            if (!isAtEnd() && peek().kind == TokKind.MINUS) {
                consume()
                return -parseUnary()
            }
            return parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePrimary()
            if (!isAtEnd() && peek().kind == TokKind.POW) {
                consume()
                val exponent = parseUnary()
                if (abs(exponent) > MAX_EXPONENT) {
                    throw IllegalArgumentException("exponent is too large")
                }
                return base.pow(exponent)
            }
            return base
        }

        private fun parsePrimary(): Double {
            if (isAtEnd()) throw IllegalArgumentException("unexpected end of expression")
            val tok = consume()
            return when (tok.kind) {
                TokKind.NUMBER -> tok.raw.toDoubleOrNull()
                    ?: throw IllegalArgumentException("invalid number '${tok.raw}'")
                TokKind.LPAREN -> {
                    val inner = parseExpression()
                    if (isAtEnd() || peek().kind != TokKind.RPAREN) {
                        throw IllegalArgumentException("missing closing ')'")
                    }
                    consume()
                    inner
                }
                TokKind.IDENT -> {
                    val key = tok.raw.lowercase(Locale.US)
                    if (!isAtEnd() && peek().kind == TokKind.LPAREN) {
                        consume() // '('
                        val args = mutableListOf<Double>()
                        if (!isAtEnd() && peek().kind != TokKind.RPAREN) {
                            args += parseExpression()
                            while (!isAtEnd() && peek().kind == TokKind.COMMA) {
                                consume()
                                args += parseExpression()
                            }
                        }
                        if (isAtEnd() || peek().kind != TokKind.RPAREN) {
                            throw IllegalArgumentException("missing ')' after function arguments")
                        }
                        consume()
                        if (args.size > 4) throw IllegalArgumentException("too many arguments")
                        applyFunction(key, args)
                    } else {
                        CONSTANTS[key] ?: throw IllegalArgumentException("unknown name: ${tok.raw}")
                    }
                }
                else -> throw IllegalArgumentException("unexpected token '${tok.raw}'")
            }
        }

        private fun applyFunction(name: String, args: List<Double>): Double {
            if (name !in SUPPORTED_FUNCTIONS) {
                throw IllegalArgumentException("function '$name' is not allowed")
            }
            fun req1(): Double {
                if (args.size != 1) throw IllegalArgumentException("$name expects 1 argument")
                return args[0]
            }
            return when (name) {
                "sqrt" -> {
                    val x = req1()
                    if (x < 0.0) throw IllegalArgumentException("sqrt needs a non-negative number")
                    sqrt(x)
                }
                "abs" -> abs(req1())
                "round" -> round(req1())
                "floor" -> floor(req1())
                "ceil" -> ceil(req1())
                "sin" -> sin(req1())
                "cos" -> cos(req1())
                "tan" -> tan(req1())
                "log", "ln" -> {
                    val x = req1()
                    if (x <= 0.0) throw IllegalArgumentException("$name needs a positive number")
                    ln(x)
                }
                "log10" -> {
                    val x = req1()
                    if (x <= 0.0) throw IllegalArgumentException("log10 needs a positive number")
                    log10(x)
                }
                "exp" -> exp(req1())
                "min" -> {
                    if (args.isEmpty()) throw IllegalArgumentException("min needs at least 1 argument")
                    args.min()
                }
                "max" -> {
                    if (args.isEmpty()) throw IllegalArgumentException("max needs at least 1 argument")
                    args.max()
                }
                else -> throw IllegalArgumentException("function '$name' is not allowed")
            }
        }
    }
}

/**
 * Unified QAZ Store Catalog — mirrors `QAZ app restructured/qaz_app/store.py` so both mobile and
 * Linux desktop layouts share one single app registry and section parity rule.
 */
data class QazStoreSection(
    val id: String,
    val title: String,
    val note: String,
)

data class QazStoreAppEntry(
    val id: String,
    val name: String,
    val sectionId: String,
    val tagline: String,
    val terminalCommand: String,
    val badge: String,
    val routeName: String = "DESKTOP",
    val sandboxTierLabel: String = "SANDBOX L3",
    val installSizeLabel: String = "1.4 MB",
    val defaultActivated: Boolean = true,
)

data class QazRoadmapPhase(
    val code: String,
    val title: String,
    val track: String,
    val status: String,
    val progressPercent: Int,
    val highlights: List<String>,
)

object QazMasterRoadmapCatalog {
    const val PLAN_TITLE = "QAZ GEMSTONE · Remaster v2.0 Master Roadmap Phase Plan"
    const val PLAN_SOURCE = "Synced with Remaster Spec v2.0 (RV2.00–RV2.11) & Qphase 00–50"

    val PHASES: List<QazRoadmapPhase> = listOf(
        QazRoadmapPhase(
            code = "RV2.00 · PHASE 0",
            title = "Baseline, Inventory & Release Truth",
            track = "Remaster P0",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Canonical vc28 / 28.0 truth reconciled with zero signing or schema regression",
                "Linux L4 Python storage fixed off XDG_CACHE_HOME; honest per-OS maturity matrix locked",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.01 · PHASE 1",
            title = "Shared KMP Contracts & Desktop Vertical Slice",
            track = "Remaster P0",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Real KMP :shared-contracts module consumed by Android :app & JVM :desktop-app",
                "Runnable Windows 11 & Linux Desktop Cyberdeck slice with --headless-check verification",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.02 · PHASE 2",
            title = "Persistence & Portable .qazproj Workspace",
            track = "Remaster P0",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Portable .qazproj v1 ZIP/folder codec with relative-POSIX & secret-leak fail-closed guards",
                "Windows Known Folders, Linux XDG, Android Room v2 adapter & AES-256-GCM staging backup/rollback",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.03 · PHASE 3",
            title = "Multi-Platform Terminal PTY & Programmer Keyboard",
            track = "Remaster P0",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Android libqazpty.so, live Linux POSIX PTY & Windows 11 ConPTY CMake OS split",
                "Native Android QazProImeService (BIND_INPUT_METHOD) + Gboard switcher, postures & 5-layer programmer deck",
            ),
        ),
        QazRoadmapPhase(
            code = "UM-2026-12-16 · P0–P12",
            title = "Update Masterplan: QAZ Pro IME & Avatar Visual Studio",
            track = "Masterplan 3000",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "P3 VT protocol engine (OSC 133/7/8/52, DEC ?2004/?1004, mouse 1000/1002/1003/1006, Kitty CSI u & modifyOtherKeys + qaz-term-caps)",
                "P4–P6 QAZ Pro Keyboard Studio (layout postures, coverage validator, Android 16 switcher/WritingTools & qaz-ime-check) + 168-eye anime avatar studio",
                "QAZ Store Startup Health & Version Matrix audit panel (P7/P8 hardening posture & ERR-08 Store 1.01 vs Gemstone isolation)",
                "P9 Provenance & 4 Pilots + Android API 36/64 KiB boundary, P10 Waves C/D (F1101–F2400) across Academy, Math, Rootless Sword RPG, Personas & Debian 13.8 GNOME gate, P11 Evidence Gate & P12 Release Readiness",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.04 · PHASE 4",
            title = "CPython 3.12 Baseline & Scientific Package Matrix",
            track = "Remaster P0",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Strict fail-closed router separating CPython 3.12 from QAZ Safe Script Subset (zero silent fallback)",
                "Live desktop CPython & pyproject/lockfile probe + truthful 11-package OS/ABI doctor (Android LiteRT & Win11 WSL2)",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.05 · PHASE 5",
            title = "Vera Bishop Rehydrator & Versioned Python/Kotlin Bridge",
            track = "Remaster P0/P1",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Manifest-driven scripts/rehydrate_vera_bishop.py + stdlib persona/vera_bishop JSON bridge v1.0.0 & unittest suite",
                "Strict LLM provenance separation (blocks auto-promotion) & isolated QAZ vs Vera Bishop memory scopes",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.06 · PHASE 6",
            title = "Local AI Backend Parity & Python REPL / Vim Requirements",
            track = "Remaster P1",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "OS/ABI parity matrix (Android ARM64, Win11/Linux x64 + separate ARM64 lanes), LiteRT/ONNX contracts, pinned SHA guard & zero-key cloud policy",
                "12-point cross-platform Python REPL (%status/%restart/env-binding) & modal Vim (:set nu/nonu, :%s, :run -> REPL) requirements verified",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.07 · PHASE 7",
            title = "39-Bone Avatar Rig Contract & Godot/Filament Bake-Off Gate",
            track = "Remaster P1",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Versioned AvatarRigContract v1.0.0 (39 bones, Z-up/Y-up conversion, 7 facial channels, 17 FACS AUs, 10 visemes & binary GLB header validator)",
                "Live Pixel Companion fallback across Android/Win11/Linux + honest Godot 4.x vs Filament bake-off gate awaiting external .glb/Godot recovery",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.08 · PHASE 8",
            title = "UI/UX Remaster — QAZ Neural Cyberdeck Design System",
            track = "Remaster P1",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Shared Neural Graphite & High-Contrast WCAG 2.1 tokens, 10 core workspaces & adaptive Mobile/DeX/Desktop pane contracts",
                "Global Ctrl+K fuzzy command palette, 48dp touch targets, dynamic font-scale reflow & spoken avatar captions verified",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.09 · PHASE 9",
            title = "Developer Workbench Expansion (LSP/DAP, Git, .ipynb, WASM)",
            track = "Remaster P2",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Independently permissioned & optional LSP 3.17/DAP adapters, Git porcelain UI, 4 .qazproj templates & nbformat 4.5 .ipynb round-trip",
                "Known-host-pinned SSH/SFTP, optional WSL2/Docker connectors & zero-DCL .qazplugin + fuel-bounded WASM PoC verified",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.10 · PHASE 10",
            title = "QAZ Link Phone-to-Desktop QR Pairing & E2E Encrypted Sync",
            track = "Remaster P2",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "LAN-only QR pairing, constant-time HMAC-SHA256 mutual auth, revocable capability scopes, expiry/replay guards & audit log",
                "AES-256-GCM + AAD E2E workspace sync with secret/model exclusion, conflict detection & authoritative offline mode verified",
            ),
        ),
        QazRoadmapPhase(
            code = "RV2.11 · PHASE 11",
            title = "Release Hardening, CycloneDX SBOM & Honest Hardware Sign-Off Gate",
            track = "Remaster P0-Rel",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Deterministic CycloneDX 1.5 SBOM SHA-256, live Android manifest privacy/Play audit, monotonic upgrade/rollback & WCAG A11y sign-off verified",
                "Strict honest RELEASE VERIFIED gate & user-facing 6-lane compatibility/known-issues matrix (physical Galaxy A53 5G & signed MSI/DEB gated honestly)",
            ),
        ),
        QazRoadmapPhase(
            code = "Q00–Q50 · CORE APPS",
            title = "QAZ Store, Rootless Sword RPG, Academy & Gamepad",
            track = "Android Core",
            status = "COMPLETE",
            progressPercent = 100,
            highlights = listOf(
                "Standalone QAZ Store, Rootless Sword Tier 4 Shell Sandbox RPG, Academy & 33-Subject Math",
                "360° analog touchscreen gamepad + 15%-after-20% Mascot Bounce Booster Arena",
            ),
        ),
    )
}

object QazStoreActivationStore {
    private const val PREFS_NAME = "qaz_store_sandbox_apps"
    private const val KEY_ACTIVATED_IDS = "activated_app_ids"

    fun defaultActivatedIds(): Set<String> =
        QazStoreCatalogEngine.APPS.filter { it.defaultActivated }.map { it.id }.toSet()

    fun loadActivatedIds(context: android.content.Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACTIVATED_IDS, null) ?: return defaultActivatedIds()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun saveActivatedIds(context: android.content.Context, ids: Set<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ACTIVATED_IDS, ids.sorted().joinToString(",")).apply()
    }
}

object QazStoreCatalogEngine {

    val SECTIONS: List<QazStoreSection> = listOf(
        QazStoreSection("games", "Games", "Interactive QAZ worlds running inside isolated sandboxes."),
        QazStoreSection("learn", "Learn", "Academy lessons and the 33-subject math generator."),
        QazStoreSection("build", "Build", "The QAZ terminal and rootless POSIX workflow."),
        QazStoreSection("companion", "Companion", "Two personas, two separate memory scopes."),
        QazStoreSection("tools", "Tools", "Quick utilities and safe expression parser."),
    )

    val APPS: List<QazStoreAppEntry> = listOf(
        QazStoreAppEntry(
            id = "rpg",
            name = "Rootless Sword",
            sectionId = "games",
            tagline = "A QAZ dark-fantasy RPG: bind five roots, cut the Rootless Crown inside a Tier 4 shell sandbox.",
            terminalCommand = "rpg",
            badge = "RPG",
            routeName = "QAZ_ROOTLESS_SWORD",
            sandboxTierLabel = "SANDBOX L4 · SHELL",
            installSizeLabel = "2.8 MB",
            defaultActivated = false,
        ),
        QazStoreAppEntry(
            id = "academy",
            name = "QAZ Academy",
            sectionId = "learn",
            tagline = "The full academy catalog with interactive lessons, read in place.",
            terminalCommand = "qaz-academy",
            badge = "LEARN",
            routeName = "QAZ_ACADEMY",
            sandboxTierLabel = "SANDBOX L3 · EDU",
            installSizeLabel = "1.9 MB",
            defaultActivated = true,
        ),
        QazStoreAppEntry(
            id = "math",
            name = "Math Generator",
            sectionId = "learn",
            tagline = "33 workbook subjects with verified solvers & unit analysis.",
            terminalCommand = "qaz-math",
            badge = "MATH",
            routeName = "QAZ_MATH_ENGINE",
            sandboxTierLabel = "SANDBOX L3 · EDU",
            installSizeLabel = "1.6 MB",
            defaultActivated = true,
        ),
        QazStoreAppEntry(
            id = "terminal",
            name = "QAZ Terminal",
            sectionId = "build",
            tagline = "One prompt for the store, Linux coreutils, and both personas.",
            terminalCommand = "help",
            badge = "SHELL",
            routeName = "TERMINAL",
            sandboxTierLabel = "SANDBOX L2 · PTY",
            installSizeLabel = "1.2 MB",
            defaultActivated = true,
        ),
        QazStoreAppEntry(
            id = "qaz-ai",
            name = "QAZ Persona",
            sectionId = "companion",
            tagline = "Teaching persona with Socratic ladder & isolated scope.",
            terminalCommand = "qaz-persona",
            badge = "AI",
            routeName = "QAZ_PERSONA_STUDIO",
            sandboxTierLabel = "SANDBOX L1 · SCOPE",
            installSizeLabel = "1.4 MB",
            defaultActivated = true,
        ),
        QazStoreAppEntry(
            id = "vera-ai",
            name = "Vera Bishop Core",
            sectionId = "companion",
            tagline = "Archivist persona with 7 Laws, Möbius L3 & VeraCodex Wards.",
            terminalCommand = "qaz-vera",
            badge = "AI",
            routeName = "VERA_BISHOP_CORE",
            sandboxTierLabel = "SANDBOX L1 · CODEX",
            installSizeLabel = "1.7 MB",
            defaultActivated = true,
        ),
        QazStoreAppEntry(
            id = "calculator",
            name = "QAZ Calculator",
            sectionId = "tools",
            tagline = "Safe allow-list arithmetic, powers, roots & math functions.",
            terminalCommand = "calc",
            badge = "UTIL",
            routeName = "QAZ_ROOTLESS_SWORD",
            sandboxTierLabel = "SANDBOX L4 · SAFE",
            installSizeLabel = "0.6 MB",
            defaultActivated = false,
        ),
        QazStoreAppEntry(
            id = "qaz-pro-keyboard",
            name = "QAZ Pro Keyboard",
            sectionId = "build",
            tagline = "Native offline hacker QWERTY IME with Gboard switcher, 5 themes, M1–M4 macros & chord bridge.",
            terminalCommand = "qaz-keyboard",
            badge = "IME",
            routeName = "QAZ_PRO_KEYBOARD",
            sandboxTierLabel = "SANDBOX L1 · IME",
            installSizeLabel = "0.9 MB",
            defaultActivated = true,
        ),
    )

    fun appsForLayout(mode: String): List<QazStoreAppEntry> {
        val clean = mode.trim().lowercase(Locale.US)
        require(clean in setOf("auto", "mobile", "desktop")) { "unknown layout mode '$mode'" }
        return APPS
    }

    fun formatCliCatalog(sectionFilter: String? = null): String {
        val filter = sectionFilter?.trim()?.lowercase(Locale.US).orEmpty()
        val chosenSections = if (filter.isEmpty()) SECTIONS else SECTIONS.filter { it.id == filter }
        if (chosenSections.isEmpty()) {
            return "\nerror: unknown store section '$sectionFilter'. Try: ${SECTIONS.joinToString(", ") { it.id }}\n"
        }
        return buildString {
            appendLine("\n=== QAZ STORE v${QazVersionRegistry.storeVersion()} (Unified Mobile + Desktop Registry) ===")
            chosenSections.forEach { sec ->
                appendLine("[${sec.title.uppercase(Locale.US)}] ${sec.note}")
                APPS.filter { it.sectionId == sec.id }.forEach { app ->
                    appendLine("  • ${app.id.padEnd(16)} ${app.name.padEnd(18)} [${app.badge}] — ${app.tagline} (`${app.terminalCommand}`)")
                }
            }
            appendLine("Parity    : Mobile & Desktop layouts share identical ${APPS.size}-app registry.")
            append("Launch    : `store open`, `host-open <id>`, or run the app CLI command directly.\n")
        }
    }
}

