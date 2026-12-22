package com.example.qaz.desktop

import com.example.qaz.contracts.QazCapabilityTruthRegistry
import java.awt.GraphicsEnvironment
import javax.swing.SwingUtilities

/**
 * Entry point for the QAZ GEMSTONE JVM Desktop Vertical Slice (`:desktop-app`).
 *
 * Supports:
 * - Interactive dark Cyberdeck GUI window when running in a graphical Windows 11 / Linux session.
 * - `--headless-check` (or automatic headless fallback in CI/containers) to boot the full
 *   `QazSharedWorkspaceCoordinator`, execute contract self-tests, print the honest report, and exit 0/1.
 */
fun main(args: Array<String>) {
    val headlessFlag = args.any { it == "--headless-check" || it == "--diagnostics" }
    val coordinator = QazDesktopBootstrap.createCoordinator()
    coordinator.runContractVerification()

    if (headlessFlag || GraphicsEnvironment.isHeadless()) {
        println(coordinator.formatSummaryReport())
        println("Capability Control Plane: ${QazCapabilityTruthRegistry.summaryLine()}")
        val persistenceCheck = QazDesktopWorkspacePersistenceAdapter().runHermeticPhase2SelfTest()
        println(
            "Phase 2 Persistence Self-Test: passed=${persistenceCheck.passed} | " +
                "qazprojRoundTrip=${persistenceCheck.roundTripOk} (${persistenceCheck.archiveSizeBytes}B) | " +
                "aesGcmRestore=${persistenceCheck.restoreResult.activatedAtomically} | " +
                "rollbackSafe=${persistenceCheck.rollbackPreserved}"
        )
        val terminalCheck = QazDesktopTerminalManager().use { it.runLivePhase3SelfTest() }
        println(
            "Phase 3 Live Terminal Self-Test: passed=${terminalCheck.allPassed} | " +
                "mode=${terminalCheck.backendMode.badge} | shells=${terminalCheck.discoveredShellsCount} | " +
                "utf8Wide=${terminalCheck.utf8WideCharsPassed} | splitCwd=${terminalCheck.independentSplitCwdPassed} | " +
                "cleanup=${terminalCheck.processCleanupPassed}"
        )
        val pythonCheck = QazDesktopPythonRuntimeProvider().runLivePhase4SelfTest()
        println(
            "Phase 4 Live CPython Self-Test: passed=${pythonCheck.allPassed} | " +
                "mode=${pythonCheck.runtimeMode.displayLabel} | detected=${pythonCheck.detectedVersion} | " +
                "noSilentFallback=${pythonCheck.silentFallbackBlockedOnImportError} | probed=${pythonCheck.probedPackages.size}"
        )
        val veraCheck = QazDesktopVeraBridgeRunner().runLivePhase5SelfTest()
        println("Phase 5 Live Vera Bridge Self-Test: passed=${veraCheck.allPassed} | ${veraCheck.summary}")
        val aiParityCheck = QazDesktopLocalAiParityRunner().runLivePhase6SelfTest()
        println("Phase 6 Local AI Parity & REPL/Vim Self-Test: passed=${aiParityCheck.allPassed} | ${aiParityCheck.summary}")
        val avatarCheck = QazDesktopAvatarBakeoffRunner().runLivePhase7SelfTest()
        println("Phase 7 Avatar Recovery & Bake-Off Self-Test: passed=${avatarCheck.allPassed} | ${avatarCheck.summary}")
        val uiCheck = QazDesktopCyberdeckUiRunner().runLivePhase8SelfTest()
        println("Phase 8 Neural Cyberdeck UI Self-Test: passed=${uiCheck.allPassed} | ${uiCheck.summary}")
        val workbenchCheck = QazDesktopDeveloperWorkbenchRunner().runLivePhase9SelfTest()
        println("Phase 9 Developer Workbench Self-Test: passed=${workbenchCheck.allPassed} | ${workbenchCheck.summary}")
        val qazLinkCheck = QazDesktopQazLinkSyncRunner().runLivePhase10SelfTest()
        println("Phase 10 QAZ Link & E2E Sync Self-Test: passed=${qazLinkCheck.allPassed} | ${qazLinkCheck.summary}")
        val releaseCheck = QazDesktopReleaseHardeningRunner().runLivePhase11SelfTest()
        println("Phase 11 Release Hardening & SBOM Self-Test: passed=${releaseCheck.allPassed} | ${releaseCheck.summary}")
        val ok = coordinator.state.storageIntegrityPassed &&
            coordinator.state.contractCompatibility.passed &&
            persistenceCheck.passed &&
            terminalCheck.allPassed &&
            pythonCheck.allPassed &&
            veraCheck.allPassed &&
            aiParityCheck.allPassed &&
            avatarCheck.allPassed &&
            uiCheck.allPassed &&
            workbenchCheck.allPassed &&
            qazLinkCheck.allPassed &&
            releaseCheck.allPassed
        if (!ok) {
            System.err.println("QAZ Desktop Vertical Slice self-check FAILED.")
            kotlin.system.exitProcess(1)
        }
        return
    }

    SwingUtilities.invokeLater {
        val window = QazDesktopCyberdeckWindow(coordinator)
        window.isVisible = true
    }
}
