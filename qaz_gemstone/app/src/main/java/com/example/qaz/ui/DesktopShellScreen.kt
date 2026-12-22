package com.example.qaz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.core.QazHapticCue
import com.example.qaz.core.QazHapticsController
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.motion.MotionEventId
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopIconDensity
import com.example.qaz.model.FolderTintFamily
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.IconPackStyle
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.QazDesktopLayoutConfig
import com.example.qaz.model.QazIconCatalog
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.theme.QazBubbleAssetCache
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * QAZ Nebula Glass / PS Vita-Inspired Folder-Bubble Desktop Shell:
 * - Slim collapsible Workspace Tier Pill (`desktop_workspace_toggle_pill`).
 * - Translucent blue Fresnel glass folder bubbles (`QazVitaFolderBubble`) with nested preview coins.
 * - Named desktop pages (`Home`, `Tools`, `Extras`), searchable desktop field, Edit Mode with
 *   drag-to-folder and drag-app-onto-app grouping, Recently Used strip, Clean Desktop Mode,
 *   Undo banner, Reset Layout, App Library trigger, and customizable bottom Dock.
 */
@Composable
fun DesktopShellScreen(
    state: QazDesktopUiState,
    activeTier: IsolationTier,
    onSelectTier: (IsolationTier) -> Unit,
    onLaunchApp: (DesktopAppEntity) -> Unit,
    modifier: Modifier = Modifier,
    onSpawnTabInTier: ((IsolationTier) -> Unit)? = null,
    onSelectTierMode: ((TierSelectionMode) -> Unit)? = null,
    workspaceInitiallyExpanded: Boolean = false,
    onOpenAndroidTray: () -> Unit = {},
    onCoinSound: () -> Unit = {},
    onOpenFloatingApp: ((DesktopAppEntity) -> Unit)? = null,
    onRegenerateAppCoin: ((DesktopAppEntity) -> Unit)? = null,
    onTogglePinApp: ((DesktopAppEntity) -> Unit)? = null,
    onTrashApp: ((DesktopAppEntity) -> Unit)? = null,
    onMoveApp: ((DesktopAppEntity, Int) -> Unit)? = null,
    onOpenFolder: (String) -> Unit = {},
    onCreateFolder: (String, FolderTintFamily, Int) -> Unit = { _, _, _ -> },
    onRenameFolder: (String, String) -> Unit = { _, _ -> },
    onCycleFolderTint: (String, FolderTintFamily) -> Unit = { _, _ -> },
    onMoveFolderNextPage: (String, Int) -> Unit = { _, _ -> },
    onRemoveFolder: (String) -> Unit = {},
    onMoveAppToFolder: (String, String?) -> Unit = { _, _ -> },
    onMergeAppsIntoFolder: (DesktopAppEntity, DesktopAppEntity, String) -> Unit = { _, _, _ -> },
    onSelectPage: (Int) -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onToggleEditMode: () -> Unit = {},
    onOpenAppLibrary: () -> Unit = {},
    onUndo: () -> Unit = {},
    onDismissUndo: () -> Unit = {},
    onResetLayout: () -> Unit = {},
    onDismissGuide: () -> Unit = {},
    onToggleCleanDesktop: () -> Unit = {},
    onToggleDockPin: (DesktopAppEntity) -> Unit = {},
    onDoubleTapSound: () -> Unit = {},
    onDragDropSound: () -> Unit = {},
    onDesktopRevealStarted: () -> Unit = {},
    onDesktopRevealCompleted: () -> Unit = {},
    onMotionBegin: (MotionEventId) -> Unit = {},
    onMotionComplete: (MotionEventId, Long) -> Unit = { _, _ -> },
    onMotionCancel: (MotionEventId) -> Unit = {},
    onSoundOnboardingFull: () -> Unit = {},
    onSoundOnboardingQuiet: () -> Unit = {},
    onSoundOnboardingSilentBoot: () -> Unit = {},
    onDuplicateFolder: (String) -> Unit = {},
    onNudgeGridItem: (itemId: String, isFolder: Boolean, gridX: Int, gridY: Int) -> Unit = { _, _, _, _ -> },
    isMobileMode: Boolean = false,
) {
    val allowIconDragEdit = state.desktopEditMode && !isMobileMode
    val installedPkgCount = state.allApps.count { it.category != AppCategory.SYSTEM.name && it.isInstalled }
    val tierMode = TierSelectionMode.entries
        .firstOrNull { it.name == state.preferences.tierSelectionMode }
        ?: TierSelectionMode.AUTO
    val useVitaCoins = state.preferences.iconPackStyle != IconPackStyle.CLASSIC.name
    val density = DesktopIconDensity.fromNameOrDefault(state.preferences.desktopIconDensity)
    val effectiveCoinDp = (state.preferences.desktopIconSizeDp + (density.coinDp - DesktopIconDensity.BALANCED.coinDp)).coerceIn(48, 76)
    val effectiveBubbleDp = (effectiveCoinDp + 8).coerceIn(56, 84)
    val materialPreset = GlassMaterialPreset.fromNameOrDefault(state.preferences.glassMaterialPreset)
    val contrastMode = GlassContrastMode.fromNameOrDefault(state.preferences.glassContrastMode)
    val activeQazIconPack = com.example.qaz.model.QazIconPackId.fromIdOrDefault(state.preferences.qazIconPackId)
    val activeThemeId = state.preferences.activeThemePackId
    val cleanMode = state.preferences.cleanDesktopMode
    val showSubtitles = !state.preferences.hideDesktopSubtitles && !cleanMode
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val hapticsEnabled = state.preferences.hapticsEnabled
    val hasVibrator = state.deviceHasVibrator
    val motionPolicy = state.motionPolicy

    var workspacePanelOpen by rememberSaveable(workspaceInitiallyExpanded) {
        mutableStateOf(workspaceInitiallyExpanded)
    }
    var createFolderDialogOpen by remember { mutableStateOf(false) }
    var renameTargetFolder by remember { mutableStateOf<DesktopFolderEntity?>(null) }
    var folderAssignTargetApp by remember { mutableStateOf<DesktopAppEntity?>(null) }
    var pageAssetsReady by remember { mutableStateOf(false) }
    var dropSettledTokens by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    // Drag-to-group bounds and active drag pointer tracking in Edit Mode (scoped per page)
    val folderBounds = remember(state.activeDesktopPage) { mutableStateMapOf<String, Rect>() }
    val appBounds = remember(state.activeDesktopPage) { mutableStateMapOf<String, Rect>() }
    var draggingApp by remember { mutableStateOf<DesktopAppEntity?>(null) }
    var dragPointerInRoot by remember { mutableStateOf<Offset?>(null) }

    fun resolveHoveredFolderId(ptr: Offset?): String? =
        if (ptr == null) null else folderBounds.entries.firstOrNull { (_, rect) -> rect.contains(ptr) }?.key

    fun resolveHoveredAppId(srcId: String?, ptr: Offset?): String? {
        if (ptr == null || srcId == null || resolveHoveredFolderId(ptr) != null) return null
        return appBounds.entries.firstOrNull { (id, rect) -> id != srcId && rect.contains(ptr) }?.key
    }

    val hoveredFolderId = resolveHoveredFolderId(dragPointerInRoot)
    val hoveredTargetAppId = resolveHoveredAppId(draggingApp?.appId, dragPointerInRoot)

    val activePageFolders = remember(state.desktopFolders, state.activeDesktopPage) {
        state.desktopFolders
            .filter { it.pageIndex == state.activeDesktopPage }
            .sortedWith(compareBy<DesktopFolderEntity> { it.sortOrder }.thenBy { it.title })
    }
    val appsByFolder = remember(state.allApps) {
        state.allApps
            .filter { it.isInstalled && it.folderId != null }
            .groupBy { it.folderId!! }
            .mapValues { (_, list) -> list.sortedWith(compareBy<DesktopAppEntity> { it.sortOrder }.thenBy { it.name }) }
    }
    val topLevelApps = remember(state.desktopIcons, state.activeDesktopPage) {
        state.desktopIcons
            .filter { it.folderId == null && it.pageIndex == state.activeDesktopPage }
            .sortedWith(compareBy<DesktopAppEntity> { it.sortOrder }.thenBy { it.name })
    }
    val dockApps = remember(state.allApps) {
        state.allApps
            .filter { it.isInstalled && it.isDockPinned }
            .sortedWith(compareBy<DesktopAppEntity> { it.sortOrder }.thenBy { it.name })
            .take(5)
    }
    val recentApps = remember(state.recentAppIds, state.allApps) {
        val byId = state.allApps.associateBy { it.appId }
        state.recentAppIds.mapNotNull { byId[it] }.filter { it.isInstalled }.take(4)
    }

    // Background predecode strictly for icons visible on the current desktop page (Roadmap 147, 198)
    LaunchedEffect(state.activeDesktopPage, activeThemeId, activePageFolders, topLevelApps) {
        val pageKeys = buildList {
            topLevelApps.forEach { add(it.iconKey) }
            activePageFolders.forEach { fld ->
                appsByFolder[fld.folderId]?.take(4)?.forEach { add(it.iconKey) }
            }
        }
        withContext(Dispatchers.IO) {
            QazBubbleAssetCache.predecodeVisiblePageIcons(context, pageKeys, activeThemeId)
        }
        pageAssetsReady = true
    }

    // Start one-shot Stage A Load Reveal only after boot splash dismisses and visible assets are ready (Roadmap 152, 157, 198)
    val shouldRunLoadReveal = !state.bootOverlayVisible &&
        pageAssetsReady &&
        !state.desktopRevealCompleted &&
        motionPolicy.allowLoadReveal &&
        (activePageFolders.isNotEmpty() || topLevelApps.isNotEmpty())

    LaunchedEffect(shouldRunLoadReveal, state.desktopRevealNonce) {
        if (shouldRunLoadReveal) {
            onDesktopRevealStarted()
            kotlinx.coroutines.delay(motionPolicy.scaledDurationMs(520).toLong().coerceAtLeast(60L))
            onDesktopRevealCompleted()
        }
    }

    val searchQuery = state.desktopSearchQuery.trim()
    val searchApps = remember(searchQuery, state.allApps, state.desktopIcons) {
        if (searchQuery.isEmpty()) emptyList()
        else {
            val pool = (state.allApps + state.desktopIcons).distinctBy { it.appId }
            pool.filter { app ->
                app.name.contains(searchQuery, ignoreCase = true) ||
                    app.subtitle.contains(searchQuery, ignoreCase = true) ||
                    app.launchTarget.contains(searchQuery, ignoreCase = true)
            }.sortedBy { it.sortOrder }
        }
    }
    val searchFolders = remember(searchQuery, state.desktopFolders) {
        if (searchQuery.isEmpty()) emptyList()
        else state.desktopFolders.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1. Slim floating Workspace Tier pill (+ Clean Mode exit trigger when cleanMode is active)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = QazSurface.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, tierAccentColor(activeTier).copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onCoinSound()
                        workspacePanelOpen = !workspacePanelOpen
                    }
                    .testTag("desktop_workspace_toggle_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Workspace Tiers",
                        tint = tierAccentColor(activeTier),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "L${activeTier.level} · ${tierShortLabel(activeTier)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tierAccentColor(activeTier),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${state.terminalTabs.size} PTY · ${state.x11State.activeWindows.size} X11 · ${state.volumeMounts.size} SAF · $installedPkgCount PKG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (workspacePanelOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Workspace Panel",
                        tint = QazCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (cleanMode) {
                Surface(
                    color = QazCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .sizeIn(minHeight = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleCleanDesktop() }
                        .testTag("desktop_clean_mode_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text("Exit Clean", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                    }
                }
            }
        }

        AnimatedVisibility(visible = workspacePanelOpen) {
            WorkspaceManager(
                activeTier = activeTier,
                onSelectTier = onSelectTier,
                terminalTabs = state.terminalTabs,
                volumeMounts = state.volumeMounts,
                initiallyExpanded = true,
                headerSummary = "${state.terminalTabs.size} PTY · ${state.x11State.activeWindows.size} X11 · ${state.volumeMounts.size} SAF · $installedPkgCount PKG",
                onSpawnTabInTier = onSpawnTabInTier,
                workspacePersistedAtMs = state.workspacePersistedAtMs,
                workspaceRestored = state.workspaceRestored,
                tierSelectionMode = tierMode,
                protectionNotice = state.protectionNotice,
                onSelectTierMode = onSelectTierMode,
            )
        }

        // 2. Compact Search & Quick Organization Strip (hidden in Clean Desktop Mode)
        if (!cleanMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    color = QazSurface.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (searchQuery.isNotEmpty()) QazCyan else QazBorder),
                    modifier = Modifier
                        .widthIn(min = 156.dp, max = 230.dp)
                        .sizeIn(minHeight = 44.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search Desktop", tint = QazCyan, modifier = Modifier.size(16.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (state.desktopSearchQuery.isEmpty()) {
                                Text(
                                    text = "Search apps, CLI...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            BasicTextField(
                                value = state.desktopSearchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(QazCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("desktop_search_input"),
                            )
                        }
                        if (state.desktopSearchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Search",
                                tint = QazCoral,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onSearchQueryChange("") }
                                    .testTag("desktop_search_clear_btn"),
                            )
                        }
                    }
                }

                DesktopToolbarPill(
                    label = "Library",
                    icon = Icons.Default.Apps,
                    accent = QazCyan,
                    selected = state.appLibraryOpen,
                    testTag = "desktop_app_library_btn",
                    onClick = onOpenAppLibrary,
                )
                DesktopToolbarPill(
                    label = "+ Folder",
                    icon = Icons.Default.CreateNewFolder,
                    accent = QazEmerald,
                    selected = false,
                    testTag = "desktop_new_folder_btn",
                    onClick = { createFolderDialogOpen = true },
                )
                if (!isMobileMode) {
                    DesktopToolbarPill(
                        label = if (state.desktopEditMode) "Done" else "Edit",
                        icon = Icons.Default.Edit,
                        accent = QazMagenta,
                        selected = state.desktopEditMode,
                        testTag = "desktop_edit_mode_btn",
                        onClick = onToggleEditMode,
                    )
                }
                DesktopToolbarPill(
                    label = "Clean",
                    icon = Icons.Default.VisibilityOff,
                    accent = QazAmber,
                    selected = false,
                    testTag = "desktop_clean_mode_btn",
                    onClick = onToggleCleanDesktop,
                )
            }
        }

        // 3. Undo Banner
        val undoEntry = state.desktopUndoEntry
        if (undoEntry != null) {
            Surface(
                color = QazSurfaceElevated.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("desktop_undo_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = QazAmber, modifier = Modifier.size(16.dp))
                    Text(
                        text = undoEntry.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onUndo,
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("desktop_undo_btn"),
                    ) {
                        Text("Undo", color = QazAmber, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = onDismissUndo,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss Undo", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 4. Edit Mode Guidance & Reset Bar (Desktop Mode only — Roadmap 122, 129)
        if (allowIconDragEdit) {
            Surface(
                color = QazMagenta.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("desktop_edit_mode_bar"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Edit Mode · Drag icon onto folder or app to group",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazMagenta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = onResetLayout,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("desktop_reset_layout_btn"),
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = QazCyan, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.size(3.dp))
                        Text("Reset", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                    }
                }
            }
        }

        // Screen-reader polite announcement node after folder open & app launch (Roadmap 196)
        if (state.accessibilityAnnouncement.isNotBlank()) {
            Box(
                modifier = Modifier
                    .size(1.dp)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = state.accessibilityAnnouncement
                    }
                    .testTag("desktop_a11y_announcement"),
            )
        }

        // First-run sound preference prompt sequenced after gesture guide to avoid banner crowding (Roadmap 190)
        if (!cleanMode && state.preferences.desktopGuideDismissed && !state.preferences.soundOnboardingDone && searchQuery.isEmpty() && !state.desktopEditMode) {
            QazFirstRunSoundPromptCard(
                onEnableFullSound = onSoundOnboardingFull,
                onEnableQuietUi = onSoundOnboardingQuiet,
                onEnableSilentBoot = onSoundOnboardingSilentBoot,
            )
        }

        // 5. Guided First-Run Card (dismissible, hidden in Clean Mode and during search)
        if (!cleanMode && !state.preferences.desktopGuideDismissed && searchQuery.isEmpty() && !state.desktopEditMode) {
            Surface(
                color = QazSurface.copy(alpha = 0.80f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("desktop_first_run_guide"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "QAZ Orb Folders: tap orbs to expand, double-tap medallions for floating windows, long-press for options.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onDismissGuide,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("desktop_guide_dismiss_btn"),
                    ) {
                        Text("Got it", style = MaterialTheme.typography.labelSmall, color = QazCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 6. Named Page Indicator & Switcher Strip
        if (searchQuery.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("desktop_page_tabs"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = { onSelectPage((state.activeDesktopPage - 1).coerceAtLeast(0)) },
                    enabled = state.activeDesktopPage > 0,
                    modifier = Modifier.size(48.dp).testTag("desktop_page_prev_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous Desktop Page",
                        tint = if (state.activeDesktopPage > 0) QazCyan else QazBorder,
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QazDesktopLayoutConfig.defaultPages.forEach { page ->
                        val selected = page.pageIndex == state.activeDesktopPage
                        Surface(
                            color = if (selected) QazCyan.copy(alpha = 0.20f) else QazSurface.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPage(page.pageIndex) }
                                .testTag("desktop_page_tab_${page.pageIndex}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) QazCyan else QazBorder),
                                )
                                Text(
                                    text = page.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        onSelectPage((state.activeDesktopPage + 1).coerceAtMost(QazDesktopLayoutConfig.defaultPages.lastIndex))
                    },
                    enabled = state.activeDesktopPage < QazDesktopLayoutConfig.defaultPages.lastIndex,
                    modifier = Modifier.size(48.dp).testTag("desktop_page_next_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Desktop Page",
                        tint = if (state.activeDesktopPage < QazDesktopLayoutConfig.defaultPages.lastIndex) QazCyan else QazBorder,
                    )
                }
            }
        }

        // 7. Main Desktop Field (Search Results OR Vita Folder Bubbles + Top-Level Coins)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val isWideEditStage = maxWidth >= 600.dp && state.desktopEditMode
            if (isWideEditStage && searchQuery.isEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("desktop_snap_grid_guides"),
                ) {
                    val cols = 6
                    val rows = 4
                    val stepX = size.width / cols
                    val stepY = size.height / rows
                    val guideColor = QazCyan.copy(alpha = 0.14f)
                    for (c in 1 until cols) {
                        val x = stepX * c
                        drawLine(guideColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    }
                    for (r in 1 until rows) {
                        val y = stepY * r
                        drawLine(guideColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    }
                }
            }
            if (searchQuery.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = (effectiveCoinDp + 28).coerceAtLeast(density.minCellDp).dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("desktop_search_results"),
                ) {
                    items(searchFolders, key = { "s_fld_${it.folderId}" }) { folder ->
                        val children = appsByFolder[folder.folderId].orEmpty()
                        QazVitaFolderBubble(
                            folder = folder,
                            childApps = children,
                            bubbleSize = effectiveBubbleDp.dp,
                            showSubtitle = showSubtitles,
                            onOpenFolder = { onOpenFolder(folder.folderId) },
                            testTag = "desktop_search_folder_${folder.folderId}",
                            materialPreset = materialPreset,
                            contrastMode = contrastMode,
                            themeId = activeThemeId,
                        )
                    }
                    items(searchApps, key = { "s_app_${it.appId}" }) { app ->
                        val badgeInfo = badgeInfoForApp(app)
                        QazCoinIcon(
                            label = app.name,
                            iconKey = app.iconKey,
                            badgeText = badgeInfo?.first,
                            badgeColor = badgeInfo?.second ?: QazCyan,
                            coinSize = effectiveCoinDp.dp,
                            subtitle = if (showSubtitles) app.subtitle else null,
                            testTag = "desktop_search_app_${app.appId}",
                            onCoinSound = onCoinSound,
                            onClick = { onLaunchApp(app) },
                            onDoubleClick = onOpenFloatingApp?.let { fn -> { fn(app) } },
                            onToggleDockPin = { onToggleDockPin(app) },
                            isDockPinned = app.isDockPinned,
                            onMoveToFolder = { folderAssignTargetApp = app },
                            materialPreset = materialPreset,
                            contrastMode = contrastMode,
                            themeId = activeThemeId,
                            iconPackId = activeQazIconPack,
                        )
                    }
                }
                if (searchFolders.isEmpty() && searchApps.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No apps, commands, or folders matching \"$searchQuery\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = (effectiveCoinDp + 28).coerceAtLeast(density.minCellDp).dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("desktop_icon_grid"),
                ) {
                    // Vita Translucent Glass Folder Bubbles
                    items(activePageFolders.size, key = { idx -> "fld_${activePageFolders[idx].folderId}" }) { fldIdx ->
                        val folder = activePageFolders[fldIdx]
                        val children = appsByFolder[folder.folderId].orEmpty()
                        val hasActiveDot = when (folder.folderId) {
                            "fld_media" -> state.mediaState.isPlaying
                            "fld_workbench" -> state.x11State.activeWindows.isNotEmpty() || state.floatingWindows.any { !it.isMinimized }
                            "fld_system" -> state.terminalTabs.size > 1
                            else -> false
                        }
                        QazVitaFolderBubble(
                            folder = folder,
                            childApps = children,
                            bubbleSize = effectiveBubbleDp.dp,
                            showSubtitle = showSubtitles,
                            hasActiveSessionDot = hasActiveDot,
                            isDropTarget = hoveredFolderId == folder.folderId,
                            materialPreset = materialPreset,
                            contrastMode = contrastMode,
                            themeId = activeThemeId,
                            motionPolicy = motionPolicy,
                            revealIndex = fldIdx,
                            revealActive = shouldRunLoadReveal,
                            revealNonce = state.desktopRevealNonce,
                            onHapticOpen = {
                                QazHapticsController.triggerIfAllowed(hapticFeedback, QazHapticCue.FOLDER_OPEN, hapticsEnabled, hasVibrator)
                            },
                            onMotionBegin = onMotionBegin,
                            onMotionComplete = onMotionComplete,
                            onMotionCancel = onMotionCancel,
                            onOpenFolder = {
                                onOpenFolder(folder.folderId)
                            },
                            onRenameRequest = { renameTargetFolder = folder },
                            onCycleTint = {
                                val nextTint = FolderTintFamily.entries.let { list ->
                                    val idx = list.indexOfFirst { it.name == folder.tintFamily }.coerceAtLeast(0)
                                    list[(idx + 1) % list.size]
                                }
                                onCycleFolderTint(folder.folderId, nextTint)
                            },
                            onMoveNextPage = {
                                val nextPage = (folder.pageIndex + 1) % QazDesktopLayoutConfig.defaultPages.size
                                onMoveFolderNextPage(folder.folderId, nextPage)
                            },
                            onDuplicateFolder = { onDuplicateFolder(folder.folderId) },
                            onRemoveFolder = { onRemoveFolder(folder.folderId) },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                folderBounds[folder.folderId] = coords.boundsInRoot()
                            },
                        )
                    }

                    // Top-level standalone icons on current page
                    items(topLevelApps.size, key = { idx -> topLevelApps[idx].appId }) { appIdx ->
                        val app = topLevelApps[appIdx]
                        val badgeInfo = badgeInfoForApp(app)
                        val isGroupDropHighlight = hoveredTargetAppId == app.appId
                        val isThisDragging = draggingApp?.appId == app.appId
                        val itemDragModifier = Modifier
                            .onGloballyPositioned { coords ->
                                appBounds[app.appId] = coords.boundsInRoot()
                            }
                            .let { base ->
                                if (allowIconDragEdit) {
                                    base.pointerInput(app.appId, allowIconDragEdit) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                draggingApp = app
                                                onMotionBegin(MotionEventId.BUBBLE_DRAG_LIFT)
                                                val b = appBounds[app.appId]
                                                dragPointerInRoot = if (b != null) b.topLeft + offset else null
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragPointerInRoot = dragPointerInRoot?.let { it + dragAmount }
                                            },
                                            onDragEnd = {
                                                val targetFld = resolveHoveredFolderId(dragPointerInRoot)
                                                val targetAppId = resolveHoveredAppId(app.appId, dragPointerInRoot)
                                                val targetApp = topLevelApps.firstOrNull { it.appId == targetAppId }
                                                when {
                                                    targetFld != null -> onMoveAppToFolder(app.appId, targetFld)
                                                    targetApp != null -> onMergeAppsIntoFolder(app, targetApp, "New Group")
                                                }
                                                onDragDropSound()
                                                onMotionComplete(MotionEventId.BUBBLE_DRAG_LIFT, 0L)
                                                dropSettledTokens = dropSettledTokens + (app.appId to ((dropSettledTokens[app.appId] ?: 0) + 1))
                                                draggingApp = null
                                                dragPointerInRoot = null
                                            },
                                            onDragCancel = {
                                                onMotionCancel(MotionEventId.BUBBLE_DRAG_LIFT)
                                                draggingApp = null
                                                dragPointerInRoot = null
                                            },
                                        )
                                    }
                                } else base
                            }

                        Box(
                            modifier = itemDragModifier.let { m ->
                                if (isGroupDropHighlight) {
                                    m.clip(RoundedCornerShape(16.dp))
                                        .background(QazEmerald.copy(alpha = 0.20f))
                                } else m
                            },
                        ) {
                            if (useVitaCoins) {
                                QazCoinIcon(
                                    label = app.name,
                                    iconKey = app.iconKey,
                                    badgeText = if (state.desktopEditMode) "DRAG" else badgeInfo?.first,
                                    badgeColor = if (state.desktopEditMode) QazMagenta else (badgeInfo?.second ?: QazCyan),
                                    coinSize = effectiveCoinDp.dp,
                                    subtitle = if (showSubtitles) app.subtitle else null,
                                    testTag = "desktop_icon_${app.appId}",
                                    onCoinSound = onCoinSound,
                                    onDoubleTapSound = onDoubleTapSound,
                                    onHapticTap = {
                                        QazHapticsController.triggerIfAllowed(hapticFeedback, QazHapticCue.TAP, hapticsEnabled, hasVibrator)
                                    },
                                    onClick = { onLaunchApp(app) },
                                    onDoubleClick = onOpenFloatingApp?.let { fn -> { fn(app) } },
                                    onOpenFloating = onOpenFloatingApp?.let { fn -> { fn(app) } },
                                    onRegenerateStyle = onRegenerateAppCoin?.let { fn -> { fn(app) } },
                                    onTogglePin = onTogglePinApp?.let { fn -> { fn(app) } },
                                    onRemoveApp = if (app.category != AppCategory.SYSTEM.name && onTrashApp != null) {
                                        { onTrashApp(app) }
                                    } else null,
                                    isPinned = app.pinnedToDesktop,
                                    onMoveLeft = onMoveApp?.let { fn -> { fn(app, -1) } },
                                    onMoveRight = onMoveApp?.let { fn -> { fn(app, 1) } },
                                    isDockPinned = app.isDockPinned,
                                    onToggleDockPin = { onToggleDockPin(app) },
                                    onMoveToFolder = { folderAssignTargetApp = app },
                                    materialPreset = materialPreset,
                                    contrastMode = contrastMode,
                                    themeId = activeThemeId,
                                    iconPackId = activeQazIconPack,
                                    motionPolicy = motionPolicy,
                                    revealIndex = activePageFolders.size + appIdx,
                                    revealActive = shouldRunLoadReveal,
                                    revealNonce = state.desktopRevealNonce,
                                    isDragging = isThisDragging,
                                    dropSettledToken = dropSettledTokens[app.appId] ?: 0,
                                    onMotionBegin = onMotionBegin,
                                    onMotionComplete = onMotionComplete,
                                    onMotionCancel = onMotionCancel,
                                )
                            } else {
                                DesktopIconTile(
                                    app = app,
                                    badgeInfo = badgeInfo,
                                    showSubtitle = showSubtitles,
                                    onClick = {
                                        onCoinSound()
                                        onLaunchApp(app)
                                    },
                                )
                            }
                        }
                    }

                    // Collapsed Android Apps Tray trigger on Page 0 (keeps Android shortcuts clearly separate)
                    if (state.activeDesktopPage == 0) {
                        item(key = "android_apps_tray_coin") {
                            if (useVitaCoins) {
                                QazCoinIcon(
                                    label = "Android Apps",
                                    iconKey = "android_apps",
                                    badgeText = "ANDROID",
                                    badgeColor = QazEmerald,
                                    coinSize = effectiveCoinDp.dp,
                                    subtitle = if (showSubtitles) "System Intents" else null,
                                    testTag = "desktop_android_tray_btn",
                                    onCoinSound = onCoinSound,
                                    onHapticTap = {
                                        QazHapticsController.triggerIfAllowed(hapticFeedback, QazHapticCue.TAP, hapticsEnabled, hasVibrator)
                                    },
                                    motionPolicy = motionPolicy,
                                    revealIndex = activePageFolders.size + topLevelApps.size,
                                    revealActive = shouldRunLoadReveal,
                                    revealNonce = state.desktopRevealNonce,
                                    onClick = onOpenAndroidTray,
                                )
                            } else {
                                DesktopIconTile(
                                    app = DesktopAppEntity(
                                        appId = "android_apps_tray",
                                        name = "Android Apps",
                                        subtitle = "System Intents",
                                        category = AppCategory.ANDROID_SHORTCUT.name,
                                        iconKey = "app_library",
                                        launchTarget = "ANDROID_TRAY",
                                        version = "tray",
                                        sizeKb = 0,
                                        isInstalled = true,
                                        pinnedToDesktop = true,
                                        sortOrder = 999,
                                    ),
                                    badgeInfo = "ANDROID" to QazEmerald,
                                    showSubtitle = showSubtitles,
                                    testTagOverride = "desktop_android_tray_btn",
                                    onClick = {
                                        onCoinSound()
                                        onOpenAndroidTray()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (isWideEditStage && searchQuery.isEmpty()) {
                val firstTarget = activePageFolders.firstOrNull()
                if (firstTarget != null) {
                    Surface(
                        color = QazSurfaceElevated.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clickable {
                                val nextX = (firstTarget.gridX + 1).coerceIn(0, 5)
                                val nextY = firstTarget.gridY.coerceIn(0, 3)
                                onNudgeGridItem(firstTarget.folderId, true, nextX, nextY)
                            }
                            .testTag("desktop_snap_nudge_btn"),
                    ) {
                        Text(
                            text = "Snap Grid (${firstTarget.title}: ${firstTarget.gridX.coerceAtLeast(0)},${firstTarget.gridY.coerceAtLeast(0)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            if (draggingApp != null) {
                Surface(
                    color = QazSurfaceElevated.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazEmerald),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp),
                ) {
                    Text(
                        text = when {
                            hoveredFolderId != null -> "Drop to add \"${draggingApp?.name}\" to folder"
                            hoveredTargetAppId != null -> "Drop to create folder with \"${draggingApp?.name}\""
                            else -> "Dragging \"${draggingApp?.name}\"..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // 8. Recently Used Strip (hidden in Clean Mode or during search)
        if (!cleanMode && searchQuery.isEmpty() && recentApps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("desktop_recent_strip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Default.History, contentDescription = "Recently Used", tint = QazCyan, modifier = Modifier.size(14.dp))
                recentApps.forEach { recent ->
                    Surface(
                        color = QazSurface.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onCoinSound()
                                onLaunchApp(recent)
                            }
                            .testTag("desktop_recent_${recent.appId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Image(
                                painter = painterResource(id = QazIconCatalog.drawableForKey(recent.iconKey)),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp).clip(CircleShape),
                            )
                            Text(recent.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // 9. Compact Bottom Core Modules Dock (up to 5 customizable pinned modules)
        if (searchQuery.isEmpty() && dockApps.isNotEmpty()) {
            Surface(
                color = QazSurface.copy(alpha = 0.78f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("desktop_dock_row"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dockApps.forEach { dockApp ->
                        Column(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onCoinSound()
                                    onLaunchApp(dockApp)
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .testTag("desktop_dock_item_${dockApp.appId}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Image(
                                painter = painterResource(id = QazIconCatalog.drawableForKey(dockApp.iconKey)),
                                contentDescription = "${dockApp.name} dock icon",
                                modifier = Modifier.size(30.dp).clip(CircleShape),
                            )
                            Text(
                                text = dockApp.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (createFolderDialogOpen) {
        var folderTitle by remember { mutableStateOf("New Folder") }
        var selectedTint by remember { mutableStateOf(FolderTintFamily.HOLO_PRISM) }
        AlertDialog(
            onDismissRequest = { createFolderDialogOpen = false },
            containerColor = QazSurfaceElevated,
            title = { Text("Create QAZ Orb Folder", color = QazCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = folderTitle,
                        onValueChange = { folderTitle = it.take(18) },
                        singleLine = true,
                        label = { Text("Folder Name") },
                        modifier = Modifier.fillMaxWidth().testTag("desktop_new_folder_input"),
                    )
                    Text("Glass Sphere Tint", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FolderTintFamily.entries.forEach { tint ->
                            val selected = tint == selectedTint
                            Surface(
                                color = if (selected) Color(tint.primaryHex).copy(alpha = 0.24f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) Color(tint.primaryHex) else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedTint = tint },
                            ) {
                                Text(
                                    text = tint.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(tint.primaryHex) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFolder(folderTitle, selectedTint, state.activeDesktopPage)
                        createFolderDialogOpen = false
                    },
                    modifier = Modifier.testTag("desktop_new_folder_confirm_btn"),
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { createFolderDialogOpen = false }) { Text("Cancel") }
            },
        )
    }

    renameTargetFolder?.let { target ->
        var nextTitle by remember(target.folderId) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTargetFolder = null },
            containerColor = QazSurfaceElevated,
            title = { Text("Rename Folder", color = QazCyan) },
            text = {
                OutlinedTextField(
                    value = nextTitle,
                    onValueChange = { nextTitle = it.take(18) },
                    singleLine = true,
                    label = { Text("Folder Name") },
                    modifier = Modifier.fillMaxWidth().testTag("desktop_rename_folder_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameFolder(target.folderId, nextTitle)
                        renameTargetFolder = null
                    },
                    modifier = Modifier.testTag("desktop_rename_folder_confirm_btn"),
                ) {
                    Text("Rename")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTargetFolder = null }) { Text("Cancel") }
            },
        )
    }

    folderAssignTargetApp?.let { targetApp ->
        AlertDialog(
            onDismissRequest = { folderAssignTargetApp = null },
            containerColor = QazSurfaceElevated,
            title = { Text("Move \"${targetApp.name}\" to Folder", color = QazEmerald) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            onMoveAppToFolder(targetApp.appId, null)
                            folderAssignTargetApp = null
                        },
                        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 44.dp),
                    ) {
                        Text("Desktop Root (No Folder)")
                    }
                    state.desktopFolders.forEach { fld ->
                        OutlinedButton(
                            onClick = {
                                onMoveAppToFolder(targetApp.appId, fld.folderId)
                                folderAssignTargetApp = null
                            },
                            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 44.dp),
                        ) {
                            Text("${fld.title} (${QazDesktopLayoutConfig.titleForPage(fld.pageIndex)})")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { folderAssignTargetApp = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun DesktopToolbarPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else QazSurface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) accent else QazBorder),
        modifier = Modifier
            .sizeIn(minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = if (selected) accent else MaterialTheme.colorScheme.onSurface)
        }
    }
}

private fun badgeInfoForApp(app: DesktopAppEntity): Pair<String, Color>? = when (app.category) {
    AppCategory.X11_APP.name -> "X11" to QazMagenta
    AppCategory.PACKAGE.name -> "PKG" to QazCyan
    AppCategory.ANDROID_SHORTCUT.name -> "ANDROID" to QazEmerald
    AppCategory.LINUX_APP.name -> "CLI" to QazAmber
    else -> null
}

@Composable
private fun DesktopIconTile(
    app: DesktopAppEntity,
    badgeInfo: Pair<String, Color>?,
    showSubtitle: Boolean,
    onClick: () -> Unit,
    testTagOverride: String? = null,
) {
    Surface(
        color = QazSurface.copy(alpha = 0.82f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minWidth = 88.dp, minHeight = 108.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTagOverride ?: "desktop_icon_${app.appId}"),
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
            if (badgeInfo != null) {
                Surface(
                    color = badgeInfo.second.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, badgeInfo.second.copy(alpha = 0.65f)),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(
                        text = badgeInfo.first,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeInfo.second,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(id = QazIconCatalog.drawableForKey(app.iconKey)),
                    contentDescription = "${app.name} desktop icon",
                    modifier = Modifier.size(56.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showSubtitle) {
                    Text(
                        text = app.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
