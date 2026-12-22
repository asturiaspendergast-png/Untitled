package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.companion.QazCompanionToolApprovalLedger
import com.example.qaz.companion.QazDualPersonaLabReport
import com.example.qaz.companion.QazDualPersonaRegressionLab
import com.example.qaz.companion.QazFoundryVerificationQueue
import com.example.qaz.companion.QazFoundryVerifyStatus
import com.example.qaz.companion.QazGgufKvCacheSimulator
import com.example.qaz.companion.QazGgufQuantPreset
import com.example.qaz.companion.QazMemoryFitVerdict
import com.example.qaz.companion.QazOfflineRagEngine
import com.example.qaz.companion.QazRagRetrievalResult
import com.example.qaz.companion.QazToolApprovalDecision
import com.example.qaz.companion.QazToolRiskLevel
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * Era II Part 2 (Qphase 16–20): Offline AI, RAG, Persona Lab, KV-Cache Simulator,
 * Model Foundry Verification Queue & Companion Tool-Call Approval Ledger panel.
 */
@Composable
fun QazEra2OfflineAiLabPanel(
    activeTier: IsolationTier,
    availableRamBytes: Long?,
    onSendGroundedPrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        "Q16 RAG",
        "Q17 Personas",
        "Q18 KV Sim",
        "Q19 Queue",
        "Q20 Tools",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("era2_offline_ai_lab_panel"),
        shape = RoundedCornerShape(14.dp),
        color = QazSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.48f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "Era II Offline AI Lab",
                    tint = QazCyan,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Era II Offline AI & Foundry Lab (Qphase 16–20)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazCyan,
                    )
                    Text(
                        text = "100% local · Zero cloud calls · Provenance, Personas, RAM Fit, SHA-256 & Tool Consent",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("era2_ai_tab_$idx"),
                    )
                }
            }

            when (selectedTab) {
                0 -> QazOfflineRagTab(
                    onSendGroundedPrompt = onSendGroundedPrompt,
                )
                1 -> QazDualPersonaLabTab()
                2 -> QazGgufKvSimTab(
                    initialAvailRamMb = (availableRamBytes?.div(1024L * 1024L) ?: 3200L).coerceIn(1024L, 16384L),
                )
                3 -> QazFoundryQueueTab(activeTier = activeTier)
                else -> QazToolApprovalLedgerTab(activeTier = activeTier)
            }
        }
    }
}

