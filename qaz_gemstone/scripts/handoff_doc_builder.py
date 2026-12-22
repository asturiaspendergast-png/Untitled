#!/usr/bin/env python3
"""
CLI Entrypoint for QAZ GEMSTONE Handoff Artifact Generation (Q3.012 Modularized):
  - SOURCE_AUDIT.csv and SOURCE_AUDIT.md
  - BUILD_VERIFICATION_EVIDENCE.md
  - IMPLEMENTATION_PROMPT_HANDOFF.md
  - Valid OOXML DOCX dossier (.docx)
  - Valid PDF 1.4 dossier (.pdf)

Delegates to single-responsibility modules under `scripts/docs/`:
  - `scripts.docs.source_inventory`
  - `scripts.docs.formatters`
  - `scripts.docs.dossier_content`
"""

from __future__ import annotations

import csv
import datetime as dt
from pathlib import Path
import sys

SCRIPT_DIR = Path(__file__).resolve().parent
REPO_ROOT = SCRIPT_DIR.parent
if str(REPO_ROOT) not in sys.path:
    sys.path.insert(0, str(REPO_ROOT))

from scripts.docs.dossier_content import (  # noqa: E402
    build_dossier_lines,
    build_prompt_handoff_markdown,
    build_source_audit_markdown,
    build_verification_evidence_markdown,
)
from scripts.docs.formatters import (  # noqa: E402
    write_minimal_docx,
    write_minimal_pdf,
)
from scripts.docs.source_inventory import (  # noqa: E402
    collect_source_audit,
    compute_tree_fingerprint,
    detect_git_commit,
    parse_gradle_identity,
    sha256_file,
)


def main(argv: list[str] | None = None) -> int:
    args = argv if argv is not None else sys.argv[1:]
    if not args or args[0] in ("-h", "--help"):
        print("Usage: handoff_doc_builder.py [--dry-run] <staging_dir>", file=sys.stderr)
        return 0 if args else 2

    dry_run = "--dry-run" in args
    positional = [a for a in args if a != "--dry-run"]
    if not positional:
        print("Usage: handoff_doc_builder.py [--dry-run] <staging_dir>", file=sys.stderr)
        return 2

    root = REPO_ROOT
    stage = Path(positional[0]).resolve()
    identity = parse_gradle_identity(root / "app" / "build.gradle.kts")
    rows = collect_source_audit(root)
    tree_sha = compute_tree_fingerprint(rows)
    git_rev = detect_git_commit(root)
    utc_now = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    if dry_run:
        print(
            f"[DRY-RUN] Would generate handoff artifacts in {stage} "
            f"({len(rows)} audited files, tree_sha={tree_sha[:16]}...)"
        )
        return 0

    stage.mkdir(parents=True, exist_ok=True)

    # 1. SOURCE_AUDIT.csv
    csv_path = stage / "SOURCE_AUDIT.csv"
    with csv_path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["path", "category", "bytes", "sha256"])
        writer.writeheader()
        writer.writerows(rows)

    # 2. SOURCE_AUDIT.md
    audit_md_lines = build_source_audit_markdown(identity, rows, utc_now, git_rev, tree_sha)
    (stage / "SOURCE_AUDIT.md").write_text("\n".join(audit_md_lines) + "\n", encoding="utf-8")

    # 3. BUILD_VERIFICATION_EVIDENCE.md
    apk_path = root / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"
    if apk_path.is_file():
        apk_line = f"`{apk_path.relative_to(root)}` ({apk_path.stat().st_size} bytes, SHA-256: `{sha256_file(apk_path)}`)"
    else:
        apk_line = "Not present in `app/build/outputs/apk/debug/app-debug.apk` at bundle time (`gradle :app:assembleDebug` generates it)"

    evidence_lines = build_verification_evidence_markdown(identity, utc_now, git_rev, tree_sha, apk_line)
    (stage / "BUILD_VERIFICATION_EVIDENCE.md").write_text("\n".join(evidence_lines) + "\n", encoding="utf-8")

    # 4. IMPLEMENTATION_PROMPT_HANDOFF.md
    brief_path = root / "docs" / "QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md"
    brief_text = brief_path.read_text(encoding="utf-8") if brief_path.is_file() else ""
    prompt_handoff = build_prompt_handoff_markdown(brief_text)
    (stage / "IMPLEMENTATION_PROMPT_HANDOFF.md").write_text("\n".join(prompt_handoff) + "\n", encoding="utf-8")

    # 5. Editable DOCX & Portable PDF Dossiers
    dossier_title = f"QAZ GEMSTONE v{identity['versionName']} (vc{identity['versionCode']}) Release & Handoff Dossier"
    dossier_lines = build_dossier_lines(identity, len(rows), utc_now, git_rev, tree_sha, apk_line)
    write_minimal_docx(stage / "QAZ_GEMSTONE_v17_0_HANDOFF_DOSSIER.docx", dossier_title, dossier_lines)
    write_minimal_pdf(stage / "QAZ_GEMSTONE_v17_0_HANDOFF_DOSSIER.pdf", dossier_title, dossier_lines)

    print(f"Prepared handoff artifacts in {stage} ({len(rows)} audited files, tree_sha={tree_sha[:16]}...)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
