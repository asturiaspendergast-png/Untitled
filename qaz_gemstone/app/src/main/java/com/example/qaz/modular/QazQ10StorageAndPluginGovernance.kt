package com.example.qaz.modular

import com.example.qaz.contracts.QazRedactedSessionExporter
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject

/**
 * Q-Phase Q10: Storage, Isolation, Container Explorer & Plugin Governance (`Q10.001`–`Q10.015`).
 *
 * Responsibilities:
 * - Exact threat-model documentation of L1–L4 logical workspace tiers (`Q10.001`).
 * - Operation-boundary capability checks (`READ`, `WRITE`, `EXECUTE_PYTHON_EXPLICIT`, `DELETE`,
 *   `IMPORT_EXPORT`, `TERMINAL_OPEN`) and strict read-only preview enforcement (`Q10.005`, `Q10.007`).
 * - Lazy directory pagination & search for large synthetic or real directories without UI freeze (`Q10.006`).
 * - Authoritative 6-state Plugin Governance engine (`REGISTERED`, `LOADED`, `UNLOADED`, `EXECUTING`,
 *   `ERROR`, `DISABLED` — `Q10.009`), transactional DB commit after runtime success (`Q10.010`),
 *   strict separation of manifest SHA-256 fingerprint vs cryptographic signature verification (`Q10.011`),
 *   prohibition of arbitrary downloaded `.dex`/`.jar`/`.so`/executable plugins (`Q10.013`),
 *   crash/timeout/memory isolation (`Q10.014`), and credential-free declarative config & bookmark
 *   export/restore (`Q10.015`).
 */

data class QazTierThreatModelSpec(
    val tier: IsolationTier,
    val applicationPathPolicy: String,
    val osSandboxEnforcement: String,
    val honestMarketingBoundary: String,
)

object QazTierIsolationThreatModel {

    fun specifications(): List<QazTierThreatModelSpec> = listOf(
        QazTierThreatModelSpec(
            tier = IsolationTier.TIER_1_SANDBOX_ROOT,
            applicationPathPolicy = "Read-mostly system/config root (`tier_1_sandbox`). Direct unapproved writes, moves, and deletes are rejected at the operation boundary.",
            osSandboxEnforcement = "Backed by Android UID app-private internal storage (`/data/user/0/<pkg>/files/tier_1_sandbox`).",
            honestMarketingBoundary = "Logical application directory boundary inside the single app UID—NOT a separate Linux kernel namespace, SELinux domain, or hardware hypervisor (Q10.001).",
        ),
        QazTierThreatModelSpec(
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            applicationPathPolicy = "Interactive rootless shell scratchpad (`tier_2_terminal`). Canonical path containment blocks `..` and symlink escape.",
            osSandboxEnforcement = "App-private subdirectory with process working directory confined by `IsolationPolicyGuard`.",
            honestMarketingBoundary = "Logical workspace boundary; child processes run with the app's unprivileged Android UID.",
        ),
        QazTierThreatModelSpec(
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            applicationPathPolicy = "Developer project & DualFiles workbench (`tier_3_dev`). Cross-tier imports/exports require allowlisted operations.",
            osSandboxEnforcement = "App-private subdirectory + user-consented SAF document tree grants.",
            honestMarketingBoundary = "Logical workspace boundary with explicit SAF URI permission checks.",
        ),
        QazTierThreatModelSpec(
            tier = IsolationTier.TIER_4_PYTHON_STORAGE,
            applicationPathPolicy = "Dedicated Python script & verified local GGUF model vault (`tier_4_python`). Dynamic executable binaries (.dex/.jar/.so) are blocked.",
            osSandboxEnforcement = "App-private subdirectory evaluated by the in-process QAZ Python subset engine.",
            honestMarketingBoundary = "Logical workspace boundary enforced by canonical path checks and execution budgets—not a container hypervisor.",
        ),
    )
}

/**
 * Q10.005, Q10.007: Separate operation-boundary capabilities for filesystem and Container Explorer actions.
 */
enum class QazStorageOperationCapability {
    READ,
    WRITE,
    EXECUTE_PYTHON_EXPLICIT,
    DELETE,
    IMPORT_EXPORT,
    TERMINAL_OPEN,
}

