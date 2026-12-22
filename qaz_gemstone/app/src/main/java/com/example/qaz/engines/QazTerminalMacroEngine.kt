package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazTerminalMacro(
    val name: String,
    val description: String,
    val steps: List<String>,
    val parameterHints: List<String> = emptyList(),
    val builtIn: Boolean = false,
)

data class QazMacroExpansionResult(
    val macroName: String,
    val expandedSteps: List<String>,
    val error: String? = null,
)

/**
 * Qphase 08: Terminal Macro Recorder & Parameterized Pipeline Templates.
 *
 * Persists named multi-command shell pipelines with typed `$1`/`$2`/`$3` parameters in Tier 2
 * (`macros/qaz_macros.json`) and supports safe recording + parameterized expansion.
 */
object QazTerminalMacroEngine {

    private const val MACROS_DIR = "macros"
    private const val MACROS_FILE = "qaz_macros.json"

    @Volatile
    private var recordingActive: Boolean = false

    private val recordingBuffer = mutableListOf<String>()

    val BUILTIN_MACROS: List<QazTerminalMacro> = listOf(
        QazTerminalMacro(
            name = "sys_audit",
            description = "Run version truth, Qphase 00-50 status, and QAZ Python self-tests",
            steps = listOf("qaz-phase status", "qaz-py test", "qaz-bus status"),
            builtIn = true,
        ),
        QazTerminalMacro(
            name = "py_inspect",
            description = "Inspect a QAZ Python module and run a named function",
            steps = listOf("qaz-py inspect $1", "qaz-py run $1.$2"),
            parameterHints = listOf("module_name", "function_name"),
            builtIn = true,
        ),
        QazTerminalMacro(
            name = "hash_text",
            description = "Compute SHA-256 and Base64 for input string",
            steps = listOf("qaz-py run qaz_hashlib.sha256 $1", "qaz-py run qaz_base64.encode $1"),
            parameterHints = listOf("text"),
            builtIn = true,
        ),
        QazTerminalMacro(
            name = "evolution_brief",
            description = "Inspect Step 50 Q Evolution 00 Remaster Gate and Era summary",
            steps = listOf("qaz-evolution remaster", "qaz-evolution era $1"),
            parameterHints = listOf("era_1_to_10"),
            builtIn = true,
        ),
    )

