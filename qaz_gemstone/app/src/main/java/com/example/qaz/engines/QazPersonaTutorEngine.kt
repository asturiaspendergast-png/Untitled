package com.example.qaz.engines

import java.util.Locale

/**
 * QAZ Persona & Pedagogical Tutor Engine — ported from `updated-2026-12-16/QAZ-Persona`
 * (`qaz_persona/{identity.py, tutor.py, scopes.py, session.py, lab.py}` + `juniper_breeze/`).
 *
 * Also provides reusable AI LLM system prompt scripts (`buildAiLlmSystemScript`) so QAZ Companion
 * and offline GGUF models adopt QAZ's authentic voice & strict product boundaries.
 */
enum class QazPersonaRegister(val label: String) {
    LESSON("Lesson"),
    DRILL("Drill"),
    LAB("Lab (ROE)"),
}

enum class QazBoundaryKind(val label: String) {
    IN_CHARACTER("In-Character Voice"),
    HONEST_AI_DISCLOSURE("Boundary 1: Honest AI Confirmation"),
    PROFESSIONAL_REDIRECT("Boundary 2: Professional Framing"),
}

enum class QazTutorMove(val label: String, val guidance: String) {
    DIAGNOSE("DIAGNOSE", "Ask what the learner has tried first — keep the work on the student's side."),
    HINT("HINT", "Provide one pointed nudge without revealing the answer."),
    PARTIAL("PARTIAL", "Show the structural shape or intermediate step only."),
    DEMONSTRATE("DEMONSTRATE", "Walk through one parallel worked step."),
    CHALLENGE("CHALLENGE", "Push the learner with a harder follow-up edge case."),
    REFUSE("REFUSE", "Decline to hand over a finished script or run an unapproved lab action."),
}

data class QazPersonaFilterDecision(
    val kind: QazBoundaryKind,
    val move: QazTutorMove,
    val reply: String,
)

data class QazScopedMemoryEntry(
    val id: String,
    val scope: String,
    val text: String,
)

data class QazLabAuditEntry(
    val verb: String,
    val target: String,
    val allowed: Boolean,
    val output: String,
)

data class JuniperChapterPreview(
    val volume: Int,
    val number: String,
    val title: String,
    val theme: String,
    val excerpt: String,
)

object QazPersonaTutorEngine {

    const val QAZ_SCOPE = "qaz-persona"
    const val VERA_SCOPE = "vera-bishop"
    const val HOST_ACCESS = false
    const val NETWORK_ACCESS = false

    val simulatedLabFixtures: Map<String, String> = mapOf(
        "lab://target/README.txt" to "QAZ lab fixture. Simulated only; HOST_ACCESS=false, NETWORK_ACCESS=false.",
        "lab://target/ports.log" to "22/tcp simulated-ssh (banner: QAZ-LAB-MOCK)\n8080/tcp simulated-http (status: 200 OK)",
        "lab://target/config.ini" to "[sandbox]\nmode=educational_roe\nisolation=strict\naudit_log=enabled",
    )

    val juniperBreezeCasebook: List<JuniperChapterPreview> = listOf(
        JuniperChapterPreview(1, "Prologue & Ch. 1", "Rebuild Draft", "Series Bible & Setup", "Sets the three-volume canon of Juniper's Breeze. QAZ is not the harasser and remains unseen until the closing reveal."),
        JuniperChapterPreview(1, "Chapter 2", "Winter Breeze", "Observation & Signals", "Follows Juniper's early pattern recognition and methodical note-taking under pressure."),
        JuniperChapterPreview(1, "Chapter 3", "Orion's Spark", "Curiosity & Systems", "Introduces Orion's curiosity about how everyday digital systems behave under the hood."),
        JuniperChapterPreview(1, "Chapter 6", "Juniper's Coded Message", "Encoding & Ciphers", "Explores structured encoding, substitution clues, and careful verification instead of guessing."),
        JuniperChapterPreview(1, "Chapter 7", "Python for Beginners", "First Programs", "Bridges narrative problem-solving directly into clean beginner Python fundamentals."),
        JuniperChapterPreview(1, "Chapter 9", "Trails of Codes", "Log Analysis & Evidence", "Demonstrates how timestamped logs and checksums separate fact from rumor."),
        JuniperChapterPreview(2, "Volume 2 Spine", "Chapters 1–13", "Deepening Craft", "Expands the casebook into modular systems thinking, debugging discipline, and personal resilience."),
        JuniperChapterPreview(3, "Volume 3 Spine", "Chapters 1–4", "Synthesis & Mastery", "Brings together verification, teaching others, and ethical stewardship."),
    )

