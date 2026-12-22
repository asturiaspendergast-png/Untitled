package com.example.qaz.engines

import com.example.qaz.contracts.QazTerminalBackendMode
import org.qaz.gemstone.terminal.NativePty
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Honest runtime classification for the active QAZ terminal execution backend (TR-02).
 * A pipe-based `/system/bin/sh` stream bridge is NEVER labeled as a full interactive PTY.
 */
enum class QazTerminalBackendKind(
    val code: String,
    val displayLabel: String,
    val supportsInteractiveTty: Boolean,
    val supportsSigwinchResize: Boolean,
    val supportsJobControl: Boolean,
    val contractMode: QazTerminalBackendMode,
) {
    NATIVE_PTY_SO(
        code = "NATIVE_PTY_SO",
        displayLabel = "Native C++20 PTY (libqazpty.so · App UID)",
        supportsInteractiveTty = true,
        supportsSigwinchResize = true,
        supportsJobControl = true,
        contractMode = QazTerminalBackendMode.NATIVE_PTY,
    ),
    PIPE_SHELL_FALLBACK(
        code = "PIPE_SHELL_FALLBACK",
        displayLabel = "Pipe Shell Fallback (/system/bin/sh · Not Full PTY · App UID)",
        supportsInteractiveTty = false,
        supportsSigwinchResize = false,
        supportsJobControl = false,
        contractMode = QazTerminalBackendMode.PIPE_SHELL_FALLBACK,
    ),
    VIRTUAL_BUILTIN_SHELL(
        code = "VIRTUAL_BUILTIN_SHELL",
        displayLabel = "QAZ Built-in Kotlin Command Interpreter (No OS Subprocess)",
        supportsInteractiveTty = false,
        supportsSigwinchResize = false,
        supportsJobControl = false,
        contractMode = QazTerminalBackendMode.PIPE_SHELL_FALLBACK,
    ),
}

/**
 * Separates measured OS process telemetry from QAZ-managed in-app task records (TR-04).
 * Never present synthetic guessed PIDs as real operating-system processes.
 */
enum class QazProcessProvenance {
    MEASURED_OS_PROCESS,
    QAZ_MANAGED_JOB,
}

enum class QazExecutionEnvironment(val label: String) {
    ANDROID_APP_SANDBOX("Android App Sandbox (UID)"),
    ROOTLESS_USERLAND_STAGED("Rootless Userland (Staged)"),
    PAIRED_REMOTE_HOST("Paired Remote Host"),
}

enum class QazManagedTaskStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    CANCELLED,
    FAILED,
}

data class QazManagedSession(
    val sessionId: String,
    val label: String,
    val workingDirPath: String,
    val backend: QazTerminalBackendKind,
    val environment: QazExecutionEnvironment,
    val createdAtMs: Long,
    val active: Boolean = true,
    val closedAtMs: Long? = null,
    val lastExitCode: Int? = null,
)

data class QazManagedTask(
    val taskId: String,
    val sessionId: String,
    val commandSummary: String,
    val workingDirPath: String,
    val provenance: QazProcessProvenance,
    val osPid: Long? = null,
    val status: QazManagedTaskStatus = QazManagedTaskStatus.RUNNING,
    val startedAtMs: Long,
    val finishedAtMs: Long? = null,
    val exitCode: Int? = null,
    val stdoutTail: String = "",
    val stderrTail: String = "",
)

data class QazExecutionRuntimeSnapshot(
    val activeBackend: QazTerminalBackendKind,
    val openSessionCount: Int,
    val runningTaskCount: Int,
    val totalTaskCount: Int,
    val measuredOsProcessCount: Int,
    val qazManagedJobCount: Int,
    val sandboxNotice: String,
)

/**
 * Wave 2 — Centralized Terminal & Execution Session Lifecycle Manager (TR-02, TR-03, TR-04).
 *
 * Owns terminal session registry, bounded task tracking, cancellation, process cleanup callbacks,
 * and honest backend capability reporting under the Android app UID sandbox.
 */
object QazExecutionSessionManager {

