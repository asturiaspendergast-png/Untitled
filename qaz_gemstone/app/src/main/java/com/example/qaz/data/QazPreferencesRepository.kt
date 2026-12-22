package com.example.qaz.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qazDataStore: DataStore<Preferences> by preferencesDataStore(name = "qaz_gemstone_prefs")

data class QazUserPreferences(
    val wallpaperFamily: String = "midnight",
    val audioEnabled: Boolean = true,
    val audioVolume: Float = 0.65f,
    val terminalFontSizeSp: Int = 12,
    val activeTierLevel: Int = 2,
    val managedBridgeEnabled: Boolean = false,
    val lastRoute: String = "DESKTOP",
    val activeTabId: String = "",
    val openWindowsCsv: String = "DESKTOP",
    val filesTierLevel: Int = 3,
    val filesRelPath: String = "",
    val vimTierLevel: Int = 3,
    val vimRelPath: String = "notes/WORKFLOW.md",
    val tierSelectionMode: String = "AUTO",
    val uiLayoutMode: String = "AUTO",
    val activeLinuxAppId: String = "linux_htop",
    val freeformModeEnabled: Boolean = true,
    val powerProfile: String = "BALANCED",
    val iconPackStyle: String = "VITA_HOLO",
    val audioPackTheme: String = "CYBERDECK_COIN",
    val showBootOnLaunch: Boolean = true,
    val terminalCompactKeyboard: Boolean = false,
    val operatorProfile: String = "OPERATOR",
    val terminalColorTheme: String = "NEON_DISTRICT",
    val desktopIconDensity: String = "BALANCED",
    val cleanDesktopMode: Boolean = false,
    val hideDesktopSubtitles: Boolean = false,
    val desktopGuideDismissed: Boolean = false,
    val recentAppIdsCsv: String = "",
    val glassMaterialPreset: String = "HOLO_PRISM",
    val activeThemePackId: String = "core_glass_gemstone",
    val glassContrastMode: String = "STANDARD",
    val motionDurationPreset: String = "STANDARD",
    val reducedMotionEnabled: Boolean = false,
    val quietModeEnabled: Boolean = false,
    val silentBootEnabled: Boolean = false,
    val startupChimeEnabled: Boolean = true,
    val companionChirpEnabled: Boolean = true,
    val hapticsEnabled: Boolean = false,
    val disabledSoundEventsCsv: String = "",
    val soundOnboardingDone: Boolean = false,
    val motionInspectorEnabled: Boolean = false,
    val recordDroppedFrames: Boolean = false,
    val terminalSplitLayout: String = "SINGLE",
    val terminalCursorStyle: String = "BLOCK",
    val terminalLineNumbers: Boolean = false,
    val companionBubbleLocked: Boolean = false,
    val companionBubbleXFrac: Float = 0.96f,
    val companionBubbleYFrac: Float = 0.94f,
    val errorReportingConsent: Boolean = false,
    val desktopIconSizeDp: Int = 60,
    val hiddenAppIdsCsv: String = "",
    // Phase 09: Performance, power, accessibility & device adaptation (403, 425, 431-435, 438)
    val adaptiveRenderPreset: String = "AUTO",
    val reduceTransparency: Boolean = false,
    val oneHandedMode: Boolean = false,
    val terminalLineSpacingExtraSp: Int = 2,
    val terminalHighContrast: Boolean = false,
    val reduceBackgroundTerminalPolling: Boolean = true,
    val colorBlindSafeBadges: Boolean = true,
    // Phase 10: Security, privacy & offline-only mode (459) — HARDENED DEFAULT ON
    val offlineOnlyMode: Boolean = true,
    // Folder-level icon family & ambient tint overrides (Roadmap 087, 088)
    val folderThemesJson: String = "",
    // Addendum Phase 7: QAZ Desktop Mode presets, independent icon packs, left rail & mascot physics (120-143)
    val desktopLayoutPreset: String = "GLASS_MEDALLION",
    val qazIconPackId: String = "qaz_nebula_glass_medallion",
    val desktopRailConfigJson: String = "",
    val mascotWallDamping: Float = 0.68f,
    val mascotDoubleTapFlourish: Boolean = true,
    val terminalThemeMode: String = "DARK",
    val terminalFontFamily: String = "JETBRAINS_MONO",
    val terminalSessionLogging: Boolean = true,
    val showLoginOnLaunch: Boolean = true,
)

