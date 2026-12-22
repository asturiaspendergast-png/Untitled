package com.example.qaz.model

import androidx.annotation.DrawableRes
import com.example.qaz.core.BounceWallEdge
import com.example.qaz.core.BubblePhysicsState
import com.example.qaz.core.QazBubblePhysicsEngine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot

/**
 * Explicit Mobile Mode vs QAZ Desktop Mode contract (Roadmap 120, 121, 122, 129, 139).
 * QAZ Desktop Mode is an in-app desktop-style workspace rendered inside the Android QAZ app;
 * it does not replace Android's system home launcher and does not claim a kernel Linux desktop.
 */
enum class QazWorkspaceMode(
    val title: String,
    val description: String,
    val ordinaryIconsDraggable: Boolean,
    val mascotDraggableInApp: Boolean,
    val hasBottomWorkspaceBar: Boolean,
    val requestsSystemOverlayPermission: Boolean,
) {
    MOBILE_MODE(
        title = "Mobile Mode",
        description = "Touch-first Android navigation; ordinary application icons remain fixed in grid/list. Only the QAZ floating mascot may be dragged inside the app.",
        ordinaryIconsDraggable = false,
        mascotDraggableInApp = true,
        hasBottomWorkspaceBar = false,
        requestsSystemOverlayPermission = false,
    ),
    QAZ_DESKTOP_MODE(
        title = "QAZ Desktop Mode",
        description = "In-app desktop-style workspace inside Android with wallpaper canvas, draggable/snap-to-grid shortcuts, collapsible rails/panels, and one QAZ Workspace Bar.",
        ordinaryIconsDraggable = true,
        mascotDraggableInApp = true,
        hasBottomWorkspaceBar = true,
        requestsSystemOverlayPermission = false,
    );

    companion object {
        const val SCOPE_DISCLOSURE =
            "QAZ Desktop Mode is an in-app desktop-style workspace inside the QAZ Android application. " +
                "It does not replace the Android system launcher and does not independently turn Android into a Linux kernel desktop."

        fun fromUiLayoutMode(mode: UiLayoutMode, isWideViewport: Boolean): QazWorkspaceMode = when (mode) {
            UiLayoutMode.ANDROID_PORTRAIT -> MOBILE_MODE
            UiLayoutMode.LINUX_DESKTOP -> QAZ_DESKTOP_MODE
            UiLayoutMode.AUTO -> if (isWideViewport) QAZ_DESKTOP_MODE else MOBILE_MODE
        }
    }
}

/**
 * Three selectable desktop composition presets (Roadmap 132).
 * Selecting one preset applies a coherent composition and never stacks all panels at once.
 */
enum class QazDesktopLayoutPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val recommendedIconPack: QazIconPackId,
    val leftRailVisibleByDefault: Boolean,
    val compactLeftRail: Boolean,
    val rightStatusPanelVisibleByDefault: Boolean,
    val themePreviewCardVisible: Boolean,
    val largeIconGrid: Boolean,
) {
    NEON_CANVAS(
        id = "neon_canvas",
        title = "Preset A · Neon Canvas",
        subtitle = "Open wallpaper canvas, neon-outline circular glyphs, compact left shortcuts, and translucent bottom QAZ Workspace Bar.",
        recommendedIconPack = QazIconPackId.NEON_OUTLINE_GLYPH,
        leftRailVisibleByDefault = true,
        compactLeftRail = true,
        rightStatusPanelVisibleByDefault = false,
        themePreviewCardVisible = false,
        largeIconGrid = false,
    ),
    GLASS_MEDALLION(
        id = "glass_medallion",
        title = "Preset B · Glass Medallion",
        subtitle = "Glossy dimensional medallion badges, stronger left category rail, bottom QAZ Workspace Bar, and optional theme-preview card.",
        recommendedIconPack = QazIconPackId.NEBULA_GLASS_MEDALLION,
        leftRailVisibleByDefault = true,
        compactLeftRail = false,
        rightStatusPanelVisibleByDefault = false,
        themePreviewCardVisible = true,
        largeIconGrid = false,
    ),
    RESCUE_STATUS(
        id = "rescue_status",
        title = "Preset C · Rescue Status",
        subtitle = "Larger icon grid on the left, prominent QAZ wallpaper canvas, collapsible right-side system status & rescue-tools panel, and QAZ Workspace Bar.",
        recommendedIconPack = QazIconPackId.RESCUE_UTILITY,
        leftRailVisibleByDefault = false,
        compactLeftRail = false,
        rightStatusPanelVisibleByDefault = true,
        themePreviewCardVisible = false,
        largeIconGrid = true,
    );

    companion object {
        fun fromIdOrDefault(id: String?): QazDesktopLayoutPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
                ?: GLASS_MEDALLION
    }
}

