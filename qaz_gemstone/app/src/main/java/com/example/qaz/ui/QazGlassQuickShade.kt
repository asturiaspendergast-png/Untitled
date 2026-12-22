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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.qaz.core.AndroidQuickTileStatus
import com.example.qaz.core.QuickTileAction
import com.example.qaz.model.AndroidShortcutTemplate
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.model.UiLayoutMode
import com.example.qaz.power.PowerProfile
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTaskbarBg
import com.example.ui.theme.QazViolet

val OPERATOR_PROFILES: List<Pair<String, String>> = listOf(
    "OPERATOR" to "Operator",
    "DEV_ROOTLESS" to "Dev Rootless",
    "MEDIA_DJ" to "Media DJ",
    "AUDIT_SEC" to "Sec Audit",
)

/**
 * Translucent glassmorphism Android pull-down Quick Shade panel for Portrait Mode.
 * Shows real Android quick-settings tile status (Wi-Fi/Cell, Hotspot, Bluetooth, Display, Cast,
 * Battery), Terminal tile, thermal warning pill, mini SkullGems v1.0 transport, audio volume,
 * operator profile selector, Power Profile pills, tier mode switches, and Android Applications Place.
 */
@Composable
fun QazGlassQuickShade(
    state: QazDesktopUiState,
    tileStatus: AndroidQuickTileStatus,
    tierMode: TierSelectionMode,
    onSelectTierMode: (TierSelectionMode) -> Unit,
    onSelectLayoutMode: (UiLayoutMode) -> Unit,
    onLaunchQuickTile: (QuickTileAction) -> Unit,
    onSelectOperatorProfile: (String) -> Unit,
    onSelectPowerProfile: (PowerProfile) -> Unit,
    onToggleAudio: () -> Unit,
    onSetAudioVolume: (Float) -> Unit,
    onOpenPowerManager: () -> Unit,
    onCollapse: () -> Unit,
    onPinAndroidTemplate: (AndroidShortcutTemplate) -> Unit,
    onAddCustomShortcut: (String, String) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onLaunchAndroidTarget: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenTerminal: () -> Unit = {},
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
) {
    val activePower = state.powerPolicy.profile
    val thermal = state.deviceSnapshot.power.thermalState
    val glassBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xE80A1432),
            Color(0xE20E1D46),
            QazTaskbarBg.copy(alpha = 0.92f),
        )
    )

    Surface(
        color = Color.Transparent,
        border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(
                listOf(QazCyan.copy(alpha = 0.85f), QazEmerald.copy(alpha = 0.72f), QazMagenta.copy(alpha = 0.7f))
            ),
        ),
        shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            .background(glassBrush)
            .testTag("android_quick_shade"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Subtle specular glass header + quick collapse
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "GLASS QUICK SHADE · ${state.preferences.operatorProfile}",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("shade_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Quick Shade",
                            tint = QazCyan,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = QazAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable {
                                onCollapse()
                                onSelectLayoutMode(UiLayoutMode.LINUX_DESKTOP)
                            }
                            .testTag("shade_switch_linux_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "Linux View",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazAmber,
                            )
                        }
                    }
                    Surface(
                        color = QazEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable {
                                onCollapse()
                                onOpenPowerManager()
                            }
                            .testTag("shade_power_hud_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "HUD & Power",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazEmerald,
                            )
                        }
                    }
                }
            }

            if (thermal.severityRank >= ThermalState.MODERATE.severityRank) {
                Surface(
                    color = QazCoral.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .clickable {
                            onCollapse()
                            onOpenPowerManager()
                        }
                        .testTag("shade_thermal_warn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = QazCoral, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Thermal Alert (${thermal.label}) · Tap to switch to Efficiency",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCoral,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Quick System Tiles (including Terminal quick launch)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassQuickTile(
                        title = "Network",
                        subtitle = tileStatus.networkLabel,
                        icon = Icons.Default.Wifi,
                        active = tileStatus.isWifiConnected || tileStatus.isCellularConnected,
                        accent = QazCyan,
                        testTag = "quick_tile_wifi",
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchQuickTile(QuickTileAction.WIFI) },
                    )
                    GlassQuickTile(
                        title = "Hotspot",
                        subtitle = "Tethering",
                        icon = Icons.Default.Router,
                        active = false,
                        accent = QazEmerald,
                        testTag = "quick_tile_hotspot",
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchQuickTile(QuickTileAction.HOTSPOT) },
                    )
                    GlassQuickTile(
                        title = "Bluetooth",
                        subtitle = when (tileStatus.bluetoothEnabled) {
                            true -> "Enabled"
                            false -> "Off"
                            null -> "Settings"
                        },
                        icon = Icons.Default.Bluetooth,
                        active = tileStatus.bluetoothEnabled == true,
                        accent = QazViolet,
                        testTag = "quick_tile_bluetooth",
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchQuickTile(QuickTileAction.BLUETOOTH) },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassQuickTile(
                        title = "Display",
                        subtitle = "Brightness",
                        icon = Icons.Default.Brightness6,
                        active = false,
                        accent = QazAmber,
                        testTag = "quick_tile_display",
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchQuickTile(QuickTileAction.DISPLAY) },
                    )
                    GlassQuickTile(
                        title = "Cast",
                        subtitle = "Screen Link",
                        icon = Icons.Default.Cast,
                        active = false,
                        accent = QazCyan,
                        testTag = "quick_tile_cast",
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchQuickTile(QuickTileAction.CAST) },
                    )
                    GlassQuickTile(
                        title = "Battery",
                        subtitle = buildString {
                            append(tileStatus.batteryPercent?.let { "$it%" } ?: "Status")
                            if (tileStatus.batterySaverOn == true) append(" · Saver")
                        },
                        icon = Icons.Default.BatteryChargingFull,
                        active = tileStatus.batterySaverOn == true,
                        accent = QazEmerald,
                        testTag = "quick_tile_battery",
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchQuickTile(QuickTileAction.BATTERY) },
                    )
                    GlassQuickTile(
                        title = "Terminal",
                        subtitle = "${state.terminalTabs.size} PTY",
                        icon = Icons.Default.Terminal,
                        active = true,
                        accent = QazMagenta,
                        testTag = "quick_tile_terminal",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onCollapse()
                            onOpenTerminal()
                        },
                    )
                }
            }

            // Compact Mini SkullGems v1.0 Transport Bar
            Surface(
                color = QazSurface.copy(alpha = 0.64f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shade_mini_skullgems"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = QazMagenta, modifier = Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.mediaState.currentTrack?.title ?: "SkullGems v1.0 Idle",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (state.mediaState.isPlaying) "Playing · EQ ${state.mediaState.eqPreset.label}" else "Paused · Tap Play",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    IconButton(
                        onClick = onMediaPlayPause,
                        modifier = Modifier.size(48.dp).testTag("shade_media_play_pause"),
                    ) {
                        Icon(
                            imageVector = if (state.mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.mediaState.isPlaying) "Pause SkullGems" else "Play SkullGems",
                            tint = QazEmerald,
                        )
                    }
                    IconButton(
                        onClick = onMediaNext,
                        modifier = Modifier.size(48.dp).testTag("shade_media_next"),
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next Track", tint = QazCyan)
                    }
                }
            }

            // QAZ Audio Mute & Volume Bar
            Surface(
                color = QazSurface.copy(alpha = 0.56f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onToggleAudio,
                        modifier = Modifier.size(48.dp).testTag("shade_audio_mute_btn"),
                    ) {
                        Icon(
                            imageVector = if (state.preferences.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle QAZ Audio",
                            tint = if (state.preferences.audioEnabled) QazCyan else QazAmber,
                        )
                    }
                    Slider(
                        value = state.preferences.audioVolume,
                        onValueChange = onSetAudioVolume,
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f).testTag("shade_audio_slider"),
                    )
                    Text(
                        text = "${(state.preferences.audioVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                        modifier = Modifier.width(36.dp),
                    )
                }
            }

            // Operator Profile Switcher (2x2 grid for full labels + nested-scroll-free accessibility)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = QazMagenta, modifier = Modifier.size(14.dp))
                    Text("User Profile", style = MaterialTheme.typography.labelSmall, color = QazMagenta, fontWeight = FontWeight.Bold)
                }
                OPERATOR_PROFILES.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pair.forEach { (key, label) ->
                            val selected = state.preferences.operatorProfile == key
                            Surface(
                                color = if (selected) QazMagenta.copy(alpha = 0.24f) else QazSurface.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 36.dp)
                                    .clickable { onSelectOperatorProfile(key) }
                                    .testTag("shade_profile_$key"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tier Mode + Power Profile Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TierSelectionMode.entries.forEach { mode ->
                    val selected = mode == tierMode
                    Surface(
                        color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurface.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 38.dp)
                            .clickable { onSelectTierMode(mode) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(mode.label, style = MaterialTheme.typography.labelSmall, color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PowerProfile.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pair.forEach { prof ->
                            val selected = prof == activePower
                            Surface(
                                color = if (selected) QazEmerald.copy(alpha = 0.22f) else QazSurface.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 36.dp)
                                    .clickable { onSelectPowerProfile(prof) }
                                    .testTag("shade_power_${prof.name}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text(
                                        text = prof.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AndroidAppsPlacePanel(
                allApps = state.allApps,
                onPinTemplate = onPinAndroidTemplate,
                onAddCustomShortcut = onAddCustomShortcut,
                onRemoveShortcut = onRemoveShortcut,
                onLaunchTarget = onLaunchAndroidTarget,
                maxListHeight = 175.dp,
                showCustomBuilder = false,
            )

            // Bottom Glass Pill Grabber
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCollapse)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(QazCyan.copy(alpha = 0.7f)),
                )
            }
        }
    }
}

@Composable
private fun GlassQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) accent.copy(alpha = 0.24f) else Color(0x66121C3A),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (active) accent else QazBorder.copy(alpha = 0.65f)),
        modifier = modifier
            .sizeIn(minHeight = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (active) accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
