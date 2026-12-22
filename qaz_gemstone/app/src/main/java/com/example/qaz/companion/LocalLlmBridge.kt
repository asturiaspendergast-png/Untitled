package com.example.qaz.companion

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.example.qaz.core.QazCorruptJsonRecovery
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.SafWorkspaceRepository
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.TelemetryFormatters
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.UUID

/**
 * Local Offline AI LLM Import Bridge for QAZ Companion.
 * - Imports user-supplied .gguf / .onnx / .tflite / .json / .bin files via Android SAF without hanging on multi-GB models.
 * - Validates binary headers (GGUF magic 0x46554747 + GGUF KV metadata, TFLite "TFL3", JSON rules/persona manifests).
 * - Uses full SHA-256 for <= 4 MB files and bounded 1 MB head + 256 KB tail sampled fingerprint for multi-GB models.
 * - Optionally probes or queries a user-run loopback HTTP inference daemon strictly on 127.0.0.1 / localhost.
 * - Never bundles an online LLM or makes cloud API calls.
 */
object LocalLlmBridge {

    private const val HEADER_INSPECT_BYTES = 262_144
    private const val JSON_MANIFEST_CAP_BYTES = 512 * 1024
    private const val HTTP_RESPONSE_CAP_BYTES = 256 * 1024
    private const val FULL_HASH_LIMIT_BYTES = 4L * 1024L * 1024L
    private const val SAMPLE_HEAD_BYTES = 1024 * 1024
    private const val SAMPLE_TAIL_BYTES = 262_144

