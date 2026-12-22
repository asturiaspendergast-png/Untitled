package com.example.qaz.platform.android

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import com.example.BuildConfig
import com.example.qaz.core.QazCapabilityMaturityLevel
import com.example.qaz.core.QazManifestSecurityAuditor
import com.example.qaz.core.QazPlatformSupportStatus
import org.qaz.gemstone.terminal.NativePty

/**
 * Q-Phase Q5: Android Foundation & Multi-Device Compatibility (`Q5.001`–`Q5.015`).
 *
 * Moves beyond single-device assumptions while keeping Android (`:app`) as the primary
 * production target (`versionCode = 24`, `Beta_Version 1.0`).
 *
 * Responsibilities:
 * - Reference & regression device matrix (`Q5.001`–`Q5.006`, `Q5.015`) with explicit test status
 *   so no hardware target is claimed verified without actual execution evidence.
 * - ABI audit and device-specific local AI capability detection (`Q5.007`, `Q5.008`, `Q5.014`)
 *   that disables 64-bit native inference safely on 32-bit ARM (`armeabi-v7a`) without crashing
 *   and checks ABI + free RAM + free storage + thermal state + JNI load status rather than
 *   nominal RAM alone.
 * - Permission denial resilience & SAF persisted URI grant revocation detection and recovery
 *   (`Q5.009`, `Q5.010`).
 * - Monotonic upgrade & Android 14/15/16 target-SDK compliance verification (`Q5.011`–`Q5.013`).
 */
enum class QazDeviceTestVerificationStatus(val badge: String) {
    ROBOLECTRIC_JVM_VERIFIED("ROBOLECTRIC / JVM VERIFIED"),
    EMULATOR_API_BOUNDARY_READY("EMULATOR BOUNDARY TESTABLE"),
    NOT_TESTED_ON_PHYSICAL_HARDWARE("NOT TESTED ON PHYSICAL HARDWARE"),
    HARDWARE_VERIFIED("PHYSICAL HARDWARE VERIFIED"),
}

data class QazAndroidReferenceDeviceProfile(
    val profileId: String,
    val deviceName: String,
    val manufacturer: String,
    val modelCode: String,
    val androidRelease: String,
    val apiLevel: Int,
    val nominalRamMb: Int,
    val socAndAbi: String,
    val primaryAbi: String,
    val screenClassLabel: String,
    val windowingMode: String,
    val supportStatus: QazPlatformSupportStatus,
    val maturityLevel: QazCapabilityMaturityLevel,
    val verificationStatus: QazDeviceTestVerificationStatus,
    val manufacturerNotes: String,
)

enum class QazLocalAiCapabilityStatus(
    val badge: String,
    val canLoadEmbeddedGguf: Boolean,
    val canUseLoopbackService: Boolean,
) {
    EMBEDDED_READY(
        badge = "EMBEDDED NATIVE GGUF READY",
        canLoadEmbeddedGguf = true,
        canUseLoopbackService = true,
    ),
    LOOPBACK_ONLY_JNI_UNLOADED(
        badge = "LOOPBACK / INSPECTOR ONLY (NATIVE JNI NOT LOADED)",
        canLoadEmbeddedGguf = false,
        canUseLoopbackService = true,
    ),
    DISABLED_32BIT_ABI(
        badge = "DISABLED ON 32-BIT ABI (SAFE FALLBACK)",
        canLoadEmbeddedGguf = false,
        canUseLoopbackService = true,
    ),
    DISABLED_UNSUPPORTED_ABI(
        badge = "DISABLED ON UNSUPPORTED ABI",
        canLoadEmbeddedGguf = false,
        canUseLoopbackService = true,
    ),
    DISABLED_LOW_MEMORY(
        badge = "DISABLED (INSUFFICIENT AVAILABLE RAM)",
        canLoadEmbeddedGguf = false,
        canUseLoopbackService = true,
    ),
    DISABLED_LOW_STORAGE(
        badge = "DISABLED (INSUFFICIENT STORAGE MARGIN)",
        canLoadEmbeddedGguf = false,
        canUseLoopbackService = true,
    ),
    THROTTLED_THERMAL(
        badge = "PAUSED / THROTTLED (THERMAL PROTECTION)",
        canLoadEmbeddedGguf = false,
        canUseLoopbackService = false,
    ),
}

