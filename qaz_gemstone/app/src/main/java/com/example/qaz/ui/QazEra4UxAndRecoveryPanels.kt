package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazAccessibilityAuditEngine
import com.example.qaz.engines.QazAdaptiveLayoutPostureEngine
import com.example.qaz.engines.QazBootloaderTierRepairEngine
import com.example.qaz.engines.QazDevicePosture
import com.example.qaz.engines.QazFuzzyCommandPaletteEngine
import com.example.qaz.engines.QazInteractiveDocsWikiEngine
import com.example.qaz.engines.QazPluginHealthStatus
import com.example.qaz.engines.QazPluginQuotaAndQuarantineEngine
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import java.util.Locale

/**
 * Era IV Part 2 (Qphase 39–44) Adaptive UX, Accessibility, Plugin Quarantine, Offline Wiki & Bootloader Repair Card.
 */
@Composable
fun QazEra4UxAndRecoveryCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Q39 Ctrl+K",
        "Q40 A11y",
        "Q41 Adaptive",
        "Q42 Plugins",
        "Q43 Wiki",
        "Q44 Repair",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("era4_ux_recovery_card"),
        shape = RoundedCornerShape(22.dp),
        color = QazSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.HealthAndSafety,
                    contentDescription = "Era IV Adaptive UX and Recovery",
                    tint = QazMagenta,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Era IV · Adaptive UX, Wiki & Recovery",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Qphase 39–44: Fuzzy Ctrl+K, WCAG A11y Auditor, Foldable/Tablet Layouts, Plugin Guard, Offline Wiki & Tier Repair",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("era4_p2_tab_$idx"),
                    )
                }
            }

            when (selectedTab) {
                0 -> Era4FuzzyCommandPalettePane()
                1 -> Era4AccessibilityAuditorPane(context)
                2 -> Era4AdaptiveLayoutPosturePane()
                3 -> Era4PluginQuarantinePane(context)
                4 -> Era4InteractiveDocsWikiPane(context)
                else -> Era4BootloaderTierRepairPane(context)
            }
        }
    }
}

@Composable
private fun Era4FuzzyCommandPalettePane() {
    var query by remember { mutableStateOf("fim") }
    var showShortcuts by remember { mutableStateOf(false) }
    val results = remember(query) { QazFuzzyCommandPaletteEngine.search(query, limit = 5) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Keyboard, contentDescription = "Global fuzzy command palette", tint = QazCyan, modifier = Modifier.size(18.dp))
            Text("Global Fuzzy Command Palette (Ctrl+K)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Fuzzy search apps, CLI, Python modules, Qphases") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era4_fuzzy_input"),
        )
        OutlinedButton(
            onClick = { showShortcuts = !showShortcuts },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("era4_shortcuts_toggle_btn"),
        ) {
            Text(if (showShortcuts) "Show Fuzzy Matches" else "Show Shortcut Sheet")
        }

        if (showShortcuts) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("era4_shortcut_sheet_list"),
            ) {
                QazFuzzyCommandPaletteEngine.shortcutSheet.take(5).forEach { s ->
                    Text(
                        text = "${s.chord} · ${s.action} (${s.scope})",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazAmber,
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("era4_fuzzy_results_list"),
            ) {
                results.forEach { r ->
                    Text(
                        text = "[${r.domain.label}] ${r.title} -> ${r.launchHint}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazEmerald,
                    )
                }
            }
        }
    }
}

@Composable
private fun Era4AccessibilityAuditorPane(context: android.content.Context) {
    var scale by remember { mutableStateOf(1.0f) }
    var report by remember(scale) { mutableStateOf(QazAccessibilityAuditEngine.runAudit(fontScale = scale)) }
    var exportedPath by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.AccessibilityNew, contentDescription = "Accessibility auditor", tint = QazEmerald, modifier = Modifier.size(18.dp))
            Text("WCAG 2.1 Contrast, 48dp & Font-Scale Auditor", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1.0f, 1.5f, 2.0f).forEach { s ->
                FilterChip(
                    selected = scale == s,
                    onClick = { scale = s },
                    label = { Text("${String.format(Locale.US, "%.1fx", s)}") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("era4_a11y_scale_${(s * 10).toInt()}"),
                )
            }
            OutlinedButton(
                onClick = {
                    val f = QazAccessibilityAuditEngine.exportAuditReport(context, report)
                    exportedPath = "L3/reports/${f.name}"
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_a11y_export_btn"),
            ) { Text("Export") }
        }
        Text(
            text = "Passed=${report.passedCount}/${report.items.size} · MinTouch=${report.minTouchTargetDp}dp · Font=${String.format(Locale.US, "%.2fx", report.fontScaleEvaluated)}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = if (report.allPassed) QazEmerald else QazCoral,
            modifier = Modifier.testTag("era4_a11y_summary_text"),
        )
        exportedPath?.let { path ->
            Text("Saved $path", style = MaterialTheme.typography.bodySmall, color = QazCyan)
        }
    }
}

