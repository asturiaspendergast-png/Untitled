"""One runtime for the store, the apps, the terminal and both personas."""
from __future__ import annotations

from pathlib import Path
from typing import Any

from .academy_app import AcademyApp, AcademyAppError
from .math_app import MathApp, MathAppError
from .paths import Workspace, app_version, default_state_dir, find_workspace
from .personas import PersonaHub, PersonaError
from .rpg import RootlessSword
from .store import Store
from .terminal import Terminal, command_specs


class QazRuntime:
    """Holds every subsystem the server and the CLI expose."""

    def __init__(
        self,
        workspace: Workspace | None = None,
        state_dir: Path | str | None = None,
        rpg_seed: int | None = None,
        student: str = "operator",
    ) -> None:
        self.workspace = workspace or find_workspace()
        self.state_dir = Path(state_dir) if state_dir else default_state_dir()
        self.state_dir.mkdir(parents=True, exist_ok=True)
        self.personas = PersonaHub(self.workspace, self.state_dir, student=student)
        self.academy = AcademyApp(self.workspace)
        self.math = MathApp(self.workspace)
        self.rpg = RootlessSword(seed=rpg_seed, state_dir=self.state_dir)
        self.store = Store(self)
        self.terminal = Terminal(self)

    @property
    def version(self) -> str:
        return app_version()

    def terminal_commands(self) -> list[dict[str, Any]]:
        return command_specs()

    def snapshot(self) -> dict[str, Any]:
        """The one state payload both layouts and the terminal read."""
        academy: dict[str, Any]
        try:
            academy = self.academy.summary()
        except AcademyAppError as error:
            academy = {"error": str(error)}
        math_payload: dict[str, Any]
        try:
            math_payload = {"summary": self.math.summary(), "subjects": self.math.subjects()}
        except MathAppError as error:
            math_payload = {"error": str(error), "subjects": []}
        personas: dict[str, Any]
        try:
            personas = self.personas.status()
        except PersonaError as error:
            personas = {"error": str(error)}
        return {
            "store": self.store.catalog(),
            "version": self.version,
            "academy": academy,
            "math": math_payload,
            "personas": personas,
            "rpg": self.rpg.state(),
            "terminal_commands": self.terminal_commands(),
            "sources": {
                "workspace": str(self.workspace.root),
                "academy_version": academy.get("version"),
                "math_version": math_payload.get("summary", {}).get("version"),
            },
        }
