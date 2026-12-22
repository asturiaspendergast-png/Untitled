package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.qaz.engines.QazMasterRoadmapCatalog
import com.example.qaz.engines.QazStoreActivationStore
import com.example.qaz.engines.QazStoreAppEntry
import com.example.qaz.engines.QazStoreCatalogEngine
import com.example.qaz.engines.QazStorageProvenanceAndPilotsEngine
import com.example.qaz.engines.QazVersionRegistry
import com.example.qaz.keyboard.QazKeyEncodingProtocol
import com.example.qaz.keyboard.QazProKeyAction
import com.example.qaz.keyboard.QazProKeybridgeResolver
import com.example.qaz.keyboard.QazProKeyboardSettingsStore
import com.example.qaz.keyboard.QazProModifierMode
import com.example.qaz.keyboard.QazProModifierState
import com.example.qaz.model.DesktopRoute
import com.example.qaz.terminal.QazMouseTrackingMode
import com.example.qaz.terminal.QazVtTerminalEmulator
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

private enum class QazStoreTab(val label: String) {
    CATALOG("Sandbox Store"),
    ROADMAP("Roadmap"),
    HEALTH("Health & Ver."),
}

/**
 * Standalone QAZ Store App (`DesktopRoute.QAZ_STORE`) with unified mobile + desktop parity,
 * per-app sandbox Download / Activate / Deactivate / Launch controls, and the updated
 * Master Roadmap Phase Plan viewer synced from `asturiaspendergast-png/QAZ-GEMSTONE`.
 */
