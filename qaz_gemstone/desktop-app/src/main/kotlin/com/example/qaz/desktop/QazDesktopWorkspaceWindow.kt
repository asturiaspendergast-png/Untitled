package com.example.qaz.desktop

import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.contracts.QazPythonExecutionRequest
import com.example.qaz.contracts.QazReleaseHardeningEngine
import com.example.qaz.contracts.QazSharedWorkspaceCoordinator
import com.example.qaz.contracts.QazSubsystemStatusState
import com.example.qaz.contracts.QazWorkspaceSection
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.io.File
import javax.swing.BorderFactory
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.JTextField
import javax.swing.SwingUtilities
import javax.swing.WindowConstants

/**
 * Headless-testable interactive workbench helper backing [QazDesktopCyberdeckWindow].
 * Executes real host Python or host shell commands with explicit process cleanup and
 * exposes the shared KMP [QazCapabilityTruthRegistry] Weighted Readiness Scorecard.
 */
object QazDesktopInteractiveWorkbench {

    fun runHostPython(
        code: String,
        workspacePath: String = System.getProperty("java.io.tmpdir"),
        timeoutMs: Long = 5_000L,
    ): String {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return "[EMPTY] Enter a Python snippet (e.g. print(21 + 21))."
        val res = QazDesktopPythonRuntimeProvider().execute(
            QazPythonExecutionRequest(
                code = trimmed,
                workspacePath = workspacePath,
                timeoutMs = timeoutMs,
            ),
        )
        return buildString {
            appendLine("=== DESKTOP HOST PYTHON EXECUTION ===")
            appendLine("Exit Code    : ${res.exitCode} (${res.elapsedMs}ms · realCPython=${res.isRealCPython})")
            if (res.stdout.isNotBlank()) {
                appendLine("--- STDOUT ---")
                appendLine(res.stdout.trimEnd())
            }
            if (res.stderr.isNotBlank()) {
                appendLine("--- STDERR ---")
                appendLine(res.stderr.trimEnd())
            }
        }.trimEnd()
    }

    fun runHostShell(
        command: String,
        workingDir: File = File(System.getProperty("java.io.tmpdir")),
        timeoutSeconds: Long = 6L,
    ): String {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return "[EMPTY] Enter a host shell command (e.g. pwd)."
        val safeDir = workingDir.takeIf { it.isDirectory } ?: File(System.getProperty("java.io.tmpdir"))
        val manager = QazDesktopTerminalManager()
        return manager.use { mgr ->
            val session = mgr.openSession(
                sessionId = "desktop-workbench-oneshot",
                workingDirectory = safeDir,
            )
            val res = session.runCommand(trimmed, timeoutSeconds = timeoutSeconds)
            buildString {
                appendLine("=== DESKTOP HOST SHELL EXECUTION (${res.backendMode.name}) ===")
                appendLine("Shell        : ${res.shellPath}")
                appendLine("Working Dir  : ${res.workingDirectory}")
                appendLine("Exit Code    : ${res.exitCode} (pid=${res.pid} · cleanedUp=${res.processCleanedUp})")
                appendLine("--- OUTPUT ---")
                appendLine(res.output.trimEnd().ifBlank { "(no output)" })
            }.trimEnd()
        }
    }

    fun formatSharedReadinessReport(): String = buildString {
        appendLine("=== SHARED WEIGHTED READINESS SCORECARD (KMP) ===")
        appendLine(QazCapabilityTruthRegistry.summaryLine())
        appendLine(QazCapabilityTruthRegistry.formatWeightedReadinessSummary())
    }.trimEnd()

    fun redactDesktopSecrets(input: String): String =
        com.example.qaz.contracts.QazSecretRedactor.redact(input)

