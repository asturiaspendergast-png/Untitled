"""The CI-02 question bank: 67 assessment candidates, none of them reviewed.

The v2.3 pack is superseded as curriculum, so its bank does not enter
``academy.json``. It lives beside the catalog as a sidecar: each item names the
lesson it belongs to — through the authored map in ``catalog/CI02_ID_MAP.csv`` — or
names nothing at all, and it carries the pack's own status.

The loader enforces that status. An item claiming anything other than
``draft_item_needs_review`` is refused, so this file cannot be read as reviewed
material even by accident, and a future review has to change the data rather than
the code.

    from qaz_academy.bank import load_bank
    bank = load_bank()
    bank.summary()                 # 67 items, 59 mapped, 8 unmapped
    bank.for_lesson("PROG-L1-02-02")

Nothing here changes the catalog's lesson or module count: this is a sidecar, not a
curriculum change.
"""

from __future__ import annotations

import json
from dataclasses import dataclass
from pathlib import Path
from typing import Any, Iterator

from .catalog import DATA_ROOT, load_catalog
from .model import CurriculumError

BANK_PATH = DATA_ROOT / "ci02_bank.json"
SCHEMA_VERSION = 1
DRAFT_STATUS = "draft_item_needs_review"
BASES = ("direct", "related", "none")


class BankError(CurriculumError):
    """Raised when the bank disagrees with the catalog or with its own contract."""


@dataclass(frozen=True)
class BankItem:
    ci02_id: str
    topic: str
    subcategory: str
    lesson_id: str | None
    basis: str
    question: str
    answer: str
    practice: str
    misconception_probe: str
    status: str

    @property
    def mapped(self) -> bool:
        return self.lesson_id is not None


@dataclass(frozen=True)
class Bank:
    schema: int
    source: str
    items: tuple[BankItem, ...]

    def __len__(self) -> int:
        return len(self.items)

    def __iter__(self) -> Iterator[BankItem]:
        return iter(self.items)

    @property
    def mapped(self) -> tuple[BankItem, ...]:
        return tuple(item for item in self.items if item.mapped)

    @property
    def unmapped(self) -> tuple[BankItem, ...]:
        return tuple(item for item in self.items if not item.mapped)

    def by_lesson(self) -> dict[str, list[BankItem]]:
        grouped: dict[str, list[BankItem]] = {}
        for item in self.items:
            if item.lesson_id is None:
                continue
            grouped.setdefault(item.lesson_id, []).append(item)
        return grouped

    def for_lesson(self, lesson_id: str) -> tuple[BankItem, ...]:
        return tuple(self.by_lesson().get(lesson_id, ()))

    def summary(self) -> dict[str, int]:
        counts = {
            "items": len(self.items),
            "mapped": len(self.mapped),
            "unmapped": len(self.unmapped),
            "lessons": len(self.by_lesson()),
        }
        for basis in BASES:
            counts[basis] = sum(1 for item in self.items if item.basis == basis)
        return counts


def _require(raw: dict[str, Any], field: str, where: str) -> str:
    value = raw.get(field)
    if not isinstance(value, str) or not value.strip():
        raise BankError(f"{where}: {field} must be a non-empty string")
    return value


def _item(raw: dict[str, Any], index: int, known: dict[str, Any]) -> BankItem:
    where = f"item {index}"
    ci02_id = _require(raw, "ci02_id", where)
    where = ci02_id

    status = _require(raw, "status", where)
    if status != DRAFT_STATUS:
        raise BankError(f"{where}: status {status!r} — only {DRAFT_STATUS!r} may be carried")

    basis = _require(raw, "basis", where)
    if basis not in BASES:
        raise BankError(f"{where}: basis {basis!r} is not one of {BASES}")

    lesson_id = raw.get("lesson_id")
    if basis == "none":
        if lesson_id:
            raise BankError(f"{where}: basis 'none' carries lesson {lesson_id!r}")
    else:
        if not lesson_id:
            raise BankError(f"{where}: basis {basis!r} carries no lesson")
        if lesson_id not in known:
            raise BankError(f"{where}: unknown lesson {lesson_id!r}")

    return BankItem(
        ci02_id=ci02_id,
        topic=_require(raw, "topic", where),
        subcategory=_require(raw, "subcategory", where),
        lesson_id=lesson_id,
        basis=basis,
        question=_require(raw, "question", where),
        answer=_require(raw, "answer", where),
        practice=_require(raw, "practice", where),
        misconception_probe=_require(raw, "misconception_probe", where),
        status=status,
    )


def load_bank(path: Path | None = None, *, catalog: Any | None = None) -> Bank:
    """Load and validate the bank; refuse anything the catalog cannot accept."""
    location = Path(path) if path is not None else BANK_PATH
    if not location.is_file():
        raise BankError(f"no bank at {location}")
    payload = json.loads(location.read_text(encoding="utf-8"))

    schema = payload.get("schema")
    if schema != SCHEMA_VERSION:
        raise BankError(f"schema {schema!r}, expected {SCHEMA_VERSION}")

    raw_items = payload.get("items")
    if not isinstance(raw_items, list) or not raw_items:
        raise BankError("items must be a non-empty list")
    if payload.get("count") != len(raw_items):
        raise BankError(f"count says {payload.get('count')!r}, file holds {len(raw_items)} items")

    academy = catalog if catalog is not None else load_catalog()
    known = academy.lesson_map()

    items: list[BankItem] = []
    seen: set[str] = set()
    for index, raw in enumerate(raw_items):
        if not isinstance(raw, dict):
            raise BankError(f"item {index} is not an object")
        item = _item(raw, index, known)
        if item.ci02_id in seen:
            raise BankError(f"{item.ci02_id}: duplicate id")
        seen.add(item.ci02_id)
        items.append(item)

    return Bank(schema=schema, source=str(payload.get("source", "")), items=tuple(items))
