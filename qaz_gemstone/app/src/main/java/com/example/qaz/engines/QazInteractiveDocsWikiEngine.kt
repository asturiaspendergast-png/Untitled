package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import java.io.File
import java.util.Locale

data class QazWikiArticle(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val body: String,
    val drillCommand: String,
)

/**
 * Qphase 43: Interactive Offline Documentation Wiki & Guided Drills.
 *
 * Turns QAZ command docs, Python modules, 4-tier storage architecture, and SecDev
 * doctrine into a searchable offline in-app handbook with runnable guided drills
 * tracked atomically in Tier 1 storage.
 */
object QazInteractiveDocsWikiEngine {

    private const val STORE_REL_PATH = "docs_wiki/completed_drills.json"

    val articles: List<QazWikiArticle> = listOf(
        QazWikiArticle(
            id = "doctrine",
            title = "QAZ Doctrine & Offline-First Architecture",
            category = "Core",
            summary = "Evidence-first, rootless, modular, zero-DCL engineering discipline.",
            body = "QAZ GEMSTONE runs 100% offline-first inside standard Android app-private tiers (L1–L4) with zero broad storage permissions, zero dynamic executable loading (.so/.dex/.jar), and honest rootless hardware telemetry.",
            drillCommand = "qaz-trust",
        ),
        QazWikiArticle(
            id = "four_tier_storage",
            title = "Four-Tier Isolation Model (L1–L4) & SAF",
            category = "Storage",
            summary = "How L1 sandbox root, L2 shell config, L3 dev workflow, and L4 Python/storage stay separated.",
            body = "L1 protects critical config & integrity ledgers. L2 holds terminal macros & environment presets. L3 hosts editable source workspaces, reports & diffs. L4 stores Python notebooks, sparse VFS volumes & encrypted .qazbk1 backups.",
            drillCommand = "qaz-rescue",
        ),
        QazWikiArticle(
            id = "python_modules",
            title = "QAZ Methodology Python Stdlib & App Bridges",
            category = "Python",
            summary = "Using the 18 bundled offline QAZ Python modules across terminal and notebooks.",
            body = "Run `qaz-py ls` to list all 12 stdlib-modeled modules and 6 live app bridges (qaz_atlas, qaz_ocarina, qaz_gems, qaz_desktop, qaz_phase, qaz_telemetry). Every module is SHA-256 verified.",
            drillCommand = "qaz-py test",
        ),
        QazWikiArticle(
            id = "secdev_fim_and_backups",
            title = "SecDev FIM Hash Chain & Encrypted .qazbk1 Backups",
            category = "Security",
            summary = "Tamper-evident workspace monitoring and AES-256-GCM passphrase-checked backups.",
            body = "Seal Tier 3 snapshots into a SHA-256 hash chain with `qaz-fim seal` and detect drift or ledger tampering with `qaz-fim verify`. Protect snapshots with AES-256-GCM via `qaz-bkdiff`.",
            drillCommand = "qaz-fim verify",
        ),
        QazWikiArticle(
            id = "thermal_and_accessibility",
            title = "Thermal Budget Governance & WCAG Accessibility",
            category = "Performance",
            summary = "Dynamic blur/FFT/AI thread scaling and WCAG 2.1 contrast + 48dp touch auditing.",
            body = "Use `qaz-governor` to verify thermal & frame-jank downscaling, and `qaz-a11y` to inspect real WCAG 2.1 luminance ratios and 1.0x–2.0x dynamic font-scale readiness.",
            drillCommand = "qaz-a11y audit",
        ),
        QazWikiArticle(
            id = "bootloader_recovery",
            title = "Bootloader Diagnostics & Non-Destructive Tier Repair",
            category = "Recovery",
            summary = "Inspecting L1–L4 health, cleaning stale .tmp artifacts, and exporting redacted recovery logs.",
            body = "Run `qaz-repair status` to audit every tier individually, `qaz-repair fix L3` to restore canonical directories without deleting user files, or `qaz-repair export` for a privacy-redacted report.",
            drillCommand = "qaz-repair status",
        ),
    )

    fun search(query: String): List<QazWikiArticle> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return articles
        return articles.filter { a ->
            a.id.contains(q, ignoreCase = true) ||
                a.title.contains(q, ignoreCase = true) ||
                a.category.contains(q, ignoreCase = true) ||
                a.summary.contains(q, ignoreCase = true) ||
                a.body.contains(q, ignoreCase = true) ||
                a.drillCommand.contains(q, ignoreCase = true)
        }
    }

    fun getArticle(id: String): QazWikiArticle? =
        articles.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }

    fun completedDrillIds(context: Context): Set<String> {
        val f = storeFile(context)
        if (!f.isFile) return emptySet()
        return runCatching {
            val arr = JSONArray(f.readText(Charsets.UTF_8))
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun markDrillCompleted(context: Context, articleId: String): Set<String> {
        val valid = getArticle(articleId) ?: return completedDrillIds(context)
        val updated = completedDrillIds(context) + valid.id
        saveCompleted(context, updated)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "wiki_drill_complete",
            summary = "Completed interactive wiki drill '${valid.id}' (`${valid.drillCommand}`)",
            outcome = "OK",
        )
        return updated
    }

    fun clearDrillsForTest(context: Context) {
        saveCompleted(context, emptySet())
    }

    fun formatCliReport(
        context: Context,
        query: String = "",
    ): String = buildString {
        val done = completedDrillIds(context)
        val matched = search(query)
        appendLine("=== QAZ INTERACTIVE OFFLINE DOCS WIKI & DRILLS (Qphase 43) ===")
        appendLine("Progress : ${done.size}/${articles.size} drills completed · Showing ${matched.size} articles")
        matched.forEach { a ->
            val mark = if (a.id in done) "[x]" else "[ ]"
            appendLine("  $mark [${a.id}] ${a.title} (${a.category}) -> drill: `${a.drillCommand}`")
        }
        append("Usage: qaz-wiki [list|search <q>|read <id>|complete <id>]")
    }

    private fun storeFile(context: Context): File {
        val f = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), STORE_REL_PATH)
        f.parentFile?.mkdirs()
        return f
    }

    private fun saveCompleted(context: Context, ids: Set<String>) {
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val arr = JSONArray()
        ids.sorted().forEach { arr.put(it) }
        tmp.writeText(arr.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
