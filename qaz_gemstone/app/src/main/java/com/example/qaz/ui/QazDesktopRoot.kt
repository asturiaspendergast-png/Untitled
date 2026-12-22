package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.content.Intent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazAdaptiveLayoutFormFactorEngine
import com.example.qaz.engines.QazAdaptiveLayoutPostureEngine
import com.example.qaz.engines.QazDevicePosture
import com.example.qaz.engines.QazHardwareShortcutAction
import com.example.qaz.engines.QazInputAndPostureObserver
import com.example.ui.theme.QazCyberdeckThemeStore
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.IconPackStyle
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.TerminalCursorStyle
import com.example.qaz.model.TerminalSplitLayout
import com.example.qaz.model.UiLayoutMode
import com.example.qaz.theme.QazThemePackageManager
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.qaz.viewmodel.QazDesktopViewModel

@Composable
fun QazDesktopRoot(viewModel: QazDesktopViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingSafMountTier by remember { mutableStateOf(IsolationTier.TIER_4_PYTHON_STORAGE) }
    var pendingTreePurpose by remember { mutableStateOf("VOLUME") }

    val appContext = LocalContext.current
    val safTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        if (pendingTreePurpose == "MUSIC") {
            viewModel.onSafMusicFolderPicked(uri)
        } else {
            viewModel.onSafFolderPicked(uri, pendingSafMountTier)
        }
    }

    val safAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        viewModel.onSafAudioPicked(uri)
    }

    val safAudioMultiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        viewModel.onSafAudioBatchPicked(uris)
    }

    val safOfflineModelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.onSafOfflineModelPicked(uri)
    }

    val safM3uPlaylistLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.onSafM3uPlaylistPicked(uri)
    }

    var pendingCustomIconKey by remember { mutableStateOf("terminal") }
    var pendingExportThemeId by remember { mutableStateOf(QazThemePackageManager.CORE_FALLBACK_THEME_ID) }
    var pendingExportModelManifest by remember { mutableStateOf<com.example.qaz.companion.OfflineLlmManifest?>(null) }

    val customIconPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.onSafCustomIconPicked(uri, pendingCustomIconKey)
    }

    val themeArchiveImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.onSafThemeArchivePicked(uri)
    }

    val themeArchiveExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        viewModel.exportThemePackageToUri(uri, pendingExportThemeId)
    }

    val modelFileExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        viewModel.exportFoundryModelToUri(pendingExportModelManifest, uri)
        pendingExportModelManifest = null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setTelemetryForeground(true)
                Lifecycle.Event.ON_STOP -> viewModel.setTelemetryForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.setTelemetryForeground(true)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setTelemetryForeground(false)
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    var globalCommandPaletteOpen by remember { mutableStateOf(false) }

    val visibleFloating = state.floatingWindows.filterNot { it.isMinimized }
    BackHandler(
        enabled = globalCommandPaletteOpen ||
            state.bootOverlayVisible ||
            state.loginScreenVisible ||
            state.screensaverActive ||
            state.bubbleOcarinaOpen ||
            state.themeStudioOpen ||
            state.openFolderId != null ||
            state.appLibraryOpen ||
            state.desktopEditMode ||
            state.androidTrayOpen ||
            state.trashDialogOpen ||
            state.hudExpanded ||
            state.currentRoute != DesktopRoute.DESKTOP ||
            visibleFloating.isNotEmpty()
    ) {
        when {
            globalCommandPaletteOpen -> globalCommandPaletteOpen = false
            state.bootOverlayVisible -> viewModel.dismissBootOverlay()
            state.loginScreenVisible -> viewModel.replayBootOverlay()
            state.bubbleOcarinaOpen -> viewModel.closeBubbleOcarinaStudio()
            state.screensaverActive -> viewModel.closeScreensaverMode()
            state.themeStudioOpen -> viewModel.setThemeStudioOpen(false)
            state.openFolderId != null -> viewModel.closeFolder()
            state.appLibraryOpen -> viewModel.setAppLibraryOpen(false)
            state.desktopEditMode -> viewModel.setDesktopEditMode(false)
            state.androidTrayOpen -> viewModel.setAndroidTrayOpen(false)
            state.trashDialogOpen -> viewModel.setTrashDialogOpen(false)
            state.hudExpanded -> viewModel.setHudExpanded(false)
            else -> {
                val topWin = visibleFloating.maxByOrNull { it.zIndex }
                if (topWin != null) {
                    viewModel.minimizeFloatingWindow(topWin.id)
                } else {
                    viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false)
                }
            }
        }
    }

    val activeTab = state.terminalTabs.firstOrNull { it.sessionId == state.activeTabId }
        ?: state.terminalTabs.firstOrNull()
    val activeTier = activeTab?.tier ?: IsolationTier.fromLevel(state.preferences.activeTierLevel)
    val glassContrastMode = GlassContrastMode.fromNameOrDefault(state.preferences.glassContrastMode)
    val glassMaterialPreset = GlassMaterialPreset.fromNameOrDefault(state.preferences.glassMaterialPreset)

    QazWallpaperBackground(
        wallpaperFamily = state.preferences.wallpaperFamily,
        contrastMode = glassContrastMode,
    ) {
        val postureSpec by QazAdaptiveLayoutPostureEngine.activeSpec.collectAsStateWithLifecycle()
        val liveInput = remember(appContext) { QazInputAndPostureObserver.inspectInputDevices(appContext) }
        val foldableHingeActive = postureSpec.posture == QazDevicePosture.HALF_OPENED_BOOK ||
            postureSpec.posture == QazDevicePosture.HALF_OPENED_TABLETOP

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (
                        val action = QazInputAndPostureObserver.resolveShortcut(
                            key = keyEvent.key,
                            isCtrlPressed = keyEvent.isCtrlPressed,
                            isShiftPressed = keyEvent.isShiftPressed,
                        )
                    ) {
                        QazHardwareShortcutAction.ToggleCommandPalette -> {
                            globalCommandPaletteOpen = !globalCommandPaletteOpen
                            true
                        }
                        QazHardwareShortcutAction.ToggleThemeMode -> {
                            QazCyberdeckThemeStore.toggleThemeMode(appContext)
                            true
                        }
                        QazHardwareShortcutAction.OpenQazLink -> {
                            globalCommandPaletteOpen = false
                            viewModel.navigateTo(DesktopRoute.QAZ_LINK_HUB, openAsFreeform = false)
                            true
                        }
                        QazHardwareShortcutAction.DismissOverlay -> {
                            if (globalCommandPaletteOpen) {
                                globalCommandPaletteOpen = false
                                true
                            } else {
                                false
                            }
                        }
                        is QazHardwareShortcutAction.JumpWorkspace -> {
                            globalCommandPaletteOpen = false
                            viewModel.navigateTo(action.route, openAsFreeform = false)
                            true
                        }
                        QazHardwareShortcutAction.None -> false
                    }
                },
        ) {
            val widthDpInt = maxWidth.value.toInt().coerceAtLeast(320)
            val heightDpInt = maxHeight.value.toInt().coerceAtLeast(280)
            val fontScale = LocalDensity.current.fontScale
            val adaptivePlan = remember(
                widthDpInt,
                heightDpInt,
                fontScale,
                foldableHingeActive,
                liveInput.hasPointerOrMouse,
                state.multiPlatformConfig.forceDesktopMultiPane,
            ) {
                QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(
                    widthDp = widthDpInt,
                    heightDp = heightDpInt,
                    fontScale = fontScale,
                    foldableHingePresent = foldableHingeActive,
                    dexPointerActive = state.multiPlatformConfig.forceDesktopMultiPane || liveInput.hasPointerOrMouse,
                )
            }
            LaunchedEffect(widthDpInt, heightDpInt, postureSpec.posture) {
                viewModel.updateViewportMetricsDp(widthDpInt, heightDpInt)
                if (postureSpec.widthDp != widthDpInt || postureSpec.heightDp != heightDpInt) {
                    QazAdaptiveLayoutPostureEngine.applyLayout(
                        availableWidthDp = widthDpInt,
                        availableHeightDp = heightDpInt,
                        posture = postureSpec.posture,
                        hingeWidthDp = postureSpec.hingeSafeGutterDp,
                    )
                }
            }
            val layoutMode = UiLayoutMode.entries.firstOrNull { it.name == state.preferences.uiLayoutMode }
                ?: UiLayoutMode.AUTO
            val isLinuxDesktopMode = when (layoutMode) {
                UiLayoutMode.LINUX_DESKTOP -> true
                UiLayoutMode.ANDROID_PORTRAIT -> false
                UiLayoutMode.AUTO -> adaptivePlan.recommendsLinuxDesktopShell
            }

            val routeRenderer: @Composable (DesktopRoute, LinuxAppKind?) -> Unit = { route, linuxApp ->
                QazAppRouteContent(
                    route = route,
                    linuxApp = linuxApp,
                    state = state,
                    activeTier = activeTier,
                    isLinuxDesktopMode = isLinuxDesktopMode,
                    viewModel = viewModel,
                    onPickSafFolder = { targetTier ->
                        pendingTreePurpose = "VOLUME"
                        pendingSafMountTier = targetTier
                        safTreeLauncher.launch(null)
                    },
                    onPickSafAudio = { safAudioLauncher.launch(arrayOf("audio/*")) },
                    onPickSafAudioMulti = { safAudioMultiLauncher.launch(arrayOf("audio/*")) },
                    onPickSafAudioFolder = {
                        pendingTreePurpose = "MUSIC"
                        safTreeLauncher.launch(null)
                    },
                    onPickSafM3uPlaylist = {
                        safM3uPlaylistLauncher.launch(arrayOf("audio/x-mpegurl", "application/vnd.apple.mpegurl", "text/plain", "*/*"))
                    },
                    onPickOfflineModel = { safOfflineModelLauncher.launch(arrayOf("*/*")) },
                    onExportOfflineModel = { manifest ->
                        pendingExportModelManifest = manifest
                        modelFileExportLauncher.launch(manifest.fileName)
                    },
                )
            }

            val wiredDesktopShell: @Composable () -> Unit = {
                DesktopShellScreen(
                    state = state,
                    activeTier = activeTier,
                    onSelectTier = { tier -> viewModel.switchActiveTabTier(tier, lockManualChoice = true) },
                    onLaunchApp = viewModel::launchDesktopApp,
                    onSpawnTabInTier = { tier ->
                        viewModel.createTerminalTab(tier)
                        viewModel.navigateTo(DesktopRoute.TERMINAL)
                    },
                    onSelectTierMode = viewModel::setTierSelectionMode,
                    workspaceInitiallyExpanded = false,
                    onOpenAndroidTray = { viewModel.setAndroidTrayOpen(true) },
                    onCoinSound = viewModel::playCoinTapSound,
                    onOpenFloatingApp = viewModel::openDesktopAppAsFloating,
                    onRegenerateAppCoin = viewModel::regenerateAppCoinIcon,
                    onTogglePinApp = viewModel::toggleAppPinned,
                    onTrashApp = viewModel::trashOrUninstallApp,
                    onMoveApp = viewModel::moveDesktopApp,
                    onOpenFolder = viewModel::openFolder,
                    onCreateFolder = { title, tint, page -> viewModel.createFolder(title, tint, page) },
                    onRenameFolder = viewModel::renameFolder,
                    onCycleFolderTint = viewModel::recolorFolder,
                    onMoveFolderNextPage = viewModel::moveFolderToPage,
                    onRemoveFolder = viewModel::removeFolder,
                    onMoveAppToFolder = viewModel::moveAppToFolder,
                    onMergeAppsIntoFolder = viewModel::createFolderFromApps,
                    onSelectPage = viewModel::setDesktopPage,
                    onSearchQueryChange = viewModel::setDesktopSearchQuery,
                    onToggleEditMode = viewModel::toggleDesktopEditMode,
                    onOpenAppLibrary = { viewModel.setAppLibraryOpen(true) },
                    onUndo = viewModel::undoLastDesktopAction,
                    onDismissUndo = viewModel::dismissUndoBanner,
                    onResetLayout = viewModel::resetDesktopLayout,
                    onDismissGuide = viewModel::dismissDesktopGuide,
                    onToggleCleanDesktop = { viewModel.setCleanDesktopMode(!state.preferences.cleanDesktopMode) },
                    onToggleDockPin = viewModel::toggleAppDockPin,
                    onDoubleTapSound = viewModel::playDoubleTapFloatSound,
                    onDragDropSound = viewModel::playDragDropSound,
                    onDesktopRevealStarted = viewModel::playDesktopRevealSound,
                    onDesktopRevealCompleted = viewModel::markDesktopRevealCompleted,
                    onMotionBegin = viewModel::onMotionBegin,
                    onMotionComplete = viewModel::onMotionComplete,
                    onMotionCancel = viewModel::onMotionCancel,
                    onSoundOnboardingFull = { viewModel.completeSoundOnboarding(fullSound = true, quietMode = false, silentBoot = false) },
                    onSoundOnboardingQuiet = { viewModel.completeSoundOnboarding(fullSound = true, quietMode = true, silentBoot = false) },
                    onSoundOnboardingSilentBoot = { viewModel.completeSoundOnboarding(fullSound = true, quietMode = false, silentBoot = true) },
                    onDuplicateFolder = viewModel::duplicateFolderShortcutTile,
                    onNudgeGridItem = viewModel::updateDesktopItemGridPosition,
                    isMobileMode = !isLinuxDesktopMode,
                )
            }

            if (isLinuxDesktopMode) {
                LinuxDesktopModeLayout(
                    state = state,
                    activeTier = activeTier,
                    onNavigate = { route -> viewModel.navigateTo(route) },
                    onOpenFloatingWindow = { route, app -> viewModel.openFloatingWindow(route, app) },
                    onOpenLinuxApp = viewModel::openLinuxApp,
                    onLaunchDesktopApp = viewModel::launchDesktopApp,
                    onSelectTier = { tier -> viewModel.switchActiveTabTier(tier, lockManualChoice = true) },
                    onSelectTierMode = viewModel::setTierSelectionMode,
                    onSelectLayoutMode = viewModel::setUiLayoutMode,
                    onSetFreeformEnabled = viewModel::setFreeformModeEnabled,
                    onToggleAudio = { viewModel.setAudioEnabled(!state.preferences.audioEnabled) },
                    onFocusWindow = viewModel::focusFloatingWindow,
                    onMinimizeWindow = viewModel::minimizeFloatingWindow,
                    onToggleMaximizeWindow = viewModel::toggleMaximizeFloatingWindow,
                    onMoveWindow = viewModel::moveFloatingWindow,
                    onResizeWindow = viewModel::resizeFloatingWindow,
                    onSnapWindow = viewModel::snapFloatingWindow,
                    onCloseWindow = viewModel::closeFloatingWindow,
                    onSetWindowTierOverride = viewModel::setWindowTierOverride,
                    onCascadeWindows = viewModel::cascadeFloatingWindows,
                    onTileWindows = viewModel::tileFloatingWindows,
                    onMinimizeAllWindows = viewModel::minimizeAllFloatingWindows,
                    onSpawnTabInTier = { tier ->
                        viewModel.createTerminalTab(tier)
                        viewModel.navigateTo(DesktopRoute.TERMINAL)
                    },
                    onSelectFilesTier = viewModel::selectFilesTier,
                    onMediaPlayPause = viewModel.mediaEngine::togglePlayPause,
                    onMediaNext = viewModel.mediaEngine::nextTrack,
                    onPinAndroidTemplate = viewModel::pinAndroidTemplateToDesktop,
                    onAddCustomShortcut = viewModel::addCustomWebShortcut,
                    onRemoveShortcut = viewModel::removeShortcut,
                    onLaunchAndroidTarget = viewModel::launchAndroidTarget,
                    routeContent = routeRenderer,
                    onToggleHud = viewModel::toggleHudExpanded,
                    onOpenAndroidTray = { viewModel.setAndroidTrayOpen(true) },
                    onOpenCompanion = { viewModel.navigateTo(DesktopRoute.QAZ_COMPANION) },
                    onCoinSound = viewModel::playCoinTapSound,
                    onOpenFloatingApp = viewModel::openDesktopAppAsFloating,
                    onRegenerateAppCoin = viewModel::regenerateAppCoinIcon,
                    onTogglePinApp = viewModel::toggleAppPinned,
                    onTrashApp = viewModel::trashOrUninstallApp,
                    onMoveApp = viewModel::moveDesktopApp,
                    onOpenTrash = { viewModel.setTrashDialogOpen(true) },
                    onRunRescue = {
                        viewModel.sendTerminalCommand("qaz-rescue")
                        viewModel.navigateTo(DesktopRoute.TERMINAL)
                    },
                    onToggleCompanionBubbleLock = {
                        viewModel.setCompanionBubbleLocked(!state.preferences.companionBubbleLocked)
                    },
                    onSaveCompanionBubblePosition = viewModel::saveCompanionBubblePosition,
                    onBubbleBounceImpact = viewModel::playBounceImpactSound,
                    onSetWindowGroup = viewModel::setWindowGroup,
                    onMinimizeWindowGroup = viewModel::minimizeWindowGroup,
                    onRestoreWindowGroup = viewModel::restoreWindowGroup,
                    desktopShellContent = wiredDesktopShell,
                    onSelectDesktopLayoutPreset = viewModel::setDesktopLayoutPreset,
                    onSelectQazIconPack = viewModel::setQazIconPackId,
                    onUpdateDesktopRailConfig = viewModel::updateDesktopRailConfig,
                    onFourTapHiddenGems = viewModel::openHiddenGemsWorkspace,
                )
            } else {
                AndroidPortraitModeLayout(
                    state = state,
                    activeTier = activeTier,
                    onNavigate = { route -> viewModel.navigateTo(route) },
                    onOpenLinuxApp = viewModel::openLinuxApp,
                    onLaunchDesktopApp = viewModel::launchDesktopApp,
                    onSelectTier = { tier -> viewModel.switchActiveTabTier(tier, lockManualChoice = true) },
                    onSelectTierMode = viewModel::setTierSelectionMode,
                    onSelectLayoutMode = viewModel::setUiLayoutMode,
                    onSetFreeformEnabled = viewModel::setFreeformModeEnabled,
                    onToggleAudio = { viewModel.setAudioEnabled(!state.preferences.audioEnabled) },
                    onFocusWindow = viewModel::focusFloatingWindow,
                    onMinimizeWindow = viewModel::minimizeFloatingWindow,
                    onToggleMaximizeWindow = viewModel::toggleMaximizeFloatingWindow,
                    onMoveWindow = viewModel::moveFloatingWindow,
                    onResizeWindow = viewModel::resizeFloatingWindow,
                    onSnapWindow = viewModel::snapFloatingWindow,
                    onCloseWindow = viewModel::closeFloatingWindow,
                    onSetWindowTierOverride = viewModel::setWindowTierOverride,
                    onCascadeWindows = viewModel::cascadeFloatingWindows,
                    onTileWindows = viewModel::tileFloatingWindows,
                    onMinimizeAllWindows = viewModel::minimizeAllFloatingWindows,
                    onSpawnTabInTier = { tier ->
                        viewModel.createTerminalTab(tier)
                        viewModel.navigateTo(DesktopRoute.TERMINAL)
                    },
                    onPinAndroidTemplate = viewModel::pinAndroidTemplateToDesktop,
                    onAddCustomShortcut = viewModel::addCustomWebShortcut,
                    onRemoveShortcut = viewModel::removeShortcut,
                    onLaunchAndroidTarget = viewModel::launchAndroidTarget,
                    routeContent = routeRenderer,
                    onToggleHud = viewModel::toggleHudExpanded,
                    onOpenAndroidTray = { viewModel.setAndroidTrayOpen(true) },
                    onOpenCompanion = { viewModel.navigateTo(DesktopRoute.QAZ_COMPANION) },
                    onCoinSound = viewModel::playCoinTapSound,
                    onSelectOperatorProfile = viewModel::setOperatorProfile,
                    onLaunchQuickTile = viewModel::launchQuickTileSetting,
                    onSelectPowerProfile = viewModel::setPowerProfile,
                    onSetAudioVolume = viewModel::setAudioVolume,
                    onOpenFloatingApp = viewModel::openDesktopAppAsFloating,
                    onRegenerateAppCoin = viewModel::regenerateAppCoinIcon,
                    onTogglePinApp = viewModel::toggleAppPinned,
                    onTrashApp = viewModel::trashOrUninstallApp,
                    onMoveApp = viewModel::moveDesktopApp,
                    onOpenTrash = { viewModel.setTrashDialogOpen(true) },
                    onOpenTerminal = { viewModel.navigateTo(DesktopRoute.TERMINAL) },
                    onMediaPlayPause = viewModel.mediaEngine::togglePlayPause,
                    onMediaNext = viewModel.mediaEngine::nextTrack,
                    onToggleCompanionBubbleLock = {
                        viewModel.setCompanionBubbleLocked(!state.preferences.companionBubbleLocked)
                    },
                    onSaveCompanionBubblePosition = viewModel::saveCompanionBubblePosition,
                    onBubbleBounceImpact = viewModel::playBounceImpactSound,
                    onSetWindowGroup = viewModel::setWindowGroup,
                    onMinimizeWindowGroup = viewModel::minimizeWindowGroup,
                    onRestoreWindowGroup = viewModel::restoreWindowGroup,
                    desktopShellContent = wiredDesktopShell,
                    onFourTapHiddenGems = viewModel::openHiddenGemsWorkspace,
                )
            }

            if (state.hudExpanded) {
                var hudExportStatus by remember { mutableStateOf<String?>(null) }
                DeviceHudExpandedPanel(
                    snapshot = state.deviceSnapshot,
                    powerPolicy = state.powerPolicy,
                    onRefresh = viewModel::refreshTelemetryNow,
                    onOpenPowerManager = {
                        viewModel.setHudExpanded(false)
                        viewModel.navigateTo(DesktopRoute.POWER_MANAGER)
                    },
                    onDismiss = { viewModel.setHudExpanded(false) },
                    capability = state.deviceCapability,
                    frameTelemetry = state.frameTelemetry,
                    reduceTransparency = state.preferences.reduceTransparency,
                    onExportReport = {
                        viewModel.exportPrivacySafeDiagnosticsBundle { relPath ->
                            hudExportStatus = "Saved report to Tier 3/$relPath"
                        }
                    },
                    exportStatusMessage = hudExportStatus,
                )
            }

            if (state.androidTrayOpen) {
                AndroidAppCoinTrayOverlay(
                    allApps = state.allApps,
                    onLaunchTarget = { target, label ->
                        viewModel.setAndroidTrayOpen(false)
                        viewModel.launchAndroidTarget(target, label)
                    },
                    onOpenShortcutManager = {
                        viewModel.setAndroidTrayOpen(false)
                        viewModel.navigateTo(DesktopRoute.ANDROID_SHORTCUTS)
                    },
                    onDismiss = { viewModel.setAndroidTrayOpen(false) },
                    onCoinSound = viewModel::playCoinTapSound,
                )
            }

            val openFolder = state.openFolderId?.let { id -> state.desktopFolders.firstOrNull { it.folderId == id } }
            if (openFolder != null) {
                val childApps = state.allApps
                    .filter { it.isInstalled && it.folderId == openFolder.folderId }
                    .sortedWith(compareBy({ it.sortOrder }, { it.name }))
                val candidateApps = state.allApps
                    .filter { it.isInstalled && it.folderId != openFolder.folderId }
                    .sortedWith(compareBy({ it.sortOrder }, { it.name }))
                val folderCustom = com.example.qaz.model.QazFolderThemeRegistry.forFolder(
                    state.preferences.folderThemesJson,
                    openFolder.folderId,
                )
                QazFolderExpandedOverlay(
                    folder = openFolder,
                    childApps = childApps,
                    candidateAppsToAdd = candidateApps,
                    useVitaCoins = state.preferences.iconPackStyle != IconPackStyle.CLASSIC.name,
                    showSubtitles = !state.preferences.hideDesktopSubtitles && !state.preferences.cleanDesktopMode,
                    onDismiss = viewModel::closeFolder,
                    onLaunchApp = viewModel::launchDesktopApp,
                    onOpenFloatingApp = viewModel::openDesktopAppAsFloating,
                    onRegenerateAppCoin = viewModel::regenerateAppCoinIcon,
                    onRemoveAppFromFolder = { app -> viewModel.moveAppToFolder(app.appId, null) },
                    onAddAppToFolder = { app -> viewModel.moveAppToFolder(app.appId, openFolder.folderId) },
                    onRenameFolder = { newName -> viewModel.renameFolder(openFolder.folderId, newName) },
                    onSelectTint = { tint -> viewModel.recolorFolder(openFolder.folderId, tint) },
                    onMoveToPage = { pageIdx -> viewModel.moveFolderToPage(openFolder.folderId, pageIdx) },
                    onRemoveFolder = { viewModel.removeFolder(openFolder.folderId) },
                    onCoinSound = viewModel::playCoinTapSound,
                    materialPreset = glassMaterialPreset,
                    contrastMode = glassContrastMode,
                    themeId = state.preferences.activeThemePackId,
                    motionPolicy = state.motionPolicy,
                    onMotionBegin = viewModel::onMotionBegin,
                    onMotionComplete = viewModel::onMotionComplete,
                    folderIconStyleOverride = folderCustom.iconStyleOverride,
                    ambientTintEnabled = folderCustom.ambientWallpaperTint,
                    onSelectIconStyleOverride = { style -> viewModel.setFolderIconStyleOverride(openFolder.folderId, style) },
                    onToggleAmbientTint = { enabled -> viewModel.setFolderAmbientTint(openFolder.folderId, enabled) },
                )
            }

            if (state.appLibraryOpen) {
                val hiddenSet = remember(state.preferences.hiddenAppIdsCsv) {
                    state.preferences.hiddenAppIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                }
                QazAppLibraryOverlay(
                    allApps = state.allApps,
                    folders = state.desktopFolders,
                    onDismiss = { viewModel.setAppLibraryOpen(false) },
                    onLaunchApp = viewModel::launchDesktopApp,
                    onToggleFavorite = viewModel::toggleAppFavorite,
                    onToggleDockPin = viewModel::toggleAppDockPin,
                    onToggleDesktopPin = viewModel::toggleAppPinned,
                    onAssignFolder = { app, targetFolderId -> viewModel.moveAppToFolder(app.appId, targetFolderId) },
                    hiddenAppIds = hiddenSet,
                    onToggleHidden = { app -> viewModel.toggleAppHidden(app.appId) },
                )
            }

            state.lastAppLaunchError?.let { launchErr ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = viewModel::dismissAppLaunchError,
                    modifier = Modifier.testTag("app_launch_error_dialog"),
                    title = { androidx.compose.material3.Text("App Launch Recovery") },
                    text = { androidx.compose.material3.Text(launchErr) },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = viewModel::returnToDesktopFromLaunchError,
                            modifier = Modifier.testTag("app_launch_return_desktop_btn"),
                        ) {
                            androidx.compose.material3.Text("Return to Desktop")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = viewModel::dismissAppLaunchError) {
                            androidx.compose.material3.Text("Dismiss")
                        }
                    },
                )
            }

            if (state.themeStudioOpen) {
                QazThemeStudioOverlay(
                    availableThemes = state.availableThemes,
                    activeThemeId = state.preferences.activeThemePackId,
                    activePreset = glassMaterialPreset,
                    activeContrastMode = glassContrastMode,
                    activeWallpaperFamily = state.preferences.wallpaperFamily,
                    onApplySelection = viewModel::applyThemeStudioSelection,
                    onPickCustomIconSaf = { semanticKey ->
                        pendingCustomIconKey = semanticKey
                        customIconPhotoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onPickThemeArchiveSaf = {
                        themeArchiveImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    },
                    onExportThemeSaf = { themeId ->
                        pendingExportThemeId = themeId
                        themeArchiveExportLauncher.launch("${themeId}_qaz_theme.zip")
                    },
                    onDismiss = { viewModel.setThemeStudioOpen(false) },
                )
            }

            if (state.trashDialogOpen) {
                QazTrashManagerDialog(
                    allApps = state.allApps,
                    onRestoreApp = viewModel::restoreAppFromTrash,
                    onPurgeApp = viewModel::purgeTrashedApp,
                    onDismiss = { viewModel.setTrashDialogOpen(false) },
                )
            }

            if (state.preferences.motionInspectorEnabled && !state.bootOverlayVisible) {
                QazMotionInspectorOverlay(
                    diagnostics = state.motionDiagnostics,
                    policy = state.motionPolicy,
                    onToggleRecordDroppedFrames = viewModel::setRecordDroppedFrames,
                    onResetDroppedFrames = viewModel::resetDroppedFrames,
                    onRecordFrameDelta = viewModel::recordMotionFrameDelta,
                    onDismiss = { viewModel.setMotionInspectorEnabled(false) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp, start = 12.dp, end = 12.dp),
                )
            }

            if (state.screensaverActive && !state.bootOverlayVisible) {
                QazScreensaverOverlay(
                    onExit = viewModel::closeScreensaverMode,
                    onBounceImpact = viewModel::playBounceImpactSound,
                )
            }

            if (state.hiddenGemsWorkspaceOpen && !state.bootOverlayVisible) {
                QazHiddenGemsLiveOverlay(
                    decorativeShortcutLabels = state.allApps.filter { it.isInstalled }.map { it.name },
                    reducedMotion = state.motionPolicy.isReducedMotion,
                    audioEnabled = state.preferences.audioEnabled,
                    onExitToDesktop = viewModel::closeHiddenGemsWorkspace,
                    onPlayOcarinaTone = { freq, breath -> viewModel.playOcarinaNote(freq, breath) },
                    onMoodChanged = viewModel::selectCompanionMoodOverride,
                    onRescuedCountChanged = viewModel::syncHiddenGemsStats,
                    activeIconPack = com.example.qaz.model.QazIconPackId.fromIdOrDefault(state.preferences.qazIconPackId),
                    onOpenOcarinaStudio = viewModel::openBubbleOcarinaStudio,
                )
            }

            if (state.bubbleOcarinaOpen && !state.bootOverlayVisible) {
                QazBubbleOcarinaOverlay(
                    reducedMotion = state.motionPolicy.isReducedMotion,
                    audioEnabled = state.preferences.audioEnabled,
                    activeIconPack = com.example.qaz.model.QazIconPackId.fromIdOrDefault(state.preferences.qazIconPackId),
                    onPlayOcarinaTone = { freq, breath, timbre, durationMs, vibrato ->
                        viewModel.playOcarinaNote(freq, breath, timbre, durationMs, vibrato)
                    },
                    onClose = viewModel::closeBubbleOcarinaStudio,
                )
            }

            if (!state.bootOverlayVisible &&
                !state.loginScreenVisible &&
                !state.screensaverActive &&
                !globalCommandPaletteOpen
            ) {
                QazCyberdeckQuickLaunchPill(
                    onOpenPalette = { globalCommandPaletteOpen = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 78.dp),
                )
            }

            if (globalCommandPaletteOpen && !state.bootOverlayVisible) {
                QazGlobalCommandPaletteOverlay(
                    currentRoute = state.currentRoute,
                    adaptivePlan = adaptivePlan,
                    onNavigateRoute = { route ->
                        globalCommandPaletteOpen = false
                        viewModel.navigateTo(route, openAsFreeform = false)
                    },
                    onDismiss = { globalCommandPaletteOpen = false },
                )
            }

            if (state.loginScreenVisible && !state.bootOverlayVisible) {
                QazLoginScreen(
                    initialOperatorName = state.preferences.operatorProfile.lowercase().ifBlank { "operator" },
                    initialLayoutMode = UiLayoutMode.entries.firstOrNull { it.name == state.preferences.uiLayoutMode }
                        ?: UiLayoutMode.AUTO,
                    initialTier = activeTier,
                    onUnlockSession = viewModel::unlockLoginSession,
                    onReplayBoot = viewModel::replayBootOverlay,
                    onCoinSound = viewModel::playCoinTapSound,
                )
            }

            if (state.bootOverlayVisible) {
                StitchReaperBootOverlay(
                    onDismissBoot = viewModel::dismissBootOverlay,
                    motionPolicy = state.motionPolicy,
                    pendingCrashReport = state.pendingBootCrash,
                    onBootTerminal = viewModel::bootIntoRecoveryTerminal,
                    onClearPendingCrash = viewModel::clearPendingBootCrash,
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp),
            )
        }
    }
}

