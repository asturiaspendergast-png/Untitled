package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.power.AccessibleStatusLevel
import com.example.qaz.power.AdaptiveRenderPreset
import com.example.qaz.power.DeviceCapabilityProfile
import com.example.qaz.power.FrameTelemetrySnapshot
import com.example.qaz.power.FrameTelemetrySurface
import com.example.qaz.power.LiveWorkloadSummary
import com.example.qaz.power.QazAccessibilityAuditor
import com.example.qaz.power.QazAdaptivePerformanceEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazMuted
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet

fun statusLevelAccent(level: AccessibleStatusLevel): Color = when (level) {
    AccessibleStatusLevel.OK -> QazEmerald
    AccessibleStatusLevel.INFO -> QazCyan
    AccessibleStatusLevel.WARN -> QazAmber
    AccessibleStatusLevel.CRITICAL -> QazCoral
    AccessibleStatusLevel.IDLE -> QazMuted
}

/**
 * Visible keyboard / D-pad focus ring modifier for desktop controls & dialogs (Roadmap 437).
 */
fun Modifier.qazKeyboardFocusRing(
    accent: Color = QazCyan,
    cornerRadiusDp: Int = 12,
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { focused = it.isFocused }
        .focusable()
        .then(
            if (focused) {
                Modifier.border(2.dp, accent, RoundedCornerShape(cornerRadiusDp.dp))
            } else {
                Modifier
            }
        )
}

/**
 * Color-blind-safe status pill pairing shape glyph + text tag + color (Roadmap 433).
 */
