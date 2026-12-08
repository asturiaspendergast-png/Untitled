"""StitchRIP: the shell that runs inside the glass.

A program, not a mode of the emulator. It talks to whatever terminal it is
attached to by printing ANSI and reading lines, which is why the same code runs
in StitchReaperOS, in a Linux console, in Termux on Android, and inside the
RPG's terminal panel.

Dispatch order is the one a user expects: history expansion, then alias
expansion, then the builtin registry, then the host shell. Builtins can be
chained with ``|`` because their output is just text; anything involving a real
program, redirect or control operator is handed to ``sh`` unchanged, because a
half-reimplemented shell is worse than a delegating one.

The shell adapts rather than assumes: colour depth, glyph set, prompt size and
pager height all come from :mod:`caps`, and every one of those decisions can be
explained with ``caps`` or ``doctor``.
"""
from __future__ import annotations

import codecs
import io
import os
import re
import shlex
import shutil
import signal
import subprocess
import sys
import time
from dataclasses import dataclass, field
from pathlib import Path
from typing import Callable, Iterable, TextIO

from . import bootchain
from . import caps as caps_module
from . import commands as command_module
from . import theme
from .vfs import Vfs, VfsError
from .caps import Caps, detect
from .commands import CODENAME, OS_NAME, VERSION, canonical
from .config import (
    Config, config_home, config_path, env_for_caps, history_path, log_dir,
)
from .paste import normalize_line
from .text import clip, clip_left, display_width, wrap_ansi

BANNER = r"""
   _____ __  __ ____   ______ ______  ____  ____
  / ___// / / //  _/  /_  __// ____/ / __ \/ __/
  \__ \/ /_/ / / /     / /  / /     / /_/ / _/
 ___/ / __  /_/ /     / /  / /___  / ____/ /___
/____/_/ /_/____/    /_/   \____/ /_/   /____/
"""

#: Non-printing sequences readline must not count towards the prompt width.
_READLINE_ESCAPE = re.compile(r"\x1b\[[0-9;?]*[A-Za-z]")

#: Backwards-compatible names for code that imported them from the shell.
PALETTES = theme.SPECS
BUILTINS = {name: item.summary for name, item in command_module.COMMANDS.items()}

_SH = shutil.which("sh")


@dataclass(frozen=True)
class Resolution:
    kind: str  # alias | builtin | external | missing
    value: str | None = None
    source: str = ""  # alias | builtin | PATH | direct


@dataclass
class AuditLog:
    """A timestamped record of commands and statuses — not of screen output."""

    enabled: bool
    directory: Path
    path: Path | None = None
    entries: int = 0
    _handle: TextIO | None = field(default=None, repr=False)

    @property
    def active(self) -> bool:
        return self._handle is not None and not self._handle.closed

    def start(self) -> Path | None:
        if self.active:
            return self.path
        try:
            self.directory.mkdir(parents=True, exist_ok=True)
            stamp = time.strftime("%Y%m%d-%H%M%S")
            self.path = self.directory / f"session-{stamp}.log"
            self._handle = open(self.path, "a", encoding="utf-8", buffering=1)
            self._handle.write(f"# {OS_NAME} audit · {CODENAME} {VERSION} · "
                               f"{time.strftime('%Y-%m-%d %H:%M:%S')}\n")
        except OSError:
            self._handle = None
            return None
        self.enabled = True
        return self.path

    def stop(self) -> Path | None:
        path = self.path
        if self.active:
            self._flush_output()
        if self._handle is not None:
            try:
                self._handle.close()
            finally:
                self._handle = None
        return path if path and path.exists() else None

    def record(self, line: str, status: int) -> None:
        if not self.active:
            return
        stamp = time.strftime("%H:%M:%S")
        self._handle.write(f"{stamp} [{status:>3}] {line}\n")  # type: ignore[union-attr]
        self.entries += 1

    # ------------------------------------------------------------- output tee
    output_lines: int = 0
    _partial: str = ""

    def output(self, text: str) -> None:
        """Record program output, one line at a time, with a gutter."""
        if not self.active or not text:
            return
        text = self._ANSI.sub("", text).replace("\r\n", "\n").replace("\r", "\n")
        lines = (self._partial + text).split("\n")
        self._partial = lines.pop()
        for line in lines:
            self._handle.write(f"{time.strftime('%H:%M:%S')}  | {line}\n")  # type: ignore[union-attr]
            self.output_lines += 1

    def _flush_output(self) -> None:
        if self._partial and self.active:
            self._handle.write(f"{time.strftime('%H:%M:%S')}  | {self._partial}\n")  # type: ignore[union-attr]
            self.output_lines += 1
            self._partial = ""

    _ANSI = re.compile(r"\x1b\[[0-9;?]*[A-Za-z]")


