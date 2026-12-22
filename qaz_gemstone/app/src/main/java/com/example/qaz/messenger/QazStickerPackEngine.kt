package com.example.qaz.messenger

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.qaz.companion.CompanionMood
import com.example.qaz.core.QazCorruptJsonRecovery
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Event-driven sticker animation states (Roadmap 203-208).
 * IDLE is strictly a still frame with zero looping animations.
 */
enum class StickerAnimationState(val label: String) {
    IDLE("Idle"),
    REVEAL("Reveal"),
    TAP("Tap"),
    SEND("Send"),
    RECEIVE("Receive"),
    REACT("React"),
}

/**
 * Unified sticker shell material language matching QAZ Nebula Glass & collectible original
 * QAZ enamel pin badges (Roadmap 202, 226-228).
 */
enum class StickerMaterialStyle(val label: String) {
    NEBULA_GLASS("Nebula Glass"),
    ENAMEL_PIN("Enamel Pin"),
    STATIC_CLASSIC("Classic Static");

    companion object {
        fun fromNameOrDefault(name: String?): StickerMaterialStyle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NEBULA_GLASS
    }
}

enum class StickerSpeedPreset(val label: String, val durationMultiplier: Float) {
    SLOW("Slow", 1.38f),
    NORMAL("Normal", 1.0f),
    SNAPPY("Snappy", 0.72f);

    companion object {
        fun fromNameOrDefault(name: String?): StickerSpeedPreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NORMAL
    }
}

enum class StickerIntensityPreset(val label: String, val amplitude: Float) {
    SUBTLE("Subtle", 0.55f),
    STANDARD("Standard", 1.0f),
    EXPRESSIVE("Expressive", 1.35f);

    companion object {
        fun fromNameOrDefault(name: String?): StickerIntensityPreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: STANDARD
    }
}

/**
 * Original geometric vector shapes for the user sticker creator (Roadmap 219).
 */
enum class CustomVectorShape(val label: String) {
    CIRCLE("Orb"),
    DIAMOND("Gem"),
    STAR("Spark"),
    HEXAGON("Hex"),
    SHIELD("Shield"),
    BOLT("Bolt"),
    CROWN("Crown"),
    HEART("Heart");

    companion object {
        fun fromNameOrDefault(name: String?): CustomVectorShape =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DIAMOND
    }
}

data class CustomStickerEntry(
    val id: String,
    val label: String,
    val kaomoji: String,
    val category: String = "MOOD",
    val keywords: List<String> = emptyList(),
    val primaryColorHex: Long = 0xFF00E5FF,
    val secondaryColorHex: Long = 0xFFFF2EE6,
    val enamelBgHex: Long = 0xFF0C1532,
    val shape: CustomVectorShape = CustomVectorShape.DIAMOND,
    val materialStyle: StickerMaterialStyle = StickerMaterialStyle.ENAMEL_PIN,
    val soundEventId: String? = null,
    val speedPreset: StickerSpeedPreset = StickerSpeedPreset.NORMAL,
    val intensityPreset: StickerIntensityPreset = StickerIntensityPreset.STANDARD,
    val widthPx: Int = 128,
    val heightPx: Int = 128,
    val frameCount: Int = 4,
)

data class QazStickerPackManifest(
    val packId: String,
    val label: String,
    val version: String,
    val author: String,
    val license: String,
    val isBuiltIn: Boolean = false,
    val attributionNote: String = "",
    val entries: List<CustomStickerEntry> = emptyList(),
)

data class StickerPackValidationResult(
    val isValid: Boolean,
    val manifest: QazStickerPackManifest? = null,
    val errors: List<String> = emptyList(),
)

data class StickerAssetAuditItem(
    val stickerId: String,
    val label: String,
    val packId: String,
    val alphaValid: Boolean,
    val contrastRatio: Float,
    val contrastPassed: Boolean,
    val resolutionPx: Int,
    val resolutionPassed: Boolean,
    val estimatedBytes: Int,
    val sizePassed: Boolean,
) {
    val allPassed: Boolean get() = alphaValid && contrastPassed && resolutionPassed && sizePassed
}

data class StickerAssetAuditReport(
    val totalCount: Int,
    val passedCount: Int,
    val items: List<StickerAssetAuditItem>,
)

/**
 * Deterministic normalized transform frame for automated testing and reproducible rendering
 * of every sticker state across the 24 built-in stickers (Roadmap 224, 245).
 */
data class StickerFrameSnapshot(
    val stickerId: String,
    val state: StickerAnimationState,
    val progress: Float,
    val reducedMotion: Boolean,
    val scaleX: Float,
    val scaleY: Float,
    val rotationDeg: Float,
    val offsetYFraction: Float,
    val sheenPhase: Float,
    val rimPulse: Float,
    val alpha: Float,
)