/**
 * Four independent QAZ icon packs with identical semantic role mappings (Roadmap 133-138).
 */
enum class QazIconPackId(
    val packId: String,
    val title: String,
    val description: String,
    val primaryStrokeHex: Long,
    val secondaryAccentHex: Long,
    val rimGlowHex: Long,
    val isHighContrastDefault: Boolean,
) {
    NEON_OUTLINE_GLYPH(
        packId = "qaz_neon_outline_glyph",
        title = "Neon Outline Glyph Pack",
        description = "High-contrast line pictograms centered inside thin circular cyan/violet neon rings.",
        primaryStrokeHex = 0xFF2EE8FFL,
        secondaryAccentHex = 0xFFB85CFFL,
        rimGlowHex = 0xFF23D6FFL,
        isHighContrastDefault = true,
    ),
    NEBULA_GLASS_MEDALLION(
        packId = "qaz_nebula_glass_medallion",
        title = "Nebula Glass Medallion Pack",
        description = "Original QAZ convex glass and metallic coin medallions with controlled specular reflection.",
        primaryStrokeHex = 0xFF70D8FFL,
        secondaryAccentHex = 0xFFFF3DA5L,
        rimGlowHex = 0xFF38E8FFL,
        isHighContrastDefault = false,
    ),
    RESCUE_UTILITY(
        packId = "qaz_rescue_utility",
        title = "Rescue Utility Pack",
        description = "Function-first, high-contrast utility silhouettes with strong semantic colors and monochrome legibility.",
        primaryStrokeHex = 0xFF39E5B6L,
        secondaryAccentHex = 0xFFFFB648L,
        rimGlowHex = 0xFF39E5B6L,
        isHighContrastDefault = true,
    ),
    QAZ_SIGNATURE(
        packId = "qaz_signature_brand",
        title = "QAZ Signature Pack",
        description = "Original QAZ crest, floating mascot emblem, and signature gemstone identity marks.",
        primaryStrokeHex = 0xFFFF3DA5L,
        secondaryAccentHex = 0xFF23D6FFL,
        rimGlowHex = 0xFFFF3DA5L,
        isHighContrastDefault = false,
    );

    companion object {
        fun fromIdOrDefault(id: String?): QazIconPackId =
            entries.firstOrNull { it.packId.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
                ?: NEBULA_GLASS_MEDALLION
    }
}

data class QazIconRoleBinding(
    val semanticId: String,
    val accessibleLabel: String,
    val semanticColorHex: Long,
    @DrawableRes val drawableRes: Int,
    val monochromeGlyphCode: String,
)

data class QazIconPackManifest(
    val packId: String,
    val title: String,
    val version: String,
    val baseResolutionDp: Int,
    val supportsReducedGloss: Boolean,
    val supportsHighContrastVariant: Boolean,
    val creator: String,
    val license: String,
    val attribution: String,
    val roleBindings: Map<String, QazIconRoleBinding>,
)

data class QazIconPackValidationResult(
    val isValid: Boolean,
    val diagnostics: List<String>,
) {
    val summary: String
        get() = if (isValid) "Pack manifest valid (${diagnostics.size} errors)." else diagnostics.joinToString("; ")
}

object QazIconPackRegistry {
    val SEMANTIC_ROLE_IDS: List<String> = listOf(
        "home",
        "files",
        "terminal",
        "settings",
        "app_library",
        "system",
        "network",
        "media",
        "games",
        "help",
        "power",
        "rescue",
        "ai_lab",
        "developer",
        "devices",
        "diagnostics",
        "storage",
        "updates",
        "browser",
        "learning",
        "qaz_companion",
        "messenger",
        "android_apps",
    )

    private val ROLE_LABELS: Map<String, Pair<String, String>> = mapOf(
        "home" to ("Home Workspace" to "HM"),
        "files" to ("Files and Volumes" to "FL"),
        "terminal" to ("GEMSTONE Terminal" to ">_"),
        "settings" to ("Settings and Preferences" to "ST"),
        "app_library" to ("Applications Library" to "AP"),
        "system" to ("System and Isolation Tiers" to "SY"),
        "network" to ("Network and Connectivity" to "NW"),
        "media" to ("QAZ Media Hub" to "MD"),
        "games" to ("Games and Interactive Arena" to "GM"),
        "help" to ("Help and Reference" to "HP"),
        "power" to ("Power and Thermal Manager" to "PW"),
        "rescue" to ("Rescue and Recovery Tools" to "RS"),
        "ai_lab" to ("AI Model Foundry and Python Lab" to "AI"),
        "developer" to ("Developer Workbench" to "DV"),
        "devices" to ("Display and Hardware Devices" to "X1"),
        "diagnostics" to ("System Diagnostics Monitor" to "DG"),
        "storage" to ("Storage and Sparse Volumes" to "DS"),
        "updates" to ("Update and Preflight Center" to "UP"),
        "browser" to ("Web and Shortcuts" to "WB"),
        "learning" to ("Offline Learning Lessons" to "LN"),
        "qaz_companion" to ("QAZ Companion and Vera AI" to "QZ"),
        "messenger" to ("QAZ Messenger Channels" to "MS"),
        "android_apps" to ("Android Applications Place" to "AN"),
    )

    private val SEMANTIC_UTILITY_COLORS: Map<String, Long> = mapOf(
        "terminal" to 0xFF2EE8FFL,
        "files" to 0xFFFFB648L,
        "settings" to 0xFF4C8CFFL,
        "power" to 0xFFFF5E7EL,
        "rescue" to 0xFFFF6E54L,
        "system" to 0xFF39E5B6L,
        "network" to 0xFF38E8FFL,
        "media" to 0xFFFF3DA5L,
        "qaz_companion" to 0xFFB85CFFL,
    )

    fun accessibleLabelForRole(roleId: String): String =
        ROLE_LABELS[roleId]?.first ?: "QAZ Application ($roleId)"

    fun manifestFor(pack: QazIconPackId): QazIconPackManifest {
        val bindings = SEMANTIC_ROLE_IDS.associateWith { roleId ->
            val (label, glyphCode) = ROLE_LABELS[roleId] ?: ("QAZ Application ($roleId)" to "QZ")
            val semanticColor = when (pack) {
                QazIconPackId.RESCUE_UTILITY -> SEMANTIC_UTILITY_COLORS[roleId] ?: pack.primaryStrokeHex
                QazIconPackId.NEON_OUTLINE_GLYPH -> if (roleId in setOf("media", "qaz_companion", "games")) pack.secondaryAccentHex else pack.primaryStrokeHex
                QazIconPackId.NEBULA_GLASS_MEDALLION -> SEMANTIC_UTILITY_COLORS[roleId] ?: pack.primaryStrokeHex
                QazIconPackId.QAZ_SIGNATURE -> pack.primaryStrokeHex
            }
            QazIconRoleBinding(
                semanticId = roleId,
                accessibleLabel = label,
                semanticColorHex = semanticColor,
                drawableRes = QazIconCatalog.drawableForKey(roleId),
                monochromeGlyphCode = glyphCode,
            )
        }
        return QazIconPackManifest(
            packId = pack.packId,
            title = pack.title,
            version = "17.0.0",
            baseResolutionDp = 64,
            supportsReducedGloss = true,
            supportsHighContrastVariant = true,
            creator = "QAZ GEMSTONE Original Visual Identity Team",
            license = "QAZ Project Original Asset License (Bundled APK)",
            attribution = "Original QAZ artwork; documented in docs/ASSET_PROVENANCE_REGISTER.md",
            roleBindings = bindings,
        )
    }

    fun allBuiltInManifests(): List<QazIconPackManifest> =
        QazIconPackId.entries.map { manifestFor(it) }

    fun validateManifest(manifest: QazIconPackManifest): QazIconPackValidationResult {
        val errors = mutableListOf<String>()
        if (manifest.packId.isBlank()) errors += "Pack ID must not be blank"
        if (manifest.title.isBlank()) errors += "Pack title must not be blank"
        if (manifest.baseResolutionDp < 48) errors += "Pack baseResolutionDp (${manifest.baseResolutionDp}) must be >= 48dp for touch accessibility"
        if (manifest.creator.isBlank() || manifest.license.isBlank() || manifest.attribution.isBlank()) {
            errors += "Pack provenance (creator, license, attribution) must be non-blank"
        }
        if (!manifest.supportsReducedGloss || !manifest.supportsHighContrastVariant) {
            errors += "Pack must support reduced-gloss and high-contrast accessibility variants"
        }
        val missingRoles = SEMANTIC_ROLE_IDS.filter { it !in manifest.roleBindings }
        if (missingRoles.isNotEmpty()) {
            errors += "Pack is missing required semantic role IDs: ${missingRoles.joinToString(", ")}"
        }
        manifest.roleBindings.forEach { (roleId, binding) ->
            if (binding.accessibleLabel.isBlank()) {
                errors += "Role '$roleId' has a blank accessibleLabel"
            }
            if (binding.monochromeGlyphCode.isBlank()) {
                errors += "Role '$roleId' has a blank monochromeGlyphCode"
            }
        }
        return QazIconPackValidationResult(isValid = errors.isEmpty(), diagnostics = errors)
    }
}

/**
 * Configurable Left Quick-Launch Rail category model & persistence helper (Roadmap 125).
 */
data class QazDesktopRailItem(
    val categoryId: String,
    val shortLabel: String,
    val semanticIconId: String,
    val targetRoute: DesktopRoute,
    val pinned: Boolean = true,
    val visible: Boolean = true,
)

data class QazDesktopRailConfig(
    val railVisible: Boolean = true,
    val railCollapsed: Boolean = false,
    val items: List<QazDesktopRailItem> = defaultItems(),
) {
    fun visibleItems(): List<QazDesktopRailItem> = items.filter { it.visible }

    fun toggleCategoryVisible(categoryId: String): QazDesktopRailConfig =
        copy(items = items.map { if (it.categoryId == categoryId) it.copy(visible = !it.visible) else it })

    fun toggleCategoryPinned(categoryId: String): QazDesktopRailConfig =
        copy(items = items.map { if (it.categoryId == categoryId) it.copy(pinned = !it.pinned) else it })

    fun moveCategory(categoryId: String, delta: Int): QazDesktopRailConfig {
        val idx = items.indexOfFirst { it.categoryId == categoryId }
        if (idx < 0) return this
        val targetIdx = (idx + delta).coerceIn(0, items.lastIndex)
        if (targetIdx == idx) return this
        val mutable = items.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(targetIdx, item)
        return copy(items = mutable)
    }

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("railVisible", railVisible)
        root.put("railCollapsed", railCollapsed)
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.categoryId)
                    put("pinned", item.pinned)
                    put("visible", item.visible)
                }
            )
        }
        root.put("items", arr)
        return root.toString()
    }

    companion object {
        fun defaultItems(): List<QazDesktopRailItem> = listOf(
            QazDesktopRailItem("home", "Home", "home", DesktopRoute.DESKTOP),
            QazDesktopRailItem("files", "Files", "files", DesktopRoute.FILES),
            QazDesktopRailItem("terminal", "Terminal", "terminal", DesktopRoute.TERMINAL),
            QazDesktopRailItem("settings", "Settings", "settings", DesktopRoute.SETTINGS),
            QazDesktopRailItem("applications", "Apps", "app_library", DesktopRoute.PACKAGE_MANAGER),
            QazDesktopRailItem("system_tools", "System", "system", DesktopRoute.LINUX_SUITE),
            QazDesktopRailItem("network", "Network", "network", DesktopRoute.MESSENGER),
            QazDesktopRailItem("media", "Media", "media", DesktopRoute.MEDIA_PLAYER),
            QazDesktopRailItem("games", "Arena", "games", DesktopRoute.QAZ_COMPANION),
            QazDesktopRailItem("help", "Help", "help", DesktopRoute.SYSTEM_VOLUMES),
            QazDesktopRailItem("power", "Power", "power", DesktopRoute.POWER_MANAGER),
        )

        fun fromJsonOrDefault(rawJson: String?): QazDesktopRailConfig {
            val trimmed = rawJson?.trim().orEmpty()
            if (trimmed.isEmpty()) return QazDesktopRailConfig()
            return runCatching {
                val root = JSONObject(trimmed)
                val visible = root.optBoolean("railVisible", true)
                val collapsed = root.optBoolean("railCollapsed", false)
                val defaultsById = defaultItems().associateBy { it.categoryId }
                val arr = root.optJSONArray("items")
                val restored = mutableListOf<QazDesktopRailItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        val base = defaultsById[id] ?: continue
                        restored += base.copy(
                            pinned = obj.optBoolean("pinned", base.pinned),
                            visible = obj.optBoolean("visible", base.visible),
                        )
                    }
                }
                val restoredIds = restored.map { it.categoryId }.toSet()
                val merged = restored + defaultItems().filter { it.categoryId !in restoredIds }
                QazDesktopRailConfig(railVisible = visible, railCollapsed = collapsed, items = merged)
            }.getOrDefault(QazDesktopRailConfig())
        }
    }
}

