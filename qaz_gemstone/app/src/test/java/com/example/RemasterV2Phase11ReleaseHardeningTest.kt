package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazReleaseHardeningEngine
import com.example.qaz.contracts.QazReleaseVerificationTier
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase11ReleaseHardeningEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.platform.android.QazAndroidHostPlatformBundle
import com.example.qaz.ui.QazRemasterV2Phase11StudioCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Remaster v2.0 Phase 11 (`RV2.11`, P0-Rel) Robolectric Verification Suite:
 * Final Release Hardening, Deterministic CycloneDX SBOM & SHA-256 Provenance,
 * Live Android Manifest Privacy/Play Permissions Audit, Lifecycle Upgrade/Rollback,
 * Accessibility Sign-Off & Honest Hardware Sign-Off Gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemasterV2Phase11ReleaseHardeningTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun phase11EngineVerifiesLiveManifestPrivacySbomLifecycleAndHonestSignOffGate() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val report = QazRemasterV2Phase11ReleaseHardeningEngine.runPhase11Audit(context)

        assertTrue("Phase 11 release hardening audit must pass: ${report.status}", report.allPassed)
        assertTrue(report.liveManifestInspected)
        assertEquals(6, report.hardeningAudit.targetLanesCount)
        assertEquals(0, report.hardeningAudit.falselyPromotedReleaseLanesCount)
        assertTrue(report.hardeningAudit.honestSignOffGateEnforced)
        assertEquals(64, report.sbomSha256Hex.length)
        assertTrue(report.hardeningAudit.privacyAudit.passed)
        assertTrue(report.hardeningAudit.privacyAudit.prohibitedCreatorPermissionsFound.isEmpty())
        assertTrue(report.hardeningAudit.privacyAudit.sensitiveStoragePermissionsFound.isEmpty())
        assertTrue(report.hardeningAudit.privacyAudit.allowBackupDisabled)
        assertTrue(report.hardeningAudit.lifecycleAudit.passed)
        assertTrue(report.hardeningAudit.accessibilitySignOffPassed)

        // Confirm zero targets falsely claim RELEASE_VERIFIED without real physical install
        assertTrue(
            QazReleaseHardeningEngine.DEFAULT_TARGET_MATRIX.none {
                it.currentTier == QazReleaseVerificationTier.RELEASE_VERIFIED
            }
        )
    }

    @Test
    fun phase11CliPythonBridgeAndroidBundleAndFullRoadmapReflectAll12PhasesComplete() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = "qaz-rv2-phase11",
            parts = listOf("qaz-rv2-phase11", "full"),
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS (RV2.11 RELEASE HARDENING PREFLIGHT"))
        assertTrue(cli.output.contains("CYCLONEDX 1.5 SBOM"))
        assertTrue(cli.output.contains("HONEST COMPATIBILITY MATRIX"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase11_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals("RV2.11", pyMap!!["phase"])
        assertEquals(6L, pyMap["target_lanes"])
        assertEquals(0L, pyMap["falsely_promoted_lanes"])
        assertEquals(true, pyMap["honest_signoff_gate_ok"])
        assertEquals(true, pyMap["privacy_ok"])
        assertEquals(true, pyMap["lifecycle_ok"])
        assertEquals(true, pyMap["a11y_ok"])
        assertEquals(true, pyMap["all_passed"])

        // Every Remaster v2.0 phase (RV2.00 through RV2.11) is now marked completed
        assertEquals(12, QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.size)
        assertTrue(
            "All 12 Remaster v2.0 phases (RV2.00–RV2.11) must be completed",
            QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.all { it.completed }
        )

        val bundle = QazAndroidHostPlatformBundle(context)
        val cards = bundle.subsystemAdapter.inspectSubsystems()
        assertTrue(cards.any { it.subsystemId == "release_hardening_preflight" })
        assertTrue(cards.any { it.subsystemId == "release_hardening_signoff" })
    }

    @Test
    fun phase11StudioCardDisplaysHonestLaneTiersAndRunsSbomPrivacyAndCompatAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazRemasterV2Phase11StudioCard()
                }
            }
        }
        composeRule.onNodeWithTag("rv2_phase11_release_card").assertIsDisplayed()

        // Switch target lane to Windows 11 ARM64 and confirm honest NOT BUILT status
        composeRule.onNodeWithTag("rv2_phase11_lane_windows11-arm64").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase11_lane_summary")
            .assertTextContains("NOT BUILT", substring = true)
            .assertTextContains("Windows 11 ARM64", substring = true)

        // Run interactive Phase 11 audits
        composeRule.onNodeWithTag("rv2_phase11_audit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase11_output_console").assertTextContains("PASS (RV2.11", substring = true)

        composeRule.onNodeWithTag("rv2_phase11_sbom_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase11_output_console").assertTextContains("CYCLONEDX 1.5 SBOM", substring = true)

        composeRule.onNodeWithTag("rv2_phase11_privacy_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase11_output_console").assertTextContains("prohibitedCreator=0", substring = true)

        composeRule.onNodeWithTag("rv2_phase11_compat_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase11_output_console").assertTextContains("KI-004", substring = true)
    }
}
