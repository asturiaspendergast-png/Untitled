package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.power.AdaptiveRenderPreset
import com.example.qaz.power.DeviceCapabilityProfile
import com.example.qaz.power.LiveWorkloadSummary
import com.example.qaz.power.PowerActionId
import com.example.qaz.power.PowerPolicy
import com.example.qaz.power.PowerPolicyConfig
import com.example.qaz.power.PowerProfile
import com.example.qaz.power.PowerRecommendation
import com.example.qaz.power.PowerSample
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.TelemetryFormatters
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMuted
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet

@Composable
fun PowerManagerScreen(
    snapshot: DeviceSnapshot,
    powerPolicy: PowerPolicyConfig,
    recommendations: List<PowerRecommendation>,
    activePtyCount: Int,
    openFloatingWindowCount: Int,
    isMediaPlaying: Boolean,
    isX11Running: Boolean,
    onSelectProfile: (PowerProfile) -> Unit,
    onExecuteAction: (PowerActionId) -> Unit,
    onTrimScrollback: () -> Unit,
    onPauseMedia: () -> Unit,
    onStopX11: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenHud: () -> Unit,
    onOpenAndroidPowerSettings: () -> Unit,
    modifier: Modifier = Modifier,
    powerHistory: List<PowerSample> = emptyList(),
    onTrimCaches: () -> Unit = {},
    onExportDiagnostics: () -> Unit = {},
    capability: DeviceCapabilityProfile = DeviceCapabilityProfile(),
    liveWorkload: LiveWorkloadSummary = LiveWorkloadSummary(),
    colorBlindSafeBadges: Boolean = true,
    onSelectRenderPreset: (AdaptiveRenderPreset) -> Unit = {},
    onCopyRedactedStatus: () -> Unit = {},
) {
    var compareMatrixExpanded by rememberSaveable { mutableStateOf(false) }
    val p = snapshot.power
    val m = snapshot.memory
    val s = snapshot.storage
    val batteryLabel = p.batteryPercent?.let { "$it%" } ?: (p.batteryReason ?: "Unavailable")
    val thermalAccent = thermalAccentColor(p.thermalState)
    val ramUsedPct = TelemetryFormatters.calculateUsedPercent(m.deviceTotalBytes, m.deviceAvailableBytes)
    val storageUsedPct = TelemetryFormatters.calculateUsedPercent(s.internalAppVolumeTotalBytes, s.internalAppVolumeAvailableBytes)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("power_manager_screen"),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header Summary Card
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("power_header_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "QAZ Power Manager",
                                style = MaterialTheme.typography.titleMedium,
                                color = QazAmber,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Profile: ${powerPolicy.profile.displayName} · Captured ${TelemetryFormatters.formatTimestamp(snapshot.capturedAtMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazMuted,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onOpenHud,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("power_open_hud_btn"),
                            ) {
                                Icon(Icons.Default.Dashboard, contentDescription = "Open Full System HUD", tint = QazCyan)
                            }
                            IconButton(
                                onClick = onRefreshTelemetry,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("power_refresh_btn"),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh Power Telemetry", tint = QazAmber)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeaderStatPill("Battery", batteryLabel, QazCyan, Modifier.weight(1f))
                        HeaderStatPill("Source", "${p.chargingState.label} (${p.powerSource.label})", QazEmerald, Modifier.weight(1f))
                        HeaderStatPill("Thermal", p.thermalState.label, thermalAccent, Modifier.weight(1f))
                    }
                }
            }
        }

        // 4 Power Profile Selector
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("power_profile_selector"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("QAZ App-Local Power Profile", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                    Text(
                        text = "Active policy: ${powerPolicy.summaryLine}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazEmerald,
                        modifier = Modifier.testTag("power_policy_summary"),
                    )
                    PowerProfile.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { profile ->
                                val selected = profile == powerPolicy.profile
                                Surface(
                                    color = if (selected) QazCyan.copy(alpha = 0.22f) else QazTerminalBg.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectProfile(profile) }
                                        .testTag("power_profile_${profile.name.lowercase()}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = profile.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = profile.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = QazMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (compareMatrixExpanded) "Profile Policy Matrix (Showing 4)" else "Compare All 4 Profile Policies",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazAmber,
                        )
                        OutlinedButton(
                            onClick = { compareMatrixExpanded = !compareMatrixExpanded },
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("power_compare_toggle"),
                        ) {
                            Text(if (compareMatrixExpanded) "Hide Matrix" else "Compare", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (compareMatrixExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PowerProfile.entries.forEach { prof ->
                                val cfg = PowerPolicy.forProfile(prof)
                                Text(
                                    text = "${prof.displayName}: ${cfg.telemetryIntervalMs / 1000}s poll · ${cfg.terminalScrollbackChars / 1000}k buf · viz ${cfg.visualizerDelayMs}ms · bg=${cfg.backgroundDiagnosticsEnabled}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (prof == powerPolicy.profile) QazCyan else QazMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Phase 09: Adaptive Rendering Preset & Capability Status (403, 407-408, 423, 449, 450)
        item {
            PowerAdaptiveRenderPresetCard(
                capability = capability,
                colorBlindSafeBadges = colorBlindSafeBadges,
                onSelectRenderPreset = onSelectRenderPreset,
            )
        }

        // Phase 09: Live Workload & Memory Budgets (415, 416, 440, 441)
        item {
            PowerLiveWorkloadAndBudgetCard(
                workload = liveWorkload,
                capability = capability,
                colorBlindSafeBadges = colorBlindSafeBadges,
                onCopyRedactedStatus = onCopyRedactedStatus,
            )
        }

        // Phase 09: Copyable Privacy-Redacted Local Status Summary (439)
        item {
            PowerCopyRedactedStatusCard(
                onCopyRedactedStatus = onCopyRedactedStatus,
            )
        }

        // Live Telemetry History Sparkline Card
        item {
            PowerSparklineCard(
                history = powerHistory,
                currentRamPct = ramUsedPct?.toFloat() ?: 0f,
                currentBatteryPct = p.batteryPercent,
            )
        }

        // Live Metric Cards Grid (Battery, Thermal, Device Memory, QAZ App Memory, Storage, QAZ Workload)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoCol = maxWidth >= 560.dp
                val cards: List<@Composable (Modifier) -> Unit> = listOf(
                    { mod ->
                        PowerLiveCard(
                            title = "Battery",
                            accent = QazCyan,
                            testTag = "power_card_battery",
                            modifier = mod,
                        ) {
                            HudMetricRow("Charge", batteryLabel)
                            HudMetricRow("Charging", "${p.chargingState.label} · ${p.powerSource.label}")
                            HudMetricRow("Temp / Volt", "${TelemetryFormatters.formatCelsiusTenths(p.temperatureTenthsC)} · ${TelemetryFormatters.formatVoltageMv(p.voltageMv)}")
                            HudMetricRow("Health", p.batteryHealthLabel)
                        }
                    },
                    { mod ->
                        PowerLiveCard(
                            title = "Thermal",
                            accent = thermalAccent,
                            testTag = "power_card_thermal",
                            modifier = mod,
                        ) {
                            HudMetricRow("Headroom", p.thermalState.label)
                            HudMetricRow("Detail", p.thermalReason ?: "Reported via PowerManager (API ${snapshot.os.sdkInt})")
                            HudMetricRow("OS Saver", when (p.batterySaverEnabled) {
                                true -> "System Battery Saver ON"
                                false -> "System Battery Saver OFF"
                                null -> "Unavailable"
                            })
                        }
                    },
                    { mod ->
                        PowerLiveCard(
                            title = "Device Memory",
                            accent = QazViolet,
                            testTag = "power_card_device_mem",
                            modifier = mod,
                        ) {
                            HudMetricRow("Total / Free", "${TelemetryFormatters.formatBytes(m.deviceTotalBytes)} / ${TelemetryFormatters.formatBytes(m.deviceAvailableBytes)}")
                            HudMetricRow("Pressure", "${TelemetryFormatters.formatPercent(ramUsedPct)} used · Low=${m.isLowMemory?.toString() ?: "N/A"}")
                            m.memoryReason?.let { HudNote(it) }
                        }
                    },
                    { mod ->
                        PowerLiveCard(
                            title = "QAZ App Memory",
                            accent = QazEmerald,
                            testTag = "power_card_app_mem",
                            modifier = mod,
                        ) {
                            HudMetricRow("Process PSS", TelemetryFormatters.formatKbAsMb(m.appPssKb))
                            HudMetricRow("Private Dirty", TelemetryFormatters.formatKbAsMb(m.appPrivateDirtyKb))
                            HudMetricRow("JVM Heap", "${TelemetryFormatters.formatBytes(m.jvmUsedBytes)} / ${TelemetryFormatters.formatBytes(m.jvmMaxBytes)}")
                        }
                    },
                    { mod ->
                        PowerLiveCard(
                            title = "Storage",
                            accent = QazEmerald,
                            testTag = "power_card_storage",
                            modifier = mod,
                        ) {
                            HudMetricRow("Volume Free", "${TelemetryFormatters.formatBytes(s.internalAppVolumeAvailableBytes)} / ${TelemetryFormatters.formatBytes(s.internalAppVolumeTotalBytes)}")
                            HudMetricRow("Used / QAZ Home", "${TelemetryFormatters.formatPercent(storageUsedPct)} · ${TelemetryFormatters.formatBytes(s.qazHomeBytes)}")
                            HudMetricRow("SAF Mounts", "${s.safMountCount} (${s.safActiveGrantCount} granted)")
                        }
                    },
                    { mod ->
                        PowerLiveCard(
                            title = "QAZ Workload",
                            accent = QazAmber,
                            testTag = "power_card_workload",
                            modifier = mod,
                        ) {
                            HudMetricRow("PTY / Floating", "$activePtyCount shells · $openFloatingWindowCount windows")
                            HudMetricRow("SkullGems v1.0", if (isMediaPlaying) "Playing (Viz ${if (powerPolicy.previewRefreshEnabled) "ON" else "OFF"})" else "Idle")
                            HudMetricRow("X11 Host", if (isX11Running) "Listening :${snapshot.health.x11Port}" else "Stopped")
                            HudMetricRow("Backend", snapshot.health.ptyBackendLabel)
                        }
                    },
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (twoCol) {
                        cards.chunked(2).forEach { rowCards ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowCards.forEach { card -> card(Modifier.weight(1f)) }
                                if (rowCards.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        cards.forEach { card -> card(Modifier.fillMaxWidth()) }
                    }
                }
            }
        }

        // Optimization Actions & Recommendations
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("power_actions_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("App-Local Optimization Actions", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onTrimScrollback,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("power_action_trim"),
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Trim Shell Cache", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onPauseMedia,
                            enabled = isMediaPlaying,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("power_action_pause_media"),
                        ) {
                            Icon(Icons.Default.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Pause Media", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onStopX11,
                            enabled = isX11Running,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("power_action_stop_x11"),
                        ) {
                            Icon(Icons.Default.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Stop X11 Host", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = onOpenAndroidPowerSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = QazCyan.copy(alpha = 0.2f), contentColor = QazCyan),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("power_open_android_settings"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("OS Battery Settings", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onTrimCaches,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("power_action_trim_cache"),
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Trim Idle Caches", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onExportDiagnostics,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("power_export_json_btn"),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Export Diag JSON", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Dynamic Recommendations
        items(recommendations, key = { it.id }) { rec ->
            val recColor = when (rec.severity) {
                "WARN" -> QazCoral
                "OK" -> QazEmerald
                else -> QazCyan
            }
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, recColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = recColor, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(rec.title, style = MaterialTheme.typography.labelMedium, color = recColor, fontWeight = FontWeight.Bold)
                        Text(rec.detail, style = MaterialTheme.typography.bodySmall, color = QazMuted)
                    }
                    if (rec.actionId != null && rec.actionLabel != null) {
                        OutlinedButton(
                            onClick = { onExecuteAction(rec.actionId) },
                            modifier = Modifier.sizeIn(minHeight = 48.dp),
                        ) {
                            Text(rec.actionLabel, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Phase 09: Per-Feature Power Capability & OS Limitation Explanations (422, 448)
        item {
            PowerPerFeatureDisclosuresCard()
        }

        // Explicit OS Limitations Disclosure Card
        item {
            QazThermalGovernorAndBenchCard(snapshot = snapshot)
        }

        item {
            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("power_os_limits_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Android OS & Sandbox Boundaries",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazAmber,
                        fontWeight = FontWeight.Bold,
                    )
                    PowerPolicy.osLimitationDisclosures.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall, color = QazMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = QazTerminalBg.copy(alpha = 0.72f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = QazMuted)
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun PowerLiveCard(
    title: String,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    HudSectionCard(
        title = title,
        accent = accent,
        testTag = testTag,
        modifier = modifier,
        content = content,
    )
}

@Composable
private fun PowerSparklineCard(
    history: List<PowerSample>,
    currentRamPct: Float,
    currentBatteryPct: Int?,
) {
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("power_sparkline_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Telemetry Sparkline (${history.size}/60 samples)",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazEmerald,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "RAM ${currentRamPct.toInt()}% · Bat ${currentBatteryPct ?: "?"}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazCyan,
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
            ) {
                val samples = if (history.isNotEmpty()) history else listOf(
                    PowerSample(0L, 0f, currentRamPct, currentBatteryPct, 0)
                )
                val stepX = if (samples.size <= 1) size.width else size.width / (samples.size - 1).toFloat()
                // Baseline 50% dashed-style guide
                drawLine(
                    color = QazBorder.copy(alpha = 0.6f),
                    start = Offset(0f, size.height * 0.5f),
                    end = Offset(size.width, size.height * 0.5f),
                    strokeWidth = 1.5f,
                )
                if (samples.size == 1) {
                    val ramY = size.height * (1f - (samples.first().deviceRamUsedPct.coerceIn(0f, 100f) / 100f))
                    drawCircle(color = QazCyan, radius = 5f, center = Offset(size.width * 0.5f, ramY))
                } else {
                    val ramPath = Path()
                    val batPath = Path()
                    var hasBat = false
                    samples.forEachIndexed { idx, s ->
                        val x = idx * stepX
                        val ramY = size.height * (1f - (s.deviceRamUsedPct.coerceIn(0f, 100f) / 100f))
                        if (idx == 0) ramPath.moveTo(x, ramY) else ramPath.lineTo(x, ramY)
                        val bat = s.batteryPercent?.toFloat()?.coerceIn(0f, 100f)
                        if (bat != null) {
                            val batY = size.height * (1f - (bat / 100f))
                            if (!hasBat) {
                                batPath.moveTo(x, batY)
                                hasBat = true
                            } else {
                                batPath.lineTo(x, batY)
                            }
                        }
                    }
                    drawPath(
                        path = ramPath,
                        color = QazCyan,
                        style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    if (hasBat) {
                        drawPath(
                            path = batPath,
                            color = QazEmerald,
                            style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
            }
            Text(
                text = "Cyan = Device RAM % · Emerald = Battery %",
                style = MaterialTheme.typography.labelSmall,
                color = QazMuted,
            )
        }
    }
}
