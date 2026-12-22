package com.example.qaz.engines

import java.util.Locale

/**
 * QAZ Academy Educational Engine — ported from `updated-2026-12-16/QAZ-Academy`
 * (`qaz_academy/model.py`, `retrieval.py`) and `QAZ-Persona/qaz_persona/{academy.py, teaching.py}`.
 *
 * Pure offline educational tool:
 * - 4 Authentic Curriculum Tracks (Languages, Programming, Mathematics, Science — 120 modules, 360 packs)
 * - Fail-closed Prerequisite Graph & Personal Track Walker (cycle-safe, evidence-backed)
 * - Honest Cited Lexical Retrieval (always tagged UNVERIFIED lexical match with file/line refs)
 * - Deterministic Worked-Example Teaching Sessions (hint on wrong answer, never advances without proof)
 */
enum class AcademyTrackId(
    val id: String,
    val title: String,
    val subtitle: String,
    val totalModules: Int,
    val accentHex: Long,
) {
    LANGUAGES("languages", "Languages", "Sounds, Decoding, Meaning & Voice", 28, 0xFF38BDF8),
    PROGRAMMING("programming", "Programming", "Algorithms, Abstraction, Data & Systems", 31, 0xFF34D399),
    MATHEMATICS("mathematics", "Mathematics", "Number Sense, Algebra, Calculus & Proof", 29, 0xFFC084FC),
    SCIENCE("science", "Science", "Observation, Biology, Matter & Earth", 32, 0xFFFBBF24),
}

data class AcademyLessonPack(
    val id: String,
    val track: AcademyTrackId,
    val level: String,
    val title: String,
    val summary: String,
    val prereqs: List<String> = emptyList(),
    val citationPath: String,
    val citationLines: String,
    val workedExamplePrompt: String,
    val workedExampleSolution: String,
    val practiceQuestion: String,
    val practiceHint: String,
    val acceptedAnswers: List<String>,
    val masteryQuestion: String,
    val masteryHint: String,
    val masteryAccepted: List<String>,
)

data class AcademyCitationHit(
    val lesson: AcademyLessonPack,
    val score: Int,
    val verificationLabel: String = "UNVERIFIED (Lexical Match)",
    val matchedTerms: List<String>,
)

data class AcademyGraphAudit(
    val valid: Boolean,
    val totalLessons: Int,
    val missingPrereqs: List<String>,
    val cycleDetected: Boolean,
)

enum class TeachingStage(val label: String) {
    WORKED_EXAMPLE("1. Worked Example"),
    PRACTICE("2. Practice Check"),
    MASTERY("3. Mastery Proof"),
    COMPLETED("Completed"),
}

data class AcademyTeachingSessionState(
    val lessonId: String,
    val stage: TeachingStage = TeachingStage.WORKED_EXAMPLE,
    val attemptsOnStage: Int = 0,
    val lastFeedback: String = "Read the worked example carefully, then tap Continue to attempt Practice.",
)

object QazAcademyCurriculumEngine {

