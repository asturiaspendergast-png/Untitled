"""Wire the real QAZ and Vera Bishop persona packages into one hub.

QAZ and Vera share the terminal surface but never share a memory scope. The
hub imports the real ``qaz_persona`` package (QazSession, ScopePolicy) and the
real ``vera_bishop`` package (Front router and tools, build/tick loop, root
identity). Nothing here re-implements a persona brain.
"""
from __future__ import annotations

import importlib
import json
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Any

from .paths import Workspace, expose_sources, source_version

PERSONA_IDS = ("qaz", "vera")


class PersonaError(RuntimeError):
    """A persona package failed to load or answer."""


@dataclass
class PersonaReply:
    """One persona reply with the evidence it came with."""

    persona: str
    text: str
    data: dict[str, Any]

    def to_dict(self) -> dict[str, Any]:
        return {"persona": self.persona, "text": self.text, "data": self.data}


class PersonaHub:
    """Owns both personas and their separate, scoped memory logs."""

    def __init__(self, workspace: Workspace, state_dir: Path, student: str = "operator") -> None:
        self.workspace = workspace
        self.state_dir = Path(state_dir)
        expose_sources(workspace)
        self.student = student
        self._qaz_module: Any = None
        self._qaz_session: Any = None
        self._scope_policy: Any = None
        self._vera_front: Any = None
        self._vera_agent: Any = None
        self._memory_dir = self.state_dir / "personas"
        self._ensure_memory_dir()

    def _ensure_memory_dir(self) -> None:
        try:
            self._memory_dir.mkdir(parents=True, exist_ok=True)
        except OSError:
            pass

    # ---- loading the real packages --------------------------------------------

    def _qaz(self) -> Any:
        if self._qaz_module is None:
            try:
                self._qaz_module = importlib.import_module("qaz_persona")
            except Exception as error:
                raise PersonaError(f"cannot import qaz_persona: {error}") from error
        return self._qaz_module

    def _policy(self) -> Any:
        if self._scope_policy is None:
            self._scope_policy = self._qaz().ScopePolicy()
        return self._scope_policy

    def qaz_session(self) -> Any:
        if self._qaz_session is None:
            module = self._qaz()
            try:
                self._qaz_session = module.QazSession(student=self.student)
            except Exception as error:
                raise PersonaError(f"cannot open QazSession: {error}") from error
        return self._qaz_session

    def _vera(self) -> tuple[Any, Any]:
        if self._vera_front is None or self._vera_agent is None:
            try:
                front_module = importlib.import_module("vera_bishop.branches.action.front")
                package = importlib.import_module("vera_bishop")
                world_module = importlib.import_module("vera_bishop.sandbox.world")
                home = self._memory_dir / "vera_codex"
                home.mkdir(parents=True, exist_ok=True)
                self._vera_front = front_module.Front()
                self._vera_agent = package.build(str(home), world=world_module.default_world())
            except Exception as error:
                raise PersonaError(f"cannot import vera_bishop: {error}") from error
        return self._vera_front, self._vera_agent

    # ---- scoped memory ---------------------------------------------------------

    def _scope_name(self, persona: str) -> str:
        return self._policy().for_persona(persona).scope

    def _scope_file(self, persona: str) -> Path:
        scope = self._scope_name(persona)
        self._policy().assert_write(persona, scope)
        return self._memory_dir / f"{scope}_memory.jsonl"

    def remember(self, persona: str, kind: str, text: str, data: dict[str, Any] | None = None) -> None:
        scope = self._scope_name(persona)
        record = {
            "scope": scope,
            "persona": persona,
            "kind": kind,
            "text": text[:2000],
            "time": int(time.time()),
            "data": data or {},
        }
        self._ensure_memory_dir()
        try:
            with self._scope_file(persona).open("a", encoding="utf-8") as handle:
                handle.write(json.dumps(record, ensure_ascii=False) + "\n")
        except OSError:
            pass

    def memory_records(self, persona: str, limit: int = 20) -> list[dict[str, Any]]:
        scope = self._scope_name(persona)
        self._policy().assert_read(persona, scope)
        path = self._memory_dir / f"{scope}_memory.jsonl"
        try:
            lines = path.read_text(encoding="utf-8").splitlines()
        except OSError:
            return []
        records: list[dict[str, Any]] = []
        for line in lines[-limit:]:
            try:
                records.append(json.loads(line))
            except ValueError:
                continue
        return records

    # ---- QAZ AI ----------------------------------------------------------------

    def ask_qaz(self, message: str) -> PersonaReply:
        text = message.strip()
        if not text:
            raise PersonaError("say something to QAZ")
        session = self.qaz_session()
        try:
            turn = session.say(text)
        except Exception as error:
            raise PersonaError(f"QAZ session failed: {error}") from error
        data = {
            "move": getattr(turn.move, "value", str(turn.move)),
            "reason": getattr(turn, "reason", None),
            "allowed": bool(getattr(turn, "allowed", True)),
            "requires_roe": bool(getattr(turn, "requires_roe", False)),
            "citation": getattr(turn, "citation", None),
            "scope": self._scope_name("qaz"),
            "status": session.status(),
        }
        reply_text = str(getattr(turn, "text", ""))
        self.remember("qaz", "turn", reply_text, data)
        return PersonaReply("qaz", reply_text, data)

    def qaz_status(self) -> dict[str, Any]:
        module = self._qaz()
        session = self.qaz_session()
        return {
            "name": "QAZ",
            "version": getattr(module, "__version__", "unknown"),
            "scope": self._scope_name("qaz"),
            "student": self.student,
            "state": session.status(),
            "opening": session.opening(),
        }

    # ---- Vera Bishop AI --------------------------------------------------------

    def vera_identity(self) -> dict[str, Any]:
        try:
            identity_module = importlib.import_module("vera_bishop.root.identity")
            identity = identity_module.IDENTITY
            return {
                "name": identity.name,
                "alias": identity.alias,
                "voice": identity.voice,
                "pronouns": identity.pronouns,
                "role": identity.role,
                "values": list(identity.values),
                "self_description": identity.self_description(),
            }
        except Exception as error:
            raise PersonaError(f"cannot read Vera identity: {error}") from error

    def ask_vera(self, message: str) -> PersonaReply:
        text = message.strip()
        if not text:
            raise PersonaError("say something to Vera Bishop")
        front, _agent = self._vera()
        try:
            outcome = front.handle(text)
            decision = front.router.decisions[-1]
        except Exception as error:
            raise PersonaError(f"Vera front failed: {error}") from error
        verification = getattr(outcome.provenance.verification, "value", str(outcome.provenance.verification))
        status = getattr(outcome.status, "value", str(outcome.status))
        if outcome.ok:
            reply_text = outcome.detail
        else:
            reply_text = f"[{status}] {outcome.detail}"
        data = {
            "ok": bool(outcome.ok),
            "status": status,
            "route": getattr(decision.route, "value", str(decision.route)),
            "rule": decision.rule,
            "reason": decision.reason,
            "confidence": decision.confidence,
            "verification": verification,
            "method": outcome.provenance.method,
            "detail": outcome.provenance.detail,
            "citations": list(outcome.provenance.citations),
            "scope": self._scope_name("vera"),
        }
        self.remember("vera", "answer" if outcome.ok else "unavailable", reply_text, data)
        return PersonaReply("vera", reply_text, data)

    def vera_tick(self, ticks: int = 1) -> dict[str, Any]:
        try:
            count = max(1, min(int(ticks), 20))
        except (TypeError, ValueError) as error:
            raise PersonaError("ticks must be a number from 1 to 20") from error
        _front, agent = self._vera()
        reports: list[dict[str, Any]] = []
        for _ in range(count):
            try:
                report = agent.tick()
            except Exception as error:
                raise PersonaError(f"Vera tick failed: {error}") from error
            reports.append(
                {
                    "tick": report.tick,
                    "summary": report.summary(),
                    "attention": list(report.attention),
                    "action": report.intent.action.value,
                    "target": report.intent.target,
                    "reason": report.intent.reason,
                    "ok": bool(report.result.ok) if hasattr(report, "result") else True,
                }
            )
        state = agent.state()
        affect = state.get("affect") or {}
        result = {
            "ticks": count,
            "mood": str(agent.personality.mood),
            "reports": reports,
            "affect": {"valence": affect.get("valence"), "energy": affect.get("energy")},
            "body": state.get("body"),
            "memory_count": state.get("memory_count"),
            "scope": self._scope_name("vera"),
        }
        self.remember("vera", "tick", reports[-1]["summary"], {"ticks": count, "mood": result["mood"]})
        return result

    def vera_status(self) -> dict[str, Any]:
        try:
            identity = self.vera_identity()
        except PersonaError:
            identity = {"name": "Vera Bishop"}
        version = source_version(self.workspace.vera_root / "vera_bishop") or source_version(self.workspace.vera_root)
        return {
            "name": "Vera Bishop",
            "version": version or "unknown",
            "scope": self._scope_name("vera"),
            "identity": identity,
            "codex_loaded": self._vera_agent is not None,
        }

    # ---- shared ----------------------------------------------------------------

    def ask(self, persona: str, message: str) -> PersonaReply:
        key = persona.strip().casefold()
        if key in ("qaz", "qaz-ai", "qaz_ai"):
            return self.ask_qaz(message)
        if key in ("vera", "vera-ai", "vera_ai", "vera-bishop", "vera bishop"):
            return self.ask_vera(message)
        raise PersonaError(f"unknown persona {persona!r}; use qaz or vera")

    def status(self) -> dict[str, Any]:
        try:
            qaz: dict[str, Any] = self.qaz_status()
        except PersonaError as error:
            qaz = {"name": "QAZ", "error": str(error)}
        try:
            vera: dict[str, Any] = self.vera_status()
        except PersonaError as error:
            vera = {"name": "Vera Bishop", "error": str(error)}
        policy = self._policy()
        return {
            "qaz": qaz,
            "vera": vera,
            "scopes": {
                "qaz": policy.for_persona("qaz").scope,
                "vera": policy.for_persona("vera").scope,
                "shared_terminal": policy.shares_terminal(),
            },
        }
