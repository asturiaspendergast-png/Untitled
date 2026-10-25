"""Generate the human-readable QAZ Academy catalog documents."""

from __future__ import annotations

from pathlib import Path
from typing import Any

from .model import Academy, Track

DEFAULT_DOCS = Path(__file__).resolve().parent / "docs" / "catalog"


def _table(headers: list[str], rows: list[list[Any]]) -> str:
    def clean(value: Any) -> str:
        return str(value).replace("|", "\\|").replace("\n", " ")

    lines = ["| " + " | ".join(headers) + " |", "|" + "|".join(["---"] * len(headers)) + "|"]
    for row in rows:
        lines.append("| " + " | ".join(clean(cell) for cell in row) + " |")
    return "\n".join(lines)


def curriculum(academy: Academy) -> str:
    stats = academy.stats()
    rows = [
        [track.title, len(track.modules), sum(len(m.lessons) for m in track.modules),
         sum(l.minutes for l in track.lessons()), sum(1 for l in track.lessons() if l.deep_markdown)]
        for track in academy.tracks
    ]
    level_rows = []
    for level, name in academy.levels.items():
        modules = [(track, module) for track in academy.tracks for module in track.modules if module.level == level]
        level_rows.append([level, name, len(modules), sum(len(module.lessons) for _, module in modules)])
    return f"""# QAZ Academy {academy.version} — Curriculum Catalog

Released: **{academy.released}**

{academy.description}

## Release totals

- **{stats['tracks']}** tracks
- **{stats['modules']}** modules
- **{stats['lessons']}** lesson specifications
- **{stats['hours']}** learner hours
- **{stats['deep_lessons']}** full QAZ-standard lesson packs
- **{stats['sources']}** source records
- **{stats['records']}** Drive/Notion provenance records
- **{stats['language_art_cards']}** editable language-art cards

## Tracks

{_table(["Track", "Modules", "Lessons", "Minutes", "Full packs"], rows)}

## Levels

{_table(["Level", "Name", "Modules", "Lessons"], level_rows)}

## Progression rule

A lesson may be attempted when all of its prerequisites are satisfied. Every track has a
linear spine for navigation, but the lesson record keeps the actual prerequisite list so a
mentor can assign a lateral entry point without rewriting the catalog. `python -m qaz_academy
show <lesson-id>` prints the transitive prerequisite closure.

## Status vocabulary

- **authored** — the specification, task and evidence are written and internally reviewed.
- **reviewed** — a subject specialist has checked the claims and the example runs in its declared runtime.
- **candidate** — imported or generated material that must not be treated as canonical.

v5 is **authored**, not yet **reviewed** at subject-specialist level. That distinction is
deliberate: the catalog is complete enough to teach from and audit, not certified as flawless.
"""


def track_doc(track: Track, academy: Academy) -> str:
    lines = [
        f"# {track.title} — QAZ Academy {academy.version}",
        "",
        f"**{track.subtitle}**",
        "",
        track.description,
        "",
        f"> {track.scope_note}" if track.scope_note else "",
        "",
        "## Progression",
        "",
    ]
    lines += [f"- {item}" for item in track.progression]
    lines += ["", "## Modules", ""]
    for module in track.modules:
        lines += [
            f"### {module.id} — {module.title}",
            "",
            f"**Level:** {module.level} · **Strand:** {module.strand} · **Status:** {module.status}",
            "",
            f"**Big idea.** {module.big_idea}",
            "",
            "**Outcomes**",
            "",
        ]
        lines += [f"- {outcome}" for outcome in module.outcomes]
        lines += [
            "",
            f"**Laboratory.** {module.lab}",
            "",
            f"**Acceptance task.** {module.assessment}",
            "",
            f"**Sources.** {', '.join(f'`{source}`' for source in module.sources)}",
            "",
            _table(
                ["Lesson", "Title", "Focus", "Task", "Evidence", "Min", "Pack"],
                [
                    [
                        lesson.id,
                        lesson.title,
                        lesson.focus,
                        lesson.task,
                        lesson.evidence,
                        lesson.minutes,
                        "yes" if lesson.deep_markdown else "",
                    ]
                    for lesson in module.lessons
                ],
            ),
            "",
        ]
    return "\n".join(line for line in lines if line is not None)


def sources_doc(academy: Academy) -> str:
    rows = [
        [f"`{source_id}`", source["title"], source["url"], source["licence"], source["use"]]
        for source_id, source in sorted(academy.sources.items())
    ]
    record_rows = [
        [f"`{record['id']}`", record["source"], record["title"], record["locator"], record["use"]]
        for record in academy.records
    ]
    return f"""# QAZ Academy Sources and Records

## Reference bases

These are the free or public sources used to shape the progression. A module citing a source
does **not** mean every sentence in the module has been checked against that source. Claim-level
review is still a gate.

{_table(["ID", "Source", "URL", "Licence / access", "Use"], rows)}

## Drive and Notion provenance

{_table(["ID", "System", "Record", "Locator", "Use"], record_rows)}

## Source policy

1. Prefer primary documentation, open textbooks and public-domain texts.
2. Never invent a citation or a URL.
3. Record the edition or version when a claim depends on one.
4. Treat a dictionary entry as evidence of a form, not proof of pronunciation or native-speaker acceptance.
5. Treat a language-model output as a candidate, never as a source.
"""


def language_art_doc(academy: Academy) -> str:
    lines = [
        "# Language Art Studio — card index",
        "",
        "The image frames are **editable learner placeholders**. No image generation is required;",
        "the learner draws, annotates or replaces the block. Bilingual forms are source-checked",
        "candidates and still require native-speaker review.",
        "",
    ]
    for card in academy.language_art:
        translations = "; ".join(f"{language}: {form}" for language, form in card.get("translations", {}).items())
        lines += [
            f"## {card['id']} — {card['headword']}",
            "",
            f"**Part of speech:** {card.get('part_of_speech', '')}",
            "",
            f"**Definition:** {card.get('definition', '')}",
            "",
            f"**Prompt:** {card.get('prompt', '')}",
            "",
            f"**Art block:** {card.get('art_note', '')}",
            "",
            f"**Candidates:** {translations}",
            "",
            f"**Source / status:** `{card.get('source', '')}` · {card.get('review_status', '')}",
            "",
        ]
    return "\n".join(lines)


def build_docs(academy: Academy, outdir: Path | str | None = None) -> list[Path]:
    destination = Path(outdir) if outdir else DEFAULT_DOCS
    destination.mkdir(parents=True, exist_ok=True)
    written: list[Path] = []

    def write(name: str, body: str) -> None:
        path = destination / name
        path.write_text(body.rstrip() + "\n", encoding="utf-8")
        written.append(path)

    write("CURRICULUM.md", curriculum(academy))
    for track in academy.tracks:
        write(f"{track.id.upper()}.md", track_doc(track, academy))
    write("SOURCES.md", sources_doc(academy))
    write("LANGUAGE_ART.md", language_art_doc(academy))
    return written