@Composable
fun QazAccessibleStatusPill(
    level: AccessibleStatusLevel,
    detail: String? = null,
    colorBlindSafeBadges: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val accent = statusLevelAccent(level)
    val label = if (colorBlindSafeBadges) {
        level.formattedBadge(detail)
    } else {
        detail ?: level.textTag
    }
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier.semantics {
            contentDescription = "${level.spokenLabel}${if (!detail.isNullOrBlank()) ": $detail" else ""}"
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

/**
 * Power Manager: Adaptive Rendering Preset card with Auto Low-Resource explanation,
 * glass fallback path, adaptive FPS target, and thermal callback indicator (Roadmap 403, 407-408, 411, 423, 449, 450).
 */
@Composable
fun PowerAdaptiveRenderPresetCard(
    capability: DeviceCapabilityProfile,
    colorBlindSafeBadges: Boolean,
    onSelectRenderPreset: (AdaptiveRenderPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("power_adaptive_render_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = QazMagenta, modifier = Modifier.size(18.dp))
                    Text("Adaptive Rendering Preset", style = MaterialTheme.typography.titleMedium, color = QazMagenta)
                }
                QazAccessibleStatusPill(
                    level = if (capability.autoLowResourceActive) AccessibleStatusLevel.WARN else AccessibleStatusLevel.OK,
                    detail = capability.effectivePreset.shortBadge,
                    colorBlindSafeBadges = colorBlindSafeBadges,
                    modifier = Modifier.testTag("power_effective_preset_badge"),
                )
            }

            Text(
                text = "Glass: ${capability.glassRenderingPathLabel} · Motion Target: ${capability.motionTargetFps} fps · Layers <= ${capability.overdrawLayerBudget}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = QazCyan,
            )
            Text(
                text = "Display: ${capability.displaySizeClass.label} (${capability.displayWidthDp}×${capability.displayHeightDp}dp) · Thermal Monitor: ${capability.thermalMonitoringModeLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = QazMuted,
            )

            capability.autoLowResourceReason?.let { reason ->
                Surface(
                    color = QazAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("power_auto_low_resource_banner"),
                ) {
                    Text(
                        text = if (capability.userOverrodeAutoPreset) {
                            "Recommended Low Resource ($reason) — manual override (${capability.effectivePreset.displayName}) active."
                        } else {
                            "Auto Low Resource active: $reason. Tap Balanced or High Fidelity below to override."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = QazAmber,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            AdaptiveRenderPreset.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { preset ->
                        val selected = preset == capability.requestedPreset
                        Surface(
                            color = if (selected) QazMagenta.copy(alpha = 0.22f) else QazTerminalBg.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .qazKeyboardFocusRing(QazMagenta)
                                .clickable { onSelectRenderPreset(preset) }
                                .testTag("render_preset_${preset.name.lowercase()}"),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazMuted,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Reversible: switching presets adjusts rendering & budgets only — never deletes user data or alters desktop layout.",
                style = MaterialTheme.typography.labelSmall,
                color = QazMuted,
            )
        }
    }
}

/**
 * Power Manager: Live Workload Card, Memory Budget Caps, Module Reduction Notices,
 * Safe Background Policy & Copy Redacted Status Summary (Roadmap 415, 416, 439, 440, 441).
 */
@Composable
fun PowerLiveWorkloadAndBudgetCard(
    workload: LiveWorkloadSummary,
    capability: DeviceCapabilityProfile,
    colorBlindSafeBadges: Boolean,
    onCopyRedactedStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val budget = capability.memoryBudget
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("power_live_workload_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(18.dp))
                    Text("Live QAZ Workload & Memory Budgets", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
                }
                QazAccessibleStatusPill(
                    level = AccessibleStatusLevel.INFO,
                    detail = "${workload.activeModuleCount} active",
                    colorBlindSafeBadges = colorBlindSafeBadges,
                )
            }

            workload.rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.moduleName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "CPU: ${row.cpuEstimate} · Mem: ${row.memoryEstimate} · Audio: ${row.audioUsage}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazMuted,
                        )
                    }
                    QazAccessibleStatusPill(
                        level = row.statusLevel,
                        colorBlindSafeBadges = colorBlindSafeBadges,
                    )
                }
            }

            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("power_memory_budget_box"),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Module Memory Budgets (${budget.rationale})",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Icons: ${budget.iconCacheMaxKb / 1024} MB · Terminal: ${budget.terminalScrollbackMaxLines} lines · Media: ${budget.mediaBufferMaxKb / 1024} MB · AI Context: ${budget.aiContextMaxTokens} tok",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = workload.backgroundPolicySummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = QazMuted,
                    )
                }
            }

            if (capability.reductionNotices.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Active Module Reductions & Reasons", style = MaterialTheme.typography.labelMedium, color = QazAmber)
                    capability.reductionNotices.forEach { notice ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            QazAccessibleStatusPill(notice.level, notice.status, colorBlindSafeBadges)
                            Text(
                                text = "${notice.moduleName}: ${notice.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = QazMuted,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PowerCopyRedactedStatusCard(
    onCopyRedactedStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("power_redacted_status_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Local Status Summary (Privacy-Redacted)", style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.Bold)
            Text(
                text = "Copies hardware, power, preset, and frame metrics while stripping private file paths and SAF URIs.",
                style = MaterialTheme.typography.bodySmall,
                color = QazMuted,
            )
            OutlinedButton(
                onClick = onCopyRedactedStatus,
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .qazKeyboardFocusRing(QazCyan)
                    .testTag("power_copy_redacted_status_btn"),
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Copy Redacted Status Summary", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/**
 * Power Manager: Per-feature honest OS capability & limitation disclosures (Roadmap 422, 448).
 */
@Composable
fun PowerPerFeatureDisclosuresCard(modifier: Modifier = Modifier) {
    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("power_feature_disclosures_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "What Every Power Feature Can & Cannot Control",
                style = MaterialTheme.typography.labelMedium,
                color = QazAmber,
                fontWeight = FontWeight.Bold,
            )
            QazAdaptivePerformanceEngine.powerFeatureDisclosures.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.featureTitle, style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.SemiBold)
                    Text("Can: ${item.qazCanControl}", style = MaterialTheme.typography.bodySmall, color = QazEmerald)
                    Text("Cannot: ${item.qazCannotControl}", style = MaterialTheme.typography.bodySmall, color = QazMuted)
                }
            }
        }
    }
}

