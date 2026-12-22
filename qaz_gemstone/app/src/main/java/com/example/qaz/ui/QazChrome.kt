package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.QazWallpaperCropEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBackground
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazViolet

fun tierAccentColor(tier: IsolationTier): Color = when (tier) {
    IsolationTier.TIER_1_SANDBOX_ROOT -> QazAmber
    IsolationTier.TIER_2_TERMINAL_SHELL -> QazCyan
    IsolationTier.TIER_3_DEV_WORKFLOW -> QazViolet
    IsolationTier.TIER_4_PYTHON_STORAGE -> QazEmerald
}

fun tierIndicatorIcon(tier: IsolationTier): ImageVector = when (tier) {
    IsolationTier.TIER_1_SANDBOX_ROOT -> Icons.Default.Shield
    IsolationTier.TIER_2_TERMINAL_SHELL -> Icons.Default.Terminal
    IsolationTier.TIER_3_DEV_WORKFLOW -> Icons.Default.Code
    IsolationTier.TIER_4_PYTHON_STORAGE -> Icons.Default.Storage
}

fun tierShortLabel(tier: IsolationTier): String = when (tier) {
    IsolationTier.TIER_1_SANDBOX_ROOT -> "Sandbox"
    IsolationTier.TIER_2_TERMINAL_SHELL -> "Shell"
    IsolationTier.TIER_3_DEV_WORKFLOW -> "Dev"
    IsolationTier.TIER_4_PYTHON_STORAGE -> "Python"
}

@Composable
fun QazWallpaperBackground(
    wallpaperFamily: String,
    contrastMode: GlassContrastMode = GlassContrastMode.STANDARD,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(QazBackground),
    ) {
        val aspectTarget = QazWallpaperCropEngine.targetForViewport(maxWidth.value, maxHeight.value)
        val crop = QazWallpaperCropEngine.cropFor(wallpaperFamily, aspectTarget, contrastMode)
        Image(
            painter = painterResource(id = crop.metadata.drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = crop.alignment,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            QazBackground.copy(alpha = crop.topScrimAlpha),
                            QazBackground.copy(alpha = crop.middleScrimAlpha),
                            QazBackground.copy(alpha = crop.bottomScrimAlpha),
                        )
                    )
                ),
        )
        content()
    }
}

@Composable
fun WorkspaceIndicator(
    activeTier: IsolationTier,
    workspaceRestored: Boolean,
    workspacePersistedAtMs: Long,
    onSelectTier: (IsolationTier) -> Unit,
    modifier: Modifier = Modifier,
    tierSelectionMode: com.example.qaz.model.TierSelectionMode = com.example.qaz.model.TierSelectionMode.AUTO,
    onSelectTierMode: ((com.example.qaz.model.TierSelectionMode) -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val tierColor = tierAccentColor(activeTier)
    val persistenceLabel = when {
        workspaceRestored && workspacePersistedAtMs > 0L -> "RESTORED"
        workspacePersistedAtMs > 0L -> "SAVED"
        else -> "READY"
    }
    val modeTag = if (tierSelectionMode == com.example.qaz.model.TierSelectionMode.AUTO) "AUTO" else "LOCK"

    Box(modifier = modifier) {
        Surface(
            color = tierColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, tierColor.copy(alpha = 0.6f)),
            modifier = Modifier
                .sizeIn(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { menuExpanded = true }
                .testTag("workspace_indicator"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(tierColor),
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "L${activeTier.level} · ${tierShortLabel(activeTier)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tierColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        if (activeTier.isReadMostly) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Sandbox protection active",
                                tint = tierColor,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    Text(
                        text = "$modeTag · $persistenceLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (workspacePersistedAtMs > 0L) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.testTag("workspace_indicator_status"),
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = "Switch Workspace Tier",
                    tint = tierColor,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = QazSurfaceElevated,
        ) {
            if (onSelectTierMode != null) {
                com.example.qaz.model.TierSelectionMode.entries.forEach { mode ->
                    val modeSelected = mode == tierSelectionMode
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (mode == com.example.qaz.model.TierSelectionMode.AUTO) {
                                    "Auto-Protect (Match Active App)"
                                } else {
                                    "User Choice Lock (Pin Tier)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (modeSelected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (modeSelected) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                        trailingIcon = if (modeSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, tint = QazCyan) }
                        } else null,
                        onClick = {
                            menuExpanded = false
                            onSelectTierMode(mode)
                        },
                        modifier = Modifier.testTag("workspace_mode_item_${mode.name.lowercase()}"),
                    )
                }
                androidx.compose.material3.HorizontalDivider()
            }

            IsolationTier.entries.forEach { tier ->
                val accent = tierAccentColor(tier)
                val selected = tier == activeTier
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = "L${tier.level} · ${tier.shortTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                            Text(
                                text = tier.dirName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = tierIndicatorIcon(tier),
                            contentDescription = tier.shortTitle,
                            tint = accent,
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Active workspace",
                                tint = accent,
                            )
                        }
                    } else null,
                    onClick = {
                        menuExpanded = false
                        onSelectTier(tier)
                    },
                    modifier = Modifier.testTag("workspace_indicator_item_${tier.level}"),
                )
            }
        }
    }
}