/**
 * QAZ Workspace Bar item model distinguishing pinned shortcuts from active in-app QAZ screens/windows (Roadmap 127, 128).
 */
data class QazWorkspaceBarEntry(
    val route: DesktopRoute,
    val label: String,
    val semanticIconId: String,
    val isPinned: Boolean,
    val isActiveDestination: Boolean,
    val openWindowIds: List<String>,
)

/**
 * QAZ Floating Mascot Controller & Damped Bounce Physics Contract (Roadmap 139-143).
 */
enum class QazFloatingMascotGesture {
    TAP_OPEN_COMPANION,
    DRAG_MOVE,
    LONG_PRESS_CUSTOMIZE,
    DOUBLE_TAP_FLOURISH,
}

data class QazFloatingMascotConfig(
    val locked: Boolean = false,
    val wallDamping: Float = 0.68f,
    val doubleTapFlourishEnabled: Boolean = true,
    val soundFeedbackEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val reduceMotionActive: Boolean = false,
    val batterySaverActive: Boolean = false,
) {
    val effectiveDamping: Float
        get() = wallDamping.coerceIn(0.40f, 0.85f)

    val allowsReleaseInertia: Boolean
        get() = !locked && !reduceMotionActive && !batterySaverActive
}

object QazFloatingMascotController {
    const val REST_SPEED_THRESHOLD_PX_PER_SEC = 55f
    const val MAX_RELEASE_SPEED_PX_PER_SEC = 2100f

