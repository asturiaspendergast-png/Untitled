package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.contracts.QazCapabilityTruthState
import com.example.qaz.contracts.QazCommandPaletteEntry
import com.example.qaz.contracts.QazCyberdeckThemeMode
import com.example.qaz.contracts.QazCyberdeckWorkspaceId
import com.example.qaz.contracts.QazNeuralCyberdeckDesignSystem
import com.example.qaz.companion.QazAiResourceAndThermalGuard
import com.example.qaz.engines.QazAdaptiveLayoutPlan
import com.example.qaz.engines.QazDapSessionController
import com.example.qaz.engines.QazDefensiveScopeEngine
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import com.example.qaz.engines.QazExecutionSessionManager
import com.example.qaz.engines.QazIdeToolchainAndTestRunner
import com.example.qaz.engines.QazInputAndPostureObserver
import com.example.qaz.engines.QazLspProtocolAdapter
import com.example.qaz.engines.QazMediaDspAndSoakCertifier
import com.example.qaz.engines.QazSyntheticDefensiveLab
import com.example.qaz.engines.QazUnifiedToolBroker
import com.example.qaz.engines.QazVerifiedPackageTransactionEngine
import java.io.File
import com.example.qaz.model.DesktopRoute
import com.example.ui.theme.LocalQazCyberdeckTokens
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazCyberdeckThemeStore
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazViolet

/**
 * Resolves any of the 10 shared `QazCyberdeckWorkspaceId` workspaces to its concrete Android `DesktopRoute`.
 */
fun resolveDesktopRouteForWorkspace(workspaceId: QazCyberdeckWorkspaceId): DesktopRoute = when (workspaceId) {
    QazCyberdeckWorkspaceId.HOME_DECK -> DesktopRoute.DESKTOP
    QazCyberdeckWorkspaceId.TERMINAL_STUDIO -> DesktopRoute.TERMINAL
    QazCyberdeckWorkspaceId.PYTHON_LAB -> DesktopRoute.PYTHON_CONTAINER
    QazCyberdeckWorkspaceId.PERSONA_STUDIO -> DesktopRoute.VERA_BISHOP_CORE
    QazCyberdeckWorkspaceId.AVATAR_LAB -> DesktopRoute.QAZ_PERSONA_STUDIO
    QazCyberdeckWorkspaceId.AI_MODEL_FOUNDRY -> DesktopRoute.QAZ_COMPANION
    QazCyberdeckWorkspaceId.PROJECT_EXPLORER -> DesktopRoute.FILES
    QazCyberdeckWorkspaceId.PLUGIN_MANAGER -> DesktopRoute.PLUGIN_MANAGER
    QazCyberdeckWorkspaceId.DIAGNOSTICS_RESCUE -> DesktopRoute.SYSTEM_VOLUMES
    QazCyberdeckWorkspaceId.SETTINGS -> DesktopRoute.SETTINGS
}

/**
 * Resolves a command palette entry ID to its live `DesktopRoute` destination.
 */
fun resolveDesktopRouteForCommand(entry: QazCommandPaletteEntry): DesktopRoute = when (entry.id) {
    "act_vim" -> DesktopRoute.VIM_EDITOR
    "act_repl" -> DesktopRoute.PYTHON_CONTAINER
    "act_vera" -> DesktopRoute.VERA_BISHOP_CORE
    "act_ai" -> DesktopRoute.QAZ_COMPANION
    "act_avatar" -> DesktopRoute.VERA_BISHOP_CORE
    "act_proj" -> DesktopRoute.FILES
    "act_qaz_link" -> DesktopRoute.QAZ_LINK_HUB
    "act_keyboard_studio" -> DesktopRoute.QAZ_PRO_KEYBOARD
    "act_power_governor" -> DesktopRoute.POWER_MANAGER
    "act_packages_sbom" -> DesktopRoute.PACKAGE_MANAGER
    "act_skullgems_dsp" -> DesktopRoute.MEDIA_PLAYER
    "act_x11_display" -> DesktopRoute.X11_DISPLAY
    else -> {
        val wsId = entry.id.removePrefix("ws_")
        val matchedWs = QazCyberdeckWorkspaceId.entries.firstOrNull { it.id == wsId }
        if (matchedWs != null) resolveDesktopRouteForWorkspace(matchedWs) else DesktopRoute.DESKTOP
    }
}

