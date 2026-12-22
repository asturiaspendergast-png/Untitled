package com.example.qaz.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazViolet
import kotlin.math.abs

data class DynamicCoinSpec(
    val seedHex: String,
    val monogram: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val patternVariant: Int,
)

/**
 * Deterministic generator for borderless QAZ PS Vita-style holographic coin metadata.
 * Encodes style parameters directly in `iconKey` (`dyn:<seedHex>:<monogram>:<paletteIdx>:<variant>`)
 * so Room schema stays unchanged while supporting unlimited dynamically created/downloaded app coins.
 */
object QazDynamicCoinIconGenerator {

    private val palettes: List<Pair<Color, Color>> = listOf(
        QazCyan to QazViolet,
        QazMagenta to QazCyan,
        QazEmerald to QazCyan,
        QazAmber to QazMagenta,
        QazViolet to QazEmerald,
        QazCoral to QazAmber,
    )

    fun isDynamicKey(iconKey: String): Boolean = iconKey.startsWith("dyn:")

    fun encodeKey(appName: String, salt: Int = 0): String {
        val clean = appName.trim().ifBlank { "QAZ" }
        val hash = abs((clean.lowercase().hashCode() * 31) + salt * 7919)
        val seedHex = "%06x".format(hash and 0xFFFFFF)
        val monogram = extractMonogram(clean)
        val paletteIdx = hash % palettes.size
        val variant = (hash ushr 4) % 4
        return "dyn:$seedHex:$monogram:$paletteIdx:$variant"
    }

    fun regenerateKey(existingKey: String, appName: String): String {
        val currentSalt = parseOrNull(existingKey)?.seedHex?.toIntOrNull(16) ?: 17
        return encodeKey(appName, salt = (currentSalt and 0xFF) + 13)
    }

    fun parseOrNull(iconKey: String): DynamicCoinSpec? {
        if (!iconKey.startsWith("dyn:")) return null
        val parts = iconKey.split(":")
        val seedHex = parts.getOrNull(1).orEmpty().ifBlank { "00f5ff" }
        val monogram = parts.getOrNull(2).orEmpty().ifBlank { "QZ" }.take(2).uppercase()
        val paletteIdx = parts.getOrNull(3)?.toIntOrNull()?.mod(palettes.size) ?: 0
        val variant = parts.getOrNull(4)?.toIntOrNull()?.mod(4) ?: 0
        val (p, s) = palettes[paletteIdx]
        return DynamicCoinSpec(
            seedHex = seedHex,
            monogram = monogram,
            primaryColor = p,
            secondaryColor = s,
            patternVariant = variant,
        )
    }

    private fun extractMonogram(name: String): String {
        val words = name.split(Regex("[\\s._-]+")).filter { it.isNotBlank() }
        return when {
            words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
            words.isNotEmpty() -> words[0].take(2).uppercase()
            else -> "QZ"
        }
    }
}
