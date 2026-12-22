package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazWorkbenchExtensionId
import com.example.qaz.engines.QazRemasterV2Phase9WorkbenchEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 9 (`RV2.09`, P2) Studio Card:
 * Interactive Developer Workbench Expansion — independently permissioned & optional
 * LSP/DAP, Git UI & Templates, Jupyter `.ipynb` Round-Trip, SSH/WSL2/Docker Connectors,
 * and Zero-DCL `.qazplugin` + Sandboxed WASM Proof-of-Concept.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase9StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var enabledExtensions by remember {
        mutableStateOf(QazWorkbenchExtensionId.entries.toSet())
    }
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.09 Developer Workbench Expansion ready.\n" +
                "Toggle optional extensions on/off to verify core isolation, run the .ipynb round-trip, or test the Zero-DCL WASM PoC below."
        )
    }

    val coreSafetyBanner = remember(enabledExtensions) {
        QazRemasterV2Phase9WorkbenchEngine.evaluateActiveExtensions(enabledExtensions)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase9_workbench_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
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
                        imageVector = Icons.Outlined.Build,
                        contentDescription = "Remaster v2.0 Phase 9 Developer Workbench Expansion",
                        tint = QazCyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 9 Developer Workbench",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "LSP/DAP · Git UI · .ipynb Notebooks · SSH/WSL2/Docker · WASM PoC",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.09 P2",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Independently Permissioned & Optional Extension Toggles (48dp touch targets)
            Text(
                text = "Optional Permissioned Extensions (disable any/all without breaking core QAZ):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QazWorkbenchExtensionId.entries.forEach { ext ->
                    val selected = ext in enabledExtensions
                    val shortLabel = when (ext) {
                        QazWorkbenchExtensionId.LSP_CLIENT -> "LSP 3.17"
                        QazWorkbenchExtensionId.DAP_DEBUGGER -> "DAP Debug"
                        QazWorkbenchExtensionId.GIT_WORKBENCH -> "Git UI"
                        QazWorkbenchExtensionId.JUPYTER_NOTEBOOKS -> ".ipynb Lab"
                        QazWorkbenchExtensionId.REMOTE_CONNECTORS -> "SSH/WSL2/Docker"
                        QazWorkbenchExtensionId.WASM_PLUGIN_SANDBOX -> "WASM SDK"
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            enabledExtensions = if (selected) enabledExtensions - ext else enabledExtensions + ext
                        },
                        label = { Text(shortLabel) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rv2_phase9_ext_${ext.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = QazEmerald,
                        ),
                    )
                }
            }

            // Live Core-Isolation & Optionality Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("rv2_phase9_core_isolation_banner"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.40f)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = coreSafetyBanner,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = QazEmerald,
                    )
                    Text(
                        text = "Zero-DCL enforced: .dex/.jar/.so/.dll plugins rejected · Known-host pinning mandatory for SSH/SFTP.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Action Buttons (48dp touch targets)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rep = QazRemasterV2Phase9WorkbenchEngine.runPhase9Audit(context)
                        consoleOutput = QazRemasterV2Phase9WorkbenchEngine.formatCliReport(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase9_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 9 Developer Workbench Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 9 Audit")
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = QazRemasterV2Phase9WorkbenchEngine.formatIpynbRoundTripSummary()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase9_ipynb_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = "Run Jupyter .ipynb Round-Trip Verification",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(".ipynb Round-Trip", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase9WorkbenchEngine.runPhase9Audit(context)
                        consoleOutput = QazRemasterV2Phase9WorkbenchEngine.formatPluginsAndWasmSummary(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase9_wasm_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = "Verify Zero-DCL Extension SDK and WASM Proof of Concept",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("WASM & Zero-DCL", color = QazAmber)
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = buildString {
                            appendLine(QazRemasterV2Phase9WorkbenchEngine.formatLspAndDapSummary())
                            appendLine()
                            appendLine(QazRemasterV2Phase9WorkbenchEngine.formatRemoteConnectorsSummary())
                        }.trimEnd()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase9_remote_button"),
                    border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudQueue,
                        contentDescription = "Inspect LSP, DAP, SSH, WSL2 and Container Connectors",
                        tint = QazViolet,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("LSP / Remote", color = QazViolet)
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
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .testTag("rv2_phase9_output_console"),
                )
            }
        }
    }
}