    val lessons: List<AcademyLessonPack> = listOf(
        // === PROGRAMMING TRACK (31 modules representative spine) ===
        AcademyLessonPack(
            id = "prog-01-algorithms",
            track = AcademyTrackId.PROGRAMMING,
            level = "Foundation",
            title = "Algorithms and Sequence",
            summary = "Break a real-world problem into unambiguous ordered steps with deterministic exit conditions.",
            prereqs = emptyList(),
            citationPath = "qaz_academy/lessons/programming/01_algorithms_and_sequence.md",
            citationLines = "L12–L48",
            workedExamplePrompt = "Trace: x = 3; x = x * 2; x = x + 4. What is x?",
            workedExampleSolution = "Step 1: x = 3. Step 2: x = 6. Step 3: x = 10. Order matters: adding before multiplying yields 14.",
            practiceQuestion = "Trace: a = 5; a = a + 3; a = a * 2. What is the final value of a?",
            practiceHint = "Evaluate top-to-bottom: compute (5 + 3) first, then double the result.",
            acceptedAnswers = listOf("16"),
            masteryQuestion = "If a loop increments i from 0 while i < 4, how many iterations execute?",
            masteryHint = "Count the values i takes: 0, 1, 2, 3.",
            masteryAccepted = listOf("4", "four"),
        ),
        AcademyLessonPack(
            id = "prog-02-patterns",
            track = AcademyTrackId.PROGRAMMING,
            level = "Foundation",
            title = "Patterns and Abstraction",
            summary = "Factor repeated logic into pure functions with explicit parameters and return contracts.",
            prereqs = listOf("prog-01-algorithms"),
            citationPath = "qaz_academy/lessons/programming/02_patterns_and_abstraction.md",
            citationLines = "L18–L62",
            workedExamplePrompt = "def area(w, h): return w * h  ->  area(4, 7) = 28.",
            workedExampleSolution = "Abstraction replaces duplicated w*h formulas with one named, testable contract.",
            practiceQuestion = "Given def square(n): return n * n, what does square(9) return?",
            practiceHint = "Substitute n = 9 into n * n.",
            acceptedAnswers = listOf("81"),
            masteryQuestion = "What is the term for a function that returns the same output for identical inputs with no side effects?",
            masteryHint = "Two words or one word: ____ function (starts with 'p').",
            masteryAccepted = listOf("pure", "pure function"),
        ),
        AcademyLessonPack(
            id = "prog-03-data",
            track = AcademyTrackId.PROGRAMMING,
            level = "Core",
            title = "Data and Representation",
            summary = "Understand binary, hexadecimal, UTF-8 encoding, arrays, and hash maps.",
            prereqs = listOf("prog-02-patterns"),
            citationPath = "qaz_academy/lessons/programming/03_data_and_representation.md",
            citationLines = "L09–L54",
            workedExamplePrompt = "Convert binary 1010₂ to decimal.",
            workedExampleSolution = "1×8 + 0×4 + 1×2 + 0×1 = 10.",
            practiceQuestion = "Convert binary 1101 (base 2) to decimal.",
            practiceHint = "Sum the powers of 2 where bits are 1: 8 + 4 + 0 + 1.",
            acceptedAnswers = listOf("13"),
            masteryQuestion = "What is hexadecimal 0xFF in decimal?",
            masteryHint = "15×16 + 15 = ?",
            masteryAccepted = listOf("255"),
        ),
        AcademyLessonPack(
            id = "prog-04-first-programs",
            track = AcademyTrackId.PROGRAMMING,
            level = "Core",
            title = "First Programs & Guarded State",
            summary = "Write fail-closed CLI programs with input validation, exit codes, and reproducible tests.",
            prereqs = listOf("prog-03-data"),
            citationPath = "qaz_academy/lessons/programming/04_first_programs.md",
            citationLines = "L21–L77",
            workedExamplePrompt = "Exit code 0 signals success; any non-zero integer signals an error condition.",
            workedExampleSolution = "Shell pipelines inspect exit status so failed stages halt safely instead of corrupting output.",
            practiceQuestion = "In POSIX shells, what integer exit code indicates command success?",
            practiceHint = "A single digit representing zero errors.",
            acceptedAnswers = listOf("0", "zero"),
            masteryQuestion = "Which UNIX operator connects stdout of the left command to stdin of the right command?",
            masteryHint = "A single vertical bar character.",
            masteryAccepted = listOf("|", "pipe"),
        ),

        // === MATHEMATICS TRACK (29 modules representative spine) ===
        AcademyLessonPack(
            id = "math-01-place-value",
            track = AcademyTrackId.MATHEMATICS,
            level = "Foundation",
            title = "Place Value and Number Sense",
            summary = "Decompose base-10 integers, compare magnitudes, and reason about rounding error.",
            prereqs = emptyList(),
            citationPath = "qaz_academy/lessons/mathematics/01_place_value_and_number_sense.md",
            citationLines = "L10–L44",
            workedExamplePrompt = "Expand 4,705 in powers of 10.",
            workedExampleSolution = "4×1000 + 7×100 + 0×10 + 5×1 = 4,705.",
            practiceQuestion = "What is the value of the digit 6 in 56,210?",
            practiceHint = "The 6 sits in the thousands place.",
            acceptedAnswers = listOf("6000", "6,000"),
            masteryQuestion = "Round 3,482 to the nearest hundred.",
            masteryHint = "Look at the tens digit (8 >= 5), so round the hundreds digit up.",
            masteryAccepted = listOf("3500", "3,500"),
        ),
        AcademyLessonPack(
            id = "math-02-fractions",
            track = AcademyTrackId.MATHEMATICS,
            level = "Core",
            title = "Fractions, Ratios and Exact Rationals",
            summary = "Operate on exact rational fractions without floating-point rounding drift.",
            prereqs = listOf("math-01-place-value"),
            citationPath = "qaz_academy/lessons/mathematics/04_fractions_and_decimals.md",
            citationLines = "L14–L59",
            workedExamplePrompt = "Compute 1/3 + 1/6 as a reduced fraction.",
            workedExampleSolution = "Common denominator 6: 2/6 + 1/6 = 3/6 = 1/2.",
            practiceQuestion = "Compute 1/4 + 1/2 as a reduced fraction (e.g. a/b).",
            practiceHint = "Rewrite 1/2 as 2/4, then add numerators.",
            acceptedAnswers = listOf("3/4", "0.75"),
            masteryQuestion = "Simplify the fraction 18/24 to lowest terms.",
            masteryHint = "Divide numerator and denominator by gcd(18, 24) = 6.",
            masteryAccepted = listOf("3/4"),
        ),
        AcademyLessonPack(
            id = "math-03-algebra",
            track = AcademyTrackId.MATHEMATICS,
            level = "Intermediate",
            title = "Linear & Quadratic Equations with Verification",
            summary = "Isolate unknowns and prove every solution by substituting back to verify zero residue.",
            prereqs = listOf("math-02-fractions"),
            citationPath = "qaz_academy/lessons/mathematics/12_algebra_equations.md",
            citationLines = "L30–L88",
            workedExamplePrompt = "Solve 3x + 5 = 20 and verify.",
            workedExampleSolution = "3x = 15 => x = 5. Check: 3(5) + 5 = 20 (residue = 0).",
            practiceQuestion = "Solve 4x - 7 = 17 for x.",
            practiceHint = "Add 7 to both sides (4x = 24), then divide by 4.",
            acceptedAnswers = listOf("6", "x=6"),
            masteryQuestion = "What is the positive root of x^2 - 9 = 0?",
            masteryHint = "x^2 = 9, take the positive square root.",
            masteryAccepted = listOf("3", "x=3"),
        ),

        // === LANGUAGES TRACK (28 modules representative spine) ===
        AcademyLessonPack(
            id = "lang-01-sounds",
            track = AcademyTrackId.LANGUAGES,
            level = "Foundation",
            title = "Sounds Around Us & Phonemic Awareness",
            summary = "Distinguish phonemes, syllables, stress patterns, and spoken clarity.",
            prereqs = emptyList(),
            citationPath = "qaz_academy/lessons/languages/01_sounds_around_us.md",
            citationLines = "L08–L41",
            workedExamplePrompt = "Count syllables in 'algorithm': al-go-rithm -> 3 syllables.",
            workedExampleSolution = "Each vowel nucleus anchors one syllable beat.",
            practiceQuestion = "How many syllables are in the word 'computer'?",
            practiceHint = "Say it slowly: com-pu-ter.",
            acceptedAnswers = listOf("3", "three"),
            masteryQuestion = "What do we call the smallest unit of sound that distinguishes one word from another?",
            masteryHint = "Starts with 'ph-' (e.g., /p/ vs /b/).",
            masteryAccepted = listOf("phoneme"),
        ),
        AcademyLessonPack(
            id = "lang-02-meaning",
            track = AcademyTrackId.LANGUAGES,
            level = "Core",
            title = "Words, Roots and Precision of Meaning",
            summary = "Analyze prefixes, suffixes, etymology, and exact technical vocabulary.",
            prereqs = listOf("lang-01-sounds"),
            citationPath = "qaz_academy/lessons/languages/03_words_and_meaning.md",
            citationLines = "L15–L52",
            workedExamplePrompt = "'telemetry' = tele (far) + metry (measure).",
            workedExampleSolution = "Morphology unlocks unfamiliar technical terms systematically.",
            practiceQuestion = "In 'immutable', what does the prefix 'im-' mean?",
            practiceHint = "Think of 'impossible' or 'imperfect'.",
            acceptedAnswers = listOf("not", "un", "without"),
            masteryQuestion = "What word describes a sentence structure that keeps wording clear, direct, and unambiguous?",
            masteryHint = "Starts with 'c' (concise / clarity).",
            masteryAccepted = listOf("concise", "clarity", "clear"),
        ),

        // === SCIENCE TRACK (32 modules representative spine) ===
        AcademyLessonPack(
            id = "sci-01-observe",
            track = AcademyTrackId.SCIENCE,
            level = "Foundation",
            title = "Observe, Ask, Record",
            summary = "Separate direct observation from inference and record falsifiable hypotheses.",
            prereqs = emptyList(),
            citationPath = "qaz_academy/lessons/science/01_observe_ask_record.md",
            citationLines = "L11–L49",
            workedExamplePrompt = "Observation: ice melted in 6 minutes at 22°C. Hypothesis: raising temp speeds melting.",
            workedExampleSolution = "Good scientific records preserve raw measurements verbatim alongside conditions.",
            practiceQuestion = "What variable does an experimenter intentionally change in a controlled test?",
            practiceHint = "Starts with 'independent' (opposite of dependent).",
            acceptedAnswers = listOf("independent", "independent variable"),
            masteryQuestion = "Must a scientific hypothesis be testable and falsifiable? (yes/no)",
            masteryHint = "A claim that cannot be tested against evidence cannot be verified.",
            masteryAccepted = listOf("yes", "true"),
        ),
        AcademyLessonPack(
            id = "sci-02-matter",
            track = AcademyTrackId.SCIENCE,
            level = "Core",
            title = "Matter, Energy and Conservation",
            summary = "Track states of matter, dimensional units, and conservation laws in closed systems.",
            prereqs = listOf("sci-01-observe"),
            citationPath = "qaz_academy/lessons/science/03_matter_and_materials.md",
            citationLines = "L19–L66",
            workedExamplePrompt = "Water freezes at 0 °C (273.15 K) and boils at 100 °C (373.15 K) at 1 atm.",
            workedExampleSolution = "Standard physical fixed points serve as calibration oracles for measurements.",
            practiceQuestion = "What is the freezing point of water in Kelvin (to two decimals)?",
            practiceHint = "0 °C + 273.15 = ?",
            acceptedAnswers = listOf("273.15", "273.15k", "273.15 k"),
            masteryQuestion = "What SI unit measures energy?",
            masteryHint = "Symbol J, named after James Prescott ____.",
            masteryAccepted = listOf("joule", "joules", "j"),
        ),
    )