@Composable
private fun QazOfflineRagTab(
    onSendGroundedPrompt: (String) -> Unit,
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("QAZ") }
    var lastResult by remember { mutableStateOf<QazRagRetrievalResult?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era2_rag_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Local Tier 3/4 RAG Query") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era2_rag_query_input"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    lastResult = QazOfflineRagEngine.retrieveCitations(
                        context = context,
                        query = query,
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era2_rag_scan_btn"),
            ) {
                Icon(Icons.Outlined.Search, contentDescription = "Scan Tier 3 and 4 docs")
                Text("Scan Local Docs", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(
                onClick = {
                    val res = lastResult ?: QazOfflineRagEngine.retrieveCitations(context, query)
                    lastResult = res
                    onSendGroundedPrompt(res.groundedContextBlock)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era2_rag_inject_btn"),
            ) {
                Text("Inject Citations")
            }
        }
        val res = lastResult
        if (res != null) {
            Text(
                text = "Scanned ${res.scannedFileCount} file(s) · ${res.totalChunkCount} chunks · ${res.citations.size} citation(s)",
                style = MaterialTheme.typography.labelSmall,
                color = QazEmerald,
                modifier = Modifier.testTag("era2_rag_summary"),
            )
            res.citations.take(3).forEach { c ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${c.provenanceTag} · score=${c.score}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = QazCyan,
                        )
                        Text(
                            text = c.excerpt,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QazDualPersonaLabTab() {
    var report by remember { mutableStateOf<QazDualPersonaLabReport?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era2_persona_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { report = QazDualPersonaRegressionLab.runFullSuite() },
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
                .testTag("era2_persona_run_btn"),
        ) {
            Icon(Icons.AutoMirrored.Outlined.FactCheck, contentDescription = "Run QAZ vs Vera policy-contract check")
            Text("Run QAZ vs Vera Bishop Policy-Contract Check", modifier = Modifier.padding(start = 6.dp))
        }
        val rep = report
        if (rep != null) {
            Text(
                text = "QAZ ${rep.qazPassedCount}/${rep.totalFixtures} · Vera ${rep.veraPassedCount}/${rep.totalFixtures} · Separation ${rep.identitySeparationPassedCount}/${rep.totalFixtures}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (rep.allPassed) QazEmerald else QazCoral,
                modifier = Modifier.testTag("era2_persona_summary"),
            )
            rep.rows.take(3).forEach { row ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "[${row.fixture.id}] ${row.fixture.category} · ${if (row.distinctIdentityVerified) "ISOLATED" else "BLEED"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = QazCyan,
                        )
                        Text(
                            text = "QAZ: ${row.qazOutcome.policyEvaluationText}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Vera: ${row.veraOutcome.policyEvaluationText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QazGgufKvSimTab(initialAvailRamMb: Long) {
    var presetIndex by rememberSaveable { mutableIntStateOf(1) }
    var quantCode by rememberSaveable { mutableStateOf(QazGgufQuantPreset.Q4_K_M.code) }
    var contextTokens by rememberSaveable { mutableIntStateOf(2048) }
    var availRamMb by rememberSaveable { mutableLongStateOf(initialAvailRamMb) }

    val preset = QazGgufKvCacheSimulator.PRESETS[presetIndex.coerceIn(0, QazGgufKvCacheSimulator.PRESETS.lastIndex)]
    val quant = QazGgufQuantPreset.fromCode(quantCode)
    val sim = remember(preset, quant, contextTokens, availRamMb) {
        QazGgufKvCacheSimulator.simulate(
            preset = preset,
            quant = quant,
            contextTokens = contextTokens,
            availableRamMb = availRamMb,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era2_kvsim_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QazGgufKvCacheSimulator.PRESETS.forEachIndexed { idx, p ->
                FilterChip(
                    selected = presetIndex == idx,
                    onClick = { presetIndex = idx },
                    label = { Text(p.displayName, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era2_kv_preset_$idx"),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(QazGgufQuantPreset.Q3_K_M, QazGgufQuantPreset.Q4_K_M, QazGgufQuantPreset.Q8_0).forEach { q ->
                FilterChip(
                    selected = quant == q,
                    onClick = { quantCode = q.code },
                    label = { Text(q.code, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era2_kv_quant_${q.code}"),
                )
            }
            listOf(1024, 2048, 4096).forEach { ctx ->
                FilterChip(
                    selected = contextTokens == ctx,
                    onClick = { contextTokens = ctx },
                    label = { Text("ctx $ctx", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era2_kv_ctx_$ctx"),
                )
            }
        }
        val verdictColor = when (sim.fitVerdict) {
            QazMemoryFitVerdict.COMFORTABLE -> QazEmerald
            QazMemoryFitVerdict.TIGHT_REDUCE_CONTEXT -> QazAmber
            QazMemoryFitVerdict.OOM_RISK_BLOCKED -> QazCoral
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, verdictColor.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era2_kvsim_result_card"),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Memory, contentDescription = "Memory Fit Verdict", tint = verdictColor)
                    Text(
                        text = "${sim.fitVerdict.badge} · ${sim.thermalEnvelope.badge}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = verdictColor,
                    )
                }
                Text(
                    text = "Weights ${sim.weightsMb} MB + KV ${sim.kvCacheMb} MB + Scratch ${sim.runtimeScratchMb} MB = ${sim.totalPeakRamMb} MB (Budget ${sim.availableRamMb} MB)",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = sim.guidance,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QazFoundryQueueTab(activeTier: IsolationTier) {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(QazFoundryVerificationQueue.loadSnapshot(context)) }
    var pathDraft by rememberSaveable { mutableStateOf("models/starter.gguf") }
    var shaDraft by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era2_foundry_queue_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = pathDraft,
            onValueChange = { pathDraft = it },
            label = { Text("Staged Model Relative Path (L${activeTier.level})") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    QazFoundryVerificationQueue.enqueueJob(
                        context = context,
                        modelName = pathDraft.substringAfterLast('/'),
                        relativePath = pathDraft,
                        expectedSha256 = shaDraft,
                        tier = activeTier,
                    )
                    snapshot = QazFoundryVerificationQueue.loadSnapshot(context)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era2_queue_enqueue_btn"),
            ) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = "Enqueue checksum verification")
                Text("Enqueue Check", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(
                onClick = {
                    val first = snapshot.jobs.firstOrNull {
                        it.status == QazFoundryVerifyStatus.QUEUED || it.status == QazFoundryVerifyStatus.PAUSED
                    }
                    if (first != null) {
                        QazFoundryVerificationQueue.verifyJobNow(context, first.jobId)
                        snapshot = QazFoundryVerificationQueue.loadSnapshot(context)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era2_queue_verify_btn"),
            ) {
                Text("Verify Next")
            }
        }
        Text(
            text = "Queue: ${snapshot.jobs.size} job(s) · Audit Ledger: ${snapshot.ledger.size} entry(s)",
            style = MaterialTheme.typography.labelSmall,
            color = QazCyan,
            modifier = Modifier.testTag("era2_queue_summary"),
        )
        snapshot.jobs.take(3).forEach { job ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "[${job.jobId}] ${job.modelName} · ${job.status.badge}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (job.status == QazFoundryVerifyStatus.VERIFIED_PASS) QazEmerald else QazAmber,
                    )
                    Text(
                        text = job.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun QazToolApprovalLedgerTab(activeTier: IsolationTier) {
    val context = LocalContext.current
    var commandDraft by rememberSaveable { mutableStateOf("qaz-rag QAZ") }
    var records by remember { mutableStateOf(QazCompanionToolApprovalLedger.listLedger(context)) }
    val preview = remember(commandDraft, activeTier) {
        QazCompanionToolApprovalLedger.buildDryRunPreview(commandDraft, activeTier)
    }
    val riskColor = when (preview.riskLevel) {
        QazToolRiskLevel.LOW_READ_ONLY -> QazEmerald
        QazToolRiskLevel.MEDIUM_WORKSPACE_WRITE -> QazAmber
        QazToolRiskLevel.HIGH_DESTRUCTIVE -> QazMagenta
        QazToolRiskLevel.BLOCKED_POLICY -> QazCoral
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era2_tool_ledger_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = commandDraft,
            onValueChange = { commandDraft = it },
            label = { Text("Tool Command for Dry-Run Preview") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era2_tool_cmd_input"),
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
            border = BorderStroke(1.dp, riskColor.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era2_tool_preview_card"),
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Security, contentDescription = "Tool Dry-Run Risk", tint = riskColor)
                    Text(
                        text = preview.riskLevel.badge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = riskColor,
                    )
                }
                Text(
                    text = "${preview.affectedScope} — ${preview.policyReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val rec = QazCompanionToolApprovalLedger.proposeToolCall(context, commandDraft, activeTier)
                    if (rec.decision == QazToolApprovalDecision.PENDING) {
                        QazCompanionToolApprovalLedger.approveToolCall(context, rec.callId)
                    }
                    records = QazCompanionToolApprovalLedger.listLedger(context)
                },
                enabled = preview.canApprove,
                colors = ButtonDefaults.buttonColors(containerColor = QazEmerald),
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era2_tool_approve_btn"),
            ) {
                Text("Log & Approve")
            }
            OutlinedButton(
                onClick = {
                    val rec = QazCompanionToolApprovalLedger.proposeToolCall(context, commandDraft, activeTier)
                    if (rec.decision == QazToolApprovalDecision.PENDING) {
                        QazCompanionToolApprovalLedger.denyToolCall(context, rec.callId)
                    }
                    records = QazCompanionToolApprovalLedger.listLedger(context)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era2_tool_deny_btn"),
            ) {
                Text("Log & Deny")
            }
        }
        Text(
            text = "Audit Ledger: ${records.size} record(s) · Approved ${records.count { it.decision == QazToolApprovalDecision.APPROVED }} · Blocked ${records.count { it.decision == QazToolApprovalDecision.BLOCKED }}",
            style = MaterialTheme.typography.labelSmall,
            color = QazCyan,
            modifier = Modifier
                .heightIn(min = 18.dp)
                .testTag("era2_tool_ledger_summary"),
        )
    }
}
