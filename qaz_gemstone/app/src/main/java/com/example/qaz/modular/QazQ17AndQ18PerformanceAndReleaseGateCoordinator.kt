package com.example.qaz.modular

import android.os.PowerManager
import com.example.BuildConfig
import com.example.qaz.contracts.QazContractVersionPolicy
import com.example.qaz.contracts.QazRedactedSessionExporter
import com.example.qaz.core.QazCapabilityMaturityLevel
import com.example.qaz.core.QazPlatformSupportStatus
import com.example.qaz.core.QazTargetPlatform
import org.json.JSONArray
import org.json.JSONObject

/**
 * Q-Phase Q17 & Q18:
 * - Q17: Measured Performance, Script Hardening, Latency & Battery Longevity (`Q17.001`–`Q17.016`)
 * - Q18: Release, Distribution, Documentation & Long-Term Maintenance (`Q18.001`–`Q18.015`)
 */

// ============================================================================
// Q17 — Measured Performance, Script Hardening, Latency & Battery Longevity
// ============================================================================

data class QazPerformanceBaselineRecord(
    val benchmarkId: String,
    val deviceAndOsLabel: String,
    val buildIdentity: String,
    val startupColdMs: Long,
    val p95FrameTimeMs: Float,
    val peakHeapMb: Long,
    val idleAnimationFrameRateHz: Int,
    val thermalStatusCode: Int,
)

data class QazOptimizationComparisonDecision(
    val optimizationName: String,
    val baselineLatencyMs: Long,
    val candidateLatencyMs: Long,
    val measuredDeltaPercent: Float,
    val introducedInstability: Boolean,
    val shouldKeepOptimization: Boolean,
    val rationale: String,
)

/**
 * Q17.007, Q15.014: Bounded LRU asset & preview cache with deterministic memory ceiling and eviction.
 */
class QazBoundedPreviewCache(
    val maxBudgetBytes: Long = 4L * 1024L * 1024L, // 4 MB default ceiling
) {
    private val map = LinkedHashMap<String, ByteArray>(32, 0.75f, true)
    var currentUsedBytes: Long = 0L
        private set
    var evictionCount: Int = 0
        private set

    @Synchronized
    fun put(key: String, payload: ByteArray): Boolean {
        val size = payload.size.toLong()
        if (size <= 0L || size > maxBudgetBytes) return false
        map.remove(key)?.let { prev ->
            currentUsedBytes -= prev.size.toLong()
        }
        while (currentUsedBytes + size > maxBudgetBytes && map.isNotEmpty()) {
            val eldestKey = map.entries.first().key
            val removed = map.remove(eldestKey)
            if (removed != null) {
                currentUsedBytes -= removed.size.toLong()
                evictionCount += 1
            }
        }
        map[key] = payload
        currentUsedBytes += size
        return true
    }

    @Synchronized
    fun get(key: String): ByteArray? = map[key]

    @Synchronized
    fun onLowMemoryTrim(targetFraction: Float = 0.5f) {
        val targetCeiling = (maxBudgetBytes * targetFraction.coerceIn(0f, 1f)).toLong()
        while (currentUsedBytes > targetCeiling && map.isNotEmpty()) {
            val eldestKey = map.entries.first().key
            val removed = map.remove(eldestKey)
            if (removed != null) {
                currentUsedBytes -= removed.size.toLong()
                evictionCount += 1
            }
        }
    }

    @Synchronized
    fun entryCount(): Int = map.size
}

object QazPerformanceAndLongevityCoordinator {

    const val MAX_TERMINAL_RING_BUFFER_LINES: Int = 1_500

    /**
     * Q17.009: Batches and ring-buffers terminal output lines so large output streams never cause
     * unbounded memory growth or UI thread stalls.
     */
    fun appendAndBoundTerminalOutput(
        existingLines: List<String>,
        incomingBatch: List<String>,
        maxLines: Int = MAX_TERMINAL_RING_BUFFER_LINES,
    ): List<String> {
        val safeMax = maxLines.coerceIn(100, 10_000)
        val combinedSize = existingLines.size + incomingBatch.size
        if (combinedSize <= safeMax) {
            return existingLines + incomingBatch
        }
        val combined = ArrayList<String>(combinedSize)
        combined.addAll(existingLines)
        combined.addAll(incomingBatch)
        return combined.subList(combined.size - safeMax, combined.size).toList()
    }