@Composable
fun QazAppRouteContent(
    route: DesktopRoute,
    linuxApp: LinuxAppKind?,
    state: QazDesktopUiState,
    activeTier: IsolationTier,
    isLinuxDesktopMode: Boolean,
    viewModel: QazDesktopViewModel,
    onPickSafFolder: (IsolationTier) -> Unit,
    onPickSafAudio: () -> Unit,
    onPickSafAudioMulti: () -> Unit = {},
    onPickSafAudioFolder: () -> Unit = {},
    onPickSafM3uPlaylist: () -> Unit = {},
    onPickOfflineModel: () -> Unit = {},
    onExportOfflineModel: (com.example.qaz.companion.OfflineLlmManifest) -> Unit = {},
) {
    val activeTab = state.terminalTabs.firstOrNull { it.sessionId == state.activeTabId }
        ?: state.terminalTabs.firstOrNull()
    val vimSyntaxEnabled = state.plugins.firstOrNull { it.pluginId == "plg_vim_syntax" }?.enabled ?: true
    val installedPkgCount = state.allApps.count { it.category != AppCategory.SYSTEM.name && it.isInstalled }

    when (route) {
        DesktopRoute.DESKTOP -> QazDesktopRouteBranch(state, activeTier, isLinuxDesktopMode, viewModel)
        DesktopRoute.TERMINAL -> QazTerminalRouteBranch(state, activeTier, viewModel)
        DesktopRoute.VIM_EDITOR -> QazVimRouteBranch(state, vimSyntaxEnabled, viewModel)
        DesktopRoute.FILES -> QazFilesRouteBranch(state, viewModel, onPickSafFolder)
        DesktopRoute.X11_DISPLAY -> X11DisplayScreen(
            x11State = state.x11State,
            ptyCount = state.terminalTabs.size,
            mountCount = state.volumeMounts.size,
            onToggleServer = viewModel::toggleX11Server,
            onLaunchWindow = viewModel::launchX11Window,
            onFocusWindow = viewModel::focusX11Window,
            onCloseWindow = viewModel::closeX11Window,
            onSpawnWindow = viewModel::spawnX11Window,
            onFocusWindowById = viewModel::focusX11WindowById,
            onMoveWindow = viewModel::moveX11Window,
            onResizeWindow = viewModel::resizeX11Window,
            onToggleMinimizeWindow = viewModel::toggleMinimizeX11Window,
            onToggleMaximizeWindow = viewModel::toggleMaximizeX11Window,
            onToggleShadeWindow = viewModel::toggleShadeX11Window,
            onCloseWindowById = viewModel::closeX11WindowById,
            onSwitchWorkspace = viewModel::switchX11Workspace,
            onTileWindows = viewModel::tileX11Windows,
            onCascadeWindows = viewModel::cascadeX11Windows,
            onSetFloatLayout = viewModel::setX11FloatLayout,
            onSnapWindow = viewModel::snapX11Window,
        )
        DesktopRoute.PACKAGE_MANAGER -> PackageManagerScreen(
            allApps = state.allApps,
            onSetPackageInstalled = viewModel::setPackageInstalled,
            onTogglePinned = viewModel::toggleAppPinned,
            onLaunchApp = viewModel::launchDesktopApp,
            folders = state.desktopFolders,
            onAssignToFolder = { app, targetFolderId -> viewModel.moveAppToFolder(app.appId, targetFolderId) },
            onUpgradePackage = viewModel::upgradePackage,
            onUpgradeAllPackages = viewModel::upgradeAllPackages,
            onCheckUpdates = viewModel::checkPackageUpdatesNow,
            lastUpdateCheckMs = state.lastPackageUpdateCheckMs,
            rollbackSnapshot = state.packageRollbackSnapshot,
            onRollbackPackage = viewModel::rollbackPackageTransaction,
        )
        DesktopRoute.PLUGIN_MANAGER -> PluginManagerScreen(
            plugins = state.plugins,
            onTogglePlugin = viewModel::togglePlugin,
            pluginEvents = state.pluginEvents,
            hasRollback = state.hasPluginRollback,
            onResetDefaults = viewModel::resetPluginsToDefaults,
            onRollbackPlugins = viewModel::rollbackPluginChanges,
            onClearEventLog = viewModel::clearPluginEventLog,
            onExecutePlugin = { pluginId -> viewModel.executeGemstonePlugin(pluginId) },
            lastExecutionResult = state.lastPluginExecutionResult,
            onLoadPluginByClassName = viewModel::loadRuntimePluginByClassName,
        )
        DesktopRoute.PYTHON_CONTAINER -> PythonContainerScreen(
            pythonState = state.pythonState,
            onLoadScript = viewModel::loadPythonScript,
            onUpdateSource = viewModel::updatePythonSource,
            onRunScript = viewModel::runPythonEditorScript,
            onCreateScript = viewModel::createNewPythonScript,
            onClearStdout = viewModel::clearPythonStdout,
            onToggleVolumes = viewModel::togglePythonVolumesPanel,
            onInspectVolume = viewModel::inspectPythonVolumeFile,
            onUpdateReplInput = viewModel::updatePythonReplInput,
            onRunRepl = { viewModel.runPythonReplSnippet() },
            onCancelScript = viewModel::cancelPythonScript,
            onExportScript = viewModel::exportPythonScript,
            onSetReplMode = viewModel::setPythonReplMode,
            onLoadScriptIntoRepl = viewModel::loadCurrentScriptIntoRepl,
            onResetRepl = viewModel::resetPythonRepl,
            onClearReplEntries = viewModel::clearPythonReplEntries,
            onToggleReplMultiLine = viewModel::togglePythonReplMultiLine,
            onNavigateReplHistory = viewModel::navigatePythonReplHistory,
        )
        DesktopRoute.SYSTEM_VOLUMES -> SystemVolumesScreen(
            activeTier = activeTier,
            engineLabel = activeTab?.engineLabel ?: "QAZ Rootless SH Bridge",
            volumeMounts = state.volumeMounts,
            bridgeStatus = state.bridgeStatus,
            onSelectTier = { tier -> viewModel.switchActiveTabTier(tier, lockManualChoice = true) },
        )
        DesktopRoute.ANDROID_SHORTCUTS -> AndroidShortcutsScreen(
            allApps = state.allApps,
            onPinTemplate = viewModel::pinAndroidTemplateToDesktop,
            onAddCustomShortcut = viewModel::addCustomWebShortcut,
            onRemoveShortcut = viewModel::removeShortcut,
            onLaunchTarget = viewModel::launchAndroidTarget,
        )
        DesktopRoute.SETTINGS -> QazSettingsRouteBranch(state, viewModel, onPickSafFolder)
        DesktopRoute.MEDIA_PLAYER -> QazMediaRouteBranch(
            state = state,
            viewModel = viewModel,
            onPickSafAudio = onPickSafAudio,
            onPickSafAudioMulti = onPickSafAudioMulti,
            onPickSafAudioFolder = onPickSafAudioFolder,
            onPickSafM3uPlaylist = onPickSafM3uPlaylist,
        )
        DesktopRoute.LINUX_SUITE -> LinuxAppsSuiteScreen(
            activeLinuxApp = linuxApp ?: state.activeLinuxApp,
            activeTier = activeTier,
            ptyCount = state.terminalTabs.size,
            openWindowCount = state.floatingWindows.size.coerceAtLeast(state.openWindows.size),
            isMediaPlaying = state.mediaState.isPlaying,
            installedPkgCount = installedPkgCount,
            isLinuxDesktopMode = isLinuxDesktopMode,
            onSelectLinuxApp = viewModel::openLinuxApp,
            onOpenInVim = { tier, rel ->
                viewModel.openInVim(tier, rel)
                viewModel.navigateTo(DesktopRoute.VIM_EDITOR)
            },
            onRunInTerminal = { command ->
                viewModel.sendTerminalCommand(command)
                viewModel.navigateTo(DesktopRoute.TERMINAL)
            },
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
        )
        DesktopRoute.POWER_MANAGER -> QazPowerRouteBranch(state, viewModel)
        DesktopRoute.MESSENGER -> QazMessengerRouteBranch(state, viewModel)
        DesktopRoute.QAZ_COMPANION -> QazCompanionRouteBranch(
            state = state,
            activeTier = activeTier,
            viewModel = viewModel,
            onPickOfflineModel = onPickOfflineModel,
            onExportOfflineModel = onExportOfflineModel,
        )
        DesktopRoute.QAZ_ACADEMY -> QazAcademyAppScreen(
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
            onOpenMathEngine = { viewModel.navigateTo(DesktopRoute.QAZ_MATH_ENGINE) },
        )
        DesktopRoute.QAZ_MATH_ENGINE -> QazMathEngineAppScreen(
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
        )
        DesktopRoute.QAZ_PERSONA_STUDIO -> QazPersonaStudioAppScreen(
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
            onApplyAiLlmScript = { title, script ->
                viewModel.applyCompanionSystemPromptScript(title, script)
                viewModel.navigateTo(DesktopRoute.QAZ_COMPANION)
            },
        )
        DesktopRoute.VERA_BISHOP_CORE -> VeraBishopCoreAppScreen(
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
            onApplyVeraLlmScript = { title, script ->
                viewModel.applyCompanionSystemPromptScript(title, script)
                viewModel.navigateTo(DesktopRoute.QAZ_COMPANION)
            },
        )
        DesktopRoute.QAZ_ROOTLESS_SWORD -> QazRootlessSwordAppScreen(
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
        )
        DesktopRoute.QAZ_STORE -> QazStoreAppScreen(
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
            onLaunchRoute = { route -> viewModel.navigateTo(route) },
        )
        DesktopRoute.QAZ_PRO_KEYBOARD -> QazProKeyboardStudioScreen(
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
        )
        DesktopRoute.QAZ_LINK_HUB -> QazLinkHubScreen(
            onBackToDesktop = { viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false) },
        )
    }
}

