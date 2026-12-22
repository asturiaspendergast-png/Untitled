package com.example.qaz.desktop

import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazPlatformSurfaceId
import com.example.qaz.contracts.QazSubsystemStatusState
import com.example.qaz.contracts.QazWorkspaceSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazDesktopHostStartupTest {

    @Test
    fun linuxDesktopHostBootsCleanlyWithXdgDataL4AndHonestNotBuiltStates() {
        val linuxEnv = DesktopHostEnvironmentSnapshot(
            osName = "Linux",
            osVersion = "6.8.0-ubuntu",
            osArch = "amd64",
            javaVersion = "17",
            userHome = "/home/operator",
            env = mapOf(
                "XDG_CONFIG_HOME" to "/home/operator/.config",
                "XDG_DATA_HOME" to "/home/operator/.local/share",
                "XDG_STATE_HOME" to "/home/operator/.local/state",
                "XDG_CACHE_HOME" to "/home/operator/.cache",
            ),
            maxJvmRamMb = 4096L,
        )

        val coordinator = QazDesktopBootstrap.createCoordinator(linuxEnv)
        val state = coordinator.runContractVerification()

        assertEquals(QazHostOsFamily.LINUX, state.runtimeInfo.osFamily)
        assertEquals(QazPlatformSurfaceId.LINUX_NATIVE, state.runtimeInfo.surface)
        assertEquals("x86_64", state.runtimeInfo.cpuArch)
        assertTrue(state.storageIntegrityPassed)
        assertTrue(state.contractCompatibility.passed)

        val l4 = state.directoryMap.logicalTiers["L4_PYTHON_STORAGE"].orEmpty()
        assertTrue("Linux L4 persistent Python must be under XDG data home", l4.startsWith("/home/operator/.local/share/qaz-gemstone"))
        assertFalse("Linux L4 must never sit in .cache", l4.contains("/.cache/"))

        // Verify Phase 3 terminal & Phase 4 CPython honestly report DEGRADED_FALLBACK on JVM host, while unbuilt subsystems stay BLOCKED/NOT_BUILT
        val pty = state.subsystems.first { it.subsystemId == "native_terminal_pty" }
        assertEquals(QazSubsystemStatusState.DEGRADED_FALLBACK, pty.state)
        val cpython = state.subsystems.first { it.subsystemId == "cpython_312_env" }
        assertEquals(QazSubsystemStatusState.DEGRADED_FALLBACK, cpython.state)
        val avatar = state.subsystems.first { it.subsystemId == "avatar_3d_renderer" }
        assertEquals(QazSubsystemStatusState.BLOCKED, avatar.state)
    }

    @Test
    fun windows11DesktopHostMapsKnownFoldersAndPreservesCanonicalIdentity() {
        val winEnv = DesktopHostEnvironmentSnapshot(
            osName = "Windows 11",
            osVersion = "10.0.26100",
            osArch = "amd64",
            javaVersion = "17",
            userHome = "C:\\Users\\Operator",
            env = mapOf(
                "USERPROFILE" to "C:\\Users\\Operator",
                "APPDATA" to "C:\\Users\\Operator\\AppData\\Roaming",
                "LOCALAPPDATA" to "C:\\Users\\Operator\\AppData\\Local",
            ),
            maxJvmRamMb = 8192L,
        )

        val coordinator = QazDesktopBootstrap.createCoordinator(winEnv)
        val state = coordinator.selectSection(QazWorkspaceSection.STORAGE_PATHS)

        assertEquals(QazHostOsFamily.WINDOWS_11, state.runtimeInfo.osFamily)
        assertEquals(QazPlatformSurfaceId.WINDOWS_11_NATIVE, state.runtimeInfo.surface)
        assertEquals("com.aistudio.qazgemstone.kxmpzq", state.identity.applicationId)
        assertEquals(31, state.identity.monotonicPackageCode)
        assertTrue(state.storageIntegrityPassed)
        assertTrue(state.directoryMap.configDir.startsWith("C:\\Users\\Operator\\AppData\\Roaming"))
        assertTrue(state.directoryMap.logicalTiers["L4_PYTHON_STORAGE"].orEmpty().startsWith("C:\\Users\\Operator\\QazGemstone"))
        assertFalse(coordinator.formatSummaryReport().contains("/data/user/0"))
    }

    @Test
    fun desktopPhase2PersistenceAdapterRoundTripsAndVerifiesEncryptedBackups() {
        val linuxEnv = DesktopHostEnvironmentSnapshot(
            osName = "Linux",
            osVersion = "6.8.0-ubuntu",
            osArch = "amd64",
            javaVersion = "17",
            userHome = "/home/operator",
            env = mapOf(
                "XDG_CONFIG_HOME" to "/home/operator/.config",
                "XDG_DATA_HOME" to "/home/operator/.local/share",
                "XDG_STATE_HOME" to "/home/operator/.local/state",
                "XDG_CACHE_HOME" to "/home/operator/.cache",
            ),
            maxJvmRamMb = 4096L,
        )
        val coordinator = QazDesktopBootstrap.createCoordinator(linuxEnv)
        val persistenceSub = coordinator.state.subsystems.first { it.subsystemId == "portable_persistence" }
        assertEquals(QazSubsystemStatusState.AVAILABLE, persistenceSub.state)

        val adapter = QazDesktopWorkspacePersistenceAdapter(linuxEnv)
        val report = adapter.describePersistenceAdapter()
        assertEquals(QazHostOsFamily.LINUX, report.hostOs)
        assertEquals(2, report.schemaVersion)
        assertTrue(report.storageIntegrityPassed)
        assertFalse(report.l4PythonStoragePath.contains("/.cache/"))

        val selfTest = adapter.runHermeticPhase2SelfTest()
        assertTrue(selfTest.passed)
        assertTrue(selfTest.roundTripOk)
        assertTrue(selfTest.restoreResult.activatedAtomically)
        assertTrue(selfTest.rollbackPreserved)
    }

    @Test
    fun desktopPhase3LiveTerminalRunsUtf8SplitCwdExitCodeAndProcessCleanup() {
        val manager = QazDesktopTerminalManager()
        manager.use { mgr ->
            val backend = mgr.describeBackend()
            assertFalse(backend.backendMode.isTruePty)
            assertTrue(backend.discoveredShells.isNotEmpty())

            val result = mgr.runLivePhase3SelfTest()
            assertTrue("Phase 3 live terminal self-test must pass", result.allPassed)
            assertTrue(result.basicOutputPassed)
            assertTrue(result.utf8WideCharsPassed)
            assertTrue(result.exitCodePreservedPassed)
            assertTrue(result.independentSplitCwdPassed)
            assertTrue(result.processCleanupPassed)
            assertTrue(result.keymapWorkflowPassed)
        }
    }

    @Test
    fun desktopPhase4LiveCPythonProbesHostAndBlocksSilentFallback() {
        val provider = QazDesktopPythonRuntimeProvider()
        val result = provider.runLivePhase4SelfTest()
        assertTrue("Phase 4 live CPython self-test must pass", result.allPassed)
        assertTrue(result.stdlibExecPassed)
        assertTrue("Missing module MUST block silent fallback to Safe Script Subset", result.silentFallbackBlockedOnImportError)
        assertTrue(result.pyprojectAndLockGenerated)
        assertTrue(result.sharedWorkbenchSurfacesBound)
        assertEquals(6, result.probedPackages.size)
    }

    @Test
    fun desktopPhase5LiveVeraBridgeRehydratorAndUnittestSuitePass() {
        val runner = QazDesktopVeraBridgeRunner()
        val result = runner.runLivePhase5SelfTest()
        assertTrue("Phase 5 live Vera bridge self-test failed: ${result.summary}", result.allPassed)
        assertTrue(result.rehydratorSelfTestPassed)
        assertTrue(result.pythonBridgeSelfTestPassed)
        assertTrue(result.pythonUnittestSuitePassed)
        assertTrue(result.kotlinBridgeIsolationPassed)
        assertTrue(result.honestMissingArchiveDisclosed)
    }

    @Test
    fun desktopPhase6LiveAiParityAndReplVimRequirementsPass() {
        val runner = QazDesktopLocalAiParityRunner()
        val result = runner.runLivePhase6SelfTest()
        assertTrue("Phase 6 desktop AI parity & REPL/Vim self-test failed: ${result.summary}", result.allPassed)
        assertTrue(result.parityAudit.allPassed)
        assertTrue(result.llamaCmakePinVerified)
        assertTrue(result.binaryHeadersVerified)
        assertTrue(result.liveDesktopPythonReplPassed)
        assertTrue(result.portableVimRequirementsPassed)
        assertEquals(12, result.replVimReport.totalChecks)
        assertEquals(12, result.replVimReport.passedChecks)
    }

    @Test
    fun desktopPhase7AvatarRecoveryScannerAndRigBakeoffPass() {
        val runner = QazDesktopAvatarBakeoffRunner()
        val result = runner.runLivePhase7SelfTest()
        assertTrue("Phase 7 desktop avatar bake-off self-test failed: ${result.summary}", result.allPassed)
        assertEquals(39, result.bakeoffReport.canonicalBoneCount)
        assertEquals(7, result.bakeoffReport.facialChannelCount)
        assertEquals(17, result.bakeoffReport.facsActionUnitCount)
        assertTrue(result.desktopPixelFallbackPreserved)
        assertEquals(0, result.discoveredGlbCount)
        assertEquals(0, result.discoveredGodotFilesCount)
    }

    @Test
    fun desktopPhase8NeuralCyberdeckTokensLayoutAndCommandPalettePass() {
        val runner = QazDesktopCyberdeckUiRunner()
        val result = runner.runLivePhase8SelfTest()
        assertTrue("Phase 8 desktop Cyberdeck UI self-test failed: ${result.summary}", result.allPassed)
        assertTrue(result.uiAudit.wcagContrastPassed)
        assertEquals(10, result.uiAudit.workspaceCount)
        assertTrue(result.desktopFourPaneResolved)
        assertTrue(result.highContrastTokensVerified)
        assertEquals(6, result.paletteQueryCountVerified)
    }

    @Test
    fun desktopPhase9DeveloperWorkbenchIpynbWasmAndOptionalityPass() {
        val runner = QazDesktopDeveloperWorkbenchRunner()
        val result = runner.runLivePhase9SelfTest()
        assertTrue("Phase 9 desktop Developer Workbench self-test failed: ${result.summary}", result.allPassed)
        assertEquals(6, result.workbenchAudit.extensionsCount)
        assertTrue(result.ipynbDiskRoundTripPassed)
        assertEquals(42, result.wasmPocResult)
        assertTrue(result.coreIntactWithZeroExtensions)
        assertTrue(result.workbenchAudit.pluginDclBlockedVerified)
    }

    @Test
    fun desktopPhase10QazLinkMutualAuthAesGcmSyncAndRevocationPass() {
        val runner = QazDesktopQazLinkSyncRunner()
        val result = runner.runLivePhase10SelfTest()
        assertTrue("Phase 10 desktop QAZ Link & E2E sync self-test failed: ${result.summary}", result.allPassed)
        assertTrue(result.hmacMutualAuthVerified)
        assertTrue(result.aesGcmSyncRoundTripPassed)
        assertTrue(result.aesGcmTamperRejected)
        assertTrue(result.unauthenticatedAndRevokedBlocked)
        assertTrue(result.contractAudit.offlineModeAuthoritativeVerified)
    }

    @Test
    fun desktopPhase11ReleaseHardeningSbomAndHonestSignOffPass() {
        val runner = QazDesktopReleaseHardeningRunner()
        val result = runner.runLivePhase11SelfTest()
        assertTrue("Phase 11 desktop Release Hardening self-test failed: ${result.summary}", result.allPassed)
        assertTrue(result.sbomDiskReproducible)
        assertEquals(64, result.sbomSha256Hex.length)
        assertTrue(result.zeroFalseReleaseVerifiedClaims)
        assertTrue(result.hardeningAudit.privacyAudit.passed)
        assertTrue(result.hardeningAudit.lifecycleAudit.passed)
    }

    @Test
    fun desktopUnifiedPythonProviderContractAndTruthRegistryAlignWithAndroid() {
        val provider: com.example.qaz.contracts.QazPythonRuntimeProvider = QazDesktopPythonRuntimeProvider()
        val caps = provider.inspectCapabilities()
        assertTrue(caps.runtimeDisplayName.contains("Host Desktop CPython"))
        val res = provider.execute(
            com.example.qaz.contracts.QazPythonExecutionRequest(
                code = "print(21 + 21)",
                workspacePath = System.getProperty("java.io.tmpdir"),
            ),
        )
        if (caps.backendKind.isRealCPython) {
            assertEquals(0, res.exitCode)
            assertEquals("42", res.stdout.trim())
            assertTrue(res.isRealCPython)
        } else {
            assertFalse(res.isRealCPython)
        }
        assertFalse(com.example.qaz.contracts.QazCapabilityTruthRegistry.hasUnverifiedL4Claims())
        assertEquals(10, com.example.qaz.contracts.QazCapabilityTruthRegistry.entries.size)
        assertEquals(
            com.example.qaz.contracts.QazCapabilityTruthState.SIMULATED,
            com.example.qaz.contracts.QazCapabilityTruthRegistry.findById("cap_gui_compat")?.state,
        )
        assertTrue(
            com.example.qaz.contracts.QazCapabilityTruthRegistry.findById("cap_release_ci")?.runtimeTruth?.contains("31.0") == true,
        )
    }

    @Test
    fun desktopInteractiveWorkbenchExecutesHostPythonShellAndSharedReadinessScorecard() {
        val sharedScorecard = com.example.qaz.contracts.QazCapabilityTruthRegistry.computeWeightedReadinessScorecard()
        assertEquals(8, sharedScorecard.dimensions.size)
        assertTrue(sharedScorecard.weightedPercent in 1..100)

        val report = QazDesktopInteractiveWorkbench.formatSharedReadinessReport()
        assertTrue(report.contains("SHARED WEIGHTED READINESS SCORECARD"))
        assertTrue(report.contains("${sharedScorecard.weightedPercent}%"))

        val shellOut = QazDesktopInteractiveWorkbench.runHostShell("printf 'qaz-wave17-shell-ok\\n'")
        assertTrue(shellOut.contains("qaz-wave17-shell-ok"))
        assertTrue(shellOut.contains("Exit Code    : 0"))

        val pyOut = QazDesktopInteractiveWorkbench.runHostPython("print('qaz-wave17-py-' + str(6 * 7))")
        assertTrue(pyOut.contains("DESKTOP HOST PYTHON EXECUTION"))
        if (QazDesktopPythonRuntimeProvider().inspectCapabilities().backendKind.isRealCPython) {
            assertTrue(pyOut.contains("qaz-wave17-py-42"))
        }

        val linuxEnv = DesktopHostEnvironmentSnapshot(
            osName = "Linux",
            osVersion = "6.8.0-ubuntu",
            osArch = "amd64",
            javaVersion = "17",
            userHome = "/home/operator",
            env = mapOf(
                "XDG_CONFIG_HOME" to "/home/operator/.config",
                "XDG_DATA_HOME" to "/home/operator/.local/share",
                "XDG_STATE_HOME" to "/home/operator/.local/state",
                "XDG_CACHE_HOME" to "/home/operator/.cache",
            ),
            maxJvmRamMb = 4096L,
        )
        val coordinator = QazDesktopBootstrap.createCoordinator(linuxEnv)
        val tempDir = java.nio.file.Files.createTempDirectory("qaz_wave18_desktop_diag_").toFile()
        try {
            val (outFile, redacted) = QazDesktopInteractiveWorkbench.exportRedactedDesktopDiagnostics(
                coordinator = coordinator,
                outputDirectory = tempDir,
                extraNotes = "Leak check sk-ant-api03-SUPERSECRET123456789 and github_pat_11ABCDEF1234567890ABCDEF",
            )
            assertTrue(outFile.isFile)
            assertTrue(redacted.contains("Shared Weighted Readiness Scorecard"))
            assertFalse(redacted.contains("SUPERSECRET123456789"))
            assertFalse(redacted.contains("11ABCDEF1234567890ABCDEF"))

            val (sbomFile1, sbom1) = QazDesktopInteractiveWorkbench.exportDesktopSbomJson(
                coordinator = coordinator,
                outputDirectory = tempDir,
                fileName = "sbom_one.json",
            )
            val (sbomFile2, sbom2) = QazDesktopInteractiveWorkbench.exportDesktopSbomJson(
                coordinator = coordinator,
                outputDirectory = tempDir,
                fileName = "sbom_two.json",
            )
            assertTrue(sbomFile1.isFile && sbomFile2.isFile)
            assertEquals("Desktop CycloneDX SBOM export must be byte-for-byte deterministic", sbom1, sbom2)
            assertTrue(sbom1.contains("\"bomFormat\":\"CycloneDX\""))
            assertTrue(sbom1.contains("\"versionCode\":31"))
            assertTrue(sbom1.contains("\"zeroBundledWeights\":true"))

            val hardeningSummary = QazDesktopInteractiveWorkbench.runDesktopHardeningAudit(coordinator)
            assertTrue(hardeningSummary.contains("All Checks Passed: true"))
            assertTrue(hardeningSummary.contains("falselyPromoted=0/"))
            assertTrue(hardeningSummary.contains("prohibited=0, sensitive=0"))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}

