package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazMacroRecipe(
    val id: String,
    val title: String,
    val description: String,
    val parameters: List<String>,
    val steps: List<String>,
    val builtIn: Boolean = false,
)

data class QazMacroRecipeExpansionResult(
    val recipeId: String,
    val expandedSteps: List<String>,
    val fingerprintSha256: String,
    val allowed: Boolean,
    val blockReason: String?,
)

data class QazMacroAuditReport(
    val builtInRecipeCount: Int,
    val customRecipeCount: Int,
    val expansionVerified: Boolean,
    val injectionGuardVerified: Boolean,
    val stepCapGuardVerified: Boolean,
    val persistenceVerified: Boolean,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = expansionVerified && injectionGuardVerified && stepCapGuardVerified && persistenceVerified
}

/**
 * QE.0231–QE.0240 [term_macros]: Parameterized Command Macros & Replayable Recipes Engine.
 *
 * Provides typed `$1..$N` and `${1:-default}` macro recipes with shell-metacharacter injection
 * defense, bounded step ceilings (`<= 16`), dry-run expansion previews, deterministic SHA-256
 * replay fingerprints, and atomic Tier 1 recipe storage.
 */
object QazParameterizedMacroRecipeEngine {

    const val SCHEMA_VERSION: String = "qaz-term-macros-v1"
    const val MAX_STEPS_PER_RECIPE: Int = 16
    const val MAX_CUSTOM_RECIPES: Int = 24
    private const val RECIPES_FILE = "qe_terminal_macro_recipes.json"

    private val UNSAFE_PARAM_TOKENS = listOf(";", "&&", "||", "|", "`", "$(", ">", "<", "\n", "\r", "\u0000")

    val BUILTIN_RECIPES: List<QazMacroRecipe> = listOf(
        QazMacroRecipe(
            id = "tier_audit",
            title = "Tier Containment & Health Sweep",
            description = "Inspect active tier health, containment guard, and boot verification.",
            parameters = listOf("tier"),
            steps = listOf(
                "qaz-tier \${1:-3}",
                "qaz-qe-contain probe",
                "qaz-qe-boot verify",
            ),
            builtIn = true,
        ),
        QazMacroRecipe(
            id = "py_smoke",
            title = "Python Era 2 Parity Smoke",
            description = "Audit stdlib parity, Tier 4 package resolution, and reproducible pytest suite.",
            parameters = listOf("module"),
            steps = listOf(
                "qaz-qe-pystdlib module \${1:-qaz_math}",
                "qaz-qe-pypkg audit",
                "qaz-qe-pytest run",
            ),
            builtIn = true,
        ),
        QazMacroRecipe(
            id = "hash_note",
            title = "Hash & Inspect Tier 3 Note",
            description = "Verify SHA-256 checksum and lint a target note file safely.",
            parameters = listOf("path"),
            steps = listOf(
                "stat \${1:-notes/WORKFLOW.md}",
                "sha256sum \${1:-notes/WORKFLOW.md}",
                "qaz-lint \${1:-notes/WORKFLOW.md}",
            ),
            builtIn = true,
        ),
        QazMacroRecipe(
            id = "status_sweep",
            title = "Offline Release Status Sweep",
            description = "Run offline policy, version progression, and thermal governor checks.",
            parameters = emptyList(),
            steps = listOf(
                "qaz-qe-policy audit",
                "qaz-qe-version verify",
                "qaz-governor status",
            ),
            builtIn = true,
        ),
    )