@Composable
private fun QazDesktopRouteBranch(
    state: QazDesktopUiState,
    activeTier: IsolationTier,
    isLinuxDesktopMode: Boolean,
    viewModel: QazDesktopViewModel,
) {
    DesktopShellScreen(
        state = state,
        activeTier = activeTier,
        onSelectTier = { tier -> viewModel.switchActiveTabTier(tier, lockManualChoice = true) },
        onLaunchApp = viewModel::launchDesktopApp,
        onSpawnTabInTier = { tier ->
            viewModel.createTerminalTab(tier)
            viewModel.navigateTo(DesktopRoute.TERMINAL)
        },
        onSelectTierMode = viewModel::setTierSelectionMode,
        onOpenAndroidTray = { viewModel.setAndroidTrayOpen(true) },
        onCoinSound = viewModel::playCoinTapSound,
        onOpenFloatingApp = viewModel::openDesktopAppAsFloating,
        onRegenerateAppCoin = viewModel::regenerateAppCoinIcon,
        onTogglePinApp = viewModel::toggleAppPinned,
        onTrashApp = viewModel::trashOrUninstallApp,
        onMoveApp = viewModel::moveDesktopApp,
        onOpenFolder = viewModel::openFolder,
        onCreateFolder = { title, tint, page -> viewModel.createFolder(title, tint, page) },
        onRenameFolder = viewModel::renameFolder,
        onCycleFolderTint = viewModel::recolorFolder,
        onMoveFolderNextPage = viewModel::moveFolderToPage,
        onRemoveFolder = viewModel::removeFolder,
        onMoveAppToFolder = viewModel::moveAppToFolder,
        onMergeAppsIntoFolder = viewModel::createFolderFromApps,
        onSelectPage = viewModel::setDesktopPage,
        onSearchQueryChange = viewModel::setDesktopSearchQuery,
        onToggleEditMode = viewModel::toggleDesktopEditMode,
        onOpenAppLibrary = { viewModel.setAppLibraryOpen(true) },
        onUndo = viewModel::undoLastDesktopAction,
        onDismissUndo = viewModel::dismissUndoBanner,
        onResetLayout = viewModel::resetDesktopLayout,
        onDismissGuide = viewModel::dismissDesktopGuide,
        onToggleCleanDesktop = { viewModel.setCleanDesktopMode(!state.preferences.cleanDesktopMode) },
        onToggleDockPin = viewModel::toggleAppDockPin,
        onDoubleTapSound = viewModel::playDoubleTapFloatSound,
        onDragDropSound = viewModel::playDragDropSound,
        onDesktopRevealStarted = viewModel::playDesktopRevealSound,
        onDesktopRevealCompleted = viewModel::markDesktopRevealCompleted,
        onMotionBegin = viewModel::onMotionBegin,
        onMotionComplete = viewModel::onMotionComplete,
        onMotionCancel = viewModel::onMotionCancel,
        onSoundOnboardingFull = { viewModel.completeSoundOnboarding(fullSound = true, quietMode = false, silentBoot = false) },
        onSoundOnboardingQuiet = { viewModel.completeSoundOnboarding(fullSound = true, quietMode = true, silentBoot = false) },
        onSoundOnboardingSilentBoot = { viewModel.completeSoundOnboarding(fullSound = true, quietMode = false, silentBoot = true) },
        onDuplicateFolder = viewModel::duplicateFolderShortcutTile,
        onNudgeGridItem = viewModel::updateDesktopItemGridPosition,
        isMobileMode = !isLinuxDesktopMode,
    )
}

