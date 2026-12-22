package com.example.qaz.companion

import android.content.Context
import com.example.qaz.core.QazUntrustedInputGuard
import org.json.JSONObject

enum class StarterPinStatus(val label: String) {
    PINNED_READY("Pinned (40-char SHA + SHA-256)"),
    UNPINNED_DRAFT("Pin Required (Draft / Fail-Closed)"),
    INVALID_PIN("Invalid Pin (Download Disabled)"),
}

data class StarterModelEntry(
    val id: String,
    val displayName: String,
    val tier: String,
    val repository: String,
    val repositoryUrl: String,
    val revision: String,
    val filename: String,
    val sha256: String,
    val exactSizeBytes: Long?,
    val approxSizeBytes: Long,
    val quantization: String,
    val license: String,
    val licenseUrl: String,
    val architecture: String,
    val promptTemplateKey: String,
    val deviceDefaultContext: Int,
    val modelCardMaxContext: Int,
    val notes: String,
    val attributionNote: String,
    val pinStatus: StarterPinStatus,
    val isDownloadEnabled: Boolean,
    val pinValidationReason: String?,
    val resolvedDownloadUrl: String?,
) {
    val effectiveSizeBytes: Long
        get() = exactSizeBytes?.takeIf { it > 0L } ?: approxSizeBytes.coerceAtLeast(0L)

    val isCommunityQuantization: Boolean
        get() = repository.startsWith("tensorblock/", ignoreCase = true) ||
            notes.contains("Community quantization", ignoreCase = true)

    val isRecommendedFirstInstall: Boolean
        get() = id.contains("smollm2", ignoreCase = true) ||
            tier.contains("Recommended first install", ignoreCase = true)
}

data class StarterCatalogLoadResult(
    val schemaVersion: Int,
    val catalogStatus: String,
    val lastResearchedUtcDate: String,
    val securityRule: String,
    val models: List<StarterModelEntry>,
    val loadError: String? = null,
) {
    val hasAnyDownloadableModel: Boolean
        get() = models.any { it.isDownloadEnabled }
}

/**
 * Bundled, fail-closed starter model catalog parser and URL/pin validator (Roadmap 067-070, 075).
 * Only approved Hugging Face repository + immutable 40-char commit SHA + 64-hex SHA-256 + exact byte size
 * rows can yield a download URL; placeholders, branch names (`main`/`master`/`HEAD`), and bad hashes are rejected.
 */
object StarterModelCatalog {

    const val BUNDLED_ASSET_NAME = "qaz_starter_model_catalog.json"
    private const val HUGGINGFACE_HOST_PREFIX = "https://huggingface.co/"
    private val HEX_40_REGEX = Regex("^[0-9a-fA-F]{40}$")
    private val HEX_64_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val SAFE_REPO_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val SAFE_FILENAME_REGEX = Regex("^[A-Za-z0-9._-]+\\.gguf$", RegexOption.IGNORE_CASE)
    private val DISALLOWED_BRANCH_REVISIONS = setOf("main", "master", "head", "latest", "default")

