"""Tests for the pinned actionlint bootstrap."""

from __future__ import annotations

import hashlib
import importlib.util
import io
import tarfile
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "scripts" / "install_actionlint.py"

EXPECTED_PLATFORMS = {
    ("linux", "x86_64"): (
        "linux_amd64",
        "023070a287cd8cccd71515fedc843f1985bf96c436b7effaecce67290e7e0757",
    ),
    ("linux", "amd64"): (
        "linux_amd64",
        "023070a287cd8cccd71515fedc843f1985bf96c436b7effaecce67290e7e0757",
    ),
    ("linux", "arm64"): (
        "linux_arm64",
        "401942f9c24ed71e4fe71b76c7d638f66d8633575c4016efd2977ce7c28317d0",
    ),
    ("linux", "aarch64"): (
        "linux_arm64",
        "401942f9c24ed71e4fe71b76c7d638f66d8633575c4016efd2977ce7c28317d0",
    ),
    ("darwin", "x86_64"): (
        "darwin_amd64",
        "28e5de5a05fc558474f638323d736d822fff183d2d492f0aecb2b73cc44584f5",
    ),
    ("darwin", "amd64"): (
        "darwin_amd64",
        "28e5de5a05fc558474f638323d736d822fff183d2d492f0aecb2b73cc44584f5",
    ),
    ("darwin", "arm64"): (
        "darwin_arm64",
        "2693315b9093aeacb4ebd91a993fea54fc215057bf0da2659056b4bc033873db",
    ),
    ("darwin", "aarch64"): (
        "darwin_arm64",
        "2693315b9093aeacb4ebd91a993fea54fc215057bf0da2659056b4bc033873db",
    ),
}


def load_installer():
    spec = importlib.util.spec_from_file_location("install_actionlint_under_test", SCRIPT)
    assert spec is not None and spec.loader is not None
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def write_archive(
    path: Path,
    member: tarfile.TarInfo,
    payload: bytes | None = None,
) -> None:
    member.size = len(payload or b"")
    with tarfile.open(path, "w:gz") as archive:
        archive.addfile(member, io.BytesIO(payload) if payload is not None else None)


INSTALLER = load_installer()


class ActionlintBootstrapTests(unittest.TestCase):
    def test_platform_selection(self) -> None:
        for (system, machine), expected in EXPECTED_PLATFORMS.items():
            with self.subTest(system=system, machine=machine):
                self.assertEqual(
                    INSTALLER.platform_asset(system, machine),
                    expected,
                )

    def test_checksum_mismatch_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            archive = Path(temporary) / "actionlint.tar.gz"
            archive.write_bytes(b"not the pinned release")
            matching = hashlib.sha256(archive.read_bytes()).hexdigest()
            INSTALLER.verify(archive, matching)
            with self.assertRaises(INSTALLER.InstallError) as raised:
                INSTALLER.verify(archive, "0" * 64)
            self.assertIn("checksum mismatch", str(raised.exception))

    def test_unsupported_platform_is_rejected(self) -> None:
        for system, machine in (
            ("win32", "AMD64"),
            ("freebsd", "amd64"),
            ("linux", "riscv64"),
        ):
            with self.subTest(system=system, machine=machine):
                with self.assertRaises(INSTALLER.InstallError) as raised:
                    INSTALLER.platform_asset(system, machine)
                self.assertIn("supported: Linux and macOS", str(raised.exception))

    def test_extract_installs_a_regular_actionlint_member(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            archive = root / "actionlint.tar.gz"
            destination = root / "actionlint"
            payload = b"#!/bin/sh\nexit 0\n"
            member = tarfile.TarInfo("actionlint")
            member.mode = 0o644
            write_archive(archive, member, payload)

            INSTALLER.extract(archive, destination)

            self.assertEqual(destination.read_bytes(), payload)
            self.assertEqual(destination.stat().st_mode & 0o777, 0o755)

    def test_extract_rejects_archives_without_a_regular_actionlint_member(self) -> None:
        cases = (
            ("missing", tarfile.TarInfo("README.md"), b"readme"),
            ("directory", tarfile.TarInfo("actionlint"), None),
            ("symlink", tarfile.TarInfo("actionlint"), None),
        )
        for name, member, payload in cases:
            with self.subTest(case=name):
                if name == "directory":
                    member.type = tarfile.DIRTYPE
                    member.mode = 0o755
                elif name == "symlink":
                    member.type = tarfile.SYMTYPE
                    member.linkname = "README.md"
                with tempfile.TemporaryDirectory() as temporary:
                    root = Path(temporary)
                    archive = root / "actionlint.tar.gz"
                    destination = root / "actionlint"
                    write_archive(archive, member, payload)
                    with self.assertRaises(INSTALLER.InstallError) as raised:
                        INSTALLER.extract(archive, destination)
                    self.assertIn(
                        "does not contain a regular actionlint file",
                        str(raised.exception),
                    )
                    self.assertFalse(destination.exists())


if __name__ == "__main__":
    unittest.main()
