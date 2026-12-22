package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazVirtualDesktopSpace(
    val spaceIndex: Int, // 1..4
    val label: String,
    val shortcutHint: String,
    val pinnedAppIds: List<String>,
    val activeWindowIds: List<String>,
)

data class QazVirtualDesktopState(
    val activeSpaceIndex: Int = 1,
    val spaces: List<QazVirtualDesktopSpace> = QazVirtualDesktopSpacesEngine.DEFAULT_SPACES,
) {
    val activeSpace: QazVirtualDesktopSpace
        get() = spaces.firstOrNull { it.spaceIndex == activeSpaceIndex } ?: spaces.first()
}

/**
 * Qphase 24: Desktop Mode Multi-Workspace Virtual Desktops (Spaces 1–4).
 *
 * Maintains four independent virtual desktop spaces with isolated pinned shortcut lists and
 * active window sets, persisted atomically in Tier 1 sandbox storage with keyboard switching.
 */
object QazVirtualDesktopSpacesEngine {

    private const val STORE_REL_PATH = "desktop/virtual_spaces.json"

    val DEFAULT_SPACES: List<QazVirtualDesktopSpace> = listOf(
        QazVirtualDesktopSpace(
            spaceIndex = 1,
            label = "Primary Workspace",
            shortcutHint = "Ctrl+Alt+1",
            pinnedAppIds = listOf("terminal", "dualfiles", "companion", "settings"),
            activeWindowIds = listOf("win_terminal"),
        ),
        QazVirtualDesktopSpace(
            spaceIndex = 2,
            label = "Dev & Python Lab",
            shortcutHint = "Ctrl+Alt+2",
            pinnedAppIds = listOf("python_ide", "vim_editor", "terminal", "cpp_sandbox"),
            activeWindowIds = listOf("win_python_ide", "win_vim"),
        ),
        QazVirtualDesktopSpace(
            spaceIndex = 3,
            label = "Creative & Audio",
            shortcutHint = "Ctrl+Alt+3",
            pinnedAppIds = listOf("skullgems", "bubble_ocarina", "hidden_gems", "x11_studio"),
            activeWindowIds = emptyList(),
        ),
        QazVirtualDesktopSpace(
            spaceIndex = 4,
            label = "Diagnostics & AI",
            shortcutHint = "Ctrl+Alt+4",
            pinnedAppIds = listOf("companion", "power_hud", "secdev", "browser"),
            activeWindowIds = emptyList(),
        ),
    )

    private val _state = MutableStateFlow(QazVirtualDesktopState())
    val state: StateFlow<QazVirtualDesktopState> = _state.asStateFlow()

