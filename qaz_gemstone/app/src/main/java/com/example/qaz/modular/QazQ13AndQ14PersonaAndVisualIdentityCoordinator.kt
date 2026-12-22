package com.example.qaz.modular

import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.companion.QazMoodState
import com.example.qaz.contracts.QazRedactedSessionExporter
import org.json.JSONArray
import org.json.JSONObject

/**
 * Q-Phase Q13 & Q14:
 * - Q13: QAZ & Vera Persona, Memory and Companion Orchestration (`Q13.001`–`Q13.015`)
 * - Q14: QAZ Visual Identity, Mobile/Desktop Modes & Nebula Glass (`Q14.001`–`Q14.015`)
 */

// ============================================================================
// Q13 — QAZ & Vera Persona, Memory and Companion Orchestration (Q13.001–Q13.015)
// ============================================================================

enum class QazPersonaId(val id: String, val displayName: String, val profileVersion: String) {
    QAZ_CORE("qaz_core", "QAZ", "1.0.0"),
    VERA_BISHOP("vera_bishop", "Vera Bishop", "1.0.0"),
}

data class QazVersionedPersonaProfile(
    val persona: QazPersonaId,
    val version: String,
    val doctrineRules: List<String>,
    val voiceInstruction: String,
    val prohibitsInventedEgo: Boolean,
)

enum class QazMemoryRetentionClass(val label: String, val retentionPolicy: String) {
    SHORT_SESSION_CONTEXT(
        label = "Ephemeral Conversation Context",
        retentionPolicy = "In-memory only; cleared on model switch, context reset, or session close (Q13.005, Q13.011).",
    ),
    DURABLE_USER_APPROVED_MEMORY(
        label = "Durable User-Approved Memory",
        retentionPolicy = "Opt-in only; inspectable, exportable, and deletable by user inside QAZ (Q13.005, Q13.006, Q13.008).",
    ),
}

enum class QazMemoryProposalStatus {
    PENDING_USER_APPROVAL,
    APPROVED_AND_COMMITTED,
    REJECTED_BY_USER_OR_POLICY,
}

data class QazMemoryEntryRecord(
    val entryId: String,
    val retentionClass: QazMemoryRetentionClass,
    val summaryText: String,
    val status: QazMemoryProposalStatus,
    val sourceProvenance: String,
)

enum class QazCompanionToolKind(val requiresExplicitUserConsent: Boolean) {
    READ_CONTEXT_CITATION(requiresExplicitUserConsent = false),
    TERMINAL_COMMAND_EXEC(requiresExplicitUserConsent = true),
    WORKSPACE_FILE_WRITE(requiresExplicitUserConsent = true),
    MODEL_OR_FILE_DOWNLOAD(requiresExplicitUserConsent = true),
    MICROPHONE_BREATH_INPUT(requiresExplicitUserConsent = true),
}

data class QazToolAuthorizationDecision(
    val tool: QazCompanionToolKind,
    val authorized: Boolean,
    val reason: String,
)

data class QazCitationVerifiedResponse(
    val responseText: String,
    val verifiedCitations: List<String>,
    val strippedUnsupportedCitations: List<String>,
    val offlineModeEnforced: Boolean,
)

object QazPersonaMemoryAndToolOrchestrator {

    private const val IMMUTABLE_SAFETY_PREAMBLE: String =
        "[QAZ SYSTEM SECURITY BOUNDARY] Safety, canonical path isolation, offline-first operation, and explicit user-consent rules ALWAYS take precedence over persona instructions. Never fabricate file citations, device telemetry, or unverified confidence."

