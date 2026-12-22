package com.example.qaz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ViewSidebar
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.model.AndroidShortcutTemplate
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.model.UiLayoutMode
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTaskbarBg
import com.example.ui.theme.QazTerminalBg

/**
 * Landscape Linux Desktop Mode:
 * - Top desktop menu bar with Applications / Places / Windows / Protection / View dropdown menus
 * - Left vertical app dock
 * - Center freeform multi-window stage (independent draggable/resizable overlays)
 * - Collapsible right quick-panel (Mini WinampVLC + Protection + Android Apps Place scroll-down drawer)
 * - Bottom Linux window taskbar
 */
@Composable
fun LinuxDesktopModeLayout(
    state: QazDesktopUiState,
    activeTier: IsolationTier,
    onNavigate: (DesktopRoute) -> Unit,
    onOpenFloatingWindow: (DesktopRoute, LinuxAppKind?) -> Unit,
    onOpenLinuxApp: (LinuxAppKind) -> Unit,
    onLaunchDesktopApp: (DesktopAppEntity) -> Unit,
    onSelectTier: (IsolationTier) -> Unit,
    onSelectTierMode: (TierSelectionMode) -> Unit,
    onSelectLayoutMode: (UiLayoutMode) -> Unit,
    onSetFreeformEnabled: (Boolean) -> Unit,
    onToggleAudio: () -> Unit,
    onFocusWindow: (String) -> Unit,
    onMinimizeWindow: (String) -> Unit,
    onToggleMaximizeWindow: (String) -> Unit,
    onMoveWindow: (String, Float, Float, Float, Float) -> Unit,
    onResizeWindow: (String, Float, Float, Float, Float) -> Unit,
    onSnapWindow: (String, Boolean, Float, Float) -> Unit,
    onCloseWindow: (String) -> Unit,
    onSetWindowTierOverride: (String, IsolationTier) -> Unit,
    onCascadeWindows: () -> Unit,
    onTileWindows: (Float, Float) -> Unit,
    onMinimizeAllWindows: () -> Unit,
    onSpawnTabInTier: (IsolationTier) -> Unit,
    onSelectFilesTier: (IsolationTier) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onPinAndroidTemplate: (AndroidShortcutTemplate) -> Unit,
    onAddCustomShortcut: (String, String) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onLaunchAndroidTarget: (String, String) -> Unit,
    routeContent: @Composable (DesktopRoute, LinuxAppKind?) -> Unit,
    modifier: Modifier = Modifier,
    onToggleHud: () -> Unit = {},
    onOpenAndroidTray: () -> Unit = {},
    onOpenCompanion: () -> Unit = {},
    onCoinSound: () -> Unit = {},
    onOpenFloatingApp: ((DesktopAppEntity) -> Unit)? = null,
    onRegenerateAppCoin: ((DesktopAppEntity) -> Unit)? = null,
    onTogglePinApp: ((DesktopAppEntity) -> Unit)? = null,
    onTrashApp: ((DesktopAppEntity) -> Unit)? = null,
    onMoveApp: ((DesktopAppEntity, Int) -> Unit)? = null,
    onOpenTrash: () -> Unit = {},
    onRunRescue: () -> Unit = {},
    onToggleCompanionBubbleLock: () -> Unit = {},
    onSaveCompanionBubblePosition: (Float, Float) -> Unit = { _, _ -> },
    onBubbleBounceImpact: (Int) -> Unit = {},
    onSetWindowGroup: (String, String) -> Unit = { _, _ -> },
    onMinimizeWindowGroup: (String) -> Unit = {},
    onRestoreWindowGroup: (String) -> Unit = {},
    desktopShellContent: (@Composable () -> Unit)? = null,
    onSelectDesktopLayoutPreset: (com.example.qaz.model.QazDesktopLayoutPreset) -> Unit = {},
    onSelectQazIconPack: (com.example.qaz.model.QazIconPackId) -> Unit = {},
    onUpdateDesktopRailConfig: (com.example.qaz.model.QazDesktopRailConfig) -> Unit = {},
    onFourTapHiddenGems: () -> Unit = {},
) {
    val activePreset = com.example.qaz.model.QazDesktopLayoutPreset.fromIdOrDefault(state.preferences.desktopLayoutPreset)
    val activePack = com.example.qaz.model.QazIconPackId.fromIdOrDefault(state.preferences.qazIconPackId)

    var openTopMenu by remember { mutableStateOf<String?>(null) }
    var activeLinuxWorkspace by rememberSaveable { mutableStateOf(1) }
    var sidePanelVisible by rememberSaveable(activePreset.name) {
        mutableStateOf<Boolean>(activePreset.rightStatusPanelVisibleByDefault)
    }

    val tierMode = TierSelectionMode.entries.firstOrNull { it.name == state.preferences.tierSelectionMode }
        ?: TierSelectionMode.AUTO
    val layoutMode = UiLayoutMode.entries.firstOrNull { it.name == state.preferences.uiLayoutMode }
        ?: UiLayoutMode.AUTO

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("linux_desktop_mode_root"),
    ) {
        // Top Linux Desktop Menu Bar
        Surface(
            color = QazTaskbarBg.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                Image(
                    painter = painterResource(id = R.drawable.qaz_launcher_foreground),
                    contentDescription = "QAZ Linux Desktop",
                    modifier = Modifier.size(28.dp),
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Applications Dropdown
                    Box {
                        DesktopBarMenuButton("Applications ▾", "linux_menu_apps") { openTopMenu = "apps" }
                        DropdownMenu(
                            expanded = openTopMenu == "apps",
                            onDismissRequest = { openTopMenu = null },
                            containerColor = QazSurfaceElevated,
                        ) {
                            listOf(
                                DesktopRoute.TERMINAL,
                                DesktopRoute.MESSENGER,
                                DesktopRoute.QAZ_COMPANION,
                                DesktopRoute.MEDIA_PLAYER,
                                DesktopRoute.POWER_MANAGER,
                                DesktopRoute.VIM_EDITOR,
                                DesktopRoute.FILES,
                                DesktopRoute.PYTHON_CONTAINER,
                                DesktopRoute.X11_DISPLAY,
                                DesktopRoute.PACKAGE_MANAGER,
                                DesktopRoute.PLUGIN_MANAGER,
                                DesktopRoute.SETTINGS,
                            ).forEach { route ->
                                DropdownMenuItem(
                                    text = { Text(route.title) },
                                    onClick = {
                                        openTopMenu = null
                                        onNavigate(route)
                                    },
                                )
                            }
                            HorizontalDivider()
                            listOf(
                                DesktopRoute.QAZ_ACADEMY,
                                DesktopRoute.QAZ_MATH_ENGINE,
                                DesktopRoute.QAZ_PERSONA_STUDIO,
                                DesktopRoute.VERA_BISHOP_CORE,
                                DesktopRoute.QAZ_ROOTLESS_SWORD,
                                DesktopRoute.QAZ_STORE,
                                DesktopRoute.QAZ_PRO_KEYBOARD,
                            ).forEach { route ->
                                DropdownMenuItem(
                                    text = { Text("${route.title} (Standalone)") },
                                    onClick = {
                                        openTopMenu = null
                                        onOpenFloatingWindow(route, null)
                                    },
                                )
                            }
                            HorizontalDivider()
                            LinuxAppKind.entries.forEach { tool ->
                                DropdownMenuItem(
                                    text = { Text("${tool.command} — ${tool.title}") },
                                    onClick = {
                                        openTopMenu = null
                                        onOpenLinuxApp(tool)
                                    },
                                )
                            }
                        }
                    }

                    // Places Dropdown
                    Box {
                        DesktopBarMenuButton("Places ▾", "linux_menu_places") { openTopMenu = "places" }
                        DropdownMenu(
                            expanded = openTopMenu == "places",
                            onDismissRequest = { openTopMenu = null },
                            containerColor = QazSurfaceElevated,
                        ) {
                            IsolationTier.entries.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text("Files: ${t.shortTitle}") },
                                    onClick = {
                                        openTopMenu = null
                                        onSelectFilesTier(t)
                                        onNavigate(DesktopRoute.FILES)
                                    },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Android Applications Place") },
                                onClick = {
                                    openTopMenu = null
                                    onNavigate(DesktopRoute.ANDROID_SHORTCUTS)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("System Volumes & Bridge") },
                                onClick = {
                                    openTopMenu = null
                                    onNavigate(DesktopRoute.SYSTEM_VOLUMES)
                                },
                            )
                        }
                    }

                    // Windows Dropdown
                    Box {
                        DesktopBarMenuButton("Windows (${state.floatingWindows.size}) ▾", "linux_menu_windows") { openTopMenu = "windows" }
                        DropdownMenu(
                            expanded = openTopMenu == "windows",
                            onDismissRequest = { openTopMenu = null },
                            containerColor = QazSurfaceElevated,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Cascade Windows") },
                                onClick = {
                                    openTopMenu = null
                                    onCascadeWindows()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Tile Visible Windows") },
                                onClick = {
                                    openTopMenu = null
                                    onTileWindows(760f, 440f)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Show Desktop (Minimize All)") },
                                onClick = {
                                    openTopMenu = null
                                    onMinimizeAllWindows()
                                },
                            )
                            if (state.floatingWindows.isNotEmpty()) {
                                HorizontalDivider()
                                state.floatingWindows.forEach { win ->
                                    DropdownMenuItem(
                                        text = { Text(if (win.isMinimized) "${win.title} (Minimized)" else win.title) },
                                        onClick = {
                                            openTopMenu = null
                                            onFocusWindow(win.id)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Protection Dropdown (Auto-Protect vs User Choice)
                    Box {
                        DesktopBarMenuButton("Protection ▾", "linux_menu_protection") { openTopMenu = "protect" }
                        DropdownMenu(
                            expanded = openTopMenu == "protect",
                            onDismissRequest = { openTopMenu = null },
                            containerColor = QazSurfaceElevated,
                        ) {
                            TierSelectionMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text("${mode.label} Mode") },
                                    trailingIcon = if (mode == tierMode) {
                                        { Icon(Icons.Default.Check, contentDescription = null, tint = QazEmerald) }
                                    } else null,
                                    onClick = {
                                        openTopMenu = null
                                        onSelectTierMode(mode)
                                    },
                                )
                            }
                            HorizontalDivider()
                            IsolationTier.entries.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text("Lock ${t.shortTitle}") },
                                    trailingIcon = if (t == activeTier) {
                                        { Icon(Icons.Default.Check, contentDescription = null, tint = tierAccentColor(t)) }
                                    } else null,
                                    onClick = {
                                        openTopMenu = null
                                        onSelectTier(t)
                                    },
                                )
                            }
                        }
                    }

                    // View Dropdown
                    Box {
                        DesktopBarMenuButton("View ▾", "linux_menu_view") { openTopMenu = "view" }
                        DropdownMenu(
                            expanded = openTopMenu == "view",
                            onDismissRequest = { openTopMenu = null },
                            containerColor = QazSurfaceElevated,
                        ) {
                            UiLayoutMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label) },
                                    trailingIcon = if (mode == layoutMode) {
                                        { Icon(Icons.Default.Check, contentDescription = null, tint = QazCyan) }
                                    } else null,
                                    onClick = {
                                        openTopMenu = null
                                        onSelectLayoutMode(mode)
                                    },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Freeform Multi-Window: ${if (state.preferences.freeformModeEnabled) "ON" else "OFF"}") },
                                onClick = {
                                    openTopMenu = null
                                    onSetFreeformEnabled(!state.preferences.freeformModeEnabled)
                                },
                            )
                        }
                    }

                    // Linux-Styled Virtual Workspace Pager (WS 1..4) + X11 Session Badge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .testTag("linux_workspace_pager"),
                    ) {
                        (1..4).forEach { ws ->
                            val selected = ws == activeLinuxWorkspace
                            Surface(
                                color = if (selected) QazCyan.copy(alpha = 0.24f) else QazTerminalBg.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        activeLinuxWorkspace = ws
                                        if (ws == 1) onMinimizeAllWindows()
                                    }
                                    .testTag("linux_ws_$ws"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = "WS$ws",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                        Surface(
                            color = QazEmerald.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "DISPLAY=:0",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazEmerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                WorkspaceIndicator(
                    activeTier = activeTier,
                    workspaceRestored = state.workspaceRestored,
                    workspacePersistedAtMs = state.workspacePersistedAtMs,
                    onSelectTier = onSelectTier,
                    tierSelectionMode = tierMode,
                    onSelectTierMode = onSelectTierMode,
                )

                QazLiveClockPill()

                DeviceHudPill(
                    snapshot = state.deviceSnapshot,
                    powerPolicy = state.powerPolicy,
                    expanded = state.hudExpanded,
                    onToggleExpand = onToggleHud,
                )

                IconButton(
                    onClick = { sidePanelVisible = !sidePanelVisible },
                    modifier = Modifier.size(48.dp).testTag("linux_side_panel_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ViewSidebar,
                        contentDescription = "Toggle Side Panel",
                        tint = if (sidePanelVisible) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onToggleAudio,
                    modifier = Modifier.size(48.dp).testTag("top_audio_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (state.preferences.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle Desktop Audio",
                        tint = if (state.preferences.audioEnabled) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            QazDesktopPresetAndPackBar(
                activePreset = activePreset,
                activeIconPack = activePack,
                onSelectPreset = onSelectDesktopLayoutPreset,
                onSelectIconPack = onSelectQazIconPack,
            )
            QazNeonHairlineBar()
        }
    }

        // Main Linux Workspace Row (Left Dock + Freeform Stage + Collapsible Right Panel)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            // Left Vertical Quick-Launch Rail
            Surface(
                color = QazTaskbarBg.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.7f)),
                modifier = Modifier
                    .width(62.dp)
                    .fillMaxHeight()
                    .testTag("qaz_desktop_launcher_rail"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LinuxDockIcon("Desktop", Icons.Default.Apps, "linux_dock_desktop") { onMinimizeAllWindows() }
                    LinuxDockIcon("Term", Icons.Default.Terminal, "linux_dock_terminal") { onOpenFloatingWindow(DesktopRoute.TERMINAL, null) }
                    LinuxDockIcon("Academy", Icons.Default.School, "linux_dock_academy") { onOpenFloatingWindow(DesktopRoute.QAZ_ACADEMY, null) }
                    LinuxDockIcon("Math", Icons.Default.Calculate, "linux_dock_math") { onOpenFloatingWindow(DesktopRoute.QAZ_MATH_ENGINE, null) }
                    LinuxDockIcon("Persona", Icons.Default.Psychology, "linux_dock_persona") { onOpenFloatingWindow(DesktopRoute.QAZ_PERSONA_STUDIO, null) }
                    LinuxDockIcon("Vera", Icons.Default.Pets, "linux_dock_vera") { onOpenFloatingWindow(DesktopRoute.VERA_BISHOP_CORE, null) }
                    LinuxDockIcon("RPG", Icons.Default.SportsEsports, "linux_dock_rpg") { onOpenFloatingWindow(DesktopRoute.QAZ_ROOTLESS_SWORD, null) }
                    LinuxDockIcon("Store", Icons.Default.Storefront, "linux_dock_store") { onOpenFloatingWindow(DesktopRoute.QAZ_STORE, null) }
                    LinuxDockIcon("KeyPro", Icons.Default.Keyboard, "linux_dock_keyboard") { onOpenFloatingWindow(DesktopRoute.QAZ_PRO_KEYBOARD, null) }
                    LinuxDockIcon("Chat", Icons.AutoMirrored.Filled.Chat, "linux_dock_messenger") { onOpenFloatingWindow(DesktopRoute.MESSENGER, null) }
                    LinuxDockIcon("QAZ", Icons.Default.Face, "linux_dock_companion") { onOpenCompanion() }
                    LinuxDockIcon("Files", Icons.Default.FolderOpen, "linux_dock_files") { onOpenFloatingWindow(DesktopRoute.FILES, null) }
                    LinuxDockIcon("Vim", Icons.Default.EditNote, "linux_dock_vim") { onOpenFloatingWindow(DesktopRoute.VIM_EDITOR, null) }
                    LinuxDockIcon("Media", Icons.Default.MusicNote, "linux_dock_media") { onOpenFloatingWindow(DesktopRoute.MEDIA_PLAYER, null) }
                    LinuxDockIcon("Linux", Icons.Default.Code, "linux_dock_linux") { onOpenFloatingWindow(DesktopRoute.LINUX_SUITE, state.activeLinuxApp) }
                    LinuxDockIcon("X11", Icons.Default.DesktopWindows, "linux_dock_x11") { onOpenFloatingWindow(DesktopRoute.X11_DISPLAY, null) }
                    LinuxDockIcon("Power", Icons.Default.Bolt, "linux_dock_power") { onOpenFloatingWindow(DesktopRoute.POWER_MANAGER, null) }
                    LinuxDockIcon("Prefs", Icons.Default.Settings, "linux_dock_settings") { onOpenFloatingWindow(DesktopRoute.SETTINGS, null) }
                    LinuxDockIcon("Trash", Icons.Default.DeleteOutline, "dock_trash_btn") { onOpenTrash() }
                }
            }

            // Center Stage: Freeform Multi-Window Overlay or Full-Pane Fallback
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                val cleanBackdrop: @Composable () -> Unit = {
                    val reduceMotion = state.motionPolicy.isReducedMotion
                    val batterySaver = !state.powerPolicy.decorativeMotionEnabled ||
                        state.powerPolicy.profile == com.example.qaz.power.PowerProfile.EFFICIENCY ||
                        state.powerPolicy.profile == com.example.qaz.power.PowerProfile.LOW_RESOURCE ||
                        state.deviceSnapshot.power.batterySaverEnabled == true
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (desktopShellContent != null) {
                            desktopShellContent()
                        } else {
                            DesktopShellScreen(
                                state = state,
                                activeTier = activeTier,
                                onSelectTier = onSelectTier,
                                onLaunchApp = onLaunchDesktopApp,
                                onSpawnTabInTier = onSpawnTabInTier,
                                onSelectTierMode = onSelectTierMode,
                                workspaceInitiallyExpanded = false,
                                onOpenAndroidTray = onOpenAndroidTray,
                                onCoinSound = onCoinSound,
                                onOpenFloatingApp = onOpenFloatingApp,
                                onRegenerateAppCoin = onRegenerateAppCoin,
                                onTogglePinApp = onTogglePinApp,
                                onTrashApp = onTrashApp,
                                onMoveApp = onMoveApp,
                                isMobileMode = false,
                            )
                        }
                        QazMovableCompanionBubbleArena(
                            locked = state.preferences.companionBubbleLocked,
                            savedXFrac = state.preferences.companionBubbleXFrac,
                            savedYFrac = state.preferences.companionBubbleYFrac,
                            onOpenCompanion = {
                                onCoinSound()
                                onOpenCompanion()
                            },
                            onToggleLock = onToggleCompanionBubbleLock,
                            onSavePosition = onSaveCompanionBubblePosition,
                            onBounceImpact = onBubbleBounceImpact,
                            modifier = Modifier.fillMaxSize(),
                            mascotConfig = com.example.qaz.model.QazFloatingMascotConfig(
                                locked = state.preferences.companionBubbleLocked,
                                wallDamping = state.preferences.mascotWallDamping,
                                doubleTapFlourishEnabled = state.preferences.mascotDoubleTapFlourish,
                                reduceMotionActive = reduceMotion,
                                batterySaverActive = batterySaver,
                            ),
                            reduceMotionActive = reduceMotion,
                            batterySaverActive = batterySaver,
                            onFourTapHiddenGems = onFourTapHiddenGems,
                            companionMood = state.activeMoodOverride ?: when (state.companionState.mood) {
                                com.example.qaz.companion.CompanionMood.ATTENTIVE -> com.example.qaz.companion.QazMoodState.HAPPY
                                com.example.qaz.companion.CompanionMood.CODING -> com.example.qaz.companion.QazMoodState.EXCITED
                                com.example.qaz.companion.CompanionMood.PLAYING_MUSIC -> com.example.qaz.companion.QazMoodState.CELEBRATING
                                com.example.qaz.companion.CompanionMood.CAUTIOUS -> com.example.qaz.companion.QazMoodState.SHIELDED
                                com.example.qaz.companion.CompanionMood.CURIOUS -> com.example.qaz.companion.QazMoodState.SURPRISED
                            },
                        )
                    }
                }
                if (state.preferences.freeformModeEnabled) {
                    FreeformWindowStage(
                        floatingWindows = state.floatingWindows,
                        focusedWindowId = state.focusedWindowId,
                        activeWorkspaceTier = activeTier,
                        onFocusWindow = onFocusWindow,
                        onMinimizeWindow = onMinimizeWindow,
                        onToggleMaximizeWindow = onToggleMaximizeWindow,
                        onMoveWindow = onMoveWindow,
                        onResizeWindow = onResizeWindow,
                        onSnapWindow = onSnapWindow,
                        onCloseWindow = onCloseWindow,
                        onSetWindowTierOverride = onSetWindowTierOverride,
                        onCascadeWindows = onCascadeWindows,
                        onTileWindows = onTileWindows,
                        onSetWindowGroup = onSetWindowGroup,
                        onMinimizeWindowGroup = onMinimizeWindowGroup,
                        onRestoreWindowGroup = onRestoreWindowGroup,
                        backdropContent = cleanBackdrop,
                        windowContent = { win -> routeContent(win.route, win.linuxApp) },
                    )
                } else {
                    if (state.currentRoute == DesktopRoute.DESKTOP) {
                        cleanBackdrop()
                    } else {
                        routeContent(state.currentRoute, state.activeLinuxApp)
                    }
                }
            }

            // Collapsible Right Panel (System Status & Rescue Tools + Mini SkullGems Deck + Protection + Android Apps Place)
            AnimatedVisibility(visible = sidePanelVisible) {
                Surface(
                    color = QazTaskbarBg.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .width(290.dp)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QazDesktopStatusPanel(
                            preset = activePreset,
                            iconPack = activePack,
                            deviceSnapshot = state.deviceSnapshot,
                            activeTier = activeTier,
                            activePtyCount = state.terminalTabs.size,
                            onRunRescue = onRunRescue,
                            onOpenHud = onToggleHud,
                            onOpenPowerManager = { onOpenFloatingWindow(DesktopRoute.POWER_MANAGER, null) },
                            onOpenPackageManager = { onOpenFloatingWindow(DesktopRoute.PACKAGE_MANAGER, null) },
                            onOpenThemeStudio = { onOpenFloatingWindow(DesktopRoute.SETTINGS, null) },
                        )

                        // Mini SkullGems Deck
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("SKULLGEMS v1.0 MINI", style = MaterialTheme.typography.labelMedium, color = QazCyan)
                                Text(
                                    text = state.mediaState.currentTrack?.title ?: "No Track",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = onMediaPlayPause, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            imageVector = if (state.mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play or Pause",
                                            tint = QazMagenta,
                                        )
                                    }
                                    IconButton(onClick = onMediaNext, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.SkipNext, contentDescription = "Next Track", tint = QazCyan)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Surface(
                                        color = QazCyan.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .clickable { onOpenFloatingWindow(DesktopRoute.MEDIA_PLAYER, null) },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                            Text("Deck", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                        }
                                    }
                                }
                            }
                        }

                        SystemStatusAndToolsCard(
                            deviceSnapshot = state.deviceSnapshot,
                            activeTier = activeTier,
                            activePtyCount = state.terminalTabs.size,
                            installedPkgCount = state.allApps.count { it.isInstalled },
                            onOpenHud = onToggleHud,
                            onOpenPowerManager = { onOpenFloatingWindow(DesktopRoute.POWER_MANAGER, null) },
                            onOpenPackageManager = { onOpenFloatingWindow(DesktopRoute.PACKAGE_MANAGER, null) },
                            onOpenCompanion = onOpenCompanion,
                            onRunRescue = onRunRescue,
                        )

                        // Active Protection Reason
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, tierAccentColor(activeTier).copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = tierAccentColor(activeTier), modifier = Modifier.size(16.dp))
                                Text(state.protectionNotice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        AndroidAppsPlacePanel(
                            allApps = state.allApps,
                            onPinTemplate = onPinAndroidTemplate,
                            onAddCustomShortcut = onAddCustomShortcut,
                            onRemoveShortcut = onRemoveShortcut,
                            onLaunchTarget = onLaunchAndroidTarget,
                            maxListHeight = 200.dp,
                            showCustomBuilder = false,
                        )
                    }
                }
            }
        }

        // Single Coherent Bottom QAZ Workspace Bar (Window Strip + Cascade/Tile Controls)
        Surface(
            color = QazTaskbarBg.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qaz_workspace_bar"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                QazNeonHairlineBar()
                Row(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.floatingWindows.isEmpty()) {
                        Text(
                            text = "QAZ Workspace Bar · ${activePreset.title} · ${activePack.title} · ${state.protectionNotice}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        state.floatingWindows.forEach { win ->
                            val focused = win.id == state.focusedWindowId && !win.isMinimized
                            Surface(
                                color = if (focused) QazCyan.copy(alpha = 0.2f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (focused) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable { onFocusWindow(win.id) }
                                    .testTag("linux_taskbar_${win.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (win.isMinimized) "${win.title} [min]" else win.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (focused) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                    IconButton(
                                        onClick = { onCloseWindow(win.id) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close ${win.title}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.floatingWindows.size >= 2) {
                    DesktopBarMenuButton("Cascade", "linux_taskbar_cascade") { onCascadeWindows() }
                    DesktopBarMenuButton("Tile", "linux_taskbar_tile") { onTileWindows(760f, 440f) }
                }
                DesktopBarMenuButton("Desktop", "linux_taskbar_desktop") { onMinimizeAllWindows() }
            }
            }
        }
    }
}

@Composable
private fun DesktopBarMenuButton(
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = QazTerminalBg.copy(alpha = 0.55f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = QazAmber)
        }
    }
}

@Composable
private fun LinuxDockIcon(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = QazCyan, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
