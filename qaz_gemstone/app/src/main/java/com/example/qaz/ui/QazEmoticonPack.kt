package com.example.qaz.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.messenger.CustomStickerEntry
import com.example.qaz.messenger.CustomVectorShape
import com.example.qaz.messenger.QazStickerMotionBudget
import com.example.qaz.messenger.QazStickerPackEngine
import com.example.qaz.messenger.QazStickerPackManifest
import com.example.qaz.messenger.StickerAnimationState
import com.example.qaz.messenger.StickerFrameSnapshot
import com.example.qaz.messenger.StickerIntensityPreset
import com.example.qaz.messenger.StickerMaterialStyle
import com.example.qaz.messenger.StickerSpeedPreset
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class EmoticonCategory(val label: String) {
    ALL("All"),
    MOOD("Mood"),
    DEV("Dev"),
    MEDIA("Media"),
    SYSTEM("System"),
}

enum class EmoticonGlyph {
    HAPPY,
    CYBER_WINK,
    CAT,
    SPARKLE,
    DEV_CODE,
    MUSIC,
    SHIELD,
    IDEA,
    ANDROID,
    ROCKET,
    ALERT,
    HEART_GEM,
    COFFEE_CODE,
    TERMINAL_SKULL,
    AUDIO_WAVE,
    SLEEP_Z,
    PENGUIN_TUX,
    GEM_CROWN,
    LOOP_INF,
    BRAIN_NET,
    CHIP_CPU,
    FLOPPY_SAVE,
    SIGNAL_WIFI,
    LOCK_VAULT,
}

data class QazEmoticon(
    val id: String,
    val label: String,
    val kaomoji: String,
    val glyph: EmoticonGlyph,
    val primaryColor: Color,
    val secondaryColor: Color,
    val category: EmoticonCategory = EmoticonCategory.MOOD,
    val keywords: List<String> = emptyList(),
    val enamelBg: Color = Color(0xFF0A1026),
    val soundEffect: QazSoundEffect? = QazSoundEffect.COIN_TAP,
    val customShape: CustomVectorShape? = null,
    val packId: String = QazStickerPackEngine.CORE_PACK_ID,
    val packVersion: String = QazStickerPackEngine.CORE_PACK_VERSION,
)