    fun exportRedactedDesktopDiagnostics(
        coordinator: QazSharedWorkspaceCoordinator,
        outputDirectory: File = File(coordinator.state.directoryMap.runtimeStateDir),
        extraNotes: String? = null,
        fileName: String = "qaz_desktop_diagnostics_report.md",
    ): Pair<File, String> {
        val s = coordinator.state
        val pyCaps = QazDesktopPythonRuntimeProvider().inspectCapabilities()
        val raw = buildString {
            appendLine("# QAZ GEMSTONE Desktop Offline Diagnostics Bundle")
            appendLine("- Build: `${s.identity.displayBetaVersion}` (`monotonicPackageCode=${s.identity.monotonicPackageCode}`)")
            appendLine("- Host: `${s.runtimeInfo.osFamily.displayLabel}` · `${s.runtimeInfo.cpuArch}` · `${s.runtimeInfo.runtimeVersion}`")
            appendLine("- Telemetry Mode: **Offline Local Export Only** (zero automatic upload)")
            appendLine()
            appendLine("## 1. Shared Weighted Readiness Scorecard (§21)")
            appendLine(QazCapabilityTruthRegistry.summaryLine())
            appendLine(QazCapabilityTruthRegistry.formatWeightedReadinessSummary())
            appendLine()
            appendLine("## 2. Desktop Host Python Provider")
            appendLine("- Runtime: `${pyCaps.runtimeDisplayName}` (`${pyCaps.backendKind.label}`, realCPython=${pyCaps.backendKind.isRealCPython})")
            appendLine("- Version: `${pyCaps.interpreterVersion}` · ABI=`${pyCaps.abiTag}` · pipWheels=${pyCaps.supportsPipWheels}")
            appendLine()
            appendLine("## 3. Storage & Contract Verification")
            appendLine("- StorageIntegrityPassed: `${s.storageIntegrityPassed}`")
            appendLine("- ContractCompatibilityPassed: `${s.contractCompatibility.passed}` (${s.contractCompatibility.checkedVectors} vectors)")
            if (!extraNotes.isNullOrBlank()) {
                appendLine()
                appendLine("## 4. Operator Notes")
                appendLine(extraNotes)
            }
        }
        val redacted = redactDesktopSecrets(raw)
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "qaz_desktop_diagnostics_report.md" }
        val targetDir = outputDirectory.apply { mkdirs() }
        val outFile = File(targetDir, safeName)
        outFile.writeText(redacted)
        return outFile to redacted
    }

    fun exportDesktopSbomJson(
        coordinator: QazSharedWorkspaceCoordinator,
        outputDirectory: File = File(coordinator.state.directoryMap.runtimeStateDir),
        fileName: String = "qaz_desktop_cyclonedx_sbom.json",
    ): Pair<File, String> {
        val vc = coordinator.state.identity.monotonicPackageCode
        val versionName = "$vc.0"
        val sbomJson = redactDesktopSecrets(
            QazReleaseHardeningEngine.generateDeterministicSbomJson(
                appVersionName = versionName,
                appVersionCode = vc,
            ),
        )
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "qaz_desktop_cyclonedx_sbom.json" }
        val targetDir = outputDirectory.apply { mkdirs() }
        val outFile = File(targetDir, safeName)
        outFile.writeText(sbomJson)
        return outFile to sbomJson
    }

    fun runDesktopHardeningAudit(coordinator: QazSharedWorkspaceCoordinator): String {
        val vc = coordinator.state.identity.monotonicPackageCode
        val report = QazReleaseHardeningEngine.runPhase11HardeningAudit(
            previousVersionCode = (vc - 1).coerceAtLeast(28),
            currentVersionCode = vc,
            appVersionName = "$vc.0",
        )
        return buildString {
            appendLine("=== SHARED RELEASE HARDENING & POLICY AUDIT (KMP) ===")
            appendLine("Policy Version   : ${report.policyVersion}")
            appendLine("All Checks Passed: ${report.allHardeningChecksPassed}")
            appendLine("Honest Gate      : ${report.honestSignOffGateEnforced} (falselyPromoted=${report.falselyPromotedReleaseLanesCount}/${report.targetLanesCount})")
            appendLine("CycloneDX SBOM   : ${report.sbomJsonGeneratedOk} (${report.sbomComponentsCount} components)")
            appendLine("Privacy Audit    : ${report.privacyAudit.passed} (prohibited=${report.privacyAudit.prohibitedCreatorPermissionsFound.size}, sensitive=${report.privacyAudit.sensitiveStoragePermissionsFound.size})")
            appendLine("Lifecycle Upgrade: ${report.lifecycleAudit.passed} (${report.lifecycleAudit.previousVersionCode} -> ${report.lifecycleAudit.currentVersionCode})")
            appendLine("A11y Sign-Off    : ${report.accessibilitySignOffPassed} · Known Issues Disclosed: ${report.knownIssuesDisclosedCount}")
        }.trimEnd()
    }
}

