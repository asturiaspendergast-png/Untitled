package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.qaz.model.IsolationTier
import com.example.qaz.ui.WorkspaceIndicator
import com.example.qaz.ui.WorkspaceManager
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkspaceManagerRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun workspaceManagerDisplaysFourSeparatedTiersAndTogglesBetweenThem() {
        var selectedTier by mutableStateOf(IsolationTier.TIER_2_TERMINAL_SHELL)

        composeTestRule.setContent {
            QazGemstoneTheme {
                WorkspaceManager(
                    activeTier = selectedTier,
                    onSelectTier = { selectedTier = it },
                    initiallyExpanded = true,
                )
            }
        }
        composeTestRule.waitForIdle()

        // All 4 separated segments and partition cards should be displayed
        IsolationTier.entries.forEach { tier ->
            composeTestRule.onNodeWithTag("workspace_segment_${tier.level}").assertIsDisplayed()
            composeTestRule.onNodeWithTag("workspace_tier_card_${tier.level}").assertIsDisplayed()
        }

        // Toggle to Tier 4 via its partition card
        composeTestRule.onNodeWithTag("workspace_tier_card_4").performClick()
        composeTestRule.waitForIdle()
        assertEquals(IsolationTier.TIER_4_PYTHON_STORAGE, selectedTier)

        // Toggle to Tier 1 via its segment control
        composeTestRule.onNodeWithTag("workspace_segment_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(IsolationTier.TIER_1_SANDBOX_ROOT, selectedTier)

        // Toggle to Tier 3 via its partition card
        composeTestRule.onNodeWithTag("workspace_tier_card_3").performClick()
        composeTestRule.waitForIdle()
        assertEquals(IsolationTier.TIER_3_DEV_WORKFLOW, selectedTier)
    }

    @Test
    fun workspaceIndicatorShowsPersistenceStateAndSwitchesTiers() {
        var selectedTier by mutableStateOf(IsolationTier.TIER_2_TERMINAL_SHELL)
        var restored by mutableStateOf(true)
        var persistedAt by mutableStateOf(123456L)

        composeTestRule.setContent {
            QazGemstoneTheme {
                WorkspaceIndicator(
                    activeTier = selectedTier,
                    workspaceRestored = restored,
                    workspacePersistedAtMs = persistedAt,
                    onSelectTier = { selectedTier = it },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("workspace_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_indicator_status", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("RESTORED", substring = true, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_indicator").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("workspace_indicator_item_4").performClick()
        composeTestRule.waitForIdle()
        assertEquals(IsolationTier.TIER_4_PYTHON_STORAGE, selectedTier)

        restored = false
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SAVED", substring = true, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_indicator").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_indicator_item_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(IsolationTier.TIER_1_SANDBOX_ROOT, selectedTier)
    }
}
