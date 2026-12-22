package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazThermalBatteryThrottle
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazBootRecoveryManager
import com.example.qaz.core.QazDiagnosticsBundleExporter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.QazWirelessDebugPolicy
import com.example.qaz.core.QazWorkspaceSnapshotAndMirrorEngine
import com.example.qaz.core.WirelessDebugAuthorization
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.power.PowerPolicy
import com.example.qaz.power.PowerProfile
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceIdentityInfo
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.DisplayMetricsSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.NetworkConnectivitySnapshot
import com.example.qaz.telemetry.OsRuntimeInfo
import com.example.qaz.telemetry.PowerSource
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.QazHealthSnapshot
import com.example.qaz.telemetry.StorageMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.ui.DeviceHudExpandedPanel
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase03DeviceAcceptanceReadinessTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun phase03_hudExportButton_andDiagnosticsBundle_captureFullA53Profile() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)

        val snapshot = DeviceSnapshot(
            capturedAtMs = 1_765_000_000_000L,
            device = DeviceIdentityInfo(
                manufacturer = "samsung",
                model = "SM-A536U",
                brand = "samsung",
                device = "a53x",
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                cpuCores = 8,
            ),
            os = OsRuntimeInfo(
                androidRelease = "15",
                sdkInt = 35,
                qazVersionName = BuildConfig.VERSION_NAME,
            ),
            memory = MemoryMetrics(
                deviceTotalBytes = 6L * 1024L * 1024L * 1024L,
                deviceAvailableBytes = 2500L * 1024L * 1024L,
                isLowMemory = false,
                appPssKb = 142_000,
            ),
            power = PowerThermalMetrics(
                batteryPercent = 78,
                chargingState = ChargingState.CHARGING,
                powerSource = PowerSource.USB,
                batteryHealthLabel = "Good",
                temperatureTenthsC = 324,
                batterySaverEnabled = false,
                thermalState = ThermalState.LIGHT,
                thermalReason = "Light thermal headroom",
            ),
            storage = StorageMetrics(
                internalAppVolumeTotalBytes = 128L * 1024L * 1024L * 1024L,
                internalAppVolumeAvailableBytes = 42L * 1024L * 1024L * 1024L,
                qazHomeBytes = 256L * 1024L,
                safMountCount = 1,
                safActiveGrantCount = 1,
            ),
            display = DisplayMetricsSnapshot(
                defaultWidthPx = 1080,
                defaultHeightPx = 2400,
                defaultDensityDpi = 450,
                defaultRefreshRateHz = 120f,
                orientationLabel = "Portrait",
                externalDisplayCount = 0,
            ),
            connectivity = NetworkConnectivitySnapshot(
                hasActiveNetwork = false,
                transportLabel = "Offline",
                validated = false,
            ),
            health = QazHealthSnapshot(
                nativePtyLoaded = false,
                ptyBackendLabel = "QAZ Rootless SH Bridge",
                roomDbHealthy = true,
                workspaceDirsIntact = true,
                x11ServerRunning = false,
            ),
        )

        var exportClicks = 0
        composeRule.setContent {
            QazGemstoneTheme {
                DeviceHudExpandedPanel(
                    snapshot = snapshot,
                    powerPolicy = PowerPolicy.forProfile(PowerProfile.BALANCED),
                    onRefresh = {},
                    onOpenPowerManager = {},
                    onDismiss = {},
                    onExportReport = { exportClicks += 1 },
                    exportStatusMessage = "Saved report to Tier 3/diagnostics/qaz_diagnostics_1.json",
                )
            }
        }

        composeRule.onNodeWithTag("hud_export_report_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, exportClicks)
        composeRule.onNodeWithTag("hud_export_status_banner").assertIsDisplayed()

        val relPath = QazDiagnosticsBundleExporter.exportBundle(
            context = ctx,
            preferences = QazUserPreferences(offlineOnlyMode = true),
            deviceSnapshot = snapshot,
            ptyCount = 1,
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            x11Running = false,
            activeModelSummary = "smollm2-360m-instruct-q8_0.gguf",
            allApps = emptyList(),
            plugins = emptyList(),
        ).getOrThrow()

        val exportedFile = File(QazTerminalHome.tierDir(ctx, IsolationTier.TIER_3_DEV_WORKFLOW), relPath)
        assertTrue(exportedFile.isFile)
        val json = JSONObject(exportedFile.readText(Charsets.UTF_8))

        assertEquals(BuildConfig.VERSION_NAME, json.getString("versionName"))
        assertEquals(BuildConfig.VERSION_CODE, json.getInt("versionCode"))
        assertFalse(json.getBoolean("chatTranscriptsIncluded"))
        assertFalse(json.getBoolean("modelWeightsIncluded"))

        val dev = json.getJSONObject("device")
        assertEquals("arm64-v8a", dev.getString("primaryAbi"))
        assertEquals(8, dev.getInt("cpuCores"))
        assertTrue(dev.getJSONArray("supportedAbis").length() >= 2)
        assertEquals(2500L * 1024L * 1024L, dev.getLong("ramFreeBytes"))

        val storage = json.getJSONObject("storage")
        assertEquals(42L * 1024L * 1024L * 1024L, storage.getLong("internalVolumeAvailableBytes"))
        assertEquals(1, storage.getInt("safActiveGrantCount"))

        val display = json.getJSONObject("display")
        assertEquals(1080, display.getInt("widthPx"))
        assertEquals(2400, display.getInt("heightPx"))
        assertEquals(120.0, display.getDouble("refreshRateHz"), 0.1)
        assertEquals("Portrait", display.getString("orientation"))

        val power = json.getJSONObject("power")
        assertEquals(78, power.getInt("batteryPercent"))
        assertEquals("Light", power.getString("thermalState"))
        assertEquals(1, power.getInt("thermalSeverityRank"))

        val health = json.getJSONObject("health")
        assertTrue(health.getBoolean("roomDbHealthy"))
        assertTrue(health.getBoolean("workspaceDirsIntact"))
    }

    @Test
    fun phase03_workspaceSnapshot_andPatchBundles_recordCurrentVersionName() = runBlocking {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)
        val db = Room.inMemoryDatabaseBuilder(ctx, QazDatabase::class.java).allowMainThreadQueries().build()
        try {
            QazDatabase.seedDefaultsIfEmpty(db)
            val snapZip = File(ctx.cacheDir, "phase03_v17_snapshot.zip")
            QazWorkspaceSnapshotAndMirrorEngine.createWorkspaceSnapshot(
                context = ctx,
                db = db,
                prefs = QazUserPreferences(),
                includeWorkspaceFiles = false,
                outputFile = snapZip,
            ).getOrThrow()

            val preview = QazWorkspaceSnapshotAndMirrorEngine.preflightWorkspaceSnapshot(snapZip)
            assertTrue("Snapshot preflight errors: ${preview.errors}", preview.valid)
            assertEquals(BuildConfig.VERSION_NAME, preview.appVersion)
            assertEquals(QazDatabase.SCHEMA_VERSION, preview.roomSchemaVersion)

            val patchFile = QazLanguageAndWorkbenchEngine.exportPatchBundle(ctx, "Phase 03 check", "")
            val patchJson = JSONObject(patchFile.readText(Charsets.UTF_8))
            assertEquals(BuildConfig.VERSION_NAME, patchJson.getString("targetVersion"))
        } finally {
            db.close()
        }
    }

    @Test
    fun phase03_safRevocation_thermalThrottle_bootRecovery_andOfflineBoundary() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)

        // 040: SAF access revocation returns SAF_EXPIRED safely without touching files
        val safManifest = OfflineLlmManifest(
            fileName = "smollm2-360m-instruct-q8_0.gguf",
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = 386_000_000L,
            sha256 = "a".repeat(64),
            isValidHeader = true,
            statusDetail = "GGUF v3 verified",
            importedAtMs = 1_765_000_000_000L,
            safUri = "content://com.android.externalstorage.documents/document/primary%3Amodels%2Fsmollm2.gguf",
        )
        val safCheck = OfflineModelInspector.verifyManifestAccess(ctx, safManifest)
        assertFalse(safCheck.readable)
        assertEquals("SAF_EXPIRED", safCheck.sourceKind)

        // 043: Thermal response throttles under SEVERE heat unless override is explicitly enabled
        val hotSnapshot = DeviceSnapshot(
            power = PowerThermalMetrics(
                batteryPercent = 45,
                chargingState = ChargingState.DISCHARGING,
                thermalState = ThermalState.SEVERE,
            ),
        )
        val baseConfig = QazInferenceConfig(threads = 6, maxTokens = 512, contextLength = 4096)
        val throttled = QazThermalBatteryThrottle.resolve(baseConfig, hotSnapshot, userOverrideEnabled = false)
        assertTrue(throttled.isThrottled)
        assertTrue(throttled.effectiveConfig.threads <= 2)
        assertTrue(throttled.effectiveConfig.maxTokens <= 128)
        assertTrue(throttled.effectiveConfig.contextLength <= 1024)

        val overridden = QazThermalBatteryThrottle.resolve(baseConfig, hotSnapshot, userOverrideEnabled = true)
        assertFalse(overridden.isThrottled)
        assertTrue(overridden.overrideActive)

        // 037: Boot recovery crash marker clears cleanly (no sticky boot overlay loop)
        QazBootRecoveryManager.recordSimulatedCrashDrill(ctx, "Phase 03 boot recovery drill")
        assertNotNull(QazBootRecoveryManager.loadPendingCrash(ctx))
        assertTrue(QazBootRecoveryManager.clearPendingCrash(ctx))
        assertNull(QazBootRecoveryManager.loadPendingCrash(ctx))

        // 046: Strict Offline-Only blocks remote commands while allowing 127.0.0.1 loopback
        assertTrue(
            QazWirelessDebugPolicy.isRemoteTerminalNetworkBlocked(
                offlineOnlyMode = true,
                auth = WirelessDebugAuthorization(),
            ),
        )
        assertTrue(QazWirelessDebugPolicy.isLoopbackTarget("http://127.0.0.1:8080"))
        assertFalse(QazWirelessDebugPolicy.isLoopbackTarget("https://example.com"))
    }
}