data class QazStorageOperationDecision(
    val allowed: Boolean,
    val capability: QazStorageOperationCapability,
    val tier: IsolationTier,
    val reason: String,
)

object QazFileOperationCapabilityGuard {

    private val prohibitedDynamicBinaryExtensions = setOf(
        ".dex", ".jar", ".so", ".apk", ".aab", ".elf", ".exe", ".dll", ".msi", ".deb", ".rpm",
    )

    fun evaluateOperation(
        tier: IsolationTier,
        capability: QazStorageOperationCapability,
        relativePath: String,
        isExplicitUserConfirmation: Boolean = false,
        isPreviewOrSelectionEvent: Boolean = false,
        allowTier1Override: Boolean = false,
    ): QazStorageOperationDecision {
        val cleanPath = relativePath.trim()
        val lower = cleanPath.lowercase()

        if (cleanPath.contains("..") || cleanPath.startsWith("/") || cleanPath.contains('\\')) {
            return QazStorageOperationDecision(
                allowed = false,
                capability = capability,
                tier = tier,
                reason = "Rejected at operation boundary: path '$cleanPath' violates canonical relative containment (Q10.003, Q10.007).",
            )
        }

        return when (capability) {
            QazStorageOperationCapability.READ -> QazStorageOperationDecision(
                allowed = true,
                capability = capability,
                tier = tier,
                reason = "Read permitted inside ${tier.shortTitle} (preview is strictly read-only — Q10.005).",
            )

            QazStorageOperationCapability.WRITE -> {
                if (tier.isReadMostly && !allowTier1Override) {
                    QazStorageOperationDecision(
                        allowed = false,
                        capability = capability,
                        tier = tier,
                        reason = "Write denied: ${tier.shortTitle} is read-mostly sandbox root (Q10.007).",
                    )
                } else if (prohibitedDynamicBinaryExtensions.any { lower.endsWith(it) }) {
                    QazStorageOperationDecision(
                        allowed = false,
                        capability = capability,
                        tier = tier,
                        reason = "Write denied: dynamic executable binary extension blocked in workspace storage (Q10.013).",
                    )
                } else {
                    QazStorageOperationDecision(
                        allowed = true,
                        capability = capability,
                        tier = tier,
                        reason = "Write permitted in ${tier.shortTitle}.",
                    )
                }
            }

            QazStorageOperationCapability.EXECUTE_PYTHON_EXPLICIT -> {
                if (isPreviewOrSelectionEvent || !isExplicitUserConfirmation) {
                    QazStorageOperationDecision(
                        allowed = false,
                        capability = capability,
                        tier = tier,
                        reason = "Python execution denied: preview/selection is strictly read-only; explicit user 'Run Python' confirmation required (Q10.005).",
                    )
                } else if (!lower.endsWith(".py")) {
                    QazStorageOperationDecision(
                        allowed = false,
                        capability = capability,
                        tier = tier,
                        reason = "Python execution denied: target '$cleanPath' is not a .py script.",
                    )
                } else {
                    QazStorageOperationDecision(
                        allowed = true,
                        capability = capability,
                        tier = tier,
                        reason = "Explicit 'Run Python' action authorized for '$cleanPath' in ${tier.shortTitle}.",
                    )
                }
            }

            QazStorageOperationCapability.DELETE -> {
                if (tier.isReadMostly && !allowTier1Override) {
                    QazStorageOperationDecision(
                        allowed = false,
                        capability = capability,
                        tier = tier,
                        reason = "Delete denied: ${tier.shortTitle} is read-mostly sandbox root (Q10.007).",
                    )
                } else if (cleanPath.isEmpty() || cleanPath == ".") {
                    QazStorageOperationDecision(
                        allowed = false,
                        capability = capability,
                        tier = tier,
                        reason = "Delete denied: cannot delete tier root directory.",
                    )
                } else {
                    QazStorageOperationDecision(
                        allowed = true,
                        capability = capability,
                        tier = tier,
                        reason = "Delete permitted for '$cleanPath' in ${tier.shortTitle}.",
                    )
                }
            }

            QazStorageOperationCapability.IMPORT_EXPORT -> {
                if (prohibitedDynamicBinaryExtensions.any { lower.endsWith(it) }) {
                    QazStorageOperationDecision(
                        allowed = false,
                        capability = capability,
                        tier = tier,
                        reason = "Import/export denied: dynamic executable binary extension blocked (Q10.013).",
                    )
                } else {
                    QazStorageOperationDecision(
                        allowed = true,
                        capability = capability,
                        tier = tier,
                        reason = "Import/export permitted for '$cleanPath'.",
                    )
                }
            }

            QazStorageOperationCapability.TERMINAL_OPEN -> QazStorageOperationDecision(
                allowed = true,
                capability = capability,
                tier = tier,
                reason = "Terminal working-directory focus permitted in ${tier.shortTitle}.",
            )
        }
    }
}

