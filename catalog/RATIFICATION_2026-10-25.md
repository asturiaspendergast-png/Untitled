# Ratification — 2026-10-25

> **HISTORICAL — superseded build-status record.** Current status:
> [documentation/01_PROJECT_REGISTER.md](../documentation/01_PROJECT_REGISTER.md).
> Current planning: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md).
> This checklist recorded what was built on 2026-10-25; it is not current authority.

What was built on 2026-10-25, what was only written down, what was eliminated, and the
order the rest got done in. It **ratified or corrected** `MASTER_ROADMAP.md` at the
time rather than replacing it; both are now historical.

Every claim below carries either a command that was run or a file that can be
opened. Anything that could not be checked is listed as unchecked.

**Tip when this was written:** `c2da651` plus the working tree described in §1.
**Method:** read the six trees (`vera_bishop`, `stitchreaperos`, `qaz_academy`,
`scripts`, `v5.2.0`, `catalog`), ran both test suites and the academy validator,
diffed the working copy against the frozen release, and checked for the named
assets on disk. Nothing was moved on Drive in this pass.

---

## 1. The Vera settlement — 5.2.1 → 5.2.2

Two things were true at the start of this pass, and both matter:

1. **Vera was already consolidated.** `diff -rq vera_bishop v5.2.0/vera_bishop`
   returned nothing, so the root working copy and the frozen release were the
   same bytes. The "multiple versions needing consolidation" are not four live
   trees; they are `v0.4.0` (older snapshot), `v5.2.0` (frozen release) and the
   working copy, plus `.archive-staging` and `vera_src` source bundles. No merge
   was owed. What was owed was *development*, and that is what this pass did.
2. **Her terminal could not have worked**, because the root `stitchreaperos/`
   had no source at all — 0 tracked files, 34 `.py` only in the frozen copy,
   nothing but `__pycache__` at root. `import stitchreaperos.terminal` succeeded
   as an empty namespace package, which is worse than failing loudly. The root
   copy was restored from `v5.2.0/stitchreaperos/` (verified identical, 391 tests
   green at root) before anything was bound to it.

**Built this pass (5.2.1 → 5.2.3; `vera_bishop/VERSION`)**

| Change | Where | Evidence |
|---|---|---|
| The register, v2.0: heritage · lexicon · syntax · restraint | `vera_bishop/root/brogue.py` | `tests/test_brogue.py` (14 tests) |
| Voice asks the register; no accent table in the expression branch | `branches/expression/voice.py` | `test_says_only_what_was_perceived` still exact |
| `flavor()` asks the same register, killing the duplicate table | `branches/affect/personality.py` | `test_personality_flavour_is_the_same_register` |
| One `vera` builtin: status · tick · look · mood · recall · why · note · help | `limbs/stitchrip.py` | `tests/test_stitchrip.py` (13 tests) |
| `python -m vera_bishop.leaves.stitchrip` boots the real shell | `leaves/stitchrip.py` | piped session transcript, §1.1 |
| Manifest knows the two new modules | `root/manifest.py` | `root.manifest.verify()` |
| Version + changelog | `VERSION`, `CHANGELOG.md` | — |

**Why 5.2.1 and not 5.3.0.** `MASTER_ROADMAP.md` §4 reserves `v5.3.0/` for the
next whole-repo snapshot (`qaz_engine`, `os/`, `workspace/`, `art/`, game layer).
This is a Vera-only patch, so it is numbered as one. The snapshot will absorb
`vera_bishop/` at 5.2.1; it does not fork it.

**v1 was kept, not replaced.** The nine `IRISH_TAGS` lines survive character for
character as the seed-0 tag for each mood (`LEGACY_TAGS` plus the first entry of
each `TAGS` mood). `test_v1_lines_survive` fails if anyone drops one.

**A defect found by testing, not by reading:** the first veto list contained
`kettle` and `edge`, so "I can see the kettle" lost its tag in a curious mood.
The veto now takes the appraisal's `threat` value and keeps only unambiguous
words; `test_an_ordinary_mention_keeps_its_tag` holds the line.

