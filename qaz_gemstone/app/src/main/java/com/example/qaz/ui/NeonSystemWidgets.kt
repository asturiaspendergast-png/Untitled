package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.model.AppCategory
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.TelemetryFormatters
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QazNeonHairlineBar(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.5.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        QazCyan.copy(alpha = 0.85f),
                        QazMagenta.copy(alpha = 0.80f),
                        QazViolet.copy(alpha = 0.85f),
                    )
                )
            ),
    )
}

@Composable
fun QazLiveClockPill(modifier: Modifier = Modifier) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val formatted = remember(nowMs / 30_000L) {
        SimpleDateFormat("HH:mm · MMM d", Locale.US).format(Date(nowMs))
    }
    Surface(
        color = QazTerminalBg.copy(alpha = 0.72f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.48f)),
        modifier = modifier.testTag("qaz_live_clock_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = "System Clock",
                tint = QazCyan,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = formatted,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SystemStatusAndToolsCard(
    deviceSnapshot: DeviceSnapshot,
    activeTier: IsolationTier,
    activePtyCount: Int,
    installedPkgCount: Int,
    onOpenHud: () -> Unit,
    onOpenPowerManager: () -> Unit,
    onOpenPackageManager: () -> Unit,
    onOpenCompanion: () -> Unit,
    onRunRescue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cpuSummary = buildString {
        append(deviceSnapshot.device.cpuCores?.let { "$it cores" } ?: "Unavailable")
        val abi = deviceSnapshot.device.supportedAbis.firstOrNull()
        if (!abi.isNullOrBlank()) append(" · $abi")
    }
    val ramUsedPct = TelemetryFormatters.calculateUsedPercent(
        totalBytes = deviceSnapshot.memory.deviceTotalBytes,
        availBytes = deviceSnapshot.memory.deviceAvailableBytes,
    )
    val storageUsedPct = TelemetryFormatters.calculateUsedPercent(
        totalBytes = deviceSnapshot.storage.internalAppVolumeTotalBytes,
        availBytes = deviceSnapshot.storage.internalAppVolumeAvailableBytes,
    )
    val ramLabel = if (deviceSnapshot.memory.deviceTotalBytes != null && deviceSnapshot.memory.deviceAvailableBytes != null) {
        val used = (deviceSnapshot.memory.deviceTotalBytes - deviceSnapshot.memory.deviceAvailableBytes).coerceAtLeast(0L)
        "${TelemetryFormatters.formatBytes(used)} / ${TelemetryFormatters.formatBytes(deviceSnapshot.memory.deviceTotalBytes)}"
    } else {
        deviceSnapshot.memory.memoryReason ?: "Unavailable"
    }
    val storageLabel = if (deviceSnapshot.storage.internalAppVolumeTotalBytes != null && deviceSnapshot.storage.internalAppVolumeAvailableBytes != null) {
        "${TelemetryFormatters.formatBytes(deviceSnapshot.storage.internalAppVolumeAvailableBytes)} free"
    } else {
        deviceSnapshot.storage.storageReason ?: "Unavailable"
    }
    val batteryLabel = "${TelemetryFormatters.formatPercent(deviceSnapshot.power.batteryPercent)} · ${deviceSnapshot.power.thermalState.label}"
    val netLabel = "${deviceSnapshot.connectivity.transportLabel} · :${deviceSnapshot.connectivity.loopbackLlmPort}"

    Surface(
        color = QazSurface.copy(alpha = 0.90f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(QazCyan.copy(alpha = 0.72f), QazMagenta.copy(alpha = 0.55f))),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("system_status_tools_card"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SYSTEM STATUS & TOOLS",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "L${activeTier.level} · $activePtyCount PTY",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = tierAccentColor(activeTier),
                )
            }

            StatusMetricRow(
                icon = Icons.Default.Memory,
                label = "CPU / ABI",
                value = cpuSummary,
                tint = QazCyan,
            )
            StatusMetricRow(
                icon = Icons.Default.MonitorHeart,
                label = "RAM",
                value = ramLabel,
                tint = QazMagenta,
            )
            if (ramUsedPct != null) {
                LinearProgressIndicator(
                    progress = { (ramUsedPct / 100f).coerceIn(0f, 1f) },
                    color = QazMagenta,
                    trackColor = QazTerminalBg,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                )
            }
            StatusMetricRow(
                icon = Icons.Default.Storage,
                label = "Storage",
                value = storageLabel,
                tint = QazEmerald,
            )
            if (storageUsedPct != null) {
                LinearProgressIndicator(
                    progress = { (storageUsedPct / 100f).coerceIn(0f, 1f) },
                    color = QazEmerald,
                    trackColor = QazTerminalBg,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                )
            }
            StatusMetricRow(
                icon = Icons.Default.BatteryChargingFull,
                label = "Power",
                value = batteryLabel,
                tint = QazAmber,
            )
            StatusMetricRow(
                icon = Icons.Default.Wifi,
                label = "Net / AI",
                value = netLabel,
                tint = QazViolet,
            )

            HorizontalDivider(color = QazBorder.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WidgetToolButton("HUD", Icons.Default.MonitorHeart, QazCyan, "widget_tool_hud", onOpenHud)
                WidgetToolButton("Power", Icons.Default.Bolt, QazAmber, "widget_tool_power", onOpenPowerManager)
                WidgetToolButton("Rescue", Icons.Default.Build, QazCoral, "widget_tool_rescue", onRunRescue)
                WidgetToolButton("Pkg ($installedPkgCount)", Icons.Default.Storage, QazEmerald, "widget_tool_pkg", onOpenPackageManager)
                WidgetToolButton("QAZ AI", Icons.Default.Face, QazMagenta, "widget_tool_companion", onOpenCompanion)
            }
        }
    }
}