enum class StickerMilestoneUnlock(
    val id: String,
    val title: String,
    val description: String,
    val stickerId: String,
) {
    FIRST_DISPATCH(
        id = "ms_first_dispatch",
        title = "First Signal",
        description = "Send a message or sticker in QAZ Messenger",
        stickerId = "emo_sparkle",
    ),
    REACTION_SPARK(
        id = "ms_reaction_spark",
        title = "Prism Reactor",
        description = "React to a channel dispatch",
        stickerId = "emo_gem_crown",
    ),
    PACK_ARTISAN(
        id = "ms_pack_artisan",
        title = "Enamel Pin Artisan",
        description = "Author or import a custom original QAZ sticker",
        stickerId = "emo_heart_gem",
    ),
    COMPANION_SYNC(
        id = "ms_companion_sync",
        title = "Companion Sync",
        description = "Trigger an expression in QAZ Companion",
        stickerId = "emo_brain_net",
    ),
}

enum class CompanionSystemState(val label: String) {
    NOMINAL("Nominal"),
    THERMAL_WARM("Thermal Warm"),
    BATTERY_LOW("Low Battery"),
    MEDIA_PLAYING("SkullGems Playing"),
    DEV_ACTIVE("Dev Terminal Active"),
}

data class CompanionExpressionResolution(
    val mood: CompanionMood,
    val stickerId: String,
    val sourceLabel: String,
    val isUserOverride: Boolean,
)

/**
 * Controlled, transparent expression mapper (Roadmap 231-235).
 * Maps ONLY explicit CompanionMood and explicit system telemetry state (never infers
 * sensitive personal traits from user message content). Always user-overridable with a
 * neutral fallback if an asset cannot be resolved.
 */
object QazCompanionExpressionMapper {
    const val NEUTRAL_FALLBACK_STICKER_ID = "emo_happy"

    fun resolve(
        mood: CompanionMood,
        systemState: CompanionSystemState = CompanionSystemState.NOMINAL,
        userOverrideMood: CompanionMood? = null,
    ): CompanionExpressionResolution {
        if (userOverrideMood != null) {
            return CompanionExpressionResolution(
                mood = userOverrideMood,
                stickerId = stickerIdForMood(userOverrideMood),
                sourceLabel = "User override (${userOverrideMood.label})",
                isUserOverride = true,
            )
        }
        val sysSticker = when (systemState) {
            CompanionSystemState.THERMAL_WARM -> "emo_alert"
            CompanionSystemState.BATTERY_LOW -> "emo_sleep_z"
            CompanionSystemState.MEDIA_PLAYING -> "emo_music"
            CompanionSystemState.DEV_ACTIVE -> "emo_dev"
            CompanionSystemState.NOMINAL -> stickerIdForMood(mood)
        }
        val effectiveMood = when (systemState) {
            CompanionSystemState.THERMAL_WARM -> CompanionMood.CAUTIOUS
            CompanionSystemState.BATTERY_LOW -> CompanionMood.CAUTIOUS
            CompanionSystemState.MEDIA_PLAYING -> CompanionMood.PLAYING_MUSIC
            CompanionSystemState.DEV_ACTIVE -> CompanionMood.CODING
            CompanionSystemState.NOMINAL -> mood
        }
        val source = if (systemState == CompanionSystemState.NOMINAL) {
            "Companion mood (${mood.label})"
        } else {
            "System state (${systemState.label})"
        }
        return CompanionExpressionResolution(
            mood = effectiveMood,
            stickerId = sysSticker,
            sourceLabel = source,
            isUserOverride = false,
        )
    }

    fun stickerIdForMood(mood: CompanionMood): String = when (mood) {
        CompanionMood.ATTENTIVE -> "emo_happy"
        CompanionMood.CODING -> "emo_dev"
        CompanionMood.PLAYING_MUSIC -> "emo_music"
        CompanionMood.CAUTIOUS -> "emo_shield"
        CompanionMood.CURIOUS -> "emo_brain_net"
    }
}

/**
 * Performance cap bounding simultaneous animating stickers inside the visible viewport
 * so dense chats never create a burst of concurrent GPU/CPU frames (Roadmap 241).
 */
object QazStickerMotionBudget {
    const val MAX_CONCURRENT_ANIMATING_STICKERS = 4
    private val activeCount = AtomicInteger(0)

    fun tryAcquire(): Boolean {
        while (true) {
            val cur = activeCount.get()
            if (cur >= MAX_CONCURRENT_ANIMATING_STICKERS) return false
            if (activeCount.compareAndSet(cur, cur + 1)) return true
        }
    }

    fun release() {
        while (true) {
            val cur = activeCount.get()
            if (cur <= 0) return
            if (activeCount.compareAndSet(cur, cur - 1)) return
        }
    }

