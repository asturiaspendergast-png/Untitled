package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.QazDesktopLayoutPreset
import com.example.qaz.model.QazDesktopRailConfig
import com.example.qaz.model.QazIconPackId
import com.example.qaz.model.QazIconPackRegistry
import com.example.qaz.model.QazWorkspaceBarEntry
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTaskbarBg
import com.example.ui.theme.QazTerminalBg

/**
 * Semantic Icon Badge rendering any QAZ application icon across all 4 official QAZ icon packs
 * with identical semantic role IDs, launch targets, and accessibility labels (Roadmap 133-138).
 *
 * Uses live cropped 4K Atlas sprites (`QazIconAtlasPackCoordinator.decodeRolePackBitmap`) with
 * stripped red guide rims, zero bottom text labels, and zero APK badges (`Q14.006` / `Q17.007`).
 */
@Composable
fun QazSemanticPackIconBadge(
    semanticIconId: String,
    iconPack: QazIconPackId,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 52.dp,
    reducedGloss: Boolean = false,
    highContrast: Boolean = false,
    showLabel: Boolean = true,
    testTag: String = "qaz_pack_icon_$semanticIconId",
) {
    val context = LocalContext.current
    val appearanceState by QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.collectAsState()
    val manifest = remember(iconPack) { QazIconPackRegistry.manifestFor(iconPack) }
    val binding = manifest.roleBindings[semanticIconId]
        ?: manifest.roleBindings["app_library"]!!
    val effectiveHighContrast = highContrast || iconPack.isHighContrastDefault
    val primaryColor = Color(binding.semanticColorHex)
    val rimColor = if (effectiveHighContrast) Color.White else Color(iconPack.rimGlowHex)
    val a11yDescription = "${binding.accessibleLabel} ($label)"

    val croppedAtlasBitmap = remember(iconPack, semanticIconId, appearanceState.selectedMascotStyleAssetId) {
        QazIconAtlasPackCoordinator.decodeRolePackBitmap(
            context = context,
            iconPack = iconPack,
            semanticRoleId = semanticIconId,
            outputSizePx = 112,
        )
    }

    Column(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .semantics { contentDescription = a11yDescription }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(badgeSize),
        ) {
            when (iconPack) {
                QazIconPackId.NEON_OUTLINE_GLYPH -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color(0xFF070B14).copy(alpha = if (effectiveHighContrast) 0.96f else 0.80f),
                            radius = size.minDimension / 2f,
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = (size.minDimension / 2f) - 2.dp.toPx(),
                            style = Stroke(width = if (effectiveHighContrast) 2.6.dp.toPx() else 1.8.dp.toPx()),
                        )
                    }
                    if (croppedAtlasBitmap != null) {
                        Image(
                            bitmap = croppedAtlasBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = binding.drawableRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .clip(CircleShape),
                        )
                    }
                }

                QazIconPackId.NEBULA_GLASS_MEDALLION -> {
                    Surface(
                        color = Color(0xFF0B1324),
                        shape = CircleShape,
                        border = BorderStroke(
                            width = if (effectiveHighContrast) 2.2.dp else 1.6.dp,
                            brush = Brush.linearGradient(listOf(primaryColor, rimColor)),
                        ),
                        shadowElevation = if (reducedGloss) 0.dp else 4.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            if (croppedAtlasBitmap != null) {
                                Image(
                                    bitmap = croppedAtlasBitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(2.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = binding.drawableRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(3.dp)
                                        .clip(CircleShape),
                                )
                            }
                        }
                    }
                }

                QazIconPackId.RESCUE_UTILITY -> {
                    Surface(
                        color = Color(0xFF0A101B),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (effectiveHighContrast) 2.2.dp else 1.5.dp, primaryColor),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            if (croppedAtlasBitmap != null) {
                                Image(
                                    bitmap = croppedAtlasBitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = binding.drawableRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                )
                            }
                            Surface(
                                color = primaryColor.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(2.dp),
                            ) {
                                Text(
                                    text = binding.monochromeGlyphCode,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (effectiveHighContrast) Color.White else primaryColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }

                QazIconPackId.QAZ_SIGNATURE -> {
                    Surface(
                        color = Color(0xFF120B24),
                        shape = CircleShape,
                        border = BorderStroke(
                            2.dp,
                            Brush.sweepGradient(listOf(QazMagenta, QazCyan, QazEmerald, QazMagenta)),
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (croppedAtlasBitmap != null) {
                            Image(
                                bitmap = croppedAtlasBitmap.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Image(
                                painter = painterResource(id = binding.drawableRes),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }
            }
        }
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (effectiveHighContrast) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Desktop Composition Preset & Independent Icon Pack Selector Bar (Roadmap 132, 136).
 */
@Composable
fun QazDesktopPresetAndPackBar(
    activePreset: QazDesktopLayoutPreset,
    activeIconPack: QazIconPackId,
    onSelectPreset: (QazDesktopLayoutPreset) -> Unit,
    onSelectIconPack: (QazIconPackId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = QazSurface.copy(alpha = 0.84f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_desktop_preset_pack_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Preset:",
                style = MaterialTheme.typography.labelSmall,
                color = QazCyan,
                fontWeight = FontWeight.Bold,
            )
            QazDesktopLayoutPreset.entries.forEach { preset ->
                val selected = preset == activePreset
                Surface(
                    color = if (selected) QazCyan.copy(alpha = 0.22f) else QazTerminalBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectPreset(preset) }
                        .testTag("qaz_preset_chip_${preset.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            Spacer(Modifier.width(6.dp))
            Text(
                text = "Icon Pack:",
                style = MaterialTheme.typography.labelSmall,
                color = QazMagenta,
                fontWeight = FontWeight.Bold,
            )
            QazIconPackId.entries.forEach { pack ->
                val selected = pack == activeIconPack
                Surface(
                    color = if (selected) QazMagenta.copy(alpha = 0.22f) else QazTerminalBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectIconPack(pack) }
                        .testTag("qaz_pack_chip_${pack.packId}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                        Text(
                            text = pack.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Configurable Left Quick-Launch Rail for QAZ Desktop Mode (Roadmap 125).
 */
@Composable
fun QazDesktopLauncherRail(
    railConfig: QazDesktopRailConfig,
    iconPack: QazIconPackId,
    compactMode: Boolean,
    highContrast: Boolean,
    reducedGloss: Boolean,
    onUpdateRailConfig: (QazDesktopRailConfig) -> Unit,
    onLaunchRoute: (DesktopRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!railConfig.railVisible) return
    var customizeOpen by rememberSaveable { mutableStateOf(false) }
    val railWidth = when {
        railConfig.railCollapsed -> 56.dp
        customizeOpen -> 160.dp
        compactMode -> 104.dp
        else -> 108.dp
    }

    Surface(
        color = QazTaskbarBg.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.75f)),
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .testTag("qaz_desktop_launcher_rail"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onUpdateRailConfig(railConfig.copy(railCollapsed = !railConfig.railCollapsed)) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("qaz_rail_collapse_toggle"),
                ) {
                    Icon(
                        imageVector = if (railConfig.railCollapsed) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = if (railConfig.railCollapsed) "Expand Quick-Launch Rail" else "Collapse Quick-Launch Rail",
                        tint = QazCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (!railConfig.railCollapsed) {
                    IconButton(
                        onClick = { customizeOpen = !customizeOpen },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("qaz_rail_customize_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Customize Rail Categories",
                            tint = if (customizeOpen) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (customizeOpen && !railConfig.railCollapsed) {
                railConfig.items.forEachIndexed { idx, item ->
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (item.visible) QazCyan.copy(alpha = 0.5f) else QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qaz_rail_custom_row_${item.categoryId}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(item.shortLabel, style = MaterialTheme.typography.labelSmall, color = QazCyan, maxLines = 1)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = { onUpdateRailConfig(railConfig.toggleCategoryVisible(item.categoryId)) },
                                    modifier = Modifier.size(48.dp).testTag("qaz_rail_vis_${item.categoryId}"),
                                ) {
                                    Icon(
                                        imageVector = if (item.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle ${item.shortLabel}",
                                        tint = if (item.visible) QazEmerald else QazCoral,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                if (idx > 0) {
                                    IconButton(
                                        onClick = { onUpdateRailConfig(railConfig.moveCategory(item.categoryId, -1)) },
                                        modifier = Modifier.size(48.dp).testTag("qaz_rail_up_${item.categoryId}"),
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move ${item.shortLabel} Up", tint = QazCyan, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < railConfig.items.lastIndex) {
                                    IconButton(
                                        onClick = { onUpdateRailConfig(railConfig.moveCategory(item.categoryId, 1)) },
                                        modifier = Modifier.size(48.dp).testTag("qaz_rail_down_${item.categoryId}"),
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move ${item.shortLabel} Down", tint = QazCyan, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                railConfig.visibleItems().forEach { item ->
                    QazSemanticPackIconBadge(
                        semanticIconId = item.semanticIconId,
                        iconPack = iconPack,
                        label = item.shortLabel,
                        badgeSize = if (railConfig.railCollapsed) 34.dp else if (compactMode) 40.dp else 46.dp,
                        reducedGloss = reducedGloss,
                        highContrast = highContrast,
                        showLabel = !railConfig.railCollapsed,
                        testTag = "qaz_rail_item_${item.categoryId}",
                        onClick = { onLaunchRoute(item.targetRoute) },
                    )
                }
            }
        }
    }
}

/**
 * Optional Collapsible Right Status, Rescue Tools & Theme Preview Panel (Roadmap 124, 126, 132).
 * Uses only truthful Android telemetry from DeviceSnapshot — never fabricates OS metrics.
 */
@Composable
fun QazDesktopStatusPanel(
    preset: QazDesktopLayoutPreset,
    iconPack: QazIconPackId,
    deviceSnapshot: DeviceSnapshot,
    activeTier: IsolationTier,
    activePtyCount: Int,
    onRunRescue: () -> Unit,
    onOpenHud: () -> Unit,
    onOpenPowerManager: () -> Unit,
    onOpenPackageManager: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mem = deviceSnapshot.memory
    val totalRamBytes = mem.deviceTotalBytes ?: 0L
    val availRamBytes = mem.deviceAvailableBytes ?: 0L
    val usedRamMb = ((totalRamBytes - availRamBytes).coerceAtLeast(0L)) / (1024L * 1024L)
    val totalRamMb = (totalRamBytes.coerceAtLeast(1L)) / (1024L * 1024L)
    val ramFraction = if (totalRamBytes > 0L) (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f
    val storageFreeBytes = deviceSnapshot.storage.internalAppVolumeAvailableBytes ?: 0L
    val storageTotalBytes = deviceSnapshot.storage.internalAppVolumeTotalBytes ?: 0L
    val storageFreeMb = storageFreeBytes / (1024L * 1024L)
    val storageTotalMb = (storageTotalBytes.coerceAtLeast(1L)) / (1024L * 1024L)
    val storageUsedFrac = if (storageTotalBytes > 0L) (1f - (storageFreeMb.toFloat() / storageTotalMb.toFloat())).coerceIn(0f, 1f) else 0f

    Surface(
        color = QazSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_desktop_status_panel"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (preset.themePreviewCardVisible) "QAZ THEME & MEDALLION PREVIEW" else "QAZ SYSTEM STATUS & RESCUE TOOLS",
                style = MaterialTheme.typography.labelMedium,
                color = QazCyan,
                fontWeight = FontWeight.Bold,
            )

            if (preset.themePreviewCardVisible) {
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_theme_preview_card"),
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Active Pack: ${iconPack.title}", style = MaterialTheme.typography.labelSmall, color = QazMagenta, fontWeight = FontWeight.Bold)
                        Text("✓ QAZ Orb Folders  ✓ Glass Medallions  ✓ Damped Mascot  ✓ High-Contrast Ready", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                        OutlinedButton(
                            onClick = onOpenThemeStudio,
                            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("qaz_status_open_theme_studio_btn"),
                        ) {
                            Text("Open Nebula Glass Studio", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        }
                    }
                }
            }

            // Truthful Android Device Telemetry (Roadmap 124, 126)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("RAM (Android ActivityManager)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$usedRamMb / $totalRamMb MB", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazCyan)
                }
                LinearProgressIndicator(
                    progress = { ramFraction },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = QazCyan,
                    trackColor = QazTerminalBg,
                    gapSize = 0.dp,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("App Storage Free", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$storageFreeMb MB free", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = QazEmerald)
                }
                LinearProgressIndicator(
                    progress = { storageUsedFrac },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = QazEmerald,
                    trackColor = QazTerminalBg,
                    gapSize = 0.dp,
                )

                val primaryAbi = deviceSnapshot.device.supportedAbis.firstOrNull() ?: "unknown"
                Text(
                    text = "CPU Cores: ${deviceSnapshot.device.cpuCores ?: "?"} ($primaryAbi) · Thermal: ${deviceSnapshot.power.thermalState.label} · PTYs: $activePtyCount · Tier: ${activeTier.shortTitle}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // QAZ Rescue Tools Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onRunRescue,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("qaz_rescue_tool_verify_btn"),
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rescue Mode", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                }
                OutlinedButton(
                    onClick = onOpenHud,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("qaz_rescue_tool_hud_btn"),
                ) {
                    Text("System Monitor", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
                OutlinedButton(
                    onClick = onOpenPowerManager,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("qaz_rescue_tool_power_btn"),
                ) {
                    Text("Power & Thermal", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                }
                OutlinedButton(
                    onClick = onOpenPackageManager,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("qaz_rescue_tool_pkg_btn"),
                ) {
                    Text("Update Center", style = MaterialTheme.typography.labelSmall, color = QazMagenta)
                }
            }
        }
    }
}

/**
 * Coherent Single Bottom QAZ Workspace Bar for QAZ Desktop Mode (Roadmap 127, 128).
 * Left zone: QAZ launcher trigger + workspace/preset indicator.
 * Center zone: Pinned shortcuts + active in-app QAZ screens/floating windows with truthful active indicators.
 * Right zone: Truthful connectivity, audio mute toggle, battery state, and live clock.
 */
@Composable
fun QazWorkspaceBar(
    activeTier: IsolationTier,
    activePreset: QazDesktopLayoutPreset,
    iconPack: QazIconPackId,
    entries: List<QazWorkspaceBarEntry>,
    deviceSnapshot: DeviceSnapshot,
    audioEnabled: Boolean,
    highContrast: Boolean,
    reducedGloss: Boolean,
    onLauncherClick: () -> Unit,
    onSelectEntry: (QazWorkspaceBarEntry) -> Unit,
    onToggleAudio: () -> Unit,
    onCascadeWindows: () -> Unit,
    onTileWindows: () -> Unit,
    openWindowCount: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = QazTaskbarBg.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.8f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_workspace_bar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            QazNeonHairlineBar()
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 1. Left Zone: QAZ Launcher Trigger & Workspace Indicator
                Surface(
                    color = QazCyan.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazCyan),
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onLauncherClick)
                        .testTag("qaz_workspace_bar_launcher_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "QAZ",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazCyan,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "L${activeTier.level} · ${activePreset.title.substringAfter("· ").trim()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                // 2. Center Zone: Pinned Shortcuts & Active QAZ Screens/Windows (Truthful In-App State)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .testTag("qaz_workspace_bar_center_entries"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    entries.forEach { entry ->
                        val active = entry.isActiveDestination || entry.openWindowIds.isNotEmpty()
                        Surface(
                            color = if (active) QazCyan.copy(alpha = 0.18f) else QazSurface.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) QazCyan else QazBorder,
                            ),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectEntry(entry) }
                                .testTag("qaz_workspace_bar_item_${entry.route.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                QazSemanticPackIconBadge(
                                    semanticIconId = entry.semanticIconId,
                                    iconPack = iconPack,
                                    label = entry.label,
                                    badgeSize = 26.dp,
                                    reducedGloss = reducedGloss,
                                    highContrast = highContrast,
                                    showLabel = false,
                                    testTag = "qaz_workspace_bar_icon_${entry.route.name.lowercase()}",
                                    onClick = { onSelectEntry(entry) },
                                )
                                Column {
                                    Text(
                                        text = entry.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) QazCyan else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                    )
                                    if (active) {
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(2.dp)
                                                .clip(RoundedCornerShape(1.dp))
                                                .background(if (entry.openWindowIds.isNotEmpty()) QazEmerald else QazCyan),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (openWindowCount >= 2) {
                    OutlinedButton(
                        onClick = onCascadeWindows,
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("linux_taskbar_cascade"),
                    ) {
                        Text("Cascade", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    }
                    OutlinedButton(
                        onClick = onTileWindows,
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("linux_taskbar_tile"),
                    ) {
                        Text("Tile", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    }
                }

                // 3. Right Zone: Truthful Connectivity, Audio, Battery & Clock Tray (Roadmap 124, 127)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("qaz_workspace_bar_tray"),
                ) {
                    Text(
                        text = "${deviceSnapshot.connectivity.transportLabel} · ${deviceSnapshot.power.batteryPercent ?: "--"}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(
                        onClick = onToggleAudio,
                        modifier = Modifier.size(48.dp).testTag("qaz_workspace_bar_audio_toggle"),
                    ) {
                        Icon(
                            imageVector = if (audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (audioEnabled) "Mute Audio" else "Unmute Audio",
                            tint = if (audioEnabled) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    QazLiveClockPill()
                }
            }
        }
    }
}