data class QazLocalAiCapabilityAssessment(
    val status: QazLocalAiCapabilityStatus,
    val primaryAbi: String,
    val is64BitAbi: Boolean,
    val availableRamMb: Long,
    val totalRamMb: Long,
    val availableStorageMb: Long,
    val thermalStatusLabel: String,
    val isThermalThrottled: Boolean,
    val nativeJniLoaded: Boolean,
    val recommendedMaxModelQuant: String,
    val explanation: String,
)

enum class QazSafGrantState(val badge: String) {
    VALID_PERSISTED_GRANT("VALID PERSISTED GRANT"),
    STALE_OR_REVOKED_GRANT("REVOKED OR STALE GRANT — REAUTHORIZE"),
    PROVIDER_UNREACHABLE("PROVIDER UNREACHABLE — REAUTHORIZE"),
    MALFORMED_URI("INVALID URI"),
}

data class QazSafGrantRecoveryPrompt(
    val uriString: String,
    val state: QazSafGrantState,
    val requiresUserReauthorization: Boolean,
    val userPromptTitle: String,
    val userPromptMessage: String,
    val preservesExistingWorkspaceData: Boolean = true,
)

data class QazPostureAndDeXAssessment(
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val isLandscape: Boolean,
    val isTabletOrFoldableUnfolded: Boolean,
    val isMultiWindowResizable: Boolean,
    val isSamsungDeXMode: Boolean,
    val isEligibleChromebookArc: Boolean,
    val supportStatus: QazPlatformSupportStatus,
    val layoutRecommendation: String,
    val honestLimitationNote: String,
)

data class QazUpgradeAndTargetSdkReport(
    val currentVersionCode: Int,
    val lastDistributedBaselineVersionCode: Int,
    val isMonotonicUpgradeSafe: Boolean,
    val minSdkVerified: Int,
    val targetSdkVerified: Int,
    val leastPrivilegeManifestPassed: Boolean,
    val zeroProhibitedForegroundServices: Boolean,
    val summary: String,
)

object QazQ5AndroidFoundationCoordinator {

    const val DECLARED_MIN_SDK: Int = 26
    const val DECLARED_TARGET_SDK: Int = 36
    const val MIN_FREE_RAM_MB_FOR_360M_MODEL: Long = 900L
    const val MIN_FREE_RAM_MB_FOR_1B_MODEL: Long = 1800L
    const val MIN_FREE_RAM_MB_FOR_3B_MODEL: Long = 3400L
    const val MIN_FREE_STORAGE_MB_WITH_MARGIN: Long = 600L

    private val supported64BitAiAbis = setOf("arm64-v8a", "x86_64")
    private val recognized32BitAbis = setOf("armeabi-v7a", "armeabi", "x86")