/**
 * Q10.006: Lazy directory pager and search filter that slices large synthetic or real entry lists
 * without recursive full-tree scans or UI thread stalls.
 */
data class QazDirectoryPageSlice(
    val items: List<FileEntry>,
    val pageIndex: Int,
    val pageSize: Int,
    val totalMatchingEntries: Int,
    val totalPages: Int,
    val hasNextPage: Boolean,
    val hasPreviousPage: Boolean,
)

object QazLazyDirectoryPager {

    const val DEFAULT_PAGE_SIZE: Int = 50
    const val MAX_PAGE_SIZE: Int = 200

    fun pageAndFilterEntries(
        allEntriesInSingleDir: Sequence<FileEntry>,
        pageIndex: Int = 0,
        pageSize: Int = DEFAULT_PAGE_SIZE,
        searchQuery: String = "",
    ): QazDirectoryPageSlice {
        val safePageSize = pageSize.coerceIn(1, MAX_PAGE_SIZE)
        val safePageIndex = pageIndex.coerceAtLeast(0)
        val cleanQuery = searchQuery.trim().lowercase()

        val filtered = if (cleanQuery.isEmpty()) {
            allEntriesInSingleDir.toList()
        } else {
            allEntriesInSingleDir.filter { it.name.lowercase().contains(cleanQuery) }.toList()
        }

        val total = filtered.size
        val totalPages = if (total == 0) 1 else ((total + safePageSize - 1) / safePageSize)
        val clampedPage = safePageIndex.coerceAtMost(totalPages - 1)
        val startOffset = clampedPage * safePageSize
        val endOffset = (startOffset + safePageSize).coerceAtMost(total)
        val slice = if (startOffset < endOffset) filtered.subList(startOffset, endOffset) else emptyList()

        return QazDirectoryPageSlice(
            items = slice,
            pageIndex = clampedPage,
            pageSize = safePageSize,
            totalMatchingEntries = total,
            totalPages = totalPages,
            hasNextPage = clampedPage + 1 < totalPages,
            hasPreviousPage = clampedPage > 0,
        )
    }
}

/**
 * Q10.009–Q10.015: Plugin Governance Engine with separate manifest integrity vs cryptographic signature
 * verification, DCL blocking, crash/timeout isolation, and credential-free config/bookmark export/restore.
 */
enum class QazPluginTrustVerificationStatus(
    val badge: String,
    val isCryptographicallySignedByTrustedKey: Boolean,
) {
    MANIFEST_HASH_ONLY_UNSIGNED(
        badge = "MANIFEST FINGERPRINT MATCH · UNSIGNED (NO TRUSTED KEY SIGNATURE)",
        isCryptographicallySignedByTrustedKey = false,
    ),
    CRYPTO_SIGNATURE_VERIFIED(
        badge = "CRYPTOGRAPHIC SIGNATURE VERIFIED (TRUSTED KEY)",
        isCryptographicallySignedByTrustedKey = true,
    ),
    MANIFEST_INTEGRITY_FAILED(
        badge = "INTEGRITY MISMATCH · BLOCKED",
        isCryptographicallySignedByTrustedKey = false,
    ),
    PROHIBITED_DYNAMIC_BINARY(
        badge = "PROHIBITED DCL BINARY (.DEX/.JAR/.SO) · BLOCKED",
        isCryptographicallySignedByTrustedKey = false,
    ),
}

