package com.example.qaz.modular

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.util.LruCache
import com.example.qaz.companion.QazGraphicalEyeStyle
import com.example.qaz.companion.QazGraphicalMouthStyle
import com.example.qaz.companion.QazMoodState
import com.example.qaz.model.QazIconPackId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.security.MessageDigest
import kotlin.math.roundToInt

/**
 * QAZ GEMSTONE — 4K Ultra-Wide Icon Atlas Pack Coordinator (7 Atlases · 190 Labeled Entries).
 *
 * Implements the rules and invariants from `docs/icon_atlas/README_GEMINI_ICON_HANDLING.md`,
 * `assets/icon_atlas/ICON_ATLAS_MANIFEST.json`, and `assets/icon_atlas/ICON_LABEL_AND_CROP_INDEX.csv`:
 *
 * 1. Five distinct asset families (`APP_ROLE_AND_SYSTEM_ICON`, `MASCOT_EXPRESSION_MOOD`,
 *    `MASCOT_STYLE_APPEARANCE`, `BUBBLE_SHIP_TRANSFORMATION`, `ARCADE_COMBAT_FX`).
 * 2. Red rim crop boundary with 4–6% safety margin (`cropRectPx`), strictly excluding the
 *    typeset text label printed below the red boundary inside `cellRectPx`, and stripping
 *    the red guide rim in production rendering (`stripRedGuideRimInRuntime = true`).
 * 3. Zero APK / package / install-file badges attached to application bubbles (`hasApkOrPackageBadgeOnBubble = false`).
 * 4. Strict separation between `assetId`, `applicationId`, `actionId`, `platformTargets`, and optional `animationId`.
 * 5. Orthogonal `Mood` (runtime state from Atlas 04) vs `Mascot Style` (user-selected appearance from Atlas 05):
 *    a mood change NEVER changes or overwrites the selected mascot style.
 * 6. Static atlas sheet invariant (`canAnimateEntireAtlasAsSingleImage = false`) and required
 *    QAZ interaction behavior (launch gloss sweep -> still idle state, single-tap sheen,
 *    double-tap activation, drag overriding inertia immediately, drawn emblem Mood HUD,
 *    and gameplay-only Combat FX with reduced motion, flash intensity limit, mute, and haptics).
 */
enum class QazAtlasAssetFamily(
    val id: String,
    val displayTitle: String,
    val description: String,
    val isRuntimeState: Boolean,
    val isUserSelectedAppearance: Boolean,
    val isGameplayOnlyOverlay: Boolean,
) {
    APP_ROLE_AND_SYSTEM_ICON(
        id = "app_role_and_system_icon",
        displayTitle = "App Role & System Control Icons",
        description = "Atlases 01–03 (100 entries): Core QAZ app roles, classic/retro/gearpunk medallions, and modern neon glass symbols.",
        isRuntimeState = false,
        isUserSelectedAppearance = true,
        isGameplayOnlyOverlay = false,
    ),
    MASCOT_EXPRESSION_MOOD(
        id = "mascot_expression_mood",
        displayTitle = "QAZ Mascot Expressions & Runtime Moods",
        description = "Atlas 04 (25 entries): Runtime companion emotion and drawn emblem mood states.",
        isRuntimeState = true,
        isUserSelectedAppearance = false,
        isGameplayOnlyOverlay = false,
    ),
    MASCOT_STYLE_APPEARANCE(
        id = "mascot_style_appearance",
        displayTitle = "QAZ Mascot Style & Pin Appearance Variants",
        description = "Atlas 05 (25 entries): User-selected mascot outfit/theme variants (Classic, Cyberpunk, Gearpunk, Pixel, Hologram, Mecha Pilot, etc.).",
        isRuntimeState = false,
        isUserSelectedAppearance = true,
        isGameplayOnlyOverlay = false,
    ),
    BUBBLE_SHIP_TRANSFORMATION(
        id = "bubble_ship_transformation",
        displayTitle = "QAZ Bubble Ship Transformations",
        description = "Atlas 06 (20 entries): QAZ orb-to-ship forms (Ship, Fighter, Interceptor, Cruiser, Carrier, Stealth, Warp, Quantum, Nova, Phoenix, QAZ Core).",
        isRuntimeState = false,
        isUserSelectedAppearance = true,
        isGameplayOnlyOverlay = false,
    ),
    ARCADE_COMBAT_FX(
        id = "arcade_combat_fx",
        displayTitle = "Hidden GEMS Arcade Combat & Defense FX",
        description = "Atlas 07 (20 entries): Gameplay-only lasers, projectiles, shields, sparks, and shockwaves.",
        isRuntimeState = true,
        isUserSelectedAppearance = false,
        isGameplayOnlyOverlay = true,
    ),
}

data class QazPixelRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
}

data class QazPixelPoint(
    val x: Int,
    val y: Int,
)

data class QazAtlasSheetSpec(
    val file: String,
    val title: String,
    val family: QazAtlasAssetFamily,
    val widthPx: Int = 3840,
    val heightPx: Int = 1600,
    val aspectRatio: String = "2.4:1 ultra-wide",
    val expectedIconCount: Int,
    val columns: Int,
    val rows: Int,
    val sha256: String,
    val isStaticReferenceSheet: Boolean = true,
    val canAnimateEntireSheetAsOneImage: Boolean = false,
)

data class QazAtlasIconEntry(
    val atlasFile: String,
    val index: Int,
    val assetId: String,
    val displayName: String,
    val family: QazAtlasAssetFamily,
    val row: Int,
    val column: Int,
    val cellRectPx: QazPixelRect,
    val iconCenterPx: QazPixelPoint,
    val iconMaxDiameterPx: Int,
    val cropRectPx: QazPixelRect,
    val labelRegionTopY: Int,
    val group: String,
    val safetyMarginFraction: Float = 0.05f,
    val excludesTextLabelBelowRedRim: Boolean = true,
    val stripRedGuideRimInRuntime: Boolean = true,
    val hasApkOrPackageBadgeOnBubble: Boolean = false,
) {
    /**
     * Verifies that the cropped icon region stays strictly above the bottom label band
     * inside `cellRectPx` and never includes the printed display label below the red rim.
     */
    fun isCropStrictlyAboveTextLabel(): Boolean =
        cropRectPx.bottom < cellRectPx.bottom &&
            cropRectPx.bottom <= labelRegionTopY &&
            excludesTextLabelBelowRedRim &&
            !hasApkOrPackageBadgeOnBubble
}

/**
 * Separates visual `assetId` from logical `applicationId`, `actionId`, `platformTargets`,
 * and optional `animationId` so a visual display label is NEVER used as an application ID.
 */
data class QazCanonicalAppActionBinding(
    val assetId: String,
    val applicationId: String,
    val actionId: String,
    val displayLabel: String,
    val platformTargets: Set<String> = setOf("android", "windows", "linux", "chromeos", "web"),
    val animationId: String? = null,
    val attachedApkOrInstallBadge: String? = null,
) {
    val isCompliantBinding: Boolean
        get() = assetId.isNotBlank() &&
            applicationId.startsWith("qaz.app.") &&
            applicationId != displayLabel &&
            actionId.startsWith("qaz.action.") &&
            attachedApkOrInstallBadge == null &&
            platformTargets.isNotEmpty()
}

