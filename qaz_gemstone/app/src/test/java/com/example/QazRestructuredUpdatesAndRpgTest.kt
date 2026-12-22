package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazRootlessSwordEngine
import com.example.qaz.engines.QazSafeCalculatorEngine
import com.example.qaz.engines.QazStoreCatalogEngine
import com.example.qaz.engines.VeraBishopAgentCoreEngine
import com.example.qaz.engines.VeraManaBudget
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.ui.QazRootlessSwordAppScreen
import com.example.qaz.ui.VeraBishopCoreAppScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazLinuxPosixCommandSuite
import com.example.qaz.viewmodel.QazTerminalPipelineEngine
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class QazRestructuredUpdatesAndRpgTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun rootlessSword_rules_saveLoad_andBossProgression() {
        var state = QazRootlessSwordEngine.newGame(name = "Ariadne", seed = 20261216L)
        assertEquals("Ariadne", state.player.name)
        assertEquals("fallen-gate", state.zoneId)
        assertEquals(5, QazRootlessSwordEngine.ZONES.size)

        // Locked zone refused
        val lockedTravel = QazRootlessSwordEngine.travel(state, "glass-orchard")
        assertFalse(lockedTravel.ok)
        assertTrue(lockedTravel.error.orEmpty().contains("locked"))

        // Explore & attack
        val explored = QazRootlessSwordEngine.explore(state)
        assertTrue(explored.ok)
        assertNotNull(explored.state.battle)
        state = explored.state

        val guarded = QazRootlessSwordEngine.battleAction(state, "guard")
        assertTrue(guarded.ok)
        state = guarded.state

        // Save and load slot 2 round-trip
        val tempDir = File(context.cacheDir, "rpg_unit_test_${System.currentTimeMillis()}")
        val saved = QazRootlessSwordEngine.saveToSlot(tempDir, 2, state)
        assertTrue(saved.isSuccess)
        assertEquals(listOf(2), QazRootlessSwordEngine.listSavedSlots(tempDir))

        val loaded = QazRootlessSwordEngine.loadFromSlot(tempDir, 2).getOrThrow()
        assertEquals(state.player.name, loaded.player.name)
        assertEquals(state.zoneId, loaded.zoneId)
        assertEquals(state.battle?.enemy?.name, loaded.battle?.enemy?.name)

        // Play through Gate Warden boss victory -> unlocks Glass Orchard & completes first-root quest
        var bossState = QazRootlessSwordEngine.newGame("SpireClimber", seed = 77L).let {
            it.copy(player = it.player.copy(level = 5, atk = 45, maxHp = 200, hp = 200, maxSp = 40, sp = 40))
        }
        bossState = QazRootlessSwordEngine.challengeBoss(bossState).state
        var safety = 0
        while (bossState.battle != null && safety < 20) {
            bossState = QazRootlessSwordEngine.battleAction(bossState, "break").state
            safety++
        }
        assertTrue(QazRootlessSwordEngine.isZoneCleared(bossState, "fallen-gate"))
        assertTrue(QazRootlessSwordEngine.isZoneUnlocked(bossState, "glass-orchard"))
        assertEquals(1, bossState.player.roots)
        assertTrue(QazRootlessSwordEngine.questsFor(bossState).first { it.id == "first-root" }.done)

        // Clear final zone -> Spire morning ending triggers
        var finale = bossState.copy(
            clearedZones = listOf("fallen-gate", "glass-orchard", "hollow-archive", "ember-stair"),
            zoneId = QazRootlessSwordEngine.FINAL_ZONE,
            player = bossState.player.copy(level = 10, atk = 90, maxHp = 300, hp = 300, maxSp = 60, sp = 60, roots = 4),
        )
        finale = QazRootlessSwordEngine.challengeBoss(finale).state
        safety = 0
        while (finale.battle != null && safety < 20) {
            finale = QazRootlessSwordEngine.battleAction(finale, "attack").state
            safety++
        }
        assertTrue(finale.endingReached)
        assertEquals(5, finale.player.roots)
        assertTrue(QazRootlessSwordEngine.questsFor(finale).all { it.done })
        tempDir.deleteRecursively()
    }

    @Test
    fun safeCalculator_andStoreCatalogParity_verified() {
        val r1 = QazSafeCalculatorEngine.evaluate("sqrt(144) + 2 ^ 5")
        assertTrue(r1.ok)
        assertEquals("44", r1.formatted)

        val r2 = QazSafeCalculatorEngine.evaluate("max(3, 9, 5) * (10 // 3)")
        assertTrue(r2.ok)
        assertEquals("27", r2.formatted)

        val rPi = QazSafeCalculatorEngine.evaluate("round(cos(pi))")
        assertTrue(rPi.ok)
        assertEquals("-1", rPi.formatted)

        // Safety refusals
        assertFalse(QazSafeCalculatorEngine.evaluate("2 ^ 5000").ok)
        assertFalse(QazSafeCalculatorEngine.evaluate("sqrt(-4)").ok)
        assertFalse(QazSafeCalculatorEngine.evaluate("10 / 0").ok)
        assertFalse(QazSafeCalculatorEngine.evaluate("eval(1)").ok)

        // Store mobile/desktop parity rule
        assertEquals(
            QazStoreCatalogEngine.appsForLayout("mobile"),
            QazStoreCatalogEngine.appsForLayout("desktop"),
        )
        assertTrue(QazStoreCatalogEngine.APPS.any { it.id == "rpg" && it.name == "Rootless Sword" })
    }

    @Test
    fun veraCodex_permissionInputAndManaWards_enforced() {
        // PermissionWard blocks missing grant
        val noPerm = VeraBishopAgentCoreEngine.castCodexSpell(
            spellName = "inscribe_memory",
            payload = mapOf("content" to "hello"),
            grants = emptySet(),
        )
        assertFalse(noPerm.ok)
        assertEquals("PermissionWard", noPerm.blockedByWard)

        // InputWard blocks missing required field
        val noInput = VeraBishopAgentCoreEngine.castCodexSpell(
            spellName = "inscribe_memory",
            payload = emptyMap(),
        )
        assertFalse(noInput.ok)
        assertEquals("InputWard", noInput.blockedByWard)

        // ManaWard blocks over-budget spell
        val lowMana = VeraBishopAgentCoreEngine.castCodexSpell(
            spellName = "audit_codex",
            payload = emptyMap(),
            budget = VeraManaBudget(maxComputeUnits = 20, maxStorageBytes = 512, maxTimeMs = 50),
        )
        assertFalse(lowMana.ok)
        assertEquals("ManaWard", lowMana.blockedByWard)

        // Valid spell passes all 3 wards
        val ok = VeraBishopAgentCoreEngine.castCodexSpell(
            spellName = "inscribe_memory",
            payload = mapOf("content" to "Verbatim Spire log"),
        )
        assertTrue(ok.ok)
        assertTrue(ok.summary.contains("ADMITTED"))
    }

    @Test
    fun terminalCliSweep_rpgCalcStoreVeraSpells_andHostOpen() {
        val rpgStatus = QazLinuxPosixCommandSuite.tryEvaluate(
            context, "rpg", listOf("rpg", "status"), "rpg status",
            IsolationTier.TIER_4_PYTHON_STORAGE, "", emptyMap(), true,
        )
        assertNotNull(rpgStatus)
        assertTrue(rpgStatus!!.output.contains("Rootless Sword"))

        val calcOut = QazLinuxPosixCommandSuite.tryEvaluate(
            context, "calc", listOf("calc", "2", "+", "2", "*", "3"), "calc 2 + 2 * 3",
            IsolationTier.TIER_2_TERMINAL_SHELL, "", emptyMap(), true,
        )
        assertNotNull(calcOut)
        assertEquals("8", calcOut!!.output.trim())

        val storeOut = QazLinuxPosixCommandSuite.tryEvaluate(
            context, "store", listOf("store", "games"), "store games",
            IsolationTier.TIER_2_TERMINAL_SHELL, "", emptyMap(), true,
        )
        assertNotNull(storeOut)
        assertTrue(storeOut!!.output.contains("Rootless Sword"))

        val spellsOut = QazLinuxPosixCommandSuite.tryEvaluate(
            context, "qaz-vera", listOf("qaz-vera", "spells"), "qaz-vera spells",
            IsolationTier.TIER_1_SANDBOX_ROOT, "", emptyMap(), true,
        )
        assertNotNull(spellsOut)
        assertTrue(spellsOut!!.output.contains("PermissionWard"))

        val hostOpenRpg = QazTerminalPipelineEngine.evaluateHostOpenCommand(listOf("rpg"))
        assertTrue(hostOpenRpg.action is BuiltinAction.HostOpen)
        assertEquals(DesktopRoute.QAZ_ROOTLESS_SWORD, (hostOpenRpg.action as BuiltinAction.HostOpen).route)
    }

    @Test
    fun rootlessSwordUi_exploreAndBattleFlow_works() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRootlessSwordAppScreen(onBackToDesktop = {})
            }
        }
        composeRule.onNodeWithTag("rootless_sword_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("rpg_explore_btn").performClick()
        composeRule.onNodeWithTag("rpg_battle_card").assertIsDisplayed()
        composeRule.onNodeWithTag("rpg_action_attack").performClick()
        composeRule.onNodeWithTag("rpg_tab_saves").performClick()
        composeRule.onNodeWithTag("rpg_safe_calc_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("rpg_calc_output").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("sqrt(144) + 2 ^ 5 = 44", substring = true).assertIsDisplayed()
    }

    @Test
    fun veraBishopUi_spellbookAndWardsTab_castsSpell() {
        composeRule.setContent {
            QazGemstoneTheme {
                VeraBishopCoreAppScreen(
                    onBackToDesktop = {},
                    onApplyVeraLlmScript = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("vera_tab_spellbook").performClick()
        composeRule.onNodeWithTag("vera_spellbook_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("vera_cast_spell_btn").performClick()
        composeRule.onNodeWithTag("vera_spell_result").assertIsDisplayed()
    }
}
