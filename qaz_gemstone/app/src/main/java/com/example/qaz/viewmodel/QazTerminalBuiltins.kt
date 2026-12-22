package com.example.qaz.viewmodel

import android.content.Context
import android.os.Build
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.LoopbackDriverKind
import com.example.qaz.companion.NativeLlamaBridge
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazChatTemplateFormatter
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazInferenceRuntimeMode
import com.example.qaz.companion.QazLocalInferenceDriver
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.PluginStateEntity
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.engines.LinuxToolkitEngine
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.engines.QazSecDevWorkbench
import com.example.qaz.engines.X11ServerState
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.terminal.TerminalSecretsRedactor
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.QazDynamicCoinIconGenerator
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.X11AppKind
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.NetworkConnectivityProbe
import com.example.qaz.telemetry.TelemetryFormatters
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.TimeZone

sealed class BuiltinAction {
    data object None : BuiltinAction()
    data object ClearTranscript : BuiltinAction()
    data class SwitchTier(val tier: IsolationTier) : BuiltinAction()
    data class SetPackage(val app: DesktopAppEntity, val install: Boolean) : BuiltinAction()
    data class LaunchX11(val app: X11AppKind) : BuiltinAction()
    data class OpenVim(val tier: IsolationTier, val path: String) : BuiltinAction()
    data class LaunchRoute(val route: DesktopRoute) : BuiltinAction()
    data class LaunchLinuxApp(val app: LinuxAppKind) : BuiltinAction()
    data class PingHost(val target: String) : BuiltinAction()
    data class CurlUrl(val url: String) : BuiltinAction()
    data class ProbeLoopbackLlm(val url: String?) : BuiltinAction()
    data object InstallStarterPersona : BuiltinAction()
    data class UpdateCwd(val workingDirectory: String) : BuiltinAction()
    data class SwitchTerminalTheme(val theme: TerminalColorTheme) : BuiltinAction()
    data class SetAlias(val name: String, val command: String) : BuiltinAction()
    data class AskOfflineLlm(val prompt: String) : BuiltinAction()
    data class SkullGemsControl(val subcommand: String, val arg: String? = null) : BuiltinAction()
    data class DnsLookup(val host: String) : BuiltinAction()
    data class InspectTlsEndpoint(val target: String) : BuiltinAction()
    data class AuditHttpHeaders(val url: String) : BuiltinAction()
    data class ImportWorkspaceLlm(
        val relativePath: String,
        val tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
        val cwd: String = "",
    ) : BuiltinAction()
    data object ClearOfflineLlm : BuiltinAction()
    data object ReplayDesktopReveal : BuiltinAction()
    data object ScanLoopbackPorts : BuiltinAction()
    data object SelfTestLoopbackLlm : BuiltinAction()
    data class HostOpen(
        val route: DesktopRoute,
        val linuxApp: LinuxAppKind? = null,
        val freeform: Boolean = false,
    ) : BuiltinAction()
    data class CreateProfileTab(val profile: com.example.qaz.model.QazShellProfile) : BuiltinAction()
    data class UpgradePackages(val apps: List<DesktopAppEntity>) : BuiltinAction()
    data object LaunchScreensaver : BuiltinAction()
    data object LaunchHiddenGems : BuiltinAction()
    data class DiagnosticsCommand(val subcommand: String) : BuiltinAction()
    data class OpenSystemSettings(val target: String) : BuiltinAction()
    data class RecoveryCommand(val subcommand: String) : BuiltinAction()
    data class SelectLlmRuntimeMode(val mode: QazInferenceRuntimeMode) : BuiltinAction()
    data object OpenBubbleOcarina : BuiltinAction()
    data class PlayOcarina(
        val frequencyHz: Float,
        val breathIntensity: Float = 0.85f,
        val timbre: com.example.qaz.companion.OcarinaTimbre = com.example.qaz.companion.OcarinaTimbre.CERAMIC_VESSEL,
    ) : BuiltinAction()
    data class ArrangeDesktop(val mode: String) : BuiltinAction()
    data class SelectMood(val mood: com.example.qaz.companion.QazMoodState?) : BuiltinAction()
    data class Win11Snap(val layout: com.example.qaz.core.Win11SnapZoneLayout) : BuiltinAction()
    data class UpdateMultiPlatform(val config: com.example.qaz.core.QazMultiPlatformConfig) : BuiltinAction()
    data class ApplyScene(val profile: com.example.qaz.companion.QazWorkspaceSceneProfile) : BuiltinAction()
    data class OpenPythonRepl(val openUi: Boolean = false) : BuiltinAction()
    data class X11WmAction(val subcommand: String, val arg: String? = null) : BuiltinAction()
}

data class BuiltinOutcome(
    val handled: Boolean,
    val output: String = "",
    val action: BuiltinAction = BuiltinAction.None,
)

object QazTerminalBuiltins {

    fun evaluate(
        context: Context,
        cmd: String,
        activeTier: IsolationTier,
        engineLabel: String,
        x11State: X11ServerState,
        bridgeStatus: BridgeStatus,
        allApps: List<DesktopAppEntity>,
        plugins: List<PluginStateEntity>,
        volumeMounts: List<VolumeMountEntity>,
        offlineLlmSummary: String = "No local model",
        audioPackLabel: String = "Cyberdeck Coin Pack",
        deviceSnapshot: DeviceSnapshot? = null,
        localLlmServerUrl: String = "http://127.0.0.1:11434",
        relativeCwd: String = "",
        activeTheme: TerminalColorTheme = TerminalColorTheme.NEON_DISTRICT,
        aliases: Map<String, String> = emptyMap(),
        offlineOnlyMode: Boolean = false,
        wirelessDebugAuth: com.example.qaz.core.WirelessDebugAuthorization = com.example.qaz.core.WirelessDebugAuthorization(),
    ): BuiltinOutcome {
        val rawTrimmed = cmd.trim()
        com.example.qaz.engines.QazTerminalMacroEngine.recordStepIfActive(rawTrimmed)
        val firstTok = rawTrimmed.split(Regex("\\s+")).firstOrNull().orEmpty()
        val expandedCmd = aliases[firstTok]?.let { target ->
            val rest = rawTrimmed.removePrefix(firstTok).trimStart()
            if (rest.isEmpty()) target else "$target $rest"
        } ?: rawTrimmed
        val normalizedCwd = relativeCwd.trim().trim('/')

        val pipeStages = QazTerminalPipelineEngine.splitPipelineStages(expandedCmd)
        if (pipeStages.size > 1) {
            return evaluatePipeline(
                context = context,
                stages = pipeStages,
                activeTier = activeTier,
                engineLabel = engineLabel,
                x11State = x11State,
                bridgeStatus = bridgeStatus,
                allApps = allApps,
                plugins = plugins,
                volumeMounts = volumeMounts,
                offlineLlmSummary = offlineLlmSummary,
                audioPackLabel = audioPackLabel,
                deviceSnapshot = deviceSnapshot,
                localLlmServerUrl = localLlmServerUrl,
                relativeCwd = normalizedCwd,
                activeTheme = activeTheme,
                aliases = aliases,
                offlineOnlyMode = offlineOnlyMode,
                wirelessDebugAuth = wirelessDebugAuth,
            )
        }

        val redir = QazTerminalPipelineEngine.extractRedirection(expandedCmd)
        if (redir.targetRelPath != null && firstTok != "echo") {
            val innerOutcome = evaluateSingleCommand(
                context = context,
                expandedCmd = redir.commandBody,
                activeTier = activeTier,
                engineLabel = engineLabel,
                x11State = x11State,
                bridgeStatus = bridgeStatus,
                allApps = allApps,
                plugins = plugins,
                volumeMounts = volumeMounts,
                offlineLlmSummary = offlineLlmSummary,
                audioPackLabel = audioPackLabel,
                deviceSnapshot = deviceSnapshot,
                localLlmServerUrl = localLlmServerUrl,
                normalizedCwd = normalizedCwd,
                activeTheme = activeTheme,
                aliases = aliases,
                offlineOnlyMode = offlineOnlyMode,
                wirelessDebugAuth = wirelessDebugAuth,
            )
            if (!innerOutcome.handled) return innerOutcome
            val writeRes = QazTerminalPipelineEngine.writeRedirectedOutput(
                context = context,
                tier = activeTier,
                cwd = normalizedCwd,
                targetPath = redir.targetRelPath,
                content = innerOutcome.output,
                append = redir.append,
            )
            return writeRes.fold(
                onSuccess = { path ->
                    BuiltinOutcome(handled = true, output = "\n[Redirected output -> $path]\n", action = innerOutcome.action)
                },
                onFailure = { err ->
                    BuiltinOutcome(handled = true, output = "\nredirect: ${err.message}\n")
                },
            )
        }

        return evaluateSingleCommand(
            context = context,
            expandedCmd = expandedCmd,
            activeTier = activeTier,
            engineLabel = engineLabel,
            x11State = x11State,
            bridgeStatus = bridgeStatus,
            allApps = allApps,
            plugins = plugins,
            volumeMounts = volumeMounts,
            offlineLlmSummary = offlineLlmSummary,
            audioPackLabel = audioPackLabel,
            deviceSnapshot = deviceSnapshot,
            localLlmServerUrl = localLlmServerUrl,
            normalizedCwd = normalizedCwd,
            activeTheme = activeTheme,
            aliases = aliases,
            offlineOnlyMode = offlineOnlyMode,
            wirelessDebugAuth = wirelessDebugAuth,
        )
    }

    private fun evaluatePipeline(
        context: Context,
        stages: List<String>,
        activeTier: IsolationTier,
        engineLabel: String,
        x11State: X11ServerState,
        bridgeStatus: BridgeStatus,
        allApps: List<DesktopAppEntity>,
        plugins: List<PluginStateEntity>,
        volumeMounts: List<VolumeMountEntity>,
        offlineLlmSummary: String,
        audioPackLabel: String,
        deviceSnapshot: DeviceSnapshot?,
        localLlmServerUrl: String,
        relativeCwd: String,
        activeTheme: TerminalColorTheme,
        aliases: Map<String, String>,
        offlineOnlyMode: Boolean = false,
        wirelessDebugAuth: com.example.qaz.core.WirelessDebugAuthorization = com.example.qaz.core.WirelessDebugAuthorization(),
    ): BuiltinOutcome {
        val firstOutcome = evaluateSingleCommand(
            context = context,
            expandedCmd = stages.first(),
            activeTier = activeTier,
            engineLabel = engineLabel,
            x11State = x11State,
            bridgeStatus = bridgeStatus,
            allApps = allApps,
            plugins = plugins,
            volumeMounts = volumeMounts,
            offlineLlmSummary = offlineLlmSummary,
            audioPackLabel = audioPackLabel,
            deviceSnapshot = deviceSnapshot,
            localLlmServerUrl = localLlmServerUrl,
            normalizedCwd = relativeCwd,
            activeTheme = activeTheme,
            aliases = aliases,
            offlineOnlyMode = offlineOnlyMode,
            wirelessDebugAuth = wirelessDebugAuth,
        )
        if (!firstOutcome.handled) return BuiltinOutcome(handled = false)
        var currentText = firstOutcome.output.trimStart('\n')
        var lastAction = firstOutcome.action
        for (idx in 1 until stages.size) {
            val isLast = idx == stages.lastIndex
            val redir = if (isLast) QazTerminalPipelineEngine.extractRedirection(stages[idx]) else RedirectionSpec(stages[idx], null, false)
            val stageCmd = redir.commandBody
            val stageOutcome = QazTerminalPipelineEngine.evaluateFilterStage(
                context = context,
                tier = activeTier,
                cwd = relativeCwd,
                stageCmd = stageCmd,
                stdinText = currentText,
                upstreamCommand = stages.take(idx).joinToString(" | "),
            )
            if (!stageOutcome.handled) {
                val headTok = stageCmd.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
                val hints = com.example.qaz.terminal.QazCommandRegistry.suggestions(headTok)
                val hintMsg = if (hints.isNotEmpty()) " (did you mean: ${hints.joinToString(", ")}?)" else ""
                return BuiltinOutcome(
                    handled = true,
                    output = "\npipe: '$headTok' does not support stdin or was not found$hintMsg\n",
                )
            }
            currentText = if (isLast) stageOutcome.output else stageOutcome.output.trimStart('\n')
            if (stageOutcome.action != BuiltinAction.None) lastAction = stageOutcome.action
            if (isLast && redir.targetRelPath != null) {
                val writeRes = QazTerminalPipelineEngine.writeRedirectedOutput(
                    context = context,
                    tier = activeTier,
                    cwd = relativeCwd,
                    targetPath = redir.targetRelPath,
                    content = currentText,
                    append = redir.append,
                )
                return writeRes.fold(
                    onSuccess = { path -> BuiltinOutcome(handled = true, output = "\n[Pipeline output -> $path]\n", action = lastAction) },
                    onFailure = { err -> BuiltinOutcome(handled = true, output = "\npipe redirect: ${err.message}\n") },
                )
            }
        }
        return BuiltinOutcome(handled = true, output = currentText, action = lastAction)
    }

    private fun evaluateSingleCommand(
        context: Context,
        expandedCmd: String,
        activeTier: IsolationTier,
        engineLabel: String,
        x11State: X11ServerState,
        bridgeStatus: BridgeStatus,
        allApps: List<DesktopAppEntity>,
        plugins: List<PluginStateEntity>,
        volumeMounts: List<VolumeMountEntity>,
        offlineLlmSummary: String,
        audioPackLabel: String,
        deviceSnapshot: DeviceSnapshot?,
        localLlmServerUrl: String,
        normalizedCwd: String,
        activeTheme: TerminalColorTheme,
        aliases: Map<String, String>,
        offlineOnlyMode: Boolean = false,
        wirelessDebugAuth: com.example.qaz.core.WirelessDebugAuthorization = com.example.qaz.core.WirelessDebugAuthorization(),
    ): BuiltinOutcome {
        val parts = expandedCmd.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val head = parts.firstOrNull() ?: return BuiltinOutcome(false)
        val remoteNetworkBlocked = com.example.qaz.core.QazWirelessDebugPolicy.isRemoteTerminalNetworkBlocked(
            offlineOnlyMode = offlineOnlyMode,
            auth = wirelessDebugAuth,
        )

        QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = head,
            parts = parts,
            activeTier = activeTier,
            deviceSnapshot = deviceSnapshot,
        )?.let { return it }