@Composable
private fun QazTerminalRouteBranch(
    state: QazDesktopUiState,
    activeTier: IsolationTier,
    viewModel: QazDesktopViewModel,
) {
    TerminalWorkspaceScreen(
        tabs = state.terminalTabs,
        activeTabId = state.activeTabId,
        fontSizeSp = state.preferences.terminalFontSizeSp,
        onCreateTab = { viewModel.createTerminalTab(activeTier) },
        onSelectTab = viewModel::selectTerminalTab,
        onCloseTab = viewModel::closeTerminalTab,
        onRestartTab = viewModel::restartTerminalTab,
        onSwitchTier = { tier -> viewModel.switchActiveTabTier(tier, lockManualChoice = true) },
        onSendCommand = viewModel::sendTerminalCommand,
        onSendControl = viewModel::sendControlSignal,
        onSendTabKey = viewModel::sendTabKey,
        onCreateTabInTier = viewModel::createTerminalTab,
        workspacePersistedAtMs = state.workspacePersistedAtMs,
        workspaceRestored = state.workspaceRestored,
        compactKeyboard = state.preferences.terminalCompactKeyboard,
        onToggleCompactKeyboard = viewModel::toggleTerminalCompactKeyboard,
        onExportTranscript = viewModel::exportActiveTerminalTranscript,
        colorTheme = TerminalColorTheme.fromNameOrDefault(state.preferences.terminalColorTheme),
        onSelectColorTheme = viewModel::setTerminalColorTheme,
        onAdjustFontSize = viewModel::adjustTerminalFontSize,
        onRenameTab = viewModel::renameTerminalTab,
        splitLayout = TerminalSplitLayout.fromNameOrDefault(state.preferences.terminalSplitLayout),
        onSelectSplitLayout = viewModel::setTerminalSplitLayout,
        cursorStyle = TerminalCursorStyle.fromNameOrDefault(state.preferences.terminalCursorStyle),
        onCycleCursorStyle = viewModel::cycleTerminalCursorStyle,
        lineNumbersEnabled = state.preferences.terminalLineNumbers,
        onToggleLineNumbers = viewModel::toggleTerminalLineNumbers,
        broadcastMode = state.terminalBroadcastMode,
        onToggleBroadcastMode = viewModel::toggleTerminalBroadcastMode,
        onSpawnProfileTab = viewModel::createTerminalTabForProfile,
        onAddBookmark = viewModel::bookmarkTerminalLine,
        closedTabsCount = state.closedTerminalTabs.size,
        onRestoreClosedTab = viewModel::restoreLastClosedTerminalTab,
        scrollbackCapLines = state.terminalMaxScrollbackLines,
        onSetScrollbackCap = viewModel::setTerminalScrollbackCap,
        customProgrammerKeysCsv = state.customProgrammerKeysCsv,
        onSaveCustomProgrammerKeysCsv = viewModel::setCustomProgrammerKeysCsv,
        bridgeStatus = state.bridgeStatus,
        x11Running = state.x11State.serverRunning,
        allApps = state.allApps,
        onRunTaskPreset = viewModel::runWorkbenchTaskPreset,
        onExportTranscriptBody = { id, body -> viewModel.exportActiveTerminalTranscript(id, body) },
        onNotifyMessage = viewModel::showInfoNotice,
        lineSpacingExtraSp = state.preferences.terminalLineSpacingExtraSp,
        highContrastMode = state.preferences.terminalHighContrast,
        oneHandedMode = state.preferences.oneHandedMode,
        themeMode = com.example.qaz.model.TerminalThemeMode.fromNameOrDefault(state.preferences.terminalThemeMode),
        onSelectThemeMode = viewModel::setTerminalThemeMode,
        fontFamily = com.example.qaz.model.TerminalFontFamily.fromNameOrDefault(state.preferences.terminalFontFamily),
        onSelectFontFamily = viewModel::setTerminalFontFamily,
        sessionLoggingEnabled = state.preferences.terminalSessionLogging,
        onSetSessionLoggingEnabled = viewModel::setTerminalSessionLogging,
        onExportSessionLog = { tabId -> viewModel.exportTerminalSessionLog(tabId) },
        onClearSessionLog = { tabId -> viewModel.clearTerminalSessionLog(tabId) },
    )
}

