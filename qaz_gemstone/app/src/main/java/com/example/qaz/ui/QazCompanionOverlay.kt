package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import com.example.R
import androidx.compose.material.icons.filled.Archive
import com.example.qaz.engines.QazAnimePersonaTarget
import com.example.qaz.engines.QazAvatarEyesCatalog
import com.example.qaz.engines.QazAvatarVisualStore
import com.example.qaz.companion.CompanionMood
import com.example.qaz.companion.ModelRegistryFilter
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionRegressionSuite
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazInferenceRuntimeMode
import com.example.qaz.companion.QazPersonaCatalog
import com.example.qaz.companion.QazRuntimeCapabilityMatrix
import com.example.qaz.companion.TelemetryContextPolicy
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.messenger.CompanionSystemState
import com.example.qaz.messenger.QazCompanionExpressionMapper
import com.example.qaz.messenger.QazStickerWorkspaceState
import com.example.qaz.messenger.StickerAnimationState
import com.example.qaz.messenger.StickerIntensityPreset
import com.example.qaz.messenger.StickerSpeedPreset
import com.example.qaz.model.IsolationTier
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg


/**
 * QAZ Desktop Companion NPC & Offline Local AI LLM Import Bridge Screen.
 * Lets operators inspect & import .gguf / .ggml / .tflite / .task / .onnx / .safetensors / .json models locally via SAF
 * with fast sampled fingerprinting (no multi-GB UI/thread hang) + 127.0.0.1 loopback bridge probe.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazCompanionScreen(
    companionState: QazCompanionUiState,
    onSendPrompt: (String) -> Unit = {},
    onPickOfflineModel: () -> Unit = {},
    onClearOfflineModel: () -> Unit = {},
    onTestLocalBridge: () -> Unit = {},
    onDismissImportError: () -> Unit = {},
    onUpdateLocalServerUrl: (String) -> Unit = {},
    onToggleSystemAwareness: () -> Unit = {},
    onScanWorkspaceModels: () -> Unit = {},
    onCreateStarterPersona: () -> Unit = {},
    onBindWorkspaceModel: (String) -> Unit = {},
    onSaveCustomRule: (String, String, String) -> Unit = { _, _, _ -> },
    onClearChat: () -> Unit = {},
    modifier: Modifier = Modifier,
    onExportChat: () -> Unit = {},
    onSwitchModel: (OfflineLlmManifest) -> Unit = {},
    onRemoveRegistryModel: (OfflineLlmManifest) -> Unit = {},
    onStageModelToTier4: () -> Unit = {},
    onVerifyModelAccess: () -> Unit = {},
    onSelectLoopbackModel: (String) -> Unit = {},
    stickerState: QazStickerWorkspaceState = QazStickerWorkspaceState(),
    companionSystemState: CompanionSystemState = CompanionSystemState.NOMINAL,
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    onOverrideCompanionMood: (CompanionMood?) -> Unit = {},
    onTriggerCompanionExpression: (CompanionMood, String) -> Unit = { _, _ -> },
    onPlayStickerSound: (QazSoundEffect?) -> Unit = {},
    onToggleFavoriteSticker: (String) -> Unit = {},
    onCycleStickerSpeed: (String) -> Unit = {},
    onCycleStickerIntensity: (String) -> Unit = {},
    onAutoScanDrivers: () -> Unit = {},
    onRunBridgeSelfTest: () -> Unit = {},
    onRunStartupSelfTest: () -> Unit = {},
    onUpdateInferenceConfig: (QazInferenceConfig) -> Unit = {},
    onCopySetupCommand: (String, String) -> Unit = { _, _ -> },
    onLoadRuntime: () -> Unit = {},
    onUnloadRuntime: () -> Unit = {},
    onCancelGeneration: () -> Unit = {},
    onCancelStaging: () -> Unit = {},
    onRecheckIntegrity: () -> Unit = {},
    onSelectPersona: (String) -> Unit = {},
    onUpdateTelemetryPolicy: (TelemetryContextPolicy) -> Unit = {},
    onToggleAutoUnload: () -> Unit = {},
    onToggleRetainHistory: () -> Unit = {},
    onToggleLogPrompts: () -> Unit = {},
    onClearInferenceLogs: () -> Unit = {},
    onToggleThermalOverride: () -> Unit = {},
    onAcceptLicense: () -> Unit = {},
    onSelectRegistryFilter: (ModelRegistryFilter) -> Unit = {},
    onToggleArchiveModel: (OfflineLlmManifest) -> Unit = {},
    onRefreshLocalDocs: () -> Unit = {},
    onToggleLocalDoc: (String) -> Unit = {},
    onSelectRuntimeMode: (QazInferenceRuntimeMode) -> Unit = {},
    strictOfflineOnlyMode: Boolean = true,
    onRefreshFoundry: () -> Unit = {},
    onStartFoundryDownload: (com.example.qaz.companion.StarterModelEntry, Boolean) -> Unit = { _, _ -> },
    onCancelFoundryDownload: (String) -> Unit = {},
    onExportRegistryModel: (OfflineLlmManifest) -> Unit = {},
    onRemoveFoundryModel: (OfflineLlmManifest) -> Unit = onRemoveRegistryModel,
    onResetSafePreset: () -> Unit = {},
    onRunBenchmark: () -> Unit = {},
    onSelectTaskerFeature: (com.example.qaz.companion.QazAiTaskerFeatureId) -> Unit = {},
    onSelectTaskerFolder: (com.example.qaz.companion.QazAiTaskerFolderId?) -> Unit = {},
    onExecuteTaskerCollaboration: (
        com.example.qaz.companion.QazAiTaskerFeatureId,
        String,
        String,
        String,
        String,
    ) -> Unit = { _, _, _, _, _ -> },
    activeTier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
    deviceSnapshot: DeviceSnapshot? = null,
    availableRamBytes: Long? = null,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var showEmoticons by rememberSaveable { mutableStateOf(false) }
    var serverUrlDraft by rememberSaveable(companionState.localServerUrl) { mutableStateOf(companionState.localServerUrl) }
    var ruleBuilderExpanded by rememberSaveable { mutableStateOf(false) }
    var foundryExpanded by rememberSaveable(companionState.taskerAutoExpandFoundry, companionState.activeTaskerFeature) {
        mutableStateOf(companionState.taskerAutoExpandFoundry)
    }
    var driverPanelExpanded by rememberSaveable { mutableStateOf(false) }
    var runtimeSuiteExpanded by rememberSaveable { mutableStateOf(false) }
    var era2AiLabExpanded by rememberSaveable { mutableStateOf(false) }
    var licenseDialogOpen by remember { mutableStateOf(false) }
    var ruleMatchInput by rememberSaveable { mutableStateOf("") }
    var ruleReplyInput by rememberSaveable { mutableStateOf("") }
    var systemPromptInput by rememberSaveable(companionState.customSystemPrompt) {
        mutableStateOf(companionState.customSystemPrompt)
    }
    var chatSearchOpen by rememberSaveable { mutableStateOf(false) }
    var chatSearchQuery by rememberSaveable { mutableStateOf("") }
    var inspectDialogOpen by remember { mutableStateOf(false) }
    var expectedShaInput by remember { mutableStateOf("") }
    var avatarVisualStudioExpanded by rememberSaveable { mutableStateOf(false) }
    var workspaceContextExpanded by rememberSaveable { mutableStateOf(false) }
    var toolBrokerExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("qaz_companion_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Companion Header Card
        val companionCtx = LocalContext.current
        LaunchedEffect(Unit) { QazAvatarVisualStore.hydrateIfNeeded(companionCtx) }
        val avatarVisualState by QazAvatarVisualStore.state.collectAsState()
        val companionAtlasState by com.example.qaz.modular.QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.collectAsState()
        val companionStyleBitmap = remember(companionAtlasState.selectedMascotStyleAssetId) {
            com.example.qaz.modular.QazIconAtlasPackCoordinator.decodeCroppedIconById(
                context = companionCtx,
                assetId = companionAtlasState.selectedMascotStyleAssetId,
                outputSizePx = 128,
            )
        }
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, QazMagenta.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(2.dp, Brush.linearGradient(listOf(QazCyan, QazMagenta))),
                        modifier = Modifier.size(58.dp),
                    ) {
                        if (companionStyleBitmap != null) {
                            Image(
                                bitmap = companionStyleBitmap.asImageBitmap(),
                                contentDescription = "QAZ Desktop Companion Portrait (${companionAtlasState.selectedMascotStyleName})",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.qaz_companion_avatar),
                                contentDescription = "QAZ Desktop Companion Portrait",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("QAZ Companion NPC", style = MaterialTheme.typography.titleMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                            Surface(
                                color = QazMagenta.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = "${companionAtlasState.selectedMascotStyleName} · ${companionAtlasState.activeMoodExpressionName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazMagenta,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = companionState.statusBanner,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    QazLiveAnimeEyeBadge(
                        cell = avatarVisualState.qazEye,
                        personaLabel = "QAZ",
                        accentColor = QazCyan,
                        animateBlink = avatarVisualState.blinkAnimationEnabled,
                        width = 60.dp,
                        height = 48.dp,
                        modifier = Modifier.testTag("companion_header_qaz_eye_badge"),
                        onClick = { avatarVisualStudioExpanded = !avatarVisualStudioExpanded },
                    )
                    QazAtlasDrawnMoodEmblemAvatar(
                        expressionName = companionAtlasState.activeMoodExpressionName,
                        mascotStyleName = companionAtlasState.selectedMascotStyleName,
                        size = 44.dp,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = if (companionState.includeSystemAwareness) QazEmerald.copy(alpha = 0.16f) else QazSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (companionState.includeSystemAwareness) QazEmerald else QazCyan.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable(onClick = onToggleSystemAwareness)
                            .testTag("companion_awareness_toggle"),
                    ) {
                        Text(
                            text = if (companionState.includeSystemAwareness) "HUD Ctx: ON" else "HUD Ctx: OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (companionState.includeSystemAwareness) QazEmerald else QazCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                chatSearchOpen = !chatSearchOpen
                                if (!chatSearchOpen) chatSearchQuery = ""
                            },
                            modifier = Modifier.testTag("companion_search_toggle"),
                        ) {
                            Icon(
                                imageVector = if (chatSearchOpen) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search Companion Transcript",
                                tint = QazCyan,
                            )
                        }
                        IconButton(
                            onClick = onExportChat,
                            modifier = Modifier.testTag("companion_export_md_btn"),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Export Companion Transcript (.md)", tint = QazEmerald)
                        }
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("companion_clear_chat_btn"),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Clear Companion Chat", tint = QazAmber)
                        }
                    }
                }
            }
        }

        if (chatSearchOpen) {
            OutlinedTextField(
                value = chatSearchQuery,
                onValueChange = { chatSearchQuery = it },
                placeholder = { Text("Filter companion messages...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_search_input"),
            )
        }

        // Scrollable Bridge, Expression Strip, Quick Prompts & Conversation Feed
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        // Virtual Anime Avatar Custom Eyes & Animated StitchReaper OS Palette Boards Toggle Card
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
                .clickable { avatarVisualStudioExpanded = !avatarVisualStudioExpanded }
                .testTag("companion_avatar_visual_studio_toggle"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "QAZ & Vera Anime Eyes + Animated Palette Boards",
                        style = MaterialTheme.typography.labelLarge,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "QAZ: ${QazAvatarEyesCatalog.presetNameFor(avatarVisualState.qazEye)} · Vera: ${QazAvatarEyesCatalog.presetNameFor(avatarVisualState.veraEye)} · ${avatarVisualState.activePaletteBoard.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (avatarVisualStudioExpanded) "Hide" else "Customize",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazMagenta,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (avatarVisualStudioExpanded) {
            QazAvatarEyesAndPaletteStudioCard(
                initialPersona = QazAnimePersonaTarget.QAZ,
            )
        }
        // Wave 11 (AI-05) Workspace Context Citations, Secret Exclusion Audit & User Memory Toggle
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
                .clickable { workspaceContextExpanded = !workspaceContextExpanded }
                .testTag("companion_ai_context_memory_toggle"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Workspace Context Citations & User Memory",
                        style = MaterialTheme.typography.labelLarge,
                        color = QazEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Tier: ${activeTier.name} · Secret-file exclusion & SHA-256 provenance guard",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (workspaceContextExpanded) "Hide" else "Inspect",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (workspaceContextExpanded) {
            QazWorkspaceContextAndMemoryCard(
                workspaceRoot = com.example.qaz.core.IsolationPolicyGuard.resolveTierRoot(companionCtx, activeTier),
                workspaceKey = activeTier.name,
            )
        }
        // Wave 14 (AI-04) Unified AI Tool Broker Dry-Run Approval & Audit Gate Toggle
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, com.example.ui.theme.QazViolet.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
                .clickable { toolBrokerExpanded = !toolBrokerExpanded }
                .testTag("companion_tool_broker_toggle"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Tool Broker Approval Gate & Audit Log",
                        style = MaterialTheme.typography.labelLarge,
                        color = com.example.ui.theme.QazViolet,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Dry-run diffs · Single-use approval tokens · Zero silent disk writes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (toolBrokerExpanded) "Hide" else "Review",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (toolBrokerExpanded) {
            val brokerTier = if (activeTier.isReadMostly) IsolationTier.TIER_4_PYTHON_STORAGE else activeTier
            QazUnifiedToolBrokerCard(
                workspaceRoot = com.example.qaz.core.IsolationPolicyGuard.resolveTierRoot(companionCtx, brokerTier),
            )
        }
        // Offline AI LLM Import Bridge Card
        Surface(
            color = QazTerminalBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                when {
                    companionState.importError != null -> QazCoral
                    companionState.loadedManifest?.isValidHeader == true -> QazEmerald
                    else -> QazCyan.copy(alpha = 0.5f)
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qaz_llm_bridge_card"),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_companion_neural_core),
                            contentDescription = "Offline Neural Bridge Core",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OFFLINE AI LLM IMPORT BRIDGE",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = ".gguf · .ggml · .tflite · .task · .onnx · .safetensors · .json (0% cloud)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = onTestLocalBridge,
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("companion_test_loopback_btn"),
                        ) {
                            Icon(Icons.Default.Lan, contentDescription = "Test 127.0.0.1 Bridge", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Probe", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = {
                                if (companionState.licenseAcceptedForImport) {
                                    onPickOfflineModel()
                                } else {
                                    licenseDialogOpen = true
                                }
                            },
                            enabled = !companionState.isImportingModel,
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("companion_import_llm_btn"),
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = "Import Local LLM", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (companionState.isImportingModel) "Inspecting..." else "Import", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Active import progress, streaming generation banner, and bridge errors stay immediately visible
                if (companionState.isImportingModel) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_import_progress"),
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = QazCyan,
                            trackColor = QazSurface,
                            gapSize = 0.dp,
                        )
                        Text(
                            text = "Inspecting header metadata & computing bounded fingerprint without blocking UI...",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                        )
                    }
                }

                QazLiveGenerationBanner(
                    companionState = companionState,
                    onCancelGeneration = onCancelGeneration,
                )

                companionState.importError?.let { err ->
                    Surface(
                        color = QazCoral.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_import_error"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Bridge Error: $err",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCoral,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onDismissImportError, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss import error", tint = QazCoral, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Explicit Model Lifecycle & Runtime State Control Bar (Roadmap 251-253, 266)
                QazModelLifecycleControlBar(
                    companionState = companionState,
                    onLoadRuntime = onLoadRuntime,
                    onUnloadRuntime = onUnloadRuntime,
                    onSelectRuntimeMode = onSelectRuntimeMode,
                )

                // Loopback daemon endpoint presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        "llama.cpp :8080" to "http://127.0.0.1:8080",
                        "Ollama :11434" to "http://127.0.0.1:11434",
                        "LocalAI :1234" to "http://127.0.0.1:1234",
                    ).forEach { (label, url) ->
                        val active = companionState.localServerUrl == url
                        Surface(
                            color = if (active) QazCyan.copy(alpha = 0.2f) else QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) QazCyan else QazCyan.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable { onUpdateLocalServerUrl(url) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Offline starter persona, workspace model scanner & custom rule controls
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = QazEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(onClick = onCreateStarterPersona)
                            .testTag("companion_starter_persona_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "+ Starter JSON",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazEmerald,
                            )
                        }
                    }
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(onClick = onScanWorkspaceModels)
                            .testTag("companion_scan_models_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Scan Workspace",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazMagenta,
                            )
                        }
                    }
                    Surface(
                        color = if (ruleBuilderExpanded) QazCyan.copy(alpha = 0.18f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { ruleBuilderExpanded = !ruleBuilderExpanded }
                            .testTag("companion_rule_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (ruleBuilderExpanded) "Hide Rule Builder" else "+ Custom Rule",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCyan,
                            )
                        }
                    }
                }

                // Dedicated always-visible drawer toggles for AI Model Foundry, Drivers & Capabilities/Docs Suite
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = if (foundryExpanded || companionState.foundryState.activeDownloads.isNotEmpty()) QazCyan.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clickable { foundryExpanded = !foundryExpanded }
                            .testTag("companion_foundry_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (foundryExpanded) "Hide Foundry" else "AI Model Foundry",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCyan,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        color = if (driverPanelExpanded) QazEmerald.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clickable { driverPanelExpanded = !driverPanelExpanded }
                            .testTag("companion_driver_panel_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (driverPanelExpanded) "Hide Drivers" else "Drivers & Phi-3",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazEmerald,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        color = if (runtimeSuiteExpanded) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clickable { runtimeSuiteExpanded = !runtimeSuiteExpanded }
                            .testTag("companion_runtime_suite_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (runtimeSuiteExpanded) "Hide Suite" else "Capabilities & Docs",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazMagenta,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Era II Offline AI & Foundry Lab toggle (Qphase 16–20)
                Surface(
                    color = if (era2AiLabExpanded) QazCyan.copy(alpha = 0.2f) else QazSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .clickable { era2AiLabExpanded = !era2AiLabExpanded }
                        .testTag("companion_era2_ai_lab_toggle"),
                ) {
                    Text(
                        text = if (era2AiLabExpanded) "Hide Era II AI Lab (Q16–20)" else "Era II Offline AI & Foundry Lab (Q16–20)",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    )
                }

                if (era2AiLabExpanded) {
                    QazEra2OfflineAiLabPanel(
                        activeTier = activeTier,
                        availableRamBytes = availableRamBytes,
                        onSendGroundedPrompt = onSendPrompt,
                    )
                }

                if (foundryExpanded || companionState.foundryState.activeDownloads.isNotEmpty()) {
                    QazModelFoundryPanel(
                        companionState = companionState,
                        strictOfflineOnlyMode = strictOfflineOnlyMode,
                        availableRamBytes = availableRamBytes,
                        onRefreshFoundry = onRefreshFoundry,
                        onStartDownload = onStartFoundryDownload,
                        onCancelDownload = onCancelFoundryDownload,
                        onSelectInstalledModel = onSwitchModel,
                        onLoadRuntime = onLoadRuntime,
                        onSelectPersona = onSelectPersona,
                        onExportModel = onExportRegistryModel,
                        onRemoveModel = onRemoveFoundryModel,
                        onPickManualSafModel = {
                            if (companionState.licenseAcceptedForImport) {
                                onPickOfflineModel()
                            } else {
                                licenseDialogOpen = true
                            }
                        },
                        onSelectTaskerFeature = onSelectTaskerFeature,
                        onSelectTaskerFolder = onSelectTaskerFolder,
                        onExecuteTaskerCollaboration = onExecuteTaskerCollaboration,
                        onSendToQazChat = onSendPrompt,
                        scrollable = false,
                    )
                }

                if (driverPanelExpanded) {
                    QazCompanionDriverPanel(
                        companionState = companionState,
                        availableRamBytes = availableRamBytes,
                        onAutoScanDrivers = onAutoScanDrivers,
                        onRunBridgeSelfTest = onRunBridgeSelfTest,
                        onRunStartupSelfTest = onRunStartupSelfTest,
                        onUpdateInferenceConfig = onUpdateInferenceConfig,
                        onCopySetupCommand = onCopySetupCommand,
                        onResetSafePreset = onResetSafePreset,
                    )
                }

                if (runtimeSuiteExpanded) {
                    QazRuntimeSuiteDrawer(
                        companionState = companionState,
                        availableRamBytes = availableRamBytes,
                        onToggleAutoUnload = onToggleAutoUnload,
                        onToggleRetainHistory = onToggleRetainHistory,
                        onToggleLogPrompts = onToggleLogPrompts,
                        onClearInferenceLogs = onClearInferenceLogs,
                        onToggleThermalOverride = onToggleThermalOverride,
                        onRefreshLocalDocs = onRefreshLocalDocs,
                        onToggleLocalDoc = onToggleLocalDoc,
                        onRunBenchmark = onRunBenchmark,
                        onRecheckIntegrity = onRecheckIntegrity,
                        onResetSafePreset = onResetSafePreset,
                        onLoadRuntime = onLoadRuntime,
                        onSwitchToLoopbackMode = { onSelectRuntimeMode(QazInferenceRuntimeMode.LOOPBACK_EXTERNAL) },
                        onOpenFoundry = { foundryExpanded = true },
                    )
                }

                // Custom loopback URL entry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = serverUrlDraft,
                        onValueChange = { serverUrlDraft = it },
                        label = { Text("Loopback URL (127.0.0.1 / localhost)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("companion_server_url_input"),
                    )
                    OutlinedButton(
                        onClick = { onUpdateLocalServerUrl(serverUrlDraft.trim()) },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("companion_apply_url_btn"),
                    ) {
                        Text("Apply", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Collapsible Custom Persona & JSON Rule Builder
                if (ruleBuilderExpanded) {
                    Surface(
                        color = QazSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Custom Persona & Offline JSON Rule",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazMagenta,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedTextField(
                                value = systemPromptInput,
                                onValueChange = { systemPromptInput = it },
                                label = { Text("System Persona Context (optional)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("companion_system_prompt_input"),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    color = QazCyan.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .clickable {
                                            systemPromptInput = com.example.qaz.engines.QazPersonaTutorEngine.buildAiLlmSystemScript()
                                        }
                                        .testTag("companion_load_qaz_persona_script_btn"),
                                ) {
                                    Text(
                                        text = "Load QAZ Persona Script",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                }
                                Surface(
                                    color = QazEmerald.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .clickable {
                                            systemPromptInput = com.example.qaz.engines.VeraBishopAgentCoreEngine.buildVeraLlmSystemScript()
                                        }
                                        .testTag("companion_load_vera_script_btn"),
                                ) {
                                    Text(
                                        text = "Load Vera Bishop Script",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = ruleMatchInput,
                                    onValueChange = { ruleMatchInput = it },
                                    label = { Text("Trigger Keyword") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("companion_rule_match_input"),
                                )
                                OutlinedTextField(
                                    value = ruleReplyInput,
                                    onValueChange = { ruleReplyInput = it },
                                    label = { Text("QAZ Reply") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("companion_rule_reply_input"),
                                )
                            }
                            Button(
                                onClick = {
                                    onSaveCustomRule(ruleMatchInput, ruleReplyInput, systemPromptInput)
                                    ruleMatchInput = ""
                                    ruleReplyInput = ""
                                },
                                enabled = ruleMatchInput.isNotBlank() && ruleReplyInput.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("companion_rule_save_btn"),
                            ) {
                                Text("Save Rule to Tier 3 Persona JSON")
                            }
                        }
                    }
                }

                if (companionState.discoveredWorkspaceModels.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        companionState.discoveredWorkspaceModels.forEach { rel ->
                            Surface(
                                color = QazAmber.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable { onBindWorkspaceModel(rel) },
                            ) {
                                Text(
                                    text = "Bind: ${rel.substringAfterLast('/')}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = QazAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                if (companionState.modelRegistry.isNotEmpty()) {
                    // Model Registry Filter Tabs: All, Active, Indexed, Unsupported, Archived (Roadmap 294)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("companion_registry_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ModelRegistryFilter.entries.forEach { flt ->
                            val sel = companionState.registryFilter == flt
                            Surface(
                                color = if (sel) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (sel) QazCyan else QazCyan.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .clickable { onSelectRegistryFilter(flt) }
                                    .testTag("companion_registry_filter_${flt.name.lowercase()}"),
                            ) {
                                Text(
                                    text = flt.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    val filteredRegistry = companionState.modelRegistry.filter { regModel ->
                        val isActive = companionState.loadedManifest?.let {
                            OfflineModelInspector.manifestKey(it) == OfflineModelInspector.manifestKey(regModel)
                        } ?: false
                        val isUnsupported = QazRuntimeCapabilityMatrix.isModelUnsupported(regModel)
                        when (companionState.registryFilter) {
                            ModelRegistryFilter.ALL -> !regModel.archived
                            ModelRegistryFilter.ACTIVE -> isActive && !regModel.archived
                            ModelRegistryFilter.INDEXED -> !regModel.archived && !isUnsupported
                            ModelRegistryFilter.UNSUPPORTED -> isUnsupported && !regModel.archived
                            ModelRegistryFilter.ARCHIVED -> regModel.archived
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("companion_model_registry_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        filteredRegistry.forEach { regModel ->
                            val isActive = companionState.loadedManifest?.let {
                                OfflineModelInspector.manifestKey(it) == OfflineModelInspector.manifestKey(regModel)
                            } ?: false
                            Surface(
                                color = if (isActive) QazEmerald.copy(alpha = 0.2f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isActive) QazEmerald else QazCyan.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable { onSwitchModel(regModel) }
                                    .testTag("companion_registry_chip_${regModel.fileName}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "${if (isActive) "● " else ""}${regModel.modelDisplayName ?: regModel.fileName} [${regModel.format.extension.ifEmpty { "RAW" }}]",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (isActive) QazEmerald else QazCyan,
                                        maxLines = 1,
                                    )
                                    IconButton(
                                        onClick = { onToggleArchiveModel(regModel) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Archive,
                                            contentDescription = if (regModel.archived) "Restore ${regModel.fileName}" else "Archive ${regModel.fileName}",
                                            tint = QazAmber,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveRegistryModel(regModel) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove ${regModel.fileName}",
                                            tint = QazCoral,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                companionState.localServerReachable?.let { reachable ->
                    Text(
                        text = buildString {
                            if (reachable) {
                                append("${companionState.activeDriverKind.label} ACTIVE at ${companionState.localServerUrl}")
                                companionState.lastLatencyMs?.let { append(" · ${it}ms") }
                                companionState.lastTokensPerSec?.let { append(" · %.1f tok/s".format(it)) }
                            } else {
                                append("No daemon listening at ${companionState.localServerUrl} · Tap Drivers & Phi-3 for setup")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (reachable) QazEmerald else QazAmber,
                        modifier = Modifier.testTag("companion_loopback_status"),
                    )
                }

                if (companionState.loopbackModels.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("companion_loopback_models_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        companionState.loopbackModels.forEach { lm ->
                            val active = companionState.selectedLoopbackModel == lm
                            Surface(
                                color = if (active) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) QazCyan else QazBorderFallbackColor()),
                                modifier = Modifier.clickable { onSelectLoopbackModel(lm) },
                            ) {
                                Text(
                                    text = "Daemon: $lm",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (active) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                companionState.ramAdvisoryBanner?.let { ramMsg ->
                    Text(
                        text = ramMsg,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ramMsg.startsWith("RAM Advisory")) QazAmber else QazEmerald,
                        modifier = Modifier.testTag("companion_ram_advisory"),
                    )
                }

                val manifest = companionState.loadedManifest
                if (manifest != null) {
                    Surface(
                        color = QazSurface.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (manifest.isValidHeader) QazEmerald.copy(alpha = 0.6f) else QazAmber),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = if (manifest.isValidHeader) QazEmerald else QazCoral,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "${manifest.modelDisplayName ?: manifest.fileName} (${manifest.format.label})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = QazCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { inspectDialogOpen = true },
                                        modifier = Modifier.size(48.dp).testTag("companion_inspect_model_btn"),
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = "Inspect Model Details", tint = QazCyan, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = onClearOfflineModel, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Unload Model Manifest", tint = QazCoral, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            val fpMode = if (manifest.isSampledFingerprint) "Sampled FP" else "SHA-256"
                            val archTag = manifest.architecture?.let { " · Arch: $it" }.orEmpty()
                            val quantTag = manifest.quantizationHint?.let { " · $it" }.orEmpty()
                            val ctxTag = manifest.contextLength?.let { " · Ctx: $it" }.orEmpty()
                            val sourceBadge = when {
                                !manifest.localStagedPath.isNullOrBlank() -> " · Staged L4"
                                manifest.hasPersistableUriGrant -> " · SAF Persistent"
                                else -> " · ${manifest.sourceType}"
                            }
                            Text(
                                text = "Size: ${OfflineModelInspector.formatSize(manifest.fileSizeBytes)} · $fpMode: ${manifest.sha256.take(14)}…$archTag$quantTag$ctxTag$sourceBadge",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = QazAmber,
                            )
                            Text(
                                text = manifest.statusDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = onVerifyModelAccess,
                                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("companion_verify_model_btn"),
                                ) {
                                    Text("Verify URI", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                }
                                OutlinedButton(
                                    onClick = onRecheckIntegrity,
                                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("companion_recheck_integrity_btn"),
                                ) {
                                    Text("Recheck SHA", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                                }
                                if (manifest.localStagedPath.isNullOrBlank() && manifest.safUri.startsWith("content://")) {
                                    if (companionState.isStagingModel) {
                                        OutlinedButton(
                                            onClick = onCancelStaging,
                                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("companion_cancel_stage_btn"),
                                        ) {
                                            Text("Cancel Stage", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onStageModelToTier4,
                                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("companion_stage_model_btn"),
                                        ) {
                                            Text("Stage to L4", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Versioned Persona Switcher (QAZ & Vera Bishop), Context Budget Meter & Telemetry Toggles (Roadmap 276-280)
        QazPersonaAndContextBudgetCard(
            companionState = companionState,
            promptDraft = input,
            activeTier = activeTier,
            deviceSnapshot = deviceSnapshot,
            onSelectPersona = onSelectPersona,
            onUpdateTelemetryPolicy = onUpdateTelemetryPolicy,
        )

        // Transparent QAZ Companion Expression Strip (Roadmap 231-235, 246)
        val expressionResolution = remember(
            companionState.mood,
            companionSystemState,
            stickerState.companionMoodOverride,
        ) {
            QazCompanionExpressionMapper.resolve(
                mood = companionState.mood,
                systemState = companionSystemState,
                userOverrideMood = stickerState.companionMoodOverride,
            )
        }
        val (activeExprSticker, _) = remember(expressionResolution.stickerId, stickerState.customPacks) {
            QazEmoticonCatalog.resolveWithFallback(expressionResolution.stickerId, stickerState.customPacks)
        }
        var activeExprToken by remember { mutableIntStateOf(0) }

        Surface(
            color = QazTerminalBg.copy(alpha = 0.85f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("companion_expression_strip"),
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QazAnimatedSticker(
                        emoticon = activeExprSticker,
                        size = 34.dp,
                        materialStyle = stickerState.materialStyle,
                        motionPolicy = motionPolicy,
                        animationState = StickerAnimationState.TAP,
                        triggerToken = activeExprToken,
                        onTapPlaySound = onPlayStickerSound,
                        modifier = Modifier.testTag("companion_active_expression_sticker"),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Expression: ${expressionResolution.mood.label} · ${expressionResolution.sourceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("companion_expression_source_label"),
                        )
                        Text(
                            text = "Explicit system/mood map only (never infers personal traits). Tap any badge to trigger or override.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (expressionResolution.isUserOverride) {
                        Surface(
                            color = QazAmber.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazAmber),
                            modifier = Modifier
                                .clickable { onOverrideCompanionMood(null) }
                                .testTag("companion_mood_reset_auto_btn"),
                        ) {
                            Text(
                                text = "Auto",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CompanionMood.entries.forEach { mood ->
                        val moodStickerId = QazCompanionExpressionMapper.stickerIdForMood(mood)
                        val (moodEmo, _) = QazEmoticonCatalog.resolveWithFallback(moodStickerId, stickerState.customPacks)
                        val selected = expressionResolution.mood == mood
                        Surface(
                            color = if (selected) moodEmo.primaryColor.copy(alpha = 0.22f) else QazSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) moodEmo.primaryColor else QazCyan.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .clickable {
                                    activeExprToken++
                                    onOverrideCompanionMood(mood)
                                    onTriggerCompanionExpression(mood, moodStickerId)
                                }
                                .testTag("companion_expr_${mood.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                QazEmoticonSticker(
                                    emoticon = moodEmo,
                                    size = 20.dp,
                                    materialStyle = stickerState.materialStyle,
                                )
                                Text(
                                    text = mood.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) moodEmo.primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Companion Prompts & Slash Shortcuts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("/help", "/status", "/net", "/tiers", "/music", "/term", "Local LLM?").forEach { q ->
                OutlinedButton(
                    onClick = { onSendPrompt(q) },
                    modifier = Modifier.sizeIn(minHeight = 40.dp),
                ) {
                    Text(q, style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
            }
        }

        // Conversation Feed
        val initialCompanionIds = remember { companionState.messages.map { it.id }.toSet() }
        val playedCompanionArrivalIds = remember { mutableSetOf<String>() }
        val cq = chatSearchQuery.trim()
        val visibleMessages = remember(companionState.messages, cq) {
            if (cq.isEmpty()) companionState.messages
            else companionState.messages.filter { it.text.contains(cq, ignoreCase = true) }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            visibleMessages.forEach { msg ->
                val hasSticker = !msg.emoticonId.isNullOrBlank()
                val (emo, _) = QazEmoticonCatalog.resolveWithFallback(msg.emoticonId, stickerState.customPacks)
                val isFreshReply = remember(msg.id) {
                    msg.id !in initialCompanionIds && playedCompanionArrivalIds.add(msg.id)
                }
                Surface(
                    color = if (msg.isFromQaz) QazSurface else QazCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (msg.isFromQaz) QazMagenta.copy(alpha = 0.5f) else QazCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        if (hasSticker) {
                            QazAnimatedSticker(
                                emoticon = emo,
                                size = 34.dp,
                                materialStyle = stickerState.materialStyle,
                                motionPolicy = motionPolicy,
                                animationState = when {
                                    isFreshReply && msg.isFromQaz -> StickerAnimationState.RECEIVE
                                    isFreshReply && !msg.isFromQaz -> StickerAnimationState.SEND
                                    else -> StickerAnimationState.IDLE
                                },
                                triggerToken = if (isFreshReply) 1 else 0,
                                speedPreset = stickerState.speedOverrides[emo.id] ?: StickerSpeedPreset.NORMAL,
                                intensityPreset = stickerState.intensityOverrides[emo.id] ?: StickerIntensityPreset.STANDARD,
                                onTapPlaySound = onPlayStickerSound,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val speakerName = msg.personaName ?: QazPersonaCatalog.byId(companionState.activePersonaId).name
                            Text(
                                text = if (msg.isFromQaz) {
                                    val engine = msg.engineLabel ?: QazCompanionRegressionSuite.DETERMINISTIC_NPC_LABEL
                                    "$speakerName · $engine"
                                } else {
                                    "Operator"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (msg.isFromQaz) QazMagenta else QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (msg.citations.isNotEmpty()) {
                                Text(
                                    text = "Cited: ${msg.citations.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = QazEmerald,
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        if (showEmoticons) {
            QazEmoticonPickerRow(
                selectedId = null,
                onSelect = { emo ->
                    input = if (input.isBlank()) emo.kaomoji else "$input ${emo.kaomoji}"
                },
                customPacks = stickerState.customPacks,
                favoriteIds = stickerState.favoriteIds,
                recentIds = stickerState.recentIds,
                materialStyle = stickerState.materialStyle,
                motionPolicy = motionPolicy,
                speedOverrides = stickerState.speedOverrides,
                intensityOverrides = stickerState.intensityOverrides,
                onToggleFavorite = onToggleFavoriteSticker,
                onCycleSpeed = onCycleStickerSpeed,
                onCycleIntensity = onCycleStickerIntensity,
                onPlayStickerSound = onPlayStickerSound,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_emoticon_picker"),
            )
        }

        // Prompt Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = { showEmoticons = !showEmoticons },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("companion_emoticon_toggle_btn"),
            ) {
                Icon(
                    Icons.Default.EmojiEmotions,
                    contentDescription = "Toggle QAZ Emoticons",
                    tint = if (showEmoticons) QazMagenta else QazCyan,
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask QAZ about LLM bridge, tiers, SkullGems, or terminal...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("companion_prompt_input"),
            )
            Button(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty()) {
                        onSendPrompt(trimmed)
                        input = ""
                    }
                },
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("companion_send_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask QAZ")
            }
        }
    }

    val inspected = companionState.loadedManifest
    if (inspectDialogOpen && inspected != null) {
        AlertDialog(
            onDismissRequest = { inspectDialogOpen = false },
            title = { Text("Model Manifest Inspector") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .testTag("companion_inspect_dialog"),
                ) {
                    Text("File: ${inspected.fileName}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
                    Text("Format: ${inspected.format.label}", style = MaterialTheme.typography.bodySmall)
                    Text("Size: ${OfflineModelInspector.formatSize(inspected.fileSizeBytes)} (${inspected.fileSizeBytes} B)", style = MaterialTheme.typography.bodySmall)
                    Text("Valid Header: ${inspected.isValidHeader}", style = MaterialTheme.typography.bodySmall)
                    Text("Source: ${inspected.sourceType} (Persistable=${inspected.hasPersistableUriGrant})", style = MaterialTheme.typography.bodySmall)
                    inspected.sourceRepository?.let { Text("Source Repository: $it", style = MaterialTheme.typography.bodySmall, color = QazCyan) }
                    inspected.pinnedRevision?.let { Text("Pinned Commit SHA: $it", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)) }
                    inspected.licenseName?.let { Text("License: $it", style = MaterialTheme.typography.bodySmall, color = QazEmerald) }
                    inspected.licenseAcceptedAtMs?.let { ts ->
                        Text("License Accepted At: $ts", style = MaterialTheme.typography.labelSmall)
                    }
                    inspected.installLifecycleState?.let { st ->
                        Text("Lifecycle Stage: $st", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    }
                    inspected.estimatedRamMb?.let { Text("Estimated RAM: ~$it MB", style = MaterialTheme.typography.bodySmall) }
                    Text("SHA/FP: ${inspected.sha256}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                    inspected.architecture?.let { Text("Architecture: $it", style = MaterialTheme.typography.bodySmall) }
                    inspected.quantizationHint?.let { Text("Quantization: $it", style = MaterialTheme.typography.bodySmall) }
                    inspected.contextLength?.let { Text("Context Length: $it", style = MaterialTheme.typography.bodySmall) }
                    inspected.tokenizerModel?.let { Text("Tokenizer: $it (chat_template=${inspected.chatTemplatePresent})", style = MaterialTheme.typography.bodySmall) }
                    inspected.tensorCount?.let { Text("Tensors / KVs: $it / ${inspected.kvCount ?: 0}", style = MaterialTheme.typography.bodySmall) }
                    inspected.personaGreeting?.let { Text("Greeting: $it", style = MaterialTheme.typography.bodySmall, color = QazEmerald) }
                    inspected.localStagedPath?.let { Text("Staged L4 Path: $it", style = MaterialTheme.typography.labelSmall, color = QazEmerald) }
                    Text("SAF URI: ${inspected.safUri}", style = MaterialTheme.typography.labelSmall)
                    val compat = remember(inspected) {
                        QazRuntimeCapabilityMatrix.evaluateCompatibility(inspected, companionState.inferenceConfig, availableRamBytes)
                    }
                    Text("Compatibility: ${compat.compatibility.label}", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    Text(QazRuntimeCapabilityMatrix.INSPECTOR_DISCLOSURE, style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    Text(QazRuntimeCapabilityMatrix.FILE_SIZE_RAM_WARNING, style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    OutlinedTextField(
                        value = expectedShaInput,
                        onValueChange = { expectedShaInput = it },
                        label = { Text("Verify Expected SHA-256 / Prefix") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("companion_sha_verify_input"),
                    )
                    val cleanExpected = expectedShaInput.trim().lowercase()
                    if (cleanExpected.length >= 6) {
                        val matches = inspected.sha256.lowercase().startsWith(cleanExpected)
                        Text(
                            text = if (matches) "CHECKSUM MATCH VERIFIED" else "CHECKSUM MISMATCH",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (matches) QazEmerald else QazCoral,
                            modifier = Modifier.testTag("companion_sha_verify_result"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectDialogOpen = false }) { Text("Close") }
            },
        )
    }

    if (licenseDialogOpen) {
        QazModelLicenseConsentDialog(
            onAcceptAndProceed = {
                licenseDialogOpen = false
                onAcceptLicense()
                onPickOfflineModel()
            },
            onDismiss = { licenseDialogOpen = false },
        )
    }
}

private fun QazBorderFallbackColor() = QazCyan.copy(alpha = 0.35f)
