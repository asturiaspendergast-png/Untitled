"""QAZ App-Native Bridge `qaz_gems` — isolated Hidden GEMS QAZ Shuttle Arcade."""

ALIEN_FAMILIES = [
    "BUBBLE_FRY_SWARM",
    "PRISM_RAY",
    "LANTERN_DRIFTER",
    "CROWN_JELLYFISH_BOSS",
]


def rules():
    return {
        "capture_threshold_hits": 5,
        "shuttle_activation_taps": 4,
        "mutates_real_desktop_shortcuts": False,
        "hud_restricted_to_gameplay": True,
    }


def alien_families():
    return ALIEN_FAMILIES


def isolation_guarantee():
    return "Decorative GameOnlyAppPlanet instances only; real DesktopAppEntity rows are never modified."
