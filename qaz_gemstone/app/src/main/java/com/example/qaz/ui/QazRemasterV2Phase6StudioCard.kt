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
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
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
import com.example.qaz.engines.QazRemasterV2Phase6AiParityEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 6 (`RV2.06`) Studio Card:
 * Local AI Model Backend Parity (`llama.cpp`, LiteRT, ONNX Runtime, Optional Cloud)
 * + Interactive Python REPL & Modal Vim Requirements Verification.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase6StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.06 Local AI Backend Parity & Python REPL / Vim Requirements ready.\n" +
                "Verify llama.cpp/LiteRT/ONNX OS-ABI lanes, unresolved-hash provenance blocking, or run the 12-point Python REPL + Vim audit below."
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase6_ai_parity_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.55f)),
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
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = "Remaster v2.0 Phase 6 Local AI Parity and REPL Vim Audit",
                        tint = QazViolet,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 6 Local AI & REPL/Vim",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "llama.cpp · LiteRT · ONNX Parity · 12-Point Python REPL & Vim Suite",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazViolet.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.06 P1",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazViolet,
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
                        val rep = QazRemasterV2Phase6AiParityEngine.runPhase6Audit(context)
                        consoleOutput = QazRemasterV2Phase6AiParityEngine.formatCliReport(
                            report = rep,
                            includeMatrix = false,
                            includeReplVim = false,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase6_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazViolet,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 6 Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 6 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase6AiParityEngine.runPhase6Audit(context)
                        consoleOutput = QazRemasterV2Phase6AiParityEngine.formatBackendMatrix(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase6_matrix_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = "Inspect Local AI OS ABI Backend Matrix",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("AI Backend Matrix", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase6AiParityEngine.runAndroidReplAndVimRequirementsAudit(context)
                        consoleOutput = QazRemasterV2Phase6AiParityEngine.formatReplAndVimReport(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase6_repl_vim_button"),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = "Run 12-Point Python REPL and Vim Requirements Audit",
                        tint = QazEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("REPL + Vim Audit", color = QazEmerald)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase6AiParityEngine.runPhase6Audit(context)
                        consoleOutput = buildString {
                            appendLine("=== MODEL REGISTRY PROVENANCE & BENCHMARK HONESTY ===")
                            rep.parityAudit.registryEntries.forEach { m ->
                                appendLine("  • ${m.modelId} [${m.format.extension}/${m.quantization}] preset=${m.presetTier}")
                                appendLine("    Backend=${m.targetBackend.displayName} | RAM=${m.estimatedRuntimeRamMb}/${m.minRamMb}MB | installReady=${m.isInstallReady()} (pin required)")
                            }
                            rep.parityAudit.benchmarks.forEach { b ->
                                appendLine("  Bench [${b.labelBadge}]: ${b.modelId} on ${b.hardwareLabel} — ${b.measurementNote}")
                            }
                        }.trimEnd()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase6_provenance_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = "Inspect Model Registry Provenance and Honest Benchmarks",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Model Provenance", color = QazAmber)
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
                        .testTag("rv2_phase6_output_console"),
                )
            }
        }
    }
}