    /**
     * Resolves gesture priority so double-tap flourish never double-triggers tap-to-open (Roadmap 141).
     */
    fun resolveGesture(
        isDragExceededSlop: Boolean,
        isLongPress: Boolean,
        isDoubleTap: Boolean,
        config: QazFloatingMascotConfig,
    ): QazFloatingMascotGesture = when {
        isDragExceededSlop && !config.locked -> QazFloatingMascotGesture.DRAG_MOVE
        isLongPress -> QazFloatingMascotGesture.LONG_PRESS_CUSTOMIZE
        isDoubleTap && config.doubleTapFlourishEnabled && !config.reduceMotionActive -> QazFloatingMascotGesture.DOUBLE_TAP_FLOURISH
        else -> QazFloatingMascotGesture.TAP_OPEN_COMPANION
    }

    fun shouldPlaySoundFeedback(
        config: QazFloatingMascotConfig,
        appAudioEnabled: Boolean,
        quietModeEnabled: Boolean,
    ): Boolean = config.soundFeedbackEnabled && appAudioEnabled && !quietModeEnabled

    fun shouldPlayHapticFeedback(
        config: QazFloatingMascotConfig,
        appHapticsEnabled: Boolean,
        quietModeEnabled: Boolean,
    ): Boolean = config.hapticFeedbackEnabled && appHapticsEnabled && !quietModeEnabled

