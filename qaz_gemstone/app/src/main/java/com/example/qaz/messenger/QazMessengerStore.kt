package com.example.qaz.messenger

import android.content.Context
import com.example.qaz.core.QazCorruptJsonRecovery
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class MessengerMessage(
    val id: String,
    val channelId: String,
    val sender: String,
    val isCompanion: Boolean = false,
    val isSelf: Boolean = true,
    val body: String,
    val emoticonId: String? = null,
    val stickerPackId: String? = null,
    val stickerPackVersion: String? = null,
    val terminalSnippet: String? = null,
    val timestampMs: Long = System.currentTimeMillis(),
    val reactions: Map<String, Int> = emptyMap(),
)

data class MessengerChannel(
    val id: String,
    val name: String,
    val topic: String,
    val isLinuxBridge: Boolean = false,
    val animatedStickersEnabled: Boolean = true,
    val messages: List<MessengerMessage> = emptyList(),
)

data class MessengerUiState(
    val channels: List<MessengerChannel> = emptyList(),
    val activeChannelId: String = "ch_general",
) {
    val activeChannel: MessengerChannel?
        get() = channels.firstOrNull { it.id == activeChannelId } ?: channels.firstOrNull()
}

/**
 * Persistent JSON-backed local Messenger workspace for Android & Linux session notes,
 * terminal command snippets, QAZ emoticon stickers, reactions, and QAZ Companion channel replies.
 * Stored inside tier2-shell-env/messenger/channels.json without altering Room schema v1.
 */
object QazMessengerStore {

