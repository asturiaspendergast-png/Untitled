package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.core.QazMultiPlatformConfig
import com.example.qaz.core.QazMultiPlatformSupportEngine
import com.example.qaz.core.QazTargetPlatform
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

@Composable
fun SettingsMultiPlatformSupportCard(
    modifier: Modifier = Modifier,
    onConfigChanged: (QazMultiPlatformConfig) -> Unit = {},
) {
    val context = LocalContext.current
    val hostProfile = remember {
        QazMultiPlatformSupportEngine.detectHostProfile(context)
    }
    var config by remember {
        mutableStateOf(QazMultiPlatformSupportEngine.loadConfig(context))
    }
    var pathInput by remember {
        mutableStateOf("C:\\Users\\Operator\\QAZ\\notes\\WORKFLOW.md")
    }
    var translatedPaths by remember {
        mutableStateOf(
            QazMultiPlatformSupportEngine.translatePathAcrossPlatforms("C:\\Users\\Operator\\QAZ\\notes\\WORKFLOW.md")
        )
    }
    var showBridgeScript by remember { mutableStateOf(false) }
    var exportStatusMsg by remember { mutableStateOf<String?>(null) }

    val chromePolicy = remember(hostProfile.screenWidthDp, config) {
        QazMultiPlatformSupportEngine.computeAdaptiveChromePolicy(hostProfile.screenWidthDp, config)
    }

    fun persist(updated: QazMultiPlatformConfig) {
        config = updated
        QazMultiPlatformSupportEngine.saveConfig(context, updated)
        onConfigChanged(updated)
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_multiplatform_support_card"),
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
                        text = "Multi-Platform Support & Adaptive Companion Matrix",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Android · ChromeOS/DeX · Windows 11 · Linux X11 · macOS · Web/PWA",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = QazCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazCyan),
                ) {
                    Text(
                        text = "${hostProfile.primaryAbi.uppercase()} · 6 TARGETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // 1. 6-Platform Target Selector
            Text(
                text = "Active Target Platform Profile",
                style = MaterialTheme.typography.labelMedium,
                color = QazCyan,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QazTargetPlatform.entries.forEach { target ->
                    val selected = config.activeTargetPlatform == target
                    Surface(
                        onClick = {
                            persist(config.copy(activeTargetPlatform = target))
                        },
                        color = if (selected) QazEmerald.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("multiplatform_target_${target.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = target.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = target.architectures,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Active platform summary & adaptive layout policy
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("multiplatform_chrome_summary"),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${config.activeTargetPlatform.displayName} — ${config.activeTargetPlatform.uiParadigm}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazEmerald,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${config.activeTargetPlatform.supportStatus.badge} · ${config.activeTargetPlatform.maturityLevel.label}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazAmber,
                            modifier = Modifier.testTag("multiplatform_honesty_badge"),
                        )
                    }
                    Text(
                        text = "Package: ${config.activeTargetPlatform.packageFormat} · Transport: ${config.activeTargetPlatform.bridgeTransport}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = config.activeTargetPlatform.honestyDisclosure,
                        style = MaterialTheme.typography.labelSmall,
                        color = QazAmber,
                        modifier = Modifier.testTag("multiplatform_honesty_disclosure"),
                    )
                    Text(
                        text = "Adaptive Layout: ${chromePolicy.formFactor.label} · Rail=${chromePolicy.useNavigationRail} · TwoPane=${chromePolicy.useTwoPaneListDetail} · PointerHover=${chromePolicy.pointerHoverEnabled}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazCyan,
                    )
                }
            }

            // 2. Adaptive Multi-Pane & Pointer Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Adapt Form Factor (Phone / Foldable / Desktop)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Switch between Bottom Bar and Navigation Rail across screen widths",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = config.autoDetectHostFormFactor,
                    onCheckedChange = { enabled ->
                        persist(config.copy(autoDetectHostFormFactor = enabled))
                    },
                    modifier = Modifier.testTag("multiplatform_auto_adapt_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Force Multi-Pane Rail & Pointer Workspace",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Enable multi-column list-detail & mouse/trackpad hover cues on any screen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = config.forceDesktopMultiPane,
                    onCheckedChange = { enabled ->
                        persist(config.copy(forceDesktopMultiPane = enabled))
                    },
                    modifier = Modifier.testTag("multiplatform_force_multipane_switch"),
                )
            }

            // 3. Universal 6-Platform Path Translator
            Text(
                text = "Universal Cross-Platform Path Translator",
                style = MaterialTheme.typography.labelMedium,
                color = QazAmber,
            )
            OutlinedTextField(
                value = pathInput,
                onValueChange = { updated ->
                    pathInput = updated
                    translatedPaths = QazMultiPlatformSupportEngine.translatePathAcrossPlatforms(updated)
                },
                label = { Text("Android, Windows 11, WSL2, Linux, or macOS Path") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("multiplatform_path_input"),
            )
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("multiplatform_path_output_box"),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text("Android : ${translatedPaths.androidSandboxPath}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = QazEmerald)
                    Text("Win11   : ${translatedPaths.windows11Path}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = QazCyan)
                    Text("WSL2    : ${translatedPaths.wsl2Path}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = QazCyan)
                    Text("Linux   : ${translatedPaths.linuxHomePath}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = QazMagenta)
                    Text("macOS   : ${translatedPaths.macOsHomePath}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = QazAmber)
                }
            }

            var showParityReport by remember { mutableStateOf(false) }
            val aiCapability = remember {
                com.example.qaz.platform.android.QazQ5AndroidFoundationCoordinator.inspectLiveDeviceAiCapability(context)
            }

            // 3b. Q5 Device-Specific Local AI Capability Gate (Q5.007, Q5.014)
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("multiplatform_q5_ai_gate_box"),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Q5 Local AI Capability Gate: ${aiCapability.status.badge}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = QazCyan,
                    )
                    Text(
                        text = "ABI=${aiCapability.primaryAbi} (64-bit=${aiCapability.is64BitAbi}) · FreeRAM=${aiCapability.availableRamMb}MB · FreeDisk=${aiCapability.availableStorageMb}MB · Thermal=${aiCapability.thermalStatusLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = aiCapability.explanation,
                        style = MaterialTheme.typography.labelSmall,
                        color = QazAmber,
                    )
                }
            }

            // 4. Actions: Export Portable Manifest, Show Bridge Script & Q6-Q8 Parity Matrix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val res = QazMultiPlatformSupportEngine.exportPortableWorkspaceManifest(
                            context = context,
                            config = config,
                        )
                        exportStatusMsg = res.fold(
                            onSuccess = { file -> "Exported portable manifest -> ${file.name}" },
                            onFailure = { err -> "Export error: ${err.message}" },
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("multiplatform_export_manifest_btn"),
                ) {
                    Text("Export Manifest")
                }
                OutlinedButton(
                    onClick = { showBridgeScript = !showBridgeScript },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("multiplatform_generate_script_btn"),
                ) {
                    Text(
                        text = if (showBridgeScript) "Hide Bridge Script" else "Host Bridge Script",
                        color = QazCyan,
                    )
                }
            }

            var showQ9ToQ18ReleaseReport by remember { mutableStateOf(false) }

            OutlinedButton(
                onClick = { showParityReport = !showParityReport },
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("multiplatform_q6_q8_parity_btn"),
            ) {
                Text(
                    text = if (showParityReport) "Hide Q5–Q8 Cross-Target Parity Matrix" else "Inspect Q5–Q8 Cross-Target Parity Matrix",
                    color = QazEmerald,
                )
            }

            OutlinedButton(
                onClick = { showQ9ToQ18ReleaseReport = !showQ9ToQ18ReleaseReport },
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("multiplatform_q9_q18_release_gate_btn"),
            ) {
                Text(
                    text = if (showQ9ToQ18ReleaseReport) "Hide Q9–Q18 Experience & Release Gate Ledger" else "Inspect Q9–Q18 Experience & Release Gate Ledger",
                    color = QazCyan,
                )
            }

            exportStatusMsg?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = QazEmerald,
                    modifier = Modifier.testTag("multiplatform_export_status"),
                )
            }

            if (showParityReport) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("multiplatform_q6_q8_parity_box"),
                ) {
                    Text(
                        text = QazMultiPlatformSupportEngine.formatQ5ToQ8ParityAndAiGateReport(context),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazEmerald,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (showQ9ToQ18ReleaseReport) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("multiplatform_q9_q18_release_gate_box"),
                ) {
                    Text(
                        text = QazMultiPlatformSupportEngine.formatQ9ToQ18ReleaseAndExperienceReport(context),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazCyan,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (showBridgeScript) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("multiplatform_script_output_box"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${config.activeTargetPlatform.displayName} Bridge & AI Loopback Script",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazEmerald,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = QazMultiPlatformSupportEngine.generatePlatformBridgeScript(
                                target = config.activeTargetPlatform,
                                config = config,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazCyan,
                        )
                    }
                }
            }
        }
    }
}

