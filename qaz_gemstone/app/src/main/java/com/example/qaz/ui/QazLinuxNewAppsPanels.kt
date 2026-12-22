package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.core.BootStageEntry
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazHybridStorageEngine
import com.example.qaz.core.SparseVfsNode
import com.example.qaz.engines.QazSecDevWorkbench
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.NetworkConnectivityProbe
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetAddress
import java.util.Locale

@Composable
fun QazDiskStoragePanel(activeTier: IsolationTier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var probeSummary by rememberSaveable { mutableStateOf("Probing Hybrid Parallel Storage...") }
    var sparseNodes by remember { mutableStateOf<List<SparseVfsNode>>(emptyList()) }
    var sparsePath by rememberSaveable { mutableStateOf("/") }
    var ceilingGb by rememberSaveable { mutableStateOf(5.0) }
    var statusNotice by rememberSaveable { mutableStateOf("") }

    fun refresh() {
        scope.launch(Dispatchers.IO) {
            val probe = QazHybridStorageEngine.probeHybridStorage(context)
            val backend = QazHybridStorageEngine.backend(context)
            val nodes = backend.listdir(sparsePath).getOrDefault(emptyList())
            withContext(Dispatchers.Main) {
                probeSummary = probe.summary
                ceilingGb = probe.ceilingGb
                sparseNodes = nodes
            }
        }
    }

    LaunchedEffect(sparsePath) { refresh() }

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_qazdisk"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("qazdisk · Hybrid Parallel 5GB Sparse VFS", style = MaterialTheme.typography.titleMedium, color = QazCyan)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { refresh() },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("qazdisk_probe_btn"),
                ) { Text("Probe VFS") }
                OutlinedButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val res = QazHybridStorageEngine.backend(context).flush()
                            withContext(Dispatchers.Main) {
                                statusNotice = res.fold(onSuccess = { "WAL checkpoint: $it" }, onFailure = { "Flush error: ${it.message}" })
                            }
                            refresh()
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("qazdisk_flush_btn"),
                ) { Text("Flush WAL") }
                OutlinedButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val nextCap = (ceilingGb + 1.0).coerceAtMost(32.0)
                            val res = QazHybridStorageEngine.backend(context).setCeilingGb(nextCap)
                            withContext(Dispatchers.Main) {
                                statusNotice = res.fold(
                                    onSuccess = { String.format(Locale.US, "Ceiling -> %.1f GB", nextCap) },
                                    onFailure = { "Resize blocked: ${it.message}" },
                                )
                            }
                            refresh()
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("qazdisk_resize_btn"),
                ) { Text("+1 GB Cap") }
            }
            if (statusNotice.isNotBlank()) {
                Text(statusNotice, style = MaterialTheme.typography.labelSmall, color = QazEmerald)
            }
            Surface(color = QazSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                Text(probeSummary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazEmerald, modifier = Modifier.padding(10.dp))
            }
            Text("Sparse VFS Browser (/sparse${if (sparsePath == "/") "" else sparsePath}) · Active Host Tier L${activeTier.level}", style = MaterialTheme.typography.labelMedium, color = QazAmber)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("/", "/etc", "/home", "/var", "/opt").forEach { dir ->
                    Surface(
                        color = if (sparsePath == dir) QazCyan.copy(alpha = 0.2f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (sparsePath == dir) QazCyan else QazBorder),
                        modifier = Modifier.sizeIn(minHeight = 36.dp).clickable { sparsePath = dir },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(dir, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazCyan)
                        }
                    }
                }
            }
            sparseNodes.forEach { n ->
                Surface(color = QazSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (n.isDir) "${n.name}/" else n.name, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = if (n.isDir) QazCyan else MaterialTheme.colorScheme.onSurface)
                        Text(if (n.isDir) "DIR" else "${n.sizeBytes} B", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    }
                }
            }
        }
    }
}

