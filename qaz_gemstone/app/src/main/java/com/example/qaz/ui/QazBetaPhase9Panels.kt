package com.example.qaz.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.qaz.companion.GemAlienType
import com.example.qaz.companion.HiddenGemsArcadeEngine
import com.example.qaz.companion.HiddenGemsSession
import com.example.qaz.companion.HiddenGemsState
import com.example.qaz.companion.OcarinaOctave
import com.example.qaz.companion.OcarinaTimbre
import com.example.qaz.companion.QazBetaFeatureReserveCatalog
import com.example.qaz.companion.QazBubbleOcarinaEngine
import com.example.qaz.companion.QazBubbleOcarinaState
import com.example.qaz.companion.QazCompanionOrbPhysicsConfig
import com.example.qaz.companion.QazCompanionOrbPhysicsEngine
import com.example.qaz.companion.QazCompanionOrbState
import com.example.qaz.companion.QazGraphicalEyeStyle
import com.example.qaz.companion.QazGraphicalMouthStyle
import com.example.qaz.companion.QazMoodIconRegistry
import com.example.qaz.companion.QazMoodState
import com.example.qaz.companion.QazWorkspaceSceneProfile
import com.example.qaz.core.BetaVersionAuditLogger
import com.example.qaz.core.BetaVersionAuditRecord
import com.example.qaz.core.BetaVersionAuditStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

/**
 * Phase 9A — About QAZ > Version History & Canonical Beta Audit Card (Tasks 161–171).
 */