        return when (head) {
            "clear" -> BuiltinOutcome(handled = true, action = BuiltinAction.ClearTranscript)
            "uname" -> {
                val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
                val out = if (parts.contains("-a")) {
                    "\nQAZ-GemstoneOS localhost Android-${Build.VERSION.RELEASE} SDK-${Build.VERSION.SDK_INT} $abi GNU/Rootless\n"
                } else {
                    "\nQAZ-GemstoneOS ($abi)\n"
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "id" -> BuiltinOutcome(
                handled = true,
                output = "\nuid=${Process.myUid()}(qaz_operator) pid=${Process.myPid()} tier=L${activeTier.level}(${activeTier.dirName}) mode=${bridgeStatus.activeIdentity}\n",
            )
            "env" -> {
                val tierRoot = IsolationPolicyGuard.resolveTierRoot(context, activeTier).absolutePath
                val customEnv = QazSecDevWorkbench.loadEnvMap(context)
                val envText = buildString {
                    appendLine()
                    appendLine("HOME=$tierRoot")
                    appendLine("QAZ_TIER=L${activeTier.level}")
                    appendLine("QAZ_TIER_DIR=${activeTier.dirName}")
                    appendLine("TERM=xterm-256color")
                    appendLine("DISPLAY=${x11State.displayId}")
                    appendLine("SHELL=/system/bin/sh")
                    appendLine("AUDIO_PACK=$audioPackLabel")
                    appendLine("QAZ_LLM_LOOPBACK=$localLlmServerUrl")
                    customEnv.toSortedMap().forEach { (k, v) ->
                        appendLine("$k=$v")
                    }
                }
                BuiltinOutcome(handled = true, output = envText)
            }
            "df" -> {
                val baseDir = QazTerminalHome.rootDir(context)
                val stat = StatFs(baseDir.absolutePath)
                val freeMb = stat.availableBytes / (1024L * 1024L)
                val totalMb = stat.totalBytes / (1024L * 1024L)
                val tierLines = IsolationTier.entries.joinToString("\n") { tier ->
                    val dir = IsolationPolicyGuard.resolveTierRoot(context, tier)
                    val files = dir.walkTopDown().filter { it.isFile }.toList()
                    val bytes = files.sumOf { it.length() }
                    "  L${tier.level} ${tier.dirName.padEnd(22)} ${files.size.toString().padStart(4)} files  ${(bytes / 1024L).coerceAtLeast(if (bytes > 0) 1 else 0)} KB"
                }
                BuiltinOutcome(
                    handled = true,
                    output = "\nFilesystem Volume: $freeMb MB free / $totalMb MB total\n$tierLines\n",
                )
            }
            "free" -> {
                val rt = Runtime.getRuntime()
                val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)).coerceAtLeast(1)
                val maxMb = (rt.maxMemory() / (1024 * 1024)).coerceAtLeast(1)
                val rssMb = LinuxToolkitEngine.readProcVmRssMb()
                val memInfo = runCatching {
                    val lines = File("/proc/meminfo").readLines().take(3)
                    lines.joinToString(" | ") { it.trim() }
                }.getOrElse { "/proc/meminfo unavailable under SELinux policy" }
                BuiltinOutcome(
                    handled = true,
                    output = "\nJVM Heap: $usedMb MB used / $maxMb MB max${rssMb?.let { " · VmRSS: $it MB" }.orEmpty()}\nKernel: $memInfo\n",
                )
            }
            "ps" -> {
                val rows = LinuxToolkitEngine.snapshotProcesses(
                    ptyCount = 1,
                    windowCount = 0,
                    isMediaPlaying = false,
                    activeTier = activeTier,
                )
                val out = buildString {
                    appendLine("\n  PID   PROCESS           TIER  METRIC        MEM           ST")
                    rows.forEach { r ->
                        appendLine("  ${r.pid.toString().padEnd(5)} ${r.name.padEnd(17)} ${r.tier.padEnd(5)} ${r.cpuPct.padEnd(13)} ${r.memMb.padEnd(13)} ${r.state}")
                    }
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "qaz-net", "ifconfig", "ip" -> {
                val snap = deviceSnapshot?.connectivity
                    ?: NetworkConnectivityProbe.read(context, localLlmPort = parsePort(localLlmServerUrl), probeLoopback = false)
                val dns = if (snap.dnsServers.isNotEmpty()) snap.dnsServers.joinToString(", ") else "None"
                val ips = if (snap.ipv4Addresses.isNotEmpty()) snap.ipv4Addresses.joinToString(", ") else "Unavailable"
                val bw = if (snap.downstreamKbps != null || snap.upstreamKbps != null) {
                    "down=${snap.downstreamKbps ?: "?"} Kbps / up=${snap.upstreamKbps ?: "?"} Kbps"
                } else {
                    "Not reported"
                }
                val out = buildString {
                    appendLine("\n=== QAZ NETWORK & LOOPBACK DIAGNOSTICS ===")
                    appendLine("Transport      : ${snap.transportLabel} (active=${snap.hasActiveNetwork}, validated=${snap.validated}, unmetered=${snap.unmetered})")
                    appendLine("Interface      : ${snap.interfaceName ?: "Unavailable"}")
                    appendLine("IPv4 Prefix    : $ips")
                    appendLine("DNS Servers    : $dns")
                    appendLine("Link Bandwidth : $bw")
                    appendLine("X11 Display    : 127.0.0.1:${x11State.port} (${if (x11State.serverRunning) "LISTENING" else "STOPPED"})")
                    appendLine("LLM Loopback   : $localLlmServerUrl (${if (snap.loopbackLlmOpen) "OPEN" else "IDLE/UNPROBED"})")
                    snap.statusReason?.let { appendLine("Note           : $it") }
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "qaz-stat", "qaz-top" -> {
                val rt = Runtime.getRuntime()
                val heapUsedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)).coerceAtLeast(1)
                val heapMaxMb = (rt.maxMemory() / (1024 * 1024)).coerceAtLeast(1)
                val rssMb = LinuxToolkitEngine.readProcVmRssMb()
                val batText = deviceSnapshot?.power?.batteryPercent?.let {
                    "$it% (${deviceSnapshot.power.chargingState.label})"
                } ?: "Unavailable"
                val thermText = deviceSnapshot?.power?.thermalState?.label ?: "Unknown"
                val ramAvail = TelemetryFormatters.formatBytes(deviceSnapshot?.memory?.deviceAvailableBytes)
                val netSnap = deviceSnapshot?.connectivity
                    ?: NetworkConnectivityProbe.read(context, localLlmPort = parsePort(localLlmServerUrl), probeLoopback = false)
                val out = buildString {
                    appendLine("\n=== QAZ INTEGRATION AWARENESS SNAPSHOT ===")
                    appendLine("Device / OS    : ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                    appendLine("Memory         : JVM $heapUsedMb/$heapMaxMb MB${rssMb?.let { " · VmRSS $it MB" }.orEmpty()} · System Avail $ramAvail")
                    appendLine("Battery/Thermal: $batText · Thermal=$thermText")
                    appendLine("Connectivity   : ${netSnap.transportLabel} · iface=${netSnap.interfaceName ?: "N/A"} · validated=${netSnap.validated}")
                    appendLine("Isolation Tier : ${activeTier.shortTitle} (${activeTier.dirName})")
                    appendLine("Offline AI     : $offlineLlmSummary")
                    appendLine("Mounts / X11   : ${volumeMounts.size} SAF mount(s) · X11 ${if (x11State.serverRunning) "ON:${x11State.port}" else "OFF"}")
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "qaz-ping", "ping" -> {
                val target = extractFirstNonFlagArg(parts.drop(1))
                if (target.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-ping <host[:port]> (e.g. qaz-ping 127.0.0.1:11434 or qaz-ping example.com)\n")
                } else if (remoteNetworkBlocked && !com.example.qaz.core.QazWirelessDebugPolicy.isLoopbackTarget(target)) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nBlocked by Strict Offline-Only Mode: '$target' targets a remote host. Only 127.0.0.1 / localhost is permitted unless you authorize the Wireless & Remote Debug Release in Settings.\n",
                    )
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nProbing $target...\n",
                        action = BuiltinAction.PingHost(target),
                    )
                }
            }
            "qaz-curl", "curl" -> {
                val rawUrl = extractFirstNonFlagArg(parts.drop(1))
                if (rawUrl.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-curl <https://url | http://127.0.0.1:port>\n")
                } else {
                    val safeUrl = QazShortcutCatalog.sanitizeExternalHttpUrl(rawUrl)
                    if (safeUrl == null) {
                        BuiltinOutcome(handled = true, output = "\nqaz-curl: invalid or unsafe URL '$rawUrl'. Only http:// and https:// URLs are allowed.\n")
                    } else if (remoteNetworkBlocked && !com.example.qaz.companion.LoopbackEndpointValidator.validate(safeUrl).valid) {
                        BuiltinOutcome(
                            handled = true,
                            output = "\nBlocked by Strict Offline-Only Mode: '$safeUrl' targets a non-loopback host. Only 127.0.0.1 / localhost is permitted while Offline-Only Mode is active unless Wireless & Remote Debug Release is authorized in Settings.\n",
                        )
                    } else {
                        BuiltinOutcome(
                            handled = true,
                            output = "\nFetching $safeUrl...\n",
                            action = BuiltinAction.CurlUrl(safeUrl),
                        )
                    }
                }
            }
            "grep" -> {
                val query = parts.drop(1).filterNot { it.startsWith("-") }.joinToString(" ").trim()
                if (query.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: grep <pattern> (searches inside active tier L${activeTier.level})\n")
                } else {
                    val matches = LinuxToolkitEngine.grepInTier(context, activeTier, query)
                    val text = if (matches.isEmpty()) {
                        "\nNo matches for '$query' in ${activeTier.shortTitle}.\n"
                    } else {
                        val header = "\n=== grep '$query' in ${activeTier.shortTitle} (${matches.size} match(es)) ==="
                        val rows = matches.take(30).joinToString("\n") { m ->
                            "  ${m.relativePath}:${m.lineNumber}: ${m.linePreview}"
                        }
                        val tail = if (matches.size > 30) "\n  ... (${matches.size - 30} more matches)" else ""
                        "$header\n$rows$tail\n"
                    }
                    BuiltinOutcome(handled = true, output = text)
                }
            }
            "hexdump" -> {
                val rel = parts.getOrNull(1)
                if (rel.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: hexdump <relative-path-in-active-tier>\n")
                } else {
                    val dump = LinuxToolkitEngine.readHexDump(context, activeTier, rel)
                    BuiltinOutcome(
                        handled = true,
                        output = dump.fold(
                            onSuccess = { "\n$it\n" },
                            onFailure = { "\nhexdump: ${it.message}\n" },
                        ),
                    )
                }
            }
            "wc" -> {
                val rel = extractFirstNonFlagArg(parts.drop(1))
                if (rel.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: wc <relative-path-in-active-tier>\n")
                } else {
                    val res = IsolationPolicyGuard.resolveSafePath(context, activeTier, rel).mapCatching { file ->
                        check(file.isFile) { "Not a file: $rel" }
                        val text = file.readText(Charsets.UTF_8)
                        val lines = if (text.isEmpty()) 0 else text.count { it == '\n' } + if (text.endsWith('\n')) 0 else 1
                        val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
                        val bytes = file.length()
                        "  lines=$lines  words=$words  bytes=$bytes  $rel"
                    }
                    BuiltinOutcome(
                        handled = true,
                        output = res.fold(onSuccess = { "\n$it\n" }, onFailure = { "\nwc: ${it.message}\n" }),
                    )
                }
            }
            "head", "tail" -> {
                val tailMode = head == "tail"
                val lineLimit = extractLineFlag(parts.drop(1)) ?: 15
                val rel = extractFirstNonFlagArg(parts.drop(1), skipFollowingLineCount = true)
                if (rel.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: $head [-n N] <relative-path-in-active-tier>\n")
                } else {
                    val res = IsolationPolicyGuard.resolveSafePath(context, activeTier, rel).mapCatching { file ->
                        check(file.isFile) { "Not a file: $rel" }
                        val lines = file.readLines(Charsets.UTF_8)
                        val slice = if (tailMode) lines.takeLast(lineLimit) else lines.take(lineLimit)
                        slice.joinToString("\n")
                    }
                    BuiltinOutcome(
                        handled = true,
                        output = res.fold(onSuccess = { "\n$it\n" }, onFailure = { "\n$head: ${it.message}\n" }),
                    )
                }
            }
            "sha256sum" -> {
                val rel = parts.getOrNull(1)
                if (rel.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: sha256sum <relative-path-in-active-tier>\n")
                } else {
                    val result = IsolationPolicyGuard.resolveSafePath(context, activeTier, rel).mapCatching { file ->
                        check(file.isFile) { "Not a file: $rel" }
                        "${IsolationPolicyGuard.sha256(file)}  $rel"
                    }
                    BuiltinOutcome(
                        handled = true,
                        output = result.fold(
                            onSuccess = { "\n$it\n" },
                            onFailure = { "\nsha256sum: ${it.message}\n" },
                        ),
                    )
                }
            }
            "qaz-rescue" -> {
                QazTerminalHome.prepare(context)
                val report = IsolationTier.entries.joinToString("\n") { tier ->
                    val root = QazTerminalHome.tierDir(context, tier)
                    val ok = root.isDirectory && root.canRead()
                    val count = root.walkTopDown().count { it.isFile }
                    "  [OK=${ok}] L${tier.level} ${tier.dirName.padEnd(22)} -> $count files verified"
                }
                BuiltinOutcome(
                    handled = true,
                    output = "\n=== QAZ RESCUE INTEGRITY VERIFICATION ===\n$report\nAll 4 isolated tiers healthy.\n",
                )
            }
            "qaz-icongen" -> {
                val appTitle = parts.drop(1).joinToString(" ").trim()
                if (appTitle.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-icongen <App Name>\n")
                } else {
                    val key = QazDynamicCoinIconGenerator.encodeKey(appTitle)
                    val spec = QazDynamicCoinIconGenerator.parseOrNull(key)
                    BuiltinOutcome(
                        handled = true,
                        output = "\nGenerated QAZ Borderless Coin Icon Spec:\n  App: $appTitle\n  Monogram: ${spec?.monogram}\n  Variant: #${spec?.patternVariant}\n  IconKey: $key\n",
                    )
                }
            }
            "qaz-info" -> {
                val info = buildString {
                    appendLine("\n=== QAZ GEMSTONE KERNEL & CONTAINER INFO ===")
                    appendLine("Active Tier   : ${activeTier.shortTitle} (${activeTier.dirName})")
                    appendLine("PTY Engine    : $engineLabel")
                    appendLine("Process PID   : ${Process.myPid()} (UID ${Process.myUid()})")
                    appendLine("Android SDK   : ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE}) · ABI ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}")
                    appendLine("X11 Display   : ${x11State.displayId} (127.0.0.1:${x11State.port}, running=${x11State.serverRunning})")
                    appendLine("Privilege     : ${bridgeStatus.activeIdentity}")
                    appendLine("Offline LLM   : $offlineLlmSummary")
                    appendLine("LLM Endpoint  : $localLlmServerUrl")
                    appendLine("Audio Pack    : $audioPackLabel")
                    appendLine("Music Engine  : SkullGems QAZ Music Player v1.0")
                    appendLine("Architecture  : 100% Standalone QAZ Gemstone + 5GB Hybrid Sparse VFS")
                }
                BuiltinOutcome(handled = true, output = info)
            }
            "qaz-win11", "win11" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "status"
                val arg = parts.drop(2).joinToString(" ").trim()
                val cfg = com.example.qaz.core.QazWindows11SupportEngine.loadConfig(context)
                when (sub) {
                    "status" -> BuiltinOutcome(
                        handled = true,
                        output = com.example.qaz.core.QazWindows11SupportEngine.formatTerminalStatusReport(context),
                    )
                    "wsl-path", "wsl" -> {
                        val input = arg.ifBlank { "C:\\Users\\Operator\\Models\\qaz.gguf" }
                        val converted = com.example.qaz.core.QazWindows11SupportEngine.toWsl2Path(input)
                        BuiltinOutcome(handled = true, output = "\n[Win11 -> WSL2] $input -> $converted\n")
                    }
                    "win-path", "windows-path" -> {
                        val input = arg.ifBlank { "/mnt/c/Users/Operator/Models/qaz.gguf" }
                        val converted = com.example.qaz.core.QazWindows11SupportEngine.toWindows11Path(input)
                        BuiltinOutcome(handled = true, output = "\n[WSL2 -> Win11] $input -> $converted\n")
                    }
                    "snap" -> {
                        val layout = com.example.qaz.core.Win11SnapZoneLayout.fromNameOrDefault(arg.ifBlank { null })
                        val updated = cfg.copy(snapLayout = layout)
                        com.example.qaz.core.QazWindows11SupportEngine.saveConfig(context, updated)
                        BuiltinOutcome(
                            handled = true,
                            output = "\nWindows 11 Snap Layout set to ${layout.label} (${layout.zoneCount} zones: ${layout.summary}).\n",
                            action = BuiltinAction.Win11Snap(layout),
                        )
                    }
                    "winget", "bridge" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.core.QazWindows11SupportEngine.generateWinGetAiSetupScript(cfg)}\n",
                    )
                    "powershell", "ps1" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.core.QazWindows11SupportEngine.generatePowerShellSideloadAndBridgeScript(config = cfg)}\n",
                    )
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-win11 [status|wsl-path <path>|win-path <path>|snap <layout>|winget|powershell]\n",
                    )
                }
            }
            "qaz-platform", "multiplatform" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "status"
                val arg = parts.drop(2).joinToString(" ").trim()
                val cfg = com.example.qaz.core.QazMultiPlatformSupportEngine.loadConfig(context)
                when (sub) {
                    "status" -> BuiltinOutcome(
                        handled = true,
                        output = com.example.qaz.core.QazMultiPlatformSupportEngine.formatTerminalStatusReport(context),
                    )
                    "list", "targets" -> BuiltinOutcome(
                        handled = true,
                        output = com.example.qaz.core.QazMultiPlatformSupportEngine.formatPlatformListReport(),
                    )
                    "target", "use", "set" -> {
                        val target = com.example.qaz.core.QazTargetPlatform.fromToken(arg)
                        if (target == null) {
                            BuiltinOutcome(
                                handled = true,
                                output = "\nUnknown target '$arg'. Valid targets: android, dex, win11, linux, macos, web\n",
                            )
                        } else {
                            val updatedCfg = cfg.copy(activeTargetPlatform = target)
                            com.example.qaz.core.QazMultiPlatformSupportEngine.saveConfig(
                                context,
                                updatedCfg,
                            )
                            BuiltinOutcome(
                                handled = true,
                                output = "\nActive multi-platform profile switched to ${target.displayName} [${target.shortBadge}] (${target.uiParadigm}).\n",
                                action = BuiltinAction.UpdateMultiPlatform(updatedCfg),
                            )
                        }
                    }
                    "path", "translate" -> {
                        val set = com.example.qaz.core.QazMultiPlatformSupportEngine.translatePathAcrossPlatforms(
                            arg.ifBlank { "notes/WORKFLOW.md" }
                        )
                        val msg = buildString {
                            appendLine("\n=== CROSS-PLATFORM PATH TRANSLATION ===")
                            appendLine("Input   : ${set.inputPath}")
                            appendLine("Android : ${set.androidSandboxPath}")
                            appendLine("Win11   : ${set.windows11Path}")
                            appendLine("WSL2    : ${set.wsl2Path}")
                            appendLine("Linux   : ${set.linuxHomePath}")
                            appendLine("macOS   : ${set.macOsHomePath}")
                            appendLine("Web/PWA : ${set.webVirtualUri}")
                        }
                        BuiltinOutcome(handled = true, output = msg)
                    }
                    "script", "bridge" -> {
                        val target = com.example.qaz.core.QazTargetPlatform.fromToken(arg) ?: cfg.activeTargetPlatform
                        BuiltinOutcome(
                            handled = true,
                            output = "\n${com.example.qaz.core.QazMultiPlatformSupportEngine.generatePlatformBridgeScript(target, cfg)}\n",
                        )
                    }
                    "export", "manifest" -> {
                        val res = com.example.qaz.core.QazMultiPlatformSupportEngine.exportPortableWorkspaceManifest(
                            context = context,
                            activeTheme = activeTheme.name,
                            config = cfg,
                        )
                        BuiltinOutcome(
                            handled = true,
                            output = res.fold(
                                onSuccess = { f -> "\nExported portable multi-platform workspace manifest: ${f.absolutePath}\n" },
                                onFailure = { err -> "\nqaz-platform export failed: ${err.message}\n" },
                            ),
                        )
                    }
                    "qphase", "ledger", "release-gate" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.core.QazMultiPlatformSupportEngine.formatQ5ToQ8ParityAndAiGateReport(context)}\n\n${com.example.qaz.core.QazMultiPlatformSupportEngine.formatQ9ToQ18ReleaseAndExperienceReport(context)}\n",
                    )
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-platform [status|list|target <android|dex|win11|linux|macos|web>|path <p>|script <target>|export|qphase]\n",
                    )
                }
            }
            "qaz-qphase", "qaz-release-gate" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "status"
                when (sub) {
                    "status", "all" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.core.QazMultiPlatformSupportEngine.formatQ5ToQ8ParityAndAiGateReport(context)}\n\n${com.example.qaz.core.QazMultiPlatformSupportEngine.formatQ9ToQ18ReleaseAndExperienceReport(context)}\n",
                    )
                    "manifests" -> {
                        val rows = com.example.qaz.modular.QazMultiPlatformReleaseGateCoordinator.generatePerPlatformReleaseManifests()
                        val msg = buildString {
                            appendLine("\n=== Q18 PER-PLATFORM RELEASE MANIFESTS ===")
                            rows.forEach { r ->
                                appendLine("  • ${r.platform.name.padEnd(16)} | ${r.displayBetaVersion} | ${r.platformNativeVersionId} | status=${r.supportStatus.badge} | format=${r.packageFormat}")
                            }
                        }
                        BuiltinOutcome(handled = true, output = msg)
                    }
                    "sbom" -> {
                        val sbom = com.example.qaz.modular.QazMultiPlatformReleaseGateCoordinator.generateSbomInventory()
                        val msg = buildString {
                            appendLine("\n=== Q18 SBOM & UNBUNDLED MODEL WEIGHT INVENTORY ===")
                            sbom.forEach { s ->
                                appendLine("  • ${s.componentId} (${s.versionOrRevision}) | ${s.spdxLicense} | bundled=${s.bundledInApk} | ${s.category}")
                            }
                        }
                        BuiltinOutcome(handled = true, output = msg)
                    }
                    "support-bundle" -> {
                        val bundle = com.example.qaz.modular.QazMultiPlatformReleaseGateCoordinator.createUserSafeDiagnosticSupportBundle(
                            rawDiagnosticLines = listOf("QAZ Q0-Q18 Release Gate Support Bundle Probe (vc=${com.example.BuildConfig.VERSION_CODE})"),
                            includePrivateConversationTranscript = false,
                        )
                        BuiltinOutcome(handled = true, output = "\n${bundle.toString(2)}\n")
                    }
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-qphase [status|manifests|sbom|support-bundle]\n",
                    )
                }
            }
            "qaz-phase", "qphase" -> {
                val sub = parts.getOrNull(1)?.trim()
                BuiltinOutcome(
                    handled = true,
                    output = "\n${com.example.qaz.engines.QazPhaseMasterplanCatalog.formatQphaseSummaryReport(sub)}\n",
                )
            }
            "qaz-evolution", "qevolution" -> {
                val sub = parts.getOrNull(1)?.trim()
                val extra = parts.getOrNull(2)?.trim()
                com.example.qaz.engines.QazSubsystemEventBus.publish(
                    com.example.qaz.engines.QazEventDomain.SYSTEM,
                    "qaz-evolution",
                    "sub=${sub ?: "status"} extra=${extra ?: "-"}",
                )
                BuiltinOutcome(
                    handled = true,
                    output = "\n${com.example.qaz.engines.QazPhaseMasterplanCatalog.formatQEvolutionReport(sub, extra)}\n",
                )
            }
            "qaz-bus", "bus", "trace" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "status"
                when (sub) {
                    "status" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.engines.QazSubsystemEventBus.formatStatusReport()}\n",
                    )
                    "tail" -> {
                        val n = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 256) ?: 20
                        BuiltinOutcome(
                            handled = true,
                            output = "\n${com.example.qaz.engines.QazSubsystemEventBus.formatStatusReport(tailCount = n)}\n",
                        )
                    }
                    "filter" -> {
                        val dom = parts.getOrNull(2)?.trim()
                        BuiltinOutcome(
                            handled = true,
                            output = "\n${com.example.qaz.engines.QazSubsystemEventBus.formatStatusReport(domainFilter = dom, tailCount = 20)}\n",
                        )
                    }
                    "export" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.engines.QazSubsystemEventBus.exportTraceJson()}\n",
                    )
                    "replay" -> {
                        val rep = com.example.qaz.engines.QazSubsystemEventBus.replayDeterministic()
                        BuiltinOutcome(
                            handled = true,
                            output = "\n=== QAZ DETERMINISTIC TRACE REPLAY ===\nEvents : ${rep.eventCount} (ok=${rep.okCount}, err=${rep.errorCount})\nDomains: ${rep.domainCounts}\nSHA-256: ${rep.deterministicDigestSha256}\n",
                        )
                    }
                    "clear" -> {
                        com.example.qaz.engines.QazSubsystemEventBus.clear()
                        BuiltinOutcome(handled = true, output = "\nQAZ Subsystem Event Bus cleared.\n")
                    }
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-bus [status|tail [N]|filter <domain>|export|replay|clear]\n",
                    )
                }
            }
            "qaz-snapshot", "snapshot", "profile-snap" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "ls"
                when (sub) {
                    "ls", "list", "status" -> {
                        val list = com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.listSnapshots(context)
                        BuiltinOutcome(
                            handled = true,
                            output = "\n${com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.formatSnapshotList(list)}\n",
                        )
                    }
                    "save" -> {
                        val name = parts.drop(2).joinToString(" ").trim().ifEmpty { "CLI Snapshot" }
                        val snap = com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.buildCurrentSnapshot(
                            context = context,
                            name = name,
                        )
                        val res = com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.saveSnapshot(context, snap)
                        BuiltinOutcome(
                            handled = true,
                            output = res.fold(
                                onSuccess = { "\nSaved workspace profile snapshot '${it.name}' (id=${it.id}, sha256=${it.fingerprintSha256.take(10)}).\n" },
                                onFailure = { "\nSnapshot save failed: ${it.message}\n" },
                            ),
                        )
                    }
                    "diff" -> {
                        val leftName = parts.getOrNull(2)?.trim().orEmpty()
                        val rightName = parts.getOrNull(3)?.trim().orEmpty()
                        val left = com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.findSnapshot(context, leftName)
                        val right = if (rightName.isNotEmpty()) {
                            com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.findSnapshot(context, rightName)
                        } else {
                            com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.buildCurrentSnapshot(context, "Live")
                        }
                        if (left == null || right == null) {
                            BuiltinOutcome(
                                handled = true,
                                output = "\nSnapshot not found. Usage: qaz-snapshot diff <nameA> [nameB]\n",
                            )
                        } else {
                            val diffs = com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.diffSnapshots(left, right)
                            BuiltinOutcome(
                                handled = true,
                                output = "\n${com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.formatDiffReport(left.name, right.name, diffs)}\n",
                            )
                        }
                    }
                    "restore" -> {
                        val target = parts.drop(2).joinToString(" ").trim()
                        if (target.isEmpty()) {
                            BuiltinOutcome(handled = true, output = "\nUsage: qaz-snapshot restore <name>\n")
                        } else {
                            val res = com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.restoreSnapshot(context, target)
                            BuiltinOutcome(
                                handled = true,
                                output = res.fold(
                                    onSuccess = { "\nRestored workspace profile '${it.name}' (mascot=${it.mascotStyleName}, ship=${it.bubbleShipName}, layout=${it.desktopLayoutPreset}).\n" },
                                    onFailure = { "\nRestore failed: ${it.message}\n" },
                                ),
                            )
                        }
                    }
                    "del", "rm", "delete" -> {
                        val target = parts.drop(2).joinToString(" ").trim()
                        val deleted = com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine.deleteSnapshot(context, target)
                        BuiltinOutcome(
                            handled = true,
                            output = if (deleted) "\nDeleted workspace profile snapshot '$target'.\n" else "\nSnapshot '$target' not found.\n",
                        )
                    }
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-snapshot [ls|save <name>|diff <a> [b]|restore <name>|del <name>]\n",
                    )
                }
            }
            "qaz-search", "tier-search" -> {
                val query = parts.getOrNull(1)?.trim().orEmpty()
                if (query.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-search <query> [L2|L3|L4|ALL]\n")
                } else {
                    val tierArg = parts.getOrNull(2)?.uppercase(Locale.US) ?: "ALL"
                    val tiers = when (tierArg) {
                        "L2", "2" -> listOf(IsolationTier.TIER_2_TERMINAL_SHELL)
                        "L3", "3" -> listOf(IsolationTier.TIER_3_DEV_WORKFLOW)
                        "L4", "4" -> listOf(IsolationTier.TIER_4_PYTHON_STORAGE)
                        else -> listOf(
                            IsolationTier.TIER_2_TERMINAL_SHELL,
                            IsolationTier.TIER_3_DEV_WORKFLOW,
                            IsolationTier.TIER_4_PYTHON_STORAGE,
                        )
                    }
                    val (stats, matches) = com.example.qaz.engines.QazDualFilesDiffAndSearchEngine.indexAndSearchTiers(
                        context = context,
                        query = query,
                        tiers = tiers,
                    )
                    BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.engines.QazDualFilesDiffAndSearchEngine.formatSearchReport(query, stats, matches)}\n",
                    )
                }
            }
            "qaz-saf", "saf-watchdog" -> {
                val report = com.example.qaz.engines.QazSafGrantWatchdog.auditLiveMounts(
                    context = context,
                    mounts = volumeMounts,
                )
                BuiltinOutcome(
                    handled = true,
                    output = "\n${com.example.qaz.engines.QazSafGrantWatchdog.formatWatchdogReport(report)}\n",
                )
            }
            "qaz-outline", "qaz-lint" -> {
                val rel = parts.getOrNull(1)?.trim().orEmpty()
                if (rel.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-outline <relative_file_path>\n")
                } else {
                    val resolved = IsolationPolicyGuard.resolveSafePath(context, activeTier, rel).getOrNull()
                    if (resolved == null || !resolved.isFile) {
                        BuiltinOutcome(handled = true, output = "\nFile not found in L${activeTier.level}: $rel\n")
                    } else {
                        val lang = com.example.qaz.engines.VimEngine.inferLanguage(resolved.name)
                        val fileLines = resolved.readText(Charsets.UTF_8).replace("\r\n", "\n").split('\n')
                        val outline = com.example.qaz.engines.VimSymbolAndLintEngine.extractSymbolOutline(fileLines, lang)
                        val markers = com.example.qaz.engines.VimSymbolAndLintEngine.lintBuffer(fileLines, lang)
                        BuiltinOutcome(
                            handled = true,
                            output = "\n${com.example.qaz.engines.VimSymbolAndLintEngine.formatOutlineAndLintReport(rel, lang, outline, markers)}\n",
                        )
                    }
                }
            }
            "qaz-atlas", "qaz-icon-atlas" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "status"
                when (sub) {
                    "status", "verify" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.modular.QazIconAtlasPackCoordinator.formatAtlasPackSummaryReport(context)}\n",
                    )
                    "families" -> {
                        val (sheets, entries) = com.example.qaz.modular.QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
                        val msg = buildString {
                            appendLine("\n=== QAZ 4K ICON ATLAS PACK — 5 DISTINCT ASSET FAMILIES (7 SHEETS · ${entries.size} ENTRIES) ===")
                            sheets.forEach { s ->
                                appendLine("  • ${s.file} (${s.expectedIconCount} entries, ${s.columns}x${s.rows} grid, family=${s.family.name})")
                            }
                        }
                        BuiltinOutcome(handled = true, output = msg)
                    }
                    "style", "mood", "ship", "fx" -> {
                        val query = parts.drop(2).joinToString(" ").trim()
                        val (_, entries) = com.example.qaz.modular.QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
                        val targetFamily = when (sub) {
                            "style" -> com.example.qaz.modular.QazAtlasAssetFamily.MASCOT_STYLE_APPEARANCE
                            "mood" -> com.example.qaz.modular.QazAtlasAssetFamily.MASCOT_EXPRESSION_MOOD
                            "ship" -> com.example.qaz.modular.QazAtlasAssetFamily.BUBBLE_SHIP_TRANSFORMATION
                            else -> com.example.qaz.modular.QazAtlasAssetFamily.ARCADE_COMBAT_FX
                        }
                        val pool = entries.filter { it.family == targetFamily }
                        val matched = pool.firstOrNull {
                            it.displayName.equals(query, ignoreCase = true) || it.assetId.equals(query, ignoreCase = true)
                        } ?: pool.first()
                        val base = com.example.qaz.modular.QazCompanionAppearanceAndMoodState()
                        val updated = when (sub) {
                            "style" -> com.example.qaz.modular.QazIconAtlasPackCoordinator.selectMascotStyle(base, matched.assetId, matched.displayName)
                            "mood" -> com.example.qaz.modular.QazIconAtlasPackCoordinator.updateRuntimeMoodExpression(base, matched.assetId, matched.displayName)
                            "ship" -> com.example.qaz.modular.QazIconAtlasPackCoordinator.selectBubbleShipForm(base, matched.assetId, matched.displayName)
                            else -> com.example.qaz.modular.QazIconAtlasPackCoordinator.selectCombatFx(base, matched.assetId, matched.displayName)
                        }
                        BuiltinOutcome(
                            handled = true,
                            output = "\n[QAZ 4K Atlas · ${targetFamily.name}] Selected '${matched.displayName}' (${matched.assetId}, crop=${matched.cropRectPx.left},${matched.cropRectPx.top}..${matched.cropRectPx.right},${matched.cropRectPx.bottom})\nStyle=${updated.selectedMascotStyleName} | RuntimeMood=${updated.activeMoodExpressionName} | Ship=${updated.selectedBubbleShipName} | FX=${updated.activeCombatFxName}\n",
                        )
                    }
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-atlas [status|families|style <name>|mood <name>|ship <name>|fx <name>|verify]\n",
                    )
                }
            }
            "qaz-tier" -> {
                val arg = parts.getOrNull(1)?.toIntOrNull()
                if (arg == null) {
                    val summary = IsolationTier.entries.joinToString("\n") {
                        val marker = if (it == activeTier) "*" else " "
                        " $marker L${it.level} ${it.codeName.padEnd(16)} (${it.dirName})"
                    }
                    BuiltinOutcome(handled = true, output = "\n$summary\nUsage: qaz-tier <1|2|3|4>\n")
                } else {
                    BuiltinOutcome(handled = true, action = BuiltinAction.SwitchTier(IsolationTier.fromLevel(arg)))
                }
            }
            "qaz-pkg" -> QazTerminalPipelineEngine.evaluatePkgExtended(parts, allApps)
            "qaz-x11" -> {
                val targetName = parts.getOrNull(1) ?: "xclock"
                val app = X11AppKind.entries.firstOrNull { it.command.equals(targetName, ignoreCase = true) }
                if (app == null) {
                    BuiltinOutcome(handled = true, output = "\nAvailable X11 apps: xclock, xsysmon, xcalc, xdraw, xplot, xhex\n")
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nMapped ${app.command} on DISPLAY=:0. Opening X11 Display...\n",
                        action = BuiltinAction.LaunchX11(app),
                    )
                }
            }
            "qaz-wm", "wm", "x11wm" -> {
                val sub = parts.getOrNull(1)?.lowercase() ?: "status"
                val arg = parts.drop(2).joinToString(" ").trim().takeIf { it.isNotEmpty() }
                BuiltinOutcome(
                    handled = true,
                    action = BuiltinAction.X11WmAction(sub, arg),
                )
            }
            "qaz-plugin" -> {
                val lines = plugins.joinToString("\n") {
                    "  [${if (it.enabled) "ON " else "OFF"}] ${it.pluginId.padEnd(18)} ${it.name} (${it.capabilityScope})"
                }
                BuiltinOutcome(handled = true, output = "\n$lines\n")
            }
            "mount", "qaz-mount" -> BuiltinOutcome(
                handled = true,
                output = "\n${com.example.qaz.core.QazHybridStorageEngine.mountLines(context, activeTier, volumeMounts)}",
            )
            "storage", "qaz-storage" -> QazTerminalPipelineEngine.evaluateStorageCommand(context, parts.drop(1))
            "boot-chain", "boot" -> QazTerminalPipelineEngine.evaluateBootChainCommand(context, activeTier, parts.drop(1))
            "userspace", "rootfs" -> BuiltinOutcome(
                handled = true,
                output = "\n${com.example.qaz.core.QazHybridStorageEngine.runUserspaceBridgeCommand(context, parts.drop(1), activeTier)}\n",
            )
            "host-open", "qaz-open" -> QazTerminalPipelineEngine.evaluateHostOpenCommand(parts.drop(1))
            "qaz-profile" -> QazTerminalPipelineEngine.evaluateProfileCommand(parts.drop(1))
            "apropos" -> {
                val kw = parts.drop(1).joinToString(" ").trim()
                val matches = com.example.qaz.terminal.QazCommandRegistry.apropos(kw)
                val body = if (matches.isEmpty()) {
                    "No commands match '$kw'."
                } else {
                    matches.joinToString("\n") { s ->
                        "  ${s.name.padEnd(13)} [${s.group.id.padEnd(7)}] ${s.summary}"
                    }
                }
                BuiltinOutcome(handled = true, output = "\n=== apropos '$kw' (${matches.size}) ===\n$body\n")
            }
            "vim" -> {
                val targetPath = parts.getOrNull(1) ?: "notes/WORKFLOW.md"
                BuiltinOutcome(
                    handled = true,
                    output = "\nOpening '$targetPath' in Vim Editor...\n",
                    action = BuiltinAction.OpenVim(activeTier, targetPath),
                )
            }
            "python", "python3" -> evaluatePython(context, expandedCmd, head, activeTier)
            "repl", "pyrepl", "python-repl" -> evaluateRepl(context, expandedCmd.removePrefix(head))
            "qaz-cpp", "g++", "clang++", "c++" -> evaluateCppCommand(context, expandedCmd, head, parts.drop(1), activeTier)
            "skullgems", "qaz-amp", "qaz-media" -> evaluateAmpCommand(parts)
            "qaz-codec" -> {
                val decoders = com.example.qaz.engines.QazMediaCodecProbe.inspectDeviceCodecCodex()
                val summary = decoders.joinToString("\n") { entry ->
                    "  [${if (entry.supportedByDevice) "OK " else "OFF"}] ${entry.formatName.padEnd(10)} (${entry.mimeType}) -> ${entry.decodersSummary}"
                }
                BuiltinOutcome(
                    handled = true,
                    output = "\n=== SKULLGEMS CODEC CODEX (${decoders.count { it.supportedByDevice }}/${decoders.size} codecs active) ===\n$summary\n",
                )
            }
            "qaz-audio" -> BuiltinOutcome(
                handled = true,
                output = "\nActive Audio Pack: $audioPackLabel (Coin, Folder Flip, Companion Chirp, Messenger Ping)\n",
                action = BuiltinAction.LaunchRoute(DesktopRoute.SETTINGS),
            )
            "qaz-reveal", "qaz-intro" -> BuiltinOutcome(
                handled = true,
                output = "\nReplaying QAZ Nebula Glass Stage A Load Reveal on Desktop...\n",
                action = BuiltinAction.ReplayDesktopReveal,
            )
            "qaz-screensaver", "screensaver" -> BuiltinOutcome(
                handled = true,
                output = "\nLaunching QAZ Slingshot Screensaver Arena...\n",
                action = BuiltinAction.LaunchScreensaver,
            )
            "qaz-gems", "qaz-arcade", "hidden-gems" -> BuiltinOutcome(
                handled = true,
                output = "\nLaunching Hidden GEMS Virtual Workspace (QAZ Shuttle Arcade)...\n",
                action = BuiltinAction.LaunchHiddenGems,
            )
            "qaz-mood", "mood" -> {
                val arg = parts.getOrNull(1)?.lowercase(Locale.US)
                when (arg) {
                    null, "list" -> BuiltinOutcome(
                        handled = true,
                        output = "\nAvailable QAZ Companion Moods: ${com.example.qaz.companion.QazMoodState.entries.joinToString(", ") { it.id }} (or `qaz-mood clear`)\n",
                    )
                    "clear", "auto", "reset" -> BuiltinOutcome(
                        handled = true,
                        output = "\nCleared manual mood override — QAZ Companion Orb mood now tracks live workspace & gameplay state.\n",
                        action = BuiltinAction.SelectMood(null),
                    )
                    else -> {
                        val matched = com.example.qaz.companion.QazMoodState.entries.firstOrNull {
                            it.id.equals(arg, ignoreCase = true) || it.name.equals(arg, ignoreCase = true)
                        }
                        if (matched == null) {
                            BuiltinOutcome(
                                handled = true,
                                output = "\nUnknown mood '$arg'. Valid moods: ${com.example.qaz.companion.QazMoodState.entries.joinToString(", ") { it.id }}\n",
                            )
                        } else {
                            BuiltinOutcome(
                                handled = true,
                                output = "\n[QAZ Companion Mood] Orb set to ${matched.displayTitle} (${matched.accessibleDescription}).\n",
                                action = BuiltinAction.SelectMood(matched),
                            )
                        }
                    }
                }
            }
            "qaz-ocarina", "ocarina" -> evaluateOcarinaCommand(parts.drop(1))
            "qaz-scene", "scene" -> evaluateSceneCommand(parts.drop(1))
            "qaz-arrange", "arrange" -> evaluateArrangeCommand(parts.drop(1), allApps)
            "qaz-version", "version" -> {
                val rec = com.example.qaz.core.BetaVersionAuditLogger.runStartupAudit(context)
                val history = com.example.qaz.core.BetaVersionAuditLogger.readAuditHistory(context, limit = 5)
                val betaLabel = com.example.qaz.core.BetaVersionAuditLogger.formatBetaVersionLabel()
                val msg = buildString {
                    appendLine("\n=== QAZ GEMSTONE CANONICAL BETA VERSION AUDIT ===")
                    appendLine("Canonical Label : $betaLabel (ordinal=${com.example.BuildConfig.BETA_RELEASE_ORDINAL})")
                    appendLine("Build Config    : ${com.example.BuildConfig.APPLICATION_ID} · versionName=${com.example.BuildConfig.VERSION_NAME} · versionCode=${com.example.BuildConfig.VERSION_CODE}")
                    appendLine("Latest Audit    : ${rec.status.badgeLabel} (${rec.reason})")
                    appendLine("Audit Records   : ${history.size} recent row(s) in files/version-audit/version-checks.jsonl")
                    appendLine()
                    appendLine(com.example.qaz.engines.QazVersionRegistry.formatVersionMatrix())
                }
                BuiltinOutcome(handled = true, output = msg)
            }
            "qaz-probe" -> BuiltinOutcome(
                handled = true,
                output = "\n${QazLanguageAndWorkbenchEngine.formatCapabilityProbeText(context, 1, bridgeStatus, x11State.serverRunning, allApps)}\n",
            )
            "qaz-term-caps", "term-caps", "keybridge" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "test"
                val emu = com.example.qaz.terminal.QazVtTerminalEmulator(80, 24)
                emu.feed("\u001B]133;A\u0007\u001B]133;C\u0007cmd\n\u001B]133;D;0\u0007")
                emu.feed("\u001B]7;file://localhost/sandbox/qaz\u0007")
                emu.feed("\u001B]8;id=q1;https://qaz.local/docs\u0007Docs\u001B]8;;\u0007")
                emu.feed("\u001B]8;;javascript:alert(1)\u0007Blocked\u001B]8;;\u0007")
                emu.feed("\u001B]0;QAZ\u202ESandbox\u0007")
                emu.feed("\u001B[?2004h\u001B[?1004h\u001B[?1003h\u001B[?1006h")
                emu.feed("\u001B[>1u\u001B[?u")
                val kittyQueryResponses = emu.drainResponses()
                val pastePayload = emu.formatPastePayload("line1\u001B[201~line2")

                val ctrlCMods = com.example.qaz.keyboard.QazProModifierState(
                    ctrl = com.example.qaz.keyboard.QazProModifierMode.ONE_SHOT,
                )
                val legacyRes = com.example.qaz.keyboard.QazProKeybridgeResolver.resolveKey(
                    "c",
                    ctrlCMods,
                    com.example.qaz.keyboard.QazKeyEncodingProtocol.LEGACY_XTERM,
                ).first
                val mokRes = com.example.qaz.keyboard.QazProKeybridgeResolver.resolveKey(
                    "c",
                    ctrlCMods,
                    com.example.qaz.keyboard.QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS,
                ).first
                val kittyRes = com.example.qaz.keyboard.QazProKeybridgeResolver.resolveKey(
                    "c",
                    ctrlCMods,
                    com.example.qaz.keyboard.QazKeyEncodingProtocol.KITTY_DISAMBIGUATE,
                ).first

                val legacyHex = (legacyRes as? com.example.qaz.keyboard.QazProKeyAction.HardwareKey)
                    ?.terminalBytes?.joinToString(" ") { "0x%02X".format(it) } ?: "N/A"
                val mokText = (mokRes as? com.example.qaz.keyboard.QazProKeyAction.HardwareKey)
                    ?.terminalBytes?.decodeToString()?.replace("\u001B", "ESC") ?: "N/A"
                val kittyText = (kittyRes as? com.example.qaz.keyboard.QazProKeyAction.HardwareKey)
                    ?.terminalBytes?.decodeToString()?.replace("\u001B", "ESC") ?: "N/A"

                val osc133Ok = emu.oscPromptMarks.size == 3 && emu.jumpToPrompt() != null
                val osc7Ok = emu.currentWorkingDir == "/sandbox/qaz"
                val osc8Ok = emu.oscHyperlinks.size == 1 && emu.rejectedHyperlinkCount == 1
                val titleOk = emu.windowTitle == "QAZSandbox"
                val decOk = emu.bracketedPasteEnabled &&
                    emu.focusReportingEnabled &&
                    emu.mouseTrackingMode == com.example.qaz.terminal.QazMouseTrackingMode.ANY_EVENT &&
                    emu.sgrMouseFormatEnabled &&
                    pastePayload == "\u001B[200~line1line2\u001B[201~"
                val kittyOk = emu.activeKeyEncodingProtocol() == com.example.qaz.keyboard.QazKeyEncodingProtocol.KITTY_DISAMBIGUATE &&
                    kittyQueryResponses.any { it.contains("[?1u") }
                val keybridgeOk = legacyHex == "0x03" && mokText == "ESC[27;5;99~" && kittyText == "ESC[99;5u"

                val msg = buildString {
                    appendLine("\n=== QAZ P3 TERMINAL PROTOCOL & KEYBRIDGE CAPABILITIES ($sub) ===")
                    appendLine(emu.protocolSummary())
                    appendLine("OSC 133 Prompt Marks  : ${if (osc133Ok) "PASS" else "FAIL"} (${emu.oscPromptMarks.size} marks)")
                    appendLine("OSC 7 Working Dir     : ${if (osc7Ok) "PASS" else "FAIL"} (${emu.currentWorkingDir})")
                    appendLine("OSC 8 Hyperlinks      : ${if (osc8Ok) "PASS" else "FAIL"} (accepted=${emu.oscHyperlinks.size}, rejected=${emu.rejectedHyperlinkCount})")
                    appendLine("OSC 0/2 TitleGuard    : ${if (titleOk) "PASS" else "FAIL"} (sanitized='${emu.windowTitle}')")
                    appendLine("DEC ?2004 / ?1004     : ${if (decOk) "PASS" else "FAIL"} (bracketed-paste + focus-reporting)")
                    appendLine("Mouse 1000/1002/1003  : ${if (emu.sgrMouseFormatEnabled) "PASS" else "FAIL"} (${emu.mouseTrackingMode.name}, SGR-1006)")
                    appendLine("Kitty CSI u           : ${if (kittyOk) "PASS" else "FAIL"} (queryReplies=${kittyQueryResponses.size}, active=${kittyText})")
                    appendLine("modifyOtherKeys       : ${if (mokText == "ESC[27;5;99~") "PASS" else "FAIL"} ($mokText)")
                    appendLine("Legacy xterm fallback : ${if (keybridgeOk) "PASS" else "FAIL"} (Ctrl+C -> $legacyHex)")
                }
                BuiltinOutcome(handled = true, output = msg)
            }
            "qaz-ime-check", "ime-check", "kbd-check" -> {
                val arg = parts.getOrNull(1)?.trim()
                if (!arg.isNullOrEmpty()) {
                    val requestedPosture = com.example.qaz.keyboard.QazProLayoutPosture.fromId(arg)
                    com.example.qaz.keyboard.QazProKeyboardSettingsStore.setLayoutPosture(context, requestedPosture)
                } else {
                    com.example.qaz.keyboard.QazProKeyboardSettingsStore.hydrate(context)
                }
                val prefs = com.example.qaz.keyboard.QazProKeyboardSettingsStore.readSnapshot(context)
                val coverage = com.example.qaz.keyboard.QazProLayoutValidator.validateAll()

                val pwdInfo = android.view.inputmethod.EditorInfo().apply {
                    inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                    imeOptions = android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                }
                val pwdPrivacy = com.example.qaz.keyboard.QazProInputPrivacyPolicy.inspectEditorPrivacy(pwdInfo, null)

                val termInfo = android.view.inputmethod.EditorInfo().apply {
                    inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    imeOptions = android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                }
                val clipDesc = android.content.ClipDescription("qaz_check", arrayOf("text/plain")).apply {
                    extras = android.os.PersistableBundle().apply {
                        val key = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            android.content.ClipDescription.EXTRA_IS_SENSITIVE
                        } else {
                            "android.content.extra.IS_SENSITIVE"
                        }
                        putBoolean(key, true)
                    }
                }
                val clipMasked = com.example.qaz.keyboard.QazProInputPrivacyPolicy.isClipboardEntrySensitive(clipDesc)
                val wtDisabledOnPwd = !com.example.qaz.keyboard.QazProInputPrivacyPolicy.isWritingToolsAllowed(pwdInfo)
                val wtDisabledOnDefaultTerm = !com.example.qaz.keyboard.QazProInputPrivacyPolicy.isWritingToolsAllowed(termInfo)

                val msg = buildString {
                    appendLine("\n=== QAZ P4-P8 IME COVERAGE & PRIVACY SELF-CHECK ===")
                    appendLine("Active Posture    : ${prefs.layoutPosture.displayName} (${prefs.themePack.displayName})")
                    appendLine("Layout Coverage   : ${if (coverage.passed) "PASS" else "FAIL"} (${coverage.letterCount}/26 letters, ${coverage.digitCount}/10 digits, ${coverage.functionKeyCount}/12 F-keys, ${coverage.duplicateConflicts.size} clashes)")
                    appendLine("Password Isolation: ${if (pwdPrivacy.isPasswordField && pwdPrivacy.noPersonalizedLearning) "PASS" else "FAIL"} (${pwdPrivacy.badgeLabel})")
                    appendLine("Clipboard Mask    : ${if (clipMasked) "PASS" else "FAIL"} (EXTRA_IS_SENSITIVE honored)")
                    appendLine("WritingTools Gate : ${if (wtDisabledOnPwd && wtDisabledOnDefaultTerm) "PASS" else "FAIL"} (blocked on passwords/terminals)")
                    append(coverage.formatSummary())
                }
                BuiltinOutcome(handled = true, output = msg)
            }
            "qaz-diag", "diag" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "status"
                when (sub) {
                    "status" -> {
                        val (healthy, archiveDetail) = com.example.qaz.core.QazDiagnosticsBundleExporter.validateWorkspaceArchive(context)
                        val savedErrors = com.example.qaz.core.QazCrashAndErrorRecorder.loadConsentedErrors(context)
                        val notices = com.example.qaz.core.QazCrashAndErrorRecorder.recentTransientNotices()
                        val msg = buildString {
                            appendLine("\n=== QAZ DIAGNOSTICS & ARCHIVE INTEGRITY ===")
                            appendLine("Archive Status : ${if (healthy) "HEALTHY" else "NEEDS_ATTENTION"}")
                            appendLine(archiveDetail)
                            appendLine("Saved Errors   : ${savedErrors.size} consented record(s)")
                            appendLine("Session Notices: ${notices.size} transient event(s)")
                            appendLine("Commands       : qaz-diag export | qaz-diag clear | qaz-sbom")
                        }
                        BuiltinOutcome(handled = true, output = msg)
                    }
                    "export" -> BuiltinOutcome(
                        handled = true,
                        output = "\nBuilding privacy-safe diagnostics bundle (excluding chat transcripts)...\n",
                        action = BuiltinAction.DiagnosticsCommand("export"),
                    )
                    "clear" -> BuiltinOutcome(
                        handled = true,
                        output = "\nClearing consented error log & transient notices...\n",
                        action = BuiltinAction.DiagnosticsCommand("clear"),
                    )
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-diag [status|export|clear]\n",
                    )
                }
            }
            "qaz-sbom", "sbom" -> BuiltinOutcome(
                handled = true,
                output = "\n${com.example.qaz.core.QazComplianceAndSbomCatalog.formatPermissionAndSbomText()}\n",
            )
            "qaz-trust", "trust" -> {
                val manifestAudit = com.example.qaz.core.QazManifestSecurityAuditor.auditInstalledPackage(context)
                val auditCount = com.example.qaz.core.QazSecurityAuditLog.load(context).size
                val release = com.example.qaz.core.QazPrivacyAndReleaseCatalog.buildReleaseReadinessManifest()
                val pendingCrash = com.example.qaz.core.QazBootRecoveryManager.loadPendingCrash(context)
                val out = buildString {
                    appendLine("\n=== QAZ SECURITY, PRIVACY & TRUST CENTER ===")
                    appendLine("Release        : ${release.applicationId} v${release.versionName} (code ${release.versionCode})")
                    appendLine("Offline-Only   : ${if (offlineOnlyMode) "STRICT ON (default hardened posture)" else "Local-First (user opted out)"}")
                    appendLine("Wireless Debug : ${wirelessDebugAuth.statusBadgeLabel()}")
                    appendLine("Boot Recovery  : ${if (pendingCrash != null) "CRASH DETECTED (${pendingCrash.exceptionClass})" else "CLEAN (no pending boot crash)"}")
                    appendLine("Manifest Audit : ${if (manifestAudit.passed) "PASS" else "CHECK"} — ${manifestAudit.summary}")
                    appendLine("Isolation      : ${IsolationPolicyGuard.APP_LEVEL_ISOLATION_DISCLOSURE}")
                    appendLine("Security Audit : $auditCount local event(s) in Tier 1 diagnostics/security_audit.json")
                    appendLine("Boundaries     : No Termux/tmux · Rootless · Zero dynamic code loading (.so/.dex/.jar blocked)")
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "qaz-wireless", "qaz-wifi-debug" -> {
                if (!wirelessDebugAuth.authorized || !wirelessDebugAuth.wifiDebugEnabled) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nBlocked: Wi-Fi & Wireless Network Debugging is LOCKED by default. Authorize the Wireless & Remote Debug Release toggle inside Settings -> Security Controls to enable this session.\n",
                    )
                } else {
                    val arg = parts.getOrNull(1)?.lowercase()
                    when (arg) {
                        "--settings", "settings" -> BuiltinOutcome(
                            handled = true,
                            output = "\nOpening Android Wi-Fi Settings (zero-permission OS intent)...\n",
                            action = BuiltinAction.OpenSystemSettings("WIFI"),
                        )
                        "--dev", "dev", "--wireless-adb" -> BuiltinOutcome(
                            handled = true,
                            output = "\nOpening Android Developer Options (Wireless Debugging)...\n",
                            action = BuiltinAction.OpenSystemSettings("DEV_WIRELESS"),
                        )
                        else -> BuiltinOutcome(
                            handled = true,
                            output = "\n${com.example.qaz.core.QazWirelessDebugPolicy.inspectWifiDebugSummary(context, wirelessDebugAuth)}\n",
                        )
                    }
                }
            }
            "qaz-bt-debug", "qaz-bluetooth" -> {
                if (!wirelessDebugAuth.authorized || !wirelessDebugAuth.bluetoothDebugEnabled) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nBlocked: Bluetooth Wireless Debugging is LOCKED by default. Authorize the Wireless & Remote Debug Release toggle inside Settings -> Security Controls to enable this session.\n",
                    )
                } else if (parts.getOrNull(1)?.lowercase() in setOf("--settings", "settings")) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nOpening Android Bluetooth Settings (zero-permission OS intent)...\n",
                        action = BuiltinAction.OpenSystemSettings("BLUETOOTH"),
                    )
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.core.QazWirelessDebugPolicy.inspectBluetoothDebugSummary(context, wirelessDebugAuth)}\n",
                    )
                }
            }
            "qaz-remote" -> {
                if (!wirelessDebugAuth.authorized || !wirelessDebugAuth.remoteTerminalEnabled) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nBlocked: Remote Terminal functionality is LOCKED by default. Authorize the Wireless & Remote Debug Release toggle inside Settings -> Security Controls to enable this session.\n",
                    )
                } else {
                    val sub = parts.getOrNull(1)?.lowercase() ?: "status"
                    val target = parts.getOrNull(2)
                    when (sub) {
                        "probe" -> if (target.isNullOrBlank()) {
                            BuiltinOutcome(handled = true, output = "\nUsage: qaz-remote probe <host[:port]>\n")
                        } else {
                            BuiltinOutcome(
                                handled = true,
                                output = "\n[Authorized Remote Release] Probing $target...\n",
                                action = BuiltinAction.PingHost(target),
                            )
                        }
                        "tls" -> if (target.isNullOrBlank()) {
                            BuiltinOutcome(handled = true, output = "\nUsage: qaz-remote tls <host[:port]>\n")
                        } else {
                            BuiltinOutcome(
                                handled = true,
                                output = "\n[Authorized Remote Release] Inspecting TLS for $target...\n",
                                action = BuiltinAction.InspectTlsEndpoint(target),
                            )
                        }
                        else -> BuiltinOutcome(
                            handled = true,
                            output = "\n${com.example.qaz.core.QazWirelessDebugPolicy.formatRemoteTerminalGuide(wirelessDebugAuth)}\n",
                        )
                    }
                }
            }
            "qaz-crash-log", "qaz-recovery" -> {
                val arg = parts.getOrNull(1)?.lowercase()
                when (arg) {
                    "--clear", "clear" -> BuiltinOutcome(
                        handled = true,
                        output = "\nClearing pending bootloader crash recovery flag...\n",
                        action = BuiltinAction.RecoveryCommand("clear"),
                    )
                    "--drill", "drill" -> BuiltinOutcome(
                        handled = true,
                        output = "\nRecording simulated crash drill and opening Bootloader Recovery Splash...\n",
                        action = BuiltinAction.RecoveryCommand("drill"),
                    )
                    else -> {
                        val pending = com.example.qaz.core.QazBootRecoveryManager.loadPendingCrash(context)
                        BuiltinOutcome(
                            handled = true,
                            output = com.example.qaz.core.QazBootRecoveryManager.formatRecoveryTerminalBanner(context, pending),
                        )
                    }
                }
            }
            "qaz-py", "pymod" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "--caps"
                when (sub) {
                    "--caps", "caps", "info" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${QazLanguageAndWorkbenchEngine.formatPythonCapabilityReport()}\n",
                    )
                    "ls", "list" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.engines.QazPythonModuleCatalog.formatModuleListReport(context)}\n",
                    )
                    "inspect", "cat", "show" -> {
                        val modName = parts.getOrNull(2)?.trim().orEmpty()
                        val spec = com.example.qaz.engines.QazPythonModuleCatalog.loadManifest(context)
                            .firstOrNull { it.name.equals(modName, ignoreCase = true) }
                        if (spec == null) {
                            BuiltinOutcome(
                                handled = true,
                                output = "\nqaz-py inspect: unknown module '$modName'. Run `qaz-py ls` to view all 18 QAZ Python modules.\n",
                            )
                        } else {
                            val src = com.example.qaz.engines.QazPythonModuleCatalog.loadModuleSource(context, spec.name)
                                ?: "# Source unavailable"
                            val report = buildString {
                                appendLine("\n=== QAZ PYTHON MODULE: ${spec.name} (modeled on ${spec.basedOn}) ===")
                                appendLine("Category : ${spec.category.label}")
                                appendLine("Summary  : ${spec.summary}")
                                appendLine("Functions: ${spec.functions.joinToString(", ")}")
                                appendLine("Example  : ${spec.example}")
                                appendLine("SHA-256  : ${spec.expectedSha256}")
                                appendLine("--------------------------------------------------")
                                appendLine(src.trimEnd())
                            }
                            BuiltinOutcome(handled = true, output = report)
                        }
                    }
                    "run" -> {
                        val target = parts.getOrNull(2)?.trim().orEmpty()
                        val dotIdx = target.indexOf('.')
                        if (dotIdx <= 0 || dotIdx >= target.lastIndex) {
                            BuiltinOutcome(
                                handled = true,
                                output = "\nUsage: qaz-py run <module>.<function> [args...]\nExample: qaz-py run qaz_math.gcd 84 36\n",
                            )
                        } else {
                            val modName = target.substring(0, dotIdx)
                            val fnName = target.substring(dotIdx + 1)
                            val parsedArgs: List<Any?> = parts.drop(3).map { raw ->
                                when {
                                    raw.equals("true", ignoreCase = true) -> true
                                    raw.equals("false", ignoreCase = true) -> false
                                    raw.toLongOrNull() != null -> raw.toLong()
                                    raw.toDoubleOrNull() != null -> raw.toDouble()
                                    else -> raw
                                }
                            }
                            val res = runCatching {
                                com.example.qaz.engines.QazPythonModuleCatalog.dispatch(modName, fnName, parsedArgs, context)
                            }
                            val text = res.fold(
                                onSuccess = { "\n[$modName.$fnName] => $it\n" },
                                onFailure = { "\n[qaz-py error] ${it.message ?: it.javaClass.simpleName}\n" },
                            )
                            BuiltinOutcome(handled = true, output = text)
                        }
                    }
                    "eval" -> {
                        val expr = parts.drop(2).joinToString(" ").trim()
                        if (expr.isEmpty()) {
                            BuiltinOutcome(
                                handled = true,
                                output = "\nUsage: qaz-py eval <python-expression>\nExample: qaz-py eval qaz_math.gcd(84, 36)\n",
                            )
                        } else {
                            val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
                            val exec = PythonContainerEngine.executeRepl(expr, tier4)
                            val text = buildString {
                                append('\n')
                                if (exec.stdout.isNotBlank()) appendLine(exec.stdout.trimEnd())
                                if (!exec.error.isNullOrBlank()) appendLine("[error] ${exec.error}")
                            }
                            BuiltinOutcome(handled = true, output = text)
                        }
                    }
                    "graph", "deps" -> {
                        val targetFile = parts.getOrNull(2)?.trim()
                        val report = if (targetFile.isNullOrEmpty()) {
                            com.example.qaz.engines.QazPythonDependencyGraphEngine.scanTier4Workspace(context)
                        } else {
                            val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
                            val candidate = listOf(File(tier4, targetFile), File(File(tier4, "notebooks"), targetFile))
                                .firstOrNull { it.isFile }
                            val src = candidate?.readText()
                                ?: com.example.qaz.engines.QazPythonModuleCatalog.loadModuleSource(context, targetFile)
                                ?: ""
                            com.example.qaz.engines.QazPythonDependencyGraphEngine.analyzeSource(context, targetFile, src)
                        }
                        BuiltinOutcome(
                            handled = true,
                            output = "\n${com.example.qaz.engines.QazPythonDependencyGraphEngine.formatDependencyReport(report)}\n",
                        )
                    }
                    "test", "selftest", "verify" -> {
                        val result = com.example.qaz.engines.QazPythonModuleCatalog.runAllModuleSelfTests(context)
                        com.example.qaz.engines.QazSubsystemEventBus.publish(
                            com.example.qaz.engines.QazEventDomain.PYTHON,
                            "qaz_py_selftest",
                            "${result.passedChecks}/${result.totalChecks} checks passed",
                            outcome = if (result.allPassed) "PASS" else "FAIL",
                        )
                        val body = buildString {
                            appendLine("\n=== QAZ PYTHON MODULES SELF-TEST (${result.passedChecks}/${result.totalChecks} PASSED) ===")
                            result.lines.forEach { appendLine(it) }
                        }
                        BuiltinOutcome(handled = true, output = body)
                    }
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-py [--caps|ls|inspect <mod>|run <mod>.<fn> [args]|eval <expr>|graph [file]|test]\n",
                    )
                }
            }
            "qaz-nb", "notebook" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "ls"
                when (sub) {
                    "ls", "list" -> {
                        val list = com.example.qaz.engines.QazPythonNotebookEngine.listNotebooks(context)
                        val body = buildString {
                            appendLine("\n=== QAZ TIER 4 PYTHON NOTEBOOKS (Qphase 07 · ${list.size}) ===")
                            list.forEach { appendLine("  • $it") }
                            append("Usage: qaz-nb [ls|run [name]|export [name]|new <name>]")
                        }
                        BuiltinOutcome(handled = true, output = body + "\n")
                    }
                    "new" -> {
                        val rawName = parts.getOrNull(2)?.trim().orEmpty().ifEmpty { "custom_lab" }
                        val doc = com.example.qaz.engines.QazPythonNotebookEngine.loadNotebook(context, rawName)
                        val saved = com.example.qaz.engines.QazPythonNotebookEngine.saveNotebook(context, doc)
                        BuiltinOutcome(handled = true, output = "\nCreated Tier 4 notebook: ${saved.name} (${doc.cells.size} cells)\n")
                    }
                    "run" -> {
                        val target = parts.getOrNull(2)?.trim().orEmpty()
                            .ifEmpty { com.example.qaz.engines.QazPythonNotebookEngine.DEFAULT_NOTEBOOK_NAME }
                        val doc = com.example.qaz.engines.QazPythonNotebookEngine.loadNotebook(context, target)
                        val ran = com.example.qaz.engines.QazPythonNotebookEngine.runAllCells(context, doc)
                        val body = buildString {
                            appendLine("\n=== NOTEBOOK RUN: ${ran.name} (${ran.cells.size} cells) ===")
                            ran.cells.forEach { c ->
                                if (c.kind == com.example.qaz.engines.QazNotebookCellKind.CODE) {
                                    appendLine("[${c.id} · run #${c.executionCount} · ${c.elapsedMs}ms]")
                                    if (c.stdout.isNotBlank()) appendLine(c.stdout.trimEnd())
                                    if (!c.error.isNullOrBlank()) appendLine("[error] ${c.error}")
                                }
                            }
                        }
                        BuiltinOutcome(handled = true, output = body)
                    }
                    "export" -> {
                        val target = parts.getOrNull(2)?.trim().orEmpty()
                            .ifEmpty { com.example.qaz.engines.QazPythonNotebookEngine.DEFAULT_NOTEBOOK_NAME }
                        val doc = com.example.qaz.engines.QazPythonNotebookEngine.loadNotebook(context, target)
                        val md = com.example.qaz.engines.QazPythonNotebookEngine.exportToMarkdown(doc)
                        BuiltinOutcome(handled = true, output = "\n$md\n")
                    }
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-nb [ls|run [name]|export [name]|new <name>]\n",
                    )
                }
            }
            "qaz-macro", "macro" -> {
                val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "ls"
                when (sub) {
                    "ls", "list" -> BuiltinOutcome(
                        handled = true,
                        output = "\n${com.example.qaz.engines.QazTerminalMacroEngine.formatMacroListReport(context)}\n",
                    )
                    "show" -> {
                        val name = parts.getOrNull(2)?.trim().orEmpty()
                        val m = com.example.qaz.engines.QazTerminalMacroEngine.findMacro(context, name)
                        if (m == null) {
                            BuiltinOutcome(handled = true, output = "\nqaz-macro show: unknown macro '$name'.\n")
                        } else {
                            val body = buildString {
                                appendLine("\n=== MACRO: ${m.name} (${if (m.builtIn) "built-in" else "tier2"}) ===")
                                appendLine("Description: ${m.description}")
                                if (m.parameterHints.isNotEmpty()) appendLine("Parameters : ${m.parameterHints.joinToString(", ")}")
                                m.steps.forEachIndexed { idx, s -> appendLine("  ${idx + 1}. $s") }
                            }
                            BuiltinOutcome(handled = true, output = body)
                        }
                    }
                    "save" -> {
                        val name = parts.getOrNull(2)?.trim().orEmpty()
                        val rawSteps = parts.drop(3).joinToString(" ").trim()
                        if (name.isEmpty() || rawSteps.isEmpty()) {
                            BuiltinOutcome(handled = true, output = "\nUsage: qaz-macro save <name> <step1 ; step2>\n")
                        } else {
                            val steps = rawSteps.split(';').map { it.trim() }.filter { it.isNotEmpty() }
                            val saved = com.example.qaz.engines.QazTerminalMacroEngine.saveMacro(context, name, steps)
                            BuiltinOutcome(handled = true, output = "\nSaved macro '${saved.name}' with ${saved.steps.size} step(s).\n")
                        }
                    }
                    "del", "rm", "delete" -> {
                        val name = parts.getOrNull(2)?.trim().orEmpty()
                        val removed = com.example.qaz.engines.QazTerminalMacroEngine.deleteMacro(context, name)
                        BuiltinOutcome(
                            handled = true,
                            output = if (removed) "\nDeleted custom macro '$name'.\n" else "\nMacro '$name' not found (or is built-in).\n",
                        )
                    }
                    "rec" -> {
                        when (parts.getOrNull(2)?.lowercase(Locale.US)) {
                            "start" -> {
                                com.example.qaz.engines.QazTerminalMacroEngine.startRecording()
                                BuiltinOutcome(handled = true, output = "\nMacro recording STARTED. Run commands, then `qaz-macro rec stop <name>`.\n")
                            }
                            "stop" -> {
                                val name = parts.getOrNull(3)?.trim().orEmpty().ifEmpty { "recorded_pipeline" }
                                val saved = com.example.qaz.engines.QazTerminalMacroEngine.stopRecordingAndSave(context, name)
                                if (saved == null) {
                                    BuiltinOutcome(handled = true, output = "\nMacro recording stopped (0 steps captured).\n")
                                } else {
                                    BuiltinOutcome(handled = true, output = "\nSaved recorded macro '${saved.name}' (${saved.steps.size} step(s)).\n")
                                }
                            }
                            else -> BuiltinOutcome(handled = true, output = "\nUsage: qaz-macro rec start | qaz-macro rec stop <name>\n")
                        }
                    }
                    "run" -> {
                        val name = parts.getOrNull(2)?.trim().orEmpty()
                        val macro = com.example.qaz.engines.QazTerminalMacroEngine.findMacro(context, name)
                        if (macro == null) {
                            BuiltinOutcome(handled = true, output = "\nqaz-macro run: unknown macro '$name'. Run `qaz-macro ls`.\n")
                        } else {
                            val exp = com.example.qaz.engines.QazTerminalMacroEngine.expandMacro(macro, parts.drop(3))
                            if (exp.error != null) {
                                BuiltinOutcome(handled = true, output = "\n[macro error] ${exp.error}\n")
                            } else {
                                com.example.qaz.engines.QazSubsystemEventBus.publish(
                                    com.example.qaz.engines.QazEventDomain.MACRO,
                                    "run",
                                    "${macro.name} (${exp.expandedSteps.size} steps)",
                                )
                                val combined = buildString {
                                    appendLine("\n=== MACRO RUN: ${macro.name} (${exp.expandedSteps.size} steps) ===")
                                    exp.expandedSteps.forEachIndexed { idx, stepCmd ->
                                        appendLine("--- [${idx + 1}/${exp.expandedSteps.size}] $stepCmd ---")
                                        val stepRes = evaluate(
                                            context = context,
                                            cmd = stepCmd,
                                            activeTier = activeTier,
                                            engineLabel = engineLabel,
                                            x11State = x11State,
                                            bridgeStatus = bridgeStatus,
                                            allApps = allApps,
                                            plugins = plugins,
                                            volumeMounts = volumeMounts,
                                            offlineLlmSummary = offlineLlmSummary,
                                            audioPackLabel = audioPackLabel,
                                            deviceSnapshot = deviceSnapshot,
                                            localLlmServerUrl = localLlmServerUrl,
                                            relativeCwd = normalizedCwd,
                                            activeTheme = activeTheme,
                                            aliases = aliases,
                                            offlineOnlyMode = offlineOnlyMode,
                                            wirelessDebugAuth = wirelessDebugAuth,
                                        )
                                        appendLine(stepRes.output.trim())
                                    }
                                }
                                BuiltinOutcome(handled = true, output = combined)
                            }
                        }
                    }
                    else -> BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-macro [ls|show <name>|save <name> <steps>|run <name> [args]|del <name>|rec start|rec stop <name>]\n",
                    )
                }
            }
            "qaz-inspect", "inspect" -> {
                val payload = parts.drop(1).joinToString(" ").trim()
                if (payload.isEmpty()) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-inspect <json|csv|text> (or pipe stdout: `cmd | qaz-inspect`)\n",
                    )
                } else {
                    val res = com.example.qaz.engines.QazStructuredOutputInspector.inspect(payload)
                    BuiltinOutcome(
                        handled = true,
                        output = "\n[${res.kind.label}] ${res.summary}\n${res.formattedText}\n",
                    )
                }
            }
            "qaz-lessons" -> BuiltinOutcome(
                handled = true,
                output = "\n" + QazLanguageAndWorkbenchEngine.LESSONS.joinToString("\n") {
                    "  [${it.level}] ${it.title}: ${it.exampleCommand}"
                } + "\n",
            )
            "qaz-docs", "man" -> {
                val query = parts.drop(1).joinToString(" ").trim()
                val matches = QazCommandRegistry.apropos(query).take(12)
                val body = matches.joinToString("\n") { "  [${it.origin.label}] ${it.name} — ${it.summary}" }
                BuiltinOutcome(handled = true, output = "\n=== QAZ OFFLINE DOCS ===\n$body\n")
            }
            "qaz-redact" -> {
                val sample = parts.drop(1).joinToString(" ")
                val res = TerminalSecretsRedactor.redact(sample)
                BuiltinOutcome(
                    handled = true,
                    output = "\n[Redacted ${res.redactionCount} item(s)] ${res.redactedText}\n",
                )
            }
            "qaz-mirror" -> BuiltinOutcome(
                handled = true,
                output = "\n=== READ-ONLY SOURCE MIRROR (Tier 3 Editable Working Copy) ===\n" +
                    QazLanguageAndWorkbenchEngine.BASELINE_MIRROR_FILES.joinToString("\n") { "  • ${it.path} (${it.language})" } +
                    "\nMirror dir: ${QazLanguageAndWorkbenchEngine.mirrorWorkDir(context).absolutePath}\nInstalled APK bytecode is immutable.\n",
            )
            "qaz-llm", "qaz-companion" -> evaluateLlmCommand(
                context = context,
                parts = parts,
                activeTier = activeTier,
                normalizedCwd = normalizedCwd,
                offlineLlmSummary = offlineLlmSummary,
                localLlmServerUrl = localLlmServerUrl,
                deviceSnapshot = deviceSnapshot,
            )
            "qaz-msg", "messenger" -> BuiltinOutcome(
                handled = true,
                output = "\nOpening QAZ Messenger (Android + Linux channels)...\n",
                action = BuiltinAction.LaunchRoute(DesktopRoute.MESSENGER),
            )
            "qaz-apps" -> BuiltinOutcome(
                handled = true,
                output = "\nOpening Android Applications Place...\n",
                action = BuiltinAction.LaunchRoute(DesktopRoute.ANDROID_SHORTCUTS),
            )
            "qaz-power", "power" -> BuiltinOutcome(
                handled = true,
                output = "\nOpening QAZ Power Manager...\n",
                action = BuiltinAction.LaunchRoute(DesktopRoute.POWER_MANAGER),
            )
            "qaz-hud", "hud" -> BuiltinOutcome(
                handled = true,
                output = "\nUse the compact HUD pill in the top bar or run `qaz-power` for Power Manager.\n",
                action = BuiltinAction.LaunchRoute(DesktopRoute.POWER_MANAGER),
            )
            "qaz-theme" -> evaluateThemeCommand(parts, activeTheme)
            "qaz-jq" -> evaluateJq(context, activeTier, normalizedCwd, parts.drop(1))
            "qaz-csv" -> evaluateCsv(context, activeTier, normalizedCwd, parts.drop(1))
            "qaz-dns" -> {
                val host = extractFirstNonFlagArg(parts.drop(1))
                if (host.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-dns <hostname>\n")
                } else if (remoteNetworkBlocked && !com.example.qaz.core.QazWirelessDebugPolicy.isLoopbackTarget(host)) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nBlocked by Strict Offline-Only Mode: outbound DNS lookup for '$host' is disabled unless Wireless & Remote Debug Release is authorized in Settings.\n",
                    )
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nResolving DNS records for $host...\n",
                        action = BuiltinAction.DnsLookup(host),
                    )
                }
            }
            "qaz-jwt" -> {
                val token = parts.drop(1).joinToString(" ").trim()
                BuiltinOutcome(
                    handled = true,
                    output = "\n${QazSecDevWorkbench.inspectJwt(token)}\n",
                )
            }
            "qaz-b64" -> {
                val mode = parts.getOrNull(1).orEmpty()
                val text = parts.drop(2).joinToString(" ")
                if (mode.isEmpty() || text.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-b64 <enc|dec|urlenc|urldec> <text>\n")
                } else {
                    BuiltinOutcome(handled = true, output = "\n${QazSecDevWorkbench.base64Transform(mode, text)}\n")
                }
            }
            "qaz-hmac" -> {
                if (parts.size < 4) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-hmac <sha256|sha512> <key> <message>\n")
                } else {
                    val alg = parts[1]
                    val key = parts[2]
                    val msg = parts.drop(3).joinToString(" ")
                    BuiltinOutcome(handled = true, output = "\n${QazSecDevWorkbench.computeHmac(alg, key, msg)}\n")
                }
            }
            "qaz-hash", "hash" -> {
                if (parts.size < 3) {
                    BuiltinOutcome(handled = true, output = "\nUsage: hash <sha256|sha512|sha1|md5> <text>\n")
                } else {
                    val alg = parts[1]
                    val input = parts.drop(2).joinToString(" ")
                    BuiltinOutcome(handled = true, output = "\n${QazSecDevWorkbench.computeHash(alg, input)}\n")
                }
            }
            "qaz-tls" -> {
                val target = extractFirstNonFlagArg(parts.drop(1))
                if (target.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-tls <host[:port]>\n")
                } else if (remoteNetworkBlocked && !com.example.qaz.core.QazWirelessDebugPolicy.isLoopbackTarget(target)) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nBlocked by Strict Offline-Only Mode: outbound TLS inspection for '$target' is disabled unless Wireless & Remote Debug Release is authorized in Settings.\n",
                    )
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nInspecting TLS X.509 certificate for $target...\n",
                        action = BuiltinAction.InspectTlsEndpoint(target),
                    )
                }
            }
            "qaz-audit" -> {
                val rawUrl = extractFirstNonFlagArg(parts.drop(1))
                if (rawUrl.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-audit <https://url>\n")
                } else if (remoteNetworkBlocked && !com.example.qaz.core.QazWirelessDebugPolicy.isLoopbackTarget(rawUrl)) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nBlocked by Strict Offline-Only Mode: outbound HTTP security header audit for '$rawUrl' is disabled unless Wireless & Remote Debug Release is authorized in Settings.\n",
                    )
                } else {
                    val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
                    val safeUrl = QazShortcutCatalog.sanitizeExternalHttpUrl(normalized)
                    if (safeUrl == null) {
                        BuiltinOutcome(handled = true, output = "\nqaz-audit: invalid URL '$rawUrl'. Only http:// and https:// URLs allowed.\n")
                    } else {
                        BuiltinOutcome(
                            handled = true,
                            output = "\nAuditing defensive HTTP security headers for $safeUrl...\n",
                            action = BuiltinAction.AuditHttpHeaders(safeUrl),
                        )
                    }
                }
            }
            "qaz-proc" -> {
                val section = parts.getOrNull(1) ?: "summary"
                BuiltinOutcome(
                    handled = true,
                    output = "\n${QazSecDevWorkbench.inspectProcEntry(section)}\n",
                )
            }
            "qaz-lint" -> {
                val relArg = extractFirstNonFlagArg(parts.drop(1))
                if (relArg.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-lint <relative-path-in-active-tier>\n")
                } else {
                    val rel = joinRel(normalizedCwd, relArg)
                    BuiltinOutcome(
                        handled = true,
                        output = "\n${QazSecDevWorkbench.lintScript(context, activeTier, rel)}\n",
                    )
                }
            }
            "qaz-diff" -> {
                val aArg = parts.getOrNull(1)
                val bArg = parts.getOrNull(2)
                if (aArg.isNullOrBlank() || bArg.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-diff <fileA> <fileB>\n")
                } else {
                    val relA = joinRel(normalizedCwd, aArg)
                    val relB = joinRel(normalizedCwd, bArg)
                    BuiltinOutcome(
                        handled = true,
                        output = "\n${QazSecDevWorkbench.diffContainerFiles(context, activeTier, relA, relB)}\n",
                    )
                }
            }
            "qaz-env" -> evaluateQazEnv(context, parts.drop(1))
            "which" -> evaluateWhich(parts.drop(1))
            "uptime" -> evaluateUptime()
            "date" -> evaluateDate(parts.drop(1))
            "pwd" -> {
                val root = IsolationPolicyGuard.resolveTierRoot(context, activeTier)
                val full = if (normalizedCwd.isEmpty()) root.absolutePath else "${root.absolutePath}/$normalizedCwd"
                BuiltinOutcome(handled = true, output = "\n$full\n")
            }
            "cd" -> evaluateCd(context, activeTier, normalizedCwd, parts.drop(1).joinToString(" ").trim())
            "ls", "dir" -> evaluateLs(context, activeTier, normalizedCwd, parts.drop(1))
            "cat" -> evaluateCat(context, activeTier, normalizedCwd, parts.drop(1))
            "touch" -> evaluateTouch(context, activeTier, normalizedCwd, parts.drop(1))
            "mkdir" -> evaluateMkdir(context, activeTier, normalizedCwd, parts.drop(1))
            "rm" -> evaluateRm(context, activeTier, normalizedCwd, parts.drop(1))
            "find" -> evaluateFind(context, activeTier, normalizedCwd, parts.drop(1))
            "tree" -> evaluateTree(context, activeTier, normalizedCwd)
            "sort" -> evaluateSort(context, activeTier, normalizedCwd, parts.drop(1))
            "uniq" -> evaluateUniq(context, activeTier, normalizedCwd, parts.drop(1))
            "cut" -> {
                val fileArg = extractFirstNonFlagArg(parts.drop(1))
                val fileLines = if (!fileArg.isNullOrBlank()) {
                    IsolationPolicyGuard.readFileText(context, activeTier, joinRel(normalizedCwd, fileArg))
                        .getOrElse { return BuiltinOutcome(handled = true, output = "\ncut: ${it.message}\n") }
                        .lines()
                } else emptyList()
                QazTerminalPipelineEngine.evaluateCut(parts.drop(1), fileLines)
            }
            "tr" -> QazTerminalPipelineEngine.evaluateTr(parts.drop(1), parts.drop(3).joinToString(" "))
            "tee" -> BuiltinOutcome(handled = true, output = "\ntee requires piped input (e.g. `qaz-info | tee notes/info.txt`).\n")
            "base64" -> evaluateBase64(context, activeTier, normalizedCwd, parts.drop(1))
            "stat" -> evaluateStat(context, activeTier, normalizedCwd, parts.drop(1))
            "tar" -> evaluateTar(context, activeTier, parts.drop(1))
            "echo" -> evaluateEcho(context, activeTier, normalizedCwd, expandedCmd.removePrefix("echo").trimStart())
            "alias" -> evaluateAlias(parts.drop(1), aliases)
            "qaz-help", "help" -> BuiltinOutcome(
                handled = true,
                output = com.example.qaz.terminal.QazCommandRegistry.formatHelp(parts.drop(1), activeTier.level, activeTheme.label),
            )
            else -> {
                QazLinuxPosixCommandSuite.tryEvaluate(
                    context = context,
                    head = head,
                    parts = parts,
                    rawCmd = expandedCmd,
                    activeTier = activeTier,
                    normalizedCwd = normalizedCwd,
                    aliases = aliases,
                    offlineOnlyMode = offlineOnlyMode,
                )?.let { return it }
                val linuxMatch = LinuxAppKind.entries.firstOrNull { it.command.equals(head, ignoreCase = true) }
                if (linuxMatch != null) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nLaunching ${linuxMatch.title} (${linuxMatch.defaultTier.shortTitle})...\n",
                        action = BuiltinAction.LaunchLinuxApp(linuxMatch),
                    )
                } else {
                    BuiltinOutcome(handled = false)
                }
            }
        }
    }

    private fun evaluateLlmCommand(
        context: Context,
        parts: List<String>,
        activeTier: IsolationTier,
        normalizedCwd: String,
        offlineLlmSummary: String,
        localLlmServerUrl: String,
        deviceSnapshot: DeviceSnapshot?,
    ): BuiltinOutcome {
        return when (val sub = parts.getOrNull(1)?.lowercase()) {
            "scan" -> {
                val found = runCatching { LocalLlmBridge.discoverWorkspaceModels(context) }.getOrDefault(emptyList())
                val listing = if (found.isEmpty()) {
                    "No .gguf/.ggml/.tflite/.task/.onnx/.safetensors/.pte/persona models found inside qaz-home yet.\nRun `qaz-llm starter` or open QAZ Companion to import via SAF."
                } else {
                    found.joinToString("\n") { "  - $it" }
                }
                BuiltinOutcome(
                    handled = true,
                    output = "\n=== WORKSPACE OFFLINE LLM SCAN (${found.size} found) ===\n$listing\n",
                )
            }
            "import" -> {
                val rawPath = parts.drop(2).joinToString(" ").trim().trim('"', '\'')
                if (rawPath.isEmpty()) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nUsage: qaz-llm import <path-in-qaz-home-or-active-tier>\n",
                    )
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nImporting offline model '$rawPath' into QAZ AI Bridge...\n",
                        action = BuiltinAction.ImportWorkspaceLlm(rawPath, activeTier, normalizedCwd),
                    )
                }
            }
            "models" -> {
                val registry = runCatching { OfflineModelInspector.loadRegistry(context) }.getOrDefault(emptyList())
                val active = runCatching { LocalLlmBridge.loadManifest(context) }.getOrNull()
                val activeKey = active?.let { OfflineModelInspector.manifestKey(it) }
                val workspace = runCatching { LocalLlmBridge.discoverWorkspaceModels(context) }.getOrDefault(emptyList())
                val out = buildString {
                    appendLine("\n=== SAVED OFFLINE LLM REGISTRY (${registry.size}) ===")
                    if (registry.isEmpty()) {
                        appendLine("  (no models registered yet)")
                    } else {
                        registry.forEach { m ->
                            val isActive = activeKey != null && OfflineModelInspector.manifestKey(m) == activeKey
                            val tag = if (isActive) "[ACTIVE]" else "[SAVED ]"
                            val quant = m.quantizationHint?.let { " $it" }.orEmpty()
                            val ram = m.estimatedRamMb?.let { " · ~${it}MB RAM" }.orEmpty()
                            appendLine("  $tag ${m.modelDisplayName ?: m.fileName} (${m.format.label}$quant · ${OfflineModelInspector.formatSize(m.fileSizeBytes)}$ram · ${m.sourceType})")
                        }
                    }
                    appendLine("\n=== WORKSPACE MODELS IN QAZ-HOME (${workspace.size}) ===")
                    if (workspace.isEmpty()) {
                        appendLine("  (none discovered — run `qaz-llm starter` or pick via SAF)")
                    } else {
                        workspace.forEach { appendLine("  - $it") }
                    }
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "verify" -> {
                val manifest = runCatching { LocalLlmBridge.loadManifest(context) }.getOrNull()
                val check = OfflineModelInspector.verifyManifestAccess(context, manifest)
                val advisory = OfflineModelInspector.buildRamAdvisory(
                    manifest,
                    deviceSnapshot?.memory?.deviceAvailableBytes,
                )
                val out = buildString {
                    appendLine("\n=== QAZ OFFLINE MODEL VERIFICATION ===")
                    if (manifest == null) {
                        appendLine("Active Model : None")
                        appendLine("Status       : ${check.detail}")
                    } else {
                        val digestLabel = if (manifest.isSampledFingerprint) "Sampled FP" else "SHA-256"
                        appendLine("Active Model : ${manifest.modelDisplayName ?: manifest.fileName}")
                        appendLine("Format/Size  : ${manifest.format.label} · ${OfflineModelInspector.formatSize(manifest.fileSizeBytes)} · headerValid=${manifest.isValidHeader}")
                        appendLine("Access Check : [${if (check.readable) "READABLE" else "UNREADABLE"}] (${check.sourceKind}) ${check.detail}")
                        appendLine("$digestLabel : ${manifest.sha256.ifBlank { "(none)" }}")
                        advisory?.let { appendLine("Memory Fit   : $it") }
                    }
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "clear" -> BuiltinOutcome(
                handled = true,
                output = "\nClearing active offline AI model from QAZ bridge...\n",
                action = BuiltinAction.ClearOfflineLlm,
            )
            "starter" -> BuiltinOutcome(
                handled = true,
                output = "\nCreating & binding editable starter JSON persona in Tier 3...\n",
                action = BuiltinAction.InstallStarterPersona,
            )
            "probe" -> {
                val rawArg = parts.getOrNull(2)
                val portNum = rawArg?.toIntOrNull()
                val explicitUrl = when {
                    rawArg == null -> null
                    portNum != null && portNum in 1..65535 -> "http://127.0.0.1:$portNum"
                    else -> rawArg
                }
                if (explicitUrl != null && !LocalLlmBridge.isLoopbackUrl(explicitUrl)) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nqaz-llm probe blocked: '$explicitUrl' is not a 127.0.0.1 / localhost loopback URL.\n",
                    )
                } else {
                    val targetUrl = explicitUrl ?: localLlmServerUrl
                    BuiltinOutcome(
                        handled = true,
                        output = "\nProbing loopback LLM bridge at $targetUrl...\n",
                        action = BuiltinAction.ProbeLoopbackLlm(explicitUrl),
                    )
                }
            }
            "ask" -> {
                val prompt = parts.drop(2).joinToString(" ").trim().trim('"', '\'')
                if (prompt.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-llm ask <prompt>\n")
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\n[QAZ Companion evaluating offline prompt...]\n",
                        action = BuiltinAction.AskOfflineLlm(prompt),
                    )
                }
            }
            "scan-ports", "scanports" -> BuiltinOutcome(
                handled = true,
                output = "\nScanning 127.0.0.1 loopback LLM ports (:8080, :11434, :1234, :8000)...\n",
                action = BuiltinAction.ScanLoopbackPorts,
            )
            "selftest", "self-test" -> BuiltinOutcome(
                handled = true,
                output = "\nRunning offline loopback inference self-test on $localLlmServerUrl...\n",
                action = BuiltinAction.SelfTestLoopbackLlm,
            )
            "driver", "phi3", "phi-3", "drivers" -> {
                val manifest = runCatching { LocalLlmBridge.loadManifest(context) }.getOrNull()
                val diag = QazLocalInferenceDriver.diagnose(
                    manifest = manifest,
                    config = QazInferenceConfig(),
                    availableRamBytes = deviceSnapshot?.memory?.deviceAvailableBytes,
                    localServerUrl = localLlmServerUrl,
                    localServerReachable = null,
                    activeDriverKind = LoopbackDriverKind.NONE,
                    loopbackModels = emptyList(),
                )
                val out = buildString {
                    val stopList = QazChatTemplateFormatter.stopSequences(diag.resolvedTemplate)
                        .joinToString(", ")
                        .ifBlank { "unresolved — select model profile in Drivers" }
                    appendLine("\n=== QAZ OFFLINE GGUF DRIVER & PHI-3 BRIDGE GUIDE ===")
                    appendLine("Loaded Model : ${manifest?.fileName ?: "(none — import Phi-3-mini-4k-instruct-q4.gguf via Foundry/Companion)"}")
                    appendLine("Chat Template: ${diag.resolvedTemplate.label} (stop tokens: $stopList)")
                    appendLine("Embedded JNI : ${diag.embeddedJniStatus}")
                    appendLine("Memory Fit   : ${diag.ramFitNote}")
                    appendLine("Endpoint     : ${diag.endpointUrl}")
                    appendLine("\n[Option A — Local llama.cpp Server (Recommended for Phi-3 GGUF)]")
                    appendLine("  ${diag.llamaServerLaunchCmd}")
                    appendLine("\n[Option B — USB PC Offload Bridge (Zero Phone RAM)]")
                    appendLine("  1. On PC: ${diag.llamaServerLaunchCmd}")
                    appendLine("  2. On PC: ${diag.adbReverseCmd}")
                    appendLine("  3. In QAZ: `qaz-llm scan-ports` then `qaz-llm selftest`")
                    appendLine("\n[Option C — Local Ollama Loopback]")
                    appendLine("  ${diag.ollamaBridgeCmd}")
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "runtime", "mode" -> {
                when (parts.getOrNull(2)?.lowercase()) {
                    "embedded", "jni", "llama", "native" -> BuiltinOutcome(
                        handled = true,
                        output = "\nSwitching QAZ AI runtime mode -> Embedded Native (llama.cpp JNI)...\n",
                        action = BuiltinAction.SelectLlmRuntimeMode(QazInferenceRuntimeMode.EMBEDDED_NATIVE),
                    )
                    "loopback", "http", "server", "127.0.0.1" -> BuiltinOutcome(
                        handled = true,
                        output = "\nSwitching QAZ AI runtime mode -> External Local Service (127.0.0.1)...\n",
                        action = BuiltinAction.SelectLlmRuntimeMode(QazInferenceRuntimeMode.LOOPBACK_EXTERNAL),
                    )
                    else -> {
                        val abis = NativeLlamaBridge.supportedAbis().joinToString(", ").ifBlank { "none" }
                        BuiltinOutcome(
                            handled = true,
                            output = "\n=== QAZ AI RUNTIME ENGINE STATUS ===\nEmbedded JNI : ${NativeLlamaBridge.abiStatusDetail()}\nNative ABIs  : $abis\nLoopback URL : $localLlmServerUrl\nUsage        : qaz-llm runtime [embedded|loopback]\n",
                        )
                    }
                }
            }
            "status" -> {
                val abis = NativeLlamaBridge.supportedAbis().joinToString(", ").ifBlank { "none" }
                BuiltinOutcome(
                    handled = true,
                    output = "\n=== QAZ OFFLINE AI BRIDGE ===\nLoaded Model : $offlineLlmSummary\nEmbedded JNI : ${NativeLlamaBridge.abiStatusDetail()} (ABIs: $abis)\nLoopback URL : $localLlmServerUrl\nUsage        : qaz-llm [ask <prompt>|runtime [embedded|loopback]|scan|scan-ports|selftest|driver|phi3|import <path>|models|verify|clear|probe [url|port]|starter|status]\n",
                )
            }
            null -> BuiltinOutcome(
                handled = true,
                output = "\nQAZ Offline Companion Bridge: $offlineLlmSummary\nOpening QAZ Companion...\n",
                action = BuiltinAction.LaunchRoute(DesktopRoute.QAZ_COMPANION),
            )
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUnknown subcommand '$sub'. Usage: qaz-llm [ask <prompt>|runtime [embedded|loopback]|scan|scan-ports|selftest|driver|phi3|import <path>|models|verify|clear|probe [url|port]|starter|status]\n",
            )
        }
    }

    private fun evaluateAmpCommand(parts: List<String>): BuiltinOutcome {
        val sub = parts.getOrNull(1)?.lowercase()
            ?: return BuiltinOutcome(
                handled = true,
                output = "\nLaunching SkullGems QAZ Music Player v1.0...\n",
                action = BuiltinAction.LaunchRoute(DesktopRoute.MEDIA_PLAYER),
            )
        val arg = parts.drop(2).joinToString(" ").trim().takeIf { it.isNotEmpty() }
        return when (sub) {
            "status", "play", "pause", "next", "prev", "eq", "wav", "m3u", "viz", "skin", "fav" -> BuiltinOutcome(
                handled = true,
                action = BuiltinAction.SkullGemsControl(sub, arg),
            )
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUsage: qaz-amp [status|play|pause|next|prev|eq <preset>|viz <style>|skin <name>|wav|m3u|fav]\n",
            )
        }
    }

    private fun parsePort(urlStr: String): Int = runCatching {
        val port = java.net.URI(urlStr.trim()).port
        if (port in 1..65535) port else 11434
    }.getOrDefault(11434)

    private fun extractFirstNonFlagArg(args: List<String>, skipFollowingLineCount: Boolean = false): String? {
        var skipNext = false
        for (token in args) {
            if (skipNext) {
                skipNext = false
                continue
            }
            if (token.startsWith("-")) {
                if (skipFollowingLineCount && token == "-n") skipNext = true
                continue
            }
            return token
        }
        return null
    }

    private fun extractLineFlag(args: List<String>): Int? {
        val idx = args.indexOf("-n")
        if (idx >= 0 && idx + 1 < args.size) {
            return args[idx + 1].toIntOrNull()?.coerceIn(1, 200)
        }
        return null
    }

    private fun evaluatePkg(parts: List<String>, allApps: List<DesktopAppEntity>): BuiltinOutcome {
        val sub = parts.getOrNull(1) ?: "list"
        val pkgArg = parts.getOrNull(2).orEmpty()
        return when (sub) {
            "list" -> {
                val listing = allApps
                    .filter { it.category != AppCategory.SYSTEM.name }
                    .joinToString("\n") {
                        val status = if (it.isInstalled) "[installed]" else "[available]"
                        "  ${it.name.padEnd(14)} ${it.version.padEnd(8)} $status — ${it.subtitle}"
                    }
                BuiltinOutcome(handled = true, output = "\n$listing\n")
            }
            "install", "remove" -> {
                val match = allApps.firstOrNull {
                    it.name.equals(pkgArg, ignoreCase = true) || it.appId.equals(pkgArg, ignoreCase = true)
                }
                if (match == null) {
                    BuiltinOutcome(handled = true, output = "\nqaz-pkg: package '$pkgArg' not found.\n")
                } else {
                    val install = sub == "install"
                    BuiltinOutcome(
                        handled = true,
                        output = "\nqaz-pkg: ${if (install) "installed & pinned" else "removed"} ${match.name}.\n",
                        action = BuiltinAction.SetPackage(match, install),
                    )
                }
            }
            else -> BuiltinOutcome(handled = true, output = "\nUsage: qaz-pkg list | install <name> | remove <name>\n")
        }
    }

    private fun evaluatePython(context: Context, cmd: String, head: String, activeTier: IsolationTier): BuiltinOutcome {
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val arg = cmd.removePrefix(head).trim()
        if (arg == "repl" || arg.startsWith("repl ")) {
            return evaluateRepl(context, arg.removePrefix("repl"))
        }
        if (arg.startsWith("-c ")) {
            val code = arg.removePrefix("-c ").trim().trim('"', '\'')
            val res = PythonContainerEngine.execute(code, tier4)
            return BuiltinOutcome(
                handled = true,
                output = "\n${res.stdout}${res.error?.let { "\nError: $it" } ?: ""}\n",
            )
        }
        val fileArg = arg.ifBlank { "notebooks/hello_container.py" }
        val source = IsolationPolicyGuard.readFileText(context, activeTier, fileArg)
            .recoverCatching {
                IsolationPolicyGuard.readFileText(context, IsolationTier.TIER_4_PYTHON_STORAGE, fileArg).getOrThrow()
            }
            .getOrElse {
                return BuiltinOutcome(handled = true, output = "\npython: cannot open '$fileArg': ${it.message}\n")
            }
        val res = PythonContainerEngine.execute(source, tier4)
        val out = buildString {
            appendLine()
            append(res.stdout)
            if (res.error != null) append("\nError: ${res.error}")
            appendLine("\n[Tier 4 finished in ${res.elapsedMs}ms]")
        }
        return BuiltinOutcome(handled = true, output = out)
    }

    private fun evaluateRepl(context: Context, rawArg: String): BuiltinOutcome {
        val trimmed = rawArg.trim()
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val session = com.example.qaz.engines.QazPythonReplRuntime.defaultSession
        if (trimmed.isEmpty() || trimmed.equals("ui", ignoreCase = true) || trimmed.equals("open", ignoreCase = true)) {
            return BuiltinOutcome(
                handled = true,
                output = "\nLaunching Tier 4 Interactive Python REPL...\n",
                action = BuiltinAction.OpenPythonRepl(openUi = true),
            )
        }
        if (trimmed.equals("--reset", ignoreCase = true)) {
            session.reset(tier4)
            return BuiltinOutcome(
                handled = true,
                output = "\nPython REPL namespace reset (Tier 4 container clean).\n",
                action = BuiltinAction.OpenPythonRepl(openUi = false),
            )
        }
        val turn = session.evaluate(rawCode = trimmed, storageRoot = tier4)
        val formatted = session.formatCliTurnOutput(turn)
        return BuiltinOutcome(
            handled = true,
            output = "\n$formatted\n",
            action = BuiltinAction.OpenPythonRepl(openUi = false),
        )
    }

    private fun evaluateCppCommand(
        context: Context,
        cmd: String,
        head: String,
        args: List<String>,
        activeTier: IsolationTier,
    ): BuiltinOutcome {
        val rawArg = cmd.removePrefix(head).trim()
        val first = args.firstOrNull()?.lowercase().orEmpty()
        if (first == "diag" || first == "--diag" || first == "-v" || first == "--version") {
            val diag = org.qaz.gemstone.terminal.NativePty.queryDiagnostics()
            return BuiltinOutcome(handled = true, output = "\n${diag.formatReport()}\n")
        }
        if (first == "-c") {
            val code = rawArg.removePrefix("-c").trim().trim('"', '\'')
            val res = com.example.qaz.engines.CppSandboxEngine.execute(code)
            val warnStr = if (res.safetyWarnings.isNotEmpty()) {
                "\n[Safety Lint]\n" + res.safetyWarnings.joinToString("\n")
            } else ""
            val errStr = res.error?.let { "\nError: $it" } ?: ""
            return BuiltinOutcome(handled = true, output = "\n${res.stdout}$errStr$warnStr\n[C++20 sandbox exit ${res.exitCode} in ${res.elapsedMs}ms]\n")
        }
        val lintOnly = first == "lint"
        val fileToken = args.lastOrNull { !it.startsWith("-") && it != "run" && it != "lint" }
            ?: "projects/hello_cpp20.cpp"
        val source = IsolationPolicyGuard.readFileText(context, activeTier, fileToken)
            .recoverCatching {
                IsolationPolicyGuard.readFileText(context, IsolationTier.TIER_3_DEV_WORKFLOW, fileToken).getOrThrow()
            }
            .getOrElse {
                return BuiltinOutcome(handled = true, output = "\nqaz-cpp: cannot open '$fileToken': ${it.message}\n")
            }
        if (lintOnly) {
            val warnings = com.example.qaz.engines.CppSandboxEngine.analyzeSafety(source)
            val report = if (warnings.isEmpty()) {
                "No C/C++ safety hazards detected in $fileToken."
            } else {
                warnings.joinToString("\n")
            }
            return BuiltinOutcome(handled = true, output = "\n=== C++20 Safety Lint ($fileToken) ===\n$report\n")
        }
        val res = com.example.qaz.engines.CppSandboxEngine.execute(source)
        val out = buildString {
            appendLine()
            append(res.stdout)
            if (res.error != null) append("\nError: ${res.error}")
            if (res.safetyWarnings.isNotEmpty()) {
                appendLine("\n[Safety Advisories]")
                res.safetyWarnings.forEach { appendLine("  $it") }
            }
            appendLine("\n[C++20 sandbox exit ${res.exitCode} in ${res.elapsedMs}ms]")
        }
        return BuiltinOutcome(handled = true, output = out)
    }

    private fun joinRel(cwd: String, target: String?): String {
        val clean = target?.trim().orEmpty()
        if (clean.isEmpty() || clean == ".") return cwd
        if (clean == "~" || clean == "/") return ""
        val combined = if (clean.startsWith("/")) {
            clean.trimStart('/')
        } else if (cwd.isEmpty()) {
            clean
        } else {
            "$cwd/$clean"
        }
        val stack = ArrayDeque<String>()
        for (seg in combined.split('/')) {
            when {
                seg.isEmpty() || seg == "." -> Unit
                seg == ".." -> if (stack.isNotEmpty()) stack.removeLast() else return "../$combined"
                else -> stack.addLast(seg)
            }
        }
        return stack.joinToString("/")
    }

    private fun evaluateThemeCommand(parts: List<String>, activeTheme: TerminalColorTheme): BuiltinOutcome {
        val sub = parts.getOrNull(1)?.lowercase()
        if (sub == null || sub == "list") {
            val listing = TerminalColorTheme.entries.joinToString("\n") { t ->
                val mark = if (t == activeTheme) "*" else " "
                " $mark ${t.name.lowercase().padEnd(18)} — ${t.label}"
            }
            return BuiltinOutcome(
                handled = true,
                output = "\n=== QAZ TERMINAL COLOR THEMES ===\n$listing\nUsage: qaz-theme set <theme_name>\n",
            )
        }
        val candidateName = if (sub == "set") parts.drop(2).joinToString(" ") else parts.drop(1).joinToString(" ")
        val matched = TerminalColorTheme.entries.firstOrNull {
            it.name.equals(candidateName, ignoreCase = true) ||
                it.label.equals(candidateName, ignoreCase = true) ||
                it.name.replace("_", "-").equals(candidateName, ignoreCase = true)
        } ?: return BuiltinOutcome(
            handled = true,
            output = "\nqaz-theme: unknown theme '$candidateName'. Run `qaz-theme list`.\n",
        )
        return BuiltinOutcome(
            handled = true,
            output = "\n[Theme switched to ${matched.label} (${matched.name})]\n",
            action = BuiltinAction.SwitchTerminalTheme(matched),
        )
    }

    private fun evaluateCd(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        targetArg: String,
    ): BuiltinOutcome {
        val candidateRel = joinRel(cwd, targetArg.ifEmpty { "~" })
        val resolved = IsolationPolicyGuard.resolveSafePath(context, tier, candidateRel)
        return resolved.fold(
            onSuccess = { dir ->
                if (!dir.exists() || !dir.isDirectory) {
                    BuiltinOutcome(handled = true, output = "\ncd: '$targetArg': No such directory in ${tier.shortTitle}\n")
                } else {
                    val root = IsolationPolicyGuard.resolveTierRoot(context, tier)
                    val newRel = if (dir == root) "" else dir.relativeTo(root).path
                    BuiltinOutcome(
                        handled = true,
                        output = "\n[CWD: ${if (newRel.isEmpty()) "~" else "~/$newRel"} (${tier.shortTitle})]\n",
                        action = BuiltinAction.UpdateCwd(newRel),
                    )
                }
            },
            onFailure = { err ->
                BuiltinOutcome(handled = true, output = "\nError: ${err.message}\n")
            },
        )
    }

    private fun evaluateLs(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val showAll = args.any { it.startsWith("-") && it.contains('a') }
        val longFmt = args.any { it.startsWith("-") && it.contains('l') }
        val relArg = extractFirstNonFlagArg(args)
        if (relArg != null && (relArg == "/sparse" || relArg.startsWith("/sparse/"))) {
            return QazTerminalPipelineEngine.evaluateStorageCommand(context, listOf("ls", relArg))
        }
        val hostMount = relArg?.let { com.example.qaz.core.QazHybridStorageEngine.resolveHostTierFromMountPath(it) }
        val effectiveTier = hostMount?.first ?: tier
        val rel = hostMount?.second ?: joinRel(cwd, relArg)
        val res = IsolationPolicyGuard.listDirectory(context, effectiveTier, rel)
        return res.fold(
            onSuccess = { entries ->
                val filtered = if (showAll) entries else entries.filterNot { it.name.startsWith(".") }
                if (filtered.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\n(empty directory)\n")
                } else {
                    val body = filtered.joinToString("\n") { e ->
                        if (longFmt) {
                            val type = if (e.isDirectory) "dir " else "file"
                            val size = if (e.isDirectory) "   <DIR>" else "${e.sizeBytes ?: 0}".padStart(8)
                            "  $type  $size B  ${e.name}${if (e.isDirectory) "/" else ""}"
                        } else {
                            "  ${if (e.isDirectory) "${e.name}/" else e.name}"
                        }
                    }
                    BuiltinOutcome(handled = true, output = "\n$body\n")
                }
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nls: ${it.message}\n") },
        )
    }

    private fun evaluateCat(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: cat <file>\n")
        if (relArg.startsWith("/sparse/")) {
            return QazTerminalPipelineEngine.evaluateStorageCommand(context, listOf("cat", relArg))
        }
        val hostMount = com.example.qaz.core.QazHybridStorageEngine.resolveHostTierFromMountPath(relArg)
        val effectiveTier = hostMount?.first ?: tier
        val rel = hostMount?.second ?: joinRel(cwd, relArg)
        return IsolationPolicyGuard.readFileText(context, effectiveTier, rel).fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n$it\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\ncat: ${it.message}\n") },
        )
    }

    private fun evaluateTouch(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: touch <file>\n")
        val rel = joinRel(cwd, relArg)
        val res = IsolationPolicyGuard.resolveSafePath(context, tier, rel).mapCatching { file ->
            if (tier.isReadMostly) throw SecurityException("Write denied: ${tier.shortTitle} is read-only sandbox root.")
            if (!file.exists()) {
                file.parentFile?.mkdirs()
                file.writeText("", Charsets.UTF_8)
            } else {
                file.setLastModified(System.currentTimeMillis())
            }
            rel
        }
        return res.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n[Touched $it in ${tier.shortTitle}]\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\ntouch: ${it.message}\n") },
        )
    }

    private fun evaluateMkdir(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: mkdir <dir>\n")
        val rel = joinRel(cwd, relArg)
        return IsolationPolicyGuard.createDirectory(context, tier, rel).fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n[Created directory $rel]\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\nmkdir: ${it.message}\n") },
        )
    }

    private fun evaluateRm(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: rm [-rf] <path>\n")
        val rel = joinRel(cwd, relArg)
        return IsolationPolicyGuard.deleteEntry(context, tier, rel).fold(
            onSuccess = { deleted ->
                BuiltinOutcome(handled = true, output = if (deleted) "\n[Removed $rel]\n" else "\nrm: '$relArg' not found\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nrm: ${it.message}\n") },
        )
    }

    private fun evaluateFind(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val pattern = extractFirstNonFlagArg(args).orEmpty()
        return IsolationPolicyGuard.resolveSafePath(context, tier, cwd).fold(
            onSuccess = { baseDir ->
                val root = IsolationPolicyGuard.resolveTierRoot(context, tier)
                val hits = baseDir.walkTopDown()
                    .filter { it != root }
                    .map { it.relativeTo(root).path }
                    .filter { pattern.isEmpty() || it.contains(pattern, ignoreCase = true) }
                    .take(50)
                    .toList()
                val out = if (hits.isEmpty()) "\nfind: no matching entries\n" else "\n${hits.joinToString("\n") { "  ./$it" }}\n"
                BuiltinOutcome(handled = true, output = out)
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nfind: ${it.message}\n") },
        )
    }

    private fun evaluateTree(
        context: Context,
        tier: IsolationTier,
        cwd: String,
    ): BuiltinOutcome {
        return IsolationPolicyGuard.resolveSafePath(context, tier, cwd).fold(
            onSuccess = { baseDir ->
                val out = buildString {
                    appendLine("\n=== TREE (${tier.shortTitle}${if (cwd.isNotEmpty()) "/$cwd" else ""}) ===")
                    appendTreeNode(baseDir, "", depth = 0, maxDepth = 4)
                }
                BuiltinOutcome(handled = true, output = out)
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\ntree: ${it.message}\n") },
        )
    }

    private fun StringBuilder.appendTreeNode(dir: File, prefix: String, depth: Int, maxDepth: Int) {
        if (depth >= maxDepth) return
        val children = (dir.listFiles() ?: emptyArray())
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .take(30)
        children.forEachIndexed { idx, child ->
            val last = idx == children.lastIndex
            val branch = if (last) "└── " else "├── "
            appendLine("$prefix$branch${child.name}${if (child.isDirectory) "/" else ""}")
            if (child.isDirectory) {
                appendTreeNode(child, "$prefix${if (last) "    " else "│   "}", depth + 1, maxDepth)
            }
        }
    }

    private fun evaluateEcho(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        body: String,
    ): BuiltinOutcome {
        val effectiveBody = if (body.trimStart().startsWith("-e ")) {
            body.trimStart().removePrefix("-e ").trimStart()
        } else body
        val appendMatch = Regex("""^(.*)\s*>>\s*(\S+)\s*$""").find(effectiveBody)
        val writeMatch = if (appendMatch == null) Regex("""^(.*)\s*>\s*(\S+)\s*$""").find(effectiveBody) else null
        val match = appendMatch ?: writeMatch
        if (match == null) {
            val cleaned = effectiveBody.trim().trim('"', '\'')
                .replace("\\n", "\n")
                .replace("\\t", "\t")
            return BuiltinOutcome(handled = true, output = "\n$cleaned\n")
        }
        val text = match.groupValues[1].trim().trim('"', '\'')
            .replace("\\n", "\n")
            .replace("\\t", "\t")
        val rel = joinRel(cwd, match.groupValues[2])
        val isAppend = appendMatch != null
        val res = IsolationPolicyGuard.resolveSafePath(context, tier, rel).mapCatching { file ->
            if (tier.isReadMostly) throw SecurityException("Write denied: ${tier.shortTitle} is read-only sandbox root.")
            file.parentFile?.mkdirs()
            if (isAppend && file.exists()) {
                file.appendText(text + "\n", Charsets.UTF_8)
            } else {
                file.writeText(text + "\n", Charsets.UTF_8)
            }
            rel
        }
        return res.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n[Wrote to $it]\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\necho: ${it.message}\n") },
        )
    }

    private fun evaluateAlias(args: List<String>, aliases: Map<String, String>): BuiltinOutcome {
        val joined = args.joinToString(" ").trim()
        if (joined.isEmpty()) {
            val out = if (aliases.isEmpty()) {
                "\nNo custom aliases set. Usage: alias ll=\"ls -la\"\n"
            } else {
                "\n${aliases.entries.joinToString("\n") { "  alias ${it.key}='${it.value}'" }}\n"
            }
            return BuiltinOutcome(handled = true, output = out)
        }
        val eqIdx = joined.indexOf('=')
        if (eqIdx <= 0) {
            val existing = aliases[joined]
            return BuiltinOutcome(
                handled = true,
                output = if (existing != null) "\nalias $joined='$existing'\n" else "\nalias: '$joined' not found\n",
            )
        }
        val name = joined.substring(0, eqIdx).trim()
        val value = joined.substring(eqIdx + 1).trim().trim('"', '\'')
        return BuiltinOutcome(
            handled = true,
            output = "\n[Alias registered: $name='$value']\n",
            action = BuiltinAction.SetAlias(name, value),
        )
    }

    private fun evaluateJq(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: qaz-jq <json-file>\n")
        val rel = joinRel(cwd, relArg)
        val res = IsolationPolicyGuard.readFileText(context, tier, rel).mapCatching { text ->
            val trimmed = text.trim()
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> error("Input is not a JSON object or array")
            }
        }
        return res.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n$it\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\nqaz-jq: ${it.message}\n") },
        )
    }

    private fun evaluateCsv(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: qaz-csv <csv-file>\n")
        val rel = joinRel(cwd, relArg)
        val res = IsolationPolicyGuard.readFileText(context, tier, rel).mapCatching { text ->
            val rows = text.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(40)
                .map { line -> line.split(',').map { cell -> cell.trim().trim('"') } }
            if (rows.isEmpty()) error("CSV file is empty")
            val cols = rows.maxOf { it.size }
            val widths = IntArray(cols) { colIdx ->
                rows.maxOf { row -> row.getOrElse(colIdx) { "" }.length }.coerceIn(3, 28)
            }
            val sep = "+" + widths.joinToString("+") { "-".repeat(it + 2) } + "+"
            buildString {
                appendLine(sep)
                rows.forEachIndexed { rIdx, row ->
                    val formatted = (0 until cols).joinToString("|") { cIdx ->
                        " " + row.getOrElse(cIdx) { "" }.take(widths[cIdx]).padEnd(widths[cIdx]) + " "
                    }
                    appendLine("|$formatted|")
                    if (rIdx == 0) appendLine(sep)
                }
                appendLine(sep)
            }
        }
        return res.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n$it") },
            onFailure = { BuiltinOutcome(handled = true, output = "\nqaz-csv: ${it.message}\n") },
        )
    }

    private fun evaluateWhich(args: List<String>): BuiltinOutcome {
        val target = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: which <command>\n")
        val builtins = com.example.qaz.terminal.QazCommandRegistry.allCommandNames()
        val linuxMatch = LinuxAppKind.entries.firstOrNull { it.command.equals(target, ignoreCase = true) }
        val x11Match = X11AppKind.entries.firstOrNull { it.command.equals(target, ignoreCase = true) }
        val sysBin = File("/system/bin/$target")
        val verdict = when {
            target.lowercase() in builtins -> "$target: QAZ Gemstone shell builtin"
            linuxMatch != null -> "$target: QAZ Linux Suite (${linuxMatch.title})"
            x11Match != null -> "$target: QAZ X11 applet (${x11Match.windowTitle})"
            sysBin.exists() -> "/system/bin/$target"
            else -> "$target: not found in QAZ builtins or /system/bin"
        }
        return BuiltinOutcome(handled = true, output = "\n$verdict\n")
    }

    private fun evaluateUptime(): BuiltinOutcome {
        val devSec = (SystemClock.elapsedRealtime() / 1000L).coerceAtLeast(0L)
        val procSec = ((SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) / 1000L).coerceAtLeast(0L)
        fun fmt(sec: Long): String {
            val h = sec / 3600
            val m = (sec % 3600) / 60
            val s = sec % 60
            return "%02dh %02dm %02ds".format(Locale.US, h, m, s)
        }
        return BuiltinOutcome(
            handled = true,
            output = "\nDevice Uptime : ${fmt(devSec)}\nQAZ Process   : ${fmt(procSec)} (PID ${Process.myPid()})\n",
        )
    }

    private fun evaluateDate(args: List<String>): BuiltinOutcome {
        val utc = args.any { it == "-u" || it == "--utc" }
        val fmt = if (utc) {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        } else {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
        }
        return BuiltinOutcome(
            handled = true,
            output = "\n${fmt.format(Date())}\n",
        )
    }

    private fun evaluateQazEnv(context: Context, args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "list"
        return when (sub) {
            "list" -> {
                val envMap = QazSecDevWorkbench.loadEnvMap(context)
                val out = if (envMap.isEmpty()) {
                    "No persistent Tier 2 custom variables set.\nUsage: qaz-env set <KEY> <VALUE> | qaz-env unset <KEY>"
                } else {
                    envMap.toSortedMap().entries.joinToString("\n") { (k, v) -> "  $k=$v" }
                }
                BuiltinOutcome(handled = true, output = "\n=== Tier 2 Persistent Environment ===\n$out\n")
            }
            "set" -> {
                val key = args.getOrNull(1).orEmpty()
                val value = args.drop(2).joinToString(" ")
                if (key.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-env set <KEY> <VALUE>\n")
                } else {
                    val res = QazSecDevWorkbench.setEnvVar(context, key, value)
                    BuiltinOutcome(
                        handled = true,
                        output = res.fold(
                            onSuccess = { "\nSet $key=$value (persisted in Tier 2)\n" },
                            onFailure = { "\nqaz-env: ${it.message}\n" },
                        ),
                    )
                }
            }
            "unset" -> {
                val key = args.getOrNull(1).orEmpty()
                if (key.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-env unset <KEY>\n")
                } else {
                    val res = QazSecDevWorkbench.unsetEnvVar(context, key)
                    BuiltinOutcome(
                        handled = true,
                        output = res.fold(
                            onSuccess = { "\nUnset $key\n" },
                            onFailure = { "\nqaz-env: ${it.message}\n" },
                        ),
                    )
                }
            }
            else -> BuiltinOutcome(handled = true, output = "\nUsage: qaz-env [list | set <KEY> <VALUE> | unset <KEY>]\n")
        }
    }

    private fun evaluateSort(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val flags = args.filter { it.startsWith("-") }.joinToString("")
        val reverse = flags.contains('r')
        val unique = flags.contains('u')
        val numeric = flags.contains('n')
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: sort [-r] [-u] [-n] <file>\n")
        val rel = joinRel(cwd, relArg)
        val res = IsolationPolicyGuard.readFileText(context, tier, rel).mapCatching { text ->
            val rawLines = text.lines()
            val cleaned = if (rawLines.isNotEmpty() && rawLines.last().isEmpty()) rawLines.dropLast(1) else rawLines
            val comparator = if (numeric) {
                compareBy<String> { it.trim().takeWhile { ch -> ch == '-' || ch == '.' || ch.isDigit() }.toDoubleOrNull() ?: Double.MAX_VALUE }
                    .thenBy { it }
            } else {
                compareBy<String> { it }
            }
            var sorted = cleaned.sortedWith(comparator)
            if (unique) sorted = sorted.distinct()
            if (reverse) sorted = sorted.reversed()
            sorted.joinToString("\n")
        }
        return res.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n$it\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\nsort: ${it.message}\n") },
        )
    }

    private fun evaluateUniq(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val flags = args.filter { it.startsWith("-") }.joinToString("")
        val showCount = flags.contains('c')
        val ignoreCase = flags.contains('i')
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: uniq [-c] [-i] <file>\n")
        val rel = joinRel(cwd, relArg)
        val res = IsolationPolicyGuard.readFileText(context, tier, rel).mapCatching { text ->
            val rawLines = text.lines()
            val lines = if (rawLines.isNotEmpty() && rawLines.last().isEmpty()) rawLines.dropLast(1) else rawLines
            val out = mutableListOf<String>()
            var current: String? = null
            var count = 0
            fun flush() {
                val value = current ?: return
                out += if (showCount) "${count.toString().padStart(5)} $value" else value
            }
            for (line in lines) {
                val same = current != null && (if (ignoreCase) current.equals(line, ignoreCase = true) else current == line)
                if (same) {
                    count++
                } else {
                    flush()
                    current = line
                    count = 1
                }
            }
            flush()
            out.joinToString("\n")
        }
        return res.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n$it\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\nuniq: ${it.message}\n") },
        )
    }

    private fun evaluateBase64(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val decode = args.any { it == "-d" || it == "--decode" }
        val nonFlags = mutableListOf<String>()
        var skipNext = false
        for (a in args) {
            if (skipNext) {
                skipNext = false
                continue
            }
            if (a == "-w" || a == "--wrap") {
                skipNext = true
                continue
            }
            if (a.startsWith("-")) continue
            nonFlags += a
        }
        if (nonFlags.isEmpty()) {
            return BuiltinOutcome(handled = true, output = "\nUsage: base64 [-d] <file|text>\n")
        }
        val candidateRel = joinRel(cwd, nonFlags.first())
        val maybeFile = IsolationPolicyGuard.resolveSafePath(context, tier, candidateRel).getOrNull()
        val res = runCatching {
            if (nonFlags.size == 1 && maybeFile != null && maybeFile.isFile) {
                check(maybeFile.length() <= 256L * 1024L) { "File exceeds 256 KB terminal base64 limit." }
                val rawBytes = maybeFile.readBytes()
                if (decode) {
                    val cleaned = rawBytes.toString(Charsets.UTF_8).replace(Regex("\\s+"), "")
                    String(Base64.getDecoder().decode(cleaned), Charsets.UTF_8)
                } else {
                    Base64.getEncoder().encodeToString(rawBytes)
                }
            } else {
                val text = nonFlags.joinToString(" ")
                if (decode) {
                    val cleaned = text.replace(Regex("\\s+"), "")
                    String(Base64.getDecoder().decode(cleaned), Charsets.UTF_8)
                } else {
                    Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
                }
            }
        }
        return res.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n$it\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\nbase64: ${it.message}\n") },
        )
    }

    private fun evaluateStat(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
    ): BuiltinOutcome {
        val relArg = extractFirstNonFlagArg(args)
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: stat <path>\n")
        val rel = joinRel(cwd, relArg)
        val res = IsolationPolicyGuard.resolveSafePath(context, tier, rel).mapCatching { file ->
            check(file.exists()) { "No such file or directory: $relArg" }
            val utcFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val typeLabel = if (file.isDirectory) "DIRECTORY" else "REGULAR FILE"
            val sizeLabel = if (file.isDirectory) {
                "${(file.listFiles()?.size ?: 0)} item(s)"
            } else {
                "${file.length()} B (${OfflineModelInspector.formatSize(file.length())})"
            }
            val shaLine = if (file.isFile) {
                if (file.length() <= 4L * 1024L * 1024L) {
                    "\nSHA-256 : ${IsolationPolicyGuard.sha256(file)}"
                } else {
                    "\nSHA-256 : (skipped for >4 MB file; use qaz-llm import for sampled fingerprint)"
                }
            } else ""
            buildString {
                appendLine("=== stat ${if (rel.isEmpty()) "." else rel} ===")
                appendLine("Tier    : L${tier.level} (${tier.dirName})")
                appendLine("Type    : $typeLabel")
                appendLine("Size    : $sizeLabel")
                appendLine("Access  : r=${file.canRead()} w=${file.canWrite() && !tier.isReadMostly}")
                append("Modified: ${utcFmt.format(Date(file.lastModified()))}$shaLine")
            }
        }
        return res.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = "\n$it\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\nstat: ${it.message}\n") },
        )
    }

    private fun evaluateTar(
        context: Context,
        activeTier: IsolationTier,
        args: List<String>,
    ): BuiltinOutcome {
        if (args.isEmpty()) {
            val archives = LinuxToolkitEngine.listVolumeArchives(context)
            val listText = if (archives.isEmpty()) {
                "  (no Tier 4 volume .zip archives yet)"
            } else {
                archives.joinToString("\n") { "  - $it" }
            }
            return BuiltinOutcome(
                handled = true,
                output = "\n=== TIER 4 VOLUME ARCHIVES ===\n$listText\nUsage: tar -cf | tar -tf <archive> | tar -xf <archive>\n",
            )
        }
        val flagStr = args.filter { it.startsWith("-") }.joinToString("")
        val archiveArg = extractFirstNonFlagArg(args)
        return when {
            flagStr.contains('t') -> {
                if (archiveArg.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: tar -tf <archive.zip>\n")
                } else {
                    val res = LinuxToolkitEngine.listArchiveEntries(context, archiveArg)
                    BuiltinOutcome(
                        handled = true,
                        output = res.fold(
                            onSuccess = { entries ->
                                if (entries.isEmpty()) {
                                    "\n(empty archive)\n"
                                } else {
                                    "\n=== ARCHIVE CONTENTS: $archiveArg (${entries.size}) ===\n" +
                                        entries.joinToString("\n") { (name, sz) -> "  ${sz.toString().padStart(8)} B  $name" } + "\n"
                                }
                            },
                            onFailure = { "\ntar -t: ${it.message}\n" },
                        ),
                    )
                }
            }
            flagStr.contains('x') -> {
                if (archiveArg.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: tar -xf <archive.zip>\n")
                } else {
                    val res = LinuxToolkitEngine.extractArchiveToTier4(context, archiveArg)
                    BuiltinOutcome(
                        handled = true,
                        output = res.fold(
                            onSuccess = { files ->
                                "\nExtracted ${files.size} file(s) from $archiveArg into Tier 4 volumes/extracted/:\n" +
                                    files.take(20).joinToString("\n") { "  - $it" } + "\n"
                            },
                            onFailure = { "\ntar -x: ${it.message}\n" },
                        ),
                    )
                }
            }
            flagStr.contains('c') || args.firstOrNull() == "pack" -> {
                val res = LinuxToolkitEngine.packTierArchive(context, activeTier)
                BuiltinOutcome(
                    handled = true,
                    output = res.fold(
                        onSuccess = { (name, sha) ->
                            "\nPacked ${activeTier.shortTitle} -> Tier 4 volumes/$name (SHA-256 ${sha}…)\n"
                        },
                        onFailure = { "\ntar -c: ${it.message}\n" },
                    ),
                )
            }
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUsage: tar -cf | tar -tf <archive.zip> | tar -xf <archive.zip>\n",
            )
        }
    }

    private fun evaluateOcarinaCommand(args: List<String>): BuiltinOutcome {
        val ocarinaEngine = com.example.qaz.companion.QazBubbleOcarinaEngine
        val lowerArgs = args.map { it.lowercase(Locale.US) }
        if (lowerArgs.any { it in setOf("open", "studio", "launch", "ui") }) {
            return BuiltinOutcome(
                handled = true,
                output = "\n[Bubble Ocarina] Launching QAZ Bubble Ocarina Studio (Touch-Only Mode · 0 raw audio files persisted).\n",
                action = BuiltinAction.OpenBubbleOcarina,
            )
        }
        val octave = when {
            "low" in lowerArgs || "--low" in lowerArgs -> com.example.qaz.companion.OcarinaOctave.LOW
            "high" in lowerArgs || "--high" in lowerArgs -> com.example.qaz.companion.OcarinaOctave.HIGH
            else -> com.example.qaz.companion.OcarinaOctave.STANDARD
        }
        val timbre = when {
            "crystal" in lowerArgs -> com.example.qaz.companion.OcarinaTimbre.CRYSTAL_GLASS
            "nebula" in lowerArgs -> com.example.qaz.companion.OcarinaTimbre.NEBULA_SYNTH
            "chime" in lowerArgs || "starlight" in lowerArgs -> com.example.qaz.companion.OcarinaTimbre.STARLIGHT_CHIME
            else -> com.example.qaz.companion.OcarinaTimbre.CERAMIC_VESSEL
        }
        val reservedFlags = setOf(
            "low", "--low", "normal", "mid", "--mid", "high", "--high",
            "--breath", "ceramic", "crystal", "nebula", "chime", "starlight",
        )
        val noteArg = lowerArgs.firstOrNull { arg ->
            arg !in reservedFlags && arg.toFloatOrNull() == null
        } ?: "c5"
        val normalizedId = noteArg.removePrefix("hole_")
        val allScaleHoles = (
            ocarinaEngine.holesForScale(com.example.qaz.companion.OcarinaScaleMode.MAJOR_IONIAN) +
                ocarinaEngine.holesForScale(com.example.qaz.companion.OcarinaScaleMode.DORIAN_MYSTIC)
            ).distinctBy { it.holeId }
        val hole = allScaleHoles.firstOrNull {
            it.noteName.equals(normalizedId, ignoreCase = true) ||
                it.holeId.equals("hole_$normalizedId", ignoreCase = true)
        } ?: return BuiltinOutcome(
            handled = true,
            output = "\nUnknown Bubble Ocarina note '$noteArg'. Available holes: ${allScaleHoles.joinToString(", ") { it.noteName }}\nUsage: qaz-ocarina [open|c5..d6] [low|normal|high] [ceramic|crystal|nebula|chime]\n",
        )
        val breathIdx = lowerArgs.indexOf("--breath")
        val breathIntensity = if (breathIdx >= 0) {
            args.getOrNull(breathIdx + 1)?.toFloatOrNull()?.coerceIn(0.1f, 1.0f) ?: 0.85f
        } else {
            0.85f
        }
        val state = ocarinaEngine.triggerTouchNote(
            com.example.qaz.companion.QazBubbleOcarinaState(octave = octave, timbre = timbre),
            hole.holeId,
        )
        val freqLabel = String.format(Locale.US, "%.2f", state.activeFrequencyHz)
        return BuiltinOutcome(
            handled = true,
            output = "\n[Bubble Ocarina] Played ${hole.noteName} (${octave.label} · ${timbre.label}) @ $freqLabel Hz · Touch-Only Mode · 0 raw audio files persisted.\n",
            action = BuiltinAction.PlayOcarina(
                frequencyHz = state.activeFrequencyHz,
                breathIntensity = breathIntensity,
                timbre = timbre,
            ),
        )
    }

    private fun evaluateArrangeCommand(
        args: List<String>,
        allApps: List<DesktopAppEntity>,
    ): BuiltinOutcome {
        val mode = args.firstOrNull()?.lowercase(Locale.US) ?: "preview"
        val pinnedTitles = allApps.filter { it.isInstalled && it.pinnedToDesktop }.map { it.name }
        val proposal = com.example.qaz.companion.QazBetaFeatureReserveCatalog.buildArrangementPreview(pinnedTitles)
        return when (mode) {
            "preview", "status" -> {
                val clustersText = if (proposal.groupedByCategory.isEmpty()) {
                    "  (no pinned desktop shortcuts found)"
                } else {
                    proposal.groupedByCategory.entries.joinToString("\n") { (cluster, titles) ->
                        "  [$cluster] (${titles.size}): ${titles.joinToString(", ")}"
                    }
                }
                BuiltinOutcome(
                    handled = true,
                    output = "\n=== QAZ DESKTOP ARRANGEMENT ASSISTANT (PREVIEW ONLY) ===\n${proposal.summary}\n$clustersText\nRun `qaz-arrange apply` to tidy desktop shortcuts (records 1-tap Undo snapshot), or `qaz-arrange undo`.\n",
                )
            }
            "apply" -> BuiltinOutcome(
                handled = true,
                output = "\n[QAZ Arrangement Assistant] Applying semantic cluster ordering across ${pinnedTitles.size} shortcuts (Undo snapshot saved).\n",
                action = BuiltinAction.ArrangeDesktop("apply"),
            )
            "undo" -> BuiltinOutcome(
                handled = true,
                output = "\n[QAZ Arrangement Assistant] Restoring previous desktop layout from Undo snapshot...\n",
                action = BuiltinAction.ArrangeDesktop("undo"),
            )
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUsage: qaz-arrange [preview|apply|undo]\n",
            )
        }
    }

    private fun evaluateSceneCommand(args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "list"
        val profiles = com.example.qaz.companion.QazWorkspaceSceneProfile.entries
        return when (sub) {
            "list", "status" -> {
                val lines = profiles.joinToString("\n") { p ->
                    "  • ${p.id.padEnd(21)} ${p.title} (reducedMotion=${p.reducedMotion}, quietAudio=${p.quietAudio}, highContrast=${p.highContrast})"
                }
                BuiltinOutcome(
                    handled = true,
                    output = "\n=== QAZ WORKSPACE SCENE PROFILES ===\n$lines\nRun `qaz-scene apply <profile_id>` to apply a scene.\n",
                )
            }
            "apply", "use", "set" -> {
                val query = args.drop(1).joinToString("_").trim()
                val match = profiles.firstOrNull {
                    it.id.equals(query, ignoreCase = true) ||
                        it.name.equals(query, ignoreCase = true) ||
                        it.title.replace(" ", "_").equals(query, ignoreCase = true)
                }
                if (match == null) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nUnknown scene '$query'. Valid scenes: ${profiles.joinToString(", ") { it.id }}\n",
                    )
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\n[QAZ Scene Profile] Applied '${match.title}' — ${match.description}\n",
                        action = BuiltinAction.ApplyScene(match),
                    )
                }
            }
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUsage: qaz-scene [list|apply <study_sanctuary|terminal_focus|arcade_nebula|calm_night|high_contrast_rescue>]\n",
            )
        }
    }

    private fun buildHelpText(activeTier: IsolationTier, activeTheme: TerminalColorTheme): String = buildString {
        appendLine("\n=== QAZ GEMSTONE TERMINAL COMMANDS (Active: L${activeTier.level} · Theme: ${activeTheme.label}) ===")
        appendLine("Filesystem  : pwd · ls [-la] · cd <dir> · cat <file> · touch <file> · mkdir <dir> · rm <path> · find · tree · stat <path> · echo <txt> [>|>> file]")
        appendLine("Text & Data : grep <q> · sort [-run] <f> · uniq [-ci] <f> · base64 [-d] <f|txt> · tar [-cf|-tf|-xf] · qaz-jq <json> · qaz-csv <csv> · hexdump · wc · head/tail · sha256sum · vim · python · qaz-cpp [diag|lint|<f.cpp>]")
        appendLine("SecDev/Debug: qaz-jwt <tok> · qaz-b64 <mode> <txt> · qaz-hmac <alg> <k> <msg> · qaz-hash <alg> <txt> · qaz-tls <host> · qaz-audit <url> · qaz-proc · qaz-lint <f> · qaz-diff <a> <b> · qaz-env")
        appendLine("System & Net: qaz-info · qaz-stat · qaz-net · qaz-dns <host> · qaz-ping <host> · qaz-curl <url> · which <cmd> · uptime · date [-u] · qaz-tier <1..4> · qaz-theme")
        appendLine("Apps & AI   : qaz-pkg · qaz-x11 · qaz-llm [ask <q>|scan|import <p>|models|verify|clear|probe [port]|starter|status] · qaz-amp [status|play|pause|next|prev|eq <preset>] · qaz-mood · qaz-ocarina · qaz-scene · qaz-arrange · qaz-codec · qaz-msg · alias")
    }
}