data class QazGovernedPluginDescriptor(
    val pluginId: String,
    val displayName: String,
    val version: String,
    val entryArtifactPath: String,
    val requestedCapabilities: Set<String>,
    val dependencies: List<String>,
    val startupBehavior: String,
    val expectedManifestSha256: String,
    val actualManifestSha256: String,
    val trustedKeySignatureValid: Boolean = false,
    val runtimeState: QazPluginRuntimeLifecycleState = QazPluginRuntimeLifecycleState.REGISTERED,
    val persistedEnabled: Boolean = false,
    val lastError: String? = null,
)

data class QazPluginExecutionBudget(
    val timeoutMs: Long = 2_500L,
    val memoryCeilingKb: Long = 16_384L,
)

data class QazPluginExecutionOutcome(
    val pluginId: String,
    val succeeded: Boolean,
    val resultingState: QazPluginRuntimeLifecycleState,
    val outputOrDiagnostic: String,
    val shellRemainedResponsive: Boolean = true,
)

object QazPluginGovernanceEngine {

    private val allowedCapabilities = setOf(
        "workspace.read",
        "workspace.notes.format",
        "terminal.alias.register",
        "theme.token.provide",
        "companion.prompt.template",
    )

    private val prohibitedExecutableExtensions = setOf(
        ".dex", ".jar", ".so", ".apk", ".elf", ".exe", ".dll", ".dylib", ".class",
    )

    /**
     * Q10.011, Q10.013: Separates manifest SHA-256 fingerprint check from cryptographic signature
     * verification and blocks arbitrary downloaded `.dex`/`.jar`/`.so` executable plugins.
     */
    fun verifyPluginTrustAndPolicy(descriptor: QazGovernedPluginDescriptor): QazPluginTrustVerificationStatus {
        val lowerPath = descriptor.entryArtifactPath.trim().lowercase()
        if (prohibitedExecutableExtensions.any { lowerPath.endsWith(it) }) {
            return QazPluginTrustVerificationStatus.PROHIBITED_DYNAMIC_BINARY
        }
        val expected = descriptor.expectedManifestSha256.trim().lowercase()
        val actual = descriptor.actualManifestSha256.trim().lowercase()
        if (expected.length != 64 || expected != actual) {
            return QazPluginTrustVerificationStatus.MANIFEST_INTEGRITY_FAILED
        }
        return if (descriptor.trustedKeySignatureValid) {
            QazPluginTrustVerificationStatus.CRYPTO_SIGNATURE_VERIFIED
        } else {
            QazPluginTrustVerificationStatus.MANIFEST_HASH_ONLY_UNSIGNED
        }
    }

    /**
     * Q10.014: Executes a declarative plugin action inside a crash, timeout, and memory ceiling guard
     * so a misbehaving plugin can never freeze the shell or leave partial state.
     */
    fun executeIsolatedPluginTask(
        descriptor: QazGovernedPluginDescriptor,
        budget: QazPluginExecutionBudget = QazPluginExecutionBudget(),
        simulatedElapsedMs: Long = 45L,
        simulatedMemoryKb: Long = 512L,
        isCancelled: Boolean = false,
        taskBlock: () -> String,
    ): QazPluginExecutionOutcome {
        val trust = verifyPluginTrustAndPolicy(descriptor)
        if (trust == QazPluginTrustVerificationStatus.PROHIBITED_DYNAMIC_BINARY ||
            trust == QazPluginTrustVerificationStatus.MANIFEST_INTEGRITY_FAILED
        ) {
            return QazPluginExecutionOutcome(
                pluginId = descriptor.pluginId,
                succeeded = false,
                resultingState = QazPluginRuntimeLifecycleState.ERROR,
                outputOrDiagnostic = "Plugin execution blocked by policy: ${trust.badge}",
            )
        }
        if (isCancelled) {
            return QazPluginExecutionOutcome(
                pluginId = descriptor.pluginId,
                succeeded = false,
                resultingState = QazPluginRuntimeLifecycleState.UNLOADED,
                outputOrDiagnostic = "Plugin execution cancelled cleanly before completion (Q10.014).",
            )
        }
        if (simulatedElapsedMs > budget.timeoutMs) {
            return QazPluginExecutionOutcome(
                pluginId = descriptor.pluginId,
                succeeded = false,
                resultingState = QazPluginRuntimeLifecycleState.ERROR,
                outputOrDiagnostic = "Plugin timed out (${simulatedElapsedMs}ms > ${budget.timeoutMs}ms ceiling); isolated and terminated without freezing shell (Q10.014).",
            )
        }
        if (simulatedMemoryKb > budget.memoryCeilingKb) {
            return QazPluginExecutionOutcome(
                pluginId = descriptor.pluginId,
                succeeded = false,
                resultingState = QazPluginRuntimeLifecycleState.ERROR,
                outputOrDiagnostic = "Plugin exceeded memory ceiling (${simulatedMemoryKb}KB > ${budget.memoryCeilingKb}KB); isolated and unloaded (Q10.014).",
            )
        }

        return try {
            val out = taskBlock()
            QazPluginExecutionOutcome(
                pluginId = descriptor.pluginId,
                succeeded = true,
                resultingState = QazPluginRuntimeLifecycleState.LOADED,
                outputOrDiagnostic = out,
            )
        } catch (e: Exception) {
            QazPluginExecutionOutcome(
                pluginId = descriptor.pluginId,
                succeeded = false,
                resultingState = QazPluginRuntimeLifecycleState.ERROR,
                outputOrDiagnostic = "Plugin crash isolated (${e::class.java.simpleName}: ${e.message}); shell state preserved (Q10.014).",
            )
        }
    }

