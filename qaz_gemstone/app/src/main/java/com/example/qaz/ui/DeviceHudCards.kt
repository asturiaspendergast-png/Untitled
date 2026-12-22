package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.power.DeviceCapabilityProfile
import com.example.qaz.power.FrameTelemetrySnapshot
import com.example.qaz.power.PowerPolicyConfig
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.HudCategory
import com.example.qaz.telemetry.TelemetryFormatters
import com.example.qaz.telemetry.ThermalState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMuted
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet

fun thermalAccentColor(state: ThermalState): Color = when (state) {
    ThermalState.NONE -> QazEmerald
    ThermalState.LIGHT, ThermalState.MODERATE -> QazAmber
    ThermalState.SEVERE, ThermalState.CRITICAL, ThermalState.EMERGENCY, ThermalState.SHUTDOWN -> QazCoral
    ThermalState.UNSUPPORTED, ThermalState.UNKNOWN -> QazMuted
}

@Composable
fun DeviceHudCategorySection(
    category: HudCategory,
    snapshot: DeviceSnapshot,
    powerPolicy: PowerPolicyConfig,
    modifier: Modifier = Modifier,
    capability: DeviceCapabilityProfile = DeviceCapabilityProfile(),
    frameTelemetry: FrameTelemetrySnapshot = FrameTelemetrySnapshot(),
) {
    when (category) {
        HudCategory.DEVICE -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DeviceIdentityCard(snapshot, modifier)
            HudDeviceCapabilityAndFramesCard(capability, frameTelemetry, modifier)
        }
        HudCategory.OS_ENV -> OsEnvironmentCard(snapshot, powerPolicy, modifier)
        HudCategory.MEMORY -> MemoryTelemetryCard(snapshot, modifier)
        HudCategory.POWER_THERMAL -> PowerThermalTelemetryCard(snapshot, modifier)
        HudCategory.STORAGE -> StorageTelemetryCard(snapshot, modifier)
        HudCategory.DISPLAY -> DisplayTelemetryCard(snapshot, modifier)
        HudCategory.NETWORK -> NetworkTelemetryCard(snapshot, modifier)
        HudCategory.HEALTH -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QazHealthTelemetryCard(snapshot, modifier)
            HudDeviceCapabilityAndFramesCard(capability, frameTelemetry, modifier)
        }
    }
}

@Composable
private fun DeviceIdentityCard(snapshot: DeviceSnapshot, modifier: Modifier = Modifier) {
    val d = snapshot.device
    HudSectionCard(
        title = "Device Identity (Non-Tracking Public Build)",
        accent = QazCyan,
        testTag = "hud_card_device",
        modifier = modifier,
    ) {
        HudMetricRow("Manufacturer", d.manufacturer ?: "Not reported")
        HudMetricRow("Model", d.model ?: "Not reported")
        HudMetricRow("Brand / Device", "${d.brand ?: "—"} / ${d.device ?: "—"}")
        HudMetricRow("Hardware / Board", "${d.hardware ?: "—"} / ${d.board ?: "—"}")
        HudMetricRow("Product", d.product ?: "Not reported")
        HudMetricRow(
            "CPU Cores / ABIs",
            "${d.cpuCores?.toString() ?: "Unavailable"} · ${d.supportedAbis.ifEmpty { listOf("Unavailable") }.joinToString(", ")}",
        )
        HudNote("IMEI, hardware serial, Wi-Fi/BT MAC, and Advertising ID are intentionally omitted.")
    }
}

@Composable
private fun OsEnvironmentCard(
    snapshot: DeviceSnapshot,
    powerPolicy: PowerPolicyConfig,
    modifier: Modifier = Modifier,
) {
    val os = snapshot.os
    HudSectionCard(
        title = "Host OS, Kernel & QAZ Runtime",
        accent = QazViolet,
        testTag = "hud_card_os",
        modifier = modifier,
    ) {
        HudMetricRow("Host OS", "Android ${os.androidRelease ?: "Unknown"} (API ${os.sdkInt})")
        HudMetricRow("Security Patch", os.securityPatch ?: "Not reported")
        HudMetricRow("Build Display", "${os.buildDisplay ?: "Not reported"} (${os.buildType ?: "—"})")
        HudMetricRow("Kernel (os.version)", os.kernelVersionRaw ?: "Not reported")
        HudMetricRow("JVM Runtime", os.jvmRuntime ?: "Not reported")
        HudMetricRow("QAZ App Version", "${os.qazVersionName} · UID ${os.appUid} / PID ${os.appPid}")
        HudMetricRow("QAZ Shell Backend", os.qazPtyBackend)
        HudMetricRow("QAZ Power Policy", "${powerPolicy.profile.displayName} (${powerPolicy.summaryLine})")
        HudNote("Host Android OS, JVM kernel string, and QAZ runtime are reported separately; no Linux distro is inferred.")
    }
}

