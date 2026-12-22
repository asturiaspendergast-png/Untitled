package com.example.qaz.engines

import android.content.Context
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazMuxSplitOrientation(val id: String) {
    HORIZONTAL("horizontal"),
    VERTICAL("vertical"),
}

data class QazMuxPane(
    val paneId: String,
    val title: String,
    val tier: IsolationTier,
    val workingDir: String,
    val weight: Float,
    val splitOrientation: QazMuxSplitOrientation,
)

data class QazMuxTab(
    val tabId: String,
    val label: String,
    val activePaneId: String,
    val panes: List<QazMuxPane>,
)

data class QazMuxWorkspaceState(
    val activeTabId: String,
    val tabs: List<QazMuxTab>,
    val recoveredFromCorruption: Boolean = false,
)

data class QazMuxAuditReport(
    val tabCount: Int,
    val totalPaneCount: Int,
    val maxTabsCeiling: Int,
    val maxPanesPerTabCeiling: Int,
    val persistenceRoundTripPassed: Boolean,
    val ceilingGuardPassed: Boolean,
    val sessionFileName: String,
    val durationMicros: Long,
) {
    val allPassed: Boolean get() = persistenceRoundTripPassed && ceilingGuardPassed && tabCount >= 1
}

/**
 * QE.0211–QE.0220 [term_mux]: Multi-Pane Terminal Tiling & Tab Session Persistence Engine.
 *
 * 100% native QAZ workspace multiplexer with bounded tab/pane ceilings (`<= 6` tabs, `<= 4` panes
 * per tab), horizontal/vertical splits, canonical L1–L4 tier bindings, and crash-safe atomic JSON
 * session persistence with automatic corruption recovery in Tier 1.
 */
object QazTerminalMuxSessionEngine {

    const val SCHEMA_VERSION: String = "qaz-term-mux-v1"
    const val MAX_TABS: Int = 6
    const val MAX_PANES_PER_TAB: Int = 4
    const val MAX_TITLE_CHARS: Int = 32
    private const val SESSION_FILE = "qe_terminal_mux_sessions.json"

