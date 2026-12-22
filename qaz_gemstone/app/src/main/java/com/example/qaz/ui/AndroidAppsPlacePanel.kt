package com.example.qaz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.model.AndroidShortcutTemplate
import com.example.qaz.model.AppCategory
import com.example.qaz.model.QazIconCatalog
import com.example.qaz.viewmodel.QazShortcutCatalog
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg

enum class AndroidAppsFilter(val label: String) {
    ALL("All Apps"),
    UTILITIES("Utilities"),
    WEB("Web & Docs"),
    PINNED("Pinned Only"),
}

/**
 * Scroll-down menu bordered panel for the Android Applications Place:
 * gives users a framed, scrollable launcher drawer with category dropdown filtering,
 * search, one-tap launch, desktop pinning, and custom shortcut creation.
 */
@Composable
fun AndroidAppsPlacePanel(
    allApps: List<DesktopAppEntity>,
    onPinTemplate: (AndroidShortcutTemplate) -> Unit,
    onAddCustomShortcut: (String, String) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onLaunchTarget: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    maxListHeight: Dp = 260.dp,
    showCustomBuilder: Boolean = true,
) {
    var filter by rememberSaveable { mutableStateOf(AndroidAppsFilter.ALL) }
    var filterMenuOpen by remember { mutableStateOf(false) }
    var customExpanded by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var customLabel by rememberSaveable { mutableStateOf("") }
    var customUrl by rememberSaveable { mutableStateOf("https://") }
    val scrollState = rememberScrollState()

    val pinnedShortcuts = allApps.filter { it.category == AppCategory.ANDROID_SHORTCUT.name && it.isInstalled }
    val templates = QazShortcutCatalog.builtInTemplates.filter { tpl ->
        val matchesSearch = search.isBlank() ||
            tpl.label.contains(search, ignoreCase = true) ||
            tpl.subtitle.contains(search, ignoreCase = true)
        val isPinned = pinnedShortcuts.any { it.appId == tpl.id }
        val matchesFilter = when (filter) {
            AndroidAppsFilter.ALL -> true
            AndroidAppsFilter.PINNED -> isPinned
            AndroidAppsFilter.WEB -> !tpl.intentUri.isNullOrBlank()
            AndroidAppsFilter.UTILITIES -> tpl.intentUri.isNullOrBlank()
        }
        matchesSearch && matchesFilter
    }
    val customItems = pinnedShortcuts.filter { s ->
        QazShortcutCatalog.builtInTemplates.none { it.id == s.appId } &&
            (search.isBlank() || s.name.contains(search, true) || s.subtitle.contains(search, true)) &&
            (filter == AndroidAppsFilter.ALL || filter == AndroidAppsFilter.PINNED || filter == AndroidAppsFilter.WEB)
    }

    // Prominent double-framed scroll-down menu border for Android Applications Place
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, QazEmerald.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("android_apps_place_border"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Scroll-Down Menu Border Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(QazEmerald.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Android, contentDescription = "Android Applications Place", tint = QazEmerald, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = "ANDROID APPLICATIONS PLACE",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${pinnedShortcuts.size} pinned · zero-permission intents",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                // Category Dropdown Menu
                Box {
                    Surface(
                        color = QazTerminalBg.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .sizeIn(minHeight = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { filterMenuOpen = true }
                            .testTag("android_apps_filter_dropdown"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(filter.label, style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                            Icon(Icons.Default.ExpandMore, contentDescription = "Filter Android Apps", tint = QazEmerald, modifier = Modifier.size(16.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = filterMenuOpen,
                        onDismissRequest = { filterMenuOpen = false },
                        containerColor = QazSurfaceElevated,
                    ) {
                        AndroidAppsFilter.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                trailingIcon = if (option == filter) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = QazEmerald) }
                                } else null,
                                onClick = {
                                    filter = option
                                    filterMenuOpen = false
                                },
                                modifier = Modifier.testTag("android_filter_${option.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = QazEmerald.copy(alpha = 0.45f))

            // Search + Optional Custom Shortcut Builder Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search Android apps & shortcuts...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("android_apps_search_input"),
                )
                if (showCustomBuilder) {
                    OutlinedButton(
                        onClick = { customExpanded = !customExpanded },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("android_apps_custom_toggle"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Custom Shortcut", modifier = Modifier.size(16.dp))
                        Text("New")
                    }
                }
            }

            AnimatedVisibility(visible = customExpanded && showCustomBuilder) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = { Text("Shortcut Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shortcut_custom_label_input"),
                    )
                    val shortcutValidation = remember(customUrl) {
                        com.example.qaz.core.QazPluginGovernanceEngine.validateShortcutTarget(customUrl)
                    }
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        label = { Text("Allowed URI (https://, geo:, tel:, mailto:)") },
                        isError = customUrl.isNotBlank() && !shortcutValidation.valid,
                        supportingText = {
                            if (customUrl.isNotBlank() && !shortcutValidation.valid) {
                                Text(
                                    shortcutValidation.errorMessage ?: "Invalid URI scheme",
                                    modifier = Modifier.testTag("shortcut_validation_error"),
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shortcut_custom_url_input"),
                    )
                    Button(
                        onClick = {
                            if (shortcutValidation.valid && customLabel.isNotBlank()) {
                                onAddCustomShortcut(customLabel, customUrl)
                                customLabel = ""
                                customUrl = "https://"
                                customExpanded = false
                            }
                        },
                        enabled = customLabel.isNotBlank() && shortcutValidation.valid,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("shortcut_add_custom_btn"),
                    ) {
                        Text("Pin Custom Shortcut to Desktop")
                    }
                }
            }

            // Inner Scroll-Down Bordered Menu Container
            Surface(
                color = QazTerminalBg.copy(alpha = 0.72f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .heightIn(min = 120.dp, max = maxListHeight),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(8.dp)
                        .testTag("android_apps_scroll_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    templates.forEach { tpl ->
                        val isPinned = pinnedShortcuts.any { it.appId == tpl.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(QazSurface.copy(alpha = 0.75f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(id = QazIconCatalog.drawableForKey(tpl.iconKey)),
                                contentDescription = tpl.label,
                                modifier = Modifier.size(36.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tpl.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onLaunchTarget(QazShortcutCatalog.encodeTemplateTarget(tpl), tpl.label) },
                                modifier = Modifier.sizeIn(minHeight = 44.dp),
                            ) { Text("Open") }
                            if (isPinned) {
                                OutlinedButton(
                                    onClick = { onRemoveShortcut(tpl.id) },
                                    modifier = Modifier.sizeIn(minHeight = 44.dp),
                                ) { Text("Unpin") }
                            } else {
                                Button(
                                    onClick = { onPinTemplate(tpl) },
                                    modifier = Modifier
                                        .sizeIn(minHeight = 44.dp)
                                        .testTag("shortcut_pin_${tpl.id}"),
                                ) { Text("Pin") }
                            }
                        }
                    }

                    customItems.forEach { custom ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(QazSurface.copy(alpha = 0.75f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(id = QazIconCatalog.drawableForKey(custom.iconKey)),
                                contentDescription = custom.name,
                                modifier = Modifier.size(34.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(custom.name, style = MaterialTheme.typography.labelLarge, color = QazCyan, maxLines = 1)
                                Text(custom.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onLaunchTarget(custom.launchTarget, custom.name) },
                                modifier = Modifier.sizeIn(minHeight = 44.dp),
                            ) { Text("Open") }
                            OutlinedButton(
                                onClick = { onRemoveShortcut(custom.appId) },
                                modifier = Modifier.sizeIn(minHeight = 44.dp),
                            ) { Text("Remove") }
                        }
                    }

                    if (templates.isEmpty() && customItems.isEmpty()) {
                        Text(
                            text = "No matching Android apps in this filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
            }

            // Bottom Scroll-Down Menu Border Footer Indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(QazEmerald.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = "Scroll down for more Android apps",
                        tint = if (scrollState.canScrollForward) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (scrollState.canScrollForward) "Scroll down menu for more Android apps" else "End of Android Applications Place",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (scrollState.canScrollForward) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${templates.size + customItems.size} items",
                    style = MaterialTheme.typography.labelSmall,
                    color = QazCyan,
                )
            }
        }
    }
}
