package com.example.qaz.companion

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class LoopbackDriverKind(val label: String) {
    LLAMA_CPP_SERVER("llama.cpp server"),
    OLLAMA("Ollama daemon"),
    OPENAI_COMPAT("OpenAI-compat bridge"),
    NONE("No loopback engine"),
}

enum class PromptTemplateFamily(val label: String) {
    AUTO("Auto"),
    PHI3("Phi-3"),
    CHATML("ChatML"),
    TINYLLAMA_ZEPHYR("TinyLlama / Zephyr"),
    LLAMA3("Llama-3"),
    RAW("Raw"),
    UNRESOLVED("Unresolved (Manual Select Required)"),
}

data class QazInferenceConfig(
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val repeatPenalty: Float = 1.1f,
    val maxTokens: Int = 256,
    val contextLength: Int = 2048,
    val threads: Int = 4,
    val readTimeoutSec: Int = 90,
    val templateFamily: PromptTemplateFamily = PromptTemplateFamily.AUTO,
    val customStopSequences: List<String> = emptyList(),
) {
    val isSafeFirstRunPreset: Boolean
        get() = kotlin.math.abs(temperature - 0.7f) < 0.05f &&
            maxTokens in 128..256 &&
            contextLength <= 2048

    companion object {
        val SAFE_FIRST_RUN_PRESET: QazInferenceConfig = QazInferenceConfig(
            temperature = 0.7f,
            topP = 0.9f,
            repeatPenalty = 1.1f,
            maxTokens = 256,
            contextLength = 2048,
            threads = 4,
            readTimeoutSec = 90,
            templateFamily = PromptTemplateFamily.AUTO,
            customStopSequences = emptyList(),
        )
    }
}

data class QazBridgeInferenceResult(
    val replyText: String,
    val engineLabel: String,
    val driverKind: LoopbackDriverKind,
    val modelUsed: String,
    val latencyMs: Long,
    val completionTokens: Int? = null,
    val tokensPerSec: Float? = null,
)

data class LoopbackPortDiscovery(
    val url: String,
    val port: Int,
    val driverKind: LoopbackDriverKind,
    val models: List<String>,
    val healthDetail: String,
)

data class QazDriverDiagnostics(
    val embeddedJniAvailable: Boolean,
    val embeddedJniStatus: String,
    val activeDriverKind: LoopbackDriverKind,
    val endpointUrl: String,
    val detectedModels: List<String>,
    val resolvedTemplate: PromptTemplateFamily,
    val ramFitNote: String,
    val llamaServerLaunchCmd: String,
    val adbReverseCmd: String,
    val ollamaBridgeCmd: String,
)

/**
 * Formats chat prompts and stop sequences for local GGUF instruct models such as
 * SmolLM2 (ChatML), TinyLlama (Zephyr-style), Microsoft Phi-3 Mini (`Phi-3-mini-4k-instruct-q4.gguf`),
 * and Llama-3. Unknown models never silently fall back to Phi-3 (Roadmap 086-092).
 */
object QazChatTemplateFormatter {

    fun resolveTemplate(
        preferred: PromptTemplateFamily,
        manifest: OfflineLlmManifest?,
        modelName: String?,
    ): PromptTemplateFamily {
        if (preferred != PromptTemplateFamily.AUTO) return preferred
        val hint = listOfNotNull(
            manifest?.architecture,
            manifest?.modelDisplayName,
            manifest?.fileName,
            modelName,
        ).joinToString(" ").lowercase()
        when {
            hint.contains("tinyllama") || hint.contains("zephyr") -> return PromptTemplateFamily.TINYLLAMA_ZEPHYR
            hint.contains("phi3") || hint.contains("phi-3") || hint.contains("phi_3") -> return PromptTemplateFamily.PHI3
            hint.contains("llama3") || hint.contains("llama-3") || hint.contains("llama_3") -> return PromptTemplateFamily.LLAMA3
            hint.contains("smollm") || hint.contains("qwen") || hint.contains("chatml") ||
                hint.contains("openhermes") || hint.contains("yi-") -> return PromptTemplateFamily.CHATML
        }
        val embeddedTemplate = manifest?.chatTemplatePreview?.takeIf { it.isNotBlank() }?.let { raw ->
            QazChatTemplateValidator.validate(raw).takeIf { it.isSafeData }?.detectedFamily
        }
        if (embeddedTemplate != null &&
            embeddedTemplate != PromptTemplateFamily.AUTO &&
            embeddedTemplate != PromptTemplateFamily.RAW &&
            embeddedTemplate != PromptTemplateFamily.UNRESOLVED
        ) {
            return embeddedTemplate
        }
        return PromptTemplateFamily.UNRESOLVED
    }

