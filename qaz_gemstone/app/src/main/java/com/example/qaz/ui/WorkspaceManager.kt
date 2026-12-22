package com.example.qaz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.model.IsolationTier
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface

/**
 * Visually separates QAZ GEMSTONE's 4 isolated terminal workspace tiers
 * (Root Sandbox, Terminal Shell, Dev Workflow, Python & Storage) with distinct
 * security boundary lanes and allows one-tap toggling or spawning per tier.
 */
@Composable
fun WorkspaceManager(
    activeTier: IsolationTier,
    onSelectTier: (IsolationTier) -> Unit,
    modifier: Modifier = Modifier,
    terminalTabs: List<TerminalTabUiState> = emptyList(),
    volumeMounts: List<VolumeMountEntity> = emptyList(),
    initiallyExpanded: Boolean = true,
    headerSummary: String? = null,
    onSpawnTabInTier: ((IsolationTier) -> Unit)? = null,
    workspacePersistedAtMs: Long = 0L,
    workspaceRestored: Boolean = false,
    tierSelectionMode: com.example.qaz.model.TierSelectionMode = com.example.qaz.model.TierSelectionMode.AUTO,
    protectionNotice: String? = null,
    onSelectTierMode: ((com.example.qaz.model.TierSelectionMode) -> Unit)? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val activeAccent = tierAccentColor(activeTier)
    val persistenceBadgeText = when {
        workspaceRestored && workspacePersistedAtMs > 0L -> "STATE RESTORED"
        workspacePersistedAtMs > 0L -> "STATE SAVED"
        else -> "SYNC READY"
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("workspace_manager"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header with active tier pill, persistence badge & expand/collapse toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(activeAccent),
                        )
                        Text(
                            text = "4-TIER WORKSPACE MANAGER",
                            style = MaterialTheme.typography.labelMedium,
                            color = activeAccent,
                        )
                        Surface(
                            color = if (workspacePersistedAtMs > 0L) QazEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                1.dp,
                                if (workspacePersistedAtMs > 0L) QazEmerald.copy(alpha = 0.6f) else QazBorder,
                            ),
                            modifier = Modifier.testTag("workspace_persistence_badge"),
                        ) {
                            Text(
                                text = persistenceBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (workspacePersistedAtMs > 0L) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = headerSummary ?: "${activeTier.shortTitle} · ${activeTier.dirName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("workspace_manager_expand_toggle"),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse Workspace Manager" else "Expand Workspace Manager",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (onSelectTierMode != null || !protectionNotice.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!protectionNotice.isNullOrBlank()) {
                        Text(
                            text = protectionNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = activeAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("workspace_protection_notice"),
                        )
                    }
                    if (onSelectTierMode != null) {
                        com.example.qaz.model.TierSelectionMode.entries.forEach { mode ->
                            val selected = mode == tierSelectionMode
                            Surface(
                                color = if (selected) activeAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) activeAccent else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectTierMode(mode) }
                                    .testTag("workspace_mode_btn_${mode.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Segmented 4-Partition Boundary Bar (always visible for instant tier toggling)
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IsolationTier.entries.forEachIndexed { index, tier ->
                        val selected = tier == activeTier
                        val accent = tierAccentColor(tier)
                        val bgColor by animateColorAsState(
                            targetValue = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            label = "tier_seg_bg_${tier.level}",
                        )
                        val ptyCount = terminalTabs.count { it.tier == tier }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .background(bgColor)
                                .clickable { onSelectTier(tier) }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("workspace_segment_${tier.level}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = tierIcon(tier),
                                        contentDescription = tier.shortTitle,
                                        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "L${tier.level}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = if (ptyCount > 0) "$ptyCount PTY" else tierShortTag(tier),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (index < IsolationTier.entries.lastIndex) {
                            VerticalDivider(
                                thickness = 1.dp,
                                color = QazBorder,
                                modifier = Modifier.height(34.dp),
                            )
                        }
                    }
                }
            }

            // Visually Separated 4-Tier Partition Cards
            AnimatedVisibility(visible = expanded) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoByTwo = maxWidth >= 260.dp
                    val tiers = IsolationTier.entries
                    if (useTwoByTwo) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WorkspaceTierPartitionCard(
                                    tier = tiers[0],
                                    selected = tiers[0] == activeTier,
                                    ptyCount = terminalTabs.count { it.tier == tiers[0] },
                                    mountCount = volumeMounts.count { it.targetTier == tiers[0].level },
                                    onSelect = { onSelectTier(tiers[0]) },
                                    onSpawnTab = onSpawnTabInTier?.let { cb -> { cb(tiers[0]) } },
                                    modifier = Modifier.weight(1f),
                                )
                                WorkspaceTierPartitionCard(
                                    tier = tiers[1],
                                    selected = tiers[1] == activeTier,
                                    ptyCount = terminalTabs.count { it.tier == tiers[1] },
                                    mountCount = volumeMounts.count { it.targetTier == tiers[1].level },
                                    onSelect = { onSelectTier(tiers[1]) },
                                    onSpawnTab = onSpawnTabInTier?.let { cb -> { cb(tiers[1]) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = QazBorder.copy(alpha = 0.65f),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WorkspaceTierPartitionCard(
                                    tier = tiers[2],
                                    selected = tiers[2] == activeTier,
                                    ptyCount = terminalTabs.count { it.tier == tiers[2] },
                                    mountCount = volumeMounts.count { it.targetTier == tiers[2].level },
                                    onSelect = { onSelectTier(tiers[2]) },
                                    onSpawnTab = onSpawnTabInTier?.let { cb -> { cb(tiers[2]) } },
                                    modifier = Modifier.weight(1f),
                                )
                                WorkspaceTierPartitionCard(
                                    tier = tiers[3],
                                    selected = tiers[3] == activeTier,
                                    ptyCount = terminalTabs.count { it.tier == tiers[3] },
                                    mountCount = volumeMounts.count { it.targetTier == tiers[3].level },
                                    onSelect = { onSelectTier(tiers[3]) },
                                    onSpawnTab = onSpawnTabInTier?.let { cb -> { cb(tiers[3]) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tiers.forEach { tier ->
                                WorkspaceTierPartitionCard(
                                    tier = tier,
                                    selected = tier == activeTier,
                                    ptyCount = terminalTabs.count { it.tier == tier },
                                    mountCount = volumeMounts.count { it.targetTier == tier.level },
                                    onSelect = { onSelectTier(tier) },
                                    onSpawnTab = onSpawnTabInTier?.let { cb -> { cb(tier) } },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceTierPartitionCard(
    tier: IsolationTier,
    selected: Boolean,
    ptyCount: Int,
    mountCount: Int,
    onSelect: () -> Unit,
    onSpawnTab: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val accent = tierAccentColor(tier)
    Surface(
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.background.copy(alpha = 0.56f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else QazBorder),
        modifier = modifier
            .sizeIn(minHeight = 72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
            .testTag("workspace_tier_card_${tier.level}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Distinct top isolation boundary accent stripe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(if (selected) accent else accent.copy(alpha = 0.35f)),
            )

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                        Icon(
                            imageVector = tierIcon(tier),
                            contentDescription = tier.shortTitle,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tier.shortTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (tier.isReadMostly) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Read-mostly sandbox boundary",
                            tint = accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                Text(
                    text = tier.dirName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val boundaryTag = when {
                        tier.isReadMostly -> "READ-ONLY"
                        mountCount > 0 -> "$mountCount VOL · $ptyCount PTY"
                        else -> "$ptyCount PTY ACTIVE"
                    }
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = boundaryTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }

                    if (onSpawnTab != null) {
                        IconButton(
                            onClick = onSpawnTab,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("workspace_spawn_tier_${tier.level}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Open new shell in ${tier.shortTitle}",
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tierIcon(tier: IsolationTier): ImageVector = when (tier) {
    IsolationTier.TIER_1_SANDBOX_ROOT -> Icons.Default.Shield
    IsolationTier.TIER_2_TERMINAL_SHELL -> Icons.Default.Terminal
    IsolationTier.TIER_3_DEV_WORKFLOW -> Icons.Default.Code
    IsolationTier.TIER_4_PYTHON_STORAGE -> Icons.Default.Storage
}

private fun tierShortTag(tier: IsolationTier): String = when (tier) {
    IsolationTier.TIER_1_SANDBOX_ROOT -> "Sandbox"
    IsolationTier.TIER_2_TERMINAL_SHELL -> "Shell"
    IsolationTier.TIER_3_DEV_WORKFLOW -> "Dev"
    IsolationTier.TIER_4_PYTHON_STORAGE -> "Python"
}
