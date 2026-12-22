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
import com.example.qaz.engines.QazAndroidApiCompatMatrixEngine
import com.example.qaz.engines.QazDexChromeOsWindowingEngine
import com.example.qaz.engines.QazKmpDomainContractEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazWin11ConPtyAdapterEngine
import com.example.qaz.engines.QazWin11PathAndPackagingEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra9CrossPlatformStudioCard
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
class QEEra9Part1AndroidKmpWin11Test {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0801To0810_androidApiCompat_verifiesApi26Through36AndOemProfiles() {
        val report = QazAndroidApiCompatMatrixEngine.runAndroidCompatAudit()
        assertTrue(report.allPassed)
        assertTrue(report.api26FallbackVerified)
        assertTrue(report.api33PhotoPickerVerified)
        assertTrue(report.api36EdgeToEdgeVerified)
        assertTrue(report.minMaxBoundsVerified)
        assertTrue(report.oemCount >= 5)
    }

    @Test
    fun qe0811To0820_dexChromeOsWindowing_verifiesFreeformBoundsPointerAndCaptionSafe() {
        val report = QazDexChromeOsWindowingEngine.runDexChromeOsAudit()
        assertTrue(report.allPassed)
        assertTrue(report.dexWindowingVerified)
        assertTrue(report.chromeOsWindowingVerified)
        assertTrue(report.minBoundsClampVerified)
        assertTrue(report.pointerAndKeyboardVerified)
        assertTrue(report.captionInsetSafeVerified)
    }

    @Test
    fun qe0821To0830_kmpDomainContracts_verifiesRoundTripForwardCompatAndMajorReject() {
        val report = QazKmpDomainContractEngine.runKmpContractAudit()
        assertTrue(report.allPassed)
        assertEquals(4, report.targetPlatformCount)
        assertTrue(report.roundTripVerified)
        assertTrue(report.unknownFieldForwardCompatVerified)
        assertTrue(report.majorMismatchRejected)
        assertTrue(report.zeroAndroidImportsVerified)
    }

    @Test
    fun qe0831To0840_win11ConPty_verifiesCrlfNormAllowlistAndInjectionGuard() {
        val report = QazWin11ConPtyAdapterEngine.runWin11ConPtyAudit()
        assertTrue(report.allPassed)
        assertEquals(320, report.clampedCols)
        assertEquals(12, report.clampedRows)
        assertTrue(report.crlfNormalizedVerified)
        assertTrue(report.injectionBlockedVerified)
        assertTrue(report.allowlistEnforcedVerified)
        assertTrue(report.zeroUacElevationVerified)
        assertFalse(QazWin11ConPtyAdapterEngine.isSafeConPtyArgument("run && whoami"))
    }

    @Test
    fun qe0841To0850_win11PathAndPackaging_blocksUncDosNamesAndGeneratesPerUserMsi() {
        val report = QazWin11PathAndPackagingEngine.runWin11PkgAudit()
        assertTrue(report.allPassed)
        assertTrue(report.normalizedPathVerified)
        assertTrue(report.uncAndDeviceBlocked)
        assertTrue(report.reservedDosNameBlocked)
        assertTrue(report.perUserMsiManifestVerified)
        assertTrue(QazWin11PathAndPackagingEngine.normalizeSafeRelativePath("..\\..\\boot.ini").isFailure)
    }

    @Test
    fun qe0801To0850_cliAndPythonBridge_routeAllFiveCommandsAndPassEra9Part1Audit() {
        listOf(
            "qaz-qe-apicompat",
            "qaz-qe-dexcos",
            "qaz-qe-kmpcore",
            "qaz-qe-win11pty",
            "qaz-qe-win11pkg",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE9-P1-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-apicompat audit").output.contains("PASS (ANDROID API 26-36 MULTI-OEM COMPAT VERIFIED)"))
        assertTrue(eval("qaz-qe-dexcos audit").output.contains("PASS (SAMSUNG DEX & CHROMEOS WINDOWING VERIFIED)"))
        assertTrue(eval("qaz-qe-kmpcore audit").output.contains("PASS (KMP PURE DOMAIN CONTRACTS & SCHEMA COMPAT VERIFIED)"))
        assertTrue(eval("qaz-qe-win11pty audit").output.contains("PASS (WIN11 CONPTY ADAPTER & INJECTION GUARD VERIFIED)"))
        assertTrue(eval("qaz-qe-win11pkg audit").output.contains("PASS (WIN11 PATH SAFETY, UNC GUARD & MSI MANIFEST VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era9_part1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0801–QE.0850", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 850L)
        assertEquals(true, pyAudit["android_compat_ok"])
        assertEquals(true, pyAudit["dex_chromeos_ok"])
        assertEquals(true, pyAudit["kmp_contracts_ok"])
        assertEquals(true, pyAudit["win11_pty_ok"])
        assertEquals(true, pyAudit["win11_pkg_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 850)
    }

    @Test
    fun qe0801To0850_era9StudioCardPart1_rendersAndRunsAllFiveInteractiveAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra9CrossPlatformStudioCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era9_crossplat_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era9_subpart_part1").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_apicompat_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_dexcos_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_kmpcore_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_win11pty_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_win11pkg_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_output_console").performScrollTo().assertIsDisplayed()
    }
}
