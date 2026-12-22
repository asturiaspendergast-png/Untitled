package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.core.QazWindows11SupportEngine
import com.example.qaz.core.Win11SnapZoneLayout
import com.example.qaz.core.Win11TaskbarAlignment
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

@Composable
fun SettingsWindows11SupportCard(
    modifier: Modifier = Modifier,
    onConfigChanged: (com.example.qaz.core.Win11HostBridgeConfig) -> Unit = {},
) {
    val context = LocalContext.current
    var config by remember {
        mutableStateOf(QazWindows11SupportEngine.loadConfig(context))
    }
    var pathInput by remember {
        mutableStateOf("C:\\Users\\Operator\\Models\\qaz-gemstone-3b.gguf")
    }
    var convertedWslPath by remember {
        mutableStateOf(QazWindows11SupportEngine.toWsl2Path("C:\\Users\\Operator\\Models\\qaz-gemstone-3b.gguf"))
    }
    var convertedWinPath by remember {
        mutableStateOf(QazWindows11SupportEngine.toWindows11Path("/mnt/c/Users/Operator/Models/qaz-gemstone-3b.gguf"))
    }
    var showWinGetScript by remember { mutableStateOf(false) }

    fun persistConfig(updated: com.example.qaz.core.Win11HostBridgeConfig) {
        config = updated
        QazWindows11SupportEngine.saveConfig(context, updated)
        onConfigChanged(updated)
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_windows11_support_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Windows 11 Support & WSL2 / WSA Host Bridge",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Snap Layouts (Win+Z), Fluent MicaCentered Taskbar, WSL2 path translation & WinGet AI loopback",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = QazEmerald.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazEmerald),
                ) {
                    Text(
                        text = if (config.wsaSubsystemDetected) "WSA ACTIVE" else "WIN11 READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // 1. Windows 11 Snap Layouts (Win+Z) Picker
            Text(
                text = "Windows 11 Snap Layouts (Win+Z Freeform Multi-Window Grid)",
                style = MaterialTheme.typography.labelMedium,
                color = QazEmerald,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Win11SnapZoneLayout.entries.forEach { layout ->
                    val selected = config.snapLayout == layout
                    Surface(
                        onClick = {
                            persistConfig(config.copy(snapLayout = layout))
                        },
                        color = if (selected) QazCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("win11_snap_layout_${layout.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = layout.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Visual Snap Zone Preview Bar
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("win11_snap_preview_box"),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Active Snap Preset: ${config.snapLayout.label} — ${config.snapLayout.summary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (zoneIdx in 0 until config.snapLayout.zoneCount) {
                            val bounds = QazWindows11SupportEngine.computeSnapZoneBounds(config.snapLayout, zoneIdx)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(bounds.widthFraction.coerceAtLeast(0.2f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(QazCyan.copy(alpha = 0.16f + (zoneIdx * 0.05f))),
                            ) {
                                Text(
                                    text = "Zone ${zoneIdx + 1} (${(bounds.widthFraction * 100).toInt()}%×${(bounds.heightFraction * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazCyan,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Centered Fluent Taskbar & Mica Backdrop Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Win11TaskbarAlignment.entries.forEach { alignment ->
                    val selected = config.taskbarAlignment == alignment
                    Surface(
                        onClick = {
                            persistConfig(config.copy(taskbarAlignment = alignment))
                        },
                        color = if (selected) QazMagenta.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("win11_taskbar_${alignment.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Taskbar: ${alignment.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Windows 11 Fluent Mica & Acrylic Glass Backdrop",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Blend desktop wallpaper luminance into window title bars and taskbar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = config.micaAcrylicBackdropEnabled,
                    onCheckedChange = { enabled ->
                        persistConfig(config.copy(micaAcrylicBackdropEnabled = enabled))
                    },
                    modifier = Modifier.testTag("win11_mica_backdrop_switch"),
                )
            }

            // 3. Bidirectional Windows 11 <-> WSL2 Path Converter
            Text(
                text = "Windows 11 <-> WSL2 Path Translator (${config.wslDistroName})",
                style = MaterialTheme.typography.labelMedium,
                color = QazAmber,
            )
            OutlinedTextField(
                value = pathInput,
                onValueChange = { updated ->
                    pathInput = updated
                    convertedWslPath = QazWindows11SupportEngine.toWsl2Path(updated)
                    convertedWinPath = QazWindows11SupportEngine.toWindows11Path(convertedWslPath)
                },
                label = { Text("Windows 11 or WSL2 Path") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("win11_path_converter_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        convertedWslPath = QazWindows11SupportEngine.toWsl2Path(pathInput)
                        convertedWinPath = QazWindows11SupportEngine.toWindows11Path(pathInput)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("win11_path_convert_btn"),
                ) {
                    Text("Translate Path")
                }
                OutlinedButton(
                    onClick = { showWinGetScript = !showWinGetScript },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("win11_show_winget_script_btn"),
                ) {
                    Text(
                        text = if (showWinGetScript) "Hide WinGet Bridge" else "WinGet & PowerShell",
                        color = QazCyan,
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("win11_path_converted_output"),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "WSL2 Mount : $convertedWslPath",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazEmerald,
                    )
                    Text(
                        text = "Win11 Host : $convertedWinPath",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazCyan,
                    )
                }
            }

            if (showWinGetScript) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("win11_script_preview_box"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Windows 11 PowerShell & WinGet AI Loopback Commands",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazCyan,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = QazWindows11SupportEngine.generateWinGetAiSetupScript(config),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazEmerald,
                        )
                    }
                }
            }
        }
    }
}