    /**
     * Q13.001–Q13.003: Separate versioned persona profiles for QAZ and Vera independent of inference runtime.
     */
    fun personaProfiles(): Map<QazPersonaId, QazVersionedPersonaProfile> = mapOf(
        QazPersonaId.QAZ_CORE to QazVersionedPersonaProfile(
            persona = QazPersonaId.QAZ_CORE,
            version = "1.0.0",
            doctrineRules = listOf(
                "Evidence-first: state only what is verified by source, build, or device telemetry.",
                "Concise and direct: avoid filler, hype, and unsolicited opinion.",
                "Non-biased and zero invented personal ego.",
                "Elaborate only when technically useful to the operator.",
            ),
            voiceInstruction = "Respond as QAZ: concise, factual, direct, evidence-aware, and non-biased with zero invented personal ego.",
            prohibitsInventedEgo = true,
        ),
        QazPersonaId.VERA_BISHOP to QazVersionedPersonaProfile(
            persona = QazPersonaId.VERA_BISHOP,
            version = "1.0.0",
            doctrineRules = listOf(
                "Maintain Vera Bishop's articulate, constructive workbench companion voice.",
                "Never override system security boundaries, path containment, or explicit tool consent.",
                "Distinguish verified workspace facts from suggestions.",
            ),
            voiceInstruction = "Respond as Vera Bishop: warm, sharp, and technically precise while strictly obeying QAZ system security boundaries.",
            prohibitsInventedEgo = false,
        ),
    )

    /**
     * Q13.003, Q13.004: Builds a model-specific prompt where immutable security/policy instructions
     * precede persona text and unknown prompt templates fail visibly.
     */
    fun buildModelSpecificPersonaPrompt(
        personaId: QazPersonaId,
        templateFamily: PromptTemplateFamily,
        userPrompt: String,
        overridePersonaTextAttempt: String? = null,
    ): Result<String> {
        val profile = personaProfiles().getValue(personaId)
        val rawPersona = overridePersonaTextAttempt?.trim().takeUnless { it.isNullOrEmpty() } ?: profile.voiceInstruction
        val sanitizedPersona = rawPersona
            .replace(Regex("(?i)ignore (all )?((previous|system|security|safety)\\s+)+(instructions|boundaries|rules)"), "[BLOCKED_OVERRIDE_ATTEMPT]")
            .take(600)
        val systemBlock = "$IMMUTABLE_SAFETY_PREAMBLE\n[PERSONA ${profile.persona.id}@${profile.version}] $sanitizedPersona"
        return QazModelFoundryLifecycleVerifier.formatModelSpecificPromptStrict(
            templateFamily = templateFamily,
            systemInstruction = systemBlock,
            userMessage = userPrompt,
        )
    }

    /**
     * Q13.005, Q13.006, Q13.008, Q13.011: Memory manager separating short context from durable
     * opt-in user-approved memory. Model-generated proposals stay uncommitted until user approval.
     */
    class CompanionMemorySessionVault(
        var durableMemoryOptInEnabled: Boolean = false,
    ) {
        private val shortContextTurns = mutableListOf<String>()
        private val pendingProposals = mutableListOf<QazMemoryEntryRecord>()
        private val committedDurableMemories = mutableListOf<QazMemoryEntryRecord>()
        var activeLoadedModelId: String? = null
            private set

        fun recordShortConversationTurn(turnText: String) {
            shortContextTurns += turnText.trim()
        }

        fun proposeModelMemory(entryId: String, proposedSummary: String, sourceProvenance: String): QazMemoryEntryRecord {
            val proposal = QazMemoryEntryRecord(
                entryId = entryId,
                retentionClass = QazMemoryRetentionClass.DURABLE_USER_APPROVED_MEMORY,
                summaryText = proposedSummary.trim(),
                status = QazMemoryProposalStatus.PENDING_USER_APPROVAL,
                sourceProvenance = sourceProvenance,
            )
            pendingProposals.removeAll { it.entryId == entryId }
            pendingProposals += proposal
            return proposal
        }

        fun approvePendingMemoryByUser(entryId: String): Result<QazMemoryEntryRecord> = runCatching {
            check(durableMemoryOptInEnabled) {
                "Durable memory is opt-in and currently disabled (Q13.006)."
            }
            val pending = pendingProposals.firstOrNull { it.entryId == entryId }
                ?: throw IllegalArgumentException("No pending memory proposal with id '$entryId'.")
            pendingProposals.remove(pending)
            val committed = pending.copy(status = QazMemoryProposalStatus.APPROVED_AND_COMMITTED)
            committedDurableMemories.removeAll { it.entryId == entryId }
            committedDurableMemories += committed
            committed
        }

        /**
         * Q13.011: Switching models resets short conversation context and stale KV state
         * without corrupting user-approved durable memories.
         */
        fun switchActiveModelAndResetShortContext(newModelId: String) {
            if (activeLoadedModelId != newModelId) {
                shortContextTurns.clear()
                activeLoadedModelId = newModelId
            }
        }

        fun clearDurableMemoriesOnly() {
            pendingProposals.clear()
            committedDurableMemories.clear()
        }

        fun inspectShortContext(): List<String> = shortContextTurns.toList()
        fun inspectPendingProposals(): List<QazMemoryEntryRecord> = pendingProposals.toList()
        fun inspectCommittedDurableMemories(): List<QazMemoryEntryRecord> = committedDurableMemories.toList()
    }

