package com.example

import android.content.Intent
import android.content.pm.PackageManager
import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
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
import com.example.qaz.core.QazManifestSecurityAuditor
import com.example.qaz.engines.QazAnimeEyeCell
import com.example.qaz.engines.QazAnimePersonaTarget
import com.example.qaz.engines.QazAvatarEyesCatalog
import com.example.qaz.engines.QazAvatarVisualStore
import com.example.qaz.engines.QazMasterRoadmapCatalog
import com.example.qaz.engines.QazStitchReaperPaletteBoard
import com.example.qaz.keyboard.QazProGboardDiscovery
import com.example.qaz.keyboard.QazProImeDescriptor
import com.example.qaz.keyboard.QazProInputPrivacyPolicy
import com.example.qaz.keyboard.QazProKeyAction
import com.example.qaz.keyboard.QazProKeybridgeResolver
import com.example.qaz.keyboard.QazProModifierKey
import com.example.qaz.keyboard.QazProModifierMode
import com.example.qaz.keyboard.QazProModifierState
import com.example.qaz.keyboard.QazProSwitchController
import com.example.qaz.keyboard.QazProSwitchOutcome
import com.example.qaz.ui.QazAvatarEyesAndPaletteStudioCard
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazAvatarEyesPaletteAndProImeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun setUp() {
        QazAvatarVisualStore.resetForTest()
        context.getSharedPreferences("qaz_avatar_eyes_and_palette_prefs", android.content.Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun avatarVisualStore_persistsIndependentQazAndVeraEyes_andValidatesGridBounds() {
        assertEquals(168, QazAnimeEyeCell.TOTAL_EYES)
        assertEquals(9, QazAvatarEyesCatalog.ANIMATION_FRAMES.size)

        // Verify all 168 cells round-trip cleanly via index <-> (row, col)
        for (i in 0 until QazAnimeEyeCell.TOTAL_EYES) {
            val cell = QazAnimeEyeCell.fromIndex(i)
            assertEquals(i, cell.index)
            assertTrue(cell.safeRow in 0 until QazAnimeEyeCell.ROWS)
            assertTrue(cell.safeCol in 0 until QazAnimeEyeCell.COLS)
        }

        // Verify all 9 StitchReaper animation frame normalized crop rectangles stay strictly in [0, 1]
        QazAvatarEyesCatalog.ANIMATION_FRAMES.forEach { frame ->
            val bounds = frame.normalizedCropBounds()
            assertEquals(4, bounds.size)
            assertTrue("left < right for frame ${frame.frameNumber}", bounds[0] in 0f..1f && bounds[2] in 0f..1f && bounds[0] < bounds[2])
            assertTrue("top < bottom for frame ${frame.frameNumber}", bounds[1] in 0f..1f && bounds[3] in 0f..1f && bounds[1] < bounds[3])
        }

        // Select distinct eyes for QAZ and Vera Bishop + switch StitchReaper palette board
        QazAvatarVisualStore.selectEye(context, QazAnimePersonaTarget.QAZ, QazAnimeEyeCell(row = 4, col = 5))
        QazAvatarVisualStore.selectEye(context, QazAnimePersonaTarget.VERA_BISHOP, QazAnimeEyeCell(row = 0, col = 13))
        QazAvatarVisualStore.selectPaletteBoard(context, QazStitchReaperPaletteBoard.UEFI_VIOLET_REAPER)
        QazAvatarVisualStore.setBlinkEnabled(context, false)
        QazAvatarVisualStore.setPaletteSpeed(context, 2.0f)

        // Simulate cold restart & re-hydrate from SharedPreferences
        QazAvatarVisualStore.resetForTest()
        QazAvatarVisualStore.hydrateIfNeeded(context)
        val restored = QazAvatarVisualStore.state.value
        assertEquals(QazAnimeEyeCell(4, 5), restored.qazEye)
        assertEquals(QazAnimeEyeCell(0, 13), restored.veraEye)
        assertEquals(QazStitchReaperPaletteBoard.UEFI_VIOLET_REAPER, restored.activePaletteBoard)
        assertFalse(restored.blinkAnimationEnabled)
        assertEquals(2.0f, restored.paletteSpeedMultiplier, 0.01f)
    }

    @Test
    fun avatarStudioComposeUi_switchesPersonasEyesAndStitchReaperPaletteBoards() {
        // Pause infinite animations for deterministic synchronous Compose test clock
        QazAvatarVisualStore.setBlinkEnabled(context, false)
        QazAvatarVisualStore.setPalettePlaying(context, false)

        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazAvatarEyesAndPaletteStudioCard(initialPersona = QazAnimePersonaTarget.QAZ)
                }
            }
        }

        composeRule.onNodeWithTag("qaz_avatar_eyes_palette_studio").assertIsDisplayed()

        // Pick curated preset for QAZ (Amethyst Heart -> row 0, col 13)
        composeRule.onNodeWithTag("eye_preset_amethyst_heart").performScrollTo().performClick()
        assertEquals(QazAnimeEyeCell(0, 13), QazAvatarVisualStore.state.value.qazEye)

        // Switch persona target to Vera Bishop and pick a custom cell on Row 1 (0, 5)
        composeRule.onNodeWithTag("avatar_persona_select_vera_bishop").performScrollTo().performClick()
        composeRule.onNodeWithTag("eye_cell_0_5").performScrollTo().performClick()
        assertEquals(QazAnimeEyeCell(0, 5), QazAvatarVisualStore.state.value.veraEye)
        // QAZ's custom eye remains completely untouched
        assertEquals(QazAnimeEyeCell(0, 13), QazAvatarVisualStore.state.value.qazEye)

        // Scroll outer vertical container to the StitchReaper palette board player first
        composeRule.onNodeWithTag("stitchreaper_palette_board_player").performScrollTo()

        // Switch StitchReaper OS palette board to UEFI Violet Reaper, then back to 9-Frame Loop
        composeRule.onNodeWithTag("palette_board_btn_uefi_violet_reaper").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(QazStitchReaperPaletteBoard.UEFI_VIOLET_REAPER, QazAvatarVisualStore.state.value.activePaletteBoard)

        composeRule.onNodeWithTag("palette_board_btn_anim_9frame_terminal").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(QazStitchReaperPaletteBoard.ANIMATED_9FRAME_TERMINAL, QazAvatarVisualStore.state.value.activePaletteBoard)

        // Scrub to Frame 5 on the 9-frame StitchReaper player & verify play/pause button exists
        composeRule.onNodeWithTag("palette_anim_play_pause_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("palette_anim_frame_5").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun qazProModifierState_cyclesOneShotLockedOff_andPreservesLocks() {
        var mods = QazProModifierState()
        assertEquals("READY", mods.statusBadge())

        mods = mods.cycleTap(QazProModifierKey.CTRL)
        assertEquals(QazProModifierMode.ONE_SHOT, mods.ctrl)
        assertEquals("CTRL", mods.statusBadge())

        mods = mods.cycleTap(QazProModifierKey.CTRL)
        assertEquals(QazProModifierMode.LOCKED, mods.ctrl)
        assertEquals("CTRL[LOCK]", mods.statusBadge())

        // Add one-shot ALT alongside locked CTRL
        mods = mods.cycleTap(QazProModifierKey.ALT)
        assertEquals(QazProModifierMode.ONE_SHOT, mods.alt)
        assertEquals("CTRL[LOCK]+ALT", mods.statusBadge())

        // Consuming one-shot clears ALT but preserves locked CTRL
        val afterStroke = mods.consumeOneShot()
        assertEquals(QazProModifierMode.LOCKED, afterStroke.ctrl)
        assertEquals(QazProModifierMode.OFF, afterStroke.alt)

        // Third tap clears locked CTRL
        val cleared = afterStroke.cycleTap(QazProModifierKey.CTRL)
        assertEquals(QazProModifierMode.OFF, cleared.ctrl)
    }

    @Test
    fun qazProKeybridgeResolver_encodesAllRequiredControlArrowsAndFunctionChords() {
        val ctrlOneShot = QazProModifierState(ctrl = QazProModifierMode.ONE_SHOT)

        // Ctrl+A..Ctrl+Z -> 0x01..0x1A
        val (ctrlA, modsAfterA) = QazProKeybridgeResolver.resolveKey("a", ctrlOneShot)
        assertTrue(ctrlA is QazProKeyAction.HardwareKey)
        assertArrayEquals(byteArrayOf(0x01), (ctrlA as QazProKeyAction.HardwareKey).terminalBytes)
        assertEquals(QazProModifierMode.OFF, modsAfterA.ctrl)

        val (ctrlC, _) = QazProKeybridgeResolver.resolveKey("c", ctrlOneShot)
        assertArrayEquals(byteArrayOf(0x03), (ctrlC as QazProKeyAction.HardwareKey).terminalBytes)

        val (ctrlZ, _) = QazProKeybridgeResolver.resolveKey("z", ctrlOneShot)
        assertArrayEquals(byteArrayOf(0x1A), (ctrlZ as QazProKeyAction.HardwareKey).terminalBytes)

        // Ctrl+[ \ ] ^ _ -> 0x1B..0x1F
        assertEquals(0x1B.toByte(), QazProKeybridgeResolver.ctrlByteFor('['))
        assertEquals(0x1C.toByte(), QazProKeybridgeResolver.ctrlByteFor('\\'))
        assertEquals(0x1D.toByte(), QazProKeybridgeResolver.ctrlByteFor(']'))
        assertEquals(0x1E.toByte(), QazProKeybridgeResolver.ctrlByteFor('^'))
        assertEquals(0x1F.toByte(), QazProKeybridgeResolver.ctrlByteFor('_'))

        // Alt+x -> ESC x
        val (altX, _) = QazProKeybridgeResolver.resolveKey("x", QazProModifierState(alt = QazProModifierMode.ONE_SHOT))
        assertArrayEquals(byteArrayOf(0x1B, 'x'.code.toByte()), (altX as QazProKeyAction.HardwareKey).terminalBytes)

        // Arrows, Home/End, F1/F12
        val (up, _) = QazProKeybridgeResolver.resolveKey("UP", QazProModifierState())
        assertEquals(KeyEvent.KEYCODE_DPAD_UP, (up as QazProKeyAction.HardwareKey).keyCode)
        assertArrayEquals("\u001B[A".toByteArray(), up.terminalBytes)

        val (home, _) = QazProKeybridgeResolver.resolveKey("HOME", QazProModifierState())
        assertArrayEquals("\u001B[H".toByteArray(), (home as QazProKeyAction.HardwareKey).terminalBytes)

        val (f1, _) = QazProKeybridgeResolver.resolveKey("F1", QazProModifierState())
        assertArrayEquals("\u001BOP".toByteArray(), (f1 as QazProKeyAction.HardwareKey).terminalBytes)

        val (f12, _) = QazProKeybridgeResolver.resolveKey("F12", QazProModifierState())
        assertArrayEquals("\u001B[24~".toByteArray(), (f12 as QazProKeyAction.HardwareKey).terminalBytes)

        // Plain & shifted printable text
        val (plainQ, _) = QazProKeybridgeResolver.resolveKey("q", QazProModifierState())
        assertEquals(QazProKeyAction.CommitText("q"), plainQ)

        val (upperQ, _) = QazProKeybridgeResolver.resolveKey("q", QazProModifierState(shift = QazProModifierMode.ONE_SHOT))
        assertEquals(QazProKeyAction.CommitText("Q"), upperQ)
    }

    @Test
    fun qazProSwitchController_handlesGboardDiscoveryFallbacksAndAndroid16Visibility() {
        val gboardIme = QazProImeDescriptor(
            id = "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME",
            packageName = QazProGboardDiscovery.GBOARD_PACKAGE,
            label = "Gboard",
        )
        val qazIme = QazProImeDescriptor(
            id = "${context.packageName}/com.example.qaz.keyboard.QazProImeService",
            packageName = context.packageName,
            label = "QAZ Pro Hacker Keyboard",
        )

        assertEquals(gboardIme, QazProGboardDiscovery.findGboard(listOf(qazIme, gboardIme)))
        assertNull(QazProGboardDiscovery.findGboard(listOf(qazIme)))

        var lastSwitchedId: String? = null
        var pickerShownCount = 0
        var settingsOpenedCount = 0

        val controllerWithGboard = QazProSwitchController(
            switchToImeId = { id -> lastSwitchedId = id; true },
            shouldOfferNextIme = { true },
            switchToNextIme = { true },
            showSystemPicker = { pickerShownCount++; true },
            openImeSettings = { settingsOpenedCount++; true },
        )

        // One-tap switch to Gboard when enabled
        assertEquals(
            QazProSwitchOutcome.SWITCHED_TO_GBOARD,
            controllerWithGboard.switchToGboardOrFallback(listOf(qazIme, gboardIme)),
        )
        assertEquals(gboardIme.id, lastSwitchedId)

        // Missing Gboard -> falls back to system picker
        assertEquals(
            QazProSwitchOutcome.OPENED_SYSTEM_PICKER,
            controllerWithGboard.switchToGboardOrFallback(listOf(qazIme)),
        )
        assertEquals(1, pickerShownCount)

        // Globe key cycles to next IME
        assertEquals(QazProSwitchOutcome.CYCLED_NEXT_IME, controllerWithGboard.handleGlobeKey())

        // Android 16 custom switcher button visibility callback
        controllerWithGboard.onCustomImeSwitcherButtonRequestedVisible(false)
        assertFalse(controllerWithGboard.customSwitcherButtonVisible)
        controllerWithGboard.onCustomImeSwitcherButtonRequestedVisible(true)
        assertTrue(controllerWithGboard.customSwitcherButtonVisible)

        // When picker fails, falls back to IME Settings
        val settingsFallbackController = QazProSwitchController(
            switchToImeId = { false },
            shouldOfferNextIme = { false },
            switchToNextIme = { false },
            showSystemPicker = { false },
            openImeSettings = { settingsOpenedCount++; true },
        )
        assertEquals(
            QazProSwitchOutcome.OPENED_IME_SETTINGS,
            settingsFallbackController.switchToGboardOrFallback(emptyList()),
        )
        assertEquals(1, settingsOpenedCount)
    }

    @Test
    fun qazProPrivacyManifestXmlAndSecurityAudit_passStrictCompliance() {
        // Password field detection
        val pwdInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        val normalInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL
            imeOptions = 0
        }
        assertTrue(QazProInputPrivacyPolicy.isPasswordField(pwdInfo))
        assertTrue(QazProInputPrivacyPolicy.requestsNoPersonalizedLearning(pwdInfo))
        assertFalse(QazProInputPrivacyPolicy.isPasswordField(normalInfo))
        assertFalse(QazProInputPrivacyPolicy.requestsNoPersonalizedLearning(normalInfo))

        // Verify QazProImeService is declared in AndroidManifest.xml with BIND_INPUT_METHOD
        val imeIntent = Intent("android.view.InputMethod")
        val services = context.packageManager.queryIntentServices(imeIntent, PackageManager.GET_META_DATA)
        val qazService = services.firstOrNull { it.serviceInfo.name == "com.example.qaz.keyboard.QazProImeService" }
        assertNotNull("QazProImeService must be registered in AndroidManifest.xml", qazService)
        assertEquals("android.permission.BIND_INPUT_METHOD", qazService!!.serviceInfo.permission)

        // Verify res/xml/qaz_pro_method.xml sets supportsSwitchingToNextInputMethod="true" and has >= 2 subtypes
        val parser = context.resources.getXml(R.xml.qaz_pro_method)
        var supportsSwitch = false
        var subtypeCount = 0
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                if (parser.name == "input-method") {
                    for (i in 0 until parser.attributeCount) {
                        if (parser.getAttributeName(i) == "supportsSwitchingToNextInputMethod" &&
                            parser.getAttributeBooleanValue(i, false)
                        ) {
                            supportsSwitch = true
                        }
                    }
                } else if (parser.name == "subtype") {
                    subtypeCount++
                }
            }
            event = parser.next()
        }
        parser.close()
        assertTrue("qaz_pro_method.xml must enable supportsSwitchingToNextInputMethod", supportsSwitch)
        assertTrue("qaz_pro_method.xml must declare hacker & terminal subtypes", subtypeCount >= 2)

        // Verify AndroidManifest still satisfies strict zero-prohibited-permissions Play audit
        val audit = QazManifestSecurityAuditor.auditInstalledPackage(context)
        assertTrue("Manifest security audit must pass with QazProImeService registered: ${audit.summary}", audit.passed)

        // Verify Update Masterplan 2026-12-16 entry is visible in QazMasterRoadmapCatalog
        assertTrue(QazMasterRoadmapCatalog.PHASES.any { it.code.contains("UM-2026-12-16") })
    }
}
