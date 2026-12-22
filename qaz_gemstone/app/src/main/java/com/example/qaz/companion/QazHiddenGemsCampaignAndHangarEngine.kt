package com.example.qaz.companion

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazBossPhasePattern(val badge: String, val hazardNote: String) {
    PHASE_1_ORBIT("Phase 1 · Orbit Sweep", "Rotating prism ring with steady rhythm"),
    PHASE_2_PRISM_BARRAGE("Phase 2 · Prism Barrage", "Alternating twin beams with shield windows"),
    PHASE_3_CORE_SURGE("Phase 3 · Core Surge", "High-intensity overdrive; Aegis Shield recommended"),
}

data class QazCampaignStageSpec(
    val stageNumber: Int,
    val sectorName: String,
    val waveRosters: List<String>,
    val bossName: String,
    val bossPhases: List<QazBossPhasePattern>,
    val gemReward: Int,
)

data class QazHangarCosmeticUnlock(
    val unlockId: String,
    val displayName: String,
    val kind: String, // "SHIP" or "FX"
    val atlasAssetId: String,
    val requiredGems: Int,
    val unlockedByDefault: Boolean = false,
)

data class QazCampaignAndHangarState(
    val currentStage: Int = 1,
    val highestClearedStage: Int = 0,
    val offlineGemBalance: Int = 120,
    val totalScore: Int = 0,
    val unlockedIds: Set<String> = setOf("ship_default", "fx_laser_default"),
    val equippedShipUnlockId: String = "ship_default",
    val equippedFxUnlockId: String = "fx_laser_default",
    val touchesRealDesktopApps: Boolean = false,
)

/**
 * Qphase 28 & Qphase 29: Hidden GEMS Arcade Multi-Stage Campaign Wave Director & Ship Hangar
 * Cosmetic Atlas Unlocks.
 *
 * Strictly isolated from real `DesktopAppEntity` records (`touchesRealDesktopApps = false`),
 * purely offline earned GEM progression (zero pay-to-win, zero ads, zero external accounts),
 * equipping 4K Atlas Bubble Ship (`Atlas 06`) and Combat FX (`Atlas 07`) while preserving Mascot Style.
 */
object QazHiddenGemsCampaignAndHangarEngine {

    private const val STORE_REL_PATH = "arcade/hidden_gems_campaign_hangar.json"

    val CAMPAIGN_STAGES: List<QazCampaignStageSpec> = listOf(
        QazCampaignStageSpec(
            stageNumber = 1,
            sectorName = "Sector 1 · Nebula Drift",
            waveRosters = listOf("BUBBLE_FRY_SWARM x6", "PRISM_RAY x3"),
            bossName = "Drifter Matriarch",
            bossPhases = listOf(QazBossPhasePattern.PHASE_1_ORBIT),
            gemReward = 80,
        ),
        QazCampaignStageSpec(
            stageNumber = 2,
            sectorName = "Sector 2 · Prism Corridor",
            waveRosters = listOf("PRISM_RAY x5", "LANTERN_DRIFTER x4"),
            bossName = "Refractor Sentinel",
            bossPhases = listOf(QazBossPhasePattern.PHASE_1_ORBIT, QazBossPhasePattern.PHASE_2_PRISM_BARRAGE),
            gemReward = 120,
        ),
        QazCampaignStageSpec(
            stageNumber = 3,
            sectorName = "Sector 3 · Lantern Abyss",
            waveRosters = listOf("LANTERN_DRIFTER x6", "BUBBLE_FRY_SWARM x8"),
            bossName = "Abyssal Lantern",
            bossPhases = listOf(QazBossPhasePattern.PHASE_1_ORBIT, QazBossPhasePattern.PHASE_2_PRISM_BARRAGE),
            gemReward = 160,
        ),
        QazCampaignStageSpec(
            stageNumber = 4,
            sectorName = "Sector 4 · Crown Reef",
            waveRosters = listOf("PRISM_RAY x6", "CROWN_JELLYFISH_BOSS x1"),
            bossName = "Crown Jellyfish Sovereign",
            bossPhases = listOf(
                QazBossPhasePattern.PHASE_1_ORBIT,
                QazBossPhasePattern.PHASE_2_PRISM_BARRAGE,
                QazBossPhasePattern.PHASE_3_CORE_SURGE,
            ),
            gemReward = 220,
        ),
        QazCampaignStageSpec(
            stageNumber = 5,
            sectorName = "Sector 5 · Starlight Singularity",
            waveRosters = listOf("BUBBLE_FRY_SWARM x10", "LANTERN_DRIFTER x6", "CROWN_JELLYFISH_BOSS x1"),
            bossName = "Singularity Leviathan",
            bossPhases = listOf(
                QazBossPhasePattern.PHASE_1_ORBIT,
                QazBossPhasePattern.PHASE_2_PRISM_BARRAGE,
                QazBossPhasePattern.PHASE_3_CORE_SURGE,
            ),
            gemReward = 350,
        ),
    )

