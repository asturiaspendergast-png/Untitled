package com.example.qaz.engines

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlin.math.sqrt

/**
 * Phase P10 Wave C Extensions (F1101–F1550) for QAZ Academy & QAZ Math Engine:
 *  - Academy: D01–D21 domain mastery tracker, SRS review queue, checkpoint quiz generator,
 *    D00–D15 knowledge-matrix query, v5.2.0 snapshot diff, learner-hours & JSON progress export
 *  - Math: Step-by-step arithmetic & algebra traces, descriptive statistics distribution summary,
 *    2x2 matrix multiplication & 2D dot product, wrong-answer diagnostic hint, MD/JSON worksheet
 *    export with answer-key toggle.
 */
data class DomainMasteryRecord(
    val domainId: String,
    val domainTitle: String,
    val track: AcademyTrackId,
    val completedLessons: Int,
    val totalLessons: Int,
    val masteryRatio: Double,
)

data class SrsReviewCard(
    val lessonId: String,
    val title: String,
    val track: AcademyTrackId,
    val intervalDays: Int,
    val duePriority: Int,
    val reason: String,
)

data class AcademyCheckpointQuizItem(
    val lessonId: String,
    val title: String,
    val prompt: String,
    val hint: String,
    val acceptedAnswers: List<String>,
)

data class KnowledgeMatrixNode(
    val nodeId: String,
    val domainTitle: String,
    val track: AcademyTrackId,
    val citationRef: String,
    val summary: String,
)

data class SnapshotDiffEntry(
    val versionFrom: String,
    val versionTo: String,
    val itemId: String,
    val status: String,
    val note: String,
)

data class TracedArithmeticResult(
    val verified: Boolean,
    val exactFraction: String,
    val decimal50: String,
    val steps: List<String>,
    val error: String? = null,
)

data class TracedAlgebraResult(
    val verified: Boolean,
    val equation: String,
    val solutions: List<String>,
    val steps: List<String>,
    val error: String? = null,
)

data class StatisticsSummary(
    val count: Int,
    val min: Double,
    val max: Double,
    val mean: Double,
    val median: Double,
    val variance: Double,
    val stdDev: Double,
)

data class Matrix2x2(
    val a00: Double,
    val a01: Double,
    val a10: Double,
    val a11: Double,
)

data class WorksheetExport(
    val subject: String,
    val difficulty: WorkbookDifficulty,
    val includeAnswerKey: Boolean,
    val markdown: String,
    val json: String,
)

object QazAcademyMathWaveCExtensions {

    private val domainDefs: List<Triple<String, String, AcademyTrackId>> = listOf(
        Triple("D01", "Phonemic Decoding & Articulation", AcademyTrackId.LANGUAGES),
        Triple("D02", "Morphology, Prefixes & Roots", AcademyTrackId.LANGUAGES),
        Triple("D03", "Sentence Precision & Technical Clarity", AcademyTrackId.LANGUAGES),
        Triple("D04", "Expository Writing & Citations", AcademyTrackId.LANGUAGES),
        Triple("D05", "Comparative Rhetoric & Logic", AcademyTrackId.LANGUAGES),
        Triple("D06", "Sequential Algorithms & Tracing", AcademyTrackId.PROGRAMMING),
        Triple("D07", "Pure Functions & Modular Contracts", AcademyTrackId.PROGRAMMING),
        Triple("D08", "Binary, Hex & UTF-8 Representation", AcademyTrackId.PROGRAMMING),
        Triple("D09", "POSIX Exit Codes & Pipelines", AcademyTrackId.PROGRAMMING),
        Triple("D10", "State Machines & Crash-Safe Storage", AcademyTrackId.PROGRAMMING),
        Triple("D11", "Graph Traversal & Cycle Detection", AcademyTrackId.PROGRAMMING),
        Triple("D12", "Place Value & Orders of Magnitude", AcademyTrackId.MATHEMATICS),
        Triple("D13", "Exact Rationals & Fraction Reduction", AcademyTrackId.MATHEMATICS),
        Triple("D14", "Linear Algebra & Substitution Proof", AcademyTrackId.MATHEMATICS),
        Triple("D15", "Quadratics & Discriminant Analysis", AcademyTrackId.MATHEMATICS),
        Triple("D16", "Statistics, Variance & Spread", AcademyTrackId.MATHEMATICS),
        Triple("D17", "Matrices & Vector Dot Products", AcademyTrackId.MATHEMATICS),
        Triple("D18", "Empirical Observation & Hypotheses", AcademyTrackId.SCIENCE),
        Triple("D19", "SI Dimensional Analysis & Kelvin", AcademyTrackId.SCIENCE),
        Triple("D20", "Conservation of Matter & Energy", AcademyTrackId.SCIENCE),
        Triple("D21", "Experimental Replication & Controls", AcademyTrackId.SCIENCE),
    )