class QazPreferencesRepository(private val context: Context) {
    val preferences: Flow<QazUserPreferences> = context.qazDataStore.data.map { prefs ->
        val rawTerminalTheme = prefs[KEY_TERMINAL_THEME] ?: "NEON_DISTRICT"
        val rawTerminalMode = prefs[KEY_TERMINAL_THEME_MODE]
            ?: if (com.example.qaz.model.TerminalColorTheme.fromNameOrDefault(rawTerminalTheme).isLightMode) "LIGHT" else "DARK"
        val resolvedTerminalTheme = com.example.qaz.model.TerminalColorTheme.resolveForMode(rawTerminalTheme, rawTerminalMode)
        QazUserPreferences(
            wallpaperFamily = prefs[KEY_WALLPAPER] ?: "midnight",
            audioEnabled = prefs[KEY_AUDIO_ENABLED] ?: true,
            audioVolume = prefs[KEY_AUDIO_VOLUME] ?: 0.65f,
            terminalFontSizeSp = prefs[KEY_FONT_SIZE] ?: 12,
            activeTierLevel = prefs[KEY_ACTIVE_TIER] ?: 2,
            managedBridgeEnabled = prefs[KEY_MANAGED_BRIDGE] ?: false,
            lastRoute = prefs[KEY_LAST_ROUTE] ?: "DESKTOP",
            activeTabId = prefs[KEY_ACTIVE_TAB_ID] ?: "",
            openWindowsCsv = prefs[KEY_OPEN_WINDOWS] ?: "DESKTOP",
            filesTierLevel = prefs[KEY_FILES_TIER] ?: 3,
            filesRelPath = prefs[KEY_FILES_REL_PATH] ?: "",
            vimTierLevel = prefs[KEY_VIM_TIER] ?: 3,
            vimRelPath = prefs[KEY_VIM_REL_PATH] ?: "notes/WORKFLOW.md",
            tierSelectionMode = prefs[KEY_TIER_SELECTION_MODE] ?: "AUTO",
            uiLayoutMode = prefs[KEY_UI_LAYOUT_MODE] ?: "AUTO",
            activeLinuxAppId = prefs[KEY_ACTIVE_LINUX_APP] ?: "linux_htop",
            freeformModeEnabled = prefs[KEY_FREEFORM_ENABLED] ?: true,
            powerProfile = prefs[KEY_POWER_PROFILE] ?: "BALANCED",
            iconPackStyle = prefs[KEY_ICON_PACK] ?: "VITA_HOLO",
            audioPackTheme = prefs[KEY_AUDIO_PACK] ?: "CYBERDECK_COIN",
            showBootOnLaunch = prefs[KEY_BOOT_SPLASH] ?: true,
            terminalCompactKeyboard = prefs[KEY_COMPACT_KBD] ?: false,
            operatorProfile = prefs[KEY_OPERATOR_PROFILE] ?: "OPERATOR",
            terminalColorTheme = resolvedTerminalTheme.name,
            desktopIconDensity = prefs[KEY_DESKTOP_DENSITY] ?: "BALANCED",
            cleanDesktopMode = prefs[KEY_CLEAN_DESKTOP] ?: false,
            hideDesktopSubtitles = prefs[KEY_HIDE_SUBTITLES] ?: false,
            desktopGuideDismissed = prefs[KEY_GUIDE_DISMISSED] ?: false,
            recentAppIdsCsv = prefs[KEY_RECENT_APPS] ?: "",
            glassMaterialPreset = prefs[KEY_GLASS_MATERIAL] ?: "HOLO_PRISM",
            activeThemePackId = prefs[KEY_ACTIVE_THEME_PACK] ?: "core_glass_gemstone",
            glassContrastMode = prefs[KEY_GLASS_CONTRAST] ?: "STANDARD",
            motionDurationPreset = prefs[KEY_MOTION_PRESET] ?: "STANDARD",
            reducedMotionEnabled = prefs[KEY_REDUCED_MOTION] ?: false,
            quietModeEnabled = prefs[KEY_QUIET_MODE] ?: false,
            silentBootEnabled = prefs[KEY_SILENT_BOOT] ?: false,
            startupChimeEnabled = prefs[KEY_STARTUP_CHIME] ?: true,
            companionChirpEnabled = prefs[KEY_COMPANION_CHIRP] ?: true,
            hapticsEnabled = prefs[KEY_HAPTICS_ENABLED] ?: false,
            disabledSoundEventsCsv = prefs[KEY_DISABLED_SOUND_EVENTS] ?: "",
            soundOnboardingDone = prefs[KEY_SOUND_ONBOARDING_DONE] ?: false,
            motionInspectorEnabled = prefs[KEY_MOTION_INSPECTOR] ?: false,
            recordDroppedFrames = prefs[KEY_RECORD_DROPPED_FRAMES] ?: false,
            terminalSplitLayout = prefs[KEY_TERMINAL_SPLIT_LAYOUT] ?: "SINGLE",
            terminalCursorStyle = prefs[KEY_TERMINAL_CURSOR_STYLE] ?: "BLOCK",
            terminalLineNumbers = prefs[KEY_TERMINAL_LINE_NUMBERS] ?: false,
            companionBubbleLocked = prefs[KEY_COMPANION_BUBBLE_LOCKED] ?: false,
            companionBubbleXFrac = (prefs[KEY_COMPANION_BUBBLE_X_FRAC] ?: 0.96f).coerceIn(0f, 1f),
            companionBubbleYFrac = (prefs[KEY_COMPANION_BUBBLE_Y_FRAC] ?: 0.94f).coerceIn(0f, 1f),
            errorReportingConsent = prefs[KEY_ERROR_REPORTING_CONSENT] ?: false,
            desktopIconSizeDp = (prefs[KEY_DESKTOP_ICON_SIZE_DP] ?: 60).coerceIn(48, 72),
            hiddenAppIdsCsv = prefs[KEY_HIDDEN_APP_IDS] ?: "",
            adaptiveRenderPreset = prefs[KEY_ADAPTIVE_RENDER_PRESET] ?: "AUTO",
            reduceTransparency = prefs[KEY_REDUCE_TRANSPARENCY] ?: false,
            oneHandedMode = prefs[KEY_ONE_HANDED_MODE] ?: false,
            terminalLineSpacingExtraSp = (prefs[KEY_TERMINAL_LINE_SPACING] ?: 2).coerceIn(0, 8),
            terminalHighContrast = prefs[KEY_TERMINAL_HIGH_CONTRAST] ?: false,
            reduceBackgroundTerminalPolling = prefs[KEY_REDUCE_BG_TERMINAL_POLLING] ?: true,
            colorBlindSafeBadges = prefs[KEY_COLOR_BLIND_BADGES] ?: true,
            offlineOnlyMode = prefs[KEY_OFFLINE_ONLY_MODE] ?: true,
            folderThemesJson = prefs[KEY_FOLDER_THEMES_JSON] ?: "",
            desktopLayoutPreset = prefs[KEY_DESKTOP_LAYOUT_PRESET] ?: "GLASS_MEDALLION",
            qazIconPackId = prefs[KEY_QAZ_ICON_PACK_ID] ?: "qaz_nebula_glass_medallion",
            desktopRailConfigJson = prefs[KEY_DESKTOP_RAIL_CONFIG_JSON] ?: "",
            mascotWallDamping = (prefs[KEY_MASCOT_WALL_DAMPING] ?: 0.68f).coerceIn(0.35f, 0.92f),
            mascotDoubleTapFlourish = prefs[KEY_MASCOT_DOUBLE_TAP_FLOURISH] ?: true,
            terminalThemeMode = rawTerminalMode,
            terminalFontFamily = com.example.qaz.model.TerminalFontFamily.fromNameOrDefault(prefs[KEY_TERMINAL_FONT_FAMILY]).name,
            terminalSessionLogging = prefs[KEY_TERMINAL_SESSION_LOGGING] ?: true,
            showLoginOnLaunch = prefs[KEY_SHOW_LOGIN_ON_LAUNCH] ?: true,
        )
    }

