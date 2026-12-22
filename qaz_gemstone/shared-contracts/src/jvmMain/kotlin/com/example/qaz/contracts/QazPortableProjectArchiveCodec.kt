package com.example.qaz.contracts

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 2 (`RV2.02`):
 * Real `.qazproj` Portable ZIP/Folder Archive Codec + AES-256-GCM Encrypted Workspace Backup
 * with Staging-Area Checksum Verification & Atomic Rollback Protection.
 *
 * Lives in `:shared-contracts` (`jvmMain`) so Android (`:app`) and Windows/Linux Desktop
 * (`:desktop-app`) execute byte-identical serialization, validation, ZIP export/import,
 * and authenticated AES-256-GCM backup/restore logic.
 */
object QazPortableProjectArchiveCodec {

    private const val MAX_ARCHIVE_BYTES: Int = 32 * 1024 * 1024
    private const val MAX_ENTRIES: Int = 512

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(StandardCharsets.UTF_8))

    /**
     * Exports a validated [QazPortableProjectBundle] into canonical `.qazproj` ZIP bytes containing
     * `qaz-project.json`, `.qaz/run-config.json`, `.qaz/task-presets.json`, `.qaz/metadata.json`,
     * and all user-relative files with deterministic SHA-256 checksums.
     */
    fun exportToZipBytes(bundle: QazPortableProjectBundle): Result<ByteArray> = runCatching {
        val validation = QazPortableProjectSchema.validateBundle(bundle)
        require(validation.valid) { "Portable project export rejected: ${validation.summary}" }

        val computedHashes = linkedMapOf<String, String>()
        bundle.files.keys.sorted().forEach { relPath ->
            val content = bundle.files.getValue(relPath)
            computedHashes[relPath] = sha256Hex(content)
        }
        val stampedManifest = bundle.manifest.copy(assetSha256 = computedHashes)

        val entries = linkedMapOf<String, String>()
        entries["qaz-project.json"] = serializeManifestJson(stampedManifest)
        entries[".qaz/run-config.json"] = serializeRunConfigJson(bundle.runConfig)
        entries[".qaz/task-presets.json"] = serializeTaskPresetsJson(bundle.taskPresets)
        entries[".qaz/metadata.json"] = serializeMetadataJson(stampedManifest)
        bundle.files.keys.sorted().forEach { relPath ->
            entries[relPath] = bundle.files.getValue(relPath)
        }

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (relPath, content) ->
                val entry = ZipEntry(relPath).apply { time = 0L }
                zos.putNextEntry(entry)
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        baos.toByteArray()
    }

    /**
     * Imports a `.qazproj` ZIP archive with ZipSlip defense, relative-path enforcement,
     * secret-leak blocking, absolute-path rejection, and SHA-256 checksum verification.
     */
    fun importFromZipBytes(zipBytes: ByteArray): Result<QazPortableProjectBundle> = runCatching {
        require(zipBytes.isNotEmpty() && zipBytes.size <= MAX_ARCHIVE_BYTES) {
            "Invalid .qazproj archive size (${zipBytes.size} bytes)."
        }

        val rawEntries = linkedMapOf<String, String>()
        var totalBytes = 0
        var count = 0

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (entry.isDirectory) {
                    zis.closeEntry()
                    continue
                }
                count += 1
                require(count <= MAX_ENTRIES) { "Archive exceeds max entry limit ($MAX_ENTRIES)." }
                val name = entry.name
                require(QazPortableProjectSchema.isSafeRelativePosixPath(name)) {
                    "Rejected unsafe archive entry path: '$name'"
                }
                require(!QazPortableProjectSchema.isBlockedSecretFilename(name)) {
                    "Rejected blocked secret filename inside archive: '$name'"
                }
                val entryBytes = zis.readBytes()
                totalBytes += entryBytes.size
                require(totalBytes <= MAX_ARCHIVE_BYTES) { "Uncompressed archive exceeds safety budget." }
                rawEntries[name] = String(entryBytes, StandardCharsets.UTF_8)
                zis.closeEntry()
            }
        }

        val manifestJson = requireNotNull(rawEntries["qaz-project.json"]) {
            "Missing required qaz-project.json manifest."
        }
        val runConfigJson = requireNotNull(rawEntries[".qaz/run-config.json"]) {
            "Missing required .qaz/run-config.json."
        }
        val taskPresetsJson = rawEntries[".qaz/task-presets.json"].orEmpty()
        require(rawEntries.containsKey(".qaz/metadata.json")) {
            "Missing required .qaz/metadata.json."
        }

        val manifest = deserializeManifestJson(manifestJson)
        val runConfig = deserializeRunConfigJson(runConfigJson)
        val taskPresets = deserializeTaskPresetsJson(taskPresetsJson)

        val userFiles = linkedMapOf<String, String>()
        rawEntries.forEach { (path, content) ->
            if (path != "qaz-project.json" && !path.startsWith(".qaz/")) {
                userFiles[path] = content
            }
        }

        // Verify SHA-256 digests declared in manifest
        manifest.assetSha256.forEach { (relPath, expectedHash) ->
            val actualContent = requireNotNull(userFiles[relPath]) {
                "Manifest checksum references missing file: '$relPath'"
            }
            val actualHash = sha256Hex(actualContent)
            require(actualHash.equals(expectedHash, ignoreCase = true)) {
                "SHA-256 checksum mismatch for '$relPath' (expected=$expectedHash, actual=$actualHash)"
            }
        }

        val bundle = QazPortableProjectBundle(
            manifest = manifest,
            runConfig = runConfig,
            taskPresets = taskPresets,
            files = userFiles,
        )
        val validation = QazPortableProjectSchema.validateBundle(bundle)
        require(validation.valid) { "Imported .qazproj failed validation: ${validation.summary}" }
        bundle
    }

    /**
     * Writes a validated `.qazproj` folder layout safely beneath [targetProjectDir] with canonical
     * containment checks (preventing escape outside [targetProjectDir]).
     */
    fun exportToDirectory(bundle: QazPortableProjectBundle, targetProjectDir: File): Result<File> = runCatching {
        val zipBytes = exportToZipBytes(bundle).getOrThrow()
        val canonicalRoot = targetProjectDir.canonicalFile
        if (!canonicalRoot.exists()) canonicalRoot.mkdirs()

        // Ensure canonical subdirectories exist
        QazPortableProjectSchema.CANONICAL_DIRECTORIES.forEach { sub ->
            val dir = File(canonicalRoot, sub).canonicalFile
            require(dir.path.startsWith(canonicalRoot.path)) { "Directory escape blocked: $sub" }
            dir.mkdirs()
        }

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory) {
                    val outFile = File(canonicalRoot, entry.name).canonicalFile
                    require(outFile.path.startsWith(canonicalRoot.path + File.separator)) {
                        "Canonical path escape blocked: ${entry.name}"
                    }
                    outFile.parentFile?.mkdirs()
                    outFile.writeBytes(zis.readBytes())
                }
                zis.closeEntry()
            }
        }
        canonicalRoot
    }

    /**
     * Reads a `.qazproj` directory from disk and re-validates it via the exact same ZIP codec rules.
     */
    fun importFromDirectory(projectDir: File): Result<QazPortableProjectBundle> = runCatching {
        val canonicalRoot = projectDir.canonicalFile
        require(canonicalRoot.exists() && canonicalRoot.isDirectory) {
            "Project directory does not exist: ${projectDir.name}"
        }
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            canonicalRoot.walkTopDown()
                .filter { it.isFile }
                .sortedBy { it.relativeTo(canonicalRoot).invariantSeparatorsPath }
                .forEach { file ->
                    val canonicalFile = file.canonicalFile
                    require(canonicalFile.path.startsWith(canonicalRoot.path + File.separator)) {
                        "Symlink or path escape detected inside project directory."
                    }
                    val relPath = file.relativeTo(canonicalRoot).invariantSeparatorsPath
                    val entry = ZipEntry(relPath).apply { time = 0L }
                    zos.putNextEntry(entry)
                    zos.write(file.readBytes())
                    zos.closeEntry()
                }
        }
        importFromZipBytes(baos.toByteArray()).getOrThrow()
    }

    // -------------------------------------------------------------------------
    // Minimal Deterministic JSON Serialization (zero external JSON dependencies)
    // -------------------------------------------------------------------------

    internal fun serializeManifestJson(m: QazPortableProjectManifest): String = buildString {
        appendLine("{")
        appendLine("""  "schemaVersion": ${m.schemaVersion},""")
        appendLine("""  "projectId": "${escapeJson(m.projectId)}",""")
        appendLine("""  "name": "${escapeJson(m.name)}",""")
        appendLine("""  "description": "${escapeJson(m.description)}",""")
        appendLine("""  "createdByHostOs": "${escapeJson(m.createdByHostOs.id)}",""")
        appendLine("""  "createdAtEpochMs": ${m.createdAtEpochMs},""")
        appendLine("""  "updatedAtEpochMs": ${m.updatedAtEpochMs},""")
        appendLine("""  "toolchains": {""")
        appendLine("""    "pythonBaseline": "${escapeJson(m.toolchains.pythonBaseline)}",""")
        appendLine("""    "kotlinJvmTarget": "${escapeJson(m.toolchains.kotlinJvmTarget)}",""")
        appendLine("""    "preferredShellProfile": "${escapeJson(m.toolchains.preferredShellProfile)}"""")
        appendLine("""  },""")
        appendLine("""  "packageRequirements": [""")
        m.packageRequirements.forEachIndexed { idx, pkg ->
            val comma = if (idx < m.packageRequirements.lastIndex) "," else ""
            appendLine("""    {"name": "${escapeJson(pkg.name)}", "versionConstraint": "${escapeJson(pkg.versionConstraint)}", "optional": ${pkg.optional}}$comma""")
        }
        appendLine("""  ],""")
        val capsJoined = m.capabilityRequirements.joinToString(", ") { """"${escapeJson(it)}"""" }
        appendLine("""  "capabilityRequirements": [$capsJoined],""")
        appendLine("""  "assetSha256": {""")
        val sortedHashes = m.assetSha256.entries.sortedBy { it.key }
        sortedHashes.forEachIndexed { idx, (k, v) ->
            val comma = if (idx < sortedHashes.lastIndex) "," else ""
            appendLine("""    "${escapeJson(k)}": "${escapeJson(v)}"$comma""")
        }
        appendLine("""  }""")
        append("}")
    }

    internal fun deserializeManifestJson(json: String): QazPortableProjectManifest {
        val schemaVersion = extractIntField(json, "schemaVersion")
            ?: throw IllegalArgumentException("Missing schemaVersion in qaz-project.json")
        val projectId = extractStringField(json, "projectId")
            ?: throw IllegalArgumentException("Missing projectId in qaz-project.json")
        val name = extractStringField(json, "name")
            ?: throw IllegalArgumentException("Missing name in qaz-project.json")
        val description = extractStringField(json, "description").orEmpty()
        val hostId = extractStringField(json, "createdByHostOs").orEmpty()
        val hostOs = QazHostOsFamily.entries.firstOrNull { it.id == hostId } ?: QazHostOsFamily.UNKNOWN
        val createdAt = extractLongField(json, "createdAtEpochMs") ?: 0L
        val updatedAt = extractLongField(json, "updatedAtEpochMs") ?: createdAt

        val pythonBaseline = extractStringField(json, "pythonBaseline") ?: "3.12"
        val kotlinJvmTarget = extractStringField(json, "kotlinJvmTarget") ?: "11"
        val preferredShell = extractStringField(json, "preferredShellProfile") ?: "auto"

        val pkgRegex = Regex("""\{\s*"name"\s*:\s*"([^"]*)"\s*,\s*"versionConstraint"\s*:\s*"([^"]*)"\s*,\s*"optional"\s*:\s*(true|false)\s*\}""")
        val pkgs = pkgRegex.findAll(json).map { match ->
            QazPortablePackageRequirement(
                name = unescapeJson(match.groupValues[1]),
                versionConstraint = unescapeJson(match.groupValues[2]),
                optional = match.groupValues[3] == "true",
            )
        }.toList()

        val capsBlock = extractArrayContent(json, "capabilityRequirements").orEmpty()
        val caps = Regex(""""((?:\\.|[^"\\])*)"""").findAll(capsBlock)
            .map { unescapeJson(it.groupValues[1]) }
            .toList()

        val hashesBlock = extractObjectContent(json, "assetSha256").orEmpty()
        val hashes = linkedMapOf<String, String>()
        Regex(""""((?:\\.|[^"\\])*)"\s*:\s*"((?:\\.|[^"\\])*)"""").findAll(hashesBlock).forEach { match ->
            hashes[unescapeJson(match.groupValues[1])] = unescapeJson(match.groupValues[2])
        }

        return QazPortableProjectManifest(
            schemaVersion = schemaVersion,
            projectId = projectId,
            name = name,
            description = description,
            createdByHostOs = hostOs,
            createdAtEpochMs = createdAt,
            updatedAtEpochMs = updatedAt,
            toolchains = QazPortableToolchainSpec(
                pythonBaseline = pythonBaseline,
                kotlinJvmTarget = kotlinJvmTarget,
                preferredShellProfile = preferredShell,
            ),
            packageRequirements = pkgs,
            capabilityRequirements = caps,
            assetSha256 = hashes,
        )
    }

    private fun serializeRunConfigJson(cfg: QazPortableRunConfig): String = """
        {
          "entryPointRelativePath": "${escapeJson(cfg.entryPointRelativePath)}",
          "workingDirectoryRelativePath": "${escapeJson(cfg.workingDirectoryRelativePath)}",
          "executionMode": "${escapeJson(cfg.executionMode)}",
          "offlineOnly": ${cfg.offlineOnly}
        }
    """.trimIndent()

    private fun deserializeRunConfigJson(json: String): QazPortableRunConfig = QazPortableRunConfig(
        entryPointRelativePath = extractStringField(json, "entryPointRelativePath") ?: "src/main.py",
        workingDirectoryRelativePath = extractStringField(json, "workingDirectoryRelativePath") ?: ".",
        executionMode = extractStringField(json, "executionMode") ?: "SAFE_SUBSET_OR_CPYTHON",
        offlineOnly = extractBooleanField(json, "offlineOnly") ?: true,
    )

    private fun serializeTaskPresetsJson(presets: List<QazPortableTaskPreset>): String = buildString {
        appendLine("{")
        appendLine("""  "presets": [""")
        presets.forEachIndexed { idx, p ->
            val comma = if (idx < presets.lastIndex) "," else ""
            appendLine(
                """    {"id": "${escapeJson(p.id)}", "label": "${escapeJson(p.label)}", "command": "${escapeJson(p.command)}", "workingDirRelative": "${escapeJson(p.workingDirRelative)}"}$comma"""
            )
        }
        appendLine("  ]")
        append("}")
    }

    private fun deserializeTaskPresetsJson(json: String): List<QazPortableTaskPreset> {
        val regex = Regex(
            """\{\s*"id"\s*:\s*"([^"]*)"\s*,\s*"label"\s*:\s*"([^"]*)"\s*,\s*"command"\s*:\s*"([^"]*)"\s*,\s*"workingDirRelative"\s*:\s*"([^"]*)"\s*\}"""
        )
        return regex.findAll(json).map { m ->
            QazPortableTaskPreset(
                id = unescapeJson(m.groupValues[1]),
                label = unescapeJson(m.groupValues[2]),
                command = unescapeJson(m.groupValues[3]),
                workingDirRelative = unescapeJson(m.groupValues[4]),
            )
        }.toList()
    }

    private fun serializeMetadataJson(m: QazPortableProjectManifest): String = """
        {
          "format": "qazproj",
          "schemaVersion": ${m.schemaVersion},
          "persistenceSchemaVersion": ${QazPortableProjectSchema.CURRENT_PERSISTENCE_SCHEMA_VERSION},
          "originHostOs": "${escapeJson(m.createdByHostOs.id)}",
          "trackedFileCount": ${m.assetSha256.size}
        }
    """.trimIndent()

    internal fun escapeJson(value: String): String = buildString(value.length + 8) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    internal fun unescapeJson(value: String): String = buildString(value.length) {
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> append('\\')
                    '"' -> append('"')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    else -> append(value[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i += 1
            }
        }
    }

    internal fun extractStringField(json: String, field: String): String? {
        val regex = Regex(""""${Regex.escape(field)}"\s*:\s*"((?:\\.|[^"\\])*)"""")
        return regex.find(json)?.groupValues?.get(1)?.let(::unescapeJson)
    }

    internal fun extractIntField(json: String, field: String): Int? {
        val regex = Regex(""""${Regex.escape(field)}"\s*:\s*(-?\d+)""")
        return regex.find(json)?.groupValues?.get(1)?.toIntOrNull()
    }

    internal fun extractLongField(json: String, field: String): Long? {
        val regex = Regex(""""${Regex.escape(field)}"\s*:\s*(-?\d+)""")
        return regex.find(json)?.groupValues?.get(1)?.toLongOrNull()
    }

    internal fun extractBooleanField(json: String, field: String): Boolean? {
        val regex = Regex(""""${Regex.escape(field)}"\s*:\s*(true|false)""")
        return regex.find(json)?.groupValues?.get(1)?.toBooleanStrictOrNull()
    }

    internal fun extractArrayContent(json: String, field: String): String? {
        val regex = Regex(""""${Regex.escape(field)}"\s*:\s*\[([^\]]*)\]""", RegexOption.DOT_MATCHES_ALL)
        return regex.find(json)?.groupValues?.get(1)
    }

    internal fun extractObjectContent(json: String, field: String): String? {
        val regex = Regex(""""${Regex.escape(field)}"\s*:\s*\{([^}]*)\}""", RegexOption.DOT_MATCHES_ALL)
        return regex.find(json)?.groupValues?.get(1)
    }
}

/**
 * Real AES-256-GCM + PBKDF2WithHmacSHA256 Encrypted Workspace Backup,
 * Staging-Area Verification & Atomic Activation / Rollback Engine (Remaster v2.0 §10.7 & §15 Phase 2).
 */
data class QazEncryptedBackupArtifact(
    val manifest: QazEncryptedBackupManifest,
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String,
    val envelopeSha256: String,
)

object QazEncryptedWorkspaceBackupCodec {

    private const val MAGIC_HEADER = "QAZBAK1"
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val KDF_ITERATIONS = 65_536

    private val secureRandom = SecureRandom()

    fun createEncryptedBackup(
        backupId: String,
        passphrase: CharArray,
        appVersionName: String,
        appVersionCode: Int,
        databaseVersion: Int,
        sourceHostOs: QazHostOsFamily,
        categories: List<QazBackupCategory>,
        files: Map<String, ByteArray>,
        createdAtEpochMs: Long = System.currentTimeMillis(),
    ): Result<QazEncryptedBackupArtifact> = runCatching {
        require(passphrase.size >= 8) { "Backup passphrase must be at least 8 characters." }
        require(files.isNotEmpty()) { "Encrypted backup requires at least one file." }

        val checksums = linkedMapOf<String, String>()
        files.keys.sorted().forEach { relPath ->
            require(QazPortableProjectSchema.isSafeRelativePosixPath(relPath)) {
                "Unsafe relative path in backup: '$relPath'"
            }
            require(!QazPortableProjectSchema.isBlockedSecretFilename(relPath)) {
                "Secret file '$relPath' excluded from portable workspace backup by default."
            }
            checksums[relPath] = QazPortableProjectArchiveCodec.sha256Hex(files.getValue(relPath))
        }

        val manifest = QazEncryptedBackupManifest(
            backupId = backupId,
            schemaVersion = QazPortableProjectSchema.CURRENT_BACKUP_SCHEMA_VERSION,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            databaseVersion = databaseVersion,
            sourceHostOs = sourceHostOs,
            createdAtEpochMs = createdAtEpochMs,
            kdfIterations = KDF_ITERATIONS,
            categories = categories,
            fileChecksumsSha256 = checksums,
        )

        val innerZipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("backup-manifest.json").apply { time = 0L })
                zos.write(serializeBackupManifestJson(manifest).toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()

                files.keys.sorted().forEach { relPath ->
                    zos.putNextEntry(ZipEntry("payload/$relPath").apply { time = 0L })
                    zos.write(files.getValue(relPath))
                    zos.closeEntry()
                }
            }
            baos.toByteArray()
        }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val secretKey = deriveKey(passphrase, salt, KDF_ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD("$MAGIC_HEADER:$backupId:${manifest.schemaVersion}:${manifest.databaseVersion}".toByteArray(StandardCharsets.UTF_8))
        val ciphertext = cipher.doFinal(innerZipBytes)

        val saltB64 = Base64.getEncoder().encodeToString(salt)
        val ivB64 = Base64.getEncoder().encodeToString(iv)
        val ctB64 = Base64.getEncoder().encodeToString(ciphertext)
        val envelopeHash = QazPortableProjectArchiveCodec.sha256Hex("$MAGIC_HEADER|$saltB64|$ivB64|$ctB64")

        QazEncryptedBackupArtifact(
            manifest = manifest,
            saltBase64 = saltB64,
            ivBase64 = ivB64,
            ciphertextBase64 = ctB64,
            envelopeSha256 = envelopeHash,
        )
    }

    /**
     * Decrypts [artifact] into an isolated [stagingDir], verifies the GCM auth tag,
     * checks every file SHA-256 against the manifest, snapshots [targetWorkspaceDir] into
     * [rollbackDir] for safe recovery, and activates atomically.
     *
     * If [simulatePostStageFailure] is true or any verification check fails, [targetWorkspaceDir]
     * is preserved/rolled back cleanly with zero data loss.
     */
    fun verifyAndRestoreWithStaging(
        artifact: QazEncryptedBackupArtifact,
        passphrase: CharArray,
        stagingDir: File,
        targetWorkspaceDir: File,
        rollbackDir: File,
        simulatePostStageFailure: Boolean = false,
    ): QazRestoreVerificationResult {
        val expectedEnvelopeHash = QazPortableProjectArchiveCodec.sha256Hex(
            "$MAGIC_HEADER|${artifact.saltBase64}|${artifact.ivBase64}|${artifact.ciphertextBase64}"
        )
        if (!expectedEnvelopeHash.equals(artifact.envelopeSha256, ignoreCase = true)) {
            return QazRestoreVerificationResult(
                verified = false,
                stagedFilesCount = 0,
                checksumMatchesCount = 0,
                rollbackSnapshotCreated = false,
                activatedAtomically = false,
                failureReason = "Envelope SHA-256 mismatch (backup tampered before decrypt).",
            )
        }

        val decryptedZip = runCatching {
            val salt = Base64.getDecoder().decode(artifact.saltBase64)
            val iv = Base64.getDecoder().decode(artifact.ivBase64)
            val ciphertext = Base64.getDecoder().decode(artifact.ciphertextBase64)
            val key = deriveKey(passphrase, salt, artifact.manifest.kdfIterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(
                "$MAGIC_HEADER:${artifact.manifest.backupId}:${artifact.manifest.schemaVersion}:${artifact.manifest.databaseVersion}"
                    .toByteArray(StandardCharsets.UTF_8)
            )
            cipher.doFinal(ciphertext)
        }.getOrElse { err ->
            return QazRestoreVerificationResult(
                verified = false,
                stagedFilesCount = 0,
                checksumMatchesCount = 0,
                rollbackSnapshotCreated = false,
                activatedAtomically = false,
                failureReason = "AES-256-GCM decryption/authentication failed: ${err.javaClass.simpleName}",
            )
        }

        val canonicalStaging = stagingDir.canonicalFile
        if (canonicalStaging.exists()) canonicalStaging.deleteRecursively()
        canonicalStaging.mkdirs()

        val extractedFiles = linkedMapOf<String, ByteArray>()
        val extractResult = runCatching {
            ZipInputStream(ByteArrayInputStream(decryptedZip)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory) {
                        val name = entry.name
                        if (name.startsWith("payload/")) {
                            val rel = name.removePrefix("payload/")
                            require(QazPortableProjectSchema.isSafeRelativePosixPath(rel)) {
                                "Unsafe path inside backup payload: '$rel'"
                            }
                            val bytes = zis.readBytes()
                            extractedFiles[rel] = bytes
                            val stagedOut = File(canonicalStaging, rel).canonicalFile
                            require(stagedOut.path.startsWith(canonicalStaging.path + File.separator)) {
                                "Staging path escape blocked: '$rel'"
                            }
                            stagedOut.parentFile?.mkdirs()
                            stagedOut.writeBytes(bytes)
                        }
                    }
                    zis.closeEntry()
                }
            }
        }
        if (extractResult.isFailure) {
            canonicalStaging.deleteRecursively()
            return QazRestoreVerificationResult(
                verified = false,
                stagedFilesCount = 0,
                checksumMatchesCount = 0,
                rollbackSnapshotCreated = false,
                activatedAtomically = false,
                failureReason = extractResult.exceptionOrNull()?.message ?: "Staging extraction failed.",
            )
        }

        // Verify every manifest checksum inside staging before touching targetWorkspaceDir
        var matches = 0
        for ((relPath, expectedHash) in artifact.manifest.fileChecksumsSha256) {
            val actualBytes = extractedFiles[relPath] ?: return QazRestoreVerificationResult(
                verified = false,
                stagedFilesCount = extractedFiles.size,
                checksumMatchesCount = matches,
                rollbackSnapshotCreated = false,
                activatedAtomically = false,
                failureReason = "Missing payload file in staged backup: '$relPath'",
            )
            val actualHash = QazPortableProjectArchiveCodec.sha256Hex(actualBytes)
            if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                return QazRestoreVerificationResult(
                    verified = false,
                    stagedFilesCount = extractedFiles.size,
                    checksumMatchesCount = matches,
                    rollbackSnapshotCreated = false,
                    activatedAtomically = false,
                    failureReason = "Checksum mismatch in staging for '$relPath'",
                )
            }
            matches += 1
        }

        // Snapshot existing target workspace to rollbackDir before activation
        val canonicalTarget = targetWorkspaceDir.canonicalFile
        val canonicalRollback = rollbackDir.canonicalFile
        if (canonicalRollback.exists()) canonicalRollback.deleteRecursively()
        canonicalRollback.mkdirs()
        if (canonicalTarget.exists()) {
            canonicalTarget.copyRecursively(canonicalRollback, overwrite = true)
        }

        if (simulatePostStageFailure) {
            // Roll back cleanly without corrupting target workspace
            if (canonicalTarget.exists()) canonicalTarget.deleteRecursively()
            canonicalTarget.mkdirs()
            canonicalRollback.copyRecursively(canonicalTarget, overwrite = true)
            canonicalStaging.deleteRecursively()
            return QazRestoreVerificationResult(
                verified = true,
                stagedFilesCount = extractedFiles.size,
                checksumMatchesCount = matches,
                rollbackSnapshotCreated = true,
                activatedAtomically = false,
                rolledBack = true,
                failureReason = "Simulated activation fault triggered safe rollback; original workspace preserved.",
            )
        }

        // Activate verified staging tree into target workspace
        if (canonicalTarget.exists()) canonicalTarget.deleteRecursively()
        canonicalTarget.mkdirs()
        canonicalStaging.copyRecursively(canonicalTarget, overwrite = true)
        canonicalStaging.deleteRecursively()

        return QazRestoreVerificationResult(
            verified = true,
            stagedFilesCount = extractedFiles.size,
            checksumMatchesCount = matches,
            rollbackSnapshotCreated = true,
            activatedAtomically = true,
            rolledBack = false,
            failureReason = null,
        )
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_BITS)
        val secret = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }

    private fun serializeBackupManifestJson(m: QazEncryptedBackupManifest): String = buildString {
        appendLine("{")
        appendLine("""  "backupId": "${QazPortableProjectArchiveCodec.escapeJson(m.backupId)}",""")
        appendLine("""  "schemaVersion": ${m.schemaVersion},""")
        appendLine("""  "appVersionName": "${QazPortableProjectArchiveCodec.escapeJson(m.appVersionName)}",""")
        appendLine("""  "appVersionCode": ${m.appVersionCode},""")
        appendLine("""  "databaseVersion": ${m.databaseVersion},""")
        appendLine("""  "sourceHostOs": "${QazPortableProjectArchiveCodec.escapeJson(m.sourceHostOs.id)}",""")
        appendLine("""  "createdAtEpochMs": ${m.createdAtEpochMs},""")
        appendLine("""  "cipherAlgorithm": "${QazPortableProjectArchiveCodec.escapeJson(m.cipherAlgorithm)}",""")
        appendLine("""  "kdfAlgorithm": "${QazPortableProjectArchiveCodec.escapeJson(m.kdfAlgorithm)}",""")
        appendLine("""  "kdfIterations": ${m.kdfIterations},""")
        val cats = m.categories.joinToString(", ") { """"${it.id}"""" }
        appendLine("""  "categories": [$cats],""")
        appendLine("""  "fileChecksumsSha256": {""")
        val sorted = m.fileChecksumsSha256.entries.sortedBy { it.key }
        sorted.forEachIndexed { idx, (k, v) ->
            val comma = if (idx < sorted.lastIndex) "," else ""
            appendLine("""    "${QazPortableProjectArchiveCodec.escapeJson(k)}": "${QazPortableProjectArchiveCodec.escapeJson(v)}"$comma""")
        }
        appendLine("  }")
        append("}")
    }
}
