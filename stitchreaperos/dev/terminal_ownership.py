"""Terminal-ownership guard (SH-051).

The Python terminal is the only PTY authority in StitchReaperOS. A client may
speak the session protocol, but it must not open its own pseudo-terminal and
become a second shell. This module scans the working tree and reports every
recognised PTY allocation outside ``stitchreaperos/`` with its file and line.

``qaz_gemstone/`` is a separate Android product with its own app-private native
PTY module (SH-051 predates that project joining the repository). It is excluded
from this StitchReaperOS ownership scan; keeping the exclusion at the top-level
product boundary prevents it from masking a second owner inside this estate.

Python files are inspected with :mod:`ast`, so imports, calls and references
are distinguished from comments and strings. C, C++, C#, Kotlin, Swift, Rust,
Go, GDScript, shell and JavaScript/TypeScript sources are checked lexically for
the POSIX allocation primitives and ``node-pty``. Frozen snapshots, imported
corpora and build output are evidence rather than live code and are skipped.

The guard is deliberately static. It cannot see the inside of an opaque native
library loaded at runtime; that limit is recorded in the terminal spec.

    python3 -m stitchreaperos.dev.terminal_ownership
    python3 scripts/check_terminal_ownership.py
"""

from __future__ import annotations

import argparse
import ast
import os
import re
import sys
from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OWNER_PREFIX = "stitchreaperos/"
PRODUCTION_OWNER = "stitchreaperos/terminal/session.py"

#: Separate products in this repository that own their own terminal module.
SEPARATE_PRODUCT_ROOTS = frozenset({"qaz_gemstone"})

#: Directories that hold evidence, imports or generated material, not live code.
SKIP_DIRS = frozenset(
    {
        ".archive-staging",
        ".corpus",
        ".git",
        ".godot",
        ".mypy_cache",
        ".pytest_cache",
        ".ruff_cache",
        ".tools",
        ".tox",
        ".upload",
        ".venv",
        ".nox",
        "__pycache__",
        "archive_extract",
        "artifacts",
        "build",
        "dist",
        "drive_dl",
        "env",
        "intake",
        "logs",
        "node_modules",
        "split_repos",
        "tmp",
        "v0.4.0",
        "v5.2.0",
        "venv",
    }
)

SOURCE_SUFFIXES = frozenset(
    {
        ".bash",
        ".c",
        ".cc",
        ".cpp",
        ".cs",
        ".cxx",
        ".fish",
        ".gd",
        ".go",
        ".h",
        ".hh",
        ".hpp",
        ".hxx",
        ".js",
        ".jsx",
        ".kt",
        ".kts",
        ".m",
        ".mm",
        ".py",
        ".pyw",
        ".rs",
        ".sh",
        ".swift",
        ".ts",
        ".tsx",
        ".zsh",
    }
)

#: ``pty`` module calls that allocate or hand over a terminal.
PTY_CALLS = frozenset(
    {
        "os.forkpty",
        "os.login_tty",
        "os.openpty",
        "os.posix_openpt",
        "pty.fork",
        "pty.openpty",
        "pty.spawn",
        "termios.TIOCSCTTY",
    }
)
OS_ALLOCATORS = frozenset(
    {"forkpty", "login_tty", "openpty", "posix_openpt"}
)

TEXT_ALLOCATOR = re.compile(
    r"(?<![A-Za-z0-9_])(?:forkpty|openpty|posix_openpt|login_tty|TIOCSCTTY|node-pty)"
    r"(?![A-Za-z0-9_])"
)
C_LIKE = frozenset({".c", ".cc", ".cpp", ".cs", ".cxx", ".h", ".hh", ".hpp", ".hxx",
                    ".js", ".jsx", ".kt", ".kts", ".m", ".mm", ".rs", ".swift", ".ts", ".tsx"})
HASH_LIKE = frozenset({".bash", ".fish", ".gd", ".go", ".sh", ".zsh"})


@dataclass(frozen=True)
class Violation:
    """One recognised PTY allocation outside the owner package."""

    path: str
    line: int
    detail: str


@dataclass(frozen=True)
class ScanResult:
    """The complete answer for one root."""

    scanned: int
    owner_files: tuple[str, ...]
    violations: tuple[Violation, ...]

    @property
    def ok(self) -> bool:
        return not self.violations


def _hit(hits: list[tuple[int, str]], line: int, detail: str) -> None:
    item = (line, detail)
    if item not in hits:
        hits.append(item)


