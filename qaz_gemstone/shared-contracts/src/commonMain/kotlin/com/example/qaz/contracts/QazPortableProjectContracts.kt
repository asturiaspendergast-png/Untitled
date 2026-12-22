package com.example.qaz.contracts

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 2 (`RV2.02`):
 * Portable `.qazproj` Workspace Format, Cross-Platform Persistence Contracts,
 * Forward-Only Schema Migration Plan, and Encrypted Backup/Restore Metadata.
 *
 * Strictly Android-free (`commonMain` in `:shared-contracts`) so Android (`:app`),
 * Windows 11, and Linux Desktop (`:desktop-app`) share one portable project contract.
 */

data class QazPortableToolchainSpec(
    val pythonBaseline: String = "3.12",
    val kotlinJvmTarget: String = "11",
    val preferredShellProfile: String = "auto",
)

data class QazPortablePackageRequirement(
    val name: String,
    val versionConstraint: String,
    val optional: Boolean = false,
)

data class QazPortableRunConfig(
    val entryPointRelativePath: String = "src/main.py",
    val workingDirectoryRelativePath: String = ".",
    val executionMode: String = "SAFE_SUBSET_OR_CPYTHON",
    val offlineOnly: Boolean = true,
)

data class QazPortableTaskPreset(
    val id: String,
    val label: String,
    val command: String,
    val workingDirRelative: String = ".",
)

data class QazPortableProjectManifest(
    val schemaVersion: Int = QazPortableProjectSchema.CURRENT_SCHEMA_VERSION,
    val projectId: String,
    val name: String,
    val description: String,
    val createdByHostOs: QazHostOsFamily,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val toolchains: QazPortableToolchainSpec = QazPortableToolchainSpec(),
    val packageRequirements: List<QazPortablePackageRequirement> = emptyList(),
    val capabilityRequirements: List<String> = listOf("offline_workspace"),
    val assetSha256: Map<String, String> = emptyMap(),
)

data class QazPortableProjectBundle(
    val manifest: QazPortableProjectManifest,
    val runConfig: QazPortableRunConfig = QazPortableRunConfig(),
    val taskPresets: List<QazPortableTaskPreset> = emptyList(),
    /**
     * Relative POSIX file paths (e.g. `README.md`, `src/main.py`, `pyproject.toml`)
     * mapped to UTF-8 text content. Never contains absolute paths or secrets.
     */
    val files: Map<String, String>,
)

data class QazPortableValidationIssue(
    val code: String,
    val severity: String,
    val path: String,
    val message: String,
)

data class QazPortableValidationResult(
    val valid: Boolean,
    val issues: List<QazPortableValidationIssue>,
) {
    val summary: String
        get() = if (valid) {
            "PASS (0 portable schema, path-leak, or secret-leak issues)"
        } else {
            "FAIL (${issues.size} issue(s): ${issues.joinToString("; ") { "${it.code}@${it.path}" }})"
        }
}

enum class QazBackupCategory(val id: String, val displayName: String) {
    PROJECTS("projects", "Portable .qazproj Projects"),
    SETTINGS("settings", "Workspace Settings"),
    PERSONA_CONFIG("persona_config", "Persona Metadata"),
    DATABASE_METADATA("database_metadata", "Schema & Migration Metadata"),
}

data class QazEncryptedBackupManifest(
    val backupId: String,
    val schemaVersion: Int = QazPortableProjectSchema.CURRENT_BACKUP_SCHEMA_VERSION,
    val appVersionName: String,
    val appVersionCode: Int,
    val databaseVersion: Int,
    val sourceHostOs: QazHostOsFamily,
    val createdAtEpochMs: Long,
    val cipherAlgorithm: String = "AES/GCM/NoPadding",
    val kdfAlgorithm: String = "PBKDF2WithHmacSHA256",
    val kdfIterations: Int = 65_536,
    val categories: List<QazBackupCategory>,
    val fileChecksumsSha256: Map<String, String>,
)

