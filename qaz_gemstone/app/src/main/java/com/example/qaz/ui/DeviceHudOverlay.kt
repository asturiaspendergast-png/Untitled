package com.example.qaz.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.power.PowerPolicyConfig
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.TelemetryFormatters
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMuted
import com.example.ui.theme.QazSurface

@Composable
fun DeviceHudPill(
    snapshot: DeviceSnapshot,
    powerPolicy: PowerPolicyConfig,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val thermalColor = thermalAccentColor(snapshot.power.thermalState)
    val batteryText = snapshot.power.batteryPercent?.let { pct ->
        val bolt = if (snapshot.power.chargingState == ChargingState.CHARGING) "+" else ""
        "$pct%$bolt"
    } ?: "BAT N/A"

    val ramPct = TelemetryFormatters.calculateUsedPercent(
        snapshot.memory.deviceTotalBytes,
        snapshot.memory.deviceAvailableBytes,
    )
    val ramText = ramPct?.let { "RAM $it%" } ?: "RAM N/A"

    val dotAlpha = if (powerPolicy.decorativeMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "hudDotPulse")
        val anim by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hudDotAlpha",
        )
        anim
    } else {
        1f
    }

    Surface(
        color = if (expanded) QazCyan.copy(alpha = 0.22f) else QazSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (expanded) QazCyan else thermalColor.copy(alpha = 0.65f)),
        modifier = modifier
            .sizeIn(minHeight = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggleExpand)
            .testTag("device_hud_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(thermalColor),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "$batteryText · ${powerPolicy.profile.shortBadge}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (snapshot.power.chargingState == ChargingState.CHARGING) QazEmerald else QazCyan,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = "$ramText · ${snapshot.power.thermalState.label} · ${snapshot.connectivity.transportLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazMuted,
                    maxLines = 1,
                )
            }
        }
    }
}
