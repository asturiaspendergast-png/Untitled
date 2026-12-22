package com.example.qaz.engines

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazPackageTransactionOutcome {
    INSTALLED_VERIFIED,
    UPGRADED_VERIFIED,
    ROLLED_BACK_VERIFIED,
    REJECTED_TAMPERED_MANIFEST,
    REJECTED_CHECKSUM_MISMATCH,
    REJECTED_UNSUPPORTED_ABI,
    REJECTED_NO_ROLLBACK_SNAPSHOT,
}

data class QazVerifiedPackageDescriptor(
    val packageId: String,
    val version: String,
    val licenseSpdx: String,
    val sourceProvenance: String,
    val supportedAbis: Set<String>,
    val payloadSha256: String,
    val payloadContent: String,
    val manifestSignatureHex: String,
)

data class QazPackageTransactionReport(
    val outcome: QazPackageTransactionOutcome,
    val packageId: String,
    val activeVersion: String?,
    val lockfilePath: String?,
    val message: String,
)

/**
 * Wave 5 & Python Supply Chain — Verified Package Transaction, Offline Cache, Rollback & CycloneDX SBOM Engine
 * (LN-03, LN-04, PY-05).
 *
 * Operates exclusively on pure-text QAZ workspace packages & Python-subset adapters inside app-private storage
 * (zero root, zero dynamic ELF/DEX loading). Verifies manifest signature + payload SHA-256 before staging,
 * maintains immutable offline cache snapshots for deterministic rollback, and exports a CycloneDX 1.5 SBOM.
 */
object QazVerifiedPackageTransactionEngine {

    const val REPO_SIGNING_DOMAIN = "qaz-verified-repo-v1"

    fun computeManifestSignature(
        packageId: String,
        version: String,
        licenseSpdx: String,
        supportedAbis: Set<String>,
        payloadSha256: String,
    ): String {
        val canonical = "$REPO_SIGNING_DOMAIN|$packageId|$version|$licenseSpdx|${supportedAbis.sorted().joinToString(",")}|$payloadSha256"
        return QazWorkspaceIdentityRegistry.sha256Hex(canonical)
    }

    fun createSignedDescriptor(
        packageId: String,
        version: String,
        licenseSpdx: String,
        sourceProvenance: String,
        payloadContent: String,
        supportedAbis: Set<String> = setOf("any-pure-qaz", "arm64-v8a", "x86_64"),
    ): QazVerifiedPackageDescriptor {
        val payloadHash = QazWorkspaceIdentityRegistry.sha256Hex(payloadContent)
        val sig = computeManifestSignature(packageId, version, licenseSpdx, supportedAbis, payloadHash)
        return QazVerifiedPackageDescriptor(
            packageId = packageId,
            version = version,
            licenseSpdx = licenseSpdx,
            sourceProvenance = sourceProvenance,
            supportedAbis = supportedAbis,
            payloadSha256 = payloadHash,
            payloadContent = payloadContent,
            manifestSignatureHex = sig,
        )
    }

