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
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Security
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
import com.example.qaz.contracts.QazPersonaBridgeProtocol
import com.example.qaz.contracts.QazPersonaId
import com.example.qaz.engines.QazRemasterV2Phase5VeraBridgeEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 5 (`RV2.05`) Studio Card:
 * Vera Bishop Canonical Package Rehydrator, Versioned Kotlin/Python Bridge & Strict LLM Separation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase5StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.05 Vera Bishop Restoration & Versioned Bridge v1.0.0 ready.\n" +
                "Verify offline deterministic ticks, strict LLM provenance separation, QAZ/Vera scope isolation, or manifest rehydration audit below."
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase5_vera_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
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
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = "Remaster v2.0 Phase 5 Vera Bishop Restoration and Bridge",
                        tint = QazMagenta,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 5 Vera Bishop Bridge",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Manifest Rehydrator · JSON Bridge v1.0.0 · Strict LLM Separation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazMagenta.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.05 P0/P1",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazMagenta,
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
                        val rep = QazRemasterV2Phase5VeraBridgeEngine.runPhase5VeraBridgeAudit(context)
                        consoleOutput = QazRemasterV2Phase5VeraBridgeEngine.formatCliReport(
                            report = rep,
                            includeRehydration = false,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase5_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazMagenta,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 5 Vera Bridge Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 5 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val audit = QazPersonaBridgeProtocol.auditWorkspaceRehydrationState()
                        consoleOutput = QazRemasterV2Phase5VeraBridgeEngine.formatRehydrationSummary(audit)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase5_rehydrate_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountTree,
                        contentDescription = "Inspect Vera Bishop Manifest Rehydration Status",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Rehydration Audit", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val tick = QazPersonaBridgeProtocol.runDeterministicTick(
                            personaId = QazPersonaId.VERA_BISHOP,
                            sessionId = "studio-offline",
                            eventId = "studio-ev-1",
                            userInput = "Verify offline tick with zero LLM",
                            llmConnected = false,
                            llmProposedReply = "Unverified model guess",
                        )
                        consoleOutput = buildString {
                            appendLine("=== OFFLINE DETERMINISTIC BRIDGE TICK (v${tick.contractVersion}) ===")
                            appendLine("Persona   : ${tick.personaId.displayName} (${tick.personaId.memoryScopeId})")
                            appendLine("LLM Route : ${tick.llmRouteStatus}")
                            appendLine("Affect    : ${tick.affectSummary} | Intent: ${tick.acceptedIntent}")
                            appendLine("Memories  : accepted=${tick.acceptedMemories.size} | proposed(blocked)=${tick.proposedMemories.size}")
                            append("AvatarRig : ${tick.avatarFrame.boneCount} bones · ${tick.avatarFrame.facialChannelCount} channels · renderedVisual=${tick.avatarFrame.renderedVisualVerified}")
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase5_tick_button"),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Hub,
                        contentDescription = "Run Offline Deterministic Persona Bridge Tick",
                        tint = QazEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Offline Bridge Tick", color = QazEmerald)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase5VeraBridgeEngine.runPhase5VeraBridgeAudit(context)
                        consoleOutput = buildString {
                            appendLine("=== PERSONA SCOPE & LLM PROVENANCE GUARD ===")
                            appendLine("QAZ Scope         : ${QazPersonaId.QAZ.memoryScopeId}")
                            appendLine("Vera Scope        : ${QazPersonaId.VERA_BISHOP.memoryScopeId}")
                            appendLine("Cross-Scope Guard : ${if (rep.dualPersonaIsolationPassed) "PASS (isolated)" else "FAIL"}")
                            appendLine("LLM Auto-Promote  : ${if (rep.llmAutoPromotionBlockedPassed) "BLOCKED (provenance enforced)" else "FAIL"}")
                            append("Crash Recovery    : ${if (rep.crashRecoveryRestorePassed) "PASS" else "FAIL"}")
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase5_isolation_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = "Verify QAZ and Vera Memory Scope Isolation",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Scope Isolation", color = QazAmber)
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
                        .testTag("rv2_phase5_output_console"),
                )
            }
        }
    }
}
