package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.core.PackageProvenanceInfo
import com.example.qaz.core.QazPluginCapabilityManifest
import com.example.qaz.core.QazPluginEventRecord
import com.example.qaz.core.QazPluginGovernanceEngine
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.data.PluginStateEntity
import com.example.qaz.data.QazPackageCatalog
import com.example.qaz.engines.PackageTransactionPreview
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.model.AppCategory
import com.example.qaz.model.QazIconCatalog
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazViolet

private enum class PackageFilterTab(val label: String) {
    ALL("All"),
    INSTALLED("Installed"),
    UPDATES("Updates"),
    AVAILABLE("Available"),
}

@Composable
fun PackageManagerScreen(
    allApps: List<DesktopAppEntity>,
    onSetPackageInstalled: (DesktopAppEntity, Boolean) -> Unit,
    onTogglePinned: (DesktopAppEntity) -> Unit,
    onLaunchApp: (DesktopAppEntity) -> Unit,
    modifier: Modifier = Modifier,
    folders: List<DesktopFolderEntity> = emptyList(),
    onAssignToFolder: (DesktopAppEntity, String?) -> Unit = { _, _ -> },
    onUpgradePackage: (DesktopAppEntity) -> Unit = {},
    onUpgradeAllPackages: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    lastUpdateCheckMs: Long = 0L,
    rollbackSnapshot: Map<String, Pair<Boolean, String>> = emptyMap(),
    onRollbackPackage: (DesktopAppEntity) -> Unit = {},
) {
    var search by rememberSaveable { mutableStateOf("") }
    var filterTab by rememberSaveable { mutableStateOf(PackageFilterTab.ALL) }
    var folderMenuPkgId by remember { mutableStateOf<String?>(null) }
    var inspectTxPreview by remember { mutableStateOf<PackageTransactionPreview?>(null) }
    var inspectProvenance by remember { mutableStateOf<Pair<DesktopAppEntity, PackageProvenanceInfo>?>(null) }

    inspectProvenance?.let { (pkg, prov) ->
        AlertDialog(
            onDismissRequest = { inspectProvenance = null },
            containerColor = QazSurface,
            modifier = Modifier.testTag("pkg_provenance_dialog"),
            title = { Text("Package Provenance · ${pkg.name}", color = QazEmerald) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Origin: ${prov.sourceOrigin}", style = MaterialTheme.typography.bodySmall, color = QazCyan, fontWeight = FontWeight.Bold)
                    Text("License: ${prov.license}", style = MaterialTheme.typography.labelSmall)
                    Text("Target Tier: ${prov.targetTier}", style = MaterialTheme.typography.labelSmall)
                    Text("SHA-256 Digest: ${prov.manifestSha256}…", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    Text("Dynamic Code Loading: ${if (prov.zeroDynamicCodeLoading) "NONE (Compiled & Signed)" else "Restricted"}", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    Text(prov.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = { inspectProvenance = null }, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text("Close") }
            },
        )
    }

    inspectTxPreview?.let { preview ->
        val snap = rollbackSnapshot[preview.app.appId]
        AlertDialog(
            onDismissRequest = { inspectTxPreview = null },
            containerColor = QazSurface,
            title = { Text("Package Transaction · ${preview.app.name}", color = QazCyan) },
            text = {
                Column(
                    modifier = Modifier.testTag("pkg_tx_dialog"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Action: ${preview.actionLabel}", style = MaterialTheme.typography.bodySmall, color = QazEmerald, fontWeight = FontWeight.Bold)
                    Text("SHA-256 Verify: ${preview.sha256Digest}...", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = if (snap != null) "Rollback Snapshot: installed=${snap.first} · v${snap.second}" else "No active rollback snapshot (apply Install/Update/Remove first).",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (snap != null) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                if (snap != null) {
                    Button(
                        onClick = { onRollbackPackage(preview.app); inspectTxPreview = null },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("pkg_tx_rollback_btn"),
                    ) { Text("Rollback") }
                } else {
                    Button(
                        onClick = { inspectTxPreview = null },
                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                    ) { Text("OK") }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { inspectTxPreview = null }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                    Text("Close")
                }
            },
        )
    }
    val allPackages = remember(allApps) {
        allApps.filter { it.category == AppCategory.PACKAGE.name || it.category == AppCategory.X11_APP.name }
    }
    val updatableCount = remember(allPackages) {
        allPackages.count { QazPackageCatalog.hasUpdate(it) }
    }
    val packages = remember(allPackages, search, filterTab) {
        allPackages
            .filter {
                when (filterTab) {
                    PackageFilterTab.ALL -> true
                    PackageFilterTab.INSTALLED -> it.isInstalled
                    PackageFilterTab.UPDATES -> QazPackageCatalog.hasUpdate(it)
                    PackageFilterTab.AVAILABLE -> !it.isInstalled
                }
            }
            .filter {
                search.isBlank() ||
                    it.name.contains(search, ignoreCase = true) ||
                    it.subtitle.contains(search, ignoreCase = true)
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("qaz-pkg · QAZ Catalog Manager", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                        Text(
                            text = "${allPackages.size} catalog entries · $updatableCount metadata update(s)" +
                                if (lastUpdateCheckMs > 0L) " · synced" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = QazPackageCatalog.RUNTIME_TRUTH_BANNER,
                            style = MaterialTheme.typography.labelSmall,
                            color = QazAmber,
                            modifier = Modifier.testTag("pkg_runtime_truth_banner"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("pkg_check_updates_btn"),
                        ) { Text("Check") }
                        if (updatableCount > 0) {
                            Button(
                                onClick = onUpgradeAllPackages,
                                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("pkg_upgrade_all_btn"),
                            ) { Text("Update All ($updatableCount)") }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PackageFilterTab.entries.forEach { tab ->
                        val label = if (tab == PackageFilterTab.UPDATES) "${tab.label} ($updatableCount)" else tab.label
                        FilterChip(
                            selected = filterTab == tab,
                            onClick = { filterTab = tab },
                            label = { Text(label) },
                            modifier = Modifier.testTag("pkg_filter_${tab.name.lowercase()}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search desktop packages (e.g. sparse-vfs, secdev-kit, xsysmon)...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pkg_search_input"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "verified_supply_chain_and_lab") {
                QazVerifiedSupplyChainAndLabCard()
            }
            items(packages, key = { it.appId }) { pkg ->
                val catalogSpec = QazPackageCatalog.findEntry(pkg.appId)
                val hasUpdate = QazPackageCatalog.hasUpdate(pkg)
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            hasUpdate -> QazAmber.copy(alpha = 0.7f)
                            pkg.isInstalled -> QazEmerald.copy(alpha = 0.55f)
                            else -> QazBorder
                        }
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(id = QazIconCatalog.drawableForKey(pkg.iconKey)),
                                contentDescription = pkg.name,
                                modifier = Modifier.size(48.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(pkg.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "v${pkg.version} · ${pkg.sizeKb}KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pkg.category == AppCategory.X11_APP.name) QazMagenta else QazCyan,
                                    )
                                }
                                Text(pkg.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (hasUpdate && catalogSpec != null) {
                                    Text(
                                        text = "Update v${catalogSpec.latestVersion}: ${catalogSpec.changelog}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazAmber,
                                    )
                                }
                            }

                            if (pkg.isInstalled) {
                                if (folders.isNotEmpty()) {
                                    Box {
                                        IconButton(
                                            onClick = { folderMenuPkgId = pkg.appId },
                                            modifier = Modifier.size(48.dp).testTag("pkg_folder_${pkg.appId}"),
                                        ) {
                                            Icon(
                                                Icons.Default.FolderOpen,
                                                contentDescription = "Assign ${pkg.name} to folder",
                                                tint = if (pkg.folderId != null) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = folderMenuPkgId == pkg.appId,
                                            onDismissRequest = { folderMenuPkgId = null },
                                            containerColor = QazSurfaceElevated,
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Desktop Root") },
                                                onClick = {
                                                    folderMenuPkgId = null
                                                    onAssignToFolder(pkg, null)
                                                },
                                            )
                                            folders.forEach { fld ->
                                                DropdownMenuItem(
                                                    text = { Text("Folder: ${fld.title}") },
                                                    onClick = {
                                                        folderMenuPkgId = null
                                                        onAssignToFolder(pkg, fld.folderId)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onTogglePinned(pkg) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = if (pkg.pinnedToDesktop) "Pinned to desktop" else "Pin to desktop",
                                        tint = if (pkg.pinnedToDesktop) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (pkg.isInstalled) {
                                OutlinedButton(
                                    onClick = { onLaunchApp(pkg) },
                                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                                ) { Text("Open") }
                                if (hasUpdate) {
                                    Button(
                                        onClick = { onUpgradePackage(pkg) },
                                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("pkg_update_${pkg.appId}"),
                                    ) { Text("Update v${catalogSpec?.latestVersion ?: ""}") }
                                }
                                OutlinedButton(
                                    onClick = { onSetPackageInstalled(pkg, false) },
                                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("pkg_remove_${pkg.appId}"),
                                ) { Text("Remove") }
                            } else {
                                Button(
                                    onClick = { onSetPackageInstalled(pkg, true) },
                                    modifier = Modifier.height(48.dp).testTag("pkg_install_${pkg.appId}"),
                                ) { Text("Install") }
                                if (hasUpdate) {
                                    OutlinedButton(
                                        onClick = { onUpgradePackage(pkg) },
                                        modifier = Modifier.height(48.dp).testTag("pkg_update_${pkg.appId}"),
                                    ) { Text("Install v${catalogSpec?.latestVersion ?: ""}") }
                                }
                            }
                            OutlinedButton(
                                onClick = { inspectTxPreview = QazLanguageAndWorkbenchEngine.previewPackageTransaction(pkg, isUpgrade = hasUpdate) },
                                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("pkg_inspect_tx_${pkg.appId}"),
                            ) { Text("Inspect Tx") }
                            OutlinedButton(
                                onClick = { inspectProvenance = pkg to QazPluginGovernanceEngine.inspectPackageProvenance(pkg) },
                                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("pkg_provenance_${pkg.appId}"),
                            ) { Text("Provenance") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PluginManagerScreen(
    plugins: List<PluginStateEntity>,
    onTogglePlugin: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pluginEvents: List<QazPluginEventRecord> = emptyList(),
    hasRollback: Boolean = false,
    onResetDefaults: () -> Unit = {},
    onRollbackPlugins: () -> Unit = {},
    onClearEventLog: () -> Unit = {},
    onExecutePlugin: (String) -> Unit = {},
    lastExecutionResult: com.example.qaz.core.GemstonePluginExecutionResult? = null,
    onLoadPluginByClassName: (String) -> Unit = {},
) {
    var pendingReviewPlugin by remember { mutableStateOf<Pair<PluginStateEntity, QazPluginCapabilityManifest>?>(null) }
    var inspectManifestPlugin by remember { mutableStateOf<QazPluginCapabilityManifest?>(null) }
    var showEventLog by remember { mutableStateOf(false) }
    var runtimeClassInput by remember {
        mutableStateOf(com.example.qaz.core.TelemetryBeaconGemstonePlugin::class.java.name)
    }

    pendingReviewPlugin?.let { (plugin, manifest) ->
        AlertDialog(
            onDismissRequest = { pendingReviewPlugin = null },
            containerColor = QazSurface,
            modifier = Modifier.testTag("plugin_enable_review_dialog"),
            title = { Text("Review Plugin Capabilities · ${plugin.name}", color = QazViolet) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Owner: ${manifest.owner}", style = MaterialTheme.typography.labelMedium, color = QazEmerald, fontWeight = FontWeight.Bold)
                    Text("Manifest SHA-256: ${manifest.manifestSha256}… (${if (manifest.signatureVerified) "Verified" else "Unverified"})", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                    Text("Dynamic Code Loading: PROHIBITED (Declarative Only)", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    Text("Storage Scopes: ${manifest.storageScopes.joinToString()}", style = MaterialTheme.typography.bodySmall)
                    Text("UI Scopes: ${manifest.uiScopes.joinToString()}", style = MaterialTheme.typography.bodySmall)
                    Text("Command Scopes: ${manifest.commandScopes.joinToString()}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onTogglePlugin(plugin.pluginId, true)
                        pendingReviewPlugin = null
                    },
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_confirm_enable_btn"),
                ) { Text("Approve & Enable") }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingReviewPlugin = null }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                    Text("Cancel")
                }
            },
        )
    }

    inspectManifestPlugin?.let { manifest ->
        AlertDialog(
            onDismissRequest = { inspectManifestPlugin = null },
            containerColor = QazSurface,
            modifier = Modifier.testTag("plugin_manifest_dialog"),
            title = { Text("Capability Manifest · ${manifest.name}", color = QazCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ID: ${manifest.pluginId} · v${manifest.version}", style = MaterialTheme.typography.labelMedium, color = QazViolet)
                    Text("Owner: ${manifest.owner}", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    Text("SHA-256: ${manifest.manifestSha256}…", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    Text("Storage: ${manifest.storageScopes.joinToString()}", style = MaterialTheme.typography.bodySmall)
                    Text("UI: ${manifest.uiScopes.joinToString()}", style = MaterialTheme.typography.bodySmall)
                    Text("Commands: ${manifest.commandScopes.joinToString()}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { inspectManifestPlugin = null }, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text("Close") }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier.fillMaxWidth().testTag("plugin_governance_banner"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Modular System Plugins (GemstonePlugin Lifecycle)", style = MaterialTheme.typography.titleMedium, color = QazViolet)
                Text(
                    text = "Safe declarative GemstonePlugin hooks (onLoad, onUnload, onExecute) compiled and signed inside QAZ GEMSTONE. External .dex, .jar, or .so dynamic code loading is strictly prohibited.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onResetDefaults,
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_reset_defaults_btn"),
                    ) { Text("Reset Defaults") }
                    OutlinedButton(
                        onClick = onRollbackPlugins,
                        enabled = hasRollback,
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_rollback_btn"),
                    ) { Text("Rollback") }
                    OutlinedButton(
                        onClick = { showEventLog = !showEventLog },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_event_log_toggle"),
                    ) { Text("Event Log (${pluginEvents.size})") }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("plugin_runtime_loader_card"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = runtimeClassInput,
                        onValueChange = { runtimeClassInput = it },
                        singleLine = true,
                        label = { Text("In-APK GemstonePlugin Class") },
                        modifier = Modifier
                            .sizeIn(minWidth = 220.dp, maxWidth = 360.dp)
                            .testTag("plugin_class_input"),
                    )
                    Button(
                        onClick = { onLoadPluginByClassName(runtimeClassInput) },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_load_class_btn"),
                    ) { Text("Load Class") }
                    OutlinedButton(
                        onClick = {
                            val cls = com.example.qaz.core.TelemetryBeaconGemstonePlugin::class.java.name
                            runtimeClassInput = cls
                            onLoadPluginByClassName(cls)
                        },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_quick_load_telemetry_btn"),
                    ) { Text("+ Telemetry Beacon") }
                    OutlinedButton(
                        onClick = {
                            val cls = com.example.qaz.core.ThermalGuardGemstonePlugin::class.java.name
                            runtimeClassInput = cls
                            onLoadPluginByClassName(cls)
                        },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_quick_load_thermal_btn"),
                    ) { Text("+ Thermal Guard") }
                }
            }
        }

        lastExecutionResult?.let { execRes ->
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (execRes.success) QazEmerald.copy(alpha = 0.55f) else QazAmber.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("plugin_execution_result_banner"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "GemstonePlugin.onExecute(${execRes.command}) · ${execRes.pluginId}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (execRes.success) QazEmerald else QazAmber,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = execRes.output,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (showEventLog) {
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("plugin_event_log_section"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Plugin Audit Event Log", style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                        if (pluginEvents.isNotEmpty()) {
                            OutlinedButton(onClick = onClearEventLog) { Text("Clear") }
                        }
                    }
                    if (pluginEvents.isEmpty()) {
                        Text("No plugin lifecycle events recorded yet.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        pluginEvents.take(6).forEach { ev ->
                            Text(
                                text = "[${if (ev.allowed) "ALLOWED" else "BLOCKED"}] ${ev.pluginName} · ${ev.requestedAction} — ${ev.reason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ev.allowed) QazEmerald else QazAmber,
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("plugin_manager_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(plugins, key = { it.pluginId }) { plugin ->
                val manifest = remember(plugin) { QazPluginGovernanceEngine.manifestFor(plugin) }
                val lifecycleBadge = if (plugin.enabled) {
                    com.example.qaz.core.GemstonePluginLifecycleState.LOADED.badgeLabel
                } else {
                    com.example.qaz.core.GemstonePluginLifecycleState.UNLOADED.badgeLabel
                }
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (plugin.enabled) QazViolet.copy(alpha = 0.6f) else QazBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(plugin.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Surface(
                                        color = QazViolet.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = plugin.capabilityScope,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QazViolet,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Surface(
                                        color = if (plugin.enabled) QazEmerald.copy(alpha = 0.18f) else QazBorder.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.testTag("plugin_lifecycle_badge_${plugin.pluginId}"),
                                    ) {
                                        Text(
                                            text = lifecycleBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (plugin.enabled) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(plugin.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "v${plugin.version} · SHA=${manifest.manifestSha256.take(10)}… · GemstonePlugin (Declarative QAZ-Owned)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazCyan,
                                )
                            }

                            Switch(
                                checked = plugin.enabled,
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable) {
                                        pendingReviewPlugin = plugin to manifest
                                    } else {
                                        onTogglePlugin(plugin.pluginId, false)
                                    }
                                },
                                modifier = Modifier.testTag("plugin_switch_${plugin.pluginId}"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { inspectManifestPlugin = manifest },
                                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_inspect_${plugin.pluginId}"),
                            ) { Text("Inspect Manifest") }
                            OutlinedButton(
                                onClick = { onExecutePlugin(plugin.pluginId) },
                                enabled = plugin.enabled,
                                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("plugin_execute_${plugin.pluginId}"),
                            ) { Text("Execute Hook") }
                        }
                    }
                }
            }
        }
    }
}
