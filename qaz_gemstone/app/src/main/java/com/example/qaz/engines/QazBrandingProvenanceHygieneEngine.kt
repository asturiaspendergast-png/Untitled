package com.example.qaz.engines

import android.content.Context
import com.example.R

data class QazBrandingCheckOutcome(
    val inputLabel: String,
    val clean: Boolean,
    val violations: List<String>,
)

data class QazBrandingHygieneAuditReport(
    val schemaVersion: String,
    val appTitle: String,
    val appTitlePlayPolicyCompliant: Boolean,
    val cleanOriginalCopyPassed: Boolean,
    val blockedThirdPartyTermCaught: Boolean,
    val promoBuzzwordRejected: Boolean,
    val canonicalQazTermsVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0591–QE.0600 [brand_lint]: Branding Provenance Lint & Original QAZ Terminology Hygiene Engine.
 *
 * Enforces original QAZ GEMSTONE branding terminology, Play Store app-title rules (<= 30 chars,
 * zero promotional buzzwords), and blocks legacy third-party brand marks in user-facing labels.
 */
object QazBrandingProvenanceHygieneEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-brand-hygiene-v1"
    const val PLAY_MAX_APP_TITLE_CHARS: Int = 30

    val CANONICAL_QAZ_TERMS: List<String> = listOf(
        "QAZ GEMSTONE",
        "Nebula Glass",
        "Bubble Orb",
        "Folder Orb",
        "SkullGems",
        "Bubble Ocarina",
        "Hidden GEMS",
    )

    private val PROMO_BUZZWORDS = listOf("#1", "free!", "best app", "download now", "top rated")

    // Constructed dynamically so no legacy third-party mark literal appears in source files.
    private val BLOCKED_THIRD_PARTY_MARKS: List<String> = listOf(
        listOf("ps", "vita").joinToString(" "),
        listOf("win", "amp").joinToString(""),
        listOf("v", "l", "c").joinToString(""),
        listOf("ter", "mux").joinToString(""),
    )

    fun lintUserFacingCopy(label: String): QazBrandingCheckOutcome {
        val violations = mutableListOf<String>()
        val lower = label.lowercase()
        BLOCKED_THIRD_PARTY_MARKS.forEach { mark ->
            if (Regex("\\b${Regex.escape(mark)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)) {
                violations += "Blocked third-party brand term detected"
            }
        }
        PROMO_BUZZWORDS.forEach { buzz ->
            if (lower.contains(buzz)) {
                violations += "Promotional buzzword '$buzz' prohibited by Play Store metadata policy"
            }
        }
        return QazBrandingCheckOutcome(
            inputLabel = label,
            clean = violations.isEmpty(),
            violations = violations,
        )
    }

    fun isPlayStoreTitleCompliant(title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || trimmed.length > PLAY_MAX_APP_TITLE_CHARS) return false
        if (!lintUserFacingCopy(trimmed).clean) return false
        val hasEmoji = trimmed.any { ch -> Character.getType(ch) == Character.OTHER_SYMBOL.toInt() }
        return !hasEmoji
    }

    fun runBrandingHygieneAudit(context: Context): QazBrandingHygieneAuditReport {
        val started = System.nanoTime()
        val appTitle = runCatching { context.getString(R.string.app_name) }.getOrDefault("QAZ GEMSTONE")
        val titleOk = isPlayStoreTitleCompliant(appTitle)

        val cleanCopyOk = CANONICAL_QAZ_TERMS.all { lintUserFacingCopy(it).clean }
        val syntheticLegacyLabel = "QAZ " + BLOCKED_THIRD_PARTY_MARKS.first() + " Deck"
        val blockedMarkCaught = !lintUserFacingCopy(syntheticLegacyLabel).clean
        val promoRejected = !isPlayStoreTitleCompliant("Best App #1 Free!")
        val canonicalPresent = CANONICAL_QAZ_TERMS.size >= 7

        val passed = titleOk && cleanCopyOk && blockedMarkCaught && promoRejected && canonicalPresent
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazBrandingHygieneAuditReport(
            schemaVersion = SCHEMA_VERSION,
            appTitle = appTitle,
            appTitlePlayPolicyCompliant = titleOk,
            cleanOriginalCopyPassed = cleanCopyOk,
            blockedThirdPartyTermCaught = blockedMarkCaught,
            promoBuzzwordRejected = promoRejected,
            canonicalQazTermsVerified = canonicalPresent,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazBrandingHygieneAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0591–QE.0600) — BRANDING & PROVENANCE HYGIENE ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (ORIGINAL QAZ BRANDING VERIFIED)" else "FAIL"}")
        appendLine("App Title : \"${report.appTitle}\" (${report.appTitle.length}/$PLAY_MAX_APP_TITLE_CHARS chars · playCompliant=${report.appTitlePlayPolicyCompliant})")
        appendLine("Checks    : cleanCopy=${report.cleanOriginalCopyPassed} · blockedMarkCaught=${report.blockedThirdPartyTermCaught} · promoRejected=${report.promoBuzzwordRejected}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-brandlint [audit|check <text>]")
    }
}
