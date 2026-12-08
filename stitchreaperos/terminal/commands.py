"""The command layer: one registry, one place to add a command.

Every builtin is a :class:`Command` with its own name, aliases, group, usage and
summary. ``help``, ``apropos``, tab completion and the generated command
reference all read that registry, so a command cannot exist without being
documented and cannot be documented without existing. Adding a builtin is one
decorated function; there is no second list to forget.

Handlers receive ``(shell, argv, stdin)``. ``stdin`` is text from the previous
stage of a pipeline, or ``None`` when the command runs alone. They return an
exit status, which is what ``$?`` would be, and they write only through the
shell so output can be captured by a pipeline.
"""
from __future__ import annotations

import ast
import hashlib
import io
import json
import math
import os
import platform
import re
import shlex
import shutil
import stat
import sys
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Any, Callable, TYPE_CHECKING

from . import bootchain
from . import theme
from .vfs import VfsError, mount_lines
from .text import clip as clip_text
from .text import display_width, pad as pad_text

if TYPE_CHECKING:  # pragma: no cover - typing only, avoids a circular import
    from .shell import Shell

VERSION = "0.4.0"
CODENAME = "StitchRIP"
OS_NAME = "StitchReaperOS"

GROUPS: tuple[tuple[str, str], ...] = (
    ("core", "shell and discovery"),
    ("session", "directories, environment, configuration"),
    ("system", "identity, capabilities, health"),
    ("tools", "measurement and inspection"),
)


@dataclass(frozen=True)
class Command:
    name: str
    handler: Callable[["Shell", list[str], str | None], int]
    summary: str
    usage: str
    group: str
    aliases: tuple[str, ...] = ()
    detail: str = ""
    accepts_stdin: bool = False


COMMANDS: dict[str, Command] = {}
#: alternate name -> canonical name, built from the registry after import
LOOKUP: dict[str, str] = {}


def command(name: str, *, summary: str, usage: str = "", group: str = "core",
            aliases: tuple[str, ...] = (), detail: str = "",
            accepts_stdin: bool = False):
    """Register a builtin. The summary is the documentation; write it once."""

    def decorate(handler):
        if name in COMMANDS:
            raise RuntimeError(f"duplicate command {name!r}")
        COMMANDS[name] = Command(name, handler, summary, usage or name, group,
                                 tuple(aliases), detail, accepts_stdin)
        return handler

    return decorate


def canonical(name: str) -> str | None:
    if name in COMMANDS:
        return name
    return LOOKUP.get(name)


def in_group(group: str) -> list[Command]:
    return sorted((c for c in COMMANDS.values() if c.group == group), key=lambda c: c.name)


# --------------------------------------------------------------------- helpers
def _name_is_valid(name: str) -> bool:
    return bool(re.fullmatch(r"[A-Za-z_][A-Za-z0-9_.-]*", name))


def edit_distance(left: str, right: str) -> int:
    """Levenshtein distance, iterative and small enough for a command list."""
    if left == right:
        return 0
    if not left:
        return len(right)
    if not right:
        return len(left)
    previous = list(range(len(right) + 1))
    for row, left_char in enumerate(left, start=1):
        current = [row]
        for column, right_char in enumerate(right, start=1):
            current.append(min(
                current[column - 1] + 1,
                previous[column] + 1,
                previous[column - 1] + (left_char != right_char),
            ))
        previous = current
    return previous[-1]


def _alias_would_cycle(aliases: dict[str, str], name: str, value: str) -> bool:
    probe = dict(aliases)
    probe[name] = value
    seen: set[str] = set()
    parts = value.split()
    word = parts[0] if parts else ""
    for _ in range(64):
        if word == name:
            return True
        if word not in probe:
            return False
        if word in seen:
            # A pre-existing cycle is still a cycle once this alias reaches it.
            return True
        seen.add(word)
        parts = probe[word].split()
        word = parts[0] if parts else ""
    return True


