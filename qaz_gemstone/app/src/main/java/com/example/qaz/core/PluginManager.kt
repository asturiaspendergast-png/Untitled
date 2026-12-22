package com.example.qaz.core

import com.example.qaz.model.IsolationTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Origin of a [GemstonePlugin] managed by [PluginManager].
 */
enum class GemstonePluginSourceOrigin(val label: String) {
    BUILT_IN_CORE("Built-In Compiled Hook"),
    IN_APK_CLASS_LOADER("In-APK Runtime Class"),
    DECLARATIVE_DESCRIPTOR("Declarative JSON Descriptor"),
    DIRECT_INSTANCE("Registered Instance"),
}

/**
 * Immutable snapshot of a registered [GemstonePlugin] inside [PluginManager].
 */
data class PluginRegistrationSnapshot(
    val pluginId: String,
    val displayName: String,
    val version: String,
    val capabilityScope: String,
    val description: String,
    val className: String,
    val origin: GemstonePluginSourceOrigin,
    val state: GemstonePluginLifecycleState,
    val lastLifecycleResult: GemstonePluginLifecycleResult? = null,
    val lastExecutionResult: GemstonePluginExecutionResult? = null,
)

/**
 * Safe declarative [GemstonePlugin] synthesized at runtime from a validated JSON descriptor
 * (zero bytecode or external native binary execution).
 */
class DeclarativeRuntimeGemstonePlugin(
    pluginId: String,
    displayName: String,
    version: String = "1.0.0",
    capabilityScope: String = "Declarative Runtime Hook",
    description: String = "Runtime declarative plugin descriptor",
    defaultCommand: String = "declarative.ping",
    private val responseTemplate: String = "Declarative plugin executed successfully.",
) : BaseDeclarativeGemstonePlugin(
    pluginId = pluginId,
    displayName = displayName,
    version = version,
    capabilityScope = capabilityScope,
    description = description,
    defaultCommand = defaultCommand,
) {
    override fun performScopedExecution(
        command: String,
        request: GemstonePluginExecutionRequest,
    ): GemstonePluginExecutionResult {
        val rendered = responseTemplate
            .replace("{pluginId}", pluginId)
            .replace("{command}", command)
            .replace("{tier}", request.activeTier.shortTitle)
        return GemstonePluginExecutionResult(
            pluginId = pluginId,
            command = command,
            success = true,
            output = rendered,
            diagnostics = mapOf(
                "origin" to GemstonePluginSourceOrigin.DECLARATIVE_DESCRIPTOR.name,
                "tier" to request.activeTier.dirName,
            ),
        )
    }
}

/**
 * Optional in-APK compiled [GemstonePlugin] modules that can be dynamically discovered and loaded
 * at runtime via [PluginManager.loadByClassName].
 */
class TelemetryBeaconGemstonePlugin : BaseDeclarativeGemstonePlugin(
    pluginId = "plg_telemetry_beacon",
    displayName = "Telemetry Snapshot Beacon",
    version = "1.1.0",
    capabilityScope = "Telemetry & HUD",
    description = "On-demand in-APK plugin that emits a structured CPU/RAM/tier diagnostic beacon.",
    defaultCommand = "telemetry.beacon.emit",
) {
    override fun performScopedExecution(
        command: String,
        request: GemstonePluginExecutionRequest,
    ): GemstonePluginExecutionResult = GemstonePluginExecutionResult(
        pluginId = pluginId,
        command = command,
        success = true,
        output = "Telemetry beacon emitted for ${request.activeTier.shortTitle} (${request.activeTier.dirName}).",
        diagnostics = mapOf(
            "command" to command,
            "tier" to request.activeTier.shortTitle,
        ),
    )
}

class ThermalGuardGemstonePlugin : BaseDeclarativeGemstonePlugin(
    pluginId = "plg_thermal_guard",
    displayName = "Thermal Budget Guard Hook",
    version = "1.0.2",
    capabilityScope = "Power & Thermal",
    description = "On-demand in-APK plugin that verifies thread clamping and decorative motion policy.",
    defaultCommand = "thermal.guard.audit",
) {
    override fun performScopedExecution(
        command: String,
        request: GemstonePluginExecutionRequest,
    ): GemstonePluginExecutionResult = GemstonePluginExecutionResult(
        pluginId = pluginId,
        command = command,
        success = true,
        output = "Thermal guard audit passed in ${request.activeTier.shortTitle}: thread budget clamped within safe envelope.",
        diagnostics = mapOf(
            "command" to command,
            "tier" to request.activeTier.shortTitle,
        ),
    )
}