### 1.1 What the binding actually does

Real StitchRIP shell, her codex as storage, no mock:

```
$ printf 'vera tick 3\nvera mood\nvera note the kettle is warm\nvera recall kettle\n' \
    | VERA_HOME=/tmp/vera-demo python -m vera_bishop.leaves.stitchrip --no-banner
ran 3 tick(s); last is tick 003 | dominant=cat | act=move | ok=True | writes=3
  why   moving toward cat to see it properly
  mood  content
mood content — This is grand altogether.
noted as 3f84a43a33ac479d80d3a31428cb1f32.
1 record(s) for 'kettle':
  3f84a43a…  the kettle is warm and the cat is asleep
```

Her codex is the shell's own home (`$VERA_HOME` or `~/.vera_codex`), so config,
history, audit log and memory share one directory — the "internal storage"
model, in code, at the only layer that can enforce it.

---

## 2. Workstream status

Statuses are **built** (runs, tested), **partial** (exists, incomplete), **absent**
(nothing to run), **written** (documented only).

| Set | Status | What exists | What is not there |
|---|---|---|---|
| **Vera Bishop** | **built → partial** | 123 tests; five senses, Möbius, thought lattice steering attention, codex, avatar, laws, register, StitchRIP builtin | C++ bridge, real sensors, LLM, APK rebuild, real RPG rig, most of the 210-script archive, virtual-phone filesystem |
| **StitchRIP terminal** | **built** | 34 modules, 391 tests; registry, history, aliases, VFS, caps, pager, bootchain, audit | game-panel integration; C++ host; `vera` is a plugin, not a default builtin |
| **StitchReaperOS shell / RPG base** | **partial** | terminal layer only; no desktop, dock, physics, login | G7 game layer entirely; 20-layer `os/` scaffold not imported |
| **Android / phone** | **absent as a phone** | `limbs/android.py` capability probe; Drive `01_ANDROID_HOST` with empty `apk_projects`, `apk_builds` | mountable phone storage, APK build, termux bridge, `BOOKS_AND_NOVELS` wired to Vera |
| **QAZ persona** | **written only** | persona described in plans; curriculum package is real | any persona module — `grep QAZ` across `vera_bishop`/`stitchreaperos` finds nothing |
| **QAZ Academy** | **built → partial** | 5.2.0: 4 tracks · 120 modules · 360 lessons · 357.8 learner hours; `validate` 0 errors, 0 warnings | domains map (G11), operator ladder QAZ-U00…U25, learner engine, assessments, lab harness, specialist review |

Two absences are not small: the **QAZ persona has no code**, and the **phone has
no filesystem**. Both are named in the mission and both are only prose today.

---

## 3. Corrections to the record

| Record | Was | Now |
|---|---|---|
| Root `stitchreaperos/` | 0 tracked files, `__pycache__` only, imports as an empty namespace | restored from `v5.2.0`, identical, 391 tests green |
| `vera_bishop/TREE.md` | "58 tests" (stale) | 123 tests |
| `vera_bishop/TREE.md` | test count and tree missing the register/terminal | updated |
| `MASTER_ROADMAP.md` tip | `aa3ddf4` | superseded; see §7 |
| `catalog/VERA_BISHOP_CONSOLIDATION.md` §9.4 | "`test_loop` cannot finish in budget" | the suite now finishes in ~14 s, 123 tests OK; the old budget note no longer applies |
| `08_VERA_BISHOP/core/` in the trash | open blocker; Drive build not runnable | **closed** — restored, and proved empty; the complete core is `Base/01_core_engine/core` (22 entries). See [DRIVE_CORE_RESTORE_2026-10-25.md](DRIVE_CORE_RESTORE_2026-10-25.md) |

---

## 4. One hierarchy, ratified

There are two numbering schemes in the estate and they must never be mixed:

