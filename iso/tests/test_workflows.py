"""Invariants for the CI workflows.

The kiosk ISO build runs repository scripts as root, so a pull request must
never reach that job. The workflows that do run for pull requests must remain
unprivileged, and no workflow may use pull_request_target.

The project has no YAML runtime dependency, so this parses only the top-level
mapping shapes these files use and fails loudly if a file stops using them.
"""

from __future__ import annotations

import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
WORKFLOWS = ROOT / ".github" / "workflows"

PRIVILEGED_WORKFLOW = "kiosk-iso.yml"
PR_ONLY_WORKFLOWS = ("iso-tests.yml", "actionlint.yml", "linux-pr.yml")


def read(name: str) -> str:
    return (WORKFLOWS / name).read_text(encoding="utf-8")


def without_comments(text: str) -> str:
    """Return non-comment, non-blank lines, preserving inline comments."""
    return "\n".join(
        line
        for line in text.splitlines()
        if line.strip() and not line.lstrip().startswith("#")
    )


def top_level_block(text: str, key: str) -> list[str]:
    """Return the indented lines of a block-style top-level ``key:`` mapping."""
    lines = text.splitlines()
    for index, line in enumerate(lines):
        if not line.startswith(f"{key}:"):
            continue
        remainder = line[len(key) + 1 :].strip()
        if remainder:
            raise AssertionError(f"{key}: must be a block mapping, got {remainder!r}")
        block: list[str] = []
        for child in lines[index + 1 :]:
            if not child.strip() or child.lstrip().startswith("#"):
                continue
            if len(child) == len(child.lstrip()):
                break
            block.append(child)
        return block
    raise AssertionError(f"no top-level {key}:")


def mapping_keys(block: list[str]) -> set[str]:
    """Keys at the shallowest indentation of a block mapping."""
    if not block:
        return set()
    base = min(len(line) - len(line.lstrip()) for line in block)
    keys: set[str] = set()
    for line in block:
        if len(line) - len(line.lstrip()) != base:
            continue
        match = re.match(r"([A-Za-z_][A-Za-z0-9_-]*):(?:\s|$)", line.strip())
        if match:
            keys.add(match.group(1))
    return keys


def triggers(text: str) -> set[str]:
    return mapping_keys(top_level_block(text, "on"))


def workflow_names() -> list[str]:
    return sorted(
        {
            path.name
            for pattern in ("*.yml", "*.yaml")
            for path in WORKFLOWS.glob(pattern)
        }
    )


def pull_request_workflows() -> dict[str, set[str]]:
    """Every workflow that runs for pull requests, including future additions."""
    found: dict[str, set[str]] = {}
    for name in workflow_names():
        keys = triggers(read(name))
        if "pull_request" in keys:
            found[name] = keys
    return found


def pull_request_target_violations(name: str, text: str) -> list[str]:
    """Reasons a workflow is not allowed to use pull_request_target."""
    violations: list[str] = []
    if "pull_request_target" in triggers(text):
        violations.append(f"{name}: pull_request_target trigger")
    if "pull_request_target" in without_comments(text):
        violations.append(f"{name}: pull_request_target reference")
    return violations


def permissions(text: str) -> dict[str, str]:
    block = top_level_block(text, "permissions")
    base = min(len(line) - len(line.lstrip()) for line in block)
    values: dict[str, str] = {}
    for line in block:
        if len(line) - len(line.lstrip()) != base:
            continue
        match = re.match(r"([A-Za-z_][A-Za-z0-9_-]*):\s*(\S+)\s*$", line.strip())
        if match:
            values[match.group(1)] = match.group(2)
    return values


class WorkflowInvariantTests(unittest.TestCase):
    def test_privileged_build_never_runs_on_a_pull_request(self) -> None:
        text = read(PRIVILEGED_WORKFLOW)
        body = without_comments(text)
        self.assertNotIn("pull_request", body)
        self.assertIn("workflow_dispatch", triggers(text))
        self.assertIn("push", triggers(text))

    def test_pr_only_workflows_trigger_only_on_pull_request(self) -> None:
        for name in PR_ONLY_WORKFLOWS:
            with self.subTest(workflow=name):
                text = read(name)
                self.assertEqual(triggers(text), {"pull_request"})
                self.assertNotIn("pull_request_target", without_comments(text))

    def test_linux_pr_suite_uses_container_without_host_installs(self) -> None:
        text = read("linux-pr.yml")
        self.assertIn("container:", text)
        self.assertIn("mcr.microsoft.com/playwright/python:", text)
        self.assertIn("python -m unittest discover -s tests -t . -v", text)
        self.assertNotIn("--with-deps", text)
        self.assertNotIn("playwright install", text)

    def test_every_pull_request_workflow_stays_unprivileged(self) -> None:
        found = pull_request_workflows()
        self.assertTrue(
            {"check.yml", "iso-tests.yml", "actionlint.yml"} <= found.keys(),
            found.keys(),
        )
        for name in found:
            with self.subTest(workflow=name):
                text = read(name)
                body = without_comments(text)
                self.assertEqual(permissions(text), {"contents": "read"})
                for forbidden in (
                    "sudo",
                    "apt-get",
                    "secrets.",
                    "self-hosted",
                    "pull_request_target",
                ):
                    self.assertNotIn(forbidden, body)

    def test_no_workflow_uses_pull_request_target(self) -> None:
        for name in workflow_names():
            with self.subTest(workflow=name):
                self.assertEqual(
                    pull_request_target_violations(name, read(name)),
                    [],
                )

    def test_pull_request_target_mutation_is_rejected(self) -> None:
        base = """\
name: mutation
on:
  pull_request:
permissions:
  contents: read
jobs:
  check:
    runs-on: ubuntu-latest
    steps:
      - run: "true"
"""
        mutant = base.replace("  pull_request:", "  pull_request_target:", 1)
        self.assertNotEqual(base, mutant)
        self.assertEqual(triggers(mutant), {"pull_request_target"})
        self.assertEqual(pull_request_target_violations("base.yml", base), [])
        self.assertEqual(
            pull_request_target_violations("mutant.yml", mutant),
            [
                "mutant.yml: pull_request_target trigger",
                "mutant.yml: pull_request_target reference",
            ],
        )


if __name__ == "__main__":
    unittest.main()