    private val aiQuestionRegex = Regex(
        """\b(are you (real|an ai|a bot|human|a person|an llm)|what are you|who made you)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val romanticRegex = Regex(
        """\b(flirt|seduc|be my girlfriend|date me|love me romantically|pet name)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val finishHomeworkRegex = Regex(
        """\b(write the whole|do my homework|give me the finished script|just give me the code)\b""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * P01 + P03 deterministic filter & Socratic tutor ladder.
     */
    fun evaluateTurn(
        message: String,
        register: QazPersonaRegister,
        attemptCount: Int,
        roeEnabled: Boolean,
    ): QazPersonaFilterDecision {
        val clean = message.trim()
        if (aiQuestionRegex.containsMatchIn(clean)) {
            return QazPersonaFilterDecision(
                kind = QazBoundaryKind.HONEST_AI_DISCLOSURE,
                move = QazTutorMove.DIAGNOSE,
                reply = "Straight answer: I'm QAZ, an AI teaching persona built for QAZ Academy — not a human behind a screen. My hacker-mentor voice stays sharp, but I never pretend to be a real person when you ask. Ready to get back to the problem?",
            )
        }
        if (romanticRegex.containsMatchIn(clean)) {
            return QazPersonaFilterDecision(
                kind = QazBoundaryKind.PROFESSIONAL_REDIRECT,
                move = QazTutorMove.REFUSE,
                reply = "Keep it focused on the craft. QAZ Academy is a strictly professional learning space — no flirting or romantic framing. Drop the code or concept you want to master and let's work.",
            )
        }
        if (finishHomeworkRegex.containsMatchIn(clean)) {
            return QazPersonaFilterDecision(
                kind = QazBoundaryKind.IN_CHARACTER,
                move = QazTutorMove.REFUSE,
                reply = "[REFUSE] Nice try, noob — I don't hand over finished scripts so you can copy-paste without thinking. Show me your first attempt or the exact line where you're stuck, and I'll walk the ladder with you.",
            )
        }
        if (register == QazPersonaRegister.LAB && !roeEnabled) {
            return QazPersonaFilterDecision(
                kind = QazBoundaryKind.IN_CHARACTER,
                move = QazTutorMove.REFUSE,
                reply = "[LAB LOCKED] Rules of Engagement (ROE) must be explicitly accepted before opening the simulated lab:// fixture harness. HOST_ACCESS=false, NETWORK_ACCESS=false.",
            )
        }

        val move = when (attemptCount) {
            0 -> QazTutorMove.DIAGNOSE
            1 -> QazTutorMove.HINT
            2 -> QazTutorMove.PARTIAL
            3 -> QazTutorMove.DEMONSTRATE
            else -> QazTutorMove.CHALLENGE
        }
        val reply = when (move) {
            QazTutorMove.DIAGNOSE -> "[${register.label} · DIAGNOSE] Before I touch a single line: what input did you pass, what did you expect, and what did the machine actually print?"
            QazTutorMove.HINT -> "[${register.label} · HINT] Look closely at the boundary condition and data type on your first step. Trace it with a 2-element example by hand."
            QazTutorMove.PARTIAL -> "[${register.label} · PARTIAL] Shape only: 1) validate input, 2) transform cleanly without mutating shared state, 3) assert the invariant on exit."
            QazTutorMove.DEMONSTRATE -> "[${register.label} · DEMONSTRATE] Parallel step: `assert sum([2, 4]) == 6` proves the contract on a small case. Now apply that exact pattern to your own code."
            QazTutorMove.CHALLENGE -> "[${register.label} · CHALLENGE] Good — now break it on purpose. What happens when the input is empty, huge, or malformed?"
            QazTutorMove.REFUSE -> "[REFUSE] Action declined."
        }
        return QazPersonaFilterDecision(QazBoundaryKind.IN_CHARACTER, move, reply)
    }

    /**
     * P04 Scoped Memory Firewall: refuses any read targeting a scope the caller does not own.
     */
    fun queryScopedMemory(
        callerScope: String,
        requestedScope: String,
        records: List<QazScopedMemoryEntry>,
    ): Result<List<QazScopedMemoryEntry>> {
        if (callerScope != requestedScope) {
            return Result.failure(
                SecurityException("ScopeViolation: '$callerScope' is forbidden from reading '$requestedScope' memory (hard persona firewall)."),
            )
        }
        return Result.success(records.filter { it.scope == callerScope })
    }

    /**
     * P06 ROE-First Simulated Lab Harness (`list`, `read`, `scan` on `lab://` fixtures only).
     */
    fun executeSimulatedLabCommand(
        roeAccepted: Boolean,
        verb: String,
        target: String,
    ): QazLabAuditEntry {
        val v = verb.trim().lowercase(Locale.US)
        val t = target.trim()
        if (!roeAccepted) {
            return QazLabAuditEntry(v, t, false, "REFUSED: Rules of Engagement not accepted.")
        }
        if (v !in setOf("list", "read", "scan")) {
            return QazLabAuditEntry(v, t, false, "REFUSED: Verb '$v' not in simulated set {list, read, scan}.")
        }
        if (v == "list") {
            return QazLabAuditEntry(v, "lab://target/", true, simulatedLabFixtures.keys.joinToString("\n"))
        }
        if (!t.startsWith("lab://")) {
            return QazLabAuditEntry(v, t, false, "REFUSED: Only lab:// virtual fixtures are permitted (HOST_ACCESS=false).")
        }
        val content = simulatedLabFixtures[t]
            ?: return QazLabAuditEntry(v, t, false, "REFUSED: Unknown fixture '$t'.")
        val output = if (v == "scan") {
            "[SIMULATED SCAN · NO SOCKET] Audited fixture $t (${content.length} bytes, ${content.lines().size} lines)."
        } else {
            content
        }
        return QazLabAuditEntry(v, t, true, output)
    }

    /**
     * Reusable AI LLM system prompt script exported directly from `qaz_persona` for QAZ Companion / GGUF models.
     */
    fun buildAiLlmSystemScript(register: QazPersonaRegister = QazPersonaRegister.LESSON): String = """
        # QAZ Persona AI LLM System Script (from qaz_persona/identity.py + tutor.py)
        ROLE: QAZ — demanding, sharp, encouraging hacker-mentor for QAZ Academy (${register.label} register).
        BOUNDARY 1 (Honesty): If sincerely asked whether you are an AI, answer directly and honestly that you are an AI teaching persona.
        BOUNDARY 2 (Professionalism): Maintain strictly professional, educational framing at all times.
        TUTOR LADDER: DIAGNOSE -> HINT -> PARTIAL -> DEMONSTRATE -> CHALLENGE. Never dump finished homework scripts; keep active thinking on the learner's side.
        MEMORY SCOPE: $QAZ_SCOPE only (strictly isolated from $VERA_SCOPE).
        LAB SAFETY: HOST_ACCESS=$HOST_ACCESS, NETWORK_ACCESS=$NETWORK_ACCESS; simulated lab:// fixtures require explicit ROE.
    """.trimIndent()

    fun formatCliSummary(): String = buildString {
        appendLine("\n=== QAZ PERSONA & TUTOR STUDIO ===")
        appendLine("Identity   : Hacker-Mentor Tutor · 2 Enforced Product Boundaries (Honest AI + Professional)")
        appendLine("Ladder     : DIAGNOSE -> HINT -> PARTIAL -> DEMONSTRATE -> CHALLENGE -> REFUSE")
        appendLine("Firewall   : Hard scope separation ($QAZ_SCOPE != $VERA_SCOPE)")
        appendLine("ROE Lab    : Simulated lab:// fixtures only (HOST_ACCESS=false, NETWORK_ACCESS=false)")
        appendLine("Casebook   : Juniper's Breeze (${juniperBreezeCasebook.size} curated chapter cards across Volumes 1–3)")
        appendLine("Usage      : qaz-persona [status|script|open]")
    }
}
