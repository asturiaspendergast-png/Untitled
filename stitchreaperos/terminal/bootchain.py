"""The staged boot chain: /etc/stitch/*.stitch in firmware-to-shell order.

The splash advertises five stages. This module makes that advertisement real
without turning boot into a second shell: each stage is an ordinary ``.stitch``
file executed through ``Shell.source`` with strict line failures, so the same
parser, expansion, arguments and status rules apply everywhere.

A boot file is recognised by its stem:

    firmware.stitch
    01-firmware.stitch
    02-kernel.stitch
    03-vfs.stitch
    04-session.stitch
    05-shell.stitch

A numeric prefix is optional; stage order is what decides execution order, not
the filename's alphabetical position. Files that do not name a stage are
reported as ignored rather than run by accident.
"""
from __future__ import annotations

import os
import re
from dataclasses import dataclass
from pathlib import Path
from typing import TYPE_CHECKING

if TYPE_CHECKING:  # pragma: no cover - typing only
    from .shell import Shell

#: Ordered stage names and their displayed labels.
STAGES: tuple[tuple[str, str], ...] = (
    ("firmware", "FIRMWARE"),
    ("kernel", "KERNEL"),
    ("vfs", "VFS"),
    ("session", "SESSION"),
    ("shell", "SHELL"),
)
LABELS = dict(STAGES)
_ORDER = {name: index for index, (name, _label) in enumerate(STAGES)}
_STAGE_FILE = re.compile(
    r"^(?:\d+[-_. ]*)?(firmware|kernel|vfs|session|shell)(?:[-_. ].*)?$",
    re.IGNORECASE,
)
DEFAULT_DIRECTORY = Path("/etc/stitch")


@dataclass(frozen=True)
class BootEntry:
    """One recognised stage file."""

    stage: str
    label: str
    path: Path


@dataclass(frozen=True)
class BootResult:
    """The outcome of one stage."""

    entry: BootEntry
    status: int


@dataclass(frozen=True)
class BootPlan:
    """What the chain would run, and what it deliberately will not."""

    directory: Path
    exists: bool
    entries: tuple[BootEntry, ...]
    ignored: tuple[Path, ...]

    @property
    def empty(self) -> bool:
        return not self.entries


@dataclass(frozen=True)
class BootRun:
    """Results for the stages that actually ran."""

    plan: BootPlan
    results: tuple[BootResult, ...]
    status: int

    @property
    def ok(self) -> bool:
        return self.status == 0

    @property
    def completed(self) -> int:
        return len(self.results)


def boot_directory() -> Path:
    """The configured chain directory, defaulting to /etc/stitch."""
    return Path(os.environ.get("STITCHRIP_BOOT_DIR", str(DEFAULT_DIRECTORY))).expanduser()


def stage_for(path: Path) -> str | None:
    match = _STAGE_FILE.match(path.stem)
    return match.group(1).lower() if match else None


def discover(directory: Path | str | None = None) -> BootPlan:
    """Find stage files without executing anything.

    Recognised files are sorted by stage order, then by name within a stage.
    Non-stage ``.stitch`` files are returned in ``ignored`` so ``boot --list``
    can explain them instead of silently dropping them.
    """
    root = Path(directory).expanduser() if directory is not None else boot_directory()
    if not root.is_dir():
        return BootPlan(root, False, (), ())
    entries: list[BootEntry] = []
    ignored: list[Path] = []
    for path in sorted(root.glob("*.stitch"), key=lambda item: item.name.lower()):
        stage = stage_for(path)
        if stage is None:
            ignored.append(path)
            continue
        entries.append(BootEntry(stage, LABELS[stage], path))
    entries.sort(key=lambda item: (_ORDER[item.stage], item.path.name.lower()))
    return BootPlan(root, True, tuple(entries), tuple(ignored))


def run_boot_chain(shell: "Shell", directory: Path | str | None = None, *,
                   strict: bool = True, report: bool = True) -> BootRun:
    """Run a discovered chain through the shell.

    Each file receives its lowercase stage name as ``$1``. A failing stage
    stops the chain in strict mode; the failure status is returned, and the
    remaining stage files are not executed.
    """
    plan = discover(directory)
    if not plan.exists:
        return BootRun(plan, (), 0)
    results: list[BootResult] = []
    status = 0
    if report and plan.entries:
        shell.write(shell.paint("accent", f"boot chain {plan.directory}"))
    for index, entry in enumerate(plan.entries, start=1):
        if report:
            shell.write(f"{shell.paint('dim', f'{index}/{len(plan.entries)}')} "
                        f"{entry.label}  {entry.path.name}")
        status = shell.source(str(entry.path), strict=strict, args=[entry.stage])
        results.append(BootResult(entry, status))
        if report and status:
            shell.fail(f"{entry.label} failed with status {status}")
        if status and strict:
            break
    if report and plan.ignored:
        shell.write(shell.paint("dim", "ignored: " + ", ".join(path.name for path in plan.ignored)))
    return BootRun(plan, tuple(results), status)


def describe(plan: BootPlan) -> list[str]:
    """Human-readable rows for ``boot --list``."""
    rows: list[str] = []
    if not plan.exists:
        rows.append(f"{plan.directory}: not present")
        return rows
    if not plan.entries:
        rows.append(f"{plan.directory}: no *.stitch stage files")
    for index, entry in enumerate(plan.entries, start=1):
        rows.append(f"{index}  {entry.label:<9} {entry.path.name}")
    for path in plan.ignored:
        rows.append(f"-  {'ignored':<9} {path.name} (not a stage name)")
    return rows