def suggestions(word: str, limit: int = 3) -> list[str]:
    """Nearest command or alias names, by edit distance."""
    cutoff = 1 if len(word) <= 3 else max(2, len(word) // 3 + 1)
    candidates = set(COMMANDS) | set(LOOKUP)
    scored = [(edit_distance(word, name), name) for name in candidates if name != word]
    return [name for distance, name in sorted(scored)
            if distance <= cutoff][:limit]


def _fit(text: str, width: int) -> str:
    return pad_text(text, width)


def _clip(shell: "Shell", text: str, width: int) -> str:
    """Keep a line on one row instead of letting the terminal break a word."""
    return clip_text(text, width, shell.glyphs.ellipsis)


def _table(shell: "Shell", rows: list[tuple[str, str]]) -> list[str]:
    """Align label/value pairs, or stack them when the window is narrow."""
    label_width = max((display_width(label) for label, _ in rows), default=0)
    value_width = max((display_width(value) for _, value in rows), default=0)
    if label_width + 2 + value_width <= shell.cols:
        return [f"{_fit(label, label_width)}  {value}" for label, value in rows]
    return [f"{label}: {value}" for label, value in rows]


def _write_table(shell: "Shell", rows: list[tuple[str, str]]) -> None:
    for line in _table(shell, rows):
        shell.write(line)


def _read_bytes(shell: "Shell", path: str | None) -> bytes | None:
    if path in (None, "-"):
        if shell.pipe_text is None:
            return None
        return shell.pipe_text.encode("utf-8")
    try:
        return Path(path).expanduser().read_bytes()
    except OSError as exc:
        shell.fail(f"{path}: {exc.strerror or exc}")
        return None


def _format_number(value: Any) -> str:
    if isinstance(value, bool):
        return str(value)
    if isinstance(value, int):
        return str(value)
    if isinstance(value, float):
        if value.is_integer() and abs(value) < 1e16:
            return str(int(value))
        return f"{value:.12g}"
    return str(value)


# ------------------------------------------------------------------------ core
@command("help", summary="list commands, or explain one",
         usage="help [command|--all|--json]", group="core", aliases=("?",),
         detail="Without arguments, lists every command by group. With a group name, lists that group. "
                "With a command name, shows its usage and description. --all prints the full "
                "reference through the pager; --json emits the registry for tooling.")
def cmd_help(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if args and args[0] == "--json":
        shell.write(json.dumps(reference_data(), indent=2))
        return 0
    if args and args[0] in ("--all", "-a"):
        shell.page(command_reference(), source="help --all")
        return 0
    if args and args[0] in dict(GROUPS):
        label = dict(GROUPS)[args[0]]
        items = in_group(args[0])
        shell.write(shell.paint("accent", _clip(shell, label, shell.cols)))
        width = max(display_width(item.name) for item in items) + 2
        for item in items:
            shell.write(f"  {_fit(item.name, width)}{_clip(shell, item.summary, shell.cols - width - 2)}")
        return 0
    if args:
        key = canonical(args[0])
        if key is None:
            shell.fail(f"help: no such command: {args[0]}")
            hints = suggestions(args[0])
            if hints:
                shell.write("did you mean: " + ", ".join(shell.paint("accent", h) for h in hints) + "?")
            shell.write(shell.paint("dim", "groups: " + ", ".join(group for group, _ in GROUPS)
                                    + " — try help <group>"))
            return 1
        item = COMMANDS[key]
        shell.write(shell.paint("accent", item.name) + "  " + shell.paint("dim", item.summary))
        shell.write(f"usage    {item.usage}")
        if item.detail:
            for line in item.detail.splitlines():
                shell.write(f"         {line}")
        if item.aliases:
            shell.write(f"aliases  {', '.join(item.aliases)}")
        if item.name == "theme":
            shell.write("palettes " + ", ".join(theme.names()))
        shell.write(f"group    {item.group}")
        if item.accepts_stdin:
            shell.write("stdin    yes — usable as a pipeline stage")
        return 0
    for group, label in GROUPS:
        items = in_group(group)
        if not items:
            continue
        shell.write(shell.paint("accent", _clip(shell, label, shell.cols)))
        width = max(display_width(item.name) for item in items) + 2
        for item in items:
            shell.write(f"  {_fit(item.name, width)}{_clip(shell, item.summary, shell.cols - width - 2)}")
    shell.write()
    footer = "help <command> · help --all · apropos <word> · Tab completes names"
    shell.write(shell.paint("dim", _clip(shell, footer, shell.cols)))
    return 0


@command("apropos", summary="search command names and descriptions",
         usage="apropos <word>", group="core",
         detail="Case-insensitive search across names, summaries, usage and detail text.")
def cmd_apropos(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if not args:
        shell.fail("usage: apropos <word>")
        return 2
    needle = " ".join(args).lower()
    hits = []
    for item in sorted(COMMANDS.values(), key=lambda c: c.name):
        haystack = " ".join((item.name, item.summary, item.usage, item.detail,
                             " ".join(item.aliases))).lower()
        if needle in haystack:
            hits.append(item)
    if not hits:
        shell.fail(f"apropos: nothing matches {needle!r}")
        return 1
    width = max(display_width(item.name) for item in hits) + 2
    for item in hits:
        shell.write(shell.paint("accent", _fit(item.name, width)) + item.summary)
    return 0


@command("alias", summary="list, print or define command aliases",
         usage="alias [name[=value] ...]", group="core",
         detail="An alias substitutes the first word of a command. It is saved to the config file "
                "and restored next session. Values may contain spaces: alias ll='ls -l'.")
def cmd_alias(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if args and args[0] in ("--remove", "-r"):
        names = args[1:]
        if not names:
            shell.fail("usage: alias --remove <name> ...")
            return 2
        status = 0
        removed = False
        for name in names:
            if name in shell.aliases:
                del shell.aliases[name]
                shell.config.aliases.pop(name, None)
                removed = True
            else:
                shell.fail(f"alias: {name}: not found")
                status = 1
        if removed:
            shell.save_config()
        return status
    if not args:
        if not shell.aliases:
            shell.write(shell.paint("dim", "(no aliases)"))
            return 0
        width = max(display_width(name) for name in shell.aliases) + 2
        for name, value in sorted(shell.aliases.items()):
            shell.write(f"{_fit(name, width)}{shell.paint('path', value)}")
        return 0
    status = 0
    changed = False
    for item in args:
        if "=" not in item:
            value = shell.aliases.get(item)
            if value is None:
                shell.fail(f"alias: {item}: not found")
                status = 1
            else:
                shell.write(f"alias {item}='{value}'")
            continue
        name, value = item.split("=", 1)
        if not _name_is_valid(name):
            shell.fail(f"alias: {name!r}: not a valid name")
            status = 1
            continue
        if value.strip() == name:
            shell.fail(f"alias: {name}: would expand to itself")
            status = 1
            continue
        if _alias_would_cycle(shell.aliases, name, value):
            shell.fail(f"alias: {name}: would create a cycle")
            status = 1
            continue
        if not value.strip():
            shell.fail(f"alias: {name}: empty value; use unalias to remove")
            status = 1
            continue
        shell.aliases[name] = value
        shell.config.aliases[name] = value
        changed = True
    if changed:
        shell.save_config()
    return status


@command("unalias", summary="remove one alias, or all of them",
         usage="unalias <name> ... | unalias -a", group="core")
def cmd_unalias(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if not args:
        shell.fail("usage: unalias <name> ... | unalias -a")
        return 2
    changed = False
    status = 0
    if args[0] == "-a":
        shell.aliases.clear()
        shell.config.aliases.clear()
        changed = True
    else:
        for name in args:
            if name in shell.aliases:
                del shell.aliases[name]
                shell.config.aliases.pop(name, None)
                changed = True
            else:
                shell.fail(f"unalias: {name}: not found")
                status = 1
    if changed:
        shell.save_config()
    return status


@command("type", summary="say how a name would be run",
         usage="type [-a] <name> ...", group="core",
         detail="Resolution order: user alias, then StitchRIP builtin, then a path search. "
                "This is the truthful version of which: it also finds builtins and aliases.")
def cmd_type(shell: "Shell", args: list[str], stdin: str | None) -> int:
    every = False
    if args and args[0] in ("-a", "--all"):
        every = True
        args = args[1:]
    if not args:
        shell.fail("usage: type [-a] <name> ...")
        return 2
    status = 0
    for name in args:
        if every:
            resolutions = shell.resolve_all(name)
        else:
            first = shell.resolve(name)
            resolutions = [] if first.kind == "missing" else [first]
        if not resolutions:
            shell.fail(f"type: {name}: not found")
            hints = suggestions(name)
            if hints:
                shell.write("did you mean: " + ", ".join(hints) + "?")
            status = 1
            continue
        for resolution in resolutions:
            if resolution.kind == "alias":
                shell.write(f"{name} is aliased to {shell.paint('path', repr(resolution.value))}"
                            f" (alias)")
            elif resolution.kind == "builtin":
                shell.write(f"{name} is a StitchRIP builtin (builtin)")
            elif resolution.kind == "external":
                shell.write(f"{name} is {resolution.value} ({resolution.source})")
    return status


@command("which", summary="resolve a name and print where it would run",
         usage="which [-a] <name> ...", group="core",
         detail="Resolves in the same order as type: user alias, StitchRIP builtin, then "
                "PATH. An external answer is an absolute path plus the source; a missing "
                "name returns 1. With -a, every PATH match is printed.")
def cmd_which(shell: "Shell", args: list[str], stdin: str | None) -> int:
    every = False
    if args and args[0] in ("-a", "--all"):
        every = True
        args = args[1:]
    if not args:
        shell.fail("usage: which [-a] <name> ...")
        return 2
    status = 0
    for name in args:
        if every:
            resolutions = shell.resolve_all(name)
        else:
            first = shell.resolve(name)
            resolutions = [] if first.kind == "missing" else [first]
        if not resolutions:
            shell.fail(f"which: no {name} in alias, builtin or PATH")
            status = 1
            continue
        for resolution in resolutions:
            if resolution.kind == "alias":
                shell.write(f"{name} is aliased to {shell.paint('path', repr(resolution.value))}"
                            f" (alias)")
            elif resolution.kind == "builtin":
                shell.write(f"{name} is a StitchRIP builtin (builtin)")
            elif resolution.kind == "external":
                shell.write(f"{resolution.value}  ({resolution.source})")
    return status


@command("history", summary="numbered history; edit, clear or write it now",
         usage="history [n] | history -c | history -w | history -d N | history -s LINE",
         group="core",
         detail="Replay with !n, or !! for the previous line. -d removes one entry by its "
                "number; -s appends LINE without running it. The file lives next to the config "
                "and honours history_size, history_dedupe and history_ignore_space.")
def cmd_history(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if args and args[0] == "-d":
        if len(args) != 2:
            shell.fail("usage: history -d N")
            return 2
        try:
            number = int(args[1])
        except ValueError:
            shell.fail(f"history: {args[1]!r} is not a number")
            return 2
        if not 1 <= number <= len(shell.history):
            shell.fail(f"history: {number} is out of range")
            return 1
        del shell.history[number - 1]
        shell.save_history()
        return 0
    if args and args[0] == "-s":
        line = " ".join(args[1:]).strip()
        if not line:
            shell.fail("usage: history -s LINE")
            return 2
        shell._remember(line)
        return 0
    if args and args[0] == "-c":
        shell.history.clear()
        try:
            shell.history_path.unlink(missing_ok=True)
        except OSError as exc:
            shell.fail(f"history: {exc}")
            return 1
        shell.write("history cleared")
        return 0
    if args and args[0] == "-w":
        shell.save_history()
        shell.write(f"history written to {shell.history_path}")
        return 0
    if not shell.history:
        shell.write("(no history)")
        return 0
    lines = shell.history
    offset = 0
    if args:
        try:
            count = int(args[0])
        except ValueError:
            shell.fail(f"history: {args[0]!r} is not a number")
            return 2
        offset = max(0, len(lines) - max(0, count))
        lines = lines[offset:]
    width = len(str(len(shell.history)))
    for index, line in enumerate(lines, start=offset + 1):
        shell.write(f"{shell.paint('dim', f'{index:>{width}}')}  {line}")
    return 0


@command("exit", summary="leave the shell, with an optional status",
         usage="exit [code]", group="core", aliases=("quit", "logout"),
         detail="With no argument, exits with the status of the last command. A given code is "
                "masked to 0-255, so it means what a parent process expects.")
def cmd_exit(shell: "Shell", args: list[str], stdin: str | None) -> int:
    # Bare `exit` uses the status of the last command, as a shell does.
    code = shell.last_status
    if args:
        try:
            code = int(args[0], 0) & 0xFF
        except ValueError:
            shell.fail(f"exit: {args[0]!r} is not a status")
            return 2
    shell.exit_status = code
    shell.should_exit = True
    return code


# --------------------------------------------------------------------- session
@command("exec", summary="replace this shell with an external command",
         usage="exec <command> [args ...]", group="core",
         detail="On success the process image is replaced: there is no shell to return to, and the "
                "exit status is the child's. Builtins and aliases are refused, because replacing a "
                "process with a Python function is not a thing. If the exec itself fails, the shell "
                "stays alive and returns 126 or 127.")
def cmd_exec(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if not args:
        shell.fail("usage: exec <command> [args ...]")
        return 2
    if shell.capture_external:
        shell.fail("exec: cannot replace the shell while output is captured")
        return 126
    resolution = shell.resolve(args[0])
    if resolution.kind == "alias":
        shell.fail(f"exec: {args[0]} is an alias; exec the expanded command instead")
        return 126
    if resolution.kind == "builtin":
        shell.fail(f"exec: {args[0]} is a builtin; it cannot replace the shell")
        return 126
    if resolution.kind != "external" or not resolution.value:
        shell.fail(f"exec: {args[0]}: not found")
        return 127
    shell.prepare_exec()
    try:
        os.execvpe(resolution.value, [args[0]] + args[1:], os.environ)
    except OSError as exc:
        shell.fail(f"exec: {args[0]}: {exc.strerror or exc}")
        return 126
    return 126  # pragma: no cover - execvpe never returns on success


@command("cd", summary="change directory; cd - returns to the previous one",
         usage="cd [dir|-]", group="session")
def cmd_cd(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if len(args) > 1:
        shell.fail("usage: cd [dir|-]")
        return 2
    current = os.getcwd()
    if not args:
        target = os.environ.get("HOME") or os.path.expanduser("~")
        if not target or target == "~":
            shell.fail("cd: HOME is not set")
            return 1
    elif args[0] == "-":
        target = os.environ.get("OLDPWD", "")
        if not target:
            shell.fail("cd: OLDPWD is not set")
            return 1
        shell.write(target)
    else:
        target = os.path.expanduser(args[0])
    try:
        os.chdir(target)
    except OSError as exc:
        shell.fail(f"cd: {target}: {exc.strerror or exc}")
        return 1
    os.environ["OLDPWD"] = current
    os.environ["PWD"] = os.getcwd()
    return 0


def _dir_label(shell: "Shell", path: str) -> str:
    home = os.environ.get("HOME", "")
    if home and path == home:
        return "~"
    if home and path.startswith(home + os.sep):
        return "~" + path[len(home):]
    return path


def _write_dirs(shell: "Shell") -> None:
    entries = [os.getcwd()] + list(reversed(shell.directory_stack))
    shell.write(" ".join(_dir_label(shell, entry) for entry in entries))


@command("pushd", summary="push the current directory and change to another",
         usage="pushd [dir]", group="session",
         detail="With no argument, swap the current directory with the top of the stack. "
                "The stack belongs to this shell and is not the same thing as cd history.")
def cmd_pushd(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if len(args) > 1:
        shell.fail("usage: pushd [dir]")
        return 2
    current = os.getcwd()
    if args:
        target = os.path.expanduser(args[0])
    else:
        if not shell.directory_stack:
            shell.fail("pushd: the directory stack is empty")
            return 1
        target = shell.directory_stack[-1]
    try:
        os.chdir(target)
    except OSError as exc:
        shell.fail(f"pushd: {target}: {exc.strerror or exc}")
        return 1
    if args:
        shell.directory_stack.append(current)
    else:
        shell.directory_stack[-1] = current
    _write_dirs(shell)
    return 0


@command("popd", summary="return to the directory pushed before this one",
         usage="popd", group="session")
def cmd_popd(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if args:
        shell.fail("usage: popd")
        return 2
    if not shell.directory_stack:
        shell.fail("popd: the directory stack is empty")
        return 1
    target = shell.directory_stack.pop()
    try:
        os.chdir(target)
    except OSError as exc:
        shell.directory_stack.append(target)
        shell.fail(f"popd: {target}: {exc.strerror or exc}")
        return 1
    _write_dirs(shell)
    return 0


@command("dirs", summary="show or clear the directory stack",
         usage="dirs [-c]", group="session",
         detail="The current directory is printed first, then the stack from newest to oldest.")
def cmd_dirs(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if args and args[0] == "-c":
        shell.directory_stack.clear()
        return 0
    if args:
        shell.fail("usage: dirs [-c]")
        return 2
    _write_dirs(shell)
    return 0


@command("pwd", summary="print the working directory", usage="pwd", group="session")
def cmd_pwd(shell: "Shell", args: list[str], stdin: str | None) -> int:
    shell.write(os.getcwd())
    return 0


@command("echo", summary="print arguments; -n omits the newline, -e expands escapes",
         usage="echo [-n] [-e] [text ...]", group="session")
def cmd_echo(shell: "Shell", args: list[str], stdin: str | None) -> int:
    newline = True
    escapes = False
    while args and args[0] in ("-n", "-e", "-ne", "-en"):
        flag = args.pop(0)
        newline = newline and "n" not in flag
        escapes = escapes or "e" in flag
    text = " ".join(args)
    if escapes:
        table = {"\\n": "\n", "\\t": "\t", "\\r": "\r", "\\\\": "\\", "\\e": "\x1b"}
        for source, target in table.items():
            text = text.replace(source, target)
    shell.write(text, end="\n" if newline else "")
    return 0


def _test_evaluate(shell: "Shell", args: list[str]) -> int:
    """Evaluate a small, explicit subset of ``test``. Errors raise ValueError."""
    if not args:
        return 1
    if args[0] == "!":
        return 0 if _test_evaluate(shell, args[1:]) else 1
    if len(args) == 1:
        return 0 if args[0] else 1
    if len(args) == 2:
        operator, value = args
        if operator == "-z":
            return 0 if value == "" else 1
        if operator == "-n":
            return 0 if value != "" else 1
        if operator == "-v":
            return 0 if value in shell.variables or value in os.environ else 1
        if operator in ("-e", "-a"):
            return 0 if os.path.exists(value) else 1
        if operator == "-f":
            return 0 if os.path.isfile(value) else 1
        if operator == "-d":
            return 0 if os.path.isdir(value) else 1
        if operator == "-r":
            return 0 if os.access(value, os.R_OK) else 1
        if operator == "-w":
            return 0 if os.access(value, os.W_OK) else 1
        if operator == "-x":
            return 0 if os.access(value, os.X_OK) else 1
        if operator == "-s":
            return 0 if os.path.exists(value) and os.path.getsize(value) > 0 else 1
        if operator in ("-L", "-h"):
            return 0 if os.path.islink(value) else 1
        if operator == "-p":
            return 0 if os.path.exists(value) and stat.S_ISFIFO(os.stat(value).st_mode) else 1
        if operator == "-S":
            return 0 if os.path.exists(value) and stat.S_ISSOCK(os.stat(value).st_mode) else 1
        if operator == "-b":
            return 0 if os.path.exists(value) and stat.S_ISBLK(os.stat(value).st_mode) else 1
        if operator == "-c":
            return 0 if os.path.exists(value) and stat.S_ISCHR(os.stat(value).st_mode) else 1
        if operator == "-t":
            try:
                return 0 if os.isatty(int(value)) else 1
            except ValueError as exc:
                raise ValueError(f"-t needs a file descriptor: {value!r}") from exc
        raise ValueError(f"unknown unary operator {operator!r}")
    if len(args) == 3:
        left, operator, right = args
        if operator in ("=", "=="):
            return 0 if left == right else 1
        if operator == "!=":
            return 0 if left != right else 1
        if operator in ("-eq", "-ne", "-lt", "-le", "-gt", "-ge"):
            try:
                first, second = int(left, 10), int(right, 10)
            except ValueError as exc:
                raise ValueError("numeric comparison needs integers") from exc
            result = {"-eq": first == second, "-ne": first != second,
                      "-lt": first < second, "-le": first <= second,
                      "-gt": first > second, "-ge": first >= second}[operator]
            return 0 if result else 1
        raise ValueError(f"unknown binary operator {operator!r}")
    raise ValueError("too many arguments; combine tests one at a time")


@command("test", summary="evaluate a file, string or number condition",
         usage="test EXPR | [ EXPR ]", group="core", aliases=("[",),
         detail="Supports !, -e/-f/-d/-r/-w/-x/-s/-L/-p/-S/-b/-c/-t, -z, -n, -v, "
                "=, != and the integer comparisons -eq/-ne/-lt/-le/-gt/-ge. Shell "
                "operators such as < and > are left to the host shell.")
def cmd_test(shell: "Shell", args: list[str], stdin: str | None) -> int:
    args = list(args)
    if args and args[-1] == "]":
        args.pop()
    try:
        return _test_evaluate(shell, args)
    except ValueError as exc:
        shell.fail(f"test: {exc}")
        return 2


@command("read", summary="read one line into shell variables",
         usage="read [-r] [-p PROMPT] [NAME ...]", group="session",
         accepts_stdin=True,
         detail="A pipeline supplies the line; otherwise an interactive shell reads from the "
                "terminal. The last name receives the rest of the line, so read LINE keeps "
                "spaces. -r keeps backslashes literal.")
def cmd_read(shell: "Shell", args: list[str], stdin: str | None) -> int:
    raw = False
    prompt = ""
    names: list[str] = []
    index = 0
    while index < len(args):
        item = args[index]
        if item == "-r":
            raw = True
        elif item == "-p":
            index += 1
            if index >= len(args):
                shell.fail("usage: read [-r] [-p PROMPT] [NAME ...]")
                return 2
            prompt = args[index]
        elif item.startswith("-") and item != "-":
            shell.fail(f"read: unknown option {item}")
            return 2
        else:
            names.append(item)
        index += 1
    if not names:
        names = ["REPLY"]
    for name in names:
        if not _name_is_valid(name):
            shell.fail(f"read: {name!r}: not a valid name")
            return 2
    if stdin is not None:
        lines = stdin.splitlines()
        if not lines:
            return 1
        line = lines[0]
    elif shell.interactive:
        try:
            line = input(prompt)
        except EOFError:
            return 1
    else:
        line = sys.stdin.readline()
        if line == "":
            return 1
        line = line.rstrip("\n")
    if not raw:
        line = re.sub(r"\\(.)", r"\1", line)
    fields = line.split()
    if len(names) == 1:
        shell.variables[names[0]] = line
    else:
        for offset, name in enumerate(names[:-1]):
            shell.variables[name] = fields[offset] if offset < len(fields) else ""
        shell.variables[names[-1]] = " ".join(fields[len(names) - 1:]) if len(fields) >= len(names) else ""
    return 0


@command("set", summary="show or set a shell variable",
         usage="set [NAME[=value] ...]", group="session",
         detail="Shell variables belong to this session. They are not visible to child processes "
                "until export NAME promotes one. `set` with no arguments lists them sorted.")
def cmd_set(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if not args:
        if not shell.variables:
            shell.write(shell.paint("dim", "(no shell variables)"))
            return 0
        width = max(display_width(name) for name in shell.variables) + 2
        for name, value in sorted(shell.variables.items()):
            shell.write(f"{_fit(name, width)}{value}")
        return 0
    status = 0
    for item in args:
        if "=" not in item:
            if item in shell.variables:
                exported = os.environ.get(item) == shell.variables[item]
                suffix = "  (exported)" if exported else ""
                shell.write(f"{item}={shell.variables[item]}{suffix}")
            elif item in os.environ:
                shell.write(f"{item}={os.environ[item]}  (exported)")
            else:
                shell.fail(f"set: {item}: not set")
                status = 1
            continue
        name, value = item.split("=", 1)
        if not _name_is_valid(name):
            shell.fail(f"set: {name!r}: not a valid name")
            status = 1
            continue
        shell.variables[name] = value
    return status


@command("export", summary="show or set an environment variable for child processes",
         usage="export [NAME[=value] ...]", group="session",
         detail="With no arguments, lists the exported environment. export NAME promotes a shell "
                "variable; NAME=value sets both the variable and the environment. Values are "
                "inherited by every external command started from this session.")
def cmd_export(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if not args:
        for name, value in sorted(os.environ.items()):
            shell.write(f"{name}={value}")
        return 0
    status = 0
    for item in args:
        if "=" not in item:
            if item in shell.variables:
                os.environ[item] = shell.variables[item]
            elif item in os.environ:
                shell.write(f"{item}={os.environ[item]}")
            else:
                shell.fail(f"export: {item}: not set")
                status = 1
            continue
        name, value = item.split("=", 1)
        if not _name_is_valid(name):
            shell.fail(f"export: {name!r}: not a valid name")
            status = 1
            continue
        shell.variables[name] = value
        os.environ[name] = value
    return status


@command("unset", summary="remove a variable and its exported value",
         usage="unset <NAME> ...", group="session")
def cmd_unset(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if not args:
        shell.fail("usage: unset <NAME> ...")
        return 2
    status = 0
    for name in args:
        if not _name_is_valid(name):
            shell.fail(f"unset: {name!r}: not a valid name")
            status = 1
            continue
        shell.variables.pop(name, None)
        os.environ.pop(name, None)
    return status


@command("env", summary="print the exported environment, or one variable",
         usage="env [NAME]", group="session",
         detail="Only exported variables appear here. A variable created with set stays out of "
                "this list until export promotes it.")
def cmd_env(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if args:
        if args[0] in os.environ:
            shell.write(os.environ[args[0]])
            return 0
        shell.fail(f"env: {args[0]}: not exported")
        return 1
    for name, value in sorted(os.environ.items()):
        shell.write(f"{name}={value}")
    return 0


@command("return", summary="leave the current sourced file with a status",
         usage="return [status]", group="core",
         detail="Only valid while a script is being sourced. With no argument it uses the "
                "previous command's status. The status is masked to 0-255.")
def cmd_return(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if not shell.source_stack:
        shell.fail("return: not in a sourced file")
        return 1
    code = shell.last_status
    if args:
        try:
            code = int(args[0], 0) & 0xFF
        except ValueError:
            shell.fail(f"return: {args[0]!r} is not a status")
            return 2
    shell.return_requested = True
    return code


@command("shift", summary="drop leading script arguments",
         usage="shift [n]", group="core",
         detail="Removes the first n positional arguments (default 1). The arguments are "
                "restored when the sourced file returns.")
def cmd_shift(shell: "Shell", args: list[str], stdin: str | None) -> int:
    count = 1
    if args:
        try:
            count = int(args[0])
        except ValueError:
            shell.fail(f"shift: {args[0]!r} is not a number")
            return 2
    if count < 0 or count > len(shell.positional):
        shell.fail(f"shift: {count} is out of range")
        return 1
    del shell.positional[:count]
    return 0


@command("source", summary="run commands from a file in this shell",
         usage="source [--strict] <file> [args ...]", group="session", aliases=(".",),
         detail="Lines starting with # are comments; blank lines are ignored. A failing line is "
                "reported as file:line: status. --strict stops at the first failure instead of "
                "continuing. A sourced file shares this shell's directory, aliases and variables. "
                "Arguments become $1, $2, ... and are restored when it returns. Recursion is refused.")
def cmd_source(shell: "Shell", args: list[str], stdin: str | None) -> int:
    strict = False
    paths: list[str] = []
    script_args: list[str] = []
    for item in args:
        if item in ("--strict", "-s") and not paths:
            strict = True
        elif not paths:
            paths.append(item)
        else:
            script_args.append(item)
    if len(paths) != 1:
        shell.fail("usage: source [--strict] <file> [args ...]")
        return 2
    return shell.source(paths[0], strict=strict, args=script_args)


@command("prompt", summary="choose how much the prompt shows",
         usage="prompt [auto|full|short|minimal]", group="session",
         detail="auto uses full at 72+ columns, short at 40+, minimal below. The choice is saved. "
                "The prompt is measured against the real window width and never wraps.")
def cmd_prompt(shell: "Shell", args: list[str], stdin: str | None) -> int:
    from .config import PROMPT_MODES

    if not args:
        shell.write(f"mode   {shell.config.prompt}")
        shell.write(f"width  {shell.cols} columns")
        shell.write("modes  " + ", ".join(PROMPT_MODES))
        shell.write("preview  " + shell.prompt())
        return 0
    choice = args[0]
    if choice not in PROMPT_MODES:
        shell.fail(f"prompt: {choice!r}; choose " + ", ".join(PROMPT_MODES))
        return 1
    shell.config.prompt = choice
    shell.save_config()
    shell.write(f"prompt {choice}")
    return 0


@command("theme", summary="list, switch or auto-detect the palette",
         usage="theme [name|auto|next|prev]", group="session",
         detail="Palettes are rendered for the colour depth the terminal reports: truecolour, "
                "256, 16, or none. auto picks mono on a monochrome terminal.")
def cmd_theme(shell: "Shell", args: list[str], stdin: str | None) -> int:
    names = theme.names()
    if not args:
        shell.write(f"colour depth  {shell.caps.depth_name} ({shell.caps.depth_reason})")
        for name in names:
            spec = theme.SPECS[name]
            marker = ">" if name == shell.palette.name else " "
            rendered = theme.get(name, shell.caps.depth)
            if shell.cols >= 72:
                shell.write(f" {marker} {rendered.paint('user', name.ljust(10))} "
                            f"{rendered.paint('dim', spec.description)}")
            else:
                shell.write(f" {marker} {rendered.paint('user', name)}")
        shell.write(shell.paint("dim", "theme <name> · theme auto · theme next"))
        return 0
    choice = args[0]
    if choice == "auto":
        shell.config.colour = "auto"
        shell.config.palette = theme.auto_name(shell.caps.depth)
        shell.reload_theme()
        shell.save_config()
        shell.write(f"palette {shell.palette.name} at {shell.caps.depth_name} (auto)")
        return 0
    if choice in ("next", "prev"):
        index = names.index(shell.palette.name) if shell.palette.name in names else 0
        step = 1 if choice == "next" else -1
        choice = names[(index + step) % len(names)]
    if choice not in theme.SPECS:
        shell.fail(f"unknown palette {choice!r}; try " + ", ".join(names))
        return 1
    shell.config.palette = choice
    shell.reload_theme()
    shell.save_config()
    shell.write(f"palette set to {shell.palette.name}")
    return 0


@command("config", summary="show, change or locate the saved settings",
         usage="config [show|path|get KEY|set KEY VALUE|reset]", group="session",
         detail="The file is JSON, written atomically. An unreadable file is moved aside rather "
                "than overwritten, and unknown keys are reported by doctor.")
def cmd_config(shell: "Shell", args: list[str], stdin: str | None) -> int:
    action = args[0] if args else "show"
    if action == "path":
        shell.write(str(shell.config.source or shell.config_path))
        return 0
    if action == "show":
        for key in shell.config.keys():
            shell.write(f"{key:<20}{shell.config.get(key)}")
        if shell.aliases:
            shell.write(f"{'aliases':<20}{len(shell.aliases)} defined")
        shell.write(f"{'file':<20}{shell.config.source or shell.config_path}")
        return 0
    if action == "get":
        if len(args) != 2:
            shell.fail("usage: config get KEY")
            return 2
        try:
            shell.write(str(shell.config.get(args[1])))
        except KeyError:
            shell.fail(f"config: no such key: {args[1]}")
            return 1
        return 0
    if action == "set":
        if len(args) < 3:
            shell.fail("usage: config set KEY VALUE")
            return 2
        key, value = args[1], " ".join(args[2:])
        try:
            coerced = shell.config.set(key, value)
        except (ValueError, TypeError) as exc:
            shell.fail(f"config: {exc}")
            return 1
        shell.reload_theme()
        shell.save_config()
        shell.write(f"{key} = {coerced}")
        return 0
    if action == "reset":
        shell.config.reset()
        shell.aliases.clear()
        shell.reload_theme()
        shell.save_config()
        shell.write("config reset to defaults")
        return 0
    shell.fail(f"config: unknown action {action!r}")
    return 2


@command("log", summary="capture a command audit for this session",
         usage="log [start|stop|status|path]", group="session",
         detail="Records each command, its exit status, and external program output with a gutter. "
                "While auditing, external children see a pipe rather than a terminal, so full-screen "
                "programs should be run with the audit stopped. For the untranslated byte stream, "
                "start the emulator with --transcript FILE.")
def cmd_log(shell: "Shell", args: list[str], stdin: str | None) -> int:
    action = args[0] if args else "status"
    if action == "start":
        path = shell.audit.start()
        if path is None:
            shell.fail(f"log: cannot write in {shell.log_dir}")
            return 1
        shell.write(f"audit -> {path}")
        return 0
    if action == "stop":
        path = shell.audit.stop()
        shell.write(f"audit stopped ({path})" if path else "audit was not running")
        return 0
    if action == "path":
        shell.write(str(shell.audit.path or shell.log_dir / "session.log"))
        return 0
    if action == "status":
        if shell.audit.active:
            shell.write(f"auditing  yes")
            shell.write(f"file      {shell.audit.path}")
            shell.write(f"entries   {shell.audit.entries}")
            shell.write("output    captured (children see a pipe)")
        else:
            shell.write("auditing  no (log start)")
        shell.write(f"directory {shell.log_dir}")
        return 0
    shell.fail(f"log: unknown action {action!r}")
    return 2


# ---------------------------------------------------------------------- system
@command("ver", summary="shell and host versions", usage="ver", group="system",
         aliases=("version",))
def cmd_ver(shell: "Shell", args: list[str], stdin: str | None) -> int:
    shell.write(f"{CODENAME} {VERSION} ({OS_NAME})")
    shell.write(f"python {platform.python_version()} · {platform.system()} {platform.release()}")
    shell.write(f"terminal {shell.caps.depth_name} colour · "
                f"{'unicode' if shell.caps.unicode else 'ascii'} glyphs · {shell.cols}x{shell.rows}")
    return 0


@command("status", summary="session, host and terminal facts", usage="status",
         group="system", aliases=("st",))
def cmd_status(shell: "Shell", args: list[str], stdin: str | None) -> int:
    uptime = int(time.time() - shell.started)
    load = ", ".join(f"{value:.2f}" for value in os.getloadavg()) if hasattr(os, "getloadavg") else "n/a"
    rows = [
        ("user", f"{shell.user}@{shell.hostname}"),
        ("cwd", os.getcwd()),
        ("shell", f"{CODENAME} {VERSION}"),
        ("host", f"{platform.system()} {platform.release()} ({platform.machine()})"),
        ("pty", "yes" if shell.caps.tty else "no"),
        ("terminal", f"{shell.caps.term or 'unset'} · {shell.cols}x{shell.rows} · {shell.caps.depth_name}"),
        ("uptime", f"{uptime}s"),
        ("load", load),
        ("palette", f"{shell.palette.name} ({shell.caps.depth_name})"),
        ("commands", f"{len(shell.history)} run · {len(shell.aliases)} aliases"),
        ("audit", "on" if shell.audit.active else "off"),
        ("config", str(shell.config_path)),
    ]
    _write_table(shell, rows)
    return 0


@command("about", summary="what StitchReaperOS and StitchRIP are",
         usage="about", group="system")
def cmd_about(shell: "Shell", args: list[str], stdin: str | None) -> int:
    shell.write(f"{OS_NAME} is a StitchReaper guild system: a real terminal, a real")
    shell.write("shell, and boot frames drawn from code rather than by hand.")
    shell.write("StitchRIP is the shell you are typing into. It runs on Linux,")
    shell.write("Termux/Android and Windows, and adapts to what the host can do.")
    shell.write(shell.paint("dim", "type 'help' to see the command set"))
    return 0


@command("caps", summary="what this terminal supports, and why",
         usage="caps [--json]", group="system", aliases=("term",),
         detail="Every adaptive decision reads this. depth_reason names the rule that chose the "
                "colour depth, so an unexpected monochrome session can be explained rather than guessed at. "
                "--json emits the same facts with stable keys, for scripts and bug reports.")
def cmd_caps(shell: "Shell", args: list[str], stdin: str | None) -> int:
    c = shell.caps
    from .caps import caps_json, platform_label

    if "--json" in args:
        import json

        shell.write(json.dumps(caps_json(c, shell.config_path), indent=2, sort_keys=True))
        return 0

    rows = [
        ("terminal", f"{c.term or 'unset'} {c.term_program}".strip()),
        ("size", f"{c.cols}x{c.rows}"),
        ("tty", "yes" if c.tty else "no (redirected or captured)"),
        ("colour", f"{c.depth_name} — {c.depth_reason}"),
        ("colour eff", f"{c.color_depth_effective} — applied to output"),
        ("COLORTERM", c.colourterm or "unset"),
        ("glyphs", f"{'unicode' if c.unicode else 'ascii'} — {c.unicode_reason}"),
        ("paste", f"{c.paste} — {'200~ / 201~ markers' if c.paste == 'bracketed' else 'raw newlines'}"),
        ("signals", ", ".join(c.signals) or "none reported"),
        ("encoding", c.encoding),
        ("readline", "yes" if c.readline else "no"),
        ("platform", f"{platform_label(c)} · {c.platform} {c.release}"),
        ("machine", c.machine),
        ("python", c.python),
        ("shell env", c.shell),
        ("config", str(shell.config_path)),
    ]
    if c.is_windows:
        rows.append(("windows note", "no PTY in the standard library; full-screen programs degrade"))
    if c.is_termux:
        rows.append(("termux note", "the intended in-APK shell; PTY and resize are available"))
    if c.is_wsl:
        rows.append(("wsl note", "PTY works; clipboard and some keys depend on the terminal"))
    _write_table(shell, rows)
    return 0


@dataclass
class Check:
    state: str
    label: str
    detail: str = ""
    hint: str = ""


def _doctor_checks(shell: "Shell") -> list[Check]:
    c = shell.caps
    checks: list[Check] = []
    checks.append(Check("ok" if c.tty else "warn", "output is a terminal",
                        "yes" if c.tty else "no — colour and paging are off",
                        "" if c.tty else "run inside a terminal, or set STITCHRIP_COLOUR=16 for a captured log"))
    checks.append(Check("ok" if c.term and c.term != "dumb" else "warn", "TERM is usable",
                        c.term or "unset",
                        "" if c.term and c.term != "dumb" else "export TERM=xterm-256color"))
    checks.append(Check("ok" if c.depth > 1 else "warn", "colour",
                        f"{c.depth_name} (effective {c.color_depth_effective}) — {c.depth_reason}",
                        "" if c.depth > 1 else "set STITCHRIP_COLOUR=256, or keep mono deliberately"))
    checks.append(Check("ok" if c.unicode else "warn", "unicode glyphs",
                        f"{'enabled' if c.unicode else 'ascii fallback'} — {c.unicode_reason}",
                        "" if c.unicode else "set STITCHRIP_UNICODE=1 after checking the font"))
    checks.append(Check("ok" if c.paste == "bracketed" else "warn", "bracketed paste",
                        "markers accepted — a pasted block becomes one line"
                        if c.paste == "bracketed" else "plain — a pasted block arrives line by line",
                        "" if c.paste == "bracketed" else
                        "set STITCHRIP_PASTE=bracketed if the terminal supports 2004"))
    resize = "SIGWINCH" in c.signals
    checks.append(Check("ok" if resize else "warn", "resize signals",
                        "SIGWINCH available — pager and prompt re-measure"
                        if resize else "no SIGWINCH; width is only re-read at the prompt",
                        "" if resize else "run inside a POSIX PTY; Windows has no SIGWINCH"))
    narrow = c.cols < 80 or c.rows < 24
    checks.append(Check("warn" if narrow else "ok", "window size",
                        f"{c.cols}x{c.rows}" + (" — narrow, prompt will shorten" if narrow else ""),
                        "resize to at least 80x24 for full tables" if narrow else ""))
    checks.append(Check("ok" if c.readline else "warn", "readline",
                        "available" if c.readline else "missing — no line editing or completion",
                        "" if c.readline else "install the readline module or use pyreadline3 on Windows"))
    try:
        shell.config_home.mkdir(parents=True, exist_ok=True)
        probe = shell.config_home / ".write-test"
        probe.write_text("ok", encoding="utf-8")
        probe.unlink()
        checks.append(Check("ok", "settings directory writable", str(shell.config_home)))
    except OSError as exc:
        checks.append(Check("fail", "settings directory writable",
                            f"{shell.config_home}: {exc.strerror or exc}",
                            "set STITCHRIP_HOME to a writable directory"))
    if shell.config.problems:
        for problem in shell.config.problems:
            checks.append(Check("warn", "config", problem, "config reset rewrites a clean file"))
    else:
        checks.append(Check("ok", "config", shell.config.source or "defaults (no file yet)"))
    if c.is_windows:
        checks.append(Check("warn", "PTY", "Windows has no PTY in the standard library",
                            "full-screen programs degrade; Termux or Linux gives the real thing"))
    elif not os.environ.get("SHELL"):
        checks.append(Check("warn", "SHELL", "unset; external commands use /bin/sh",
                            "export SHELL=/bin/bash for job control and readline in children"))
    else:
        checks.append(Check("ok", "SHELL", os.environ.get("SHELL", "")))
    return checks


@command("doctor", summary="diagnose the environment with concrete fixes",
         usage="doctor [--json]", group="system",
         detail="Exit status 1 if any check failed, 0 otherwise. Warnings do not fail: they are "
                "the degradations this shell is designed to survive. --json emits the same "
                "checks, states and fixes for a tool to consume.")
def cmd_doctor(shell: "Shell", args: list[str], stdin: str | None) -> int:
    as_json = bool(args and args[0] == "--json")
    checks = _doctor_checks(shell)
    if as_json:
        payload = [{"state": check.state, "label": check.label,
                    "detail": check.detail, "fix": check.hint} for check in checks]
        shell.write(json.dumps(payload, indent=2, sort_keys=True))
        return 1 if any(check.state == "fail" for check in checks) else 0
    glyphs = shell.glyphs
    marks = {"ok": glyphs.ok, "warn": glyphs.warn, "fail": glyphs.fail}
    failed = 0
    for check in checks:
        mark = marks[check.state]
        role = {"ok": "ok", "warn": "warn", "fail": "error"}[check.state]
        line = f"[{shell.paint(role, mark)}] {check.label}"
        if check.detail:
            line += f" — {check.detail}"
        shell.write(line)
        if check.hint:
            shell.write(shell.paint("dim", f"      fix: {check.hint}"))
        failed += check.state == "fail"
    warnings = sum(check.state == "warn" for check in checks)
    shell.write()
    shell.write(f"{len(checks)} checks · {len(checks) - failed - warnings} ok · "
                f"{warnings} warnings · {failed} failed")
    return 1 if failed else 0


@command("fetch", summary="a system card, sized to the window",
         usage="fetch", group="system", aliases=("neofetch",),
         detail="The logo is drawn with the same 5x7 font as the boot frames. Below 60 columns "
                "the logo is dropped rather than wrapped into noise.")
def cmd_fetch(shell: "Shell", args: list[str], stdin: str | None) -> int:
    from ..boot.font import glyph

    logo = _logo_block(shell)
    uptime = int(time.time() - shell.started)
    host_uptime = ""
    try:
        seconds = float(Path("/proc/uptime").read_text().split()[0])
        host_uptime = f"{int(seconds // 3600)}h {int(seconds % 3600 // 60)}m"
    except (OSError, ValueError, IndexError):
        host_uptime = "n/a"
    try:
        usage = shutil.disk_usage(os.getcwd())
        disk = f"{usage.free / 1e9:.1f} GB free"
    except OSError:
        disk = "n/a"
    facts = [
        ("os", f"{OS_NAME} ({CODENAME} {VERSION})"),
        ("host", f"{shell.user}@{shell.hostname}"),
        ("kernel", f"{platform.system()} {platform.release()}"),
        ("uptime", f"host {host_uptime} · shell {uptime}s"),
        ("term", f"{shell.caps.term or 'unset'} {shell.cols}x{shell.rows}"),
        ("colour", shell.caps.depth_name),
        ("glyphs", "unicode" if shell.caps.unicode else "ascii"),
        ("python", shell.caps.python),
        ("palette", shell.palette.name),
        ("disk", disk),
    ]
    fact_lines = [shell.paint("accent", label.ljust(8)) + value for label, value in facts]
    available = max(3, shell.rows - 1)
    if logo and shell.cols >= 60 and available >= len(logo) + 3:
        width = max(len(line) for line in logo) + 2
        for index, line in enumerate(logo):
            right = fact_lines[index] if index < len(fact_lines) else ""
            shell.write(shell.paint("accent", line.ljust(width)) + right)
        for line in fact_lines[len(logo):]:
            shell.write(" " * width + line)
    elif len(fact_lines) > available:
        shown = fact_lines[:max(1, available - 1)]
        shown.append(shell.paint("dim", f"… {len(fact_lines) - len(shown)} more facts at this height"))
        for line in shown:
            shell.write(line)
    else:
        for line in fact_lines:
            shell.write(line)
    return 0


def _logo_block(shell: "Shell") -> list[str]:
    from ..boot.font import glyph

    rows = [""] * 7
    for index, ch in enumerate("SR"):
        pattern = glyph(ch)
        for row, line in enumerate(pattern):
            block = "".join(shell.block if pixel == "#" else " " for pixel in line)
            rows[row] += block + ("  " if index == 0 else "")
    return rows


@command("keys", summary="the keys that do something here",
         usage="keys", group="system",
         detail="Readline bindings apply when the shell is interactive. Emulator keys apply to "
                "the outer glass and cannot be seen by the child; that is why detach is Ctrl-].")
def cmd_keys(shell: "Shell", args: list[str], stdin: str | None) -> int:
    shell.write(shell.paint("accent", "line editing"))
    if shell.caps.readline:
        for line in ("Ctrl-A / Ctrl-E   start / end of line",
                     "Ctrl-U / Ctrl-K   delete to start / end",
                     "Ctrl-W            delete previous word",
                     "Ctrl-R            reverse search history",
                     "Tab               complete command, alias, theme, mode, path, $VAR",
                     "Up / Down         previous / next command"):
            shell.write("  " + line)
    else:
        shell.write("  readline is missing: no line editing, history search or completion")
    shell.write(shell.paint("accent", "shell"))
    for line in ("Ctrl-C            cancel the current line",
                 "Ctrl-D            leave the shell",
                 "Ctrl-L            clear the screen"):
        shell.write("  " + line)
    shell.write(shell.paint("accent", "emulator"))
    for line in ("Ctrl-]            leave the emulator without killing the child",
                 "SIGWINCH          resize is forwarded to the child",
                 "Ctrl-C / Ctrl-Z   forwarded to the child, not eaten by the glass"):
        shell.write("  " + line)
    return 0


@command("mount", summary="list, bind or create virtual mounts",
         usage="mount [--list] [--read-only] SOURCE MOUNTPOINT | mount --memory MOUNTPOINT",
         group="system",
         detail="Mounts are session-local. A host mount binds an existing directory at an "
                "absolute virtual path; a memory mount is an independent in-memory tree. "
                "The longest mount point wins, read-only mounts refuse writes, and unmounting "
                "a parent is refused while a child mount remains. Existing file builtins and "
                "child processes still use host paths; use vfs to inspect the virtual tree.")
def cmd_mount(shell: "Shell", args: list[str], stdin: str | None) -> int:
    read_only = False
    memory = False
    listing = False
    operands: list[str] = []
    options = True
    for arg in args:
        if options and arg == "--":
            options = False
        elif options and arg in ("--read-only", "-r"):
            read_only = True
        elif options and arg in ("--memory", "-m"):
            memory = True
        elif options and arg in ("--list", "-l"):
            listing = True
        elif options and arg in ("--help", "-h"):
            shell.write("usage: mount [--list] [--read-only] SOURCE MOUNTPOINT")
            shell.write("       mount --memory [--read-only] MOUNTPOINT")
            return 0
        elif options and arg.startswith("-"):
            shell.fail(f"mount: unknown option {arg}")
            return 2
        else:
            operands.append(arg)
    if listing and operands:
        shell.fail("mount: --list does not take operands")
        return 2
    if not args or listing:
        lines = mount_lines(shell.vfs)
        if not lines:
            shell.write("no mounts (use mount SOURCE MOUNTPOINT or mount --memory MOUNTPOINT)")
        else:
            for line in lines:
                shell.write(line)
        return 0
    if not operands:
        shell.fail("mount: expected SOURCE and MOUNTPOINT, or --memory MOUNTPOINT")
        return 2
    try:
        if memory:
            if len(operands) != 1:
                shell.fail("mount: --memory needs exactly one mount point")
                return 2
            mount = shell.vfs.mount_memory(operands[0], read_only=read_only)
        else:
            if len(operands) != 2:
                shell.fail("mount: host mounts need SOURCE and MOUNTPOINT")
                return 2
            mount = shell.vfs.mount_host(operands[1], operands[0], read_only=read_only)
    except VfsError as exc:
        shell.fail(f"mount: {exc}")
        return 1
    shell.write(f"mounted {mount.source} at {mount.point} ({mount.kind}, {mount.mode})")
    return 0


@command("umount", summary="remove a virtual mount",
         usage="umount MOUNTPOINT", group="system", aliases=("unmount",),
         detail="A mount with a mounted child is refused; unmount the child first. "
                "The operation only changes the session's virtual namespace; it never "
                "deletes the host directory or memory contents.")
def cmd_umount(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if args and args[0] in ("--help", "-h"):
        shell.write("usage: umount MOUNTPOINT")
        return 0
    if len(args) != 1:
        shell.fail("umount: exactly one mount point is required")
        return 2
    try:
        mount = shell.vfs.unmount(args[0])
    except VfsError as exc:
        shell.fail(f"umount: {exc}")
        return 1
    shell.write(f"unmounted {mount.point}")
    return 0


@command("vfs", summary="inspect or modify files through virtual mounts",
         usage="vfs [ls|cat|write|mkdir|remove|rmdir|resolve] [PATH] [TEXT ...]",
         group="tools",
         detail="With no subcommand, lists the mount table. ls, cat, write, mkdir, remove "
                "and rmdir operate through the longest matching mount and respect read-only "
                "mounts. write takes its text from arguments or a pipeline. resolve prints "
                "the winning mount and the host path, when the backend has one.")
def cmd_vfs(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if not args or args[0] in ("--list", "-l"):
        lines = mount_lines(shell.vfs)
        for line in lines or ["no mounts"]:
            shell.write(line)
        return 0
    if args[0] in ("--help", "-h", "help"):
        shell.write("usage: vfs [ls|cat|write|mkdir|remove|rmdir|resolve] [PATH] [TEXT ...]")
        return 0
    action = args[0]
    rest = args[1:]
    try:
        if action == "ls":
            path = rest[0] if rest else "/"
            if len(rest) > 1:
                shell.fail("vfs ls: one path at a time")
                return 2
            for name in shell.vfs.listdir(path):
                shell.write(name)
            return 0
        if action == "cat":
            if len(rest) != 1:
                shell.fail("vfs cat: exactly one path is required")
                return 2
            shell.write_raw(shell.vfs.read_text(rest[0]))
            return 0
        if action == "write":
            if not rest:
                shell.fail("vfs write: a path is required")
                return 2
            path, text_parts = rest[0], rest[1:]
            if text_parts:
                text = " ".join(text_parts)
            elif stdin is not None:
                text = stdin
            else:
                shell.fail("vfs write: text is required (or pipe it to stdin)")
                return 2
            shell.vfs.write_text(path, text)
            shell.write(f"wrote {len(text.encode('utf-8'))} bytes to {path}")
            return 0
        if action == "mkdir":
            if len(rest) != 1:
                shell.fail("vfs mkdir: exactly one path is required")
                return 2
            shell.vfs.mkdir(rest[0])
            return 0
        if action == "remove":
            if len(rest) != 1:
                shell.fail("vfs remove: exactly one path is required")
                return 2
            if shell.vfs.is_dir(rest[0]):
                shell.fail("vfs remove: path is a directory; use vfs rmdir")
                return 1
            shell.vfs.remove(rest[0])
            return 0
        if action == "rmdir":
            if len(rest) != 1:
                shell.fail("vfs rmdir: exactly one path is required")
                return 2
            shell.vfs.rmdir(rest[0])
            return 0
        if action == "resolve":
            if len(rest) > 1:
                shell.fail("vfs resolve: one path at a time")
                return 2
            resolved = shell.vfs.resolve(rest[0] if rest else "/")
            shell.write(f"{resolved.virtual} -> {resolved.mount.point} "
                        f"({resolved.mount.kind}, {resolved.mount.mode})")
            shell.write(f"relative: {resolved.relative or '.'}")
            shell.write(f"source: {resolved.mount.source}")
            if resolved.host_path is not None:
                shell.write(f"host: {resolved.host_path}")
            return 0
    except VfsError as exc:
        shell.fail(f"vfs {action}: {exc}")
        return 1
    shell.fail(f"vfs: unknown action {action!r}")
    return 2


@command("boot", summary="replay the boot frames, list or run the boot chain",
         usage="boot [--list | --run] [DIRECTORY]", group="system",
         detail="With no option, replays the splash and the five stages. --list shows the "
                "recognised *.stitch files in stage order without running them; --run sources "
                "them through the shell in firmware, kernel, vfs, session, shell order and "
                "stops at the first failing stage. The directory defaults to $STITCHRIP_BOOT_DIR "
                "or /etc/stitch; a missing chain is reported, not invented.")
def cmd_boot(shell: "Shell", args: list[str], stdin: str | None) -> int:
    action = "replay"
    directory: Path | None = None
    for arg in args:
        if arg in ("--list", "-l"):
            if action == "run":
                shell.fail("boot: choose --list or --run, not both")
                return 2
            action = "list"
        elif arg in ("--run", "-r"):
            if action == "list":
                shell.fail("boot: choose --list or --run, not both")
                return 2
            action = "run"
        elif arg in ("--help", "-h"):
            shell.write("usage: boot [--list | --run] [DIRECTORY]")
            return 0
        elif arg.startswith("-"):
            shell.fail(f"boot: unknown option {arg}")
            return 2
        elif directory is None:
            directory = Path(arg).expanduser()
        else:
            shell.fail("boot: at most one directory")
            return 2
    if action == "replay":
        if directory is not None:
            shell.fail("boot: use --list or --run with a directory")
            return 2
        shell.write(shell.paint("accent", shell.banner_text))
        shell.write(shell.paint("dim", "boot sequence, firmware to shell"))
        for step in ("firmware", "kernel", "vfs", "session", "shell"):
            shell.write(f"  {shell.paint('ok', shell.glyphs.ok)} {step}")
        shell.write(shell.paint("dim", "the real frames are PNGs in deliverables/stitchreaperos/boot"))
        return 0

    plan = bootchain.discover(directory)
    if action == "list":
        for row in bootchain.describe(plan):
            shell.write(row)
        return 0 if plan.exists else 1

    if not plan.exists:
        shell.fail(f"boot: {plan.directory}: not found")
        return 1
    run = bootchain.run_boot_chain(shell, plan.directory)
    if run.ok:
        shell.write(shell.paint("ok", f"{shell.glyphs.ok} boot: {run.completed} stage(s) completed"))
    else:
        shell.fail(f"boot: stopped after {run.completed} of {len(plan.entries)} stage(s)")
    return run.status


@command("clear", summary="clear the screen", usage="clear", group="system", aliases=("cls",))
def cmd_clear(shell: "Shell", args: list[str], stdin: str | None) -> int:
    shell.out.write("\x1b[2J\x1b[H")
    shell.out.flush()
    return 0


# ----------------------------------------------------------------------- tools
@command("time", summary="measure a command's real, user and system time",
         usage="time [--json] [--repeat N] <command> ...", group="tools",
         detail="Builtins are measured in-process; external commands through wait4-style child "
                "accounting. The measured command's exit status is returned. The command gives up "
                "nothing to time it: pipes still pipe, full-screen programs still run. "
                "--json captures the command's stdout and emits one JSON object instead of the "
                "human line; because it captures, a full-screen program is not usable with it. "
                "--repeat N runs it N times and reports every run plus the mean and spread.")
def cmd_time(shell: "Shell", args: list[str], stdin: str | None) -> int:
    as_json = False
    repeat = 1
    while args:
        if args[0] == "--json":
            as_json = True
            args = args[1:]
            continue
        if args[0] in ("--repeat", "-n"):
            if len(args) < 2:
                shell.fail("usage: time [--json] [--repeat N] <command> ...")
                return 2
            try:
                repeat = int(args[1])
            except ValueError:
                shell.fail(f"time: {args[1]!r} is not a repeat count")
                return 2
            args = args[2:]
            continue
        break
    if not args:
        shell.fail("usage: time [--json] [--repeat N] <command> ...")
        return 2
    if not 1 <= repeat <= 100:
        shell.fail("time: repeat must be between 1 and 100")
        return 2
    # args have already been through shlex.split; re-quote them so a quoted
    # argument such as sh -c 'printf hi' survives the second parse.
    line = shlex.join(args)
    real_out = shell.out
    runs: list[dict[str, Any]] = []
    outputs: list[str] = []
    status = 0
    for _ in range(repeat):
        sink = io.StringIO() if as_json else None
        if sink is not None:
            shell.out = sink
            shell.capture_external = True
        before = time.perf_counter()
        cpu_before = os.times() if hasattr(os, "times") else None
        try:
            status = shell.execute(line, record=False)
        finally:
            elapsed = time.perf_counter() - before
            if sink is not None:
                shell.out = real_out
                shell.capture_external = False
        if cpu_before is not None:
            cpu_after = os.times()
            user = cpu_after.children_user - cpu_before.children_user
            system = cpu_after.children_system - cpu_before.children_system
            if not user and not system:
                user = cpu_after.user - cpu_before.user
                system = cpu_after.system - cpu_before.system
        else:  # pragma: no cover
            user = system = 0.0
        produced = sink.getvalue() if sink is not None else ""
        if sink is not None:
            outputs.append(produced)
        runs.append({"status": status, "real_s": round(elapsed, 6),
                     "user_s": round(user, 6), "sys_s": round(system, 6),
                     "output": produced})
    reals = [run["real_s"] for run in runs]
    users = [run["user_s"] for run in runs]
    systems = [run["sys_s"] for run in runs]
    total = sum(reals)
    mean = total / len(runs)
    if as_json:
        payload = {
            "command": line,
            "status": status,
            "repeat": repeat,
            "real_s": round(mean, 6),
            "user_s": round(sum(users) / len(users), 6),
            "sys_s": round(sum(systems) / len(systems), 6),
            "total_s": round(total, 6),
            "min_real_s": min(reals),
            "max_real_s": max(reals),
            "runs": runs,
            "output": "".join(outputs),
        }
        shell.write(json.dumps(payload, sort_keys=True))
        return status
    # Timing goes to stderr, as `time` does in a real shell, so redirecting the
    # measured command's output does not also capture the measurement.
    suffix = f" · {repeat} runs · min {min(reals):.3f}s max {max(reals):.3f}s" if repeat > 1 else ""
    shell.err.write(f"real {mean:.3f}s  user {sum(users) / len(users):.3f}s  "
                    f"sys {sum(systems) / len(systems):.3f}s  status {status}{suffix}\n")
    shell.err.flush()
    return status


_ALLOWED_NODES = (
    ast.Expression, ast.BinOp, ast.UnaryOp, ast.Constant, ast.Call, ast.Name,
    ast.Load, ast.Add, ast.Sub, ast.Mult, ast.Div, ast.FloorDiv, ast.Mod,
    ast.Pow, ast.UAdd, ast.USub, ast.Tuple, ast.List,
)

_CONSTANTS = {"pi": math.pi, "e": math.e, "tau": math.tau, "inf": math.inf}
_FUNCTIONS: dict[str, Callable[..., Any]] = {
    "abs": abs, "round": round, "min": min, "max": max, "sum": sum,
    "int": int, "float": float, "sqrt": math.sqrt, "log": math.log,
    "log2": math.log2, "log10": math.log10, "exp": math.exp,
    "sin": math.sin, "cos": math.cos, "tan": math.tan,
    "asin": math.asin, "acos": math.acos, "atan": math.atan, "atan2": math.atan2,
    "floor": math.floor, "ceil": math.ceil, "trunc": math.trunc,
    "degrees": math.degrees, "radians": math.radians, "hypot": math.hypot,
}


def evaluate(expression: str) -> Any:
    """Evaluate arithmetic without eval(); raise ValueError for anything else."""
    text = expression.strip()
    if not text:
        raise ValueError("empty expression")
    if len(text) > 200:
        raise ValueError("expression is longer than 200 characters")
    try:
        tree = ast.parse(text, mode="eval")
    except SyntaxError as exc:
        raise ValueError(f"syntax error at offset {exc.offset}") from None
    nodes = list(ast.walk(tree))
    if len(nodes) > 64:
        raise ValueError("expression has more than 64 nodes")
    for node in nodes:
        if not isinstance(node, _ALLOWED_NODES):
            raise ValueError(f"{type(node).__name__} is not allowed")
        if isinstance(node, ast.Name) and node.id not in _CONSTANTS and node.id not in _FUNCTIONS:
            raise ValueError(f"unknown name {node.id!r}")
        if isinstance(node, ast.Call) and not isinstance(node.func, ast.Name):
            raise ValueError("only named functions may be called")
    result = _eval_node(tree.body)
    if isinstance(result, complex):
        raise ValueError("complex results are not supported")
    if isinstance(result, float) and (math.isnan(result) or math.isinf(result)):
        return result
    return result


def _eval_node(node: ast.AST) -> Any:
    if isinstance(node, ast.Constant):
        if isinstance(node.value, (int, float, bool)):
            return node.value
        raise ValueError("only numbers are allowed")
    if isinstance(node, ast.Name):
        if node.id in _CONSTANTS:
            return _CONSTANTS[node.id]
        raise ValueError(f"{node.id!r} is a function; call it")
    if isinstance(node, ast.UnaryOp):
        value = _eval_node(node.operand)
        if isinstance(node.op, ast.UAdd):
            return +value
        if isinstance(node.op, ast.USub):
            return -value
        raise ValueError("unsupported unary operator")
    if isinstance(node, ast.BinOp):
        left = _eval_node(node.left)
        right = _eval_node(node.right)
        if isinstance(node.op, ast.Pow):
            if isinstance(right, (int, float)) and abs(right) > 1024 and abs(left) > 1:
                raise ValueError("exponent is capped at 1024")
        table = {ast.Add: lambda a, b: a + b, ast.Sub: lambda a, b: a - b,
                 ast.Mult: lambda a, b: a * b, ast.Div: lambda a, b: a / b,
                 ast.FloorDiv: lambda a, b: a // b, ast.Mod: lambda a, b: a % b,
                 ast.Pow: lambda a, b: a ** b}
        operation = table.get(type(node.op))
        if operation is None:
            raise ValueError("unsupported operator")
        try:
            return operation(left, right)
        except ZeroDivisionError:
            raise ValueError("division by zero") from None
        except (OverflowError, ValueError) as exc:
            raise ValueError(str(exc)) from None
    if isinstance(node, ast.Call):
        name = node.func.id
        function = _FUNCTIONS.get(name)
        if function is None:
            raise ValueError(f"unknown function {name!r}")
        if node.keywords:
            raise ValueError("keyword arguments are not supported")
        arguments = [_eval_node(argument) for argument in node.args]
        try:
            return function(*arguments)
        except (TypeError, ValueError, OverflowError) as exc:
            raise ValueError(str(exc)) from None
    if isinstance(node, ast.Tuple):
        return tuple(_eval_node(item) for item in node.elts)
    if isinstance(node, ast.List):
        return [_eval_node(item) for item in node.elts]
    raise ValueError(f"{type(node).__name__} is not allowed")


@command("calc", summary="evaluate arithmetic safely", usage="calc <expression>",
         group="tools",
         detail="Supports + - * / // % **, parentheses, comparisons are not allowed, and the "
                "functions abs round min max sum int float sqrt log log2 log10 exp sin cos tan "
                "asin acos atan atan2 floor ceil trunc degrees radians hypot. Constants: pi e tau. "
                "There is no eval(): the expression is parsed to an AST and only arithmetic nodes run.")
def cmd_calc(shell: "Shell", args: list[str], stdin: str | None) -> int:
    expression = " ".join(args) if args else (stdin or "").strip()
    if not expression:
        shell.fail("usage: calc <expression>")
        return 2
    try:
        result = evaluate(expression)
    except ValueError as exc:
        shell.fail(f"calc: {exc}")
        return 1
    shell.write(_format_number(result))
    return 0


@command("hash", summary="hash a file or pipeline input", usage="hash [-a sha256|sha1|md5] [file|-]",
         group="tools", accepts_stdin=True,
         detail="Streams in 128 KiB blocks, so a large file costs memory in one block. With no "
                "file and no pipeline, prints usage instead of blocking on stdin.")
def cmd_hash(shell: "Shell", args: list[str], stdin: str | None) -> int:
    algo = "sha256"
    path: str | None = None
    index = 0
    while index < len(args):
        item = args[index]
        if item in ("-a", "--algo"):
            index += 1
            if index >= len(args):
                shell.fail("hash: -a needs a name")
                return 2
            algo = args[index].lower()
        elif item in ("-h", "--help"):
            shell.write("usage: hash [-a sha256|sha1|md5] [file|-]")
            return 0
        elif path is None:
            path = item
        else:
            shell.fail("hash: one file at a time")
            return 2
        index += 1
    if algo not in ("sha256", "sha1", "md5", "sha512"):
        shell.fail(f"hash: unsupported algorithm {algo!r}")
        return 2
    if path is None and stdin is not None:
        data = stdin.encode("utf-8")
    elif path is None:
        shell.fail("usage: hash [-a ALGO] <file>  (or pipe text into it)")
        return 2
    else:
        digest = hashlib.new(algo)
        try:
            with open(os.path.expanduser(path), "rb") as handle:
                for block in iter(lambda: handle.read(131072), b""):
                    digest.update(block)
        except OSError as exc:
            shell.fail(f"hash: {path}: {exc.strerror or exc}")
            return 1
        shell.write(f"{digest.hexdigest()}  {path}")
        return 0
    digest = hashlib.new(algo)
    digest.update(data)
    shell.write(f"{digest.hexdigest()}  -")
    return 0


@command("dump", summary="hex dump a file or pipeline input", usage="dump [file|-]",
         group="tools", accepts_stdin=True,
         detail="Eight bytes per line on narrow terminals, sixteen otherwise, with an ASCII gutter "
                "that never lies about the bytes. Offsets are hexadecimal.")
def cmd_dump(shell: "Shell", args: list[str], stdin: str | None) -> int:
    path = args[0] if args else None
    if path is None and stdin is None:
        shell.fail("usage: dump <file>  (or pipe bytes into it)")
        return 2
    data = _read_bytes(shell, path)
    if data is None:
        return 1
    width = 16 if shell.cols >= 80 else 8 if shell.cols >= 50 else 4
    for offset in range(0, len(data), width):
        block = data[offset:offset + width]
        hexpart = " ".join(f"{byte:02x}" for byte in block)
        hexpart = hexpart.ljust(width * 3 - 1)
        printable = "".join(chr(byte) if 32 <= byte < 127 else "." for byte in block)
        shell.write(f"{offset:08x}  {hexpart}  |{printable}|")
    if not data:
        shell.write("(empty)")
    shell.write(f"{len(data)} bytes")
    return 0


@command("banner", summary="draw text in the boot font", usage="banner [text ...]",
         group="tools",
         detail="Uses the same 5x7 bitmap font as the splash frames, so what you see here is the "
                "font the PNGs use. Refuses text wider than the window instead of wrapping art.")
def cmd_banner(shell: "Shell", args: list[str], stdin: str | None) -> int:
    from ..boot.font import glyph

    text = " ".join(args) if args else "STITCHRIP"
    needed = len(text) * 7 - 2
    if needed > shell.cols:
        shell.fail(f"banner: {len(text)} characters need {needed} columns, terminal has {shell.cols}")
        return 1
    rows = [""] * 7
    for ch in text:
        pattern = glyph(ch)
        for index, line in enumerate(pattern):
            rows[index] += "".join(shell.block if pixel == "#" else " " for pixel in line) + "  "
    for row in rows:
        shell.write(shell.paint("accent", row.rstrip()))
    return 0


@command("page", summary="page text that is taller than the window",
         usage="page [file]", group="tools", accepts_stdin=True,
         detail="Reads a file or pipeline input. In a terminal it pauses every screenful: "
                "space, enter or n continues, q quits. When output is captured it behaves like cat, "
                "which is what a pipe wants.")
def cmd_page(shell: "Shell", args: list[str], stdin: str | None) -> int:
    if args:
        data = _read_bytes(shell, args[0])
        if data is None:
            return 1
        text = data.decode("utf-8", "replace")
    elif stdin is not None:
        text = stdin
    else:
        shell.fail("usage: page <file>  (or pipe text into it)")
        return 2
    shell.page(text, source=args[0] if args else "(pipeline)")
    return 0


# ------------------------------------------------------------------- generated
def reference_data() -> list[dict[str, Any]]:
    return [
        {"name": item.name, "usage": item.usage, "summary": item.summary,
         "group": item.group, "aliases": list(item.aliases), "detail": item.detail,
         "stdin": item.accepts_stdin}
        for item in sorted(COMMANDS.values(), key=lambda c: c.name)
    ]


def command_reference() -> str:
    """Markdown, generated from the registry; `shell --commands` prints this."""
    lines = [f"# {CODENAME} {VERSION} — command reference", "",
             "Generated from the command registry (`python -m stitchreaperos.terminal.shell --commands`).",
             "Editing this file by hand is pointless: it is rewritten from the code.", ""]
    for group, label in GROUPS:
        items = in_group(group)
        if not items:
            continue
        lines += [f"## {group} — {label}", ""]
        for item in items:
            aliases = f" · aliases: `{', '.join(item.aliases)}`" if item.aliases else ""
            stdin = " · reads stdin" if item.accepts_stdin else ""
            lines.append(f"### `{item.name}`")
            lines.append("")
            lines.append(item.summary)
            lines.append("")
            lines.append(f"```\n{item.usage}\n```")
            if item.aliases:
                lines.append(f"Aliases: `{', '.join(item.aliases)}`")
            if stdin:
                lines.append("Reads pipeline input.")
            if item.detail:
                lines.append("")
                lines.append(item.detail)
            lines.append("")
    return "\n".join(lines).rstrip() + "\n"


for _command in COMMANDS.values():
    for _alias in _command.aliases:
        if _alias in COMMANDS or _alias in LOOKUP:
            raise RuntimeError(f"alias {_alias!r} collides")
        LOOKUP[_alias] = _command.name