/**
 * System HUD: Device Capability, Frame-Time Telemetry, Dropped Frames, One UI vs Emulator Matrix & Thresholds
 * (Roadmap 401, 402, 409, 410, 419, 428, 430, 445, 447).
 */
@Composable
fun HudDeviceCapabilityAndFramesCard(
    capability: DeviceCapabilityProfile,
    frameTelemetry: FrameTelemetrySnapshot,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HudSectionCard(
            title = "Device Capabilities & Adaptive Layout Mode",
            accent = QazMagenta,
            testTag = "hud_card_capabilities",
        ) {
            capability.runtimeFeatureSupport.forEach { (k, v) ->
                HudMetricRow(k, v)
            }
            HudMetricRow(
                "Adaptive Preset",
                "${capability.effectivePreset.displayName} (Req=${capability.requestedPreset.shortBadge} · Target ${capability.motionTargetFps}fps)",
            )
            HudMetricRow(
                "Visualizer Policy",
                if (capability.visualizerActive) {
                    "${capability.visualizerFrameDelayMs}ms${if (capability.visualizerThrottled) " (Throttled)" else ""}"
                } else {
                    "Paused (${capability.visualizerThrottleReason ?: "Policy"})"
                },
            )
            HudMetricRow(
                "AI Thermal Scale",
                if (capability.inferencePausedForThermal) "Paused (Thermal)" else "${(capability.inferenceThroughputScale * 100).toInt()}%",
            )
        }

        HudSectionCard(
            title = "Frame-Time Telemetry & Dropped Frames",
            accent = QazCyan,
            testTag = "hud_card_frame_telemetry",
        ) {
            HudMetricRow("Total Dropped Frames", "${frameTelemetry.totalDroppedFrames}")
            FrameTelemetrySurface.entries.forEach { surface ->
                val st = frameTelemetry.statsFor(surface)
                HudMetricRow(
                    surface.label,
                    if (st.sampleCount == 0) {
                        "No samples yet"
                    } else {
                        "avg ${String.format(java.util.Locale.US, "%.1f", st.avgFrameMs)}ms · p95 ${String.format(java.util.Locale.US, "%.1f", st.p95FrameMs)}ms · drop ${st.droppedFrames}"
                    },
                )
            }
        }

        HudSectionCard(
            title = "Device Matrix & Performance Acceptance Thresholds",
            accent = QazViolet,
            testTag = "hud_card_device_matrix",
        ) {
            QazAdaptivePerformanceEngine.deviceCompatibilityMatrix.forEach { row ->
                HudMetricRow(row.deviceClass, "${row.verificationStatus} · ${row.blurAndGlassPath}")
            }
            QazAdaptivePerformanceEngine.performanceAcceptanceThresholds.forEach { spec ->
                HudMetricRow(
                    spec.deviceClass,
                    "${spec.targetDesktopFps}fps · p95 <= ${spec.maxP95FrameMs}ms · icons <= ${spec.maxIconCacheMb}MB (${spec.measurementEvidence})",
                )
            }
        }
    }
}

/**
 * Settings Screen: Phase 09 Performance, Device Adaptation, Accessibility Scale Check & External SAF Workspace
 * (Roadmap 403, 425, 427, 431-436, 438).
 */