    private val sessions = ConcurrentHashMap<String, QazManagedSession>()
    private val tasks = ConcurrentHashMap<String, QazManagedTask>()
    private val cancelHooks = ConcurrentHashMap<String, () -> Unit>()
    private val lifecycleAudit = CopyOnWriteArrayList<String>()

    fun inspectActiveTerminalBackend(nativePtyLoaded: Boolean = NativePty.isNativeLoaded): QazTerminalBackendKind {
        return if (nativePtyLoaded) {
            QazTerminalBackendKind.NATIVE_PTY_SO
        } else {
            QazTerminalBackendKind.PIPE_SHELL_FALLBACK
        }
    }

    fun openSession(
        label: String,
        workingDir: File,
        backend: QazTerminalBackendKind = inspectActiveTerminalBackend(),
        environment: QazExecutionEnvironment = QazExecutionEnvironment.ANDROID_APP_SANDBOX,
    ): QazManagedSession {
        val session = QazManagedSession(
            sessionId = "sess_${UUID.randomUUID().toString().take(8)}",
            label = label.trim().ifBlank { "QAZ Session" },
            workingDirPath = workingDir.absolutePath,
            backend = backend,
            environment = environment,
            createdAtMs = System.currentTimeMillis(),
            active = true,
        )
        sessions[session.sessionId] = session
        recordAudit("OPEN_SESSION ${session.sessionId} backend=${backend.code} env=${environment.name}")
        return session
    }

    fun closeSession(sessionId: String, exitCode: Int? = 0): QazManagedSession? {
        // Cancel any running tasks bound to this session so long-running commands do not leak.
        tasks.values
            .filter { it.sessionId == sessionId && it.status == QazManagedTaskStatus.RUNNING }
            .forEach { cancelTask(it.taskId, reason = "Parent session $sessionId closed") }

        val updated = sessions.computeIfPresent(sessionId) { _, existing ->
            existing.copy(
                active = false,
                closedAtMs = System.currentTimeMillis(),
                lastExitCode = exitCode,
            )
        }
        if (updated != null) {
            recordAudit("CLOSE_SESSION $sessionId exit=${exitCode ?: "n/a"}")
        }
        return updated
    }

    fun submitTask(
        sessionId: String,
        commandSummary: String,
        workingDirPath: String,
        provenance: QazProcessProvenance = QazProcessProvenance.QAZ_MANAGED_JOB,
        measuredOsPid: Long? = null,
        onCancel: (() -> Unit)? = null,
    ): QazManagedTask {
        // TR-04 invariant: never attach a PID to a QAZ-managed virtual job, and never accept <= 0 PIDs.
        val validatedPid = when (provenance) {
            QazProcessProvenance.MEASURED_OS_PROCESS -> measuredOsPid?.takeIf { it > 0L }
            QazProcessProvenance.QAZ_MANAGED_JOB -> null
        }
        val task = QazManagedTask(
            taskId = "task_${UUID.randomUUID().toString().take(8)}",
            sessionId = sessionId,
            commandSummary = commandSummary.take(180),
            workingDirPath = workingDirPath,
            provenance = provenance,
            osPid = validatedPid,
            status = QazManagedTaskStatus.RUNNING,
            startedAtMs = System.currentTimeMillis(),
        )
        tasks[task.taskId] = task
        if (onCancel != null) {
            cancelHooks[task.taskId] = onCancel
        }
        recordAudit("START_TASK ${task.taskId} provenance=${provenance.name} pid=${validatedPid ?: "none"}")
        return task
    }

    fun completeTask(
        taskId: String,
        exitCode: Int,
        stdoutTail: String = "",
        stderrTail: String = "",
    ): QazManagedTask? {
        cancelHooks.remove(taskId)
        val status = if (exitCode == 0) QazManagedTaskStatus.COMPLETED else QazManagedTaskStatus.FAILED
        val updated = tasks.computeIfPresent(taskId) { _, existing ->
            if (existing.status == QazManagedTaskStatus.CANCELLED) {
                existing
            } else {
                existing.copy(
                    status = status,
                    finishedAtMs = System.currentTimeMillis(),
                    exitCode = exitCode,
                    stdoutTail = stdoutTail.takeLast(1200),
                    stderrTail = stderrTail.takeLast(1200),
                )
            }
        }
        if (updated != null) {
            recordAudit("FINISH_TASK $taskId status=${updated.status.name} exit=$exitCode")
        }
        return updated
    }