internal val QAZ_WAVE_EXTENDED_PALETTE_ENTRIES: List<QazCommandPaletteEntry> = listOf(
    QazCommandPaletteEntry(
        id = "act_qaz_link",
        title = "Open QAZ Link QR Pairing & E2E Sync Hub",
        category = "QAZ Link",
        shortcut = "Ctrl+Shift+L",
        targetCommand = "qaz-rv2-phase10",
        keywords = listOf("link", "qr", "pair", "sync", "lan", "peer", "revoke", "aes", "e2e"),
    ),
    QazCommandPaletteEntry(
        id = "act_keyboard_studio",
        title = "Open QAZ Pro Keyboard Studio & Hardware Input Inspector",
        category = "Input & IME",
        shortcut = "Ctrl+K > ime",
        targetCommand = "qaz-pro-keyboard",
        keywords = listOf("keyboard", "ime", "gboard", "input", "shortcut", "hardware", "stylus", "dex"),
    ),
    QazCommandPaletteEntry(
        id = "act_power_governor",
        title = "Open Power Manager, Thermal Governor & Bench",
        category = "Performance",
        shortcut = "Ctrl+K > power",
        targetCommand = "qaz-power-governor",
        keywords = listOf("power", "thermal", "battery", "governor", "benchmark", "frame", "jank"),
    ),
    QazCommandPaletteEntry(
        id = "act_packages_sbom",
        title = "Open Package Manager, SHA-256 Supply Chain & Defensive Lab",
        category = "Security & Packages",
        shortcut = "Ctrl+K > sbom",
        targetCommand = "qaz-supply-chain",
        keywords = listOf("package", "sbom", "cyclonedx", "sha256", "rollback", "defensive", "lab", "security"),
    ),
    QazCommandPaletteEntry(
        id = "act_skullgems_dsp",
        title = "Open SkullGems Audio Mixer, Sound Bank & Real-FFT DSP Lab",
        category = "Media & Audio",
        shortcut = "Ctrl+6",
        targetCommand = "qaz-skullgems-dsp",
        keywords = listOf("audio", "music", "skullgems", "mixer", "sfx", "fft", "dsp", "soak"),
    ),
    QazCommandPaletteEntry(
        id = "act_x11_display",
        title = "Open QAZ Native Desktop Windows & IPC Stub (SIMULATED)",
        category = "Linux GUI",
        shortcut = "Ctrl+K > x11",
        targetCommand = "qaz-x11-stub",
        keywords = listOf("x11", "gui", "desktop", "ipc", "simulated", "window"),
    ),
)

internal fun searchExtendedCommandPalette(query: String): List<QazCommandPaletteEntry> {
    val base = QazNeuralCyberdeckDesignSystem.searchCommandPalette(query)
    val clean = query.trim().lowercase()
    val matchedExtended = if (clean.isEmpty()) {
        QAZ_WAVE_EXTENDED_PALETTE_ENTRIES.take(2)
    } else {
        QAZ_WAVE_EXTENDED_PALETTE_ENTRIES.filter { entry ->
            entry.title.lowercase().contains(clean) ||
                entry.category.lowercase().contains(clean) ||
                entry.targetCommand.lowercase().contains(clean) ||
                entry.keywords.any { it.contains(clean) }
        }
    }
    return (matchedExtended + base).distinctBy { it.id }.take(8)
}

/**
 * Persistent compact 48dp Cyberdeck Quick-Launch Pill anchored in the safe area.
 * Provides instant 1-tap access to the Global Command Palette (`Ctrl+K`) and live
 * Neural Graphite <-> High-Contrast Accessibility Deck switching from any screen.
 */
