package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.qaz.engines.QazCalcResult
import com.example.qaz.engines.QazRootlessSwordEngine
import com.example.qaz.engines.QazSafeCalculatorEngine
import com.example.qaz.engines.RpgActionOutcome
import com.example.qaz.engines.RpgBattle
import com.example.qaz.engines.RpgGameState
import com.example.qaz.engines.RpgQuestStatus
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class RootlessSwordTab(val label: String) {
    SPIRE("Spire & Battle"),
    QUESTS("Quests & Skills"),
    SAVES("Saves & Calc"),
    HUB("Hub & Gear"),
}

private enum class RpgFxKind { NONE, SLASH, HEAVY_SLASH, HEAL, GUARD }

// Distinct Spire RPG dark-fantasy palette (honors standalone app-within-an-app visual style)
private val SpireObsidian = Color(0xFF090612)
private val SpireCardBg = Color(0xFF130E22)
private val SpireSurfaceBg = Color(0xFF1B1430)
private val SpireGold = Color(0xFFE6C27A)
private val SpireAmethyst = Color(0xFFB388FF)
private val SpireCrimson = Color(0xFFFF5C7C)

/**
 * Standalone Rootless Sword RPG App (`DesktopRoute.QAZ_ROOTLESS_SWORD`), ported from
 * `QAZ app restructured/qaz_app/rpg.py` in `asturiaspendergast-png/QAZ-GEMSTONE`.
 *
 * Runs inside an isolated Tier 4 Terminal Shell Environment Sandbox wrapper so game
 * saves, state mutations, and RPG sub-shell commands remain separated from the host app root.
 */
