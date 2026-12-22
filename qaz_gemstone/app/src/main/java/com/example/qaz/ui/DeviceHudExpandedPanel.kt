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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBackground
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazMuted
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTaskbarBg

@Composable
fun DeviceHudExpandedPanel(
    snapshot: DeviceSnapshot,
    powerPolicy: PowerPolicyConfig,
    onRefresh: () -> Unit,
    onOpenPowerManager: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    capability: DeviceCapabilityProfile = DeviceCapabilityProfile(),
    frameTelemetry: FrameTelemetrySnapshot = FrameTelemetrySnapshot(),
    reduceTransparency: Boolean = false,
    onExportReport: (() -> Unit)? = null,
    exportStatusMessage: String? = null,
) {
    var selectedCategory by rememberSaveable { mutableStateOf(HudCategory.DEVICE) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QazBackground.copy(alpha = if (reduceTransparency) 0.96f else 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = QazTaskbarBg,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, QazCyan.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 660.dp)
                .testTag("device_hud_expanded_panel"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QAZ SYSTEM HUD",
                            style = MaterialTheme.typography.titleMedium,
                            color = QazCyan,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Captured ${TelemetryFormatters.formatTimestamp(snapshot.capturedAtMs)} · ${powerPolicy.profile.shortBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("hud_captured_at"),
                        )
                    }

                    if (onExportReport != null) {
                        Surface(
                            color = QazCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onExportReport)
                                .testTag("hud_export_report_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = "Export Diagnostics Report",
                                    tint = QazCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text("Export", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                            }
                        }
                    }

                    Surface(
                        color = QazAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenPowerManager)
                            .testTag("hud_open_power_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = "Open Power Manager", tint = QazAmber, modifier = Modifier.size(16.dp))
                            Text("Power", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hud_refresh_btn"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Telemetry", tint = QazCyan)
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hud_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close System HUD", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }

                if (!exportStatusMessage.isNullOrBlank()) {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hud_export_status_banner"),
                    ) {
                        Text(
                            text = exportStatusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                // 7 Category Filter Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HudCategory.entries.forEach { category ->
                        val active = category == selectedCategory
                        Surface(
                            color = if (active) QazCyan.copy(alpha = 0.22f) else QazSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) QazCyan else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCategory = category }
                                .testTag("hud_tab_${category.testTagKey}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeviceHudCategorySection(
                        category = selectedCategory,
                        snapshot = snapshot,
                        powerPolicy = powerPolicy,
                        capability = capability,
                        frameTelemetry = frameTelemetry,
                    )
                    Spacer(Modifier.size(2.dp))
                }
            }
        }
    }
}
