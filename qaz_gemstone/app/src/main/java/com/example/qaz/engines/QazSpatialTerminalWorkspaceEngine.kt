package com.example.qaz.engines

import com.example.qaz.model.IsolationTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Spatial Terminal Workspace Engine — Phase 1..4 native Kotlin/Compose spatial engine.
 *
 * Implements the Infinite 2D Command Canvas architecture for QAZ GEMSTONE:
 * - Infinite 2D coordinate node tree with magnetic non-overlapping auto-tiling
 * - Visual piping (`| spawn [title]`) connecting parent prompts to child nodes via edges
 * - Keyboard-driven spatial navigation (`Alt+H/J/K/L` directional jumping + quick search)
 * - Semantic Zoom Level-of-Detail (`>= 60%` Full Terminal vs `< 60%` Live Status Cards)
 * - Cluster collapse / archive of descendant branches
 * - Cross-device serializable JSON state tree + Mobile single-node swipe-glide continuity
 */
enum class SpatialDirection(val shortcut: String, val label: String) {
    LEFT("Alt+H", "Left"),
    DOWN("Alt+J", "Down"),
    UP("Alt+K", "Up"),
    RIGHT("Alt+L", "Right"),
}

enum class SpatialNodeStatus(val label: String) {
    IDLE("IDLE"),
    RUNNING("RUN"),
    SUCCESS("OK"),
    ERROR("ERR"),
}

enum class SpatialZoomLod(val label: String) {
    FULL_TERMINAL("100% Full Terminal"),
    STATUS_CARD("50% Status Cards"),
}

data class QazSpatialNode(
    val id: String,
    val title: String,
    val parentId: String? = null,
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 280f,
    val height: Float = 190f,
    val command: String = "qaz-info",
    val status: SpatialNodeStatus = SpatialNodeStatus.SUCCESS,
    val tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
    val cpuPulsePercent: Int = 12,
    val trailingLines: List<String> = emptyList(),
    val collapsed: Boolean = false,
    val pipeLabel: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f
}

data class QazSpatialEdge(
    val id: String,
    val fromNodeId: String,
    val toNodeId: String,
    val label: String = "| spawn",
)

data class QazSpatialWorkspaceState(
    val nodes: List<QazSpatialNode> = emptyList(),
    val edges: List<QazSpatialEdge> = emptyList(),
    val activeNodeId: String = "node_root",
    val zoom: Float = 1.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val mobileSwipeMode: Boolean = false,
    val lastEvent: String = "Spatial Canvas ready · Use `cmd | spawn [title]` or Alt+H/J/K/L",
) {
    val semanticLod: SpatialZoomLod
        get() = if (zoom < 0.60f) SpatialZoomLod.STATUS_CARD else SpatialZoomLod.FULL_TERMINAL

    fun visibleNodes(): List<QazSpatialNode> {
        val byId = nodes.associateBy { it.id }
        return nodes.filter { node ->
            var parent = node.parentId?.let { byId[it] }
            var hidden = false
            var depthGuard = 0
            while (parent != null && depthGuard < 32) {
                if (parent.collapsed) {
                    hidden = true
                    break
                }
                parent = parent.parentId?.let { byId[it] }
                depthGuard++
            }
            !hidden
        }
    }

    fun visibleEdges(): List<QazSpatialEdge> {
        val visibleIds = visibleNodes().map { it.id }.toSet()
        return edges.filter { it.fromNodeId in visibleIds && it.toNodeId in visibleIds }
    }

    fun activeNode(): QazSpatialNode? = nodes.firstOrNull { it.id == activeNodeId } ?: nodes.firstOrNull()

    fun descendantCount(nodeId: String): Int {
        val childrenByParent = nodes.groupBy { it.parentId }
        val stack = ArrayDeque<String>()
        stack.add(nodeId)
        var count = 0
        val visited = hashSetOf(nodeId)
        while (stack.isNotEmpty()) {
            val cur = stack.removeFirst()
            for (child in childrenByParent[cur].orEmpty()) {
                if (visited.add(child.id)) {
                    count++
                    stack.add(child.id)
                }
            }
        }
        return count
    }
}

class QazSpatialTerminalWorkspaceController {
    private var nextSeq = 1
    private val _state = MutableStateFlow(defaultInitialState())
    val state: StateFlow<QazSpatialWorkspaceState> = _state.asStateFlow()