object QazEmoticonCatalog {
    val items: List<QazEmoticon> = listOf(
        QazEmoticon("emo_happy", "QAZ Smile", "(◕‿◕✿)", EmoticonGlyph.HAPPY, QazCyan, QazMagenta, EmoticonCategory.MOOD, listOf("smile", "happy", "friendly", "attentive", "ok"), Color(0xFF0C1838), QazSoundEffect.COIN_TAP),
        QazEmoticon("emo_cyber_wink", "Neon Wink", "(^_~)☆", EmoticonGlyph.CYBER_WINK, QazMagenta, QazCyan, EmoticonCategory.MOOD, listOf("wink", "neon", "playful", "star"), Color(0xFF1A0F35), QazSoundEffect.COIN_TAP),
        QazEmoticon("emo_cat", "Cyber Cat", "(=^･ω･^=)", EmoticonGlyph.CAT, QazViolet, QazMagenta, EmoticonCategory.MOOD, listOf("cat", "mascot", "cute", "meow"), Color(0xFF171036), QazSoundEffect.COMPANION_CHIRP),
        QazEmoticon("emo_sparkle", "Gemstone", "✧･ﾟ: *✧", EmoticonGlyph.SPARKLE, QazCyan, QazAmber, EmoticonCategory.MOOD, listOf("gem", "sparkle", "prism", "shine"), Color(0xFF0A1B33), QazSoundEffect.FOLDER_OPEN),
        QazEmoticon("emo_dev", "Rootless Dev", "(ง •̀_•́)ง", EmoticonGlyph.DEV_CODE, QazEmerald, QazCyan, EmoticonCategory.DEV, listOf("code", "dev", "build", "compile", "kotlin"), Color(0xFF0A2422), QazSoundEffect.TERMINAL_FOCUS),
        QazEmoticon("emo_music", "SkullGems Vibe", "♪(┌・。・)┌", EmoticonGlyph.MUSIC, QazMagenta, QazViolet, EmoticonCategory.MEDIA, listOf("music", "vibe", "song", "skullgems", "audio"), Color(0xFF1D1036), QazSoundEffect.MESSAGE_CHIME),
        QazEmoticon("emo_shield", "Tier Shield", "(•̀ᴗ•́)و", EmoticonGlyph.SHIELD, QazAmber, QazEmerald, EmoticonCategory.SYSTEM, listOf("shield", "safe", "guard", "cautious", "security"), Color(0xFF21180E), QazSoundEffect.POWER_PROFILE_CHANGE),
        QazEmoticon("emo_idea", "LLM Idea", "(☆▽☆)", EmoticonGlyph.IDEA, QazAmber, QazCyan, EmoticonCategory.MOOD, listOf("idea", "spark", "brainstorm", "llm"), Color(0xFF1B190F), QazSoundEffect.MODEL_READY),
        QazEmoticon("emo_android", "Droid Link", "[o_o]", EmoticonGlyph.ANDROID, QazEmerald, QazCyan, EmoticonCategory.SYSTEM, listOf("android", "droid", "device", "bridge"), Color(0xFF0A2220), QazSoundEffect.COIN_TAP),
        QazEmoticon("emo_rocket", "Ship Build", "ヽ(•̀ω•́ )ゝ✧", EmoticonGlyph.ROCKET, QazCyan, QazViolet, EmoticonCategory.DEV, listOf("rocket", "ship", "launch", "release", "deploy"), Color(0xFF0E1636), QazSoundEffect.PKG_INSTALLED),
        QazEmoticon("emo_alert", "Warn Alert", "(⊙_◎)!", EmoticonGlyph.ALERT, QazCoral, QazAmber, EmoticonCategory.SYSTEM, listOf("warn", "alert", "thermal", "warning", "error"), Color(0xFF291117), QazSoundEffect.ERROR_BLIP),
        QazEmoticon("emo_heart_gem", "Gem Love", "(♥ω♥)✧", EmoticonGlyph.HEART_GEM, QazMagenta, QazCoral, EmoticonCategory.MOOD, listOf("heart", "love", "favorite", "gem"), Color(0xFF261029), QazSoundEffect.MESSAGE_CHIME),
        QazEmoticon("emo_coffee_code", "Byte Brew", "(っ˘ڡ˘ς)☕", EmoticonGlyph.COFFEE_CODE, QazAmber, QazCyan, EmoticonCategory.DEV, listOf("coffee", "brew", "focus", "late"), Color(0xFF21170E), QazSoundEffect.COIN_TAP),
        QazEmoticon("emo_terminal_skull", "Reaper Shell", "(☠_☠)>_", EmoticonGlyph.TERMINAL_SKULL, QazViolet, QazCyan, EmoticonCategory.DEV, listOf("shell", "pty", "terminal", "reaper", "cli"), Color(0xFF14112E), QazSoundEffect.TERMINAL_FOCUS),
        QazEmoticon("emo_audio_wave", "DSP Pulse", "ılılıll|", EmoticonGlyph.AUDIO_WAVE, QazCyan, QazEmerald, EmoticonCategory.MEDIA, listOf("dsp", "eq", "wave", "beat", "visualizer"), Color(0xFF091E29), QazSoundEffect.COIN_TAP),
        QazEmoticon("emo_sleep_z", "Low Power", "(－_－)zzZ", EmoticonGlyph.SLEEP_Z, QazViolet, QazAmber, EmoticonCategory.SYSTEM, listOf("sleep", "battery", "low", "idle", "quiet"), Color(0xFF15122B), QazSoundEffect.POWER_PROFILE_CHANGE),
        QazEmoticon("emo_tux", "Linux Tux", "<(•_• )>", EmoticonGlyph.PENGUIN_TUX, QazCyan, QazEmerald, EmoticonCategory.SYSTEM, listOf("linux", "tux", "shell", "toolkit"), Color(0xFF0B1C2B), QazSoundEffect.COIN_TAP),
        QazEmoticon("emo_gem_crown", "Gem Crown", "♛(✧ω✧)", EmoticonGlyph.GEM_CROWN, QazAmber, QazMagenta, EmoticonCategory.MOOD, listOf("crown", "win", "milestone", "top"), Color(0xFF231618), QazSoundEffect.PKG_INSTALLED),
        QazEmoticon("emo_loop_inf", "Loop Sync", "∞(・∀・)∞", EmoticonGlyph.LOOP_INF, QazEmerald, QazViolet, EmoticonCategory.MEDIA, listOf("loop", "repeat", "sync", "infinity"), Color(0xFF0C2029), QazSoundEffect.FOLDER_PAGE_FLIP),
        QazEmoticon("emo_brain_net", "Neural Mesh", "⚡(◉‿◉)⚡", EmoticonGlyph.BRAIN_NET, QazMagenta, QazCyan, EmoticonCategory.DEV, listOf("neural", "ai", "mesh", "curious", "scan"), Color(0xFF1A1134), QazSoundEffect.MODEL_READY),
        QazEmoticon("emo_chip_cpu", "Core Clock", "[⊞‿⊞]", EmoticonGlyph.CHIP_CPU, QazCyan, QazAmber, EmoticonCategory.SYSTEM, listOf("cpu", "chip", "clock", "hardware", "telemetry"), Color(0xFF0C1A30), QazSoundEffect.COIN_TAP),
        QazEmoticon("emo_floppy_save", "Disk Saved", "[💾]ok!", EmoticonGlyph.FLOPPY_SAVE, QazEmerald, QazCyan, EmoticonCategory.DEV, listOf("save", "disk", "vim", "backup", "file"), Color(0xFF0B2320), QazSoundEffect.FILE_SAVE),
        QazEmoticon("emo_signal_wifi", "Link Strong", "((●))", EmoticonGlyph.SIGNAL_WIFI, QazCyan, QazEmerald, EmoticonCategory.SYSTEM, listOf("signal", "network", "loopback", "link"), Color(0xFF0A1D2E), QazSoundEffect.COIN_TAP),
        QazEmoticon("emo_lock_vault", "Vault Lock", "[🔒]✓", EmoticonGlyph.LOCK_VAULT, QazAmber, QazEmerald, EmoticonCategory.SYSTEM, listOf("lock", "vault", "crypto", "safe", "privacy"), Color(0xFF1F190F), QazSoundEffect.POWER_PROFILE_CHANGE),
    )

    val neutralFallback: QazEmoticon = items.first()

    fun byId(id: String?): QazEmoticon? = items.firstOrNull { it.id == id }

    fun byCategory(category: EmoticonCategory): List<QazEmoticon> =
        if (category == EmoticonCategory.ALL) items else items.filter { it.category == category }

    fun fromCustomEntry(entry: CustomStickerEntry, packId: String, packVersion: String): QazEmoticon =
        QazEmoticon(
            id = entry.id,
            label = entry.label,
            kaomoji = entry.kaomoji,
            glyph = EmoticonGlyph.SPARKLE,
            primaryColor = Color(entry.primaryColorHex),
            secondaryColor = Color(entry.secondaryColorHex),
            category = EmoticonCategory.entries.firstOrNull { it.name.equals(entry.category, ignoreCase = true) }
                ?: EmoticonCategory.MOOD,
            keywords = entry.keywords,
            enamelBg = Color(entry.enamelBgHex),
            soundEffect = QazSoundEffect.COIN_TAP,
            customShape = entry.shape,
            packId = packId,
            packVersion = packVersion,
        )

    fun allAvailable(customPacks: List<QazStickerPackManifest>): List<QazEmoticon> {
        val custom = customPacks.flatMap { pack ->
            pack.entries.map { entry -> fromCustomEntry(entry, pack.packId, pack.version) }
        }
        return items + custom
    }

