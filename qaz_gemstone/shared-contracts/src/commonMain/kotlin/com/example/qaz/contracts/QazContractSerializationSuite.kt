package com.example.qaz.contracts

/**
 * Qphase 45 & Remaster v2.0 RV2.01: Platform-Neutral Contract Serialization & Compatibility Suite.
 *
 * Strictly pure Kotlin (`commonMain`): zero `android.*`, `androidx.*`, `java.*`, or `org.json.*` imports.
 * Provides deterministic versioned JSON serialization/deserialization for platform-neutral
 * QAZ contracts with forward-compatible unknown-field preservation and schema version gates.
 */
data class QazVersionedContractEnvelope(
    val schemaVersion: Int,
    val contractApiVersion: String,
    val contractType: String,
    val applicationId: String,
    val displayBetaVersion: String,
    val releaseOrdinal: Int,
    val monotonicPackageCode: Int,
    val payload: Map<String, String> = emptyMap(),
    val preservedUnknownFields: Map<String, String> = emptyMap(),
)

data class QazContractCompatibilityResult(
    val passed: Boolean,
    val checkedVectors: Int,
    val details: List<String>,
)

object QazContractSerializationSuite {

    const val CURRENT_SCHEMA_VERSION: Int = 1

    private val knownTopLevelKeys: Set<String> = setOf(
        "schemaVersion",
        "contractApiVersion",
        "contractType",
        "applicationId",
        "displayBetaVersion",
        "releaseOrdinal",
        "monotonicPackageCode",
    )

    fun serialize(envelope: QazVersionedContractEnvelope): String {
        require(envelope.schemaVersion >= 1) { "schemaVersion must be >= 1" }
        val entries = linkedMapOf<String, String>()
        entries["schemaVersion"] = envelope.schemaVersion.toString()
        entries["contractApiVersion"] = envelope.contractApiVersion
        entries["contractType"] = envelope.contractType
        entries["applicationId"] = envelope.applicationId
        entries["displayBetaVersion"] = envelope.displayBetaVersion
        entries["releaseOrdinal"] = envelope.releaseOrdinal.toString()
        entries["monotonicPackageCode"] = envelope.monotonicPackageCode.toString()
        envelope.payload.entries.sortedBy { it.key }.forEach { (k, v) -> entries["payload.$k"] = v }
        envelope.preservedUnknownFields.entries.sortedBy { it.key }.forEach { (k, v) ->
            if (k !in knownTopLevelKeys && !k.startsWith("payload.")) {
                entries[k] = v
            }
        }
        return buildString {
            append("{")
            entries.entries.forEachIndexed { idx, (k, v) ->
                if (idx > 0) append(",")
                append("\"").append(escapeJson(k)).append("\":\"").append(escapeJson(v)).append("\"")
            }
            append("}")
        }
    }

    fun deserialize(rawJson: String): Result<QazVersionedContractEnvelope> = runCatching {
        val map = parseFlatJsonObject(rawJson)
        val schemaVer = map["schemaVersion"]?.toIntOrNull()
            ?: throw IllegalArgumentException("Missing or invalid schemaVersion")
        require(schemaVer >= 1) { "Rejected invalid schemaVersion=$schemaVer" }

        val apiVer = map["contractApiVersion"]
            ?: throw IllegalArgumentException("Missing contractApiVersion")
        require(QazContractVersionPolicy.isCompatibleMajor(apiVer)) {
            "Incompatible contractApiVersion major: $apiVer (expected ${QazContractVersionPolicy.CONTRACT_API_VERSION})"
        }

        val ordinal = map["releaseOrdinal"]?.toIntOrNull()
            ?: throw IllegalArgumentException("Missing releaseOrdinal")
        require(ordinal >= QazContractVersionPolicy.MIN_RELEASE_ORDINAL) {
            "releaseOrdinal below floor: $ordinal"
        }

        val pkgCode = map["monotonicPackageCode"]?.toIntOrNull()
            ?: throw IllegalArgumentException("Missing monotonicPackageCode")

        val payload = linkedMapOf<String, String>()
        val unknown = linkedMapOf<String, String>()
        map.forEach { (k, v) ->
            when {
                k in knownTopLevelKeys -> Unit
                k.startsWith("payload.") -> payload[k.removePrefix("payload.")] = v
                else -> unknown[k] = v
            }
        }

        QazVersionedContractEnvelope(
            schemaVersion = schemaVer,
            contractApiVersion = apiVer,
            contractType = map["contractType"].orEmpty().ifBlank { "identity" },
            applicationId = map["applicationId"].orEmpty(),
            displayBetaVersion = map["displayBetaVersion"].orEmpty(),
            releaseOrdinal = ordinal,
            monotonicPackageCode = pkgCode,
            payload = payload,
            preservedUnknownFields = unknown,
        )
    }

