package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.AcademyLessonPack
import com.example.qaz.engines.AcademyTeachingSessionState
import com.example.qaz.engines.AcademyTrackId
import com.example.qaz.engines.QazAcademyCurriculumEngine
import com.example.qaz.engines.QazAcademyMathWaveCExtensions
import com.example.qaz.engines.QazStorageProvenanceAndPilotsEngine
import com.example.qaz.engines.TeachingStage
import java.util.Locale
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg

private enum class AcademyScreenTab(val label: String) {
    TRACKS("4 Tracks"),
    SEARCH("Cited Search"),
    SESSION("Teaching Session"),
    WAVE_C("Wave C & Codex"),
}

/**
 * Standalone QAZ Academy Educational App (`DesktopRoute.QAZ_ACADEMY`).
 * Ported from `QAZ-Academy` with 4 curriculum tracks (120 modules / 360 packs),
 * fail-closed prerequisite graph, honest UNVERIFIED cited lexical search, and
 * deterministic worked-example -> practice -> mastery teaching sessions.
 */
@Composable
fun QazAcademyAppScreen(
    onBackToDesktop: () -> Unit,
    onOpenMathEngine: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by rememberSaveable { mutableStateOf(AcademyScreenTab.TRACKS) }
    var selectedTrack by rememberSaveable { mutableStateOf(AcademyTrackId.PROGRAMMING) }
    var completedIds by remember { mutableStateOf(setOf<String>()) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeSession by remember {
        mutableStateOf(
            AcademyTeachingSessionState(
                lessonId = QazAcademyCurriculumEngine.lessons.first().id,
            ),
        )
    }
    var answerInput by rememberSaveable { mutableStateOf("") }
    var matrixQuery by rememberSaveable { mutableStateOf("") }
    var codexQuery by rememberSaveable { mutableStateOf("binary") }
    var exportedProgressJson by remember { mutableStateOf<String?>(null) }

    val graphAudit = remember { QazAcademyCurriculumEngine.auditPrerequisiteGraph() }
    val trackLessons = remember(selectedTrack) { QazAcademyCurriculumEngine.lessonsForTrack(selectedTrack) }
    val searchHits = remember(searchQuery) { QazAcademyCurriculumEngine.searchCurriculum(searchQuery) }
    val activeLesson = remember(activeSession.lessonId) {
        QazAcademyCurriculumEngine.findLesson(activeSession.lessonId)
            ?: QazAcademyCurriculumEngine.lessons.first()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QazTerminalBg.copy(alpha = 0.94f))
            .padding(12.dp)
            .testTag("qaz_academy_screen_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Individualized QAZ Academy Observatory Hero Header
        Surface(
            color = QazSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().testTag("academy_hero_banner"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_qaz_academy_banner_1797457534305),
                    contentDescription = "QAZ Academy Digital Observatory",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xD9050B18), Color(0xAA081529), Color(0xCC06101F)),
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
                        modifier = Modifier.size(48.dp).testTag("academy_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Desktop", tint = QazCyan)
                    }
                    Icon(Icons.Default.School, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QAZ Academy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "4 Tracks · 120 Modules · Mastered ${completedIds.size}/${QazAcademyCurriculumEngine.lessons.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenMathEngine,
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("academy_open_math_btn"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.8f)),
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null, tint = QazMagenta, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Math Engine", style = MaterialTheme.typography.labelSmall, color = QazMagenta)
                    }
                }
            }
        }

        // Prerequisite Graph Audit Pill + Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AcademyScreenTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable { activeTab = tab }
                        .testTag("academy_tab_${tab.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
            Spacer(Modifier.size(4.dp))
            Surface(
                color = if (graphAudit.valid) QazEmerald.copy(alpha = 0.14f) else QazAmber.copy(alpha = 0.2f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (graphAudit.valid) QazEmerald else QazAmber),
                modifier = Modifier.testTag("academy_graph_audit_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (graphAudit.valid) "Prereq Graph Valid · 0 Cycles" else "Graph Audit Warning",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazEmerald,
                    )
                }
            }
        }

        // Main Content Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activeTab) {
                AcademyScreenTab.TRACKS -> {
                    // 4 Track Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AcademyTrackId.entries.forEach { track ->
                            val isSelected = track == selectedTrack
                            val accent = Color(track.accentHex)
                            Surface(
                                color = if (isSelected) accent.copy(alpha = 0.2f) else QazSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isSelected) accent else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable { selectedTrack = track }
                                    .testTag("academy_track_${track.id}"),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "${track.title} (${track.totalModules})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = track.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    trackLessons.forEach { lesson ->
                        val mastered = lesson.id in completedIds
                        val unlocked = QazAcademyCurriculumEngine.isUnlocked(lesson, completedIds)
                        AcademyLessonCard(
                            lesson = lesson,
                            mastered = mastered,
                            unlocked = unlocked,
                            onStartSession = {
                                activeSession = AcademyTeachingSessionState(lessonId = lesson.id)
                                answerInput = ""
                                activeTab = AcademyScreenTab.SESSION
                            },
                        )
                    }
                }

                AcademyScreenTab.SEARCH -> {
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Honest Cited Lexical Retrieval",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Matches local curriculum files directly. Results are always explicitly labeled UNVERIFIED (Lexical Match) with file/line provenance — never hidden behind fake confidence scores.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Search lessons (e.g., binary, algebra, kelvin, phoneme)") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = QazCyan) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("academy_search_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("binary", "algebra", "kelvin", "phoneme", "algorithms").forEach { chip ->
                                    Surface(
                                        color = QazSurfaceElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable { searchQuery = chip },
                                    ) {
                                        Text(chip, style = MaterialTheme.typography.labelSmall, color = QazAmber, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (searchQuery.isNotBlank() && searchHits.isEmpty()) {
                        Text(
                            text = "No lexical matches for '$searchQuery'.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                        )
                    } else {
                        searchHits.forEach { hit ->
                            Surface(
                                color = QazSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("academy_search_hit_${hit.lesson.id}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(hit.lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Surface(
                                            color = QazAmber.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(6.dp),
                                        ) {
                                            Text(
                                                text = hit.verificationLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = QazAmber,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(hit.lesson.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "Citation: ${hit.lesson.citationPath} (${hit.lesson.citationLines}) · Terms: ${hit.matchedTerms.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = QazCyan,
                                    )
                                }
                            }
                        }
                    }
                }

                AcademyScreenTab.SESSION -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("academy_session_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(activeLesson.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${activeLesson.track.title} · ${activeLesson.level} · ${activeLesson.citationPath}:${activeLesson.citationLines}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = QazCyan,
                                    )
                                }
                                Surface(
                                    color = QazEmerald.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QazEmerald),
                                ) {
                                    Text(
                                        text = activeSession.stage.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazEmerald,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            // Stage Content
                            when (activeSession.stage) {
                                TeachingStage.WORKED_EXAMPLE -> {
                                    Surface(
                                        color = QazTerminalBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, QazBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("WORKED EXAMPLE", style = MaterialTheme.typography.labelSmall, color = QazAmber, fontWeight = FontWeight.Bold)
                                            Text(activeLesson.workedExamplePrompt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Text(activeLesson.workedExampleSolution, style = MaterialTheme.typography.bodySmall, color = QazEmerald, fontFamily = FontFamily.Monospace)
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            activeSession = QazAcademyCurriculumEngine.submitTeachingAnswer(activeSession, "")
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sizeIn(minHeight = 48.dp)
                                            .testTag("academy_continue_practice_btn"),
                                    ) {
                                        Text("Continue to Practice Check")
                                    }
                                }

                                TeachingStage.PRACTICE, TeachingStage.MASTERY -> {
                                    val prompt = if (activeSession.stage == TeachingStage.PRACTICE) {
                                        activeLesson.practiceQuestion
                                    } else {
                                        activeLesson.masteryQuestion
                                    }
                                    Surface(
                                        color = QazTerminalBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = if (activeSession.stage == TeachingStage.PRACTICE) "PRACTICE CHECK" else "MASTERY PROOF (FAIL-CLOSED)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = QazCyan,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(prompt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = answerInput,
                                        onValueChange = { answerInput = it },
                                        label = { Text("Enter your answer") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("academy_answer_input"),
                                    )
                                    Button(
                                        onClick = {
                                            val next = QazAcademyCurriculumEngine.submitTeachingAnswer(activeSession, answerInput)
                                            activeSession = next
                                            if (next.stage == TeachingStage.COMPLETED) {
                                                completedIds = completedIds + activeLesson.id
                                            }
                                            if (next.stage != activeSession.stage || next.attemptsOnStage == 0) {
                                                answerInput = ""
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sizeIn(minHeight = 48.dp)
                                            .testTag("academy_submit_answer_btn"),
                                    ) {
                                        Text("Verify Answer")
                                    }
                                }

                                TeachingStage.COMPLETED -> {
                                    Surface(
                                        color = QazEmerald.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, QazEmerald),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = QazEmerald)
                                            Text(
                                                text = "Mastery proven! Downstream lessons requiring '${activeLesson.title}' are now unlocked.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = QazEmerald,
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { activeTab = AcademyScreenTab.TRACKS },
                                        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp),
                                    ) {
                                        Text("Return to Curriculum Tracks")
                                    }
                                }
                            }

                            // Deterministic feedback bar
                            Surface(
                                color = QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, QazBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("academy_feedback_banner"),
                            ) {
                                Text(
                                    text = activeSession.lastFeedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (activeSession.attemptsOnStage > 0) QazAmber else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }

                AcademyScreenTab.WAVE_C -> {
                    val masteryList = remember(completedIds) {
                        QazAcademyMathWaveCExtensions.computeDomainMastery(completedIds)
                    }
                    val srsQueue = remember(completedIds) {
                        QazAcademyMathWaveCExtensions.buildSrsReviewQueue(completedIds)
                    }
                    val checkpointQuiz = remember(selectedTrack) {
                        QazAcademyMathWaveCExtensions.generateCheckpointQuiz(track = selectedTrack, seed = 1, count = 4)
                    }
                    val matrixNodes = remember(matrixQuery) {
                        QazAcademyMathWaveCExtensions.queryKnowledgeMatrixD00ToD15(matrixQuery)
                    }
                    val snapshotDiff = remember { QazAcademyMathWaveCExtensions.diffAgainstV520Snapshot() }
                    val learnerHours = remember(completedIds) {
                        QazAcademyMathWaveCExtensions.estimateLearnerHours(completedIds)
                    }
                    val pilot1 = remember { QazStorageProvenanceAndPilotsEngine.convertQaz3UnitMapAndValidate13Part() }
                    val codexHits = remember(codexQuery) {
                        QazStorageProvenanceAndPilotsEngine.searchCodexReadOnly(codexQuery)
                    }

                    // Learner Hours & JSON Export
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("academy_hours_export_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Wave C Learner Telemetry & Export",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Estimated Learner Hours: ${String.format(Locale.US, "%.1f", learnerHours)}h · Mastered: ${completedIds.size}/${QazAcademyCurriculumEngine.lessons.size}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazEmerald,
                            )
                            Button(
                                onClick = {
                                    exportedProgressJson = QazAcademyMathWaveCExtensions.exportLearnerProgressJson(completedIds)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("academy_export_progress_btn"),
                            ) {
                                Text("Export Learner Progress JSON")
                            }
                            exportedProgressJson?.let { json ->
                                Text(
                                    text = json,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = QazCyan,
                                    modifier = Modifier.testTag("academy_export_progress_preview"),
                                )
                            }
                        }
                    }

                    // D01-D21 Domain Mastery
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("academy_domain_mastery_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Domain Mastery Tracker (D01–D21 · ${masteryList.size} domains)",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            masteryList.take(7).forEach { dom ->
                                val pct = (dom.masteryRatio * 100).toInt()
                                Text(
                                    text = "${dom.domainId} ${dom.domainTitle} [${dom.track.title}] — ${dom.completedLessons}/${dom.totalLessons} ($pct%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Spaced-Repetition Review Queue
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("academy_srs_queue_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Spaced-Repetition Review Queue (${srsQueue.size} due)",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazAmber,
                                fontWeight = FontWeight.Bold,
                            )
                            srsQueue.take(5).forEach { card ->
                                Text(
                                    text = "• ${card.title} (${card.track.title}) · ${card.intervalDays}d · ${card.duePriority} — ${card.reason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Checkpoint Quiz Generator
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("academy_checkpoint_quiz_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Checkpoint Quiz Generator (${selectedTrack.title} · ${checkpointQuiz.size} items)",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazMagenta,
                                fontWeight = FontWeight.Bold,
                            )
                            checkpointQuiz.forEachIndexed { idx, item ->
                                Text(
                                    text = "Q${idx + 1} [${item.title}]: ${item.prompt} (Hint: ${item.hint})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // D00-D15 Knowledge Matrix Search
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("academy_matrix_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Knowledge Matrix View (D00–D15 · ${matrixNodes.size} nodes)",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedTextField(
                                value = matrixQuery,
                                onValueChange = { matrixQuery = it },
                                label = { Text("Filter D00–D15 matrix (e.g., D04, algebra, network)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("academy_matrix_query_input"),
                            )
                            matrixNodes.take(6).forEach { node ->
                                Text(
                                    text = "${node.nodeId} ${node.domainTitle} (${node.citationRef}) — ${node.summary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Live vs v5.2.0 Frozen Snapshot Diff
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier.fillMaxWidth().testTag("academy_v520_diff_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Live 5.4.93 vs Frozen v5.2.0 Snapshot Diff (${snapshotDiff.size} entries)",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazAmber,
                                fontWeight = FontWeight.Bold,
                            )
                            snapshotDiff.take(5).forEach { diff ->
                                Text(
                                    text = "[${diff.status}] ${diff.itemId} (${diff.versionFrom} -> ${diff.versionTo}): ${diff.note}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Pilot 1: QAZ 3.0 26-Unit Map & 13-Part Validator
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (pilot1.allValid13Part && pilot1.nonDestructiveOk) QazEmerald else QazAmber),
                        modifier = Modifier.fillMaxWidth().testTag("academy_pilot1_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "P9 Pilot 1 · QAZ 3.0 26-Unit Map (13-Part Validator)",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Staged Drafts: ${pilot1.drafts.size} · 13-Part Valid: ${pilot1.allValid13Part} · Non-Destructive: ${pilot1.nonDestructiveOk} (Live ${pilot1.canonicalLessonsCountBefore} -> ${pilot1.canonicalLessonsCountAfter})",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazCyan,
                            )
                            pilot1.drafts.take(4).forEach { d ->
                                Text(
                                    text = "${d.unitCode} ${d.title} [${d.track}] · ${d.sections.size}/13 parts · sha256=${d.provenanceSha256.take(12)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Pilot 4: Read-Only Codex Search
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("academy_codex_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "P9 Pilot 4 · Read-Only Codex Search (Sanitized Snippets)",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazMagenta,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedTextField(
                                value = codexQuery,
                                onValueChange = { codexQuery = it },
                                label = { Text("Query QAZ Codex (read-only)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("academy_codex_query_input"),
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth().testTag("academy_codex_results"),
                            ) {
                                if (codexHits.isEmpty()) {
                                    Text(
                                        text = "No read-only Codex matches for '$codexQuery'.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    codexHits.forEach { hit ->
                                        Text(
                                            text = "[${hit.verificationTag}] ${hit.title} (${hit.sourcePath}): ${hit.sanitizedSnippet}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = QazCyan,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AcademyLessonCard(
    lesson: AcademyLessonPack,
    mastered: Boolean,
    unlocked: Boolean,
    onStartSession: () -> Unit,
) {
    val accent = Color(lesson.track.accentHex)
    Surface(
        color = QazSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (mastered) QazEmerald else if (unlocked) accent.copy(alpha = 0.55f) else QazBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("academy_lesson_${lesson.id}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = when {
                            mastered -> Icons.Default.CheckCircle
                            unlocked -> Icons.AutoMirrored.Filled.MenuBook
                            else -> Icons.Default.Lock
                        },
                        contentDescription = null,
                        tint = when {
                            mastered -> QazEmerald
                            unlocked -> accent
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(lesson.level, style = MaterialTheme.typography.labelSmall, color = accent)
            }
            Text(lesson.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "Source: ${lesson.citationPath} (${lesson.citationLines})",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = QazCyan,
            )
            if (lesson.prereqs.isNotEmpty() && !unlocked) {
                Text(
                    text = "Locked — complete prerequisite(s): ${lesson.prereqs.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = QazAmber,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onStartSession,
                    enabled = unlocked,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mastered) QazEmerald else QazCyan,
                        contentColor = QazTerminalBg,
                    ),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("academy_start_${lesson.id}"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (mastered) "Review Lesson" else if (unlocked) "Start Session" else "Locked")
                }
            }
        }
    }
}
