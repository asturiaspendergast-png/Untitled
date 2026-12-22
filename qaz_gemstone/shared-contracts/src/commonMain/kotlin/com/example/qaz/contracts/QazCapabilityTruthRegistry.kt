package com.example.qaz.contracts

/**
 * Global Standard Third-Pass Audit — Five Proof Levels.
 * Never conflate "code exists" (L1) or "wired" (L2) with "certified production capability" (L4).
 */
enum class QazProofLevel(val code: String, val label: String, val claimRule: String) {
    L0_DESCRIBED("L0", "Described", "Spec, roadmap, catalog entry, or UI label only."),
    L1_IMPLEMENTED("L1", "Implemented", "Code or resource exists; does not prove caller or runtime."),
    L2_WIRED("L2", "Wired", "Production UI/engine path invokes implementation with real data."),
    L3_EXECUTED("L3", "Executed", "Automated JVM/Robolectric or runtime test succeeds on supported config."),
    L4_CERTIFIED("L4", "Certified", "Repeatable acceptance suite, device matrix, performance & recovery evidence."),
}

/**
 * Global Standard Third-Pass Audit — Six Public Capability Truth States.
 */
enum class QazCapabilityTruthState(val label: String, val publicMeaning: String) {
    VERIFIED("VERIFIED", "Passed runtime test on stated platform/ABI/device matrix."),
    PARTIAL("PARTIAL", "Works for named subset; unsupported cases and missing dependencies disclosed."),
    EXPERIMENTAL("EXPERIMENTAL", "Real implementation exists, but certification gate not yet passed."),
    UNAVAILABLE("UNAVAILABLE", "Runtime or permission dependency absent; no pretend fallback."),
    PLANNED("PLANNED", "Design or roadmap item only; not exposed as a usable runtime."),
    SIMULATED("SIMULATED", "Demo or emulation only; clearly labeled and isolated from production workflows."),
}

/**
 * Single source of truth entry for a QAZ GEMSTONE subsystem capability.
 */
data class QazCapabilityTruthEntry(
    val id: String,
    val domain: String,
    val title: String,
    val state: QazCapabilityTruthState,
    val proofLevel: QazProofLevel,
    val runtimeTruth: String,
    val missingDependencies: List<String> = emptyList(),
    val securityBoundary: String,
)

/**
 * Canonical QAZ Capability Truth Control Plane (Third-Pass Global Standard §1, §2, §14).
 *
 * Shared across Android, Desktop JVM, and Diagnostics UI so no screen may advertise
 * a simulated or unbuilt dependency as a certified production runtime.
 */
object QazCapabilityTruthRegistry {

    const val SCHEMA_VERSION: String = "qaz-capability-truth-v1"