* **Drive numbers are control-scaffold numbers** (`StitchReaperOS/StitchReaperguildOS/00_CONTROL` …
  `20_QAZ_ACADEMY`). They describe *where authority sits*, not where code runs.
* **Repo names are functional** (`vera_bishop/`, `stitchreaperos/`,
  `qaz_academy/`). They describe *what the code does*.

The canonical target is `MASTER_ROADMAP.md` §4, with two amendments this pass
proved necessary: the phone needs a real home, and reference assets need one too.

```
STITCHREAPEROS/                     (repo root; v5.3.0 snapshot)
├── 00_CONTROL/          version, laws, decisions, review gates, coverage ledger
├── 01_KERNEL/           boot chain, session, caps          [from stitchreaperos/terminal]
├── 02_SHELL/            StitchRIP + the `vera` builtin     [from stitchreaperos/terminal]
│                        her codex, config, history, audit  [~/.vera_codex]
├── 03_VERA/             vera_bishop/ — root · bark · trunk · branches · limbs · leaves
├── 04_ANDROID/          the phone: apk_projects · apk_builds · storage/
│                        storage/BOOKS_AND_NOVELS/  ← books and novels live here
│                        storage/vera/             ← her internal storage (same codex)
├── 05_QAZ/              persona/ (code, absent today) · academy/ (4 tracks, 360 lessons)
├── 06_GAME/             desktop · dock · physics · companions · Vera NPC panel
├── 07_ART/              wardrobe .glb · character sheets · palettes · UI chrome
├── 08_WORKSPACE/        Workspace5 tree · GROK_log
├── 09_REFERENCES/       konsol · terminator · raced-out terminal hybrid · Linux distro
│                        · master HTML · precursor zips — indexed, never imported blind
├── 10_LEGACY/           03_LEGACY_UNVERIFIED · v0.4.0 · old naming schemes
└── 11_STAGING/          .qaz_import/ · vera_src/advanced/ prototypes — unresolved
```

Rules this hierarchy enforces:

1. **QAZ is never at root.** Persona under `05_QAZ/persona/`, academy under
   `05_QAZ/academy/`. Her files today sit in `20_QAZ_ACADEMY` on Drive, which is
   a control-scaffold location, not a repo root.
2. **Books are phone storage.** `04_ANDROID/storage/BOOKS_AND_NOVELS/`. Already
   true on Drive (`01_ANDROID_HOST/storage/BOOKS_AND_NOVELS/BOOK_NOVEL`); the
   repo has no copy yet, which is a split, not a design.
3. **The phone *is* the phone.** Vera's storage (`storage/vera/`) and the
   handset's `/sdcard` are the same mounted root, so "her internal storage" is a
   path, not a metaphor.
4. **References are read, not imported.** `09_REFERENCES/` holds precursor
   experiments (konsol, terminator, raced-out hybrid, the Linux distro, the mass
   HTML) with a manifest; nothing there is copied into a build without a pass.
5. **StitchReaperOS Set Continued is not created.** The depth question was
   settled in the previous pass (deepest path ≈ 9 levels against a 100-level
   shared-drive limit); a second root would fix nothing. Do not create it.
6. **`v5.3.0/` is a snapshot, not a working tree.** Development happens at root;
   snapshots are cut whole and frozen.

---

## 5. Master checklist

Sixty-three tracked tasks plus 360 lesson reviews. IDs are stable; tick them in
place rather than rewriting the list.

### V — Vera (12)

- [x] V01 Working copy proven identical to the frozen release
- [x] V02 Register as layered identity (v2.0), v1 lines preserved
- [x] V03 Voice and affect read one register
- [x] V04 StitchRIP binding with read/write memory
- [x] V05 Session leaf, codex as shell home
- [x] V06 Manifest knows the new limbs
- [x] V07 Version + changelog, 123 tests
- [ ] V08 C++ side of the bridge (same `vera` surface; none exists)
- [ ] V09 Virtual-phone filesystem: mount `storage/vera` as internal storage
- [ ] V10 Real sensor port (`SensePort`) for camera/mic/accelerometer
- [ ] V11 APK rebuild against the current tree (81.8 MB project, build unidentified)
- [x] V12 ThoughtLattice ported (5.2.2) and read by attention as a bounded tilt (5.2.3)
- [ ] V13 Archive merge: classify the 210 old scripts, drop duplicates, port the rest
      (the subconscious loop, cognitive regions, personality_v5 are next)

