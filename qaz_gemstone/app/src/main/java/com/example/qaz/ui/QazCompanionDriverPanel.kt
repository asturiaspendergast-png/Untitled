package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.companion.LoopbackDriverKind
import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazLocalInferenceDriver
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.qaz.companion.QazRuntimeCapabilityMatrix

/**
 * Collapsible Offline GGUF Driver, Loopback Auto-Discovery, Inference Controls,
 * and Phi-3-Mini Setup Guide inside QAZ Companion.
 */
@Composable
fun QazCompanionDriverPanel(
    companionState: QazCompanionUiState,
    availableRamBytes: Long?,
    onAutoScanDrivers: () -> Unit,
    onRunBridgeSelfTest: () -> Unit,
    onUpdateInferenceConfig: (QazInferenceConfig) -> Unit,
    onCopySetupCommand: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    onRunStartupSelfTest: () -> Unit = {},
    onResetSafePreset: () -> Unit = {
        onUpdateInferenceConfig(QazInferenceConfig.SAFE_FIRST_RUN_PRESET)
    },
) {
    val diagnostics = remember(
        companionState.loadedManifest,
        companionState.inferenceConfig,
        availableRamBytes,
        companionState.localServerUrl,
        companionState.localServerReachable,
        companionState.activeDriverKind,
        companionState.loopbackModels,
    ) {
        QazLocalInferenceDriver.diagnose(
            manifest = companionState.loadedManifest,
            config = companionState.inferenceConfig,
            availableRamBytes = availableRamBytes,
            localServerUrl = companionState.localServerUrl,
            localServerReachable = companionState.localServerReachable,
            activeDriverKind = companionState.activeDriverKind,
            loopbackModels = companionState.loopbackModels,
        )
    }

    val cfg = companionState.inferenceConfig

    Surface(
        color = QazSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_driver_panel"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = null,
                    tint = QazCyan,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "LOCAL GGUF DRIVERS & PHI-3 BRIDGE",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Honest driver status matrix
            Surface(
                color = QazTerminalBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    if (diagnostics.activeDriverKind != LoopbackDriverKind.NONE) {
                        QazEmerald.copy(alpha = 0.55f)
                    } else {
                        QazAmber.copy(alpha = 0.45f)
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Runtime Mode    : ${companionState.selectedRuntimeMode.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                    )
                    Text(
                        text = "Loopback Driver : ${diagnostics.activeDriverKind.label} (${diagnostics.endpointUrl})",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (diagnostics.activeDriverKind != LoopbackDriverKind.NONE) QazEmerald else QazAmber,
                    )
                    Text(
                        text = "Prompt Template : ${diagnostics.resolvedTemplate.label} · ctx=${QazRuntimeCapabilityMatrix.clampContextLength(cfg.contextLength, companionState.loadedManifest)} · max=${cfg.maxTokens} · topP=${"%.2f".format(cfg.topP)} · rep=${"%.2f".format(cfg.repeatPenalty)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                    )
                    Text(
                        text = "Memory Fit      : ${diagnostics.ramFitNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = diagnostics.embeddedJniStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    companionState.startupSelfTestResult?.let { chk ->
                        Text(
                            text = "Startup Check   : ${if (chk.externalLoopbackReachable) "Loopback OK" else "Loopback Idle"} · ${chk.embeddedNativeDetail}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chk.externalLoopbackReachable) QazEmerald else QazAmber,
                            modifier = Modifier.testTag("companion_startup_selftest_status"),
                        )
                    }
                }
            }

            // Auto-Scan, Startup Check & Model Load Self-Test actions (48dp min touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onAutoScanDrivers,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("companion_autoscan_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = "Auto-Scan Local Ports",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Auto-Scan", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onRunStartupSelfTest,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("companion_startup_selftest_btn"),
                ) {
                    Text("Startup Check", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
                Button(
                    onClick = onRunBridgeSelfTest,
                    enabled = !companionState.isGeneratingReply,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("companion_selftest_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Run Model Load Self-Test",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (companionState.isGeneratingReply) "Testing..." else "Self-Test",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            companionState.autoScanStatus?.let { scanMsg ->
                Text(
                    text = scanMsg,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazCyan,
                )
            }

            companionState.lastBridgeDiagnosticError?.let { err ->
                Surface(
                    color = QazCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazCoral.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_bridge_diagnostic_error"),
                ) {
                    Text(
                        text = "Last Driver Error: $err",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCoral,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            // Safe First-Run Preset summary shown BEFORE advanced tuning controls (Roadmap 093)
            Surface(
                color = if (cfg.isSafeFirstRunPreset) QazEmerald.copy(alpha = 0.14f) else QazAmber.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (cfg.isSafeFirstRunPreset) QazEmerald.copy(alpha = 0.65f) else QazAmber.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_safe_preset_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (cfg.isSafeFirstRunPreset) {
                                "Safe First-Run Preset Active (Beginner Recommended)"
                            } else {
                                "Custom Tuning Active (Advanced)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (cfg.isSafeFirstRunPreset) QazEmerald else QazAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Preset: T=0.7 · max=256 (128-256 safe band) · ctx=${QazRuntimeCapabilityMatrix.clampContextLength(2048, companionState.loadedManifest)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onResetSafePreset,
                        enabled = !cfg.isSafeFirstRunPreset,
                        modifier = Modifier
                            .sizeIn(minHeight = 40.dp)
                            .testTag("companion_reset_safe_preset_btn"),
                    ) {
                        Text("Safe Preset", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (diagnostics.resolvedTemplate == PromptTemplateFamily.UNRESOLVED) {
                Surface(
                    color = QazCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_unresolved_template_warning"),
                ) {
                    Text(
                        text = "Template Unresolved: QAZ will NOT guess Phi-3 for this model. Choose ChatML, TinyLlama/Zephyr, Phi-3, Llama-3, or Raw below.",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCoral,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            // Advanced Inference tuning chips
            Text(
                text = "Advanced Template & Inference Parameters",
                style = MaterialTheme.typography.labelSmall,
                color = QazMagenta,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    PromptTemplateFamily.AUTO,
                    PromptTemplateFamily.CHATML,
                    PromptTemplateFamily.TINYLLAMA_ZEPHYR,
                    PromptTemplateFamily.PHI3,
                    PromptTemplateFamily.LLAMA3,
                    PromptTemplateFamily.RAW,
                ).forEach { tpl ->
                    DriverChoiceChip(
                        label = "Tpl: ${tpl.label}",
                        selected = cfg.templateFamily == tpl,
                        onClick = { onUpdateInferenceConfig(cfg.copy(templateFamily = tpl)) },
                        tag = "driver_tpl_chip_${tpl.name.lowercase()}",
                    )
                }
                listOf(128, 256, 512).forEach { maxTok ->
                    DriverChoiceChip(
                        label = "${maxTok} tok",
                        selected = cfg.maxTokens == maxTok,
                        onClick = { onUpdateInferenceConfig(cfg.copy(maxTokens = maxTok)) },
                    )
                }
                listOf(60, 90, 150).forEach { sec ->
                    DriverChoiceChip(
                        label = "${sec}s timeout",
                        selected = cfg.readTimeoutSec == sec,
                        onClick = { onUpdateInferenceConfig(cfg.copy(readTimeoutSec = sec)) },
                    )
                }
                listOf(0.2f, 0.7f, 1.0f).forEach { temp ->
                    DriverChoiceChip(
                        label = "T=${"%.1f".format(temp)}",
                        selected = kotlin.math.abs(cfg.temperature - temp) < 0.05f,
                        onClick = { onUpdateInferenceConfig(cfg.copy(temperature = temp)) },
                    )
                }
                listOf(0.8f, 0.9f, 0.95f).forEach { tp ->
                    DriverChoiceChip(
                        label = "topP=${"%.2f".format(tp)}",
                        selected = kotlin.math.abs(cfg.topP - tp) < 0.03f,
                        onClick = { onUpdateInferenceConfig(cfg.copy(topP = tp)) },
                    )
                }
                listOf(1.0f, 1.1f, 1.25f).forEach { rp ->
                    DriverChoiceChip(
                        label = "rep=${"%.2f".format(rp)}",
                        selected = kotlin.math.abs(cfg.repeatPenalty - rp) < 0.03f,
                        onClick = { onUpdateInferenceConfig(cfg.copy(repeatPenalty = rp)) },
                    )
                }
                listOf(512, 1024, 2048, 4096).forEach { ctx ->
                    val clamped = QazRuntimeCapabilityMatrix.clampContextLength(ctx, companionState.loadedManifest)
                    if (clamped == ctx) {
                        DriverChoiceChip(
                            label = "ctx=$ctx",
                            selected = cfg.contextLength == ctx,
                            onClick = { onUpdateInferenceConfig(cfg.copy(contextLength = ctx)) },
                        )
                    }
                }
            }

            // Custom Stop Sequences input (Roadmap 273)
            var stopDraft by rememberSaveable(cfg.customStopSequences) {
                mutableStateOf(cfg.customStopSequences.joinToString(", "))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = stopDraft,
                    onValueChange = { stopDraft = it },
                    label = { Text("Custom Stop Sequences (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_custom_stops_input"),
                )
                OutlinedButton(
                    onClick = {
                        val parsed = stopDraft.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        onUpdateInferenceConfig(cfg.copy(customStopSequences = parsed))
                    },
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("companion_apply_stops_btn"),
                ) {
                    Text("Set", style = MaterialTheme.typography.labelSmall)
                }
            }

            // Ready-to-copy offline setup recipes for Phi-3-mini Q4_K_M
            Text(
                text = "Offline Phi-3 Setup Commands (Tap to Copy)",
                style = MaterialTheme.typography.labelSmall,
                color = QazEmerald,
                fontWeight = FontWeight.SemiBold,
            )
            CopyableBridgeCommandRow(
                title = "1. llama.cpp server (:8080)",
                command = diagnostics.llamaServerLaunchCmd,
                tag = "companion_copy_llama_cmd",
                onCopy = { onCopySetupCommand("llama-server command", diagnostics.llamaServerLaunchCmd) },
            )
            CopyableBridgeCommandRow(
                title = "2. USB PC Offload Bridge (0 phone RAM)",
                command = diagnostics.adbReverseCmd,
                tag = "companion_copy_adb_cmd",
                onCopy = { onCopySetupCommand("adb reverse command", diagnostics.adbReverseCmd) },
            )
            CopyableBridgeCommandRow(
                title = "3. Ollama local daemon (:11434)",
                command = diagnostics.ollamaBridgeCmd,
                tag = "companion_copy_ollama_cmd",
                onCopy = { onCopySetupCommand("Ollama command", diagnostics.ollamaBridgeCmd) },
            )
        }
    }
}

@Composable
private fun DriverChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String? = null,
) {
    val baseModifier = Modifier
        .sizeIn(minHeight = 36.dp)
        .clickable(onClick = onClick)
    Surface(
        color = if (selected) QazCyan.copy(alpha = 0.22f) else QazTerminalBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) QazCyan else QazCyan.copy(alpha = 0.35f)),
        modifier = if (tag != null) baseModifier.testTag(tag) else baseModifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun CopyableBridgeCommandRow(
    title: String,
    command: String,
    tag: String,
    onCopy: () -> Unit,
) {
    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = QazEmerald,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = command,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy $title",
                tint = QazCyan,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