    val HANGAR_CATALOG: List<QazHangarCosmeticUnlock> = listOf(
        QazHangarCosmeticUnlock("ship_default", "Classic Bubble Ship", "SHIP", "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_01", 0, true),
        QazHangarCosmeticUnlock("ship_fighter", "Starlight Fighter", "SHIP", "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_02", 100),
        QazHangarCosmeticUnlock("ship_quantum", "Quantum Cruiser", "SHIP", "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_10", 240),
        QazHangarCosmeticUnlock("ship_phoenix", "Phoenix Nova", "SHIP", "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_18", 400),
        QazHangarCosmeticUnlock("fx_laser_default", "Cyan Laser Beam", "FX", "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_01", 0, true),
        QazHangarCosmeticUnlock("fx_aegis_shield", "Aegis Prism Shield", "FX", "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_09", 90),
        QazHangarCosmeticUnlock("fx_starlight_nova", "Starlight Nova Burst", "FX", "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_16", 200),
    )

    private val _state = MutableStateFlow(QazCampaignAndHangarState())
    val state: StateFlow<QazCampaignAndHangarState> = _state.asStateFlow()

    fun loadState(context: Context): QazCampaignAndHangarState {
        val file = storeFile(context)
        if (!file.isFile) return _state.value
        val parsed = runCatching {
            val o = JSONObject(file.readText(Charsets.UTF_8))
            val unlockedArr = o.optJSONArray("unlockedIds") ?: JSONArray()
            val unlocked = mutableSetOf("ship_default", "fx_laser_default")
            for (i in 0 until unlockedArr.length()) {
                val id = unlockedArr.optString(i).trim()
                if (id.isNotEmpty()) unlocked += id
            }
            QazCampaignAndHangarState(
                currentStage = o.optInt("currentStage", 1).coerceIn(1, CAMPAIGN_STAGES.size),
                highestClearedStage = o.optInt("highestClearedStage", 0).coerceIn(0, CAMPAIGN_STAGES.size),
                offlineGemBalance = o.optInt("offlineGemBalance", 120).coerceAtLeast(0),
                totalScore = o.optInt("totalScore", 0).coerceAtLeast(0),
                unlockedIds = unlocked,
                equippedShipUnlockId = o.optString("equippedShipUnlockId", "ship_default"),
                equippedFxUnlockId = o.optString("equippedFxUnlockId", "fx_laser_default"),
                touchesRealDesktopApps = false,
            )
        }.getOrElse { QazCampaignAndHangarState() }
        _state.value = parsed
        return parsed
    }

