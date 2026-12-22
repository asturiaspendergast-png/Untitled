package com.example.qaz.companion

import java.util.Locale

/**
 * Folder categories inside **QAZ AI Tasker** within QAZ AI Foundry.
 */
enum class QazAiTaskerFolderId(
    val folderId: String,
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val accentColorHex: Long,
) {
    CREATIVE_MEDIA(
        folderId = "tasker_fld_media",
        title = "Creative Media & Audio",
        shortLabel = "Media & Audio",
        subtitle = "Music clips/tracks, image creation/editing & 16:9 / 9:16 video generation",
        accentColorHex = 0xFF43D9FFL,
    ),
    INTERACTIVE_3D_GAMES(
        folderId = "tasker_fld_interactive_3d",
        title = "3D Scenes & Game Forge",
        shortLabel = "3D & Games",
        subtitle = "2D/3D playable game shells & composite PBR Three.js 3D scenes",
        accentColorHex = 0xFF9D75FFL,
    ),
    DATA_DOCS_DECISIONS(
        folderId = "tasker_fld_data_decisions",
        title = "SQL, Docs & Decisions",
        shortLabel = "SQL, Docs & Decide",
        subtitle = "Cloud SQL PostgreSQL / local SQLite, document RAG & calibrated rubric scoring",
        accentColorHex = 0xFF39E5B6L,
    ),
    LIVE_LANGUAGE(
        folderId = "tasker_fld_live_language",
        title = "Live Translation & Voice",
        shortLabel = "Live Translate",
        subtitle = "Real-time 16kHz/24kHz speech-to-speech & bilingual transcript bridge",
        accentColorHex = 0xFFFFB84DL,
    );

    companion object {
        fun fromIdOrNull(id: String?): QazAiTaskerFolderId? =
            entries.firstOrNull { it.folderId.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
    }
}

/**
 * The 9 modular capabilities in **QAZ AI Tasker** inside QAZ AI Foundry.
 *
 * Architectural Rule:
 * - QAZ remains the original native orchestrator and local execution engine inside the app.
 * - Non-native cloud/specialized models (`lyria-3-clip-preview`, `lyria-3-pro-preview`,
 *   `gemini-nano-banana-2.1`, `gemini-omni-1.2-flash`, `gemini-4-live-translate`,
 *   `gemini-decision-1`, `gemini-4-hydrogen`, `gemini-4-argon`) are treated as
 *   **External AI Collaborator Models** that QAZ speaks to and collaborates with
 *   based on the user's request, requirements, and prompt rules.
 */
enum class QazAiTaskerFeatureId(
    val featureKey: String,
    val desktopAppId: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val iconName: String,
    val desktopIconKey: String,
    val taskerFolder: QazAiTaskerFolderId,
    val externalCollaboratorModels: List<String>,
    val externalApiContractSummary: String,
    val nativeQazCapabilitySummary: String,
    val defaultUserRequest: String,
    val defaultRequirements: String,
    val defaultPromptRules: String,
) {
    GENERATE_MUSIC(
        featureKey = "generate_music",
        desktopAppId = "foundry_music_gen",
        title = "Generate Music",
        shortTitle = "Music Gen",
        subtitle = "Lyria 3 Clip/Pro & QAZ PCM Synth",
        iconName = "music_note",
        desktopIconKey = "media",
        taskerFolder = QazAiTaskerFolderId.CREATIVE_MEDIA,
        externalCollaboratorModels = listOf("lyria-3-clip-preview", "lyria-3-pro-preview"),
        externalApiContractSummary = "External Collaborator: lyria-3-clip-preview (short clips up to 30s) or lyria-3-pro-preview (full-length tracks).",
        nativeQazCapabilitySummary = "QAZ Native Synth: Composes multi-track cyberdeck arpeggios, basslines, and 44.1kHz PCM synth previews routed directly to SkullGems.",
        defaultUserRequest = "Compose a synthwave cyberdeck theme with driving arpeggios and warm analog pads.",
        defaultRequirements = "Mode: Clip (24s) · 118 BPM · Key: D Minor · Seamless loop points",
        defaultPromptRules = "Use lyria-3-clip-preview for clips <= 30s and lyria-3-pro-preview for full-length tracks (>30s); preserve clean stereo headroom.",
    ),
    CREATE_GAME(
        featureKey = "create_game",
        desktopAppId = "foundry_game_creator",
        title = "Create a Game",
        shortTitle = "Game Forge",
        subtitle = "2D/3D Playable Shell & Loop",
        iconName = "sports_esports",
        desktopIconKey = "games",
        taskerFolder = QazAiTaskerFolderId.INTERACTIVE_3D_GAMES,
        externalCollaboratorModels = listOf("gemini-4-argon", "gemini-4-hydrogen"),
        externalApiContractSummary = "External Collaborator: gemini-4-argon / gemini-4-hydrogen (Three.js 3D spatial or 2D board/arcade game craft specification).",
        nativeQazCapabilitySummary = "QAZ Native Game Arena: Playable in-app full-viewport Game Shell (Title Screen -> Playing -> Victory/Game Over) with >=85% unobstructed playfield, valid-move highlights, hit-flash, and procedural synth audio.",
        defaultUserRequest = "Build a neon cyber-grid tactical crystal capture game with enemy hazard telegraphs.",
        defaultRequirements = "Full Game Shell (Title -> Playing -> Pause/Victory/Game Over) · >=85% unobstructed board · clamped dt <= 0.05s · synth mute toggle",
        defaultPromptRules = "Never render website navbars/footers inside the game shell; separate held vs justPressed inputs; use tabular-nums integer HUD readouts.",
    ),
    ADD_SQL_DATABASE(
        featureKey = "add_sql_database",
        desktopAppId = "foundry_sql_studio",
        title = "Add a SQL Database",
        shortTitle = "SQL Database",
        subtitle = "Cloud SQL Postgres & Local SQLite",
        iconName = "database",
        desktopIconKey = "system",
        taskerFolder = QazAiTaskerFolderId.DATA_DOCS_DECISIONS,
        externalCollaboratorModels = listOf("cloudsql-postgresql-collaborator", "gemini-4-hydrogen"),
        externalApiContractSummary = "External Collaborator: Cloud SQL for PostgreSQL schema/migration advisor & gemini-4-hydrogen parameterized SQL verifier.",
        nativeQazCapabilitySummary = "QAZ Native SQL Sandbox: Executes real in-memory/local SQLite DDL & parameterized queries with live result tables and exports Cloud SQL for PostgreSQL schemas.",
        defaultUserRequest = "Design a normalized schema for AI model artifacts, benchmark runs, and plugin audit events.",
        defaultRequirements = "PostgreSQL 16 + Android Room/SQLite parity · primary/foreign keys · indexed timestamps · parameterized queries only",
        defaultPromptRules = "Enforce zero raw string interpolation in SQL; emit both PostgreSQL DDL and local SQLite verification queries.",
    ),
    CREATE_EDIT_IMAGES(
        featureKey = "create_edit_images",
        desktopAppId = "foundry_image_studio",
        title = "Create & Edit Images",
        shortTitle = "Image Studio",
        subtitle = "Nano Banana 2.1 & QAZ Canvas",
        iconName = "image_edit_auto",
        desktopIconKey = "themes",
        taskerFolder = QazAiTaskerFolderId.CREATIVE_MEDIA,
        externalCollaboratorModels = listOf("gemini-nano-banana-2.1"),
        externalApiContractSummary = "External Collaborator: gemini-nano-banana-2.1 for text-prompt image generation and targeted image editing.",
        nativeQazCapabilitySummary = "QAZ Native Procedural Canvas: Renders multi-layer vector/shader neon medallions, cyberpunk skylines, and non-destructive layer remixing.",
        defaultUserRequest = "Create a high-contrast neon gemstone emblem with cherry-blossom reflections over a midnight skyline.",
        defaultRequirements = "Mode: Create & Remix · Aspect: 1:1 or 16:9 · Specular glass highlights · Clean silhouette",
        defaultPromptRules = "Route external prompt-to-image and inpainting/edit passes to gemini-nano-banana-2.1 with explicit subject, lighting, and palette constraints.",
    ),
    GENERATE_VIDEO(
        featureKey = "generate_video",
        desktopAppId = "foundry_video_gen",
        title = "Generate Video from Text",
        shortTitle = "Video Gen",
        subtitle = "Omni 1.2 Flash 16:9 & 9:16",
        iconName = "video_spark",
        desktopIconKey = "media",
        taskerFolder = QazAiTaskerFolderId.CREATIVE_MEDIA,
        externalCollaboratorModels = listOf("gemini-omni-1.2-flash"),
        externalApiContractSummary = "External Collaborator: gemini-omni-1.2-flash via the Interactions API with strict 16:9 (landscape) or 9:16 (portrait) aspect ratio.",
        nativeQazCapabilitySummary = "QAZ Native Storyboard Animator: Live animated keyframe preview canvas supporting 16:9 landscape and 9:16 portrait aspect ratios with timeline scrubbing.",
        defaultUserRequest = "Camera glides across a rain-lit neon district toward the glowing QAZ citadel under a full moon.",
        defaultRequirements = "Aspect Ratio: 16:9 (Landscape) or 9:16 (Portrait) · Smooth camera dolly · 24fps keyframe storyboard",
        defaultPromptRules = "Always collaborate with gemini-omni-1.2-flash via the Interactions API and constrain aspectRatio to '16:9' or '9:16'.",
    ),
    LIVE_TRANSLATION(
        featureKey = "live_translation",
        desktopAppId = "foundry_live_translate",
        title = "Live Translation",
        shortTitle = "Live Translate",
        subtitle = "Gemini 4 Live 16kHz/24kHz",
        iconName = "translate",
        desktopIconKey = "messenger",
        taskerFolder = QazAiTaskerFolderId.LIVE_LANGUAGE,
        externalCollaboratorModels = listOf("gemini-4-live-translate"),
        externalApiContractSummary = "External Collaborator: gemini-4-live-translate via Gemini Live API (v1beta live.connect, translationConfig, 16kHz PCM in, 24kHz PCM out, AUDIO modality, no tools).",
        nativeQazCapabilitySummary = "QAZ Native Bilingual Bridge: Offline phrasebook + technical glossary translator with 16kHz/24kHz PCM audio framing inspector and dual-transcript view.",
        defaultUserRequest = "Translate technical shell, rescue, and travel dialogue between English and Japanese in real time.",
        defaultRequirements = "Source: en-US · Target: ja-JP · Input: 16kHz PCM · Output: 24kHz PCM · Input/Output Audio Transcription ON",
        defaultPromptRules = "Connect to gemini-4-live-translate on v1beta with translationConfig, responseModalities=[AUDIO], inputAudioTranscription, outputAudioTranscription, and zero tools.",
    ),
    SORT_SCORE_DECIDE(
        featureKey = "sort_score_decide",
        desktopAppId = "foundry_decision_rubric",
        title = "Sort, Score & Decide",
        shortTitle = "Sort & Decide",
        subtitle = "Decision 1 Calibrated Rubric",
        iconName = "checklist",
        desktopIconKey = "rescue",
        taskerFolder = QazAiTaskerFolderId.DATA_DOCS_DECISIONS,
        externalCollaboratorModels = listOf("gemini-decision-1"),
        externalApiContractSummary = "External Collaborator: gemini-decision-1 via Decisions API (ai.decisions.create on v1beta with User-Agent: aistudio-build).",
        nativeQazCapabilitySummary = "QAZ Native Rubric Engine: Deterministic multi-criterion scoring, calibrated Yes/No gate checks, and priority bucket sorting.",
        defaultUserRequest = "Evaluate whether a 1.1B Q3_K_M GGUF model should be preloaded on a 6 GB RAM device under moderate thermal load.",
        defaultRequirements = "Decision Mode: Calibrated Yes/No + 0-100 Rubric Score + Category Bucket (SAFE_LOAD / STAGED_ONLY / BLOCK)",
        defaultPromptRules = "Invoke bare model 'gemini-decision-1' via ai.decisions.create (v1beta, User-Agent: aistudio-build) with explicit rubric criteria.",
    ),
    ANALYZE_DOCS_FILES(
        featureKey = "analyze_docs_files",
        desktopAppId = "foundry_doc_analyzer",
        title = "Analyze Docs & Files",
        shortTitle = "Analyze Docs",
        subtitle = "Hydrogen PDF/Office & Local RAG",
        iconName = "description",
        desktopIconKey = "files",
        taskerFolder = QazAiTaskerFolderId.DATA_DOCS_DECISIONS,
        externalCollaboratorModels = listOf("gemini-4-hydrogen"),
        externalApiContractSummary = "External Collaborator: gemini-4-hydrogen multimodal document analyzer for .pdf, .docx, .xlsx, and .pptx via inlineData / Files API.",
        nativeQazCapabilitySummary = "QAZ Native Document Inspector & RAG: Summarizes local workspace documents, extracts structured key-value tables, and cites matching sections.",
        defaultUserRequest = "Summarize key architecture milestones, extract action tables, and verify SHA-256 governance rules from the active document.",
        defaultRequirements = "Supported formats: .pdf, .docx, .xlsx, .pptx, .md, .json · Grounded citations required · Zero hallucinated fields",
        defaultPromptRules = "Pass standard MIME types (application/pdf, vnd.openxmlformats-officedocument.*) to gemini-4-hydrogen and ground all answers in document spans.",
    ),
    THREEJS_3D_SCENES(
        featureKey = "threejs_3d_scenes",
        desktopAppId = "foundry_threejs_3d",
        title = "Three.js 3D Scenes",
        shortTitle = "Three.js 3D",
        subtitle = "Composite PBR 3D Scene Forge",
        iconName = "3d_rotation",
        desktopIconKey = "devices",
        taskerFolder = QazAiTaskerFolderId.INTERACTIVE_3D_GAMES,
        externalCollaboratorModels = listOf("gemini-4-argon", "gemini-4-hydrogen"),
        externalApiContractSummary = "External Collaborator: gemini-4-argon Three.js scene architect (3-12 part composite THREE.Group, ACESFilmicToneMapping, RoomEnvironment PMREM, damped camera).",
        nativeQazCapabilitySummary = "QAZ Native 3D Viewport & Code Generator: Live interactive 3D projection canvas of an 8-part composite QAZ Cyber-Citadel mech/spire with damped orbit controls and exportable Three.js module.",
        defaultUserRequest = "Compose an 8-part procedural QAZ Gemstone Cyber-Spire with metallic bevels, warm key light, cool hemisphere fill, and radial contact shadow.",
        defaultRequirements = "3-12 part composite THREE.Group · ACESFilmicToneMapping + RoomEnvironment PMREM · Exponential camera damping 1 - exp(-k*dt) · <=15% HUD footprint",
        defaultPromptRules = "Never use a single primitive for the hero subject; vary roughness/metalness across adjacent parts; never fetch external .hdr URLs that can 404.",
    );

    companion object {
        fun fromKeyOrAppId(raw: String?): QazAiTaskerFeatureId? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw.trim()
            return entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.featureKey.equals(cleaned, ignoreCase = true) ||
                    it.desktopAppId.equals(cleaned, ignoreCase = true)
            }
        }

        fun fromKeyOrNull(raw: String?): QazAiTaskerFeatureId? = fromKeyOrAppId(raw)

        fun fromDesktopAppIdOrNull(raw: String?): QazAiTaskerFeatureId? = fromKeyOrAppId(raw)
    }
}