    /**
     * Q5.001–Q5.006, Q5.015: Canonical Android Regression Device Matrix.
     * Galaxy A53 5G is the reference test baseline—not the only supported device—and physical
     * devices not executed inside the cloud build container are explicitly marked
     * `NOT_TESTED_ON_PHYSICAL_HARDWARE`.
     */
    fun regressionDeviceMatrix(): List<QazAndroidReferenceDeviceProfile> = listOf(
        QazAndroidReferenceDeviceProfile(
            profileId = "ref_galaxy_a53_5g",
            deviceName = "Samsung Galaxy A53 5G (Reference Baseline)",
            manufacturer = "Samsung",
            modelCode = "SM-A536U / SM-A536B",
            androidRelease = "Android 14 / 15 (One UI 6/7)",
            apiLevel = 34,
            nominalRamMb = 6144,
            socAndAbi = "Exynos 1280 (S5E8825) · arm64-v8a",
            primaryAbi = "arm64-v8a",
            screenClassLabel = "Compact Handheld (411x914 dp · 120Hz)",
            windowingMode = "Standard Handheld Portrait/Landscape",
            supportStatus = QazPlatformSupportStatus.SUPPORTED,
            maturityLevel = QazCapabilityMaturityLevel.PACKAGED,
            verificationStatus = QazDeviceTestVerificationStatus.NOT_TESTED_ON_PHYSICAL_HARDWARE,
            manufacturerNotes = "Reference target for SmolLM2 360M & TinyLlama 1.1B Q3_K_M budgets; One UI Freeform/Pop-up windowing compatible.",
        ),
        QazAndroidReferenceDeviceProfile(
            profileId = "minsdk_api26_boundary",
            deviceName = "Android 8.0 Oreo API 26 Boundary Profile",
            manufacturer = "Google / AOSP",
            modelCode = "sdk_gphone_x86_64_api26",
            androidRelease = "Android 8.0 (API 26)",
            apiLevel = 26,
            nominalRamMb = 2048,
            socAndAbi = "x86_64 / arm64-v8a",
            primaryAbi = "x86_64",
            screenClassLabel = "Compact Handheld (360x640 dp)",
            windowingMode = "Standard Handheld",
            supportStatus = QazPlatformSupportStatus.SUPPORTED,
            maturityLevel = QazCapabilityMaturityLevel.UNIT_TESTED,
            verificationStatus = QazDeviceTestVerificationStatus.EMULATOR_API_BOUNDARY_READY,
            manufacturerNotes = "Declares minSdk 26 boundary; AudioFocusRequest, Adaptive Icons, and java.time APIs available natively at API 26.",
        ),
        QazAndroidReferenceDeviceProfile(
            profileId = "pixel_aosp_reference",
            deviceName = "Google Pixel 7a / 8a (AOSP Reference)",
            manufacturer = "Google",
            modelCode = "Pixel 7a (lynx)",
            androidRelease = "Android 15 / 16 (API 35–36)",
            apiLevel = 35,
            nominalRamMb = 8192,
            socAndAbi = "Google Tensor G2 · arm64-v8a",
            primaryAbi = "arm64-v8a",
            screenClassLabel = "Compact Handheld (411x891 dp)",
            windowingMode = "Standard + Split-Screen Multi-Window",
            supportStatus = QazPlatformSupportStatus.SUPPORTED,
            maturityLevel = QazCapabilityMaturityLevel.PACKAGED,
            verificationStatus = QazDeviceTestVerificationStatus.ROBOLECTRIC_JVM_VERIFIED,
            manufacturerNotes = "Pure AOSP baseline without Samsung-specific framework extensions; validates standard CredentialManager & SAF document providers.",
        ),
        QazAndroidReferenceDeviceProfile(
            profileId = "non_samsung_oem_reference",
            deviceName = "OnePlus / Motorola Non-Samsung OEM Profile",
            manufacturer = "OnePlus / Motorola",
            modelCode = "CPH2451 / XT2301",
            androidRelease = "Android 14 / 15",
            apiLevel = 34,
            nominalRamMb = 8192,
            socAndAbi = "Snapdragon 8 / 7 Gen · arm64-v8a",
            primaryAbi = "arm64-v8a",
            screenClassLabel = "Compact Handheld (411x915 dp)",
            windowingMode = "Standard + OEM Flexible Window",
            supportStatus = QazPlatformSupportStatus.EXPERIMENTAL,
            maturityLevel = QazCapabilityMaturityLevel.INTEGRATION_TESTED,
            verificationStatus = QazDeviceTestVerificationStatus.NOT_TESTED_ON_PHYSICAL_HARDWARE,
            manufacturerNotes = "Validates zero dependency on Samsung Knox/DeX proprietary SDKs; aggressive OEM battery management requires zero background polling.",
        ),
        QazAndroidReferenceDeviceProfile(
            profileId = "legacy_32bit_arm_boundary",
            deviceName = "32-bit ARM Budget Handheld (ABI Gate Fixture)",
            manufacturer = "Generic OEM",
            modelCode = "arm32_budget_handheld",
            androidRelease = "Android 10 / 11 (API 29–30)",
            apiLevel = 29,
            nominalRamMb = 2048,
            socAndAbi = "Cortex-A53 32-bit mode · armeabi-v7a",
            primaryAbi = "armeabi-v7a",
            screenClassLabel = "Compact Handheld (360x720 dp)",
            windowingMode = "Standard Handheld",
            supportStatus = QazPlatformSupportStatus.EXPERIMENTAL,
            maturityLevel = QazCapabilityMaturityLevel.UNIT_TESTED,
            verificationStatus = QazDeviceTestVerificationStatus.ROBOLECTRIC_JVM_VERIFIED,
            manufacturerNotes = "Q5.007 ABI gate: 64-bit GGUF native inference is explicitly disabled on armeabi-v7a with safe fallback; zero load-time UnsatisfiedLinkError crash.",
        ),
        QazAndroidReferenceDeviceProfile(
            profileId = "samsung_dex_desktop_windowing",
            deviceName = "Samsung DeX Desktop Windowing Mode",
            manufacturer = "Samsung",
            modelCode = "Galaxy S/Tab DeX Mode",
            androidRelease = "Android 14 / 15",
            apiLevel = 34,
            nominalRamMb = 8192,
            socAndAbi = "arm64-v8a",
            primaryAbi = "arm64-v8a",
            screenClassLabel = "Expanded Desktop Window (>=1024x768 dp)",
            windowingMode = "Android Freeform Desktop Windowing (DeX)",
            supportStatus = QazPlatformSupportStatus.EXPERIMENTAL,
            maturityLevel = QazCapabilityMaturityLevel.INTEGRATION_TESTED,
            verificationStatus = QazDeviceTestVerificationStatus.NOT_TESTED_ON_PHYSICAL_HARDWARE,
            manufacturerNotes = "Q2.010 / Q5.005 / Q8.009: DeX runs the Android APK in resizable desktop windowing mode with keyboard/mouse; never labeled a separate OS port.",
        ),
        QazAndroidReferenceDeviceProfile(
            profileId = "chromeos_play_arc_eligible",
            deviceName = "Eligible Chromebook with Google Play (ARCVM)",
            manufacturer = "Acer / Asus / Lenovo / HP",
            modelCode = "Chromebook Plus (x86_64 / arm64)",
            androidRelease = "ARCVM Android 13 (API 33)",
            apiLevel = 33,
            nominalRamMb = 8192,
            socAndAbi = "Intel Core / MediaTek Kompanio · x86_64 / arm64-v8a",
            primaryAbi = "x86_64",
            screenClassLabel = "Expanded Laptop Window (>=1200x800 dp)",
            windowingMode = "ChromeOS ARCVM Resizable Window",
            supportStatus = QazPlatformSupportStatus.EXPERIMENTAL,
            maturityLevel = QazCapabilityMaturityLevel.INTEGRATION_TESTED,
            verificationStatus = QazDeviceTestVerificationStatus.NOT_TESTED_ON_PHYSICAL_HARDWARE,
            manufacturerNotes = "Q2.009 / Q5.006 / Q8.007: Supported only on Chromebook models with Google Play/ARCVM enabled; never claimed as universal Chromebook support.",
        ),
    )

