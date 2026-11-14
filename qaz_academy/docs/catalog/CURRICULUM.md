# QAZ Academy 5.2.0 — Curriculum Catalog

Released: **2026-10-25**

The QAZ Academy v5 curriculum: a single auditable catalog spanning Languages, Programming, Mathematics and Science from early foundations to advanced research. Built from the QAZ 3.0 charter, the QAZ Academy Drive records, the Notion CI-02/CI-03 release notes, the visual-dictionary pilot and the local mathematics engine.

## Release totals

- **4** tracks
- **121** modules
- **374** lesson specifications
- **373.2** learner hours
- **374** full QAZ-standard lesson packs
- **47** source records
- **16** Drive/Notion provenance records
- **36** editable language-art cards

## Tracks

| Track | Modules | Lessons | Minutes | Full packs |
|---|---|---|---|---|
| Languages | 28 | 84 | 4310 | 84 |
| Programming | 31 | 101 | 6185 | 101 |
| Mathematics | 29 | 87 | 5245 | 87 |
| Science | 33 | 102 | 6655 | 102 |

## Levels

| Level | Name | Modules | Lessons |
|---|---|---|---|
| L0 | Early Foundations (ages 5–8) | 16 | 48 |
| L1 | Upper Elementary (ages 8–11) | 17 | 55 |
| L2 | Middle School (ages 11–14) | 17 | 52 |
| L3 | High School (ages 14–18) | 18 | 54 |
| L4 | Undergraduate | 22 | 72 |
| L5 | Advanced & Research | 31 | 93 |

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