@Composable
fun QazCyberdeckQuickLaunchPill(
    onOpenPalette: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val themeMode by QazCyberdeckThemeStore.themeMode.collectAsState()
    val isHighContrast = themeMode == QazCyberdeckThemeMode.HIGH_CONTRAST_DECK
    val tokens = LocalQazCyberdeckTokens.current

    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .testTag("qaz_cyberdeck_quick_pill"),
        shape = RoundedCornerShape(999.dp),
        color = Color(tokens.surfaceArgb).copy(alpha = 0.94f),
        border = BorderStroke(
            width = if (isHighContrast) 1.6.dp else 1.dp,
            color = Color(tokens.accentCyanArgb).copy(alpha = if (isHighContrast) 1f else 0.70f),
        ),
        shadowElevation = 6.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpenPalette)
                    .padding(horizontal = 10.dp)
                    .testTag("qaz_global_palette_trigger_btn"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Open Global Command Palette and 10-Workspace Switcher",
                    tint = Color(tokens.accentCyanArgb),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "⌘K Deck",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color(tokens.primaryTextArgb),
                )
            }

            IconButton(
                onClick = { QazCyberdeckThemeStore.toggleThemeMode(context) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("qaz_global_theme_toggle_btn"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Contrast,
                    contentDescription = if (isHighContrast) {
                        "Switch to Neural Graphite Cyberdeck Theme"
                    } else {
                        "Switch to High-Contrast Accessibility Theme"
                    },
                    tint = if (isHighContrast) Color(tokens.statusPassEmeraldArgb) else Color(tokens.accentVioletArgb),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Full-screen modal Global Command Palette (`Ctrl+K`) & 10-Workspace Switcher Overlay.
 * Simplifies navigation across the entire QAZ GEMSTONE workbench with fuzzy command search,
 * 1-tap switching across all 10 Neural Cyberdeck workspaces + QAZ Link Hub, and live theme control.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazGlobalCommandPaletteOverlay(
    currentRoute: DesktopRoute,
    onNavigateRoute: (DesktopRoute) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    adaptivePlan: QazAdaptiveLayoutPlan? = null,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val themeMode by QazCyberdeckThemeStore.themeMode.collectAsState()
    val isHighContrast = themeMode == QazCyberdeckThemeMode.HIGH_CONTRAST_DECK
    val tokens = LocalQazCyberdeckTokens.current

    var query by remember { mutableStateOf("") }
    var truthDrawerExpanded by remember { mutableStateOf(false) }
    var defensiveScanSummary by remember { mutableStateOf<String?>(null) }
    var ideCheckSummary by remember { mutableStateOf<String?>(null) }
    var diagnosticsExportSummary by remember { mutableStateOf<String?>(null) }
    var defensiveLabSummary by remember { mutableStateOf<String?>(null) }
    var lspDapSummary by remember { mutableStateOf<String?>(null) }
    var dspSbomSummary by remember { mutableStateOf<String?>(null) }
    var aiContextDbSummary by remember { mutableStateOf<String?>(null) }
    val execSnapshot = remember { QazExecutionSessionManager.snapshot() }
    val aiResources = remember(context) { QazAiResourceAndThermalGuard.inspectDeviceResources(context) }
    val liveInput = remember(context) { QazInputAndPostureObserver.inspectInputDevices(context) }
    val readinessScorecard = remember { QazDiagnosticsBundleExporter.computeWeightedReadinessScorecard() }

    val matchedCommands = remember(query) {
        searchExtendedCommandPalette(query)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp)
            .testTag("qaz_global_palette_overlay"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(20.dp),
            color = Color(tokens.surfaceArgb),
            border = BorderStroke(
                width = if (isHighContrast) 2.dp else 1.2.dp,
                color = Color(tokens.accentCyanArgb),
            ),
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.brand_stitchreaper_crest),
                            contentDescription = "StitchReaper Official Crest",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(34.dp),
                        )
                        Column {
                            Text(
                                text = "QAZ Command Palette & Deck",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(tokens.primaryTextArgb),
                            )
                            Text(
                                text = "10 Workspaces · QAZ Link · Active: ${currentRoute.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(tokens.secondaryTextArgb),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { QazCyberdeckThemeStore.toggleThemeMode(context) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qaz_palette_theme_toggle_btn"),
                        border = BorderStroke(1.dp, Color(tokens.accentCyanArgb)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Contrast,
                            contentDescription = "Toggle Cyberdeck Theme",
                            tint = Color(tokens.accentCyanArgb),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isHighContrast) "High Contrast" else "Graphite",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(tokens.primaryTextArgb),
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("qaz_palette_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close Command Palette",
                            tint = Color(tokens.primaryTextArgb),
                        )
                    }
                }

                // Fuzzy Search Input
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_palette_search_input"),
                    singleLine = true,
                    label = { Text("Jump to workspace or command (vera, link, vim, python, llama)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search Commands",
                            tint = Color(tokens.accentCyanArgb),
                        )
                    },
                )

                // 10 Core Workspaces + Featured QAZ Link Hub
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Core Workspaces & Companion Tools",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(tokens.accentCyanArgb),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Featured QAZ Link Hub chip
                        FilterChip(
                            selected = currentRoute == DesktopRoute.QAZ_LINK_HUB,
                            onClick = {
                                onDismiss()
                                onNavigateRoute(DesktopRoute.QAZ_LINK_HUB)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text("QAZ Link & Sync") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("qaz_palette_workspace_qaz_link_hub"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QazEmerald.copy(alpha = 0.24f),
                                selectedLabelColor = QazEmerald,
                            ),
                        )

                        QazCyberdeckWorkspaceId.entries.forEach { ws ->
                            val targetRoute = resolveDesktopRouteForWorkspace(ws)
                            val isSelected = currentRoute == targetRoute
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onDismiss()
                                    onNavigateRoute(targetRoute)
                                },
                                label = { Text("${ws.title} (${ws.shortcut})") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qaz_palette_workspace_${ws.id}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QazCyan.copy(alpha = 0.24f),
                                    selectedLabelColor = QazCyan,
                                ),
                            )
                        }
                    }
                }

                // Fuzzy Matched Commands List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_palette_results_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Matching Actions (${matchedCommands.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(tokens.statusPassEmeraldArgb),
                    )
                    matchedCommands.forEach { entry ->
                        val targetRoute = resolveDesktopRouteForCommand(entry)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics(mergeDescendants = true) {}
                                .clickable {
                                    onDismiss()
                                    onNavigateRoute(targetRoute)
                                }
                                .testTag("qaz_palette_cmd_${entry.id}"),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(tokens.surfaceElevatedArgb),
                            border = BorderStroke(1.dp, Color(tokens.accentCyanArgb).copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Terminal,
                                        contentDescription = null,
                                        tint = Color(tokens.accentVioletArgb),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(tokens.primaryTextArgb),
                                        )
                                        Text(
                                            text = "${entry.category} · ${entry.targetCommand} -> ${targetRoute.title}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color(tokens.secondaryTextArgb),
                                        )
                                    }
                                }
                                Text(
                                    text = entry.shortcut,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(tokens.accentCyanArgb),
                                )
                            }
                        }
                    }
                }
                // Live Adaptive Layout Decision & Capability Truth Registry (L0-L4)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_palette_truth_card"),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(tokens.surfaceElevatedArgb),
                    border = BorderStroke(1.dp, Color(tokens.accentVioletArgb).copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (adaptivePlan != null) {
                            Text(
                                text = "Adaptive Controller: ${adaptivePlan.layoutRationale}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(tokens.accentCyanArgb),
                                modifier = Modifier.testTag("qaz_palette_adaptive_rationale"),
                            )
                        }
                        Text(
                            text = "Execution: ${execSnapshot.activeBackend.displayLabel} · Broker Pending: ${QazUnifiedToolBroker.pendingCount()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color(tokens.secondaryTextArgb),
                            modifier = Modifier.testTag("qaz_palette_execution_truth"),
                        )
                        Text(
                            text = "AI Guard: ${aiResources.availableRamMb}MB free · Thermal: ${aiResources.thermalState.label} · Native Llama: ${if (aiResources.nativeLlamaAvailable) "ACTIVE" else "NOT BUNDLED"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color(tokens.secondaryTextArgb),
                            modifier = Modifier.testTag("qaz_palette_ai_resource_truth"),
                        )
                        Text(
                            text = "Weighted Readiness (§21): ${readinessScorecard.weightedPercent}% · Input: ${liveInput.keyboardNavigationHint}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color(tokens.accentVioletArgb),
                            modifier = Modifier.testTag("qaz_palette_readiness_scorecard"),
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val workspaceDir = context.filesDir
                                    val manifest = QazDefensiveScopeEngine.createManifest(
                                        workspaceId = "qaz_app_workspace",
                                        authorizedRoots = listOf(workspaceDir),
                                    )
                                    val report = QazDefensiveScopeEngine.runStaticHardeningScan(manifest, workspaceDir)
                                    defensiveScanSummary = "Scope ${manifest.manifestId.takeLast(6)} verified · Scanned ${report.filesScanned} file(s) · ${report.findings.size} finding(s)"
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qaz_palette_defensive_scan_btn"),
                                border = BorderStroke(1.dp, QazEmerald),
                            ) {
                                Text(
                                    text = "Run Local Scope Scan",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = QazEmerald,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val report = QazIdeToolchainAndTestRunner.discoverAndRunWorkspaceChecks(context.filesDir)
                                    ideCheckSummary = "IDE Checks: ${report.passedCount} PASS · ${report.failedCount} FAIL (${report.totalElapsedMs}ms)"
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qaz_palette_ide_checks_btn"),
                                border = BorderStroke(1.dp, QazCyan),
                            ) {
                                Text(
                                    text = "Run IDE Checks",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = QazCyan,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val exported = QazDiagnosticsBundleExporter.exportToTier4Diagnostics(
                                        context = context,
                                        adaptivePlan = adaptivePlan,
                                    )
                                    diagnosticsExportSummary = exported.fold(
                                        onSuccess = { res ->
                                            "Exported ${res.scorecard.weightedPercent}% scorecard -> tier4/diagnostics/${res.outputFile.name}"
                                        },
                                        onFailure = { err ->
                                            "Diagnostics export failed: ${err.message}"
                                        },
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qaz_palette_export_diagnostics_btn"),
                                border = BorderStroke(1.dp, QazViolet),
                            ) {
                                Text(
                                    text = "Export Diagnostics",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = QazViolet,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val labRoot = QazSyntheticDefensiveLab.resolveLabRoot(context)
                                    val result = QazSyntheticDefensiveLab.runFullDetectRemediateRetestCycle(labRoot)
                                    defensiveLabSummary = result.summary
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qaz_palette_defensive_lab_btn"),
                                border = BorderStroke(1.dp, QazAmber),
                            ) {
                                Text(
                                    text = "Run Defensive Lab",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = QazAmber,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val lsp = QazLspProtocolAdapter()
                                    val init = lsp.initialize("file://${context.filesDir.path}")
                                    lsp.didOpen("file:///probe.py", "python", "def demo(x):\n    y = x + 1\n    print(y)\n")
                                    val syms = lsp.documentSymbols("file:///probe.py")
                                    val dap = QazDapSessionController("dap_probe")
                                    dap.launch("probe.py", "a = 10\nb = a + 5\nprint(b)", stopOnEntry = true)
                                    dap.setBreakpoints(setOf(2))
                                    val paused = dap.continueExecution()
                                    val done = dap.continueExecution()
                                    lspDapSummary = "LSP ${init.serverName} (${syms.size} sym) · DAP paused@${paused.currentLine} -> ${done.state.label} (stdout=${done.consoleOutput.joinToString()})"
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qaz_palette_lsp_dap_btn"),
                                border = BorderStroke(1.dp, QazCyan),
                            ) {
                                Text(
                                    text = "Probe LSP & DAP",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = QazCyan,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val cert = QazMediaDspAndSoakCertifier.runFullCertification()
                                    val repoDir = File(context.filesDir, "verified_pkg_repo")
                                    val pkg = QazVerifiedPackageTransactionEngine.createSignedDescriptor(
                                        packageId = "qaz-stdlib-core",
                                        version = "1.0.0",
                                        licenseSpdx = "MIT",
                                        sourceProvenance = "QAZ Bundled Adapter",
                                        payloadContent = "def qaz_version():\n    return '1.0.0'\n",
                                    )
                                    QazVerifiedPackageTransactionEngine.installOrUpgrade(repoDir, pkg)
                                    val sbom = QazVerifiedPackageTransactionEngine.exportCycloneDxSbom(repoDir)
                                    dspSbomSummary = "${cert.summary} · SBOM=${sbom.name}"
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qaz_palette_dsp_sbom_cert_btn"),
                                border = BorderStroke(1.dp, QazEmerald),
                            ) {
                                Text(
                                    text = "Run DSP & SBOM Cert",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = QazEmerald,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val dbReport = com.example.qaz.engines.QazDatabaseSchemaAndRetentionCertifier.certifySchemaAndRetention()
                                    val a11y = com.example.qaz.engines.QazAccessibilityAndPseudoLocaleEngine.runAccessibilityAndLocaleAudit()
                                    val ctxBundle = com.example.qaz.companion.QazWorkspaceContextRetrievalEngine.retrieveContext(
                                        workspaceRoot = context.filesDir,
                                        query = "qaz workspace",
                                    )
                                    aiContextDbSummary = "DB v${dbReport.schemaVersion} (${dbReport.tableCount}t, sha=${dbReport.schemaSha256Hex.take(8)}) · A11y ${a11y.passedCount}/${a11y.totalCount} · AI Ctx ${ctxBundle.citations.size} cites (${ctxBundle.excludedFiles.size} excl)"
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qaz_palette_ai_context_db_cert_btn"),
                                border = BorderStroke(1.dp, QazViolet),
                            ) {
                                Text(
                                    text = "AI Context & DB Cert",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = QazViolet,
                                )
                            }
                        }
                        if (defensiveScanSummary != null) {
                            Text(
                                text = defensiveScanSummary.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(tokens.statusPassEmeraldArgb),
                                modifier = Modifier.testTag("qaz_palette_defensive_scan_result"),
                            )
                        }
                        if (ideCheckSummary != null) {
                            Text(
                                text = ideCheckSummary.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(tokens.accentCyanArgb),
                                modifier = Modifier.testTag("qaz_palette_ide_checks_result"),
                            )
                        }
                        if (diagnosticsExportSummary != null) {
                            Text(
                                text = diagnosticsExportSummary.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(tokens.accentVioletArgb),
                                modifier = Modifier.testTag("qaz_palette_diagnostics_result"),
                            )
                        }
                        if (defensiveLabSummary != null) {
                            Text(
                                text = defensiveLabSummary.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazAmber,
                                modifier = Modifier.testTag("qaz_palette_defensive_lab_result"),
                            )
                        }
                        if (lspDapSummary != null) {
                            Text(
                                text = lspDapSummary.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(tokens.accentCyanArgb),
                                modifier = Modifier.testTag("qaz_palette_lsp_dap_result"),
                            )
                        }
                        if (dspSbomSummary != null) {
                            Text(
                                text = dspSbomSummary.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(tokens.statusPassEmeraldArgb),
                                modifier = Modifier.testTag("qaz_palette_dsp_sbom_result"),
                            )
                        }
                        if (aiContextDbSummary != null) {
                            Text(
                                text = aiContextDbSummary.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(tokens.accentVioletArgb),
                                modifier = Modifier.testTag("qaz_palette_ai_context_db_result"),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { truthDrawerExpanded = !truthDrawerExpanded }
                                .testTag("qaz_palette_truth_toggle_btn"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = QazCapabilityTruthRegistry.summaryLine(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(tokens.primaryTextArgb),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (truthDrawerExpanded) "Hide L0-L4 ▴" else "Inspect L0-L4 ▾",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(tokens.accentCyanArgb),
                            )
                        }
                        if (truthDrawerExpanded) {
                            QazCapabilityTruthRegistry.entries.forEach { cap ->
                                val badgeColor = when (cap.state) {
                                    QazCapabilityTruthState.VERIFIED -> QazEmerald
                                    QazCapabilityTruthState.PARTIAL -> QazCyan
                                    QazCapabilityTruthState.EXPERIMENTAL -> QazViolet
                                    QazCapabilityTruthState.SIMULATED -> QazAmber
                                    QazCapabilityTruthState.UNAVAILABLE,
                                    QazCapabilityTruthState.PLANNED -> QazCoral
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(tokens.surfaceArgb),
                                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "${cap.domain}: ${cap.title}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(tokens.primaryTextArgb),
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "${cap.proofLevel.code} · ${cap.state.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                            )
                                        }
                                        Text(
                                            text = cap.runtimeTruth,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(tokens.secondaryTextArgb),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
