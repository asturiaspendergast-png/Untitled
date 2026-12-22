package com.example

import android.content.Context
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazStoreCatalogEngine
import com.example.qaz.engines.QazVersionRegistry
import com.example.qaz.keyboard.QazProKeyboardSettingsStore
import com.example.qaz.keyboard.QazProThemePack
import com.example.qaz.model.DesktopRoute
import com.example.qaz.ui.QazProKeyboardStudioScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazTerminalPipelineEngine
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
class QazProKeyboardStudioAndVersionRegistryTest {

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
    fun keyboardSettings_defaultsAndColdRestartPersistence_workOffline() {
        QazProKeyboardSettingsStore.hydrate(context)
        val initial = QazProKeyboardSettingsStore.state.value
        assertEquals(QazProThemePack.HACKER_DARK, initial.themePack)
        assertTrue(initial.hapticsEnabled)
        assertFalse("Masterplan §3.7 requires key sound OFF by default", initial.keySoundEnabled)
        assertFalse(initial.largeKeyMode)
        assertEquals(48, initial.keyHeightDp())
        assertTrue(initial.hardwareModifierBarEnabled)
        assertEquals("neofetch", initial.macro1)
        assertEquals("ls -la", initial.macro2)
        assertEquals("store", initial.macro3)
        assertEquals("version", initial.macro4)

        QazProKeyboardSettingsStore.setThemePack(context, QazProThemePack.STITCHREAPER_VIOLET)
        QazProKeyboardSettingsStore.setLargeKeyMode(context, true)
        QazProKeyboardSettingsStore.setKeySoundEnabled(context, true)
        QazProKeyboardSettingsStore.setMacro(context, 1, "qaz-diag status")

        // Simulate cold process restart
        QazProKeyboardSettingsStore.resetForTest()
        QazProKeyboardSettingsStore.hydrate(context)
        val reloaded = QazProKeyboardSettingsStore.state.value
        assertEquals(QazProThemePack.STITCHREAPER_VIOLET, reloaded.themePack)
        assertTrue(reloaded.largeKeyMode)
        assertEquals(54, reloaded.keyHeightDp())
        assertTrue(reloaded.keySoundEnabled)
        assertEquals("qaz-diag status", reloaded.macro1)

        // Reset restores defaults
        QazProKeyboardSettingsStore.resetDefaults(context)
        val restored = QazProKeyboardSettingsStore.readSnapshot(context)
        assertEquals(QazProThemePack.HACKER_DARK, restored.themePack)
        assertFalse(restored.keySoundEnabled)
        assertFalse(restored.largeKeyMode)
        assertEquals("neofetch", restored.macro1)
    }

    @Test
    fun versionRegistry_separatesStoreKeyboardAndAndroidGemstone() {
        assertEquals("1.01", QazVersionRegistry.storeVersion())
        assertEquals("0.1.0-dev", QazVersionRegistry.keyboardVersion())
        assertEquals(BuildConfig.VERSION_NAME, QazVersionRegistry.versionOf("qaz-gemstone-android")?.version)
        assertFalse("ERR-08 collision guard must pass", QazVersionRegistry.hasStoreGemstoneCollision())
        assertTrue(QazVersionRegistry.FROZEN_SNAPSHOTS.all { it.immutable })

        val matrix = QazVersionRegistry.formatVersionMatrix()
        assertTrue(matrix.contains("qaz-store"))
        assertTrue(matrix.contains("1.01"))
        assertTrue(matrix.contains("qaz-pro-keyboard"))
        assertTrue(matrix.contains("0.1.0-dev"))
        assertTrue(matrix.contains("PASS (qaz-store != qaz-gemstone-android)"))
    }

    @Test
    fun storeCatalogAndCliRouting_exposeQazProKeyboardWithParity() {
        val mobileApps = QazStoreCatalogEngine.appsForLayout("mobile")
        val desktopApps = QazStoreCatalogEngine.appsForLayout("desktop")
        assertEquals(mobileApps, desktopApps)

        val kbEntry = mobileApps.firstOrNull { it.id == "qaz-pro-keyboard" }
        assertNotNull(kbEntry)
        assertEquals(DesktopRoute.QAZ_PRO_KEYBOARD.name, kbEntry?.routeName)

        val cliCatalog = QazStoreCatalogEngine.formatCliCatalog()
        assertTrue(cliCatalog.contains("v${QazVersionRegistry.storeVersion()}"))
        assertTrue(cliCatalog.contains("qaz-pro-keyboard"))

        val outcome = QazTerminalPipelineEngine.evaluateHostOpenCommand(listOf("keyboard"))
        assertTrue(outcome.handled)
        val action = outcome.action as? BuiltinAction.HostOpen
        assertEquals(DesktopRoute.QAZ_PRO_KEYBOARD, action?.route)
    }

    @Test
    fun studioScreen_themeSelectionAccessibilityAndLiveChordInspector_work() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazProKeyboardStudioScreen(onBackToDesktop = {})
            }
        }
        composeRule.waitForIdle()

        // 1. Select StitchReaper Cobalt theme pack
        composeRule.onNodeWithTag("qaz_pro_studio_theme_card").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_theme_stitchreaper-cobalt").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(QazProThemePack.STITCHREAPER_COBALT, QazProKeyboardSettingsStore.state.value.themePack)

        // 2. Toggle Large-Key Accessibility Mode
        composeRule.onNodeWithTag("qaz_pro_studio_prefs_card").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_pref_large_keys").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(QazProKeyboardSettingsStore.state.value.largeKeyMode)

        // 3. Test Live Terminal Keybridge Chord Inspector: CTRL + C -> 0x03
        composeRule.onNodeWithTag("qaz_pro_chord_inspector_card").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_chord_mod_ctrl").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_chord_key_c").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_chord_output_text").assertTextContains("0x03", substring = true)

        // 4. Test Arrow UP -> ESC [ A (0x1B 0x5B 0x41)
        composeRule.onNodeWithTag("qaz_pro_chord_key_up").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_chord_output_text").assertTextContains("0x1B 0x5B 0x41", substring = true)
    }
}
