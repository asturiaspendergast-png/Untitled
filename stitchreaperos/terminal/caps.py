"""What this terminal can actually do — measured, not assumed.

Every adaptive decision in StitchRIP comes from one place: this module. Colour
depth, glyph set, width, PTY availability and platform are detected once, passed
around as an immutable :class:`Caps`, and quoted by ``caps`` and ``doctor``.

The point is that a shell which *guesses* it has 24-bit colour writes escape
codes a hospital terminal renders as ``?[38;2;...``. A shell which asks the
environment, and falls back conservatively, stays readable everywhere. When a
value is uncertain the conservative answer wins, and ``Caps.depth_reason`` says
which rule produced it so ``doctor`` can explain the decision.
"""
from __future__ import annotations

import os
import platform
import shutil
import signal
import sys
from dataclasses import dataclass, replace
from typing import Mapping, TextIO

MONO = 1
ANSI16 = 16
ANSI256 = 256
TRUECOLOUR = 1 << 24

_DEPTH_NAMES = {MONO: "mono", ANSI16: "16", ANSI256: "256", TRUECOLOUR: "truecolour"}


@dataclass(frozen=True)
class Glyphs:
    """The symbols output may use. Two complete sets, never a mixture."""

    ok: str
    fail: str
    warn: str
    info: str
    bullet: str
    arrow: str
    bar: str
    check: str
    cross: str
    ellipsis: str
    dot: str
    down: str


UNICODE_GLYPHS = Glyphs(
    ok="✓", fail="✗", warn="!", info="·", bullet="•", arrow="→", bar="│",
    check="✔", cross="✘", ellipsis="…", dot="·", down="▾",
)

ASCII_GLYPHS = Glyphs(
    ok="ok", fail="!!", warn="!", info="i", bullet="*", arrow="->", bar="|",
    check="ok", cross="x", ellipsis="...", dot=".", down="v",
)

#: Everything in :data:`UNICODE_GLYPHS` that has an ASCII twin. Used when a
#: stream turns out not to be able to encode a character after all.
_FALLBACK = {
    UNICODE_GLYPHS.ok: "ok",
    UNICODE_GLYPHS.fail: "x",
    UNICODE_GLYPHS.warn: "!",
    UNICODE_GLYPHS.info: "-",
    UNICODE_GLYPHS.bullet: "*",
    UNICODE_GLYPHS.arrow: "->",
    UNICODE_GLYPHS.bar: "|",
    UNICODE_GLYPHS.check: "ok",
    UNICODE_GLYPHS.cross: "x",
    UNICODE_GLYPHS.ellipsis: "...",
    UNICODE_GLYPHS.dot: ".",
    UNICODE_GLYPHS.down: "v",
}


def _stream_encoding(stream: TextIO | None) -> str:
    encoding = getattr(stream, "encoding", None) or os.environ.get("PYTHONIOENCODING") or "utf-8"
    return encoding.split(":")[0].lower()


def _is_tty(stream: TextIO | None) -> bool:
    if stream is None:
        return False
    try:
        return bool(stream.isatty())
    except (AttributeError, ValueError, OSError):
        return False


def _size(stream: TextIO | None) -> tuple[int, int]:
    """Rows and columns, preferring the real terminal over the environment."""
    if stream is None:
        stream = sys.__stdout__
    if stream is not None:
        try:
            fileno = stream.fileno()
        except (AttributeError, ValueError, OSError):
            fileno = None
        if fileno is not None:
            try:
                size = os.get_terminal_size(fileno)
                return max(1, size.lines), max(1, size.columns)
            except OSError:
                pass
    size = shutil.get_terminal_size((80, 24))
    return max(1, size.lines), max(1, size.columns)