class Shell:
    """A line-oriented shell with a registry, history, aliases and a real prompt."""

    def __init__(self, *, out: TextIO | None = None, err: TextIO | None = None,
                 palette: str | theme.Palette | None = None, banner: bool = True,
                 hostname: str | None = None, user: str | None = None,
                 config: Config | None = None, caps: Caps | None = None,
                 home: Path | None = None, interactive: bool | None = None,
                 key_source: Callable[[int], str] | None = None,
                 boot_dir: Path | str | None = None,
                 boot_enabled: bool = True,
                 vfs_root: Path | str | None = None) -> None:
        self.out = out or sys.stdout
        self.err = err or sys.stderr
        self.config = config if config is not None else Config.load()
        if home is not None:
            self.config_home = home
        elif self.config.source:
            self.config_home = Path(self.config.source).parent
        else:
            self.config_home = config_home()
        self.config_path = config_path(self.config_home)
        self.history_path = history_path(self.config_home)
        self.log_dir = log_dir(self.config_home)
        self.caps = caps or detect(self.out, env_for_caps(self.config))
        name = palette if isinstance(palette, str) else self.config.palette
        self.palette = (palette if isinstance(palette, theme.Palette)
                        else theme.get(name, self.caps.depth))
        self.glyphs = self.caps.glyphs
        self.block = "\u2588" if self.caps.unicode else "#"
        self.banner = banner
        self.banner_text = BANNER
        self.hostname = hostname or _env("HOSTNAME") or _node()
        self.user = user or _env("USER", _env("USERNAME", "stitch"))
        self.interactive = (sys.stdin.isatty() and sys.stdout.isatty()
                            if interactive is None else interactive)
        self.aliases: dict[str, str] = dict(self.config.aliases)
        self.variables: dict[str, str] = {}
        self.history: list[str] = []
        self.should_exit = False
        self.exit_status = 0
        self.last_status = 0
        self.started = time.time()
        self.pipe_text: str | None = None
        self.source_stack: list[str] = []
        self.positional: list[str] = []
        self.script_name = ""
        self.return_requested = False
        self.directory_stack: list[str] = []
        enabled = boot_enabled and os.environ.get("STITCHRIP_BOOT", "").strip().lower() \
            not in {"0", "off", "no", "false"}
        self.boot_enabled = enabled
        self.boot_dir = (Path(boot_dir).expanduser() if boot_dir is not None
                         else bootchain.boot_directory())
        self.boot_status = 0
        self.boot_results: tuple[bootchain.BootResult, ...] = ()
        self.vfs = Vfs()
        if vfs_root is not None:
            self.vfs.mount_host("/", vfs_root, label="root")
        self.audit = AuditLog(self.config.audit, self.log_dir)
        self._key_source = key_source
        self._completion_installed = False
        self.capture_external = False
        self.resize_count = 0
        self._old_winch: object | None = None
        if "LS_COLORS" not in os.environ:
            os.environ["LS_COLORS"] = DEFAULT_LS_COLORS

    # ------------------------------------------------------------------ shapes
    @property
    def cols(self) -> int:
        return self.caps.cols

    @property
    def rows(self) -> int:
        return self.caps.rows

    @property
    def cwd(self) -> str:
        return os.getcwd()

    # ---------------------------------------------------------------------- io
    def write(self, text: str = "", *, end: str = "\n") -> None:
        payload = f"{text}{end}"
        if not self.caps.unicode or self.caps.encoding not in ("utf-8", "utf8", "cp65001"):
            payload = caps_module.collapses(payload, self.caps.encoding or "utf-8")
        try:
            self.out.write(payload)
        except UnicodeEncodeError:
            self.out.write(caps_module.collapses(payload, self.caps.encoding or "ascii"))
        self.out.flush()

    def fail(self, text: str) -> None:
        self.out.write(f"{self.palette.error}{text}{self.palette.reset}\n")
        self.out.flush()

    def write_raw(self, text: str) -> None:
        """Write captured program output exactly, with no added newline."""
        if not text:
            return
        try:
            self.out.write(text)
        except UnicodeEncodeError:
            self.out.write(caps_module.collapses(text, self.caps.encoding or "ascii"))
        self.out.flush()

    def paint(self, role: str, text: str) -> str:
        return self.palette.paint(role, text)

    def inverse(self, text: str) -> str:
        return f"\x1b[7m{text}\x1b[0m" if self.caps.colour else f"-- {text} --"

    # ------------------------------------------------------------------ prompt
    def prompt(self) -> str:
        # Width is re-read here, not at startup: a window resized mid-session
        # must not leave a prompt that wraps and fights the user's typing.
        self.caps = self.caps.resize()
        path = self._short_path()
        mode = self.config.prompt
        if mode == "auto":
            mode = "full" if self.cols >= 72 else "short" if self.cols >= 40 else "minimal"
        user, host = self.user, self.hostname
        if display_width(user) > 12:
            user = clip(user, 12)
        if display_width(host) > 12:
            host = clip(host, 12)
        if mode == "full" and display_width(user) + display_width(host) + display_width(path) + 3 > self.cols - 2:
            mode = "short"
        if mode == "short" and display_width(path) + 3 > self.cols - 2:
            mode = "minimal"

        if mode == "minimal":
            visible = "$ "
            painted = f"{self.paint('accent', '$')} "
        elif mode == "short":
            visible = f"{path}$ "
            painted = f"{self.paint('path', path)}{self.paint('accent', '$')} "
        else:
            visible = f"{user}@{host}:{path}$ "
            painted = (f"{self.paint('user', user)}@{self.paint('user', host)}"
                       f"{self.paint('dim', ':')}{self.paint('path', path)}"
                       f"{self.paint('accent', '$')} ")
        if display_width(visible) > self.cols:
            visible = clip_left(visible, self.cols)
            painted = self.paint("accent", visible)
        # The markers are for readline only. A captured prompt must not carry
        # control bytes, and `prompt` prints one outside an interactive session.
        #
        # They wrap only the non-printing escapes, never the visible text: a
        # prompt hidden wholesale is measured as zero columns, and readline then
        # breaks every wrapped row in the wrong place. This is the long-line
        # redraw bug, fixed at its cause rather than worked around.
        if self.caps.readline and self.interactive:
            return _READLINE_ESCAPE.sub(
                lambda match: "\001" + match.group(0) + "\002", painted)
        return painted

    def _short_path(self) -> str:
        home = os.path.expanduser("~")
        cwd = os.getcwd()
        if home and cwd == home:
            shown = "~"
        elif home and cwd.startswith(home + os.sep):
            shown = "~" + cwd[len(home):]
        else:
            shown = cwd
        return shorten_path(shown, max(8, self.cols - 24))

    # ------------------------------------------------------------- resolution
    def resolve(self, name: str) -> Resolution:
        if name in self.aliases:
            return Resolution("alias", self.aliases[name], "alias")
        key = canonical(name)
        if key is not None:
            return Resolution("builtin", key, "builtin")
        if os.sep in name or (os.altsep and os.altsep in name):
            candidate = os.path.abspath(os.path.expanduser(name))
            if os.path.isfile(candidate) and os.access(candidate, os.X_OK):
                return Resolution("external", candidate, "direct")
            return Resolution("missing", None, "direct")
        found = shutil.which(name)
        if found:
            return Resolution("external", os.path.abspath(found), "PATH")
        return Resolution("missing", None, "PATH")

    def resolve_all(self, name: str) -> list[Resolution]:
        """Every place a name resolves: alias, builtin, then every PATH hit."""
        results: list[Resolution] = []
        if name in self.aliases:
            results.append(Resolution("alias", self.aliases[name], "alias"))
        key = canonical(name)
        if key is not None:
            results.append(Resolution("builtin", key, "builtin"))
        if os.sep in name or (os.altsep and os.altsep in name):
            candidate = os.path.abspath(os.path.expanduser(name))
            if os.path.isfile(candidate) and os.access(candidate, os.X_OK):
                results.append(Resolution("external", candidate, "direct"))
            return results
        for directory in os.environ.get("PATH", "").split(os.pathsep):
            if not directory:
                continue
            candidate = os.path.join(directory, name)
            if os.path.isfile(candidate) and os.access(candidate, os.X_OK):
                absolute = os.path.abspath(candidate)
                if not any(item.value == absolute for item in results):
                    results.append(Resolution("external", absolute, "PATH"))
        return results

    # ------------------------------------------------------------- expansion
    def _expand_history(self, line: str) -> str:
        token = line.split(maxsplit=1)[0] if line.strip() else ""
        if not token.startswith("!") or token == "!":
            return line
        if token == "!!":
            if not self.history:
                return line
            return self.history[-1]
        if token[1:].isdigit():
            index = int(token[1:])
            if 1 <= index <= len(self.history):
                return self.history[index - 1]
        return line

    def _expand_alias(self, line: str) -> str:
        for _ in range(16):
            match = re.match(r"(\S+)(\s*)(.*)$", line, re.S)
            if not match:
                return line
            name, gap, rest = match.groups()
            value = self.aliases.get(name)
            if value is None:
                return line
            line = value + (gap + rest if rest else "")
        return line

    # ---------------------------------------------------------- word expansion
    def _variable(self, name: str) -> str:
        if name == "?":
            return str(self.last_status)
        if name == "$":
            return str(os.getpid())
        if name == "#":
            return str(len(self.positional))
        if name == "0":
            return self.script_name or "stitchrip"
        if name.isdigit():
            index = int(name)
            return self.positional[index - 1] if 1 <= index <= len(self.positional) else ""
        if name in ("@", "*"):
            return " ".join(self.positional)
        if name in self.variables:
            return self.variables[name]
        return os.environ.get(name, "")

    @staticmethod
    def _escape_value(value: str, *, quoted: bool) -> str:
        """Make a substituted value survive the next ``shlex`` parse.

        Unquoted values keep their whitespace so they still field-split like a
        shell; quotes, backslashes and dollars are escaped so a value cannot
        terminate a quote or expand a second time. Inside double quotes the
        whitespace must stay literal.
        """
        value = value.replace("\\", "\\\\").replace('"', '\\"')
        value = value.replace("$", "\\$").replace("`", "\\`")
        if not quoted:
            value = value.replace("'", "\\'")
        return value

    @staticmethod
    def _tilde(word: str) -> str | None:
        """Expand a leading ~, ~user, ~+ or ~-, or return None if unknown."""
        name = word.split("/", 1)[0]
        rest = word[len(name):]
        if name == "~":
            home = os.environ.get("HOME") or os.path.expanduser("~")
            return home + rest if home and home != "~" else None
        if name == "~+":
            return os.environ.get("PWD", "") + rest
        if name == "~-":
            return os.environ.get("OLDPWD", "") + rest
        try:
            import pwd

            return pwd.getpwnam(name[1:]).pw_dir + rest
        except (ImportError, KeyError):
            return None

    def _expand_words(self, text: str) -> str:
        """Expand variables and a leading tilde, without ``eval``.

        Quotes are respected: single quotes are literal, double quotes allow
        variables but not field splitting, and a backslash protects the next
        character. The result is still shell text, ready for ``shlex``.
        """
        out: list[str] = []
        quote: str | None = None
        token_start = True
        index = 0
        while index < len(text):
            char = text[index]
            if quote == "'":
                out.append(char)
                if char == "'":
                    quote = None
                index += 1
                continue
            if quote == '"':
                if char == "\\" and index + 1 < len(text):
                    out.append(char)
                    out.append(text[index + 1])
                    index += 2
                    continue
                if char == '"':
                    quote = None
                    out.append(char)
                    index += 1
                    continue
                if char == "$":
                    value, index = self._substitution(text, index)
                    out.append(self._escape_value(value, quoted=True))
                    continue
                out.append(char)
                index += 1
                continue
            if char == "\\" and index + 1 < len(text):
                out.append(char)
                out.append(text[index + 1])
                index += 2
                token_start = False
                continue
            if char in "'\"":
                quote = char
                out.append(char)
                token_start = False
                index += 1
                continue
            if char.isspace():
                out.append(char)
                token_start = True
                index += 1
                continue
            if char == "~" and token_start:
                word = re.match(r"(?:\\.|[^\s])+", text[index:])
                raw = word.group(0) if word else "~"
                candidate = re.sub(r"\\(.)", r"\1", raw)
                expanded = self._tilde(candidate)
                if expanded is not None:
                    # A tilde result is one word, so spaces must be escaped.
                    out.append(self._escape_value(expanded, quoted=False).replace(" ", "\\ "))
                    index += len(raw)
                    token_start = False
                    continue
            if char == "$":
                value, index = self._substitution(text, index)
                out.append(self._escape_value(value, quoted=False))
                token_start = False
                continue
            if char == "=":
                out.append(char)
                token_start = True
                index += 1
                continue
            out.append(char)
            token_start = False
            index += 1
        if quote is not None:
            raise ValueError(f"unterminated {quote} quote")
        return "".join(out)

    def _substitution(self, text: str, index: int) -> tuple[str, int]:
        assert text[index] == "$"
        start = index
        index += 1
        if index >= len(text):
            return "$", index
        if text[index] == "{":
            end = text.find("}", index + 1)
            if end < 0:
                raise ValueError("unterminated ${...} expansion")
            name = text[index + 1:end]
            if not re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*|[?$#@*]|[0-9]+", name):
                raise ValueError(f"bad substitution: ${{{name}}}")
            return self._variable(name), end + 1
        if text[index] in "?$#@*0123456789":
            return self._variable(text[index]), index + 1
        match = re.match(r"[A-Za-z_][A-Za-z0-9_]*", text[index:])
        if match:
            name = match.group(0)
            return self._variable(name), index + len(name)
        return "$", start + 1

    # ---------------------------------------------------------------- history
    def _remember(self, line: str, *, ignore: bool = False) -> None:
        if ignore or (self.config.history_ignore_space and line.startswith(" ")):
            return
        if self.config.history_dedupe and self.history and self.history[-1] == line:
            return
        self.history.append(line)
        limit = self.config.history_size
        if limit and len(self.history) > limit:
            del self.history[:-limit]
        if self.interactive:
            self.save_history()

    def load_history(self) -> None:
        if not self.config.history_size:
            return
        try:
            lines = self.history_path.read_text(encoding="utf-8", errors="replace").splitlines()
        except OSError:
            return
        self.history = [line for line in lines if line][-self.config.history_size:]

    def save_history(self) -> bool:
        if not self.config.history_size:
            return False
        try:
            self.history_path.parent.mkdir(parents=True, exist_ok=True)
            temporary = self.history_path.with_name(self.history_path.name + ".tmp")
            temporary.write_text("\n".join(self.history[-self.config.history_size:]) + "\n",
                                 encoding="utf-8")
            os.replace(temporary, self.history_path)
            return True
        except OSError as exc:
            self.config.problems.append(f"history: {exc}")
            return False

    # ----------------------------------------------------------------- config
    def save_config(self) -> bool:
        try:
            self.config.save(self.config_path)
            return True
        except OSError as exc:
            self.config.problems.append(f"config: {exc}")
            return False

    def reload_theme(self) -> None:
        self.caps = detect(self.out, env_for_caps(self.config))
        self.palette = theme.get(self.config.palette, self.caps.depth)
        self.glyphs = self.caps.glyphs
        self.block = "\u2588" if self.caps.unicode else "#"

    # ---------------------------------------------------------------- execute
    def execute(self, line: str, *, record: bool = True) -> int:
        """Run one line. Returns the status the shell would report."""
        ignored = line[:1].isspace()
        # A bracketed paste that reached the shell directly is folded to one
        # line; markers are not commands and newlines are not Enter presses.
        raw = normalize_line(line).strip()
        if not raw:
            return 0
        if record:
            expanded = self._expand_history(raw)
            if expanded != raw:
                self.write(expanded)
            raw = expanded
            self._remember(raw, ignore=ignored)
        else:
            raw = self._expand_history(raw)
        stages = self._split_pipeline(raw)
        if stages is None:
            status = self._external(raw)
        elif len(stages) > 1:
            status = self._pipeline(stages)
        else:
            status = self._run_stage(stages[0])
        if record:
            self.audit.record(raw, status)
        self.last_status = status
        return status

    # --------------------------------------------------------------- internals
    def _split_pipeline(self, text: str) -> list[str] | None:
        """Split on unquoted pipes; refuse lines the host shell should own."""
        parts: list[str] = []
        buffer: list[str] = []
        quote: str | None = None
        escaped = False
        index = 0
        while index < len(text):
            char = text[index]
            if escaped:
                buffer.append(char)
                escaped = False
            elif char == "\\":
                buffer.append(char)
                escaped = True
            elif quote:
                buffer.append(char)
                if char == quote:
                    quote = None
            elif char in "'\"":
                quote = char
                buffer.append(char)
            elif char == "$" and index + 1 < len(text) and text[index + 1] == "(":
                # Command substitution is the host shell's job; running it as a
                # builtin would print the syntax instead of the result.
                return None
            elif char == "|":
                if index + 1 < len(text) and text[index + 1] == "|":
                    return None
                parts.append("".join(buffer))
                buffer = []
            elif char in ";>&<`":
                return None
            else:
                buffer.append(char)
            index += 1
        parts.append("".join(buffer))
        if len(parts) == 1:
            return [parts[0].strip()]
        if any(not part.strip() for part in parts):
            return None
        return [part.strip() for part in parts]

    def _stage_kind(self, text: str) -> tuple[str, str]:
        """('builtin', canonical) or ('external', line) for one pipeline stage."""
        expanded = self._expand_alias(text)
        try:
            expanded = self._expand_words(expanded)
            argv = shlex.split(expanded)
        except ValueError:
            return "external", expanded
        if not argv:
            return "external", expanded
        key = canonical(argv[0])
        if key is not None:
            return "builtin", key
        return "external", expanded

    def _run_stage(self, text: str, stdin_text: str | None = None) -> int:
        text = self._expand_alias(text)
        try:
            text = self._expand_words(text)
            argv = shlex.split(text)
        except ValueError as exc:
            self.fail(f"parse: {exc}")
            return 2
        if not argv:
            return 0
        key = canonical(argv[0])
        if key is None:
            name = argv[0]
            simple = (os.name != "nt" and "=" not in name
                      and os.sep not in name
                      and not (os.altsep and os.altsep in name))
            if simple and shutil.which(name) is None:
                self.fail(f"{name}: command not found")
                hints = command_module.suggestions(name)
                if hints:
                    self.write("did you mean: " +
                               ", ".join(self.paint("accent", hint) for hint in hints) + "?")
                self.write(self.paint("dim", "help lists commands · apropos <word> searches"))
                return 127
            return self._external(text)
        previous = self.pipe_text
        self.pipe_text = stdin_text
        try:
            return command_module.COMMANDS[key].handler(self, argv[1:], stdin_text)
        except BrokenPipeError:
            return 0
        except KeyboardInterrupt:
            self.write()
            return 130
        finally:
            self.pipe_text = previous

    def _pipeline(self, stages: list[str]) -> int:
        kinds = [self._stage_kind(stage) for stage in stages]
        builtin = [kind == "builtin" for kind, _ in kinds]
        if all(builtin):
            return self._builtin_pipeline(stages)
        if not any(builtin):
            # Let the host shell own a pure external pipeline: it keeps job
            # control, signals and full-screen programs intact.
            return self._external(" | ".join(stages))
        return self._mixed_pipeline(stages, kinds)

    def _builtin_pipeline(self, stages: list[str]) -> int:
        previous: str | None = None
        status = 0
        for index, stage in enumerate(stages):
            last = index == len(stages) - 1
            sink: TextIO = self.out if last else io.StringIO()
            real = self.out
            self.out = sink
            try:
                status = self._run_stage(stage, previous)
            finally:
                self.out = real
            if not last and isinstance(sink, io.StringIO):
                previous = sink.getvalue()
        return status

    def _mixed_pipeline(self, stages: list[str],
                        kinds: list[tuple[str, str]]) -> int:
        """Any mix of builtins and external programs, stage by stage.

        An external stage is captured so its stdout can become the next stage's
        stdin; its stderr still goes to the terminal. The last stage owns the
        exit status, as in a real pipeline. External stages cannot be
        interactive here — a captured stream is not a terminal.
        """
        data: str | None = None
        status = 0
        for index, stage in enumerate(stages):
            last = index == len(stages) - 1
            if kinds[index][0] == "builtin":
                if last:
                    status = self._run_stage(stage, data)
                    data = None
                else:
                    sink = io.StringIO()
                    real = self.out
                    self.out = sink
                    try:
                        status = self._run_stage(stage, data)
                    finally:
                        self.out = real
                    data = sink.getvalue()
                continue
            status, produced, error = self._capture_external(stage, data)
            if error:
                self.err.write(error)
                self.err.flush()
            if last:
                if produced:
                    self.write_raw(produced)
                data = None
            else:
                data = produced
        return status

    def _capture_external(self, line: str, stdin_text: str | None) -> tuple[int, str, str]:
        kwargs: dict[str, object] = dict(
            shell=True, executable=_SH, capture_output=True, text=True,
            encoding="utf-8", errors="replace",
        )
        if stdin_text is None:
            kwargs["stdin"] = subprocess.DEVNULL
        else:
            kwargs["input"] = stdin_text
        try:
            completed = subprocess.run(line, **kwargs)  # type: ignore[arg-type]
        except (OSError, subprocess.SubprocessError) as exc:
            self.fail(f"pipeline: {exc}")
            return 1, "", ""
        if self.audit.active:
            self.audit.output(completed.stdout or "")
            self.audit.output(completed.stderr or "")
        return completed.returncode, completed.stdout or "", completed.stderr or ""

    def _external(self, line: str) -> int:
        """Hand the line to the host shell, inherited stdio and all."""
        if self.capture_external:
            status, produced, error = self._capture_external(line, None)
            if produced:
                self.write_raw(produced)
            if error:
                self.err.write(error)
                self.err.flush()
            return status
        if self.audit.active:
            return self._external_teed(line)
        self._bracketed_paste(False)
        try:
            completed = subprocess.run(line, shell=True, executable=_SH)
        except OSError as exc:
            self.fail(f"exec: {exc}")
            return 127
        except KeyboardInterrupt:
            self.write()
            return 130
        finally:
            self._bracketed_paste(True)
        return completed.returncode

    def _external_teed(self, line: str) -> int:
        """Run with stdout piped so it can be streamed to the glass and the log.

        While an audit is running the child sees a pipe rather than a terminal.
        That is the price of capturing output truthfully; full-screen programs
        should be run with the audit stopped.
        """
        try:
            process = subprocess.Popen(line, shell=True, executable=_SH,
                                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        except OSError as exc:
            self.fail(f"exec: {exc}")
            return 127
        decoder = codecs.getincrementaldecoder("utf-8")("replace")
        assert process.stdout is not None
        self._bracketed_paste(False)
        try:
            while True:
                chunk = process.stdout.read(4096)
                if not chunk:
                    break
                text = decoder.decode(chunk)
                if text:
                    self.write_raw(text)
                    self.audit.output(text)
        except KeyboardInterrupt:
            process.terminate()
            process.wait()
            self.write()
            return 130
        finally:
            process.stdout.close()
            self._bracketed_paste(True)
        tail = decoder.decode(b"", final=True)
        if tail:
            self.write_raw(tail)
            self.audit.output(tail)
        return process.wait()

    # ------------------------------------------------------------------ source
    def source(self, path: str, *, strict: bool = False,
               args: list[str] | None = None) -> int:
        target = Path(os.path.expanduser(path))
        try:
            key = str(target.resolve())
        except OSError:
            key = str(target)
        if key in self.source_stack:
            self.fail(f"source: {path}: recursive include refused")
            return 1
        if len(self.source_stack) >= 8:
            self.fail("source: nesting deeper than 8 files")
            return 1
        try:
            text = target.read_text(encoding="utf-8", errors="replace")
        except OSError as exc:
            self.fail(f"source: {path}: {exc.strerror or exc}")
            return 1
        self.source_stack.append(key)
        saved_positional = self.positional
        saved_name = self.script_name
        saved_return = self.return_requested
        self.positional = list(args or [])
        self.script_name = str(target)
        self.return_requested = False
        status = 0
        try:
            for number, raw in enumerate(text.splitlines(), start=1):
                line = raw.strip()
                if not line or line.startswith("#"):
                    continue
                status = self.execute(line)
                if self.return_requested:
                    break
                if status and not self.should_exit:
                    prefix = f"  {target.name}:{number}: status {status} "
                    room = max(0, self.cols - display_width(prefix))
                    shown = line if display_width(line) <= room else clip(line, room)
                    self.write(self.paint("dim", prefix + shown))
                    if strict:
                        self.write(self.paint("dim", "  stopped by --strict"))
                        return status
                if self.should_exit:
                    break
        finally:
            self.source_stack.pop()
            self.positional = saved_positional
            self.script_name = saved_name
            self.return_requested = saved_return
        return status

    # ------------------------------------------------------------------- pager
    def read_key(self) -> str:
        if self._key_source is not None:
            return self._key_source(1) or ""
        if os.name == "nt":  # pragma: no cover - Windows console branch
            import msvcrt

            return msvcrt.getwch()
        import termios
        import tty

        try:
            descriptor = sys.stdin.fileno()
        except (AttributeError, ValueError, OSError):
            return ""
        try:
            saved = termios.tcgetattr(descriptor)
        except termios.error:
            return ""
        try:
            tty.setcbreak(descriptor)
            return sys.stdin.read(1)
        except (OSError, ValueError):
            return ""
        finally:
            termios.tcsetattr(descriptor, termios.TCSADRAIN, saved)

    def page(self, text: str, *, source: str = "") -> None:
        source_lines = text.rstrip("\n").splitlines()
        lines: list[str] = []
        for line in source_lines:
            lines.extend(wrap_ansi(line, max(1, self.cols)))
        if not lines:
            return
        height = max(2, self.rows - 2)
        if not self.interactive or self.rows <= 3 or len(lines) <= height:
            for line in lines:
                self.write(line)
            return
        index = 0
        total = len(lines)
        while index < total:
            # Re-measure every screenful: SIGWINCH in the middle of a pager
            # must change the page size, not wait for the next command.
            height = max(2, self.rows - 2)
            if self.rows <= 3:
                for line in lines[index:]:
                    self.write(line)
                break
            chunk = lines[index:index + height - 1]
            for line in chunk:
                self.write(line)
            index += len(chunk)
            if index >= total:
                break
            percent = index * 100 // total
            prompt = f" {percent:>3}%  space/enter/q  {source} "
            self.out.write("\r" + self.inverse(prompt[:self.cols]) + "\x1b[K")
            self.out.flush()
            resized = self.resize_count
            key = self.read_key()
            self.out.write("\r\x1b[K")
            if self.resize_count != resized:
                # The stale page above the prompt was measured at the old
                # height; clear it so the new page starts at the top.
                self.out.write("\x1b[2J\x1b[H")
            self.out.flush()
            if key in ("q", "Q", "\x1b", ""):
                break
            # Space, Enter and n all take the next screenful. A one-line scroll
            # mode needs a cursor model the pager does not have, and pretending
            # otherwise is how a pager ends up one line over the screen.
        if self.caps.colour:
            self.write()

    # -------------------------------------------------------------- completion
    def complete(self, text: str, state: int) -> str | None:
        matches = self._completions(text)
        buffer = _readline_buffer()
        prefix = _last_word(buffer) if buffer and buffer.endswith(text) else text
        # Readline replaces only `text`, which may be a suffix of an escaped
        # path: for `my\ f` it hands over `f`. Trim the part already on screen
        # so the insertion does not duplicate `my\ `.
        if text and prefix != text and prefix.endswith(text):
            cut = len(prefix) - len(text)
            lead = prefix[:cut]
            matches = [match[cut:] if match.startswith(lead) else match for match in matches]
        return matches[state] if 0 <= state < len(matches) else None

    def _completions(self, text: str) -> list[str]:
        line = _readline_buffer()
        if not line or not line.endswith(text):
            line = text
        words = line.split()
        # readline hands over only the word being completed, but the line buffer
        # still knows about escaped spaces, so take the prefix from the line.
        prefix = _last_word(line)
        first = not words or (len(words) == 1 and not line.endswith(" "))
        options: list[str] = []
        if first:
            options = sorted(set(command_module.COMMANDS) | set(command_module.LOOKUP)
                             | set(self.aliases)) + ["help", "theme", "prompt", "config"]
        elif words and words[0] == "theme":
            options = theme.names()
        elif words and words[0] == "prompt":
            from .config import PROMPT_MODES

            options = list(PROMPT_MODES)
        elif words and words[0] == "config":
            if len(words) == 2:
                options = ["show", "path", "get", "set", "reset"]
            elif len(words) == 3 and words[1] in ("get", "set"):
                options = self.config.keys()
        elif words and words[0] in ("cd", "source", ".", "page", "hash", "dump", "banner"):
            options = _path_matches(prefix)
        elif words and words[0] in ("export", "unset", "env") and "=" not in line:
            options = sorted(set(os.environ) | set(self.variables))
        if prefix.startswith("$"):
            options = [f"${name}" for name in os.environ]
        return sorted(option for option in options if option.startswith(prefix))

    def on_resize(self, signum=None, frame=None) -> None:
        """SIGWINCH: re-measure; the pager and prompt read the new size."""
        self.caps = self.caps.resize()
        self.resize_count += 1

    def install_resize_handler(self) -> None:
        if self._old_winch is not None or not hasattr(signal, "SIGWINCH"):
            return
        try:
            self._old_winch = signal.getsignal(signal.SIGWINCH)
            signal.signal(signal.SIGWINCH, self.on_resize)
        except (ValueError, OSError):  # not the main thread; prompt still re-measures
            self._old_winch = None

    def _restore_resize_handler(self) -> None:
        if self._old_winch is None:
            return
        try:
            signal.signal(signal.SIGWINCH, self._old_winch)  # type: ignore[arg-type]
        except (ValueError, OSError):
            pass
        self._old_winch = None

    def prepare_exec(self) -> None:
        """Flush output and hand paste control to the child that will replace us."""
        self._bracketed_paste(False)
        try:
            self.out.flush()
            self.err.flush()
        except (OSError, ValueError):
            pass

    def _bracketed_paste(self, enabled: bool) -> None:
        """Tell the enclosing terminal whether to mark pastes right now.

        It is turned off around external children so `vim` receives a real
        paste, and back on for the prompt so StitchRIP can fold one into a line.
        """
        if self.caps.paste != "bracketed" or not self.interactive:
            return
        self.write_raw("\x1b[?2004h" if enabled else "\x1b[?2004l")

    def close(self) -> None:
        """Release the audit file and any signal handler the shell installed."""
        self._restore_resize_handler()
        self.audit.stop()
        self.source_stack.clear()

    def boot_chain(self) -> bootchain.BootRun:
        """Run [/etc/stitch] before the first prompt, if it is present.

        A missing directory is not an error: most hosts do not have an OS
        image installed. A present chain is strict, so a failed stage stops the
        chain and is reported without silently continuing into later stages.
        """
        run = bootchain.run_boot_chain(self, self.boot_dir)
        self.boot_status = run.status
        self.boot_results = run.results
        if run.plan.exists and run.plan.entries and not run.ok:
            self.fail(f"boot: stopped after {run.completed} of {len(run.plan.entries)} stages")
        return run

    def install_completion(self) -> None:
        if self._completion_installed or not self.caps.readline:
            return
        try:
            import readline
        except ImportError:  # pragma: no cover - caps.readline already checked
            return
        readline.set_completer(self.complete)
        readline.set_completer_delims(" \t\n\"'`;|&()<>")
        readline.parse_and_bind("tab: complete")
        self._completion_installed = True

    # ------------------------------------------------------------------ running
    def run(self, lines: Iterable[str] | None = None) -> int:
        if lines is None:
            return self._interactive()
        if self.config.audit:
            self.audit.start()
        code = 0
        try:
            for line in lines:
                code = self.execute(line)
                if self.should_exit:
                    return self.exit_status
        finally:
            self.audit.stop()
        return code

    def _interactive(self) -> int:
        self.interactive = True
        self.install_resize_handler()
        self._bracketed_paste(True)
        self.load_history()
        try:
            import readline

            for index, line in enumerate(self.history):
                readline.add_history(line)
        except ImportError:  # pragma: no cover - platform without readline
            pass
        self.install_completion()
        if self.boot_enabled:
            self.boot_chain()
        if self.banner:
            self.out.write(f"{self.palette.accent}{BANNER}{self.palette.reset}")
            self.write(f"{self.palette.dim}{CODENAME} {VERSION} — type 'help'"
                       f"{self.palette.reset}")
        if self.config.audit:
            self.audit.start()
        last = 0
        try:
            while not self.should_exit:
                try:
                    line = input(self.prompt())
                except EOFError:
                    self.write()
                    break
                except KeyboardInterrupt:
                    self.write()
                    continue
                last = self.execute(line)
        finally:
            self._bracketed_paste(False)
            self.save_history()
            self._restore_resize_handler()
            self.audit.stop()
        return self.exit_status if self.should_exit else last


# ---------------------------------------------------------------------- helpers
def _env(name: str, fallback: str = "") -> str:
    return os.environ.get(name) or fallback


def _node() -> str:
    import platform

    return platform.node() or "reaper"


def _readline_buffer() -> str:
    try:
        import readline

        return readline.get_line_buffer()
    except (ImportError, AttributeError):  # pragma: no cover
        return ""


def shorten_path(shown: str, limit: int) -> str:
    """Trim from the left, but never in the middle of a path component."""
    if display_width(shown) <= limit:
        return shown
    keep = max(1, limit - 3)
    tail_chars: list[str] = []
    used = 0
    for char in reversed(shown):
        step = display_width(char)
        if used + step > keep:
            break
        tail_chars.append(char)
        used += step
    tail = "".join(reversed(tail_chars))
    cut = tail.find(os.sep)
    if 0 < cut < len(tail) - 1:
        tail = tail[cut:]
    return "..." + tail


_ESCAPE_CHARS = set(" \t\\'\"`$*?[](){}&;|<>#!")


def _last_word(line: str) -> str:
    """The final word, respecting backslash escapes and quotes."""
    if not line or line[-1].isspace():
        return ""
    start = 0
    quote: str | None = None
    escaped = False
    for index, char in enumerate(line):
        if escaped:
            escaped = False
        elif char == "\\" and quote != "'":
            escaped = True
        elif quote:
            if char == quote:
                quote = None
        elif char in "'\"":
            quote = char
        elif char.isspace():
            start = index + 1
    return line[start:]


def _escape_path(text: str) -> str:
    return "".join("\\" + char if char in _ESCAPE_CHARS else char for char in text)


def _unescape_path(text: str) -> str:
    if text[:1] in ("'", '"'):
        quote = text[0]
        body = text[1:-1] if len(text) >= 2 and text[-1] == quote else text[1:]
        return body if quote == "'" else re.sub(r"\\(.)", r"\1", body)
    return re.sub(r"\\(.)", r"\1", text)


def _quote_path(path: str, quote: str) -> str:
    if quote == "'":
        if "'" in path:
            return _escape_path(path)
        return "'" + path + "'"
    body = path.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$").replace("`", "\\`")
    return '"' + body + '"'


def _path_matches(text: str) -> list[str]:
    """Complete paths, escaping spaces or keeping the user's quote style."""
    quote = text[0] if text[:1] in ("'", '"') else ""
    raw = _unescape_path(text)
    directory, _, prefix = raw.rpartition(os.sep)
    root = os.path.expanduser(directory or ".")
    try:
        names = os.listdir(root)
    except OSError:
        return []
    matches = []
    for name in names:
        if not name.startswith(prefix):
            continue
        candidate = os.path.join(directory, name) if directory else name
        if os.path.isdir(os.path.expanduser(candidate)):
            candidate += os.sep
        matches.append(_quote_path(candidate, quote) if quote else _escape_path(candidate))
    return sorted(matches)


DEFAULT_LS_COLORS = (
    "di=01;38;5;117:ln=01;38;5;213:ex=01;38;5;120:"
    "*.zip=38;5;215:*.tar=38;5;215:*.md=38;5;223:*.py=38;5;153:"
    "*.png=38;5;219:*.jpg=38;5;219:or=48;5;53:mi=48;5;53;38;5;231"
)


# -------------------------------------------------------------------------- main
def main(argv: list[str] | None = None) -> int:
    import argparse

    parser = argparse.ArgumentParser(prog="stitchrip", description=f"{OS_NAME} shell")
    parser.add_argument("--command", "-c", action="append", default=[],
                        help="run one line and exit (repeatable)")
    parser.add_argument("--palette", default=None, help="palette name for this session")
    parser.add_argument("--prompt", default=None, choices=("auto", "full", "short", "minimal"))
    parser.add_argument("--config", default=None, help="read settings from this file")
    parser.add_argument("--boot-scripts", default=None, metavar="DIR",
                        help="boot-chain directory (default: $STITCHRIP_BOOT_DIR or /etc/stitch)")
    parser.add_argument("--no-boot", action="store_true",
                        help="do not run the boot chain at startup")
    parser.add_argument("--vfs-root", default=None, metavar="DIR",
                        help="mount a host directory at the virtual root (/)")
    parser.add_argument("--no-banner", action="store_true")
    parser.add_argument("--commands", action="store_true",
                        help="print the generated command reference and exit")
    parser.add_argument("--caps", action="store_true", help="print detected capabilities as JSON")
    parser.add_argument("--doctor", action="store_true", help="run the environment checks")
    parser.add_argument("--version", action="version", version=f"{CODENAME} {VERSION}")
    args = parser.parse_args(argv)

    if args.commands:
        sys.stdout.write(command_module.command_reference())
        return 0
    if args.caps:
        import json

        from .caps import platform_label

        data = detect(sys.stdout, env_for_caps(Config.load())).as_dict()
        data["platform_label"] = platform_label(detect(sys.stdout))
        sys.stdout.write(json.dumps(data, indent=2) + "\n")
        return 0

    config = Config.load(Path(args.config).expanduser()) if args.config else Config.load()
    try:
        shell = Shell(config=config, banner=not args.no_banner,
                      interactive=(sys.stdin.isatty() and sys.stdout.isatty()),
                      boot_dir=args.boot_scripts, boot_enabled=not args.no_boot,
                      vfs_root=args.vfs_root)
    except VfsError as exc:
        print(f"stitchrip: {exc}", file=sys.stderr)
        return 2
    if args.palette:
        if args.palette not in theme.SPECS:
            shell.fail(f"unknown palette {args.palette!r}")
            return 2
        shell.config.palette = args.palette
    if args.prompt:
        shell.config.prompt = args.prompt
    shell.reload_theme()
    if args.doctor:
        return command_module.cmd_doctor(shell, [], None)
    if args.command:
        return shell.run(args.command)
    if not sys.stdin.isatty():
        return shell.run(sys.stdin.read().splitlines())
    return shell.run()


if __name__ == "__main__":
    sys.exit(main())
