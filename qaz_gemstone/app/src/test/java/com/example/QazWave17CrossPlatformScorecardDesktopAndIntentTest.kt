package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.engines.QazAdaptiveAspectProfile
import com.example.qaz.engines.QazAdaptiveLayoutFormFactorEngine
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import com.example.qaz.engines.QazInboundIntentAction
import com.example.qaz.engines.QazInboundIntentRouter
import com.example.qaz.engines.QazQeWindowSizeClass
import com.example.qaz.ui.formatInboundIntentAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave17CrossPlatformScorecardDesktopAndIntentTest {

    @Test
    fun androidDiagnosticsScorecardMatchesSharedKmpRegistryScorecardExactly() {
        val shared = QazCapabilityTruthRegistry.computeWeightedReadinessScorecard()
        val androidCard = QazDiagnosticsBundleExporter.computeWeightedReadinessScorecard()

        assertFalse(QazCapabilityTruthRegistry.hasUnverifiedL4Claims())
        assertEquals(shared.weightedPercent, androidCard.weightedPercent)
        assertEquals(shared.dimensions.size, androidCard.dimensions.size)
        shared.dimensions.zip(androidCard.dimensions).forEach { (s, a) ->
            assertEquals(s.name, a.name)
            assertEquals(s.weight, a.weight)
            assertEquals(s.scoreOutOf5, a.scoreOutOf5)
        }
        assertTrue(QazCapabilityTruthRegistry.formatWeightedReadinessSummary(shared).contains("${shared.weightedPercent}%"))
    }

    @Test
    fun adaptiveLayoutEngineResolvesPhoneFoldableDexAndShortSplitDeterministically() {
        val phone = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(widthDp = 360, heightDp = 780)
        assertEquals(QazQeWindowSizeClass.COMPACT, phone.sizeClass)
        assertEquals(48, phone.minTouchTargetDp)
        assertFalse(phone.shortHeightConstrained)

        val foldable = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(
            widthDp = 720,
            heightDp = 820,
            foldableHingePresent = true,
        )
        assertEquals(QazQeWindowSizeClass.MEDIUM, foldable.sizeClass)
        assertEquals(QazAdaptiveAspectProfile.TABLET_FOLDABLE, foldable.aspectProfile)
        assertTrue(foldable.hingeAvoidanceGutterDp > 0)

        val dex = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(
            widthDp = 1180,
            heightDp = 760,
            dexPointerActive = true,
        )
        assertEquals(QazQeWindowSizeClass.EXPANDED, dex.sizeClass)
        assertEquals(QazAdaptiveAspectProfile.DESKTOP_DEX, dex.aspectProfile)

        val split = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(widthDp = 560, heightDp = 420)
        assertTrue(split.shortHeightConstrained)
        assertEquals(QazAdaptiveAspectProfile.SHORT_HEIGHT, split.aspectProfile)
    }

    @Test
    fun inboundIntentRouterAllowsSafePythonAndAudioAndBlocksHostileSchemesFailClosed() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val pyIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "wave17_snippet")
            putExtra(Intent.EXTRA_TEXT, "def f(x):\n    return x * 2\nprint(f(21))\n")
        }
        val pyAction = QazInboundIntentRouter.parseIntent(context, pyIntent)
        assertTrue(pyAction is QazInboundIntentAction.ImportSharedCodeOrText)
        val pyImport = pyAction as QazInboundIntentAction.ImportSharedCodeOrText
        assertTrue(pyImport.openInPythonLab)
        assertTrue(pyImport.fileName.endsWith(".py"))
        assertTrue(formatInboundIntentAction(pyAction).startsWith("ALLOWED"))

        val audioIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("content://com.example.qaz.test/tracks/demo.ogg"), "audio/ogg")
        }
        val audioAction = QazInboundIntentRouter.parseIntent(context, audioIntent)
        assertTrue(audioAction is QazInboundIntentAction.OpenAudioUri)

        val hostileIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("javascript:alert(1)")
        }
        val hostileAction = QazInboundIntentRouter.parseIntent(context, hostileIntent)
        assertTrue(hostileAction is QazInboundIntentAction.Ignored)
        assertTrue(formatInboundIntentAction(hostileAction).startsWith("BLOCKED"))
    }
}