    suspend fun setWallpaper(name: String) {
        context.qazDataStore.edit { it[KEY_WALLPAPER] = name }
    }

    suspend fun setAudioEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_AUDIO_ENABLED] = enabled }
    }

    suspend fun setAudioVolume(volume: Float) {
        context.qazDataStore.edit { it[KEY_AUDIO_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setTerminalFontSize(sizeSp: Int) {
        context.qazDataStore.edit { it[KEY_FONT_SIZE] = sizeSp.coerceIn(9, 20) }
    }

    suspend fun setTerminalFontFamily(fontFamilyName: String) {
        val resolved = com.example.qaz.model.TerminalFontFamily.fromNameOrDefault(fontFamilyName)
        context.qazDataStore.edit { it[KEY_TERMINAL_FONT_FAMILY] = resolved.name }
    }

    suspend fun setTerminalSessionLogging(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_TERMINAL_SESSION_LOGGING] = enabled }
    }

    suspend fun setActiveTierLevel(level: Int) {
        context.qazDataStore.edit { it[KEY_ACTIVE_TIER] = level.coerceIn(1, 4) }
    }

    suspend fun setManagedBridgeEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_MANAGED_BRIDGE] = enabled }
    }

    suspend fun setLastRoute(routeName: String) {
        context.qazDataStore.edit { it[KEY_LAST_ROUTE] = routeName }
    }

    suspend fun setWorkspaceNavigation(lastRoute: String, openWindows: List<String>) {
        val serialized = openWindows.distinct().ifEmpty { listOf("DESKTOP") }.joinToString(",")
        context.qazDataStore.edit {
            it[KEY_LAST_ROUTE] = lastRoute
            it[KEY_OPEN_WINDOWS] = serialized
        }
    }

    suspend fun setActiveTabId(tabId: String) {
        context.qazDataStore.edit { it[KEY_ACTIVE_TAB_ID] = tabId }
    }

    suspend fun setFilesLocation(tierLevel: Int, relPath: String) {
        context.qazDataStore.edit {
            it[KEY_FILES_TIER] = tierLevel.coerceIn(1, 4)
            it[KEY_FILES_REL_PATH] = relPath
        }
    }

    suspend fun setVimTarget(tierLevel: Int, relPath: String) {
        context.qazDataStore.edit {
            it[KEY_VIM_TIER] = tierLevel.coerceIn(1, 4)
            it[KEY_VIM_REL_PATH] = relPath
        }
    }

    suspend fun setTierSelectionMode(mode: String) {
        context.qazDataStore.edit { it[KEY_TIER_SELECTION_MODE] = mode }
    }

    suspend fun setUiLayoutMode(mode: String) {
        context.qazDataStore.edit { it[KEY_UI_LAYOUT_MODE] = mode }
    }

    suspend fun setActiveLinuxAppId(appId: String) {
        context.qazDataStore.edit { it[KEY_ACTIVE_LINUX_APP] = appId }
    }

    suspend fun setFreeformModeEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_FREEFORM_ENABLED] = enabled }
    }

    suspend fun setPowerProfile(profileName: String) {
        context.qazDataStore.edit { it[KEY_POWER_PROFILE] = profileName }
    }

    suspend fun setIconPackStyle(styleName: String) {
        context.qazDataStore.edit { it[KEY_ICON_PACK] = styleName }
    }

    suspend fun setAudioPackTheme(themeName: String) {
        context.qazDataStore.edit { it[KEY_AUDIO_PACK] = themeName }
    }

    suspend fun setShowBootOnLaunch(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_BOOT_SPLASH] = enabled }
    }

    suspend fun setTerminalCompactKeyboard(compact: Boolean) {
        context.qazDataStore.edit { it[KEY_COMPACT_KBD] = compact }
    }

    suspend fun setOperatorProfile(profileName: String) {
        context.qazDataStore.edit { it[KEY_OPERATOR_PROFILE] = profileName }
    }

    suspend fun setTerminalColorTheme(themeName: String) {
        val resolved = com.example.qaz.model.TerminalColorTheme.fromNameOrDefault(themeName)
        context.qazDataStore.edit {
            it[KEY_TERMINAL_THEME] = resolved.name
            it[KEY_TERMINAL_THEME_MODE] = resolved.themeMode.name
        }
    }

    suspend fun setTerminalThemeMode(modeName: String) {
        val targetMode = com.example.qaz.model.TerminalThemeMode.fromNameOrDefault(modeName)
        context.qazDataStore.edit { prefs ->
            val currentThemeName = prefs[KEY_TERMINAL_THEME]
            val matchingTheme = com.example.qaz.model.TerminalColorTheme.resolveForMode(currentThemeName, targetMode.name)
            prefs[KEY_TERMINAL_THEME_MODE] = targetMode.name
            prefs[KEY_TERMINAL_THEME] = matchingTheme.name
        }
    }

    suspend fun setDesktopIconDensity(densityName: String) {
        context.qazDataStore.edit { it[KEY_DESKTOP_DENSITY] = densityName }
    }

    suspend fun setCleanDesktopMode(clean: Boolean) {
        context.qazDataStore.edit { it[KEY_CLEAN_DESKTOP] = clean }
    }

    suspend fun setHideDesktopSubtitles(hide: Boolean) {
        context.qazDataStore.edit { it[KEY_HIDE_SUBTITLES] = hide }
    }

    suspend fun setDesktopGuideDismissed(dismissed: Boolean) {
        context.qazDataStore.edit { it[KEY_GUIDE_DISMISSED] = dismissed }
    }

    suspend fun setRecentAppIds(appIds: List<String>) {
        context.qazDataStore.edit { it[KEY_RECENT_APPS] = appIds.distinct().take(6).joinToString(",") }
    }

    suspend fun setGlassMaterialPreset(presetName: String) {
        context.qazDataStore.edit { it[KEY_GLASS_MATERIAL] = presetName }
    }

    suspend fun setActiveThemePackId(themeId: String) {
        context.qazDataStore.edit { it[KEY_ACTIVE_THEME_PACK] = themeId }
    }

    suspend fun setGlassContrastMode(modeName: String) {
        context.qazDataStore.edit { it[KEY_GLASS_CONTRAST] = modeName }
    }

    suspend fun setMotionDurationPreset(presetName: String) {
        context.qazDataStore.edit { it[KEY_MOTION_PRESET] = presetName }
    }

    suspend fun setReducedMotionEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_REDUCED_MOTION] = enabled }
    }

    suspend fun setQuietModeEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_QUIET_MODE] = enabled }
    }

    suspend fun setSilentBootEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_SILENT_BOOT] = enabled }
    }

    suspend fun setStartupChimeEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_STARTUP_CHIME] = enabled }
    }

    suspend fun setCompanionChirpEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_COMPANION_CHIRP] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDisabledSoundEventsCsv(csv: String) {
        context.qazDataStore.edit { it[KEY_DISABLED_SOUND_EVENTS] = csv }
    }

    suspend fun setSoundOnboardingDone(done: Boolean) {
        context.qazDataStore.edit { it[KEY_SOUND_ONBOARDING_DONE] = done }
    }

    suspend fun setMotionInspectorEnabled(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_MOTION_INSPECTOR] = enabled }
    }

    suspend fun setRecordDroppedFrames(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_RECORD_DROPPED_FRAMES] = enabled }
    }

    suspend fun setTerminalSplitLayout(layoutName: String) {
        context.qazDataStore.edit { it[KEY_TERMINAL_SPLIT_LAYOUT] = layoutName }
    }

    suspend fun setTerminalCursorStyle(styleName: String) {
        context.qazDataStore.edit { it[KEY_TERMINAL_CURSOR_STYLE] = styleName }
    }

    suspend fun setTerminalLineNumbers(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_TERMINAL_LINE_NUMBERS] = enabled }
    }

    suspend fun setCompanionBubbleLocked(locked: Boolean) {
        context.qazDataStore.edit { it[KEY_COMPANION_BUBBLE_LOCKED] = locked }
    }

    suspend fun setCompanionBubblePosition(xFrac: Float, yFrac: Float) {
        context.qazDataStore.edit {
            it[KEY_COMPANION_BUBBLE_X_FRAC] = xFrac.coerceIn(0f, 1f)
            it[KEY_COMPANION_BUBBLE_Y_FRAC] = yFrac.coerceIn(0f, 1f)
        }
    }

    suspend fun setErrorReportingConsent(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_ERROR_REPORTING_CONSENT] = enabled }
    }

    suspend fun setDesktopIconSizeDp(sizeDp: Int) {
        context.qazDataStore.edit { it[KEY_DESKTOP_ICON_SIZE_DP] = sizeDp.coerceIn(48, 72) }
    }

    suspend fun setHiddenAppIdsCsv(csv: String) {
        context.qazDataStore.edit { it[KEY_HIDDEN_APP_IDS] = csv }
    }

    suspend fun setAdaptiveRenderPreset(presetName: String) {
        context.qazDataStore.edit { it[KEY_ADAPTIVE_RENDER_PRESET] = presetName }
    }

    suspend fun setReduceTransparency(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_REDUCE_TRANSPARENCY] = enabled }
    }

    suspend fun setOneHandedMode(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_ONE_HANDED_MODE] = enabled }
    }

    suspend fun setTerminalLineSpacingExtraSp(extraSp: Int) {
        context.qazDataStore.edit { it[KEY_TERMINAL_LINE_SPACING] = extraSp.coerceIn(0, 8) }
    }

    suspend fun setTerminalHighContrast(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_TERMINAL_HIGH_CONTRAST] = enabled }
    }

    suspend fun setReduceBackgroundTerminalPolling(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_REDUCE_BG_TERMINAL_POLLING] = enabled }
    }

    suspend fun setColorBlindSafeBadges(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_COLOR_BLIND_BADGES] = enabled }
    }

    suspend fun setOfflineOnlyMode(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_OFFLINE_ONLY_MODE] = enabled }
    }

    suspend fun setFolderThemesJson(json: String) {
        context.qazDataStore.edit { it[KEY_FOLDER_THEMES_JSON] = json }
    }

    suspend fun setDesktopLayoutPreset(presetName: String) {
        context.qazDataStore.edit { it[KEY_DESKTOP_LAYOUT_PRESET] = presetName }
    }

    suspend fun setQazIconPackId(packId: String) {
        context.qazDataStore.edit { it[KEY_QAZ_ICON_PACK_ID] = packId }
    }

    suspend fun setDesktopRailConfigJson(json: String) {
        context.qazDataStore.edit { it[KEY_DESKTOP_RAIL_CONFIG_JSON] = json }
    }

    suspend fun setMascotWallDamping(damping: Float) {
        context.qazDataStore.edit { it[KEY_MASCOT_WALL_DAMPING] = damping.coerceIn(0.35f, 0.92f) }
    }

    suspend fun setMascotDoubleTapFlourish(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_MASCOT_DOUBLE_TAP_FLOURISH] = enabled }
    }

    suspend fun setShowLoginOnLaunch(enabled: Boolean) {
        context.qazDataStore.edit { it[KEY_SHOW_LOGIN_ON_LAUNCH] = enabled }
    }

    suspend fun applySnapshotPreferences(
        wallpaperFamily: String,
        activeThemePackId: String,
        glassMaterialPreset: String,
        glassContrastMode: String,
        desktopIconDensity: String,
        desktopIconSizeDp: Int,
        cleanDesktopMode: Boolean,
        hideDesktopSubtitles: Boolean,
        terminalFontSizeSp: Int,
        terminalColorTheme: String,
        hiddenAppIdsCsv: String,
        powerProfile: String,
        operatorProfile: String,
    ) {
        context.qazDataStore.edit {
            it[KEY_WALLPAPER] = wallpaperFamily
            it[KEY_ACTIVE_THEME_PACK] = activeThemePackId
            it[KEY_GLASS_MATERIAL] = glassMaterialPreset
            it[KEY_GLASS_CONTRAST] = glassContrastMode
            it[KEY_DESKTOP_DENSITY] = desktopIconDensity
            it[KEY_DESKTOP_ICON_SIZE_DP] = desktopIconSizeDp.coerceIn(48, 72)
            it[KEY_CLEAN_DESKTOP] = cleanDesktopMode
            it[KEY_HIDE_SUBTITLES] = hideDesktopSubtitles
            it[KEY_FONT_SIZE] = terminalFontSizeSp.coerceIn(9, 20)
            it[KEY_TERMINAL_THEME] = terminalColorTheme
            it[KEY_HIDDEN_APP_IDS] = hiddenAppIdsCsv
            it[KEY_POWER_PROFILE] = powerProfile
            it[KEY_OPERATOR_PROFILE] = operatorProfile
        }
    }

    companion object {
        private val KEY_WALLPAPER = stringPreferencesKey("wallpaper_family")
        private val KEY_AUDIO_ENABLED = booleanPreferencesKey("audio_enabled")
        private val KEY_AUDIO_VOLUME = floatPreferencesKey("audio_volume")
        private val KEY_FONT_SIZE = intPreferencesKey("terminal_font_size_sp")
        private val KEY_ACTIVE_TIER = intPreferencesKey("active_tier_level")
        private val KEY_MANAGED_BRIDGE = booleanPreferencesKey("managed_bridge_enabled")
        private val KEY_LAST_ROUTE = stringPreferencesKey("last_route")
        private val KEY_ACTIVE_TAB_ID = stringPreferencesKey("active_tab_id")
        private val KEY_OPEN_WINDOWS = stringPreferencesKey("open_windows_csv")
        private val KEY_FILES_TIER = intPreferencesKey("files_tier_level")
        private val KEY_FILES_REL_PATH = stringPreferencesKey("files_rel_path")
        private val KEY_VIM_TIER = intPreferencesKey("vim_tier_level")
        private val KEY_VIM_REL_PATH = stringPreferencesKey("vim_rel_path")
        private val KEY_TIER_SELECTION_MODE = stringPreferencesKey("tier_selection_mode")
        private val KEY_UI_LAYOUT_MODE = stringPreferencesKey("ui_layout_mode")
        private val KEY_ACTIVE_LINUX_APP = stringPreferencesKey("active_linux_app_id")
        private val KEY_FREEFORM_ENABLED = booleanPreferencesKey("freeform_mode_enabled")
        private val KEY_POWER_PROFILE = stringPreferencesKey("power_profile")
        private val KEY_ICON_PACK = stringPreferencesKey("icon_pack_style")
        private val KEY_AUDIO_PACK = stringPreferencesKey("audio_pack_theme")
        private val KEY_BOOT_SPLASH = booleanPreferencesKey("show_boot_on_launch")
        private val KEY_COMPACT_KBD = booleanPreferencesKey("terminal_compact_keyboard")
        private val KEY_OPERATOR_PROFILE = stringPreferencesKey("operator_profile")
        private val KEY_TERMINAL_THEME = stringPreferencesKey("terminal_color_theme")
        private val KEY_DESKTOP_DENSITY = stringPreferencesKey("desktop_icon_density")
        private val KEY_CLEAN_DESKTOP = booleanPreferencesKey("clean_desktop_mode")
        private val KEY_HIDE_SUBTITLES = booleanPreferencesKey("hide_desktop_subtitles")
        private val KEY_GUIDE_DISMISSED = booleanPreferencesKey("desktop_guide_dismissed")
        private val KEY_RECENT_APPS = stringPreferencesKey("recent_app_ids_csv")
        private val KEY_GLASS_MATERIAL = stringPreferencesKey("glass_material_preset")
        private val KEY_ACTIVE_THEME_PACK = stringPreferencesKey("active_theme_pack_id")
        private val KEY_GLASS_CONTRAST = stringPreferencesKey("glass_contrast_mode")
        private val KEY_MOTION_PRESET = stringPreferencesKey("motion_duration_preset")
        private val KEY_REDUCED_MOTION = booleanPreferencesKey("reduced_motion_enabled")
        private val KEY_QUIET_MODE = booleanPreferencesKey("quiet_mode_enabled")
        private val KEY_SILENT_BOOT = booleanPreferencesKey("silent_boot_enabled")
        private val KEY_STARTUP_CHIME = booleanPreferencesKey("startup_chime_enabled")
        private val KEY_COMPANION_CHIRP = booleanPreferencesKey("companion_chirp_enabled")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_DISABLED_SOUND_EVENTS = stringPreferencesKey("disabled_sound_events_csv")
        private val KEY_SOUND_ONBOARDING_DONE = booleanPreferencesKey("sound_onboarding_done")
        private val KEY_MOTION_INSPECTOR = booleanPreferencesKey("motion_inspector_enabled")
        private val KEY_RECORD_DROPPED_FRAMES = booleanPreferencesKey("record_dropped_frames")
        private val KEY_TERMINAL_SPLIT_LAYOUT = stringPreferencesKey("terminal_split_layout")
        private val KEY_TERMINAL_CURSOR_STYLE = stringPreferencesKey("terminal_cursor_style")
        private val KEY_TERMINAL_LINE_NUMBERS = booleanPreferencesKey("terminal_line_numbers")
        private val KEY_COMPANION_BUBBLE_LOCKED = booleanPreferencesKey("companion_bubble_locked")
        private val KEY_COMPANION_BUBBLE_X_FRAC = floatPreferencesKey("companion_bubble_x_frac")
        private val KEY_COMPANION_BUBBLE_Y_FRAC = floatPreferencesKey("companion_bubble_y_frac")
        private val KEY_ERROR_REPORTING_CONSENT = booleanPreferencesKey("error_reporting_consent")
        private val KEY_DESKTOP_ICON_SIZE_DP = intPreferencesKey("desktop_icon_size_dp")
        private val KEY_HIDDEN_APP_IDS = stringPreferencesKey("hidden_app_ids_csv")
        private val KEY_ADAPTIVE_RENDER_PRESET = stringPreferencesKey("adaptive_render_preset")
        private val KEY_REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
        private val KEY_ONE_HANDED_MODE = booleanPreferencesKey("one_handed_mode")
        private val KEY_TERMINAL_LINE_SPACING = intPreferencesKey("terminal_line_spacing_extra_sp")
        private val KEY_TERMINAL_HIGH_CONTRAST = booleanPreferencesKey("terminal_high_contrast")
        private val KEY_REDUCE_BG_TERMINAL_POLLING = booleanPreferencesKey("reduce_bg_terminal_polling")
        private val KEY_COLOR_BLIND_BADGES = booleanPreferencesKey("color_blind_safe_badges")
        private val KEY_OFFLINE_ONLY_MODE = booleanPreferencesKey("offline_only_mode")
        private val KEY_FOLDER_THEMES_JSON = stringPreferencesKey("folder_themes_json")
        private val KEY_DESKTOP_LAYOUT_PRESET = stringPreferencesKey("desktop_layout_preset")
        private val KEY_QAZ_ICON_PACK_ID = stringPreferencesKey("qaz_icon_pack_id")
        private val KEY_DESKTOP_RAIL_CONFIG_JSON = stringPreferencesKey("desktop_rail_config_json")
        private val KEY_MASCOT_WALL_DAMPING = floatPreferencesKey("mascot_wall_damping")
        private val KEY_MASCOT_DOUBLE_TAP_FLOURISH = booleanPreferencesKey("mascot_double_tap_flourish")
        private val KEY_TERMINAL_THEME_MODE = stringPreferencesKey("terminal_theme_mode")
        private val KEY_TERMINAL_FONT_FAMILY = stringPreferencesKey("terminal_font_family")
        private val KEY_TERMINAL_SESSION_LOGGING = booleanPreferencesKey("terminal_session_logging")
        private val KEY_SHOW_LOGIN_ON_LAUNCH = booleanPreferencesKey("show_login_on_launch")
    }
}
