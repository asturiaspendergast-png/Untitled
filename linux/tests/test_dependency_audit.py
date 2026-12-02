from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import dependency_audit  # noqa: E402
import payload_deb  # noqa: E402
import stage as stager  # noqa: E402

COMMON_LISTS = LINUX / "config" / "common" / "package-lists"


def fixture_deb(path: Path, depends: str) -> Path:
    """Build a minimal package with the named Depends field."""
    root = path.parent / f"{path.stem}-root"
    control = root / "DEBIAN" / "control"
    control.parent.mkdir(parents=True)
    control.write_text(
        "Package: audit-fixture\n"
        "Version: 1.0\n"
        "Section: misc\n"
        "Priority: optional\n"
        "Architecture: all\n"
        f"Depends: {depends}\n"
        "Maintainer: StitchReaperOS <noreply@stitchreaperos.invalid>\n"
        "Description: dependency-audit fixture\n",
        encoding="utf-8",
    )
    result = subprocess.run(
        ["dpkg-deb", "--root-owner-group", "--build", str(root), str(path)],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise AssertionError(result.stderr or result.stdout)
    return path


class DependencyAuditTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.temp = Path(self.temporary.name)

    def audit(self, deb: Path) -> subprocess.CompletedProcess:
        return subprocess.run(
            [
                sys.executable,
                str(SCRIPTS / "dependency_audit.py"),
                "--deb",
                str(deb),
                "--package-lists",
                str(COMMON_LISTS),
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )

    def test_payload_dependencies_resolve_in_the_shared_base(self) -> None:
        stage = stager.stage("gnome", build_root=self.temp / "stage")
        deb = payload_deb.build(stage_root=stage, output=self.temp / "payload.deb")
        result = self.audit(deb)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("Depends: python3 (>= 3.11)", result.stdout)
        self.assertIn("ok: python3 (>= 3.11) -> python3", result.stdout)
        self.assertIn("dependency audit: ok", result.stdout)

    def test_package_outside_the_shared_base_fails(self) -> None:
        deb = fixture_deb(self.temp / "outside.deb", "tomcat9 (>= 10)")
        result = self.audit(deb)
        self.assertEqual(result.returncode, 1)
        self.assertIn("tomcat9 (>= 10)", result.stderr)
        self.assertIn("no package in the shared base", result.stderr)

    def test_edition_only_package_is_rejected(self) -> None:
        # gnome-shell is in the GNOME edition list, not the shared common lists.
        deb = fixture_deb(self.temp / "edition-only.deb", "gnome-shell")
        result = self.audit(deb)
        self.assertEqual(result.returncode, 1)
        self.assertIn("gnome-shell", result.stderr)

    def test_alternatives_and_qualifiers_parse(self) -> None:
        groups = dependency_audit.parse_depends(
            "missing | python3 (>= 3.11), libc6:amd64 [amd64]"
        )
        self.assertEqual(
            [group.alternatives for group in groups],
            [("missing", "python3"), ("libc6",)],
        )
        base = dependency_audit.base_packages(COMMON_LISTS)
        self.assertIn("python3", base)
        self.assertNotIn("gnome-shell", base)
        self.assertNotIn("tomcat9", base)


if __name__ == "__main__":
    unittest.main()
