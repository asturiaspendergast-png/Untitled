from __future__ import annotations

import contextlib
import hashlib
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
CONFIG = LINUX / "config"
COMMON = CONFIG / "common"
EDITIONS = CONFIG / "editions"
sys.path.insert(0, str(SCRIPTS))

import build  # noqa: E402
import stage  # noqa: E402

VOLUME_LABELS = {
    "gnome": "STITCHREAPEROS_GNOME",
    "plasma": "STITCHREAPEROS_PLASMA",
    "hyprland": "STITCHREAPEROS_HYPRLAND",
}


def shell_syntax_error(path: Path) -> str:
    first = path.read_text(encoding="utf-8", errors="replace").splitlines()[0]
    shell = "bash" if "bash" in first else "sh"
    result = subprocess.run([shell, "-n", str(path)], capture_output=True, text=True)
    return result.stderr


class IsoRecipeTests(unittest.TestCase):
    def test_build_scripts_and_hooks_parse(self) -> None:
        for path in sorted(SCRIPTS.glob("*.py")):
            compile(path.read_text(encoding="utf-8"), str(path), "exec")

        shell_scripts = [
            SCRIPTS / "bootstrap-build-host.sh",
            CONFIG / "auto" / "config",
        ]
        shell_scripts += sorted((COMMON / "hooks").glob("*.hook.chroot"))
        shell_scripts += sorted(EDITIONS.glob("*/overlay/lib/live/config/*"))
        shell_scripts += sorted((LINUX / "overlay").rglob("*.sh"))
        shell_scripts += sorted((LINUX / "overlay/usr/local/bin").iterdir())
        shell_scripts += [
            LINUX / "overlay/usr/local/lib/stitchreaperos/smoke-install",
            LINUX / "overlay/usr/local/lib/stitchreaperos/smoke-install-ui",
            LINUX / "overlay/usr/share/calamares/helpers/calamares-bootloader-config",
        ]
        for path in shell_scripts:
            self.assertTrue(path.is_file(), path)
            error = shell_syntax_error(path)
            self.assertEqual(error, "", f"{path}: {error}")

    def test_live_build_config_and_package_lists_are_consistent(self) -> None:
        config = (CONFIG / "auto" / "config").read_text(encoding="utf-8")
        for token in (
            "--mode debian",
            "--distribution trixie",
            "--architectures amd64",
            "--binary-images iso-hybrid",
            '--bootloaders "grub-efi grub-pc"',
            "--debian-installer none",
            "--uefi-secure-boot disable",
            '--iso-volume "$ISO_VOLUME"',
        ):
            self.assertIn(token, config)

        common_lists = sorted((COMMON / "package-lists").glob("*.list.chroot"))
        self.assertEqual(len(common_lists), 9)
        groups = json.loads((CONFIG / "package-groups.json").read_text(encoding="utf-8"))
        declared = {group["file"] for group in groups["groups"]}
        self.assertEqual(declared, {path.name for path in common_lists})

        edition_lists = []
        for edition in stage.EDITIONS:
            lists = sorted((EDITIONS / edition / "package-lists").glob("*.list.chroot"))
            self.assertEqual([path.name for path in lists], [f"{edition}.list.chroot"])
            self.assertTrue((EDITIONS / edition / "overlay").is_dir())
            edition_lists.extend(lists)

        inputs = [CONFIG / "auto" / "config", *common_lists, *edition_lists]
        for path in inputs:
            text = path.read_text(encoding="utf-8").lower()
            self.assertNotIn("bookworm", text, path)
            self.assertNotIn("bullseye", text, path)
            self.assertNotIn("13.7", text, path)
            self.assertIsNone(re.search(r"\b(?:sid|testing)\b", text), path)

    def test_build_host_requirements_are_enforced_and_named(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            os_release = root / "os-release"
            debian_version = root / "debian_version"
            os_release.write_text(
                'ID=debian\nVERSION_ID="13"\nVERSION_CODENAME=trixie\n'
                'PRETTY_NAME="Debian GNU/Linux 13 (trixie)"\n',
                encoding="utf-8",
            )
            debian_version.write_text("13.8\n", encoding="utf-8")
            self.assertEqual(build.host_problems(os_release, debian_version, "x86_64"), [])

            debian_version.write_text("13.7\n", encoding="utf-8")
            problems = build.host_problems(os_release, debian_version, "x86_64")
            self.assertTrue(problems)
            self.assertIn("Debian 13.8", problems[0])
            self.assertIn("13.7", problems[0])

            ubuntu = root / "ubuntu-release"
            ubuntu.write_text(
                'ID=ubuntu\nVERSION_ID="24.04"\nVERSION_CODENAME=noble\n'
                'PRETTY_NAME="Ubuntu 24.04.5 LTS"\n',
                encoding="utf-8",
            )
            problems = build.host_problems(ubuntu, debian_version, "x86_64")
            self.assertIn("Debian 13.8", problems[0])
            self.assertIn("Ubuntu 24.04.5 LTS", problems[0])

            debian_version.write_text("13.8\n", encoding="utf-8")
            with mock.patch.object(build.shutil, "which", return_value=None), mock.patch.object(
                build.os, "geteuid", return_value=1000
            ):
                missing = build.missing_prerequisites(
                    os_release=os_release,
                    debian_version=debian_version,
                    machine="x86_64",
                )
            for tool in build.TOOLS:
                self.assertIn(tool, missing)
            self.assertIn("root", missing)
            self.assertFalse([item for item in missing if item.startswith("Debian 13.8")])

            debian_version.write_text("13.7\n", encoding="utf-8")
            with mock.patch.object(build.shutil, "which", return_value=None), mock.patch.object(
                build.os, "geteuid", return_value=1000
            ):
                missing = build.missing_prerequisites(
                    os_release=os_release,
                    debian_version=debian_version,
                    machine="x86_64",
                )
            self.assertTrue([item for item in missing if "Debian 13.8" in item])

        bootstrap = (SCRIPTS / "bootstrap-build-host.sh").read_text(encoding="utf-8")
        self.assertIn("/etc/debian_version", bootstrap)
        self.assertIn("13.8", bootstrap)
        self.assertNotIn("13|13.*", bootstrap)
        for tool in build.TOOLS:
            self.assertIn(tool, bootstrap)

    def test_iso_volume_labels_are_edition_specific(self) -> None:
        config = (CONFIG / "auto" / "config").read_text(encoding="utf-8")
        labels = set(re.findall(r'ISO_VOLUME="(STITCHREAPEROS_[A-Z]+)"', config))
        self.assertEqual(labels, set(VOLUME_LABELS.values()))
        self.assertNotIn('--iso-volume "STITCHREAPEROS"', config)
        for edition, label in VOLUME_LABELS.items():
            self.assertEqual(build.iso_volume(edition), label)
            self.assertIn(f'ISO_VOLUME="{label}"', config)

    def _image_with_sidecar(self, root: Path, edition: str) -> Path:
        image = root / f"stitchreaperos-linux-{edition}-0.1.0-amd64.iso"
        image.write_bytes(b"temporary checksum fixture, not an ISO")
        digest = hashlib.sha256(image.read_bytes()).hexdigest()
        image.with_suffix(image.suffix + ".sha256").write_text(
            f"{digest}  {image.name}\n", encoding="utf-8"
        )
        return image

    def test_verify_names_missing_xorriso(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self._image_with_sidecar(root, "gnome")
            error = io.StringIO()
            with mock.patch.object(build, "DIST", root), mock.patch.object(
                build.shutil, "which", return_value=None
            ), contextlib.redirect_stderr(error):
                code = build.verify("gnome")
            self.assertEqual(code, 1)
            self.assertIn("xorriso", error.getvalue())

    def test_verify_rejects_wrong_edition_volume_label(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self._image_with_sidecar(root, "gnome")
            fake_xorriso = root / "xorriso"
            fake_xorriso.write_text(
                "#!/bin/sh\nprintf 'Volume id: STITCHREAPEROS_PLASMA\\n'\n",
                encoding="utf-8",
            )
            fake_xorriso.chmod(0o755)
            error = io.StringIO()
            with mock.patch.object(build, "DIST", root), mock.patch.dict(
                os.environ,
                {"PATH": f"{root}{os.pathsep}{os.environ.get('PATH', '')}"},
            ), contextlib.redirect_stderr(error):
                code = build.verify("gnome")
            self.assertEqual(code, 1)
            self.assertIn("ISO volume label does not contain STITCHREAPEROS_GNOME", error.getvalue())


if __name__ == "__main__":
    unittest.main()
