package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazPythonRuntimeContractsTest {

    @Test
    fun strictRouterBlocksSilentFallbackToSafeScriptSubset() {
        val unavailable = QazPythonRuntimeRouter.evaluateDispatch(
            requestedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
            cpythonAvailable = false,
        )
        assertFalse(unavailable.allowedToExecute)
        assertTrue(unavailable.silentFallbackBlocked)
        assertEquals(QazPythonRuntimeMode.UNAVAILABLE, unavailable.selectedMode)

        val importFail = QazPythonRuntimeRouter.evaluateDispatch(
            requestedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
            cpythonAvailable = true,
            cpythonImportError = "ModuleNotFoundError: No module named 'numpy'",
        )
        assertFalse(importFail.allowedToExecute)
        assertTrue(importFail.silentFallbackBlocked)
        assertEquals(QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED, importFail.selectedMode)

        val explicitSubset = QazPythonRuntimeRouter.evaluateDispatch(
            requestedMode = QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET,
            cpythonAvailable = false,
        )
        assertTrue(explicitSubset.allowedToExecute)
        assertFalse(explicitSubset.silentFallbackBlocked)
        assertEquals(QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET, explicitSubset.selectedMode)
    }

    @Test
    fun scientificPackageMatrixHonorsAndroidLiteRtAndWindowsWsl2Rules() {
        val matrix = QazPythonBaselineCatalog.SCIENTIFIC_PACKAGE_MATRIX
        assertEquals(11, matrix.size)

        val tf = matrix.first { it.packageName == "tensorflow" }
        assertEquals(QazPythonPackageSupportState.INFERENCE_ADAPTER_ONLY, tf.androidState)
        assertTrue(tf.androidNote.contains("LiteRT"))
        assertTrue(tf.windows11Note.contains("WSL2"))

        val torch = matrix.first { it.packageName == "torch" }
        assertEquals(QazPythonPackageSupportState.NOT_SUPPORTED_ON_DEVICE, torch.androidState)

        // Ensure trust boundaries never mislabel logical tiers as OS VMs
        assertTrue(QazPythonTrustBoundary.entries.none { it.isOsVmIsolation })
    }

    @Test
    fun pyprojectManifestRendersBaseline312AndNoSilentFallbackFlag() {
        val toml = QazPythonBaselineCatalog.defaultPyproject("qaz-demo").renderToml()
        assertTrue(toml.contains("requires-python = \">=3.12,<3.13\""))
        assertTrue(toml.contains("silent_subset_fallback = false"))
        assertTrue(toml.contains("numpy>=1.26,<2.2"))
    }
}
