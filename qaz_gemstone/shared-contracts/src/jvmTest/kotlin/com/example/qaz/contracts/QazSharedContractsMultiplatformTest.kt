package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazSharedContractsMultiplatformTest {

    @Test
    fun contractSerializationAndVersionPolicyPassOnPureJvm() {
        val result = QazContractSerializationSuite.runSelfCompatibilitySuite()
        assertTrue(result.passed)
        assertEquals(3, result.checkedVectors)
        assertEquals("Beta_Version 1.0", QazContractVersionPolicy.formatBetaLabelPure(100))
        assertTrue(QazContractVersionPolicy.isCompatibleMajor("1.5.0"))
        assertFalse(QazContractVersionPolicy.isCompatibleMajor("2.0.0"))
    }

    @Test
    fun sharedWorkspaceCoordinatorEnforcesHonestSubsystemsAndStorageIntegrity() {
        val bundle = object : QazHostPlatformBundle {
            override val systemProbe = object : QazSystemCapabilityProbeAdapter {
                override fun probeRuntimeInfo() = QazHostRuntimeInfo(
                    osFamily = QazHostOsFamily.LINUX,
                    surface = QazPlatformSurfaceId.LINUX_NATIVE,
                    osName = "Ubuntu Linux",
                    osVersion = "24.04",
                    cpuArch = "x86_64",
                    runtimeVersion = "JVM 11",
                    availableRamMb = 8192L,
                    isDesktopHost = true,
                )

                override fun appIdentity() = QazAppIdentityContract(
                    applicationId = "com.aistudio.qazgemstone.kxmpzq",
                    namespace = "com.example",
                    displayBetaVersion = "Beta_Version 1.0",
                    releaseOrdinal = 100,
                    monotonicPackageCode = 28,
                )

                override fun isNativePtyLibraryPresent(): Boolean = false
            }

            override val directoryAdapter = object : QazWorkspaceDirectoryAdapter {
                override fun resolveDirectoryMap(): QazWorkspaceDirectoryMap {
                    val xdg = QazLinuxDesktopContracts.resolveXdgDirectories("/home/dev")
                    return QazWorkspaceDirectoryMap(
                        configDir = xdg.configHome,
                        persistentProjectsDir = xdg.dataHome,
                        runtimeStateDir = xdg.stateHome,
                        cacheDir = xdg.cacheHome,
                        modelsDir = "${xdg.dataHome}/models",
                        logicalTiers = mapOf(
                            "L1_SYSTEM_UI" to "${xdg.configHome}/tier1_ui",
                            "L2_TERMINAL_SHELL" to "${xdg.stateHome}/tier2_shell",
                            "L3_DEV_WORKFLOW" to "${xdg.dataHome}/tier3_dev",
                            "L4_PYTHON_STORAGE" to "${xdg.dataHome}/tier4_python",
                        ),
                    )
                }
            }

            override val subsystemAdapter = object : QazSubsystemReadinessAdapter {
                override fun inspectSubsystems() = listOf(
                    QazSubsystemStatusCard(
                        subsystemId = "shared_contracts",
                        title = "Shared KMP Contracts",
                        state = QazSubsystemStatusState.AVAILABLE,
                        plannedPhase = "RV2.01",
                        detail = "Loaded from :shared-contracts commonMain.",
                    ),
                    QazSubsystemStatusCard(
                        subsystemId = "native_pty",
                        title = "Linux POSIX PTY",
                        state = QazSubsystemStatusState.NOT_BUILT,
                        plannedPhase = "RV2.03",
                        detail = "Live POSIX PTY host integration starts in Phase 3.",
                    ),
                )
            }
        }

        val coordinator = QazSharedWorkspaceCoordinator(bundle)
        assertTrue(coordinator.state.storageIntegrityPassed)
        assertTrue(coordinator.state.contractCompatibility.passed)
        assertEquals(QazWorkspaceSection.OVERVIEW, coordinator.state.activeSection)

        val navigated = coordinator.selectSection(QazWorkspaceSection.SUBSYSTEMS)
        assertEquals(QazWorkspaceSection.SUBSYSTEMS, navigated.activeSection)

        val audited = coordinator.runContractVerification()
        assertTrue(audited.diagnosticLog.any { it.contains("self-test=PASS") })

        val summary = coordinator.formatSummaryReport()
        assertTrue(summary.contains("NOT BUILT"))
        assertTrue(summary.contains("tier4_python"))
    }

    @Test
    fun storageIntegrityRejectsXdgCacheForL4AndAndroidPathsOnDesktop() {
        val badLinuxCache = QazWorkspaceDirectoryMap(
            configDir = "/home/dev/.config/qaz-gemstone",
            persistentProjectsDir = "/home/dev/.local/share/qaz-gemstone",
            runtimeStateDir = "/home/dev/.local/state/qaz-gemstone",
            cacheDir = "/home/dev/.cache/qaz-gemstone",
            modelsDir = "/home/dev/.local/share/qaz-gemstone/models",
            logicalTiers = mapOf("L4_PYTHON_STORAGE" to "/home/dev/.cache/qaz-gemstone/python"),
        )
        assertFalse(badLinuxCache.satisfiesStorageIntegrity(QazHostOsFamily.LINUX))

        val leakedAndroidOnWindows = QazWorkspaceDirectoryMap(
            configDir = "/data/user/0/com.aistudio.qazgemstone.kxmpzq/config",
            persistentProjectsDir = "C:\\Users\\Dev\\QazGemstone",
            runtimeStateDir = "C:\\Users\\Dev\\AppData\\Local\\QazGemstone\\state",
            cacheDir = "C:\\Users\\Dev\\AppData\\Local\\QazGemstone\\cache",
            modelsDir = "C:\\Users\\Dev\\QazGemstone\\models",
            logicalTiers = mapOf("L4_PYTHON_STORAGE" to "C:\\Users\\Dev\\QazGemstone\\tier4_python"),
        )
        assertFalse(leakedAndroidOnWindows.satisfiesStorageIntegrity(QazHostOsFamily.WINDOWS_11))
    }

    @Test
    fun windowsAndLinuxContractsAndTerminalSessionControllerPass() {
        val winValid = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath("projects/demo.py")
        assertTrue(winValid.valid)
        val winReserved = QazWindows11DesktopContracts.validateAndNormalizeWindowsPath("CON.txt")
        assertFalse(winReserved.valid)

        val ctrl = QazDeterministicTerminalSessionController("s1", "/home/dev/.local/share/qaz-gemstone/tier3_dev")
        assertTrue(ctrl.start().isSuccess)
        assertTrue(ctrl.writeInput("qaz-doctor").isSuccess)
        assertTrue(ctrl.switchWorkingDirectorySafely("notes").isSuccess)
        assertTrue(ctrl.switchWorkingDirectorySafely("../../etc").isFailure)
        assertTrue(ctrl.cancelAndClose())
    }
}
