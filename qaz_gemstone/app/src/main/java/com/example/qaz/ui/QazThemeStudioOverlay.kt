package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.model.FolderTintFamily
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.QazNebulaGlassSpec
import com.example.qaz.model.QazWallpaperCropEngine
import com.example.qaz.model.WallpaperAspectTarget
import com.example.qaz.model.WallpaperContrastPreset
import com.example.qaz.theme.QazAssetAudit
import com.example.qaz.theme.QazBubbleAssetCache
import com.example.qaz.theme.QazThemeManifest
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated

/**
 * Interactive QAZ Nebula Glass Theme Studio & Package Inspector (Phase 03).
 * Allows previewing all 6 material presets, accessibility treatments, built-in/custom theme
 * manifests, portrait/landscape wallpaper crops, WCAG contrast checks, and SAF icon/ZIP import-export
 * BEFORE atomically applying changes.
 */
@Composable
fun QazThemeStudioOverlay(
    availableThemes: List<QazThemeManifest>,
    activeThemeId: String,
    activePreset: GlassMaterialPreset,
    activeContrastMode: GlassContrastMode,
    activeWallpaperFamily: String,
    onApplySelection: (QazThemeManifest, GlassMaterialPreset, GlassContrastMode, String) -> Unit,
    onPickCustomIconSaf: (semanticKey: String) -> Unit,
    onPickThemeArchiveSaf: () -> Unit,
    onExportThemeSaf: (themeId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val initialTheme = remember(availableThemes, activeThemeId) {
        availableThemes.firstOrNull { it.themeId == activeThemeId } ?: availableThemes.first()
    }
    var previewTheme by remember(availableThemes, activeThemeId) { mutableStateOf(initialTheme) }
    var previewPreset by remember(activePreset) { mutableStateOf(activePreset) }
    var previewContrast by remember(activeContrastMode) { mutableStateOf(activeContrastMode) }
    var previewWallpaper by remember(activeWallpaperFamily) { mutableStateOf(activeWallpaperFamily) }
    var backdropPreset by remember { mutableStateOf(WallpaperContrastPreset.DARK_DEFAULT) }
    var customIconTargetKey by remember { mutableStateOf("terminal") }

    val contrastChecks = remember(previewTheme) { QazAssetAudit.evaluateThemeContrast(previewTheme) }

    val sampleApps = remember {
        listOf(
            DesktopAppEntity("prev_term", "Terminal", "Shell", "SYSTEM", "terminal", "TERMINAL", "11.0", 64, true, true, 1),
            DesktopAppEntity("prev_files", "Files", "VFS/SAF", "SYSTEM", "files", "FILES", "11.0", 64, true, true, 2),
            DesktopAppEntity("prev_media", "SkullGems", "DSP", "SYSTEM", "media", "MEDIA_PLAYER", "1.0", 64, true, true, 3),
            DesktopAppEntity("prev_rescue", "Rescue", "Audit", "SYSTEM", "rescue", "LINUX_APP", "11.0", 64, true, true, 4),
        )
    }
    val sampleFolder = remember(previewPreset) {
        DesktopFolderEntity(
            folderId = "prev_fld",
            title = "Workbench",
            tintFamily = when (previewPreset) {
                GlassMaterialPreset.CLEAR_LENS -> FolderTintFamily.CLEAR_LENS.name
                GlassMaterialPreset.PEARL_FROST -> FolderTintFamily.PEARL_FROST.name
                GlassMaterialPreset.CARBON_STARFIELD -> FolderTintFamily.CARBON_STARFIELD.name
                GlassMaterialPreset.FLUID_NEBULA -> FolderTintFamily.FLUID_NEBULA.name
                GlassMaterialPreset.AMBER_SIGNAL -> FolderTintFamily.AMBER_SIGNAL.name
                else -> FolderTintFamily.HOLO_PRISM.name
            },
            pageIndex = 0,
            sortOrder = 0,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("theme_studio_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC8040814))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        Surface(
            color = QazSurface.copy(alpha = 0.98f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, QazCyan.copy(alpha = 0.7f)),
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .heightIn(max = 680.dp)
                .pointerInput(Unit) {
                    detectTapGestures { /* absorb dialog taps without merging semantics */ }
                },
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QAZ Nebula Glass Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = QazCyan,
                        )
                        Text(
                            text = "${QazNebulaGlassSpec.SPEC_NAME} · ${QazBubbleAssetCache.currentSizeKb()}/${QazBubbleAssetCache.maxSizeKb()} KB cache",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("theme_studio_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Theme Studio", tint = QazCoral)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("theme_studio_lazy_column"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. Live Bubble & Folder Preview over Dark / Bright / High Contrast backdrops
                    item {
                        val backdropColor = Color(backdropPreset.backdropHex)
                        Surface(
                            color = backdropColor,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_studio_live_preview"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    WallpaperContrastPreset.entries.forEach { bgPreset ->
                                        val selected = bgPreset == backdropPreset
                                        Surface(
                                            color = if (selected) QazCyan.copy(alpha = 0.25f) else Color(0x88081022),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { backdropPreset = bgPreset }
                                                .testTag("theme_studio_backdrop_${bgPreset.name.lowercase()}"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                                Text(
                                                    text = bgPreset.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) QazCyan else Color.White,
                                                )
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    backdropColor,
                                                    Color(previewTheme.surfaceHex).copy(alpha = backdropPreset.scrimAlpha),
                                                ),
                                            ),
                                        )
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        QazVitaFolderBubble(
                                            folder = sampleFolder,
                                            childApps = sampleApps,
                                            bubbleSize = 68.dp,
                                            showSubtitle = true,
                                            materialPreset = previewPreset,
                                            contrastMode = previewContrast,
                                            themeId = previewTheme.themeId,
                                            onOpenFolder = {},
                                        )
                                        sampleApps.forEach { app ->
                                            QazCoinIcon(
                                                label = app.name,
                                                iconKey = app.iconKey,
                                                coinSize = 60.dp,
                                                materialPreset = previewPreset,
                                                contrastMode = previewContrast,
                                                themeId = previewTheme.themeId,
                                                onClick = {},
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Material Presets (Clear Lens .. Amber Signal)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Glass Material Presets", style = MaterialTheme.typography.labelLarge, color = QazCyan)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GlassMaterialPreset.entries.forEach { preset ->
                                    val selected = preset == previewPreset
                                    Surface(
                                        color = if (selected) Color(preset.primaryHex).copy(alpha = 0.22f) else QazSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (selected) Color(preset.primaryHex) else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { previewPreset = preset }
                                            .testTag("theme_studio_preset_${preset.name.lowercase()}"),
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(preset.primaryHex),
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = preset.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "All 6 Materials Side-by-Side Comparison (${backdropPreset.label})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                color = Color(backdropPreset.backdropHex),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, QazBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("theme_studio_all_materials_strip"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    GlassMaterialPreset.entries.forEach { preset ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier
                                                .clickable { previewPreset = preset }
                                                .testTag("theme_studio_compare_${preset.name.lowercase()}"),
                                        ) {
                                            QazCoinIcon(
                                                label = preset.label.split(" ").first(),
                                                iconKey = "terminal",
                                                coinSize = 48.dp,
                                                materialPreset = preset,
                                                contrastMode = previewContrast,
                                                themeId = previewTheme.themeId,
                                                onClick = { previewPreset = preset },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Accessibility & Contrast Modes (Standard / High Contrast Low-Glow / Reduced Detail / Monochrome)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Accessibility & Contrast Treatment", style = MaterialTheme.typography.labelLarge, color = QazEmerald)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GlassContrastMode.entries.forEach { mode ->
                                    val selected = mode == previewContrast
                                    Surface(
                                        color = if (selected) QazEmerald.copy(alpha = 0.22f) else QazSurfaceElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { previewContrast = mode }
                                            .testTag("theme_studio_contrast_${mode.name.lowercase()}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Built-in & Custom Theme Manifests + Package Inspector
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Theme Packages & Package Inspector", style = MaterialTheme.typography.labelLarge, color = QazMagenta)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                availableThemes.forEach { theme ->
                                    val selected = theme.themeId == previewTheme.themeId
                                    Surface(
                                        color = if (selected) Color(theme.primaryHex).copy(alpha = 0.22f) else QazSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (selected) Color(theme.primaryHex) else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                previewTheme = theme
                                                previewPreset = theme.defaultMaterialPreset
                                                previewContrast = theme.recommendedContrastMode
                                                previewWallpaper = theme.wallpaperFamily
                                            }
                                            .testTag("theme_studio_pack_${theme.themeId}"),
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                            Text(
                                                text = theme.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(theme.primaryHex),
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = if (theme.isBuiltIn) "Built-in · v${theme.version}" else "Custom SAF · v${theme.version}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                color = Color(0xAA070D1F),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, QazBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("theme_studio_inspector_card"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Inspector: ${previewTheme.name} (${previewTheme.themeId})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = QazCyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "License: ${previewTheme.license} · Provenance: ${previewTheme.provenance}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Coverage: ${previewTheme.iconCoverage.size}/20 core icons · Custom assets: ${previewTheme.assets.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = QazEmerald,
                                    )
                                    contrastChecks.forEach { chk ->
                                        Text(
                                            text = "${chk.presetName}: WCAG ${"%.1f".format(chk.contrastRatio)}:1 (${if (chk.meetsWcagAaNormal) "AA Pass" else "Large Only"})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = if (chk.meetsWcagAaNormal) QazEmerald else QazAmber,
                                        )
                                    }
                                    if (previewTheme.assets.isNotEmpty()) {
                                        val first = previewTheme.assets.first()
                                        Text(
                                            text = "SHA-256 (${first.semanticKey}): ${first.sha256.take(24)}… (${first.widthPx}×${first.heightPx})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Wallpaper Aspect-Aware Portrait & Landscape Crop Previews (135, 137, 139)
                    item {
                        val portraitCrop = remember(previewWallpaper, previewContrast) {
                            QazWallpaperCropEngine.cropFor(previewWallpaper, WallpaperAspectTarget.PORTRAIT_PHONE, previewContrast)
                        }
                        val landscapeCrop = remember(previewWallpaper, previewContrast) {
                            QazWallpaperCropEngine.cropFor(previewWallpaper, WallpaperAspectTarget.LANDSCAPE_16_9, previewContrast)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Wallpaper Crop Previews · ${portraitCrop.metadata.title} (${portraitCrop.metadata.resolutionTierLabel})",
                                style = MaterialTheme.typography.labelLarge,
                                color = QazAmber,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, QazBorder),
                                    modifier = Modifier.width(74.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = portraitCrop.metadata.drawableRes),
                                        contentDescription = "Portrait 9:19.5 crop preview",
                                        contentScale = ContentScale.Crop,
                                        alignment = portraitCrop.alignment,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(9f / 16f),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, QazBorder),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Image(
                                        painter = painterResource(id = landscapeCrop.metadata.drawableRes),
                                        contentDescription = "Landscape 16:9 crop preview",
                                        contentScale = ContentScale.Crop,
                                        alignment = landscapeCrop.alignment,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f),
                                    )
                                }
                            }
                        }
                    }

                    // 6. Custom SAF Icon Import & Theme Archive Import/Export (144, 145)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Custom Icon SAF Import & Theme Export", style = MaterialTheme.typography.labelLarge, color = QazCyan)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf("terminal", "files", "media", "ai_lab", "developer", "rescue", "settings").forEach { key ->
                                    val selected = key == customIconTargetKey
                                    Surface(
                                        color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurfaceElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { customIconTargetKey = key },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onPickCustomIconSaf(customIconTargetKey) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("theme_studio_import_icon_btn"),
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Import Icon ($customIconTargetKey)", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = onPickThemeArchiveSaf,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("theme_studio_import_zip_btn"),
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Import Theme .zip", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onExportThemeSaf(previewTheme.themeId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("theme_studio_export_zip_btn"),
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Export Theme .zip", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Atomic Apply Action Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onApplySelection(previewTheme, previewPreset, previewContrast, previewWallpaper)
                        },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("theme_studio_apply_btn"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Apply Theme & Material")
                    }
                }
            }
        }
    }
}