data class QazRestoreVerificationResult(
    val verified: Boolean,
    val stagedFilesCount: Int,
    val checksumMatchesCount: Int,
    val rollbackSnapshotCreated: Boolean,
    val activatedAtomically: Boolean,
    val rolledBack: Boolean = false,
    val failureReason: String? = null,
)

data class QazSchemaMigrationStep(
    val fromVersion: Int,
    val toVersion: Int,
    val destructiveAllowed: Boolean = false,
    val summary: String,
)

data class QazPersistenceAdapterReport(
    val hostOs: QazHostOsFamily,
    val adapterKind: String,
    val schemaVersion: Int,
    val forwardOnlyMigrations: List<QazSchemaMigrationStep>,
    val workspaceRootPath: String,
    val l4PythonStoragePath: String,
    val storageIntegrityPassed: Boolean,
    val storedProjectCount: Int,
)

/**
 * Shared persistence boundary implemented by Android (`QazAndroidWorkspacePersistenceAdapter`
 * wrapping Room v2 + app-private/SAF workspace) and Desktop (`QazDesktopWorkspacePersistenceAdapter`
 * rooted in Windows Known Folders or Linux XDG directories).
 */
interface QazPortableWorkspaceStore {
    fun hostOs(): QazHostOsFamily
    fun describePersistenceAdapter(): QazPersistenceAdapterReport
    fun listProjectIds(): List<String>
    fun saveProject(bundle: QazPortableProjectBundle): Result<QazPortableProjectManifest>
    fun loadProject(projectId: String): Result<QazPortableProjectBundle>
    fun deleteProject(projectId: String): Boolean
}

object QazPortableProjectSchema {
    const val CURRENT_SCHEMA_VERSION: Int = 1
    const val CURRENT_BACKUP_SCHEMA_VERSION: Int = 1
    const val CURRENT_PERSISTENCE_SCHEMA_VERSION: Int = 2

    val FORWARD_ONLY_MIGRATIONS: List<QazSchemaMigrationStep> = listOf(
        QazSchemaMigrationStep(
            fromVersion = 1,
            toVersion = 2,
            destructiveAllowed = false,
            summary = "Add persistent desktop app placements and portable project index with zero destructive fallback (mirrors Android Room MIGRATION_1_2).",
        ),
    )

    val REQUIRED_CANONICAL_FILES: Set<String> = setOf(
        "qaz-project.json",
        "README.md",
        "pyproject.toml",
        "requirements.lock",
        ".qaz/run-config.json",
        ".qaz/task-presets.json",
        ".qaz/metadata.json",
    )

    val CANONICAL_DIRECTORIES: List<String> = listOf(
        "src",
        "tests",
        "notebooks",
        "assets",
        "persona",
        ".qaz",
        "exports",
    )

    private val ABSOLUTE_PATH_PATTERNS: List<Regex> = listOf(
        Regex("""/data/user/\d+/"""),
        Regex("""/data/data/"""),
        Regex("""/storage/emulated/\d+/"""),
        Regex("""/home/[A-Za-z0-9._-]+/"""),
        Regex("""/Users/[A-Za-z0-9._-]+/"""),
        Regex("""(?i)[A-Z]:\\Users\\"""),
        Regex("""(?i)[A-Z]:\\AppData\\"""),
        Regex("""(?i)%USERPROFILE%\\"""),
    )

    private val SECRET_CONTENT_PATTERNS: List<Regex> = listOf(
        Regex("""-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----"""),
        Regex("""AIza[0-9A-Za-z\-_]{20,}"""),
        Regex("""sk-[A-Za-z0-9]{20,}"""),
        Regex("""ghp_[A-Za-z0-9]{20,}"""),
        Regex("""xox[baprs]-[A-Za-z0-9\-]{10,}"""),
        Regex("""(?im)^(?:API_KEY|SECRET_KEY|AWS_SECRET_ACCESS_KEY|SYNC_MASTER_KEY)\s*=\s*\S{8,}"""),
    )

