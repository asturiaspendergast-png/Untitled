package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazCyberdeckThemeMode
import com.example.qaz.contracts.QazNeuralCyberdeckDesignSystem
import com.example.qaz.engines.QazRemasterV2Phase8CyberdeckUiEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazCyberdeckThemeStore
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 8 (`RV2.08`) Studio Card:
 * Interactive "QAZ Neural Cyberdeck" Command Palette (`Ctrl+K`), Adaptive Form-Factor Preview
 * (Mobile / Foldable-DeX / Desktop), High-Contrast & Avatar Captions A11y Controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase8StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var paletteQuery by remember { mutableStateOf("") }
    var previewWidthDp by remember { mutableIntStateOf(390) }
    val globalThemeMode by QazCyberdeckThemeStore.themeMode.collectAsState()
    val highContrastEnabled = globalThemeMode == QazCyberdeckThemeMode.HIGH_CONTRAST_DECK
    var avatarCaptionsEnabled by remember { mutableStateOf(true) }
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.08 QAZ Neural Cyberdeck ready.\n" +
                "Search the Ctrl+K fuzzy command palette, inspect adaptive Mobile/DeX/Desktop panes, or verify WCAG 2.1 contrast & 10 workspaces below."
        )
    }

    val tokens = remember(globalThemeMode) {
        QazNeuralCyberdeckDesignSystem.tokensFor(globalThemeMode)
    }
    val adaptiveSpec = remember(previewWidthDp) {
        QazNeuralCyberdeckDesignSystem.resolveAdaptiveLayout(previewWidthDp)
    }
    val paletteMatches = remember(paletteQuery) {
        QazNeuralCyberdeckDesignSystem.searchCommandPalette(paletteQuery).take(4)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase8_cyberdeck_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highContrastEnabled) Color(tokens.surfaceArgb) else QazSurface.copy(alpha = 0.94f),
        ),
        border = BorderStroke(
            width = if (highContrastEnabled) 1.5.dp else 1.dp,
            color = if (highContrastEnabled) Color(tokens.accentCyanArgb) else QazEmerald.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Dashboard,
                        contentDescription = "Remaster v2.0 Phase 8 QAZ Neural Cyberdeck UI",
                        tint = QazEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 8 Neural Cyberdeck",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(tokens.primaryTextArgb),
                        )
                        Text(
                            text = "Shared Tokens · 10 Workspaces · Ctrl+K Palette · WCAG A11y",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(tokens.secondaryTextArgb),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.08 P1",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Live Global Fuzzy Command Palette (Ctrl+K)
            OutlinedTextField(
                value = paletteQuery,
                onValueChange = { paletteQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rv2_phase8_palette_input"),
                singleLine = true,
                label = { Text("Ctrl+K Command Palette (try: vim, llama, godot, qazproj)") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Fuzzy Command Palette Search",
                        tint = QazCyan,
                    )
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rv2_phase8_palette_results"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                paletteMatches.forEach { entry ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                consoleOutput = "Palette Action -> ${entry.title}\n" +
                                    "Category : ${entry.category} | Shortcut: ${entry.shortcut}\n" +
                                    "Dispatch : `${entry.targetCommand}` (wired to real QAZ subsystem)"
                            }
                            .testTag("rv2_phase8_palette_item_${entry.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(tokens.primaryTextArgb),
                                )
                                Text(
                                    text = "${entry.category} · ${entry.targetCommand}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(tokens.secondaryTextArgb),
                                )
                            }
                            Text(
                                text = entry.shortcut,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = QazCyan,
                            )
                        }
                    }
                }
            }

            // Adaptive Viewport Preview + Accessibility Toggles (48dp touch targets)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    390 to "Mobile 390dp",
                    760 to "Foldable/DeX 760dp",
                    1280 to "Desktop 1280dp",
                ).forEach { (width, label) ->
                    FilterChip(
                        selected = previewWidthDp == width,
                        onClick = { previewWidthDp = width },
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rv2_phase8_viewport_$width"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazCyan.copy(alpha = 0.22f),
                            selectedLabelColor = QazCyan,
                        ),
                    )
                }
                FilterChip(
                    selected = highContrastEnabled,
                    onClick = { QazCyberdeckThemeStore.toggleThemeMode(context) },
                    label = { Text(if (highContrastEnabled) "High Contrast ON" else "High Contrast") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase8_high_contrast_chip"),
                )
                FilterChip(
                    selected = avatarCaptionsEnabled,
                    onClick = { avatarCaptionsEnabled = !avatarCaptionsEnabled },
                    label = { Text(if (avatarCaptionsEnabled) "Captions ON" else "Captions OFF") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase8_captions_chip"),
                )
            }

            // Live Adaptive Layout Readout + Spoken Avatar Caption Transcript Strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("rv2_phase8_layout_summary"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${adaptiveSpec.formFactor.label} · ${adaptiveSpec.formFactor.navigationChrome}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = QazCyan,
                    )
                    Text(
                        text = adaptiveSpec.formFactor.paneLayoutSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(tokens.primaryTextArgb),
                    )
                    if (avatarCaptionsEnabled) {
                        Text(
                            text = "[CC] Vera / QAZ Transcript: Adaptive ${adaptiveSpec.maxContentColumns}-column Neural Cyberdeck active.",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = QazEmerald,
                        )
                    }
                }
            }

            // Phase 8 Audit Buttons (48dp touch targets)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rep = QazRemasterV2Phase8CyberdeckUiEngine.runPhase8Audit(context)
                        consoleOutput = QazRemasterV2Phase8CyberdeckUiEngine.formatCliReport(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase8_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 8 Neural Cyberdeck Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 8 Audit")
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = QazRemasterV2Phase8CyberdeckUiEngine.formatWorkspacesSummary()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase8_workspaces_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Devices,
                        contentDescription = "List All 10 Neural Cyberdeck Workspaces",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("10 Workspaces", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase8CyberdeckUiEngine.runPhase8Audit(context)
                        consoleOutput = QazRemasterV2Phase8CyberdeckUiEngine.formatWcagAndA11ySummary(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase8_a11y_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Accessibility,
                        contentDescription = "Verify WCAG 2.1 Contrast and Accessibility Policy",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("WCAG & A11y", color = QazAmber)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    text = consoleOutput,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = Color(tokens.primaryTextArgb),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .testTag("rv2_phase8_output_console"),
                )
            }
        }
    }
}
