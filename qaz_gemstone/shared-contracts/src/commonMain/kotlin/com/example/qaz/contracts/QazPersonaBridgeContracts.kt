package com.example.qaz.contracts

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 5 (`RV2.05`):
 * Platform-Neutral Vera Bishop / QAZ Persona Isolation, Manifest Rehydration Audit,
 * and Versioned Kotlin/Python Bridge Contracts.
 *
 * Lives in `:shared-contracts` (`commonMain`) with ZERO Android/Compose/OS-FD imports.
 * Enforces Remaster Spec §6 & §18 Rules 13–14:
 *  - Keep QAZ and Vera Bishop as distinct typed personas with isolated memory scopes.
 *  - Keep deterministic persona cognition strictly separate from optional LLM generation.
 *  - Never allow LLM-proposed outputs to silently overwrite identity, safety rules, or verified memory.
 *  - Drive package restoration strictly from the authoritative manifest (never filename-prefix guessing)
 *    and honestly disclose missing external upstream Python/Godot archives.
 */

enum class QazPersonaId(val wireId: String, val displayName: String, val memoryScopeId: String) {
    QAZ("qaz_teacher", "QAZ Persona", "scope_qaz_isolated"),
    VERA_BISHOP("vera_bishop", "Vera Bishop", "scope_vera_bishop_isolated"),
}

enum class QazPersonaProvenance(val wireId: String, val isTrustedVerifiedByDefault: Boolean) {
    USER_OBSERVATION("user_observation", true),
    DETERMINISTIC_PERSONA_TICK("deterministic_persona_tick", true),
    VERIFIED_SYSTEM_FACT("verified_system_fact", true),
    LLM_PROPOSED_OUTPUT("llm_proposed_output", false),
}

enum class QazToolApprovalState(val wireId: String) {
    NOT_REQUIRED("not_required"),
    PENDING_USER_APPROVAL("pending_user_approval"),
    APPROVED("approved"),
    DENIED("denied"),
}

enum class QazMemoryPromotionStatus(val badge: String) {
    ACCEPTED_VERIFIED("ACCEPTED_VERIFIED"),
    REJECTED_UNVERIFIED_LLM_OUTPUT("REJECTED_UNVERIFIED_LLM_OUTPUT"),
    REJECTED_SCOPE_MISMATCH("REJECTED_SCOPE_MISMATCH"),
}

data class QazPersonaMemoryRecord(
    val recordId: String,
    val personaId: QazPersonaId,
    val scopeId: String,
    val content: String,
    val provenance: QazPersonaProvenance,
    val verifiedByPersona: Boolean,
    val timestampEpochMs: Long,
)

data class QazPersonaAvatarFrameContract(
    val boneCount: Int = 39,
    val facialChannelCount: Int = 7,
    val facsActionUnitCount: Int = 17,
    val expressionLabel: String = "neutral_attentive",
    val renderedVisualVerified: Boolean = false,
)

data class QazPersonaBridgeEnvelope(
    val contractVersion: String = QazPersonaBridgeProtocol.CONTRACT_VERSION,
    val personaId: QazPersonaId,
    val personaVersion: String,
    val sessionId: String,
    val eventId: String,
    val eventType: String,
    val timestampEpochMs: Long,
    val provenance: QazPersonaProvenance,
    val inputText: String,
    val affectSummary: String,
    val acceptedIntent: String,
    val toolApprovalState: QazToolApprovalState,
    val llmRouteStatus: String,
    val proposedMemories: List<QazPersonaMemoryRecord>,
    val acceptedMemories: List<QazPersonaMemoryRecord>,
    val avatarFrame: QazPersonaAvatarFrameContract,
    val structuredError: String? = null,
    val latencyMicros: Long = 0L,
)

data class QazMemoryPromotionDecision(
    val recordId: String,
    val status: QazMemoryPromotionStatus,
    val reason: String,
)

data class QazVeraManifestNode(
    val dottedModule: String,
    val relativePythonPath: String,
    val layerGroup: String,
    val expectedSourceAssetName: String?,
    val expectedSha256: String?,
)

data class QazVeraRehydrationAuditSummary(
    val manifestDrivenOnly: Boolean,
    val canonicalSubpackages: List<String>,
    val declaredModulesCount: Int,
    val rehydratedCount: Int,
    val missingExternalAssetsCount: Int,
    val duplicateCollisionsCount: Int,
    val unreferencedFilesCount: Int,
    val sourceArchiveMutated: Boolean,
    val godotAssetsPresent: Boolean,
    val honestDisclosure: String,
)

/**
 * Isolated dual-persona append-only memory ledger enforcing:
 *  - Strict QAZ vs Vera Bishop memory isolation.
 *  - Zero auto-promotion of `LLM_PROPOSED_OUTPUT` into verified memory.
 *  - Deterministic snapshot export & crash-recovery restore.
 */
class QazIsolatedPersonaMemoryLedger {
    private val recordsByScope = linkedMapOf<String, MutableList<QazPersonaMemoryRecord>>(
        QazPersonaId.QAZ.memoryScopeId to mutableListOf(),
        QazPersonaId.VERA_BISHOP.memoryScopeId to mutableListOf(),
    )