    /**
     * Resolves a sticker from built-in 24 or custom packs, falling back to the neutral expression
     * when an old custom pack was deleted or an asset fails to resolve (Roadmap 235, 239).
     */
    fun resolveWithFallback(
        id: String?,
        customPacks: List<QazStickerPackManifest> = emptyList(),
    ): Pair<QazEmoticon, Boolean> {
        if (id.isNullOrBlank()) return neutralFallback to true
        byId(id)?.let { return it to false }
        customPacks.forEach { pack ->
            pack.entries.firstOrNull { it.id == id }?.let { entry ->
                return fromCustomEntry(entry, pack.packId, pack.version) to false
            }
        }
        return neutralFallback to true
    }

    fun altTextFor(id: String?, customPacks: List<QazStickerPackManifest> = emptyList()): String {
        val (emo, isFallback) = resolveWithFallback(id, customPacks)
        return if (isFallback && !id.isNullOrBlank()) {
            "${emo.label} ${emo.kaomoji} (fallback for $id)"
        } else {
            "${emo.label} ${emo.kaomoji}"
        }
    }

    fun search(
        query: String,
        category: EmoticonCategory,
        customPacks: List<QazStickerPackManifest> = emptyList(),
    ): List<QazEmoticon> {
        val pool = allAvailable(customPacks)
        val catFiltered = if (category == EmoticonCategory.ALL) pool else pool.filter { it.category == category }
        val q = query.trim().lowercase()
        if (q.isEmpty()) return catFiltered
        return catFiltered.filter { emo ->
            emo.label.lowercase().contains(q) ||
                emo.id.lowercase().contains(q) ||
                emo.kaomoji.lowercase().contains(q) ||
                emo.category.label.lowercase().contains(q) ||
                emo.keywords.any { it.lowercase().contains(q) }
        }
    }

    fun auditDescriptors(): List<Triple<String, String, Pair<Color, Color>>> =
        items.map { Triple(it.id, it.label, it.primaryColor to it.secondaryColor) }
}

/**
 * Event-driven animated sticker wrapper (Roadmap 203-212, 223-228, 241-243).
 * - Idle is strictly a still frame (zero perpetual loops).
 * - Plays bounded one-shot animations on Reveal, Tap, Send, Receive, or React.
 * - Pauses immediately when scrolled off-screen or when the app is backgrounded.
 * - Caps simultaneous animating stickers via QazStickerMotionBudget.
 */
@Composable
fun QazAnimatedSticker(
    emoticon: QazEmoticon,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    materialStyle: StickerMaterialStyle = StickerMaterialStyle.NEBULA_GLASS,
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    animationsEnabled: Boolean = true,
    animationState: StickerAnimationState = StickerAnimationState.IDLE,
    triggerToken: Int = 0,
    speedPreset: StickerSpeedPreset = StickerSpeedPreset.NORMAL,
    intensityPreset: StickerIntensityPreset = StickerIntensityPreset.STANDARD,
    onTapPlaySound: ((QazSoundEffect?) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeState by remember(emoticon.id) { mutableStateOf(StickerAnimationState.IDLE) }
    val progressAnim = remember(emoticon.id) { Animatable(0f) }
    var isAppForeground by remember { mutableStateOf(true) }
    var budgetAcquired by remember { mutableStateOf(false) }
    var activeJob by remember(emoticon.id) { mutableStateOf<Job?>(null) }
    var animGeneration by remember(emoticon.id) { mutableIntStateOf(0) }

    fun releaseBudgetIfHeld() {
        if (budgetAcquired) {
            QazStickerMotionBudget.release()
            budgetAcquired = false
        }
    }

    fun cancelActiveAnimation() {
        animGeneration++
        activeJob?.cancel()
        activeJob = null
        activeState = StickerAnimationState.IDLE
        releaseBudgetIfHeld()
    }

    // Pause immediately when app is backgrounded or composable leaves viewport (Roadmap 242, 243)
    DisposableEffect(lifecycleOwner, emoticon.id) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppForeground = false
                    cancelActiveAnimation()
                }
                Lifecycle.Event.ON_RESUME -> {
                    isAppForeground = true
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cancelActiveAnimation()
        }
    }

    fun playOneShot(targetState: StickerAnimationState) {
        if (targetState == StickerAnimationState.IDLE) return
        if (!animationsEnabled || !isAppForeground || motionPolicy.isMotionOff) {
            cancelActiveAnimation()
            return
        }
        if (!budgetAcquired && !QazStickerMotionBudget.tryAcquire()) {
            // Concurrency cap reached: degrade gracefully to crisp static frame (Roadmap 241)
            activeState = StickerAnimationState.IDLE
            return
        }
        budgetAcquired = true
        activeJob?.cancel()
        val myGen = ++animGeneration
        activeState = targetState
        val baseMs = when (targetState) {
            StickerAnimationState.REVEAL -> 300
            StickerAnimationState.TAP -> 340
            StickerAnimationState.SEND -> 290
            StickerAnimationState.RECEIVE -> 340
            StickerAnimationState.REACT -> 280
            StickerAnimationState.IDLE -> 0
        }
        val durationMs = (baseMs * speedPreset.durationMultiplier * motionPolicy.effectiveDurationScale)
            .toInt()
            .coerceIn(120, 620)

        activeJob = scope.launch {
            try {
                progressAnim.snapTo(0f)
                progressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                )
            } finally {
                if (animGeneration == myGen) {
                    progressAnim.snapTo(0f)
                    activeState = StickerAnimationState.IDLE
                    releaseBudgetIfHeld()
                    activeJob = null
                }
            }
        }
    }

    LaunchedEffect(triggerToken, animationState, animationsEnabled) {
        if (!animationsEnabled) {
            cancelActiveAnimation()
        } else if (triggerToken > 0 && animationState != StickerAnimationState.IDLE) {
            playOneShot(animationState)
        }
    }

    val snapshot = QazStickerPackEngine.computeDeterministicFrameSnapshot(
        stickerId = emoticon.id,
        state = activeState,
        progress = progressAnim.value,
        reducedMotion = motionPolicy.isReducedMotion || !animationsEnabled,
        intensity = intensityPreset,
    )

    val effectiveModifier = modifier
        .semantics {
            contentDescription = "${emoticon.label} sticker, ${emoticon.kaomoji}. Tap to animate."
            if (onClick != null || onTapPlaySound != null) role = Role.Button
        }
        .let { base ->
            if (onClick != null || animationsEnabled) {
                base.clickable {
                    playOneShot(StickerAnimationState.TAP)
                    onTapPlaySound?.invoke(emoticon.soundEffect)
                    onClick?.invoke()
                }
            } else base
        }

    Box(
        modifier = effectiveModifier
            .size(size)
            .graphicsLayer {
                scaleX = snapshot.scaleX
                scaleY = snapshot.scaleY
                rotationZ = snapshot.rotationDeg
                translationY = snapshot.offsetYFraction * this.size.height
                alpha = snapshot.alpha
            },
        contentAlignment = Alignment.Center,
    ) {
        QazEmoticonSticker(
            emoticon = emoticon,
            size = size,
            materialStyle = materialStyle,
            frameSnapshot = snapshot,
        )
    }
}

