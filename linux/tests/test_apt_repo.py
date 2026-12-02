from __future__ import annotations

import gzip
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import apt_repo  # noqa: E402


def make_deb(root: Path, version: str = "0.1.0") -> Path:
    package = root / "fixture"
    control = package / "DEBIAN" / "control"
    control.parent.mkdir(parents=True)
    control.write_text(
        "Package: stitchreaperos-repo-fixture\n"
        f"Version: {version}\n"
        "Section: misc\n"
        "Priority: optional\n"
        "Architecture: all\n"
        "Maintainer: StitchReaperOS <noreply@stitchreaperos.invalid>\n"
        "Installed-Size: 1\n"
        "Description: Repository fixture package\n"
        " Used only by the local apt repository tests.\n",
        encoding="utf-8",
    )
    payload = package / "usr" / "share" / "stitchreaperos-repo-fixture"
    payload.parent.mkdir(parents=True)
    payload.write_text("fixture\n", encoding="utf-8")
    deb = root / f"stitchreaperos-repo-fixture_{version}_all.deb"
    result = subprocess.run(
        [
            "dpkg-deb",
            "--root-owner-group",
            "-Zxz",
            "--build",
            str(package),
            str(deb),
        ],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise RuntimeError(result.stderr or result.stdout)
    return deb


@unittest.skipUnless(
    shutil.which("dpkg-deb") and shutil.which("gpg") and shutil.which("apt-get"),
    "apt repository checks need dpkg-deb, gpg and apt-get",
)
class AptRepoTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.temp = Path(self.temporary.name)
        self.deb = make_deb(self.temp)
        self.repo = self.temp / "repo"

    def build(self, **kwargs):
        return apt_repo.build_repo([self.deb], self.repo, **kwargs)

    def test_builds_signed_package_and_release_metadata(self) -> None:
        result = self.build()
        self.assertTrue((self.repo / "Packages").is_file())
        self.assertTrue((self.repo / "Packages.gz").is_file())
        self.assertTrue((self.repo / "Release").is_file())
        self.assertTrue((self.repo / "Release.gpg").is_file())
        self.assertTrue((self.repo / "stitchreaperos-archive-keyring.gpg").is_file())
        self.assertIn("Package: stitchreaperos-repo-fixture", (self.repo / "Packages").read_text())
        self.assertIn("SHA256:", (self.repo / "Release").read_text())
        self.assertGreater(int(result["packages"]), 0)
        self.assertTrue(result["signature"])

        verified = subprocess.run(
            [
                "gpgv",
                "--keyring",
                str(self.repo / "stitchreaperos-archive-keyring.gpg"),
                str(self.repo / "Release.gpg"),
                str(self.repo / "Release"),
            ],
            capture_output=True,
            text=True,
        )
        self.assertEqual(verified.returncode, 0, verified.stderr)

    def test_apt_update_accepts_the_signed_repository(self) -> None:
        self.build()
        result = apt_repo.apt_update(self.repo, self.repo / "key.gpg")
        combined = result.stdout + result.stderr
        self.assertEqual(result.returncode, 0, combined)
        self.assertIn("Reading package lists", result.stdout)
        self.assertNotIn("not signed", combined.lower())

    def test_apt_update_rejects_unsigned_metadata(self) -> None:
        self.build()
        result = apt_repo.apt_update(self.repo)
        combined = (result.stdout + result.stderr).lower()
        self.assertNotEqual(result.returncode, 0, result.stdout)
        self.assertIn("not signed", combined)

    def test_tampered_packages_fail_release_verification(self) -> None:
        self.build()
        for name in ("Packages", "Packages.gz"):
            path = self.repo / name
            if name.endswith(".gz"):
                body = gzip.decompress(path.read_bytes()) + b"\nPackage: injected\n"
                path.write_bytes(gzip.compress(body, mtime=0))
            else:
                path.write_text(path.read_text() + "\nPackage: injected\n", encoding="utf-8")
        result = apt_repo.apt_update(self.repo, self.repo / "key.gpg")
        combined = (result.stdout + result.stderr).lower()
        self.assertNotEqual(result.returncode, 0, result.stdout)
        self.assertTrue(
            "hash sum mismatch" in combined
            or "not signed" in combined
            or "does not match" in combined
            or "unexpected size" in combined,
            combined,
        )

    def test_bad_input_and_empty_repository_are_rejected(self) -> None:
        with self.assertRaises(apt_repo.AptRepoError):
            apt_repo.build_repo([], self.repo)
        text = self.temp / "not-a-deb.txt"
        text.write_text("x", encoding="utf-8")
        with self.assertRaises(apt_repo.AptRepoError):
            apt_repo.build_repo([text], self.repo)

    def test_repository_key_is_public_only(self) -> None:
        self.build()
        names = {path.name for path in self.repo.rglob("*")}
        self.assertIn("key.gpg", names)
        self.assertNotIn("private-keys-v1.d", names)
        self.assertNotIn("secring.gpg", names)
        self.assertFalse(any("private" in name.lower() for name in names))


if __name__ == "__main__":
    unittest.main()