    private val BLOCKED_SECRET_FILENAMES: Set<String> = setOf(
        ".env",
        ".env.local",
        "id_rsa",
        "id_ed25519",
        "secrets.json",
        "credentials.json",
    )

    private val BLOCKED_SECRET_EXTENSIONS: Set<String> = setOf(
        ".pem",
        ".p12",
        ".pfx",
        ".keystore",
        ".jks",
    )

    fun isSafeRelativePosixPath(path: String): Boolean {
        if (path.isBlank()) return false
        if (path.startsWith("/") || path.startsWith("\\")) return false
        if (path.contains("\\")) return false
        if (path.contains('\u0000')) return false
        if (Regex("""^[A-Za-z]:""").containsMatchIn(path)) return false
        val segments = path.split("/")
        if (segments.any { it.isEmpty() || it == "." || it == ".." }) return false
        return true
    }

    fun containsAbsoluteHostPath(text: String): Boolean =
        ABSOLUTE_PATH_PATTERNS.any { it.containsMatchIn(text) }

    fun containsPotentialSecret(text: String): Boolean =
        SECRET_CONTENT_PATTERNS.any { it.containsMatchIn(text) }

    fun isBlockedSecretFilename(relativePath: String): Boolean {
        val fileName = relativePath.substringAfterLast('/').lowercase()
        if (fileName in BLOCKED_SECRET_FILENAMES) return true
        return BLOCKED_SECRET_EXTENSIONS.any { fileName.endsWith(it) }
    }

    fun validateBundle(bundle: QazPortableProjectBundle): QazPortableValidationResult {
        val issues = mutableListOf<QazPortableValidationIssue>()
        val m = bundle.manifest

        if (m.schemaVersion != CURRENT_SCHEMA_VERSION) {
            issues += QazPortableValidationIssue(
                code = "SCHEMA_VERSION_UNSUPPORTED",
                severity = "ERROR",
                path = "qaz-project.json",
                message = "Unsupported schemaVersion=${m.schemaVersion}; expected $CURRENT_SCHEMA_VERSION.",
            )
        }
        if (!Regex("""^[a-z0-9][a-z0-9._-]{2,63}$""").matches(m.projectId)) {
            issues += QazPortableValidationIssue(
                code = "INVALID_PROJECT_ID",
                severity = "ERROR",
                path = "qaz-project.json",
                message = "projectId '${m.projectId}' must be lowercase alphanumeric/._- (3-64 chars).",
            )
        }
        if (m.name.isBlank()) {
            issues += QazPortableValidationIssue(
                code = "EMPTY_PROJECT_NAME",
                severity = "ERROR",
                path = "qaz-project.json",
                message = "Project name must not be blank.",
            )
        }
        if (containsAbsoluteHostPath(m.description) || containsAbsoluteHostPath(m.name)) {
            issues += QazPortableValidationIssue(
                code = "ABSOLUTE_PATH_LEAK",
                severity = "ERROR",
                path = "qaz-project.json",
                message = "Manifest metadata contains machine-specific absolute host path.",
            )
        }
        if (!isSafeRelativePosixPath(bundle.runConfig.entryPointRelativePath)) {
            issues += QazPortableValidationIssue(
                code = "UNSAFE_ENTRYPOINT_PATH",
                severity = "ERROR",
                path = ".qaz/run-config.json",
                message = "Run config entryPoint '${bundle.runConfig.entryPointRelativePath}' is not a safe relative POSIX path.",
            )
        }
        if (bundle.files.isEmpty()) {
            issues += QazPortableValidationIssue(
                code = "EMPTY_PROJECT_FILES",
                severity = "ERROR",
                path = ".",
                message = "Portable project bundle must contain at least one source or documentation file.",
            )
        }

        bundle.files.forEach { (relPath, content) ->
            if (!isSafeRelativePosixPath(relPath)) {
                issues += QazPortableValidationIssue(
                    code = "PATH_TRAVERSAL_OR_ABSOLUTE",
                    severity = "ERROR",
                    path = relPath,
                    message = "Entry path '$relPath' violates relative POSIX path safety.",
                )
            }
            if (isBlockedSecretFilename(relPath)) {
                issues += QazPortableValidationIssue(
                    code = "SECRET_FILE_BLOCKED",
                    severity = "ERROR",
                    path = relPath,
                    message = "Secret/credential filename '$relPath' is prohibited inside portable .qazproj archives.",
                )
            }
            if (containsAbsoluteHostPath(content)) {
                issues += QazPortableValidationIssue(
                    code = "ABSOLUTE_PATH_LEAK",
                    severity = "ERROR",
                    path = relPath,
                    message = "File '$relPath' embeds a machine-specific absolute host path.",
                )
            }
            if (containsPotentialSecret(content)) {
                issues += QazPortableValidationIssue(
                    code = "SECRET_CONTENT_LEAK",
                    severity = "ERROR",
                    path = relPath,
                    message = "File '$relPath' contains an unredacted API key or private key material.",
                )
            }
        }

        return QazPortableValidationResult(
            valid = issues.isEmpty(),
            issues = issues,
        )
    }

