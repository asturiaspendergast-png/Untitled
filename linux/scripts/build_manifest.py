#!/usr/bin/env python3
"""Write a manifest that proves two payload builds are identical."""

from __future__ import annotations

import argparse
import hashlib
import json
import tempfile
from pathlib import Path

import payload_deb

LINUX = Path(__file__).resolve().parent.parent
PAYLOAD = Path("opt") / "stitchreaperos"


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def tree_sha256(root: Path) -> str:
    digest = hashlib.sha256()
    for path in sorted(root.rglob("*")):
        if "__pycache__" in path.parts or path.suffix == ".pyc":
            continue
        relative = path.relative_to(root).as_posix()
        digest.update(relative.encode("utf-8") + b"\0")
        if path.is_file():
            digest.update(path.read_bytes())
        digest.update(b"\0")
    return digest.hexdigest()


def manifest(deb: Path, stage_root: Path, edition: str) -> dict:
    payload = stage_root / "config" / "includes.chroot" / PAYLOAD
    if not payload.is_dir():
        raise payload_deb.PayloadDebError(f"stage has no payload at {payload}")
    return {
        "schema": 1,
        "edition": edition,
        "version": payload_deb.version(),
        "package": {
            "name": deb.name,
            "sha256": sha256(deb),
            "size": deb.stat().st_size,
        },
        "payload_sha256": tree_sha256(payload),
    }


def write_manifest(stage_root: Path, output: Path, edition: str = "gnome") -> Path:
    """Build twice, reject non-identical packages, and write the manifest."""
    output = output.resolve()
    with tempfile.TemporaryDirectory(prefix="stitch-manifest-") as temporary:
        first = payload_deb.build(
            edition, stage_root=stage_root, output=Path(temporary) / "first.deb"
        )
        second = payload_deb.build(
            edition, stage_root=stage_root, output=Path(temporary) / "second.deb"
        )
        first_hash = sha256(first)
        second_hash = sha256(second)
        if first_hash != second_hash:
            raise payload_deb.PayloadDebError(
                "two payload builds differ: " + first_hash + " != " + second_hash
            )
        data = manifest(first, stage_root, edition)
        data["reproducible"] = True
        data["second_build_sha256"] = second_hash
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    return output


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Write a reproducible payload build manifest.")
    parser.add_argument("--stage-root", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--edition", default="gnome", choices=("gnome", "plasma", "hyprland"))
    args = parser.parse_args(argv)
    try:
        output = write_manifest(args.stage_root, args.output, args.edition)
    except payload_deb.PayloadDebError as error:
        print(f"build manifest failed: {error}")
        return 1
    print(output)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
