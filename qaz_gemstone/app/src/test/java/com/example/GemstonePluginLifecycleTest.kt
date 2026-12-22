package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.qaz.core.GemstonePlugin
import com.example.qaz.core.GemstonePluginContext
import com.example.qaz.core.GemstonePluginExecutionRequest
import com.example.qaz.core.GemstonePluginExecutionResult
import com.example.qaz.core.GemstonePluginLifecycleResult
import com.example.qaz.core.GemstonePluginLifecycleState
import com.example.qaz.core.GemstonePluginRegistry
import com.example.qaz.core.GemstonePluginSourceOrigin
import com.example.qaz.core.PluginManager
import com.example.qaz.core.TelemetryBeaconGemstonePlugin
import com.example.qaz.core.ThermalGuardGemstonePlugin
import com.example.qaz.data.QazDatabase
import com.example.qaz.model.IsolationTier
import com.example.qaz.ui.PluginManagerScreen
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GemstonePluginLifecycleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `custom GemstonePlugin implementation honors onLoad onExecute and onUnload lifecycle`() {
        val customPlugin = object : GemstonePlugin {
            override val pluginId: String = "plg_custom_test_hook"
            override val displayName: String = "Custom Test Hook"
            private var loaded = false

            override fun onLoad(context: GemstonePluginContext): GemstonePluginLifecycleResult {
                loaded = true
                return GemstonePluginLifecycleResult(
                    pluginId = pluginId,
                    success = true,
                    state = GemstonePluginLifecycleState.LOADED,
                    message = "Loaded in ${context.activeTier.shortTitle}",
                )
            }

            override fun onUnload(context: GemstonePluginContext): GemstonePluginLifecycleResult {
                loaded = false
                return GemstonePluginLifecycleResult(
                    pluginId = pluginId,
                    success = true,
                    state = GemstonePluginLifecycleState.UNLOADED,
                    message = "Unloaded cleanly",
                )
            }

            override fun onExecute(request: GemstonePluginExecutionRequest): GemstonePluginExecutionResult {
                if (!loaded) {
                    return GemstonePluginExecutionResult(
                        pluginId = pluginId,
                        command = request.command,
                        success = false,
                        output = "Not loaded",
                    )
                }
                return GemstonePluginExecutionResult(
                    pluginId = pluginId,
                    command = request.command,
                    success = true,
                    output = "Executed ${request.command} with ${request.args["target"] ?: "none"}",
                )
            }
        }

        try {
            val regRes = GemstonePluginRegistry.registerPlugin(customPlugin, autoLoad = false)
            assertTrue(regRes.success)
            assertEquals(GemstonePluginLifecycleState.UNLOADED, GemstonePluginRegistry.lifecycleStateOf(customPlugin.pluginId))

            val blockedExec = customPlugin.onExecute("probe", mapOf("target" to "tier2"))
            assertFalse(blockedExec.success)

            val loadRes = customPlugin.onLoad()
            assertTrue(loadRes.success)
            assertEquals(GemstonePluginLifecycleState.LOADED, loadRes.state)

            val execRes = customPlugin.onExecute("probe", mapOf("target" to "tier2"))
            assertTrue(execRes.success)
            assertEquals("Executed probe with tier2", execRes.output)

            val unloadRes = customPlugin.onUnload()
            assertTrue(unloadRes.success)
            assertEquals(GemstonePluginLifecycleState.UNLOADED, unloadRes.state)
        } finally {
            GemstonePluginRegistry.unregisterPlugin(customPlugin.pluginId)
        }
    }

    @Test
    fun `built-in declarative GemstonePlugins enforce lifecycle state and reject Dynamic Code Loading`() {
        GemstonePluginRegistry.registerBuiltInPlugins()
        val builtInIds = listOf(
            "plg_audio_hud",
            "plg_ansi_prompt",
            "plg_x11_loopback",
            "plg_vim_syntax",
            "plg_saf_automount",
        )

        for (id in builtInIds) {
            val plugin = GemstonePluginRegistry.getPlugin(id)
            assertNotNull("Expected built-in GemstonePlugin for $id", plugin)

            // Reject Dynamic Code Loading context
            val dclLoad = GemstonePluginRegistry.loadPlugin(
                pluginId = id,
                context = GemstonePluginContext(allowDynamicCodeLoading = true),
            )
            assertFalse(dclLoad.success)
            assertEquals(GemstonePluginLifecycleState.ERROR, dclLoad.state)

            // Valid declarative load
            val validLoad = GemstonePluginRegistry.loadPlugin(
                pluginId = id,
                context = GemstonePluginContext(activeTier = IsolationTier.TIER_2_TERMINAL_SHELL),
            )
            assertTrue(validLoad.success)
            assertEquals(GemstonePluginLifecycleState.LOADED, validLoad.state)

            // Execute while loaded
            val execResult = GemstonePluginRegistry.executePlugin(id)
            assertTrue("Expected execution of $id to succeed while LOADED", execResult.success)
            assertTrue(execResult.output.isNotBlank())

            // Unload and verify execution is blocked while unloaded
            val unloadRes = GemstonePluginRegistry.unloadPlugin(id)
            assertTrue(unloadRes.success)
            assertEquals(GemstonePluginLifecycleState.UNLOADED, unloadRes.state)

            val unloadedExec = GemstonePluginRegistry.executePlugin(id)
            assertFalse("Execution while UNLOADED must fail cleanly", unloadedExec.success)

            // Restore to LOADED state
            GemstonePluginRegistry.loadPlugin(id)
        }
    }

    @Test
    fun `PluginManager supports dynamic runtime loading of in-APK GemstonePlugin classes and declarative descriptors`() {
        val manager = PluginManager(includeBuiltInPlugins = false)
        assertTrue(manager.allPlugins().isEmpty())

        // 1. Dynamic runtime loading by class name via signed in-APK ClassLoader
        val telemetryLoad = manager.loadByClassName(
            className = TelemetryBeaconGemstonePlugin::class.java.name,
            autoLoad = true,
            context = GemstonePluginContext(activeTier = IsolationTier.TIER_3_DEV_WORKFLOW),
        )
        assertTrue(telemetryLoad.isSuccess)
        val telemetryPlugin = telemetryLoad.getOrThrow()
        assertEquals("plg_telemetry_beacon", telemetryPlugin.pluginId)
        assertEquals(GemstonePluginLifecycleState.LOADED, manager.lifecycleStateOf("plg_telemetry_beacon"))
        assertEquals(GemstonePluginSourceOrigin.IN_APK_CLASS_LOADER, manager.originOf("plg_telemetry_beacon"))

        val beaconExec = manager.execute(
            pluginId = "plg_telemetry_beacon",
            command = "telemetry.beacon.emit",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertTrue(beaconExec.success)
        assertTrue(beaconExec.output.contains("L3 · Dev Workflow"))

        // 2. Register class directly and test reload / unloadAll / loadAll
        val thermalReg = manager.registerClass(
            pluginClass = ThermalGuardGemstonePlugin::class.java,
            autoLoad = false,
        )
        assertTrue(thermalReg.isSuccess)
        assertEquals(GemstonePluginLifecycleState.UNLOADED, manager.lifecycleStateOf("plg_thermal_guard"))

        val reloadRes = manager.reload("plg_thermal_guard")
        assertTrue(reloadRes.success)
        assertEquals(GemstonePluginLifecycleState.LOADED, reloadRes.state)

        // 3. Dynamic runtime loading of a declarative JSON descriptor
        val jsonDescriptor = """
            {
                "pluginId": "plg_runtime_inspector",
                "displayName": "Runtime Diagnostic Inspector",
                "version": "1.2.0",
                "capabilityScope": "Diagnostics",
                "description": "Declarative runtime diagnostic hook.",
                "defaultCommand": "diag.inspect",
                "responseTemplate": "Inspector {pluginId} ran {command} in {tier}"
            }
        """.trimIndent()
        val declRes = manager.loadDeclarativeDescriptor(jsonDescriptor, autoLoad = true)
        assertTrue(declRes.isSuccess)
        assertEquals(GemstonePluginSourceOrigin.DECLARATIVE_DESCRIPTOR, manager.originOf("plg_runtime_inspector"))

        val declExec = manager.execute(
            pluginId = "plg_runtime_inspector",
            command = "diag.inspect",
            activeTier = IsolationTier.TIER_4_PYTHON_STORAGE,
        )
        assertTrue(declExec.success)
        assertEquals("Inspector plg_runtime_inspector ran diag.inspect in L4 · Python & Storage", declExec.output)

        // 4. Reject prohibited external .dex / .jar / .so / URL / untrusted packages
        assertTrue(manager.loadByClassName("/sdcard/Download/plugin.dex").isFailure)
        assertTrue(manager.loadByClassName("https://example.com/evil.jar").isFailure)
        assertTrue(manager.loadByClassName("libexternal.so").isFailure)
        assertTrue(manager.loadByClassName("org.untrusted.ExternalPlugin").isFailure)
        assertTrue(
            manager.loadDeclarativeDescriptor(
                """{"pluginId":"plg_bad_dcl","dynamicCodeLoading":true}""",
            ).isFailure,
        )

        // 5. unloadAll, loadAll, and unregister
        manager.unloadAll()
        assertTrue(manager.allSnapshots().all { it.state == GemstonePluginLifecycleState.UNLOADED })
        manager.loadAll()
        assertTrue(manager.allSnapshots().all { it.state == GemstonePluginLifecycleState.LOADED })

        val removed = manager.unregister("plg_runtime_inspector")
        assertNotNull(removed)
        assertNull(manager.getPlugin("plg_runtime_inspector"))
    }

    @Test
    fun `PluginManagerScreen renders GemstonePlugin lifecycle badge executes hook and dynamically loads class`() {
        val defaultPlugins = QazDatabase.defaultPlugins()
        var execResult by mutableStateOf<GemstonePluginExecutionResult?>(null)
        var loadedClassName by mutableStateOf<String?>(null)

        composeTestRule.setContent {
            MaterialTheme {
                PluginManagerScreen(
                    plugins = defaultPlugins,
                    onTogglePlugin = { _, _ -> },
                    onExecutePlugin = { pluginId ->
                        GemstonePluginRegistry.loadPlugin(pluginId)
                        execResult = GemstonePluginRegistry.executePlugin(pluginId)
                    },
                    lastExecutionResult = execResult,
                    onLoadPluginByClassName = { cls -> loadedClassName = cls },
                )
            }
        }

        composeTestRule.onNodeWithTag("plugin_lifecycle_badge_plg_audio_hud").assertIsDisplayed()
        composeTestRule.onNodeWithTag("plugin_runtime_loader_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("plugin_load_class_btn").performClick()
        composeTestRule.runOnIdle {
            assertEquals(TelemetryBeaconGemstonePlugin::class.java.name, loadedClassName)
        }

        composeTestRule.onNodeWithTag("plugin_execute_plg_audio_hud").performClick()
        composeTestRule.runOnIdle {
            assertNotNull(execResult)
            assertEquals("plg_audio_hud", execResult?.pluginId)
            assertTrue(execResult?.success == true)
        }
        composeTestRule.onNodeWithTag("plugin_execution_result_banner").assertIsDisplayed()
    }
}