@Composable
fun SettingsAboutQazVersionHistoryCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var latestRecord by remember { mutableStateOf<BetaVersionAuditRecord?>(null) }
    var auditHistory by remember { mutableStateOf<List<BetaVersionAuditRecord>>(emptyList()) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val rec = BetaVersionAuditLogger.runStartupAudit(context)
        latestRecord = rec
        auditHistory = BetaVersionAuditLogger.readAuditHistory(context, limit = 25)
    }

    val canonicalLabel = remember {
        BetaVersionAuditLogger.formatBetaVersionLabel(
            ordinal = BuildConfig.BETA_RELEASE_ORDINAL,
            channel = BuildConfig.BETA_CHANNEL,
        )
    }
    val statusColor = when (latestRecord?.status) {
        BetaVersionAuditStatus.MATCH -> QazEmerald
        BetaVersionAuditStatus.UPGRADE_DETECTED -> QazCyan
        null -> QazCyan
        else -> QazCoral
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, QazCyan.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_about_qaz_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "About QAZ & Version History",
                    style = MaterialTheme.typography.titleMedium,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = statusColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, statusColor),
                    modifier = Modifier.testTag("about_qaz_audit_status_badge"),
                ) {
                    Text(
                        text = latestRecord?.status?.badgeLabel ?: "VERIFIED",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                color = QazTerminalBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Active Version: $canonicalLabel",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("about_qaz_version_label"),
                    )
                    Text(
                        text = "Android versionCode: ${BuildConfig.VERSION_CODE} · Release Ordinal: ${BuildConfig.BETA_RELEASE_ORDINAL} · Build: ${BuildConfig.BUILD_TYPE}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                        modifier = Modifier.testTag("about_qaz_version_code"),
                    )
                    Text(
                        text = "Package ID: ${BuildConfig.APPLICATION_ID} · Historical docs/old_version_records/ preserved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rec = BetaVersionAuditLogger.runStartupAudit(
                            context = context,
                            forceWrite = true,
                            reason = "manual_settings_audit",
                        )
                        latestRecord = rec
                        auditHistory = BetaVersionAuditLogger.readAuditHistory(context, limit = 25)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("about_qaz_run_audit_btn"),
                ) {
                    Text("Verify Version Integrity", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        historyExpanded = !historyExpanded
                        if (historyExpanded) {
                            auditHistory = BetaVersionAuditLogger.readAuditHistory(context, limit = 25)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("about_qaz_version_history_toggle"),
                ) {
                    Text(
                        text = if (historyExpanded) "Hide Version History" else "Version History (${auditHistory.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                    )
                }
            }

            if (historyExpanded) {
                Surface(
                    color = QazTerminalBg.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_qaz_version_history_list"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "App-Private Version Audit Log (files/version-audit/version-checks.jsonl)",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazAmber,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (auditHistory.isEmpty()) {
                            Text(
                                text = "No audit records logged yet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            auditHistory.take(8).forEachIndexed { idx, entry ->
                                val rowColor = when (entry.status) {
                                    BetaVersionAuditStatus.MATCH -> QazEmerald
                                    BetaVersionAuditStatus.UPGRADE_DETECTED -> QazCyan
                                    else -> QazCoral
                                }
                                Text(
                                    text = "#${idx + 1} [${entry.status.name}] ${entry.installedVersionName} (code ${entry.installedVersionCode}) · expected ${entry.expectedVersionName} (${entry.expectedVersionCode}) · ${entry.reason}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = rowColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Graphical vector face renderer for QAZ Mood Icon (Phase 9C — Tasks 196, 198, 200, 201).
 * Uses geometric Canvas drawing (never ASCII strings) and only renders HP/SP bars when
 * Hidden GEMS gameplay is active.
 */
@Composable
fun QazGraphicalMoodOrbAvatar(
    mood: QazMoodState,
    hiddenGemsSession: HiddenGemsSession,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val showVitals = QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(hiddenGemsSession.state)
    val auraColor = Color(mood.auraColorHex)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .semantics { contentDescription = mood.accessibleDescription }
            .testTag("qaz_graphical_mood_avatar_${mood.id}"),
    ) {
        Surface(
            color = QazTerminalBg,
            shape = CircleShape,
            border = BorderStroke(2.dp, auraColor),
            modifier = Modifier.size(size),
        ) {
            Canvas(modifier = Modifier.padding(6.dp)) {
                val w = this.size.width
                val h = this.size.height
                val leftEye = Offset(w * 0.32f, h * 0.40f)
                val rightEye = Offset(w * 0.68f, h * 0.40f)
                val eyeRadius = w * 0.09f

                // Outer holographic aura ring
                drawCircle(
                    color = auraColor.copy(alpha = 0.20f),
                    radius = w * 0.48f,
                    center = Offset(w * 0.5f, h * 0.5f),
                )

                // Graphical Eyes
                when (mood.eyeStyle) {
                    QazGraphicalEyeStyle.CALM_ORBS -> {
                        drawCircle(auraColor, radius = eyeRadius, center = leftEye)
                        drawCircle(auraColor, radius = eyeRadius, center = rightEye)
                    }
                    QazGraphicalEyeStyle.CRESCENT_ARC -> {
                        drawArc(
                            color = auraColor,
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(leftEye.x - eyeRadius, leftEye.y - eyeRadius),
                            size = Size(eyeRadius * 2, eyeRadius * 2),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = auraColor,
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(rightEye.x - eyeRadius, rightEye.y - eyeRadius),
                            size = Size(eyeRadius * 2, eyeRadius * 2),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    QazGraphicalEyeStyle.STAR_SPARK, QazGraphicalEyeStyle.NOVA_GLEAM -> {
                        listOf(leftEye, rightEye).forEach { c ->
                            drawLine(auraColor, Offset(c.x - eyeRadius, c.y), Offset(c.x + eyeRadius, c.y), strokeWidth = 2.5.dp.toPx())
                            drawLine(auraColor, Offset(c.x, c.y - eyeRadius), Offset(c.x, c.y + eyeRadius), strokeWidth = 2.5.dp.toPx())
                        }
                    }
                    QazGraphicalEyeStyle.WIDE_RING -> {
                        drawCircle(auraColor, radius = eyeRadius * 1.15f, center = leftEye, style = Stroke(width = 2.5.dp.toPx()))
                        drawCircle(auraColor, radius = eyeRadius * 1.15f, center = rightEye, style = Stroke(width = 2.5.dp.toPx()))
                    }
                    QazGraphicalEyeStyle.FOCUSED_SLANT -> {
                        drawCircle(auraColor, radius = eyeRadius * 0.85f, center = leftEye)
                        drawCircle(auraColor, radius = eyeRadius * 0.85f, center = rightEye)
                        drawLine(auraColor, Offset(leftEye.x - eyeRadius, leftEye.y - eyeRadius), Offset(leftEye.x + eyeRadius, leftEye.y - eyeRadius * 0.3f), strokeWidth = 2.5.dp.toPx())
                        drawLine(auraColor, Offset(rightEye.x - eyeRadius, rightEye.y - eyeRadius * 0.3f), Offset(rightEye.x + eyeRadius, rightEye.y - eyeRadius), strokeWidth = 2.5.dp.toPx())
                    }
                    QazGraphicalEyeStyle.SOFT_DROOP -> {
                        drawArc(
                            color = auraColor,
                            startAngle = 20f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(leftEye.x - eyeRadius, leftEye.y - eyeRadius),
                            size = Size(eyeRadius * 2, eyeRadius * 2),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = auraColor,
                            startAngle = 20f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(rightEye.x - eyeRadius, rightEye.y - eyeRadius),
                            size = Size(eyeRadius * 2, eyeRadius * 2),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    QazGraphicalEyeStyle.AEGIS_VISOR -> {
                        drawLine(
                            color = auraColor,
                            start = Offset(w * 0.22f, h * 0.40f),
                            end = Offset(w * 0.78f, h * 0.40f),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                // Graphical Mouth
                val mouthTopLeft = Offset(w * 0.34f, h * 0.56f)
                val mouthSize = Size(w * 0.32f, h * 0.20f)
                when (mood.mouthStyle) {
                    QazGraphicalMouthStyle.GENTLE_CURVE,
                    QazGraphicalMouthStyle.BRIGHT_SMILE,
                    QazGraphicalMouthStyle.OPEN_CHEER,
                    QazGraphicalMouthStyle.VICTORY_GRIN -> {
                        drawArc(
                            color = auraColor,
                            startAngle = 15f,
                            sweepAngle = 150f,
                            useCenter = mood.mouthStyle == QazGraphicalMouthStyle.OPEN_CHEER,
                            topLeft = mouthTopLeft,
                            size = mouthSize,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    QazGraphicalMouthStyle.ROUND_O -> {
                        drawCircle(
                            color = auraColor,
                            radius = w * 0.08f,
                            center = Offset(w * 0.5f, h * 0.68f),
                            style = Stroke(width = 2.5.dp.toPx()),
                        )
                    }
                    QazGraphicalMouthStyle.TIGHT_WAVE,
                    QazGraphicalMouthStyle.GUARD_LINE -> {
                        drawLine(
                            color = auraColor,
                            start = Offset(w * 0.35f, h * 0.68f),
                            end = Offset(w * 0.65f, h * 0.68f),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    QazGraphicalMouthStyle.LOW_ARC -> {
                        drawArc(
                            color = auraColor,
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(w * 0.34f, h * 0.64f),
                            size = mouthSize,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }
        }

        if (showVitals) {
            Column(
                modifier = Modifier.testTag("qaz_mood_gameplay_vitals"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "HP ${hiddenGemsSession.hp}/${hiddenGemsSession.maxHp} · SP ${hiddenGemsSession.sp}/${hiddenGemsSession.maxSp}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazEmerald,
                )
            }
        }
    }
}

/**
 * Interactive Phase 9B–9E Feature Hub Card in Settings (Hidden GEMS Mode, Mood Icon Packs,
 * Companion Orb Physics Controls, Bubble Ocarina, and Reserve Additions).
 */
@Composable
fun SettingsPhase9BetaFeatureHubCard(
    shortcutTitles: List<String>,
    reducedMotionEnabled: Boolean,
    audioEnabled: Boolean,
    modifier: Modifier = Modifier,
    onLaunchLiveHiddenGems: () -> Unit = {},
    onApplySceneProfile: (QazWorkspaceSceneProfile) -> Unit = {},
    onPlayOcarinaTone: (frequencyHz: Float, breathIntensity: Float) -> Unit = { _, _ -> },
    onOpenOcarinaStudio: () -> Unit = {},
    canUndoDesktopArrangement: Boolean = false,
    onApplySmartArrangement: () -> Unit = {},
    onUndoSmartArrangement: () -> Unit = {},
    activeMood: QazMoodState? = null,
    onSelectMood: (QazMoodState?) -> Unit = {},
    activePersonaPackId: String = QazMoodIconRegistry.defaultFallbackPack().packId,
    onSelectPersonaPack: (String) -> Unit = {},
    activeSceneProfile: QazWorkspaceSceneProfile = QazWorkspaceSceneProfile.ARCADE_NEBULA,
    totalOrbBounces: Int = 0,
    totalOcarinaNotes: Int = 0,
    totalRescuedPlanets: Int = 0,
) {
    val context = LocalContext.current
    var userEnabledHiddenGems by rememberSaveable { mutableStateOf(true) }
    val shortcutCount = remember(shortcutTitles) { shortcutTitles.size.coerceAtLeast(18) }
    val occupancyFraction = remember(shortcutCount) { (shortcutCount / 22f).coerceIn(0.82f, 1f) }

    var hiddenGemsSession by remember {
        val loaded = HiddenGemsArcadeEngine.loadSession(context) ?: HiddenGemsSession()
        mutableStateOf(
            HiddenGemsArcadeEngine.syncEligibilityWithoutAutoLaunch(
                session = loaded,
                userEnabledFeature = true,
                occupancyFraction = occupancyFraction,
                shortcutCount = shortcutCount,
            )
        )
    }

    var selectedMood by rememberSaveable { mutableStateOf(activeMood ?: QazMoodState.NEUTRAL) }
    LaunchedEffect(activeMood) {
        if (activeMood != null) selectedMood = activeMood
    }
    var selectedPackId by rememberSaveable { mutableStateOf(activePersonaPackId) }
    LaunchedEffect(activePersonaPackId) {
        selectedPackId = activePersonaPackId
    }
    var assetValidationMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val personaAssetPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull() ?: ByteArray(0)
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "custom_persona_pack.json"
            val result = QazMoodIconRegistry.validateCustomAsset(displayName, bytes)
            selectedPackId = result.pack.packId
            onSelectPersonaPack(result.pack.packId)
            assetValidationMessage = if (result.valid) {
                "Verified ${result.pack.displayName} (${result.pack.format.extension}) — ${result.reason}"
            } else {
                "Rejected unsafe/corrupt asset -> Fallback applied: ${result.reason}"
            }
        }
    }
    var orbState by remember {
        mutableStateOf(
            QazCompanionOrbState(
                xPx = 120f,
                yPx = 140f,
                vxPxPerSec = 420f,
                vyPxPerSec = -280f,
                isMoving = !reducedMotionEnabled,
            )
        )
    }
    var ocarinaState by remember { mutableStateOf(QazBubbleOcarinaState()) }
    var practiceStepIndex by rememberSaveable { mutableIntStateOf(0) }
    var simulatedBreathLevel by rememberSaveable { mutableFloatStateOf(0.75f) }
    var arrangePreviewVisible by rememberSaveable { mutableStateOf(false) }
    var localArrangementApplied by rememberSaveable { mutableStateOf(false) }
    val arrangementProposal = remember(shortcutTitles) {
        QazBetaFeatureReserveCatalog.buildArrangementPreview(shortcutTitles)
    }
    var selectedSceneProfile by rememberSaveable { mutableStateOf(activeSceneProfile) }
    LaunchedEffect(activeSceneProfile) {
        selectedSceneProfile = activeSceneProfile
    }

    val rescuedTotal = remember(hiddenGemsSession.planets, totalRescuedPlanets) {
        maxOf(totalRescuedPlanets, hiddenGemsSession.planets.sumOf { it.rescuedCount })
    }
    val combinedBounces = maxOf(totalOrbBounces, orbState.wallBounces)
    val combinedOcarinaNotes = maxOf(totalOcarinaNotes, ocarinaState.performedNotesHistory.size)
    val achievements = remember(combinedBounces, rescuedTotal, combinedOcarinaNotes) {
        QazBetaFeatureReserveCatalog.evaluateGemLedgerAchievements(
            versionAuditPassed = true,
            orbWallBounces = combinedBounces,
            hiddenGemsRescuedPlanets = rescuedTotal,
            ocarinaNotesPlayed = combinedOcarinaNotes,
        )
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, QazMagenta.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_phase9_beta_hub_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Beta_Version 1.0 · Phase 9 Interactive Suite",
                style = MaterialTheme.typography.titleMedium,
                color = QazMagenta,
                fontWeight = FontWeight.Bold,
            )

            // ----------------------------------------------------------------
            // PHASE 9C: QAZ Mood Icon & Animated Persona Packs
            // ----------------------------------------------------------------
            Surface(
                color = QazTerminalBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase9_mood_icon_card"),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "QAZ Mood Icon & Animated Persona Packs",
                                style = MaterialTheme.typography.labelLarge,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Original graphical expressions (no ASCII text). HP/SP bars appear ONLY during Hidden GEMS gameplay.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        QazGraphicalMoodOrbAvatar(
                            mood = selectedMood,
                            hiddenGemsSession = hiddenGemsSession,
                            size = 54.dp,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        QazMoodState.entries.forEach { mood ->
                            val isSelected = selectedMood == mood
                            Surface(
                                onClick = {
                                    selectedMood = mood
                                    onSelectMood(mood)
                                },
                                color = if (isSelected) Color(mood.auraColorHex).copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isSelected) Color(mood.auraColorHex) else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .testTag("phase9_mood_chip_${mood.id}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = mood.displayTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) Color(mood.auraColorHex) else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        QazMoodIconRegistry.builtInPacks.forEach { pack ->
                            val isSelected = selectedPackId == pack.packId
                            Surface(
                                onClick = {
                                    selectedPackId = pack.packId
                                    onSelectPersonaPack(pack.packId)
                                },
                                color = if (isSelected) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isSelected) QazMagenta else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .testTag("phase9_persona_pack_${pack.packId}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = pack.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                personaAssetPicker.launch(arrayOf("image/gif", "application/json", "image/png", "image/webp"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("phase9_mood_pick_asset_btn"),
                        ) {
                            Text("Import Persona", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        }
                        OutlinedButton(
                            onClick = {
                                val sampleLottie = """{"v":"5.7.4","fr":30,"ip":0,"op":30,"w":256,"h":256,"layers":[]}"""
                                    .toByteArray(Charsets.UTF_8)
                                val res = QazMoodIconRegistry.validateCustomAsset("custom_nebula.json", sampleLottie, declaredFrameCount = 30)
                                selectedPackId = res.pack.packId
                                onSelectPersonaPack(res.pack.packId)
                                assetValidationMessage = "Verified ${res.pack.format.extension}: ${res.reason}"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("phase9_mood_validate_lottie_btn"),
                        ) {
                            Text("Verify Lottie", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                        }
                        OutlinedButton(
                            onClick = {
                                val res = QazMoodIconRegistry.validateCustomAsset("untrusted.so", byteArrayOf(0x7F, 0x45, 0x4C, 0x46))
                                selectedPackId = res.pack.packId
                                onSelectPersonaPack(res.pack.packId)
                                assetValidationMessage = "Fallback active: ${res.reason}"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("phase9_mood_validate_unsafe_btn"),
                        ) {
                            Text("Test Unsafe Guard", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                        }
                    }
                    assetValidationMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (status.startsWith("Verified")) QazEmerald else QazAmber,
                            modifier = Modifier.testTag("phase9_mood_validation_status"),
                        )
                    }
                }
            }

            // ----------------------------------------------------------------
            // PHASE 9D: Companion Orb Physics & Direct Freeze Controls
            // ----------------------------------------------------------------
            Surface(
                color = QazTerminalBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase9_orb_physics_card"),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Companion Orb Physics & Immediate Freeze Control",
                        style = MaterialTheme.typography.labelLarge,
                        color = QazEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "State: ${if (orbState.isFrozen) "FROZEN (0 px/s)" else if (orbState.isMoving) "MOVING" else "SETTLED"} · Wall Bounces: ${orbState.wallBounces} · Active Sparks: ${orbState.activeSparks.size}/8",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                        modifier = Modifier.testTag("phase9_orb_status_text"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                orbState = if (orbState.isFrozen) {
                                    QazCompanionOrbPhysicsEngine.unfreeze(orbState)
                                } else {
                                    QazCompanionOrbPhysicsEngine.freezeImmediately(orbState)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("phase9_orb_freeze_btn"),
                        ) {
                            Text(
                                text = if (orbState.isFrozen) "Unfreeze Orb" else "Freeze Orb Now",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val cfg = QazCompanionOrbPhysicsConfig(reducedMotion = reducedMotionEnabled)
                                val launched = QazCompanionOrbPhysicsEngine.releaseDirectDrag(
                                    state = orbState.copy(isFrozen = false, xPx = 4f, yPx = 60f),
                                    releaseVxPxPerSec = -920f,
                                    releaseVyPxPerSec = 340f,
                                    config = cfg,
                                )
                                orbState = QazCompanionOrbPhysicsEngine.stepFrame(
                                    state = launched,
                                    dtSec = 0.032f,
                                    boundsWidthPx = 360f,
                                    boundsHeightPx = 360f,
                                    orbSizePx = 56f,
                                    config = cfg,
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("phase9_orb_test_bounce_btn"),
                        ) {
                            Text("Test Wall Bounce", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                        }
                    }
                }
            }

            // ----------------------------------------------------------------
            // PHASE 9B: Hidden GEMS Mode — QAZ Shuttle Arcade (Isolated Workspace)
            // ----------------------------------------------------------------
            Surface(
                color = QazTerminalBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase9_hidden_gems_card"),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hidden GEMS Mode · QAZ Shuttle Arcade",
                                style = MaterialTheme.typography.labelLarge,
                                color = QazAmber,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Isolated virtual arcade workspace. Uses decorative App Planet copies only; live shortcuts are never modified.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = userEnabledHiddenGems,
                            onCheckedChange = { enabled ->
                                userEnabledHiddenGems = enabled
                                hiddenGemsSession = HiddenGemsArcadeEngine.syncEligibilityWithoutAutoLaunch(
                                    session = hiddenGemsSession,
                                    userEnabledFeature = enabled,
                                    occupancyFraction = occupancyFraction,
                                    shortcutCount = shortcutCount,
                                )
                            },
                            modifier = Modifier.testTag("hidden_gems_enable_switch"),
                        )
                    }

                    Text(
                        text = "[${hiddenGemsSession.state.badgeLabel}] ${hiddenGemsSession.statusBanner}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                        modifier = Modifier.testTag("hidden_gems_status_banner"),
                    )

                    if (hiddenGemsSession.state == HiddenGemsState.AVAILABLE || hiddenGemsSession.state == HiddenGemsState.COMPLETE) {
                        Button(
                            onClick = {
                                val launched = HiddenGemsArcadeEngine.launchWorkspace(
                                    currentSession = hiddenGemsSession,
                                    decorativeLabels = shortcutTitles,
                                    reducedMotion = reducedMotionEnabled,
                                    soundEnabled = audioEnabled,
                                )
                                hiddenGemsSession = launched
                                selectedMood = launched.activeMood
                                HiddenGemsArcadeEngine.saveSession(context, launched)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .testTag("hidden_gems_launch_btn"),
                        ) {
                            Text("Launch Hidden GEMS Virtual Workspace (Or 4-Tap QAZ Orb)")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = onLaunchLiveHiddenGems,
                            modifier = Modifier
                                .weight(1.4f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("hidden_gems_launch_live_overlay_btn"),
                        ) {
                            Text("Open Fullscreen Shuttle Arcade", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                        }
                        OutlinedButton(
                            onClick = {
                                val docked = HiddenGemsArcadeEngine.enterHomeBase(
                                    currentSession = hiddenGemsSession,
                                    decorativeLabels = shortcutTitles,
                                    reducedMotion = reducedMotionEnabled,
                                    soundEnabled = audioEnabled,
                                )
                                hiddenGemsSession = docked
                                selectedMood = docked.activeMood
                                HiddenGemsArcadeEngine.saveSession(context, docked)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("hidden_gems_home_base_btn"),
                        ) {
                            Text("Home Base", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        }
                    }

                    if (hiddenGemsSession.state == HiddenGemsState.HOME_BASE) {
                        Button(
                            onClick = {
                                val next = HiddenGemsArcadeEngine.beginSortieFromHomeBase(hiddenGemsSession)
                                hiddenGemsSession = next
                                selectedMood = next.activeMood
                                HiddenGemsArcadeEngine.saveSession(context, next)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .testTag("hidden_gems_begin_sortie_btn"),
                        ) {
                            Text("Start Sortie from Home Base")
                        }
                    }

                    if (hiddenGemsSession.state == HiddenGemsState.SHUTTLE_ACTIVE ||
                        hiddenGemsSession.state == HiddenGemsState.RESCUE_MISSION ||
                        hiddenGemsSession.state == HiddenGemsState.PAUSED
                    ) {
                        Text(
                            text = "Wave ${hiddenGemsSession.wave}/3 · Score ${hiddenGemsSession.score} · HP ${hiddenGemsSession.hp} · SP ${hiddenGemsSession.sp} · Shield=${if (hiddenGemsSession.shieldActive) "ON" else "OFF"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazEmerald,
                            modifier = Modifier.testTag("hidden_gems_hud_summary"),
                        )

                        // Active Aliens in Sector
                        if (hiddenGemsSession.aliens.isNotEmpty()) {
                            val leadAlien = hiddenGemsSession.aliens.first()
                            val isBoss = leadAlien.type == GemAlienType.CROWN_JELLYFISH_BOSS
                            Text(
                                text = "Active Threat: ${leadAlien.type.displayTitle} (${leadAlien.hp}/${leadAlien.maxHp} HP)${if (isBoss) " [BOSS]" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBoss) QazMagenta else QazCoral,
                            )
                        }

                        // Decorative GameOnlyAppPlanet Row (5-hit capture meter)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            hiddenGemsSession.planets.forEach { planet ->
                                Surface(
                                    color = if (planet.captured) QazCoral.copy(alpha = 0.22f) else QazSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (planet.captured) QazCoral else Color(planet.accentColorHex),
                                    ),
                                    modifier = Modifier.testTag("hidden_gems_planet_${planet.gameObjectId}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = planet.displayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(planet.accentColorHex),
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (planet.captured) "CAPTURED (5/5)" else "Capture Meter: ${planet.captureHits}/5",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = if (planet.captured) QazCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Button(
                                onClick = {
                                    val next = HiddenGemsArcadeEngine.fireShuttlePulse(hiddenGemsSession)
                                    hiddenGemsSession = next
                                    selectedMood = next.activeMood
                                    HiddenGemsArcadeEngine.saveSession(context, next)
                                },
                                enabled = hiddenGemsSession.state != HiddenGemsState.PAUSED,
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("hidden_gems_fire_btn"),
                            ) {
                                Text("Fire Pulse", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = HiddenGemsArcadeEngine.activateAegisShield(hiddenGemsSession)
                                    hiddenGemsSession = next
                                    selectedMood = next.activeMood
                                    HiddenGemsArcadeEngine.saveSession(context, next)
                                },
                                enabled = hiddenGemsSession.state != HiddenGemsState.PAUSED,
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("hidden_gems_shield_btn"),
                            ) {
                                Text("Aegis Shield", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = HiddenGemsArcadeEngine.stepAlienCaptureStrike(hiddenGemsSession)
                                    hiddenGemsSession = next
                                    selectedMood = next.activeMood
                                    HiddenGemsArcadeEngine.saveSession(context, next)
                                },
                                enabled = hiddenGemsSession.state != HiddenGemsState.PAUSED,
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("hidden_gems_alien_hit_btn"),
                            ) {
                                Text("Alien Strike", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val next = if (hiddenGemsSession.state == HiddenGemsState.PAUSED) {
                                        HiddenGemsArcadeEngine.resumeSession(hiddenGemsSession)
                                    } else {
                                        HiddenGemsArcadeEngine.pauseSession(hiddenGemsSession)
                                    }
                                    hiddenGemsSession = next
                                    HiddenGemsArcadeEngine.saveSession(context, next)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("hidden_gems_pause_resume_btn"),
                            ) {
                                Text(
                                    text = if (hiddenGemsSession.state == HiddenGemsState.PAUSED) "Resume" else "Pause",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazCyan,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = HiddenGemsArcadeEngine.exitToNormalDesktop(
                                        session = hiddenGemsSession,
                                        isStillEligible = userEnabledHiddenGems,
                                    )
                                    hiddenGemsSession = next
                                    selectedMood = QazMoodState.NEUTRAL
                                    HiddenGemsArcadeEngine.saveSession(context, next)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("hidden_gems_exit_btn"),
                            ) {
                                Text("Exit to Desktop", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                            }
                        }
                    }
                }
            }

            // ----------------------------------------------------------------
            // PHASE 9E: QAZ Bubble Ocarina (Touch-Only Default + Opt-In Breath)
            // ----------------------------------------------------------------
            Surface(
                color = QazTerminalBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase9_bubble_ocarina_card"),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "QAZ Bubble Ocarina Instrument",
                                style = MaterialTheme.typography.labelLarge,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = ocarinaState.statusBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("ocarina_status_banner"),
                            )
                        }
                        if (ocarinaState.micIndicatorVisible) {
                            Surface(
                                color = QazAmber.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, QazAmber),
                                modifier = Modifier.testTag("ocarina_mic_active_indicator"),
                            ) {
                                Text(
                                    text = "MIC ENV ONLY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onOpenOcarinaStudio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("ocarina_open_studio_btn"),
                    ) {
                        Text("Open Bubble Ocarina Studio (Vessel & Sequencer)")
                    }

                    // Timbre Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OcarinaTimbre.entries.forEach { timbre ->
                            val isSelected = ocarinaState.timbre == timbre
                            val accent = Color(timbre.accentHex)
                            Surface(
                                onClick = {
                                    ocarinaState = QazBubbleOcarinaEngine.selectTimbre(ocarinaState, timbre)
                                },
                                color = if (isSelected) accent.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSelected) accent else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .testTag("ocarina_timbre_${timbre.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = timbre.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Octave Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OcarinaOctave.entries.forEach { oct ->
                            val isSelected = ocarinaState.octave == oct
                            Surface(
                                onClick = {
                                    ocarinaState = QazBubbleOcarinaEngine.selectOctave(ocarinaState, oct)
                                },
                                color = if (isSelected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSelected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 40.dp)
                                    .testTag("ocarina_octave_${oct.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = oct.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // 6 Bubble Note Holes (Touch-Only Default)
                    val activePractice = QazBubbleOcarinaEngine.practiceMelodies[
                        ocarinaState.practicePhraseIndex.mod(QazBubbleOcarinaEngine.practiceMelodies.size)
                    ]
                    val practiceNotes = activePractice.second
                    val expectedPracticeNote = practiceNotes[practiceStepIndex.mod(practiceNotes.size)]

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QazBubbleOcarinaEngine.bubbleHoles.forEach { hole ->
                            val isPlaying = ocarinaState.activeHoleId == hole.holeId
                            val isPracticeTarget = hole.noteName.equals(expectedPracticeNote, ignoreCase = true)
                            val holeColor = Color(hole.colorHex)
                            Surface(
                                onClick = {
                                    val next = QazBubbleOcarinaEngine.triggerTouchNote(ocarinaState, hole.holeId)
                                    ocarinaState = next
                                    if (hole.noteName.equals(expectedPracticeNote, ignoreCase = true)) {
                                        practiceStepIndex = (practiceStepIndex + 1) % practiceNotes.size
                                    }
                                    val intensity = if (next.breathConfig.microphoneBreathEnabled) {
                                        next.currentBreathIntensity.coerceAtLeast(0.45f)
                                    } else {
                                        0.85f
                                    }
                                    onPlayOcarinaTone(next.activeFrequencyHz, intensity)
                                },
                                color = if (isPlaying) holeColor.copy(alpha = 0.30f) else QazSurface,
                                shape = CircleShape,
                                border = BorderStroke(
                                    width = if (isPlaying || isPracticeTarget) 2.dp else 1.dp,
                                    color = if (isPracticeTarget && !isPlaying) QazEmerald else holeColor,
                                ),
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("ocarina_bubble_${hole.holeId}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = hole.noteName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = holeColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    // Guided Practice Melody Sequence & Cue Trigger
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Practice Melody: ${activePractice.first} (${practiceStepIndex + 1}/${practiceNotes.size} · Next: $expectedPracticeNote) — ${practiceNotes.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = QazAmber,
                                modifier = Modifier.testTag("ocarina_practice_banner"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val nextIdx = (ocarinaState.practicePhraseIndex + 1) % QazBubbleOcarinaEngine.practiceMelodies.size
                                        ocarinaState = ocarinaState.copy(practicePhraseIndex = nextIdx)
                                        practiceStepIndex = 0
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("ocarina_practice_cycle_btn"),
                                ) {
                                    Text("Switch Melody", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cueHole = QazBubbleOcarinaEngine.bubbleHoles.firstOrNull {
                                            it.noteName.equals(expectedPracticeNote, ignoreCase = true)
                                        } ?: QazBubbleOcarinaEngine.bubbleHoles.first()
                                        val next = QazBubbleOcarinaEngine.triggerTouchNote(ocarinaState, cueHole.holeId)
                                        ocarinaState = next
                                        practiceStepIndex = (practiceStepIndex + 1) % practiceNotes.size
                                        onPlayOcarinaTone(next.activeFrequencyHz, 0.85f)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("ocarina_practice_demo_btn"),
                                ) {
                                    Text("Play Next Cue ($expectedPracticeNote)", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                                }
                            }
                        }
                    }

                    if (ocarinaState.performedNotesHistory.isNotEmpty()) {
                        Text(
                            text = "Melody Stream: ${ocarinaState.performedNotesHistory.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazEmerald,
                            modifier = Modifier.testTag("ocarina_melody_history"),
                        )
                    }

                    // Opt-In Microphone Breath Control (Off by Default, Local Envelope Only)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Opt-In Microphone Breath Intensity (Off by Default)",
                                style = MaterialTheme.typography.labelMedium,
                                color = QazAmber,
                            )
                            Text(
                                text = "Computes short-lived amplitude envelope in RAM only. 0 raw audio files persisted (${ocarinaState.rawAudioFilesPersistedCount}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = ocarinaState.breathConfig.microphoneBreathEnabled,
                            onCheckedChange = { optIn ->
                                ocarinaState = QazBubbleOcarinaEngine.setMicrophoneBreathControl(
                                    state = ocarinaState,
                                    userOptIn = optIn,
                                    permissionGranted = optIn,
                                )
                            },
                            modifier = Modifier.testTag("ocarina_breath_opt_in_switch"),
                        )
                    }

                    if (ocarinaState.breathConfig.microphoneBreathEnabled) {
                        LinearProgressIndicator(
                            progress = { ocarinaState.currentBreathIntensity.coerceIn(0f, 1f) },
                            color = QazAmber,
                            trackColor = QazSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .testTag("ocarina_breath_envelope_bar"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Slider(
                                value = simulatedBreathLevel,
                                onValueChange = { level ->
                                    simulatedBreathLevel = level
                                    val amplitude = (level * 22_000f).toInt().coerceIn(0, 28_000).toShort()
                                    val ramSamples = ShortArray(128) { amplitude }
                                    val env = QazBubbleOcarinaEngine.computeInMemoryBreathEnvelope(
                                        pcmBuffer = ramSamples,
                                        config = ocarinaState.breathConfig,
                                        previousIntensity = ocarinaState.currentBreathIntensity,
                                    )
                                    ocarinaState = ocarinaState.copy(currentBreathIntensity = env)
                                },
                                valueRange = 0.05f..1.0f,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ocarina_breath_test_slider"),
                            )
                            OutlinedButton(
                                onClick = {
                                    val amplitude = (simulatedBreathLevel * 22_000f).toInt().coerceIn(800, 28_000).toShort()
                                    val ramSamples = ShortArray(128) { amplitude }
                                    val env = QazBubbleOcarinaEngine.computeInMemoryBreathEnvelope(
                                        pcmBuffer = ramSamples,
                                        config = ocarinaState.breathConfig,
                                        previousIntensity = ocarinaState.currentBreathIntensity,
                                    )
                                    val next = ocarinaState.copy(currentBreathIntensity = env)
                                    ocarinaState = next
                                    val freq = next.activeFrequencyHz.takeIf { it > 60f } ?: 523.25f
                                    onPlayOcarinaTone(freq, env.coerceAtLeast(0.35f))
                                },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("ocarina_breath_test_btn"),
                            ) {
                                Text("Pulse Breath", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                            }
                        }
                    }
                }
            }

            // ----------------------------------------------------------------
            // PHASE 9 RESERVE ADDITIONS: Scene Profiles & GEM Ledger
            // ----------------------------------------------------------------
            Surface(
                color = QazTerminalBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase9_reserve_additions_card"),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Workspace Scene Profiles & Offline GEM Ledger",
                        style = MaterialTheme.typography.labelLarge,
                        color = QazEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        QazWorkspaceSceneProfile.entries.forEach { scene ->
                            val isSelected = selectedSceneProfile == scene
                            Surface(
                                onClick = {
                                    selectedSceneProfile = scene
                                    onApplySceneProfile(scene)
                                },
                                color = if (isSelected) QazEmerald.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSelected) QazEmerald else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .testTag("phase9_scene_${scene.id}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = scene.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    val unlockedCount = achievements.count { it.unlocked }
                    Text(
                        text = "Offline GEM Ledger: $unlockedCount/${achievements.size} milestones unlocked (${achievements.filter { it.unlocked }.joinToString { it.title }})",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                        modifier = Modifier.testTag("phase9_gem_ledger_summary"),
                    )

                    Text(
                        text = "Desktop Arrangement Assistant (Non-Destructive Preview + Undo)",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazAmber,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = { arrangePreviewVisible = !arrangePreviewVisible },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("phase9_arrange_preview_btn"),
                        ) {
                            Text(
                                text = if (arrangePreviewVisible) "Hide Clusters" else "Preview Clusters",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCyan,
                            )
                        }
                        Button(
                            onClick = {
                                arrangePreviewVisible = true
                                localArrangementApplied = true
                                onApplySmartArrangement()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("phase9_arrange_apply_btn"),
                        ) {
                            Text("Apply Tidy", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                localArrangementApplied = false
                                onUndoSmartArrangement()
                            },
                            enabled = canUndoDesktopArrangement || localArrangementApplied,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("phase9_arrange_undo_btn"),
                        ) {
                            Text("Undo", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                        }
                    }
                    if (arrangePreviewVisible) {
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phase9_arrange_preview_box"),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = arrangementProposal.summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazAmber,
                                )
                                arrangementProposal.groupedByCategory.forEach { (cluster, titles) ->
                                    Text(
                                        text = "$cluster (${titles.size}): ${titles.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = QazEmerald,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ----------------------------------------------------------------
            // PHASE 9F: QAZ 4K Icon Atlas Pack (7 Atlases · 190 Entries · 5 Families)
            // ----------------------------------------------------------------
            SettingsQazIconAtlasPackExplorerCard(
                isHiddenGemsGameplayActive = QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb(hiddenGemsSession.state),
                reducedMotionEnabled = reducedMotionEnabled,
                onSyncCoreMood = { mood ->
                    selectedMood = mood
                    onSelectMood(mood)
                },
            )
        }
    }
}

/**
 * Drawn/vector emblem mood avatar for all 25 expressions in Atlas 04 (`04_QAZ_MASCOT_EXPRESSIONS_25.png`).
 * Renders vector eyes, wink curves, cheek blush ovals, brow slant, and aura emblems — never text emoticons.
 */
@Composable
fun QazAtlasDrawnMoodEmblemAvatar(
    expressionName: String,
    mascotStyleName: String,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val emblemSpec = remember(expressionName) {
        com.example.qaz.modular.QazIconAtlasPackCoordinator.drawnMoodEmblemSpecFor(expressionName)
    }
    val auraColor = Color(emblemSpec.auraColorHex)

    Surface(
        color = QazTerminalBg,
        shape = CircleShape,
        border = BorderStroke(2.dp, auraColor),
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "QAZ Drawn Mood Emblem: $expressionName with $mascotStyleName mascot style"
            }
            .testTag("qaz_atlas_drawn_mood_emblem"),
    ) {
        Canvas(modifier = Modifier.padding(6.dp)) {
            val w = this.size.width
            val h = this.size.height
            val leftEye = Offset(w * 0.32f, h * 0.40f)
            val rightEye = Offset(w * 0.68f, h * 0.40f)
            val eyeRadius = w * 0.09f

            // Outer emblem aura ring
            drawCircle(
                color = auraColor.copy(alpha = 0.20f),
                radius = w * 0.48f,
                center = Offset(w * 0.5f, h * 0.5f),
            )

            // Cheek blush ovals when active (Blush, Shy, Flustered, Love, Happy, Wink)
            if (emblemSpec.cheekBlushIntensity > 0f) {
                val blushColor = QazCoral.copy(alpha = (emblemSpec.cheekBlushIntensity * 0.55f).coerceIn(0.15f, 0.65f))
                drawCircle(blushColor, radius = eyeRadius * 0.95f, center = Offset(w * 0.24f, h * 0.55f))
                drawCircle(blushColor, radius = eyeRadius * 0.95f, center = Offset(w * 0.76f, h * 0.55f))
            }

            // Left Eye & Right Eye (supports explicit drawn wink arc)
            if (emblemSpec.rightEyeWinkClosed) {
                drawCircle(auraColor, radius = eyeRadius, center = leftEye)
                drawArc(
                    color = auraColor,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(rightEye.x - eyeRadius, rightEye.y - eyeRadius),
                    size = Size(eyeRadius * 2, eyeRadius * 2),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            } else {
                when (emblemSpec.eyeStyle) {
                    QazGraphicalEyeStyle.CALM_ORBS -> {
                        drawCircle(auraColor, radius = eyeRadius, center = leftEye)
                        drawCircle(auraColor, radius = eyeRadius, center = rightEye)
                    }
                    QazGraphicalEyeStyle.CRESCENT_ARC -> {
                        listOf(leftEye, rightEye).forEach { c ->
                            drawArc(
                                color = auraColor,
                                startAngle = 200f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(c.x - eyeRadius, c.y - eyeRadius),
                                size = Size(eyeRadius * 2, eyeRadius * 2),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                    QazGraphicalEyeStyle.STAR_SPARK, QazGraphicalEyeStyle.NOVA_GLEAM -> {
                        listOf(leftEye, rightEye).forEach { c ->
                            drawLine(auraColor, Offset(c.x - eyeRadius, c.y), Offset(c.x + eyeRadius, c.y), strokeWidth = 2.5.dp.toPx())
                            drawLine(auraColor, Offset(c.x, c.y - eyeRadius), Offset(c.x, c.y + eyeRadius), strokeWidth = 2.5.dp.toPx())
                        }
                    }
                    QazGraphicalEyeStyle.WIDE_RING -> {
                        drawCircle(auraColor, radius = eyeRadius * 1.15f, center = leftEye, style = Stroke(width = 2.5.dp.toPx()))
                        drawCircle(auraColor, radius = eyeRadius * 1.15f, center = rightEye, style = Stroke(width = 2.5.dp.toPx()))
                    }
                    QazGraphicalEyeStyle.FOCUSED_SLANT -> {
                        drawCircle(auraColor, radius = eyeRadius * 0.85f, center = leftEye)
                        drawCircle(auraColor, radius = eyeRadius * 0.85f, center = rightEye)
                        drawLine(auraColor, Offset(leftEye.x - eyeRadius, leftEye.y - eyeRadius), Offset(leftEye.x + eyeRadius, leftEye.y - eyeRadius * 0.25f), strokeWidth = 2.5.dp.toPx())
                        drawLine(auraColor, Offset(rightEye.x - eyeRadius, rightEye.y - eyeRadius * 0.25f), Offset(rightEye.x + eyeRadius, rightEye.y - eyeRadius), strokeWidth = 2.5.dp.toPx())
                    }
                    QazGraphicalEyeStyle.SOFT_DROOP -> {
                        listOf(leftEye, rightEye).forEach { c ->
                            drawArc(
                                color = auraColor,
                                startAngle = 20f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(c.x - eyeRadius, c.y - eyeRadius),
                                size = Size(eyeRadius * 2, eyeRadius * 2),
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                    QazGraphicalEyeStyle.AEGIS_VISOR -> {
                        drawLine(
                            color = auraColor,
                            start = Offset(w * 0.22f, h * 0.40f),
                            end = Offset(w * 0.78f, h * 0.40f),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // Drawn Mouth
            val mouthTopLeft = Offset(w * 0.34f, h * 0.56f)
            val mouthSize = Size(w * 0.32f, h * 0.20f)
            when (emblemSpec.mouthStyle) {
                QazGraphicalMouthStyle.GENTLE_CURVE,
                QazGraphicalMouthStyle.BRIGHT_SMILE,
                QazGraphicalMouthStyle.OPEN_CHEER,
                QazGraphicalMouthStyle.VICTORY_GRIN -> {
                    drawArc(
                        color = auraColor,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = emblemSpec.mouthStyle == QazGraphicalMouthStyle.OPEN_CHEER,
                        topLeft = mouthTopLeft,
                        size = mouthSize,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                QazGraphicalMouthStyle.ROUND_O -> {
                    drawCircle(
                        color = auraColor,
                        radius = w * 0.08f,
                        center = Offset(w * 0.5f, h * 0.68f),
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
                QazGraphicalMouthStyle.TIGHT_WAVE,
                QazGraphicalMouthStyle.GUARD_LINE -> {
                    drawLine(
                        color = auraColor,
                        start = Offset(w * 0.35f, h * 0.68f),
                        end = Offset(w * 0.65f, h * 0.68f),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                QazGraphicalMouthStyle.LOW_ARC -> {
                    drawArc(
                        color = auraColor,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.34f, h * 0.64f),
                        size = mouthSize,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

/**
 * Renders the live cropped circular bubble sprite from one of the 7 bundled 3840x1600 PNG atlas sheets,
 * stripping the red guide rim and excluding the bottom typeset label (`Q17.007` bounded LRU cache).
 */
@Composable
fun QazAtlasCroppedSpriteAvatar(
    entry: com.example.qaz.modular.QazAtlasIconEntry?,
    borderColor: Color = QazCyan,
    size: Dp = 52.dp,
    stripRedGuideRim: Boolean = true,
    testTagId: String = "qaz_atlas_cropped_sprite",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val croppedBitmap = remember(entry?.assetId, stripRedGuideRim) {
        entry?.let {
            com.example.qaz.modular.QazIconAtlasPackCoordinator.decodeCroppedIconBitmap(
                context = context,
                entry = it,
                outputSizePx = 128,
                stripRedGuideRim = stripRedGuideRim,
            )
        }
    }

    Surface(
        color = QazTerminalBg,
        shape = CircleShape,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = entry?.let {
                    "QAZ Cropped Atlas Sprite: ${it.displayName} (${it.assetId})"
                } ?: "QAZ Atlas Sprite Placeholder"
            }
            .testTag(testTagId),
    ) {
        if (croppedBitmap != null) {
            Image(
                bitmap = croppedBitmap.asImageBitmap(),
                contentDescription = entry?.displayName ?: "Cropped Atlas Sprite",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(2.dp)
                    .clip(CircleShape),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = entry?.displayName?.take(2)?.uppercase() ?: "QZ",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = borderColor,
                )
            }
        }
    }
}

/**
 * Interactive 7-Atlas / 190-Entry QAZ Icon Atlas Explorer Card enforcing:
 * - Orthogonal `Mascot Style` (Atlas 05) vs `Runtime Mood Expression` (Atlas 04).
 * - Bubble Ship Transformation selection (Atlas 06).
 * - Hidden GEMS gameplay-only Combat FX controls (Atlas 07) with flash intensity limit, mute, and haptics.
 */
@Composable
fun SettingsQazIconAtlasPackExplorerCard(
    isHiddenGemsGameplayActive: Boolean,
    reducedMotionEnabled: Boolean,
    onSyncCoreMood: (QazMoodState) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        com.example.qaz.modular.QazIconAtlasPackCoordinator.syncPersistedAppearanceAndMood(context)
    }
    val catalogPair = remember {
        runCatching {
            com.example.qaz.modular.QazIconAtlasPackCoordinator.getOrLoadAtlasCatalog(context)
        }.getOrElse { emptyList<com.example.qaz.modular.QazAtlasSheetSpec>() to emptyList() }
    }
    val allEntries = catalogPair.second
    val styleEntries = remember(allEntries) {
        allEntries.filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.MASCOT_STYLE_APPEARANCE }
    }
    val moodEntries = remember(allEntries) {
        allEntries.filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.MASCOT_EXPRESSION_MOOD }
    }
    val shipEntries = remember(allEntries) {
        allEntries.filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.BUBBLE_SHIP_TRANSFORMATION }
    }
    val fxEntries = remember(allEntries) {
        allEntries.filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.ARCADE_COMBAT_FX }
    }

    val appearanceAndMood by com.example.qaz.modular.QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.collectAsState()
    var combatFxFlashLimit by rememberSaveable { mutableFloatStateOf(0.70f) }
    var combatFxMuted by rememberSaveable { mutableStateOf(false) }
    var combatFxHaptics by rememberSaveable { mutableStateOf(true) }
    var auditReportText by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedStyleEntry = remember(styleEntries, appearanceAndMood.selectedMascotStyleAssetId) {
        styleEntries.firstOrNull { it.assetId == appearanceAndMood.selectedMascotStyleAssetId } ?: styleEntries.firstOrNull()
    }
    val selectedMoodEntry = remember(moodEntries, appearanceAndMood.activeMoodExpressionAssetId) {
        moodEntries.firstOrNull { it.assetId == appearanceAndMood.activeMoodExpressionAssetId } ?: moodEntries.firstOrNull()
    }
    val selectedShipEntry = remember(shipEntries, appearanceAndMood.selectedBubbleShipAssetId) {
        shipEntries.firstOrNull { it.assetId == appearanceAndMood.selectedBubbleShipAssetId } ?: shipEntries.firstOrNull()
    }
    val selectedFxEntry = remember(fxEntries, appearanceAndMood.activeCombatFxAssetId) {
        fxEntries.firstOrNull { it.assetId == appearanceAndMood.activeCombatFxAssetId } ?: fxEntries.firstOrNull()
    }

    val fxConfig = remember(isHiddenGemsGameplayActive, reducedMotionEnabled, combatFxFlashLimit, combatFxMuted, combatFxHaptics) {
        com.example.qaz.modular.QazCombatFxDisplayConfig(
            isHiddenGemsGameplayActive = isHiddenGemsGameplayActive,
            reducedMotionEnabled = reducedMotionEnabled,
            flashIntensityLimit = combatFxFlashLimit,
            soundMuted = combatFxMuted,
            hapticsEnabled = combatFxHaptics,
        )
    }

    Surface(
        color = QazTerminalBg.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("phase9_icon_atlas_pack_card"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "QAZ 4K Icon Atlas Pack (7 Sheets · ${allEntries.size} Entries · 5 Families)",
                        style = MaterialTheme.typography.labelLarge,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Style: ${appearanceAndMood.selectedMascotStyleName} · Mood: ${appearanceAndMood.activeMoodExpressionName} · Ship: ${appearanceAndMood.selectedBubbleShipName} · 0 APK badges",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazEmerald,
                        modifier = Modifier.testTag("atlas_orthogonal_state_summary"),
                    )
                }
                QazAtlasDrawnMoodEmblemAvatar(
                    expressionName = appearanceAndMood.activeMoodExpressionName,
                    mascotStyleName = appearanceAndMood.selectedMascotStyleName,
                    size = 52.dp,
                )
            }

            // Live Cropped 4K Atlas Bubble Sprites (Red Guide Rim Stripped + Bottom Text Label Excluded)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("atlas_live_cropped_sprites_row"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QazAtlasCroppedSpriteAvatar(
                    entry = selectedStyleEntry,
                    borderColor = QazMagenta,
                    size = 48.dp,
                    testTagId = "atlas_cropped_style_sprite",
                )
                QazAtlasCroppedSpriteAvatar(
                    entry = selectedMoodEntry,
                    borderColor = QazCyan,
                    size = 48.dp,
                    testTagId = "atlas_cropped_mood_sprite",
                )
                QazAtlasCroppedSpriteAvatar(
                    entry = selectedShipEntry,
                    borderColor = QazAmber,
                    size = 48.dp,
                    testTagId = "atlas_cropped_ship_sprite",
                )
                QazAtlasCroppedSpriteAvatar(
                    entry = selectedFxEntry,
                    borderColor = QazEmerald,
                    size = 48.dp,
                    testTagId = "atlas_cropped_fx_sprite",
                )
                Text(
                    text = "Live 4K Region Crop\n(Red rim stripped · 0 labels)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Family 3 (Atlas 05): User-Selected Mascot Style Variants (25 styles)
            Text(
                text = "Atlas 05 · Mascot Style Appearance (${styleEntries.size} selectable styles — never overwritten by mood)",
                style = MaterialTheme.typography.labelSmall,
                color = QazMagenta,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                styleEntries.forEach { entry ->
                    val isSelected = appearanceAndMood.selectedMascotStyleAssetId == entry.assetId
                    Surface(
                        onClick = {
                            com.example.qaz.modular.QazIconAtlasPackCoordinator.setGlobalMascotStyle(
                                context = context,
                                styleAssetId = entry.assetId,
                                styleName = entry.displayName,
                            )
                        },
                        color = if (isSelected) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) QazMagenta else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 38.dp)
                            .testTag("atlas_style_chip_${entry.index}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = "#${entry.index} ${entry.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Family 2 (Atlas 04): Runtime Drawn Mood Expressions (25 expressions)
            Text(
                text = "Atlas 04 · Drawn Mascot Expressions (${moodEntries.size} runtime moods — drawn vector emblem HUD)",
                style = MaterialTheme.typography.labelSmall,
                color = QazCyan,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                moodEntries.forEach { entry ->
                    val isSelected = appearanceAndMood.activeMoodExpressionAssetId == entry.assetId
                    Surface(
                        onClick = {
                            val next = com.example.qaz.modular.QazIconAtlasPackCoordinator.setGlobalRuntimeMood(
                                context = context,
                                moodAssetId = entry.assetId,
                                moodExpressionName = entry.displayName,
                            )
                            onSyncCoreMood(next.mappedCoreMoodState)
                        },
                        color = if (isSelected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) QazCyan else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 38.dp)
                            .testTag("atlas_mood_chip_${entry.index}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) QazCyan else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Family 4 (Atlas 06): Bubble Ship Transformations (20 forms)
            Text(
                text = "Atlas 06 · Bubble Ship Transformations (${shipEntries.size} ship forms)",
                style = MaterialTheme.typography.labelSmall,
                color = QazAmber,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                shipEntries.forEach { entry ->
                    val isSelected = appearanceAndMood.selectedBubbleShipAssetId == entry.assetId
                    Surface(
                        onClick = {
                            com.example.qaz.modular.QazIconAtlasPackCoordinator.setGlobalBubbleShipForm(
                                context = context,
                                shipAssetId = entry.assetId,
                                shipName = entry.displayName,
                            )
                        },
                        color = if (isSelected) QazAmber.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) QazAmber else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 38.dp)
                            .testTag("atlas_ship_chip_${entry.index}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) QazAmber else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Family 5 (Atlas 07): Combat FX (Gameplay-Only + Flash Intensity Limit / Mute / Haptics)
            Text(
                text = "Atlas 07 · Arcade Combat FX (${fxEntries.size} effects · Active only in Hidden GEMS: ${if (fxConfig.shouldRenderCombatFx) "LIVE" else "STANDBY"} · Flash: ${(fxConfig.effectiveFlashIntensity * 100).toInt()}%)",
                style = MaterialTheme.typography.labelSmall,
                color = QazEmerald,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                fxEntries.forEach { entry ->
                    val isSelected = appearanceAndMood.activeCombatFxAssetId == entry.assetId
                    Surface(
                        onClick = {
                            com.example.qaz.modular.QazIconAtlasPackCoordinator.setGlobalCombatFx(
                                context = context,
                                fxAssetId = entry.assetId,
                                fxName = entry.displayName,
                            )
                        },
                        color = if (isSelected) QazEmerald.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) QazEmerald else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 38.dp)
                            .testTag("atlas_fx_chip_${entry.index}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "FX Flash Limit",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = combatFxFlashLimit,
                    onValueChange = { combatFxFlashLimit = it.coerceIn(0f, 1f) },
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("atlas_fx_flash_limit_slider"),
                )
                OutlinedButton(
                    onClick = { combatFxMuted = !combatFxMuted },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("atlas_fx_mute_toggle_btn"),
                ) {
                    Text(
                        text = if (combatFxMuted) "FX Muted" else "FX Sound ON",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (combatFxMuted) QazAmber else QazEmerald,
                    )
                }
                OutlinedButton(
                    onClick = { combatFxHaptics = !combatFxHaptics },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("atlas_fx_haptics_toggle_btn"),
                ) {
                    Text(
                        text = if (combatFxHaptics) "Haptics ON" else "Haptics OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (combatFxHaptics) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = {
                    auditReportText = com.example.qaz.modular.QazIconAtlasPackCoordinator.formatAtlasPackSummaryReport(
                        context = context,
                        appearanceState = appearanceAndMood,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("atlas_verify_manifest_btn"),
            ) {
                Text("Verify 7-Sheet / 190-Entry Atlas Manifest & Crop Rules", style = MaterialTheme.typography.labelSmall)
            }

            auditReportText?.let { report ->
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("atlas_verification_report_box"),
                ) {
                    Text(
                        text = report,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazEmerald,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

