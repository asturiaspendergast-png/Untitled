package com.example.qaz.power

import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.TelemetryFormatters
import com.example.qaz.telemetry.ThermalState

enum class PowerActionId {
    SWITCH_EFFICIENCY,
    SWITCH_LOW_RESOURCE,
    TRIM_TERMINAL_BUFFERS,
    PAUSE_MEDIA_ENGINE,
    STOP_IDLE_X11,
}

data class PowerRecommendation(
    val id: String,
    val title: String,
    val detail: String,
    val severity: String,
    val actionId: PowerActionId? = null,
    val actionLabel: String? = null,
)

object PowerAdvisor {

    fun buildRecommendations(
        snapshot: DeviceSnapshot,
        policy: PowerPolicyConfig,
        activePtyCount: Int,
        openFloatingWindowCount: Int,
        isMediaPlaying: Boolean,
        isX11Running: Boolean,
        x11WindowCount: Int,
        totalTranscriptChars: Int,
    ): List<PowerRecommendation> {
        val list = mutableListOf<PowerRecommendation>()
        val battery = snapshot.power.batteryPercent
        val discharging = snapshot.power.chargingState == ChargingState.DISCHARGING ||
            snapshot.power.chargingState == ChargingState.NOT_CHARGING
        val thermal = snapshot.power.thermalState

        if (thermal.severityRank >= ThermalState.MODERATE.severityRank) {
            list += PowerRecommendation(
                id = "rec_thermal",
                title = "Thermal state: ${thermal.label}",
                detail = "Android reports ${thermal.label} thermal headroom. Switching QAZ to Low Resource reduces visualizer & polling work.",
                severity = "WARN",
                actionId = if (policy.profile != PowerProfile.LOW_RESOURCE) PowerActionId.SWITCH_LOW_RESOURCE else null,
                actionLabel = if (policy.profile != PowerProfile.LOW_RESOURCE) "Use Low Resource" else null,
            )
        }

        if (battery != null && battery <= 20 && discharging && policy.profile != PowerProfile.EFFICIENCY && policy.profile != PowerProfile.LOW_RESOURCE) {
            list += PowerRecommendation(
                id = "rec_low_battery",
                title = "Low battery ($battery% discharging)",
                detail = "Switch QAZ to Efficiency or Low Resource to slow telemetry polling and disable decorative HUD animations.",
                severity = "WARN",
                actionId = PowerActionId.SWITCH_EFFICIENCY,
                actionLabel = "Use Efficiency",
            )
        }

        if (snapshot.power.batterySaverEnabled == true && policy.profile == PowerProfile.PERFORMANCE_PREVIEW) {
            list += PowerRecommendation(
                id = "rec_saver_conflict",
                title = "Android Battery Saver is active",
                detail = "System Battery Saver is enabled while QAZ is in Performance Preview. Consider Balanced or Efficiency.",
                severity = "INFO",
                actionId = PowerActionId.SWITCH_EFFICIENCY,
                actionLabel = "Match Efficiency",
            )
        }

        val usedRamPct = TelemetryFormatters.calculateUsedPercent(
            snapshot.memory.deviceTotalBytes,
            snapshot.memory.deviceAvailableBytes,
        )
        if (snapshot.memory.isLowMemory == true || (usedRamPct != null && usedRamPct >= 85)) {
            list += PowerRecommendation(
                id = "rec_high_ram",
                title = "Elevated device memory pressure (${usedRamPct?.let { "$it% used" } ?: "lowMemory"})",
                detail = "Trim QAZ terminal transcript buffers or minimize unused floating windows to reduce app heap & retain headroom.",
                severity = "WARN",
                actionId = PowerActionId.TRIM_TERMINAL_BUFFERS,
                actionLabel = "Trim Transcripts",
            )
        }

        if (isMediaPlaying) {
            list += PowerRecommendation(
                id = "rec_media",
                title = "SkullGems v1.0 audio & visualizer active",
                detail = "Audio synthesis and visualizer frames consume continuous CPU. Pause playback when not listening.",
                severity = "INFO",
                actionId = PowerActionId.PAUSE_MEDIA_ENGINE,
                actionLabel = "Pause Player",
            )
        }

        if (isX11Running && x11WindowCount <= 1) {
            list += PowerRecommendation(
                id = "rec_x11",
                title = "X11 loopback socket active (127.0.0.1:${snapshot.health.x11Port})",
                detail = "Stop the local X11 socket listener if no X11 client sessions need forwarding.",
                severity = "INFO",
                actionId = PowerActionId.STOP_IDLE_X11,
                actionLabel = "Stop X11 Host",
            )
        }

        if (totalTranscriptChars > policy.terminalScrollbackChars) {
            list += PowerRecommendation(
                id = "rec_scrollback",
                title = "Transcript exceeds profile cap (${totalTranscriptChars} chars)",
                detail = "Trim active terminal transcripts to keep UI text layout fast under ${policy.profile.displayName}.",
                severity = "INFO",
                actionId = PowerActionId.TRIM_TERMINAL_BUFFERS,
                actionLabel = "Trim Now",
            )
        }

        if (list.isEmpty()) {
            list += PowerRecommendation(
                id = "rec_nominal",
                title = "QAZ workload nominal ($activePtyCount PTY · $openFloatingWindowCount floating)",
                detail = "No local QAZ power bottlenecks detected under ${policy.profile.displayName} profile.",
                severity = "OK",
            )
        }

        return list
    }
}