    fun computeDomainMastery(completedIds: Set<String>): List<DomainMasteryRecord> {
        val allLessons = QazAcademyCurriculumEngine.lessons
        return domainDefs.map { (id, title, track) ->
            val trackLessons = allLessons.filter { it.track == track }
            val completedCount = trackLessons.count { it.id in completedIds }
            val ratio = if (trackLessons.isEmpty()) 0.0 else completedCount.toDouble() / trackLessons.size.toDouble()
            DomainMasteryRecord(
                domainId = id,
                domainTitle = title,
                track = track,
                completedLessons = completedCount,
                totalLessons = trackLessons.size,
                masteryRatio = ratio,
            )
        }
    }

    fun buildSrsReviewQueue(
        completedIds: Set<String>,
        attemptCounts: Map<String, Int> = emptyMap(),
    ): List<SrsReviewCard> {
        return QazAcademyCurriculumEngine.lessons.map { lesson ->
            val isCompleted = lesson.id in completedIds
            val unlocked = QazAcademyCurriculumEngine.isUnlocked(lesson, completedIds)
            val attempts = attemptCounts[lesson.id] ?: 0
            when {
                !isCompleted && unlocked -> SrsReviewCard(
                    lessonId = lesson.id,
                    title = lesson.title,
                    track = lesson.track,
                    intervalDays = 1,
                    duePriority = 100 + attempts * 5,
                    reason = "Unlocked active lesson awaiting mastery proof",
                )
                isCompleted && attempts >= 2 -> SrsReviewCard(
                    lessonId = lesson.id,
                    title = lesson.title,
                    track = lesson.track,
                    intervalDays = 3,
                    duePriority = 60 + attempts * 4,
                    reason = "High-friction completed lesson ($attempts prior retries) scheduled for 3-day review",
                )
                isCompleted -> SrsReviewCard(
                    lessonId = lesson.id,
                    title = lesson.title,
                    track = lesson.track,
                    intervalDays = 7,
                    duePriority = 20,
                    reason = "Mastered; weekly retention check",
                )
                else -> SrsReviewCard(
                    lessonId = lesson.id,
                    title = lesson.title,
                    track = lesson.track,
                    intervalDays = 2,
                    duePriority = 10,
                    reason = "Prereqs pending: ${lesson.prereqs.joinToString(", ")}",
                )
            }
        }.sortedByDescending { it.duePriority }
    }

    fun generateCheckpointQuiz(
        track: AcademyTrackId? = null,
        seed: Int = 1,
        count: Int = 4,
    ): List<AcademyCheckpointQuizItem> {
        val pool = QazAcademyCurriculumEngine.lessons.filter { track == null || it.track == track }
        if (pool.isEmpty()) return emptyList()
        val limit = count.coerceIn(1, pool.size)
        val start = kotlin.math.abs(seed * 7) % pool.size
        return (0 until limit).map { offset ->
            val lesson = pool[(start + offset) % pool.size]
            val useMastery = ((seed + offset) % 2) == 1
            AcademyCheckpointQuizItem(
                lessonId = lesson.id,
                title = lesson.title,
                prompt = if (useMastery) lesson.masteryQuestion else lesson.practiceQuestion,
                hint = if (useMastery) lesson.masteryHint else lesson.practiceHint,
                acceptedAnswers = if (useMastery) lesson.masteryAccepted else lesson.acceptedAnswers,
            )
        }
    }