@Composable
private fun QazVimRouteBranch(
    state: QazDesktopUiState,
    vimSyntaxEnabled: Boolean,
    viewModel: QazDesktopViewModel,
) {
    VimEditorScreen(
        vimState = state.vimState,
        syntaxHighlightEnabled = vimSyntaxEnabled,
        onUpdateText = viewModel::updateVimBufferText,
        onTransform = viewModel::transformVimState,
        onExecuteCommand = viewModel::executeVimCommand,
        openBuffers = state.vimOpenBuffers,
        activeBufferIndex = state.vimActiveBufferIndex,
        recoveredBannerPath = state.vimRecoveredBannerPath,
        workspaceFiles = state.vimWorkspaceFiles,
        onSwitchBuffer = viewModel::switchVimBuffer,
        onCloseBuffer = viewModel::closeVimBuffer,
        onOpenWorkspaceFile = viewModel::openInVim,
        onRestoreRecovery = viewModel::restoreVimRecovery,
        onDismissRecovery = viewModel::dismissVimRecovery,
        workspaceRoot = viewModel.activeWorkspaceRootForTier(state.vimState.tier),
    )
}

@Composable
private fun QazFilesRouteBranch(
    state: QazDesktopUiState,
    viewModel: QazDesktopViewModel,
    onPickSafFolder: (IsolationTier) -> Unit,
) {
    DualFilesScreen(
        filesState = state.filesState,
        volumeMounts = state.volumeMounts,
        onSelectTier = viewModel::selectFilesTier,
        onOpenContainerDir = viewModel::openContainerDirectory,
        onNavigateUp = viewModel::navigateContainerUp,
        onRefreshContainer = viewModel::refreshContainerDirectory,
        onCreateContainerItem = viewModel::createContainerItem,
        onDeleteContainerItem = viewModel::deleteContainerItem,
        onInspectContainerFile = viewModel::inspectContainerFile,
        onDismissPreview = viewModel::dismissFilePreview,
        onOpenInVim = { tier, rel ->
            viewModel.openInVim(tier, rel)
            viewModel.navigateTo(DesktopRoute.VIM_EDITOR)
        },
        onRunPythonInTerminal = { _, rel ->
            viewModel.sendTerminalCommand("python $rel")
            viewModel.navigateTo(DesktopRoute.TERMINAL)
        },
        onPickSafFolder = onPickSafFolder,
        onSelectMount = viewModel::selectSafMount,
        onRefreshSaf = viewModel::refreshSafDirectory,
        onCreateSafItem = viewModel::createSafItem,
        onDeleteSafItem = viewModel::deleteSafItem,
        onOpenSafInVim = viewModel::openSafFileInVim,
        onImportSafToTier4 = viewModel::importSafFileToTier4,
        onUnmountVolume = viewModel::unmountVolume,
        onNavigateSafDir = viewModel::navigateSafDirectory,
        onNavigateSafUp = viewModel::navigateSafUp,
        onRenameSafItem = viewModel::renameSafItem,
        onExportContainerToSaf = viewModel::exportContainerFileToSaf,
        onRegrantSafFolder = { onPickSafFolder(state.filesState.activeTier) },
        onDuplicateContainerFile = viewModel::duplicateContainerFile,
        onLoadOfflineModel = viewModel::loadModelFromDualFiles,
        onToggleShowHidden = viewModel::toggleShowHiddenFiles,
        onSetFileTypeFilter = viewModel::setFileTypeFilter,
        onSetConflictPolicy = viewModel::setFileConflictPolicy,
        onToggleSelectFile = viewModel::toggleFileSelection,
        onClearSelection = viewModel::clearFileSelection,
        onBatchCopyToTier = { tier -> viewModel.batchCopyOrMoveSelected(tier, move = false) },
        onBatchMoveToTier = { tier -> viewModel.batchCopyOrMoveSelected(tier, move = true) },
        onBatchTrashSelected = viewModel::batchTrashSelected,
        onBatchRenameSelected = viewModel::batchRenameSelected,
        onUndoBatch = viewModel::undoLastBatchFileOperation,
        onCreateArchiveFromSelected = viewModel::createArchiveFromSelected,
        onExtractArchive = viewModel::extractContainerArchive,
        onInspectHex = { entry -> viewModel.inspectContainerFile(entry, preferHex = true) },
        onInspectLogTail = { entry -> viewModel.inspectContainerFile(entry, preferLogTail = true) },
        onInspectChecksum = viewModel::inspectFileChecksum,
        onCancelTransfer = viewModel::cancelTransferTask,
        onRetryTransfer = viewModel::retryTransferTask,
        onAddBookmark = viewModel::addCurrentLocationBookmark,
        onOpenBookmark = viewModel::openBookmark,
        onRemoveBookmark = viewModel::removeBookmark,
        onRestoreTrash = viewModel::restoreTrashItem,
        onEmptyTrash = viewModel::emptyFileTrash,
        onClearHistory = viewModel::clearFileOperationHistory,
        onOpenTerminalHere = viewModel::openTerminalAtCurrentFilesDirectory,
        onCalculateFolderSize = viewModel::calculateCurrentFolderSize,
        onCreateSnapshot = viewModel::createWorkspaceSnapshotBackup,
        onPreviewSnapshot = viewModel::previewWorkspaceSnapshot,
        onDismissSnapshotPreview = viewModel::dismissSnapshotPreview,
        onApplySnapshotRestore = viewModel::applyWorkspaceSnapshotRestore,
    )
}

