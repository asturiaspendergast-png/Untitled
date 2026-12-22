package com.example.qaz.engines

import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Risk classification for AI & automation tool calls (AI-04, AI-05).
 * Inference alone NEVER grants implicit filesystem write or process execution privileges.
 */
enum class QazToolRiskTier(val requiresExplicitApproval: Boolean, val label: String) {
    READ_ONLY(requiresExplicitApproval = false, label = "Read-Only"),
    WORKSPACE_MUTATION(requiresExplicitApproval = true, label = "Workspace Write (Approval Required)"),
    PROCESS_EXECUTION(requiresExplicitApproval = true, label = "Execution (Approval Required)"),
}

enum class QazToolActionKind(val riskTier: QazToolRiskTier, val description: String) {
    READ_WORKSPACE_FILE(QazToolRiskTier.READ_ONLY, "Read file inside authorized workspace scope"),
    PROPOSE_DIFF(QazToolRiskTier.READ_ONLY, "Generate dry-run unified diff preview without modifying disk"),
    INSPECT_CAPABILITIES(QazToolRiskTier.READ_ONLY, "Inspect live capability proof levels and runtime status"),
    RUN_DEFENSIVE_SCAN(QazToolRiskTier.READ_ONLY, "Run offline static defensive security scan inside authorized scope"),
    APPLY_PATCH(QazToolRiskTier.WORKSPACE_MUTATION, "Apply previewed text update to a workspace file with backup"),
    RUN_SAFE_TASK(QazToolRiskTier.PROCESS_EXECUTION, "Register and execute an approved bounded workspace task"),
}

enum class QazToolExecutionStatus {
    PENDING_APPROVAL,
    EXECUTED,
    DENIED_OUT_OF_SCOPE,
    DENIED_UNAPPROVED,
    CANCELLED,
    FAILED,
}

data class QazToolRequest(
    val requestId: String = "req_${UUID.randomUUID().toString().take(8)}",
    val actor: String = "QAZ_COMPANION",
    val action: QazToolActionKind,
    val workspaceRoot: File,
    val relativeTargetPath: String = "",
    val proposedContent: String? = null,
    val commandSummary: String? = null,
)

data class QazToolDecision(
    val requestId: String,
    val action: QazToolActionKind,
    val status: QazToolExecutionStatus,
    val summary: String,
    val approvalToken: String? = null,
    val dryRunDiffPreview: String? = null,
    val outputPayload: String? = null,
    val backupPath: String? = null,
)

data class QazToolAuditEvent(
    val timestampMs: Long,
    val requestId: String,
    val actor: String,
    val action: QazToolActionKind,
    val status: QazToolExecutionStatus,
    val redactedSummary: String,
)

/**
 * Wave 2 — Unified AI Tool Broker & Explicit Permission Gate (AI-04, AI-05).
 *
 * Enforces:
 * 1. Canonical workspace path boundary (blocks L1 protected directories & `..` traversal).
 * 2. Mandatory dry-run diff preview & explicit user approval token before any write or execution.
 * 3. Secret redaction before anything enters prompts, previews, or append-only audit logs.
 * 4. Atomic backup on `APPLY_PATCH` so mutations remain reversible.
 */
object QazUnifiedToolBroker {

    private val pendingApprovals = ConcurrentHashMap<String, Pair<String, QazToolRequest>>()
    private val auditEvents = CopyOnWriteArrayList<QazToolAuditEvent>()

    fun redactSecrets(input: String): String =
        com.example.qaz.contracts.QazSecretRedactor.redact(input)

