package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.companion.QazOrbChoreographyState
import com.example.qaz.companion.QazOrbMoodStateMachine
import com.example.qaz.engines.QazVirtualDesktopSpacesEngine
import com.example.qaz.engines.QazWindowSnapAndDeckEngine
import com.example.qaz.engines.QazWindowSnapZone
import com.example.qaz.modular.QazAtlasCropInspectorEngine
import com.example.qaz.modular.QazAtlasPaletteHarmonizer
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import com.example.qaz.modular.QazPaletteSourceKind
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * Era III Part 1 (Qphase 21–25): 4K Atlas Dynamic Palette Harmonizer, Crop & Pack Inspector,
 * Companion Orb Mood Choreography State Machine, Virtual Desktop Spaces 1–4, and Window Snap Deck.
 */
@Composable
fun QazEra3AtlasAndDesktopStudioCard(
    modifier: Modifier = Modifier,
) {
    val palette by QazAtlasPaletteHarmonizer.livePalette.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        "Q21 Palette",
        "Q22 Crop Check",
        "Q23 Orb Mood",
        "Q24 Spaces 1–4",
        "Q25 Snap Deck",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("era3_atlas_desktop_studio_card"),
        shape = RoundedCornerShape(16.dp),
        color = QazSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, Color(palette.glassBorderArgb)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoFixHigh,
                    contentDescription = "Era III 4K Atlas and Desktop Studio",
                    tint = Color(palette.primaryAccentArgb),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Era III · 4K Atlas & Desktop Shell Studio (Q21–25)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(palette.primaryAccentArgb),
                    )
                    Text(
                        text = "Palette Tint · Crop Verifier · Orb Choreography · Spaces 1–4 · Snap Deck",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("era3_studio_tab_$idx"),
                    )
                }
            }

            when (selectedTab) {
                0 -> QazAtlasPaletteHarmonizerTab()
                1 -> QazAtlasCropInspectorTab()
                2 -> QazOrbMoodChoreographyTab()
                3 -> QazVirtualDesktopSpacesTab()
                else -> QazWindowSnapDeckTab()
            }
        }
    }
}

@Composable
private fun QazAtlasPaletteHarmonizerTab() {
    val context = LocalContext.current
    val palette by QazAtlasPaletteHarmonizer.livePalette.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_palette_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(palette.primaryAccentArgb)),
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(palette.secondaryAccentArgb)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${palette.sourceDisplayName} · ${palette.primaryHex} / ${palette.secondaryHex}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color(palette.primaryAccentArgb),
                    modifier = Modifier.testTag("era3_palette_hex_label"),
                )
                Text(
                    text = "Contrast ${"%.2f".format(palette.contrastRatioOnDarkSurface)}:1 · ${palette.harmonicNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    QazAtlasPaletteHarmonizer.harmonizeFromActiveAtlas(context, QazPaletteSourceKind.MASCOT_STYLE)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_palette_sync_mascot_btn"),
            ) {
                Icon(Icons.Outlined.Palette, contentDescription = "Harmonize from Mascot Style")
                Text("Sync Mascot", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(
                onClick = {
                    QazAtlasPaletteHarmonizer.harmonizeFromActiveAtlas(context, QazPaletteSourceKind.BUBBLE_SHIP)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_palette_sync_ship_btn"),
            ) {
                Text("Sync Ship")
            }
        }
    }
}

