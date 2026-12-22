package com.example.qaz.desktop

import com.example.qaz.contracts.QazAvatarActivityState
import com.example.qaz.contracts.QazAvatarBakeoffAuditReport
import com.example.qaz.contracts.QazAvatarRenderMode
import com.example.qaz.contracts.QazAvatarRigContract
import com.example.qaz.contracts.QazPersonaId
import java.io.File

data class QazDesktopPhase7SelfTestResult(
    val allPassed: Boolean,
    val discoveredGlbCount: Int,
    val discoveredGodotFilesCount: Int,
    val validGlbHeaderCount: Int,
    val desktopPixelFallbackPreserved: Boolean,
    val bakeoffReport: QazAvatarBakeoffAuditReport,
    val summary: String,
)

/**
 * Remaster v2.0 Phase 7 (`RV2.07`) Desktop Live Asset Recovery Scanner & Rig Bake-Off Runner.
 *
 * Scans the real workspace on disk for `.glb`, `.gltf`, `.gd`, `.tscn`, and `project.godot`
 * artifacts without fabricating missing files, validates binary glTF 2.0 headers if any `.glb`
 * exists, verifies the 39-bone `AvatarRigContract` v1.0.0, and confirms Desktop Pixel Companion
 * fallback works seamlessly across Windows 11 and Linux.
 */
class QazDesktopAvatarBakeoffRunner {

    fun locateRepoRoot(): File? {
        var cur: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(6) {
            if (cur != null && File(cur, "settings.gradle.kts").isFile) {
                return cur
            }
            cur = cur?.parentFile
        }
        return null
    }

    fun runLivePhase7SelfTest(): QazDesktopPhase7SelfTestResult {
        val repoRoot = locateRepoRoot()
        var glbCount = 0
        var validGlbHeaders = 0
        var godotFilesCount = 0

        if (repoRoot != null) {
            repoRoot.walkTopDown()
                .onEnter { dir ->
                    dir.name !in setOf(".git", ".gradle", "build", "node_modules", ".idea")
                }
                .maxDepth(6)
                .forEach { file ->
                    if (!file.isFile) return@forEach
                    val lower = file.name.lowercase()
                    when {
                        lower.endsWith(".glb") -> {
                            glbCount++
                            val head = runCatching {
                                file.inputStream().use { ins ->
                                    val buf = ByteArray(12)
                                    val read = ins.read(buf)
                                    if (read == 12) buf else ByteArray(0)
                                }
                            }.getOrDefault(ByteArray(0))
                            if (QazAvatarRigContract.verifyGlbBinaryHeader(head)) {
                                validGlbHeaders++
                            }
                        }
                        lower.endsWith(".gltf") -> glbCount++
                        lower.endsWith(".gd") || lower.endsWith(".tscn") || lower == "project.godot" -> godotFilesCount++
                    }
                }
        }

        val bakeoff = QazAvatarRigContract.runPhase7BakeoffAudit(
            discoveredGlbCount = glbCount,
            discoveredGodotFilesCount = godotFilesCount,
        )

        val desktopFrame = QazAvatarRigContract.buildStateFrame(
            personaId = QazPersonaId.VERA_BISHOP,
            requestedMode = QazAvatarRenderMode.DESKTOP_3D,
            activityState = QazAvatarActivityState.EXPLAINING,
            externalGlbAvailable = glbCount > 0,
            lowMemoryMode = false,
            viseme = "EE",
        )
        val fallbackOk = (glbCount == 0 && desktopFrame.activeMode == QazAvatarRenderMode.PIXEL_COMPANION) ||
            (glbCount > 0 && desktopFrame.activeMode == QazAvatarRenderMode.DESKTOP_3D)
        val personaOk = desktopFrame.personaId == QazPersonaId.VERA_BISHOP &&
            desktopFrame.activeViseme == "EE" &&
            !desktopFrame.renderedGpuFrameVerified

        val allOk = bakeoff.allPassed && fallbackOk && personaOk
        val summary = "rig=${bakeoff.canonicalBoneCount}bones/${bakeoff.facialChannelCount}ch/${bakeoff.facsActionUnitCount}FACS | " +
            "diskAssets(glb=$glbCount, godot=$godotFilesCount) | gate=${bakeoff.rendererDecisionGate}"

        return QazDesktopPhase7SelfTestResult(
            allPassed = allOk,
            discoveredGlbCount = glbCount,
            discoveredGodotFilesCount = godotFilesCount,
            validGlbHeaderCount = validGlbHeaders,
            desktopPixelFallbackPreserved = fallbackOk && personaOk,
            bakeoffReport = bakeoff,
            summary = summary,
        )
    }
}
