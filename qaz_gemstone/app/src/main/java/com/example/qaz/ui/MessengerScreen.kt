package com.example.qaz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.messenger.CustomVectorShape
import com.example.qaz.messenger.MessengerUiState
import com.example.qaz.messenger.QazStickerWorkspaceState
import com.example.qaz.messenger.StickerAnimationState
import com.example.qaz.messenger.StickerIntensityPreset
import com.example.qaz.messenger.StickerMaterialStyle
import com.example.qaz.messenger.StickerSpeedPreset
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import kotlinx.coroutines.launch

private val REACTION_OPTIONS = listOf(
    "thumbs" to "👍",
    "fire" to "🔥",
    "gem" to "💎",
    "bot" to "🤖",
)

/**
 * QAZ Messenger: Local Android/Linux multi-channel workspace messenger with event-driven
 * QAZ animated stickers (Nebula Glass & Enamel Pin), per-channel animation control, no-sound
 * sticker mode, composer preview, animated compact reactions, Markdown alt-text export,
 * Sticker Studio, and automatic QAZ Companion replies (Roadmap 201-250).
 */
@Composable
fun MessengerScreen(
    messengerState: MessengerUiState,
    onSelectChannel: (String) -> Unit = {},
    onSendMessage: (channelId: String, body: String, emoticonId: String?, snippet: String?) -> Unit = { _, _, _, _ -> },
    onCreateChannel: (name: String, topic: String) -> Unit = { _, _ -> },
    onRunSnippetInTerminal: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    onToggleReaction: (channelId: String, messageId: String, emojiKey: String) -> Unit = { _, _, _ -> },
    onExportChannel: (channelId: String) -> Unit = {},
    stickerState: QazStickerWorkspaceState = QazStickerWorkspaceState(),
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    onToggleChannelAnimations: (channelId: String, enabled: Boolean) -> Unit = { _, _ -> },
    onToggleStickerSounds: () -> Unit = {},
    onCycleStickerMaterial: () -> Unit = {},
    onToggleFavoriteSticker: (String) -> Unit = {},
    onCycleStickerSpeed: (String) -> Unit = {},
    onCycleStickerIntensity: (String) -> Unit = {},
    onPlayStickerSound: (QazSoundEffect?) -> Unit = {},
    onCreateCustomSticker: (
        label: String,
        kaomoji: String,
        category: String,
        shape: CustomVectorShape,
        primaryHex: Long,
        secondaryHex: Long,
        enamelBgHex: Long,
        materialStyle: StickerMaterialStyle,
        speedPreset: StickerSpeedPreset,
        intensityPreset: StickerIntensityPreset,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onImportStickerPack: (String) -> Pair<Boolean, String> = { false to "Unavailable" },
    onDeleteCustomPack: (String) -> Unit = {},
    onResetStickersTo24: () -> Unit = {},
) {
    val active = messengerState.activeChannel
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var messageInput by rememberSaveable { mutableStateOf("") }
    var snippetInput by rememberSaveable { mutableStateOf("") }
    var selectedEmoticonId by rememberSaveable { mutableStateOf<String?>(null) }
    var showEmoticonPicker by rememberSaveable { mutableStateOf(true) }
    var showSnippetRow by rememberSaveable { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showStudioDialog by remember { mutableStateOf(false) }
    var newChannelName by remember { mutableStateOf("") }
    var newChannelTopic by remember { mutableStateOf("") }

    // Track message IDs that arrived during this session so newly sent/received stickers
    // play their one-shot SEND / RECEIVE animations once while restored history stays still at IDLE (204, 207, 242, 244)
    val initialMessageIds = remember(active?.id) {
        active?.messages?.map { it.id }?.toSet().orEmpty()
    }
    val playedArrivalIds = remember(active?.id) { mutableSetOf<String>() }
    val reactedMessageTokens = remember { mutableStateMapOf<String, Int>() }
    var composerPreviewToken by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("messenger_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Channel Strip + Search + Export + New Channel
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                messengerState.channels.forEach { ch ->
                    val selected = ch.id == active?.id
                    Surface(
                        color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable { onSelectChannel(ch.id) }
                            .testTag("messenger_channel_${ch.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    searchExpanded = !searchExpanded
                    if (!searchExpanded) searchQuery = ""
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("messenger_search_toggle"),
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = "Search Channel Messages",
                    tint = if (searchExpanded) QazMagenta else QazCyan,
                )
            }

            if (active != null) {
                IconButton(
                    onClick = { onExportChannel(active.id) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("messenger_export_md_btn"),
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Export Channel Markdown", tint = QazAmber)
                }
            }

            IconButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("messenger_new_channel_btn"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Channel", tint = QazEmerald)
            }
        }

        if (active != null) {
            // Topic + Per-channel sticker animation toggle + No-sound sticker toggle + Material badge (Roadmap 210, 226, 240)
            Surface(
                color = QazTerminalBg.copy(alpha = 0.8f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${active.name} · ${active.topic}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = if (active.animatedStickersEnabled) QazEmerald.copy(alpha = 0.16f) else QazSurface,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, if (active.animatedStickersEnabled) QazEmerald else QazBorder),
                        modifier = Modifier
                            .clickable { onToggleChannelAnimations(active.id, !active.animatedStickersEnabled) }
                            .testTag("messenger_channel_anim_toggle"),
                    ) {
                        Text(
                            text = if (active.animatedStickersEnabled) "Anim:ON" else "Anim:OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active.animatedStickersEnabled) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = if (stickerState.stickerSoundsEnabled) QazCyan.copy(alpha = 0.16f) else QazSurface,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, if (stickerState.stickerSoundsEnabled) QazCyan else QazBorder),
                        modifier = Modifier
                            .clickable { onToggleStickerSounds() }
                            .testTag("messenger_sticker_sound_toggle"),
                    ) {
                        Text(
                            text = if (stickerState.stickerSoundsEnabled) "SFX:ON" else "SFX:OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (stickerState.stickerSoundsEnabled) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = QazMagenta.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable { onCycleStickerMaterial() }
                            .testTag("messenger_sticker_material_btn"),
                    ) {
                        Text(
                            text = stickerState.materialStyle.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = QazMagenta,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = searchExpanded) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter messages, sender, or snippets...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("messenger_search_input"),
                )
            }

            val q = searchQuery.trim()
            val visibleMessages = remember(active.messages, q) {
                if (q.isEmpty()) active.messages
                else active.messages.filter { msg ->
                    msg.body.contains(q, ignoreCase = true) ||
                        msg.sender.contains(q, ignoreCase = true) ||
                        (msg.terminalSnippet?.contains(q, ignoreCase = true) == true)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("messenger_feed"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(visibleMessages, key = { it.id }) { msg ->
                    val hasSticker = !msg.emoticonId.isNullOrBlank()
                    val (resolvedEmo, isFallback) = remember(msg.emoticonId, stickerState.customPacks) {
                        QazEmoticonCatalog.resolveWithFallback(msg.emoticonId, stickerState.customPacks)
                    }
                    val isUnplayedFreshMessage = remember(msg.id, initialMessageIds) {
                        val fresh = msg.id !in initialMessageIds && playedArrivalIds.add(msg.id)
                        fresh
                    }
                    val reactPulseToken = reactedMessageTokens[msg.id] ?: 0
                    val effectiveAnimState = when {
                        reactPulseToken > 0 -> StickerAnimationState.REACT
                        isUnplayedFreshMessage && msg.isSelf -> StickerAnimationState.SEND
                        isUnplayedFreshMessage && !msg.isSelf -> StickerAnimationState.RECEIVE
                        else -> StickerAnimationState.IDLE
                    }
                    val effectiveTrigger = when {
                        reactPulseToken > 0 -> reactPulseToken
                        isUnplayedFreshMessage -> 1
                        else -> 0
                    }

                    // Reaction pop animation scale (Roadmap 229)
                    val reactionScale = remember(msg.id) { Animatable(1f) }
                    LaunchedEffect(reactPulseToken) {
                        if (reactPulseToken > 0 && active.animatedStickersEnabled && !motionPolicy.isMotionOff && !motionPolicy.isReducedMotion) {
                            reactionScale.animateTo(1.18f, tween(90))
                            reactionScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
                        }
                    }

                    Surface(
                        color = if (msg.isCompanion) QazSurface else QazCyan.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (msg.isCompanion) QazMagenta.copy(alpha = 0.5f) else QazCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            if (hasSticker) {
                                QazAnimatedSticker(
                                    emoticon = resolvedEmo,
                                    size = 38.dp,
                                    materialStyle = stickerState.materialStyle,
                                    motionPolicy = motionPolicy,
                                    animationsEnabled = active.animatedStickersEnabled,
                                    animationState = effectiveAnimState,
                                    triggerToken = effectiveTrigger,
                                    speedPreset = stickerState.speedOverrides[resolvedEmo.id] ?: StickerSpeedPreset.NORMAL,
                                    intensityPreset = stickerState.intensityOverrides[resolvedEmo.id] ?: StickerIntensityPreset.STANDARD,
                                    onTapPlaySound = onPlayStickerSound,
                                    modifier = Modifier.testTag("messenger_sticker_${msg.id}"),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (msg.isCompanion) "QAZ Companion" else msg.sender,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (msg.isCompanion) QazMagenta else QazCyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (hasSticker && isFallback) {
                                        Text(
                                            text = "(Neutral fallback)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QazAmber,
                                        )
                                    }
                                }
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!msg.terminalSnippet.isNullOrBlank()) {
                                    Surface(
                                        color = QazTerminalBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .clickable { onRunSnippetInTerminal(msg.terminalSnippet) }
                                            .testTag("messenger_snippet_${msg.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Default.Terminal, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = "$ ${msg.terminalSnippet}  (Run)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = QazEmerald,
                                            )
                                        }
                                    }
                                }

                                // Compact single-row reaction summary + inline quick-react buttons (Roadmap 229, 230)
                                val activeSummary = remember(msg.reactions) {
                                    REACTION_OPTIONS.mapNotNull { (k, g) ->
                                        val c = msg.reactions[k] ?: 0
                                        if (c > 0) "$g $c" else null
                                    }.joinToString(" · ")
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (activeSummary.isNotEmpty()) {
                                        Surface(
                                            color = QazMagenta.copy(alpha = 0.20f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, QazMagenta),
                                            modifier = Modifier
                                                .graphicsLayer {
                                                    scaleX = reactionScale.value
                                                    scaleY = reactionScale.value
                                                }
                                                .testTag("messenger_reaction_summary_${msg.id}"),
                                        ) {
                                            Text(
                                                text = activeSummary,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = QazCyan,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    REACTION_OPTIONS.forEach { (key, glyph) ->
                                        val count = msg.reactions[key] ?: 0
                                        Surface(
                                            color = if (count > 0) QazMagenta.copy(alpha = 0.14f) else QazTerminalBg.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (count > 0) QazMagenta.copy(alpha = 0.7f) else QazBorder),
                                            modifier = Modifier
                                                .clickable {
                                                    reactedMessageTokens[msg.id] = (reactedMessageTokens[msg.id] ?: 0) + 1
                                                    onToggleReaction(active.id, msg.id, key)
                                                }
                                                .testTag("messenger_react_${msg.id}_$key"),
                                        ) {
                                            Text(
                                                text = if (count > 0) "$glyph$count" else glyph,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (count > 0) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact Composer Sticker Preview showing final sticker size & caption before send (Roadmap 236)
            val composerEmo = remember(selectedEmoticonId, stickerState.customPacks) {
                selectedEmoticonId?.let { QazEmoticonCatalog.resolveWithFallback(it, stickerState.customPacks).first }
            }
            AnimatedVisibility(visible = composerEmo != null) {
                composerEmo?.let { emo ->
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, emo.primaryColor.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("messenger_composer_sticker_preview"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QazAnimatedSticker(
                                emoticon = emo,
                                size = 32.dp,
                                materialStyle = stickerState.materialStyle,
                                motionPolicy = motionPolicy,
                                animationsEnabled = active.animatedStickersEnabled,
                                animationState = StickerAnimationState.TAP,
                                triggerToken = composerPreviewToken,
                                onTapPlaySound = onPlayStickerSound,
                            )
                            Text(
                                text = "Send: ${emo.label} (${messageInput.trim().ifEmpty { emo.kaomoji }}) · v${emo.packVersion}",
                                style = MaterialTheme.typography.labelSmall,
                                color = emo.primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(emo.kaomoji)) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Kaomoji", tint = QazCyan, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { selectedEmoticonId = null },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear Selected Sticker", tint = QazAmber, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showEmoticonPicker) {
                QazEmoticonPickerRow(
                    selectedId = selectedEmoticonId,
                    onSelect = { emo ->
                        selectedEmoticonId = if (selectedEmoticonId == emo.id) null else emo.id
                        composerPreviewToken++
                    },
                    customPacks = stickerState.customPacks,
                    favoriteIds = stickerState.favoriteIds,
                    recentIds = stickerState.recentIds,
                    materialStyle = stickerState.materialStyle,
                    motionPolicy = motionPolicy,
                    animationsEnabled = active.animatedStickersEnabled,
                    speedOverrides = stickerState.speedOverrides,
                    intensityOverrides = stickerState.intensityOverrides,
                    onToggleFavorite = onToggleFavoriteSticker,
                    onCycleSpeed = onCycleStickerSpeed,
                    onCycleIntensity = onCycleStickerIntensity,
                    onPlayStickerSound = onPlayStickerSound,
                    onOpenStudio = { showStudioDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AnimatedVisibility(visible = showSnippetRow) {
                OutlinedTextField(
                    value = snippetInput,
                    onValueChange = { snippetInput = it },
                    label = { Text("Attach terminal snippet (optional, e.g. qaz-info)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("messenger_snippet_input"),
                )
            }

            // Message Composer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = { showEmoticonPicker = !showEmoticonPicker },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("messenger_emoticon_toggle"),
                ) {
                    Icon(
                        Icons.Default.EmojiEmotions,
                        contentDescription = "QAZ Emoticons",
                        tint = if (showEmoticonPicker || selectedEmoticonId != null) QazMagenta else QazCyan,
                    )
                }
                IconButton(
                    onClick = { showSnippetRow = !showSnippetRow },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("messenger_snippet_toggle"),
                ) {
                    Icon(
                        Icons.Default.Terminal,
                        contentDescription = "Attach Command Snippet",
                        tint = if (showSnippetRow || snippetInput.isNotBlank()) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = messageInput,
                    onValueChange = { messageInput = it },
                    placeholder = { Text("Message ${active.name}...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("messenger_compose_input"),
                )
                Button(
                    onClick = {
                        val txt = messageInput.trim()
                        if (txt.isNotEmpty() || selectedEmoticonId != null) {
                            val fallbackKaomoji = selectedEmoticonId?.let {
                                QazEmoticonCatalog.resolveWithFallback(it, stickerState.customPacks).first.kaomoji
                            } ?: "(◕‿◕✿)"
                            onSendMessage(
                                active.id,
                                txt.ifEmpty { fallbackKaomoji },
                                selectedEmoticonId,
                                snippetInput.trim().takeIf { it.isNotEmpty() },
                            )
                            messageInput = ""
                            snippetInput = ""
                            selectedEmoticonId = null
                            showSnippetRow = false
                        }
                    },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("messenger_send_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Message")
                }
            }
        }
    }

    if (showStudioDialog) {
        QazStickerStudioDialog(
            stickerState = stickerState,
            motionPolicy = motionPolicy,
            onDismiss = { showStudioDialog = false },
            onCreateSticker = { label, kaomoji, cat, shape, pHex, sHex, bgHex, mat, spd, inten ->
                onCreateCustomSticker(label, kaomoji, cat, shape, pHex, sHex, bgHex, mat, spd, inten)
                scope.launch { showStudioDialog = false }
            },
            onImportPackJson = onImportStickerPack,
            onDeleteCustomPack = onDeleteCustomPack,
            onResetToBaseline24 = onResetStickersTo24,
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Channel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newChannelName,
                        onValueChange = { newChannelName = it },
                        label = { Text("Channel Name") },
                        placeholder = { Text("python-lab") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = newChannelTopic,
                        onValueChange = { newChannelTopic = it },
                        label = { Text("Topic") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateChannel(newChannelName, newChannelTopic)
                    newChannelName = ""
                    newChannelTopic = ""
                    showCreateDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            },
        )
    }
}