/**
 * Vector Canvas sticker rendering QAZ Nebula Glass, collectible Enamel Pin badges, or
 * lightweight Classic Static glyphs inside Messenger & QAZ Companion (Roadmap 202, 226-228).
 */
@Composable
fun QazEmoticonSticker(
    emoticon: QazEmoticon,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    materialStyle: StickerMaterialStyle = StickerMaterialStyle.NEBULA_GLASS,
    frameSnapshot: StickerFrameSnapshot? = null,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h / 2f)
        val r = minOf(w, h) * 0.45f
        val rimPulse = frameSnapshot?.rimPulse ?: 0f
        val sheenPhase = frameSnapshot?.sheenPhase ?: -1f

        when (materialStyle) {
            StickerMaterialStyle.NEBULA_GLASS -> {
                // Clear glass sphere + deep indigo core + localized Fresnel rim (Roadmap 226)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            emoticon.enamelBg.copy(alpha = 0.92f),
                            Color(0xFF070C1E),
                            emoticon.primaryColor.copy(alpha = 0.28f + rimPulse * 0.25f),
                        ),
                        center = c,
                        radius = r * 1.1f,
                    ),
                    radius = r,
                    center = c,
                )
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            emoticon.primaryColor,
                            emoticon.secondaryColor,
                            QazCyan.copy(alpha = 0.85f),
                            emoticon.primaryColor,
                        ),
                        center = c,
                    ),
                    radius = r,
                    center = c,
                    style = Stroke(width = w * (0.075f + rimPulse * 0.03f)),
                )
            }
            StickerMaterialStyle.ENAMEL_PIN -> {
                // Original QAZ collectible circular enamel pin badge: metallic outer bezel, recessed
                // colored enamel dish, inner metallic hairline (Roadmap 227, 228)
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFE4F2FF), Color(0xFF6B7B99), Color(0xFFD6E4FF)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    ),
                    radius = r * 1.03f,
                    center = c,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            emoticon.primaryColor.copy(alpha = 0.32f),
                            emoticon.enamelBg,
                        ),
                        center = Offset(w * 0.35f, h * 0.30f),
                        radius = r * 1.2f,
                    ),
                    radius = r * 0.88f,
                    center = c,
                )
                drawCircle(
                    color = emoticon.secondaryColor.copy(alpha = 0.85f),
                    radius = r * 0.88f,
                    center = c,
                    style = Stroke(width = (w * 0.038f).coerceAtLeast(1.1f)),
                )
            }
            StickerMaterialStyle.STATIC_CLASSIC -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(emoticon.primaryColor.copy(alpha = 0.35f), Color(0xFF0A1026)),
                        center = Offset(w * 0.35f, h * 0.3f),
                        radius = r * 1.4f,
                    ),
                    radius = r,
                    center = c,
                )
                drawCircle(
                    brush = Brush.linearGradient(listOf(emoticon.primaryColor, emoticon.secondaryColor)),
                    radius = r,
                    center = c,
                    style = Stroke(width = w * 0.08f),
                )
            }
        }

        val strokeW = (w * 0.072f).coerceAtLeast(1.6f)
        if (emoticon.customShape != null) {
            drawCustomVectorShape(emoticon.customShape, w, h, c, r, strokeW, emoticon.secondaryColor)
        } else {
            drawBuiltInEmoticonGlyph(emoticon, w, h, c, r, strokeW)
        }

        // Front specular softbox highlight + optional reactive sheen sweep
        if (materialStyle != StickerMaterialStyle.STATIC_CLASSIC) {
            drawArc(
                color = Color.White.copy(alpha = 0.42f),
                startAngle = 205f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.82f, c.y - r * 0.82f),
                size = Size(r * 1.64f, r * 1.64f),
                style = Stroke(width = (w * 0.055f).coerceAtLeast(1.2f), cap = StrokeCap.Round),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = (w * 0.035f).coerceAtLeast(1.2f),
                center = Offset(c.x + r * 0.52f, c.y + r * 0.55f),
            )
        }
        if (sheenPhase in -0.5f..1.5f) {
            val sx = w * sheenPhase
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                    start = Offset(sx - w * 0.2f, 0f),
                    end = Offset(sx + w * 0.2f, h),
                ),
                start = Offset(sx - w * 0.14f, h * 0.12f),
                end = Offset(sx + w * 0.14f, h * 0.88f),
                strokeWidth = w * 0.16f,
                cap = StrokeCap.Round,
            )
        }
        if (rimPulse > 0.02f) {
            drawCircle(
                color = emoticon.primaryColor.copy(alpha = (rimPulse * 0.55f).coerceIn(0f, 0.7f)),
                radius = r * (1.02f + rimPulse * 0.08f),
                center = c,
                style = Stroke(width = (w * 0.045f).coerceAtLeast(1.2f)),
            )
        }
    }
}