@Composable
fun QazRootlessSwordAppScreen(
    onBackToDesktop: () -> Unit,
    modifier: Modifier = Modifier,
    initialState: RpgGameState = QazRootlessSwordEngine.newGame(),
) {
    BackHandler(onBack = onBackToDesktop)

    val context = LocalContext.current
    val saveRootDir = remember(context) { File(context.filesDir, "qaz_rpg_state") }

    var activeTab by rememberSaveable { mutableStateOf(RootlessSwordTab.SPIRE) }
    var gameState by remember { mutableStateOf(initialState) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var heroNameInput by rememberSaveable { mutableStateOf(initialState.player.name) }
    var savedSlots by remember { mutableStateOf(QazRootlessSwordEngine.listSavedSlots(saveRootDir)) }

    // Sandbox Terminal Shell Console state (app-within-an-app isolation container)
    var showSandboxConsole by rememberSaveable { mutableStateOf(false) }
    var sandboxCmdInput by rememberSaveable { mutableStateOf("") }
    var sandboxHistory by remember {
        mutableStateOf(
            listOf(
                "[SANDBOX L4] rootless-sword isolated under /tier4-py-storage/qaz_rpg_state",
                "[SANDBOX L4] host app root (L1) mounted READ-ONLY · RPG sub-shell ready",
                "qaz-sandbox$ rpg status",
            )
        )
    }

    // Touchscreen Joystick Gamepad Deck toggle
    var showGamepad by rememberSaveable { mutableStateOf(false) }

    // Animated RPG Stage FX triggers
    var fxKind by remember { mutableStateOf(RpgFxKind.NONE) }
    var fxNonce by remember { mutableIntStateOf(0) }
    var fxCallout by remember { mutableStateOf<String?>(null) }

    // Integrated Safe Calculator (ported from QAZ app restructured terminal.py)
    var calcInput by rememberSaveable { mutableStateOf("sqrt(144) + 2 ^ 5") }
    var calcResult by remember { mutableStateOf<QazCalcResult?>(QazSafeCalculatorEngine.evaluate("sqrt(144) + 2 ^ 5")) }

    val player = gameState.player
    val currentZone = QazRootlessSwordEngine.zoneFor(gameState) ?: QazRootlessSwordEngine.ZONES.first()
    val quests = remember(gameState.clearedZones, gameState.failedQuestIds) {
        QazRootlessSwordEngine.questsWithStatusAndRewards(gameState)
    }

    fun appendSandboxLog(cmd: String, summary: String) {
        val next = sandboxHistory + listOf("qaz-sandbox$ rpg $cmd", "  -> $summary")
        sandboxHistory = next.takeLast(18)
    }

    fun applyOutcome(
        outcome: RpgActionOutcome,
        shellCmd: String,
        animKind: RpgFxKind = RpgFxKind.NONE,
        callout: String? = null,
    ) {
        gameState = outcome.state
        val msg = outcome.error ?: outcome.lines.lastOrNull() ?: "ok"
        feedbackBanner = msg
        appendSandboxLog(shellCmd, msg)
        if (outcome.error == null && animKind != RpgFxKind.NONE) {
            fxKind = animKind
            fxCallout = callout
            fxNonce += 1
        }
    }

    fun executeSandboxShellCommand(raw: String) {
        val cleaned = raw.trim().removePrefix("rpg ").trim()
        if (cleaned.isEmpty()) return
        val tokens = cleaned.split(Regex("\\s+"))
        val sub = tokens.first().lowercase()
        val arg = tokens.drop(1).joinToString(" ")
        when (sub) {
            "explore", "e" -> applyOutcome(QazRootlessSwordEngine.explore(gameState), cleaned, RpgFxKind.SLASH, "EXPLORE")
            "boss", "b" -> applyOutcome(QazRootlessSwordEngine.challengeBoss(gameState), cleaned, RpgFxKind.HEAVY_SLASH, "BOSS!")
            "rest", "camp" -> applyOutcome(QazRootlessSwordEngine.restAtCamp(gameState), cleaned, RpgFxKind.HEAL, "RESTED")
            "attack", "strike", "a" -> applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "attack"), cleaned, RpgFxKind.SLASH, "STRIKE!")
            "sever", "s" -> applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "sever"), cleaned, RpgFxKind.HEAVY_SLASH, "SEVER!")
            "root", "r" -> applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "root"), cleaned, RpgFxKind.HEAL, "ROOT BIND")
            "guard", "g" -> applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "guard"), cleaned, RpgFxKind.GUARD, "GUARD UP")
            "potion", "p" -> applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "potion"), cleaned, RpgFxKind.HEAL, "+HP")
            "flee" -> applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "flee"), cleaned)
            "cut" -> applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "cut"), cleaned, RpgFxKind.HEAVY_SLASH, "GLASS CUT")
            "break" -> applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "break"), cleaned, RpgFxKind.HEAVY_SLASH, "SIGNAL BREAK")
            "travel", "go" -> applyOutcome(QazRootlessSwordEngine.travel(gameState, arg), cleaned)
            "save" -> {
                val slot = arg.toIntOrNull() ?: 1
                val res = QazRootlessSwordEngine.saveToSlot(saveRootDir, slot, gameState)
                savedSlots = QazRootlessSwordEngine.listSavedSlots(saveRootDir)
                val msg = res.fold(onSuccess = { "Saved slot $slot inside L4 sandbox." }, onFailure = { "Save error: ${it.message}" })
                feedbackBanner = msg
                appendSandboxLog(cleaned, msg)
            }
            "load" -> {
                val slot = arg.toIntOrNull() ?: 1
                val res = QazRootlessSwordEngine.loadFromSlot(saveRootDir, slot)
                res.fold(
                    onSuccess = { loaded ->
                        gameState = loaded
                        feedbackBanner = "Loaded slot $slot."
                        appendSandboxLog(cleaned, "Loaded slot $slot (${loaded.player.name} Lv${loaded.player.level})")
                    },
                    onFailure = { err ->
                        feedbackBanner = err.message
                        appendSandboxLog(cleaned, err.message ?: "Load failed")
                    },
                )
            }
            "status", "info" -> {
                val msg = "${player.name} Lv${player.level} HP ${player.hp}/${player.maxHp} SP ${player.sp}/${player.maxSp} Zone=${currentZone.id}"
                feedbackBanner = msg
                appendSandboxLog(cleaned, msg)
            }
            "help" -> {
                val msg = "Commands: explore, boss, rest, attack, sever, root, guard, potion, cut, break, flee, travel <zone>, save <1..5>, load <1..5>, status"
                feedbackBanner = msg
                appendSandboxLog(cleaned, msg)
            }
            else -> {
                val msg = "Unknown sandbox RPG command '$sub'. Try 'help'."
                feedbackBanner = msg
                appendSandboxLog(cleaned, msg)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SpireObsidian)
            .padding(12.dp)
            .testTag("rootless_sword_screen_root"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Distinct Dark-Fantasy RPG Header with QAZ-inspired Rootless Sword Coin Crest
        Surface(
            color = SpireCardBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, SpireGold.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBackToDesktop,
                    modifier = Modifier.size(48.dp).testTag("rpg_back_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Desktop", tint = SpireGold)
                }
                Image(
                    painter = painterResource(id = R.drawable.img_rootless_sword_coin),
                    contentDescription = "Rootless Sword Crest",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = QazRootlessSwordEngine.GAME_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = SpireGold,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "${player.name} · Lv ${player.level} · Roots ${player.roots}/5 · Shards ${player.shards}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpireAmethyst,
                    )
                }
                IconButton(
                    onClick = { showGamepad = !showGamepad },
                    modifier = Modifier.size(48.dp).testTag("rpg_gamepad_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = if (showGamepad) "Hide Touch Gamepad" else "Show Touch Gamepad",
                        tint = if (showGamepad) SpireGold else SpireAmethyst,
                    )
                }
            }
        }

        // Terminal Shell Sandbox Isolation Bar (App-Within-An-App Root Protection)
        Surface(
            color = Color(0xFF0E1624),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("rpg_sandbox_banner"),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(16.dp))
                        Text(
                            text = "SANDBOX L4 · ROOTLESS SHELL · HOST ROOT PROTECTED",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                    Surface(
                        color = if (showSandboxConsole) QazCyan.copy(alpha = 0.25f) else SpireCardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable { showSandboxConsole = !showSandboxConsole }
                            .testTag("rpg_sandbox_console_toggle"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, tint = QazCyan, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (showSandboxConsole) "Hide Shell" else "Shell",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showSandboxConsole) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF060912), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                            .testTag("rpg_sandbox_console"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        sandboxHistory.takeLast(6).forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (line.startsWith("[SANDBOX")) QazEmerald else if (line.startsWith("qaz-sandbox$")) QazCyan else Color(0xFFD9E1F2),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = sandboxCmdInput,
                                onValueChange = { sandboxCmdInput = it },
                                placeholder = { Text("explore / attack / sever / status / help", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("rpg_sandbox_cmd_input"),
                            )
                            Button(
                                onClick = {
                                    executeSandboxShellCommand(sandboxCmdInput)
                                    sandboxCmdInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = SpireObsidian),
                                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("rpg_sandbox_cmd_run"),
                            ) {
                                Text("Run", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Compact Hero Vitals Bar
        Surface(
            color = SpireCardBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SpireAmethyst.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("rpg_vitals_card"),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("HP", style = MaterialTheme.typography.labelSmall, color = QazEmerald, fontWeight = FontWeight.Bold)
                            Text("${player.hp}/${player.maxHp}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                        LinearProgressIndicator(
                            progress = { (player.hp.toFloat() / player.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = QazEmerald,
                            trackColor = SpireObsidian,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("SP", style = MaterialTheme.typography.labelSmall, color = SpireGold, fontWeight = FontWeight.Bold)
                            Text("${player.sp}/${player.maxSp}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                        LinearProgressIndicator(
                            progress = { (player.sp.toFloat() / player.maxSp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = SpireGold,
                            trackColor = SpireObsidian,
                        )
                    }
                }
                val effAtk = QazRootlessSwordEngine.effectiveAtk(gameState)
                val effDef = QazRootlessSwordEngine.effectiveDef(gameState)
                Text(
                    text = "ATK $effAtk · DEF $effDef · XP ${player.xp}/${player.xpNext} · Potions ${player.potions} · ${gameState.difficulty.label} · NG+${gameState.ngPlusCycle}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RootlessSwordTab.entries.forEach { tab ->
                val sel = tab == activeTab
                Surface(
                    color = if (sel) SpireGold.copy(alpha = 0.22f) else SpireCardBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (sel) SpireGold else QazBorder),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable { activeTab = tab }
                        .testTag("rpg_tab_${tab.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) SpireGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Spire Ending Banner
        if (gameState.endingReached) {
            Surface(
                color = SpireGold.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SpireGold),
                modifier = Modifier.fillMaxWidth().testTag("rpg_ending_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SpireGold)
                    Text(QazRootlessSwordEngine.ENDING_TEXT, style = MaterialTheme.typography.bodySmall, color = SpireGold, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Main Scroll Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activeTab) {
                RootlessSwordTab.SPIRE -> {
                    // Animated Graphical RPG Arena Stage (custom dark-fantasy artwork + animated sprites/slashes)
                    RootlessSwordAnimatedStage(
                        zoneName = currentZone.name,
                        battle = gameState.battle,
                        fxKind = fxKind,
                        fxNonce = fxNonce,
                        fxCallout = fxCallout,
                    )

                    val battle = gameState.battle
                    if (battle != null) {
                        // Active Battle Arena Controls
                        Surface(
                            color = SpireSurfaceBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, if (battle.isBoss) SpireCrimson else SpireAmethyst),
                            modifier = Modifier.fillMaxWidth().testTag("rpg_battle_card"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (battle.isBoss) "BOSS · ${battle.enemy.name}" else battle.enemy.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (battle.isBoss) SpireCrimson else SpireGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Turn ${battle.turn} · ${battle.enemyHp}/${battle.enemyMaxHp} HP",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = SpireGold,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (battle.enemyHp.toFloat() / battle.enemyMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = if (battle.isBoss) SpireCrimson else QazMagenta,
                                    trackColor = SpireObsidian,
                                )
                                Text(
                                    text = "\"${battle.enemy.line}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                if (gameState.statusEffects.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .testTag("rpg_status_effects_row"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        gameState.statusEffects.forEach { eff ->
                                            Surface(
                                                color = SpireCrimson.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, SpireCrimson),
                                            ) {
                                                Text(
                                                    text = "${eff.kind.label} (${eff.turnsRemaining}t · ${eff.magnitude})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = SpireCrimson,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                QazRootlessSwordEngine.bossTelegraphFor(gameState)?.let { telegraph ->
                                    Surface(
                                        color = QazAmber.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazAmber),
                                        modifier = Modifier.fillMaxWidth().testTag("rpg_boss_telegraph_card"),
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "TELEGRAPH [${telegraph.severity}] · ${telegraph.bossName}: ${telegraph.nextMove}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = QazAmber,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "Counter: ${telegraph.counterHint}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = QazCyan,
                                            )
                                        }
                                    }
                                }

                                // Primary Combat Actions
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "attack"), "attack", RpgFxKind.SLASH, "STRIKE!") },
                                        colors = ButtonDefaults.buttonColors(containerColor = SpireGold, contentColor = SpireObsidian),
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_action_attack"),
                                    ) {
                                        Text("Strike", fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "sever"), "sever", RpgFxKind.HEAVY_SLASH, "SEVER!") },
                                        enabled = player.sp >= 4,
                                        colors = ButtonDefaults.buttonColors(containerColor = QazMagenta, contentColor = SpireObsidian),
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_action_sever"),
                                    ) {
                                        Text("Sever (4)", fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "root"), "root", RpgFxKind.HEAL, "ROOT BIND") },
                                        enabled = player.sp >= 3,
                                        colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = SpireObsidian),
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_action_root"),
                                    ) {
                                        Text("Root (3)", fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Secondary & Unlockable Combat Actions
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "guard"), "guard", RpgFxKind.GUARD, "GUARD UP") },
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_action_guard"),
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Guard")
                                    }
                                    OutlinedButton(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "potion"), "potion", RpgFxKind.HEAL, "POTION +HP") },
                                        enabled = player.potions > 0 && player.hp < player.maxHp,
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_action_potion"),
                                    ) {
                                        Icon(Icons.Default.LocalHospital, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Potion (${player.potions})")
                                    }
                                    OutlinedButton(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "flee"), "flee") },
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_action_flee"),
                                    ) {
                                        Text("Flee")
                                    }
                                }

                                if (player.level >= 3) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "cut"), "cut", RpgFxKind.HEAVY_SLASH, "GLASS CUT") },
                                            enabled = player.sp >= 6,
                                            colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = SpireObsidian),
                                            modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_action_cut"),
                                        ) {
                                            Text("Glass Cut (6 SP)")
                                        }
                                        if (player.level >= 5) {
                                            Button(
                                                onClick = { applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "break"), "break", RpgFxKind.HEAVY_SLASH, "SIGNAL BREAK") },
                                                enabled = player.sp >= 8,
                                                colors = ButtonDefaults.buttonColors(containerColor = SpireGold, contentColor = SpireObsidian),
                                                modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_action_break"),
                                            ) {
                                                Text("Signal Break (8 SP)")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Spire Zone Exploration Card
                        Surface(
                            color = SpireSurfaceBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SpireGold.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth().testTag("rpg_zone_card"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(currentZone.name, style = MaterialTheme.typography.titleMedium, color = SpireGold, fontWeight = FontWeight.Bold)
                                    val cleared = QazRootlessSwordEngine.isZoneCleared(gameState, currentZone.id)
                                    Text(
                                        text = if (cleared) "ROOT BOUND" else "OPEN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cleared) QazEmerald else QazAmber,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(currentZone.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "Zone Boss: ${currentZone.boss.name} (${currentZone.boss.hp} base HP)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = SpireCrimson,
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.explore(gameState), "explore", RpgFxKind.SLASH, "EXPLORE") },
                                        colors = ButtonDefaults.buttonColors(containerColor = SpireGold, contentColor = SpireObsidian),
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_explore_btn"),
                                    ) {
                                        Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Explore", fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.challengeBoss(gameState), "boss", RpgFxKind.HEAVY_SLASH, "BOSS!") },
                                        colors = ButtonDefaults.buttonColors(containerColor = SpireCrimson, contentColor = SpireObsidian),
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_boss_btn"),
                                    ) {
                                        Icon(Icons.Default.Whatshot, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Boss", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { applyOutcome(QazRootlessSwordEngine.restAtCamp(gameState), "rest", RpgFxKind.HEAL, "RESTED") },
                                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("rpg_rest_btn"),
                                    ) {
                                        Text("Rest")
                                    }
                                }
                            }
                        }

                        // Spire Ascent Zone Selector
                        Surface(
                            color = SpireCardBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Spire Zones (5 Roots)", style = MaterialTheme.typography.labelMedium, color = SpireAmethyst, fontWeight = FontWeight.Bold)
                                QazRootlessSwordEngine.ZONES.forEach { z ->
                                    val unlocked = QazRootlessSwordEngine.isZoneUnlocked(gameState, z.id)
                                    val cleared = QazRootlessSwordEngine.isZoneCleared(gameState, z.id)
                                    val active = z.id == gameState.zoneId
                                    Surface(
                                        color = if (active) SpireAmethyst.copy(alpha = 0.22f) else SpireObsidian,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (active) SpireGold else if (cleared) QazEmerald.copy(alpha = 0.5f) else QazBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable(enabled = unlocked) {
                                                applyOutcome(QazRootlessSwordEngine.travel(gameState, z.id), "travel ${z.id}")
                                            }
                                            .testTag("rpg_zone_${z.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(z.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text("Boss: ${z.boss.name}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            when {
                                                cleared -> Icon(Icons.Default.CheckCircle, contentDescription = "Cleared", tint = QazEmerald)
                                                unlocked -> Icon(Icons.Default.Bolt, contentDescription = "Unlocked", tint = SpireGold)
                                                else -> Icon(Icons.Default.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Combat Chronicle Log
                    Surface(
                        color = SpireCardBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier.fillMaxWidth().testTag("rpg_chronicle_log"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Spire Chronicle", style = MaterialTheme.typography.labelMedium, color = SpireGold, fontWeight = FontWeight.Bold)
                            feedbackBanner?.let { banner ->
                                Text("▶ $banner", style = MaterialTheme.typography.bodySmall, color = QazAmber, fontWeight = FontWeight.SemiBold)
                            }
                            gameState.log.takeLast(8).reversed().forEach { entry ->
                                Text("• $entry", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                RootlessSwordTab.QUESTS -> {
                    Surface(
                        color = SpireSurfaceBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("rpg_quests_panel"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Spire Quests", style = MaterialTheme.typography.titleSmall, color = QazEmerald, fontWeight = FontWeight.Bold)
                            quests.forEach { q ->
                                val statusColor = when (q.status) {
                                    RpgQuestStatus.DONE -> QazEmerald
                                    RpgQuestStatus.FAILED -> SpireCrimson
                                    RpgQuestStatus.ACTIVE -> SpireGold
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(q.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(q.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "Reward: ${q.rewardPreview}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = QazCyan,
                                        )
                                    }
                                    Surface(
                                        color = statusColor.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, statusColor),
                                    ) {
                                        Text(
                                            text = q.status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = SpireSurfaceBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SpireAmethyst.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("rpg_skills_panel"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Blade Skills", style = MaterialTheme.typography.titleSmall, color = SpireAmethyst, fontWeight = FontWeight.Bold)
                            QazRootlessSwordEngine.SKILLS.forEach { sk ->
                                val unlocked = player.level >= sk.unlockLevel
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${sk.name} (${sk.spCost} SP)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(sk.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = if (unlocked) "UNLOCKED" else "LV ${sk.unlockLevel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) SpireGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                RootlessSwordTab.SAVES -> {
                    Surface(
                        color = SpireSurfaceBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SpireAmethyst.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("rpg_saves_panel"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Deterministic Save Slots (1–5 · L4 Sandbox)", style = MaterialTheme.typography.titleSmall, color = SpireAmethyst, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = heroNameInput,
                                    onValueChange = { heroNameInput = it },
                                    label = { Text("Hero Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("rpg_hero_name_input"),
                                )
                                Button(
                                    onClick = {
                                        gameState = QazRootlessSwordEngine.newGame(heroNameInput)
                                        feedbackBanner = "Started a fresh Rootless Sword run as ${gameState.player.name}."
                                        appendSandboxLog("new ${gameState.player.name}", feedbackBanner.orEmpty())
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SpireGold, contentColor = SpireObsidian),
                                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("rpg_new_game_btn"),
                                ) {
                                    Text("New Run", fontWeight = FontWeight.Bold)
                                }
                            }
                            (1..QazRootlessSwordEngine.MAX_SLOT).forEach { slot ->
                                val hasSave = slot in savedSlots
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Slot $slot ${if (hasSave) "[SAVED]" else "[empty]"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (hasSave) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val res = QazRootlessSwordEngine.saveToSlot(saveRootDir, slot, gameState)
                                            savedSlots = QazRootlessSwordEngine.listSavedSlots(saveRootDir)
                                            val msg = res.fold(
                                                onSuccess = { "Saved to slot $slot." },
                                                onFailure = { "Save failed: ${it.message}" },
                                            )
                                            feedbackBanner = msg
                                            appendSandboxLog("save $slot", msg)
                                        },
                                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("rpg_save_slot_$slot"),
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Save")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val res = QazRootlessSwordEngine.loadFromSlot(saveRootDir, slot)
                                            res.fold(
                                                onSuccess = { loaded ->
                                                    gameState = loaded
                                                    feedbackBanner = "Loaded slot $slot."
                                                    appendSandboxLog("load $slot", "Loaded slot $slot")
                                                },
                                                onFailure = { err ->
                                                    feedbackBanner = err.message
                                                    appendSandboxLog("load $slot", err.message ?: "Load failed")
                                                },
                                            )
                                        },
                                        enabled = hasSave,
                                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("rpg_load_slot_$slot"),
                                    ) {
                                        Text("Load")
                                    }
                                }
                            }
                        }
                    }

                    // QAZ Safe Expression Calculator (from QAZ app restructured)
                    Surface(
                        color = SpireSurfaceBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SpireGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("rpg_safe_calc_panel"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Calculate, contentDescription = null, tint = SpireGold)
                                Text("QAZ Safe Calculator (Allow-List Parser)", style = MaterialTheme.typography.titleSmall, color = SpireGold, fontWeight = FontWeight.Bold)
                            }
                            OutlinedTextField(
                                value = calcInput,
                                onValueChange = { calcInput = it },
                                label = { Text("Expression (^, pi, e, sqrt, sin, log...)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("rpg_calc_input"),
                            )
                            Button(
                                onClick = { calcResult = QazSafeCalculatorEngine.evaluate(calcInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = SpireGold, contentColor = SpireObsidian),
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("rpg_calc_eval_btn"),
                            ) {
                                Text("Evaluate Expression", fontWeight = FontWeight.Bold)
                            }
                            calcResult?.let { r ->
                                Text(
                                    text = if (r.ok) "${r.expression} = ${r.formatted}" else "Refused: ${r.error}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (r.ok) QazEmerald else SpireCrimson,
                                    modifier = Modifier.testTag("rpg_calc_output"),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                RootlessSwordTab.HUB -> {
                    QazRootlessSwordWaveCHubTab(
                        gameState = gameState,
                        saveRootDir = saveRootDir,
                        onStateUpdated = { updated, message ->
                            gameState = updated
                            savedSlots = QazRootlessSwordEngine.listSavedSlots(saveRootDir)
                            feedbackBanner = message
                            appendSandboxLog("hub", message)
                        },
                        onLogFeedback = { message ->
                            savedSlots = QazRootlessSwordEngine.listSavedSlots(saveRootDir)
                            feedbackBanner = message
                            appendSandboxLog("hub", message)
                        },
                    )
                }
            }
        }

        // Toggleable Touchscreen Analog Joystick Controller Deck for RPG navigation & combat
        AnimatedVisibility(visible = showGamepad) {
            val inBattle = gameState.battle != null
            QazTouchGamepadController(
                title = if (inBattle) "SPIRE COMBAT DECK" else "SPIRE EXPLORATION DECK",
                labelA = if (inBattle) "STRIKE" else "EXPLORE",
                labelB = if (inBattle) "GUARD" else "REST",
                labelX = if (inBattle) "SEVER" else "ZONE+",
                labelY = if (inBattle) "ROOT" else "BOSS",
                accentPrimary = SpireGold,
                accentSecondary = SpireAmethyst,
                onDirectionTriggered = { dir ->
                    if (!inBattle) {
                        val unlocked = QazRootlessSwordEngine.ZONES.filter {
                            QazRootlessSwordEngine.isZoneUnlocked(gameState, it.id)
                        }
                        if (unlocked.size > 1) {
                            val idx = unlocked.indexOfFirst { it.id == gameState.zoneId }.coerceAtLeast(0)
                            val nextIdx = when (dir) {
                                JoystickDirection.UP, JoystickDirection.RIGHT, JoystickDirection.UP_RIGHT -> (idx + 1) % unlocked.size
                                JoystickDirection.DOWN, JoystickDirection.LEFT, JoystickDirection.DOWN_LEFT -> (idx - 1 + unlocked.size) % unlocked.size
                                else -> idx
                            }
                            if (nextIdx != idx) {
                                val target = unlocked[nextIdx]
                                applyOutcome(QazRootlessSwordEngine.travel(gameState, target.id), "travel ${target.id}")
                            }
                        }
                    }
                },
                onActionA = {
                    if (inBattle) applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "attack"), "attack", RpgFxKind.SLASH, "STRIKE!")
                    else applyOutcome(QazRootlessSwordEngine.explore(gameState), "explore", RpgFxKind.SLASH, "EXPLORE")
                },
                onActionB = {
                    if (inBattle) applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "guard"), "guard", RpgFxKind.GUARD, "GUARD UP")
                    else applyOutcome(QazRootlessSwordEngine.restAtCamp(gameState), "rest", RpgFxKind.HEAL, "RESTED")
                },
                onActionX = {
                    if (inBattle) applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "sever"), "sever", RpgFxKind.HEAVY_SLASH, "SEVER!")
                    else {
                        val unlocked = QazRootlessSwordEngine.ZONES.filter { QazRootlessSwordEngine.isZoneUnlocked(gameState, it.id) }
                        val idx = unlocked.indexOfFirst { it.id == gameState.zoneId }.coerceAtLeast(0)
                        val target = unlocked[(idx + 1) % unlocked.size.coerceAtLeast(1)]
                        applyOutcome(QazRootlessSwordEngine.travel(gameState, target.id), "travel ${target.id}")
                    }
                },
                onActionY = {
                    if (inBattle) applyOutcome(QazRootlessSwordEngine.battleAction(gameState, "root"), "root", RpgFxKind.HEAL, "ROOT BIND")
                    else applyOutcome(QazRootlessSwordEngine.challengeBoss(gameState), "boss", RpgFxKind.HEAVY_SLASH, "BOSS!")
                },
            )
        }
    }
}

/**
 * Graphical RPG Animation Stage using custom Rootless Sword arena art + Canvas sprites,
 * sword slash arcs, heal spirals, ward shields, bobbing boss aura, and impact callouts.
 */
@Composable
private fun RootlessSwordAnimatedStage(
    zoneName: String,
    battle: RpgBattle?,
    fxKind: RpgFxKind,
    fxNonce: Int,
    fxCallout: String?,
) {
    val infinite = rememberInfiniteTransition(label = "rpg_stage_idle")
    val bobPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rpg_bob",
    )
    val auraPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "rpg_aura",
    )

    val fxProgress = remember { Animatable(1f) }
    LaunchedEffect(fxNonce) {
        if (fxNonce > 0 && fxKind != RpgFxKind.NONE) {
            fxProgress.snapTo(0f)
            fxProgress.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
    }

    val activeFx = fxProgress.value < 0.98f && fxKind != RpgFxKind.NONE

    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.4.dp, if (battle?.isBoss == true) SpireCrimson else SpireGold.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .testTag("rpg_animated_stage"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_rootless_sword_arena_1797457533991),
                contentDescription = "Rootless Sword Spire Arena",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x55090612),
                                Color(0x40090612),
                                Color(0xCC090612),
                            )
                        )
                    )
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val bobY = sin(bobPhase) * 6.dp.toPx()
                val p = fxProgress.value
                val heroLunge = if (activeFx && (fxKind == RpgFxKind.SLASH || fxKind == RpgFxKind.HEAVY_SLASH)) {
                    sin(p * PI.toFloat()) * w * 0.18f
                } else 0f

                // Hero Bladebearer Sprite (left side)
                val heroX = w * 0.24f + heroLunge
                val heroY = h * 0.62f + bobY
                // Ground shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(heroX - 24.dp.toPx(), h * 0.80f),
                    size = Size(48.dp.toPx(), 10.dp.toPx()),
                )
                // Cloak body
                val cloak = Path().apply {
                    moveTo(heroX, heroY - 26.dp.toPx())
                    lineTo(heroX - 18.dp.toPx(), heroY + 22.dp.toPx())
                    lineTo(heroX + 18.dp.toPx(), heroY + 22.dp.toPx())
                    close()
                }
                drawPath(cloak, color = Color(0xFF2B1C4D))
                drawPath(cloak, color = SpireAmethyst, style = Stroke(width = 2.dp.toPx()))
                // Glowing helm visor
                drawCircle(color = Color(0xFF1A1230), radius = 11.dp.toPx(), center = Offset(heroX, heroY - 28.dp.toPx()))
                drawCircle(color = QazCyan, radius = 3.dp.toPx(), center = Offset(heroX + 4.dp.toPx(), heroY - 29.dp.toPx()))
                // Rootless Crystal Blade held aloft
                val bladeTip = Offset(heroX + 30.dp.toPx(), heroY - 38.dp.toPx())
                drawLine(
                    color = SpireGold,
                    start = Offset(heroX + 8.dp.toPx(), heroY - 6.dp.toPx()),
                    end = bladeTip,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(heroX + 10.dp.toPx(), heroY - 8.dp.toPx()),
                    end = bladeTip,
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                // Right side: Active Enemy / Spire Boss OR Floating Root Waystone
                val targetX = w * 0.76f + if (activeFx && (fxKind == RpgFxKind.SLASH || fxKind == RpgFxKind.HEAVY_SLASH)) {
                    sin(p * PI.toFloat()) * 14.dp.toPx()
                } else 0f
                val targetY = h * 0.56f - bobY * 0.9f

                if (battle != null) {
                    val foeColor = if (battle.isBoss) SpireCrimson else QazMagenta
                    val foeRadius = (if (battle.isBoss) 30f else 22f).dp.toPx()
                    // Boss/Foe aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(foeColor.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(targetX, targetY),
                            radius = foeRadius * 1.9f * auraPulse,
                        ),
                        radius = foeRadius * 1.9f * auraPulse,
                        center = Offset(targetX, targetY),
                    )
                    // Enemy crystalline body
                    val body = Path().apply {
                        moveTo(targetX, targetY - foeRadius)
                        lineTo(targetX + foeRadius * 0.85f, targetY)
                        lineTo(targetX, targetY + foeRadius)
                        lineTo(targetX - foeRadius * 0.85f, targetY)
                        close()
                    }
                    val hitFlash = activeFx && (fxKind == RpgFxKind.SLASH || fxKind == RpgFxKind.HEAVY_SLASH) && p in 0.25f..0.75f
                    drawPath(body, color = if (hitFlash) Color.White else Color(0xFF1F0C24))
                    drawPath(body, color = foeColor, style = Stroke(width = 2.5.dp.toPx()))
                    // Twin enemy eyes
                    drawCircle(color = SpireGold, radius = 3.2.dp.toPx(), center = Offset(targetX - 7.dp.toPx(), targetY - 4.dp.toPx()))
                    drawCircle(color = SpireGold, radius = 3.2.dp.toPx(), center = Offset(targetX + 7.dp.toPx(), targetY - 4.dp.toPx()))
                    // Boss Crown
                    if (battle.isBoss) {
                        val crown = Path().apply {
                            moveTo(targetX - 16.dp.toPx(), targetY - foeRadius - 4.dp.toPx())
                            lineTo(targetX - 9.dp.toPx(), targetY - foeRadius - 16.dp.toPx())
                            lineTo(targetX, targetY - foeRadius - 8.dp.toPx())
                            lineTo(targetX + 9.dp.toPx(), targetY - foeRadius - 16.dp.toPx())
                            lineTo(targetX + 16.dp.toPx(), targetY - foeRadius - 4.dp.toPx())
                        }
                        drawPath(crown, color = SpireGold, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
                    }
                } else {
                    // Exploration Spire Root Crystal Monolith
                    val r = 22.dp.toPx() * auraPulse
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(QazCyan.copy(alpha = 0.35f), Color.Transparent),
                            center = Offset(targetX, targetY),
                            radius = r * 2.1f,
                        ),
                        radius = r * 2.1f,
                        center = Offset(targetX, targetY),
                    )
                    val crystal = Path().apply {
                        moveTo(targetX, targetY - 28.dp.toPx())
                        lineTo(targetX + 14.dp.toPx(), targetY)
                        lineTo(targetX, targetY + 28.dp.toPx())
                        lineTo(targetX - 14.dp.toPx(), targetY)
                        close()
                    }
                    drawPath(crystal, color = QazCyan.copy(alpha = 0.3f))
                    drawPath(crystal, color = SpireGold, style = Stroke(width = 2.dp.toPx()))
                }

                // Floating ambient Spire ember particles
                for (i in 0 until 6) {
                    val ang = bobPhase + i * 1.05f
                    val px = w * (0.15f + i * 0.14f) + cos(ang) * 10.dp.toPx()
                    val py = h * 0.25f + sin(ang * 1.3f) * 14.dp.toPx()
                    drawCircle(
                        color = if (i % 2 == 0) SpireGold.copy(alpha = 0.55f) else SpireAmethyst.copy(alpha = 0.55f),
                        radius = 2.5.dp.toPx(),
                        center = Offset(px, py),
                    )
                }

                // Active Combat VFX overlays
                if (activeFx) {
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    when (fxKind) {
                        RpgFxKind.SLASH, RpgFxKind.HEAVY_SLASH -> {
                            val arcColor = if (fxKind == RpgFxKind.HEAVY_SLASH) QazMagenta else SpireGold
                            val sweep = if (fxKind == RpgFxKind.HEAVY_SLASH) 180f else 120f
                            val rad = (if (fxKind == RpgFxKind.HEAVY_SLASH) 56f else 42f).dp.toPx()
                            drawArc(
                                color = arcColor.copy(alpha = alpha),
                                startAngle = -65f + p * 70f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(targetX - rad, targetY - rad),
                                size = Size(rad * 2f, rad * 2f),
                                style = Stroke(width = (6.dp.toPx() * alpha).coerceAtLeast(2f), cap = StrokeCap.Round),
                            )
                            drawLine(
                                color = Color.White.copy(alpha = alpha),
                                start = Offset(targetX - rad * 0.8f, targetY - rad * 0.6f),
                                end = Offset(targetX + rad * 0.8f, targetY + rad * 0.6f),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        RpgFxKind.HEAL -> {
                            for (ring in 1..3) {
                                val r = (16f + ring * 14f + p * 20f).dp.toPx()
                                drawCircle(
                                    color = QazEmerald.copy(alpha = alpha * 0.85f),
                                    radius = r,
                                    center = Offset(heroX, heroY - p * 18.dp.toPx()),
                                    style = Stroke(width = 2.5.dp.toPx()),
                                )
                            }
                        }
                        RpgFxKind.GUARD -> {
                            drawCircle(
                                color = QazCyan.copy(alpha = alpha * 0.35f),
                                radius = 38.dp.toPx(),
                                center = Offset(heroX + 6.dp.toPx(), heroY),
                            )
                            drawCircle(
                                color = SpireGold.copy(alpha = alpha),
                                radius = 38.dp.toPx(),
                                center = Offset(heroX + 6.dp.toPx(), heroY),
                                style = Stroke(width = 3.dp.toPx()),
                            )
                        }
                        RpgFxKind.NONE -> Unit
                    }
                }
            }

            // Stage HUD Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = SpireObsidian.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, SpireGold.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = zoneName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = SpireGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (activeFx && !fxCallout.isNullOrBlank()) {
                    Surface(
                        color = SpireCrimson.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = fxCallout,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = if (battle != null) "⚔ COMBAT ACTIVE · ${battle.enemy.name}" else "✦ EXPLORING SPIRE · READY",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = if (battle != null) SpireGold else QazCyan,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}