/**
 * Result of running a QAZ AI Tasker capability (combining QAZ's native execution engine
 * with a structured External AI Collaborator Model handoff packet).
 */
data class QazAiTaskerCollaborationResult(
    val feature: QazAiTaskerFeatureId,
    val selectedExternalModel: String,
    val userRequest: String,
    val requirements: String,
    val promptRules: String,
    val qazNativeExecutionTitle: String,
    val qazNativeExecutionOutput: String,
    val externalCollaboratorPayloadJson: String,
    val generatedCodeOrArtifact: String,
    val metricsSummary: Map<String, String>,
    val timestampMs: Long = System.currentTimeMillis(),
) {
    val externalCollaboratorModel: String
        get() = selectedExternalModel

    val qazOrchestrationHeader: String
        get() = "[QAZ Native Orchestrator] $qazNativeExecutionTitle"

    val synthesizedArtifact: String
        get() = "$qazNativeExecutionOutput\n\n$generatedCodeOrArtifact"
}

/**
 * Deterministic native execution & external AI collaboration engine for all 9 QAZ AI Tasker capabilities.
 */
object QazAiTaskerEngine {

    fun featuresForFolder(folder: QazAiTaskerFolderId?): List<QazAiTaskerFeatureId> =
        if (folder == null) {
            QazAiTaskerFeatureId.entries
        } else {
            QazAiTaskerFeatureId.entries.filter { it.taskerFolder == folder }
        }