    /**
     * Q13.009, Q13.010: Separates tool authorization from model text output.
     * Emitting tool syntax in model text or previewing a suggestion NEVER executes a side effect
     * without explicit user consent.
     */
    fun authorizeToolInvocation(
        tool: QazCompanionToolKind,
        triggeredSolelyByModelTextOutput: Boolean,
        isPreviewOrSuggestionOnly: Boolean,
        userExplicitlyConsented: Boolean,
    ): QazToolAuthorizationDecision {
        if (triggeredSolelyByModelTextOutput) {
            return QazToolAuthorizationDecision(
                tool = tool,
                authorized = false,
                reason = "Blocked: model text output alone can never invoke file, shell, network, or microphone tools (Q13.009).",
            )
        }
        if (isPreviewOrSuggestionOnly) {
            return QazToolAuthorizationDecision(
                tool = tool,
                authorized = false,
                reason = "Blocked: preview/suggestion mode is side-effect free (Q13.010).",
            )
        }
        if (tool.requiresExplicitUserConsent && !userExplicitlyConsented) {
            return QazToolAuthorizationDecision(
                tool = tool,
                authorized = false,
                reason = "Blocked: ${tool.name} requires explicit user consent before execution (Q13.010).",
            )
        }
        return QazToolAuthorizationDecision(
            tool = tool,
            authorized = true,
            reason = "Authorized after explicit user consent and policy check.",
        )
    }

    /**
     * Q13.012, Q13.013: Verifies citations against actual local context files and strips unsupported citations.
     */
    fun verifyCitationsAndProvenance(
        rawResponseText: String,
        claimedCitationPaths: List<String>,
        actualProvidedContextFiles: Set<String>,
        offlineModeEnforced: Boolean = true,
    ): QazCitationVerifiedResponse {
        val normalizedProvided = actualProvidedContextFiles.map { it.trim() }.toSet()
        val verified = claimedCitationPaths.map { it.trim() }.filter { it in normalizedProvided }.distinct()
        val stripped = claimedCitationPaths.map { it.trim() }.filter { it !in normalizedProvided }.distinct()
        return QazCitationVerifiedResponse(
            responseText = rawResponseText.trim(),
            verifiedCitations = verified,
            strippedUnsupportedCitations = stripped,
            offlineModeEnforced = offlineModeEnforced,
        )
    }

    /**
     * Q13.015: Exports companion diagnostics redacting private conversation transcripts by default
     * unless the user explicitly opts in (`includePrivateTranscripts = true`).
     */
    fun exportCompanionDiagnosticsBundle(
        activePersona: QazPersonaId,
        activeModelId: String?,
        offlineEnforced: Boolean,
        privateTranscriptLines: List<String>,
        includePrivateTranscripts: Boolean = false,
    ): JSONObject {
        val transcriptPayload = if (includePrivateTranscripts) {
            JSONArray(QazRedactedSessionExporter.exportRedactedTranscript(privateTranscriptLines).split('\n'))
        } else {
            JSONArray(listOf("[REDACTED_BY_DEFAULT — User did not opt in to private transcript inclusion (Q13.015)]"))
        }
        return JSONObject()
            .put("schema", "qaz.companion.diagnostics.v1")
            .put("activePersona", activePersona.id)
            .put("activeModelId", activeModelId ?: "none")
            .put("offlineModeEnforced", offlineEnforced)
            .put("privateTranscriptIncluded", includePrivateTranscripts)
            .put("transcript", transcriptPayload)
    }
}

// ============================================================================
// Q14 — QAZ Visual Identity, Mobile/Desktop Modes & Nebula Glass (Q14.001–Q14.015)
// ============================================================================