    fun cancelTask(taskId: String, reason: String = "Cancelled by user"): QazManagedTask? {
        val hook = cancelHooks.remove(taskId)
        runCatching { hook?.invoke() }
        val updated = tasks.computeIfPresent(taskId) { _, existing ->
            if (existing.status == QazManagedTaskStatus.RUNNING || existing.status == QazManagedTaskStatus.QUEUED) {
                existing.copy(
                    status = QazManagedTaskStatus.CANCELLED,
                    finishedAtMs = System.currentTimeMillis(),
                    stderrTail = if (existing.stderrTail.isBlank()) reason else "${existing.stderrTail}\n$reason",
                )
            } else {
                existing
            }
        }
        if (updated != null) {
            recordAudit("CANCEL_TASK $taskId reason=$reason")
        }
        return updated
    }

    fun cancelAllActiveTasks(reason: String = "Session shutdown"): Int {
        var count = 0
        tasks.values
            .filter { it.status == QazManagedTaskStatus.RUNNING || it.status == QazManagedTaskStatus.QUEUED }
            .forEach {
                cancelTask(it.taskId, reason)
                count++
            }
        return count
    }

    fun listSessions(activeOnly: Boolean = false): List<QazManagedSession> =
        sessions.values
            .filter { !activeOnly || it.active }
            .sortedByDescending { it.createdAtMs }

    fun listTasks(activeOnly: Boolean = false): List<QazManagedTask> =
        tasks.values
            .filter { !activeOnly || it.status == QazManagedTaskStatus.RUNNING || it.status == QazManagedTaskStatus.QUEUED }
            .sortedByDescending { it.startedAtMs }

    fun cleanupClosed(): Int {
        val closedSessionIds = sessions.values.filter { !it.active }.map { it.sessionId }
        closedSessionIds.forEach { sessions.remove(it) }
        val finishedTaskIds = tasks.values
            .filter { it.status != QazManagedTaskStatus.RUNNING && it.status != QazManagedTaskStatus.QUEUED }
            .map { it.taskId }
        finishedTaskIds.forEach {
            tasks.remove(it)
            cancelHooks.remove(it)
        }
        return closedSessionIds.size + finishedTaskIds.size
    }

    fun snapshot(nativePtyLoaded: Boolean = NativePty.isNativeLoaded): QazExecutionRuntimeSnapshot {
        val allTasks = tasks.values.toList()
        val backend = inspectActiveTerminalBackend(nativePtyLoaded)
        return QazExecutionRuntimeSnapshot(
            activeBackend = backend,
            openSessionCount = sessions.values.count { it.active },
            runningTaskCount = allTasks.count { it.status == QazManagedTaskStatus.RUNNING },
            totalTaskCount = allTasks.size,
            measuredOsProcessCount = allTasks.count { it.provenance == QazProcessProvenance.MEASURED_OS_PROCESS && it.osPid != null },
            qazManagedJobCount = allTasks.count { it.provenance == QazProcessProvenance.QAZ_MANAGED_JOB },
            sandboxNotice = "Runs under Android App UID sandbox; L1-L4 are logical workspace policies, not kernel containers.",
        )
    }

    fun auditTrail(): List<String> = lifecycleAudit.toList()

    fun resetForTest() {
        cancelAllActiveTasks("Test reset")
        sessions.clear()
        tasks.clear()
        cancelHooks.clear()
        lifecycleAudit.clear()
    }

    private fun recordAudit(entry: String) {
        lifecycleAudit.add("[${System.currentTimeMillis()}] $entry")
        while (lifecycleAudit.size > 200) {
            lifecycleAudit.removeAt(0)
        }
    }
}