    fun runSelfCompatibilitySuite(): QazContractCompatibilityResult {
        val details = mutableListOf<String>()
        var ok = true

        // Vector 1: Canonical round-trip serialization
        val v1 = QazVersionedContractEnvelope(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            contractApiVersion = QazContractVersionPolicy.CONTRACT_API_VERSION,
            contractType = "app_identity",
            applicationId = "com.aistudio.qazgemstone.kxmpzq",
            displayBetaVersion = QazContractVersionPolicy.formatBetaLabelPure(100),
            releaseOrdinal = 100,
            monotonicPackageCode = QazContractVersionPolicy.MIN_OBSERVED_ANDROID_VERSION_CODE,
            payload = mapOf("surface" to "android_handheld", "offlineFirst" to "true"),
        )
        val roundTripped = deserialize(serialize(v1)).getOrNull()
        val vec1Pass = roundTripped == v1
        if (!vec1Pass) ok = false
        details += "${if (vec1Pass) "[PASS]" else "[FAIL]"} Vector 1: Canonical identity round-trip serialization"

        // Vector 2: Forward-compatibility with future unknown fields + schemaVersion=2
        val futureJson = """{"schemaVersion":"2","contractApiVersion":"1.2.0","contractType":"future_sync","applicationId":"com.aistudio.qazgemstone.kxmpzq","displayBetaVersion":"Beta_Version 1.0","releaseOrdinal":"100","monotonicPackageCode":"24","futureEvolutionFlag":"qe_ready","payload.mode":"hybrid"}"""
        val futureParsed = deserialize(futureJson).getOrNull()
        val vec2Pass = futureParsed != null &&
            futureParsed.schemaVersion == 2 &&
            futureParsed.preservedUnknownFields["futureEvolutionFlag"] == "qe_ready" &&
            futureParsed.payload["mode"] == "hybrid"
        if (!vec2Pass) ok = false
        details += "${if (vec2Pass) "[PASS]" else "[FAIL]"} Vector 2: Forward-compatible unknown-field preservation"

        // Vector 3: Reject incompatible major contract API version (2.0.0)
        val badMajorJson = """{"schemaVersion":"1","contractApiVersion":"2.0.0","contractType":"broken","applicationId":"x","displayBetaVersion":"Beta_Version 1.0","releaseOrdinal":"100","monotonicPackageCode":"24"}"""
        val vec3Pass = deserialize(badMajorJson).isFailure
        if (!vec3Pass) ok = false
        details += "${if (vec3Pass) "[PASS]" else "[FAIL]"} Vector 3: Reject incompatible major contractApiVersion=2.0.0"

        return QazContractCompatibilityResult(
            passed = ok,
            checkedVectors = 3,
            details = details,
        )
    }

    fun formatCliReport(result: QazContractCompatibilityResult): String = buildString {
        appendLine("=== QAZ PLATFORM-NEUTRAL CONTRACT SERIALIZATION SUITE (KMP :shared-contracts) ===")
        appendLine("Purity  : 100% Pure Kotlin commonMain · API=${QazContractVersionPolicy.CONTRACT_API_VERSION}")
        appendLine("Result  : ${if (result.passed) "ALL PASSED" else "FAILED"} (${result.checkedVectors} compatibility vectors)")
        result.details.forEach { appendLine("  $it") }
        append("Usage: qaz-contracts [verify|sample]")
    }

    private fun escapeJson(raw: String): String = buildString(raw.length + 4) {
        for (ch in raw) {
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

    private fun parseFlatJsonObject(raw: String): Map<String, String> {
        val s = raw.trim()
        require(s.startsWith("{") && s.endsWith("}")) { "Expected JSON object" }
        val out = linkedMapOf<String, String>()
        var i = 1
        val end = s.length - 1

        fun skipWs() {
            while (i < end && s[i].isWhitespace()) i++
        }

        fun readQuoted(): String {
            require(i < end && s[i] == '"') { "Expected opening quote at $i" }
            i++
            val sb = StringBuilder()
            while (i < end) {
                val c = s[i++]
                if (c == '\\') {
                    require(i < end) { "Dangling escape" }
                    val esc = s[i++]
                    when (esc) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        else -> sb.append(esc)
                    }
                } else if (c == '"') {
                    return sb.toString()
                } else {
                    sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string literal")
        }

        skipWs()
        while (i < end) {
            val key = readQuoted()
            skipWs()
            require(i < end && s[i] == ':') { "Expected ':' after key '$key'" }
            i++
            skipWs()
            val value = readQuoted()
            out[key] = value
            skipWs()
            if (i < end && s[i] == ',') {
                i++
                skipWs()
            } else {
                break
            }
        }
        return out
    }
}
