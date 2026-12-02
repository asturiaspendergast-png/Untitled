# QAZ Academy — approved for later migration

**Status:** approved · **Canonical:** [`qaz_academy/`](../../../qaz_academy) · **Version:** 5.4.93 · **Audited:** 2026-11-17

## Approved surface

The catalog, syllabus and 374 full lesson packs; the offline single-file explorer and language-art studio; the CLI, validators and retrieval; the derived four-catalog projection; the assessment/method/domain design stores; and the mathematics workbook bridge.

The application is complete as an authored academy. It is not a claim of proven learning gains, specialist review or native-speaker verification.

## Evidence

- `python3 -m unittest discover -s qaz_academy/tests -t .` — **200 tests pass**.
- `python3 -m qaz_academy validate` — **0 errors, 0 warnings**.
- `python3 -m qaz_academy catalogs` — **374 knowledge, 374 skills, 121 methods, 4 roadmaps; 1,118 typed edges; 0 integrity errors**.
- `python3 -m qaz_academy stats` — **4 tracks, 121 modules, 374 lessons, 373.2 learner hours**.
- `assessments --check`, `methods --check`, `domains --check` — all exit 0; 8 assessment designs, 8 methods, 21 domains / 224 subtopics, 0 errors.
- The QAZ site is a self-contained page with no external web dependency; progress and art cards use browser-local storage.
- `python3 -m compileall -q qaz_academy` — clean.

## Browser evidence (2026-11-17)

A real Chromium session at **1280×720** against the reference host passed the advertised interactions:

- `/qaz-academy` loaded 374 lesson rows.
- Searching `Hear the First Sound` reduced the list from **374 to 1**, with `#resultCount` = `1 lesson` and the matching row first.
- Opening the lesson showed the correct title and an **8,814-character** dialog body; the dialog closed cleanly.
- Checking the first lesson set progress to **1/374** and stored `{"LANG-L0-01-01":true}`; after reload the checkbox and `1/374` progress persisted.
- The Language Art Studio rendered **36 cards**; `ART-001` saved (`Saved`) and exported successfully. The copied artifact [`../../evidence/qaz-language-art.json`](../../evidence/qaz-language-art.json) contains `ART-001` with `"definition": "browser export marker"`.

Raw results: [`../../evidence/browser-results.json`](../../evidence/browser-results.json). At the 2026-11-17 approval the Linux suite was 24 tests (2 skipped here because Playwright is not installed); it is now 127 tests. The staged-host browser route passed previously with the workspace-local Chromium prefix, and the cloud Chromium remains the cross-surface interaction record.

## Content caveats (not application blockers)

- The catalog is **authored, not subject-specialist reviewed**; every lesson remains a review candidate until a specialist checks the claims, runs the examples and pilots the assessment.
- **103 of 224** charter subtopics remain explicit gaps; 121 map to lessons (22 full, 99 partial).
- No native-speaker verification of bilingual forms and no audio.
- The 13-part packs are complete, but some generated packs are explicitly authored candidates rather than reviewed prose.

These are curriculum maturity gates. They do not make the application fail to run, and they are not hidden by the approval.

## Migration slot

This folder is a **slot, not a copy**. The canonical implementation stays at `qaz_academy/`.

When migration is authorized:

1. Copy the package and the offline site by allow-list; do not duplicate the page into `desktop/`.
2. Serve the installed page at `/qaz-academy` through the existing host; keep `academy.json` canonical.
3. Do not copy tests or caches, and do not make the explorer depend on a network.
4. Record the actual staging in [`linux/migration/manifest.json`](../../../linux/migration/manifest.json).

No source was moved during this audit.
