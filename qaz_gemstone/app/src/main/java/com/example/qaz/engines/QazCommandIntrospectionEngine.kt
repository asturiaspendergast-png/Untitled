package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCmdGroup
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.terminal.QazCommandSpec
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class QazCommandSearchMatch(
    val spec: QazCommandSpec,
    val score: Int,
    val matchReason: String,
)

data class QazCommandIntrospectionReport(
    val totalRegisteredCommands: Int,
    val totalAliases: Int,
    val groupsCovered: Int,
    val totalGroups: Int,
    val duplicatePrimaryNames: List<String>,
    val incompleteSpecs: List<String>,
    val manualRelativePath: String,
    val manualSha256: String,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = totalRegisteredCommands >= 50 &&
            duplicatePrimaryNames.isEmpty() &&
            incompleteSpecs.isEmpty() &&
            groupsCovered == totalGroups &&
            manualSha256.length == 64
}

/**
 * QE.0241–QE.0250 [term_docs]: Command Registry Introspection, Fuzzy Search & Man Pages Engine.
 *
 * Audits live `QazCommandRegistry.specs` for uniqueness and complete documentation, provides
 * deterministic prefix/alias/subsequence fuzzy ranking, renders structured offline man pages,
 * and exports a complete Markdown CLI reference manual into Tier 3 (`L3/reports/qe_cli_reference_manual.md`).
 */
object QazCommandIntrospectionEngine {

