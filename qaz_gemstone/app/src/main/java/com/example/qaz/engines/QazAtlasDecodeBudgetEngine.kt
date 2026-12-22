package com.example.qaz.engines

import android.content.Context
import com.example.qaz.modular.QazIconAtlasPackCoordinator

data class QazAtlasDecodeBudgetPlan(
    val thermalSeverity: QazThermalSeverityLevel,
    val maxCachedSprites: Int,
    val sampleSizeDivisor: Int,
    val estimatedCacheKb: Int,
)

data class QazAtlasDecodeAuditReport(
    val schemaVersion: String,
    val atlasCount: Int,
    val totalEntryCount: Int,
    val cropsExcludeLabelsVerified: Boolean,
    val zeroApkBadgesVerified: Boolean,
    val staticSheetsOnlyVerified: Boolean,
    val cacheTrimVerified: Boolean,
    val thermalBudgetMonotonic: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0501–QE.0510 [atlas_decode]: 7-Sheet 4K Icon Atlas Sub-Region Decoding & Cache Budget Engine.
 *
 * Verifies the bundled 7-sheet / 190-sprite 4K Icon Atlas manifest & CSV crop index, validates
 * label-excluding crop safety margins, enforces bounded LRU sprite caching, and scales budgets thermally.
 */
object QazAtlasDecodeBudgetEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-atlas-decode-v1"
    private const val AVG_CROPPED_SPRITE_KB = 96

    fun computeCacheBudget(
        severity: QazThermalSeverityLevel,
        batterySaverActive: Boolean = false,
    ): QazAtlasDecodeBudgetPlan {
        val baseSprites = when (severity) {
            QazThermalSeverityLevel.NOMINAL -> QazIconAtlasPackCoordinator.MAX_CACHED_CROPPED_SPRITES
            QazThermalSeverityLevel.MODERATE -> 32
            QazThermalSeverityLevel.SEVERE -> 16
            QazThermalSeverityLevel.CRITICAL -> 8
        }
        val cappedSprites = if (batterySaverActive) (baseSprites / 2).coerceAtLeast(8) else baseSprites
        val sampleDivisor = when {
            severity == QazThermalSeverityLevel.CRITICAL || batterySaverActive -> 2
            else -> 1
        }
        return QazAtlasDecodeBudgetPlan(
            thermalSeverity = severity,
            maxCachedSprites = cappedSprites,
            sampleSizeDivisor = sampleDivisor,
            estimatedCacheKb = cappedSprites * AVG_CROPPED_SPRITE_KB / sampleDivisor,
        )
    }

    fun validateSubRegionRect(
        sheetWidthPx: Int,
        sheetHeightPx: Int,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ): Boolean {
        if (sheetWidthPx <= 0 || sheetHeightPx <= 0) return false
        if (left < 0 || top < 0 || right > sheetWidthPx || bottom > sheetHeightPx) return false
        return (right - left) >= 16 && (bottom - top) >= 16
    }

    fun runAtlasDecodeAudit(context: Context): QazAtlasDecodeAuditReport {
        val started = System.nanoTime()
        val pack = QazIconAtlasPackCoordinator.verifyBundledAtlasPack(context)

        QazIconAtlasPackCoordinator.clearCroppedSpriteCache()
        val cacheAfterTrim = QazIconAtlasPackCoordinator.cachedSpriteCount()
        val cacheTrimOk = cacheAfterTrim == 0

        val nominal = computeCacheBudget(QazThermalSeverityLevel.NOMINAL, false)
        val severe = computeCacheBudget(QazThermalSeverityLevel.SEVERE, false)
        val critical = computeCacheBudget(QazThermalSeverityLevel.CRITICAL, true)
        val thermalMonotonic = nominal.maxCachedSprites > severe.maxCachedSprites &&
            severe.maxCachedSprites > critical.maxCachedSprites &&
            nominal.estimatedCacheKb > critical.estimatedCacheKb

        val rectOk = validateSubRegionRect(3840, 2160, 120, 120, 440, 440) &&
            !validateSubRegionRect(3840, 2160, -10, 0, 100, 100) &&
            !validateSubRegionRect(3840, 2160, 3800, 0, 4000, 300)

        val passed = pack.valid &&
            pack.atlasCount == QazIconAtlasPackCoordinator.EXPECTED_ATLAS_COUNT &&
            pack.totalEntryCount == QazIconAtlasPackCoordinator.EXPECTED_TOTAL_ENTRIES &&
            pack.allCropsExcludeTextLabels &&
            pack.zeroApkBadgesOnBubbles &&
            pack.allAtlasesMarkedStaticReferenceOnly &&
            cacheTrimOk &&
            thermalMonotonic &&
            rectOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazAtlasDecodeAuditReport(
            schemaVersion = SCHEMA_VERSION,
            atlasCount = pack.atlasCount,
            totalEntryCount = pack.totalEntryCount,
            cropsExcludeLabelsVerified = pack.allCropsExcludeTextLabels,
            zeroApkBadgesVerified = pack.zeroApkBadgesOnBubbles,
            staticSheetsOnlyVerified = pack.allAtlasesMarkedStaticReferenceOnly,
            cacheTrimVerified = cacheTrimOk,
            thermalBudgetMonotonic = thermalMonotonic,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazAtlasDecodeAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0501–QE.0510) — 4K ICON ATLAS DECODE & CACHE ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (7-SHEET / 190-SPRITE ATLAS VERIFIED)" else "FAIL"}")
        appendLine("Pack      : atlases=${report.atlasCount}/7 · entries=${report.totalEntryCount}/190 · labelFreeCrops=${report.cropsExcludeLabelsVerified}")
        appendLine("Policy    : zeroApkBadges=${report.zeroApkBadgesVerified} · staticOnly=${report.staticSheetsOnlyVerified} · cacheTrim=${report.cacheTrimVerified} · thermalScale=${report.thermalBudgetMonotonic}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-atlasdec [audit|trim]")
    }
}