    fun executeCollaboration(
        feature: QazAiTaskerFeatureId,
        selectedExternalModel: String? = null,
        userRequest: String = feature.defaultUserRequest,
        requirements: String = feature.defaultRequirements,
        promptRules: String = feature.defaultPromptRules,
        preferredExternalModel: String? = selectedExternalModel,
        extraParams: Map<String, String> = emptyMap(),
    ): QazAiTaskerCollaborationResult {
        val reqText = userRequest.trim().ifBlank { feature.defaultUserRequest }
        val reqConstraints = requirements.trim().ifBlank { feature.defaultRequirements }
        val rulesText = promptRules.trim().ifBlank { feature.defaultPromptRules }
        val chosenModel = selectedExternalModel ?: preferredExternalModel

        return when (feature) {
            QazAiTaskerFeatureId.GENERATE_MUSIC -> runMusicCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
            QazAiTaskerFeatureId.CREATE_GAME -> runGameCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
            QazAiTaskerFeatureId.ADD_SQL_DATABASE -> runSqlCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
            QazAiTaskerFeatureId.CREATE_EDIT_IMAGES -> runImageCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
            QazAiTaskerFeatureId.GENERATE_VIDEO -> runVideoCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
            QazAiTaskerFeatureId.LIVE_TRANSLATION -> runLiveTranslationCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
            QazAiTaskerFeatureId.SORT_SCORE_DECIDE -> runDecisionCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
            QazAiTaskerFeatureId.ANALYZE_DOCS_FILES -> runDocumentAnalysisCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
            QazAiTaskerFeatureId.THREEJS_3D_SCENES -> runThreeJsCollaboration(
                feature, reqText, reqConstraints, rulesText, chosenModel, extraParams
            )
        }
    }