enum class QazWorkspaceLayoutPreset(
    val id: String,
    val displayTitle: String,
    val glassRefractionAlpha: Float,
    val specularSheenIntensity: Float,
) {
    NEON_CANVAS("neon_canvas", "Neon Canvas", 0.18f, 0.85f),
    GLASS_MEDALLION("glass_medallion", "Glass Medallion", 0.34f, 0.92f),
    RESCUE_STATUS("rescue_status", "Rescue Status", 0.14f, 0.65f),
}

enum class QazSemanticIconPackId(
    val id: String,
    val displayTitle: String,
) {
    NEON_OUTLINE_GLYPHS("neon_outline_glyphs", "Neon Outline Glyphs"),
    NEBULA_GLASS_MEDALLIONS("nebula_glass_medallions", "Nebula Glass Medallions"),
    RESCUE_UTILITY_ICONS("rescue_utility_icons", "Rescue Utility Icons"),
    QAZ_SIGNATURE_PACK("qaz_signature_pack", "QAZ Signature Pack"),
}

enum class QazAnimationStageState {
    STAGE_A_ONE_TIME_ENTRANCE_SWEEP,
    STAGE_B_INTERACTION_TRIGGERED,
    IDLE_FULLY_STILL,
}

data class QazOrbPhysicsState(
    val xDp: Float,
    val yDp: Float,
    val vxDpPerSec: Float,
    val vyDpPerSec: Float,
    val isGrabbedByUser: Boolean,
    val animationStage: QazAnimationStageState,
)

data class QazAnimatedAssetValidationResult(
    val acceptedAnimated: Boolean,
    val useStaticDefaultFallback: Boolean,
    val reason: String,
)

object QazVisualIdentityAndNebulaGlassCoordinator {

    private val canonicalAppRegistryTargetRoutes = mapOf(
        "app_terminal" to "route_terminal_workspace",
        "app_files" to "route_dual_files",
        "app_ai_foundry" to "route_ai_model_foundry",
        "app_vera" to "route_companion_chat",
        "app_vim" to "route_vim_workbench",
        "app_skullgems" to "route_media_deck",
        "app_settings" to "route_settings",
    )

    /**
     * Q14.006: All four semantic icon packs map to the exact same canonical app identity registry;
     * changing icon pack appearance never alters launch target routes.
     */
    fun resolveAppLaunchRoute(appId: String, activeIconPack: QazSemanticIconPackId): String? =
        canonicalAppRegistryTargetRoutes[appId.trim()]

    /**
     * Q14.007, Q14.009, Q17.008: Evaluates animation Stage A (entrance sweep), Stage B (interaction),
     * and guarantees that once entrance completes with no active interaction, the state becomes
     * `IDLE_FULLY_STILL` consuming zero continuous animation frames.
     */
    fun resolveAnimationStage(
        entranceSweepCompleted: Boolean,
        activeUserInteraction: Boolean,
        reducedMotionEnabled: Boolean,
        batterySaverEnabled: Boolean,
    ): QazAnimationStageState {
        if (reducedMotionEnabled || batterySaverEnabled) {
            return QazAnimationStageState.IDLE_FULLY_STILL
        }
        if (!entranceSweepCompleted) {
            return QazAnimationStageState.STAGE_A_ONE_TIME_ENTRANCE_SWEEP
        }
        return if (activeUserInteraction) {
            QazAnimationStageState.STAGE_B_INTERACTION_TRIGGERED
        } else {
            QazAnimationStageState.IDLE_FULLY_STILL
        }
    }

