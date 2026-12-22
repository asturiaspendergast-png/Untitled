package com.example.qaz.companion

import android.content.Context
import android.net.Uri
import com.example.qaz.core.QazSecurityAuditCategory
import com.example.qaz.core.QazSecurityAuditLog
import com.example.qaz.core.QazUntrustedInputGuard
import java.io.File

enum class FoundryMemoryVerdict(val badgeLabel: String) {
    SAFE_TO_LOAD_NOW("Downloadable · Safe to Load Now"),
    LOADABLE_REDUCED_CONTEXT("Downloadable · Reduced Ctx Only"),
    INSTALLED_CANNOT_SAFELY_LOAD_NOW("Cannot Safely Load Now"),
    UNKNOWN_MEMORY("Memory Telemetry Unavailable"),
}

data class StarterModelMemoryAssessment(
    val verdict: FoundryMemoryVerdict,
    val safeToLoadNow: Boolean,
    val estimatedRuntimeRamMb: Long,
    val freeRamMb: Long?,
    val recommendedContext: Int,
    val explanation: String,
    val fileSizeRamWarning: String = QazRuntimeCapabilityMatrix.FILE_SIZE_RAM_WARNING,
)

data class StarterInstallAuthorization(
    val licenseAccepted: Boolean,
    val networkAuthorizedOnce: Boolean,
    val allowMeteredData: Boolean = false,
)

data class StarterInstallPreflightResult(
    val allowed: Boolean,
    val storageCheck: FoundryStorageCheck,
    val memoryAssessment: StarterModelMemoryAssessment,
    val blockReason: String? = null,
)

data class StarterVerificationOutcome(
    val success: Boolean,
    val lifecycleState: StarterInstallLifecycleState,
    val manifest: OfflineLlmManifest? = null,
    val summary: String,
)

/**
 * Orchestrates the beginner AI Model Foundry pipeline (Roadmap 066-085):
 * 1. Separate storage + memory preflight checks
 * 2. Per-model/revision license acceptance + scoped one-time network authorization (never disables global offlineOnlyMode)
 * 3. DownloadManager enqueue & restart reattachment
 * 4. Exact byte-size + constant-time SHA-256 verification
 * 5. Bounded GGUF inspection matching catalog expectations
 * 6. Atomic rename/move to canonical path + registry persistence with full provenance & lifecycle state
 */
object StarterModelInstaller {