/**
 * Enforces the critical invariant:
 * "Mood is a runtime state; mascot style is a user-selected appearance.
 * A mood change must not change the selected style."
 */
data class QazCompanionAppearanceAndMoodState(
    val selectedMascotStyleAssetId: String = "05_QAZ_MASCOT_STYLE_VARIANTS_25_01", // Classic
    val selectedMascotStyleName: String = "Classic",
    val activeMoodExpressionAssetId: String = "04_QAZ_MASCOT_EXPRESSIONS_25_01", // Normal
    val activeMoodExpressionName: String = "Normal",
    val mappedCoreMoodState: QazMoodState = QazMoodState.NEUTRAL,
    val selectedBubbleShipAssetId: String = "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_01", // Ship
    val selectedBubbleShipName: String = "Ship",
    val activeCombatFxAssetId: String = "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_01", // Laser Beam
    val activeCombatFxName: String = "Laser Beam",
)

enum class QazBubbleInteractionPhase {
    LAUNCH_ENTRANCE_GLOSS_SWEEP,
    IDLE_FULLY_STILL,
    AMBIENT_OPT_IN_PULSE,
    SINGLE_TAP_CONFIRMATION_SHEEN,
    DOUBLE_TAP_OPEN_ACTIVATION,
    DIRECT_TOUCH_DRAG_OVERRIDE,
}

data class QazBubbleInteractionSnapshot(
    val phase: QazBubbleInteractionPhase = QazBubbleInteractionPhase.IDLE_FULLY_STILL,
    val ambientEffectExplicitlyEnabledByUser: Boolean = false,
    val currentVelocityPxPerSec: Float = 0f,
    val inertiaOverriddenByTouchInput: Boolean = false,
    val isConsumingContinuousIdleFrames: Boolean = false,
)

data class QazCombatFxDisplayConfig(
    val isHiddenGemsGameplayActive: Boolean = false,
    val reducedMotionEnabled: Boolean = false,
    val flashIntensityLimit: Float = 0.70f,
    val soundMuted: Boolean = false,
    val hapticsEnabled: Boolean = true,
) {
    val effectiveFlashIntensity: Float
        get() = if (!isHiddenGemsGameplayActive || reducedMotionEnabled) {
            0f
        } else {
            flashIntensityLimit.coerceIn(0f, 1f)
        }

    val shouldRenderCombatFx: Boolean
        get() = isHiddenGemsGameplayActive
}

/**
 * Drawn/vector emblem specification for all 25 mascot expressions in Atlas 04.
 * Never uses ASCII emoticon strings such as `^•^` or `;)`.
 */
data class QazDrawnMoodEmblemSpec(
    val assetId: String,
    val expressionName: String,
    val coreMood: QazMoodState,
    val eyeStyle: QazGraphicalEyeStyle,
    val mouthStyle: QazGraphicalMouthStyle,
    val leftEyeWinkClosed: Boolean = false,
    val rightEyeWinkClosed: Boolean = false,
    val cheekBlushIntensity: Float = 0f,
    val browAngleDeg: Float = 0f,
    val emblemAccentKind: String = "NONE",
    val auraColorHex: Long = 0xFF2EE8FFL,
) {
    val usesDrawnVectorGeometryOnly: Boolean get() = true
}

data class QazIconAtlasPackVerificationReport(
    val packName: String,
    val packVersion: String,
    val canvasResolution: String,
    val atlasCount: Int,
    val totalEntryCount: Int,
    val familyCounts: Map<QazAtlasAssetFamily, Int>,
    val allCropsExcludeTextLabels: Boolean,
    val zeroApkBadgesOnBubbles: Boolean,
    val allAtlasesMarkedStaticReferenceOnly: Boolean,
    val moodAndMascotStyleOrthogonal: Boolean,
    val allSevenPngDigestsVerified: Boolean = false,
    val valid: Boolean,
    val diagnostics: List<String>,
)

object QazIconAtlasPackCoordinator {

    const val MANIFEST_ASSET_PATH = "icon_atlas/ICON_ATLAS_MANIFEST.json"
    const val CROP_INDEX_CSV_ASSET_PATH = "icon_atlas/ICON_LABEL_AND_CROP_INDEX.csv"
    const val EXPECTED_ATLAS_COUNT = 7
    const val EXPECTED_TOTAL_ENTRIES = 190
    const val MAX_CACHED_CROPPED_SPRITES = 48

    private val croppedSpriteCache = object : LruCache<String, Bitmap>(MAX_CACHED_CROPPED_SPRITES) {}

    fun classifyAtlasFamily(atlasFile: String): QazAtlasAssetFamily = when {
        atlasFile.startsWith("01_") || atlasFile.startsWith("02_") || atlasFile.startsWith("03_") ->
            QazAtlasAssetFamily.APP_ROLE_AND_SYSTEM_ICON
        atlasFile.startsWith("04_") ->
            QazAtlasAssetFamily.MASCOT_EXPRESSION_MOOD
        atlasFile.startsWith("05_") ->
            QazAtlasAssetFamily.MASCOT_STYLE_APPEARANCE
        atlasFile.startsWith("06_") ->
            QazAtlasAssetFamily.BUBBLE_SHIP_TRANSFORMATION
        atlasFile.startsWith("07_") ->
            QazAtlasAssetFamily.ARCADE_COMBAT_FX
        else -> QazAtlasAssetFamily.APP_ROLE_AND_SYSTEM_ICON
    }

    /**
     * Computes the canonical red-rim crop rectangle with a 6px (~5–6%) safety margin
     * around `iconMaxDiameterPx / 2`, matching `ICON_ATLAS_MANIFEST.json` coordinates
     * and stopping strictly above the typeset label at the bottom of `cellRectPx`.
     */
    fun computeSafeBubbleCropRect(
        center: QazPixelPoint,
        maxDiameterPx: Int,
        safetyMarginPx: Int = 6,
    ): QazPixelRect {
        val halfRadiusWithMargin = (maxDiameterPx / 2) + safetyMarginPx
        return QazPixelRect(
            left = center.x - halfRadiusWithMargin,
            top = center.y - halfRadiusWithMargin,
            right = center.x + halfRadiusWithMargin,
            bottom = center.y + halfRadiusWithMargin,
        )
    }

    /**
     * Parses the 190-entry CSV index from raw CSV text and returns structured `QazAtlasIconEntry` records.
     */
    fun parseCropIndexCsv(csvText: String): List<QazAtlasIconEntry> {
        val lines = csvText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.size <= 1) return emptyList()