    private fun sessionFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), SESSION_FILE)

    fun defaultWorkspace(): QazMuxWorkspaceState {
        val primaryPane = QazMuxPane(
            paneId = "pane_1",
            title = "Dev Shell (L3)",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            workingDir = "notes",
            weight = 1.0f,
            splitOrientation = QazMuxSplitOrientation.VERTICAL,
        )
        val defaultTab = QazMuxTab(
            tabId = "tab_1",
            label = "Workbench",
            activePaneId = primaryPane.paneId,
            panes = listOf(primaryPane),
        )
        return QazMuxWorkspaceState(
            activeTabId = defaultTab.tabId,
            tabs = listOf(defaultTab),
            recoveredFromCorruption = false,
        )
    }

    fun loadWorkspace(context: Context): QazMuxWorkspaceState {
        val (json, recovered) = QazAtomicPersistenceEngine.readJsonOrRecover(sessionFile(context)) {
            toJson(defaultWorkspace())
        }
        return fromJson(json, recovered)
    }

    fun saveWorkspace(context: Context, state: QazMuxWorkspaceState): QazAtomicWriteResult {
        val normalized = normalizeWeights(state)
        return QazAtomicPersistenceEngine.writeJsonAtomic(sessionFile(context), toJson(normalized))
    }

    fun createTab(
        context: Context,
        label: String,
        tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    ): Result<QazMuxWorkspaceState> {
        val current = loadWorkspace(context)
        if (current.tabs.size >= MAX_TABS) {
            return Result.failure(IllegalStateException("Tab ceiling reached ($MAX_TABS max tabs)"))
        }
        val cleanLabel = label.trim().ifEmpty { "Shell ${current.tabs.size + 1}" }.take(MAX_TITLE_CHARS)
        val tabIdx = generateNextId(current.tabs.map { it.tabId }, "tab_")
        val paneId = "pane_${tabIdx}_1"
        val newTab = QazMuxTab(
            tabId = "tab_$tabIdx",
            label = cleanLabel,
            activePaneId = paneId,
            panes = listOf(
                QazMuxPane(
                    paneId = paneId,
                    title = "$cleanLabel (${tier.name.take(6)})",
                    tier = tier,
                    workingDir = ".",
                    weight = 1.0f,
                    splitOrientation = QazMuxSplitOrientation.VERTICAL,
                ),
            ),
        )
        val updated = current.copy(
            activeTabId = newTab.tabId,
            tabs = current.tabs + newTab,
        )
        saveWorkspace(context, updated)
        return Result.success(updated)
    }

    fun splitActiveTab(
        context: Context,
        orientation: QazMuxSplitOrientation,
        tier: IsolationTier = IsolationTier.TIER_4_PYTHON_STORAGE,
    ): Result<QazMuxWorkspaceState> {
        val current = loadWorkspace(context)
        val target = current.tabs.firstOrNull { it.tabId == current.activeTabId } ?: current.tabs.first()
        if (target.panes.size >= MAX_PANES_PER_TAB) {
            return Result.failure(IllegalStateException("Pane ceiling reached ($MAX_PANES_PER_TAB panes/tab)"))
        }
        val nextNum = generateNextId(target.panes.map { it.paneId }, "pane_")
        val newPane = QazMuxPane(
            paneId = "pane_$nextNum",
            title = "Split ${orientation.id} #$nextNum",
            tier = tier,
            workingDir = ".",
            weight = 1.0f / (target.panes.size + 1),
            splitOrientation = orientation,
        )
        val updatedTab = target.copy(
            activePaneId = newPane.paneId,
            panes = target.panes + newPane,
        )
        val updated = normalizeWeights(
            current.copy(
                tabs = current.tabs.map { if (it.tabId == target.tabId) updatedTab else it },
            ),
        )
        saveWorkspace(context, updated)
        return Result.success(updated)
    }

    fun closePane(context: Context, tabId: String, paneId: String): Result<QazMuxWorkspaceState> {
        val current = loadWorkspace(context)
        val target = current.tabs.firstOrNull { it.tabId == tabId }
            ?: return Result.failure(IllegalArgumentException("Unknown tab '$tabId'"))
        if (target.panes.size <= 1) {
            return Result.failure(IllegalStateException("Cannot close final pane in tab '$tabId'"))
        }
        val remaining = target.panes.filterNot { it.paneId == paneId }
        if (remaining.size == target.panes.size) {
            return Result.failure(IllegalArgumentException("Unknown pane '$paneId'"))
        }
        val nextActive = if (target.activePaneId == paneId) remaining.first().paneId else target.activePaneId
        val updatedTab = target.copy(activePaneId = nextActive, panes = remaining)
        val updated = normalizeWeights(
            current.copy(tabs = current.tabs.map { if (it.tabId == tabId) updatedTab else it }),
        )
        saveWorkspace(context, updated)
        return Result.success(updated)
    }

    fun resetWorkspace(context: Context): QazMuxWorkspaceState {
        val def = defaultWorkspace()
        saveWorkspace(context, def)
        return def
    }

    fun runMuxAudit(context: Context): QazMuxAuditReport {
        val startNs = System.nanoTime()
        val original = loadWorkspace(context)

        // Exercise split -> ceiling guard -> reload round-trip on a fresh state, then restore cleanly
        var working = resetWorkspace(context)
        repeat(MAX_PANES_PER_TAB - 1) { idx ->
            val orient = if (idx % 2 == 0) QazMuxSplitOrientation.VERTICAL else QazMuxSplitOrientation.HORIZONTAL
            working = splitActiveTab(context, orient, IsolationTier.TIER_4_PYTHON_STORAGE).getOrThrow()
        }
        val overflowBlocked = splitActiveTab(context, QazMuxSplitOrientation.VERTICAL).isFailure
        val reloaded = loadWorkspace(context)
        val roundTripOk = reloaded.tabs.size == working.tabs.size &&
            reloaded.tabs.first().panes.size == MAX_PANES_PER_TAB

        // Keep a clean 2-pane split layout persisted if workspace had only 1 default pane, else restore original
        val finalState = if (original.tabs.size == 1 && original.tabs.first().panes.size == 1) {
            resetWorkspace(context)
            splitActiveTab(context, QazMuxSplitOrientation.VERTICAL, IsolationTier.TIER_4_PYTHON_STORAGE).getOrElse { defaultWorkspace() }
        } else {
            saveWorkspace(context, original)
            original
        }

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        val totalPanes = finalState.tabs.sumOf { it.panes.size }

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.TERMINAL,
            action = "qe0211_term_mux_audit",
            summary = "Terminal Mux audit: tabs=${finalState.tabs.size}/$MAX_TABS, panes=$totalPanes, ceilingGuard=$overflowBlocked, roundTrip=$roundTripOk",
            outcome = if (roundTripOk && overflowBlocked) "OK" else "WARN",
        )

        return QazMuxAuditReport(
            tabCount = finalState.tabs.size,
            totalPaneCount = totalPanes,
            maxTabsCeiling = MAX_TABS,
            maxPanesPerTabCeiling = MAX_PANES_PER_TAB,
            persistenceRoundTripPassed = roundTripOk,
            ceilingGuardPassed = overflowBlocked,
            sessionFileName = SESSION_FILE,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazMuxAuditReport, state: QazMuxWorkspaceState): String = buildString {
        appendLine("=== Q EVOLUTION ERA 3 (QE.0211–QE.0220) — NATIVE TERMINAL MUX ENGINE ===")
        appendLine("Session    : ${report.tabCount}/${report.maxTabsCeiling} tabs · ${report.totalPaneCount} panes (max ${report.maxPanesPerTabCeiling}/tab)")
        appendLine("Active Tab : ${state.activeTabId} · Persistence=${report.persistenceRoundTripPassed} · CeilingGuard=${report.ceilingGuardPassed}")
        state.tabs.forEach { tab ->
            appendLine("  [${tab.tabId}] ${tab.label} (active=${tab.activePaneId}, panes=${tab.panes.size})")
            tab.panes.forEach { pane ->
                appendLine("    - ${pane.paneId}: ${pane.title} [${pane.tier.name}] weight=${"%.2f".format(pane.weight)} (${pane.splitOrientation.id})")
            }
        }
        appendLine("Storage    : L1/evolution/${report.sessionFileName} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-mux [audit | status | split <v|h> | new-tab <label> | reset]")
    }

    private fun normalizeWeights(state: QazMuxWorkspaceState): QazMuxWorkspaceState =
        state.copy(
            tabs = state.tabs.map { tab ->
                val count = tab.panes.size.coerceAtLeast(1)
                val equalWeight = 1.0f / count.toFloat()
                tab.copy(panes = tab.panes.map { it.copy(weight = equalWeight) })
            },
        )

    private fun generateNextId(existing: List<String>, prefix: String): Int {
        val used = existing.mapNotNull { it.removePrefix(prefix).substringBefore('_').toIntOrNull() }.toSet()
        var candidate = 1
        while (candidate in used) candidate++
        return candidate
    }

    private fun toJson(state: QazMuxWorkspaceState): JSONObject {
        val tabsArr = JSONArray()
        state.tabs.forEach { tab ->
            val panesArr = JSONArray()
            tab.panes.forEach { p ->
                panesArr.put(
                    JSONObject()
                        .put("paneId", p.paneId)
                        .put("title", p.title)
                        .put("tier", p.tier.name)
                        .put("workingDir", p.workingDir)
                        .put("weight", p.weight.toDouble())
                        .put("orientation", p.splitOrientation.id),
                )
            }
            tabsArr.put(
                JSONObject()
                    .put("tabId", tab.tabId)
                    .put("label", tab.label)
                    .put("activePaneId", tab.activePaneId)
                    .put("panes", panesArr),
            )
        }
        return JSONObject()
            .put("schema", SCHEMA_VERSION)
            .put("activeTabId", state.activeTabId)
            .put("tabs", tabsArr)
            .put("updatedAtMs", System.currentTimeMillis())
    }

    private fun fromJson(json: JSONObject, recovered: Boolean): QazMuxWorkspaceState {
        val tabsArr = json.optJSONArray("tabs") ?: return defaultWorkspace().copy(recoveredFromCorruption = true)
        val tabs = mutableListOf<QazMuxTab>()
        for (i in 0 until tabsArr.length().coerceAtMost(MAX_TABS)) {
            val tObj = tabsArr.optJSONObject(i) ?: continue
            val panesArr = tObj.optJSONArray("panes") ?: continue
            val panes = mutableListOf<QazMuxPane>()
            for (j in 0 until panesArr.length().coerceAtMost(MAX_PANES_PER_TAB)) {
                val pObj = panesArr.optJSONObject(j) ?: continue
                val tier = runCatching { IsolationTier.valueOf(pObj.optString("tier", "")) }
                    .getOrDefault(IsolationTier.TIER_3_DEV_WORKFLOW)
                val orient = if (pObj.optString("orientation") == QazMuxSplitOrientation.HORIZONTAL.id) {
                    QazMuxSplitOrientation.HORIZONTAL
                } else {
                    QazMuxSplitOrientation.VERTICAL
                }
                panes += QazMuxPane(
                    paneId = pObj.optString("paneId", "pane_${j + 1}"),
                    title = pObj.optString("title", "Pane ${j + 1}").take(MAX_TITLE_CHARS),
                    tier = tier,
                    workingDir = pObj.optString("workingDir", "."),
                    weight = pObj.optDouble("weight", 1.0).toFloat().coerceIn(0.1f, 1.0f),
                    splitOrientation = orient,
                )
            }
            if (panes.isNotEmpty()) {
                val tabId = tObj.optString("tabId", "tab_${i + 1}")
                val activePane = tObj.optString("activePaneId", panes.first().paneId)
                tabs += QazMuxTab(
                    tabId = tabId,
                    label = tObj.optString("label", "Tab ${i + 1}").take(MAX_TITLE_CHARS),
                    activePaneId = if (panes.any { it.paneId == activePane }) activePane else panes.first().paneId,
                    panes = panes,
                )
            }
        }
        if (tabs.isEmpty()) return defaultWorkspace().copy(recoveredFromCorruption = true)
        val activeTab = json.optString("activeTabId", tabs.first().tabId)
        return QazMuxWorkspaceState(
            activeTabId = if (tabs.any { it.tabId == activeTab }) activeTab else tabs.first().tabId,
            tabs = tabs,
            recoveredFromCorruption = recovered,
        )
    }
}