@Composable
private fun MemoryTelemetryCard(snapshot: DeviceSnapshot, modifier: Modifier = Modifier) {
    val m = snapshot.memory
    val usedPct = TelemetryFormatters.calculateUsedPercent(m.deviceTotalBytes, m.deviceAvailableBytes)
    HudSectionCard(
        title = "Device RAM & QAZ App Memory",
        accent = QazCyan,
        testTag = "hud_card_memory",
        modifier = modifier,
    ) {
        HudMetricRow("Device Total RAM", TelemetryFormatters.formatBytes(m.deviceTotalBytes))
        HudMetricRow("Device Available RAM", TelemetryFormatters.formatBytes(m.deviceAvailableBytes))
        HudMetricRow("Device Used Ratio", TelemetryFormatters.formatPercent(usedPct))
        HudMetricRow(
            "Low Memory Flag",
            when (m.isLowMemory) {
                true -> "YES (threshold ${TelemetryFormatters.formatBytes(m.lowMemoryThresholdBytes, "—")})"
                false -> "Normal (threshold ${TelemetryFormatters.formatBytes(m.lowMemoryThresholdBytes, "—")})"
                null -> "Unavailable"
            },
        )
        HudMetricRow("QAZ Process PSS", TelemetryFormatters.formatKbAsMb(m.appPssKb))
        HudMetricRow("QAZ Private Dirty", TelemetryFormatters.formatKbAsMb(m.appPrivateDirtyKb))
        HudMetricRow(
            "JVM Heap (Used / Max)",
            "${TelemetryFormatters.formatBytes(m.jvmUsedBytes)} / ${TelemetryFormatters.formatBytes(m.jvmMaxBytes)}",
        )
        m.memoryReason?.let { HudNote(it) }
    }
}

@Composable
private fun PowerThermalTelemetryCard(snapshot: DeviceSnapshot, modifier: Modifier = Modifier) {
    val p = snapshot.power
    HudSectionCard(
        title = "Power, Battery & Thermal Status",
        accent = thermalAccentColor(p.thermalState),
        testTag = "hud_card_power",
        modifier = modifier,
    ) {
        HudMetricRow(
            "Battery Level",
            p.batteryPercent?.let { "$it%" } ?: (p.batteryReason ?: "Unavailable"),
        )
        HudMetricRow("Charging State", "${p.chargingState.label} (${p.powerSource.label})")
        HudMetricRow(
            "Thermal Status",
            if (p.thermalReason != null) "${p.thermalState.label} — ${p.thermalReason}" else p.thermalState.label,
        )
        HudMetricRow(
            "Battery Temp",
            TelemetryFormatters.formatCelsiusTenths(p.temperatureTenthsC, p.temperatureReason ?: "Not reported"),
        )
        HudMetricRow("Battery Health", p.batteryHealthLabel)
        HudMetricRow("Voltage / Current", "${TelemetryFormatters.formatVoltageMv(p.voltageMv)} · ${TelemetryFormatters.formatCurrentUa(p.currentNowUa)}")
        HudMetricRow(
            "Android Battery Saver",
            when (p.batterySaverEnabled) {
                true -> "Enabled"
                false -> "Off"
                null -> "Unavailable"
            },
        )
        HudMetricRow(
            "Opt-Out Whitelist",
            when (p.ignoringBatteryOptimizations) {
                true -> "Unrestricted"
                false -> "Standard OS Managed"
                null -> "Not reported"
            },
        )
    }
}

@Composable
private fun StorageTelemetryCard(snapshot: DeviceSnapshot, modifier: Modifier = Modifier) {
    val s = snapshot.storage
    val usedPct = TelemetryFormatters.calculateUsedPercent(s.internalAppVolumeTotalBytes, s.internalAppVolumeAvailableBytes)
    HudSectionCard(
        title = "App-Private Storage & SAF Volumes",
        accent = QazEmerald,
        testTag = "hud_card_storage",
        modifier = modifier,
    ) {
        HudMetricRow("Internal Vol Total", TelemetryFormatters.formatBytes(s.internalAppVolumeTotalBytes))
        HudMetricRow("Internal Vol Free", TelemetryFormatters.formatBytes(s.internalAppVolumeAvailableBytes))
        HudMetricRow("Internal Vol Used", TelemetryFormatters.formatPercent(usedPct))
        HudMetricRow("QAZ 4-Tier Home", TelemetryFormatters.formatBytes(s.qazHomeBytes))
        HudMetricRow("App Files Dir", TelemetryFormatters.formatBytes(s.appFilesDirBytes))
        HudMetricRow("App Cache Dir", TelemetryFormatters.formatBytes(s.appCacheDirBytes))
        HudMetricRow("SAF Mounts (Granted)", "${s.safMountCount} configured · ${s.safActiveGrantCount} active grants")
        s.storageReason?.let { HudNote(it) }
    }
}

