"""Palettes as data, rendered for the colour depth the terminal really has.

A palette is a set of *roles* (user, path, accent, …) and a colour for each. The
escape codes are generated per depth, so the same palette is truecolour on a
modern emulator, 256 colours in a plain xterm, sixteen on a serial console and
absent entirely under ``NO_COLOR``.

That is the difference between a theme and a pile of hard-coded escapes: the
theme declares intent, :func:`render` decides what the terminal can carry, and
``theme auto`` re-decides when the window changes.
"""
from __future__ import annotations

from dataclasses import dataclass
from typing import Mapping

from .caps import ANSI16, ANSI256, MONO, TRUECOLOUR

Colour = int | tuple[int, int, int] | None

#: The sixteen ANSI colours as xterm defines them.
ANSI16_RGB: tuple[tuple[int, int, int], ...] = (
    (18, 18, 24), (205, 49, 49), (13, 188, 121), (229, 229, 16),
    (36, 114, 200), (188, 63, 188), (17, 168, 205), (229, 229, 229),
    (102, 102, 102), (241, 76, 76), (35, 209, 139), (245, 245, 67),
    (59, 142, 234), (214, 112, 214), (41, 184, 219), (255, 255, 255),
)

ROLES = ("user", "path", "accent", "dim", "error", "ok", "warn", "info")


def xterm_rgb(index: int) -> tuple[int, int, int]:
    """xterm 256-colour index to RGB, exactly as the standard defines it."""
    index = max(0, min(255, index))
    if index < 16:
        return ANSI16_RGB[index]
    if index < 232:
        value = index - 16
        steps = (0, 95, 135, 175, 215, 255)
        return (steps[value // 36], steps[(value // 6) % 6], steps[value % 6])
    level = 8 + (index - 232) * 10
    return (level, level, level)


def _distance(left: tuple[int, int, int], right: tuple[int, int, int]) -> int:
    return sum((a - b) ** 2 for a, b in zip(left, right))


def nearest_ansi16(colour: Colour) -> int:
    if colour is None:
        return 7
    rgb = xterm_rgb(colour) if isinstance(colour, int) else colour
    return min(range(16), key=lambda index: _distance(rgb, ANSI16_RGB[index]))


def nearest_256(colour: Colour) -> int:
    if colour is None:
        return 7
    if isinstance(colour, int):
        return max(0, min(255, colour))
    return min(range(16, 256), key=lambda index: _distance(colour, xterm_rgb(index)))


def _sgr(colour: Colour, depth: int) -> str:
    """One foreground escape for a colour at a depth, or '' if impossible."""
    if colour is None or depth <= MONO:
        return ""
    if depth >= TRUECOLOUR:
        r, g, b = xterm_rgb(colour) if isinstance(colour, int) else colour
        return f"\x1b[38;2;{r};{g};{b}m"
    if depth >= ANSI256:
        return f"\x1b[38;5;{nearest_256(colour)}m"
    index = nearest_ansi16(colour)
    return f"\x1b[{90 + index - 8 if index >= 8 else 30 + index}m"


@dataclass(frozen=True)
class PaletteSpec:
    """What a theme wants, before the terminal has a say."""

    name: str
    description: str
    roles: tuple[tuple[str, Colour], ...]

    def colour(self, role: str) -> Colour:
        for name, value in self.roles:
            if name == role:
                return value
        raise KeyError(role)


def _spec(name: str, description: str, **roles: Colour) -> PaletteSpec:
    missing = [role for role in ROLES if role not in roles]
    if missing:
        raise ValueError(f"palette {name} is missing roles: {', '.join(missing)}")
    return PaletteSpec(name, description, tuple((role, roles[role]) for role in ROLES))


SPECS: dict[str, PaletteSpec] = {
    "prism": _spec("prism", "guild default — violet glass, cyan paths",
                   user=213, path=117, accent=219, dim=244, error=203,
                   ok=120, warn=215, info=153),
    "ember": _spec("ember", "forge colours — amber on iron",
                   user=215, path=179, accent=208, dim=240, error=196,
                   ok=142, warn=214, info=137),
    "matrix": _spec("matrix", "green rain, low glare",
                    user=120, path=84, accent=118, dim=238, error=203,
                    ok=46, warn=154, info=64),
    "ice": _spec("ice", "cold light — pale blue and white",
                 user=159, path=117, accent=195, dim=244, error=203,
                 ok=122, warn=229, info=153),
    "synth": _spec("synth", "neon violet and electric blue",
                   user=141, path=99, accent=213, dim=240, error=204,
                   ok=114, warn=222, info=111),
    "ash": _spec("ash", "greyscale, for monochrome terminals and recordings",
                 user=250, path=245, accent=255, dim=240, error=250,
                 ok=252, warn=248, info=243),
    "mono": _spec("mono", "no colour at all",
                  user=None, path=None, accent=None, dim=None, error=None,
                  ok=None, warn=None, info=None),
}

PALETTES = SPECS  #: historical name, kept so imports do not break

DEFAULT = "prism"


@dataclass(frozen=True)
class Palette:
    """A palette rendered for one colour depth; attributes are escape strings."""

    name: str
    description: str
    depth: int
    codes: Mapping[str, str]

    def __getattr__(self, role: str) -> str:  # pragma: no cover - exercised indirectly
        if role in ROLES:
            return self.codes.get(role, "")
        raise AttributeError(role)

    @property
    def reset(self) -> str:
        return "\x1b[0m" if self.depth > MONO else ""

    @property
    def colour(self) -> bool:
        return self.depth > MONO

    def paint(self, role: str, text: str) -> str:
        code = self.codes.get(role, "")
        return f"{code}{text}{self.reset}" if code else text


def render(spec: PaletteSpec, depth: int) -> Palette:
    """Turn a theme into escapes the given depth can actually display."""
    codes = {role: _sgr(spec.colour(role), depth) for role in ROLES}
    return Palette(spec.name, spec.description, depth, codes)


def get(name: str, depth: int = ANSI256) -> Palette:
    spec = SPECS.get(name) or SPECS[DEFAULT]
    return render(spec, depth)


def names() -> list[str]:
    return list(SPECS)


def auto_name(depth: int) -> str:
    """The palette 'auto' picks: mono when there is no colour, else the default."""
    return "mono" if depth <= MONO else DEFAULT