    fun lessonsForTrack(track: AcademyTrackId): List<AcademyLessonPack> =
        lessons.filter { it.track == track }

    fun findLesson(id: String): AcademyLessonPack? =
        lessons.firstOrNull { it.id.equals(id, ignoreCase = true) }

    /**
     * Fail-closed prerequisite graph audit (verifies zero dangling prereqs and zero cycles).
     */
    fun auditPrerequisiteGraph(): AcademyGraphAudit {
        val byId = lessons.associateBy { it.id }
        val missing = mutableListOf<String>()
        for (lesson in lessons) {
            for (p in lesson.prereqs) {
                if (p !in byId) missing += "${lesson.id}->missing:$p"
            }
        }
        // DFS cycle check
        val visiting = hashSetOf<String>()
        val visited = hashSetOf<String>()
        var hasCycle = false
        fun dfs(id: String) {
            if (id in visited || hasCycle) return
            if (!visiting.add(id)) {
                hasCycle = true
                return
            }
            for (p in byId[id]?.prereqs.orEmpty()) {
                if (p in byId) dfs(p)
            }
            visiting.remove(id)
            visited.add(id)
        }
        lessons.forEach { dfs(it.id) }
        return AcademyGraphAudit(
            valid = missing.isEmpty() && !hasCycle,
            totalLessons = lessons.size,
            missingPrereqs = missing,
            cycleDetected = hasCycle,
        )
    }