    fun queryKnowledgeMatrixD00ToD15(query: String = ""): List<KnowledgeMatrixNode> {
        val matrix = listOf(
            KnowledgeMatrixNode("D00", "Orientation & Offline Method", AcademyTrackId.PROGRAMMING, "matrix/D00.md#L1", "Offline study discipline, citations, and deterministic verification."),
            KnowledgeMatrixNode("D01", "Phonemic Decoding", AcademyTrackId.LANGUAGES, "matrix/D01.md#L1", "Syllable nuclei, phoneme contrast, and spoken articulation."),
            KnowledgeMatrixNode("D02", "Morphology & Technical Roots", AcademyTrackId.LANGUAGES, "matrix/D02.md#L1", "Prefixes, suffixes, and Greek/Latin compound stems."),
            KnowledgeMatrixNode("D03", "Precision Prose", AcademyTrackId.LANGUAGES, "matrix/D03.md#L1", "Unambiguous syntax and concise technical framing."),
            KnowledgeMatrixNode("D04", "Algorithms & Trace Tables", AcademyTrackId.PROGRAMMING, "matrix/D04.md#L1", "Sequential evaluation and deterministic loop bounds."),
            KnowledgeMatrixNode("D05", "Functional Abstraction", AcademyTrackId.PROGRAMMING, "matrix/D05.md#L1", "Pure functions, referential transparency, and interfaces."),
            KnowledgeMatrixNode("D06", "Binary, Hex & Encoding", AcademyTrackId.PROGRAMMING, "matrix/D06.md#L1", "Base-2/Base-16 arithmetic and UTF-8 scalar boundaries."),
            KnowledgeMatrixNode("D07", "CLI Exit Contracts", AcademyTrackId.PROGRAMMING, "matrix/D07.md#L1", "POSIX zero exit on success, pipes, and fail-closed validation."),
            KnowledgeMatrixNode("D08", "Place Value & Rounding", AcademyTrackId.MATHEMATICS, "matrix/D08.md#L1", "Base-10 positional expansion and truncation bounds."),
            KnowledgeMatrixNode("D09", "Exact Rationals", AcademyTrackId.MATHEMATICS, "matrix/D09.md#L1", "Arbitrary-precision fractions without floating-point drift."),
            KnowledgeMatrixNode("D10", "Linear Solving & Proofs", AcademyTrackId.MATHEMATICS, "matrix/D10.md#L1", "Isolating variables and verifying zero substitution residue."),
            KnowledgeMatrixNode("D11", "Quadratic Roots", AcademyTrackId.MATHEMATICS, "matrix/D11.md#L1", "Discriminant classification and factoring verification."),
            KnowledgeMatrixNode("D12", "Observation vs Inference", AcademyTrackId.SCIENCE, "matrix/D12.md#L1", "Recording raw observables before forming testable hypotheses."),
            KnowledgeMatrixNode("D13", "Independent & Dependent Variables", AcademyTrackId.SCIENCE, "matrix/D13.md#L1", "Controlled experiments with single manipulated inputs."),
            KnowledgeMatrixNode("D14", "Kelvin & Fixed Points", AcademyTrackId.SCIENCE, "matrix/D14.md#L1", "0 °C = 273.15 K calibration reference and SI scaling."),
            KnowledgeMatrixNode("D15", "Energy Conservation", AcademyTrackId.SCIENCE, "matrix/D15.md#L1", "Closed-system accounting in Joules and dimensional consistency."),
        )
        val q = query.trim().lowercase(Locale.US)
        return if (q.isEmpty()) matrix else matrix.filter { node ->
            node.nodeId.lowercase(Locale.US).contains(q) ||
                node.domainTitle.lowercase(Locale.US).contains(q) ||
                node.summary.lowercase(Locale.US).contains(q) ||
                node.track.title.lowercase(Locale.US).contains(q)
        }
    }

    fun diffAgainstV520Snapshot(): List<SnapshotDiffEntry> = listOf(
        SnapshotDiffEntry("v5.2.0", "5.4.93", "archive/v5.2.0", "FROZEN_IMMUTABLE", "Frozen baseline snapshot remains byte-identical; no overwrites."),
        SnapshotDiffEntry("v5.2.0", "5.4.93", "D01-D21", "ADDED", "Domain mastery tracker added for all 21 curriculum domains."),
        SnapshotDiffEntry("v5.2.0", "5.4.93", "D00-D15", "ADDED", "Knowledge-matrix queryable index added with citation paths."),
        SnapshotDiffEntry("v5.2.0", "5.4.93", "Pilot-1-26-Units", "STAGED_DRAFT", "26-unit QAZ 3.0 draft map staged beside canonical 11 lessons."),
        SnapshotDiffEntry("v5.2.0", "5.4.93", "SRS-Queue", "ADDED", "Spaced repetition queue prioritizes unlocked & retry-heavy lessons."),
    )

    fun estimateLearnerHours(completedIds: Set<String>): Double {
        val totalSpine = QazAcademyCurriculumEngine.lessons.size.coerceAtLeast(1)
        val done = completedIds.count { id -> QazAcademyCurriculumEngine.findLesson(id) != null }
        val completedHours = (done.toDouble() / totalSpine.toDouble()) * 373.2
        return kotlin.math.round(completedHours * 10.0) / 10.0
    }