    fun recordStageClear(
        context: Context,
        stageNumber: Int,
        scoreEarned: Int = 1500,
    ): QazCampaignAndHangarState {
        val stage = CAMPAIGN_STAGES.firstOrNull { it.stageNumber == stageNumber } ?: CAMPAIGN_STAGES.first()
        val cur = loadState(context)
        val nextStage = (stage.stageNumber + 1).coerceAtMost(CAMPAIGN_STAGES.size)
        val next = cur.copy(
            currentStage = nextStage,
            highestClearedStage = maxOf(cur.highestClearedStage, stage.stageNumber),
            offlineGemBalance = cur.offlineGemBalance + stage.gemReward,
            totalScore = cur.totalScore + scoreEarned.coerceAtLeast(100),
            touchesRealDesktopApps = false,
        )
        saveState(context, next)
        _state.value = next
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.ARCADE,
            action = "campaign_stage_clear",
            summary = "Cleared ${stage.sectorName} (+${stage.gemReward} offline GEMs · score=${next.totalScore})",
            outcome = "OK",
        )
        return next
    }

    fun unlockAndEquipCosmetic(
        context: Context,
        unlockId: String,
    ): Result<QazCampaignAndHangarState> {
        val item = HANGAR_CATALOG.firstOrNull { it.unlockId.equals(unlockId.trim(), ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("Unknown Hangar unlock '$unlockId'."))
        val cur = loadState(context)
        val alreadyOwned = item.unlockId in cur.unlockedIds || item.unlockedByDefault
        if (!alreadyOwned && cur.offlineGemBalance < item.requiredGems) {
            return Result.failure(
                IllegalStateException("Need ${item.requiredGems} offline GEMs to unlock ${item.displayName} (have ${cur.offlineGemBalance}).")
            )
        }
        val nextBalance = if (alreadyOwned) cur.offlineGemBalance else cur.offlineGemBalance - item.requiredGems
        val nextUnlocked = cur.unlockedIds + item.unlockId

        // Apply cosmetic to 4K Atlas without touching Mascot Style
        val next = if (item.kind == "SHIP") {
            QazIconAtlasPackCoordinator.setGlobalBubbleShipForm(context, item.atlasAssetId, item.displayName)
            cur.copy(
                offlineGemBalance = nextBalance,
                unlockedIds = nextUnlocked,
                equippedShipUnlockId = item.unlockId,
            )
        } else {
            QazIconAtlasPackCoordinator.setGlobalCombatFx(context, item.atlasAssetId, item.displayName)
            cur.copy(
                offlineGemBalance = nextBalance,
                unlockedIds = nextUnlocked,
                equippedFxUnlockId = item.unlockId,
            )
        }
        saveState(context, next)
        _state.value = next
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.ARCADE,
            action = "hangar_equip",
            summary = "Equipped ${item.displayName} (${item.kind}) · GEM balance=${next.offlineGemBalance}",
            outcome = "OK",
        )
        return Result.success(next)
    }

    fun resetForTest(context: Context): QazCampaignAndHangarState {
        val fresh = QazCampaignAndHangarState()
        saveState(context, fresh)
        _state.value = fresh
        return fresh
    }

    fun formatCliReport(state: QazCampaignAndHangarState): String = buildString {
        appendLine("=== HIDDEN GEMS CAMPAIGN DIRECTOR & SHIP HANGAR (Qphase 28–29) ===")
        appendLine("Campaign : Stage ${state.currentStage}/${CAMPAIGN_STAGES.size} · Cleared=${state.highestClearedStage} · Score=${state.totalScore} · IsolatedApps=${!state.touchesRealDesktopApps}")
        appendLine("Hangar   : Offline GEMs=${state.offlineGemBalance} · Ship=${state.equippedShipUnlockId} · FX=${state.equippedFxUnlockId} · Unlocked=${state.unlockedIds.size}/${HANGAR_CATALOG.size}")
        CAMPAIGN_STAGES.forEach { s ->
            val mark = if (s.stageNumber <= state.highestClearedStage) "[x]" else "[ ]"
            appendLine("  $mark ${s.sectorName} · Boss: ${s.bossName} (${s.bossPhases.size} phase(s)) · +${s.gemReward} GEMs")
        }
        append("Usage: qaz-campaign [status|clear <1..5>|hangar|equip <unlockId>|reset]")
    }

    private fun storeFile(context: Context): File {
        val root = QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT)
        val target = File(root, STORE_REL_PATH)
        target.parentFile?.mkdirs()
        return target
    }

    private fun saveState(context: Context, state: QazCampaignAndHangarState) {
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val root = JSONObject()
            .put("currentStage", state.currentStage)
            .put("highestClearedStage", state.highestClearedStage)
            .put("offlineGemBalance", state.offlineGemBalance)
            .put("totalScore", state.totalScore)
            .put("unlockedIds", JSONArray(state.unlockedIds.sorted()))
            .put("equippedShipUnlockId", state.equippedShipUnlockId)
            .put("equippedFxUnlockId", state.equippedFxUnlockId)
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
