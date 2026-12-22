package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.companion.GameOnlyAppPlanet
import com.example.qaz.companion.GemAlienEntity
import com.example.qaz.companion.GemAlienType
import com.example.qaz.companion.HiddenGemsArcadeEngine
import com.example.qaz.companion.HiddenGemsSession
import com.example.qaz.companion.HiddenGemsState
import com.example.qaz.companion.OcarinaOctave
import com.example.qaz.companion.QazBubbleOcarinaEngine
import com.example.qaz.companion.QazBubbleOcarinaState
import com.example.qaz.companion.QazMoodState
import com.example.qaz.model.QazIconPackId
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Full-screen live Desktop Overlay for Hidden GEMS Shuttle Mode & Bubble Ocarina (Phase 9B/9C/9E).
 * Launched via 4-tap QAZ Companion Orb gesture on desktop, `qaz-gems` terminal command, or Settings.
 * Uses strictly decorative `GameOnlyAppPlanet` copies and never mutates live `DesktopAppEntity` rows.
 */
@Composable
fun QazHiddenGemsLiveOverlay(
    decorativeShortcutLabels: List<String>,
    reducedMotion: Boolean,
    audioEnabled: Boolean,
    onExitToDesktop: () -> Unit,
    onPlayOcarinaTone: (frequencyHz: Float, breathIntensity: Float) -> Unit = { _, _ -> },
    onMoodChanged: (QazMoodState?) -> Unit = {},
    onRescuedCountChanged: (Int) -> Unit = {},
    activeIconPack: QazIconPackId = QazIconPackId.NEBULA_GLASS_MEDALLION,
    onOpenOcarinaStudio: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        com.example.qaz.modular.QazIconAtlasPackCoordinator.syncPersistedAppearanceAndMood(context)
    }
    val atlasAppearance by com.example.qaz.modular.QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.collectAsState()
    val allAtlasEntries = remember {
        runCatching {
            com.example.qaz.modular.QazIconAtlasPackCoordinator.getOrLoadAtlasCatalog(context).second
        }.getOrDefault(emptyList())
    }
    val shipEntries = remember(allAtlasEntries) {
        allAtlasEntries.filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.BUBBLE_SHIP_TRANSFORMATION }
    }
    val selectedShipEntry = remember(allAtlasEntries, atlasAppearance.selectedBubbleShipAssetId) {
        allAtlasEntries.firstOrNull { it.assetId == atlasAppearance.selectedBubbleShipAssetId }
    }
    val selectedStyleEntry = remember(allAtlasEntries, atlasAppearance.selectedMascotStyleAssetId) {
        allAtlasEntries.firstOrNull { it.assetId == atlasAppearance.selectedMascotStyleAssetId }
    }
    val activeFxEntry = remember(allAtlasEntries, atlasAppearance.activeCombatFxAssetId) {
        allAtlasEntries.firstOrNull { it.assetId == atlasAppearance.activeCombatFxAssetId }
    }
    val resolvedLabels = remember(decorativeShortcutLabels) {
        decorativeShortcutLabels.ifEmpty {
            listOf("Terminal", "DualFiles", "QAZ Companion", "SkullGems", "Vim IDE", "AI Foundry")
        }
    }
    var session by remember {
        val loaded = HiddenGemsArcadeEngine.loadSession(context) ?: HiddenGemsSession(state = HiddenGemsState.AVAILABLE)
        val launched = when (loaded.state) {
            HiddenGemsState.SHUTTLE_ACTIVE,
            HiddenGemsState.RESCUE_MISSION,
            HiddenGemsState.HOME_BASE -> loaded
            else -> HiddenGemsArcadeEngine.launchWorkspace(
                currentSession = loaded,
                decorativeLabels = resolvedLabels,
                reducedMotion = reducedMotion,
                soundEnabled = audioEnabled,
            )
        }
        mutableStateOf(launched)
    }
    var ocarinaState by remember { mutableStateOf(QazBubbleOcarinaState()) }
    var pulseFlashToken by remember { mutableIntStateOf(0) }

    val canAct = session.state == HiddenGemsState.SHUTTLE_ACTIVE || session.state == HiddenGemsState.RESCUE_MISSION

    fun commitSession(next: HiddenGemsSession, playCueHz: Float? = null) {
        session = next
        onMoodChanged(next.activeMood)
        onRescuedCountChanged(next.planets.sumOf { it.rescuedCount })
        HiddenGemsArcadeEngine.saveSession(context, next)
        if (audioEnabled && playCueHz != null) {
            onPlayOcarinaTone(playCueHz, 0.72f)
        }
    }

    BackHandler(onBack = {
        val exited = HiddenGemsArcadeEngine.exitToNormalDesktop(session, isStillEligible = true)
        HiddenGemsArcadeEngine.saveSession(context, exited)
        onMoodChanged(null)
        onExitToDesktop()
    })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xEE050812))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("qaz_hidden_gems_live_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = QazTerminalBg,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, Color(activeIconPack.primaryStrokeHex).copy(alpha = 0.85f)),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header with Title, Active Icon Pack Pill, Score Chip & Mood Orb
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Hidden GEMS · QAZ Shuttle Arcade",
                            style = MaterialTheme.typography.titleMedium,
                            color = QazAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Isolated Virtual Sector · ${activeIconPack.title} · Decorative Planets Only",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = QazEmerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.7f)),
                            ) {
                                Text(
                                    text = "Wave ${session.wave}/3",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = QazEmerald,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            Surface(
                                color = QazAmber.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.7f)),
                            ) {
                                Text(
                                    text = "Score ${session.score}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = QazAmber,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            if (session.shieldActive) {
                                Surface(
                                    color = QazCyan.copy(alpha = 0.20f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, QazCyan),
                                ) {
                                    Text(
                                        text = "AEGIS ARMED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = QazCyan,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        QazAtlasDrawnMoodEmblemAvatar(
                            expressionName = atlasAppearance.activeMoodExpressionName,
                            mascotStyleName = atlasAppearance.selectedMascotStyleName,
                            size = 46.dp,
                        )
                        QazGraphicalMoodOrbAvatar(
                            mood = session.activeMood,
                            hiddenGemsSession = session,
                            size = 54.dp,
                        )
                    }
                }

                // Live 4K Atlas Bubble Ship Hangar (Atlas 06) + Mascot Style (Atlas 05) + Combat FX (Atlas 07)
                Surface(
                    color = QazSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_hidden_gems_atlas_hangar_bar"),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            QazAtlasCroppedSpriteAvatar(
                                entry = selectedShipEntry,
                                borderColor = QazAmber,
                                size = 44.dp,
                                testTagId = "live_hidden_gems_ship_sprite",
                            )
                            QazAtlasCroppedSpriteAvatar(
                                entry = selectedStyleEntry,
                                borderColor = QazMagenta,
                                size = 44.dp,
                                testTagId = "live_hidden_gems_style_sprite",
                            )
                            QazAtlasCroppedSpriteAvatar(
                                entry = activeFxEntry,
                                borderColor = QazEmerald,
                                size = 44.dp,
                                testTagId = "live_hidden_gems_fx_sprite",
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ship: ${atlasAppearance.selectedBubbleShipName} · Pilot: ${atlasAppearance.selectedMascotStyleName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazAmber,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "FX: ${atlasAppearance.activeCombatFxName} · Mood: ${atlasAppearance.activeMoodExpressionName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = QazEmerald,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            shipEntries.forEach { ship ->
                                val selected = ship.assetId == atlasAppearance.selectedBubbleShipAssetId
                                Surface(
                                    onClick = {
                                        com.example.qaz.modular.QazIconAtlasPackCoordinator.setGlobalBubbleShipForm(
                                            context = context,
                                            shipAssetId = ship.assetId,
                                            shipName = ship.displayName,
                                        )
                                    },
                                    color = if (selected) QazAmber.copy(alpha = 0.22f) else QazTerminalBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (selected) QazAmber else QazBorder),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 34.dp)
                                        .testTag("live_hidden_gems_ship_chip_${ship.index}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                        Text(
                                            text = ship.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) QazAmber else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Telemetry Readout + HP / SP / Overdrive Nova Progress Bars
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_hidden_gems_vitals_bars"),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "[${session.state.badgeLabel}] Wave ${session.wave}/3 · Score ${session.score} · HP ${session.hp}/${session.maxHp} · SP ${session.sp}/${session.maxSp} · Nova ${session.overdriveCharge}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazEmerald,
                        modifier = Modifier.testTag("live_hidden_gems_hud"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Shuttle HP", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                            LinearProgressIndicator(
                                progress = { (session.hp.toFloat() / session.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = if (session.hp < 35) QazCoral else QazEmerald,
                                trackColor = QazSurface,
                                gapSize = 0.dp,
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Shield SP", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                            LinearProgressIndicator(
                                progress = { (session.sp.toFloat() / session.maxSp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = QazCyan,
                                trackColor = QazSurface,
                                gapSize = 0.dp,
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Nova", style = MaterialTheme.typography.labelSmall, color = QazMagenta)
                            LinearProgressIndicator(
                                progress = { (session.overdriveCharge / 100f).coerceIn(0f, 1f) },
                                color = QazMagenta,
                                trackColor = QazSurface,
                                gapSize = 0.dp,
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                            )
                        }
                    }
                    Text(
                        text = session.statusBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = QazCyan,
                    )
                }

                // Graphical Interactive Space Sector Arena Canvas
                HiddenGemsSectorCanvas(
                    session = session,
                    activeIconPack = activeIconPack,
                    reducedMotion = reducedMotion,
                    pulseFlashToken = pulseFlashToken,
                    onTapPlanet = { planetId ->
                        commitSession(HiddenGemsArcadeEngine.selectTargetPlanet(session, planetId))
                    },
                    onTapAlien = { alienId ->
                        commitSession(HiddenGemsArcadeEngine.selectTargetAlien(session, alienId))
                    },
                )

                // Home Base Dock Card OR Victory Celebration Card
                if (session.state == HiddenGemsState.HOME_BASE) {
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, QazCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_hidden_gems_homebase_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "QAZ Shuttle Home Base · Pre-Sortie Briefing",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${session.planets.size} decorative App Planets loaded into orbital protection. Real shortcuts stay untouched.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    commitSession(
                                        HiddenGemsArcadeEngine.beginSortieFromHomeBase(session),
                                        playCueHz = 783.99f,
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("live_hidden_gems_start_sortie_btn"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Launch Shuttle Sortie (Wave 1)")
                            }
                        }
                    }
                } else if (session.state == HiddenGemsState.COMPLETE) {
                    Surface(
                        color = QazEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, QazEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_hidden_gems_victory_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "SECTOR VICTORY · CROWN BOSS CLEARED",
                                style = MaterialTheme.typography.titleSmall,
                                color = QazEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            val rescuedCount = session.planets.sumOf { it.rescuedCount }
                            Text(
                                text = "Final Score: ${session.score} · Planets Rescued: $rescuedCount · Defeated Hostiles: ${session.totalDefeatedAliens} · Live desktop shortcuts 100% untouched.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Button(
                                onClick = {
                                    val restarted = HiddenGemsArcadeEngine.restartMission(session, resolvedLabels)
                                    commitSession(restarted, playCueHz = 880f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("live_hidden_gems_replay_btn"),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play New Sortie")
                            }
                        }
                    }
                }

                // Focusable Active Hostiles Selector Strip
                if (session.aliens.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        session.aliens.forEachIndexed { idx, alien ->
                            val isSelected = alien.alienId == session.selectedAlienId || (session.selectedAlienId == null && idx == 0)
                            val isBoss = alien.type == GemAlienType.CROWN_JELLYFISH_BOSS
                            val alienColor = Color(alien.type.primaryColorHex)
                            Surface(
                                onClick = { commitSession(HiddenGemsArcadeEngine.selectTargetAlien(session, alien.alienId)) },
                                color = if (isSelected) alienColor.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) alienColor else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("live_alien_target_${alien.alienId}"),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "${if (isBoss) "BOSS · " else ""}${alien.type.displayTitle}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = alienColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${alien.hp}/${alien.maxHp} HP${if (isSelected) " · LOCKED" else ""}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Decorative App Planet Sector Strip (Tappable target chips)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    session.planets.forEach { planet ->
                        val isSelected = planet.gameObjectId == session.selectedPlanetId
                        val pColor = if (planet.captured) QazCoral else Color(planet.accentColorHex)
                        Surface(
                            onClick = { commitSession(HiddenGemsArcadeEngine.selectTargetPlanet(session, planet.gameObjectId)) },
                            color = if (planet.captured) QazCoral.copy(alpha = 0.22f) else if (isSelected) pColor.copy(alpha = 0.16f) else QazSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, pColor),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("live_planet_target_${planet.gameObjectId}"),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = planet.displayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (planet.captured) "CAPTURED (5/5)" else "Shield: ${5 - planet.captureHits}/5 · Rescued: ${planet.rescuedCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (planet.captured) QazCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Tactical Action Row 1: Fire Pulse & Aegis Shield
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            pulseFlashToken += 1
                            val next = HiddenGemsArcadeEngine.fireShuttlePulse(session)
                            val cue = if (next.state == HiddenGemsState.COMPLETE) 1046.5f else 659.25f
                            com.example.qaz.modular.QazIconAtlasPackCoordinator.applyGameplayEventToMoodAndFx(
                                context = context,
                                eventKind = if (next.state == HiddenGemsState.COMPLETE) "victory" else "fire_pulse",
                            )
                            commitSession(next, playCueHz = cue)
                        },
                        enabled = canAct,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("live_hidden_gems_fire_btn"),
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Fire Pulse")
                    }
                    OutlinedButton(
                        onClick = {
                            val next = HiddenGemsArcadeEngine.activateAegisShield(session)
                            com.example.qaz.modular.QazIconAtlasPackCoordinator.applyGameplayEventToMoodAndFx(
                                context = context,
                                eventKind = "aegis_shield",
                            )
                            commitSession(next, playCueHz = 523.25f)
                        },
                        enabled = canAct,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("live_hidden_gems_shield_btn"),
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Aegis Shield", color = QazEmerald)
                    }
                }

                // Tactical Action Row 2: Starlight Nova & Alien Wave Challenge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            pulseFlashToken += 1
                            val next = HiddenGemsArcadeEngine.activateOverdriveNova(session)
                            com.example.qaz.modular.QazIconAtlasPackCoordinator.applyGameplayEventToMoodAndFx(
                                context = context,
                                eventKind = if (next.state == HiddenGemsState.COMPLETE) "victory" else "starlight_nova",
                            )
                            commitSession(next, playCueHz = 987.77f)
                        },
                        enabled = canAct && (session.overdriveCharge >= 100 || session.sp >= 50),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("live_hidden_gems_nova_btn"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = QazMagenta, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Starlight Nova", color = QazMagenta)
                    }
                    OutlinedButton(
                        onClick = {
                            val next = HiddenGemsArcadeEngine.stepAlienCaptureStrike(session)
                            com.example.qaz.modular.QazIconAtlasPackCoordinator.applyGameplayEventToMoodAndFx(
                                context = context,
                                eventKind = "alien_strike",
                            )
                            commitSession(next, playCueHz = 349.23f)
                        },
                        enabled = canAct,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("live_hidden_gems_alien_btn"),
                    ) {
                        Text("Alien Strike", color = QazAmber)
                    }
                }

                // Inline Quick Touch Bubble Ocarina Deck + Practice Melody Cue
                val livePractice = QazBubbleOcarinaEngine.practiceMelodies[
                    ocarinaState.practicePhraseIndex.mod(QazBubbleOcarinaEngine.practiceMelodies.size)
                ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Bubble Ocarina (${ocarinaState.octave.label}) · ${livePractice.first}",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazCyan,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = onOpenOcarinaStudio,
                        modifier = Modifier
                            .sizeIn(minHeight = 40.dp)
                            .testTag("live_open_ocarina_studio_btn"),
                    ) {
                        Text("Open Studio", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QazBubbleOcarinaEngine.bubbleHoles.forEach { hole ->
                        val active = ocarinaState.activeHoleId == hole.holeId
                        val color = Color(hole.colorHex)
                        Surface(
                            onClick = {
                                val next = QazBubbleOcarinaEngine.triggerTouchNote(ocarinaState, hole.holeId)
                                ocarinaState = next
                                if (audioEnabled) {
                                    onPlayOcarinaTone(next.activeFrequencyHz, 0.85f)
                                }
                            },
                            color = if (active) color.copy(alpha = 0.28f) else QazSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, color),
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("live_ocarina_${hole.holeId}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = hole.noteName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = color,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    OcarinaOctave.entries.forEach { oct ->
                        OutlinedButton(
                            onClick = { ocarinaState = QazBubbleOcarinaEngine.selectOctave(ocarinaState, oct) },
                            modifier = Modifier.sizeIn(minHeight = 48.dp),
                        ) {
                            Text(oct.label, style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        }
                    }
                }

                // Navigation / Session Controls Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val docked = HiddenGemsArcadeEngine.enterHomeBase(
                                currentSession = session,
                                decorativeLabels = resolvedLabels,
                                reducedMotion = reducedMotion,
                                soundEnabled = audioEnabled,
                            )
                            commitSession(docked)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("live_hidden_gems_homebase_btn"),
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = QazCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Home Base", color = QazCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            val next = if (session.state == HiddenGemsState.PAUSED) {
                                HiddenGemsArcadeEngine.resumeSession(session)
                            } else {
                                HiddenGemsArcadeEngine.pauseSession(session)
                            }
                            commitSession(next)
                        },
                        enabled = canAct || session.state == HiddenGemsState.PAUSED,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("live_hidden_gems_pause_btn"),
                    ) {
                        Icon(
                            imageVector = if (session.state == HiddenGemsState.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (session.state == HiddenGemsState.PAUSED) "Resume" else "Pause", color = QazCyan)
                    }
                    Button(
                        onClick = {
                            val exited = HiddenGemsArcadeEngine.exitToNormalDesktop(session, isStillEligible = true)
                            HiddenGemsArcadeEngine.saveSession(context, exited)
                            onMoodChanged(null)
                            onExitToDesktop()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("live_hidden_gems_exit_btn"),
                    ) {
                        Text("Exit")
                    }
                }
            }
        }
    }
}

