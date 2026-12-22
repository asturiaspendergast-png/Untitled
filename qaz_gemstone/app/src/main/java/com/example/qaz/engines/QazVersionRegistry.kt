package com.example.qaz.engines

import com.example.BuildConfig

/**
 * Single Unified Product Version Registry (Update Masterplan 2026-12-16 §4.1 / P1).
 *
 * Enforces "one product, one key, one namespace" so QAZ Store (`1.01`), QAZ Pro Keyboard
 * (`0.1.0-dev`), and QAZ-GEMSTONE Android (`BuildConfig.VERSION_NAME` / `VERSION_CODE`)
 * never collide or rely on hardcoded version literals across screens or CLI commands.
 */
data class QazProductVersion(
    val key: String,
    val displayName: String,
    val version: String,
    val status: String,
    val scopePath: String,
    val androidVersionCode: Int? = null,
)

data class QazFrozenSnapshot(
    val name: String,
    val path: String,
    val immutable: Boolean = true,
)

object QazVersionRegistry {

    const val SCHEMA_VERSION: Int = 1
    const val LAST_UPDATED: String = "2026-12-16"

    fun products(): List<QazProductVersion> = listOf(
        QazProductVersion(
            key = "estate",
            displayName = "StitchReaper Estate",
            version = "1.1.0",
            status = "live",
            scopePath = "root",
        ),
        QazProductVersion(
            key = "qaz-store",
            displayName = "QAZ Store",
            version = "1.01",
            status = "live",
            scopePath = "packages/qaz_store",
        ),
        QazProductVersion(
            key = "qaz-pro-keyboard",
            displayName = "QAZ Pro Keyboard",
            version = "0.1.0-dev",
            status = "pre-release",
            scopePath = "qaz-pro-keyboard",
        ),
        QazProductVersion(
            key = "terminal",
            displayName = "StitchReaper Terminal",
            version = "1.0.0",
            status = "live",
            scopePath = "packages/stitchreaperos",
        ),
        QazProductVersion(
            key = "qaz-academy",
            displayName = "QAZ Academy",
            version = "5.4.93",
            status = "live",
            scopePath = "packages/qaz_academy",
        ),
        QazProductVersion(
            key = "vera-bishop",
            displayName = "Vera Bishop Core",
            version = "5.2.54",
            status = "live",
            scopePath = "packages/vera_bishop",
        ),
        QazProductVersion(
            key = "math-engine",
            displayName = "Math Engine",
            version = "3.0.0",
            status = "live",
            scopePath = "packages/math_engine",
        ),
        QazProductVersion(
            key = "rootless-sword",
            displayName = "Rootless Sword RPG",
            version = "1.00",
            status = "live",
            scopePath = "packages/qaz_store/rpg",
        ),
        QazProductVersion(
            key = "qaz-persona",
            displayName = "QAZ Persona",
            version = "0.3.0",
            status = "live",
            scopePath = "packages/qaz_persona",
        ),
        QazProductVersion(
            key = "qaz-gemstone-android",
            displayName = "QAZ-GEMSTONE Android",
            version = BuildConfig.VERSION_NAME,
            status = "live",
            scopePath = "QAZ-GEMSTONE",
            androidVersionCode = BuildConfig.VERSION_CODE,
        ),
    )

    val FROZEN_SNAPSHOTS: List<QazFrozenSnapshot> = listOf(
        QazFrozenSnapshot("v0.4.0", "archive/v0.4.0", immutable = true),
        QazFrozenSnapshot("v5.2.0", "archive/v5.2.0", immutable = true),
    )

    fun versionOf(key: String): QazProductVersion? =
        products().firstOrNull { it.key.equals(key, ignoreCase = true) }

    fun storeVersion(): String = versionOf("qaz-store")?.version ?: "1.01"

    fun keyboardVersion(): String = versionOf("qaz-pro-keyboard")?.version ?: "0.1.0-dev"

    /**
     * Guards ERR-08: QAZ Store and QAZ-GEMSTONE Android must never share the same visible version label.
     */
    fun hasStoreGemstoneCollision(): Boolean {
        val store = versionOf("qaz-store")?.version ?: return true
        val android = versionOf("qaz-gemstone-android")?.version ?: return true
        return store.equals(android, ignoreCase = true)
    }

    fun formatVersionMatrix(): String = buildString {
        appendLine("=== UNIFIED PRODUCT VERSION MATRIX (schema=$SCHEMA_VERSION · updated=$LAST_UPDATED) ===")
        products().forEach { p ->
            val vcSuffix = p.androidVersionCode?.let { " (vc$it)" }.orEmpty()
            appendLine("  • ${p.key.padEnd(21)} ${p.version.padEnd(10)}$vcSuffix [${p.status}] — ${p.displayName}")
        }
        appendLine("Frozen Snapshots: ${FROZEN_SNAPSHOTS.joinToString(", ") { "${it.name} (${it.path})" }}")
        append("Collision Guard : ${if (hasStoreGemstoneCollision()) "COLLISION DETECTED" else "PASS (qaz-store != qaz-gemstone-android)"}")
    }
}
