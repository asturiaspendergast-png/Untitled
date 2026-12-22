package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.Matrix2x2
import com.example.qaz.engines.QazAcademyMathWaveCExtensions
import com.example.qaz.engines.QazMathWorkbookEngine
import com.example.qaz.engines.QazStorageProvenanceAndPilotsEngine
import com.example.qaz.engines.WorkbookDifficulty
import java.util.Locale
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg

private enum class MathEngineTab(val label: String) {
    WORKBOOKS("Workbooks (33)"),
    ARITHMETIC("Dual-Path Arith"),
    ALGEBRA("Verified Algebra"),
    UNITS("Unit Analysis"),
    WAVE_C("Stats & Export"),
}

/**
 * Standalone QAZ Math Engine Educational App (`DesktopRoute.QAZ_MATH_ENGINE`).
 * Combines QAZ-Academy Math Engine v3 (33 workbook subjects) with Vera Bishop's
 * verified mathematical limbs (Exact Rational/50-digit Decimal Arithmetic,
 * Substitution-Verified Algebra, and Dimensional Analysis Unit Converter).
 */
@Composable
fun QazMathEngineAppScreen(
    onBackToDesktop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by rememberSaveable { mutableStateOf(MathEngineTab.WORKBOOKS) }

    // Workbook state
    var subjectIndex by rememberSaveable { mutableIntStateOf(0) }
    var difficulty by rememberSaveable { mutableStateOf(WorkbookDifficulty.EASY) }
    var seed by rememberSaveable { mutableIntStateOf(1) }
    val userAnswers = remember { mutableStateMapOf<String, String>() }
    val checkedStates = remember { mutableStateMapOf<String, Boolean>() }
    val revealedHints = remember { mutableStateMapOf<String, Boolean>() }

    // Verified Arithmetic state
    var arithExpr by rememberSaveable { mutableStateOf("(3 + 5) * 7 / 4") }
    var arithResult by remember { mutableStateOf(QazMathWorkbookEngine.evaluateVerifiedArithmetic("(3 + 5) * 7 / 4")) }

    // Verified Algebra state
    var algExpr by rememberSaveable { mutableStateOf("x^2 - 5x + 6 = 0") }
    var algResult by remember { mutableStateOf(QazMathWorkbookEngine.solveVerifiedAlgebra("x^2 - 5x + 6 = 0")) }

    // Verified Units state
    var unitValStr by rememberSaveable { mutableStateOf("100") }
    var unitFrom by rememberSaveable { mutableStateOf("c") }
    var unitTo by rememberSaveable { mutableStateOf("f") }
    var unitResult by remember { mutableStateOf(QazMathWorkbookEngine.convertVerifiedUnit(100.0, "c", "f")) }

    // Wave C symbolic trace, statistics, matrix & worksheet export state
    var arithTrace by remember { mutableStateOf(QazAcademyMathWaveCExtensions.evaluateArithmeticWithTrace("(3 + 5) * 7 / 4")) }
    var algTrace by remember { mutableStateOf(QazAcademyMathWaveCExtensions.solveAlgebraWithTrace("x^2 - 5x + 6 = 0")) }
    var statsInput by rememberSaveable { mutableStateOf("12, 15, 18, 20, 25") }
    var statsError by remember { mutableStateOf<String?>(null) }
    var statsSummary by remember {
        mutableStateOf(QazAcademyMathWaveCExtensions.computeStatisticsSummary(listOf(12.0, 15.0, 18.0, 20.0, 25.0)))
    }
    var includeAnswerKey by rememberSaveable { mutableStateOf(true) }
    var worksheetPreview by remember { mutableStateOf<String?>(null) }

    val selectedSubject = QazMathWorkbookEngine.allSubjects.getOrElse(subjectIndex) { QazMathWorkbookEngine.allSubjects.first() }
    val workbookProblems = remember(selectedSubject, difficulty, seed) {
        QazMathWorkbookEngine.generateWorkbook(selectedSubject, difficulty, seed, count = 4)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QazTerminalBg.copy(alpha = 0.94f))
            .padding(12.dp)
            .testTag("qaz_math_engine_screen_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Individualized QAZ Math Engine Crystal Lab Hero Header
        Surface(
            color = QazSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("math_hero_banner"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_qaz_math_banner_1797457536207),
                    contentDescription = "QAZ Math Engine Geometric Crystal Laboratory",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xDF0A0C16), Color(0xAD121626), Color(0xCC090D18)),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBackToDesktop,
                        modifier = Modifier.size(48.dp).testTag("math_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Desktop", tint = QazCyan)
                    }
                    Icon(Icons.Default.Calculate, contentDescription = null, tint = QazAmber, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QAZ Math Engine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${QazMathWorkbookEngine.allSubjects.size} Workbook Subjects · Dual-Path Verified Solvers",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazAmber,
                        )
                    }
                }
            }
        }

        // Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MathEngineTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    color = if (selected) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable { activeTab = tab }
                        .testTag("math_tab_${tab.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activeTab) {
                MathEngineTab.WORKBOOKS -> {
                    // Subject picker (all 33 subjects)
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Select Subject (${subjectIndex + 1}/${QazMathWorkbookEngine.allSubjects.size})", style = MaterialTheme.typography.labelMedium, color = QazCyan)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                QazMathWorkbookEngine.allSubjects.forEachIndexed { idx, subj ->
                                    val chosen = idx == subjectIndex
                                    Surface(
                                        color = if (chosen) QazCyan.copy(alpha = 0.2f) else QazSurfaceElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (chosen) QazCyan else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable {
                                                subjectIndex = idx
                                                userAnswers.clear()
                                                checkedStates.clear()
                                                revealedHints.clear()
                                            }
                                            .testTag("math_subject_$idx"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text(subj, style = MaterialTheme.typography.labelSmall, color = if (chosen) QazCyan else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                WorkbookDifficulty.entries.forEach { diff ->
                                    val sel = diff == difficulty
                                    Surface(
                                        color = if (sel) QazEmerald.copy(alpha = 0.2f) else QazSurfaceElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (sel) QazEmerald else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable {
                                                difficulty = diff
                                                userAnswers.clear()
                                                checkedStates.clear()
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                            Text(diff.label, style = MaterialTheme.typography.labelSmall, color = if (sel) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = {
                                        seed += 1
                                        userAnswers.clear()
                                        checkedStates.clear()
                                        revealedHints.clear()
                                    },
                                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("math_new_seed_btn"),
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Set #$seed")
                                }
                            }
                        }
                    }

                    workbookProblems.forEachIndexed { idx, prob ->
                        val ans = userAnswers[prob.id].orEmpty()
                        val checked = checkedStates[prob.id]
                        val showHint = revealedHints[prob.id] == true
                        Surface(
                            color = QazSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                when (checked) {
                                    true -> QazEmerald
                                    false -> QazAmber
                                    null -> QazBorder
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("math_problem_${idx + 1}"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Problem ${idx + 1} · ${prob.subject} (${prob.difficulty.label})", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                Text(prob.prompt, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = ans,
                                        onValueChange = { userAnswers[prob.id] = it },
                                        label = { Text("Answer") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        onClick = {
                                            val ok = ans.trim().equals(prob.expectedAnswer.trim(), ignoreCase = true)
                                            checkedStates[prob.id] = ok
                                            if (!ok) revealedHints[prob.id] = true
                                        },
                                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                                    ) {
                                        Text("Check")
                                    }
                                }
                                if (checked == true) {
                                    Text(
                                        text = "✓ Verified! ${prob.verificationNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = QazEmerald,
                                    )
                                } else if (checked == false) {
                                    val diagnostic = QazAcademyMathWaveCExtensions.diagnoseWrongAnswerHint(prob, ans)
                                    Text(
                                        text = "Not quite — Hint: ${prob.hint}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazAmber,
                                    )
                                    Text(
                                        text = "Diagnostic: $diagnostic",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = QazCyan,
                                        modifier = Modifier.testTag("math_workbook_diagnostic_hint_${idx + 1}"),
                                    )
                                } else if (showHint) {
                                    Text("Hint: ${prob.hint}", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                                }
                            }
                        }
                    }
                }

                MathEngineTab.ARITHMETIC -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Dual-Path Verified Arithmetic", style = MaterialTheme.typography.titleSmall, color = QazCyan, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Evaluates every expression via two independent paths (Exact BigInteger Fraction + 50-digit BigDecimal) and verifies agreement within 1e-30 tolerance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = arithExpr,
                                onValueChange = { arithExpr = it },
                                label = { Text("Expression (+ - * / ^ parentheses)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("math_arith_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("1/3 + 1/6", "(3 + 5) * 7 / 4", "2^10 / 8", "0.1 + 0.2").forEach { preset ->
                                    Surface(
                                        color = QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable {
                                                arithExpr = preset
                                                arithResult = QazMathWorkbookEngine.evaluateVerifiedArithmetic(preset)
                                                arithTrace = QazAcademyMathWaveCExtensions.evaluateArithmeticWithTrace(preset)
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text(preset, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = QazAmber)
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    arithResult = QazMathWorkbookEngine.evaluateVerifiedArithmetic(arithExpr)
                                    arithTrace = QazAcademyMathWaveCExtensions.evaluateArithmeticWithTrace(arithExpr)
                                },
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("math_arith_eval_btn"),
                            ) {
                                Text("Verify Dual-Path Arithmetic")
                            }
                            Surface(
                                color = QazTerminalBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (arithResult.verified) QazEmerald else QazAmber),
                                modifier = Modifier.fillMaxWidth().testTag("math_arith_result"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (arithResult.verified) {
                                        Text("Exact Fraction : ${arithResult.exactFraction}", fontFamily = FontFamily.Monospace, color = QazEmerald, fontWeight = FontWeight.Bold)
                                        Text("50-Digit Dec   : ${arithResult.decimal50}", fontFamily = FontFamily.Monospace, color = QazCyan)
                                        Text(arithResult.provenance, style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                                        if (arithTrace.steps.isNotEmpty()) {
                                            Text(
                                                text = "Steps:\n" + arithTrace.steps.joinToString("\n") { "  • $it" },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("math_arith_steps"),
                                            )
                                        }
                                    } else {
                                        Text("Refused: ${arithResult.error ?: arithResult.provenance}", color = QazAmber, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                MathEngineTab.ALGEBRA -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Substitution-Verified Algebra Solver", style = MaterialTheme.typography.titleSmall, color = QazMagenta, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Solves linear and quadratic equations and proves every root by substituting it back into the original equation to confirm zero residue.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = algExpr,
                                onValueChange = { algExpr = it },
                                label = { Text("Equation in x (e.g. 3x + 5 = 20 or x^2 - 5x + 6 = 0)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("math_alg_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("3x + 5 = 20", "x^2 - 5x + 6 = 0", "2x^2 - 8 = 0", "x^2 + 4 = 0").forEach { eq ->
                                    Surface(
                                        color = QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable {
                                                algExpr = eq
                                                algResult = QazMathWorkbookEngine.solveVerifiedAlgebra(eq)
                                                algTrace = QazAcademyMathWaveCExtensions.solveAlgebraWithTrace(eq)
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text(eq, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = QazCyan)
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    algResult = QazMathWorkbookEngine.solveVerifiedAlgebra(algExpr)
                                    algTrace = QazAcademyMathWaveCExtensions.solveAlgebraWithTrace(algExpr)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = QazMagenta, contentColor = QazTerminalBg),
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("math_alg_solve_btn"),
                            ) {
                                Text("Solve & Verify by Substitution")
                            }
                            Surface(
                                color = QazTerminalBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (algResult.verified) QazEmerald else QazAmber),
                                modifier = Modifier.fillMaxWidth().testTag("math_alg_result"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (algResult.verified) {
                                        Text("Solutions: ${algResult.solutions.joinToString(", ")}", fontFamily = FontFamily.Monospace, color = QazEmerald, fontWeight = FontWeight.Bold)
                                        Text(algResult.substitutionProof, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = QazCyan)
                                        if (algTrace.steps.isNotEmpty()) {
                                            Text(
                                                text = "Symbolic Steps:\n" + algTrace.steps.joinToString("\n") { "  • $it" },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("math_alg_steps"),
                                            )
                                        }
                                    } else {
                                        Text(algResult.error ?: algResult.substitutionProof, color = QazAmber, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                MathEngineTab.UNITS -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Dimensional Analysis Unit Converter", style = MaterialTheme.typography.titleSmall, color = QazEmerald, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Verifies dimensional compatibility (refuses mismatches like kg -> m), round-trip inversion, and physical temperature fixed points.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = unitValStr,
                                    onValueChange = { unitValStr = it },
                                    label = { Text("Value") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("math_unit_val"),
                                )
                                OutlinedTextField(
                                    value = unitFrom,
                                    onValueChange = { unitFrom = it },
                                    label = { Text("From") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f).testTag("math_unit_from"),
                                )
                                OutlinedTextField(
                                    value = unitTo,
                                    onValueChange = { unitTo = it },
                                    label = { Text("To") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f).testTag("math_unit_to"),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf(
                                    Triple("100", "c", "f"),
                                    Triple("0", "c", "k"),
                                    Triple("5", "mi", "km"),
                                    Triple("10", "kg", "lb"),
                                    Triple("1", "gb", "mb"),
                                    Triple("5", "kg", "m"),
                                ).forEach { (v, f, t) ->
                                    Surface(
                                        color = QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable {
                                                unitValStr = v
                                                unitFrom = f
                                                unitTo = t
                                                unitResult = QazMathWorkbookEngine.convertVerifiedUnit(v.toDouble(), f, t)
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text("$v $f->$t", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = QazCyan)
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val num = unitValStr.toDoubleOrNull() ?: 0.0
                                    unitResult = QazMathWorkbookEngine.convertVerifiedUnit(num, unitFrom, unitTo)
                                },
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("math_unit_convert_btn"),
                            ) {
                                Text("Convert & Verify Dimensions")
                            }
                            Surface(
                                color = QazTerminalBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (unitResult.verified) QazEmerald else QazAmber),
                                modifier = Modifier.fillMaxWidth().testTag("math_unit_result"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(
                                            imageVector = if (unitResult.verified) Icons.Default.CheckCircle else Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = if (unitResult.verified) QazEmerald else QazAmber,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (unitResult.verified) unitResult.formatted else (unitResult.error ?: "Conversion refused"),
                                            fontFamily = FontFamily.Monospace,
                                            color = if (unitResult.verified) QazEmerald else QazAmber,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text("Dimension: ${unitResult.dimension}", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                    Text(unitResult.roundTripCheck, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                MathEngineTab.WAVE_C -> {
                    val sampleProduct = remember {
                        QazAcademyMathWaveCExtensions.multiply2x2Matrices(
                            Matrix2x2(2.0, 1.0, 0.0, 3.0),
                            Matrix2x2(1.0, 4.0, 2.0, 5.0),
                        )
                    }
                    val sampleDot = remember {
                        QazAcademyMathWaveCExtensions.dotProduct2D(3.0, 4.0, 2.0, -1.0)
                    }
                    val pilot2 = remember { QazStorageProvenanceAndPilotsEngine.convertMathCompendiumDrafts() }

                    // Statistics Distribution Summary
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("math_stats_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Statistics Distribution Helper", style = MaterialTheme.typography.titleSmall, color = QazCyan, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = statsInput,
                                onValueChange = { statsInput = it },
                                label = { Text("Comma-separated numbers (e.g., 12, 15, 18, 20, 25)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("math_stats_input"),
                            )
                            Button(
                                onClick = {
                                    val parsed = statsInput.split(",", " ", ";")
                                        .mapNotNull { it.trim().toDoubleOrNull() }
                                    if (parsed.isEmpty()) {
                                        statsError = "Enter at least one valid numeric value."
                                    } else {
                                        statsError = null
                                        statsSummary = QazAcademyMathWaveCExtensions.computeStatisticsSummary(parsed)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("math_stats_compute_btn"),
                            ) {
                                Text("Compute Distribution Stats")
                            }
                            Text(
                                text = statsError ?: buildString {
                                    append("n=${statsSummary.count} · min=${String.format(Locale.US, "%.2f", statsSummary.min)} · max=${String.format(Locale.US, "%.2f", statsSummary.max)}\n")
                                    append("mean=${String.format(Locale.US, "%.3f", statsSummary.mean)} · median=${String.format(Locale.US, "%.3f", statsSummary.median)}\n")
                                    append("variance=${String.format(Locale.US, "%.3f", statsSummary.variance)} · stdDev=${String.format(Locale.US, "%.3f", statsSummary.stdDev)}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (statsError != null) QazAmber else QazEmerald,
                                modifier = Modifier.testTag("math_stats_output"),
                            )
                        }
                    }

                    // 2x2 Matrix & 2D Vector Helper
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("math_matrix_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Matrix & Vector Helper Set", style = MaterialTheme.typography.titleSmall, color = QazMagenta, fontWeight = FontWeight.Bold)
                            Text(
                                text = "[[2, 1], [0, 3]] × [[1, 4], [2, 5]] = [[${sampleProduct.a00}, ${sampleProduct.a01}], [${sampleProduct.a10}, ${sampleProduct.a11}]]",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazCyan,
                            )
                            Text(
                                text = "dot((3, 4), (2, -1)) = $sampleDot",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazEmerald,
                            )
                        }
                    }

                    // Worksheet Export & Printable Answer-Key Toggle
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("math_worksheet_export_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Worksheet Exporter (Markdown + JSON)", style = MaterialTheme.typography.titleSmall, color = QazAmber, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Include Printable Answer Key", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = includeAnswerKey,
                                    onCheckedChange = { includeAnswerKey = it },
                                    modifier = Modifier.testTag("math_answer_key_switch"),
                                )
                            }
                            Button(
                                onClick = {
                                    val exported = QazAcademyMathWaveCExtensions.exportWorksheetMarkdownAndJson(
                                        problems = workbookProblems,
                                        includeAnswerKey = includeAnswerKey,
                                    )
                                    worksheetPreview = exported.markdown + "\n--- JSON ---\n" + exported.json.take(360)
                                },
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("math_export_worksheet_btn"),
                            ) {
                                Text("Export Worksheet (MD + JSON)")
                            }
                            worksheetPreview?.let { preview ->
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = QazCyan,
                                    modifier = Modifier.testTag("math_worksheet_preview"),
                                )
                            }
                        }
                    }

                    // Pilot 2: Math Compendium 33-Subject Coverage Guard
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("math_pilot2_compendium_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("P9 Pilot 2 · Math Compendium Coverage Guard", style = MaterialTheme.typography.titleSmall, color = QazEmerald, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Covered Subjects: ${pilot2.coveredSubjects}/${pilot2.totalSubjects} (${(pilot2.coverageRatio * 100).toInt()}%) · sha256=${pilot2.provenanceSha256.take(12)}...",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazCyan,
                            )
                            pilot2.drafts.take(4).forEach { draft ->
                                Text(
                                    text = "#${draft.index} ${draft.subject} (${draft.exampleCount} examples · ${draft.provenanceTag}): ${draft.samplePrompt}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