class _PythonVisitor(ast.NodeVisitor):
    """Find imports, calls and references without matching comments or strings."""

    def __init__(self) -> None:
        self.hits: list[tuple[int, str]] = []
        self._modules: dict[str, str] = {}
        self._symbols: dict[str, str] = {}

    def visit_Import(self, node: ast.Import) -> None:
        for alias in node.names:
            root = alias.name.split(".", 1)[0]
            if root == "pty":
                _hit(self.hits, node.lineno, "imports pty")
            if root in {"os", "pty"}:
                self._modules[alias.asname or root] = root
        self.generic_visit(node)

    def visit_ImportFrom(self, node: ast.ImportFrom) -> None:
        module = node.module or ""
        if module == "pty" or module.startswith("pty."):
            _hit(self.hits, node.lineno, "imports from pty")
            for alias in node.names:
                if alias.name != "*":
                    self._symbols[alias.asname or alias.name] = f"pty.{alias.name}"
        elif module == "os":
            for alias in node.names:
                if alias.name in OS_ALLOCATORS:
                    self._symbols[alias.asname or alias.name] = f"os.{alias.name}"
        self.generic_visit(node)

    def visit_Name(self, node: ast.Name) -> None:
        if isinstance(node.ctx, ast.Load) and node.id in self._symbols:
            target = self._symbols[node.id]
            if target in PTY_CALLS:
                _hit(self.hits, node.lineno, f"references {target}")
        self.generic_visit(node)

    def visit_Attribute(self, node: ast.Attribute) -> None:
        target = self._qualified(node)
        if target in PTY_CALLS:
            _hit(self.hits, node.lineno, f"references {target}")
        self.generic_visit(node)

    def _qualified(self, node: ast.AST) -> str:
        if isinstance(node, ast.Name):
            return self._symbols.get(node.id, self._modules.get(node.id, node.id))
        if isinstance(node, ast.Attribute):
            base = self._qualified(node.value)
            return f"{base}.{node.attr}" if base else node.attr
        return ""


def _python_hits(text: str, path: str) -> list[tuple[int, str]]:
    try:
        tree = ast.parse(text, filename=path)
    except SyntaxError as error:
        # A file the guard cannot parse cannot prove it is free of PTY code.
        return [(error.lineno or 0, f"cannot parse Python: {error.msg}")]
    visitor = _PythonVisitor()
    visitor.visit(tree)
    return visitor.hits


def _code_only(line: str, suffix: str) -> str:
    """Drop the comment forms of the supported non-Python languages."""
    stripped = line.lstrip()
    if suffix in C_LIKE:
        if stripped.startswith(("//", "/*", "*", "*/")):
            return ""
        line = re.sub(r"/\*.*?\*/", "", line)
        return line.split("//", 1)[0]
    if suffix in HASH_LIKE:
        if stripped.startswith("#"):
            return ""
        return line.split("#", 1)[0]
    return line


def _text_hits(text: str, suffix: str) -> list[tuple[int, str]]:
    hits: list[tuple[int, str]] = []
    for number, line in enumerate(text.splitlines(), 1):
        match = TEXT_ALLOCATOR.search(_code_only(line, suffix))
        if match:
            _hit(hits, number, f"mentions {match.group(0)}")
    return hits


def _is_owner(path: str) -> bool:
    return path.startswith(OWNER_PREFIX)


def scan(root: str | Path = ROOT) -> ScanResult:
    """Scan *root* for PTY allocation outside the terminal package."""
    root = Path(root).resolve()
    scanned = 0
    owner_files: set[str] = set()
    violations: list[Violation] = []

    for dirpath, dirnames, filenames in os.walk(root):
        at_root = Path(dirpath).resolve() == root
        dirnames[:] = sorted(
            name for name in dirnames
            if name not in SKIP_DIRS and not (at_root and name in SEPARATE_PRODUCT_ROOTS)
        )
        for name in sorted(filenames):
            path = Path(dirpath) / name
            suffix = path.suffix.lower()
            if suffix not in SOURCE_SUFFIXES or path.is_symlink():
                continue
            relative = path.relative_to(root).as_posix()
            try:
                text = path.read_text(encoding="utf-8", errors="replace")
            except OSError:
                continue
            scanned += 1
            hits = _python_hits(text, relative) if suffix in {".py", ".pyw"} else _text_hits(text, suffix)
            if not hits:
                continue
            if _is_owner(relative):
                owner_files.add(relative)
            else:
                violations.extend(
                    Violation(relative, line, detail) for line, detail in hits
                )

    return ScanResult(
        scanned=scanned,
        owner_files=tuple(sorted(owner_files)),
        violations=tuple(sorted(violations, key=lambda item: (item.path, item.line, item.detail))),
    )


def format_report(result: ScanResult) -> str:
    """One human-readable line for a pass, or a path-and-line list for a fail."""
    if result.ok:
        owners = ", ".join(result.owner_files) or "none"
        return (
            f"terminal ownership: ok (scanned {result.scanned} source files; "
            f"{len(result.owner_files)} owner file(s): {owners})"
        )
    lines = [
        f"terminal ownership: FAIL ({len(result.violations)} outside {OWNER_PREFIX}; "
        f"scanned {result.scanned} source files)"
    ]
    lines.extend(
        f"  {violation.path}:{violation.line}: {violation.detail}"
        for violation in result.violations
    )
    lines.append(
        "PTY allocation belongs in stitchreaperos/terminal/session.py; "
        "clients use the session protocol instead."
    )
    return "\n".join(lines)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Fail when PTY allocation appears outside stitchreaperos/."
    )
    parser.add_argument(
        "--root",
        type=Path,
        default=ROOT,
        help="tree to scan (default: this repository)",
    )
    args = parser.parse_args(argv)
    result = scan(args.root)
    print(format_report(result))
    return 0 if result.ok else 1


if __name__ == "__main__":
    sys.exit(main())
