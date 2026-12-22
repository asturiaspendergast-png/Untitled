package com.example.qaz.power

enum class PowerProfile(
    val displayName: String,
    val shortBadge: String,
    val description: String,
) {
    BALANCED(
        displayName = "Balanced",
        shortBadge = "BAL",
        description = "Default cadence: 12s foreground HUD refresh, smooth visualizer motion, 14k terminal scrollback.",
    ),
    EFFICIENCY(
        displayName = "Efficiency",
        shortBadge = "ECO",
        description = "Conserves battery: 25s telemetry polling, ambient HUD motion off, 66ms visualizer cadence, 8k scrollback.",
    ),
    LOW_RESOURCE(
        displayName = "Low Resource",
        shortBadge = "LOW",
        description = "Minimal QAZ footprint: 45s polling, visualizer frames & HUD motion off, 4k terminal scrollback.",
    ),
    PERFORMANCE_PREVIEW(
        displayName = "Performance Preview",
        shortBadge = "MAX",
        description = "High-responsiveness diagnostics: 5s HUD polling, 24ms visualizer refresh, 24k scrollback, background tick on.",
    );

    companion object {
        fun fromName(raw: String?): PowerProfile =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}
