# Applications — audit and migration registry

This tree is the project’s answer to one question: **which applications are complete enough to migrate, and which are still work in progress?**

It is a registry and a set of migration slots. It is **not** a second copy of any application. Canonical source stays where it already lives until a migration is explicitly performed.

**Status, not a plan.** Work is sequenced from
[documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md). “Approved” means the
app’s own gate passed; “shipped” means it runs from an installed OS image — none does yet.

## Approval gate

An application is approved only when all of these are true:

1. It has a runnable entry point (or a documented library/session surface).
2. Its own test suite passes, and its Python/JS/shell sources compile or parse.
3. Its error paths are covered by tests, not merely documented.
4. Its interactive surface is exercised. For a terminal that means a real PTY; for a local web shell it means real browser interactions (drag, focus, touch and the named panels), not only HTTP; for a library it means the public session API.
5. No unresolved blocker remains for the **approved surface**.

Not required for approval: specialist review of authored content, visual polish, OS-image boot proof, device proof, packaging, or a browser screenshot. Those are follow-on gates and are recorded as limits or blockers rather than being hidden.

## Hierarchy

```text
applications/
├── README.md                 this file
├── registry.json             machine-readable status and evidence
├── check.py                  validates the registry and its slots
├── evidence/                 browser results and exported art evidence
├── approved/
│   ├── README.md
│   └── <app>/APP.md          migration slot; no source copy
├── incomplete/
│   ├── README.md
│   └── <app>/APP.md          left behind until its exit criteria pass
└── unstarted/
    └── README.md             design-goal backlog, ordered by priority
```

The validator enforces the shape: an approved entry has no blockers and at least one passing verification; an incomplete entry has at least one named blocker; every entry’s canonical path exists; every `APP.md` sits in the matching tier folder.

## App suites — one project, one app

Every registry app belongs to exactly one suite in [`suites.json`](suites.json).
An app is not a tool inside another app. The OS hosts the apps and stays in
place; it is not split into the QAZ or Vera suites.

| Suite | Individual apps | Libraries | Rule |
|---|---|---|---|
| StitchReaper OS | StitchRIP terminal, Reference desktop, Godot session shell, Linux image, Android host | — | Left in place. The OS is the platform. |
| QAZ | QAZ Book, QAZ Academy, QAZ Persona, QAZ Terminal, QAZ Calculator | Mathematics engine, dictionary pack | Each project is its own app. The terminal and calculator are separate apps, not tools in another app. |
| Vera | Vera Bishop, Vera Panel, Vera Body | — | The core, the panel and the body are separate surfaces with separate evidence. |

The map is checked by `python3 applications/check.py` and
`python3 -m apps check`. It lists, shows and runs the apps:

```bash
python3 -m apps list qaz
python3 -m apps show qaz-book
python3 -m apps run qaz-calculator "2 + 2"
```

## Current classification