    fun stopSequences(template: PromptTemplateFamily): List<String> = when (template) {
        PromptTemplateFamily.PHI3 -> listOf("<|end|>", "<|endoftext|>", "<|user|>")
        PromptTemplateFamily.CHATML -> listOf("<|im_end|>", "<|endoftext|>", "<|im_start|>user")
        PromptTemplateFamily.TINYLLAMA_ZEPHYR -> listOf("</s>", "<|user|>", "<|system|>", "<|endoftext|>")
        PromptTemplateFamily.LLAMA3 -> listOf("<|eot_id|>", "<|end_of_text|>")
        PromptTemplateFamily.RAW -> listOf("<|end|>", "<|endoftext|>")
        PromptTemplateFamily.AUTO, PromptTemplateFamily.UNRESOLVED -> emptyList()
    }

    fun formatPrompt(
        template: PromptTemplateFamily,
        systemPrompt: String?,
        history: List<CompanionChatEntry>,
        userPrompt: String,
    ): String {
        val sys = systemPrompt?.trim().orEmpty()
        val recentTurns = history.takeLast(6).filter { it.text.isNotBlank() }
        return when (template) {
            PromptTemplateFamily.PHI3 -> buildString {
                if (sys.isNotEmpty()) {
                    append("<|system|>\n")
                    append(sys)
                    append("<|end|>\n")
                }
                recentTurns.forEach { msg ->
                    val role = if (msg.isFromQaz) "<|assistant|>" else "<|user|>"
                    append(role).append('\n').append(msg.text.trim()).append("<|end|>\n")
                }
                append("<|user|>\n")
                append(userPrompt.trim())
                append("<|end|>\n<|assistant|>\n")
            }
            PromptTemplateFamily.CHATML -> buildString {
                if (sys.isNotEmpty()) {
                    append("<|im_start|>system\n").append(sys).append("<|im_end|>\n")
                }
                recentTurns.forEach { msg ->
                    val role = if (msg.isFromQaz) "assistant" else "user"
                    append("<|im_start|>").append(role).append('\n')
                        .append(msg.text.trim()).append("<|im_end|>\n")
                }
                append("<|im_start|>user\n").append(userPrompt.trim())
                    .append("<|im_end|>\n<|im_start|>assistant\n")
            }
            PromptTemplateFamily.TINYLLAMA_ZEPHYR -> buildString {
                if (sys.isNotEmpty()) {
                    append("<|system|>\n").append(sys).append("</s>\n")
                }
                recentTurns.forEach { msg ->
                    val role = if (msg.isFromQaz) "<|assistant|>" else "<|user|>"
                    append(role).append('\n').append(msg.text.trim()).append("</s>\n")
                }
                append("<|user|>\n").append(userPrompt.trim()).append("</s>\n<|assistant|>\n")
            }
            PromptTemplateFamily.LLAMA3 -> buildString {
                append("<|begin_of_text|>")
                if (sys.isNotEmpty()) {
                    append("<|start_header_id|>system<|end_header_id|>\n\n")
                        .append(sys).append("<|eot_id|>")
                }
                recentTurns.forEach { msg ->
                    val role = if (msg.isFromQaz) "assistant" else "user"
                    append("<|start_header_id|>").append(role).append("<|end_header_id|>\n\n")
                        .append(msg.text.trim()).append("<|eot_id|>")
                }
                append("<|start_header_id|>user<|end_header_id|>\n\n")
                    .append(userPrompt.trim())
                    .append("<|eot_id|><|start_header_id|>assistant<|end_header_id|>\n\n")
            }
            PromptTemplateFamily.RAW -> buildString {
                if (sys.isNotEmpty()) {
                    append("System: ").append(sys).append("\n\n")
                }
                recentTurns.forEach { msg ->
                    val role = if (msg.isFromQaz) "Assistant" else "User"
                    append(role).append(": ").append(msg.text.trim()).append('\n')
                }
                append("User: ").append(userPrompt.trim()).append("\nAssistant:")
            }
            PromptTemplateFamily.AUTO, PromptTemplateFamily.UNRESOLVED -> throw IllegalArgumentException(
                "Prompt template is unresolved/unsupported for this model. Select ChatML, TinyLlama/Zephyr, Phi-3, Llama-3, or Raw explicitly in Drivers.",
            )
        }
    }

