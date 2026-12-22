package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazMoodState
import com.example.qaz.modular.QazAtlasAssetFamily
import com.example.qaz.modular.QazBubbleInteractionPhase
import com.example.qaz.modular.QazCombatFxDisplayConfig
import com.example.qaz.modular.QazCompanionAppearanceAndMoodState
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import com.example.qaz.terminal.QazCommandRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Phase14QazIconAtlasPackAndInteractionTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun bundledSevenAtlasSheetsAnd190EntriesLoadAndValidateCleanly() {
        val report = QazIconAtlasPackCoordinator.verifyBundledAtlasPack(context)
        assertTrue("Expected valid 7-sheet / 190-entry atlas pack: ${report.diagnostics}", report.valid)
        assertEquals(7, report.atlasCount)
        assertEquals(190, report.totalEntryCount)
        assertEquals("3840x1600", report.canvasResolution)
        assertTrue(report.allCropsExcludeTextLabels)
        assertTrue(report.zeroApkBadgesOnBubbles)
        assertTrue(report.allAtlasesMarkedStaticReferenceOnly)
        assertTrue(report.moodAndMascotStyleOrthogonal)

        // Verify exact family distribution: 100 (45+25+30), 25, 25, 20, 20
        assertEquals(100, report.familyCounts[QazAtlasAssetFamily.APP_ROLE_AND_SYSTEM_ICON])
        assertEquals(25, report.familyCounts[QazAtlasAssetFamily.MASCOT_EXPRESSION_MOOD])
        assertEquals(25, report.familyCounts[QazAtlasAssetFamily.MASCOT_STYLE_APPEARANCE])
        assertEquals(20, report.familyCounts[QazAtlasAssetFamily.BUBBLE_SHIP_TRANSFORMATION])
        assertEquals(20, report.familyCounts[QazAtlasAssetFamily.ARCADE_COMBAT_FX])
    }

    @Test
    fun cropCoordinatesMatchManifestAndExcludeTextLabelsAndApkBadges() {
        val (sheets, entries) = QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
        assertEquals(7, sheets.size)
        assertEquals(190, entries.size)

        // Check first entry (01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_01 - ai_lab)
        val first = entries.first()
        assertEquals("01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_01", first.assetId)
        assertEquals(110, first.cropRectPx.left)
        assertEquals(149, first.cropRectPx.top)
        assertEquals(316, first.cropRectPx.right)
        assertEquals(355, first.cropRectPx.bottom)
        assertTrue(first.isCropStrictlyAboveTextLabel())
        assertTrue(first.stripRedGuideRimInRuntime)
        assertFalse(first.hasApkOrPackageBadgeOnBubble)

        // Check last entry (07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_20 - Energy Field)
        val last = entries.last()
        assertEquals("07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_20", last.assetId)
        assertEquals(3330, last.cropRectPx.left)
        assertEquals(1204, last.cropRectPx.top)
        assertEquals(3582, last.cropRectPx.right)
        assertEquals(1456, last.cropRectPx.bottom)
        assertTrue(last.isCropStrictlyAboveTextLabel())

        // Every single entry must exclude the bottom label and prohibit APK/install badges on bubbles
        assertTrue(entries.all { it.isCropStrictlyAboveTextLabel() && !it.hasApkOrPackageBadgeOnBubble })
        assertTrue(sheets.all { it.isStaticReferenceSheet && !it.canAnimateEntireSheetAsOneImage })
    }

    @Test
    fun moodChangesNeverOverwriteSelectedMascotStyleAcrossAll25ExpressionsAnd25Styles() {
        val (_, entries) = QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
        val styles = entries.filter { it.family == QazAtlasAssetFamily.MASCOT_STYLE_APPEARANCE }
        val moods = entries.filter { it.family == QazAtlasAssetFamily.MASCOT_EXPRESSION_MOOD }
        assertEquals(25, styles.size)
        assertEquals(25, moods.size)

        var state = QazCompanionAppearanceAndMoodState()

        // User selects "Mecha Pilot" style (Atlas 05 #18)
        val mechaPilot = styles.first { it.displayName == "Mecha Pilot" }
        state = QazIconAtlasPackCoordinator.selectMascotStyle(state, mechaPilot.assetId, mechaPilot.displayName)
        assertEquals("Mecha Pilot", state.selectedMascotStyleName)

        // Cycle through all 25 runtime mood expressions (Atlas 04); style must remain "Mecha Pilot" every time
        for (moodEntry in moods) {
            state = QazIconAtlasPackCoordinator.updateRuntimeMoodExpression(
                current = state,
                moodAssetId = moodEntry.assetId,
                moodExpressionName = moodEntry.displayName,
            )
            assertEquals(
                "Mood '${moodEntry.displayName}' must never overwrite selected mascot style",
                mechaPilot.assetId,
                state.selectedMascotStyleAssetId,
            )
            assertEquals("Mecha Pilot", state.selectedMascotStyleName)
            assertEquals(moodEntry.assetId, state.activeMoodExpressionAssetId)

            // Verify drawn mood emblem spec uses vector geometry only
            val drawnSpec = QazIconAtlasPackCoordinator.drawnMoodEmblemSpecFor(moodEntry.displayName, moodEntry.index)
            assertTrue(drawnSpec.usesDrawnVectorGeometryOnly)
            if (moodEntry.displayName == "Wink") {
                assertTrue(drawnSpec.rightEyeWinkClosed)
                assertEquals(QazMoodState.HAPPY, drawnSpec.coreMood)
            }
        }

        // Now user switches style to "Tron Runner" while mood is "Hyper" (last expression); mood must stay "Hyper"
        val tronRunner = styles.first { it.displayName == "Tron Runner" }
        state = QazIconAtlasPackCoordinator.selectMascotStyle(state, tronRunner.assetId, tronRunner.displayName)
        assertEquals("Tron Runner", state.selectedMascotStyleName)
        assertEquals("Hyper", state.activeMoodExpressionName)
    }

    @Test
    fun canonicalCrossPlatformBindingsAndInteractionRulesHold() {
        val bindings = QazIconAtlasPackCoordinator.canonicalCrossPlatformAppBindings()
        assertTrue(bindings.isNotEmpty())
        assertTrue(bindings.all { it.isCompliantBinding })

        // Launch entrance settles to still idle state by default (zero continuous idle frame consumption)
        val settledIdle = QazIconAtlasPackCoordinator.onApplicationLaunchEntranceCompleted(ambientEffectEnabledByUser = false)
        assertEquals(QazBubbleInteractionPhase.IDLE_FULLY_STILL, settledIdle.phase)
        assertFalse(settledIdle.isConsumingContinuousIdleFrames)

        // Single tap = confirmation sheen; double tap = separate open activation; drag = overrides inertia immediately
        val singleTapped = QazIconAtlasPackCoordinator.onSingleTapBubble(settledIdle)
        assertEquals(QazBubbleInteractionPhase.SINGLE_TAP_CONFIRMATION_SHEEN, singleTapped.phase)

        val doubleTapped = QazIconAtlasPackCoordinator.onDoubleTapBubble(singleTapped)
        assertEquals(QazBubbleInteractionPhase.DOUBLE_TAP_OPEN_ACTIVATION, doubleTapped.phase)

        val dragged = QazIconAtlasPackCoordinator.onTouchDragBubble(doubleTapped, priorInertiaVelocityPxPerSec = 640f)
        assertEquals(QazBubbleInteractionPhase.DIRECT_TOUCH_DRAG_OVERRIDE, dragged.phase)
        assertEquals(0f, dragged.currentVelocityPxPerSec, 0.001f)
        assertTrue(dragged.inertiaOverriddenByTouchInput)

        // Combat FX displays ONLY inside Hidden GEMS gameplay and honors reduced motion and flash intensity limit
        val normalDesktopFx = QazCombatFxDisplayConfig(isHiddenGemsGameplayActive = false, flashIntensityLimit = 0.8f)
        assertFalse(normalDesktopFx.shouldRenderCombatFx)
        assertEquals(0f, normalDesktopFx.effectiveFlashIntensity, 0.001f)

        val reducedMotionGameplayFx = QazCombatFxDisplayConfig(
            isHiddenGemsGameplayActive = true,
            reducedMotionEnabled = true,
            flashIntensityLimit = 0.8f,
        )
        assertTrue(reducedMotionGameplayFx.shouldRenderCombatFx)
        assertEquals(0f, reducedMotionGameplayFx.effectiveFlashIntensity, 0.001f)

        val activeGameplayFx = QazCombatFxDisplayConfig(
            isHiddenGemsGameplayActive = true,
            reducedMotionEnabled = false,
            flashIntensityLimit = 0.65f,
        )
        assertTrue(activeGameplayFx.shouldRenderCombatFx)
        assertEquals(0.65f, activeGameplayFx.effectiveFlashIntensity, 0.001f)

        // Verify qaz-atlas command is registered in QazCommandRegistry
        val cmdSpec = QazCommandRegistry.specs.firstOrNull { it.name == "qaz-atlas" }
        assertNotNull("Expected qaz-atlas to be registered in QazCommandRegistry", cmdSpec)
        val summaryReport = QazIconAtlasPackCoordinator.formatAtlasPackSummaryReport(context)
        assertTrue(summaryReport.contains("PASS (190/190)"))
        assertTrue(summaryReport.contains("VERIFIED (7/7 PNGs match manifest)"))
    }

    @Test
    fun allSevenBundledPngSheetsMatchSha256AndDecodeCircularCroppedSpritesWithBoundedCache() {
        val digestMap = QazIconAtlasPackCoordinator.verifyBundledAtlasPngDigests(context)
        assertEquals(7, digestMap.size)
        digestMap.forEach { (file, matched) ->
            assertTrue("Expected bundled PNG $file to match manifest SHA-256", matched)
        }

        val (_, entries) = QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
        QazIconAtlasPackCoordinator.clearCroppedSpriteCache()
        assertEquals(0, QazIconAtlasPackCoordinator.cachedSpriteCount())

        // Decode the first entry from each of the 7 sheets and verify inner-rim crop bounds + bitmap dimensions
        val representativeEntries = entries.distinctBy { it.atlasFile }
        assertEquals(7, representativeEntries.size)

        representativeEntries.forEach { entry ->
            val innerRect = QazIconAtlasPackCoordinator.computeInnerBubbleCropRect(entry, stripRedGuideRim = true)
            assertTrue(innerRect.left > entry.cropRectPx.left)
            assertTrue(innerRect.right < entry.cropRectPx.right)
            assertTrue(innerRect.bottom <= entry.labelRegionTopY)

            val cropped = QazIconAtlasPackCoordinator.decodeCroppedIconBitmap(
                context = context,
                entry = entry,
                outputSizePx = 96,
                stripRedGuideRim = true,
            )
            assertNotNull("Expected decoded cropped bitmap for ${entry.assetId}", cropped)
            assertEquals(96, cropped!!.width)
            assertEquals(96, cropped.height)
        }

        assertEquals(7, QazIconAtlasPackCoordinator.cachedSpriteCount())

        // Verify bounded LRU cache never exceeds MAX_CACHED_CROPPED_SPRITES (48) even when decoding 60 entries
        entries.take(60).forEach { entry ->
            QazIconAtlasPackCoordinator.decodeCroppedIconBitmap(
                context = context,
                entry = entry,
                outputSizePx = 64,
                stripRedGuideRim = true,
            )
        }
        assertTrue(
            "Expected LRU sprite cache to stay bounded at <= ${QazIconAtlasPackCoordinator.MAX_CACHED_CROPPED_SPRITES}",
            QazIconAtlasPackCoordinator.cachedSpriteCount() <= QazIconAtlasPackCoordinator.MAX_CACHED_CROPPED_SPRITES,
        )
    }

    @Test
    fun allFourIconPacksResolveAll23SemanticRolesAndPersistGlobalMascotStyleShipAndMoodOrthogonally() {
        // 1. Verify all 4 QazIconPackIds resolve all 23 canonical semantic roles to valid 4K Atlas entries
        com.example.qaz.model.QazIconPackId.entries.forEach { packId ->
            com.example.qaz.model.QazIconPackRegistry.SEMANTIC_ROLE_IDS.forEach { roleId ->
                val resolved = QazIconAtlasPackCoordinator.resolveRoleAtlasEntry(
                    context = context,
                    iconPack = packId,
                    semanticRoleId = roleId,
                )
                assertNotNull("Expected resolved 4K Atlas entry for pack=$packId role=$roleId", resolved)
                assertFalse("Expected zero APK badges on resolved role entry", resolved!!.hasApkOrPackageBadgeOnBubble)
            }
        }

        // Decode a sample role bitmap for each of the 4 icon packs
        com.example.qaz.model.QazIconPackId.entries.forEach { packId ->
            val bmp = QazIconAtlasPackCoordinator.decodeRolePackBitmap(
                context = context,
                iconPack = packId,
                semanticRoleId = "terminal",
                outputSizePx = 80,
            )
            assertNotNull("Expected non-null cropped bitmap for pack=$packId role=terminal", bmp)
            assertEquals(80, bmp!!.width)
            assertEquals(80, bmp.height)
        }

        // 2. Verify global persisted Mascot Style, Bubble Ship, Combat FX, and Runtime Mood transitions remain orthogonal
        val styleUpdated = QazIconAtlasPackCoordinator.setGlobalMascotStyle(
            context = context,
            styleAssetId = "05_QAZ_MASCOT_STYLE_VARIANTS_25_06",
            styleName = "Chibi",
        )
        assertEquals("Chibi", styleUpdated.selectedMascotStyleName)

        val shipUpdated = QazIconAtlasPackCoordinator.setGlobalBubbleShipForm(
            context = context,
            shipAssetId = "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_10",
            shipName = "Warp Cruiser",
        )
        assertEquals("Warp Cruiser", shipUpdated.selectedBubbleShipName)
        assertEquals("Chibi", shipUpdated.selectedMascotStyleName)

        // Trigger gameplay events and verify Mascot Style ("Chibi") and Bubble Ship ("Warp Cruiser") are NEVER overwritten
        val afterPulse = QazIconAtlasPackCoordinator.applyGameplayEventToMoodAndFx(context, "fire_pulse")
        assertEquals("Chibi", afterPulse.selectedMascotStyleName)
        assertEquals("Warp Cruiser", afterPulse.selectedBubbleShipName)
        assertEquals("Focused", afterPulse.activeMoodExpressionName)
        assertEquals("Laser Beam", afterPulse.activeCombatFxName)

        val afterShield = QazIconAtlasPackCoordinator.applyGameplayEventToMoodAndFx(context, "aegis_shield")
        assertEquals("Chibi", afterShield.selectedMascotStyleName)
        assertEquals("Determined", afterShield.activeMoodExpressionName)
        assertEquals("Shield", afterShield.activeCombatFxName)

        val afterOcarina = QazIconAtlasPackCoordinator.applyGameplayEventToMoodAndFx(context, "ocarina_note")
        assertEquals("Chibi", afterOcarina.selectedMascotStyleName)
        assertEquals("Playful", afterOcarina.activeMoodExpressionName)

        val reloaded = QazIconAtlasPackCoordinator.loadPersistedAppearanceAndMood(context)
        assertEquals("Chibi", reloaded.selectedMascotStyleName)
        assertEquals("Warp Cruiser", reloaded.selectedBubbleShipName)
        assertEquals("Playful", reloaded.activeMoodExpressionName)
    }
}