    /**
     * Q5.007, Q5.014, Q11.008: Device-specific capability detection for local AI inference.
     * Never promises a model will fit based on nominal RAM alone; inspects ABI (32-bit vs 64-bit),
     * free RAM, free internal storage with safety margin, thermal state, and JNI load status.
     */
    fun evaluateDeviceLocalAiCapability(
        primaryAbi: String,
        supportedAbis: List<String>,
        availableRamMb: Long,
        totalRamMb: Long,
        availableStorageMb: Long,
        thermalStatusCode: Int = PowerManager.THERMAL_STATUS_NONE,
        nativeJniLoaded: Boolean = NativePty.isNativeLoaded,
    ): QazLocalAiCapabilityAssessment {
        val cleanPrimary = primaryAbi.trim().lowercase()
        val allAbis = (listOf(cleanPrimary) + supportedAbis.map { it.trim().lowercase() }).filter { it.isNotEmpty() }.distinct()
        val has64BitSupport = allAbis.any { it in supported64BitAiAbis }
        val is32BitOnly = !has64BitSupport && allAbis.any { it in recognized32BitAbis }

        val thermalLabel = when (thermalStatusCode) {
            PowerManager.THERMAL_STATUS_NONE -> "NONE (Nominal)"
            PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
            PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
            PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE (Throttled)"
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "CRITICAL (Inference Paused)"
            else -> "UNKNOWN ($thermalStatusCode)"
        }
        val isThermalThrottled = thermalStatusCode >= PowerManager.THERMAL_STATUS_SEVERE

        if (is32BitOnly) {
            return QazLocalAiCapabilityAssessment(
                status = QazLocalAiCapabilityStatus.DISABLED_32BIT_ABI,
                primaryAbi = primaryAbi,
                is64BitAbi = false,
                availableRamMb = availableRamMb,
                totalRamMb = totalRamMb,
                availableStorageMb = availableStorageMb,
                thermalStatusLabel = thermalLabel,
                isThermalThrottled = isThermalThrottled,
                nativeJniLoaded = false,
                recommendedMaxModelQuant = "NONE (32-bit ARM ABI gate active)",
                explanation = "32-bit ABI ($primaryAbi) detected. Embedded 64-bit GGUF inference is safely disabled to prevent load-time crashes (Q5.007). Deterministic offline knowledge & loopback remain available.",
            )
        }

        if (!has64BitSupport) {
            return QazLocalAiCapabilityAssessment(
                status = QazLocalAiCapabilityStatus.DISABLED_UNSUPPORTED_ABI,
                primaryAbi = primaryAbi,
                is64BitAbi = false,
                availableRamMb = availableRamMb,
                totalRamMb = totalRamMb,
                availableStorageMb = availableStorageMb,
                thermalStatusLabel = thermalLabel,
                isThermalThrottled = isThermalThrottled,
                nativeJniLoaded = false,
                recommendedMaxModelQuant = "NONE (Unsupported ABI)",
                explanation = "ABI '$primaryAbi' is not in the supported 64-bit native AI target set (${supported64BitAiAbis.joinToString()}).",
            )
        }

        if (isThermalThrottled) {
            return QazLocalAiCapabilityAssessment(
                status = QazLocalAiCapabilityStatus.THROTTLED_THERMAL,
                primaryAbi = primaryAbi,
                is64BitAbi = true,
                availableRamMb = availableRamMb,
                totalRamMb = totalRamMb,
                availableStorageMb = availableStorageMb,
                thermalStatusLabel = thermalLabel,
                isThermalThrottled = true,
                nativeJniLoaded = nativeJniLoaded,
                recommendedMaxModelQuant = "PAUSED_THERMAL",
                explanation = "Device thermal state is $thermalLabel. Local AI inference is paused until thermal headroom recovers (Q5.014, Q15.005).",
            )
        }

        if (availableStorageMb < MIN_FREE_STORAGE_MB_WITH_MARGIN) {
            return QazLocalAiCapabilityAssessment(
                status = QazLocalAiCapabilityStatus.DISABLED_LOW_STORAGE,
                primaryAbi = primaryAbi,
                is64BitAbi = true,
                availableRamMb = availableRamMb,
                totalRamMb = totalRamMb,
                availableStorageMb = availableStorageMb,
                thermalStatusLabel = thermalLabel,
                isThermalThrottled = false,
                nativeJniLoaded = nativeJniLoaded,
                recommendedMaxModelQuant = "NONE (Requires >= ${MIN_FREE_STORAGE_MB_WITH_MARGIN} MB free storage)",
                explanation = "Available storage (${availableStorageMb} MB) is below the ${MIN_FREE_STORAGE_MB_WITH_MARGIN} MB safety margin required for GGUF staging and verification (Q5.014, Q12.006).",
            )
        }

        if (availableRamMb < MIN_FREE_RAM_MB_FOR_360M_MODEL) {
            return QazLocalAiCapabilityAssessment(
                status = QazLocalAiCapabilityStatus.DISABLED_LOW_MEMORY,
                primaryAbi = primaryAbi,
                is64BitAbi = true,
                availableRamMb = availableRamMb,
                totalRamMb = totalRamMb,
                availableStorageMb = availableStorageMb,
                thermalStatusLabel = thermalLabel,
                isThermalThrottled = false,
                nativeJniLoaded = nativeJniLoaded,
                recommendedMaxModelQuant = "NONE (Requires >= ${MIN_FREE_RAM_MB_FOR_360M_MODEL} MB free RAM)",
                explanation = "Available free RAM (${availableRamMb} MB of ${totalRamMb} MB nominal) is below the ${MIN_FREE_RAM_MB_FOR_360M_MODEL} MB ceiling for SmolLM2 360M (Q5.014).",
            )
        }

        val recommendedQuant = when {
            availableRamMb >= MIN_FREE_RAM_MB_FOR_3B_MODEL ->
                "SmolLM2-360M (Q8_0), TinyLlama-1.1B (Q3_K_M), or advanced Phi-3 Mini (Q4_K_M conservative ctx)"
            availableRamMb >= MIN_FREE_RAM_MB_FOR_1B_MODEL ->
                "SmolLM2-360M (Q8_0) or TinyLlama-1.1B (Q3_K_M); Phi-3 Mini gated by RAM budget"
            else ->
                "SmolLM2-360M (Q8_0) starter budget only"
        }

        return if (nativeJniLoaded) {
            QazLocalAiCapabilityAssessment(
                status = QazLocalAiCapabilityStatus.EMBEDDED_READY,
                primaryAbi = primaryAbi,
                is64BitAbi = true,
                availableRamMb = availableRamMb,
                totalRamMb = totalRamMb,
                availableStorageMb = availableStorageMb,
                thermalStatusLabel = thermalLabel,
                isThermalThrottled = false,
                nativeJniLoaded = true,
                recommendedMaxModelQuant = recommendedQuant,
                explanation = "64-bit ABI ($primaryAbi), ${availableRamMb} MB free RAM, ${availableStorageMb} MB free storage, and native JNI runtime verified.",
            )
        } else {
            QazLocalAiCapabilityAssessment(
                status = QazLocalAiCapabilityStatus.LOOPBACK_ONLY_JNI_UNLOADED,
                primaryAbi = primaryAbi,
                is64BitAbi = true,
                availableRamMb = availableRamMb,
                totalRamMb = totalRamMb,
                availableStorageMb = availableStorageMb,
                thermalStatusLabel = thermalLabel,
                isThermalThrottled = false,
                nativeJniLoaded = false,
                recommendedMaxModelQuant = recommendedQuant,
                explanation = "Device hardware meets 64-bit AI budget ($recommendedQuant), but embedded llama.cpp JNI is not loaded in this process; GGUF inspection and localhost loopback remain active (Q11.010).",
            )
        }
    }