    fun loadState(context: Context): QazVirtualDesktopState {
        val file = storeFile(context)
        if (!file.isFile) {
            return _state.value
        }
        val parsed = runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val activeIdx = root.optInt("activeSpaceIndex", 1).coerceIn(1, 4)
            val arr = root.optJSONArray("spaces") ?: JSONArray()
            val loadedSpaces = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val idx = o.optInt("spaceIndex", i + 1).coerceIn(1, 4)
                    add(
                        QazVirtualDesktopSpace(
                            spaceIndex = idx,
                            label = o.optString("label", "Space $idx").ifBlank { "Space $idx" },
                            shortcutHint = o.optString("shortcutHint", "Ctrl+Alt+$idx"),
                            pinnedAppIds = jsonArrayToStrings(o.optJSONArray("pinnedAppIds")),
                            activeWindowIds = jsonArrayToStrings(o.optJSONArray("activeWindowIds")),
                        )
                    )
                }
            }
            val normalized = (1..4).map { idx ->
                loadedSpaces.firstOrNull { it.spaceIndex == idx } ?: DEFAULT_SPACES[idx - 1]
            }
            QazVirtualDesktopState(activeSpaceIndex = activeIdx, spaces = normalized)
        }.getOrElse { QazVirtualDesktopState() }
        _state.value = parsed
        return parsed
    }

    fun switchSpace(context: Context, spaceIndex: Int): QazVirtualDesktopState {
        val clamped = spaceIndex.coerceIn(1, 4)
        val cur = loadState(context)
        val next = cur.copy(activeSpaceIndex = clamped)
        saveState(context, next)
        _state.value = next
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "virtual_space_switch",
            summary = "Switched to Space $clamped (${next.activeSpace.label}) · ${next.activeSpace.pinnedAppIds.size} pinned · ${next.activeSpace.activeWindowIds.size} window(s)",
            outcome = "OK",
        )
        return next
    }

    fun renameSpace(context: Context, spaceIndex: Int, newLabel: String): QazVirtualDesktopState {
        val clamped = spaceIndex.coerceIn(1, 4)
        val clean = newLabel.trim().take(28).ifEmpty { "Space $clamped" }
        val cur = loadState(context)
        val next = cur.copy(
            spaces = cur.spaces.map { if (it.spaceIndex == clamped) it.copy(label = clean) else it },
        )
        saveState(context, next)
        _state.value = next
        return next
    }

    fun pinAppToSpace(context: Context, spaceIndex: Int, appId: String): QazVirtualDesktopState {
        val clamped = spaceIndex.coerceIn(1, 4)
        val cleanApp = appId.trim()
        if (cleanApp.isEmpty()) return loadState(context)
        val cur = loadState(context)
        val next = cur.copy(
            spaces = cur.spaces.map { s ->
                if (s.spaceIndex == clamped) {
                    s.copy(pinnedAppIds = (s.pinnedAppIds + cleanApp).distinct())
                } else {
                    s
                }
            },
        )
        saveState(context, next)
        _state.value = next
        return next
    }

    fun unpinAppFromSpace(context: Context, spaceIndex: Int, appId: String): QazVirtualDesktopState {
        val clamped = spaceIndex.coerceIn(1, 4)
        val cur = loadState(context)
        val next = cur.copy(
            spaces = cur.spaces.map { s ->
                if (s.spaceIndex == clamped) {
                    s.copy(pinnedAppIds = s.pinnedAppIds.filterNot { it.equals(appId.trim(), ignoreCase = true) })
                } else {
                    s
                }
            },
        )
        saveState(context, next)
        _state.value = next
        return next
    }

    fun assignWindowToSpace(context: Context, spaceIndex: Int, windowId: String): QazVirtualDesktopState {
        val clamped = spaceIndex.coerceIn(1, 4)
        val cleanWin = windowId.trim()
        if (cleanWin.isEmpty()) return loadState(context)
        val cur = loadState(context)
        val next = cur.copy(
            spaces = cur.spaces.map { s ->
                val without = s.activeWindowIds.filterNot { it == cleanWin }
                if (s.spaceIndex == clamped) s.copy(activeWindowIds = without + cleanWin) else s.copy(activeWindowIds = without)
            },
        )
        saveState(context, next)
        _state.value = next
        return next
    }

    fun resetToDefaults(context: Context): QazVirtualDesktopState {
        val fresh = QazVirtualDesktopState(activeSpaceIndex = 1, spaces = DEFAULT_SPACES)
        saveState(context, fresh)
        _state.value = fresh
        return fresh
    }

    fun formatCliReport(state: QazVirtualDesktopState): String = buildString {
        appendLine("=== QAZ VIRTUAL DESKTOP SPACES 1–4 (Qphase 24) ===")
        appendLine("Active Space: #${state.activeSpaceIndex} (${state.activeSpace.label})")
        state.spaces.forEach { s ->
            val marker = if (s.spaceIndex == state.activeSpaceIndex) "*" else " "
            appendLine("  $marker [Space ${s.spaceIndex}] ${s.label} (${s.shortcutHint}) · pinned=${s.pinnedAppIds.joinToString(",")} · windows=${s.activeWindowIds.size}")
        }
        append("Usage: qaz-space [list|switch <1..4>|rename <1..4> <label>|pin <1..4> <appId>|unpin <1..4> <appId>|reset]")
    }

    private fun storeFile(context: Context): File {
        val root = QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT)
        val target = File(root, STORE_REL_PATH)
        target.parentFile?.mkdirs()
        return target
    }

    private fun saveState(context: Context, state: QazVirtualDesktopState) {
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val root = JSONObject().put("activeSpaceIndex", state.activeSpaceIndex)
        val arr = JSONArray()
        state.spaces.forEach { s ->
            arr.put(
                JSONObject()
                    .put("spaceIndex", s.spaceIndex)
                    .put("label", s.label)
                    .put("shortcutHint", s.shortcutHint)
                    .put("pinnedAppIds", JSONArray(s.pinnedAppIds))
                    .put("activeWindowIds", JSONArray(s.activeWindowIds))
            )
        }
        root.put("spaces", arr)
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }
}