    private fun recipesFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), RECIPES_FILE)

    fun listRecipes(context: Context): List<QazMacroRecipe> =
        BUILTIN_RECIPES + loadCustomRecipes(context)

    fun saveCustomRecipe(context: Context, recipe: QazMacroRecipe): Result<QazMacroRecipe> {
        val cleanId = recipe.id.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Recipe ID cannot be empty"))
        if (BUILTIN_RECIPES.any { it.id == cleanId }) {
            return Result.failure(IllegalArgumentException("Cannot overwrite built-in recipe '$cleanId'"))
        }
        if (recipe.steps.isEmpty()) {
            return Result.failure(IllegalArgumentException("Recipe must contain at least 1 step"))
        }
        if (recipe.steps.size > MAX_STEPS_PER_RECIPE) {
            return Result.failure(IllegalArgumentException("Recipe exceeds max $MAX_STEPS_PER_RECIPE steps"))
        }
        val existing = loadCustomRecipes(context).filterNot { it.id == cleanId }
        if (existing.size >= MAX_CUSTOM_RECIPES) {
            return Result.failure(IllegalArgumentException("Custom recipe ceiling reached ($MAX_CUSTOM_RECIPES)"))
        }
        val normalized = recipe.copy(id = cleanId, builtIn = false)
        persistCustomRecipes(context, existing + normalized)
        return Result.success(normalized)
    }

    fun expandRecipe(
        context: Context,
        recipeId: String,
        args: List<String>,
    ): QazMacroRecipeExpansionResult {
        val recipe = listRecipes(context).firstOrNull { it.id.equals(recipeId.trim(), ignoreCase = true) }
            ?: return QazMacroRecipeExpansionResult(
                recipeId = recipeId,
                expandedSteps = emptyList(),
                fingerprintSha256 = "",
                allowed = false,
                blockReason = "Unknown macro recipe '$recipeId'",
            )

        // Validate every supplied parameter against shell metacharacter injection
        args.forEachIndexed { idx, value ->
            val bad = UNSAFE_PARAM_TOKENS.firstOrNull { value.contains(it) }
            if (bad != null) {
                return QazMacroRecipeExpansionResult(
                    recipeId = recipe.id,
                    expandedSteps = emptyList(),
                    fingerprintSha256 = "",
                    allowed = false,
                    blockReason = "Parameter \$${idx + 1} rejected: unsafe shell metacharacter '$bad'",
                )
            }
        }

        val defaultPattern = Regex("""\$\{(\d+):-([^}]*)\}""")
        val simplePattern = Regex("""\$(\d+)""")

        val expanded = recipe.steps.map { rawStep ->
            var out = defaultPattern.replace(rawStep) { m ->
                val idx = (m.groupValues[1].toIntOrNull() ?: 1) - 1
                val fallback = m.groupValues[2]
                args.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: fallback
            }
            out = simplePattern.replace(out) { m ->
                val idx = (m.groupValues[1].toIntOrNull() ?: 1) - 1
                args.getOrNull(idx).orEmpty()
            }
            out.trim()
        }

        val digest = QazAtomicPersistenceEngine.sha256Hex(
            ("${recipe.id}|" + expanded.joinToString("\n")).toByteArray(Charsets.UTF_8),
        )
        return QazMacroRecipeExpansionResult(
            recipeId = recipe.id,
            expandedSteps = expanded,
            fingerprintSha256 = digest,
            allowed = true,
            blockReason = null,
        )
    }

    fun runMacroAudit(context: Context): QazMacroAuditReport {
        val startNs = System.nanoTime()

        // 1. Expand built-in parameterized recipe with explicit + default args
        val exp = expandRecipe(context, "py_smoke", listOf("qaz_json"))
        val expDefault = expandRecipe(context, "py_smoke", emptyList())
        val expansionOk = exp.allowed &&
            exp.expandedSteps.firstOrNull() == "qaz-qe-pystdlib module qaz_json" &&
            expDefault.allowed &&
            expDefault.expandedSteps.firstOrNull() == "qaz-qe-pystdlib module qaz_math" &&
            exp.fingerprintSha256.length == 64

        // 2. Shell metacharacter injection guard
        val inj1 = expandRecipe(context, "py_smoke", listOf("qaz_math; rm -rf /"))
        val inj2 = expandRecipe(context, "hash_note", listOf("$(cat /etc/passwd)"))
        val injectionOk = !inj1.allowed && !inj2.allowed

        // 3. Step ceiling (>16 steps) guard
        val overStepRecipe = QazMacroRecipe(
            id = "too_many_steps",
            title = "Oversized",
            description = "Should be blocked",
            parameters = emptyList(),
            steps = (1..(MAX_STEPS_PER_RECIPE + 2)).map { "echo $it" },
        )
        val stepCapOk = saveCustomRecipe(context, overStepRecipe).isFailure

        // 4. Custom recipe atomic persistence round-trip
        val probe = QazMacroRecipe(
            id = "qe_era3_probe",
            title = "Era 3 Terminal Probe",
            description = "Verifies VT/ANSI and pipeline engines.",
            parameters = listOf("label"),
            steps = listOf("qaz-qe-vt audit", "qaz-qe-pipes eval \"echo \${1:-ok} | upper\""),
        )
        val saved = saveCustomRecipe(context, probe).isSuccess
        val reloaded = loadCustomRecipes(context).any { it.id == "qe_era3_probe" }
        val persistOk = saved && reloaded

        val customCount = loadCustomRecipes(context).size
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.MACRO,
            action = "qe0231_term_macros_audit",
            summary = "Macro recipe audit: builtIn=${BUILTIN_RECIPES.size}, custom=$customCount, expansion=$expansionOk, injectionGuard=$injectionOk, stepCap=$stepCapOk",
            outcome = if (expansionOk && injectionOk && stepCapOk && persistOk) "OK" else "WARN",
        )

        return QazMacroAuditReport(
            builtInRecipeCount = BUILTIN_RECIPES.size,
            customRecipeCount = customCount,
            expansionVerified = expansionOk,
            injectionGuardVerified = injectionOk,
            stepCapGuardVerified = stepCapOk,
            persistenceVerified = persistOk,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazMacroAuditReport, recipes: List<QazMacroRecipe>): String = buildString {
        appendLine("=== Q EVOLUTION ERA 3 (QE.0231–QE.0240) — PARAMETERIZED MACRO RECIPES ===")
        appendLine("Catalog    : ${report.builtInRecipeCount} built-in + ${report.customRecipeCount} custom recipes (cap $MAX_STEPS_PER_RECIPE steps/recipe)")
        appendLine("Guards     : Expansion=${report.expansionVerified} · InjectionBlock=${report.injectionGuardVerified} · StepCap=${report.stepCapGuardVerified} · Persist=${report.persistenceVerified}")
        recipes.take(6).forEach { r ->
            val tag = if (r.builtIn) "BUILTIN" else "CUSTOM"
            appendLine("  [$tag] ${r.id} (${r.steps.size} steps) — ${r.title}")
        }
        appendLine("Latency    : ${report.durationMicros}us")
        append("Usage      : qaz-qe-macros [audit | list | preview <recipeId> [args...]]")
    }

    private fun loadCustomRecipes(context: Context): List<QazMacroRecipe> {
        val (root, _) = QazAtomicPersistenceEngine.readJsonOrRecover(recipesFile(context)) {
            JSONObject().put("schema", SCHEMA_VERSION).put("recipes", JSONArray())
        }
        val arr = root.optJSONArray("recipes") ?: return emptyList()
        val out = mutableListOf<QazMacroRecipe>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val paramsArr = obj.optJSONArray("parameters") ?: JSONArray()
            val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
            val params = (0 until paramsArr.length()).map { paramsArr.optString(it) }.filter { it.isNotEmpty() }
            val steps = (0 until stepsArr.length()).map { stepsArr.optString(it) }.filter { it.isNotEmpty() }
            if (steps.isNotEmpty()) {
                out += QazMacroRecipe(
                    id = obj.optString("id", "custom_$i"),
                    title = obj.optString("title", "Custom Macro"),
                    description = obj.optString("description", ""),
                    parameters = params,
                    steps = steps.take(MAX_STEPS_PER_RECIPE),
                    builtIn = false,
                )
            }
        }
        return out
    }

    private fun persistCustomRecipes(context: Context, recipes: List<QazMacroRecipe>) {
        val arr = JSONArray()
        recipes.take(MAX_CUSTOM_RECIPES).forEach { r ->
            val pArr = JSONArray().apply { r.parameters.forEach { put(it) } }
            val sArr = JSONArray().apply { r.steps.forEach { put(it) } }
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("title", r.title)
                    .put("description", r.description)
                    .put("parameters", pArr)
                    .put("steps", sArr),
            )
        }
        QazAtomicPersistenceEngine.writeJsonAtomic(
            recipesFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("recipes", arr)
                .put("updatedAtMs", System.currentTimeMillis()),
        )
    }
}