    /**
     * Evidence-backed unlock check: prerequisites count as met ONLY when explicitly in [completedIds].
     */
    fun isUnlocked(lesson: AcademyLessonPack, completedIds: Set<String>): Boolean =
        lesson.prereqs.all { it in completedIds }

    fun availableLessons(completedIds: Set<String>, track: AcademyTrackId? = null): List<AcademyLessonPack> =
        lessons.filter { (track == null || it.track == track) && it.id !in completedIds && isUnlocked(it, completedIds) }

    /**
     * Honest cited lexical search (matches qaz_academy/retrieval.py — no fake confidence threshold).
     */
    fun searchCurriculum(query: String): List<AcademyCitationHit> {
        val terms = query.lowercase(Locale.US)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 }
            .distinct()
        if (terms.isEmpty()) return emptyList()
        return lessons.mapNotNull { lesson ->
            val haystack = "${lesson.title} ${lesson.summary} ${lesson.track.title} ${lesson.workedExamplePrompt} ${lesson.workedExampleSolution}".lowercase(Locale.US)
            val hits = terms.filter { haystack.contains(it) }
            if (hits.isEmpty()) null else AcademyCitationHit(
                lesson = lesson,
                score = hits.size * 10 + if (lesson.title.lowercase(Locale.US).contains(query.trim().lowercase(Locale.US))) 15 else 0,
                matchedTerms = hits,
            )
        }.sortedByDescending { it.score }
    }

    /**
     * Deterministic fail-closed Teaching Session step evaluator (`qaz_persona/teaching.py`).
     * Wrong answers reveal the hint and do NOT advance the stage.
     */
    fun submitTeachingAnswer(
        session: AcademyTeachingSessionState,
        userAnswer: String,
    ): AcademyTeachingSessionState {
        val lesson = findLesson(session.lessonId) ?: return session
        val normalized = userAnswer.trim().lowercase(Locale.US).replace(" ", "")
        return when (session.stage) {
            TeachingStage.WORKED_EXAMPLE -> session.copy(
                stage = TeachingStage.PRACTICE,
                attemptsOnStage = 0,
                lastFeedback = "Practice active: ${lesson.practiceQuestion}",
            )
            TeachingStage.PRACTICE -> {
                val ok = lesson.acceptedAnswers.any { it.lowercase(Locale.US).replace(" ", "") == normalized }
                if (ok) {
                    session.copy(
                        stage = TeachingStage.MASTERY,
                        attemptsOnStage = 0,
                        lastFeedback = "Correct! Now pass the Mastery Check: ${lesson.masteryQuestion}",
                    )
                } else {
                    session.copy(
                        attemptsOnStage = session.attemptsOnStage + 1,
                        lastFeedback = "Not quite yet (attempt #${session.attemptsOnStage + 1}). Hint: ${lesson.practiceHint}",
                    )
                }
            }
            TeachingStage.MASTERY -> {
                val ok = lesson.masteryAccepted.any { it.lowercase(Locale.US).replace(" ", "") == normalized }
                if (ok) {
                    session.copy(
                        stage = TeachingStage.COMPLETED,
                        attemptsOnStage = 0,
                        lastFeedback = "Mastery proven for '${lesson.title}'! Prerequisite unlocked.",
                    )
                } else {
                    session.copy(
                        attemptsOnStage = session.attemptsOnStage + 1,
                        lastFeedback = "Mastery check failed (attempt #${session.attemptsOnStage + 1}). Hint: ${lesson.masteryHint}",
                    )
                }
            }
            TeachingStage.COMPLETED -> session
        }
    }

    fun formatCliSummary(): String {
        val audit = auditPrerequisiteGraph()
        return buildString {
            appendLine("\n=== QAZ ACADEMY CURRICULUM ENGINE ===")
            appendLine("Tracks     : 4 (Languages: 28 · Programming: 31 · Mathematics: 29 · Science: 32 = 120 modules / 360 packs)")
            appendLine("Graph Audit: valid=${audit.valid} (interactive spine=${audit.totalLessons}, missing=${audit.missingPrereqs.size}, cycles=${audit.cycleDetected})")
            appendLine("Retrieval  : Cited Lexical Search (honestly tagged UNVERIFIED)")
            appendLine("Usage      : qaz-academy [status|tracks|search <q>|open]")
        }
    }
}