@Composable
private fun HiddenGemsSectorCanvas(
    session: HiddenGemsSession,
    activeIconPack: QazIconPackId,
    reducedMotion: Boolean,
    pulseFlashToken: Int,
    onTapPlanet: (String) -> Unit,
    onTapAlien: (String) -> Unit,
) {
    val stars = remember {
        listOf(
            0.08f to 0.14f, 0.21f to 0.09f, 0.37f to 0.19f, 0.54f to 0.08f,
            0.73f to 0.15f, 0.89f to 0.11f, 0.14f to 0.42f, 0.48f to 0.34f,
            0.84f to 0.46f, 0.26f to 0.72f, 0.67f to 0.78f, 0.92f to 0.69f,
        )
    }

    Surface(
        color = Color(0xFF040814),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, Color(activeIconPack.rimGlowHex).copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Hidden GEMS orbital arcade sector with ${session.planets.size} decorative planets and ${session.aliens.size} hostiles"
            }
            .testTag("live_hidden_gems_sector_canvas"),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp),
        ) {
            val planetPositions = remember(session.planets) {
                val count = session.planets.size.coerceAtLeast(1)
                session.planets.mapIndexed { idx, planet ->
                    val frac = if (count == 1) 0.5f else 0.12f + (0.76f * idx / (count - 1).toFloat())
                    val yArc = 0.22f + (if (idx % 2 == 0) -0.05f else 0.05f)
                    planet.gameObjectId to Offset(frac, yArc)
                }
            }
            val alienPositions = remember(session.aliens) {
                val count = session.aliens.size.coerceAtLeast(1)
                session.aliens.mapIndexed { idx, alien ->
                    val frac = if (count == 1) 0.50f else 0.32f + (0.36f * idx / (count - 1).toFloat())
                    alien.alienId to Offset(frac, 0.52f)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(planetPositions, alienPositions) {
                        detectTapGestures { tap ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val hitRadius = 42f * density
                            val hitAlien = alienPositions.firstOrNull { (_, rel) ->
                                hypot((tap.x - rel.x * w).toDouble(), (tap.y - rel.y * h).toDouble()) <= hitRadius
                            }
                            if (hitAlien != null) {
                                onTapAlien(hitAlien.first)
                                return@detectTapGestures
                            }
                            val hitPlanet = planetPositions.firstOrNull { (_, rel) ->
                                hypot((tap.x - rel.x * w).toDouble(), (tap.y - rel.y * h).toDouble()) <= hitRadius
                            }
                            if (hitPlanet != null) {
                                onTapPlanet(hitPlanet.first)
                            }
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val packPrimary = Color(activeIconPack.primaryStrokeHex)
                val packSecondary = Color(activeIconPack.secondaryAccentHex)

                // Deep nebula radial backdrop
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            packPrimary.copy(alpha = 0.16f),
                            packSecondary.copy(alpha = 0.08f),
                            Color(0xFF030611),
                        ),
                        center = Offset(w * 0.5f, h * 0.38f),
                        radius = maxOf(w, h) * 0.72f,
                    ),
                )

                // Subtle orbital lane arc
                drawArc(
                    color = packPrimary.copy(alpha = 0.18f),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.06f, h * 0.08f),
                    size = Size(w * 0.88f, h * 0.48f),
                    style = Stroke(width = 1.2.dp.toPx()),
                )

                // Deterministic stars (static in reducedMotion)
                stars.forEachIndexed { idx, (sx, sy) ->
                    val alpha = if (reducedMotion) 0.55f else if ((idx + pulseFlashToken) % 2 == 0) 0.85f else 0.40f
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = if (idx % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                        center = Offset(sx * w, sy * h),
                    )
                }

                // Draw Decorative App Planets + 5-segment shield rings
                session.planets.forEachIndexed { idx, planet ->
                    val rel = planetPositions.getOrNull(idx)?.second ?: Offset(0.5f, 0.22f)
                    val center = Offset(rel.x * w, rel.y * h)
                    drawGameOnlyPlanetNode(
                        planet = planet,
                        center = center,
                        isSelected = planet.gameObjectId == session.selectedPlanetId,
                    )
                }

                val shuttleCenter = Offset(w * 0.50f, h * 0.83f)

                // Starlight Pulse Beam if recently fired
                val firedId = session.lastPulseTargetId
                val beamTargetRel = alienPositions.firstOrNull { it.first == firedId }?.second
                    ?: alienPositions.firstOrNull()?.second
                if (beamTargetRel != null && pulseFlashToken > 0 && session.state != HiddenGemsState.HOME_BASE) {
                    val targetPos = Offset(beamTargetRel.x * w, beamTargetRel.y * h)
                    drawLine(
                        brush = Brush.linearGradient(listOf(QazCyan, QazMagenta), start = shuttleCenter, end = targetPos),
                        start = shuttleCenter.copy(y = shuttleCenter.y - 16.dp.toPx()),
                        end = targetPos,
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Alien & Boss Ships
                session.aliens.forEachIndexed { idx, alien ->
                    val rel = alienPositions.getOrNull(idx)?.second ?: Offset(0.5f, 0.52f)
                    val center = Offset(rel.x * w, rel.y * h)
                    val isSelected = alien.alienId == session.selectedAlienId || (session.selectedAlienId == null && idx == 0)
                    // Tractor threat line toward target planet
                    val planetRel = planetPositions.firstOrNull { it.first == alien.targetPlanetId }?.second
                    if (planetRel != null) {
                        drawLine(
                            color = Color(alien.type.primaryColorHex).copy(alpha = 0.28f),
                            start = center,
                            end = Offset(planetRel.x * w, planetRel.y * h),
                            strokeWidth = 1.3.dp.toPx(),
                        )
                    }
                    drawAlienShipNode(
                        alien = alien,
                        center = center,
                        isSelected = isSelected,
                    )
                }

                // QAZ Starlight Shuttle + Aegis Barrier
                drawQazShuttleCraft(
                    center = shuttleCenter,
                    shieldActive = session.shieldActive,
                    isPaused = session.state == HiddenGemsState.PAUSED,
                    isVictory = session.state == HiddenGemsState.COMPLETE,
                )
            }
        }
    }
}

