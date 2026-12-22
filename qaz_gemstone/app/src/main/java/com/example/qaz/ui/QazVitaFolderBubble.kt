package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Output
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.model.AppCategory
import com.example.qaz.model.FolderTintFamily
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.IconPackStyle
import com.example.qaz.model.QazDesktopLayoutConfig
import com.example.qaz.model.QazDynamicCoinIconGenerator
import com.example.qaz.model.QazIconCatalog
import com.example.qaz.motion.MotionEventId
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.qaz.theme.QazThemePackageManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * PS Vita-inspired translucent optical glass folder bubble holding up to 4 miniature app
 * medallions plus a numeric +N overflow badge. Static at rest (zero continuous idle animations);
 * animates strictly on user tap, long-press, or drag-over drop target highlight.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QazVitaFolderBubble(
    folder: DesktopFolderEntity,
    childApps: List<DesktopAppEntity>,
    onOpenFolder: () -> Unit,
    modifier: Modifier = Modifier,
    bubbleSize: Dp = 72.dp,
    showSubtitle: Boolean = true,
    hasActiveSessionDot: Boolean = false,
    isDropTarget: Boolean = false,
    onRenameRequest: (() -> Unit)? = null,
    onCycleTint: (() -> Unit)? = null,
    onMoveNextPage: (() -> Unit)? = null,
    onDuplicateFolder: (() -> Unit)? = null,
    onRemoveFolder: (() -> Unit)? = null,
    testTag: String = "desktop_folder_${folder.folderId}",
    materialPreset: GlassMaterialPreset = GlassMaterialPreset.HOLO_PRISM,
    contrastMode: GlassContrastMode = GlassContrastMode.STANDARD,
    themeId: String = QazThemePackageManager.CORE_FALLBACK_THEME_ID,
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    revealIndex: Int = 0,
    revealActive: Boolean = false,
    revealNonce: Int = 0,
    onHapticOpen: (() -> Unit)? = null,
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
    val rimShift = remember { Animatable(0f) }
    val sheenAnim = remember { Animatable(-1f) }
    val pulseScale = remember { Animatable(1f) }
    val dropScale by animateFloatAsState(
        targetValue = if (isDropTarget) 1.12f else 1f,
        animationSpec = if (motionPolicy.isMotionOff) tween(0) else tween(motionPolicy.scaledDurationMs(160)),
        label = "folderDropScale",
    )
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(revealActive, revealNonce, motionPolicy.allowLoadReveal) {
        if (!revealActive || !motionPolicy.allowLoadReveal) {
            revealAlpha.snapTo(1f)
            revealScale.snapTo(1f)
            rimShift.snapTo(0f)
            sheenAnim.snapTo(-1f)
            return@LaunchedEffect
        }
        val start = System.currentTimeMillis()
        onMotionBegin?.invoke(MotionEventId.DESKTOP_LOAD_REVEAL)
        try {
            revealAlpha.snapTo(0.20f)
            revealScale.snapTo(if (motionPolicy.isReducedMotion) 0.96f else 0.86f)
            val delayMs = motionPolicy.revealDelayMs(revealIndex)
            if (delayMs > 0) delay(delayMs.toLong())
            val dur = motionPolicy.scaledDurationMs(260)
            launch { revealAlpha.animateTo(1f, tween(dur, easing = FastOutSlowInEasing)) }
            launch { revealScale.animateTo(1f, tween(dur, easing = FastOutSlowInEasing)) }
            if (!motionPolicy.isReducedMotion) {
                launch {
                    rimShift.snapTo(0.8f)
                    rimShift.animateTo(0f, tween(motionPolicy.scaledDurationMs(300)))
                }
                sheenAnim.snapTo(-0.35f)
                sheenAnim.animateTo(1.38f, tween(motionPolicy.scaledDurationMs(320)))
                sheenAnim.snapTo(-1f)
            } else {
                delay(dur.toLong())
            }
            onMotionComplete?.invoke(MotionEventId.DESKTOP_LOAD_REVEAL, System.currentTimeMillis() - start)
        } catch (ce: CancellationException) {
            revealAlpha.snapTo(1f)
            revealScale.snapTo(1f)
            rimShift.snapTo(0f)
            sheenAnim.snapTo(-1f)
            onMotionCancel?.invoke(MotionEventId.DESKTOP_LOAD_REVEAL)
            throw ce
        }
    }

    val tint = remember(folder.tintFamily) { FolderTintFamily.fromNameOrDefault(folder.tintFamily) }
    val primary = Color(tint.primaryHex)
    val secondary = Color(tint.secondaryHex)
    val coreColor = Color(tint.sphereCoreHex)
    val previewApps = childApps.take(4)
    val overflowCount = (childApps.size - 4).coerceAtLeast(0)

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .sizeIn(minWidth = 76.dp, minHeight = 88.dp)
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
                        if (!motionPolicy.isMotionOff) {
                            scope.launch {
                                onMotionBegin?.invoke(MotionEventId.FOLDER_OPEN)
                                val start = System.currentTimeMillis()
                                pulseScale.snapTo(0.91f)
                                pulseScale.animateTo(1.06f, tween(motionPolicy.scaledDurationMs(110), easing = FastOutSlowInEasing))
                                pulseScale.animateTo(1f, tween(motionPolicy.scaledDurationMs(130), easing = FastOutSlowInEasing))
                                onMotionComplete?.invoke(MotionEventId.FOLDER_OPEN, System.currentTimeMillis() - start)
                            }
                        }
                        onHapticOpen?.invoke()
                        onOpenFolder()
                    },
                    onLongClick = {
                        if (!motionPolicy.isMotionOff) {
                            scope.launch {
                                pulseScale.animateTo(1.08f, tween(motionPolicy.scaledDurationMs(110)))
                                pulseScale.animateTo(1f, tween(motionPolicy.scaledDurationMs(130)))
                            }
                        }
                        menuExpanded = true
                    },
                )
                .semantics {
                    contentDescription = "${folder.title} folder, ${childApps.size} apps"
                }
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag(testTag),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(bubbleSize)
                    .graphicsLayer {
                        val s = revealScale.value * pulseScale.value * dropScale
                        alpha = revealAlpha.value
                        scaleX = s
                        scaleY = s
                    },
                contentAlignment = Alignment.Center,
            ) {
                QazNebulaGlassSphere(
                    size = bubbleSize,
                    materialPreset = materialPreset,
                    contrastMode = contrastMode,
                    primaryAccent = if (isDropTarget) QazEmerald else primary,
                    secondaryAccent = secondary,
                    sphereCoreTint = coreColor,
                    isHighlighted = isDropTarget || isHovered || isFocused,
                    sheenPhase = sheenAnim.value,
                    rimRefractionShift = rimShift.value,
                    modifier = Modifier.fillMaxSize(),
                ) { _ ->
                    // Balanced 2x2 miniature child medallion cluster inside the sphere
                    val miniSize = (bubbleSize * 0.28f).coerceAtLeast(18.dp)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        val row1 = previewApps.take(2)
                        val row2 = previewApps.drop(2).take(2)
                        if (previewApps.isEmpty()) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.72f),
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                row1.forEach { app ->
                                    MiniAppMedallion(app = app, size = miniSize, themeId = themeId, contrastMode = contrastMode)
                                }
                            }
                            if (row2.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    row2.forEach { app ->
                                        MiniAppMedallion(app = app, size = miniSize, themeId = themeId, contrastMode = contrastMode)
                                    }
                                }
                            }
                        }
                    }
                }

                if (overflowCount > 0) {
                    Surface(
                        color = Color(0xEB09122A),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(1.dp)
                            .testTag("folder_overflow_${folder.folderId}"),
                    ) {
                        Text(
                            text = "+$overflowCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }

                if (hasActiveSessionDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(QazEmerald),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF3F6FF),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 92.dp),
            )
            if (showSubtitle) {
                Text(
                    text = "${childApps.size} ${if (childApps.size == 1) "item" else "items"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = primary.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = QazSurfaceElevated,
            modifier = Modifier.testTag("folder_options_menu_${folder.folderId}"),
        ) {
            DropdownMenuItem(
                text = { Text("Open ${folder.title}") },
                onClick = {
                    menuExpanded = false
                    onOpenFolder()
                },
            )
            if (onRenameRequest != null) {
                DropdownMenuItem(
                    text = { Text("Rename Folder") },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = QazCyan) },
                    onClick = {
                        menuExpanded = false
                        onRenameRequest()
                    },
                    modifier = Modifier.testTag("folder_opt_rename_${folder.folderId}"),
                )
            }
            if (onCycleTint != null) {
                DropdownMenuItem(
                    text = { Text("Cycle Glass Material") },
                    leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, tint = QazMagenta) },
                    onClick = {
                        menuExpanded = false
                        onCycleTint()
                    },
                    modifier = Modifier.testTag("folder_opt_tint_${folder.folderId}"),
                )
            }
            if (onMoveNextPage != null) {
                DropdownMenuItem(
                    text = { Text("Move to Next Page") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, tint = QazAmber) },
                    onClick = {
                        menuExpanded = false
                        onMoveNextPage()
                    },
                )
            }
            if (onDuplicateFolder != null) {
                DropdownMenuItem(
                    text = { Text("Duplicate Quick Tile") },
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = QazEmerald) },
                    onClick = {
                        menuExpanded = false
                        onDuplicateFolder()
                    },
                    modifier = Modifier.testTag("folder_opt_duplicate_${folder.folderId}"),
                )
            }
            if (onRemoveFolder != null) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Remove Folder (Keep Apps)", color = QazCoral) },
                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = QazCoral) },
                    onClick = {
                        menuExpanded = false
                        onRemoveFolder()
                    },
                    modifier = Modifier.testTag("folder_opt_remove_${folder.folderId}"),
                )
            }
        }
    }
}