| Tier | Application | Canonical source | Evidence | Main limit |
|---|---|---|---|---|
| Approved | StitchRIP | `stitchreaperos/` | 679 tests; real PTY; `--send 'ver'` rendered 0.4.0; static ownership scan | Windows has no PTY path; a foreign over-long prompt is the redraw bound |
| Approved | QAZ Academy | `qaz_academy/` | 200 tests; validate 0 errors; catalogs 0 integrity errors; real Chromium search/progress/art pass | Authored, not specialist-reviewed; 103 of 224 subtopics remain unmapped |
| Approved | Vera Bishop core | `vera_bishop/` | 718 tests, 5 sympy-only skips; rig verifier; mirror 235 identical; mapping 374/374 | Godot shell is approved separately; cloth and GPU-quality review remain visual limits |
| Approved | Reference desktop | `desktop/` | 7 host tests; real Chromium drag/focus/touch + Gem pass | Reference HTML shell, not the Godot session desktop; no PTY/login/persistence |
| Approved | Math engine | `math_engine/` | `npm test`: audits + 11 bridge tests pass | Generator/library, not a standalone server; no visual workbook review |
| Approved | QAZ Persona | `split_repos/qaz-persona/` | 107 tests; app entry-point tests | Text session; separate checkout; no Vera codex or academy track |
| Approved | QAZ Book | `split_repos/qaz-persona/juniper_breeze/` | Reader tests; 27 ordered chapters | Volume Three has four drafted chapters; reader only |
| Approved | QAZ Terminal | `stitchreaperos/` | Profile test and single-owner scan | A launch profile, not a second terminal |
| Approved | QAZ Calculator | `apps/qaz_calculator.py` | Evaluator and CLI tests | Not a CAS; separate parser from Gem |
| Approved | Vera Panel | `stitchreaperos/session/vera_panel.py` | Session panel tests; launch profile | Opt-in; 3D window needs the Godot client |
| Approved | Vera Body | `vera_bishop/` | Rig verifier OK; launch profile | No cloth; no GPU or visual review |
| Approved | Godot session shell | `vera_bishop/limbs/godot_project/` | Rig verifier; 7/7 headless smokes; live 1280×720 boot-to-logout; real PTY clean exit, QAZ/Vera focus, panel 620×650; six-second 3D motion window (13 samples, 17 frames, four captures) and kill switch | Software llvmpipe and synthetic input; no cloth simulation; 13c/13d pillar occlusion; no GPU/audio review |
| Incomplete | Linux OS image | `linux/` | 127 tests, 2 skipped without browser; status healthy on staged payload; deb build/extract/uninstall clean; offline docs bundle verified; minimal-variant proposal and recovery design checked; zip/tar targets ready | No ISO built or booted; no app launched from a Linux session |
| Incomplete | Android host | `android_host/` | Probe contract checks skip cleanly | No JDK/Android SDK/APK; no device or emulator test |
| Incomplete | Dictionary pack | `dictionary_pack/` | Check gate passes: 8 files, 2,196,022 bytes | Five-headword pilot; native-speaker review pending |

**Approved for later migration** is not “migrated”. The approved slots contain status documents only. Do not copy source into `applications/approved/`; the later migration should follow the existing Linux allow-list and update `linux/migration/manifest.json` only when a payload is actually staged.

**UE5 migration note (2026-11-17):** the approved Godot session shell is frozen as **reference, regression evidence and fallback** while a PC-first UE5 front end is evaluated under [`../ue5/`](../ue5/README.md). The approval does not transfer, nothing is deleted, and the UE5 scaffold is source-only until its gates are measured. The Python/QAZ/PTY backend remains canonical.

## Design-goal order

The design goals in [`docs/stitchreaperos/01_VISION.md`](../docs/stitchreaperos/01_VISION.md) put the armor in this order. The backlog follows it rather than file age:

1. **One-command start on a clean Linux machine** — `linux-os` is incomplete; the installer/image is the first armor gate.
2. **Boot → login → desktop → terminal → logout at 1280×720** — the Godot session shell is approved for the interactive shell surface; the Linux image/boot remains incomplete.
3. **The real StitchRIP terminal and the canonical body, with no duplicate implementation** — StitchRIP is approved; the body contract passes without an engine, and the live shell shows the body and terminal together.
4. **Vera visible as a live presence and switchable off** — the Python core, panel contract, live shell interaction and a six-second motion sample are approved; cloth dynamics and GPU-quality review remain follow-on visual limits.
5. **QAZ reachable without reading Vera’s memory** — the QAZ scope and session app are covered by tests and approved.
6. **“What next?” traceable to evidence** — the QAZ catalog/pathway surface is approved; specialist review and learner pilots remain content work.
7. **Export, restore and forget local state** — not started; this is the main missing covenant surface.
8. **Offline operation and honest unknowns** — the approved apps are offline-first; the unstarted items must preserve that.

See [`unstarted/README.md`](unstarted/README.md) for the ordered backlog.

## What was actually checked

On 2026-11-17, in this working tree:

```text
make test                         # 718 Vera + 661 StitchRIP + 200 QAZ + 6 docs, all pass
make desktop-test                 # 7 tests pass
PATH=/tmp/pw-venv/bin:$PATH \
LD_LIBRARY_PATH=.tools/chromium-libs/usr/lib/x86_64-linux-gnu \
FONTCONFIG_PATH=.tools/chromium-libs/etc/fonts \
XDG_DATA_DIRS=.tools/chromium-libs/usr/share:/usr/local/share:/usr/share \
QAZ_BROWSER_REQUIRED=1 make linux-test
                                  # 20 tests pass, 0 skipped; both staged-host QAZ browser tests included
make package-check                # Linux tar/zip/deb READY; Android APK BLOCKED (no JDK)
python3 -m qaz_academy validate   # 0 errors, 0 warnings
python3 -m qaz_academy catalogs   # 374/374/121/4; 1,118 edges; 0 integrity errors
python3 -m qaz_academy stats      # 4 tracks, 121 modules, 374 lessons, 373.2 h
python3 -m qaz_academy assessments --check / methods --check / domains --check
                                  # all 0 errors
python3 -m vera_bishop.tools.verify_godot_rig   # OK; 39 bones, 7 face channels
for name in avatar shell terminal reconnect qaz vera vera3d; do .tools/godot/Godot_v4.3-stable_linux.x86_64 --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_$name.gd; done
                                  # 7/7 OS_SMOKE; all session smokes pass
Xvfb (workspace prefix) + Godot 4.3 capture_visual.gd
                                  # 7 frames at 1280x720; avatar upright
python3 -m vera_bishop.tools.mirror_check       # 235 files identical
python3 -m vera_bishop.tools.catalog_map --check# 374/374 mapped
python3 -m stitchreaperos.terminal --headless --send 'ver'
                                  # StitchRIP 0.4.0 rendered
python3 -m compileall ...         # clean for all live Python packages/scripts
bash -n ...; node --check ...     # shell and desktop JS parse
cd split_repos/qaz-persona && python3 -m unittest discover -s tests -t .
                                  # 107 tests pass
cd math_engine && npm test        # audits and 11 bridge tests pass
python3 dictionary_pack/check.py  # FAIL at the time: stale provenance (re-recorded 2026-11-18)
python3 -m vera_bishop.tools.android_probe
                                  # failed=0, skipped=3 (no JDK/APK)
real Chromium (Freebuff Cloud browser, 1280x720)
                                  # desktop drag/focus/touch + Gem interactions pass
                                  # QAZ search 374->1, progress persisted, art export pass
```

Browser evidence: [`evidence/browser-results.json`](evidence/browser-results.json) and the exported [`evidence/qaz-language-art.json`](evidence/qaz-language-art.json). The Linux staged-host Playwright route also passes locally with the workspace prefix at `.tools/chromium-libs`; see [`evidence/README.md`](evidence/README.md#local-linux-staged-host-run). Godot smoke logs and the 2026-11-17 frames are in [`evidence/godot-smokes-2026-11-17/`](evidence/godot-smokes-2026-11-17/), [`evidence/godot-visual-2026-11-17/`](evidence/godot-visual-2026-11-17/) and the live interaction set in [`evidence/godot-interaction-2026-11-17/`](evidence/godot-interaction-2026-11-17/).

## What was not checked

- **No ISO boot or installer run.** `linux-test` covers recipes, staging and fake-QEMU logic only.
- **No cloth or GPU/audio review.** The seven headless smokes, the fixture capture, and a live 1280×720 boot-to-logout pass all pass; drag, resize, focus, a real terminal child with a clean `exit` result, QAZ/Vera focus, the live Vera panel at `620×650`, eight-line status, the 3D kill switch and a six-second 3D motion window (13 samples, 17 bridge frames, four captures, 1.70 units, four poses) are exercised. The motion window proves bridge/rig continuity, not cloth or rendering quality: the shipping 39-bone scene has no cloth/skirt simulation (`skirt_bones=0`), Mesa `llvmpipe` is software rendering, and the last two motion captures are occluded by a room pillar. Hardware input and audio remain follow-on limits.
- **No Android device run.** There is no JDK, Android SDK, APK or handset.
- **No Linux-session browser launch or visual review.** The local staged-host Playwright test now passes with the workspace-local Chromium prefix, but it is a reference-host browser check, not an ISO boot or desktop session. The cross-surface interactions passed in the Freebuff Cloud Chromium; no screenshot or visual-composition review was performed.
- **No specialist curriculum review.** QAZ is authored and validated, not reviewed by subject specialists.
- **`make docs-check` could not run** because the working tree has unstaged tracked changes; it exits 2 before checking generated docs. That is a working-tree state, not a documentation pass.
- **No commit or push was made.** The existing working-tree changes are untouched.

## Using the registry

```bash
python3 applications/check.py
```

The check exits nonzero if an approval is unsupported, a canonical path is missing, a tier folder is wrong, or an incomplete entry has no blocker. Add a new application by creating `applications/<tier>/<id>/APP.md` and a registry entry; never by moving the implementation.