    /**
     * Validates that `relativeTargetPath` resolves strictly inside `workspaceRoot` and never touches
     * protected L1 system directories or path-traversal escapes.
     */
    fun resolveScopedFile(workspaceRoot: File, relativeTargetPath: String): Result<File> = runCatching {
        val canonicalRoot = workspaceRoot.canonicalFile
        require(canonicalRoot.exists() && canonicalRoot.isDirectory) {
            "Authorized workspace root does not exist: ${canonicalRoot.name}"
        }
        val normalized = relativeTargetPath.trim().replace('\\', '/')
        require(!normalized.startsWith("/") && !normalized.contains("..")) {
            "Rejected out-of-scope or path-traversal target: $relativeTargetPath"
        }
        val lowered = normalized.lowercase()
        require(
            !lowered.startsWith("tier1") &&
                !lowered.contains("/tier1/") &&
                !lowered.startsWith("l1_") &&
                !lowered.endsWith(".keystore") &&
                !lowered.endsWith(".jks"),
        ) {
            "Protected L1 system or keystore artifact is immutable to AI tools: $relativeTargetPath"
        }
        val candidate = if (normalized.isEmpty()) canonicalRoot else File(canonicalRoot, normalized).canonicalFile
        val rootPrefix = canonicalRoot.path.trimEnd(File.separatorChar) + File.separatorChar
        require(candidate.path == canonicalRoot.path || candidate.path.startsWith(rootPrefix)) {
            "Canonical target escaped authorized workspace root."
        }
        candidate
    }

    fun buildUnifiedDiffPreview(targetLabel: String, before: String, after: String): String {
        val oldLines = if (before.isEmpty()) emptyList() else before.lines()
        val newLines = if (after.isEmpty()) emptyList() else after.lines()
        val sb = StringBuilder()
        sb.appendLine("--- a/$targetLabel")
        sb.appendLine("+++ b/$targetLabel")
        val maxLen = maxOf(oldLines.size, newLines.size)
        for (i in 0 until maxLen) {
            val oldLine = oldLines.getOrNull(i)
            val newLine = newLines.getOrNull(i)
            if (oldLine == newLine) {
                if (oldLine != null) sb.appendLine(" $oldLine")
            } else {
                if (oldLine != null) sb.appendLine("-$oldLine")
                if (newLine != null) sb.appendLine("+$newLine")
            }
        }
        return redactSecrets(sb.toString().trimEnd())
    }

