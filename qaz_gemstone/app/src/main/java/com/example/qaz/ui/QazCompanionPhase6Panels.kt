package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.companion.ModelPipelineStage
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.NativeLlamaBridge
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionRecordsStore
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceRuntimeMode
import com.example.qaz.companion.QazModelBenchmarkRunner
import com.example.qaz.companion.QazPersonaCatalog
import com.example.qaz.companion.QazPromptComposer
import com.example.qaz.companion.QazRuntimeCapabilityMatrix
import com.example.qaz.companion.QazRuntimeTroubleshooting
import com.example.qaz.companion.RuntimeCompatibilityStatus
import com.example.qaz.companion.RuntimeRecoveryAction
import com.example.qaz.companion.TelemetryContextPolicy
import com.example.qaz.model.IsolationTier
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
 * Explicit model lifecycle pipeline & runtime state badge replacing ambiguous "Loaded" labels,
 * plus explicit Runtime Mode selector (Embedded Native JNI vs 127.0.0.1 Loopback),
 * Load/Unload runtime controls, and inspector disclosure (Roadmap 059, 064, 251-253, 266).
 */
@Composable
fun QazModelLifecycleControlBar(
    companionState: QazCompanionUiState,
    onLoadRuntime: () -> Unit,
    onUnloadRuntime: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectRuntimeMode: (QazInferenceRuntimeMode) -> Unit = {},
) {
    val stateColor = when (companionState.runtimeState) {
        ModelRuntimeState.RUNTIME_READY -> QazEmerald
        ModelRuntimeState.GENERATING, ModelRuntimeState.LOADING,
        ModelRuntimeState.IMPORTING, ModelRuntimeState.INSPECTING -> QazCyan
        ModelRuntimeState.INDEXED -> QazAmber
        ModelRuntimeState.UNAVAILABLE -> QazMagenta
        ModelRuntimeState.ERROR -> QazCoral
        ModelRuntimeState.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = QazSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, stateColor.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_lifecycle_bar"),
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = stateColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, stateColor),
                    modifier = Modifier.testTag("companion_runtime_state_badge"),
                ) {
                    Text(
                        text = "State: ${companionState.runtimeState.badgeLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = stateColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!companionState.isRuntimeResident) {
                        OutlinedButton(
                            onClick = onLoadRuntime,
                            enabled = !companionState.isGeneratingReply,
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("companion_load_runtime_btn"),
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = "Load Local Runtime", modifier = Modifier.size(14.dp), tint = QazEmerald)
                            Spacer(Modifier.width(4.dp))
                            Text("Load Runtime", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onUnloadRuntime,
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("companion_unload_runtime_btn"),
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = "Unload Local Runtime", modifier = Modifier.size(14.dp), tint = QazCoral)
                            Spacer(Modifier.width(4.dp))
                            Text("Unload", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                        }
                    }
                }
            }

            // Explicit Runtime Mode Selector: Embedded llama.cpp JNI vs 127.0.0.1 Loopback (Zero silent substitution)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("companion_runtime_mode_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val embSelected = companionState.selectedRuntimeMode == QazInferenceRuntimeMode.EMBEDDED_NATIVE
                val embReady = companionState.embeddedNativeAvailable || NativeLlamaBridge.isAvailable()
                Surface(
                    color = if (embSelected) QazCyan.copy(alpha = 0.2f) else QazTerminalBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (embSelected) QazCyan else QazCyan.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable(enabled = !companionState.isGeneratingReply) {
                            onSelectRuntimeMode(QazInferenceRuntimeMode.EMBEDDED_NATIVE)
                        }
                        .testTag("companion_runtime_mode_embedded"),
                ) {
                    Text(
                        text = if (embReady) "Embedded JNI (Ready)" else "Embedded JNI (ABI Unbuilt)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (embSelected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (embSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                    )
                }
                val loopSelected = companionState.selectedRuntimeMode == QazInferenceRuntimeMode.LOOPBACK_EXTERNAL
                Surface(
                    color = if (loopSelected) QazEmerald.copy(alpha = 0.2f) else QazTerminalBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (loopSelected) QazEmerald else QazEmerald.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable(enabled = !companionState.isGeneratingReply) {
                            onSelectRuntimeMode(QazInferenceRuntimeMode.LOOPBACK_EXTERNAL)
                        }
                        .testTag("companion_runtime_mode_loopback"),
                ) {
                    Text(
                        text = "127.0.0.1 Loopback",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (loopSelected) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (loopSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                    )
                }
            }

            // Explicit pipeline stages: Import -> Inspect -> Register -> Inference (Roadmap 251)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ModelPipelineStage.entries.forEachIndexed { idx, stage ->
                    val reached = idx <= companionState.pipelineStage.ordinal && companionState.runtimeState != ModelRuntimeState.NONE
                    val active = stage == companionState.pipelineStage && companionState.runtimeState != ModelRuntimeState.NONE
                    Surface(
                        color = when {
                            active -> QazCyan.copy(alpha = 0.22f)
                            reached -> QazEmerald.copy(alpha = 0.14f)
                            else -> QazTerminalBg
                        },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                active -> QazCyan
                                reached -> QazEmerald.copy(alpha = 0.5f)
                                else -> QazCyan.copy(alpha = 0.2f)
                            },
                        ),
                    ) {
                        Text(
                            text = "${idx + 1}.${stage.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (active) QazCyan else if (reached) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Honest inspector disclosure (Roadmap 253, 281, 282)
            Text(
                text = "${QazRuntimeCapabilityMatrix.INSPECTOR_DISCLOSURE} Mode: ${companionState.selectedRuntimeMode.shortLabel} (zero silent substitution).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("companion_inspector_disclosure"),
            )
        }
    }
}