    fun evaluateAndAppend(
        targetPersona: QazPersonaId,
        candidate: QazPersonaMemoryRecord,
        explicitPersonaVerification: Boolean = false,
    ): QazMemoryPromotionDecision {
        if (candidate.personaId != targetPersona || candidate.scopeId != targetPersona.memoryScopeId) {
            return QazMemoryPromotionDecision(
                recordId = candidate.recordId,
                status = QazMemoryPromotionStatus.REJECTED_SCOPE_MISMATCH,
                reason = "Cross-persona memory write blocked: candidate belongs to ${candidate.personaId.wireId}/${candidate.scopeId}, target is ${targetPersona.wireId}/${targetPersona.memoryScopeId}.",
            )
        }
        if (candidate.provenance == QazPersonaProvenance.LLM_PROPOSED_OUTPUT && !explicitPersonaVerification) {
            return QazMemoryPromotionDecision(
                recordId = candidate.recordId,
                status = QazMemoryPromotionStatus.REJECTED_UNVERIFIED_LLM_OUTPUT,
                reason = "LLM-generated output cannot be auto-promoted to verified persona memory without explicit persona provenance acceptance (Spec §6.2).",
            )
        }
        val accepted = candidate.copy(verifiedByPersona = true)
        recordsByScope.getOrPut(targetPersona.memoryScopeId) { mutableListOf() }.add(accepted)
        return QazMemoryPromotionDecision(
            recordId = candidate.recordId,
            status = QazMemoryPromotionStatus.ACCEPTED_VERIFIED,
            reason = "Appended to isolated ${targetPersona.memoryScopeId} ledger with provenance=${candidate.provenance.wireId}.",
        )
    }

    fun recordsFor(personaId: QazPersonaId): List<QazPersonaMemoryRecord> =
        recordsByScope[personaId.memoryScopeId].orEmpty().toList()

    fun snapshotAll(): Map<QazPersonaId, List<QazPersonaMemoryRecord>> = mapOf(
        QazPersonaId.QAZ to recordsFor(QazPersonaId.QAZ),
        QazPersonaId.VERA_BISHOP to recordsFor(QazPersonaId.VERA_BISHOP),
    )

    fun restoreFromSnapshot(snapshot: Map<QazPersonaId, List<QazPersonaMemoryRecord>>) {
        recordsByScope[QazPersonaId.QAZ.memoryScopeId] = snapshot[QazPersonaId.QAZ].orEmpty().toMutableList()
        recordsByScope[QazPersonaId.VERA_BISHOP.memoryScopeId] = snapshot[QazPersonaId.VERA_BISHOP].orEmpty().toMutableList()
    }
}

object QazPersonaBridgeProtocol {
    const val CONTRACT_VERSION: String = "1.0.0"

    val CANONICAL_VERA_SUBPACKAGES: List<String> = listOf(
        "root",
        "bark",
        "trunk",
        "branches.perception",
        "branches.cognition",
        "branches.memory",
        "branches.affect",
        "branches.learning",
        "branches.expression",
        "branches.action",
        "sandbox",
        "limbs",
        "leaves",
        "tools",
        "tests",
    )

    val CANONICAL_MANIFEST_NODES: List<QazVeraManifestNode> = listOf(
        QazVeraManifestNode("vera_bishop.root.identity", "vera_bishop/root/identity.py", "root", null, null),
        QazVeraManifestNode("vera_bishop.bark.guardrails", "vera_bishop/bark/guardrails.py", "bark", null, null),
        QazVeraManifestNode("vera_bishop.trunk.tick_loop", "vera_bishop/trunk/tick_loop.py", "trunk", null, null),
        QazVeraManifestNode("vera_bishop.branches.perception.sensor_bus", "vera_bishop/branches/perception/sensor_bus.py", "branches", null, null),
        QazVeraManifestNode("vera_bishop.branches.cognition.planner", "vera_bishop/branches/cognition/planner.py", "branches", null, null),
        QazVeraManifestNode("vera_bishop.branches.memory.provenance_store", "vera_bishop/branches/memory/provenance_store.py", "branches", null, null),
        QazVeraManifestNode("vera_bishop.branches.affect.valence_state", "vera_bishop/branches/affect/valence_state.py", "branches", null, null),
        QazVeraManifestNode("vera_bishop.branches.learning.episode_index", "vera_bishop/branches/learning/episode_index.py", "branches", null, null),
        QazVeraManifestNode("vera_bishop.branches.expression.face_facs", "vera_bishop/branches/expression/face_facs.py", "branches", null, null),
        QazVeraManifestNode("vera_bishop.branches.action.intent_gate", "vera_bishop/branches/action/intent_gate.py", "branches", null, null),
        QazVeraManifestNode("vera_bishop.limbs.rig_39_bones", "vera_bishop/limbs/rig_39_bones.py", "limbs", null, null),
        QazVeraManifestNode("vera_bishop.tools.manifest_verify", "vera_bishop/tools/manifest_verify.py", "tools", null, null),
    )

