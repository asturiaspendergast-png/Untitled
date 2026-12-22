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
import com.example.qaz.engines.QazMessengerEncryptedVaultEngine
import com.example.qaz.engines.QazOcarinaBreathEnvelopeEngine
import com.example.qaz.engines.QazOcarinaStudioLooperEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazQeBreathConsentState
import com.example.qaz.engines.QazSkullGemsDspPlaylistEngine
import com.example.qaz.engines.QazX11VectorAppletSuiteEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionRemasterHubCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra7Part2SkullGemsAndCreativeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0651To0660_ocarinaStudioLooper_verifiesFourScalesQuantizerAndAtomicTier3Save() {
        val report = QazOcarinaStudioLooperEngine.runOcarinaStudioAudit(context)
        assertTrue(report.status.startsWith("PASS"))
        assertEquals(4, report.supportedScales)
        assertEquals(4, report.trackCount)
        assertEquals(100, report.practiceAccuracyPercent)
        assertTrue(report.atomicRoundTripVerified)
        assertTrue(report.zeroMicRequired)
    }

    @Test
    fun qe0661To0670_ocarinaBreathEnvelope_enforcesOptInGateAndZeroDiskAudioPrivacy() {
        val report = QazOcarinaBreathEnvelopeEngine.runBreathEnvelopeAudit(context)
        assertTrue(report.status.startsWith("PASS"))
        assertTrue(report.blockedWithoutOptIn)
        assertTrue(report.silenceSquelched)
        assertTrue(report.breathPeakEnvelope > 0.50f)
        assertTrue(report.releaseDecayVerified)
        assertTrue(report.zeroAudioFilesOnDisk)
        assertTrue(report.bufferZeroizedAfterRead)

        val blocked = QazOcarinaBreathEnvelopeEngine.processTransientPcmFrame(
            pcmBuffer = ShortArray(64) { 16000 },
            consent = QazQeBreathConsentState(optInEnabled = false, runtimePermissionGranted = false),
        )
        assertFalse(blocked.captureAllowed)
        assertEquals(0f, blocked.smoothedEnvelope, 0.0001f)
    }

    @Test
    fun qe0671To0680_skullGemsDspPlaylist_verifiesTenBandEqThermalCadenceAndPathGuard() {
        val report = QazSkullGemsDspPlaylistEngine.runSkullGemsDspAudit(context)
        assertTrue(report.status.startsWith("PASS"))
        assertEquals(10, report.eqBandCount)
        assertEquals(12.0f, report.clampedPeakDb, 0.001f)
        assertEquals(60, report.nominalRefreshHz)
        assertEquals(15, report.thermalThrottledHz)
        assertTrue(report.traversalRejected)
        assertTrue(report.playlistRoundTripVerified)
        assertFalse(QazSkullGemsDspPlaylistEngine.isSafeOfflineTrackPath("../secrets/key.ogg"))
    }

    @Test
    fun qe0681To0690_messengerEncryptedVault_verifiesAesGcmTamperBlockAndSecretRedaction() {
        val report = QazMessengerEncryptedVaultEngine.runMessengerVaultAudit(context)
        assertTrue(report.status.startsWith("PASS"))
        assertEquals(3, report.localChannelCount)
        assertTrue(report.encryptionRoundTripOk)
        assertTrue(report.tamperRejected)
        assertTrue(report.secretRedactionOk)
        assertTrue(report.atomicVaultWriteOk)
        assertTrue(report.offlineOnlyVerified)
        assertFalse(QazMessengerEncryptedVaultEngine.isValidStickerTag(":remote_evil_img:"))
    }

    @Test
    fun qe0691To0700_x11VectorAppletSuite_verifiesAllSixNativeAppletsWithZeroXServer() {
        val report = QazX11VectorAppletSuiteEngine.runX11SuiteAudit()
        assertTrue(report.status.startsWith("PASS"))
        assertEquals(6, report.appletCount)
        assertTrue(report.xclockVerified)
        assertTrue(report.xsysmonVerified)
        assertEquals(67.0, report.xcalcResult ?: 0.0, 1e-6)
        assertTrue(report.xcalcDivZeroGuarded)
        assertTrue(report.zeroExternalXServer)
        assertNull(QazX11VectorAppletSuiteEngine.evaluateXCalc("10 / 0"))
    }

    @Test
    fun qe0651To0700_cliPythonBridgeAndMasterplan_passEra7CompleteAuditAt700Steps() {
        listOf(
            "qaz-qe-ocstudio",
            "qaz-qe-ocbreath",
            "qaz-qe-skullgems",
            "qaz-qe-messenger",
            "qaz-qe-x11suite",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE7-P2-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-ocstudio audit").output.contains("PASS (4-TRACK LOOPER & SCALE TRAINER VERIFIED)"))
        assertTrue(eval("qaz-qe-ocbreath audit").output.contains("PASS (OPT-IN ZERO-DISK BREATH ENVELOPE VERIFIED)"))
        assertTrue(eval("qaz-qe-skullgems audit").output.contains("PASS (10-BAND EQ, SPECTRUM & OFFLINE QUEUE VERIFIED)"))
        assertTrue(eval("qaz-qe-messenger audit").output.contains("PASS (OFFLINE CHANNELS & AES-256-GCM VAULT VERIFIED)"))
        assertTrue(eval("qaz-qe-x11suite audit").output.contains("PASS (ALL 6 NATIVE X11 VECTOR APPLETS VERIFIED)"))
        assertTrue(eval("qaz-qe-x11suite calc (4 + 6) * 5").output.contains("50.0"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era7_complete_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0601–QE.0700", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 700L)
        assertEquals(true, pyAudit["part1_ok"])
        assertEquals(true, pyAudit["ocarina_studio_ok"])
        assertEquals(true, pyAudit["ocarina_breath_ok"])
        assertEquals(true, pyAudit["skullgems_dsp_ok"])
        assertEquals(true, pyAudit["messenger_vault_ok"])
        assertEquals(true, pyAudit["x11_suite_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 700)
        assertTrue(QazPhaseMasterplanCatalog.formatQEvolutionReport().contains("COMPLETE: QE.0001"))
    }

    @Test
    fun qe0651To0700_era7HubTabAndPart2Actions_renderAndExecuteAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionRemasterHubCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe00_studio_tab_qe_era7").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_creative_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era7_subpart_part2").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_ocstudio_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_ocbreath_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_skullgems_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_messenger_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_x11suite_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_output_console").performScrollTo().assertIsDisplayed()
    }
}