@Composable
fun QazStoreAppScreen(
    onBackToDesktop: () -> Unit,
    onLaunchRoute: (DesktopRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToDesktop)

    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(QazStoreTab.CATALOG) }
    var selectedSectionId by rememberSaveable { mutableStateOf("all") }
    var activatedIds by remember { mutableStateOf(QazStoreActivationStore.loadActivatedIds(context)) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var healthAuditReport by remember { mutableStateOf<String?>(null) }
    var masterplanGateReport by remember { mutableStateOf<String?>(null) }

    val filteredApps = remember(selectedSectionId) {
        if (selectedSectionId == "all") QazStoreCatalogEngine.APPS
        else QazStoreCatalogEngine.APPS.filter { it.sectionId == selectedSectionId }
    }

    fun resolveRoute(entry: QazStoreAppEntry): DesktopRoute =
        DesktopRoute.entries.firstOrNull { it.name == entry.routeName } ?: DesktopRoute.DESKTOP

    fun appThumbnailDrawable(appId: String): Int = when (appId) {
        "rpg" -> R.drawable.img_rootless_sword_coin
        "academy" -> R.drawable.img_qaz_academy_banner_1797457534305
        "math" -> R.drawable.img_qaz_math_banner_1797457536207
        "vera-ai" -> R.drawable.img_vera_bishop_sanctuary_1797457534971
        "qaz-pro-keyboard" -> R.drawable.img_stitchreaper_terminal_welcome
        else -> R.drawable.img_qaz_store_coin
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QazTerminalBg.copy(alpha = 0.97f))
            .padding(12.dp)
            .testTag("qaz_store_screen_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Store Header with Holographic Coin Crest
        Surface(
            color = QazSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, QazCyan.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBackToDesktop,
                    modifier = Modifier.size(48.dp).testTag("store_back_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Desktop", tint = QazCyan)
                }
                Image(
                    painter = painterResource(id = R.drawable.img_qaz_store_coin),
                    contentDescription = "QAZ Store Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "QAZ Store & Sandbox Hub",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazCyan,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "v${com.example.qaz.engines.QazVersionRegistry.storeVersion()} · ${activatedIds.size}/${QazStoreCatalogEngine.APPS.size} Sandbox Apps Active · Mobile + Desktop Parity",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazMagenta,
                    )
                }
            }
        }

        // Custom QAZ Store Hero Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .testTag("store_hero_banner"),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_qaz_store_banner_1797457535264),
                    contentDescription = "QAZ Store Crystal Bazaar Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xDD070A18), Color(0x66070A18), Color(0x22070A18))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "SANDBOXED APP BAZAAR",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Download, Activate & Play inside QAZ",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Every app runs in its own isolated tier protecting host root.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD0D9F0),
                    )
                }
            }
        }

        // Primary Tabs: Sandbox Store vs Master Roadmap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QazStoreTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .clickable { activeTab = tab }
                        .testTag("store_tab_${tab.name.lowercase()}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = when (tab) {
                                QazStoreTab.CATALOG -> Icons.Default.Storefront
                                QazStoreTab.ROADMAP -> Icons.Default.Flag
                                QazStoreTab.HEALTH -> Icons.Default.Security
                            },
                            contentDescription = null,
                            tint = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        statusMessage?.let { msg ->
            Surface(
                color = QazEmerald.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().testTag("store_status_banner"),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = QazEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activeTab) {
                QazStoreTab.CATALOG -> {
                    // Section Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val chips = listOf("all" to "All (${QazStoreCatalogEngine.APPS.size})") +
                            QazStoreCatalogEngine.SECTIONS.map { it.id to it.title }
                        chips.forEach { (id, label) ->
                            val sel = selectedSectionId == id
                            Surface(
                                color = if (sel) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (sel) QazMagenta else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable { selectedSectionId = id }
                                    .testTag("store_filter_$id"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (sel) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    // Individual Sandboxed App Cards
                    filteredApps.forEach { app ->
                        val isActive = app.id in activatedIds
                        Surface(
                            color = QazSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isActive) QazEmerald.copy(alpha = 0.55f) else QazBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("store_app_card_${app.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Image(
                                        painter = painterResource(id = appThumbnailDrawable(app.id)),
                                        contentDescription = "${app.name} artwork",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = app.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Surface(
                                                color = QazViolet.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = app.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = QazCyan,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = app.tagline,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Default.Security, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = "${app.sandboxTierLabel} · ${app.installSizeLabel} · CLI `${app.terminalCommand}`",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = if (isActive) QazEmerald else QazAmber,
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (!isActive) {
                                        Button(
                                            onClick = {
                                                val updated = activatedIds + app.id
                                                activatedIds = updated
                                                QazStoreActivationStore.saveActivatedIds(context, updated)
                                                statusMessage = "Downloaded & activated ${app.name} inside ${app.sandboxTierLabel}."
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazTerminalBg),
                                            modifier = Modifier
                                                .weight(1f)
                                                .sizeIn(minHeight = 48.dp)
                                                .testTag("store_activate_${app.id}"),
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text("Download & Activate", fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onLaunchRoute(resolveRoute(app)) },
                                            colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = QazTerminalBg),
                                            modifier = Modifier
                                                .weight(1f)
                                                .sizeIn(minHeight = 48.dp)
                                                .testTag("store_launch_${app.id}"),
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Play / Open", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val updated = activatedIds - app.id
                                                activatedIds = updated
                                                QazStoreActivationStore.saveActivatedIds(context, updated)
                                                statusMessage = "Deactivated ${app.name} from active sandbox deck."
                                            },
                                            modifier = Modifier
                                                .sizeIn(minHeight = 48.dp)
                                                .testTag("store_deactivate_${app.id}"),
                                        ) {
                                            Icon(Icons.Default.PowerSettingsNew, contentDescription = "Deactivate ${app.name}", tint = QazCoral, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Deactivate", color = QazCoral)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                QazStoreTab.ROADMAP -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("store_roadmap_panel"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = QazMasterRoadmapCatalog.PLAN_TITLE,
                                style = MaterialTheme.typography.titleSmall,
                                color = QazAmber,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = QazMasterRoadmapCatalog.PLAN_SOURCE,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    QazMasterRoadmapCatalog.PHASES.forEachIndexed { idx, phase ->
                        val isComplete = phase.status == "COMPLETE"
                        val accent = if (isComplete) QazEmerald else QazCyan
                        Surface(
                            color = QazSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("roadmap_phase_$idx"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${phase.code} · ${phase.track}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (isComplete) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Complete", tint = QazEmerald, modifier = Modifier.size(15.dp))
                                        }
                                        Text(
                                            text = "${phase.status} ${phase.progressPercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Text(
                                    text = phase.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                LinearProgressIndicator(
                                    progress = { (phase.progressPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = accent,
                                    trackColor = QazTerminalBg,
                                )
                                phase.highlights.forEach { bullet ->
                                    Text(
                                        text = "• $bullet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                QazStoreTab.HEALTH -> {
                    val hasCollision = QazVersionRegistry.hasStoreGemstoneCollision()
                    val kbPrefs = QazProKeyboardSettingsStore.state.value

                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("store_health_security_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Startup Health & Hardening Posture (P8)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = QazEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "• Offline-First No-INTERNET IME Guard: Zero network permission, zero keystroke logging, key sound defaults OFF (currently ${if (kbPrefs.keySoundEnabled) "ON" else "OFF"}).\n" +
                                    "• Rootless Tier 1–4 Sandbox Isolation: Apps execute inside scoped sandbox containers; dynamic .so/.dex/.jar loading is blocked.\n" +
                                    "• Terminal Fail-Closed Protocol Guards: OSC payload cap 512 chars, title Bidi/C0/C1 sanitizer (120-char cap), OSC 8 allowlists https/http/qaz only, OSC 52 reads ignored.\n" +
                                    "• Localhost Parity: Store mobile & desktop catalogs remain synchronized (${QazStoreCatalogEngine.APPS.size} apps).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, (if (hasCollision) QazCoral else QazCyan).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("store_version_matrix_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Unified Product Version Matrix",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = QazCyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (hasCollision) "COLLISION" else "ERR-08 PASS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasCollision) QazCoral else QazEmerald,
                                )
                            }
                            Text(
                                text = QazVersionRegistry.formatVersionMatrix(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazCyan,
                            )
                        }
                    }

                    // Phase P9: Storage Conversion Provenance Gate & Android Read Boundary Audit
                    val p9Gate = remember { QazStorageProvenanceAndPilotsEngine.runProvenanceGate() }
                    val androidP9 = remember(context) { QazStorageProvenanceAndPilotsEngine.auditAndroidPlatformP9(context) }
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, (if (p9Gate.failClosedEnforced) QazEmerald else QazCoral).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("store_p9_provenance_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "P9 Storage Provenance & Android Host",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = QazEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (p9Gate.failClosedEnforced) "FAIL-CLOSED OK" else "CHECK",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (p9Gate.failClosedEnforced) QazEmerald else QazCoral,
                                )
                            }
                            Text(
                                text = "Inventory: ${p9Gate.entries.size} sources · ACCEPT=${p9Gate.acceptedCount} · ADAPT=${p9Gate.adaptedCount} · REF=${p9Gate.referenceOnlyCount} · REJECT=${p9Gate.rejectedCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazCyan,
                            )
                            Text(
                                text = "Host CAPS: ${androidP9.capsLine}\nBoundary: ${QazStorageProvenanceAndPilotsEngine.MAX_HOST_READ_BYTES} B cap · 16 KB page aligned=${androidP9.pageSize16KbAligned} · allowBackup=${!androidP9.allowBackupDisabled}\nGap: ${androidP9.honestEnvironmentGap}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Phases P11–P12: Unified Evidence Gate & Release Readiness
                    val p12Readiness = remember(context) { QazStorageProvenanceAndPilotsEngine.evaluateP12ReleaseReadiness(context) }
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth().testTag("store_p11_p12_gate_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "P11–P12 Evidence Gate & Release Cut",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = QazViolet,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (p12Readiness.readyToCutRelease) "READY" else "GATED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (p12Readiness.readyToCutRelease) QazEmerald else QazAmber,
                                )
                            }
                            Text(
                                text = "Store ${p12Readiness.storeReleaseVersion} · QAZ Pro ${p12Readiness.keyboardReleaseCandidate} · Academy ${p12Readiness.academyVersion} · Vera ${p12Readiness.veraVersion}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazCyan,
                            )
                            Text(
                                text = "Rollback: ${p12Readiness.rollbackNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    val ledger = QazStorageProvenanceAndPilotsEngine.runMasterplanEvidenceGate(context)
                                    val readiness = QazStorageProvenanceAndPilotsEngine.evaluateP12ReleaseReadiness(context)
                                    masterplanGateReport = QazStorageProvenanceAndPilotsEngine.formatEvidenceLedgerCliReport(ledger) +
                                        "\n\n" +
                                        QazStorageProvenanceAndPilotsEngine.formatP12ReleaseCliReport(readiness)
                                    statusMessage = "Masterplan P11–P12 Evidence Gate exit=${ledger.exitCode} (${ledger.rows.count { it.passed }}/${ledger.rows.size} PASS)."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = QazViolet, contentColor = QazTerminalBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("store_run_masterplan_gate_btn"),
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Run P11–P12 Evidence Gate", fontWeight = FontWeight.Bold)
                            }
                            masterplanGateReport?.let { gateText ->
                                Surface(
                                    color = QazTerminalBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = gateText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = QazCyan,
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .testTag("store_masterplan_gate_result"),
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            healthAuditReport = runStoreHealthAndProtocolAudit(context)
                            statusMessage = "Completed live Store Integrity, Version & Protocol Audit."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazTerminalBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("store_run_health_audit_btn"),
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Run Integrity & Version Audit", fontWeight = FontWeight.Bold)
                    }

                    healthAuditReport?.let { report ->
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = report,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazEmerald,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .testTag("store_health_audit_result"),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

private fun runStoreHealthAndProtocolAudit(context: android.content.Context): String {
    val noCollision = !QazVersionRegistry.hasStoreGemstoneCollision()
    val catalogParity = QazStoreCatalogEngine.appsForLayout("mobile") == QazStoreCatalogEngine.appsForLayout("desktop")

    val emu = QazVtTerminalEmulator(80, 24)
    emu.feed("\u001B]133;A\u0007\u001B]7;file://localhost/sandbox/qaz\u0007")
    emu.feed("\u001B]8;id=doc;https://qaz.local/docs\u0007Docs\u001B]8;;\u0007")
    emu.feed("\u001B]8;;javascript:alert(1)\u0007Bad\u001B]8;;\u0007")
    emu.feed("\u001B[?2004h\u001B[?1004h\u001B[?1003h\u001B[?1006h\u001B[>1u")
    val pastePayload = emu.formatPastePayload("echo ok")
    val vtOk = emu.currentWorkingDir == "/sandbox/qaz" &&
        emu.oscPromptMarks.size == 1 &&
        emu.oscHyperlinks.size == 1 &&
        emu.rejectedHyperlinkCount == 1 &&
        emu.bracketedPasteEnabled &&
        emu.focusReportingEnabled &&
        emu.mouseTrackingMode == QazMouseTrackingMode.ANY_EVENT &&
        emu.sgrMouseFormatEnabled &&
        emu.activeKeyEncodingProtocol() == QazKeyEncodingProtocol.KITTY_DISAMBIGUATE &&
        pastePayload == "\u001B[200~echo ok\u001B[201~"

    val (kittyAction, _) = QazProKeybridgeResolver.resolveKey(
        logicalKey = "c",
        modifiers = QazProModifierState(ctrl = QazProModifierMode.ONE_SHOT),
        protocol = QazKeyEncodingProtocol.KITTY_DISAMBIGUATE,
    )
    val keybridgeOk = (kittyAction as? QazProKeyAction.HardwareKey)?.terminalBytes?.decodeToString() == "\u001B[99;5u"

    val activatedCount = QazStoreActivationStore.loadActivatedIds(context).size
    val p9Gate = QazStorageProvenanceAndPilotsEngine.runProvenanceGate()
    val p12 = QazStorageProvenanceAndPilotsEngine.evaluateP12ReleaseReadiness(context)
    val allPassed = noCollision && catalogParity && vtOk && keybridgeOk
    return buildString {
        appendLine("AUDIT STATUS      : ${if (allPassed) "PASS" else "FAIL"}")
        appendLine("ERR-08 Version    : ${if (noCollision) "PASS" else "FAIL"} (store=${QazVersionRegistry.storeVersion()}, kb=${QazVersionRegistry.keyboardVersion()})")
        appendLine("Catalog Parity    : ${if (catalogParity) "PASS" else "FAIL"} (${QazStoreCatalogEngine.APPS.size} apps, $activatedCount active)")
        appendLine("P3 VT Protocols   : ${if (vtOk) "PASS" else "FAIL"} (OSC 133/7/8, ?2004/?1004/?1003/?1006, Kitty CSI u)")
        appendLine("Keybridge Probe   : ${if (keybridgeOk) "PASS" else "FAIL"} (Ctrl+C kitty -> ESC[99;5u)")
        appendLine("P9 Provenance     : ${if (p9Gate.failClosedEnforced) "PASS" else "FAIL"} (${p9Gate.entries.size} entries, fail-closed=${p9Gate.failClosedEnforced})")
        appendLine("P12 Release Gate  : ${if (p12.readyToCutRelease) "READY" else "GATED"} (Store ${p12.storeReleaseVersion}, KB ${p12.keyboardReleaseCandidate})")
    }
}