/**
 * Live streaming generation progress banner with elapsed time, tok/s, streamed preview,
 * and bounded cancellation button (Roadmap 268-270).
 */
@Composable
fun QazLiveGenerationBanner(
    companionState: QazCompanionUiState,
    onCancelGeneration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!companionState.isGeneratingReply) return
    val elapsedSec = companionState.streamingElapsedMs / 1000f
    val tpsText = companionState.streamingTokensPerSec?.let { " · %.1f tok/s".format(it) }.orEmpty()

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, QazCyan),
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_generating_progress"),
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Generating (${String.format(java.util.Locale.US, "%.1fs", elapsedSec)} · ${companionState.streamingTokenCount} tok$tpsText)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("companion_generation_metrics"),
                    )
                    Text(
                        text = "Desktop navigation stays responsive while streaming tokens.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onCancelGeneration,
                    colors = ButtonDefaults.buttonColors(containerColor = QazCoral),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("companion_cancel_generation_btn"),
                ) {
                    Icon(Icons.Default.Cancel, contentDescription = "Cancel Generation", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cancel", style = MaterialTheme.typography.labelSmall)
                }
            }
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = QazCyan,
                trackColor = QazTerminalBg,
                gapSize = 0.dp,
            )
            if (companionState.streamingPartialReply.isNotBlank()) {
                Text(
                    text = companionState.streamingPartialReply,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("companion_streaming_preview"),
                )
            }
        }
    }
}

/**
 * Versioned Persona Switcher (QAZ & Vera Bishop), Context Budget Meter, and per-field
 * Telemetry Privacy Toggles (Roadmap 276-280).
 */