    /**
     * Generates a clean starter `.qazproj` sample bundle conforming strictly to Remaster v2.0 §11.2.
     */
    fun createStarterProject(
        projectId: String = "qaz-starter-cyberdeck",
        name: String = "QAZ Starter Cyberdeck",
        sourceHostOs: QazHostOsFamily = QazHostOsFamily.ANDROID,
        nowEpochMs: Long = 1_765_880_000_000L,
    ): QazPortableProjectBundle {
        val manifest = QazPortableProjectManifest(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            projectId = projectId,
            name = name,
            description = "Portable cross-platform QAZ GEMSTONE workspace sample with zero host-path leakage.",
            createdByHostOs = sourceHostOs,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs,
            toolchains = QazPortableToolchainSpec(
                pythonBaseline = "3.12",
                kotlinJvmTarget = "11",
                preferredShellProfile = "auto",
            ),
            packageRequirements = listOf(
                QazPortablePackageRequirement("sympy", ">=1.13,<2.0", optional = true),
                QazPortablePackageRequirement("numpy", ">=1.26,<3.0", optional = true),
            ),
            capabilityRequirements = listOf("offline_workspace", "portable_qazproj_v1"),
        )
        val runConfig = QazPortableRunConfig(
            entryPointRelativePath = "src/main.py",
            workingDirectoryRelativePath = ".",
            executionMode = "SAFE_SUBSET_OR_CPYTHON",
            offlineOnly = true,
        )
        val taskPresets = listOf(
            QazPortableTaskPreset(
                id = "run_main",
                label = "Run Starter Script",
                command = "python src/main.py",
                workingDirRelative = ".",
            ),
            QazPortableTaskPreset(
                id = "run_tests",
                label = "Run Portable Tests",
                command = "python tests/test_smoke.py",
                workingDirRelative = ".",
            ),
        )
        val files = linkedMapOf(
            "README.md" to "# $name\n\nPortable `.qazproj` workspace created on ${sourceHostOs.displayLabel}.\n",
            "pyproject.toml" to """
                [project]
                name = "$projectId"
                version = "0.1.0"
                requires-python = ">=3.12"
            """.trimIndent() + "\n",
            "requirements.lock" to "# Pinned lockfile managed per target OS/ABI in Phase 4\n",
            "src/main.py" to "def greet(target='QAZ'):\n    return f'Hello from portable workspace, {target}!'\n\nif __name__ == '__main__':\n    print(greet())\n",
            "tests/test_smoke.py" to "from src.main import greet\nassert 'QAZ' in greet('QAZ')\n",
            "notebooks/notes.md" to "# Portable Notebook Scratchpad\n\nReady for Phase 9 .ipynb execution.\n",
            "assets/manifest.txt" to "portable-assets-placeholder=true\n",
            "exports/.gitkeep" to "",
        )
        return QazPortableProjectBundle(
            manifest = manifest,
            runConfig = runConfig,
            taskPresets = taskPresets,
            files = files,
        )
    }
}