@Composable
private fun Era4AdaptiveLayoutPosturePane() {
    val activeSpec by QazAdaptiveLayoutPostureEngine.activeSpec.collectAsState()

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val measuredWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Devices, contentDescription = "Adaptive layout posture", tint = QazCyan, modifier = Modifier.size(18.dp))
                Text("Adaptive Tablet, Foldable & Desktop Layouts (Container=${measuredWidthDp}dp)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { QazAdaptiveLayoutPostureEngine.applyLayout(412, 915, QazDevicePosture.FLAT) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("era4_layout_phone_btn"),
                ) { Text("Phone") }
                OutlinedButton(
                    onClick = { QazAdaptiveLayoutPostureEngine.applyLayout(720, 840, QazDevicePosture.HALF_OPENED_BOOK, hingeWidthDp = 28) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("era4_layout_foldable_btn"),
                ) { Text("Foldable") }
                Button(
                    onClick = { QazAdaptiveLayoutPostureEngine.applyLayout(1280, 800, QazDevicePosture.EXTERNAL_DESKTOP) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("era4_layout_desktop_btn"),
                ) { Text("Expanded") }
            }
            Text(
                text = "Class=${activeSpec.sizeClass.label} · Chrome=${activeSpec.navigationChrome.label} · " +
                    "Pattern=${activeSpec.canonicalPattern.label} · Hinge=${activeSpec.hingeSafeGutterDp}dp · Cols=${activeSpec.gridColumns}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = QazCyan,
                modifier = Modifier.testTag("era4_layout_state_text"),
            )
        }
    }
}

@Composable
private fun Era4PluginQuarantinePane(context: android.content.Context) {
    var plugins by remember { mutableStateOf(QazPluginQuotaAndQuarantineEngine.listPlugins(context)) }
    val targetId = plugins.firstOrNull()?.pluginId ?: "qaz.theme.nebula_shader"

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Extension, contentDescription = "Plugin quarantine guard", tint = QazAmber, modifier = Modifier.size(18.dp))
            Text("Declarative Plugin Quota Monitor & Quarantine", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    QazPluginQuotaAndQuarantineEngine.recordExecutionTelemetry(
                        context = context,
                        pluginId = targetId,
                        stepsUsed = 9999,
                        memoryKb = 8192,
                        execMs = 120L,
                        crashed = true,
                        version = "1.1.0-rc",
                    )
                    plugins = QazPluginQuotaAndQuarantineEngine.listPlugins(context)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("era4_plugin_trip_btn"),
            ) { Text("Simulate Quota Breach") }
            Button(
                onClick = {
                    QazPluginQuotaAndQuarantineEngine.rollbackAndRelease(context, targetId)
                    plugins = QazPluginQuotaAndQuarantineEngine.listPlugins(context)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("era4_plugin_rollback_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = Color(0xFF04131A)),
            ) { Text("1-Tap Rollback") }
        }
        val first = plugins.firstOrNull()
        if (first != null) {
            Text(
                text = "${first.pluginId} · Status=${first.status.label} (v${first.activeVersion}) · ${first.reason}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (first.status == QazPluginHealthStatus.QUARANTINED) QazCoral else QazEmerald,
                modifier = Modifier.testTag("era4_plugin_status_text"),
            )
        }
    }
}

@Composable
private fun Era4InteractiveDocsWikiPane(context: android.content.Context) {
    var search by remember { mutableStateOf("") }
    var completed by remember { mutableStateOf(QazInteractiveDocsWikiEngine.completedDrillIds(context)) }
    val articles = remember(search) { QazInteractiveDocsWikiEngine.search(search) }
    val activeArticle = articles.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = "Offline wiki", tint = QazCyan, modifier = Modifier.size(18.dp))
            Text("Interactive Offline Docs Wiki (${completed.size}/${QazInteractiveDocsWikiEngine.articles.size} Drills)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search QAZ handbook") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("era4_wiki_search_input"),
        )
        activeArticle?.let { art ->
            Text(
                text = "${art.title}: ${art.summary}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Button(
                onClick = { completed = QazInteractiveDocsWikiEngine.markDrillCompleted(context, art.id) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("era4_wiki_complete_drill_btn"),
            ) {
                Text("Complete Drill: ${art.drillCommand}")
            }
            Text(
                text = "Completed Drills: ${completed.size}/${QazInteractiveDocsWikiEngine.articles.size}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = QazEmerald,
                modifier = Modifier.testTag("era4_wiki_progress_text"),
            )
        }
    }
}

@Composable
private fun Era4BootloaderTierRepairPane(context: android.content.Context) {
    var statusText by remember { mutableStateOf("Run tier-by-tier audit, non-destructive repair, or redacted log export.") }
    var diagnostics by remember { mutableStateOf(QazBootloaderTierRepairEngine.auditAllTiers(context)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Bootloader Recovery Tier-by-Tier Repair Suite", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val outcome = QazBootloaderTierRepairEngine.repairTier(context, IsolationTier.TIER_3_DEV_WORKFLOW)
                    diagnostics = QazBootloaderTierRepairEngine.auditAllTiers(context)
                    statusText = outcome.summary
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("era4_repair_l3_btn"),
            ) { Text("Repair L3") }
            OutlinedButton(
                onClick = {
                    val bundle = QazBootloaderTierRepairEngine.exportRedactedRecoveryLog(context)
                    diagnostics = bundle.tierDiagnostics
                    statusText = "Exported redacted log -> L3/reports/${bundle.exportedLogFile?.name}"
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("era4_repair_export_btn"),
            ) { Text("Export Redacted Log") }
        }
        Text(
            text = "Healthy Tiers: ${diagnostics.count { it.healthy }}/${diagnostics.size} · $statusText",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = QazEmerald,
            modifier = Modifier.testTag("era4_repair_status_text"),
        )
    }
}
