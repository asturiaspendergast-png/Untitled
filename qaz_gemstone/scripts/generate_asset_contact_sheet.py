#!/usr/bin/env python3
"""Generates a deterministic drawable & launcher icon inventory contact sheet parsed from app/build.gradle.kts."""

from pathlib import Path
import hashlib
import html
import os
import re

ROOT = Path(__file__).resolve().parent.parent
APP_GRADLE = ROOT / "app" / "build.gradle.kts"
RES_DIR = ROOT / "app" / "src" / "main" / "res"
OUT_HTML = ROOT / "docs" / "ASSET_CONTACT_SHEET.html"

IMAGE_EXTS = {".png", ".webp", ".jpg", ".jpeg", ".xml"}


def read_gradle_version():
    txt = APP_GRADLE.read_text(encoding="utf-8")
    vc_match = re.search(r"^\s*versionCode\s*=\s*(\d+)", txt, re.M)
    vn_match = re.search(r'^\s*versionName\s*=\s*"([^"]+)"', txt, re.M)
    vc = vc_match.group(1) if vc_match else "?"
    vn = vn_match.group(1) if vn_match else "?"
    return vn, vc


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(8192), b""):
            h.update(chunk)
    return h.hexdigest()


def collect_assets():
    rows = []
    for folder in sorted(RES_DIR.glob("drawable*")) + sorted(RES_DIR.glob("mipmap*")):
        if not folder.is_dir():
            continue
        for asset in sorted(folder.iterdir()):
            if asset.is_file() and asset.suffix.lower() in IMAGE_EXTS:
                rel = asset.relative_to(ROOT).as_posix()
                rows.append({
                    "dir": folder.name,
                    "name": asset.name,
                    "rel": rel,
                    "bytes": asset.stat().st_size,
                    "sha256": sha256_file(asset),
                })
    return rows


def collect_source_counts():
    app_src = ROOT / "app" / "src"
    counts = {
        "Main Kotlin sources (.kt)": len(list((app_src / "main").rglob("*.kt"))),
        "Native C++ / CMake files": len(list((app_src / "main" / "cpp").rglob("*"))) if (app_src / "main" / "cpp").is_dir() else 0,
        "Bundled app assets": len([p for p in (app_src / "main" / "assets").rglob("*") if p.is_file()]) if (app_src / "main" / "assets").is_dir() else 0,
        "Unit & Robolectric test suites": len(list((app_src / "test").rglob("*.kt"))) if (app_src / "test").is_dir() else 0,
        "Instrumented tests": len(list((app_src / "androidTest").rglob("*.kt"))) if (app_src / "androidTest").is_dir() else 0,
        "Documentation files (docs/)": len([p for p in (ROOT / "docs").rglob("*") if p.is_file()]) if (ROOT / "docs").is_dir() else 0,
        "Automation scripts (scripts/)": len([p for p in (ROOT / "scripts").rglob("*") if p.is_file()]) if (ROOT / "scripts").is_dir() else 0,
    }
    return counts


def main():
    version_name, version_code = read_gradle_version()
    assets = collect_assets()
    source_counts = collect_source_counts()
    cards = []
    for item in assets:
        is_raster = Path(item["name"]).suffix.lower() in {".png", ".webp", ".jpg", ".jpeg"}
        rel_from_docs = os.path.relpath(ROOT / item["rel"], OUT_HTML.parent).replace("\\", "/")
        preview = (
            f'<img src="{html.escape(rel_from_docs)}" alt="{html.escape(item["name"])}" />'
            if is_raster else '<div class="xml-badge">XML VECTOR / ADAPTIVE</div>'
        )
        cards.append(f"""
        <div class="card">
          <div class="preview">{preview}</div>
          <div class="meta">
            <div class="name">{html.escape(item["name"])}</div>
            <div class="sub">{html.escape(item["dir"])} · {item["bytes"]} B</div>
            <div class="hash">{item["sha256"][:16]}…</div>
          </div>
        </div>""")

    source_rows = "".join(
        f"<tr><td>{html.escape(k)}</td><td class='num'>{v}</td></tr>"
        for k, v in source_counts.items()
    )

    doc = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>QAZ GEMSTONE Source &amp; Asset Contact Sheet (v{html.escape(version_name)})</title>
<style>
  body {{ font-family: system-ui, sans-serif; background: #070B14; color: #E2F1FF; margin: 24px; }}
  h1, h2 {{ color: #2EE8FF; margin-bottom: 6px; }}
  h2 {{ font-size: 16px; margin-top: 28px; }}
  p {{ color: #9DB4D0; margin-top: 0; }}
  .grid {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(190px, 1fr)); gap: 14px; margin-top: 18px; }}
  .card {{ background: #0E172A; border: 1px solid #203456; border-radius: 12px; padding: 10px; }}
  .preview {{ height: 112px; display: flex; align-items: center; justify-content: center; background: #04070E; border-radius: 8px; overflow: hidden; }}
  .preview img {{ max-width: 100%; max-height: 100%; object-fit: contain; }}
  .xml-badge {{ font-size: 11px; color: #FFB648; font-family: monospace; text-align: center; padding: 8px; }}
  .name {{ font-weight: 600; font-size: 13px; margin-top: 8px; word-break: break-all; color: #39E5B6; }}
  .sub {{ font-size: 11px; color: #9DB4D0; margin-top: 2px; }}
  .hash {{ font-size: 11px; font-family: monospace; color: #7CC4FF; margin-top: 2px; }}
  table {{ border-collapse: collapse; margin-top: 10px; background: #0E172A; border: 1px solid #203456; border-radius: 8px; overflow: hidden; }}
  th, td {{ padding: 8px 14px; border-bottom: 1px solid #1C2D4A; text-align: left; font-size: 13px; }}
  th {{ color: #7CC4FF; }}
  td.num {{ font-family: monospace; color: #39E5B6; text-align: right; font-weight: 600; }}
</style>
</head>
<body>
  <h1>QAZ GEMSTONE Source &amp; Asset Contact Sheet</h1>
  <p>Total assets cataloged: {len(assets)} (drawables + mipmaps, v{html.escape(version_name)} / versionCode {html.escape(version_code)})</p>
  <h2>Live Workspace Source Breakdown</h2>
  <table>
    <thead><tr><th>Area</th><th>Count</th></tr></thead>
    <tbody>{source_rows}</tbody>
  </table>
  <h2>Bundled Drawables &amp; Launcher Icons ({len(assets)})</h2>
  <div class="grid">{''.join(cards)}</div>
</body>
</html>
"""
    OUT_HTML.write_text(doc, encoding="utf-8")
    print(f"Generated {OUT_HTML.relative_to(ROOT)} with {len(assets)} assets (v{version_name} / vc{version_code}).")


if __name__ == "__main__":
    main()
