package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonAstLintEngine
import com.example.qaz.engines.QazPythonCryptoRecipeEngine
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazPythonTabularDataEngine
import com.example.qaz.engines.QazPythonTestRunnerEngine
import com.example.qaz.engines.QazPythonTextPipelineEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra2PythonStudioCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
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
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra2Part2PythonToolingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0151To0160_pythonAstLint_catchesSyntaxSandboxAndSecretIssuesWhilePassingCleanCode() {
        val audit = QazPythonAstLintEngine.runSelfTestAudit(context)
        assertTrue(audit.allPassed)
        assertTrue(audit.cleanSnippetPassed)
        assertTrue(audit.syntaxErrorCaught)
        assertTrue(audit.sandboxCallCaught)
        assertTrue(audit.secretLiteralCaught)
        assertTrue(audit.auditFile.isFile)

        val unclosed = QazPythonAstLintEngine.analyzeSource("print('unterminated\n")
        assertFalse(unclosed.clean)
        assertTrue(unclosed.diagnostics.any { it.ruleId == "PY-SYNTAX-003" })
    }

    @Test
    fun qe0161To0170_tabularData_filtersSortsAggregatesRoundTripsJsonAndExportsCsv() {
        val report = QazPythonTabularDataEngine.runTabularTransformAudit(context, exportCsv = true)
        assertTrue(report.allPassed)
        assertEquals(5, report.inputRows)
        assertEquals(4, report.filteredRows)
        assertEquals(4, report.aggregate.numericCount)
        assertEquals(90.0, report.aggregate.min, 0.001)
        assertEquals(240.0, report.aggregate.max, 0.001)
        assertTrue(report.jsonRoundTripMatches)
        assertNotNull(report.exportedCsvFile)
        assertTrue(report.exportedCsvFile!!.isFile)
    }

    @Test
    fun qe0171To0180_cryptoRecipes_verifiesNistKatsHmacPbkdf2AndAes256GcmTamperDetection() {
        val report = QazPythonCryptoRecipeEngine.runCryptoRecipeSelfTest(context)
        assertTrue(report.allPassed)
        assertTrue(report.sha256KnownAnswerPassed)
        assertTrue(report.sha512KnownAnswerPassed)
        assertTrue(report.hmacSha256Verified)
        assertTrue(report.pbkdf2KeyDerivationVerified)
        assertTrue(report.aes256GcmRoundTripPassed)
        assertTrue(report.aes256GcmTamperRejected)
        assertTrue(report.auditFile.isFile)
    }

    @Test
    fun qe0181To0190_textPipeline_rejectsReDoSRedactsSecretsAndBuildsLogHistogram() {
        assertFalse(QazPythonTextPipelineEngine.validateSafeRegex("(a+)+$").first)
        assertTrue(QazPythonTextPipelineEngine.validateSafeRegex("""\[INFO\]\s+\w+""").first)

        val report = QazPythonTextPipelineEngine.runTextPipelineAudit(context)
        assertTrue(report.allPassed)
        assertEquals(4, report.linesProcessed)
        assertTrue(report.secretsRedacted >= 2)
        assertTrue(report.unsafeRegexRejected)
        assertEquals(2, report.levelHistogram["INFO"])
        assertTrue(report.auditFile.isFile)
    }

    @Test
    fun qe0191To0200_pythonTestRunner_executesSuiteDeterministicallyAndExportsMarkdown() {
        val reportA = QazPythonTestRunnerEngine.runSuite(context, exportMarkdown = true)
        val reportB = QazPythonTestRunnerEngine.runSuite(context, exportMarkdown = false)
        assertTrue(reportA.allPassed)
        assertEquals(5, reportA.passedCount)
        assertEquals(0, reportA.failedCount)
        assertEquals(64, reportA.runFingerprintSha256.length)
        assertEquals(reportA.runFingerprintSha256, reportB.runFingerprintSha256)
        assertNotNull(reportA.exportedReportFile)
        assertTrue(reportA.exportedReportFile!!.isFile)
    }

    @Test
    fun qe0151To0200_cliAndPythonBridge_routeAllFiveCommandsAndPassCompleteEra2Audit() {
        listOf("qaz-qe-pyast", "qaz-qe-pydata", "qaz-qe-pycrypto", "qaz-qe-pytext", "qaz-qe-pytest").forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_4_PYTHON_STORAGE,
            engineLabel = "QAZ-QE2-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-pyast audit").output.contains("PASS (AST LINT RULES VERIFIED)"))
        assertTrue(eval("qaz-qe-pydata audit").output.contains("PASS (TABULAR PIPELINE VERIFIED)"))
        assertTrue(eval("qaz-qe-pycrypto audit").output.contains("PASS (CRYPTO RECIPES VERIFIED)"))
        assertTrue(eval("qaz-qe-pytext audit").output.contains("PASS (TEXT PIPELINE VERIFIED)"))
        assertTrue(eval("qaz-qe-pytext check-regex (a+)+$").output.contains("safe=false"))
        assertTrue(eval("qaz-qe-pytest run").output.contains("5/5 PASSED"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era2_complete_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0101–QE.0200", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 200L)
        assertEquals(true, pyAudit["part1_ok"])
        assertEquals(true, pyAudit["ast_lint_ok"])
        assertEquals(true, pyAudit["tabular_data_ok"])
        assertEquals(true, pyAudit["crypto_recipes_ok"])
        assertEquals(true, pyAudit["text_pipeline_ok"])
        assertEquals(true, pyAudit["test_runner_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 200)
    }

    @Test
    fun qe0151To0200_era2PythonStudioCard_switchesToPart2AndExecutesAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra2PythonStudioCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era2_python_studio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era2_subpart_part2").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_ast_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_data_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_crypto_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_text_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_test_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_output_console").performScrollTo().assertIsDisplayed()
    }
}
