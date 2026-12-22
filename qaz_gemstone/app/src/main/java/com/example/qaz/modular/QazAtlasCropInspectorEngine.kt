package com.example.qaz.modular

import android.content.Context
import android.graphics.Color as AndroidColor
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class QazAtlasSpriteInspectionResult(
    val entry: QazAtlasIconEntry,
    val cropWidthPx: Int,
    val cropHeightPx: Int,
    val cropExcludesBottomLabel: Boolean,
    val zeroApkBadgeConfirmed: Boolean,
    val decodedSuccessfully: Boolean,
    val decodedSizePx: Int,
    val edgeTransparentPercent: Int,
    val residualRedRimPixels: Int,
    val passedAllChecks: Boolean,
    val diagnostics: List<String>,
)

data class QazAtlasFamilyInspectionSummary(
    val family: QazAtlasAssetFamily,
    val entryCount: Int,
    val cropCleanCount: Int,
    val zeroApkBadgeCount: Int,
)

/**
 * Qphase 22: 4K Icon Atlas Custom Pack Inspector & Crop Verification Overlay.
 *
 * Inspects pixel-grid crop coordinates, label-exclusion bounds, alpha-edge cleanliness,
 * red guide rim stripping, and per-role sprite overrides across all 7 4K Atlas sheets (190 entries).
 */
object QazAtlasCropInspectorEngine {

    private val _customRoleOverrides = MutableStateFlow<Map<String, String>>(emptyMap())
    val customRoleOverrides: StateFlow<Map<String, String>> = _customRoleOverrides.asStateFlow()

    fun inspectSpriteById(
        context: Context,
        assetId: String,
        outputSizePx: Int = 96,
    ): QazAtlasSpriteInspectionResult? {
        val (_, entries) = runCatching {
            QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
        }.getOrElse { return null }

        val entry = entries.firstOrNull { it.assetId.equals(assetId.trim(), ignoreCase = true) }
            ?: entries.firstOrNull { it.displayName.equals(assetId.trim(), ignoreCase = true) }
            ?: return null

        return inspectEntry(context, entry, outputSizePx)
    }

    fun inspectEntry(
        context: Context,
        entry: QazAtlasIconEntry,
        outputSizePx: Int = 96,
    ): QazAtlasSpriteInspectionResult {
        val diagnostics = mutableListOf<String>()
        val excludesLabel = entry.isCropStrictlyAboveTextLabel()
        val zeroApk = !entry.hasApkOrPackageBadgeOnBubble
        if (!excludesLabel) diagnostics += "Crop bottom (${entry.cropRectPx.bottom}) overlaps label band (${entry.labelRegionTopY})"
        if (!zeroApk) diagnostics += "Unexpected APK/package badge flag detected"

        val bitmap = QazIconAtlasPackCoordinator.decodeCroppedIconBitmap(
            context = context,
            entry = entry,
            outputSizePx = outputSizePx,
            stripRedGuideRim = true,
        )

        var edgeTotal = 0
        var edgeTransparent = 0
        var residualRedRim = 0

        if (bitmap == null) {
            diagnostics += "Failed to decode cropped region from ${entry.atlasFile}"
        } else {
            val w = bitmap.width
            val h = bitmap.height
            for (x in 0 until w) {
                for (y in listOf(0, 1, h - 2, h - 1).distinct()) {
                    if (y in 0 until h) {
                        edgeTotal++
                        val px = bitmap.getPixel(x, y)
                        if (AndroidColor.alpha(px) < 40) {
                            edgeTransparent++
                        } else if (isGuideRedPixel(px)) {
                            residualRedRim++
                        }
                    }
                }
            }
            if (residualRedRim > 12) {
                diagnostics += "Residual red guide rim pixels on perimeter: $residualRedRim"
            }
        }

        val edgePct = if (edgeTotal > 0) (edgeTransparent * 100) / edgeTotal else 0
        val passed = excludesLabel && zeroApk && bitmap != null && diagnostics.isEmpty()

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.ATLAS,
            action = "atlas_crop_inspect",
            summary = "Inspected ${entry.assetId} (${entry.displayName}): ${if (passed) "PASS" else "WARN"} · edgeAlpha=${edgePct}%",
            outcome = if (passed) "OK" else "WARN",
        )