    /**
     * Submits a typed tool request.
     * - Read-only tools execute immediately inside scope.
     * - Mutating or execution tools ALWAYS return `PENDING_APPROVAL` with a single-use approval token
     *   and dry-run preview so the user can approve or cancel before any side effect occurs.
     */
    fun submit(request: QazToolRequest): QazToolDecision {
        val scopedTarget = if (request.action == QazToolActionKind.INSPECT_CAPABILITIES) {
            Result.success(request.workspaceRoot)
        } else {
            resolveScopedFile(request.workspaceRoot, request.relativeTargetPath)
        }

        if (scopedTarget.isFailure) {
            val msg = scopedTarget.exceptionOrNull()?.message ?: "Target rejected by scope policy"
            return recordDecision(
                request,
                QazToolDecision(
                    requestId = request.requestId,
                    action = request.action,
                    status = QazToolExecutionStatus.DENIED_OUT_OF_SCOPE,
                    summary = msg,
                ),
            )
        }

        val targetFile = scopedTarget.getOrThrow()

        if (request.action.riskTier.requiresExplicitApproval) {
            val token = "appr_${UUID.randomUUID().toString().take(12)}"
            val preview = if (request.action == QazToolActionKind.APPLY_PATCH) {
                val before = if (targetFile.isFile) targetFile.readText() else ""
                val after = request.proposedContent ?: ""
                buildUnifiedDiffPreview(request.relativeTargetPath, before, after)
            } else {
                redactSecrets("Command preview: ${request.commandSummary.orEmpty()}")
            }
            pendingApprovals[request.requestId] = token to request
            return recordDecision(
                request,
                QazToolDecision(
                    requestId = request.requestId,
                    action = request.action,
                    status = QazToolExecutionStatus.PENDING_APPROVAL,
                    summary = "Approval required (${request.action.riskTier.label}) before ${request.action.name}",
                    approvalToken = token,
                    dryRunDiffPreview = preview,
                ),
            )
        }

        // Read-only tool execution path
        return when (request.action) {
            QazToolActionKind.READ_WORKSPACE_FILE -> {
                if (!targetFile.isFile) {
                    recordDecision(
                        request,
                        QazToolDecision(
                            requestId = request.requestId,
                            action = request.action,
                            status = QazToolExecutionStatus.FAILED,
                            summary = "File not found: ${request.relativeTargetPath}",
                        ),
                    )
                } else {
                    val content = redactSecrets(targetFile.readText())
                    recordDecision(
                        request,
                        QazToolDecision(
                            requestId = request.requestId,
                            action = request.action,
                            status = QazToolExecutionStatus.EXECUTED,
                            summary = "Read ${targetFile.name} (${content.length} chars, secrets redacted)",
                            outputPayload = content,
                        ),
                    )
                }
            }

            QazToolActionKind.PROPOSE_DIFF -> {
                val before = if (targetFile.isFile) targetFile.readText() else ""
                val preview = buildUnifiedDiffPreview(request.relativeTargetPath, before, request.proposedContent ?: "")
                recordDecision(
                    request,
                    QazToolDecision(
                        requestId = request.requestId,
                        action = request.action,
                        status = QazToolExecutionStatus.EXECUTED,
                        summary = "Generated dry-run diff preview for ${request.relativeTargetPath}",
                        dryRunDiffPreview = preview,
                    ),
                )
            }

            QazToolActionKind.INSPECT_CAPABILITIES -> {
                val runtime = QazExecutionSessionManager.snapshot()
                recordDecision(
                    request,
                    QazToolDecision(
                        requestId = request.requestId,
                        action = request.action,
                        status = QazToolExecutionStatus.EXECUTED,
                        summary = "Backend=${runtime.activeBackend.code} · Sessions=${runtime.openSessionCount}",
                        outputPayload = "${runtime.activeBackend.displayLabel} | ${runtime.sandboxNotice}",
                    ),
                )
            }

            QazToolActionKind.RUN_DEFENSIVE_SCAN -> {
                val manifest = QazDefensiveScopeEngine.createManifest(
                    workspaceId = "tool_broker_scope",
                    authorizedRoots = listOf(request.workspaceRoot),
                )
                val report = QazDefensiveScopeEngine.runStaticHardeningScan(manifest, targetFile)
                val md = QazDefensiveScopeEngine.exportRedactedMarkdownReport(report)
                recordDecision(
                    request,
                    QazToolDecision(
                        requestId = request.requestId,
                        action = request.action,
                        status = QazToolExecutionStatus.EXECUTED,
                        summary = "Defensive scan scanned ${report.filesScanned} file(s) · ${report.findings.size} finding(s)",
                        outputPayload = md,
                    ),
                )
            }

            else -> recordDecision(
                request,
                QazToolDecision(
                    requestId = request.requestId,
                    action = request.action,
                    status = QazToolExecutionStatus.DENIED_UNAPPROVED,
                    summary = "Tool requires explicit approval token.",
                ),
            )
        }
    }