    fun assessMemoryForCatalogEntry(
        entry: StarterModelEntry,
        availableRamBytes: Long?,
    ): StarterModelMemoryAssessment {
        val syntheticManifest = OfflineLlmManifest(
            fileName = entry.filename,
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = entry.effectiveSizeBytes,
            sha256 = entry.sha256,
            isValidHeader = true,
            architecture = entry.architecture,
            modelDisplayName = entry.displayName,
            contextLength = entry.deviceDefaultContext.toLong(),
            quantizationHint = entry.quantization,
            statusDetail = "Catalog preflight",
            importedAtMs = 0L,
            safUri = "",
        )
        val fit = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
            manifest = syntheticManifest,
            contextLength = entry.deviceDefaultContext,
            availableRamBytes = availableRamBytes,
        )
        if (fit == null) {
            return StarterModelMemoryAssessment(
                verdict = FoundryMemoryVerdict.UNKNOWN_MEMORY,
                safeToLoadNow = false,
                estimatedRuntimeRamMb = (entry.effectiveSizeBytes / (1024L * 1024L) * 1.25).toLong().coerceAtLeast(1L),
                freeRamMb = null,
                recommendedContext = entry.deviceDefaultContext,
                explanation = "Live free RAM not available yet. File size (${OfflineModelInspector.formatSize(entry.effectiveSizeBytes)}) does not equal active RAM needed for KV cache.",
            )
        }
        val isReducedOnly = fit.safeToLoadNow && entry.modelCardMaxContext > entry.deviceDefaultContext && !fit.fitsComfortably
        val verdict = when {
            !fit.safeToLoadNow -> FoundryMemoryVerdict.INSTALLED_CANNOT_SAFELY_LOAD_NOW
            isReducedOnly || fit.recommendedMaxContext < entry.modelCardMaxContext -> FoundryMemoryVerdict.LOADABLE_REDUCED_CONTEXT
            else -> FoundryMemoryVerdict.SAFE_TO_LOAD_NOW
        }
        val explanation = when (verdict) {
            FoundryMemoryVerdict.SAFE_TO_LOAD_NOW ->
                "Loadable now at ${fit.recommendedMaxContext} ctx (~${fit.estimatedRuntimeRamMb} MB runtime RAM vs ${fit.freeRamMb} MB free)."
            FoundryMemoryVerdict.LOADABLE_REDUCED_CONTEXT ->
                "Downloadable & loadable at reduced ${fit.recommendedMaxContext} ctx (model card max ${entry.modelCardMaxContext}; ~${fit.estimatedRuntimeRamMb} MB runtime RAM vs ${fit.freeRamMb} MB free)."
            FoundryMemoryVerdict.INSTALLED_CANNOT_SAFELY_LOAD_NOW ->
                "Downloadable to disk, but CANNOT safely load into RAM now (~${fit.estimatedRuntimeRamMb} MB + 512 MB safety reserve needed vs ${fit.freeRamMb} MB free)."
            FoundryMemoryVerdict.UNKNOWN_MEMORY ->
                fit.summary
        }
        return StarterModelMemoryAssessment(
            verdict = verdict,
            safeToLoadNow = fit.safeToLoadNow,
            estimatedRuntimeRamMb = fit.estimatedRuntimeRamMb,
            freeRamMb = fit.freeRamMb,
            recommendedContext = fit.recommendedMaxContext.coerceAtMost(entry.deviceDefaultContext),
            explanation = explanation,
        )
    }

    fun evaluatePreflight(
        context: Context,
        entry: StarterModelEntry,
        authorization: StarterInstallAuthorization?,
        availableStorageBytesOverride: Long? = null,
        availableRamBytes: Long? = null,
    ): StarterInstallPreflightResult {
        val storage = StarterModelStorage.checkStorageForModel(
            context = context,
            expectedModelBytes = entry.effectiveSizeBytes,
            availableBytesOverride = availableStorageBytesOverride,
        )
        val memory = assessMemoryForCatalogEntry(entry, availableRamBytes)
        val reason = when {
            !entry.isDownloadEnabled ->
                entry.pinValidationReason ?: "Catalog pin validation failed."
            authorization == null || !authorization.licenseAccepted ->
                "Accept ${entry.license} license terms and source attribution (${entry.repository}) before downloading."
            !authorization.networkAuthorizedOnce ->
                "Confirm one-time HTTPS download permission (global Strict Offline-Only remains enabled)."
            !storage.hasEnoughSpace ->
                storage.recoveryGuidance ?: "Insufficient storage space."
            else -> null
        }
        return StarterInstallPreflightResult(
            allowed = reason == null,
            storageCheck = storage,
            memoryAssessment = memory,
            blockReason = reason,
        )
    }

    fun startGuidedDownload(
        context: Context,
        entry: StarterModelEntry,
        authorization: StarterInstallAuthorization,
        strictOfflineOnlyActive: Boolean,
        availableStorageBytesOverride: Long? = null,
        availableRamBytes: Long? = null,
    ): Result<StarterDownloadJob> = runCatching {
        val preflight = evaluatePreflight(
            context = context,
            entry = entry,
            authorization = authorization,
            availableStorageBytesOverride = availableStorageBytesOverride,
            availableRamBytes = availableRamBytes,
        )
        require(preflight.allowed) {
            preflight.blockReason ?: "Starter model preflight check failed."
        }
        val now = System.currentTimeMillis()
        val job = StarterModelDownloadCoordinator.enqueueModelDownload(
            context = context,
            entry = entry,
            allowMetered = authorization.allowMeteredData,
            licenseAcceptedAtMs = now,
            oneTimeNetworkAuthorizedAtMs = now,
        ).getOrThrow()

        QazSecurityAuditLog.record(
            context = context,
            category = QazSecurityAuditCategory.OFFLINE_MODE,
            outcome = "SCOPED_DOWNLOAD_GRANT",
            detail = "One-time HTTPS model download authorized for ${entry.id}@${entry.revision.take(12)} " +
                "(metered=${authorization.allowMeteredData}, globalOfflineOnlyPreserved=$strictOfflineOnlyActive)",
        )
        job
    }

    /**
     * Verifies a completed DownloadManager transfer (or local downloaded file in test harnesses):
     * 1. Exact byte count match
     * 2. Full constant-time SHA-256 digest match
     * 3. Bounded GGUF inspection matching catalog architecture/quantization
     * 4. Atomic install into canonical path inside app-specific models/
     * 5. Registry upsert with full provenance and explicit lifecycle state
     */
    fun verifyAndInstallCompletedDownload(
        context: Context,
        job: StarterDownloadJob,
        catalogEntry: StarterModelEntry,
        sourceFileOverride: File? = null,
        availableRamBytes: Long? = null,
    ): StarterVerificationOutcome {
        val candidateFile = sourceFileOverride ?: File(job.tempFilePath)
        if (!candidateFile.isFile || !candidateFile.canRead()) {
            return StarterVerificationOutcome(
                success = false,
                lifecycleState = StarterInstallLifecycleState.ERROR,
                summary = "Downloaded file missing at ${candidateFile.name}; restart download.",
            )
        }
        if (QazUntrustedInputGuard.isProhibitedDynamicCodeFile(candidateFile.name) ||
            QazUntrustedInputGuard.isProhibitedDynamicCodeFile(catalogEntry.filename)
        ) {
            StarterModelStorage.deleteOrQuarantineFailedFile(context, candidateFile)
            StarterModelDownloadCoordinator.removeJob(context, job.modelId)
            return StarterVerificationOutcome(
                success = false,
                lifecycleState = StarterInstallLifecycleState.ERROR,
                summary = "Blocked prohibited dynamic executable extension in downloaded artifact.",
            )
        }

        // Step 1: Exact byte count verification
        val actualBytes = candidateFile.length()
        if (actualBytes != job.expectedBytes) {
            StarterModelStorage.deleteOrQuarantineFailedFile(context, candidateFile)
            StarterModelDownloadCoordinator.removeJob(context, job.modelId)
            QazSecurityAuditLog.record(
                context = context,
                category = QazSecurityAuditCategory.POLICY_DENIED,
                outcome = "SIZE_MISMATCH",
                detail = "Rejected ${catalogEntry.filename}: expected ${job.expectedBytes} B, got $actualBytes B.",
            )
            return StarterVerificationOutcome(
                success = false,
                lifecycleState = StarterInstallLifecycleState.ERROR,
                summary = "Verification failed: exact byte size mismatch (expected ${job.expectedBytes} B, got $actualBytes B). Partial file removed.",
            )
        }

        // Step 2: Cryptographic SHA-256 verification (1-byte corruption fails and quarantines/deletes)
        val shaCheck = QazUntrustedInputGuard.verifyCryptographicSha256(candidateFile, job.expectedSha256)
        if (shaCheck.isFailure) {
            StarterModelStorage.deleteOrQuarantineFailedFile(context, candidateFile)
            StarterModelDownloadCoordinator.removeJob(context, job.modelId)
            val err = shaCheck.exceptionOrNull()?.message ?: "SHA-256 verification failed."
            QazSecurityAuditLog.record(
                context = context,
                category = QazSecurityAuditCategory.POLICY_DENIED,
                outcome = "SHA256_MISMATCH",
                detail = "Quarantined/removed ${catalogEntry.filename}: $err",
            )
            return StarterVerificationOutcome(
                success = false,
                lifecycleState = StarterInstallLifecycleState.ERROR,
                summary = "Integrity rejected ($err). Corrupted download removed.",
            )
        }
        val verifiedSha256 = shaCheck.getOrThrow()

        // Step 3: Bounded GGUF header inspection & catalog compatibility verification
        val headerBuf = ByteArray(minOf(actualBytes, 262_144L).toInt())
        runCatching {
            candidateFile.inputStream().use { ins ->
                var off = 0
                while (off < headerBuf.size) {
                    val r = ins.read(headerBuf, off, headerBuf.size - off)
                    if (r <= 0) break
                    off += r
                }
            }
        }
        val inspected = OfflineModelInspector.inspectModelHeader(
            fileName = catalogEntry.filename,
            headerBytes = headerBuf,
            fileSizeBytes = actualBytes,
            sha256 = verifiedSha256,
            safUri = "",
            nowMs = System.currentTimeMillis(),
            isSampledFingerprint = false,
            hasPersistableGrant = true,
            sourceType = "FOUNDRY",
            streamOpener = { candidateFile.inputStream() },
        )

        val archOk = inspected.architecture.isNullOrBlank() ||
            inspected.architecture.equals(catalogEntry.architecture, ignoreCase = true) ||
            (catalogEntry.architecture == "llama" && inspected.architecture.contains("llama", ignoreCase = true))
        val quantOk = inspected.quantizationHint.isNullOrBlank() ||
            inspected.quantizationHint.equals(catalogEntry.quantization, ignoreCase = true) ||
            inspected.quantizationHint.equals(OfflineModelInspector.detectQuantizationTag(catalogEntry.filename), ignoreCase = true)

        if (!inspected.isValidHeader || inspected.format != OfflineModelFormat.GGUF || !archOk || !quantOk) {
            StarterModelStorage.deleteOrQuarantineFailedFile(context, candidateFile)
            StarterModelDownloadCoordinator.removeJob(context, job.modelId)
            val mismatchDetail = buildString {
                if (inspected.format != OfflineModelFormat.GGUF) append("Format=${inspected.format.label} (expected GGUF). ")
                if (!inspected.isValidHeader) append("${inspected.statusDetail} ")
                if (!archOk) append("Architecture mismatch (got ${inspected.architecture}, expected ${catalogEntry.architecture}). ")
                if (!quantOk) append("Quantization mismatch (got ${inspected.quantizationHint}, expected ${catalogEntry.quantization}).")
            }.trim()
            QazSecurityAuditLog.record(
                context = context,
                category = QazSecurityAuditCategory.POLICY_DENIED,
                outcome = "GGUF_INSPECT_FAIL",
                detail = "Rejected ${catalogEntry.filename}: $mismatchDetail",
            )
            return StarterVerificationOutcome(
                success = false,
                lifecycleState = StarterInstallLifecycleState.ERROR,
                summary = "GGUF inspection rejected file: $mismatchDetail",
            )
        }

        // Step 4: Atomic install to canonical path inside app-specific models directory
        val installedFile = StarterModelStorage.atomicInstallVerifiedFile(
            context = context,
            verifiedTempFile = candidateFile,
            canonicalFilename = catalogEntry.filename,
        ).getOrElse { err ->
            StarterModelDownloadCoordinator.removeJob(context, job.modelId)
            return StarterVerificationOutcome(
                success = false,
                lifecycleState = StarterInstallLifecycleState.ERROR,
                summary = "Atomic model placement failed: ${err.message}",
            )
        }

        // Step 5: Register with complete provenance & explicit lifecycle state
        val memAssessment = assessMemoryForCatalogEntry(catalogEntry, availableRamBytes)
        val verifiedNow = System.currentTimeMillis()
        val registeredManifest = inspected.copy(
            modelDisplayName = inspected.modelDisplayName ?: catalogEntry.displayName,
            contextLength = inspected.contextLength ?: catalogEntry.deviceDefaultContext.toLong(),
            quantizationHint = inspected.quantizationHint ?: catalogEntry.quantization,
            safUri = Uri.fromFile(installedFile).toString(),
            localStagedPath = installedFile.absolutePath,
            sourceType = "FOUNDRY",
            hasPersistableUriGrant = true,
            licenseAcceptedAtMs = job.licenseAcceptedAtMs,
            sourceRepository = catalogEntry.repository,
            pinnedRevision = catalogEntry.revision,
            licenseName = catalogEntry.license,
            installLifecycleState = StarterInstallLifecycleState.INDEXED.name,
            integrityStale = false,
            lastVerifiedAtMs = verifiedNow,
            fileLastModifiedMs = installedFile.lastModified(),
            statusDetail = buildString {
                append("Verified & Indexed (${catalogEntry.quantization}, SHA-256 ${verifiedSha256.take(12)}…, ")
                append("commit ${catalogEntry.revision.take(10)}…, ${catalogEntry.license}). ")
                append(memAssessment.explanation)
            },
        )
        OfflineModelInspector.upsertRegistry(context, registeredManifest)
        LocalLlmBridge.saveManifest(context, registeredManifest)
        StarterModelDownloadCoordinator.removeJob(context, job.modelId)

        QazSecurityAuditLog.record(
            context = context,
            category = QazSecurityAuditCategory.MODEL_IMPORT,
            outcome = "FOUNDRY_INSTALLED",
            detail = "Verified & installed ${catalogEntry.filename} from ${catalogEntry.repository}@${catalogEntry.revision.take(12)} " +
                "(${catalogEntry.license}, sha256=${verifiedSha256.take(12)})",
        )

        return StarterVerificationOutcome(
            success = true,
            lifecycleState = StarterInstallLifecycleState.INDEXED,
            manifest = registeredManifest,
            summary = "Verified & installed ${catalogEntry.displayName} (${OfflineModelInspector.formatSize(actualBytes)}). Tap Load Runtime to run.",
        )
    }

    /**
     * Removes a Foundry-installed model cleanly (only app-managed file + registry entry, never chats or workspaces).
     */
    fun removeInstalledModel(
        context: Context,
        manifest: OfflineLlmManifest,
    ): List<OfflineLlmManifest> {
        StarterModelStorage.deleteManagedModelFile(context, manifest.localStagedPath)
        val updated = OfflineModelInspector.deleteSelectedModelAndStage(context, manifest)
        QazSecurityAuditLog.record(
            context = context,
            category = QazSecurityAuditCategory.MODEL_DELETE,
            outcome = "FOUNDRY_REMOVED",
            detail = "Removed ${manifest.fileName} without touching chats or workspaces.",
        )
        return updated
    }
}
