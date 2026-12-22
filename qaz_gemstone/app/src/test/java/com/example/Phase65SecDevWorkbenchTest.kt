package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazCompanionResponder
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazSecDevWorkbench
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.ui.LinuxAppsSuiteScreen
import com.example.qaz.ui.TerminalCommandPaletteDialog
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase65SecDevWorkbenchTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
    }

    private fun b64Url(text: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(text.toByteArray(Charsets.UTF_8))

    @Test
    fun secDevWorkbenchJwtCryptoProcLintDiffAndEnvWork() {
        val insecureJwt = "${b64Url("""{"alg":"none","typ":"JWT"}""")}.${b64Url("""{"sub":"qaz_op","exp":1500000000}""")}.sigpart"
        val jwtOut = QazSecDevWorkbench.inspectJwt(insecureJwt)
        assertTrue(jwtOut.contains("\"sub\": \"qaz_op\""))
        assertTrue(jwtOut.contains("[CRIT] alg='none'"))
        assertTrue(jwtOut.contains("EXPIRED"))

        val encoded = QazSecDevWorkbench.base64Transform("enc", "QAZ_SecOps")
        assertEquals("QAZ_SecOps", QazSecDevWorkbench.base64Transform("dec", encoded))
        val urlEnc = QazSecDevWorkbench.base64Transform("urlenc", "a+b/c=")
        assertEquals("a+b/c=", QazSecDevWorkbench.base64Transform("urldec", urlEnc))

        val hmacOut = QazSecDevWorkbench.computeHmac("sha256", "k1", "payload")
        assertTrue(hmacOut.contains("HmacSHA256") && hmacOut.contains("Hex") && hmacOut.contains("Base64"))
        val shaOut = QazSecDevWorkbench.computeHash("sha256", "payload")
        assertTrue(shaOut.contains("SHA-256") && shaOut.contains("256"))

        val procSummary = QazSecDevWorkbench.inspectProcEntry("summary")
        assertTrue(procSummary.contains("PID / UID") && procSummary.contains("SELinux"))

        val tier3 = IsolationTier.TIER_3_DEV_WORKFLOW
        IsolationPolicyGuard.writeFileText(
            context,
            tier3,
            "sec_sample.py",
            "api_key = 'AKIA1234567890ABCDEF'\neval('1+1')\n",
        )
        val lintOut = QazSecDevWorkbench.lintScript(context, tier3, "sec_sample.py")
        assertTrue(lintOut.contains("[CRIT]") && lintOut.contains("eval()/exec()"))

        IsolationPolicyGuard.writeFileText(context, tier3, "diff_a.txt", "alpha\nbeta\ngamma")
        IsolationPolicyGuard.writeFileText(context, tier3, "diff_b.txt", "alpha\nbeta_patched\ngamma\ndelta")
        val diffOut = QazSecDevWorkbench.diffContainerFiles(context, tier3, "diff_a.txt", "diff_b.txt")
        assertTrue(diffOut.contains("- beta") && diffOut.contains("+ beta_patched") && diffOut.contains("+1") || diffOut.contains("+2"))

        QazSecDevWorkbench.setEnvVar(context, "QAZ_AUDIT_TARGET", "sandbox_local").getOrThrow()
        assertEquals("sandbox_local", QazSecDevWorkbench.loadEnvMap(context)["QAZ_AUDIT_TARGET"])
        QazSecDevWorkbench.unsetEnvVar(context, "QAZ_AUDIT_TARGET").getOrThrow()
        assertTrue("QAZ_AUDIT_TARGET" !in QazSecDevWorkbench.loadEnvMap(context))

        IsolationPolicyGuard.deleteEntry(context, tier3, "sec_sample.py")
        IsolationPolicyGuard.deleteEntry(context, tier3, "diff_a.txt")
        IsolationPolicyGuard.deleteEntry(context, tier3, "diff_b.txt")
    }

    @Test
    fun pythonTracebackBitwiseHexCsvAndPrintKwargsWork() {
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val script = """
            import csv
            mask = (0x0f & 0x06) | (0x01 << 3)
            print("mask", hex(mask), bin(mask), ord('A'), chr(66), sep=":", end="!")
            rows = csv.dict_parse("host,port\nlocalhost,8080\ndb,5432")
            print(rows[0]["host"], len(rows))
        """.trimIndent()
        val okRes = PythonContainerEngine.execute(script, tier4)
        assertEquals(null, okRes.error)
        assertTrue(okRes.stdout.contains("mask:0xe:0b1110:65:B!localhost 2"))

        val errScript = """
            x = 10
            y = 20
            z = missing_var + 1
        """.trimIndent()
        val errRes = PythonContainerEngine.execute(errScript, tier4)
        assertNotNull(errRes.error)
        assertTrue(errRes.error!!.contains("Traceback (line 3)"))
    }

    @Test
    fun terminalBuiltinsAndCompanionSecDevRoutingWork() {
        val tier = IsolationTier.TIER_3_DEV_WORKFLOW
        val x11 = X11ServerState()
        val bridge = ManagedBridgeAdapter.inspectStatus(false)

        val jwtRes = QazTerminalBuiltins.evaluate(
            context,
            "qaz-jwt ${b64Url("""{"alg":"HS256"}""")}.${b64Url("""{"role":"auditor"}""")}.sig",
            tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList(),
        )
        assertTrue(jwtRes.output.contains("auditor"))

        val b64Res = QazTerminalBuiltins.evaluate(context, "qaz-b64 enc hello", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(b64Res.output.contains("aGVsbG8="))

        val whichRes = QazTerminalBuiltins.evaluate(context, "which qaz-jwt", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(whichRes.output.contains("QAZ Gemstone shell builtin"))

        val tlsRes = QazTerminalBuiltins.evaluate(context, "qaz-tls example.com:8443", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertEquals(BuiltinAction.InspectTlsEndpoint("example.com:8443"), tlsRes.action)

        val auditRes = QazTerminalBuiltins.evaluate(context, "qaz-audit https://example.com", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertEquals(BuiltinAction.AuditHttpHeaders("https://example.com"), auditRes.action)

        val (npcReply, _) = QazCompanionResponder.reply("/secdev", tier, null, 1, 0, null)
        assertTrue(npcReply.contains("qaz-jwt") && npcReply.contains("qaz-tls") && npcReply.contains("Traceback"))
    }

    @Test
    fun linuxSuiteSecDevLabAndHexEditUpgradesRenderUi() {
        val tier3 = IsolationTier.TIER_3_DEV_WORKFLOW
        var selectedApp = LinuxAppKind.HEXEDIT
        composeTestRule.setContent {
            QazGemstoneTheme {
                LinuxAppsSuiteScreen(
                    activeLinuxApp = selectedApp,
                    activeTier = tier3,
                    ptyCount = 1,
                    openWindowCount = 0,
                    isMediaPlaying = false,
                    installedPkgCount = 4,
                    isLinuxDesktopMode = false,
                    onSelectLinuxApp = { selectedApp = it },
                    onOpenInVim = { _, _ -> },
                    onRunInTerminal = {},
                    onBackToDesktop = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("hexedit_tier_L2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hexedit_filter_input").assertIsDisplayed()

        composeTestRule.onNodeWithTag("linux_secdev_lab_toggle").performClick()
        composeTestRule.onNodeWithTag("linux_panel_secdev_lab").assertIsDisplayed()

        val sampleJwt = "${b64Url("""{"alg":"none"}""")}.${b64Url("""{"aud":"qaz"}""")}.sig"
        composeTestRule.onNodeWithTag("secdev_jwt_input").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("secdev_jwt_input").performTextInput(sampleJwt)
        composeTestRule.onNodeWithTag("secdev_jwt_run_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("secdev_output_box").performScrollTo().assertTextContains("qaz", substring = true)

        composeTestRule.onNodeWithTag("secdev_tab_proc").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("secdev_proc_refresh_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("secdev_output_box").performScrollTo().assertTextContains("PID / UID", substring = true)

        composeTestRule.onNodeWithTag("secdev_tab_lint").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("secdev_lint_run_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("secdev_output_box").performScrollTo().assertTextContains("Static Security", substring = true)
    }

    @Test
    fun terminalCommandPaletteDisplaysSecDevCategory() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                TerminalCommandPaletteDialog(
                    onInsertCommand = {},
                    onRunCommand = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("terminal_palette_cat_secdev_&_debug").performClick()
        composeTestRule.onNodeWithTag("terminal_palette_search").performTextInput("qaz-tls")
        composeTestRule.onNodeWithTag("terminal_palette_close").assertIsDisplayed()
    }
}
