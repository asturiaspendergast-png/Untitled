package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.TerminalFontFamily
import com.example.qaz.terminal.QazTerminalSessionLogger
import com.example.qaz.ui.SettingsScreen
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TerminalFontSelectorAndSessionLoggerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dataStorePersistsTerminalFontFamilyFontSizeAndSessionLogging() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QazPreferencesRepository(context)

        repo.setTerminalFontFamily(TerminalFontFamily.FIRA_CODE.name)
        repo.setTerminalFontSize(16)
        repo.setTerminalSessionLogging(false)

        val saved = repo.preferences.first()
        assertEquals(TerminalFontFamily.FIRA_CODE.name, saved.terminalFontFamily)
        assertEquals(TerminalFontFamily.FIRA_CODE, TerminalFontFamily.fromNameOrDefault(saved.terminalFontFamily))
        assertEquals(16, saved.terminalFontSizeSp)
        assertFalse(saved.terminalSessionLogging)

        repo.setTerminalFontFamily(TerminalFontFamily.SOURCE_CODE_PRO.name)
        repo.setTerminalFontSize(14)
        repo.setTerminalSessionLogging(true)

        val updated = repo.preferences.first()
        assertEquals(TerminalFontFamily.SOURCE_CODE_PRO.name, updated.terminalFontFamily)
        assertEquals(14, updated.terminalFontSizeSp)
        assertTrue(updated.terminalSessionLogging)
    }

    @Test
    fun terminalSessionLoggerRecordsInputOutputSignalsAndExportsLocalFile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sessionId = "test_session_logger_01"

        QazTerminalSessionLogger.clearSessionLog(
            context = context,
            sessionId = sessionId,
            tabTitle = "Dev Shell",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )

        val inFile = QazTerminalSessionLogger.recordInput(
            context = context,
            sessionId = sessionId,
            tabTitle = "Dev Shell",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            command = "echo 'hello gemstone'",
        )
        assertTrue(inFile.exists())

        QazTerminalSessionLogger.recordOutput(
            context = context,
            sessionId = sessionId,
            tabTitle = "Dev Shell",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            outputText = "hello gemstone\n",
        )
        QazTerminalSessionLogger.recordControlSignal(
            context = context,
            sessionId = sessionId,
            tabTitle = "Dev Shell",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            signalLabel = "SIGINT (^C)",
        )

        val logText = QazTerminalSessionLogger.readSessionLog(context, sessionId)
        assertTrue(logText.contains("[INPUT]"))
        assertTrue(logText.contains("echo 'hello gemstone'"))
        assertTrue(logText.contains("[OUTPUT]"))
        assertTrue(logText.contains("hello gemstone"))
        assertTrue(logText.contains("[SIGNAL]"))
        assertTrue(logText.contains("SIGINT (^C)"))

        val meta = QazTerminalSessionLogger.getSessionMetadata(
            context = context,
            sessionId = sessionId,
            tabTitle = "Dev Shell",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertTrue(meta.byteSize > 0L)
        assertEquals(3, meta.entryCount)

        val exportResult = QazTerminalSessionLogger.exportSessionLog(
            context = context,
            sessionId = sessionId,
            tabTitle = "Dev Shell",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            fallbackTranscript = "$ echo 'hello gemstone'\nhello gemstone",
            commandHistory = listOf("echo 'hello gemstone'"),
        )
        assertTrue(exportResult.success)
        val exportedLocal = File(exportResult.exportedLocalFilePath)
        assertTrue(exportedLocal.exists())
        val exportedContent = exportedLocal.readText()
        assertTrue(exportedContent.contains("QAZ GEMSTONE TERMINAL SESSION EXPORT"))
        assertTrue(exportedContent.contains("echo 'hello gemstone'"))
        assertTrue(exportedContent.contains("hello gemstone"))
    }

    @Test
    fun settingsScreenTerminalFontFamilyAndSizeSelectorsInvokeCallbacks() {
        var selectedFont = TerminalFontFamily.JETBRAINS_MONO
        var selectedSize = 13

        composeRule.setContent {
            QazGemstoneTheme {
                SettingsScreen(
                    preferences = QazUserPreferences(
                        terminalFontFamily = selectedFont.name,
                        terminalFontSizeSp = selectedSize,
                    ),
                    bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
                    onSelectWallpaper = {},
                    onSetAudioEnabled = {},
                    onSetAudioVolume = {},
                    onSetFontSize = { selectedSize = it },
                    onSetManagedBridge = {},
                    onSelectTerminalFontFamily = { selectedFont = it },
                )
            }
        }

        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_terminal_font_family_selector"))

        composeRule.onNodeWithTag("settings_terminal_font_fira_code")
            .assertIsDisplayed()
            .performClick()
        assertEquals(TerminalFontFamily.FIRA_CODE, selectedFont)

        composeRule.onNodeWithTag("settings_terminal_font_size_16")
            .assertIsDisplayed()
            .performClick()
        assertEquals(16, selectedSize)
    }

    @Test
    fun terminalWorkspaceScreenFontFamilyDropdownAndSessionLogExportWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tabId = "tab_log_export_ui"
        QazTerminalSessionLogger.recordInput(
            context = context,
            sessionId = tabId,
            tabTitle = "Shell 1",
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            command = "pwd",
        )
        QazTerminalSessionLogger.recordOutput(
            context = context,
            sessionId = tabId,
            tabTitle = "Shell 1",
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            outputText = "/data/user/0/qaz_tier2\n",
        )

        var currentFont = TerminalFontFamily.JETBRAINS_MONO
        var exportedTabId = ""

        val sampleTab = TerminalTabUiState(
            sessionId = tabId,
            title = "Shell 1",
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            workingDirectory = "",
            transcript = "$ pwd\n/data/user/0/qaz_tier2\n",
            history = listOf("pwd"),
            engineLabel = "QAZ Rootless SH",
            statusLine = "Ready",
        )

        composeRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(sampleTab),
                    activeTabId = tabId,
                    fontSizeSp = 14,
                    onCreateTab = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onRestartTab = {},
                    onSwitchTier = {},
                    onSendCommand = { _, _ -> },
                    onSendControl = { _, _ -> },
                    onSendTabKey = {},
                    colorTheme = TerminalColorTheme.NEON_DISTRICT,
                    fontFamily = currentFont,
                    onSelectFontFamily = { currentFont = it },
                    onExportSessionLog = { exportedTabId = it },
                )
            }
        }

        composeRule.onNodeWithTag("terminal_font_family_btn")
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("terminal_font_item_roboto_mono")
            .assertIsDisplayed()
            .performClick()
        assertEquals(TerminalFontFamily.ROBOTO_MONO, currentFont)

        composeRule.onNodeWithTag("terminal_session_log_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("terminal_session_log_dialog")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("terminal_log_export_btn")
            .assertIsDisplayed()
            .performClick()
        assertEquals(tabId, exportedTabId)
    }
}
