package com.example.qaz.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.QazDynamicCoinIconGenerator
import com.example.qaz.model.QazSemanticPaletteMap
import com.example.qaz.motion.MotionEventId
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.qaz.theme.QazThemePackageManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazViolet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Borderless PS Vita-inspired holographic metallic coin icon (zero square tile backdrop).
 * Performance & interaction design:
 * - ZERO continuous idle animations (no infinite frame redraws starving desktop startup).
 * - Animates ONLY on user interaction:
 *   - Single tap: 360-deg spin + holographic specular sheen sweep + coin SFX + open.
 *   - Double tap: 720-deg spin + coin SFX + open in floating window (when provided).
 *   - Long press: tactile scale pulse + App Options menu (Open, Float, Regenerate Coin, Pin/Unpin, Trash).
 * - Supports procedural `dyn:<seed>:<monogram>:<palette>:<variant>` custom/downloaded app badges.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QazCoinIcon(
    label: String,
    iconKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeColor: Color = QazCyan,
    coinSize: Dp = 64.dp,
    testTag: String? = null,
    subtitle: String? = null,
    onCoinSound: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onOpenFloating: (() -> Unit)? = null,
    onRegenerateStyle: (() -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onRemoveApp: (() -> Unit)? = null,
    isPinned: Boolean = true,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
    isDockPinned: Boolean = false,
    onToggleDockPin: (() -> Unit)? = null,
    onMoveToFolder: (() -> Unit)? = null,
    materialPreset: GlassMaterialPreset = GlassMaterialPreset.HOLO_PRISM,
    contrastMode: GlassContrastMode = GlassContrastMode.STANDARD,
    themeId: String = QazThemePackageManager.CORE_FALLBACK_THEME_ID,
    iconPackId: com.example.qaz.model.QazIconPackId = com.example.qaz.model.QazIconPackId.NEBULA_GLASS_MEDALLION,
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    revealIndex: Int = 0,
    revealActive: Boolean = false,
    revealNonce: Int = 0,
    isDragging: Boolean = false,
    dropSettledToken: Int = 0,
    onDoubleTapSound: (() -> Unit)? = null,
    onHapticTap: (() -> Unit)? = null,
    onMotionBegin: ((MotionEventId) -> Unit)? = null,
    onMotionComplete: ((MotionEventId, Long) -> Unit)? = null,
    onMotionCancel: ((MotionEventId) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    var isFocused by remember { mutableStateOf(false) }

    val revealAlpha = remember { Animatable(1f) }
    val revealScale = remember { Animatable(1f) }
    val rimShiftAnim = remember { Animatable(0f) }
    val spinAnim = remember { Animatable(0f) }
    val sheenAnim = remember { Animatable(-1f) }
    val pulseAnim = remember { Animatable(1f) }
    val reducedOpacityAnim = remember { Animatable(1f) }
    var sheenReverse by remember { mutableStateOf(false) }
    var appOptionsExpanded by remember { mutableStateOf(false) }

    // Distinct drag lift profile (Roadmap 168) + spring settle on drop (Roadmap 169)
    val dragLiftScale by animateFloatAsState(
        targetValue = if (isDragging) 1.09f else 1f,
        animationSpec = if (motionPolicy.isMotionOff) tween(0) else spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "coinDragLift",
    )

    LaunchedEffect(dropSettledToken) {
        if (dropSettledToken > 0 && !motionPolicy.isMotionOff) {
            onMotionBegin?.invoke(MotionEventId.BUBBLE_DRAG_SETTLE)
            val start = System.currentTimeMillis()
            try {
                pulseAnim.snapTo(1.07f)
                pulseAnim.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow))
                onMotionComplete?.invoke(MotionEventId.BUBBLE_DRAG_SETTLE, System.currentTimeMillis() - start)
            } catch (ce: CancellationException) {
                onMotionCancel?.invoke(MotionEventId.BUBBLE_DRAG_SETTLE)
                throw ce
            }
        }
    }

    // Stage A: One-time Load Reveal (bounded stagger + fade/scale + broad specular sweep + brief rim shift -> static rest) (Roadmap 151-158, 198-200)
    LaunchedEffect(revealActive, revealNonce, motionPolicy.allowLoadReveal) {
        if (!revealActive) {
            revealAlpha.snapTo(1f)
            revealScale.snapTo(1f)
            rimShiftAnim.snapTo(0f)
            return@LaunchedEffect
        }
        if (!motionPolicy.allowLoadReveal) {
            revealAlpha.snapTo(1f)
            revealScale.snapTo(1f)
            rimShiftAnim.snapTo(0f)
            return@LaunchedEffect
        }
        val start = System.currentTimeMillis()
        onMotionBegin?.invoke(MotionEventId.DESKTOP_LOAD_REVEAL)
        try {
            sheenReverse = false
            revealAlpha.snapTo(0.18f)
            revealScale.snapTo(if (motionPolicy.isReducedMotion) 0.96f else 0.84f)
            val delayMs = motionPolicy.revealDelayMs(revealIndex)
            if (delayMs > 0) delay(delayMs.toLong())
            val dur = motionPolicy.scaledDurationMs(260)
            launch { revealAlpha.animateTo(1f, tween(dur, easing = FastOutSlowInEasing)) }
            launch { revealScale.animateTo(1f, tween(dur, easing = FastOutSlowInEasing)) }
            if (!motionPolicy.isReducedMotion) {
                launch {
                    rimShiftAnim.snapTo(0.85f)
                    rimShiftAnim.animateTo(0f, tween(motionPolicy.scaledDurationMs(320), easing = FastOutSlowInEasing))
                }
                sheenAnim.snapTo(-0.35f)
                sheenAnim.animateTo(1.38f, tween(motionPolicy.scaledDurationMs(340), easing = FastOutSlowInEasing))
                sheenAnim.snapTo(-1f)
            } else {
                delay(dur.toLong())
            }
            onMotionComplete?.invoke(MotionEventId.DESKTOP_LOAD_REVEAL, System.currentTimeMillis() - start)
        } catch (ce: CancellationException) {
            revealAlpha.snapTo(1f)
            revealScale.snapTo(1f)
            rimShiftAnim.snapTo(0f)
            sheenAnim.snapTo(-1f)
            onMotionCancel?.invoke(MotionEventId.DESKTOP_LOAD_REVEAL)
            throw ce
        }
    }

    val dynSpec = remember(iconKey) { QazDynamicCoinIconGenerator.parseOrNull(iconKey) }
    val palette = remember(iconKey, materialPreset, iconPackId) {
        when {
            dynSpec != null -> dynSpec.primaryColor to dynSpec.secondaryColor
            iconPackId == com.example.qaz.model.QazIconPackId.NEON_OUTLINE_GLYPH ->
                Color(iconPackId.primaryStrokeHex) to Color(iconPackId.secondaryAccentHex)
            iconPackId == com.example.qaz.model.QazIconPackId.QAZ_SIGNATURE ->
                Color(iconPackId.primaryStrokeHex) to Color(iconPackId.secondaryAccentHex)
            iconPackId == com.example.qaz.model.QazIconPackId.RESCUE_UTILITY ->
                Color(iconPackId.primaryStrokeHex) to Color(iconPackId.secondaryAccentHex)
            materialPreset == GlassMaterialPreset.AMBER_SIGNAL ->
                Color(materialPreset.primaryHex) to Color(materialPreset.secondaryHex)
            else -> {
                val sem = QazSemanticPaletteMap.paletteFor(iconKey)
                sem.primary to sem.secondary
            }
        }
    }
    val effectiveContrastMode = remember(contrastMode, iconPackId) {
        if (iconPackId.isHighContrastDefault && contrastMode == GlassContrastMode.STANDARD) {
            GlassContrastMode.HIGH_CONTRAST_LOW_GLOW
        } else {
            contrastMode
        }
    }

    val hasLongPressMenu = onOpenFloating != null || onRegenerateStyle != null || onTogglePin != null ||
        onRemoveApp != null || onMoveLeft != null || onMoveRight != null ||
        onToggleDockPin != null || onMoveToFolder != null

    // Stage B: User-triggered Interaction Response distinct from Stage A (Roadmap 159-162, 171)
    fun triggerInteractionMotion(spinTurns: Float, eventId: MotionEventId) {
        if (motionPolicy.isMotionOff) {
            onMotionBegin?.invoke(eventId)
            onMotionComplete?.invoke(eventId, 0L)
            return
        }
        scope.launch {
            onMotionBegin?.invoke(eventId)
            val start = System.currentTimeMillis()
            try {
                if (motionPolicy.isReducedMotion) {
                    // Reduced-motion mode replaces rotations with crisp opacity & highlight pulse (Roadmap 171)
                    reducedOpacityAnim.snapTo(0.72f)
                    reducedOpacityAnim.animateTo(1f, tween(motionPolicy.scaledDurationMs(180)))
                } else {
                    sheenReverse = true
                    // Short tactile compression -> rebound before reverse secondary sheen & controlled 360° spin (160-162)
                    pulseAnim.animateTo(0.89f, tween(motionPolicy.scaledDurationMs(65), easing = FastOutSlowInEasing))
                    launch {
                        pulseAnim.animateTo(1.04f, tween(motionPolicy.scaledDurationMs(95), easing = FastOutSlowInEasing))
                        pulseAnim.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
                    }
                    launch {
                        spinAnim.animateTo(
                            spinAnim.value + (360f * spinTurns),
                            tween(motionPolicy.scaledDurationMs((420 * spinTurns.coerceAtMost(1.45f)).toInt()), easing = FastOutSlowInEasing),
                        )
                    }
                    sheenAnim.snapTo(-0.35f)
                    sheenAnim.animateTo(1.38f, tween(motionPolicy.scaledDurationMs(440), easing = FastOutSlowInEasing))
                    sheenAnim.snapTo(-1f)
                }
                onMotionComplete?.invoke(eventId, System.currentTimeMillis() - start)
            } catch (ce: CancellationException) {
                pulseAnim.snapTo(1f)
                reducedOpacityAnim.snapTo(1f)
                sheenAnim.snapTo(-1f)
                onMotionCancel?.invoke(eventId)
                throw ce
            }
        }
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .sizeIn(minWidth = 72.dp, minHeight = 84.dp)
                .hoverable(interactionSource)
                .onFocusChanged { focusState ->
                    val nowFocused = focusState.isFocused
                    if (nowFocused && !isFocused) {
                        onMotionBegin?.invoke(MotionEventId.BUBBLE_FOCUS_HIGHLIGHT)
                        onMotionComplete?.invoke(MotionEventId.BUBBLE_FOCUS_HIGHLIGHT, 0L)
                    }
                    isFocused = nowFocused
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        triggerInteractionMotion(spinTurns = 1f, eventId = MotionEventId.BUBBLE_SINGLE_TAP)
                        onHapticTap?.invoke()
                        onCoinSound?.invoke()
                        onClick()
                    },
                    onDoubleClick = onDoubleClick?.let { dbl ->
                        {
                            triggerInteractionMotion(spinTurns = 2f, eventId = MotionEventId.BUBBLE_DOUBLE_TAP)
                            onHapticTap?.invoke()
                            (onDoubleTapSound ?: onCoinSound)?.invoke()
                            dbl()
                        }
                    },
                    onLongClick = {
                        if (!motionPolicy.isMotionOff) {
                            scope.launch {
                                onMotionBegin?.invoke(MotionEventId.BUBBLE_LONG_PRESS)
                                val start = System.currentTimeMillis()
                                pulseAnim.animateTo(1.08f, tween(motionPolicy.scaledDurationMs(120)))
                                pulseAnim.animateTo(1.0f, tween(motionPolicy.scaledDurationMs(140)))
                                onMotionComplete?.invoke(MotionEventId.BUBBLE_LONG_PRESS, System.currentTimeMillis() - start)
                            }
                        }
                        onHapticTap?.invoke()
                        onCoinSound?.invoke()
                        if (hasLongPressMenu) {
                            appOptionsExpanded = true
                        }
                    },
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .let { if (testTag != null) it.testTag(testTag) else it },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(coinSize)
                    .graphicsLayer {
                        val totalScale = revealScale.value * pulseAnim.value * dragLiftScale
                        alpha = (revealAlpha.value * reducedOpacityAnim.value).coerceIn(0f, 1f)
                        rotationY = if (motionPolicy.isReducedMotion) 0f else spinAnim.value
                        scaleX = totalScale
                        scaleY = totalScale
                        // Higher cameraDistance limits perspective distortion so glyph stays crisp mid-spin (Roadmap 162)
                        cameraDistance = 16f * density
                    },
                contentAlignment = Alignment.Center,
            ) {
                QazNebulaGlassSphere(
                    size = coinSize,
                    materialPreset = materialPreset,
                    contrastMode = effectiveContrastMode,
                    primaryAccent = palette.first,
                    secondaryAccent = palette.second,
                    isHighlighted = isHovered || isFocused || isDragging,
                    sheenPhase = sheenAnim.value,
                    rimRefractionShift = rimShiftAnim.value,
                    sheenReverse = sheenReverse,
                    modifier = Modifier.fillMaxSize(),
                ) { innerDiameter ->
                    when {
                        iconKey == "qaz_companion" -> {
                            Image(
                                painter = painterResource(id = R.drawable.qaz_companion_avatar),
                                contentDescription = "$label bubble",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(innerDiameter)
                                    .clip(CircleShape),
                            )
                        }
                        dynSpec != null -> {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawDynamicCoinCrest(
                                    variant = dynSpec.patternVariant,
                                    w = size.width,
                                    h = size.height,
                                    c = Offset(size.width / 2f, size.height / 2f),
                                    r = minOf(size.width, size.height) * 0.48f,
                                    primary = palette.first,
                                    secondary = palette.second,
                                )
                            }
                            Text(
                                text = dynSpec.monogram,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 16.sp,
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                        }
                        effectiveContrastMode == GlassContrastMode.REDUCED_DETAIL ||
                            iconPackId == com.example.qaz.model.QazIconPackId.NEON_OUTLINE_GLYPH -> {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCoinGlyph(
                                    iconKey = iconKey,
                                    w = size.width,
                                    h = size.height,
                                    c = Offset(size.width / 2f, size.height / 2f),
                                    accent = Color.White,
                                    secondary = palette.first,
                                )
                            }
                        }
                        else -> {
                            QazLayeredInnerMedallion(
                                iconKey = iconKey,
                                themeId = themeId,
                                contrastMode = effectiveContrastMode,
                                diameter = innerDiameter,
                                contentDescription = "$label bubble",
                            )
                        }
                    }
                }

                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = Color(0xE60B1024),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(1.dp),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF3F6FF),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 92.dp),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.first.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 92.dp),
                )
            }
        }

        if (hasLongPressMenu) {
            DropdownMenu(
                expanded = appOptionsExpanded,
                onDismissRequest = { appOptionsExpanded = false },
                containerColor = QazSurfaceElevated,
                modifier = Modifier.let {
                    if (testTag != null) it.testTag("${testTag}_options_menu") else it
                },
            ) {
                DropdownMenuItem(
                    text = { Text("Open $label") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = QazCyan) },
                    onClick = {
                        appOptionsExpanded = false
                        triggerInteractionMotion(spinTurns = 1f, eventId = MotionEventId.BUBBLE_SINGLE_TAP)
                        onClick()
                    },
                    modifier = Modifier.testTag("coin_opt_open_$label"),
                )
                if (onOpenFloating != null) {
                    DropdownMenuItem(
                        text = { Text("Open Floating Window (2x Tap)") },
                        leadingIcon = { Icon(Icons.Default.WebAsset, contentDescription = null, tint = QazEmerald) },
                        onClick = {
                            appOptionsExpanded = false
                            triggerInteractionMotion(spinTurns = 2f, eventId = MotionEventId.BUBBLE_DOUBLE_TAP)
                            onOpenFloating()
                        },
                        modifier = Modifier.testTag("coin_opt_float_$label"),
                    )
                }
                if (onRegenerateStyle != null) {
                    DropdownMenuItem(
                        text = { Text("Regenerate Coin Style") },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = QazAmber) },
                        onClick = {
                            appOptionsExpanded = false
                            triggerInteractionMotion(spinTurns = 1f, eventId = MotionEventId.BUBBLE_SINGLE_TAP)
                            onRegenerateStyle()
                        },
                        modifier = Modifier.testTag("coin_opt_regen_$label"),
                    )
                }
                if (onTogglePin != null) {
                    DropdownMenuItem(
                        text = { Text(if (isPinned) "Unpin from Desktop" else "Pin to Desktop") },
                        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null, tint = QazViolet) },
                        onClick = {
                            appOptionsExpanded = false
                            onTogglePin()
                        },
                        modifier = Modifier.testTag("coin_opt_pin_$label"),
                    )
                }
                if (onToggleDockPin != null) {
                    DropdownMenuItem(
                        text = { Text(if (isDockPinned) "Unpin from Dock" else "Pin to Dock") },
                        leadingIcon = { Icon(Icons.Default.Anchor, contentDescription = null, tint = QazMagenta) },
                        onClick = {
                            appOptionsExpanded = false
                            onToggleDockPin()
                        },
                        modifier = Modifier.testTag("coin_opt_dock_$label"),
                    )
                }
                if (onMoveToFolder != null) {
                    DropdownMenuItem(
                        text = { Text("Add to Folder...") },
                        leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, tint = QazEmerald) },
                        onClick = {
                            appOptionsExpanded = false
                            onMoveToFolder()
                        },
                        modifier = Modifier.testTag("coin_opt_folder_$label"),
                    )
                }
                if (onMoveLeft != null) {
                    DropdownMenuItem(
                        text = { Text("Move Earlier") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = QazCyan) },
                        onClick = {
                            appOptionsExpanded = false
                            onMoveLeft()
                        },
                        modifier = Modifier.testTag("coin_opt_move_left_$label"),
                    )
                }
                if (onMoveRight != null) {
                    DropdownMenuItem(
                        text = { Text("Move Later") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = QazCyan) },
                        onClick = {
                            appOptionsExpanded = false
                            onMoveRight()
                        },
                        modifier = Modifier.testTag("coin_opt_move_right_$label"),
                    )
                }
                if (onRemoveApp != null) {
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Move to Trash", color = QazCoral) },
                        leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = QazCoral) },
                        onClick = {
                            appOptionsExpanded = false
                            onRemoveApp()
                        },
                        modifier = Modifier.testTag("coin_opt_trash_$label"),
                    )
                }
            }
        }
    }
}