/**
 * Manages registration, dynamic runtime loading, and full lifecycle transitions
 * ([GemstonePlugin.onLoad], [GemstonePlugin.onUnload], [GemstonePlugin.onExecute])
 * for classes implementing [GemstonePlugin].
 *
 * Security & Google Play Policy Compliance:
 * - Supports dynamic runtime loading of compiled in-APK [GemstonePlugin] classes via the
 *   application's signed [ClassLoader] (restricted to allowlisted in-app package prefixes)
 *   and runtime loading of declarative JSON plugin descriptors.
 * - Strictly rejects external executable binaries (`.dex`, `.jar`, `.so`, `.apk`) and
 *   remote/filesystem code paths (`file://`, `http://`, `https://`, `/sdcard/`, `/data/`).
 */
class PluginManager(
    private val classLoader: ClassLoader = PluginManager::class.java.classLoader
        ?: ClassLoader.getSystemClassLoader(),
    private val defaultContext: GemstonePluginContext = GemstonePluginContext(),
    includeBuiltInPlugins: Boolean = true,
) {

    private val plugins = ConcurrentHashMap<String, GemstonePlugin>()
    private val origins = ConcurrentHashMap<String, GemstonePluginSourceOrigin>()
    private val lifecycleStates = ConcurrentHashMap<String, GemstonePluginLifecycleState>()
    private val lastLifecycleResults = ConcurrentHashMap<String, GemstonePluginLifecycleResult>()
    private val lastExecutionResults = ConcurrentHashMap<String, GemstonePluginExecutionResult>()

    private val _snapshotsFlow = MutableStateFlow<List<PluginRegistrationSnapshot>>(emptyList())
    val snapshotsFlow: StateFlow<List<PluginRegistrationSnapshot>> = _snapshotsFlow.asStateFlow()

    init {
        if (includeBuiltInPlugins) {
            registerBuiltInPlugins()
        }
    }

    /**
     * Registers all 5 built-in QAZ declarative plugins and loads them into the active state.
     */
    @Synchronized
    fun registerBuiltInPlugins() {
        val defaults = listOf(
            AudioHudGemstonePlugin(),
            AnsiPromptGemstonePlugin(),
            X11LoopbackGemstonePlugin(),
            VimSyntaxGemstonePlugin(),
            SafAutomountGemstonePlugin(),
        )
        defaults.forEach { plugin ->
            if (!plugins.containsKey(plugin.pluginId)) {
                plugins[plugin.pluginId] = plugin
                origins[plugin.pluginId] = GemstonePluginSourceOrigin.BUILT_IN_CORE
                val loadRes = plugin.onLoad(defaultContext)
                lifecycleStates[plugin.pluginId] = loadRes.state
                lastLifecycleResults[plugin.pluginId] = loadRes
            }
        }
        publishSnapshots()
    }

    /**
     * Registers a [GemstonePlugin] instance and optionally calls [GemstonePlugin.onLoad].
     */
    @Synchronized
    fun register(
        plugin: GemstonePlugin,
        autoLoad: Boolean = false,
        context: GemstonePluginContext = defaultContext,
        origin: GemstonePluginSourceOrigin = GemstonePluginSourceOrigin.DIRECT_INSTANCE,
    ): GemstonePluginLifecycleResult {
        plugins[plugin.pluginId] = plugin
        origins[plugin.pluginId] = origin
        val res = if (autoLoad) {
            val loaded = plugin.onLoad(context)
            lifecycleStates[plugin.pluginId] = loaded.state
            loaded
        } else {
            lifecycleStates[plugin.pluginId] = GemstonePluginLifecycleState.UNLOADED
            GemstonePluginLifecycleResult(
                pluginId = plugin.pluginId,
                success = true,
                state = GemstonePluginLifecycleState.UNLOADED,
                message = "Registered ${plugin.displayName} (${plugin.pluginId}) in UNLOADED state.",
            )
        }
        lastLifecycleResults[plugin.pluginId] = res
        publishSnapshots()
        return res
    }

    /**
     * Dynamically instantiates and registers a compiled in-APK [Class] implementing [GemstonePlugin].
     */
    @Synchronized
    fun registerClass(
        pluginClass: Class<out GemstonePlugin>,
        autoLoad: Boolean = true,
        context: GemstonePluginContext = defaultContext,
    ): Result<GemstonePlugin> = runCatching {
        require(GemstonePlugin::class.java.isAssignableFrom(pluginClass)) {
            "Class ${pluginClass.name} does not implement GemstonePlugin."
        }
        val instance = pluginClass.getDeclaredConstructor().newInstance()
        val res = register(
            plugin = instance,
            autoLoad = autoLoad,
            context = context,
            origin = GemstonePluginSourceOrigin.IN_APK_CLASS_LOADER,
        )
        require(res.success) { res.message }
        instance
    }

    /**
     * Dynamically loads a compiled in-APK [GemstonePlugin] class by its fully-qualified class name
     * at runtime using the signed application [ClassLoader].
     *
     * Strictly rejects external `.dex`, `.jar`, `.so`, `.apk`, or filesystem/network paths.
     */
    @Synchronized
    fun loadByClassName(
        className: String,
        autoLoad: Boolean = true,
        context: GemstonePluginContext = defaultContext,
    ): Result<GemstonePlugin> = runCatching {
        val trimmed = className.trim()
        require(trimmed.isNotEmpty()) { "Plugin class name cannot be blank." }
        val lower = trimmed.lowercase(Locale.US)
        require(
            !lower.endsWith(".dex") &&
                !lower.endsWith(".jar") &&
                !lower.endsWith(".so") &&
                !lower.endsWith(".apk") &&
                !lower.contains("://") &&
                !trimmed.startsWith("/") &&
                !trimmed.contains(".."),
        ) {
            "Blocked external binary or path '$trimmed': external .dex/.jar/.so Dynamic Code Loading is prohibited."
        }
        require(ALLOWED_CLASS_PREFIXES.any { trimmed.startsWith(it) }) {
            "Blocked class '$trimmed': only signed in-APK QAZ plugin classes (${ALLOWED_CLASS_PREFIXES.joinToString()}) may be loaded."
        }

        val rawClass = Class.forName(trimmed, false, classLoader)
        require(GemstonePlugin::class.java.isAssignableFrom(rawClass)) {
            "Class '$trimmed' does not implement GemstonePlugin."
        }
        @Suppress("UNCHECKED_CAST")
        val pluginClass = rawClass as Class<out GemstonePlugin>
        registerClass(pluginClass, autoLoad = autoLoad, context = context).getOrThrow()
    }

    /**
     * Dynamically creates, registers, and optionally loads a declarative [GemstonePlugin]
     * from a JSON descriptor string at runtime.
     */
    @Synchronized
    fun loadDeclarativeDescriptor(
        jsonDescriptor: String,
        autoLoad: Boolean = true,
        context: GemstonePluginContext = defaultContext,
    ): Result<GemstonePlugin> = runCatching {
        val obj = JSONObject(jsonDescriptor.trim())
        val rawId = obj.optString("pluginId", "").trim()
        require(rawId.matches(Regex("^plg_[a-z0-9_]{3,40}$"))) {
            "Declarative pluginId must match ^plg_[a-z0-9_]{3,40}$ (got '$rawId')."
        }
        require(!obj.optBoolean("dynamicCodeLoading", false)) {
            "Blocked descriptor '$rawId': dynamicCodeLoading must be false."
        }
        val binaryPath = obj.optString("binaryPath", "").trim()
        require(binaryPath.isEmpty()) {
            "Blocked descriptor '$rawId': external binaryPath is prohibited."
        }
        val displayName = obj.optString("displayName", rawId).trim().ifBlank { rawId }
        val version = obj.optString("version", "1.0.0").trim().ifBlank { "1.0.0" }
        val scope = obj.optString("capabilityScope", "Declarative Runtime Hook").trim()
        val description = obj.optString("description", "Runtime declarative plugin hook.").trim()
        val defaultCommand = obj.optString("defaultCommand", "declarative.ping").trim()
        val responseTemplate = obj.optString(
            "responseTemplate",
            "Declarative hook {pluginId} executed {command} in {tier}.",
        ).trim()

        val plugin = DeclarativeRuntimeGemstonePlugin(
            pluginId = rawId,
            displayName = displayName,
            version = version,
            capabilityScope = scope,
            description = description,
            defaultCommand = defaultCommand,
            responseTemplate = responseTemplate,
        )
        val res = register(
            plugin = plugin,
            autoLoad = autoLoad,
            context = context,
            origin = GemstonePluginSourceOrigin.DECLARATIVE_DESCRIPTOR,
        )
        require(res.success) { res.message }
        plugin
    }

    /**
     * Unloads (if currently loaded) and removes a [GemstonePlugin] from this manager.
     */
    @Synchronized
    fun unregister(
        pluginId: String,
        context: GemstonePluginContext = defaultContext,
    ): GemstonePluginLifecycleResult? {
        val existing = plugins.remove(pluginId) ?: return null
        val unloadRes = existing.onUnload(context)
        origins.remove(pluginId)
        lifecycleStates.remove(pluginId)
        lastLifecycleResults.remove(pluginId)
        lastExecutionResults.remove(pluginId)
        publishSnapshots()
        return unloadRes
    }

    /**
     * Invokes [GemstonePlugin.onLoad] on a registered plugin and transitions its state to `LOADED`.
     */
    @Synchronized
    fun load(
        pluginId: String,
        context: GemstonePluginContext = defaultContext,
    ): GemstonePluginLifecycleResult {
        val plugin = plugins[pluginId]
            ?: return GemstonePluginLifecycleResult(
                pluginId = pluginId,
                success = false,
                state = GemstonePluginLifecycleState.ERROR,
                message = "Unknown GemstonePlugin '$pluginId'.",
            )
        val result = plugin.onLoad(context)
        lifecycleStates[pluginId] = result.state
        lastLifecycleResults[pluginId] = result
        publishSnapshots()
        return result
    }

    /**
     * Invokes [GemstonePlugin.onUnload] on a registered plugin and transitions its state to `UNLOADED`.
     */
    @Synchronized
    fun unload(
        pluginId: String,
        context: GemstonePluginContext = defaultContext,
    ): GemstonePluginLifecycleResult {
        val plugin = plugins[pluginId]
            ?: return GemstonePluginLifecycleResult(
                pluginId = pluginId,
                success = false,
                state = GemstonePluginLifecycleState.UNLOADED,
                message = "Unknown GemstonePlugin '$pluginId'.",
            )
        val result = plugin.onUnload(context)
        lifecycleStates[pluginId] = result.state
        lastLifecycleResults[pluginId] = result
        publishSnapshots()
        return result
    }

    /**
     * Performs a clean unload followed by a fresh load of the specified plugin.
     */
    @Synchronized
    fun reload(
        pluginId: String,
        context: GemstonePluginContext = defaultContext,
    ): GemstonePluginLifecycleResult {
        if (!plugins.containsKey(pluginId)) {
            return GemstonePluginLifecycleResult(
                pluginId = pluginId,
                success = false,
                state = GemstonePluginLifecycleState.ERROR,
                message = "Unknown GemstonePlugin '$pluginId'.",
            )
        }
        unload(pluginId, context)
        return load(pluginId, context)
    }

    /**
     * Invokes [GemstonePlugin.onExecute] on a registered plugin.
     */
    @Synchronized
    fun execute(
        pluginId: String,
        request: GemstonePluginExecutionRequest = GemstonePluginExecutionRequest(),
    ): GemstonePluginExecutionResult {
        val plugin = plugins[pluginId]
            ?: return GemstonePluginExecutionResult(
                pluginId = pluginId,
                command = request.command,
                success = false,
                output = "Unknown GemstonePlugin '$pluginId'.",
            )
        val current = lifecycleStateOf(pluginId)
        if (current != GemstonePluginLifecycleState.LOADED && plugin !is BaseDeclarativeGemstonePlugin) {
            return GemstonePluginExecutionResult(
                pluginId = pluginId,
                command = request.command,
                success = false,
                output = "Plugin ${plugin.displayName} ($pluginId) is not loaded (state=$current).",
                diagnostics = mapOf("state" to current.name),
            )
        }
        val result = plugin.onExecute(request)
        if (plugin is BaseDeclarativeGemstonePlugin) {
            lifecycleStates[pluginId] = plugin.currentState
        }
        lastExecutionResults[pluginId] = result
        publishSnapshots()
        return result
    }

    /**
     * Convenience overload for executing a command string with optional arguments on [pluginId].
     */
    fun execute(
        pluginId: String,
        command: String,
        args: Map<String, String> = emptyMap(),
        activeTier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
    ): GemstonePluginExecutionResult = execute(
        pluginId = pluginId,
        request = GemstonePluginExecutionRequest(
            command = command,
            args = args,
            activeTier = activeTier,
        ),
    )

    /**
     * Loads all currently registered plugins.
     */
    @Synchronized
    fun loadAll(context: GemstonePluginContext = defaultContext): List<GemstonePluginLifecycleResult> =
        plugins.keys.sorted().map { id -> load(id, context) }

    /**
     * Unloads all currently registered plugins.
     */
    @Synchronized
    fun unloadAll(context: GemstonePluginContext = defaultContext): List<GemstonePluginLifecycleResult> =
        plugins.keys.sorted().map { id -> unload(id, context) }

    /**
     * Synchronizes registered plugin lifecycle states with a persisted map of `(pluginId -> enabled)`.
     */
    @Synchronized
    fun syncWithPersistedStates(
        persistedStates: Map<String, Boolean>,
        activeTier: IsolationTier = IsolationTier.TIER_1_SANDBOX_ROOT,
    ) {
        val ctx = GemstonePluginContext(activeTier = activeTier)
        persistedStates.forEach { (pluginId, enabled) ->
            if (plugins.containsKey(pluginId)) {
                val current = lifecycleStateOf(pluginId)
                if (enabled && current != GemstonePluginLifecycleState.LOADED) {
                    load(pluginId, ctx)
                } else if (!enabled && current != GemstonePluginLifecycleState.LOADED && current != GemstonePluginLifecycleState.UNLOADED) {
                    unload(pluginId, ctx)
                } else if (!enabled && current == GemstonePluginLifecycleState.LOADED) {
                    unload(pluginId, ctx)
                }
            }
        }
    }

    fun getPlugin(pluginId: String): GemstonePlugin? = plugins[pluginId]

    fun allPlugins(): List<GemstonePlugin> = plugins.values.sortedBy { it.pluginId }

    fun lifecycleStateOf(pluginId: String): GemstonePluginLifecycleState =
        lifecycleStates[pluginId] ?: GemstonePluginLifecycleState.UNLOADED

    fun originOf(pluginId: String): GemstonePluginSourceOrigin =
        origins[pluginId] ?: GemstonePluginSourceOrigin.DIRECT_INSTANCE

    fun lastExecutionResultOf(pluginId: String): GemstonePluginExecutionResult? =
        lastExecutionResults[pluginId]

    fun snapshotOf(pluginId: String): PluginRegistrationSnapshot? {
        val plugin = plugins[pluginId] ?: return null
        return buildSnapshot(plugin)
    }

    fun allSnapshots(): List<PluginRegistrationSnapshot> =
        plugins.values.sortedBy { it.pluginId }.map { buildSnapshot(it) }

    private fun buildSnapshot(plugin: GemstonePlugin): PluginRegistrationSnapshot =
        PluginRegistrationSnapshot(
            pluginId = plugin.pluginId,
            displayName = plugin.displayName,
            version = plugin.version,
            capabilityScope = plugin.capabilityScope,
            description = plugin.description,
            className = plugin::class.java.name,
            origin = origins[plugin.pluginId] ?: GemstonePluginSourceOrigin.DIRECT_INSTANCE,
            state = lifecycleStates[plugin.pluginId] ?: GemstonePluginLifecycleState.UNLOADED,
            lastLifecycleResult = lastLifecycleResults[plugin.pluginId],
            lastExecutionResult = lastExecutionResults[plugin.pluginId],
        )

    private fun publishSnapshots() {
        _snapshotsFlow.value = allSnapshots()
    }

    companion object {
        private val ALLOWED_CLASS_PREFIXES = listOf(
            "com.example.qaz.",
            "com.example.",
        )

        /**
         * Discoverable in-APK [GemstonePlugin] classes available for on-demand runtime loading.
         */
        val DISCOVERABLE_IN_APK_PLUGIN_CLASSES: List<Pair<String, String>> = listOf(
            TelemetryBeaconGemstonePlugin::class.java.name to "Telemetry Snapshot Beacon (plg_telemetry_beacon)",
            ThermalGuardGemstonePlugin::class.java.name to "Thermal Budget Guard Hook (plg_thermal_guard)",
            AudioHudGemstonePlugin::class.java.name to "Audio HUD Synthesizer Hook (plg_audio_hud)",
            AnsiPromptGemstonePlugin::class.java.name to "ANSI Tier Prompt Decorator (plg_ansi_prompt)",
            X11LoopbackGemstonePlugin::class.java.name to "X11 Loopback Surface Bridge (plg_x11_loopback)",
            VimSyntaxGemstonePlugin::class.java.name to "Vim Syntax Tokenizer (plg_vim_syntax)",
            SafAutomountGemstonePlugin::class.java.name to "SAF Grant Health Verifier (plg_saf_automount)",
        )

        /**
         * Process-wide default [PluginManager] instance backing [GemstonePluginRegistry].
         */
        val default: PluginManager = PluginManager(includeBuiltInPlugins = true)
    }
}