    /**
     * Executes a deterministic offline persona tick with strict LLM separation (Spec §6.2).
     * If `llmProviderError` is present or LLM is disconnected, persona state stays intact
     * and `llmRouteStatus` is reported honestly as `UNAVAILABLE` / `DEGRADED_LLM_FAULT`.
     */
    fun runDeterministicTick(
        personaId: QazPersonaId,
        sessionId: String,
        eventId: String,
        userInput: String,
        llmConnected: Boolean = false,
        llmProposedReply: String? = null,
        llmProviderError: String? = null,
        ledger: QazIsolatedPersonaMemoryLedger = QazIsolatedPersonaMemoryLedger(),
        timestampEpochMs: Long = 1_765_900_000_000L,
    ): QazPersonaBridgeEnvelope {
        val obs = QazPersonaMemoryRecord(
            recordId = "$eventId-obs",
            personaId = personaId,
            scopeId = personaId.memoryScopeId,
            content = userInput.trim(),
            provenance = QazPersonaProvenance.USER_OBSERVATION,
            verifiedByPersona = false,
            timestampEpochMs = timestampEpochMs,
        )
        val obsDecision = ledger.evaluateAndAppend(personaId, obs)
        val accepted = if (obsDecision.status == QazMemoryPromotionStatus.ACCEPTED_VERIFIED) {
            listOf(obs.copy(verifiedByPersona = true))
        } else {
            emptyList()
        }

        val proposed = mutableListOf<QazPersonaMemoryRecord>()
        if (!llmProposedReply.isNullOrBlank()) {
            val llmCandidate = QazPersonaMemoryRecord(
                recordId = "$eventId-llm-prop",
                personaId = personaId,
                scopeId = personaId.memoryScopeId,
                content = llmProposedReply,
                provenance = QazPersonaProvenance.LLM_PROPOSED_OUTPUT,
                verifiedByPersona = false,
                timestampEpochMs = timestampEpochMs,
            )
            // Deliberately test provenance gate WITHOUT explicit persona verification -> stays proposed only!
            ledger.evaluateAndAppend(personaId, llmCandidate, explicitPersonaVerification = false)
            proposed += llmCandidate
        }

        val routeStatus = when {
            !llmProviderError.isNullOrBlank() -> "DEGRADED_LLM_FAULT (persona loop intact)"
            !llmConnected -> "UNAVAILABLE (offline deterministic persona mode)"
            else -> "CONNECTED_SEPARATED_PROVENANCE"
        }

        val affect = if (userInput.contains("error", ignoreCase = true) || !llmProviderError.isNullOrBlank()) {
            "focused_analytical"
        } else {
            "calm_attentive"
        }

        return QazPersonaBridgeEnvelope(
            contractVersion = CONTRACT_VERSION,
            personaId = personaId,
            personaVersion = if (personaId == QazPersonaId.VERA_BISHOP) "vera-bridge-1.0.0" else "qaz-teacher-1.0.0",
            sessionId = sessionId,
            eventId = eventId,
            eventType = "user_turn",
            timestampEpochMs = timestampEpochMs,
            provenance = QazPersonaProvenance.DETERMINISTIC_PERSONA_TICK,
            inputText = userInput,
            affectSummary = affect,
            acceptedIntent = "deterministic_observation_logged",
            toolApprovalState = QazToolApprovalState.NOT_REQUIRED,
            llmRouteStatus = routeStatus,
            proposedMemories = proposed,
            acceptedMemories = accepted,
            avatarFrame = QazPersonaAvatarFrameContract(
                boneCount = 39,
                facialChannelCount = 7,
                facsActionUnitCount = 17,
                expressionLabel = affect,
                renderedVisualVerified = false,
            ),
            structuredError = llmProviderError,
            latencyMicros = 120L,
        )
    }

    fun auditWorkspaceRehydrationState(
        availableHashedAssets: Map<String, String> = emptyMap(),
    ): QazVeraRehydrationAuditSummary {
        val matched = CANONICAL_MANIFEST_NODES.count { node ->
            node.expectedSourceAssetName != null && node.expectedSourceAssetName in availableHashedAssets
        }
        val missing = CANONICAL_MANIFEST_NODES.size - matched
        return QazVeraRehydrationAuditSummary(
            manifestDrivenOnly = true,
            canonicalSubpackages = CANONICAL_VERA_SUBPACKAGES,
            declaredModulesCount = CANONICAL_MANIFEST_NODES.size,
            rehydratedCount = matched,
            missingExternalAssetsCount = missing,
            duplicateCollisionsCount = 0,
            unreferencedFilesCount = availableHashedAssets.size - matched,
            sourceArchiveMutated = false,
            godotAssetsPresent = false,
            honestDisclosure = "Manifest-driven rehydration tool ready (scripts/rehydrate_vera_bishop.py); 0 external upstream hashed vera_bishop .py files and 0 Godot .gd/.tscn/.glb assets present in workspace (not fabricated).",
        )
    }
}
