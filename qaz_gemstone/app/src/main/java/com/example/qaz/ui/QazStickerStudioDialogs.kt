package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.messenger.CustomStickerEntry
import com.example.qaz.messenger.CustomVectorShape
import com.example.qaz.messenger.QazStickerPackEngine
import com.example.qaz.messenger.QazStickerPackManifest
import com.example.qaz.messenger.QazStickerWorkspaceState
import com.example.qaz.messenger.StickerAnimationState
import com.example.qaz.messenger.StickerIntensityPreset
import com.example.qaz.messenger.StickerMaterialStyle
import com.example.qaz.messenger.StickerMilestoneUnlock
import com.example.qaz.messenger.StickerSpeedPreset
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet

private val CREATOR_COLOR_SWATCHES = listOf(
    "Cyan" to 0xFF00E5FFL,
    "Magenta" to 0xFFFF2EE6L,
    "Emerald" to 0xFF2CEAA3L,
    "Amber" to 0xFFFFB74DL,
    "Violet" to 0xFF9C7AFFL,
    "Coral" to 0xFFFF5E7EL,
)

/**
 * QAZ Sticker & Enamel Pin Studio Dialog (Roadmap 218-225, 239, 247-250):
 * - Tab 0: Vector Sticker Creator (shapes, palette, material, speed/intensity, 56dp + 22dp previews)
 * - Tab 1: Pack Manifests, Secure JSON Import/Export & Reset to Original 24
 * - Tab 2: Milestones, Sticker Asset Audit & Pack Attribution
 */