private fun DrawScope.drawGameOnlyPlanetNode(
    planet: GameOnlyAppPlanet,
    center: Offset,
    isSelected: Boolean,
) {
    val radius = 13.dp.toPx()
    val baseColor = if (planet.captured) QazCoral else Color(planet.accentColorHex)

    if (isSelected) {
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = radius + 8.dp.toPx(),
            center = center,
            style = Stroke(width = 1.4.dp.toPx()),
        )
    }

    // Core planet sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.72f), baseColor, baseColor.copy(alpha = 0.35f)),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.4f,
        ),
        radius = radius,
        center = center,
    )

    // 5-Segment orbital defense ring (each hit removes 1 emerald/accent segment)
    val ringRadius = radius + 4.5.dp.toPx()
    val ringBox = Size(ringRadius * 2f, ringRadius * 2f)
    val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
    for (seg in 0 until 5) {
        val intact = seg < (5 - planet.captureHits)
        drawArc(
            color = if (intact) baseColor else QazCoral.copy(alpha = 0.38f),
            startAngle = -90f + seg * 72f + 4f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = topLeft,
            size = ringBox,
            style = Stroke(width = if (intact) 2.4.dp.toPx() else 1.4.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawAlienShipNode(
    alien: GemAlienEntity,
    center: Offset,
    isSelected: Boolean,
) {
    val color = Color(alien.type.primaryColorHex)
    val shipSize = if (alien.type == GemAlienType.CROWN_JELLYFISH_BOSS) 24.dp.toPx() else 16.dp.toPx()

    if (isSelected) {
        drawCircle(
            color = QazAmber,
            radius = shipSize + 7.dp.toPx(),
            center = center,
            style = Stroke(width = 1.6.dp.toPx()),
        )
    }

    when (alien.type) {
        GemAlienType.BUBBLE_FRY_SWARM -> {
            drawCircle(color.copy(alpha = 0.28f), radius = shipSize, center = center)
            drawCircle(color, radius = shipSize * 0.45f, center = Offset(center.x - 5.dp.toPx(), center.y - 2.dp.toPx()))
            drawCircle(QazEmerald, radius = shipSize * 0.36f, center = Offset(center.x + 6.dp.toPx(), center.y + 3.dp.toPx()))
            drawCircle(Color.White, radius = shipSize * 0.25f, center = Offset(center.x, center.y - 6.dp.toPx()))
        }
        GemAlienType.PRISM_RAY -> {
            val path = Path().apply {
                moveTo(center.x, center.y - shipSize)
                lineTo(center.x + shipSize, center.y)
                lineTo(center.x, center.y + shipSize * 0.72f)
                lineTo(center.x - shipSize, center.y)
                close()
            }
            drawPath(path, color = color.copy(alpha = 0.34f))
            drawPath(path, color = color, style = Stroke(width = 2.dp.toPx()))
            drawCircle(Color.White, radius = 3.dp.toPx(), center = center)
        }
        GemAlienType.LANTERN_DRIFTER -> {
            drawRoundRect(
                color = color.copy(alpha = 0.32f),
                topLeft = Offset(center.x - shipSize * 0.8f, center.y - shipSize * 0.7f),
                size = Size(shipSize * 1.6f, shipSize * 1.4f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - shipSize * 0.8f, center.y - shipSize * 0.7f),
                size = Size(shipSize * 1.6f, shipSize * 1.4f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(QazAmber, radius = 4.5.dp.toPx(), center = center)
        }
        GemAlienType.CROWN_JELLYFISH_BOSS -> {
            // Medusa bell dome
            drawArc(
                color = color.copy(alpha = 0.42f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - shipSize, center.y - shipSize * 0.85f),
                size = Size(shipSize * 2f, shipSize * 1.5f),
            )
            drawArc(
                color = QazMagenta,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - shipSize, center.y - shipSize * 0.85f),
                size = Size(shipSize * 2f, shipSize * 1.5f),
                style = Stroke(width = 2.4.dp.toPx()),
            )
            // Crown crest
            val crown = Path().apply {
                val topY = center.y - shipSize * 1.15f
                val baseY = center.y - shipSize * 0.75f
                moveTo(center.x - 10.dp.toPx(), baseY)
                lineTo(center.x - 7.dp.toPx(), topY)
                lineTo(center.x, baseY - 2.dp.toPx())
                lineTo(center.x + 7.dp.toPx(), topY)
                lineTo(center.x + 10.dp.toPx(), baseY)
                close()
            }
            drawPath(crown, color = QazAmber)
            // Tentacles
            for (t in -2..2) {
                val tx = center.x + t * 6.5.dp.toPx()
                drawLine(
                    color = color,
                    start = Offset(tx, center.y - 2.dp.toPx()),
                    end = Offset(tx + (t * 2f), center.y + shipSize * 0.85f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    // Mini HP bar above enemy
    val hpFrac = (alien.hp.toFloat() / alien.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val barW = shipSize * 1.9f
    val barTop = center.y - shipSize - 9.dp.toPx()
    drawRect(
        color = Color(0xAA0C1324),
        topLeft = Offset(center.x - barW / 2f, barTop),
        size = Size(barW, 4.dp.toPx()),
    )
    drawRect(
        color = if (alien.type == GemAlienType.CROWN_JELLYFISH_BOSS) QazMagenta else QazCoral,
        topLeft = Offset(center.x - barW / 2f, barTop),
        size = Size(barW * hpFrac, 4.dp.toPx()),
    )
}

private fun DrawScope.drawQazShuttleCraft(
    center: Offset,
    shieldActive: Boolean,
    isPaused: Boolean,
    isVictory: Boolean,
) {
    val craftW = 20.dp.toPx()
    val craftH = 18.dp.toPx()
    val hullColor = when {
        isVictory -> QazAmber
        isPaused -> QazCyan.copy(alpha = 0.65f)
        else -> QazCyan
    }

    if (shieldActive) {
        val shieldRadius = 29.dp.toPx()
        drawCircle(
            color = QazEmerald.copy(alpha = 0.16f),
            radius = shieldRadius,
            center = center,
        )
        val hexPath = Path().apply {
            for (i in 0 until 6) {
                val angle = (i * 60.0 - 90.0) * PI / 180.0
                val px = center.x + (shieldRadius * cos(angle)).toFloat()
                val py = center.y + (shieldRadius * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(hexPath, color = QazEmerald, style = Stroke(width = 2.2.dp.toPx()))
    }

    // Thruster plumes
    drawCircle(QazEmerald.copy(alpha = 0.78f), radius = 4.dp.toPx(), center = Offset(center.x - 6.dp.toPx(), center.y + craftH * 0.58f))
    drawCircle(QazEmerald.copy(alpha = 0.78f), radius = 4.dp.toPx(), center = Offset(center.x + 6.dp.toPx(), center.y + craftH * 0.58f))

    // Shuttle Delta Fuselage
    val hull = Path().apply {
        moveTo(center.x, center.y - craftH)
        lineTo(center.x + craftW, center.y + craftH * 0.55f)
        lineTo(center.x, center.y + craftH * 0.2f)
        lineTo(center.x - craftW, center.y + craftH * 0.55f)
        close()
    }
    drawPath(hull, color = hullColor.copy(alpha = 0.35f))
    drawPath(hull, color = hullColor, style = Stroke(width = 2.2.dp.toPx()))
    drawCircle(QazAmber, radius = 3.5.dp.toPx(), center = Offset(center.x, center.y - craftH * 0.15f))
}
