#!/usr/bin/env python3
"""Build a signed local Debian repository for the StitchReaperOS payload (OS-T-017).

The repository is a flat ``file:`` archive containing the payload ``.deb``,
``Packages``/``Packages.gz``, ``Release``, a detached ``Release.gpg`` and the
binary public key. A test key can be generated in an isolated GnuPG home; a
release key can be supplied with ``--gpg-home`` and ``--key``. The private key
is never written into the repository output.

The checker and tests use an isolated apt state/cache directory and
``APT::Sandbox::User`` to run ``apt-get update`` without root. This proves the
signed metadata and source line; it does not install the package or change the
host.

    make apt-repo
    python3 scripts/apt_repo.py --output dist/apt-repo
"""

from __future__ import annotations

import argparse
import email.utils
import gzip
import hashlib
import os
import shutil
import subprocess
import sys
import tempfile
from datetime import datetime, timezone
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
DIST = LINUX / "dist"
TEST_KEY_UID = "StitchReaperOS Local Test <test@stitchreaperos.invalid>"


class AptRepoError(RuntimeError):
    """The repository could not be built or signed."""


def _command(name: str) -> str:
    path = shutil.which(name)
    if not path:
        raise AptRepoError(f"{name} not found; install it")
    return path


def _field(deb: Path, name: str) -> str:
    result = subprocess.run(
        ["dpkg-deb", "--field", str(deb), name],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise AptRepoError(result.stderr.strip() or f"cannot read {name} from {deb}")
    return result.stdout.strip()


def _packages_stanza(deb: Path) -> str:
    size = deb.stat().st_size
    digest = hashlib.sha256(deb.read_bytes()).hexdigest()
    description = _field(deb, "Description")
    fields = (
        ("Package", _field(deb, "Package")),
        ("Version", _field(deb, "Version")),
        ("Architecture", _field(deb, "Architecture")),
        ("Maintainer", _field(deb, "Maintainer")),
        ("Installed-Size", _field(deb, "Installed-Size")),
        ("Depends", _field(deb, "Depends")),
        ("Section", _field(deb, "Section")),
        ("Priority", _field(deb, "Priority")),
        ("Filename", f"./{deb.name}"),
        ("Size", str(size)),
        ("SHA256", digest),
    )
    lines = [f"{key}: {value}" for key, value in fields if value]
    lines.extend(f"Description: {line}" for line in description.splitlines())
    return "\n".join(lines) + "\n"


def _gpg(home: Path, *args: str, input_text: str | None = None) -> str:
    result = subprocess.run(
        [
            _command("gpg"),
            "--batch",
            "--yes",
            "--homedir",
            str(home),
            *args,
        ],
        input=input_text,
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise AptRepoError(result.stderr.strip() or "gpg failed")
    return result.stdout


def _test_key(home: Path) -> str:
    """Generate an ephemeral signing key when the caller did not supply one."""
    _gpg(
        home,
        "--passphrase",
        "",
        "--quick-generate-key",
        TEST_KEY_UID,
        "rsa2048",
        "sign",
        "0",
    )
    listing = _gpg(home, "--with-colons", "--list-secret-keys")
    for line in listing.splitlines():
        if line.startswith("sec:"):
            return line.split(":")[4]
    raise AptRepoError("generated test key has no fingerprint")


def _write_release(repo: Path) -> None:
    packages = repo / "Packages"
    compressed = repo / "Packages.gz"
    entries = []
    for path in (packages, compressed):
        entries.append(
            f" {hashlib.sha256(path.read_bytes()).hexdigest()} {path.stat().st_size} {path.name}"
        )
    date = email.utils.format_datetime(datetime.now(timezone.utc), usegmt=True)
    repo.joinpath("Release").write_text(
        "Origin: StitchReaperOS\n"
        "Label: StitchReaperOS\n"
        "Suite: stable\n"
        "Codename: trixie\n"
        f"Date: {date}\n"
        "Architectures: all\n"
        "Components: main\n"
        "Description: StitchReaperOS local payload repository\n"
        "SHA256:\n" + "\n".join(entries) + "\n",
        encoding="utf-8",
    )


def build_repo(
    packages: list[Path],
    output: Path,
    *,
    gpg_home: Path | None = None,
    key: str | None = None,
    sign: bool = True,
) -> dict[str, object]:
    """Build a flat signed repository and return a small report."""
    if not packages:
        raise AptRepoError("no .deb packages supplied")
    for deb in packages:
        if deb.suffix != ".deb" or not deb.is_file():
            raise AptRepoError(f"not a .deb file: {deb}")

    output = output.resolve()
    if output.exists():
        shutil.rmtree(output)
    output.mkdir(parents=True)

    temporary: tempfile.TemporaryDirectory[str] | None = None
    if gpg_home is None:
        temporary = tempfile.TemporaryDirectory(prefix="stitch-gpg-")
        gpg_home = Path(temporary.name)
        os.chmod(gpg_home, 0o700)
    gpg_home = gpg_home.resolve()
    gpg_home.mkdir(parents=True, exist_ok=True)
    os.chmod(gpg_home, 0o700)

    try:
        for deb in packages:
            shutil.copy2(deb, output / deb.name)

        stanzas = [_packages_stanza(deb) for deb in packages]
        packages_text = "\n".join(stanzas)
        (output / "Packages").write_text(packages_text, encoding="utf-8")
        (output / "Packages.gz").write_bytes(gzip.compress(packages_text.encode(), mtime=0))
        _write_release(output)

        report: dict[str, object] = {
            "path": str(output),
            "packages": len(packages),
            "signature": False,
            "key": None,
        }
        if sign:
            fingerprint = key or _test_key(gpg_home)
            _gpg(
                gpg_home,
                "--armor",
                "--detach-sign",
                "--output",
                str(output / "Release.gpg"),
                str(output / "Release"),
            )
            public_key = subprocess.run(
                ["gpg", "--batch", "--homedir", str(gpg_home), "--export", fingerprint],
                capture_output=True,
            )
            if public_key.returncode != 0:
                raise AptRepoError(public_key.stderr.decode("utf-8", "replace").strip())
            if not public_key.stdout:
                raise AptRepoError("could not export the signing public key")
            (output / "stitchreaperos-archive-keyring.gpg").write_bytes(public_key.stdout)
            (output / "key.gpg").write_bytes(public_key.stdout)
            report["signature"] = True
            report["key"] = fingerprint
        return report
    finally:
        if temporary is not None:
            temporary.cleanup()


def _isolated_apt_env(root: Path) -> dict[str, str]:
    for relative in (
        "state/lists/partial",
        "cache/archives/partial",
        "etc/sources.list.d",
        "etc/trusted.gpg.d",
    ):
        (root / relative).mkdir(parents=True, exist_ok=True)
    return {
        "Dir::State::lists": str(root / "state/lists"),
        "Dir::State::status": str(root / "status"),
        "Dir::Cache": str(root / "cache"),
        "Dir::Cache::archives": str(root / "cache/archives"),
        "Dir::Etc::sourcelist": str(root / "etc/sources.list"),
        "Dir::Etc::sourceparts": "-",
        "Dir::Etc::trusted": str(root / "etc/trusted.gpg"),
        "Dir::Etc::trustedparts": str(root / "etc/trusted.gpg.d"),
        "APT::Sandbox::User": str(os.getuid()),
        "Debug::NoLocking": "1",
        "Acquire::AllowInsecureRepositories": "false",
    }


def apt_update(repo: Path, key: Path | None = None) -> subprocess.CompletedProcess[str]:
    """Run an isolated non-root apt-get update against ``repo``."""
    apt = _command("apt-get")
    root = Path(tempfile.mkdtemp(prefix="stitch-apt-"))
    try:
        env = _isolated_apt_env(root)
        source = f"deb [signed-by={key}] file:{repo} ./\n" if key else f"deb file:{repo} ./\n"
        (root / "etc/sources.list").write_text(source, encoding="utf-8")
        command = [apt]
        for name, value in env.items():
            command.extend(["-o", f"{name}={value}"])
        command.append("update")
        return subprocess.run(command, capture_output=True, text=True, timeout=60)
    finally:
        shutil.rmtree(root, ignore_errors=True)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Build a signed local payload repository.")
    parser.add_argument("--output", type=Path, default=DIST / "apt-repo")
    parser.add_argument("--package", action="append", type=Path, default=[])
    parser.add_argument("--gpg-home", type=Path)
    parser.add_argument("--key")
    parser.add_argument("--no-sign", action="store_true")
    args = parser.parse_args(argv)
    packages = args.package or sorted(DIST.glob("*.deb"))
    try:
        result = build_repo(
            packages,
            args.output,
            gpg_home=args.gpg_home,
            key=args.key,
            sign=not args.no_sign,
        )
    except (AptRepoError, OSError) as error:
        print(f"apt repo: {error}", file=sys.stderr)
        return 1
    print(
        "apt repo: ok "
        f"({result['packages']} package(s); signed={'yes' if result['signature'] else 'no'}; "
        f"{result['path']})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