@Composable
fun QazStickerStudioDialog(
    stickerState: QazStickerWorkspaceState,
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    onDismiss: () -> Unit,
    onCreateSticker: (
        label: String,
        kaomoji: String,
        category: String,
        shape: CustomVectorShape,
        primaryHex: Long,
        secondaryHex: Long,
        enamelBgHex: Long,
        materialStyle: StickerMaterialStyle,
        speedPreset: StickerSpeedPreset,
        intensityPreset: StickerIntensityPreset,
    ) -> Unit,
    onImportPackJson: (String) -> Pair<Boolean, String>,
    onDeleteCustomPack: (String) -> Unit,
    onResetToBaseline24: () -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current

    // Creator tab state
    var labelInput by remember { mutableStateOf("Prism Crest") }
    var kaomojiInput by remember { mutableStateOf("(✧‿✧)") }
    var categorySelected by remember { mutableStateOf("MOOD") }
    var shapeSelected by remember { mutableStateOf(CustomVectorShape.DIAMOND) }
    var primaryHex by remember { mutableStateOf(0xFF00E5FFL) }
    var secondaryHex by remember { mutableStateOf(0xFFFF2EE6L) }
    var styleSelected by remember { mutableStateOf(StickerMaterialStyle.ENAMEL_PIN) }
    var speedSelected by remember { mutableStateOf(StickerSpeedPreset.NORMAL) }
    var intensitySelected by remember { mutableStateOf(StickerIntensityPreset.STANDARD) }
    var previewToken by remember { mutableIntStateOf(0) }

    // Packs tab state
    var importJsonInput by remember { mutableStateOf("") }
    var importStatusMsg by remember { mutableStateOf<String?>(null) }
    var importStatusOk by remember { mutableStateOf(true) }

    val auditReport = remember(stickerState.customPacks) {
        QazStickerPackEngine.auditStickers(
            builtInList = QazEmoticonCatalog.auditDescriptors(),
            customPacks = stickerState.customPacks,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "QAZ Sticker & Enamel Pin Studio",
                style = MaterialTheme.typography.titleMedium,
                color = QazCyan,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .testTag("sticker_studio_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Creator", "Packs", "Audit & Info").forEachIndexed { idx, title ->
                        val selected = activeTab == idx
                        Surface(
                            color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .clickable { activeTab = idx }
                                .testTag("sticker_studio_tab_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                when (activeTab) {
                    0 -> {
                        val draftPreview = QazEmoticonCatalog.fromCustomEntry(
                            entry = CustomStickerEntry(
                                id = "draft_preview",
                                label = labelInput.ifBlank { "Custom Pin" },
                                kaomoji = kaomojiInput.ifBlank { "(✧‿✧)" },
                                primaryColorHex = primaryHex,
                                secondaryColorHex = secondaryHex,
                                shape = shapeSelected,
                                materialStyle = styleSelected,
                                speedPreset = speedSelected,
                                intensityPreset = intensitySelected,
                            ),
                            packId = QazStickerPackEngine.USER_PACK_ID,
                            packVersion = "1.0",
                        )

                        // Live 56dp + 22dp legibility preview (Roadmap 225)
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                QazAnimatedSticker(
                                    emoticon = draftPreview,
                                    size = 56.dp,
                                    materialStyle = styleSelected,
                                    motionPolicy = motionPolicy,
                                    animationState = StickerAnimationState.TAP,
                                    triggerToken = previewToken,
                                    speedPreset = speedSelected,
                                    intensityPreset = intensitySelected,
                                    modifier = Modifier.testTag("sticker_creator_preview_large"),
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    QazEmoticonSticker(
                                        emoticon = draftPreview,
                                        size = 22.dp,
                                        materialStyle = styleSelected,
                                    )
                                    Text("22dp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(draftPreview.label, style = MaterialTheme.typography.labelMedium, color = Color(primaryHex), fontWeight = FontWeight.Bold)
                                    Text(draftPreview.kaomoji, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Tap sticker to preview motion", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = labelInput,
                            onValueChange = { labelInput = it },
                            label = { Text("Sticker Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sticker_creator_label_input"),
                        )
                        OutlinedTextField(
                            value = kaomojiInput,
                            onValueChange = { kaomojiInput = it },
                            label = { Text("Kaomoji Text Equivalent") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sticker_creator_kaomoji_input"),
                        )

                        Text("Category", style = MaterialTheme.typography.labelSmall, color = QazViolet)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            listOf("MOOD" to "Mood", "DEV" to "Dev", "MEDIA" to "Media", "SYSTEM" to "System").forEach { (catKey, catLabel) ->
                                val active = categorySelected == catKey
                                Surface(
                                    color = if (active) QazViolet.copy(alpha = 0.22f) else QazSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (active) QazViolet else QazBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { categorySelected = catKey }
                                        .testTag("sticker_creator_cat_${catKey.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                        Text(catLabel, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        Text("Vector Shape", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CustomVectorShape.entries.forEach { sh ->
                                val active = sh == shapeSelected
                                Surface(
                                    color = if (active) QazCyan.copy(alpha = 0.2f) else QazSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (active) QazCyan else QazBorder),
                                    modifier = Modifier
                                        .clickable { shapeSelected = sh; previewToken++ }
                                        .testTag("sticker_shape_${sh.name.lowercase()}"),
                                ) {
                                    Text(sh.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                }
                            }
                        }

                        Text("Material Finish", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            StickerMaterialStyle.entries.forEach { st ->
                                val active = st == styleSelected
                                Surface(
                                    color = if (active) QazEmerald.copy(alpha = 0.2f) else QazSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (active) QazEmerald else QazBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { styleSelected = st; previewToken++ },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                        Text(st.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        Text("Primary & Rim Accent Palette", style = MaterialTheme.typography.labelSmall, color = QazMagenta)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CREATOR_COLOR_SWATCHES.forEach { (name, hex) ->
                                val active = primaryHex == hex
                                Surface(
                                    color = Color(hex).copy(alpha = if (active) 0.35f else 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.5.dp, Color(hex)),
                                    modifier = Modifier.clickable {
                                        secondaryHex = primaryHex
                                        primaryHex = hex
                                        previewToken++
                                    },
                                ) {
                                    Text(name, style = MaterialTheme.typography.labelSmall, color = Color(hex), modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val all = StickerSpeedPreset.entries
                                    speedSelected = all[(all.indexOf(speedSelected) + 1) % all.size]
                                    previewToken++
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Spd: ${speedSelected.label}", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    val all = StickerIntensityPreset.entries
                                    intensitySelected = all[(all.indexOf(intensitySelected) + 1) % all.size]
                                    previewToken++
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Int: ${intensitySelected.label}", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Button(
                            onClick = {
                                onCreateSticker(
                                    labelInput,
                                    kaomojiInput,
                                    categorySelected,
                                    shapeSelected,
                                    primaryHex,
                                    secondaryHex,
                                    0xFF0C1532L,
                                    styleSelected,
                                    speedSelected,
                                    intensitySelected,
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .testTag("sticker_creator_save_btn"),
                        ) {
                            Text("Save Original Sticker to My Pack")
                        }
                    }

                    1 -> {
                        // Bundled + Custom Packs + JSON Import/Export + Safe Reset (218, 220-222, 239, 250)
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${QazStickerPackEngine.builtInCoreManifest.label} (v${QazStickerPackEngine.CORE_PACK_VERSION})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = QazEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "24 built-in original stickers · License: ${QazStickerPackEngine.builtInCoreManifest.license}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        stickerState.customPacks.forEach { pack ->
                            Surface(
                                color = QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${pack.label} (v${pack.version}) · ${pack.entries.size} stickers", style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                                    Text("ID: ${pack.packId} · License: ${pack.license}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(QazStickerPackEngine.exportPackJson(pack)))
                                                importStatusOk = true
                                                importStatusMsg = "Copied ${pack.packId} JSON to clipboard."
                                            },
                                            modifier = Modifier.testTag("sticker_export_pack_${pack.packId}"),
                                        ) {
                                            Text("Export JSON", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = { onDeleteCustomPack(pack.packId) },
                                            modifier = Modifier.testTag("sticker_delete_pack_${pack.packId}"),
                                        ) {
                                            Text("Remove", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = importJsonInput,
                            onValueChange = { importJsonInput = it },
                            label = { Text("Import Custom Pack JSON (validated, zero executables)") },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("sticker_import_json_input"),
                        )
                        Button(
                            onClick = {
                                val (ok, msg) = onImportPackJson(importJsonInput)
                                importStatusOk = ok
                                importStatusMsg = msg
                                if (ok) importJsonInput = ""
                            },
                            enabled = importJsonInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("sticker_import_pack_btn"),
                        ) {
                            Text("Validate & Import Sticker Pack")
                        }
                        importStatusMsg?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (importStatusOk) QazEmerald else QazCoral,
                                modifier = Modifier.testTag("sticker_import_status"),
                            )
                        }

                        OutlinedButton(
                            onClick = onResetToBaseline24,
                            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("sticker_reset_24_btn"),
                        ) {
                            Text("Reset to Original 24 QAZ Stickers", color = QazAmber)
                        }
                    }

                    else -> {
                        // Milestones, Asset Audit & Attribution (Roadmap 247, 248, 249)
                        Text("Optional Cosmetic Milestones", style = MaterialTheme.typography.labelMedium, color = QazAmber, fontWeight = FontWeight.Bold)
                        StickerMilestoneUnlock.entries.forEach { ms ->
                            val unlocked = ms.id in stickerState.unlockedMilestones
                            Surface(
                                color = if (unlocked) QazEmerald.copy(alpha = 0.14f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (unlocked) QazEmerald else QazBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    QazEmoticonCatalog.byId(ms.stickerId)?.let { emo ->
                                        QazEmoticonSticker(emoticon = emo, size = 26.dp, materialStyle = StickerMaterialStyle.ENAMEL_PIN)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${ms.title} · ${if (unlocked) "UNLOCKED" else "Optional"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (unlocked) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(ms.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        Text("Sticker Asset Audit (Alpha · Contrast · Size)", style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().testTag("sticker_audit_summary"),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Audit Result: ${auditReport.passedCount} / ${auditReport.totalCount} stickers PASSED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (auditReport.passedCount == auditReport.totalCount) QazEmerald else QazAmber,
                                )
                                Text(
                                    text = "Checks: RGBA alpha hygiene, WCAG >= 3.0:1 glyph contrast, 32..512px bounds, <= 512 KB pack budget.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Text("Pack Attribution & Originality", style = MaterialTheme.typography.labelMedium, color = QazViolet, fontWeight = FontWeight.Bold)
                        Text(
                            text = QazStickerPackEngine.builtInCoreManifest.attributionNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        stickerState.customPacks.forEach { pack ->
                            Text(
                                text = "• ${pack.label} v${pack.version} by ${pack.author} (${pack.license})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("sticker_studio_close_btn")) {
                Text("Done")
            }
        },
    )
}