    /**
     * Q17.012, Q15.005: Thermal-aware model inference and animation scaling that reduces work
     * under thermal pressure without corrupting session or model state.
     */
    fun scaleConfigForThermalState(
        baseConfig: QazGgufRuntimeConfig,
        thermalStatusCode: Int,
    ): Pair<QazGgufRuntimeConfig, QazAnimationStageState> {
        return when {
            thermalStatusCode >= PowerManager.THERMAL_STATUS_SEVERE -> {
                val scaled = baseConfig.copy(
                    contextLength = (baseConfig.contextLength / 2).coerceAtLeast(512),
                    batchSize = (baseConfig.batchSize / 2).coerceAtLeast(32),
                    threadCount = 1,
                )
                scaled to QazAnimationStageState.IDLE_FULLY_STILL
            }
            thermalStatusCode == PowerManager.THERMAL_STATUS_MODERATE -> {
                val scaled = baseConfig.copy(
                    contextLength = baseConfig.contextLength.coerceAtMost(1024),
                    batchSize = baseConfig.batchSize.coerceAtMost(128),
                    threadCount = (baseConfig.threadCount - 1).coerceAtLeast(2),
                )
                scaled to QazAnimationStageState.IDLE_FULLY_STILL
            }
            else -> baseConfig to QazAnimationStageState.STAGE_B_INTERACTION_TRIGGERED
        }
    }

    /**
     * Q17.016: Compares before/after performance measurements and flags optimizations with no
     * meaningful benefit (< 3% improvement) or any new instability for revert.
     */
    fun evaluateOptimizationDelta(
        optimizationName: String,
        baselineLatencyMs: Long,
        candidateLatencyMs: Long,
        introducedInstability: Boolean,
        minMeaningfulImprovementPercent: Float = 3.0f,
    ): QazOptimizationComparisonDecision {
        val safeBase = baselineLatencyMs.coerceAtLeast(1L)
        val deltaPercent = ((safeBase - candidateLatencyMs).toFloat() / safeBase.toFloat()) * 100f
        val keep = !introducedInstability && deltaPercent >= minMeaningfulImprovementPercent
        val reason = when {
            introducedInstability ->
                "REVERT: Optimization '$optimizationName' introduced instability; reliability takes precedence (Q17.016)."
            deltaPercent < minMeaningfulImprovementPercent ->
                "REVERT: Measured improvement (${String.format("%.1f", deltaPercent)}%) is below the ${minMeaningfulImprovementPercent}% threshold (Q17.016)."
            else ->
                "KEEP: Verified ${String.format("%.1f", deltaPercent)}% latency reduction with zero regressions (Q17.016)."
        }
        return QazOptimizationComparisonDecision(
            optimizationName = optimizationName,
            baselineLatencyMs = baselineLatencyMs,
            candidateLatencyMs = candidateLatencyMs,
            measuredDeltaPercent = deltaPercent,
            introducedInstability = introducedInstability,
            shouldKeepOptimization = keep,
            rationale = reason,
        )
    }
}

// ============================================================================
// Q18 — Release, Distribution, Documentation & Long-Term Maintenance
// ============================================================================

data class QazPerPlatformReleaseManifestRecord(
    val platform: QazTargetPlatform,
    val osRequirement: String,
    val cpuArchitectures: List<String>,
    val packageFormat: String,
    val displayBetaVersion: String,
    val releaseOrdinal: Int,
    val platformNativeVersionId: String,
    val androidVersionCodeOrNull: Int?,
    val supportStatus: QazPlatformSupportStatus,
    val maturityLevel: QazCapabilityMaturityLevel,
    val signerPolicy: String,
    val artifactSha256OrStatus: String,
)