@Composable
fun BootChainPanel(activeTier: IsolationTier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stages by remember { mutableStateOf<List<BootStageEntry>>(emptyList()) }

    fun executeBootCheck() {
        scope.launch(Dispatchers.IO) {
            val res = QazHybridStorageEngine.runBootChain(context, activeTier)
            withContext(Dispatchers.Main) { stages = res }
        }
    }

    LaunchedEffect(activeTier) { executeBootCheck() }

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_bootchain"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("bootchain · 5-Stage Rootless Sequence", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
                Button(
                    onClick = { executeBootCheck() },
                    modifier = Modifier.height(48.dp).testTag("bootchain_run_btn"),
                ) { Text("Verify") }
            }
            stages.forEach { st ->
                Surface(color = QazSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("[${st.status}] ${st.id} · ${st.label}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = if (st.status == "PASS") QazEmerald else QazAmber)
                            Text("${st.elapsedMs}ms", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        }
                        Text(st.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun JqCsvLabPanel(activeTier: IsolationTier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var modeCsv by rememberSaveable { mutableStateOf(false) }
    var fileRel by rememberSaveable { mutableStateOf("") }
    var rawInput by rememberSaveable { mutableStateOf("{\"engine\":\"QAZ Gemstone\",\"tier\":3,\"pipes\":true,\"themes\":6}") }
    var formattedOutput by rememberSaveable { mutableStateOf("") }

    fun transform() {
        val text = rawInput.trim()
        formattedOutput = if (!modeCsv) {
            runCatching {
                when {
                    text.startsWith("{") -> JSONObject(text).toString(2)
                    text.startsWith("[") -> JSONArray(text).toString(2)
                    else -> "Error: Input must start with '{' or '['."
                }
            }.getOrElse { "jq error: ${it.message}" }
        } else {
            val rows = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(40)
                .map { line -> line.split(',').map { it.trim().trim('"') } }
            if (rows.isEmpty()) "CSV input empty"
            else {
                val cols = rows.maxOf { it.size }
                val widths = IntArray(cols) { c -> rows.maxOf { r -> r.getOrElse(c) { "" }.length }.coerceIn(3, 24) }
                val sep = "+" + widths.joinToString("+") { "-".repeat(it + 2) } + "+"
                buildString {
                    appendLine(sep)
                    rows.forEachIndexed { rIdx, row ->
                        val fmt = (0 until cols).joinToString("|") { c -> " " + row.getOrElse(c) { "" }.take(widths[c]).padEnd(widths[c]) + " " }
                        appendLine("|$fmt|")
                        if (rIdx == 0) appendLine(sep)
                    }
                    append(sep)
                }
            }
        }
    }

    LaunchedEffect(Unit) { transform() }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_jq"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("jq & csv · Structured Data Lab", style = MaterialTheme.typography.titleMedium, color = QazViolet)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        modeCsv = false
                        if (rawInput.contains(',') && !rawInput.trim().startsWith("{")) {
                            rawInput = "{\"engine\":\"QAZ Gemstone\",\"tier\":3,\"pipes\":true}"
                        }
                        transform()
                    }, modifier = Modifier.height(40.dp)) { Text("JSON") }
                    OutlinedButton(onClick = {
                        modeCsv = true
                        rawInput = "tool,tier,status\nqazdisk,L4,PASS\nbootchain,L1,PASS\npipes,L2,READY"
                        transform()
                    }, modifier = Modifier.height(40.dp)) { Text("CSV") }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = fileRel, onValueChange = { fileRel = it }, label = { Text("Load from L${activeTier.level} (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = {
                    scope.launch(Dispatchers.IO) {
                        IsolationPolicyGuard.readFileText(context, activeTier, fileRel).onSuccess {
                            withContext(Dispatchers.Main) { rawInput = it; transform() }
                        }.onFailure { err ->
                            withContext(Dispatchers.Main) { formattedOutput = "Load failed: ${err.message}" }
                        }
                    }
                }, modifier = Modifier.height(48.dp)) { Text("Load") }
            }
            OutlinedTextField(
                value = rawInput,
                onValueChange = { rawInput = it },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { transform() }, modifier = Modifier.height(48.dp).testTag("jq_transform_btn")) {
                Text(if (modeCsv) "Render CSV Table" else "Pretty-Print JSON")
            }
            Surface(color = QazTerminalBg, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                Text(formattedOutput, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazCyan, modifier = Modifier.padding(10.dp))
            }
        }
    }
}

@Composable
fun DiffStudioPanel(activeTier: IsolationTier) {
    val context = LocalContext.current
    var pathA by rememberSaveable { mutableStateOf("notes/WORKFLOW.md") }
    var pathB by rememberSaveable { mutableStateOf("notes/WORKFLOW.md") }
    var diffReport by rememberSaveable { mutableStateOf("Enter two relative paths in L${activeTier.level} and tap Run Diff.") }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_diff"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("diff · Unified Container Comparator (L${activeTier.level})", style = MaterialTheme.typography.titleMedium, color = QazAmber)
            OutlinedTextField(value = pathA, onValueChange = { pathA = it }, label = { Text("File A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = pathB, onValueChange = { pathB = it }, label = { Text("File B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { diffReport = QazSecDevWorkbench.diffContainerFiles(context, activeTier, pathA, pathB) },
                modifier = Modifier.height(48.dp).testTag("diff_run_btn"),
            ) { Text("Run Unified Diff") }
            Surface(color = QazTerminalBg, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    diffReport.lines().forEach { line ->
                        val color = when {
                            line.startsWith("+") && !line.startsWith("+++") -> QazEmerald
                            line.startsWith("-") && !line.startsWith("---") -> QazCoral
                            line.startsWith("@@") || line.startsWith("===") -> QazCyan
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Text(line, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = color)
                    }
                }
            }
        }
    }
}