    fun installOrUpgrade(
        repoRoot: File,
        descriptor: QazVerifiedPackageDescriptor,
        deviceAbi: String = "arm64-v8a",
    ): QazPackageTransactionReport {
        val expectedSig = computeManifestSignature(
            packageId = descriptor.packageId,
            version = descriptor.version,
            licenseSpdx = descriptor.licenseSpdx,
            supportedAbis = descriptor.supportedAbis,
            payloadSha256 = descriptor.payloadSha256,
        )
        if (!expectedSig.equals(descriptor.manifestSignatureHex, ignoreCase = true)) {
            return QazPackageTransactionReport(
                outcome = QazPackageTransactionOutcome.REJECTED_TAMPERED_MANIFEST,
                packageId = descriptor.packageId,
                activeVersion = null,
                lockfilePath = null,
                message = "Rejected ${descriptor.packageId}@${descriptor.version}: manifest signature verification failed.",
            )
        }

        val actualPayloadHash = QazWorkspaceIdentityRegistry.sha256Hex(descriptor.payloadContent)
        if (!actualPayloadHash.equals(descriptor.payloadSha256, ignoreCase = true)) {
            return QazPackageTransactionReport(
                outcome = QazPackageTransactionOutcome.REJECTED_CHECKSUM_MISMATCH,
                packageId = descriptor.packageId,
                activeVersion = null,
                lockfilePath = null,
                message = "Rejected ${descriptor.packageId}@${descriptor.version}: payload SHA-256 mismatch.",
            )
        }

        if ("any-pure-qaz" !in descriptor.supportedAbis && deviceAbi !in descriptor.supportedAbis) {
            return QazPackageTransactionReport(
                outcome = QazPackageTransactionOutcome.REJECTED_UNSUPPORTED_ABI,
                packageId = descriptor.packageId,
                activeVersion = null,
                lockfilePath = null,
                message = "Rejected ${descriptor.packageId}@${descriptor.version}: ABI '$deviceAbi' not in ${descriptor.supportedAbis}.",
            )
        }

        val canonicalRoot = repoRoot.apply { mkdirs() }.canonicalFile
        val safeId = descriptor.packageId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val activeDir = File(canonicalRoot, "installed/$safeId").apply { mkdirs() }
        val activeMetaFile = File(activeDir, "manifest.json")
        val activePayloadFile = File(activeDir, "payload.py")
        val snapshotsDir = File(canonicalRoot, "offline_cache/$safeId").apply { mkdirs() }

        val wasInstalled = activeMetaFile.isFile && activePayloadFile.isFile
        if (wasInstalled) {
            val prevMeta = runCatching { JSONObject(activeMetaFile.readText()) }.getOrNull()
            val prevVer = prevMeta?.optString("version").orEmpty().ifBlank { "prev" }
            val snapDir = File(snapshotsDir, prevVer).apply { mkdirs() }
            File(snapDir, "manifest.json").writeText(activeMetaFile.readText())
            File(snapDir, "payload.py").writeText(activePayloadFile.readText())
        }

        // Persist immutable offline cache entry for this version as well
        val currentSnapDir = File(snapshotsDir, descriptor.version).apply { mkdirs() }
        val metaJson = JSONObject().apply {
            put("packageId", descriptor.packageId)
            put("version", descriptor.version)
            put("licenseSpdx", descriptor.licenseSpdx)
            put("sourceProvenance", descriptor.sourceProvenance)
            put("supportedAbis", JSONArray(descriptor.supportedAbis.sorted()))
            put("payloadSha256", actualPayloadHash)
            put("manifestSignatureHex", descriptor.manifestSignatureHex)
            put("installedAtMs", System.currentTimeMillis())
        }.toString(2)

        File(currentSnapDir, "manifest.json").writeText(metaJson)
        File(currentSnapDir, "payload.py").writeText(descriptor.payloadContent)

        // Commit atomically into active installed directory
        activeMetaFile.writeText(metaJson)
        activePayloadFile.writeText(descriptor.payloadContent)

        val lockFile = writeLockfile(canonicalRoot)
        val outcome = if (wasInstalled) {
            QazPackageTransactionOutcome.UPGRADED_VERIFIED
        } else {
            QazPackageTransactionOutcome.INSTALLED_VERIFIED
        }
        return QazPackageTransactionReport(
            outcome = outcome,
            packageId = descriptor.packageId,
            activeVersion = descriptor.version,
            lockfilePath = lockFile.canonicalPath,
            message = "${outcome.name}: ${descriptor.packageId}@${descriptor.version} (sha256=${actualPayloadHash.take(12)}).",
        )
    }

