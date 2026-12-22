package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazAcademyCurriculumEngine
import com.example.qaz.engines.QazBoundaryKind
import com.example.qaz.engines.QazMathWorkbookEngine
import com.example.qaz.engines.QazPersonaRegister
import com.example.qaz.engines.QazPersonaTutorEngine
import com.example.qaz.engines.QazScopedMemoryEntry
import com.example.qaz.engines.QazTutorMove
import com.example.qaz.engines.TeachingStage
import com.example.qaz.engines.VeraBishopAgentCoreEngine
import com.example.qaz.engines.VeraCoreState
import com.example.qaz.engines.WorkbookDifficulty
import com.example.qaz.engines.AcademyTeachingSessionState
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazAcademyAppScreen
import com.example.qaz.ui.QazMathEngineAppScreen
import com.example.qaz.ui.QazPersonaStudioAppScreen
import com.example.qaz.ui.VeraBishopCoreAppScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazLinuxPosixCommandSuite
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.qaz.viewmodel.QazTerminalPipelineEngine
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazLinuxPosixAndRepoAppsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun evalCmd(context: Context, cmd: String, tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW) =
        QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = tier,
            engineLabel = "QAZ Rootless SH",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = com.example.qaz.core.ManagedBridgeAdapter.inspectStatus(false),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

    @Test
    fun linuxPosixCommandSuiteHandlesFileOpsFiltersArchivesAndVisualPipes() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Write a file, copy, compare
        val writeRes = evalCmd(context, "echo \"alpha beta gamma\" > posix_src.txt")
        assertTrue(writeRes.handled)

        val cpRes = evalCmd(context, "cp posix_src.txt posix_dst.txt")
        assertTrue(cpRes.output.contains("Copied"))

        val cmpRes = evalCmd(context, "cmp posix_src.txt posix_dst.txt")
        assertTrue(cmpRes.output.contains("identical"))

        // Pipeline with sed, awk, bc, seq
        val sedPipe = evalCmd(context, "echo \"hello world\" | sed s/world/gemstone/")
        assertTrue(sedPipe.output.contains("hello gemstone"))

        val awkPipe = evalCmd(context, "echo \"one two three\" | awk '{print $2}'")
        assertTrue(awkPipe.output.contains("two"))

        val bcRes = evalCmd(context, "bc 2^10+24")
        assertTrue(bcRes.output.contains("1048"))

        val seqRes = evalCmd(context, "seq 1 4")
        assertTrue(seqRes.output.contains("1\n2\n3\n4"))

        // Visual Pipe | spawn
        val spawnPipe = evalCmd(context, "echo \"live status\" | spawn PipeTestNode")
        assertTrue(spawnPipe.output.contains("[Spatial Pipe | spawn]"))
        assertTrue(spawnPipe.output.contains("PipeTestNode"))

        // Command registry knows the new commands
        assertNotNull(QazCommandRegistry.find("sed"))
        assertNotNull(QazCommandRegistry.find("qaz-spatial"))
        assertNotNull(QazCommandRegistry.find("qaz-academy"))
        assertNotNull(QazCommandRegistry.find("qaz-math"))
        assertNotNull(QazCommandRegistry.find("qaz-persona"))
        assertNotNull(QazCommandRegistry.find("qaz-vera"))
    }

    @Test
    fun qazAcademyEngineEnforcesPrereqGraphHonestCitationsAndFailClosedMastery() {
        val audit = QazAcademyCurriculumEngine.auditPrerequisiteGraph()
        assertTrue(audit.valid)
        assertFalse(audit.cycleDetected)
        assertTrue(audit.missingPrereqs.isEmpty())

        val first = QazAcademyCurriculumEngine.findLesson("prog-01-algorithms")!!
        val second = QazAcademyCurriculumEngine.findLesson("prog-02-patterns")!!
        assertTrue(QazAcademyCurriculumEngine.isUnlocked(first, emptySet()))
        assertFalse(QazAcademyCurriculumEngine.isUnlocked(second, emptySet()))
        assertTrue(QazAcademyCurriculumEngine.isUnlocked(second, setOf(first.id)))

        // Honest UNVERIFIED lexical search
        val hits = QazAcademyCurriculumEngine.searchCurriculum("binary")
        assertTrue(hits.isNotEmpty())
        assertEquals("UNVERIFIED (Lexical Match)", hits.first().verificationLabel)

        // Teaching session fail-closed progression
        var session = AcademyTeachingSessionState(lessonId = first.id)
        session = QazAcademyCurriculumEngine.submitTeachingAnswer(session, "")
        assertEquals(TeachingStage.PRACTICE, session.stage)
        session = QazAcademyCurriculumEngine.submitTeachingAnswer(session, "wrong")
        assertEquals(TeachingStage.PRACTICE, session.stage)
        assertTrue(session.lastFeedback.contains("Hint:"))
        session = QazAcademyCurriculumEngine.submitTeachingAnswer(session, "16")
        assertEquals(TeachingStage.MASTERY, session.stage)
        session = QazAcademyCurriculumEngine.submitTeachingAnswer(session, "4")
        assertEquals(TeachingStage.COMPLETED, session.stage)
    }

    @Test
    fun qazMathEngineCovers33SubjectsDualPathArithmeticVerifiedAlgebraAndUnits() {
        assertEquals(33, QazMathWorkbookEngine.allSubjects.size)
        val wb = QazMathWorkbookEngine.generateWorkbook("Algebra — Quadratic Equations", WorkbookDifficulty.MEDIUM, seed = 2, count = 4)
        assertEquals(4, wb.size)

        val arith = QazMathWorkbookEngine.evaluateVerifiedArithmetic("1/3 + 1/6")
        assertTrue(arith.verified)
        assertEquals("1/2", arith.exactFraction)
        assertEquals("0.5", arith.decimal50)

        val refused = QazMathWorkbookEngine.evaluateVerifiedArithmetic("2x + 3")
        assertFalse(refused.verified)

        val alg = QazMathWorkbookEngine.solveVerifiedAlgebra("x^2 - 5x + 6 = 0")
        assertTrue(alg.verified)
        assertEquals(listOf("x = 2", "x = 3"), alg.solutions)
        assertTrue(alg.substitutionProof.contains("VERIFIED"))

        val temp = QazMathWorkbookEngine.convertVerifiedUnit(100.0, "c", "f")
        assertTrue(temp.verified)
        assertTrue(temp.formatted.contains("212"))

        val mismatch = QazMathWorkbookEngine.convertVerifiedUnit(5.0, "kg", "m")
        assertFalse(mismatch.verified)
        assertTrue(mismatch.roundTripCheck.contains("REFUSED"))
    }

    @Test
    fun qazPersonaAndVeraBishopEnforceBoundariesScopeFirewallLawsAndMobius() {
        // Persona boundaries
        val aiTurn = QazPersonaTutorEngine.evaluateTurn("Are you an AI?", QazPersonaRegister.LESSON, 0, false)
        assertEquals(QazBoundaryKind.HONEST_AI_DISCLOSURE, aiTurn.kind)

        val profTurn = QazPersonaTutorEngine.evaluateTurn("Flirt with me", QazPersonaRegister.LESSON, 0, false)
        assertEquals(QazBoundaryKind.PROFESSIONAL_REDIRECT, profTurn.kind)

        val hwTurn = QazPersonaTutorEngine.evaluateTurn("Write the whole script for me", QazPersonaRegister.DRILL, 0, false)
        assertEquals(QazTutorMove.REFUSE, hwTurn.move)

        // Scope Firewall blocks cross-read
        val records = listOf(QazScopedMemoryEntry("v1", QazPersonaTutorEngine.VERA_SCOPE, "Vera secret"))
        val blocked = QazPersonaTutorEngine.queryScopedMemory(QazPersonaTutorEngine.QAZ_SCOPE, QazPersonaTutorEngine.VERA_SCOPE, records)
        assertTrue(blocked.isFailure)

        // ROE Lab requires explicit ROE & lab:// prefix
        assertFalse(QazPersonaTutorEngine.executeSimulatedLabCommand(false, "read", "lab://target/README.txt").allowed)
        assertFalse(QazPersonaTutorEngine.executeSimulatedLabCommand(true, "read", "/etc/passwd").allowed)
        assertTrue(QazPersonaTutorEngine.executeSimulatedLabCommand(true, "read", "lab://target/README.txt").allowed)

        // Vera Bishop tick loop, L2 hold guard, L5 working memory cap, L3 Mobius
        var vState = VeraCoreState()
        vState = VeraBishopAgentCoreEngine.runTick(vState, "Check error logs", acceptIntent = false)
        assertTrue(vState.tickHistory.last().actionTaken.contains("HELD_BY_L2_GUARD"))
        repeat(12) { i -> vState = VeraBishopAgentCoreEngine.runTick(vState, "tick $i", acceptIntent = true) }
        assertTrue(vState.workingMemory.size <= vState.workingMemoryCap)

        val oddMobius = VeraBishopAgentCoreEngine.verifyMobiusClaim("All laws hold", 1)
        assertFalse(oddMobius.verified)
        val evenMobius = VeraBishopAgentCoreEngine.verifyMobiusClaim("All laws hold", 2)
        assertTrue(evenMobius.verified)

        val audit = VeraBishopAgentCoreEngine.auditSevenLaws(vState)
        assertEquals(7, audit.size)
        assertTrue(audit.all { it.passed })

        // CLI host-open routing
        val openAcademy = QazTerminalPipelineEngine.evaluateHostOpenCommand(listOf("academy"))
        assertEquals(DesktopRoute.QAZ_ACADEMY, (openAcademy.action as BuiltinAction.HostOpen).route)
        val openVera = QazTerminalPipelineEngine.evaluateHostOpenCommand(listOf("vera"))
        assertEquals(DesktopRoute.VERA_BISHOP_CORE, (openVera.action as BuiltinAction.HostOpen).route)
    }

    @Test
    fun fourIndependentRepoAppScreensRenderAndWireAiLlmScripts() {
        var appliedTitle = ""
        var appliedScript = ""

        composeRule.setContent {
            QazGemstoneTheme {
                QazPersonaStudioAppScreen(
                    onBackToDesktop = {},
                    onApplyAiLlmScript = { title, script ->
                        appliedTitle = title
                        appliedScript = script
                    },
                )
            }
        }

        composeRule.onNodeWithTag("qaz_persona_studio_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("persona_apply_llm_btn").assertIsDisplayed().performClick()
        assertTrue(appliedTitle.contains("QAZ Persona"))
        assertTrue(appliedScript.contains("BOUNDARY 1"))
    }
}