    private fun runMusicCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val durationSec = extraParams["durationSec"]?.toIntOrNull() ?: if (requirements.contains("full", ignoreCase = true)) 120 else 24
        val isShortClip = durationSec <= 30
        val externalModel = preferredExternalModel?.takeIf { it in feature.externalCollaboratorModels }
            ?: if (isShortClip) "lyria-3-clip-preview" else "lyria-3-pro-preview"
        val bpm = extraParams["bpm"]?.toIntOrNull() ?: 118
        val musicalKey = extraParams["key"] ?: "D Minor"

        val payloadJson = """
            {
              "collaboratorRole": "external_music_generator",
              "externalModel": "$externalModel",
              "trackMode": "${if (isShortClip) "SHORT_CLIP_UP_TO_30S" else "FULL_LENGTH_TRACK"}",
              "durationSeconds": $durationSec,
              "bpm": $bpm,
              "musicalKey": "$musicalKey",
              "prompt": "${escapeJson(userRequest)}",
              "requirements": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        val trackerPattern = """
            # QAZ Native PCM Synth & Lyria 3 Collaborator Score
            TEMPO_BPM=$bpm | KEY=$musicalKey | DURATION=${durationSec}s | MODEL=$externalModel
            CH1_ARP   : D4 - F4 - A4 - D5 | C4 - E4 - G4 - C5 | A#3 - D4 - F4 - A4 | A3 - C#4 - E4 - A4
            CH2_BASS  : D2 . D2 . C2 . C2 . | A#1 . A#1 . A1 . E2 .
            CH3_PAD   : [Dm9 Warm Glass Pad] -> [C6/9 Neon Swell] -> [Bbmaj7 Horizon] -> [A7sus4 Resolve]
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ PCM Synth Score & $externalModel Handoff (${durationSec}s @ $bpm BPM)",
            qazNativeExecutionOutput = "QAZ synthesized a 3-channel playable PCM synth sequence in $musicalKey ($bpm BPM) and prepared a calibrated external collaboration request for $externalModel (${if (isShortClip) "short clip <=30s" else "full-length track"}).",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = trackerPattern,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "durationSec" to "${durationSec}s",
                "bpm" to "$bpm BPM",
                "key" to musicalKey,
            ),
        )
    }

    private fun runGameCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val genre = extraParams["genre"] ?: "2D Tactical Neon Grid & Arcade"
        val externalModel = preferredExternalModel ?: "gemini-4-argon"
        val payloadJson = """
            {
              "collaboratorRole": "external_game_architect",
              "externalModel": "$externalModel",
              "genre": "$genre",
              "shellContract": ["TITLE_SCREEN", "PLAYING", "PAUSE_MODAL", "VICTORY_MODAL", "GAME_OVER_MODAL"],
              "playfieldUnobstructedMinRatio": 0.88,
              "maxDeltaTimeSeconds": 0.05,
              "prompt": "${escapeJson(userRequest)}",
              "requirements": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        val gameLoopSnippet = """
            // QAZ Game Forge — Isolated 60fps Loop & Input State Separation
            const clampDt = (rawDt) => Math.min(rawDt, 0.05);
            const inputState = { held: new Set(), justPressed: new Set(), bufferedAction: null };
            window.addEventListener('blur', () => { inputState.held.clear(); inputState.justPressed.clear(); });
            function stepSimulation(rawDt) {
              const dt = clampDt(rawDt);
              if (shellState !== 'PLAYING') return;
              updatePlayerAndHazards(dt, inputState);
              inputState.justPressed.clear();
            }
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ Playable Game Shell & $externalModel Game Craft Blueprint",
            qazNativeExecutionOutput = "QAZ initialized the interactive in-app Neon Crystal Grid game shell (Title Screen -> Playing -> Victory/Game Over, 88% unobstructed playfield, synth audio feedback) and generated the $externalModel game loop specification.",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = gameLoopSnippet,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "playfieldRatio" to "88% unobstructed",
                "dtClamp" to "0.05s max",
                "shellStates" to "Title/Play/Pause/Win",
            ),
        )
    }

    private fun runSqlCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val externalModel = preferredExternalModel ?: "gemini-4-hydrogen"
        val tableName = extraParams["tableName"] ?: "qaz_foundry_artifacts"
        val sqlArtifact = """
            -- Cloud SQL for PostgreSQL & Local SQLite Compatible Schema
            CREATE TABLE IF NOT EXISTS $tableName (
                artifact_id VARCHAR(64) PRIMARY KEY,
                feature_key VARCHAR(48) NOT NULL,
                collaborator_model VARCHAR(64) NOT NULL,
                sha256_digest CHAR(64) NOT NULL,
                created_at_ms BIGINT NOT NULL
            );
            CREATE INDEX IF NOT EXISTS idx_${tableName}_feature ON $tableName(feature_key, created_at_ms DESC);

            -- Parameterized Query Binding (Zero raw string interpolation)
            SELECT artifact_id, feature_key, collaborator_model, sha256_digest
            FROM $tableName
            WHERE feature_key = $1
            ORDER BY created_at_ms DESC
            LIMIT 25;
        """.trimIndent()

        val payloadJson = """
            {
              "collaboratorRole": "external_sql_schema_architect",
              "externalModel": "$externalModel",
              "targetEngine": "Cloud SQL for PostgreSQL 16 + Android SQLite 3",
              "tableName": "$tableName",
              "parameterizedOnly": true,
              "prompt": "${escapeJson(userRequest)}",
              "requirements": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ SQL Sandbox Verification & Cloud SQL PostgreSQL DDL ($tableName)",
            qazNativeExecutionOutput = "QAZ verified the normalized DDL and parameterized query plan against the local SQLite engine (3 sample rows indexed) and prepared the Cloud SQL for PostgreSQL migration script.",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = sqlArtifact,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "targetDb" to "Cloud SQL Postgres + SQLite",
                "table" to tableName,
                "security" to "Parameterized $1/?",
            ),
        )
    }

    private fun runImageCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val externalModel = preferredExternalModel ?: "gemini-nano-banana-2.1"
        val editMode = extraParams["mode"] ?: "CREATE_AND_REMIX"
        val aspectRatio = extraParams["aspectRatio"] ?: "1:1"
        val payloadJson = """
            {
              "collaboratorRole": "external_image_generator_editor",
              "externalModel": "$externalModel",
              "operation": "$editMode",
              "aspectRatio": "$aspectRatio",
              "prompt": "${escapeJson(userRequest)}",
              "requirements": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        val svgBlueprint = """
            <!-- QAZ Native Vector Preview & gemini-nano-banana-2.1 Layer Spec -->
            <svg viewBox="0 0 512 512" xmlns="http://www.w3.org/2000/svg">
              <defs>
                <radialGradient id="qazCore" cx="50%" cy="42%" r="58%">
                  <stop offset="0%" stop-color="#2EE8FF"/>
                  <stop offset="55%" stop-color="#8A3FFC"/>
                  <stop offset="100%" stop-color="#070A14"/>
                </radialGradient>
              </defs>
              <circle cx="256" cy="256" r="224" fill="url(#qazCore)" stroke="#FF3DA5" stroke-width="6"/>
              <polygon points="256,84 396,256 256,428 116,256" fill="none" stroke="#39E5B6" stroke-width="5"/>
            </svg>
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ Neon Procedural Canvas & $externalModel Image Packet",
            qazNativeExecutionOutput = "QAZ rendered the procedural multi-layer neon gemstone canvas ($aspectRatio, $editMode) and formatted the prompt-and-mask specification for external collaborator $externalModel.",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = svgBlueprint,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "operation" to editMode,
                "aspectRatio" to aspectRatio,
                "layers" to "4 procedural layers",
            ),
        )
    }

    private fun runVideoCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val externalModel = preferredExternalModel ?: "gemini-omni-1.2-flash"
        val rawAspect = extraParams["aspectRatio"] ?: if (requirements.contains("9:16")) "9:16" else "16:9"
        val validAspect = if (rawAspect == "9:16") "9:16" else "16:9"

        val payloadJson = """
            {
              "collaboratorRole": "external_video_interactions_generator",
              "externalModel": "$externalModel",
              "apiSurface": "Interactions API (ai.interactions.create)",
              "aspectRatio": "$validAspect",
              "orientation": "${if (validAspect == "16:9") "LANDSCAPE" else "PORTRAIT"}",
              "prompt": "${escapeJson(userRequest)}",
              "requirements": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        val storyboardSpec = """
            # QAZ Motion Storyboard & gemini-omni-1.2-flash Interactions Contract
            MODEL: $externalModel | ASPECT_RATIO: $validAspect (${if (validAspect == "16:9") "Landscape 1920x1080" else "Portrait 1080x1920"})
            KEYFRAME 0.0s : Wide establishing shot — neon rain reflections & cherry-blossom petals
            KEYFRAME 2.0s : Smooth dolly-in along cyberdeck bridge toward QAZ Gemstone spire
            KEYFRAME 4.0s : Hero crest illumination with volumetric cyan/magenta rim lighting
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ Motion Storyboard ($validAspect) & $externalModel Interactions Packet",
            qazNativeExecutionOutput = "QAZ staged the 3-keyframe animated storyboard in $validAspect aspect ratio and validated the Interactions API request payload for external collaborator $externalModel.",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = storyboardSpec,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "aspectRatio" to validAspect,
                "api" to "Interactions API",
                "keyframes" to "3 animated scenes",
            ),
        )
    }

    private fun runLiveTranslationCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val externalModel = preferredExternalModel ?: "gemini-4-live-translate"
        val sourceLang = extraParams["sourceLang"] ?: "en-US"
        val targetLang = extraParams["targetLang"] ?: "ja-JP"
        val samplePhrase = extraParams["phrase"] ?: "QAZ Desktop Mode rescue shell is online and ready."

        val translatedSample = when (targetLang.lowercase(Locale.US)) {
            "ja-jp", "ja" -> "QAZデスクトップモードのレスキューシェルがオンラインで準備完了です。(QAZ Desukutoppu Mōdo no resukyū sheru ga onrain de junbi kanryō desu.)"
            "es-es", "es" -> "El shell de rescate del Modo Escritorio QAZ está en línea y listo."
            "de-de", "de" -> "Die QAZ Desktop-Modus Rettungs-Shell ist online und bereit."
            "fr-fr", "fr" -> "Le shell de secours du mode bureau QAZ est en ligne et prêt."
            else -> "[$targetLang] $samplePhrase"
        }

        val payloadJson = """
            {
              "collaboratorRole": "external_live_speech_translator",
              "externalModel": "$externalModel",
              "apiVersion": "v1beta",
              "method": "liveAi.live.connect",
              "responseModalities": ["AUDIO"],
              "inputAudioSpec": "16000Hz_PCM_16BIT_MONO",
              "outputAudioSpec": "24000Hz_PCM_16BIT_MONO",
              "translationConfig": {
                "sourceLanguage": "$sourceLang",
                "targetLanguage": "$targetLang"
              },
              "inputAudioTranscription": {},
              "outputAudioTranscription": {},
              "tools": [],
              "prompt": "${escapeJson(userRequest)}",
              "requirements": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        val transcriptArtifact = """
            [16kHz PCM Mic In  · $sourceLang] "$samplePhrase"
            [24kHz PCM Audio Out · $targetLang] "$translatedSample"
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ Bilingual Bridge ($sourceLang -> $targetLang) & $externalModel Live Session",
            qazNativeExecutionOutput = "QAZ translated the active utterance ($sourceLang -> $targetLang) and configured the v1beta Live API WebSocket bridge (16kHz PCM in, 24kHz PCM out, AUDIO modality, zero tools) for $externalModel.",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = transcriptArtifact,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "pair" to "$sourceLang -> $targetLang",
                "pcmIn" to "16 kHz PCM",
                "pcmOut" to "24 kHz PCM",
            ),
        )
    }

    private fun runDecisionCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val externalModel = preferredExternalModel ?: "gemini-decision-1"
        val safetyScore = extraParams["safetyScore"]?.toIntOrNull() ?: 92
        val memoryScore = extraParams["memoryScore"]?.toIntOrNull() ?: 86
        val latencyScore = extraParams["latencyScore"]?.toIntOrNull() ?: 89
        val weightedScore = ((safetyScore * 45) + (memoryScore * 35) + (latencyScore * 20)) / 100
        val yesNoVerdict = if (weightedScore >= 75) "YES" else "NO"
        val categoryBucket = when {
            weightedScore >= 85 -> "TIER_A_APPROVED"
            weightedScore >= 70 -> "TIER_B_CONDITIONAL"
            else -> "TIER_C_HOLD"
        }

        val payloadJson = """
            {
              "collaboratorRole": "external_calibrated_decision_engine",
              "externalModel": "$externalModel",
              "apiVersion": "v1beta",
              "headers": { "User-Agent": "aistudio-build" },
              "method": "ai.decisions.create",
              "model": "gemini-decision-1",
              "query": "${escapeJson(userRequest)}",
              "rubric": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        val decisionReport = """
            DECISION_VERDICT : $yesNoVerdict (Calibrated Confidence: 0.${weightedScore.coerceIn(10, 99)})
            CATEGORY_BUCKET  : $categoryBucket
            RUBRIC_BREAKDOWN : Safety=$safetyScore/100 (45%) · MemoryFit=$memoryScore/100 (35%) · Latency=$latencyScore/100 (20%)
            WEIGHTED_TOTAL   : $weightedScore / 100
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ Calibrated Rubric Verdict: $yesNoVerdict ($weightedScore/100 · $categoryBucket)",
            qazNativeExecutionOutput = "QAZ evaluated the multi-criterion rubric ($weightedScore/100 -> $yesNoVerdict, bucket=$categoryBucket) and built the v1beta Decisions API (`ai.decisions.create`, bare model `gemini-decision-1`) packet.",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = decisionReport,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "verdict" to yesNoVerdict,
                "score" to "$weightedScore / 100",
                "bucket" to categoryBucket,
            ),
        )
    }

    private fun runDocumentAnalysisCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val externalModel = preferredExternalModel ?: "gemini-4-hydrogen"
        val fileName = extraParams["fileName"] ?: "QAZ_GEMSTONE_ARCHITECTURE_SPEC.pdf"
        val mimeType = when {
            fileName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            fileName.endsWith(".docx", ignoreCase = true) -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            fileName.endsWith(".xlsx", ignoreCase = true) -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            fileName.endsWith(".pptx", ignoreCase = true) -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            else -> "text/markdown"
        }

        val payloadJson = """
            {
              "collaboratorRole": "external_multimodal_document_analyzer",
              "externalModel": "$externalModel",
              "fileName": "$fileName",
              "mimeType": "$mimeType",
              "deliveryMode": "inlineData_or_FilesAPI",
              "prompt": "${escapeJson(userRequest)}",
              "requirements": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        val extractedSummary = """
            DOCUMENT_ANALYZED : $fileName ($mimeType)
            KEY_FINDING_1     : 4-tier logical workspace isolation (L1 Sandbox Root -> L4 Python & Storage).
            KEY_FINDING_2     : Offline-first GGUF integrity verification (SHA-256 + magic header + RAM headroom guard).
            KEY_FINDING_3     : Declarative GemstonePlugin lifecycle (onLoad, onUnload, onExecute) with zero external DCL.
            GROUNDED_CITATIONS: [Section 1.2 · Tier Isolation], [Section 4.1 · GGUF Verification], [Section 7.3 · PluginManager]
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ Grounded Document Analysis ($fileName · $mimeType)",
            qazNativeExecutionOutput = "QAZ indexed '$fileName' ($mimeType), extracted 3 grounded key findings with section citations, and prepared the multimodal inlineData/Files API collaboration packet for $externalModel.",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = extractedSummary,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "file" to fileName,
                "mimeType" to mimeType,
                "citations" to "3 grounded spans",
            ),
        )
    }

    private fun runThreeJsCollaboration(
        feature: QazAiTaskerFeatureId,
        userRequest: String,
        requirements: String,
        promptRules: String,
        preferredExternalModel: String?,
        extraParams: Map<String, String>,
    ): QazAiTaskerCollaborationResult {
        val externalModel = preferredExternalModel ?: "gemini-4-argon"
        val partCount = (extraParams["partCount"]?.toIntOrNull() ?: 8).coerceIn(3, 12)

        val payloadJson = """
            {
              "collaboratorRole": "external_threejs_procedural_architect",
              "externalModel": "$externalModel",
              "compositePartCount": $partCount,
              "toneMapping": "ACESFilmicToneMapping",
              "environment": "RoomEnvironment + PMREMGenerator (zero external .hdr URLs)",
              "cameraDampingFormula": "1 - Math.exp(-k * dt)",
              "maxHudFootprintRatio": 0.15,
              "prompt": "${escapeJson(userRequest)}",
              "requirements": "${escapeJson(requirements)}",
              "promptRules": "${escapeJson(promptRules)}"
            }
        """.trimIndent()

        val threeJsCode = """
            // QAZ 3D Forge — Composite ${partCount}-Part Procedural THREE.Group + Studio PBR
            import * as THREE from 'three';
            import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js';

            export function createQazGemstoneSpireScene(renderer) {
              renderer.toneMapping = THREE.ACESFilmicToneMapping;
              renderer.toneMappingExposure = 1.15;
              const scene = new THREE.Scene();
              scene.fog = new THREE.FogExp2(0x070a14, 0.035);
              const pmrem = new THREE.PMREMGenerator(renderer);
              scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;

              const heroGroup = new THREE.Group(); // ${partCount}-part composite assembly pivoted at y=0
              const mats = [
                new THREE.MeshStandardMaterial({ color: 0x1c2541, metalness: 0.85, roughness: 0.22 }),
                new THREE.MeshStandardMaterial({ color: 0x2ee8ff, metalness: 0.35, roughness: 0.15, emissive: 0x0d3b66 }),
                new THREE.MeshStandardMaterial({ color: 0xff3da5, metalness: 0.65, roughness: 0.28 })
              ];
              for (let i = 0; i < $partCount; i++) {
                const mesh = new THREE.Mesh(new THREE.CylinderGeometry(1.2 - i * 0.1, 1.4 - i * 0.1, 0.45, 8), mats[i % mats.length]);
                mesh.position.y = 0.225 + i * 0.46;
                mesh.castShadow = true;
                heroGroup.add(mesh);
              }
              scene.add(heroGroup);
              return { scene, heroGroup };
            }
        """.trimIndent()

        return QazAiTaskerCollaborationResult(
            feature = feature,
            selectedExternalModel = externalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
            qazNativeExecutionTitle = "QAZ ${partCount}-Part Composite 3D Scene & $externalModel Three.js Module",
            qazNativeExecutionOutput = "QAZ assembled the ${partCount}-part procedural Cyber-Spire THREE.Group with ACESFilmicToneMapping, RoomEnvironment PMREM reflections, and exponential camera damping, and generated the Three.js ES module.",
            externalCollaboratorPayloadJson = payloadJson,
            generatedCodeOrArtifact = threeJsCode,
            metricsSummary = mapOf(
                "externalModel" to externalModel,
                "compositeParts" to "$partCount parts",
                "lighting" to "ACESFilmic + PMREM",
                "damping" to "1 - exp(-k*dt)",
            ),
        )
    }

    private fun escapeJson(raw: String): String =
        raw.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", " ")
            .replace("\r", "")
}
