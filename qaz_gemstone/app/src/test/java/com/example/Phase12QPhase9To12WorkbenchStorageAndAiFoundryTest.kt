package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.contracts.QazDeterministicTerminalSessionController
import com.example.qaz.contracts.QazLanguageToolchainCatalog
import com.example.qaz.contracts.QazPlatformSurfaceId
import com.example.qaz.contracts.QazRedactedSessionExporter
import com.example.qaz.contracts.QazTerminalCapabilityRegistry
import com.example.qaz.contracts.QazTerminalSessionLifecycleState
import com.example.qaz.contracts.QazTerminalSignal
import com.example.qaz.contracts.QazToolchainAvailabilityStatus
import com.example.qaz.contracts.QazVtAnsiTerminalParser
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.QazDeterministicGgufSessionController
import com.example.qaz.modular.QazFileOperationCapabilityGuard
import com.example.qaz.modular.QazFoundryModelState
import com.example.qaz.modular.QazGgufRuntimeConfig
import com.example.qaz.modular.QazGovernedPluginDescriptor
import com.example.qaz.modular.QazInferenceExecutionMode
import com.example.qaz.modular.QazLazyDirectoryPager
import com.example.qaz.modular.QazModelFoundryLifecycleVerifier
import com.example.qaz.modular.QazPluginExecutionBudget
import com.example.qaz.modular.QazPluginGovernanceEngine
import com.example.qaz.modular.QazPluginRuntimeLifecycleState
import com.example.qaz.modular.QazPluginTrustVerificationStatus
import com.example.qaz.modular.QazStorageOperationCapability
import com.example.qaz.modular.QazTierIsolationThreatModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Phase12QPhase9To12WorkbenchStorageAndAiFoundryTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun q9_portableTerminalSession_vtAnsiParser_safeDirSwitch_toolchainProbe_andSecretRedaction() {
        // 1. Q9.001, Q9.007, Q9.013: Portable TerminalSession lifecycle & safe working-directory switching
        val session = QazDeterministicTerminalSessionController(
            sessionId = "pty_q9_test",
            workspaceTierRoot = "/workspace/tier_2_terminal",
            initialColumns = 80,
            initialRows = 24,
        )
        assertTrue(session.start().isSuccess)
        assertEquals(QazTerminalSessionLifecycleState.RUNNING, session.state)
        assertEquals(1, session.activeChildProcessCount)

        // Resize & background/foreground lifecycle
        assertEquals(120 to 40, session.resize(120, 40).getOrNull())
        session.onAppBackgrounded()
        assertEquals(QazTerminalSessionLifecycleState.BACKGROUND_QUIESCED, session.state)
        session.onAppForegrounded()
        assertEquals(QazTerminalSessionLifecycleState.RUNNING, session.state)

        // Safe working-directory switch with spaces & Unicode (passes) vs shell injection / traversal (blocked)
        val validUnicodeDir = session.switchWorkingDirectorySafely("projects/QAZ Notes α/src")
        assertTrue(validUnicodeDir.isSuccess)
        assertEquals("/workspace/tier_2_terminal/projects/QAZ Notes α/src", session.workingDirectory)

        val metacharBlocked = session.switchWorkingDirectorySafely("notes; rm -rf /")
        assertTrue(metacharBlocked.isFailure)

        val traversalBlocked = session.switchWorkingDirectorySafely("../../../../etc")
        assertTrue(traversalBlocked.isFailure)

        // Deterministic close leaves zero orphaned child processes
        assertTrue(session.cancelAndClose())
        assertEquals(0, session.activeChildProcessCount)
        assertEquals(QazTerminalSessionLifecycleState.CANCELLED_AND_CLOSED, session.state)

        // 2. Q9.004 & Q9.005: Capability registry blocks cross-OS silent fallback
        assertTrue(
            QazTerminalCapabilityRegistry.verifyCommandOnSurface(
                "qaz-doctor",
                QazPlatformSurfaceId.WEB_BROWSER_PWA,
            ).isSuccess
        )
        assertTrue(
            QazTerminalCapabilityRegistry.verifyCommandOnSurface(
                "pwsh",
                QazPlatformSurfaceId.ANDROID_HANDHELD,
            ).isFailure
        )
        assertTrue(
            QazTerminalCapabilityRegistry.verifyCommandOnSurface(
                "sh",
                QazPlatformSurfaceId.WEB_BROWSER_PWA,
            ).isFailure
        )

        // 3. Q9.006: Golden VT/ANSI fixtures (SGR color/bold, cursor move, alternate screen ?1049h, malformed CSI, wrapping)
        val goldenVtInput = "\u001B[?1049h\u001B[1;32mQAZ_GEMSTONE_READY\u001B[5;10H\u001B[999"
        val parsedVt = QazVtAnsiTerminalParser.parseAndWrap(goldenVtInput, maxColumns = 10)
        assertEquals("QAZ_GEMSTONE_READY", parsedVt.visibleText)
        assertEquals(listOf("QAZ_GEMSTO", "NE_READY"), parsedVt.wrappedLines)
        assertEquals(32, parsedVt.activeForegroundAnsiCode)
        assertTrue(parsedVt.isBold)
        assertTrue(parsedVt.isAlternateScreenActive)
        assertEquals(5, parsedVt.cursorRow)
        assertEquals(10, parsedVt.cursorCol)
        assertEquals(1, parsedVt.malformedEscapeCount)

        // 4. Q9.008, Q9.011: Honest Python subset disclosure & compiler availability discovery
        val androidTools = QazLanguageToolchainCatalog.inspectToolchains(
            surface = QazPlatformSurfaceId.ANDROID_HANDHELD,
            discoveredHostBinaries = emptySet(),
        )
        val pythonSubset = androidTools.first { it.languageId == "python_qaz_subset" }
        assertEquals(QazToolchainAvailabilityStatus.BUNDLED_COMPATIBLE_SUBSET, pythonSubset.status)
        assertTrue(pythonSubset.grammarAndStdlibDisclosure.contains("Python-compatible subset"))
        val cpythonNative = androidTools.first { it.languageId == "cpython_native" }
        assertEquals(QazToolchainAvailabilityStatus.MISSING_NOT_BUNDLED, cpythonNative.status)

        // 5. Q9.014: Session output export with secret redaction
        val rawTranscript = listOf(
            "export GEMINI_API_KEY=AIzaSyDummyKey12345678901234567890",
            "curl -H 'Authorization: Bearer sk-live-secret-token-1234567890abcdef'",
            "echo 'Normal workspace log line'",
        )
        val redacted = QazRedactedSessionExporter.exportRedactedTranscript(rawTranscript)
        assertFalse(redacted.contains("AIzaSyDummyKey"))
        assertFalse(redacted.contains("sk-live-secret-token"))
        assertTrue(redacted.contains("[REDACTED_SECRET]") || redacted.contains("[REDACTED_TOKEN]"))
        assertTrue(redacted.contains("Normal workspace log line"))

        // Verify zero Android imports in QazQ9TerminalWorkbenchContracts.kt (Q3.014)
        val q9File = listOf(
            File("shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazQ9TerminalWorkbenchContracts.kt"),
            File("../shared-contracts/src/commonMain/kotlin/com/example/qaz/contracts/QazQ9TerminalWorkbenchContracts.kt"),
            File("app/src/main/java/com/example/qaz/contracts/QazQ9TerminalWorkbenchContracts.kt"),
            File("../app/src/main/java/com/example/qaz/contracts/QazQ9TerminalWorkbenchContracts.kt"),
        ).first { it.isFile }
        val forbiddenImports = q9File.readLines().filter {
            val t = it.trim()
            t.startsWith("import android.") || t.startsWith("import androidx.")
        }
        assertTrue(forbiddenImports.isEmpty())
    }

    @Test
    fun q10_tierThreatModel_operationCapabilities_lazy5000DirPaging_andPluginGovernance() {
        // 1. Q10.001: Threat model distinguishes L1-L4 app path policy from OS sandbox/kernel enforcement
        val specs = QazTierIsolationThreatModel.specifications()
        assertEquals(4, specs.size)
        assertTrue(specs.first().honestMarketingBoundary.contains("NOT a separate Linux kernel namespace"))

        // 2. Q10.005, Q10.007, Q10.013: Operation-boundary capability checks
        val previewPythonBlocked = QazFileOperationCapabilityGuard.evaluateOperation(
            tier = IsolationTier.TIER_4_PYTHON_STORAGE,
            capability = QazStorageOperationCapability.EXECUTE_PYTHON_EXPLICIT,
            relativePath = "scripts/demo.py",
            isExplicitUserConfirmation = false,
            isPreviewOrSelectionEvent = true,
        )
        assertFalse("Preview/selection must never execute Python (Q10.005)", previewPythonBlocked.allowed)

        val explicitPythonAllowed = QazFileOperationCapabilityGuard.evaluateOperation(
            tier = IsolationTier.TIER_4_PYTHON_STORAGE,
            capability = QazStorageOperationCapability.EXECUTE_PYTHON_EXPLICIT,
            relativePath = "scripts/demo.py",
            isExplicitUserConfirmation = true,
            isPreviewOrSelectionEvent = false,
        )
        assertTrue(explicitPythonAllowed.allowed)

        val tier1WriteBlocked = QazFileOperationCapabilityGuard.evaluateOperation(
            tier = IsolationTier.TIER_1_SANDBOX_ROOT,
            capability = QazStorageOperationCapability.WRITE,
            relativePath = "config.json",
            allowTier1Override = false,
        )
        assertFalse(tier1WriteBlocked.allowed)

        val dclWriteBlocked = QazFileOperationCapabilityGuard.evaluateOperation(
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            capability = QazStorageOperationCapability.WRITE,
            relativePath = "plugins/payload.dex",
        )
        assertFalse("Writing .dex/.jar/.so into workspace must be blocked at operation boundary", dclWriteBlocked.allowed)

        // 3. Q10.006: Synthetic large directory (5,000 entries) lazy pagination & search without UI freeze
        val synthetic5000 = (1..5000).asSequence().map { idx ->
            FileEntry(
                name = "module_${idx.toString().padStart(4, '0')}.py",
                pathOrUri = "scripts/module_${idx.toString().padStart(4, '0')}.py",
                isDirectory = false,
                sizeBytes = 1024L,
                isSaf = false,
            )
        }
        val page0 = QazLazyDirectoryPager.pageAndFilterEntries(
            allEntriesInSingleDir = synthetic5000,
            pageIndex = 0,
            pageSize = 50,
        )
        assertEquals(50, page0.items.size)
        assertEquals(5000, page0.totalMatchingEntries)
        assertEquals(100, page0.totalPages)
        assertTrue(page0.hasNextPage)
        assertFalse(page0.hasPreviousPage)

        val searchPage = QazLazyDirectoryPager.pageAndFilterEntries(
            allEntriesInSingleDir = synthetic5000,
            pageIndex = 0,
            pageSize = 50,
            searchQuery = "module_499",
        )
        assertEquals(10, searchPage.totalMatchingEntries) // 4990..4999

        // 4. Q10.011, Q10.013, Q10.014, Q10.015: Plugin trust separation, DCL block, crash/timeout isolation, export/restore
        val validSha = "a".repeat(64)
        val unsignedDescriptor = QazGovernedPluginDescriptor(
            pluginId = "qaz.notes.formatter",
            displayName = "QAZ Notes Formatter",
            version = "1.0.0",
            entryArtifactPath = "plugins/notes_formatter.json",
            requestedCapabilities = setOf("workspace.read", "workspace.notes.format"),
            dependencies = emptyList(),
            startupBehavior = "ON_DEMAND",
            expectedManifestSha256 = validSha,
            actualManifestSha256 = validSha,
            trustedKeySignatureValid = false,
            persistedEnabled = true,
        )
        val trustUnsigned = QazPluginGovernanceEngine.verifyPluginTrustAndPolicy(unsignedDescriptor)
        assertEquals(QazPluginTrustVerificationStatus.MANIFEST_HASH_ONLY_UNSIGNED, trustUnsigned)
        assertFalse("Manifest hash match alone must never claim cryptographic signature verified (Q10.011)", trustUnsigned.isCryptographicallySignedByTrustedKey)

        val signedDescriptor = unsignedDescriptor.copy(trustedKeySignatureValid = true)
        assertEquals(
            QazPluginTrustVerificationStatus.CRYPTO_SIGNATURE_VERIFIED,
            QazPluginGovernanceEngine.verifyPluginTrustAndPolicy(signedDescriptor),
        )

        val dexPlugin = unsignedDescriptor.copy(entryArtifactPath = "plugins/malicious.dex")
        assertEquals(
            QazPluginTrustVerificationStatus.PROHIBITED_DYNAMIC_BINARY,
            QazPluginGovernanceEngine.verifyPluginTrustAndPolicy(dexPlugin),
        )

        val crashingOutcome = QazPluginGovernanceEngine.executeIsolatedPluginTask(unsignedDescriptor) {
            throw IllegalStateException("Simulated plugin failure")
        }
        assertFalse(crashingOutcome.succeeded)
        assertEquals(QazPluginRuntimeLifecycleState.ERROR, crashingOutcome.resultingState)
        assertTrue(crashingOutcome.shellRemainedResponsive)

        val timeoutOutcome = QazPluginGovernanceEngine.executeIsolatedPluginTask(
            descriptor = unsignedDescriptor,
            budget = QazPluginExecutionBudget(timeoutMs = 1000L),
            simulatedElapsedMs = 3500L,
        ) { "late" }
        assertFalse(timeoutOutcome.succeeded)
        assertEquals(QazPluginRuntimeLifecycleState.ERROR, timeoutOutcome.resultingState)

        val exportedJson = QazPluginGovernanceEngine.exportDeclarativeConfigAndBookmarksJson(
            plugins = listOf(unsignedDescriptor),
            bookmarks = listOf("tier_3_dev/projects/qaz", "tier_4_python/scripts"),
        )
        val restored = QazPluginGovernanceEngine.validateAndRestoreDeclarativeConfig(exportedJson)
        assertTrue(restored.isSuccess)
        assertEquals(listOf("qaz.notes.formatter"), restored.getOrNull()?.first)
    }

    @Test
    fun q11_and_q12_ggufRuntimeLifecycle_starterCatalogPins_atomicStagingPromotion_andModelTemplates() {
        val ctx = appContext()

        // 1. Q11.001, Q11.005–Q11.013: Role map & deterministic GGUF load/generate/cancel/unload lifecycle
        val roles = QazModelFoundryLifecycleVerifier.architectureRoleMap()
        assertEquals(3, roles.size)
        assertTrue(roles.first { it.componentName.contains("OfflineModelInspector") }.executionMode == QazInferenceExecutionMode.UNAVAILABLE_OFFLINE_INSPECTOR_ONLY)

        val controller = QazDeterministicGgufSessionController(
            availableDeviceRamMb = 3072L,
            is64BitAbi = true,
            nativeJniAvailable = true,
        )
        // Repeat load/unload cycles to verify deterministic resource release (Q11.005)
        repeat(3) {
            assertTrue(controller.loadModel("smollm2-360m-instruct-q8_0", 900L).isSuccess)
            assertTrue(controller.activeNativeSessionHandleId > 0L)
            assertTrue(controller.unloadModel())
            assertEquals(0L, controller.activeNativeSessionHandleId)
        }
        assertEquals(3, controller.totalLoadCount)
        assertEquals(3, controller.totalUnloadCount)

        // Load and test streaming cancellation (Q11.006) & JNI prompt size boundary (Q11.012)
        assertTrue(controller.loadModel("smollm2-360m-instruct-q8_0", 900L, QazGgufRuntimeConfig()).isSuccess)
        val cancelledStream = controller.generateOfflineTokens(
            formattedPrompt = "<|im_start|>user\nHello QAZ<|im_end|>",
            maxTokens = 32,
            cancelAfterTokenCount = 4,
        )
        assertTrue(cancelledStream.isSuccess)
        assertEquals(4, cancelledStream.getOrNull()?.size)
        assertFalse(controller.isGenerating)

        val oversizedPrompt = controller.generateOfflineTokens("X".repeat(20_000))
        assertTrue("Oversized prompt (>16384 chars) must fail safely at JNI boundary (Q11.012)", oversizedPrompt.isFailure)

        // Redacted inference log omits full private path and prompt text (Q11.013)
        val redactedLog = controller.formatRedactedInferenceLog(
            modelId = "smollm2-360m-instruct-q8_0",
            privateFilePath = "/data/user/0/com.aistudio.qazgemstone.kxmpzq/files/tier_4_python/models/smollm2.gguf",
            rawPromptOrTokenSample = "My private financial diary note 12345",
            eventCode = "TOKEN_GEN_OK",
        )
        assertFalse(redactedLog.contains("/data/user/0"))
        assertFalse(redactedLog.contains("financial diary"))
        assertTrue(redactedLog.contains("[REDACTED_MODEL_PATH]"))
        assertTrue(redactedLog.contains("[REDACTED_PRIVATE_PROMPT]"))

        // 2. Q12.002–Q12.007, Q12.011, Q12.014, Q12.015: Starter catalog pins, storage check, and 8-state derivation
        val catalog = QazModelFoundryLifecycleVerifier.starterCatalogWithPinnedMetadata()
        assertEquals(3, catalog.size)
        assertTrue(catalog.all { it.isCatalogPinValid })
        val phi3 = catalog.first { it.modelId.startsWith("phi-3") }
        assertTrue("Phi-3 Mini must be marked as an advanced choice (Q12.014)", phi3.isAdvancedChoice)

        val insufficientDisk = QazModelFoundryLifecycleVerifier.checkStorageSpaceForInstall(
            availableDiskBytes = 300L * 1024L * 1024L,
            expectedModelSizeBytes = 386_404_992L,
        )
        assertFalse("300MB free must fail for 386MB model + 256MB safety margin (Q12.006)", insufficientDisk.sufficientSpace)

        // Separate download compatibility vs runtime ABI/RAM loadability (Q12.007)
        val smolEntry = catalog.first()
        val installedOn32BitArm = QazModelFoundryLifecycleVerifier.deriveModelLifecycleState(
            catalogEntry = smolEntry,
            stagingFilePresent = false,
            finalFilePresentAndVerified = true,
            is64BitAbi = false,
            availableRamMb = 2048L,
        )
        assertEquals(
            "Downloaded model on 32-bit ABI must stay INSTALLED, not LOADABLE (Q12.007)",
            QazFoundryModelState.INSTALLED,
            installedOn32BitArm,
        )

        val loadableOn64Bit = QazModelFoundryLifecycleVerifier.deriveModelLifecycleState(
            catalogEntry = smolEntry,
            stagingFilePresent = false,
            finalFilePresentAndVerified = true,
            is64BitAbi = true,
            availableRamMb = 2048L,
        )
        assertEquals(QazFoundryModelState.LOADABLE, loadableOn64Bit)

        val readyAfterOfflineSmoke = QazModelFoundryLifecycleVerifier.deriveModelLifecycleState(
            catalogEntry = smolEntry,
            stagingFilePresent = false,
            finalFilePresentAndVerified = true,
            is64BitAbi = true,
            availableRamMb = 2048L,
            isCurrentlyLoadedInSession = true,
            firstGenerationSmokeTestPassedOffline = true,
        )
        assertEquals(QazFoundryModelState.READY_VERIFIED, readyAfterOfflineSmoke)

        // 3. Q12.009 & Q12.013: Atomic staging promotion & root-bounded safe deletion
        val modelRoot = File(ctx.cacheDir, "q12_foundry_test_models").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            val truncatedStage = File(modelRoot, "corrupt.gguf.part").apply {
                writeBytes(byteArrayOf(0x47, 0x47, 0x55, 0x46, 0x03))
            }
            val finalTarget = File(modelRoot, "verified_smol.gguf")
            val rejectedCorrupt = QazModelFoundryLifecycleVerifier.verifyAndPromoteStagedModel(
                stagingPartFile = truncatedStage,
                finalDestinationFile = finalTarget,
                expectedSizeBytes = 64L,
                expectedSha256Hex = "0".repeat(64),
            )
            assertFalse("Truncated staging file must never be promoted (Q12.009)", rejectedCorrupt.promoted)
            assertFalse(finalTarget.exists())

            // Valid 24-byte GGUF v3 header + payload
            val validPayload = ByteBuffer.allocate(32).order(ByteOrder.LITTLE_ENDIAN).apply {
                put('G'.code.toByte())
                put('G'.code.toByte())
                put('U'.code.toByte())
                put('F'.code.toByte())
                putInt(3)
                putLong(4L)
                putLong(2L)
                putLong(0x1122334455667788L)
            }.array()
            val validStage = File(modelRoot, "valid.gguf.part").apply {
                writeBytes(validPayload)
            }
            val expectedHash = QazModelFoundryLifecycleVerifier.computeSha256Hex(validStage)
            val promotedOk = QazModelFoundryLifecycleVerifier.verifyAndPromoteStagedModel(
                stagingPartFile = validStage,
                finalDestinationFile = finalTarget,
                expectedSizeBytes = 32L,
                expectedSha256Hex = expectedHash,
            )
            assertTrue(promotedOk.promoted)
            assertEquals(QazFoundryModelState.INSTALLED, promotedOk.resultingState)
            assertTrue(finalTarget.isFile)

            // Safe deletion blocks path traversal outside managedModelRootDir (Q12.013)
            assertTrue(
                QazModelFoundryLifecycleVerifier.safeDeleteManagedModelFile(
                    managedModelRootDir = modelRoot,
                    targetModelFileName = "../outside.txt",
                ).isFailure
            )
            assertEquals(
                QazFoundryModelState.REMOVED,
                QazModelFoundryLifecycleVerifier.safeDeleteManagedModelFile(
                    managedModelRootDir = modelRoot,
                    targetModelFileName = "verified_smol.gguf",
                ).getOrNull(),
            )
            assertFalse(finalTarget.exists())
        } finally {
            modelRoot.deleteRecursively()
        }

        // 4. Q12.012: Model-specific prompt templates per catalog entry; unknown templates fail visibly
        assertTrue(
            QazModelFoundryLifecycleVerifier.formatModelSpecificPromptStrict(
                PromptTemplateFamily.CHATML,
                "Be concise.",
                "Status?",
            ).getOrThrow().contains("<|im_start|>")
        )
        assertTrue(
            QazModelFoundryLifecycleVerifier.formatModelSpecificPromptStrict(
                PromptTemplateFamily.TINYLLAMA_ZEPHYR,
                "Be concise.",
                "Status?",
            ).getOrThrow().contains("<|assistant|>")
        )
        assertTrue(
            QazModelFoundryLifecycleVerifier.formatModelSpecificPromptStrict(
                PromptTemplateFamily.PHI3,
                "Be concise.",
                "Status?",
            ).getOrThrow().contains("<|end|>")
        )
        assertTrue(
            QazModelFoundryLifecycleVerifier.formatModelSpecificPromptStrict(
                PromptTemplateFamily.UNRESOLVED,
                "Be concise.",
                "Status?",
            ).isFailure
        )
    }
}