@Composable
private fun QazSettingsRouteBranch(
    state: QazDesktopUiState,
    viewModel: QazDesktopViewModel,
    onPickSafFolder: (IsolationTier) -> Unit,
) {
    SettingsScreen(
        preferences = state.preferences,
        bridgeStatus = state.bridgeStatus,
        onSelectWallpaper = viewModel::setWallpaper,
        onSetAudioEnabled = viewModel::setAudioEnabled,
        onSetAudioVolume = viewModel::setAudioVolume,
        onSetFontSize = viewModel::setTerminalFontSize,
        onSetManagedBridge = viewModel::setManagedBridgeEnabled,
        onSetUiLayoutMode = viewModel::setUiLayoutMode,
        onSetTierSelectionMode = viewModel::setTierSelectionMode,
        onSetFreeformEnabled = viewModel::setFreeformModeEnabled,
        onSetIconPackStyle = viewModel::setIconPackStyle,
        onSetAudioPackTheme = viewModel::setAudioPackTheme,
        onPreviewSoundEffect = viewModel::previewSoundEffect,
        onSetShowBootOnLaunch = viewModel::setShowBootOnLaunch,
        onReplayBoot = viewModel::replayBootOverlay,
        onSetShowLoginOnLaunch = viewModel::setShowLoginOnLaunch,
        onLockSession = viewModel::lockSession,
        onSelectTerminalTheme = viewModel::setTerminalColorTheme,
        onSelectTerminalThemeMode = viewModel::setTerminalThemeMode,
        onSelectTerminalFontFamily = viewModel::setTerminalFontFamily,
        onSetTerminalSessionLogging = viewModel::setTerminalSessionLogging,
        onSelectIconDensity = viewModel::setDesktopIconDensity,
        onSetCleanDesktopMode = viewModel::setCleanDesktopMode,
        onSetHideSubtitles = viewModel::setHideDesktopSubtitles,
        onResetDesktopLayout = viewModel::resetDesktopLayout,
        onSelectGlassMaterialPreset = viewModel::setGlassMaterialPreset,
        onSelectGlassContrastMode = viewModel::setGlassContrastMode,
        onOpenThemeStudio = { viewModel.setThemeStudioOpen(true) },
        onSelectMotionPreset = viewModel::setMotionDurationPreset,
        onSetReducedMotion = viewModel::setReducedMotionEnabled,
        onReplayDesktopReveal = viewModel::replayDesktopLoadReveal,
        onSetMotionInspectorEnabled = viewModel::setMotionInspectorEnabled,
        onSetRecordDroppedFrames = viewModel::setRecordDroppedFrames,
        onSetQuietMode = viewModel::setQuietModeEnabled,
        onSetSilentBoot = viewModel::setSilentBootEnabled,
        onSetStartupChimeEnabled = viewModel::setStartupChimeEnabled,
        onSetCompanionChirpEnabled = viewModel::setCompanionChirpEnabled,
        onSetHapticsEnabled = viewModel::setHapticsEnabled,
        deviceHasVibrator = state.deviceHasVibrator,
        onStopSoundPreview = viewModel::stopSoundPreview,
        onToggleSoundEventEnabled = viewModel::toggleSoundEventEnabled,
        onToggleCompanionBubbleLock = viewModel::setCompanionBubbleLocked,
        onOpenScreensaverMode = viewModel::openScreensaverMode,
        onShowEasterEggHint = viewModel::showInfoNotice,
        onSetDesktopIconSizeDp = viewModel::setDesktopIconSizeDp,
        onSetErrorReportingConsent = viewModel::setErrorReportingConsent,
        onExportDiagnosticsBundle = { viewModel.exportPrivacySafeDiagnosticsBundle() },
        onClearRecordedDiagnostics = viewModel::clearRecordedDiagnostics,
        recordedDiagnosticCount = com.example.qaz.core.QazCrashAndErrorRecorder.recentTransientNotices().size,
        deviceCapability = state.deviceCapability,
        onSelectAdaptiveRenderPreset = viewModel::setAdaptiveRenderPreset,
        onSetReduceTransparency = viewModel::setReduceTransparency,
        onSetOneHandedMode = viewModel::setOneHandedMode,
        onSetColorBlindSafeBadges = viewModel::setColorBlindSafeBadges,
        onSetTerminalLineSpacingExtraSp = viewModel::setTerminalLineSpacingExtraSp,
        onSetTerminalHighContrast = viewModel::setTerminalHighContrast,
        onSetReduceBackgroundTerminalPolling = viewModel::setReduceBackgroundTerminalPolling,
        onPickExternalWorkspaceSaf = { onPickSafFolder(IsolationTier.TIER_4_PYTHON_STORAGE) },
        activeModelName = state.companionState.loadedManifest?.fileName,
        securityAuditEntries = state.securityAuditEntries,
        onSetOfflineOnlyMode = viewModel::setOfflineOnlyMode,
        onDeleteSelectedModel = viewModel::deleteSelectedOfflineModel,
        onDeleteAllLocalAiData = viewModel::deleteAllLocalAiData,
        onExportEncryptedBackup = viewModel::exportEncryptedWorkspaceBackup,
        onClearSecurityAuditTrail = viewModel::clearSecurityAuditTrail,
        wirelessDebugAuth = state.wirelessDebugAuth,
        onAuthorizeWirelessRemoteDebug = viewModel::authorizeWirelessRemoteDebug,
        onRevokeWirelessRemoteDebug = viewModel::revokeWirelessRemoteDebug,
        onOpenWirelessSystemSettings = viewModel::openWirelessSystemSettings,
        onTriggerCrashRecoveryDrill = viewModel::triggerCrashRecoveryDrill,
        onLaunchLiveHiddenGems = {
            viewModel.navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false)
            viewModel.openHiddenGemsWorkspace()
        },
        onApplyWorkspaceSceneProfile = viewModel::applyWorkspaceSceneProfile,
        shortcutTitles = state.allApps.filter { it.isInstalled && it.pinnedToDesktop }.map { it.name },
        onPlayOcarinaTone = { freq, breath -> viewModel.playOcarinaNote(freq, breath) },
        onOpenOcarinaStudio = viewModel::openBubbleOcarinaStudio,
        canUndoDesktopArrangement = state.desktopUndoEntry != null,
        onApplySmartArrangement = viewModel::applySmartArrangementByCategory,
        onUndoSmartArrangement = viewModel::undoLastDesktopAction,
        activeMoodOverride = state.activeMoodOverride,
        onSelectMoodOverride = viewModel::selectCompanionMoodOverride,
        activePersonaPackId = state.activePersonaPackId,
        onSelectPersonaPack = viewModel::selectPersonaPack,
        onUpdateMultiPlatformConfig = viewModel::updateMultiPlatformConfig,
        onUpdateWin11Config = viewModel::updateWin11Config,
        activeSceneProfile = state.activeSceneProfile,
        totalOrbBounces = state.orbWallBounceCount,
        totalOcarinaNotes = state.ocarinaNotesPlayedCount,
        totalRescuedPlanets = state.hiddenGemsRescuedCount,
        onSelectQazIconPack = viewModel::setQazIconPackId,
        onSelectDesktopLayoutPreset = viewModel::setDesktopLayoutPreset,
    )
}

