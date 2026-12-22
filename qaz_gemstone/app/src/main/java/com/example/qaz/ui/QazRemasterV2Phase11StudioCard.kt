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
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ReportProblem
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
import com.example.qaz.contracts.QazReleaseHardeningEngine
import com.example.qaz.contracts.QazReleaseVerificationTier
import com.example.qaz.engines.QazRemasterV2Phase11ReleaseHardeningEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 11 (`RV2.11`, P0-Rel) Studio Card:
 * Final Release Hardening, Deterministic CycloneDX SBOM & Provenance, Live Privacy/Play
 * Permissions Gate, Lifecycle Upgrade/Rollback Audit & Honest Compatibility Matrix.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase11StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedLaneId by remember { mutableStateOf("android-arm64") }
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.11 Release Hardening & Honest Hardware Sign-Off Gate ready.\n" +
                "Inspect each target lane's honest verification status (never fabricating RELEASE VERIFIED without physical install), generate the CycloneDX SBOM, or run the Privacy & Lifecycle audit below."
        )
    }

    val selectedRow = remember(selectedLaneId) {
        QazReleaseHardeningEngine.DEFAULT_TARGET_MATRIX.firstOrNull { it.laneId == selectedLaneId }
            ?: QazReleaseHardeningEngine.DEFAULT_TARGET_MATRIX.first()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase11_release_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.60f)),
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
                        imageVector = Icons.AutoMirrored.Outlined.FactCheck,
                        contentDescription = "Remaster v2.0 Phase 11 Release Hardening and Hardware Sign-Off",
                        tint = QazEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 11 Release Hardening",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "CycloneDX SBOM · Privacy/A11y · Upgrade/Rollback · Honest Compat",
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
                        text = "RV2.11 P0-REL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Target Platform Compatibility Lane Chips (48dp touch targets)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    "android-arm64" to "Android ARM64",
                    "windows11-x64" to "Win11 x64",
                    "linux-x86_64" to "Linux x64",
                    "windows11-arm64" to "Win11 ARM64",
                    "linux-arm64" to "Linux ARM64",
                ).forEach { (laneId, label) ->
                    FilterChip(
                        selected = selectedLaneId == laneId,
                        onClick = { selectedLaneId = laneId },
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rv2_phase11_lane_$laneId"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazCyan.copy(alpha = 0.22f),
                            selectedLabelColor = QazCyan,
                        ),
                    )
                }
            }

            // Honest Per-Platform Release Gate Readout
            val tierColor = when (selectedRow.currentTier) {
                QazReleaseVerificationTier.RELEASE_VERIFIED -> QazEmerald
                QazReleaseVerificationTier.BUILD_AND_UNIT_TESTED -> QazCyan
                QazReleaseVerificationTier.STAGED_UNSIGNED -> QazAmber
                QazReleaseVerificationTier.NOT_BUILT -> QazAmber
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("rv2_phase11_lane_summary"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, tierColor.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "[${selectedRow.currentTier.badge}] ${selectedRow.platformLabel} (${selectedRow.architecture})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tierColor,
                    )
                    Text(
                        text = selectedRow.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Remaining Gate for RELEASE VERIFIED: ${selectedRow.remainingGate}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazAmber,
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
                        val rep = QazRemasterV2Phase11ReleaseHardeningEngine.runPhase11Audit(context)
                        consoleOutput = QazRemasterV2Phase11ReleaseHardeningEngine.formatCliReport(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase11_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 11 Release Hardening Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 11 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase11ReleaseHardeningEngine.runPhase11Audit(context)
                        consoleOutput = QazRemasterV2Phase11ReleaseHardeningEngine.formatSbomSummary(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase11_sbom_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = "Generate Deterministic CycloneDX SBOM and SHA-256",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("CycloneDX SBOM", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase11ReleaseHardeningEngine.runPhase11Audit(context)
                        consoleOutput = QazRemasterV2Phase11ReleaseHardeningEngine.formatPrivacyAndA11ySummary(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase11_privacy_button"),
                    border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = "Inspect Privacy, Play Permissions, Lifecycle and Accessibility Sign-Off",
                        tint = QazViolet,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Privacy & A11y", color = QazViolet)
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = QazRemasterV2Phase11ReleaseHardeningEngine.formatCompatibilityAndKnownIssuesSummary()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase11_compat_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReportProblem,
                        contentDescription = "Show Compatibility Matrix and Known Issues",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Compat & Issues", color = QazAmber)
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
                        .testTag("rv2_phase11_output_console"),
                )
            }
        }
    }
}
