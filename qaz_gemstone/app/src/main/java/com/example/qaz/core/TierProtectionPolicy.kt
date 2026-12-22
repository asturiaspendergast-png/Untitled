package com.example.qaz.core

import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.TierSelectionMode

/**
 * Resolves the optimal protective isolation tier for the active app or task.
 * When TierSelectionMode.AUTO is active, opening/focusing an app automatically
 * transitions the workspace to its matching isolation tier; in MANUAL mode,
 * the user's chosen tier stays locked.
 */
object TierProtectionPolicy {

    fun recommendedTierFor(
        route: DesktopRoute,
        linuxApp: LinuxAppKind? = null,
    ): IsolationTier = when (route) {
        DesktopRoute.DESKTOP,
        DesktopRoute.SETTINGS,
        DesktopRoute.PLUGIN_MANAGER,
        DesktopRoute.SYSTEM_VOLUMES,
        DesktopRoute.ANDROID_SHORTCUTS,
        DesktopRoute.POWER_MANAGER,
        DesktopRoute.QAZ_COMPANION,
        DesktopRoute.QAZ_PERSONA_STUDIO,
        DesktopRoute.VERA_BISHOP_CORE,
        DesktopRoute.QAZ_STORE,
        DesktopRoute.QAZ_PRO_KEYBOARD,
        DesktopRoute.QAZ_LINK_HUB -> IsolationTier.TIER_1_SANDBOX_ROOT

        DesktopRoute.TERMINAL,
        DesktopRoute.MESSENGER -> IsolationTier.TIER_2_TERMINAL_SHELL

        DesktopRoute.VIM_EDITOR,
        DesktopRoute.X11_DISPLAY,
        DesktopRoute.PACKAGE_MANAGER,
        DesktopRoute.QAZ_ACADEMY,
        DesktopRoute.QAZ_MATH_ENGINE -> IsolationTier.TIER_3_DEV_WORKFLOW

        DesktopRoute.FILES,
        DesktopRoute.PYTHON_CONTAINER,
        DesktopRoute.MEDIA_PLAYER,
        DesktopRoute.QAZ_ROOTLESS_SWORD -> IsolationTier.TIER_4_PYTHON_STORAGE

        DesktopRoute.LINUX_SUITE -> linuxApp?.defaultTier ?: IsolationTier.TIER_2_TERMINAL_SHELL
    }

    fun resolveEffectiveTier(
        mode: TierSelectionMode,
        manualTier: IsolationTier,
        route: DesktopRoute,
        linuxApp: LinuxAppKind? = null,
    ): IsolationTier = when (mode) {
        TierSelectionMode.AUTO -> recommendedTierFor(route, linuxApp)
        TierSelectionMode.MANUAL -> manualTier
    }

    fun protectionReasonFor(
        mode: TierSelectionMode,
        effectiveTier: IsolationTier,
        route: DesktopRoute,
        linuxApp: LinuxAppKind? = null,
    ): String {
        if (mode == TierSelectionMode.MANUAL) {
            return "User Choice Lock · ${effectiveTier.shortTitle} manually pinned"
        }
        val subject = if (route == DesktopRoute.LINUX_SUITE && linuxApp != null) linuxApp.title else route.title
        return when (effectiveTier) {
            IsolationTier.TIER_1_SANDBOX_ROOT ->
                "Auto-Protect L1 · $subject uses read-mostly sandbox shield"
            IsolationTier.TIER_2_TERMINAL_SHELL ->
                "Auto-Protect L2 · $subject isolated in shell environment"
            IsolationTier.TIER_3_DEV_WORKFLOW ->
                "Auto-Protect L3 · $subject isolated in dev workflow container"
            IsolationTier.TIER_4_PYTHON_STORAGE ->
                "Auto-Protect L4 · $subject isolated with persistent storage/media"
        }
    }
}