### T — StitchRIP terminal (6)

- [x] T01 Shell, registry, VFS, caps, pager, bootchain (391 tests)
- [x] T02 `vera` builtin registered with one help entry
- [ ] T03 Make `vera` available in the stock `python -m stitchreaperos.terminal` entry
- [ ] T04 Game-panel terminal uses the same shell (not a second implementation)
- [ ] T05 C++ host binding for the builtin registry
- [ ] T06 Audit trail of Vera prompts included in `log_dir`

### S — StitchReaperOS shell / RPG (8)

- [ ] S01 Import the 20-layer `os/` scaffold with purpose/status READMEs
- [ ] S02 Desktop + dock
- [ ] S03 Boot → login → desktop → terminal, end to end
- [ ] S04 Physics/interaction layer (Grok notes, `10_RPG`)
- [ ] S05 Companion NPC panel showing Vera's state
- [ ] S06 Multi-platform compatibility profile per OS (RPG base requirement)
- [ ] S07 Save/restore the virtual world state
- [ ] S08 Spectator mode: user views from her perspective

### A — Android / phone (7)

- [ ] A01 Storage tree: `04_ANDROID/storage/{BOOKS_AND_NOVELS,vera}`
- [ ] A02 Mount model (one root, virtual `/sdcard`)
- [ ] A03 Books catalogue wired read-only into the phone
- [ ] A04 APK build pipeline (`apk_projects` → `apk_builds`)
- [ ] A05 Termux bridge for sensors (implements the port from V10)
- [ ] A06 Phone-shaped UI shell (apps grid, storage view)
- [ ] A07 Internal-storage semantics for the codex (no second copy)

### P — QAZ persona (6)

- [ ] P01 Persona module (voice, register, boundaries) — no code exists today
- [ ] P02 Terminal interactivity: QAZ at the StitchRIP prompt as her own builtin
- [ ] P03 Programming tutor behaviour with "no script-kiddie tolerance" rules
- [ ] P04 QAZ ↔ Vera boundary: two personas, shared terminal, separate memory scopes
- [ ] P05 Personal programming course track (direct-from-QAZ, not the academy ladder)
- [ ] P06 ROE-first lab harness (no host access), per M10

### C — QAZ Academy (10 + 360 reviews)

- [x] C01 360 lesson packs validate at 0 errors
- [ ] C02 Map 21 domains / 224 subtopics → tracks and lessons (G11)
- [ ] C03 Operator ladder QAZ-U00…U25, full 00–02
- [ ] C04 Four-catalog data model (knowledge/skills/methods/roadmaps)
- [ ] C05 Learner state + event ledger (port the 14-test reference)
- [ ] C06 Eligibility evaluator
- [ ] C07 Roadmap generator over the prerequisite graph
- [ ] C08 Assessment + mastery evidence pipeline
- [ ] C09 One practice environment per track
- [ ] C10 Specialist review (physics, topology, computability, biology)
- [ ] C11–C370 Per-lesson quality review: skeletal notation present, reading level,
      practice env, no bloat. **360 items**, one per lesson, not one per sentence.

### R — References and assets (6)

- [ ] R01 Index `09_REFERENCES/`: konsol, terminator, raced-out hybrid, Linux distro,
      master HTML — locate first (none are on disk in this repo)
