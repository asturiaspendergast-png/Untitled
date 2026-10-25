#!/usr/bin/env python3
"""Build qaz_academy/data/academy.json and the math-engine bridge."""

from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "scripts"))

import qaz_common  # noqa: E402
import qaz_languages  # noqa: E402
import qaz_mathematics  # noqa: E402
import qaz_packgen  # noqa: E402
import qaz_programming  # noqa: E402
import qaz_science  # noqa: E402

PACKAGE = ROOT / "qaz_academy"
DATA = PACKAGE / "data"
LESSONS = PACKAGE / "lessons"


def attach_deep_markdown(track: dict) -> list[str]:
    missing: list[str] = []
    for module in track["modules"]:
        for lesson in module["lessons"]:
            path = lesson.get("deep")
            if not path:
                continue
            source = ROOT / path
            if source.exists():
                lesson["deep_markdown"] = source.read_text(encoding="utf-8")
            else:
                missing.append(path)
    return missing


def main() -> int:
    tracks = [
        qaz_languages.build(),
        qaz_programming.build(),
        qaz_mathematics.build(),
        qaz_science.build(),
    ]

    generated = qaz_packgen.ensure_packs(tracks, qaz_common.SOURCES, ROOT)

    missing_deep: list[str] = []
    for track in tracks:
        missing_deep.extend(attach_deep_markdown(track))

    academy = {
        "id": "qaz-academy",
        "title": "QAZ Academy",
        "version": "5.2.0",
        "released": "2026-10-25",
        "description": (
            "The QAZ Academy v5 curriculum: a single auditable catalog spanning Languages, "
            "Programming, Mathematics and Science from early foundations to advanced research. "
            "Built from the QAZ 3.0 charter, the QAZ Academy Drive records, the Notion CI-02/CI-03 "
            "release notes, the visual-dictionary pilot and the local mathematics engine."
        ),
        "levels": qaz_common.LEVELS,
        "policies": {
            "mastery_levels": [
                "M0 Exposure",
                "M1 Recognition",
                "M2 Recall",
                "M3 Understanding",
                "M4 Application",
                "M5 Transfer",
                "M6 Analysis",
                "M7 Synthesis",
                "M8 Creation",
                "M9 Research",
                "M10 Teaching",
                "M11 Innovation",
            ],
            "lesson_standard": [
                "Identity and prerequisite check",
                "What the learner will be able to do",
                "Why the capability matters",
                "How the system works",
                "Worked example",
                "Terminology and reference sheet",
                "Guided laboratory",
                "Assignment",
                "Acceptance test",
                "Troubleshooting",
                "Mentor log",
                "Bibliography",
                "Archive and next dependency",
            ],
            "evidence_policy": (
                "A score is not mastery. Mastery claims require a task, a product, a verification "
                "test and a short defence. AI-generated content may be a candidate, never evidence "
                "of the learner's own capability."
            ),
            "ai_policy": (
                "QAZ is an AI mentor; it discloses that it is an AI when asked. It does not use "
                "romantic or flirtatious framing in deployed learner interactions. It does not "
                "invent sources, execute destructive commands, or treat a model's confidence as proof."
            ),
            "image_policy": (
                "Language-art blocks are editable learner placeholders. No image generation is "
                "required for the language curriculum; learners may draw, annotate or replace them."
            ),
            "audio_policy": (
                "Audio is deliberately out of scope for v5. Pronunciation records are text and "
                "source-checked candidates only; native-speaker review remains pending."
            ),
            "review_policy": (
                "Every lesson is a reviewed candidate until a subject specialist checks the claims, "
                "runs the examples in the declared runtime and pilots the assessment with learners."
            ),
        },
        "tracks": tracks,
        "sources": qaz_common.SOURCES,
        "records": qaz_common.RECORDS,
        "language_art": qaz_common.LANGUAGE_ART,
    }

    DATA.mkdir(parents=True, exist_ok=True)
    catalog_path = DATA / "academy.json"
    catalog_path.write_text(
        json.dumps(academy, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
    )

    # Build the math-engine bridge from engine and workbook tags. Every
    # mathematics lesson must name at least one target; the workbook catalog is
    # the authority for subject names.
    workbook_path = ROOT / "math_engine" / "src" / "workbook_catalog.json"
    workbook = json.loads(workbook_path.read_text(encoding="utf-8"))
    workbook_subjects = {item["name"] for item in workbook["subjects"]}
    bridge = []
    for module in tracks[2]["modules"]:
        for lesson in module["lessons"]:
            engines = [tag.split(":", 1)[1] for tag in lesson.get("tags", []) if tag.startswith("engine:")]
            subjects = [tag.split(":", 1)[1] for tag in lesson.get("tags", []) if tag.startswith("workbook:")]
            unknown = [subject for subject in subjects if subject not in workbook_subjects]
            if unknown:
                raise ValueError(f"{lesson['id']} names unknown workbook subjects: {unknown}")
            if not engines and not subjects:
                raise ValueError(f"{lesson['id']} has no placement skill or workbook subject")
            bridge.append(
                {
                    "lesson": lesson["id"],
                    "title": lesson["title"],
                    "level": module["level"],
                    "engine_skills": engines,
                    "workbook_subjects": subjects,
                }
            )
    bridge_path = ROOT / "math_engine" / "src" / "qaz_math_bridge.json"
    bridge_path.parent.mkdir(parents=True, exist_ok=True)
    bridge_path.write_text(
        json.dumps(
            {
                "version": "5.2.0",
                "source": "qaz_academy/data/academy.json",
                "engine": "math_engine/src/placement.js",
                "workbook": "math_engine/src/workbook_catalog.json",
                "note": "Every mathematics lesson maps to at least one placement skill or workbook subject; workbook subjects are generated problem sets, not placement scores.",
                "mappings": bridge,
            },
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )

    modules = sum(len(track["modules"]) for track in tracks)
    lessons = sum(len(module["lessons"]) for track in tracks for module in track["modules"])
    minutes = sum(
        lesson["minutes"] for track in tracks for module in track["modules"] for lesson in module["lessons"]
    )
    print(f"wrote {catalog_path.relative_to(ROOT)}")
    print(f"tracks={len(tracks)} modules={modules} lessons={lessons} hours={minutes / 60:.1f}")
    print(f"math bridge mappings={len(bridge)} -> {bridge_path.relative_to(ROOT)}")
    if missing_deep:
        print("MISSING deep lesson files:")
        for path in missing_deep:
            print("  -", path)
        return 1
    print(f"generated lesson packs={generated}")
    print(f"deep lesson packs embedded={sum(1 for track in tracks for module in track['modules'] for lesson in module['lessons'] if lesson.get('deep_markdown'))}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