@Composable
private fun QazMediaRouteBranch(
    state: QazDesktopUiState,
    viewModel: QazDesktopViewModel,
    onPickSafAudio: () -> Unit,
    onPickSafAudioMulti: () -> Unit,
    onPickSafAudioFolder: () -> Unit,
    onPickSafM3uPlaylist: () -> Unit,
) {
    var mixerRevision by remember { mutableStateOf(0) }
    val audioBusSnapshot = remember(mixerRevision) { viewModel.audioMixerSnapshot() }
    MediaPlayerScreen(
        mediaState = state.mediaState,
        onTogglePlayPause = viewModel.mediaEngine::togglePlayPause,
        onStop = viewModel.mediaEngine::stop,
        onPrevTrack = viewModel.mediaEngine::prevTrack,
        onNextTrack = viewModel.mediaEngine::nextTrack,
        onSelectTrack = viewModel.mediaEngine::playTrack,
        onSeekTo = viewModel.mediaEngine::seekTo,
        onSetVolume = viewModel.mediaEngine::setVolume,
        onSetSpeed = viewModel.mediaEngine::setPlaybackSpeed,
        onSetVisualizerStyle = viewModel.mediaEngine::setVisualizerStyle,
        onSetRepeatMode = viewModel.mediaEngine::setRepeatMode,
        onToggleShuffle = viewModel.mediaEngine::toggleShuffle,
        onApplyEqPreset = viewModel.mediaEngine::applyEqPreset,
        onUpdateEqBand = viewModel.mediaEngine::updateEqBand,
        onToggleEqPanel = viewModel.mediaEngine::toggleEqExpanded,
        onTogglePlaylistPanel = viewModel.mediaEngine::togglePlaylistExpanded,
        onPickSafAudio = onPickSafAudio,
        onClearCustomTracks = viewModel.mediaEngine::clearCustomTracks,
        onPickSafAudioMulti = onPickSafAudioMulti,
        onPickSafAudioFolder = onPickSafAudioFolder,
        onOpenCodecCodex = { viewModel.mediaEngine.setCodecDialogOpen(true) },
        onCloseCodecCodex = { viewModel.mediaEngine.setCodecDialogOpen(false) },
        onRemoveTrack = viewModel.mediaEngine::removeTrackAt,
        onSetBassBoost = viewModel.mediaEngine::setBassBoost,
        onSetReverbMix = viewModel.mediaEngine::setReverbMix,
        onMarkLoopA = viewModel.mediaEngine::markLoopA,
        onMarkLoopB = viewModel.mediaEngine::markLoopB,
        onClearAbLoop = viewModel.mediaEngine::clearAbLoop,
        onSetSleepTimer = viewModel.mediaEngine::setSleepTimerMinutes,
        onMoveTrack = viewModel.mediaEngine::moveTrack,
        onSelectSkin = viewModel.mediaEngine::setSkin,
        onSelectLibraryTab = viewModel.mediaEngine::setLibraryTab,
        onToggleFavorite = viewModel.mediaEngine::toggleFavorite,
        onToggleTenBandEq = viewModel.mediaEngine::toggleTenBandEq,
        onUpdateEq10Band = viewModel.mediaEngine::updateEq10Band,
        onSaveCustomEqPreset = viewModel.mediaEngine::saveCustomEqPreset,
        onApplyCustomEqPreset = viewModel.mediaEngine::applyCustomEqPreset,
        onToggleEqAutoGain = viewModel.mediaEngine::toggleEqAutoGain,
        onSetStereoBalance = viewModel.mediaEngine::setStereoBalance,
        onToggleMonoFoldDown = viewModel.mediaEngine::toggleMonoFoldDown,
        onSetBitcrushMix = viewModel.mediaEngine::setBitcrushMix,
        onSetAmbientBed = viewModel.mediaEngine::setAmbientBed,
        onPlayNextTrack = viewModel.mediaEngine::playNextTrack,
        onDeduplicateQueue = { viewModel.mediaEngine.deduplicatePlaylist() },
        onBounceWav = { viewModel.mediaEngine.bounceCurrentTrackToWav() },
        onExportM3u = { viewModel.mediaEngine.exportQueueToM3u() },
        onImportM3u = onPickSafM3uPlaylist,
        onSelectVisualizerPowerTier = viewModel.mediaEngine::setVisualizerPowerTier,
        audioBusStates = audioBusSnapshot,
        onToggleAudioBusMute = { bus ->
            viewModel.toggleAudioBusMute(bus)
            mixerRevision += 1
        },
        onSetAudioBusGain = { bus, gain ->
            viewModel.setAudioBusGain(bus, gain)
            mixerRevision += 1
        },
        onPreviewAuthoredSoundCue = { effect ->
            val decision = viewModel.previewAuthoredSoundCue(effect)
            mixerRevision += 1
            decision
        },
        onExportCodecReport = { viewModel.mediaEngine.exportCodecCodexReport() },
        onRetryFailedTrack = viewModel.mediaEngine::retryLastFailedTrack,
        onDismissFailure = viewModel.mediaEngine::dismissPlaybackFailure,
    )
}

