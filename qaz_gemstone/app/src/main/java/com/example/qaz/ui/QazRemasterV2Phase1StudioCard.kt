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
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazRemasterV2Phase1VerticalSliceEngine
import com.example.qaz.platform.android.QazAndroidHostPlatformBundle
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 1 (`RV2.01`) Studio Card:
 * Shared KMP `:shared-contracts` & Desktop JVM Vertical Slice (`:desktop-app`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase1StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.01 Shared KMP Contracts (:shared-contracts) & Desktop JVM Host (:desktop-app) ready.\n" +
                "Run the Phase 1 vertical slice audit or inspect the shared workspace coordinator below."
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase1_vertical_slice_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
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
                        imageVector = Icons.Outlined.Devices,
                        contentDescription = "Remaster v2.0 Phase 1 Shared KMP and Desktop Slice",
                        tint = QazEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 1 Vertical Slice",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "KMP :shared-contracts · Android :app · JVM :desktop-app",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.01 P0",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rep = QazRemasterV2Phase1VerticalSliceEngine.runPhase1VerticalSliceAudit(context)
                        consoleOutput = QazRemasterV2Phase1VerticalSliceEngine.formatCliReport(rep, includeWorkspaceSummary = false)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase1_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 1 Vertical Slice Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 1 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val coord = QazAndroidHostPlatformBundle(context, isDesktopModeActive = false).createCoordinator()
                        coord.runContractVerification()
                        consoleOutput = coord.formatSummaryReport()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase1_shared_coord_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = "Inspect Shared KMP Workspace Coordinator State",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Shared Coordinator", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val coord = QazAndroidHostPlatformBundle(context, isDesktopModeActive = true).createCoordinator()
                        val dirs = coord.state.directoryMap
                        consoleOutput = buildString {
                            appendLine("Shared Directory Adapter (Android Host):")
                            appendLine("  Integrity : ${coord.state.storageIntegrityPassed}")
                            appendLine("  Config    : ${dirs.configDir}")
                            appendLine("  Projects  : ${dirs.persistentProjectsDir}")
                            dirs.logicalTiers.forEach { (k, v) -> appendLine("  • $k -> $v") }
                            appendLine("Desktop Host (:desktop-app):")
                            appendLine("  • Windows 11: %APPDATA% / %USERPROFILE% / %LOCALAPPDATA%")
                            appendLine("  • Linux     : XDG_CONFIG_HOME / XDG_DATA_HOME / XDG_STATE_HOME")
                        }.trimEnd()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase1_paths_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = "Inspect Cross-Platform Storage Path Contracts",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Path Adapters", color = QazAmber)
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
                        .testTag("rv2_phase1_output_console"),
                )
            }
        }
    }
}
