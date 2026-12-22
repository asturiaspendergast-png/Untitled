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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.qaz.companion.QazWorkspaceContextBundle
import com.example.qaz.companion.QazWorkspaceContextRetrievalEngine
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
 * Wave 11 (AI-05) — Workspace Context Governance, Provenance Citations, Secret-Exclusion Audit,
 * and User-Controlled Memory Manager surfaced inside QAZ Companion.
 */
@Composable
fun QazWorkspaceContextAndMemoryCard(
    workspaceRoot: File,
    workspaceKey: String,
    modifier: Modifier = Modifier,
) {
    var queryDraft by remember { mutableStateOf("") }
    var memoryDraft by remember { mutableStateOf("") }
    var memoryRevision by remember { mutableIntStateOf(0) }
    var lastBundle by remember { mutableStateOf<QazWorkspaceContextBundle?>(null) }

    val memories = remember(workspaceKey, memoryRevision) {
        QazWorkspaceContextRetrievalEngine.listUserMemory(workspaceKey)
    }

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_ai_context_memory_card"),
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
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = QazEmerald,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Context Citations & User Memory (AI-05)",
                        style = MaterialTheme.typography.titleSmall,
                        color = QazEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Root: ${workspaceRoot.name} · Auto-excludes .env, *.key, *.pem, *secret*, .qazignore",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Retrieval Probe Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = queryDraft,
                    onValueChange = { queryDraft = it },
                    placeholder = { Text("Query workspace files for citations...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qaz_ai_ctx_query_input"),
                )
                Button(
                    onClick = {
                        lastBundle = QazWorkspaceContextRetrievalEngine.retrieveContext(
                            workspaceRoot = workspaceRoot,
                            query = queryDraft.ifBlank { "qaz" },
                            maxContextChars = 2400,
                            workspaceMemoryKey = workspaceKey,
                        )
                    },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("qaz_ai_ctx_retrieve_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Retrieve Workspace Citations",
                    )
                }
            }

            lastBundle?.let { bundle ->
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_ai_ctx_bundle_summary"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Citations: ${bundle.citations.size} · Excluded: ${bundle.excludedFiles.size} · Redactions: ${bundle.redactionsApplied} · Budget: ${bundle.totalCharsUsed}/${bundle.maxContextChars} chars",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazCyan,
                        )
                        if (bundle.citations.isEmpty()) {
                            Text(
                                text = "No matching text files in this tier workspace.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            bundle.citations.take(4).forEachIndexed { idx, citation ->
                                Text(
                                    text = "${idx + 1}. ${citation.relativePath}:${citation.startLine}-${citation.endLine} [sha256:${citation.fileSha256.take(10)}]",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = QazEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (bundle.excludedFiles.isNotEmpty()) {
                            Text(
                                text = "Blocked: " + bundle.excludedFiles.take(3).joinToString(", ") { "${it.relativePath} (${it.reason})" },
                                style = MaterialTheme.typography.labelSmall,
                                color = QazAmber,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // User-Controlled Memory Section
            Text(
                text = "User-Controlled Workspace Memory (${memories.size}) — Secret-Redacted:",
                style = MaterialTheme.typography.labelMedium,
                color = QazViolet,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = memoryDraft,
                    onValueChange = { memoryDraft = it },
                    placeholder = { Text("Save a preference note for this workspace...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qaz_ai_memory_input"),
                )
                Button(
                    onClick = {
                        val trimmed = memoryDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            QazWorkspaceContextRetrievalEngine.putUserMemory(
                                workspaceKey = workspaceKey,
                                id = "mem_${System.currentTimeMillis() % 100_000}",
                                rawNote = trimmed,
                            )
                            memoryDraft = ""
                            memoryRevision += 1
                        }
                    },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("qaz_ai_memory_save_btn"),
                ) {
                    Text("Save")
                }
            }

            if (memories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    memories.forEach { entry ->
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        QazWorkspaceContextRetrievalEngine.removeUserMemory(entry.id)
                                        memoryRevision += 1
                                    },
                                    modifier = Modifier.testTag("qaz_ai_memory_delete_${entry.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete saved memory note",
                                        tint = QazCoral,
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            QazWorkspaceContextRetrievalEngine.clearUserMemory(workspaceKey)
                            memoryRevision += 1
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_ai_memory_clear_all_btn"),
                    ) {
                        Text("Clear All Workspace Memory", color = QazCoral)
                    }
                }
            }
        }
    }
}
