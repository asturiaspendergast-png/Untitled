package com.example.qaz.engines

import android.content.Context
import com.example.qaz.contracts.QazAvatarActivityState
import com.example.qaz.contracts.QazAvatarBakeoffAuditReport
import com.example.qaz.contracts.QazAvatarRenderMode
import com.example.qaz.contracts.QazAvatarRigContract
import com.example.qaz.contracts.QazAvatarStateFrame
import com.example.qaz.contracts.QazPersonaId

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 7 (`RV2.07`, P1):
 * Avatar Renderer Asset Recovery, 39-Bone `AvatarRigContract` v1.0.0 & Godot vs Filament Bake-Off.
 */
data class QazRv2Phase7AvatarReport(
    val status: String,
    val apkGlbAssetsFound: Int,
    val apkGodotAssetsFound: Int,
    val bakeoffReport: QazAvatarBakeoffAuditReport,
    val samplePixelFallbackFrame: QazAvatarStateFrame,
    val allPassed: Boolean,
    val durationMicros: Long,
)

object QazRemasterV2Phase7AvatarBakeoffEngine {

    const val PHASE_7_DOC_PATH: String = "docs/remaster_v2/PHASE_07_AVATAR_RECOVERY_AND_BAKEOFF_REPORT.md"

    fun runPhase7Audit(context: Context? = null): QazRv2Phase7AvatarReport {
        val started = System.nanoTime()
        var apkGlb = 0
        var apkGodot = 0

        if (context != null) {
            runCatching {
                val rootAssets = context.assets.list("").orEmpty()
                rootAssets.forEach { entry ->
                    val lower = entry.lowercase()
                    if (lower.endsWith(".glb") || lower.endsWith(".gltf")) apkGlb++
                    if (lower.endsWith(".gd") || lower.endsWith(".tscn") || lower == "project.godot") apkGodot++
                }
            }
        }

        val bakeoff = QazAvatarRigContract.runPhase7BakeoffAudit(
            discoveredGlbCount = apkGlb,
            discoveredGodotFilesCount = apkGodot,
        )

        val fallbackFrame = QazAvatarRigContract.buildStateFrame(
            personaId = QazPersonaId.VERA_BISHOP,
            requestedMode = QazAvatarRenderMode.MOBILE_3D,
            activityState = QazAvatarActivityState.SPEAKING,
            externalGlbAvailable = apkGlb > 0,
            lowMemoryMode = false,
            viseme = "AA",
        )

        val fallbackOk = (apkGlb == 0 && fallbackFrame.activeMode == QazAvatarRenderMode.PIXEL_COMPANION) ||
            (apkGlb > 0 && fallbackFrame.activeMode == QazAvatarRenderMode.MOBILE_3D)
        val allOk = bakeoff.allPassed && fallbackOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazRv2Phase7AvatarReport(
            status = if (allOk) {
                "PASS (RV2.07 AVATAR RIG CONTRACT v1.0.0, PIXEL FALLBACK & HONEST BAKE-OFF GATE VERIFIED)"
            } else {
                "FAIL (RV2.07 AVATAR AUDIT FAILED)"
            },
            apkGlbAssetsFound = apkGlb,
            apkGodotAssetsFound = apkGodot,
            bakeoffReport = bakeoff,
            samplePixelFallbackFrame = fallbackFrame,
            allPassed = allOk,
            durationMicros = micros,
        )
    }

    fun formatRigAndFacsSummary(report: QazRv2Phase7AvatarReport): String = buildString {
        val b = report.bakeoffReport
        appendLine("=== AVATAR RIG CONTRACT v${b.contractVersion} (39 BONES / 7 CHANNELS / 17 FACS AUs) ===")
        appendLine("Skeleton  : ${b.canonicalBoneCount} bones (parentGraph=${b.skeletonParentGraphValid} | bindZeroDrift=${b.bindPoseZeroDriftOk} | jointClamp=${b.jointClampLimitsOk})")
        appendLine("CoordConv : Z-up <-> Y-up roundTrip=${b.coordinateConversionRoundTripOk} | GLB Magic Validator=${b.glbBinaryValidatorOk}")
        appendLine("Channels  : ${QazAvatarRigContract.FACIAL_CHANNELS.joinToString(", ")}")
        appendLine("Visemes   : ${QazAvatarRigContract.VISEME_MAP.keys.joinToString(", ")} (${b.visemeCount} states)")
        appendLine("KnownRig  : ${b.knownAssetDefectsDisclosed.first()}")
        append("Aliases   : root->Root, pelvis->Hips, spine_03->Chest, head->Head, jaw->Jaw, eye_l/r->LeftEye/RightEye")
    }