private fun DrawScope.drawCustomVectorShape(
    shape: CustomVectorShape,
    w: Float,
    h: Float,
    c: Offset,
    r: Float,
    strokeW: Float,
    accent: Color,
) {
    when (shape) {
        CustomVectorShape.CIRCLE -> {
            drawCircle(Color.White, radius = r * 0.44f, center = c, style = Stroke(width = strokeW))
            drawCircle(accent, radius = r * 0.16f, center = c)
        }
        CustomVectorShape.DIAMOND -> {
            val p = Path().apply {
                moveTo(c.x, c.y - r * 0.54f)
                lineTo(c.x + r * 0.46f, c.y)
                lineTo(c.x, c.y + r * 0.54f)
                lineTo(c.x - r * 0.46f, c.y)
                close()
            }
            drawPath(p, color = accent.copy(alpha = 0.28f))
            drawPath(p, color = Color.White, style = Stroke(width = strokeW))
        }
        CustomVectorShape.STAR -> {
            val p = Path().apply {
                for (i in 0 until 8) {
                    val rad = if (i % 2 == 0) r * 0.56f else r * 0.24f
                    val ang = (i * 45.0 - 90.0) * PI / 180.0
                    val x = c.x + (cos(ang) * rad).toFloat()
                    val y = c.y + (sin(ang) * rad).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(p, color = Color.White, style = Stroke(width = strokeW))
        }
        CustomVectorShape.HEXAGON -> {
            val p = Path().apply {
                for (i in 0 until 6) {
                    val ang = (i * 60.0 - 30.0) * PI / 180.0
                    val x = c.x + (cos(ang) * r * 0.52f).toFloat()
                    val y = c.y + (sin(ang) * r * 0.52f).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(p, color = Color.White, style = Stroke(width = strokeW))
            drawCircle(accent, radius = r * 0.14f, center = c)
        }
        CustomVectorShape.SHIELD -> {
            val p = Path().apply {
                moveTo(c.x, h * 0.23f)
                lineTo(w * 0.72f, h * 0.35f)
                lineTo(w * 0.67f, h * 0.62f)
                lineTo(c.x, h * 0.77f)
                lineTo(w * 0.33f, h * 0.62f)
                lineTo(w * 0.28f, h * 0.35f)
                close()
            }
            drawPath(p, color = Color.White, style = Stroke(width = strokeW))
        }
        CustomVectorShape.BOLT -> {
            val p = Path().apply {
                moveTo(w * 0.54f, h * 0.22f)
                lineTo(w * 0.34f, h * 0.52f)
                lineTo(w * 0.50f, h * 0.52f)
                lineTo(w * 0.44f, h * 0.78f)
                lineTo(w * 0.66f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.46f)
                close()
            }
            drawPath(p, color = accent.copy(alpha = 0.4f))
            drawPath(p, color = Color.White, style = Stroke(width = strokeW))
        }
        CustomVectorShape.CROWN -> {
            val p = Path().apply {
                moveTo(w * 0.25f, h * 0.66f)
                lineTo(w * 0.30f, h * 0.38f)
                lineTo(w * 0.43f, h * 0.52f)
                lineTo(c.x, h * 0.28f)
                lineTo(w * 0.57f, h * 0.52f)
                lineTo(w * 0.70f, h * 0.38f)
                lineTo(w * 0.75f, h * 0.66f)
                close()
            }
            drawPath(p, color = Color.White, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        CustomVectorShape.HEART -> {
            val p = Path().apply {
                moveTo(c.x, h * 0.75f)
                lineTo(w * 0.25f, h * 0.45f)
                lineTo(w * 0.37f, h * 0.29f)
                lineTo(c.x, h * 0.40f)
                lineTo(w * 0.63f, h * 0.29f)
                lineTo(w * 0.75f, h * 0.45f)
                close()
            }
            drawPath(p, color = accent.copy(alpha = 0.35f))
            drawPath(p, color = Color.White, style = Stroke(width = strokeW))
        }
    }
}

private fun DrawScope.drawBuiltInEmoticonGlyph(
    emoticon: QazEmoticon,
    w: Float,
    h: Float,
    c: Offset,
    r: Float,
    strokeW: Float,
) {
    when (emoticon.glyph) {
        EmoticonGlyph.HAPPY -> {
            drawCircle(Color.White, radius = w * 0.055f, center = Offset(w * 0.36f, h * 0.42f))
            drawCircle(Color.White, radius = w * 0.055f, center = Offset(w * 0.64f, h * 0.42f))
            drawArc(
                color = emoticon.secondaryColor,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.30f, h * 0.40f),
                size = Size(w * 0.40f, h * 0.30f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
        }
        EmoticonGlyph.CYBER_WINK -> {
            drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.36f, h * 0.42f))
            drawLine(Color.White, Offset(w * 0.56f, h * 0.42f), Offset(w * 0.70f, h * 0.42f), strokeW, StrokeCap.Round)
            drawArc(
                color = Color.White,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.32f, h * 0.42f),
                size = Size(w * 0.36f, h * 0.28f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
        }
        EmoticonGlyph.CAT -> {
            val ears = Path().apply {
                moveTo(w * 0.25f, h * 0.45f); lineTo(w * 0.30f, h * 0.22f); lineTo(w * 0.44f, h * 0.36f)
                moveTo(w * 0.56f, h * 0.36f); lineTo(w * 0.70f, h * 0.22f); lineTo(w * 0.75f, h * 0.45f)
            }
            drawPath(ears, color = emoticon.secondaryColor, style = Stroke(width = strokeW, cap = StrokeCap.Round))
            drawCircle(QazMagenta, radius = w * 0.055f, center = Offset(w * 0.38f, h * 0.52f))
            drawCircle(QazMagenta, radius = w * 0.055f, center = Offset(w * 0.62f, h * 0.52f))
            drawCircle(Color.White, radius = w * 0.035f, center = Offset(w * 0.50f, h * 0.62f))
        }
        EmoticonGlyph.SPARKLE -> {
            val star = Path().apply {
                moveTo(c.x, h * 0.20f); lineTo(w * 0.58f, h * 0.42f); lineTo(w * 0.80f, c.y)
                lineTo(w * 0.58f, h * 0.58f); lineTo(c.x, h * 0.80f); lineTo(w * 0.42f, h * 0.58f)
                lineTo(w * 0.20f, c.y); lineTo(w * 0.42f, h * 0.42f); close()
            }
            drawPath(star, color = Color.White, style = Stroke(width = strokeW))
        }
        EmoticonGlyph.DEV_CODE -> {
            val p = Path().apply {
                moveTo(w * 0.38f, h * 0.36f); lineTo(w * 0.25f, c.y); lineTo(w * 0.38f, h * 0.64f)
                moveTo(w * 0.62f, h * 0.36f); lineTo(w * 0.75f, c.y); lineTo(w * 0.62f, h * 0.64f)
                moveTo(w * 0.54f, h * 0.32f); lineTo(w * 0.46f, h * 0.68f)
            }
            drawPath(p, color = Color.White, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        EmoticonGlyph.MUSIC -> {
            drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.38f, h * 0.66f))
            drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.62f, h * 0.60f))
            val notes = Path().apply {
                moveTo(w * 0.44f, h * 0.65f); lineTo(w * 0.44f, h * 0.32f)
                lineTo(w * 0.68f, h * 0.28f); lineTo(w * 0.68f, h * 0.59f)
            }
            drawPath(notes, color = Color.White, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        EmoticonGlyph.SHIELD -> {
            val shield = Path().apply {
                moveTo(c.x, h * 0.22f); lineTo(w * 0.72f, h * 0.34f); lineTo(w * 0.68f, h * 0.62f)
                lineTo(c.x, h * 0.78f); lineTo(w * 0.32f, h * 0.62f); lineTo(w * 0.28f, h * 0.34f); close()
            }
            drawPath(shield, color = Color.White, style = Stroke(width = strokeW))
        }
        EmoticonGlyph.IDEA, EmoticonGlyph.ROCKET -> {
            drawCircle(Color.White, radius = r * 0.38f, center = c, style = Stroke(width = strokeW))
            drawLine(emoticon.secondaryColor, Offset(c.x, h * 0.16f), Offset(c.x, h * 0.30f), strokeW, StrokeCap.Round)
            drawLine(emoticon.secondaryColor, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.34f, h * 0.34f), strokeW, StrokeCap.Round)
            drawLine(emoticon.secondaryColor, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.66f, h * 0.34f), strokeW, StrokeCap.Round)
        }
        EmoticonGlyph.ANDROID -> {
            drawArc(emoticon.primaryColor, 180f, 180f, true, Offset(w * 0.28f, h * 0.32f), Size(w * 0.44f, h * 0.42f))
            drawCircle(Color.Black, radius = w * 0.045f, center = Offset(w * 0.42f, h * 0.45f))
            drawCircle(Color.Black, radius = w * 0.045f, center = Offset(w * 0.58f, h * 0.45f))
        }
        EmoticonGlyph.ALERT -> {
            val tri = Path().apply {
                moveTo(c.x, h * 0.23f); lineTo(w * 0.76f, h * 0.72f); lineTo(w * 0.24f, h * 0.72f); close()
            }
            drawPath(tri, color = emoticon.secondaryColor, style = Stroke(width = strokeW))
            drawLine(Color.White, Offset(c.x, h * 0.39f), Offset(c.x, h * 0.56f), strokeW, StrokeCap.Round)
            drawCircle(Color.White, radius = w * 0.04f, center = Offset(c.x, h * 0.65f))
        }
        EmoticonGlyph.HEART_GEM -> {
            val gem = Path().apply {
                moveTo(c.x, h * 0.76f); lineTo(w * 0.24f, h * 0.44f); lineTo(w * 0.37f, h * 0.27f)
                lineTo(c.x, h * 0.38f); lineTo(w * 0.63f, h * 0.27f); lineTo(w * 0.76f, h * 0.44f); close()
            }
            drawPath(gem, color = Color.White, style = Stroke(width = strokeW))
        }
        EmoticonGlyph.COFFEE_CODE -> {
            drawRect(Color.White, Offset(w * 0.30f, h * 0.42f), Size(w * 0.34f, h * 0.30f), style = Stroke(width = strokeW))
            drawArc(emoticon.secondaryColor, -90f, 180f, false, Offset(w * 0.58f, h * 0.46f), Size(w * 0.14f, h * 0.20f), style = Stroke(width = strokeW))
            drawLine(emoticon.secondaryColor, Offset(w * 0.39f, h * 0.26f), Offset(w * 0.39f, h * 0.36f), strokeW, StrokeCap.Round)
            drawLine(emoticon.secondaryColor, Offset(w * 0.52f, h * 0.24f), Offset(w * 0.52f, h * 0.36f), strokeW, StrokeCap.Round)
        }
        EmoticonGlyph.TERMINAL_SKULL -> {
            drawCircle(Color.White, radius = w * 0.20f, center = Offset(c.x, h * 0.45f), style = Stroke(width = strokeW))
            drawCircle(emoticon.secondaryColor, radius = w * 0.045f, center = Offset(w * 0.43f, h * 0.44f))
            drawCircle(emoticon.secondaryColor, radius = w * 0.045f, center = Offset(w * 0.57f, h * 0.44f))
            drawLine(Color.White, Offset(w * 0.40f, h * 0.68f), Offset(w * 0.60f, h * 0.68f), strokeW, StrokeCap.Round)
        }
        EmoticonGlyph.AUDIO_WAVE -> {
            listOf(0.24f, 0.46f, 0.34f, 0.52f, 0.28f).forEachIndexed { idx, frac ->
                val x = w * (0.28f + idx * 0.11f)
                val half = h * frac * 0.5f
                drawLine(
                    color = if (idx % 2 == 0) Color.White else emoticon.secondaryColor,
                    start = Offset(x, c.y - half),
                    end = Offset(x, c.y + half),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )
            }
        }
        EmoticonGlyph.SLEEP_Z -> {
            val z = Path().apply {
                moveTo(w * 0.33f, h * 0.34f); lineTo(w * 0.65f, h * 0.34f)
                lineTo(w * 0.33f, h * 0.66f); lineTo(w * 0.67f, h * 0.66f)
            }
            drawPath(z, color = Color.White, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        EmoticonGlyph.PENGUIN_TUX -> {
            drawCircle(Color.White, radius = w * 0.18f, center = Offset(c.x, h * 0.46f), style = Stroke(width = strokeW))
            drawCircle(Color.White, radius = w * 0.04f, center = Offset(w * 0.44f, h * 0.42f))
            drawCircle(Color.White, radius = w * 0.04f, center = Offset(w * 0.56f, h * 0.42f))
            val beak = Path().apply {
                moveTo(w * 0.43f, h * 0.52f); lineTo(w * 0.57f, h * 0.52f); lineTo(c.x, h * 0.61f); close()
            }
            drawPath(beak, color = QazAmber)
        }
        EmoticonGlyph.GEM_CROWN -> {
            val crown = Path().apply {
                moveTo(w * 0.24f, h * 0.66f); lineTo(w * 0.28f, h * 0.36f); lineTo(w * 0.42f, h * 0.52f)
                lineTo(c.x, h * 0.28f); lineTo(w * 0.58f, h * 0.52f); lineTo(w * 0.72f, h * 0.36f)
                lineTo(w * 0.76f, h * 0.66f); close()
            }
            drawPath(crown, color = Color.White, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        EmoticonGlyph.LOOP_INF -> {
            drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.38f, c.y), style = Stroke(width = strokeW))
            drawCircle(emoticon.secondaryColor, radius = w * 0.14f, center = Offset(w * 0.62f, c.y), style = Stroke(width = strokeW))
        }
        EmoticonGlyph.BRAIN_NET -> {
            val n1 = Offset(w * 0.32f, h * 0.36f); val n2 = Offset(w * 0.68f, h * 0.36f)
            val n3 = Offset(w * 0.32f, h * 0.64f); val n4 = Offset(w * 0.68f, h * 0.64f)
            drawLine(emoticon.secondaryColor, n1, n2, strokeW); drawLine(emoticon.secondaryColor, n1, n4, strokeW)
            drawLine(emoticon.secondaryColor, n2, n3, strokeW); drawLine(emoticon.secondaryColor, n3, n4, strokeW)
            listOf(n1, n2, n3, n4, c).forEach { drawCircle(Color.White, radius = w * 0.055f, center = it) }
        }
        EmoticonGlyph.CHIP_CPU -> {
            drawRoundRect(Color.White, Offset(w * 0.32f, h * 0.32f), Size(w * 0.36f, h * 0.36f), CornerRadius(w * 0.05f, w * 0.05f), style = Stroke(width = strokeW))
            drawCircle(emoticon.secondaryColor, radius = w * 0.08f, center = c)
        }
        EmoticonGlyph.FLOPPY_SAVE -> {
            drawRect(Color.White, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.44f), style = Stroke(width = strokeW))
            drawRect(emoticon.secondaryColor, Offset(w * 0.37f, h * 0.28f), Size(w * 0.26f, h * 0.16f))
        }
        EmoticonGlyph.SIGNAL_WIFI -> {
            drawCircle(Color.White, radius = w * 0.06f, center = Offset(c.x, h * 0.68f))
            drawArc(emoticon.secondaryColor, 225f, 90f, false, Offset(w * 0.32f, h * 0.44f), Size(w * 0.36f, h * 0.36f), style = Stroke(width = strokeW, cap = StrokeCap.Round))
            drawArc(Color.White, 225f, 90f, false, Offset(w * 0.22f, h * 0.30f), Size(w * 0.56f, h * 0.56f), style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        EmoticonGlyph.LOCK_VAULT -> {
            drawRoundRect(Color.White, Offset(w * 0.30f, h * 0.46f), Size(w * 0.40f, h * 0.28f), CornerRadius(w * 0.06f, w * 0.06f), style = Stroke(width = strokeW))
            drawArc(emoticon.secondaryColor, 180f, 180f, false, Offset(w * 0.37f, h * 0.26f), Size(w * 0.26f, h * 0.28f), style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
    }
}

private enum class StickerQuickFilter { CATEGORY, FAVORITES, RECENT, CUSTOM }

@Composable
fun QazEmoticonPickerRow(
    selectedId: String?,
    onSelect: (QazEmoticon) -> Unit,
    modifier: Modifier = Modifier,
    customPacks: List<QazStickerPackManifest> = emptyList(),
    favoriteIds: List<String> = emptyList(),
    recentIds: List<String> = emptyList(),
    materialStyle: StickerMaterialStyle = StickerMaterialStyle.NEBULA_GLASS,
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    animationsEnabled: Boolean = true,
    speedOverrides: Map<String, StickerSpeedPreset> = emptyMap(),
    intensityOverrides: Map<String, StickerIntensityPreset> = emptyMap(),
    onToggleFavorite: ((String) -> Unit)? = null,
    onCopyKaomoji: ((QazEmoticon) -> Unit)? = null,
    onCycleSpeed: ((String) -> Unit)? = null,
    onCycleIntensity: ((String) -> Unit)? = null,
    onPlayStickerSound: ((QazSoundEffect?) -> Unit)? = null,
    onOpenStudio: (() -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    var selectedCategory by remember { mutableStateOf(EmoticonCategory.ALL) }
    var quickFilter by remember { mutableStateOf(StickerQuickFilter.CATEGORY) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var previewSticker by remember { mutableStateOf<QazEmoticon?>(null) }
    var previewAnimState by remember { mutableStateOf(StickerAnimationState.REVEAL) }
    var previewToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedId) {
        if (selectedId == null) {
            previewSticker = null
        }
    }

    val allStickers = remember(customPacks) { QazEmoticonCatalog.allAvailable(customPacks) }
    val filtered = remember(selectedCategory, quickFilter, searchQuery, customPacks, favoriteIds, recentIds) {
        val base = when (quickFilter) {
            StickerQuickFilter.FAVORITES -> allStickers.filter { it.id in favoriteIds }
            StickerQuickFilter.RECENT -> recentIds.mapNotNull { id -> allStickers.firstOrNull { it.id == id } }
            StickerQuickFilter.CUSTOM -> customPacks.flatMap { p -> p.entries.map { QazEmoticonCatalog.fromCustomEntry(it, p.packId, p.version) } }
            StickerQuickFilter.CATEGORY -> QazEmoticonCatalog.search(searchQuery, selectedCategory, customPacks)
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty() || quickFilter == StickerQuickFilter.CATEGORY) base
        else base.filter { e ->
            e.label.lowercase().contains(q) || e.kaomoji.lowercase().contains(q) ||
                e.keywords.any { it.lowercase().contains(q) }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (searchExpanded) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search stickers, mood, keyword...", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("emoticon_search_input"),
            )
        }

        // Category + Favorites/Recent/Custom + compact Search & Studio chips (Roadmap 215-217, 219)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmoticonCategory.entries.forEach { cat ->
                val active = quickFilter == StickerQuickFilter.CATEGORY && cat == selectedCategory
                Surface(
                    color = if (active) QazCyan.copy(alpha = 0.22f) else QazSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (active) QazCyan else QazBorder),
                    modifier = Modifier
                        .clickable {
                            quickFilter = StickerQuickFilter.CATEGORY
                            selectedCategory = cat
                        }
                        .testTag("emoticon_cat_${cat.name.lowercase()}"),
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            listOf(
                Triple(StickerQuickFilter.FAVORITES, "★${favoriteIds.size}", "emoticon_cat_favorites"),
                Triple(StickerQuickFilter.RECENT, "Recent", "emoticon_cat_recent"),
                Triple(StickerQuickFilter.CUSTOM, "Custom", "emoticon_cat_custom"),
            ).forEach { (flt, lbl, tag) ->
                val active = quickFilter == flt
                Surface(
                    color = if (active) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (active) QazMagenta else QazBorder),
                    modifier = Modifier
                        .clickable { quickFilter = flt }
                        .testTag(tag),
                ) {
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    )
                }
            }
            Surface(
                color = if (searchExpanded) QazCyan.copy(alpha = 0.2f) else QazSurface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (searchExpanded) QazCyan else QazBorder),
                modifier = Modifier
                    .clickable {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) searchQuery = ""
                    }
                    .testTag("emoticon_search_toggle"),
            ) {
                Text(
                    text = if (searchExpanded) "× Find" else "Find",
                    style = MaterialTheme.typography.labelSmall,
                    color = QazCyan,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                )
            }
            if (onOpenStudio != null) {
                Surface(
                    color = QazAmber.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazAmber),
                    modifier = Modifier
                        .clickable(onClick = onOpenStudio)
                        .testTag("emoticon_open_studio_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Open Sticker Studio", tint = QazAmber, modifier = Modifier.size(13.dp))
                        Text("Studio", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                    }
                }
            }
        }

        // Compact Tap-to-Preview strip with small-size 20dp legibility preview, favorite, copy kaomoji & speed/intensity (Roadmap 213-215, 223, 225)
        previewSticker?.let { p ->
            val isFav = p.id in favoriteIds
            val spd = speedOverrides[p.id] ?: StickerSpeedPreset.NORMAL
            val inten = intensityOverrides[p.id] ?: StickerIntensityPreset.STANDARD
            Surface(
                color = QazTerminalBg.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, p.primaryColor.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("emoticon_preview_panel"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QazAnimatedSticker(
                        emoticon = p,
                        size = 34.dp,
                        materialStyle = materialStyle,
                        motionPolicy = motionPolicy,
                        animationsEnabled = animationsEnabled,
                        animationState = previewAnimState,
                        triggerToken = previewToken,
                        speedPreset = spd,
                        intensityPreset = inten,
                        onTapPlaySound = onPlayStickerSound,
                        modifier = Modifier.testTag("emoticon_preview_sticker"),
                    )
                    QazEmoticonSticker(
                        emoticon = p,
                        size = 20.dp,
                        materialStyle = materialStyle,
                        modifier = Modifier.testTag("emoticon_small_preview"),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${p.label} ${p.kaomoji}",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.primaryColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (onCycleSpeed != null) {
                                Text(
                                    text = "Spd:${spd.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazCyan,
                                    modifier = Modifier
                                        .clickable {
                                            onCycleSpeed(p.id)
                                            previewAnimState = StickerAnimationState.TAP
                                            previewToken++
                                        }
                                        .testTag("emoticon_preview_speed_btn"),
                                )
                            }
                            if (onCycleIntensity != null) {
                                Text(
                                    text = "· Int:${inten.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazEmerald,
                                    modifier = Modifier
                                        .clickable {
                                            onCycleIntensity(p.id)
                                            previewAnimState = StickerAnimationState.TAP
                                            previewToken++
                                        }
                                        .testTag("emoticon_preview_intensity_btn"),
                                )
                            }
                        }
                    }
                    if (onToggleFavorite != null) {
                        IconButton(
                            onClick = { onToggleFavorite(p.id) },
                            modifier = Modifier.size(32.dp).testTag("emoticon_preview_fav_btn"),
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isFav) "Remove Favorite Sticker" else "Add Favorite Sticker",
                                tint = if (isFav) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(p.kaomoji))
                            onCopyKaomoji?.invoke(p)
                        },
                        modifier = Modifier.size(32.dp).testTag("emoticon_copy_kaomoji_btn"),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Kaomoji ${p.kaomoji}", tint = QazCyan, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Sticker ribbon
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (filtered.isEmpty()) {
                Text(
                    text = "No matching stickers. Try All or create one in Studio.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                )
            } else {
                filtered.forEach { emo ->
                    val selected = emo.id == selectedId
                    Surface(
                        color = if (selected) emo.primaryColor.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) emo.primaryColor else QazBorder),
                        modifier = Modifier
                            .clickable {
                                previewAnimState = if (previewSticker?.id == emo.id) {
                                    StickerAnimationState.TAP
                                } else {
                                    StickerAnimationState.REVEAL
                                }
                                previewSticker = emo
                                previewToken++
                                onPlayStickerSound?.invoke(emo.soundEffect)
                                onSelect(emo)
                            }
                            .semantics {
                                contentDescription = "${emo.label} sticker (${emo.kaomoji}). Tap to preview and attach."
                            }
                            .testTag("emoticon_pick_${emo.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            QazEmoticonSticker(
                                emoticon = emo,
                                size = 28.dp,
                                materialStyle = materialStyle,
                            )
                            Text(
                                text = emo.kaomoji,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) emo.primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