    const val SCHEMA_VERSION: String = "qaz-term-docs-v1"
    const val MANUAL_RELATIVE_PATH: String = "reports/qe_cli_reference_manual.md"
    private const val AUDIT_FILE = "qe_command_introspection_audit.json"

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun fuzzySearch(query: String, limit: Int = 8): List<QazCommandSearchMatch> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            return QazCommandRegistry.specs.take(limit).map {
                QazCommandSearchMatch(it, 10, "default")
            }
        }
        val scored = mutableListOf<QazCommandSearchMatch>()
        for (spec in QazCommandRegistry.specs) {
            val name = spec.name.lowercase(Locale.US)
            val summary = spec.summary.lowercase(Locale.US)
            val aliases = spec.aliases.map { it.lowercase(Locale.US) }

            val (score, reason) = when {
                name == q -> 1000 to "exact-name"
                aliases.any { it == q } -> 920 to "exact-alias"
                name.startsWith(q) -> 820 to "prefix-name"
                aliases.any { it.startsWith(q) } -> 760 to "prefix-alias"
                name.contains(q) -> 650 to "substring-name"
                summary.contains(q) -> 520 to "summary-match"
                isSubsequence(q, name) -> 410 to "fuzzy-subsequence"
                else -> 0 to ""
            }
            if (score > 0) {
                scored += QazCommandSearchMatch(spec, score, reason)
            }
        }
        return scored
            .sortedWith(compareByDescending<QazCommandSearchMatch> { it.score }.thenBy { it.spec.name })
            .take(limit.coerceIn(1, 25))
    }

    fun renderManPage(commandOrAlias: String): String {
        val q = commandOrAlias.trim().lowercase(Locale.US)
        val spec = QazCommandRegistry.specs.firstOrNull { s ->
            s.name.equals(q, ignoreCase = true) || s.aliases.any { it.equals(q, ignoreCase = true) }
        } ?: return buildString {
            appendLine("MAN(1): No manual entry for '$commandOrAlias'.")
            val suggestions = fuzzySearch(q, limit = 4)
            if (suggestions.isNotEmpty()) {
                appendLine("Closest matches:")
                suggestions.forEach { m ->
                    appendLine("  - ${m.spec.name} (${m.matchReason}): ${m.spec.summary}")
                }
            }
        }

        return buildString {
            appendLine("QAZ-MAN(1)                 QAZ GEMSTONE Manual                 QAZ-MAN(1)")
            appendLine()
            appendLine("NAME")
            appendLine("    ${spec.name} — ${spec.summary}")
            appendLine()
            appendLine("SYNOPSIS")
            appendLine("    ${spec.usage}")
            appendLine()
            appendLine("METADATA")
            appendLine("    Group    : ${spec.group.label} (${spec.group.id})")
            appendLine("    Origin   : ${spec.origin.label}")
            appendLine("    Aliases  : ${if (spec.aliases.isEmpty()) "(none)" else spec.aliases.joinToString(", ")}")
            appendLine("    Stdin    : ${if (spec.acceptsStdin) "Supported (pipeable)" else "Arguments only"}")
            if (spec.detail.isNotBlank()) {
                appendLine()
                appendLine("DESCRIPTION")
                appendLine("    ${spec.detail}")
            }
            appendLine()
            appendLine("EXAMPLE")
            append("    \$ ${spec.example}")
        }
    }

    fun exportMarkdownManual(context: Context): Pair<File, String> {
        val specs = QazCommandRegistry.specs
        val md = buildString {
            appendLine("# QAZ GEMSTONE — Offline CLI Reference Manual")
            appendLine()
            appendLine("- Registered primary commands: **${specs.size}**")
            appendLine("- Command groups: **${QazCmdGroup.entries.size}**")
            appendLine("- Schema: `$SCHEMA_VERSION`")
            appendLine()
            QazCmdGroup.entries.forEach { group ->
                val items = specs.filter { it.group == group }
                appendLine("## ${group.label} (${items.size})")
                appendLine()
                appendLine("| Command | Usage | Summary |")
                appendLine("|---|---|---|")
                items.forEach { s ->
                    val usageSafe = s.usage.replace("|", "\\|")
                    val summarySafe = s.summary.replace("|", "\\|")
                    appendLine("| `${s.name}` | `$usageSafe` | $summarySafe |")
                }
                appendLine()
            }
        }
        val outFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), MANUAL_RELATIVE_PATH)
        val res = QazAtomicPersistenceEngine.writeTextAtomic(outFile, md)
        return outFile to res.sha256
    }

    fun runIntrospectionAudit(context: Context): QazCommandIntrospectionReport {
        val startNs = System.nanoTime()
        val specs = QazCommandRegistry.specs

        val seenNames = mutableSetOf<String>()
        val duplicates = mutableListOf<String>()
        val incomplete = mutableListOf<String>()
        var aliasCount = 0

        specs.forEach { s ->
            val key = s.name.lowercase(Locale.US)
            if (!seenNames.add(key)) {
                duplicates += s.name
            }
            if (s.usage.isBlank() || s.summary.isBlank()) {
                incomplete += s.name
            }
            aliasCount += s.aliases.size
        }

        val groupsCovered = QazCmdGroup.entries.count { g -> specs.any { it.group == g } }
        val (_, manualSha) = exportMarkdownManual(context)
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("totalCommands", specs.size)
                .put("totalAliases", aliasCount)
                .put("groupsCovered", groupsCovered)
                .put("duplicateCount", duplicates.size)
                .put("incompleteCount", incomplete.size)
                .put("manualSha256", manualSha)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.TERMINAL,
            action = "qe0241_term_docs_audit",
            summary = "CLI introspection: ${specs.size} cmds, $aliasCount aliases, groups=$groupsCovered/${QazCmdGroup.entries.size}, dupes=${duplicates.size}",
            outcome = if (duplicates.isEmpty() && incomplete.isEmpty()) "OK" else "WARN",
        )

        return QazCommandIntrospectionReport(
            totalRegisteredCommands = specs.size,
            totalAliases = aliasCount,
            groupsCovered = groupsCovered,
            totalGroups = QazCmdGroup.entries.size,
            duplicatePrimaryNames = duplicates,
            incompleteSpecs = incomplete,
            manualRelativePath = MANUAL_RELATIVE_PATH,
            manualSha256 = manualSha,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazCommandIntrospectionReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 3 (QE.0241–QE.0250) — COMMAND INTROSPECTION & MAN PAGES ===")
        appendLine("Registry   : ${report.totalRegisteredCommands} commands · ${report.totalAliases} aliases · ${report.groupsCovered}/${report.totalGroups} groups")
        appendLine("Integrity  : Duplicates=${report.duplicatePrimaryNames.size} · IncompleteSpecs=${report.incompleteSpecs.size} · Status=${if (report.allPassed) "PASS" else "WARN"}")
        appendLine("Manual     : L3/${report.manualRelativePath} (sha=${report.manualSha256.take(12)}…) · ${report.durationMicros}us")
        append("Usage      : qaz-qe-man [audit | <cmd> | fuzzy <query> | export]")
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var ni = 0
        var hi = 0
        while (ni < needle.length && hi < haystack.length) {
            if (needle[ni] == haystack[hi]) ni++
            hi++
        }
        return ni == needle.length
    }
}