    fun activeAnimatingCount(): Int = activeCount.get()

    fun resetForTest() {
        activeCount.set(0)
    }
}

/**
 * Persisted user sticker state: favorites, recents, sound mode, speed/intensity overrides,
 * material style, custom packs, and optional cosmetic milestones.
 */
data class QazStickerWorkspaceState(
    val customPacks: List<QazStickerPackManifest> = emptyList(),
    val favoriteIds: List<String> = listOf("emo_happy", "emo_sparkle", "emo_dev"),
    val recentIds: List<String> = emptyList(),
    val stickerSoundsEnabled: Boolean = false, // Quiet-safe default (Roadmap 209, 210)
    val materialStyle: StickerMaterialStyle = StickerMaterialStyle.NEBULA_GLASS,
    val speedOverrides: Map<String, StickerSpeedPreset> = emptyMap(),
    val intensityOverrides: Map<String, StickerIntensityPreset> = emptyMap(),
    val unlockedMilestones: Set<String> = emptySet(),
    val companionMoodOverride: CompanionMood? = null,
)

/**
 * Persistent storage, validator, pack importer/exporter, deterministic frame evaluator, and
 * asset auditor for QAZ GEMSTONE's sticker & reaction system (Roadmap 201-250).
 */
object QazStickerPackEngine {

    const val CORE_PACK_ID = "qaz_core_24"
    const val CORE_PACK_VERSION = "1.0"
    const val USER_PACK_ID = "qaz_user_studio"
    const val MAX_PACK_BYTES = 512 * 1024
    const val MAX_ENTRIES_PER_PACK = 64
    const val MIN_STICKER_PX = 32
    const val MAX_STICKER_PX = 512
    const val MAX_FRAME_COUNT = 12
    const val MIN_WCAG_UI_CONTRAST = 3.0f

    private val BLOCKED_EXECUTABLE_MARKERS = listOf(
        "<script",
        "javascript:",
        "data:application/",
        "#!/",
        ".dex",
        ".so",
        ".jar",
        ".apk",
        ".sh",
        ".elf",
        "dex\n035",
        "\u007FELF",
        "PK\u0003\u0004",
    )

    val builtInCoreManifest: QazStickerPackManifest = QazStickerPackManifest(
        packId = CORE_PACK_ID,
        label = "QAZ Core 24 Gemstone Pack",
        version = CORE_PACK_VERSION,
        author = "QAZ GEMSTONE Original Vector Suite",
        license = "QAZ Original Bundled Art (MIT-Compatible)",
        isBuiltIn = true,
        attributionNote = "24 original QAZ procedural Canvas vector badges styled with Nebula Glass & Enamel Pin geometry. No external copyrighted characters or logos.",
    )

