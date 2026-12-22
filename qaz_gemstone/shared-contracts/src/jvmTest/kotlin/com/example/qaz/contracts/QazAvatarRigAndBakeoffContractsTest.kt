package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazAvatarRigAndBakeoffContractsTest {

    @Test
    fun canonical39BoneRigAndBakeoffAuditPassWithHonestMissingAssetDisclosure() {
        val report = QazAvatarRigContract.runPhase7BakeoffAudit(
            discoveredGlbCount = 0,
            discoveredGodotFilesCount = 0,
        )
        assertTrue(report.allPassed)
        assertEquals(39, report.canonicalBoneCount)
        assertEquals(7, report.facialChannelCount)
        assertEquals(17, report.facsActionUnitCount)
        assertEquals(10, report.visemeCount)
        assertTrue(report.skeletonParentGraphValid)
        assertTrue(report.coordinateConversionRoundTripOk)
        assertTrue(report.jointClampLimitsOk)
        assertTrue(report.bindPoseZeroDriftOk)
        assertTrue(report.glbBinaryValidatorOk)
        assertTrue(report.lowMemoryPreservesPersonaState)
        assertTrue(report.thermalPauseAndVfxReadabilityOk)
        assertEquals(0, report.externalAssetsRecoveredCount)
        assertTrue(report.rendererDecisionGate.contains("PENDING_EXTERNAL_ASSET_RECOVERY"))
        assertTrue(report.rendererAssessments.none { it.realFrameCaptured })
    }

    @Test
    fun avatarStateFrameDegradesToPixelFallbackWithoutLosingPersonaOrViseme() {
        val frame = QazAvatarRigContract.buildStateFrame(
            personaId = QazPersonaId.VERA_BISHOP,
            requestedMode = QazAvatarRenderMode.DESKTOP_3D,
            activityState = QazAvatarActivityState.SPEAKING,
            externalGlbAvailable = false,
            lowMemoryMode = false,
            viseme = "OH",
        )
        assertEquals(QazAvatarRenderMode.PIXEL_COMPANION, frame.activeMode)
        assertEquals(QazPersonaId.VERA_BISHOP, frame.personaId)
        assertEquals("OH", frame.activeViseme)
        assertEquals(0.72f, frame.facialChannels["jaw_open"])
        assertFalse(frame.renderedGpuFrameVerified)
    }
}
