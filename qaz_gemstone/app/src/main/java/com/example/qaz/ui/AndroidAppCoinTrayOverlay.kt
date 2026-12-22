package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.model.AppCategory
import com.example.qaz.viewmodel.QazShortcutCatalog
import com.example.ui.theme.QazBackground
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurfaceElevated

/**
 * Click-to-open expandable overlay tray displaying QAZ PS Vita coin icons for
 * Android intent applications + pinned user shortcuts without cluttering the base desktop.
 */
@Composable
fun AndroidAppCoinTrayOverlay(
    allApps: List<DesktopAppEntity>,
    onLaunchTarget: (String, String) -> Unit,
    onOpenShortcutManager: () -> Unit,
    onDismiss: () -> Unit,
    onCoinSound: () -> Unit = {},
) {
    val pinnedCustom = allApps.filter { app ->
        app.category == AppCategory.ANDROID_SHORTCUT.name &&
            app.isInstalled &&
            QazShortcutCatalog.builtInTemplates.none { it.id == app.appId }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(16.dp)
            .testTag("android_app_coin_tray_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = QazSurfaceElevated.copy(alpha = 0.96f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, QazEmerald.copy(alpha = 0.72f)),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ANDROID APPS COIN TRAY",
                            style = MaterialTheme.typography.titleMedium,
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Zero-permission intent launchers rendered with QAZ holographic coin icons",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = {
                        onDismiss()
                        onOpenShortcutManager()
                    }) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Manage", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("android_tray_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Android Apps Tray", tint = QazCyan)
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 84.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(QazShortcutCatalog.builtInTemplates, key = { it.id }) { tpl ->
                        QazCoinIcon(
                            label = tpl.label,
                            subtitle = "Android",
                            iconKey = tpl.iconKey,
                            coinSize = 58.dp,
                            badgeText = "APP",
                            badgeColor = QazEmerald,
                            testTag = "android_tray_coin_${tpl.id}",
                            onCoinSound = onCoinSound,
                            onClick = {
                                onLaunchTarget(QazShortcutCatalog.encodeTemplateTarget(tpl), tpl.label)
                            },
                        )
                    }
                    items(pinnedCustom, key = { it.appId }) { custom ->
                        QazCoinIcon(
                            label = custom.name,
                            subtitle = "Custom",
                            iconKey = custom.iconKey,
                            coinSize = 58.dp,
                            badgeText = "WEB",
                            badgeColor = QazCyan,
                            testTag = "android_tray_coin_${custom.appId}",
                            onCoinSound = onCoinSound,
                            onClick = {
                                onLaunchTarget(custom.launchTarget, custom.name)
                            },
                        )
                    }
                }

                Surface(
                    color = QazBackground.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Tip: Pin additional URLs or Android utilities in Manage Shortcuts without requesting broad package permissions.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
