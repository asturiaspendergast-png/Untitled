package com.example

import android.content.Context
import androidx.compose.ui.input.key.Key
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazHardwareShortcutAction
import com.example.qaz.engines.QazInputAndPostureObserver
import com.example.qaz.engines.QazMediaDspAndSoakCertifier
import com.example.qaz.engines.QazPackageTransactionOutcome
import com.example.qaz.engines.QazVerifiedPackageTransactionEngine
import com.example.qaz.model.DesktopRoute
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave7InputPackageSbomDspAndSoakTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `AD-05 UX-03 QazInputAndPostureObserver inspects input devices and resolves hardware keyboard shortcuts`() {
        val input = QazInputAndPostureObserver.inspectInputDevices(appContext())
        assertTrue(input.keyboardNavigationHint.isNotBlank())

        assertEquals(
            QazHardwareShortcutAction.ToggleCommandPalette,
            QazInputAndPostureObserver.resolveShortcut(Key.K, isCtrlPressed = true, isShiftPressed = false),
        )
        assertEquals(
            QazHardwareShortcutAction.ToggleThemeMode,
            QazInputAndPostureObserver.resolveShortcut(Key.T, isCtrlPressed = true, isShiftPressed = true),
        )
        assertEquals(
            QazHardwareShortcutAction.OpenQazLink,
            QazInputAndPostureObserver.resolveShortcut(Key.L, isCtrlPressed = true, isShiftPressed = true),
        )
        assertEquals(
            QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.TERMINAL),
            QazInputAndPostureObserver.resolveShortcut(Key.Two, isCtrlPressed = true, isShiftPressed = false),
        )
        assertEquals(
            QazHardwareShortcutAction.DismissOverlay,
            QazInputAndPostureObserver.resolveShortcut(Key.Escape, isCtrlPressed = false, isShiftPressed = false),
        )
        assertEquals(
            QazHardwareShortcutAction.None,
            QazInputAndPostureObserver.resolveShortcut(Key.K, isCtrlPressed = false, isShiftPressed = false),
        )
    }

    @Test
    fun `LN-03 LN-04 PY-05 verified package transaction installs, upgrades, rolls back, rejects tamper or bad ABI, and exports CycloneDX SBOM`() {
        val repo = File(appContext().cacheDir, "qaz_wave7_repo_${System.nanoTime()}").apply { mkdirs() }
        try {
            val v1 = QazVerifiedPackageTransactionEngine.createSignedDescriptor(
                packageId = "qaz-dsp-utils",
                version = "1.0.0",
                licenseSpdx = "MIT",
                sourceProvenance = "QAZ Official Adapter",
                payloadContent = "VERSION = '1.0.0'\n",
            )
            val installRes = QazVerifiedPackageTransactionEngine.installOrUpgrade(repo, v1, deviceAbi = "arm64-v8a")
            assertEquals(QazPackageTransactionOutcome.INSTALLED_VERIFIED, installRes.outcome)
            assertEquals("1.0.0", installRes.activeVersion)

            val v2 = QazVerifiedPackageTransactionEngine.createSignedDescriptor(
                packageId = "qaz-dsp-utils",
                version = "2.0.0",
                licenseSpdx = "MIT",
                sourceProvenance = "QAZ Official Adapter",
                payloadContent = "VERSION = '2.0.0'\n",
            )
            val upgradeRes = QazVerifiedPackageTransactionEngine.installOrUpgrade(repo, v2, deviceAbi = "arm64-v8a")
            assertEquals(QazPackageTransactionOutcome.UPGRADED_VERIFIED, upgradeRes.outcome)
            assertEquals("VERSION = '2.0.0'\n", File(repo, "installed/qaz-dsp-utils/payload.py").readText())

            // Deterministic rollback to offline cached v1.0.0
            val rollbackRes = QazVerifiedPackageTransactionEngine.rollbackToCachedVersion(repo, "qaz-dsp-utils", "1.0.0")
            assertEquals(QazPackageTransactionOutcome.ROLLED_BACK_VERIFIED, rollbackRes.outcome)
            assertEquals("VERSION = '1.0.0'\n", File(repo, "installed/qaz-dsp-utils/payload.py").readText())

            // Tampered signature rejected fail-closed
            val badSig = v2.copy(manifestSignatureHex = "deadbeef")
            assertEquals(
                QazPackageTransactionOutcome.REJECTED_TAMPERED_MANIFEST,
                QazVerifiedPackageTransactionEngine.installOrUpgrade(repo, badSig).outcome,
            )

            // Tampered payload rejected fail-closed
            val badPayload = v2.copy(payloadContent = "VERSION = 'HACKED'\n")
            assertEquals(
                QazPackageTransactionOutcome.REJECTED_CHECKSUM_MISMATCH,
                QazVerifiedPackageTransactionEngine.installOrUpgrade(repo, badPayload).outcome,
            )

            // Unsupported ABI rejected fail-closed
            val x86Only = QazVerifiedPackageTransactionEngine.createSignedDescriptor(
                packageId = "qaz-x86-tool",
                version = "1.0.0",
                licenseSpdx = "Apache-2.0",
                sourceProvenance = "QAZ Test",
                payloadContent = "pass\n",
                supportedAbis = setOf("x86_64"),
            )
            assertEquals(
                QazPackageTransactionOutcome.REJECTED_UNSUPPORTED_ABI,
                QazVerifiedPackageTransactionEngine.installOrUpgrade(repo, x86Only, deviceAbi = "arm64-v8a").outcome,
            )

            // CycloneDX 1.5 SBOM export
            val sbomFile = QazVerifiedPackageTransactionEngine.exportCycloneDxSbom(repo)
            assertTrue(sbomFile.isFile)
            val sbomJson = JSONObject(sbomFile.readText())
            assertEquals("CycloneDX", sbomJson.getString("bomFormat"))
            assertEquals("1.5", sbomJson.getString("specVersion"))
            assertEquals(1, sbomJson.getJSONArray("components").length())
            assertEquals("qaz-dsp-utils", sbomJson.getJSONArray("components").getJSONObject(0).getString("name"))
        } finally {
            repo.deleteRecursively()
        }
    }

    @Test
    fun `MD-03 MD-04 OPS-02 reference tone FFT accuracy, synth DSP signal mutation, and latency soak pass`() {
        val scratch = File(appContext().cacheDir, "qaz_wave7_soak_${System.nanoTime()}").apply { mkdirs() }
        try {
            val report = QazMediaDspAndSoakCertifier.runFullCertification(scratchRoot = scratch)
            assertTrue("Expected 440Hz reference tone accuracy (got ${report.spectral.detected440Hz}Hz)", report.spectral.tone440Accurate)
            assertTrue("Expected 4000Hz reference tone accuracy (got ${report.spectral.detected4000Hz}Hz)", report.spectral.tone4000Accurate)
            assertTrue("Expected full-scale sine RMS accuracy (got ${report.spectral.rmsDbFs440Hz}dBFS)", report.spectral.rmsAccurate)
            assertTrue(
                "Expected all synth DSP controls to mutate waveform (bass=${report.dspMutation.bassBoostDelta}, crush=${report.dspMutation.bitcrushDelta}, reverb=${report.dspMutation.reverbDelta}, ambient=${report.dspMutation.ambientBedDelta})",
                report.dspMutation.allEffectsAlterSignal,
            )
            assertTrue("Expected latency soak within budget (p95=${report.soak.p95Micros}us)", report.soak.passed)
            assertTrue(report.soak.p50Micros <= report.soak.p95Micros)
            assertTrue(report.soak.p95Micros <= report.soak.maxMicros)
            assertTrue(report.allPassed)
        } finally {
            scratch.deleteRecursively()
        }
    }
}
