package com.example.qaz.power

data class PowerPolicyConfig(
    val profile: PowerProfile,
    val telemetryIntervalMs: Long,
    val decorativeMotionEnabled: Boolean,
    val previewRefreshEnabled: Boolean,
    val visualizerDelayMs: Long,
    val terminalScrollbackChars: Int,
    val backgroundDiagnosticsEnabled: Boolean,
) {
    val summaryLine: String
        get() = "Poll ${telemetryIntervalMs / 1000}s · Motion ${if (decorativeMotionEnabled) "ON" else "OFF"} · " +
            "Viz ${if (previewRefreshEnabled) "${visualizerDelayMs}ms" else "OFF"} · Scroll ${terminalScrollbackChars / 1000}k"
}

object PowerPolicy {

    val osLimitationDisclosures: List<String> = listOf(
        "QAZ operates inside standard Android app sandbox limits without root or device-owner privileges.",
        "QAZ cannot modify CPU governors, overclock frequencies, change kernel schedulers, or force hardware cooling.",
        "QAZ cannot kill, freeze, or suspend other Android applications, nor override Android Doze / OEM battery savers.",
        "Selected profiles directly tune QAZ-local behavior only: HUD polling cadence, visualizer refresh, decorative animations, and terminal buffer retention.",
    )

    fun forProfile(profile: PowerProfile): PowerPolicyConfig = when (profile) {
        PowerProfile.BALANCED -> PowerPolicyConfig(
            profile = profile,
            telemetryIntervalMs = 12_000L,
            decorativeMotionEnabled = true,
            previewRefreshEnabled = true,
            visualizerDelayMs = 36L,
            terminalScrollbackChars = 14_000,
            backgroundDiagnosticsEnabled = false,
        )

        PowerProfile.EFFICIENCY -> PowerPolicyConfig(
            profile = profile,
            telemetryIntervalMs = 25_000L,
            decorativeMotionEnabled = false,
            previewRefreshEnabled = true,
            visualizerDelayMs = 66L,
            terminalScrollbackChars = 8_000,
            backgroundDiagnosticsEnabled = false,
        )

        PowerProfile.LOW_RESOURCE -> PowerPolicyConfig(
            profile = profile,
            telemetryIntervalMs = 45_000L,
            decorativeMotionEnabled = false,
            previewRefreshEnabled = false,
            visualizerDelayMs = 120L,
            terminalScrollbackChars = 4_000,
            backgroundDiagnosticsEnabled = false,
        )

        PowerProfile.PERFORMANCE_PREVIEW -> PowerPolicyConfig(
            profile = profile,
            telemetryIntervalMs = 5_000L,
            decorativeMotionEnabled = true,
            previewRefreshEnabled = true,
            visualizerDelayMs = 24L,
            terminalScrollbackChars = 24_000,
            backgroundDiagnosticsEnabled = true,
        )
    }
}