    fun loadBundled(context: Context): StarterCatalogLoadResult = runCatching {
        val raw = context.assets.open(BUNDLED_ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        parseJson(raw)
    }.getOrElse { err ->
        StarterCatalogLoadResult(
            schemaVersion = 0,
            catalogStatus = "LOAD_ERROR",
            lastResearchedUtcDate = "",
            securityRule = "Fail closed when catalog cannot be loaded.",
            models = emptyList(),
            loadError = "Unable to load bundled starter catalog: ${err.message ?: err.javaClass.simpleName}",
        )
    }

    fun parseJson(rawJson: String): StarterCatalogLoadResult = runCatching {
        QazUntrustedInputGuard.validateJsonDepthAndSize(
            raw = rawJson,
            maxBytes = 256 * 1024,
            maxDepth = 8,
        ).getOrThrow()
        val root = JSONObject(rawJson)
        val schema = root.optInt("catalog_schema", 0)
        require(schema == 1) { "Unsupported starter catalog_schema=$schema (expected 1)." }
        val catalogStatus = root.optString("catalog_status", "").trim()
        val lastDate = root.optString("last_researched_utc_date", "").trim()
        val securityRule = root.optString("security_rule", "").trim()
        val arr = root.optJSONArray("models") ?: error("Missing models array in starter catalog.")
        val catalogMarkedDraft = catalogStatus.contains("DRAFT", ignoreCase = true) ||
            catalogStatus.contains("NOT_DOWNLOADABLE", ignoreCase = true) ||
            catalogStatus.isBlank()

        val parsed = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(parseEntry(obj, catalogMarkedDraft))
            }
        }
        StarterCatalogLoadResult(
            schemaVersion = schema,
            catalogStatus = catalogStatus.ifBlank { "UNKNOWN" },
            lastResearchedUtcDate = lastDate,
            securityRule = securityRule,
            models = parsed,
        )
    }.getOrElse { err ->
        StarterCatalogLoadResult(
            schemaVersion = 0,
            catalogStatus = "PARSE_ERROR",
            lastResearchedUtcDate = "",
            securityRule = "Fail closed on catalog parse failure.",
            models = emptyList(),
            loadError = err.message ?: "Invalid starter model catalog JSON.",
        )
    }

    fun isValidCommitRevision(revision: String): Boolean {
        val clean = revision.trim()
        if (clean.isEmpty()) return false
        if (clean.lowercase() in DISALLOWED_BRANCH_REVISIONS) return false
        if (clean.startsWith("PIN_REQUIRED", ignoreCase = true)) return false
        return HEX_40_REGEX.matches(clean)
    }

    fun isValidSha256(sha256: String): Boolean {
        val clean = sha256.trim()
        if (clean.startsWith("PIN_REQUIRED", ignoreCase = true)) return false
        return HEX_64_REGEX.matches(clean)
    }

    fun isValidRepositoryId(repo: String): Boolean {
        val clean = repo.trim()
        if (!SAFE_REPO_REGEX.matches(clean)) return false
        if (clean.contains("..")) return false
        return true
    }

    fun isValidModelFilename(filename: String): Boolean {
        val clean = filename.trim()
        if (!SAFE_FILENAME_REGEX.matches(clean)) return false
        if (clean.contains("..") || clean.contains("/") || clean.contains("\\")) return false
        if (QazUntrustedInputGuard.isProhibitedDynamicCodeFile(clean)) return false
        return true
    }

    /**
     * Constructs an HTTPS Hugging Face resolve URL strictly from catalog repository + 40-char commit SHA
     * + safe GGUF filename. Rejects user-entered URLs, branch names, traversal, or non-HTTPS schemes (Roadmap 068, 075).
     */
    fun constructPinnedDownloadUrl(
        repository: String,
        revision: String,
        filename: String,
    ): Result<String> = runCatching {
        val cleanRepo = repository.trim()
        val cleanRev = revision.trim().lowercase()
        val cleanFile = filename.trim()
        require(isValidRepositoryId(cleanRepo)) { "Invalid catalog repository identifier: $repository" }
        require(isValidCommitRevision(cleanRev)) { "Repository revision must be an immutable 40-char commit SHA (rejected '$revision')." }
        require(isValidModelFilename(cleanFile)) { "Invalid starter GGUF filename: $filename" }
        val url = "$HUGGINGFACE_HOST_PREFIX$cleanRepo/resolve/$cleanRev/$cleanFile?download=true"
        require(url.startsWith("https://huggingface.co/", ignoreCase = false)) { "Only HTTPS Hugging Face catalog URLs are allowed." }
        url
    }

    /**
     * Validates that an external download URL strictly matches the catalog-derived URL and never an arbitrary host/scheme.
     */
    fun verifyUrlMatchesEntry(entry: StarterModelEntry, candidateUrl: String): Boolean {
        val expected = entry.resolvedDownloadUrl ?: return false
        if (!candidateUrl.startsWith("https://", ignoreCase = false)) return false
        return candidateUrl == expected
    }

    private fun parseEntry(obj: JSONObject, catalogMarkedDraft: Boolean): StarterModelEntry {
        val id = obj.optString("id", "").trim().ifBlank { "unknown_model" }
        val displayName = obj.optString("display_name", id).trim()
        val tier = obj.optString("tier", "Starter").trim()
        val repo = obj.optString("repository", "").trim()
        val repoUrl = obj.optString("repository_url", "").trim()
        val revision = obj.optString("revision", "").trim()
        val filename = obj.optString("filename", "").trim()
        val sha256 = obj.optString("sha256", "").trim()
        val exactSize = if (obj.has("exact_size_bytes") && !obj.isNull("exact_size_bytes")) {
            obj.optLong("exact_size_bytes", -1L).takeIf { it > 0L }
        } else {
            null
        }
        val approxSize = obj.optLong("approx_size_bytes", exactSize ?: 0L).coerceAtLeast(0L)
        val quantization = obj.optString("quantization", "UNKNOWN").trim()
        val license = obj.optString("license", "UNKNOWN").trim()
        val licenseUrl = obj.optString("license_url", "").trim()
        val architecture = obj.optString("architecture", "").trim()
        val promptTemplateKey = obj.optString("prompt_template", "").trim()
        val deviceDefaultContext = obj.optInt("device_default_context", 2048).coerceIn(512, 8192)
        val modelCardMaxContext = obj.optInt("model_card_max_context", deviceDefaultContext).coerceAtLeast(deviceDefaultContext)
        val notes = obj.optString("notes", "").trim()

        val attributionNote = buildString {
            append("Repo: ").append(repo.ifBlank { "unspecified" })
            if (repo.startsWith("tensorblock/", ignoreCase = true) || notes.contains("TensorBlock", ignoreCase = true)) {
                append(" (TensorBlock community quantization)")
            } else if (repo.startsWith("microsoft/", ignoreCase = true)) {
                append(" (Official Microsoft release)")
            } else if (repo.startsWith("HuggingFaceTB/", ignoreCase = true)) {
                append(" (Official HuggingFaceTB release)")
            }
            append(" · License: ").append(license)
        }

        val revPlaceholder = revision.startsWith("PIN_REQUIRED", ignoreCase = true)
        val shaPlaceholder = sha256.startsWith("PIN_REQUIRED", ignoreCase = true)
        val expectedRepoUrl = if (isValidRepositoryId(repo)) "$HUGGINGFACE_HOST_PREFIX$repo" else null
        val repoUrlMatches = expectedRepoUrl != null && repoUrl == expectedRepoUrl

        val urlResult = if (!catalogMarkedDraft && isValidCommitRevision(revision) && isValidSha256(sha256) && exactSize != null && repoUrlMatches) {
            constructPinnedDownloadUrl(repo, revision, filename)
        } else {
            Result.failure(IllegalStateException("Catalog pin requirements not satisfied."))
        }

        val reason: String? = when {
            catalogMarkedDraft || revPlaceholder || shaPlaceholder ->
                "Download disabled (fail-closed): pinned immutable 40-char commit SHA, SHA-256 digest, and exact byte size are required in the release catalog."
            !isValidRepositoryId(repo) || !repoUrlMatches ->
                "Download disabled: unapproved or mismatched repository attribution ($repo)."
            !isValidModelFilename(filename) ->
                "Download disabled: unsafe or non-GGUF filename ($filename)."
            !isValidCommitRevision(revision) ->
                "Download disabled: revision '$revision' is not a pinned 40-character commit SHA (branch names like main are forbidden)."
            !isValidSha256(sha256) ->
                "Download disabled: missing or invalid 64-hex SHA-256 checksum."
            exactSize == null || exactSize <= 0L ->
                "Download disabled: exact_size_bytes must be pinned (> 0 bytes) before download verification can pass."
            urlResult.isFailure ->
                urlResult.exceptionOrNull()?.message ?: "Download disabled by catalog validation."
            else -> null
        }

        val pinStatus = when {
            reason == null -> StarterPinStatus.PINNED_READY
            catalogMarkedDraft || revPlaceholder || shaPlaceholder -> StarterPinStatus.UNPINNED_DRAFT
            else -> StarterPinStatus.INVALID_PIN
        }

        return StarterModelEntry(
            id = id,
            displayName = displayName,
            tier = tier,
            repository = repo,
            repositoryUrl = repoUrl,
            revision = revision,
            filename = filename,
            sha256 = sha256.lowercase(),
            exactSizeBytes = exactSize,
            approxSizeBytes = approxSize,
            quantization = quantization,
            license = license,
            licenseUrl = licenseUrl,
            architecture = architecture,
            promptTemplateKey = promptTemplateKey,
            deviceDefaultContext = deviceDefaultContext,
            modelCardMaxContext = modelCardMaxContext,
            notes = notes,
            attributionNote = attributionNote,
            pinStatus = pinStatus,
            isDownloadEnabled = pinStatus == StarterPinStatus.PINNED_READY,
            pinValidationReason = reason,
            resolvedDownloadUrl = urlResult.getOrNull(),
        )
    }
}