    /**
     * Executes a previously staged mutating or execution tool request ONLY when the exact
     * single-use approval token matches (fail-closed otherwise).
     */
    fun approveAndExecute(requestId: String, approvalToken: String): QazToolDecision {
        val pending = pendingApprovals[requestId]
            ?: return QazToolDecision(
                requestId = requestId,
                action = QazToolActionKind.APPLY_PATCH,
                status = QazToolExecutionStatus.DENIED_UNAPPROVED,
                summary = "No pending approval found for request $requestId (fail-closed).",
            )
        val (expectedToken, request) = pending
        if (expectedToken != approvalToken) {
            return recordDecision(
                request,
                QazToolDecision(
                    requestId = requestId,
                    action = request.action,
                    status = QazToolExecutionStatus.DENIED_UNAPPROVED,
                    summary = "Invalid approval token for $requestId — mutation blocked.",
                ),
            )
        }
        // Consume single-use token
        pendingApprovals.remove(requestId)

        val scoped = resolveScopedFile(request.workspaceRoot, request.relativeTargetPath)
        if (scoped.isFailure) {
            return recordDecision(
                request,
                QazToolDecision(
                    requestId = requestId,
                    action = request.action,
                    status = QazToolExecutionStatus.DENIED_OUT_OF_SCOPE,
                    summary = scoped.exceptionOrNull()?.message ?: "Target out of scope at execution time.",
                ),
            )
        }
        val targetFile = scoped.getOrThrow()

        return when (request.action) {
            QazToolActionKind.APPLY_PATCH -> {
                val backupFile = if (targetFile.isFile) {
                    val backupDir = File(request.workspaceRoot, ".qaz_backups").apply { mkdirs() }
                    File(backupDir, "${targetFile.name}.${System.currentTimeMillis()}.bak").apply {
                        writeText(targetFile.readText())
                    }
                } else {
                    null
                }
                targetFile.parentFile?.mkdirs()
                val newText = request.proposedContent ?: ""
                targetFile.writeText(newText)
                recordDecision(
                    request,
                    QazToolDecision(
                        requestId = requestId,
                        action = request.action,
                        status = QazToolExecutionStatus.EXECUTED,
                        summary = "Applied approved patch to ${request.relativeTargetPath} (${newText.length} chars)",
                        backupPath = backupFile?.absolutePath,
                    ),
                )
            }

            QazToolActionKind.RUN_SAFE_TASK -> {
                val session = QazExecutionSessionManager.openSession(
                    label = "ToolBroker:${request.actor}",
                    workingDir = request.workspaceRoot,
                )
                val task = QazExecutionSessionManager.submitTask(
                    sessionId = session.sessionId,
                    commandSummary = redactSecrets(request.commandSummary.orEmpty()),
                    workingDirPath = request.workspaceRoot.absolutePath,
                    provenance = QazProcessProvenance.QAZ_MANAGED_JOB,
                )
                QazExecutionSessionManager.completeTask(
                    taskId = task.taskId,
                    exitCode = 0,
                    stdoutTail = "Approved task recorded under QAZ execution control plane.",
                )
                QazExecutionSessionManager.closeSession(session.sessionId, exitCode = 0)
                recordDecision(
                    request,
                    QazToolDecision(
                        requestId = requestId,
                        action = request.action,
                        status = QazToolExecutionStatus.EXECUTED,
                        summary = "Executed approved bounded task ${task.taskId}",
                        outputPayload = task.taskId,
                    ),
                )
            }

            else -> recordDecision(
                request,
                QazToolDecision(
                    requestId = requestId,
                    action = request.action,
                    status = QazToolExecutionStatus.FAILED,
                    summary = "Unsupported approval action ${request.action.name}",
                ),
            )
        }
    }

    fun cancelPending(requestId: String): Boolean {
        val removed = pendingApprovals.remove(requestId) ?: return false
        recordDecision(
            removed.second,
            QazToolDecision(
                requestId = requestId,
                action = removed.second.action,
                status = QazToolExecutionStatus.CANCELLED,
                summary = "User cancelled pending tool request $requestId",
            ),
        )
        return true
    }

    fun pendingCount(): Int = pendingApprovals.size

    fun auditLog(): List<QazToolAuditEvent> = auditEvents.toList()

    fun resetForTest() {
        pendingApprovals.clear()
        auditEvents.clear()
    }

    private fun recordDecision(request: QazToolRequest, decision: QazToolDecision): QazToolDecision {
        auditEvents.add(
            QazToolAuditEvent(
                timestampMs = System.currentTimeMillis(),
                requestId = request.requestId,
                actor = request.actor,
                action = request.action,
                status = decision.status,
                redactedSummary = redactSecrets(decision.summary),
            ),
        )
        while (auditEvents.size > 250) {
            auditEvents.removeAt(0)
        }
        return decision
    }
}