- [ ] R02 Manifest each archive: hash, size, contents, what it is a precursor of
- [ ] R03 Wardrobe `.glb` meshes: locate, catalogue by outfit/hair, link to rig
- [ ] R04 Identify the 81.8 MB `Art and apk` project and its current build
- [ ] R05 Alchamystic shared-folder sweep for the above (separate account)
- [ ] R06 Nothing imported into a build without a written decision

### H — Hierarchy and docs (8)

- [x] H01 Root StitchReaperOS source restored and identical to frozen copy
- [x] H02 This ratification + master checklist
- [ ] H03 Cut `v5.3.0/` snapshot from root when §4 is populated
- [ ] H04 Correct `MASTER_ROADMAP.md` tip and change log (this pass)
- [ ] H05 Decide `.qaz_import/` staging destination
- [ ] H06 Decide `vera_src/advanced/` prototypes (keep as reference vs promote)
- [ ] H07 Decide QAZ Studio Archives UI location
- [ ] H08 Decide `03_LEGACY_UNVERIFIED` folders

**Total: 64 tracked tasks (8 done) + 360 lesson reviews = 424 items.**

### About the 43,000 / 79,000 / 127,700 figures

Those numbers cannot be assembled from this estate as it stands. The arithmetic:
360 lessons exist. At four acceptance checks each — notation, reading level,
practice environment, review status — that is 1,440 checks. Add the 63 tracked
tasks and the finest honest enumeration is ~1,500 items. Reaching 127,700 would
mean ~350 checks per lesson, i.e. a diff of every sentence, which is a document
comparison, not a plan, and no one would ever close it.

If you want that scale anyway, it is a **generated** artifact (one row per
lesson × criterion, produced by a script), not hand-written tasks. That is a
build decision for later; it is not needed to make progress, and treating it as
the backlog is how the project stalls.

---

## 6. Decisions only the owner can make

Carried forward from `VERA_BISHOP_CONSOLIDATION.md` §10, still open:

1. ~~**`08_VERA_BISHOP/core/` is still in the Drive trash.**~~ **Closed** — restored
   empty; the complete core was never lost (`Base/01_core_engine/core`). The
   recommendation is the second option it offered: Drive is archive-only for
   Vera, the repo is the codebase. See §3 and the restore record.
2. **`VBStruct` or `scaffolding VB`** — one must lose; both are kept.
3. **The 16 Grok zips** (≈1.46 GB): archive, quarantine, or active reference.
4. **Should `02_shell_terminal`, `03_game_world`, `04_art_assets` leave
   `08_VERA_BISHOP`** for `06_STITCH_SHELL` / `10_RPG` / the art area?

New this pass:

5. **The phone mount model** — one virtual root shared with her codex (A02/A07),
   or two stores with an explicit sync? The first is simpler and matches "her
   storage is her internal storage"; it needs your yes.
6. **QAZ persona scope** — tutor only, or tutor plus security-lab operator (P01–P06)?
   This decides whether the lab harness (P06) is built at all.
7. **C++ bridge priority** — is the C++ half needed now, or does the Python
   binding settle the terminal question until the game layer (S02) exists?

Still unresolved from the last pass, deliberately not guessed: `.qaz_import/`
staging, `vera_src/advanced/` prototypes, QAZ Studio Archives UI location, and
the `03_LEGACY_UNVERIFIED` folders (H05–H08).

---

## 7. What was eliminated, and the proof

| Eliminated | Proof it was obsolete | Where the record went |
|---|---|---|
| `IRISH_TAGS` as the live table | superseded by `root/brogue.py` v2.0; every line preserved as seed 0 | `brogue.LEGACY_TAGS` + `TAGS` |
| Second copy of the accent in `personality.flavor()` | same data in two layers, already drifting | one call to the register |
| "58 tests" in TREE.md | 100 ran and passed | TREE.md |
| Bare root `stitchreaperos/` (cache only) | 0 tracked files; not importable as code | replaced by the frozen source, identical |

Nothing was deleted. No file was proven obsolete *and* unreferenced in this pass,
so the deletion count is **zero** — which is the correct number when the proof is
not there.
