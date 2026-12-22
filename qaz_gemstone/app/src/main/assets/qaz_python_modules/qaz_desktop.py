"""QAZ App-Native Bridge `qaz_desktop` — Mobile vs QAZ Desktop Mode contracts."""

PRESETS = ["NEON_CANVAS", "GLASS_MEDALLION", "RESCUE_STATUS"]
ICON_PACKS = [
    "NEON_OUTLINE_GLYPH",
    "NEBULA_GLASS_MEDALLION",
    "RESCUE_UTILITY",
    "QAZ_SIGNATURE",
]


def presets():
    return PRESETS


def icon_packs():
    return ICON_PACKS


def mode_rules():
    return {
        "mobile_default": True,
        "movable_grid_icons_in_desktop_only": True,
        "floating_orb_exception_in_mobile": True,
    }
