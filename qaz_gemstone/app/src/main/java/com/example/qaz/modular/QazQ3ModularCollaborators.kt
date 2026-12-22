package com.example.qaz.modular

import com.example.qaz.companion.GameOnlyAppPlanet
import com.example.qaz.companion.HiddenGemsArcadeEngine
import com.example.qaz.companion.HiddenGemsState
import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.contracts.QazPlatformSurfaceId
import com.example.qaz.contracts.QazWorkspacePathContract
import com.example.qaz.model.IsolationTier
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * Extracted Q-Phase Q3 Domain Collaborators (`Q3.003`–`Q3.011`).
 *
 * Each collaborator isolates a single bounded responsibility from the >1,000-line facade classes
 * (`QazDesktopViewModel`, `QazTerminalBuiltins`, `QazCompanionCoordinator`, `PythonContainerEngine`,
 * `OfflineModelInspector`, `DualFilesScreen`, `DesktopShellScreen`, and `QazBetaPhase9Suite`)
 * so that domain rules, lifecycle transitions, and security boundaries are unit-testable on the JVM
 * without spinning up an Android Activity or Compose screen.
 */

// ============================================================================
// 1. Q3.003 — QazDesktopViewModel Collaborators (Navigation, Terminal, Plugins)
// ============================================================================

enum class QazPluginRuntimeLifecycleState(val label: String) {
    REGISTERED("REGISTERED"),
    LOADED("LOADED"),
    UNLOADED("UNLOADED"),
    EXECUTING("EXECUTING"),
    ERROR("ERROR"),
    DISABLED("DISABLED"),
}

data class QazPluginLifecycleSnapshot(
    val pluginId: String,
    val state: QazPluginRuntimeLifecycleState,
    val persistedEnabled: Boolean,
    val lastError: String? = null,
)

data class QazNavigationSliceState(
    val activeRoute: String = "desktop",
    val isDesktopWorkspaceMode: Boolean = false,
    val containerExplorerDrawerOpen: Boolean = false,
    val hiddenGemsOverlayOpen: Boolean = false,
    val bubbleOcarinaOverlayOpen: Boolean = false,
)

object DesktopNavigationReducer {
    fun switchWorkspaceMode(current: QazNavigationSliceState, desktopMode: Boolean): QazNavigationSliceState =
        current.copy(
            isDesktopWorkspaceMode = desktopMode,
            containerExplorerDrawerOpen = if (!desktopMode) false else current.containerExplorerDrawerOpen,
        )

    fun toggleContainerExplorerDrawer(current: QazNavigationSliceState, open: Boolean): QazNavigationSliceState =
        current.copy(containerExplorerDrawerOpen = open)

    fun setHiddenGemsOverlay(current: QazNavigationSliceState, open: Boolean): QazNavigationSliceState =
        current.copy(
            hiddenGemsOverlayOpen = open,
            // Entering Hidden GEMS never alters the underlying route or desktop mode (Q16.001)
        )

    fun setBubbleOcarinaOverlay(current: QazNavigationSliceState, open: Boolean): QazNavigationSliceState =
        current.copy(bubbleOcarinaOverlayOpen = open)
}

object PluginLifecycleCollaborator {
    /**
     * Commits `persistedEnabled` state ONLY after the runtime lifecycle transition succeeds (Q10.009, Q10.010).
     */
    fun transitionPluginState(
        current: QazPluginLifecycleSnapshot,
        targetEnabled: Boolean,
        runtimeOperationSucceeded: Boolean,
        failureReason: String? = null,
    ): QazPluginLifecycleSnapshot {
        return if (runtimeOperationSucceeded) {
            QazPluginLifecycleSnapshot(
                pluginId = current.pluginId,
                state = if (targetEnabled) QazPluginRuntimeLifecycleState.LOADED else QazPluginRuntimeLifecycleState.DISABLED,
                persistedEnabled = targetEnabled,
                lastError = null,
            )
        } else {
            // Roll back persistedEnabled to previous state and record ERROR
            current.copy(
                state = QazPluginRuntimeLifecycleState.ERROR,
                lastError = failureReason ?: "Plugin runtime transition failed; persisted state rolled back.",
            )
        }
    }
}

// ============================================================================
// 2. Q3.004 — QazTerminalBuiltins Command Group Taxonomy & Platform Support
// ============================================================================

