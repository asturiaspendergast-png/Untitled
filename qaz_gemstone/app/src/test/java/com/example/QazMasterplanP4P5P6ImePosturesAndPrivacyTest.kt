package com.example

import android.content.ClipDescription
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.engines.QazMasterRoadmapCatalog
import com.example.qaz.engines.X11ServerState
import com.example.qaz.keyboard.QazProInputPrivacyPolicy
import com.example.qaz.keyboard.QazProKeyboardSettingsStore
import com.example.qaz.keyboard.QazProLayer
import com.example.qaz.keyboard.QazProLayoutPosture
import com.example.qaz.keyboard.QazProLayoutValidator
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazProKeyboardStudioScreen
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazMasterplanP4P5P6ImePosturesAndPrivacyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("qaz_pro_ime_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        QazProKeyboardSettingsStore.resetForTest()
    }

    @Test
    fun layoutValidator_passesFullCoverageAndFlagsDuplicateCollisions() {
        val report = QazProLayoutValidator.validateAll()
        assertTrue(report.passed)
        assertEquals(26, report.letterCount)
        assertEquals(10, report.digitCount)
        assertEquals(5, report.modifierCount)
        assertEquals(4, report.arrowCount)
        assertEquals(12, report.functionKeyCount)
        assertEquals(8, report.navigationKeyCount)
        assertTrue(report.missingSymbols.isEmpty())
        assertTrue(report.duplicateConflicts.isEmpty())

        val collidingLayers = mapOf(
            QazProLayer.QWERTY to listOf(
                listOf("q", "w", "q", "1", "ESC", "MOD_CTRL", "LEFT"),
            ),
        )
        val broken = QazProLayoutValidator.validateAll(collidingLayers)
        assertFalse(broken.passed)
        assertTrue(broken.duplicateConflicts.contains("QWERTY:q"))
        assertTrue(broken.missingSymbols.contains("fn:F12"))
    }

    @Test
    fun settingsStore_persistsLayoutPostureAcrossRehydrateAndResetsToStandard() {
        assertEquals(QazProLayoutPosture.STANDARD_QWERTY, QazProKeyboardSettingsStore.state.value.layoutPosture)

        QazProKeyboardSettingsStore.setLayoutPosture(context, QazProLayoutPosture.ONE_HANDED_RIGHT)
        assertEquals(QazProLayoutPosture.ONE_HANDED_RIGHT, QazProKeyboardSettingsStore.state.value.layoutPosture)

        QazProKeyboardSettingsStore.resetForTest()
        assertEquals(QazProLayoutPosture.STANDARD_QWERTY, QazProKeyboardSettingsStore.state.value.layoutPosture)

        val hydrated = QazProKeyboardSettingsStore.readSnapshot(context)
        assertEquals(QazProLayoutPosture.ONE_HANDED_RIGHT, hydrated.layoutPosture)

        QazProKeyboardSettingsStore.resetDefaults(context)
        assertEquals(QazProLayoutPosture.STANDARD_QWERTY, QazProKeyboardSettingsStore.state.value.layoutPosture)
    }

    @Test
    fun inputPrivacyPolicy_detectsPasswordNoLearningWritingToolsAndSensitiveClipboard() {
        val pwdEditor = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        val numPwdEditor = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        val numberEditor = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val textEditor = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = 0
        }

        val sensitiveClip = ClipDescription("secret_clip", arrayOf("text/plain")).apply {
            extras = PersistableBundle().apply {
                val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ClipDescription.EXTRA_IS_SENSITIVE
                } else {
                    "android.content.extra.IS_SENSITIVE"
                }
                putBoolean(key, true)
            }
        }

        assertTrue(QazProInputPrivacyPolicy.isPasswordField(pwdEditor))
        assertTrue(QazProInputPrivacyPolicy.isPasswordField(numPwdEditor))
        assertFalse(QazProInputPrivacyPolicy.isPasswordField(textEditor))

        assertTrue(QazProInputPrivacyPolicy.requestsNoPersonalizedLearning(pwdEditor))
        assertFalse(QazProInputPrivacyPolicy.requestsNoPersonalizedLearning(textEditor))

        assertFalse(QazProInputPrivacyPolicy.isWritingToolsAllowed(pwdEditor))
        assertFalse(QazProInputPrivacyPolicy.isWritingToolsAllowed(numberEditor))
        assertTrue(QazProInputPrivacyPolicy.isWritingToolsAllowed(textEditor))
        val privateTermEditor = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        assertFalse(QazProInputPrivacyPolicy.isWritingToolsAllowed(privateTermEditor))
        assertTrue(QazProInputPrivacyPolicy.isClipboardEntrySensitive(sensitiveClip))

        val pwdInspection = QazProInputPrivacyPolicy.inspectEditorPrivacy(pwdEditor, sensitiveClip)
        assertTrue(pwdInspection.isPasswordField)
        assertTrue(pwdInspection.sensitiveClipboardMasked)
        assertFalse(pwdInspection.writingToolsAllowed)
        assertEquals("PRIVATE FIELD · NO PREVIEW", pwdInspection.badgeLabel)

        val clipInspection = QazProInputPrivacyPolicy.inspectEditorPrivacy(textEditor, sensitiveClip)
        assertFalse(clipInspection.isPasswordField)
        assertTrue(clipInspection.sensitiveClipboardMasked)
        assertEquals("SENSITIVE CLIP MASKED", clipInspection.badgeLabel)
    }

    @Test
    fun keyboardStudio_postureChipsAndSelfCheckVerifyP4ToP8() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazProKeyboardStudioScreen(onBackToDesktop = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("qaz_pro_posture_row")
            .performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_posture_split_tablet")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(QazProLayoutPosture.SPLIT_TABLET, QazProKeyboardSettingsStore.state.value.layoutPosture)

        composeRule.onNodeWithTag("qaz_pro_run_self_check_btn")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("qaz_pro_self_check_result")
            .performScrollTo()
            .assertTextContains("SELF-CHECK STATUS : PASS", substring = true)
            .assertTextContains("26 / 26", substring = true)
            .assertTextContains("12 / 12", substring = true)
    }

    @Test
    fun cliImeCheckAndMasterRoadmap_reportCompleteP3P4P5P6Status() {
        assertNotNull(QazCommandRegistry.find("qaz-ime-check"))
        assertNotNull(QazCommandRegistry.find("ime-check"))

        val outcome = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-ime-check one-handed-left",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ Rootless SH",
            x11State = X11ServerState(),
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(outcome.handled)
        assertTrue(outcome.output.contains("One-Handed Left"))
        assertTrue(outcome.output.contains("Layout Coverage   : PASS"))
        assertTrue(outcome.output.contains("Password Isolation: PASS"))
        assertTrue(outcome.output.contains("Clipboard Mask    : PASS"))
        assertTrue(outcome.output.contains("WritingTools Gate : PASS"))
        assertEquals(QazProLayoutPosture.ONE_HANDED_LEFT, QazProKeyboardSettingsStore.state.value.layoutPosture)

        val rv203 = QazMasterRoadmapCatalog.PHASES.first { it.code.startsWith("RV2.03") }
        val umPhase = QazMasterRoadmapCatalog.PHASES.first { it.code.startsWith("UM-2026-12-16") }
        assertEquals("COMPLETE", rv203.status)
        assertEquals(100, rv203.progressPercent)
        assertEquals("COMPLETE", umPhase.status)
        assertEquals(100, umPhase.progressPercent)
    }
}
