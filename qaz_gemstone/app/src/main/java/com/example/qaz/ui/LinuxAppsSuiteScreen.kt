package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.engines.CronJobItem
import com.example.qaz.engines.CurlResponse
import com.example.qaz.engines.GitCommitEntry
import com.example.qaz.engines.GitStatusItem
import com.example.qaz.engines.GrepMatch
import com.example.qaz.engines.LinuxToolkitEngine
import com.example.qaz.engines.QazSecDevWorkbench
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LinuxAppsSuiteScreen(
    activeLinuxApp: LinuxAppKind,
    activeTier: IsolationTier,
    ptyCount: Int,
    openWindowCount: Int,
    isMediaPlaying: Boolean,
    installedPkgCount: Int,
    isLinuxDesktopMode: Boolean,
    onSelectLinuxApp: (LinuxAppKind) -> Unit,
    onOpenInVim: (IsolationTier, String) -> Unit,
    onRunInTerminal: (String) -> Unit,
    onBackToDesktop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var toolMenuOpen by remember { mutableStateOf(false) }
    var secDevLabOpen by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header + Tool Dropdown + Scrollable Quick Chips for all 10 Linux Apps
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeLinuxApp.title} (${activeLinuxApp.command})",
                            style = MaterialTheme.typography.titleMedium,
                            color = QazCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("linux_suite_active_title"),
                        )
                        Text(
                            text = "${activeLinuxApp.subtitle} · Rec: L${activeLinuxApp.defaultTier.level}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = if (secDevLabOpen) QazViolet.copy(alpha = 0.25f) else QazTerminalBg.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (secDevLabOpen) QazViolet else QazViolet.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { secDevLabOpen = !secDevLabOpen }
                                .testTag("linux_secdev_lab_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text("SecDev Lab", style = MaterialTheme.typography.labelMedium, color = QazViolet)
                            }
                        }

                        Box {
                            Surface(
                                color = QazCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { toolMenuOpen = true }
                                    .testTag("linux_tools_dropdown_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text("${LinuxAppKind.entries.size} Apps", style = MaterialTheme.typography.labelMedium, color = QazCyan)
                                    Icon(Icons.Default.ExpandMore, contentDescription = "Select Linux App", tint = QazCyan)
                                }
                            }
                            DropdownMenu(
                                expanded = toolMenuOpen,
                                onDismissRequest = { toolMenuOpen = false },
                                containerColor = QazSurfaceElevated,
                            ) {
                                LinuxAppKind.entries.forEach { app ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = "${app.command} — ${app.title}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (app == activeLinuxApp) QazCyan else MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = "Auto-Protect L${app.defaultTier.level} · ${app.subtitle}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        trailingIcon = if (app == activeLinuxApp) {
                                            { Icon(Icons.Default.Check, contentDescription = null, tint = QazCyan) }
                                        } else null,
                                        onClick = {
                                            toolMenuOpen = false
                                            secDevLabOpen = false
                                            onSelectLinuxApp(app)
                                        },
                                        modifier = Modifier.testTag("linux_menu_item_${app.command}"),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LinuxAppKind.entries.forEach { app ->
                        val selected = !secDevLabOpen && app == activeLinuxApp
                        Surface(
                            color = if (selected) QazCyan.copy(alpha = 0.22f) else QazTerminalBg.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    secDevLabOpen = false
                                    onSelectLinuxApp(app)
                                }
                                .testTag("linux_chip_${app.command}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = app.command,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Linux App Workspace (or Defensive SecDev Lab)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (secDevLabOpen) {
                SecDevLabPanel(activeTier = activeTier)
            } else {
                when (activeLinuxApp) {
                    LinuxAppKind.HTOP -> HtopPanel(ptyCount, openWindowCount, isMediaPlaying, activeTier)
                    LinuxAppKind.NANO -> NanoEditorPanel(activeTier, onBackToDesktop)
                    LinuxAppKind.GIT -> GitStudioPanel()
                    LinuxAppKind.CURL -> CurlClientPanel()
                    LinuxAppKind.GREP -> GrepFinderPanel(activeTier, onOpenInVim)
                    LinuxAppKind.HEXEDIT -> HexEditPanel(activeTier)
                    LinuxAppKind.CRON -> CronRunnerPanel()
                    LinuxAppKind.TAR -> TarArchivePanel(activeTier)
                    LinuxAppKind.MAN -> ManPagesPanel(onRunInTerminal)
                    LinuxAppKind.QAZFETCH -> QazFetchPanel(activeTier, installedPkgCount, ptyCount, isLinuxDesktopMode)
                    LinuxAppKind.STORAGE -> QazDiskStoragePanel(activeTier)
                    LinuxAppKind.BOOTCHAIN -> BootChainPanel(activeTier)
                    LinuxAppKind.JQ -> JqCsvLabPanel(activeTier)
                    LinuxAppKind.DIFF -> DiffStudioPanel(activeTier)
                    LinuxAppKind.ENVCTL -> EnvCtlLintPanel(activeTier)
                    LinuxAppKind.NETSTAT -> NetstatProbePanel(onRunInTerminal)
                }
            }
        }
    }
}

@Composable
private fun HtopPanel(
    ptyCount: Int,
    openWindowCount: Int,
    isMediaPlaying: Boolean,
    activeTier: IsolationTier,
) {
    var refreshTick by remember { mutableIntStateOf(0) }
    val rows = remember(refreshTick, ptyCount, openWindowCount, isMediaPlaying, activeTier) {
        LinuxToolkitEngine.snapshotProcesses(ptyCount, openWindowCount, isMediaPlaying, activeTier)
    }
    val rt = Runtime.getRuntime()
    val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)).coerceAtLeast(1)
    val maxMb = (rt.maxMemory() / (1024 * 1024)).coerceAtLeast(1)
    val ratio = (usedMb.toFloat() / maxMb.toFloat()).coerceIn(0.05f, 1f)

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = Modifier
            .fillMaxSize()
            .testTag("linux_panel_htop"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("htop · Rootless Process & Tier Telemetry", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
                OutlinedButton(onClick = { refreshTick++ }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh htop")
                    Spacer(Modifier.width(4.dp))
                    Text("Poll")
                }
            }
            Text("JVM Heap: $usedMb MB / $maxMb MB (${(ratio * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = QazCyan)
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth(),
                color = QazCyan,
                trackColor = QazSurface,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )

            Row(modifier = Modifier.fillMaxWidth().background(QazSurface).padding(6.dp)) {
                Text("PID", style = MaterialTheme.typography.labelSmall, color = QazAmber, modifier = Modifier.width(48.dp))
                Text("TIER", style = MaterialTheme.typography.labelSmall, color = QazAmber, modifier = Modifier.width(40.dp))
                Text("CPU", style = MaterialTheme.typography.labelSmall, color = QazAmber, modifier = Modifier.width(52.dp))
                Text("MEM", style = MaterialTheme.typography.labelSmall, color = QazAmber, modifier = Modifier.width(64.dp))
                Text("COMMAND", style = MaterialTheme.typography.labelSmall, color = QazAmber, modifier = Modifier.weight(1f))
            }
            rows.forEach { p ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 3.dp)) {
                    Text("${p.pid}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazCyan, modifier = Modifier.width(48.dp))
                    Text(p.tier, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazViolet, modifier = Modifier.width(40.dp))
                    Text(p.cpuPct, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazEmerald, modifier = Modifier.width(52.dp))
                    Text(p.memMb, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
                    Text("${p.name} [${p.state}]", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun NanoEditorPanel(
    activeTier: IsolationTier,
    onBackToDesktop: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var targetTier by remember(activeTier) { mutableStateOf(activeTier) }
    var filePath by rememberSaveable { mutableStateOf("notes/WORKFLOW.md") }
    var bufferText by rememberSaveable { mutableStateOf("") }
    var searchTerm by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("nano 7.2 · ^O Write · ^W WhereIs · ^K Cut Line") }

    LaunchedEffect(targetTier, filePath) {
        withContext(Dispatchers.IO) {
            IsolationPolicyGuard.readFileText(context, targetTier, filePath)
                .onSuccess { bufferText = it; status = "Loaded $filePath (${targetTier.shortTitle})" }
                .onFailure { status = it.message ?: "New unsaved buffer in ${targetTier.shortTitle}" }
        }
    }

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_nano"),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IsolationTier.entries.forEach { t ->
                    Surface(
                        color = if (t == targetTier) tierAccentColor(t).copy(alpha = 0.2f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (t == targetTier) tierAccentColor(t) else QazBorder),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable { targetTier = t },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("L${t.level}", style = MaterialTheme.typography.labelSmall, color = tierAccentColor(t))
                        }
                    }
                }
                OutlinedTextField(
                    value = filePath,
                    onValueChange = { filePath = it },
                    label = { Text("Relative Path") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = bufferText,
                onValueChange = { bufferText = it },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("nano_editor_field"),
            )

            Text(status, style = MaterialTheme.typography.labelSmall, color = QazAmber, maxLines = 1, overflow = TextOverflow.Ellipsis)

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val res = IsolationPolicyGuard.writeFileText(context, targetTier, filePath, bufferText)
                            status = res.fold(
                                onSuccess = { "[ Wrote ${bufferText.lines().size} lines to $filePath ]" },
                                onFailure = { it.message ?: "Write blocked by isolation policy" },
                            )
                        }
                    },
                    modifier = Modifier.height(48.dp).testTag("nano_write_btn"),
                ) { Text("^O Write") }

                OutlinedButton(
                    onClick = {
                        val lines = bufferText.lines()
                        bufferText = if (lines.size <= 1) "" else lines.dropLast(1).joinToString("\n")
                        status = "Cut trailing line"
                    },
                    modifier = Modifier.height(48.dp),
                ) { Text("^K Cut") }

                OutlinedTextField(
                    value = searchTerm,
                    onValueChange = { searchTerm = it },
                    placeholder = { Text("Search") },
                    singleLine = true,
                    modifier = Modifier.width(120.dp),
                )
                OutlinedButton(
                    onClick = {
                        val idx = bufferText.indexOf(searchTerm, ignoreCase = true)
                        status = if (idx >= 0) "Found \"$searchTerm\" at offset $idx" else "Not found: $searchTerm"
                    },
                    modifier = Modifier.height(48.dp),
                ) { Text("^W Find") }

                OutlinedButton(onClick = onBackToDesktop, modifier = Modifier.height(48.dp)) { Text("^X Exit") }
            }
        }
    }
}