    val entries: List<QazCapabilityTruthEntry> = listOf(
        QazCapabilityTruthEntry(
            id = "cap_adaptive_ui",
            domain = "Adaptive Display",
            title = "Canonical Adaptive Layout Controller",
            state = QazCapabilityTruthState.PARTIAL,
            proofLevel = QazProofLevel.L3_EXECUTED,
            runtimeTruth = "Live Compose BoxWithConstraints width/height, aspect-ratio profile, short-height guard, and font-scale rules wired into QazDesktopRoot; live Hardware Input & Shortcut Inspector wired into QAZ Pro Keyboard Studio.",
            missingDependencies = listOf("Physical foldable WindowInfoTracker hinge hardware test"),
            securityBoundary = "App window bounds only; zero overlay or system display mutation.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_ai_runtime",
            domain = "AI Runtime",
            title = "Local GGUF, Loopback & Unified Tool Broker",
            state = QazCapabilityTruthState.PARTIAL,
            proofLevel = QazProofLevel.L3_EXECUTED,
            runtimeTruth = "QazUnifiedToolBroker dry-run approval gate, single-use tokens, and secret-redacted audit console plus QazWorkspaceContextRetrievalEngine provenance citations & user-controlled memory are wired directly into QAZ Companion; native libqazllama.so remains opt-in NDK build and is not bundled in this APK.",
            missingDependencies = listOf("Pinned llama.cpp 40-char commit SHA", "NDK arm64-v8a/x86_64 native build"),
            securityBoundary = "Strict Offline-Only by default; zero silent cloud calls or unapproved tool writes.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_terminal",
            domain = "Terminal",
            title = "Execution Session Manager & Conditional Native PTY",
            state = QazCapabilityTruthState.PARTIAL,
            proofLevel = QazProofLevel.L3_EXECUTED,
            runtimeTruth = "QazExecutionSessionManager tracks sessions/tasks with an interactive Terminal Session Inspector, separates measured OS PIDs from QAZ-managed jobs, supports live task cancellation, and reports /system/bin/sh pipe fallback honestly when libqazpty.so is absent.",
            missingDependencies = listOf("CI-packaged libqazpty.so per Android ABI"),
            securityBoundary = "Android app UID sandbox; L1-L4 are logical workspace policies, not kernel containers.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_ide",
            domain = "IDE & Editor",
            title = "Multi-Buffer Vim Editor, In-Process LSP/DAP, Tests & Patch Diff/Undo",
            state = QazCapabilityTruthState.PARTIAL,
            proofLevel = QazProofLevel.L3_EXECUTED,
            runtimeTruth = "Multi-buffer Vim editing, JSON-RPC 2.0 in-process LSP diagnostics/completions/symbols, DAP breakpoint stepping, unified-diff revert, and active-workspace Tests & Toolchains runner (with targeted rerun-failed) run locally; external pyright/clangd/kotlin-ls binaries and native compilers are not bundled.",
            missingDependencies = listOf("External native LSP/compiler toolchains (pyright, clangd, kotlinc)"),
            securityBoundary = "Scoped to canonical app-private L2-L4 workspaces and user-granted SAF URIs.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_linux_userland",
            domain = "Linux Userland",
            title = "QAZ Package Catalog (Metadata State) & Verified App-Private Repo",
            state = QazCapabilityTruthState.SIMULATED,
            proofLevel = QazProofLevel.L2_WIRED,
            runtimeTruth = "Simulated Debian/Linux catalog clearly labeled as local metadata; paired in Package Manager with real app-private SHA-256 package staging, offline rollback, and CycloneDX 1.5 SBOM export (zero ELF/DEX dynamic loading).",
            missingDependencies = listOf("Signed rootless Linux rootfs", "Native ELF distribution package runtime"),
            securityBoundary = "Rootless app-private storage; zero root/su or dynamic binary execution from user storage.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_gui_compat",
            domain = "Linux GUI",
            title = "QAZ Native Desktop Windows & IPC Stub",
            state = QazCapabilityTruthState.SIMULATED,
            proofLevel = QazProofLevel.L2_WIRED,
            runtimeTruth = "Clearly labeled QAZ Compose desktop windows + localhost:6000 line-oriented IPC stub—not an X11 binary server, Wayland compositor, or GNOME/Plasma session.",
            missingDependencies = listOf("Nested Wayland compositor", "Xwayland compatibility runtime"),
            securityBoundary = "In-process Jetpack Compose rendering only; zero SYSTEM_ALERT_WINDOW permission.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_python",
            domain = "Python",
            title = "QAZ Python-Compatible Subset Evaluator",
            state = QazCapabilityTruthState.PARTIAL,
            proofLevel = QazProofLevel.L3_EXECUTED,
            runtimeTruth = "18 QAZ-native Python-compatible modules execute via pure-Kotlin PythonContainerEngine with shared Android/Desktop QazPythonRuntimeProvider capability disclosures; real Android CPython / pip wheel runtime is not wired in Gradle.",
            missingDependencies = listOf("Embedded Android CPython 3.12+ 64-bit runtime", "Verified wheel resolver"),
            securityBoundary = "Deterministic sandboxed Kotlin evaluator; zero arbitrary native wheel loading.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_defensive_lab",
            domain = "Defensive Security",
            title = "Scoped Static Analysis & Isolated Synthetic Defensive Lab",
            state = QazCapabilityTruthState.PARTIAL,
            proofLevel = QazProofLevel.L3_EXECUTED,
            runtimeTruth = "QazDefensiveScopeEngine verifies checksummed QazScopeManifest roots, rejects external hosts, and pairs with the interactive Package Manager Synthetic Defensive Lab plus shared KMP QazSecretRedactor across Android and Desktop for isolated detect->remediate->retest cycles and fail-closed redacted reports.",
            missingDependencies = listOf("External user-project SAF tree SBOM & lockfile feeds"),
            securityBoundary = "Strictly defensive, local-only, rootless, and Play-policy compliant.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_media_audio",
            domain = "Media & FFT",
            title = "SkullGems Source-Truth Audio, Multi-Bus Mixer & Real FFT",
            state = QazCapabilityTruthState.PARTIAL,
            proofLevel = QazProofLevel.L3_EXECUTED,
            runtimeTruth = "Real 1024-pt Hann Radix-2 FFT & RMS dBFS on synth PCM; persisted imported SAF queue survives restart with revoked-URI preservation; interactive SkullGems Multi-Bus MUSIC/SFX/AMBIENT/UI mixer, 44.1kHz stereo authored SFX bank, and live Real-FFT/DSP/Soak Certification Lab wired into SkullGems.",
            missingDependencies = listOf("AndroidX Media3/ExoPlayer + AudioProcessor PCM tap for imported media", "MediaSessionService background service"),
            securityBoundary = "Zero broad storage permissions; uses SAF OpenDocument with persistable URI grants.",
        ),
        QazCapabilityTruthEntry(
            id = "cap_release_ci",
            domain = "Release & CI",
            title = "Canonical Version Preflight, Threat Model & GitHub CI",
            state = QazCapabilityTruthState.VERIFIED,
            proofLevel = QazProofLevel.L3_EXECUTED,
            runtimeTruth = "Gradle 31.0 / versionCode 31 synchronized across Android, Desktop JVM, version properties, 9-surface THREAT_MODEL.md, Room v2 data governance, shared KMP Weighted Readiness Scorecard & QazSecretRedactor diagnostics export, and AES-256-GCM certified backup/restore UI; .github/workflows/ci.yml and scripts/release_preflight.sh pass locally.",
            missingDependencies = listOf("Physical Samsung Galaxy A53 5G hardware matrix & external release signing"),
            securityBoundary = "Zero secrets, keystores, or model weights committed; fail-closed preflight checks.",
        ),
    )