@Composable
fun SettingsPhase9AdaptationCard(
    preferences: QazUserPreferences,
    capability: DeviceCapabilityProfile,
    onSelectAdaptiveRenderPreset: (AdaptiveRenderPreset) -> Unit,
    onSetReduceTransparency: (Boolean) -> Unit,
    onSetOneHandedMode: (Boolean) -> Unit,
    onSetColorBlindSafeBadges: (Boolean) -> Unit,
    onSetTerminalLineSpacingExtraSp: (Int) -> Unit,
    onSetTerminalHighContrast: (Boolean) -> Unit,
    onSetReduceBackgroundTerminalPolling: (Boolean) -> Unit,
    onSelectGlassContrastMode: (GlassContrastMode) -> Unit,
    onPickExternalWorkspaceSaf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val audit = remember(
        density.fontScale,
        capability.densityDpi,
        preferences.desktopIconSizeDp,
        preferences.terminalFontSizeSp,
        preferences.terminalLineSpacingExtraSp,
        preferences.reduceTransparency,
        preferences.glassContrastMode,
        preferences.colorBlindSafeBadges,
    ) {
        QazAccessibilityAuditor.audit(
            fontScale = density.fontScale,
            densityDpi = capability.densityDpi ?: 420,
            desktopIconSizeDp = preferences.desktopIconSizeDp,
            terminalFontSizeSp = preferences.terminalFontSizeSp,
            terminalLineSpacingExtraSp = preferences.terminalLineSpacingExtraSp,
            reduceTransparency = preferences.reduceTransparency,
            highContrastIcons = preferences.glassContrastMode == GlassContrastMode.HIGH_CONTRAST_LOW_GLOW.name,
            colorBlindSafeBadges = preferences.colorBlindSafeBadges,
        )
    }

    val activeRenderPreset = AdaptiveRenderPreset.fromNameOrDefault(preferences.adaptiveRenderPreset)
    val highContrastIconsOn = preferences.glassContrastMode == GlassContrastMode.HIGH_CONTRAST_LOW_GLOW.name

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_phase9_adaptation_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.AccessibilityNew, contentDescription = null, tint = QazCyan, modifier = Modifier.size(20.dp))
                Text("Performance, Adaptation & Accessibility (Phase 09)", style = MaterialTheme.typography.titleMedium, color = QazCyan)
            }

            Text("Adaptive Rendering Preset (Reversible)", style = MaterialTheme.typography.labelMedium, color = QazMagenta)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AdaptiveRenderPreset.entries.forEach { preset ->
                    val selected = preset == activeRenderPreset
                    Surface(
                        color = if (selected) QazMagenta.copy(alpha = 0.22f) else QazTerminalBg.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .qazKeyboardFocusRing(QazMagenta)
                            .clickable { onSelectAdaptiveRenderPreset(preset) }
                            .testTag("settings_render_preset_${preset.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                            Text(
                                text = preset.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            SettingsToggleRow(
                title = "Reduce Transparency",
                subtitle = "Use solid high-legibility panels instead of translucent blur/glass",
                checked = preferences.reduceTransparency,
                testTag = "settings_reduce_transparency_switch",
                onCheckedChange = onSetReduceTransparency,
            )

            SettingsToggleRow(
                title = "High-Contrast Low-Glow Icons",
                subtitle = "Lower neon bloom and strengthen glyph edges across desktop coins",
                checked = highContrastIconsOn,
                testTag = "settings_high_contrast_icons_switch",
                onCheckedChange = { enabled ->
                    onSelectGlassContrastMode(
                        if (enabled) GlassContrastMode.HIGH_CONTRAST_LOW_GLOW else GlassContrastMode.STANDARD
                    )
                },
            )

            SettingsToggleRow(
                title = "One-Handed Layout Mode",
                subtitle = "Bring primary navigation & terminal controls into lower thumb reach",
                checked = preferences.oneHandedMode,
                testTag = "settings_one_handed_switch",
                onCheckedChange = onSetOneHandedMode,
            )

            SettingsToggleRow(
                title = "Color-Blind-Safe Status Indicators",
                subtitle = "Always pair shape glyphs (● ▲ ■) and text labels alongside colors",
                checked = preferences.colorBlindSafeBadges,
                testTag = "settings_color_blind_badges_switch",
                onCheckedChange = onSetColorBlindSafeBadges,
            )
        }
    }
}

/**
 * Settings Screen (Part 2): Terminal Spacing & High Contrast, Background Terminal Polling,
 * SAF External Workspace Picker & Live Accessibility Scale Check (Roadmap 425, 427, 432, 436).
 */