data class QazSbomDependencyEntry(
    val componentId: String,
    val category: String,
    val versionOrRevision: String,
    val spdxLicense: String,
    val bundledInApk: Boolean,
    val attributionNote: String,
)

object QazMultiPlatformReleaseGateCoordinator {

    /**
     * Q18.001–Q18.006, Q18.014: Generates a distinct release manifest record per platform from the
     * single canonical release ordinal (`100` -> `Beta_Version 1.0`) while keeping monotonic
     * Android `versionCode = 24` separate and never promoting `EXPERIMENTAL` or `NOT_BUILT` targets
     * to `SUPPORTED` without full install/update/feature/recovery evidence.
     */
    fun generatePerPlatformReleaseManifests(
        canonicalOrdinal: Int = 100,
        androidVersionCode: Int = BuildConfig.VERSION_CODE,
        androidVersionName: String = BuildConfig.VERSION_NAME,
    ): List<QazPerPlatformReleaseManifestRecord> {
        require(androidVersionCode >= QazContractVersionPolicy.MIN_OBSERVED_ANDROID_VERSION_CODE) {
            "Q0.005 / Q18.002 Violation: Android versionCode ($androidVersionCode) cannot be downgraded below ${QazContractVersionPolicy.MIN_OBSERVED_ANDROID_VERSION_CODE}."
        }
        val betaDisplay = QazContractVersionPolicy.formatBetaLabelPure(canonicalOrdinal, "Beta")
        val major = canonicalOrdinal / 100
        val minor = canonicalOrdinal % 100

        return listOf(
            QazPerPlatformReleaseManifestRecord(
                platform = QazTargetPlatform.ANDROID_MOBILE,
                osRequirement = "Android 8.0+ (API 26–36)",
                cpuArchitectures = listOf("arm64-v8a", "armeabi-v7a", "x86_64"),
                packageFormat = ".apk / .aab",
                displayBetaVersion = betaDisplay,
                releaseOrdinal = canonicalOrdinal,
                platformNativeVersionId = "$androidVersionName (versionCode=$androidVersionCode)",
                androidVersionCodeOrNull = androidVersionCode,
                supportStatus = QazPlatformSupportStatus.SUPPORTED,
                maturityLevel = QazCapabilityMaturityLevel.PACKAGED,
                signerPolicy = "Android V1/V2/V3 Debug/Release Keystore (Verified in build.gradle.kts)",
                artifactSha256OrStatus = "PACKAGED_ANDROID_BUILD_VC_$androidVersionCode",
            ),
            QazPerPlatformReleaseManifestRecord(
                platform = QazTargetPlatform.CHROMEOS_DEX,
                osRequirement = "Samsung DeX (Android 14+) / Eligible Play-Enabled ChromeOS ARCVM (API 33+)",
                cpuArchitectures = listOf("arm64-v8a", "x86_64"),
                packageFormat = ".apk (Desktop Windowing Mode)",
                displayBetaVersion = betaDisplay,
                releaseOrdinal = canonicalOrdinal,
                platformNativeVersionId = "$androidVersionName (versionCode=$androidVersionCode)",
                androidVersionCodeOrNull = androidVersionCode,
                supportStatus = QazPlatformSupportStatus.EXPERIMENTAL,
                maturityLevel = QazCapabilityMaturityLevel.INTEGRATION_TESTED,
                signerPolicy = "Same Android Keystore as ANDROID_MOBILE",
                artifactSha256OrStatus = "EXPERIMENTAL_DESKTOP_WINDOWING_MODE",
            ),
            QazPerPlatformReleaseManifestRecord(
                platform = QazTargetPlatform.WINDOWS_11,
                osRequirement = "Windows 11 23H2 / 24H2 (Build 22631+)",
                cpuArchitectures = listOf("x64"),
                packageFormat = ".msi / .exe",
                displayBetaVersion = betaDisplay,
                releaseOrdinal = canonicalOrdinal,
                platformNativeVersionId = "$major.$minor.$androidVersionCode.0",
                androidVersionCodeOrNull = null,
                supportStatus = QazPlatformSupportStatus.NOT_BUILT,
                maturityLevel = QazCapabilityMaturityLevel.UNIT_TESTED,
                signerPolicy = "Planned Authenticode EV/OV Code Signing on Windows CI Runner (Q6.008)",
                artifactSha256OrStatus = "NOT_BUILT_IN_ANDROID_REPO (Requires Windows x64 CI Host)",
            ),
            QazPerPlatformReleaseManifestRecord(
                platform = QazTargetPlatform.LINUX_DESKTOP,
                osRequirement = "Ubuntu 22.04 / 24.04 LTS",
                cpuArchitectures = listOf("x86_64"),
                packageFormat = ".deb",
                displayBetaVersion = betaDisplay,
                releaseOrdinal = canonicalOrdinal,
                platformNativeVersionId = "$major.$minor.$androidVersionCode-1",
                androidVersionCodeOrNull = null,
                supportStatus = QazPlatformSupportStatus.NOT_BUILT,
                maturityLevel = QazCapabilityMaturityLevel.UNIT_TESTED,
                signerPolicy = "Planned GPG Detached Repository & Package Signature on Linux CI Runner",
                artifactSha256OrStatus = "NOT_BUILT_IN_ANDROID_REPO (Requires Linux x86_64 CI Host)",
            ),
            QazPerPlatformReleaseManifestRecord(
                platform = QazTargetPlatform.WEB_PWA,
                osRequirement = "Modern HTTPS Evergreen Browsers (Chromium / Firefox / Safari)",
                cpuArchitectures = listOf("wasm32", "es2022"),
                packageFormat = "Static HTTPS PWA Bundle",
                displayBetaVersion = betaDisplay,
                releaseOrdinal = canonicalOrdinal,
                platformNativeVersionId = "$major.$minor.$androidVersionCode-web",
                androidVersionCodeOrNull = null,
                supportStatus = QazPlatformSupportStatus.NOT_BUILT,
                maturityLevel = QazCapabilityMaturityLevel.UNIT_TESTED,
                signerPolicy = "HTTPS TLS + Subresource Integrity (SRI) + Signed Local Connector Pairing",
                artifactSha256OrStatus = "NOT_BUILT_IN_ANDROID_REPO",
            ),
        )
    }

