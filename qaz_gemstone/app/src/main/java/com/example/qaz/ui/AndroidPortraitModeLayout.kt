package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.qaz.core.AndroidQuickTilesProbe
import com.example.qaz.core.QuickTileAction
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.model.AndroidShortcutTemplate
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.model.UiLayoutMode
import com.example.qaz.power.PowerProfile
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
 * Portrait / Vertical Android UI Mode:
 * - Android status bar with pull-down Quick Shade & Scroll-Down Menu Border
 * - 4-column Android launcher app grid + inline Android Applications Place scroll-down drawer
 * - Simultaneous freeform multi-window overlays when icons are opened
 * - Bottom Android Navigation Bar with Recents/Windows switcher
 */
@Composable
fun AndroidPortraitModeLayout(
    state: QazDesktopUiState,
    activeTier: IsolationTier,
    onNavigate: (DesktopRoute) -> Unit,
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
    onSelectOperatorProfile: (String) -> Unit = {},
    onLaunchQuickTile: (QuickTileAction) -> Unit = {},
    onSelectPowerProfile: (PowerProfile) -> Unit = {},
    onSetAudioVolume: (Float) -> Unit = {},
    onOpenFloatingApp: ((DesktopAppEntity) -> Unit)? = null,
    onRegenerateAppCoin: ((DesktopAppEntity) -> Unit)? = null,
    onTogglePinApp: ((DesktopAppEntity) -> Unit)? = null,
    onTrashApp: ((DesktopAppEntity) -> Unit)? = null,
    onMoveApp: ((DesktopAppEntity, Int) -> Unit)? = null,
    onOpenTrash: () -> Unit = {},
    onOpenTerminal: () -> Unit = {},
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onToggleCompanionBubbleLock: () -> Unit = {},
    onSaveCompanionBubblePosition: (Float, Float) -> Unit = { _, _ -> },
    onBubbleBounceImpact: (Int) -> Unit = {},
    onSetWindowGroup: (String, String) -> Unit = { _, _ -> },
    onMinimizeWindowGroup: (String) -> Unit = {},
    onRestoreWindowGroup: (String) -> Unit = {},
    desktopShellContent: (@Composable () -> Unit)? = null,
    onFourTapHiddenGems: () -> Unit = {},
) {
    val context = LocalContext.current
    var shadeExpanded by rememberSaveable { mutableStateOf(false) }
    var windowsMenuOpen by remember { mutableStateOf(false) }
    var modeMenuOpen by remember { mutableStateOf(false) }
    var tileStatus by remember { mutableStateOf(AndroidQuickTilesProbe.inspect(context)) }

    LaunchedEffect(shadeExpanded) {
        if (shadeExpanded) {
            tileStatus = AndroidQuickTilesProbe.inspect(context)
        }
    }

    BackHandler(enabled = shadeExpanded) {
        shadeExpanded = false
    }

    val tierMode = TierSelectionMode.entries.firstOrNull { it.name == state.preferences.tierSelectionMode }
        ?: TierSelectionMode.AUTO
    val layoutMode = UiLayoutMode.entries.firstOrNull { it.name == state.preferences.uiLayoutMode }
        ?: UiLayoutMode.AUTO
    val visibleFloating = state.floatingWindows.filterNot { it.isMinimized }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("android_portrait_mode_root"),
    ) {
        // Android UI Top Status Bar + Swipe-Down Glass Quick Shade Handle
        Surface(
            color = QazTaskbarBg.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount > 14f) shadeExpanded = true
                        else if (dragAmount < -14f) shadeExpanded = false
                    }
                },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.currentRoute != DesktopRoute.DESKTOP || visibleFloating.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onMinimizeAllWindows()
                                onNavigate(DesktopRoute.DESKTOP)
                            },
                            modifier = Modifier.size(48.dp).testTag("top_back_desktop_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Home", tint = QazCyan)
                        }
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.qaz_launcher_foreground),
                            contentDescription = "QAZ Android Launcher",
                            modifier = Modifier.size(32.dp).clip(CircleShape),
                        )
                    }

                    Text(
                        text = if (visibleFloating.isNotEmpty()) "${visibleFloating.size} Open" else if (state.currentRoute == DesktopRoute.DESKTOP) "QAZ Android UI" else state.currentRoute.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    WorkspaceIndicator(
                        activeTier = activeTier,
                        workspaceRestored = state.workspaceRestored,
                        workspacePersistedAtMs = state.workspacePersistedAtMs,
                        onSelectTier = onSelectTier,
                        tierSelectionMode = tierMode,
                        onSelectTierMode = onSelectTierMode,
                    )

                    // Pull-down Quick Shade & Android Apps Place Drawer toggle
                    Surface(
                        color = if (shadeExpanded) QazEmerald.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (shadeExpanded) QazEmerald else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { shadeExpanded = !shadeExpanded }
                            .testTag("android_shade_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(Icons.Default.Android, contentDescription = "Pull down Android Shade", tint = QazEmerald, modifier = Modifier.size(16.dp))
                            Icon(
                                imageVector = if (shadeExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = QazEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    // UI Mode Menu
                    Box {
                        IconButton(
                            onClick = { modeMenuOpen = true },
                            modifier = Modifier.size(48.dp).testTag("android_view_menu_btn"),
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = "Protection and View Menu", tint = QazCyan)
                        }
                        DropdownMenu(
                            expanded = modeMenuOpen,
                            onDismissRequest = { modeMenuOpen = false },
                            containerColor = QazSurfaceElevated,
                        ) {
                            UiLayoutMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label) },
                                    trailingIcon = if (mode == layoutMode) {
                                        { Icon(Icons.Default.Check, contentDescription = null, tint = QazCyan) }
                                    } else null,
                                    onClick = {
                                        modeMenuOpen = false
                                        onSelectLayoutMode(mode)
                                    },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Freeform Multi-Window: ${if (state.preferences.freeformModeEnabled) "ON" else "OFF"}") },
                                onClick = {
                                    modeMenuOpen = false
                                    onSetFreeformEnabled(!state.preferences.freeformModeEnabled)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (state.preferences.audioEnabled) "Mute Audio" else "Enable Audio") },
                                leadingIcon = {
                                    Icon(
                                        if (state.preferences.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    modeMenuOpen = false
                                    onToggleAudio()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Power Manager") },
                                onClick = {
                                    modeMenuOpen = false
                                    onNavigate(DesktopRoute.POWER_MANAGER)
                                },
                            )
                        }
                    }
                }

                // Persistent compact HUD, live clock & active protection notice row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = state.protectionNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = tierAccentColor(activeTier),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    QazLiveClockPill()
                    DeviceHudPill(
                        snapshot = state.deviceSnapshot,
                        powerPolicy = state.powerPolicy,
                        expanded = state.hudExpanded,
                        onToggleExpand = onToggleHud,
                    )
                }

                // Centered pull-down drag handle for Glass Quick Shade
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { shadeExpanded = !shadeExpanded }
                        .padding(top = 2.dp, bottom = 2.dp)
                        .testTag("shade_drag_handle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (shadeExpanded) QazEmerald else QazCyan.copy(alpha = 0.65f)),
                    )
                }
                }
                QazNeonHairlineBar()
            }
        }

        // Pull-Down Glassmorphism Quick Shade + System Tiles + Profiles + Android Apps Place
        AnimatedVisibility(visible = shadeExpanded) {
            QazGlassQuickShade(
                state = state,
                tileStatus = tileStatus,
                tierMode = tierMode,
                onSelectTierMode = onSelectTierMode,
                onSelectLayoutMode = onSelectLayoutMode,
                onLaunchQuickTile = onLaunchQuickTile,
                onSelectOperatorProfile = onSelectOperatorProfile,
                onSelectPowerProfile = onSelectPowerProfile,
                onToggleAudio = onToggleAudio,
                onSetAudioVolume = onSetAudioVolume,
                onOpenPowerManager = { onNavigate(DesktopRoute.POWER_MANAGER) },
                onCollapse = { shadeExpanded = false },
                onPinAndroidTemplate = onPinAndroidTemplate,
                onAddCustomShortcut = onAddCustomShortcut,
                onRemoveShortcut = onRemoveShortcut,
                onLaunchAndroidTarget = onLaunchAndroidTarget,
                onOpenTerminal = onOpenTerminal,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
            )
        }

        // Main Portrait Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val backdrop: @Composable () -> Unit = {
                if (state.currentRoute != DesktopRoute.DESKTOP && !state.preferences.freeformModeEnabled) {
                    routeContent(state.currentRoute, state.activeLinuxApp)
                } else {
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
                                isMobileMode = true,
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
                                reduceMotionActive = state.motionPolicy.isReducedMotion,
                                batterySaverActive = !state.powerPolicy.decorativeMotionEnabled ||
                                    state.powerPolicy.profile == PowerProfile.EFFICIENCY ||
                                    state.powerPolicy.profile == PowerProfile.LOW_RESOURCE ||
                                    state.deviceSnapshot.power.batterySaverEnabled == true,
                            ),
                            reduceMotionActive = state.motionPolicy.isReducedMotion,
                            batterySaverActive = !state.powerPolicy.decorativeMotionEnabled ||
                                state.powerPolicy.profile == PowerProfile.EFFICIENCY ||
                                state.powerPolicy.profile == PowerProfile.LOW_RESOURCE ||
                                state.deviceSnapshot.power.batterySaverEnabled == true,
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
            }

            if (state.preferences.freeformModeEnabled && visibleFloating.isNotEmpty()) {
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
                    backdropContent = backdrop,
                    windowContent = { win -> routeContent(win.route, win.linuxApp) },
                )
            } else {
                backdrop()
            }
        }

        // Bottom Android Navigation Bar + Open Windows Strip
        Surface(
            color = QazTaskbarBg.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                QazNeonHairlineBar()
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                if (state.floatingWindows.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.floatingWindows.forEach { win ->
                            val active = win.id == state.focusedWindowId && !win.isMinimized
                            Surface(
                                color = if (active) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 34.dp)
                                    .clickable { onFocusWindow(win.id) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (win.isMinimized) "${win.title} [min]" else win.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close ${win.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp).clickable { onCloseWindow(win.id) },
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AndroidNavButton("Home", Icons.Default.Apps, state.currentRoute == DesktopRoute.DESKTOP && visibleFloating.isEmpty(), "dock_desktop") {
                        onMinimizeAllWindows()
                        onNavigate(DesktopRoute.DESKTOP)
                    }
                    AndroidNavButton("Terminal", Icons.Default.Terminal, state.currentRoute == DesktopRoute.TERMINAL, "dock_terminal") {
                        onNavigate(DesktopRoute.TERMINAL)
                    }
                    AndroidNavButton("Android", Icons.Default.Android, state.currentRoute == DesktopRoute.ANDROID_SHORTCUTS, "dock_android_place") {
                        onNavigate(DesktopRoute.ANDROID_SHORTCUTS)
                    }
                    AndroidNavButton("SkullGems", Icons.Default.MusicNote, state.currentRoute == DesktopRoute.MEDIA_PLAYER, "dock_media_player") {
                        onNavigate(DesktopRoute.MEDIA_PLAYER)
                    }
                    AndroidNavButton("Trash", Icons.Default.DeleteOutline, false, "dock_trash_btn") {
                        onOpenTrash()
                    }

                    Box {
                        AndroidNavButton("Windows", Icons.Default.Layers, windowsMenuOpen, "dock_windows_menu") {
                            windowsMenuOpen = true
                        }
                        DropdownMenu(
                            expanded = windowsMenuOpen,
                            onDismissRequest = { windowsMenuOpen = false },
                            containerColor = QazSurfaceElevated,
                        ) {
                            DropdownMenuItem(
                                text = { Text("10 Linux Apps Suite") },
                                leadingIcon = { Icon(Icons.Default.Code, contentDescription = null, tint = QazCyan) },
                                onClick = {
                                    windowsMenuOpen = false
                                    onOpenLinuxApp(state.activeLinuxApp)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Cascade Floating Windows") },
                                onClick = {
                                    windowsMenuOpen = false
                                    onCascadeWindows()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Tile Floating Windows") },
                                onClick = {
                                    windowsMenuOpen = false
                                    onTileWindows(360f, 520f)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Minimize All to Home") },
                                onClick = {
                                    windowsMenuOpen = false
                                    onMinimizeAllWindows()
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

@Composable
private fun AndroidNavButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val tint = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) QazCyan.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}