/**
 * QAZ GEMSTONE Remaster v2.0 — Desktop Cyberdeck Window.
 *
 * Displays the shared `QazSharedWorkspaceCoordinator` workspace state on Windows 11 and Linux
 * with live interactive Host Python & Host Shell execution and the shared KMP Weighted Readiness Scorecard.
 */
class QazDesktopCyberdeckWindow(
    private val coordinator: QazSharedWorkspaceCoordinator,
) : JFrame("QAZ GEMSTONE — Desktop Cyberdeck (v31.0)") {

    private val bgDark = Color(0x0B, 0x0F, 0x1A)
    private val bgPanel = Color(0x13, 0x1A, 0x2B)
    private val accentCyan = Color(0x38, 0xE8, 0xFF)
    private val accentAmber = Color(0xFF, 0xC1, 0x45)
    private val accentEmerald = Color(0x3D, 0xE8, 0x9C)
    private val accentCoral = Color(0xFF, 0x6B, 0x7A)
    private val textPrimary = Color(0xE8, 0xF0, 0xFF)
    private val textMuted = Color(0x9A, 0xA8, 0xC7)

    private val contentArea = JTextArea().apply {
        isEditable = false
        background = bgPanel
        foreground = textPrimary
        caretColor = accentCyan
        font = Font(Font.MONOSPACED, Font.PLAIN, 13)
        border = BorderFactory.createEmptyBorder(14, 16, 14, 16)
        lineWrap = true
        wrapStyleWord = true
    }

    private val commandField = JTextField("print(21 + 21)").apply {
        background = bgPanel
        foreground = textPrimary
        caretColor = accentCyan
        font = Font(Font.MONOSPACED, Font.PLAIN, 13)
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color(0x23, 0x31, 0x4E)),
            BorderFactory.createEmptyBorder(6, 10, 6, 10),
        )
    }

    private val statusLabel = JLabel()

    init {
        defaultCloseOperation = WindowConstants.EXIT_ON_CLOSE
        minimumSize = Dimension(960, 620)
        preferredSize = Dimension(1120, 740)
        layout = BorderLayout(0, 0)
        contentPane.background = bgDark

        add(buildHeaderBar(), BorderLayout.NORTH)
        add(buildNavigationRail(), BorderLayout.WEST)
        add(JScrollPane(contentArea).apply {
            border = BorderFactory.createLineBorder(Color(0x23, 0x31, 0x4E))
            viewport.background = bgPanel
        }, BorderLayout.CENTER)
        add(buildBottomContainer(), BorderLayout.SOUTH)

        renderActiveSection()
        pack()
        setLocationRelativeTo(null)
    }

    private fun buildHeaderBar(): JPanel {
        val s = coordinator.state
        return JPanel(BorderLayout()).apply {
            background = bgDark
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color(0x23, 0x31, 0x4E)),
                BorderFactory.createEmptyBorder(12, 16, 12, 16),
            )
            val title = JLabel("QAZ GEMSTONE · ${s.identity.displayBetaVersion} (vc=${s.identity.monotonicPackageCode})").apply {
                foreground = accentCyan
                font = Font(Font.SANS_SERIF, Font.BOLD, 16)
            }
            val hostBadge = JLabel(
                "HOST: ${s.runtimeInfo.osFamily.displayLabel} · ${s.runtimeInfo.cpuArch} · ${s.runtimeInfo.runtimeVersion} · OFFLINE-FIRST"
            ).apply {
                foreground = accentEmerald
                font = Font(Font.MONOSPACED, Font.BOLD, 12)
            }
            add(title, BorderLayout.WEST)
            add(hostBadge, BorderLayout.EAST)
        }
    }

    private fun buildNavigationRail(): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = bgDark
            preferredSize = Dimension(220, 0)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Color(0x23, 0x31, 0x4E)),
                BorderFactory.createEmptyBorder(12, 10, 12, 10),
            )

            QazWorkspaceSection.entries.forEach { section ->
                val btn = JButton(section.title).apply {
                    maximumSize = Dimension(200, 42)
                    alignmentX = LEFT_ALIGNMENT
                    background = bgPanel
                    foreground = textPrimary
                    isFocusPainted = false
                    addActionListener {
                        coordinator.selectSection(section)
                        renderActiveSection()
                    }
                }
                add(btn)
            }

            val runAuditBtn = JButton("Run KMP Self-Test").apply {
                maximumSize = Dimension(200, 42)
                alignmentX = LEFT_ALIGNMENT
                background = Color(0x16, 0x36, 0x46)
                foreground = accentCyan
                isFocusPainted = false
                addActionListener {
                    coordinator.runContractVerification()
                    coordinator.selectSection(QazWorkspaceSection.CONTRACT_AUDIT)
                    renderActiveSection()
                }
            }
            add(runAuditBtn)

            val scorecardBtn = JButton("Readiness Scorecard").apply {
                maximumSize = Dimension(200, 42)
                alignmentX = LEFT_ALIGNMENT
                background = Color(0x1A, 0x2F, 0x26)
                foreground = accentEmerald
                isFocusPainted = false
                addActionListener {
                    contentArea.text = QazDesktopInteractiveWorkbench.formatSharedReadinessReport()
                    contentArea.caretPosition = 0
                    statusLabel.text = "Rendered shared KMP Weighted Readiness Scorecard (${QazCapabilityTruthRegistry.computeWeightedReadinessScorecard().weightedPercent}%)"
                }
            }
            add(scorecardBtn)

            val exportDiagBtn = JButton("Export Diagnostics").apply {
                maximumSize = Dimension(200, 42)
                alignmentX = LEFT_ALIGNMENT
                background = Color(0x23, 0x1D, 0x38)
                foreground = accentAmber
                isFocusPainted = false
                addActionListener {
                    statusLabel.text = "Exporting secret-redacted offline diagnostics..."
                    Thread {
                        val (file, redacted) = QazDesktopInteractiveWorkbench.exportRedactedDesktopDiagnostics(coordinator)
                        SwingUtilities.invokeLater {
                            contentArea.text = "Exported to: ${file.absolutePath}\n\n$redacted"
                            contentArea.caretPosition = 0
                            statusLabel.text = "Exported redacted offline diagnostics to ${file.name}"
                        }
                    }.apply { isDaemon = true }.start()
                }
            }
            add(exportDiagBtn)

            val exportSbomBtn = JButton("Export SBOM & Audit").apply {
                maximumSize = Dimension(200, 42)
                alignmentX = LEFT_ALIGNMENT
                background = Color(0x1C, 0x26, 0x3D)
                foreground = accentCyan
                isFocusPainted = false
                addActionListener {
                    statusLabel.text = "Exporting CycloneDX 1.5 SBOM & hardening audit..."
                    Thread {
                        val (file, sbomJson) = QazDesktopInteractiveWorkbench.exportDesktopSbomJson(coordinator)
                        val audit = QazDesktopInteractiveWorkbench.runDesktopHardeningAudit(coordinator)
                        SwingUtilities.invokeLater {
                            contentArea.text = "$audit\n\nSBOM File: ${file.absolutePath}\n\n$sbomJson"
                            contentArea.caretPosition = 0
                            statusLabel.text = "Exported CycloneDX SBOM (${sbomJson.length} chars) to ${file.name}"
                        }
                    }.apply { isDaemon = true }.start()
                }
            }
            add(exportSbomBtn)
        }
    }

    private fun buildBottomContainer(): JPanel {
        val workbenchBar = JPanel(BorderLayout(8, 0)).apply {
            background = bgDark
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Color(0x23, 0x31, 0x4E)),
                BorderFactory.createEmptyBorder(8, 12, 6, 12),
            )
            val promptLabel = JLabel("WORKBENCH >").apply {
                foreground = accentCyan
                font = Font(Font.MONOSPACED, Font.BOLD, 12)
            }
            val actions = JPanel(FlowLayout(FlowLayout.RIGHT, 6, 0)).apply {
                background = bgDark
                val runPyBtn = JButton("Run Host Python").apply {
                    background = Color(0x16, 0x36, 0x46)
                    foreground = accentCyan
                    isFocusPainted = false
                    addActionListener {
                        val snippet = commandField.text
                        statusLabel.text = "Running Host Python..."
                        Thread {
                            val out = QazDesktopInteractiveWorkbench.runHostPython(snippet)
                            SwingUtilities.invokeLater {
                                contentArea.text = out
                                contentArea.caretPosition = 0
                                statusLabel.text = "Host Python execution complete."
                            }
                        }.apply { isDaemon = true }.start()
                    }
                }
                val runShellBtn = JButton("Run Host Shell").apply {
                    background = Color(0x2A, 0x24, 0x14)
                    foreground = accentAmber
                    isFocusPainted = false
                    addActionListener {
                        val cmd = commandField.text
                        statusLabel.text = "Running Host Shell..."
                        Thread {
                            val out = QazDesktopInteractiveWorkbench.runHostShell(cmd)
                            SwingUtilities.invokeLater {
                                contentArea.text = out
                                contentArea.caretPosition = 0
                                statusLabel.text = "Host Shell execution complete."
                            }
                        }.apply { isDaemon = true }.start()
                    }
                }
                add(runPyBtn)
                add(runShellBtn)
            }
            add(promptLabel, BorderLayout.WEST)
            add(commandField, BorderLayout.CENTER)
            add(actions, BorderLayout.EAST)
        }

        val footerBar = JPanel(FlowLayout(FlowLayout.LEFT, 12, 6)).apply {
            background = bgDark
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, Color(0x23, 0x31, 0x4E))
            statusLabel.foreground = textMuted
            statusLabel.font = Font(Font.MONOSPACED, Font.PLAIN, 11)
            add(statusLabel)
        }

        return JPanel(BorderLayout()).apply {
            background = bgDark
            add(workbenchBar, BorderLayout.NORTH)
            add(footerBar, BorderLayout.SOUTH)
        }
    }

    private fun renderActiveSection() {
        val s = coordinator.state
        val body = when (s.activeSection) {
            QazWorkspaceSection.OVERVIEW -> coordinator.formatSummaryReport()
            QazWorkspaceSection.CAPABILITIES -> buildString {
                val pyCaps = QazDesktopPythonRuntimeProvider().inspectCapabilities()
                appendLine("=== FEATURE CAPABILITY NEGOTIATION (${s.runtimeInfo.surface.displayName}) ===")
                s.capabilityDecisions.forEach { cap ->
                    appendLine("[${cap.availability.name}] ${cap.capability.title}")
                    appendLine("  Reason  : ${cap.explanation}")
                    appendLine("  Fallback: ${cap.safeFallback}")
                    appendLine()
                }
                appendLine(QazDesktopInteractiveWorkbench.formatSharedReadinessReport())
                appendLine()
                appendLine("=== SHARED CAPABILITY TRUTH REGISTRY (${QazCapabilityTruthRegistry.summaryLine()}) ===")
                QazCapabilityTruthRegistry.entries.forEach { entry ->
                    appendLine("[${entry.state.label} / ${entry.proofLevel.code}] ${entry.domain}: ${entry.title}")
                    appendLine("  Truth   : ${entry.runtimeTruth}")
                    if (entry.missingDependencies.isNotEmpty()) {
                        appendLine("  Missing : ${entry.missingDependencies.joinToString("; ")}")
                    }
                    appendLine()
                }
                appendLine("=== DESKTOP HOST PYTHON PROVIDER (PY-02 / CP-01) ===")
                appendLine("Runtime   : ${pyCaps.runtimeDisplayName} (kind=${pyCaps.backendKind.label}, isRealCPython=${pyCaps.backendKind.isRealCPython})")
                appendLine("Version   : ${pyCaps.interpreterVersion} · ABI=${pyCaps.abiTag} · pipWheels=${pyCaps.supportsPipWheels}")
                val disclosure = pyCaps.limitations.firstOrNull() ?: "No additional runtime limitations reported."
                appendLine("Disclosure: $disclosure")
                val pySmoke = QazDesktopPythonRuntimeProvider().execute(
                    QazPythonExecutionRequest(
                        code = "print(21 + 21)",
                        workspacePath = System.getProperty("java.io.tmpdir"),
                        timeoutMs = 2_000L,
                    ),
                )
                appendLine("SmokeTest : exit=${pySmoke.exitCode} (${pySmoke.elapsedMs}ms, realCPython=${pySmoke.isRealCPython}) -> ${pySmoke.stdout.trim().ifBlank { pySmoke.stderr.trim() }}")
            }.trimEnd()
            QazWorkspaceSection.STORAGE_PATHS -> buildString {
                appendLine("=== PLATFORM STORAGE & L1-L4 DIRECTORY MAPPING ===")
                appendLine("Storage Integrity Passed: ${s.storageIntegrityPassed}")
                appendLine("Config Dir     : ${s.directoryMap.configDir}")
                appendLine("Projects Dir   : ${s.directoryMap.persistentProjectsDir}")
                appendLine("Runtime State  : ${s.directoryMap.runtimeStateDir}")
                appendLine("Disposable Cache: ${s.directoryMap.cacheDir}")
                appendLine("Models Dir     : ${s.directoryMap.modelsDir}")
                appendLine("\nLogical Policy Tiers (not OS containers):")
                s.directoryMap.logicalTiers.forEach { (tier, path) ->
                    appendLine("  • $tier -> $path")
                }
            }.trimEnd()
            QazWorkspaceSection.PORTABLE_PROJECTS -> buildString {
                val adapter = QazDesktopWorkspacePersistenceAdapter()
                val report = adapter.describePersistenceAdapter()
                val selfTest = adapter.runHermeticPhase2SelfTest()
                appendLine("=== PORTABLE .qazproj WORKSPACE & AES-256-GCM BACKUP (RV2.02) ===")
                appendLine("Adapter          : ${report.adapterKind}")
                appendLine("Schema Version   : v${report.schemaVersion} (forward-only migrations=${report.forwardOnlyMigrations.size})")
                appendLine("Workspace Root   : ${report.workspaceRootPath}")
                appendLine("L4 Python Path   : ${report.l4PythonStoragePath}")
                appendLine("Storage Integrity: ${report.storageIntegrityPassed}")
                appendLine("Stored Projects  : ${report.storedProjectCount}")
                appendLine("\nLive Hermetic Round-Trip & Encrypted Backup Verification:")
                appendLine("  • .qazproj ZIP Round-Trip : ${if (selfTest.roundTripOk) "PASS" else "FAIL"} (${selfTest.archiveSizeBytes} bytes)")
                appendLine("  • AES-256-GCM Staging     : verified=${selfTest.restoreResult.verified}, checksumMatches=${selfTest.restoreResult.checksumMatchesCount}, atomic=${selfTest.restoreResult.activatedAtomically}")
                appendLine("  • Fault Rollback Safety   : ${if (selfTest.rollbackPreserved) "PASS (original workspace intact)" else "FAIL"}")
            }.trimEnd()
            QazWorkspaceSection.SUBSYSTEMS -> buildString {
                appendLine("=== HONEST SUBSYSTEM READINESS (NO FAKE BACKENDS) ===")
                s.subsystems.forEach { sub ->
                    val prefix = when (sub.state) {
                        QazSubsystemStatusState.AVAILABLE -> "[AVAILABLE]"
                        QazSubsystemStatusState.DEGRADED_FALLBACK -> "[FALLBACK]"
                        QazSubsystemStatusState.NOT_BUILT -> "[NOT BUILT]"
                        QazSubsystemStatusState.UNAVAILABLE -> "[UNAVAILABLE]"
                        QazSubsystemStatusState.BLOCKED -> "[BLOCKED]"
                    }
                    appendLine("$prefix ${sub.title} (${sub.plannedPhase})")
                    appendLine("  ${sub.detail}")
                    appendLine()
                }
            }.trimEnd()
            QazWorkspaceSection.CONTRACT_AUDIT -> buildString {
                appendLine("=== KMP :shared-contracts AUDIT & DIAGNOSTIC LOG ===")
                appendLine("Compatibility Result: ${if (s.contractCompatibility.passed) "ALL PASSED" else "FAILED"} (${s.contractCompatibility.checkedVectors} vectors)")
                s.contractCompatibility.details.forEach { appendLine("  $it") }
                appendLine("\nDiagnostic Log:")
                s.diagnosticLog.forEach { appendLine("  $it") }
            }.trimEnd()
        }

        contentArea.text = body
        contentArea.caretPosition = 0

        val unbuiltCount = s.subsystems.count {
            it.state == QazSubsystemStatusState.NOT_BUILT || it.state == QazSubsystemStatusState.BLOCKED
        }
        statusLabel.foreground = if (s.storageIntegrityPassed && s.contractCompatibility.passed) accentAmber else accentCoral
        statusLabel.text = "Section: ${s.activeSection.title} | Readiness=${QazCapabilityTruthRegistry.computeWeightedReadinessScorecard().weightedPercent}% | StorageIntegrity=${s.storageIntegrityPassed} | Contracts=${s.contractCompatibility.passed} | Honest NOT_BUILT/BLOCKED=$unbuiltCount"
    }
}
