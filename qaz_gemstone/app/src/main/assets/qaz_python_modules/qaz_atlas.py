"""QAZ App-Native Bridge `qaz_atlas` — 7-sheet / 190-entry 4K Icon Atlas Pack."""

ATLAS_SHEETS = 7
ATLAS_ENTRIES = 190
FAMILIES = [
    "APP_ICON_CORE_PACK",
    "MASCOT_STYLE_APPEARANCE",
    "MASCOT_EXPRESSION_MOOD",
    "BUBBLE_SHIP_TRANSFORMATION",
    "ARCADE_COMBAT_FX",
]


def status():
    return {
        "sheets": ATLAS_SHEETS,
        "entries": ATLAS_ENTRIES,
        "families": FAMILIES,
        "orthogonal_mood_vs_style": True,
    }


def families():
    return FAMILIES