    fun clampToSafeBounds(
        xPx: Float,
        yPx: Float,
        boundsWidthPx: Float,
        boundsHeightPx: Float,
        bubbleSizePx: Float,
        safeMarginPx: Float,
    ): Pair<Float, Float> {
        val minX = safeMarginPx.coerceAtLeast(0f)
        val minY = safeMarginPx.coerceAtLeast(0f)
        val maxX = (boundsWidthPx - bubbleSizePx - safeMarginPx).coerceAtLeast(minX)
        val maxY = (boundsHeightPx - bubbleSizePx - safeMarginPx).coerceAtLeast(minY)
        return xPx.coerceIn(minX, maxX) to yPx.coerceIn(minY, maxY)
    }

    /**
     * Applies release velocity with Reduced Motion / Battery Saver awareness (Roadmap 140, 141, 143).
     * When Reduce Motion or Battery Saver is active, release inertia is suppressed and the bubble
     * settles immediately at its safe clamped position.
     */
    fun onDragRelease(
        currentState: BubblePhysicsState,
        releaseVxPxPerSec: Float,
        releaseVyPxPerSec: Float,
        boundsWidthPx: Float,
        boundsHeightPx: Float,
        bubbleSizePx: Float,
        safeMarginPx: Float,
        config: QazFloatingMascotConfig,
    ): BubblePhysicsState {
        val (clampedX, clampedY) = clampToSafeBounds(
            xPx = currentState.xPx,
            yPx = currentState.yPx,
            boundsWidthPx = boundsWidthPx,
            boundsHeightPx = boundsHeightPx,
            bubbleSizePx = bubbleSizePx,
            safeMarginPx = safeMarginPx,
        )
        if (!config.allowsReleaseInertia) {
            return currentState.copy(
                xPx = clampedX,
                yPx = clampedY,
                vxPxPerSec = 0f,
                vyPxPerSec = 0f,
                isMoving = false,
                lastBounceEdge = BounceWallEdge.NONE,
            )
        }
        val speed = hypot(releaseVxPxPerSec.toDouble(), releaseVyPxPerSec.toDouble()).toFloat()
        if (speed < 220f) {
            return currentState.copy(
                xPx = clampedX,
                yPx = clampedY,
                vxPxPerSec = 0f,
                vyPxPerSec = 0f,
                isMoving = false,
                lastBounceEdge = BounceWallEdge.NONE,
            )
        }
        return currentState.copy(
            xPx = clampedX,
            yPx = clampedY,
            vxPxPerSec = releaseVxPxPerSec.coerceIn(-MAX_RELEASE_SPEED_PX_PER_SEC, MAX_RELEASE_SPEED_PX_PER_SEC),
            vyPxPerSec = releaseVyPxPerSec.coerceIn(-MAX_RELEASE_SPEED_PX_PER_SEC, MAX_RELEASE_SPEED_PX_PER_SEC),
            isMoving = true,
        )
    }

