package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.QazCompanionResponder
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.power.PowerPolicy
import com.example.qaz.power.PowerProfile
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.NetworkConnectivityProbe
import com.example.qaz.telemetry.NetworkConnectivitySnapshot
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.ui.DeviceHudExpandedPanel
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.qaz.viewmodel.TerminalTabUiState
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
import java.net.ServerSocket

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class Phase62ConnectivityTerminalAiTest {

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
    fun networkConnectivityProbeAndTcpLoopback() {
        val server = ServerSocket(0)
        try {
            val openPort = server.localPort
            assertTrue(
                "probeTcpLoopbackPort should detect active localhost socket",
                NetworkConnectivityProbe.probeTcpLoopbackPort(openPort, timeoutMs = 250),
            )
            val snap = NetworkConnectivityProbe.read(context, localLlmPort = openPort)
            assertEquals(openPort, snap.loopbackLlmPort)
            assertTrue(snap.loopbackLlmOpen)
            assertTrue(snap.transportLabel.isNotBlank())
        } finally {
            server.close()
        }
        assertFalse(
            "Closed localhost port should report false",
            NetworkConnectivityProbe.probeTcpLoopbackPort(1, timeoutMs = 80),
        )
    }

    @Test
    fun deviceHudShowsNetworkTab() {
        val sampleSnapshot = DeviceSnapshot(
            capturedAtMs = 1000L,
            power = PowerThermalMetrics(
                batteryPercent = 82,
                chargingState = ChargingState.DISCHARGING,
                thermalState = ThermalState.NONE,
            ),
            connectivity = NetworkConnectivitySnapshot(
                hasActiveNetwork = true,
                transportLabel = "Wi-Fi",
                validated = true,
                unmetered = true,
                interfaceName = "wlan0",
                dnsServers = listOf("1.1.1.1"),
                ipv4Addresses = listOf("192.168.1.20/24"),
                downstreamKbps = 120_000,
                upstreamKbps = 40_000,
                loopbackLlmPort = 11434,
                loopbackLlmOpen = false,
            ),
        )
        composeTestRule.setContent {
            QazGemstoneTheme {
                DeviceHudExpandedPanel(
                    snapshot = sampleSnapshot,
                    powerPolicy = PowerPolicy.forProfile(PowerProfile.BALANCED),
                    onRefresh = {},
                    onOpenPowerManager = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("hud_tab_network").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("hud_card_network").assertExists()
    }

    @Test
    fun terminalNewBuiltinsConnectivityStatsAndFileTools() {
        val x11 = X11ServerState(displayId = ":0", port = 6000, serverRunning = true)
        val bridge = ManagedBridgeAdapter.inspectStatus(false)
        val snap = DeviceSnapshot(
            power = PowerThermalMetrics(batteryPercent = 76, thermalState = ThermalState.NONE),
            memory = MemoryMetrics(deviceAvailableBytes = 2L * 1024L * 1024L * 1024L),
            connectivity = NetworkConnectivitySnapshot(
                hasActiveNetwork = true,
                transportLabel = "Wi-Fi",
                validated = true,
                unmetered = true,
                interfaceName = "wlan0",
                dnsServers = listOf("8.8.8.8"),
                loopbackLlmPort = 11434,
                loopbackLlmOpen = true,
            ),
        )

        val statOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-stat",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            deviceSnapshot = snap,
        )
        assertTrue(statOut.handled)
        assertTrue(statOut.output.contains("INTEGRATION AWARENESS SNAPSHOT"))
        assertTrue(statOut.output.contains("Wi-Fi"))

        val netOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-net",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            deviceSnapshot = snap,
        )
        assertTrue(netOut.handled)
        assertTrue(netOut.output.contains("wlan0"))
        assertTrue(netOut.output.contains("OPEN"))

        val grepOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "grep WORKFLOW",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(grepOut.handled)
        assertTrue(grepOut.output.contains("notes/WORKFLOW.md"))

        val wcOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "wc notes/WORKFLOW.md",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(wcOut.handled)
        assertTrue(wcOut.output.contains("lines="))

        val headOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "head -n 2 notes/WORKFLOW.md",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(headOut.handled)
        assertTrue(headOut.output.contains("Developer Workspace"))

        val hexOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "hexdump notes/WORKFLOW.md",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(hexOut.handled)
        assertTrue(hexOut.output.contains("00000000:"))

        val pingOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-ping 127.0.0.1:11434",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(pingOut.handled)
        assertEquals(BuiltinAction.PingHost("127.0.0.1:11434"), pingOut.action)

        val unsafeCurl = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-curl javascript:alert(1)",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(unsafeCurl.handled)
        assertEquals(BuiltinAction.None, unsafeCurl.action)
        assertTrue(unsafeCurl.output.contains("invalid or unsafe URL"))

        val starterOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-llm starter",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(starterOut.handled)
        assertEquals(BuiltinAction.InstallStarterPersona, starterOut.action)
    }

    @Test
    fun offlineLlmStarterPersonaDiscoveryQuantAndAwareness() {
        assertEquals("Q4_K_M", LocalLlmBridge.detectQuantizationTag("llama-3.2-3b-Q4_K_M.gguf"))
        assertEquals("FP16", LocalLlmBridge.detectQuantizationTag("qwen-coder-f16.gguf"))

        val starterOutcome = QazCompanionCoordinator.installStarterJsonPersona(
            context = context,
            currentState = QazCompanionUiState(),
        )
        assertTrue(starterOutcome.success)
        assertNotNull(starterOutcome.nextCompanionState.loadedManifest)
        val discovered = LocalLlmBridge.discoverWorkspaceModels(context)
        assertTrue(discovered.any { it.contains("qaz_persona_starter.json") })

        val wsImport = LocalLlmBridge.importFromWorkspaceFile(context, discovered.first())
        assertTrue(wsImport.isSuccess)
        assertTrue(wsImport.getOrThrow().isValidHeader)

        val liveSnap = DeviceSnapshot(
            power = PowerThermalMetrics(
                batteryPercent = 91,
                chargingState = ChargingState.CHARGING,
                thermalState = ThermalState.NONE,
            ),
            memory = MemoryMetrics(deviceAvailableBytes = 3L * 1024L * 1024L * 1024L),
            connectivity = NetworkConnectivitySnapshot(
                hasActiveNetwork = true,
                transportLabel = "Wi-Fi",
                validated = true,
                unmetered = true,
                interfaceName = "wlan0",
                dnsServers = listOf("1.1.1.1"),
                downstreamKbps = 80_000,
                loopbackLlmPort = 11434,
                loopbackLlmOpen = true,
            ),
        )
        val (netReply, _) = QazCompanionResponder.reply(
            prompt = "Check network connectivity",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            manifest = starterOutcome.nextCompanionState.loadedManifest,
            ptyCount = 2,
            mountedCount = 1,
            trackTitle = null,
            deviceSnapshot = liveSnap,
        )
        assertTrue(netReply.contains("Wi-Fi"))
        assertTrue(netReply.contains("OPEN on :11434"))

        val (statusReply, _) = QazCompanionResponder.reply(
            prompt = "Show system status",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            manifest = starterOutcome.nextCompanionState.loadedManifest,
            ptyCount = 2,
            mountedCount = 1,
            trackTitle = null,
            deviceSnapshot = liveSnap,
        )
        assertTrue(statusReply.contains("91%"))
        assertTrue(statusReply.contains("Nominal"))
    }

    @Test
    fun terminalUiSearchBarAndToolDrawerCompose() {
        val commandsSent = mutableListOf<String>()
        val tab = TerminalTabUiState(
            sessionId = "t1",
            title = "Shell 1",
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            workingDirectory = "",
            statusLine = "READY",
            engineLabel = "Rootless SH",
            transcript = "QAZ PTY READY\nL2 Shell initialized\nWi-Fi validated on wlan0",
        )
        composeTestRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(tab),
                    activeTabId = "t1",
                    fontSizeSp = 13,
                    onCreateTab = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onRestartTab = {},
                    onSwitchTier = {},
                    onSendCommand = { cmd, _ -> commandsSent += cmd },
                    onSendControl = { _, _ -> },
                    onSendTabKey = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("terminal_search_toggle").performClick()
        composeTestRule.onNodeWithTag("terminal_search_input").performTextInput("wlan0")
        composeTestRule.onNodeWithTag("terminal_search_count").assertTextContains("1 hit(s)")

        composeTestRule.onNodeWithTag("terminal_tools_drawer_toggle").performClick()
        composeTestRule.onNodeWithTag("terminal_tools_drawer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_qaz_net").performClick()
        assertEquals(listOf("qaz-net"), commandsSent)
    }

    @Test
    fun companionUiAwarenessAndBridgeControlsCompose() {
        var awarenessToggled = false
        var scanned = false
        var starterCreated = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = QazCompanionUiState(
                        discoveredWorkspaceModels = listOf("tier3-dev-workflow/projects/qaz_persona_starter.json"),
                    ),
                    onToggleSystemAwareness = { awarenessToggled = true },
                    onScanWorkspaceModels = { scanned = true },
                    onCreateStarterPersona = { starterCreated = true },
                )
            }
        }
        composeTestRule.onNodeWithTag("companion_awareness_toggle").performClick()
        composeTestRule.onNodeWithTag("companion_scan_models_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("companion_starter_persona_btn").performScrollTo().performClick()

        assertTrue(awarenessToggled)
        assertTrue(scanned)
        assertTrue(starterCreated)
    }
}