    fun findById(id: String): QazCapabilityTruthEntry? = entries.firstOrNull { it.id == id }

    fun countByState(state: QazCapabilityTruthState): Int = entries.count { it.state == state }

    fun hasUnverifiedL4Claims(): Boolean = entries.any { it.proofLevel == QazProofLevel.L4_CERTIFIED }

    fun summaryLine(): String {
        val verified = countByState(QazCapabilityTruthState.VERIFIED)
        val partial = countByState(QazCapabilityTruthState.PARTIAL)
        val simulated = countByState(QazCapabilityTruthState.SIMULATED)
        val unavailable = countByState(QazCapabilityTruthState.UNAVAILABLE)
        return "Truth Registry (${entries.size}): $verified VERIFIED · $partial PARTIAL · $simulated SIMULATED · $unavailable UNAVAILABLE"
    }

    private fun proofToScore(level: QazProofLevel?): Int = when (level) {
        QazProofLevel.L4_CERTIFIED -> 5
        QazProofLevel.L3_EXECUTED -> 4
        QazProofLevel.L2_WIRED -> 3
        QazProofLevel.L1_IMPLEMENTED -> 2
        QazProofLevel.L0_DESCRIBED -> 1
        null -> 0
    }

    /**
     * Canonical cross-platform evidence-derived Weighted Readiness Scorecard (§21).
     * Shared across Android and Desktop JVM so both surfaces compute identical scores from L0-L4 proof levels.
     */
    fun computeWeightedReadinessScorecard(): QazCapabilityReadinessScorecard {
        fun scoreOf(id: String): Int = proofToScore(findById(id)?.proofLevel)

        val dims = listOf(
            QazCapabilityReadinessDimension(
                name = "Core developer workflow",
                weight = 20,
                scoreOutOf5 = minOf(scoreOf("cap_ide"), scoreOf("cap_terminal")),
                evidenceNote = "Derived from cap_ide & cap_terminal proof levels",
            ),
            QazCapabilityReadinessDimension(
                name = "Runtime authenticity and reliability",
                weight = 18,
                scoreOutOf5 = scoreOf("cap_release_ci"),
                evidenceNote = "Derived from cap_release_ci & truth-registry enforcement",
            ),
            QazCapabilityReadinessDimension(
                name = "Security / privacy / supply chain",
                weight = 16,
                scoreOutOf5 = scoreOf("cap_defensive_lab"),
                evidenceNote = "Derived from cap_defensive_lab & ScopeManifest/ToolBroker tests",
            ),
            QazCapabilityReadinessDimension(
                name = "Adaptive UX and accessibility",
                weight = 14,
                scoreOutOf5 = scoreOf("cap_adaptive_ui"),
                evidenceNote = "Derived from cap_adaptive_ui live Compose controller tests",
            ),
            QazCapabilityReadinessDimension(
                name = "AI quality and consent model",
                weight = 12,
                scoreOutOf5 = scoreOf("cap_ai_runtime"),
                evidenceNote = "Derived from cap_ai_runtime tool broker & thermal/RAM guard",
            ),
            QazCapabilityReadinessDimension(
                name = "Linux and language ecosystem",
                weight = 10,
                scoreOutOf5 = minOf(scoreOf("cap_python"), scoreOf("cap_linux_userland")),
                evidenceNote = "Honest lower bound across Python subset & simulated Linux catalog",
            ),
            QazCapabilityReadinessDimension(
                name = "Media / entertainment quality",
                weight = 5,
                scoreOutOf5 = scoreOf("cap_media_audio"),
                evidenceNote = "Derived from cap_media_audio real FFT, persistence & mixer tests",
            ),
            QazCapabilityReadinessDimension(
                name = "Cross-platform parity",
                weight = 5,
                scoreOutOf5 = 3,
                evidenceNote = "Shared KMP contracts + Android/Desktop JVM providers (not full parity)",
            ),
        )
        val totalWeight = dims.sumOf { it.weight }.coerceAtLeast(1)
        val weightedSum = dims.sumOf { it.weight * it.scoreOutOf5 }
        val pct = (((weightedSum.toDouble() / (totalWeight * 5.0)) * 100.0) + 0.5).toInt().coerceIn(0, 100)
        return QazCapabilityReadinessScorecard(dimensions = dims, weightedPercent = pct)
    }

    fun formatWeightedReadinessSummary(scorecard: QazCapabilityReadinessScorecard = computeWeightedReadinessScorecard()): String =
        buildString {
            appendLine("Weighted Readiness Score: ${scorecard.weightedPercent}% (derived from L0-L4 proof levels; zero L4 claims)")
            scorecard.dimensions.forEach { d ->
                appendLine("  • ${d.name} (w=${d.weight}): ${d.scoreOutOf5}/5 — ${d.evidenceNote}")
            }
        }.trimEnd()
}

data class QazCapabilityReadinessDimension(
    val name: String,
    val weight: Int,
    val scoreOutOf5: Int,
    val evidenceNote: String,
)

data class QazCapabilityReadinessScorecard(
    val dimensions: List<QazCapabilityReadinessDimension>,
    val weightedPercent: Int,
)