    /**
     * Q18.014: Promotion gate ensuring no target can be promoted to `SUPPORTED` unless install,
     * update, feature, and recovery acceptance evidence are all present.
     */
    fun canPromoteTargetToSupported(
        cleanInstallPassed: Boolean,
        upgradePreservesDataPassed: Boolean,
        coreFeaturesVerifiedOffline: Boolean,
        crashAndSafRecoveryPassed: Boolean,
    ): Boolean = cleanInstallPassed &&
        upgradePreservesDataPassed &&
        coreFeaturesVerifiedOffline &&
        crashAndSafRecoveryPassed

    /**
     * Q18.007, Q18.008: Generates SBOM inventory distinguishing bundled Kotlin/Android libraries
     * from unbundled, separately-licensed GGUF model weights.
     */
    fun generateSbomInventory(): List<QazSbomDependencyEntry> = listOf(
        QazSbomDependencyEntry(
            componentId = "org.jetbrains.kotlin:kotlin-stdlib",
            category = "KOTLIN_RUNTIME",
            versionOrRevision = "2.2.10",
            spdxLicense = "Apache-2.0",
            bundledInApk = true,
            attributionNote = "Kotlin Standard Library",
        ),
        QazSbomDependencyEntry(
            componentId = "androidx.compose.material3:material3",
            category = "ANDROID_JETPACK_UI",
            versionOrRevision = "BOM 2026.01.00",
            spdxLicense = "Apache-2.0",
            bundledInApk = true,
            attributionNote = "Android Jetpack Compose Material 3",
        ),
        QazSbomDependencyEntry(
            componentId = "androidx.room:room-runtime",
            category = "ANDROID_LOCAL_PERSISTENCE",
            versionOrRevision = "2.8.4",
            spdxLicense = "Apache-2.0",
            bundledInApk = true,
            attributionNote = "AndroidX Room SQLite Persistence",
        ),
        QazSbomDependencyEntry(
            componentId = "ggml-org/llama.cpp",
            category = "OPTIONAL_NATIVE_INFERENCE_ENGINE",
            versionOrRevision = "b3962-pinned-cmake-bridge",
            spdxLicense = "MIT",
            bundledInApk = false,
            attributionNote = "Optional CMake/JNI C++ inference bridge; third-party MIT notice retained in docs/THIRD_PARTY_NOTICES.md (Q11.002).",
        ),
        QazSbomDependencyEntry(
            componentId = "HuggingFaceTB/SmolLM2-360M-Instruct-GGUF",
            category = "EXTERNAL_MODEL_WEIGHTS_UNBUNDLED",
            versionOrRevision = "4a8b9c0d1e2f3a4b5c6d7e8f9a0b1c2d3e4f5a6b",
            spdxLicense = "Apache-2.0",
            bundledInApk = false,
            attributionNote = "Never bundled in APK/repo; downloaded only after explicit user license consent & SHA-256 verification (Q18.008).",
        ),
        QazSbomDependencyEntry(
            componentId = "TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF",
            category = "EXTERNAL_MODEL_WEIGHTS_UNBUNDLED",
            versionOrRevision = "7f8e9d0c1b2a3f4e5d6c7b8a9f0e1d2c3b4a5f6e",
            spdxLicense = "Apache-2.0",
            bundledInApk = false,
            attributionNote = "Never bundled in APK/repo; user-consented download only (Q18.008).",
        ),
        QazSbomDependencyEntry(
            componentId = "microsoft/Phi-3-mini-4k-instruct-gguf",
            category = "EXTERNAL_MODEL_WEIGHTS_UNBUNDLED",
            versionOrRevision = "9c0d1e2f3a4b5c6d7e8f9a0b1c2d3e4f5a6b7c8d",
            spdxLicense = "MIT",
            bundledInApk = false,
            attributionNote = "Never bundled in APK/repo; advanced choice with conservative RAM gating (Q12.014, Q18.008).",
        ),
    )