@Composable
fun QazPersonaAndContextBudgetCard(
    companionState: QazCompanionUiState,
    promptDraft: String,
    activeTier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
    deviceSnapshot: DeviceSnapshot? = null,
    onSelectPersona: (String) -> Unit,
    onUpdateTelemetryPolicy: (TelemetryContextPolicy) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val activePersona = remember(companionState.activePersonaId) {
        QazPersonaCatalog.byId(companionState.activePersonaId)
    }
    val composed = remember(
        companionState.activePersonaId,
        companionState.customSystemPrompt,
        companionState.includeSystemAwareness,
        companionState.telemetryPolicy,
        companionState.loadedManifest,
        companionState.messages.size,
        companionState.inferenceConfig.contextLength,
        promptDraft,
        deviceSnapshot,
    ) {
        QazPromptComposer.compose(
            personaId = companionState.activePersonaId,
            customSystemPrompt = companionState.customSystemPrompt,
            includeSystemAwareness = companionState.includeSystemAwareness,
            telemetryPolicy = companionState.telemetryPolicy,
            activeTier = activeTier,
            manifest = companionState.loadedManifest,
            deviceSnapshot = deviceSnapshot,
            activeRouteName = "QAZ Companion",
            recentTerminalTail = null,
            docMatches = emptyList(),
            history = companionState.messages,
            userPrompt = promptDraft,
            maxContextTokens = QazRuntimeCapabilityMatrix.clampContextLength(
                companionState.inferenceConfig.contextLength,
                companionState.loadedManifest,
            ),
        )
    }
    val budget = composed.budget
    val budgetColor = when {
        budget.isOverBudget -> QazCoral
        budget.usageFraction > 0.75f -> QazAmber
        else -> QazEmerald
    }

    Surface(
        color = QazTerminalBg.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_persona_budget_card"),
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    QazPersonaCatalog.BUILT_IN.forEach { persona ->
                        val selected = persona.id == activePersona.id
                        Surface(
                            color = if (selected) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) QazMagenta else QazCyan.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable { onSelectPersona(persona.id) }
                                .testTag("companion_persona_${persona.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${persona.name} v${persona.version}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable { expanded = !expanded }
                        .testTag("companion_context_details_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Toggle Context Details", tint = QazCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (expanded) "Hide Ctx" else "Context & Telemetry",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                        )
                    }
                }
            }

            // Context Budget Meter (Roadmap 279)
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_context_budget_meter"),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "Context Budget: ~${budget.totalTokens} / ${budget.maxContextTokens} tok",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = budgetColor,
                    )
                    Text(
                        text = "Persona ${budget.personaTokens} · HUD ${budget.telemetryTokens} · Hist ${budget.historyTokens}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LinearProgressIndicator(
                    progress = { budget.usageFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp),
                    color = budgetColor,
                    trackColor = QazSurface,
                    gapSize = 0.dp,
                )
            }

            if (expanded) {
                val pol = companionState.telemetryPolicy
                Text(
                    text = "Telemetry Fields Sent to Context (Tap to Toggle):",
                    style = MaterialTheme.typography.labelSmall,
                    color = QazCyan,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("companion_telemetry_policy_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PolicyToggleChip("Battery", pol.includeBattery, "telemetry_toggle_battery") {
                        onUpdateTelemetryPolicy(pol.copy(includeBattery = !pol.includeBattery))
                    }
                    PolicyToggleChip("Thermal", pol.includeThermal, "telemetry_toggle_thermal") {
                        onUpdateTelemetryPolicy(pol.copy(includeThermal = !pol.includeThermal))
                    }
                    PolicyToggleChip("RAM", pol.includeMemory, "telemetry_toggle_ram") {
                        onUpdateTelemetryPolicy(pol.copy(includeMemory = !pol.includeMemory))
                    }
                    PolicyToggleChip("Network", pol.includeNetwork, "telemetry_toggle_network") {
                        onUpdateTelemetryPolicy(pol.copy(includeNetwork = !pol.includeNetwork))
                    }
                    PolicyToggleChip("Term Tail", pol.includeTerminalTail, "telemetry_toggle_term") {
                        onUpdateTelemetryPolicy(pol.copy(includeTerminalTail = !pol.includeTerminalTail))
                    }
                    PolicyToggleChip("Window", pol.includeActiveRoute, "telemetry_toggle_route") {
                        onUpdateTelemetryPolicy(pol.copy(includeActiveRoute = !pol.includeActiveRoute))
                    }
                }
                val rec = companionState.assetRecordSummary
                Text(
                    text = "Separated Records: Weights=${rec.weightsRecordCount} · Tokenizers=${rec.tokenizerRecordCount} · Personas=${rec.personaRecordCount} · Rules=${rec.rulePackRecordCount} · Memory=${rec.userMemoryNoteCount}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    color = QazSurface.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = composed.combinedSystemContext.take(420),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(6.dp),
                    )
                }
            }
        }
    }
}

/**
 * Collapsible Runtime Capability Table, Model Compatibility Report, Local Docs Index,
 * Privacy Controls, and Inference Log (Roadmap 258-265, 267, 289-293, 299).
 */