@Composable
private fun QazCoinDiscCanvas(
    iconKey: String,
    primary: Color,
    secondary: Color,
    sheenPhase: Float,
    drawGlyph: Boolean,
    dynamicVariant: Int?,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val r = minOf(w, h) * 0.47f

        // Subtle neon bezel outer glow + ambient coin drop shadow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.28f), secondary.copy(alpha = 0.10f), Color.Transparent),
                center = c,
                radius = r * 1.18f,
            ),
            radius = r * 1.18f,
            center = c,
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.44f),
            radius = r * 1.03f,
            center = Offset(c.x, c.y + h * 0.04f),
        )

        if (drawGlyph) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.68f),
                        secondary.copy(alpha = 0.40f),
                        Color(0xFF090F22),
                    ),
                    center = Offset(w * 0.34f, h * 0.28f),
                    radius = r * 1.45f,
                ),
                radius = r,
                center = c,
            )
        }

        // Brushed metallic silver-cyan outer Vita bezel ring
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFFE6F4FF),
                    primary,
                    Color(0xFF3E4B68),
                    secondary,
                    Color(0xFFE6F4FF),
                ),
                center = c,
            ),
            radius = r,
            center = c,
            style = Stroke(width = (w * 0.068f).coerceAtLeast(2.5f)),
        )

        // Fine inner holographic ring + crisp glass rim glint
        drawCircle(
            color = primary.copy(alpha = 0.78f),
            radius = r * 0.86f,
            center = c,
            style = Stroke(width = 1.6f),
        )
        drawArc(
            color = Color.White.copy(alpha = 0.45f),
            startAngle = 210f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.92f, c.y - r * 0.92f),
            size = Size(r * 1.84f, r * 1.84f),
            style = Stroke(width = 1.4f, cap = StrokeCap.Round),
        )

        if (drawGlyph) {
            if (dynamicVariant != null) {
                drawDynamicCoinCrest(dynamicVariant, w, h, c, r, primary, secondary)
            } else {
                drawCoinGlyph(iconKey = iconKey, w = w, h = h, c = c, accent = Color.White, secondary = primary)
            }
        }

        // Top glossy Vita glass dome crescent
        drawArc(
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                startY = h * 0.08f,
                endY = h * 0.50f,
            ),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = true,
            topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.82f),
            size = Size(r * 1.56f, r * 0.95f),
        )

        // Interaction-triggered holographic specular sweep (at rest when off-disc)
        if (sheenPhase in -0.4f..1.4f) {
            val sx = sheenPhase * w
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.34f),
                        primary.copy(alpha = 0.28f),
                        Color.Transparent,
                    ),
                    start = Offset(sx - w * 0.25f, 0f),
                    end = Offset(sx + w * 0.25f, h),
                ),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = true,
                topLeft = Offset(c.x - r * 0.88f, c.y - r * 0.88f),
                size = Size(r * 1.76f, r * 1.76f),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDynamicCoinCrest(
    variant: Int,
    w: Float,
    h: Float,
    c: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
) {
    val ringAlpha = 0.45f
    when (variant % 4) {
        0 -> {
            // Faceted octagon crest behind monogram
            val oct = Path().apply {
                for (k in 0 until 8) {
                    val a = (k / 8.0) * 2.0 * PI
                    val pt = Offset(c.x + (r * 0.68f * cos(a)).toFloat(), c.y + (r * 0.68f * sin(a)).toFloat())
                    if (k == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
                close()
            }
            drawPath(oct, color = primary.copy(alpha = ringAlpha), style = Stroke(width = 2.2f))
        }
        1 -> {
            // Orbital twin rings
            drawOval(secondary.copy(alpha = ringAlpha), Offset(w * 0.20f, h * 0.33f), Size(w * 0.60f, h * 0.34f), style = Stroke(width = 2.0f))
            drawOval(primary.copy(alpha = ringAlpha), Offset(w * 0.33f, h * 0.20f), Size(w * 0.34f, h * 0.60f), style = Stroke(width = 2.0f))
        }
        2 -> {
            // Cyber crosshair ticks
            drawCircle(secondary.copy(alpha = ringAlpha), radius = r * 0.62f, center = c, style = Stroke(width = 1.8f))
            drawLine(primary.copy(alpha = 0.6f), Offset(c.x, h * 0.18f), Offset(c.x, h * 0.28f), 2.5f)
            drawLine(primary.copy(alpha = 0.6f), Offset(c.x, h * 0.72f), Offset(c.x, h * 0.82f), 2.5f)
            drawLine(primary.copy(alpha = 0.6f), Offset(w * 0.18f, c.y), Offset(w * 0.28f, c.y), 2.5f)
            drawLine(primary.copy(alpha = 0.6f), Offset(w * 0.72f, c.y), Offset(w * 0.82f, c.y), 2.5f)
        }
        else -> {
            // Diamond frame
            val dia = Path().apply {
                moveTo(c.x, h * 0.22f)
                lineTo(w * 0.78f, c.y)
                lineTo(c.x, h * 0.78f)
                lineTo(w * 0.22f, c.y)
                close()
            }
            drawPath(dia, color = secondary.copy(alpha = ringAlpha), style = Stroke(width = 2.2f))
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCoinGlyph(
    iconKey: String,
    w: Float,
    h: Float,
    c: Offset,
    accent: Color,
    secondary: Color,
) {
    val strokeW = (w * 0.058f).coerceAtLeast(2.0f)
    when (iconKey) {
        "terminal", "developer" -> {
            drawRoundRect(
                color = secondary.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.26f, h * 0.30f),
                size = Size(w * 0.48f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                style = Stroke(width = strokeW * 0.85f),
            )
            val p = Path().apply {
                moveTo(w * 0.34f, h * 0.40f)
                lineTo(w * 0.46f, h * 0.50f)
                lineTo(w * 0.34f, h * 0.60f)
                moveTo(w * 0.50f, h * 0.58f)
                lineTo(w * 0.65f, h * 0.58f)
            }
            drawPath(p, color = accent, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        "files", "storage" -> {
            val folder = Path().apply {
                moveTo(w * 0.25f, h * 0.36f)
                lineTo(w * 0.44f, h * 0.36f)
                lineTo(w * 0.50f, h * 0.42f)
                lineTo(w * 0.75f, h * 0.42f)
                lineTo(w * 0.75f, h * 0.68f)
                lineTo(w * 0.25f, h * 0.68f)
                close()
            }
            drawPath(folder, color = accent, style = Stroke(width = strokeW))
        }
        "media", "music" -> {
            drawCircle(accent, radius = w * 0.075f, center = Offset(w * 0.38f, h * 0.65f))
            drawCircle(accent, radius = w * 0.075f, center = Offset(w * 0.62f, h * 0.59f))
            val notes = Path().apply {
                moveTo(w * 0.44f, h * 0.64f)
                lineTo(w * 0.44f, h * 0.32f)
                lineTo(w * 0.68f, h * 0.28f)
                lineTo(w * 0.68f, h * 0.58f)
            }
            drawPath(notes, color = accent, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        "power" -> {
            drawArc(
                color = accent,
                startAngle = -55f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(w * 0.29f, h * 0.30f),
                size = Size(w * 0.42f, h * 0.42f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
            drawLine(accent, Offset(c.x, h * 0.24f), Offset(c.x, h * 0.47f), strokeW, StrokeCap.Round)
        }
        "messenger" -> {
            val bubble = Path().apply {
                moveTo(w * 0.25f, h * 0.31f)
                lineTo(w * 0.75f, h * 0.31f)
                lineTo(w * 0.75f, h * 0.61f)
                lineTo(w * 0.46f, h * 0.61f)
                lineTo(w * 0.32f, h * 0.73f)
                lineTo(w * 0.34f, h * 0.61f)
                lineTo(w * 0.25f, h * 0.61f)
                close()
            }
            drawPath(bubble, color = accent, style = Stroke(width = strokeW))
            drawCircle(secondary, radius = w * 0.035f, center = Offset(w * 0.40f, h * 0.46f))
            drawCircle(secondary, radius = w * 0.035f, center = Offset(w * 0.50f, h * 0.46f))
            drawCircle(secondary, radius = w * 0.035f, center = Offset(w * 0.60f, h * 0.46f))
        }
        "android_apps", "games" -> {
            drawArc(
                color = accent,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.29f, h * 0.34f),
                size = Size(w * 0.42f, h * 0.38f),
            )
            drawLine(accent, Offset(w * 0.37f, h * 0.28f), Offset(w * 0.42f, h * 0.36f), strokeW * 0.8f, StrokeCap.Round)
            drawLine(accent, Offset(w * 0.63f, h * 0.28f), Offset(w * 0.58f, h * 0.36f), strokeW * 0.8f, StrokeCap.Round)
            drawCircle(Color(0xFF0A1024), radius = w * 0.036f, center = Offset(w * 0.42f, h * 0.46f))
            drawCircle(Color(0xFF0A1024), radius = w * 0.036f, center = Offset(w * 0.58f, h * 0.46f))
            drawRoundRect(accent, Offset(w * 0.30f, h * 0.55f), Size(w * 0.40f, h * 0.16f), CornerRadius(6f, 6f))
        }
        "browser", "network" -> {
            drawCircle(accent, radius = w * 0.23f, center = c, style = Stroke(width = strokeW * 0.9f))
            drawOval(accent, Offset(w * 0.38f, h * 0.27f), Size(w * 0.24f, h * 0.46f), style = Stroke(width = strokeW * 0.7f))
            drawLine(accent, Offset(w * 0.27f, c.y), Offset(w * 0.73f, c.y), strokeW * 0.7f)
        }
        "mail" -> {
            drawRoundRect(accent, Offset(w * 0.25f, h * 0.34f), Size(w * 0.50f, h * 0.32f), CornerRadius(6f, 6f), style = Stroke(width = strokeW))
            val flap = Path().apply {
                moveTo(w * 0.26f, h * 0.35f)
                lineTo(c.x, h * 0.53f)
                lineTo(w * 0.74f, h * 0.35f)
            }
            drawPath(flap, color = accent, style = Stroke(width = strokeW * 0.9f))
        }
        "camera", "gallery" -> {
            drawRoundRect(accent, Offset(w * 0.24f, h * 0.34f), Size(w * 0.52f, h * 0.34f), CornerRadius(8f, 8f), style = Stroke(width = strokeW))
            drawCircle(accent, radius = w * 0.10f, center = c, style = Stroke(width = strokeW * 0.9f))
            drawCircle(secondary, radius = w * 0.035f, center = Offset(w * 0.65f, h * 0.42f))
        }
        "maps" -> {
            val pin = Path().apply {
                moveTo(c.x, h * 0.73f)
                lineTo(w * 0.35f, h * 0.47f)
                lineTo(c.x, h * 0.27f)
                lineTo(w * 0.65f, h * 0.47f)
                close()
            }
            drawPath(pin, color = accent, style = Stroke(width = strokeW))
            drawCircle(secondary, radius = w * 0.06f, center = Offset(c.x, h * 0.45f))
        }
        "clock" -> {
            drawCircle(accent, radius = w * 0.23f, center = c, style = Stroke(width = strokeW))
            drawLine(accent, c, Offset(c.x, h * 0.34f), strokeW, StrokeCap.Round)
            drawLine(secondary, c, Offset(w * 0.63f, c.y), strokeW * 0.9f, StrokeCap.Round)
        }
        "settings", "system" -> {
            drawCircle(accent, radius = w * 0.17f, center = c, style = Stroke(width = strokeW))
            drawCircle(secondary, radius = w * 0.065f, center = c)
            for (k in 0 until 6) {
                val a = (k * 60.0) * PI / 180.0
                val p1 = Offset(c.x + (w * 0.17f * cos(a)).toFloat(), c.y + (w * 0.17f * sin(a)).toFloat())
                val p2 = Offset(c.x + (w * 0.25f * cos(a)).toFloat(), c.y + (w * 0.25f * sin(a)).toFloat())
                drawLine(accent, p1, p2, strokeW * 0.95f, StrokeCap.Round)
            }
        }
        "ai_lab", "learning" -> {
            val code = Path().apply {
                moveTo(w * 0.39f, h * 0.34f)
                lineTo(w * 0.26f, c.y)
                lineTo(w * 0.39f, h * 0.66f)
                moveTo(w * 0.61f, h * 0.34f)
                lineTo(w * 0.74f, c.y)
                lineTo(w * 0.61f, h * 0.66f)
                moveTo(w * 0.54f, h * 0.31f)
                lineTo(w * 0.46f, h * 0.69f)
            }
            drawPath(code, color = accent, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        "devices" -> {
            drawRoundRect(accent, Offset(w * 0.24f, h * 0.31f), Size(w * 0.52f, h * 0.38f), CornerRadius(6f, 6f), style = Stroke(width = strokeW))
            drawLine(secondary, Offset(w * 0.24f, h * 0.41f), Offset(w * 0.76f, h * 0.41f), strokeW * 0.85f)
        }
        else -> {
            val gem = Path().apply {
                moveTo(c.x, h * 0.25f)
                lineTo(w * 0.73f, h * 0.43f)
                lineTo(c.x, h * 0.75f)
                lineTo(w * 0.27f, h * 0.43f)
                close()
            }
            drawPath(gem, color = accent, style = Stroke(width = strokeW))
            drawLine(secondary, Offset(w * 0.27f, h * 0.43f), Offset(w * 0.73f, h * 0.43f), strokeW * 0.75f)
        }
    }
}

private fun coinPaletteFor(key: String): Pair<Color, Color> = when (key) {
    "terminal", "devices" -> QazCyan to QazViolet
    "files", "storage", "android_apps" -> QazEmerald to QazCyan
    "media", "music", "games" -> QazMagenta to QazViolet
    "power", "rescue" -> QazCoral to QazAmber
    "messenger", "network", "browser" -> QazCyan to QazEmerald
    "ai_lab", "developer", "learning" -> QazViolet to QazCyan
    "qaz_companion" -> QazMagenta to QazCyan
    else -> QazAmber to QazCyan
}