def _colour_depth(tty: bool, env: Mapping[str, str]) -> tuple[int, str]:
    override = env.get("STITCHRIP_COLOUR", "").strip().lower()
    if override:
        table = {"none": MONO, "mono": MONO, "1": MONO, "16": ANSI16,
                 "256": ANSI256, "true": TRUECOLOUR, "truecolour": TRUECOLOUR,
                 "truecolor": TRUECOLOUR, "24bit": TRUECOLOUR}
        if override in table:
            return table[override], f"STITCHRIP_COLOUR={override}"
        return ANSI16, f"STITCHRIP_COLOUR={override} (unrecognised, assumed 16)"
    if env.get("NO_COLOR"):
        return MONO, "NO_COLOR is set"
    term = env.get("TERM", "")
    if term == "dumb":
        return MONO, "TERM=dumb"
    if not tty:
        return MONO, "output is not a terminal"
    colourterm = env.get("COLORTERM", "").lower()
    if colourterm in ("truecolor", "24bit"):
        return TRUECOLOUR, f"COLORTERM={colourterm}"
    if "256" in term or env.get("TERM_PROGRAM") in ("iTerm.app", "WezTerm", "vscode", "Apple_Terminal"):
        return ANSI256, f"TERM={term or 'unset'} advertises 256 colours"
    return ANSI16, f"TERM={term or 'unset'} (conservative default)"


def _unicode_ok(tty: bool, encoding: str, env: Mapping[str, str]) -> tuple[bool, str]:
    override = env.get("STITCHRIP_UNICODE", "").strip().lower()
    if override in ("0", "false", "no", "off"):
        return False, "STITCHRIP_UNICODE=0"
    if override in ("1", "true", "yes", "on"):
        return True, "STITCHRIP_UNICODE=1"
    if env.get("TERM") == "dumb":
        return False, "TERM=dumb"
    if encoding.replace("-", "") not in ("utf8", "utf8mb4", "utf16", "utf32", "cp65001"):
        return False, f"stdout encoding is {encoding}"
    if not tty:
        return False, "output is not a terminal"
    return True, "UTF-8 terminal"


def _paste_support(tty: bool, term: str, env: Mapping[str, str]) -> str:
    """Whether the terminal can wrap a paste in 200~/201~ markers.

    Most modern terminals can. The markers are harmless when a terminal does
    not know them, but a shell that promises paste handling on a serial console
    is lying, so a non-tty or ``dumb`` terminal gets ``plain``.
    """
    override = env.get("STITCHRIP_PASTE", "").strip().lower()
    if override in ("1", "on", "yes", "bracketed"):
        return "bracketed"
    if override in ("0", "off", "no", "plain"):
        return "plain"
    if not tty or term in ("", "dumb"):
        return "plain"
    return "bracketed"


def _available_signals() -> tuple[str, ...]:
    names = ("SIGINT", "SIGTERM", "SIGHUP", "SIGTSTP", "SIGCONT", "SIGWINCH",
             "SIGQUIT", "SIGUSR1")
    return tuple(name for name in names if hasattr(signal, name))


def _platform_facts(env: Mapping[str, str]) -> dict[str, bool]:
    release = platform.release().lower()
    return {
        "windows": os.name == "nt",
        "termux": bool(env.get("TERMUX_VERSION")) or "com.termux" in env.get("PREFIX", ""),
        "wsl": "microsoft" in release,
        "android": "ANDROID_ROOT" in env or "ANDROID_DATA" in env,
    }