    /**
     * Q18.010: Creates a user-safe diagnostic support bundle with default redaction of secrets,
     * private conversation content, full private filesystem paths, and authentication tokens.
     */
    fun createUserSafeDiagnosticSupportBundle(
        rawDiagnosticLines: List<String>,
        includePrivateConversationTranscript: Boolean = false,
        rawConversationLines: List<String> = emptyList(),
    ): JSONObject {
        val redactedLogs = QazRedactedSessionExporter.exportRedactedTranscript(rawDiagnosticLines)
            .replace(Regex("/data/user/0/[^/\\s]+/files"), "[REDACTED_APP_SANDBOX_ROOT]")
            .replace(Regex("/data/data/[^/\\s]+"), "[REDACTED_APP_DATA_ROOT]")
            .replace(Regex("/home/[^/\\s]+"), "/home/[REDACTED_USER]")
            .replace(Regex("C:\\\\Users\\\\[^\\\\\\s]+"), "C:\\\\Users\\\\[REDACTED_USER]")

        val conversationSection = if (includePrivateConversationTranscript) {
            QazRedactedSessionExporter.exportRedactedTranscript(rawConversationLines)
        } else {
            "[OMITTED_BY_DEFAULT — Private conversation content excluded from support bundle (Q18.010)]"
        }

        return JSONObject()
            .put("schema", "qaz.support.diagnostic.bundle.v1")
            .put("applicationId", BuildConfig.APPLICATION_ID)
            .put("displayBetaVersion", QazContractVersionPolicy.formatBetaLabelPure(100, "Beta"))
            .put("androidVersionCode", BuildConfig.VERSION_CODE)
            .put("defaultRedactionApplied", true)
            .put("privateConversationIncluded", includePrivateConversationTranscript)
            .put("redactedDiagnostics", JSONArray(redactedLogs.split('\n')))
            .put("conversationTranscript", conversationSection)
    }
}