    fun manifestFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "companion")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "llm_bridge.json")
    }

    fun chatFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "companion")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "companion_chat.json")
    }

    fun rulesCacheFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "companion")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "imported_rules.json")
    }

    /**
     * Pure testable header inspector for GGUF, GGML, TFLite, Task, LiteRT-LM, Safetensors, ONNX, PTE, BIN, and JSON manifests.
     */
    fun parseModelHeader(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String = "",
        nowMs: Long = System.currentTimeMillis(),
        isSampledFingerprint: Boolean = false,
    ): OfflineLlmManifest = OfflineModelInspector.inspectModelHeader(
        fileName = fileName,
        headerBytes = headerBytes,
        fileSizeBytes = fileSizeBytes,
        sha256 = sha256,
        safUri = safUri,
        nowMs = nowMs,
        isSampledFingerprint = isSampledFingerprint,
    )

    fun detectQuantizationTag(fileName: String): String? =
        OfflineModelInspector.detectQuantizationTag(fileName)

    /**
     * Non-hanging SAF model importer:
     * - Takes persistable URI permission when provider supports it.
     * - Queries OpenableColumns.SIZE upfront to avoid scanning multi-GB files byte-by-byte.
     * - Computes full SHA-256 up to 4 MB, or a fast sampled fingerprint (head 1 MB + size + tail 256 KB) above 4 MB.
     */
    fun importFromSafUri(context: Context, uri: Uri): Result<OfflineLlmManifest> = runCatching {
        val cr = context.contentResolver
        if (uri.scheme == "content") {
            runCatching {
                cr.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val hasPersistableGrant = if (uri.scheme == "content") {
            runCatching {
                cr.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
            }.getOrDefault(false)
        } else {
            true
        }

        var queriedName: String? = null
        var columnSize = -1L
        runCatching {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) queriedName = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) columnSize = c.getLong(sizeIdx)
                }
            }
        }
        val name = queriedName ?: SafWorkspaceRepository.resolveDisplayName(context, uri)
        val mimeType = runCatching { cr.getType(uri) }.getOrNull()
        val declaredSize = OfflineModelInspector.resolveContentLength(cr, uri, columnSize)
        val initialFormat = OfflineModelFormat.fromFileName(name)

        val digest = MessageDigest.getInstance("SHA-256")
        val headerCap = if (initialFormat == OfflineModelFormat.JSON_MANIFEST) JSON_MANIFEST_CAP_BYTES else HEADER_INSPECT_BYTES
        val headerBuf = ByteArray(headerCap)
        var headerLen = 0
        var bytesRead = 0L
        var sampledFingerprint = declaredSize > FULL_HASH_LIMIT_BYTES
        val hashLimit = if (sampledFingerprint) SAMPLE_HEAD_BYTES.toLong() else FULL_HASH_LIMIT_BYTES

        val chunk = ByteArray(16384)
        cr.openInputStream(uri)?.use { stream ->
            while (true) {
                val maxToRead = if (bytesRead >= hashLimit) {
                    0
                } else {
                    minOf(chunk.size.toLong(), hashLimit - bytesRead).toInt()
                }
                if (maxToRead <= 0) {
                    if (!sampledFingerprint) {
                        val extra = stream.read(chunk)
                        if (extra > 0) sampledFingerprint = true
                    }
                    break
                }
                val read = stream.read(chunk, 0, maxToRead)
                if (read <= 0) break
                if (headerLen < headerBuf.size) {
                    val copy = minOf(read, headerBuf.size - headerLen)
                    System.arraycopy(chunk, 0, headerBuf, headerLen, copy)
                    headerLen += copy
                }
                digest.update(chunk, 0, read)
                bytesRead += read
            }
        } ?: error("Unable to open selected model stream. Grant document access or re-select file.")

        val finalSize = if (declaredSize > 0L) maxOf(declaredSize, bytesRead) else bytesRead
        if (finalSize <= 0L || headerLen == 0) {
            error("Selected file \"$name\" appears empty or unreadable.")
        }

        if (sampledFingerprint) {
            val sizeBytes = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putLong(finalSize).array()
            digest.update(sizeBytes)
            runCatching {
                cr.openFileDescriptor(uri, "r")?.use { pfd ->
                    FileInputStream(pfd.fileDescriptor).use { fis ->
                        val ch = fis.channel
                        if (ch.size() > SAMPLE_TAIL_BYTES) {
                            val tailOffset = maxOf(0L, finalSize - SAMPLE_TAIL_BYTES)
                            ch.position(tailOffset)
                            val tailBuf = ByteArray(16384)
                            var remaining = SAMPLE_TAIL_BYTES
                            while (remaining > 0) {
                                val r = fis.read(tailBuf, 0, minOf(tailBuf.size, remaining))
                                if (r <= 0) break
                                digest.update(tailBuf, 0, r)
                                remaining -= r
                            }
                        }
                    }
                }
            }
        }

        val sha = digest.digest().joinToString("") { "%02x".format(it) }
        val headSlice = headerBuf.copyOf(headerLen)
        val sourceType = if (uri.scheme == "file") "WORKSPACE" else "SAF"
        val manifest = OfflineModelInspector.inspectModelHeader(
            fileName = name,
            headerBytes = headSlice,
            fileSizeBytes = finalSize,
            sha256 = sha,
            safUri = uri.toString(),
            isSampledFingerprint = sampledFingerprint,
            mimeType = mimeType,
            hasPersistableGrant = hasPersistableGrant,
            sourceType = sourceType,
            streamOpener = { runCatching { cr.openInputStream(uri) }.getOrNull() },
        )
        if (manifest.format == OfflineModelFormat.JSON_MANIFEST && manifest.isValidHeader) {
            runCatching {
                val jsonText = if (headerLen < headerCap) {
                    headSlice.toString(Charsets.UTF_8)
                } else {
                    cr.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: headSlice.toString(Charsets.UTF_8)
                }
                OfflineModelInspector.atomicWriteText(rulesCacheFile(context), jsonText)
            }
        } else {
            runCatching { rulesCacheFile(context).delete() }
        }
        saveManifest(context, manifest)
        OfflineModelInspector.upsertRegistry(context, manifest)
        manifest
    }

    /**
     * Scans QAZ isolated tiers for user-supplied local model artifacts across all supported formats
     * (.gguf, .ggml, .tflite, .task, .litertlm, .onnx, .safetensors, .pte, and model/persona .json),
     * prioritizing models/ folders and excluding internal QAZ bridge/companion files.
     */
    fun discoverWorkspaceModels(context: Context): List<String> {
        val home = QazTerminalHome.rootDir(context)
        if (!home.isDirectory) return emptyList()
        val excluded = setOf(
            "llm_bridge.json",
            "llm_registry.json",
            "companion_chat.json",
            "imported_rules.json",
            "custom_banner.json",
            "telemetry_history.json",
        )
        return home.walkTopDown()
            .filter { it.isFile && it.name !in excluded && !it.path.contains(".qazgit") && !it.path.contains("/companion/records") }
            .filter { file ->
                OfflineModelInspector.isOfflineModelFileName(file.name) ||
                    (file.parentFile?.name.equals("models", ignoreCase = true) &&
                        OfflineModelFormat.fromFileName(file.name) == OfflineModelFormat.JSON_MANIFEST)
            }
            .map { it.relativeTo(home).path }
            .sortedWith(compareByDescending<String> { it.contains("models/") }.thenBy { it })
            .take(32)
            .toList()
    }

    /**
     * Inspects a local file inside QAZ workspace (relative to qaz-home root) and registers it cleanly.
     */
    fun importFromWorkspaceFile(context: Context, relativePath: String): Result<OfflineLlmManifest> = runCatching {
        val home = QazTerminalHome.rootDir(context).canonicalFile
        val target = File(home, relativePath).canonicalFile
        require(target.path.startsWith(home.path + File.separator) && target.isFile) {
            "Workspace model not found: $relativePath"
        }
        importFromSafUri(context, Uri.fromFile(target)).getOrThrow()
    }

    /**
     * Generates and binds an editable Tier 3 offline JSON rule/persona starter pack for quick testing
     * without requiring internet access or an external 4GB GGUF download.
     */
    fun createStarterPersonaManifest(context: Context): Result<OfflineLlmManifest> = runCatching {
        val tier3 = QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val projectsDir = File(tier3, "projects").apply { mkdirs() }
        val file = File(projectsDir, "qaz_persona_starter.json")
        val starterJson = JSONObject().apply {
            put("name", "QAZ Neon Strategist v1")
            put("persona", "QAZ GEMSTONE Local Operations Specialist")
            put("architecture", "deterministic-json-rules")
            put("context_length", 4096)
            put("default_reply", "Local QAZ Strategist ready. Try asking about build checks, python sandbox, or network bridge diagnostics.")
            put(
                "rules",
                JSONArray()
                    .put(JSONObject().apply {
                        put("match", "build")
                        put("reply", "Run `qaz-rescue` to audit tier integrity, `python notebooks/hello_container.py` for Tier 4 tests, and edit specs in Tier 3.")
                    })
                    .put(JSONObject().apply {
                        put("match", "diagnose")
                        put("reply", "Run `qaz-net` and `qaz-stat` in Terminal to inspect active transport, DNS servers, memory headroom, and loopback ports.")
                    })
                    .put(JSONObject().apply {
                        put("match", "hello")
                        put("reply", "Neon Strategist active offline via Tier 3 JSON rules! Edit projects/qaz_persona_starter.json in Vim anytime.")
                    })
            )
        }.toString(2)
        atomicWriteText(file, starterJson)
        val bytes = starterJson.toByteArray(Charsets.UTF_8)
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        val manifest = OfflineModelInspector.inspectModelHeader(
            fileName = file.name,
            headerBytes = bytes,
            fileSizeBytes = bytes.size.toLong(),
            sha256 = sha,
            safUri = file.absolutePath,
            hasPersistableGrant = true,
            sourceType = "STARTER",
        )
        atomicWriteText(rulesCacheFile(context), starterJson)
        saveManifest(context, manifest)
        OfflineModelInspector.upsertRegistry(context, manifest)
        manifest
    }

    fun evaluateImportedJsonReply(
        context: Context,
        manifest: OfflineLlmManifest?,
        prompt: String,
        tierLabel: String = "L2 Shell",
        trackTitle: String = "SkullGems Idle",
        ptyCount: Int = 1,
        modelLabel: String = manifest?.modelDisplayName ?: manifest?.fileName ?: "Offline NPC",
    ): String? {
        if (manifest?.format != OfflineModelFormat.JSON_MANIFEST || !manifest.isValidHeader) return null
        val cache = rulesCacheFile(context)
        if (!cache.exists()) return null
        val tokens = mapOf(
            "tier" to tierLabel,
            "track" to trackTitle,
            "pty_count" to ptyCount.toString(),
            "model" to modelLabel,
        )
        return runCatching { evaluateJsonRulesText(cache.readText(), prompt, tokens) }.getOrNull()
    }

    /**
     * Pure evaluator for user-imported JSON offline rule/persona manifests.
     * Supports dynamic context token interpolation: {tier}, {track}, {pty_count}, {model}.
     */
    fun evaluateJsonRulesText(
        jsonText: String,
        prompt: String,
        contextTokens: Map<String, String> = emptyMap(),
    ): String? {
        val obj = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val normalized = prompt.lowercase()
        val rules = obj.optJSONArray("rules")
        if (rules != null) {
            for (i in 0 until rules.length()) {
                val rule = rules.optJSONObject(i) ?: continue
                val keyword = rule.optString("match", "").lowercase().trim()
                val reply = rule.optString("reply", "").trim()
                if (keyword.isNotEmpty() && reply.isNotEmpty() && normalized.contains(keyword)) {
                    return interpolateTokens(reply, contextTokens)
                }
            }
        }
        val defaultReply = obj.optString("default_reply", "").trim()
        return defaultReply.takeIf { it.isNotEmpty() }?.let { interpolateTokens(it, contextTokens) }
    }

    private fun interpolateTokens(template: String, tokens: Map<String, String>): String {
        if (tokens.isEmpty() || !template.contains('{')) return template
        var out = template
        tokens.forEach { (key, value) ->
            out = out.replace("{$key}", value)
        }
        return out
    }

    fun readCustomSystemPrompt(context: Context): String {
        val cache = rulesCacheFile(context)
        if (!cache.exists()) return ""
        return runCatching { JSONObject(cache.readText()).optString("system_prompt", "").trim() }.getOrDefault("")
    }

    fun appendCustomRule(
        context: Context,
        matchKeyword: String,
        replyText: String,
        customSystemPrompt: String = "",
    ): Result<OfflineLlmManifest> = runCatching {
        val cleanMatch = matchKeyword.trim()
        val cleanReply = replyText.trim()
        require(cleanMatch.isNotEmpty() && cleanReply.isNotEmpty()) {
            "Both a trigger keyword and QAZ reply text are required."
        }
        val tier3 = QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val projectsDir = File(tier3, "projects").apply { mkdirs() }
        val file = File(projectsDir, "qaz_persona_starter.json")
        if (!file.exists() && !rulesCacheFile(context).exists()) {
            createStarterPersonaManifest(context).getOrThrow()
        }
        val seedSource = when {
            file.exists() -> runCatching { file.readText() }.getOrNull()
            rulesCacheFile(context).exists() -> runCatching { rulesCacheFile(context).readText() }.getOrNull()
            else -> null
        }
        val rootObj = runCatching { JSONObject(seedSource.orEmpty()) }.getOrElse {
            JSONObject().apply {
                put("name", "QAZ Custom Persona")
                put("persona", "QAZ GEMSTONE Custom Rule Adapter")
                put("architecture", "deterministic-json-rules")
                put("context_length", 4096)
                put("default_reply", "Custom QAZ rule adapter loaded. Ask a matching keyword or probe 127.0.0.1.")
                put("rules", JSONArray())
            }
        }
        val rulesArr = rootObj.optJSONArray("rules") ?: JSONArray()
        val updatedArr = JSONArray()
        var replaced = false
        for (i in 0 until rulesArr.length()) {
            val item = rulesArr.optJSONObject(i) ?: continue
            if (item.optString("match", "").equals(cleanMatch, ignoreCase = true)) {
                updatedArr.put(JSONObject().apply {
                    put("match", cleanMatch)
                    put("reply", cleanReply)
                })
                replaced = true
            } else {
                updatedArr.put(item)
            }
        }
        if (!replaced) {
            updatedArr.put(JSONObject().apply {
                put("match", cleanMatch)
                put("reply", cleanReply)
            })
        }
        rootObj.put("rules", updatedArr)
        if (customSystemPrompt.isNotBlank()) {
            rootObj.put("system_prompt", customSystemPrompt.trim())
        }
        val serialized = rootObj.toString(2)
        atomicWriteText(file, serialized)
        atomicWriteText(rulesCacheFile(context), serialized)
        val bytes = serialized.toByteArray(Charsets.UTF_8)
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        val manifest = OfflineModelInspector.inspectModelHeader(
            fileName = file.name,
            headerBytes = bytes,
            fileSizeBytes = bytes.size.toLong(),
            sha256 = sha,
            safUri = file.absolutePath,
            hasPersistableGrant = true,
            sourceType = "STARTER",
        )
        saveManifest(context, manifest)
        OfflineModelInspector.upsertRegistry(context, manifest)
        manifest
    }

    fun isLoopbackUrl(rawUrl: String): Boolean = runCatching {
        val uri = URI(rawUrl.trim())
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        (scheme == "http" || scheme == "https") &&
            (host == "127.0.0.1" || host == "localhost" || host == "::1" || host == "[::1]")
    }.getOrDefault(false)

    fun probeLoopbackServer(serverUrl: String = "http://127.0.0.1:11434"): Result<String> = runCatching {
        if (!isLoopbackUrl(serverUrl)) {
            error("Loopback guard blocked \"$serverUrl\". Only local 127.0.0.1 / localhost runtimes are allowed.")
        }
        val cleanBase = serverUrl.trimEnd('/')
        val candidatePaths = listOf("/api/tags", "/v1/models", "/health")
        var lastError: String? = null
        for (path in candidatePaths) {
            val res = runCatching {
                val conn = (URL("$cleanBase$path").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 1500
                    readTimeout = 1500
                }
                try {
                    val code = conn.responseCode
                    if (code in 300..399) {
                        error("HTTP $code redirect blocked on $path")
                    }
                    val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                        ?.use { readBoundedUtf8(it, HTTP_RESPONSE_CAP_BYTES) }.orEmpty()
                    if (code in 200..299) {
                        "Loopback daemon reachable at $cleanBase$path (HTTP $code, ${body.length} B)."
                    } else {
                        error("HTTP $code on $path")
                    }
                } finally {
                    conn.disconnect()
                }
            }
            if (res.isSuccess) return@runCatching res.getOrThrow()
            lastError = res.exceptionOrNull()?.message
        }
        error("No local daemon listening on $cleanBase (${lastError ?: "connection refused"}). Running in deterministic NPC mode.")
    }

    fun queryLoopbackServer(
        serverUrl: String,
        prompt: String,
        modelName: String?,
        systemContext: String? = null,
    ): Result<String> = queryLoopbackDriver(
        serverUrl = serverUrl,
        prompt = prompt,
        modelName = modelName,
        systemContext = systemContext,
    ).map { it.replyText }

    /**
     * Multi-protocol offline loopback inference driver for llama.cpp (`llama-server`),
     * Ollama, and OpenAI-compatible local engines. Supports Phi-3/ChatML/Llama-3 templates,
     * multi-turn history, stop sequences, configurable CPU read timeouts (default 90s),
     * and real latency + tokens/second telemetry.
     */
    fun queryLoopbackDriver(
        serverUrl: String,
        prompt: String,
        modelName: String?,
        systemContext: String? = null,
        history: List<CompanionChatEntry> = emptyList(),
        manifest: OfflineLlmManifest? = null,
        driverKind: LoopbackDriverKind = LoopbackDriverKind.NONE,
        config: QazInferenceConfig = QazInferenceConfig(),
    ): Result<QazBridgeInferenceResult> = runCatching {
        if (!isLoopbackUrl(serverUrl)) {
            error("Non-loopback bridge URL rejected.")
        }
        val cleanBase = serverUrl.trimEnd('/')
        val model = modelName?.takeIf { it.isNotBlank() }
            ?: manifest?.fileName
            ?: "Phi-3-mini-4k-instruct-q4.gguf"
        val template = QazChatTemplateFormatter.resolveTemplate(config.templateFamily, manifest, model)
        require(template != PromptTemplateFamily.UNRESOLVED && template != PromptTemplateFamily.AUTO) {
            "Prompt template unresolved for '$model'. Select ChatML, TinyLlama/Zephyr, Phi-3, Llama-3, or Raw in Drivers."
        }
        val stops = (QazChatTemplateFormatter.stopSequences(template) + config.customStopSequences)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val readTimeoutMs = (config.readTimeoutSec * 1000).coerceIn(10_000, 180_000)
        val temperature = config.temperature.coerceIn(0.0f, 1.5f).toDouble()
        val topP = config.topP.coerceIn(0.1f, 1.0f).toDouble()
        val repeatPenalty = config.repeatPenalty.coerceIn(1.0f, 1.5f).toDouble()
        val effectiveContext = QazRuntimeCapabilityMatrix.clampContextLength(config.contextLength, manifest)
        val maxTokens = config.maxTokens.coerceIn(32, 2048)

        val effectiveKind = when {
            driverKind != LoopbackDriverKind.NONE -> driverKind
            cleanBase.endsWith(":8080") -> LoopbackDriverKind.LLAMA_CPP_SERVER
            cleanBase.endsWith(":11434") -> LoopbackDriverKind.OLLAMA
            else -> LoopbackDriverKind.OPENAI_COMPAT
        }

        val strategyOrder = when (effectiveKind) {
            LoopbackDriverKind.OLLAMA -> listOf("ollama_chat", "openai_chat", "ollama_generate", "llama_completion")
            LoopbackDriverKind.LLAMA_CPP_SERVER -> listOf("openai_chat", "llama_completion", "ollama_chat")
            else -> listOf("openai_chat", "llama_completion", "ollama_chat", "ollama_generate")
        }

        val errors = mutableListOf<String>()
        for (strategy in strategyOrder) {
            val startedMs = System.currentTimeMillis()
            val attempt = when (strategy) {
                "openai_chat" -> postOpenAiChat(
                    baseUrl = cleanBase,
                    model = model,
                    systemContext = systemContext,
                    history = history,
                    prompt = prompt,
                    temperature = temperature,
                    topP = topP,
                    repeatPenalty = repeatPenalty,
                    maxTokens = maxTokens,
                    stops = stops,
                    readTimeoutMs = readTimeoutMs,
                    template = template,
                    startedMs = startedMs,
                    driverKind = if (effectiveKind == LoopbackDriverKind.NONE) LoopbackDriverKind.OPENAI_COMPAT else effectiveKind,
                )
                "llama_completion" -> postLlamaCppCompletion(
                    baseUrl = cleanBase,
                    model = model,
                    formattedPrompt = QazChatTemplateFormatter.formatPrompt(template, systemContext, history, prompt),
                    temperature = temperature,
                    topP = topP,
                    repeatPenalty = repeatPenalty,
                    maxTokens = maxTokens,
                    stops = stops,
                    readTimeoutMs = readTimeoutMs,
                    template = template,
                    startedMs = startedMs,
                )
                "ollama_chat" -> postOllamaChat(
                    baseUrl = cleanBase,
                    model = model,
                    systemContext = systemContext,
                    history = history,
                    prompt = prompt,
                    temperature = temperature,
                    topP = topP,
                    repeatPenalty = repeatPenalty,
                    maxTokens = maxTokens,
                    contextLength = effectiveContext,
                    stops = stops,
                    readTimeoutMs = readTimeoutMs,
                    template = template,
                    startedMs = startedMs,
                )
                else -> postOllamaGenerate(
                    baseUrl = cleanBase,
                    model = model,
                    systemContext = systemContext,
                    prompt = prompt,
                    temperature = temperature,
                    topP = topP,
                    repeatPenalty = repeatPenalty,
                    maxTokens = maxTokens,
                    contextLength = effectiveContext,
                    stops = stops,
                    readTimeoutMs = readTimeoutMs,
                    template = template,
                    startedMs = startedMs,
                )
            }
            if (attempt.isSuccess) return@runCatching attempt.getOrThrow()
            val msg = attempt.exceptionOrNull()?.message ?: "unknown error"
            errors.add("$strategy: $msg")
            if (msg.contains("Connection refused", ignoreCase = true) ||
                msg.contains("ECONNREFUSED", ignoreCase = true)
            ) {
                break
            }
        }
        error("Loopback bridge $cleanBase failed (${errors.joinToString(" | ")})")
    }

    fun runBridgeSelfTest(
        serverUrl: String,
        modelName: String?,
        manifest: OfflineLlmManifest? = null,
        driverKind: LoopbackDriverKind = LoopbackDriverKind.NONE,
        config: QazInferenceConfig = QazInferenceConfig(),
    ): Result<QazBridgeInferenceResult> = queryLoopbackDriver(
        serverUrl = serverUrl,
        prompt = "Reply with OK and confirm you are running locally in one short sentence.",
        modelName = modelName,
        systemContext = "You are QAZ, a concise offline local desktop assistant.",
        history = emptyList(),
        manifest = manifest,
        driverKind = driverKind,
        config = config.copy(maxTokens = minOf(config.maxTokens, 64), temperature = 0.2f),
    )

    private fun buildMessagesArray(
        systemContext: String?,
        history: List<CompanionChatEntry>,
        prompt: String,
    ): JSONArray = JSONArray().apply {
        if (!systemContext.isNullOrBlank()) {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemContext)
                }
            )
        }
        history.takeLast(6).filter { it.text.isNotBlank() }.forEach { entry ->
            put(
                JSONObject().apply {
                    put("role", if (entry.isFromQaz) "assistant" else "user")
                    put("content", entry.text.trim())
                }
            )
        }
        put(
            JSONObject().apply {
                put("role", "user")
                put("content", prompt)
            }
        )
    }

    private fun postOpenAiChat(
        baseUrl: String,
        model: String,
        systemContext: String?,
        history: List<CompanionChatEntry>,
        prompt: String,
        temperature: Double,
        topP: Double,
        repeatPenalty: Double,
        maxTokens: Int,
        stops: List<String>,
        readTimeoutMs: Int,
        template: PromptTemplateFamily,
        startedMs: Long,
        driverKind: LoopbackDriverKind,
    ): Result<QazBridgeInferenceResult> = postLoopbackRawJson(
        endpointUrl = "$baseUrl/v1/chat/completions",
        jsonPayload = JSONObject().apply {
            put("model", model)
            put("stream", false)
            put("temperature", temperature)
            put("top_p", topP)
            put("repeat_penalty", repeatPenalty)
            put("max_tokens", maxTokens)
            put("stop", JSONArray(stops))
            put("messages", buildMessagesArray(systemContext, history, prompt))
        }.toString(),
        readTimeoutMs = readTimeoutMs,
    ).mapCatching { json ->
        val rawText = json.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?.takeIf { it.isNotBlank() }
            ?: error("Empty choices[0].message.content")
        val cleaned = QazChatTemplateFormatter.stripTrailingStopTokens(rawText, template, stops)
        val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
        val completionTokens = json.optJSONObject("usage")?.optInt("completion_tokens", -1)?.takeIf { it > 0 }
        val llamaTps = json.optJSONObject("timings")?.optDouble("predicted_per_second", -1.0)
            ?.takeIf { it > 0.0 }?.toFloat()
        val computedTps = llamaTps ?: completionTokens?.let { (it * 1000f) / elapsedMs.toFloat() }
        val respModel = json.optString("model").takeIf { it.isNotBlank() } ?: model
        val tpsTag = computedTps?.let { " · %.1f tok/s".format(it) }.orEmpty()
        QazBridgeInferenceResult(
            replyText = cleaned,
            engineLabel = "${driverKind.label} (${template.label}$tpsTag)",
            driverKind = driverKind,
            modelUsed = respModel,
            latencyMs = elapsedMs,
            completionTokens = completionTokens,
            tokensPerSec = computedTps,
        )
    }

    private fun postLlamaCppCompletion(
        baseUrl: String,
        model: String,
        formattedPrompt: String,
        temperature: Double,
        topP: Double,
        repeatPenalty: Double,
        maxTokens: Int,
        stops: List<String>,
        readTimeoutMs: Int,
        template: PromptTemplateFamily,
        startedMs: Long,
    ): Result<QazBridgeInferenceResult> = postLoopbackRawJson(
        endpointUrl = "$baseUrl/completion",
        jsonPayload = JSONObject().apply {
            put("prompt", formattedPrompt)
            put("n_predict", maxTokens)
            put("temperature", temperature)
            put("top_p", topP)
            put("repeat_penalty", repeatPenalty)
            put("stop", JSONArray(stops))
            put("stream", false)
        }.toString(),
        readTimeoutMs = readTimeoutMs,
    ).mapCatching { json ->
        val rawText = json.optString("content").takeIf { it.isNotBlank() }
            ?: error("Empty /completion content")
        val cleaned = QazChatTemplateFormatter.stripTrailingStopTokens(rawText, template, stops)
        val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
        val tokensPredicted = json.optInt("tokens_predicted", -1).takeIf { it > 0 }
        val llamaTps = json.optJSONObject("timings")?.optDouble("predicted_per_second", -1.0)
            ?.takeIf { it > 0.0 }?.toFloat()
            ?: tokensPredicted?.let { (it * 1000f) / elapsedMs.toFloat() }
        val tpsTag = llamaTps?.let { " · %.1f tok/s".format(it) }.orEmpty()
        QazBridgeInferenceResult(
            replyText = cleaned,
            engineLabel = "llama.cpp /completion (${template.label}$tpsTag)",
            driverKind = LoopbackDriverKind.LLAMA_CPP_SERVER,
            modelUsed = model,
            latencyMs = elapsedMs,
            completionTokens = tokensPredicted,
            tokensPerSec = llamaTps,
        )
    }

    private fun postOllamaChat(
        baseUrl: String,
        model: String,
        systemContext: String?,
        history: List<CompanionChatEntry>,
        prompt: String,
        temperature: Double,
        topP: Double,
        repeatPenalty: Double,
        maxTokens: Int,
        contextLength: Int,
        stops: List<String>,
        readTimeoutMs: Int,
        template: PromptTemplateFamily,
        startedMs: Long,
    ): Result<QazBridgeInferenceResult> = postLoopbackRawJson(
        endpointUrl = "$baseUrl/api/chat",
        jsonPayload = JSONObject().apply {
            put("model", model)
            put("stream", false)
            put("messages", buildMessagesArray(systemContext, history, prompt))
            put(
                "options",
                JSONObject().apply {
                    put("temperature", temperature)
                    put("top_p", topP)
                    put("repeat_penalty", repeatPenalty)
                    put("num_predict", maxTokens)
                    put("num_ctx", contextLength.coerceIn(512, 8192))
                    put("stop", JSONArray(stops))
                }
            )
        }.toString(),
        readTimeoutMs = readTimeoutMs,
    ).mapCatching { json ->
        val rawText = json.optJSONObject("message")?.optString("content")?.takeIf { it.isNotBlank() }
            ?: json.optString("response").takeIf { it.isNotBlank() }
            ?: error("Empty Ollama /api/chat message.content")
        val cleaned = QazChatTemplateFormatter.stripTrailingStopTokens(rawText, template, stops)
        val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
        val evalCount = json.optInt("eval_count", -1).takeIf { it > 0 }
        val evalDurationNs = json.optLong("eval_duration", -1L).takeIf { it > 0L }
        val tps = if (evalCount != null && evalDurationNs != null) {
            (evalCount * 1_000_000_000f) / evalDurationNs.toFloat()
        } else {
            evalCount?.let { (it * 1000f) / elapsedMs.toFloat() }
        }
        val tpsTag = tps?.let { " · %.1f tok/s".format(it) }.orEmpty()
        QazBridgeInferenceResult(
            replyText = cleaned,
            engineLabel = "Ollama /api/chat (${template.label}$tpsTag)",
            driverKind = LoopbackDriverKind.OLLAMA,
            modelUsed = json.optString("model").takeIf { it.isNotBlank() } ?: model,
            latencyMs = elapsedMs,
            completionTokens = evalCount,
            tokensPerSec = tps,
        )
    }

    private fun postOllamaGenerate(
        baseUrl: String,
        model: String,
        systemContext: String?,
        prompt: String,
        temperature: Double,
        topP: Double,
        repeatPenalty: Double,
        maxTokens: Int,
        contextLength: Int,
        stops: List<String>,
        readTimeoutMs: Int,
        template: PromptTemplateFamily,
        startedMs: Long,
    ): Result<QazBridgeInferenceResult> = postLoopbackRawJson(
        endpointUrl = "$baseUrl/api/generate",
        jsonPayload = JSONObject().apply {
            put("model", model)
            put("prompt", prompt)
            if (!systemContext.isNullOrBlank()) put("system", systemContext)
            put("stream", false)
            put(
                "options",
                JSONObject().apply {
                    put("temperature", temperature)
                    put("top_p", topP)
                    put("repeat_penalty", repeatPenalty)
                    put("num_predict", maxTokens)
                    put("num_ctx", contextLength.coerceIn(512, 8192))
                    put("stop", JSONArray(stops))
                }
            )
        }.toString(),
        readTimeoutMs = readTimeoutMs,
    ).mapCatching { json ->
        val rawText = json.optString("response").takeIf { it.isNotBlank() }
            ?: error("Empty Ollama /api/generate response")
        val cleaned = QazChatTemplateFormatter.stripTrailingStopTokens(rawText, template, stops)
        val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
        val evalCount = json.optInt("eval_count", -1).takeIf { it > 0 }
        val evalDurationNs = json.optLong("eval_duration", -1L).takeIf { it > 0L }
        val tps = if (evalCount != null && evalDurationNs != null) {
            (evalCount * 1_000_000_000f) / evalDurationNs.toFloat()
        } else {
            evalCount?.let { (it * 1000f) / elapsedMs.toFloat() }
        }
        val tpsTag = tps?.let { " · %.1f tok/s".format(it) }.orEmpty()
        QazBridgeInferenceResult(
            replyText = cleaned,
            engineLabel = "Ollama /api/generate (${template.label}$tpsTag)",
            driverKind = LoopbackDriverKind.OLLAMA,
            modelUsed = json.optString("model").takeIf { it.isNotBlank() } ?: model,
            latencyMs = elapsedMs,
            completionTokens = evalCount,
            tokensPerSec = tps,
        )
    }

    private fun postLoopbackRawJson(
        endpointUrl: String,
        jsonPayload: String,
        readTimeoutMs: Int,
    ): Result<JSONObject> = runCatching {
        val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            doOutput = true
            connectTimeout = 2500
            readTimeout = readTimeoutMs
            setRequestProperty("Content-Type", "application/json")
        }
        try {
            conn.outputStream.use { it.write(jsonPayload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code in 300..399) {
                error("HTTP $code redirect blocked by loopback guard ($endpointUrl)")
            }
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { readBoundedUtf8(it, HTTP_RESPONSE_CAP_BYTES) }.orEmpty()
            if (code !in 200..299) {
                val preview = body.replace('\n', ' ').trim().take(120)
                error("HTTP $code from $endpointUrl${if (preview.isNotBlank()) " ($preview)" else ""}")
            }
            JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun readBoundedUtf8(input: java.io.InputStream, maxBytes: Int): String {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0
        while (total < maxBytes) {
            val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun atomicWriteText(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun saveManifest(context: Context, manifest: OfflineLlmManifest) {
        atomicWriteText(manifestFile(context), OfflineModelInspector.manifestToJson(manifest).toString(2))
    }

    fun loadManifest(context: Context): OfflineLlmManifest? {
        val file = manifestFile(context)
        if (!file.exists()) return null
        return try {
            OfflineModelInspector.manifestFromJson(JSONObject(file.readText()))
        } catch (err: Throwable) {
            QazCorruptJsonRecovery.quarantineIfCorrupt(
                file = file,
                component = "LocalLlmBridge",
                detail = "Corrupt llm_bridge.json quarantined: ${err.message}",
            )
            null
        }
    }

    fun clearManifest(context: Context) {
        runCatching { manifestFile(context).delete() }
        runCatching { rulesCacheFile(context).delete() }
    }

    fun loadChatHistory(context: Context): List<CompanionChatEntry> {
        val file = chatFile(context)
        if (!file.exists()) return defaultGreeting()
        return try {
            val arr = JSONArray(file.readText())
            val out = mutableListOf<CompanionChatEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    CompanionChatEntry(
                        id = o.optString("id", "msg_$i"),
                        isFromQaz = o.optBoolean("isFromQaz", true),
                        text = o.optString("text", ""),
                        emoticonId = o.optString("emoticonId").takeIf { it.isNotBlank() },
                        timestampMs = o.optLong("timestampMs", 0L),
                        engineLabel = o.optString("engineLabel").takeIf { it.isNotBlank() },
                        personaName = o.optString("personaName").takeIf { it.isNotBlank() },
                        citations = o.optJSONArray("citations")?.let { cArr ->
                            (0 until cArr.length()).mapNotNull { idx -> cArr.optString(idx).takeIf { s -> s.isNotBlank() } }
                        } ?: emptyList(),
                    )
                )
            }
            out.ifEmpty { defaultGreeting() }
        } catch (err: Throwable) {
            QazCorruptJsonRecovery.quarantineIfCorrupt(
                file = file,
                component = "LocalLlmBridge",
                detail = "Corrupt companion_chat.json quarantined: ${err.message}",
            )
            defaultGreeting()
        }
    }

    fun saveChatHistory(context: Context, entries: List<CompanionChatEntry>) {
        val trimmed = entries.takeLast(80)
        val arr = JSONArray()
        trimmed.forEach { msg ->
            arr.put(
                JSONObject().apply {
                    put("id", msg.id)
                    put("isFromQaz", msg.isFromQaz)
                    put("text", msg.text)
                    msg.emoticonId?.let { put("emoticonId", it) }
                    put("timestampMs", msg.timestampMs)
                    msg.engineLabel?.let { put("engineLabel", it) }
                    msg.personaName?.let { put("personaName", it) }
                    if (msg.citations.isNotEmpty()) put("citations", JSONArray(msg.citations))
                }
            )
        }
        atomicWriteText(chatFile(context), arr.toString(2))
    }

    fun deleteChatHistoryFile(context: Context) {
        runCatching { chatFile(context).delete() }
    }

    fun clearChatHistory(context: Context): List<CompanionChatEntry> {
        val fresh = defaultGreeting()
        saveChatHistory(context, fresh)
        return fresh
    }

    fun exportChatMarkdown(context: Context, entries: List<CompanionChatEntry>): Result<String> = runCatching {
        val chatsDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "chats")
        if (!chatsDir.exists()) chatsDir.mkdirs()
        val outFile = File(chatsDir, "qaz_companion_${System.currentTimeMillis() / 1000L}.md")
        val md = buildString {
            appendLine("# QAZ Companion Offline Transcript")
            appendLine()
            entries.forEach { entry ->
                val who = if (entry.isFromQaz) "**QAZ (Offline NPC)**" else "**Operator**"
                appendLine("- $who: ${entry.text}")
            }
        }
        atomicWriteText(outFile, md)
        "chats/${outFile.name}"
    }

    private fun defaultGreeting(): List<CompanionChatEntry> = listOf(
        CompanionChatEntry(
            id = "qaz_welcome_${UUID.randomUUID().toString().take(6)}",
            isFromQaz = true,
            text = "Hey operator! I'm QAZ, your offline desktop companion. Import a local .gguf/.tflite/.json model below, test a 127.0.0.1 bridge, or try `/help`!",
            emoticonId = "emo_sparkle",
            timestampMs = System.currentTimeMillis(),
        )
    )

    private fun formatSize(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }
}

/**
 * Deterministic offline NPC responder — zero cloud calls, zero fake AI weights.
 * Evaluates user-imported JSON rule manifests when present and accurately reflects any loaded model/loopback bridge.
 */
object QazCompanionResponder {
    fun buildAwarenessSummary(
        activeTier: IsolationTier,
        manifest: OfflineLlmManifest?,
        ptyCount: Int,
        mountedCount: Int,
        deviceSnapshot: DeviceSnapshot? = null,
        activeRouteName: String? = null,
        recentTerminalTail: String? = null,
        customSystemPrompt: String? = null,
    ): String {
        val bat = deviceSnapshot?.power?.batteryPercent?.let { "$it% (${deviceSnapshot.power.chargingState.label})" } ?: "Unavailable"
        val therm = deviceSnapshot?.power?.thermalState?.label ?: "Unknown"
        val net = deviceSnapshot?.connectivity?.let { c ->
            "${c.transportLabel}${if (c.validated) " validated" else ""}${c.interfaceName?.let { " on $it" }.orEmpty()}"
        } ?: "Unknown"
        val ramFree = TelemetryFormatters.formatBytes(deviceSnapshot?.memory?.deviceAvailableBytes)
        val modelTag = manifest?.fileName ?: "None"
        val routePart = activeRouteName?.takeIf { it.isNotBlank() }?.let { ", Route=$it" }.orEmpty()
        val tailClean = recentTerminalTail?.replace('\n', ' ')?.trim()?.takeLast(120)
            ?.takeIf { it.isNotBlank() }?.let { ", TermTail=\"$it\"" }.orEmpty()
        val sysPromptPart = customSystemPrompt?.takeIf { it.isNotBlank() }?.let { " | Persona=$it" }.orEmpty()
        return "Tier=${activeTier.shortTitle}$routePart, PTYs=$ptyCount, SAFMounts=$mountedCount, Bat=$bat, Thermal=$therm, Net=$net, RAMFree=$ramFree, LocalModel=$modelTag$tailClean$sysPromptPart"
    }

    fun reply(
        prompt: String,
        activeTier: IsolationTier,
        manifest: OfflineLlmManifest?,
        ptyCount: Int,
        mountedCount: Int,
        trackTitle: String?,
        customJsonReply: String? = null,
        deviceSnapshot: DeviceSnapshot? = null,
    ): Pair<String, Pair<CompanionMood, String>> {
        val trimmed = prompt.trim()
        val slash = trimmed.lowercase()
        when (slash) {
            "/help" -> return (
                "QAZ Slash Commands: `/status` (live HUD telemetry), `/net` (connectivity & loopback), " +
                    "`/secdev` (JWT/TLS/headers/proc/lint workbench), `/tiers` (4-tier isolation map), " +
                    "`/music` (SkullGems v1.0 deck), `/term` (CLI utilities & themes), `/clear` (reset chat)."
                ) to (CompanionMood.ATTENTIVE to "emo_sparkle")
            "/status" -> return reply("system status", activeTier, manifest, ptyCount, mountedCount, trackTitle, null, deviceSnapshot)
            "/net" -> return reply("network wifi dns", activeTier, manifest, ptyCount, mountedCount, trackTitle, null, deviceSnapshot)
            "/secdev" -> return reply("secdev jwt tls audit proc lint debug", activeTier, manifest, ptyCount, mountedCount, trackTitle, null, deviceSnapshot)
            "/tiers" -> return reply("tier sandbox security", activeTier, manifest, ptyCount, mountedCount, trackTitle, null, deviceSnapshot)
            "/music" -> return reply("skullgems music", activeTier, manifest, ptyCount, mountedCount, trackTitle, null, deviceSnapshot)
            "/term" -> return reply("terminal code vim", activeTier, manifest, ptyCount, mountedCount, trackTitle, null, deviceSnapshot)
        }
        if (!customJsonReply.isNullOrBlank()) {
            val mood = if (manifest?.isValidHeader == true) CompanionMood.CODING else CompanionMood.ATTENTIVE
            return customJsonReply to (mood to "emo_idea")
        }
        val q = trimmed.lowercase()
        return when {
            q.contains("secdev") || q.contains("jwt") || q.contains("tls") || q.contains("ssl") ||
                q.contains("audit") || q.contains("proc") || q.contains("selinux") ||
                q.contains("lint") || q.contains("debug") || q.contains("hmac") ||
                q.contains("crypto") || q.contains("trace") || q.contains("pentest") -> {
                ("QAZ Defensive SecDev & Debug Workbench (AUDIT_SEC / DEV_ROOTLESS) ready in ${activeTier.shortTitle}: " +
                    "Use `qaz-jwt <token>` for alg=none & exp audits, `qaz-tls <host>` for X.509 cipher checks, " +
                    "`qaz-audit <url>` for OWASP response headers, `qaz-proc` for /proc & SELinux boundaries, " +
                    "`qaz-lint <file>` for secret/syntax checks, `qaz-diff` for unified diffs, `qaz-hmac`/`qaz-b64` for crypto helpers, " +
                    "or open Linux Suite -> SecDev Lab. Python Tier 4 also reports `Traceback (line N)`, bitwise ops, hex/bin, and `csv` parsing.") to (CompanionMood.CODING to "emo_shield")
            }
            q.contains("network") || q.contains("wifi") || q.contains("connect") || q.contains("dns") || q.contains("ping") -> {
                val c = deviceSnapshot?.connectivity
                if (c != null) {
                    val dnsText = if (c.dnsServers.isNotEmpty()) c.dnsServers.joinToString(", ") else "None"
                    val bw = c.downstreamKbps?.let { "${it / 1000} Mbps down" } ?: "Bandwidth N/A"
                    val llmLoop = if (c.loopbackLlmOpen) "OPEN on :${c.loopbackLlmPort}" else "idle on :${c.loopbackLlmPort}"
                    ("Connectivity live scan: ${c.transportLabel} (validated=${c.validated}, unmetered=${c.unmetered}, " +
                        "iface=${c.interfaceName ?: "N/A"}, $bw, DNS=[$dnsText]). Local LLM loopback is $llmLoop. " +
                        "Try `qaz-net` or `qaz-ping <host>` in Terminal!") to (CompanionMood.CURIOUS to "emo_shield")
                } else {
                    ("Connectivity diagnostics are ready via `qaz-net`, `qaz-ping`, and HUD -> Network tab.") to (CompanionMood.CURIOUS to "emo_idea")
                }
            }
            q.contains("battery") || q.contains("power") || q.contains("thermal") || q.contains("hud") || q.contains("status") || q.contains("aware") -> {
                val bat = deviceSnapshot?.power?.batteryPercent?.let { "$it% (${deviceSnapshot.power.chargingState.label})" } ?: "Unavailable"
                val therm = deviceSnapshot?.power?.thermalState?.label ?: "Unknown"
                val availRam = TelemetryFormatters.formatBytes(deviceSnapshot?.memory?.deviceAvailableBytes)
                val x11Status = if (deviceSnapshot?.health?.x11ServerRunning == true) "Listening :${deviceSnapshot.health.x11Port}" else "Stopped"
                ("System Awareness Telemetry: Battery $bat · Thermal $therm · Available RAM $availRam · " +
                    "Net ${deviceSnapshot?.connectivity?.transportLabel ?: "Offline"} · X11 $x11Status · " +
                    "$ptyCount PTY(s) in ${activeTier.shortTitle}.") to (CompanionMood.CODING to "emo_sparkle")
            }
            q.contains("llm") || q.contains("model") || q.contains("gguf") || q.contains("ai") || q.contains("bridge") -> {
                if (manifest != null) {
                    val archInfo = manifest.architecture?.let { " · arch=$it" }.orEmpty()
                    val quantInfo = manifest.quantizationHint?.let { " · quant=$it" }.orEmpty()
                    val ctxInfo = manifest.contextLength?.let { " · ctx=$it" }.orEmpty()
                    val hashTag = if (manifest.isSampledFingerprint) "Sampled FP" else "SHA-256"
                    val text = "Bridge manifest loaded: ${manifest.fileName} (${manifest.format.label}$archInfo$quantInfo$ctxInfo, " +
                        "valid=${manifest.isValidHeader}, $hashTag=${manifest.sha256.take(12)}…). ${manifest.statusDetail}"
                    text to (CompanionMood.CURIOUS to "emo_cyber_wink")
                } else {
                    ("No local LLM loaded yet. Tap \"Import\" to bind a .gguf/.onnx/.tflite/.json file via SAF, tap \"Starter JSON\" " +
                        "to create an instant offline rule pack, or test a local 127.0.0.1 Ollama/llama.cpp bridge. Zero cloud APIs are used.") to (CompanionMood.CURIOUS to "emo_idea")
                }
            }
            q.contains("tier") || q.contains("sandbox") || q.contains("security") -> {
                ("Currently operating on ${activeTier.shortTitle} (${activeTier.dirName}). " +
                    "L1 is read-mostly sandbox, L2 runs rootless /system/bin/sh PTY ($ptyCount tab(s)), " +
                    "L3 isolates Vim/Git/X11, and L4 holds Python & $mountedCount SAF mount(s).") to (CompanionMood.CAUTIOUS to "emo_shield")
            }
            q.contains("music") || q.contains("skullgems") || q.contains("media") || q.contains("audio") || q.contains("codec") -> {
                val trackInfo = trackTitle ?: "Neon Fuji Outrun"
                ("SkullGems QAZ Music Player v1.0 is queued on \"$trackInfo\" with 6 real-time genre synthesizers, multi-file & SAF folder import, " +
                    "9 visualizers, A-B looping, live Bass/Reverb DSP, and MediaCodecList Codec Codex.") to (CompanionMood.PLAYING_MUSIC to "emo_music")
            }
            q.contains("vim") || q.contains("code") || q.contains("python") || q.contains("terminal") -> {
                ("Terminal supports 6 color themes (`qaz-theme`), POSIX file builtins (`ls`, `cd`, `cat`, `mkdir`, `touch`, `find`, `tree`, `echo`), " +
                    "command chaining (`&&`/`;`), aliases, and Tier 4 Python Lab against $mountedCount mounted SAF volume(s).") to (CompanionMood.CODING to "emo_dev")
            }
            else -> {
                val awarenessTail = if (deviceSnapshot != null) {
                    " | Net: ${deviceSnapshot.connectivity.transportLabel}, Bat: ${deviceSnapshot.power.batteryPercent ?: "?"}%"
                } else ""
                ("Copy that! Running rootless on ${activeTier.shortTitle} with $ptyCount PTY session(s) and " +
                    "${if (manifest?.isValidHeader == true) "offline bridge linked (${manifest.fileName})" else "deterministic NPC mode"}$awarenessTail. " +
                    "Try `/help`, `/secdev`, or ask about `network`, `status`, `tiers`, `llm`, or `skullgems`!") to (CompanionMood.ATTENTIVE to "emo_happy")
            }
        }
    }
}