@Composable
private fun QazPowerRouteBranch(
    state: QazDesktopUiState,
    viewModel: QazDesktopViewModel,
) {
    PowerManagerScreen(
        snapshot = state.deviceSnapshot,
        powerPolicy = state.powerPolicy,
        recommendations = state.powerRecommendations,
        activePtyCount = state.terminalTabs.size,
        openFloatingWindowCount = state.floatingWindows.count { !it.isMinimized },
        isMediaPlaying = state.mediaState.isPlaying,
        isX11Running = state.x11State.serverRunning,
        onSelectProfile = viewModel::setPowerProfile,
        onExecuteAction = viewModel::executePowerAction,
        onTrimScrollback = viewModel::applyTrimTerminalBuffers,
        onPauseMedia = viewModel::applyPauseMediaVisualizer,
        onStopX11 = viewModel::applyStopIdleX11Server,
        onRefreshTelemetry = viewModel::refreshTelemetryNow,
        onOpenHud = { viewModel.setHudExpanded(true) },
        onOpenAndroidPowerSettings = viewModel::openAndroidPowerSettings,
        powerHistory = state.powerHistory,
        onTrimCaches = viewModel::trimAppIdleCaches,
        onExportDiagnostics = viewModel::exportPowerDiagnostics,
        capability = state.deviceCapability,
        liveWorkload = state.liveWorkload,
        colorBlindSafeBadges = state.preferences.colorBlindSafeBadges,
        onSelectRenderPreset = viewModel::setAdaptiveRenderPreset,
        onCopyRedactedStatus = { viewModel.copyRedactedLocalStatusSummary() },
    )
}

@Composable
private fun QazMessengerRouteBranch(
    state: QazDesktopUiState,
    viewModel: QazDesktopViewModel,
) {
    MessengerScreen(
        messengerState = state.messengerState,
        onSelectChannel = viewModel::selectMessengerChannel,
        onSendMessage = viewModel::sendMessengerMessage,
        onCreateChannel = viewModel::createMessengerChannel,
        onRunSnippetInTerminal = viewModel::runMessengerSnippet,
        onToggleReaction = viewModel::toggleMessengerReaction,
        onExportChannel = viewModel::exportMessengerChannel,
        stickerState = state.stickerState,
        motionPolicy = state.motionPolicy,
        onToggleChannelAnimations = viewModel::toggleChannelAnimatedStickers,
        onToggleStickerSounds = viewModel::toggleStickerSounds,
        onCycleStickerMaterial = viewModel::cycleStickerMaterialStyle,
        onToggleFavoriteSticker = viewModel::toggleFavoriteSticker,
        onCycleStickerSpeed = viewModel::cycleStickerSpeed,
        onCycleStickerIntensity = viewModel::cycleStickerIntensity,
        onPlayStickerSound = viewModel::playStickerSound,
        onCreateCustomSticker = viewModel::createCustomSticker,
        onImportStickerPack = viewModel::importStickerPackJson,
        onDeleteCustomPack = viewModel::deleteCustomStickerPack,
        onResetStickersTo24 = viewModel::resetStickersToBaseline24,
    )
}

@Composable
private fun QazCompanionRouteBranch(
    state: QazDesktopUiState,
    activeTier: IsolationTier,
    viewModel: QazDesktopViewModel,
    onPickOfflineModel: () -> Unit,
    onExportOfflineModel: (com.example.qaz.companion.OfflineLlmManifest) -> Unit = {},
) {
    QazCompanionScreen(
        companionState = state.companionState,
        onSendPrompt = viewModel::sendCompanionPrompt,
        onPickOfflineModel = onPickOfflineModel,
        onClearOfflineModel = viewModel::clearOfflineModel,
        onTestLocalBridge = viewModel::testLoopbackLlmBridge,
        onDismissImportError = viewModel::dismissCompanionImportError,
        onUpdateLocalServerUrl = viewModel::updateCompanionServerUrl,
        onToggleSystemAwareness = viewModel::toggleCompanionSystemAwareness,
        onScanWorkspaceModels = viewModel::scanCompanionWorkspaceModels,
        onCreateStarterPersona = viewModel::createStarterCompanionPersona,
        onBindWorkspaceModel = viewModel::bindWorkspaceModel,
        onSaveCustomRule = viewModel::saveCompanionRule,
        onClearChat = viewModel::clearCompanionChat,
        onExportChat = viewModel::exportCompanionChatMarkdown,
        onSwitchModel = viewModel::switchRegisteredModel,
        onRemoveRegistryModel = viewModel::removeRegisteredModel,
        onStageModelToTier4 = viewModel::stageActiveModelToTier4,
        onVerifyModelAccess = viewModel::verifyActiveModelAccess,
        onSelectLoopbackModel = viewModel::selectCompanionLoopbackModel,
        stickerState = state.stickerState,
        companionSystemState = viewModel.deriveCompanionSystemState(state),
        motionPolicy = state.motionPolicy,
        onOverrideCompanionMood = viewModel::overrideCompanionMood,
        onTriggerCompanionExpression = viewModel::triggerCompanionExpression,
        onPlayStickerSound = viewModel::playStickerSound,
        onToggleFavoriteSticker = viewModel::toggleFavoriteSticker,
        onCycleStickerSpeed = viewModel::cycleStickerSpeed,
        onCycleStickerIntensity = viewModel::cycleStickerIntensity,
        onAutoScanDrivers = viewModel::autoScanLoopbackDrivers,
        onRunBridgeSelfTest = viewModel::runCompanionBridgeSelfTest,
        onRunStartupSelfTest = viewModel::runCompanionStartupSelfTest,
        onUpdateInferenceConfig = viewModel::updateCompanionInferenceConfig,
        onCopySetupCommand = viewModel::copyCompanionSetupCommand,
        onLoadRuntime = viewModel::loadCompanionRuntime,
        onUnloadRuntime = viewModel::unloadCompanionRuntime,
        onCancelGeneration = viewModel::cancelCompanionGeneration,
        onCancelStaging = viewModel::cancelActiveModelStaging,
        onRecheckIntegrity = viewModel::recheckCompanionModelIntegrity,
        onSelectPersona = viewModel::selectCompanionPersona,
        onUpdateTelemetryPolicy = viewModel::updateCompanionTelemetryPolicy,
        onToggleAutoUnload = viewModel::toggleCompanionAutoUnload,
        onToggleRetainHistory = viewModel::toggleCompanionRetainChatHistory,
        onToggleLogPrompts = viewModel::toggleCompanionLogPromptOptIn,
        onClearInferenceLogs = viewModel::clearCompanionInferenceLogs,
        onToggleThermalOverride = viewModel::toggleCompanionThermalThrottleOverride,
        onAcceptLicense = viewModel::acceptCompanionModelLicense,
        onSelectRegistryFilter = viewModel::selectCompanionRegistryFilter,
        onToggleArchiveModel = viewModel::toggleArchiveRegisteredModel,
        onRefreshLocalDocs = viewModel::refreshCompanionLocalDocs,
        onToggleLocalDoc = viewModel::toggleIndexedLocalDoc,
        onSelectRuntimeMode = viewModel::selectCompanionRuntimeMode,
        strictOfflineOnlyMode = state.preferences.offlineOnlyMode,
        onRefreshFoundry = viewModel::refreshFoundryCatalog,
        onStartFoundryDownload = viewModel::startFoundryModelDownload,
        onCancelFoundryDownload = viewModel::cancelFoundryModelDownload,
        onExportRegistryModel = onExportOfflineModel,
        onRemoveFoundryModel = viewModel::removeFoundryModel,
        onResetSafePreset = viewModel::resetCompanionToSafePreset,
        onRunBenchmark = viewModel::runCompanionBenchmark,
        onSelectTaskerFeature = viewModel::selectAiTaskerFeature,
        onSelectTaskerFolder = viewModel::selectAiTaskerFolder,
        onExecuteTaskerCollaboration = viewModel::runAiTaskerCollaboration,
        activeTier = activeTier,
        deviceSnapshot = state.deviceSnapshot,
        availableRamBytes = state.deviceSnapshot.memory.deviceAvailableBytes,
    )
}