    private fun defaultInitialState(): QazSpatialWorkspaceState {
        val root = QazSpatialNode(
            id = "node_root",
            title = "Primary Shell",
            parentId = null,
            x = 24f,
            y = 32f,
            command = "qaz-info",
            status = SpatialNodeStatus.SUCCESS,
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            cpuPulsePercent = 14,
            trailingLines = listOf(
                "QAZ Gemstone Rootless Shell · L2",
                "Tip: pipe any output with `ls -la | spawn Files`",
                "Zoom <= 60% for Live Status Cards · Alt+HJKL to jump",
            ),
        )
        return QazSpatialWorkspaceState(
            nodes = listOf(root),
            edges = emptyList(),
            activeNodeId = root.id,
            zoom = 1.0f,
        )
    }

    fun reset() {
        nextSeq = 1
        _state.value = defaultInitialState()
    }

    fun updateActiveNodeTranscript(
        command: String,
        output: String,
        tier: IsolationTier,
        exitCode: Int = 0,
    ) {
        val lines = output.lines().map { it.trimEnd() }.filter { it.isNotBlank() }.takeLast(6)
        _state.update { current ->
            val targetId = current.activeNodeId
            val updated = current.nodes.map { node ->
                if (node.id == targetId) {
                    node.copy(
                        command = command.ifBlank { node.command },
                        tier = tier,
                        status = if (exitCode == 0) SpatialNodeStatus.SUCCESS else SpatialNodeStatus.ERROR,
                        cpuPulsePercent = (10 + (lines.size * 7)).coerceIn(8, 88),
                        trailingLines = if (lines.isNotEmpty()) lines else node.trailingLines,
                    )
                } else {
                    node
                }
            }
            current.copy(nodes = updated)
        }
    }

    /**
     * Spawns a child node connected to [parentId] (or current active node) using
     * magnetic non-overlapping auto-tiling placement.
     */
    fun spawnChildNode(
        title: String,
        command: String,
        pipedOutput: String,
        tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
        parentId: String? = null,
        pipeLabel: String = "| spawn",
    ): QazSpatialNode {
        val current = _state.value
        val parent = current.nodes.firstOrNull { it.id == (parentId ?: current.activeNodeId) }
            ?: current.nodes.first()
        val id = "node_${nextSeq++}"
        val cleanTitle = title.trim().ifBlank { "Spawn #$nextSeq" }.take(36)
        val width = 280f
        val height = 190f
        val (slotX, slotY) = computeMagneticSlot(
            parent = parent,
            existingNodes = current.nodes,
            width = width,
            height = height,
        )
        val lines = pipedOutput
            .lines()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .takeLast(8)
            .ifEmpty { listOf("(spawned empty stream)") }

        val child = QazSpatialNode(
            id = id,
            title = cleanTitle,
            parentId = parent.id,
            x = slotX,
            y = slotY,
            width = width,
            height = height,
            command = command.trim().ifBlank { "| spawn $cleanTitle" },
            status = SpatialNodeStatus.SUCCESS,
            tier = tier,
            cpuPulsePercent = (14 + (lines.size * 6)).coerceIn(10, 92),
            trailingLines = lines,
            collapsed = false,
            pipeLabel = pipeLabel,
        )
        val edge = QazSpatialEdge(
            id = "edge_${parent.id}_${child.id}",
            fromNodeId = parent.id,
            toNodeId = child.id,
            label = pipeLabel,
        )
        _state.update { st ->
            // Ensure parent is expanded so newly spawned child is visible
            val expandedNodes = st.nodes.map { if (it.id == parent.id) it.copy(collapsed = false) else it }
            st.copy(
                nodes = expandedNodes + child,
                edges = st.edges + edge,
                activeNodeId = child.id,
                panX = -child.x + 24f,
                panY = -child.y + 24f,
                lastEvent = "Spawned '${child.title}' beside '${parent.title}' ($pipeLabel)",
            )
        }
        return child
    }