    /**
     * Advances damped wall-bounce physics one frame and stops animation once kinetic energy
     * drops below REST_SPEED_THRESHOLD_PX_PER_SEC (Roadmap 140, 143).
     */
    fun stepDampedBounce(
        state: BubblePhysicsState,
        dtSec: Float,
        boundsWidthPx: Float,
        boundsHeightPx: Float,
        bubbleSizePx: Float,
        safeMarginPx: Float,
        config: QazFloatingMascotConfig,
        restitutionOverride: Float? = null,
        dragPerSecOverride: Float? = null,
        minimumCruiseSpeedPx: Float = 0f,
    ): BubblePhysicsState {
        if (!config.allowsReleaseInertia || !state.isMoving) {
            val (cx, cy) = clampToSafeBounds(state.xPx, state.yPx, boundsWidthPx, boundsHeightPx, bubbleSizePx, safeMarginPx)
            return state.copy(xPx = cx, yPx = cy, vxPxPerSec = 0f, vyPxPerSec = 0f, isMoving = false, lastBounceEdge = BounceWallEdge.NONE)
        }
        val next = QazBubblePhysicsEngine.stepBouncePhysics(
            state = state,
            dtSec = dtSec,
            boundsWidthPx = boundsWidthPx,
            boundsHeightPx = boundsHeightPx,
            bubbleSizePx = bubbleSizePx,
            edgeMarginPx = safeMarginPx,
            perpetualScreensaver = false,
            restitution = restitutionOverride ?: 0.88f,
            dragPerSec = dragPerSecOverride ?: 0.52f,
        )
        var dampedVx = if (restitutionOverride == null && (next.lastBounceEdge == BounceWallEdge.LEFT || next.lastBounceEdge == BounceWallEdge.RIGHT)) {
            next.vxPxPerSec * (config.effectiveDamping / 0.80f)
        } else next.vxPxPerSec
        var dampedVy = if (restitutionOverride == null && (next.lastBounceEdge == BounceWallEdge.TOP || next.lastBounceEdge == BounceWallEdge.BOTTOM)) {
            next.vyPxPerSec * (config.effectiveDamping / 0.80f)
        } else next.vyPxPerSec
        var speed = hypot(dampedVx.toDouble(), dampedVy.toDouble()).toFloat()
        if (minimumCruiseSpeedPx > 0f && speed > 0.1f && speed < minimumCruiseSpeedPx) {
            val boost = minimumCruiseSpeedPx / speed
            dampedVx *= boost
            dampedVy *= boost
            speed = minimumCruiseSpeedPx
        }
        return if (speed <= REST_SPEED_THRESHOLD_PX_PER_SEC) {
            next.copy(vxPxPerSec = 0f, vyPxPerSec = 0f, isMoving = false)
        } else {
            next.copy(vxPxPerSec = dampedVx, vyPxPerSec = dampedVy, isMoving = true)
        }
    }
}
