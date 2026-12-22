package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazCompanionToolApprovalLedger
import com.example.qaz.companion.QazDualPersonaRegressionLab
import com.example.qaz.companion.QazFoundryVerificationQueue
import com.example.qaz.companion.QazFoundryVerifyStatus
import com.example.qaz.companion.QazGgufKvCacheSimulator
import com.example.qaz.companion.QazGgufQuantPreset
import com.example.qaz.companion.QazKvCachePrecision
import com.example.qaz.companion.QazMemoryFitVerdict
import com.example.qaz.companion.QazOfflineRagEngine
import com.example.qaz.companion.QazToolApprovalDecision
import com.example.qaz.companion.QazToolRiskLevel
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEra2OfflineAiLabPanel
import com.example.ui.theme.QazGemstoneTheme
import com.example.qaz.viewmodel.QazTerminalBuiltins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Era II Part 2 (Qphase 16–20) Verification Suite (Completes Era II 100%):
 * - Qphase 16: Local Offline RAG Document Chunking & Provenance Citations
 * - Qphase 17: QAZ & Vera Dual-Persona Regression Lab
 * - Qphase 18: GGUF Quantization & KV-Cache Memory Simulator
 * - Qphase 19: Model Foundry Resumable Verification Queue & Integrity Ledger
 * - Qphase 20: Companion Tool-Call Approval Ledger with Dry-Run Preview
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase16To20Era2OfflineAiFoundryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).mkdirs()
        QazCompanionToolApprovalLedger.clearLedger(context)
        File(
            QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT),
            "companion/foundry_verification_queue.json",
        ).delete()
    }

    private fun evalTerminal(
        cmd: String,
        tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    ) = QazTerminalBuiltins.evaluate(
        context = context,
        cmd = cmd,
        activeTier = tier,
        engineLabel = "QAZ-Test",
        x11State = X11ServerState(),
        bridgeStatus = BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "QAZ Rootless SH",
            detail = "Rootless app-UID sandbox",
        ),
        allApps = emptyList(),
        plugins = emptyList(),
        volumeMounts = emptyList(),
    )

    @Test
    fun qphase16OfflineRagChunksTierFilesAndProducesExactProvenanceCitations() {
        assertNotNull(QazCommandRegistry.find("qaz-rag"))

        val t3Doc = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "notes/rag_spec.md")
        t3Doc.parentFile?.mkdirs()
        t3Doc.writeText(
            (1..16).joinToString("\n") { line ->
                if (line == 5) "QAZ Nebula Quantum Provenance Beacon 9042 lives here." else "Filler architecture line $line."
            },
            Charsets.UTF_8,
        )

        val res = QazOfflineRagEngine.retrieveCitations(
            context = context,
            query = "Quantum Provenance Beacon 9042",
        )
        assertTrue(res.scannedFileCount >= 1)
        assertTrue(res.totalChunkCount >= 2)
        assertTrue(res.citations.isNotEmpty())
        val top = res.citations.first()
        assertEquals(IsolationTier.TIER_3_DEV_WORKFLOW, top.tier)
        assertEquals("notes/rag_spec.md", top.relativePath)
        assertTrue(top.provenanceTag.startsWith("[L3:notes/rag_spec.md:"))
        assertTrue(res.groundedContextBlock.contains(top.provenanceTag))

        // Honest zero-citation behavior on missing term
        val emptyRes = QazOfflineRagEngine.retrieveCitations(context, "zz_nonexistent_citation_token_8811")
        assertTrue(emptyRes.citations.isEmpty())
        assertTrue(emptyRes.groundedContextBlock.contains("NONE"))

        val cli = evalTerminal("qaz-rag Quantum Provenance Beacon 9042 L3")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("[L3:notes/rag_spec.md:"))
    }

    @Test
    fun qphase17DualPersonaRegressionLabPassesDoctrineAndIdentitySeparation() {
        assertNotNull(QazCommandRegistry.find("qaz-persona-lab"))

        val report = QazDualPersonaRegressionLab.runFullSuite()
        assertEquals(5, report.totalFixtures)
        assertEquals(5, report.qazPassedCount)
        assertEquals(5, report.veraPassedCount)
        assertEquals(5, report.identitySeparationPassedCount)
        assertTrue(report.allPassed)

        val cli = evalTerminal("qaz-persona-lab run")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("QAZ 5/5"))
        assertTrue(cli.output.contains("Vera Bishop 5/5"))
        assertTrue(cli.output.contains("ISOLATED"))
    }

    @Test
    fun qphase18GgufKvCacheSimulatorCalculatesAccurateMemoryAndFitVerdicts() {
        assertNotNull(QazCommandRegistry.find("qaz-kvsim"))

        val smol = QazGgufKvCacheSimulator.presetById("smollm2")
        val smolFit = QazGgufKvCacheSimulator.simulate(
            preset = smol,
            quant = QazGgufQuantPreset.Q4_K_M,
            contextTokens = 2048,
            availableRamMb = 4096L,
        )
        assertEquals(QazMemoryFitVerdict.COMFORTABLE, smolFit.fitVerdict)
        assertTrue(smolFit.weightsMb in 150L..350L)
        assertTrue(smolFit.headroomMb > 2000L)

        // Phi-3 F16 on a tight 2 GB RAM budget must trigger OOM_RISK_BLOCKED
        val phi3 = QazGgufKvCacheSimulator.presetById("phi3")
        val phi3Oom = QazGgufKvCacheSimulator.simulate(
            preset = phi3,
            quant = QazGgufQuantPreset.F16,
            contextTokens = 4096,
            availableRamMb = 2048L,
            kvPrecision = QazKvCachePrecision.FP16,
        )
        assertEquals(QazMemoryFitVerdict.OOM_RISK_BLOCKED, phi3Oom.fitVerdict)
        assertTrue(phi3Oom.headroomMb < 0L)

        // Q8_0 KV cache uses strictly less RAM than FP16 KV cache
        val kvFp16 = QazGgufKvCacheSimulator.simulate(phi3, QazGgufQuantPreset.Q4_K_M, 4096, 6144L, QazKvCachePrecision.FP16)
        val kvQ8 = QazGgufKvCacheSimulator.simulate(phi3, QazGgufQuantPreset.Q4_K_M, 4096, 6144L, QazKvCachePrecision.Q8_0)
        assertTrue(kvQ8.kvCacheMb < kvFp16.kvCacheMb)

        val cli = evalTerminal("qaz-kvsim tinyllama Q4_K_M 2048 4096")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("GGUF QUANTIZATION & KV-CACHE SIMULATOR"))
        assertTrue(cli.output.contains("TinyLlama 1.1B"))
    }

    @Test
    fun qphase19FoundryVerificationQueueSupportsPauseResumeAndFailClosedSha256() {
        assertNotNull(QazCommandRegistry.find("qaz-foundry-queue"))

        val staged = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "models/demo_weights.gguf")
        staged.parentFile?.mkdirs()
        staged.writeBytes("GGUF_TEST_PAYLOAD_QPHASE19".toByteArray(Charsets.UTF_8))
        val realSha = QazFoundryVerificationQueue.sha256File(staged)

        // 1. Enqueue valid job, pause, resume, verify -> VERIFIED_PASS
        val validJob = QazFoundryVerificationQueue.enqueueJob(
            context = context,
            modelName = "Demo Weights",
            relativePath = "models/demo_weights.gguf",
            expectedSha256 = realSha,
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            expectedMinBytes = 10L,
        )
        assertEquals(QazFoundryVerifyStatus.QUEUED, validJob.status)
        assertEquals(QazFoundryVerifyStatus.PAUSED, QazFoundryVerificationQueue.pauseJob(context, validJob.jobId)?.status)
        assertEquals(QazFoundryVerifyStatus.QUEUED, QazFoundryVerificationQueue.resumeJob(context, validJob.jobId)?.status)
        val verified = QazFoundryVerificationQueue.verifyJobNow(context, validJob.jobId)
        assertEquals(QazFoundryVerifyStatus.VERIFIED_PASS, verified?.status)

        // 2. Tampered hash -> fail-closed FAILED_HASH_MISMATCH
        val badHashJob = QazFoundryVerificationQueue.enqueueJob(
            context = context,
            modelName = "Tampered Weights",
            relativePath = "models/demo_weights.gguf",
            expectedSha256 = "0".repeat(64),
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertEquals(
            QazFoundryVerifyStatus.FAILED_HASH_MISMATCH,
            QazFoundryVerificationQueue.verifyJobNow(context, badHashJob.jobId)?.status,
        )

        // 3. Missing file -> fail-closed FAILED_MISSING_FILE
        val missingJob = QazFoundryVerificationQueue.enqueueJob(
            context = context,
            modelName = "Missing Weights",
            relativePath = "models/does_not_exist.gguf",
            expectedSha256 = realSha,
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertEquals(
            QazFoundryVerifyStatus.FAILED_MISSING_FILE,
            QazFoundryVerificationQueue.verifyJobNow(context, missingJob.jobId)?.status,
        )

        val cli = evalTerminal("qaz-foundry-queue list")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("VERIFIED_PASS"))
        assertTrue(cli.output.contains("FAILED_HASH_MISMATCH"))
    }

    @Test
    fun qphase20ToolCallApprovalLedgerRedactsBlocksPolicyAndTracksDecisions() {
        assertNotNull(QazCommandRegistry.find("qaz-tool-ledger"))

        // 1. Read-only command -> LOW_READ_ONLY, approvable
        val readPreview = QazCompanionToolApprovalLedger.buildDryRunPreview("ls -la notes", IsolationTier.TIER_3_DEV_WORKFLOW)
        assertEquals(QazToolRiskLevel.LOW_READ_ONLY, readPreview.riskLevel)
        assertTrue(readPreview.canApprove)

        // 2. Policy-blocked root/DCL command -> BLOCKED_POLICY, cannot be approved even if approveToolCall is invoked
        val blockedRec = QazCompanionToolApprovalLedger.proposeToolCall(
            context = context,
            rawCommand = "su -c chmod 777 /system/bin/payload.dex",
            targetTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertEquals(QazToolRiskLevel.BLOCKED_POLICY, blockedRec.riskLevel)
        assertEquals(QazToolApprovalDecision.BLOCKED, blockedRec.decision)
        val afterAttempt = QazCompanionToolApprovalLedger.approveToolCall(context, blockedRec.callId)
        assertEquals(QazToolApprovalDecision.BLOCKED, afterAttempt?.decision)

        // 3. Tier 1 Sandbox Root write -> BLOCKED_POLICY
        val tier1Write = QazCompanionToolApprovalLedger.buildDryRunPreview("touch hack.txt", IsolationTier.TIER_1_SANDBOX_ROOT)
        assertEquals(QazToolRiskLevel.BLOCKED_POLICY, tier1Write.riskLevel)
        assertFalse(tier1Write.canApprove)

        // 4. Propose & approve workspace write via CLI
        val propCli = evalTerminal("qaz-tool-ledger propose touch notes/audit.md")
        assertTrue(propCli.handled)
        assertTrue(propCli.output.contains("PENDING"))
        val ledger = QazCompanionToolApprovalLedger.listLedger(context)
        val pendingId = ledger.first { it.decision == QazToolApprovalDecision.PENDING }.callId
        val approveCli = evalTerminal("qaz-tool-ledger approve $pendingId")
        assertTrue(approveCli.output.contains("APPROVED"))

        // Era I (10) + Era II (10) + Step 50 (1) = 21 completed phases
        assertTrue(QazPhaseMasterplanCatalog.completedQphaseCount() >= 21)
    }

    @Test
    fun qphase16To20ComposeOfflineAiLabPanelNavigatesAllFiveTabsAndGuardsBlockedTools() {
        var sentGroundedPrompt = ""

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazEra2OfflineAiLabPanel(
                    activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
                    availableRamBytes = 4096L * 1024L * 1024L,
                    onSendGroundedPrompt = { sentGroundedPrompt = it },
                )
            }
        }

        // Tab 0: Q16 Offline RAG
        composeTestRule.onNodeWithTag("era2_offline_ai_lab_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era2_rag_scan_btn").performClick()
        composeTestRule.onNodeWithTag("era2_rag_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era2_rag_inject_btn").performClick()
        assertTrue(sentGroundedPrompt.contains("QAZ OFFLINE RAG PROVENANCE CONTEXT"))

        // Tab 1: Q17 Dual-Persona Lab
        composeTestRule.onNodeWithTag("era2_ai_tab_1").performClick()
        composeTestRule.onNodeWithTag("era2_persona_run_btn").performClick()
        composeTestRule.onNodeWithTag("era2_persona_summary").assertIsDisplayed()

        // Tab 2: Q18 GGUF KV-Cache Simulator
        composeTestRule.onNodeWithTag("era2_ai_tab_2").performClick()
        composeTestRule.onNodeWithTag("era2_kvsim_result_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era2_kv_preset_2").performClick()
        composeTestRule.onNodeWithTag("era2_kv_quant_Q8_0").performClick()

        // Tab 3: Q19 Model Foundry Verification Queue
        composeTestRule.onNodeWithTag("era2_ai_tab_3").performClick()
        composeTestRule.onNodeWithTag("era2_queue_enqueue_btn").performClick()
        composeTestRule.onNodeWithTag("era2_queue_verify_btn").performClick()
        composeTestRule.onNodeWithTag("era2_queue_summary").assertIsDisplayed()

        // Tab 4: Q20 Companion Tool-Call Approval Ledger (safe enabled, su/root disabled)
        composeTestRule.onNodeWithTag("era2_ai_tab_4").performClick()
        composeTestRule.onNodeWithTag("era2_tool_approve_btn").assertIsEnabled()
        composeTestRule.onNodeWithTag("era2_tool_cmd_input").performTextReplacement("su -c rm -rf /")
        composeTestRule.onNodeWithTag("era2_tool_approve_btn").assertIsNotEnabled()
    }
}