@Composable
fun QazRuntimeSuiteDrawer(
    companionState: QazCompanionUiState,
    availableRamBytes: Long?,
    onToggleAutoUnload: () -> Unit,
    onToggleRetainHistory: () -> Unit,
    onToggleLogPrompts: () -> Unit,
    onClearInferenceLogs: () -> Unit,
    onToggleThermalOverride: () -> Unit,
    onRefreshLocalDocs: () -> Unit,
    onToggleLocalDoc: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRunBenchmark: () -> Unit = {},
    onRecheckIntegrity: () -> Unit = {},
    onResetSafePreset: () -> Unit = {},
    onLoadRuntime: () -> Unit = {},
    onSwitchToLoopbackMode: () -> Unit = {},
    onOpenFoundry: () -> Unit = {},
) {
    var activeTab by rememberSaveable { mutableStateOf(0) } // 0=Capabilities, 1=Local Docs, 2=Privacy & Logs, 3=Benchmark, 4=Troubleshoot
    val report = remember(companionState.loadedManifest, companionState.inferenceConfig, availableRamBytes) {
        companionState.loadedManifest?.let {
            QazRuntimeCapabilityMatrix.evaluateCompatibility(it, companionState.inferenceConfig, availableRamBytes)
        }
    }
    val troubleshooting = remember(companionState, availableRamBytes) {
        QazRuntimeTroubleshooting.diagnose(companionState, availableRamBytes)
    }

    Surface(
        color = QazSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_runtime_suite_drawer"),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    0 to "Capability & Compat",
                    1 to "Local Docs (${companionState.indexedLocalDocs.size})",
                    2 to "Privacy & Logs (${companionState.inferenceLogs.size})",
                    3 to "Benchmark (${companionState.benchmarks.size})",
                    4 to "Troubleshoot",
                ).forEach { (idx, label) ->
                    val sel = activeTab == idx
                    Surface(
                        color = if (sel) QazCyan.copy(alpha = 0.22f) else QazTerminalBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (sel) QazCyan else QazCyan.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable { activeTab = idx }
                            .testTag("companion_suite_tab_$idx"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    // Model Compatibility Report (Roadmap 261, 264, 265)
                    if (report != null) {
                        val badgeCol = when (report.compatibility) {
                            RuntimeCompatibilityStatus.COMPATIBLE -> QazEmerald
                            RuntimeCompatibilityStatus.METADATA_ONLY -> QazAmber
                            RuntimeCompatibilityStatus.UNSUPPORTED -> QazCoral
                        }
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, badgeCol.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("companion_compat_report"),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Model Compatibility Report: ${report.compatibility.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeCol,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Arch=${report.architecture} · Tokenizer=${report.tokenizer} · Quant=${report.quantization} · Ctx=${report.contextLength ?: "N/A"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = QazCyan,
                                )
                                Text(
                                    text = "Template: ${report.chatTemplateStatus}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                report.memoryFit?.let { mf ->
                                    Text(
                                        text = "${mf.statusBadge} · KV ~${mf.kvCacheEstimateMb} MB · Compute ~${mf.computeBufferEstimateMb} MB · Reserve ${mf.safetyReserveMb} MB · Rec Ctx=${mf.recommendedMaxContext}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (mf.safeToLoadNow) QazEmerald else QazAmber,
                                    )
                                    Text(
                                        text = mf.summary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (mf.fitsComfortably) QazEmerald else QazAmber,
                                    )
                                    Text(
                                        text = mf.fileSizeWarning,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazAmber,
                                    )
                                }
                                Text(
                                    text = report.runtimeSupportNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Runtime Capability Table (Roadmap 260)
                    Text(
                        text = "Runtime Capability Table (Primary Target: GGUF)",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_capability_table"),
                    ) {
                        QazRuntimeCapabilityMatrix.CAPABILITY_ROWS.forEach { row ->
                            val rowColor = when (row.status) {
                                RuntimeCompatibilityStatus.COMPATIBLE -> QazEmerald
                                RuntimeCompatibilityStatus.METADATA_ONLY -> QazAmber
                                RuntimeCompatibilityStatus.UNSUPPORTED -> QazCoral
                            }
                            Surface(
                                color = QazTerminalBg.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, rowColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(row.formatName, style = MaterialTheme.typography.labelSmall, color = rowColor, fontWeight = FontWeight.Bold)
                                        Text(row.status.label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = rowColor)
                                    }
                                    Text(
                                        text = "Inspect: ${row.inspectorSupport} | On-Device: ${row.embeddedOnDeviceRuntime}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // Known-Good Test Profiles (Roadmap 262, 263)
                    Text(
                        text = "Known-Good GGUF Validation Profiles",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazMagenta,
                        fontWeight = FontWeight.Bold,
                    )
                    QazRuntimeCapabilityMatrix.KNOWN_GOOD_TEST_PROFILES.forEach { prof ->
                        Text(
                            text = "• ${prof.displayName} (${prof.architecture}/${prof.quantization}, ~${prof.approxSizeMb} MB): ${prof.notes}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                1 -> {
                    // Local Document Index & Citations (Roadmap 292-293)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Explicit Offline Document Index (Bounded Citations)",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        OutlinedButton(
                            onClick = onRefreshLocalDocs,
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("companion_refresh_docs_btn"),
                        ) {
                            Text("Scan", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (companionState.selectableLocalDocs.isEmpty()) {
                        Text(
                            text = "No .md/.txt/.kt/.py/.json workspace documents found yet. Tap Scan after creating files in Tier 2-4.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            companionState.selectableLocalDocs.take(10).forEach { rel ->
                                val selected = rel in companionState.indexedLocalDocs
                                Surface(
                                    color = if (selected) QazEmerald.copy(alpha = 0.2f) else QazTerminalBg,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (selected) QazEmerald else QazCyan.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleLocalDoc(rel) }
                                        .testTag("companion_doc_item_$rel"),
                                ) {
                                    Text(
                                        text = "${if (selected) "[✓] " else "[ ] "}$rel",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Privacy, Retention, Auto-Unload, Thermal Throttle & Inference Logs (Roadmap 267, 289-291, 299)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PolicyToggleChip(
                            label = if (companionState.autoUnloadEnabled) "Auto-Unload (${companionState.autoUnloadIdleMinutes}m/RAM): ON" else "Auto-Unload: OFF",
                            enabled = companionState.autoUnloadEnabled,
                            tag = "companion_autounload_toggle",
                            onClick = onToggleAutoUnload,
                        )
                        PolicyToggleChip(
                            label = if (companionState.retainChatHistory) "Retain History: ON" else "Retain History: OFF",
                            enabled = companionState.retainChatHistory,
                            tag = "companion_history_retention_toggle",
                            onClick = onToggleRetainHistory,
                        )
                        PolicyToggleChip(
                            label = if (companionState.thermalThrottleOverride) "Thermal Override: ON" else "Thermal Throttle: AUTO",
                            enabled = !companionState.thermalThrottleOverride,
                            tag = "companion_throttle_override_toggle",
                            onClick = onToggleThermalOverride,
                        )
                        PolicyToggleChip(
                            label = if (companionState.logPromptTextOptIn) "Log Prompts: OPT-IN" else "Log Prompts: REDACTED",
                            enabled = !companionState.logPromptTextOptIn,
                            tag = "companion_log_prompt_toggle",
                            onClick = onToggleLogPrompts,
                        )
                    }
                    companionState.thermalThrottleNote?.let { note ->
                        Text(
                            text = "Power/Thermal Policy: $note",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazAmber,
                        )
                    }
                    Text(
                        text = QazCompanionRecordsStore.ENCRYPTION_TRADEOFF_NOTE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = QazCyan, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Inference Performance Log (Prompts omitted by default)",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (companionState.inferenceLogs.isNotEmpty()) {
                            TextButton(onClick = onClearInferenceLogs) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                            }
                        }
                    }
                    if (companionState.inferenceLogs.isEmpty()) {
                        Text(
                            text = "No inference runs recorded yet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        companionState.inferenceLogs.take(6).forEach { entry ->
                            val tps = entry.tokensPerSec?.let { " · %.1f tok/s".format(it) }.orEmpty()
                            val err = entry.error?.let { " · ERR: ${it.take(60)}" }.orEmpty()
                            val cancelled = if (entry.cancelled) " · CANCELLED" else ""
                            Text(
                                text = "• ${entry.engineLabel} [${entry.modelName}] ${entry.latencyMs}ms$tps$cancelled$err",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (entry.error != null) QazCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                3 -> {
                    // Device-Specific Model Benchmark Page (Roadmap 097)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_benchmark_page"),
                    ) {
                        Text(
                            text = "Device-Specific Model Benchmark (Live Hardware Telemetry)",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = QazModelBenchmarkRunner.DEVICE_SPECIFIC_DISCLAIMER,
                            style = MaterialTheme.typography.labelSmall,
                            color = QazAmber,
                            modifier = Modifier.testTag("companion_benchmark_disclaimer"),
                        )
                        Button(
                            onClick = onRunBenchmark,
                            enabled = companionState.loadedManifest != null && !companionState.isRunningBenchmark && !companionState.isGeneratingReply,
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .testTag("companion_run_benchmark_btn"),
                        ) {
                            Text(
                                text = when {
                                    companionState.isRunningBenchmark -> "Measuring Live Load & Tokens..."
                                    companionState.loadedManifest == null -> "Select a Model to Benchmark"
                                    else -> "Run Device Benchmark (${companionState.loadedManifest.fileName})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        if (companionState.benchmarks.isEmpty()) {
                            Text(
                                text = "No device-specific measurements recorded yet. QAZ never fills in vendor marketing estimates.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            companionState.benchmarks.values.sortedByDescending { it.measuredAtMs }.forEach { bench ->
                                Surface(
                                    color = QazTerminalBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("companion_benchmark_card_${bench.modelName}"),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "${bench.modelName} · Device-Specific Measurement (${bench.engineLabel})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QazEmerald,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Load: ${bench.loadTimeMs} ms | First Token: ${bench.firstTokenDelayMs} ms | Speed: ${"%.1f".format(bench.tokensPerSec)} tok/s",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = QazCyan,
                                        )
                                        Text(
                                            text = "Peak App RAM: ${bench.peakAppMemoryMb} MB | Thermal Trend: ${bench.thermalTrend} | Ctx: ${bench.contextUsed}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    // Pipeline Stage Explainer & Live Runtime Troubleshooting (Roadmap 098, 100)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_troubleshoot_panel"),
                    ) {
                        val diagColor = if (troubleshooting.blockedStageName != null) QazAmber else QazEmerald
                        Surface(
                            color = diagColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, diagColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("companion_troubleshoot_diagnosis"),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = troubleshooting.currentStatusTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = diagColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Cause: ${troubleshooting.rootCauseDetail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Safe Recovery: ${troubleshooting.recoveryGuidance}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazCyan,
                                )
                                if (troubleshooting.recommendedAction != RuntimeRecoveryAction.NONE) {
                                    OutlinedButton(
                                        onClick = {
                                            when (troubleshooting.recommendedAction) {
                                                RuntimeRecoveryAction.OPEN_FOUNDRY -> onOpenFoundry()
                                                RuntimeRecoveryAction.RECHECK_INTEGRITY -> onRecheckIntegrity()
                                                RuntimeRecoveryAction.APPLY_SAFE_PRESET -> onResetSafePreset()
                                                RuntimeRecoveryAction.SWITCH_TO_LOOPBACK -> onSwitchToLoopbackMode()
                                                RuntimeRecoveryAction.LOAD_RUNTIME -> onLoadRuntime()
                                                else -> onRecheckIntegrity()
                                            }
                                        },
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .testTag("companion_troubleshoot_recovery_btn"),
                                    ) {
                                        Text(troubleshooting.recommendedAction.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Model Lifecycle Stage Reference",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazMagenta,
                            fontWeight = FontWeight.Bold,
                        )
                        troubleshooting.stageExplanations.forEach { st ->
                            val stageColor = when {
                                st.failedHere -> QazCoral
                                st.active -> QazCyan
                                st.reached -> QazEmerald
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                color = QazTerminalBg.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, stageColor.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = buildString {
                                            append(st.stageName)
                                            if (st.failedHere) append(" [BLOCKED HERE]")
                                            else if (st.active) append(" [ACTIVE]")
                                            else if (st.reached) append(" [PASS]")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = stageColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = st.meaning,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (companionState.loadedManifest != null) {
                            val stale = companionState.loadedManifest.integrityStale
                            OutlinedButton(
                                onClick = onRecheckIntegrity,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("companion_troubleshoot_rescan_btn"),
                            ) {
                                Text(
                                    text = if (stale) "Rescan SHA-256 Now (Integrity Flag Stale)" else "Rescan Model SHA-256 Digest",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (stale) QazCoral else QazCyan,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * User-facing provenance & model license acceptance dialog before SAF import (Roadmap 298).
 */
@Composable
fun QazModelLicenseConsentDialog(
    onAcceptAndProceed: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Memory, contentDescription = null, tint = QazCyan)
                Text("Model Provenance & License Notice")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("companion_license_dialog")) {
                Text(
                    text = "QAZ GEMSTONE does not bundle third-party model weights. When importing a local GGUF, TFLite, ONNX, or JSON file via SAF:",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "• Verify the file provenance and SHA-256 checksum from its original publisher (e.g., MIT for Microsoft Phi-3 Mini, Apache-2.0 for Qwen/SmolLM2, Llama Community License for Llama-3).",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "• Confirm you have the right to use the model under its license terms.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "• All inspection and inference stays strictly offline/local-only with zero cloud uploads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QazEmerald,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAcceptAndProceed,
                modifier = Modifier.testTag("companion_license_accept_btn"),
            ) {
                Text("Acknowledge & Pick File")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun PolicyToggleChip(
    label: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = if (enabled) QazEmerald.copy(alpha = 0.2f) else QazTerminalBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (enabled) QazEmerald else QazCyan.copy(alpha = 0.3f)),
        modifier = Modifier
            .sizeIn(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (enabled) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