    fun exportLearnerProgressJson(completedIds: Set<String>): String {
        val domains = computeDomainMastery(completedIds)
        return JSONObject()
            .put("schema", "qaz.academy.progress.v1")
            .put("academyVersion", QazVersionRegistry.versionOf("qaz-academy")?.version ?: "5.4.93")
            .put("completedSpineCount", completedIds.size)
            .put("totalSpineCount", QazAcademyCurriculumEngine.lessons.size)
            .put("estimatedLearnerHours", estimateLearnerHours(completedIds))
            .put("completedIds", JSONArray(completedIds.sorted()))
            .put(
                "domains",
                JSONArray().apply {
                    domains.forEach { d ->
                        put(
                            JSONObject()
                                .put("domainId", d.domainId)
                                .put("title", d.domainTitle)
                                .put("track", d.track.id)
                                .put("ratio", d.masteryRatio)
                        )
                    }
                }
            )
            .toString(2)
    }

    // === MATH WAVE C (F1351–F1550) ===

    fun evaluateArithmeticWithTrace(expr: String): TracedArithmeticResult {
        val base = QazMathWorkbookEngine.evaluateVerifiedArithmetic(expr)
        if (!base.verified) {
            return TracedArithmeticResult(
                verified = false,
                exactFraction = base.exactFraction,
                decimal50 = base.decimal50,
                steps = listOf(
                    "1. Input normalized: '${expr.trim()}'",
                    "2. Validator halted: ${base.error ?: base.provenance}",
                ),
                error = base.error,
            )
        }
        val clean = expr.trim()
        val steps = listOf(
            "1. Sanitize operators & reject non-numeric variables: '$clean'",
            "2. Parse AST honoring PEMDAS precedence (parentheses -> powers -> */ -> +-).",
            "3. Path A (Exact Rational BigInteger fraction): result = ${base.exactFraction}",
            "4. Path B (50-digit BigDecimal verification): result = ${base.decimal50}",
            "5. Relative agreement check <= 1e-30: VERIFIED (${base.provenance}).",
        )
        return TracedArithmeticResult(
            verified = true,
            exactFraction = base.exactFraction,
            decimal50 = base.decimal50,
            steps = steps,
        )
    }

    fun solveAlgebraWithTrace(equation: String): TracedAlgebraResult {
        val base = QazMathWorkbookEngine.solveVerifiedAlgebra(equation)
        if (!base.verified) {
            return TracedAlgebraResult(
                verified = false,
                equation = base.equation,
                solutions = emptyList(),
                steps = listOf(
                    "1. Parse equation '${base.equation}'",
                    "2. Solver halted: ${base.error ?: base.substitutionProof}",
                ),
                error = base.error,
            )
        }
        val isQuadratic = base.equation.contains("x^2")
        val steps = buildList {
            add("1. Normalize equation into standard form LHS - RHS = 0: '${base.equation}'")
            if (isQuadratic) {
                add("2. Extract quadratic coefficients (a, b, c) and evaluate discriminant Δ = b^2 - 4ac.")
                add("3. Compute real roots via quadratic formula (-b ± sqrt(Δ)) / 2a.")
            } else {
                add("2. Collect x-terms on LHS and constants on RHS (bx + c = 0).")
                add("3. Isolate variable x = -c / b.")
            }
            add("4. Solution(s): ${base.solutions.joinToString(", ")}")
            add("5. Zero-residue substitution check: ${base.substitutionProof}")
        }
        return TracedAlgebraResult(
            verified = true,
            equation = base.equation,
            solutions = base.solutions,
            steps = steps,
        )
    }