    /**
     * Magnetic auto-tiling solver: snaps new child cleanly to the right of parent first,
     * then checks vertically stacked sibling slots and spirals outward with strict
     * zero-overlap AABB collision avoidance.
     */
    fun computeMagneticSlot(
        parent: QazSpatialNode,
        existingNodes: List<QazSpatialNode>,
        width: Float = 280f,
        height: Float = 190f,
    ): Pair<Float, Float> {
        val gutterX = 64f
        val gutterY = 36f
        val baseX = parent.x + parent.width + gutterX
        val baseY = parent.y

        // Candidate slots: direct right, then cascading siblings below/above, then next column right
        val candidates = buildList {
            for (col in 0..4) {
                val cx = baseX + col * (width + gutterX)
                add(cx to baseY)
                for (step in 1..8) {
                    add(cx to (baseY + step * (height + gutterY)))
                    val upY = baseY - step * (height + gutterY)
                    if (upY >= 16f) add(cx to upY)
                }
            }
        }

        val pad = 16f
        for ((cx, cy) in candidates) {
            val overlaps = existingNodes.any { other ->
                cx < other.x + other.width + pad &&
                    cx + width + pad > other.x &&
                    cy < other.y + other.height + pad &&
                    cy + height + pad > other.y
            }
            if (!overlaps) return cx to cy
        }
        val maxX = existingNodes.maxOfOrNull { it.x + it.width } ?: baseX
        return (maxX + gutterX) to baseY
    }

    fun focusNode(nodeId: String): QazSpatialNode? {
        val target = _state.value.nodes.firstOrNull { it.id == nodeId } ?: return null
        _state.update { st ->
            st.copy(
                activeNodeId = target.id,
                panX = -target.x + 24f,
                panY = -target.y + 24f,
                lastEvent = "Focused '${target.title}' (${target.x.toInt()}, ${target.y.toInt()})",
            )
        }
        return target
    }

    /**
     * Directional keyboard jumping (`Alt+H/J/K/L`) across the 2D coordinate graph.
     */
    fun jumpDirection(direction: SpatialDirection): QazSpatialNode? {
        val st = _state.value
        val visible = st.visibleNodes()
        val current = visible.firstOrNull { it.id == st.activeNodeId } ?: visible.firstOrNull() ?: return null
        val candidates = visible.filter { it.id != current.id }.filter { candidate ->
            val dx = candidate.centerX - current.centerX
            val dy = candidate.centerY - current.centerY
            when (direction) {
                SpatialDirection.LEFT -> dx < -20f
                SpatialDirection.RIGHT -> dx > 20f
                SpatialDirection.UP -> dy < -20f
                SpatialDirection.DOWN -> dy > 20f
            }
        }
        val best = candidates.minByOrNull { candidate ->
            val dx = candidate.centerX - current.centerX
            val dy = candidate.centerY - current.centerY
            // Weight perpendicular deviation higher so cardinal jumps prefer aligned nodes
            val primary = when (direction) {
                SpatialDirection.LEFT, SpatialDirection.RIGHT -> abs(dx)
                SpatialDirection.UP, SpatialDirection.DOWN -> abs(dy)
            }
            val secondary = when (direction) {
                SpatialDirection.LEFT, SpatialDirection.RIGHT -> abs(dy)
                SpatialDirection.UP, SpatialDirection.DOWN -> abs(dx)
            }
            primary + (secondary * 1.85f) + hypot(dx, dy) * 0.1f
        } ?: return null

        _state.update { cur ->
            cur.copy(
                activeNodeId = best.id,
                panX = -best.x + 24f,
                panY = -best.y + 24f,
                lastEvent = "${direction.shortcut} jumped to '${best.title}'",
            )
        }
        return best
    }

    fun setZoom(zoom: Float) {
        val clamped = zoom.coerceIn(0.35f, 1.40f)
        _state.update { st ->
            val nextLod = if (clamped < 0.60f) SpatialZoomLod.STATUS_CARD else SpatialZoomLod.FULL_TERMINAL
            st.copy(
                zoom = clamped,
                lastEvent = "Zoom ${(clamped * 100).toInt()}% · ${nextLod.label}",
            )
        }
    }

    fun toggleSemanticZoomPreset() {
        val cur = _state.value.zoom
        setZoom(if (cur >= 0.60f) 0.50f else 1.0f)
    }

    fun panBy(dx: Float, dy: Float) {
        _state.update { st ->
            st.copy(panX = st.panX + dx, panY = st.panY + dy)
        }
    }

    fun centerOnActive() {
        val active = _state.value.activeNode() ?: return
        _state.update { st ->
            st.copy(
                panX = -active.x + 24f,
                panY = -active.y + 24f,
                lastEvent = "Centered on '${active.title}'",
            )
        }
    }