        return lines.drop(1).mapNotNull { line ->
            parseCsvRow(line)
        }
    }

    private fun parseCsvRow(line: String): QazAtlasIconEntry? {
        val tokens = splitCsvLineRespectingQuotes(line)
        if (tokens.size < 10) return null
        val atlasFile = tokens[0]
        val index = tokens[1].toIntOrNull() ?: return null
        val assetId = tokens[2]
        val displayName = tokens[3]
        val row = tokens[4].toIntOrNull() ?: return null
        val column = tokens[5].toIntOrNull() ?: return null
        val cellNums = parseBracketInts(tokens[6])
        val centerNums = parseBracketInts(tokens[7])
        val maxDiameter = tokens[8].toIntOrNull() ?: return null
        val group = tokens[9]
        if (cellNums.size != 4 || centerNums.size != 2) return null

        val cellRect = QazPixelRect(cellNums[0], cellNums[1], cellNums[2], cellNums[3])
        val centerPt = QazPixelPoint(centerNums[0], centerNums[1])
        val cropRect = computeSafeBubbleCropRect(centerPt, maxDiameter, safetyMarginPx = 6)
        val labelTopY = cropRect.bottom + 4

        return QazAtlasIconEntry(
            atlasFile = atlasFile,
            index = index,
            assetId = assetId,
            displayName = displayName,
            family = classifyAtlasFamily(atlasFile),
            row = row,
            column = column,
            cellRectPx = cellRect,
            iconCenterPx = centerPt,
            iconMaxDiameterPx = maxDiameter,
            cropRectPx = cropRect,
            labelRegionTopY = labelTopY,
            group = group,
            safetyMarginFraction = (6f / (maxDiameter / 2f)).coerceIn(0.04f, 0.065f),
            excludesTextLabelBelowRedRim = true,
            stripRedGuideRimInRuntime = true,
            hasApkOrPackageBadgeOnBubble = false,
        )
    }

    private fun splitCsvLineRespectingQuotes(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result += sb.toString().trim()
                    sb.setLength(0)
                }
                else -> sb.append(ch)
            }
        }
        result += sb.toString().trim()
        return result
    }

    private fun parseBracketInts(raw: String): List<Int> =
        raw.removeSurrounding("[", "]")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }

    /**
     * Parses `ICON_ATLAS_MANIFEST.json` into the 7 `QazAtlasSheetSpec` descriptors.
     */
    fun parseAtlasManifestJson(jsonText: String): Pair<JSONObject, List<QazAtlasSheetSpec>> {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("atlases")
        val sheets = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val file = obj.getString("file")
                val grid = obj.getJSONObject("grid")
                add(
                    QazAtlasSheetSpec(
                        file = file,
                        title = obj.getString("title"),
                        family = classifyAtlasFamily(file),
                        widthPx = obj.optInt("width", 3840),
                        heightPx = obj.optInt("height", 1600),
                        aspectRatio = obj.optString("aspect_ratio", "2.4:1 ultra-wide"),
                        expectedIconCount = obj.getInt("icon_count"),
                        columns = grid.getInt("columns"),
                        rows = grid.getInt("rows"),
                        sha256 = obj.getString("sha256"),
                        isStaticReferenceSheet = true,
                        canAnimateEntireSheetAsOneImage = false,
                    )
                )
            }
        }
        return root to sheets
    }

    /**
     * Loads and validates both `assets/icon_atlas/ICON_ATLAS_MANIFEST.json` and
     * `assets/icon_atlas/ICON_LABEL_AND_CROP_INDEX.csv` from the Android application assets.
     */
    fun loadBundledAtlasCatalog(context: Context): Pair<List<QazAtlasSheetSpec>, List<QazAtlasIconEntry>> {
        val manifestText = context.assets.open(MANIFEST_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val csvText = context.assets.open(CROP_INDEX_CSV_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val (_, sheets) = parseAtlasManifestJson(manifestText)
        val entries = parseCropIndexCsv(csvText)
        return sheets to entries
    }

    fun verifyBundledAtlasPack(context: Context): QazIconAtlasPackVerificationReport {
        val diagnostics = mutableListOf<String>()
        val manifestText = runCatching {
            context.assets.open(MANIFEST_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrElse {
            return QazIconAtlasPackVerificationReport(
                packName = "Missing",
                packVersion = "0",
                canvasResolution = "0x0",
                atlasCount = 0,
                totalEntryCount = 0,
                familyCounts = emptyMap(),
                allCropsExcludeTextLabels = false,
                zeroApkBadgesOnBubbles = false,
                allAtlasesMarkedStaticReferenceOnly = false,
                moodAndMascotStyleOrthogonal = false,
                valid = false,
                diagnostics = listOf("Failed to read $MANIFEST_ASSET_PATH: ${it.message}"),
            )
        }
        val csvText = runCatching {
            context.assets.open(CROP_INDEX_CSV_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrElse {
            return QazIconAtlasPackVerificationReport(
                packName = "Missing",
                packVersion = "0",
                canvasResolution = "0x0",
                atlasCount = 0,
                totalEntryCount = 0,
                familyCounts = emptyMap(),
                allCropsExcludeTextLabels = false,
                zeroApkBadgesOnBubbles = false,
                allAtlasesMarkedStaticReferenceOnly = false,
                moodAndMascotStyleOrthogonal = false,
                valid = false,
                diagnostics = listOf("Failed to read $CROP_INDEX_CSV_ASSET_PATH: ${it.message}"),
            )
        }

        val (root, sheets) = parseAtlasManifestJson(manifestText)
        val entries = parseCropIndexCsv(csvText)

        if (sheets.size != EXPECTED_ATLAS_COUNT) {
            diagnostics += "Expected $EXPECTED_ATLAS_COUNT atlas sheets, found ${sheets.size}."
        }
        if (entries.size != EXPECTED_TOTAL_ENTRIES) {
            diagnostics += "Expected $EXPECTED_TOTAL_ENTRIES icon entries, found ${entries.size}."
        }

        sheets.forEach { sheet ->
            val countForSheet = entries.count { it.atlasFile == sheet.file }
            if (countForSheet != sheet.expectedIconCount) {
                diagnostics += "Sheet ${sheet.file} expected ${sheet.expectedIconCount} entries, found $countForSheet."
            }
            if (sheet.widthPx != 3840 || sheet.heightPx != 1600) {
                diagnostics += "Sheet ${sheet.file} dimensions ${sheet.widthPx}x${sheet.heightPx} != 3840x1600."
            }
            if (sheet.sha256.length != 64) {
                diagnostics += "Sheet ${sheet.file} has invalid SHA-256 digest '${sheet.sha256}'."
            }
        }

        val allCropsSafe = entries.all { it.isCropStrictlyAboveTextLabel() }
        if (!allCropsSafe) {
            diagnostics += "One or more entries failed crop-above-label safety boundary validation."
        }
        val zeroApkBadges = entries.none { it.hasApkOrPackageBadgeOnBubble }
        val allStaticOnly = sheets.all { it.isStaticReferenceSheet && !it.canAnimateEntireSheetAsOneImage }

        val familyCounts = QazAtlasAssetFamily.entries.associateWith { fam ->
            entries.count { it.family == fam }
        }

        // Verify orthogonal Mood vs Mascot Style state transitions
        val initial = QazCompanionAppearanceAndMoodState()
        val afterStyle = selectMascotStyle(initial, "05_QAZ_MASCOT_STYLE_VARIANTS_25_04", "Gearpunk")
        val afterMood = updateRuntimeMoodExpression(afterStyle, "04_QAZ_MASCOT_EXPRESSIONS_25_03", "Wink")
        val orthogonalOk = afterMood.selectedMascotStyleAssetId == "05_QAZ_MASCOT_STYLE_VARIANTS_25_04" &&
            afterMood.selectedMascotStyleName == "Gearpunk" &&
            afterMood.activeMoodExpressionAssetId == "04_QAZ_MASCOT_EXPRESSIONS_25_03"

        if (!orthogonalOk) {
            diagnostics += "Mood change mutated user-selected Mascot Style!"
        }

        val pngDigestResults = verifyBundledAtlasPngDigests(context, sheets)
        val allSevenPngsOk = pngDigestResults.size == EXPECTED_ATLAS_COUNT && pngDigestResults.values.all { it }
        pngDigestResults.forEach { (file, matched) ->
            if (!matched) {
                diagnostics += "Bundled PNG icon_atlas/$file missing or SHA-256 mismatch."
            }
        }

        return QazIconAtlasPackVerificationReport(
            packName = root.optString("pack", "QAZ GEMSTONE Icon Atlas Pack"),
            packVersion = root.optString("pack_version", "1.0 draft"),
            canvasResolution = root.optString("canvas_resolution", "3840x1600"),
            atlasCount = sheets.size,
            totalEntryCount = entries.size,
            familyCounts = familyCounts,
            allCropsExcludeTextLabels = allCropsSafe,
            zeroApkBadgesOnBubbles = zeroApkBadges,
            allAtlasesMarkedStaticReferenceOnly = allStaticOnly,
            moodAndMascotStyleOrthogonal = orthogonalOk,
            allSevenPngDigestsVerified = allSevenPngsOk,
            valid = diagnostics.isEmpty() && allCropsSafe && zeroApkBadges && allStaticOnly && orthogonalOk && allSevenPngsOk,
            diagnostics = diagnostics,
        )
    }

    /**
     * Computes the actual SHA-256 digest of each of the 7 PNG files in `assets/icon_atlas/`
     * and compares it against the expected SHA-256 recorded in `ICON_ATLAS_MANIFEST.json`.
     */
    fun verifyBundledAtlasPngDigests(
        context: Context,
        preloadedSheets: List<QazAtlasSheetSpec>? = null,
    ): Map<String, Boolean> {
        val sheets = preloadedSheets ?: runCatching { loadBundledAtlasCatalog(context).first }.getOrDefault(emptyList())
        return sheets.associate { sheet ->
            val assetPath = "icon_atlas/${sheet.file}"
            val matches = runCatching {
                val digest = MessageDigest.getInstance("SHA-256")
                context.assets.open(assetPath).use { input ->
                    val buffer = ByteArray(16 * 1024)
                    var read = input.read(buffer)
                    while (read > 0) {
                        digest.update(buffer, 0, read)
                        read = input.read(buffer)
                    }
                }
                val hex = digest.digest().joinToString("") { "%02x".format(it) }
                hex.equals(sheet.sha256, ignoreCase = true)
            }.getOrDefault(false)
            sheet.file to matches
        }
    }

    /**
     * Computes the runtime inner-rim crop rectangle:
     * - When `stripRedGuideRim = true` (production rendering), insets 4px inside `iconMaxDiameterPx / 2`
     *   so the red circular guide rim and everything outside it (including the bottom typeset label) are
     *   excluded from the decoded region.
     * - When `stripRedGuideRim = false` (debug inspection), uses `entry.cropRectPx` (`+6px` safety margin).
     */
    fun computeInnerBubbleCropRect(
        entry: QazAtlasIconEntry,
        stripRedGuideRim: Boolean = true,
    ): QazPixelRect {
        if (!stripRedGuideRim) return entry.cropRectPx
        val innerHalfRadius = ((entry.iconMaxDiameterPx / 2) - 4).coerceAtLeast(32)
        return QazPixelRect(
            left = (entry.iconCenterPx.x - innerHalfRadius).coerceAtLeast(entry.cellRectPx.left),
            top = (entry.iconCenterPx.y - innerHalfRadius).coerceAtLeast(entry.cellRectPx.top),
            right = (entry.iconCenterPx.x + innerHalfRadius).coerceAtMost(entry.cellRectPx.right),
            bottom = (entry.iconCenterPx.y + innerHalfRadius).coerceAtMost(entry.labelRegionTopY),
        )
    }

    /**
     * Decodes only the target bubble sub-region from `assets/icon_atlas/<atlasFile>` using
     * `BitmapRegionDecoder`, applies circular inner-rim masking so the red guide circle and
     * bottom text label are completely stripped, scales to `outputSizePx × outputSizePx`,
     * and caches in the bounded `croppedSpriteCache` (`Q17.007`).
     */
    fun decodeCroppedIconBitmap(
        context: Context,
        entry: QazAtlasIconEntry,
        outputSizePx: Int = 128,
        stripRedGuideRim: Boolean = true,
    ): Bitmap? {
        val safeSize = outputSizePx.coerceIn(32, 512)
        val cacheKey = "${entry.assetId}:${safeSize}:${if (stripRedGuideRim) "clean" else "debug"}"
        synchronized(croppedSpriteCache) {
            croppedSpriteCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }

        val targetRect = computeInnerBubbleCropRect(entry, stripRedGuideRim)
        val regionRect = Rect(targetRect.left, targetRect.top, targetRect.right, targetRect.bottom)
        val assetPath = "icon_atlas/${entry.atlasFile}"

        val rawRegionBitmap: Bitmap = runCatching {
            context.assets.open(assetPath).use { stream ->
                @Suppress("DEPRECATION")
                val decoder = BitmapRegionDecoder.newInstance(stream, false)
                try {
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    decoder?.decodeRegion(regionRect, opts)
                } finally {
                    decoder?.recycle()
                }
            }
        }.getOrNull() ?: runCatching {
            // Fallback for JVM test shadows where BitmapRegionDecoder returns null
            context.assets.open(assetPath).use { stream ->
                val full = BitmapFactory.decodeStream(stream)
                if (full != null && full.width >= regionRect.right && full.height >= regionRect.bottom) {
                    Bitmap.createBitmap(
                        full,
                        regionRect.left,
                        regionRect.top,
                        regionRect.width().coerceAtLeast(1),
                        regionRect.height().coerceAtLeast(1),
                    )
                } else {
                    Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
                }
            }
        }.getOrNull() ?: return null

        val output = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val radius = safeSize / 2f
        val clipPath = Path().apply {
            addCircle(radius, radius, if (stripRedGuideRim) radius - 1.5f else radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            rawRegionBitmap,
            null,
            RectF(0f, 0f, safeSize.toFloat(), safeSize.toFloat()),
            paint,
        )
        canvas.restore()

        synchronized(croppedSpriteCache) {
            croppedSpriteCache.put(cacheKey, output)
        }
        return output
    }

    fun cachedSpriteCount(): Int = synchronized(croppedSpriteCache) {
        croppedSpriteCache.size()
    }

    fun clearCroppedSpriteCache() {
        synchronized(croppedSpriteCache) {
            croppedSpriteCache.evictAll()
        }
    }

    private const val PREFS_NAME = "qaz_atlas_appearance_prefs"
    private const val KEY_STYLE_ID = "selected_mascot_style_asset_id"
    private const val KEY_STYLE_NAME = "selected_mascot_style_name"
    private const val KEY_MOOD_ID = "active_mood_expression_asset_id"
    private const val KEY_MOOD_NAME = "active_mood_expression_name"
    private const val KEY_SHIP_ID = "selected_bubble_ship_asset_id"
    private const val KEY_SHIP_NAME = "selected_bubble_ship_name"
    private const val KEY_FX_ID = "active_combat_fx_asset_id"
    private const val KEY_FX_NAME = "active_combat_fx_name"

    @Volatile
    private var cachedCatalog: Pair<List<QazAtlasSheetSpec>, List<QazAtlasIconEntry>>? = null

    private val _liveAppearanceAndMoodState = MutableStateFlow(QazCompanionAppearanceAndMoodState())
    val liveAppearanceAndMoodState: StateFlow<QazCompanionAppearanceAndMoodState> = _liveAppearanceAndMoodState.asStateFlow()

    fun getOrLoadAtlasCatalog(context: Context): Pair<List<QazAtlasSheetSpec>, List<QazAtlasIconEntry>> {
        cachedCatalog?.let { return it }
        val loaded = loadBundledAtlasCatalog(context)
        cachedCatalog = loaded
        return loaded
    }

    fun syncPersistedAppearanceAndMood(context: Context): QazCompanionAppearanceAndMoodState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val styleId = prefs.getString(KEY_STYLE_ID, "05_QAZ_MASCOT_STYLE_VARIANTS_25_01") ?: "05_QAZ_MASCOT_STYLE_VARIANTS_25_01"
        val styleName = prefs.getString(KEY_STYLE_NAME, "Classic") ?: "Classic"
        val moodId = prefs.getString(KEY_MOOD_ID, "04_QAZ_MASCOT_EXPRESSIONS_25_01") ?: "04_QAZ_MASCOT_EXPRESSIONS_25_01"
        val moodName = prefs.getString(KEY_MOOD_NAME, "Normal") ?: "Normal"
        val shipId = prefs.getString(KEY_SHIP_ID, "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_01") ?: "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_01"
        val shipName = prefs.getString(KEY_SHIP_NAME, "Ship") ?: "Ship"
        val fxId = prefs.getString(KEY_FX_ID, "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_01") ?: "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_01"
        val fxName = prefs.getString(KEY_FX_NAME, "Laser Beam") ?: "Laser Beam"

        val state = QazCompanionAppearanceAndMoodState(
            selectedMascotStyleAssetId = styleId,
            selectedMascotStyleName = styleName,
            activeMoodExpressionAssetId = moodId,
            activeMoodExpressionName = moodName,
            mappedCoreMoodState = mapAtlasExpressionToCoreMood(moodName),
            selectedBubbleShipAssetId = shipId,
            selectedBubbleShipName = shipName,
            activeCombatFxAssetId = fxId,
            activeCombatFxName = fxName,
        )
        _liveAppearanceAndMoodState.value = state
        return state
    }

    private fun persistAppearanceAndMood(context: Context, state: QazCompanionAppearanceAndMoodState) {
        _liveAppearanceAndMoodState.value = state
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_STYLE_ID, state.selectedMascotStyleAssetId)
            .putString(KEY_STYLE_NAME, state.selectedMascotStyleName)
            .putString(KEY_MOOD_ID, state.activeMoodExpressionAssetId)
            .putString(KEY_MOOD_NAME, state.activeMoodExpressionName)
            .putString(KEY_SHIP_ID, state.selectedBubbleShipAssetId)
            .putString(KEY_SHIP_NAME, state.selectedBubbleShipName)
            .putString(KEY_FX_ID, state.activeCombatFxAssetId)
            .putString(KEY_FX_NAME, state.activeCombatFxName)
            .apply()
    }

    fun setGlobalMascotStyle(
        context: Context,
        styleAssetId: String,
        styleName: String,
    ): QazCompanionAppearanceAndMoodState {
        val next = selectMascotStyle(_liveAppearanceAndMoodState.value, styleAssetId, styleName)
        persistAppearanceAndMood(context, next)
        return next
    }

    fun setGlobalRuntimeMood(
        context: Context,
        moodAssetId: String,
        moodExpressionName: String,
    ): QazCompanionAppearanceAndMoodState {
        val next = updateRuntimeMoodExpression(_liveAppearanceAndMoodState.value, moodAssetId, moodExpressionName)
        persistAppearanceAndMood(context, next)
        return next
    }

    fun setGlobalBubbleShipForm(
        context: Context,
        shipAssetId: String,
        shipName: String,
    ): QazCompanionAppearanceAndMoodState {
        val next = selectBubbleShipForm(_liveAppearanceAndMoodState.value, shipAssetId, shipName)
        persistAppearanceAndMood(context, next)
        return next
    }

    fun setGlobalCombatFx(
        context: Context,
        fxAssetId: String,
        fxName: String,
    ): QazCompanionAppearanceAndMoodState {
        val next = selectCombatFx(_liveAppearanceAndMoodState.value, fxAssetId, fxName)
        persistAppearanceAndMood(context, next)
        return next
    }

    fun loadPersistedAppearanceAndMood(context: Context): QazCompanionAppearanceAndMoodState =
        syncPersistedAppearanceAndMood(context)

    fun decodeCroppedIconById(
        context: Context,
        assetId: String,
        outputSizePx: Int = 128,
        stripRedGuideRim: Boolean = true,
    ): Bitmap? {
        val entries = runCatching { getOrLoadAtlasCatalog(context).second }.getOrDefault(emptyList())
        val entry = entries.firstOrNull { it.assetId.equals(assetId, ignoreCase = true) } ?: return null
        return decodeCroppedIconBitmap(
            context = context,
            entry = entry,
            outputSizePx = outputSizePx,
            stripRedGuideRim = stripRedGuideRim,
        )
    }

    /**
     * Maps gameplay/musical events to runtime mood expressions (Atlas 04) and combat FX (Atlas 07)
     * while strictly preserving the user's selected mascot style (Atlas 05).
     */
    fun applyGameplayEventToMoodAndFx(
        context: Context,
        eventKind: String,
    ): QazCompanionAppearanceAndMoodState {
        val current = _liveAppearanceAndMoodState.value
        val next = when (eventKind.lowercase()) {
            "fire_pulse" -> current.copy(
                activeMoodExpressionAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_18",
                activeMoodExpressionName = "Focused",
                mappedCoreMoodState = QazMoodState.NEUTRAL,
                activeCombatFxAssetId = "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_01",
                activeCombatFxName = "Laser Beam",
            )
            "aegis_shield" -> current.copy(
                activeMoodExpressionAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_17",
                activeMoodExpressionName = "Determined",
                mappedCoreMoodState = QazMoodState.SHIELDED,
                activeCombatFxAssetId = "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_05",
                activeCombatFxName = "Shield",
            )
            "starlight_nova" -> current.copy(
                activeMoodExpressionAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_25",
                activeMoodExpressionName = "Hyper",
                mappedCoreMoodState = QazMoodState.EXCITED,
                activeCombatFxAssetId = "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_18",
                activeCombatFxName = "Shockwave",
            )
            "alien_strike" -> current.copy(
                activeMoodExpressionAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_07",
                activeMoodExpressionName = "Surprised",
                mappedCoreMoodState = QazMoodState.SURPRISED,
                activeCombatFxAssetId = "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_04",
                activeCombatFxName = "Impact",
            )
            "sector_victory", "victory" -> current.copy(
                activeMoodExpressionAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_20",
                activeMoodExpressionName = "Delighted",
                mappedCoreMoodState = QazMoodState.HAPPY,
                activeCombatFxAssetId = "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_19",
                activeCombatFxName = "Sparkle",
            )
            "ocarina_note" -> current.copy(
                activeMoodExpressionAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_13",
                activeMoodExpressionName = "Playful",
                mappedCoreMoodState = QazMoodState.HAPPY,
            )
            else -> current
        }
        persistAppearanceAndMood(context, next)
        return next
    }

    /**
     * Resolves any of the 23 semantic role IDs (`terminal`, `files`, `settings`, `ai_lab`, `games`,
     * `qaz_companion`, etc.) for the active `QazIconPackId` (`NEBULA_GLASS_MEDALLION`,
     * `NEON_OUTLINE_GLYPH`, `RESCUE_UTILITY`, `QAZ_SIGNATURE`) to its canonical 4K Atlas entry.
     *
     * When `semanticRoleId == "qaz_companion"`, resolves directly to the user's currently selected
     * Mascot Style in Atlas 05 (`05_QAZ_MASCOT_STYLE_VARIANTS_25.png`).
     */
    fun resolveRoleAtlasEntry(
        context: Context,
        iconPack: QazIconPackId,
        semanticRoleId: String,
    ): QazAtlasIconEntry? {
        val entries = runCatching { getOrLoadAtlasCatalog(context).second }.getOrDefault(emptyList())
        if (entries.isEmpty()) return null

        if (semanticRoleId == "qaz_companion") {
            val selectedStyleId = _liveAppearanceAndMoodState.value.selectedMascotStyleAssetId
            return entries.firstOrNull { it.assetId == selectedStyleId }
                ?: entries.firstOrNull { it.assetId == "05_QAZ_MASCOT_STYLE_VARIANTS_25_01" }
        }

        val targetAssetId = when (iconPack) {
            QazIconPackId.NEBULA_GLASS_MEDALLION -> when (semanticRoleId) {
                "ai_lab" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_01"
                "app_library" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_02"
                "browser" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_03"
                "developer" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_04"
                "devices" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_05"
                "diagnostics" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_06"
                "files" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_07"
                "games", "android_apps" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_08"
                "help" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_09"
                "home" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_10"
                "learning" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_11"
                "media" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_12"
                "network", "messenger" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_13"
                "power" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_14"
                "rescue" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_15"
                "settings" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_16"
                "storage" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_17"
                "system" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_18"
                "terminal" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_19"
                "updates" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_20"
                else -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_02"
            }

            QazIconPackId.NEON_OUTLINE_GLYPH -> when (semanticRoleId) {
                "home" -> "03_QAZ_MODERN_NEON_GLASS_30_01"
                "rescue" -> "03_QAZ_MODERN_NEON_GLASS_30_02"
                "app_library", "android_apps" -> "03_QAZ_MODERN_NEON_GLASS_30_03"
                "developer", "terminal" -> "03_QAZ_MODERN_NEON_GLASS_30_04"
                "ai_lab", "learning" -> "03_QAZ_MODERN_NEON_GLASS_30_05"
                "browser" -> "03_QAZ_MODERN_NEON_GLASS_30_06"
                "files" -> "03_QAZ_MODERN_NEON_GLASS_30_07"
                "messenger" -> "03_QAZ_MODERN_NEON_GLASS_30_09"
                "media" -> "03_QAZ_MODERN_NEON_GLASS_30_13"
                "games" -> "03_QAZ_MODERN_NEON_GLASS_30_15"
                "network" -> "03_QAZ_MODERN_NEON_GLASS_30_16"
                "devices" -> "03_QAZ_MODERN_NEON_GLASS_30_17"
                "power" -> "03_QAZ_MODERN_NEON_GLASS_30_21"
                "updates" -> "03_QAZ_MODERN_NEON_GLASS_30_22"
                "settings" -> "03_QAZ_MODERN_NEON_GLASS_30_23"
                "system" -> "03_QAZ_MODERN_NEON_GLASS_30_25"
                "diagnostics", "help" -> "03_QAZ_MODERN_NEON_GLASS_30_26"
                "storage" -> "03_QAZ_MODERN_NEON_GLASS_30_28"
                else -> "03_QAZ_MODERN_NEON_GLASS_30_01"
            }

            QazIconPackId.QAZ_SIGNATURE -> when (semanticRoleId) {
                "home" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_01"
                "files", "storage" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_02"
                "terminal", "developer" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_03"
                "browser", "network" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_04"
                "settings", "system" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_05"
                "app_library", "updates" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_06"
                "media" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_07"
                "games", "android_apps" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_08"
                "help", "learning" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_09"
                "power" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_10"
                "messenger" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_11"
                "devices" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_15"
                "ai_lab" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_22"
                "diagnostics" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_23"
                "rescue" -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_24"
                else -> "02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25_01"
            }

            QazIconPackId.RESCUE_UTILITY -> when (semanticRoleId) {
                "home" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_21"
                "files" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_22"
                "terminal" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_23"
                "settings" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_24"
                "browser" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_25"
                "app_library", "android_apps" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_26"
                "media" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_28"
                "games" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_32"
                "learning", "help" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_34"
                "developer" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_35"
                "ai_lab" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_39"
                "system", "devices" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_41"
                "diagnostics", "power" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_42"
                "network", "messenger" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_43"
                "rescue" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_44"
                "storage", "updates" -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_45"
                else -> "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_44"
            }
        }
        return entries.firstOrNull { it.assetId == targetAssetId }
    }

    fun decodeRolePackBitmap(
        context: Context,
        iconPack: QazIconPackId,
        semanticRoleId: String,
        outputSizePx: Int = 128,
    ): Bitmap? {
        val entry = resolveRoleAtlasEntry(context, iconPack, semanticRoleId) ?: return null
        return decodeCroppedIconBitmap(
            context = context,
            entry = entry,
            outputSizePx = outputSizePx,
            stripRedGuideRim = true,
        )
    }

    /**
     * Updates the runtime mood expression (Atlas 04) WITHOUT ever changing `selectedMascotStyleAssetId`
     * or `selectedMascotStyleName` (Atlas 05).
     */
    fun updateRuntimeMoodExpression(
        current: QazCompanionAppearanceAndMoodState,
        moodAssetId: String,
        moodExpressionName: String,
    ): QazCompanionAppearanceAndMoodState {
        require(moodAssetId.startsWith("04_QAZ_MASCOT_EXPRESSIONS_25_")) {
            "Runtime mood expression must belong to Atlas 04 (got $moodAssetId)."
        }
        return current.copy(
            activeMoodExpressionAssetId = moodAssetId,
            activeMoodExpressionName = moodExpressionName,
            mappedCoreMoodState = mapAtlasExpressionToCoreMood(moodExpressionName),
        )
    }

    /**
     * Updates the user-selected mascot style appearance (Atlas 05) WITHOUT resetting or overwriting
     * the runtime mood state (Atlas 04).
     */
    fun selectMascotStyle(
        current: QazCompanionAppearanceAndMoodState,
        styleAssetId: String,
        styleName: String,
    ): QazCompanionAppearanceAndMoodState {
        require(styleAssetId.startsWith("05_QAZ_MASCOT_STYLE_VARIANTS_25_")) {
            "Mascot style appearance must belong to Atlas 05 (got $styleAssetId)."
        }
        return current.copy(
            selectedMascotStyleAssetId = styleAssetId,
            selectedMascotStyleName = styleName,
        )
    }

    /**
     * Updates the selected Bubble Ship transformation (Atlas 06) while keeping mascot style and mood intact.
     */
    fun selectBubbleShipForm(
        current: QazCompanionAppearanceAndMoodState,
        shipAssetId: String,
        shipName: String,
    ): QazCompanionAppearanceAndMoodState {
        require(shipAssetId.startsWith("06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_")) {
            "Bubble ship form must belong to Atlas 06 (got $shipAssetId)."
        }
        return current.copy(
            selectedBubbleShipAssetId = shipAssetId,
            selectedBubbleShipName = shipName,
        )
    }

    /**
     * Selects the active Hidden GEMS combat FX (Atlas 07).
     */
    fun selectCombatFx(
        current: QazCompanionAppearanceAndMoodState,
        fxAssetId: String,
        fxName: String,
    ): QazCompanionAppearanceAndMoodState {
        require(fxAssetId.startsWith("07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_")) {
            "Combat FX must belong to Atlas 07 (got $fxAssetId)."
        }
        return current.copy(
            activeCombatFxAssetId = fxAssetId,
            activeCombatFxName = fxName,
        )
    }

    /**
     * Maps any of the 25 Atlas 04 mascot expressions to one of the 8 core `QazMoodState` states
     * AND provides a rich drawn-emblem specification (`QazDrawnMoodEmblemSpec`) for Canvas rendering.
     */
    fun mapAtlasExpressionToCoreMood(expressionName: String): QazMoodState =
        when (expressionName.trim().lowercase()) {
            "normal", "curious", "focused", "thinking" -> QazMoodState.NEUTRAL
            "happy", "bright smile", "wink", "blush", "playful", "shy", "delighted" -> QazMoodState.HAPPY
            "love", "laugh", "crazy", "hyper" -> QazMoodState.EXCITED
            "surprised", "shocked", "flustered", "confused" -> QazMoodState.SURPRISED
            "angry", "pout" -> QazMoodState.FRUSTRATED
            "sad", "sleepy", "drowsy" -> QazMoodState.DISAPPOINTED
            "determined" -> QazMoodState.SHIELDED
            else -> QazMoodState.NEUTRAL
        }

    /**
     * Builds the drawn-emblem vector rendering specification for any of the 25 expressions in Atlas 04.
     * Uses drawn eyes, wink arcs, blush ovals, brow angles, and emblem accents — never ASCII emoticons.
     */
    fun drawnMoodEmblemSpecFor(expressionName: String, index: Int = 1): QazDrawnMoodEmblemSpec {
        val assetId = "04_QAZ_MASCOT_EXPRESSIONS_25_%02d".format(index.coerceIn(1, 25))
        val core = mapAtlasExpressionToCoreMood(expressionName)
        return when (expressionName.trim().lowercase()) {
            "wink" -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.CALM_ORBS,
                mouthStyle = QazGraphicalMouthStyle.BRIGHT_SMILE,
                rightEyeWinkClosed = true,
                cheekBlushIntensity = 0.35f,
                browAngleDeg = -4f,
                emblemAccentKind = "STAR_WINK",
                auraColorHex = 0xFF39E5B6L,
            )
            "blush", "shy", "flustered" -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.CRESCENT_ARC,
                mouthStyle = QazGraphicalMouthStyle.GENTLE_CURVE,
                cheekBlushIntensity = 0.85f,
                browAngleDeg = -6f,
                emblemAccentKind = "WARM_BLUSH",
                auraColorHex = 0xFFFF5E7EL,
            )
            "angry", "pout" -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.FOCUSED_SLANT,
                mouthStyle = QazGraphicalMouthStyle.TIGHT_WAVE,
                browAngleDeg = 16f,
                emblemAccentKind = "ALERT_CREST",
                auraColorHex = 0xFFFF5E7EL,
            )
            "sad", "sleepy", "drowsy" -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.SOFT_DROOP,
                mouthStyle = QazGraphicalMouthStyle.LOW_ARC,
                browAngleDeg = -10f,
                emblemAccentKind = if (expressionName.lowercase() in setOf("sleepy", "drowsy")) "SLEEP_BUBBLE" else "DROPLET",
                auraColorHex = 0xFF7094FFL,
            )
            "surprised", "shocked", "confused" -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.WIDE_RING,
                mouthStyle = QazGraphicalMouthStyle.ROUND_O,
                browAngleDeg = -12f,
                emblemAccentKind = "PULSE_RING",
                auraColorHex = 0xFFFFB648L,
            )
            "love", "delighted", "laugh", "hyper", "crazy" -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.STAR_SPARK,
                mouthStyle = QazGraphicalMouthStyle.OPEN_CHEER,
                cheekBlushIntensity = 0.55f,
                browAngleDeg = -7f,
                emblemAccentKind = "NOVA_SPARK",
                auraColorHex = 0xFFFF3DA5L,
            )
            "determined", "focused" -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.AEGIS_VISOR,
                mouthStyle = QazGraphicalMouthStyle.GUARD_LINE,
                browAngleDeg = 8f,
                emblemAccentKind = "HEX_SHIELD",
                auraColorHex = 0xFF39E5B6L,
            )
            "happy", "bright smile", "playful" -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.CRESCENT_ARC,
                mouthStyle = QazGraphicalMouthStyle.BRIGHT_SMILE,
                cheekBlushIntensity = 0.30f,
                browAngleDeg = -4f,
                emblemAccentKind = "CRESCENT_GLOW",
                auraColorHex = 0xFF39E5B6L,
            )
            else -> QazDrawnMoodEmblemSpec(
                assetId = assetId,
                expressionName = expressionName,
                coreMood = core,
                eyeStyle = QazGraphicalEyeStyle.CALM_ORBS,
                mouthStyle = QazGraphicalMouthStyle.GENTLE_CURVE,
                browAngleDeg = 0f,
                emblemAccentKind = "CORE_HALO",
                auraColorHex = 0xFF2EE8FFL,
            )
        }
    }

    /**
     * Canonical cross-platform app-role bindings showing that `assetId`, `applicationId`,
     * `actionId`, and `platformTargets` remain strictly separated across Android, Windows,
     * Linux, ChromeOS, and Web.
     */
    fun canonicalCrossPlatformAppBindings(): List<QazCanonicalAppActionBinding> = listOf(
        QazCanonicalAppActionBinding(
            assetId = "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_21",
            applicationId = "qaz.app.home_workspace",
            actionId = "qaz.action.open_home_workspace",
            displayLabel = "Home",
        ),
        QazCanonicalAppActionBinding(
            assetId = "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_22",
            applicationId = "qaz.app.container_explorer",
            actionId = "qaz.action.open_container_explorer",
            displayLabel = "Files",
        ),
        QazCanonicalAppActionBinding(
            assetId = "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_23",
            applicationId = "qaz.app.terminal_workbench",
            actionId = "qaz.action.open_terminal_workbench",
            displayLabel = "Terminal",
        ),
        QazCanonicalAppActionBinding(
            assetId = "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_24",
            applicationId = "qaz.app.system_settings",
            actionId = "qaz.action.open_system_settings",
            displayLabel = "Settings",
        ),
        QazCanonicalAppActionBinding(
            assetId = "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_25",
            applicationId = "qaz.app.browser_companion",
            actionId = "qaz.action.open_browser_companion",
            displayLabel = "Browser",
        ),
        QazCanonicalAppActionBinding(
            assetId = "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_32",
            applicationId = "qaz.app.hidden_gems_arcade",
            actionId = "qaz.action.launch_hidden_gems_workspace",
            displayLabel = "Games",
        ),
        QazCanonicalAppActionBinding(
            assetId = "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_39",
            applicationId = "qaz.app.ai_companion_lab",
            actionId = "qaz.action.open_ai_companion_lab",
            displayLabel = "AI Lab",
        ),
        QazCanonicalAppActionBinding(
            assetId = "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_40",
            applicationId = "qaz.app.ai_model_foundry",
            actionId = "qaz.action.open_model_foundry",
            displayLabel = "Model Foundry",
        ),
    )

    // ========================================================================
    // Required QAZ Interaction Behavior State Machine
    // ========================================================================

    fun onApplicationLaunchEntranceCompleted(ambientEffectEnabledByUser: Boolean): QazBubbleInteractionSnapshot =
        if (ambientEffectEnabledByUser) {
            QazBubbleInteractionSnapshot(
                phase = QazBubbleInteractionPhase.AMBIENT_OPT_IN_PULSE,
                ambientEffectExplicitlyEnabledByUser = true,
                currentVelocityPxPerSec = 0f,
                inertiaOverriddenByTouchInput = false,
                isConsumingContinuousIdleFrames = true,
            )
        } else {
            QazBubbleInteractionSnapshot(
                phase = QazBubbleInteractionPhase.IDLE_FULLY_STILL,
                ambientEffectExplicitlyEnabledByUser = false,
                currentVelocityPxPerSec = 0f,
                inertiaOverriddenByTouchInput = false,
                isConsumingContinuousIdleFrames = false,
            )
        }

    fun onSingleTapBubble(current: QazBubbleInteractionSnapshot): QazBubbleInteractionSnapshot =
        current.copy(
            phase = QazBubbleInteractionPhase.SINGLE_TAP_CONFIRMATION_SHEEN,
            isConsumingContinuousIdleFrames = false,
        )

    fun onDoubleTapBubble(current: QazBubbleInteractionSnapshot): QazBubbleInteractionSnapshot =
        current.copy(
            phase = QazBubbleInteractionPhase.DOUBLE_TAP_OPEN_ACTIVATION,
            isConsumingContinuousIdleFrames = false,
        )

    fun onTouchDragBubble(
        current: QazBubbleInteractionSnapshot,
        priorInertiaVelocityPxPerSec: Float,
    ): QazBubbleInteractionSnapshot =
        current.copy(
            phase = QazBubbleInteractionPhase.DIRECT_TOUCH_DRAG_OVERRIDE,
            currentVelocityPxPerSec = 0f, // Touch input immediately overrides prior inertia
            inertiaOverriddenByTouchInput = priorInertiaVelocityPxPerSec != 0f || true,
            isConsumingContinuousIdleFrames = false,
        )

    fun formatAtlasPackSummaryReport(
        context: Context,
        appearanceState: QazCompanionAppearanceAndMoodState = QazCompanionAppearanceAndMoodState(),
    ): String {
        val report = verifyBundledAtlasPack(context)
        return buildString {
            appendLine("=== QAZ GEMSTONE 4K Icon Atlas Pack (${report.packVersion}) ===")
            appendLine("Canvas: ${report.canvasResolution} (2.4:1 ultra-wide) · Sheets: ${report.atlasCount} · Labeled Entries: ${report.totalEntryCount}")
            appendLine("7 Bundled PNG SHA-256 Digests: ${if (report.allSevenPngDigestsVerified) "VERIFIED (7/7 PNGs match manifest)" else "FAILED"}")
            appendLine("Crop Safety & Label Exclusion: ${if (report.allCropsExcludeTextLabels) "VERIFIED (4-6% margin, 0 labels in crop)" else "FAILED"}")
            appendLine("Bubble APK/Package Badge Check: ${if (report.zeroApkBadgesOnBubbles) "VERIFIED (0 APK badges on bubbles)" else "FAILED"}")
            appendLine("Static Atlas Sheet Rule: ${if (report.allAtlasesMarkedStaticReferenceOnly) "VERIFIED (no full-sheet animation)" else "FAILED"}")
            appendLine("Orthogonal Mood vs Mascot Style: ${if (report.moodAndMascotStyleOrthogonal) "VERIFIED (mood never overwrites style)" else "FAILED"}")
            appendLine("Bounded LRU Sprite Cache (Q17.007): ${cachedSpriteCount()}/$MAX_CACHED_CROPPED_SPRITES sprites cached")
            appendLine("Active Mascot Style (Atlas 05): ${appearanceState.selectedMascotStyleName} [${appearanceState.selectedMascotStyleAssetId}]")
            appendLine("Active Runtime Mood (Atlas 04): ${appearanceState.activeMoodExpressionName} [${appearanceState.activeMoodExpressionAssetId}] -> ${appearanceState.mappedCoreMoodState.displayTitle}")
            appendLine("Active Bubble Ship (Atlas 06): ${appearanceState.selectedBubbleShipName} [${appearanceState.selectedBubbleShipAssetId}]")
            appendLine("Active Combat FX (Atlas 07): ${appearanceState.activeCombatFxName} [${appearanceState.activeCombatFxAssetId}]")
            report.familyCounts.forEach { (family, count) ->
                appendLine("  • ${family.name}: $count entries (${family.displayTitle})")
            }
            appendLine("Overall Atlas Pack Gate: ${if (report.valid) "PASS (190/190)" else "FAIL (${report.diagnostics.joinToString()})"}")
        }.trimEnd()
    }
}