@Composable
private fun QazAtlasCropInspectorTab() {
    val context = LocalContext.current
    val appearance by QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.collectAsState()
    var inspection by remember(appearance.selectedMascotStyleAssetId) {
        mutableStateOf(
            QazAtlasCropInspectorEngine.inspectSpriteById(context, appearance.selectedMascotStyleAssetId)
        )
    }
    var familyCountText by remember { mutableStateOf("") }
    val previewBmp = remember(appearance.selectedMascotStyleAssetId) {
        QazIconAtlasPackCoordinator.decodeCroppedIconById(context, appearance.selectedMascotStyleAssetId, 96)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_crop_inspector_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (previewBmp != null) {
                Image(
                    bitmap = previewBmp.asImageBitmap(),
                    contentDescription = "Cropped 4K Atlas preview for ${appearance.selectedMascotStyleName}",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                val insp = inspection
                Text(
                    text = if (insp != null) {
                        "${insp.entry.displayName} · ${insp.cropWidthPx}x${insp.cropHeightPx}px · ${if (insp.passedAllChecks) "PASS" else "WARN"}"
                    } else {
                        "Atlas sprite preview ready"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (insp?.passedAllChecks == true) QazEmerald else QazAmber,
                    modifier = Modifier.testTag("era3_crop_verdict_label"),
                )
                if (insp != null) {
                    Text(
                        text = "LabelExcluded=${insp.cropExcludesBottomLabel} · ZeroApk=${insp.zeroApkBadgeConfirmed} · EdgeAlpha=${insp.edgeTransparentPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Button(
            onClick = {
                val families = QazAtlasCropInspectorEngine.auditAllFamilies(context)
                val total = families.sumOf { it.entryCount }
                val clean = families.sumOf { it.cropCleanCount }
                familyCountText = "Verified $clean/$total sprites across ${families.size} families · 0 APK badges"
                inspection = QazAtlasCropInspectorEngine.inspectSpriteById(context, appearance.selectedMascotStyleAssetId)
            },
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
                .testTag("era3_crop_audit_btn"),
        ) {
            Icon(Icons.Outlined.GridView, contentDescription = "Audit all 190 Atlas crops")
            Text("Audit All 190 4K Atlas Crops", modifier = Modifier.padding(start = 6.dp))
        }
        if (familyCountText.isNotEmpty()) {
            Text(
                text = familyCountText,
                style = MaterialTheme.typography.labelSmall,
                color = QazCyan,
                modifier = Modifier.testTag("era3_crop_audit_summary"),
            )
        }
    }
}

@Composable
private fun QazOrbMoodChoreographyTab() {
    val context = LocalContext.current
    val orbState by QazOrbMoodStateMachine.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_orb_mood_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QazOrbChoreographyState.entries.forEach { st ->
                FilterChip(
                    selected = orbState.currentState == st,
                    onClick = {
                        QazOrbMoodStateMachine.transitionTo(
                            context = context,
                            target = st,
                            reason = "Studio mood chip",
                        )
                    },
                    label = { Text(st.atlasMoodName, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era3_orb_state_${st.name.lowercase()}"),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.SentimentSatisfied, contentDescription = "Companion Orb State", tint = QazCyan)
                    Text(
                        text = "${orbState.currentState.displayTitle} · Pulse=${orbState.effectivePulseCadenceMs}ms · IdleCPU=${orbState.isConsumingIdleCpu}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (orbState.isConsumingIdleCpu) QazAmber else QazEmerald,
                        modifier = Modifier.testTag("era3_orb_status_label"),
                    )
                }
                Text(
                    text = "Style Lock Preserved: ${orbState.preservedMascotStyleAssetId}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QazVirtualDesktopSpacesTab() {
    val context = LocalContext.current
    val spacesState by QazVirtualDesktopSpacesEngine.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_spaces_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            spacesState.spaces.forEach { space ->
                FilterChip(
                    selected = spacesState.activeSpaceIndex == space.spaceIndex,
                    onClick = { QazVirtualDesktopSpacesEngine.switchSpace(context, space.spaceIndex) },
                    label = { Text("S${space.spaceIndex}: ${space.label}", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era3_space_chip_${space.spaceIndex}"),
                )
            }
        }
        val active = spacesState.activeSpace
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Layers, contentDescription = "Active Virtual Desktop Space", tint = QazMagenta)
                    Text(
                        text = "Space ${active.spaceIndex} · ${active.label} (${active.shortcutHint})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = QazCyan,
                        modifier = Modifier.testTag("era3_active_space_label"),
                    )
                }
                Text(
                    text = "Pinned Apps: ${active.pinnedAppIds.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QazWindowSnapDeckTab() {
    val deck by QazWindowSnapAndDeckEngine.deck.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_snap_deck_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                QazWindowSnapZone.LEFT_HALF,
                QazWindowSnapZone.RIGHT_HALF,
                QazWindowSnapZone.TOP_LEFT_QUAD,
                QazWindowSnapZone.BOTTOM_RIGHT_QUAD,
                QazWindowSnapZone.MAXIMIZED,
            ).forEach { zone ->
                OutlinedButton(
                    onClick = {
                        QazWindowSnapAndDeckEngine.openOrSnapWindow(
                            windowId = "win_${zone.code}",
                            title = "QAZ ${zone.label}",
                            zone = zone,
                        )
                    },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era3_snap_btn_${zone.code}"),
                ) {
                    Text(zone.label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { QazWindowSnapAndDeckEngine.cycleFocusNext() },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_snap_cycle_btn"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.ViewQuilt, contentDescription = "Cycle Z-Order Window Focus")
                Text("Cycle Focus (${deck.size})", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(
                onClick = {
                    val top = deck.filterNot { it.minimized }.maxByOrNull { it.zOrder }
                    if (top != null) QazWindowSnapAndDeckEngine.minimizeWindow(top.windowId)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_snap_min_btn"),
            ) {
                Text("Minimize Top")
            }
        }
        val top = deck.filterNot { it.minimized }.maxByOrNull { it.zOrder }
        Text(
            text = if (top != null) {
                "Focused: ${top.title} [${top.snapZone.label} · z=${top.zOrder}] · Minimized=${deck.count { it.minimized }}"
            } else {
                "Deck idle · ${deck.count { it.minimized }} minimized pill(s)"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (top != null) QazEmerald else QazCoral,
            modifier = Modifier.testTag("era3_snap_summary_label"),
        )
    }
}
