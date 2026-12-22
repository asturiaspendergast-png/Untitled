package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazToolActionKind
import com.example.qaz.engines.QazToolDecision
import com.example.qaz.engines.QazToolExecutionStatus
import com.example.qaz.engines.QazToolRequest
import com.example.qaz.engines.QazUnifiedToolBroker
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import java.io.File

/**
 * Wave 14 (AI-04) — Interactive Unified AI Tool Broker Approval Gate & Secret-Redacted Audit Console.
 *
 * Proves visibly that inference never writes silently: mutating tool calls produce a unified diff
 * dry-run preview and require an explicit single-use approval token before touching disk.
 */
@Composable
fun QazUnifiedToolBrokerCard(
    workspaceRoot: File,
    modifier: Modifier = Modifier,
) {
    var targetRelPath by remember { mutableStateOf("ai_broker_note.txt") }
    var proposedBody by remember { mutableStateOf("# Reviewed QAZ Companion Patch\nstatus = verified_by_user\n") }
    var stagedDecision by remember { mutableStateOf<QazToolDecision?>(null) }
    var lastResult by remember { mutableStateOf<QazToolDecision?>(null) }
    var auditRevision by remember { mutableIntStateOf(0) }

    val auditTail = remember(auditRevision) {
        QazUnifiedToolBroker.auditLog().takeLast(5).reversed()
    }

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_tool_broker_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.GppGood,
                    contentDescription = null,
                    tint = QazViolet,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Unified AI Tool Broker & Approval Gate (AI-04)",
                        style = MaterialTheme.typography.titleSmall,
                        color = QazViolet,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Pending: ${QazUnifiedToolBroker.pendingCount()} · Scope: ${workspaceRoot.name} · L1 & '..' blocked",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = targetRelPath,
                onValueChange = { targetRelPath = it },
                label = { Text("Relative Target File") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qaz_tool_broker_path_input"),
            )
            OutlinedTextField(
                value = proposedBody,
                onValueChange = { proposedBody = it },
                label = { Text("Proposed Patch Content") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qaz_tool_broker_content_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        workspaceRoot.mkdirs()
                        val decision = QazUnifiedToolBroker.submit(
                            QazToolRequest(
                                actor = "QAZ_COMPANION_UI",
                                action = QazToolActionKind.APPLY_PATCH,
                                workspaceRoot = workspaceRoot,
                                relativeTargetPath = targetRelPath.trim(),
                                proposedContent = proposedBody,
                            ),
                        )
                        if (decision.status == QazToolExecutionStatus.PENDING_APPROVAL) {
                            stagedDecision = decision
                        } else {
                            stagedDecision = null
                        }
                        lastResult = decision
                        auditRevision += 1
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("qaz_tool_broker_stage_btn"),
                ) {
                    Text("Stage Dry-Run Patch", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        workspaceRoot.mkdirs()
                        lastResult = QazUnifiedToolBroker.submit(
                            QazToolRequest(
                                actor = "QAZ_COMPANION_UI",
                                action = QazToolActionKind.RUN_DEFENSIVE_SCAN,
                                workspaceRoot = workspaceRoot,
                                relativeTargetPath = "",
                            ),
                        )
                        auditRevision += 1
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("qaz_tool_broker_scan_btn"),
                ) {
                    Text("Read-Only Scan", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
            }

            stagedDecision?.let { pending ->
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_tool_broker_pending_box"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "PENDING EXPLICIT APPROVAL · ${pending.requestId} · token=${pending.approvalToken?.take(10) ?: "none"}…",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        pending.dryRunDiffPreview?.let { diff ->
                            Text(
                                text = diff.take(480),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = QazCyan,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    val tok = pending.approvalToken.orEmpty()
                                    lastResult = QazUnifiedToolBroker.approveAndExecute(pending.requestId, tok)
                                    stagedDecision = null
                                    auditRevision += 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("qaz_tool_broker_approve_btn"),
                            ) {
                                Text("Approve & Write", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    QazUnifiedToolBroker.cancelPending(pending.requestId)
                                    stagedDecision = null
                                    lastResult = null
                                    auditRevision += 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("qaz_tool_broker_cancel_btn"),
                            ) {
                                Text("Reject", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                            }
                        }
                    }
                }
            }

            lastResult?.let { res ->
                val tint = when (res.status) {
                    QazToolExecutionStatus.EXECUTED -> QazEmerald
                    QazToolExecutionStatus.PENDING_APPROVAL -> QazAmber
                    else -> QazCoral
                }
                Text(
                    text = "[${res.status.name}] ${res.summary}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = tint,
                    modifier = Modifier.testTag("qaz_tool_broker_last_decision"),
                )
            }

            if (auditTail.isNotEmpty()) {
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Recent Secret-Redacted Audit Events (${auditTail.size}):",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        auditTail.forEach { ev ->
                            Text(
                                text = "• [${ev.status.name}] ${ev.action.name}: ${ev.redactedSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
