package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.CompanionChatEntry
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.core.AndroidQuickTilesProbe
import com.example.qaz.core.AudioPackTheme
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazPtySession
import com.example.qaz.ui.AndroidPortraitModeLayout
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.qaz.viewmodel.QazShortcutCatalog
import com.example.ui.theme.QazGemstoneTheme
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HardeningAndRefinementTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
        LocalLlmBridge.clearManifest(context)
    }

    @Test
    fun shortcutUrlSanitizationAndSchemeAllowlist() {
        assertEquals("https://docs.python.org", QazShortcutCatalog.sanitizeExternalHttpUrl("docs.python.org"))
        assertEquals("http://127.0.0.1:8080/status", QazShortcutCatalog.sanitizeExternalHttpUrl("http://127.0.0.1:8080/status"))
        assertNull(QazShortcutCatalog.sanitizeExternalHttpUrl("javascript:alert(1)"))
        assertNull(QazShortcutCatalog.sanitizeExternalHttpUrl("file:///etc/passwd"))
        assertNull(QazShortcutCatalog.sanitizeExternalHttpUrl("content://media/external/file/1"))
        assertNull(QazShortcutCatalog.sanitizeExternalHttpUrl("intent://scan/#Intent;end"))
        assertNull(QazShortcutCatalog.sanitizeExternalHttpUrl("https://has space.com"))
        assertNull(QazShortcutCatalog.sanitizeExternalHttpUrl("   "))

        var threw = false
        try {
            QazShortcutCatalog.encodeUrlTarget("javascript:alert(1)")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("encodeUrlTarget must reject unsafe URLs", threw)

        assertNull(QazShortcutCatalog.buildLaunchIntent("shortcut|${Intent.ACTION_VIEW}||javascript:alert(1)"))
        assertNull(QazShortcutCatalog.buildLaunchIntent("shortcut|${Intent.ACTION_VIEW}||file:///data/local/tmp/a"))

        val validIntent = QazShortcutCatalog.buildLaunchIntent(
            QazShortcutCatalog.encodeUrlTarget("developer.android.com")
        )
        assertNotNull(validIntent)
        assertEquals("https://developer.android.com", validIntent?.data?.toString())
    }

    @Test
    fun localLlmBridgeAtomicPersistenceAndInvalidJsonGuard() {
        val manifest = OfflineLlmManifest(
            fileName = "custom_persona.json",
            format = OfflineModelFormat.JSON_MANIFEST,
            fileSizeBytes = 256L,
            sha256 = "feedface1234",
            isValidHeader = true,
            architecture = "rule-json",
            modelDisplayName = "QAZ Helper",
            contextLength = 2048L,
            statusDetail = "Verified",
            importedAtMs = 123456L,
            safUri = "",
        )
        LocalLlmBridge.saveManifest(context, manifest)
        val loaded = LocalLlmBridge.loadManifest(context)
        assertEquals(manifest.fileName, loaded?.fileName)
        assertEquals(manifest.sha256, loaded?.sha256)
        assertEquals("QAZ Helper", loaded?.modelDisplayName)

        val entries = listOf(
            CompanionChatEntry(id = "u1", isFromQaz = false, text = "status?", timestampMs = 10L),
            CompanionChatEntry(id = "q1", isFromQaz = true, text = "Nominal.", emoticonId = "emo_happy", timestampMs = 20L),
        )
        LocalLlmBridge.saveChatHistory(context, entries)
        val restoredChat = LocalLlmBridge.loadChatHistory(context)
        assertEquals(2, restoredChat.size)
        assertEquals("Nominal.", restoredChat[1].text)

        // Ensure invalid manifests never satisfy evaluateImportedJsonReply
        LocalLlmBridge.rulesCacheFile(context).writeText("""{"default_reply": "stale"}""")
        val invalidManifest = manifest.copy(isValidHeader = false)
        assertNull(LocalLlmBridge.evaluateImportedJsonReply(context, invalidManifest, "anything"))

        LocalLlmBridge.clearManifest(context)
        assertNull(LocalLlmBridge.loadManifest(context))
        assertFalse(LocalLlmBridge.rulesCacheFile(context).exists())
    }

    @Test
    fun loopbackUrlValidationAndRemoteBridgeRejection() {
        assertTrue(LocalLlmBridge.isLoopbackUrl("http://127.0.0.1:11434"))
        assertTrue(LocalLlmBridge.isLoopbackUrl("http://localhost:8080"))
        assertTrue(LocalLlmBridge.isLoopbackUrl("http://[::1]:11434"))
        assertFalse(LocalLlmBridge.isLoopbackUrl("https://api.example.com"))
        assertFalse(LocalLlmBridge.isLoopbackUrl("http://192.168.1.50:11434"))

        val probeRes = LocalLlmBridge.probeLoopbackServer("https://api.example.com")
        assertTrue(probeRes.isFailure)

        val queryRes = LocalLlmBridge.queryLoopbackServer("https://api.example.com", "hello", "qaz")
        assertTrue(queryRes.isFailure)
    }

    @Test
    fun ptySessionLifecycleAndClosedSafety() {
        val states = mutableListOf<String>()
        val session = QazPtySession(
            onOutput = {},
            onState = { states.add(it) },
        )
        assertFalse(session.sendControl(-1))
        assertFalse(session.sendControl(32))
        assertFalse(session.sendLine("echo test"))

        session.close()
        session.close() // Idempotent close

        val home = QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL)
        session.start(home = home, rcFile = File(home, ".qazrc"))
        assertFalse(session.sendLine("echo after-close"))
        assertFalse(session.sendTab())
    }

    @Test
    fun audioEngineBoundedQueueAndShutdownSafety() {
        val coin = QazAudioEngine.synthesizePcm(QazSoundEffect.COIN_TAP, 0.7f, AudioPackTheme.CYBERDECK_COIN)
        val flip = QazAudioEngine.synthesizePcm(QazSoundEffect.FOLDER_PAGE_FLIP, 0.7f, AudioPackTheme.CRYSTAL_GLASS)
        val retro = QazAudioEngine.synthesizePcm(QazSoundEffect.ERROR_BLIP, 0.7f, AudioPackTheme.RETRO_8BIT)
        assertTrue(coin.isNotEmpty())
        assertTrue(flip.isNotEmpty())
        assertTrue(retro.isNotEmpty())

        val engine = QazAudioEngine()
        engine.enabled = true
        repeat(12) {
            engine.play(QazSoundEffect.COIN_TAP)
        }
        engine.shutdown()
        // Late plays after shutdown must safely no-op without throwing RejectedExecutionException
        engine.play(QazSoundEffect.WINDOW_OPEN)
    }

    @Test
    fun quickTilesProbeAndCompanionCoordinatorPrompt() {
        val status = AndroidQuickTilesProbe.inspect(context)
        assertTrue(status.networkLabel.isNotBlank())

        val initial = QazCompanionUiState()
        val outcome = QazCompanionCoordinator.evaluatePrompt(
            context = context,
            prompt = "Tell me about tiers",
            currentState = initial,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            ptyCount = 2,
            mountedCount = 1,
            trackTitle = "Neon Fuji Outrun",
        )
        assertTrue(outcome.qazReplied)
        assertTrue(outcome.nextCompanionState.messages.isNotEmpty())
        assertTrue(
            outcome.nextCompanionState.messages.last().text.contains(
                IsolationTier.TIER_3_DEV_WORKFLOW.shortTitle,
                ignoreCase = true,
            )
        )
    }

    @Test
    fun portraitLayoutShadeToggleAndCollapse() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                AndroidPortraitModeLayout(
                    state = QazDesktopUiState(),
                    activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                    onNavigate = {},
                    onOpenLinuxApp = {},
                    onLaunchDesktopApp = {},
                    onSelectTier = {},
                    onSelectTierMode = {},
                    onSelectLayoutMode = {},
                    onSetFreeformEnabled = {},
                    onToggleAudio = {},
                    onFocusWindow = {},
                    onMinimizeWindow = {},
                    onToggleMaximizeWindow = {},
                    onMoveWindow = { _, _, _, _, _ -> },
                    onResizeWindow = { _, _, _, _, _ -> },
                    onSnapWindow = { _, _, _, _ -> },
                    onCloseWindow = {},
                    onSetWindowTierOverride = { _, _ -> },
                    onCascadeWindows = {},
                    onTileWindows = { _, _ -> },
                    onMinimizeAllWindows = {},
                    onSpawnTabInTier = {},
                    onPinAndroidTemplate = {},
                    onAddCustomShortcut = { _, _ -> },
                    onRemoveShortcut = {},
                    onLaunchAndroidTarget = { _, _ -> },
                    routeContent = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("android_shade_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("android_quick_shade").assertIsDisplayed()

        composeTestRule.onNodeWithTag("android_shade_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("android_quick_shade").assertDoesNotExist()
    }
}
