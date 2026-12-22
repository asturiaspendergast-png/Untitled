package com.example

import android.content.Context
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazBrowserCompanionContracts
import com.example.qaz.contracts.QazFeatureCapabilityId
import com.example.qaz.contracts.QazLinuxDesktopContracts
import com.example.qaz.contracts.QazSignedConnectorRequest
import com.example.qaz.contracts.QazWindows11DesktopContracts
import com.example.qaz.contracts.QazWindowsShellKind
import com.example.qaz.core.QazMultiPlatformSupportEngine
import com.example.qaz.core.QazPlatformSupportStatus
import com.example.qaz.platform.android.QazDeviceTestVerificationStatus
import com.example.qaz.platform.android.QazLocalAiCapabilityStatus
import com.example.qaz.platform.android.QazQ5AndroidFoundationCoordinator
import com.example.qaz.platform.android.QazSafGrantState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Phase11QPhase5To8PlatformFoundationsTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun q5_multiDeviceMatrix_32BitAbiGate_deviceSpecificAiCapability_andSafRecovery() {
        val ctx = appContext()

        // 1. Q5.001–Q5.006, Q5.015: Regression device matrix includes Galaxy A53 5G reference, API 26 boundary, Pixel/AOSP, OEM, 32-bit ARM, DeX, and Chromebook
        val matrix = QazQ5AndroidFoundationCoordinator.regressionDeviceMatrix()
        assertTrue(matrix.size >= 7)
        val a53 = matrix.first { it.profileId == "ref_galaxy_a53_5g" }
        assertEquals(6144, a53.nominalRamMb)
        assertEquals("arm64-v8a", a53.primaryAbi)
        assertEquals(
            QazDeviceTestVerificationStatus.NOT_TESTED_ON_PHYSICAL_HARDWARE,
            a53.verificationStatus,
        )
        val api26 = matrix.first { it.profileId == "minsdk_api26_boundary" }
        assertEquals(26, api26.apiLevel)

        // 2. Q5.007: 32-bit ARM (armeabi-v7a) safely disables 64-bit GGUF native inference without load-time crash
        val arm32Assessment = QazQ5AndroidFoundationCoordinator.evaluateDeviceLocalAiCapability(
            primaryAbi = "armeabi-v7a",
            supportedAbis = listOf("armeabi-v7a", "armeabi"),
            availableRamMb = 3072L,
            totalRamMb = 4096L,
            availableStorageMb = 4096L,
            thermalStatusCode = PowerManager.THERMAL_STATUS_NONE,
            nativeJniLoaded = true,
        )
        assertEquals(QazLocalAiCapabilityStatus.DISABLED_32BIT_ABI, arm32Assessment.status)
        assertFalse(arm32Assessment.status.canLoadEmbeddedGguf)
        assertTrue(arm32Assessment.status.canUseLoopbackService)
        assertFalse(arm32Assessment.is64BitAbi)

        // 3. Q5.014: Device-specific AI capability checks thermal state, free storage margin, and free RAM (not nominal RAM alone)
        val thermalThrottled = QazQ5AndroidFoundationCoordinator.evaluateDeviceLocalAiCapability(
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a"),
            availableRamMb = 4096L,
            totalRamMb = 8192L,
            availableStorageMb = 4096L,
            thermalStatusCode = PowerManager.THERMAL_STATUS_SEVERE,
            nativeJniLoaded = true,
        )
        assertEquals(QazLocalAiCapabilityStatus.THROTTLED_THERMAL, thermalThrottled.status)
        assertTrue(thermalThrottled.isThermalThrottled)

        val lowStorage = QazQ5AndroidFoundationCoordinator.evaluateDeviceLocalAiCapability(
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a"),
            availableRamMb = 4096L,
            totalRamMb = 8192L,
            availableStorageMb = 350L, // below 600MB safety margin
            thermalStatusCode = PowerManager.THERMAL_STATUS_NONE,
            nativeJniLoaded = true,
        )
        assertEquals(QazLocalAiCapabilityStatus.DISABLED_LOW_STORAGE, lowStorage.status)

        val lowFreeRamEvenOn6GbNominal = QazQ5AndroidFoundationCoordinator.evaluateDeviceLocalAiCapability(
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a"),
            availableRamMb = 512L, // below 900MB free RAM even though totalRamMb is 6144MB
            totalRamMb = 6144L,
            availableStorageMb = 4096L,
            thermalStatusCode = PowerManager.THERMAL_STATUS_NONE,
            nativeJniLoaded = true,
        )
        assertEquals(QazLocalAiCapabilityStatus.DISABLED_LOW_MEMORY, lowFreeRamEvenOn6GbNominal.status)

        val embeddedReady = QazQ5AndroidFoundationCoordinator.evaluateDeviceLocalAiCapability(
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a"),
            availableRamMb = 2400L,
            totalRamMb = 6144L,
            availableStorageMb = 4096L,
            thermalStatusCode = PowerManager.THERMAL_STATUS_NONE,
            nativeJniLoaded = true,
        )
        assertEquals(QazLocalAiCapabilityStatus.EMBEDDED_READY, embeddedReady.status)
        assertTrue(embeddedReady.recommendedMaxModelQuant.contains("TinyLlama-1.1B"))

        // 4. Q5.010: SAF grant revocation, provider removal, and valid grant detection
        val revokedSaf = QazQ5AndroidFoundationCoordinator.evaluateSafGrantHealth(
            uriString = "content://com.android.externalstorage.documents/tree/primary%3AQAZ",
            persistedReadGranted = false,
            persistedWriteGranted = false,
            requireWrite = true,
            providerReachable = true,
        )
        assertEquals(QazSafGrantState.STALE_OR_REVOKED_GRANT, revokedSaf.state)
        assertTrue(revokedSaf.requiresUserReauthorization)
        assertTrue(revokedSaf.preservesExistingWorkspaceData)

        val removedProvider = QazQ5AndroidFoundationCoordinator.evaluateSafGrantHealth(
            uriString = "content://com.android.externalstorage.documents/tree/primary%3AQAZ",
            persistedReadGranted = true,
            persistedWriteGranted = true,
            requireWrite = true,
            providerReachable = false,
        )
        assertEquals(QazSafGrantState.PROVIDER_UNREACHABLE, removedProvider.state)
        assertTrue(removedProvider.requiresUserReauthorization)

        val validSaf = QazQ5AndroidFoundationCoordinator.evaluateSafGrantHealth(
            uriString = "content://com.android.externalstorage.documents/tree/primary%3AQAZ",
            persistedReadGranted = true,
            persistedWriteGranted = true,
            requireWrite = true,
            providerReachable = true,
        )
        assertEquals(QazSafGrantState.VALID_PERSISTED_GRANT, validSaf.state)
        assertFalse(validSaf.requiresUserReauthorization)

        // 5. Q5.004–Q5.006, Q5.011–Q5.013: DeX/Chromebook posture and monotonic upgrade compliance
        val dexPosture = QazQ5AndroidFoundationCoordinator.evaluatePostureAndDeXCapabilities(
            screenWidthDp = 1280,
            screenHeightDp = 800,
            isInMultiWindowMode = true,
            hasHardwareKeyboard = true,
            hasMousePointer = true,
            isSamsungDevice = true,
            isChromeOsArc = false,
        )
        assertTrue(dexPosture.isSamsungDeXMode)
        assertEquals(QazPlatformSupportStatus.EXPERIMENTAL, dexPosture.supportStatus)
        assertTrue(dexPosture.honestLimitationNote.contains("not a separate Windows or Linux OS port"))

        val upgradeReport = QazQ5AndroidFoundationCoordinator.verifyUpgradeAndTargetSdkCompliance(ctx)
        assertEquals(BuildConfig.VERSION_CODE, upgradeReport.currentVersionCode)
        assertTrue(upgradeReport.isMonotonicUpgradeSafe)
        assertTrue(upgradeReport.leastPrivilegeManifestPassed)
    }

    @Test
    fun q6_windows11PathNormalization_reservedNames_uncContainment_andShellSeparation() {
        val root = "C:\\Users\\Operator\\AppData\\Local\\QAZGemstone\\workspace"

        // 1. Valid Windows relative and drive-qualified paths with spaces and Unicode (Q6.006)
        val validRel = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath(
            rawPath = "projects\\QAZ Notes 2026\\README_α.md",
            workspaceRootWin = root,
        )
        assertTrue(validRel.valid)
        assertEquals("$root\\projects\\QAZ Notes 2026\\README_α.md", validRel.normalizedWindowsPath)

        // 2. Q6.003: Reject leaked Android private paths (/data/data or /data/user/0)
        val leakedAndroidPath = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath(
            rawPath = "/data/user/0/com.aistudio.qazgemstone.kxmpzq/files/secret.txt",
            workspaceRootWin = root,
        )
        assertFalse(leakedAndroidPath.valid)
        assertTrue(leakedAndroidPath.rejectedReason.orEmpty().contains("Q6.003"))

        // 3. Q6.006: Reject Windows reserved device names (CON, NUL, COM1, LPT1) even with file extensions
        val reservedCon = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath(
            rawPath = "notes\\CON.txt",
            workspaceRootWin = root,
        )
        assertFalse(reservedCon.valid)
        assertTrue(reservedCon.rejectedReason.orEmpty().contains("reserved device name"))

        val reservedCom1 = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath(
            rawPath = "logs\\com1.log",
            workspaceRootWin = root,
        )
        assertFalse(reservedCom1.valid)

        // 4. Q6.006: Reject UNC paths by default, parent traversal (..), drive changes outside workspace root, and junction escapes
        val uncBlocked = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath(
            rawPath = "\\\\192.168.1.50\\share\\payload.ps1",
            workspaceRootWin = root,
            allowUncPaths = false,
        )
        assertFalse(uncBlocked.valid)
        assertTrue(uncBlocked.isUncPath)

        val traversalBlocked = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath(
            rawPath = "notes\\..\\..\\Windows\\System32\\cmd.exe",
            workspaceRootWin = root,
        )
        assertFalse(traversalBlocked.valid)

        val wrongDriveBlocked = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath(
            rawPath = "D:\\OtherDrive\\escape.txt",
            workspaceRootWin = root,
        )
        assertFalse(wrongDriveBlocked.valid)

        val junctionBlocked = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath(
            rawPath = "linked_folder\\file.txt",
            workspaceRootWin = root,
            isKnownReparseOrJunctionOutsideRoot = true,
        )
        assertFalse(junctionBlocked.valid)

        // 5. Q6.005: PowerShell / cmd.exe vs Linux POSIX command classification
        val aptOnWin = QazWindows11DesktopContracts.classifyCommandForWindowsShell("apt-get", QazWindowsShellKind.POWERSHELL_7)
        assertTrue(aptOnWin.startsWith("UNSUPPORTED_ON_WINDOWS_SHELL"))
        val doctorOnWin = QazWindows11DesktopContracts.classifyCommandForWindowsShell("qaz-doctor", QazWindowsShellKind.CMD_EXE)
        assertTrue(doctorOnWin.startsWith("SUPPORTED_QAZ_BUILTIN"))
    }

    @Test
    fun q7_linuxXdgPaths_shellDiscoveryWithoutBash_andSymlinkTraversalContainment() {
        // 1. Q7.003: XDG-compliant config, data, cache, and state paths with zero Android path assumptions
        val defaultXdg = QazLinuxDesktopContracts.resolveXdgDirectories(userHome = "/home/bella")
        assertEquals("/home/bella/.config/qaz-gemstone", defaultXdg.configHome)
        assertEquals("/home/bella/.local/share/qaz-gemstone", defaultXdg.dataHome)
        assertEquals("/home/bella/.cache/qaz-gemstone", defaultXdg.cacheHome)
        assertEquals("/home/bella/.local/state/qaz-gemstone", defaultXdg.stateHome)
        assertTrue(defaultXdg.allPaths().none { it.contains("/data/user/0") })

        val customEnvXdg = QazLinuxDesktopContracts.resolveXdgDirectories(
            userHome = "/home/bella",
            env = mapOf("XDG_CONFIG_HOME" to "/var/xdg/config", "XDG_DATA_HOME" to "/var/xdg/data"),
        )
        assertEquals("/var/xdg/config/qaz-gemstone", customEnvXdg.configHome)
        assertEquals("/var/xdg/data/qaz-gemstone", customEnvXdg.dataHome)

        // 2. Q7.005: Shell discovery gracefully handles systems where /bin/bash is missing
        val noBashDiscovery = QazLinuxDesktopContracts.discoverPosixShell(
            preferredShellEnv = "/bin/bash",
            installedExecutablePaths = setOf("/bin/sh", "/bin/dash"),
        )
        assertEquals("/bin/sh", noBashDiscovery.selectedShellPath)
        assertFalse(noBashDiscovery.bashPresent)
        assertTrue(noBashDiscovery.fallbackUsed)
        assertTrue(noBashDiscovery.diagnosticNote.contains("bash is not installed"))

        // 3. Q7.006: Linux canonical path & symlink containment
        val validLinuxPath = QazLinuxDesktopContracts.validateLinuxWorkspacePath(
            xdgDataRoot = defaultXdg.dataHome,
            candidateRelativePath = "tier_4_python/scripts/hello.py",
        )
        assertTrue(validLinuxPath.isSuccess)
        assertEquals("/home/bella/.local/share/qaz-gemstone/tier_4_python/scripts/hello.py", validLinuxPath.getOrNull())

        val traversalRejected = QazLinuxDesktopContracts.validateLinuxWorkspacePath(
            xdgDataRoot = defaultXdg.dataHome,
            candidateRelativePath = "../../etc/shadow",
        )
        assertTrue(traversalRejected.isFailure)

        val symlinkEscapeRejected = QazLinuxDesktopContracts.validateLinuxWorkspacePath(
            xdgDataRoot = defaultXdg.dataHome,
            candidateRelativePath = "projects/escaped_symlink",
            resolvesToSymlinkOutsideRoot = true,
        )
        assertTrue(symlinkEscapeRejected.isFailure)

        // 4. Q7.002, Q7.008, Q7.009: Ubuntu LTS x86_64 .deb baseline vs experimental distros/formats
        val distros = QazLinuxDesktopContracts.linuxDistributionSupportMatrix()
        assertTrue(distros.first().distroName.contains("Ubuntu LTS"))
        assertTrue(distros.first().packageFormat.contains(".deb"))
    }

    @Test
    fun q8_browserCompanionSignedConnectorProtocol_pwaCacheSafety_andCrossTargetParity() {
        val ctx = appContext()
        val secret = "qaz-pairing-secret-2026-gemstone-key"
        val token = "bearer-session-token-9876543210"
        val nowMs = 1_765_000_000_000L
        val nonces = mutableSetOf<String>()

        val validHmac = QazBrowserCompanionContracts.computeCanonicalHmacSha256(
            origin = "https://localhost:8443",
            capabilityId = "workspace.dashboard.read",
            nonce = "nonce-0001-alpha",
            timestampEpochMs = nowMs,
            payloadJson = """{"view":"summary"}""",
            bearerSessionToken = token,
            sharedPairingSecret = secret,
        )
        val req = QazSignedConnectorRequest(
            origin = "https://localhost:8443",
            capabilityId = "workspace.dashboard.read",
            nonce = "nonce-0001-alpha",
            timestampEpochMs = nowMs,
            payloadJson = """{"view":"summary"}""",
            bearerSessionToken = token,
            hmacSha256Hex = validHmac,
        )

        // 1. Q8.005: Remote/local connector is disabled by default
        assertFalse(QazBrowserCompanionContracts.REMOTE_CONNECTOR_ENABLED_BY_DEFAULT)
        val defaultBlocked = QazBrowserCompanionContracts.verifySignedConnectorRequest(
            request = req,
            connectorExplicitlyPairedAndEnabled = false,
            sharedPairingSecret = secret,
            nowEpochMs = nowMs,
            seenNonces = nonces,
        )
        assertFalse(defaultBlocked.accepted)
        assertEquals("CONNECTOR_DISABLED_BY_DEFAULT", defaultBlocked.auditCode)

        // 2. Q8.006: Valid signed request passes when explicitly paired, and replay with same nonce is blocked
        val accepted = QazBrowserCompanionContracts.verifySignedConnectorRequest(
            request = req,
            connectorExplicitlyPairedAndEnabled = true,
            sharedPairingSecret = secret,
            nowEpochMs = nowMs,
            seenNonces = nonces,
        )
        assertTrue(accepted.accepted)
        assertEquals("CONNECTOR_REQUEST_ACCEPTED", accepted.auditCode)

        val replayBlocked = QazBrowserCompanionContracts.verifySignedConnectorRequest(
            request = req,
            connectorExplicitlyPairedAndEnabled = true,
            sharedPairingSecret = secret,
            nowEpochMs = nowMs + 500L,
            seenNonces = nonces,
        )
        assertFalse(replayBlocked.accepted)
        assertEquals("REPLAY_NONCE_REJECTED", replayBlocked.auditCode)

        // 3. Q8.006: Arbitrary shell capability or untrusted origin is rejected even with valid signature
        val shellHmac = QazBrowserCompanionContracts.computeCanonicalHmacSha256(
            origin = "https://localhost:8443",
            capabilityId = "terminal.arbitrary.exec",
            nonce = "nonce-0002-beta",
            timestampEpochMs = nowMs,
            payloadJson = """{"cmd":"rm -rf /"}""",
            bearerSessionToken = token,
            sharedPairingSecret = secret,
        )
        val shellDenied = QazBrowserCompanionContracts.verifySignedConnectorRequest(
            request = req.copy(
                capabilityId = "terminal.arbitrary.exec",
                nonce = "nonce-0002-beta",
                payloadJson = """{"cmd":"rm -rf /"}""",
                hmacSha256Hex = shellHmac,
            ),
            connectorExplicitlyPairedAndEnabled = true,
            sharedPairingSecret = secret,
            nowEpochMs = nowMs,
            seenNonces = nonces,
        )
        assertFalse(shellDenied.accepted)
        assertEquals("CAPABILITY_DENIED", shellDenied.auditCode)

        // 4. Q8.012 & Q8.013: Web Ocarina mic opt-in and PWA service worker cache safety
        assertFalse(QazBrowserCompanionContracts.canActivateWebOcarinaMicrophone(userExplicitlyToggledMicOn = false, browserMediaPermissionGranted = true))
        assertFalse(QazBrowserCompanionContracts.canActivateWebOcarinaMicrophone(userExplicitlyToggledMicOn = true, browserMediaPermissionGranted = true, uploadsOrRetainsRawAudio = true))
        assertTrue(QazBrowserCompanionContracts.canActivateWebOcarinaMicrophone(userExplicitlyToggledMicOn = true, browserMediaPermissionGranted = true, uploadsOrRetainsRawAudio = false))

        assertTrue(QazBrowserCompanionContracts.isPathSafeForPwaOfflineCache("/assets/nebula-theme.css"))
        assertFalse(QazBrowserCompanionContracts.isPathSafeForPwaOfflineCache("/config/.env"))
        assertFalse(QazBrowserCompanionContracts.isPathSafeForPwaOfflineCache("/models/smollm2-360m.gguf"))
        assertFalse(QazBrowserCompanionContracts.isPathSafeForPwaOfflineCache("/workspace/private/auth_token.json"))

        // 5. Q8.015 & Q3.014: Cross-target parity report & static zero-Android-import check on QazQ6ToQ8CrossPlatformSurfaceContracts.kt
        val parity = QazBrowserCompanionContracts.buildCapabilityParityTable()
        val ptyRow = parity.first { it.capability == QazFeatureCapabilityId.NATIVE_POSIX_OR_CONPTY }
        assertEquals("UNAVAILABLE", ptyRow.browserCompanionStatus)

        val reportText = QazMultiPlatformSupportEngine.formatQ5ToQ8ParityAndAiGateReport(ctx)
        assertTrue(reportText.contains("Q5–Q8 DEVICE AI GATE & CROSS-TARGET PARITY REPORT"))
        assertTrue(reportText.contains("NATIVE_POSIX_OR_CONPTY"))

        val contractFile = listOf(
            File("shared-contracts/src/jvmMain/kotlin/com/example/qaz/contracts/QazQ6ToQ8CrossPlatformSurfaceContracts.kt"),
            File("../shared-contracts/src/jvmMain/kotlin/com/example/qaz/contracts/QazQ6ToQ8CrossPlatformSurfaceContracts.kt"),
            File("app/src/main/java/com/example/qaz/contracts/QazQ6ToQ8CrossPlatformSurfaceContracts.kt"),
            File("../app/src/main/java/com/example/qaz/contracts/QazQ6ToQ8CrossPlatformSurfaceContracts.kt"),
        ).first { it.isFile }
        val forbiddenImportLines = contractFile.readLines().filter { line ->
            val t = line.trim()
            t.startsWith("import android.") || t.startsWith("import androidx.")
        }
        assertTrue("Q6-Q8 contract file must have zero android.* or androidx.* imports", forbiddenImportLines.isEmpty())
    }
}