@Composable
private fun GitStudioPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statuses by remember { mutableStateOf<List<GitStatusItem>>(emptyList()) }
    var commits by remember { mutableStateOf<List<GitCommitEntry>>(emptyList()) }
    var commitMessage by rememberSaveable { mutableStateOf("chore: workspace snapshot") }
    var statusBanner by rememberSaveable { mutableStateOf("Tier 3 Workspace Snapshot Repository") }
    var diffOutput by rememberSaveable { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch(Dispatchers.IO) {
            val (s, c) = LinuxToolkitEngine.inspectGitStatus(context)
            statuses = s
            commits = c
        }
    }

    LaunchedEffect(Unit) { reload() }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_git"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("git Studio · Tier 3 SHA-256 Snapshots", style = MaterialTheme.typography.titleMedium, color = QazViolet)
            Text(statusBanner, style = MaterialTheme.typography.labelSmall, color = QazEmerald)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = commitMessage,
                    onValueChange = { commitMessage = it },
                    label = { Text("Commit Message") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val entry = LinuxToolkitEngine.commitGitSnapshot(context, commitMessage)
                            statusBanner = "Committed [${entry.commitHash}] (${entry.fileCount} files)"
                            diffOutput = null
                            reload()
                        }
                    },
                    modifier = Modifier.height(48.dp).testTag("git_commit_btn"),
                ) { Text("Commit") }
            }
            Text("Working Tree (${statuses.size} files)", style = MaterialTheme.typography.labelMedium, color = QazCyan)
            statuses.take(20).forEach { item ->
                val color = when (item.status) {
                    "CLEAN" -> QazEmerald
                    "MODIFIED" -> QazAmber
                    else -> QazMagenta
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(item.relativePath, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${item.status} · ${item.shaShort}", style = MaterialTheme.typography.labelSmall, color = color)
                        OutlinedButton(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    diffOutput = LinuxToolkitEngine.diffWorkingFile(context, item.relativePath)
                                        .getOrElse { it.message ?: "Diff unavailable" }
                                }
                            },
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("git_diff_btn_${item.relativePath}"),
                        ) { Text("Diff", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
            diffOutput?.let { diffText ->
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("git_diff_box"),
                ) {
                    Text(
                        text = diffText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            Text("Commit History (${commits.size})", style = MaterialTheme.typography.labelMedium, color = QazCyan)
            commits.take(10).forEach { c ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "[${c.commitHash}] ${c.timestamp} · ${c.message} (${c.fileCount}f)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                val res = LinuxToolkitEngine.checkoutGitSnapshot(context, c.commitHash)
                                statusBanner = res.fold(
                                    onSuccess = { count -> "Restored $count file(s) from [${c.commitHash}]" },
                                    onFailure = { err -> "Restore failed: ${err.message}" },
                                )
                                reload()
                            }
                        },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("git_restore_${c.commitHash}"),
                    ) { Text("Restore", style = MaterialTheme.typography.labelSmall, color = QazAmber) }
                }
            }
        }
    }
}