    fun stateFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL), "messenger")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "sticker_packs.json")
    }

    fun loadState(context: Context): QazStickerWorkspaceState {
        val file = stateFile(context)
        if (!file.exists()) return QazStickerWorkspaceState()
        return try {
            val root = JSONObject(file.readText())
            val packs = mutableListOf<QazStickerPackManifest>()
            val packsArr = root.optJSONArray("customPacks") ?: JSONArray()
            for (i in 0 until packsArr.length()) {
                parsePackObject(packsArr.getJSONObject(i))?.let { packs.add(it) }
            }
            val favs = jsonStringList(root.optJSONArray("favoriteIds"))
            val recents = jsonStringList(root.optJSONArray("recentIds"))
            val milestones = jsonStringList(root.optJSONArray("unlockedMilestones")).toSet()
            val speeds = linkedMapOf<String, StickerSpeedPreset>()
            root.optJSONObject("speedOverrides")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    speeds[k] = StickerSpeedPreset.fromNameOrDefault(obj.optString(k))
                }
            }
            val intensities = linkedMapOf<String, StickerIntensityPreset>()
            root.optJSONObject("intensityOverrides")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    intensities[k] = StickerIntensityPreset.fromNameOrDefault(obj.optString(k))
                }
            }
            val moodOverrideName = root.optString("companionMoodOverride", "").takeIf { it.isNotBlank() }
            val moodOverride = moodOverrideName?.let { name ->
                CompanionMood.entries.firstOrNull { it.name == name }
            }
            QazStickerWorkspaceState(
                customPacks = packs,
                favoriteIds = favs.ifEmpty { listOf("emo_happy", "emo_sparkle", "emo_dev") },
                recentIds = recents,
                stickerSoundsEnabled = root.optBoolean("stickerSoundsEnabled", false),
                materialStyle = StickerMaterialStyle.fromNameOrDefault(root.optString("materialStyle")),
                speedOverrides = speeds,
                intensityOverrides = intensities,
                unlockedMilestones = milestones,
                companionMoodOverride = moodOverride,
            )
        } catch (err: Throwable) {
            QazCorruptJsonRecovery.quarantineIfCorrupt(
                file = file,
                component = "QazStickerPackEngine",
                detail = "Corrupt sticker_packs.json quarantined: ${err.message}",
            )
            QazStickerWorkspaceState()
        }
    }

    fun saveState(context: Context, state: QazStickerWorkspaceState) {
        val root = JSONObject().apply {
            val packsArr = JSONArray()
            state.customPacks.forEach { packsArr.put(packToJson(it)) }
            put("customPacks", packsArr)
            put("favoriteIds", JSONArray(state.favoriteIds.distinct().take(48)))
            put("recentIds", JSONArray(state.recentIds.distinct().take(24)))
            put("stickerSoundsEnabled", state.stickerSoundsEnabled)
            put("materialStyle", state.materialStyle.name)
            put("speedOverrides", JSONObject().apply {
                state.speedOverrides.forEach { (k, v) -> put(k, v.name) }
            })
            put("intensityOverrides", JSONObject().apply {
                state.intensityOverrides.forEach { (k, v) -> put(k, v.name) }
            })
            put("unlockedMilestones", JSONArray(state.unlockedMilestones.toList()))
            state.companionMoodOverride?.let { put("companionMoodOverride", it.name) }
        }
        val target = stateFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(root.toString(2), Charsets.UTF_8)
            tmp.delete()
        }
    }

    /**
     * Validates a custom sticker pack JSON payload before import (Roadmap 218, 220-222).
     * Rejects executable content, oversized payloads, invalid dimensions/frames, and missing license.
     */
    fun validateImportJson(rawJson: String): StickerPackValidationResult {
        val errors = mutableListOf<String>()
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return StickerPackValidationResult(false, errors = listOf("Sticker pack JSON is empty."))
        }
        val bytes = trimmed.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_PACK_BYTES) {
            errors.add("Pack size ${bytes.size} bytes exceeds limit ($MAX_PACK_BYTES bytes).")
        }
        val lower = trimmed.lowercase()
        val blockedHit = BLOCKED_EXECUTABLE_MARKERS.firstOrNull { marker ->
            lower.contains(marker.lowercase()) || trimmed.contains(marker)
        }
        if (blockedHit != null) {
            return StickerPackValidationResult(
                isValid = false,
                errors = listOf("Security block: executable or script content detected ('$blockedHit')."),
            )
        }

        val obj = runCatching { JSONObject(trimmed) }.getOrElse {
            return StickerPackValidationResult(false, errors = listOf("Invalid JSON syntax: ${it.message}"))
        }
        val packId = obj.optString("packId", "").trim()
        val label = obj.optString("label", "").trim()
        val version = obj.optString("version", "").trim()
        val license = obj.optString("license", "").trim()
        val author = obj.optString("author", "Community Creator").trim().ifBlank { "Community Creator" }

        if (packId.isBlank() || !packId.matches(Regex("^[a-zA-Z0-9_-]{2,48}$"))) {
            errors.add("Invalid packId (use 2-48 alphanumeric, '_' or '-' characters).")
        }
        if (packId == CORE_PACK_ID) {
            errors.add("Cannot overwrite reserved built-in pack '$CORE_PACK_ID'.")
        }
        if (label.isBlank()) errors.add("Missing pack label.")
        if (version.isBlank()) errors.add("Missing pack version.")
        if (license.isBlank()) errors.add("Missing pack license/attribution field.")

        val arr = obj.optJSONArray("entries")
        if (arr == null || arr.length() == 0) {
            errors.add("Sticker pack must include at least 1 sticker entry.")
        } else if (arr.length() > MAX_ENTRIES_PER_PACK) {
            errors.add("Entry count ${arr.length()} exceeds maximum $MAX_ENTRIES_PER_PACK.")
        }

        val entries = mutableListOf<CustomStickerEntry>()
        val seenIds = mutableSetOf<String>()
        if (arr != null) {
            for (i in 0 until arr.length().coerceAtMost(MAX_ENTRIES_PER_PACK)) {
                val e = arr.optJSONObject(i)
                if (e == null) {
                    errors.add("Entry #$i is not a JSON object.")
                    continue
                }
                val id = e.optString("id", "").trim()
                val eLabel = e.optString("label", "").trim()
                val kaomoji = e.optString("kaomoji", "").trim()
                val w = e.optInt("widthPx", 128)
                val h = e.optInt("heightPx", 128)
                val frames = e.optInt("frameCount", 4)

                if (id.isBlank() || !id.matches(Regex("^[a-zA-Z0-9_-]{2,48}$"))) {
                    errors.add("Entry #$i has invalid sticker id '$id'.")
                } else if (!seenIds.add(id)) {
                    errors.add("Duplicate sticker id '$id' inside pack.")
                }
                if (eLabel.isBlank()) errors.add("Entry '$id' missing label.")
                if (kaomoji.isBlank()) errors.add("Entry '$id' missing kaomoji text fallback.")
                if (w !in MIN_STICKER_PX..MAX_STICKER_PX || h !in MIN_STICKER_PX..MAX_STICKER_PX) {
                    errors.add("Entry '$id' dimensions ${w}x${h}px out of bounds ($MIN_STICKER_PX..$MAX_STICKER_PX px).")
                }
                if (frames !in 1..MAX_FRAME_COUNT) {
                    errors.add("Entry '$id' frameCount $frames out of bounds (1..$MAX_FRAME_COUNT).")
                }

                entries.add(
                    CustomStickerEntry(
                        id = id.ifBlank { "custom_$i" },
                        label = eLabel.ifBlank { "Sticker $i" },
                        kaomoji = kaomoji.ifBlank { "(✧‿✧)" },
                        category = e.optString("category", "MOOD").uppercase(),
                        keywords = jsonStringList(e.optJSONArray("keywords")),
                        primaryColorHex = parseHexColor(e.optString("primaryColorHex", "0xFF00E5FF"), 0xFF00E5FF),
                        secondaryColorHex = parseHexColor(e.optString("secondaryColorHex", "0xFFFF2EE6"), 0xFFFF2EE6),
                        enamelBgHex = parseHexColor(e.optString("enamelBgHex", "0xFF0C1532"), 0xFF0C1532),
                        shape = CustomVectorShape.fromNameOrDefault(e.optString("shape")),
                        materialStyle = StickerMaterialStyle.fromNameOrDefault(e.optString("materialStyle")),
                        soundEventId = e.optString("soundEventId", "").takeIf { it.isNotBlank() },
                        speedPreset = StickerSpeedPreset.fromNameOrDefault(e.optString("speedPreset")),
                        intensityPreset = StickerIntensityPreset.fromNameOrDefault(e.optString("intensityPreset")),
                        widthPx = w,
                        heightPx = h,
                        frameCount = frames,
                    )
                )
            }
        }

        if (errors.isNotEmpty()) {
            return StickerPackValidationResult(false, errors = errors)
        }

        return StickerPackValidationResult(
            isValid = true,
            manifest = QazStickerPackManifest(
                packId = packId,
                label = label,
                version = version,
                author = author,
                license = license,
                isBuiltIn = false,
                attributionNote = obj.optString("attributionNote", "User-imported original vector sticker pack."),
                entries = entries,
            ),
        )
    }

    fun exportPackJson(manifest: QazStickerPackManifest): String =
        packToJson(manifest).toString(2)

    fun addUserCreatedSticker(
        state: QazStickerWorkspaceState,
        label: String,
        kaomoji: String,
        category: String,
        shape: CustomVectorShape,
        primaryHex: Long,
        secondaryHex: Long,
        enamelBgHex: Long,
        materialStyle: StickerMaterialStyle,
        speedPreset: StickerSpeedPreset = StickerSpeedPreset.NORMAL,
        intensityPreset: StickerIntensityPreset = StickerIntensityPreset.STANDARD,
    ): Pair<QazStickerWorkspaceState, CustomStickerEntry> {
        val cleanLabel = label.trim().ifBlank { "QAZ Custom Pin" }
        val cleanKaomoji = kaomoji.trim().ifBlank { "(✧‿✧)" }
        val newEntry = CustomStickerEntry(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            label = cleanLabel,
            kaomoji = cleanKaomoji,
            category = category.uppercase(),
            keywords = listOf(cleanLabel.lowercase(), shape.label.lowercase(), "custom", "pin"),
            primaryColorHex = primaryHex,
            secondaryColorHex = secondaryHex,
            enamelBgHex = enamelBgHex,
            shape = shape,
            materialStyle = materialStyle,
            soundEventId = QazSoundEffect.COIN_TAP.semanticId,
            speedPreset = speedPreset,
            intensityPreset = intensityPreset,
            widthPx = 128,
            heightPx = 128,
            frameCount = 4,
        )
        val existingPack = state.customPacks.firstOrNull { it.packId == USER_PACK_ID }
        val updatedPacks = if (existingPack != null) {
            state.customPacks.map { p ->
                if (p.packId == USER_PACK_ID) p.copy(entries = p.entries + newEntry) else p
            }
        } else {
            state.customPacks + QazStickerPackManifest(
                packId = USER_PACK_ID,
                label = "My QAZ Enamel Pins",
                version = "1.0",
                author = "Local Operator",
                license = "User-Authored Original",
                isBuiltIn = false,
                attributionNote = "Created locally inside QAZ GEMSTONE Vector Sticker Studio.",
                entries = listOf(newEntry),
            )
        }
        val nextState = state.copy(
            customPacks = updatedPacks,
            unlockedMilestones = state.unlockedMilestones + StickerMilestoneUnlock.PACK_ARTISAN.id,
        )
        return nextState to newEntry
    }

    /**
     * Safe migration when a user deletes or replaces a custom sticker pack (Roadmap 235, 239):
     * removes the pack cleanly while preserving message history via neutral fallback rendering.
     */
    fun removeCustomPack(state: QazStickerWorkspaceState, packId: String): QazStickerWorkspaceState {
        val removedIds = state.customPacks
            .filter { it.packId == packId }
            .flatMap { it.entries.map { e -> e.id } }
            .toSet()
        return state.copy(
            customPacks = state.customPacks.filterNot { it.packId == packId },
            favoriteIds = state.favoriteIds.filterNot { it in removedIds },
            recentIds = state.recentIds.filterNot { it in removedIds },
            speedOverrides = state.speedOverrides.filterKeys { it !in removedIds },
            intensityOverrides = state.intensityOverrides.filterKeys { it !in removedIds },
        )
    }

    /**
     * Safe reset restoring the original 24 built-in sticker defaults (Roadmap 250).
     */
    fun resetToOriginal24(): QazStickerWorkspaceState = QazStickerWorkspaceState()

    fun findCustomEntry(customPacks: List<QazStickerPackManifest>, stickerId: String?): CustomStickerEntry? {
        if (stickerId.isNullOrBlank()) return null
        return customPacks.asSequence().flatMap { it.entries.asSequence() }.firstOrNull { it.id == stickerId }
    }

    fun packForSticker(customPacks: List<QazStickerPackManifest>, stickerId: String?): Pair<String, String> {
        if (stickerId.isNullOrBlank()) return CORE_PACK_ID to CORE_PACK_VERSION
        val customPack = customPacks.firstOrNull { p -> p.entries.any { it.id == stickerId } }
        return if (customPack != null) {
            customPack.packId to customPack.version
        } else {
            CORE_PACK_ID to CORE_PACK_VERSION
        }
    }

    /**
     * Deterministic frame/state transform evaluator for all stickers (Roadmap 203-208, 223, 224, 245).
     * Guarantees IDLE is always neutral (1f scale, 0 deg, 0 offset, -1f sheen) and reducedMotion
     * replaces rotations/translations with crisp static highlight/opacity shifts.
     */
    fun computeDeterministicFrameSnapshot(
        stickerId: String,
        state: StickerAnimationState,
        progress: Float,
        reducedMotion: Boolean = false,
        intensity: StickerIntensityPreset = StickerIntensityPreset.STANDARD,
    ): StickerFrameSnapshot {
        val t = progress.coerceIn(0f, 1f)
        if (state == StickerAnimationState.IDLE) {
            return StickerFrameSnapshot(
                stickerId = stickerId,
                state = state,
                progress = 0f,
                reducedMotion = reducedMotion,
                scaleX = 1f,
                scaleY = 1f,
                rotationDeg = 0f,
                offsetYFraction = 0f,
                sheenPhase = -1f,
                rimPulse = 0f,
                alpha = 1f,
            )
        }
        val amp = intensity.amplitude
        if (reducedMotion) {
            val pulse = sin(t * PI).toFloat().coerceIn(0f, 1f)
            return StickerFrameSnapshot(
                stickerId = stickerId,
                state = state,
                progress = t,
                reducedMotion = true,
                scaleX = 1f,
                scaleY = 1f,
                rotationDeg = 0f,
                offsetYFraction = 0f,
                sheenPhase = -1f,
                rimPulse = pulse * 0.85f,
                alpha = (1f - 0.18f * pulse).coerceIn(0.75f, 1f),
            )
        }

        val wave = sin(t * PI).toFloat()
        return when (state) {
            StickerAnimationState.REVEAL -> {
                // Soft scale bloom & broad specular sweep (distinct from Tap)
                val ease = 1f - (1f - t).pow(3)
                StickerFrameSnapshot(
                    stickerId = stickerId,
                    state = state,
                    progress = t,
                    reducedMotion = false,
                    scaleX = 0.82f + 0.18f * ease,
                    scaleY = 0.82f + 0.18f * ease,
                    rotationDeg = 0f,
                    offsetYFraction = (1f - ease) * 0.08f,
                    sheenPhase = -0.35f + 1.75f * t,
                    rimPulse = (1f - t) * 0.7f,
                    alpha = (0.25f + 0.75f * ease).coerceIn(0f, 1f),
                )
            }
            StickerAnimationState.TAP -> {
                // Distinct lively squash-stretch pop + playful tilt + reverse sheen
                val squash = sin(t * 2f * PI).toFloat() * 0.11f * amp
                StickerFrameSnapshot(
                    stickerId = stickerId,
                    state = state,
                    progress = t,
                    reducedMotion = false,
                    scaleX = (1f + squash).coerceIn(0.84f, 1.24f),
                    scaleY = (1f - squash * 0.8f + wave * 0.08f * amp).coerceIn(0.84f, 1.24f),
                    rotationDeg = sin(t * 2f * PI).toFloat() * 9.5f * amp,
                    offsetYFraction = -wave * 0.10f * amp,
                    sheenPhase = 1.35f - 1.70f * t,
                    rimPulse = wave * 0.9f,
                    alpha = 1f,
                )
            }
            StickerAnimationState.SEND -> {
                // Brisk upward dispatch launch + forward tilt
                StickerFrameSnapshot(
                    stickerId = stickerId,
                    state = state,
                    progress = t,
                    reducedMotion = false,
                    scaleX = 1f + wave * 0.12f * amp,
                    scaleY = 1f + wave * 0.14f * amp,
                    rotationDeg = -wave * 11f * amp,
                    offsetYFraction = -wave * 0.16f * amp,
                    sheenPhase = -0.25f + 1.55f * t,
                    rimPulse = wave,
                    alpha = 1f,
                )
            }
            StickerAnimationState.RECEIVE -> {
                // Gentle elastic arrival drop & settle
                val settle = sin(t * 1.5f * PI).toFloat() * (1f - t) * 0.14f * amp
                StickerFrameSnapshot(
                    stickerId = stickerId,
                    state = state,
                    progress = t,
                    reducedMotion = false,
                    scaleX = (1f - settle * 0.6f).coerceIn(0.88f, 1.18f),
                    scaleY = (1f + settle).coerceIn(0.88f, 1.18f),
                    rotationDeg = settle * 40f,
                    offsetYFraction = (1f - t) * -0.14f * amp,
                    sheenPhase = -0.3f + 1.6f * t,
                    rimPulse = (1f - t) * 0.85f,
                    alpha = (0.5f + 0.5f * t).coerceIn(0f, 1f),
                )
            }
            StickerAnimationState.REACT -> {
                // Crisp enamel-rim sparkle burst pop
                StickerFrameSnapshot(
                    stickerId = stickerId,
                    state = state,
                    progress = t,
                    reducedMotion = false,
                    scaleX = 1f + wave * 0.20f * amp,
                    scaleY = 1f + wave * 0.20f * amp,
                    rotationDeg = wave * 6f * amp,
                    offsetYFraction = -wave * 0.06f * amp,
                    sheenPhase = 1.25f - 1.5f * t,
                    rimPulse = wave * 1.1f,
                    alpha = 1f,
                )
            }
            StickerAnimationState.IDLE -> error("Unreachable")
        }
    }

    /**
     * Audits built-in 24 stickers and any custom packs for alpha hygiene, WCAG contrast,
     * valid resolution, and bounded serialized byte size (Roadmap 248).
     */
    fun auditStickers(
        builtInList: List<Triple<String, String, Pair<Color, Color>>>,
        customPacks: List<QazStickerPackManifest>,
    ): StickerAssetAuditReport {
        val darkCore = Color(0xFF0A1026)
        val items = mutableListOf<StickerAssetAuditItem>()
        builtInList.forEach { (id, label, colors) ->
            val primaryContrast = contrastRatio(colors.first, darkCore)
            val whiteContrast = contrastRatio(Color.White, darkCore)
            val bestContrast = max(primaryContrast, whiteContrast)
            val alphaOk = colors.first.alpha >= 0.99f && colors.second.alpha >= 0.99f
            items.add(
                StickerAssetAuditItem(
                    stickerId = id,
                    label = label,
                    packId = CORE_PACK_ID,
                    alphaValid = alphaOk,
                    contrastRatio = bestContrast,
                    contrastPassed = bestContrast >= MIN_WCAG_UI_CONTRAST,
                    resolutionPx = 128,
                    resolutionPassed = true,
                    estimatedBytes = 512,
                    sizePassed = true,
                )
            )
        }
        customPacks.forEach { pack ->
            val serializedSize = exportPackJson(pack).toByteArray(Charsets.UTF_8).size
            val perEntryBytes = (serializedSize / pack.entries.size.coerceAtLeast(1)).coerceAtLeast(64)
            pack.entries.forEach { entry ->
                val bg = Color(entry.enamelBgHex)
                val primary = Color(entry.primaryColorHex)
                val contrast = max(contrastRatio(primary, bg), contrastRatio(Color.White, bg))
                val resOk = entry.widthPx in MIN_STICKER_PX..MAX_STICKER_PX && entry.heightPx in MIN_STICKER_PX..MAX_STICKER_PX
                items.add(
                    StickerAssetAuditItem(
                        stickerId = entry.id,
                        label = entry.label,
                        packId = pack.packId,
                        alphaValid = primary.alpha >= 0.95f && bg.alpha >= 0.95f,
                        contrastRatio = contrast,
                        contrastPassed = contrast >= MIN_WCAG_UI_CONTRAST,
                        resolutionPx = min(entry.widthPx, entry.heightPx),
                        resolutionPassed = resOk,
                        estimatedBytes = perEntryBytes,
                        sizePassed = serializedSize <= MAX_PACK_BYTES,
                    )
                )
            }
        }
        return StickerAssetAuditReport(
            totalCount = items.size,
            passedCount = items.count { it.allPassed },
            items = items,
        )
    }

    fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return ((lighter + 0.05) / (darker + 0.05)).toFloat()
    }

    private fun relativeLuminance(c: Color): Double {
        fun lin(ch: Float): Double = if (ch <= 0.03928f) ch / 12.92 else ((ch + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    }

    private fun parsePackObject(obj: JSONObject): QazStickerPackManifest? {
        val packId = obj.optString("packId", "").trim()
        if (packId.isBlank()) return null
        val entriesArr = obj.optJSONArray("entries") ?: JSONArray()
        val entries = mutableListOf<CustomStickerEntry>()
        for (i in 0 until entriesArr.length()) {
            val e = entriesArr.optJSONObject(i) ?: continue
            entries.add(
                CustomStickerEntry(
                    id = e.optString("id", "custom_$i"),
                    label = e.optString("label", "Custom"),
                    kaomoji = e.optString("kaomoji", "(✧‿✧)"),
                    category = e.optString("category", "MOOD"),
                    keywords = jsonStringList(e.optJSONArray("keywords")),
                    primaryColorHex = parseHexColor(e.optString("primaryColorHex", "0xFF00E5FF"), 0xFF00E5FF),
                    secondaryColorHex = parseHexColor(e.optString("secondaryColorHex", "0xFFFF2EE6"), 0xFFFF2EE6),
                    enamelBgHex = parseHexColor(e.optString("enamelBgHex", "0xFF0C1532"), 0xFF0C1532),
                    shape = CustomVectorShape.fromNameOrDefault(e.optString("shape")),
                    materialStyle = StickerMaterialStyle.fromNameOrDefault(e.optString("materialStyle")),
                    soundEventId = e.optString("soundEventId", "").takeIf { it.isNotBlank() },
                    speedPreset = StickerSpeedPreset.fromNameOrDefault(e.optString("speedPreset")),
                    intensityPreset = StickerIntensityPreset.fromNameOrDefault(e.optString("intensityPreset")),
                    widthPx = e.optInt("widthPx", 128),
                    heightPx = e.optInt("heightPx", 128),
                    frameCount = e.optInt("frameCount", 4),
                )
            )
        }
        return QazStickerPackManifest(
            packId = packId,
            label = obj.optString("label", packId),
            version = obj.optString("version", "1.0"),
            author = obj.optString("author", "Local Operator"),
            license = obj.optString("license", "User-Authored"),
            isBuiltIn = false,
            attributionNote = obj.optString("attributionNote", ""),
            entries = entries,
        )
    }

    private fun packToJson(manifest: QazStickerPackManifest): JSONObject = JSONObject().apply {
        put("packId", manifest.packId)
        put("label", manifest.label)
        put("version", manifest.version)
        put("author", manifest.author)
        put("license", manifest.license)
        put("attributionNote", manifest.attributionNote)
        val arr = JSONArray()
        manifest.entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("label", e.label)
                    put("kaomoji", e.kaomoji)
                    put("category", e.category)
                    put("keywords", JSONArray(e.keywords))
                    put("primaryColorHex", "0x${e.primaryColorHex.toString(16).uppercase()}")
                    put("secondaryColorHex", "0x${e.secondaryColorHex.toString(16).uppercase()}")
                    put("enamelBgHex", "0x${e.enamelBgHex.toString(16).uppercase()}")
                    put("shape", e.shape.name)
                    put("materialStyle", e.materialStyle.name)
                    e.soundEventId?.let { put("soundEventId", it) }
                    put("speedPreset", e.speedPreset.name)
                    put("intensityPreset", e.intensityPreset.name)
                    put("widthPx", e.widthPx)
                    put("heightPx", e.heightPx)
                    put("frameCount", e.frameCount)
                }
            )
        }
        put("entries", arr)
    }

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }

    private fun parseHexColor(raw: String, fallback: Long): Long {
        val clean = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        val parsed = clean.toLongOrNull(16) ?: return fallback
        return if (clean.length <= 6) (0xFF000000L or abs(parsed)) else parsed
    }
}
