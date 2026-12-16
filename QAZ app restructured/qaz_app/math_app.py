"""Math Generator as an inside app of QAZ Store.

The app reads the real ``math_engine`` workbook catalog and runs the real
``src/generator_v3.js`` templates through a small sandboxed Node harness. It
never injects user text into JavaScript: subject names are matched against
the catalog first, and difficulty and count are validated.
"""
from __future__ import annotations

import json
import shutil
import subprocess
from pathlib import Path
from typing import Any

from .paths import Workspace

MAX_COUNT = 20

NODE_HARNESS = r"""
const fs = require('fs');
const file = process.argv[1];
const subject = process.argv[2];
const difficulty = process.argv[3];
const count = Number(process.argv[4]);
const seedArg = process.argv[5];
if (seedArg !== '') {
  let state = (Number(seedArg) >>> 0) || 1;
  Math.random = function () {
    state = (1664525 * state + 1013904223) >>> 0;
    return state / 4294967296;
  };
}
const js = fs.readFileSync(file, 'utf8');
const start = js.indexOf('function ri(');
const end = js.indexOf('const subjSel');
if (start < 0 || end < 0) { console.error('generator markers not found'); process.exit(2); }
const sandbox = {};
const code = js.slice(start, end) + '\n;exports.SUBJECTS = SUBJECTS;';
new Function('exports', code)(sandbox);
const info = sandbox.SUBJECTS[subject];
if (!info || !info.templates) { console.error('subject has no generator'); process.exit(3); }
const diffs = difficulty === 'mixed' ? ['easy', 'medium', 'hard'] : [difficulty];
const problems = [];
for (let i = 0; i < count; i++) {
  const level = diffs[Math.floor(Math.random() * diffs.length)];
  const pool = info.templates[level];
  if (!pool || !pool.length) { console.error('no templates for ' + level); process.exit(4); }
  const picked = pool[Math.floor(Math.random() * pool.length)]();
  problems.push({
    expr: String(picked.expr),
    steps: (picked.steps || []).map(String),
    answer: picked.answer,
    difficulty: level
  });
}
process.stdout.write(JSON.stringify({ subject, difficulty, problems }));
"""


class MathAppError(RuntimeError):
    """The workbook generator could not answer."""


class MathApp:
    """Thin adapter over the real ``math_engine`` catalog and generator."""

    def __init__(self, workspace: Workspace) -> None:
        self.workspace = workspace
        self.root: Path = workspace.math_engine
        self._catalog: dict[str, Any] | None = None

    def _catalog_path(self) -> Path:
        return self.root / "src" / "workbook_catalog.json"

    def catalog(self) -> dict[str, Any]:
        if self._catalog is None:
            try:
                data = json.loads(self._catalog_path().read_text(encoding="utf-8"))
            except (OSError, ValueError) as error:
                raise MathAppError(f"cannot read the workbook catalog: {error}") from error
            if not isinstance(data, dict):
                raise MathAppError("the workbook catalog is not an object")
            self._catalog = data
        return self._catalog

    def subjects(self) -> list[str]:
        return [str(entry.get("name", "")) for entry in self.catalog().get("subjects", []) if entry.get("name")]

    def summary(self) -> dict[str, Any]:
        catalog = self.catalog()
        subjects = catalog.get("subjects", [])
        templates = 0
        generated = 0
        for entry in subjects:
            counts = entry.get("templates") or {}
            templates += sum(int(value or 0) for value in counts.values())
            if entry.get("templates"):
                generated += 1
        generator = self.root / "src" / "generator_v3.js"
        return {
            "version": catalog.get("version", "unknown"),
            "page": catalog.get("page"),
            "subject_count": len(subjects),
            "generated_subjects": generated,
            "template_count": templates,
            "node_available": shutil.which("node") is not None,
            "generator_present": generator.is_file(),
        }

    def _match_subject(self, subject: str) -> str:
        wanted = str(subject or "").strip()
        if not wanted:
            raise MathAppError("give a subject; use 'math list' to see the names")
        names = self.subjects()
        exact = next((name for name in names if name == wanted), None)
        if exact:
            return exact
        folded = wanted.casefold()
        match = next((name for name in names if name.casefold() == folded), None)
        if match:
            return match
        partial = [name for name in names if folded in name.casefold()]
        if len(partial) == 1:
            return partial[0]
        if len(partial) > 1:
            raise MathAppError(f"subject {subject!r} is ambiguous: {', '.join(partial[:5])}")
        raise MathAppError(f"unknown subject {subject!r}; use 'math list'")

    def generate(
        self,
        subject: str,
        difficulty: str = "easy",
        count: int = 3,
        seed: int | None = None,
    ) -> dict[str, Any]:
        match = self._match_subject(subject)
        diff = str(difficulty or "easy").strip().casefold()
        if diff not in ("easy", "medium", "hard", "mixed"):
            raise MathAppError("difficulty must be easy, medium, hard or mixed")
        try:
            amount = max(1, min(int(count), MAX_COUNT))
        except (TypeError, ValueError) as error:
            raise MathAppError(f"count must be a number from 1 to {MAX_COUNT}") from error
        node = shutil.which("node")
        if not node:
            raise MathAppError("node is not installed; the workbook generator cannot run")
        generator = self.root / "src" / "generator_v3.js"
        if not generator.is_file():
            raise MathAppError(f"generator not found at {generator}")
        try:
            seed_value = "" if seed is None else str(int(seed))
        except (TypeError, ValueError) as error:
            raise MathAppError("seed must be an integer") from error
        args = [node, "-e", NODE_HARNESS, str(generator), match, diff, str(amount), seed_value]
        try:
            done = subprocess.run(
                args,
                capture_output=True,
                text=True,
                timeout=30,
                cwd=str(self.root),
                check=False,
            )
        except (OSError, subprocess.SubprocessError) as error:
            raise MathAppError(f"generator could not run: {error}") from error
        if done.returncode != 0:
            detail = (done.stderr or "").strip() or f"exit code {done.returncode}"
            raise MathAppError(f"generator failed: {detail}")
        try:
            data = json.loads(done.stdout)
        except ValueError as error:
            raise MathAppError(f"generator returned invalid JSON: {error}") from error
        data["requested"] = {"subject": match, "difficulty": diff, "count": amount, "seed": seed}
        return data
