package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.engines.QazSpatialNode
import com.example.qaz.engines.QazSpatialTerminalWorkspace
import com.example.qaz.engines.QazSpatialTerminalWorkspaceController
import com.example.qaz.engines.QazSpatialWorkspaceState
import com.example.qaz.engines.SpatialDirection
import com.example.qaz.engines.SpatialNodeStatus
import com.example.qaz.engines.SpatialZoomLod
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import kotlin.math.roundToInt

/**
 * Interactive 2D Spatial Terminal Workspace Canvas for QAZ GEMSTONE.
 *
 * Features:
 * - Infinite 2D pan/zoom command canvas with Bezier connection threads (`| spawn`)
 * - Semantic Zoom (LOD): >= 60% Full Terminal View vs < 60% Live Status Cards
 * - Keyboard-driven spatial navigation (`Alt+H/J/K/L`) + Jump-to-Node search + Minimap Radar
 * - Cluster collapse / archive & Mobile Single-Node Swipe-Glide continuity
 */
@Composable
fun QazSpatialTerminalCanvasPanel(
    activeTier: IsolationTier,
    onRunCommandOnActiveTab: (String) -> Unit,
    modifier: Modifier = Modifier,
    controller: QazSpatialTerminalWorkspaceController = QazSpatialTerminalWorkspace.controller,
) {
    val state by controller.state.collectAsState()
    val visibleNodes = remember(state.nodes) { state.visibleNodes() }
    val visibleEdges = remember(state.nodes, state.edges) { state.visibleEdges() }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchHits = remember(searchQuery, state.nodes) { controller.searchNodes(searchQuery) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("spatial_terminal_workspace"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Spatial Control Bar: Zoom LOD toggle, Alt+HJKL jump, + Spawn, Mobile Swipe, Jump Search
        Surface(
            color = Color(0xFF0A1020),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.AccountTree,
                        contentDescription = "Spatial Canvas",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    SpatialToolChip(
                        label = if (state.semanticLod == SpatialZoomLod.FULL_TERMINAL) "100% Full" else "50% Cards",
                        tag = "spatial_lod_toggle",
                        selected = state.semanticLod == SpatialZoomLod.STATUS_CARD,
                        accent = if (state.semanticLod == SpatialZoomLod.STATUS_CARD) QazMagenta else QazCyan,
                    ) {
                        controller.toggleSemanticZoomPreset()
                    }
                    SpatialToolChip(
                        label = "+ Spawn",
                        tag = "spatial_spawn_btn",
                        selected = false,
                        accent = QazEmerald,
                    ) {
                        controller.spawnChildNode(
                            title = "Branch ${state.nodes.size + 1}",
                            command = "ls -la | spawn Branch_${state.nodes.size + 1}",
                            pipedOutput = "Spawned from ${state.activeNode()?.title ?: "Primary"}\nTier: L${activeTier.level} (${activeTier.shortTitle})\nReady for visual pipe commands",
                            tier = activeTier,
                        )
                    }
                    SpatialToolChip("←H", "spatial_jump_left", false, QazCyan) {
                        controller.jumpDirection(SpatialDirection.LEFT)
                    }
                    SpatialToolChip("↓J", "spatial_jump_down", false, QazCyan) {
                        controller.jumpDirection(SpatialDirection.DOWN)
                    }
                    SpatialToolChip("↑K", "spatial_jump_up", false, QazCyan) {
                        controller.jumpDirection(SpatialDirection.UP)
                    }
                    SpatialToolChip("→L", "spatial_jump_right", false, QazCyan) {
                        controller.jumpDirection(SpatialDirection.RIGHT)
                    }
                    SpatialToolChip(
                        label = if (state.mobileSwipeMode) "Swipe*" else "Swipe",
                        tag = "spatial_swipe_mode_btn",
                        selected = state.mobileSwipeMode,
                        accent = QazAmber,
                    ) {
                        controller.toggleMobileSwipeMode()
                    }
                    SpatialToolChip(
                        label = "Jump",
                        tag = "spatial_search_btn",
                        selected = searchOpen,
                        accent = QazCyan,
                    ) {
                        searchOpen = !searchOpen
                    }
                    IconButton(
                        onClick = { controller.centerOnActive() },
                        modifier = Modifier.size(34.dp).testTag("spatial_center_btn"),
                    ) {
                        Icon(Icons.Default.CenterFocusStrong, contentDescription = "Center Active Node", tint = QazCyan, modifier = Modifier.size(16.dp))
                    }
                }

                // Semantic Zoom slider + live event ticker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${(state.zoom * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (state.semanticLod == SpatialZoomLod.STATUS_CARD) QazMagenta else QazCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("spatial_zoom_label"),
                    )
                    Slider(
                        value = state.zoom,
                        onValueChange = { controller.setZoom(it) },
                        valueRange = 0.35f..1.40f,
                        modifier = Modifier.weight(1f).height(24.dp).testTag("spatial_zoom_slider"),
                    )
                    Text(
                        text = "${visibleNodes.size} nodes",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazEmerald,
                        modifier = Modifier.testTag("spatial_node_count"),
                    )
                }

                if (searchOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Jump to node by title or command...", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("spatial_search_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            searchHits.take(6).forEach { hit ->
                                SpatialToolChip(
                                    label = hit.title,
                                    tag = "spatial_hit_${hit.id}",
                                    selected = hit.id == state.activeNodeId,
                                    accent = QazEmerald,
                                ) {
                                    controller.focusNode(hit.id)
                                    searchOpen = false
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Viewport: Mobile Single-Node Swipe-Glide OR Infinite 2D Spatial Canvas
        if (state.mobileSwipeMode) {
            SpatialMobileSwipeViewport(
                state = state,
                visibleNodes = visibleNodes,
                onSwipeDelta = { controller.swipeNode(it) },
                onRunNodeCommand = { onRunCommandOnActiveTab(it.command) },
                onSpawnChild = { parent ->
                    controller.spawnChildNode(
                        title = "Pipe ${state.nodes.size + 1}",
                        command = "${parent.command} | spawn",
                        pipedOutput = parent.trailingLines.joinToString("\n"),
                        tier = parent.tier,
                        parentId = parent.id,
                    )
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else {
            Surface(
                color = Color(0xFF060A14),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .testTag("spatial_2d_canvas")
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            if (pan != Offset.Zero) {
                                controller.panBy(pan.x / state.zoom, pan.y / state.zoom)
                            }
                            if (zoomChange != 1f) {
                                controller.setZoom(state.zoom * zoomChange)
                            }
                        }
                    },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Grid dots + Bezier connection threads
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridStep = (36f * state.zoom).coerceAtLeast(16f)
                        val offsetX = (state.panX * state.zoom) % gridStep
                        val offsetY = (state.panY * state.zoom) % gridStep
                        var gx = offsetX
                        while (gx < size.width) {
                            var gy = offsetY
                            while (gy < size.height) {
                                drawCircle(
                                    color = Color(0xFF1F304D).copy(alpha = 0.55f),
                                    radius = 1.5f,
                                    center = Offset(gx, gy),
                                )
                                gy += gridStep
                            }
                            gx += gridStep
                        }

                        val nodeMap = visibleNodes.associateBy { it.id }
                        visibleEdges.forEach { edge ->
                            val from = nodeMap[edge.fromNodeId] ?: return@forEach
                            val to = nodeMap[edge.toNodeId] ?: return@forEach
                            val startX = (from.x + from.width + state.panX) * state.zoom
                            val startY = (from.y + from.height * 0.5f + state.panY) * state.zoom
                            val endX = (to.x + state.panX) * state.zoom
                            val endY = (to.y + to.height * 0.5f + state.panY) * state.zoom
                            val midX = (startX + endX) / 2f

                            val path = Path().apply {
                                moveTo(startX, startY)
                                cubicTo(midX, startY, midX, endY, endX, endY)
                            }
                            val edgeColor = if (to.id == state.activeNodeId || from.id == state.activeNodeId) {
                                QazCyan
                            } else {
                                QazMagenta.copy(alpha = 0.72f)
                            }
                            drawPath(
                                path = path,
                                color = edgeColor,
                                style = Stroke(width = (2.4f * state.zoom).coerceIn(1.2f, 4f), cap = StrokeCap.Round),
                            )
                            drawCircle(color = edgeColor, radius = 4f, center = Offset(startX, startY))
                            drawCircle(color = QazEmerald, radius = 4.5f, center = Offset(endX, endY))
                        }
                    }

                    // Spatial Terminal Nodes with Semantic Zoom LOD
                    visibleNodes.forEach { node ->
                        val screenX = ((node.x + state.panX) * state.zoom).roundToInt()
                        val screenY = ((node.y + state.panY) * state.zoom).roundToInt()
                        val scaledW = (node.width * state.zoom).coerceIn(145f, 340f).dp
                        val scaledH = (node.height * state.zoom).coerceIn(96f, 240f).dp
                        val isActive = node.id == state.activeNodeId
                        val childCount = state.descendantCount(node.id)

                        SpatialNodeCard(
                            node = node,
                            isActive = isActive,
                            lod = state.semanticLod,
                            childCount = childCount,
                            onSelect = { controller.focusNode(node.id) },
                            onRun = { onRunCommandOnActiveTab(node.command) },
                            onSpawnChild = {
                                controller.spawnChildNode(
                                    title = "${node.title.take(10)} #${state.nodes.size + 1}",
                                    command = "${node.command} | spawn",
                                    pipedOutput = node.trailingLines.joinToString("\n"),
                                    tier = node.tier,
                                    parentId = node.id,
                                )
                            },
                            onToggleCollapse = { controller.toggleClusterCollapse(node.id) },
                            onClose = if (node.id != "node_root") {
                                { controller.removeNode(node.id) }
                            } else null,
                            modifier = Modifier
                                .offset { IntOffset(screenX, screenY) }
                                .width(scaledW)
                                .height(scaledH),
                        )
                    }

                    // Spatial Radar Minimap (bottom-right)
                    SpatialMinimapRadar(
                        nodes = visibleNodes,
                        activeNodeId = state.activeNodeId,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .testTag("spatial_minimap_radar"),
                    )

                    // Live Event Pill (bottom-left)
                    Surface(
                        color = Color(0xCC0A1020),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = state.lastEvent,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                            color = QazCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp).testTag("spatial_event_ticker"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpatialNodeCard(
    node: QazSpatialNode,
    isActive: Boolean,
    lod: SpatialZoomLod,
    childCount: Int,
    onSelect: () -> Unit,
    onRun: () -> Unit,
    onSpawnChild: () -> Unit,
    onToggleCollapse: () -> Unit,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val statusColor = when (node.status) {
        SpatialNodeStatus.SUCCESS -> QazEmerald
        SpatialNodeStatus.RUNNING -> QazCyan
        SpatialNodeStatus.ERROR -> QazCoral
        SpatialNodeStatus.IDLE -> QazAmber
    }
    val borderColor = if (isActive) QazCyan else QazBorder

    Surface(
        color = if (lod == SpatialZoomLod.STATUS_CARD) Color(0xFF10182C) else Color(0xFF0A1020),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .clickable(onClick = onSelect)
            .testTag("spatial_node_${node.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = node.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) QazCyan else Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (childCount > 0) {
                        Icon(
                            imageVector = if (node.collapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                            contentDescription = "Collapse or expand cluster",
                            tint = QazAmber,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onToggleCollapse)
                                .testTag("spatial_collapse_${node.id}"),
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Spawn child node",
                        tint = QazEmerald,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onSpawnChild)
                            .testTag("spatial_spawn_child_${node.id}"),
                    )
                    if (onClose != null) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Archive node",
                            tint = QazCoral,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(onClick = onClose),
                        )
                    }
                }
            }

            // Semantic Zoom: 50% Status Card vs 100% Full Terminal Node
            if (lod == SpatialZoomLod.STATUS_CARD) {
                Text(
                    text = "$ ${node.command}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                    color = QazMagenta,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("spatial_lod_card_badge_${node.id}"),
                )
                LinearProgressIndicator(
                    progress = { (node.cpuPulsePercent / 100f).coerceIn(0.05f, 1f) },
                    color = statusColor,
                    trackColor = QazBorder.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                )
                Text(
                    text = node.trailingLines.takeLast(2).joinToString("\n"),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                    color = Color(0xFFB7C7E0),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "$ ${node.command}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                        color = QazEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Re-run node command",
                        tint = QazCyan,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onRun),
                    )
                }
                Surface(
                    color = Color(0xFF050811),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    Text(
                        text = node.trailingLines.takeLast(5).joinToString("\n"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                        ),
                        color = Color(0xFFD6E6FF),
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(6.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "L${node.tier.level} · ${node.status.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                        color = statusColor,
                    )
                    if (node.collapsed && childCount > 0) {
                        Text(
                            text = "+$childCount hidden",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = QazAmber,
                        )
                    } else if (node.pipeLabel.isNotEmpty()) {
                        Text(
                            text = node.pipeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                            color = QazMagenta,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpatialMobileSwipeViewport(
    state: QazSpatialWorkspaceState,
    visibleNodes: List<QazSpatialNode>,
    onSwipeDelta: (Int) -> Unit,
    onRunNodeCommand: (QazSpatialNode) -> Unit,
    onSpawnChild: (QazSpatialNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = visibleNodes.firstOrNull { it.id == state.activeNodeId } ?: visibleNodes.firstOrNull()
    val activeIdx = visibleNodes.indexOfFirst { it.id == active?.id }.coerceAtLeast(0)
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Surface(
        color = Color(0xFF080D1A),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, QazAmber.copy(alpha = 0.7f)),
        modifier = modifier
            .testTag("spatial_mobile_swipe_viewport")
            .pointerInput(visibleNodes.size) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAccum > 48f) onSwipeDelta(-1)
                        else if (dragAccum < -48f) onSwipeDelta(1)
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                )
            },
    ) {
        if (active != null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Swipe, contentDescription = null, tint = QazAmber, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Swipe-Glide · Node ${activeIdx + 1}/${visibleNodes.size}: ${active.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazAmber,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SpatialToolChip("◀ Prev", "spatial_swipe_prev", false, QazCyan) { onSwipeDelta(-1) }
                        SpatialToolChip("Next ▶", "spatial_swipe_next", false, QazCyan) { onSwipeDelta(1) }
                    }
                }
                Text(
                    text = "$ ${active.command}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazEmerald,
                )
                Surface(
                    color = Color(0xFF050811),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    Text(
                        text = active.trailingLines.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Color(0xFFDCEBFF),
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpatialToolChip("Run Command", "spatial_swipe_run", false, QazCyan) { onRunNodeCommand(active) }
                    SpatialToolChip("| spawn Child", "spatial_swipe_spawn", false, QazMagenta) { onSpawnChild(active) }
                }
            }
        }
    }
}

@Composable
private fun SpatialMinimapRadar(
    nodes: List<QazSpatialNode>,
    activeNodeId: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xCC0A1020),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
        modifier = modifier.size(width = 92.dp, height = 56.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            if (nodes.isEmpty()) return@Canvas
            val minX = nodes.minOf { it.x }
            val maxX = nodes.maxOf { it.x + it.width }.coerceAtLeast(minX + 300f)
            val minY = nodes.minOf { it.y }
            val maxY = nodes.maxOf { it.y + it.height }.coerceAtLeast(minY + 200f)
            val spanX = (maxX - minX).coerceAtLeast(1f)
            val spanY = (maxY - minY).coerceAtLeast(1f)
            nodes.forEach { n ->
                val nx = ((n.x - minX) / spanX) * size.width
                val ny = ((n.y - minY) / spanY) * size.height
                val nw = ((n.width / spanX) * size.width).coerceAtLeast(8f)
                val nh = ((n.height / spanY) * size.height).coerceAtLeast(5f)
                drawRect(
                    color = if (n.id == activeNodeId) QazCyan else QazMagenta.copy(alpha = 0.65f),
                    topLeft = Offset(nx, ny),
                    size = Size(nw, nh),
                )
            }
        }
    }
}

@Composable
private fun SpatialToolChip(
    label: String,
    tag: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.24f) else QazSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) accent else QazBorder),
        modifier = Modifier
            .sizeIn(minHeight = 32.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (selected) Color.White else accent,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
