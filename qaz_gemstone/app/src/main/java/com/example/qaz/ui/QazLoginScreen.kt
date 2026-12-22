package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.UiLayoutMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val operatorPresets = listOf("operator", "developer", "architect")

// StitchReaperOS editorial palette (honors Vera-Bishop/os/scripts/login.gd from QAZ-GEMSTONE)
private val StitchBg = Color(0xFF09080F)
private val StitchCardBg = Color(0xF20D0C13)
private val StitchTileBg = Color(0xFF15131E)
private val StitchBorder = Color(0xFF574D6B)
private val StitchRule = Color(0xFF2B2538)
private val StitchLavender = Color(0xFFC7B5DB)
private val StitchInkDark = Color(0xFF14121A)
private val StitchTextPrimary = Color(0xFFF3EFFA)
private val StitchTextMuted = Color(0xFF9C91B0)

/**
 * StitchReaperOS / QAZ GEMSTONE Local Session Profile Gate.
 * Styled after the editorial StitchReaperOS login screen in `asturiaspendergast-png/QAZ-GEMSTONE`
 * (`Vera-Bishop/vera_bishop/limbs/godot_project/os/scripts/login.gd`), with a crisp obsidian-slate
 * profile card, honest local-profile notice, lavender-pearl Continue action, and shell/tier selector.
 */
@Composable
fun QazLoginScreen(
    initialOperatorName: String,
    initialLayoutMode: UiLayoutMode,
    initialTier: IsolationTier,
    onUnlockSession: (operatorName: String, layoutMode: UiLayoutMode, tier: IsolationTier) -> Unit,
    onReplayBoot: () -> Unit,
    onCoinSound: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var operatorName by rememberSaveable(initialOperatorName) {
        mutableStateOf(initialOperatorName.ifBlank { "operator" })
    }
    var selectedLayout by rememberSaveable(initialLayoutMode) {
        mutableStateOf(initialLayoutMode)
    }
    var selectedTier by rememberSaveable(initialTier) {
        mutableStateOf(initialTier)
    }
    var clockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            clockMs = System.currentTimeMillis()
        }
    }

    val timeLabel = remember(clockMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(clockMs))
    }
    val dateLabel = remember(clockMs) {
        SimpleDateFormat("EEE, MMM d · yyyy", Locale.getDefault()).format(Date(clockMs))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(StitchBg)
            .testTag("qaz_login_screen"),
    ) {
        val isWide = maxWidth >= 680.dp

        // Atmospheric obsidian optical portal backdrop (right stage breathes on wide screens)
        Image(
            painter = painterResource(id = R.drawable.img_login_portal_bg_1797381377591),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xE809080F),
                            Color(0xB80B0A13),
                            Color(0x6609080F),
                        )
                    )
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isWide) 40.dp else 18.dp, vertical = 20.dp),
            contentAlignment = if (isWide) Alignment.CenterStart else Alignment.Center,
        ) {
            // Editorial StitchReaperOS Profile Card
            Surface(
                color = StitchCardBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StitchBorder),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .testTag("stitchreaper_profile_card"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header row: STITCHREAPEROS title + live clock
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "STITCHREAPEROS",
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.6.sp,
                                    color = StitchTextPrimary,
                                ),
                                modifier = Modifier.testTag("stitchreaper_login_title"),
                            )
                            Text(
                                text = "SESSION / PROFILE",
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 2.sp,
                                    color = StitchTextMuted,
                                ),
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = timeLabel,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StitchLavender,
                                ),
                                modifier = Modifier.testTag("login_clock_text"),
                            )
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                ),
                                color = StitchTextMuted,
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = StitchRule)

                    // Local Profile Identity Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, StitchLavender.copy(alpha = 0.85f)),
                            color = StitchTileBg,
                            modifier = Modifier.size(54.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.qaz_companion_avatar),
                                contentDescription = "Local Profile Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(CircleShape),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = operatorName.ifBlank { "operator" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = StitchTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "A local profile. No password is claimed here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StitchTextMuted,
                                modifier = Modifier.testTag("stitchreaper_local_profile_note"),
                            )
                        }
                    }

                    // Local Profile Preset Chips (48dp touch height)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        operatorPresets.forEach { preset ->
                            val selected = operatorName.equals(preset, ignoreCase = true)
                            Surface(
                                color = if (selected) StitchLavender.copy(alpha = 0.18f) else StitchTileBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) StitchLavender else StitchRule),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onCoinSound()
                                        operatorName = preset
                                    }
                                    .testTag("login_preset_$preset"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (selected) StitchLavender else StitchTextMuted,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Profile Handle Input
                    OutlinedTextField(
                        value = operatorName,
                        onValueChange = { operatorName = it.take(24) },
                        singleLine = true,
                        label = { Text("Local Profile Name", color = StitchTextMuted) },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 14.sp,
                            color = StitchTextPrimary,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StitchLavender,
                            unfocusedBorderColor = StitchBorder.copy(alpha = 0.7f),
                            cursorColor = StitchLavender,
                            focusedContainerColor = StitchTileBg,
                            unfocusedContainerColor = StitchTileBg,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                onCoinSound()
                                onUnlockSession(
                                    operatorName.trim().ifEmpty { "operator" },
                                    selectedLayout,
                                    selectedTier,
                                )
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_operator_input"),
                    )

                    // Shell Environment Selector
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "DESKTOP SHELL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 1.4.sp,
                            ),
                            color = StitchTextMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val layoutChoices = listOf(
                                UiLayoutMode.AUTO to "Auto",
                                UiLayoutMode.ANDROID_PORTRAIT to "Android UI",
                                UiLayoutMode.LINUX_DESKTOP to "Linux OS",
                            )
                            layoutChoices.forEach { (mode, label) ->
                                val active = selectedLayout == mode
                                Surface(
                                    color = if (active) StitchLavender.copy(alpha = 0.18f) else StitchTileBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (active) StitchLavender else StitchRule),
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onCoinSound()
                                            selectedLayout = mode
                                        }
                                        .testTag("login_layout_${mode.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = if (active) StitchLavender else StitchTextMuted,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Starting Isolation Tier Selector
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = StitchLavender,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "ISOLATION TIER · ${selectedTier.shortTitle}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = StitchTextMuted,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IsolationTier.entries.forEach { tier ->
                                val active = selectedTier == tier
                                Surface(
                                    color = if (active) StitchLavender.copy(alpha = 0.22f) else StitchTileBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (active) StitchLavender else StitchRule),
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onCoinSound()
                                            selectedTier = tier
                                        }
                                        .testTag("login_tier_${tier.level}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "L${tier.level}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = if (active) StitchLavender else StitchTextMuted,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = StitchRule)

                    // Primary Lavender-Pearl Continue Action (matches GitHub StitchReaperOS login.gd)
                    Button(
                        onClick = {
                            onCoinSound()
                            onUnlockSession(
                                operatorName.trim().ifEmpty { "operator" },
                                selectedLayout,
                                selectedTier,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StitchLavender,
                            contentColor = StitchInkDark,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_unlock_button"),
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = "Continue to QAZ Desktop")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Continue",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 0.8.sp,
                            ),
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    // Secondary Retry / Replay Boot Outline Action
                    OutlinedButton(
                        onClick = {
                            onCoinSound()
                            onReplayBoot()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StitchBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("login_replay_boot_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Replay Boot Splash",
                            tint = StitchLavender,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Replay Boot Sequence",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = StitchLavender,
                        )
                    }
                }
            }
        }
    }
}
