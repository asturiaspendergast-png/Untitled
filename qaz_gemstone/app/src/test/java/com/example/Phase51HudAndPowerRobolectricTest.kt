package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.power.PowerPolicy
import com.example.qaz.power.PowerProfile
import com.example.qaz.telemetry.DeviceIdentityInfo
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.DisplayMetricsSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.OsRuntimeInfo
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.QazHealthSnapshot
import com.example.qaz.telemetry.StorageMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.ui.DeviceHudExpandedPanel
import com.example.qaz.ui.DeviceHudPill
import com.example.qaz.ui.PowerManagerScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase51HudAndPowerRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: QazDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
        db = Room.inMemoryDatabaseBuilder(context, QazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomSeedsPowerManagerAppWithoutChangingSchemaVersion() = runBlocking {
        QazDatabase.seedDefaultsIfEmpty(db)
        val apps = db.desktopAppDao().getAllOnce()
        val powerApp = apps.firstOrNull { it.appId == "sys_power" }
        assertTrue(powerApp != null)
        assertEquals(DesktopRoute.POWER_MANAGER.name, powerApp!!.launchTarget)
        assertEquals("power", powerApp.iconKey)
        assertTrue(powerApp.pinnedToDesktop)
    }

    @Test
    fun powerProfilePersistsViaQazPreferencesRepository() = runBlocking {
        val repo = QazPreferencesRepository(context)
        repo.setPowerProfile(PowerProfile.LOW_RESOURCE.name)
        val prefs = repo.preferences.first()
        assertEquals(PowerProfile.LOW_RESOURCE.name, prefs.powerProfile)
    }

    @Test
    fun terminalBuiltinRoutesPowerCommandToPowerManager() {
        val outcome = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-power",
            activeTier = IsolationTier.TIER_1_SANDBOX_ROOT,
            engineLabel = "QAZ Rootless SH Bridge",
            x11State = X11ServerState(),
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(outcome.handled)
        assertEquals(BuiltinAction.LaunchRoute(DesktopRoute.POWER_MANAGER), outcome.action)
    }

    @Test
    fun hudPillExpandsAllSevenDiagnosticCategoriesAndRendersUnavailableHonestly() {
        val unavailableSnapshot = DeviceSnapshot(
            capturedAtMs = 1_700_000_000_000L,
            device = DeviceIdentityInfo(manufacturer = "Google", model = "Pixel Test", cpuCores = 8, supportedAbis = listOf("arm64-v8a")),
            os = OsRuntimeInfo(androidRelease = "16", sdkInt = 36, kernelVersionRaw = "6.1.0-android", qazPtyBackend = "QAZ Rootless SH Bridge"),
            memory = MemoryMetrics(deviceTotalBytes = null, deviceAvailableBytes = null, memoryReason = "Unavailable in test"),
            power = PowerThermalMetrics(
                batteryPercent = null,
                batteryReason = "Unavailable (battery capacity not reported by platform)",
                thermalState = ThermalState.UNSUPPORTED,
                thermalReason = "Unsupported (requires Android 10+ API 29)",
            ),
            storage = StorageMetrics(internalAppVolumeTotalBytes = 64_000_000_000L, internalAppVolumeAvailableBytes = 32_000_000_000L),
            display = DisplayMetricsSnapshot(defaultWidthPx = 1080, defaultHeightPx = 2400, defaultDensityDpi = 420),
            health = QazHealthSnapshot(ptyBackendLabel = "QAZ Rootless SH Bridge", roomDbHealthy = true, roomHealthDetail = "Room SQLite open (schema v1)", workspaceDirsIntact = true),
        )

        var expanded by mutableStateOf(false)
        composeTestRule.setContent {
            QazGemstoneTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    DeviceHudPill(
                        snapshot = unavailableSnapshot,
                        powerPolicy = PowerPolicy.forProfile(PowerProfile.EFFICIENCY),
                        expanded = expanded,
                        onToggleExpand = { expanded = !expanded },
                    )
                    if (expanded) {
                        DeviceHudExpandedPanel(
                            snapshot = unavailableSnapshot,
                            powerPolicy = PowerPolicy.forProfile(PowerProfile.EFFICIENCY),
                            onRefresh = {},
                            onOpenPowerManager = {},
                            onDismiss = { expanded = false },
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("device_hud_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("BAT N/A · ECO", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("device_hud_pill").performClick()
        composeTestRule.waitForIdle()
        assertTrue(expanded)
        composeTestRule.onNodeWithTag("device_hud_expanded_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_card_device").assertExists()
        composeTestRule.onNodeWithText("Pixel Test", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("hud_tab_os").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hud_card_os").assertExists()
        composeTestRule.onNodeWithText("6.1.0-android", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("hud_tab_memory").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hud_card_memory").assertExists()
        composeTestRule.onNodeWithText("Unavailable in test", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("hud_tab_power").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hud_card_power").assertExists()
        composeTestRule.onNodeWithText("Unavailable (battery capacity not reported by platform)", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("hud_tab_storage").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hud_card_storage").assertExists()

        composeTestRule.onNodeWithTag("hud_tab_display").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hud_card_display").assertExists()

        composeTestRule.onNodeWithTag("hud_tab_health").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hud_card_health").assertExists()

        composeTestRule.onNodeWithTag("hud_close_btn").performClick()
        composeTestRule.waitForIdle()
        assertFalse(expanded)
    }

    @Test
    fun powerManagerScreenRendersProfilesAndDisclosesOsLimits() {
        var selectedProfile by mutableStateOf(PowerProfile.BALANCED)
        val snap = DeviceSnapshot(
            capturedAtMs = 1_700_000_000_000L,
            power = PowerThermalMetrics(batteryPercent = 82, thermalState = ThermalState.NONE),
            memory = MemoryMetrics(deviceTotalBytes = 8_000_000_000L, deviceAvailableBytes = 4_000_000_000L, appPssKb = 64 * 1024),
            storage = StorageMetrics(internalAppVolumeTotalBytes = 64_000_000_000L, internalAppVolumeAvailableBytes = 32_000_000_000L),
            health = QazHealthSnapshot(ptyBackendLabel = "QAZ Rootless SH Bridge"),
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                PowerManagerScreen(
                    snapshot = snap,
                    powerPolicy = PowerPolicy.forProfile(selectedProfile),
                    recommendations = emptyList(),
                    activePtyCount = 1,
                    openFloatingWindowCount = 1,
                    isMediaPlaying = false,
                    isX11Running = true,
                    onSelectProfile = { selectedProfile = it },
                    onExecuteAction = {},
                    onTrimScrollback = {},
                    onPauseMedia = {},
                    onStopX11 = {},
                    onRefreshTelemetry = {},
                    onOpenHud = {},
                    onOpenAndroidPowerSettings = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("power_manager_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("power_manager_screen").performScrollToNode(hasTestTag("power_profile_selector"))
        composeTestRule.onNodeWithTag("power_profile_efficiency").performClick()
        composeTestRule.waitForIdle()
        assertEquals(PowerProfile.EFFICIENCY, selectedProfile)

        composeTestRule.onNodeWithTag("power_manager_screen").performScrollToNode(hasTestTag("power_os_limits_card"))
        composeTestRule.onNodeWithTag("power_os_limits_card").assertIsDisplayed()
    }
}
