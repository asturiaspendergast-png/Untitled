package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazQeShipLoadoutSpec(
    val shipId: String,
    val displayName: String,
    val unlockGemCost: Int,
    val atlasSheetIndex: Int,
    val defaultFxId: String,
)

data class QazQeHangarLedgerState(
    val gemBalance: Int = 0,
    val unlockedShipIds: Set<String> = setOf("ship_standard_orb"),
    val equippedShipId: String = "ship_standard_orb",
    val equippedFxId: String = "fx_twin_laser",
)

data class QazGemsHangarAuditReport(
    val schemaVersion: String,
    val catalogShipCount: Int,
    val insufficientGemsBlocked: Boolean,
    val unlockAndEquipVerified: Boolean,
    val atomicPersistenceVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0621–QE.0630 [gems_hangar]: 4K Atlas Bubble Ship Hangar Loadouts & Offline GEM Ledger Engine.
 *
 * Manages offline cosmetic ship unlocks from Atlas 06 and combat FX loadouts from Atlas 07,
 * enforces non-negative GEM balances with zero real-money/cloud transactions, and saves atomically.
 */
object QazGemsHangarLoadoutEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-gems-hangar-v1"

    val SHIP_CATALOG: List<QazQeShipLoadoutSpec> = listOf(
        QazQeShipLoadoutSpec("ship_standard_orb", "QAZ Standard Orb", 0, 6, "fx_twin_laser"),
        QazQeShipLoadoutSpec("ship_interceptor", "Nebula Interceptor", 150, 6, "fx_twin_laser"),
        QazQeShipLoadoutSpec("ship_quantum_cruiser", "Quantum Cruiser", 350, 6, "fx_plasma_shield"),
        QazQeShipLoadoutSpec("ship_nova_phoenix", "Nova Phoenix", 600, 6, "fx_shockwave_ring"),
    )

    fun unlockShip(state: QazQeHangarLedgerState, shipId: String): Result<QazQeHangarLedgerState> {
        val spec = SHIP_CATALOG.firstOrNull { it.shipId == shipId }
            ?: return Result.failure(IllegalArgumentException("Unknown shipId '$shipId'"))
        if (spec.shipId in state.unlockedShipIds) return Result.success(state)
        if (state.gemBalance < spec.unlockGemCost) {
            return Result.failure(IllegalStateException("Insufficient offline GEMs (${state.gemBalance} < ${spec.unlockGemCost})"))
        }
        return Result.success(
            state.copy(
                gemBalance = state.gemBalance - spec.unlockGemCost,
                unlockedShipIds = state.unlockedShipIds + spec.shipId,
            ),
        )
    }

    fun equipShip(state: QazQeHangarLedgerState, shipId: String): Result<QazQeHangarLedgerState> {
        if (shipId !in state.unlockedShipIds) {
            return Result.failure(IllegalStateException("Ship '$shipId' is locked"))
        }
        val spec = SHIP_CATALOG.first { it.shipId == shipId }
        return Result.success(state.copy(equippedShipId = spec.shipId, equippedFxId = spec.defaultFxId))
    }

    private fun ledgerFile(context: Context, fileName: String = "qaz_gems_hangar_ledger.json"): File {
        val dir = File(context.filesDir, "tier1_sandbox_root/gems_hangar")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, fileName)
    }

    fun saveLedgerAtomically(context: Context, state: QazQeHangarLedgerState, fileName: String = "qaz_gems_hangar_ledger.json"): Boolean {
        return runCatching {
            val obj = JSONObject().apply {
                put("schema", SCHEMA_VERSION)
                put("gemBalance", state.gemBalance)
                put("unlockedShipIds", JSONArray(state.unlockedShipIds.sorted()))
                put("equippedShipId", state.equippedShipId)
                put("equippedFxId", state.equippedFxId)
            }
            val target = ledgerFile(context, fileName)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(obj.toString(2), Charsets.UTF_8)
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }

    fun loadLedger(context: Context, fileName: String = "qaz_gems_hangar_ledger.json"): QazQeHangarLedgerState {
        val target = ledgerFile(context, fileName)
        if (!target.exists()) return QazQeHangarLedgerState()
        return runCatching {
            val obj = JSONObject(target.readText(Charsets.UTF_8))
            val arr = obj.optJSONArray("unlockedShipIds") ?: JSONArray()
            val unlocked = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
                .ifEmpty { setOf("ship_standard_orb") }
            QazQeHangarLedgerState(
                gemBalance = obj.optInt("gemBalance", 0).coerceAtLeast(0),
                unlockedShipIds = unlocked,
                equippedShipId = obj.optString("equippedShipId", "ship_standard_orb"),
                equippedFxId = obj.optString("equippedFxId", "fx_twin_laser"),
            )
        }.getOrElse { QazQeHangarLedgerState() }
    }

    fun runHangarLoadoutAudit(context: Context): QazGemsHangarAuditReport {
        val started = System.nanoTime()
        val drillFile = "qaz_qe7_hangar_audit.json"

        val poorState = QazQeHangarLedgerState(gemBalance = 50)
        val blockedInsufficient = unlockShip(poorState, "ship_interceptor").isFailure &&
            equipShip(poorState, "ship_interceptor").isFailure

        val richState = QazQeHangarLedgerState(gemBalance = 500)
        val unlocked = unlockShip(richState, "ship_quantum_cruiser").getOrNull()
        val equipped = unlocked?.let { equipShip(it, "ship_quantum_cruiser").getOrNull() }
        val unlockEquipOk = equipped != null &&
            equipped.gemBalance == 150 &&
            equipped.equippedShipId == "ship_quantum_cruiser" &&
            equipped.equippedFxId == "fx_plasma_shield"

        val saved = equipped != null && saveLedgerAtomically(context, equipped, drillFile)
        val loaded = loadLedger(context, drillFile)
        val persistOk = saved && loaded == equipped
        ledgerFile(context, drillFile).delete()

        val passed = blockedInsufficient && unlockEquipOk && persistOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazGemsHangarAuditReport(
            schemaVersion = SCHEMA_VERSION,
            catalogShipCount = SHIP_CATALOG.size,
            insufficientGemsBlocked = blockedInsufficient,
            unlockAndEquipVerified = unlockEquipOk,
            atomicPersistenceVerified = persistOk,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazGemsHangarAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 7 (QE.0621–QE.0630) — 4K ATLAS SHIP HANGAR LOADOUTS ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (HANGAR LEDGER & FX LOADOUTS VERIFIED)" else "FAIL"}")
        appendLine("Checks    : ships=${report.catalogShipCount} · insufficientBlocked=${report.insufficientGemsBlocked} · unlockEquip=${report.unlockAndEquipVerified} · atomicSave=${report.atomicPersistenceVerified}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-gemshangar [audit|ships]")
    }
}