@Composable
private fun DisplayTelemetryCard(snapshot: DeviceSnapshot, modifier: Modifier = Modifier) {
    val d = snapshot.display
    HudSectionCard(
        title = "Display Targets & Orientation",
        accent = QazCyan,
        testTag = "hud_card_display",
        modifier = modifier,
    ) {
        HudMetricRow("Orientation", d.orientationLabel)
        HudMetricRow("Default Viewport", TelemetryFormatters.formatResolution(d.defaultWidthPx, d.defaultHeightPx))
        HudMetricRow("Density / Refresh", "${d.defaultDensityDpi?.let { "${it} dpi" } ?: "Unavailable"} · ${TelemetryFormatters.formatRefreshHz(d.defaultRefreshRateHz)}")
        HudMetricRow("Detected Displays", "${d.displays.size} total (${d.externalDisplayCount} external/secondary)")
        d.displays.forEach { target ->
            HudMetricRow(
                label = if (target.isDefault) "Display #${target.displayId} (Main)" else "Display #${target.displayId}",
                value = "${target.name} · ${target.stateLabel} · ${TelemetryFormatters.formatResolution(target.widthPx, target.heightPx)} @ ${TelemetryFormatters.formatRefreshHz(target.refreshRateHz)}",
            )
        }
        d.displayReason?.let { HudNote(it) }
        HudNote(d.castingNote)
    }
}

@Composable
private fun NetworkTelemetryCard(snapshot: DeviceSnapshot, modifier: Modifier = Modifier) {
    val c = snapshot.connectivity
    HudSectionCard(
        title = "Network, Interfaces & Loopback Bridges",
        accent = if (c.hasActiveNetwork && c.validated) QazEmerald else QazCyan,
        testTag = "hud_card_network",
        modifier = modifier,
    ) {
        HudMetricRow("Active Transport", c.transportLabel)
        HudMetricRow(
            "Internet / Metered",
            "${if (c.validated) "Validated" else if (c.hasActiveNetwork) "Unvalidated / Captive" else "Offline"} · ${if (c.unmetered) "Unmetered" else "Metered"}",
        )
        HudMetricRow("Interface", c.interfaceName ?: "Not reported")
        HudMetricRow("IPv4 Prefix", c.ipv4Addresses.ifEmpty { listOf("Unavailable") }.joinToString(", "))
        HudMetricRow("DNS Servers", c.dnsServers.ifEmpty { listOf("None") }.joinToString(", "))
        HudMetricRow(
            "Link Bandwidth",
            "${c.downstreamKbps?.let { "${it / 1000} Mbps down" } ?: "—"} / ${c.upstreamKbps?.let { "${it / 1000} Mbps up" } ?: "—"}",
        )
        HudMetricRow(
            "Loopback Daemons",
            "X11 :${snapshot.health.x11Port} (${if (snapshot.health.x11ServerRunning) "UP" else "DOWN"}) · LLM :${c.loopbackLlmPort} (${if (c.loopbackLlmOpen) "OPEN" else "IDLE"})",
        )
        c.statusReason?.let { HudNote(it) }
    }
}

@Composable
private fun QazHealthTelemetryCard(snapshot: DeviceSnapshot, modifier: Modifier = Modifier) {
    val h = snapshot.health
    val cpu = snapshot.cpu
    HudSectionCard(
        title = "QAZ Environment, CPU & Subsystem Health",
        accent = if (h.roomDbHealthy == true && h.workspaceDirsIntact) QazEmerald else QazAmber,
        testTag = "hud_card_health",
        modifier = modifier,
    ) {
        HudMetricRow("Terminal Engine", h.ptyBackendLabel)
        HudMetricRow("Native libqazpty", if (h.nativePtyLoaded) "Loaded (C++20 PTY)" else "Not loaded (SH Bridge active)")
        HudMetricRow("Active PTY Sessions", "${h.activePtyCount}")
        HudMetricRow(
            "Process CPU / Threads",
            "${TelemetryFormatters.formatCpuPercent(cpu.processCpuPercent)} · ${cpu.activeThreadCount} threads (${cpu.cumulativeCpuTimeMs} ms total)",
        )
        HudMetricRow("Room Workspace DB", h.roomHealthDetail)
        HudMetricRow("4-Tier Directories", if (h.workspaceDirsIntact) "Intact (tier1..tier4 verified)" else "Missing or uninitialized")
        snapshot.containerUsages.forEach { usage ->
            HudMetricRow(
                usage.tier.shortTitle,
                "${usage.statusSummary} · ${TelemetryFormatters.formatBytes(usage.directoryBytes, "0 B")} · ${usage.backendLabel}",
            )
        }
        HudMetricRow("Root Privileges", if (h.rootAccessAvailable) "su binary detected (QAZ stays rootless)" else "Rootless App Sandbox")
        HudMetricRow("X11 Host (:0)", if (h.x11ServerRunning) "Listening 127.0.0.1:${h.x11Port} (${h.x11WindowCount} win)" else "Stopped")
        HudMetricRow("Python Runtime", h.pythonRuntimeSummary)
        HudMetricRow("Last Probe Error", h.lastProbeError ?: "None")
        cpu.cpuReason?.let { HudNote(it) }
    }
}

@Composable
fun HudSectionCard(
    title: String,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            content()
        }
    }
}

@Composable
fun HudMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = QazMuted,
            modifier = Modifier.weight(0.44f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.56f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HudNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = QazMuted,
        modifier = Modifier.padding(top = 4.dp),
    )
}