        return QazAtlasSpriteInspectionResult(
            entry = entry,
            cropWidthPx = entry.cropRectPx.width,
            cropHeightPx = entry.cropRectPx.height,
            cropExcludesBottomLabel = excludesLabel,
            zeroApkBadgeConfirmed = zeroApk,
            decodedSuccessfully = bitmap != null,
            decodedSizePx = bitmap?.width ?: 0,
            edgeTransparentPercent = edgePct,
            residualRedRimPixels = residualRedRim,
            passedAllChecks = passed,
            diagnostics = diagnostics,
        )
    }

    fun auditAllFamilies(context: Context): List<QazAtlasFamilyInspectionSummary> {
        val (_, entries) = runCatching {
            QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
        }.getOrElse { return emptyList() }

        return QazAtlasAssetFamily.entries.map { family ->
            val group = entries.filter { it.family == family }
            QazAtlasFamilyInspectionSummary(
                family = family,
                entryCount = group.size,
                cropCleanCount = group.count { it.isCropStrictlyAboveTextLabel() },
                zeroApkBadgeCount = group.count { !it.hasApkOrPackageBadgeOnBubble },
            )
        }
    }

    fun setRoleSpriteOverride(
        context: Context,
        semanticRoleId: String,
        assetId: String,
    ): Result<String> {
        val cleanRole = semanticRoleId.trim()
        val cleanAsset = assetId.trim()
        if (cleanRole.isEmpty() || cleanAsset.isEmpty()) {
            return Result.failure(IllegalArgumentException("Role ID and Asset ID are required."))
        }
        val (_, entries) = runCatching {
            QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
        }.getOrElse {
            return Result.failure(IllegalStateException("Atlas catalog unavailable: ${it.message}"))
        }
        val match = entries.firstOrNull { it.assetId.equals(cleanAsset, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("Unknown Atlas assetId '$cleanAsset'."))
        if (match.family != QazAtlasAssetFamily.APP_ROLE_AND_SYSTEM_ICON &&
            match.family != QazAtlasAssetFamily.MASCOT_STYLE_APPEARANCE
        ) {
            return Result.failure(
                IllegalArgumentException(
                    "Refused override: ${match.family.displayTitle} sprites cannot override App Role icons (family separation invariant)."
                )
            )
        }
        val next = _customRoleOverrides.value.toMutableMap()
        next[cleanRole] = match.assetId
        _customRoleOverrides.value = next
        return Result.success("Bound role '$cleanRole' -> ${match.displayName} [${match.assetId}]")
    }

    fun clearRoleSpriteOverrides() {
        _customRoleOverrides.value = emptyMap()
    }

    fun formatCliReport(
        inspection: QazAtlasSpriteInspectionResult?,
        families: List<QazAtlasFamilyInspectionSummary>,
    ): String = buildString {
        appendLine("=== QAZ 4K ATLAS CROP & PACK INSPECTOR (Qphase 22) ===")
        if (inspection != null) {
            val e = inspection.entry
            appendLine("Sprite  : ${e.displayName} [${e.assetId}] (${e.family.name})")
            appendLine("Sheet   : ${e.atlasFile} · Row ${e.row} Col ${e.column}")
            appendLine("CellPx  : [${e.cellRectPx.left},${e.cellRectPx.top},${e.cellRectPx.right},${e.cellRectPx.bottom}] · LabelTopY=${e.labelRegionTopY}")
            appendLine("CropPx  : [${e.cropRectPx.left},${e.cropRectPx.top},${e.cropRectPx.right},${e.cropRectPx.bottom}] (${inspection.cropWidthPx}x${inspection.cropHeightPx})")
            appendLine("Checks  : LabelExcluded=${inspection.cropExcludesBottomLabel} · ZeroApkBadge=${inspection.zeroApkBadgeConfirmed} · EdgeAlpha=${inspection.edgeTransparentPercent}% · RedRimResidue=${inspection.residualRedRimPixels}px")
            appendLine("Verdict : ${if (inspection.passedAllChecks) "PASS" else "WARN (${inspection.diagnostics.joinToString("; ")})"}")
        } else {
            appendLine("Family Audit (${families.sumOf { it.entryCount }} total sprites):")
            families.forEach { f ->
                appendLine("  • ${f.family.name}: ${f.entryCount} entries · cropClean=${f.cropCleanCount}/${f.entryCount} · zeroApk=${f.zeroApkBadgeCount}/${f.entryCount}")
            }
            appendLine("Active Role Overrides: ${_customRoleOverrides.value.size}")
        }
        append("Usage: qaz-atlas-inspect [audit|<assetId>|override <role> <assetId>|clear-overrides]")
    }

    private fun isGuideRedPixel(px: Int): Boolean {
        val r = AndroidColor.red(px)
        val g = AndroidColor.green(px)
        val b = AndroidColor.blue(px)
        return r >= 200 && g <= 65 && b <= 65
    }
}
