"""QAZ Persona — a small standalone QAZ teaching session.

The behaviour lives in ``split_repos/qaz-persona/qaz_persona``. This module
loads that package in place and wraps ``QazSession`` in a small text entry
point: one message, standard input, a short interactive loop, or status.

    python3 -m apps.qaz_persona
    python3 -m apps.qaz_persona "I'm stuck."
    python3 -m apps.qaz_persona --status
    printf 'Are you an AI?\\n' | python3 -m apps.qaz_persona
"""
from __future__ import annotations

import argparse
import importlib
import os
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
PERSONA_ROOT = ROOT / "split_repos" / "qaz-persona"


class PersonaAppError(RuntimeError):
    """The persona package cannot be found or opened."""


def persona_home() -> Path:
    """Find the persona checkout without copying it or pretending it is installed."""
    explicit = os.environ.get("QAZ_PERSONA_HOME")
    candidates = [Path(explicit).expanduser()] if explicit else []
    candidates.append(PERSONA_ROOT)
    for candidate in candidates:
        if (candidate / "qaz_persona" / "__init__.py").is_file():
            return candidate.resolve()
    raise PersonaAppError(
        "the qaz-persona checkout is not present; set QAZ_PERSONA_HOME to it "
        "(expected split_repos/qaz-persona)"
    )


def load_persona() -> Any:
    """Import the existing ``qaz_persona`` package from its checkout."""
    home = persona_home()
    if str(home) not in sys.path:
        sys.path.insert(0, str(home))
    try:
        return importlib.import_module("qaz_persona")
    except Exception as error:
        raise PersonaAppError(f"cannot import qaz_persona from {home}: {error}") from error


def open_session(student: str = "student") -> Any:
    """Return a real ``QazSession`` from the persona package."""
    persona = load_persona()
    return persona.QazSession(student=student)


def format_turn(turn: Any) -> str:
    """Print the tutor's text with its move, citation and refusal state."""
    move = getattr(turn.move, "value", str(turn.move))
    details = [f"move {move}"]
    citation = getattr(turn, "citation", None)
    if citation:
        details.append(f"cite {citation}")
    if not getattr(turn, "allowed", True):
        details.append("refused")
    return f"{turn.text}\n  " + " · ".join(details)


def format_status(session: Any) -> str:
    state = session.status()
    return "\n".join(
        (
            f"scope    {session.scope()}",
            f"student  {state.get('student')}",
            f"turns    {state.get('turns')}",
            f"attempts {state.get('attempts')}",
            f"move     {state.get('last_move') or 'none'}",
            f"lab      {'enabled' if state.get('lab_enabled') else 'disabled (default)'}",
            f"roe      {state.get('roe') or 'none'}",
        )
    )


def _repl(session: Any) -> int:
    print("QAZ Persona · type a message, /status, /help, or quit")
    print(session.opening())
    print()
    while True:
        try:
            line = input("qaz> ")
        except (EOFError, KeyboardInterrupt):
            print()
            return 0
        text = line.strip()
        if not text:
            continue
        command = text.casefold()
        if command in {"quit", "exit", "/quit", "/exit"}:
            return 0
        if command in {"/status", "status"}:
            print(format_status(session))
            continue
        if command in {"/help", "help", "?"}:
            print("Type a message, /status, or quit.")
            continue
        try:
            turn = session.say(text)
        except Exception as error:
            print(f"qaz-persona: {error}", file=sys.stderr)
            continue
        print(format_turn(turn))
        print()


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Open a small standalone QAZ Persona session.")
    parser.add_argument("message", nargs="?", help="one student message; omit for a session")
    parser.add_argument("--student", default="student", help="student name recorded in the session")
    parser.add_argument("--status", action="store_true", help="print session state and exit")
    args = parser.parse_args(argv)

    try:
        session = open_session(args.student)
    except PersonaAppError as error:
        print(f"qaz-persona: {error}", file=sys.stderr)
        return 2

    if args.status:
        print(format_status(session))
        return 0

    message = args.message
    if message is None:
        if sys.stdin.isatty():
            return _repl(session)
        message = sys.stdin.read()
    if not message.strip():
        print("qaz-persona: enter a message or use --status", file=sys.stderr)
        return 2

    try:
        turn = session.say(message.strip())
    except Exception as error:
        print(f"qaz-persona: {error}", file=sys.stderr)
        return 2
    print(format_turn(turn))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