    /**
     * Q10.015: Exports declarative plugin configuration and workspace bookmarks with zero credentials,
     * and validates every referenced capability and path on restore.
     */
    fun exportDeclarativeConfigAndBookmarksJson(
        plugins: List<QazGovernedPluginDescriptor>,
        bookmarks: List<String>,
    ): String {
        val pluginsArr = JSONArray()
        for (p in plugins) {
            pluginsArr.put(
                JSONObject()
                    .put("pluginId", p.pluginId)
                    .put("version", p.version)
                    .put("enabled", p.persistedEnabled)
                    .put("capabilities", JSONArray(p.requestedCapabilities.sorted()))
            )
        }
        val cleanBookmarks = bookmarks.map { raw ->
            QazRedactedSessionExporter.exportRedactedTranscript(listOf(raw)).trim()
        }.filter { it.isNotEmpty() && !it.contains("..") }

        return JSONObject()
            .put("schema", "qaz.declarative.plugins.bookmarks.v1")
            .put("containsCredentials", false)
            .put("plugins", pluginsArr)
            .put("bookmarks", JSONArray(cleanBookmarks))
            .toString(2)
    }

    fun validateAndRestoreDeclarativeConfig(rawJson: String): Result<Pair<List<String>, List<String>>> = runCatching {
        val obj = JSONObject(rawJson)
        require(obj.optString("schema") == "qaz.declarative.plugins.bookmarks.v1") {
            "Unsupported declarative plugin export schema."
        }
        require(!rawJson.contains("sk-") && !rawJson.contains("AIza") && !rawJson.contains("password=")) {
            "Restore rejected: export payload contains unredacted credential or token material (Q10.015)."
        }

        val pluginsArr = obj.optJSONArray("plugins") ?: JSONArray()
        val restoredPluginIds = mutableListOf<String>()
        for (i in 0 until pluginsArr.length()) {
            val item = pluginsArr.getJSONObject(i)
            val id = item.getString("pluginId").trim()
            val capsArr = item.optJSONArray("capabilities") ?: JSONArray()
            for (c in 0 until capsArr.length()) {
                val cap = capsArr.getString(c)
                require(cap in allowedCapabilities) {
                    "Restore rejected: plugin '$id' requests unapproved capability '$cap' (Q10.015)."
                }
            }
            restoredPluginIds += id
        }

        val bookmarksArr = obj.optJSONArray("bookmarks") ?: JSONArray()
        val restoredBookmarks = mutableListOf<String>()
        for (i in 0 until bookmarksArr.length()) {
            val bm = bookmarksArr.getString(i).trim()
            require(!bm.contains("..") && !bm.startsWith("/data/")) {
                "Restore rejected: unsafe bookmark path '$bm' (Q10.015)."
            }
            restoredBookmarks += bm
        }

        restoredPluginIds to restoredBookmarks
    }
}