@Composable
private fun StatusMetricRow(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun WidgetToolButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = Modifier
            .sizeIn(minHeight = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun QazTrashManagerDialog(
    allApps: List<DesktopAppEntity>,
    onRestoreApp: (DesktopAppEntity) -> Unit,
    onPurgeApp: (DesktopAppEntity) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val trashedApps = remember(allApps) {
        allApps.filter { app ->
            !app.isInstalled || (app.category != AppCategory.PACKAGE.name && !app.pinnedToDesktop)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurfaceElevated,
        titleContentColor = QazCyan,
        modifier = Modifier.testTag("trash_manager_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Trash Bin",
                tint = QazCoral,
            )
        },
        title = {
            Text(
                text = "QAZ Trash & Recycle Bin (${trashedApps.size})",
                style = MaterialTheme.typography.titleMedium,
                color = QazCyan,
            )
        },
        text = {
            if (trashedApps.isEmpty()) {
                Text(
                    text = "Trash is empty. Long-press any app coin on the desktop and choose \"Move to Trash\" or \"Unpin\" to stage it here safely.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(trashedApps, key = { it.appId }) { app ->
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${app.category} · ${app.subtitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onRestoreApp(app) },
                                    modifier = Modifier
                                        .sizeIn(minHeight = 44.dp)
                                        .testTag("trash_restore_btn_${app.appId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = "Restore ${app.name}",
                                        tint = QazEmerald,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Restore", color = QazEmerald, style = MaterialTheme.typography.labelSmall)
                                }
                                if (app.category == AppCategory.ANDROID_SHORTCUT.name) {
                                    Button(
                                        onClick = { onPurgeApp(app) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = QazCoral.copy(alpha = 0.18f),
                                            contentColor = QazCoral,
                                        ),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 44.dp)
                                            .testTag("trash_purge_btn_${app.appId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteForever,
                                            contentDescription = "Delete ${app.name} forever",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("trash_close_btn"),
            ) {
                Text("Close", color = QazCyan)
            }
        },
    )
}