@dataclass(frozen=True)
class Caps:
    """An immutable snapshot of what the current output stream supports."""

    tty: bool
    rows: int
    cols: int
    term: str
    term_program: str
    colourterm: str
    depth: int
    depth_reason: str
    encoding: str
    unicode: bool
    unicode_reason: str
    platform: str
    release: str
    machine: str
    python: str
    shell: str
    readline: bool
    is_windows: bool
    is_termux: bool
    is_wsl: bool
    is_android: bool
    no_color: bool
    #: "bracketed" when the glass can wrap a paste, else "plain".
    paste: str = "plain"
    #: Signal names this host can deliver, in a stable order.
    signals: tuple[str, ...] = ()
    #: The depth actually used for output (equals depth after overrides).
    color_depth_effective: int = 0

    # ------------------------------------------------------------- derived
    @property
    def depth_name(self) -> str:
        return _DEPTH_NAMES.get(self.depth, str(self.depth))

    @property
    def colour(self) -> bool:
        return self.depth > MONO

    @property
    def glyphs(self) -> Glyphs:
        return UNICODE_GLYPHS if self.unicode else ASCII_GLYPHS

    @property
    def size(self) -> tuple[int, int]:
        return self.rows, self.cols

    def with_size(self, rows: int, cols: int) -> "Caps":
        return replace(self, rows=max(1, rows), cols=max(1, cols))

    def resize(self) -> "Caps":
        """Re-read the window size; cheap enough to do once per prompt."""
        rows, cols = _size(sys.__stdout__)
        return self.with_size(rows, cols)

    def as_dict(self) -> dict[str, object]:
        """The stable JSON shape quoted by ``stitchrip --caps`` and ``caps --json``."""
        return {
            "tty": self.tty, "rows": self.rows, "cols": self.cols,
            "term": self.term, "term_program": self.term_program,
            "colourterm": self.colourterm, "depth": self.depth,
            "depth_name": self.depth_name, "depth_reason": self.depth_reason,
            "encoding": self.encoding, "unicode": self.unicode,
            "unicode_reason": self.unicode_reason, "platform": self.platform,
            "release": self.release, "machine": self.machine,
            "python": self.python, "shell": self.shell, "readline": self.readline,
            "termux": self.is_termux, "wsl": self.is_wsl,
            "android": self.is_android, "windows": self.is_windows,
            "paste": self.paste, "signals": list(self.signals),
            "color_depth_effective": self.color_depth_effective,
        }


def caps_json(caps: Caps, config_path: object = None) -> dict[str, object]:
    """The schema ``caps --json`` promises: a flat, JSON-safe, ordered report.

    Keys are added at the end, never renamed, so a script that reads
    ``depth_name`` today keeps working when a new fact is measured.
    """
    data = caps.as_dict()
    data["platform_label"] = platform_label(caps)
    if config_path is not None:
        data["config"] = str(config_path)
    return data


def has_readline() -> bool:
    try:
        import readline  # noqa: F401
    except ImportError:
        return False
    return True


def _shell_name(env: Mapping[str, str]) -> str:
    shell = env.get("SHELL") or env.get("COMSPEC") or ""
    return os.path.basename(shell) or "unknown"


def detect(stream: TextIO | None = None, env: Mapping[str, str] | None = None) -> Caps:
    """Measure the terminal attached to ``stream`` (default: stdout)."""
    stream = stream if stream is not None else sys.stdout
    env = env if env is not None else os.environ
    tty = _is_tty(stream)
    rows, cols = _size(stream)
    encoding = _stream_encoding(stream)
    depth, depth_reason = _colour_depth(tty, env)
    unicode_ok, unicode_reason = _unicode_ok(tty, encoding, env)
    facts = _platform_facts(env)
    return Caps(
        tty=tty, rows=rows, cols=cols,
        term=env.get("TERM", ""), term_program=env.get("TERM_PROGRAM", ""),
        colourterm=env.get("COLORTERM", ""), depth=depth, depth_reason=depth_reason,
        encoding=encoding, unicode=unicode_ok, unicode_reason=unicode_reason,
        platform=platform.system(), release=platform.release(),
        machine=platform.machine(), python=platform.python_version(),
        shell=_shell_name(env), readline=has_readline(),
        is_windows=facts["windows"], is_termux=facts["termux"],
        is_wsl=facts["wsl"], is_android=facts["android"],
        no_color=bool(env.get("NO_COLOR")),
        paste=_paste_support(tty, env.get("TERM", ""), env),
        signals=_available_signals(),
        color_depth_effective=depth,
    )


def collapses(text: str, encoding: str) -> str:
    """Replace characters the stream cannot encode with their ASCII twin."""
    try:
        text.encode(encoding)
        return text
    except (UnicodeEncodeError, LookupError):
        for wide, narrow in _FALLBACK.items():
            text = text.replace(wide, narrow)
        return text.encode(encoding, "replace").decode(encoding, "replace")


def platform_label(caps: Caps) -> str:
    """One honest word for the host, used by every report."""
    if caps.is_termux:
        return "termux"
    if caps.is_windows:
        return "windows"
    if caps.is_android:
        return "android"
    if caps.is_wsl:
        return "wsl"
    return caps.platform.lower()