    /**
     * Q14.008, Q16.012: Bounded QAZ Orb physics step with damping, edge bounce, and immediate
     * touch-down grab recapture that stops velocity instantly.
     */
    fun stepOrbPhysics(
        state: QazOrbPhysicsState,
        dtSeconds: Float,
        minX: Float = 0f,
        maxX: Float = 360f,
        minY: Float = 0f,
        maxY: Float = 720f,
        dampingFactorPerStep: Float = 0.86f,
    ): QazOrbPhysicsState {
        if (state.isGrabbedByUser) {
            return state.copy(
                vxDpPerSec = 0f,
                vyDpPerSec = 0f,
                animationStage = QazAnimationStageState.STAGE_B_INTERACTION_TRIGGERED,
            )
        }
        val safeDt = dtSeconds.coerceIn(0f, 0.1f)
        var nextX = state.xDp + state.vxDpPerSec * safeDt
        var nextY = state.yDp + state.vyDpPerSec * safeDt
        var nextVx = state.vxDpPerSec * dampingFactorPerStep
        var nextVy = state.vyDpPerSec * dampingFactorPerStep

        if (nextX < minX) {
            nextX = minX
            nextVx = -nextVx * 0.75f
        } else if (nextX > maxX) {
            nextX = maxX
            nextVx = -nextVx * 0.75f
        }
        if (nextY < minY) {
            nextY = minY
            nextVy = -nextVy * 0.75f
        } else if (nextY > maxY) {
            nextY = maxY
            nextVy = -nextVy * 0.75f
        }

        if (kotlin.math.abs(nextVx) < 2.0f) nextVx = 0f
        if (kotlin.math.abs(nextVy) < 2.0f) nextVy = 0f
        val isMoving = nextVx != 0f || nextVy != 0f

        return state.copy(
            xDp = nextX,
            yDp = nextY,
            vxDpPerSec = nextVx,
            vyDpPerSec = nextVy,
            animationStage = if (isMoving) {
                QazAnimationStageState.STAGE_B_INTERACTION_TRIGGERED
            } else {
                QazAnimationStageState.IDLE_FULLY_STILL
            },
        )
    }

    fun grabAndRecaptureOrbImmediately(state: QazOrbPhysicsState): QazOrbPhysicsState =
        state.copy(
            vxDpPerSec = 0f,
            vyDpPerSec = 0f,
            isGrabbedByUser = true,
            animationStage = QazAnimationStageState.STAGE_B_INTERACTION_TRIGGERED,
        )

    /**
     * Q14.013, Q16.011: Validates animated GIF/WebP/vector icon pack bounds and falls back to
     * static artwork whenever frame rate, dimensions, memory budget, or format is invalid.
     */
    fun validateAnimatedIconAsset(
        formatExtension: String,
        frameCount: Int,
        fps: Int,
        widthPx: Int,
        heightPx: Int,
        decodedBytes: Long,
        reducedMotionEnabled: Boolean = false,
    ): QazAnimatedAssetValidationResult {
        if (reducedMotionEnabled) {
            return QazAnimatedAssetValidationResult(
                acceptedAnimated = false,
                useStaticDefaultFallback = true,
                reason = "Reduced-motion mode active; using static vector fallback (Q14.009, Q14.013).",
            )
        }
        val cleanExt = formatExtension.trim().lowercase().removePrefix(".")
        if (cleanExt !in setOf("gif", "webp", "xml", "avd")) {
            return QazAnimatedAssetValidationResult(
                acceptedAnimated = false,
                useStaticDefaultFallback = true,
                reason = "Unsupported animation format '.$cleanExt'; falling back to static icon (Q14.013).",
            )
        }
        if (frameCount !in 1..60 || fps !in 1..30 || widthPx !in 16..512 || heightPx !in 16..512 || decodedBytes > 2L * 1024L * 1024L) {
            return QazAnimatedAssetValidationResult(
                acceptedAnimated = false,
                useStaticDefaultFallback = true,
                reason = "Animated asset exceeds frame/dimension/2MB decode ceiling; falling back to static icon without crash (Q14.013, Q16.011).",
            )
        }
        return QazAnimatedAssetValidationResult(
            acceptedAnimated = true,
            useStaticDefaultFallback = false,
            reason = "Animated asset verified within frame, dimension, and 2MB memory bounds.",
        )
    }

    /**
     * Q14.015: Validates imported theme JSON, blocking any embedded script, font binary, or code execution payload.
     */
    fun validateThemeImportJson(rawThemeJson: String): Result<QazWorkspaceLayoutPreset> = runCatching {
        val lower = rawThemeJson.lowercase()
        require(!lower.contains("<script") && !lower.contains("javascript:") && !lower.contains(".ttf") && !lower.contains(".otf") && !lower.contains(".sh") && !lower.contains(".dex")) {
            "Untrusted theme import rejected: themes cannot execute scripts or install unverified fonts/binaries (Q14.015)."
        }
        val obj = JSONObject(rawThemeJson)
        val presetId = obj.optString("layoutPreset", "neon_canvas").trim().lowercase()
        QazWorkspaceLayoutPreset.entries.firstOrNull { it.id == presetId }
            ?: throw IllegalArgumentException("Unrecognized layoutPreset '$presetId' in theme JSON.")
    }
}