    fun formatBakeoffSummary(report: QazRv2Phase7AvatarReport): String = buildString {
        val b = report.bakeoffReport
        appendLine("=== GODOT 4.x vs GOOGLE FILAMENT RENDERER BAKE-OFF GATE (RV2.07) ===")
        appendLine("Decision  : ${b.rendererDecisionGate}")
        b.rendererAssessments.forEach { a ->
            appendLine("  • ${a.candidate.displayName}")
            appendLine("    Status=${a.status} | glTF2=${a.supportsGltf2Glb} | realFrameCaptured=${a.realFrameCaptured}")
            appendLine("    Note  =${a.measuredNotes}")
        }
        append("Rule      : Never ship dual heavy 3D engines permanently; Pixel Companion fallback active across Android/Win11/Linux.")
    }

    fun formatAssetRecoverySummary(report: QazRv2Phase7AvatarReport): String = buildString {
        val b = report.bakeoffReport
        appendLine("=== EXTERNAL AVATAR ASSET RECOVERY MANIFEST (${b.externalAssetsRecoveredCount}/${b.requiredExternalAssets.size} RECOVERED) ===")
        b.requiredExternalAssets.forEach { asset ->
            val tag = if (asset.presentOnDisk) "FOUND" else "MISSING"
            appendLine("  [$tag] ${asset.assetId} -> ${asset.relativePathHint}")
            appendLine("         ${asset.provenanceNote}")
        }
        append("Honesty   : 0 Godot (.gd/.tscn/project.godot) and 0 .glb files fabricated; renderer selection awaits genuine external recovery.")
    }

    fun formatCliReport(
        report: QazRv2Phase7AvatarReport,
        includeRig: Boolean = false,
        includeBakeoff: Boolean = false,
        includeAssets: Boolean = false,
    ): String = buildString {
        val b = report.bakeoffReport
        appendLine("=== QAZ GEMSTONE REMASTER v2.0 — PHASE 7 AVATAR RECOVERY & BAKE-OFF (RV2.07) ===")
        appendLine("Status   : ${report.status}")
        appendLine(
            "Rig/Face : ${b.canonicalBoneCount} bones | ${b.facialChannelCount} channels | ${b.facsActionUnitCount} FACS AUs | " +
                "${b.visemeCount} visemes | Z->Y=${b.coordinateConversionRoundTripOk} | GLBCheck=${b.glbBinaryValidatorOk}"
        )
        appendLine(
            "Fallback : mode=${report.samplePixelFallbackFrame.activeMode.label} | lowMemSafe=${b.lowMemoryPreservesPersonaState} | " +
                "thermalVfxSafe=${b.thermalPauseAndVfxReadabilityOk} | apkAssets(glb=${report.apkGlbAssetsFound}, godot=${report.apkGodotAssetsFound}) (${report.durationMicros}us)"
        )
        appendLine("Gate     : ${b.rendererDecisionGate}")
        if (includeRig) {
            appendLine()
            appendLine(formatRigAndFacsSummary(report))
        }
        if (includeBakeoff) {
            appendLine()
            appendLine(formatBakeoffSummary(report))
        }
        if (includeAssets) {
            appendLine()
            appendLine(formatAssetRecoverySummary(report))
        }
        append("Docs     : $PHASE_7_DOC_PATH · Next -> RV2.08 (UI/UX Remaster — QAZ Neural Cyberdeck)")
    }.trimEnd()
}