    fun stripTrailingStopTokens(
        text: String,
        template: PromptTemplateFamily,
        extraStops: List<String> = emptyList(),
    ): String {
        var cleaned = text.trim()
        for (stop in (stopSequences(template) + extraStops).distinct()) {
            if (stop.isEmpty()) continue
            val idx = cleaned.indexOf(stop)
            if (idx >= 0) {
                cleaned = cleaned.substring(0, idx).trim()
            }
        }
        return cleaned
    }
}

/**
 * Local offline GGUF bridge driver diagnostics, multi-port loopback auto-discovery,
 * and Phi-3-mini launch command generator (strictly 127.0.0.1 / zero cloud / zero DCL).
 */
object QazLocalInferenceDriver {

    val DEFAULT_SCAN_PORTS: List<Int> = listOf(8080, 11434, 1234, 8000)

    fun detectEndpoint(serverUrl: String): LoopbackPortDiscovery? {
        if (!LocalLlmBridge.isLoopbackUrl(serverUrl)) return null
        val cleanBase = serverUrl.trimEnd('/')
        val port = runCatching { URL(cleanBase).port }.getOrDefault(-1).let { if (it > 0) it else 80 }
        val models = linkedSetOf<String>()
        var kind = LoopbackDriverKind.NONE
        var healthDetail = ""

        // 1. Check llama.cpp /health and /props
        httpGet(cleanBase, "/health")?.let { (code, body) ->
            if (code in 200..299) {
                kind = LoopbackDriverKind.LLAMA_CPP_SERVER
                val status = runCatching { JSONObject(body).optString("status") }.getOrDefault("")
                healthDetail = if (status.isNotBlank()) "llama.cpp /health=$status" else "HTTP $code /health"
            }
        }
        httpGet(cleanBase, "/props")?.let { (code, body) ->
            if (code in 200..299) {
                kind = LoopbackDriverKind.LLAMA_CPP_SERVER
                runCatching {
                    val obj = JSONObject(body)
                    val modelPath = obj.optString("model_path").takeIf { it.isNotBlank() }
                        ?: obj.optJSONObject("default_generation_settings")?.optString("model")?.takeIf { it.isNotBlank() }
                    modelPath?.substringAfterLast('/')?.substringAfterLast('\\')
                        ?.takeIf { it.isNotBlank() }
                        ?.let { models.add(it) }
                }
                if (healthDetail.isBlank()) healthDetail = "llama.cpp /props OK"
            }
        }

        // 2. Check Ollama /api/tags
        httpGet(cleanBase, "/api/tags")?.let { (code, body) ->
            if (code in 200..299) {
                if (kind == LoopbackDriverKind.NONE) kind = LoopbackDriverKind.OLLAMA
                runCatching {
                    val arr = JSONObject(body).optJSONArray("models")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            arr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { models.add(it) }
                        }
                    }
                }
                if (healthDetail.isBlank()) healthDetail = "Ollama /api/tags (${models.size} models)"
            }
        }

        // 3. Check OpenAI-compatible /v1/models (llama.cpp server, LM Studio, LocalAI, Ollama)
        httpGet(cleanBase, "/v1/models")?.let { (code, body) ->
            if (code in 200..299) {
                if (kind == LoopbackDriverKind.NONE) kind = LoopbackDriverKind.OPENAI_COMPAT
                runCatching {
                    val data = JSONObject(body).optJSONArray("data")
                    if (data != null) {
                        for (i in 0 until data.length()) {
                            data.optJSONObject(i)?.optString("id")?.takeIf { it.isNotBlank() }?.let { models.add(it) }
                        }
                    }
                }
                if (healthDetail.isBlank()) healthDetail = "OpenAI /v1/models (${models.size} models)"
            }
        }

        if (kind == LoopbackDriverKind.NONE) return null
        return LoopbackPortDiscovery(
            url = cleanBase,
            port = port,
            driverKind = kind,
            models = models.toList(),
            healthDetail = healthDetail.ifBlank { "${kind.label} ready on $cleanBase" },
        )
    }

    fun scanLoopbackPorts(ports: List<Int> = DEFAULT_SCAN_PORTS): List<LoopbackPortDiscovery> {
        val found = mutableListOf<LoopbackPortDiscovery>()
        for (port in ports) {
            val discovery = detectEndpoint("http://127.0.0.1:$port")
            if (discovery != null) found.add(discovery)
        }
        return found
    }

    fun diagnose(
        manifest: OfflineLlmManifest?,
        config: QazInferenceConfig,
        availableRamBytes: Long?,
        localServerUrl: String,
        localServerReachable: Boolean?,
        activeDriverKind: LoopbackDriverKind,
        loopbackModels: List<String>,
    ): QazDriverDiagnostics {
        val modelFile = manifest?.fileName?.takeIf { it.endsWith(".gguf", ignoreCase = true) }
            ?: "Phi-3-mini-4k-instruct-q4.gguf"
        val resolvedTemplate = QazChatTemplateFormatter.resolveTemplate(
            preferred = config.templateFamily,
            manifest = manifest,
            modelName = loopbackModels.firstOrNull() ?: modelFile,
        )
        val ctx = QazRuntimeCapabilityMatrix.resolveDeviceBoundedContext(
            requested = config.contextLength,
            manifest = manifest,
            availableRamBytes = availableRamBytes,
        )
        val threads = config.threads.coerceIn(1, 8)
        val tplFlag = when (resolvedTemplate) {
            PromptTemplateFamily.CHATML -> "chatml"
            PromptTemplateFamily.TINYLLAMA_ZEPHYR -> "zephyr"
            PromptTemplateFamily.LLAMA3 -> "llama3"
            PromptTemplateFamily.PHI3 -> "phi3"
            PromptTemplateFamily.RAW, PromptTemplateFamily.AUTO, PromptTemplateFamily.UNRESOLVED -> "chatml"
        }
        val llamaCmd = "llama-server -m $modelFile --host 127.0.0.1 --port 8080 -c $ctx -t $threads --chat-template $tplFlag"
        val adbReverse = "adb reverse tcp:8080 tcp:8080"
        val ollamaCmd = "ollama run phi3:mini  # binds http://127.0.0.1:11434"
        val ramFit = QazRuntimeCapabilityMatrix.evaluateMemoryFit(manifest, ctx, availableRamBytes)?.summary
            ?: OfflineModelInspector.buildRamAdvisory(manifest, availableRamBytes)
            ?: "Phi-3 Mini Q4_K_M (~2.2 GB file, MIT) defaults to 2048 ctx on phone (~2.9–3.2 GB RAM) or zero phone RAM via USB PC bridge (adb reverse tcp:8080)."
        val effectiveKind = if (localServerReachable == true && activeDriverKind == LoopbackDriverKind.NONE) {
            LoopbackDriverKind.OPENAI_COMPAT
        } else {
            activeDriverKind
        }
        return QazDriverDiagnostics(
            embeddedJniAvailable = NativeLlamaBridge.isAvailable(),
            embeddedJniStatus = NativeLlamaBridge.abiStatusDetail(),
            activeDriverKind = effectiveKind,
            endpointUrl = localServerUrl,
            detectedModels = loopbackModels,
            resolvedTemplate = resolvedTemplate,
            ramFitNote = ramFit,
            llamaServerLaunchCmd = llamaCmd,
            adbReverseCmd = adbReverse,
            ollamaBridgeCmd = ollamaCmd,
        )
    }

    private fun httpGet(baseUrl: String, path: String): Pair<Int, String>? = runCatching {
        val conn = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 900
            readTimeout = 1200
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText().take(32_768) }.orEmpty()
            code to body
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