@Composable
fun SettingsPhase9TerminalAndAuditCard(
    preferences: QazUserPreferences,
    capability: DeviceCapabilityProfile,
    onSetTerminalLineSpacingExtraSp: (Int) -> Unit,
    onSetTerminalHighContrast: (Boolean) -> Unit,
    onSetReduceBackgroundTerminalPolling: (Boolean) -> Unit,
    onPickExternalWorkspaceSaf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val audit = remember(
        density.fontScale,
        capability.densityDpi,
        preferences.desktopIconSizeDp,
        preferences.terminalFontSizeSp,
        preferences.terminalLineSpacingExtraSp,
        preferences.reduceTransparency,
        preferences.glassContrastMode,
        preferences.colorBlindSafeBadges,
    ) {
        QazAccessibilityAuditor.audit(
            fontScale = density.fontScale,
            densityDpi = capability.densityDpi ?: 420,
            desktopIconSizeDp = preferences.desktopIconSizeDp,
            terminalFontSizeSp = preferences.terminalFontSizeSp,
            terminalLineSpacingExtraSp = preferences.terminalLineSpacingExtraSp,
            reduceTransparency = preferences.reduceTransparency,
            highContrastIcons = preferences.glassContrastMode == GlassContrastMode.HIGH_CONTRAST_LOW_GLOW.name,
            colorBlindSafeBadges = preferences.colorBlindSafeBadges,
        )
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_phase9_terminal_audit_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Terminal Ergonomics, Polling & Scale Audit", style = MaterialTheme.typography.titleMedium, color = QazEmerald)

            SettingsToggleRow(
                title = "High-Contrast Terminal Palette",
                subtitle = "Boost terminal foreground/background contrast for bright lighting",
                checked = preferences.terminalHighContrast,
                testTag = "settings_terminal_high_contrast_switch",
                onCheckedChange = onSetTerminalHighContrast,
            )

            Text(
                text = "Terminal Line Spacing (+${preferences.terminalLineSpacingExtraSp}sp extra)",
                style = MaterialTheme.typography.labelMedium,
                color = QazEmerald,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Tight +0", 2 to "Std +2", 4 to "Relaxed +4", 6 to "Wide +6").forEach { (spVal, label) ->
                    val selected = preferences.terminalLineSpacingExtraSp == spVal
                    Surface(
                        color = if (selected) QazEmerald.copy(alpha = 0.22f) else QazTerminalBg.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .qazKeyboardFocusRing(QazEmerald)
                            .clickable { onSetTerminalLineSpacingExtraSp(spVal) }
                            .testTag("settings_terminal_spacing_$spVal"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            SettingsToggleRow(
                title = "Reduce Background Terminal Polling",
                subtitle = "Slow down nonessential telemetry polling while Terminal is not active",
                checked = preferences.reduceBackgroundTerminalPolling,
                testTag = "settings_reduce_bg_term_polling_switch",
                onCheckedChange = onSetReduceBackgroundTerminalPolling,
            )

            OutlinedButton(
                onClick = onPickExternalWorkspaceSaf,
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .qazKeyboardFocusRing(QazCyan)
                    .testTag("settings_pick_saf_workspace_btn"),
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Select External User Workspace via SAF", style = MaterialTheme.typography.labelSmall)
            }

            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (audit.passedAll) QazEmerald.copy(alpha = 0.55f) else QazAmber.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_a11y_scale_check_card"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Accessibility Scale Check", style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                        QazAccessibleStatusPill(
                            level = if (audit.passedAll) AccessibleStatusLevel.OK else AccessibleStatusLevel.WARN,
                            detail = "${String.format(java.util.Locale.US, "%.2fx", audit.fontScale)} font",
                            colorBlindSafeBadges = preferences.colorBlindSafeBadges,
                        )
                    }
                    audit.items.forEach { finding ->
                        Text(
                            text = "${finding.level.shapeGlyph} ${finding.component}: ${finding.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = QazMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .qazKeyboardFocusRing(QazCyan, cornerRadiusDp = 16)
                .testTag(testTag),
        )
    }
}
