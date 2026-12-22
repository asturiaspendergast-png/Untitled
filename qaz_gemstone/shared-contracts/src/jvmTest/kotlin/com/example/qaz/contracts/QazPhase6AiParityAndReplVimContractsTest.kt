package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazPhase6AiParityAndReplVimContractsTest {

    @Test
    fun phase6AiParityMatrixCoversPrimaryAndSeparateArm64LanesHonestly() {
        val report = QazLocalAiParityCatalog.runPhase6ParityAudit(
            androidLlamaJniLoaded = false,
            desktopLlamaNativePresent = false,
            desktopOnnxAvailable = false,
        )
        assertTrue(report.allPassed)
        assertTrue(report.primaryLanesCovered)
        assertTrue(report.separateArm64DesktopLanesVerified)
        assertTrue(report.unsupportedAcceleratorsExplicitlyLabelled)
        assertTrue(report.unresolvedHashBlockedProperly)
        assertTrue(report.formatInterchangeabilityBlocked)
        assertTrue(report.optionalCloudZeroKeyVerified)
        assertTrue(report.benchmarkHonestyVerified)
        assertFalse(report.cloudPolicy.enabledByDefault)
        assertFalse(report.cloudPolicy.mandatoryApiKeyRequired)
    }

    @Test
    fun binaryHeaderValidatorsVerifyGgufTfliteAndOnnxMagicBytes() {
        assertTrue(QazLocalAiParityCatalog.verifyBinaryHeaderSignature(QazAiModelFormat.GGUF, "GGUF\u0003\u0000\u0000\u0000".encodeToByteArray()))
        assertFalse(QazLocalAiParityCatalog.verifyBinaryHeaderSignature(QazAiModelFormat.GGUF, "NOT_GGUF".encodeToByteArray()))

        val tfl3 = byteArrayOf(0x18, 0x00, 0x00, 0x00, 'T'.code.toByte(), 'F'.code.toByte(), 'L'.code.toByte(), '3'.code.toByte())
        assertTrue(QazLocalAiParityCatalog.verifyBinaryHeaderSignature(QazAiModelFormat.TFLITE, tfl3))
        assertFalse(QazLocalAiParityCatalog.verifyBinaryHeaderSignature(QazAiModelFormat.TFLITE, "BAD_TFL!".encodeToByteArray()))

        val onnxHeader = byteArrayOf(0x08, 0x09, 0x12, 0x03)
        assertTrue(QazLocalAiParityCatalog.verifyBinaryHeaderSignature(QazAiModelFormat.ONNX, onnxHeader))
        assertFalse(QazLocalAiParityCatalog.verifyBinaryHeaderSignature(QazAiModelFormat.ONNX, byteArrayOf(0x00, 0x00)))
    }

    @Test
    fun portableVimRequirementsAuditPassesAllSixContracts() {
        val checks = QazPortableVimCore.runPortableVimRequirementsAudit()
        assertEquals(6, checks.size)
        assertTrue("All 6 Vim requirements must pass: $checks", checks.all { it.passed })
    }
}