    fun toggleClusterCollapse(nodeId: String = _state.value.activeNodeId): Boolean {
        val target = _state.value.nodes.firstOrNull { it.id == nodeId } ?: return false
        val nextCollapsed = !target.collapsed
        _state.update { st ->
            st.copy(
                nodes = st.nodes.map { if (it.id == nodeId) it.copy(collapsed = nextCollapsed) else it },
                lastEvent = if (nextCollapsed) {
                    "Collapsed cluster under '${target.title}' (${st.descendantCount(nodeId)} archived)"
                } else {
                    "Expanded cluster under '${target.title}'"
                },
            )
        }
        return nextCollapsed
    }

    fun removeNode(nodeId: String): Boolean {
        val st = _state.value
        if (st.nodes.size <= 1 || nodeId == "node_root") return false
        val toRemove = hashSetOf(nodeId)
        val childrenByParent = st.nodes.groupBy { it.parentId }
        val stack = ArrayDeque<String>()
        stack.add(nodeId)
        while (stack.isNotEmpty()) {
            val cur = stack.removeFirst()
            for (child in childrenByParent[cur].orEmpty()) {
                if (toRemove.add(child.id)) stack.add(child.id)
            }
        }
        val remaining = st.nodes.filterNot { it.id in toRemove }
        val remainingEdges = st.edges.filterNot { it.fromNodeId in toRemove || it.toNodeId in toRemove }
        val nextActive = if (st.activeNodeId in toRemove) remaining.first().id else st.activeNodeId
        _state.update {
            it.copy(
                nodes = remaining,
                edges = remainingEdges,
                activeNodeId = nextActive,
                lastEvent = "Archived ${toRemove.size} spatial node(s)",
            )
        }
        return true
    }

    fun toggleMobileSwipeMode() {
        _state.update { st ->
            val next = !st.mobileSwipeMode
            st.copy(
                mobileSwipeMode = next,
                lastEvent = if (next) "Mobile Swipe-Glide Viewport enabled" else "2D Spatial Canvas enabled",
            )
        }
    }

    fun swipeNode(delta: Int): QazSpatialNode? {
        val visible = _state.value.visibleNodes()
        if (visible.isEmpty()) return null
        val idx = visible.indexOfFirst { it.id == _state.value.activeNodeId }.coerceAtLeast(0)
        val nextIdx = ((idx + delta) % visible.size + visible.size) % visible.size
        return focusNode(visible[nextIdx].id)
    }

    fun searchNodes(query: String): List<QazSpatialNode> {
        val q = query.trim()
        val visible = _state.value.visibleNodes()
        if (q.isEmpty()) return visible
        return visible.filter { node ->
            node.title.contains(q, ignoreCase = true) ||
                node.command.contains(q, ignoreCase = true) ||
                node.trailingLines.any { it.contains(q, ignoreCase = true) }
        }
    }

    /**
     * Cross-device continuity JSON serializer (portable state tree).
     */
    fun serializeStateJson(): String {
        val st = _state.value
        val root = JSONObject()
        root.put("schema", "qaz-spatial-workspace-v1")
        root.put("activeNodeId", st.activeNodeId)
        root.put("zoom", st.zoom.toDouble())
        root.put("panX", st.panX.toDouble())
        root.put("panY", st.panY.toDouble())
        root.put("mobileSwipeMode", st.mobileSwipeMode)

        val nodesArr = JSONArray()
        st.nodes.forEach { n ->
            val obj = JSONObject()
            obj.put("id", n.id)
            obj.put("title", n.title)
            if (n.parentId != null) obj.put("parentId", n.parentId)
            obj.put("x", n.x.toDouble())
            obj.put("y", n.y.toDouble())
            obj.put("width", n.width.toDouble())
            obj.put("height", n.height.toDouble())
            obj.put("command", n.command)
            obj.put("status", n.status.name)
            obj.put("tier", n.tier.level)
            obj.put("cpuPulsePercent", n.cpuPulsePercent)
            obj.put("collapsed", n.collapsed)
            obj.put("pipeLabel", n.pipeLabel)
            val linesArr = JSONArray()
            n.trailingLines.forEach { linesArr.put(it) }
            obj.put("trailingLines", linesArr)
            nodesArr.put(obj)
        }
        root.put("nodes", nodesArr)

        val edgesArr = JSONArray()
        st.edges.forEach { e ->
            val obj = JSONObject()
            obj.put("id", e.id)
            obj.put("fromNodeId", e.fromNodeId)
            obj.put("toNodeId", e.toNodeId)
            obj.put("label", e.label)
            edgesArr.put(obj)
        }
        root.put("edges", edgesArr)
        return root.toString(2)
    }

