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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazCompanionToolConsentEngine
import com.example.qaz.engines.QazEncryptedCompanionMemoryEngine
import com.example.qaz.engines.QazGgufHeaderQuantPlannerEngine
import com.example.qaz.engines.QazLlamaJniLifecycleEngine
import com.example.qaz.engines.QazLoopbackSseIsolationEngine
import com.example.qaz.engines.QazModelFoundryPinEngine
import com.example.qaz.engines.QazOfflineRagCitationEngine
import com.example.qaz.engines.QazPersonaIsolationDoctrineEngine
import com.example.qaz.engines.QazPromptTemplateFidelityEngine
import com.example.qaz.engines.QazThermalTokenBenchmarkEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private enum class QazEra5SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0401–0450"),
    PART_2("part2", "Part 2 · 0451–0500"),
}

/**
 * Q Evolution Era 5 (QE.0401–QE.0500 — 100% Complete): Offline AI Inference, Model Foundry & QAZ/Vera Companions.
 *
 * Exposes all 10 interactive Era 5 offline AI inference, loopback SSE, SHA-256 pin foundry,
 * GGUF header/quant planner, prompt template, QAZ/Vera persona isolation, encrypted memory,
 * offline RAG citation, tool consent dry-run, and thermal benchmark engines with 48dp targets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra5AiStudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activePart by remember { mutableStateOf(QazEra5SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 5 100% complete (QE.0401–QE.0500 · 10/10 Offline AI, Foundry & QAZ/Vera pillars) · Run any interactive audit below.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era5_ai_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.45f)),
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
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Q Evolution Era 5 Offline AI and Companion Studio",
                        tint = QazMagenta,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 5 · Offline AI, Foundry & Companions (QE.0401–0500)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 pillars complete · llama JNI, Loopback SSE, Pins, GGUF, Templates, Personas, RAG & Bench",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazMagenta.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "500/1000 QE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazMagenta,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazEra5SubPart.entries.forEach { part ->
                    val selected = activePart == part
                    FilterChip(
                        selected = selected,
                        onClick = { activePart = part },
                        label = { Text(part.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazMagenta.copy(alpha = 0.22f),
                            selectedLabelColor = QazMagenta,
                        ),
                    )
                }
            }

            if (activePart == QazEra5SubPart.PART_1) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazLlamaJniLifecycleEngine.runLifecycleAndAbiAudit(context)
                            consoleOutput = "QE.0401–0410 llama JNI: abi=${rep.abiAssessment.primaryAbi} · " +
                                "64bit=${rep.abiAssessment.is64BitCapable} · transitions=${rep.validTransitionVerified} · " +
                                "doubleFreeBlock=${rep.doubleFreeBlocked} · zeroDCL=${rep.abiAssessment.zeroDclVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_llamajni_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazMagenta,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = "Audit Embedded llama.cpp JNI Lifecycle and ABI",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("llama JNI")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazLoopbackSseIsolationEngine.runLoopbackAndSseAudit()
                            consoleOutput = "QE.0411–0420 Loopback SSE: loopbackOk=${rep.loopbackHostsAllowed} · " +
                                "extBlock=${rep.externalHostsBlocked} · ssrfBlock=${rep.ssrfMetadataBlocked} · " +
                                "sseOk=${rep.sseStreamingVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_loopback_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lan,
                            contentDescription = "Audit Loopback 127.0.0.1 Isolation and SSE Streaming",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Loopback SSE", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazModelFoundryPinEngine.runFoundryPinAudit(context)
                            consoleOutput = "QE.0421–0430 Foundry Pins: entries=${rep.catalogEntryCount} · " +
                                "failClosed=${rep.failClosedPinPolicyVerified} · zeroWeights=${rep.zeroBundledWeightsInApk} · " +
                                "tamperBlock=${rep.tamperMismatchRejected} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_foundry_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = "Audit Starter Model Foundry SHA-256 Pins",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Foundry Pins", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazGgufHeaderQuantPlannerEngine.runGgufInspectorAudit()
                            val p = rep.samplePlan
                            consoleOutput = "QE.0431–0440 GGUF Planner: headerOk=${rep.validHeaderParsed} · " +
                                "drift=${rep.driftRescanDetected} · ${p.paramsBillions}B ${p.quantization}=${p.totalEstimatedMb}MB/${p.availableRamMb}MB (${p.verdict.label}) (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_gguf_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Audit GGUF Header Parser and Quantization Fit Planner",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("GGUF Planner", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazPromptTemplateFidelityEngine.runTemplateFidelityAudit()
                            consoleOutput = "QE.0441–0450 Prompt Templates: ChatML=${rep.chatMlFidelityOk} · " +
                                "Zephyr=${rep.zephyrFidelityOk} · Phi3=${rep.phi3FidelityOk} · Llama3=${rep.llama3FidelityOk} · " +
                                "injectionSafe=${rep.controlTokenInjectionNeutralized} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_prompttpl_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = "Audit Model-Specific Prompt Template Fidelity",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Templates", color = QazMagenta)
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazPersonaIsolationDoctrineEngine.runPersonaIsolationAudit()
                            consoleOutput = "QE.0451–0460 Personas: QAZ=${rep.qazDoctrinePassed} · " +
                                "Vera=${rep.veraIsolationPassed} · zeroBleed=${rep.zeroCrossPersonaBleed} · " +
                                "jailbreakBlock=${rep.jailbreakOverrideBlocked} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_personas_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazMagenta,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Groups,
                            contentDescription = "Audit QAZ Core and Vera Bishop Persona Isolation",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("QAZ / Vera")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazEncryptedCompanionMemoryEngine.runEncryptedMemoryAudit(context)
                            consoleOutput = "QE.0461–0470 AI Memory Vault: optOutBlock=${rep.optOutWriteBlocked} · " +
                                "aesGcm=${rep.aesGcmRoundTripVerified} · wrongPassBlock=${rep.wrongPassphraseRejected} · " +
                                "tamperBlock=${rep.ciphertextTamperRejected} · wipe=${rep.atomicWipeVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_aimem_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Audit Opt-In Encrypted Companion Memory Vault",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("AI Memory", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazOfflineRagCitationEngine.runOfflineRagAudit()
                            consoleOutput = "QE.0471–0480 Offline RAG: chunks=${rep.chunkCount} · " +
                                "top=${rep.topCitation} · l1Block=${rep.l1SandboxBlocked} · " +
                                "traversalBlock=${rep.traversalBlocked} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_ragidx_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ManageSearch,
                            contentDescription = "Audit Offline RAG Chunking and File-Line Citations",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Offline RAG", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazCompanionToolConsentEngine.runToolConsentAudit()
                            consoleOutput = "QE.0481–0490 AI Tools Consent: readOk=${rep.readOnlyAutoAllowed} · " +
                                "writeConsent=${rep.writeRequiresConsentVerified} · missingBlock=${rep.missingTokenBlocked} · " +
                                "injectBlock=${rep.l1AndShellInjectionBlocked} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_aitools_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Gavel,
                            contentDescription = "Audit Consent-Gated Companion Tool Execution",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Tool Consent", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazThermalTokenBenchmarkEngine.runThermalBenchmarkAudit(context)
                            val b = rep.latestBenchmark
                            consoleOutput = "QE.0491–0500 Thermal Bench: monotonic=${rep.monotonicThrottlingVerified} · " +
                                "run=${b.runId} · ${b.tokensEvaluated}tok/${b.totalMicros}us · " +
                                "ledger=${rep.ledgerPersistedCount} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era5_aibench_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Speed,
                            contentDescription = "Run Thermal-Aware Token Benchmark and Ledger Audit",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("AI Bench", color = QazMagenta)
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe_era5_output_console"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    text = consoleOutput,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}
