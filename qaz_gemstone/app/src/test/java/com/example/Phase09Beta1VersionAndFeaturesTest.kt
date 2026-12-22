package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.BreathControlConfig
import com.example.qaz.companion.FourTapOrbGestureDetector
import com.example.qaz.companion.GameOnlyAppPlanet
import com.example.qaz.companion.GemAlienType
import com.example.qaz.companion.HiddenGemsArcadeEngine
import com.example.qaz.companion.HiddenGemsSession
import com.example.qaz.companion.HiddenGemsState
import com.example.qaz.companion.OcarinaOctave
import com.example.qaz.companion.QazBetaFeatureReserveCatalog
import com.example.qaz.companion.QazBubbleOcarinaEngine
import com.example.qaz.companion.QazBubbleOcarinaState
import com.example.qaz.companion.QazCompanionOrbPhysicsConfig
import com.example.qaz.companion.QazCompanionOrbPhysicsEngine
import com.example.qaz.companion.QazCompanionOrbState
import com.example.qaz.companion.QazMoodIconRegistry
import com.example.qaz.companion.QazMoodState
import com.example.qaz.companion.QazPersonaAssetFormat
import com.example.qaz.core.BetaVersionAuditLogger
import com.example.qaz.core.BetaVersionAuditRecord
import com.example.qaz.core.BetaVersionAuditStatus
import com.example.qaz.core.BounceWallEdge
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.ui.SettingsAboutQazVersionHistoryCard
import com.example.qaz.ui.SettingsPhase9BetaFeatureHubCard
import com.example.ui.theme.QazGemstoneTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class Phase09Beta1VersionAndFeaturesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    private fun repoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".").canonicalFile
        return if (File(cwd, "settings.gradle.kts").isFile) cwd else cwd.parentFile ?: cwd
    }

    @After
    fun tearDown() {
        BetaVersionAuditLogger.clearAuditLogsForTest(appContext())
    }

    @Test
    fun phase9A_integerOrdinalFormatting_buildConfig_andHistoricalRecords_areVerified() {
        // Integer ordinal progression without floating-point drift (Tasks 161-165)
        assertEquals("Beta_Version 1.0", BetaVersionAuditLogger.formatBetaVersionLabel(100, "Beta"))
        assertEquals("Beta_Version 1.01", BetaVersionAuditLogger.formatBetaVersionLabel(101, "Beta"))
        assertEquals("Beta_Version 1.02", BetaVersionAuditLogger.formatBetaVersionLabel(102, "Beta"))
        assertEquals("Beta_Version 1.10", BetaVersionAuditLogger.formatBetaVersionLabel(110, "Beta"))
        assertEquals("Beta_Version 1.99", BetaVersionAuditLogger.formatBetaVersionLabel(199, "Beta"))
        assertEquals("Beta_Version 2.0", BetaVersionAuditLogger.formatBetaVersionLabel(200, "Beta"))
        assertEquals("Beta_Version 2.01", BetaVersionAuditLogger.formatBetaVersionLabel(201, "Beta"))

        assertEquals(101, BetaVersionAuditLogger.nextBetaOrdinal(100))
        assertEquals(200, BetaVersionAuditLogger.nextBetaOrdinal(199))
        assertEquals(2, BetaVersionAuditLogger.nextMonotonicVersionCode(1))
        assertEquals(22, BetaVersionAuditLogger.nextMonotonicVersionCode(21))

        assertEquals("com.aistudio.qazgemstone.kxmpzq", BuildConfig.APPLICATION_ID)
        assertEquals(31, BuildConfig.VERSION_CODE)
        assertEquals("31.0", BuildConfig.VERSION_NAME)
        assertEquals("Beta_Version 1.0", BuildConfig.CANONICAL_VERSION_NAME)
        assertEquals(31, BuildConfig.CANONICAL_VERSION_CODE)
        assertEquals(100, BuildConfig.BETA_RELEASE_ORDINAL)

        // Historical docs/old_version_records/ must remain intact and never be rewritten to Beta_Version 1.0
        val root = repoRoot()
        val oldRoadmap = File(root, "docs/old_version_records/v16.0_vc16/QAZ_GEMSTONE_500_UPGRADE_ROADMAP_v16.0.md")
        assertTrue(oldRoadmap.isFile)
        val oldText = oldRoadmap.readText(Charsets.UTF_8)
        assertFalse("Historical records must not be rewritten with Beta_Version 1.0", oldText.contains("Beta_Version 1.0"))
    }

    @Test
    fun phase9A_betaVersionAuditLogger_recordsMatchMismatchesUpgradeAndRotatesAtLimit() {
        val ctx = appContext()
        BetaVersionAuditLogger.clearAuditLogsForTest(ctx)

        // 1. Simulate upgrade from Play Console baseline 20 ("20.0") to 21 ("Beta_Version 1.0")
        val upgradeResult = BetaVersionAuditLogger.recordUpgradeFromBaseline(
            context = ctx,
            priorVersionName = "20.0",
            priorVersionCode = 20L,
        )
        assertEquals(BetaVersionAuditStatus.MATCH, upgradeResult.status)

        val historyAfterUpgrade = BetaVersionAuditLogger.readAuditHistory(ctx, limit = 10)
        assertTrue(historyAfterUpgrade.any { it.status == BetaVersionAuditStatus.UPGRADE_DETECTED && it.priorInstalledVersionCode == 20L })
        assertTrue(
            historyAfterUpgrade.any {
                it.status == BetaVersionAuditStatus.MATCH &&
                    it.installedVersionCode == BuildConfig.VERSION_CODE.toLong() &&
                    it.installedVersionCode >= 1L
            }
        )

        // 2. Mismatch statuses
        assertEquals(
            BetaVersionAuditStatus.VERSION_NAME_MISMATCH,
            BetaVersionAuditLogger.evaluateStatus(
                expectedVersionName = "Beta_Version 1.0",
                expectedVersionCode = 21L,
                installedVersionName = "20.0",
                installedVersionCode = 21L,
            ),
        )
        assertEquals(
            BetaVersionAuditStatus.VERSION_CODE_MISMATCH,
            BetaVersionAuditLogger.evaluateStatus(
                expectedVersionName = "Beta_Version 1.0",
                expectedVersionCode = 21L,
                installedVersionName = "Beta_Version 1.0",
                installedVersionCode = 20L,
            ),
        )
        assertEquals(
            BetaVersionAuditStatus.MANIFEST_MISMATCH,
            BetaVersionAuditLogger.evaluateStatus(
                expectedVersionName = "Beta_Version 1.0",
                expectedVersionCode = 21L,
                installedVersionName = "Beta_Version 1.0",
                installedVersionCode = 21L,
                manifestVersionName = "17.0",
                manifestVersionCode = 17L,
            ),
        )

        // 3. Log rotation to version-checks.previous.jsonl when exceeding maxLogBytes
        val smallLimit = 512L
        repeat(6) { idx ->
            BetaVersionAuditLogger.appendRecord(
                context = ctx,
                record = BetaVersionAuditRecord(
                    timestampUtc = "2026-12-06T15:00:0${idx}Z",
                    status = BetaVersionAuditStatus.VERSION_NAME_MISMATCH,
                    expectedVersionName = "Beta_Version 1.0",
                    expectedVersionCode = 21L,
                    installedVersionName = "Drift_$idx",
                    installedVersionCode = 21L,
                    reason = "rotation_test_$idx",
                ),
                maxLogBytes = smallLimit,
                forceWriteMatch = true,
            ).getOrThrow()
        }
        assertTrue("Expected rotated log file version-checks.previous.jsonl to exist", BetaVersionAuditLogger.rotatedLogFile(ctx).isFile)
        assertTrue("Expected active log file version-checks.jsonl to exist", BetaVersionAuditLogger.activeLogFile(ctx).isFile)
    }

    @Test
    fun phase9D_companionOrbPhysics_enforcesDirectDragOwnership_freeze_settleThreshold_andReducedMotion() {
        val moving = QazCompanionOrbState(
            xPx = 100f,
            yPx = 120f,
            vxPxPerSec = 950f,
            vyPxPerSec = -700f,
            isMoving = true,
        )

        // 1. Direct finger drag immediately takes ownership and zeroes velocity
        val dragged = QazCompanionOrbPhysicsEngine.beginDirectDrag(moving, fingerXPx = 130f, fingerYPx = 145f)
        assertTrue(dragged.isDragging)
        assertFalse(dragged.isMoving)
        assertEquals(0f, dragged.vxPxPerSec, 0.001f)
        assertEquals(0f, dragged.vyPxPerSec, 0.001f)

        // 2. Release with excessive velocity clamps to maxSpeedPxPerSec
        val config = QazCompanionOrbPhysicsConfig(maxSpeedPxPerSec = 1500f, minSettleSpeedPxPerSec = 45f)
        val releasedFast = QazCompanionOrbPhysicsEngine.releaseDirectDrag(
            state = dragged,
            releaseVxPxPerSec = 3000f,
            releaseVyPxPerSec = 4000f,
            config = config,
        )
        assertTrue(releasedFast.isMoving)
        val clampedSpeed = kotlin.math.hypot(releasedFast.vxPxPerSec.toDouble(), releasedFast.vyPxPerSec.toDouble()).toFloat()
        assertEquals(1500f, clampedSpeed, 1.5f)

        // 3. Wall impact triggers palette edge flash and rate-limited sparks (<= 8)
        val nearLeftWall = releasedFast.copy(xPx = 2f, yPx = 100f, vxPxPerSec = -900f, vyPxPerSec = 120f)
        val bounced = QazCompanionOrbPhysicsEngine.stepFrame(
            state = nearLeftWall,
            dtSec = 0.032f,
            boundsWidthPx = 400f,
            boundsHeightPx = 400f,
            orbSizePx = 56f,
            config = config,
            nowMs = 5_000L,
        )
        assertEquals(BounceWallEdge.LEFT, bounced.lastBounceEdge)
        assertTrue(bounced.vxPxPerSec > 0f)
        assertNotNull(bounced.edgeFlashColorHex)
        assertTrue(bounced.activeSparks.isNotEmpty() && bounced.activeSparks.size <= config.maxActiveSparks)

        // 4. Immediate freeze halts motion and clears particles
        val frozen = QazCompanionOrbPhysicsEngine.freezeImmediately(bounced)
        assertTrue(frozen.isFrozen)
        assertFalse(frozen.isMoving)
        assertEquals(0f, frozen.vxPxPerSec, 0.001f)
        assertTrue(frozen.activeSparks.isEmpty())

        // 5. Reduced Motion suppresses inertia and particles
        val reducedCfg = QazCompanionOrbPhysicsConfig(reducedMotion = true)
        val reducedRelease = QazCompanionOrbPhysicsEngine.releaseDirectDrag(
            state = QazCompanionOrbPhysicsEngine.unfreeze(frozen),
            releaseVxPxPerSec = 800f,
            releaseVyPxPerSec = 600f,
            config = reducedCfg,
        )
        assertFalse(reducedRelease.isMoving)
        assertEquals(0f, reducedRelease.vxPxPerSec, 0.001f)

        // 6. Four-tap orb gesture detector triggers on 4 clean taps and resets on drag
        val detector = FourTapOrbGestureDetector(requiredTaps = 4, maxWindowMs = 1400L)
        assertFalse(detector.recordTap(100L))
        assertFalse(detector.recordTap(300L))
        assertFalse(detector.recordTap(500L, wasDraggedOrLongPressed = true)) // drag resets count
        assertEquals(0, detector.currentTapCount(520L))
        assertFalse(detector.recordTap(600L))
        assertFalse(detector.recordTap(800L))
        assertFalse(detector.recordTap(1000L))
        assertTrue(detector.recordTap(1200L))
    }

    @Test
    fun phase9C_moodIconRegistry_graphicalStates_vitalsGate_andAssetValidator_workCorrectly() {
        // All 8 required graphical mood states exist and have non-blank accessible descriptions
        assertEquals(8, QazMoodState.entries.size)
        QazMoodState.entries.forEach { mood ->
            assertTrue(mood.accessibleDescription.isNotBlank())
        }

        // HP/SP bars are ONLY shown during active Hidden GEMS gameplay states
        assertFalse(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(HiddenGemsState.LOCKED))
        assertFalse(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(HiddenGemsState.AVAILABLE))
        assertFalse(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(HiddenGemsState.COMPLETE))
        assertTrue(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(HiddenGemsState.HOME_BASE))
        assertTrue(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(HiddenGemsState.SHUTTLE_ACTIVE))
        assertTrue(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(HiddenGemsState.RESCUE_MISSION))
        assertTrue(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(HiddenGemsState.PAUSED))

        // Asset validator accepts valid GIF89a and Lottie JSON, and rejects .so / corrupt / oversized assets with fallback
        val validGif = "GIF89a_animated_qaz_payload".toByteArray(Charsets.US_ASCII)
        val gifRes = QazMoodIconRegistry.validateCustomAsset("qaz_pulse.gif", validGif, declaredFrameCount = 16)
        assertTrue(gifRes.valid)
        assertFalse(gifRes.fallbackApplied)
        assertEquals(QazPersonaAssetFormat.ANIMATED_GIF, gifRes.pack.format)

        val validLottie = """{"v":"5.7.4","fr":30,"ip":0,"op":30,"w":256,"h":256,"layers":[]}""".toByteArray(Charsets.UTF_8)
        val lottieRes = QazMoodIconRegistry.validateCustomAsset("qaz_rig.json", validLottie, declaredFrameCount = 30)
        assertTrue(lottieRes.valid)
        assertEquals(QazPersonaAssetFormat.LOTTIE_JSON, lottieRes.pack.format)

        val badExecutable = QazMoodIconRegistry.validateCustomAsset("exploit.so", byteArrayOf(0x7F, 0x45, 0x4C, 0x46))
        assertFalse(badExecutable.valid)
        assertTrue(badExecutable.fallbackApplied)
        assertEquals(QazMoodIconRegistry.defaultFallbackPack().packId, badExecutable.pack.packId)

        val corruptPng = QazMoodIconRegistry.validateCustomAsset("broken.png", "NOT_A_PNG".toByteArray())
        assertFalse(corruptPng.valid)
        assertTrue(corruptPng.fallbackApplied)
    }

    @Test
    fun phase9B_hiddenGemsArcade_preservesRealDesktopShortcuts_andSupportsCaptureRescueAndPersistence() {
        val ctx = appContext()

        // Live DesktopAppEntity records that MUST NOT be mutated by any Hidden GEMS event
        val realShortcuts = listOf(
            DesktopAppEntity(
                appId = "app_terminal",
                name = "GEMSTONE Terminal",
                subtitle = "Rootless Shell",
                category = "SYSTEM",
                iconKey = "terminal",
                launchTarget = "TERMINAL",
                version = "Beta_Version 1.0",
                sizeKb = 512,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 0,
            ),
            DesktopAppEntity(
                appId = "app_files",
                name = "DualFiles Explorer",
                subtitle = "L1-L4 & SAF",
                category = "STORAGE",
                iconKey = "files",
                launchTarget = "FILES",
                version = "Beta_Version 1.0",
                sizeKb = 640,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 1,
            ),
        )
        val realSnapshotBefore = realShortcuts.map { it.copy() }

        // 1. Crowded desktop makes Hidden GEMS AVAILABLE but never auto-launches
        assertFalse(HiddenGemsArcadeEngine.isHiddenGemsEligible(userEnabledFeature = false, occupancyFraction = 0.95f, shortcutCount = 22))
        assertTrue(HiddenGemsArcadeEngine.isHiddenGemsEligible(userEnabledFeature = true, occupancyFraction = 0.85f, shortcutCount = 12))
        assertTrue(HiddenGemsArcadeEngine.isHiddenGemsEligible(userEnabledFeature = true, occupancyFraction = 0.40f, shortcutCount = 19))

        val synced = HiddenGemsArcadeEngine.syncEligibilityWithoutAutoLaunch(
            session = HiddenGemsSession(state = HiddenGemsState.LOCKED),
            userEnabledFeature = true,
            occupancyFraction = 0.88f,
            shortcutCount = 19,
        )
        assertEquals(HiddenGemsState.AVAILABLE, synced.state)

        // 2. Explicit user launch creates decorative GameOnlyAppPlanet objects with "gem_planet_*" IDs
        var session = HiddenGemsArcadeEngine.launchWorkspace(
            currentSession = synced,
            decorativeLabels = realShortcuts.map { it.name },
        )
        assertEquals(HiddenGemsState.SHUTTLE_ACTIVE, session.state)
        assertEquals(2, session.planets.size)
        assertTrue(session.planets.all { it.gameObjectId.startsWith("gem_planet_") })

        // 3. Five-hit capture meter transitions planet to captured on the 5th hit and activates RESCUE_MISSION
        repeat(5) {
            session = HiddenGemsArcadeEngine.stepAlienCaptureStrike(session, targetPlanetId = "gem_planet_1")
        }
        val capturedPlanet = session.planets.first { it.gameObjectId == "gem_planet_1" }
        assertEquals(5, capturedPlanet.captureHits)
        assertTrue(capturedPlanet.captured)
        assertEquals(HiddenGemsState.RESCUE_MISSION, session.state)

        // Verify live DesktopAppEntity list is 100% unchanged even when decorative planet is captured
        assertEquals(realSnapshotBefore, realShortcuts)

        // 4. Firing shuttle pulses defeats alien/boss and rescues the captured decorative planet
        repeat(8) {
            if (session.state != HiddenGemsState.COMPLETE) {
                session = HiddenGemsArcadeEngine.fireShuttlePulse(session, damage = 12)
            }
        }
        assertEquals(HiddenGemsState.COMPLETE, session.state)
        assertTrue(session.bossDefeated)
        assertTrue(session.planets.none { it.captured })
        assertTrue(session.planets.first { it.gameObjectId == "gem_planet_1" }.rescuedCount >= 1)

        // 5. Save, load, and exit to normal desktop
        HiddenGemsArcadeEngine.saveSession(ctx, session).getOrThrow()
        val loaded = HiddenGemsArcadeEngine.loadSession(ctx)
        assertNotNull(loaded)
        assertEquals(HiddenGemsState.COMPLETE, loaded!!.state)

        val exited = HiddenGemsArcadeEngine.exitToNormalDesktop(loaded, isStillEligible = true)
        assertEquals(HiddenGemsState.AVAILABLE, exited.state)
        assertEquals(realSnapshotBefore, realShortcuts)
    }

    @Test
    fun phase9E_bubbleOcarina_playsTouchNotesWithoutMic_andComputesLocalEnvelopeWithZeroStoredAudio() {
        var state = QazBubbleOcarinaState()
        assertFalse("Microphone breath control must be OFF by default", state.breathConfig.microphoneBreathEnabled)
        assertFalse(state.micIndicatorVisible)

        // 1. Touch-only note playing works without microphone permission
        state = QazBubbleOcarinaEngine.triggerTouchNote(state, "hole_c5")
        assertEquals("hole_c5", state.activeHoleId)
        assertTrue(state.activeFrequencyHz > 500f)
        assertEquals(listOf("C5"), state.performedNotesHistory)
        assertEquals(0, state.rawAudioFilesPersistedCount)

        // 2. Octave switch scales frequency cleanly
        state = QazBubbleOcarinaEngine.selectOctave(state, OcarinaOctave.HIGH)
        state = QazBubbleOcarinaEngine.triggerTouchNote(state, "hole_c5")
        assertTrue(state.activeFrequencyHz > 1000f)

        // 3. Opt-in breath envelope computes short-lived intensity and wipes PCM samples in RAM
        state = QazBubbleOcarinaEngine.setMicrophoneBreathControl(
            state = state,
            userOptIn = true,
            permissionGranted = true,
        )
        assertTrue(state.breathConfig.microphoneBreathEnabled)
        assertTrue(state.micIndicatorVisible)

        val pcmBuffer = ShortArray(256) { 12_000 }
        val envelope = QazBubbleOcarinaEngine.computeInMemoryBreathEnvelope(
            pcmBuffer = pcmBuffer,
            config = BreathControlConfig(microphoneBreathEnabled = true),
            previousIntensity = 0f,
        )
        assertTrue("Expected positive breath envelope from active PCM frame", envelope > 0.1f)
        assertTrue("PCM buffer must be zeroed immediately after envelope computation", pcmBuffer.all { it == 0.toShort() })
        assertEquals(0, state.rawAudioFilesPersistedCount)

        // 4. Reserve additions: GEM Ledger & Arrangement Preview
        val preview = QazBetaFeatureReserveCatalog.buildArrangementPreview(
            listOf("GEMSTONE Terminal", "QAZ AI Foundry", "DualFiles Explorer")
        )
        assertTrue(preview.canUndo)
        assertTrue(preview.groupedByCategory.isNotEmpty())
    }

    @Test
    fun phase9_windows11Support_wslPathConversion_snapLayouts_winGetScript_andComposeCard_workCorrectly() {
        val ctx = appContext()

        // 1. Bidirectional Windows 11 <-> WSL2 path translation
        assertEquals(
            "/mnt/c/Users/Operator/Models/qaz-gemstone-3b.gguf",
            com.example.qaz.core.QazWindows11SupportEngine.toWsl2Path("C:\\Users\\Operator\\Models\\qaz-gemstone-3b.gguf"),
        )
        assertEquals(
            "D:\\Workspace\\QAZ\\notes.md",
            com.example.qaz.core.QazWindows11SupportEngine.toWindows11Path("/mnt/d/Workspace/QAZ/notes.md"),
        )

        // 2. Windows 11 Subsystem for Android (WSA) detection & Snap Layout geometry
        assertTrue(
            com.example.qaz.core.QazWindows11SupportEngine.detectWindows11SubsystemEnvironment(
                hardware = "windows_x86_64",
                model = "Subsystem for Android(TM)",
                board = "wsa",
                manufacturer = "Microsoft Corporation",
                supportedAbis = listOf("x86_64", "arm64-v8a"),
            )
        )
        val q3 = com.example.qaz.core.QazWindows11SupportEngine.computeSnapZoneBounds(
            com.example.qaz.core.Win11SnapZoneLayout.QUADRANT_2X2,
            zoneIndex = 3,
        )
        assertEquals(0.5f, q3.xFraction, 0.001f)
        assertEquals(0.5f, q3.yFraction, 0.001f)
        assertEquals(0.5f, q3.widthFraction, 0.001f)
        assertEquals(0.5f, q3.heightFraction, 0.001f)

        // 3. WinGet & PowerShell script generation and config persistence
        val winGetScript = com.example.qaz.core.QazWindows11SupportEngine.generateWinGetAiSetupScript()
        assertTrue(winGetScript.contains("winget install --id Ollama.Ollama"))
        assertTrue(winGetScript.contains("adb reverse tcp:11434 tcp:11434"))

        val savedCfg = com.example.qaz.core.Win11HostBridgeConfig(
            snapLayout = com.example.qaz.core.Win11SnapZoneLayout.THREE_COLUMN_DEV,
            taskbarAlignment = com.example.qaz.core.Win11TaskbarAlignment.CENTERED_FLUENT,
            micaAcrylicBackdropEnabled = true,
        )
        com.example.qaz.core.QazWindows11SupportEngine.saveConfig(ctx, savedCfg).getOrThrow()
        val loadedCfg = com.example.qaz.core.QazWindows11SupportEngine.loadConfig(ctx)
        assertEquals(com.example.qaz.core.Win11SnapZoneLayout.THREE_COLUMN_DEV, loadedCfg.snapLayout)
    }

    @Test
    fun phase9_multiPlatformSupport_hostDetection_adaptiveChrome_crossPathTranslation_andManifestExport_workCorrectly() {
        val ctx = appContext()

        // 1. Host detection identifies ChromeOS / DeX, Windows 11 WSA, and Handheld profiles accurately
        val chromeProfile = com.example.qaz.core.QazMultiPlatformSupportEngine.detectHostProfileFromSignals(
            manufacturer = "Google",
            model = "Chromebook",
            board = "brya",
            hardware = "brya",
            supportedAbis = listOf("x86_64", "arm64-v8a"),
            screenWidthDp = 1280,
            hasHardwareKeyboard = true,
            isChromeOs = true,
        )
        assertEquals(com.example.qaz.core.QazTargetPlatform.CHROMEOS_DEX, chromeProfile.detectedPlatform)
        assertEquals(com.example.qaz.core.QazFormFactorClass.EXPANDED_TABLET_DESKTOP, chromeProfile.formFactor)

        // 2. Adaptive Chrome computes Rail & 3-column workbench on expanded screens or forced desktop mode
        val forcedCfg = com.example.qaz.core.QazMultiPlatformConfig(
            activeTargetPlatform = com.example.qaz.core.QazTargetPlatform.LINUX_DESKTOP,
            autoDetectHostFormFactor = true,
            forceDesktopMultiPane = true,
        )
        val chrome = com.example.qaz.core.QazMultiPlatformSupportEngine.computeAdaptiveChromePolicy(411, forcedCfg)
        assertTrue(chrome.useNavigationRail)
        assertTrue(chrome.useTwoPaneListDetail)
        assertTrue(chrome.useThreeColumnWorkbench)
        assertTrue(chrome.pointerHoverEnabled)

        // 3. Universal 6-platform path translator projects Windows/WSL2/Linux/macOS/Android/Web paths
        val paths = com.example.qaz.core.QazMultiPlatformSupportEngine.translatePathAcrossPlatforms(
            "C:\\Users\\Operator\\QAZ\\notes\\ROADMAP.md"
        )
        assertEquals("/mnt/c/Users/Operator/QAZ/notes/ROADMAP.md", paths.wsl2Path)
        assertEquals("~/qaz-gemstone/Users/Operator/QAZ/notes/ROADMAP.md", paths.linuxHomePath)
        assertEquals("/Users/operator/QAZGemstone/Users/Operator/QAZ/notes/ROADMAP.md", paths.macOsHomePath)
        assertTrue(paths.androidSandboxPath.contains("com.aistudio.qazgemstone.kxmpzq"))

        // 4. Bridge scripts & portable workspace manifest export succeed cleanly
        val macScript = com.example.qaz.core.QazMultiPlatformSupportEngine.generatePlatformBridgeScript(
            com.example.qaz.core.QazTargetPlatform.MACOS_COMPANION
        )
        assertTrue(macScript.contains("brew install android-platform-tools ollama"))

        val manifestFile = com.example.qaz.core.QazMultiPlatformSupportEngine.exportPortableWorkspaceManifest(
            context = ctx,
            config = forcedCfg,
        ).getOrThrow()
        assertTrue(manifestFile.isFile)
        val manifestText = manifestFile.readText(Charsets.UTF_8)
        assertTrue(manifestText.contains("qaz.multiplatform.workspace.v1"))
        assertTrue(manifestText.contains("LINUX_DESKTOP"))
    }

    @Test
    fun phase9_composeCards_renderAboutQazVersionHistory_windows11Card_multiPlatformCard_andInteractiveBetaHub() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    ),
                ) {
                    SettingsAboutQazVersionHistoryCard()
                    com.example.qaz.ui.SettingsWindows11SupportCard()
                    com.example.qaz.ui.SettingsMultiPlatformSupportCard()
                    SettingsPhase9BetaFeatureHubCard(
                        shortcutTitles = listOf("Terminal", "DualFiles", "QAZ Companion", "SkullGems"),
                        reducedMotionEnabled = false,
                        audioEnabled = true,
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("settings_about_qaz_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Active Version: Beta_Version 1.0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_qaz_version_history_toggle").performClick()
        composeTestRule.onNodeWithTag("about_qaz_version_history_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_windows11_support_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("win11_snap_layout_side_by_side_50_50").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("win11_show_winget_script_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("win11_script_preview_box").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_multiplatform_support_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("multiplatform_target_macos_companion").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("multiplatform_generate_script_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("multiplatform_script_output_box").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("multiplatform_export_manifest_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("multiplatform_export_status").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("phase9_mood_icon_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("phase9_orb_freeze_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("hidden_gems_launch_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("hidden_gems_fire_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocarina_bubble_hole_c5").performScrollTo().performClick()
    }

    @Test
    fun phase9_liveHiddenGemsOverlay_rendersShuttleAndInlineOcarina_withoutMutatingShortcuts() {
        var exitedToDesktop = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                com.example.qaz.ui.QazHiddenGemsLiveOverlay(
                    decorativeShortcutLabels = listOf("Terminal", "DualFiles", "QAZ Companion", "SkullGems"),
                    reducedMotion = false,
                    audioEnabled = true,
                    onExitToDesktop = { exitedToDesktop = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("qaz_hidden_gems_live_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_hidden_gems_hud").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_hidden_gems_fire_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("live_hidden_gems_shield_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("live_ocarina_hole_c5").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("live_hidden_gems_exit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(exitedToDesktop)
    }

    @Test
    fun phase9_settingsLiveHooks_andDesktopCompanionOrbMoodPip_workEndToEnd() {
        var launchedOverlay = false
        var appliedScene: com.example.qaz.companion.QazWorkspaceSceneProfile? = null
        var fourTapTriggered = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    ),
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = androidx.compose.ui.Modifier.size(160.dp),
                    ) {
                        com.example.qaz.ui.QazMovableCompanionBubbleArena(
                            locked = false,
                            savedXFrac = 0.5f,
                            savedYFrac = 0.5f,
                            onOpenCompanion = {},
                            onToggleLock = {},
                            onSavePosition = { _, _ -> },
                            onBounceImpact = {},
                            onFourTapHiddenGems = { fourTapTriggered = true },
                            companionMood = QazMoodState.CELEBRATING,
                        )
                    }
                    SettingsPhase9BetaFeatureHubCard(
                        shortcutTitles = listOf("Terminal", "DualFiles"),
                        reducedMotionEnabled = false,
                        audioEnabled = true,
                        onLaunchLiveHiddenGems = { launchedOverlay = true },
                        onApplySceneProfile = { appliedScene = it },
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("qaz_bubble_mood_pip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hidden_gems_launch_live_overlay_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(launchedOverlay)
        composeTestRule.onNodeWithTag("phase9_reserve_additions_card").performScrollTo()
        composeTestRule.onNodeWithTag("phase9_scene_terminal_focus").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.qaz.companion.QazWorkspaceSceneProfile.TERMINAL_FOCUS, appliedScene)
        assertFalse(fourTapTriggered)
    }

    @Test
    fun phase9_ocarinaPcmSynth_respectsQuietModeAndVolume_andTerminalBuiltinsWorkEndToEnd() {
        val ctx = appContext()

        // 1. PCM DSP waveform generation produces non-zero audio scaled by breathIntensity
        val softPcm = com.example.qaz.core.QazAudioEngine.synthesizeOcarinaPcm(
            frequencyHz = 523.25f,
            breathIntensity = 0.25f,
            volume = 0.7f,
        )
        val strongPcm = com.example.qaz.core.QazAudioEngine.synthesizeOcarinaPcm(
            frequencyHz = 523.25f,
            breathIntensity = 0.95f,
            volume = 0.7f,
        )
        assertTrue(softPcm.isNotEmpty() && strongPcm.size == softPcm.size)
        val softRms = com.example.qaz.core.QazAudioEngine.computeRmsNormalized(softPcm)
        val strongRms = com.example.qaz.core.QazAudioEngine.computeRmsNormalized(strongPcm)
        assertTrue("Expected positive RMS for soft ocarina note ($softRms)", softRms > 0.01)
        assertTrue("Stronger breath should increase RMS ($strongRms > $softRms)", strongRms > softRms)

        // 2. Engine gating respects Quiet Mode & Mute
        val audio = com.example.qaz.core.QazAudioEngine(ctx)
        try {
            audio.enabled = true
            audio.quietMode = true
            assertFalse(audio.playOcarinaFrequency(659.25f, 0.85f))
            assertEquals("QUIET_MODE", audio.lastBlockedReason)

            audio.quietMode = false
            assertTrue(audio.playOcarinaFrequency(659.25f, 0.85f))
            assertEquals(null, audio.lastBlockedReason)

            audio.enabled = false
            assertFalse(audio.playOcarinaFrequency(659.25f, 0.85f))
            assertEquals("MUTED", audio.lastBlockedReason)
        } finally {
            audio.shutdown()
        }

        // 3. Registry & Built-ins for qaz-ocarina and qaz-arrange
        assertNotNull(com.example.qaz.terminal.QazCommandRegistry.find("qaz-ocarina"))
        assertNotNull(com.example.qaz.terminal.QazCommandRegistry.find("qaz-arrange"))

        val sampleApps = listOf(
            DesktopAppEntity("app_term", "GEMSTONE Terminal", "Shell", "SYSTEM", "terminal", "TERMINAL", "1.0", 100, true, true, 1),
            DesktopAppEntity("app_files", "DualFiles", "Files", "STORAGE", "files", "FILES", "1.0", 100, true, true, 2),
            DesktopAppEntity("app_ai", "QAZ AI Foundry", "AI", "AI", "ai", "COMPANION", "1.0", 100, true, true, 3),
        )
        val ocarinaOut = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-ocarina e5 high",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = com.example.qaz.core.BridgeStatus(
                optInEnabled = false,
                bridgePaired = false,
                activeIdentity = "rootless",
                detail = "Rootless test",
            ),
            allApps = sampleApps,
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(ocarinaOut.handled)
        assertTrue(ocarinaOut.output.contains("0 raw audio files persisted"))
        assertTrue(ocarinaOut.action is com.example.qaz.viewmodel.BuiltinAction.PlayOcarina)
        assertTrue((ocarinaOut.action as com.example.qaz.viewmodel.BuiltinAction.PlayOcarina).frequencyHz > 1000f)

        val arrangePreviewOut = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-arrange preview",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = com.example.qaz.core.BridgeStatus(
                optInEnabled = false,
                bridgePaired = false,
                activeIdentity = "rootless",
                detail = "Rootless test",
            ),
            allApps = sampleApps,
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(arrangePreviewOut.handled)
        assertTrue(arrangePreviewOut.output.contains("Terminal & Dev"))
        assertTrue(arrangePreviewOut.output.contains("QAZ AI Foundry"))
        assertTrue(arrangePreviewOut.action is com.example.qaz.viewmodel.BuiltinAction.None)

        val arrangeApplyOut = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-arrange apply",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = com.example.qaz.core.BridgeStatus(
                optInEnabled = false,
                bridgePaired = false,
                activeIdentity = "rootless",
                detail = "Rootless test",
            ),
            allApps = sampleApps,
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(
            com.example.qaz.viewmodel.BuiltinAction.ArrangeDesktop("apply"),
            arrangeApplyOut.action,
        )
    }

    @Test
    fun phase9_settingsCard_triggersOcarinaSynth_breathTester_andArrangementPreviewApplyUndo() {
        val playedNotes = mutableListOf<Pair<Float, Float>>()
        var arrangedCount = 0
        var undoCount = 0

        composeTestRule.setContent {
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    ),
                ) {
                    SettingsPhase9BetaFeatureHubCard(
                        shortcutTitles = listOf("Terminal", "DualFiles", "QAZ AI Foundry", "SkullGems"),
                        reducedMotionEnabled = false,
                        audioEnabled = true,
                        onPlayOcarinaTone = { freq, breath -> playedNotes += (freq to breath) },
                        canUndoDesktopArrangement = false,
                        onApplySmartArrangement = { arrangedCount += 1 },
                        onUndoSmartArrangement = { undoCount += 1 },
                    )
                }
            }
        }

        // 1. Tapping E5 hole invokes synth callback cleanly (scroll outer vertical card into view first)
        composeTestRule.onNodeWithTag("phase9_bubble_ocarina_card").performScrollTo()
        composeTestRule.onNodeWithTag("ocarina_bubble_hole_e5").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, playedNotes.size)
        assertEquals(659.25f, playedNotes.first().first, 0.5f)

        // 2. Enabling opt-in Breath Control reveals the RAM breath pulse tester and triggers tone
        composeTestRule.onNodeWithTag("ocarina_breath_opt_in_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("ocarina_breath_test_slider").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocarina_breath_test_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, playedNotes.size)

        // 3. Desktop Arrangement Assistant previews clusters, applies tidy grouping, and invokes Undo
        composeTestRule.onNodeWithTag("phase9_reserve_additions_card").performScrollTo()
        composeTestRule.onNodeWithTag("phase9_arrange_preview_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("phase9_arrange_preview_box").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("phase9_arrange_apply_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, arrangedCount)
        composeTestRule.onNodeWithTag("phase9_arrange_undo_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, undoCount)
    }

    @Test
    fun phase9_viewModel_applySmartArrangementAndUndo_preservesDesktopState() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = com.example.qaz.viewmodel.QazDesktopViewModel(app)

        val deadlineMs = System.currentTimeMillis() + 3_000L
        while (vm.uiState.value.allApps.isEmpty() && System.currentTimeMillis() < deadlineMs) {
            Thread.sleep(25L)
        }
        val beforePinned = vm.uiState.value.allApps.filter { it.isInstalled && it.pinnedToDesktop }
        if (beforePinned.isNotEmpty()) {
            vm.applySmartArrangementByCategory()
            val undoWaitDeadline = System.currentTimeMillis() + 3_000L
            while (vm.uiState.value.desktopUndoEntry == null && System.currentTimeMillis() < undoWaitDeadline) {
                Thread.sleep(25L)
            }
            assertNotNull("Expected Undo snapshot after smart arrangement", vm.uiState.value.desktopUndoEntry)
            vm.undoLastDesktopAction()
            val clearDeadline = System.currentTimeMillis() + 3_000L
            while (vm.uiState.value.desktopUndoEntry != null && System.currentTimeMillis() < clearDeadline) {
                Thread.sleep(25L)
            }
        }
    }

    @Test
    fun phase9_builtinsAndViewModel_wireMoodWin11SnapAndMultiPlatform() {
        val ctx = appContext()
        val bridge = com.example.qaz.core.BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "rootless",
            detail = "Rootless test",
        )
        val x11 = com.example.qaz.engines.X11ServerState()

        assertNotNull(com.example.qaz.terminal.QazCommandRegistry.find("qaz-mood"))

        val moodSet = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-mood celebrating",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(
            com.example.qaz.viewmodel.BuiltinAction.SelectMood(QazMoodState.CELEBRATING),
            moodSet.action,
        )

        val moodClear = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-mood clear",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(
            com.example.qaz.viewmodel.BuiltinAction.SelectMood(null),
            moodClear.action,
        )

        val win11Snap = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-win11 snap 2x2",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(
            com.example.qaz.viewmodel.BuiltinAction.Win11Snap(com.example.qaz.core.Win11SnapZoneLayout.QUADRANT_2X2),
            win11Snap.action,
        )

        val platformOut = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-platform target win11",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(platformOut.action is com.example.qaz.viewmodel.BuiltinAction.UpdateMultiPlatform)
        val platformAction = platformOut.action as com.example.qaz.viewmodel.BuiltinAction.UpdateMultiPlatform
        assertEquals(
            com.example.qaz.core.QazTargetPlatform.WINDOWS_11,
            platformAction.config.activeTargetPlatform,
        )

        val vm = com.example.qaz.viewmodel.QazDesktopViewModel(ApplicationProvider.getApplicationContext())
        vm.selectCompanionMoodOverride(QazMoodState.CELEBRATING)
        assertEquals(QazMoodState.CELEBRATING, vm.uiState.value.activeMoodOverride)
        vm.selectPersonaPack(QazMoodIconRegistry.builtInPacks.last().packId)
        assertEquals(QazMoodIconRegistry.builtInPacks.last().packId, vm.uiState.value.activePersonaPackId)
        vm.updateMultiPlatformConfig(platformAction.config.copy(forceDesktopMultiPane = true))
        assertEquals(
            com.example.qaz.core.QazTargetPlatform.WINDOWS_11,
            vm.uiState.value.multiPlatformConfig.activeTargetPlatform,
        )
        assertTrue(vm.uiState.value.multiPlatformConfig.forceDesktopMultiPane)
        vm.closeHiddenGemsWorkspace()
        assertEquals(null, vm.uiState.value.activeMoodOverride)
    }

    @Test
    fun phase9_settingsCard_moodOverride_personaValidator_and_ocarinaPracticeMelodies() {
        val selectedMoods = mutableListOf<QazMoodState?>()
        val selectedPacks = mutableListOf<String>()
        val playedNotes = mutableListOf<Pair<Float, Float>>()

        composeTestRule.setContent {
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    ),
                ) {
                    SettingsPhase9BetaFeatureHubCard(
                        shortcutTitles = listOf("Terminal", "DualFiles", "QAZ AI Foundry"),
                        reducedMotionEnabled = false,
                        audioEnabled = true,
                        onSelectMood = { selectedMoods += it },
                        onSelectPersonaPack = { selectedPacks += it },
                        onPlayOcarinaTone = { freq, breath -> playedNotes += (freq to breath) },
                    )
                }
            }
        }

        // 1. Companion mood override chip & built-in persona asset validators
        composeTestRule.onNodeWithTag("phase9_mood_icon_card").performScrollTo()
        composeTestRule.onNodeWithTag("phase9_mood_chip_celebrating").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(selectedMoods.contains(QazMoodState.CELEBRATING))

        composeTestRule.onNodeWithTag("phase9_mood_validate_lottie_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("phase9_mood_validation_status").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("phase9_mood_validate_unsafe_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("phase9_mood_validation_status").performScrollTo().assertIsDisplayed()
        assertTrue(selectedPacks.isNotEmpty())

        // 2. Guided Bubble Ocarina practice melody switcher & step cue trigger
        composeTestRule.onNodeWithTag("phase9_bubble_ocarina_card").performScrollTo()
        composeTestRule.onNodeWithTag("ocarina_practice_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocarina_practice_cycle_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("ocarina_practice_demo_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, playedNotes.size)
    }

    @Test
    fun phase9_liveHiddenGemsOverlay_syncsMoodCallbackAndExitsCleanly() {
        val moodUpdates = mutableListOf<QazMoodState?>()
        var exitedCount = 0

        composeTestRule.setContent {
            QazGemstoneTheme {
                com.example.qaz.ui.QazHiddenGemsLiveOverlay(
                    decorativeShortcutLabels = listOf("Terminal", "DualFiles", "SkullGems"),
                    reducedMotion = false,
                    audioEnabled = true,
                    onExitToDesktop = { exitedCount += 1 },
                    onMoodChanged = { moodUpdates += it },
                )
            }
        }

        composeTestRule.onNodeWithTag("live_hidden_gems_shield_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(moodUpdates.contains(QazMoodState.SHIELDED))

        composeTestRule.onNodeWithTag("live_hidden_gems_exit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, exitedCount)
        assertEquals(null, moodUpdates.lastOrNull())
    }

    @Test
    fun phase9_qazSceneAndWin11SnapLayouts_tileWindowsAndSyncViewModelState() {
        val ctx = appContext()
        val bridge = com.example.qaz.core.BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "rootless",
            detail = "Rootless test",
        )
        val x11 = com.example.qaz.engines.X11ServerState()

        assertNotNull(com.example.qaz.terminal.QazCommandRegistry.find("qaz-scene"))

        val listOut = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-scene list",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(listOut.handled && listOut.output.contains("study_sanctuary"))

        val applyOut = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-scene apply study_sanctuary",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(
            com.example.qaz.viewmodel.BuiltinAction.ApplyScene(com.example.qaz.companion.QazWorkspaceSceneProfile.STUDY_SANCTUARY),
            applyOut.action,
        )

        val vm = com.example.qaz.viewmodel.QazDesktopViewModel(ApplicationProvider.getApplicationContext())
        vm.setFreeformModeEnabled(true)
        val freeformDeadline = System.currentTimeMillis() + 3_000L
        while (!vm.uiState.value.preferences.freeformModeEnabled && System.currentTimeMillis() < freeformDeadline) {
            Thread.sleep(25L)
        }
        assertTrue(vm.uiState.value.preferences.freeformModeEnabled)

        vm.openFloatingWindow(com.example.qaz.model.DesktopRoute.TERMINAL)
        vm.openFloatingWindow(com.example.qaz.model.DesktopRoute.FILES)

        vm.updateWin11Config(
            com.example.qaz.core.Win11HostBridgeConfig(
                snapLayout = com.example.qaz.core.Win11SnapZoneLayout.PRIORITY_LEFT_65_35,
            )
        )
        val wins65 = vm.uiState.value.floatingWindows
        assertEquals(2, wins65.size)
        assertTrue(
            "Priority Left 65/35 should make window 0 wider (${wins65[0].widthDp} > ${wins65[1].widthDp})",
            wins65[0].widthDp > wins65[1].widthDp + 100f,
        )

        vm.updateWin11Config(
            com.example.qaz.core.Win11HostBridgeConfig(
                snapLayout = com.example.qaz.core.Win11SnapZoneLayout.SIDE_BY_SIDE_50_50,
            )
        )
        val wins50 = vm.uiState.value.floatingWindows
        assertEquals(wins50[0].widthDp, wins50[1].widthDp, 1f)

        val bouncesBefore = vm.uiState.value.orbWallBounceCount
        vm.playBounceImpactSound(70)
        assertEquals(bouncesBefore + 1, vm.uiState.value.orbWallBounceCount)

        val notesBefore = vm.uiState.value.ocarinaNotesPlayedCount
        val played = vm.playOcarinaNote(523.25f, 0.85f)
        assertTrue(played)
        assertEquals(notesBefore + 1, vm.uiState.value.ocarinaNotesPlayedCount)

        vm.syncHiddenGemsStats(3)
        assertTrue(vm.uiState.value.hiddenGemsRescuedCount >= 3)

        vm.applyWorkspaceSceneProfile(com.example.qaz.companion.QazWorkspaceSceneProfile.STUDY_SANCTUARY)
        assertEquals(
            com.example.qaz.companion.QazWorkspaceSceneProfile.STUDY_SANCTUARY,
            vm.uiState.value.activeSceneProfile,
        )
    }

    @Test
    fun phase9_settingsCards_reflectCrossAppGemLedgerTelemetry_andWin11Callback() {
        val win11Updates = mutableListOf<com.example.qaz.core.Win11HostBridgeConfig>()

        composeTestRule.setContent {
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    ),
                ) {
                    com.example.qaz.ui.SettingsWindows11SupportCard(
                        onConfigChanged = { win11Updates += it },
                    )
                    SettingsPhase9BetaFeatureHubCard(
                        shortcutTitles = listOf("Terminal", "DualFiles", "QAZ AI Foundry"),
                        reducedMotionEnabled = false,
                        audioEnabled = true,
                        activeSceneProfile = com.example.qaz.companion.QazWorkspaceSceneProfile.STUDY_SANCTUARY,
                        totalOrbBounces = 4,
                        totalOcarinaNotes = 6,
                        totalRescuedPlanets = 1,
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("settings_windows11_support_card").performScrollTo()
        composeTestRule.onNodeWithTag("win11_snap_layout_priority_left_65_35").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            com.example.qaz.core.Win11SnapZoneLayout.PRIORITY_LEFT_65_35,
            win11Updates.lastOrNull()?.snapLayout,
        )

        composeTestRule.onNodeWithTag("phase9_reserve_additions_card").performScrollTo()
        composeTestRule.onNodeWithTag("phase9_gem_ledger_summary")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("4/4 milestones unlocked", substring = true)
    }

    @Test
    fun phase9_settingsScreen_rendersAndSelectsAllQazIconPacksAndLayoutPresets() {
        val selectedPacks = mutableListOf<com.example.qaz.model.QazIconPackId>()
        val selectedPresets = mutableListOf<com.example.qaz.model.QazDesktopLayoutPreset>()
        val prefs = com.example.qaz.data.QazUserPreferences(
            qazIconPackId = com.example.qaz.model.QazIconPackId.NEBULA_GLASS_MEDALLION.packId,
            desktopLayoutPreset = com.example.qaz.model.QazDesktopLayoutPreset.GLASS_MEDALLION.name,
        )
        val bridge = com.example.qaz.core.BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "rootless",
            detail = "Test bridge",
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                com.example.qaz.ui.SettingsScreen(
                    preferences = prefs,
                    bridgeStatus = bridge,
                    onSelectWallpaper = {},
                    onSetAudioEnabled = {},
                    onSetAudioVolume = {},
                    onSetFontSize = {},
                    onSetManagedBridge = {},
                    onSelectQazIconPack = { selectedPacks += it },
                    onSelectDesktopLayoutPreset = { selectedPresets += it },
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_icon_packs_card"))
        composeTestRule.onNodeWithTag("settings_icon_packs_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_qaz_icon_pack_validation_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_qaz_icon_pack_preview_strip").assertIsDisplayed()

        com.example.qaz.model.QazIconPackId.entries.forEach { pack ->
            composeTestRule.onNodeWithTag("settings_qaz_icon_pack_${pack.packId}")
                .performScrollTo()
                .performClick()
        }
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_layout_and_boot_card"))
        composeTestRule.onNodeWithTag("settings_layout_preset_neon_canvas")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(com.example.qaz.model.QazIconPackId.entries.toList(), selectedPacks)
        assertEquals(listOf(com.example.qaz.model.QazDesktopLayoutPreset.NEON_CANVAS), selectedPresets)
    }

    @Test
    fun phase9B_hiddenGemsHomeBase_targeting_novaOverdrive_andVictoryReplay_workCorrectly() {
        val labels = listOf("GEMSTONE Terminal", "DualFiles", "QAZ AI Foundry", "SkullGems")
        val docked = HiddenGemsArcadeEngine.enterHomeBase(
            currentSession = HiddenGemsSession(state = HiddenGemsState.AVAILABLE),
            decorativeLabels = labels,
        )
        assertEquals(HiddenGemsState.HOME_BASE, docked.state)
        assertTrue(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(docked.state))
        assertTrue(docked.aliens.isEmpty())

        var session = HiddenGemsArcadeEngine.beginSortieFromHomeBase(docked)
        assertEquals(HiddenGemsState.SHUTTLE_ACTIVE, session.state)
        assertEquals(2, session.aliens.size)

        // Focus second alien + second planet cleanly
        val secondAlien = session.aliens[1].alienId
        val secondPlanet = session.planets[1].gameObjectId
        session = HiddenGemsArcadeEngine.selectTargetAlien(session, secondAlien)
        session = HiddenGemsArcadeEngine.selectTargetPlanet(session, secondPlanet)
        assertEquals(secondAlien, session.selectedAlienId)
        assertEquals(secondPlanet, session.selectedPlanetId)

        // Starlight Nova damages all wave aliens and heals +12 HP
        session = HiddenGemsArcadeEngine.stepAlienCaptureStrike(session, targetPlanetId = secondPlanet)
        val damagedHp = session.hp
        session = HiddenGemsArcadeEngine.activateOverdriveNova(session)
        assertTrue(session.hp >= damagedHp)
        assertTrue(session.totalDefeatedAliens >= 2)
        assertEquals(2, session.wave)

        // Clear remaining waves to Victory, verify vitals gate turns OFF on COMPLETE, then replay
        repeat(10) {
            if (session.state != HiddenGemsState.COMPLETE) {
                session = HiddenGemsArcadeEngine.fireShuttlePulse(session, damage = 12)
            }
        }
        assertEquals(HiddenGemsState.COMPLETE, session.state)
        assertFalse(QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(session.state))

        val replayed = HiddenGemsArcadeEngine.restartMission(session, labels)
        assertEquals(HiddenGemsState.SHUTTLE_ACTIVE, replayed.state)
        assertEquals(1, replayed.wave)
        assertEquals(0, replayed.score)
    }

    @Test
    fun phase9B_liveHiddenGemsOverlay_rendersSectorCanvas_homeBase_nova_andVictoryReplay() {
        val playedTones = mutableListOf<Float>()
        composeTestRule.setContent {
            QazGemstoneTheme {
                com.example.qaz.ui.QazHiddenGemsLiveOverlay(
                    decorativeShortcutLabels = listOf("Terminal", "DualFiles", "AI Foundry", "SkullGems"),
                    reducedMotion = true,
                    audioEnabled = true,
                    onExitToDesktop = {},
                    onPlayOcarinaTone = { freq, _ -> playedTones += freq },
                    activeIconPack = com.example.qaz.model.QazIconPackId.NEON_OUTLINE_GLYPH,
                )
            }
        }

        composeTestRule.onNodeWithTag("live_hidden_gems_sector_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_hidden_gems_vitals_bars").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_planet_target_gem_planet_1").performScrollTo().performClick()

        // Enter Home Base briefing and launch sortie back into active play
        composeTestRule.onNodeWithTag("live_hidden_gems_homebase_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("live_hidden_gems_homebase_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_hidden_gems_start_sortie_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Trigger Starlight Nova and pulses until Victory card appears, then test Play New Sortie
        composeTestRule.onNodeWithTag("live_hidden_gems_nova_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Expected synthesized audio feedback tones", playedTones.isNotEmpty())

        repeat(8) {
            val isComplete = runCatching {
                composeTestRule.onNodeWithTag("live_hidden_gems_victory_card").assertExists()
                true
            }.getOrDefault(false)
            if (!isComplete) {
                composeTestRule.onNodeWithTag("live_hidden_gems_fire_btn").performScrollTo().performClick()
                composeTestRule.waitForIdle()
            }
        }
        composeTestRule.onNodeWithTag("live_hidden_gems_victory_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_hidden_gems_replay_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_hidden_gems_hud").assertTextContains("Wave 1/3", substring = true)
    }

    @Test
    fun phase9E_upgradedOcarinaEngineAndDsp_supportsTimbres_scales_guidedAccuracy_andSymbolicRecorder() {
        // 1. Multi-timbre PCM waveforms are distinct and safely normalized
        val renderedSamples = com.example.qaz.companion.OcarinaTimbre.entries.map { timbre ->
            val pcm = com.example.qaz.core.QazAudioEngine.synthesizeOcarinaPcm(
                frequencyHz = 659.25f,
                breathIntensity = 0.85f,
                volume = 0.7f,
                timbre = timbre,
                durationMs = 240,
                vibratoEnabled = true,
            )
            assertTrue("Expected non-empty PCM for $timbre", pcm.size >= 4000)
            val rms = com.example.qaz.core.QazAudioEngine.computeRmsNormalized(pcm)
            assertTrue("Expected positive RMS for $timbre ($rms)", rms > 0.04)
            pcm.toList()
        }
        assertTrue(renderedSamples[0] != renderedSamples[1])
        assertTrue(renderedSamples[1] != renderedSamples[2])
        assertTrue(renderedSamples[2] != renderedSamples[3])

        // 2. Scale expansion (6-hole pentatonic + 8-hole Ionian + 8-hole Dorian)
        assertEquals(6, QazBubbleOcarinaEngine.holesForScale(com.example.qaz.companion.OcarinaScaleMode.PENTATONIC_CELESTIAL).size)
        val ionian = QazBubbleOcarinaEngine.holesForScale(com.example.qaz.companion.OcarinaScaleMode.MAJOR_IONIAN)
        assertEquals(8, ionian.size)
        assertTrue(ionian.any { it.holeId == "hole_f5" } && ionian.any { it.holeId == "hole_b5" })
        val dorian = QazBubbleOcarinaEngine.holesForScale(com.example.qaz.companion.OcarinaScaleMode.DORIAN_MYSTIC)
        assertEquals(8, dorian.size)
        assertTrue(dorian.any { it.holeId == "hole_d6" })

        // 3. Guided song completion & symbolic phrase recorder (zero raw audio persistence)
        var state = QazBubbleOcarinaState()
        state = QazBubbleOcarinaEngine.selectTimbre(state, com.example.qaz.companion.OcarinaTimbre.STARLIGHT_CHIME)
        state = QazBubbleOcarinaEngine.togglePhraseRecording(state)
        assertTrue(state.isRecordingPhrase)

        // Complete "Nebula Dawn Cadence": C5 -> E5 -> G5 -> A5 -> G5
        listOf("hole_c5", "hole_e5", "hole_g5", "hole_a5", "hole_g5").forEach { holeId ->
            state = QazBubbleOcarinaEngine.triggerTouchNote(state, holeId)
        }
        assertEquals(1, state.practiceCompletedCount)
        assertEquals(100, state.practiceAccuracyPercent)
        assertEquals(5, state.recordedNotes.size)
        assertEquals(0, state.rawAudioFilesPersistedCount)

        state = QazBubbleOcarinaEngine.clearRecordedPhrase(state)
        assertTrue(state.recordedNotes.isEmpty())
        assertFalse(state.isRecordingPhrase)
    }

    @Test
    fun phase9E_ocarinaTerminalCommand_openStudio_andTimbreNotePlayback() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val bridge = com.example.qaz.core.BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "rootless",
            detail = "Test bridge",
        )
        val openOutcome = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-ocarina open",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Embedded SH",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(openOutcome.handled)
        assertTrue(openOutcome.action is com.example.qaz.viewmodel.BuiltinAction.OpenBubbleOcarina)

        val crystalOutcome = com.example.qaz.viewmodel.QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-ocarina d6 high crystal",
            activeTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Embedded SH",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(crystalOutcome.handled)
        val playAction = crystalOutcome.action as com.example.qaz.viewmodel.BuiltinAction.PlayOcarina
        assertEquals(com.example.qaz.companion.OcarinaTimbre.CRYSTAL_GLASS, playAction.timbre)
        assertTrue(playAction.frequencyHz > 2000f)

        val vm = com.example.qaz.viewmodel.QazDesktopViewModel(ApplicationProvider.getApplicationContext())
        vm.openBubbleOcarinaStudio()
        assertTrue(vm.uiState.value.bubbleOcarinaOpen)
        vm.playOcarinaNote(
            frequencyHz = 880f,
            breathIntensity = 0.8f,
            timbre = com.example.qaz.companion.OcarinaTimbre.NEBULA_SYNTH,
            durationMs = 280,
            vibratoEnabled = true,
        )
        vm.closeBubbleOcarinaStudio()
        assertFalse(vm.uiState.value.bubbleOcarinaOpen)
    }

    @Test
    fun phase9E_bubbleOcarinaStudioOverlay_vesselCanvas_timbres_scales_tutor_andRecorder() {
        val played = mutableListOf<Triple<Float, com.example.qaz.companion.OcarinaTimbre, Int>>()
        var closed = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                com.example.qaz.ui.QazBubbleOcarinaOverlay(
                    reducedMotion = true,
                    audioEnabled = true,
                    activeIconPack = com.example.qaz.model.QazIconPackId.NEBULA_GLASS_MEDALLION,
                    onPlayOcarinaTone = { freq, _, timbre, dur, _ ->
                        played += Triple(freq, timbre, dur)
                    },
                    onClose = { closed = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("qaz_bubble_ocarina_studio_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_ocarina_chamber_canvas").assertIsDisplayed()

        // Switch timbre and scale to Ionian 8-hole, then verify F5 hole plays
        composeTestRule.onNodeWithTag("studio_ocarina_timbre_crystal_glass").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("studio_ocarina_scale_major_ionian").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("studio_ocarina_hole_hole_f5").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(played.any { it.second == com.example.qaz.companion.OcarinaTimbre.CRYSTAL_GLASS })

        // Start symbolic phrase recording and fire guided cue
        composeTestRule.onNodeWithTag("studio_ocarina_record_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("studio_ocarina_play_cue_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("studio_ocarina_record_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_ocarina_recorded_stream").assertTextContains("C5", substring = true)

        // Toggle opt-in breath meter & pulse breath
        composeTestRule.onNodeWithTag("studio_ocarina_breath_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("studio_ocarina_mic_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_ocarina_pulse_breath_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Close Studio cleanly
        composeTestRule.onNodeWithTag("studio_ocarina_close_btn").performClick()
        assertTrue(closed)
    }

    @Test
    fun phase9E_settingsOcarinaCard_launchesStudioOverlayCallback() {
        var studioOpened = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    ),
                ) {
                    SettingsPhase9BetaFeatureHubCard(
                        shortcutTitles = listOf("Terminal", "DualFiles", "QAZ AI Foundry"),
                        reducedMotionEnabled = false,
                        audioEnabled = true,
                        onOpenOcarinaStudio = { studioOpened = true },
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("ocarina_open_studio_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(studioOpened)
    }

    @Test
    fun qPhase_q0_versionTruth_atomicAuditPersistenceFailure_andErrorRecorderHardening() {
        val ctx = appContext()
        BetaVersionAuditLogger.clearAuditLogsForTest(ctx)

        // 1. Normal audit includes applicationId and displayBetaVersion in JSONL (Q0.007)
        val okRecord = BetaVersionAuditLogger.runStartupAudit(ctx, forceWrite = true)
        assertEquals(BetaVersionAuditStatus.MATCH, okRecord.status)
        assertEquals("com.aistudio.qazgemstone.kxmpzq", okRecord.applicationId)
        assertEquals("Beta_Version 1.0", okRecord.displayBetaVersion)
        val jsonLine = okRecord.toJsonLine()
        assertTrue(jsonLine.contains("\"applicationId\":\"com.aistudio.qazgemstone.kxmpzq\""))
        assertTrue(jsonLine.contains("\"displayBetaVersion\":\"Beta_Version 1.0\""))

        // 2. Deliberately unwritable storage fixture produces AUDIT_ERROR and lastPersistenceError (Q0.008, Q0.010)
        val auditDir = BetaVersionAuditLogger.auditDir(ctx)
        auditDir.deleteRecursively()
        // Create a regular file at the directory path so mkdirs() / file creation inside it fails deterministically
        auditDir.writeText("blocker_file_not_a_directory", Charsets.UTF_8)
        try {
            val failedAudit = BetaVersionAuditLogger.runStartupAudit(ctx, forceWrite = true)
            assertEquals(BetaVersionAuditStatus.AUDIT_ERROR, failedAudit.status)
            assertTrue(failedAudit.reason.contains("audit_persistence_failed"))
            assertNotNull(BetaVersionAuditLogger.lastPersistenceError)

            val markerResult = BetaVersionAuditLogger.writeLastSeenMarker(
                context = ctx,
                versionName = "1.0",
                versionCode = 1L,
                buildType = "debug",
                lastStatus = "MATCH",
            )
            assertTrue("Expected writeLastSeenMarker to report failure on unwritable target", markerResult.isFailure)
        } finally {
            auditDir.delete()
            BetaVersionAuditLogger.clearAuditLogsForTest(ctx)
        }

        // 3. QazCrashAndErrorRecorder returns false when durable persistence fails (Q0.009) and rethrows CancellationException (Q0.011)
        val blockerParent = File(ctx.cacheDir, "unwritable_diag_blocker.tmp").apply {
            deleteRecursively()
            writeText("not_a_dir", Charsets.UTF_8)
        }
        try {
            val badTarget = File(blockerParent, "error_events.json")
            val persisted = com.example.qaz.core.QazCrashAndErrorRecorder.recordConsentedError(
                context = ctx,
                consentGranted = true,
                component = "Q0Test",
                throwable = IllegalStateException("Disk write failure fixture"),
                targetFileOverride = badTarget,
            )
            assertFalse("recordConsentedError must return false when durable persistence fails", persisted)
        } finally {
            blockerParent.delete()
        }

        var cancellationRethrown = false
        try {
            com.example.qaz.core.QazCrashAndErrorRecorder.recordConsentedError(
                context = ctx,
                consentGranted = true,
                component = "Q0CancelTest",
                throwable = kotlinx.coroutines.CancellationException("Coroutine cancelled"),
            )
        } catch (_: kotlinx.coroutines.CancellationException) {
            cancellationRethrown = true
        }
        assertTrue("CancellationException must always be rethrown (Q0.011)", cancellationRethrown)
    }

    @Test
    fun qPhase_q1_q2_maturityScale_platformHonesty_andCpuContainerTelemetry() {
        val ctx = appContext()

        // 1. Q1.013 11-level capability maturity scale & Q2.014 6-term platform support status
        assertEquals(11, com.example.qaz.core.QazCapabilityMaturityLevel.entries.size)
        assertEquals(6, com.example.qaz.core.QazPlatformSupportStatus.entries.size)

        val androidTarget = com.example.qaz.core.QazTargetPlatform.ANDROID_MOBILE
        assertEquals(com.example.qaz.core.QazPlatformSupportStatus.SUPPORTED, androidTarget.supportStatus)
        assertEquals(com.example.qaz.core.QazCapabilityMaturityLevel.PACKAGED, androidTarget.maturityLevel)

        val winTarget = com.example.qaz.core.QazTargetPlatform.WINDOWS_11
        assertEquals(com.example.qaz.core.QazPlatformSupportStatus.NOT_BUILT, winTarget.supportStatus)
        assertTrue(winTarget.honestyDisclosure.contains("March 5, 2025"))
        assertTrue(winTarget.honestyDisclosure.contains("NOT a Windows installer"))

        val webTarget = com.example.qaz.core.QazTargetPlatform.WEB_PWA
        assertEquals(com.example.qaz.core.QazPlatformSupportStatus.NOT_BUILT, webTarget.supportStatus)
        assertTrue(webTarget.honestyDisclosure.contains("native POSIX PTY"))

        // 2. CPU delta sampler & 4-tier container usage probe
        var fakeCpuMs = 1000L
        var fakeWallMs = 5000L
        val sampler = com.example.qaz.telemetry.AndroidDeviceProbe.CpuDeltaSampler(
            cpuTimeProvider = { fakeCpuMs },
            wallClockProvider = { fakeWallMs },
            coreCountProvider = { 4 },
            threadCountProvider = { 18 },
            loadAvgProvider = { 1.25f },
        )
        val firstSample = sampler.sample()
        assertEquals(null, firstSample.processCpuPercent)
        assertEquals(4, firstSample.cpuCores)
        assertEquals(18, firstSample.activeThreadCount)

        fakeCpuMs = 1400L // +400ms CPU across 1000ms wall on 4 cores -> 10.0%
        fakeWallMs = 6000L
        val secondSample = sampler.sample()
        assertNotNull(secondSample.processCpuPercent)
        assertEquals(10.0f, secondSample.processCpuPercent ?: 0f, 0.2f)
        assertEquals("10.0%", com.example.qaz.telemetry.TelemetryFormatters.formatCpuPercent(secondSample.processCpuPercent))

        com.example.qaz.core.QazTerminalHome.prepare(ctx)
        val usages = com.example.qaz.telemetry.QazEnvironmentProbe.readContainerUsages(
            context = ctx,
            activeTabCountsByTier = mapOf(com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL to 2),
            focusedTier = com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertEquals(4, usages.size)
        val tier2 = usages.first { it.tier == com.example.qaz.model.IsolationTier.TIER_2_TERMINAL_SHELL }
        assertTrue(tier2.isFocusedTier)
        assertEquals(2, tier2.activePtyCount)
        assertTrue(tier2.statusSummary.contains("2 PTY"))
    }
}