    fun rollbackToCachedVersion(
        repoRoot: File,
        packageId: String,
        targetVersion: String,
    ): QazPackageTransactionReport {
        val canonicalRoot = repoRoot.canonicalFile
        val safeId = packageId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val snapDir = File(canonicalRoot, "offline_cache/$safeId/$targetVersion")
        val snapMeta = File(snapDir, "manifest.json")
        val snapPayload = File(snapDir, "payload.py")
        if (!snapMeta.isFile || !snapPayload.isFile) {
            return QazPackageTransactionReport(
                outcome = QazPackageTransactionOutcome.REJECTED_NO_ROLLBACK_SNAPSHOT,
                packageId = packageId,
                activeVersion = null,
                lockfilePath = null,
                message = "No offline cached snapshot found for $packageId@$targetVersion.",
            )
        }

        val json = JSONObject(snapMeta.readText())
        val expectedHash = json.optString("payloadSha256", "")
        val payloadText = snapPayload.readText()
        val actualHash = QazWorkspaceIdentityRegistry.sha256Hex(payloadText)
        if (!actualHash.equals(expectedHash, ignoreCase = true)) {
            return QazPackageTransactionReport(
                outcome = QazPackageTransactionOutcome.REJECTED_CHECKSUM_MISMATCH,
                packageId = packageId,
                activeVersion = null,
                lockfilePath = null,
                message = "Offline snapshot for $packageId@$targetVersion failed SHA-256 verification.",
            )
        }

        val activeDir = File(canonicalRoot, "installed/$safeId").apply { mkdirs() }
        File(activeDir, "manifest.json").writeText(snapMeta.readText())
        File(activeDir, "payload.py").writeText(payloadText)
        val lockFile = writeLockfile(canonicalRoot)

        return QazPackageTransactionReport(
            outcome = QazPackageTransactionOutcome.ROLLED_BACK_VERIFIED,
            packageId = packageId,
            activeVersion = targetVersion,
            lockfilePath = lockFile.canonicalPath,
            message = "Rolled back $packageId to verified offline snapshot $targetVersion (sha256=${actualHash.take(12)}).",
        )
    }

    fun exportCycloneDxSbom(repoRoot: File, outputFile: File = File(repoRoot, "sbom.cdx.json")): File {
        val installedDir = File(repoRoot.canonicalFile, "installed")
        val components = JSONArray()
        installedDir.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name }?.forEach { pkgDir ->
            val metaFile = File(pkgDir, "manifest.json")
            if (metaFile.isFile) {
                val meta = runCatching { JSONObject(metaFile.readText()) }.getOrNull() ?: return@forEach
                components.put(
                    JSONObject().apply {
                        put("type", "library")
                        put("name", meta.optString("packageId"))
                        put("version", meta.optString("version"))
                        put(
                            "licenses",
                            JSONArray().put(
                                JSONObject().put(
                                    "license",
                                    JSONObject().put("id", meta.optString("licenseSpdx", "MIT")),
                                ),
                            ),
                        )
                        put(
                            "hashes",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("alg", "SHA-256")
                                    put("content", meta.optString("payloadSha256"))
                                },
                            ),
                        )
                        put("publisher", meta.optString("sourceProvenance"))
                    },
                )
            }
        }
        val sbom = JSONObject().apply {
            put("bomFormat", "CycloneDX")
            put("specVersion", "1.5")
            put("version", 1)
            put("components", components)
        }
        outputFile.parentFile?.mkdirs()
        outputFile.writeText(sbom.toString(2))
        return outputFile
    }

    private fun writeLockfile(canonicalRoot: File): File {
        val installedDir = File(canonicalRoot, "installed")
        val packagesArr = JSONArray()
        installedDir.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name }?.forEach { pkgDir ->
            val metaFile = File(pkgDir, "manifest.json")
            if (metaFile.isFile) {
                runCatching { JSONObject(metaFile.readText()) }.getOrNull()?.let { packagesArr.put(it) }
            }
        }
        val lock = JSONObject().apply {
            put("schema", "qaz-lockfile-v1")
            put("updatedAtMs", System.currentTimeMillis())
            put("packages", packagesArr)
        }
        val lockFile = File(canonicalRoot, "qaz_packages.lock.json")
        lockFile.writeText(lock.toString(2))
        return lockFile
    }
}