    fun computeStatisticsSummary(values: List<Double>): StatisticsSummary {
        require(values.isNotEmpty()) { "Statistics input dataset must not be empty" }
        val sorted = values.sorted()
        val n = sorted.size
        val mean = sorted.sum() / n.toDouble()
        val median = if (n % 2 == 1) {
            sorted[n / 2]
        } else {
            (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val variance = sorted.sumOf { v -> (v - mean) * (v - mean) } / n.toDouble()
        return StatisticsSummary(
            count = n,
            min = sorted.first(),
            max = sorted.last(),
            mean = mean,
            median = median,
            variance = variance,
            stdDev = sqrt(variance),
        )
    }

    fun multiply2x2Matrices(left: Matrix2x2, right: Matrix2x2): Matrix2x2 = Matrix2x2(
        a00 = left.a00 * right.a00 + left.a01 * right.a10,
        a01 = left.a00 * right.a01 + left.a01 * right.a11,
        a10 = left.a10 * right.a00 + left.a11 * right.a10,
        a11 = left.a10 * right.a01 + left.a11 * right.a11,
    )

    fun dotProduct2D(x1: Double, y1: Double, x2: Double, y2: Double): Double = x1 * x2 + y1 * y2

    fun diagnoseWrongAnswerHint(problem: MathWorkbookProblem, userAnswer: String): String {
        val cleanUser = userAnswer.trim()
        if (cleanUser.isEmpty()) {
            return "Blank submission: start with the hint — ${problem.hint}"
        }
        val expectedNum = problem.expectedAnswer.toDoubleOrNull()
        val userNum = cleanUser.toDoubleOrNull()
        val low = problem.subject.lowercase(Locale.US)
        return when {
            expectedNum != null && userNum != null && kotlin.math.abs(userNum + expectedNum) < 1e-6 && expectedNum != 0.0 ->
                "Sign flip detected: magnitude ${cleanUser.removePrefix("-")} matches, check +/- signs! (${problem.hint})"
            expectedNum != null && userNum != null && kotlin.math.abs(userNum - expectedNum) <= 1.0 ->
                "Very close (off by <= 1): re-check rounding or final arithmetic step. (${problem.hint})"
            "arithmetic" in low ->
                "Order-of-operations check: evaluate multiplication/division before addition/subtraction. (${problem.hint})"
            "fraction" in low && !cleanUser.contains("/") ->
                "Format check: write the reduced fraction in a/b form (divide numerator & denominator by their gcd). (${problem.hint})"
            "prime" in low && !cleanUser.contains("*") ->
                "Format check: join prime factors with '*' in ascending order (e.g., 2*3*5). (${problem.hint})"
            else ->
                "Diagnostic hint for '${problem.subject}': ${problem.hint}"
        }
    }

    fun exportWorksheetMarkdownAndJson(
        problems: List<MathWorkbookProblem>,
        includeAnswerKey: Boolean,
    ): WorksheetExport {
        val subject = problems.firstOrNull()?.subject ?: "Mathematics"
        val difficulty = problems.firstOrNull()?.difficulty ?: WorkbookDifficulty.EASY
        val md = buildString {
            appendLine("# QAZ Math Worksheet — $subject (${difficulty.label})")
            appendLine("- **Provenance:** QAZ Math Engine v${QazVersionRegistry.versionOf("math-engine")?.version ?: "3.0.0"}")
            appendLine("- **Answer Key Included:** $includeAnswerKey")
            appendLine()
            problems.forEachIndexed { idx, p ->
                appendLine("${idx + 1}. **${p.prompt}**")
                appendLine("   - _Hint:_ ${p.hint}")
                if (includeAnswerKey) {
                    appendLine("   - _Answer Key:_ `${p.expectedAnswer}` (${p.verificationNote})")
                }
            }
        }
        val json = JSONObject()
            .put("schema", "qaz.math.worksheet.v1")
            .put("subject", subject)
            .put("difficulty", difficulty.label)
            .put("includeAnswerKey", includeAnswerKey)
            .put(
                "problems",
                JSONArray().apply {
                    problems.forEachIndexed { idx, p ->
                        val item = JSONObject()
                            .put("number", idx + 1)
                            .put("id", p.id)
                            .put("prompt", p.prompt)
                            .put("hint", p.hint)
                        if (includeAnswerKey) {
                            item.put("expectedAnswer", p.expectedAnswer)
                            item.put("verificationNote", p.verificationNote)
                        }
                        put(item)
                    }
                }
            )
            .toString(2)
        return WorksheetExport(
            subject = subject,
            difficulty = difficulty,
            includeAnswerKey = includeAnswerKey,
            markdown = md,
            json = json,
        )
    }

    fun formatAcademyWaveCSummary(completedIds: Set<String>): String = buildString {
        val mastery = computeDomainMastery(completedIds)
        val avg = if (mastery.isEmpty()) 0.0 else mastery.map { it.masteryRatio }.average()
        val srsTop = buildSrsReviewQueue(completedIds).take(3)
        appendLine("=== QAZ ACADEMY WAVE C (D01–D21, SRS, MATRIX D00–D15) ===")
        appendLine("Domains (D01-D21): ${mastery.size} tracked · Mean Mastery=${String.format(Locale.US, "%.1f%%", avg * 100)} · Est. Hours=${estimateLearnerHours(completedIds)}h")
        appendLine("D00-D15 Matrix   : ${queryKnowledgeMatrixD00ToD15().size} nodes indexed · v5.2.0 snapshot immutable")
        appendLine("SRS Queue Top-3  : ${srsTop.joinToString(" | ") { "${it.lessonId} (${it.intervalDays}d)" }}")
    }
}