@Composable
private fun MiniAppMedallion(
    app: DesktopAppEntity,
    size: Dp,
    themeId: String = QazThemePackageManager.CORE_FALLBACK_THEME_ID,
    contrastMode: GlassContrastMode = GlassContrastMode.STANDARD,
) {
    val dynSpec = remember(app.iconKey) { QazDynamicCoinIconGenerator.parseOrNull(app.iconKey) }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF0A1432)),
        contentAlignment = Alignment.Center,
    ) {
        if (dynSpec != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(dynSpec.primaryColor, Color(0xFF0A1432)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = dynSpec.monogram.take(2),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
            }
        } else {
            QazLayeredInnerMedallion(
                iconKey = app.iconKey,
                themeId = themeId,
                contrastMode = contrastMode,
                diameter = size,
                contentDescription = null,
            )
        }
    }
}

/**
 * Controlled zoom/expand focused overlay for an opened PS Vita folder bubble.
 * Shows child apps, inline rename, glass material swatches, "+ Add App" picker, and
 * "Move out of folder" without deleting apps.
 */
@Composable
fun QazFolderExpandedOverlay(
    folder: DesktopFolderEntity,
    childApps: List<DesktopAppEntity>,
    candidateAppsToAdd: List<DesktopAppEntity>,
    useVitaCoins: Boolean,
    showSubtitles: Boolean,
    onDismiss: () -> Unit,
    onLaunchApp: (DesktopAppEntity) -> Unit,
    onOpenFloatingApp: ((DesktopAppEntity) -> Unit)? = null,
    onRegenerateAppCoin: ((DesktopAppEntity) -> Unit)? = null,
    onRemoveAppFromFolder: (DesktopAppEntity) -> Unit,
    onAddAppToFolder: (DesktopAppEntity) -> Unit,
    onRenameFolder: (String) -> Unit,
    onSelectTint: (FolderTintFamily) -> Unit,
    onMoveToPage: (Int) -> Unit,
    onRemoveFolder: () -> Unit,
    onCoinSound: () -> Unit = {},
    materialPreset: GlassMaterialPreset = GlassMaterialPreset.HOLO_PRISM,
    contrastMode: GlassContrastMode = GlassContrastMode.STANDARD,
    themeId: String = QazThemePackageManager.CORE_FALLBACK_THEME_ID,
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    onMotionBegin: ((MotionEventId) -> Unit)? = null,
    onMotionComplete: ((MotionEventId, Long) -> Unit)? = null,
    folderIconStyleOverride: IconPackStyle? = null,
    ambientTintEnabled: Boolean = true,
    onSelectIconStyleOverride: (IconPackStyle?) -> Unit = {},
    onToggleAmbientTint: (Boolean) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val overlayScale = remember { Animatable(if (motionPolicy.isMotionOff) 1f else 0.84f) }
    val overlayAlpha = remember { Animatable(if (motionPolicy.isMotionOff) 1f else 0.1f) }
    var closing by remember { mutableStateOf(false) }

    // Folder-open expand response (Roadmap 163)
    LaunchedEffect(folder.folderId, motionPolicy.isMotionOff) {
        if (motionPolicy.isMotionOff) {
            overlayScale.snapTo(1f)
            overlayAlpha.snapTo(1f)
        } else {
            onMotionBegin?.invoke(MotionEventId.FOLDER_OPEN)
            val start = System.currentTimeMillis()
            val dur = motionPolicy.scaledDurationMs(220)
            launch { overlayScale.animateTo(1f, tween(dur, easing = FastOutSlowInEasing)) }
            overlayAlpha.animateTo(1f, tween(dur, easing = FastOutSlowInEasing))
            onMotionComplete?.invoke(MotionEventId.FOLDER_OPEN, System.currentTimeMillis() - start)
        }
    }

    // Folder-close contraction response returning child coinlets back into the parent sphere (Roadmap 164)
    fun dismissWithContraction() {
        if (closing) return
        if (motionPolicy.isMotionOff) {
            onDismiss()
            return
        }
        closing = true
        scope.launch {
            onMotionBegin?.invoke(MotionEventId.FOLDER_CLOSE)
            val start = System.currentTimeMillis()
            val dur = motionPolicy.scaledDurationMs(150)
            launch { overlayScale.animateTo(0.82f, tween(dur, easing = FastOutSlowInEasing)) }
            overlayAlpha.animateTo(0f, tween(dur, easing = FastOutSlowInEasing))
            onMotionComplete?.invoke(MotionEventId.FOLDER_CLOSE, System.currentTimeMillis() - start)
            onDismiss()
        }
    }

    BackHandler { dismissWithContraction() }

    val tint = FolderTintFamily.fromNameOrDefault(folder.tintFamily)
    val accent = Color(tint.primaryHex)
    var editingTitle by remember(folder.folderId) { mutableStateOf(false) }
    var draftTitle by remember(folder.folderId, folder.title) { mutableStateOf(folder.title) }
    var addPickerOpen by remember(folder.folderId) { mutableStateOf(false) }

    val effectiveUseVitaCoins = when (folderIconStyleOverride) {
        IconPackStyle.VITA_HOLO -> true
        IconPackStyle.CLASSIC -> false
        null -> useVitaCoins
    }
    val surfaceBackgroundColor = if (ambientTintEnabled) {
        androidx.compose.ui.graphics.lerp(QazSurface, accent, 0.12f).copy(alpha = 0.96f)
    } else {
        QazSurface.copy(alpha = 0.96f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8040814).copy(alpha = overlayAlpha.value))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismissWithContraction() },
            )
            .padding(16.dp)
            .testTag("folder_expanded_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = surfaceBackgroundColor,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.78f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = 600.dp)
                .graphicsLayer {
                    scaleX = overlayScale.value
                    scaleY = overlayScale.value
                    alpha = overlayAlpha.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (ambientTintEnabled) {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .testTag("folder_ambient_tint_glow"),
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(tint.primaryHex).copy(alpha = 0.22f),
                                    Color(tint.secondaryHex).copy(alpha = 0.10f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.18f),
                                radius = maxOf(size.width, size.height) * 0.75f,
                            ),
                            radius = maxOf(size.width, size.height) * 0.75f,
                            center = Offset(size.width * 0.5f, size.height * 0.18f),
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (editingTitle) {
                            OutlinedTextField(
                                value = draftTitle,
                                onValueChange = { draftTitle = it.take(18) },
                                singleLine = true,
                                label = { Text("Folder Name") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("folder_rename_input"),
                            )
                            Button(
                                onClick = {
                                    onRenameFolder(draftTitle)
                                    editingTitle = false
                                },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("folder_rename_save_btn"),
                            ) {
                                Text("Save")
                            }
                        } else {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                )
                                Text(
                                    text = "${QazDesktopLayoutConfig.titleForPage(folder.pageIndex)} · ${childApps.size} apps · ${tint.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { editingTitle = true },
                                modifier = Modifier.size(48.dp).testTag("folder_rename_btn"),
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename Folder", tint = accent)
                            }
                            IconButton(
                                onClick = { addPickerOpen = !addPickerOpen },
                                modifier = Modifier.size(48.dp).testTag("folder_add_app_toggle_btn"),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add App to Folder", tint = QazEmerald)
                            }
                            IconButton(
                                onClick = { dismissWithContraction() },
                                modifier = Modifier.size(48.dp).testTag("folder_close_btn"),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Folder", tint = QazCoral)
                            }
                        }
                    }

                    // Glass material tint swatches + page switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FolderTintFamily.entries.forEach { preset ->
                            val selected = preset == tint
                            Surface(
                                color = if (selected) Color(preset.primaryHex).copy(alpha = 0.24f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) Color(preset.primaryHex) else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectTint(preset) }
                                    .testTag("folder_tint_${preset.name.lowercase()}"),
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(preset.primaryHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                        }
                        QazDesktopLayoutConfig.defaultPages.forEach { page ->
                            val onPage = page.pageIndex == folder.pageIndex
                            Surface(
                                color = if (onPage) QazAmber.copy(alpha = 0.22f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (onPage) QazAmber else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onMoveToPage(page.pageIndex) },
                            ) {
                                Text(
                                    text = page.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (onPage) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    // Per-folder icon family override & subtle derived ambient tint controls (Roadmap 087, 088)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val autoSel = folderIconStyleOverride == null
                        Surface(
                            color = if (autoSel) QazCyan.copy(alpha = 0.22f) else Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (autoSel) QazCyan else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectIconStyleOverride(null) }
                                .testTag("folder_icon_style_auto"),
                        ) {
                            Text(
                                text = "Icons: Auto",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (autoSel) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        IconPackStyle.entries.forEach { style ->
                            val sel = folderIconStyleOverride == style
                            Surface(
                                color = if (sel) accent.copy(alpha = 0.24f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (sel) accent else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectIconStyleOverride(style) }
                                    .testTag("folder_icon_style_${style.name.lowercase()}"),
                            ) {
                                Text(
                                    text = if (style == IconPackStyle.VITA_HOLO) "Holo Coin" else "Classic Tile",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Surface(
                            color = if (ambientTintEnabled) Color(tint.primaryHex).copy(alpha = 0.22f) else Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (ambientTintEnabled) Color(tint.primaryHex) else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleAmbientTint(!ambientTintEnabled) }
                                .testTag("folder_ambient_tint_toggle"),
                        ) {
                            Text(
                                text = if (ambientTintEnabled) "Ambient Tint: ON" else "Ambient Tint: OFF",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ambientTintEnabled) Color(tint.primaryHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }

                    if (addPickerOpen && candidateAppsToAdd.isNotEmpty()) {
                        Surface(
                            color = Color(0x99060D20),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Add module to ${folder.title}", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    candidateAppsToAdd.take(12).forEach { candidate ->
                                        OutlinedButton(
                                            onClick = { onAddAppToFolder(candidate) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .sizeIn(minHeight = 40.dp)
                                                .testTag("folder_add_candidate_${candidate.appId}"),
                                        ) {
                                            Text("+ ${candidate.name}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (childApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "This folder is empty. Tap + above to add apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 86.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 310.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(childApps, key = { it.appId }) { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    if (effectiveUseVitaCoins) {
                                        QazCoinIcon(
                                            label = app.name,
                                            iconKey = app.iconKey,
                                            subtitle = if (showSubtitles) app.subtitle else null,
                                            coinSize = 58.dp,
                                            testTag = "folder_child_${app.appId}",
                                            onCoinSound = onCoinSound,
                                            onClick = { onLaunchApp(app) },
                                            onDoubleClick = onOpenFloatingApp?.let { fn -> { fn(app) } },
                                            onOpenFloating = onOpenFloatingApp?.let { fn -> { fn(app) } },
                                            onRegenerateStyle = onRegenerateAppCoin?.let { fn -> { fn(app) } },
                                            onTogglePin = { onRemoveAppFromFolder(app) },
                                            isPinned = true,
                                            materialPreset = materialPreset,
                                            contrastMode = contrastMode,
                                            themeId = themeId,
                                            motionPolicy = motionPolicy,
                                        )
                                    } else {
                                        Surface(
                                            color = QazSurfaceElevated,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .sizeIn(minHeight = 72.dp)
                                                .clickable { onLaunchApp(app) }
                                                .testTag("folder_child_${app.appId}"),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Image(
                                                    painter = painterResource(id = QazIconCatalog.drawableForKey(app.iconKey)),
                                                    contentDescription = app.name,
                                                    modifier = Modifier.size(40.dp),
                                                )
                                                Text(app.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    Surface(
                                        color = QazSurfaceElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazBorder),
                                        modifier = Modifier
                                            .clickable { onRemoveAppFromFolder(app) }
                                            .testTag("folder_move_out_${app.appId}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(Icons.Default.Output, contentDescription = null, tint = QazAmber, modifier = Modifier.size(12.dp))
                                            Text("Desktop", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = QazAmber)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onRemoveFolder,
                            modifier = Modifier
                                .sizeIn(minHeight = 44.dp)
                                .testTag("folder_remove_btn"),
                        ) {
                            Text("Remove Folder", color = QazCoral, style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = { dismissWithContraction() },
                            modifier = Modifier
                                .sizeIn(minHeight = 44.dp)
                                .testTag("folder_done_btn"),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Done")
                        }
                    }
                }
            }
        }
    }
}
