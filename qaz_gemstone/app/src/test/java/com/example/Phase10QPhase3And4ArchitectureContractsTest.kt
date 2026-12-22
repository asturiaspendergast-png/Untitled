package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.GameOnlyAppPlanet
import com.example.qaz.companion.HiddenGemsState
import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.contracts.QazAppIdentityContract
import com.example.qaz.contracts.QazCapabilityAvailability
import com.example.qaz.contracts.QazCapabilityNegotiator
import com.example.qaz.contracts.QazContractVersionPolicy
import com.example.qaz.contracts.QazFeatureCapabilityId
import com.example.qaz.contracts.QazModelMetadataContract
import com.example.qaz.contracts.QazPlatformSurfaceId
import com.example.qaz.contracts.QazPluginDescriptorContract
import com.example.qaz.contracts.QazWorkspacePathContract
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.DesktopNavigationReducer
import com.example.qaz.modular.DualFilesPreviewPolicyCollaborator
import com.example.qaz.modular.GgufHeaderAndTemplateCollaborator
import com.example.qaz.modular.HiddenGemsRuleCollaborator
import com.example.qaz.modular.MobileDesktopBoundaryEvaluator
import com.example.qaz.modular.PersonaPromptBoundaryGuard
import com.example.qaz.modular.PluginLifecycleCollaborator
import com.example.qaz.modular.PythonSubsetExecutionBudget
import com.example.qaz.modular.QazNavigationSliceState
import com.example.qaz.modular.QazPluginLifecycleSnapshot
import com.example.qaz.modular.QazPluginRuntimeLifecycleState
import com.example.qaz.modular.QazPythonSubsetCollaborator
import com.example.qaz.modular.QazTerminalCommandGroup
import com.example.qaz.modular.QazTerminalCommandGroups
import com.example.qaz.platform.android.AndroidFilesystemGatewayAdapter
import com.example.qaz.platform.android.AndroidPermissionGatewayAdapter
import com.example.qaz.platform.android.AndroidSecureStorageGatewayAdapter
import com.example.qaz.platform.android.AndroidTerminalSessionGatewayAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class Phase10QPhase3And4ArchitectureContractsTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    private fun repoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".").canonicalFile
        return if (File(cwd, "settings.gradle.kts").isFile) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun q3_dependencyDirectionRule_contractsPackageHasZeroAndroidOrComposeImports() {
        val root = repoRoot()
        val contractsDir = File(root, "app/src/main/java/com/example/qaz/contracts")
        assertTrue("Expected contracts directory to exist", contractsDir.isDirectory)

        val ktFiles = contractsDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("Expected at least one contract source file", ktFiles.isNotEmpty())

        val forbiddenPrefixes = listOf(
            "import android.",
            "import androidx.compose.",
            "import androidx.activity.",
            "import androidx.documentfile.",
            "import com.example.qaz.ui.",
        )

        ktFiles.forEach { file ->
            val lines = file.readLines(Charsets.UTF_8)
            lines.forEach { line ->
                val trimmed = line.trim()
                forbiddenPrefixes.forEach { forbidden ->
                    assertFalse(
                        "Q3.014 / Q4.007 violation in ${file.name}: forbidden platform import '$trimmed'",
                        trimmed.startsWith(forbidden),
                    )
                }
            }
        }

        // Verify modularized handoff_doc_builder.py and scripts/docs/* exist and stay well under 800 lines (Q3.012)
        val entryScript = File(root, "scripts/handoff_doc_builder.py")
        assertTrue(entryScript.isFile)
        assertTrue("handoff_doc_builder.py entrypoint should be < 200 lines after Q3.012 split", entryScript.readLines().size < 200)
        assertTrue(File(root, "scripts/docs/source_inventory.py").isFile)
        assertTrue(File(root, "scripts/docs/formatters.py").isFile)
        assertTrue(File(root, "scripts/docs/dossier_content.py").isFile)
        assertTrue(File(root, "docs/q_phase/Q3_Q4_ARCHITECTURE_AND_CONTRACTS_LEDGER.md").isFile)
    }

    @Test
    fun q3_modularCollaborators_navigationPluginsCommandsGgufPythonAndUiRules_areIndependentlyTestable() {
        // 1. Q3.003 Navigation & Plugin lifecycle rollback on runtime failure
        val nav0 = QazNavigationSliceState(isDesktopWorkspaceMode = true, containerExplorerDrawerOpen = true)
        val navMobile = DesktopNavigationReducer.switchWorkspaceMode(nav0, desktopMode = false)
        assertFalse(navMobile.isDesktopWorkspaceMode)
        assertFalse("Container Explorer desktop drawer closes when switching to Mobile Mode", navMobile.containerExplorerDrawerOpen)

        val initialPlugin = QazPluginLifecycleSnapshot(
            pluginId = "plg_audio_hud",
            state = QazPluginRuntimeLifecycleState.DISABLED,
            persistedEnabled = false,
        )
        val failedEnable = PluginLifecycleCollaborator.transitionPluginState(
            current = initialPlugin,
            targetEnabled = true,
            runtimeOperationSucceeded = false,
            failureReason = "Simulated plugin init timeout",
        )
        assertEquals(QazPluginRuntimeLifecycleState.ERROR, failedEnable.state)
        assertFalse("persistedEnabled must roll back when runtime transition fails (Q10.010)", failedEnable.persistedEnabled)
        assertNotNull(failedEnable.lastError)

        val succeededEnable = PluginLifecycleCollaborator.transitionPluginState(
            current = initialPlugin,
            targetEnabled = true,
            runtimeOperationSucceeded = true,
        )
        assertEquals(QazPluginRuntimeLifecycleState.LOADED, succeededEnable.state)
        assertTrue(succeededEnable.persistedEnabled)

        // 2. Q3.004 Command groups & safe working-directory validation (Q9.013)
        assertEquals(QazTerminalCommandGroup.AI_COMPANION, QazTerminalCommandGroups.classifyCommand("qaz-llm status"))
        assertEquals(QazTerminalCommandGroup.MEDIA_CREATIVE, QazTerminalCommandGroups.classifyCommand("qaz-ocarina open"))
        assertEquals(QazTerminalCommandGroup.DIAGNOSTICS_SECURITY, QazTerminalCommandGroups.classifyCommand("qaz-platform list"))

        assertTrue(
            QazTerminalCommandGroups.validateSafeWorkingDirectorySwitch(
                IsolationTier.TIER_3_DEV_WORKFLOW,
                "notes/sub dir/ unicode_α",
            ).isSuccess
        )
        assertTrue(
            QazTerminalCommandGroups.validateSafeWorkingDirectorySwitch(
                IsolationTier.TIER_3_DEV_WORKFLOW,
                "../../etc/passwd",
            ).isFailure
        )
        assertTrue(
            QazTerminalCommandGroups.validateSafeWorkingDirectorySwitch(
                IsolationTier.TIER_3_DEV_WORKFLOW,
                "notes; rm -rf /",
            ).isFailure
        )

        // 3. Q3.005 & Q3.009 Pure GGUF header parser & prompt boundary guard
        val truncated = GgufHeaderAndTemplateCollaborator.inspectHeaderBytes(byteArrayOf(0x47, 0x47, 0x55))
        assertFalse(truncated.validMagic)
        assertTrue(truncated.diagnosticReason.contains("Truncated"))

        val validGgufBytes = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN).apply {
            put('G'.code.toByte())
            put('G'.code.toByte())
            put('U'.code.toByte())
            put('F'.code.toByte())
            putInt(3) // version 3
            putLong(128L) // tensors
            putLong(24L) // metadata KVs
        }.array()
        val parsedGguf = GgufHeaderAndTemplateCollaborator.inspectHeaderBytes(validGgufBytes)
        assertTrue(parsedGguf.validMagic)
        assertEquals(3, parsedGguf.version)
        assertEquals(128L, parsedGguf.tensorCount)
        assertEquals(24L, parsedGguf.metadataKvCount)

        assertEquals(PromptTemplateFamily.CHATML, GgufHeaderAndTemplateCollaborator.resolveTemplateFamilyStrict("smollm2-360m-instruct-q8_0.gguf"))
        assertEquals(PromptTemplateFamily.TINYLLAMA_ZEPHYR, GgufHeaderAndTemplateCollaborator.resolveTemplateFamilyStrict("TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf"))
        assertEquals(PromptTemplateFamily.PHI3, GgufHeaderAndTemplateCollaborator.resolveTemplateFamilyStrict("Phi-3-mini-4k-instruct-q4.gguf"))
        assertEquals(PromptTemplateFamily.UNRESOLVED, GgufHeaderAndTemplateCollaborator.resolveTemplateFamilyStrict("mystery-model.gguf"))

        val boundedPrompt = PersonaPromptBoundaryGuard.composeBoundedSystemPrompt("Vera Bishop", "Stay helpful and witty.")
        assertTrue(boundedPrompt.startsWith("[QAZ SYSTEM SECURITY BOUNDARY]"))

        // 4. Q3.006 Python subset budget & Q3.008/Q3.010/Q3.011 UI/Game rules
        assertTrue(QazPythonSubsetCollaborator.validateBudget(500, 8, 1024).isSuccess)
        assertTrue(
            QazPythonSubsetCollaborator.validateBudget(
                executedSteps = 20_000,
                recursionDepth = 4,
                outputLength = 100,
                budget = PythonSubsetExecutionBudget(maxStatementSteps = 10_000),
            ).isFailure
        )

        assertFalse("Mobile Mode must lock ordinary shortcuts", MobileDesktopBoundaryEvaluator.canDragElement(isDesktopMode = false, isCompanionOrb = false))
        assertTrue("QAZ Companion Orb remains movable in Mobile Mode", MobileDesktopBoundaryEvaluator.canDragElement(isDesktopMode = false, isCompanionOrb = true))
        assertTrue("Desktop Mode allows movable app shortcuts", MobileDesktopBoundaryEvaluator.canDragElement(isDesktopMode = true, isCompanionOrb = false))

        assertFalse("Preview/selection must never auto-execute Python", DualFilesPreviewPolicyCollaborator.shouldExecutePythonOnAction(isExplicitRunAction = false, isPreviewOrSelectionOnly = true))
        assertTrue("Explicit Run Python action executes after confirmation", DualFilesPreviewPolicyCollaborator.shouldExecutePythonOnAction(isExplicitRunAction = true, isPreviewOrSelectionOnly = false))

        var planet = GameOnlyAppPlanet(gameObjectId = "planet_term", displayLabel = "Terminal")
        repeat(5) {
            planet = HiddenGemsRuleCollaborator.applyEnemyHitToPlanet(planet)
        }
        assertTrue("5 hits must trigger invasion capture", HiddenGemsRuleCollaborator.doesPlanetTriggerRescueMission(planet))
        assertTrue(
            HiddenGemsRuleCollaborator.verifyDesktopShortcutsUnmodifiedByGame(
                beforeGameAppIds = listOf("terminal", "files", "vim"),
                afterGameSession = com.example.qaz.companion.HiddenGemsSession(planets = listOf(planet)),
                afterGameAppIds = listOf("terminal", "files", "vim"),
            )
        )
    }

    @Test
    fun q4_sharedContracts_capabilityNegotiation_andAndroidAdapters_workEndToEnd() {
        val ctx = appContext()

        // 1. Pure contract models & version policy (Q4.003, Q4.009, Q4.011)
        val identity = QazAppIdentityContract(
            applicationId = BuildConfig.APPLICATION_ID,
            namespace = "com.example",
            displayBetaVersion = QazContractVersionPolicy.formatBetaLabelPure(100, "Beta"),
            releaseOrdinal = 100,
            monotonicPackageCode = 24,
        )
        assertEquals("Beta_Version 1.0", identity.displayBetaVersion)
        assertTrue(QazContractVersionPolicy.isCompatibleMajor("1.2.0"))

        val unpinnedModel = QazModelMetadataContract(
            modelId = "smollm2",
            fileName = "smollm2.gguf",
            quantization = "Q8_0",
            expectedSizeBytes = 386_000_000L,
            expectedSha256Hex = "PIN_REQUIRED",
            pinnedCommitSha = "main",
            promptTemplateFamily = "CHATML",
            licenseSpdx = "Apache-2.0",
        )
        assertFalse("Unpinned branch or placeholder hash must fail closed", unpinnedModel.isPinResolved)

        val pinnedModel = unpinnedModel.copy(
            pinnedCommitSha = "a".repeat(40),
            expectedSha256Hex = "b".repeat(64),
        )
        assertTrue(pinnedModel.isPinResolved)

        // 2. Dynamic code loading in plugin descriptor must be rejected (Q10.013)
        var dclBlocked = false
        try {
            QazPluginDescriptorContract(
                pluginId = "bad_plugin",
                displayName = "Bad DCL",
                version = "1.0",
                requestedCapabilities = emptySet(),
                allowsDynamicCodeLoading = true,
            )
        } catch (_: IllegalArgumentException) {
            dclBlocked = true
        }
        assertTrue("Dynamic code loading plugin descriptor must fail closed", dclBlocked)

        // 3. Feature Capability Negotiation (Q4.012, Q5.007, Q8.003)
        val arm32Decisions = QazCapabilityNegotiator.negotiate(
            surface = QazPlatformSurfaceId.ANDROID_HANDHELD,
            primaryAbi = "armeabi-v7a",
            availableRamMb = 4096L,
            nativeLibraryPresent = true,
            isDesktopModeActive = false,
        )
        val arm32Gguf = arm32Decisions.first { it.capability == QazFeatureCapabilityId.EMBEDDED_64BIT_GGUF_INFERENCE }
        assertEquals(QazCapabilityAvailability.UNAVAILABLE, arm32Gguf.availability)
        assertTrue(arm32Gguf.explanation.contains("32-bit ABI"))

        val webDecisions = QazCapabilityNegotiator.negotiate(
            surface = QazPlatformSurfaceId.WEB_BROWSER_PWA,
            primaryAbi = "wasm32",
            availableRamMb = 4096L,
            nativeLibraryPresent = false,
            isDesktopModeActive = true,
        )
        val webPty = webDecisions.first { it.capability == QazFeatureCapabilityId.NATIVE_POSIX_OR_CONPTY }
        assertEquals(QazCapabilityAvailability.UNAVAILABLE, webPty.availability)

        // 4. Android Adapters (Q4.005, Q4.008)
        val fsAdapter = AndroidFilesystemGatewayAdapter(ctx)
        assertTrue(fsAdapter.isPathContainedInTier(3, "notes/WORKFLOW.md"))
        assertFalse(fsAdapter.isPathContainedInTier(3, "../../outside.txt"))

        val termAdapter = AndroidTerminalSessionGatewayAdapter()
        assertTrue(termAdapter.activeBackendDescription().isNotBlank())
        assertTrue(termAdapter.validateWorkingDirectorySwitch(2, "workspace/src").isSuccess)
        assertTrue(termAdapter.validateWorkingDirectorySwitch(2, "../escape").isFailure)

        val permAdapter = AndroidPermissionGatewayAdapter(ctx)
        assertEquals(2, permAdapter.declaredInstallTimePermissions().size)
        assertTrue(permAdapter.hasZeroProhibitedBroadPermissions())

        val secureAdapter = AndroidSecureStorageGatewayAdapter()
        assertTrue(secureAdapter.putRedactedDiagnosticNote("last_err", "Contact user@example.com at /data/user/0/com.aistudio.qazgemstone.kxmpzq/files/secret"))
        val redacted = secureAdapter.getRedactedDiagnosticNote("last_err") ?: ""
        assertFalse(redacted.contains("user@example.com"))
        assertTrue(redacted.contains("<redacted-email>"))
    }
}
