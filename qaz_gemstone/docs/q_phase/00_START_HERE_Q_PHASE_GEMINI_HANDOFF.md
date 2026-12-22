# START HERE — QAZ GEMSTONE Q-PHASE GEMINI HANDOFF

**Package:** QAZ GEMSTONE Q-Phase Evolutionary Master Plan  
**Current human-facing beta label:** `Beta_Version 1.0`  
**Roadmap:** 19 phases, Q0-Q18  
**Research snapshot:** 7 December 2026

## Read these files in this order

1. `01_Q_PHASE_MASTER_ROADMAP.md` — architecture, doctrine, phase descriptions and exit gates.
2. `02_Q_PHASE_NUMBERED_CHECKLIST.md` — 292 individually numbered implementation checkpoints.
3. `03_HISTORICAL_PHASE_MAP_AND_QAZ_DOCTRINE.md` — exact old phase map and how historical work maps forward.
4. `04_PLATFORM_COMPATIBILITY_AND_DISTRIBUTION.md` — why the APK did not install on Windows/Linux/Chrome browser and the real deployment paths.
5. `05_TARGET_REPOSITORY_HIERARCHY_AND_MODULARIZATION.md` — folder structure and oversized-file decomposition plan.
6. `06_FREEBUFF_CODEBUFF_SAFE_WORKFLOW.md` — rules for optional external scripts/code.
7. `08_BIBLIOGRAPHY_AND_SOURCE_REGISTER.md` — official references and exact project files inspected.
8. `07_Q_PHASE_MASTER_ROADMAP_VOLUME_1.pdf` and `09_Q_PHASE_MASTER_ROADMAP_VOLUME_2.pdf` — printable reference volumes.

## Mandatory Gemini instruction

Treat this ZIP as the new active Q-Phase planning package. The existing `docs/old_version_records/` and earlier roadmaps are historical references and must remain unchanged. Import the latest QAZ source repository separately (prefer GitHub import for the full source). Do not rebuild, rename, delete or overwrite historical files.

First run Q0 source/build/version audit. Then perform Q1 historical archaeology and Q2 platform research. Do not start broad modularization, new feature implementation or cross-platform conversion until the relevant phase exit gate passes.

Do not mark tasks complete just because code or UI exists. Use the status ladder and attach evidence. If a function is a placeholder, an empty handler, a TODO or a successful-looking stub, classify it explicitly and repair it or document the intentional no-op.

## Important version safety

The uploaded source snapshot says Beta_Version 1.0 / Android versionCode 21 in its README and canonical properties, but `app/build.gradle.kts` hardcodes versionCode 24 and versionName 24.0. Do not downgrade versionCode or trust either declaration without checking the highest code actually installed/distributed and its signing history. The human-facing beta label and Android versionCode are separate.

## Build and platform truth

The current project is a single-module Android app (`:app`). Platform names in the selector do not equal native Windows/Linux/browser builds. Keep Android intact, extract shared contracts gradually, and create separate native app targets. A browser companion has stricter filesystem/terminal capability limits.

## Code and script disclaimer

Any scripts, patches or ideas from Freebuff/Codebuff, Gemini or another agent are optional suggestions only. Review license, provenance, dependencies, security, platform behavior and tests. Use a separate branch/worktree and inspect the full diff before merging.

## Package-size rule

This ZIP contains exactly 10 files and is intentionally below 100 MB. Each PDF volume is intended to remain below 100 pages for easier review. Google's 100-page limit is not a universal published limit across all Gemini upload products; see the bibliography for distinctions.