    fun deserializeStateJson(rawJson: String): Result<QazSpatialWorkspaceState> = runCatching {
        val root = JSONObject(rawJson)
        val nodesArr = root.getJSONArray("nodes")
        val nodes = buildList {
            for (i in 0 until nodesArr.length()) {
                val obj = nodesArr.getJSONObject(i)
                val linesArr = obj.optJSONArray("trailingLines")
                val lines = buildList {
                    if (linesArr != null) {
                        for (j in 0 until linesArr.length()) add(linesArr.optString(j))
                    }
                }
                val tierLevel = obj.optInt("tier", 2)
                val tier = IsolationTier.entries.firstOrNull { it.level == tierLevel }
                    ?: IsolationTier.TIER_2_TERMINAL_SHELL
                val status = runCatching {
                    SpatialNodeStatus.valueOf(obj.optString("status", "SUCCESS"))
                }.getOrDefault(SpatialNodeStatus.SUCCESS)
                add(
                    QazSpatialNode(
                        id = obj.getString("id"),
                        title = obj.optString("title", "Node"),
                        parentId = if (obj.has("parentId") && !obj.isNull("parentId")) obj.getString("parentId") else null,
                        x = obj.optDouble("x", 0.0).toFloat(),
                        y = obj.optDouble("y", 0.0).toFloat(),
                        width = obj.optDouble("width", 280.0).toFloat(),
                        height = obj.optDouble("height", 190.0).toFloat(),
                        command = obj.optString("command", ""),
                        status = status,
                        tier = tier,
                        cpuPulsePercent = obj.optInt("cpuPulsePercent", 12),
                        trailingLines = lines,
                        collapsed = obj.optBoolean("collapsed", false),
                        pipeLabel = obj.optString("pipeLabel", ""),
                    )
                )
            }
        }
        require(nodes.isNotEmpty()) { "Spatial workspace JSON must contain at least one node" }
        val edgesArr = root.optJSONArray("edges")
        val edges = buildList {
            if (edgesArr != null) {
                for (i in 0 until edgesArr.length()) {
                    val obj = edgesArr.getJSONObject(i)
                    add(
                        QazSpatialEdge(
                            id = obj.optString("id", "edge_$i"),
                            fromNodeId = obj.getString("fromNodeId"),
                            toNodeId = obj.getString("toNodeId"),
                            label = obj.optString("label", "| spawn"),
                        )
                    )
                }
            }
        }
        val restored = QazSpatialWorkspaceState(
            nodes = nodes,
            edges = edges,
            activeNodeId = root.optString("activeNodeId", nodes.first().id),
            zoom = root.optDouble("zoom", 1.0).toFloat().coerceIn(0.35f, 1.40f),
            panX = root.optDouble("panX", 0.0).toFloat(),
            panY = root.optDouble("panY", 0.0).toFloat(),
            mobileSwipeMode = root.optBoolean("mobileSwipeMode", false),
            lastEvent = "Restored ${nodes.size} spatial nodes from JSON",
        )
        nextSeq = max(nextSeq, nodes.size + 1)
        _state.value = restored
        restored
    }

    fun formatStatusReport(): String {
        val st = _state.value
        val vis = st.visibleNodes()
        return buildString {
            appendLine("\n=== QAZ SPATIAL TERMINAL WORKSPACE ===")
            appendLine("Nodes      : ${st.nodes.size} total (${vis.size} visible) · Edges: ${st.edges.size}")
            appendLine("Active Node: ${st.activeNode()?.title ?: "-"} (${st.activeNodeId})")
            appendLine("Zoom / LOD : ${(st.zoom * 100).toInt()}% (${st.semanticLod.label}) · Mobile Swipe: ${st.mobileSwipeMode}")
            appendLine("Shortcuts  : Alt+H/J/K/L jump · `cmd | spawn [title]` visual pipe · `qaz-spatial [status|spawn|zoom|jump|collapse|json|reset]`")
            st.nodes.forEach { n ->
                val marker = if (n.id == st.activeNodeId) "*" else " "
                val col = if (n.collapsed) " [COLLAPSED]" else ""
                appendLine("  $marker ${n.id.padEnd(9)} ${n.title.padEnd(18)} @(${n.x.toInt()},${n.y.toInt()}) [${n.status.label}] $ ${n.command}$col")
            }
        }
    }
}

object QazSpatialTerminalWorkspace {
    val controller = QazSpatialTerminalWorkspaceController()
}