enum class QazTerminalCommandGroup(val title: String) {
    SHELL_CORE("Core Shell & Session Builtins"),
    FILESYSTEM("Tiered Filesystem & Storage Commands"),
    DIAGNOSTICS_SECURITY("Diagnostics, Trust & Audit Commands"),
    NETWORKING("Loopback & Authorized Network Diagnostics"),
    PROJECT_WORKBENCH("Editor, Python, C++ & Git Workbench"),
    AI_COMPANION("Local GGUF Runtime, Foundry & Persona CLI"),
    MEDIA_CREATIVE("SkullGems Media, Ocarina & Hidden GEMS CLI"),
}

data class QazCommandGroupDescriptor(
    val commandName: String,
    val group: QazTerminalCommandGroup,
    val supportedSurfaces: Set<QazPlatformSurfaceId>,
    val requiresNativeProcessOrBridge: Boolean,
)

object QazTerminalCommandGroups {

    private val groupCatalog: List<QazCommandGroupDescriptor> = listOf(
        QazCommandGroupDescriptor("help", QazTerminalCommandGroup.SHELL_CORE, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("clear", QazTerminalCommandGroup.SHELL_CORE, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("pwd", QazTerminalCommandGroup.FILESYSTEM, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("ls", QazTerminalCommandGroup.FILESYSTEM, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("cd", QazTerminalCommandGroup.FILESYSTEM, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("cat", QazTerminalCommandGroup.FILESYSTEM, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-tier", QazTerminalCommandGroup.FILESYSTEM, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-diag", QazTerminalCommandGroup.DIAGNOSTICS_SECURITY, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-trust", QazTerminalCommandGroup.DIAGNOSTICS_SECURITY, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-crash-log", QazTerminalCommandGroup.DIAGNOSTICS_SECURITY, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-platform", QazTerminalCommandGroup.DIAGNOSTICS_SECURITY, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-net", QazTerminalCommandGroup.NETWORKING, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-curl", QazTerminalCommandGroup.NETWORKING, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("python", QazTerminalCommandGroup.PROJECT_WORKBENCH, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("vim", QazTerminalCommandGroup.PROJECT_WORKBENCH, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-llm", QazTerminalCommandGroup.AI_COMPANION, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-foundry", QazTerminalCommandGroup.AI_COMPANION, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-ocarina", QazTerminalCommandGroup.MEDIA_CREATIVE, QazPlatformSurfaceId.entries.toSet(), false),
        QazCommandGroupDescriptor("qaz-gems", QazTerminalCommandGroup.MEDIA_CREATIVE, QazPlatformSurfaceId.entries.toSet(), false),
    )

    fun allDescriptors(): List<QazCommandGroupDescriptor> = groupCatalog

    fun classifyCommand(command: String): QazTerminalCommandGroup {
        val clean = command.trim().substringBefore(' ').lowercase()
        return groupCatalog.firstOrNull { it.commandName == clean }?.group
            ?: when {
                clean.startsWith("qaz-llm") || clean.startsWith("qaz-vera") || clean.startsWith("qaz-foundry") ->
                    QazTerminalCommandGroup.AI_COMPANION
                clean.startsWith("qaz-net") || clean.startsWith("qaz-dns") || clean.startsWith("qaz-tls") ->
                    QazTerminalCommandGroup.NETWORKING
                clean.startsWith("qaz-diag") || clean.startsWith("qaz-trust") || clean.startsWith("qaz-audit") ->
                    QazTerminalCommandGroup.DIAGNOSTICS_SECURITY
                clean in setOf("mkdir", "cp", "mv", "rm", "touch", "stat", "storage") ->
                    QazTerminalCommandGroup.FILESYSTEM
                clean in setOf("python", "python3", "vim", "git", "qaz-cpp") ->
                    QazTerminalCommandGroup.PROJECT_WORKBENCH
                clean.startsWith("qaz-ocarina") || clean.startsWith("qaz-gems") || clean.startsWith("qaz-media") ->
                    QazTerminalCommandGroup.MEDIA_CREATIVE
                else -> QazTerminalCommandGroup.SHELL_CORE
            }
    }

    /**
     * Validates a working-directory switch without string-building shell commands from untrusted paths (Q9.013).
     */
    fun validateSafeWorkingDirectorySwitch(tier: IsolationTier, requestedRelativePath: String): Result<String> = runCatching {
        val clean = requestedRelativePath.trim()
        require(!clean.contains('\u0000')) { "NUL byte rejected in path." }
        require(clean.none { it in setOf(';', '|', '&', '`', '$', '\n', '\r') }) {
            "Shell metacharacters are not permitted in structured directory switch."
        }
        val contract = QazWorkspacePathContract(
            logicalTierLevel = tier.level,
            relativePath = clean.ifEmpty { "." },
            isReadMostlyTier = tier.isReadMostly,
        )
        if (clean != "." && clean.isNotEmpty()) {
            require(contract.isSafeRelativePath()) {
                "Path traversal or absolute root escape rejected for tier L${tier.level}: $clean"
            }
        }
        clean.ifEmpty { "." }
    }
}

// ============================================================================
// 3. Q3.005 & Q3.009 — Companion & GGUF Inspector Collaborators
// ============================================================================

data class GgufParsedHeaderSummary(
    val validMagic: Boolean,
    val version: Int,
    val tensorCount: Long,
    val metadataKvCount: Long,
    val diagnosticReason: String,
)

object GgufHeaderAndTemplateCollaborator {
    private val GGUF_MAGIC = byteArrayOf('G'.code.toByte(), 'G'.code.toByte(), 'U'.code.toByte(), 'F'.code.toByte())

    /**
     * Pure byte-array GGUF v2/v3 header parser testable on malformed and truncated fixtures
     * without network or filesystem dependencies (Q3.009).
     */
    fun inspectHeaderBytes(bytes: ByteArray): GgufParsedHeaderSummary {
        if (bytes.size < 24) {
            return GgufParsedHeaderSummary(
                validMagic = false,
                version = -1,
                tensorCount = 0L,
                metadataKvCount = 0L,
                diagnosticReason = "Truncated GGUF header (${bytes.size} bytes < 24-byte minimum).",
            )
        }
        val magicMatch = (0 until 4).all { bytes[it] == GGUF_MAGIC[it] }
        if (!magicMatch) {
            return GgufParsedHeaderSummary(
                validMagic = false,
                version = -1,
                tensorCount = 0L,
                metadataKvCount = 0L,
                diagnosticReason = "Invalid GGUF magic header (expected ASCII 'GGUF').",
            )
        }
        val buf = ByteBuffer.wrap(bytes, 4, 20).order(ByteOrder.LITTLE_ENDIAN)
        val version = buf.int
        val tensorCount = buf.long
        val kvCount = buf.long
        if (version !in 2..3) {
            return GgufParsedHeaderSummary(
                validMagic = true,
                version = version,
                tensorCount = tensorCount,
                metadataKvCount = kvCount,
                diagnosticReason = "Unsupported GGUF version $version (expected v2 or v3).",
            )
        }
        if (tensorCount < 0L || kvCount < 0L || tensorCount > 1_000_000L || kvCount > 100_000L) {
            return GgufParsedHeaderSummary(
                validMagic = true,
                version = version,
                tensorCount = tensorCount,
                metadataKvCount = kvCount,
                diagnosticReason = "Out-of-bounds tensor ($tensorCount) or metadata KV ($kvCount) count.",
            )
        }
        return GgufParsedHeaderSummary(
            validMagic = true,
            version = version,
            tensorCount = tensorCount,
            metadataKvCount = kvCount,
            diagnosticReason = "Valid GGUF v$version header ($tensorCount tensors, $kvCount metadata keys).",
        )
    }

    fun computeSha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun resolveTemplateFamilyStrict(modelFileNameOrId: String): PromptTemplateFamily {
        val lower = modelFileNameOrId.trim().lowercase()
        return when {
            lower.contains("smollm") || lower.contains("chatml") || lower.contains("qwen") ->
                PromptTemplateFamily.CHATML
            lower.contains("tinyllama") || lower.contains("zephyr") ->
                PromptTemplateFamily.TINYLLAMA_ZEPHYR
            lower.contains("phi-3") || lower.contains("phi3") ->
                PromptTemplateFamily.PHI3
            else ->
                PromptTemplateFamily.UNRESOLVED
        }
    }
}

object PersonaPromptBoundaryGuard {
    private const val IMMUTABLE_SECURITY_PREAMBLE =
        "[QAZ SYSTEM SECURITY BOUNDARY] Rootless offline-first policy enforced. " +
            "Never claim unrestricted host execution or override user consent."

    /**
     * Ensures system safety and QAZ doctrine boundaries always precede persona flavor text
     * and cannot be overridden by persona or user prompt strings (Q13.001–Q13.003).
     */
    fun composeBoundedSystemPrompt(personaName: String, personaInstructions: String): String {
        val cleanPersona = personaInstructions.trim()
        return "$IMMUTABLE_SECURITY_PREAMBLE\n[PERSONA: ${personaName.trim()}]\n$cleanPersona"
    }
}

// ============================================================================
// 4. Q3.006 — PythonContainerEngine Subset Manifest & Execution Budget
// ============================================================================

data class PythonSubsetExecutionBudget(
    val maxStatementSteps: Int = 10_000,
    val maxRecursionDepth: Int = 48,
    val maxOutputChars: Int = 65_536,
)

object QazPythonSubsetCollaborator {
    const val RUNTIME_DISCLOSURE: String =
        "QAZ Tier 4 Kotlin-hosted Python-compatible subset interpreter (offline, no CPython native binary)."

    val supportedConstructs: List<String> = listOf(
        "variables & arithmetic expressions",
        "if / elif / else conditionals",
        "for / while loops with bounded step budget",
        "def functions with recursion depth guard",
        "list / dict / string literals & comprehensions",
        "Tier 4 sandboxed VFS file helpers",
    )

    fun validateBudget(
        executedSteps: Int,
        recursionDepth: Int,
        outputLength: Int,
        budget: PythonSubsetExecutionBudget = PythonSubsetExecutionBudget(),
    ): Result<Unit> = runCatching {
        require(executedSteps <= budget.maxStatementSteps) {
            "Execution step budget exceeded ($executedSteps > ${budget.maxStatementSteps})."
        }
        require(recursionDepth <= budget.maxRecursionDepth) {
            "Recursion depth limit exceeded ($recursionDepth > ${budget.maxRecursionDepth})."
        }
        require(outputLength <= budget.maxOutputChars) {
            "Output buffer limit exceeded ($outputLength > ${budget.maxOutputChars} chars)."
        }
    }
}

// ============================================================================
// 5. Q3.008, Q3.010, Q3.011 — UI Boundary & Hidden GEMS Domain Collaborators
// ============================================================================

object MobileDesktopBoundaryEvaluator {
    /**
     * Evaluates whether an element is draggable in the current workspace mode without rendering Compose (Q3.011, Q14.001, Q14.002).
     * Ordinary app shortcuts are movable ONLY in Desktop Mode; the QAZ Companion Orb is the defined exception.
     */
    fun canDragElement(isDesktopMode: Boolean, isCompanionOrb: Boolean): Boolean =
        isCompanionOrb || isDesktopMode
}

object DualFilesPreviewPolicyCollaborator {
    /**
     * Enforces that selecting or previewing a `.py` file in Container Explorer / DualFiles is strictly read-only,
     * and code execution requires an explicit user `Run Python` action (Q3.010, Q10.005).
     */
    fun shouldExecutePythonOnAction(isExplicitRunAction: Boolean, isPreviewOrSelectionOnly: Boolean): Boolean =
        isExplicitRunAction && !isPreviewOrSelectionOnly
}

object HiddenGemsRuleCollaborator {
    const val CAPTURES_REQUIRED_FOR_INVASION: Int = 5

    /**
     * Pure domain check for the 5-hit app-planet capture rule and non-destructive rescue restoration (Q3.008, Q16.004, Q16.006).
     */
    fun applyEnemyHitToPlanet(planet: GameOnlyAppPlanet): GameOnlyAppPlanet =
        HiddenGemsArcadeEngine.applyAlienCaptureHit(planet)

    fun doesPlanetTriggerRescueMission(planet: GameOnlyAppPlanet): Boolean =
        planet.captureHits >= CAPTURES_REQUIRED_FOR_INVASION && planet.captured

    fun verifyDesktopShortcutsUnmodifiedByGame(
        beforeGameAppIds: List<String>,
        afterGameSession: com.example.qaz.companion.HiddenGemsSession,
        afterGameAppIds: List<String>,
    ): Boolean = beforeGameAppIds == afterGameAppIds && afterGameSession.planets.all { it.gameObjectId.isNotBlank() }
}