    fun storeFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL), "messenger")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "channels.json")
    }

    fun loadOrSeed(context: Context): List<MessengerChannel> {
        val file = storeFile(context)
        if (!file.exists()) {
            val seeded = defaultChannels()
            save(context, seeded)
            return seeded
        }
        return try {
            val arr = JSONArray(file.readText())
            val channels = mutableListOf<MessengerChannel>()
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                val msgsArr = c.optJSONArray("messages") ?: JSONArray()
                val msgs = mutableListOf<MessengerMessage>()
                for (j in 0 until msgsArr.length()) {
                    val m = msgsArr.getJSONObject(j)
                    val reactObj = m.optJSONObject("reactions")
                    val reactMap = linkedMapOf<String, Int>()
                    if (reactObj != null) {
                        val keys = reactObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val count = reactObj.optInt(k, 0)
                            if (count > 0) reactMap[k] = count
                        }
                    }
                    msgs.add(
                        MessengerMessage(
                            id = m.optString("id", "m_$j"),
                            channelId = m.optString("channelId", c.getString("id")),
                            sender = m.optString("sender", "operator"),
                            isCompanion = m.optBoolean("isCompanion", false),
                            isSelf = m.optBoolean("isSelf", true),
                            body = m.optString("body", ""),
                            emoticonId = m.optString("emoticonId").takeIf { it.isNotBlank() },
                            stickerPackId = m.optString("stickerPackId").takeIf { it.isNotBlank() },
                            stickerPackVersion = m.optString("stickerPackVersion").takeIf { it.isNotBlank() },
                            terminalSnippet = m.optString("terminalSnippet").takeIf { it.isNotBlank() },
                            timestampMs = m.optLong("timestampMs", 0L),
                            reactions = reactMap,
                        )
                    )
                }
                channels.add(
                    MessengerChannel(
                        id = c.getString("id"),
                        name = c.getString("name"),
                        topic = c.optString("topic", ""),
                        isLinuxBridge = c.optBoolean("isLinuxBridge", false),
                        animatedStickersEnabled = c.optBoolean("animatedStickersEnabled", true),
                        messages = msgs,
                    )
                )
            }
            val existingIds = channels.map { it.id }.toSet()
            val missingDefaults = defaultChannels().filter { it.id !in existingIds }
            val merged = (channels + missingDefaults).ifEmpty { defaultChannels() }
            if (missingDefaults.isNotEmpty()) save(context, merged)
            merged
        } catch (err: Throwable) {
            QazCorruptJsonRecovery.quarantineIfCorrupt(
                file = file,
                component = "QazMessengerStore",
                detail = "Corrupt channels.json quarantined: ${err.message}",
            )
            defaultChannels()
        }
    }

    fun save(context: Context, channels: List<MessengerChannel>) {
        val arr = JSONArray()
        channels.forEach { ch ->
            val msgsArr = JSONArray()
            ch.messages.takeLast(120).forEach { msg ->
                msgsArr.put(
                    JSONObject().apply {
                        put("id", msg.id)
                        put("channelId", msg.channelId)
                        put("sender", msg.sender)
                        put("isCompanion", msg.isCompanion)
                        put("isSelf", msg.isSelf)
                        put("body", msg.body)
                        msg.emoticonId?.let { put("emoticonId", it) }
                        msg.stickerPackId?.let { put("stickerPackId", it) }
                        msg.stickerPackVersion?.let { put("stickerPackVersion", it) }
                        msg.terminalSnippet?.let { put("terminalSnippet", it) }
                        put("timestampMs", msg.timestampMs)
                        if (msg.reactions.isNotEmpty()) {
                            val rObj = JSONObject()
                            msg.reactions.forEach { (k, v) -> rObj.put(k, v) }
                            put("reactions", rObj)
                        }
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", ch.id)
                    put("name", ch.name)
                    put("topic", ch.topic)
                    put("isLinuxBridge", ch.isLinuxBridge)
                    put("animatedStickersEnabled", ch.animatedStickersEnabled)
                    put("messages", msgsArr)
                }
            )
        }
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(arr.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(arr.toString(2), Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun appendMessage(
        channels: List<MessengerChannel>,
        channelId: String,
        sender: String,
        body: String,
        isCompanion: Boolean = false,
        isSelf: Boolean = true,
        emoticonId: String? = null,
        terminalSnippet: String? = null,
        stickerPackId: String? = if (emoticonId != null) QazStickerPackEngine.CORE_PACK_ID else null,
        stickerPackVersion: String? = if (emoticonId != null) QazStickerPackEngine.CORE_PACK_VERSION else null,
    ): List<MessengerChannel> {
        val msg = MessengerMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            channelId = channelId,
            sender = sender,
            isCompanion = isCompanion,
            isSelf = isSelf,
            body = body,
            emoticonId = emoticonId,
            stickerPackId = stickerPackId,
            stickerPackVersion = stickerPackVersion,
            terminalSnippet = terminalSnippet,
            timestampMs = System.currentTimeMillis(),
        )
        return channels.map { ch ->
            if (ch.id == channelId) ch.copy(messages = ch.messages + msg) else ch
        }
    }

    fun setChannelAnimatedStickers(
        channels: List<MessengerChannel>,
        channelId: String,
        enabled: Boolean,
    ): List<MessengerChannel> = channels.map { ch ->
        if (ch.id == channelId) ch.copy(animatedStickersEnabled = enabled) else ch
    }

    fun toggleReaction(
        channels: List<MessengerChannel>,
        channelId: String,
        messageId: String,
        emojiKey: String,
    ): List<MessengerChannel> = channels.map { ch ->
        if (ch.id != channelId) ch
        else ch.copy(
            messages = ch.messages.map { msg ->
                if (msg.id != messageId) msg
                else {
                    val next = msg.reactions.toMutableMap()
                    val cur = next[emojiKey] ?: 0
                    next[emojiKey] = cur + 1
                    msg.copy(reactions = next)
                }
            }
        )
    }

    fun exportChannelMarkdown(
        context: Context,
        channel: MessengerChannel,
        stickerAltResolver: ((stickerId: String) -> String?)? = null,
    ): Result<String> = runCatching {
        val safeName = channel.name.trimStart('#').replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .ifBlank { channel.id }
        val chatsDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "chats")
        if (!chatsDir.exists()) chatsDir.mkdirs()
        val outFile = File(chatsDir, "${safeName}_${System.currentTimeMillis() / 1000L}.md")
        val md = formatChannelMarkdown(channel, stickerAltResolver)
        outFile.writeText(md, Charsets.UTF_8)
        "chats/${outFile.name}"
    }

    fun formatChannelMarkdown(
        channel: MessengerChannel,
        stickerAltResolver: ((stickerId: String) -> String?)? = null,
    ): String = buildString {
        appendLine("# ${channel.name}")
        appendLine("> ${channel.topic}")
        appendLine()
        channel.messages.forEach { m ->
            val stickerAlt = m.emoticonId?.let { id ->
                val resolved = stickerAltResolver?.invoke(id) ?: id
                val versionSuffix = m.stickerPackVersion?.let { " v$it" }.orEmpty()
                " ![Sticker: $resolved$versionSuffix]"
            }.orEmpty()
            val reactTxt = if (m.reactions.isEmpty()) "" else {
                " " + m.reactions.entries.joinToString(" ") { "[${it.key} x${it.value}]" }
            }
            appendLine("- **${m.sender}**: ${m.body}$stickerAlt$reactTxt")
            if (!m.terminalSnippet.isNullOrBlank()) {
                appendLine("  - Snippet: `${m.terminalSnippet}`")
            }
        }
    }

    fun createChannel(channels: List<MessengerChannel>, rawName: String, topic: String, isLinuxBridge: Boolean): Pair<List<MessengerChannel>, MessengerChannel> {
        val clean = rawName.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "-")
            .trim('-').ifEmpty { "channel-${channels.size + 1}" }
        val formatted = "#$clean"
        val channelId = "ch_${UUID.randomUUID().toString().take(6)}"
        val created = MessengerChannel(
            id = channelId,
            name = formatted,
            topic = topic.ifBlank { "Custom workspace channel" },
            isLinuxBridge = isLinuxBridge,
            messages = listOf(
                MessengerMessage(
                    id = "msg_init_${UUID.randomUUID().toString().take(6)}",
                    channelId = channelId,
                    sender = "QAZ",
                    isCompanion = true,
                    isSelf = false,
                    body = "Channel $formatted initialized in Tier 2 persistent storage.",
                    emoticonId = "emo_sparkle",
                )
            ),
        )
        return (channels + created) to created
    }

    private fun defaultChannels(): List<MessengerChannel> {
        val now = System.currentTimeMillis()
        return listOf(
            MessengerChannel(
                id = "ch_general",
                name = "#general",
                topic = "QAZ GEMSTONE desktop notes & cross-tier dispatches",
                isLinuxBridge = true,
                messages = listOf(
                    MessengerMessage(
                        id = "seed_1",
                        channelId = "ch_general",
                        sender = "QAZ",
                        isCompanion = true,
                        isSelf = false,
                        body = "Welcome to QAZ Messenger! Share terminal snippets, 24 emoticon stickers, or coordinate Android + Linux workflows offline.",
                        emoticonId = "emo_happy",
                        timestampMs = now - 60_000L,
                    ),
                ),
            ),
            MessengerChannel(
                id = "ch_devops",
                name = "#dev-ops",
                topic = "Linux PTY commands, Python Tier 4 runs & build snippets",
                isLinuxBridge = true,
                messages = listOf(
                    MessengerMessage(
                        id = "seed_2",
                        channelId = "ch_devops",
                        sender = "QAZ",
                        isCompanion = true,
                        isSelf = false,
                        body = "Tap any snippet chip to execute directly in the active Terminal tab.",
                        emoticonId = "emo_dev",
                        terminalSnippet = "qaz-info",
                        timestampMs = now - 45_000L,
                    ),
                ),
            ),
            MessengerChannel(
                id = "ch_companion",
                name = "#qaz-companion",
                topic = "Direct local thread with QAZ NPC + offline LLM bridge status",
                isLinuxBridge = false,
                messages = listOf(
                    MessengerMessage(
                        id = "seed_3",
                        channelId = "ch_companion",
                        sender = "QAZ",
                        isCompanion = true,
                        isSelf = false,
                        body = "Send any message here and I'll evaluate offline JSON rules, local 127.0.0.1 daemon, or system status!",
                        emoticonId = "emo_cyber_wink",
                        timestampMs = now - 30_000L,
                    ),
                ),
            ),
            MessengerChannel(
                id = "ch_android_bridge",
                name = "#android-bridge",
                topic = "Android intent shortcuts, SAF mounts & device handoff",
                isLinuxBridge = false,
                messages = listOf(
                    MessengerMessage(
                        id = "seed_4",
                        channelId = "ch_android_bridge",
                        sender = "QAZ",
                        isCompanion = true,
                        isSelf = false,
                        body = "Use `qaz-apps` or the Android Apps coin on desktop to launch external Android intents cleanly.",
                        emoticonId = "emo_android",
                        terminalSnippet = "qaz-mount",
                        timestampMs = now - 15_000L,
                    ),
                ),
            ),
            MessengerChannel(
                id = "ch_dev_builds",
                name = "#dev-builds",
                topic = "Tier 3 Vim IDE patches, Tier 4 Python scripts & checksums",
                isLinuxBridge = true,
                messages = listOf(
                    MessengerMessage(
                        id = "seed_builds_1",
                        channelId = "ch_dev_builds",
                        sender = "QAZ",
                        isCompanion = true,
                        isSelf = false,
                        body = "Run the Python Tier 4 container diagnostic or inspect workspace files with one tap.",
                        emoticonId = "emo_floppy_save",
                        terminalSnippet = "python notebooks/hello_container.py",
                        timestampMs = now - 38_000L,
                    ),
                ),
            ),
            MessengerChannel(
                id = "ch_skullgems",
                name = "#skullgems-nowplaying",
                topic = "SkullGems QAZ Music Player v1.0 tracks, codecs & synth presets",
                isLinuxBridge = false,
                messages = listOf(
                    MessengerMessage(
                        id = "seed_sg_1",
                        channelId = "ch_skullgems",
                        sender = "QAZ",
                        isCompanion = true,
                        isSelf = false,
                        body = "Control SkullGems playback or check active codecs directly via CLI snippets.",
                        emoticonId = "emo_music",
                        terminalSnippet = "qaz-amp status",
                        timestampMs = now - 32_000L,
                    ),
                ),
            ),
        )
    }
}