@Composable
fun EnvCtlLintPanel(activeTier: IsolationTier) {
    val context = LocalContext.current
    var keyText by rememberSaveable { mutableStateOf("QAZ_WORKSPACE_MODE") }
    var valText by rememberSaveable { mutableStateOf("hybrid") }
    var envMap by remember { mutableStateOf(QazSecDevWorkbench.loadEnvMap(context)) }
    var lintPath by rememberSaveable { mutableStateOf("notes/WORKFLOW.md") }
    var output by rememberSaveable { mutableStateOf("Manage persistent Tier 2 variables or run static script lint.") }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_envctl"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("envctl & lint · Persistent Env & Linter", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = keyText, onValueChange = { keyText = it }, label = { Text("Var Key") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = valText, onValueChange = { valText = it }, label = { Text("Value") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val res = QazSecDevWorkbench.setEnvVar(context, keyText, valText)
                    output = res.fold(onSuccess = { "Set $keyText=$valText" }, onFailure = { "Error: ${it.message}" })
                    envMap = QazSecDevWorkbench.loadEnvMap(context)
                }, modifier = Modifier.height(48.dp).testTag("envctl_set_btn")) { Text("Set Env") }
                OutlinedButton(onClick = {
                    val res = QazSecDevWorkbench.unsetEnvVar(context, keyText)
                    output = res.fold(onSuccess = { "Unset $keyText" }, onFailure = { "Error: ${it.message}" })
                    envMap = QazSecDevWorkbench.loadEnvMap(context)
                }, modifier = Modifier.height(48.dp)) { Text("Unset") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = lintPath, onValueChange = { lintPath = it }, label = { Text("Lint File (L${activeTier.level})") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = {
                    output = QazSecDevWorkbench.lintScript(context, activeTier, lintPath)
                }, modifier = Modifier.height(48.dp).testTag("envctl_lint_btn")) { Text("Lint") }
            }
            Surface(color = QazTerminalBg, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(output, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazCyan)
                    if (envMap.isNotEmpty()) {
                        Text("--- Active Tier 2 Vars (${envMap.size}) ---", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                        envMap.toSortedMap().forEach { (k, v) ->
                            Text("$k=$v", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NetstatProbePanel(onRunInTerminal: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hostQuery by rememberSaveable { mutableStateOf("example.com") }
    var report by rememberSaveable { mutableStateOf("Reading local interface telemetry...") }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(tick) {
        withContext(Dispatchers.IO) {
            val snap = NetworkConnectivityProbe.read(context, localLlmPort = 11434, probeLoopback = true)
            report = buildString {
                appendLine("=== QAZ NETSTAT INTERFACE TELEMETRY ===")
                appendLine("Transport : ${snap.transportLabel} (active=${snap.hasActiveNetwork}, validated=${snap.validated})")
                appendLine("Interface : ${snap.interfaceName ?: "Unavailable"}")
                appendLine("IPv4      : ${snap.ipv4Addresses.joinToString(", ").ifEmpty { "None" }}")
                appendLine("DNS       : ${snap.dnsServers.joinToString(", ").ifEmpty { "None" }}")
                append("Loopback  : 127.0.0.1:11434 (${if (snap.loopbackLlmOpen) "OPEN" else "IDLE"})")
            }
        }
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_netstat"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("netstat · Network & Socket Probe", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                OutlinedButton(onClick = { tick++ }, modifier = Modifier.height(48.dp)) { Text("Refresh") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = hostQuery, onValueChange = { hostQuery = it }, label = { Text("DNS Lookup Host") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = {
                    scope.launch(Dispatchers.IO) {
                        val dnsText = runCatching {
                            InetAddress.getAllByName(hostQuery.trim()).joinToString("\n") { "  ${it.hostAddress} (${it.canonicalHostName})" }
                        }.getOrElse { "DNS error: ${it.message}" }
                        withContext(Dispatchers.Main) { report = "=== DNS $hostQuery ===\n$dnsText" }
                    }
                }, modifier = Modifier.height(48.dp).testTag("netstat_dns_btn")) { Text("DNS") }
            }
            OutlinedButton(onClick = { onRunInTerminal("qaz-net") }, modifier = Modifier.height(44.dp)) {
                Text("Open qaz-net in Terminal")
            }
            Surface(color = QazTerminalBg, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                Text(report, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazEmerald, modifier = Modifier.padding(10.dp))
            }
        }
    }
}