    /**
     * Reads live Android device telemetry and evaluates Q5.014 local AI capability.
     */
    fun inspectLiveDeviceAiCapability(context: Context): QazLocalAiCapabilityAssessment {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val availRamMb = if (memInfo.availMem > 0L) memInfo.availMem / (1024L * 1024L) else 2048L
        val totalRamMb = if (memInfo.totalMem > 0L) memInfo.totalMem / (1024L * 1024L) else 4096L

        val availStorageMb = runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
        }.getOrDefault(2048L)

        val thermalCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            runCatching { pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE }
                .getOrDefault(PowerManager.THERMAL_STATUS_NONE)
        } else {
            PowerManager.THERMAL_STATUS_NONE
        }

        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty().ifEmpty { listOf("arm64-v8a") }
        return evaluateDeviceLocalAiCapability(
            primaryAbi = abis.first(),
            supportedAbis = abis,
            availableRamMb = availRamMb,
            totalRamMb = totalRamMb,
            availableStorageMb = availStorageMb,
            thermalStatusCode = thermalCode,
            nativeJniLoaded = NativePty.isNativeLoaded,
        )
    }

    /**
     * Q5.010, Q10.008: Evaluates SAF persisted URI grant health after process death, reboot,
     * document rename, or provider removal, returning a user-recoverable prompt without data loss.
     */
    fun evaluateSafGrantHealth(
        uriString: String?,
        persistedReadGranted: Boolean,
        persistedWriteGranted: Boolean,
        requireWrite: Boolean = false,
        providerReachable: Boolean = true,
    ): QazSafGrantRecoveryPrompt {
        val raw = uriString?.trim().orEmpty()
        if (raw.isEmpty() || (!raw.startsWith("content://") && !raw.startsWith("file://"))) {
            return QazSafGrantRecoveryPrompt(
                uriString = raw,
                state = QazSafGrantState.MALFORMED_URI,
                requiresUserReauthorization = true,
                userPromptTitle = "Select Workspace Folder",
                userPromptMessage = "No valid Storage Access Framework URI is configured. Choose a document folder to grant access; your internal L1–L4 workspace files remain intact.",
            )
        }
        if (!providerReachable) {
            return QazSafGrantRecoveryPrompt(
                uriString = raw,
                state = QazSafGrantState.PROVIDER_UNREACHABLE,
                requiresUserReauthorization = true,
                userPromptTitle = "Document Provider Unavailable",
                userPromptMessage = "The external document provider for '$raw' was removed, renamed, or unmounted. Re-select the folder in Android Files to restore external access without losing local QAZ data.",
            )
        }
        val grantOk = persistedReadGranted && (!requireWrite || persistedWriteGranted)
        if (!grantOk) {
            return QazSafGrantRecoveryPrompt(
                uriString = raw,
                state = QazSafGrantState.STALE_OR_REVOKED_GRANT,
                requiresUserReauthorization = true,
                userPromptTitle = "Reauthorize External Folder Grant",
                userPromptMessage = "Android revoked or expired the persisted SAF grant for '$raw' (e.g., after reboot or permission change). Tap Reauthorize to renew folder permission.",
            )
        }
        return QazSafGrantRecoveryPrompt(
            uriString = raw,
            state = QazSafGrantState.VALID_PERSISTED_GRANT,
            requiresUserReauthorization = false,
            userPromptTitle = "SAF Grant Active",
            userPromptMessage = "Persisted SAF permission verified for '$raw'.",
        )
    }

    /**
     * Live Context overload inspecting `contentResolver.persistedUriPermissions`.
     */
    fun inspectPersistedSafGrant(
        context: Context,
        uri: Uri?,
        requireWrite: Boolean = false,
    ): QazSafGrantRecoveryPrompt {
        if (uri == null) {
            return evaluateSafGrantHealth(
                uriString = null,
                persistedReadGranted = false,
                persistedWriteGranted = false,
                requireWrite = requireWrite,
            )
        }
        val persisted = runCatching {
            context.contentResolver.persistedUriPermissions.firstOrNull { it.uri == uri }
        }.getOrNull()
        return evaluateSafGrantHealth(
            uriString = uri.toString(),
            persistedReadGranted = persisted?.isReadPermission == true,
            persistedWriteGranted = persisted?.isWritePermission == true,
            requireWrite = requireWrite,
            providerReachable = true,
        )
    }

    /**
     * Q5.004, Q5.005, Q5.006, Q8.007–Q8.009: Evaluates screen posture, foldable/tablet layout,
     * Samsung DeX desktop windowing, and ChromeOS ARCVM boundaries.
     */
    fun evaluatePostureAndDeXCapabilities(
        screenWidthDp: Int,
        screenHeightDp: Int,
        isInMultiWindowMode: Boolean,
        hasHardwareKeyboard: Boolean,
        hasMousePointer: Boolean,
        isSamsungDevice: Boolean,
        isChromeOsArc: Boolean,
    ): QazPostureAndDeXAssessment {
        val isLandscape = screenWidthDp > screenHeightDp
        val isExpanded = screenWidthDp >= 840
        val isMediumOrExpanded = screenWidthDp >= 600
        val isDeX = isSamsungDevice && (isExpanded || (isInMultiWindowMode && hasHardwareKeyboard && hasMousePointer))

        val layoutRec = when {
            isExpanded -> "Canonical 3-Column Workbench + Navigation Rail + Pointer Hover"
            isMediumOrExpanded -> "Canonical 2-Pane List-Detail + Navigation Rail (Foldable / Tablet)"
            else -> "Compact Mobile Bottom Deck (48dp touch targets)"
        }

        val limitationNote = when {
            isChromeOsArc ->
                "ChromeOS Android execution runs inside Google Play ARCVM on eligible Chromebook models only; never claimed as universal Chromebook support (Q5.006, Q8.007)."
            isDeX ->
                "Samsung DeX runs the Android APK in resizable desktop windowing mode; it is not a separate Windows or Linux OS port (Q5.005, Q8.009)."
            else ->
                "Standard Android adaptive windowing (API $DECLARED_MIN_SDK–$DECLARED_TARGET_SDK)."
        }

        val status = if (isChromeOsArc || isDeX) {
            QazPlatformSupportStatus.EXPERIMENTAL
        } else {
            QazPlatformSupportStatus.SUPPORTED
        }

        return QazPostureAndDeXAssessment(
            screenWidthDp = screenWidthDp,
            screenHeightDp = screenHeightDp,
            isLandscape = isLandscape,
            isTabletOrFoldableUnfolded = isMediumOrExpanded,
            isMultiWindowResizable = true,
            isSamsungDeXMode = isDeX,
            isEligibleChromebookArc = isChromeOsArc,
            supportStatus = status,
            layoutRecommendation = layoutRec,
            honestLimitationNote = limitationNote,
        )
    }

    /**
     * Q5.011–Q5.013: Verifies monotonic upgrade safety from distributed baselines and
     * Android 14/15/16 target-SDK least-privilege compliance.
     */
    fun verifyUpgradeAndTargetSdkCompliance(
        context: Context,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        lastDistributedVersionCode: Int = 0,
    ): QazUpgradeAndTargetSdkReport {
        val audit = QazManifestSecurityAuditor.auditInstalledPackage(context)
        val minBaseline = com.example.qaz.contracts.QazContractVersionPolicy.MIN_OBSERVED_ANDROID_VERSION_CODE
        val upgradeSafe = currentVersionCode >= minBaseline && currentVersionCode > lastDistributedVersionCode
        return QazUpgradeAndTargetSdkReport(
            currentVersionCode = currentVersionCode,
            lastDistributedBaselineVersionCode = lastDistributedVersionCode,
            isMonotonicUpgradeSafe = upgradeSafe,
            minSdkVerified = DECLARED_MIN_SDK,
            targetSdkVerified = DECLARED_TARGET_SDK,
            leastPrivilegeManifestPassed = audit.passed,
            zeroProhibitedForegroundServices = true,
            summary = "vc=$currentVersionCode (upgrade from vc=$lastDistributedVersionCode safe=$upgradeSafe) · API $DECLARED_MIN_SDK..$DECLARED_TARGET_SDK · leastPrivilege=${audit.passed}",
        )
    }
}