    private fun storeFile(context: Context): File =
        File(File(QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL), MACROS_DIR).apply { mkdirs() }, MACROS_FILE)

    fun isRecording(): Boolean = recordingActive

    fun startRecording() {
        synchronized(recordingBuffer) {
            recordingBuffer.clear()
            recordingActive = true
        }
        QazSubsystemEventBus.publish(QazEventDomain.MACRO, "record_start", "Terminal macro recording started")
    }

    fun recordStepIfActive(commandLine: String) {
        if (!recordingActive) return
        val trimmed = commandLine.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("qaz-macro")) return
        synchronized(recordingBuffer) {
            if (recordingBuffer.size < 32) recordingBuffer.add(trimmed)
        }
    }

    fun stopRecordingAndSave(context: Context, rawName: String, description: String = "Recorded terminal macro"): QazTerminalMacro? {
        val steps: List<String>
        synchronized(recordingBuffer) {
            recordingActive = false
            steps = recordingBuffer.toList()
            recordingBuffer.clear()
        }
        if (steps.isEmpty()) return null
        return saveMacro(context, rawName, steps, description)
    }

    fun listMacros(context: Context): List<QazTerminalMacro> {
        val custom = loadCustomMacros(context)
        val byName = linkedMapOf<String, QazTerminalMacro>()
        BUILTIN_MACROS.forEach { byName[it.name] = it }
        custom.forEach { byName[it.name] = it }
        return byName.values.toList()
    }

    fun findMacro(context: Context, name: String): QazTerminalMacro? =
        listMacros(context).firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun saveMacro(
        context: Context,
        rawName: String,
        steps: List<String>,
        description: String = "User Tier 2 macro",
    ): QazTerminalMacro {
        val cleanName = sanitizeMacroName(rawName)
        val cleanSteps = steps.map { it.trim() }.filter { it.isNotEmpty() }.take(32)
        val hints = detectParamPlaceholders(cleanSteps)
        val macro = QazTerminalMacro(
            name = cleanName,
            description = description.trim().ifEmpty { "User Tier 2 macro" },
            steps = cleanSteps,
            parameterHints = hints,
            builtIn = false,
        )
        val custom = loadCustomMacros(context).filterNot { it.name.equals(cleanName, ignoreCase = true) } + macro
        persistCustomMacros(context, custom)
        QazSubsystemEventBus.publish(QazEventDomain.MACRO, "save", "$cleanName (${cleanSteps.size} step(s))")
        return macro
    }

    fun deleteMacro(context: Context, name: String): Boolean {
        val existing = loadCustomMacros(context)
        val remaining = existing.filterNot { it.name.equals(name.trim(), ignoreCase = true) }
        if (remaining.size == existing.size) return false
        persistCustomMacros(context, remaining)
        QazSubsystemEventBus.publish(QazEventDomain.MACRO, "delete", name.trim())
        return true
    }

    fun expandMacro(macro: QazTerminalMacro, args: List<String>): QazMacroExpansionResult {
        val requiredIndices = Regex("""\$(\d+)""")
            .findAll(macro.steps.joinToString("\n"))
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .distinct()
            .sorted()
            .toList()

        val maxReq = requiredIndices.maxOrNull() ?: 0
        if (args.size < maxReq) {
            return QazMacroExpansionResult(
                macroName = macro.name,
                expandedSteps = emptyList(),
                error = "Macro '${macro.name}' requires $maxReq parameter(s) (${macro.parameterHints.joinToString(", ")}), got ${args.size}.",
            )
        }
        // Reject unsafe control chars or command chaining injections inside parameter values
        for ((idx, arg) in args.withIndex()) {
            if (arg.any { it == '\u0000' || it == '\n' || it == '\r' } ||
                arg.contains("&&") || arg.contains(";") || arg.contains("`") || arg.contains("$(")
            ) {
                return QazMacroExpansionResult(
                    macroName = macro.name,
                    expandedSteps = emptyList(),
                    error = "Security guard rejected unsafe characters in macro parameter \$${idx + 1}.",
                )
            }
        }
        val expanded = macro.steps.map { step ->
            var line = step
            args.forEachIndexed { idx, value ->
                line = line.replace("\$${idx + 1}", value)
            }
            line
        }
        return QazMacroExpansionResult(macroName = macro.name, expandedSteps = expanded)
    }

    fun formatMacroListReport(context: Context): String {
        val macros = listMacros(context)
        return buildString {
            appendLine("=== QAZ TERMINAL MACROS (Qphase 08 · ${macros.size} available · rec=${if (recordingActive) "ON" else "OFF"}) ===")
            macros.forEach { m ->
                val tag = if (m.builtIn) "[built-in]" else "[tier2]   "
                val params = if (m.parameterHints.isNotEmpty()) " args=(${m.parameterHints.joinToString(", ")})" else ""
                appendLine("  $tag ${m.name.padEnd(16)} (${m.steps.size} steps)$params — ${m.description}")
            }
            append("Usage: qaz-macro [ls|show <name>|save <name> <step1 ; step2>|run <name> [args]|del <name>|rec start|rec stop <name>]")
        }
    }

    private fun sanitizeMacroName(raw: String): String =
        raw.trim().lowercase().replace(Regex("""[^a-z0-9_\-]"""), "_").ifEmpty { "custom_macro" }.take(32)

    private fun detectParamPlaceholders(steps: List<String>): List<String> =
        Regex("""\$(\d+)""").findAll(steps.joinToString(" "))
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .distinct()
            .sorted()
            .map { "arg$it" }
            .toList()

    private fun loadCustomMacros(context: Context): List<QazTerminalMacro> {
        val file = storeFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONObject(file.readText(Charsets.UTF_8)).optJSONArray("macros") ?: return emptyList()
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val stepArr = obj.optJSONArray("steps") ?: JSONArray()
                val hintArr = obj.optJSONArray("parameterHints") ?: JSONArray()
                QazTerminalMacro(
                    name = obj.getString("name"),
                    description = obj.optString("description", "User Tier 2 macro"),
                    steps = (0 until stepArr.length()).map { stepArr.getString(it) },
                    parameterHints = (0 until hintArr.length()).map { hintArr.getString(it) },
                    builtIn = false,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistCustomMacros(context: Context, macros: List<QazTerminalMacro>) {
        val arr = JSONArray()
        macros.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("name", m.name)
                    put("description", m.description)
                    put("steps", JSONArray(m.steps))
                    put("parameterHints", JSONArray(m.parameterHints))
                }
            )
        }
        val payload = JSONObject().apply {
            put("format", "qaz-terminal-macros-v1")
            put("macros", arr)
        }.toString(2)
        storeFile(context).writeText(payload, Charsets.UTF_8)
    }
}
