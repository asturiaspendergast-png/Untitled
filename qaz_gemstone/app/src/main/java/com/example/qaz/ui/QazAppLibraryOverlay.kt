package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.unit.dp
import com.example.qaz.core.AppLibraryStateFilter
import com.example.qaz.core.QazPluginGovernanceEngine
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.model.AppCategory
import com.example.qaz.model.QazIconCatalog
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    QAZ_CORE("QAZ Modules"),
    PACKAGES("Packages & X11"),
    LINUX_CLI("Linux CLI"),
    ANDROID("Android Apps"),
}

/**
 * Categorized App Library overlay separating QAZ-native modules from Android intent shortcuts
 * so unpinned modules remain discoverable, searchable, favorite-able, and dock-pinnable without
 * cluttering desktop pages.
 */
@Composable
fun QazAppLibraryOverlay(
    allApps: List<DesktopAppEntity>,
    folders: List<DesktopFolderEntity>,
    onDismiss: () -> Unit,
    onLaunchApp: (DesktopAppEntity) -> Unit,
    onToggleFavorite: (DesktopAppEntity) -> Unit,
    onToggleDockPin: (DesktopAppEntity) -> Unit,
    onToggleDesktopPin: (DesktopAppEntity) -> Unit,
    onAssignFolder: (DesktopAppEntity, String?) -> Unit,
    hiddenAppIds: Set<String> = emptySet(),
    onToggleHidden: (DesktopAppEntity) -> Unit = {},
) {
    BackHandler { onDismiss() }

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(LibraryFilter.ALL) }
    var stateFilter by rememberSaveable { mutableStateOf(AppLibraryStateFilter.ALL) }
    var folderMenuAppId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(allApps, query, filter, stateFilter, hiddenAppIds) {
        allApps.filter { app ->
            val isHidden = app.appId in hiddenAppIds
            val matchesState = when (stateFilter) {
                AppLibraryStateFilter.ALL -> !isHidden
                AppLibraryStateFilter.INSTALLED -> app.isInstalled && !isHidden
                AppLibraryStateFilter.AVAILABLE -> !app.isInstalled && !isHidden
                AppLibraryStateFilter.PINNED -> app.pinnedToDesktop && !isHidden
                AppLibraryStateFilter.HIDDEN -> isHidden
            }
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.FAVORITES -> app.isFavorite
                LibraryFilter.QAZ_CORE -> app.category == AppCategory.SYSTEM.name
                LibraryFilter.PACKAGES -> app.category == AppCategory.PACKAGE.name || app.category == AppCategory.X11_APP.name
                LibraryFilter.LINUX_CLI -> app.category == AppCategory.LINUX_APP.name
                LibraryFilter.ANDROID -> app.category == AppCategory.ANDROID_SHORTCUT.name
            }
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                app.name.contains(q, ignoreCase = true) ||
                app.subtitle.contains(q, ignoreCase = true) ||
                app.launchTarget.contains(q, ignoreCase = true)
            matchesState && matchesFilter && matchesQuery
        }.sortedWith(compareByDescending<DesktopAppEntity> { it.isFavorite }.thenBy { it.sortOrder }.thenBy { it.name })
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8040814))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(14.dp)
            .testTag("app_library_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = QazSurface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.2.dp, QazCyan.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .heightIn(max = 620.dp)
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
                        Text("QAZ App Library", style = MaterialTheme.typography.titleMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${allApps.size} total · ${folders.size} folders · Favorites & Dock customization",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("app_library_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close App Library", tint = QazCoral)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = QazCyan) },
                    placeholder = { Text("Search QAZ modules, CLI commands, Android shortcuts") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_library_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LibraryFilter.entries.forEach { tab ->
                        val selected = tab == filter
                        Surface(
                            color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { filter = tab }
                                .testTag("app_library_filter_${tab.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppLibraryStateFilter.entries.forEach { sf ->
                        val selected = sf == stateFilter
                        val countSuffix = if (sf == AppLibraryStateFilter.HIDDEN && hiddenAppIds.isNotEmpty()) " (${hiddenAppIds.size})" else ""
                        Surface(
                            color = if (selected) QazEmerald.copy(alpha = 0.22f) else QazSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { stateFilter = sf }
                                .testTag("app_library_state_${sf.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                Text(
                                    text = "${sf.label}$countSuffix",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.appId }) { app ->
                        val folderName = folders.firstOrNull { it.folderId == app.folderId }?.title ?: "Desktop"
                        val isAndroid = app.category == AppCategory.ANDROID_SHORTCUT.name
                        Surface(
                            color = QazSurfaceElevated.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isAndroid) QazEmerald.copy(alpha = 0.4f) else QazBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunchApp(app) }
                                .testTag("app_library_row_${app.appId}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = QazIconCatalog.drawableForKey(app.iconKey)),
                                        contentDescription = app.name,
                                        modifier = Modifier.size(36.dp).clip(CircleShape),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        val capBadge = QazPluginGovernanceEngine.capabilityGroupLabel(app)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = app.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (isAndroid) {
                                                Text(
                                                    text = "ANDROID",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = QazEmerald,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            Text(
                                                text = capBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isAndroid) QazEmerald else QazCyan,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("app_lib_cap_${app.appId}"),
                                            )
                                        }
                                        Text(
                                            text = "${app.subtitle} · $folderName${if (!app.isInstalled) " · Available" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { onToggleFavorite(app) },
                                        modifier = Modifier.size(48.dp).testTag("app_lib_fav_${app.appId}"),
                                    ) {
                                        Icon(
                                            imageVector = if (app.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Favorite ${app.name}",
                                            tint = if (app.isFavorite) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleDockPin(app) },
                                        modifier = Modifier.size(48.dp).testTag("app_lib_dock_${app.appId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Anchor,
                                            contentDescription = "Pin ${app.name} to Dock",
                                            tint = if (app.isDockPinned) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleDesktopPin(app) },
                                        modifier = Modifier.size(48.dp).testTag("app_lib_pin_${app.appId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = "Pin ${app.name} to Desktop",
                                            tint = if (app.pinnedToDesktop) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleHidden(app) },
                                        modifier = Modifier.size(48.dp).testTag("app_lib_hide_${app.appId}"),
                                    ) {
                                        Icon(
                                            imageVector = if (app.appId in hiddenAppIds) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (app.appId in hiddenAppIds) "Unhide ${app.name}" else "Hide ${app.name}",
                                            tint = if (app.appId in hiddenAppIds) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { folderMenuAppId = app.appId },
                                            modifier = Modifier.size(48.dp).testTag("app_lib_folder_${app.appId}"),
                                        ) {
                                            Icon(Icons.Default.FolderOpen, contentDescription = "Move ${app.name} to Folder", tint = QazEmerald)
                                        }
                                        androidx.compose.material3.DropdownMenu(
                                            expanded = folderMenuAppId == app.appId,
                                            onDismissRequest = { folderMenuAppId = null },
                                            containerColor = QazSurfaceElevated,
                                        ) {
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = { Text("Desktop (No Folder)") },
                                                onClick = {
                                                    folderMenuAppId = null
                                                    onAssignFolder(app, null)
                                                },
                                            )
                                            folders.forEach { fld ->
                                                androidx.compose.material3.DropdownMenuItem(
                                                    text = { Text("Move to ${fld.title}") },
                                                    onClick = {
                                                        folderMenuAppId = null
                                                        onAssignFolder(app, fld.folderId)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