@Composable
private fun CurlClientPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urlInput by rememberSaveable { mutableStateOf("https://example.com") }
    var method by rememberSaveable { mutableStateOf("GET") }
    var methodMenu by remember { mutableStateOf(false) }
    var showPayloadOpts by rememberSaveable { mutableStateOf(false) }
    var headersInput by rememberSaveable { mutableStateOf("") }
    var bodyInput by rememberSaveable { mutableStateOf("") }
    var saveNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var response by remember { mutableStateOf<CurlResponse?>(null) }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_curl"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("curl · HTTP/HTTPS Client", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                OutlinedButton(
                    onClick = { showPayloadOpts = !showPayloadOpts },
                    modifier = Modifier.sizeIn(minHeight = 36.dp),
                ) { Text(if (showPayloadOpts) "Hide Headers/Body" else "+ Headers / Body", style = MaterialTheme.typography.labelSmall) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    OutlinedButton(onClick = { methodMenu = true }, modifier = Modifier.height(48.dp)) {
                        Text("$method ▾")
                    }
                    DropdownMenu(expanded = methodMenu, onDismissRequest = { methodMenu = false }, containerColor = QazSurfaceElevated) {
                        listOf("GET", "HEAD", "POST", "PUT", "DELETE").forEach { m ->
                            DropdownMenuItem(text = { Text(m) }, onClick = { method = m; methodMenu = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Endpoint URL") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        isLoading = true
                        saveNotice = null
                        scope.launch(Dispatchers.IO) {
                            response = LinuxToolkitEngine.executeCurl(urlInput, method, headersInput, bodyInput)
                            isLoading = false
                        }
                    },
                    modifier = Modifier.height(48.dp).testTag("curl_send_btn"),
                ) { Text(if (isLoading) "..." else "Send") }
            }
            if (showPayloadOpts) {
                OutlinedTextField(
                    value = headersInput,
                    onValueChange = { headersInput = it },
                    label = { Text("Headers (Key: Value per line)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (method == "POST" || method == "PUT") {
                    OutlinedTextField(
                        value = bodyInput,
                        onValueChange = { bodyInput = it },
                        label = { Text("Request Body (JSON/Text)") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            val resp = response
            if (resp != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (resp.error != null) "ERR: ${resp.error}" else "HTTP ${resp.statusCode} · ${resp.elapsedMs} ms",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (resp.error != null) QazCoral else QazEmerald,
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                saveNotice = LinuxToolkitEngine.saveCurlResponseToTier3(context, urlInput, resp)
                                    .fold(onSuccess = { "Saved to Tier 3 $it" }, onFailure = { "Save failed: ${it.message}" })
                            }
                        },
                        modifier = Modifier.sizeIn(minHeight = 36.dp).testTag("curl_save_btn"),
                    ) { Text("Save to L3", style = MaterialTheme.typography.labelSmall, color = QazAmber) }
                }
                saveNotice?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = QazEmerald) }
                if (resp.headersSummary.isNotBlank()) {
                    Text(resp.headersSummary, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazAmber)
                }
                Surface(color = QazTerminalBg, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = resp.bodyPreview.ifBlank { "(no response body)" },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            } else {
                Text("Enter an HTTPS URL and tap Send to inspect status code, headers, and response payload.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GrepFinderPanel(
    activeTier: IsolationTier,
    onOpenInVim: (IsolationTier, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchTier by remember(activeTier) { mutableStateOf(activeTier) }
    var query by rememberSaveable { mutableStateOf("QAZ") }
    var matches by remember { mutableStateOf<List<GrepMatch>>(emptyList()) }

    LaunchedEffect(searchTier) {
        withContext(Dispatchers.IO) { matches = LinuxToolkitEngine.grepInTier(context, searchTier, query) }
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_grep"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("grep & find · Isolated Tier Search", style = MaterialTheme.typography.titleMedium, color = QazCyan)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IsolationTier.entries.forEach { t ->
                    Surface(
                        color = if (t == searchTier) tierAccentColor(t).copy(alpha = 0.2f) else QazTerminalBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (t == searchTier) tierAccentColor(t) else QazBorder),
                        modifier = Modifier.weight(1f).sizeIn(minHeight = 40.dp).clickable { searchTier = t },
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("L${t.level}", style = MaterialTheme.typography.labelSmall, color = tierAccentColor(t)) }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search Pattern") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(
                    onClick = { scope.launch(Dispatchers.IO) { matches = LinuxToolkitEngine.grepInTier(context, searchTier, query) } },
                    modifier = Modifier.height(48.dp).testTag("grep_run_btn"),
                ) { Text("Find") }
            }
            Text("${matches.size} matches in ${searchTier.shortTitle} (tap to open in Vim)", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
            matches.forEach { m ->
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenInVim(m.tier, m.relativePath) },
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("${m.relativePath}:${m.lineNumber}", style = MaterialTheme.typography.labelMedium, color = QazCyan)
                        Text(m.linePreview, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun HexEditPanel(activeTier: IsolationTier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tier by remember(activeTier) { mutableStateOf(activeTier) }
    var path by rememberSaveable { mutableStateOf("notes/WORKFLOW.md") }
    var filterText by rememberSaveable { mutableStateOf("") }
    var dump by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(tier, path) {
        withContext(Dispatchers.IO) {
            dump = LinuxToolkitEngine.readHexDump(context, tier, path)
                .getOrElse { it.message ?: "Select a valid file inside ${tier.dirName}" }
        }
    }

    val filteredDump = remember(dump, filterText) {
        val q = filterText.trim()
        if (q.isEmpty()) dump else dump.lines().filter { it.contains(q, ignoreCase = true) }.joinToString("\n").ifEmpty { "No hex/ASCII lines match '$q'" }
    }

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_hexedit"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("hexedit · Binary & Hex Inspector", style = MaterialTheme.typography.titleMedium, color = QazAmber)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IsolationTier.entries.forEach { t ->
                    Surface(
                        color = if (t == tier) tierAccentColor(t).copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (t == tier) tierAccentColor(t) else QazBorder),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 40.dp)
                            .clickable { tier = t }
                            .testTag("hexedit_tier_L${t.level}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("L${t.level}", style = MaterialTheme.typography.labelSmall, color = tierAccentColor(t)) }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = path, onValueChange = { path = it }, label = { Text("Relative File") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            dump = LinuxToolkitEngine.readHexDump(context, tier, path).getOrElse { it.message ?: "Unable to read file" }
                        }
                    },
                    modifier = Modifier.height(48.dp),
                ) { Text("Dump") }
            }
            OutlinedTextField(
                value = filterText,
                onValueChange = { filterText = it },
                label = { Text("Filter hex bytes or ASCII...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("hexedit_filter_input"),
            )
            Text(filteredDump, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazEmerald)
        }
    }
}

@Composable
private fun SecDevLabPanel(activeTier: IsolationTier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeSubTab by rememberSaveable { mutableIntStateOf(0) }
    var outputText by rememberSaveable { mutableStateOf("Select a SecDev utility above to inspect tokens, TLS/headers, /proc, or lint files.") }
    var isBusy by remember { mutableStateOf(false) }

    // JWT & Crypto state
    var jwtInput by rememberSaveable { mutableStateOf("") }
    var b64Input by rememberSaveable { mutableStateOf("QAZ_Gemstone_Rootless") }
    var hmacKey by rememberSaveable { mutableStateOf("qaz-dev-secret") }

    // TLS / Audit state
    var endpointInput by rememberSaveable { mutableStateOf("https://example.com") }

    // Proc state
    var procSection by rememberSaveable { mutableStateOf("summary") }

    // Lint / Diff state
    var fileAPath by rememberSaveable { mutableStateOf("notes/WORKFLOW.md") }
    var fileBPath by rememberSaveable { mutableStateOf("notes/WORKFLOW.md") }

    // C++20 Sandbox state
    var cppSource by rememberSaveable {
        mutableStateOf(
            """
            #include <iostream>
            #include <vector>
            #include <algorithm>
            #include <format>

            int main() {
                std::vector<int> ports = {443, 22, 8080, 80};
                std::sort(ports.begin(), ports.end());
                std::cout << std::format("C++{} Sorted count={}", 20, ports.size()) << std::endl;
                for (auto p : ports) std::cout << p << " ";
                std::cout << std::endl;
                return 0;
            }
            """.trimIndent()
        )
    }

    val subTabs = listOf("JWT/Crypto", "TLS/Audit", "Proc/SELinux", "Lint/Diff", "C++20 Lab")

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_secdev_lab"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("QAZ Defensive SecDev & Debug Workbench", style = MaterialTheme.typography.titleMedium, color = QazViolet)
            Text(
                "Authorized defensive auditing, forensic decoding, /proc introspection, C++20 sandbox, and static linting in ${activeTier.shortTitle}.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                subTabs.withIndex().toList().chunked(3).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItems.forEach { (idx, label) ->
                            val selected = activeSubTab == idx
                            val tabTag = when (idx) {
                                0 -> "secdev_tab_jwt"
                                1 -> "secdev_tab_tls"
                                2 -> "secdev_tab_proc"
                                3 -> "secdev_tab_lint"
                                else -> "secdev_tab_cpp"
                            }
                            Surface(
                                color = if (selected) QazViolet.copy(alpha = 0.22f) else QazTerminalBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) QazViolet else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { activeSubTab = idx }
                                    .testTag(tabTag),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (activeSubTab) {
                0 -> {
                    OutlinedTextField(
                        value = jwtInput,
                        onValueChange = { jwtInput = it },
                        label = { Text("JWT Token (header.payload.sig)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("secdev_jwt_input"),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { outputText = QazSecDevWorkbench.inspectJwt(jwtInput) },
                            modifier = Modifier.height(48.dp).testTag("secdev_jwt_run_btn"),
                        ) { Text("Decode JWT") }
                        OutlinedButton(
                            onClick = { outputText = QazSecDevWorkbench.base64Transform("enc", b64Input) },
                            modifier = Modifier.height(48.dp).testTag("secdev_b64_enc_btn"),
                        ) { Text("B64 Enc") }
                        OutlinedButton(
                            onClick = { outputText = QazSecDevWorkbench.computeHash("sha256", b64Input) },
                            modifier = Modifier.height(48.dp).testTag("secdev_sha256_btn"),
                        ) { Text("SHA-256") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = b64Input, onValueChange = { b64Input = it }, label = { Text("Payload / Text") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = hmacKey, onValueChange = { hmacKey = it }, label = { Text("HMAC Key") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(
                        onClick = { outputText = QazSecDevWorkbench.computeHmac("sha256", hmacKey, b64Input) },
                        modifier = Modifier.height(48.dp).testTag("secdev_hmac_btn"),
                    ) { Text("Compute HMAC-SHA256") }
                }
                1 -> {
                    OutlinedTextField(
                        value = endpointInput,
                        onValueChange = { endpointInput = it },
                        label = { Text("Authorized Endpoint (host[:port] or https://url)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("secdev_tls_input"),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                isBusy = true
                                scope.launch(Dispatchers.IO) {
                                    val res = QazSecDevWorkbench.inspectTlsEndpoint(endpointInput)
                                    withContext(Dispatchers.Main) {
                                        outputText = res
                                        isBusy = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("secdev_tls_run_btn"),
                        ) { Text(if (isBusy) "..." else "Inspect TLS") }
                        OutlinedButton(
                            onClick = {
                                isBusy = true
                                scope.launch(Dispatchers.IO) {
                                    val res = QazSecDevWorkbench.auditHttpSecurityHeaders(endpointInput)
                                    withContext(Dispatchers.Main) {
                                        outputText = res
                                        isBusy = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("secdev_audit_run_btn"),
                        ) { Text(if (isBusy) "..." else "Audit Headers") }
                    }
                }
                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("summary", "status", "maps", "meminfo", "cpuinfo", "selinux").chunked(3).forEach { triplet ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                triplet.forEach { sec ->
                                    val selected = procSection == sec
                                    Surface(
                                        color = if (selected) QazCyan.copy(alpha = 0.2f) else QazTerminalBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable {
                                                procSection = sec
                                                outputText = QazSecDevWorkbench.inspectProcEntry(sec)
                                            }
                                            .testTag("secdev_proc_$sec"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                            Text(sec, style = MaterialTheme.typography.labelSmall, color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { outputText = QazSecDevWorkbench.inspectProcEntry(procSection) },
                        modifier = Modifier.height(48.dp).testTag("secdev_proc_refresh_btn"),
                    ) { Text("Inspect /proc ($procSection)") }
                }
                3 -> {
                    OutlinedTextField(
                        value = fileAPath,
                        onValueChange = { fileAPath = it },
                        label = { Text("Primary File (L${activeTier.level})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("secdev_lint_file_a"),
                    )
                    OutlinedTextField(
                        value = fileBPath,
                        onValueChange = { fileBPath = it },
                        label = { Text("Compare File B for Diff (L${activeTier.level})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("secdev_lint_file_b"),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { outputText = QazSecDevWorkbench.lintScript(context, activeTier, fileAPath) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("secdev_lint_run_btn"),
                        ) { Text("Static Lint") }
                        OutlinedButton(
                            onClick = { outputText = QazSecDevWorkbench.diffContainerFiles(context, activeTier, fileAPath, fileBPath) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("secdev_diff_run_btn"),
                        ) { Text("Unified Diff") }
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = cppSource,
                        onValueChange = { cppSource = it },
                        label = { Text("C++20 Sandbox Source") },
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth().testTag("secdev_cpp_input"),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                val res = com.example.qaz.engines.CppSandboxEngine.execute(cppSource)
                                outputText = buildString {
                                    appendLine(res.stdout)
                                    if (res.error != null) appendLine("Error: ${res.error}")
                                    if (res.safetyWarnings.isNotEmpty()) {
                                        appendLine("[Safety Advisories]")
                                        res.safetyWarnings.forEach { appendLine("  $it") }
                                    }
                                    append("Exit ${res.exitCode} · ${res.elapsedMs}ms")
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("secdev_cpp_run_btn"),
                        ) { Text("Run C++20") }
                        OutlinedButton(
                            onClick = {
                                val diag = org.qaz.gemstone.terminal.NativePty.queryDiagnostics()
                                outputText = diag.formatReport()
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("secdev_cpp_diag_btn"),
                        ) { Text("JNI Diag") }
                    }
                }
            }

            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = outputText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazEmerald,
                    modifier = Modifier.padding(10.dp).testTag("secdev_output_box"),
                )
            }
        }
    }
}

@Composable
private fun CronRunnerPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var jobs by remember { mutableStateOf(LinuxToolkitEngine.defaultCronJobs()) }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_cron"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("cron · Rootless Scheduled Task Runner", style = MaterialTheme.typography.titleMedium, color = QazCyan)
            jobs.forEach { job: CronJobItem ->
                Surface(color = QazTerminalBg, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.title, style = MaterialTheme.typography.titleSmall, color = QazCyan)
                            Text("${job.scheduleLabel} · L${job.targetTier.level} · ${job.commandSummary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(job.lastRunSummary, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazEmerald)
                        }
                        Button(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val result = LinuxToolkitEngine.runCronJob(context, job)
                                    jobs = jobs.map { if (it.id == job.id) it.copy(lastRunSummary = result) else it }
                                }
                            },
                            modifier = Modifier.height(48.dp).testTag("cron_run_${job.id}"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Run ${job.title}")
                            Spacer(Modifier.width(4.dp))
                            Text("Run")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarArchivePanel(activeTier: IsolationTier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTier by remember(activeTier) { mutableStateOf(activeTier) }
    var archives by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedArchive by rememberSaveable { mutableStateOf<String?>(null) }
    var archiveSummary by rememberSaveable { mutableStateOf("Ready to pack, inspect, or extract isolated container archives in Tier 4 volumes/") }

    fun refreshArchives() {
        scope.launch(Dispatchers.IO) {
            val found = LinuxToolkitEngine.listVolumeArchives(context)
            archives = found
            if (selectedArchive == null || selectedArchive !in found) {
                selectedArchive = found.firstOrNull()
            }
        }
    }

    LaunchedEffect(Unit) { refreshArchives() }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_tar"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("tar & SHA256 · Container Archive Packer", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IsolationTier.entries.forEach { tier ->
                    Surface(
                        color = if (tier == selectedTier) tierAccentColor(tier).copy(alpha = 0.22f) else QazTerminalBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (tier == selectedTier) tierAccentColor(tier) else QazBorder),
                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).clickable { selectedTier = tier },
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("L${tier.level}", style = MaterialTheme.typography.labelMedium, color = tierAccentColor(tier)) }
                    }
                }
            }
            Button(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        val res = LinuxToolkitEngine.packTierArchive(context, selectedTier)
                        archiveSummary = res.fold(
                            onSuccess = { (name, sha) ->
                                selectedArchive = name
                                "Packed Tier 4 volumes/$name\nSHA-256: $sha..."
                            },
                            onFailure = { "Pack failed: ${it.message}" },
                        )
                        refreshArchives()
                    }
                },
                modifier = Modifier.height(48.dp).testTag("tar_pack_btn"),
            ) { Text("Pack L${selectedTier.level} Archive to Tier 4") }

            if (archives.isNotEmpty()) {
                Text("Tier 4 Volumes (${archives.size} archive(s))", style = MaterialTheme.typography.labelMedium, color = QazCyan)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    archives.forEach { arch ->
                        val active = arch == selectedArchive
                        Surface(
                            color = if (active) QazCyan.copy(alpha = 0.2f) else QazTerminalBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) QazCyan else QazBorder),
                            modifier = Modifier.sizeIn(minHeight = 48.dp).clickable { selectedArchive = arch },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = arch,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (active) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                val activeArch = selectedArchive
                if (activeArch != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val res = LinuxToolkitEngine.listArchiveEntries(context, activeArch)
                                    archiveSummary = res.fold(
                                        onSuccess = { items ->
                                            if (items.isEmpty()) "Archive $activeArch is empty."
                                            else "=== $activeArch (${items.size} entries) ===\n" +
                                                items.take(20).joinToString("\n") { (n, sz) -> "  $n ($sz B)" }
                                        },
                                        onFailure = { "Inspect failed: ${it.message}" },
                                    )
                                }
                            },
                            modifier = Modifier.height(48.dp).testTag("tar_list_btn"),
                        ) { Text("Inspect (-tzf)") }
                        OutlinedButton(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val res = LinuxToolkitEngine.extractArchiveToTier4(context, activeArch)
                                    archiveSummary = res.fold(
                                        onSuccess = { files ->
                                            "Extracted ${files.size} file(s) safely (zip-slip guarded) to Tier 4:\n" +
                                                files.take(10).joinToString("\n") { "  $it" }
                                        },
                                        onFailure = { "Extract failed: ${it.message}" },
                                    )
                                }
                            },
                            modifier = Modifier.height(48.dp).testTag("tar_extract_btn"),
                        ) { Text("Extract (-xzf)", color = QazAmber) }
                    }
                }
            }

            Surface(color = QazTerminalBg, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                Text(archiveSummary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazCyan, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun ManPagesPanel(onRunInTerminal: (String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("") }
    val pages = remember(filter) {
        LinuxToolkitEngine.manPages().filter {
            filter.isBlank() || it.command.contains(filter, true) || it.description.contains(filter, true)
        }
    }
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_man"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("man · QAZ GEMSTONE Manual Pages", style = MaterialTheme.typography.titleMedium, color = QazCyan)
            OutlinedTextField(value = filter, onValueChange = { filter = it }, label = { Text("Filter command") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            pages.forEach { p ->
                Surface(color = QazTerminalBg, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${p.command}(${p.section})", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazAmber)
                            OutlinedButton(onClick = { onRunInTerminal(p.exampleCommand) }, modifier = Modifier.sizeIn(minHeight = 40.dp)) {
                                Text("Run Example")
                            }
                        }
                        Text(p.synopsis, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazCyan)
                        Text(p.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun QazFetchPanel(
    activeTier: IsolationTier,
    installedPkgCount: Int,
    ptyCount: Int,
    isLinuxDesktopMode: Boolean,
) {
    val context = LocalContext.current
    val report = remember(activeTier, installedPkgCount, ptyCount, isLinuxDesktopMode) {
        LinuxToolkitEngine.buildQazFetchReport(context, activeTier, installedPkgCount, ptyCount, isLinuxDesktopMode)
    }
    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxSize().testTag("linux_panel_qazfetch"),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("qazfetch · System & Container Probe", style = MaterialTheme.typography.titleMedium, color = QazCyan)
            Text(
                text = report,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = QazEmerald,
            )
        }
    }
}
