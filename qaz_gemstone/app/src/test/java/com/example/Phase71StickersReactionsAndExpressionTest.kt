package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.CompanionMood
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.messenger.CompanionSystemState
import com.example.qaz.messenger.CustomStickerEntry
import com.example.qaz.messenger.CustomVectorShape
import com.example.qaz.messenger.MessengerChannel
import com.example.qaz.messenger.MessengerMessage
import com.example.qaz.messenger.MessengerUiState
import com.example.qaz.messenger.QazCompanionExpressionMapper
import com.example.qaz.messenger.QazMessengerStore
import com.example.qaz.messenger.QazStickerMotionBudget
import com.example.qaz.messenger.QazStickerPackEngine
import com.example.qaz.messenger.QazStickerPackManifest
import com.example.qaz.messenger.QazStickerWorkspaceState
import com.example.qaz.messenger.StickerAnimationState
import com.example.qaz.messenger.StickerIntensityPreset
import com.example.qaz.messenger.StickerMaterialStyle
import com.example.qaz.messenger.StickerMilestoneUnlock
import com.example.qaz.messenger.StickerSpeedPreset
import com.example.qaz.ui.EmoticonCategory
import com.example.qaz.ui.MessengerScreen
import com.example.qaz.ui.QazAnimatedSticker
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.ui.QazEmoticonCatalog
import com.example.qaz.viewmodel.QazDesktopViewModel
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 05 (Roadmap items 201-250) automated unit & Robolectric Compose verification:
 * Animated emoticons, custom enamel pin / glass stickers, pack import security,
 * deterministic 24-sticker snapshots, asset audit, Messenger send/receive/react/replay,
 * Markdown alt text, and transparent QAZ Companion expression strip.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase71StickersReactionsAndExpressionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazStickerMotionBudget.resetForTest()
    }

    @Test
    fun baseline24CatalogSearchKaomojiAndNeutralFallbackWork() {
        assertEquals(24, QazEmoticonCatalog.items.size)
        QazEmoticonCatalog.items.forEach { emo ->
            assertTrue("Kaomoji blank for ${emo.id}", emo.kaomoji.isNotBlank())
            assertTrue("Label blank for ${emo.id}", emo.label.isNotBlank())
        }

        // Search by keyword, mood, category, and name (Roadmap 216, 217)
        val devResults = QazEmoticonCatalog.search("kotlin", EmoticonCategory.DEV)
        assertTrue(devResults.any { it.id == "emo_dev" })

        val thermalResults = QazEmoticonCatalog.search("thermal", EmoticonCategory.ALL)
        assertTrue(thermalResults.any { it.id == "emo_alert" })

        // Missing or deleted pack sticker resolves safely to neutral fallback (Roadmap 235, 239)
        val (fallback, isFallback) = QazEmoticonCatalog.resolveWithFallback("deleted_pack_sticker_99")
        assertTrue(isFallback)
        assertEquals(QazEmoticonCatalog.neutralFallback.id, fallback.id)
    }

    @Test
    fun deterministicSnapshotsForAll24StickersVerifyIdleStillTapDistinctAndReducedMotion() {
        // Roadmap 203-208, 224, 245
        QazEmoticonCatalog.items.forEach { emo ->
            val idle = QazStickerPackEngine.computeDeterministicFrameSnapshot(
                stickerId = emo.id,
                state = StickerAnimationState.IDLE,
                progress = 0.5f,
            )
            assertEquals(1f, idle.scaleX, 0.001f)
            assertEquals(1f, idle.scaleY, 0.001f)
            assertEquals(0f, idle.rotationDeg, 0.001f)
            assertEquals(0f, idle.offsetYFraction, 0.001f)
            assertEquals(-1f, idle.sheenPhase, 0.001f)

            val revealMid = QazStickerPackEngine.computeDeterministicFrameSnapshot(
                stickerId = emo.id,
                state = StickerAnimationState.REVEAL,
                progress = 0.35f,
            )
            val tapMid = QazStickerPackEngine.computeDeterministicFrameSnapshot(
                stickerId = emo.id,
                state = StickerAnimationState.TAP,
                progress = 0.35f,
            )
            val sendMid = QazStickerPackEngine.computeDeterministicFrameSnapshot(
                stickerId = emo.id,
                state = StickerAnimationState.SEND,
                progress = 0.5f,
            )
            val recvMid = QazStickerPackEngine.computeDeterministicFrameSnapshot(
                stickerId = emo.id,
                state = StickerAnimationState.RECEIVE,
                progress = 0.3f,
            )
            val reactMid = QazStickerPackEngine.computeDeterministicFrameSnapshot(
                stickerId = emo.id,
                state = StickerAnimationState.REACT,
                progress = 0.5f,
            )

            // Tap must differ visually from Reveal (Roadmap 206)
            assertNotEquals(revealMid.rotationDeg, tapMid.rotationDeg)
            assertNotEquals(revealMid.sheenPhase, tapMid.sheenPhase)
            // Distinct secondary states for Send, Receive, React (Roadmap 207)
            assertTrue(sendMid.offsetYFraction < 0f)
            assertTrue(recvMid.alpha in 0.5f..1f)
            assertTrue(reactMid.scaleX > 1.05f)

            // Reduced motion replaces rotation & offset with crisp static opacity/rim highlight (Roadmap 224)
            val reduced = QazStickerPackEngine.computeDeterministicFrameSnapshot(
                stickerId = emo.id,
                state = StickerAnimationState.TAP,
                progress = 0.5f,
                reducedMotion = true,
            )
            assertEquals(0f, reduced.rotationDeg, 0.001f)
            assertEquals(0f, reduced.offsetYFraction, 0.001f)
            assertEquals(1f, reduced.scaleX, 0.001f)
            assertTrue(reduced.rimPulse > 0.5f)
        }
    }

    @Test
    fun packManifestImportExportValidationRejectsExecutablesAndSupportsSafeReset() {
        // Valid custom pack round-trip (Roadmap 218-221)
        val pack = QazStickerPackManifest(
            packId = "neon_badges_v1",
            label = "Neon Badges",
            version = "1.2",
            author = "QAZ Operator",
            license = "CC-BY-4.0",
            entries = listOf(
                CustomStickerEntry(
                    id = "neon_bolt_01",
                    label = "Cyber Bolt",
                    kaomoji = "⚡(•̀ᴗ•́)⚡",
                    shape = CustomVectorShape.BOLT,
                    materialStyle = StickerMaterialStyle.ENAMEL_PIN,
                    widthPx = 128,
                    heightPx = 128,
                    frameCount = 4,
                )
            ),
        )
        val exported = QazStickerPackEngine.exportPackJson(pack)
        val validated = QazStickerPackEngine.validateImportJson(exported)
        assertTrue(validated.isValid)
        assertNotNull(validated.manifest)
        assertEquals("neon_badges_v1", validated.manifest?.packId)

        // Executable content blocked (Roadmap 222)
        val maliciousScript = exported.replace("Cyber Bolt", "<script>alert(1)</script>")
        val scriptCheck = QazStickerPackEngine.validateImportJson(maliciousScript)
        assertFalse(scriptCheck.isValid)
        assertTrue(scriptCheck.errors.any { it.contains("Security block") })

        val maliciousDex = exported.replace("CC-BY-4.0", "payload.dex")
        assertFalse(QazStickerPackEngine.validateImportJson(maliciousDex).isValid)

        // Dimension & frame count bounds enforced (Roadmap 221)
        val badDims = exported.replace("128", "4096")
        assertFalse(QazStickerPackEngine.validateImportJson(badDims).isValid)

        // Pack deletion migrates favorites/recents safely and Reset restores original 24 defaults (239, 250)
        val stateWithPack = QazStickerWorkspaceState(
            customPacks = listOf(pack),
            favoriteIds = listOf("neon_bolt_01", "emo_happy"),
            recentIds = listOf("neon_bolt_01"),
        )
        val afterRemove = QazStickerPackEngine.removeCustomPack(stateWithPack, "neon_badges_v1")
        assertTrue(afterRemove.customPacks.isEmpty())
        assertFalse("neon_bolt_01" in afterRemove.favoriteIds)
        assertTrue("emo_happy" in afterRemove.favoriteIds)

        val reset = QazStickerPackEngine.resetToOriginal24()
        assertTrue(reset.customPacks.isEmpty())
        assertFalse(reset.stickerSoundsEnabled) // quiet-safe default
    }

    @Test
    fun viewportConcurrencyCapAssetAuditAndCompanionExpressionMapWork() {
        // Concurrency cap at 4 simultaneous animating stickers (Roadmap 241)
        repeat(QazStickerMotionBudget.MAX_CONCURRENT_ANIMATING_STICKERS) {
            assertTrue(QazStickerMotionBudget.tryAcquire())
        }
        assertFalse(QazStickerMotionBudget.tryAcquire())
        QazStickerMotionBudget.release()
        assertTrue(QazStickerMotionBudget.tryAcquire())
        QazStickerMotionBudget.resetForTest()

        // Asset audit passes all 24 built-in stickers (Roadmap 248)
        val report = QazStickerPackEngine.auditStickers(
            builtInList = QazEmoticonCatalog.auditDescriptors(),
            customPacks = emptyList(),
        )
        assertEquals(24, report.totalCount)
        assertEquals(24, report.passedCount)

        // Transparent companion expression mapper (Roadmap 231-235)
        val thermal = QazCompanionExpressionMapper.resolve(
            mood = CompanionMood.ATTENTIVE,
            systemState = CompanionSystemState.THERMAL_WARM,
            userOverrideMood = null,
        )
        assertEquals("emo_alert", thermal.stickerId)
        assertFalse(thermal.isUserOverride)
        assertTrue(thermal.sourceLabel.contains("System state"))

        val overridden = QazCompanionExpressionMapper.resolve(
            mood = CompanionMood.ATTENTIVE,
            systemState = CompanionSystemState.THERMAL_WARM,
            userOverrideMood = CompanionMood.PLAYING_MUSIC,
        )
        assertEquals("emo_music", overridden.stickerId)
        assertTrue(overridden.isUserOverride)
        assertTrue(overridden.sourceLabel.contains("User override"))
    }

    @Test
    fun messengerStorePersistsStickerPackVersionChannelAnimToggleAndMarkdownAltText() {
        // Roadmap 237, 238, 240
        val seeded = QazMessengerStore.loadOrSeed(context)
        val appended = QazMessengerStore.appendMessage(
            channels = seeded,
            channelId = "ch_general",
            sender = "operator",
            body = "Testing prism badge",
            emoticonId = "emo_sparkle",
            stickerPackId = QazStickerPackEngine.CORE_PACK_ID,
            stickerPackVersion = QazStickerPackEngine.CORE_PACK_VERSION,
        )
        val toggled = QazMessengerStore.setChannelAnimatedStickers(appended, "ch_general", false)
        QazMessengerStore.save(context, toggled)

        val reloaded = QazMessengerStore.loadOrSeed(context)
        val general = reloaded.first { it.id == "ch_general" }
        assertFalse(general.animatedStickersEnabled)
        val savedMsg = general.messages.last()
        assertEquals("emo_sparkle", savedMsg.emoticonId)
        assertEquals(QazStickerPackEngine.CORE_PACK_ID, savedMsg.stickerPackId)
        assertEquals(QazStickerPackEngine.CORE_PACK_VERSION, savedMsg.stickerPackVersion)

        val md = QazMessengerStore.formatChannelMarkdown(general) { id -> QazEmoticonCatalog.altTextFor(id) }
        assertTrue(md.contains("![Sticker: Gemstone"))
        assertTrue(md.contains("v1.0]"))
    }

    @Test
    fun composeMessengerSupportsSendReceiveReactionReplayPreviewAndStudio() {
        // Roadmap 213-217, 225, 229-230, 236, 240, 244
        val restoredMsg = MessengerMessage(
            id = "restored_1",
            channelId = "ch_general",
            sender = "QAZ",
            isCompanion = true,
            isSelf = false,
            body = "Restored history message",
            emoticonId = "emo_happy",
        )
        var channels by mutableStateOf(
            listOf(
                MessengerChannel(
                    id = "ch_general",
                    name = "#general",
                    topic = "Sticker test channel",
                    animatedStickersEnabled = true,
                    messages = listOf(restoredMsg),
                )
            )
        )
        var stickerState by mutableStateOf(QazStickerWorkspaceState())

        composeTestRule.setContent {
            QazGemstoneTheme {
                MessengerScreen(
                    messengerState = MessengerUiState(channels = channels, activeChannelId = "ch_general"),
                    stickerState = stickerState,
                    onSendMessage = { chId, body, emoId, snippet ->
                        channels = QazMessengerStore.appendMessage(
                            channels = channels,
                            channelId = chId,
                            sender = "operator",
                            body = body,
                            emoticonId = emoId,
                            terminalSnippet = snippet,
                        )
                    },
                    onToggleReaction = { chId, msgId, key ->
                        channels = QazMessengerStore.toggleReaction(channels, chId, msgId, key)
                    },
                    onToggleChannelAnimations = { chId, enabled ->
                        channels = QazMessengerStore.setChannelAnimatedStickers(channels, chId, enabled)
                    },
                    onToggleStickerSounds = {
                        stickerState = stickerState.copy(stickerSoundsEnabled = !stickerState.stickerSoundsEnabled)
                    },
                    onCycleStickerMaterial = {
                        stickerState = stickerState.copy(materialStyle = StickerMaterialStyle.ENAMEL_PIN)
                    },
                    onToggleFavoriteSticker = { id ->
                        stickerState = stickerState.copy(favoriteIds = stickerState.favoriteIds + id)
                    },
                    onCreateCustomSticker = { label, kaomoji, cat, shape, pHex, sHex, bgHex, mat, spd, inten ->
                        stickerState = QazStickerPackEngine.addUserCreatedSticker(
                            stickerState, label, kaomoji, cat, shape, pHex, sHex, bgHex, mat, spd, inten,
                        ).first
                    },
                )
            }
        }

        // Restored message sticker renders and can be tapped to replay (244)
        composeTestRule.onNodeWithTag("messenger_sticker_restored_1").assertIsDisplayed().performClick()

        // Select sticker -> shows tap-to-preview panel + 22dp small preview + composer preview (213, 225, 236)
        composeTestRule.onNodeWithTag("emoticon_pick_emo_sparkle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("emoticon_preview_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("emoticon_small_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("messenger_composer_sticker_preview").assertIsDisplayed()

        // Send message with sticker
        composeTestRule.onNodeWithTag("messenger_compose_input").performTextInput("Prism check")
        composeTestRule.onNodeWithTag("messenger_send_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, channels.first().messages.size)

        // Scroll back to restored message and react -> shows compact reaction summary (229, 230)
        composeTestRule.onNodeWithTag("messenger_feed").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("messenger_react_restored_1_gem").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("messenger_reaction_summary_restored_1").performScrollTo().assertIsDisplayed()

        // Toggle per-channel animation & no-sound sticker mode (210, 240)
        composeTestRule.onNodeWithTag("messenger_channel_anim_toggle").performClick()
        assertFalse(channels.first().animatedStickersEnabled)
        composeTestRule.onNodeWithTag("messenger_sticker_sound_toggle").performClick()
        assertTrue(stickerState.stickerSoundsEnabled)

        // Open Sticker Studio -> inspect Audit tab & save a custom vector sticker (219, 248)
        composeTestRule.onNodeWithTag("emoticon_open_studio_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sticker_studio_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sticker_studio_tab_2").performClick()
        composeTestRule.onNodeWithTag("sticker_audit_summary").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sticker_studio_tab_0").performClick()
        composeTestRule.onNodeWithTag("sticker_creator_save_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, stickerState.customPacks.size)
    }

    @Test
    fun composeCompanionExpressionStripTriggersAndOverridesTransparently() {
        // Roadmap 231-235, 246
        var stickerState by mutableStateOf(QazStickerWorkspaceState())
        var triggeredMood: CompanionMood? = null

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = QazCompanionUiState(mood = CompanionMood.ATTENTIVE),
                    stickerState = stickerState,
                    companionSystemState = CompanionSystemState.NOMINAL,
                    onOverrideCompanionMood = { mood ->
                        stickerState = stickerState.copy(companionMoodOverride = mood)
                    },
                    onTriggerCompanionExpression = { mood, _ ->
                        triggeredMood = mood
                    },
                )
            }
        }

        composeTestRule.onNodeWithTag("companion_expression_strip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_expression_source_label").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_expr_coding").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(CompanionMood.CODING, triggeredMood)
        assertEquals(CompanionMood.CODING, stickerState.companionMoodOverride)

        // Reset back to transparent Auto system/mood mapping (Roadmap 233)
        composeTestRule.onNodeWithTag("companion_mood_reset_auto_btn").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, stickerState.companionMoodOverride)
    }

    @Test
    fun viewModelEndToEndStickerPersistenceMilestonesAndNoSoundModeWork() {
        // Roadmap 209-210, 215, 219-222, 233, 238-240, 247, 250
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = QazDesktopViewModel(app)

        // Quiet-safe default: sticker sounds start disabled
        assertFalse(vm.uiState.value.stickerState.stickerSoundsEnabled)
        vm.toggleStickerSounds()
        assertTrue(vm.uiState.value.stickerState.stickerSoundsEnabled)
        vm.toggleStickerSounds()
        assertFalse(vm.uiState.value.stickerState.stickerSoundsEnabled)

        // Create a DEV custom sticker, verify pack persistence & PACK_ARTISAN milestone
        vm.createCustomSticker(
            label = "Hex Compiler",
            kaomoji = "⟨hex⟩",
            category = "DEV",
            shape = CustomVectorShape.HEXAGON,
            primaryHex = 0xFF00E5FFL,
            secondaryHex = 0xFF2CEAA3L,
            enamelBgHex = 0xFF0C1532L,
            materialStyle = StickerMaterialStyle.ENAMEL_PIN,
            speedPreset = StickerSpeedPreset.SNAPPY,
            intensityPreset = StickerIntensityPreset.EXPRESSIVE,
        )
        val created = vm.uiState.value.stickerState.customPacks
            .flatMap { it.entries }
            .firstOrNull { it.label == "Hex Compiler" }
        assertNotNull(created)
        assertEquals("DEV", created?.category)
        assertTrue(StickerMilestoneUnlock.PACK_ARTISAN.id in vm.uiState.value.stickerState.unlockedMilestones)

        // Ensure a channel exists deterministically (bootstrapEnvironment runs on IO), then send custom sticker
        vm.createMessengerChannel("sticker-lab", "Phase 05 end-to-end verification")
        val chId = vm.uiState.value.messengerState.activeChannelId
        vm.sendMessengerMessage(chId, "Deploying custom pin", created!!.id, null)
        val sentMsg = vm.uiState.value.messengerState.channels.first { it.id == chId }.messages.last()
        assertEquals(created.id, sentMsg.emoticonId)
        assertEquals(QazStickerPackEngine.USER_PACK_ID, sentMsg.stickerPackId)
        assertEquals("1.0", sentMsg.stickerPackVersion)
        assertEquals(created.id, vm.uiState.value.stickerState.recentIds.firstOrNull())
        assertTrue(StickerMilestoneUnlock.FIRST_DISPATCH.id in vm.uiState.value.stickerState.unlockedMilestones)

        // React -> unlocks REACTION_SPARK
        vm.toggleMessengerReaction(chId, sentMsg.id, "gem")
        assertTrue(StickerMilestoneUnlock.REACTION_SPARK.id in vm.uiState.value.stickerState.unlockedMilestones)

        // Trigger companion expression -> unlocks COMPANION_SYNC & overrides mood
        vm.triggerCompanionExpression(CompanionMood.CURIOUS, "emo_brain_net")
        assertEquals(CompanionMood.CURIOUS, vm.uiState.value.stickerState.companionMoodOverride)
        assertTrue(StickerMilestoneUnlock.COMPANION_SYNC.id in vm.uiState.value.stickerState.unlockedMilestones)

        // Per-channel animation toggle & safe reset back to original 24
        vm.toggleChannelAnimatedStickers(chId, false)
        assertFalse(vm.uiState.value.messengerState.channels.first { it.id == chId }.animatedStickersEnabled)

        vm.resetStickersToBaseline24()
        assertTrue(vm.uiState.value.stickerState.customPacks.isEmpty())
        assertFalse(vm.uiState.value.stickerState.stickerSoundsEnabled)
    }

    @Test
    fun animatedStickerPausesAndReleasesBudgetOnAppBackground() {
        // Roadmap 241-243
        val fakeOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
        fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        composeTestRule.setContent {
            QazGemstoneTheme {
                CompositionLocalProvider(LocalLifecycleOwner provides fakeOwner) {
                    QazAnimatedSticker(
                        emoticon = QazEmoticonCatalog.items.first(),
                        animationsEnabled = true,
                        modifier = Modifier.testTag("lifecycle_test_sticker"),
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("lifecycle_test_sticker").assertIsDisplayed().performClick()
        // Immediately background the lifecycle owner -> active animation must cancel and release budget
        composeTestRule.runOnUiThread {
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        composeTestRule.waitForIdle()
        assertEquals(0, QazStickerMotionBudget.activeAnimatingCount())
    }
}
