package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazAiTaskerEngine
import com.example.qaz.companion.QazAiTaskerFeatureId
import com.example.qaz.companion.QazAiTaskerFolderId
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.TerminalThemeMode
import com.example.qaz.ui.QazModelFoundryPanel
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazAiTaskerAndTerminalThemeModeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun qazAiTaskerEngineCollaboratesWithExternalModelsAcrossAll9Capabilities() {
        assertEquals(9, QazAiTaskerFeatureId.entries.size)
        assertEquals(4, QazAiTaskerFolderId.entries.size)

        QazAiTaskerFeatureId.entries.forEach { feature ->
            val model = feature.externalCollaboratorModels.first()
            val result = QazAiTaskerEngine.executeCollaboration(
                feature = feature,
                selectedExternalModel = model,
                userRequest = "Custom request for ${feature.title}",
                requirements = "Custom requirements for ${feature.title}",
                promptRules = "Custom prompt rules for ${feature.title}",
            )
            assertEquals(feature, result.feature)
            assertEquals(model, result.externalCollaboratorModel)
            assertTrue(result.qazOrchestrationHeader.contains("QAZ Native Orchestrator"))
            assertTrue(result.synthesizedArtifact.isNotBlank())
        }
    }

    @Test
    fun qazDatabaseSeedsQazAiFoundryFolderAndNormalSizedAppIconsOnHomeScreen() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, QazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            QazDatabase.seedDefaultsIfEmpty(db)
            val folders = db.desktopFolderDao().getAllOnce()
            val apps = db.desktopAppDao().getAllOnce()

            val foundryFolder = folders.firstOrNull { it.folderId == "fld_ai_foundry" }
            assertNotNull("Home screen must include QAZ AI Foundry folder (fld_ai_foundry)", foundryFolder)
            assertEquals("QAZ AI Foundry", foundryFolder?.title)
            assertEquals(0, foundryFolder?.pageIndex)

            val foundryApps = apps.filter { it.folderId == "fld_ai_foundry" }
            assertEquals(10, foundryApps.size) // foundry_hub + 9 QazAiTaskerFeatureId apps
            assertTrue(foundryApps.any { it.appId == "foundry_hub" })
            QazAiTaskerFeatureId.entries.forEach { feat ->
                val matchingApp = foundryApps.firstOrNull { it.appId == feat.desktopAppId }
                assertNotNull("Missing normal-sized home app icon for ${feat.title}", matchingApp)
                assertEquals("FOUNDRY_TASKER:${feat.featureKey}", matchingApp?.launchTarget)
                assertTrue(matchingApp?.pinnedToDesktop == true)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun qazModelFoundryPanelRendersAiTaskerFoldersAndSmallIcons() {
        var selectedFeature = QazAiTaskerFeatureId.GENERATE_MUSIC
        var selectedFolder: QazAiTaskerFolderId? = null
        var collaboratedFeature: QazAiTaskerFeatureId? = null

        composeRule.setContent {
            QazGemstoneTheme {
                QazModelFoundryPanel(
                    companionState = QazCompanionUiState(
                        activeTaskerFeature = selectedFeature,
                        activeTaskerFolder = selectedFolder,
                    ),
                    strictOfflineOnlyMode = true,
                    availableRamBytes = 4L * 1024L * 1024L * 1024L,
                    onRefreshFoundry = {},
                    onStartDownload = { _, _ -> },
                    onCancelDownload = {},
                    onSelectInstalledModel = {},
                    onLoadRuntime = {},
                    onSelectPersona = {},
                    onExportModel = {},
                    onRemoveModel = {},
                    onPickManualSafModel = {},
                    onSelectTaskerFeature = { selectedFeature = it },
                    onSelectTaskerFolder = { selectedFolder = it },
                    onExecuteTaskerCollaboration = { feat, _, _, _, _ ->
                        collaboratedFeature = feat
                    },
                )
            }
        }

        composeRule.onNodeWithTag("qaz_model_foundry_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("qaz_ai_tasker_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qaz_ai_tasker_folders_row").performScrollTo().assertIsDisplayed()

        // Verify all 9 small icons exist inside QAZ AI Tasker
        QazAiTaskerFeatureId.entries.forEach { feature ->
            composeRule.onNodeWithTag("tasker_feature_card_${feature.featureKey}")
                .performScrollTo()
                .assertIsDisplayed()
        }

        // Tap a small icon feature card and run collaboration
        composeRule.onNodeWithTag("tasker_feature_card_${QazAiTaskerFeatureId.THREEJS_3D_SCENES.featureKey}")
            .performScrollTo()
            .performClick()
        assertEquals(QazAiTaskerFeatureId.THREEJS_3D_SCENES, selectedFeature)

        composeRule.onNodeWithTag("tasker_collaborate_btn")
            .performScrollTo()
            .performClick()
        assertEquals(QazAiTaskerFeatureId.GENERATE_MUSIC, collaboratedFeature)
    }

    @Test
    fun terminalThemeModeSelectorSwitchesBetweenLightAndDarkModesAndPersists() = runBlocking {
        val repo = QazPreferencesRepository(context)
        repo.setTerminalThemeMode(TerminalThemeMode.DARK.name)
        val initialPrefs = repo.preferences.first()
        assertEquals("DARK", initialPrefs.terminalThemeMode)
        assertFalse(TerminalColorTheme.fromNameOrDefault(initialPrefs.terminalColorTheme).isLightMode)

        repo.setTerminalThemeMode(TerminalThemeMode.LIGHT.name)
        val lightPrefs = repo.preferences.first()
        assertEquals("LIGHT", lightPrefs.terminalThemeMode)
        val resolvedLightTheme = TerminalColorTheme.fromNameOrDefault(lightPrefs.terminalColorTheme)
        assertTrue("Switching to LIGHT mode must resolve a Light terminal palette", resolvedLightTheme.isLightMode)
        assertEquals(TerminalColorTheme.DAYLIGHT_PAPER, resolvedLightTheme)

        var selectedMode = TerminalThemeMode.DARK
        composeRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(
                        TerminalTabUiState(
                            sessionId = "tab_1",
                            title = "Shell 1",
                            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
                            workingDirectory = "",
                            transcript = "qaz$ echo hello\nhello\n",
                            history = listOf("echo hello"),
                            engineLabel = "QAZ Rootless SH Bridge",
                            statusLine = "Ready",
                        )
                    ),
                    activeTabId = "tab_1",
                    fontSizeSp = 12,
                    onCreateTab = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onRestartTab = {},
                    onSwitchTier = {},
                    onSendCommand = { _, _ -> },
                    onSendControl = { _, _ -> },
                    onSendTabKey = {},
                    colorTheme = if (selectedMode == TerminalThemeMode.LIGHT) {
                        TerminalColorTheme.DAYLIGHT_PAPER
                    } else {
                        TerminalColorTheme.NEON_DISTRICT
                    },
                    themeMode = selectedMode,
                    onSelectThemeMode = { selectedMode = it },
                )
            }
        }

        composeRule.onNodeWithTag("terminal_theme_mode_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("terminal_theme_light_btn").performClick()
        assertEquals(TerminalThemeMode.LIGHT, selectedMode)

        composeRule.onNodeWithTag("terminal_theme_dark_btn").performClick()
        assertEquals(TerminalThemeMode.DARK, selectedMode)

        // Restore default DARK preference
        repo.setTerminalThemeMode(TerminalThemeMode.DARK.name)
    }
}
