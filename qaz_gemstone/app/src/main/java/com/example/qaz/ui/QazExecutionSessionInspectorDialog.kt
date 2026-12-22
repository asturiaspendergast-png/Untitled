package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazExecutionSessionManager
import com.example.qaz.engines.QazManagedTaskStatus
import com.example.qaz.engines.QazProcessProvenance
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet

/**
 * Wave 13 (TR-01..TR-04) — Execution Session Lifecycle & Honest Terminal Backend Inspector Dialog.
 *
 * Clearly distinguishes native `libqazpty.so` PTY capability from `/system/bin/sh` pipe fallback,
 * separates measured OS PIDs from QAZ-managed virtual jobs, and allows deterministic task cancellation.
 */
@Composable
fun QazExecutionSessionInspectorDialog(
    onDismiss: () -> Unit,
) {
    var revision by remember { mutableIntStateOf(0) }
    val snapshot = remember(revision) { QazExecutionSessionManager.snapshot() }
    val sessions = remember(revision) { QazExecutionSessionManager.listSessions().take(8) }
    val tasks = remember(revision) { QazExecutionSessionManager.listTasks().take(12) }
    val backend = snapshot.activeBackend

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurface,
        modifier = Modifier.testTag("terminal_exec_session_inspector_dialog"),
        title = {
            Text(
                text = "Execution Sessions & Terminal Backend",
                color = QazCyan,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (backend.supportsInteractiveTty) QazEmerald.copy(alpha = 0.6f) else QazAmber.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = backend.displayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (backend.supportsInteractiveTty) QazEmerald else QazAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "TTY=${backend.supportsInteractiveTty} · SIGWINCH=${backend.supportsSigwinchResize} · JobControl=${backend.supportsJobControl}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazCyan,
                        )
                        Text(
                            text = snapshot.sandboxNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = "Open Sessions: ${snapshot.openSessionCount} · Running Tasks: ${snapshot.runningTaskCount}/${snapshot.totalTaskCount} · OS PIDs: ${snapshot.measuredOsProcessCount} · QAZ Jobs: ${snapshot.qazManagedJobCount}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = QazEmerald,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            QazExecutionSessionManager.cancelAllActiveTasks("Cancelled from Session Inspector")
                            revision += 1
                        },
                        enabled = snapshot.runningTaskCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("terminal_exec_cancel_all_btn"),
                    ) {
                        Text("Cancel Active", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                    }
                    OutlinedButton(
                        onClick = {
                            QazExecutionSessionManager.cleanupClosed()
                            revision += 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("terminal_exec_cleanup_btn"),
                    ) {
                        Text("Cleanup Closed", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                    }
                }

                Text(
                    text = "Recent Sessions (${sessions.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazViolet,
                    fontWeight = FontWeight.SemiBold,
                )
                if (sessions.isEmpty()) {
                    Text(
                        text = "No tracked execution sessions yet. Run an IDE check or terminal task to populate live provenance.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    sessions.forEach { sess ->
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${sess.label} (${sess.sessionId}) · ${if (sess.active) "ACTIVE" else "CLOSED"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sess.active) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${sess.backend.code} · ${sess.environment.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = QazCyan,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Tracked Tasks & Process Provenance (${tasks.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazCyan,
                    fontWeight = FontWeight.SemiBold,
                )
                if (tasks.isEmpty()) {
                    Text(
                        text = "No managed tasks recorded.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    tasks.forEach { task ->
                        val pidLabel = when (task.provenance) {
                            QazProcessProvenance.MEASURED_OS_PROCESS -> "OS PID=${task.osPid ?: "unreported"}"
                            QazProcessProvenance.QAZ_MANAGED_JOB -> "QAZ_MANAGED_JOB (no OS PID)"
                        }
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${task.commandSummary} [${task.status.name}]",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (task.status) {
                                            QazManagedTaskStatus.COMPLETED -> QazEmerald
                                            QazManagedTaskStatus.RUNNING -> QazCyan
                                            QazManagedTaskStatus.FAILED, QazManagedTaskStatus.CANCELLED -> QazCoral
                                            QazManagedTaskStatus.QUEUED -> QazAmber
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "$pidLabel · exit=${task.exitCode?.toString() ?: "running"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (task.status == QazManagedTaskStatus.RUNNING || task.status == QazManagedTaskStatus.QUEUED) {
                                    OutlinedButton(
                                        onClick = {
                                            QazExecutionSessionManager.cancelTask(task.taskId)
                                            revision += 1
                                        },
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .testTag("terminal_exec_cancel_${task.taskId}"),
                                    ) {
                                        Text("Stop", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("terminal_exec_inspector_close_btn"),
            ) {
                Text("Close")
            }
        },
    )
}
